package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only concrete Transform destination. */
public final class InfamousMercenary extends Unit {
    public InfamousMercenary(Game game, UUID owner) {
        super(game, "Infamous Mercenary", 2, new CounterMap<>(RED, 1), "", 5, 4, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Mercenary);
        addIntrinsicPrintedKeyword(Keyword.Debt, 3);
        addIntrinsicKeyword(Keyword.Blitz, false);
        addIntrinsicKeyword(Keyword.FirstStrike, false);
    }
}
