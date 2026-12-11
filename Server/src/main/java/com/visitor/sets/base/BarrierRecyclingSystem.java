package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** First allied shield absorption per turn grants temporary essence, plus a draw at {Y}{Y}{Y}. */
public final class BarrierRecyclingSystem extends Asset {

    public BarrierRecyclingSystem(Game game, UUID owner) {
        super(game, "Barrier Recycling System", 3, new CounterMap<>(YELLOW, 2),
                "The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn.\n{Y}{Y}{Y} - Also draw a card.", owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.ShieldDamageAbsorbed.class, event -> zone == Base.Zone.Play && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)
                        && game.getCard(event.cardId()).hasType(Card.CardType.Unit)
                        && controller.equals(event.controllerId())
                        && event.amount() > 0, event -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.addEnergy(controller, 1, true);
                    if (game.getKnowledgeCount(controller, YELLOW) >= 3) {
                        game.draw(controller, 1);
                    }
                }));
    }

}
