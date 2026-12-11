package com.visitor.game.tutorial;

import com.visitor.game.AiPlayer;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.BlockerAssignment;
import com.visitor.protocol.Types.CardP;
import com.visitor.protocol.Types.GameStateP;

import java.util.UUID;

/**
 * Deterministic opponent driver for Chapters 1–6 and gentle {@link AiPlayer} delegate for Chapter 7.
 * Obeys the exact same wire protocol and server legality checks as a human player.
 */
public final class ScriptedTutorialOpponent {

    private ScriptedTutorialOpponent() {}

    public static ClientGameMessage getResponse(TutorialSession session, ServerGameMessage message, UUID opponentId) {
        if (session == null || message == null || opponentId == null) {
            return null;
        }
        if (!session.getScenario().strictSteps) {
            // Chapter 7: live rules-legal AI skirmish.
            return AiPlayer.getResponse(message, opponentId);
        }
        if (!message.hasUpdateGameStateP()) {
            return null;
        }
        GameStateP state = message.getUpdateGameStateP().getGame();
        if (state == null || !opponentId.toString().equals(state.getActivePlayer())) {
            return null;
        }
        Types.Phase phase = state.getPhase();
        switch (phase) {
            case REDRAW:
                return ClientGameMessage.newBuilder()
                        .setKeep(ClientGameMessages.Keep.newBuilder())
                        .build();
            case ATTACK:
                // Scripted chapters keep opponent passive on attack unless explicitly scripted.
                return ClientGameMessage.newBuilder()
                        .setSelectAttackers(ClientGameMessages.SelectAttackers.newBuilder())
                        .build();
            case BLOCK:
                return chooseScriptedBlockers(session, state);
            case MAIN_BEFORE:
            case ATTACK_PLAY:
            case BLOCK_PLAY:
            case MAIN_AFTER:
                return ClientGameMessage.newBuilder()
                        .setPass(ClientGameMessages.Pass.newBuilder())
                        .build();
            default:
                return null;
        }
    }

    private static ClientGameMessage chooseScriptedBlockers(TutorialSession session, GameStateP state) {
        ClientGameMessages.SelectBlockers.Builder blockers = ClientGameMessages.SelectBlockers.newBuilder();
        if (TutorialScenarioCatalog.CH4_COMBAT.equals(session.getScenario().scenarioId)
                && state.getAttackersCount() > 0) {
            // In Chapter 4, opponent blocks the player's attacking Sentry with Stormtrooper
            // so the player can respond in BLOCK_PLAY with Protective Field.
            String attackerId = state.getAttackers(0);
            for (CardP unit : state.getPlayer().getPlayList()) {
                if (unit.hasDamagable() && unit.getDamagable().getCanBlock()
                        && unit.getDamagable().hasCombat()
                        && unit.getDamagable().getCombat().getPossibleBlockTargetsList().contains(attackerId)) {
                    blockers.addBlockers(BlockerAssignment.newBuilder()
                            .setBlockerId(unit.getId())
                            .setBlockedBy(attackerId)
                            .build());
                    break;
                }
            }
        }
        return ClientGameMessage.newBuilder().setSelectBlockers(blockers).build();
    }
}
