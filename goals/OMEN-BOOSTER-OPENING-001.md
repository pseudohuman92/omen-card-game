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
   - Add additive protobuf messages (`OpenCosmeticBoosterRequest` / `OpenCosmeticBoosterResponse` with 5 distinct unowned `CosmeticBoosterSlotP` entries; never reuse field tags; verify `Scripts/protocol_schema.py --check`).
   - Extend `CosmeticStoreService` & `CosmeticCatalog` with a Cosmetic Variant Booster SKU (purchasable with Omen Shards — immediately testable with guest `999,999` Omen Shards) that enforces **strict zero-duplicate protection (user ruling 2026-12-12)**:
     - Roll **5 distinct unowned** alternate art / foil / textless / 3D parallax card cosmetic drops exclusively from the player's unowned cosmetic pool (zero within-pack duplicates and zero already-owned cosmetics).
     - Atomically deduct Omen Shards and persist all 5 grants to `PlayerProfileRecord`.
     - If fewer than 5 unowned eligible cosmetics remain (including when the player already owns all eligible cosmetics), cleanly reject the purchase without deducting Shards and return a clear status (`BOOSTER_POOL_EXHAUSTED`) so the Store UI disables purchase with an `"All Cosmetics Owned"` / `"Not Enough Unowned Cosmetics"` indicator.
2. **Dark Low Fantasy Booster Opening Screen & Unseal Animation (`Client/src/Store/`):**
   - Create a dedicated Booster Opening screen accessible from `Store` (and quick-launch from `MainMenu` / post-purchase):
     - Sealed Dark Low Fantasy OMEN booster pack centerpiece with click/drag-to-tear unseal animation, light burst, and SFX (`SoundManager`), respecting Reduced Motion (`MotionTokens`).
     - **5 face-down cards** fanned in a clean showcase row (using the active OMEN card back) that players can flip individually or reveal all at once with flip animations, tier glow accents, and live WebGL2 **alternate art + foil + textless + 3D parallax** shaders.
     - Hover/click `CardPreview` on every revealed card, crisp `"NEW"` badges, `"Equip Now"` quick action, and `"Open Another"` (automatically disabled when `< 5` unowned cosmetics remain) / `"Return to Store"` controls.
3. **Offline/Preview Fallback & Visual Verification:**
   - Support local deterministic preview opening when offline/disconnected (tracking locally owned cosmetics so zero duplicates appear in preview mode too) so UI tests and local demos work seamlessly.
   - Verify with Server JUnit tests (explicitly asserting zero duplicates across repeated openings and clean rejection without Shard deduction when `< 5` unowned remain), Godot headless regressions, `Scripts/protocol_schema.py --check`, `integration:full`, and `xvfb-run -a` screenshots (sealed pack, mid-reveal, all 5 revealed cards) inspected via `view_file`.

## Acceptance Criteria

- [ ] Server-authoritative cosmetic booster opening atomically deducts Omen Shards, rolls 5 distinct unowned alternate art / foil / textless / parallax cosmetic drops (zero within-pack duplicates and zero already-owned items), persists grants, and cleanly rejects without charging Shards when `< 5` unowned eligible cosmetics remain.
- [ ] Booster Opening Screen features a crisp pack-unsealing animation (respecting Reduced Motion) and 5 interactive revealable cards rendering live alternate art / foil / parallax variants with `"NEW"` badges, `CardPreview`, `"Equip Now"`, and pool-exhausted UI state.
- [ ] Full local verification passes (`protocol_schema.py --check`, Server JUnit, Client headless suites, `--port 0` integration, Python tests, and `xvfb-run -a` screenshots).
