package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Insight-play scaling and dynamically evaluated Blue-five allied aura. */
public final class NeuralCollective extends Unit {
    public NeuralCollective(Game game, UUID owner) {
        super(game, "Neural Collective", 3, new CounterMap<>(BLUE, 2),
                "Whenever you play a card with Insight, give this unit +1{A}/+0{H}.\n" +
                "{B}{B}{B}{B}{B} - Other allied units with Insight gain +1{A}/+1{H}.",
                2, 3, 0, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Researcher);
        addObserver(TypedObserver.onPlayCard(this, fact -> { Card card = game.getCard(fact.cardId()); return card != null && (zone == Base.Zone.Play && controller.equals(card.controller)
                        && card.hasKeyword(Card.Keyword.Insight)); }, fact -> { Card card = game.getCard(fact.cardId()); if (card != null) addAttackAndHealth(1, 0, false); }));
    }

    @Override public int getContinuousAttackBonusFor(Card target) {
        return eligible(target) ? 1 : 0;
    }

    @Override public int getContinuousHealthBonusFor(Card target) {
        return eligible(target) ? 1 : 0;
    }

    private boolean eligible(Card target) {
        return zone == Base.Zone.Play && target != this
                && target.zone == Base.Zone.Play
                && controller.equals(target.controller)
                && target.hasType(Card.CardType.Unit)
                && target.hasKeyword(Card.Keyword.Insight)
                && game.getKnowledgeCount(controller, BLUE) >= 5;
    }
}
