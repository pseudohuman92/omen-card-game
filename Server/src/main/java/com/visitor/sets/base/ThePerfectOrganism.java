package com.visitor.sets.base;

import com.visitor.card.Card;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generated-only concrete Transform destination. */
public final class ThePerfectOrganism extends Unit {
    public ThePerfectOrganism(Game game, UUID owner) {
        super(game, "The Perfect Organism", 6, new CounterMap<>(GREEN, 4), "Whenever another allied unit dies, give this unit +1{A}/+1{H}.", 7, 7, owner);
        subtypes.add(CardSubtype.Aberration);
        subtypes.add(CardSubtype.Chimera);
        addIntrinsicKeyword(Keyword.Trample, false);
        regenerate(2);
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, fact -> true, fact -> { Card dead = game.getCard(fact.cardId()); if (dead == null) return; if (dead.hasType(CardType.Unit) && !dead.getId().equals(getId()) && dead.controller.equals(controller)
                    && zone == Base.Zone.Play) addAttackAndHealth(1, 1, false); }));
    }
}
