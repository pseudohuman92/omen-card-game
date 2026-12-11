# Goal: OMEN-CLIENT-HYGIENE-001 — Client Asset Bloat, Orphan `.tmp`/Fixture Cleanup & `Action` Nameplate

- **Goal ID:** `OMEN-CLIENT-HYGIENE-001`
- **Status:** `Ready for Merge Approval` (Wave 3B; all criteria verified locally; deployment trigger `Client/assets/**` touched)
- **Priority:** `P2`
- **Branch:** `work/omen-client-hygiene-001`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Client/src/`
  - `Client/assets/`
  - `Client/project.godot`
  - `Client/export_presets.cfg`
  - `Client/addons/protobuf/test/`
  - `goals/OMEN-CLIENT-HYGIENE-001.md`
- **Conflicts With (Serialize):** `OMEN-CLIENT-UI-001`, `OMEN-CLIENT-UX-001`, `OMEN-MOBILE-EXPORT-001`. Disjoint from `Server/`, `Website/`, `Guides/`, `.github/`.
- **Deployment Trigger:** Touches `Client/assets/**` (`pages.yml` trigger) — requires explicit user approval before merging to `main`.

## Scope & Standing Invariants

Clean up client repository hygiene before `OMEN-CLIENT-UI-001` audits and rethemes the UI:
1. Delete the 4 tracked `.tmp` files (`Client/src/maiF387.tmp`, `Client/src/DeckBuilder/{ColE8E0,Dec275,DecB38B}.tmp`).
2. Exclude `addons/protobuf/test/**` (190 `.v2ref`/`.v3ref` fixtures) from exports or remove unused addon test fixtures safely.
3. Audit & prune confirmed-dead assets under `Client/assets/` (95.6 MB / 334 unreferenced images per `Scripts/client_asset_audit.py`), preserving all dynamically loaded paths and `5:7` / `1:1` dimensions.
4. Resolve `missing_nameplate_types: ["Action"]` and clean legacy `Spell`/`Ritual`/`Cantrip` branching in `CardScript.gd` while updating `Client/project.godot` (`config/name`) to OMEN.

## Acceptance Criteria

- [x] Zero `.tmp` files remain under `Client/`.
- [x] `Scripts/client_asset_audit.py` reports `missing_nameplate_types: []` and materially reduced unused asset count/bytes without breaking any card or UI rendering.
- [x] `Client/project.godot` reflects OMEN branding and exports exclude addon test fixtures.
- [x] Godot headless + `xvfb-run -a` client suites (11/11) and `Scripts/` Python tests pass locally; viewport captures inspected before requesting merge approval.

## Verification Record (2026-12-11)

- **Deleted / Pruned:**
  - 4 `.tmp` files under `Client/src/` (`find Client -name '*.tmp' | wc -l` = `0`).
  - `Client/addons/protobuf/test/` (190+ `.v2ref`/`.v3ref` addon test fixtures) removed and excluded via `exclude_filter` across all 4 presets in `Client/export_presets.cfg`.
  - Confirmed-dead assets pruned under `Client/assets/`: `Icons/Numbers/Colorless.zip` (4.89 MB), `Icons/Numbers/{Blue,Green,Purple,Red,Yellow}/` (110 PNGs), `Icons/Factions/{Diagonal Hybrid,Vertical Hybrid}/` (20 PNGs), `Icons/Text/Factions/{Diagonal Hybrid,Vertical Hybrid}/` (20 PNGs), `card-backs/Visitor_ Fivefold Occult Emblem.png`, `card-backs/Weathered Red Discard Pile.png`, `Icons/Types/{Ally,Attachment,Spell}.png`, and `fonts/desktop.ini`. All dynamically loaded client paths and `Website/`-referenced assets (`card-backs/`, `tutorial/screenshots/`, `Icons/Factions/`, `Icons/EssenceCost/`, `ui/library/`) preserved.
  - Added `Client/assets/card-components/Nameplates/Action/` (16 faction/hybrid/colorless PNGs + Godot `.import` metadata), cleaned `CardScript.gd` (`NAMEPLATE_TYPES = ["Unit", "Action", "Tome", "Asset"]`, `_resolve_nameplate_type`, `_resolve_placeholder_type`, safe `Action` placeholder fallback), and updated `Client/project.godot` (`config/name="OMEN"`, `project/assembly_name="OMEN"`).
- **Asset Audit (`python3 -B -W error Scripts/client_asset_audit.py`):**
  - Before: `total=407`, `bytes=95,608,977` (91.18 MiB), `no_literal_reference_count=334`, `missing_nameplate_types=["Action"]` (+ 4.89 MB `Colorless.zip`).
  - After: `total=268`, `bytes=68,293,793` (65.13 MiB, -27.32 MB images / -32.2 MB incl. zip), `no_literal_reference_count=195`, `missing_nameplate_types=[]`, `missing_type_icons=[]`, `missing_keyword_icons=[]`, `missing_combat_text_icons=[]`.
- **Local Test Suites:**
  - `godot --headless --editor --path Client --import --quit`: PASS (rc=0, 605 reimport steps).
  - `python3 .agents/scripts/goal_ctl.py verify OMEN-CLIENT-HYGIENE-001 --cwd /tmp/omen-wt/omen-client-hygiene-001`: PASS — 11/11 headless client suites (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`) + `integration:full` (120 checks, 0 failures).
  - `xvfb-run -a` graphical verification: `run_quiet_tests.py client --suite menu_and_assets --graphical` (PASS) and `--suite card_ui_controls --graphical` (PASS); inspected `OMEN_EVIDENCE_DIR` viewport capture (`menu.png`) and `Client/assets/card-components/Nameplates/Action/Ash.png` locally.
  - `python3 -B -W error -m unittest discover -s Scripts -v`: PASS (59/59 tests).
