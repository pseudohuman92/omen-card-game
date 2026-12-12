#!/usr/bin/env python3
"""OMEN Original Dark Low Fantasy Soundtrack Composer & Mastering Pipeline.

Deterministically synthesizes, mixes, masters, and encodes OMEN's 8 seamless
looping soundtrack themes and 2 non-looping outcome stingers as 48 kHz stereo
Ogg Vorbis assets in ``Client/assets/music/``.

Usage:
    python3 Scripts/compose_soundtrack.py
    python3 Scripts/compose_soundtrack.py --track omen_dead_signal
    python3 Scripts/compose_soundtrack.py --out-dir /tmp/music_preview --keep-wav

Requires Python 3.10+, NumPy, SciPy, and ``ffmpeg`` (with ``libvorbis``).
"""

from __future__ import annotations

import argparse
import json
import math
import subprocess
import tempfile
import wave
from dataclasses import dataclass
from pathlib import Path
from typing import Callable

import numpy as np
from scipy.signal import butter, sosfilt

SAMPLE_RATE = 48_000
TARGET_LUFS = -16.0
PEAK_CEILING_DBFS = -1.6  # Leaves headroom for Vorbis lossy encoding (stays <= -1.0 dBFS)
VORBIS_QUALITY = "3.5"

REPO_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_OUT_DIR = REPO_ROOT / "Client" / "assets" / "music"


@dataclass(frozen=True)
class TrackSpec:
    slug: str
    title: str
    role: str
    key: str
    bpm: int
    bars: int
    bar_beats: int
    loop: bool
    seed: int
    target_lufs: float = TARGET_LUFS

    @property
    def filename(self) -> str:
        return f"{self.slug}.ogg"

    @property
    def beat_count(self) -> int:
        return self.bars * self.bar_beats

    @property
    def duration_seconds(self) -> float:
        return self.bars * self.bar_beats * (60.0 / self.bpm)


TRACK_SPECS: tuple[TrackSpec, ...] = (
    TrackSpec(
        slug="omen_dead_signal",
        title="The Shattered Omen",
        role="Main Theme (Main Menu / Login / Default)",
        key="D Phrygian",
        bpm=78,
        bars=32,
        bar_beats=4,
        loop=True,
        seed=920017,
    ),
    TrackSpec(
        slug="omen_ledger_archive",
        title="The Ledger & The Archive",
        role="DeckBuilder / Store / Collection",
        key="A Dorian",
        bpm=84,
        bars=24,
        bar_beats=4,
        loop=True,
        seed=920023,
    ),
    TrackSpec(
        slug="omen_ash_and_iron",
        title="Ash & Iron",
        role="Battlefield Theme I (Industrial / Ash & Aegis)",
        key="E Phrygian",
        bpm=104,
        bars=32,
        bar_beats=4,
        loop=True,
        seed=920031,
    ),
    TrackSpec(
        slug="omen_mycelium_veil",
        title="Mycelium & Veil",
        role="Battlefield Theme II (Organic Occult / Strain & Covenant)",
        key="C# Minor",
        bpm=92,
        bars=24,
        bar_beats=4,
        loop=True,
        seed=920047,
    ),
    TrackSpec(
        slug="omen_parallax_horizon",
        title="Parallax Horizon",
        role="Battlefield Theme III (Crystalline / Parallax)",
        key="F# Dorian",
        bpm=110,
        bars=28,
        bar_beats=4,
        loop=True,
        seed=920059,
    ),
    TrackSpec(
        slug="omen_final_reckoning",
        title="Final Reckoning",
        role="High-Tension / Low-Health Adaptive Layer (<=10 Health)",
        key="D Phrygian",
        bpm=124,
        bars=24,
        bar_beats=4,
        loop=True,
        seed=920071,
        target_lufs=-15.5,
    ),
    TrackSpec(
        slug="omen_the_conclave",
        title="The Conclave",
        role="Draft / Sealed / Tournament Run",
        key="G Minor",
        bpm=96,
        bars=24,
        bar_beats=4,
        loop=True,
        seed=920083,
    ),
    TrackSpec(
        slug="omen_sanctum_codex",
        title="The Sanctum",
        role="Lore Codex / Quiet Menu Ambience",
        key="B Phrygian",
        bpm=68,
        bars=20,
        bar_beats=4,
        loop=True,
        seed=920097,
        target_lufs=-17.0,
    ),
    TrackSpec(
        slug="omen_victory_fanfare",
        title="Victory Fanfare",
        role="PostGameSummary Victory Stinger (Non-Looping)",
        key="D Minor -> D Major",
        bpm=96,
        bars=4,
        bar_beats=4,
        loop=False,
        seed=920113,
        target_lufs=-15.0,
    ),
    TrackSpec(
        slug="omen_defeat_dirge",
        title="Defeat Dirge",
        role="PostGameSummary Defeat Stinger (Non-Looping)",
        key="D Phrygian",
        bpm=72,
        bars=3,
        bar_beats=4,
        loop=False,
        seed=920129,
        target_lufs=-15.5,
    ),
)


# ---------------------------------------------------------------------------
# Core DSP utilities & Synthesis Engine
# ---------------------------------------------------------------------------


def midi_to_hz(midi: float) -> float:
    return 440.0 * (2.0 ** ((midi - 69.0) / 12.0))


def timeline(seconds: float) -> np.ndarray:
    n = max(1, round(seconds * SAMPLE_RATE))
    return np.arange(n, dtype=np.float32) / SAMPLE_RATE


def soft_envelope(t: np.ndarray, duration: float, attack: float, release: float) -> np.ndarray:
    atk = max(attack, 1e-4)
    rel = max(release, 1e-4)
    onset = np.clip(t / atk, 0.0, 1.0)
    exit_ = np.clip((duration - t) / rel, 0.0, 1.0)
    return (np.sin(onset * np.pi * 0.5) ** 2 * np.sin(exit_ * np.pi * 0.5) ** 2).astype(np.float32)


def exp_envelope(t: np.ndarray, attack: float, decay_rate: float) -> np.ndarray:
    atk = 1.0 - np.exp(-t / max(attack, 1e-4))
    return (atk * np.exp(-decay_rate * t)).astype(np.float32)


def lowpass(sig: np.ndarray, cutoff_hz: float, order: int = 2) -> np.ndarray:
    nyq = SAMPLE_RATE * 0.5
    hz = float(np.clip(cutoff_hz, 30.0, nyq * 0.92))
    sos = butter(order, hz, btype="lowpass", fs=SAMPLE_RATE, output="sos")
    return sosfilt(sos, sig).astype(np.float32)


def bandpass(sig: np.ndarray, low_hz: float, high_hz: float, order: int = 2) -> np.ndarray:
    nyq = SAMPLE_RATE * 0.5
    lo = float(np.clip(low_hz, 25.0, nyq * 0.85))
    hi = float(np.clip(high_hz, lo + 20.0, nyq * 0.94))
    sos = butter(order, [lo, hi], btype="bandpass", fs=SAMPLE_RATE, output="sos")
    return sosfilt(sos, sig).astype(np.float32)


def highpass(sig: np.ndarray, cutoff_hz: float, order: int = 2) -> np.ndarray:
    nyq = SAMPLE_RATE * 0.5
    hz = float(np.clip(cutoff_hz, 15.0, nyq * 0.9))
    sos = butter(order, hz, btype="highpass", fs=SAMPLE_RATE, output="sos")
    return sosfilt(sos, sig).astype(np.float32)


