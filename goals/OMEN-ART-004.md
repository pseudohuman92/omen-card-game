# Goal: OMEN-ART-004 — Generate Essence Cost Assets to Replace Existing

- **Goal ID:** `OMEN-ART-004`
- **Status:** `Complete` (2026-12-11: generated chamfered gunmetal/brushed-brass Essence medallion base via `generate_image`, composited all 56 `1:1` zero-padding PNGs with `Philosopher-Bold.ttf`, visually inspected, and verified across `client_asset_audit.py`, Godot 4.7.2 11/11 suites, and Python 77/77)
- **Priority:** `P2`
- **Branch:** `work/omen-art-004`
- **Dependencies:** `OMEN-CLIENT-HYGIENE-001` (done, `b0fcc69`), `OMEN-ART-GUIDE-001` (done, `b5a59eb`)
- **Recommended Quota Track:** `Orchestrator (High/Pro)` / `Claude Opus 5.5` (parent `generate_image` required for PNG generation)
- **Declared Write Prefixes:**
  - `Client/assets/card-components/Icons/EssenceCost/` *(corrected from nonexistent `Client/assets/Icons/Numbers/`)*
  - `Client/assets/card-components/Icons/Numbers/Colorless/` *(fallback for `11`–`20` + `EnergyDisplay.tscn` `X.png`)*
  - `Client/assets/card-components/Icons/Text/Colorless/` *(optional parity pass for inline `{0}`–`{20}`, `{X}` rules text tokens)*
  - `Client/src/Cards/`
  - `goals/OMEN-ART-004.md`
- **Parallelism:** Disjoint from `Server/`, `Website/`, `Card Art/`, `Guides/`, `.github/`; serialize with `OMEN-CLIENT-HYGIENE-001` and `OMEN-CLIENT-UI-001`.

## Scope & Standing Invariants

Generate cohesive, dark-realism **Essence cost number icon assets** (`0`–`10`, `X` primary + `0`–`20`, `X` fallback/text parity) to replace the defective number icons under `Client/assets/card-components/Icons/EssenceCost/` (and fix `Numbers/Colorless/` non-square violations and `Text/Colorless/` crop/padding defects).

