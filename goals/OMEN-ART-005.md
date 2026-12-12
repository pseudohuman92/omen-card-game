# Goal: OMEN-ART-005 — OMEN UI/Cosmetic Art Pack, Token/Placeholder Cleanup & Final 74-Card 750×1050 Polish

- **Goal ID:** `OMEN-ART-005`
- **Status:** `Completed (Local Verified; ready for merge)` (scope approved by user 2026-12-11: full UI/Cosmetic Art Pack + token/placeholder/test/`Nameplates/Spell/` cleanup + ALL 74 remaining sub-750×1050 cards [6 `<700px` + 68 `700×980`] standardized to `750×1050` Dark Low Fantasy PNGs)
- **Priority:** `P1`
- **Branch:** `work/omen-art-005`
- **Dependencies:** `OMEN-ART-003` (done), `OMEN-CARD-VARIANTS-001` (done), `OMEN-STORE-001` (done), `OMEN-UI-ASSETS-001`
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` (parent `generate_image` required)
- **Declared Write Prefixes:**
  - `Card Art/`
  - `Client/assets/card-backs/`
  - `Client/assets/ui/`
  - `Client/assets/card-components/Borders/`
  - `Client/assets/card-components/Nameplates/`
  - `Client/src/GlobalScripts/`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/MainMenu/`
  - `Client/src/Runs/`
  - `Client/tests/`
  - `goals/OMEN-ART-005.md`
- **Conflicts With (Serialize):** Serialize `Client/src/` wiring with active Client UI waves; asset generation into staging can run in parallel whenever `generate_image` quota is available.

## Scope & Standing Invariants

1. **Legacy Art & Placeholder Removal:** Remove 6 orphaned `.jpg`s in `Card Art/test/`; regenerate `Card Art/token/` (`Bat`, `Insect`, `Zombie`) to exact `750×1050` (`5:7`); **remove all placeholder card art** (`Card Art/placeholders/` and bundled placeholder card textures), retire `Nameplates/Spell/` references, and update `CardScript.gd` / card art fallback rendering so any card with missing art displays a clean **solid black background (`Color.BLACK`)** instead of placeholder artwork (keeping `artwork_audit.py --strict` & `client_asset_audit.py` clean).
2. **OMEN UI & Cosmetic Art Pack:**
   - Replace legacy `Visitor_All_Factions_Card_Back(2).png` (`1024×1536` 2:3) with an OMEN default card back + 5 mono-faction + 10 dual-faction hybrid `750×1050` card backs.
   - Generate & wire 7 Rank Tier Emblem PNGs (`Initiate`–`Apex`) in `RankBadgePanel`, 7-Win Run Trophy & Elimination Crests in `TournamentRuns`, 15 Character/Faction Player Avatar portraits activating `EnergyDisplay`'s `AvatarContainer`, and 10 dual-color hybrid card `Borders/` frames.
3. **Final 74-Card `750×1050` Standardization:** Regenerate the 6 `<700px` `base/` cards (`Death Warrant`, `Infernal Contract`, `Soul Broker`, `The Great Offering`, `Total Insurrection`, `Total Containment Mandate`) plus all 68 `700×980` cards to uniform `750×1050` RGB full-bleed Dark Low Fantasy PNGs (272/272 at `750×1050`), visually inspecting every PNG.

## Acceptance Criteria

- [x] `Card Art/test/` and all placeholder card art (`Card Art/placeholders/` & client placeholder fallbacks) removed, `token/` normalized to `5:7`, zero `Spell` placeholder/nameplate refs remain, and missing card art renders a clean solid black background (`artwork_audit.py --strict` & `client_asset_audit.py` pass).
- [x] OMEN default + 5 mono + 10 hybrid card backs, 7 Rank Emblems, Run Trophy crests, 15 player avatars, and 10 hybrid card borders render cleanly in-client (`xvfb-run -a` inspected).
- [x] All 272/272 catalog cards are exact `750×1050` RGB full-bleed PNGs passing `artwork_audit.py --strict` (`missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`) and full Client/Python tests.

## Verification Log (2026-12-12)

- `python3 Scripts/artwork_audit.py --strict`: PASS (`total=272`, `existing=272`, `missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`, `sizes={(750, 1050): 272}`, `variants=5`, `variant_duplicates=0`).
- `python3 Scripts/client_asset_audit.py`: PASS (`total=394`, `decode_failed=0`, `missing_keyword_icons=0`, `missing_type_icons=0`, `missing_nameplate_types=0`, `missing_combat_text_icons=0`).
- `python3 .agents/scripts/goal_ctl.py verify OMEN-ART-005 --cwd /tmp/omen-wt/omen-art-005`: PASS (`python=98/98`, `server=1621/1621`, all 11 headless Client suites PASS, `integration:full=146/146`).
- `xvfb-run -a godot --path Client --rendering-driver opengl3 res://tests/art_pack_005_visual_check.tscn`: PASS (`art_pack_showcase.png` & `runs_crest_modal.png` visually inspected: 7 Rank Emblems in `RankBadgePanel`, Run Trophy Crest in `TournamentRuns`, 15 Avatars activating `EnergyDisplay`, hybrid card borders, OMEN card backs, and solid `Color.BLACK` missing-art fallback).
