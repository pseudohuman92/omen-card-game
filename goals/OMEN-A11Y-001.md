# Goal: OMEN-A11Y-001 — Accessibility, Full Keyboard/Gamepad Navigation & Adaptive Audio

- **Goal ID:** `OMEN-A11Y-001`
- **Status:** `Approved / Queued (Wave 15A — Accessibility, Keyboard/Gamepad & Adaptive Audio)` (approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-a11y-001`
- **Dependencies:** `OMEN-UI-ASSETS-001` (done), `OMEN-DECK-UX-001` (done), `OMEN-BOARD-UX-001` (done), `OMEN-CLIENT-POLISH-002`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/project.godot`
  - `Client/src/GlobalScripts/`
  - `Client/src/MainMenu/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/Runs/`
  - `Client/src/GameBoard/`
  - `Client/src/Cards/`
  - `Client/assets/audio/`
  - `Client/assets/music/`
  - `Client/tests/`
  - `goals/OMEN-A11Y-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/` UI screens.

## Scope & Standing Invariants

1. **Visual Accessibility:** Persistent UI text-scaling (`90%–130%`) and high-contrast toggle in `Options.gd`/`OptionsPanelBuilder.gd`; colorblind-safe faction glyph icons on every faction-colored strip (`DecklistCard`, `SideboardOverlay`, `TournamentRuns`).
2. **Keyboard & Gamepad Navigation:** Semantic `InputMap` actions in `project.godot`, `focus_neighbor_*` traversal with visible focus rings across all core screens, and ergonomic match hotkeys (`Space` Pass, `A` All Attack, `L` Action Log, `E` Emotes, `1–6` Quick Emotes, `Esc` Cancel).
3. **Adaptive Audio System:** Smooth crossfading between Menu, Combat, and Low-Health/Final-Turn tension layers + complete UI/outcome audio stingers obeying all volume/mute buses.

## Acceptance Criteria

- [ ] Text-scaling (`90%–130%`), high-contrast mode, and faction glyphs persist cleanly and render with zero clipping at `130%` (`xvfb-run -a` verified).
- [ ] Core menus, DeckBuilder, SideboardOverlay, and match actions operate cleanly via keyboard/gamepad navigation and hotkeys.
- [ ] Adaptive music crossfading & stingers pass headless audio tests and full local Client verification.
