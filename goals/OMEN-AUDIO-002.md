# Goal: OMEN-AUDIO-002 — Implement Client Sound Effects (Tier 1 Core + Bug Fixes)

- **Goal ID:** `OMEN-AUDIO-002`
- **Status:** `Completed (Verified Locally)` (2026-12-11; Tier 1 Core + 5 faction Knowledge accents + all 6 approved rulings implemented and verified on `work/omen-audio-002`)
- **Priority:** `P2`
- **Branch:** `work/omen-audio-002`
- **Dependencies:** `OMEN-AUDIO-001` (done, `bddad20`, all 6 decisions approved)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/assets/audio/`
  - `Client/src/GlobalScripts/SoundEffects.gd`
  - `Client/src/GameBoard/`
  - `Client/default_bus_layout.tres`
  - `Client/tests/sound_effects.gd`
  - `Server/src/main/proto/ServerGameMessages.proto`
  - `Client/src/proto/`
  - `goals/OMEN-AUDIO-002.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/` or `Client/src/GameBoard/` (`OMEN-PROTO-002`, `OMEN-REVEAL-001`, `OMEN-CLIENT-UI-001`).

## Scope & Standing Invariants

Implement Tier 1 Core of `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md` under all 6 user-approved rulings (`goals/OMEN-AUDIO-001.md`):
1. **Tier 1 Core Audio Assets (31 logical cues + 5 restrained faction Knowledge accents = 65 files):** Deterministic procedural synthesis & mastering (`Client/assets/audio/generate.py` v2, seed `92`) with `Client/assets/audio/LICENSES.md` provenance (`58` 48 kHz mono 16-bit WAV `< 1.0 s` for Godot QOA import + `7` 48 kHz stereo Ogg Vorbis `>= 1.0 s` stingers; **`1.86 MB`** / `1,951,848` bytes total raw on disk, well under the `<= 2.5 MB` budget; `-1.0 dBTP` ceiling).
2. **Godot 4.7.2 Audio Engine & Bug Fixes:** Added `Client/default_bus_layout.tres` (`Master` with `AudioEffectLimiter`, `SFX`, `SFX_UI`, `SFX_Gameplay`, `SFX_Stingers`, `Music`), fixed `-60 dB` non-mute volume slider bug in `OptionsMenu.gd` (`AudioServer.set_bus_mute`), fixed `BoardDamagePresentation.play()` player-damage double-trigger (with `SFX.observe()` headless fallback), and upgraded `SoundEffects.gd` with `AudioStreamRandomizer`, per-cue cooldowns, stinger ducking, focus-out mute, typed card-play/combat/shield/transform/turn/faction-knowledge cues, and `card_reveal` / `ui_cancel` wiring.
3. **Additive Proto (`GameEndReason`):** Added `enum GameEndReason` + `GameEnd.reason = 3` in `Server/src/main/proto/ServerGameMessages.proto`, regenerated GDScript via `Scripts/protocol_schema.py --generate`, wired server `GameEnd` emission cleanly (`Messaging.java`, `Events.java`, `Turns.java`, `Actions.java`, `Game.java`, `Player.java`, `GameServer.java`, `MatchReplayVerifier.java`) preserving 2-arg `gameEnd(UUID, boolean)` subclass override compatibility, and routed `GAME_END_ALT_VICTORY` / `victory` / `defeat` in `GameSocket.gd` + `SoundEffects.gd`.

## Acceptance Criteria

- [x] All 25+ Tier 1 Core cues (31 Tier 1 cues + 5 restrained faction Knowledge accents = 65 audio files + `LICENSES.md`) generated, mastered, and imported cleanly in Godot 4.7.2 within the `<=2.5 MB` budget (`1.86 MB` raw).
- [x] Audio bus layout, Limiter, mute-slider fix, `BoardDamagePresentation` double-trigger fix, and `GameEndReason` proto attribution implemented and covered by `Client/tests/sound_effects.gd` (`201` checks, `0` failures).
- [x] Full impacted local verification passes (`Scripts/protocol_schema.py --check`, `mvn -B -o test`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Local Verification (2026-12-11)

- `godot --headless --editor --path Client --import --quit` → **PASS** (`65` audio `.import` files generated, 0 audio warnings/errors).
- `python3 Scripts/protocol_schema.py --check` → **PASS**.
- `python3 -B -W error -m unittest discover -s Scripts -v` → **PASS** (`77` tests, `0` failures, `0` errors).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-audio-002` (`mvn -B -o test`) → **PASS** (`1369` tests, `0` failures, `0` errors, `0` skipped).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-audio-002` → **PASS** (`11/11` headless suites; `sound_effects`: `201` checks, `0` failures).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-audio-002` (`--port 0`) → **PASS** (`120` checks, `0` failures).
