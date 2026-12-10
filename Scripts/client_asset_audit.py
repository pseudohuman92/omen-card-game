"""Read-only client image inventory; flags are review candidates, not deletion advice."""
import argparse
import hashlib
import json
import re
from collections import defaultdict
from pathlib import Path
from xml.etree import ElementTree
from PIL import Image

EXTENSIONS = {".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp", ".svg"}
def audit_client(root):
    client = root / "Client"
    assets = client / "assets"
    if not assets.is_dir():
        raise ValueError("Client/assets missing")
    cards = json.loads((root / "Guides/omen_cards.json").read_text(encoding="utf-8"))["cards"]
    paths = sorted(p for p in assets.rglob("*") if p.is_file() and not p.is_symlink() and p.suffix.lower() in EXTENSIONS)
    refs = set()
    for p in client.rglob("*"):
        if p.is_file() and not p.is_symlink() and p.suffix in {".gd", ".tscn", ".tres", ".godot", ".gdshader"} and ".godot" not in p.relative_to(client).parts:
            refs.update(re.findall(r'res://assets/[^"\n\r]+', p.read_text(encoding="utf-8", errors="replace")))
    rows, hashes, pixels, perceptual = [], defaultdict(list), defaultdict(list), []
    for p in paths:
        name = p.relative_to(client).as_posix()
        data = p.read_bytes()
        digest = hashlib.sha256(data).hexdigest()
        hashes[digest].append(name)
        row = {"path":name,"bytes":len(data),"sha256":digest,"literal_reference":("res://"+name) in refs,"issues":[]}
        try:
            if p.suffix.lower()==".svg":
                svg = ElementTree.fromstring(data)
                if svg.tag.split("}")[-1] != "svg":
                    raise ValueError("not svg")
                row["view_box"] = svg.get("viewBox")
                row["declared_size"] = [svg.get("width"),svg.get("height")]
                row["inspection"] = "svg_xml_only"
            else:
                with Image.open(p) as im:
                    im.load()
                    rgba = im.convert("RGBA")
                    alpha = rgba.getchannel("A")
                    bounds = alpha.getbbox()
                    row.update(size=list(im.size),alpha_bounds=list(bounds) if bounds else None,frames=getattr(im,"n_frames",1),inspection="raster_decoded")
                    if not bounds:
                        row["issues"].append("empty_alpha")
                    elif bounds != (0,0,*im.size):
                        row["issues"].append("transparent_padding")
                    if "/card-components/Icons/" in name and im.width != im.height:
                        row["issues"].append("non_square_icon")
                    if "/card-components/Icons/" in name and max(im.size)>512:
                        row["issues"].append("large_icon_review")
                    pixel = hashlib.sha256(rgba.tobytes()+str(im.size).encode()).hexdigest()
                    pixels[pixel].append(name)
                    bg = Image.new("RGBA",im.size,(128,128,128,255))
                    bg.alpha_composite(rgba)
                    thumb_im = bg.convert("L").resize((9,8),Image.Resampling.LANCZOS)
                    thumb = list(thumb_im.get_flattened_data() if hasattr(thumb_im, "get_flattened_data") else thumb_im.getdata())
                    bits = sum(int(thumb[y*9+x]>thumb[y*9+x+1]) << (y*8+x) for y in range(8) for x in range(8))
                    if max(thumb)-min(thumb)>=16:
                        perceptual.append((name,bits,im.width/im.height,pixel))
        except (OSError,ValueError,ElementTree.ParseError,Image.DecompressionBombError):
            row["issues"].append("decode_failed")
        rows.append(row)
    names = {r["path"] for r in rows}
    prefix = "assets/card-components/Icons/"
    keywords = sorted({k for c in cards for k in c.get("keywords",{})})
    types = sorted({k for c in cards for k in c.get("types",[])})
    snake = lambda k: re.sub(r"(?<!^)(?=[A-Z])","_",k).lower()
    near = []
    for i,(a,x,ratio,digest) in enumerate(perceptual):
        for b,y,other,other_digest in perceptual[i+1:]:
            if digest!=other_digest and abs(ratio/other-1)<=.05 and (x^y).bit_count()<=4:
                near.append([a,b])
    return {"total":len(rows),"bytes":sum(r["bytes"] for r in rows),"images":rows,
            "exact_file_duplicates":[v for v in hashes.values() if len(v)>1],
            "exact_pixel_duplicates":[v for v in pixels.values() if len(v)>1],
            "near_duplicate_candidates":near,
            "missing_keyword_icons":[k for k in keywords if prefix+"Keywords/"+snake(k)+".png" not in names],
            "missing_type_icons":[k for k in types if prefix+"Types/"+k+".png" not in names],
            "missing_nameplate_types":[k for k in types if not any(n.startswith("assets/card-components/Nameplates/"+k+"/") for n in names)],
            "missing_combat_text_icons":[k for k in ("Attack","Health","Shield","Use") if prefix+"Text/Combat/"+k+".png" not in names],
            "no_literal_reference_count":sum(not r["literal_reference"] for r in rows)}

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root",type=Path,default=Path(__file__).resolve().parents[1])
    print(json.dumps(audit_client(parser.parse_args().root),indent=2))
