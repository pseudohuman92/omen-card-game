# Goal: OMEN-BALANCE-003 — Post-Set-2 272-Card Metagame, Draft & Bo3 Balance Simulation Audit

- **Goal ID:** `OMEN-BALANCE-003`
- **Status:** `Approved / Queued (Wave 12C — Parallel with LORE-007)` (simulation audit approved by user 2026-12-11; any proposed gameplay card nerfs/buffs to `Guides/omen_cards.json` still escalate with simulation evidence before mutation)
- **Priority:** `P2`
- **Branch:** `work/omen-balance-003`
- **Dependencies:** `OMEN-MODES-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/SET2_BALANCE_REPORT.md`
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/ai/`
  - `Scripts/card_balance_audit.py`
  - `Scripts/test_card_balance_audit.py`
  - `goals/OMEN-BALANCE-003.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/java/com/visitor/ai/`.

## Scope & Standing Invariants

Conduct OMEN's first full 272-card (`Set 1 + Set 2`) metagame, Draft, and Bo3 sideboard balance audit:
1. Upgrade `SimulationDeck`, `AiStrategyBenchmark` (`Draft.poolForSets(ALL_SETS)`), and `AiMatchSimulator` (`runBo3Series`) to benchmark all 5 mono + 10 dual-faction archetypes across Constructed Bo1, Constructed Bo3, and Set 1+2 Draft.
2. Build `Scripts/card_balance_audit.py` computing cost/stat/keyword efficiency outliers and cross-referencing deterministic simulation win rates.
3. Publish `Guides/docs/SET2_BALANCE_REPORT.md` with exact archetype win rates, Draft pick/win outliers, Bo3 sideboard swing deltas, and concrete balance recommendations (escalating any proposed card stat/cost/text edits to the user for explicit approval before modifying cards).

## Acceptance Criteria

- [ ] Deterministic Set 1 + Set 2 Constructed (Bo1 & Bo3) and Draft simulation harness executes cleanly and reproducibly via Maven tests.
- [ ] `Scripts/card_balance_audit.py` + unit tests pass; `Guides/docs/SET2_BALANCE_REPORT.md` published with full 272-card telemetry and recommendations.
- [ ] Full Server & Python local verification passes.
