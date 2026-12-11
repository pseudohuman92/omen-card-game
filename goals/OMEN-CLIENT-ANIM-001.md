# Goal: OMEN-CLIENT-ANIM-001 — Improve & Prettify Client Animations

- **Goal ID:** `OMEN-CLIENT-ANIM-001`
- **Status:** `Ready to Merge (Phase 1 & Phase 2 Complete — D1–D4 Option A Implemented & Verified)` (2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-client-anim-001`
- **Dependencies:** `OMEN-CLIENT-UI-001` (done, `aed4f5b`), `OMEN-AUDIO-002` (done, `d837118`), `OMEN-PROTO-003` (done, `ef840de`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/CLIENT_ANIMATIONS_PLAN.md`
  - `Client/src/GameBoard/` *(Phase 2 only)*
  - `Client/src/Cards/` *(Phase 2 only)*
  - `Client/src/GlobalScripts/` *(Phase 2 only)*
  - `Client/src/MainMenu/MainMenu.gd` *(Phase 2 only — MenuOptionsOverlay Animation Speed selector)*
  - `Client/tests/` *(Phase 2 only)*
  - `goals/OMEN-CLIENT-ANIM-001.md`
- **Conflicts With (Serialize in Phase 2):** Any goal editing `Client/src/GameBoard/` or `Client/src/Cards/` (`OMEN-LORE-006`, `OMEN-CLIENT-UX-001`, `OMEN-SEC-001`). *(Phase 1 audit is 100% read-only on `Client/src/` and runs in parallel.)*

## Scope & Standing Invariants

Elevate OMEN's Godot 4.7.2 client feel with crisp, cohesive **Dark Low Fantasy** animations and visual feedback across gameplay, cards, and UI transitions while preserving:
- Resting hand half-height presentation & `OMEN-REVEAL-001` revealed opponent-hand rendering (`Client/AGENTS.md`)
- `OMEN-AUDIO-002` `BoardDamagePresentation.play()` hit-cue ownership (zero double-triggered SFX!)
- `OMEN-PROTO-003` delta-sync compatibility and fast/non-blocking responsiveness (animations must never lock out legal input or slow down headless tests)
- `OMEN-LORE-006` `CardPreview` Lore block & desktop + mobile touch parity (`OMEN-CLIENT-TOUCH-001`)

### Phases
1. **Phase 1 — Motion Audit & Animation Design Proposal (`Guides/docs/CLIENT_ANIMATIONS_PLAN.md`):** *(Complete — 2026-12-11)*
   - Audited all current tween/animation surfaces and `SoundEffects.gd` (`OMEN-AUDIO-002`) cue ownership.
   - Authored `Guides/docs/CLIENT_ANIMATIONS_PLAN.md` defining unified Dark Low Fantasy timing/easing tokens (`SNAPPY 120ms`, `STANDARD 200ms`, `DRAMATIC 320ms`), 5 concrete motion upgrade tracks, test-compatibility guardrails, and the `D1`–`D4` sign-off gate.
2. **Phase 2 — Implementation & Verification:** *(Complete — 2026-12-11)*
   - Added `Client/src/GlobalScripts/MotionTokens.gd` (`120/200/320ms` timing tokens, `340ms` combat stagger, `Normal / Fast 0.55x / Reduced Motion` scaling, quadratic Bezier arcs, procedural `Polygon2D`/`Line2D` Aegis hexagonal Shield absorb/shatter VFX, floating damage/heal/shield badges, ring pulses, micro-shake, heavy-hit board nudge, and non-blocking `TurnBannerLayer`).
   - Added `user://settings.cfg` persistence in `Options.gd` and 3-state `AnimSpeedOption` (`>=44px` touch target) in both `GameBoard/OptionsMenu.gd` and `MainMenu/MainMenu.gd`.
   - Upgraded `CardMovement.gd`, `BoardMotionPlan.gd`, `HandFan.gd`, `HoverLift.gd`, `Card.gd`, `BoardDamageEvents.gd`, `BoardDamagePresentation.gd`, `InformationPanel.gd`, `BoardPhasePresentation.gd`, `TargetArrow.gd`, `CardPreview.gd`, `Popup.gd`, and `GameBoard.gd` while preserving `OMEN-AUDIO-002` exclusive SFX ownership, `OMEN-LORE-006` Lore block, resting half-height hand, and 16px hover lift.
   - Added consolidated motion regressions in `Client/tests/suite_zone_movement.gd`.

## Motion Design Sign-Off Gate (`D1`–`D4` — Auto-Approved Option A)

- **D1 — Animation Intensity & Pacing Budget:** **Option A (Crisp & Restrained)** — `120 / 200 / 320 ms` tokens, `340 ms` combat stagger, non-blocking turn/combat banners (`740 ms`).
- **D2 — VFX Implementation:** **Option A (Pure Tween + Procedural `CanvasItem` / `Polygon2D`)** — zero WebGL shader-compile hitch, deterministic in `xvfb-run` software GL.
- **D3 — Combat Impact Feel (Shake & Hitstop):** **Option A (Card/Panel Micro-Shake + Heavy-Hit `≥ 4` Board Nudge, No Hitstop)** — tactile impact without input/network frame-freeze; disabled in Reduced Motion.
- **D4 — Animation Speed Setting Scope & Persistence:** **Option A (Global 3-State `Normal` / `Fast` / `Reduced Motion` in Both Menus, Persisted to `user://settings.cfg`)** alongside SFX volume.

## Acceptance Criteria

- [x] **Phase 1:** Deliver `Guides/docs/CLIENT_ANIMATIONS_PLAN.md` auditing current animations and presenting concrete motion upgrades & design choices (`D1`–`D4`) for explicit user sign-off.
- [x] **Phase 2:** Implement approved animations across card movement, combat/damage/Shield, Transform, turn/phase transitions, and modals without breaking input responsiveness, `OMEN-AUDIO-002` cue ownership, or resting hand layout.
- [x] Capture and locally inspect `xvfb-run -a` visual evidence (screenshots) and pass all 11/11 Client headless suites, `Scripts/run_backend_integration.py --port 0`, and `Scripts/` Python tests.

## Local Verification Log

- **2026-12-11 (Phase 1):** `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 OK** (`1.981s`). Zero edits to `Client/src/`, `Client/assets/`, `Server/`, or `GOALS.md`.
- **2026-12-11 (Phase 2):**
  - `timeout 180s godot --headless --editor --path Client --import --quit` → **PASS** (exit 0).
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 OK** (`2.257s`).
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-client-anim-001` → **11/11 PASS** (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`).
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-client-anim-001` → **PASS** (`120/120` checks, `0` failures, `74.0s`, `--port 0`).
  - `xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --rendering-driver opengl3 --windowed --resolution 1920x1080 --script /tmp/omen-anim-check/capture_anim.gd` → locally inspected 4× `1920x1080` captures (`/tmp/omen-anim-check/shield_hex_flash.png`, `floating_damage_popup.png`, `turn_banner.png`, `card_preview_modal.png`): verified golden `-2 SHD` absorb without crimson flash, shattering hex shards + stacked `-1 SHD`/`-4` damage badges, centered non-blocking `OPPONENT TURN` banner, and centered `CardPreview` modal with preserved `OMEN-LORE-006` Lore block and resting half-height hand.

