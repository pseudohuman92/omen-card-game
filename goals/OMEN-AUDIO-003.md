# Goal: OMEN-AUDIO-003 — Original Dark Low Fantasy Soundtrack Composition & Audio Mastering

- **Goal ID:** `OMEN-AUDIO-003`
- **Status:** `Approved / Queued (Wave 13B — Parallel with PROGRESSION-001)` (requested by user 2026-12-12)
- **Priority:** `P2`
- **Branch:** `work/omen-audio-003`
- **Dependencies:** `OMEN-AUDIO-002` (done), `OMEN-COHERENCE-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Client/assets/music/`
  - `Scripts/compose_soundtrack.py`
  - `Scripts/test_soundtrack_audit.py`
  - `Guides/docs/SOUNDTRACK_GUIDE.md`
  - `Guides/README.md`
  - `goals/OMEN-AUDIO-003.md`
- **Conflicts With (Serialize):** Any goal editing `Client/assets/music/`. *(100% write-disjoint from `OMEN-PROGRESSION-001`!)*

## Scope & Standing Invariants

Compose, render, master, and wire a cohesive **Original OMEN Dark Low Fantasy Soundtrack** (seamless looping `.ogg` tracks, loudness-normalized, zero clipping, reproducible composition pipeline) fitting OMEN's atmospheric obsidian/occult/industrial-fantasy world:

1. **Cohesive 8-Track Original Score + 2 Outcome Stingers (`Client/assets/music/`):**
   - *Main Theme — "The Shattered Omen"* (Main Menu / Login: brooding low cello & brass ostinato, sparse hammered dulcimer/piano motif, dark choir pad).
   - *DeckBuilder / Store / Collection — "The Ledger & The Archive"* (calm, contemplative chamber strings, muted clockwork pulse, warm low-end ambience).
   - *Battlefield Theme I — "Ash & Iron"* (tactical mid-tempo percussion, bowed bass, metallic anvil resonance, moody tension).
   - *Battlefield Theme II — "Mycelium & Veil"* (organic low woodwinds, hypnotic polyrhythmic hand-drums, eerie harmonic swells).
   - *Battlefield Theme III — "Parallax Horizon"* (crystalline arpeggiated pulses, deep sub-bass drone, angular rhythmic shifts).
   - *High-Tension / Low-Health Layer — "Final Reckoning"* (driving percussion + urgent strings designed to crossfade seamlessly when a player drops to ≤10 Health or enters late turns; directly consumed by `OMEN-A11Y-001` adaptive audio).
   - *Draft / Sealed / Tournament Run — "The Conclave"* (focused rhythmic suspense for deckbuilding and run brackets).
   - *Victory Fanfare & Defeat Dirge* (crisp 6–10s non-looping stingers for `PostGameSummary`).
2. **Reproducible Synthesis & Mastering Pipeline (`Scripts/compose_soundtrack.py`):**
   - Compose rich multi-track MIDI/procedural arrangements rendered cleanly via installed audio tooling (`fluidsynth`/SoundFont or expressive multi-voice physical-modeling/FM/subtractive + convolution reverb DSP in Python + `ffmpeg`/`oggenc`), with seamless zero-click loop boundaries, `-16 LUFS` integrated loudness normalization, `-1.0 dBTP` true-peak ceiling, and compact `.ogg` bitrates (`128–160 kbps`, keeping total music footprint lightweight for Web/itch.io).
3. **Wire & Audit (`Scripts/test_soundtrack_audit.py` & `Guides/docs/SOUNDTRACK_GUIDE.md`):**
   - Ensure every existing music slot referenced by `MusicManager` / `AudioManager` maps to the new composed tracks with zero missing assets, document track motifs/BPM/keys/loop points in `Guides/docs/SOUNDTRACK_GUIDE.md` (linked in `Guides/README.md`), and add `Scripts/test_soundtrack_audit.py` verifying file existence, valid OGG headers, duration bounds, non-silence, and peak/clipping ceilings.

## Acceptance Criteria

- [ ] All 8 looping soundtrack tracks + 2 outcome stingers are composed, mastered (seamless loops, zero clipping, consistent loudness), and saved as lightweight `.ogg` files in `Client/assets/music/`.
- [ ] Reproducible composition script (`Scripts/compose_soundtrack.py`), automated audio audit (`Scripts/test_soundtrack_audit.py`), and `Guides/docs/SOUNDTRACK_GUIDE.md` (linked in `Guides/README.md`) are committed.
- [ ] Full local verification passes (`Scripts/test_soundtrack_audit.py`, `Scripts/client_asset_audit.py`, Client `11/11` headless suites, and `python` suite).
