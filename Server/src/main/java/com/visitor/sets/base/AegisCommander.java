package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class AegisCommander extends Unit {
    public AegisCommander(Game game, UUID owner) {
        super(game, "Aegis Commander", 5, new CounterMap<>(YELLOW, 3), "Other allied units with Shield gain +1{A}/+1{H}.", 3, 5, 2, owner, Vigilance);
        subtypes.add(Human);
        subtypes.add(Commander);
    }

    private boolean protects(Card target) {
        return zone == Base.Zone.Play && target != this && target.zone == Base.Zone.Play
                && target.controller.equals(controller) && target.hasType(CardType.Unit)
                && target.getShield() > 0;
    }
    @Override public int getContinuousAttackBonusFor(Card target) { return protects(target) ? 1 : 0; }
    @Override public int getContinuousHealthBonusFor(Card target) { return protects(target) ? 1 : 0; }

    @Override public Card createTransformDestination() {
        return new AegisHighCommander(game, controller);
    }
}
