"""Read-only catalogue/artwork audit. Missing art is reported, not fabricated."""
import argparse
import hashlib
import json
import re
from pathlib import Path
from collections import defaultdict
from PIL import Image, ImageOps

SAFE_VARIANT_ID_RE = re.compile(r"^[a-z0-9][a-z0-9_-]{0,47}$")


def _inspect_png(p: Path):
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
    except (OSError, ValueError, Image.DecompressionBombError):
        issues.append("decode_failed")
    return size, digest, issues


def audit(root):
    cards = json.loads((root / "Guides/omen_cards.json").read_text(encoding="utf-8"))["cards"]
    art = root / "Card Art"
    if not art.is_dir():
        raise ValueError("Card Art directory missing")
    expected = {}
    cards_by_name = {}
    for card in cards:
        group, _, ident = card["id"].partition(".")
        name = card["name"]
        if not ident or any(x in group + name for x in ("/", "\\", "\x00")) or group in ("", ".", ".."):
            raise ValueError("Unsafe card path")
        key = f"{group}/{name}.png"
        if key in expected:
            raise ValueError("Duplicate expected artwork path")
        expected[key] = card["id"]
        cards_by_name[name] = card["id"]
    found = {p.relative_to(art).as_posix(): p for p in art.rglob("*.png")
             if p.is_file() and not p.is_symlink() and p.relative_to(art).parts[0] in {k.split("/")[0] for k in expected}}
    rows, hashes = [], defaultdict(list)
    for key in sorted(expected.keys() & found.keys()):
        p = found[key]
        size, digest, issues = _inspect_png(p)
        if digest:
            hashes[digest].append(key)
        rows.append({"path":key,"id":expected[key],"size":size,"pixel_sha256":digest,"issues":issues})

    variant_rows = []
    variant_hashes = defaultdict(list)
    variants_dir = art / "variants"
    if variants_dir.is_dir() and not variants_dir.is_symlink():
        for p in sorted(variants_dir.iterdir()):
            if not p.is_file() or p.is_symlink() or p.suffix.lower() != ".png":
                continue
            rel = p.relative_to(art).as_posix()
            size, digest, issues = _inspect_png(p)
            stem = p.stem
            card_name = ""
            variant_id = ""
            target_id = None
            if "__" not in stem:
                issues.append("invalid_variant_filename")
            else:
                card_name, variant_id = stem.rsplit("__", 1)
                if not SAFE_VARIANT_ID_RE.match(variant_id):
                    issues.append("invalid_variant_id")
                target_id = cards_by_name.get(card_name)
                if target_id is None:
                    issues.append("unknown_card_target")
            if digest:
                variant_hashes[digest].append(rel)
                if digest in hashes:
                    variant_hashes[digest].extend(hashes[digest])
            variant_rows.append({
                "path": rel,
                "id": target_id,
                "name": card_name,
                "art_variant_id": variant_id,
                "size": size,
                "pixel_sha256": digest,
                "issues": issues,
            })

    variant_duplicates = [sorted(set(v)) for v in variant_hashes.values() if len(set(v)) > 1]
    return {
        "total": len(expected),
        "existing": len(rows),
        "missing": [{"path":k,"id":expected[k]} for k in sorted(expected.keys()-found.keys())],
        "orphaned": sorted(found.keys()-expected.keys()),
        "images": rows,
        "exact_duplicates": [v for v in hashes.values() if len(v)>1],
        "variants_total": len(variant_rows),
        "variants": variant_rows,
        "variant_duplicates": variant_duplicates,
    }

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    p.add_argument("--strict", action="store_true", help="Fail on missing art, image issues or exact duplicates")
    args = p.parse_args()
    report = audit(args.root)
    print(json.dumps(report, indent=2))
    failed = bool(
        report["missing"]
        or report["exact_duplicates"]
        or any(x["issues"] for x in report["images"])
        or report["variant_duplicates"]
        or any(x["issues"] for x in report["variants"])
    )
    return int(args.strict and failed)

if __name__ == "__main__":
    raise SystemExit(main())
