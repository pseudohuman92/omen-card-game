# OMEN In-Game Cosmetics Store Design (`OMEN-STORE-001`)

**Status:** Approved (`STORE-1A`, 2026-12-11) & Implemented  
**Scope:** Strictly Cosmetics-Only Storefront, Server Catalog, Atomic Idempotent Ledger, `OMEN-DB-001` Persistence, Additive Protocol, and Godot Dark Low Fantasy Store UI.

---

## 1. Standing Invariants & Approved Ruling (`STORE-1A`)

1. **Strictly Cosmetics-Only Pledge ("All Gameplay Cards Free from Day One"):**
   - The store NEVER sells playable gameplay cards, deck slots, rating boosts, tournament entries, or any gameplay advantage.
   - Zero lootboxes, randomized packs, gacha mechanics, or mystery boxes. Every item uses direct, transparent pricing.
   - `CosmeticCategory` strictly permits only five cosmetic categories: `CARD_VARIANT`, `FOIL_STYLE`, `THEME`, `CARD_BACK`, and `EMOTE`.
   - Alternate-art and foiled cards retain identical canonical IDs, printed rules, stats, and Constructed/Bo3/Run 3-copy ceilings (`OMEN-CARD-VARIANTS-001`).

2. **Earned In-Game Cosmetic Currency — Omen Shards (`OMEN_SHARDS`):**
   - Players earn **Omen Shards** deterministically through gameplay progression via `com.visitor.store.CurrencyRewardPolicy`:
     - **PvP Constructed / Draft Match (Bo1 or Bo3):** `+50` Shards (Win), `+20` Shards (Loss).
     - **AI Match:** `+15` Shards (Win), `+5` Shards (Loss).
     - **Ranked Promotion (`RankUpdateP.promoted == true`):** `+100` Shards per promotion.
     - **Tournament Run Completion:** `7-Win Trophy = +250` Shards; `Eliminated = +25 × wins` Shards; `Resigned = +10 × wins` Shards.
     - **Tutorial & AI-vs-AI Spectator Matches:** `0` Shards (non-farmable).

3. **Pluggable `PurchaseProvider` Seam:**
   - `CurrencyPurchaseProvider` (`providerId = "omen_shards"`): Default in-game currency provider using strictly server-side `CosmeticItem.shardPrice` (client price fields do not exist and are never trusted).
   - `ReceiptVerificationProvider` + `OfflineTestReceiptProvider` (`providerId = "offline_test_receipt"`): External checkout verification seam (for future Web/Stripe, Steam, Apple, or Google Play receipt validation). Contains **zero hardcoded production secrets**; `OfflineTestReceiptProvider` generates an ephemeral 256-bit runtime HMAC-SHA256 verification key per instance (or accepts a caller-injected test key) for deterministic offline verification.

---

## 2. Authoritative Catalog & Subsystem Integration

The default `CosmeticCatalog` contains **25 strictly cosmetic items** across four storefront tabs (`Featured`, `Card Variants`, `Themes & Backs`, `Emotes`):

| Category | Items | Integration Hook |
|---|---|---|
| `CARD_VARIANT` | 5 Flagship Collector `alt_01` Alt-Arts (*Directorate Apex Rig*, *Oracle of Singularity*, *Alchemical Cataclysm*, *Apex Predator*, *Exalted Pactkeeper*; 400–450 Shards) | `CardVariantRegistry` (`StoreEntitlementPolicy` + `ownedCardVariants` + `selectedCardVariants`) |
| `FOIL_STYLE` | 4 WebGL-Safe Collector Foil Finishes (*Brushed Metal* 200, *Prism Sheen* 300, *Etched Gold* 400, *Void Foil* 500 Shards) | `CardVariantRegistry` (`FoilStyle`, `foil:*:<STYLE>`) & `CardVariantCatalog.gd` |
| `THEME` | *Obsidian & Amber* (Starter Free) + 4 Collector WCAG AA+ Dark Low Fantasy Themes (*Gilded Ledger*, *Singularity Vault*, *Cinder Foundry*, *Quarantine Brass*; 350 Shards) | `ThemeManager.gd` (`register_custom_theme` / `register_unlocked_sku`) & `Options.gd` |
| `CARD_BACK` | *Obsidian Gold* (Starter Free) + 4 Faction Card Backs (*Parallax Cyan*, *Strain Verdigris*, *Covenant Amethyst*, *Ash Ember*; 150–200 Shards) | `ThemeManager.CARD_BACK_ACCENTS` & `Options.set_card_back_accent_id` |
| `EMOTE` | Starter Emotes (Free) + 4 Collector Gilded Faction Sticker Emotes (*Gilded Salute*, *Void Approval*, *Ember Shockwave*, *Singularity Foresight*; 200–250 Shards) | `EmoteRegistry` & `GameServer.canSeatUseEmote` |

---

## 3. Atomic Idempotent Purchase Ledger & `OMEN-DB-001` Persistence

All purchase commits execute atomically inside `ProfileRepository.commitCosmeticPurchase(...)` (per-player `ConcurrentHashMap.compute` in `InMemoryProfileRepository` and per-player locked read-modify-write in `DynamoDbProfileRepository`):

