# Goal: OMEN-LORE-007 — Lore Coherence, Set 2 Narrative Arc, In-World Vignettes & In-Client Codex

- **Goal ID:** `OMEN-LORE-007`
- **Status:** `Approved / Queued (Wave 12C — Parallel with BALANCE-003)` (Lore gate approved by user 2026-12-11: rename `base.ResearchLaboratory` display name `"Predictive Research Lab"` → `"Predictive Telemetry Lab"`, reconcile `Lore/glossary.md` to exact catalog subtypes & consolidate cleanly where appropriate, canonize Set 2 *Borderlands Escalation* arc, historical legends, and 5–10 in-world vignettes)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-007`
- **Dependencies:** `OMEN-LORE-006` (done), `OMEN-SET-001` (done), `OMEN-HISTORY-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Lore/`
  - `Guides/omen_cards.json`
  - `Server/src/main/java/com/visitor/sets/base/ResearchLaboratory.java`
  - `Server/src/test/java/com/visitor/card/`
  - `Card Art/base/`
  - `Client/src/Codex/`
  - `Client/src/MainMenu/`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/GlobalScripts/`
  - `Client/assets/lore/`
  - `Client/tests/`
  - `Scripts/test_lore_coherence.py`
  - `goals/OMEN-LORE-007.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json` or `Client/src/{MainMenu,GameBoard,Cards}/`. *(100% write-disjoint from parallel Server-only `OMEN-BALANCE-003`.)*

## Scope & Standing Invariants

1. **Canon Hygiene & Subtype Sync:** Reconcile `Lore/glossary.md` & `Lore/README.md` (`+Bat, +Gunner, +Insurgent, +Sapper, +Zombie`; `-Berserker, -Enforcer, -Recruiter, -Robber`) and add `Scripts/test_lore_coherence.py` guarding 100% subtype parity against `Guides/omen_cards.json`; rename `base.ResearchLaboratory` display name from `"Predictive Research Lab"` → `"Predictive Telemetry Lab"` (keeping stable ID `base.ResearchLaboratory`, matching PNG filename & catalog parity cleanly).
2. **Set 2 Narrative Arc & In-World Vignettes (`Lore/`):** Author the Set 1 → Set 2 *Borderlands Escalation* chapter in `Lore/conflict.md` & `Lore/timeline/incidents-and-chronology.md`, add historical founder legends beyond the 15 living characters, and write 5–10 evocative in-world short vignettes / found documents (`Lore/vignettes/`).
3. **In-Client Lore Codex (`Client/src/Codex/`):** Build a Dark Low Fantasy in-client Lore Codex linked from `MainMenu` and `CardPreview` character tags, letting players browse Factions, 10 Borderlands, 15 Character Dossiers, Timeline, and Vignettes inside Godot (`xvfb-run -a` verified).
4. **Hand Card Studied Icon Placement (`Client/src/Cards/`):** Move the Studied icon on cards in hand (`Card.tscn` / `CardScript.gd`) to the **left corner** so it stays clearly visible when hand cards fan/overlap without colliding with the Essence cost or right-side elements, verified via Godot headless tests and `xvfb-run -a` screenshot inspection.
5. **Suppress Redundant Keywords Already Present in Card Rules Text (`Client/src/Cards/`):** In `CardScript.gd` / `CardPreview.gd` keyword rendering, omit printing any keyword in the keyword bar/list when that keyword already appears in the card's rules text (e.g., `Command`, `Transform`, `Retaliate`, etc. via word-boundary matching), preventing duplicate keyword clutter while keeping standalone keywords (e.g., `Evasive`, `Vigilance`, `Haste`) intact; cover with Godot headless tests and `xvfb-run -a` inspection.
6. **Remove `Auto:On` Button & Enforce Always-On Autopass (`Client/src/GameBoard/` & `Client/src/GlobalScripts/`):** Remove the `'Auto:On'` (`AutoPassButton`) toggle button from the game screen (and remove/disable any Options toggle that lets players turn off smart autopass), ensuring autopass is always enabled on desktop and mobile; update affected `suite_board_ux.gd` / `suite_touch_controls.gd` assertions cleanly and verify via `xvfb-run -a`.
7. **Restore Slight Rotation for Depleted Cards Without Neighbor Overlap (`Client/src/Cards/` & `Client/src/GameBoard/`):** Signify depleted cards in play with a clear **slight center-pivoted rotation** (e.g., `~12°–15°`), while allocating sufficient rotated bounding-box slot width / container padding so adjacent cards in play never overlap even when neighboring cards are depleted side-by-side (verified via headless bounding-box overlap assertions and `xvfb-run -a` screenshots).

## Acceptance Criteria

- [ ] `Lore/glossary.md` matches `Guides/omen_cards.json` subtypes 100% (`Scripts/test_lore_coherence.py` passes); `base.ResearchLaboratory` cleanly renamed to `"Predictive Telemetry Lab"` across JSON, Java, Card Art, and tests (`artwork_audit.py --strict` passes).
- [ ] Set 2 *Borderlands Escalation* arc, historical legends, and 5–10 in-world vignettes published in `Lore/` with zero legacy-terminology regressions.
- [ ] In-Client Lore Codex browses Factions, Borderlands, Characters, Timeline, and Vignettes cleanly with CardPreview cross-links; Studied icon on hand cards is positioned in the left corner without overlap; keywords already present in card rules text (`Command`, `Transform`, `Retaliate`, etc.) are not redundantly printed; `Auto:On` button is removed and autopass stays always enabled; depleted cards display a slight rotation with zero neighbor overlap (`xvfb-run -a` verified) and full local suites pass.
