package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.Card;
import com.visitor.card.containers.AbilityCard;
import com.visitor.game.parts.Base;

public final class FleshHarvester extends Unit {
    public FleshHarvester(Game game, UUID owner) {
        super(game, "Flesh Harvester", 3, new CounterMap<>(GREEN, 2),
                "Harvest: Whenever another allied unit dies, heal 1{H} from another allied unit. Give that unit +1{A}/+0{H}.",
                2, 3, owner);
        subtypes.add(Human);
        subtypes.add(Scavenger);
        harvest(dead -> game.addToStack(new AbilityCard(game, this, "Harvest", () -> {
            if (game.getAllFrom(controller, Base.Zone.Play, this::anotherFriendlyUnit).isEmpty()) return;
            UUID chosen = game.selectFromZone(controller, Base.Zone.Play, this::anotherFriendlyUnit,
                    1, 1, "Choose a friendly unit for Harvest.").get(0);
            Card recipient = game.getCard(chosen);
            if (recipient != null && recipient.zone == Base.Zone.Play && anotherFriendlyUnit(recipient)) {
                game.heal(chosen, 1);
                recipient.addAttackAndHealth(1, 0, false);
            }
        })));
    }
}
