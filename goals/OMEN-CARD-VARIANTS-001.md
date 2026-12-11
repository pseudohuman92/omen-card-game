# Goal: OMEN-CARD-VARIANTS-001 — Card Alternate Art & Foiling Variant Support

- **Goal ID:** `OMEN-CARD-VARIANTS-001`
- **Status:** `Planned` (registered by user 2026-12-11; P3)
- **Priority:** `P3`
- **Branch:** `work/omen-card-variants-001`
- **Dependencies:** `OMEN-CLIENT-UI-001` (done, `aed4f5b`), `OMEN-CLIENT-ANIM-001`, `OMEN-LORE-006`, `OMEN-SET-001`, `OMEN-DB-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Cards/`
  - `Client/src/DeckBuilder/`
  - `Client/assets/shaders/`
  - `Client/tests/`
  - `Card Art/`
  - `goals/OMEN-CARD-VARIANTS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Client/src/Cards/`, or `Guides/omen_cards.json`.

## Scope & Standing Invariants

Add end-to-end cosmetic card variant support (alternate art styles + multiple foiling treatments) without altering gameplay rules, card legality, or copy limits:
1. **Variant & Foil Schema (`Server/` + `Proto`):** Add additive `art_variant_id` and `foil_style` (`STANDARD`, `BRUSHED_METAL`, `PRISM_SHEEN`, `ETCHED_GOLD`, `VOID_FOIL`) fields on `CardP` / deck serialization (never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`), keeping gameplay identity strictly keyed on canonical card ID (`base.*` / `set2.*`) so mixed variants share the 3-copy constructed limit.
2. **Client Rendering & Deck/Collection Picker (`Client/`):** Implement lightweight, WebGL-safe foiling overlay effects (`CanvasItem` / optional shader with Reduced-Motion fallback) and alternate-art texture resolution across `Card`, `SquareCard`, `CollectionCard`, and `CardPreview`; add a clean variant/foil selector in Collection & DeckBuilder and persist owned/selected variants via `OMEN-DB-001`.
3. **Verification:** Ship sample alternate-art + foil showcases verified via `xvfb-run -a` captures inspected locally, preserve `Scripts/artwork_audit.py --strict`, `Scripts/protocol_schema.py --check`, and pass full Server/Client/Integration/Python suites.

## Acceptance Criteria

- [ ] Additive `art_variant_id` & `foil_style` schema implemented across `Server/`, `Proto`, and `OMEN-DB-001` persistence while keeping canonical card-ID deck legality intact.
- [ ] Godot client renders alternate art and multiple foil treatments cleanly across Board, Hand, Collection, DeckBuilder, and `CardPreview` (with Reduced-Motion fallback), verified via `xvfb-run -a`.
- [ ] Pass `protocol_schema.py --check`, `artwork_audit.py --strict`, Server, Client (`11/11`), Integration (`--port 0`), and Python tests.
