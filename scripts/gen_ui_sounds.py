#!/usr/bin/env python3
"""Génère les 4 bruitages doux de Klémo (sons originaux, synthétisés, sans échantillon tiers).

    python3 scripts/gen_ui_sounds.py

Écrit app/src/main/res/raw/fx_*.wav (mono, 22,05 kHz, 16 bits). Bibliothèque standard uniquement.
Volumes volontairement bas : les bruitages accompagnent la voix de Léo, ils ne la couvrent jamais.
"""
import math
import struct
import wave
from pathlib import Path

RATE = 22_050
OUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"


def note(freq, start, length, gain, partials=((1, 1.0), (4, 0.18), (10, 0.04)), glide=0.0):
    """Lame de marimba : attaque de 4 ms puis décroissance exponentielle."""
    return freq, start, length, gain, partials, glide


def render(notes, total):
    buf = [0.0] * int(total * RATE)
    for freq, start, length, gain, partials, glide in notes:
        first = int(start * RATE)
        phase = 0.0
        for i in range(int(length * RATE)):
            if first + i >= len(buf):
                break
            t = i / RATE
            phase += 2 * math.pi * freq * (1 + glide * t / length) / RATE
            attack = min(1.0, t / 0.004)
            for mult, amp in partials:
                decay = math.exp(-t * (5.0 + 2.2 * mult) / length)
                buf[first + i] += gain * amp * attack * decay * math.sin(phase * mult)
    fade = int(0.02 * RATE)
    for i in range(fade):
        buf[-1 - i] *= i / fade
    return buf


def save(name, buf):
    path = OUT / f"{name}.wav"
    with wave.open(str(path), "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(RATE)
        f.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32_000)) for v in buf))
    print(f"{path.name} : {len(buf) / RATE:.2f} s, crête {max(abs(v) for v in buf):.2f}")


# Appui : petite bulle qui remonte.
save("fx_tap", render([note(420, 0.0, 0.09, 0.45, ((1, 1.0),), glide=0.5)], 0.10))
# Réussite : trois notes montantes (do, mi, sol).
save("fx_success", render([note(523.25, 0.0, 0.45, 0.40), note(659.25, 0.10, 0.45, 0.40), note(783.99, 0.20, 0.55, 0.45)], 0.78))
# À réessayer : deux notes graves et rondes, jamais un « buzz ».
save("fx_retry", render([note(311.13, 0.0, 0.30, 0.34, ((1, 1.0), (2, 0.12))), note(277.18, 0.14, 0.36, 0.34, ((1, 1.0), (2, 0.12)))], 0.52))
# Fin de séance : petite fanfare (do, mi, sol, do aigu + accord).
save("fx_party", render([
    note(523.25, 0.00, 0.40, 0.32), note(659.25, 0.13, 0.40, 0.32), note(783.99, 0.26, 0.40, 0.32),
    note(1046.5, 0.42, 0.90, 0.36), note(783.99, 0.42, 0.90, 0.18), note(659.25, 0.42, 0.90, 0.14),
], 1.35))
