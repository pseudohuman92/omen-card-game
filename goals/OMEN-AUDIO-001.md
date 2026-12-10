# Goal: OMEN-AUDIO-001 — Client Sound Effects Design

- **Goal ID:** `OMEN-AUDIO-001`
- **Status:** `Planned` (design-only; registered by user 2026-12-10; awaiting authorization to start design)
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

- [ ] Audit existing sound cues, event triggers, volume/bus routing, and playback rules in `Client/src/GlobalScripts/SoundEffects.gd`, `Client/assets/sound/`, and `Client/tests/sound_effects.gd` (via `omen-scout`).
- [ ] Define the unified sonic direction for OMEN (contemporary tactile materials — heavy paper/stone/iron/glass — with restrained dark-fantasy supernatural accents, plus subtle faction/keyword colorations where appropriate).
- [ ] Produce a complete categorized cue sheet covering UI navigation, deck/draft interactions, card draw/play/discard/shuffle, Essence/Knowledge gain, Unit/Asset/Action & Fast plays, combat/Shield absorption/damage/death, Transform & alternate-victory stingers, turn/phase transitions, and win/loss feedback — including duration, loudness/LUFS targets, polyphony/cooldown rules, and variation counts to prevent listener fatigue.
- [ ] Specify Godot 4.7.2 audio technical requirements (format/sample-rate, bus layout, pitch/volume randomization, mobile/web compatibility, and mapping to existing/new `SoundEffects.gd` hooks) plus asset-sourcing/synthesis options.
- [ ] Escalate any unresolved material audio-direction or technical trade-offs with concrete options and recommendations, and deliver the reviewable spec in `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md`.
