# Goal: OMEN-PROTO-003 — Delta / Change-Based Server-to-Client Game State Communication

- **Goal ID:** `OMEN-PROTO-003`
- **Status:** `In Progress (Phase 2)` (user approved all 5 recommendations 2026-12-11: structural per-viewer diff, monotonic `revision` + `RequestResync`, permanent dual-mode coexistence w/ kill switch, full `GameStateP` in prompts/`RevealCards`/`GameEnd`, field-level `CardPatchOp` + `Player.debt`)
- **Priority:** `P2`
- **Branch:** `work/omen-proto-003`
- **Dependencies:** `OMEN-PROTO-001` (done), `OMEN-ENGINE-001` (done), `OMEN-EVENT-001` (committed facts & buffered outward messaging), `OMEN-PROTO-002` (serialize protobuf schema edits)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Opus 5.5 -> Sonnet 5.5` (`omen-scout` `model: flash` for protocol & `GameBoard` update-path audit)
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/GlobalScripts/GameState.gd`
  - `Client/src/GameSocket.gd`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-PROTO-003.md`
- **Conflicts With (Serialize):** Any active goal editing `Server/src/main/proto/`, `Client/src/proto/`, `Server/.../game/parts/Messaging.java`, or `Client/src/GameBoard/` (`OMEN-EVENT-001`, `OMEN-PROTO-002`, `OMEN-REVEAL-001`, `OMEN-CLIENT-UI-001`).

## Scope & Standing Invariants

Replace routine full-match state snapshots (`UpdateGameState`) with compact, ordered **change-based (delta) updates** between the authoritative server and Godot client while retaining full-snapshot synchronization for initial join, reconnect, and desync recovery.

- **Protocol & security invariants:** Edit schemas only in `Server/src/main/proto/`, never reuse field numbers, regenerate bindings via `python3 Scripts/protocol_schema.py --generate`, never leak hidden/private zone information in deltas, and keep authoritative legality on the server.
- **Mandatory design escalation:** Before modifying schemas or runtime messaging, escalate material design choices (e.g., committed-fact event deltas vs. structural state-diff patches, monotonic revision/sequence numbers + resync request contract, and whether full snapshots remain supported alongside deltas during migration) with concrete options and recommendations.

## Acceptance Criteria

- [ ] Audit current `Server/src/main/proto/` state payloads, server `Messaging.updatePlayers()` emission paths, and client `GameSocket.gd` / `GameState.gd` / `GameBoard.gd` incremental-update consumers (via `omen-scout`) to measure baseline payload frequency/size and identify every state mutation surface.
- [ ] Design and obtain user approval on the delta wire contract: monotonic `base_revision`/`new_revision` sequencing, typed change operations (zone moves, card property/stat/counter/Transform updates, player resources/Health/Shield/Debt/Knowledge, phase/turn/priority/combat assignments, stack/pending prompts), and full-snapshot fallback on join, reconnect, or revision gap.
- [ ] Implement server-side authoritative delta generation & privacy filtering (scoped per viewer) integrated cleanly with `MatchExecutor` and `OMEN-EVENT-001` buffered outward publication, keeping full-snapshot emission for initial sync and reconnect/resync.
- [ ] Regenerate Java & GDScript protobuf bindings (`Scripts/protocol_schema.py --generate`) and implement client-side ordered delta application + automatic resync fallback in `GameSocket.gd`, `GameState.gd`, and `GameBoard.gd`, preserving all animations, previews, and UI controls.
- [ ] Add consolidated server, protocol, client (`suite_incremental_updates.gd`, `suite_zone_movement.gd`, delta-vs-snapshot state equivalence & reconnect/gap-resync tests), and backend integration (`Scripts/run_backend_integration.py --port 0`) regressions and verify 100% locally.
