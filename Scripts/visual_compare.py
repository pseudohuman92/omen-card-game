"""Compare existing Godot VisualEvidence PNG checkpoints, without launching the game."""
import argparse
import json
from pathlib import Path
from PIL import Image, ImageChops

def compare(baseline, candidate, threshold=12, max_changed=.01):
    if not 0<=threshold<=255 or not 0<=max_changed<=1:
        raise ValueError("invalid thresholds")
    if not baseline.is_dir() or not candidate.is_dir():
        raise ValueError("Comparison directory missing")
    a = {p.name:p for p in baseline.glob("*.png") if p.is_file() and not p.is_symlink()}
    b = {p.name:p for p in candidate.glob("*.png") if p.is_file() and not p.is_symlink()}
    rows = []
    for name in sorted(a.keys() & b.keys()):
        try:
            with Image.open(a[name]) as x, Image.open(b[name]) as y:
                x, y = x.convert("RGB"), y.convert("RGB")
                if x.size != y.size:
                    rows.append({"checkpoint":name,"status":"size_mismatch"})
                    continue
                if x.width == 0 or x.height == 0:
                    rows.append({"checkpoint":name,"status":"empty_image"})
                    continue
                diff = ImageChops.difference(x,y)
                pixels = diff.get_flattened_data() if hasattr(diff, "get_flattened_data") else diff.getdata()
                fraction = sum(max(v)>threshold for v in pixels) / (x.width*x.height)
                rows.append({"checkpoint":name,"changed_fraction":fraction,"status":"passed" if fraction<=max_changed else "changed"})
        except (OSError, ValueError, Image.DecompressionBombError):
            rows.append({"checkpoint":name,"status":"decode_failed"})
    missing, extra = sorted(a.keys()-b.keys()), sorted(b.keys()-a.keys())
    passed = bool(rows) and not missing and not extra and all(r["status"]=="passed" for r in rows)
    return {"passed":passed,"threshold":threshold,"max_changed":max_changed,"missing":missing,"extra":extra,"checkpoints":rows}

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("baseline",type=Path)
    p.add_argument("candidate",type=Path)
    p.add_argument("--threshold",type=int,default=12)
    p.add_argument("--max-changed",type=float,default=.01)
    a = p.parse_args()
    if not 0<=a.threshold<=255 or not 0<=a.max_changed<=1:
        p.error("invalid thresholds")
    try:
        report = compare(a.baseline,a.candidate,a.threshold,a.max_changed)
    except ValueError as exc:
        p.error(str(exc))
    print(json.dumps(report,indent=2))
    return int(not report["passed"])

if __name__ == "__main__":
    raise SystemExit(main())
