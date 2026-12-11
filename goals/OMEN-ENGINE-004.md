# Goal: OMEN-ENGINE-004 — Spec-vs-Code Rules Parity Fixes

- **Goal ID:** `OMEN-ENGINE-004`
- **Status:** `Completed` (Wave 3A; P1 parity fix verified locally on `work/omen-engine-004`)
- **Priority:** `P1`
- **Branch:** `work/omen-engine-004`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (`subagent: inherit`)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/parts/Turns.java`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/sets/base/CitadelConstructionSite.java`
  - `Server/src/main/java/com/visitor/sets/base/SecurityOfficer.java`
  - `Server/src/main/java/com/visitor/sets/base/AegisMarshal.java`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-ENGINE-004.md`
- **Conflicts With (Serialize):** `OMEN-EVENT-001`, `OMEN-ENGINE-003`, `OMEN-SERVER-OBS-001`. Disjoint from `Card Art/`, `.github/`, `Website/`, `Client/`, `Guides/`.

## Scope & Standing Invariants

Close three verified spec-vs-code parity gaps documented in `Guides/Implementation/OMEN_Implementation_Guide.md` §8.2 before resuming heavy `OMEN-EVENT-001` refactors:
1. **Aegis Asset Transform turn-start ordering (`Turns.java`, `CitadelConstructionSite.java`):** Run Aegis Asset Transform *before* resource/Shield refresh (`Player.newTurn()`) so a newly transformed `The Iron Citadel` triggers in that same turn's ordinary start-of-turn phase (`OMEN_Comprehensive_Rulebook.md` §400).
2. **Structured `Retaliate` keyword (`Card.java`, `SecurityOfficer.java`, `AegisMarshal.java`):** Declare `Card.Keyword.Retaliate` and emit it as a structured keyword matching `Guides/omen_cards.json` (`Retaliate: 1`).
3. **Strip retired `Research`/`Graft` runtime hooks (`Card.java`):** Remove dead `Research` and `Graft` hooks (0 catalogue usage) while preserving wire compatibility and existing tests.

## Acceptance Criteria

- [x] `CitadelConstructionSite` transforms before resource/Shield refresh at turn start and `The Iron Citadel` triggers in the same turn's ordinary start-of-turn phase (covered by unit + integration regressions).
- [x] `Card.Keyword.Retaliate` is declared and emitted as a structured keyword on `SecurityOfficer` and `AegisMarshal`, matching `Guides/omen_cards.json`.
- [x] Dead `Research`/`Graft` runtime hooks are removed from `Card.java` without breaking tests or wire serialization.
- [x] Full impacted local verification passes (`mvn -B -o test`, `python3 -B -W error -m unittest discover -s Scripts -v`, and `Scripts/run_backend_integration.py --port 0`).

## Local Verification (2026-12-11)

- `python3 .agents/scripts/goal_ctl.py verify OMEN-ENGINE-004 --cwd /tmp/omen-wt/omen-engine-004` (`mvn -B -o test`): **PASS** — `tests=1292, failures=0, errors=0, skipped=0` (34.1s)
- `python3 -B -W error -m unittest discover -s Scripts -v`: **PASS** — `66 tests, OK` (1.75s)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration` (`Scripts/run_backend_integration.py --port 0`): **PASS** — `checks=120, failures=0` (208.4s)
