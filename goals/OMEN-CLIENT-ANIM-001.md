# Goal: OMEN-CLIENT-ANIM-001 — Improve & Prettify Client Animations

- **Goal ID:** `OMEN-CLIENT-ANIM-001`
- **Status:** `Approved / Queued (Phase 2 starts immediately after OMEN-LORE-006 merges)` (D1–D4 Option A auto-approved under user's 2026-12-11 standing directive for implementation-related recommendations: 120/200/320ms pacing, pure Tween/CanvasItem VFX, card/panel micro-shake + heavy-hit nudge, Normal/Fast/Reduced Motion setting persisted to `user://settings.cfg`)
- **Priority:** `P2`
- **Branch:** `work/omen-client-anim-001`
- **Dependencies:** `OMEN-CLIENT-UI-001` (done, `aed4f5b`), `OMEN-AUDIO-002` (done, `d837118`), `OMEN-PROTO-003` (done, `ef840de`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/CLIENT_ANIMATIONS_PLAN.md`
  - `Client/src/GameBoard/` *(Phase 2 only)*
  - `Client/src/Cards/` *(Phase 2 only)*
  - `Client/src/GlobalScripts/` *(Phase 2 only)*
  - `Client/tests/` *(Phase 2 only)*
  - `goals/OMEN-CLIENT-ANIM-001.md`
- **Conflicts With (Serialize in Phase 2):** Any goal editing `Client/src/GameBoard/` or `Client/src/Cards/` (`OMEN-LORE-006`, `OMEN-CLIENT-UX-001`, `OMEN-SEC-001`). *(Phase 1 audit is 100% read-only on `Client/src/` and runs in parallel.)*

## Scope & Standing Invariants

Elevate OMEN's Godot 4.7.2 client feel with crisp, cohesive **Dark Low Fantasy** animations and visual feedback across gameplay, cards, and UI transitions while preserving:
- Resting hand half-height presentation & `OMEN-REVEAL-001` revealed opponent-hand rendering (`Client/AGENTS.md`)
- `OMEN-AUDIO-002` `BoardDamagePresentation.play()` hit-cue ownership (zero double-triggered SFX!)
- `OMEN-PROTO-003` delta-sync compatibility and fast/non-blocking responsiveness (animations must never lock out legal input or slow down headless tests)
- Desktop + mobile touch parity (`OMEN-CLIENT-TOUCH-001`)

### Phases
1. **Phase 1 — Motion Audit & Animation Design Proposal (`Guides/docs/CLIENT_ANIMATIONS_PLAN.md`):**
   - Audit every current tween/animation surface (`HandFan.gd`, `BoardZones.gd`, `BoardDamagePresentation.gd`, `CardContainer.gd`, `CardScript.gd`, `CardPreview.gd`, `Popup.gd`, `Stack.gd`, `InformationPanel.gd`, `BoardPhasePresentation.gd`, `MainMenu.gd`).
   - Propose concrete, cohesive improvements (eased card draw/play/discard/purge arcs, tactile hover/lift & targeting glow, combat attack lunge + impact shake/flash, Shield absorb/shatter pulse, Transform flip/dissolve, turn/phase banner glide, modal fade/scale transitions, subtle faction-colored accents, and reduced-motion / speed toggle) with numbered design trade-offs for explicit user sign-off before Phase 2.
2. **Phase 2 (Post-Approval):** Implement approved animations cleanly in `Client/src/`, add/preserve headless & graphical regressions (all 11/11 suites passing), and capture & locally inspect `xvfb-run -a` screenshots / short transition GIFs proving polish with zero layout regressions.

## Acceptance Criteria

- [ ] **Phase 1:** Deliver `Guides/docs/CLIENT_ANIMATIONS_PLAN.md` auditing current animations and presenting concrete motion upgrades & design choices for explicit user sign-off.
- [ ] **Phase 2:** Implement approved animations across card movement, combat/damage/Shield, Transform, turn/phase transitions, and modals without breaking input responsiveness, `OMEN-AUDIO-002` cue ownership, or resting hand layout.
- [ ] Capture and locally inspect `xvfb-run -a` visual evidence (screenshots/GIFs) and pass all 11/11 Client headless suites, `Scripts/run_backend_integration.py --port 0`, and `Scripts/` Python tests.
