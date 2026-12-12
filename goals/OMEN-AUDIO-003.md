# Goal: OMEN-AUDIO-003 — Original Dark Low Fantasy Soundtrack Composition & Audio Mastering

- **Goal ID:** `OMEN-AUDIO-003`
- **Status:** `Completed (Ready for Merge — Verified Locally 2026-12-12)` (requested by user 2026-12-12)
- **Priority:** `P2`
- **Branch:** `work/omen-audio-003`
- **Dependencies:** `OMEN-AUDIO-002` (done), `OMEN-COHERENCE-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Client/assets/music/`
  - `Scripts/compose_soundtrack.py`
  - `Scripts/test_soundtrack_audit.py`
  - `Scripts/README.md`
  - `Guides/docs/SOUNDTRACK_GUIDE.md`
  - `Guides/README.md`
  - `goals/OMEN-AUDIO-003.md`
- **Conflicts With (Serialize):** Any goal editing `Client/assets/music/`. *(100% write-disjoint from `OMEN-PROGRESSION-001`!)*

## Scope & Standing Invariants

Compose, render, master, and wire a cohesive **Original OMEN Dark Low Fantasy Soundtrack** (seamless looping `.ogg` tracks, loudness-normalized, zero clipping, reproducible composition pipeline) fitting OMEN's atmospheric obsidian/occult/industrial-fantasy world:

1. **Cohesive 8-Track Original Score + 2 Outcome Stingers (`Client/assets/music/`):**
   - *Main Theme — "The Shattered Omen"* (`omen_dead_signal.ogg`, D Phrygian, 78 BPM, 98.46s, `loop=true`)
   - *DeckBuilder / Store / Collection — "The Ledger & The Archive"* (`omen_ledger_archive.ogg`, A Dorian, 84 BPM, 68.57s, `loop=true`)
   - *Battlefield Theme I — "Ash & Iron"* (`omen_ash_and_iron.ogg`, E Phrygian, 104 BPM, 73.85s, `loop=true`)
   - *Battlefield Theme II — "Mycelium & Veil"* (`omen_mycelium_veil.ogg`, C# Minor, 92 BPM, 62.61s, `loop=true`)
   - *Battlefield Theme III — "Parallax Horizon"* (`omen_parallax_horizon.ogg`, F# Dorian, 110 BPM, 61.09s, `loop=true`)
   - *High-Tension / Low-Health Layer — "Final Reckoning"* (`omen_final_reckoning.ogg`, D Phrygian, 124 BPM, 46.45s, `loop=true`; ready for `OMEN-A11Y-001` adaptive crossfading)
   - *Draft / Sealed / Tournament Run — "The Conclave"* (`omen_the_conclave.ogg`, G Minor, 96 BPM, 60.00s, `loop=true`)
   - *Lore Codex / Quiet Menu Ambience — "The Sanctum"* (`omen_sanctum_codex.ogg`, B Phrygian, 68 BPM, 70.59s, `loop=true`)
   - *Victory Fanfare & Defeat Dirge* (`omen_victory_fanfare.ogg` 8.50s, `omen_defeat_dirge.ogg` 8.50s, `loop=false`)
2. **Reproducible Synthesis & Mastering Pipeline (`Scripts/compose_soundtrack.py`):**
   - Deterministic 48 kHz stereo multi-voice Dark Low Fantasy DSP composer (bowed strings, low brass, formant-filtered dark choir, hammered dulcimer, breathy woodwinds, pizzicato, crystalline FM arps, war/hand drums, anvil, timpani, iron bells) + circular stereo reverb + ITU-R BS.1770 K-weighted LUFS mastering (`-15.0` to `-17.0 LUFS`, peak `-3.0` to `-5.3 dBFS`, `0.000000` seam delta) + `ffmpeg libvorbis -q:a 3.5` encoding (**5.76 MB** total across all 10 `.ogg` assets).
3. **Wire & Audit (`Scripts/test_soundtrack_audit.py` & `Guides/docs/SOUNDTRACK_GUIDE.md`):**
   - Preserved canonical `res://assets/music/omen_dead_signal.ogg` preload in `SoundEffects.gd`, generated & verified Godot `.ogg.import` metadata (`loop=true` on 8 loops, `loop=false` on 2 stingers), documented full score in `Guides/docs/SOUNDTRACK_GUIDE.md` (indexed in `Guides/README.md` and `Scripts/README.md`), and added `Scripts/test_soundtrack_audit.py`.

## Acceptance Criteria

- [x] All 8 looping soundtrack tracks + 2 outcome stingers are composed, mastered (seamless loops, zero clipping, consistent loudness), and saved as lightweight `.ogg` files in `Client/assets/music/`.
- [x] Reproducible composition script (`Scripts/compose_soundtrack.py`), automated audio audit (`Scripts/test_soundtrack_audit.py`), and `Guides/docs/SOUNDTRACK_GUIDE.md` (linked in `Guides/README.md`) are committed.
- [x] Full local verification passes (`Scripts/test_soundtrack_audit.py`, `Scripts/client_asset_audit.py`, Client `11/11` headless suites, and `python` suite).

## Local Verification Log (2026-12-12)

- `python3 Scripts/compose_soundtrack.py`: 10/10 tracks rendered, **5.76 MB** total, `-15.0` to `-17.0 LUFS`, peak `-3.0` to `-5.3 dBFS`, seam `0.000000`.
- `python3 -m unittest -v Scripts/test_soundtrack_audit.py`: **5/5 PASS**.
- `python3 Scripts/client_asset_audit.py`: **0 missing icons / 0 asset audit regressions**.
- `python3 .agents/scripts/goal_ctl.py verify OMEN-AUDIO-003 --cwd /tmp/omen-wt/omen-audio-003`: **VERIFY_COMPLETE | status=PASS** (`python(test_*.py)` 120 tests / 0 failures / 0 errors / 1 skipped; Client `11/11` headless suites PASS: `regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`).
