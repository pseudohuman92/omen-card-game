package com.visitor.store;

import com.visitor.protocol.Types;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Immutable server-authoritative cosmetic catalog item ({@code OMEN-STORE-001}).
 * Direct transparent pricing only — no randomized lootboxes, packs, or gameplay cards.
 */
public final class CosmeticItem {
    private static final Pattern SAFE_ITEM_ID = Pattern.compile("^[a-z0-9][a-z0-9_-]{1,63}$");

    public final String itemId;
    public final CosmeticCategory category;
    public final String displayName;
    public final String description;
    public final String faction;
    public final int shardPrice;
    public final boolean featured;
    public final boolean starterFree;
    public final String entitlementKey;
    public final Set<String> cardVariantOwnershipKeys;
    public final String targetId;
    public final String variantId;
    public final Types.FoilStyle foilStyle;
    public final String previewAsset;
    public final String accentHex;
    public final boolean textless;
    public final boolean parallaxEnabled;

    public CosmeticItem(String itemId,
                        CosmeticCategory category,
                        String displayName,
                        String description,
                        String faction,
                        int shardPrice,
                        boolean featured,
                        boolean starterFree,
                        String entitlementKey,
                        Set<String> cardVariantOwnershipKeys,
                        String targetId,
                        String variantId,
                        Types.FoilStyle foilStyle,
                        String previewAsset,
                        String accentHex) {
        this(itemId, category, displayName, description, faction, shardPrice, featured, starterFree,
                entitlementKey, cardVariantOwnershipKeys, targetId, variantId, foilStyle,
                previewAsset, accentHex, false, false);
    }

    public CosmeticItem(String itemId,
                        CosmeticCategory category,
                        String displayName,
                        String description,
                        String faction,
                        int shardPrice,
                        boolean featured,
                        boolean starterFree,
                        String entitlementKey,
                        Set<String> cardVariantOwnershipKeys,
                        String targetId,
                        String variantId,
                        Types.FoilStyle foilStyle,
                        String previewAsset,
                        String accentHex,
                        boolean textless,
                        boolean parallaxEnabled) {
        if (itemId == null || !SAFE_ITEM_ID.matcher(itemId).matches()) {
            throw new IllegalArgumentException("Invalid cosmetic itemId: " + itemId);
        }
        this.category = Objects.requireNonNull(category, "category");
        if (shardPrice < 0) {
            throw new IllegalArgumentException("shardPrice must be non-negative: " + shardPrice);
        }
        if (starterFree && shardPrice != 0) {
            throw new IllegalArgumentException("Starter-free cosmetic must have price 0: " + itemId);
        }
        if (!starterFree && shardPrice == 0) {
            throw new IllegalArgumentException("Purchasable cosmetic must have positive shardPrice: " + itemId);
        }
        this.itemId = itemId;
        this.displayName = Objects.requireNonNull(displayName, "displayName").trim();
        this.description = description == null ? "" : description.trim();
        this.faction = faction == null ? "NEUTRAL" : faction.trim();
        this.shardPrice = shardPrice;
        this.featured = featured;
        this.starterFree = starterFree;
        this.entitlementKey = entitlementKey == null ? "" : entitlementKey.trim();
        if (cardVariantOwnershipKeys == null || cardVariantOwnershipKeys.isEmpty()) {
            this.cardVariantOwnershipKeys = Collections.emptySet();
        } else {
            this.cardVariantOwnershipKeys = Collections.unmodifiableSet(new LinkedHashSet<>(cardVariantOwnershipKeys));
        }
        this.targetId = targetId == null ? "" : targetId.trim();
        this.variantId = variantId == null ? "" : variantId.trim();
        this.foilStyle = (foilStyle == null || foilStyle == Types.FoilStyle.UNRECOGNIZED)
                ? Types.FoilStyle.STANDARD : foilStyle;
        this.previewAsset = previewAsset == null ? "" : previewAsset.trim();
        this.accentHex = (accentHex == null || accentHex.isBlank()) ? "#C8A24B" : accentHex.trim();
        this.textless = textless;
        this.parallaxEnabled = parallaxEnabled;
    }

    public Set<String> grantedCosmeticKeys() {
        Set<String> keys = new LinkedHashSet<>();
        keys.add(itemId);
        if (!entitlementKey.isEmpty()) {
            keys.add(entitlementKey);
        }
        return Collections.unmodifiableSet(keys);
    }

    public Types.StoreItemP toProto(boolean owned, boolean equipped) {
        return Types.StoreItemP.newBuilder()
                .setItemId(itemId)
                .setCategory(category.toProto())
                .setDisplayName(displayName)
                .setDescription(description)
                .setFaction(faction)
                .setShardPrice(shardPrice)
                .setFeatured(featured)
                .setStarterFree(starterFree)
                .setOwned(owned)
                .setEquipped(equipped)
                .setEntitlementKey(entitlementKey)
                .setTargetId(targetId)
                .setVariantId(variantId)
                .setFoilStyle(foilStyle)
                .setPreviewAsset(previewAsset)
                .setAccentHex(accentHex)
                .setTextless(textless)
                .setParallaxEnabled(parallaxEnabled)
                .build();
    }
}
