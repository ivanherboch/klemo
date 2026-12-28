#!/usr/bin/env python3
"""Génère les sons à comparer (fort ou doux, aigu ou grave…), puis trois airs : tous synthétisés, sans échantillon tiers.

    python3 scripts/gen_noises.py

Écrit app/src/main/res/raw/noise_*.wav (mono, 22,05 kHz, 16 bits). Bibliothèque standard uniquement ; toujours le même résultat.
Ils restent fabriqués : d'un son à l'autre de la paire, une seule qualité doit changer. Les bruits de tous les jours, eux, sont de vrais enregistrements (`vrais_bruits.py`).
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


def knocks(name, starts, level=1.0):
    """Un bloc de bois que l'on frappe."""
    track = Track(1.9)
    for start in starts:
        track.ring(start, [(620, 1.0, 0.05), (1240, 0.5, 0.03), (2050, 0.35, 0.015)], 1.0, attack=0.001)
        track.hiss(start, 0.02, 0.4, lambda t: math.exp(-t / 0.004), high=0.5)
    track.save(name, level)


FLUTE = ((1, 1.0), (2, 0.5), (3, 0.3), (4, 0.12))

# Un téléphone ne rend presque rien sous 400 Hz : ce sont ces harmoniques-là qui font entendre une note grave.
DEEP_FLUTE = ((1, 1.0), (2, 0.9), (3, 0.9), (4, 0.7), (5, 0.5), (6, 0.3), (7, 0.15))


def notes(name, freq, starts, length, partials=FLUTE):
    """Une note de flûte, avec ses harmoniques."""
    track = Track(1.9)

    def flute(t):
        level = min(1.0, t / 0.03) * min(1.0, max(0.0, length - t) / 0.06)
        return level * sum(amp * math.sin(TAU * freq * n * t) for n, amp in partials)

    for start in starts:
        track.add(start, length, flute)
    track.save(name)


def nuances():
    """Par paires : seule une qualité du son change de l'un à l'autre."""
    rhythm = (0.0, 0.4, 0.8, 1.2)
    knocks("noise_loud", rhythm)
    # Onze décibels plus bas : on l'entend sans monter le son. Le bruit ordinaire, lui, est à mi-chemin.
    knocks("noise_soft", rhythm, level=0.28)
    knocks("noise_usual", rhythm, level=0.53)
    notes("noise_high", 1318.5, (0.0, 0.65, 1.3), 0.45)
    notes("noise_low", 164.8, (0.0, 0.65, 1.3), 0.45, DEEP_FLUTE)
    knocks("noise_quick", [i * 0.13 for i in range(14)])
    knocks("noise_slow", (0.0, 0.85, 1.7))
    notes("noise_brief", 523.25, (0.0,), 0.14)
    notes("noise_held", 523.25, (0.0,), 1.8)
    trumpet("noise_trumpet_high", 1046.5, (0.0, 0.65, 1.3), 0.45)
    trumpet("noise_trumpet_low", 196.0, (0.0, 0.65, 1.3), 0.45)
    trumpet("noise_trumpet_brief", 466.16, (0.0,), 0.16)
    trumpet("noise_trumpet_held", 466.16, (0.0,), 1.8)


def brass(freq, held):
    """Une note de trompette."""

    def sound(t):
        level = min(1.0, t / 0.025) * min(1.0, max(0.0, 0.94 * held - t) / 0.05) * (0.78 + 0.22 * math.exp(-t / 0.12))
        bright = 0.55 + 0.45 * math.exp(-t / 0.20)
        return level * sum(amp * bright ** (n - 1) * math.sin(TAU * freq * n * t) for n, amp in ((1, 1.0), (2, 0.8), (3, 0.6), (4, 0.4), (5, 0.25), (6, 0.12)))

    return sound


def trumpet(name, freq, starts, held):
    track = Track(1.9)
    for start in starts:
        track.add(start, held, brass(freq, held))
    track.save(name)


def tune(name, line, pace):
    """Un air à la trompette. [line] : hauteur en demi-tons au-dessus du do grave, durée en temps ; [pace] : temps par minute."""
    beat = 60 / pace
    track = Track(sum(length for _, length in line) * beat + 0.25)
    start = 0.0
    for tone, length in line:
        held = length * beat
        track.add(start, held, brass(261.63 * 2 ** (tone / 12), held))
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


for make in (nuances, tunes):
    make()
