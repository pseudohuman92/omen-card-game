"""Read-only catalogue/artwork audit. Missing art is reported, not fabricated."""
import argparse
import hashlib
import json
from pathlib import Path
from collections import defaultdict
from PIL import Image, ImageOps

def audit(root):
    cards = json.loads((root / "Guides/omen_cards.json").read_text(encoding="utf-8"))["cards"]
    art = root / "Card Art"
    if not art.is_dir():
        raise ValueError("Card Art directory missing")
    expected = {}
    for card in cards:
        group, _, ident = card["id"].partition(".")
        name = card["name"]
        if not ident or any(x in group + name for x in ("/", "\\", "\x00")) or group in ("", ".", ".."):
            raise ValueError("Unsafe card path")
        key = f"{group}/{name}.png"
        if key in expected:
            raise ValueError("Duplicate expected artwork path")
        expected[key] = card["id"]
    found = {p.relative_to(art).as_posix(): p for p in art.rglob("*.png")
             if p.is_file() and not p.is_symlink() and p.relative_to(art).parts[0] in {k.split("/")[0] for k in expected}}
    rows, hashes = [], defaultdict(list)
    for key in sorted(expected.keys() & found.keys()):
        p = found[key]
        issues = []
        size = None
        digest = None
        try:
            with Image.open(p) as im:
                im.load()
                size = list(im.size)
                if im.format != "PNG":
                    issues.append("not_png")
                if im.width * 7 != im.height * 5:
                    issues.append("aspect_ratio")
                rgba = im.convert("RGBA")
                if rgba.getchannel("A").getextrema()[0] != 255:
                    issues.append("transparency")
                for edge, box in {"top": (0,0,im.width,1), "bottom": (0,im.height-1,im.width,im.height),
                                  "left": (0,0,1,im.height), "right": (im.width-1,0,im.width,im.height)}.items():
                    cropped = rgba.crop(box)
                    pixels = list(cropped.get_flattened_data() if hasattr(cropped, "get_flattened_data") else cropped.getdata())
                    for label, predicate in (("white", lambda v: min(v[:3]) >= 245), ("black", lambda v: max(v[:3]) <= 10)):
                        if sum(predicate(v) for v in pixels) / len(pixels) >= .98:
                            issues.append(f"possible_{label}_border:{edge}")
                digest = hashlib.sha256(rgba.tobytes() + str(size).encode()).hexdigest()
                hashes[digest].append(key)
        except (OSError, ValueError, Image.DecompressionBombError):
            issues.append("decode_failed")
        rows.append({"path":key,"id":expected[key],"size":size,"pixel_sha256":digest,"issues":issues})
    return {"total":len(expected),"existing":len(rows),"missing":[{"path":k,"id":expected[k]} for k in sorted(expected.keys()-found.keys())],
            "orphaned":sorted(found.keys()-expected.keys()),"images":rows,
            "exact_duplicates":[v for v in hashes.values() if len(v)>1]}

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    p.add_argument("--strict", action="store_true", help="Fail on missing art, image issues or exact duplicates")
    args = p.parse_args()
    report = audit(args.root)
    print(json.dumps(report, indent=2))
    return int(args.strict and bool(report["missing"] or report["exact_duplicates"] or any(x["issues"] for x in report["images"])))

if __name__ == "__main__":
    raise SystemExit(main())
