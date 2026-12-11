package com.visitor.server;

import com.visitor.persistence.PlayerRankRecord;

/**
 * Approved OMEN Dark Low Fantasy rank ladder ({@code RANK-1A}, 2026-12-11):
 * {@code Initiate -> Operative -> Analyst -> Warden -> Arbiter -> Sovereign -> Apex}.
 *
 * <p>Tiers {@code Initiate} through {@code Sovereign} each have three divisions ({@code III},
 * {@code II}, {@code I}). {@code Apex} ({@code 2800+}) is undivided and rating-ordered.
 */
public enum RankTier {
    INITIATE("Initiate", 0, 1299),
    OPERATIVE("Operative", 1300, 1599),
    ANALYST("Analyst", 1600, 1899),
    WARDEN("Warden", 1900, 2199),
    ARBITER("Arbiter", 2200, 2499),
    SOVEREIGN("Sovereign", 2500, 2799),
    APEX("Apex", 2800, Integer.MAX_VALUE);

    private final String displayName;
    private final int minRating;
    private final int maxRating;

    RankTier(String displayName, int minRating, int maxRating) {
        this.displayName = displayName;
        this.minRating = minRating;
        this.maxRating = maxRating;
    }

    public String displayName() {
        return displayName;
    }

    public int minRating() {
        return minRating;
    }

    public int maxRating() {
        return maxRating;
    }

    public static RankTier fromRating(int rating) {
        int clamped = Math.max(PlayerRankRecord.RATING_FLOOR, rating);
        for (RankTier tier : values()) {
            if (clamped >= tier.minRating && clamped <= tier.maxRating) {
                return tier;
            }
        }
        return APEX;
    }

    public static String divisionForRating(int rating) {
        int clamped = Math.max(PlayerRankRecord.RATING_FLOOR, rating);
        RankTier tier = fromRating(clamped);
        if (tier == APEX) {
            return "";
        }
        if (tier == INITIATE) {
            if (clamped >= 1200) return "I";
            if (clamped >= 1100) return "II";
            return "III";
        }
        int offset = clamped - tier.minRating;
        if (offset >= 200) return "I";
        if (offset >= 100) return "II";
        return "III";
    }

    /**
     * Monotonic numeric rank order across all tiers and divisions so promotion/demotion detection
     * is exact: {@code Initiate III = 0, Initiate II = 1, Initiate I = 2, Operative III = 3, ..., Apex = 18}.
     */
    public static int rankStep(int rating) {
        RankTier tier = fromRating(rating);
        if (tier == APEX) {
            return 18;
        }
        String div = divisionForRating(rating);
        int divOffset = "I".equals(div) ? 2 : ("II".equals(div) ? 1 : 0);
        return tier.ordinal() * 3 + divOffset;
    }

    public static String formatTier(int rating) {
        RankTier tier = fromRating(rating);
        String div = divisionForRating(rating);
        return div.isEmpty() ? tier.displayName : (tier.displayName + " " + div);
    }
}
