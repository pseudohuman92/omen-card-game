# Goal: OMEN-CLIENT-UX-001 — Client UX Polish (Settings Persistence, In-Match Action Log & Deck Import/Export)

- **Goal ID:** `OMEN-CLIENT-UX-001`
- **Status:** `In Progress` (Wave 8A; P2 — unblocked by `OMEN-CLIENT-UI-001`, `OMEN-PROTO-003`, `OMEN-CLIENT-ANIM-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-client-ux-001`
- **Dependencies:** `OMEN-CLIENT-UI-001` (`aed4f5b`), `OMEN-PROTO-003` (`ef840de`), `OMEN-CLIENT-ANIM-001` (`dd3a1e7`) — all done
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/src/GlobalScripts/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/src/DeckBuilder/`
  - `Client/tests/`
  - `goals/OMEN-CLIENT-UX-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/GameBoard/` or `Client/src/DeckBuilder/` (`OMEN-THEMES-001`). 100% disjoint from `Server/`, `Card Art/`, `Website/`, `Guides/`.

## Scope & Standing Invariants

Deliver three high-impact client quality-of-life UX features aligned with OMEN's Dark Low Fantasy UI (`OMEN-CLIENT-UI-001`) and desktop + touch ergonomics (`OMEN-CLIENT-TOUCH-001`):
1. **Persistent Client Settings (`user://settings.cfg`):** Ensure all audio sliders (Master/SFX/Music + mute), animation speed (`Normal`/`Fast`/`Reduced Motion`), and UX preferences (e.g., auto-pass empty priority toggle, Action Log default visibility) load cleanly at startup and persist across restarts in both `MainMenu` Options and in-match `OptionsOverlay`.
2. **Collapsible In-Match Action Log (`GameBoard`):** Add a clean, non-blocking, collapsible Dark Low Fantasy Action Log drawer on `GameBoard` recording turn transitions, card plays, studies, combat damage/Shield absorbs, discards/purges, and transforms observed from authoritative `GameStateP` / delta updates — never leaking hidden opponent zones and never overlapping resting half-height hand or phase bar!
3. **Deck Import / Export (`DeckBuilder`):** Add **Copy Deck to Clipboard** and **Import Deck from Clipboard** controls in Constructed `DeckBuilder` (supporting canonical `qty;set.CardId` and human-readable `qty Card Name` lines, resolving legacy `base.* -> set2.*` aliases via `CS.canonical_card_key()`, enforcing copy limits & showing clear inline validation feedback).

## Acceptance Criteria

- [ ] Settings persistence covers audio, animation speed, and UX toggles cleanly across `MainMenu` and `OptionsOverlay`.
- [ ] Collapsible `GameBoard` Action Log records observed public match events cleanly without leaking hidden zones or blocking gameplay (`xvfb-run -a` screenshots inspected locally).
- [ ] `DeckBuilder` supports clipboard deck export and import (including `set2.*` & legacy alias resolution and invalid-line feedback) with headless regression coverage.
- [ ] Pass all `11/11` Client headless suites, `Scripts/run_backend_integration.py --port 0`, and `Scripts/` Python tests.
