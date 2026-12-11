package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.game.parts.Base.Zone.Both_Play;
import static com.visitor.protocol.Types.Knowledge.GREEN;

public final class EvolutionaryIncubator extends Asset {
    private final Set<Integer> bankedTurns = new HashSet<>();
    private int unbankedTurn = Integer.MIN_VALUE;
    private UUID trackedController;

    public EvolutionaryIncubator(Game game, UUID owner) {
        super(game, "Evolutionary Incubator", 2, new CounterMap<>(GREEN, 2),
                "{1}, {Use}: Deal 1 damage to target allied unit.\nTransform: At the end of your turn, if an allied unit has survived actual Health damage on three of your turns while this Asset is in play, transform into The Progenitor.", owner);
        this.trackedController = owner;
        addIntrinsicKeyword(Keyword.Transform, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, "{1}, {Use}: Deal 1 damage to target allied unit.")
                .addTargeting(Both_Play, target -> Predicates.isAllyUnit(controller).test(target), 1, 1,
                        "Choose an allied unit.", id -> game.dealDamage(getId(), id, 1), false)
                .setDepleting().setSlow());
        addObserver(TypedObserver.on(this, TypedFacts.HealthDamageSurvived.class, event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && game.isControllerTurn(controller)
                        && game.getCard(event.cardId()).zone == Base.Zone.Play
                        && game.getCard(event.cardId()).hasType(CardType.Unit)
                        && controller.equals(event.controllerId())
                        && event.amount() > 0, event -> recordQualifiedTurn(game.currentGlobalTurn())));
        addObserver(TypedObserver.onDamage(this, fact -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && game.isControllerTurn(controller)
                        && fact.actualAmount() > 0 && game.getCard(fact.targetId()) != null
                        && game.getCard(fact.targetId()).zone == Base.Zone.Play
                        && game.getCard(fact.targetId()).hasType(CardType.Unit)
                        && game.getCard(fact.targetId()).controller.equals(controller)
                        && game.getCard(fact.targetId()).getHealth() > 0, fact -> recordQualifiedTurn(game.currentGlobalTurn())));
        addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller)
                        && !getTransformProgress().isTransformed(), event -> evaluateTurnEndTransform(controller)));
    }

    private void checkControllerContinuity() {
        if (trackedController != null && !trackedController.equals(controller)) {
            discardUnbankedCurrentTurn();
            trackedController = controller;
        }
    }

    private void recordQualifiedTurn(int turn) {
        checkControllerContinuity();
        if (getTransformProgress().creditQualifiedTurn(turn, true) && !bankedTurns.contains(turn)) {
            unbankedTurn = turn;
        }
    }

    public boolean discardUnbankedCurrentTurn() {
        if (getTransformProgress().isTransformed() || unbankedTurn == Integer.MIN_VALUE
                || bankedTurns.contains(unbankedTurn)) {
            return false;
        }
        unbankedTurn = Integer.MIN_VALUE;
        getTransformProgress().clearAfterTransform();
        for (Integer banked : bankedTurns) {
            getTransformProgress().creditQualifiedTurn(banked, true);
        }
        return true;
    }

    private void evaluateTurnEndTransform(UUID endingTurnPlayer) {
        checkControllerContinuity();
        if (zone != Base.Zone.Play || !controller.equals(endingTurnPlayer) || getTransformProgress().isTransformed()) return;
        int turn = game.currentGlobalTurn();
        if (unbankedTurn == turn) {
            bankedTurns.add(turn);
            unbankedTurn = Integer.MIN_VALUE;
        }
        if (getTransformProgress().reached(3)) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.EvolutionaryIncubator", "base.TheProgenitor"));
        }
    }

    @Override public void leavePlay() {
        discardUnbankedCurrentTurn();
        super.leavePlay();
    }

    @Override public Card createTransformDestination() {
        return new TheProgenitor(game, controller);
    }
}