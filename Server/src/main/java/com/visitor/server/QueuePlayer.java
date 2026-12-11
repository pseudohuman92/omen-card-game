package com.visitor.server;

import java.util.UUID;

public class QueuePlayer {
    public String username;
    public String[] decklist;
    public UUID sessionId;

    public QueuePlayer(String username, String[] decklist) {
        this(username, decklist, null);
    }

    public QueuePlayer(String username, String[] decklist, UUID sessionId) {
        this.username = username;
        this.decklist = decklist;
        this.sessionId = sessionId;
    }
}
