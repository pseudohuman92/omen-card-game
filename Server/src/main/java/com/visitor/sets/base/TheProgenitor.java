package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generated-only Transform destination. */
public final class TheProgenitor extends Unit {
    public TheProgenitor(Game game, UUID owner) {
        super(game, "The Progenitor", 2, new CounterMap<>(GREEN, 2), "Whenever another allied unit survives damage, give that unit +1{A}/+1{H}.", 5, 6, 0, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Abomination);
        addIntrinsicKeyword(Keyword.Trample, false);
        adapt(2);
        regenerate(2);
        addObserver(TypedObserver.onDamage(this, fact -> zone == Base.Zone.Play && fact.actualAmount() > 0
                        && !getId().equals(fact.targetId()) && game.getCard(fact.targetId()) != null
                        && game.getCard(fact.targetId()).zone == Base.Zone.Play
                        && game.getCard(fact.targetId()).hasType(CardType.Unit)
                        && game.getCard(fact.targetId()).controller.equals(controller)
                        && game.getCard(fact.targetId()).getHealth() > 0, fact -> game.addAttackAndHealth(fact.targetId(), 1, 1, false)));
    }
}
