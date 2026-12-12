package com.visitor.store;

import com.visitor.card.CardVariantRegistry;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.protocol.Types;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * {@link CardVariantRegistry.EntitlementPolicy} implementation integrating {@code OMEN-STORE-001}
 * catalog purchases with {@code OMEN-CARD-VARIANTS-001} card variant & foil entitlement checks.
 *
 * <p>Supports two modes:
 * <ul>
 *   <li>{@link #storeAwareDefault(CosmeticCatalog)} — preserves starter/built-in defaults for
 *       backwards compatibility while checking both {@code ownedCardVariants} and {@code ownedCosmetics}
 *       for any store-gated ({@code unlockedByDefault=false}) variants.</li>
 *   <li>{@link #strictCatalogGating(CosmeticCatalog)} — strictly gates every purchasable catalog
 *       alt-art and foil finish behind authoritative {@link PlayerProfileRecord} ownership while
 *       leaving {@code STANDARD} and {@code starterFree} cosmetics unconditionally free.</li>
 * </ul>
 */
public final class StoreEntitlementPolicy implements CardVariantRegistry.EntitlementPolicy {
    private final CosmeticCatalog catalog;
    private final boolean enforceCatalogLocksOnBuiltins;

    private StoreEntitlementPolicy(CosmeticCatalog catalog, boolean enforceCatalogLocksOnBuiltins) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.enforceCatalogLocksOnBuiltins = enforceCatalogLocksOnBuiltins;
    }

    public static StoreEntitlementPolicy storeAwareDefault(CosmeticCatalog catalog) {
        return new StoreEntitlementPolicy(catalog, false);
    }

    public static StoreEntitlementPolicy strictCatalogGating(CosmeticCatalog catalog) {
        return new StoreEntitlementPolicy(catalog, true);
    }

    @Override
    public boolean ownsArtVariant(UUID playerId,
                                  Set<String> ownedKeys,
                                  CardVariantRegistry.ArtVariantDefinition variant) {
        if (variant == null) {
            return false;
        }
        if (hasDirectKeyMatch(ownedKeys, variant.ownershipKey(), variant.unlockSku)) {
            return true;
        }
        CosmeticItem storeItem = findStoreItemForSku(variant.unlockSku);
        if (storeItem != null) {
            if (storeItem.starterFree) {
                return true;
            }
            if (ownedKeys != null && (ownedKeys.contains(storeItem.itemId)
                    || (!storeItem.entitlementKey.isEmpty() && ownedKeys.contains(storeItem.entitlementKey)))) {
                return true;
            }
            if (enforceCatalogLocksOnBuiltins) {
                return false;
            }
        }
        return variant.unlockedByDefault;
    }

    @Override
    public boolean ownsFoilStyle(UUID playerId,
                                 Set<String> ownedKeys,
                                 String canonicalCardId,
                                 CardVariantRegistry.FoilDefinition foil) {
        if (foil == null) {
            return false;
        }
        if (foil.style == Types.FoilStyle.STANDARD) {
            return true;
        }
        if (ownedKeys != null && !ownedKeys.isEmpty()) {
            if (ownedKeys.contains(CardVariantRegistry.foilOwnershipKey(canonicalCardId, foil.style))
                    || ownedKeys.contains(CardVariantRegistry.foilOwnershipKey("*", foil.style))
                    || hasDirectKeyMatch(ownedKeys, "", foil.unlockSku)) {
                return true;
            }
        }
        CosmeticItem storeItem = findStoreItemForSku(foil.unlockSku);
        if (storeItem != null) {
            if (storeItem.starterFree) {
                return true;
            }
            if (ownedKeys != null && (ownedKeys.contains(storeItem.itemId)
                    || (!storeItem.entitlementKey.isEmpty() && ownedKeys.contains(storeItem.entitlementKey)))) {
                return true;
            }
            if (enforceCatalogLocksOnBuiltins) {
                return false;
            }
        }
        return foil.unlockedByDefault;
    }

    @Override
    public boolean ownsTextless(UUID playerId, Set<String> ownedKeys, String canonicalCardId) {
        if (ownedKeys != null && !ownedKeys.isEmpty()) {
            if (ownedKeys.contains(CardVariantRegistry.textlessOwnershipKey(canonicalCardId))
                    || ownedKeys.contains(CardVariantRegistry.textlessOwnershipKey("*"))
                    || hasDirectKeyMatch(ownedKeys, "", CardVariantRegistry.TEXTLESS_UNLOCK_SKU)) {
                return true;
            }
        }
        CosmeticItem storeItem = findStoreItemForSku(CardVariantRegistry.TEXTLESS_UNLOCK_SKU);
        if (storeItem != null) {
            if (storeItem.starterFree) {
                return true;
            }
            if (ownedKeys != null && (ownedKeys.contains(storeItem.itemId)
                    || (!storeItem.entitlementKey.isEmpty() && ownedKeys.contains(storeItem.entitlementKey)))) {
                return true;
            }
            if (enforceCatalogLocksOnBuiltins) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean ownsParallax(UUID playerId, Set<String> ownedKeys, String canonicalCardId) {
        if (ownedKeys != null && !ownedKeys.isEmpty()) {
            if (ownedKeys.contains(CardVariantRegistry.parallaxOwnershipKey(canonicalCardId))
                    || ownedKeys.contains(CardVariantRegistry.parallaxOwnershipKey("*"))
                    || hasDirectKeyMatch(ownedKeys, "", CardVariantRegistry.PARALLAX_UNLOCK_SKU)) {
                return true;
            }
        }
        CosmeticItem storeItem = findStoreItemForSku(CardVariantRegistry.PARALLAX_UNLOCK_SKU);
        if (storeItem != null) {
            if (storeItem.starterFree) {
                return true;
            }
            if (ownedKeys != null && (ownedKeys.contains(storeItem.itemId)
                    || (!storeItem.entitlementKey.isEmpty() && ownedKeys.contains(storeItem.entitlementKey)))) {
                return true;
            }
            if (enforceCatalogLocksOnBuiltins) {
                return false;
            }
        }
        return true;
    }

    /** Convenience check against a full {@link PlayerProfileRecord} (merging card-variant & store entitlements). */
    public boolean isVariantOwned(UUID playerId,
                                  PlayerProfileRecord profile,
                                  String canonicalCardId,
                                  String artVariantId) {
        if (artVariantId == null || artVariantId.isBlank()) {
            return true;
        }
        CardVariantRegistry.ArtVariantDefinition def = CardVariantRegistry.findArtVariant(canonicalCardId, artVariantId);
        if (def == null) {
            return false;
        }
        Set<String> keys = profile == null ? java.util.Collections.emptySet() : profile.allEntitlementKeys();
        return ownsArtVariant(playerId, keys, def);
    }

    /** Convenience check against a full {@link PlayerProfileRecord} for foil ownership. */
    public boolean isFoilOwned(UUID playerId,
                               PlayerProfileRecord profile,
                               String canonicalCardId,
                               Types.FoilStyle foilStyle) {
        if (foilStyle == null || foilStyle == Types.FoilStyle.STANDARD || foilStyle == Types.FoilStyle.UNRECOGNIZED) {
            return true;
        }
        CardVariantRegistry.FoilDefinition def = CardVariantRegistry.getFoilDefinition(foilStyle);
        Set<String> keys = profile == null ? java.util.Collections.emptySet() : profile.allEntitlementKeys();
        return ownsFoilStyle(playerId, keys, canonicalCardId, def);
    }

    public boolean isTextlessOwned(UUID playerId, PlayerProfileRecord profile, String canonicalCardId) {
        Set<String> keys = profile == null ? java.util.Collections.emptySet() : profile.allEntitlementKeys();
        return ownsTextless(playerId, keys, canonicalCardId);
    }

    public boolean isParallaxOwned(UUID playerId, PlayerProfileRecord profile, String canonicalCardId) {
        Set<String> keys = profile == null ? java.util.Collections.emptySet() : profile.allEntitlementKeys();
        return ownsParallax(playerId, keys, canonicalCardId);
    }

    private CosmeticItem findStoreItemForSku(String unlockSku) {
        if (unlockSku == null || unlockSku.isBlank()) {
            return null;
        }
        return catalog.findByEntitlementKey("sku:" + unlockSku)
                .orElseGet(() -> catalog.findByEntitlementKey(unlockSku).orElse(null));
    }

    private static boolean hasDirectKeyMatch(Set<String> ownedKeys, String ownershipKey, String unlockSku) {
        if (ownedKeys == null || ownedKeys.isEmpty()) {
            return false;
        }
        if (ownershipKey != null && !ownershipKey.isEmpty() && ownedKeys.contains(ownershipKey)) {
            return true;
        }
        if (unlockSku != null && !unlockSku.isEmpty()) {
            return ownedKeys.contains(unlockSku) || ownedKeys.contains("sku:" + unlockSku);
        }
        return false;
    }
}
