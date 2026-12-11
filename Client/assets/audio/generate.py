"""OMEN Tier 1 Core sound effects generator & mastering pipeline (v2).

Pure Python 3 stdlib DSP + PyAV stereo Ogg Vorbis encoding (deterministic seed 92).
Produces:
- 48 kHz, 16-bit mono PCM WAV (< 1.0 s) for tactile UI/card/combat SFX (Godot QOA import).
- 48 kHz stereo Ogg Vorbis (>= 1.0 s) for Transform, Alternate Victory, Victory & Defeat stingers.

All outputs are mastered to a -1.0 dBTP true-peak ceiling, zero DC offset, baked damped
room early reflections (22-32 ms), smooth fade-in/fade-out, and D-minor / D-Phrygian
dark contemporary fantasy harmonic language.
"""
from __future__ import annotations

import array
import math
import os
import random
import struct
import wave
from pathlib import Path

import av

SR = 48000
OUT = Path(__file__).parent
PEAK_CEILING = 10.0 ** (-1.0 / 20.0)  # -1.0 dBTP (~0.89125)


def make_buf(duration_s: float) -> list[float]:
    return [0.0] * max(1, int(round(SR * duration_s)))


def mix_into(dst: list[float], src: list[float], offset_s: float = 0.0, gain: float = 1.0) -> None:
    start = int(round(offset_s * SR))
    n_dst = len(dst)
    for i, s in enumerate(src):
        idx = start + i
        if 0 <= idx < n_dst:
            dst[idx] += s * gain


def biquad_filter(samples: list[float], mode: str, freq: float, q: float = 1.0) -> list[float]:
    """Direct Form II Transposed biquad (lp, hp, bp)."""
    w0 = 2.0 * math.pi * max(20.0, min(freq, SR * 0.45)) / SR
    cos_w0 = math.cos(w0)
    sin_w0 = math.sin(w0)
    alpha = sin_w0 / (2.0 * max(0.1, q))
    if mode == "lp":
        b0 = (1.0 - cos_w0) * 0.5
        b1 = 1.0 - cos_w0
        b2 = (1.0 - cos_w0) * 0.5
    elif mode == "hp":
        b0 = (1.0 + cos_w0) * 0.5
        b1 = -(1.0 + cos_w0)
        b2 = (1.0 + cos_w0) * 0.5
    elif mode == "bp":
        b0 = alpha
        b1 = 0.0
        b2 = -alpha
    else:
        raise ValueError(f"Unknown filter mode: {mode}")
    a0 = 1.0 + alpha
    a1 = -2.0 * cos_w0
    a2 = 1.0 - alpha
    b0 /= a0
    b1 /= a0
    b2 /= a0
    a1 /= a0
    a2 /= a0
    out = [0.0] * len(samples)
    z1 = 0.0
    z2 = 0.0
    for i, x in enumerate(samples):
        y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        out[i] = y
    return out


def noise_burst(
    rng: random.Random,
    duration_s: float,
    attack_s: float = 0.004,
    decay_rate: float = 18.0,
    mode: str = "bp",
    freq: float = 1800.0,
    q: float = 1.4,
    gain: float = 1.0,
) -> list[float]:
    n = max(1, int(round(SR * duration_s)))
    raw = [rng.gauss(0.0, 1.0) for _ in range(n)]
    filt = biquad_filter(raw, mode, freq, q)
    atk_n = max(1, int(round(attack_s * SR)))
    for i in range(n):
        t = i / SR
        env = min(1.0, i / atk_n) * math.exp(-decay_rate * t)
        filt[i] *= env * gain
    return filt


def modal_hit(
    duration_s: float,
    partials: list[tuple[float, float, float]],
    attack_s: float = 0.003,
    gain: float = 1.0,
) -> list[float]:
    """Sum of damped sinusoidal partials: [(freq_hz, decay_rate, amp), ...]."""
    n = max(1, int(round(SR * duration_s)))
    out = [0.0] * n
    atk_n = max(1, int(round(attack_s * SR)))
    two_pi = 2.0 * math.pi
    for freq, decay, amp in partials:
        step = two_pi * freq / SR
        decay_mul = math.exp(-decay / SR)
        env = amp * gain
        phase = 0.0
        for i in range(n):
            a = env if i >= atk_n else env * (i / atk_n)
            out[i] += math.sin(phase) * a
            phase += step
            env *= decay_mul
    return out


def pitch_drop(
    duration_s: float,
    f0: float,
    f1: float,
    decay_rate: float = 12.0,
    attack_s: float = 0.003,
    gain: float = 1.0,
    curve: float = 2.2,
) -> list[float]:
    n = max(1, int(round(SR * duration_s)))
    out = [0.0] * n
    atk_n = max(1, int(round(attack_s * SR)))
    phase = 0.0
    two_pi = 2.0 * math.pi
    for i in range(n):
        t = i / SR
        u = min(1.0, t / max(duration_s, 1e-4))
        freq = f1 + (f0 - f1) * ((1.0 - u) ** curve)
        phase += two_pi * freq / SR
        env = (1.0 if i >= atk_n else i / atk_n) * math.exp(-decay_rate * t)
        out[i] = math.sin(phase) * env * gain
    return out


