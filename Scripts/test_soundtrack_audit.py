"""Automated audio & metadata audit for OMEN's Original Soundtrack (OMEN-AUDIO-003).

Verifies all 8 seamless looping soundtrack themes and 2 non-looping outcome
stingers under ``Client/assets/music/``:
  1. File existence and valid Ogg Vorbis container + Vorbis ID header (48 kHz stereo).
  2. Godot ``.ogg.import`` metadata parity (``loop=true`` on loops, ``loop=false`` on stingers).
  3. Decoded duration bounds, non-silence, true stereo image, and zero-clipping peak ceiling.
  4. Compact total soundtrack payload (<= 10 MB for web/itch.io delivery).
  5. Canonical ``SoundEffects.gd`` music path and ``Guides/docs/SOUNDTRACK_GUIDE.md`` coverage.
"""

from __future__ import annotations

import array
import math
import re
import shutil
import struct
import subprocess
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]
MUSIC_DIR = REPO_ROOT / "Client" / "assets" / "music"
SOUNDTRACK_GUIDE = REPO_ROOT / "Guides" / "docs" / "SOUNDTRACK_GUIDE.md"
SOUND_EFFECTS_GD = REPO_ROOT / "Client" / "src" / "GlobalScripts" / "SoundEffects.gd"

EXPECTED_TRACKS: tuple[tuple[str, bool, float, float], ...] = (
    # (filename, expected_loop, min_duration_s, max_duration_s)
    ("omen_dead_signal.ogg", True, 60.0, 120.0),
    ("omen_ledger_archive.ogg", True, 45.0, 100.0),
    ("omen_ash_and_iron.ogg", True, 45.0, 100.0),
    ("omen_mycelium_veil.ogg", True, 45.0, 100.0),
    ("omen_parallax_horizon.ogg", True, 45.0, 100.0),
    ("omen_final_reckoning.ogg", True, 35.0, 90.0),
    ("omen_the_conclave.ogg", True, 45.0, 100.0),
    ("omen_sanctum_codex.ogg", True, 45.0, 100.0),
    ("omen_victory_fanfare.ogg", False, 6.0, 10.0),
    ("omen_defeat_dirge.ogg", False, 6.0, 10.0),
)

MAX_TOTAL_BYTES = 10 * 1024 * 1024  # 10 MB ceiling across all 10 tracks
MAX_PEAK_DBFS = -0.8  # Guarantees zero clipping (<= -1.0 dBFS master + Vorbis margin)
MIN_RMS_DBFS = -28.0
MAX_RMS_DBFS = -10.0


def parse_ogg_vorbis_header(path: Path) -> tuple[int, int]:
    """Parse Ogg page 0 and Vorbis identification header -> (channels, sample_rate)."""
    raw = path.read_bytes()
    if len(raw) < 58 or raw[:4] != b"OggS":
        raise ValueError(f"{path.name}: missing OggS capture pattern")
    num_segments = raw[26]
    header_end = 27 + num_segments
    packet = raw[header_end : header_end + 30]
    if len(packet) < 30 or packet[:7] != b"\x01vorbis":
        raise ValueError(f"{path.name}: missing Vorbis identification header")
    channels = packet[11]
    sample_rate = struct.unpack_from("<I", packet, 12)[0]
    return channels, sample_rate


def decode_ogg_metrics(path: Path) -> dict[str, float]:
    """Decode an Ogg Vorbis file via ffmpeg to float32 stereo PCM and compute audio metrics."""
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        raise RuntimeError("ffmpeg is required to decode Ogg Vorbis PCM for soundtrack audit")
    cmd = [
        ffmpeg,
        "-v",
        "error",
        "-i",
        str(path),
        "-f",
        "f32le",
        "-ac",
        "2",
        "-ar",
        "48000",
        "pipe:1",
    ]
    proc = subprocess.run(cmd, capture_output=True, check=True)
    samples = array.array("f")
    samples.frombytes(proc.stdout)
    total_floats = len(samples)
    if total_floats < 2:
        raise ValueError(f"{path.name}: decoded zero PCM samples")

    frames = total_floats // 2
    duration_s = frames / 48000.0
    peak = 0.0
    sum_sq_l = 0.0
    sum_sq_r = 0.0
    diff_sq = 0.0
    for i in range(0, frames * 2, 2):
        l_val = samples[i]
        r_val = samples[i + 1]
        a_l = abs(l_val)
        a_r = abs(r_val)
        if a_l > peak:
            peak = a_l
        if a_r > peak:
            peak = a_r
        sum_sq_l += l_val * l_val
        sum_sq_r += r_val * r_val
        d = l_val - r_val
        diff_sq += d * d

    rms_all = math.sqrt((sum_sq_l + sum_sq_r) / (2.0 * frames))
    rms_l = math.sqrt(sum_sq_l / frames)
    rms_r = math.sqrt(sum_sq_r / frames)
    stereo_diff_rms = math.sqrt(diff_sq / frames)
    return {
        "duration_s": duration_s,
        "peak_dbfs": 20.0 * math.log10(max(peak, 1e-12)),
        "rms_dbfs": 20.0 * math.log10(max(rms_all, 1e-12)),
        "rms_l_dbfs": 20.0 * math.log10(max(rms_l, 1e-12)),
        "rms_r_dbfs": 20.0 * math.log10(max(rms_r, 1e-12)),
        "stereo_diff_rms": stereo_diff_rms,
    }


