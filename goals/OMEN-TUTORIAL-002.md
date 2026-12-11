# Goal: OMEN-TUTORIAL-002 — Implement Server-Backed Interactive Tutorial

- **Goal ID:** `OMEN-TUTORIAL-002`
- **Status:** `Planned` (registered by user 2026-12-10; P2; follows approved `OMEN-TUTORIAL-001` design & `DD-1..DD-6`)
- **Priority:** `P2`
- **Branch:** `work/omen-tutorial-002`
- **Dependencies:** `OMEN-TUTORIAL-001` (done, `44315c5`, `DD-1..DD-6` approved), `OMEN-CLIENT-UI-001` (to avoid `Client/src/Tutorial/` UI churn)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/Tutorial/`
  - `Client/src/Protocol/`
  - `Client/src/MainMenu/`
  - `Client/tests/`
  - `goals/OMEN-TUTORIAL-002.md`
- **Conflicts With (Serialize):** Any goal modifying `Server/src/main/proto/`, `Client/src/Tutorial/`, or `Client/src/Protocol/` (`OMEN-PROTO-002`, `OMEN-REVEAL-001`, `OMEN-PROTO-003`, `OMEN-CLIENT-UI-001`).

## Scope & Standing Invariants

Implement the server-backed 7-chapter interactive tutorial specified in `Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md` under the user-approved rulings (`DD-1`–`DD-6`):
1. **Additive Protocol (`Server/src/main/proto/` + `Scripts/protocol_schema.py`):** Add `GameType.TUTORIAL = 8`, `JoinQueue.tutorialScenarioId = 5`, `TutorialControl = 17`, `TutorialStateUpdate = 11` (never reuse tags; regenerate GDScript bindings via `Scripts/protocol_schema.py`).
2. **Server Tutorial Engine (`Server/`):** Implement `TutorialEndpoint` / session lifecycle, deterministic 7-chapter board checkpoints & scripted decks (31 verified cards from `Guides/omen_cards.json`), `TutorialStepGuard` (Hybrid: strict scripted Ch. 1–6; guided free-play Ch. 7), `ScriptedTutorialOpponent`, and restart/skip/chapter-select/reconnect handling.
3. **Client Tutorial UI (`Client/src/Tutorial/`):** Retire broken offline `TutorialGameSocket.gd` simulation (`DD-6`), connect to authoritative server tutorial sessions, implement adaptive responsive coach panel (380px docked left desktop / collapsible top banner mobile with unified `TouchInput` copy per `DD-3`), Chapter Selector (`DD-2`), and local `user://tutorial_progress.cfg` persistence (`DD-4`).

## Acceptance Criteria

- [ ] Additive protobuf fields/messages added without tag reuse and GDScript bindings regenerated via `Scripts/protocol_schema.py` (`--check` passes).
- [ ] All 7 tutorial chapters run deterministically against authoritative server legality (`TutorialStepGuard` in Ch. 1–6, guided free-play Ch. 7) with restart, skip, chapter-select, and reconnect covered by Server unit + local backend integration tests (`--port 0`).
- [ ] Legacy client-simulated `TutorialGameSocket.gd` retired; client tutorial UI renders cleanly on desktop & narrow/touch viewports (verified via `xvfb-run -a` viewport captures inspected locally).
- [ ] Full impacted local verification passes (`mvn -B -o test`, `Client/` headless & `xvfb-run -a` suites including `tutorial_flow`, `Scripts/run_backend_integration.py --port 0`, `Scripts/protocol_schema.py --check`, and `Scripts/` Python tests).
