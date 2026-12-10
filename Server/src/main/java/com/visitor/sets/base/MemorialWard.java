package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static com.visitor.sets.MulticolorEffects.chooseAlly;
import static com.visitor.sets.MulticolorEffects.cost;

public final class MemorialWard extends Asset {
    public MemorialWard(Game game, UUID owner) {
        super(
                game,
                "Memorial Ward",
                3,
                cost(PURPLE, 1, YELLOW, 1),
                "Whenever an allied unit dies, heal 1{H} from target allied unit.",
                owner);
        triggering.addEventChecker(
                EventChecker.of(
                        game,
                        this,
                        Event.EventType.Death,
                        event -> {
                            Card dead = (Card) event.data.get(0);
                            return zone == Base.Zone.Play
                                    && dead != null
                                    && dead.hasType(CardType.Unit)
                                    && controller.equals(dead.controller);
                        },
                        event -> {
                            Card unit = chooseAlly(game, this, false, "Choose an allied unit to heal 1.");
                            if (unit != null) unit.heal(1);
                        }));
    }
}
