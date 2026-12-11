# Goal: OMEN-AUDIO-001 — Client Sound Effects Design

- **Goal ID:** `OMEN-AUDIO-001`
- **Status:** `Completed (Design Review Ready)` (design-only specification delivered 2026-12-11; awaiting user approval of escalated design decisions before authorizing any follow-on implementation goal)
- **Priority:** `P2`
- **Branch:** `work/omen-audio-001`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for existing audio trigger inventory)
- **Declared Write Prefixes:**
  - `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md`
  - `goals/OMEN-AUDIO-001.md`
- **Parallelism:** Design-only documentation scope; 100% disjoint from Server/Client/Scripts implementation goals and safe to run in parallel with any active goal once authorized.

## Scope & Boundaries

Design a cohesive new set of sound effects for the OMEN Godot client aligned with the game's contemporary dark-fantasy tone (`Guides/design_ideas.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`).

- **Design-only authorization boundary:** Produces the complete audio design specification and cue sheet in `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md`. Does **not** authorize replacing audio binaries under `Client/assets/**` (which also trigger `.github/workflows/pages.yml` on merge to `main`) or modifying `SoundEffects.gd` runtime wiring until a follow-on implementation goal is authorized.

## Acceptance Criteria

- [x] Audit existing sound cues, event triggers, volume/bus routing, and playback rules in `Client/src/GlobalScripts/SoundEffects.gd`, `Client/assets/audio/` (note: actual path is `Client/assets/audio/`, not `Client/assets/sound/`), and `Client/tests/sound_effects.gd`.
- [x] Define the unified sonic direction for OMEN (contemporary tactile materials — heavy paper/stone/iron/glass — with restrained dark-fantasy supernatural accents, plus subtle faction/keyword colorations where appropriate).
- [x] Produce a complete categorized cue sheet covering UI navigation, deck/draft interactions, card draw/play/discard/shuffle, Essence/Knowledge gain, Unit/Asset/Action & Fast plays, combat/Shield absorption/damage/death, Transform & alternate-victory stingers, turn/phase transitions, and win/loss feedback — including duration, loudness/LUFS targets, polyphony/cooldown rules, and variation counts to prevent listener fatigue.
- [x] Specify Godot 4.7.2 audio technical requirements (format/sample-rate, bus layout, pitch/volume randomization, mobile/web compatibility, and mapping to existing/new `SoundEffects.gd` hooks) plus asset-sourcing/synthesis options.
- [x] Escalate any unresolved material audio-direction or technical trade-offs with concrete options and recommendations, and deliver the reviewable spec in `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md`.

## Local Verification

- `python3 -B -W error -m unittest discover -s Scripts -v` → **PASS** (`59` tests run, `0` failures, `0` errors).

## Approved Design Decisions (User Approved All 6 Recommended Options — 2026-12-10)

See `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md` §6 for full options and rationale (all 6 recommended options approved by user 2026-12-10):
1. **Asset sourcing pipeline:** **Approved — Hybrid** (CC0 foley + procedural `generate.py` v2 with `LICENSES.md` provenance + automated mastering script).
2. **Implementation phasing:** **Approved — Two-Tier Rollout** (Tier 1 Core 25 cues / ~52 files first, Tier 2 Polish second).
3. **Faction sonic coloration depth:** **Approved — Restrained Faction Accents** (Knowledge/Transform/Alt-Victory accents rather than per-faction variants for every card play).
4. **Damage audio ownership (double-trigger fix):** **Approved — `BoardDamagePresentation.play()` owns animated hit cues** with `SFX.observe()` headless fallback.
5. **Alternate-victory & Debt-defeat protocol attribution:** **Approved — Optional additive `GameEndReason` enum** on `GameEnd` in `ServerGameMessages.proto`.
6. **Web export format split:** **Approved — Mono QOA WAV (`<1.0s`) + Stereo Ogg Vorbis (`>=1.0s`) stingers** (~1.5 MB total).

