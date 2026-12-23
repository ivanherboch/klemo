#!/usr/bin/env python3
"""Génère les 35 clips audio français propres pour Klémo (étapes 1 à 6).

Utilise Piper (modèle fr_FR-siwis-medium, licence CC BY 4.0) via `voice.phonemize(text)`
sur des graphies françaises naturelles et non ambiguës (ex. « air » pour R, « aisse » pour S,
« èfe » pour F), au lieu de suites IPA hors-distribution qui déformaient les consonnes.
Chaque WAV est rogné doucement (seuil 1,5 %, marge 35 ms, fondu 10 ms) et normalisé à -3 dBFS.

Usage :
    /home/antigravity/.klemo-tts-venv/bin/python scripts/gen_sound_clips.py
"""
from __future__ import annotations

import math
import sys
import wave
from pathlib import Path

import numpy as np
from piper_tts import PiperVoice
from piper_tts.config import SynthesisConfig

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "app" / "src" / "main" / "res" / "raw"
DEFAULT_MODEL = Path.home() / ".klemo-tts" / "fr_FR-siwis-medium.onnx"

# 35 sons/lettres du français : (nom_sans_ext, texte_ou_None, phonemes_override_ou_None, length_scale, note)
CLIPS: list[tuple[str, str | None, list[str] | None, float, str]] = [
    # --- Voyelles (15) ---
    ("clip_son_a", "a", None, 1.25, "voyelle /a/ (a)"),
    ("clip_son_i", "i", None, 1.25, "voyelle /i/ (i, y)"),
    ("clip_son_o", "eau", None, 1.25, "voyelle /o/ (o, au, eau)"),
    ("clip_son_u", "u", None, 1.25, "voyelle /y/ (u)"),
    ("clip_son_e_aigu", "hé", None, 1.25, "voyelle /e/ (é, er, ez)"),
    ("clip_son_e", "euh", None, 1.25, "voyelle /ə/ (e)"),
    ("clip_son_ou", "où", None, 1.25, "voyelle /u/ (ou)"),
    ("clip_son_e_grave", "haie", None, 1.25, "voyelle /ɛ/ (è, ê, ai, ei, et)"),
    ("clip_son_eu", "eux", None, 1.25, "voyelle /ø/ (eu, œu)"),
    ("clip_son_on", "on", None, 1.25, "nasale /ɔ̃/ (on, om)"),
    ("clip_son_an", "an", None, 1.25, "nasale /ɑ̃/ (an, am, en, em)"),
    ("clip_son_in", "hein", None, 1.25, "nasale /ɛ̃/ (in, im, ain, ein)"),
    ("clip_son_un", "un", None, 1.25, "nasale /œ̃/ (un)"),
    ("clip_son_oi", "oie", None, 1.20, "diphtongue /wa/ (oi)"),
    ("clip_son_oin", "ouin", None, 1.20, "diphtongue /wɛ̃/ (oin)"),

    # --- Consonnes (17) ---
    ("clip_son_l", "aile", None, 1.15, "consonne /l/ -> « aile »"),
    ("clip_son_m", "aime", None, 1.15, "consonne /m/ -> « aime »"),
    ("clip_son_r", "air", None, 1.15, "consonne /ʁ/ -> « air »"),
    ("clip_son_s", "aisse", None, 1.15, "consonne /s/ -> « aisse »"),
    ("clip_son_f", "èfe", None, 1.15, "consonne /f/ -> « èfe » (/ɛf/)"),
    ("clip_son_n", "ène", None, 1.15, "consonne /n/ -> « ène »"),
    ("clip_son_v", "vé", None, 1.15, "consonne /v/ -> « vé »"),
    ("clip_son_j", "j'y", None, 1.15, "consonne /ʒ/ -> « j'y »"),
    ("clip_son_z", "zède", None, 1.15, "consonne /z/ -> « zède »"),
    ("clip_son_p", "pé", None, 1.15, "consonne /p/ -> « pé »"),
    ("clip_son_t", "thé", None, 1.15, "consonne /t/ -> « thé »"),
    ("clip_son_d", "dé", None, 1.15, "consonne /d/ -> « dé »"),
    ("clip_son_b", "bé", None, 1.15, "consonne /b/ -> « bé »"),
    ("clip_son_k", "cas", None, 1.15, "consonne /k/ -> « cas »"),
    ("clip_son_g", "gé", None, 1.15, "consonne /ɡ/ -> « gé »"),
    ("clip_son_w", "double vé", None, 1.15, "consonne /w/ -> « double vé »"),
    ("clip_son_x", "ixe", None, 1.15, "consonne /ks/ -> « ixe »"),

    # --- Digrammes / complexes (3) ---
    ("clip_son_ch", "cheu", None, 1.15, "digramme /ʃ/ -> « cheu »"),
    ("clip_son_gn", None, ["ɲ", "ˈ", "ø"], 1.15, "digramme /ɲ/ -> /ɲø/ explicite"),
    ("clip_son_ill", "yeux", None, 1.15, "semi-voyelle /j/ -> « yeux »"),
]


def trim_and_normalize(samples: np.ndarray, sample_rate: int) -> np.ndarray:
    if samples.size == 0:
        return samples
    audio = np.asarray(samples, dtype=np.float32).flatten()
    peak = float(np.max(np.abs(audio)))
    if peak < 1e-5:
        return np.zeros(0, dtype=np.float32)
    threshold = peak * 0.015
    active = np.flatnonzero(np.abs(audio) > threshold)
    if active.size == 0:
        return np.zeros(0, dtype=np.float32)
    margin = int(sample_rate * 0.035)
    start = max(0, int(active[0]) - margin)
    end = min(audio.size, int(active[-1]) + margin + 1)
    audio = audio[start:end].copy()
    target_peak = 10.0 ** (-3.0 / 20.0)
    cur_peak = float(np.max(np.abs(audio)))
    if cur_peak > 1e-5:
        audio *= target_peak / cur_peak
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
    print(f"Modèle : {model_path.name} ({sr} Hz) — {len(CLIPS)} clips")
    for name, text, ph_override, length_scale, note in CLIPS:
        if ph_override is not None:
            used_ph = list(ph_override)
        else:
            assert text is not None
            sents = voice.phonemize(text)
            used_ph = [p for s in sents for p in s]
        raw = synthesize_phonemes(voice, used_ph, length_scale)
        audio = trim_and_normalize(raw, sr)
        dur, rms_db, peak_db = metrics(audio, sr)
        out_path = OUT_DIR / f"{name}.wav"
        write_wav_pcm16(out_path, audio, sr)
        ok = (0.15 <= dur <= 1.50) and (rms_db > -35.0) and (peak_db <= -0.1)
        if not ok:
            failures.append(f"{name}: dur={dur:.3f}s rms={rms_db:.1f}dB peak={peak_db:.1f}dB")
        print(f"  {name:<18} {''.join(used_ph):<12} {dur:>5.2f}s {rms_db:>6.1f}dB  {'OK' if ok else 'CHECK'}  ({note})")

    if failures:
        print("Avertissements :", failures, file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
