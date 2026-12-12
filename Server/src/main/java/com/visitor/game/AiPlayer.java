package com.visitor.game;

import com.visitor.game.parts.Game;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;

import java.util.Arrays;
import java.util.UUID;

/** Server-controlled player whose decisions are made by {@link AiStrategy}. */
public class AiPlayer extends Player {
    private static final String[] DEFAULT_DECKLIST = {
            "3;base.TacticalBriefing",
            "3;base.ShockRaiders",
            "3;base.ExplosiveShot",
            "3;base.PuncturingRounds",
            "3;base.CinderMilitant",
            "3;base.BarricadeVolley",
            "3;base.IncendiaryStrike",
            "3;base.BreachCell",
            "3;base.IncendiaryDoctrine",
            "3;base.FieldTactician",
            "3;base.StrikeCellSafehouse",
            "3;base.TroopCarrier",
            "3;base.ScorchedEarth",
            "3;base.AshfrontSiegebreaker",
            "3;base.SalvageOrdnanceShop",
            "3;base.AlchemicalCataclysm"};

    public AiPlayer(Game game) {
        this(game, "AI Player", DEFAULT_DECKLIST);
    }

    public AiPlayer(Game game, String username, String[] decklist) {
        this(game, null, username, decklist);
    }

    public AiPlayer(Game game, UUID fixedId, String username, String[] decklist) {
        super(game, fixedId, username, decklist == null || decklist.length == 0
                ? Arrays.copyOf(DEFAULT_DECKLIST, DEFAULT_DECKLIST.length)
                : Arrays.copyOf(decklist, decklist.length));
    }

    public static String[] defaultDecklist() {
        return Arrays.copyOf(DEFAULT_DECKLIST, DEFAULT_DECKLIST.length);
    }

    public static ClientGameMessage getResponse(ServerGameMessage message, UUID aiId) {
        return AiStrategy.respond(message, aiId);
    }

    public static ClientGameMessage getResponse(ServerGameMessage message, UUID aiId, AiStrategy.StrategyProfile profile) {
        return AiStrategy.respond(message, aiId, profile);
    }
}
