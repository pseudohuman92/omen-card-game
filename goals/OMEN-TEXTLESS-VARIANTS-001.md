# Goal: OMEN-TEXTLESS-VARIANTS-001 — Full-Art Textless Card Cosmetic Variants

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
  - `Client/tests/`
  - `Guides/docs/COSMETICS_STORE_DESIGN.md`
  - `goals/OMEN-TEXTLESS-VARIANTS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/{card,store,persistence}/`, or `Client/src/{Cards,DeckBuilder,Store}/`.

## Scope & Standing Invariants

Add **Textless Full-Art** card presentation as a strictly cosmetic card variant option where the card's rules-text box is hidden on the card face so the full `5:7` Dark Low Fantasy illustration shines cleanly, while preserving 100% gameplay clarity, 3-copy legality, and accessibility:
1. **Additive Protocol, Server Registry, Store & Persistence (`Server/`):**
   - Extend `CardP` and `CardVariantSelectionP` / deck persistence with an additive boolean/enum field (`textless` / `CardFrameStyle`: `STANDARD`, `TEXTLESS`) without reusing any protobuf field tags (`Scripts/protocol_schema.py --generate` & `--check`).
   - Integrate with `CardVariantRegistry`, `CosmeticCatalog` (`OMEN-STORE-001`), `PlayerProfileRecord` (`InMemory` + `DynamoDB`), `GameStateDeltaBuilder`, and `Transform` cosmetic inheritance (a Textless card retains Textless presentation across Transform and stacks seamlessly with both alternate art and all 4 WebGL foil shaders!).
   - Enforce strict 3-copy canonical deck/sideboard/run legality (Textless copies share the exact same canonical card ID and 3-copy cap as Standard copies; zero gameplay impact).
2. **Client Full-Art Textless Rendering & Clarity Safeguards (`Client/`):**
   - Update `Card.gd`, `CollectionCard.gd`, and `SquareCard.gd` so cards marked Textless hide the rules-text panel/box and reveal full-bleed `5:7` artwork while keeping Nameplate, Cost, Knowledge icons, Attack/Health/Shield badges, and Keyword edge icons crisp and legible.
   - **Always-Visible Inspector Clarity:** Hovering or tapping a Textless card to open `CardPreview` / `RelatedCardPreview` ALWAYS renders the complete authoritative rules text, structured keywords, subtype line, and flavor text (never hides rules text in the inspector).
   - **Client Accessibility Override:** Add an Options toggle (`Always Show Rules Text on Textless Cards`, default `false`) so players who prefer full on-card text can locally override opponent/all Textless frames without affecting server state.
   - Wire Textless toggle/preview into `CardVariantPickerModal` (Collection & DeckBuilder, `.deck`/Clipboard round-trip) and `Store` (`Card Variants` tab with live full-art preview).
3. **Verification:**
   - Java JUnit regressions (`CardVariantAndFoilTest` / `CosmeticStoreTest`: Textless entitlement, Transform inheritance, delta sync, 3-copy cap across Standard+Textless, `InMemory`+`DynamoDB` persistence).
   - Godot headless regressions (`suite_card_variants.gd` + `suite_store.gd`) and `xvfb-run -a` screenshots inspected via `view_file` comparing Standard vs Textless (with and without Foil shaders, on Board, in Hand, in Collection, and in `CardPreview` inspector).

## Acceptance Criteria

- [ ] Additive protobuf field, `CardVariantRegistry`, `CosmeticCatalog` store unlocks, `OMEN-DB-001` persistence, delta sync, and Transform inheritance support Textless card variants cleanly (`protocol_schema.py --check` passes; 3-copy canonical cap enforced).
- [ ] `Card`, `CollectionCard`, and `SquareCard` render Textless variants with rules-text hidden and full-bleed `5:7` art exposed (keeping Name/Cost/Knowledge/Stats/Keyword icons clear), while `CardPreview` always displays full authoritative rules text.
- [ ] `CardVariantPickerModal`, `Store`, `.deck`/Clipboard import-export, and the Options `"Always Show Rules Text"` override work cleanly and are visually verified via `xvfb-run -a`.
- [ ] Full local verification passes (`mvn -B -o test`, `Client/` headless suites, `Scripts/run_backend_integration.py --port 0`, Python tests).
