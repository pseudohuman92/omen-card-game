# Goal: OMEN-PROTO-002 — Correlated Pending-Decision Prompts & Reconnect Replay

- **Goal ID:** `OMEN-PROTO-002`
- **Status:** `Planned` (Wave 5A; P1 — kept separate from `OMEN-REVEAL-001`, serialized before `OMEN-PROTO-003`)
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

- [ ] Every remaining `PendingDecision` request/response carries a stable `decisionId`, rejects stale/mismatched responses server-side, and replays active prompts cleanly on reconnect.
- [ ] GDScript bindings are regenerated via `Scripts/protocol_schema.py` with zero schema drift.
- [ ] Server, Client (headless + `xvfb-run -a`), Protocol, and `Scripts/run_backend_integration.py --port 0` suites pass locally.
