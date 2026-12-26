#!/usr/bin/env python3
"""Génère les bruits à reconnaître en petite section, les sons à comparer (fort ou doux, aigu ou grave…), puis trois airs : tous synthétisés, sans échantillon tiers.

    python3 scripts/gen_noises.py

Écrit app/src/main/res/raw/noise_*.wav (mono, 22,05 kHz, 16 bits). Bibliothèque standard uniquement ; toujours le même résultat.
Chaque bruit dure deux secondes au plus et se répète un peu : à trois ans, une seule fois ne suffit pas.
Les airs, du CP, durent sept secondes ; ils sont tous du domaine public (La Marseillaise, 1792 ; Frère Jacques et Au clair de la lune, dix-huitième siècle).
"""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22_050
OUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"
PEAK = 0.6
TAU = 2 * math.pi


class Track:
    """Une bande de [seconds] secondes où l'on ajoute des sons."""

    def __init__(self, seconds, seed=7):
        self.buf = [0.0] * int(seconds * RATE)
        self.rng = random.Random(seed)

    def add(self, start, length, sound):
        first = int(start * RATE)
        for i in range(min(int(length * RATE), len(self.buf) - first)):
            self.buf[first + i] += sound(i / RATE)

    def ring(self, start, partials, gain, attack=0.002):
        """Des notes qui résonnent : (fréquence, volume, durée de résonance)."""
        for freq, amp, decay in partials:
            self.add(start, decay * 6, lambda t: gain * amp * min(1.0, t / attack) * math.exp(-t / decay) * math.sin(TAU * freq * t))

    def hiss(self, start, length, gain, shape, low=0.0, high=1.0):
        """Un souffle. [low] coupe les graves et [high] les aigus, de 0 à 1."""
        soft = body = 0.0
        first = int(start * RATE)
        for i in range(min(int(length * RATE), len(self.buf) - first)):
            raw = self.rng.uniform(-1, 1)
            soft += high * (raw - soft)
            body += low * (soft - body)
            self.buf[first + i] += gain * shape(i / RATE) * (soft - body if low else soft)

    def save(self, name, level=1.0):
        """[level] : la force du son, de 0 à 1 ; tous les autres jouent aussi fort."""
        fade = int(0.03 * RATE)
        for i in range(fade):
            self.buf[-1 - i] *= i / fade
        top = max(abs(v) for v in self.buf)
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f:
            f.setnchannels(1)
            f.setsampwidth(2)
            f.setframerate(RATE)
            f.writeframes(b"".join(struct.pack("<h", int(v / top * PEAK * level * 32_000)) for v in self.buf))
        print(f"{name}.wav : {len(self.buf) / RATE:.2f} s")


def drum():
    """Une peau tendue : la hauteur descend très vite après le coup de baguette. Pas trop grave, pour s'entendre sur un téléphone."""
    track = Track(1.9)
    for start, gain in ((0.0, 1.0), (0.4, 1.0), (0.8, 0.8), (1.0, 0.8), (1.2, 1.0)):
        phase = [0.0]

        def skin(t):
            phase[0] += TAU * (195 + 150 * math.exp(-t / 0.03)) / RATE
            over = 0.55 * math.sin(1.59 * phase[0]) * math.exp(-t / 0.07) + 0.4 * math.sin(2.3 * phase[0]) * math.exp(-t / 0.04)
            return gain * math.exp(-t / 0.12) * (math.sin(phase[0]) + over)

        track.add(start, 0.7, skin)
        track.hiss(start, 0.05, 0.5 * gain, lambda t: math.exp(-t / 0.008), high=0.4)
    track.save("noise_drum")


def bell():
    """Une clochette qu'on secoue : des notes aiguës, qui ne tombent pas juste entre elles, comme dans le métal."""
    track = Track(2.0)
    for start, gain in ((0.0, 1.0), (0.3, 0.8), (0.6, 1.0), (0.9, 0.8)):
        track.ring(start, [(1480, 1.0, 0.34), (1480 * 2.41, 0.55, 0.22), (1480 * 3.9, 0.32, 0.12), (1480 * 5.1, 0.16, 0.06), (1484, 0.5, 0.34)], gain, attack=0.001)
    track.save("noise_bell")


