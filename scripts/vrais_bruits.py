#!/usr/bin/env python3
"""Fabrique les douze bruits de tous les jours (`Noise.FAMILIAR`) à partir de vrais enregistrements du domaine public (CC0), et les nuances du tambour (`Noise.DRUM_LOUD`…).

    python3 scripts/vrais_bruits.py [dossier où garder les enregistrements] [bruits à refaire, tous sinon]

Écrit app/src/main/res/raw/noise_{drum,bell,maracas,xylophone,telephone,clock,train,car,dog,cat,cow,rooster}.wav (mono, 16 bits ; 22,05 kHz, et 44,1 kHz pour les maracas,
dont la moitié du son est plus aiguë que 8 kHz). Demande numpy et ffmpeg.
Les sons à comparer (fort ou doux, aigu ou grave…) et les airs restent fabriqués par `gen_noises.py` : là, une seule qualité doit changer d'un son à l'autre.

Un bruit est pris d'un seul tenant dès que l'enregistrement le permet : des maracas et un klaxon recollés coup par coup n'ont pas été reconnus à l'oreille.
Les coups gardent les instants de `Rhythm.kt`, pour que Léo bouge avec eux. Tous les bruits sont ramenés à la même force ressentie (LUFS).

Enregistrements, tous CC0 1.0 :
  Joseph Sardin, bigsoundbank.com : 2304 et 2307 (caisse claire), 0292 (clochette), 3299 (téléphone Socotel S63), 0007 (horloge),
                                    3310 (machine à vapeur), 3321 (sifflet de train), 2954 (chien), 0098 (chat), 2386 (vache), 0104 (coq)
  freesound.org : 420501, mooncubedesign (petit xylophone d'enfant) ; 263884, JarredGibb (grande maraca) ; 119829, kbnevel (voiture qui démarre et s'en va)
"""
import math
import subprocess
import sys
import urllib.request
import wave
from pathlib import Path

import numpy as np

RATE = 22_050
HIGH = 44_100
OUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"
KEPT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("/tmp/vrais_bruits")
LOUDNESS = -17.0  # LUFS
PEAK = 0.85
FREESOUND = {"420501": "5426702", "263884": "4056007", "119829": "1990690"}  # enregistrement → son auteur


def source(number, rate=RATE):
    """Un enregistrement, à la vitesse de l'application, une seule voie."""
    author = FREESOUND.get(number)
    path = KEPT / (f"{number}.mp3" if author else f"{number}.ogg")
    if not path.exists():
        KEPT.mkdir(parents=True, exist_ok=True)
        url = f"https://cdn.freesound.org/previews/{number[:3]}/{number}_{author}-hq.mp3" if author else f"https://bigsoundbank.com/UPLOAD/ogg/{number}.ogg"
        urllib.request.urlretrieve(url, path)
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(rate), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype="<f4").astype(np.float64)


def cut(sound, start, end, fade=0.02, attack=0.002, rate=RATE):
    """De [start] à [end] secondes, sans clic : le début monte en [attack], la fin s'éteint en [fade]."""
    piece = sound[int(start * rate):int(end * rate)].copy()
    a, f = max(1, int(attack * rate)), int(fade * rate)
    piece[:a] *= np.linspace(0, 1, a)
    piece[-f:] *= np.linspace(1, 0, f)
    return piece


def onset(sound, start=0.0, share=0.2):
    """L'instant où le premier coup commence, après [start] secondes."""
    rest = np.abs(sound[int(start * RATE):])
    return start + max(0, int(np.argmax(rest > share * rest.max())) - int(0.004 * RATE)) / RATE


def band(sound, low):
    """Coupe ce qui est sous [low] Hz : un petit haut-parleur ne le rend pas, et le reste joue plus fort."""
    spectrum = np.fft.rfft(sound)
    freq = np.fft.rfftfreq(len(sound), 1 / RATE)
    spectrum *= 1 / np.sqrt(1 + (low / np.maximum(freq, 1e-3)) ** 4)
    return np.fft.irfft(spectrum, len(sound))


def assemble(seconds, pieces):
    """[pieces] : (instant, son, force)."""
    track = np.zeros(int(seconds * RATE))
    for at, piece, gain in pieces:
        first = int(at * RATE)
        n = min(len(piece), len(track) - first)
        track[first:first + n] += gain * piece[:n]
    return track


def loudness(path):
    out = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(path), "-af", "ebur128", "-f", "null", "-"], capture_output=True, text=True).stderr
    return float(out[out.rindex("I:") + 2:].split()[0])


