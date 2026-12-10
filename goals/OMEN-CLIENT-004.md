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

- [x] Consolidate `SelectionState` list/discard popup initialization (`Client/src/GlobalScripts/SelectionState.gd`).
- [x] Simplify `GameState` action availability checks and remove obsolete commented localhost configuration (`Client/src/GlobalScripts/GameState.gd`).
- [x] Evaluate removal of `SocketTransport.connect_peer` pure delegation wrapper while preserving endpoint lifecycle across `GameSocket.gd`, `ServerSocket.gd`, and `DraftSocket.gd` (removed pure 1-line wrapper; call sites use `_client.connect_to_url(...)` directly).
- [x] Simplify `SoundEffects` ID mapping and membership loops using native `Array.map`/`any` where supported in Godot 4.7.2 (`Client/src/GlobalScripts/SoundEffects.gd`).
- [ ] Verify all call sites, add/preserve consolidated regressions (preserving all existing assertions), and pass local headless client suites, audio shutdown (`sound_effects`), graphical (`xvfb-run -a`), and local standalone backend integration (`Scripts/run_backend_integration.py --port 0`).

## Local Verification (2026-12-10)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --root /tmp/omen-wt/omen-client-004 --suite all --import-first`:
  - `client:sound_effects` (headless): PASS (`Sound checks: 74; failures: 0`)
  - `client:incremental_updates` (headless): PASS
  - `client:card_ui_controls` (headless): PASS
  - `client:draft_builder` (headless): PASS
  - `client:regression` (headless): `142/145` passed; `3` known pre-existing `wss://127.0.0.1` TLS loopback handshake failures (`Godot WebSocket handshake completes`, `Endpoint handshake completes` x2)
  - `client:zone_movement` (headless): `37/39` passed; `2` pre-existing `main` combat impact sequencing failures from `8da7bdb` (`Combat damage starts one impact at a time`, `The second combat card animates after the first`)
  - `client:tutorial_flow` (headless): FAIL (`Step 43 has no usable target: unit:finisher` after `resolve_trick_combat`, pre-existing `8da7bdb` lethal combat timing on `main`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --root /tmp/omen-wt/omen-client-004 --suite sound_effects --graphical` (`xvfb-run -a`): PASS (`Sound checks: 74; failures: 0`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-client-004 --scenario full`: `import=passed`, `server=passed`, `checks=6; failures=2` (`profile_login`, `collection_decode`) due to pre-existing `wss://127.0.0.1` TLS loopback mismatch (`ERROR: TLS handshake error: -29184` / `mbedtls error: returned -0x7200` against Jetty `HTTP/1.1` connector).
- Zero new failures across all suites.
