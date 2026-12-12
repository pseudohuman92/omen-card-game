package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only Transform destination; excluded from ordinary card collections. */
public final class SwornExecutioner extends Unit {
    public SwornExecutioner(Game game, UUID owner) {
        super(game, "Sworn Executioner", 1, new CounterMap<>(PURPLE, 1), "", 2, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Assassin);
        addIntrinsicKeyword(Keyword.Deadly, false);
        addIntrinsicKeyword(Keyword.Evasive, false);
    }
}
