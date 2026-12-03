package com.visitor.game;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Serializes all mutations of one match on a dedicated owner thread. Normal actions are queued
 * behind the current action; control work can be serviced while that action awaits a player choice.
 * This lets socket responses unblock decisions without allowing a second game action to interleave.
 */
public final class MatchExecutor implements AutoCloseable {
    private final ExecutorService worker;
    // The worker drains this lane itself inside await(); the executor also drains it when idle.
    private final BlockingQueue<Runnable> controls = new LinkedBlockingQueue<>();
    private volatile Thread owner;
    private volatile CompletableFuture<?> waiting;

    public MatchExecutor(String name) {
        worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "visitor-match-" + name);
            thread.setDaemon(true);
            owner = thread;
            return thread;
        });
    }

    public boolean isOwnerThread() {
        return Thread.currentThread() == owner;
    }

    public CompletableFuture<Void> action(Runnable action) {
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            worker.execute(wrap(action, result));
        } catch (RejectedExecutionException e) {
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
            controls.add(task);
            try {
                worker.execute(() -> {
                    if (controls.remove(task)) task.run();
                });
            } catch (RejectedExecutionException e) {
                if (controls.remove(task)) {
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
        worker.shutdown();
    }

    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return worker.awaitTermination(timeout, unit);
    }
}
