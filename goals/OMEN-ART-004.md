# Goal: OMEN-ART-004 — Generate Essence Cost Assets to Replace Existing

- **Goal ID:** `OMEN-ART-004`
- **Status:** `Planned` (registered by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-art-004`
- **Dependencies:** `OMEN-CLIENT-HYGIENE-001` (done, `b0fcc69`), `OMEN-ART-GUIDE-001` (distinct faction visual identities)
- **Recommended Quota Track:** `Orchestrator (High/Pro)` / `Claude Opus 5.5` (parent `generate_image` required for PNG generation)
- **Declared Write Prefixes:**
  - `Client/assets/Icons/Numbers/`
  - `Client/src/Cards/`
  - `goals/OMEN-ART-004.md`
- **Parallelism:** Disjoint from `Server/`, `Website/`, `Card Art/`, `Guides/`, `.github/`; serialize with `OMEN-CLIENT-HYGIENE-001` and `OMEN-CLIENT-UI-001`.

## Scope & Standing Invariants

Generate cohesive, dark-realism **Essence cost number icon assets** (`0`–`10`+, `X`, and any active cost badges referenced by `Client/src/` and `Guides/omen_cards.json`) to replace the existing number icons under `Client/assets/Icons/Numbers/`.

- **Non-negotiable invariants (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`):**
  - Exact `1:1` square PNG aspect ratio matching existing canvas dimensions/padding, with zero unused transparent outer margins.
  - Clearly defined outer border/outline and strong legibility at both full preview size and small hand/board card sizes.
  - Cohesive contemporary dark-fantasy metallic/stone/amber-accented OMEN aesthetic (matching card frames and keyword/faction icons).
  - Visually inspect every generated PNG individually AND verify in-client card rendering via `xvfb-run -a` Godot viewport captures before accepting.

## Acceptance Criteria

- [ ] Inventory all active Essence cost number assets referenced by `Client/src/` and `Guides/omen_cards.json` (confirm exact filenames, resolutions, and value range).
- [ ] Generate cohesive replacement Essence cost icons adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, crop to exact `1:1` bounds with crisp borders and zero transparent margins, and inspect every PNG visually.
- [ ] Verify in-client rendering across card variants (hand, board, collection, preview) via `xvfb-run -a` Godot viewport captures inspected locally.
- [ ] Pass `python3 -B -W error Scripts/client_asset_audit.py`, Godot headless + `xvfb-run -a` client suites (11/11), and `python3 -B -W error -m unittest discover -s Scripts -v`.
