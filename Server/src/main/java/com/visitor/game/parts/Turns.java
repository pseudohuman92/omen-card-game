package com.visitor.game.parts;

import java.util.UUID;

import static com.visitor.protocol.Types.Phase.*;
import static java.lang.System.out;

/** Advances the phase machine and applies beginning/end-of-turn cleanup and triggers. */
public class Turns extends Actions {
    /** Restore initiative to the turn player, then hand it to the defender where combat requires. */
    @SuppressWarnings("DuplicateBranchesInSwitch")
    public void changePhase() {
        if (ended) return;
        // A queued Transform must finish before the phase machine exposes another action.
        if (!processPendingTransformsAtCheckpoint()) return;
        out.println("Changing Phase from " + phase);
        passCount = 0;
        activePlayer = turnPlayer;
        switch (phase) {
            case REDRAW:
                phase = BEGIN;
                newTurn();
                break;
            case BEGIN:
                phase = MAIN_BEFORE;
                break;
            case MAIN_BEFORE:
                activePlayer = turnPlayer;
                phase = ATTACK;
                break;
            case ATTACK:
                phase = ATTACK_PLAY;
                activePlayer = turnPlayer;
                if (attackers.isEmpty()) {
                    phase = MAIN_AFTER;
                }
                break;
            case ATTACK_PLAY:
                activePlayer = this.getOpponentId(turnPlayer);
                phase = BLOCK;
                break;
            case BLOCK:
                activePlayer = turnPlayer;
                phase = BLOCK_PLAY;
                break;
            case BLOCK_PLAY:
                dealCombatDamage();
                unsetAttackers();
                unsetBlockers();
                phase = MAIN_AFTER;
                break;
            case MAIN_AFTER:
                phase = END;
                endTurn();
                break;
            case END:
                phase = BEGIN;
                newTurn();
                break;
        }
    }

    private void evaluateTurnStartTransformsBeforeRefresh(UUID turnOwner, int upcomingGlobalTurn) {
        if (ended || turnOwner == null || getPlayer(turnOwner) == null) return;
        for (com.visitor.card.Card card : new com.visitor.helpers.Arraylist<>(getPlayer(turnOwner).playArea)) {
            if (ended) return;
            if (card != null && card.zone == Zone.Play && turnOwner.equals(card.controller)) {
                card.evaluateTurnStartTransformBeforeRefresh(upcomingGlobalTurn);
            }
        }
    }

    private void evaluateTurnEndTransformsBeforeTriggers(UUID endingTurnOwner) {
        if (ended || endingTurnOwner == null) return;
        for (com.visitor.card.Card card : new com.visitor.helpers.Arraylist<>(getBothZones(Zone.Play))) {
            if (ended) return;
            if (card != null && card.zone == Zone.Play) {
                card.evaluateTurnEndTransformBeforeTriggers(endingTurnOwner);
            }
        }
    }

    private void endTurn() {
        processEndEvents();
        if (ended) return;
        if (getPlayer(turnPlayer).consumeLastStand()) destroyAttackedUnits(turnPlayer);
        if (ended) return;
        players.values().forEach(com.visitor.game.Player::endTurn);
        if (getPlayer(turnPlayer).getHandSize() > 7) {
            discard(turnPlayer, getPlayer(turnPlayer).hand.size() - 7);
        }
        processEvents();
        changePhase();
    }

    /** Repay the complete due obligation after refresh, before draw or begin triggers. */
    protected final boolean repayDebtAtTurnStart(UUID player) {
        int amount = getDebtDue(player);
        if (amount == 0) return true;
        if (getPlayer(player).getEnergy() < amount) {
            gameEnd(player, false);
            return false;
        }
        getPlayer(player).removeEnergy(amount);
        clearDebtDue(player);
        onDebtRepaid(player, amount);
        return true;
    }

    private void newTurn() {
        clearTurnHistory();
        boolean drawThisTurn = turnCount > 0;
        if (drawThisTurn) turnPlayer = this.getOpponentId(turnPlayer);
        activePlayer = turnPlayer;
        passCount = 0;
        turnCount++;
        // Approved turn-start order: Aegis Asset Transform checkpoint, refresh/Shield replenishment, Debt repayment, draw, begin triggers.
        evaluateTurnStartTransformsBeforeRefresh(turnPlayer, turnCount);
        if (!processPendingTransformsAtCheckpoint() || ended) return;
        // Refresh precedes the normal draw, including on a turn that ends by deck exhaustion.
        getPlayer(turnPlayer).newTurn();
        if (!repayDebtAtTurnStart(turnPlayer) || ended) return;
        if (drawThisTurn) {
            draw(turnPlayer, 1);
            if (ended) return;
        }
        processBeginEvents();
        changePhase();
    }
}
