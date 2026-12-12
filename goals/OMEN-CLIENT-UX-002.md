# Goal: OMEN-CLIENT-UX-002 — Deck Analytics, Deep Search, Void Viewer, Post-Game Summary & Onboarding

- **Goal ID:** `OMEN-CLIENT-UX-002`
- **Status:** `Approved / Queued (Wave 13A)` (approved by user 2026-12-11)
- **Priority:** `P1`
- **Branch:** `work/omen-client-ux-002`
- **Dependencies:** `OMEN-COHERENCE-001`, `OMEN-UI-ASSETS-001`, `OMEN-BO3-001` (done), `OMEN-RUNS-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/src/DeckBuilder/`
  - `Client/src/DeckSelect/`
  - `Client/src/Draft/`
  - `Client/src/GameBoard/`
  - `Client/src/MainMenu/`
  - `Client/src/Runs/`
  - `Client/src/Social/`
  - `Client/src/Tutorial/`
  - `Client/src/GlobalScripts/`
  - `Client/decks/`
  - `Client/tests/`
  - `goals/OMEN-CLIENT-UX-002.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/{DeckBuilder,GameBoard,MainMenu}/`.

## Scope & Standing Invariants

Elevate everyday client UX across deckbuilding, deck selection, in-match inspection, post-game flow, and onboarding:
1. **Deck Analytics & Deep Search:** Essence-cost curve histogram, Knowledge-color pip bars, and Type breakdown across `DeckBuilder`, `Draft`, and `SideboardOverlay`; multi-facet search/filters (Set 1/Set 2, Keyword, Subtype, Essence cost, ATK/HP, `flavorText`), cost/color sorting in `SideboardOverlay`, and hover/right-click/long-press `CardPreview` on every deck-list row (`SideboardOverlay`, `TournamentRuns`, `Draft`).
2. **Interactive Post-Game Summary & Rematch:** Replace mouse-inert `AiVsAiResult` (`"Press Escape for options"`) with a touch-friendly Dark Low Fantasy Post-Match Summary modal (turns, damage, cards played, rank/run delta, Rematch / Play Next / Return to Menu buttons).
3. **In-Match Void/Purged & Zone Viewer:** Clickable Void/Purged pile viewer, deck-remaining count/summary badge, and count/sort controls in `Popup.gd`.
4. **Export-Ready Example & Starter Decks (`Client/decks/`) & Post-Tutorial Funnel:** Create a rich library of **10–15 export-ready example decks** in `Client/decks/*.deck` (all 5 mono-faction starters + curated Set 2 dual-faction Borderland hybrid archetype decks such as Parallax/Aegis Control, Strain/Ash Aggro, Covenant/Strain Recursion, Parallax/Covenant Tempo, Ash/Aegis Midrange, etc.), each with a legal 45-card main deck and legal 15-card Bo3 `# Sideboard`, validated against `Deck.validateConstructedDecklist` & `Bo3SideboardValidator` and verified included in Godot exports (`*.deck`); add Tutorial completion badge on `MainMenu` and a guided post-tutorial CTA (*Play vs AI* / *Open Deck Builder* / *Try Ranked*).
5. **Dedicated In-Game Deck Selection Screen (Replacing System File Selector Dialogs):** Replace all system/Godot `FileDialog` deck pickers across `MainMenu` (Play / Ranked / Bo3 / vs AI), `DeckBuilder` (Load Deck), `TournamentRuns`, and `PrivateLobbyPanel` with a cohesive, asset-skinned Dark Low Fantasy **Deck Selection Screen** (`Client/src/DeckSelect/`). Display local saved decks (`user://decks/`), cloud-synced decks (when available), and bundled starter/example decks (`res://decks/*.deck`) as visual deck cards showing deck name, faction color pips/banner, main-deck & `# Sideboard` counts, format legality badge (Constructed Bo1/Bo3), quick search/faction filter, and quick actions (*Select*, *Edit*, *Duplicate*, *Delete*, plus an explicit *Import / Export Decklist* clipboard/text fallback so Web/itch.io & mobile players never hit an OS file dialog).

## Acceptance Criteria

- [ ] Essence-curve & color/type analytics, multi-facet search/filters, cost sorting, and universal deck-row `CardPreview` verified across `DeckBuilder`, `Draft`, `SideboardOverlay`, and `TournamentRuns`.
- [ ] Interactive Post-Game Summary modal and clickable Void/Purged zone viewer pass headless & `xvfb-run -a` desktop/mobile inspection.
- [ ] All 10–15 bundled example/starter decks in `Client/decks/*.deck` pass Constructed Bo1/Bo3 server validation and are included for export (`*.deck`); Tutorial completion badge & onboarding funnel pass full local verification.
- [ ] Dedicated in-game Deck Selection Screen replaces system `FileDialog` across `MainMenu`, `DeckBuilder`, `TournamentRuns`, and `PrivateLobbyPanel` (showing saved, cloud, and bundled example decks with legality/faction metadata and Web/mobile-safe clipboard import/export), verified via headless tests and `xvfb-run -a` screenshots.
