package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;

public final class Bonebreaker extends Unit {
    public Bonebreaker(Game game, UUID owner) {
        super(game, "Bonebreaker", 3, new CounterMap<>(GREEN, 2), "Whenever this unit kills another unit in combat, give it +1{A}/+1{H}.", 3, 3, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Enforcer);
        killer();
        onCombatKill(() -> addAttackAndHealth(1, 1, false));
    }
}
