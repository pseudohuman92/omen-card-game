package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only concrete destination for BlitzRobbers. */
public final class NotoriousRaiders extends Unit {
    public NotoriousRaiders(Game game, UUID owner) {
        super(game, "Notorious Raiders", 1, new CounterMap<>(RED, 2),
                "Whenever this unit deals attack damage to your opponent, reveal the top card of your deck. Until end of turn, you may play it. At the end of your turn, purge it if it was not played this way.",
                2, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Raider);
        playable.setFast();
        addIntrinsicKeyword(Keyword.Blitz, false);
        addIntrinsicPrintedKeyword(Keyword.Shrapnel, 1);
        addObserver(TypedObserver.onDealCombatDamage(this,
                fact -> game.getOpponentId(controller).equals(fact.targetId()) && fact.actualAmount() > 0,
                fact -> game.impulseRevealTop(controller, 1)));
    }
}
