package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TransformSupport;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;

import java.util.UUID;

public final class EvolutionaryIncubator extends Asset {
    private final TransformSupport.MultiTurnTransformTracker transformTracker;

    public EvolutionaryIncubator(Game game, UUID owner) {
        super(game, "Evolutionary Incubator", 2, KnowledgeCost.green(2),
                "{1}, {Use}: Deal 1 damage to target allied unit.\nTransform: At the end of your turn, if an allied unit has survived actual Health damage on three of your turns while this Asset is in play, transform into The Progenitor.", owner);
        addIntrinsicKeyword(Keyword.Transform, false);
        Ability.slow(this, 1, "{1}, {Use}: Deal 1 damage to target allied unit.")
                .depleting()
                .target(Targets.allyUnit("Choose an allied unit."), id -> game.dealDamage(getId(), id, 1))
                .register();
        this.transformTracker = TransformSupport.trackQualifiedTurns(this, 3, TheProgenitor.class, tracker -> {
            TriggerDsl.onWhenInPlay(this, TypedFacts.HealthDamageSurvived.class,
                    event -> !getTransformProgress().isTransformed()
                            && game.isControllerTurn(controller)
                            && game.getCard(event.cardId()).zone == Base.Zone.Play
                            && game.getCard(event.cardId()).hasType(CardType.Unit)
                            && controller.equals(event.controllerId())
                            && event.amount() > 0,
                    event -> tracker.creditCurrentTurn());
            TriggerDsl.onDamageInPlay(this,
                    fact -> !getTransformProgress().isTransformed()
                            && game.isControllerTurn(controller)
                            && fact.actualAmount() > 0
                            && game.getCard(fact.targetId()) != null
                            && game.getCard(fact.targetId()).zone == Base.Zone.Play
                            && game.getCard(fact.targetId()).hasType(CardType.Unit)
                            && game.getCard(fact.targetId()).controller.equals(controller)
                            && game.getCard(fact.targetId()).getHealth() > 0,
                    fact -> tracker.creditCurrentTurn());
        });
    }

    public boolean discardUnbankedCurrentTurn() {
        return transformTracker.discardUnbankedCurrentTurn();
    }

    @Override public Card createTransformDestination() {
        return new TheProgenitor(game, controller);
    }
}