def swell_chord(
    duration_s: float,
    notes: list[tuple[float, float, float]],
    attack_s: float = 0.12,
    release_s: float = 0.55,
    detune_cents: float = 4.0,
    gain: float = 1.0,
) -> list[float]:
    """Rich dark-fantasy sustained pad/brass/iron chord with subtle harmonic grit."""
    n = max(1, int(round(SR * duration_s)))
    out = [0.0] * n
    atk_n = max(1, int(round(attack_s * SR)))
    rel_start = max(atk_n, n - int(round(release_s * SR)))
    two_pi = 2.0 * math.pi
    detune_ratio = 2.0 ** (detune_cents / 1200.0)
    for freq, amp, start_s in notes:
        start_i = int(round(start_s * SR))
        if start_i >= n:
            continue
        p1 = 0.0
        p2 = 0.0
        p3 = 0.0
        s1 = two_pi * freq / SR
        s2 = two_pi * (freq * detune_ratio) / SR
        s3 = two_pi * (freq * 2.0) / SR
        for i in range(start_i, n):
            local = i - start_i
            if local < atk_n:
                env = 0.5 * (1.0 - math.cos(math.pi * local / atk_n))
            elif i > rel_start:
                u = (i - rel_start) / max(1, n - rel_start)
                env = 0.5 * (1.0 + math.cos(math.pi * min(1.0, u)))
            else:
                env = 1.0
            t_local = local / SR
            env *= math.exp(-0.45 * t_local)
            val = (
                0.55 * math.sin(p1)
                + 0.30 * math.sin(p2)
                + 0.15 * math.sin(p3) * math.exp(-1.1 * t_local)
            )
            out[i] += val * env * amp * gain
            p1 += s1
            p2 += s2
            p3 += s3
    return out


def apply_room_mono(samples: list[float], wet: float = 0.14) -> list[float]:
    """Bake short damped early reflections (19 ms, 29 ms) without cathedral wash."""
    n = len(samples)
    out = samples[:]
    taps = [(int(0.019 * SR), wet * 0.65), (int(0.029 * SR), -wet * 0.45), (int(0.041 * SR), wet * 0.25)]
    for delay, amp in taps:
        for i in range(delay, n):
            out[i] += samples[i - delay] * amp
    return out


