# Goal: OMEN-TEXTLESS-VARIANTS-001 — Full-Art Textless & 3D Parallax Card Cosmetic Variants

- **Goal ID:** `OMEN-TEXTLESS-VARIANTS-001`
- **Status:** `Approved / Queued (Wave 11B)` (requested & approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-textless-variants-001`
- **Dependencies:** `OMEN-CARD-VARIANTS-001` (done), `OMEN-STORE-001` (done), `OMEN-ART-005`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/store/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Cards/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Store/`
  - `Client/src/GlobalScripts/`
  - `Client/assets/shaders/`
  - `Client/tests/`
  - `Guides/docs/COSMETICS_STORE_DESIGN.md`
  - `goals/OMEN-TEXTLESS-VARIANTS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/{card,store,persistence}/`, or `Client/src/{Cards,DeckBuilder,Store}/`.

## Scope & Standing Invariants

Add **Textless Full-Art** and **3D Parallax Depth** card presentation as strictly cosmetic card variant upgrades (both stackable with alternate art and all 4 WebGL foil shaders, inherited across Transform, and bound to the exact same 3-copy canonical legality):
1. **Additive Protocol, Server Registry, Store & Persistence (`Server/`):**
   - Extend `CardP` and `CardVariantSelectionP` / deck persistence with additive cosmetic fields (`textless` / `CardFrameStyle` and `parallax_enabled` / `ParallaxStyle`) without reusing any protobuf field tags (`Scripts/protocol_schema.py --generate` & `--check`).
   - Integrate both Textless and Parallax cosmetic unlocks with `CardVariantRegistry`, `CosmeticCatalog` (`OMEN-STORE-001`), `PlayerProfileRecord` (`InMemory` + `DynamoDB`), `GameStateDeltaBuilder`, and `Transform` cosmetic inheritance.
   - Enforce strict 3-copy canonical deck/sideboard/run legality across all combinations of Standard, Textless, Parallax, Alt-Art, and Foil copies (zero gameplay impact).
2. **Client Full-Art Textless Rendering & Clarity Safeguards (`Client/`):**
   - Update `Card.gd`, `CollectionCard.gd`, and `SquareCard.gd` so cards marked Textless hide the rules-text panel/box and reveal full-bleed `5:7` artwork while keeping Nameplate, Cost, Knowledge icons, Attack/Health/Shield badges, and Keyword edge icons crisp and legible.
   - **Always-Visible Inspector Clarity:** Hovering or tapping a Textless card to open `CardPreview` / `RelatedCardPreview` ALWAYS renders the complete authoritative rules text, structured keywords, subtype line, and flavor text.
   - **Client Accessibility Override:** Add an Options toggle (`Always Show Rules Text on Textless Cards`, default `false`) so players who prefer full on-card text can locally override opponent/all Textless frames without affecting server state.
3. **Client 3D Parallax Cosmetic Upgrade (`Client/assets/shaders/card_parallax.gdshader` + `Card`/`CollectionCard`/`SquareCard`/`CardPreview`):**
   - Implement a smooth, WebGL2-safe **3D Parallax effect** cosmetic upgrade: subtle perspective tilt + depth-layered artwork/frame offset + specular depth highlight driven by pointer position (or gentle idle sway on touch/unhovered showcase) that makes upgraded cards pop with tangible depth.
   - Respect `MotionTokens` / Reduced Motion (falls back cleanly to a subtle static framed depth sheen with zero motion sickness when Reduced Motion is active).
   - Wire both Textless and Parallax toggles/previews into `CardVariantPickerModal` (Collection & DeckBuilder, `.deck`/Clipboard round-trip) and `Store` (`Card Variants` tab with live interactive preview).
4. **Verification:**
   - Java JUnit regressions (`CardVariantAndFoilTest` / `CosmeticStoreTest`: Textless & Parallax entitlements, Transform inheritance, delta sync, 3-copy cap, `InMemory`+`DynamoDB` persistence).
   - Godot headless regressions (`suite_card_variants.gd` + `suite_store.gd`) and `xvfb-run -a` screenshots inspected via `view_file` comparing Standard vs Textless vs Parallax (with and without Foil shaders, on Board, in Hand, in Collection, in Store, and in `CardPreview` inspector).

## Acceptance Criteria

- [x] Additive protobuf fields, `CardVariantRegistry`, `CosmeticCatalog` store unlocks, `OMEN-DB-001` persistence, delta sync, and Transform inheritance support both Textless and 3D Parallax card cosmetic upgrades cleanly (`protocol_schema.py --check` passes; 3-copy canonical cap enforced).
- [x] `Card`, `CollectionCard`, and `SquareCard` render Textless variants with rules-text hidden and full-bleed `5:7` art exposed (keeping Name/Cost/Knowledge/Stats/Keyword icons clear), while `CardPreview` always displays full authoritative rules text.
- [x] WebGL2-safe 3D Parallax shader/tilt effect renders smoothly across cards, previews, and Store with Reduced-Motion static fallback; `CardVariantPickerModal`, `Store`, `.deck`/Clipboard import-export, and the Options `"Always Show Rules Text"` override pass `xvfb-run -a` visual verification.
- [x] Full local verification passes (`mvn -B -o test`, `Client/` headless suites, `Scripts/run_backend_integration.py --port 0`, Python tests).

## Verification Log (2026-12-12)
- `python3 Scripts/protocol_schema.py --check`: PASS (0 drift)
- `python3 .agents/scripts/goal_ctl.py verify OMEN-TEXTLESS-VARIANTS-001 --cwd /tmp/omen-wt/omen-textless-variants-001`: PASS
  - `protocol`: 4/4 tests, `schema_rc=0`
  - `server`: 1623/1623 JUnit tests (0 failures, 0 errors, 0 skipped; incl. `CardVariantAndFoilTest` 12/12, `CosmeticStoreTest` 15/15)
  - `client`: 11/11 headless suites PASS (incl. `deck_collection` / `suite_card_variants.gd` and `menu_and_assets` / `suite_store.gd`)
  - `integration:full`: 146 checks, 0 failures
- `OMEN_VARIANTS_SHOTS_DIR=/tmp/textless-shots xvfb-run -a godot --path Client --resolution 1920x1080 res://tests/card_variants_visual_check.tscn`: PASS — visually inspected `variants_textless_and_parallax_showcase.png` and `variants_deckbuilder_picker_modal.png` via `view_file` (Standard vs Full-Art Textless vs 3D Parallax+Prism vs Textless+Parallax+Etched Gold+Alt Art vs Inspector Preview always showing full rules text, plus `CardVariantPickerModal` Frame & Depth Upgrades toggles).

