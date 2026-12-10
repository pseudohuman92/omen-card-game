package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import java.util.HashSet;
import java.util.Set;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;

public final class AlphaPredator extends Unit {
    private final Set<String> combatVictims = new HashSet<>();
    public AlphaPredator(Game game, UUID owner) {
        super(game, "Alpha Predator", 4, new CounterMap<>(GREEN, 3), "Whenever this unit kills another unit in combat, heal all damage from it.\nTransform: This unit kills two enemy units in combat. Transform into Apex Predator.", 4, 4, owner);
        subtypes.add(Beast);
        subtypes.add(Predator);
        killer();
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && getId().equals(event.getCombatKillerId())
                        && ((Card) event.data.get(0)).hasType(CardType.Unit)
                        && !controller.equals(event.getControllerAtDeath() != null
                                ? event.getControllerAtDeath() : ((Card) event.data.get(0)).controller),
                event -> {
                    Card victim = (Card) event.data.get(0);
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
