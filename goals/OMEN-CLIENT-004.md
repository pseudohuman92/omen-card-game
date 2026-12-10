# Goal: OMEN-CLIENT-004 — Client Simplification Follow-Up

- **Goal ID:** `OMEN-CLIENT-004`
- **Status:** `Active` (authorized by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-client-004`
- **Dependencies:** `OMEN-CLIENT-003` (complete), `OMEN-QA-001` (complete)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (`subagent: flash`)
- **Declared Write Prefixes:**
  - `Client/src/GlobalScripts/SelectionState.gd`
  - `Client/src/GlobalScripts/GameState.gd`
  - `Client/src/GlobalScripts/SocketTransport.gd`
  - `Client/src/GlobalScripts/SoundEffects.gd`
  - `Client/src/GameSocket.gd`
  - `Client/src/ServerSocket.gd`
  - `Client/src/Draft/DraftSocket.gd`
  - `Client/tests/sound_effects.gd`
  - `goals/OMEN-CLIENT-004.md`
- **Parallelism:** Disjoint from `OMEN-CLIENT-TOUCH-001` (`Client/src/Cards/`, `GameBoard/`, `DeckBuilder/`, `MainMenu/`), `OMEN-ART-QA-002` (`Scripts/`), and Server goals (`OMEN-ENGINE-001`, `OMEN-CARDS-001`).

## Scope & Acceptance Criteria

Behavior-preserving Ponytail audit follow-up (keep completed `OMEN-CLIENT-003` closed; no behavioral regressions or protocol changes):

- [ ] Consolidate `SelectionState` list/discard popup initialization (`Client/src/GlobalScripts/SelectionState.gd`).
- [ ] Simplify `GameState` action availability checks and remove obsolete commented localhost configuration (`Client/src/GlobalScripts/GameState.gd`).
- [ ] Evaluate removal of `SocketTransport.connect_peer` pure delegation wrapper while preserving endpoint lifecycle across `GameSocket.gd`, `ServerSocket.gd`, and `DraftSocket.gd`.
- [ ] Simplify `SoundEffects` ID mapping and membership loops using native `Array.map`/`any` where supported in Godot 4.7.2 (`Client/src/GlobalScripts/SoundEffects.gd`).
- [ ] Verify all call sites, add/preserve consolidated regressions (preserving all existing assertions), and pass local headless client suites, audio shutdown (`sound_effects`), graphical (`xvfb-run -a`), and local standalone backend integration (`Scripts/run_backend_integration.py --port 0`).
