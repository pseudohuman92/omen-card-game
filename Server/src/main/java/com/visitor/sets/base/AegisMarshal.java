package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Generated-only Transform destination. */
public final class AegisMarshal extends Unit {
    public AegisMarshal(Game game, UUID owner) {
        super(game, "Aegis Marshal", 2, new CounterMap<>(YELLOW, 1), "Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.\nWhenever another allied unit blocks, give it 1{S} until end of turn.", 3, 4, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Guardian);
        addIntrinsicKeyword(Keyword.Reach, false);

    }
}
