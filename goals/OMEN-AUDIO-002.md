# Goal: OMEN-AUDIO-002 — Implement Client Sound Effects (Tier 1 Core + Bug Fixes)

- **Goal ID:** `OMEN-AUDIO-002`
- **Status:** `Planned` (registered by user 2026-12-10; P2; follows approved `OMEN-AUDIO-001` design & all 6 rulings)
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
1. **Tier 1 Core Audio Assets (25 cues / ~52 files):** Produce hybrid CC0 foley + procedural (`generate.py` v2) audio with `LICENSES.md` provenance and automated mastering (48 kHz mono QOA WAV `<1.0s` + stereo Ogg Vorbis `>=1.0s` stingers, ~1.5 MB budget), including restrained Knowledge/Transform/Alt-Victory faction accents.
2. **Godot 4.7.2 Audio Engine & Bug Fixes:** Configure `Master`/`SFX`/`UI`/`Gameplay`/`Stingers`/`Music` bus layout with Limiter, fix `-60 dB` non-mute volume slider bug, fix `BoardDamagePresentation.play()` player-damage double-trigger (with `SFX.observe()` headless fallback), and add `AudioStreamRandomizer` variation & cooldowns.
3. **Optional Additive Proto (`GameEndReason`):** Add additive `GameEndReason` enum on `GameEnd` in `ServerGameMessages.proto` (never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py`).

## Acceptance Criteria

- [ ] All 25 Tier 1 Core cues (~52 audio files + `LICENSES.md`) generated, mastered, and imported cleanly in Godot 4.7.2 within the `<=2.5 MB` budget.
- [ ] Audio bus layout, Limiter, mute-slider fix, `BoardDamagePresentation` double-trigger fix, and `GameEndReason` proto attribution implemented and covered by `Client/tests/sound_effects.gd`.
- [ ] Full impacted local verification passes (`Scripts/protocol_schema.py --check`, `mvn -B -o test`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
