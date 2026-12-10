package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only concrete Transform destination. */
public final class WarStrategist extends Unit {
    public WarStrategist(Game game, UUID owner) {
        super(game, "War Strategist", 2, new CounterMap<>(RED, 1), "When this unit enters play, each allied unit gains +1{A}/+0{H} and Blitz until end of turn.\nWhenever you declare an attack with at least three allied units, each attacking allied unit gains +1{A}/+0{H} until end of turn.", 2, 3, 0, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Strategist);

        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> game.getAllFrom(controller, Base.Zone.Play, Predicates.isAllyUnit(controller)).forEach(c -> {
                    game.addAttackAndHealth(c.getId(), 1, 0, true);
                    game.addCombatAbility(c.getId(), Keyword.Blitz, true);
                })));
        triggering.addEventChecker(EventChecker.attackChecker(game, this,
                attackers -> zone == Base.Zone.Play
                        && attackers.stream().filter(c -> controller.equals(c.controller)).count() >= 3,
                attackers -> attackers.stream().filter(c -> controller.equals(c.controller)
                        && c.zone == Base.Zone.Play).forEach(c -> c.addAttackAndHealth(1, 0, true))));
    }
}
