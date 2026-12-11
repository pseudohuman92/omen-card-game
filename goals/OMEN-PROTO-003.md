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
- [ ] Design and obtain user approval on the delta wire contract: monotonic `base_revision`/`new_revision` sequencing, typed change operations (zone moves, card property/stat/counter/Transform updates, player resources/Health/Shield/Debt/Knowledge, phase/turn/priority/combat assignments, stack/pending prompts), and full-snapshot fallback on join, reconnect, or revision gap. *(Design complete in `Guides/docs/DELTA_SYNC_WIRE_CONTRACT.md`; **awaiting explicit user sign-off on Design Decisions 1–5**.)*
- [ ] Implement server-side authoritative delta generation & privacy filtering (scoped per viewer) integrated cleanly with `MatchExecutor` and `OMEN-EVENT-001` buffered outward publication, keeping full-snapshot emission for initial sync and reconnect/resync.
- [ ] Regenerate Java & GDScript protobuf bindings (`Scripts/protocol_schema.py --generate`) and implement client-side ordered delta application + automatic resync fallback in `GameSocket.gd`, `GameState.gd`, and `GameBoard.gd`, preserving all animations, previews, and UI controls.
- [ ] Add consolidated server, protocol, client (`suite_incremental_updates.gd`, `suite_zone_movement.gd`, delta-vs-snapshot state equivalence & reconnect/gap-resync tests), and backend integration (`Scripts/run_backend_integration.py --port 0`) regressions and verify 100% locally.

## Phase 1 Audit Summary & Escalated Design Decisions (2026-12-11)

- **Design Spec:** `Guides/docs/DELTA_SYNC_WIRE_CONTRACT.md` (zero edits to `Server/`, `Client/`, `Scripts/`, or `GOALS.md` in Phase 1).
- **Baseline Metrics:** Typical `CardP` is ~299 B (~543 B with 6 target candidates); full `GameStateP` snapshots grow from ~2.1 KB (T1) → ~9.2 KB (T5) → ~19.1 KB (T10) per player (~61% static `discardPile` cards by T10), emitted 24–40 times/turn (~2.5–4.0 MB/10-turn match). Projected delta traffic: ~140–1,200 B/update (**~85–95% wire reduction**).
- **Awaiting Explicit User Approval Before Phase 2:**
  1. **Delta Generation Model:** Per-viewer structural state-diff against last published `GameStateP` *(recommended)* vs. direct `OMEN-EVENT-001` `TypedFacts` translation.
  2. **Revision Sequencing & Gap Resync:** Per-viewer monotonic `uint64` revision + control-lane `ClientGameMessage.RequestResync` (`tag 17`) *(recommended)* vs. match-global revision or reconnect-on-gap.
  3. **Migration / Coexistence:** Permanent dual-mode coexistence (`UpdateGameStateP` for join/reconnect/resync/≥85% fallback + `ApplyGameStateDeltaP` `tag 11` for routine updates with kill switch) *(recommended)* vs. delta-only cutover.
  4. **Decision Prompts & `RevealCards`:** Keep full `GameStateP` (with `revision = 10`) embedded in prompts, `RevealCards`, and `GameEnd` *(recommended)* vs. delta-only prompts.
  5. **`CardPatchOp` Granularity & `Player.debt`:** Field-level `CardPatchOp` + additive `Player.debt = 17` *(recommended)* vs. whole-`CardP` upserts and deferring `debt`.
- **Phase 1 Local Verification:** `python3 -B -W error -m unittest discover -s Scripts -v` (77/77 pass).

