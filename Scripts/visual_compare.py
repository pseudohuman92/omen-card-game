"""Compare Godot VisualEvidence / visual-audit PNG checkpoints with perceptual tolerance,
diff-image generation, and --update-golden baseline management."""
from __future__ import annotations

import argparse
import json
import shutil
from pathlib import Path
from PIL import Image, ImageChops


def _list_pngs(directory: Path) -> dict[str, Path]:
    return {
        p.name: p
        for p in directory.glob("*.png")
        if p.is_file() and not p.is_symlink()
    }


def _write_diff_image(candidate_rgb: Image.Image, diff_rgb: Image.Image, threshold: int, out_path: Path) -> None:
    out_path.parent.mkdir(parents=True, exist_ok=True)
    gray = candidate_rgb.convert("L")
    gray_pixels = gray.get_flattened_data() if hasattr(gray, "get_flattened_data") else gray.getdata()
    diff_pixels = diff_rgb.get_flattened_data() if hasattr(diff_rgb, "get_flattened_data") else diff_rgb.getdata()
    out_pixels = [
        (255, 48, 180) if max(dv) > threshold else (gv // 2, gv // 2, gv // 2)
        for gv, dv in zip(gray_pixels, diff_pixels)
    ]
    viz = Image.new("RGB", candidate_rgb.size)
    viz.putdata(out_pixels)
    viz.save(out_path)


def update_golden(baseline: Path, candidate: Path) -> dict:
    if not candidate.is_dir():
        raise ValueError("Candidate directory missing")
    cand_pngs = _list_pngs(candidate)
    if not cand_pngs:
        raise ValueError("Candidate directory contains no PNG checkpoints")
    baseline.mkdir(parents=True, exist_ok=True)
    existing = _list_pngs(baseline)
    removed: list[str] = []
    for stale_name in sorted(existing.keys() - cand_pngs.keys()):
        existing[stale_name].unlink()
        removed.append(stale_name)
    updated: list[str] = []
    for name in sorted(cand_pngs.keys()):
        shutil.copy2(cand_pngs[name], baseline / name)
        updated.append(name)
    return {
        "passed": True,
        "mode": "update_golden",
        "baseline": str(baseline),
        "updated": updated,
        "removed": removed,
        "count": len(updated),
    }


def compare(
    baseline: Path,
    candidate: Path,
    threshold: int = 12,
    max_changed: float = 0.01,
    diff_dir: Path | None = None,
) -> dict:
    if not 0 <= threshold <= 255 or not 0 <= max_changed <= 1:
        raise ValueError("invalid thresholds")
    if not baseline.is_dir() or not candidate.is_dir():
        raise ValueError("Comparison directory missing")
    a = _list_pngs(baseline)
    b = _list_pngs(candidate)
    rows: list[dict] = []
    diff_images: list[str] = []
    for name in sorted(a.keys() & b.keys()):
        try:
            with Image.open(a[name]) as x, Image.open(b[name]) as y:
                x, y = x.convert("RGB"), y.convert("RGB")
                if x.size != y.size:
                    rows.append({"checkpoint": name, "status": "size_mismatch"})
                    continue
                if x.width == 0 or x.height == 0:
                    rows.append({"checkpoint": name, "status": "empty_image"})
                    continue
                diff = ImageChops.difference(x, y)
                pixels = list(diff.get_flattened_data() if hasattr(diff, "get_flattened_data") else diff.getdata())
                total_px = x.width * x.height
                changed_px = 0
                channel_sum = 0
                max_delta = 0
                for r, g, bl in pixels:
                    m = r if r >= g and r >= bl else (g if g >= bl else bl)
                    if m > threshold:
                        changed_px += 1
                    if m > max_delta:
                        max_delta = m
                    channel_sum += r + g + bl
                fraction = changed_px / total_px
                mean_delta = round(channel_sum / (total_px * 3), 4)
                status = "passed" if fraction <= max_changed else "changed"
                row = {
                    "checkpoint": name,
                    "changed_fraction": fraction,
                    "mean_delta": mean_delta,
                    "max_delta": max_delta,
                    "status": status,
                }
                if diff_dir is not None and status == "changed":
                    out_diff = diff_dir / name
                    _write_diff_image(y, diff, threshold, out_diff)
                    row["diff_image"] = str(out_diff)
                    diff_images.append(str(out_diff))
                rows.append(row)
        except (OSError, ValueError, Image.DecompressionBombError):
            rows.append({"checkpoint": name, "status": "decode_failed"})
    missing, extra = sorted(a.keys() - b.keys()), sorted(b.keys() - a.keys())
    passed = bool(rows) and not missing and not extra and all(r["status"] == "passed" for r in rows)
    report: dict = {
        "passed": passed,
        "threshold": threshold,
        "max_changed": max_changed,
        "missing": missing,
        "extra": extra,
        "checkpoints": rows,
    }
    if diff_dir is not None:
        report["diff_images"] = diff_images
    return report


def main(argv: list[str] | None = None) -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("baseline", type=Path)
    p.add_argument("candidate", type=Path)
    p.add_argument("--threshold", type=int, default=12)
    p.add_argument("--max-changed", type=float, default=0.01)
    p.add_argument("--diff-dir", type=Path, default=None, help="Directory to write perceptual diff PNGs for failed checkpoints.")
    p.add_argument("--update-golden", action="store_true", help="Copy candidate PNGs into baseline directory and prune stale baselines.")
    a = p.parse_args(argv)
    if a.update_golden:
        try:
            report = update_golden(a.baseline, a.candidate)
        except ValueError as exc:
            p.error(str(exc))
        print(json.dumps(report, indent=2))
        return 0
    if not 0 <= a.threshold <= 255 or not 0 <= a.max_changed <= 1:
        p.error("invalid thresholds")
    try:
        report = compare(a.baseline, a.candidate, a.threshold, a.max_changed, diff_dir=a.diff_dir)
    except ValueError as exc:
        p.error(str(exc))
    print(json.dumps(report, indent=2))
    return int(not report["passed"])


if __name__ == "__main__":
    raise SystemExit(main())
