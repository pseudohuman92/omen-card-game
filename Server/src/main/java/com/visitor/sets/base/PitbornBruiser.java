package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.game.parts.Base;

public final class PitbornBruiser extends Unit {
    public PitbornBruiser(Game game, UUID owner) {
        super(game, "Pitborn Bruiser", 2, new CounterMap<>(GREEN, 1), "Whenever this unit survives combat damage, give it +1{A}/+0{H}.", 2, 3, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Brawler);
        addObserver(TypedObserver.onDamage(this, fact -> fact.targetId().equals(getId()) && fact.combat() && fact.actualAmount() > 0
                        && zone == Base.Zone.Play && getHealth() > 0, fact -> addAttackAndHealth(1, 0, false)));
    }
}
