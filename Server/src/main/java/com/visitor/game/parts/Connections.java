package com.visitor.game.parts;

import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.server.GameEndpointInterface;

import java.util.UUID;

/** Tracks live match endpoints and the last message sent to each player.
 * The latter can be replayed on reconnect; pending decisions accept only
 * responses from the intended player and matching request type. */
public class Connections extends HigherOrder {
    /**
     * Connection Methods
     * To deal with client connections
     */
    public void addConnection(UUID playerId, GameEndpointInterface connection) {
        if (ended || playerId == null || connection == null || !players.containsKey(playerId)) return;
        GameEndpointInterface previous = connections.get(playerId);
        connections.putIn(playerId, connection);
        if (previous != null && previous != connection) {
            previous.closeReplaced();
        }
    }

    public void removeConnection(UUID playerId, GameEndpointInterface expected) {
        if (playerId == null) return;
        if (connections.get(playerId) == expected) {
            connections.removeFrom(playerId);
        }
    }

    public void setLastMessage(UUID playerId, ServerGameMessage lastMessage) {
        if (playerId == null || lastMessage == null || !players.containsKey(playerId)) return;
        lastMessages.put(playerId, lastMessage);
    }

    public ServerGameMessage getLastMessage(UUID playerId) {
        if (playerId == null) return null;
        if (!ended && pendingDecision != null && !pendingDecision.answer.isDone()
                && pendingDecision.getPlayerId().equals(playerId)) {
            return pendingDecision.getRequest();
        }
        return lastMessages.get(playerId);
    }

    public boolean acceptResponse(UUID senderId, ClientGameMessage message) {
        return !ended && pendingDecision != null && pendingDecision.accept(senderId, message);
    }

    public boolean isAiPlayer(UUID playerId) {
        return playerId != null && players.get(playerId) instanceof com.visitor.game.AiPlayer;
    }

}
