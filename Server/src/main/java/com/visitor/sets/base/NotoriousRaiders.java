package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only concrete destination for BlitzRobbers. */
public final class NotoriousRaiders extends Unit {
    public NotoriousRaiders(Game game, UUID owner) {
        super(game, "Notorious Raiders", 1, new CounterMap<>(RED, 2), "Whenever this unit deals attack damage to a player, draw a card.", 2, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Robber);
        playable.setFast();
        addIntrinsicKeyword(Keyword.Blitz, false);
        triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,
                (source, target, dealt) -> game.isPlayer(target) && dealt.amount > 0,
                (source, target, dealt) -> game.draw(controller, 1)));
    }
}
