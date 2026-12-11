package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.GREEN;

public final class AlphaPredator extends Unit {
    private final Set<String> combatVictims = new HashSet<>();

    public AlphaPredator(Game game, UUID owner) {
        super(game, "Alpha Predator", 4, new CounterMap<>(GREEN, 3), "Whenever this unit kills another unit in combat, heal all damage from it.\nTransform: This unit kills two enemy units in combat. Transform into Apex Predator.", 4, 4, owner);
        subtypes.add(Beast);
        subtypes.add(Predator);
        killer();
        addIntrinsicKeyword(Keyword.Transform, false);
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && getId().equals(event.combatKillerId())
                        && event.wasUnit()
                        && !controller.equals(event.before().controllerId()), event -> {
                    Card victim = game.getCard(event.cardId());
                    String victimKey = victim.getId() + "#" + victim.getBattlefieldGeneration();
                    if (combatVictims.add(victimKey)) {
                        getTransformProgress().creditEvent(1);
                        if (getTransformProgress().reached(2))
                            game.enqueuePendingTransform(new PendingTransform(this,
                                    "base.AlphaPredator", "base.ApexPredator"));
                    }
                }));
        onCombatKill(() -> game.heal(getId(), damagable.getMaxHealth()));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new ApexPredator(game, controller);
    }
}
