package com.visitor.server;

import com.visitor.protocol.ServerGameMessages;

import javax.websocket.EncodeException;
import java.io.IOException;
import java.util.UUID;

public interface GameEndpointInterface {

    void send(ServerGameMessages.ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException;

    void close();

    /** Synchronous socket close used during server shutdown without post-GameEnd delay. */
    default void closeImmediately() {
        close();
    }

    /** Close a superseded socket when an authenticated reconnect takes over the seat (code 4001). */
    default void closeReplaced() {
        closeImmediately();
    }

    /** Close an unauthorized or policy-violating socket immediately with code 1008. */
    default void closeUnauthorized() {
        closeImmediately();
    }

    void resendLastMessage(UUID targetId) throws IOException, EncodeException;

}
