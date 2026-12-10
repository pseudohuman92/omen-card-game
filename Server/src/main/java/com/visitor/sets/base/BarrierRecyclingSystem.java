package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** First allied shield absorption per turn grants temporary essence and a draw. */
public final class BarrierRecyclingSystem extends Asset {

    public BarrierRecyclingSystem(Game game, UUID owner) {
        super(game, "Barrier Recycling System", 2, new CounterMap<>(YELLOW, 2),
                "The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn. Draw a card.", owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this, triggering);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Shield_Damage_Absorbed,
                event -> zone == Base.Zone.Play && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)
                        && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller)
                        && (int) event.data.get(1) > 0,
                event -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.addEnergy(controller, 1, true);
                    game.draw(controller, 1);
                }));
    }

}
