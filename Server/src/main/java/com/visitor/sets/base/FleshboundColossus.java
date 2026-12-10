package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.containers.EventChecker;

public final class FleshboundColossus extends Unit {
    public FleshboundColossus(Game game, UUID owner) {
        super(game, "Fleshbound Colossus", 4, new CounterMap<>(GREEN, 2),
                "Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.", 3, 5, owner);
        subtypes.add(CardSubtype.Aberration);
        subtypes.add(CardSubtype.Colossus);
        harvest(dead -> addAttackAndHealth(1, 1, false));
    }
}
