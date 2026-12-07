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
    private boolean triggeredThisTurn;

    public BarrierRecyclingSystem(Game game, UUID owner) {
        super(game, "Barrier Recycling System", 2, new CounterMap<>(YELLOW, 2),
                "The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn. Draw a card.", owner);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,
                () -> triggeredThisTurn = false));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Shield_Damage_Absorbed,
                event -> zone == Base.Zone.Play && !triggeredThisTurn
                        && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller)
                        && (int) event.data.get(1) > 0,
                event -> {
                    triggeredThisTurn = true;
                    game.addEnergy(controller, 1, true);
                    game.draw(controller, 1);
                }));
    }

    @Override public void leavePlay() {
        triggeredThisTurn = false;
        super.leavePlay();
    }
}
