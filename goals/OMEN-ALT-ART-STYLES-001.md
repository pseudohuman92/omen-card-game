# Goal: OMEN-ALT-ART-STYLES-001 — Alternate Card Art Style Lookbook (Generated Examples & PDF)

- **Goal ID:** `OMEN-ALT-ART-STYLES-001`
- **Status:** `Approved / Queued (Wave 12D — Art Direction Lookbook)` (requested & approved by user 2026-12-12)
- **Priority:** `P2`
- **Branch:** `work/omen-alt-art-styles-001`
- **Dependencies:** `OMEN-ART-005` (done), `OMEN-TEXTLESS-VARIANTS-001` (done), `OMEN-LORE-007`
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` required for 12–15 showcase style examples)
- **Declared Write Prefixes:**
  - `Guides/docs/ALTERNATE_CARD_ART_STYLE_CATALOG.md`
  - `Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf`
  - `Guides/README.md`
  - `Card Art/concepts/alt_art_styles/`
  - `Scripts/build_alt_art_styles_pdf.py`
  - `goals/OMEN-ALT-ART-STYLES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/README.md` or `Card Art/concepts/`.

## Scope & Standing Invariants

Produce an authoritative, visually rich **Alternate Card Art Style Lookbook** with generated showcase illustrations and a committed PDF reference for future cosmetic alt-art drops and booster themes:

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
3. **Generate & Commit Print-Ready PDF Lookbook (`Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf`):**
   - Author a reproducible Python builder (`Scripts/build_alt_art_styles_pdf.py`) that renders `Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf` with a Dark Low Fantasy cover page, side-by-side contact-sheet index showcasing the full spectrum of styles, and dedicated high-res spreads per style (artwork + palette swatches + faction fit + shader pairing + prompt recipe).
   - Inspect rendered PDF pages locally to verify crisp typography, margins, and image fidelity.
   - Add companion `Guides/docs/ALTERNATE_CARD_ART_STYLE_CATALOG.md` and link it in `Guides/README.md` so `Scripts/test_docs_coherence.py` passes cleanly.

## Acceptance Criteria

- [ ] 16–18 maximally distinct, high-variance alternate card art styles across diverse mediums/eras defined with visual guidelines, faction fit, shader pairings, and prompt recipes in `Guides/docs/ALTERNATE_CARD_ART_STYLE_CATALOG.md`.
- [ ] 16–18 generated `750×1050` (`5:7`) example artworks visually inspected via `view_file` (confirming dramatic visual variety across every style) and stored cleanly in `Card Art/concepts/alt_art_styles/`.
- [ ] Reproducible `Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf` generated, visually verified, committed to the repository, and indexed in `Guides/README.md`; `Scripts/artwork_audit.py --strict` and `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` pass.
