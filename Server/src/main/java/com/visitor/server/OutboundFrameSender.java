package com.visitor.server;

import javax.websocket.CloseReason;
import javax.websocket.Session;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Bounded per-session FIFO outbound WebSocket frame sender.
 *
 * <p>Callers (including {@link com.visitor.game.MatchExecutor}) invoke {@link #enqueue(byte[])}
 * in non-blocking O(1) time. Actual {@code Session.getBasicRemote().sendBinary(...)} and keepalive
 * {@code sendPing(...)} writes are serialized one-at-a-time per session on a shared bounded daemon
 * dispatcher pool, guaranteeing:
 * <ul>
 *   <li>Strict FIFO outbound frame ordering per WebSocket connection.</li>
 *   <li>Slow-client isolation: a stalled consumer never blocks {@code MatchExecutor} or delays
 *       frames to a healthy opponent.</li>
 *   <li>Bounded memory per connection: overflow immediately closes the slow socket with
 *       {@link CloseReason.CloseCodes#TRY_AGAIN_LATER} (1013) so normal disconnect cleanup runs.</li>
 *   <li>Zero per-session threads: opening/closing sockets creates no dedicated threads.</li>
 * </ul>
 */
public final class OutboundFrameSender {
    private static final Logger LOG = Logger.getLogger(OutboundFrameSender.class.getName());

    public static final int DEFAULT_QUEUE_CAPACITY = 128;
    public static final long DEFAULT_MAX_QUEUED_BYTES = 4L * 1024L * 1024L;
    private static final byte[] PING_PAYLOAD = new byte[]{'o', 'm', 'e', 'n'};

    private static final AtomicInteger POOL_THREAD_SEQ = new AtomicInteger(1);

    private static final class QueuedFrame {
        final byte[] payload;
        final Runnable onSent;
        final boolean ping;

        QueuedFrame(byte[] payload, Runnable onSent, boolean ping) {
            this.payload = payload;
            this.onSent = onSent;
            this.ping = ping;
        }
    }

    private final Session session;
    private final Executor dispatcher;
    private final int maxFrames;
    private final long maxBytes;
    private final String contextLabel;

    private final Object lock = new Object();
    private final ArrayDeque<QueuedFrame> queue = new ArrayDeque<>();
    private long queuedBytes = 0L;
    private boolean draining = false;
    private boolean closed = false;
    private boolean pingQueued = false;
    private volatile ScheduledFuture<?> keepaliveFuture;

    private final AtomicLong enqueuedFrames = new AtomicLong(0L);
    private final AtomicLong sentFrames = new AtomicLong(0L);
    private final AtomicLong sentPings = new AtomicLong(0L);
    private final AtomicLong overflowDisconnects = new AtomicLong(0L);
    private final AtomicLong sendFailures = new AtomicLong(0L);

    public OutboundFrameSender(Session session, Executor dispatcher, String contextLabel) {
        this(session, dispatcher, configuredQueueCapacity(), configuredMaxQueuedBytes(), contextLabel);
    }

    public OutboundFrameSender(Session session, Executor dispatcher, int maxFrames, long maxBytes, String contextLabel) {
        this.session = Objects.requireNonNull(session, "session");
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        if (maxFrames < 1) {
            throw new IllegalArgumentException("maxFrames must be >= 1");
        }
        if (maxBytes < 1L) {
            throw new IllegalArgumentException("maxBytes must be >= 1");
        }
        this.maxFrames = maxFrames;
        this.maxBytes = maxBytes;
        this.contextLabel = contextLabel == null ? "ws" : contextLabel;
    }

    /** Creates a bounded daemon dispatcher pool whose idle threads time out cleanly. */
    public static ThreadPoolExecutor createDispatcherPool(String namePrefix) {
        int threads = configuredDispatcherThreads();
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                threads,
                threads,
                5L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                r -> {
                    Thread t = new Thread(r, namePrefix + "-" + POOL_THREAD_SEQ.getAndIncrement());
                    t.setDaemon(true);
                    return t;
                });
        pool.allowCoreThreadTimeOut(true);
        return pool;
    }

    public static int configuredQueueCapacity() {
        return readPositiveInt("omen.outbound.queueCapacity",
                "OMEN_OUTBOUND_QUEUE_CAPACITY", DEFAULT_QUEUE_CAPACITY);
    }

    public static long configuredMaxQueuedBytes() {
        return readPositiveLong("omen.outbound.maxBytesPerSession",
                "OMEN_OUTBOUND_MAX_BYTES_PER_SESSION", DEFAULT_MAX_QUEUED_BYTES);
    }

    public static int configuredDispatcherThreads() {
        int defaultThreads = Math.max(4, Math.min(32, Runtime.getRuntime().availableProcessors() * 2));
        return Math.max(2, readPositiveInt("omen.outbound.dispatcherThreads",
                "OMEN_OUTBOUND_DISPATCHER_THREADS", defaultThreads));
    }

    private static int readPositiveInt(String sysProp, String envVar, int defaultValue) {
        String raw = System.getProperty(sysProp);
        if (raw == null || raw.trim().isEmpty()) {
            raw = System.getenv(envVar);
        }
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                int parsed = Integer.parseInt(raw.trim());
                if (parsed >= 1) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Fall back to default.
            }
        }
        return defaultValue;
    }

    private static long readPositiveLong(String sysProp, String envVar, long defaultValue) {
        String raw = System.getProperty(sysProp);
        if (raw == null || raw.trim().isEmpty()) {
            raw = System.getenv(envVar);
        }
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                long parsed = Long.parseLong(raw.trim());
                if (parsed >= 1L) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Fall back to default.
            }
        }
        return defaultValue;
    }

    public Session getSession() {
        return session;
    }

    public int getMaxFrames() {
        return maxFrames;
    }

    public long getMaxBytes() {
        return maxBytes;
    }

    public int getQueuedFrameCount() {
        synchronized (lock) {
            return queue.size();
        }
    }

    public long getQueuedBytes() {
        synchronized (lock) {
            return queuedBytes;
        }
    }

    public long getEnqueuedFrameCount() {
        return enqueuedFrames.get();
    }

    public long getSentFrameCount() {
        return sentFrames.get();
    }

    public long getSentPingCount() {
        return sentPings.get();
    }

    public boolean isKeepaliveActive() {
        ScheduledFuture<?> f = keepaliveFuture;
        return f != null && !f.isCancelled() && !f.isDone();
    }

    public long getOverflowDisconnectCount() {
        return overflowDisconnects.get();
    }

    public long getSendFailureCount() {
        return sendFailures.get();
    }

    public boolean isClosed() {
        synchronized (lock) {
            return closed;
        }
    }

    /**
     * Starts periodic WebSocket Ping keepalive frames on this sender's serialized drain queue.
     * Passing {@code intervalMillis <= 0} or a {@code null} scheduler disables keepalive.
     */
    public void startKeepalive(ScheduledExecutorService scheduler, long intervalMillis) {
        ScheduledFuture<?> previous = keepaliveFuture;
        keepaliveFuture = null;
        if (previous != null) {
            previous.cancel(false);
        }
        if (scheduler == null || intervalMillis <= 0L) {
            return;
        }
        synchronized (lock) {
            if (closed || !session.isOpen()) {
                return;
            }
        }
        try {
            ScheduledFuture<?> future = scheduler.scheduleWithFixedDelay(
                    this::onKeepaliveTick,
                    intervalMillis,
                    intervalMillis,
                    TimeUnit.MILLISECONDS);
            keepaliveFuture = future;
            if (isClosed() || !session.isOpen()) {
                future.cancel(false);
                if (keepaliveFuture == future) {
                    keepaliveFuture = null;
                }
            }
        } catch (RejectedExecutionException ignored) {
            // Scheduler shutting down.
        }
    }

    private void onKeepaliveTick() {
        if (isClosed() || !session.isOpen()) {
            ScheduledFuture<?> f = keepaliveFuture;
            keepaliveFuture = null;
            if (f != null) {
                f.cancel(false);
            }
            return;
        }
        enqueuePing();
    }

    /** Enqueues a coalesced WebSocket Ping control frame on the serialized per-session drain loop. */
    public boolean enqueuePing() {
        boolean scheduleDrain = false;
        synchronized (lock) {
            if (closed || !session.isOpen() || pingQueued) {
                return false;
            }
            pingQueued = true;
            queue.addLast(new QueuedFrame(PING_PAYLOAD, null, true));
            if (!draining) {
                draining = true;
                scheduleDrain = true;
            }
        }
        if (scheduleDrain) {
            try {
                dispatcher.execute(this::drainLoop);
            } catch (RejectedExecutionException e) {
                dispose();
                return false;
            }
        }
        return true;
    }

    /** Non-blocking O(1) enqueue safe to call from {@code MatchExecutor}. */
    public boolean enqueue(byte[] payload) {
        return enqueue(payload, null);
    }

    /** Non-blocking O(1) enqueue with an optional callback invoked after the frame is written. */
    public boolean enqueue(byte[] payload, Runnable onSent) {
        if (payload == null) {
            return false;
        }
        boolean scheduleDrain = false;
        boolean overflowed = false;
        synchronized (lock) {
            if (closed || !session.isOpen()) {
                return false;
            }
            if (queue.size() >= maxFrames || (!queue.isEmpty() && queuedBytes + payload.length > maxBytes)) {
                closed = true;
                queue.clear();
                queuedBytes = 0L;
                pingQueued = false;
                overflowed = true;
            } else {
                queue.addLast(new QueuedFrame(payload, onSent, false));
                queuedBytes += payload.length;
                enqueuedFrames.incrementAndGet();
                if (!draining) {
                    draining = true;
                    scheduleDrain = true;
                }
            }
        }

        if (overflowed) {
            overflowDisconnects.incrementAndGet();
            LOG.warning(() -> "Outbound queue overflow; disconnecting slow consumer (" + contextLabel
                    + ", maxFrames=" + maxFrames + ", maxBytes=" + maxBytes + ")");
            cancelKeepalive();
            EndpointSecuritySupport.closeWithReason(
                    session,
                    CloseReason.CloseCodes.TRY_AGAIN_LATER,
                    "Slow consumer outbound queue overflow");
            return false;
        }

        if (scheduleDrain) {
            try {
                dispatcher.execute(this::drainLoop);
            } catch (RejectedExecutionException e) {
                dispose();
                EndpointSecuritySupport.closeWithReason(
                        session,
                        CloseReason.CloseCodes.GOING_AWAY,
                        "Server shutting down");
                return false;
            }
        }
        return true;
    }

    private void drainLoop() {
        while (true) {
            QueuedFrame frame;
            synchronized (lock) {
                if (closed) {
                    queue.clear();
                    queuedBytes = 0L;
                    pingQueued = false;
                    draining = false;
                    return;
                }
                frame = queue.pollFirst();
                if (frame == null) {
                    draining = false;
                    return;
                }
                if (frame.ping) {
                    pingQueued = false;
                } else {
                    queuedBytes -= frame.payload.length;
                }
            }

            if (!session.isOpen()) {
                dispose();
                return;
            }

            try {
                if (frame.ping) {
                    session.getBasicRemote().sendPing(ByteBuffer.wrap(frame.payload));
                    sentPings.incrementAndGet();
                } else {
                    session.getBasicRemote().sendBinary(ByteBuffer.wrap(frame.payload));
                    sentFrames.incrementAndGet();
                    if (frame.onSent != null) {
                        frame.onSent.run();
                    }
                }
            } catch (UnsupportedOperationException e) {
                if (frame.ping) {
                    // Minimal test stub RemoteEndpoint without sendPing support: disable keepalive cleanly.
                    cancelKeepalive();
                } else {
                    sendFailures.incrementAndGet();
                    LOG.log(Level.FINE, "Outbound WebSocket send failed (" + contextLabel + "); closing session", e);
                    closeWithReason(CloseReason.CloseCodes.TRY_AGAIN_LATER, "Outbound send failed");
                    return;
                }
            } catch (IOException | RuntimeException e) {
                sendFailures.incrementAndGet();
                LOG.log(Level.FINE, "Outbound WebSocket send failed (" + contextLabel + "); closing session", e);
                closeWithReason(CloseReason.CloseCodes.TRY_AGAIN_LATER, "Outbound send failed");
                return;
            }
        }
    }

    private void cancelKeepalive() {
        ScheduledFuture<?> f = keepaliveFuture;
        keepaliveFuture = null;
        if (f != null) {
            f.cancel(false);
        }
    }

    /** Marks the sender closed, cancels keepalive, and drops any unsent frames without closing the underlying socket. */
    public void dispose() {
        cancelKeepalive();
        synchronized (lock) {
            closed = true;
            queue.clear();
            queuedBytes = 0L;
            pingQueued = false;
        }
    }

    /** Drops unsent frames and closes the underlying WebSocket session immediately. */
    public void closeWithReason(CloseReason.CloseCode code, String reason) {
        dispose();
        if (code != null) {
            EndpointSecuritySupport.closeWithReason(session, code, reason);
        } else {
            closeNormally();
        }
    }

    /** Drops unsent frames and closes the underlying WebSocket session with a {@link CloseReason}. */
    public void closeWithReason(CloseReason reason) {
        dispose();
        if (reason != null) {
            EndpointSecuritySupport.closeWithReason(session, reason.getCloseCode(), reason.getReasonPhrase());
        } else {
            closeNormally();
        }
    }

    private void closeNormally() {
        try {
            if (session.isOpen()) {
                session.close();
            }
        } catch (IOException e) {
            LOG.log(Level.FINE, "Could not close WebSocket session cleanly (" + contextLabel + ")", e);
        }
    }
}
