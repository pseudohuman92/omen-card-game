# Goal: OMEN-MODES-001 — Runtime Set 2 Formats, 6-Pack Sealed, `CancelQueue` & Upgraded AI

- **Goal ID:** `OMEN-MODES-001`
- **Status:** `Approved / Queued (Wave 12A)` (rules/design gate approved by user 2026-12-11: **Expanded Set 1+2 default format** with Set 1 Standard selectable toggle; **6-Pack Sealed = 6 × 10-card packs [60-card pool, guaranteed color/Tome collation, 30–40 card deck, remaining pool as sideboard]** playable Bo1/Bo3 and 7W/3L Sealed Run)
- **Priority:** `P1`
- **Branch:** `work/omen-modes-001`
- **Dependencies:** `OMEN-SET-001` (done), `OMEN-BO3-001` (done), `OMEN-RUNS-001` (done), `OMEN-VISUAL-QA-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/SEALED_AND_FORMATS_DESIGN.md`
  - `Guides/OMEN_Rules_Reference.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/Runs/`
  - `Client/decks/`
  - `Client/tests/`
  - `goals/OMEN-MODES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/{server,game,card,sets,ai}/`, or `Client/src/DeckBuilder/`.

## Scope & Standing Invariants

Unlock Set 2 at runtime, ship 6-Pack Sealed, add universal queue cancellation, upgrade AI across Set 2 & Bo3, and codify/verify the activated-vs-triggered stack rule:
1. **Runtime Format Selection:** Replace JVM-flag-only Set 2 gating (`HelperFunctions.getDefaultLegalSets()`) with explicit runtime format selection (`EXPANDED_ALL` Set 1+2 default, `SET1_STANDARD` toggle) validated server-side across Casual, Ranked, Runs, Bo3, Draft, and AI.
2. **6-Pack Sealed Mode:** Seeded `MatchRng` 6×10-card Sealed pool generation (60 cards, color/Tome collation), 30–40 card pool deckbuilding (`DeckBuilder` Sealed mode), remaining pool as between-match/Bo3 sideboard, playable standalone or as a 7W/3L Sealed Run; record rules in `Guides/OMEN_Rules_Reference.md` & `Guides/docs/SEALED_AND_FORMATS_DESIGN.md`.
3. **Universal `CancelQueue`:** Additive `CancelQueue` supporting `BO1_CONSTRUCTED`, `BO3_CONSTRUCTED`, and `P2_DRAFT` without dropping WebSocket connections.
4. **Upgraded AI & Gauntlet:** Expose `Novice` (`BASELINE`) / `Standard` (`IMPROVED`) / `Tactical` AI difficulty tiers, 15 mono + Set 2 hybrid AI archetype decks, real between-game AI Bo3 sideboarding (fixing `startAiBo3DraftGame` empty sideboard and `Bo3Series.recordGameOutcome` auto-ready), `Shrapnel`/`Lien`/`Lockdown`/`Displace`/hybrid valuation in `AiStrategy` & `DraftAi`, and a **Run vs. AI Practice / Gauntlet** mode.
5. **Activated vs. Triggered Ability Stack Rule & Engine Audit (User-Approved Ruling 2026-12-12):** Add explicitly to `Guides/OMEN_Rules_Reference.md` (and `Guides/Implementation/OMEN_Implementation_Guide.md` if applicable): **"Activated abilities use the stack; triggered abilities do not use the stack and resolve immediately."** Audit `Server/src/main/java/com/visitor/{game,card,sets}/` (`ActivatedAbility`, `TriggeredAbility`, `Triggering`, `Playable`, `Base`, and card implementations) to verify every activated ability goes on the stack (respondable by Fast Actions / stack interactions) while every triggered ability resolves immediately without entering the stack, fixing any discrepancies and adding dedicated JUnit regression tests proving both behaviors.

## Acceptance Criteria

- [x] Runtime `EXPANDED_ALL` (default) vs `SET1_STANDARD` format selector validated server-side across all queues, DeckBuilder, Draft, and AI.
- [x] 6-Pack Sealed (60-card pool → 30–40 deck + pool sideboard) and universal `CancelQueue` work end-to-end; rules recorded in `OMEN_Rules_Reference.md`.
- [x] AI supports difficulty tiers, 15 mono + Set 2 hybrid decks, new-keyword scoring, real Bo3 sideboarding, and AI Gauntlet Run practice.
- [x] `Guides/OMEN_Rules_Reference.md` explicitly states that activated abilities use the stack and triggered abilities do not use the stack and resolve immediately; Server implementation audited, any violations fixed, and JUnit regressions verify both behaviors.
- [x] Full Server, Protocol, Client, Integration (`--port 0`), and `xvfb-run -a` visual checks pass.

## Local Verification (2026-12-12)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` → `PASS | tests=1647 | failures=0 | errors=0 | skipped=0` (includes `OmenModes001Test` [12/12], `ActivatedVsTriggeredStackRuleTest` [2/2], `AiSimulationHarnessTest` [5/5], `StrainCardsTest` [14/14])
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` → `PASS | tests=107 | failures=0 | errors=0`
- `python3 Scripts/protocol_schema.py --check` + protocol tests → `PASS | schema_rc=0 | tests=4 | failures=0 | errors=0`
- `goal_ctl.py verify OMEN-MODES-001` Client suites → `PASS` across all 11/11 suites (`regression`, `menu_and_assets` incl. `suite_modes_001.gd`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`)
- `python3 Scripts/run_backend_integration.py --root . --report /tmp/modes001_int.json --port 0 --scenario full` → `PASS | checks=146 | failures=0`
- `xvfb-run -a` 1920×1080 captures visually inspected: MainMenu Format/AI Difficulty/6-Pack Sealed panel, DeckBuilder 60-card Sealed mode, TournamentRuns AI Gauntlet & 6-Pack Sealed tabs.

