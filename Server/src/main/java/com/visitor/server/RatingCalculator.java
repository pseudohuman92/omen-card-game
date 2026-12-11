package com.visitor.server;

import com.visitor.persistence.MatchRankDeltaRecord;
import com.visitor.persistence.PlayerRankRecord;
import com.visitor.protocol.Types;

/**
 * Deterministic Elo rating calculator with RD-driven provisional K-factor and {@link RankTier}
 * promotion/demotion semantics for OMEN PvP ladders (Constructed and Draft).
 */
public final class RatingCalculator {
    public static final int PROVISIONAL_K = 48;
    public static final int HIGH_RANK_K = 16;
    public static final int HIGH_RANK_RATING_THRESHOLD = 2200;
    public static final int STANDARD_MIN_K = 24;
    public static final int STANDARD_K_RD_SPAN = 16;
    public static final int RD_DECAY_PER_MATCH = 25;

    private RatingCalculator() {
    }

    public static final class PlayerResult {
        public final PlayerRankRecord oldRank;
        public final PlayerRankRecord newRank;
        public final int delta;
        public final boolean promoted;
        public final boolean demoted;
        public final MatchRankDeltaRecord deltaRecord;
        public final Types.RankUpdateP protoUpdate;

        public PlayerResult(PlayerRankRecord oldRank,
                            PlayerRankRecord newRank,
                            int delta,
                            boolean promoted,
                            boolean demoted,
                            MatchRankDeltaRecord deltaRecord,
                            Types.RankUpdateP protoUpdate) {
            this.oldRank = oldRank;
            this.newRank = newRank;
            this.delta = delta;
            this.promoted = promoted;
            this.demoted = demoted;
            this.deltaRecord = deltaRecord;
            this.protoUpdate = protoUpdate;
        }
    }

    public static final class MatchOutcome {
        public final PlayerResult winner;
        public final PlayerResult loser;

        public MatchOutcome(PlayerResult winner, PlayerResult loser) {
            this.winner = winner;
            this.loser = loser;
        }
    }

    public static double expectedScore(int playerRating, int opponentRating) {
        return 1.0 / (1.0 + Math.pow(10.0, (opponentRating - playerRating) / 400.0));
    }

    public static int effectiveKFactor(PlayerRankRecord rank) {
        PlayerRankRecord effective = rank == null ? PlayerRankRecord.initial() : rank;
        if (effective.isProvisional()) {
            return PROVISIONAL_K;
        }
        if (effective.rating >= HIGH_RANK_RATING_THRESHOLD) {
            return HIGH_RANK_K;
        }
        double rdRatio = (double) (effective.rd - PlayerRankRecord.MIN_RD)
                / (double) (PlayerRankRecord.DEFAULT_RD - PlayerRankRecord.MIN_RD);
        int extra = (int) Math.round(STANDARD_K_RD_SPAN * Math.max(0.0, Math.min(1.0, rdRatio)));
        return STANDARD_MIN_K + extra;
    }

    public static MatchOutcome computeMatch(Types.RankLadder ladder,
                                            PlayerRankRecord winnerBefore,
                                            PlayerRankRecord loserBefore) {
        PlayerRankRecord wBefore = winnerBefore == null ? PlayerRankRecord.initial() : winnerBefore;
        PlayerRankRecord lBefore = loserBefore == null ? PlayerRankRecord.initial() : loserBefore;
        String ladderName = ladder == Types.RankLadder.RANK_LADDER_DRAFT
                ? MatchRankDeltaRecord.LADDER_DRAFT
                : MatchRankDeltaRecord.LADDER_CONSTRUCTED;

        PlayerResult winnerResult = computePlayerResult(ladder, ladderName, wBefore, lBefore.rating, true);
        PlayerResult loserResult = computePlayerResult(ladder, ladderName, lBefore, wBefore.rating, false);
        return new MatchOutcome(winnerResult, loserResult);
    }

    private static PlayerResult computePlayerResult(Types.RankLadder ladder,
                                                    String ladderName,
                                                    PlayerRankRecord before,
                                                    int opponentRating,
                                                    boolean won) {
        double expected = expectedScore(before.rating, opponentRating);
        int k = effectiveKFactor(before);
        double actual = won ? 1.0 : 0.0;
        int rawDelta = (int) Math.round(k * (actual - expected));
        if (won && rawDelta < 1) {
            rawDelta = 1;
        } else if (!won && rawDelta > -1) {
            rawDelta = -1;
        }
        int newRating = Math.max(PlayerRankRecord.RATING_FLOOR, before.rating + rawDelta);
        int actualDelta = newRating - before.rating;
        int newRd = Math.max(PlayerRankRecord.MIN_RD, before.rd - RD_DECAY_PER_MATCH);
        RankTier newTierEnum = RankTier.fromRating(newRating);
        String newDivision = RankTier.divisionForRating(newRating);
        int newWins = before.wins + (won ? 1 : 0);
        int newLosses = before.losses + (won ? 0 : 1);

        PlayerRankRecord after = new PlayerRankRecord(
                newRating, newRd, newTierEnum.displayName(), newDivision, newWins, newLosses);

        int oldStep = RankTier.rankStep(before.rating);
        int newStep = RankTier.rankStep(newRating);
        boolean promoted = newStep > oldStep;
        boolean demoted = newStep < oldStep;

        String oldTierName = RankTier.fromRating(before.rating).displayName();
        String oldDivision = RankTier.divisionForRating(before.rating);

        MatchRankDeltaRecord deltaRecord = new MatchRankDeltaRecord(
                ladderName,
                before.rating,
                newRating,
                actualDelta,
                RankTier.formatTier(before.rating),
                RankTier.formatTier(newRating));

        Types.RankUpdateP protoUpdate = Types.RankUpdateP.newBuilder()
                .setLadder(ladder)
                .setOldRating(before.rating)
                .setNewRating(newRating)
                .setDelta(actualDelta)
                .setOldTier(oldTierName)
                .setOldDivision(oldDivision)
                .setNewTier(newTierEnum.displayName())
                .setNewDivision(newDivision)
                .setPromoted(promoted)
                .setDemoted(demoted)
                .setProvisional(after.isProvisional())
                .build();

        return new PlayerResult(before, after, actualDelta, promoted, demoted, deltaRecord, protoUpdate);
    }

    public static Types.RankInfoP toProto(PlayerRankRecord rank) {
        PlayerRankRecord effective = rank == null ? PlayerRankRecord.initial() : rank;
        RankTier tier = RankTier.fromRating(effective.rating);
        String division = RankTier.divisionForRating(effective.rating);
        return Types.RankInfoP.newBuilder()
                .setRating(effective.rating)
                .setRd(effective.rd)
                .setTier(tier.displayName())
                .setDivision(division)
                .setWins(effective.wins)
                .setLosses(effective.losses)
                .setProvisional(effective.isProvisional())
                .build();
    }
}
