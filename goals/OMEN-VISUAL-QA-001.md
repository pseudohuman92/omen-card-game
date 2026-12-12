# Goal: OMEN-VISUAL-QA-001 — Comprehensive Client Visual Validation Check (Full-Screen Screenshot Capture & Analysis)

- **Goal ID:** `OMEN-VISUAL-QA-001`
- **Status:** `Approved / Queued (Wave 10B–12A)` (requested & approved by user 2026-12-11)
- **Priority:** `P1`
- **Branch:** `work/omen-visual-qa-001`
- **Dependencies:** `OMEN-COHERENCE-001` (and re-run/refresh after `OMEN-ART-005` / `OMEN-CLIENT-UX-002`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/tests/`
  - `Client/src/`
  - `Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md`
  - `Guides/README.md`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `goals/OMEN-VISUAL-QA-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/` or `Client/tests/`.

## Scope & Standing Invariants

Build and execute a **comprehensive end-to-end client visual validation check** under `xvfb-run -a` (real rendered OpenGL3 viewports, using authoritative server/fixture states) that captures high-resolution screenshots of **every** OMEN client screen, modal, HUD state, theme, and viewport size, inspects every single screenshot locally via multimodal image analysis (`view_file`), documents findings, and fixes all visual defects discovered:
1. **Complete Screen & Modal Capture Matrix (`Client/tests/comprehensive_visual_audit.tscn` + `.gd`):**
   - **Main Menu & Navigation:** `MainMenu` at `1920×1080`, `1280×720`, and narrow/mobile `960×540` (verifying zero vertical overflow, legible `RankBadgePanel`, `Omen Shards` pill, `Store`, `Private/Spectate`, `Runs`, `Bo1/Bo3`, `Draft`, `DeckBuilder`, `Options`, `Tutorial`).
   - **Live Match (`GameBoard`):** Opening mulligan/redraw prompt, active main phase with playable hand + Attack/Health/Shield/Keyword icons + Board Action Log, combat attacker/blocker arrow overlay, **Forecast (`OrderCards`) modal**, **Optional Replacement Choice modal**, **RevealCards / Discard popup**, **Emote Wheel & floating sticker medallion**, **Bo3 Sideboarding overlay (`SideboardOverlay`)**, **Spectator HUD (`SPECTATING` pill + input lock)**, and **Victory / Defeat result overlay**.
   - **Collection, DeckBuilder & Card Variants:** Card grid, filter bar, `CardPreview` tooltip, `CardVariantPickerModal` (all 5 flagship alt arts + 4 WebGL foil shaders + Reduced-Motion static catchlight).
   - **Cosmetics Store (`Store`):** All 4 tabs (`Featured`, `Card Variants`, `Themes & Backs`, `Emotes`), live previews, purchase confirmation modal, owned/equipped states.
   - **Competitive & Social Flows:** `TournamentRuns` (active run, trophy/eliminated crests, Bo3 toggle), `Draft` (booster pack pick, deck/sideboard build), `PrivateLobbyPanel` (Create/Waiting/Join/Spectate), `Tutorial` (lesson overlay + highlight), `Options` (Audio/Gameplay/Themes), and all 7 `ThemeManager` themes.
2. **Automated Defect Analysis & Human-Readable Report (`Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md`):**
   - Inspect every captured PNG via `view_file` for text clipping/overflow, overlapping widgets, contrast failures (WCAG AA/AAA), broken/missing textures, misaligned card frames/borders/nameplates, z-order bugs, and off-screen popups.
   - Log every screenshot, viewport resolution, pass/fail verdict, and fix applied in `Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md` (indexed in `Guides/README.md`).
3. **Remediate & Re-Verify:** Fix all P0/P1 visual defects found directly in `Client/src/`, re-capture affected screenshots to confirm resolution, and keep the capture scene deterministic with `timeout 45s` clean quit for repeatable regression checks.

## Acceptance Criteria

- [ ] Deterministic `xvfb-run -a` visual validation suite (`Client/tests/comprehensive_visual_audit.tscn`) captures every major client screen, modal, HUD overlay, decision dialog, and viewport breakpoint (`1920×1080`, `1280×720`, mobile) cleanly with zero GDScript errors and clean exit.
- [ ] Every captured screenshot is visually analyzed via `view_file` and catalogued in `Guides/docs/CLIENT_VISUAL_VALIDATION_REPORT.md` (indexed in `Guides/README.md`).
- [ ] All discovered layout, clipping, overlap, contrast, z-order, or missing-asset defects are fixed in `Client/src/` and re-verified with after-fix screenshots.
- [ ] Full local verification passes (`Client/` headless suites, `Scripts/client_asset_audit.py`, `Scripts/artwork_audit.py --strict`, Python tests).
