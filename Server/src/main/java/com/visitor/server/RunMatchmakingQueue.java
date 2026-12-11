package com.visitor.server;

import com.visitor.persistence.TournamentRunRecord;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Deterministic expanding-window record-based matchmaker for 7-Win / 3-Loss Tournament Runs
 * ({@code OMEN-RUNS-001}).
 *
 * <p>Matches active runs strictly within the same {@link TournamentRunRecord.Format}
 * (Constructed Run vs Constructed Run, Draft Run vs Draft Run), prioritizing identical or
 * near-identical {@code (wins - losses)} record differential, breaking ties by exact win/loss
 * proximity and longest wait time, and widening smoothly over wait time so low-population queues
 * still pair promptly.
 */
public final class RunMatchmakingQueue {
    /** Widens allowed {@code |(W_a - L_a) - (W_b - L_b)|} by +1 every 15 seconds waited. */
    public static final long EXPANSION_INTERVAL_MS = 15_000L;
    /** After 120 seconds waiting, any two runs of the same format become compatible. */
    public static final long UNBOUNDED_WAIT_MS = 120_000L;

    public static final class RunQueueEntry {
        public final UUID sessionId;
        public final String username;
        public final UUID runId;
        public final TournamentRunRecord.Format format;
        public final int wins;
        public final int losses;
        public final String[] decklist;
        public final long enqueuedAtEpochMs;

        public RunQueueEntry(UUID sessionId,
                             String username,
                             UUID runId,
                             TournamentRunRecord.Format format,
                             int wins,
                             int losses,
                             String[] decklist,
                             long enqueuedAtEpochMs) {
            this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
            this.username = username == null ? "" : username;
            this.runId = Objects.requireNonNull(runId, "runId");
            this.format = Objects.requireNonNull(format, "format");
            this.wins = wins;
            this.losses = losses;
            this.decklist = decklist == null ? new String[0] : Arrays.copyOf(decklist, decklist.length);
            this.enqueuedAtEpochMs = enqueuedAtEpochMs;
        }

        public int recordDifferential() {
            return wins - losses;
        }

        public boolean isSamePlayerOrRun(RunQueueEntry other) {
            if (other == null) return false;
            return sessionId.equals(other.sessionId) || runId.equals(other.runId);
        }
    }

    public static final class MatchedRunPair {
        public final RunQueueEntry first;
        public final RunQueueEntry second;

        public MatchedRunPair(RunQueueEntry first, RunQueueEntry second) {
            this.first = first;
            this.second = second;
        }
    }

    private final TournamentRunRecord.Format format;
    private final List<RunQueueEntry> waiting = new ArrayList<>();
    private LongSupplier clockMillis;

    public RunMatchmakingQueue(TournamentRunRecord.Format format, LongSupplier clockMillis) {
        this.format = Objects.requireNonNull(format, "format");
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    public void setClockMillis(LongSupplier clockMillis) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    public TournamentRunRecord.Format getFormat() {
        return format;
    }

    public int size() {
        return waiting.size();
    }

    public void clear() {
        waiting.clear();
    }

    public boolean containsSession(UUID sessionId) {
        if (sessionId == null) return false;
        for (RunQueueEntry entry : waiting) {
            if (sessionId.equals(entry.sessionId)) {
                return true;
            }
        }
        return false;
    }

    public boolean containsRun(UUID runId) {
        if (runId == null) return false;
        for (RunQueueEntry entry : waiting) {
            if (runId.equals(entry.runId)) {
                return true;
            }
        }
        return false;
    }

    public boolean removeBySession(UUID sessionId) {
        if (sessionId == null) return false;
        return waiting.removeIf(e -> sessionId.equals(e.sessionId));
    }

    public boolean removeByRun(UUID runId) {
        if (runId == null) return false;
        return waiting.removeIf(e -> runId.equals(e.runId));
    }

    /** Allowed {@code |(W_a - L_a) - (W_b - L_b)|} differential window after waiting {@code waitMillis}. */
    public static int allowedDifferentialWindow(long waitMillis) {
        long clamped = Math.max(0L, waitMillis);
        if (clamped >= UNBOUNDED_WAIT_MS) {
            return Integer.MAX_VALUE;
        }
        long steps = clamped / EXPANSION_INTERVAL_MS;
        return steps >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) steps;
    }