def master_mono(samples: list[float], target_rms_db: float) -> list[float]:
    n = len(samples)
    mean = sum(samples) / max(1, n)
    x = [s - mean for s in samples]
    x = apply_room_mono(x, wet=0.13)
    # Soft analog saturation for tactile body
    x = [math.tanh(s * 1.15) for s in x]
    # Measure RMS over active region (> 5% of peak) so silence padding doesn't distort loudness
    peak = max((abs(s) for s in x), default=0.0)
    if peak < 1e-9:
        return x
    thresh = peak * 0.05
    active = [s * s for s in x if abs(s) >= thresh]
    rms = math.sqrt(sum(active) / max(1, len(active)))
    target_rms = 10.0 ** (target_rms_db / 20.0)
    gain = target_rms / max(rms, 1e-6)
    # Enforce -1.0 dBTP peak ceiling
    max_gain = PEAK_CEILING / peak
    gain = min(gain, max_gain)
    x = [max(-PEAK_CEILING, min(PEAK_CEILING, s * gain)) for s in x]
    # Zero-crossing safe fade-in (3 ms) and fade-out (18 ms)
    fade_in = min(int(0.003 * SR), n // 6)
    fade_out = min(int(0.018 * SR), n // 3)
    for i in range(fade_in):
        x[i] *= i / max(1, fade_in)
    for i in range(fade_out):
        u = i / max(1, fade_out)
        x[n - 1 - i] *= 0.5 * (1.0 - math.cos(math.pi * u))
    return x


def master_stereo(left: list[float], right: list[float], target_rms_db: float) -> tuple[list[float], list[float]]:
    n = len(left)
    ml = sum(left) / max(1, n)
    mr = sum(right) / max(1, n)
    xl = [math.tanh((s - ml) * 1.1) for s in left]
    xr = [math.tanh((s - mr) * 1.1) for s in right]
    # Subtle Haas/early reflection cross-feed (mono-compatible)
    d1 = int(0.023 * SR)
    d2 = int(0.033 * SR)
    yl = xl[:]
    yr = xr[:]
    for i in range(d1, n):
        yl[i] += xr[i - d1] * 0.11
        yr[i] += xl[i - d1] * 0.11
    for i in range(d2, n):
        yl[i] += xl[i - d2] * 0.06
        yr[i] -= xr[i - d2] * 0.06
    peak = max(max((abs(s) for s in yl), default=0.0), max((abs(s) for s in yr), default=0.0))
    if peak < 1e-9:
        return yl, yr
    thresh = peak * 0.05
    sq = [0.5 * (a * a + b * b) for a, b in zip(yl, yr) if max(abs(a), abs(b)) >= thresh]
    rms = math.sqrt(sum(sq) / max(1, len(sq)))
    target_rms = 10.0 ** (target_rms_db / 20.0)
    gain = min(target_rms / max(rms, 1e-6), PEAK_CEILING / peak)
    yl = [max(-PEAK_CEILING, min(PEAK_CEILING, s * gain)) for s in yl]
    yr = [max(-PEAK_CEILING, min(PEAK_CEILING, s * gain)) for s in yr]
    fade_in = min(int(0.005 * SR), n // 8)
    fade_out = min(int(0.045 * SR), n // 4)
    for i in range(fade_in):
        f = i / max(1, fade_in)
        yl[i] *= f
        yr[i] *= f
    for i in range(fade_out):
        u = i / max(1, fade_out)
        f = 0.5 * (1.0 - math.cos(math.pi * u))
        yl[n - 1 - i] *= f
        yr[n - 1 - i] *= f
    return yl, yr


def save_wav_mono(name: str, samples: list[float], target_rms_db: float) -> tuple[str, int, float, float]:
    y = master_mono(samples, target_rms_db)
    pcm = array.array("h", (max(-32767, min(32767, int(round(s * 32767.0)))) for s in y))
    path = OUT / f"{name}.wav"
    with wave.open(str(path), "wb") as w:
        w.setparams((1, 2, SR, 0, "NONE", "not compressed"))
        w.writeframes(pcm.tobytes())
    peak_db = 20.0 * math.log10(max((abs(s) for s in y), default=1e-9))
    return path.name, path.stat().st_size, len(y) / SR, peak_db


def save_ogg_stereo(
    name: str, left: list[float], right: list[float], target_rms_db: float
) -> tuple[str, int, float, float]:
    yl, yr = master_stereo(left, right, target_rms_db)
    path = OUT / f"{name}.ogg"
    container = av.open(str(path), mode="w", format="ogg")
    stream = container.add_stream("vorbis", rate=SR, layout="stereo", options={"strict": "-2"})
    stream.bit_rate = 144000
    chunk = 1024
    n = len(yl)
    for off in range(0, n, chunk):
        sz = min(chunk, n - off)
        frame = av.AudioFrame(format="fltp", layout="stereo", samples=sz)
        frame.sample_rate = SR
        frame.planes[0].update(struct.pack(f"<{sz}f", *yl[off : off + sz]))
        frame.planes[1].update(struct.pack(f"<{sz}f", *yr[off : off + sz]))
        for packet in stream.encode(frame):
            container.mux(packet)
    for packet in stream.encode(None):
        container.mux(packet)
    container.close()
    peak = max(max((abs(s) for s in yl), default=1e-9), max((abs(s) for s in yr), default=1e-9))
    return path.name, path.stat().st_size, n / SR, 20.0 * math.log10(peak)


# --- Cue Builders (Contemporary Dark-Fantasy Material Palette) ---

def gen_ui_confirm(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.13)
    det = 1.0 + (v - 0.5) * 0.04
    mix_into(b, modal_hit(0.09, [(1180 * det, 55, 0.35), (2390 * det, 70, 0.18), (340 * det, 45, 0.25)], 0.002))
    mix_into(b, noise_burst(rng, 0.045, 0.002, 85, "bp", 2800 * det, 2.0, 0.32))
    mix_into(b, pitch_drop(0.06, 210 * det, 95 * det, 42, 0.002, 0.35), 0.004)
    return b


def gen_ui_cancel(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.12)
    det = 1.0 + (v - 0.5) * 0.04
    mix_into(b, modal_hit(0.085, [(740 * det, 50, 0.30), (495 * det, 42, 0.28)], 0.002))
    mix_into(b, pitch_drop(0.075, 290 * det, 140 * det, 36, 0.002, 0.30))
    mix_into(b, noise_burst(rng, 0.04, 0.002, 90, "bp", 1600 * det, 1.8, 0.22))
    return b


def gen_ui_error(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.22)
    det = 1.0 + (v - 0.5) * 0.03
    for off in (0.0, 0.085):
        mix_into(b, modal_hit(0.09, [(155.56 * det, 28, 0.45), (146.83 * det, 28, 0.40), (311.13 * det, 40, 0.18)], 0.003), off)
        mix_into(b, noise_burst(rng, 0.06, 0.002, 55, "lp", 520, 1.0, 0.35), off)
    return b


def gen_card_draw(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.20)
    det = 1.0 + (v - 1.0) * 0.05
    # Heavy matte cardstock slide + crisp edge flick
    mix_into(b, noise_burst(rng, 0.17, 0.012, 16, "bp", 1550 * det, 1.2, 0.65))
    mix_into(b, noise_burst(rng, 0.09, 0.004, 34, "bp", 3100 * det, 1.8, 0.32), 0.025)
    mix_into(b, pitch_drop(0.09, 520 * det, 210 * det, 28, 0.008, 0.14), 0.01)
    return b


def gen_card_draw_opening(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.46)
    det = 1.0 + (v - 0.5) * 0.03
    for i, off in enumerate((0.0, 0.085, 0.17, 0.255)):
        f = (1400 + i * 160) * det
        mix_into(b, noise_burst(rng, 0.14, 0.006, 22, "bp", f, 1.4, 0.50), off)
        mix_into(b, pitch_drop(0.06, 190 * det, 85 * det, 35, 0.003, 0.22), off + 0.02)
    return b


def gen_card_discard(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.22)
    det = 1.0 + (v - 0.5) * 0.05
    mix_into(b, noise_burst(rng, 0.18, 0.008, 17, "bp", 980 * det, 1.1, 0.55))
    mix_into(b, pitch_drop(0.11, 210 * det, 78 * det, 24, 0.004, 0.38), 0.02)
    return b


def gen_card_reveal(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.26)
    det = 1.0 + (v - 0.5) * 0.03
    # Crisp flip + subtle Parallax glass shimmer
    mix_into(b, noise_burst(rng, 0.11, 0.004, 28, "bp", 2200 * det, 1.5, 0.48))
    mix_into(b, modal_hit(0.22, [(587.33 * det, 11, 0.28), (880.0 * det, 13, 0.22), (1760.0 * det, 18, 0.10)], 0.008), 0.025)
    return b


def gen_study(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.56)
    det = 1.0 + (v - 0.5) * 0.015
    # Archival page turn + D3-A3 open fifth glass/steel resonance
    mix_into(b, noise_burst(rng, 0.18, 0.015, 14, "bp", 1250 * det, 1.1, 0.45))
    mix_into(b, modal_hit(0.48, [(146.83 * det, 4.8, 0.36), (293.66 * det, 5.5, 0.32), (440.0 * det, 6.2, 0.24), (880.0 * det, 10.0, 0.10)], 0.012), 0.04)
    mix_into(b, modal_hit(0.38, [(220.0 * det, 5.5, 0.26), (659.25 * det, 9.0, 0.10)], 0.015), 0.13)
    return b


def gen_knowledge_gain(rng: random.Random, v: int, faction: str = "") -> list[float]:
    b = make_buf(0.38)
    det = 1.0 + (v - 0.5) * 0.02
    # Deep etched-stone chime + dark overtone
    mix_into(b, modal_hit(0.34, [(146.83 * det, 7.5, 0.36), (220.0 * det, 8.5, 0.30), (587.33 * det, 11.0, 0.22)], 0.005))
    mix_into(b, noise_burst(rng, 0.08, 0.003, 38, "bp", 1100 * det, 1.6, 0.24))
    # Restrained 25% faction accent layer
    if faction == "parallax":
        mix_into(b, modal_hit(0.30, [(1174.66, 12, 0.16), (1760.0, 16, 0.12), (2349.3, 22, 0.08)], 0.006), 0.02)
    elif faction == "strain":
        mix_into(b, pitch_drop(0.28, 125, 62, 7.5, 0.015, 0.28), 0.01)
        mix_into(b, noise_burst(rng, 0.18, 0.02, 14, "bp", 640, 2.2, 0.20), 0.02)
    elif faction == "covenant":
        mix_into(b, modal_hit(0.34, [(155.56, 6.0, 0.22), (311.13, 8.5, 0.16), (466.16, 12.0, 0.10)], 0.004), 0.015)
    elif faction == "ash":
        mix_into(b, noise_burst(rng, 0.16, 0.003, 20, "bp", 2600, 1.2, 0.28), 0.005)
        mix_into(b, pitch_drop(0.14, 180, 58, 16, 0.002, 0.28), 0.0)
    elif faction == "aegis":
        mix_into(b, modal_hit(0.28, [(440.0, 10, 0.20), (880.0, 14, 0.16), (1318.5, 18, 0.10)], 0.003), 0.01)
        mix_into(b, noise_burst(rng, 0.04, 0.002, 70, "bp", 3200, 2.5, 0.20), 0.0)
    return b


def gen_debt_incur(rng: random.Random) -> list[float]:
    b = make_buf(0.60)
    # Iron seal stamp + unsettling low Phrygian D2-Eb2 tension
    mix_into(b, pitch_drop(0.20, 145, 48, 14, 0.003, 0.60))
    mix_into(b, noise_burst(rng, 0.10, 0.002, 34, "bp", 1400, 1.5, 0.42))
    mix_into(b, modal_hit(0.55, [(73.42, 4.0, 0.42), (77.78, 4.2, 0.34), (220.0, 7.5, 0.16), (233.08, 8.0, 0.15)], 0.006), 0.02)
    return b


def gen_card_play_unit(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.29)
    det = 1.0 + (v - 1.0) * 0.04
    # Weighted card slap + grounded stone/boot thud
    mix_into(b, noise_burst(rng, 0.08, 0.002, 36, "bp", 1850 * det, 1.3, 0.48))
    mix_into(b, pitch_drop(0.18, 165 * det, 56 * det, 18, 0.002, 0.68), 0.008)
    mix_into(b, modal_hit(0.16, [(146.83 * det, 22, 0.28), (293.66 * det, 30, 0.14)], 0.003), 0.008)
    return b


def gen_card_play_asset(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.34)
    det = 1.0 + (v - 0.5) * 0.03
    # Card placement + machined steel/concrete structure lock-in
    mix_into(b, noise_burst(rng, 0.07, 0.002, 40, "bp", 2100 * det, 1.5, 0.40))
    mix_into(b, pitch_drop(0.16, 130 * det, 52 * det, 16, 0.003, 0.55), 0.01)
    mix_into(b, modal_hit(0.26, [(293.66 * det, 15, 0.25), (440.0 * det, 18, 0.20), (1180 * det, 28, 0.18)], 0.003), 0.055)
    return b


def gen_card_play_action(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.31)
    det = 1.0 + (v - 0.5) * 0.04
    # Crisp card snap + tense short anomalous whoosh/resonance
    mix_into(b, noise_burst(rng, 0.07, 0.002, 42, "bp", 2400 * det, 1.6, 0.42))
    mix_into(b, noise_burst(rng, 0.24, 0.025, 12, "bp", 920 * det, 2.4, 0.38), 0.01)
    mix_into(b, modal_hit(0.25, [(293.66 * det, 11, 0.26), (349.23 * det, 12, 0.22), (659.25 * det, 16, 0.14)], 0.012), 0.02)
    return b


def gen_card_play_fast(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.26)
    det = 1.0 + (v - 0.5) * 0.04
    # Razor-sharp metallic transient + high-tension compressed snap
    mix_into(b, noise_burst(rng, 0.06, 0.001, 55, "hp", 2600 * det, 1.2, 0.55))
    mix_into(b, modal_hit(0.20, [(880 * det, 18, 0.34), (1318.5 * det, 22, 0.28), (2217 * det, 30, 0.18)], 0.001))
    mix_into(b, pitch_drop(0.10, 420 * det, 115 * det, 26, 0.001, 0.45))
    return b


def gen_ability_activate(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.24)
    det = 1.0 + (v - 0.5) * 0.03
    # Industrial switch engage + dark harmonic ping
    mix_into(b, noise_burst(rng, 0.04, 0.002, 75, "bp", 2900 * det, 2.2, 0.38))
    mix_into(b, modal_hit(0.20, [(440 * det, 14, 0.30), (659.25 * det, 18, 0.22), (1046.5 * det, 24, 0.12)], 0.003), 0.015)
    return b


def gen_attack(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.33)
    det = 1.0 + (v - 0.5) * 0.04
    # Tense metallic draw + low percussive forward surge
    mix_into(b, noise_burst(rng, 0.20, 0.035, 14, "bp", 2100 * det, 1.8, 0.42))
    mix_into(b, pitch_drop(0.22, 260 * det, 68 * det, 14, 0.012, 0.58), 0.06)
    mix_into(b, modal_hit(0.22, [(587.33 * det, 18, 0.20), (1174.66 * det, 24, 0.14)], 0.005), 0.04)
    return b


def gen_block_declare(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.28)
    det = 1.0 + (v - 0.5) * 0.04
    # Composite-armor brace + concrete anchor thud
    mix_into(b, pitch_drop(0.18, 150 * det, 52 * det, 18, 0.002, 0.65))
    mix_into(b, noise_burst(rng, 0.09, 0.002, 34, "bp", 1200 * det, 1.4, 0.45))
    mix_into(b, modal_hit(0.20, [(220 * det, 18, 0.28), (520 * det, 24, 0.22), (980 * det, 30, 0.14)], 0.002), 0.01)
    return b


def gen_combat_clash(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.38)
    det = 1.0 + (v - 1.0) * 0.05
    # Dual physical impact: ballistic thud + steel/bone crunch
    mix_into(b, pitch_drop(0.26, 210 * det, 46 * det, 12, 0.002, 0.72))
    mix_into(b, noise_burst(rng, 0.18, 0.002, 20, "bp", 1650 * det, 1.1, 0.62))
    mix_into(b, modal_hit(0.24, [(311.13 * det, 18, 0.26), (780 * det, 22, 0.22), (1680 * det, 28, 0.18)], 0.002), 0.006)
    mix_into(b, noise_burst(rng, 0.10, 0.002, 32, "hp", 2200 * det, 1.2, 0.35), 0.03)
    return b


def gen_shield_absorb(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.31)
    det = 1.0 + (v - 0.5) * 0.03
    # Resonant amber-ceramic / tempered-glass deflection ring
    mix_into(b, noise_burst(rng, 0.05, 0.002, 60, "bp", 3100 * det, 2.0, 0.34))
    mix_into(b, modal_hit(0.28, [(587.33 * det, 10, 0.34), (1174.66 * det, 13, 0.28), (1864.6 * det, 18, 0.16)], 0.002))
    mix_into(b, pitch_drop(0.10, 320 * det, 180 * det, 26, 0.002, 0.22))
    return b


def gen_shield_break(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.42)
    det = 1.0 + (v - 0.5) * 0.04
    # Tempered-glass fracture + hollow metallic discharge
    mix_into(b, noise_burst(rng, 0.28, 0.002, 13, "hp", 2400 * det, 1.1, 0.55))
    mix_into(b, pitch_drop(0.24, 340 * det, 64 * det, 12, 0.002, 0.55))
    for i, off in enumerate((0.0, 0.032, 0.070, 0.12)):
        mix_into(b, modal_hit(0.14, [((1480 + i * 310) * det, 26, 0.22), ((2650 - i * 190) * det, 32, 0.16)], 0.001), off)
    return b


def gen_damage_unit(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.33)
    det = 1.0 + (v - 1.0) * 0.05
    # Focused kinetic strike + muted structural crack
    mix_into(b, pitch_drop(0.22, 185 * det, 52 * det, 14, 0.002, 0.68))
    mix_into(b, noise_burst(rng, 0.14, 0.002, 24, "bp", 1350 * det, 1.2, 0.58))
    mix_into(b, modal_hit(0.18, [(233.08 * det, 20, 0.22), (620 * det, 28, 0.18)], 0.002), 0.008)
    return b


def gen_damage_player(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.43)
    det = 1.0 + (v - 1.0) * 0.04
    # Deep sub-bass body impact (50-80 Hz) + dark grit transient
    mix_into(b, pitch_drop(0.34, 155 * det, 44 * det, 9.0, 0.002, 0.80))
    mix_into(b, noise_burst(rng, 0.22, 0.002, 16, "lp", 980 * det, 1.0, 0.55))
    mix_into(b, modal_hit(0.30, [(73.42 * det, 9.0, 0.42), (155.56 * det, 15.0, 0.22)], 0.003), 0.005)
    return b


def gen_unit_death(rng: random.Random, v: int) -> list[float]:
    b = make_buf(0.46)
    det = 1.0 + (v - 0.5) * 0.04
    # Low collapsing weight + dry exhaled rubble/ash scatter
    mix_into(b, pitch_drop(0.32, 140 * det, 42 * det, 9.5, 0.004, 0.62))
    mix_into(b, noise_burst(rng, 0.36, 0.015, 9.5, "bp", 780 * det, 1.1, 0.50), 0.02)
    mix_into(b, modal_hit(0.30, [(146.83 * det, 10, 0.25), (155.56 * det, 12, 0.18)], 0.006), 0.03)
    return b


def gen_turn_start_player(rng: random.Random) -> list[float]:
    b = make_buf(0.40)
    # Upward D3 -> A3 steel/slate cadence
    mix_into(b, noise_burst(rng, 0.05, 0.002, 60, "bp", 1900, 1.6, 0.24))
    mix_into(b, modal_hit(0.28, [(146.83, 9.0, 0.34), (293.66, 10.0, 0.30), (587.33, 14.0, 0.14)], 0.004))
    mix_into(b, modal_hit(0.28, [(220.0, 8.5, 0.36), (440.0, 10.0, 0.28), (880.0, 15.0, 0.12)], 0.004), 0.11)
    return b


def gen_turn_start_opponent(rng: random.Random) -> list[float]:
    b = make_buf(0.35)
    # Darker downward A3 -> E3 cadence
    mix_into(b, noise_burst(rng, 0.05, 0.002, 60, "bp", 1300, 1.5, 0.20))
    mix_into(b, modal_hit(0.22, [(220.0, 11.0, 0.28), (440.0, 14.0, 0.18)], 0.004))
    mix_into(b, modal_hit(0.24, [(164.81, 9.5, 0.32), (329.63, 13.0, 0.18)], 0.004), 0.10)
    return b


def gen_turn_end(rng: random.Random) -> list[float]:
    b = make_buf(0.33)
    # Damped mechanical clock-escapement tick + neutral slate tap
    mix_into(b, noise_burst(rng, 0.04, 0.002, 70, "bp", 2400, 2.0, 0.30))
    mix_into(b, modal_hit(0.24, [(293.66, 12.0, 0.32), (440.0, 14.0, 0.24)], 0.003), 0.01)
    mix_into(b, pitch_drop(0.12, 180, 88, 22, 0.002, 0.32), 0.08)
    return b


# --- Stereo Ogg Stingers (>= 1.0 s) ---

def gen_transform_unit(rng: random.Random, v: int) -> tuple[list[float], list[float]]:
    dur = 1.10
    det = 1.0 + (v - 0.5) * 0.015
    l = make_buf(dur)
    r = make_buf(dur)
    # Mechanical/organic shift + rising dark fifth D2->A2 + resonant steel lock
    sub = pitch_drop(0.45, 110 * det, 58 * det, 5.5, 0.01, 0.50)
    mix_into(l, sub, 0.0)
    mix_into(r, sub, 0.002)
    ch_l = swell_chord(dur, [(73.42 * det, 0.35, 0.04), (146.83 * det, 0.32, 0.08), (220.0 * det, 0.30, 0.26), (440.0 * det, 0.18, 0.32)], 0.10, 0.40, 3.0)
    ch_r = swell_chord(dur, [(73.42 * det, 0.35, 0.04), (146.83 * det, 0.32, 0.09), (220.0 * det, 0.30, 0.25), (440.0 * det, 0.18, 0.33)], 0.10, 0.40, -3.5)
    mix_into(l, ch_l)
    mix_into(r, ch_r)
    lock = modal_hit(0.50, [(293.66 * det, 6.5, 0.30), (587.33 * det, 8.5, 0.24), (1174.66 * det, 14.0, 0.14)], 0.003)
    mix_into(l, lock, 0.30)
    mix_into(r, lock, 0.304)
    grit = noise_burst(rng, 0.35, 0.04, 8.0, "bp", 1300 * det, 1.8, 0.26)
    mix_into(l, grit, 0.08)
    mix_into(r, grit, 0.092)
    return l, r


def gen_transform_asset(rng: random.Random, v: int) -> tuple[list[float], list[float]]:
    dur = 1.25
    det = 1.0 + (v - 0.5) * 0.015
    l = make_buf(dur)
    r = make_buf(dur)
    # Industrial activation rumble + heavy vault latch + dark harmonic bloom
    rumble = noise_burst(rng, 0.50, 0.05, 5.5, "lp", 340 * det, 1.2, 0.45)
    mix_into(l, rumble, 0.0)
    mix_into(r, rumble, 0.006)
    latch = pitch_drop(0.22, 160 * det, 48 * det, 12.0, 0.002, 0.65)
    mix_into(l, latch, 0.24)
    mix_into(r, latch, 0.243)
    ch_l = swell_chord(dur, [(73.42 * det, 0.36, 0.18), (110.0 * det, 0.32, 0.22), (220.0 * det, 0.28, 0.28), (329.63 * det, 0.18, 0.36)], 0.14, 0.48, 4.0)
    ch_r = swell_chord(dur, [(73.42 * det, 0.36, 0.18), (110.0 * det, 0.32, 0.23), (220.0 * det, 0.28, 0.27), (329.63 * det, 0.18, 0.37)], 0.14, 0.48, -4.0)
    mix_into(l, ch_l)
    mix_into(r, ch_r)
    clang = modal_hit(0.55, [(440.0 * det, 6.0, 0.26), (880.0 * det, 9.0, 0.20), (1480.0 * det, 14.0, 0.12)], 0.002)
    mix_into(l, clang, 0.24)
    mix_into(r, clang, 0.246)
    return l, r


def gen_victory(rng: random.Random) -> tuple[list[float], list[float]]:
    dur = 2.20
    l = make_buf(dur)
    r = make_buf(dur)
    # Grounded dark-fantasy triumph: deep percussive strike + D-minor-add9 resolution
    impact = pitch_drop(0.45, 130, 44, 6.0, 0.003, 0.72)
    mix_into(l, impact, 0.0)
    mix_into(r, impact, 0.002)
    mix_into(l, noise_burst(rng, 0.22, 0.003, 14, "bp", 950, 1.3, 0.34), 0.0)
    mix_into(r, noise_burst(rng, 0.22, 0.003, 14, "bp", 1050, 1.3, 0.34), 0.004)
    notes_l = [
        (73.42, 0.38, 0.02),
        (146.83, 0.34, 0.04),
        (220.0, 0.32, 0.18),
        (293.66, 0.28, 0.34),
        (349.23, 0.24, 0.52),
        (329.63, 0.22, 0.68),  # add9 dark-noble tension-resolution
    ]
    notes_r = [(f, a, s + 0.008) for f, a, s in notes_l]
    mix_into(l, swell_chord(dur, notes_l, 0.14, 0.75, 4.5))
    mix_into(r, swell_chord(dur, notes_r, 0.14, 0.75, -4.5))
    bell = modal_hit(1.3, [(293.66, 2.8, 0.24), (440.0, 3.4, 0.20), (880.0, 5.2, 0.10)], 0.005)
    mix_into(l, bell, 0.52)
    mix_into(r, bell, 0.528)
    return l, r


def gen_alt_victory_generic(rng: random.Random) -> tuple[list[float], list[float]]:
    dur = 2.20
    l = make_buf(dur)
    r = make_buf(dur)
    # Authoritative low sub-impact + sustained dark modal brass/iron chord
    impact = pitch_drop(0.55, 118, 38, 5.0, 0.003, 0.78)
    mix_into(l, impact, 0.0)
    mix_into(r, impact, 0.003)
    notes_l = [
        (73.42, 0.42, 0.0),
        (110.0, 0.34, 0.10),
        (146.83, 0.34, 0.22),
        (220.0, 0.30, 0.36),
        (329.63, 0.22, 0.50),
        (440.0, 0.22, 0.62),
    ]
    notes_r = [(f, a, s + 0.010) for f, a, s in notes_l]
    mix_into(l, swell_chord(dur, notes_l, 0.18, 0.80, 5.5))
    mix_into(r, swell_chord(dur, notes_r, 0.18, 0.80, -5.5))
    iron = modal_hit(1.4, [(146.83, 2.5, 0.26), (440.0, 3.6, 0.22), (659.25, 4.8, 0.14), (1318.5, 8.0, 0.08)], 0.004)
    mix_into(l, iron, 0.36)
    mix_into(r, iron, 0.37)
    mix_into(l, noise_burst(rng, 0.40, 0.02, 8.0, "bp", 1500, 1.5, 0.24), 0.12)
    mix_into(r, noise_burst(rng, 0.40, 0.02, 8.0, "bp", 1650, 1.5, 0.24), 0.13)
    return l, r


def gen_defeat(rng: random.Random) -> tuple[list[float], list[float]]:
    dur = 2.00
    l = make_buf(dur)
    r = make_buf(dur)
    # Sombre descending Phrygian fifth (A2 -> Eb2 -> D2) + hollow power-down
    mix_into(l, pitch_drop(0.45, 110, 42, 6.0, 0.006, 0.55), 0.0)
    mix_into(r, pitch_drop(0.45, 110, 42, 6.0, 0.006, 0.55), 0.004)
    notes_l = [
        (110.0, 0.34, 0.04),
        (220.0, 0.22, 0.04),
        (77.78, 0.36, 0.42),  # Eb2 Phrygian tension
        (155.56, 0.24, 0.42),
        (73.42, 0.40, 0.82),  # D2 dark settle
        (146.83, 0.22, 0.82),
    ]
    notes_r = [(f, a, s + 0.008) for f, a, s in notes_l]
    mix_into(l, swell_chord(dur, notes_l, 0.10, 0.72, 3.5))
    mix_into(r, swell_chord(dur, notes_r, 0.10, 0.72, -3.5))
    mix_into(l, noise_burst(rng, 0.45, 0.03, 6.5, "lp", 480, 1.0, 0.28), 0.10)
    mix_into(r, noise_burst(rng, 0.45, 0.03, 6.5, "lp", 520, 1.0, 0.28), 0.11)
    return l, r


def main() -> None:
    rng = random.Random(92)
    results: list[tuple[str, int, float, float]] = []

    wav_specs = [
        # Category 1 — UI
        ("ui_confirm_01", gen_ui_confirm(rng, 0), -20.0),
        ("ui_confirm_02", gen_ui_confirm(rng, 1), -20.0),
        ("ui_cancel_01", gen_ui_cancel(rng, 0), -21.0),
        ("ui_cancel_02", gen_ui_cancel(rng, 1), -21.0),
        ("ui_error_01", gen_ui_error(rng, 0), -18.0),
        ("ui_error_02", gen_ui_error(rng, 1), -18.0),
        # Category 3 — Card Lifecycle
        ("card_draw_01", gen_card_draw(rng, 0), -17.0),
        ("card_draw_02", gen_card_draw(rng, 1), -17.0),
        ("card_draw_03", gen_card_draw(rng, 2), -17.0),
        ("card_draw_opening_01", gen_card_draw_opening(rng, 0), -17.0),
        ("card_draw_opening_02", gen_card_draw_opening(rng, 1), -17.0),
        ("card_discard_01", gen_card_discard(rng, 0), -18.0),
        ("card_discard_02", gen_card_discard(rng, 1), -18.0),
        ("card_reveal_01", gen_card_reveal(rng, 0), -17.0),
        ("card_reveal_02", gen_card_reveal(rng, 1), -17.0),
        # Category 4 — Resources + Restrained Faction Knowledge Accents
        ("study_01", gen_study(rng, 0), -16.0),
        ("study_02", gen_study(rng, 1), -16.0),
        ("knowledge_gain_01", gen_knowledge_gain(rng, 0), -16.0),
        ("knowledge_gain_02", gen_knowledge_gain(rng, 1), -16.0),
        ("knowledge_gain_parallax", gen_knowledge_gain(rng, 0, "parallax"), -16.0),
        ("knowledge_gain_strain", gen_knowledge_gain(rng, 0, "strain"), -16.0),
        ("knowledge_gain_covenant", gen_knowledge_gain(rng, 0, "covenant"), -16.0),
        ("knowledge_gain_ash", gen_knowledge_gain(rng, 0, "ash"), -16.0),
        ("knowledge_gain_aegis", gen_knowledge_gain(rng, 0, "aegis"), -16.0),
        ("debt_incur", gen_debt_incur(rng), -14.0),
        # Category 5 — Card Plays
        ("card_play_unit_01", gen_card_play_unit(rng, 0), -16.0),
        ("card_play_unit_02", gen_card_play_unit(rng, 1), -16.0),
        ("card_play_unit_03", gen_card_play_unit(rng, 2), -16.0),
        ("card_play_asset_01", gen_card_play_asset(rng, 0), -16.0),
        ("card_play_asset_02", gen_card_play_asset(rng, 1), -16.0),
        ("card_play_action_01", gen_card_play_action(rng, 0), -16.0),
        ("card_play_action_02", gen_card_play_action(rng, 1), -16.0),
        ("card_play_fast_01", gen_card_play_fast(rng, 0), -14.0),
        ("card_play_fast_02", gen_card_play_fast(rng, 1), -14.0),
        ("ability_activate_01", gen_ability_activate(rng, 0), -17.0),
        ("ability_activate_02", gen_ability_activate(rng, 1), -17.0),
        # Category 6 — Combat, Shield, Damage & Death
        ("attack_01", gen_attack(rng, 0), -15.0),
        ("attack_02", gen_attack(rng, 1), -15.0),
        ("block_declare_01", gen_block_declare(rng, 0), -15.0),
        ("block_declare_02", gen_block_declare(rng, 1), -15.0),
        ("combat_clash_01", gen_combat_clash(rng, 0), -13.0),
        ("combat_clash_02", gen_combat_clash(rng, 1), -13.0),
        ("combat_clash_03", gen_combat_clash(rng, 2), -13.0),
        ("shield_absorb_01", gen_shield_absorb(rng, 0), -15.0),
        ("shield_absorb_02", gen_shield_absorb(rng, 1), -15.0),
        ("shield_break_01", gen_shield_break(rng, 0), -13.0),
        ("shield_break_02", gen_shield_break(rng, 1), -13.0),
        ("damage_unit_01", gen_damage_unit(rng, 0), -14.0),
        ("damage_unit_02", gen_damage_unit(rng, 1), -14.0),
        ("damage_unit_03", gen_damage_unit(rng, 2), -14.0),
        ("damage_01", gen_damage_player(rng, 0), -13.0),
        ("damage_02", gen_damage_player(rng, 1), -13.0),
        ("damage_03", gen_damage_player(rng, 2), -13.0),
        ("unit_death_01", gen_unit_death(rng, 0), -14.0),
        ("unit_death_02", gen_unit_death(rng, 1), -14.0),
        # Category 8 — Turn Transitions
        ("turn_start_player", gen_turn_start_player(rng), -16.0),
        ("turn_start_opponent", gen_turn_start_opponent(rng), -18.0),
        ("turn_end", gen_turn_end(rng), -17.0),
    ]

    for name, buf, lufs in wav_specs:
        results.append(save_wav_mono(name, buf, lufs))

    ogg_specs = [
        ("transform_unit_01", *gen_transform_unit(rng, 0), -12.0),
        ("transform_unit_02", *gen_transform_unit(rng, 1), -12.0),
        ("transform_asset_01", *gen_transform_asset(rng, 0), -12.0),
        ("transform_asset_02", *gen_transform_asset(rng, 1), -12.0),
        ("alt_victory_generic", *gen_alt_victory_generic(rng), -11.0),
        ("victory", *gen_victory(rng), -11.0),
        ("defeat", *gen_defeat(rng), -12.0),
    ]

    for name, left, right, lufs in ogg_specs:
        results.append(save_ogg_stereo(name, left, right, lufs))

    total_bytes = sum(sz for _, sz, _, _ in results)
    for fname, sz, dur, peak_db in results:
        assert peak_db <= -0.95, f"Peak exceeded -1.0 dBTP for {fname}: {peak_db:.2f}"
    print(f"Generated {len(results)} audio files ({total_bytes / (1024 * 1024):.2f} MB total)")


if __name__ == "__main__":
    main()