class SoundtrackAuditTest(unittest.TestCase):
    def test_all_tracks_exist_with_valid_ogg_vorbis_headers(self) -> None:
        total_bytes = 0
        for filename, _, _, _ in EXPECTED_TRACKS:
            path = MUSIC_DIR / filename
            self.assertTrue(path.is_file(), f"Missing soundtrack asset: {path}")
            size = path.stat().st_size
            self.assertGreater(size, 20_000, f"{filename} is unexpectedly small ({size} bytes)")
            total_bytes += size
            channels, sample_rate = parse_ogg_vorbis_header(path)
            self.assertEqual(channels, 2, f"{filename}: expected stereo (2 channels), got {channels}")
            self.assertEqual(sample_rate, 48000, f"{filename}: expected 48000 Hz, got {sample_rate}")
        self.assertLessEqual(
            total_bytes,
            MAX_TOTAL_BYTES,
            f"Total soundtrack size {total_bytes / (1024 * 1024):.2f} MB exceeds {MAX_TOTAL_BYTES / (1024 * 1024):.1f} MB budget",
        )

    def test_godot_import_metadata_loop_flags(self) -> None:
        for filename, expected_loop, _, _ in EXPECTED_TRACKS:
            import_path = MUSIC_DIR / f"{filename}.import"
            self.assertTrue(import_path.is_file(), f"Missing Godot import metadata: {import_path}")
            text = import_path.read_text(encoding="utf-8")
            self.assertIn('importer="oggvorbisstr"', text, f"{import_path.name}: unexpected importer")
            expected_line = f"loop={'true' if expected_loop else 'false'}"
            self.assertIn(expected_line, text, f"{import_path.name}: expected '{expected_line}'")

    def test_decoded_audio_duration_loudness_stereo_and_zero_clipping(self) -> None:
        if not shutil.which("ffmpeg"):
            self.skipTest("ffmpeg not installed on PATH")
        for filename, _, min_dur, max_dur in EXPECTED_TRACKS:
            path = MUSIC_DIR / filename
            metrics = decode_ogg_metrics(path)
            with self.subTest(track=filename):
                self.assertGreaterEqual(
                    metrics["duration_s"],
                    min_dur,
                    f"{filename}: duration {metrics['duration_s']:.2f}s < {min_dur}s",
                )
                self.assertLessEqual(
                    metrics["duration_s"],
                    max_dur,
                    f"{filename}: duration {metrics['duration_s']:.2f}s > {max_dur}s",
                )
                self.assertLessEqual(
                    metrics["peak_dbfs"],
                    MAX_PEAK_DBFS,
                    f"{filename}: peak {metrics['peak_dbfs']:.2f} dBFS exceeds {MAX_PEAK_DBFS} dBFS ceiling",
                )
                self.assertGreaterEqual(
                    metrics["rms_dbfs"],
                    MIN_RMS_DBFS,
                    f"{filename}: RMS {metrics['rms_dbfs']:.2f} dBFS too quiet / silent",
                )
                self.assertLessEqual(
                    metrics["rms_dbfs"],
                    MAX_RMS_DBFS,
                    f"{filename}: RMS {metrics['rms_dbfs']:.2f} dBFS overly loud",
                )
                self.assertGreater(
                    metrics["stereo_diff_rms"],
                    1e-4,
                    f"{filename}: stereo channels are identical (collapsed mono)",
                )

    def test_sound_effects_canonical_music_path_resolves(self) -> None:
        text = SOUND_EFFECTS_GD.read_text(encoding="utf-8")
        match = re.search(r'MUSIC_TRACK_PATH\s*:=\s*"res://([^"]+)"', text)
        self.assertIsNotNone(match, "SoundEffects.gd missing MUSIC_TRACK_PATH constant")
        rel_asset = match.group(1)
        resolved = REPO_ROOT / "Client" / rel_asset
        self.assertTrue(resolved.is_file(), f"Canonical music path missing: {resolved}")

    def test_soundtrack_guide_documents_all_tracks(self) -> None:
        self.assertTrue(SOUNDTRACK_GUIDE.is_file(), f"Missing {SOUNDTRACK_GUIDE}")
        guide_text = SOUNDTRACK_GUIDE.read_text(encoding="utf-8")
        for filename, _, _, _ in EXPECTED_TRACKS:
            self.assertIn(filename, guide_text, f"SOUNDTRACK_GUIDE.md missing entry for {filename}")


if __name__ == "__main__":
    unittest.main()
