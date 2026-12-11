package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;

import java.util.ArrayList;
import java.util.UUID;
import java.util.logging.Logger;

import static com.visitor.protocol.Types.Phase.*;

/**
 * Advances the phase state machine and applies beginning/end-of-turn ordering,
 * pre-refresh Asset Transforms, Debt repayment, Lien upkeep, and cleanup.
 * Extracted from the {@code Game} inheritance chain.
 */
public final class TurnManager {
    private static final Logger LOG = Logger.getLogger(TurnManager.class.getName());
    private final Actions game;

    public TurnManager(Actions game) {
        this.game = game;
    }

    /** Restore initiative to the turn player, then hand it to the defender where combat requires. */
    @SuppressWarnings("DuplicateBranchesInSwitch")
    public void changePhase() {
        if (game.ended) return;
        // A queued Transform must finish before the phase machine exposes another action.
        if (!game.processPendingTransformsAtCheckpoint()) return;
        LOG.fine(() -> "Changing phase matchId=" + game.id + " fromPhase=" + game.phase);
        game.passCount = 0;
        game.activePlayer = game.turnPlayer;
        switch (game.phase) {
            case REDRAW:
                game.phase = BEGIN;
                newTurn();
                break;
            case BEGIN:
                game.phase = MAIN_BEFORE;
                break;
            case MAIN_BEFORE:
                game.activePlayer = game.turnPlayer;
                game.phase = ATTACK;
                break;
            case ATTACK:
                game.phase = ATTACK_PLAY;
                game.activePlayer = game.turnPlayer;
                if (game.attackers.isEmpty()) {
                    game.phase = MAIN_AFTER;
                }
                break;
            case ATTACK_PLAY:
                game.activePlayer = game.getOpponentId(game.turnPlayer);
                game.phase = BLOCK;
                break;
            case BLOCK:
                game.activePlayer = game.turnPlayer;
                game.phase = BLOCK_PLAY;
                break;
            case BLOCK_PLAY:
                game.dealCombatDamage();
                game.unsetAttackers();
                game.unsetBlockers();
                if (game.ended) return;
                game.phase = MAIN_AFTER;
                break;
            case MAIN_AFTER:
                game.phase = END;
                endTurn();
                break;
            case END:
                game.phase = BEGIN;
                newTurn();
                break;
        }
    }

    private void endTurn() {
        game.processEndEvents();
        if (game.ended) return;
        if (game.getPlayer(game.turnPlayer).consumeLastStand()) game.destroyAttackedUnits(game.turnPlayer);
        if (game.ended) return;
        // Purge any unplayed impulse cards from the turn player's hand before hand-size discard.
        Player endingPlayer = game.getPlayer(game.turnPlayer);
        if (endingPlayer != null) {
            for (Card card : new ArrayList<>(endingPlayer.hand)) {
                if (game.ended) return;
                if (card.zone == Base.Zone.Hand && card.isImpulseCard()) {
                    ((Game) game).purge(card.getId());
                }
            }
            for (Card card : new ArrayList<>(endingPlayer.playArea)) {
                card.onControllerTurnEnd();
            }
            for (Card card : new ArrayList<>(endingPlayer.hand)) {
                card.onControllerTurnEnd();
            }
        }
        if (game.ended) return;
        game.players.values().forEach(Player::endTurn);
        if (game.getPlayer(game.turnPlayer).getHandSize() > 7) {
            game.discard(game.turnPlayer, game.getPlayer(game.turnPlayer).hand.size() - 7);
            if (game.ended) return;
        }
        game.flushFacts();
        if (game.ended) return;
        changePhase();
    }

    /** Repay the complete due obligation after refresh, before draw or begin triggers. */
    public boolean repayDebtAtTurnStart(UUID player) {
        int amount = game.getDebtDue(player);
        if (amount == 0) return true;
        if (game.getPlayer(player).getEnergy() < amount) {
            game.gameEnd(player, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_DEBT);
            return false;
        }
        game.getPlayer(player).removeEnergy(amount);
        game.clearDebtDue(player);
        game.onDebtRepaid(player, amount);
        return true;
    }

    private void evaluatePreRefreshTurnStartTransforms() {
        Player current = game.getPlayer(game.turnPlayer);
        if (current == null) return;
        for (Card card : new ArrayList<>(current.playArea)) {
            if (game.ended) return;
            if (card.zone == Base.Zone.Play && game.turnPlayer.equals(card.controller) && !card.isLockedDown()) {
                card.onPreRefreshTurnStart(game.turnCount);
            }
        }
        if (game.ended) return;
        game.processPendingTransformsAtCheckpoint();
    }

    private void processLienUpkeep(UUID playerId) {
        Player current = game.getPlayer(playerId);
        if (current == null) return;
        for (Card card : new ArrayList<>(current.playArea)) {
            if (game.ended) return;
            if (card.zone != Base.Zone.Play || !playerId.equals(card.controller)) continue;
            int lien = card.getCounterCount("lien");
            if (lien <= 0) continue;
            boolean paid = false;
            if (game.hasEnergy(playerId, lien)) {
                Arraylist<Targetable> choices = new Arraylist<>(card);
                Arraylist<UUID> pick = game.selectFromList(
                        playerId, choices, t -> true, 0, 1,
                        "Select " + card.name + " to pay {" + lien + "} for Lien, or confirm empty to sacrifice it.");
                if (!game.ended && !pick.isEmpty() && game.hasEnergy(playerId, lien)) {
                    game.removeEnergy(playerId, lien);
                    paid = true;
                }
            }
            if (!game.ended && !paid && card.zone == Base.Zone.Play && playerId.equals(card.controller)) {
                game.payAdditionalCosts(() -> game.destroy(card.getId()));
            }
        }
    }

    private void newTurn() {
        game.clearTurnHistory();
        boolean drawThisTurn = game.turnCount > 0;
        if (drawThisTurn) game.turnPlayer = game.getOpponentId(game.turnPlayer);
        game.activePlayer = game.turnPlayer;
        game.passCount = 0;
        game.turnCount++;
        // Rule 403.1 Step 1: Evaluate turn-start Asset Transforms before resource/Shield refresh
        // so a newly transformed The Iron Citadel triggers in Step 5 of this same turn.
        evaluatePreRefreshTurnStartTransforms();
        if (game.ended) return;
        // Rule 403.1 Step 2: Refresh precedes the normal draw, including on a turn that ends by deck exhaustion.
        game.getPlayer(game.turnPlayer).newTurn();
        // Rule 403.1 Step 3: Debt repayment
        if (!repayDebtAtTurnStart(game.turnPlayer) || game.ended) return;
        // Rule 403.1 Step 4: Normal turn draw (opening turn excluded)
        if (drawThisTurn) {
            game.draw(game.turnPlayer, 1);
            if (game.ended) return;
        }
        // Rule 403.1 Step 5: Lien upkeep tax and other start-of-turn abilities
        processLienUpkeep(game.turnPlayer);
        if (game.ended) return;
        game.processBeginEvents();
        if (game.ended) return;
        changePhase();
    }
}
