# Client Audio Assets

This directory contains OMEN's Tier 1 Core client sound effects and restrained faction Knowledge accents (see `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md` and `LICENSES.md`).

- **Short SFX (`< 1.0 s`):** 48 kHz, 16-bit mono PCM `.wav` (imported by Godot 4.7.2 with QOA compression).
- **Landmark Stingers (`>= 1.0 s`):** 48 kHz stereo Ogg Vorbis `.ogg`.
- **Regeneration:** Run `python3 Client/assets/audio/generate.py` followed by `godot --headless --editor --path Client --import --quit`.
