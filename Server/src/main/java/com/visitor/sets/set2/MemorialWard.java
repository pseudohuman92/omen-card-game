package com.visitor.sets.set2;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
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
        addObserver(
                TypedObserver.on(this, TypedFacts.CardDied.class, event -> {
                            Card dead = game.getCard(event.cardId());
                            return zone == Base.Zone.Play
                                    && dead != null
                                    && dead.hasType(CardType.Unit)
                                    && controller.equals(dead.controller);
                        }, event -> {
                            Card unit = chooseAlly(game, this, false, "Choose an allied unit to heal 1.");
                            if (unit != null) unit.heal(1);
                        }));
    }
}
