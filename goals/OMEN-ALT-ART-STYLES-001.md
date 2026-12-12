# Goal: OMEN-ALT-ART-STYLES-001 — Alternate Card Art Styles & Purchasable Cosmetics Lookbooks (Examples & PDFs)

- **Goal ID:** `OMEN-ALT-ART-STYLES-001`
- **Status:** `Ready for Merge (Verified Locally 2026-12-12)`
- **Priority:** `P2`
- **Branch:** `work/omen-alt-art-styles-001`
- **Dependencies:** `OMEN-ART-005` (done), `OMEN-TEXTLESS-VARIANTS-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` required for showcase examples)
- **Declared Write Prefixes:**
  - `Guides/docs/ALTERNATE_CARD_ART_STYLE_CATALOG.md`
  - `Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf`
  - `Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf`
  - `Guides/README.md`
  - `Scripts/README.md`
  - `Card Art/concepts/alt_art_styles/`
  - `Card Art/concepts/cosmetics_catalog/`
  - `Scripts/build_alt_art_styles_pdf.py`
  - `Scripts/build_cosmetics_catalog_pdf.py`
  - `goals/OMEN-ALT-ART-STYLES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/README.md`, `Scripts/README.md`, or `Card Art/concepts/`.

## Scope & Standing Invariants

Produce two authoritative, visually rich, print-ready PDF lookbooks with generated showcase illustrations for future cosmetic drops and store expansion (strictly **cosmetics-only**, zero pay-to-win):

1. **Curate 16–18 Maximally Distinct, High-Variance Alternate Art Styles:**
   - Deliberately maximize visual range across wildly different artistic mediums, eras, cultural traditions, and graphic languages — **never** repeating minor variations of the same painterly style. Span radically different treatments such as:
     - *Medieval Woodcut & Copperplate Etching*
     - *Cathedral Stained Glass Mosaic*
     - *Architectural / Military Technical Blueprint Schematic*
     - *Minimalist Swiss / Bauhaus Flat Vector Graphic*
     - *Sumi-e Ink & Single-Accent Wash (East Asian Brushwork)*
     - *Art Nouveau Gilded Lithograph Poster*
     - *Constructivist / Risograph Halftone Propaganda Print*
     - *1-Bit Dithered / Retro Pixel-Art CRT*
     - *Layered Paper-Cut Shadowbox Diorama*
     - *Gilded Illuminated Manuscript (Gold Leaf & Vellum)*
     - *High-Contrast Noir Comic / Inked Graphic Novel*
     - *19th-Century Botanical & Anatomical Scientific Plate*
     - *Surrealist Double-Exposure / Silver-Gelatin Darkroom Collage*
     - *Byzantine Gold-Leaf & Tempera Icon*
     - *Carved Bas-Relief / Weathered Stone & Bronze Sculpture*
     - *Bleed Watercolor & Splatter Ink*
     - *Op-Art / Sacred-Geometry Kinetic Linework*
     - *Heavy Palette-Knife Expressionist Impasto*
   - For each style, define its visual grammar, best-fit factions/card types, recommended foil/textless/parallax pairing (`OMEN-CARD-VARIANTS-001` / `OMEN-TEXTLESS-VARIANTS-001`), and repeatable prompt guidelines.
2. **Generate & Inspect 16–18 Showcase Example Artworks (`Card Art/concepts/alt_art_styles/`):**
   - Generate one `5:7` (`750×1050` RGB PNG) showcase illustration per style via `generate_image`, re-interpreting recognizable OMEN cards across all 5 factions so each style looks unmistakably different at a glance (including when viewed side-by-side on the contact sheet).
   - Visually inspect every generated image via `view_file` (zero text artifacts, zero watermarks, crisp 5:7 framing, verifying genuine stylistic separation between every pair of styles) and verify `Scripts/artwork_audit.py --strict` remains clean.
