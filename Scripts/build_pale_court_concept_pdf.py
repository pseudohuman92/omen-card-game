#!/usr/bin/env python3
"""Reproducible 150-DPI Dark Low Fantasy Concept PDF builder for OMEN-FACTION-006.

Generates `Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf` from the 8 standardized
PNG concept artworks under `Card Art/concepts/pale_court_shift/` covering:
  - Sunset-Gold Palette & Visual Identity ({Y} The Pale Court)
  - 5 Pale Court Supernatural Lineage Spreads
  - Hollow Covenant ({P}) Angelic / Infernal / Old-God Patron Re-Anchor
  - 100% Preserved Yellow Mechanics & Thematic Rewording Options
  - Complete 65-Card 1:1 Rename Matrix (34 Mono-Y, 20 Hybrids, 11 Tomes)
  - PALE-COURT-PDF-GATE Explicit User Sign-Off Checklist

Usage:
    python3 Scripts/build_pale_court_concept_pdf.py
    python3 Scripts/build_pale_court_concept_pdf.py --preview-dir /tmp/pale_court_preview
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable

from PIL import Image, ImageDraw, ImageFont

REPO_ROOT = Path(__file__).resolve().parents[1]
ART_DIR = REPO_ROOT / "Card Art/concepts/pale_court_shift"
OUT_PDF = REPO_ROOT / "Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf"

# US Letter Landscape @ 150 DPI
PAGE_W = 1650
PAGE_H = 1275
DPI = 150.0

# Sunset-Gold & Warm Obsidian Palette
BG_DARK = (20, 17, 15)         # Warm Obsidian substrate
BG_PANEL = (30, 26, 23)        # Elevated dark stone panel
BG_CODE = (24, 20, 18)         # Deep obsidian box
BG_ROW_ALT = (36, 31, 27)      # Alternating table row
GOLD = (232, 166, 56)          # #E8A638 Sunset Gold
AMBER = (194, 125, 36)         # #C27D24 Burnished Amber
OCHRE = (122, 78, 29)          # #7A4E1D Twilight Ochre
TEXT_MAIN = (236, 229, 216)    # Ivory Mist text
TEXT_MUTED = (182, 171, 156)   # Weathered stone muted text
DIVIDER = (76, 62, 46)         # Aged brass hairline
PILL_BG = (46, 36, 26)         # Warm amber pill fill
VIOLET = (164, 118, 236)       # Covenant amethyst accent
VIOLET_DIM = (98, 68, 148)

FONT_SERIF_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf"
FONT_SERIF_REG = "/usr/share/fonts/truetype/liberation/LiberationSerif-Regular.ttf"
FONT_SERIF_ITAL = "/usr/share/fonts/truetype/liberation/LiberationSerif-Italic.ttf"
FONT_SANS_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
FONT_SANS_REG = "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
FONT_MONO_REG = "/usr/share/fonts/truetype/liberation/LiberationMono-Regular.ttf"


@dataclass(frozen=True)
class LineageSpread:
    index: str
    title: str
    subtitle: str
    filename: str
    showcase_card: str
    mechanics_line: str
    lore_summary: str
    visual_direction: str
    mapped_cards: str


LINEAGES: tuple[LineageSpread, ...] = (
    LineageSpread(
        "01",
        "TWILIGHT FAE",
        "The Briar Conclave  ·  Antlered Jurists of the Flooded Fen",
        "pale_court_gold_fae_warden.png",
        "Caelen, Birch-Weir Archon  (was: Aegis Commander  |  base.AegisCommander)",
        "{5} {Y}{Y}{Y}  |  3{A}/5{H}/2{S}  |  Command 2: Others +1/+1  |  Transform -> Caelen, Sovereign of Dusk (4/6/3{S})",
        "Gaunt, long-lived antlered jurists who keep the ancient Oathstones marking the boundary between living roads and flooded birch-fens. Their calcified antlers resonate with golden Dusk Wards, yet cold forged iron weakens them and broken oaths physically fracture their crown.",
        "Golden-hour fen mist, wet limestone monoliths, tarnished brass ward-lanterns, branching stag antlers, and weathered dark wool cloaks under low amber cloudlight.",
        "Briar-Stag Warden (Guardian Drone) · Dusk-Lantern Ward (Protective Field) · Retreat to the Mist (Forced Withdrawal) · Oathstone Seal (Containment Lockdown) · Eclipse Canopy (Shield Dome) · Hall of the Briar Conclave",
    ),
    LineageSpread(
        "02",
        "DUSK-VAMPIRES",
        "The Eclipse Vigil  ·  Vampires Now Belong 100% Exclusively to {Y}",
        "pale_court_gold_vampire_knight.png",
        "Vespera, Eclipse Warden  (was: Aegis Marshal  |  base.AegisMarshal)",
        "{2} {Y}  |  3{A}/4{H}/2{S}  |  Reach, Retaliate (Mobilize 2)  |  Allied blockers gain 1{S} until end of turn",
        "Ancient monastic hemophagic knights who rejected urban debt-commerce to swear vigil over ruined gothic sanctuaries and cliff-crypts. Disciplined, armored, and ascetically bound to eclipse rites, they command the Spire-Kin gargoyles and hold the parapet against intrusion.",
        "Rain-slicked gothic cathedral parapets beneath a burning sunset solar eclipse, engraved gilded dark plate, tattered dried-oxblood mantles, and rune-etched longswords.",
        "Belfry Vigilant (Security Officer) · Vespera, Eclipse Warden (Aegis Marshal) · Sovereign of the Old Blood (Directorate Apex Rig) · Shattered Ward (Barrier Discharge) · Judgement of the Eclipse (Orbital Strike) · Oath-Bound Martyr ({P}{Y})",
    ),
    LineageSpread(
        "03",
        "STONE GARGOYLES",
        "The Spire-Kin  ·  Dormant Limestone Titans Awakened at Dusk",
        "pale_court_gold_gargoyle_colossus.png",
        "Awakened Spire Colossus  (was: Mobile Bulwark  |  base.MobileBulwark)",
        "{5} {Y}{Y}{Y}  |  2{A}/6{H}/6{S}  |  Defender, Reach  |  {1},{Use}: Ally +3{S}  |  {2},{Use}: Suppress enemy unit",
        "Colossal carved limestone and slate sentinels anchored to crumbling abbey belfries and cliff-crypts. By day they sit motionless as weathered masonry; when an Oathstone perimeter is breached or twilight wards ignite, molten sunset-gold veins crack open across their stone hides.",
        "Monumental gothic belfry silhouettes, fractured weathered limestone, molten amber-gold ward veins glowing inside stone fissures, circling ravens, and sweeping sunset skies.",
        "Oathstone Gargoyle (Sentry) · Slumbering Belfry Colossus (Mobile Fortress) · Awakened Spire Colossus (Mobile Bulwark) · Belfry Rookery (Dropship) · Edict of Stone (Exclusion Order) · Moss-Grown Gargoyle ({G}{Y})",
    ),
    LineageSpread(
        "04",
        "LYCAN PACK-STALKERS",
        "The Unchained Packs  ·  Scarred Moorland Boundary Wardens",
        "pale_court_gold_lycan_warden.png",
        "Pack-Caller Lycan  (was: Logistics Coordinator  |  base.LogisticsCoordinator)",
        "{3} {Y}{Y}  |  2{A}/3{H}/1{S}  |  Mobilize, Command 3: Others +0/+1  |  Mobilized allies gain 1{S} EOT",
        "Hereditary shapeshifters haunting windswept megalithic dolmens and dead-wood barrows. Unlike Primordial Strain's surgical mutants, Lycan metamorphosis is an agonizing cyclical rite. Many bear snapped iron shackles and rally swiftly across twilight ridges to reinforce embattled allies.",
        "Windswept moorland dolmens, golden-amber low horizon fog, scarred lupine anatomy in bone-studded rawhide, broken iron manacles, and warm backlit dusk dust.",
        "Pack-Caller Lycan (Logistics Coordinator) · Call of the Pale Horn (Strategic Reinforcements) · Second Dusk (Emergency Resupply) · Garrick, Pack-Lord ({R}{Y} Vanguard Captain) · Chain-Breaker Raider ({R}{Y}) · Briar-Hide Lycan ({G}{Y})",
    ),
    LineageSpread(
        "05",
        "BOG-DRYADS & SPIRIT-WEAVERS",
        "The Standing-Ring Covens  ·  Keepers of the Golden Ward-Loom",
        "pale_court_gold_coven_spirit.png",
        "Standing-Ring Weaver  (was: Shield Technician  |  base.ShieldTechnician)",
        "{3} {Y}{Y}  |  2{A}/3{H}/1{S}  |  ETB: Other ally +1{S}  |  Grant 5{S} -> Transform into Archon of the Loom (3/4/2{S})",
        "Symbiotic partnerships between bark-fleshed Bog-Dryads rooted to ancient peat-marshes and skull-masked Spirit-Weavers tending megalithic trilithon circles. Rather than binding spirits into Covenant ledgers, they weave drifting wisps into protective golden Dusk Wards.",
        "Flooded megalithic stone circles, gnarled bark-and-bone staves, antlered skull masks, luminous golden spirit-threads suspended over dark peat water, and drifting ember-wisps.",
        "Standing-Ring Weaver (Shield Technician) · Archon of the Loom (Barrier Engineer) · Fen-Lantern Wisp (Recon Drone) · Hallow the Threshold (Sanctuary Quarantine) · Thorns of the Boundary (Interdiction) · Gilding of the Court",
    ),
)

MONO_Y_LEFT: tuple[tuple[str, str, str], ...] = (
    ("Sentry", "Oathstone Gargoyle", "{1} {Y} 1/1/1S Cmd2"),
    ("Protective Field", "Dusk-Lantern Ward", "{1} {Y} Fast +1S"),
    ("Barrier Discharge", "Shattered Ward", "{1} {Y} Fast S->Dmg"),
    ("Sanctuary Quarantine", "Hallow the Threshold", "{1} {Y} Fast Purge 3"),
    ("Shield Station [GEN]", "Oathstone Cairn [GEN]", "{1} {Y} Asset +1S"),
    ("Recon Drone", "Fen-Lantern Wisp", "{2} {Y} 2/1/1S Evas"),
    ("Security Officer", "Belfry Vigilant", "{2} {Y} 1/3/1S Retal"),
    ("Aegis Marshal [GEN]", "Vespera, Eclipse Warden", "{2} {Y} 3/4/2S Reach"),
    ("Forced Withdrawal", "Retreat to the Mist", "{2} {Y} Fast Bounce"),
    ("Emergency Resupply", "Second Dusk", "{2} {Y} Fast Mob1"),
    ("Containment Lockdown", "Oathstone Seal", "{2} {Y} Fast Lock 2"),
    ("Citadel Const. Site", "Dormant Standing Ring", "{2} {Y}{Y} Asset Trf"),
    ("The Iron Citadel [GEN]", "The Gilded Sanctuary", "{2} {Y}{Y} Asset Cmd3"),
    ("Exclusion Order", "Edict of Stone", "{2} {Y}{Y}{Y} Supp x2"),
    ("Guardian Drone", "Briar-Stag Warden", "{3} {Y} 2/2/2S Mob"),
    ("Combat Retrofit", "Gilding of the Court", "{3} {Y} Act All +1S"),
    ("Interdiction", "Thorns of the Boundary", "{3} {Y}{Y} Fast Supp"),
)

MONO_Y_RIGHT: tuple[tuple[str, str, str], ...] = (
    ("Shield Dome", "Eclipse Canopy", "{3} {Y}{Y} Fast All+2S"),
    ("Shield Technician", "Standing-Ring Weaver", "{3} {Y}{Y} 2/3/1S Trf"),
    ("Barrier Engineer [GEN]", "Archon of the Loom", "{3} {Y}{Y} 3/4/2S +1S"),
    ("Logistics Coordinator", "Pack-Caller Lycan", "{3} {Y}{Y} 2/3/1S Mob"),
    ("Defense Network", "Lantern-Line Watch", "{3} {Y}{Y} Asset Mob1"),
    ("Barrier Recycling Sys.", "Shattered-Ward Crucible", "{3} {Y}{Y} Asset +{1}"),
    ("Dropship", "Belfry Rookery", "{4} {Y} 2/4/2S Evas"),
    ("Strategic Reinforce.", "Call of the Pale Horn", "{4} {Y}{Y} Mob2 Tutor"),
    ("Combat Intel. Center", "Hall of Briar Conclave", "{4} {Y}{Y}{Y} Draw"),
    ("Directorate HQ", "Seat of the Pale Court", "{4} {Y}{Y}{Y} Cmd2/4/6"),
    ("Mobile Fortress", "Slumbering Colossus", "{5} {Y}{Y}{Y} 0/5/5S"),
    ("Mobile Bulwark [GEN]", "Awakened Spire Colossus", "{5} {Y}{Y}{Y} 2/6/6S"),
    ("Orbital Strike", "Judgement of Eclipse", "{5} {Y}{Y}{Y} Wipe"),
    ("Aegis Commander", "Caelen, Birch-Weir Arch.", "{5} {Y}{Y}{Y} 3/5/2S"),
    ("Aegis Sector Dir. [GEN]", "Caelen, Sovereign Dusk", "{5} {Y}{Y}{Y} 4/6/3S"),
    ("Total Containment Mand.", "The Eternal Eclipse", "{5} {Y}{Y}{Y} Alt-Win"),
    ("Directorate Apex Rig", "Sovereign of Old Blood", "{6} {Y}x4 5/5/4S Tr"),
)

HYBRIDS_LIST: tuple[tuple[str, str, str, str], ...] = (
    ("{B}{Y}", "Shield Systems Analyst", "Ley-Ward Cartographer", "1/3/1S ETB +{B}"),
    ("{B}{Y}", "Defensive Calculation", "Harmonic Ward-Weave", "Fast +2S Draw"),
    ("{B}{Y}", "Predictive Shielding", "Oathstone Astrolabe", "Knowl -> +1S"),
    ("{B}{Y}", "Contingency Matrix", "Stasis of the Weir", "Fcast2 Suppress"),
    ("{B}{Y}", "Containment Telem. Grid", "Meridian Ward-Array", "Fcast -> +2S"),
    ("{G}{Y}", "Living Rampart", "Moss-Grown Gargoyle", "1/3/1S Heal 1"),
    ("{G}{Y}", "Armored Survivor", "Briar-Hide Lycan", "2/3/1S +1/+1"),
    ("{G}{Y}", "Adaptive Bulwark", "Heartwood Oathstone", "Start +1S/Heal"),
    ("{G}{Y}", "Reinforced Tissue", "Bark-and-Ward Graft", "Fast +2S +1/+1"),
    ("{G}{Y}", "Reactive Bioarmor", "Living Limestone Shell", "Survive -> +0/+1"),
    ("{P}{Y}", "Fallen Guardian", "Oath-Bound Martyr", "2/2/1S Die:+2S"),
    ("{P}{Y}", "Funeral Sentinel", "Crypt-Gate Seraph", "2/2/1S Recur 1"),
    ("{P}{Y}", "Memorial Ward", "Chantry of Sunset Ash", "Die -> Heal 1"),
    ("{P}{Y}", "Final Tribute", "Sacrament of the Dusk", "Sac -> 2x +2S"),
    ("{P}{Y}", "Reliquary of the Fallen", "Ossuary of the Eclipse", "Die -> +2S +1H"),
    ("{R}{Y}", "Shielded Skirmisher", "Chain-Breaker Raider", "2/2/1S Blitz"),
    ("{R}{Y}", "Covering Fire", "Dusk-Torch Volley", "Fast 2Dmg +1S"),
    ("{R}{Y}", "Vanguard Captain", "Garrick, Pack-Lord", "3/3 Atk +1/+0"),
    ("{R}{Y}", "Coordinated Barrage", "Twilight Reckoning", "Fast Dmg +1S"),
    ("{R}{Y}", "Forward Command", "Hunting-Camp Beacon", "Atk -> +2S"),
)

TOMES_LIST: tuple[tuple[str, str, str], ...] = (
    ("Doctrine of Order", "Chronicle of the Pale Court", "Gain {Y}{Y}"),
    ("Civil Defense Protocol", "Rites of the Oathstone", "Gain {Y} + Cairn"),
    ("Protective Engineering", "Codex of the Standing Ring", "Gain {Y} + Weaver"),
    ("Systems Engineering", "Ley-Line Cartography", "Gain {B}{Y}"),
    ("Biological Engineering", "Fen-Root Symbiosis", "Gain {G}{Y}"),
    ("Eternal Law", "Concordat of Dusk", "Gain {P}{Y}"),
    ("Just War", "Oath of the Hunt", "Gain {R}{Y}"),
    ("Predictive Defense", "Harmonic Augury", "{B}/{Y} + Ward-Weave"),
    ("Biological Fortification", "Living Sanctuary", "{G}/{Y} + Graft"),
    ("Funeral Rites", "Vigil of the Fallen", "{P}/{Y} + Martyr"),
    ("Combined Arms", "Pact of Torch and Fang", "{R}/{Y} + Volley"),
)


def load_font(path: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(path, size)


def wrap_text(draw: ImageDraw.ImageDraw, text: str, font: ImageFont.FreeTypeFont, max_width: int) -> list[str]:
    words = text.split()
    lines: list[str] = []
    current = ""
    for word in words:
        candidate = f"{current} {word}".strip()
        if draw.textlength(candidate, font=font) <= max_width:
            current = candidate
        else:
            if current:
                lines.append(current)
            current = word
    if current:
        lines.append(current)
    return lines


def draw_wrapped(
    draw: ImageDraw.ImageDraw,
    text: str,
    xy: tuple[int, int],
    font: ImageFont.FreeTypeFont,
    fill: tuple[int, int, int],
    max_width: int,
    line_spacing: int = 6,
) -> int:
    x, y = xy
    lines = wrap_text(draw, text, font, max_width)
    ascent, descent = font.getmetrics()
    line_h = ascent + descent + line_spacing
    for line in lines:
        draw.text((x, y), line, font=font, fill=fill)
        y += line_h
    return y


def extract_palette(img: Image.Image, n_colors: int = 5) -> list[tuple[int, int, int]]:
    small = img.convert("RGB").resize((120, 168), Image.Resampling.BILINEAR)
    quant = small.quantize(colors=n_colors, method=Image.Quantize.MEDIANCUT)
    raw = quant.getpalette() or []
    counts = sorted(quant.getcolors() or [], reverse=True)
    colors: list[tuple[int, int, int]] = []
    for _, idx in counts[:n_colors]:
        r, g, b = raw[idx * 3 : idx * 3 + 3]
        colors.append((r, g, b))
    return colors


def new_page(accent: tuple[int, int, int] = AMBER) -> tuple[Image.Image, ImageDraw.ImageDraw]:
    page = Image.new("RGB", (PAGE_W, PAGE_H), BG_DARK)
    draw = ImageDraw.Draw(page)
    draw.rectangle((30, 30, PAGE_W - 31, PAGE_H - 31), outline=accent, width=2)
    draw.rectangle((40, 40, PAGE_W - 41, PAGE_H - 41), outline=(58, 46, 36), width=1)
    return page, draw


def draw_footer(draw: ImageDraw.ImageDraw, page_num: int, total_pages: int, accent: tuple[int, int, int] = GOLD) -> None:
    f_foot = load_font(FONT_SANS_REG, 17)
    draw.line((68, PAGE_H - 78, PAGE_W - 68, PAGE_H - 78), fill=DIVIDER, width=1)
    draw.text(
        (68, PAGE_H - 63),
        "OMEN  |  The Pale Court {Y} Sunset-Gold Shift & Covenant {P} Patron Re-Anchor  |  PALE-COURT-PDF-GATE Concept Pack",
        font=f_foot,
        fill=TEXT_MUTED,
    )
    right_txt = f"Page {page_num} / {total_pages}"
    rw = draw.textlength(right_txt, font=f_foot)
    draw.text((PAGE_W - 68 - rw, PAGE_H - 63), right_txt, font=f_foot, fill=accent)


def draw_header(draw: ImageDraw.ImageDraw, kicker: str, title: str, subtitle: str, accent: tuple[int, int, int] = GOLD) -> int:
    f_k = load_font(FONT_SANS_BOLD, 17)
    f_t = load_font(FONT_SERIF_BOLD, 40)
    f_s = load_font(FONT_SANS_REG, 19)
    draw.text((68, 56), kicker, font=f_k, fill=accent)
    draw.text((68, 80), title, font=f_t, fill=TEXT_MAIN)
    draw.text((68, 128), subtitle, font=f_s, fill=TEXT_MUTED)
    draw.line((68, 160, PAGE_W - 68, 160), fill=DIVIDER, width=2)
    return 178


def build_cover(total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_kicker = load_font(FONT_SANS_BOLD, 20)
    f_title = load_font(FONT_SERIF_BOLD, 70)
    f_sub = load_font(FONT_SERIF_ITAL, 28)
    f_meta = load_font(FONT_SANS_REG, 20)

    # Top centered crest medallion
    crest_sz = 190
    cx = (PAGE_W - crest_sz) // 2
    cy = 62
    with Image.open(ART_DIR / "pale_court_gold_crest.png") as im:
        crest = im.convert("RGBA").resize((crest_sz, crest_sz), Image.Resampling.LANCZOS)
        page.paste(crest, (cx, cy), crest)

    kicker = "OMEN  ·  FACTION SHIFT CONCEPT LOOKBOOK  ·  PALE-COURT-PDF-GATE"
    kw = draw.textlength(kicker, font=f_kicker)
    draw.text(((PAGE_W - kw) / 2, 264), kicker, font=f_kicker, fill=GOLD)

    title = "THE PALE COURT SHIFT"
    tw = draw.textlength(title, font=f_title)
    draw.text(((PAGE_W - tw) / 2, 296), title, font=f_title, fill=TEXT_MAIN)

    sub = "Turning Aegis {Y} into Sunset-Gold The Pale Court  &  Re-Anchoring Covenant {P} to Angelic, Infernal & Old Gods"
    sw = draw.textlength(sub, font=f_sub)
    draw.text(((PAGE_W - sw) / 2, 382), sub, font=f_sub, fill=TEXT_MUTED)

    draw.line((260, 428, PAGE_W - 260, 428), fill=GOLD, width=2)

    # 5 Sunset-Gold Pale Court artworks strip
    featured = [
        ("Twilight Fae", "pale_court_gold_fae_warden.png"),
        ("Dusk-Vampires", "pale_court_gold_vampire_knight.png"),
        ("Stone Gargoyles", "pale_court_gold_gargoyle_colossus.png"),
        ("Lycan Stalkers", "pale_court_gold_lycan_warden.png"),
        ("Dryad & Coven", "pale_court_gold_coven_spirit.png"),
    ]
    card_w, card_h = 250, 350
    gap = 34
    total_w = len(featured) * card_w + (len(featured) - 1) * gap
    start_x = (PAGE_W - total_w) // 2
    y_cards = 456
    f_lbl = load_font(FONT_SANS_BOLD, 17)

    for idx, (label, fname) in enumerate(featured):
        x = start_x + idx * (card_w + gap)
        draw.rectangle((x + 8, y_cards + 10, x + card_w + 8, y_cards + card_h + 10), fill=(8, 7, 6))
        with Image.open(ART_DIR / fname) as im:
            thumb = im.convert("RGB").resize((card_w, card_h), Image.Resampling.LANCZOS)
            page.paste(thumb, (x, y_cards))
        draw.rectangle((x - 2, y_cards - 2, x + card_w + 2, y_cards + card_h + 2), outline=GOLD, width=2)
        lw = draw.textlength(label, font=f_lbl)
        draw.text((x + (card_w - lw) / 2, y_cards + card_h + 10), label, font=f_lbl, fill=GOLD)

    # Bottom Executive Summary Panel
    panel = (120, 862, PAGE_W - 120, 1166)
    draw.rounded_rectangle(panel, radius=12, fill=BG_PANEL, outline=AMBER, width=2)
    bullets = [
        "100% Same Yellow Mechanics: Zero changes to stats, Essence costs, Knowledge requirements, Shield {S}, turn-start Transform, Mobilize, Command, Suppress, Lockdown, Retaliate, or zero-Vigilance/zero-Cancel pie boundaries.",
        "Complete 65-Card 1:1 Rename Matrix: Every mono-Yellow card (34), Yellow hybrid (20), and Yellow Tome (11) preserves its stable base.*/set2.* ID while shifting from corporate containment hardware to grounded Dark Low Fantasy lineages.",
        "Vampires Move 100% to {Y} The Pale Court: Hollow Covenant {P} re-anchors cleanly to Blindfolded Fallen Seraphs, Infernal Debt-Brokers, and Abyssal Old Gods—eliminating overlap and sharpening all 5 factions.",
        "Pre-Implementation Gate: Zero canonical files mutated until explicit user sign-off on GATE-1 through GATE-6 (Page 12).",
    ]
    by = 886
    for b in bullets:
        draw.ellipse((152, by + 8, 163, by + 19), fill=GOLD)
        by = draw_wrapped(draw, b, (180, by), f_meta, TEXT_MAIN, PAGE_W - 340, line_spacing=5) + 12

    draw_footer(draw, 1, total_pages)
    return page


def build_palette_and_cohesion(total_pages: int) -> Image.Image:
    page, draw = new_page()
    y = draw_header(
        draw,
        "SECTION 01  ·  VISUAL IDENTITY & FIVE-FACTION SEPARATION",
        "SUNSET-GOLD PALETTE, CREST & 5-FACTION COHESION",
        "Shifting {Y} from brutalist corporate amber to sunset-eclipsed gothic sanctuaries without breaking UI clarity or colorblind contrast.",
    )

    # Top row: Left = Crest Card, Right = 5 Official Swatches
    crest_box = (68, y, 428, y + 360)
    draw.rounded_rectangle(crest_box, radius=10, fill=BG_PANEL, outline=AMBER, width=2)
    with Image.open(ART_DIR / "pale_court_gold_crest.png") as im:
        cr = im.convert("RGBA").resize((250, 250), Image.Resampling.LANCZOS)
        page.paste(cr, (123, y + 18), cr)
    f_sub = load_font(FONT_SANS_BOLD, 17)
    f_cap = load_font(FONT_SANS_REG, 15)
    draw.text((92, y + 278), "PALE COURT CREST ({Y})", font=f_sub, fill=GOLD)
    draw_wrapped(
        draw,
        "Crescent moon, branching stag antlers & faceted sunset-amber stone.",
        (92, y + 302),
        f_cap,
        TEXT_MUTED,
        312,
        line_spacing=4,
    )

    # Right: Official Swatches panel
    sw_panel = (456, y, PAGE_W - 68, y + 360)
    draw.rounded_rectangle(sw_panel, radius=10, fill=BG_PANEL, outline=DIVIDER, width=2)
    draw.text((482, y + 18), "OFFICIAL SUNSET-GOLD PALETTE SWATCHES", font=f_sub, fill=GOLD)

    swatches = [
        ("Sunset Gold", "#E8A638", (232, 166, 56), "Primary glow, eclipse corona, {Y} Knowledge pip, Dusk Ward runes."),
        ("Burnished Amber", "#C27D24", (194, 125, 36), "Gilded brass frame trim, lantern light, tarnished plate highlights."),
        ("Twilight Ochre", "#7A4E1D", (122, 78, 29), "Dusk storm clouds, weathered bronze, carved limestone midtones."),
        ("Warm Obsidian", "#181412", (24, 20, 18), "Gothic shadow depth, eclipsed sun disc, dark card-frame substrate."),
        ("Ivory Mist", "#E5DCCB", (229, 220, 203), "Limestone highlights, bone charms, fen mist, crisp UI typography."),
    ]
    f_sw_name = load_font(FONT_SANS_BOLD, 18)
    f_hex = load_font(FONT_MONO_REG, 16)
    f_desc = load_font(FONT_SANS_REG, 16)
    sy = y + 54
    for name, hx, rgb, desc in swatches:
        draw.rounded_rectangle((482, sy, 566, sy + 46), radius=6, fill=rgb, outline=GOLD if name == "Warm Obsidian" else DIVIDER, width=1)
        draw.text((584, sy + 2), name, font=f_sw_name, fill=TEXT_MAIN)
        draw.text((760, sy + 4), hx, font=f_hex, fill=GOLD)
        draw.text((584, sy + 25), desc, font=f_desc, fill=TEXT_MUTED)
        sy += 58

    # Bottom: 5-Faction Visual Separation Matrix
    ty = y + 388
    draw.text((68, ty), "FIVE-FACTION VISUAL SEPARATION MATRIX (ZERO PALETTE COLLISIONS)", font=f_sub, fill=GOLD)
    ty += 30

    headers = ["Faction & Pip", "Palette & Lighting", "Visual Archetype", "Signature Silhouettes", "Core Verb"]
    col_x = [68, 298, 678, 1020, 1418]
    col_w = [220, 370, 332, 388, 164]
    f_th = load_font(FONT_SANS_BOLD, 17)
    f_td = load_font(FONT_SANS_REG, 16)
    f_tdb = load_font(FONT_SANS_BOLD, 16)

    draw.rectangle((68, ty, PAGE_W - 68, ty + 38), fill=PILL_BG, outline=AMBER, width=1)
    for hx_pos, htxt in zip(col_x, headers):
        draw.text((hx_pos + 10, ty + 10), htxt, font=f_th, fill=GOLD)
    ty += 38

    rows = [
        ("{B} Parallax", "6500K Clinical Cyan (#38BDF8) & glass labs", "Arcane-Clinical Telemetry", "Lenses, oscilloscopes, cables", "Observes", (56, 189, 248)),
        ("{G} Strain", "4800K Humid Moss (#6B8E23) & wet rust", "Overgrown Chimeric Flesh", "Stitched chitin, vines, cysts", "Adapts", (126, 178, 66)),
        ("{P} Covenant", "2200K Candlelight & Amethyst (#8B5CF6)", "Fallen Seraphs, Demons & Old Gods", "Blindfolded halos, chains, eyes", "Bargains", VIOLET),
        ("{R} Ash Front", "Soot Charcoal & Crimson Fire (#E04832)", "Kinetic Street Insurgency", "Welded iron, flares, diagonals", "Destroys", (232, 92, 70)),
        ("{Y} Pale Court", "Sunset Gold (#E8A638) & Warm Obsidian", "Eclipsed Gothic Sanctuaries", "Antlers, spires, stone wings", "Wards", GOLD),
    ]
    row_h = 84
    for idx, (fac, pal, arch, sil, verb, pip_col) in enumerate(rows):
        bg = (42, 34, 24) if idx == 4 else (BG_PANEL if idx % 2 == 0 else BG_ROW_ALT)
        outline = GOLD if idx == 4 else DIVIDER
        draw.rectangle((68, ty, PAGE_W - 68, ty + row_h), fill=bg, outline=outline, width=2 if idx == 4 else 1)
        draw.ellipse((col_x[0] + 12, ty + 32, col_x[0] + 28, ty + 48), fill=pip_col)
        draw.text((col_x[0] + 38, ty + 30), fac, font=f_tdb, fill=GOLD if idx == 4 else TEXT_MAIN)
        draw_wrapped(draw, pal, (col_x[1] + 10, ty + 18), f_td, TEXT_MAIN, col_w[1] - 20, line_spacing=4)
        draw_wrapped(draw, arch, (col_x[2] + 10, ty + 18), f_td, TEXT_MAIN, col_w[2] - 20, line_spacing=4)
        draw_wrapped(draw, sil, (col_x[3] + 10, ty + 18), f_td, TEXT_MAIN, col_w[3] - 20, line_spacing=4)
        draw.text((col_x[4] + 12, ty + 30), verb, font=f_tdb, fill=pip_col)
        ty += row_h

    draw_footer(draw, 2, total_pages)
    return page


def build_lineage_page(spec: LineageSpread, page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_badge = load_font(FONT_SANS_BOLD, 19)
    f_title = load_font(FONT_SERIF_BOLD, 44)
    f_sub = load_font(FONT_SERIF_ITAL, 23)
    f_sec = load_font(FONT_SANS_BOLD, 17)
    f_body = load_font(FONT_SANS_REG, 20)
    f_card = load_font(FONT_SANS_BOLD, 19)
    f_mono = load_font(FONT_MONO_REG, 16)

    # Left: 5:7 artwork showcase
    art_x, art_y = 76, 86
    art_w, art_h = 640, 896
    draw.rectangle((art_x + 12, art_y + 12, art_x + art_w + 12, art_y + art_h + 12), fill=(8, 7, 6))
    with Image.open(ART_DIR / spec.filename) as im:
        rgb = im.convert("RGB")
        palette = extract_palette(rgb, 5)
        page.paste(rgb.resize((art_w, art_h), Image.Resampling.LANCZOS), (art_x, art_y))
    draw.rectangle((art_x - 3, art_y - 3, art_x + art_w + 3, art_y + art_h + 3), outline=GOLD, width=3)

    draw.text((art_x, art_y + art_h + 16), f"Card Art/concepts/pale_court_shift/{spec.filename}  |  750x1050 RGB", font=f_mono, fill=TEXT_MUTED)

    # Extracted palette bar beneath caption
    sw_w, sw_h, sw_gap = 116, 36, 15
    py = art_y + art_h + 44
    for i, col in enumerate(palette):
        sx = art_x + i * (sw_w + sw_gap)
        draw.rounded_rectangle((sx, py, sx + sw_w, py + sw_h), radius=5, fill=col, outline=AMBER, width=1)
        hx = f"#{col[0]:02X}{col[1]:02X}{col[2]:02X}"
        hw = draw.textlength(hx, font=f_mono)
        draw.text((sx + (sw_w - hw) / 2, py + sw_h + 6), hx, font=f_mono, fill=TEXT_MUTED)

    # Right column
    rx = 768
    rw = PAGE_W - rx - 76
    y = 86

    badge = f"PALE COURT LINEAGE {spec.index} OF 05  ·  {{Y}} SUNSET GOLD"
    bw = int(draw.textlength(badge, font=f_badge)) + 26
    draw.rounded_rectangle((rx, y, rx + bw, y + 36), radius=6, fill=PILL_BG, outline=GOLD, width=2)
    draw.text((rx + 13, y + 7), badge, font=f_badge, fill=GOLD)
    y += 50

    y = draw_wrapped(draw, spec.title, (rx, y), f_title, TEXT_MAIN, rw, line_spacing=4) + 4
    y = draw_wrapped(draw, spec.subtitle, (rx, y), f_sub, GOLD, rw, line_spacing=4) + 16
    draw.line((rx, y, rx + rw, y), fill=AMBER, width=2)
    y += 20

    # Showcase card box
    draw.rounded_rectangle((rx, y, rx + rw, y + 114), radius=8, fill=BG_PANEL, outline=AMBER, width=2)
    draw.text((rx + 16, y + 12), "REPRESENTATIVE 1:1 CARD RENAME (100% SAME MECHANICS)", font=f_sec, fill=GOLD)
    draw.text((rx + 16, y + 38), spec.showcase_card, font=f_card, fill=TEXT_MAIN)
    draw_wrapped(draw, spec.mechanics_line, (rx + 16, y + 66), f_mono, TEXT_MUTED, rw - 32, line_spacing=4)
    y += 136

    draw.text((rx, y), "LINEAGE LORE & PHYSICAL BURDEN", font=f_sec, fill=GOLD)
    y += 26
    y = draw_wrapped(draw, spec.lore_summary, (rx, y), f_body, TEXT_MAIN, rw, line_spacing=6) + 22

    draw.text((rx, y), "SUNSET-GOLD ART DIRECTION", font=f_sec, fill=GOLD)
    y += 26
    y = draw_wrapped(draw, spec.visual_direction, (rx, y), f_body, TEXT_MAIN, rw, line_spacing=6) + 22

    # Mapped cards callout
    mc_lines = wrap_text(draw, spec.mapped_cards, f_body, rw - 36)
    box_h = max(120, 48 + len(mc_lines) * 28 + 16)
    box_y = min(y, PAGE_H - 104 - box_h)
    draw.rounded_rectangle((rx, box_y, rx + rw, box_y + box_h), radius=8, fill=BG_CODE, outline=DIVIDER, width=1)
    draw.rectangle((rx, box_y, rx + 6, box_y + box_h), fill=GOLD)
    draw.text((rx + 20, box_y + 12), "KEY RE-THEMED {Y} CARDS IN THIS LINEAGE", font=f_sec, fill=GOLD)
    draw_wrapped(draw, spec.mapped_cards, (rx + 20, box_y + 38), f_body, TEXT_MAIN, rw - 36, line_spacing=5)

    draw_footer(draw, page_num, total_pages)
    return page


def build_covenant_spread(page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page(accent=VIOLET_DIM)
    y = draw_header(
        draw,
        "SECTION 02  ·  HOLLOW COVENANT {P} PATRON RE-ANCHOR",
        "COVENANT {P}: ANGELIC, INFERNAL & OLD-GOD PATRONS",
        "With Vampires moving 100% exclusively to {Y} The Pale Court, Covenant deepens around Fallen Seraphs, Infernal Debt-Brokers & Abyssal Old Gods.",
        accent=VIOLET,
    )

    # Left: Both Covenant artworks side-by-side
    aw, ah = 350, 490
    ax1, ay = 68, y + 6
    ax2 = ax1 + aw + 26
    for ax, fname, cap in [
        (ax1, "covenant_seraph_inquisitor.png", "Seraph of the Hollow Tithe (was: Ravenous Vampire)"),
        (ax2, "covenant_old_god_pact.png", "Abyssal Old-God Patron Contract (Debt / Void Flavor)"),
    ]:
        draw.rectangle((ax + 8, ay + 8, ax + aw + 8, ay + ah + 8), fill=(8, 7, 10))
        with Image.open(ART_DIR / fname) as im:
            page.paste(im.convert("RGB").resize((aw, ah), Image.Resampling.LANCZOS), (ax, ay))
        draw.rectangle((ax - 2, ay - 2, ax + aw + 2, ay + ah + 2), outline=VIOLET, width=2)
        f_cap = load_font(FONT_SANS_BOLD, 14)
        draw.text((ax, ay + ah + 10), cap, font=f_cap, fill=TEXT_MUTED)

    # Right column: Triumvirate Lore Pillars
    rx = ax2 + aw + 40
    rw = PAGE_W - rx - 68
    f_sec = load_font(FONT_SANS_BOLD, 17)
    f_body = load_font(FONT_SANS_REG, 18)
    ry = ay

    pillars = [
        (
            "1. BLINDFOLDED FALLEN SERAPHS (Penitential Choir)",
            "Cast-out four-winged celestial auditors clad in chained iron plate and spiked halos. Blindfolded to enforce cold ledger parity, they swing amethyst-incense censers and collect soul-for-soul restitution.",
        ),
        (
            "2. INFERNAL DEBT-BROKERS (Ledger-Demons)",
            "Tarnished-brass demonic collectors (Infernal Accountant, Soul Broker) who underwrite mortal desperation at predatory Essence interest (Debt N) and foreclose with crimson sealing wax.",
        ),
        (
            "3. ABYSSAL OLD GODS (The Unwritten Patrons)",
            "Colossal, silent, multi-eyed eldritch patrons looming behind candlelit parchment pacts. Debtors sign clauses they cannot read to borrow forbidden foresight, Sacrifice payoffs, and void recursion.",
        ),
    ]
    for title, body in pillars:
        draw.rounded_rectangle((rx, ry, rx + rw, ry + 154), radius=8, fill=BG_PANEL, outline=VIOLET_DIM, width=1)
        draw.rectangle((rx, ry, rx + 5, ry + 154), fill=VIOLET)
        draw.text((rx + 18, ry + 12), title, font=f_sec, fill=VIOLET)
        draw_wrapped(draw, body, (rx + 18, ry + 38), f_body, TEXT_MAIN, rw - 32, line_spacing=5)
        ry += 168

    # Bottom: Complete Covenant Vampire & Bat Migration Table
    ty = ay + ah + 48
    draw.text((68, ty), "COMPLETE COVENANT {P} VAMPIRE & BAT MIGRATION AUDIT (ZERO STATS OR MECHANICS CHANGED)", font=f_sec, fill=VIOLET)
    ty += 28

    col_x = [68, 300, 560, 880, 1080]
    headers = ["Card ID", "Current Name (Retired)", "Proposed {P} Patron Name", "New Subtypes", "Preserved Mechanics (100% Same)"]
    f_th = load_font(FONT_SANS_BOLD, 16)
    f_td = load_font(FONT_SANS_REG, 15)
    f_mono = load_font(FONT_MONO_REG, 14)

    draw.rectangle((68, ty, PAGE_W - 68, ty + 32), fill=(36, 26, 48), outline=VIOLET, width=1)
    for cx, h in zip(col_x, headers):
        draw.text((cx + 8, ty + 7), h, font=f_th, fill=VIOLET)
    ty += 32

    mig_rows = [
        ("base.Bat [GEN]", "Bat (Beast, Bat)", "Censer Wisp (or Abyssal Cherub)", "Spirit / Demon", "{1} {P}, 1/1, Evasive [GEN]"),
        ("base.Vampireling", "Vampireling (Vampire, Spawn)", "Penitent Acolyte", "Angel, Spawn", "{2} {P}, 2/2, Drain, Evasive; Die -> 1 Wisp"),
        ("base.RavenousVampire", "Ravenous Vampire (Vampire)", "Seraph of the Hollow Tithe", "Angel, Predator", "{6} {P}{P}{P}, 6/6, Drain, Evasive; Atk -> 2 Wisps"),
        ("base.ReanimationChamber", "Reanimation Chamber", "Censer Ossuary (or keep)", "Asset", "{2} {P}{P}, Non-Wisp ally dies -> Wisp & -1{H}"),
        ("base.InfernalAccountant", "Infernal Accountant", "Infernal Accountant (keep)", "Demon, Collector", "{3} {P}{P}, 2/3, Debt -> Wisp; Repay -> +1/+1"),
        ("set2.GravefrontSummoner", "Gravefront Summoner ({P}{R})", "Gravefront Summoner (keep)", "Human, Occultist", "{2} {P}{P}{R}, 2/2, Blitz ally dies -> Wisp"),
        ("14 Patron/Blood Cards", "Blood Price, Foreclosure, etc.", "Keep names (update flavor)", "Unchanged", "Blood-oaths stay; Patron text -> Seraph/Old God"),
    ]
    rh = 44
    for i, r in enumerate(mig_rows):
        bg = BG_PANEL if i % 2 == 0 else BG_ROW_ALT
        draw.rectangle((68, ty, PAGE_W - 68, ty + rh), fill=bg, outline=DIVIDER, width=1)
        draw.text((col_x[0] + 8, ty + 13), r[0], font=f_mono, fill=VIOLET)
        draw.text((col_x[1] + 8, ty + 13), r[1], font=f_td, fill=TEXT_MUTED)
        draw.text((col_x[2] + 8, ty + 13), r[2], font=f_th, fill=TEXT_MAIN)
        draw.text((col_x[3] + 8, ty + 13), r[3], font=f_td, fill=TEXT_MAIN)
        draw.text((col_x[4] + 8, ty + 13), r[4], font=f_td, fill=TEXT_MUTED)
        ty += rh

    draw_footer(draw, page_num, total_pages, accent=VIOLET)
    return page


def build_mechanics_page(page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    y = draw_header(
        draw,
        "SECTION 03  ·  MECHANICAL PRESERVATION & THEMATIC REWORDING",
        "100% PRESERVED {Y} MECHANICS & KEYWORD NAMING OPTIONS",
        "Zero gameplay rules, turn-start timings, or color-pie boundaries change. Choose Option A (keep rules term) or Option B (Dark Low Fantasy rename).",
    )

    col_x = [68, 300, 680, 1010, 1320]
    col_w = [222, 370, 320, 300, 260]
    headers = ["Yellow Mechanic", "Pale Court Thematic Framing", "Option A: Keep Term", "Option B: Rename", "Recommendation"]
    f_th = load_font(FONT_SANS_BOLD, 17)
    f_td = load_font(FONT_SANS_REG, 16)
    f_tdb = load_font(FONT_SANS_BOLD, 16)

    draw.rectangle((68, y, PAGE_W - 68, y + 38), fill=PILL_BG, outline=AMBER, width=1)
    for cx, h in zip(col_x, headers):
        draw.text((cx + 10, y + 10), h, font=f_th, fill=GOLD)
    y += 38

    rows = [
        ("Shield {S}\n(Refreshes turn start)", "Dusk Wards woven by Fae lanterns, stone runes & Oathstones.", "Keep 'Shield' & {S}; use 'Dusk Ward' in lore/titles.", "Rename display label to 'Ward' (keep {S}).", "Option A (Shield) — zero engine/tutorial churn."),
        ("Turn-Start Transform\n(Asset & Unit)", "Twilight Awakening of dormant stone gargoyles, knights & hens.", "Keep 'Transform' (already universal across factions).", "No rename needed — fits awakening naturally.", "Keep 'Transform' (same turn-start order)."),
        ("Mobilize N\n(Ready N depleted)", "Rousing slumbering gargoyles, eclipse knights & wolf packs.", "Keep 'Mobilize N' (zero test/rulebook churn).", "Rename to 'Rouse N' (or 'Rally N').", "GATE-2 Choice: Rouse N is richer Gothic flavor."),
        ("Command N\n(Ready allies >= N)", "Court Conclave surging as allied wardens hold formation.", "Keep 'Command N' (zero engine/card-text diff).", "Rename to 'Conclave N' (or 'Court N').", "GATE-3 Choice: Conclave N avoids Covenant clash."),
        ("Suppress\n(Deplete + counter)", "Stone-binding roots, Fae oaths & vampiric dusk-torpor.", "Keep 'Suppress' (battle-tested rules term).", "Rename to 'Bind' (or 'Torpor').", "GATE-4 Choice: Bind is crisp and evocative."),
        ("Lockdown N\n(Disable Asset N)", "Sealing profane artifacts & machinery behind Oathstones.", "Keep 'Lockdown N' (clear Asset disable term).", "Rename to 'Seal N' (pairs with Bind).", "GATE-4 Choice: Keep Lockdown or pair Seal N."),
        ("Retaliate\n(Survive blocking)", "Territorial reprisal against trespassers who strike the ward.", "Keep 'Retaliate' (fits Pale Court verbatim).", "No rename needed.", "Keep 'Retaliate'."),
        ("Hard Pie Bans\n(0 Vig / 0 Cancel)", "Zero Yellow Vigilance, zero Yellow Cancel (incl. hybrids).", "100% Preserved (Non-Negotiable Invariant).", "N/A — Strict Color-Pie Guardrail.", "Preserves OMEN-BALANCE-003 equilibrium."),
    ]
    rh = 108
    for idx, r in enumerate(rows):
        bg = BG_PANEL if idx % 2 == 0 else BG_ROW_ALT
        draw.rectangle((68, y, PAGE_W - 68, y + rh), fill=bg, outline=DIVIDER, width=1)
        draw_wrapped(draw, r[0], (col_x[0] + 10, y + 14), f_tdb, GOLD, col_w[0] - 18, line_spacing=4)
        draw_wrapped(draw, r[1], (col_x[1] + 10, y + 14), f_td, TEXT_MAIN, col_w[1] - 18, line_spacing=4)
        draw_wrapped(draw, r[2], (col_x[2] + 10, y + 14), f_td, TEXT_MUTED, col_w[2] - 18, line_spacing=4)
        draw_wrapped(draw, r[3], (col_x[3] + 10, y + 14), f_td, TEXT_MAIN, col_w[3] - 18, line_spacing=4)
        draw_wrapped(draw, r[4], (col_x[4] + 10, y + 14), f_tdb, AMBER if idx < 7 else GOLD, col_w[4] - 16, line_spacing=4)
        y += rh

    draw_footer(draw, page_num, total_pages)
    return page


def build_mono_yellow_matrix(page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    y = draw_header(
        draw,
        "SECTION 04  ·  COMPLETE 1:1 CARD RENAME MATRIX (PART 1 OF 2)",
        "ALL 34 MONO-YELLOW {Y} CARDS (28 DECK-BUILDABLE + 6 GENERATED)",
        "Every canonical base.* ID, Essence cost, Knowledge requirement, statline, keyword, and Transform target remains 100% identical.",
    )

    f_th = load_font(FONT_SANS_BOLD, 15)
    f_td = load_font(FONT_SANS_REG, 15)
    f_tdb = load_font(FONT_SANS_BOLD, 15)
    f_mono = load_font(FONT_MONO_REG, 13)

    half_w = 744
    rh = 52
    for col_idx, (start_x, items) in enumerate([(68, MONO_Y_LEFT), (68 + half_w + 26, MONO_Y_RIGHT)]):
        ty = y
        draw.rectangle((start_x, ty, start_x + half_w, ty + 34), fill=PILL_BG, outline=AMBER, width=1)
        draw.text((start_x + 10, ty + 8), "Current Aegis Name", font=f_th, fill=GOLD)
        draw.text((start_x + 245, ty + 8), "Proposed Pale Court Name", font=f_th, fill=GOLD)
        draw.text((start_x + 515, ty + 8), "Preserved Mechanics", font=f_th, fill=GOLD)
        ty += 34

        for r_idx, (old_n, new_n, mech) in enumerate(items):
            bg = BG_PANEL if r_idx % 2 == 0 else BG_ROW_ALT
            draw.rectangle((start_x, ty, start_x + half_w, ty + rh), fill=bg, outline=DIVIDER, width=1)
            draw.text((start_x + 10, ty + 16), old_n, font=f_td, fill=TEXT_MUTED)
            draw.text((start_x + 245, ty + 16), new_n, font=f_tdb, fill=TEXT_MAIN)
            draw.text((start_x + 515, ty + 17), mech, font=f_mono, fill=GOLD)
            ty += rh

    draw_footer(draw, page_num, total_pages)
    return page


def build_hybrids_and_tomes_matrix(page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    y = draw_header(
        draw,
        "SECTION 05  ·  COMPLETE 1:1 CARD RENAME MATRIX (PART 2 OF 2)",
        "ALL 20 YELLOW HYBRIDS (SET 2)  &  ALL 11 YELLOW TOMES",
        "Completing all 65 Yellow-scope cards (34 Mono-Yellow + 20 Dual-Color Hybrids + 11 Tomes) with zero deck/replay breakage.",
    )

    f_th = load_font(FONT_SANS_BOLD, 15)
    f_td = load_font(FONT_SANS_REG, 15)
    f_tdb = load_font(FONT_SANS_BOLD, 15)
    f_mono = load_font(FONT_MONO_REG, 13)
    f_sec = load_font(FONT_SANS_BOLD, 17)

    # Left: 20 Yellow Hybrids
    lx, lw = 68, 860
    ty = y
    draw.text((lx, ty), "20 SET-2 YELLOW HYBRIDS ({B}{Y}, {G}{Y}, {P}{Y}, {R}{Y})", font=f_sec, fill=GOLD)
    ty += 26
    draw.rectangle((lx, ty, lx + lw, ty + 32), fill=PILL_BG, outline=AMBER, width=1)
    draw.text((lx + 8, ty + 7), "Pair", font=f_th, fill=GOLD)
    draw.text((lx + 86, ty + 7), "Current Name", font=f_th, fill=GOLD)
    draw.text((lx + 340, ty + 7), "Proposed Pale Court Hybrid", font=f_th, fill=GOLD)
    draw.text((lx + 635, ty + 7), "Preserved Mechanics", font=f_th, fill=GOLD)
    ty += 32

    rh = 44
    for idx, (pair, old_n, new_n, mech) in enumerate(HYBRIDS_LIST):
        bg = BG_PANEL if idx % 2 == 0 else BG_ROW_ALT
        draw.rectangle((lx, ty, lx + lw, ty + rh), fill=bg, outline=DIVIDER, width=1)
        draw.text((lx + 8, ty + 13), pair, font=f_mono, fill=GOLD)
        draw.text((lx + 86, ty + 13), old_n, font=f_td, fill=TEXT_MUTED)
        draw.text((lx + 340, ty + 13), new_n, font=f_tdb, fill=TEXT_MAIN)
        draw.text((lx + 635, ty + 14), mech, font=f_mono, fill=TEXT_MUTED)
        ty += rh

    # Right: 11 Yellow Tomes + Engineering Guarantee box
    rx, rw = lx + lw + 28, PAGE_W - (lx + lw + 28) - 68
    ry = y
    draw.text((rx, ry), "11 YELLOW & DUAL-YELLOW TOMES", font=f_sec, fill=GOLD)
    ry += 26
    draw.rectangle((rx, ry, rx + rw, ry + 32), fill=PILL_BG, outline=AMBER, width=1)
    draw.text((rx + 8, ry + 7), "Current Tome", font=f_th, fill=GOLD)
    draw.text((rx + 230, ry + 7), "Proposed Pale Court Tome", font=f_th, fill=GOLD)
    draw.text((rx + 468, ry + 7), "Effect", font=f_th, fill=GOLD)
    ry += 32

    trh = 46
    for idx, (old_t, new_t, eff) in enumerate(TOMES_LIST):
        bg = BG_PANEL if idx % 2 == 0 else BG_ROW_ALT
        draw.rectangle((rx, ry, rx + rw, ry + trh), fill=bg, outline=DIVIDER, width=1)
        draw.text((rx + 8, ry + 14), old_t, font=f_td, fill=TEXT_MUTED)
        draw.text((rx + 230, ry + 14), new_t, font=f_tdb, fill=TEXT_MAIN)
        draw.text((rx + 468, ry + 15), eff, font=f_mono, fill=GOLD)
        ry += trh

    # Bottom right: Engineering Invariants Box
    box_y = ry + 26
    box_h = (y + 26 + 32 + 20 * rh) - box_y
    draw.rounded_rectangle((rx, box_y, rx + rw, box_y + box_h), radius=10, fill=BG_CODE, outline=GOLD, width=2)
    draw.text((rx + 20, box_y + 18), "ZERO-BREAKAGE ENGINEERING GUARANTEES", font=f_sec, fill=GOLD)
    f_b = load_font(FONT_SANS_REG, 17)
    invs = [
        "1. Canonical IDs Frozen: All 65 base.*/set2.* IDs remain unchanged so saved decks, replays, and DynamoDB records stay 100% valid.",
        "2. Zero Wire-Protocol Churn: Knowledge.YELLOW & Knowledge.PURPLE enum tags remain untouched; zero protobuf schema changes needed.",
        "3. Exact Balance Parity: OMEN-BALANCE-003 272-card stats, curves, and AI win-rate equilibrium stay mathematically identical.",
        "4. Clean Lore Continuity: UniversalCompendium stays 5-color; all Aegis references migrate cleanly to The Pale Court in OMEN-PALE-COURT-SHIFT-001.",
    ]
    iy = box_y + 52
    for inv in invs:
        iy = draw_wrapped(draw, inv, (rx + 20, iy), f_b, TEXT_MAIN, rw - 40, line_spacing=5) + 12

    draw_footer(draw, page_num, total_pages)
    return page


def build_gate_signoff_page(page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    y = draw_header(
        draw,
        "SECTION 06  ·  PRE-IMPLEMENTATION APPROVAL CHECKPOINT",
        "PALE-COURT-PDF-GATE — EXPLICIT USER SIGN-OFF CHECKLIST",
        "No canon Lore/, Guides/omen_cards.json, Server/, or Client/ files will be modified until you sign off on GATE-1 through GATE-6 below.",
    )

    f_g = load_font(FONT_SANS_BOLD, 20)
    f_b = load_font(FONT_SANS_REG, 18)
    f_opt = load_font(FONT_SANS_BOLD, 17)

    gates = [
        (
            "GATE-1  ·  Sunset-Gold Visual Identity & 5-Faction Cohesion",
            "Approve the Sunset-Gold palette (#E8A638 / #C27D24 / #7A4E1D / #181412 / #E5DCCB), crest, and all 5 Dark Low Fantasy lineage art directions for {Y} The Pale Court?",
            "[  ] APPROVE AS PROPOSED     [  ] REQUEST PALETTE / LINEAGE ADJUSTMENT",
        ),
        (
            "GATE-2  ·  Shield {S} & Mobilize N Keyword Terminology",
            "Shield: Keep 'Shield' {S} (Recommended — zero engine churn) or rename to 'Ward'?   Mobilize: Keep 'Mobilize N' or rename to 'Rouse N'?",
            "[  ] Shield + Rouse N     [  ] Shield + Mobilize N     [  ] Ward + Rouse N",
        ),
        (
            "GATE-3  ·  Command N Keyword Terminology",
            "Keep 'Command N' verbatim, or rename display/card text to 'Conclave N' (or 'Court N') for richer Pale Court flavor?",
            "[  ] Conclave N (Gothic Flavor)     [  ] Court N     [  ] Keep Command N",
        ),
        (
            "GATE-4  ·  Suppress & Lockdown N Terminology",
            "Keep 'Suppress' & 'Lockdown N' verbatim, or rename to 'Bind' & 'Seal N' (keeping identical depletion/lockdown mechanics)?",
            "[  ] Bind & Seal N     [  ] Keep Suppress & Lockdown N",
        ),
        (
            "GATE-5  ·  Complete 65-Card {Y} Rename Matrix",
            "Approve the 1:1 renames across all 34 Mono-Yellow cards, 20 Yellow Hybrids, and 11 Yellow Tomes (stable base.*/set2.* IDs & 100% identical mechanics)?",
            "[  ] APPROVE ALL 65 RENAMES     [  ] APPROVE WITH SPECIFIC NAME EDITS",
        ),
        (
            "GATE-6  ·  Covenant {P} Angelic / Infernal / Old-God Re-Anchor & Bat Token",
            "Approve moving Vampires 100% to {Y}, re-anchoring Covenant {P} to Fallen Seraphs / Infernal Brokers / Old Gods, and renaming base.Bat token?",
            "[  ] Censer Wisp (Recommended)     [  ] Abyssal Cherub     [  ] Herald Imp",
        ),
    ]

    for title, desc, opts in gates:
        draw.rounded_rectangle((68, y, PAGE_W - 68, y + 132), radius=8, fill=BG_PANEL, outline=AMBER, width=1)
        draw.rectangle((68, y, 74, y + 132), fill=GOLD)
        draw.text((92, y + 12), title, font=f_g, fill=GOLD)
        draw_wrapped(draw, desc, (92, y + 42), f_b, TEXT_MAIN, PAGE_W - 190, line_spacing=4)
        draw.text((92, y + 96), opts, font=f_opt, fill=TEXT_MUTED)
        y += 146

    # Bottom execution roadmap strip
    draw.rounded_rectangle((68, y + 4, PAGE_W - 68, y + 106), radius=8, fill=BG_CODE, outline=GOLD, width=2)
    draw.text((92, y + 18), "NEXT STEP UPON SIGN-OFF:  OMEN-PALE-COURT-SHIFT-001", font=f_opt, fill=GOLD)
    draw_wrapped(
        draw,
        "Update Guides/omen_cards.json (65 Yellow + 6 Covenant cards), Guides/OMEN_Color_Pie.md, Guides/OMEN_Visual_Aesthetic_Guidelines.md, Lore/factions/, Server card display names/subtypes, and Client {Y} Sunset-Gold theme & crest—verified via full Maven, Godot, and Python test suites.",
        (92, y + 44),
        f_b,
        TEXT_MAIN,
        PAGE_W - 190,
        line_spacing=4,
    )

    draw_footer(draw, page_num, total_pages)
    return page


def build_pdf(out_path: Path, preview_dir: Path | None = None) -> int:
    total_pages = 12
    pages: list[Image.Image] = [
        build_cover(total_pages),
        build_palette_and_cohesion(total_pages),
        *[build_lineage_page(spec, idx, total_pages) for idx, spec in enumerate(LINEAGES, start=3)],
        build_covenant_spread(8, total_pages),
        build_mechanics_page(9, total_pages),
        build_mono_yellow_matrix(10, total_pages),
        build_hybrids_and_tomes_matrix(11, total_pages),
        build_gate_signoff_page(12, total_pages),
    ]

    out_path.parent.mkdir(parents=True, exist_ok=True)
    pages[0].save(
        out_path,
        format="PDF",
        resolution=DPI,
        save_all=True,
        append_images=pages[1:],
    )

    if preview_dir is not None:
        preview_dir.mkdir(parents=True, exist_ok=True)
        for pno in (1, 2, 4, 8, 10, 12):
            if pno <= len(pages):
                pages[pno - 1].save(preview_dir / f"pale_court_page_{pno:02d}.png", format="PNG")

    return len(pages)


def main(argv: Iterable[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build OMEN Pale Court Shift Concept PDF.")
    parser.add_argument("--output", type=Path, default=OUT_PDF, help="Destination PDF path.")
    parser.add_argument("--preview-dir", type=Path, default=None, help="Optional directory for PNG page previews.")
    args = parser.parse_args(list(argv) if argv is not None else None)

    count = build_pdf(args.output, args.preview_dir)
    size_mb = args.output.stat().st_size / (1024 * 1024)
    print(f"Generated {args.output} ({count} pages, {size_mb:.2f} MB @ {int(DPI)} DPI)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
