# Goal: OMEN-LORE-006 — Lore-Accurate Card Renames, Subtypes & Right-Click Modal Flavor Text

- **Goal ID:** `OMEN-LORE-006`
- **Status:** `Completed (Ready for Merge)` (2026-12-11 — Phase 2 implemented & locally verified on `work/omen-lore-006`)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-006`
- **Dependencies:** `OMEN-LORE-005`, `OMEN-LORE-004`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Guides/docs/LORE_CARD_RENAME_AND_FLAVOR_PROPOSAL.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `Card Art/`
  - `goals/OMEN-LORE-006.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, `Server/src/main/proto/`, `Card Art/`, or `Client/src/Cards/` (`OMEN-BALANCE-002`, `OMEN-SET-001`, `OMEN-PROTO-003`, `OMEN-CLIENT-UI-001`, `OMEN-ART-003`).

## Scope & Standing Invariants

Align the entire card pool's display names, subtypes, and flavor text with OMEN's expanded Dark Low Fantasy canon (`OMEN-LORE-005`), and render card flavor text in the Godot right-click `CardPreview` modal:
1. **Phase 1 — Lore-Accurate Rename, Subtype & Flavor-Text Proposal (Design Approval Gate):**
   - Audit all cards in `Guides/omen_cards.json` against the `OMEN-LORE-005` Subtype & Naming Glossary.
   - Draft `Guides/docs/LORE_CARD_RENAME_AND_FLAVOR_PROPOSAL.md` proposing: (a) lore-accurate card display-name updates (preserving all stable `base.*` card IDs), (b) canonical subtype adjustments (preserving mechanical subtype synergies — flag any mechanical impact explicitly), and (c) evocative, concise Dark Low Fantasy flavor text for every card.
   - Escalate the proposal (plus proto/JSON `flavorText` schema choice) for explicit user sign-off before mutating `Guides/omen_cards.json`, `Server/`, `Card Art/`, or `Client/`.
2. **Phase 2 — Full Implementation & Right-Click Preview Modal:**
   - Apply approved renames, subtype adjustments, and `flavorText` across `Guides/omen_cards.json`, `Server/` (`Card` / `Types.proto` additive field, never reusing tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`), and `Card Art/` (`git mv` matching renamed display names, 0 `artwork_audit.py --strict` errors).
   - Render italicized, visually distinct flavor text cleanly inside the Godot right-click card preview modal (`Client/src/Cards/CardPreview.*`) without breaking card text layout or overflow; verify with real `xvfb-run -a` viewport screenshots inspected locally.

## Acceptance Criteria

- [x] **Phase 1:** Delivered `Guides/docs/LORE_CARD_RENAME_AND_FLAVOR_PROPOSAL.md` (2026-12-11) auditing all **257/257** cards in `Guides/omen_cards.json`: **24** proposed core display-name renames (plus 6 optional Colorless Tome/Action renames; all `base.*` IDs preserved), **11** proposed core subtype adjustments (plus 1 optional `Security Officer` adjustment and optional `Drone` enum note; 0 mechanical impact verified across `Server/` `hasSubtype()` callers), **257/257** Dark Low Fantasy flavor texts, and the 3-decision Phase 2 Schema & UI Design Gate awaiting explicit user sign-off. Zero production files modified in Phase 1.
- [x] **Phase 2:** Applied all **24** core display-name renames (preserving all `base.*` IDs, updating 6 linked Transform/token rules-text references, `TutorialScenarioCatalog.java`, `RelatedCardPreview.gd`, `Website/factions.html`, and `git mv` of 24 `Card Art/base/*.png` files), all **11** canonical subtype adjustments, and **272/272** Dark Low Fantasy `"flavorText"` entries (257 proposal + 15 `OMEN-BALANCE-002` cards) across `Guides/omen_cards.json`, `Server/src/main/proto/Types.proto` (additive `CardP.flavor_text = 38`), `Server/src/main/java/com/visitor/card/Card.java` + `CardFlavorCatalog.java`, and regenerated `Client/src/proto/*.gd` (`Scripts/protocol_schema.py --check` 0 drift).
- [x] **Right-Click Modal Rendering:** Rendered italicized (`Barlow-Italic.ttf`) Lore quote block inside `CardPreview.gd`'s right-hand side panel (`ui_panel_tooltip.tres` + `ui_panel_inset.tres`, hidden gracefully when `flavor_text` is empty, zero card-text overflow). Verified via `xvfb-run -a` 1920×1080 Godot viewport screenshots (`/tmp/omen-lore006-check/preview_with_keywords_and_lore.png` — *Threshold Assassin* + *Sworn Executioner* + Lore + Keywords; `preview_flavor_only.png` — *Total Containment Mandate* + Lore + Command) inspected locally and covered by `suite_card_ui_controls.gd` regressions.
- [x] Pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py --strict`, `Scripts/protocol_schema.py --check`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Phase 1 Verification Log (2026-12-11)

- Proposal integrity check against `Guides/omen_cards.json`: 257/257 unique `base.*` IDs covered (0 missing, 0 duplicates), 24/24 rename source names exact-matched, 11/11 subtype source tuples exact-matched, 0 Aegis sovereign-framing violations.
- `python3 -B -W error -m unittest discover -s Scripts -v`: **77/77 passed**.

## Phase 2 Verification Log (2026-12-11)

- `python3 Scripts/protocol_schema.py --generate && python3 Scripts/protocol_schema.py --check`: **0 drift** (`CardP.flavor_text = 38` additive tag; `Types.gd` + 4 message bindings regenerated).
- `python3 Scripts/artwork_audit.py --strict`: **272/272** verified, 0 missing, 0 orphaned, 0 duplicates, 0 issues.
- `python3 -B -W error -m unittest discover -s Scripts -v`: **77/77 passed**.
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-lore-006`: **1423/1423 passed** (0 failures, 0 errors, 0 skipped; includes new `OmenLore006RegressionTest` verifying 272/272 `CardP.flavor_text` parity, 24 renames, 11 subtypes, and `GameStateDeltaBuilder` patch preservation + Transform upsert).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-lore-006`: **11/11 headless suites passed** (including new `CardPreview` Lore block + `RelatedCardPreview.to_card` `flavorText` regressions in `suite_card_ui_controls.gd`).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-lore-006`: **120/120 checks passed** (`--port 0`, 0 failures).
- Visual verification (`timeout 45s xvfb-run -a godot --path Client --audio-driver Dummy --rendering-driver opengl3 /tmp/omen-lore006-check/capture.tscn`): inspected `preview_with_keywords_and_lore.png` and `preview_flavor_only.png` locally — crisp `Barlow-Italic` Lore block in `ui_panel_inset.tres` above `KEYWORD ABILITIES`, zero clipping/overlap/card-text overflow.
