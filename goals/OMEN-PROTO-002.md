# Goal: OMEN-PROTO-002 — Correlated Pending-Decision Prompts & Reconnect Replay

- **Goal ID:** `OMEN-PROTO-002`
- **Status:** `Verified` (Wave 5A; P1 — ready for merge)
- **Priority:** `P1`
- **Branch:** `work/omen-proto-002`
- **Dependencies:** `OMEN-ENGINE-001` (done), `OMEN-PROTO-001` (done), `OMEN-EVENT-001`
- **Recommended Quota Track:** `Orchestrator` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/game/parts/Messaging.java`
  - `Server/src/main/java/com/visitor/game/parts/PendingDecision`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-PROTO-002.md`
- **Conflicts With (Serialize):** `OMEN-EVENT-001`, `OMEN-REVEAL-001`, `OMEN-PROTO-003`, `OMEN-CLIENT-UI-001`.

## Scope & Standing Invariants

*(Note: `OMEN-EVENT-001` already added `decisionId` correlation for `OptionalReplacementChoice`.)*
Extend stable `decisionId` prompt/response correlation and reconnect replay to the remaining 5 legacy `PendingDecision` prompts (`SelectFrom`, `OrderCards`, `SelectXValue`, `AssignDamage`, `SelectKnowledge` — plus `PickCard` if active), preserving proto wire tag rules (never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py`).

## Acceptance Criteria

- [x] Every remaining `PendingDecision` request/response carries a stable `decisionId`, rejects stale/mismatched responses server-side, and replays active prompts cleanly on reconnect.
- [x] GDScript bindings are regenerated via `Scripts/protocol_schema.py` with zero schema drift.
- [x] Server, Client (headless + `xvfb-run -a`), Protocol, and `Scripts/run_backend_integration.py --port 0` suites pass locally.

## Local Verification (2026-12-11)

- `python3 Scripts/protocol_schema.py --generate && python3 Scripts/protocol_schema.py --check` -> PASS (0 schema drift)
- `PYTHONPATH=Scripts python3 -m unittest Scripts/test_protocol_schema.py Scripts/test_test_impact.py` -> PASS (27/27 tests)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` -> PASS (1344/1344 tests, 0 failures, 0 errors, 0 skipped; includes 9 new tests in `PendingDecisionCorrelationTest`)
- `python3 .agents/scripts/goal_ctl.py verify OMEN-PROTO-002 --cwd /tmp/omen-wt/omen-proto-002` -> Client 11/11 headless suites PASS (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`) + `integration:full` PASS (120/120 checks, 0 failures)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite regression --graphical` -> PASS (`xvfb-run -a` graphical mode)
