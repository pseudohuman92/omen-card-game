# Goal: OMEN-LORE-006 — Lore-Accurate Card Renames, Subtypes & Right-Click Modal Flavor Text

- **Goal ID:** `OMEN-LORE-006`
- **Status:** `In Progress — Phase 2 Implementation` (user approved all 3 recommendations 2026-12-11: additive `CardP.flavor_text` + JSON, dedicated right-hand `CardPreview` Lore block, full core batch of 24 renames + 11 subtypes + flavor texts for all 272 cards)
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
- [ ] **Phase 2:** Apply all approved renames, subtype adjustments, and `flavorText` across `Guides/omen_cards.json`, `Server/`, `Card Art/`, and protobuf bindings (`Scripts/protocol_schema.py --check` 0 drift).
- [ ] **Right-Click Modal Rendering:** Display flavor text cleanly in the right-click card preview modal (`CardPreview`), verified via `xvfb-run -a` Godot screenshots inspected locally and covered by client regressions.
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py --strict`, `Scripts/protocol_schema.py --check`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Phase 1 Verification Log (2026-12-11)

- Proposal integrity check against `Guides/omen_cards.json`: 257/257 unique `base.*` IDs covered (0 missing, 0 duplicates), 24/24 rename source names exact-matched, 11/11 subtype source tuples exact-matched, 0 Aegis sovereign-framing violations.
- `python3 -B -W error -m unittest discover -s Scripts -v`: **77/77 passed**.