3. **Generate & Commit Alternate Card Art Styles PDF (`Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf`):**
   - Author a reproducible Python builder (`Scripts/build_alt_art_styles_pdf.py`) that renders `Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf` with a Dark Low Fantasy cover page, side-by-side contact-sheet index showcasing the full spectrum of styles, and dedicated high-res spreads per style (artwork + palette swatches + faction fit + shader pairing + prompt recipe).
   - Inspect rendered PDF pages locally to verify crisp typography, margins, and image fidelity.
   - Add companion `Guides/docs/ALTERNATE_CARD_ART_STYLE_CATALOG.md` and link it in `Guides/README.md` so `Scripts/test_docs_coherence.py` passes cleanly.
4. **Purchasable Cosmetics Suggestion PDF with Generated Examples (`Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf`):**
   - Design a comprehensive catalog of **10–12 distinct strictly non-P2W purchasable cosmetic categories** tailored to OMEN (e.g., *Custom Battlefield Playmats / Boards*, *Animated & Faction Card Backs / Sleeves*, *Custom Deck Boxes*, *Avatar Portraits & Sculpted Avatar Frames*, *Emote & Animated Sticker Packs*, *Lethal / Victory Finisher VFX*, *Custom Attack, Study & Damage Trail VFX*, *Card Borders, Textless Frames & Foil/3D Parallax Shaders*, *Profile Banners, Titles & Rank Flair*, *Ambient Music & Announcer/Audio Packs*, *Set-Specific Collector Booster Wrappers*, *Custom Board Pets / Desk Relics*).
   - Generate & visually inspect bespoke showcase example illustrations (`Card Art/concepts/cosmetics_catalog/`) for key visual categories (playmat, sculpted avatar frame, deck box, battlefield desk relic, lethal finisher, emote pack, booster wrapper, custom card frame) and render a dedicated print-ready PDF (`Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf` via `Scripts/build_cosmetics_catalog_pdf.py`) detailing each category's player appeal, Omen Shard / Store tier positioning, Battle Pass vs. direct Store fit, and Godot/Server implementation complexity, indexed in `Guides/README.md`.

## Acceptance Criteria

- [x] 16–18 maximally distinct, high-variance alternate card art styles across diverse mediums/eras defined with visual guidelines, faction fit, shader pairings, and prompt recipes in `Guides/docs/ALTERNATE_CARD_ART_STYLE_CATALOG.md` (18 styles + 12 non-P2W cosmetic categories documented).
- [x] 16–18 generated `750×1050` (`5:7`) alt-art style examples (`Card Art/concepts/alt_art_styles/`, 18 RGB PNGs) and purchasable cosmetic category concept examples (`Card Art/concepts/cosmetics_catalog/`, 8 RGB PNGs) visually inspected via `view_file`.
- [x] Both reproducible PDFs (`Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf` [20 pages, 6.03 MB @ 150 DPI] and `Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf` [12 pages, 2.66 MB @ 150 DPI]) generated, visually verified, committed to the repository, and indexed in `Guides/README.md` (with builders indexed in `Scripts/README.md`); `Scripts/artwork_audit.py --strict` and `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` pass.

## Local Verification (2026-12-12)

- `python3 Scripts/build_alt_art_styles_pdf.py --preview-dir /tmp/pdf_previews` -> PASS (20 pages, 6.03 MB @ 150 DPI; sample pages inspected via `view_file`).
- `python3 Scripts/build_cosmetics_catalog_pdf.py --preview-dir /tmp/pdf_previews` -> PASS (12 pages, 2.66 MB @ 150 DPI; sample pages inspected via `view_file`).
- `python3 Scripts/artwork_audit.py --strict` -> PASS (exit 0; 272/272 cards + 5/5 variants clean, 0 missing/orphaned/duplicates).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` -> `PASS | suite=python(test_*.py) | tests=107 | failures=0 | errors=0 | skipped=1 | elapsed=4.6s`.
