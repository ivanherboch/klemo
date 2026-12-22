#!/usr/bin/env python3
"""Génère les 35 clips audio de sons purs français pour Klémo (étapes 1 à 6).

Utilise Piper (modèle fr_FR-siwis-medium, licence CC BY 4.0) en mode phonèmes IPA bruts
(sans passer par la graphie, qui ferait lire le nom des lettres comme « é accent aigu »).
Chaque WAV est rogné (marge 30 ms, fondu 10 ms) et normalisé à -3 dBFS.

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

# 35 sons purs du français : (nom_sans_ext, phonèmes_ipa, length_scale, note)
# Les occlusives sourdes/sonores (/p, t, d, b, k, g/) et certaines fricatives brèves utilisent une
# variante minimale avec schwa court pour rester audibles isolément dans Piper ; à valider à l'oreille.
CLIPS: list[tuple[str, list[str], float, str]] = [
    # --- Voyelles (15) ---
    ("clip_son_a", ["ˈ", "a", "ː"], 1.35, "voyelle /a/ (a)"),
    ("clip_son_i", ["ˈ", "i", "ː"], 1.35, "voyelle /i/ (i, y)"),
    ("clip_son_o", ["ˈ", "o", "ː"], 1.35, "voyelle /o/ (o, au, eau)"),
    ("clip_son_u", ["ˈ", "y", "ː"], 1.35, "voyelle /y/ (u)"),
    ("clip_son_e_aigu", ["ˈ", "e", "ː"], 1.35, "voyelle /e/ (é, er, ez)"),
    ("clip_son_e", ["ˈ", "ə", "ː"], 1.30, "voyelle /ə/ (e)"),
    ("clip_son_ou", ["ˈ", "u", "ː"], 1.35, "voyelle /u/ (ou)"),
    ("clip_son_e_grave", ["ˈ", "ɛ", "ː"], 1.35, "voyelle /ɛ/ (è, ê, ai, ei, et)"),
    ("clip_son_eu", ["ˈ", "ø", "ː"], 1.35, "voyelle /ø/ (eu, œu)"),
    ("clip_son_on", ["ˈ", "ɔ", "̃", "ː"], 1.35, "nasale /ɔ̃/ (on, om)"),
    ("clip_son_an", ["ˈ", "ɑ", "̃", "ː"], 1.35, "nasale /ɑ̃/ (an, am, en, em)"),
    ("clip_son_in", ["ˈ", "ɛ", "̃", "ː"], 1.35, "nasale /ɛ̃/ (in, im, ain, ein)"),
    ("clip_son_un", ["ˈ", "œ", "̃", "ː"], 1.35, "nasale /œ̃/ (un)"),
    ("clip_son_oi", ["w", "ˈ", "a", "ː"], 1.25, "diphtongue /wa/ (oi)"),
    ("clip_son_oin", ["w", "ˈ", "ɛ", "̃", "ː"], 1.25, "diphtongue /wɛ̃/ (oin)"),

    # --- Consonnes continues & liquides (10) ---
    ("clip_son_l", ["l", "ː", "l", "ː"], 1.45, "consonne continue /l/"),
    ("clip_son_m", ["m", "ː", "m", "ː"], 1.45, "consonne continue /m/"),
    ("clip_son_r", ["ʁ", "ː", "ʁ", "ː"], 1.45, "consonne continue /ʁ/"),
    ("clip_son_s", ["s", "ː", "s", "ː"], 1.45, "consonne continue /s/ (s, ss, c doux, ç)"),
    ("clip_son_f", ["f", "ː", "f", "ː"], 1.45, "consonne continue /f/ (f, ph)"),
    ("clip_son_n", ["n", "ː", "n", "ː"], 1.45, "consonne continue /n/"),
    ("clip_son_ch", ["ʃ", "ː", "ʃ", "ː", "ʃ", "ː"], 1.65, "consonne continue /ʃ/ (ch)"),
    ("clip_son_v", ["v", "ː", "v", "ː"], 1.45, "consonne continue /v/"),
    ("clip_son_j", ["ʒ", "ː", "ʒ", "ː"], 1.45, "consonne continue /ʒ/ (j, g doux, ge)"),
    ("clip_son_z", ["z", "ː", "z", "ː"], 1.45, "consonne continue /z/ (z, s=[z])"),

    # --- Consonnes occlusives (6) ---
    ("clip_son_p", ["p", "ə"], 0.85, "occlusive /p/ (variante minimale /pə/)"),
    ("clip_son_t", ["t", "ə"], 0.85, "occlusive /t/ (variante minimale /tə/)"),
    ("clip_son_d", ["d", "ə"], 0.85, "occlusive /d/ (variante minimale /də/)"),
    ("clip_son_b", ["b", "ə"], 0.85, "occlusive /b/ (variante minimale /bə/)"),
    ("clip_son_k", ["k", "ə"], 0.85, "occlusive /k/ (c dur, k, qu — variante /kə/)"),
    ("clip_son_g", ["ɡ", "ə"], 0.85, "occlusive /ɡ/ (g dur, gu — variante /ɡə/)"),

    # --- Complexes & semi-voyelles (4) ---
    ("clip_son_gn", ["ɲ", "ə"], 1.15, "nasale palatale /ɲ/ (gn)"),
    ("clip_son_ill", ["j", "ˈ", "ə"], 1.05, "semi-voyelle /j/ (ill, ail, eil, y)"),
    ("clip_son_w", ["w", "ˈ", "ə"], 1.05, "semi-voyelle /w/ (w)"),
    ("clip_son_x", ["k", "s", "ː"], 1.25, "groupe /ks/ (x)"),
]


def trim_and_normalize(samples: np.ndarray, sample_rate: int) -> np.ndarray:
    if samples.size == 0:
        return samples
    audio = np.asarray(samples, dtype=np.float32).flatten()
    peak = float(np.max(np.abs(audio)))
    if peak < 1e-5:
        return np.zeros(0, dtype=np.float32)
    threshold = peak * 0.02
    active = np.flatnonzero(np.abs(audio) > threshold)
    if active.size == 0:
        return np.zeros(0, dtype=np.float32)
    margin = int(sample_rate * 0.030)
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
    id_map = voice.config.phoneme_id_map

    # Repli sûr pour /œ̃/ si absent du dictionnaire du modèle (fusion vers /ɛ̃/).
    failures: list[str] = []
    print(f"Modèle : {model_path.name} ({sr} Hz) — {len(CLIPS)} sons")
    for name, phonemes, length_scale, note in CLIPS:
        used_ph = list(phonemes)
        if any(p not in id_map for p in used_ph):
            # Repli standard français septentrional pour /œ̃/ -> /ɛ̃/
            used_ph = [p if p != "œ" else "ɛ" for p in used_ph]
            note += " [repli /ɛ̃/]"
        raw = synthesize_phonemes(voice, used_ph, length_scale)
        audio = trim_and_normalize(raw, sr)
        dur, rms_db, peak_db = metrics(audio, sr)
        if dur < 0.14:
            raw = synthesize_phonemes(voice, used_ph + used_ph, max(length_scale, 1.5))
            audio = trim_and_normalize(raw, sr)
            dur, rms_db, peak_db = metrics(audio, sr)
        out_path = OUT_DIR / f"{name}.wav"
        write_wav_pcm16(out_path, audio, sr)
        ok = (0.12 <= dur <= 1.50) and (rms_db > -35.0) and (peak_db <= -0.1)
        if not ok:
            failures.append(f"{name}: dur={dur:.3f}s rms={rms_db:.1f}dB peak={peak_db:.1f}dB")
        print(f"  {name:<18} {dur:>5.2f}s {rms_db:>6.1f}dB  {'OK' if ok else 'CHECK'}  ({note})")

    if failures:
        print("Avertissements :", failures, file=sys.stderr)
        return 2
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
