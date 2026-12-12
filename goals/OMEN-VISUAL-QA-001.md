# Goal: OMEN-VISUAL-QA-001 — Comprehensive Client Visual Validation Check (Full-Screen Screenshot Capture & Analysis)

- **Goal ID:** `OMEN-VISUAL-QA-001`
- **Status:** `Done (Ready for Merge)` (verified locally 2026-12-12)
- **Priority:** `P1`
- **Branch:** `work/omen-visual-qa-001`
- **Dependencies:** `OMEN-COHERENCE-001` (done), `OMEN-CLIENT-VISUAL-FIXES-001`, `OMEN-UI-ASSETS-001`, `OMEN-ART-005`, `OMEN-TEXTLESS-VARIANTS-001`, `OMEN-DECK-UX-001`, `OMEN-BOARD-UX-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/tests/`
  - `Client/src/`
  - `Scripts/visual_compare.py`
  - `.agents/skills/omen-verify/scripts/run_quiet_tests.py`
  - `Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md`
  - `Guides/README.md`
  - `goals/OMEN-VISUAL-QA-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/`, `Client/tests/`, or `Scripts/visual_compare.py`. *(Runs in parallel with server-only `OMEN-QA-005`.)*

## Scope & Standing Invariants

Build and execute a **comprehensive end-to-end client visual validation check** under `xvfb-run -a` (real rendered OpenGL3 viewports, using authoritative server/fixture states) right after the Wave 11 PNG UI & art overhaul lands — capturing high-resolution screenshots of **every** OMEN client screen, modal, card variant, theme, and viewport size, inspecting every screenshot locally via multimodal analysis (`view_file`), fixing all visual defects discovered, and locking in automated perceptual-diff baselines:
1. **Complete Screen & Modal Capture Matrix (`Client/tests/comprehensive_visual_audit.tscn` + `.gd`):**
   - **Main Menu & Navigation:** `MainMenu` at `1920×1080`, `1280×720`, and narrow/mobile `960×540` (zero vertical overflow, PNG 9-patch buttons/panels, `RankBadgePanel` emblems, `Omen Shards` pill, `Store`, `Private/Spectate`, `Runs`, `Bo1/Bo3`, `Draft`, `DeckBuilder`, `Options`, `Tutorial`).
   - **Live Match (`GameBoard`):** Opening mulligan/redraw, main phase with enlarged readable Essence costs + Attack/Health/Shield/`Shrapnel`/Keyword icons + Board Action Log + character avatars, combat arrows, **Forecast (`OrderCards`) modal**, **Optional Replacement modal**, **RevealCards/Discard popup**, **Emote Wheel & medallion**, **Bo3 Sideboarding (`SideboardOverlay`)**, **Spectator HUD**, and **Victory/Defeat overlay**.
   - **Collection, DeckBuilder & Card Variants:** Card grid, filter bar, `CardPreview` tooltip, `CardVariantPickerModal` (5 flagship alt arts, 4 WebGL foil shaders, Full-Art Textless vs Standard + Reduced-Motion catchlight, 10 dual-color hybrid borders).
   - **Cosmetics Store, Competitive & Social:** `Store` (all 4 tabs + previews + purchase modal), `TournamentRuns` (trophy/eliminated crests, Bo3 toggle), `Draft`, `PrivateLobbyPanel` (Create/Waiting/Join/Spectate), `Tutorial`, `Options`, and all 7 `ThemeManager` themes.
2. **Multimodal Defect Analysis & Remediation (`Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md`):**
   - Inspect every captured PNG via `view_file` for text clipping/overflow, overlapping widgets, WCAG AA/AAA contrast failures, stretched 9-patch corners, broken textures, Essence-cost readability, z-order bugs, and off-screen popups.
   - Fix all discovered P0/P1 defects directly in `Client/src/`, re-capture affected screens, and log before/after verdicts in `Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md` (indexed in `Guides/README.md`).
3. **Automated Golden Perceptual-Diff Gate (`run_quiet_tests.py visual`):**
   - Wire `Scripts/visual_compare.py` + `comprehensive_visual_audit.tscn` / `*_ui_visual_check.tscn` into `run_quiet_tests.py visual` with deterministic golden baselines and perceptual thresholds; retire/fold orphaned `Client/tests/todo_screenshots.gd`.

## Acceptance Criteria

- [x] Deterministic `xvfb-run -a` suite (`Client/tests/comprehensive_visual_audit.tscn`) captures every major client screen, modal, decision dialog, card variant, theme, and viewport (`1920×1080`, `1280×720`, mobile) with zero GDScript errors and clean exit.
- [x] Every captured screenshot is visually analyzed via `view_file`, all discovered UI/layout/contrast/asset defects are fixed in `Client/src/` and re-verified, and findings are published in `Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md` (indexed in `Guides/README.md`).
- [x] `run_quiet_tests.py visual` executes deterministic `xvfb-run -a` perceptual diff checks cleanly and orphaned `todo_screenshots.gd` is retired.
- [x] Full local verification passes (`Client/` headless suites, `Scripts/client_asset_audit.py`, `Scripts/artwork_audit.py --strict`, Python tests).

## Local Verification (2026-12-12)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py visual --out-dir /tmp/omen-visual-audit --golden-dir /tmp/omen-visual-golden` → **PASS** (`mode=golden-diff`, `shots=22`, `failed=0`, `missing=0`, `extra=0`)
- `python3 .agents/scripts/goal_ctl.py verify OMEN-VISUAL-QA-001 --cwd /tmp/omen-wt/omen-visual-qa-001` → **PASS** (`python`: 107 tests, 0 failures; all 11 Godot headless client suites PASS)
- `python3 Scripts/client_asset_audit.py` → **PASS** (exit 0)
- `python3 Scripts/artwork_audit.py --strict` → **PASS** (exit 0)

