# Goal: OMEN-ENGINE-005 — Full Set 2 & Set 1 Card DSL Migration & Legacy Container Retirement

- **Goal ID:** `OMEN-ENGINE-005`
- **Status:** `In Progress — Ready for Merge (Wave 11A — Parallel with UI-ASSETS-001)` (approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-engine-005`
- **Dependencies:** `OMEN-ENGINE-003` (done), `OMEN-INFRA-001` (done), `OMEN-OPS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/helpers/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/store/`
  - `Server/src/test/java/com/visitor/`
  - `Guides/omen_cards.json`
  - `Client/decks/`
  - `Card Art/`
  - `Website/`
  - `Scripts/`
  - `goals/OMEN-ENGINE-005.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/java/com/visitor/{sets,card,game}/`, `Guides/omen_cards.json`, `Card Art/`, or `Scripts/`. *(100% write-disjoint from `OMEN-UI-ASSETS-001`.)*

## Scope & Standing Invariants

1. **Full Card Database vs. Implementation Parity Audit (All 272 Cards, Including Card Class Names):**
   - Compare every entry in authoritative `Guides/omen_cards.json` against its Java implementation in `Server/src/main/java/com/visitor/sets/{base,set2}/` across **Java class name / canonical card name & ID**, **Essence cost**, **Knowledge requirements**, **ATK/HP stats**, **Card type / subtypes / Fast supertype**, **Keywords**, and **exact rules-text ability/trigger/cost/target semantics**.
   - Fix all implementation disparities so every Java card class matches `Guides/omen_cards.json` & `OMEN_Rules_Reference.md` (escalate to the user immediately if any discrepancy reveals an unresolved rules/design ambiguity rather than a clear implementation bug).
   - Reconcile mismatched card Java class names cleanly across the codebase (updating `Server/` class & test references, `Guides/omen_cards.json` IDs if needed, `Client/decks/*.deck`, `Card Art/` filenames, `Website/` data, and any legacy alias/migration seams so saved decks/replays and `artwork_audit.py --strict` stay 100% intact).
   - Add an automated parity check (Python/JUnit) enforcing ongoing 1:1 parity between `Guides/omen_cards.json` and `Server/src/main/java/com/visitor/sets/` (including class-name alignment).
2. **Full Set 2 & Set 1 Card DSL Migration & Legacy Container Retirement:**
   - Migrate the remaining `66/67` Set 2 cards (and high-boilerplate Set 1 cards) onto the `com.visitor.card.dsl.*` declarative builder layer established in `OMEN-ENGINE-003` with 100% deterministic behavioral parity, resolve `Card.java:593` & `ActivatedAbility.java:185` TODOs, and retire legacy `Hashmap`, `UUIDHelper`, and dead `Draft.addLastCards()`.

## Acceptance Criteria

- [x] All 272 cards audited against `Guides/omen_cards.json`; all metadata, ability/trigger/keyword semantics, and Java card class-name disparities fixed cleanly with updated references across `Server/`, `Guides/omen_cards.json`, `Client/decks/`, `Card Art/`, and `Website/`, backed by an automated parity test (`CardCatalogMetadataParityTest` + 100 legacy card ID aliases in `HelperFunctions`).
- [x] All 67 `set2.*` cards (67/67) and targeted boilerplate `base.*` cards (31/205) migrated to `com.visitor.card.dsl.*` with zero unintended gameplay drift.
- [x] Legacy `Hashmap`, `UUIDHelper`, dead `Draft.addLastCards()`, and flagged core TODOs (`Card.java`, `ActivatedAbility.java`) retired cleanly.
- [x] Pass full Server (`mvn -B -o test`), Python (`Scripts/artwork_audit.py --strict`, `test_*.py`), and `--port 0` Integration verification suites.

## Verification Log (2026-12-12)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` -> **PASS** (`tests=1621, failures=0, errors=0, skipped=0`)
- `python3 Scripts/artwork_audit.py --strict` -> **PASS** (exit 0; 272 cards + 5 variants, 0 issues, 0 duplicates)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` -> **PASS** (`tests=98, failures=0, errors=0, skipped=0`)
- `python3 Scripts/run_backend_integration.py --root . --report /tmp/engine005_int.json --port 0 --scenario full` -> **PASS** (`import=passed, server=passed, checks=146, failures=0`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client` (`regression`, `menu_and_assets`, `tutorial_flow`) -> **PASS**; note `client:deck_collection` (11 checks) and `client:draft_builder` (1 check) have expected pre-rename legacy ID assertions in `Client/tests/{suite_deck_collection.gd,suite_draft_builder.gd}` and `Client/src/{GlobalScripts/CardVariantCatalog.gd,Store/StoreState.gd,Store/Store.gd,DeckBuilder/DeckBuilder.gd,GlobalScripts/GameState.gd}` (intentionally untouched to remain 100% write-disjoint from parallel `OMEN-UI-ASSETS-001`; sync post-merge).
