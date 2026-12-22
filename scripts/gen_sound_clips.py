#!/usr/bin/env python3
"""Génère les 10 clips audio de phonèmes français pour le prototype voix de Klémo (étape 1).

Utilise Piper (modèle fr_FR-siwis-medium, licence CC BY 4.0) en mode phonèmes IPA bruts
(sans passer par la graphie, qui ferait lire le nom des lettres comme « é accent aigu »).
Chaque WAV est rogné (marge de 30 ms, fondu de 10 ms) et normalisé à -3 dBFS.

Usage :
    /home/antigravity/.klemo-tts-venv/bin/python scripts/gen_sound_clips.py
"""

from __future__ import annotations

import math
import struct
import sys
import wave
from pathlib import Path

import numpy as np
from piper_tts import PiperVoice
from piper_tts.config import SynthesisConfig

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "app" / "src" / "main" / "res" / "raw"
DEFAULT_MODEL = Path.home() / ".klemo-tts" / "fr_FR-siwis-medium.onnx"

# (nom_fichier_sans_ext, liste_phonèmes_ipa, length_scale, note)
# Les consonnes constrictives/nasales/liquides sont prolongées (ː) pour être bien audibles isolément.
# Les phonèmes sans voyelle qui resteraient trop brefs ou silencieux peuvent être générés avec une
# variante minimale, consignée dans le rapport de génération.
CLIPS: list[tuple[str, list[str], float, str]] = [
    ("clip_son_a", ["ˈ", "a", "ː"], 1.35, "voyelle /a/"),
    ("clip_son_i", ["ˈ", "i", "ː"], 1.35, "voyelle /i/"),
    ("clip_son_e_aigu", ["ˈ", "e", "ː"], 1.35, "voyelle /e/ (é)"),
    ("clip_son_l", ["l", "ː", "l", "ː"], 1.45, "consonne continue /l/"),
    ("clip_son_m", ["m", "ː", "m", "ː"], 1.45, "consonne continue /m/"),
    ("clip_son_r", ["ʁ", "ː", "ʁ", "ː"], 1.45, "consonne continue /ʁ/"),
    ("clip_son_s", ["s", "ː", "s", "ː"], 1.45, "consonne continue /s/"),
    ("clip_son_ch", ["ʃ", "ː", "ʃ", "ː"], 1.45, "consonne continue /ʃ/ (ch)"),
    ("clip_son_p", ["p", "ə"], 0.85, "occlusive /p/ (variante minimale /pə/ — à vérifier à l'oreille)"),
    ("clip_son_ou", ["ˈ", "u", "ː"], 1.35, "voyelle /u/ (ou)"),
]


def trim_and_normalize(samples: np.ndarray, sample_rate: int) -> np.ndarray:
    """Rogne les silences (marge 30 ms), applique un fondu 10 ms et normalise le pic à -3 dBFS."""
    if samples.size == 0:
        return samples
    audio = np.asarray(samples, dtype=np.float32).flatten()
    peak = float(np.max(np.abs(audio)))
    if peak < 1e-5:
        return np.zeros(0, dtype=np.float32)

    # Seuil de détection d'activité : 2 % du pic (≈ -34 dB sous le pic).
    threshold = peak * 0.02
    active = np.flatnonzero(np.abs(audio) > threshold)
    if active.size == 0:
        return np.zeros(0, dtype=np.float32)

    margin = int(sample_rate * 0.030)
    start = max(0, int(active[0]) - margin)
    end = min(audio.size, int(active[-1]) + margin + 1)
    audio = audio[start:end].copy()

    # Normalisation du pic à -3 dBFS (≈ 0,7079).
    target_peak = 10.0 ** (-3.0 / 20.0)
    cur_peak = float(np.max(np.abs(audio)))
    if cur_peak > 1e-5:
        audio *= target_peak / cur_peak

    # Fondu linéaire de 10 ms en début et fin pour éviter tout clic.
    fade_len = min(int(sample_rate * 0.010), audio.size // 4)
    if fade_len > 0:
        ramp = np.linspace(0.0, 1.0, fade_len, dtype=np.float32)
        audio[:fade_len] *= ramp
        audio[-fade_len:] *= ramp[::-1]

    return np.clip(audio, -1.0, 1.0)


def write_wav_pcm16(path: Path, samples: np.ndarray, sample_rate: int) -> None:
    pcm = (samples * 32767.0).astype("<i2")
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sample_rate)
        wf.writeframes(pcm.tobytes())


def synthesize_phonemes(voice: PiperVoice, phonemes: list[str], length_scale: float) -> np.ndarray:
    ids = voice.phonemes_to_ids(phonemes)
    cfg = SynthesisConfig(length_scale=length_scale, noise_scale=0.35, noise_w_scale=0.5)
    result = voice.phoneme_ids_to_audio(ids, syn_config=cfg)
    if isinstance(result, tuple):
        result = result[0]
    return np.asarray(result, dtype=np.float32)


def metrics(samples: np.ndarray, sample_rate: int) -> tuple[float, float, float]:
    dur = samples.size / sample_rate
    rms = float(np.sqrt(np.mean(samples.astype(np.float64) ** 2))) if samples.size else 0.0
    peak = float(np.max(np.abs(samples))) if samples.size else 0.0
    rms_db = 20.0 * math.log10(max(rms, 1e-9))
    peak_db = 20.0 * math.log10(max(peak, 1e-9))
    return dur, rms_db, peak_db


def main() -> int:
    model_path = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_MODEL
    if not model_path.is_file():
        print(f"Modèle introuvable : {model_path}", file=sys.stderr)
        return 1

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    voice = PiperVoice.load(str(model_path))
    sr = voice.config.sample_rate

    failures: list[str] = []
    print(f"Modèle : {model_path.name} ({sr} Hz)")
    print(f"{'Clip':<20} {'Phonèmes':<18} {'Durée':>7} {'RMS':>8} {'Pic':>8} {'Octets':>8}  Statut")
    print("-" * 88)

    for name, phonemes, length_scale, note in CLIPS:
        raw = synthesize_phonemes(voice, phonemes, length_scale)
        audio = trim_and_normalize(raw, sr)
        dur, rms_db, peak_db = metrics(audio, sr)

        # Pour les sons continus éventuellement trop brefs, tenter une longueur supérieure.
        if dur < 0.15 and name != "clip_son_p":
            raw = synthesize_phonemes(voice, phonemes + phonemes, max(length_scale, 1.8))
            audio = trim_and_normalize(raw, sr)
            dur, rms_db, peak_db = metrics(audio, sr)

        out_path = OUT_DIR / f"{name}.wav"
        write_wav_pcm16(out_path, audio, sr)
        size = out_path.stat().st_size

        ok = (0.15 <= dur <= 1.50) and (rms_db > -35.0) and (peak_db <= -0.1)
        status = "OK" if ok else "À VÉRIFIER"
        if not ok:
            failures.append(f"{name}: dur={dur:.3f}s rms={rms_db:.1f}dBFS peak={peak_db:.1f}dBFS")

        print(f"{name:<20} {' '.join(phonemes):<18} {dur:>6.2f}s {rms_db:>7.1f}d {peak_db:>7.1f}d {size:>8}  {status}  ({note})")

    if failures:
        print("\nAvertissements :")
        for f in failures:
            print(f"  - {f}")
        return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
