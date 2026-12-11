package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

public final class ScorchlineDemolisher extends Unit {
    public ScorchlineDemolisher(Game game, UUID owner) {
        super(game, "Scorchline Demolisher", 4, new CounterMap<>(RED, 3),
                "Whenever this unit attacks, deal 2 damage to your opponent.",
                5, 4, 0, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Demolitionist);
        addIntrinsicPrintedKeyword(Keyword.Debt, 2);
        addObserver(TypedObserver.on(this, TypedFacts.AttackersDeclared.class,
                event -> zone == Base.Zone.Play && event.attackerIds().contains(getId()),
                event -> game.dealDamage(getId(), game.getOpponentId(controller), 2)));
    }
}
