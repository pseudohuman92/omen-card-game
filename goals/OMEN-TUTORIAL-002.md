# Goal: OMEN-TUTORIAL-002 — Implement Server-Backed Interactive Tutorial

- **Goal ID:** `OMEN-TUTORIAL-002`
- **Status:** `Ready for Merge` (implemented on `work/omen-tutorial-002` under approved `DD-1..DD-6`; all server, client, protocol, integration, and `xvfb-run` visual checks passed locally on 2026-12-11)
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

- [x] Additive protobuf fields/messages added without tag reuse and GDScript bindings regenerated via `Scripts/protocol_schema.py` (`--check` passes).
- [x] All 7 tutorial chapters run deterministically against authoritative server legality (`TutorialStepGuard` in Ch. 1–6, guided free-play Ch. 7) with restart, skip, chapter-select, and reconnect covered by Server unit + local backend integration tests (`--port 0`).
- [x] Legacy client-simulated `TutorialGameSocket.gd` retired; client tutorial UI renders cleanly on desktop & narrow/touch viewports (verified via `xvfb-run -a` viewport captures inspected locally).
- [x] Full impacted local verification passes (`mvn -B -o test`, `Client/` headless & `xvfb-run -a` suites including `tutorial_flow`, `Scripts/run_backend_integration.py --port 0`, `Scripts/protocol_schema.py --check`, and `Scripts/` Python tests).

## Local Verification (2026-12-11)

- `python3 Scripts/protocol_schema.py --check`: **PASS** (0 errors; GDScript bindings regenerated from `Server/src/main/proto/`).
- `python3 -B -W error -m unittest discover -s Scripts -v`: **77 / 77 PASSED** (`OK`, 6.69s).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-tutorial-002` (`mvn -B -o test`): **1383 / 1383 PASSED** (0 failures, 0 errors, 0 skipped, 59.7s; includes `TutorialFlowTest` 9/9 covering all 7 chapters, Hybrid guard, restart/jump/reconnect/skip, and idle-TTL eviction).
- All 11 Client headless suites via `run_quiet_tests.py client --suite <name>`: **11 / 11 PASSED** (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow` 26/26 checks, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`).
- `python3 Scripts/run_backend_integration.py --root /tmp/omen-wt/omen-tutorial-002 --port 0 --report /tmp/omen-int-diag/report.json`: **PASS** (`import=passed`, `server=passed`, **120 / 120 checks**, 0 failures).
- Visual evidence (`xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client res://tests/tutorial_flow.tscn`, saved under `/tmp/omen-tutorial-check/`, not committed):
  - `desktop_coach_1920x1080.png`: Dark Low Fantasy 380px docked left coach panel clears `GamePhaseIndicator` with zero overlap.
  - `desktop_chapter_selector.png`: Centered 7-chapter selector modal with `[DONE]` completion marker and brass highlight.
  - `mobile_banner_900x720.png`: Adaptive collapsible top-edge banner with `HIDE`/`CHAPTERS` controls and zero phase-bar overlap.
