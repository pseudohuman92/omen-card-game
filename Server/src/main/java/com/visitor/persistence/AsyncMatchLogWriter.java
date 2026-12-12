package com.visitor.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Bounded, non-blocking asynchronous match-log writer ({@code D4 Option A}).
 *
 * <p>Match teardown on {@code MatchExecutor} enqueues a {@link PendingMatchWrite} in O(1) time
 * without touching network I/O or disk compression. A dedicated daemon worker thread compresses
 * replays, writes summaries/replays to {@link MatchLogRepository}, and updates human player
 * win/loss stats via {@link ProfileRepository}. {@link #shutdownAndFlush(long)} drains all queued
 * writes within the remaining {@code SIGTERM} shutdown budget.
 */
public final class AsyncMatchLogWriter {
    private static final Logger LOG = Logger.getLogger(AsyncMatchLogWriter.class.getName());

    public static final class PendingMatchWrite {
        public final MatchSummaryRecord summary;
        public final Path replayFile;
        public final byte[] rawReplayBytes;
        public final long replayExpiresAtEpochSec;
        public final Map<UUID, Boolean> humanOutcomes;
        public final Map<UUID, java.util.List<String>> humanFactions;
        public final boolean deleteReplayFileAfterPersist;

        public PendingMatchWrite(MatchSummaryRecord summary,
                                 Path replayFile,
                                 byte[] rawReplayBytes,
                                 long replayExpiresAtEpochSec,
                                 Map<UUID, Boolean> humanOutcomes) {
            this(summary, replayFile, rawReplayBytes, replayExpiresAtEpochSec,
                    humanOutcomes, Collections.emptyMap(), false);
        }

        public PendingMatchWrite(MatchSummaryRecord summary,
                                 Path replayFile,
                                 byte[] rawReplayBytes,
                                 long replayExpiresAtEpochSec,
                                 Map<UUID, Boolean> humanOutcomes,
                                 Map<UUID, java.util.List<String>> humanFactions,
                                 boolean deleteReplayFileAfterPersist) {
            this.summary = Objects.requireNonNull(summary, "summary");
            this.replayFile = replayFile;
            this.rawReplayBytes = rawReplayBytes;
            this.replayExpiresAtEpochSec = replayExpiresAtEpochSec;
            this.humanOutcomes = humanOutcomes == null || humanOutcomes.isEmpty()
                    ? Collections.emptyMap()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(humanOutcomes));
            if (humanFactions == null || humanFactions.isEmpty()) {
                this.humanFactions = Collections.emptyMap();
            } else {
                Map<UUID, java.util.List<String>> copy = new LinkedHashMap<>();
                for (Map.Entry<UUID, java.util.List<String>> e : humanFactions.entrySet()) {
                    if (e.getKey() != null && e.getValue() != null && !e.getValue().isEmpty()) {
                        copy.put(e.getKey(), Collections.unmodifiableList(new java.util.ArrayList<>(e.getValue())));
                    }
                }
                this.humanFactions = copy.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(copy);
            }
            this.deleteReplayFileAfterPersist = deleteReplayFileAfterPersist;
        }
    }

    public static final class FlushReport {
        public final int flushedCount;
        public final int pendingCount;
        public final int droppedCount;
        public final int failedCount;
        public final boolean completedCleanly;

        public FlushReport(int flushedCount, int pendingCount, int droppedCount,
                           int failedCount, boolean completedCleanly) {
            this.flushedCount = flushedCount;
            this.pendingCount = pendingCount;
            this.droppedCount = droppedCount;
            this.failedCount = failedCount;
            this.completedCleanly = completedCleanly;
        }

        @Override
        public String toString() {
            return "flushedMatchLogs=" + flushedCount
                    + " pendingMatchLogs=" + pendingCount
                    + " droppedMatchLogs=" + droppedCount
                    + " failedMatchLogs=" + failedCount
                    + " matchLogDrainClean=" + completedCleanly;
        }
    }

    private final MatchLogRepository matchLogRepository;
    private final ProfileRepository profileRepository;
    private final BlockingQueue<PendingMatchWrite> queue;
    private final AtomicBoolean accepting = new AtomicBoolean(true);
    private final AtomicBoolean workerStarted = new AtomicBoolean(false);
    private final AtomicInteger flushedCount = new AtomicInteger(0);
    private final AtomicInteger droppedCount = new AtomicInteger(0);
    private final AtomicInteger failedCount = new AtomicInteger(0);
    private final Thread workerThread;

    public AsyncMatchLogWriter(MatchLogRepository matchLogRepository,
                               ProfileRepository profileRepository,
                               int queueCapacity) {
        this.matchLogRepository = Objects.requireNonNull(matchLogRepository, "matchLogRepository");
        this.profileRepository = Objects.requireNonNull(profileRepository, "profileRepository");
        this.queue = new LinkedBlockingQueue<>(Math.max(1, queueCapacity));
        this.workerThread = new Thread(this::runLoop, "omen-db-match-writer");
        this.workerThread.setDaemon(true);
    }

    public void start() {
        if (workerStarted.compareAndSet(false, true)) {
            workerThread.start();
        }
    }

    /** Non-blocking O(1) enqueue safe to call from {@code MatchExecutor}. */
    public boolean enqueue(PendingMatchWrite write) {
        if (write == null || !accepting.get()) {
            droppedCount.incrementAndGet();
            return false;
        }
        start();
        boolean offered = queue.offer(write);
        if (!offered) {
            droppedCount.incrementAndGet();
            LOG.warning(() -> "AsyncMatchLogWriter queue full; dropping matchId=" + write.summary.matchId);
        }
        return offered;
    }

    public int pendingCount() {
        return queue.size();
    }

    public int flushedCount() {
        return flushedCount.get();
    }

    public int droppedCount() {
        return droppedCount.get();
    }

    public int failedCount() {
        return failedCount.get();
    }

    /**
     * Stops accepting new writes and waits up to {@code timeoutNanos} for the worker thread to
     * drain all previously enqueued match summaries and replays.
     */
    public FlushReport shutdownAndFlush(long timeoutNanos) {
        accepting.set(false);
        long clampedTimeoutNanos = Math.max(1L, timeoutNanos);
        boolean clean = true;
        if (workerStarted.get()) {
            long deadlineNanos = System.nanoTime() + clampedTimeoutNanos;
            while (workerThread.isAlive()) {
                long remainingNanos = deadlineNanos - System.nanoTime();
                if (remainingNanos <= 0L) {
                    clean = false;
                    workerThread.interrupt();
                    break;
                }
                long waitMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(remainingNanos));
                try {
                    workerThread.join(Math.min(waitMs, 50L));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    clean = false;
                    break;
                }
            }
        }
        return new FlushReport(
                flushedCount.get(),
                queue.size(),
                droppedCount.get(),
                failedCount.get(),
                clean && queue.isEmpty());
    }

    private void runLoop() {
        while (accepting.get() || !queue.isEmpty()) {
            PendingMatchWrite item;
            try {
                item = queue.poll(50L, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                if (!accepting.get()) {
                    break;
                }
                continue;
            }
            if (item == null) {
                continue;
            }
            processOne(item);
        }
    }

    private void processOne(PendingMatchWrite item) {
        try {
            MatchSummaryRecord summaryToSave = item.summary;
            byte[] rawBytes = resolveReplayBytes(item);
            if (rawBytes != null && rawBytes.length > 0) {
                byte[] gzipped = ReplayCodec.gzip(rawBytes);
                String pointer = matchLogRepository.saveReplay(
                        item.summary.matchId, gzipped, item.replayExpiresAtEpochSec);
                if (pointer != null) {
                    summaryToSave = summaryToSave.withReplayPointer(pointer);
                }
            }
            matchLogRepository.saveMatchSummary(summaryToSave);
            for (Map.Entry<UUID, Boolean> outcome : item.humanOutcomes.entrySet()) {
                if (outcome.getKey() != null && outcome.getValue() != null) {
                    java.util.List<String> factions = item.humanFactions.getOrDefault(
                            outcome.getKey(), Collections.emptyList());
                    profileRepository.recordMatchOutcome(
                            outcome.getKey(), outcome.getValue(), factions, item.summary.endedAtEpochMs);
                }
            }
            if (item.deleteReplayFileAfterPersist && item.replayFile != null) {
                try {
                    Files.deleteIfExists(item.replayFile);
                } catch (IOException deleteEx) {
                    LOG.log(Level.FINE, "Could not delete persisted replay file " + item.replayFile, deleteEx);
                }
            }
            flushedCount.incrementAndGet();
        } catch (RuntimeException | IOException e) {
            failedCount.incrementAndGet();
            LOG.log(Level.WARNING, "Failed to persist match log matchId=" + item.summary.matchId, e);
        }
    }

    private byte[] resolveReplayBytes(PendingMatchWrite item) throws IOException {
        if (item.rawReplayBytes != null && item.rawReplayBytes.length > 0) {
            return item.rawReplayBytes;
        }
        if (item.replayFile != null && Files.isRegularFile(item.replayFile)) {
            return Files.readAllBytes(item.replayFile);
        }
        return null;
    }
}
