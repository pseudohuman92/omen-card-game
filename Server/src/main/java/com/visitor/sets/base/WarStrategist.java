package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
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

        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> game.getAllFrom(controller, Base.Zone.Play, Predicates.isAllyUnit(controller)).forEach(c -> {
                    game.addAttackAndHealth(c.getId(), 1, 0, true);
                    game.addCombatAbility(c.getId(), Keyword.Blitz, true);
                })));
        addObserver(TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play
                        && attackers.stream().filter(c -> controller.equals(c.controller)).count() >= 3; }, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); attackers.stream().filter(c -> controller.equals(c.controller)
                        && c.zone == Base.Zone.Play).forEach(c -> c.addAttackAndHealth(1, 0, true)); }));
    }
}
