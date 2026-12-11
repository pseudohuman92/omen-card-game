package com.visitor.game;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Serializes all mutations of one match on a dedicated owner thread. Normal actions are queued
 * behind the current action; control work can be serviced while that action awaits a player choice.
 * This lets socket responses unblock decisions without allowing a second game action to interleave.
 *
 * <p>Both action and control lanes enforce explicit bounded capacities (configurable via
 * {@code OMEN_MATCH_ACTION_QUEUE_CAPACITY} / {@code omen.match.actionQueueCapacity} and
 * {@code OMEN_MATCH_CONTROL_QUEUE_CAPACITY} / {@code omen.match.controlQueueCapacity}) with
 * deterministic {@link RejectedExecutionException} backpressure. Action floods cannot starve
 * control tasks because each lane has an independent budget.</p>
 */
public final class MatchExecutor implements AutoCloseable {
    public static final int DEFAULT_ACTION_QUEUE_CAPACITY = 256;
    public static final int DEFAULT_CONTROL_QUEUE_CAPACITY = 128;

    private final int actionQueueCapacity;
    private final int controlQueueCapacity;
    private final ThreadPoolExecutor worker;
    // The worker drains this lane itself inside await(); the executor also drains it when idle.
    private final BlockingQueue<Runnable> controls;
    private final AtomicInteger pendingActions = new AtomicInteger(0);
    private final AtomicLong rejectedActions = new AtomicLong(0);
    private final AtomicLong rejectedControls = new AtomicLong(0);
    private volatile Thread owner;
    private volatile CompletableFuture<?> waiting;

    public MatchExecutor(String name) {
        this(name, configuredActionQueueCapacity(), configuredControlQueueCapacity());
    }

    public MatchExecutor(String name, int actionQueueCapacity, int controlQueueCapacity) {
        if (actionQueueCapacity < 1) {
            throw new IllegalArgumentException("actionQueueCapacity must be >= 1");
        }
        if (controlQueueCapacity < 1) {
            throw new IllegalArgumentException("controlQueueCapacity must be >= 1");
        }
        this.actionQueueCapacity = actionQueueCapacity;
        this.controlQueueCapacity = controlQueueCapacity;
        this.controls = new ArrayBlockingQueue<>(controlQueueCapacity);
        int combinedCapacity = (int) Math.min(Integer.MAX_VALUE,
                (long) actionQueueCapacity + (long) controlQueueCapacity);
        this.worker = new ThreadPoolExecutor(
                1,
                1,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(combinedCapacity),
                task -> {
                    Thread thread = new Thread(task, "visitor-match-" + name);
                    thread.setDaemon(true);
                    owner = thread;
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy());
    }

    public static int configuredActionQueueCapacity() {
        return readPositiveInt("omen.match.actionQueueCapacity",
                "OMEN_MATCH_ACTION_QUEUE_CAPACITY", DEFAULT_ACTION_QUEUE_CAPACITY);
    }

    public static int configuredControlQueueCapacity() {
        return readPositiveInt("omen.match.controlQueueCapacity",
                "OMEN_MATCH_CONTROL_QUEUE_CAPACITY", DEFAULT_CONTROL_QUEUE_CAPACITY);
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
                // Fall through to default.
            }
        }
        return defaultValue;
    }

    public boolean isOwnerThread() {
        return Thread.currentThread() == owner;
    }

    public int getActionQueueCapacity() {
        return actionQueueCapacity;
    }

    public int getControlQueueCapacity() {
        return controlQueueCapacity;
    }

    public int getPendingActionCount() {
        return pendingActions.get();
    }

    public int getPendingControlCount() {
        return controls.size();
    }

    public long getRejectedActionCount() {
        return rejectedActions.get();
    }

    public long getRejectedControlCount() {
        return rejectedControls.get();
    }

    public boolean isShutdown() {
        return worker.isShutdown();
    }

    public boolean isTerminated() {
        return worker.isTerminated();
    }

    public CompletableFuture<Void> action(Runnable action) {
        CompletableFuture<Void> result = new CompletableFuture<>();
        if (worker.isShutdown()) {
            rejectedActions.incrementAndGet();
            result.completeExceptionally(new RejectedExecutionException("MatchExecutor is shut down"));
            return result;
        }
        if (pendingActions.incrementAndGet() > actionQueueCapacity) {
            pendingActions.decrementAndGet();
            rejectedActions.incrementAndGet();
            result.completeExceptionally(new RejectedExecutionException(
                    "Match action queue full (capacity=" + actionQueueCapacity + ")"));
            return result;
        }
        Runnable wrapped = wrap(action, result);
        try {
            worker.execute(() -> {
                try {
                    wrapped.run();
                } finally {
                    pendingActions.decrementAndGet();
                }
            });
        } catch (RejectedExecutionException e) {
            pendingActions.decrementAndGet();
            rejectedActions.incrementAndGet();
            result.completeExceptionally(e);
        }
        return result;
    }

    /** Responses, connections and termination may run while an action awaits a decision. */
    public CompletableFuture<Void> control(Runnable action) {
        CompletableFuture<Void> result = new CompletableFuture<>();
        Runnable task = wrap(action, result);
        if (isOwnerThread()) {
            task.run();
        } else {
            if (worker.isShutdown()) {
                rejectedControls.incrementAndGet();
                result.completeExceptionally(new RejectedExecutionException("MatchExecutor is shut down"));
                return result;
            }
            if (!controls.offer(task)) {
                rejectedControls.incrementAndGet();
                result.completeExceptionally(new RejectedExecutionException(
                        "Match control queue full (capacity=" + controlQueueCapacity + ")"));
                return result;
            }
            try {
                worker.execute(() -> {
                    if (controls.remove(task)) task.run();
                });
            } catch (RejectedExecutionException e) {
                if (controls.remove(task)) {
                    rejectedControls.incrementAndGet();
                    result.completeExceptionally(e);
                }
            }
        }
        return result;
    }

    private Runnable wrap(Runnable action, CompletableFuture<Void> result) {
        return () -> {
            try {
                action.run();
                result.complete(null);
            } catch (Throwable e) {
                result.completeExceptionally(e);
            }
        };
    }

    public <T> T await(CompletableFuture<T> decision) {
        if (!isOwnerThread()) {
            throw new IllegalStateException("Decisions must be awaited on the match worker");
        }
        waiting = decision;
        try {
            // Waiting on decision.join() directly would deadlock: the response is a control task
            // and must run on this same thread before it can complete the decision.
            while (!decision.isDone()) {
                Runnable task = controls.poll(100, TimeUnit.MILLISECONDS);
                if (task != null) {
                    task.run();
                }
            }
            return decision.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException("Match worker interrupted");
        } finally {
            waiting = null;
        }
    }

    @Override
    public void close() {
        CompletableFuture<?> decision = waiting;
        if (decision != null) {
            decision.cancel(false);
        }
        // Wake an await() poll loop immediately instead of waiting up to 100ms.
        controls.offer(() -> {});
        worker.shutdown();
    }

    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return worker.awaitTermination(timeout, unit);
    }
}
