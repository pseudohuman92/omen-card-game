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
1. **Phase 1 — Motion Audit & Animation Design Proposal (`Guides/docs/CLIENT_ANIMATIONS_PLAN.md`):** *(Complete — 2026-12-11)*
   - Audited all current tween/animation surfaces (`CardMovement.gd`, `BoardMotionPlan.gd`, `BoardZones.gd`, `HandFan.gd`, `CardContainer.gd`, `StackPile.gd`, `BoardDamagePresentation.gd`, `BoardDamageEvents.gd`, `BoardPhasePresentation.gd`, `InformationPanel.gd`, `HoverLift.gd`, `Card.gd`, `TargetArrow.gd`, `CardScript.gd`, `CardPreview.gd`, `Popup.gd`, `OptionsMenu.gd`, `MainMenu.gd`, `TurnArrow.gd`) and `SoundEffects.gd` (`OMEN-AUDIO-002`) cue ownership.
   - Authored `Guides/docs/CLIENT_ANIMATIONS_PLAN.md` defining unified Dark Low Fantasy timing/easing tokens (`SNAPPY 120ms`, `STANDARD 200ms`, `DRAMATIC 320ms`), 5 concrete motion upgrade tracks, test-compatibility guardrails, and the `D1`–`D4` sign-off gate.
2. **Phase 2 (Post-Approval):** Implement approved animations cleanly in `Client/src/`, add/preserve headless & graphical regressions (all 11/11 suites passing), and capture & locally inspect `xvfb-run -a` screenshots / short transition GIFs proving polish with zero layout regressions.

## Motion Design Sign-Off Gate (`D1`–`D4` — Awaiting User Approval)

- **D1 — Animation Intensity & Pacing Budget:** Recommend **Option A (Crisp & Restrained)** — `120 / 200 / 320 ms` tokens, `340 ms` combat stagger, non-blocking turn/combat banners (`740 ms`).
- **D2 — VFX Implementation:** Recommend **Option A (Pure Tween + Procedural `CanvasItem._draw()` / `Polygon2D`)** — zero WebGL shader-compile hitch, deterministic in `xvfb-run` software GL.
- **D3 — Combat Impact Feel (Shake & Hitstop):** Recommend **Option A (Card/Panel Micro-Shake + Heavy-Hit `≥ 4` Board Nudge, No Hitstop)** — tactile impact without input/network frame-freeze; disabled in Reduced Motion.
- **D4 — Animation Speed Setting Scope & Persistence:** Recommend **Option A (Global 3-State `Normal` / `Fast` / `Reduced Motion` in Both Menus, Persisted to `user://settings.cfg`)** alongside SFX volume.

## Acceptance Criteria

- [x] **Phase 1:** Deliver `Guides/docs/CLIENT_ANIMATIONS_PLAN.md` auditing current animations and presenting concrete motion upgrades & design choices (`D1`–`D4`) for explicit user sign-off.
- [ ] **Phase 2:** Implement approved animations across card movement, combat/damage/Shield, Transform, turn/phase transitions, and modals without breaking input responsiveness, `OMEN-AUDIO-002` cue ownership, or resting hand layout.
- [ ] Capture and locally inspect `xvfb-run -a` visual evidence (screenshots/GIFs) and pass all 11/11 Client headless suites, `Scripts/run_backend_integration.py --port 0`, and `Scripts/` Python tests.

## Local Verification Log

- **2026-12-11 (Phase 1):** `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 OK** (`1.981s`). Zero edits to `Client/src/`, `Client/assets/`, `Server/`, or `GOALS.md`.

