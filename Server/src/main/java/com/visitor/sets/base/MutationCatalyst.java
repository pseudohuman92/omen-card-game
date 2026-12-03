package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.Base;

public final class MutationCatalyst extends Unit {
    private boolean usedThisTurn;
    public MutationCatalyst(Game game, UUID owner) {
        super(game, "Mutation Catalyst", 4, new CounterMap<>(GREEN, 3), "The first time each turn another allied unit survives damage, give it +1{A}/+1{H}.", 2, 4, owner);
        subtypes.add(Human);
        subtypes.add(Scientist);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> usedThisTurn = false));
        triggering.addEventChecker(EventChecker.damageChecker(game, this,
                (source, target, damage) -> {
                    Card recipient = game.getCard(target);
                    return !usedThisTurn && zone == Base.Zone.Play && damage.amount > 0
                            && recipient != null && recipient.zone == Base.Zone.Play
                            && recipient.getHealth() > 0 && anotherFriendlyUnit(recipient);
                }, (source, target, damage) -> {
                    usedThisTurn = true;
                    game.addAttackAndHealth(target, 1, 1, false);
                }));
    }
    @Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }
}