class MixBus:
    """Stereo mix bus with circular (seamless loop) or linear (stinger) placement."""

    def __init__(self, duration_seconds: float, loop: bool, seed: int) -> None:
        self.samples = round(duration_seconds * SAMPLE_RATE)
        self.length = self.samples / SAMPLE_RATE
        self.loop = loop
        self.rng = np.random.default_rng(seed)
        self.mix = np.zeros((self.samples, 2), dtype=np.float32)
        self.space = np.zeros((self.samples, 2), dtype=np.float32)

    def place(
        self,
        sound: np.ndarray,
        seconds: float,
        gain: float,
        pan: float = 0.0,
        space: float = 0.25,
    ) -> None:
        arr = np.asarray(sound, dtype=np.float32)
        if arr.ndim == 2:
            left_sig, right_sig = arr[:, 0], arr[:, 1]
        else:
            left_sig = right_sig = arr

        pan_c = float(np.clip(pan, -1.0, 1.0))
        lg = math.sqrt((1.0 - pan_c) * 0.5) * gain
        rg = math.sqrt((1.0 + pan_c) * 0.5) * gain

        if self.loop:
            start = round(seconds * SAMPLE_RATE) % self.samples
            frames = min(len(left_sig), self.samples)
            first = min(frames, self.samples - start)
            for target, amt in ((self.mix, 1.0), (self.space, space)):
                if amt == 0.0:
                    continue
                target[start : start + first, 0] += left_sig[:first] * (lg * amt)
                target[start : start + first, 1] += right_sig[:first] * (rg * amt)
                if first < frames:
                    rem = frames - first
                    target[:rem, 0] += left_sig[first:frames] * (lg * amt)
                    target[:rem, 1] += right_sig[first:frames] * (rg * amt)
        else:
            start = round(seconds * SAMPLE_RATE)
            if start >= self.samples:
                return
            if start < 0:
                left_sig = left_sig[-start:]
                right_sig = right_sig[-start:]
                start = 0
            frames = min(len(left_sig), self.samples - start)
            if frames <= 0:
                return
            for target, amt in ((self.mix, 1.0), (self.space, space)):
                if amt == 0.0:
                    continue
                target[start : start + frames, 0] += left_sig[:frames] * (lg * amt)
                target[start : start + frames, 1] += right_sig[:frames] * (rg * amt)

    def apply_reverb(self, decay: float = 0.72, damping_hz: float = 4200.0) -> None:
        """Apply lush diffused stereo hall reflections (circular for loops, linear for stingers)."""
        wet = np.zeros_like(self.space)
        # Prime-ratio delay tap times (seconds) for natural hall diffusion
        taps = (
            (0.037, 0.24, False),
            (0.067, 0.20, True),
            (0.113, 0.17, False),
            (0.179, 0.14, True),
            (0.263, 0.11, False),
            (0.389, 0.085, True),
            (0.571, 0.062, False),
            (0.827, 0.044, True),
            (1.193, 0.028, False),
        )
        filtered_space = np.empty_like(self.space)
        filtered_space[:, 0] = lowpass(self.space[:, 0], damping_hz, order=2)
        filtered_space[:, 1] = lowpass(self.space[:, 1], damping_hz, order=2)

        for delay_s, tap_gain, swap in taps:
            shift = round(delay_s * SAMPLE_RATE)
            g = tap_gain * decay
            src_l = filtered_space[:, 1] if swap else filtered_space[:, 0]
            src_r = filtered_space[:, 0] if swap else filtered_space[:, 1]
            if self.loop:
                wet[:, 0] += np.roll(src_l, shift) * g
                wet[:, 1] += np.roll(src_r, shift) * g
            else:
                if shift < self.samples:
                    wet[shift:, 0] += src_l[: self.samples - shift] * g
                    wet[shift:, 1] += src_r[: self.samples - shift] * g

        self.mix += wet

    def master(self, target_lufs: float = TARGET_LUFS) -> np.ndarray:
        """Master bus: DC/sub cleanup, warm saturation, K-weighted LUFS gain, ceiling limit, seam."""
        audio = self.mix.copy()
        audio[:, 0] = highpass(audio[:, 0], 28.0, order=2)
        audio[:, 1] = highpass(audio[:, 1], 28.0, order=2)
        audio -= audio.mean(axis=0)

        # Gentle analog-style glue saturation
        audio = np.tanh(audio * 1.15) / 1.15

        # Measure integrated loudness (K-weighted ITU-R BS.1770 approximation)
        current_lufs = measure_k_weighted_lufs(audio)
        gain_db = target_lufs - current_lufs
        gain_lin = 10.0 ** (gain_db / 20.0)
        audio *= gain_lin

        # Smooth soft-knee ceiling limiter capped at PEAK_CEILING_DBFS
        ceiling = 10.0 ** (PEAK_CEILING_DBFS / 20.0)
        knee = ceiling * 0.82
        mag = np.abs(audio)
        over = mag > knee
        if np.any(over):
            excess = (mag[over] - knee) / max(ceiling - knee, 1e-6)
            compressed = knee + (ceiling - knee) * np.tanh(excess)
            audio[over] = np.sign(audio[over]) * compressed

        peak = float(np.max(np.abs(audio)))
        if peak > ceiling:
            audio *= ceiling / peak

        if self.loop:
            # Sample-exact seamless loop join without altering musical phrasing
            join = min(round(0.045 * SAMPLE_RATE), self.samples // 4)
            correction = (audio[-1] - audio[0]).copy()
            ramp = np.linspace(0.0, 1.0, join, dtype=np.float32) ** 2
            audio[-join:] -= ramp[:, None] * correction
        else:
            # Clean fade-in (12ms) and fade-out (350ms) to exact silence
            fin = min(round(0.012 * SAMPLE_RATE), self.samples // 8)
            fout = min(round(0.35 * SAMPLE_RATE), self.samples // 4)
            audio[:fin] *= np.linspace(0.0, 1.0, fin, dtype=np.float32)[:, None]
            audio[-fout:] *= (np.linspace(1.0, 0.0, fout, dtype=np.float32) ** 2)[:, None]

        return np.clip(audio, -ceiling, ceiling).astype(np.float32)


def measure_k_weighted_lufs(stereo: np.ndarray) -> float:
    """Compute ITU-R BS.1770 K-weighted integrated loudness (LUFS) with gating."""
    # Stage 1: pre-filter high shelf approximation (boost >1.5 kHz by ~4 dB)
    # Stage 2: RLB high-pass at 38 Hz
    mono_sq = np.zeros(len(stereo), dtype=np.float64)
    for ch in range(stereo.shape[1]):
        x = stereo[:, ch].astype(np.float64)
        hp = butter(2, 38.0, btype="highpass", fs=SAMPLE_RATE, output="sos")
        y = sosfilt(hp, x)
        hs_hi = butter(2, 1680.0, btype="highpass", fs=SAMPLE_RATE, output="sos")
        y = y + 0.58 * sosfilt(hs_hi, y)
        mono_sq += y * y

    # 400ms gating blocks with 75% overlap
    block_n = round(0.4 * SAMPLE_RATE)
    hop_n = round(0.1 * SAMPLE_RATE)
    if len(mono_sq) < block_n:
        mean_sq = float(np.mean(mono_sq))
        return -0.691 + 10.0 * math.log10(max(mean_sq, 1e-12))

    powers = []
    for start in range(0, len(mono_sq) - block_n + 1, hop_n):
        p = float(np.mean(mono_sq[start : start + block_n]))
        if -0.691 + 10.0 * math.log10(max(p, 1e-12)) > -70.0:
            powers.append(p)
    if not powers:
        return -70.0
    ungated = sum(powers) / len(powers)
    rel_thresh_lufs = -0.691 + 10.0 * math.log10(max(ungated, 1e-12)) - 10.0
    gated = [p for p in powers if (-0.691 + 10.0 * math.log10(max(p, 1e-12))) >= rel_thresh_lufs]
    final_p = (sum(gated) / len(gated)) if gated else ungated
    return -0.691 + 10.0 * math.log10(max(final_p, 1e-12))


# ---------------------------------------------------------------------------
# Expressive Dark Low Fantasy Instrument Synthesizers
# ---------------------------------------------------------------------------


def synth_bowed_string(
    midi: float,
    duration: float,
    rng: np.random.Generator,
    brightness: float = 1.0,
    attack: float = 0.22,
    release: float = 0.35,
    vibrato_hz: float = 5.1,
    vibrato_cents: float = 11.0,
    spiccato: bool = False,
) -> np.ndarray:
    """Rich multi-voice bowed cello/viola/violin with rosin bow-noise and body resonance."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    if spiccato:
        env = exp_envelope(t, attack=0.008, decay_rate=10.5 / max(duration, 0.12))
        vib_depth = 0.0
    else:
        env = soft_envelope(t, duration, min(attack, duration * 0.45), min(release, duration * 0.45))
        vib_onset = np.clip(t / max(attack * 1.4, 0.15), 0.0, 1.0)
        vib_depth = (vibrato_cents / 1200.0) * math.log(2.0) * vib_onset

    sig = np.zeros_like(t)
    detunes = (-0.0032, 0.0, 0.0035)
    harmonics = 9 if f0 < 220 else (6 if f0 < 520 else 4)
    for idx, dt in enumerate(detunes):
        f = f0 * (1.0 + dt)
        phase_mod = vib_depth * np.sin(2.0 * np.pi * (vibrato_hz + idx * 0.17) * t + idx * 1.9)
        base_phase = 2.0 * np.pi * f * t + phase_mod * 6.0
        voice = np.zeros_like(t)
        for h in range(1, harmonics + 1):
            if h * f > SAMPLE_RATE * 0.42:
                break
            amp = (1.0 / (h ** (1.15 - 0.15 * brightness))) * (0.9 if h % 2 == 0 else 1.0)
            voice += amp * np.sin(h * base_phase + h * 0.27)
        sig += voice * (0.36 if idx == 1 else 0.32)

    # Rosin bow friction noise
    noise = rng.standard_normal(len(t)).astype(np.float32)
    rosin = bandpass(noise, 1400.0, 4800.0) * (0.045 if not spiccato else 0.09)
    sig = lowpass(sig, min(5200.0, f0 * (4.5 + 3.5 * brightness))) + rosin * env
    return (sig * env).astype(np.float32)


def synth_low_brass(
    midi: float,
    duration: float,
    attack: float = 0.16,
    release: float = 0.28,
    bite: float = 1.6,
) -> np.ndarray:
    """Warm, menacing dark low horn/trombone with dynamic brassiness."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    env = soft_envelope(t, duration, min(attack, duration * 0.4), min(release, duration * 0.45))
    # Subtle brass pitch settling on onset
    freq = f0 * (1.0 - 0.008 * np.exp(-26.0 * t))
    phase = 2.0 * np.pi * np.cumsum(freq, dtype=np.float64) / SAMPLE_RATE
    core = (
        0.55 * np.sin(phase)
        + 0.36 * np.sin(2.0 * phase + 0.1)
        + 0.24 * np.sin(3.0 * phase + 0.25)
        + 0.15 * np.sin(4.0 * phase + 0.4)
        + 0.09 * np.sin(5.0 * phase + 0.55)
    ).astype(np.float32)
    driven = np.tanh(core * (1.0 + bite * env))
    warm = lowpass(driven, min(2400.0, f0 * 6.2 + 300.0), order=2)
    return (warm * env).astype(np.float32)


def synth_dark_choir(
    midi: float,
    duration: float,
    rng: np.random.Generator,
    vowel: str = "u",
    attack: float = 0.85,
    release: float = 1.2,
) -> np.ndarray:
    """Spectral formant-filtered dark cathedral choir ensemble."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    env = soft_envelope(t, duration, min(attack, duration * 0.45), min(release, duration * 0.45))

    raw = np.zeros_like(t)
    for detune, ph in ((-0.0045, 0.2), (-0.0014, 1.3), (0.0018, 2.7), (0.0049, 4.1)):
        f = f0 * (1.0 + detune)
        vib = 0.004 * np.sin(2.0 * np.pi * (4.4 + detune * 120.0) * t + ph)
        p = 2.0 * np.pi * f * t + vib * 10.0
        for h in range(1, 10):
            if h * f > 3800.0:
                break
            raw += (1.0 / (h ** 0.95)) * np.sin(h * p + ph)
    raw *= 0.18

    formants = {
        "u": ((260.0, 420.0, 0.65), (680.0, 980.0, 0.35)),
        "o": ((380.0, 560.0, 0.60), (800.0, 1150.0, 0.40)),
        "a": ((560.0, 820.0, 0.55), (1020.0, 1450.0, 0.45)),
    }[vowel]
    shaped = np.zeros_like(t)
    for lo, hi, wt in formants:
        shaped += bandpass(raw, lo, hi, order=2) * wt

    breath = bandpass(rng.standard_normal(len(t)).astype(np.float32), 700.0, 2200.0) * 0.018
    return ((shaped * 2.2 + breath) * env).astype(np.float32)


def synth_dulcimer(midi: float, duration: float = 2.4, brightness: float = 0.8) -> np.ndarray:
    """Hammered dulcimer / dark prepared piano strike with stiff-string partials."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    sig = np.zeros_like(t)
    # Slight inharmonic stretch for taut metal strings
    partials = (
        (1.0, 1.0, 1.35),
        (2.002, 0.46 * brightness, 2.15),
        (3.009, 0.24 * brightness, 3.2),
        (4.022, 0.14 * brightness, 4.6),
        (5.041, 0.07 * brightness, 6.2),
    )
    for ratio, amp, dec in partials:
        if f0 * ratio < SAMPLE_RATE * 0.45:
            sig += amp * np.sin(2.0 * np.pi * f0 * ratio * t) * np.exp(-dec * t)
    # Hammer felt/wood transient
    hammer = np.sin(2.0 * np.pi * f0 * 6.5 * t) * np.exp(-65.0 * t) * 0.18
    atk = 1.0 - np.exp(-420.0 * t)
    tail = np.clip((duration - t) / 0.12, 0.0, 1.0)
    return ((sig + hammer) * atk * tail).astype(np.float32)


def synth_woodwind(
    midi: float,
    duration: float,
    rng: np.random.Generator,
    attack: float = 0.14,
    release: float = 0.22,
) -> np.ndarray:
    """Organic dark low woodwind (duduk / bass flute hybrid) with breath texture."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    env = soft_envelope(t, duration, min(attack, duration * 0.4), min(release, duration * 0.4))
    # Subtle expressive pitch scoop at onset + slow vibrato
    pitch_curve = 1.0 - 0.015 * np.exp(-14.0 * t) + 0.0055 * np.sin(2.0 * np.pi * 4.8 * t) * np.clip(t / 0.3, 0.0, 1.0)
    phase = 2.0 * np.pi * np.cumsum(f0 * pitch_curve, dtype=np.float64) / SAMPLE_RATE
    # Odd harmonics dominant for hollow wooden bore
    bore = (
        0.68 * np.sin(phase)
        + 0.16 * np.sin(2.0 * phase + 0.2)
        + 0.28 * np.sin(3.0 * phase + 0.4)
        + 0.07 * np.sin(4.0 * phase)
        + 0.11 * np.sin(5.0 * phase + 0.7)
    ).astype(np.float32)
    bore = lowpass(bore, min(2800.0, f0 * 5.5))
    breath = bandpass(rng.standard_normal(len(t)).astype(np.float32), f0 * 1.5, min(4200.0, f0 * 7.0)) * 0.055
    return ((bore + breath) * env).astype(np.float32)


def synth_crystal_arp(midi: float, duration: float = 1.2) -> np.ndarray:
    """Crystalline FM glass/bell pulse for Parallax Horizon."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    mod_idx = 1.9 * np.exp(-5.5 * t)
    mod = mod_idx * np.sin(2.0 * np.pi * f0 * 2.0 * t)
    carrier = np.sin(2.0 * np.pi * f0 * t + mod) * np.exp(-2.8 * t)
    shimmer = 0.25 * np.sin(2.0 * np.pi * f0 * 3.004 * t) * np.exp(-5.2 * t)
    atk = 1.0 - np.exp(-500.0 * t)
    return ((carrier + shimmer) * atk).astype(np.float32)


def synth_pizzicato(midi: float, duration: float = 0.75) -> np.ndarray:
    """Woody plucked double-bass / cello pizzicato."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    freq = f0 * (1.0 + 0.018 * np.exp(-42.0 * t))
    phase = 2.0 * np.pi * np.cumsum(freq, dtype=np.float64) / SAMPLE_RATE
    tone = (
        0.72 * np.sin(phase)
        + 0.34 * np.sin(2.0 * phase + 0.3) * np.exp(-3.0 * t)
        + 0.18 * np.sin(3.0 * phase + 0.6) * np.exp(-6.0 * t)
    ).astype(np.float32)
    return (tone * exp_envelope(t, 0.004, 5.2)).astype(np.float32)


def synth_bass_pulse(midi: float, duration: float = 0.85, drive: float = 1.35) -> np.ndarray:
    """Taut low analog/sub bass pulse."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    phase = 2.0 * np.pi * f0 * t + 0.4 * (1.0 - np.exp(-22.0 * t))
    tone = np.sin(phase) + 0.28 * np.sin(2.0 * phase + 0.25) + 0.12 * np.sin(3.0 * phase)
    return (np.tanh(tone * drive) * exp_envelope(t, 0.008, 4.0)).astype(np.float32)


def synth_drone(midi: float, length: float, harmonics: tuple[float, ...] = (0.65, 0.24, 0.11)) -> np.ndarray:
    """Phase-locked periodic drone that loops with exact zero phase discontinuity."""
    n = round(length * SAMPLE_RATE)
    t = np.arange(n, dtype=np.float64) / SAMPLE_RATE
    cycles = max(1, round(midi_to_hz(midi) * length))
    phase = 2.0 * np.pi * cycles * t / length
    sway = 0.80 + 0.20 * np.sin(2.0 * np.pi * 2.0 * t / length)
    out = np.zeros(n, dtype=np.float64)
    for idx, amp in enumerate(harmonics, 1):
        out += amp * np.sin(idx * phase + idx * 0.2)
    return (out * sway).astype(np.float32)


def synth_war_drum(rng: np.random.Generator, pitch_hz: float = 52.0, duration: float = 0.58) -> np.ndarray:
    """Deep resonant war-drum / taiko hit."""
    t = timeline(duration)
    freq = pitch_hz + (pitch_hz * 1.9) * np.exp(-26.0 * t)
    phase = 2.0 * np.pi * np.cumsum(freq, dtype=np.float64) / SAMPLE_RATE
    body = np.sin(phase) * np.exp(-7.5 * t) * (1.0 - np.exp(-280.0 * t))
    mallet = lowpass(rng.standard_normal(len(t)).astype(np.float32), 750.0) * np.exp(-42.0 * t) * 0.35
    return np.tanh((body + mallet) * 1.25).astype(np.float32)


def synth_hand_drum(rng: np.random.Generator, style: str = "bass") -> np.ndarray:
    """Organic hand-drum (bass / muted tone / sharp slap)."""
    dur = 0.36 if style == "bass" else 0.22
    t = timeline(dur)
    if style == "bass":
        freq = 78.0 + 75.0 * np.exp(-32.0 * t)
        phase = 2.0 * np.pi * np.cumsum(freq, dtype=np.float64) / SAMPLE_RATE
        sig = np.sin(phase) * np.exp(-12.0 * t)
    elif style == "tone":
        freq = 165.0 + 60.0 * np.exp(-45.0 * t)
        phase = 2.0 * np.pi * np.cumsum(freq, dtype=np.float64) / SAMPLE_RATE
        sig = (np.sin(phase) + 0.35 * np.sin(2.4 * phase)) * np.exp(-19.0 * t)
    else:  # slap
        noise = bandpass(rng.standard_normal(len(t)).astype(np.float32), 950.0, 3800.0)
        sig = noise * np.exp(-34.0 * t) * 0.75 + np.sin(2.0 * np.pi * 310.0 * t) * np.exp(-28.0 * t) * 0.35
    return (sig * (1.0 - np.exp(-400.0 * t))).astype(np.float32)


def synth_dry_snare(rng: np.random.Generator) -> np.ndarray:
    t = timeline(0.32)
    noise = bandpass(rng.standard_normal(len(t)).astype(np.float32), 820.0, 5200.0)
    shell = np.sin(2.0 * np.pi * 192.0 * t) * np.exp(-18.0 * t)
    return (0.58 * noise * np.exp(-21.0 * t) + 0.24 * shell).astype(np.float32)


def synth_anvil(rng: np.random.Generator, base_hz: float = 540.0, duration: float = 1.15) -> np.ndarray:
    """Metallic anvil strike with damped inharmonic modes."""
    t = timeline(duration)
    modes = ((1.0, 0.50, 3.8), (2.76, 0.32, 5.5), (4.07, 0.22, 8.0), (5.43, 0.14, 11.5))
    ring = np.zeros_like(t)
    for ratio, amp, dec in modes:
        ring += amp * np.sin(2.0 * np.pi * base_hz * ratio * t) * np.exp(-dec * t)
    clang = highpass(rng.standard_normal(len(t)).astype(np.float32), 2400.0) * np.exp(-60.0 * t) * 0.22
    return ((ring + clang) * (1.0 - np.exp(-650.0 * t))).astype(np.float32)


def synth_clock_tick(rng: np.random.Generator, bright: bool = False) -> np.ndarray:
    t = timeline(0.09)
    f = 2450.0 if bright else 1650.0
    ping = np.sin(2.0 * np.pi * f * t) * np.exp(-75.0 * t)
    click = bandpass(rng.standard_normal(len(t)).astype(np.float32), 1800.0, 6200.0) * np.exp(-95.0 * t) * 0.35
    return ((ping * 0.55 + click) * (1.0 - np.exp(-900.0 * t))).astype(np.float32)


def synth_iron_bell(midi: float, duration: float = 3.8) -> np.ndarray:
    """Deep liturgical damped iron bell with minor-third hum partial."""
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    # Classic bell partial ratios (hum, prime, minor-third tierce, fifth, nominal)
    partials = (
        (0.5, 0.45, 0.85),
        (1.0, 0.85, 1.15),
        (1.189, 0.38, 1.75),
        (1.498, 0.25, 2.2),
        (2.0, 0.34, 2.6),
        (2.756, 0.16, 3.8),
    )
    sig = np.zeros_like(t)
    for ratio, amp, dec in partials:
        if f0 * ratio < SAMPLE_RATE * 0.45:
            sig += amp * np.sin(2.0 * np.pi * f0 * ratio * t) * np.exp(-dec * t)
    atk = 1.0 - np.exp(-520.0 * t)
    tail = np.clip((duration - t) / 0.25, 0.0, 1.0)
    return (sig * atk * tail).astype(np.float32)


def synth_timpani(midi: float, duration: float = 1.6, rng: np.random.Generator | None = None) -> np.ndarray:
    t = timeline(duration)
    f0 = midi_to_hz(midi)
    freq = f0 * (1.0 + 0.045 * np.exp(-22.0 * t))
    phase = 2.0 * np.pi * np.cumsum(freq, dtype=np.float64) / SAMPLE_RATE
    body = (
        0.78 * np.sin(phase) * np.exp(-2.1 * t)
        + 0.28 * np.sin(1.504 * phase) * np.exp(-3.4 * t)
        + 0.14 * np.sin(1.995 * phase) * np.exp(-4.8 * t)
    ).astype(np.float32)
    thud = 0.0
    if rng is not None:
        thud = lowpass(rng.standard_normal(len(t)).astype(np.float32), 450.0) * np.exp(-35.0 * t) * 0.22
    return ((body + thud) * (1.0 - np.exp(-320.0 * t))).astype(np.float32)


# ---------------------------------------------------------------------------
# Track Compositions (8 Seamless Loops + 2 Non-Looping Outcome Stingers)
# ---------------------------------------------------------------------------


def compose_dead_signal(spec: TrackSpec) -> np.ndarray:
    """Track 1: The Shattered Omen (Main Theme, D Phrygian, 78 BPM, 32 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Subterranean D1 phase-locked drone
    bus.place(synth_drone(26, bus.length, (0.62, 0.26, 0.12)), 0.0, 0.11, pan=0.0, space=0.35)

    # 8 four-bar Phrygian harmonic sections: Dm -> Eb -> Dm -> Bb -> Dm -> Fm -> Adim -> Dm
    chords = (
        (0, (38, 50, 57, 62), "u"),
        (4, (39, 51, 58, 63), "o"),
        (8, (38, 50, 57, 65), "u"),
        (12, (34, 46, 53, 62), "o"),
        (16, (38, 50, 57, 62), "a"),
        (20, (41, 53, 60, 63), "o"),
        (24, (33, 45, 51, 60), "u"),
        (28, (38, 50, 57, 62), "u"),
    )
    for b_idx, notes, vowel in chords:
        t0 = b_idx * bar
        dur = 4.0 * bar + 1.2
        # Low brass pedal on bass root
        bus.place(synth_low_brass(notes[0], dur, attack=0.65, release=1.1, bite=1.2), t0, 0.095, pan=-0.08, space=0.5)
        # Bowed cello + dark choir pad on upper voices
        for vi, note in enumerate(notes[1:]):
            pan = (-0.36, 0.34, 0.05)[vi]
            bus.place(synth_bowed_string(note, dur, rng, brightness=0.85, attack=0.9, release=1.2), t0, 0.072, pan=pan, space=0.65)
            bus.place(synth_dark_choir(note, dur, rng, vowel=vowel, attack=1.1, release=1.4), t0, 0.055, pan=-pan * 0.7, space=0.85)

    # Rhythmic cello ostinato + restrained industrial war-drum pulse (bars 4-28)
    roots = (38, 39, 38, 34, 38, 41, 33, 38)
    for b in range(spec.bars):
        root = roots[b // 4]
        active = 8 <= b < 28
        climax = 16 <= b < 24
        # Bowed cello rhythmic figure
        if 4 <= b < 30:
            ostinato = (
                (0.0, root + 12), (1.0, root + 19), (2.0, root + 12),
                (2.5, root + 13), (3.0, root + 12),
            ) if climax else (
                (0.0, root + 12), (2.0, root + 19), (3.5, root + 13),
            )
            for st, n in ostinato:
                bus.place(
                    synth_bowed_string(n, 0.42 if climax else 0.65, rng, brightness=1.1, spiccato=True),
                    b * bar + st * beat,
                    0.095 if climax else 0.068,
                    pan=-0.22 if int(st * 2) % 2 == 0 else 0.22,
                    space=0.4,
                )
        # Percussion
        if active:
            for kb in ((0.0, 2.0, 3.5) if climax else (0.0, 2.0)):
                bus.place(synth_war_drum(rng, 46.0), b * bar + kb * beat, 0.14 if climax else 0.10, pan=0.0, space=0.3)
            bus.place(synth_dry_snare(rng), b * bar + 3.0 * beat, 0.068 if climax else 0.045, pan=0.14, space=0.25)
        for tk in ((0.5, 1.5, 2.5, 3.5) if climax else (1.5, 3.5)):
            if b < 4 and tk > 2.0:
                continue
            bus.place(synth_clock_tick(rng, bright=(tk == 3.5)), b * bar + tk * beat, 0.032 if climax else 0.02, pan=-0.42 if b % 2 else 0.42, space=0.2)

    # Signature hammered dulcimer motif (D - Eb - A - F / C - D)
    motif = (
        (1, 0.0, 62, 0.09), (1, 2.0, 63, 0.08), (2, 0.0, 57, 0.09), (3, 1.5, 60, 0.075),
        (5, 0.0, 63, 0.085), (5, 2.0, 62, 0.08), (6, 1.0, 58, 0.08), (7, 2.0, 57, 0.075),
        (9, 0.0, 65, 0.095), (9, 2.0, 63, 0.085), (10, 0.5, 62, 0.09), (11, 2.0, 57, 0.085),
        (13, 0.0, 62, 0.085), (14, 1.0, 60, 0.08), (15, 0.0, 58, 0.085), (15, 2.5, 57, 0.08),
        (16, 0.0, 74, 0.095), (17, 1.5, 75, 0.09), (18, 0.0, 69, 0.095), (19, 1.5, 72, 0.085),
        (20, 0.0, 72, 0.09), (21, 1.0, 70, 0.085), (22, 0.0, 68, 0.085), (23, 2.0, 69, 0.085),
        (25, 0.0, 63, 0.08), (26, 1.5, 60, 0.075), (27, 1.0, 57, 0.08),
        (29, 0.0, 62, 0.085), (30, 1.5, 63, 0.075), (31, 0.5, 62, 0.08),
    )
    for idx, (b, st, note, g) in enumerate(motif):
        bus.place(synth_dulcimer(note, 2.9, brightness=0.85), b * bar + st * beat, g, pan=-0.30 if idx % 2 else 0.30, space=0.8)

    # Distant liturgical iron bell on key structural downbeats
    for b, n in ((0, 50), (16, 50), (24, 45)):
        bus.place(synth_iron_bell(n, 4.2), b * bar, 0.068, pan=0.18 if b == 16 else -0.18, space=0.9)

    bus.apply_reverb(decay=0.78, damping_hz=3800.0)
    return bus.master(spec.target_lufs)


def compose_ledger_archive(spec: TrackSpec) -> np.ndarray:
    """Track 2: The Ledger & The Archive (DeckBuilder/Store/Collection, A Dorian, 84 BPM, 24 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Warm low archival drone on A1
    bus.place(synth_drone(33, bus.length, (0.68, 0.22, 0.10)), 0.0, 0.095, pan=0.0, space=0.4)

    # 6 four-bar Dorian chord progressions: Am9 -> D/F# -> Em7 -> F#m7b5 -> Gmaj7 -> Em9
    chords = (
        (0, (45, 52, 60, 64)),
        (4, (42, 50, 57, 62)),
        (8, (40, 52, 59, 62)),
        (12, (42, 52, 57, 60)),
        (16, (43, 50, 59, 66)),
        (20, (40, 47, 57, 64)),
    )
    for b_idx, notes in chords:
        t0 = b_idx * bar
        dur = 4.0 * bar + 1.0
        for vi, note in enumerate(notes):
            pan = (-0.42, -0.14, 0.18, 0.42)[vi]
            bus.place(synth_bowed_string(note, dur, rng, brightness=0.72, attack=0.75, release=1.1), t0, 0.068, pan=pan, space=0.65)

    # Muted clockwork escapement pulse + gentle pizzicato bass
    bass_roots = (45, 42, 40, 42, 43, 40)
    for b in range(spec.bars):
        root = bass_roots[b // 4]
        # Clockwork escapement ticks
        for st in (0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5):
            accent = st in (0.0, 2.0)
            bus.place(
                synth_clock_tick(rng, bright=accent),
                b * bar + st * beat,
                0.026 if accent else 0.014,
                pan=0.28 if int(st * 2) % 2 else -0.28,
                space=0.22,
            )
        # Warm pizzicato bass walking on beats 1 and 3
        bus.place(synth_pizzicato(root - 12, 0.9), b * bar, 0.09, pan=-0.06, space=0.3)
        bus.place(synth_pizzicato(root - 5, 0.8), b * bar + 2.0 * beat, 0.072, pan=0.06, space=0.3)

        # Delicate dulcimer arpeggio ostinato
        arp = (root + 12, root + 19, root + 24, root + 19, root + 15 if root in (45, 40) else root + 16, root + 19)
        for idx, st in enumerate((0.0, 0.75, 1.5, 2.0, 2.75, 3.5)):
            bus.place(
                synth_dulcimer(arp[idx], 1.7, brightness=0.68),
                b * bar + st * beat,
                0.055 if idx % 2 == 0 else 0.042,
                pan=-0.26 + 0.1 * idx,
                space=0.65,
            )

    # Contemplative solo viola/cello melody (bars 4-22)
    melody = (
        (4, 0.0, 69, 2.2), (4, 2.5, 67, 1.4), (5, 0.0, 66, 2.0), (5, 2.0, 64, 1.8),
        (6, 0.0, 62, 3.4), (8, 0.5, 64, 1.8), (8, 2.5, 67, 1.4), (9, 0.0, 71, 2.5),
        (10, 0.0, 69, 1.8), (10, 2.0, 67, 1.8), (11, 0.0, 64, 3.4),
        (12, 0.5, 69, 1.8), (13, 0.0, 72, 2.2), (13, 2.5, 71, 1.4), (14, 0.0, 69, 2.0),
        (15, 0.0, 66, 3.2), (16, 0.0, 67, 2.0), (16, 2.0, 71, 1.8), (17, 0.0, 74, 2.8),
        (18, 0.0, 71, 2.0), (19, 0.0, 69, 3.0), (20, 0.0, 67, 2.0), (21, 0.0, 64, 3.4),
    )
    for b, st, note, beats_dur in melody:
        bus.place(
            synth_bowed_string(note, beats_dur * beat, rng, brightness=0.88, attack=0.25, release=0.45),
            b * bar + st * beat,
            0.095,
            pan=0.10,
            space=0.75,
        )

    bus.apply_reverb(decay=0.74, damping_hz=4500.0)
    return bus.master(spec.target_lufs)


def compose_ash_and_iron(spec: TrackSpec) -> np.ndarray:
    """Track 3: Ash & Iron (Battlefield Theme I, E Phrygian, 104 BPM, 32 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Low iron furnace drone on E1
    bus.place(synth_drone(28, bus.length, (0.60, 0.28, 0.12)), 0.0, 0.10, pan=0.0, space=0.25)

    # 8 four-bar sections: Em -> F -> Em -> G -> Em -> C -> F -> B7b9/E
    roots = (40, 41, 40, 43, 40, 36, 41, 39)
    for sec, root in enumerate(roots):
        t0 = sec * 4 * bar
        dur = 4 * bar + 0.8
        # Menacing low brass swells
        bus.place(synth_low_brass(root, dur, attack=0.45, release=0.8, bite=1.7), t0, 0.105, pan=-0.12, space=0.45)
        bus.place(synth_low_brass(root + 7, dur, attack=0.55, release=0.8, bite=1.4), t0, 0.072, pan=0.14, space=0.45)
        if sec >= 2:
            bus.place(synth_dark_choir(root + 12, dur, rng, vowel="o", attack=0.8, release=1.0), t0, 0.055, pan=0.0, space=0.7)

    # Tactical percussion, bowed bass ostinato, and metallic anvil strikes
    for b in range(spec.bars):
        root = roots[b // 4]
        heavy = 8 <= b < 28
        # Gritty bowed bass ostinato
        pattern = (
            (0.0, root), (0.75, root), (1.5, root + 7), (2.0, root),
            (2.5, root + 1), (3.0, root), (3.5, root + 7),
        ) if heavy else (
            (0.0, root), (1.5, root + 7), (2.0, root), (3.5, root + 1),
        )
        for st, n in pattern:
            bus.place(
                synth_bowed_string(n, 0.34, rng, brightness=1.25, spiccato=True),
                b * bar + st * beat,
                0.105 if heavy else 0.082,
                pan=-0.18 if st < 2.0 else 0.18,
                space=0.28,
            )
            bus.place(synth_bass_pulse(n - 12 if n > 38 else n, 0.36, drive=1.45), b * bar + st * beat, 0.075, pan=0.0, space=0.1)

        # War drums & tactical snare
        for kb in ((0.0, 1.5, 2.0, 3.25) if heavy else (0.0, 2.0)):
            bus.place(synth_war_drum(rng, 49.0 if kb in (0.0, 2.0) else 62.0), b * bar + kb * beat, 0.145 if kb == 0.0 else 0.11, pan=-0.05, space=0.25)
        for sn in ((1.0, 3.0) if heavy else (3.0,)):
            bus.place(synth_dry_snare(rng), b * bar + sn * beat, 0.088 if heavy else 0.06, pan=0.15, space=0.22)

        # Metallic anvil resonance on tactical offbeats
        if (b % 2 == 1) or (heavy and b % 4 == 2):
            bus.place(synth_anvil(rng, 520.0 if b % 4 == 1 else 610.0, 1.05), b * bar + 2.5 * beat, 0.065 if heavy else 0.045, pan=0.38 if b % 2 else -0.38, space=0.55)

    # Angular combat brass/string counter-melody (bars 8-28)
    melody = (
        (8, 0.0, 64, 1.5), (8, 1.5, 65, 1.0), (8, 2.5, 64, 1.5), (9, 0.0, 62, 2.0), (9, 2.0, 59, 2.0),
        (10, 0.0, 64, 1.5), (10, 1.5, 67, 1.0), (10, 2.5, 65, 1.5), (11, 0.0, 64, 3.0),
        (16, 0.0, 71, 1.5), (16, 1.5, 72, 1.0), (16, 2.5, 71, 1.5), (17, 0.0, 69, 2.0), (17, 2.0, 67, 2.0),
        (18, 0.0, 65, 1.5), (18, 1.5, 64, 1.5), (19, 0.0, 62, 2.5), (19, 2.5, 64, 1.5),
        (24, 0.0, 65, 2.0), (24, 2.0, 64, 2.0), (25, 0.0, 62, 2.0), (25, 2.0, 60, 2.0),
        (26, 0.0, 59, 3.0), (27, 0.0, 64, 3.0),
    )
    for b, st, note, bd in melody:
        bus.place(synth_bowed_string(note, bd * beat, rng, brightness=1.15, attack=0.12, release=0.25), b * bar + st * beat, 0.09, pan=0.24, space=0.55)
        bus.place(synth_low_brass(note - 12, bd * beat, attack=0.14, release=0.25, bite=1.8), b * bar + st * beat, 0.075, pan=-0.22, space=0.45)

    bus.apply_reverb(decay=0.65, damping_hz=4000.0)
    return bus.master(spec.target_lufs)


def compose_mycelium_veil(spec: TrackSpec) -> np.ndarray:
    """Track 4: Mycelium & Veil (Battlefield Theme II, C# Minor, 92 BPM, 24 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Organic subterranean C#1 drone
    bus.place(synth_drone(25, bus.length, (0.70, 0.20, 0.10)), 0.0, 0.11, pan=0.0, space=0.45)

    # Eerie harmonic swells: C#m -> A(b5) -> G#m -> Emaj7#11 -> F#m -> G#dim
    chords = (
        (0, (49, 56, 61, 64), "u"),
        (4, (45, 52, 57, 63), "o"),
        (8, (44, 51, 56, 61), "u"),
        (12, (40, 47, 56, 63), "o"),
        (16, (42, 49, 54, 61), "u"),
        (20, (44, 50, 56, 61), "u"),
    )
    for b_idx, notes, vowel in chords:
        t0 = b_idx * bar
        dur = 4.0 * bar + 1.4
        for vi, note in enumerate(notes):
            pan = (-0.44, -0.15, 0.18, 0.44)[vi]
            bus.place(synth_dark_choir(note, dur, rng, vowel=vowel, attack=1.2, release=1.4), t0, 0.068, pan=pan, space=0.85)
            if vi in (0, 2):
                bus.place(synth_bowed_string(note, dur, rng, brightness=0.7, attack=1.0, release=1.2), t0, 0.055, pan=-pan * 0.6, space=0.7)

    # Hypnotic 3-against-4 polyrhythmic hand-drums across the whole loop
    # 16th-note grid over 24 bars = 384 steps; place accents every 3 steps (3-against-4) + earthy downbeats
    total_sixteenths = spec.bars * 16
    sixteenth = beat * 0.25
    for step in range(total_sixteenths):
        t_pos = step * sixteenth
        bar_idx = step // 16
        in_bar = step % 16
        dense = 4 <= bar_idx < 22
        if in_bar in (0, 10):
            bus.place(synth_hand_drum(rng, "bass"), t_pos, 0.135 if in_bar == 0 else 0.105, pan=-0.12, space=0.35)
        if dense and step % 3 == 0:
            style = "slap" if (step % 9 == 0) else "tone"
            bus.place(
                synth_hand_drum(rng, style),
                t_pos,
                0.085 if style == "slap" else 0.072,
                pan=0.36 if (step % 2 == 0) else -0.36,
                space=0.42,
            )

    # Haunting low woodwind (duduk/bass-flute) melody in C# minor / Phrygian
    wind_phrases = (
        (1, 0.0, 61, 2.5), (1, 3.0, 63, 1.2), (2, 0.5, 64, 2.8), (3, 1.5, 61, 2.2),
        (5, 0.0, 63, 2.0), (5, 2.5, 61, 1.5), (6, 0.0, 59, 2.4), (7, 0.0, 56, 3.2),
        (9, 0.0, 64, 2.0), (9, 2.5, 66, 1.5), (10, 0.0, 68, 2.8), (11, 1.0, 64, 2.5),
        (13, 0.0, 63, 2.2), (14, 0.0, 61, 2.0), (14, 2.5, 59, 1.5), (15, 0.0, 61, 3.0),
        (17, 0.0, 66, 2.2), (17, 2.5, 64, 1.5), (18, 0.0, 63, 2.2), (19, 0.5, 61, 2.8),
        (21, 0.0, 59, 2.4), (22, 0.0, 56, 2.2), (22, 2.5, 61, 3.0),
    )
    for b, st, note, bd in wind_phrases:
        bus.place(synth_woodwind(note, bd * beat, rng, attack=0.18, release=0.3), b * bar + st * beat, 0.115, pan=0.08, space=0.8)

    # Subtle plucked spore/harp accents
    for b in range(0, spec.bars, 2):
        n = (68, 71, 68, 66, 64, 68)[(b // 4) % 6]
        bus.place(synth_dulcimer(n, 2.2, brightness=0.6), b * bar + 2.5 * beat, 0.045, pan=-0.42 if b % 4 == 0 else 0.42, space=0.85)

    bus.apply_reverb(decay=0.82, damping_hz=3400.0)
    return bus.master(spec.target_lufs)


def compose_parallax_horizon(spec: TrackSpec) -> np.ndarray:
    """Track 5: Parallax Horizon (Battlefield Theme III, F# Dorian, 110 BPM, 28 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Deep precision sub-bass drone on F#1
    bus.place(synth_drone(30, bus.length, (0.72, 0.18, 0.10)), 0.0, 0.105, pan=0.0, space=0.25)

    # 7 four-bar sections: F#m9 -> E6/G# -> Aadd9 -> Bm7 -> Dmaj7 -> C#m7 -> F#m
    sections = (
        (0, (42, 49, 57, 61), (66, 69, 73, 76, 73, 69, 68, 73)),
        (4, (44, 52, 59, 61), (68, 71, 76, 78, 76, 71, 68, 73)),
        (8, (45, 52, 59, 64), (69, 73, 76, 81, 76, 73, 71, 76)),
        (12, (47, 54, 57, 62), (71, 74, 78, 81, 78, 74, 73, 78)),
        (16, (38, 45, 54, 61), (66, 69, 74, 78, 74, 69, 66, 73)),
        (20, (37, 44, 52, 59), (64, 68, 71, 76, 71, 68, 64, 71)),
        (24, (42, 49, 54, 61), (66, 69, 73, 78, 73, 69, 66, 73)),
    )
    for b_idx, pad_notes, arp_notes in sections:
        t0 = b_idx * bar
        dur = 4.0 * bar + 0.9
        # Cold glassy high strings + cello foundation
        for vi, note in enumerate(pad_notes):
            pan = (-0.38, -0.12, 0.16, 0.38)[vi]
            bus.place(synth_bowed_string(note, dur, rng, brightness=1.1, attack=0.65, release=0.95), t0, 0.062, pan=pan, space=0.65)

        # Crystalline arpeggiated pulses (angular 3+3+2 eighth-note accenting)
        for local_b in range(4):
            cur_bar = b_idx + local_b
            active = 4 <= cur_bar < 26
            for idx, st in enumerate((0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5)):
                accent = idx in (0, 3, 6)  # 3+3+2 angular shift!
                note = arp_notes[idx]
                bus.place(
                    synth_crystal_arp(note, 1.05 if accent else 0.72),
                    cur_bar * bar + st * beat,
                    0.072 if accent else 0.044,
                    pan=-0.42 if idx % 2 == 0 else 0.42,
                    space=0.72,
                )
            # Deep saw-pulse bass locking to the 3+3+2 grid
            for st in (0.0, 1.5, 3.0):
                bus.place(
                    synth_bass_pulse(pad_notes[0] - 12 if pad_notes[0] >= 44 else pad_notes[0], 0.55, drive=1.3),
                    cur_bar * bar + st * beat,
                    0.105 if active else 0.072,
                    pan=0.0,
                    space=0.15,
                )
            # Precision machined percussion
            if active:
                for kb in (0.0, 1.5, 3.0):
                    bus.place(synth_war_drum(rng, 47.0), cur_bar * bar + kb * beat, 0.115, pan=0.0, space=0.2)
                bus.place(synth_dry_snare(rng), cur_bar * bar + 2.0 * beat, 0.068, pan=0.12, space=0.2)
            for tk in (0.25, 0.75, 1.25, 1.75, 2.25, 2.75, 3.25, 3.75):
                bus.place(
                    synth_clock_tick(rng, bright=(tk in (0.75, 2.25, 3.75))),
                    cur_bar * bar + tk * beat,
                    0.025 if active else 0.015,
                    pan=-0.35 if int(tk * 4) % 2 else 0.35,
                    space=0.25,
                )

    bus.apply_reverb(decay=0.72, damping_hz=5200.0)
    return bus.master(spec.target_lufs)


def compose_final_reckoning(spec: TrackSpec) -> np.ndarray:
    """Track 6: Final Reckoning (High-Tension / Low-Health Layer, D Phrygian, 124 BPM, 24 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Relentless D1 tension drone
    bus.place(synth_drone(26, bus.length, (0.64, 0.24, 0.12)), 0.0, 0.10, pan=0.0, space=0.22)

    # Urgent 6 four-bar cycles: Dm -> Eb -> Dm -> Gm -> Bb -> A7b9/D
    roots = (38, 39, 38, 43, 34, 33)
    for sec, root in enumerate(roots):
        t0 = sec * 4 * bar
        dur = 4.0 * bar + 0.6
        # Heavy low brass & dark choir stabs on bar 1 and bar 3
        for off in (0, 2):
            bus.place(synth_low_brass(root, 2.0 * bar, attack=0.10, release=0.45, bite=2.1), t0 + off * bar, 0.12, pan=-0.16, space=0.4)
            bus.place(synth_low_brass(root + 7, 2.0 * bar, attack=0.12, release=0.45, bite=1.8), t0 + off * bar, 0.09, pan=0.16, space=0.4)
        bus.place(synth_dark_choir(root + 12, dur, rng, vowel="a", attack=0.45, release=0.7), t0, 0.072, pan=0.0, space=0.65)
        # Anxious high string sustain
        bus.place(synth_bowed_string(root + 24, dur, rng, brightness=1.35, attack=0.35, release=0.6, vibrato_hz=6.4, vibrato_cents=16.0), t0, 0.058, pan=0.28, space=0.55)

    # Driving 8th-note spiccato strings + relentless war-drum percussion
    for b in range(spec.bars):
        root = roots[b // 4]
        spic_notes = (root + 12, root + 12, root + 13, root + 12, root + 19, root + 12, root + 15, root + 13)
        for idx, st in enumerate((0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5)):
            bus.place(
                synth_bowed_string(spic_notes[idx], 0.24, rng, brightness=1.35, spiccato=True),
                b * bar + st * beat,
                0.095 if idx in (0, 3, 4) else 0.072,
                pan=-0.26 if idx % 2 == 0 else 0.26,
                space=0.28,
            )
            # Driving double-time low war drums
            if idx in (0, 2, 4, 5, 6):
                bus.place(synth_war_drum(rng, 45.0 if idx in (0, 4) else 58.0, 0.42), b * bar + st * beat, 0.145 if idx in (0, 4) else 0.10, pan=0.0, space=0.22)
        for sn in (1.0, 3.0, 3.75):
            bus.place(synth_dry_snare(rng), b * bar + sn * beat, 0.092 if sn != 3.75 else 0.06, pan=0.14, space=0.2)
        if b % 2 == 0:
            bus.place(synth_anvil(rng, 587.3, 0.85), b * bar, 0.068, pan=-0.35, space=0.45)
        else:
            bus.place(synth_timpani(root, 1.1, rng), b * bar + 2.0 * beat, 0.11, pan=-0.22, space=0.35)

    bus.apply_reverb(decay=0.58, damping_hz=4400.0)
    return bus.master(spec.target_lufs)


def compose_the_conclave(spec: TrackSpec) -> np.ndarray:
    """Track 7: The Conclave (Draft / Sealed / Tournament Run, G Minor, 96 BPM, 24 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Steady G1 sub-drone
    bus.place(synth_drone(31, bus.length, (0.65, 0.25, 0.10)), 0.0, 0.095, pan=0.0, space=0.35)

    # 6 four-bar suspenseful cycles: Gm -> Eb -> Cm -> D -> Gm -> F#dim/D
    sections = (
        (0, 43, (55, 58, 62, 67)),
        (4, 39, (51, 55, 58, 63)),
        (8, 36, (48, 55, 60, 63)),
        (12, 38, (50, 54, 57, 62)),
        (16, 43, (55, 58, 62, 69)),
        (20, 38, (50, 54, 60, 66)),
    )
    for b_idx, root, chord in sections:
        t0 = b_idx * bar
        dur = 4.0 * bar + 0.9
        bus.place(synth_low_brass(root, dur, attack=0.5, release=0.9, bite=1.2), t0, 0.082, pan=-0.10, space=0.5)
        for vi, note in enumerate(chord[:3]):
            bus.place(synth_bowed_string(note, dur, rng, brightness=0.85, attack=0.7, release=0.9), t0, 0.062, pan=(-0.32, 0.0, 0.32)[vi], space=0.6)

        for lb in range(4):
            b = b_idx + lb
            # Focused pizzicato cello ostinato
            pizz_seq = (root, root + 7, root + 12, root + 7, root + 3 if root in (43, 36) else root + 4, root + 7)
            for idx, st in enumerate((0.0, 0.75, 1.5, 2.0, 2.75, 3.5)):
                bus.place(synth_pizzicato(pizz_seq[idx], 0.65), b * bar + st * beat, 0.088, pan=-0.16 if idx % 2 else 0.16, space=0.32)
            # Dark harpsichord/dulcimer figure
            for idx, st in enumerate((0.5, 1.5, 2.5, 3.5)):
                bus.place(synth_dulcimer(chord[idx], 1.4, brightness=0.95), b * bar + st * beat, 0.058, pan=0.32 if idx % 2 else -0.32, space=0.55)
            # Heartbeat timpani + clockwork tension tick
            bus.place(synth_timpani(root, 0.95, rng), b * bar, 0.105, pan=-0.08, space=0.35)
            if b >= 8:
                bus.place(synth_timpani(root, 0.8, rng), b * bar + 2.5 * beat, 0.075, pan=0.08, space=0.35)
            for tk in (0.0, 1.0, 2.0, 3.0):
                bus.place(synth_clock_tick(rng, bright=(tk == 0.0)), b * bar + tk * beat, 0.024, pan=0.25 if int(tk) % 2 else -0.25, space=0.2)

    bus.apply_reverb(decay=0.70, damping_hz=4200.0)
    return bus.master(spec.target_lufs)


def compose_sanctum_codex(spec: TrackSpec) -> np.ndarray:
    """Track 8: The Sanctum (Lore Codex / Menu Ambience, B Phrygian, 68 BPM, 20 bars)."""
    bus = MixBus(spec.duration_seconds, loop=True, seed=spec.seed)
    beat = 60.0 / spec.bpm
    bar = spec.bar_beats * beat
    rng = bus.rng

    # Deep organ-like B1 drone
    bus.place(synth_drone(35, bus.length, (0.65, 0.25, 0.10)), 0.0, 0.095, pan=0.0, space=0.5)

    # 5 four-bar cathedral voicings: Bm -> Cmaj7 -> Am -> Em -> Bm
    chords = (
        (0, (47, 54, 59, 62), "u"),
        (4, (48, 55, 59, 64), "o"),
        (8, (45, 52, 57, 60), "u"),
        (12, (40, 47, 55, 59), "o"),
        (16, (47, 54, 59, 62), "u"),
    )
    for b_idx, notes, vowel in chords:
        t0 = b_idx * bar
        dur = 4.0 * bar + 1.8
        for vi, note in enumerate(notes):
            pan = (-0.42, -0.14, 0.14, 0.42)[vi]
            bus.place(synth_dark_choir(note, dur, rng, vowel=vowel, attack=1.4, release=1.8), t0, 0.075, pan=pan, space=0.9)
            if vi < 2:
                bus.place(synth_bowed_string(note, dur, rng, brightness=0.65, attack=1.2, release=1.5), t0, 0.06, pan=-pan * 0.5, space=0.75)

    # Expressive solo low cello lament
    lament = (
        (1, 0.0, 59, 3.2), (2, 0.0, 60, 2.5), (2, 3.0, 59, 1.5), (3, 1.0, 54, 3.0),
        (5, 0.0, 64, 2.8), (5, 3.0, 62, 1.5), (6, 0.5, 60, 2.8), (7, 0.0, 59, 3.5),
        (9, 0.0, 57, 2.8), (10, 0.0, 60, 2.4), (10, 2.5, 59, 1.8), (11, 0.5, 55, 3.2),
        (13, 0.0, 59, 2.6), (14, 0.0, 57, 2.4), (15, 0.0, 54, 3.5),
        (17, 0.0, 60, 2.2), (17, 2.5, 59, 1.8), (18, 0.5, 54, 3.5),
    )
    for b, st, note, bd in lament:
        bus.place(synth_bowed_string(note, bd * beat, rng, brightness=0.82, attack=0.35, release=0.55), b * bar + st * beat, 0.11, pan=-0.06, space=0.8)

    # Distant liturgical iron bells
    for b, n in ((0, 59), (8, 57), (16, 54)):
        bus.place(synth_iron_bell(n, 4.8), b * bar + 0.5 * beat, 0.062, pan=0.32 if b == 8 else -0.32, space=0.95)

    bus.apply_reverb(decay=0.86, damping_hz=3200.0)
    return bus.master(spec.target_lufs)


def compose_victory_fanfare(spec: TrackSpec) -> np.ndarray:
    """Track 9: Victory Fanfare (Non-looping Stinger, D Minor -> D Major Picardy, ~8.5s)."""
    bus = MixBus(8.5, loop=False, seed=spec.seed)
    rng = bus.rng

    # Timpani roll + resonant strike into authoritative brass resolution
    for idx, t_hit in enumerate((0.10, 0.28, 0.44, 0.58, 0.72)):
        bus.place(synth_timpani(38, 0.9, rng), t_hit, 0.055 + idx * 0.018, pan=-0.12, space=0.45)
    bus.place(synth_timpani(38, 2.2, rng), 0.88, 0.18, pan=0.0, space=0.55)
    bus.place(synth_war_drum(rng, 46.0, 0.8), 0.88, 0.16, pan=0.0, space=0.45)

    # Dark authoritative brass cadence: D -> F -> C -> D (Picardy major third F# bloom)
    brass_events = (
        (0.88, 1.35, (38, 50, 57)),
        (2.10, 1.35, (34, 46, 53, 62)),
        (3.35, 1.35, (36, 48, 55, 64)),
        (4.55, 3.45, (38, 50, 57, 62, 66)),  # D major Picardy triumph
    )
    for t0, dur, notes in brass_events:
        for vi, note in enumerate(notes):
            pan = np.linspace(-0.35, 0.35, len(notes))[vi] if len(notes) > 1 else 0.0
            bus.place(synth_low_brass(note, dur, attack=0.14, release=0.75 if t0 > 4.0 else 0.3, bite=1.7), t0, 0.105, pan=float(pan), space=0.6)
            bus.place(synth_bowed_string(note + 12 if note < 55 else note, dur, rng, brightness=1.1, attack=0.18, release=0.85), t0, 0.075, pan=float(-pan * 0.7), space=0.7)

    # Dark choir bloom on final chord + hammered iron victory bell
    for note, pan in ((57, -0.3), (62, 0.0), (66, 0.3)):
        bus.place(synth_dark_choir(note, 3.6, rng, vowel="a", attack=0.45, release=1.3), 4.50, 0.085, pan=pan, space=0.85)
    bus.place(synth_iron_bell(62, 3.9), 4.55, 0.095, pan=0.18, space=0.9)
    bus.place(synth_timpani(38, 2.8, rng), 4.55, 0.19, pan=0.0, space=0.6)

    # Dulcimer heroic ascending flourish
    for idx, (t0, note) in enumerate(((0.90, 62), (1.35, 65), (1.80, 69), (2.25, 70), (3.40, 72), (4.55, 74))):
        bus.place(synth_dulcimer(note, 2.5, brightness=0.95), t0, 0.085, pan=-0.25 + 0.1 * idx, space=0.75)

    bus.apply_reverb(decay=0.82, damping_hz=4400.0)
    return bus.master(spec.target_lufs)


def compose_defeat_dirge(spec: TrackSpec) -> np.ndarray:
    """Track 10: Defeat Dirge (Non-looping Stinger, D Phrygian lament, ~8.5s)."""
    bus = MixBus(8.5, loop=False, seed=spec.seed)
    rng = bus.rng

    # Heavy tolling iron bell + muffled low impact
    bus.place(synth_iron_bell(50, 4.5), 0.10, 0.125, pan=-0.15, space=0.9)
    bus.place(synth_war_drum(rng, 40.0, 1.1), 0.10, 0.17, pan=0.0, space=0.55)
    bus.place(synth_iron_bell(38, 4.4), 3.65, 0.135, pan=0.12, space=0.92)
    bus.place(synth_timpani(38, 3.2, rng), 3.65, 0.16, pan=0.0, space=0.6)

    # Descending Phrygian lament in bowed strings + dark choir: Dm -> Eb/D -> C/D -> D1
    dirge_chords = (
        (0.15, 2.1, (38, 50, 57, 65), "o"),
        (2.05, 1.9, (38, 51, 58, 63), "u"),
        (3.65, 4.3, (38, 45, 50, 62), "u"),
    )
    for t0, dur, notes, vowel in dirge_chords:
        for vi, note in enumerate(notes):
            pan = (-0.32, -0.10, 0.14, 0.34)[vi]
            bus.place(synth_bowed_string(note, dur, rng, brightness=0.72, attack=0.35, release=1.1 if t0 > 3.0 else 0.45), t0, 0.088, pan=pan, space=0.75)
            bus.place(synth_dark_choir(note, dur, rng, vowel=vowel, attack=0.45, release=1.4), t0, 0.075, pan=-pan * 0.7, space=0.88)

    # Mournful solo cello descending line: F -> Eb -> D -> C# -> D
    solo = ((0.35, 1.6, 65), (1.85, 1.4, 63), (3.10, 1.1, 61), (3.85, 3.9, 62))
    for t0, dur, note in solo:
        bus.place(synth_bowed_string(note, dur, rng, brightness=0.82, attack=0.22, release=0.9), t0, 0.105, pan=0.08, space=0.8)

    bus.apply_reverb(decay=0.88, damping_hz=3000.0)
    return bus.master(spec.target_lufs)


COMPOSERS: dict[str, Callable[[TrackSpec], np.ndarray]] = {
    "omen_dead_signal": compose_dead_signal,
    "omen_ledger_archive": compose_ledger_archive,
    "omen_ash_and_iron": compose_ash_and_iron,
    "omen_mycelium_veil": compose_mycelium_veil,
    "omen_parallax_horizon": compose_parallax_horizon,
    "omen_final_reckoning": compose_final_reckoning,
    "omen_the_conclave": compose_the_conclave,
    "omen_sanctum_codex": compose_sanctum_codex,
    "omen_victory_fanfare": compose_victory_fanfare,
    "omen_defeat_dirge": compose_defeat_dirge,
}


# ---------------------------------------------------------------------------
# Encoding & CLI Driver
# ---------------------------------------------------------------------------


def write_wav(path: Path, audio: np.ndarray) -> None:
    pcm = np.clip(np.round(audio * 32767.0), -32768, 32767).astype("<i2")
    with wave.open(str(path), "wb") as wf:
        wf.setparams((2, 2, SAMPLE_RATE, 0, "NONE", "not compressed"))
        wf.writeframes(pcm.tobytes())


def encode_ogg(wav_path: Path, ogg_path: Path, spec: TrackSpec) -> None:
    cmd = [
        "ffmpeg",
        "-y",
        "-v",
        "error",
        "-i",
        str(wav_path),
        "-c:a",
        "libvorbis",
        "-q:a",
        VORBIS_QUALITY,
        "-metadata",
        f"TITLE={spec.title}",
        "-metadata",
        "ARTIST=OMEN Original Soundtrack",
        "-metadata",
        "ALBUM=OMEN — Dark Low Fantasy Score",
        "-metadata",
        f"COMMENT={spec.role} | {spec.key} | {spec.bpm} BPM | loop={str(spec.loop).lower()}",
        str(ogg_path),
    ]
    subprocess.run(cmd, check=True)


def render_track(spec: TrackSpec, out_dir: Path, keep_wav: bool = False) -> dict[str, object]:
    composer = COMPOSERS[spec.slug]
    audio = composer(spec)
    peak_lin = float(np.max(np.abs(audio)))
    rms_lin = float(np.sqrt(np.mean(audio * audio)))
    peak_dbfs = 20.0 * math.log10(max(peak_lin, 1e-12))
    rms_dbfs = 20.0 * math.log10(max(rms_lin, 1e-12))
    lufs = measure_k_weighted_lufs(audio)
    seam = float(np.max(np.abs(audio[0] - audio[-1])))

    out_dir.mkdir(parents=True, exist_ok=True)
    ogg_path = out_dir / spec.filename
    if keep_wav:
        wav_path = out_dir / f"{spec.slug}.wav"
        write_wav(wav_path, audio)
        encode_ogg(wav_path, ogg_path, spec)
    else:
        with tempfile.TemporaryDirectory() as tmp:
            wav_path = Path(tmp) / f"{spec.slug}.wav"
            write_wav(wav_path, audio)
            encode_ogg(wav_path, ogg_path, spec)

    size_bytes = ogg_path.stat().st_size
    return {
        "slug": spec.slug,
        "filename": spec.filename,
        "title": spec.title,
        "key": spec.key,
        "bpm": spec.bpm,
        "bars": spec.bars,
        "loop": spec.loop,
        "duration_s": round(len(audio) / SAMPLE_RATE, 3),
        "peak_dbfs": round(peak_dbfs, 2),
        "rms_dbfs": round(rms_dbfs, 2),
        "lufs": round(lufs, 2),
        "seam_delta": round(seam, 7),
        "size_bytes": size_bytes,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR, help="Output directory for .ogg files")
    parser.add_argument("--track", action="append", help="Specific track slug(s) to render (default: all 10)")
    parser.add_argument("--keep-wav", action="store_true", help="Keep intermediate 48 kHz WAV masters alongside .ogg")
    parser.add_argument("--json", action="store_true", help="Print JSON summary report")
    args = parser.parse_args(argv)

    selected = TRACK_SPECS
    if args.track:
        wanted = set(args.track)
        unknown = wanted - set(COMPOSERS)
        if unknown:
            parser.error(f"Unknown track slug(s): {sorted(unknown)}")
        selected = tuple(s for s in TRACK_SPECS if s.slug in wanted)

    results = []
    total_bytes = 0
    for spec in selected:
        info = render_track(spec, args.out_dir, keep_wav=args.keep_wav)
        results.append(info)
        total_bytes += int(info["size_bytes"])
        if not args.json:
            print(
                f"{info['filename']:28s} | {info['duration_s']:6.2f}s | "
                f"{info['lufs']:6.1f} LUFS | peak {info['peak_dbfs']:5.1f} dBFS | "
                f"seam {info['seam_delta']:.6f} | {int(info['size_bytes'])/1024:6.1f} KB"
            )

    if args.json:
        print(json.dumps({"tracks": results, "total_bytes": total_bytes}, indent=2))
    else:
        print(f"Total: {len(results)} tracks, {total_bytes / (1024 * 1024):.2f} MB in {args.out_dir}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
