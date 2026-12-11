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
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

public final class WeaponsDevelopmentFacility extends Asset {
    private final Set<Integer> bankedTurns = new HashSet<>();
    private int unbankedTurn = Integer.MIN_VALUE;
    private UUID trackedController;

    public WeaponsDevelopmentFacility(Game game, UUID owner) {
        super(game, "Weapons Development Facility", 2, new CounterMap<>(RED, 2),
                "{1}, {Use}: Deal 1 damage to your opponent.\nTransform: At the end of your turn, if you have dealt damage to your opponent on three of your turns while this Asset is in play, transform into Doomsday Arsenal.", owner);
        this.trackedController = owner;
        addIntrinsicKeyword(Keyword.Transform, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, "{1}, {Use}: Deal 1 damage to your opponent.",
                () -> game.dealDamage(getId(), game.getOpponentId(controller), 1)).setDepleting().setSlow());
        addObserver(TypedObserver.onDamage(this, fact -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && game.isControllerTurn(controller) && game.getCard(fact.sourceCardId()) != null
                        && fact.sourceControllerId().equals(controller)
                        && fact.targetId().equals(game.getOpponentId(controller)) && fact.actualAmount() > 0, fact -> recordQualifiedTurn(game.currentGlobalTurn())));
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
                    "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal"));
        }
    }

    @Override public void leavePlay() {
        discardUnbankedCurrentTurn();
        super.leavePlay();
    }

    @Override public Card createTransformDestination() {
        return new DoomsdayArsenal(game, controller);
    }
}