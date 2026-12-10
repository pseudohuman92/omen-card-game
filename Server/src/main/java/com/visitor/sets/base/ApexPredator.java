package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generated-only concrete Transform destination. */
public final class ApexPredator extends Unit {
    public ApexPredator(Game game, UUID owner) {
        super(game, "Apex Predator", 4, new CounterMap<>(GREEN, 3), "Whenever this unit kills another unit in combat, heal all damage from it.", 6, 6, owner);
        subtypes.add(CardSubtype.Beast);
        subtypes.add(CardSubtype.Predator);
        killer();
        addIntrinsicKeyword(Keyword.Trample, false);
        regenerate(2);
        onCombatKill(() -> game.heal(getId(), damagable.getMaxHealth()));
    }
}
