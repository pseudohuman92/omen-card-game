package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class NeuralAnalyst extends Unit {
    public NeuralAnalyst(Game game, UUID owner) {
        super(game, "Neural Analyst", 3, new CounterMap<>(BLUE, 2),
                "Whenever you gain knowledge, this unit gains +1{A}/+1{H} until end of turn.\n" +
                "{B}{B}{B}{B}{B} - It gains +2{A}/+2{H} instead.\nTransform: You gain {B} outside of studying three times while this unit is in play. Transform into Neural Ascendant.", 2, 3, owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Analyst);
        addObserver(TypedObserver.on(this, TypedFacts.KnowledgeGained.class, event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && controller.equals(event.playerId())
                        && !event.isStudyKnowledgeGain() && event.getGainedKnowledge(BLUE) > 0, event -> {
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(3))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.NeuralAnalyst", "base.NeuralAscendant"));
                }));
        addObserver(TypedObserver.on(this, TypedFacts.KnowledgeGained.class, e -> zone == Base.Zone.Play && controller.equals(e.playerId()), e -> {
                    int bonus = game.getKnowledgeCount(controller, BLUE) >= 5 ? 2 : 1;
                    game.addAttackAndHealth(getId(), bonus, bonus, true);
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new NeuralAscendant(game, controller);
    }

}
