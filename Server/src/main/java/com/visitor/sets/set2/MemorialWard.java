package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class MemorialWard extends Asset {
    public MemorialWard(Game game, UUID owner) {
        super(
                game,
                "Memorial Ward",
                3,
                KnowledgeCost.of(PURPLE, 1, YELLOW, 1),
                "Whenever an allied unit dies, heal 1{H} from target allied unit.",
                owner);
        TriggerDsl.onDeathInPlay(
                this,
                event -> {
                    Card dead = game.getCard(event.cardId());
                    return dead != null && dead.hasType(CardType.Unit) && controller.equals(dead.controller);
                },
                event -> {
                    Card unit = chooseAlly(game, this, false, "Choose an allied unit to heal 1.");
                    if (unit != null) unit.heal(1);
                });
    }
}
