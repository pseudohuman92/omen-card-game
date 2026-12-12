# OMEN Original Soundtrack Guide (`OMEN-AUDIO-003`)

- **Status:** Implemented & Audited (`OMEN-AUDIO-003`)
- **Format:** 48 kHz, 16-bit-equivalent stereo Ogg Vorbis (`libvorbis`, `-q:a 3.5`, ~112–128 kbps)
- **Asset Directory:** `Client/assets/music/`
- **Reproducible Pipeline:** [`Scripts/compose_soundtrack.py`](../../Scripts/compose_soundtrack.py)
- **Automated Audit:** [`Scripts/test_soundtrack_audit.py`](../../Scripts/test_soundtrack_audit.py)
- **Companion Audio Spec:** [`CLIENT_SOUND_EFFECTS_DESIGN.md`](CLIENT_SOUND_EFFECTS_DESIGN.md)

---

## 1. Aesthetic & Harmonic Direction

OMEN's score extends the **Dark Low Fantasy** tonal pillar established in `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md`:

- **Modal Gravity:** Anchored around **D Phrygian** (`D–Eb–F–G–A–Bb–C`) for the Main Theme, High-Tension Layer, and Outcome Stingers, with distinct neighboring modes (**A Dorian**, **E Phrygian**, **C# Minor**, **F# Dorian**, **G Minor**, **B Phrygian**) giving each screen and battlefield biome an unmistakable identity without breaking cohesion.
- **Physical & Orchestral Palette:** Multi-voice detuned bowed strings (cello/viola/spiccato ostinatos with rosin friction), dynamic low brass swells, formant-filtered dark cathedral choir, stiff-string hammered dulcimer, breathy low woodwinds, woody pizzicato bass, crystalline FM arpeggios, war drums, polyrhythmic hand drums, damped metallic anvils, clockwork escapement ticks, and liturgical iron bells.
- **Mix Headroom for Gameplay:** All tracks are mastered with controlled upper-midrange density so card-play, combat impact, and UI cues on `SFX_Gameplay` / `SFX_UI` remain crisp and intelligible during long sessions.

---

## 2. Complete Track Inventory & Musical Metadata

Total soundtrack footprint: **5.76 MB** across **10 `.ogg` assets** (8 seamless looping themes + 2 non-looping outcome stingers).

| # | Filename (`Client/assets/music/`) | Title | Scene / Adaptive Role | Key / Mode | BPM | Grid (Bars / Beats) | Loop | Duration | Integrated LUFS | Master Peak | Size |
|---:|---|---|---|---|---:|---|---|---:|---:|---:|---:|
| 1 | `omen_dead_signal.ogg` | *The Shattered Omen* | Main Theme (Main Menu / Login / Canonical Default) | D Phrygian | 78 | 32 bars (128 beats, 4/4) | `true` | 98.46s | -16.0 LUFS | -4.7 dBFS | 1075.7 KB |
| 2 | `omen_ledger_archive.ogg` | *The Ledger & The Archive* | DeckBuilder / Cosmetics Store / Collection | A Dorian | 84 | 24 bars (96 beats, 4/4) | `true` | 68.57s | -16.0 LUFS | -3.6 dBFS | 764.5 KB |
| 3 | `omen_ash_and_iron.ogg` | *Ash & Iron* | Battlefield Theme I (Ash & Aegis Industrial) | E Phrygian | 104 | 32 bars (128 beats, 4/4) | `true` | 73.85s | -16.0 LUFS | -4.5 dBFS | 658.0 KB |
| 4 | `omen_mycelium_veil.ogg` | *Mycelium & Veil* | Battlefield Theme II (Strain & Covenant Occult) | C# Minor | 92 | 24 bars (96 beats, 4/4) | `true` | 62.61s | -16.0 LUFS | -3.2 dBFS | 665.9 KB |
| 5 | `omen_parallax_horizon.ogg` | *Parallax Horizon* | Battlefield Theme III (Parallax Crystalline) | F# Dorian | 110 | 28 bars (112 beats, 4/4) | `true` | 61.09s | -16.0 LUFS | -3.0 dBFS | 700.0 KB |
| 6 | `omen_final_reckoning.ogg` | *Final Reckoning* | High-Tension / Low-Health Adaptive Layer (`<=10` Health / Late Turns) | D Phrygian | 124 | 24 bars (96 beats, 4/4) | `true` | 46.45s | -15.5 LUFS | -5.3 dBFS | 475.9 KB |
| 7 | `omen_the_conclave.ogg` | *The Conclave* | Draft / 6-Pack Sealed / Tournament Run / Sideboard | G Minor | 96 | 24 bars (96 beats, 4/4) | `true` | 60.00s | -16.0 LUFS | -5.0 dBFS | 647.4 KB |
| 8 | `omen_sanctum_codex.ogg` | *The Sanctum* | Lore Codex / Tutorial / Quiet Menu Ambience | B Phrygian | 68 | 20 bars (80 beats, 4/4) | `true` | 70.59s | -17.0 LUFS | -5.2 dBFS | 725.1 KB |
| 9 | `omen_victory_fanfare.ogg` | *Victory Fanfare* | `PostGameSummary` Victory Outcome Stinger | D Minor → D Major | 96 | 4 bars (16 beats) | `false` | 8.50s | -15.0 LUFS | -4.9 dBFS | 89.5 KB |
| 10 | `omen_defeat_dirge.ogg` | *Defeat Dirge* | `PostGameSummary` Defeat Outcome Stinger | D Phrygian | 72 | 3 bars (12 beats) | `false` | 8.50s | -15.5 LUFS | -3.8 dBFS | 94.1 KB |

---

## 3. Per-Track Arrangement & Instrumentation Notes

1. **`omen_dead_signal.ogg` — *The Shattered Omen***: Preserves the canonical `res://assets/music/omen_dead_signal.ogg` slot loaded by `Client/src/GlobalScripts/SoundEffects.gd` while upgrading it into a full multi-section dark orchestral arrangement: subterranean D1 drone, bowed cello + low brass ostinato, dark cathedral choir pads, hammered dulcimer Phrygian motif (`D–Eb–A–F`), restrained industrial percussion entering bars 8–28, and liturgical iron bells.
2. **`omen_ledger_archive.ogg` — *The Ledger & The Archive***: Contemplative A Dorian chamber strings, muted clockwork escapement ticks, walking pizzicato bass, dulcimer arpeggios, and a lyrical solo viola melody designed for fatigue-free deckbuilding and collection browsing.
3. **`omen_ash_and_iron.ogg` — *Ash & Iron***: Mid-tempo E Phrygian tactical combat theme pairing gritty spiccato bowed bass, heavy war drums, dry snare, metallic anvil strikes on offbeats, and low brass counter-melodies.
4. **`omen_mycelium_veil.ogg` — *Mycelium & Veil***: Hypnotic C# Minor organic-occult combat theme built on 3-against-4 polyrhythmic hand drums (bass/tone/slap), eerie formant-filtered choir swells, and a haunting breathy low woodwind melody.
5. **`omen_parallax_horizon.ogg` — *Parallax Horizon***: Cerebral F# Dorian theme driven by crystalline FM glass arpeggios in angular `3+3+2` rhythmic groupings, precision machined-steel ticks, saw-pulse sub-bass, and cold high-register strings.
6. **`omen_final_reckoning.ogg` — *Final Reckoning***: High-urgency D Phrygian adaptive layer (`124 BPM`) with driving 8th-note spiccato strings, double-time war drums, timpani/anvil hits, and menacing low brass stabs. Anchored to D Phrygian so adaptive audio controllers (`OMEN-A11Y-001`) can crossfade smoothly when a player drops to `<= 10` Health or enters late-game turns.
7. **`omen_the_conclave.ogg` — *The Conclave***: Focused G Minor suspense for Draft, Sealed, and Tournament Runs: steady clockwork ticks, heartbeat timpani, pizzicato cello ostinato, dark dulcimer figures, and restrained low brass.
8. **`omen_sanctum_codex.ogg` — *The Sanctum***: Slow `68 BPM` B Phrygian archival ambience featuring dark cathedral choir, warm low organ drone, expressive solo low cello lament, and distant damped iron bells.
9. **`omen_victory_fanfare.ogg` — *Victory Fanfare***: 8.5s non-looping dark-triumphant stinger moving from a timpani roll and D-minor brass call (`Dm → Bb → C`) to an authoritative D-major Picardy resolution with choir bloom and hammered bell decay.
10. **`omen_defeat_dirge.ogg` — *Defeat Dirge***: 8.5s non-looping solemn lament opening with a heavy tolling iron bell and low impact, descending through D Phrygian bowed strings and dark choir (`F → Eb → C# → D`) into clean hall decay.

---

## 4. Technical Mastering & Seamless Loop Architecture

- **Circular Placement & Reverb Wrapping:** Every looping track renders onto a circular stereo timeline (`MixBus(..., loop=True)`) so note tails and stereo hall reverb reflections from the final bars wrap seamlessly into bar 1.
- **Zero-Click Loop Boundary:** All 8 looping tracks use phase-locked periodic drones plus a 45 ms quadratic endpoint alignment, achieving `0.000000` sample seam delta at the loop boundary (`loop_offset=0`).
- **Loudness & Headroom:** Integrated loudness is calibrated via ITU-R BS.1770 K-weighted gating to **-16.0 LUFS** (`-15.0` to `-17.0 LUFS` by role) with a smooth soft-knee ceiling limiter capped well below `-1.0 dBFS` so lossy Vorbis decoding stays completely free of clipping.
- **Godot Import Metadata:** Each `.ogg.import` file uses `importer="oggvorbisstr"` (`AudioStreamOggVorbis`) with `loop=true` and exact `bpm`/`beat_count`/`bar_beats` on the 8 looping themes, and `loop=false` on the 2 outcome stingers.

---

## 5. Reproducing & Auditing the Soundtrack

```sh
# Regenerate all 10 .ogg tracks deterministically (requires numpy, scipy, ffmpeg)
python3 Scripts/compose_soundtrack.py

# Re-import metadata into Godot (headless)
timeout 90s godot --headless --editor --path Client --import --quit

# Run automated soundtrack integrity & audio quality audit
python3 -m unittest Scripts/test_soundtrack_audit.py
```
