package com.visitor.server;

import com.visitor.persistence.PlayerRankRecord;

import java.util.UUID;

public class QueuePlayer {
    public String username;
    public String[] decklist;
    public String[] sideboard;
    public UUID sessionId;
    public int mmr;
    public long enqueuedAtEpochMs;

    public QueuePlayer(String username, String[] decklist) {
        this(username, decklist, new String[0], null, PlayerRankRecord.DEFAULT_RATING, System.currentTimeMillis());
    }

    public QueuePlayer(String username, String[] decklist, UUID sessionId) {
        this(username, decklist, new String[0], sessionId, PlayerRankRecord.DEFAULT_RATING, System.currentTimeMillis());
    }

    public QueuePlayer(String username, String[] decklist, UUID sessionId, int mmr, long enqueuedAtEpochMs) {
        this(username, decklist, new String[0], sessionId, mmr, enqueuedAtEpochMs);
    }

    public QueuePlayer(String username, String[] decklist, String[] sideboard, UUID sessionId, int mmr, long enqueuedAtEpochMs) {
        this.username = username;
        this.decklist = decklist;
        this.sideboard = sideboard == null ? new String[0] : sideboard;
        this.sessionId = sessionId;
        this.mmr = Math.max(PlayerRankRecord.RATING_FLOOR, mmr);
        this.enqueuedAtEpochMs = enqueuedAtEpochMs;
    }

    public boolean isSamePlayer(UUID otherSessionId, String otherUsername) {
        if (this.sessionId != null && otherSessionId != null) {
            return this.sessionId.equals(otherSessionId);
        }
        return this.sessionId == null && otherSessionId == null
                && this.username != null && this.username.equals(otherUsername);
    }

    public boolean isSamePlayer(QueuePlayer other) {
        if (other == null) return false;
        return isSamePlayer(other.sessionId, other.username);
    }
}
