package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Counts individual allied attackers and allied deaths only on its controller's turn. */
public final class TotalWar extends Asset {
    public TotalWar(Game game, UUID owner) {
        super(game, "Total War", 4, new CounterMap<>(RED, 3),
                "Whenever an allied unit attacks, give this Asset an assault counter.\n" +
                "Whenever an allied unit dies during your turn, deal 1 damage to your opponent.\n" +
                "At the end of your turn, if this Asset has at least 25 assault counters, you win the game.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Attack,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Arraylist,
                event -> {
                    for (Object attacker : (Arraylist<?>) event.data.get(0)) {
                        if (attacker instanceof Card && controller.equals(((Card) attacker).controller)
                                && ((Card) attacker).hasType(Card.CardType.Unit))
                            addCounters("assault", 1);
                    }
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> zone == Base.Zone.Play && game.isControllerTurn(controller)
                        && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller),
                event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && hasCounters("assault", 25),
                event -> game.claimAlternateVictory(controller, () ->
                        zone == Base.Zone.Play && hasCounters("assault", 25))));
    }
}
