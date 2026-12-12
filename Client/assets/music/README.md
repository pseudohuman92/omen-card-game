# OMEN — Original Dark Low Fantasy Soundtrack

This directory contains OMEN's 10 original, deterministically synthesized Dark Low Fantasy soundtrack assets (8 seamless looping themes + 2 non-looping outcome stingers), mastered at **48 kHz stereo** (`-15.0` to `-17.0 LUFS`, peak `<= -3.0 dBFS`, zero-click loop boundaries, **5.76 MB** total).

## Track Listing

| File | Title | Role | Key | BPM | Loop |
| --- | --- | --- | --- | ---: | --- |
| `omen_dead_signal.ogg` | *The Shattered Omen* | Main Theme (Main Menu / Default) | D Phrygian | 78 | `true` |
| `omen_ledger_archive.ogg` | *The Ledger & The Archive* | DeckBuilder / Store / Collection | A Dorian | 84 | `true` |
| `omen_ash_and_iron.ogg` | *Ash & Iron* | Battlefield Theme I | E Phrygian | 104 | `true` |
| `omen_mycelium_veil.ogg` | *Mycelium & Veil* | Battlefield Theme II | C# Minor | 92 | `true` |
| `omen_parallax_horizon.ogg` | *Parallax Horizon* | Battlefield Theme III | F# Dorian | 110 | `true` |
| `omen_final_reckoning.ogg` | *Final Reckoning* | High-Tension / Low-Health Layer | D Phrygian | 124 | `true` |
| `omen_the_conclave.ogg` | *The Conclave* | Draft / Sealed / Tournament Run | G Minor | 96 | `true` |
| `omen_sanctum_codex.ogg` | *The Sanctum* | Lore Codex / Quiet Ambience | B Phrygian | 68 | `true` |
| `omen_victory_fanfare.ogg` | *Victory Fanfare* | Post-Game Victory Stinger (8.5s) | D Minor → D Major | 96 | `false` |
| `omen_defeat_dirge.ogg` | *Defeat Dirge* | Post-Game Defeat Stinger (8.5s) | D Phrygian | 72 | `false` |

## Regeneration & Documentation

- Full musical specification, mastering standards, and adaptive mapping: [`Guides/docs/SOUNDTRACK_GUIDE.md`](../../../Guides/docs/SOUNDTRACK_GUIDE.md)
- Reproducible multi-track composer: [`Scripts/compose_soundtrack.py`](../../../Scripts/compose_soundtrack.py)
- Automated audio audit: [`Scripts/test_soundtrack_audit.py`](../../../Scripts/test_soundtrack_audit.py)
- Legacy single-track prototype preserved for provenance: `generate.py`

```sh
python3 Scripts/compose_soundtrack.py
timeout 90s godot --headless --editor --path Client --import --quit
python3 -m unittest Scripts/test_soundtrack_audit.py
```
