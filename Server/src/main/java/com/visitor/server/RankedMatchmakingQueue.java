package com.visitor.server;

import com.visitor.helpers.Arraylist;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Deterministic expanding-window skill-based matchmaker.
 *
 * <p>Starts with a tight {@code ±100} MMR window, widens by {@code +50} MMR every {@code 10s}
 * of wait time, and becomes unbounded after {@code 180s} so low-population queues still pair.
 * Always picks the closest-MMR compatible opponent first (ties broken by longest wait time),
 * prevents duplicate queue entries, and never pairs a player with themselves.
 */
public final class RankedMatchmakingQueue {
    public static final int INITIAL_WINDOW_MMR = 100;
    public static final int EXPANSION_STEP_MMR = 50;
    public static final long EXPANSION_INTERVAL_MS = 10_000L;
    public static final long UNBOUNDED_WAIT_MS = 180_000L;

    public static final class MatchedPair {
        public final QueuePlayer first;
        public final QueuePlayer second;

        public MatchedPair(QueuePlayer first, QueuePlayer second) {
            this.first = first;
            this.second = second;
        }
    }

    private final Arraylist<QueuePlayer> backingQueue;
    private LongSupplier clockMillis;

    public RankedMatchmakingQueue(Arraylist<QueuePlayer> backingQueue, LongSupplier clockMillis) {
        this.backingQueue = backingQueue;
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    public void setClockMillis(LongSupplier clockMillis) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    public static int allowedWindowMmr(long waitMillis) {
        long clamped = Math.max(0L, waitMillis);
        if (clamped >= UNBOUNDED_WAIT_MS) {
            return Integer.MAX_VALUE;
        }
        long steps = clamped / EXPANSION_INTERVAL_MS;
        long window = (long) INITIAL_WINDOW_MMR + steps * (long) EXPANSION_STEP_MMR;
        return window >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) window;
    }

    public static boolean areCompatible(QueuePlayer a, QueuePlayer b, long nowEpochMs) {
        if (a == null || b == null || a.isSamePlayer(b)) {
            return false;
        }
        if (com.visitor.game.CardFormatRules.normalize(a.cardFormat)
                != com.visitor.game.CardFormatRules.normalize(b.cardFormat)) {
            return false;
        }
        int diff = Math.abs(a.mmr - b.mmr);
        int windowA = allowedWindowMmr(nowEpochMs - a.enqueuedAtEpochMs);
        int windowB = allowedWindowMmr(nowEpochMs - b.enqueuedAtEpochMs);
        int effectiveWindow = Math.max(windowA, windowB);
        return diff <= effectiveWindow;
    }

    public boolean containsPlayer(UUID sessionId, String username) {
        for (int i = 0; i < backingQueue.size(); i++) {
            if (backingQueue.get(i).isSamePlayer(sessionId, username)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Enqueues a player if not already queued, and immediately attempts to pair them with the
     * closest compatible waiting opponent.
     *
     * @return the matched pair if a compatible opponent was found, or {@code null} if queued/duplicate.
     */
    public MatchedPair enqueueAndTryMatch(QueuePlayer incoming) {
        if (incoming == null) {
            return null;
        }
        if (containsPlayer(incoming.sessionId, incoming.username)) {
            return null;
        }
        long now = clockMillis.getAsLong();
        int bestIndex = -1;
        int bestDiff = Integer.MAX_VALUE;
        long bestEnqueuedAt = Long.MAX_VALUE;

        for (int i = 0; i < backingQueue.size(); i++) {
            QueuePlayer candidate = backingQueue.get(i);
            if (!areCompatible(candidate, incoming, now)) {
                continue;
            }
            int diff = Math.abs(candidate.mmr - incoming.mmr);
            if (diff < bestDiff
                    || (diff == bestDiff && candidate.enqueuedAtEpochMs < bestEnqueuedAt)) {
                bestIndex = i;
                bestDiff = diff;
                bestEnqueuedAt = candidate.enqueuedAtEpochMs;
            }
        }

        if (bestIndex >= 0) {
            QueuePlayer waiting = backingQueue.remove(bestIndex);
            return new MatchedPair(waiting, incoming);
        }

        backingQueue.add(incoming);
        return null;
    }

    /**
     * Sweeps the queue at the current clock time and greedily pairs the closest-MMR compatible
     * waiting players (breaking ties by earliest enqueue timestamp).
     */
    public List<MatchedPair> matchWaitingPlayers() {
        List<MatchedPair> pairs = new ArrayList<>();
        long now = clockMillis.getAsLong();
        while (backingQueue.size() >= 2) {
            int bestI = -1;
            int bestJ = -1;
            int bestDiff = Integer.MAX_VALUE;
            long bestOldest = Long.MAX_VALUE;

            for (int i = 0; i < backingQueue.size(); i++) {
                QueuePlayer a = backingQueue.get(i);
                for (int j = i + 1; j < backingQueue.size(); j++) {
                    QueuePlayer b = backingQueue.get(j);
                    if (!areCompatible(a, b, now)) {
                        continue;
                    }
                    int diff = Math.abs(a.mmr - b.mmr);
                    long oldest = Math.min(a.enqueuedAtEpochMs, b.enqueuedAtEpochMs);
                    if (diff < bestDiff
                            || (diff == bestDiff && oldest < bestOldest)) {
                        bestI = i;
                        bestJ = j;
                        bestDiff = diff;
                        bestOldest = oldest;
                    }
                }
            }

            if (bestI < 0) {
                break;
            }
            // Remove higher index first to preserve lower index.
            QueuePlayer second = backingQueue.remove(bestJ);
            QueuePlayer first = backingQueue.remove(bestI);
            pairs.add(new MatchedPair(first, second));
        }
        return pairs;
    }
}
