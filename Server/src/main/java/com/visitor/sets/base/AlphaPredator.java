package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;

public final class AlphaPredator extends Unit {
    public AlphaPredator(Game game, UUID owner) {
        super(game, "Alpha Predator", 4, new CounterMap<>(GREEN, 3), "Whenever this unit kills another unit in combat, heal all damage from it.", 4, 4, owner);
        subtypes.add(Beast);
        subtypes.add(Predator);
        killer();
        onCombatKill(() -> game.heal(getId(), damagable.getMaxHealth()));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new ApexPredator(game, controller);
    }

}
