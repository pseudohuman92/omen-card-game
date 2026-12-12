package com.visitor.store;

import com.visitor.protocol.Types;

/**
 * Strictly cosmetics-only store categories ({@code OMEN-STORE-001}).
 * Gameplay cards, packs, boosters, and power modifiers are permanently prohibited.
 */
public enum CosmeticCategory {
    CARD_VARIANT(Types.CosmeticCategoryP.COSMETIC_CATEGORY_CARD_VARIANT),
    FOIL_STYLE(Types.CosmeticCategoryP.COSMETIC_CATEGORY_FOIL_STYLE),
    THEME(Types.CosmeticCategoryP.COSMETIC_CATEGORY_THEME),
    CARD_BACK(Types.CosmeticCategoryP.COSMETIC_CATEGORY_CARD_BACK),
    EMOTE(Types.CosmeticCategoryP.COSMETIC_CATEGORY_EMOTE),
    CARD_FRAME(Types.CosmeticCategoryP.COSMETIC_CATEGORY_CARD_FRAME),
    PARALLAX(Types.CosmeticCategoryP.COSMETIC_CATEGORY_PARALLAX);

    private final Types.CosmeticCategoryP protoValue;

    CosmeticCategory(Types.CosmeticCategoryP protoValue) {
        this.protoValue = protoValue;
    }

    public Types.CosmeticCategoryP toProto() {
        return protoValue;
    }
}