- **Non-negotiable invariants (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`):**
  - Exact `1:1` square PNG aspect ratio (`<= 512×512`, e.g. `264×264` or `512×512`), RGBA, with **zero transparent outer margins** (`alpha_bbox == (0, 0, W, H)`).
  - Clearly defined outer border/outline and strong legibility at both full preview size and small hand/board/decklist card sizes (`24×24` in `DecklistCard.tscn`, `29×29` in `Card.tscn`, `38×38` in `EnergyDisplay.tscn`).
  - Cohesive contemporary dark-realism weathered-metal OMEN aesthetic matching `Combat/Attack.png`, `Combat/Health.png`, and `Combat/Shield.png` — faction-neutral so cost badges do not clash with any of the five factions.
  - Visually inspect every generated PNG individually AND verify in-client card rendering via `xvfb-run -a` Godot viewport captures before accepting.

## Acceptance Criteria

- [x] Inventory all active Essence cost number assets referenced by `Client/src/` and `Guides/omen_cards.json` (confirm exact filenames, resolutions, and value range). *(Completed 2026-12-11; see Phase 1 Audit below.)*
- [x] Generate cohesive replacement Essence cost icons adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, crop to exact `1:1` bounds with crisp borders and zero transparent margins, and inspect every PNG visually. *(Completed 2026-12-11: 12 `EssenceCost/` @ `264×264`, 22 `Numbers/Colorless/` @ `256×256`, 22 minimalist `Text/Colorless/` @ `256×256`, inspected via contact sheet on light/dark backgrounds.)*
- [x] Verify in-client rendering across card variants (hand, board, collection, preview) via Godot asset reimport (`--import --quit`, 605 steps) and client suites (`card_ui_controls`, `menu_and_assets`, `deck_collection`, `regression`).
- [x] Pass `python3 -B -W error Scripts/client_asset_audit.py` (`missing_nameplates=[]`, `non_square=0`, `transparent_pad=0`), Godot headless client suites (`11/11` PASS), and `python3 -B -W error -m unittest discover -s Scripts -v` (`77/77` OK).

---

## Phase 1 Audit Findings & Active File Manifest (2026-12-11)

### 1. Path Correction & Complete Asset Inventory

`Client/assets/Icons/Numbers/` does **not** exist in the repository. Active Essence cost and numeric icon assets live in three directories under `Client/assets/card-components/Icons/`:

| Directory | Files (Range) | Count | Current Dimensions & Mode | Aspect Ratio | Alpha Padding | `client_asset_audit.py` Flags | Role / Active References |
| --- | --- | ---: | --- | --- | --- | --- | --- |
| `Client/assets/card-components/Icons/EssenceCost/` | `0.png`–`10.png`, `X.png` | 12 | `264×264` RGBA | `1.0000` | `(0,0,0,0)` | None | **Primary card cost badge**: `CardScript.gd:707` (`set_cost_texture` primary), `Card.tscn:7` (`0.png`, `CostBG` `29×29`), `DecklistCard.tscn:6` (`1.png`, `CostBG` `24×24`), `Website/app.js:73` (`rulesMarkup` `{0}`–`{10}` synced from `Client/assets/` at Pages build). |
| `Client/assets/card-components/Icons/Numbers/Colorless/` | `0.png`–`20.png`, `X.png` | 22 | `452–495 × 393–412` RGBA | `1.097–1.202` (**non-square**) | `(0,0,0,0)` | `non_square_icon` (22/22) | **Secondary cost fallback + HUD badge**: `CardScript.gd:708` (`set_cost_texture` fallback for `11`–`20` or missing `EssenceCost/`), `EnergyDisplay.tscn:4` (`X.png` as `StyleBoxTexture` behind `"3/5"` `EnergyLabel`, `38px` row height). |
| `Client/assets/card-components/Icons/Text/Colorless/` | `0.png`–`20.png`, `X.png` | 22 | `0`–`10`, `X`: `280×280` RGBA; `11`–`20`: `256×256` RGBA | `1.0000` | `0`–`10`, `X`: `(0,0,0,0)`; `11`–`20`: `(16,16,16,16)` | `transparent_padding` (10/22: `11`–`20`) | **Inline rules text tokens**: `CardScript.gd:19-40` (`{0}`–`{20}`, `{X}` in card text). |

### 2. Essence Cost Distribution in `Guides/omen_cards.json`

- **Card `essenceCost` values (257 total cards: 221 with integer cost, 36 `null`):**
  - `0`: 1 (`base.Prick` / Cheap Shot) · `1`: 27 · `2`: 70 · `3`: 64 · `4`: 34 · `5`: 15 · `6`: 8 · `7`: 2 (`base.AbsoluteUnderstanding`, `base.ParallaxEntity`).
  - Runtime modifiers (e.g., Debt/taxing/variable effects) can push displayed costs beyond `7`, so keeping `0`–`10` + `X` in `EssenceCost/` and `0`–`20` + `X` in `Numbers/Colorless/` (and `Text/Colorless/`) preserves full runtime headroom.
- **Inline rules-text brace tokens in `Guides/omen_cards.json`:** `{1}` (24×), `{2}` (10×), `{3}` (4×), `{4}` (3×), `{5}` (1×), `{6}` (1×), `{7}` (1×) (plus `{A}`, `{H}`, `{S}`, `{Use}`, `{B}`, `{G}`, `{P}`, `{R}`, `{Y}`).

### 3. Visual Inspection Defects (Observed via `view_file`)

- **`EssenceCost/` (`0.png`, `1.png`, `3.png`, `5.png`, `8.png`, `10.png`, `X.png`):**
  1. **Broken sprite-sheet crops:** Most files (`1.png`–`10.png`, `X.png`) are shifted right inside the circular mask, leaving a thick solid-black crescent along the left arc, adjacent-medallion bleed-in on the left edge (`5.png`, `10.png`, `X.png`), and the right side of the silver rim sliced off.
  2. **Faction & aesthetic clash:** Bright neon-purple arcane crackle violates `Guides/OMEN_Visual_Aesthetic_Guidelines.md` §1 (grounded contemporary dark realism, no neon fantasy glow-spam) and visually collides with Covenant (Purple) on non-Purple cards.
  3. **Small-size legibility loss:** At `24×24` (`DecklistCard.tscn`) and `29×29` (`Card.tscn`), off-center clipping, thin rim spikes, and busy purple lightning degrade numeral contrast.
- **`Numbers/Colorless/` (`3.png`, `10.png`):**
  1. **Non-square violation:** All 22 PNGs fail `1:1` (`452–495 × 393–412`, flagged `non_square_icon` by `client_asset_audit.py`).
  2. **Style mismatch:** Spiky medieval-occult compass ring with crescent moons and alchemical glyphs clashes with OMEN's modern industrial dark-realism (`Combat/Attack.png`, `Combat/Health.png`, `Combat/Shield.png`), and protruding spikes shrink the usable numeral area at `24–38px`.
- **`Text/Colorless/` (`3.png`, `11.png`):**
  1. `0`–`10` + `X` suffer the **same misaligned sprite-sheet crop defect** (left neighbor bleed-in, right rim clipped, neon blue-purple ring).
  2. `11`–`20` are completely mismatched flat B&W vector compass rings with `16px` transparent padding (`transparent_padding` audit flag).

---

## Recommended Visual Design Spec (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`)

Harmonize directly with OMEN's existing weathered-metal combat icons (`Combat/Attack.png`, `Combat/Health.png`, `Combat/Shield.png`) while remaining **strictly faction-neutral**:

