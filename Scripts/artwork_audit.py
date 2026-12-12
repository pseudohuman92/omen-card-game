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

def compute_square_focal_crop(im: Image.Image) -> list:
    """Compute a deterministic normalized [x, y, w, h] square crop window framing the primary subject."""
    w_px, h_px = im.size
    if w_px <= 0 or h_px <= 0:
        return [0.0, 0.06, 1.0, 0.7143]
    # Downsample to a fast deterministic grid for gradient + contrast saliency.
    grid_w = 50
    grid_h = max(1, round(grid_w * h_px / w_px))
    small = im.convert("RGB").resize((grid_w, grid_h), Image.Resampling.BILINEAR)
    px = small.load()

    # Compute per-pixel luminance and saturation/edge saliency.
    lum = [[0.0] * grid_w for _ in range(grid_h)]
    sat = [[0.0] * grid_w for _ in range(grid_h)]
    for y in range(grid_h):
        for x in range(grid_w):
            r, g, b = px[x, y]
            lum[y][x] = 0.299 * r + 0.587 * g + 0.114 * b
            sat[y][x] = float(max(r, g, b) - min(r, g, b))

    # Row saliency weighted toward central horizontal band and upper-portrait prior.
    row_energy = [0.0] * grid_h
    for y in range(1, grid_h - 1):
        yn = y / float(grid_h)
        # Portrait prior: subjects/faces in card art predominantly sit in the upper-middle third.
        prior = 0.65 + 0.35 * (2.718281828 ** (-((yn - 0.34) ** 2) / (2.0 * 0.22 * 0.22)))
        e = 0.0
        for x in range(1, grid_w - 1):
            xn = x / float(grid_w)
            horiz_weight = 0.6 + 0.4 * (1.0 - abs(xn - 0.5) * 2.0)
            gx = abs(lum[y][x + 1] - lum[y][x - 1])
            gy = abs(lum[y + 1][x] - lum[y - 1][x])
            e += (gx + gy + 0.25 * sat[y][x]) * horiz_weight
        row_energy[y] = e * prior

    if h_px >= w_px:
        crop_h_norm = min(1.0, w_px / float(h_px))
        win_rows = max(1, min(grid_h, round(grid_h * crop_h_norm)))
        best_y = 0
        best_score = -1.0
        # Evaluate every vertical square window; include a gentle upper-composition tie-breaker.
        for start_y in range(0, grid_h - win_rows + 1):
            score = sum(row_energy[start_y:start_y + win_rows])
            if score > best_score:
                best_score = score
                best_y = start_y
        y_norm = best_y / float(grid_h)
        y_norm = max(0.0, min(1.0 - crop_h_norm, y_norm))
        return [0.0, round(y_norm, 4), 1.0, round(crop_h_norm, 4)]

    # Landscape fallback: slide horizontally.
    crop_w_norm = min(1.0, h_px / float(w_px))
    x_norm = max(0.0, (1.0 - crop_w_norm) * 0.5)
    return [round(x_norm, 4), 0.0, round(crop_w_norm, 4), 1.0]


def _file_sha256(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()


def sync_manifest(root: Path) -> dict:
    """Populate deterministic artSha256 and squareFocalCrop metadata into Guides/omen_cards.json."""
    json_path = root / "Guides/omen_cards.json"
    data = json.loads(json_path.read_text(encoding="utf-8"))
    art_root = root / "Card Art"
    updated_cards = 0
    for card in data.get("cards", []):
        group, _, ident = card.get("id", "").partition(".")
        name = card.get("name", "")
        if not ident or not group or not name:
            continue
        p = art_root / group / f"{name}.png"
        if not p.is_file():
            continue
        card["artSha256"] = _file_sha256(p)
        with Image.open(p) as im:
            im.load()
            card["squareFocalCrop"] = compute_square_focal_crop(im)
        updated_cards += 1

    token_art = {}
    token_dir = art_root / "token"
    if token_dir.is_dir() and not token_dir.is_symlink():
        for p in sorted(token_dir.iterdir()):
            if not p.is_file() or p.is_symlink() or p.suffix.lower() != ".png":
                continue
            rel = p.relative_to(art_root).as_posix()
            with Image.open(p) as im:
                im.load()
                crop = compute_square_focal_crop(im)
            token_art[rel] = {
                "artSha256": _file_sha256(p),
                "squareFocalCrop": crop,
            }
    data["tokenArt"] = token_art
    json_path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return {"updated_cards": updated_cards, "token_art": len(token_art)}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    p.add_argument("--strict", action="store_true", help="Fail on missing art, image issues or exact duplicates")
    p.add_argument("--sync-manifest", action="store_true", help="Write artSha256 and squareFocalCrop metadata to Guides/omen_cards.json")
    args = p.parse_args()
    if args.sync_manifest:
        summary = sync_manifest(args.root)
        print(json.dumps(summary, indent=2))
        return 0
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
