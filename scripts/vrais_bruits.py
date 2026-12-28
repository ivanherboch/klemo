#!/usr/bin/env python3
"""Fabrique les douze bruits de tous les jours (`Noise.FAMILIAR`) à partir de vrais enregistrements du domaine public (CC0), et les nuances du tambour et de la trompette (`Noise.DRUM_LOUD`…).

    python3 scripts/vrais_bruits.py [dossier où garder les enregistrements] [bruits à refaire, tous sinon]

Écrit app/src/main/res/raw/noise_{drum,bell,maracas,xylophone,telephone,clock,train,car,dog,cat,cow,rooster}.wav (mono, 16 bits ; 22,05 kHz, et 44,1 kHz pour les maracas,
dont la moitié du son est plus aiguë que 8 kHz). Demande numpy et ffmpeg.
Les sons à comparer du bloc de bois et de la flûte, et les airs, restent fabriqués par `gen_noises.py`.

Un bruit est pris d'un seul tenant dès que l'enregistrement le permet : des maracas et un klaxon recollés coup par coup n'ont pas été reconnus à l'oreille.
Les coups gardent les instants de `Rhythm.kt`, pour que Léo bouge avec eux. Tous les bruits sont ramenés à la même force ressentie (LUFS).

Enregistrements, tous CC0 1.0 :
  Joseph Sardin, bigsoundbank.com : 2304 et 2307 (caisse claire), 0292 (clochette), 3299 (téléphone Socotel S63), 0007 (horloge),
                                    3310 (machine à vapeur), 3321 (sifflet de train), 2954 (chien), 2386 (vache), 0104 (coq)
  freesound.org : 420501, mooncubedesign (petit xylophone d'enfant) ; 263884, JarredGibb (grande maraca) ; 119829, kbnevel (voiture qui démarre et s'en va) ;
                  97892, moxobna (chat)
  VSCO 2 Community Edition, Versilian Studios, github.com/sgossner/VSCO-2-CE : trompette, trois notes tenues par un musicien
"""
import math
import subprocess
import sys
import urllib.parse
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
FREESOUND = {"420501": "5426702", "263884": "4056007", "119829": "1990690", "97892": "43834"}  # enregistrement → son auteur
TRUMPET = {"la aigu": "susvib/Sum_SHTrumpet_susvib_A4_v2_rr1", "si bémol": "sus/Sum_SHTrumpet_sus_A#3_v3_rr1", "la grave": "sus/Sum_SHTrumpet_sus_A2_v3_rr1"}


def address(number):
    """Où trouver un enregistrement, et sous quel nom le garder."""
    if number in TRUMPET:
        return f"https://raw.githubusercontent.com/sgossner/VSCO-2-CE/master/Brass/Trumpet/{urllib.parse.quote(TRUMPET[number])}.wav", f"{TRUMPET[number].split('/')[1]}.wav"
    if number in FREESOUND:
        return f"https://cdn.freesound.org/previews/{number[:-3]}/{number}_{FREESOUND[number]}-hq.mp3", f"{number}.mp3"
    return f"https://bigsoundbank.com/UPLOAD/ogg/{number}.ogg", f"{number}.ogg"


def source(number, rate=RATE):
    """Un enregistrement, à la vitesse de l'application, une seule voie."""
    url, name = address(number)
    path = KEPT / name
    if not path.exists():
        KEPT.mkdir(parents=True, exist_ok=True)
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


def drum_hits():
    """Deux coups de caisse claire, presque pareils : les alterner évite l'effet de machine."""
    hits = [band(source(n), 160) for n in ("2304", "2307")]
    return [cut(h, onset(h), min(len(h) / RATE, onset(h) + 0.7), fade=0.2) for h in hits]


def drum():
    hits = drum_hits()
    save("drum", assemble(1.9, [(t, hits[i % 2], g) for i, (t, g) in enumerate(((0.0, 1.0), (0.4, 0.9), (0.8, 0.75), (1.0, 0.8), (1.2, 1.0)))]))


