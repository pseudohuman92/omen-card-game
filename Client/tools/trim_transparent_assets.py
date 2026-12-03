#!/usr/bin/env python3
"""Crop fully transparent outer rows and columns from PNG assets."""

from pathlib import Path

from PIL import Image


assets = Path(__file__).resolve().parents[1] / "assets"
changed = 0
for path in sorted(assets.rglob("*.png")):
    with Image.open(path) as source:
        if source.mode not in ("RGBA", "LA") and "transparency" not in source.info:
            continue
        image = source.convert("RGBA")
        bounds = image.getchannel("A").getbbox()
        if bounds is None or bounds == (0, 0, image.width, image.height):
            continue
        cropped = image.crop(bounds)
        save_options = {}
        if "icc_profile" in source.info:
            save_options["icc_profile"] = source.info["icc_profile"]
        cropped.save(path, **save_options)
        changed += 1
print(f"Trimmed transparent margins from {changed} PNG assets.")
