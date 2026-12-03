package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.containers.EventChecker;

public final class FleshboundColossus extends Unit {
    private int harvestsThisTurn;
    public FleshboundColossus(Game game, UUID owner) {
        super(game, "Fleshbound Colossus", 4, new CounterMap<>(GREEN, 2), "Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}. This ability triggers " +
                "at most twice each turn.", 3, 5, owner);
        subtypes.add(CardSubtype.Aberration);
        subtypes.add(CardSubtype.Colossus);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> harvestsThisTurn = 0));
        harvest(dead -> {
            if (harvestsThisTurn < 2) {
                harvestsThisTurn++;
                addAttackAndHealth(1, 1, false);
            }
        });
    }
    @Override public void leavePlay() { harvestsThisTurn = 0; super.leavePlay(); }
}