def maracas():
    """Des graines qui frappent : un souffle très aigu, court, un temps fort sur deux."""
    track = Track(1.9)
    for i in range(10):
        strong = i % 2 == 0
        track.hiss(0.02 + i * 0.18, 0.15, 1.0 if strong else 0.55, lambda t: min(1.0, t / 0.012) * math.exp(-t / (0.035 if strong else 0.022)), low=0.45)
    track.save("noise_maracas")


def xylophone():
    """La gamme qui monte, puis redescend d'un saut : des lames de bois, brèves et claires."""
    track = Track(1.9)
    scale = [523.25, 587.33, 659.25, 698.46, 783.99, 880.0, 987.77, 1046.5]
    for i, freq in enumerate(scale + [523.25 * 2]):
        track.ring(i * 0.15 if i < 8 else 1.35, [(freq, 1.0, 0.13), (freq * 3.93, 0.3, 0.04), (freq * 9.2, 0.1, 0.012)], 0.9)
    track.save("noise_xylophone")


def telephone():
    """Une sonnerie d'autrefois : un petit marteau entre deux timbres."""
    track = Track(2.0)
    for burst in (0.0, 1.05):
        for i in range(16):
            freq = 1050 if i % 2 == 0 else 1320
            track.ring(burst + i * 0.045, [(freq, 1.0, 0.09), (freq * 2.7, 0.45, 0.05), (freq * 4.2, 0.2, 0.03)], 0.7, attack=0.001)
    track.save("noise_telephone")


def clock():
    """Tic, tac : deux petits chocs secs, l'un plus grave que l'autre."""
    track = Track(2.0)
    for i in range(5):
        base = 2300 if i % 2 == 0 else 1650
        track.ring(i * 0.42, [(base, 1.0, 0.018), (base * 1.52, 0.6, 0.012), (base * 0.42, 0.7, 0.03)], 1.0, attack=0.0005)
        track.hiss(i * 0.42, 0.012, 0.7, lambda t: math.exp(-t / 0.003), low=0.3)
    track.save("noise_clock")


def train():
    """Tchou, tchou : trois bouffées de vapeur, puis le sifflet, un accord soufflé."""
    track = Track(2.0)
    for i in range(3):
        track.hiss(i * 0.24, 0.2, 0.55, lambda t: min(1.0, t / 0.02) * math.exp(-t / 0.055), high=0.35)

    def whistle(length):
        phases = [0.0, 0.0, 0.0]

        def sound(t):
            bend = 1 - 0.09 * math.exp(-t / 0.05) - 0.10 * max(0.0, (t - length + 0.12) / 0.12)
            level = min(1.0, t / 0.05) * min(1.0, max(0.0, length - t) / 0.12)
            total = 0.0
            for k, freq in enumerate((370.0, 466.2, 554.4)):
                phases[k] += TAU * freq * bend / RATE
                total += math.sin(phases[k]) + 0.35 * math.sin(2 * phases[k]) + 0.12 * math.sin(3 * phases[k])
            return 0.3 * level * total

        return sound

    for start, length in ((0.75, 0.35), (1.18, 0.75)):
        track.add(start, length, whistle(length))
        track.hiss(start, length, 0.10, lambda t: min(1.0, t / 0.05) * min(1.0, max(0.0, length - t) / 0.12), low=0.1)
    track.save("noise_train")


def car():
    """Tut, tut : un klaxon à deux notes, riche en harmoniques."""
    track = Track(1.5)

    def horn(length):
        def sound(t):
            level = min(1.0, t / 0.012) * min(1.0, max(0.0, length - t) / 0.03)
            return level * 0.3 * sum(math.sin(TAU * f * n * t) / n ** 0.9 for f in (415.3, 523.25) for n in range(1, 9))

        return sound

    for start, length in ((0.0, 0.28), (0.45, 0.7)):
        track.add(start, length, horn(length))
    track.save("noise_car")


