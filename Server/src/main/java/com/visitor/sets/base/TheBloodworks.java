package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

public class TheBloodworks extends Asset {

    public TheBloodworks(Game game, UUID owner) {
        super(game, "The Bloodworks", 3, new CounterMap<>(RED, 1).add(PURPLE, 2),
                "The first time each turn an allied unit dies, create a Bloodrunner.\nWhenever you " +
                        "sacrifice an allied unit, deal 1 damage to your opponent.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                e -> zone == Base.Zone.Play
                        && lastOncePerTurnTriggerGlobalTurn != game.currentGlobalTurn()
                        && Predicates.isAllyUnit(controller).test((Card) e.data.get(0)),
                e -> {
                    lastOncePerTurnTriggerGlobalTurn = game.currentGlobalTurn();
                    new Bloodrunner(game, controller).resolve();
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                e -> zone == Base.Zone.Play && Predicates.isAllyUnit(controller).test((Card) e.data.get(0)),
                e -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
    }
}
