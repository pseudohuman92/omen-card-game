package com.visitor.store;

import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.Types;

/**
 * Deterministic earned Omen Shards reward policy ({@code OMEN-STORE-001} / {@code STORE-1A}).
 *
 * <p>Rewards completed gameplay progression across PvP matches, AI matches, ranked promotions,
 * and Tournament Run completions. Never awards currency for tutorial chapters or AI-vs-AI
 * spectator matches.
 */
public final class CurrencyRewardPolicy {
    public static final int PVP_MATCH_WIN_SHARDS = 50;
    public static final int PVP_MATCH_LOSS_SHARDS = 20;
    public static final int AI_MATCH_WIN_SHARDS = 15;
    public static final int AI_MATCH_LOSS_SHARDS = 5;
    public static final int RANK_PROMOTION_SHARDS = 100;
    public static final int TOURNAMENT_TROPHY_SHARDS = 250;
    public static final int TOURNAMENT_ELIMINATED_PER_WIN_SHARDS = 25;
    public static final int TOURNAMENT_RESIGNED_PER_WIN_SHARDS = 10;

    public int rewardForMatch(Types.GameType gameType, boolean won) {
        if (gameType == null) {
            return 0;
        }
        switch (gameType) {
            case BO1_CONSTRUCTED:
            case BO3_CONSTRUCTED:
            case P2_DRAFT_GAME:
            case P2_BO3_DRAFT_GAME:
                return won ? PVP_MATCH_WIN_SHARDS : PVP_MATCH_LOSS_SHARDS;
            case AI_BO1_CONSTRUCTED:
            case AI_BO3_CONSTRUCTED:
            case AI_DRAFT_GAME:
            case AI_BO3_DRAFT_GAME:
                return won ? AI_MATCH_WIN_SHARDS : AI_MATCH_LOSS_SHARDS;
            case TUTORIAL:
            case AI_VS_AI:
            case P2_DRAFT:
            case AI_DRAFT:
            case NOGAME:
            default:
                return 0;
        }
    }

    public int rewardForRankPromotion(Types.RankUpdateP rankUpdate) {
        if (rankUpdate == null || !rankUpdate.getPromoted()) {
            return 0;
        }
        return RANK_PROMOTION_SHARDS;
    }

    public int rewardForTournamentRunCompletion(TournamentRunRecord run) {
        if (run == null || run.isActive()) {
            return 0;
        }
        switch (run.status) {
            case COMPLETED_TROPHY:
                return TOURNAMENT_TROPHY_SHARDS;
            case ELIMINATED:
                return Math.max(0, run.wins) * TOURNAMENT_ELIMINATED_PER_WIN_SHARDS;
            case RESIGNED:
                return Math.max(0, run.wins) * TOURNAMENT_RESIGNED_PER_WIN_SHARDS;
            default:
                return 0;
        }
    }
}
