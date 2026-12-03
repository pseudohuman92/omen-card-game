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

public final class SingularityManifestation extends Unit {
    public SingularityManifestation(Game game, UUID owner) {
        super(game, "Singularity Manifestation", 6, new CounterMap<>(BLUE, 4), "{B}{B}{B}{B}{B}{B} - This unit gains +3{A}/+3{H} and Trample.", 5, 5, 0, owner, Evasive);
        subtypes.add(Alien);
        subtypes.add(Anomaly);
    }

    private boolean empowered(Card target) {
        return target == this && zone == Base.Zone.Play && game.getKnowledgeCount(controller, BLUE) >= 6;
    }
    @Override public int getContinuousAttackBonusFor(Card target) { return empowered(target) ? 3 : 0; }
    @Override public int getContinuousHealthBonusFor(Card target) { return empowered(target) ? 3 : 0; }
    @Override public int getContinuousKeywordBonus(Card target, Keyword keyword) {
        return keyword == Trample && empowered(target) ? 1 : 0;
    }
}