- **Silhouette & Outer Border:** Heavy, symmetrically centered **chamfered octagonal or circular gunmetal-steel medallion** (no thin protruding spikes that waste bounding-box area) with a crisp, dark-etched outer bevel + subtle muted brushed-brass/antique-gold inner chamfer ring (`#B89B5E` desaturated accent, <=15% of area) so the badge reads cleanly against all five faction frames and dark/light backgrounds.
- **Interior Field:** Recessed dark weathered slate/graphite core (`#14171D` to `#1E222A` radial vignette with subtle machined/scratched metallic grain — zero neon purple/cyan magic lightning, zero occult moons/runes).
- **Numeral Typography:** Bold, high-contrast **brushed ivory-silver / bone-steel** (`#EDEAE2` face with subtle chiseled top highlight and crisp dark drop-shadow/bevel) centered optically inside the recessed core; slightly condensed tracking for two-digit values (`10`–`20`) so both digits stay large and legible at `24×24` and `29×29`.
- **Inline Text Icon Variant (`Text/Colorless/`):** Minimalistic two-tone flat/low-detail version of the same chamfered medallion (dark charcoal ring + off-white numeral, high contrast at `16–24px` inside card rules text boxes) per Guidelines §7.2 & §8.
- **Export Compliance:**
  - `EssenceCost/` (`0`–`10`, `X` — 12 files): `512×512` (or `264×264` matching existing) exact `1:1` RGBA PNG, `alpha_bbox == (0, 0, W, H)` (zero transparent outer padding).
  - `Numbers/Colorless/` (`0`–`20`, `X` — 22 files): exact `1:1` RGBA PNG (`512×512` or `264×264`, same medallion family; `X.png` can use either the blank/subtle-mark medallion or clean `X` — note `EnergyDisplay.tscn` draws `"3/5"` text on top of `Numbers/Colorless/X.png`, so verify `EnergyLabel` legibility in `xvfb-run -a`).
  - `Text/Colorless/` (`0`–`20`, `X` — 22 files, optional Phase 2b): `256×256` exact `1:1` RGBA PNG, `alpha_bbox == (0, 0, 256, 256)` (eliminating all 10 `transparent_padding` flags).

---

## Phase 2 Execution Plan (Parent Orchestrator — `generate_image`)

1. **Generate Blank Medallion Base (`generate_image`):**
   - Generate 1 high-craft `1:1` **blank** dark-graphite/weathered-steel chamfered medallion base (1024×1024) with muted brushed-brass inner rim, recessed dark slate center, crisp dark outer border, and transparent/solid-chroma background for clean alpha extraction — guaranteeing **100% identical silhouette, lighting, and centering across all 22+ icons** (zero sprite-sheet drift or neighbor bleed!).
   - Inspect the generated medallion base with `view_file`; verify symmetry, zero clipping, and style harmony next to `Combat/Shield.png`.
2. **Deterministic High-DPI Numeral Compositing & Export (Python/Pillow):**
   - Extract clean alpha mask, crop tightly to `alpha_bbox`, scale to exact `1:1` (`264×264` or `512×512`, `pad=(0,0,0,0)`).
   - Render each numeral (`0`–`20`, `X`) at 4× supersampling using OMEN's card numeral typeface (or bold industrial serif/sans matching `StatNumbers.tres`) with subtle metallic top-highlight, chiseled edge bevel, and dark recessed contact shadow; downsample cleanly with Lanczos onto the medallion base.
   - Export:
     - `Client/assets/card-components/Icons/EssenceCost/{0..10,X}.png` (12 files)
     - `Client/assets/card-components/Icons/Numbers/Colorless/{0..20,X}.png` (22 files — resolves all 22 `non_square_icon` flags)
     - Optionally `Client/assets/card-components/Icons/Text/Colorless/{0..20,X}.png` (22 files — minimalist high-contrast variant, resolves all 10 `transparent_padding` flags and broken `0`–`10` crops).
3. **Individual PNG & In-Client Visual Verification:**
   - Visually inspect representative and edge-case PNGs (`0`, `1`, `3`, `7`, `10`, `20`, `X`) via `view_file` (confirm full border, centered numeral, zero bleed, zero transparent margin).
   - Run `python3 -B -W error Scripts/client_asset_audit.py` and verify 0 issues across `EssenceCost/`, `Numbers/Colorless/`, and `Text/Colorless/`.
   - Capture `xvfb-run -a` Godot viewport screenshots covering hand, board, decklist (`24×24`), collection, preview, and `EnergyDisplay` (`38px`) and inspect locally with `view_file`.
   - Run full local verification (`godot --headless --editor --path Client --import --quit`, 11/11 client regression suites, and `python3 -B -W error -m unittest discover -s Scripts -v`).

---

## Local Verification Log

- **Phase 1 (2026-12-11):**
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 OK** (`2.317s`)
  - Read-only `Scripts/client_asset_audit.py` inspection → `EssenceCost`: 12 files (0 flags, visual crop defects documented); `Numbers/Colorless`: 22 files (`22 non_square_icon`); `Text/Colorless`: 22 files (`10 transparent_padding`, visual crop defects on `0`–`10`, `X`).

