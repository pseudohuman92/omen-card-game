# Goal: OMEN-SET-001 — Move Multicolored Cards to Set 2

- **Goal ID:** `OMEN-SET-001`
- **Status:** `Verified Locally (Ready for Coordinator Merge)` (user approved 2026-12-11: **1B** migrate IDs to `set2.<Card>` + legacy alias map + `Card Art/set2/`, **2A** `"set2"` / `"Set 2"`, **3A** move 10 dual-color choice+creation Tomes to Set 2 [67 cards] & keep 10 pure `Gain {X}{Y}` + `UniversalCompendium` in Set 1, **4A** Set 1 only by default + Set 1+2 toggle & replace `AiPlayer` `CrimsonWarmonger`)
- **Priority:** `P2`
- **Branch:** `work/omen-set-001`
- **Dependencies:** `OMEN-SERVER-001` (done, `68af7ce`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/SET2_MULTICOLOR_MIGRATION_PLAN.md`
  - `Guides/omen_cards.json`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/helpers/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/`
  - `Client/decks/`
  - `Client/tests/`
  - `Card Art/`
  - `Website/`
  - `Scripts/`
  - `goals/OMEN-SET-001.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, `Card Art/`, or `Website/`.

## Scope & Standing Invariants

Separate all multicolored (dual-faction / multi-knowledge) cards out of Set 1 (`base`) into **Set 2** cleanly across the card database, server, client, artwork, and website, while surfacing all material schema/ID/format design decisions before mutating stable identifiers:
1. **Approved Design Rulings (2026-12-11):**
   - **1B:** Migrate all 67 Set 2 cards to `set2.<Card>` IDs, `com.visitor.sets.set2` Java classes, and `Card Art/set2/` PNGs, with a legacy `base.<Card> -> set2.<Card>` alias map in Server (`HelperFunctions`, `CardFlavorCatalog`, `Deck`) and Client (`CardScript.gd`).
   - **2A:** Set 2 identifier `"set2"` / display name `"Set 2"` (Set 1 remains `"base"` / `"Set 1"`).
   - **3A:** Move the 10 dual-color choice+creation Tomes to Set 2 (`67` Set 2 cards total = 57 multicolored + 10 choice+creation Tomes); keep the 10 pure `Gain {X}{Y}` Tomes + `UniversalCompendium` in Set 1 (`205` Set 1 cards total).
   - **4A:** Set 1 (`base`) only by default in Constructed & Draft pools, with explicit Set 1+2 toggle (`-Domen.sets.includeSet2=true` and explicit `legalSets` overloads in `Deck` & `Draft`), DeckBuilder `SetFilter` (`All Sets` / `Set 1` / `Set 2`), Website `set-filter`, and `AiPlayer.DEFAULT_DECKLIST` updated from `3;base.CrimsonWarmonger` to `3;base.AshfrontSiegebreaker`.

## Phase 2 Implementation & Verification Summary (2026-12-11)

- **Catalogue & Partition (`Guides/omen_cards.json`):** 272 total cards partitioned cleanly into **205 Set 1 (`"set": "base"`, `base.*`)** and **67 Set 2 (`"set": "set2"`, `set2.*`)** (57 multicolored + 10 dual-color choice+creation Tomes).
- **Server:** Moved 67 Java card classes via `git mv` to `com.visitor.sets.set2` (with `Stormtrooper` import in `CrimsonWarmonger`); updated `CardFlavorCatalog.java`, `HelperFunctions.java` (multi-set scan, `ALL_SETS`, `INCLUDE_SET2_PROPERTY`, legacy `base.<Card> -> set2.<Card>` alias map), `Deck.java`, `Draft.java`, `AiPlayer.java`, `TutorialScenarioCatalog.java`, and `TutorialStep.java`; added `OmenSet001Set2RegressionTest.java`.
- **Client & Artwork:** Moved 67 PNGs via `git mv` from `Card Art/base/` to `Card Art/set2/`; updated `RelatedCardPreview.gd`, `CardScript.gd` (legacy `base.<Set2Card>` deck loading), `Collection.gd`, `DeckBuilder.tscn`, `DeckBuilder.gd` (`SetFilter`: All Sets / Set 1 / Set 2), and `Client/tests/suite_deck_collection.gd`.
- **Website & Scripts:** Added `set-filter` to `Website/cards.html` & `Website/app.js`; updated `Website/sync-art.py`, `Scripts/run_backend_integration.py`, `Scripts/test_impact.py`, and `Scripts/test_test_impact.py`.
- **Local Verification (2026-12-11):**
  - `python3 Scripts/artwork_audit.py --strict` → **272/272** (`205` base + `67` set2, 0 missing, 0 orphaned, 0 exact duplicates, 0 image issues)
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **78/78 OK**
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-set-001` → **1438/1438 PASS** (0 failures, 0 errors, 0 skipped)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-set-001` → **11/11 headless suites PASS** (`deck_collection`: 29/29 checks)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-set-001` → **120/120 checks PASS** (`--port 0`, 0 failures)

## Acceptance Criteria

- [x] Inventory all multicolored cards (and dual-color Tomes) in `Guides/omen_cards.json` and escalate Set 2 ID/prefix, Tome inclusion, and format-legality rulings for explicit user approval before editing code/data (`Guides/docs/SET2_MULTICOLOR_MIGRATION_PLAN.md`).
- [x] Move all approved multicolored cards to Set 2 cleanly across `Guides/omen_cards.json`, `Server/`, `Client/`, `Card Art/`, and `Website/` with zero orphaned art or broken starter decks (205 Set 1 `base.*` + 67 Set 2 `set2.*`, legacy alias map, Set 1 default + Set 1+2 toggle).
- [x] Pass full local verification (`mvn -B -o test` 1438/1438, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0` 120/120, `Scripts/artwork_audit.py --strict` 272/272, and `python3 -B -W error -m unittest discover -s Scripts -v` 78/78).
