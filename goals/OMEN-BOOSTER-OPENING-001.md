# Goal: OMEN-BOOSTER-OPENING-001 — Cosmetic Booster Pack Opening Screen & Reveal Animation

- **Goal ID:** `OMEN-BOOSTER-OPENING-001`
- **Status:** `Approved / Queued (Wave 13A — Cosmetic Boosters & Bulk Apply)` (approved by user 2026-12-12)
- **Priority:** `P2`
- **Branch:** `work/omen-booster-opening-001`
- **Dependencies:** `OMEN-STORE-001` (done), `OMEN-CARD-VARIANTS-001` (done), `OMEN-TEXTLESS-VARIANTS-001` (done), `OMEN-UI-ASSETS-001` (done), `OMEN-HISTORY-001`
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
  - `Client/src/DeckBuilder/`
  - `Client/src/MainMenu/`
  - `Client/src/GlobalScripts/`
  - `Client/assets/ui/`
  - `Client/tests/`
  - `goals/OMEN-BOOSTER-OPENING-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/store/`, or `Client/src/{Store,DeckBuilder}/`.

## Scope & Standing Invariants

Build a dramatic, tactile, strictly **cosmetics-only** **Booster Pack Opening Screen** integrated with `OMEN-STORE-001` (purchasable with Omen Shards, zero pay-to-win gameplay power):
1. **Server-Authoritative Set-Specific Cosmetic Booster Opening (`Server/`):**
   - Add additive protobuf messages (`OpenCosmeticBoosterRequest` carrying `set_code` / booster SKU, `OpenCosmeticBoosterResponse` with `set_code`, `1..5` distinct unowned `CosmeticBoosterSlotP` entries + `refunded_shards` for unfilled slots when `< 5` unowned remain in that set; never reuse field tags; verify `Scripts/protocol_schema.py --check`).
   - Extend `CosmeticStoreService` & `CosmeticCatalog` with **set-specific** Cosmetic Variant Booster SKUs (e.g., **Set 1 (`base`) Cosmetic Booster** and **Set 2 (`set2`) Cosmetic Booster**, extensible to any future set; purchasable with Omen Shards — immediately testable with guest `999,999` Omen Shards) enforcing **strict per-set zero-duplicate protection (user rulings 2026-12-12)**:
     - Roll up to **5 distinct unowned** alternate art / foil / textless / 3D parallax card cosmetic drops exclusively from unowned cosmetics belonging to cards in the requested **`set_code`** (zero within-pack duplicates, zero already-owned cosmetics, zero cross-set leakage).
     - If `1..4` unowned eligible cosmetics remain in that set (`k < 5`), grant all `k` remaining unowned cosmetics for that set and **proportionally refund `(5 - k) / 5` of the booster's Omen Shard price** (`refunded_shards = boosterPrice * (5 - k) / 5`, or net charge `boosterPrice - refunded_shards`) for the unfilled slots.
     - Only prevent purchasing/opening a set's booster when **all eligible cosmetics in that set are owned (`0` unowned remaining for `set_code`)**: cleanly reject without deducting Shards (`BOOSTER_POOL_EXHAUSTED`) so the Store UI disables that specific set's booster with an `"All Set Cosmetics Owned"` indicator while other sets remain purchasable.
2. **Dark Low Fantasy Set-Specific Booster Opening Screen & Unseal Animation (`Client/src/Store/`):**
   - Create a dedicated Booster Opening screen accessible from `Store` (and quick-launch from `MainMenu` / post-purchase) with set-specific booster pack selection/display (**Set 1** vs **Set 2**, showing per-set unowned count and distinct set wrapper styling):
     - Sealed Dark Low Fantasy OMEN set-themed booster pack centerpiece with click/drag-to-tear unseal animation, light burst, and SFX (`SoundManager`), respecting Reduced Motion (`MotionTokens`).
     - **Up to 5 face-down cards** (`k = 1..5`) fanned in a clean showcase row (using the active OMEN card back) that players can flip individually or reveal all at once with flip animations, tier glow accents, and live WebGL2 **alternate art + foil + textless + 3D parallax** shaders.
     - Hover/click `CardPreview` on every revealed card, crisp `"NEW"` badges, clear proportional refund banner when `k < 5` (`"+N Omen Shards refunded for unfilled slots"`), `"Equip Now"` quick action, and `"Open Another"` (automatically disabled only when `0` unowned cosmetics remain in that set) / `"Return to Store"` controls.
3. **Bulk `"Apply to All Eligible Cards"` Style Button (`Client/src/Store/` & `Client/src/DeckBuilder/`):**
   - Add an **"Apply to All Eligible Cards"** button in `Store` (for owned card styles: foils, textless frame, 3D parallax) and `CardVariantPickerModal` that applies the selected owned card style across **every valid candidate card** in the player's collection/preferences (`CardVariantCatalog.gd` + persistence) in one click, displaying a concise confirmation toast (`"Applied <Style> to N eligible cards"`).
4. **Offline/Preview Fallback & Visual Verification:**
   - Support local deterministic per-set preview opening when offline/disconnected (tracking locally owned cosmetics per `set_code` with the same zero-duplicate + proportional refund + 0-remaining block logic) so UI tests and local demos work seamlessly.
   - Verify with Server JUnit tests (explicitly asserting strict `set_code` filtering, zero duplicates across repeated openings, exact proportional Shard refund when `1..4` unowned remain in a set, and clean rejection without Shard deduction when `0` remain in that set while another set still opens), Godot headless regressions (including bulk `"Apply to All Eligible Cards"` across valid candidates only), `Scripts/protocol_schema.py --check`, `integration:full`, and `xvfb-run -a` screenshots (sealed set pack, mid-reveal, revealed cards) inspected via `view_file`.

## Acceptance Criteria

- [ ] Server-authoritative set-specific cosmetic boosters (`base` / `set2`, extensible) roll up to 5 distinct unowned alternate art / foil / textless / parallax cosmetic drops strictly from the chosen `set_code` (zero duplicates, zero cross-set leakage), grant all `k` remaining unowned items with exact proportional Omen Shard refund when `1 <= k < 5`, and block purchasing/opening that set's booster without charging Shards only when `0` unowned eligible cosmetics remain in that set.
- [ ] Booster Opening Screen features set-specific pack selection/wrappers, a crisp pack-unsealing animation (respecting Reduced Motion), and interactive revealable cards rendering live alternate art / foil / parallax variants with `"NEW"` badges, proportional refund notice when `k < 5`, `CardPreview`, `"Equip Now"`, and per-set `"All Set Cosmetics Owned"` disabled state at `0` remaining.
- [ ] `"Apply to All Eligible Cards"` button in `Store` & `CardVariantPickerModal` cleanly applies an owned card style to every valid candidate card in one click (covered by headless regressions).
- [ ] Full local verification passes (`protocol_schema.py --check`, Server JUnit, Client headless suites, `--port 0` integration, Python tests, and `xvfb-run -a` screenshots).
