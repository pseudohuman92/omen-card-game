# Goal: OMEN-REVEAL-001 — Authoritative Revealed-Card Visibility & Privacy Semantics

- **Goal ID:** `OMEN-REVEAL-001`
- **Status:** `Planned` (Wave 5A; P1 — kept separate from `OMEN-PROTO-002`, serialized before `OMEN-PROTO-003`)
- **Priority:** `P1`
- **Branch:** `work/omen-reveal-001`
- **Dependencies:** `OMEN-ENGINE-001` (done), `OMEN-PROTO-001` (done), `OMEN-PROTO-002`
- **Recommended Quota Track:** `Orchestrator` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-REVEAL-001.md`
- **Conflicts With (Serialize):** `OMEN-PROTO-002`, `OMEN-PROTO-003`, `OMEN-EVENT-001`, `OMEN-CLIENT-UI-001`.

## Scope & Standing Invariants

Implement server-authoritative per-player revealed-card visibility state (tracking which hidden-zone cards are known to which players, clearing visibility on zone exit / shuffle / indistinguishable-copy ambiguity), serialize revealed opponent-hand cards safely without leaking unrevealed hidden information (`MatchStateInvariants.validatePerspectivePrivacy`), and render revealed opponent-hand cards cleanly in the Godot client.

## Acceptance Criteria

- [ ] Server tracks authoritative per-player revealed-card state and clears visibility on shuffle, zone exit, or indistinguishable-copy ambiguity.
- [ ] Perspective serialization exposes only authorized revealed cards and passes `MatchStateInvariants` privacy checks.
- [ ] Godot client renders revealed opponent-hand cards cleanly without breaking resting hand layout or hidden card backs (inspected via `xvfb-run -a` captures).
- [ ] Server, Client, Protocol, and `Scripts/run_backend_integration.py --port 0` suites pass locally.
