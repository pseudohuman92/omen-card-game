package com.visitor.server;

import com.google.protobuf.InvalidProtocolBufferException;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Logger;

import static com.visitor.protocol.ClientGameMessages.ClientGameMessage.PayloadCase.PICKCARDRESPONSE;
import static com.visitor.server.GeneralEndpoint.gameServer;
import static java.util.UUID.fromString;
import static java.util.logging.Level.SEVERE;

/**
 * @author pseudo
 */
@ServerEndpoint(value = "/drafts/{playerId}/{draftID}")
public class DraftEndpoint {
    private static final Logger LOG = Logger.getLogger(DraftEndpoint.class.getName());

    Session session;
    UUID playerId;
    UUID draftID;

    @OnOpen
    public void onOpen(Session session, @PathParam("playerId") String playerId, @PathParam("draftID") String gameID) throws IOException, EncodeException {
        this.session = session;
        this.playerId = UUID.fromString(playerId);
        this.draftID = UUID.fromString(gameID);
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(0);
        gameServer.addDraftConnection(this.draftID, this.playerId, this);
        resendLastMessage();
    }

    @OnMessage
    public void onMessage(Session session, byte[] message) {
        new Thread(() -> {
            try {
                ClientGameMessage cgm = ClientGameMessage.parseFrom(message);
                processMessage(cgm);
            } catch (InvalidProtocolBufferException ex) {
                LOG.log(SEVERE, "Invalid draft message draftId=" + draftID + " playerId=" + playerId, ex);
            }
        }).start();
    }

    @OnClose
    public void onClose(Session session) {
        if (gameServer != null)
            gameServer.removeDraftConnection(draftID, playerId, this);
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        LOG.log(SEVERE, "Draft socket error draftId=" + draftID + " playerId=" + playerId, throwable);
    }

    public void send(ServerGameMessage.Builder builder) throws IOException, EncodeException {
        ServerGameMessage message = builder.build();
        session.getBasicRemote().sendObject(message.toByteArray());
    }

    public void close() {
        closeWithReason(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY,
                "Draft participant is not a member of this draft"));
    }

    public void closeForShutdown() {
        closeWithReason(new CloseReason(CloseReason.CloseCodes.GOING_AWAY, "Server shutting down"));
    }

    private void closeWithReason(CloseReason reason) {
        Session current = session;
        session = null;
        if (current == null) return;
        try {
            if (current.isOpen()) {
                current.close(reason);
            }
        } catch (IOException ex) {
            LOG.log(SEVERE, "Could not close draft socket draftId=" + draftID + " playerId=" + playerId, ex);
        }
    }

    public void resendLastMessage() throws IOException, EncodeException {
        ServerGameMessage lastMessage = gameServer.getDraftLastMessage(draftID, playerId);
        if (lastMessage != null) {
            session.getBasicRemote().sendObject(lastMessage.toByteArray());
        }
    }

    private void processMessage(ClientGameMessage message) {
        if (message.getPayloadCase() == PICKCARDRESPONSE) {
            String pickedCardRaw = message.getPickCardResponse().getPickedCard();
            String decisionIdRaw = message.getPickCardResponse().getDecisionId();
            if (pickedCardRaw.isEmpty() || decisionIdRaw.isEmpty()) {
                return;
            }
            try {
                gameServer.draftPick(draftID, playerId, fromString(pickedCardRaw), fromString(decisionIdRaw));
            } catch (IllegalArgumentException ignored) {
                // Reject malformed card or decision UUIDs cleanly.
            }
        } else {
            LOG.warning(() -> "Unexpected draft message draftId=" + draftID + " playerId=" + playerId
                    + " payload=" + message.getPayloadCase());
        }
    }
}
