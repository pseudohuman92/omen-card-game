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
   - Add additive protobuf messages (`OpenCosmeticBoosterRequest` / `OpenCosmeticBoosterResponse` with 5 rolled `CosmeticBoosterSlotP` entries + shard refund for duplicates; never reuse field tags; verify `Scripts/protocol_schema.py --check`).
   - Extend `CosmeticStoreService` & `CosmeticCatalog` with a Cosmetic Variant Booster SKU (purchasable with Omen Shards — immediately testable with guest `999,999` Omen Shards) that atomically deducts Shards, rolls **5 alternate art / foil / textless / 3D parallax card cosmetic drops** deterministically/fairly, grants unowned cosmetics to `PlayerProfileRecord`, and converts duplicate pulls into Omen Shard refunds.
2. **Dark Low Fantasy Booster Opening Screen & Unseal Animation (`Client/src/Store/`):**
   - Create a dedicated Booster Opening screen accessible from `Store` (and quick-launch from `MainMenu` / post-purchase):
     - Sealed Dark Low Fantasy OMEN booster pack centerpiece with click/drag-to-tear unseal animation, light burst, and SFX (`SoundManager`), respecting Reduced Motion (`MotionTokens`).
     - **5 face-down cards** fanned in a clean showcase row (using the active OMEN card back) that players can flip individually or reveal all at once with flip animations, tier glow accents, and live WebGL2 **alternate art + foil + textless + 3D parallax** shaders.
     - Hover/click `CardPreview` on every revealed card, clear `"NEW"` vs `"DUPLICATE (+N SHARDS)"` badges, `"Equip Now"` quick action, and `"Open Another"` / `"Return to Store"` controls.
3. **Offline/Preview Fallback & Visual Verification:**
   - Support local deterministic preview opening when offline/disconnected so UI tests and local demos work seamlessly.
   - Verify with Server JUnit tests, Godot headless regressions, `Scripts/protocol_schema.py --check`, `integration:full`, and `xvfb-run -a` screenshots (sealed pack, mid-reveal, all 5 revealed cards) inspected via `view_file`.

## Acceptance Criteria

- [ ] Server-authoritative cosmetic booster opening atomically deducts Omen Shards, rolls 5 alternate art / foil / textless / parallax cosmetic drops, persists grants, and refunds duplicate pulls cleanly.
- [ ] Booster Opening Screen features a crisp pack-unsealing animation (respecting Reduced Motion) and 5 interactive revealable cards rendering live alternate art / foil / parallax variants with `NEW` / duplicate refund badges and `CardPreview`.
- [ ] Full local verification passes (`protocol_schema.py --check`, Server JUnit, Client headless suites, `--port 0` integration, Python tests, and `xvfb-run -a` screenshots).
