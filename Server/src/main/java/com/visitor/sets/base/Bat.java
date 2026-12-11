package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only Bat unit token catalogue class (matches UnitToken.Bat_1_1). */
public final class Bat extends Unit {
    public Bat(Game game, UUID owner) {
        super(game, "Bat", 1, new CounterMap<>(PURPLE, 1), "", 1, 1, 0, owner, Evasive);
        subtypes.add(CardSubtype.Beast);
        subtypes.add(CardSubtype.Bat);
    }
}
