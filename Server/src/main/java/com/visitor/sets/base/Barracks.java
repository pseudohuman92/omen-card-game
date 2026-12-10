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

public class Barracks extends Asset {
    private int declaredTwoPlusAttackersTurn = Integer.MIN_VALUE;

    public Barracks(Game game, UUID owner) {
        super(game, "Barracks",
                3, new CounterMap<>(RED, 1),
                "At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.",
                owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Attack,
                event -> zone == Base.Zone.Play && !event.data.isEmpty()
                        && event.data.get(0) instanceof Arraylist,
                event -> {
                    @SuppressWarnings("unchecked")
                    Arraylist<Card> attackers = (Arraylist<Card>) event.data.get(0);
                    long alliedCount = attackers.stream()
                            .filter(c -> c != null && controller.equals(c.controller))
                            .count();
                    if (alliedCount >= 2) {
                        declaredTwoPlusAttackersTurn = game.currentGlobalTurn();
                    }
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && hadTwoPlusAlliedAttackersThisTurn(),
                event -> new Stormtrooper(game, controller).resolve()));
    }

    private boolean hadTwoPlusAlliedAttackersThisTurn() {
        if (declaredTwoPlusAttackersTurn == game.currentGlobalTurn()) return true;
        return game.getAllFrom(controller, Base.Zone.Play,
                c -> c instanceof Card && ((Card) c).attackedThisTurn()).size() >= 2;
    }
}