    public static boolean areCompatible(RunQueueEntry a, RunQueueEntry b, long nowEpochMs) {
        if (a == null || b == null || a.format != b.format || a.isSamePlayerOrRun(b)) {
            return false;
        }
        int diff = Math.abs(a.recordDifferential() - b.recordDifferential());
        int windowA = allowedDifferentialWindow(nowEpochMs - a.enqueuedAtEpochMs);
        int windowB = allowedDifferentialWindow(nowEpochMs - b.enqueuedAtEpochMs);
        int effectiveWindow = Math.max(windowA, windowB);
        return diff <= effectiveWindow;
    }

    private static int exactRecordDistance(RunQueueEntry a, RunQueueEntry b) {
        return Math.abs(a.wins - b.wins) + Math.abs(a.losses - b.losses);
    }

    /**
     * Enqueues a run match request if not already queued, and immediately attempts to pair it with
     * the closest-record compatible waiting opponent of the same format.
     */
    public MatchedRunPair enqueueAndTryMatch(RunQueueEntry incoming) {
        if (incoming == null) {
            return null;
        }
        if (incoming.format != this.format) {
            throw new IllegalArgumentException("Run queue format mismatch: expected " + format + ", got " + incoming.format);
        }
        if (containsSession(incoming.sessionId) || containsRun(incoming.runId)) {
            return null;
        }
        long now = clockMillis.getAsLong();
        int bestIndex = -1;
        int bestDiff = Integer.MAX_VALUE;
        int bestExactDist = Integer.MAX_VALUE;
        long bestEnqueuedAt = Long.MAX_VALUE;

        for (int i = 0; i < waiting.size(); i++) {
            RunQueueEntry candidate = waiting.get(i);
            if (!areCompatible(candidate, incoming, now)) {
                continue;
            }
            int diff = Math.abs(candidate.recordDifferential() - incoming.recordDifferential());
            int exactDist = exactRecordDistance(candidate, incoming);
            if (isBetterMatch(diff, exactDist, candidate.enqueuedAtEpochMs,
                    bestDiff, bestExactDist, bestEnqueuedAt)) {
                bestIndex = i;
                bestDiff = diff;
                bestExactDist = exactDist;
                bestEnqueuedAt = candidate.enqueuedAtEpochMs;
            }
        }

        if (bestIndex >= 0) {
            RunQueueEntry opponent = waiting.remove(bestIndex);
            return new MatchedRunPair(opponent, incoming);
        }

        waiting.add(incoming);
        return null;
    }

    /** Sweeps waiting entries at the current clock time and greedily pairs the closest compatible runs. */
    public List<MatchedRunPair> matchWaitingRuns() {
        List<MatchedRunPair> pairs = new ArrayList<>();
        long now = clockMillis.getAsLong();
        while (waiting.size() >= 2) {
            int bestI = -1;
            int bestJ = -1;
            int bestDiff = Integer.MAX_VALUE;
            int bestExactDist = Integer.MAX_VALUE;
            long bestOldest = Long.MAX_VALUE;

            for (int i = 0; i < waiting.size(); i++) {
                RunQueueEntry a = waiting.get(i);
                for (int j = i + 1; j < waiting.size(); j++) {
                    RunQueueEntry b = waiting.get(j);
                    if (!areCompatible(a, b, now)) {
                        continue;
                    }
                    int diff = Math.abs(a.recordDifferential() - b.recordDifferential());
                    int exactDist = exactRecordDistance(a, b);
                    long oldest = Math.min(a.enqueuedAtEpochMs, b.enqueuedAtEpochMs);
                    if (isBetterMatch(diff, exactDist, oldest, bestDiff, bestExactDist, bestOldest)) {
                        bestI = i;
                        bestJ = j;
                        bestDiff = diff;
                        bestExactDist = exactDist;
                        bestOldest = oldest;
                    }
                }
            }

            if (bestI < 0) {
                break;
            }
            RunQueueEntry second = waiting.remove(bestJ);
            RunQueueEntry first = waiting.remove(bestI);
            pairs.add(new MatchedRunPair(first, second));
        }
        return pairs;
    }

    private static boolean isBetterMatch(int diff, int exactDist, long oldest,
                                         int bestDiff, int bestExactDist, long bestOldest) {
        if (diff != bestDiff) return diff < bestDiff;
        if (exactDist != bestExactDist) return exactDist < bestExactDist;
        return oldest < bestOldest;
    }
}
