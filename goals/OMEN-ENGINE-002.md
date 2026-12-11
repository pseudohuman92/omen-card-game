# Goal: OMEN-ENGINE-002 — Deterministic Match Replay & Seeded Simulation Verification

- **Goal ID:** `OMEN-ENGINE-002`
- **Status:** `Verified Ready for Merge` (Wave 4B; P1 deterministic replay foundation)
- **Priority:** `P1`
- **Branch:** `work/omen-engine-002`
- **Dependencies:** `OMEN-ENGINE-001` (done), `OMEN-EVENT-001` (preferred first so replay records unified event transitions)
- **Recommended Quota Track:** `Orchestrator` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/server/MatchRecorder.java`
  - `Server/src/test/java/com/visitor/game/`
  - `goals/OMEN-ENGINE-002.md`
- **Conflicts With (Serialize):** `OMEN-EVENT-001`, `OMEN-ENGINE-003`, `OMEN-REVEAL-001`. Disjoint from `Client/`, `Website/`, `Card Art/`, `Guides/`.

## Scope & Standing Invariants

Audit `MatchRecorder` and all sources of match nondeterminism (`Random`, `UUID`, `HashSet`/`HashMap` iteration order, timestamps), add explicit RNG seed and ordered player-input recording, and build a deterministic replay verifier proving identical final game states from seed + recorded commands.

## Acceptance Criteria

- [x] Audit `Server/src/main/java/com/visitor/game/` for nondeterminism and route all match RNG through an explicit seeded source recorded by `MatchRecorder`.
- [x] Record canonical ordered player inputs and seeds cleanly without altering wire contracts or weakening `MatchStateInvariants`.
- [x] Add automated replay verification tests replaying real matches from seed + recorded inputs and asserting identical state snapshots.
- [x] Full impacted Server + Python + backend integration suites pass locally.

## Verification Log (2026-12-11)

- `python3 .agents/scripts/goal_ctl.py verify OMEN-ENGINE-002 --cwd /tmp/omen-wt/omen-engine-002`: `PASS | suite=server | tests=1335 | failures=0 | errors=0 | skipped=0 | elapsed=70.0s`
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration`: `PASS | suite=integration:full | checks=120 | failures=0 | elapsed=409.5s`
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python`: `PASS | suite=python(test_*.py) | tests=77 | failures=0 | errors=0 | skipped=0 | elapsed=3.1s`

