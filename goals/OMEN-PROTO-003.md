# Goal: OMEN-PROTO-003 — Delta / Change-Based Server-to-Client Game State Communication

- **Goal ID:** `OMEN-PROTO-003`
- **Status:** `In Progress (Phase 2)` (user approved all 5 recommendations 2026-12-11: structural per-viewer diff, monotonic `revision` + `RequestResync`, permanent dual-mode coexistence w/ kill switch, full `GameStateP` in prompts/`RevealCards`/`GameEnd`, field-level `CardPatchOp` + `Player.debt`)
- **Priority:** `P2`
- **Branch:** `work/omen-proto-003`
- **Dependencies:** `OMEN-PROTO-001` (done), `OMEN-ENGINE-001` (done), `OMEN-EVENT-001` (committed facts & buffered outward messaging), `OMEN-PROTO-002` (serialize protobuf schema edits)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Opus 5.5 -> Sonnet 5.5` (`omen-scout` `model: flash` for protocol & `GameBoard` update-path audit)
- **Declared Write Prefixes:**
  - `Guides/docs/DELTA_SYNC_WIRE_CONTRACT.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/GlobalScripts/GameState.gd`
  - `Client/src/GlobalScripts/GameStateDeltaApplier.gd`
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

- [x] Audit current `Server/src/main/proto/` state payloads, server `Messaging.updatePlayers()` emission paths, and client `GameSocket.gd` / `GameState.gd` / `GameBoard.gd` incremental-update consumers to measure baseline payload frequency/size and identify every state mutation surface. *(Completed 2026-12-11 in `Guides/docs/DELTA_SYNC_WIRE_CONTRACT.md`.)*
- [x] Design and obtain user approval on the delta wire contract: monotonic `base_revision`/`new_revision` sequencing, typed change operations (zone moves, card property/stat/counter/Transform updates, player resources/Health/Shield/Debt/Knowledge, phase/turn/priority/combat assignments, stack/pending prompts), and full-snapshot fallback on join, reconnect, or revision gap. *(Approved 2026-12-11; proto tags cleanly shifted to `ServerGameMessage = 12` / `ClientGameMessage = 18` to preserve `OMEN-TUTORIAL-002` tags `11` / `17`.)*
- [x] Implement server-side authoritative delta generation & privacy filtering (scoped per viewer) integrated cleanly with `MatchExecutor` and `OMEN-EVENT-001` buffered outward publication, keeping full-snapshot emission for initial sync and reconnect/resync. *(`GameStateDeltaBuilder.java`, `Messaging.java`, `Player.java`, `Game.java`, `GameServer.java`.)*
- [x] Regenerate Java & GDScript protobuf bindings (`Scripts/protocol_schema.py --generate`) and implement client-side ordered delta application + automatic resync fallback in `GameSocket.gd`, `GameState.gd`, and `GameBoard.gd`, preserving all animations, previews, and UI controls. *(`GameStateDeltaApplier.gd`, `GameSocket.gd`, `GameBoard.gd`, `Client/src/proto/*.gd`.)*
- [x] Add consolidated server, protocol, client (`suite_incremental_updates.gd`, `suite_zone_movement.gd`, delta-vs-snapshot state equivalence & reconnect/gap-resync tests), and backend integration (`Scripts/run_backend_integration.py --port 0`) regressions and verify 100% locally.

## Phase 2 Implementation & Verification Summary (2026-12-11)

- **Exact Proto Tags Used (zero reuse):**
  - `Types.Player.debt = 17`, `Types.GameStateP.revision = 10`, plus `DeltaSide`, `DeltaZone`, `Int32ValueP`, `BoolValueP`, `StringValueP`, `StringListP`, `CounterListP`, `KeywordListP`, `KnowledgeListP`, `MatchHeaderDelta`, `CombatRosterDelta`, `PlayerDelta`, `CardPatchOp`, `CardUpsertOp`, `CardMoveOp`, `CardRemoveOp`, `ZoneReorderOp`, `StateDeltaOp`, `GameStateDeltaP`.
  - `ServerGameMessages.ServerGameMessage.applyGameStateDeltaP = 12` (preserving `tutorialStateUpdate = 11`).
  - `ClientGameMessages.ClientGameMessage.requestResync = 18` (preserving `tutorialControl = 17`).
- **Server & Client Highlights:**
  - `GameStateDeltaBuilder.java` + `Messaging.java`: per-viewer monotonic `uint64` revision, structural diff against last published viewer-filtered snapshot (100% `OMEN-REVEAL-001` privacy by construction), `>=85%` full-snapshot fallback, `-Dvisitor.proto.deltaEnabled=true` kill switch, reconnect-safe full `lastMessages`, control-lane `RequestResync` (`resyncPlayer`), `OMEN-EVENT-001` `abortBufferedOutboundMessages()` baseline reset, and full snapshots preserved for `AiPlayer` and scripted tutorial opponent.
  - `GameStateDeltaApplier.gd` + `GameSocket.gd` + `GameBoard.gd`: O(ops) cross-module structural shallow clone (preserving distinct `_presented_state` vs. `new_state` for `BoardDamageEvents` & `SFX.observe()`), live `Player.debt` wiring into `InformationPanel` Debt badge, stale-duplicate ignore, and automatic `RequestResync` on revision gap or apply error.
  - **Measured Wire Savings:** Verified `>=80%` wire-byte reduction on late-game pass updates (and `<60%` aggregate bytes across early-game study/play/pass/debt sequences) in `DeltaSyncProtocolTest`.
- **Local Verification (100% Pass):**
  - `python3 Scripts/protocol_schema.py --check` — PASS
  - `python3 -B -W error -m unittest discover -s Scripts -v` — 77/77 PASS
  - `run_quiet_tests.py server --root /tmp/omen-wt/omen-proto-003` (`mvn -B -o test`) — 1403/1403 PASS (0 failures, 0 errors, 0 skipped; includes 8/8 `DeltaSyncProtocolTest`)
  - `run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-proto-003` — 11/11 headless suites PASS (incl. `incremental_updates`, `zone_movement`, `sound_effects`, `tutorial_flow`, `card_ui_controls`)
  - `run_quiet_tests.py integration --root /tmp/omen-wt/omen-proto-003` (`--port 0`) — 120/120 checks PASS (0 failures, 66.1s; full PvP, 80-turn natural deck-out, AI reconnect, and AI draft over live deltas)


