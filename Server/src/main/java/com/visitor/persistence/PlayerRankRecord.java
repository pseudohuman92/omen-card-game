package com.visitor.persistence;

import java.util.Objects;

/**
 * Immutable rating/ladder snapshot for a single ranked mode (Constructed or Draft).
 * Backward-compatible default: rating=1200, rd=350, tier="Initiate", division="I", wins=0, losses=0.
 */
public final class PlayerRankRecord {
    public static final int DEFAULT_RATING = 1200;
    public static final int DEFAULT_RD = 350;
    public static final int MIN_RD = 50;
    public static final int RATING_FLOOR = 100;
    public static final int PROVISIONAL_MATCH_THRESHOLD = 10;
    public static final String DEFAULT_TIER = "Initiate";
    public static final String DEFAULT_DIVISION = "I";

    public final int rating;
    public final int rd;
    public final String tier;
    public final String division;
    public final int wins;
    public final int losses;

    public PlayerRankRecord(int rating, int rd, String tier, String division, int wins, int losses) {
        this.rating = Math.max(RATING_FLOOR, rating);
        this.rd = Math.max(MIN_RD, Math.min(DEFAULT_RD, rd));
        this.tier = (tier == null || tier.isEmpty()) ? DEFAULT_TIER : tier;
        this.division = division == null ? "" : division;
        this.wins = Math.max(0, wins);
        this.losses = Math.max(0, losses);
    }

    public static PlayerRankRecord initial() {
        return new PlayerRankRecord(DEFAULT_RATING, DEFAULT_RD, DEFAULT_TIER, DEFAULT_DIVISION, 0, 0);
    }

    public int gamesPlayed() {
        return wins + losses;
    }

    public boolean isProvisional() {
        return gamesPlayed() < PROVISIONAL_MATCH_THRESHOLD;
    }

    public String formattedTier() {
        return division.isEmpty() ? tier : (tier + " " + division);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlayerRankRecord)) return false;
        PlayerRankRecord that = (PlayerRankRecord) o;
        return rating == that.rating
                && rd == that.rd
                && wins == that.wins
                && losses == that.losses
                && Objects.equals(tier, that.tier)
                && Objects.equals(division, that.division);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rating, rd, tier, division, wins, losses);
    }

    @Override
    public String toString() {
        return "PlayerRankRecord{"
                + "rating=" + rating
                + ", rd=" + rd
                + ", tier='" + formattedTier() + '\''
                + ", wins=" + wins
                + ", losses=" + losses
                + '}';
    }
}