1. **Idempotency Deduplication:**
   - Every purchase request requires a non-empty `idempotencyKey` (max 128 chars).
   - Replaying the same `idempotencyKey` for the same `itemId` returns `PURCHASE_STATUS_IDEMPOTENT_REPLAY` with the original `StoreTransactionRecord` receipt and **zero additional charge**.
   - Reusing an existing `idempotencyKey` for a **different** `itemId` returns `PURCHASE_STATUS_IDEMPOTENCY_CONFLICT` without mutating balance or entitlements.
2. **Rejection Guarantees:**
   - Unknown item → `PURCHASE_STATUS_ITEM_NOT_FOUND`.
   - Already owned or starter-free → `PURCHASE_STATUS_ALREADY_OWNED`.
   - Insufficient balance → `PURCHASE_STATUS_INSUFFICIENT_BALANCE`.
   - Unknown provider → `PURCHASE_STATUS_INVALID_PROVIDER`.
   - Invalid/tampered/mismatched external receipt → `PURCHASE_STATUS_RECEIPT_INVALID`.
3. **Profile Persistence Schema (`PlayerProfileRecord` / `omen_profiles`):**
   - `cosmeticCurrencyBalance` (`N`, default `0`)
   - `ownedCosmetics` (`SS`, default empty)
   - `equippedThemeId` (`S`, default `"obsidian_amber"`)
   - `equippedCardBackId` (`S`, default `"theme_matched"`)
   - `equippedEmoteId` (`S`, default `"emote_salute"`)
   - `storeTransactions` (`L` of `M`, bounded to the latest `64` receipts)
   - Legacy DynamoDB profile items lacking these attributes load safely with defaults.

---

## 4. Additive Wire Protocol (`Server/src/main/proto/`)

Zero field tags reused; GDScript bindings regenerated via `python3 Scripts/protocol_schema.py --generate`:

- **`Types.proto`:** `CosmeticCategoryP`, `PurchaseStatusP`, `StoreItemP`, `StorePurchaseReceiptP`.
- **`ClientMessages.proto`:** `GetStoreCatalog` (payload tag `14`), `PurchaseCosmetic` (tag `15`), `EquipCosmetic` (tag `16`).
- **`ServerMessages.proto`:**
  - `LoginResponse` additive fields `cosmeticCurrencyBalance = 11`, `ownedCosmetics = 12`, `equippedThemeId = 13`, `equippedCardBackId = 14`.
  - `StoreCatalogResponse` (payload tag `8`), `PurchaseResult` (tag `9`), `EquipCosmeticResponse` (tag `10`).

---

## 5. Client Storefront UX (`Client/src/Store/`)

- Accessible directly from `MainMenu` (`COSMETICS STORE` navigation button + top-right **Omen Shards** balance badge).
- Split-pane Dark Low Fantasy layout (`1920×1080` design viewport, 44px+ touch targets, live `ThemeManager` reactivity, `MotionTokens` Reduced-Motion foil catchlight fallback):
  - **Header:** Back navigation, title, cosmetics-only banner, and live Shard balance badge.
  - **Category Tabs:** `FEATURED`, `CARD VARIANTS`, `THEMES & BACKS`, `EMOTES`.
  - **Left Pane:** Scrollable 3-column catalog grid with visual thumbnails, accent trims, prices, `OWNED`, and `EQUIPPED` badges.
  - **Right Pane:** Live interactive preview stage (real `Card.tscn` + alt-art + WebGL foil shaders; miniature themed UI mock + WCAG contrast badge; live tinted card back; collector sticker emote medallion), status/error feedback banner, and primary Purchase/Equip CTA.
  - **Confirmation & Instant-Equip Modal:** Shows price, current balance, balance-after, and uses a stable per-confirmation `idempotencyKey`. Immediately upon purchase confirmation, offers a one-click **`EQUIP NOW`** action that applies the cosmetic live on the client and persists it to the server.

---

## 6. Full-Art Textless & 3D Parallax Depth Upgrades (`OMEN-TEXTLESS-VARIANTS-001`)

- **Additive Categories & Catalog Items:** `COSMETIC_CATEGORY_CARD_FRAME` (`frame_textless`, 350 Shards, `sku_frame_textless`) and `COSMETIC_CATEGORY_PARALLAX` (`parallax_depth`, 450 Shards, `sku_parallax_depth`), both surfaced under the Store's **`CARD VARIANTS`** tab and `CardVariantPickerModal` with live previews.
- **Stackability & Gameplay Neutrality:** Both upgrades stack cleanly with alternate art and all 4 WebGL2 foil shaders (`BRUSHED_METAL`, `PRISM_SHEEN`, `ETCHED_GOLD`, `VOID_FOIL`), inherit across `Transform` and `freshCopy`, round-trip in `.deck`/Clipboard exports (`textless=1,parallax=1`), and share the exact same 3-copy canonical card limit.
- **Clarity & Accessibility Safeguards:** `CardPreview` always displays full authoritative rules text on Textless cards regardless of frame style, Options provides a local `"Always Show Rules Text on Textless Cards"` toggle (`default: false`), and `card_parallax.gdshader` falls back to a zero-motion static depth sheen when Reduced Motion is active.

