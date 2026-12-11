package com.visitor.game.parts;

import java.util.UUID;
import java.util.logging.Logger;

import static com.visitor.protocol.Types.Phase.*;

/** Advances the phase machine and applies beginning/end-of-turn cleanup and triggers. */
public class Turns extends Actions {
    private static final Logger LOG = Logger.getLogger(Turns.class.getName());

    /** Restore initiative to the turn player, then hand it to the defender where combat requires. */
    @SuppressWarnings("DuplicateBranchesInSwitch")
    public void changePhase() {
        if (ended) return;
        // A queued Transform must finish before the phase machine exposes another action.
        if (!processPendingTransformsAtCheckpoint()) return;
        LOG.fine(() -> "Changing phase matchId=" + id + " fromPhase=" + phase);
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
                if (ended) return;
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

    private void endTurn() {
        processEndEvents();
        if (ended) return;
        if (getPlayer(turnPlayer).consumeLastStand()) destroyAttackedUnits(turnPlayer);
        if (ended) return;
        players.values().forEach(com.visitor.game.Player::endTurn);
        if (getPlayer(turnPlayer).getHandSize() > 7) {
            discard(turnPlayer, getPlayer(turnPlayer).hand.size() - 7);
            if (ended) return;
        }
        flushFacts();
        if (ended) return;
        changePhase();
    }

    /** Repay the complete due obligation after refresh, before draw or begin triggers. */
    protected final boolean repayDebtAtTurnStart(UUID player) {
        int amount = getDebtDue(player);
        if (amount == 0) return true;
        if (getPlayer(player).getEnergy() < amount) {
            gameEnd(player, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_DEBT);
            return false;
        }
        getPlayer(player).removeEnergy(amount);
        clearDebtDue(player);
        onDebtRepaid(player, amount);
        return true;
    }

    private void evaluatePreRefreshTurnStartTransforms() {
        com.visitor.game.Player current = getPlayer(turnPlayer);
        if (current == null) return;
        for (com.visitor.card.Card card : new com.visitor.helpers.Arraylist<>(current.playArea)) {
            if (ended) return;
            if (card.zone == Zone.Play && turnPlayer.equals(card.controller)) {
                card.onPreRefreshTurnStart(turnCount);
            }
        }
        if (ended) return;
        processPendingTransformsAtCheckpoint();
    }

    private void newTurn() {
        clearTurnHistory();
        boolean drawThisTurn = turnCount > 0;
        if (drawThisTurn) turnPlayer = this.getOpponentId(turnPlayer);
        activePlayer = turnPlayer;
        passCount = 0;
        turnCount++;
        // Rule 403.1 Step 1: Evaluate turn-start Asset Transforms before resource/Shield refresh
        // so a newly transformed The Iron Citadel triggers in Step 5 of this same turn.
        evaluatePreRefreshTurnStartTransforms();
        if (ended) return;
        // Rule 403.1 Step 2: Refresh precedes the normal draw, including on a turn that ends by deck exhaustion.
        getPlayer(turnPlayer).newTurn();
        // Rule 403.1 Step 3: Debt repayment
        if (!repayDebtAtTurnStart(turnPlayer) || ended) return;
        // Rule 403.1 Step 4: Normal turn draw (opening turn excluded)
        if (drawThisTurn) {
            draw(turnPlayer, 1);
            if (ended) return;
        }
        // Rule 403.1 Step 5: Other start-of-turn abilities
        processBeginEvents();
        if (ended) return;
        changePhase();
    }
}