def drum_nuances():
    """Le même tambour, coup par coup : seule la force ou la vitesse change, comme pour le bloc de bois de `gen_noises.py`."""
    hit = drum_hits()[0]
    steady = assemble(1.9, [(i * 0.4, hit, 1.0) for i in range(4)])
    save("drum_loud", steady)
    save("drum_soft", steady, level=0.28)
    save("drum_quick", assemble(1.9, [(i * 0.13, hit, 1.0) for i in range(14)]))
    save("drum_slow", assemble(1.9, [(i * 0.85, hit, 1.0) for i in range(3)]))


def drum_usual():
    """Le tambour de tous les jours, à mi-chemin entre fort et doux : on l'entend avant l'un des deux."""
    hits = [h / np.sqrt((h ** 2).sum()) for h in drum_hits()]
    save("drum_usual", assemble(1.9, [(i * 0.4, hits[i % 2], 1.0) for i in range(4)]), level=0.53)


def trumpet_note(name, seconds, tail, echo=0.35):
    """Une vraie note tenue, raccourcie à [seconds] : son début, puis ses [tail] dernières secondes, là où le musicien arrête de souffler, et [echo] secondes de salle."""
    sound = source(name)
    window = int(0.01 * RATE)
    force = np.sqrt(np.convolve(sound ** 2, np.ones(window) / window, "same"))
    end = np.flatnonzero(force > 0.3 * np.percentile(force, 95))[-1]
    start, length, overlap = int(onset(sound) * RATE), int((seconds - tail) * RATE), int(0.03 * RATE)
    head = cut(sound, start / RATE, (start + length + overlap) / RATE, fade=0.03)
    # Les deux morceaux se rejoignent là où leurs ondes se superposent : on n'entend pas la couture.
    model = sound[start + length:start + length + overlap]
    last = end - int(tail * RATE)
    last += max(range(-RATE // 150, RATE // 150), key=lambda shift: np.dot(model, sound[last + shift:last + shift + overlap]))
    rest = cut(sound, last / RATE, last / RATE + tail + echo, fade=0.1, attack=0.03)
    rest *= np.sqrt(np.mean(model ** 2) / np.mean(sound[last:last + overlap] ** 2))
    return assemble((length + len(rest)) / RATE, [(0.0, head, 1.0), (length / RATE, rest, 1.0)])


def trumpet_nuances():
    """Par paires, la même trompette : seule la hauteur change (deux octaves), ou seule la durée."""
    for name, pitch, tail, echo in (("high", "la aigu", 0.06, 0.1), ("low", "la grave", 0.1, 0.35)):
        note = trumpet_note(pitch, 0.5, tail, echo)
        save(f"trumpet_{name}", assemble(2.2, [(t, note, 1.0) for t in (0.0, 0.65, 1.3)]))
    save("trumpet_brief", assemble(0.75, [(0.0, trumpet_note("si bémol", 0.2, tail=0.1), 1.0)]))
    save("trumpet_held", trumpet_note("si bémol", 1.8, tail=0.2))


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
    """Deux « miaou » du même chat, avec le vrai silence de la pièce entre les deux."""
    sound = band(source("97892"), 200)
    save("cat", assemble(2.7, [(0.0, cut(sound, 5.82, 7.25, fade=0.2, attack=0.03), 1.0), (1.23, cut(sound, 8.55, 10.02, fade=0.15, attack=0.2), 1.0)]))


def cow():
    save("cow", cut(source("2386"), 0.35, 2.4, fade=0.2, attack=0.05))


def rooster():
    """« Cocorico ! », d'un seul tenant."""
    sound = source("0104")
    start = onset(sound, 1.0)
    save("rooster", cut(sound, start, start + 3.1, fade=0.3))


if __name__ == "__main__":
    makers = {make.__name__: make for make in (drum, drum_nuances, drum_usual, trumpet_nuances, bell, maracas, xylophone, telephone, clock, train, car, dog, cat, cow, rooster)}
    for name in sys.argv[2:] or makers:
        makers[name]()
