package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.game.parts.Base.Zone.Both_Play;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

public final class AltarofAscension extends Asset {
    private final Set<Integer> bankedTurns = new HashSet<>();
    private int unbankedTurn = Integer.MIN_VALUE;
    private UUID trackedController;

    public AltarofAscension(Game game, UUID owner) {
        super(game, "Altar of Ascension", 2, new CounterMap<>(PURPLE, 2),
                "{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.\nTransform: At the end of your turn, if you have sacrificed an allied unit on three of your turns while this Asset is in play, transform into The Unhallowed.", owner);
        this.trackedController = owner;
        addIntrinsicKeyword(Keyword.Transform, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0, "{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.")
                .addTargeting(Both_Play, target -> Predicates.isAllyUnit(controller).test(target), 1, 1,
                        "Choose an allied unit to sacrifice.", id -> game.destroy(id), true)
                .addAbility("Gain 2 Health and Forecast 1.", () -> {
                    game.gainHealth(controller, 2);
                    game.forecast(controller, 1);
                }, false).setDepleting().setSlow());
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && game.isControllerTurn(controller)
                        && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(CardType.Unit)
                        && ((Card) event.data.get(0)).controller.equals(controller),
                event -> recordQualifiedTurn(game.currentGlobalTurn())));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && !getTransformProgress().isTransformed(),
                event -> evaluateTurnEndTransform(controller)));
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
                    "base.AltarofAscension", "base.TheUnhallowed"));
        }
    }

    @Override public void leavePlay() {
        discardUnbankedCurrentTurn();
        super.leavePlay();
    }

    @Override public Card createTransformDestination() {
        return new TheUnhallowed(game, controller);
    }
}