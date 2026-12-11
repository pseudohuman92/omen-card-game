# Goal: OMEN-CARD-VARIANTS-001 — Card Alternate Art & Foiling Variant Support

- **Goal ID:** `OMEN-CARD-VARIANTS-001`
- **Status:** `Verified` (ready for serialized merge; completed 2026-12-11)
- **Priority:** `P3`
- **Branch:** `work/omen-card-variants-001`
- **Dependencies:** `OMEN-CLIENT-UI-001` (done, `aed4f5b`), `OMEN-CLIENT-ANIM-001` (done), `OMEN-LORE-006` (done), `OMEN-SET-001` (done), `OMEN-DB-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Cards/`
  - `Client/src/DeckBuilder/`
  - `Client/src/GlobalScripts/`
  - `Client/assets/shaders/`
  - `Client/tests/`
  - `Card Art/`
  - `Scripts/artwork_audit.py`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `Scripts/run_backend_integration.py`
  - `goals/OMEN-CARD-VARIANTS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Client/src/Cards/`, or `Guides/omen_cards.json`.

## Scope & Standing Invariants

Add end-to-end cosmetic card variant support (alternate art styles + multiple foiling treatments) without altering gameplay rules, card legality, or copy limits:
1. **Variant & Foil Schema (`Server/` + `Proto`):** Added additive `enum FoilStyle` (`STANDARD = 0`, `BRUSHED_METAL = 1`, `PRISM_SHEEN = 2`, `ETCHED_GOLD = 3`, `VOID_FOIL = 4`), `CardVariantPreferenceP`, `CardVariantCatalogEntryP`, `CardP.art_variant_id` (tag 39), `CardP.foil_style` (tag 40), `SetCardVariantPreference`/`GetCardVariants` client requests, and `CardVariantsResponse` / `LoginResponse` / `GetCollectionResponse` fields (zero tag reuse; GDScript bindings regenerated via `Scripts/protocol_schema.py --generate`). Created `CardVariantRegistry` with all 5 flagship `alt_01` variants, all 5 foil definitions, pluggable `OMEN-STORE-001` `EntitlementPolicy` seam, graceful standard fallback on unknown/unowned/unsafe specs, and canonical copy-limit enforcement across `Deck`, `Bo3SideboardValidator`, `TournamentRunValidator`, and `Draft`, plus Transform cosmetic inheritance (`Card.inheritTransformRuntimeStateFrom`), `Card.freshCopy`, `GameStateDeltaBuilder`, and `OMEN-DB-001` persistence (`PlayerProfileRecord`, `SavedDeckRecord`, `InMemory` & `DynamoDB`).
2. **Client Rendering & Deck/Collection Picker (`Client/`):** Authored 4 WebGL2/OpenGL3-safe `canvas_item` foil shaders (`foil_brushed_metal.gdshader`, `foil_prism_sheen.gdshader`, `foil_etched_gold.gdshader`, `foil_void_foil.gdshader`) with automatic Reduced-Motion static catchlight fallback (`FoilOverlayController.gd`), alternate-art texture resolution (`CardVariantCatalog.gd` + `CardScript.gd`) uniformly across `Card`, `SquareCard`, `CollectionCard`, `CardPreview` (`CosmeticVariantBadge` + `CustomizeStyleButton`), and `RelatedCardPreview`, hidden face-down card safety, and Dark Low Fantasy `CardVariantPickerModal.gd` integrated into Collection & DeckBuilder (`.deck` & Clipboard round-trip with strict 3-copy canonical limits).
3. **Flagship Alternate-Art Showcase & Audit (`Card Art/variants/` + `Scripts/artwork_audit.py`):** Staged 5 flagship 750×1050 (5:7) opaque PNGs (1 per faction: `Oracle of Singularity__alt_01.png`, `Apex Predator__alt_01.png`, `Exalted Pactkeeper__alt_01.png`, `Alchemical Cataclysm__alt_01.png`, `Directorate Apex Rig__alt_01.png`) and extended `Scripts/artwork_audit.py --strict` to validate variant PNG naming, canonical card targets, 5:7 ratio, borders, and duplicate absence while preserving all 272 main catalog metrics.

## Acceptance Criteria

- [x] Additive `art_variant_id` & `foil_style` schema implemented across `Server/`, `Proto`, and `OMEN-DB-001` persistence while keeping canonical card-ID deck legality intact.
- [x] Godot client renders alternate art and multiple foil treatments cleanly across Board, Hand, Collection, DeckBuilder, and `CardPreview` (with Reduced-Motion fallback), verified via `xvfb-run -a`.
- [x] Pass `protocol_schema.py --check`, `artwork_audit.py --strict`, Server, Client (`11/11`), Integration (`--port 0`), and Python tests.

## Verification Log

- `python3 Scripts/artwork_audit.py --strict`: PASS (`total=272`, `existing=272`, `missing=0`, `variants_total=5`, `variant_issues=0`, `variant_dups=0`).
- `OMEN_VARIANTS_SHOTS_DIR=/tmp/omen-variants-screenshots xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/card_variants_visual_check.tscn`: PASS (visually inspected `variants_showcase_all_foils_and_alts.png`, `variants_deckbuilder_picker_modal.png`, and `variants_board_live_match.png`).
- `python3 .agents/scripts/goal_ctl.py verify OMEN-CARD-VARIANTS-001 --cwd /tmp/omen-wt/omen-card-variants-001`: PASS
  - `python(test_*.py)`: 78 tests, 0 failures, 0 errors
  - `protocol`: `schema_rc=0`, 4 tests, 0 failures, 0 errors
  - `server`: 1567 tests, 0 failures, 0 errors, 0 skipped (incl. 11 tests in `CardVariantAndFoilTest`)
  - `client` (11/11 headless suites): PASS (`deck_collection` incl. `suite_card_variants.gd`: 132 checks, 0 failures)
  - `integration:full`: 138 checks, 0 failures
- **Deployment Trigger Touched:** `yes` (`Client/assets/shaders/`, `Client/`, `Server/`, `Card Art/variants/`). Do not deploy without explicit user approval.
