# Goal: OMEN-BALANCE-003 — Post-Set-2 272-Card Metagame, Draft & Bo3 Balance Simulation Audit

- **Goal ID:** `OMEN-BALANCE-003`
- **Status:** `Verified / Ready to Merge` (completed 2026-12-12)
- **Priority:** `P2`
- **Branch:** `work/omen-balance-003`
- **Dependencies:** `OMEN-MODES-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/SET2_BALANCE_REPORT.md`
  - `Guides/README.md`
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/ai/`
  - `Scripts/card_balance_audit.py`
  - `Scripts/test_card_balance_audit.py`
  - `Scripts/README.md`
  - `goals/OMEN-BALANCE-003.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/java/com/visitor/ai/`.

## Scope & Standing Invariants

Conduct OMEN's first full 272-card (`Set 1 + Set 2`) metagame, Draft, and Bo3 sideboard balance audit:
1. Upgrade `SimulationDeck`, `AiStrategyBenchmark` (`Draft.poolForSets(ALL_SETS)`), and `AiMatchSimulator` (`runBo3Series`) to benchmark all 5 mono + 10 dual-faction archetypes across Constructed Bo1, Constructed Bo3, and Set 1+2 Draft.
2. Build `Scripts/card_balance_audit.py` computing cost/stat/keyword efficiency outliers and cross-referencing deterministic simulation win rates.
3. Publish `Guides/docs/SET2_BALANCE_REPORT.md` with exact archetype win rates, Draft pick/win outliers, Bo3 sideboard swing deltas, and concrete balance recommendations (escalating any proposed card stat/cost/text edits to the user for explicit approval before modifying cards).

## Acceptance Criteria

- [x] Deterministic Set 1 + Set 2 Constructed (Bo1 & Bo3) and Draft simulation harness executes cleanly and reproducibly via Maven tests.
- [x] `Scripts/card_balance_audit.py` + unit tests pass; `Guides/docs/SET2_BALANCE_REPORT.md` published with full 272-card telemetry and recommendations.
- [x] Full Server & Python local verification passes.

## Local Verification (2026-12-12)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --test Set2BalanceSimulationTest` → `PASS | tests=4 | failures=0 | errors=0 | skipped=0`
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` → `PASS | tests=1651 | failures=0 | errors=0 | skipped=0`
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` → `PASS | tests=115 | failures=0 | errors=0 | skipped=0`
- Expanded deterministic batch (`Set2BalanceSimulationTest.main --seed 20261212 --matches-per-pair 1 --bo3-pairs 15 --drafts 10 --sealed 8`) → `176/176` games completed (`0` failures): Bo1 `105/105` (P1 `55.2%`, avg `14.24` turns), Bo3 `15` series (`35` games, `149` sideboard swaps, `2` flips = `13.3%`), Draft `20` matches (P1 `55.0%`, Set 2 share `25.5%`), Sealed `16` matches (P1 `62.5%`, Set 2 share `36.3%`).

## Escalated Card Balance Recommendations (No Cards Mutated)

See [`Guides/docs/SET2_BALANCE_REPORT.md`](../Guides/docs/SET2_BALANCE_REPORT.md) §6 for full rationale; awaiting explicit user approval before modifying `Guides/omen_cards.json` or `Server/src/main/java/com/visitor/sets/`:
1. **Buff Set 2 Purple & B/Y hybrids:** `set2.MnemonicReclaimer` (3→2 pips, `2/3`→`2/4` or `3/3`), `set2.AshenReclaimer` (`3/4`→`4/4` or 2 pips), `set2.MemorialWard` (-1 Essence or +1 Shield/ETB impact), `set2.DefensiveCalculation` & `set2.PredictiveShielding` (-1 pip or Forecast 1).
2. **Watchlist / Soft Nerf Blue disruption:** Evaluate `+1{B}` pip on `base.NeuralShutdown` or `base.SignalInterruption` if human playtesting confirms Blue's `85.7%` AI Bo1 WR.
3. **Structural (non-stat):** Normalize Draft pack weighting (`Purple/Red` currently has 14 hybrid cards vs 7 for all other pairs, driving 35% Draft share) and expand Set 2 structured keyword diversity (currently 3 vs 19 in Set 1).

