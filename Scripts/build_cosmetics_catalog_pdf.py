#!/usr/bin/env python3
"""Reproducible 150-DPI Dark Low Fantasy PDF catalog builder for OMEN Purchasable Cosmetics.

Reads the 8 committed RGB PNG cosmetic concept showcases under
`Card Art/concepts/cosmetics_catalog/` and generates:
    Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf

Usage:
    python3 Scripts/build_cosmetics_catalog_pdf.py
    python3 Scripts/build_cosmetics_catalog_pdf.py --preview-dir /tmp/cosmetics_preview
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable

from PIL import Image, ImageDraw, ImageFont

REPO_ROOT = Path(__file__).resolve().parents[1]
ART_DIR = REPO_ROOT / "Card Art/concepts/cosmetics_catalog"
OUT_PDF = REPO_ROOT / "Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf"

# US Letter Landscape @ 150 DPI
PAGE_W = 1650
PAGE_H = 1275
DPI = 150.0

BG_DARK = (16, 15, 20)
BG_PANEL = (26, 24, 32)
BG_ACCENT = (34, 30, 42)
GOLD = (212, 174, 102)
GOLD_DIM = (128, 104, 62)
EMERALD = (96, 188, 140)
AMBER = (226, 166, 76)
CRIMSON = (212, 92, 92)
TEXT_MAIN = (238, 232, 220)
TEXT_MUTED = (176, 168, 154)
DIVIDER = (62, 56, 48)

FONT_SERIF_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf"
FONT_SERIF_ITAL = "/usr/share/fonts/truetype/liberation/LiberationSerif-Italic.ttf"
FONT_SANS_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
FONT_SANS_REG = "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
FONT_MONO_REG = "/usr/share/fonts/truetype/liberation/LiberationMono-Regular.ttf"


@dataclass(frozen=True)
class CosmeticShowcase:
    number: str
    filename: str
    title: str
    subtitle: str
    shard_tier: str
    positioning: str
    complexity: str
    player_appeal: str
    implementation: str
    safeguards: str


SHOWCASES: tuple[CosmeticShowcase, ...] = (
    CosmeticShowcase(
        "01",
        "cosmetic_01_playmat.png",
        "Custom Battlefield Playmats & Boards",
        "Showcase: Obsidian & Brass Celestial Slate",
        "450 - 650 Omen Shards",
        "Direct Store Flagship & Season Pass Milestone",
        "Medium",
        "Highest continuous screen presence of any cosmetic. Lets players personalize the entire arena surface (astrolabe slate, cinder foundry iron, weathered cathedral stone, mycelial floor) while framing cards cleanly.",
        "Client: Swap board backdrop texture + subtle ambient corner glow shader via ThemeManager / MatchScene. Server: Additive equippedPlaymatId on PlayerProfileRecord & EquipCosmetic.",
        "Strictly low-contrast matte center playfield so card art, Attack/Health badges, and targeting arrows always preserve WCAG AA+ legibility. Reduced-Motion disables ambient particle drift.",
    ),
    CosmeticShowcase(
        "02",
        "cosmetic_02_avatar_frame.png",
        "Avatar Portraits & Sculpted Avatar Frames",
        "Showcase: Covenant Amethyst Winged Brass Medallion",
        "200 - 450 Omen Shards",
        "Direct Store & Ranked Season Prestige Tier",
        "Low - Medium",
        "High social visibility across the match HUD, lobby header, matchmaking splash screen, and Ranked leaderboards. Sculpted metallic frames compose cleanly with any unlocked portrait.",
        "Client: Transparent PNG frame overlay + optional specular glint shader over AvatarHUD medallion. Server: Additive equippedAvatarId / equippedAvatarFrameId in LoginResponse & MatchInfo.",
        "Fixed circular viewport geometry guarantees zero HUD layout shift across 1920x1080 and ultrawide resolutions. Static metallic sheen fallback under Reduced Motion.",
    ),
    CosmeticShowcase(
        "03",
        "cosmetic_03_deck_box.png",
        "Custom Collector Deck Boxes",
        "Showcase: Charred Timber & Crimson Velvet Reliquary",
        "250 - 400 Omen Shards",
        "Direct Store & Faction Starter Bundles",
        "Low",
        "Delivers tactile tabletop collector pride in DeckBuilder, queue selection, Bo3 sideboarding screens, and pre-match deck reveals (iron-bound chests, brass lockboxes, bone reliquaries).",
        "Client: Per-deck icon/illustration selector persisted in deck metadata and rendered in DeckBuilder & MatchFound preview. Server: Optional cosmetic deckBoxId validated against ownedCosmetics.",
        "Purely visual presentation in pre-match and DeckBuilder UI; zero impact on deck legality, 3-copy ceilings, or Bo3 15-card sideboard rules.",
    ),
    CosmeticShowcase(
        "04",
        "cosmetic_04_board_relic.png",
        "Battlefield Desk Relics & Board Pets",
        "Showcase: Parallax Armillary Moth-Lantern",
        "450 - 700 Omen Shards",
        "Premium Direct Store & Season Pass Capstone",
        "Medium - High",
        "Charming Dark Low Fantasy tabletop companion perched in the non-interactive board corner (spinning brass armillary lantern, ticking obsidian hourglass, sleeping stone gargoyle) reacting subtly to wins and plays.",
        "Client: Dedicated corner SubViewport or 2D animated rig in MatchScene with idle & click micro-reactions. Server: Additive equippedRelicId synced in match handshake so both players see each other's relic.",
        "Strictly confined to safe corner margins outside card lanes and hand fan. Clicking triggers client-local animation only; Reduced Motion freezes idle loop cleanly.",
    ),
    CosmeticShowcase(
        "05",
        "cosmetic_05_lethal_finisher.png",
        "Lethal & Alternate-Victory Finisher VFX",
        "Showcase: Singularity Rift Collapse",
        "500 - 750 Omen Shards",
        "Premium Flagship Store & Trophy Track Reward",
        "High",
        "Unforgettable climax reward triggered when dealing lethal damage or winning via alternate victory (Singularity Rift Collapse, Ash Meteor Impact, Covenant Soul Seal).",
        "Client: Asynchronous 1.8s GPU particle + shader burst sequence inside MatchScene victory transition before VictoryModal appears. Server: equippedFinisherId included in GameEndP payload.",
        "Never delays match settlement or blocks rematch/exit controls; players with Reduced Motion enabled receive an instant high-contrast gilded victory crest flash.",
    ),
    CosmeticShowcase(
        "06",
        "cosmetic_06_booster_wrapper.png",
        "Set-Specific Collector Booster Wrappers",
        "Showcase: Obsidian & Gold Foil Filigree Pack",
        "200 - 350 Omen Shards",
        "Draft / 6-Pack Sealed Event Pass & Direct Store",
        "Low - Medium",
        "Elevates Draft and 6-Pack Sealed pack-opening ceremonies with embossed metallic foil wrappers, faction wax seals, and crisp tear-strip audio/visual flair.",
        "Client: Swappable wrapper texture & tear shader in DraftScene / SealedPoolOpening modal. Server: Zero impact on MatchRng pack collation; purely cosmetic presentation.",
        "Zero randomized lootbox monetization: Draft and Sealed packs remain gameplay pools governed by deterministic server collation, never paid card gacha.",
    ),
    CosmeticShowcase(
        "07",
        "cosmetic_07_card_frame.png",
        "Card Borders, Textless Frames & Foil/Parallax",
        "Showcase: Strain Emerald Filigree Collector Frame",
        "200 - 500 Omen Shards",
        "Direct Store & Stackable Collector Upgrades",
        "Low",
        "Deepest deck-customization sink. Stackable ornate borders (tarnished bronze & emerald filigree), full-art Textless frames, 4 WebGL2 foils, and 3D parallax tilt shaders.",
        "Client & Server: Core pipeline already shipped in OMEN-CARD-VARIANTS-001 & OMEN-TEXTLESS-VARIANTS-001 (CardVariantRegistry, Card.tscn, card_foil.gdshader, card_parallax.gdshader).",
        "CardPreview always displays full authoritative rules text on Textless frames; Options includes 'Always Show Rules Text on Textless Cards' and Reduced-Motion static foil fallback.",
    ),
    CosmeticShowcase(
        "08",
        "cosmetic_08_emote_pack.png",
        "Emote & Animated Sticker Packs",
        "Showcase: Gilded Medallion Quartet",
        "200 - 350 Omen Shards",
        "Direct Store & Battle Pass Progression Tiers",
        "Low",
        "Expressive, sportsmanlike table talk tailored to OMEN's Dark Low Fantasy tone (Plague Doctor Tip-of-Hat, Bioluminescent Mushroom Cheer, Aegis Knight Salute, Spectral Skull Grin).",
        "Client & Server: Already live via EmoteRegistry, GameServer.canSeatUseEmote, and COSMETIC_CATEGORY_EMOTE; add animated sprite-sheet / tween pulse layer for Collector packs.",
        "Strict per-match cooldown rate-limiting on server plus one-click opponent mute toggle on client to guarantee zero griefing or emote spam.",
    ),
)

MATRIX_ROWS: tuple[tuple[str, str, str, str, str], ...] = (
    ("01. Custom Battlefield Playmats", "450-650", "Store + Pass", "Medium", "Full-arena Dark Low Fantasy tabletop personalization"),
    ("02. Animated & Faction Card Backs", "150-300", "Store + Ranked", "Low", "Entry-tier sleeve flair (live in ThemeManager)"),
    ("03. Custom Deck Boxes", "250-400", "Store + Bundles", "Low", "Collector chests in DeckBuilder & Bo3 sideboarding"),
    ("04. Avatar Portraits & Frames", "200-450", "Store + Ranked", "Low-Med", "High-visibility HUD, lobby & ladder identity"),
    ("05. Emote & Sticker Packs", "200-350", "Store + Pass", "Low", "Sportsmanlike gilded medallion reactions (live)"),
    ("06. Lethal / Victory Finisher VFX", "500-750", "Flagship / Pass", "High", "Signature climax VFX on lethal or alt-victory"),
    ("07. Attack, Study & Damage Trails", "300-450", "Store + Bundles", "Med-High", "Frequent micro-delight on attacks & Shrapnel"),
    ("08. Borders, Textless & Foil/3D", "200-500", "Direct Store", "Low", "Stackable card-level collector upgrades (live)"),
    ("09. Profile Banners, Titles & Flair", "150-300", "Pass + Store", "Low", "Match-found banners & Tournament Run titles"),
    ("10. Ambient Music & Audio Packs", "350-550", "Direct Store", "Medium", "Client-side orchestral/foundry stems & announcers"),
    ("11. Collector Booster Wrappers", "200-350", "Draft/Sealed", "Low-Med", "Ceremonial foil pack skins (zero card-pool impact)"),
    ("12. Battlefield Desk Relics / Pets", "450-700", "Flagship / Pass", "Med-High", "Corner tabletop props with idle/click charm"),
)

NON_VISUAL_CARDS: tuple[tuple[str, str, str, str, str], ...] = (
    (
        "02. Animated & Faction Card Backs / Sleeves",
        "150 - 300 Shards  |  Direct Store & Ranked Reward  |  Complexity: Low",
        "Visible in opponent hands, draw piles, and Draft stacks. Already backed by COSMETIC_CATEGORY_CARD_BACK and ThemeManager.CARD_BACK_ACCENTS.",
        "Expand with subtle WebGL2 metallic sheen / ember-drift shader tiers for seasonal Ranked milestones while preserving static Reduced-Motion fallback.",
        "Live Foundation",
    ),
    (
        "07. Custom Attack, Study & Damage Trail VFX",
        "300 - 450 Shards  |  Direct Store & Faction Bundles  |  Complexity: Med-High",
        "Elevates every combat declaration, Study trigger, and Shrapnel burst with faction-themed projectiles (brass clockwork arcs, emerald spore wisps, ash cinder trails).",
        "Wired into Godot CardAnimationController via modular PackedScene trail swaps. Strict 250ms timing budget guarantees competitive pace is never slowed.",
        "Phase 2 Expansion",
    ),
    (
        "09. Profile Banners, Titles & Rank Flair",
        "150 - 300 Shards  |  Battle Pass & Achievement Store  |  Complexity: Low",
        "Showcases player heritage on match-found splash banners and Tournament Run brackets (e.g., 'Archivist of the Rift', 'Covenant Auditor', 'Foundry Tactician').",
        "Lightweight string title ID + 16:4 banner texture stored on PlayerProfileRecord; zero runtime match-engine overhead.",
        "Phase 1 Quick Win",
    ),
    (
        "10. Ambient Music & Announcer / Audio Packs",
        "350 - 550 Shards  |  Direct Store & Set Launch Pack  |  Complexity: Medium",
        "Transforms match mood strictly client-side with faction soundscapes (Aegis cathedral organ, Ash anvil percussion, Parallax crystalline synth, or stoic narrator callouts).",
        "Integrated into Godot AudioManager music/VO buses using loudness-normalized (-16 LUFS) OGG streams respecting independent master/music/VO sliders.",
        "Phase 2 Expansion",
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
    line_spacing: int = 7,
) -> int:
    x, y = xy
    lines = wrap_text(draw, text, font, max_width)
    ascent, descent = font.getmetrics()
    line_h = ascent + descent + line_spacing
    for line in lines:
        draw.text((x, y), line, font=font, fill=fill)
        y += line_h
    return y


def new_page() -> tuple[Image.Image, ImageDraw.ImageDraw]:
    page = Image.new("RGB", (PAGE_W, PAGE_H), BG_DARK)
    draw = ImageDraw.Draw(page)
    draw.rectangle((32, 32, PAGE_W - 33, PAGE_H - 33), outline=GOLD_DIM, width=2)
    draw.rectangle((42, 42, PAGE_W - 43, PAGE_H - 43), outline=(50, 44, 38), width=1)
    return page, draw


def draw_footer(draw: ImageDraw.ImageDraw, page_num: int, total_pages: int) -> None:
    f_foot = load_font(FONT_SANS_REG, 18)
    draw.line((72, PAGE_H - 84, PAGE_W - 72, PAGE_H - 84), fill=DIVIDER, width=1)
    draw.text(
        (72, PAGE_H - 68),
        "OMEN Purchasable Cosmetics Catalog  |  STORE-1A Strictly Non-P2W  |  OMEN-ALT-ART-STYLES-001",
        font=f_foot,
        fill=TEXT_MUTED,
    )
    right_txt = f"Page {page_num} / {total_pages}"
    rw = draw.textlength(right_txt, font=f_foot)
    draw.text((PAGE_W - 72 - rw, PAGE_H - 68), right_txt, font=f_foot, fill=GOLD)


def paste_contained(
    page: Image.Image,
    draw: ImageDraw.ImageDraw,
    img_path: Path,
    box: tuple[int, int, int, int],
    border_color: tuple[int, int, int] = GOLD,
) -> None:
    bx0, by0, bx1, by1 = box
    bw, bh = bx1 - bx0, by1 - by0
    with Image.open(img_path) as im:
        rgb = im.convert("RGB")
        scale = min(bw / rgb.width, bh / rgb.height)
        nw, nh = max(1, round(rgb.width * scale)), max(1, round(rgb.height * scale))
        resized = rgb.resize((nw, nh), Image.Resampling.LANCZOS)
    ox = bx0 + (bw - nw) // 2
    oy = by0 + (bh - nh) // 2
    draw.rectangle((ox + 10, oy + 10, ox + nw + 10, oy + nh + 10), fill=(8, 8, 10))
    page.paste(resized, (ox, oy))
    draw.rectangle((ox - 2, oy - 2, ox + nw + 2, oy + nh + 2), outline=border_color, width=2)


def build_cover(total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_kicker = load_font(FONT_SANS_BOLD, 22)
    f_title = load_font(FONT_SERIF_BOLD, 74)
    f_sub = load_font(FONT_SERIF_ITAL, 31)
    f_meta = load_font(FONT_SANS_REG, 22)

    kicker = "OMEN  ·  STRICTLY COSMETICS-ONLY STOREFRONT ARCHITECTURE (STORE-1A)"
    kw = draw.textlength(kicker, font=f_kicker)
    draw.text(((PAGE_W - kw) / 2, 102), kicker, font=f_kicker, fill=GOLD)

    title = "PURCHASABLE COSMETICS CATALOG"
    tw = draw.textlength(title, font=f_title)
    draw.text(((PAGE_W - tw) / 2, 152), title, font=f_title, fill=TEXT_MAIN)

    sub = "12 Zero-P2W Cosmetic Categories · Omen Shard Pricing · Visual Concept Showcases"
    sw = draw.textlength(sub, font=f_sub)
    draw.text(((PAGE_W - sw) / 2, 254), sub, font=f_sub, fill=TEXT_MUTED)
    draw.line((320, 314, PAGE_W - 320, 314), fill=GOLD, width=2)

    # 4-tile horizontal showcase strip
    tiles = [
        ("cosmetic_01_playmat.png", "Playmats & Boards"),
        ("cosmetic_02_avatar_frame.png", "Sculpted Avatar Frames"),
        ("cosmetic_03_deck_box.png", "Collector Deck Boxes"),
        ("cosmetic_05_lethal_finisher.png", "Lethal Finisher VFX"),
    ]
    tile_w, tile_h = 340, 290
    gap = 36
    total_w = len(tiles) * tile_w + (len(tiles) - 1) * gap
    sx = (PAGE_W - total_w) // 2
    sy = 374
    f_tile = load_font(FONT_SANS_BOLD, 19)

    for idx, (fname, label) in enumerate(tiles):
        x = sx + idx * (tile_w + gap)
        draw.rounded_rectangle((x, sy, x + tile_w, sy + tile_h + 44), radius=10, fill=BG_PANEL, outline=GOLD_DIM, width=2)
        paste_contained(page, draw, ART_DIR / fname, (x + 14, sy + 14, x + tile_w - 14, sy + tile_h - 6), GOLD_DIM)
        lw = draw.textlength(label, font=f_tile)
        draw.text((x + (tile_w - lw) / 2, sy + tile_h + 8), label, font=f_tile, fill=GOLD)

    # Core pledge panel
    draw.rounded_rectangle((140, 790, PAGE_W - 140, 1115), radius=12, fill=BG_PANEL, outline=GOLD_DIM, width=2)
    pledges = [
        "All Gameplay Cards Free from Day One: Zero playable cards, deck slots, rating boosts, or competitive perks are ever sold.",
        "Zero Lootboxes or Randomized Gacha: Every cosmetic uses transparent direct Omen Shard pricing or deterministic Season Pass milestones.",
        "Earned Through Play: Players earn Omen Shards in PvP (+50W/+20L), AI (+15W/+5L), Ranked Promotions (+100), and Tournament Runs (up to +250).",
        "Production-Aligned Architecture: Built directly on OMEN-STORE-001 (atomic idempotent ledger), OMEN-CARD-VARIANTS-001, and OMEN-TEXTLESS-VARIANTS-001.",
    ]
    py = 824
    for p in pledges:
        draw.ellipse((174, py + 9, 186, py + 21), fill=GOLD)
        py = draw_wrapped(draw, p, (204, py), f_meta, TEXT_MAIN, PAGE_W - 380, line_spacing=6) + 14

    draw_footer(draw, 1, total_pages)
    return page


def build_executive_matrix(total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_hdr = load_font(FONT_SERIF_BOLD, 42)
    f_sub = load_font(FONT_SANS_REG, 20)
    f_th = load_font(FONT_SANS_BOLD, 18)
    f_td = load_font(FONT_SANS_REG, 19)
    f_tdb = load_font(FONT_SANS_BOLD, 19)

    draw.text((72, 66), "EXECUTIVE OVERVIEW — 12 NON-P2W COSMETIC CATEGORIES", font=f_hdr, fill=GOLD)
    draw.text(
        (72, 118),
        "Complete cosmetics portfolio mapped by Omen Shard tier, Store vs. Season Pass fit, and engineering complexity.",
        font=f_sub,
        fill=TEXT_MUTED,
    )

    cols = [
        ("CATEGORY", 72, 390),
        ("SHARDS", 468, 130),
        ("CHANNEL", 604, 190),
        ("COMPLEXITY", 800, 155),
        ("PLAYER APPEAL & OMEN FIT", 961, 617),
    ]
    top_y = 172
    row_h = 74

    # Header bar
    draw.rounded_rectangle((72, top_y, PAGE_W - 72, top_y + 46), radius=6, fill=BG_ACCENT, outline=GOLD_DIM, width=1)
    for title, x, _ in cols:
        draw.text((x + 12, top_y + 13), title, font=f_th, fill=GOLD)

    y = top_y + 56
    for idx, row in enumerate(MATRIX_ROWS):
        bg = BG_PANEL if idx % 2 == 0 else (21, 20, 27)
        draw.rounded_rectangle((72, y, PAGE_W - 72, y + row_h - 6), radius=6, fill=bg, outline=(44, 40, 48), width=1)
        cat, shards, channel, comp, hook = row
        draw.text((cols[0][1] + 12, y + 22), cat, font=f_tdb, fill=TEXT_MAIN)
        draw.text((cols[1][1] + 12, y + 22), shards, font=f_tdb, fill=GOLD)
        draw.text((cols[2][1] + 12, y + 22), channel, font=f_td, fill=TEXT_MAIN)

        comp_col = EMERALD if comp == "Low" else (AMBER if "Med" in comp else CRIMSON)
        draw.text((cols[3][1] + 12, y + 22), comp, font=f_tdb, fill=comp_col)
        draw.text((cols[4][1] + 12, y + 22), hook, font=f_td, fill=TEXT_MUTED)
        y += row_h

    draw_footer(draw, 2, total_pages)
    return page


def build_showcase_page(spec: CosmeticShowcase, page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_badge = load_font(FONT_SANS_BOLD, 20)
    f_title = load_font(FONT_SERIF_BOLD, 44)
    f_sub = load_font(FONT_SERIF_ITAL, 25)
    f_sec = load_font(FONT_SANS_BOLD, 18)
    f_body = load_font(FONT_SANS_REG, 22)
    f_val = load_font(FONT_SANS_BOLD, 21)
    f_cap = load_font(FONT_MONO_REG, 14)

    # Left visual stage (760px wide box)
    stage_box = (78, 96, 838, 1086)
    draw.rounded_rectangle(stage_box, radius=12, fill=BG_PANEL, outline=DIVIDER, width=2)
    paste_contained(page, draw, ART_DIR / spec.filename, (104, 128, 812, 1012), GOLD)

    with Image.open(ART_DIR / spec.filename) as im:
        dims = f"{im.width}x{im.height}"
    cap = f"concepts/cosmetics_catalog/{spec.filename}  |  {dims} RGB PNG"
    cw = draw.textlength(cap, font=f_cap)
    draw.text((78 + (760 - cw) / 2, 1044), cap, font=f_cap, fill=TEXT_MUTED)

    # Right editorial details
    rx = 882
    rw = PAGE_W - rx - 76
    y = 96

    b_txt = f"COSMETIC CATEGORY {spec.number}  ·  ILLUSTRATED CONCEPT"
    bw = int(draw.textlength(b_txt, font=f_badge)) + 28
    draw.rounded_rectangle((rx, y, rx + bw, y + 38), radius=6, fill=BG_ACCENT, outline=GOLD, width=2)
    draw.text((rx + 14, y + 7), b_txt, font=f_badge, fill=GOLD)
    y += 54

    y = draw_wrapped(draw, spec.title, (rx, y), f_title, TEXT_MAIN, rw, line_spacing=6) + 6
    y = draw_wrapped(draw, spec.subtitle, (rx, y), f_sub, GOLD, rw, line_spacing=4) + 18
    draw.line((rx, y, rx + rw, y), fill=GOLD_DIM, width=2)
    y += 22

    # 3 compact KPI pills
    kpis = [
        ("OMEN SHARD TIER", spec.shard_tier, GOLD),
        ("STORE / PASS POSITIONING", spec.positioning, TEXT_MAIN),
        ("GODOT / SERVER COMPLEXITY", spec.complexity, EMERALD if spec.complexity == "Low" else (AMBER if "Med" in spec.complexity else CRIMSON)),
    ]
    for label, val, col in kpis:
        draw.rounded_rectangle((rx, y, rx + rw, y + 66), radius=8, fill=BG_PANEL, outline=DIVIDER, width=1)
        draw.text((rx + 16, y + 10), label, font=f_sec, fill=TEXT_MUTED)
        draw.text((rx + 16, y + 34), val, font=f_val, fill=col)
        y += 78

    y += 12
    sections = [
        ("PLAYER APPEAL & COLLECTOR VALUE", spec.player_appeal),
        ("GODOT CLIENT & SERVER IMPLEMENTATION", spec.implementation),
        ("FAIRNESS & ACCESSIBILITY SAFEGUARDS", spec.safeguards),
    ]
    for sec_title, text in sections:
        draw.text((rx, y), sec_title, font=f_sec, fill=GOLD)
        y += 28
        y = draw_wrapped(draw, text, (rx, y), f_body, TEXT_MAIN, rw, line_spacing=6) + 22

    draw_footer(draw, page_num, total_pages)
    return page


def build_additional_categories_page(page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_hdr = load_font(FONT_SERIF_BOLD, 42)
    f_sub = load_font(FONT_SANS_REG, 20)
    f_ctitle = load_font(FONT_SERIF_BOLD, 30)
    f_meta = load_font(FONT_SANS_BOLD, 17)
    f_body = load_font(FONT_SANS_REG, 21)
    f_tag = load_font(FONT_SANS_BOLD, 16)

    draw.text((72, 66), "ADDITIONAL AUDIO, VFX & IDENTITY CATEGORIES", font=f_hdr, fill=GOLD)
    draw.text(
        (72, 118),
        "Completing the 12-category non-P2W portfolio with sleeves, combat trails, profile titles, and client-side audio packs.",
        font=f_sub,
        fill=TEXT_MUTED,
    )
    draw.line((72, 154, PAGE_W - 72, 154), fill=DIVIDER, width=2)

    card_w = 736
    card_h = 460
    gap_x, gap_y = 34, 34
    start_x, start_y = 72, 182

    for idx, (title, meta, appeal, impl, tag) in enumerate(NON_VISUAL_CARDS):
        r, c = divmod(idx, 2)
        x = start_x + c * (card_w + gap_x)
        y = start_y + r * (card_h + gap_y)
        draw.rounded_rectangle((x, y, x + card_w, y + card_h), radius=12, fill=BG_PANEL, outline=GOLD_DIM, width=2)
        draw.rectangle((x, y, x + 8, y + card_h), fill=GOLD)

        # Status tag top-right
        tw = int(draw.textlength(tag, font=f_tag)) + 24
        draw.rounded_rectangle((x + card_w - tw - 22, y + 22, x + card_w - 22, y + 52), radius=6, fill=BG_ACCENT, outline=GOLD, width=1)
        draw.text((x + card_w - tw - 10, y + 28), tag, font=f_tag, fill=GOLD)

        cy = y + 24
        cy = draw_wrapped(draw, title, (x + 28, cy), f_ctitle, TEXT_MAIN, card_w - tw - 66, line_spacing=5) + 10
        draw.text((x + 28, cy), meta, font=f_meta, fill=GOLD)
        cy += 34
        draw.line((x + 28, cy, x + card_w - 28, cy), fill=DIVIDER, width=1)
        cy += 20

        draw.text((x + 28, cy), "PLAYER APPEAL", font=f_meta, fill=TEXT_MUTED)
        cy += 26
        cy = draw_wrapped(draw, appeal, (x + 28, cy), f_body, TEXT_MAIN, card_w - 56, line_spacing=6) + 22

        draw.text((x + 28, cy), "IMPLEMENTATION & SAFEGUARDS", font=f_meta, fill=TEXT_MUTED)
        cy += 26
        draw_wrapped(draw, impl, (x + 28, cy), f_body, TEXT_MAIN, card_w - 56, line_spacing=6)

    draw_footer(draw, page_num, total_pages)
    return page


def build_economy_roadmap_page(page_num: int, total_pages: int) -> Image.Image:
    page, draw = new_page()
    f_hdr = load_font(FONT_SERIF_BOLD, 42)
    f_sub = load_font(FONT_SANS_REG, 20)
    f_sec = load_font(FONT_SERIF_BOLD, 28)
    f_body = load_font(FONT_SANS_REG, 21)
    f_bold = load_font(FONT_SANS_BOLD, 20)

    draw.text((72, 66), "OMEN SHARD ECONOMY & PHASED ROLLOUT ROADMAP", font=f_hdr, fill=GOLD)
    draw.text(
        (72, 118),
        "Transparent player-friendly earn rates paired with a low-risk, incremental engineering roadmap.",
        font=f_sub,
        fill=TEXT_MUTED,
    )
    draw.line((72, 154, PAGE_W - 72, 154), fill=DIVIDER, width=2)

    # Left panel: Earn rates & Pricing discipline
    lx, ly, lw, lh = 72, 184, 730, 955
    draw.rounded_rectangle((lx, ly, lx + lw, ly + lh), radius=12, fill=BG_PANEL, outline=GOLD_DIM, width=2)
    draw.text((lx + 28, ly + 26), "Deterministic Omen Shard Earn Rates", font=f_sec, fill=GOLD)

    earn_items = [
        ("PvP Constructed / Draft (Bo1 or Bo3)", "+50 Shards (Win)  /  +20 Shards (Loss)"),
        ("AI Practice Match", "+15 Shards (Win)  /  +5 Shards (Loss)"),
        ("Ranked Tier Promotion", "+100 Shards per promotion"),
        ("Tournament Run (7-Win Trophy)", "+250 Shards (+25/win eliminated)"),
        ("Tutorial & Spectator Matches", "0 Shards (anti-farming guard)"),
    ]
    ey = ly + 78
    for label, rate in earn_items:
        draw.rounded_rectangle((lx + 28, ey, lx + lw - 28, ey + 68), radius=8, fill=BG_ACCENT, outline=DIVIDER, width=1)
        draw.text((lx + 44, ey + 10), label, font=f_bold, fill=TEXT_MAIN)
        draw.text((lx + 44, ey + 38), rate, font=f_body, fill=GOLD)
        ey += 80

    ey += 20
    draw.text((lx + 28, ey), "Store vs. Season Pass Principles", font=f_sec, fill=GOLD)
    ey += 44
    principles = [
        "No FOMO Power Creep: Cosmetics rotate transparently; gameplay cards are never gated behind passes or Shards.",
        "Accessible Entry Tier (150-300 Shards): Card backs, profile banners, titles, and emotes unlockable in ~4-6 PvP wins.",
        "Aspirational Flagships (450-750 Shards): Playmats, 3D parallax bundles, desk relics, and lethal finishers reward sustained play or direct support.",
        "Zero Duplication Waste: Server atomic idempotent ledger (ProfileRepository.commitCosmeticPurchase) blocks duplicate charges.",
    ]
    for pr in principles:
        draw.ellipse((lx + 32, ey + 9, lx + 44, ey + 21), fill=GOLD)
        ey = draw_wrapped(draw, pr, (lx + 58, ey), f_body, TEXT_MAIN, lw - 86, line_spacing=5) + 14

    # Right panel: 3-Phase Engineering Roadmap
    rx, ry, rw, rh = 838, 184, 740, 955
    draw.rounded_rectangle((rx, ry, rx + rw, ry + rh), radius=12, fill=BG_PANEL, outline=GOLD_DIM, width=2)
    draw.text((rx + 28, ry + 26), "Phased Engineering Implementation Plan", font=f_sec, fill=GOLD)

    phases = [
        (
            "PHASE 1 — LIVE & LOW-EFFORT EXPANSIONS (READY NOW)",
            EMERALD,
            "• Already Live: Alt-art cards, 4 WebGL2 foils, Textless frames, 3D parallax, Dark Low Fantasy themes, Card Backs, and Emotes.\n• Quick Wins: Custom Deck Boxes, Profile Banners & Titles, and Sculpted Avatar Frames (additive PlayerProfileRecord fields + PNG overlays).",
        ),
        (
            "PHASE 2 — HIGH-IMPACT TABLETOP & AUDIO (NEXT WAVE)",
            AMBER,
            "• Custom Battlefield Playmats / Boards (MatchScene backdrop swap + low-contrast playfield validation).\n• Set-Specific Collector Booster Wrappers for Draft & 6-Pack Sealed openings.\n• Client-Side Ambient Music & Announcer Audio Packs via AudioManager buses.",
        ),
        (
            "PHASE 3 — PREMIUM VFX & INTERACTIVE RELICS",
            GOLD,
            "• Custom Attack, Study & Shrapnel Damage Trail VFX with strict 250ms competitive animation budget.\n• Lethal & Alternate-Victory Finisher VFX sequences synced via GameEndP.\n• Battlefield Desk Relics / Board Pets in safe non-interactive board corners with full Reduced-Motion fallbacks.",
        ),
    ]
    py = ry + 84
    for p_title, col, p_body in phases:
        draw.rounded_rectangle((rx + 28, py, rx + rw - 28, py + 264), radius=10, fill=BG_ACCENT, outline=DIVIDER, width=1)
        draw.rectangle((rx + 28, py, rx + 36, py + 264), fill=col)
        draw.text((rx + 52, py + 18), p_title, font=f_bold, fill=col)
        ty = py + 54
        for bullet in p_body.split("\n"):
            ty = draw_wrapped(draw, bullet, (rx + 52, ty), f_body, TEXT_MAIN, rw - 104, line_spacing=6) + 10
        py += 284

    draw_footer(draw, page_num, total_pages)
    return page


def build_pdf(out_path: Path, preview_dir: Path | None = None) -> int:
    total_pages = 2 + len(SHOWCASES) + 2  # Cover + Matrix + 8 Showcases + 4-Cat Spread + Economy/Roadmap
    pages: list[Image.Image] = [
        build_cover(total_pages),
        build_executive_matrix(total_pages),
    ]
    for idx, spec in enumerate(SHOWCASES, start=3):
        pages.append(build_showcase_page(spec, idx, total_pages))
    pages.append(build_additional_categories_page(len(pages) + 1, total_pages))
    pages.append(build_economy_roadmap_page(len(pages) + 1, total_pages))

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
        for pno in (1, 2, 3, 11, 12):
            if pno <= len(pages):
                pages[pno - 1].save(preview_dir / f"cosmetics_page_{pno:02d}.png", format="PNG")

    return len(pages)


def main(argv: Iterable[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build OMEN Purchasable Cosmetics Catalog PDF.")
    parser.add_argument("--output", type=Path, default=OUT_PDF, help="Destination PDF path.")
    parser.add_argument("--preview-dir", type=Path, default=None, help="Optional directory for sample PNG previews.")
    args = parser.parse_args(list(argv) if argv is not None else None)

    count = build_pdf(args.output, args.preview_dir)
    size_mb = args.output.stat().st_size / (1024 * 1024)
    print(f"Generated {args.output} ({count} pages, {size_mb:.2f} MB @ {int(DPI)} DPI)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
