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
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

public final class CitadelConstructionSite extends Asset {
    private boolean observedControllerStart;
    private int lastControllerStartTurn = Integer.MIN_VALUE;
    private boolean controllerDamagedDuringInterval;
    private UUID trackedController;

    public CitadelConstructionSite(Game game, UUID owner) {
        super(game, "Citadel Construction Site", 2, new CounterMap<>(YELLOW, 2),
                "{1}, {Use}: Gain 2{S} until end of turn.\nTransform: At the start of your turn, if this Asset has been in play under your control for three complete intervals between the starts of your turns during which you took no Health damage, transform into The Iron Citadel.", owner);
        this.trackedController = owner;
        addIntrinsicKeyword(Keyword.Transform, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, "{1}, {Use}: Gain 2{S} until end of turn.",
                () -> game.addShield(controller, 2, true)).setDepleting().setSlow());
        triggering.addEventChecker(EventChecker.damageChecker(game, this,
                (source, targetId, damage) -> {
                    checkControllerContinuity();
                    return zone == Base.Zone.Play && targetId.equals(controller) && damage.amount > 0;
                },
                (source, targetId, damage) -> controllerDamagedDuringInterval = true));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,
                event -> {
                    checkControllerContinuity();
                    return zone == Base.Zone.Play && event.playersTurnStart(controller)
                            && !getTransformProgress().isTransformed();
                },
                event -> evaluateControllerTurnStart(game.currentGlobalTurn())));
    }

    private void checkControllerContinuity() {
        if (trackedController != null && !trackedController.equals(controller)) {
            resetCurrentInterval();
            trackedController = controller;
        }
    }

    private void evaluateControllerTurnStart(int turn) {
        checkControllerContinuity();
        if (zone != Base.Zone.Play || getTransformProgress().isTransformed() || turn == lastControllerStartTurn) return;
        lastControllerStartTurn = turn;
        if (observedControllerStart && !controllerDamagedDuringInterval) {
            getTransformProgress().creditQualifiedTurn(turn, true);
        }
        observedControllerStart = true;
        controllerDamagedDuringInterval = false;
        if (getTransformProgress().reached(3)) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.CitadelConstructionSite", "base.TheIronCitadel"));
        }
    }

    private void resetCurrentInterval() {
        observedControllerStart = false;
        controllerDamagedDuringInterval = false;
        lastControllerStartTurn = Integer.MIN_VALUE;
    }

    @Override public void leavePlay() {
        resetCurrentInterval();
        super.leavePlay();
    }

    @Override public Card createTransformDestination() {
        return new TheIronCitadel(game, controller);
    }
}