def write(path, track, rate):
    with wave.open(str(path), "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(rate)
        f.writeframes((np.clip(track, -1, 1) * 32_000).astype("<i2").tobytes())


def save(name, track, fade=0.06, rate=RATE, level=1.0):
    f = int(fade * rate)
    track = track.copy()
    track[-f:] *= np.linspace(1, 0, f)
    track *= 0.5 / np.abs(track).max()
    path = OUT / f"noise_{name}.wav"
    write(path, track, rate)
    gain = 10 ** ((LOUDNESS - loudness(path)) / 20)
    # Un coup très bref est plus « pointu » que sa force ressentie : on arrondit ses pointes au lieu de le laisser saturer.
    louder = track * gain
    if np.abs(louder).max() > PEAK:
        louder = PEAK * np.tanh(louder / PEAK * 1.15) / math.tanh(1.15 * max(1.0, np.abs(louder).max() / PEAK))
    louder *= level
    write(path, louder, rate)
    print(f"noise_{name}.wav : {len(track) / rate:.2f} s, {loudness(path):.1f} LUFS, pointe {np.abs(louder).max():.2f}")


def drum():
    hits = [band(source(n), 160) for n in ("2304", "2307")]
    hits = [cut(h, onset(h), min(len(h) / RATE, onset(h) + 0.7), fade=0.2) for h in hits]
    save("drum", assemble(1.9, [(t, hits[i % 2], g) for i, (t, g) in enumerate(((0.0, 1.0), (0.4, 0.9), (0.8, 0.75), (1.0, 0.8), (1.2, 1.0)))]))


def drum_nuances():
    """Le même tambour, coup par coup : seule la force ou la vitesse change, comme pour le bloc de bois de `gen_noises.py`."""
    hit = band(source("2304"), 160)
    hit = cut(hit, onset(hit), onset(hit) + 0.7, fade=0.2)
    steady = assemble(1.9, [(i * 0.4, hit, 1.0) for i in range(4)])
    for name, level in (("loud", 1.0), ("usual", 0.53), ("soft", 0.28)):
        save(f"drum_{name}", steady, level=level)
    save("drum_quick", assemble(1.9, [(i * 0.13, hit, 1.0) for i in range(14)]))
    save("drum_slow", assemble(1.9, [(i * 0.85, hit, 1.0) for i in range(3)]))


def bell():
    # On la secoue deux fois : à trois ans, une seule ne suffit pas.
    sound = source("0292")
    start = onset(sound, share=0.15)
    save("bell", assemble(2.3, [(0.0, cut(sound, start, start + 0.95, fade=0.25), 1.0), (0.75, cut(sound, start, start + 1.55, fade=0.5), 1.0)]))


def maracas():
    """Sept secousses de suite, telles qu'elles ont été jouées."""
    save("maracas", cut(source("263884", HIGH), 6.5, 8.72, fade=0.08, rate=HIGH), rate=HIGH)


def xylophone():
    toy = source("420501")
    notes = [cut(toy, onset(toy, 4 * i), onset(toy, 4 * i) + 0.9, fade=0.4) for i in range(8)]
    notes = [n / np.sqrt(np.mean(n[:int(0.15 * RATE)] ** 2)) for n in notes]
    save("xylophone", assemble(2.2, [(i * 0.15, n, 1.0) for i, n in enumerate(notes)] + [(1.35, notes[7], 1.1)]))


def telephone():
    ring = source("3299")
    start = onset(ring)
    save("telephone", assemble(2.1, [(0.0, cut(ring, start, start + 0.95, fade=0.25), 1.0), (1.05, cut(ring, start, start + 1.05, fade=0.35), 1.0)]))


def clock():
    sound = source("0007")
    ticks, t = [], 0.0
    while len(ticks) < 4:
        t = onset(sound[:int((t + 1.2) * RATE)], t)
        ticks.append(cut(sound, t, t + 0.3, fade=0.1))
        t += 0.6
    save("clock", assemble(2.0, [(i * 0.42, ticks[i % 2], 1.0) for i in range(5)]))


def train():
    steam, whistle = source("3310"), source("3321")
    start = onset(whistle)
    save("train", assemble(2.4, [(0.0, cut(steam, 0.0, 0.75, fade=0.1), 0.7), (0.75, cut(whistle, start, start + 1.6, fade=0.3), 1.0)]))


def car():
    """Elle démarre, puis elle s'en va."""
    save("car", cut(band(source("119829"), 120), 0.38, 3.7, fade=0.7, attack=0.02))


def dog():
    """Deux fois deux aboiements."""
    sound = source("2954")
    save("dog", assemble(2.1, [(0.0, cut(sound, 0.0, 0.95, fade=0.2), 1.0), (1.1, cut(sound, 0.0, 0.95, fade=0.2), 1.0)]))


def cat():
    """Trois miaulements de suite."""
    save("cat", cut(source("0098"), 0.05, 2.5, fade=0.15, attack=0.02))


def cow():
    save("cow", cut(source("2386"), 0.35, 2.4, fade=0.2, attack=0.05))


def rooster():
    """« Cocorico ! », d'un seul tenant."""
    sound = source("0104")
    start = onset(sound, 1.0)
    save("rooster", cut(sound, start, start + 3.1, fade=0.3))


if __name__ == "__main__":
    makers = {make.__name__: make for make in (drum, drum_nuances, bell, maracas, xylophone, telephone, clock, train, car, dog, cat, cow, rooster)}
    for name in sys.argv[2:] or makers:
        makers[name]()