def knocks(name, starts, level=1.0):
    """Un bloc de bois que l'on frappe."""
    track = Track(1.9)
    for start in starts:
        track.ring(start, [(620, 1.0, 0.05), (1240, 0.5, 0.03), (2050, 0.35, 0.015)], 1.0, attack=0.001)
        track.hiss(start, 0.02, 0.4, lambda t: math.exp(-t / 0.004), high=0.5)
    track.save(name, level)


def notes(name, freq, starts, length):
    """Une note de flûte : ses harmoniques la gardent audible sur un petit haut-parleur, même grave."""
    track = Track(1.9)

    def flute(t):
        level = min(1.0, t / 0.03) * min(1.0, max(0.0, length - t) / 0.06)
        return level * sum(amp * math.sin(TAU * freq * n * t) for n, amp in ((1, 1.0), (2, 0.5), (3, 0.3), (4, 0.12)))

    for start in starts:
        track.add(start, length, flute)
    track.save(name)


def nuances():
    """Par paires : seule une qualité du son change de l'un à l'autre."""
    rhythm = (0.0, 0.4, 0.8, 1.2)
    knocks("noise_loud", rhythm)
    knocks("noise_soft", rhythm, level=0.14)
    notes("noise_high", 1318.5, (0.0, 0.65, 1.3), 0.45)
    notes("noise_low", 164.8, (0.0, 0.65, 1.3), 0.45)
    knocks("noise_quick", [i * 0.13 for i in range(14)])
    knocks("noise_slow", (0.0, 0.85, 1.7))
    notes("noise_brief", 523.25, (0.0,), 0.14)
    notes("noise_held", 523.25, (0.0,), 1.8)


def tune(name, line, pace):
    """Un air à la trompette. [line] : hauteur en demi-tons au-dessus du do grave, durée en temps ; [pace] : temps par minute."""
    beat = 60 / pace
    track = Track(sum(length for _, length in line) * beat + 0.25)
    start = 0.0
    for tone, length in line:
        freq, held = 261.63 * 2 ** (tone / 12), length * beat

        def brass(t):
            level = min(1.0, t / 0.025) * min(1.0, max(0.0, 0.94 * held - t) / 0.05) * (0.78 + 0.22 * math.exp(-t / 0.12))
            bright = 0.55 + 0.45 * math.exp(-t / 0.20)
            return level * sum(amp * bright ** (n - 1) * math.sin(TAU * freq * n * t) for n, amp in ((1, 1.0), (2, 0.8), (3, 0.6), (4, 0.4), (5, 0.25), (6, 0.12)))

        track.add(start, held, brass)
        start += held
    track.save(name)


def tunes():
    """« Allons enfants de la patrie, le jour de gloire est arrivé », et deux airs que tous les enfants connaissent."""
    re, mi, fa_, sol, la, si, do, re_ = 2, 4, 6, 7, 9, 11, 12, 14
    tune("noise_marseillaise", [
        (re, 0.25), (re, 0.75), (re, 0.25), (sol, 1), (sol, 1), (la, 1), (la, 1), (re_, 1.5), (si, 0.5), (sol, 0.75),
        (sol, 0.25), (si, 0.75), (sol, 0.25), (mi, 1), (do, 2), (la, 0.75), (fa_, 0.25), (sol, 1.75),
    ], 122)
    tune("noise_frere_jacques", [(tone, length) for bar in (((5, 1), (7, 1), (9, 1), (5, 1)), ((9, 1), (10, 1), (12, 2))) for _ in range(2) for tone, length in bar], 134)
    tune("noise_clair_de_lune", [(5, 1), (5, 1), (5, 1), (7, 1), (9, 2), (7, 2), (5, 1), (9, 1), (7, 1), (7, 1), (5, 4)], 134)


for make in (drum, bell, maracas, xylophone, telephone, clock, train, car, nuances, tunes):
    make()
