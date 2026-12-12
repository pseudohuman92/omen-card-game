# Goal: OMEN-ENGINE-005 — Full Set 2 & Set 1 Card DSL Migration & Legacy Container Retirement

- **Goal ID:** `OMEN-ENGINE-005`
- **Status:** `Approved / Queued (Wave 11A — Parallel with UI-ASSETS-001)` (approved by user 2026-12-11)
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

- [ ] All 272 cards audited against `Guides/omen_cards.json`; all metadata, ability/trigger/keyword semantics, and Java card class-name disparities fixed cleanly with updated references across `Server/`, `Guides/omen_cards.json`, `Client/decks/`, `Card Art/`, and `Website/`, backed by an automated parity test.
- [ ] All 67 `set2.*` cards (and targeted boilerplate `base.*` cards) migrated to `com.visitor.card.dsl.*` with zero unintended gameplay drift.
- [ ] Legacy `Hashmap`, `UUIDHelper`, dead `Draft.addLastCards()`, and flagged core TODOs retired cleanly.
- [ ] Pass full Server (`mvn -B -o test`), Python (`Scripts/artwork_audit.py --strict`, `test_*.py`), and `--port 0` Integration verification suites.
