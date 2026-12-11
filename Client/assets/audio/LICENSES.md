# OMEN Client Audio Asset Provenance & Licensing (`Client/assets/audio/`)

All Tier 1 Core sound effects and restrained faction Knowledge accents currently stored in `Client/assets/audio/` are **100% original procedural synthesis** generated deterministically by [`Client/assets/audio/generate.py`](generate.py) (seed `92`) and licensed under **CC0 1.0 Universal (Public Domain Dedication)** for use in the OMEN repository and distributions.

## Pipeline & Mastering Standard

- **Generator:** `Client/assets/audio/generate.py` (Python 3 stdlib DSP + PyAV Vorbis encoder, deterministic seed `92`).
- **Format Split (Approved Ruling 6):**
  - Short tactile SFX (`< 1.0 s`): **48 kHz, 16-bit mono PCM WAV** (imported by Godot 4.7.2 with `compress/mode=2` QOA).
  - Landmark stingers (`>= 1.0 s`): **48 kHz stereo Ogg Vorbis** (`~144 kbps`).
- **Mastering:** DC-offset removed, baked damped early reflections (19–41 ms), `-1.0 dBTP` true-peak ceiling, tier-matched RMS loudness (`-21` to `-11 dB`), zero-crossing fade-in/fade-out.
- **Third-Party CC0 Foley Layers:** None required for Tier 1 Core; any future Tier 2 external CC0 recordings added to this directory must be logged below with author, source URL, original filename, and CC0/license link.

## Tier 1 Core Asset Manifest (31 Logical Cues + 5 Faction Knowledge Accents = 65 Files)

| Category | Cue ID(s) | Files | Format | License / Origin |
|---|---|---|---|---|
| UI (`SFX_UI`) | `ui_confirm`, `ui_cancel`, `ui_error` | `ui_confirm_01..02.wav`, `ui_cancel_01..02.wav`, `ui_error_01..02.wav` (6) | 48 kHz mono WAV | CC0 1.0 — `generate.py` v2 |
| Card Lifecycle (`SFX_Gameplay`) | `card_draw`, `card_draw_opening`, `card_discard`, `card_reveal` | `card_draw_01..03.wav`, `card_draw_opening_01..02.wav`, `card_discard_01..02.wav`, `card_reveal_01..02.wav` (9) | 48 kHz mono WAV | CC0 1.0 — `generate.py` v2 |
| Resources (`SFX_Gameplay`) | `study`, `knowledge_gain`, `knowledge_gain_<faction>`, `debt_incur` | `study_01..02.wav`, `knowledge_gain_01..02.wav`, `knowledge_gain_{parallax,strain,covenant,ash,aegis}.wav`, `debt_incur.wav` (10) | 48 kHz mono WAV | CC0 1.0 — `generate.py` v2 |
| Card Plays (`SFX_Gameplay`) | `card_play_unit` (alias `card_play`), `card_play_asset`, `card_play_action`, `card_play_fast`, `ability_activate` | `card_play_unit_01..03.wav`, `card_play_asset_01..02.wav`, `card_play_action_01..02.wav`, `card_play_fast_01..02.wav`, `ability_activate_01..02.wav` (11) | 48 kHz mono WAV | CC0 1.0 — `generate.py` v2 |
| Combat & Damage (`SFX_Gameplay`) | `attack`, `block_declare`, `combat_clash`, `shield_absorb`, `shield_break`, `damage_unit`, `damage`, `unit_death` | `attack_01..02.wav`, `block_declare_01..02.wav`, `combat_clash_01..03.wav`, `shield_absorb_01..02.wav`, `shield_break_01..02.wav`, `damage_unit_01..03.wav`, `damage_01..03.wav`, `unit_death_01..02.wav` (19) | 48 kHz mono WAV | CC0 1.0 — `generate.py` v2 |
| Turn Transitions (`SFX_Gameplay`) | `turn_start_player`, `turn_start_opponent`, `turn_end` | `turn_start_player.wav`, `turn_start_opponent.wav`, `turn_end.wav` (3) | 48 kHz mono WAV | CC0 1.0 — `generate.py` v2 |
| Stingers (`SFX_Stingers`) | `transform_unit`, `transform_asset`, `alt_victory_generic`, `victory`, `defeat` | `transform_unit_01..02.ogg`, `transform_asset_01..02.ogg`, `alt_victory_generic.ogg`, `victory.ogg`, `defeat.ogg` (7) | 48 kHz stereo OGG | CC0 1.0 — `generate.py` v2 |
