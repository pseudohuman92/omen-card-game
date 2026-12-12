# Goal: OMEN-BOOSTER-OPENING-001 — Cosmetic Booster Pack Opening Screen & Reveal Animation

- **Goal ID:** `OMEN-BOOSTER-OPENING-001`
- **Status:** `Approved / Queued (Wave 13B)` (requested & approved by user 2026-12-12)
- **Priority:** `P2`
- **Branch:** `work/omen-booster-opening-001`
- **Dependencies:** `OMEN-STORE-001` (done), `OMEN-CARD-VARIANTS-001` (done), `OMEN-TEXTLESS-VARIANTS-001` (done), `OMEN-UI-ASSETS-001` (done), `OMEN-PROGRESSION-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` optional for bespoke sealed booster pack wrapper PNG)
- **Declared Write Prefixes:**
  - `Guides/docs/COSMETICS_STORE_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/store/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Store/`
  - `Client/src/MainMenu/`
  - `Client/src/GlobalScripts/`
  - `Client/assets/ui/`
  - `Client/tests/`
  - `goals/OMEN-BOOSTER-OPENING-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/store/`, or `Client/src/Store/`.

## Scope & Standing Invariants

Build a dramatic, tactile, strictly **cosmetics-only** **Booster Pack Opening Screen** integrated with `OMEN-STORE-001` (purchasable with Omen Shards, zero pay-to-win gameplay power):
1. **Server-Authoritative Cosmetic Booster Opening (`Server/`):**
   - Add additive protobuf messages (`OpenCosmeticBoosterRequest` / `OpenCosmeticBoosterResponse` with `1..5` distinct unowned `CosmeticBoosterSlotP` entries + `refunded_shards` for unfilled slots when `< 5` unowned remain; never reuse field tags; verify `Scripts/protocol_schema.py --check`).
   - Extend `CosmeticStoreService` & `CosmeticCatalog` with a Cosmetic Variant Booster SKU (purchasable with Omen Shards — immediately testable with guest `999,999` Omen Shards) that enforces **strict zero-duplicate protection (user ruling 2026-12-12)**:
     - Roll up to **5 distinct unowned** alternate art / foil / textless / 3D parallax card cosmetic drops exclusively from the player's unowned cosmetic pool (zero within-pack duplicates and zero already-owned cosmetics).
     - If `1..4` unowned eligible cosmetics remain (`k < 5`), grant all `k` remaining unowned cosmetics and **proportionally refund `(5 - k) / 5` of the booster's Omen Shard price** (`refunded_shards = boosterPrice * (5 - k) / 5`, or net charge `boosterPrice - refunded_shards`) for the unfilled slots.
     - Only prevent purchasing/opening when **all eligible cosmetics are owned (`0` unowned remaining)**: cleanly reject without deducting Shards (`BOOSTER_POOL_EXHAUSTED`) so the Store UI disables purchase with an `"All Cosmetics Owned"` indicator.
2. **Dark Low Fantasy Booster Opening Screen & Unseal Animation (`Client/src/Store/`):**
   - Create a dedicated Booster Opening screen accessible from `Store` (and quick-launch from `MainMenu` / post-purchase):
     - Sealed Dark Low Fantasy OMEN booster pack centerpiece with click/drag-to-tear unseal animation, light burst, and SFX (`SoundManager`), respecting Reduced Motion (`MotionTokens`).
     - **Up to 5 face-down cards** (`k = 1..5`) fanned in a clean showcase row (using the active OMEN card back) that players can flip individually or reveal all at once with flip animations, tier glow accents, and live WebGL2 **alternate art + foil + textless + 3D parallax** shaders.
     - Hover/click `CardPreview` on every revealed card, crisp `"NEW"` badges, clear proportional refund banner when `k < 5` (`"+N Omen Shards refunded for unfilled slots"`), `"Equip Now"` quick action, and `"Open Another"` (automatically disabled only when `0` unowned cosmetics remain) / `"Return to Store"` controls.
3. **Offline/Preview Fallback & Visual Verification:**
   - Support local deterministic preview opening when offline/disconnected (tracking locally owned cosmetics with the same zero-duplicate + proportional refund + 0-remaining block logic) so UI tests and local demos work seamlessly.
   - Verify with Server JUnit tests (explicitly asserting zero duplicates across repeated openings, exact proportional Shard refund when `1..4` unowned remain, and clean rejection without Shard deduction when `0` remain), Godot headless regressions, `Scripts/protocol_schema.py --check`, `integration:full`, and `xvfb-run -a` screenshots (sealed pack, mid-reveal, revealed cards) inspected via `view_file`.

## Acceptance Criteria

- [ ] Server-authoritative cosmetic booster opening rolls up to 5 distinct unowned alternate art / foil / textless / parallax cosmetic drops (zero within-pack duplicates and zero already-owned items), grants all `k` remaining unowned items with exact proportional Omen Shard refund when `1 <= k < 5`, and blocks purchasing/opening without charging Shards only when `0` unowned eligible cosmetics remain.
- [ ] Booster Opening Screen features a crisp pack-unsealing animation (respecting Reduced Motion) and interactive revealable cards rendering live alternate art / foil / parallax variants with `"NEW"` badges, proportional refund notice when `k < 5`, `CardPreview`, `"Equip Now"`, and `"All Cosmetics Owned"` disabled state at `0` remaining.
- [ ] Full local verification passes (`protocol_schema.py --check`, Server JUnit, Client headless suites, `--port 0` integration, Python tests, and `xvfb-run -a` screenshots).
