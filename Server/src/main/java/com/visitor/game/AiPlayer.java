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
            "3;base.BlitzRobbers",
            "3;base.ExplosiveShot",
            "3;base.PuncturingRounds",
            "3;base.Stormtrooper",
            "3;base.FireAtWill",
            "3;base.FlameStrike",
            "3;base.HitTeam",
            "3;base.Prefire",
            "3;base.TacticalGenius",
            "3;base.Barracks",
            "3;base.DeploymentTruck",
            "3;base.FlameSweep",
            "3;base.AshfrontSiegebreaker",
            "3;base.AmmoFactory",
            "3;base.NuclearBlast"};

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
}
