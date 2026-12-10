package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;

public final class CarrionFeeder extends Unit {
    public CarrionFeeder(Game game, UUID owner) {
        super(game, "Carrion Feeder", 1, new CounterMap<>(GREEN, 1), "Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.", 1, 1, owner);
        subtypes.add(Beast);
        subtypes.add(Scavenger);
        harvest(dead -> addAttackAndHealth(1, 1, false));
    }
}
