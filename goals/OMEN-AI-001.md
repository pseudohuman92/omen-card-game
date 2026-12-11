# Goal: OMEN-AI-001 — Automated Seeded AI-vs-AI Gameplay Simulations

- **Goal ID:** `OMEN-AI-001`
- **Status:** `Done` (locally verified; ready for merge gate)
- **Priority:** `P2`
- **Branch:** `work/omen-ai-001`
- **Dependencies:** `OMEN-ENGINE-001` (done), `OMEN-ENGINE-002` (done, `ed1b81f`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-AI-001.md`
- **Conflicts With (Serialize):** Any goal modifying `Server/src/main/java/com/visitor/ai/` or `Server/src/test/java/com/visitor/`. 100% disjoint from `Client/`, `Guides/`, `Lore/`, `Website/`, `Card Art/`.

## Scope & Standing Invariants

Build a deterministic, unattended seeded AI-vs-AI gameplay simulation harness on top of `OMEN-ENGINE-002` (`MatchRng`, `MatchRecorder`, `MatchReplayVerifier`) and `MatchStateInvariants`:
1. **Unattended Seeded AI-vs-AI Runner:** Run reproducible batches of seeded AI-vs-AI matches across all 5 representative faction decks (`Client/decks/*.deck` or canonical mono-faction decks), with configurable seed ranges and turn/command stall limits.
2. **Stall, Illegal Action & Invariant Detection:** Detect stalls, illegal AI commands, exceptions, and `MatchStateInvariants` / perspective-privacy violations; preserve full deterministic replay evidence (`MatchReplayLog`) on any failure for instant reproduction.
3. **Structured Telemetry Report:** Collect and report per-faction win rates, average turn/command duration, stall/error counts, and card-play usage stats (explicitly distinguishing AI performance from card balance).
4. **Consolidated Regressions:** Add fast, deterministic JUnit regressions verifying multi-faction seeded batch execution, stall/invariant checks, failure-replay preservation, and identical-seed reproducibility.

## Acceptance Criteria

- [x] Establish unattended seeded AI-versus-AI simulation runner under `Server/src/main/java/com/visitor/ai/` (reusing `MatchRng`, `MatchRecorder`, `MatchReplayVerifier`, and `MatchStateInvariants`).
- [x] Exercise representative decks across all 5 factions (`Blue`, `Green`, `Purple`, `Red`, `Yellow`).
- [x] Detect stalls, illegal actions, and invariant violations, preserving full deterministic replay evidence on failure.
- [x] Collect and output win rates, match duration, and card usage telemetry (distinguishing AI behavior from balance).
- [x] Pass full local verification (`mvn -B -o test`, `Scripts/` Python tests) with zero weakened assertions.

## Local Verification & Baseline Telemetry (2026-12-11)

- **Production Harness (`Server/src/main/java/com/visitor/ai/`):** `AiMatchSimulator` (with unattended CLI `main` supporting `--decks-dir`, `--seed`, `--matches-per-pair`, `--max-turns`, `--max-commands`, `--failure-dir`, `--out`, `--json`), `SimulationDeck`, `SimulationConfig`, `MatchSimulationResult`, `SimulationReport`.
- **Consolidated Regressions (`Server/src/test/java/com/visitor/AiSimulationHarnessTest.java`):** 5 tests, 0 failures, 0 errors, 7.803s elapsed (5-faction deck loading, 5-faction seeded batch with per-step `MatchStateInvariants` + perspective-privacy checks, exact identical-seed determinism, `maxCommands` & `maxTurns` stall detection with `MatchReplayVerifier.verify(...)` reproduction).
- **Full Server Suite:** `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-ai-001` (`mvn -B -o test`) -> `PASS | tests=1374 | failures=0 | errors=0 | skipped=0 | elapsed=57.4s`.
- **Scripts Suite:** `python3 -B -W error -m unittest discover -s Scripts -v` -> `Ran 77 tests in 3.092s — OK`.
- **Sample 5-Faction Round-Robin Baseline (`baseSeed=20261211`, `--matches-per-pair 1`, 10 matches):**
  - Summary: `10/10 completed | Draws: 0 | Stalls: 0 | Illegal: 0 | Invariants: 0 | Exceptions: 0 | Avg Turns: 15.00 | Avg Commands: 215.30`
  - Per-faction win rates (reflecting current `AiStrategy` heuristics + deck composition, not pure card balance): `Green 75.0% (3W-1L)`, `Blue 50.0% (2W-2L)`, `Purple 50.0% (2W-2L)`, `Yellow 50.0% (2W-2L)`, `Red 25.0% (1W-3L)`.
  - Top played cards: `Dropship (10)`, `Deathless Spawn (9)`, `Explosive Shot (7)`, `Barrier Discharge (6)`, `Carrion Feeder (6)`, `Cognitive Converter (6)`, `Experimental Drone (6)`.

