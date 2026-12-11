# Goal: OMEN-STORE-001 — In-Game Cosmetics Store

- **Goal ID:** `OMEN-STORE-001`
- **Status:** `Verified (Ready for Merge — Wave 9B)` (approved by user 2026-12-11: **STORE-1A** earned in-game cosmetic currency from matches/runs/ranks + pluggable external-checkout receipt seam; strictly cosmetics-only)
- **Priority:** `P3`
- **Branch:** `work/omen-store-001`
- **Dependencies:** `OMEN-SEC-001`, `OMEN-DB-001`, `OMEN-EMOTES-001`, `OMEN-CARD-VARIANTS-001`, `OMEN-THEMES-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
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
  - `Client/tests/`
  - `goals/OMEN-STORE-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/persistence/`, or `Client/src/MainMenu/`.

## Scope & Standing Invariants

Implement a **strictly cosmetics-only** in-game store (preserving OMEN's *"all gameplay cards free from day one"* principle — zero gameplay cards, zero power, zero lootboxes) for browsing, previewing, and acquiring sticker emotes, alternate card art/foil variants, and client themes/card backs:
1. **Server Catalog, Entitlements & Atomic Ledger (`Server/`):**
   - Authoritative server-side cosmetic catalog (`CosmeticCatalog`: emotes, alt-art/foil variants, themes, card backs) with direct pricing, ownership checks, and idempotent atomic purchase transactions persisted via `OMEN-DB-001` (`ProfileRepository` / `EntitlementRepository` / transaction log).
   - Clean `PurchaseProvider` abstraction supporting earned in-game cosmetic currency + pluggable external checkout receipt verification (zero hardcoded secrets; offline test provider default for local verification).
2. **Additive Protocol (`Server/src/main/proto/` + `Scripts/protocol_schema.py`):**
   - Add additive `GetStoreCatalog`, `PurchaseCosmetic`, `StoreCatalogResponse`, and `PurchaseResult` messages (never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`).
3. **Client Storefront UI (`Client/src/Store/`):**
   - Dark Low Fantasy storefront accessible from `MainMenu` with category tabs (`Featured`, `Card Variants`, `Themes`, `Emotes`), live visual previews (foil sheen, theme swatch, sticker preview), owned badges, confirmation modal, and instant equip-after-purchase flow.
   - Verify via `xvfb-run -a` screenshots inspected locally, `protocol_schema.py --check`, and full Server/Client/Integration/Python suites.

## Acceptance Criteria

- [x] Server-authoritative cosmetics-only catalog, atomic idempotent purchase ledger, and `OMEN-DB-001` entitlement persistence implemented and covered by unit tests (including duplicate-purchase & insufficient-balance rejection).
- [x] Additive store protobuf messages added without tag reuse (`Scripts/protocol_schema.py --check` passes).
- [x] Godot `Store` scene implemented with category tabs, live cosmetic previews, purchase confirmation, and instant equip (`xvfb-run -a` verified).
- [x] Pass full local verification (`mvn -B -o test`, `Client/` headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Verification Log (2026-12-11)

- **Design Spec:** `Guides/docs/COSMETICS_STORE_DESIGN.md` (`STORE-1A` — **Omen Shards** earned cosmetic currency + pluggable `PurchaseProvider` / `OfflineTestReceiptProvider` seam; strictly cosmetics-only).
- **Protocol:** `python3 Scripts/protocol_schema.py --check` + `run_quiet_tests.py protocol` -> `PASS` (`schema_rc=0`, `4/4` tests).
- **Server (`mvn -B -o test`):** `PASS` (`1579/1579` tests, `0` failures, `0` errors, `0` skipped; includes `CosmeticStoreTest`, `CardVariantAndFoilTest`, `EmoteRelayAndRateLimitTest`, `DynamoDbPersistenceTest`).
- **Client (Godot 4.7.2 headless):** `PASS` across all `11/11` suites (`regression`, `menu_and_assets` [incl. `suite_store.gd`], `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`).
- **Backend Integration (`--port 0`):** `PASS` (`integration:full`, `138/138` checks, `0` failures).
- **Python Tooling (`Scripts/test_*.py`):** `PASS` (`78/78` tests, `0` failures) + `Scripts/client_asset_audit.py` clean.
- **Visual Verification (`xvfb-run -a` @ `1920x1080`):** `Client/tests/store_ui_visual_check.tscn` captured and locally inspected 6 PNGs (`store_01_main_menu.png` through `store_06_acquired_instant_equip.png`) — zero text overflow, clipping, or broken layout.

