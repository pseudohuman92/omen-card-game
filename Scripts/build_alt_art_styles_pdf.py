#!/usr/bin/env python3
"""Reproducible 150-DPI Dark Low Fantasy PDF lookbook builder for OMEN Alternate Card Art Styles.

Reads the 18 committed 750x1050 RGB PNG showcase artworks under
`Card Art/concepts/alt_art_styles/` and generates:
    Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf

Usage:
    python3 Scripts/build_alt_art_styles_pdf.py
    python3 Scripts/build_alt_art_styles_pdf.py --preview-dir /tmp/alt_art_preview
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable

from PIL import Image, ImageDraw, ImageFont

REPO_ROOT = Path(__file__).resolve().parents[1]
ART_DIR = REPO_ROOT / "Card Art/concepts/alt_art_styles"
OUT_PDF = REPO_ROOT / "Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf"

# US Letter Landscape @ 150 DPI
PAGE_W = 1650
PAGE_H = 1275
DPI = 150.0

# Dark Low Fantasy palette (Obsidian & Gilded Brass)
BG_DARK = (16, 15, 20)
BG_PANEL = (26, 24, 32)
BG_CODE = (20, 19, 26)
GOLD = (212, 174, 102)
GOLD_DIM = (128, 104, 62)
TEXT_MAIN = (238, 232, 220)
TEXT_MUTED = (176, 168, 154)
DIVIDER = (62, 56, 48)
PILL_BG = (38, 34, 46)

FONT_SERIF_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf"
FONT_SERIF_REG = "/usr/share/fonts/truetype/liberation/LiberationSerif-Regular.ttf"
FONT_SERIF_ITAL = "/usr/share/fonts/truetype/liberation/LiberationSerif-Italic.ttf"
FONT_SANS_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
FONT_SANS_REG = "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
FONT_MONO_REG = "/usr/share/fonts/truetype/liberation/LiberationMono-Regular.ttf"


@dataclass(frozen=True)
class ArtStyleSpec:
    number: str
    filename: str
    title: str
    medium_era: str
    factions: str
    card_types: str
    pairing: str
    visual_grammar: str
    prompt_recipe: str


STYLES: tuple[ArtStyleSpec, ...] = (
    ArtStyleSpec(
        "01",
        "style_01_woodcut_etching.png",
        "Medieval Woodcut & Copperplate Etching",
        "15th-16th c. Relief & Intaglio Printmaking",
        "Covenant (Black), Aegis (Yellow)",
        "Tomes, Curses, Relic Assets, Soul-Economy Units",
        "ETCHED_GOLD Foil + Standard Frame",
        "Dense directional cross-hatching, stippled midtones, stark charcoal-black burin linework on aged rag paper, and dramatic gothic architectural framing with zero digital gradients.",
        "15th-century copperplate engraving and medieval woodcut print of [SUBJECT], intricate cross-hatching, dense burin linework, stark black ink on aged cream rag paper, dramatic gothic chiaroscuro, full-bleed 5:7 vertical, no text, no watermark.",
    ),
    ArtStyleSpec(
        "02",
        "style_02_stained_glass.png",
        "Cathedral Stained Glass Mosaic",
        "High Gothic Architectural Glass & Lead Cames",
        "Aegis (Yellow), Covenant (Black), Hybrids",
        "Legend Units, Shielded Defenders, Alt-Win Assets",
        "PRISM_SHEEN Foil + Textless Frame",
        "Bold geometric segmentation separated by heavy dark lead cames, luminous backlit jewel hues (amber, ruby, cobalt, emerald), radiating sunburst symmetry, and iconic central silhouette.",
        "Gothic cathedral stained glass lancet window depicting [SUBJECT], heavy dark lead cames separating jewel-toned amber, ruby, cobalt, and gold glass segments, radiant backlit sunburst halo, symmetrical vertical 5:7 composition, no text.",
    ),
    ArtStyleSpec(
        "03",
        "style_03_blueprint.png",
        "Architectural & Military Technical Blueprint",
        "19th-20th c. Prussian-Blue Cyanotype Drafting",
        "Parallax (Blue), Colorless",
        "Mechs, Assets, Fortifications, Artifact Units",
        "BRUSHED_METAL Foil + 3D Parallax Depth",
        "Crisp chalk-white isometric mechanical assembly paired with orthographic front/side/rear sub-elevations, concentric compass arcs, and hairline grid coordinates on deep Prussian blue paper.",
        "Technical military cyanotype blueprint schematic of [SUBJECT], crisp white isometric mechanical drafting on deep Prussian blue engineering grid paper, orthographic elevations below, geometric compass arcs, no text, no numbers, 5:7 vertical.",
    ),
    ArtStyleSpec(
        "04",
        "style_04_swiss_bauhaus.png",
        "Minimalist Swiss / Bauhaus Flat Vector",
        "1920s Weimar Bauhaus & 1960s Swiss Poster",
        "Parallax (Blue), Ash (Red)",
        "Fast Actions, Tomes, Counterspells, Combo Engines",
        "BRUSHED_METAL Foil + Textless Frame",
        "Razor-sharp flat color planes (cobalt, vermilion, obsidian, bone white), strict modular asymmetric grids, concentric arcs, and iconic reduced-form symbolism with zero painterly texture.",
        "Minimalist Bauhaus and Swiss modernist flat vector poster symbolizing [SUBJECT], bold interlocking geometric circles, triangles, and bars in cobalt blue, vermilion red, matte black, and bone white, zero gradients, no text, 5:7 vertical.",
    ),
    ArtStyleSpec(
        "05",
        "style_05_sumi_e.png",
        "Sumi-e Ink & Single-Accent Wash",
        "East Asian Suibokuga Brushwork & Rice Paper",
        "Ash (Red), Covenant (Black), Strain (Green)",
        "Haste Skirmishers, Fast Combat Tricks, Assassins",
        "VOID_FOIL + Textless Frame",
        "Generous negative space on textured washi rice paper, expressive dry-brush velocity strokes, atmospheric charcoal ink smoke, and a single electrifying vermilion accent slash.",
        "Traditional East Asian sumi-e ink wash painting of [SUBJECT] in dynamic motion, expressive dry-brush charcoal calligraphy strokes, atmospheric ink smoke, single vermilion crimson brushstroke accent, vast cream rice paper negative space, 5:7, no text.",
    ),
    ArtStyleSpec(
        "06",
        "style_06_art_nouveau.png",
        "Art Nouveau Gilded Lithograph Poster",
        "Belle Epoque Decorative Chromolithography",
        "Strain (Green), Aegis (Yellow)",
        "Beasts, Mythic Units, Transform Cards, Assets",
        "ETCHED_GOLD Foil + Textless Frame",
        "Sinuous organic whiplash curves, intertwined botanical vine borders, celestial gold halo medallions, muted sage/ochre/rose pastels, and delicate ink contour outlines.",
        "Art Nouveau chromolithograph illustration of [SUBJECT], graceful sinuous ink contours, ornate celestial gold halo medallion, intertwined botanical vines and blossoms in muted sage, antique gold, ivory, and dusty rose, 5:7 vertical, no text.",
    ),
    ArtStyleSpec(
        "07",
        "style_07_risograph_constructivist.png",
        "Constructivist / Risograph Halftone Print",
        "1920s Agitprop & Two-Drum Risograph Screenprint",
        "Ash (Red), Parallax (Blue)",
        "Industrial Units, Burn Actions, Shrapnel Triggers",
        "BRUSHED_METAL Foil + Standard Frame",
        "Heroic low-angle diagonal thrust, radiating crimson and cream sunburst wedges, coarse halftone screenprint grain, and stark high-impact industrial silhouettes.",
        "Constructivist propaganda poster printed via two-color Risograph halftone of [SUBJECT], heroic low-angle diagonal silhouette, radiating crimson and cream sunburst wedges, industrial gears and smokestacks, coarse screenprint grain, 5:7, no text.",
    ),
    ArtStyleSpec(
        "08",
        "style_08_pixel_art_crt.png",
        "1-Bit Dithered / Retro Pixel-Art CRT",
        "1980s-1990s Arcade Pixel Art & CRT Phosphor",
        "Parallax (Blue), Colorless",
        "Singularity Spells, Energy Generators, Drones",
        "PRISM_SHEEN Foil + 3D Parallax Depth",
        "Deliberate crisp pixel clusters, ordered Bayer dithering gradients, glowing neon cyan and electric violet highlights against deep obsidian recesses, and architectural pixel perspective.",
        "High-craft retro 16-bit pixel art illustration of [SUBJECT], crisp visible pixel clusters, ordered dithering shading, glowing cyan and electric violet arcane energy over midnight indigo architecture, subtle CRT ambiance, 5:7 vertical, no text.",
    ),
    ArtStyleSpec(
        "09",
        "style_09_papercut_shadowbox.png",
        "Layered Paper-Cut Shadowbox Diorama",
        "Contemporary Multi-Plane Architectural Papercraft",
        "Strain (Green), Aegis (Yellow)",
        "Wilderness Units, Tomes, Grove Assets, Tokens",
        "3D Parallax Depth + Textless Frame",
        "Distinct stacked matte-cardstock silhouettes creating tangible foreground, midground, and background depth planes with realistic cast shadows and warm golden internal backlighting.",
        "Multi-layered paper-cut shadowbox diorama of [SUBJECT], 7 distinct stacked matte cardstock depth planes casting soft realistic shadows, warm golden backlit glow piercing through cut forest foliage, emerald, moss, amber palette, 5:7, no text.",
    ),
    ArtStyleSpec(
        "10",
        "style_10_illuminated_manuscript.png",
        "Gilded Illuminated Manuscript",
        "13th-14th c. Gothic Vellum, Tempera & Gold Leaf",
        "Aegis (Yellow), Covenant (Black)",
        "Law/Tax Assets, Lien/Lockdown, Sovereign Units",
        "ETCHED_GOLD Foil + Textless Frame",
        "Flat regal medieval perspective, star-spangled lapis lazuli ultramarine sky, burnished gold leaf accents, and intricate foliate acanthus marginalia framing the central miniature.",
        "Medieval illuminated manuscript miniature on aged vellum depicting [SUBJECT], rich lapis lazuli ultramarine sky dotted with gold stars, burnished gold leaf details, crimson and royal blue robes, ornate gothic floral acanthus border, 5:7, no text.",
    ),
    ArtStyleSpec(
        "11",
        "style_11_noir_graphic_novel.png",
        "High-Contrast Noir Graphic Novel",
        "Mid-20th c. Hardboiled Ink & Spot-Color Comic",
        "Ash (Red), Covenant (Black)",
        "Removal Actions, Saboteurs, Ambush Units",
        "VOID_FOIL + Textless Frame",
        "Brutal binary pure-black shadows and crisp white highlights, heavy india-ink brush texture, rain-slicked reflections, and one explosive spot-color crimson focal blast.",
        "High-contrast noir graphic novel ink illustration of [SUBJECT], stark pure black shadows and crisp white highlights, heavy india ink brush texture, rain-slicked alley reflections, single explosive spot-color crimson focal blast, 5:7, no text.",
    ),
    ArtStyleSpec(
        "12",
        "style_12_botanical_plate.png",
        "19th-Century Botanical & Anatomical Plate",
        "Victorian Natural-History Hand-Tinted Engraving",
        "Strain (Green), Parallax (Blue)",
        "Mutating Units, Spore Flora, Bio-Alchemy Actions",
        "BRUSHED_METAL Foil + Standard Frame",
        "Symmetrical centered specimen illustration with exposed root/cellular structure, flanked by delicate anatomical cross-sections on spotless cream archival folio paper.",
        "19th-century Victorian botanical and anatomical scientific illustration plate of [SUBJECT], hyper-detailed hand-tinted watercolor and fine ink engraving on cream archival paper, symmetrical central specimen with exposed roots and cross-sections, 5:7, no text.",
    ),
    ArtStyleSpec(
        "13",
        "style_13_double_exposure.png",
        "Surrealist Double-Exposure Darkroom",
        "1920s-1930s Silver-Gelatin Darkroom Collage",
        "Covenant (Black), Parallax (Blue)",
        "Discard/Mill Actions, Phantoms, Impulse Spells",
        "VOID_FOIL + 3D Parallax Depth",
        "Ghostly translucent profile silhouette overlaid with impossible Escher-like staircases, antique clockwork gears, and deep-space starfields in atmospheric silver-gray analog grain.",
        "Surrealist monochrome silver-gelatin darkroom double-exposure photography of [SUBJECT], ghostly translucent silhouette filled with impossible staircases, celestial starfields, and antique clockwork gears, fine analog film grain, 5:7, no text.",
    ),
    ArtStyleSpec(
        "14",
        "style_14_byzantine_icon.png",
        "Byzantine Gold-Leaf & Tempera Icon",
        "Eastern Roman Wood-Panel Iconography",
        "Covenant (Black), Aegis (Yellow)",
        "Pactkeepers, Clerics, Martyrs, Ancient Relics",
        "ETCHED_GOLD Foil + Textless Frame",
        "Solemn frontal hieratic posture, crackled aged varnish craquelure, tooled hammered gold-leaf background and embossed halo, and rich burgundy/ochre egg-tempera vestments.",
        "Authentic Byzantine egg-tempera icon painted on an aged wooden panel depicting [SUBJECT], solemn frontal hieratic pose, crackled hammered gold-leaf background with embossed halo pattern, deep burgundy and ochre robes, 5:7 vertical, no text.",
    ),
    ArtStyleSpec(
        "15",
        "style_15_bas_relief_sculpture.png",
        "Carved Bas-Relief Stone & Bronze",
        "Classical Architectural Relief Sculpture",
        "Aegis (Yellow), Colorless",
        "Defenders, Walls, Fortress Assets, Constructs",
        "BRUSHED_METAL Foil + 3D Parallax Depth",
        "Sculptural high-relief forms chiseled from fractured dark weathered slate with oxidized verdigris bronze shields and raking directional side-light emphasizing carved depth.",
        "Ancient carved stone bas-relief frieze sculpture of [SUBJECT], high-relief figures chiseled from dark weathered slate with oxidized verdigris bronze armor accents, dramatic raking directional lighting, fractured temple masonry, 5:7, no text.",
    ),
    ArtStyleSpec(
        "16",
        "style_16_watercolor_splatter.png",
        "Bleed Watercolor & Splatter Ink",
        "Contemporary Wet-on-Wet Pigment & Ink Wash",
        "Ash (Red), Multicolor Set 2 Hybrids",
        "Cataclysm Board Wipes, Alchemical & Impulse Spells",
        "PRISM_SHEEN Foil + Textless Frame",
        "Explosive iridescent chromatic blooms (crimson, saffron, magenta, violet), organic cold-press paper granulation, crisp dark ink focal anchoring, and dynamic paint splatters.",
        "Expressive wet-on-wet watercolor and splatter ink illustration of [SUBJECT], explosive iridescent pigment plumes in crimson, saffron gold, violet, and indigo bleeding organically across cold-press watercolor paper, crisp ink contours, 5:7, no text.",
    ),
    ArtStyleSpec(
        "17",
        "style_17_op_art_sacred_geometry.png",
        "Op-Art / Sacred-Geometry Kinetic Linework",
        "1960s Optical Art & Esoteric Sacred Drafting",
        "Parallax (Blue), Colorless",
        "Lockdown/Stasis Assets, Counterspells, Relics",
        "PRISM_SHEEN Foil + 3D Parallax Depth",
        "Hypnotic monochrome black-and-white moire contour waves creating 3D optical topography and kinetic motion around a luminous glowing cyan crystalline geometric core.",
        "Hypnotic Op-Art and sacred geometry linework illustration of [SUBJECT], dense undulating monochrome black-and-white moire contour waves forming an interlocking sacred knot around a glowing cyan crystalline icosahedron core, 5:7, no text.",
    ),
    ArtStyleSpec(
        "18",
        "style_18_palette_knife_impasto.png",
        "Heavy Palette-Knife Expressionist Impasto",
        "Post-Impressionist Sculptural Oil Painting",
        "Ash (Red), Strain (Green)",
        "Berserkers, Apex Attackers, Combat Finishers",
        "ETCHED_GOLD Foil + Textless Frame",
        "Thick sculptural slabs of unblended vermilion, molten orange, burnt sienna, obsidian, and slate-blue oil pigment applied with steel palette knives for visceral diagonal momentum.",
        "Heavy palette-knife expressionist impasto oil painting of [SUBJECT], thick sculptural slabs of unblended vermilion, molten orange, burnt sienna, obsidian, and slate-blue oil paint, visceral diagonal brushwork energy, dramatic rim light, 5:7, no text.",
    ),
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
    line_spacing: int = 8,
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


def new_page() -> tuple[Image.Image, ImageDraw.ImageDraw]:
    page = Image.new("RGB", (PAGE_W, PAGE_H), BG_DARK)
    draw = ImageDraw.Draw(page)
    # Outer & inner gilded borders
    draw.rectangle((32, 32, PAGE_W - 33, PAGE_H - 33), outline=GOLD_DIM, width=2)
    draw.rectangle((42, 42, PAGE_W - 43, PAGE_H - 43), outline=(50, 44, 38), width=1)
    return page, draw


def draw_footer(draw: ImageDraw.ImageDraw, page_num: int, total_pages: int) -> None:
    f_foot = load_font(FONT_SANS_REG, 18)
    draw.line((72, PAGE_H - 84, PAGE_W - 72, PAGE_H - 84), fill=DIVIDER, width=1)
    draw.text(
        (72, PAGE_H - 68),
        "OMEN Alternate Card Art Style Lookbook  |  OMEN-ALT-ART-STYLES-001  |  Strictly Cosmetics-Only (Zero P2W)",
        font=f_foot,
        fill=TEXT_MUTED,
    )
    right_txt = f"Page {page_num} / {total_pages}"
    rw = draw.textlength(right_txt, font=f_foot)
    draw.text((PAGE_W - 72 - rw, PAGE_H - 68), right_txt, font=f_foot, fill=GOLD)


def build_cover(total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_kicker = load_font(FONT_SANS_BOLD, 22)
    f_title = load_font(FONT_SERIF_BOLD, 78)
    f_sub = load_font(FONT_SERIF_ITAL, 32)
    f_meta = load_font(FONT_SANS_REG, 22)

    kicker = "OMEN  ·  COLLECTOR ART DIRECTION & PRODUCTION LOOKBOOK"
    kw = draw.textlength(kicker, font=f_kicker)
    draw.text(((PAGE_W - kw) / 2, 110), kicker, font=f_kicker, fill=GOLD)

    title = "ALTERNATE CARD ART STYLES"
    tw = draw.textlength(title, font=f_title)
    draw.text(((PAGE_W - tw) / 2, 160), title, font=f_title, fill=TEXT_MAIN)

    sub = "18 Maximally Distinct Visual Treatments Across Eras, Media & Graphic Traditions"
    sw = draw.textlength(sub, font=f_sub)
    draw.text(((PAGE_W - sw) / 2, 265), sub, font=f_sub, fill=TEXT_MUTED)

    draw.line((360, 328, PAGE_W - 360, 328), fill=GOLD, width=2)

    # Curated 5-style showcase strip demonstrating extreme stylistic variance
    featured_files = [
        "style_01_woodcut_etching.png",
        "style_02_stained_glass.png",
        "style_04_swiss_bauhaus.png",
        "style_09_papercut_shadowbox.png",
        "style_17_op_art_sacred_geometry.png",
    ]
    card_w, card_h = 264, 370
    gap = 34
    total_w = len(featured_files) * card_w + (len(featured_files) - 1) * gap
    start_x = (PAGE_W - total_w) // 2
    y_cards = 390

    for idx, fname in enumerate(featured_files):
        x = start_x + idx * (card_w + gap)
        # Subtle elevation shadow
        draw.rectangle((x + 8, y_cards + 10, x + card_w + 8, y_cards + card_h + 10), fill=(8, 8, 10))
        with Image.open(ART_DIR / fname) as im:
            thumb = im.convert("RGB").resize((card_w, card_h), Image.Resampling.LANCZOS)
            page.paste(thumb, (x, y_cards))
        draw.rectangle((x - 2, y_cards - 2, x + card_w + 2, y_cards + card_h + 2), outline=GOLD, width=2)

    # Bottom info panel
    panel_box = (160, 840, PAGE_W - 160, 1110)
    draw.rounded_rectangle(panel_box, radius=12, fill=BG_PANEL, outline=GOLD_DIM, width=2)

    bullets = [
        "18 Distinct Mediums: Woodcut, Stained Glass, Blueprint, Bauhaus, Sumi-e, Art Nouveau, Risograph, Pixel CRT, Shadowbox, Manuscript, Noir, Botanical, Darkroom, Byzantine, Bas-Relief, Watercolor, Op-Art & Impasto.",
        "Production Ready: Every showcase is delivered as full-bleed 5:7 (750x1050 RGB PNG), zero text artifacts, paired with dominant hex palettes, faction/card-type guidance, foil/textless/parallax pairings, and prompt recipes.",
        "Strictly Cosmetics-Only (STORE-1A): Zero pay-to-win stats, identical canonical IDs & 3-copy deck ceilings, and full Reduced-Motion accessibility fallbacks.",
    ]
    by = 870
    for b in bullets:
        draw.ellipse((194, by + 9, 206, by + 21), fill=GOLD)
        by = draw_wrapped(draw, b, (224, by), f_meta, TEXT_MAIN, PAGE_W - 420, line_spacing=6) + 14

    draw_footer(draw, 1, total_pages)
    return page


def build_contact_sheet(total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_hdr = load_font(FONT_SERIF_BOLD, 42)
    f_sub = load_font(FONT_SANS_REG, 20)
    f_lbl = load_font(FONT_SANS_BOLD, 16)

    draw.text((72, 66), "18-STYLE SIDE-BY-SIDE CONTACT SHEET", font=f_hdr, fill=GOLD)
    draw.text(
        (72, 118),
        "At-a-glance stylistic separation check across all 18 full-bleed 5:7 showcase artworks.",
        font=f_sub,
        fill=TEXT_MUTED,
    )
    draw.line((72, 152, PAGE_W - 72, 152), fill=DIVIDER, width=2)

    cols, rows = 6, 3
    card_w, card_h = 195, 273  # exact 5:7
    cell_w = 248
    cell_h = 330
    start_x = (PAGE_W - (cols * cell_w - (cell_w - card_w))) // 2
    start_y = 176

    for idx, spec in enumerate(STYLES):
        r, c = divmod(idx, cols)
        x = start_x + c * cell_w
        y = start_y + r * cell_h
        with Image.open(ART_DIR / spec.filename) as im:
            thumb = im.convert("RGB").resize((card_w, card_h), Image.Resampling.LANCZOS)
            page.paste(thumb, (x, y))
        draw.rectangle((x - 1, y - 1, x + card_w + 1, y + card_h + 1), outline=GOLD_DIM, width=2)

        # Compact number pill
        draw.rectangle((x, y, x + 36, y + 26), fill=(16, 15, 20))
        draw.text((x + 8, y + 4), spec.number, font=f_lbl, fill=GOLD)

        short_title = spec.title.split("(")[0].strip()
        if len(short_title) > 25:
            short_title = short_title[:24] + "..."
        draw.text((x, y + card_h + 8), short_title, font=f_lbl, fill=TEXT_MAIN)

    draw_footer(draw, 2, total_pages)
    return page


def build_style_page(spec: ArtStyleSpec, page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()

    f_num = load_font(FONT_SANS_BOLD, 22)
    f_title = load_font(FONT_SERIF_BOLD, 44)
    f_era = load_font(FONT_SERIF_ITAL, 24)
    f_sec = load_font(FONT_SANS_BOLD, 18)
    f_body = load_font(FONT_SANS_REG, 22)
    f_pill = load_font(FONT_SANS_BOLD, 19)
    f_hex = load_font(FONT_MONO_REG, 16)
    f_prompt = load_font(FONT_MONO_REG, 18)

    # Left column: 5:7 artwork showcase
    art_x, art_y = 84, 96
    art_w, art_h = 650, 910  # exact 5:7
    draw.rectangle((art_x + 12, art_y + 12, art_x + art_w + 12, art_y + art_h + 12), fill=(8, 8, 10))
    with Image.open(ART_DIR / spec.filename) as im:
        rgb = im.convert("RGB")
        palette = extract_palette(rgb, 5)
        art_img = rgb.resize((art_w, art_h), Image.Resampling.LANCZOS)
        page.paste(art_img, (art_x, art_y))
    draw.rectangle((art_x - 3, art_y - 3, art_x + art_w + 3, art_y + art_h + 3), outline=GOLD, width=3)

    # Caption under art
    f_cap = load_font(FONT_MONO_REG, 14)
    cap = f"Card Art/concepts/alt_art_styles/{spec.filename}  |  750x1050 (5:7 RGB PNG)"
    draw.text((art_x, art_y + art_h + 18), cap, font=f_cap, fill=TEXT_MUTED)

    # Right column editorial details
    rx = 788
    rw = PAGE_W - rx - 80
    y = 92

    # Style badge
    badge_txt = f"STYLE {spec.number} OF 18"
    bw = int(draw.textlength(badge_txt, font=f_num)) + 28
    draw.rounded_rectangle((rx, y, rx + bw, y + 38), radius=6, fill=PILL_BG, outline=GOLD, width=2)
    draw.text((rx + 14, y + 7), badge_txt, font=f_num, fill=GOLD)
    y += 54

    # Title & Era
    y = draw_wrapped(draw, spec.title, (rx, y), f_title, TEXT_MAIN, rw, line_spacing=6) + 6
    y = draw_wrapped(draw, spec.medium_era, (rx, y), f_era, GOLD, rw, line_spacing=4) + 18
    draw.line((rx, y, rx + rw, y), fill=GOLD_DIM, width=2)
    y += 22

    # Dominant Palette Swatches (auto-extracted from artwork)
    draw.text((rx, y), "EXTRACTED ARTWORK PALETTE", font=f_sec, fill=TEXT_MUTED)
    y += 30
    sw_w, sw_h, sw_gap = 136, 46, 22
    for i, col in enumerate(palette):
        sx = rx + i * (sw_w + sw_gap)
        draw.rounded_rectangle((sx, y, sx + sw_w, y + sw_h), radius=6, fill=col, outline=GOLD_DIM, width=1)
        hex_str = f"#{col[0]:02X}{col[1]:02X}{col[2]:02X}"
        hw = draw.textlength(hex_str, font=f_hex)
        draw.text((sx + (sw_w - hw) / 2, y + sw_h + 6), hex_str, font=f_hex, fill=TEXT_MUTED)
    y += sw_h + 44

    # Metadata cards (Factions, Card Types, Pairing)
    meta_rows = [
        ("BEST-FIT FACTIONS", spec.factions),
        ("IDEAL CARD TYPES", spec.card_types),
        ("RECOMMENDED SHADER / VARIANT PAIRING", spec.pairing),
    ]
    for label, val in meta_rows:
        draw.rounded_rectangle((rx, y, rx + rw, y + 66), radius=8, fill=BG_PANEL, outline=DIVIDER, width=1)
        draw.text((rx + 16, y + 10), label, font=f_sec, fill=GOLD)
        draw.text((rx + 16, y + 34), val, font=f_pill, fill=TEXT_MAIN)
        y += 78

    y += 10
    draw.text((rx, y), "VISUAL GRAMMAR & COMPOSITION", font=f_sec, fill=GOLD)
    y += 28
    y = draw_wrapped(draw, spec.visual_grammar, (rx, y), f_body, TEXT_MAIN, rw, line_spacing=7) + 22

    # Prompt recipe callout box
    prompt_lines = wrap_text(draw, spec.prompt_recipe, f_prompt, rw - 44)
    box_h = max(120, 48 + len(prompt_lines) * 26 + 18)
    box_top = min(y, PAGE_H - 110 - box_h)
    draw.rounded_rectangle((rx, box_top, rx + rw, box_top + box_h), radius=8, fill=BG_CODE, outline=GOLD_DIM, width=1)
    draw.rectangle((rx, box_top, rx + 6, box_top + box_h), fill=GOLD)
    draw.text((rx + 22, box_top + 14), "REPEATABLE PRODUCTION PROMPT RECIPE", font=f_sec, fill=GOLD)
    draw_wrapped(draw, spec.prompt_recipe, (rx + 22, box_top + 42), f_prompt, TEXT_MAIN, rw - 44, line_spacing=6)

    draw_footer(draw, page_num, total_pages)
    return page


def build_pdf(out_path: Path, preview_dir: Path | None = None) -> int:
    total_pages = 2 + len(STYLES)
    pages: list[Image.Image] = [
        build_cover(total_pages),
        build_contact_sheet(total_pages),
    ]
    for idx, spec in enumerate(STYLES, start=3):
        pages.append(build_style_page(spec, idx, total_pages))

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
        for pno in (1, 2, 3, 11):
            if pno <= len(pages):
                pages[pno - 1].save(preview_dir / f"alt_art_page_{pno:02d}.png", format="PNG")

    return len(pages)


def main(argv: Iterable[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build OMEN Alternate Card Art Styles PDF lookbook.")
    parser.add_argument("--output", type=Path, default=OUT_PDF, help="Destination PDF path.")
    parser.add_argument("--preview-dir", type=Path, default=None, help="Optional directory for sample PNG previews.")
    args = parser.parse_args(list(argv) if argv is not None else None)

    count = build_pdf(args.output, args.preview_dir)
    size_mb = args.output.stat().st_size / (1024 * 1024)
    print(f"Generated {args.output} ({count} pages, {size_mb:.2f} MB @ {int(DPI)} DPI)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
