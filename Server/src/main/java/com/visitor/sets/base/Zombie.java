package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

import static com.visitor.card.Card.Keyword.Decay;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only Zombie unit token catalogue class (matches UnitToken.Zombie_2_2). */
public final class Zombie extends Unit {
    public Zombie(Game game, UUID owner) {
        super(game, "Zombie", 2, new CounterMap<>(PURPLE, 1), "", 2, 2, 0, owner, Decay);
        subtypes.add(CardSubtype.Undead);
        subtypes.add(CardSubtype.Zombie);
    }
}
