package com.visitor.game.events;

import com.visitor.game.MatchExecutor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Isolated value-state transaction for an approved subset of match state.
 * This is NOT a clone of Game and does not route live card mutations.
 * A caller must hold the match owner thread while snapshotting and publishing.
 */
public final class StagedMatchTransaction {
    public static final class Snapshot {
        private final Map<UUID, Integer> values;
        public Snapshot(Map<UUID, Integer> values) {
            Objects.requireNonNull(values, "values");
            if (values.containsKey(null) || values.containsValue(null))
                throw new IllegalArgumentException("Null staged identity/value");
            this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
        }
        public Map<UUID, Integer> values() { return values; }
    }

    public interface Validator {
        void validate(Snapshot staged);
    }
    public interface Publisher {
        void publish(Snapshot validated);
    }
    private final MatchExecutor executor;
    private final Snapshot original;
    private final Map<UUID, Integer> staged;
    private final List<String> bufferedFacts = new ArrayList<>();
    private boolean finished;

    public StagedMatchTransaction(MatchExecutor executor, Snapshot original) {
        this.executor = Objects.requireNonNull(executor, "executor");
        this.original = Objects.requireNonNull(original, "original");
        this.staged = new LinkedHashMap<>(original.values());
        requireOwner();
    }
    private void requireOwner() {
        if (!executor.isOwnerThread()) throw new IllegalStateException("Match owner required");
    }
    private void requireOpen() {
        requireOwner();
        if (finished) throw new IllegalStateException("Transaction closed");
    }
    public void put(UUID id, int value) {
        requireOpen();
        staged.put(Objects.requireNonNull(id, "id"), value);
    }
    public int get(UUID id) {
        requireOpen();
        Integer value = staged.get(Objects.requireNonNull(id, "id"));
        if (value == null) throw new IllegalArgumentException("Unknown staged identity");
        return value;
    }
    public void bufferFact(String fact) {
        requireOpen();
        bufferedFacts.add(Objects.requireNonNull(fact, "fact"));
    }
    public Snapshot preview() {
        requireOpen();
        return new Snapshot(staged);
    }
    public List<String> bufferedFacts() {
        requireOpen();
        return Collections.unmodifiableList(new ArrayList<>(bufferedFacts));
    }
    public Snapshot abort() {
        requireOpen();
        finished = true;
        bufferedFacts.clear();
        return original;
    }

    /**
     * Safe publication for an isolated immutable state root. The expected root must
     * still be current; compare-and-set is the single indivisible publication.
     * No externally visible facts are emitted here.
     */
    public Snapshot commitAtomic(Validator validator, AtomicReference<Snapshot> liveRoot) {
        requireOpen();
        Objects.requireNonNull(validator, "validator");
        Objects.requireNonNull(liveRoot, "liveRoot");
        Snapshot next = new Snapshot(staged);
        try {
            validator.validate(next);
        } catch (RuntimeException | Error failure) {
            finished = true;
            bufferedFacts.clear();
            throw failure;
        }
        finished = true;
        if (!liveRoot.compareAndSet(original, next)) {
            bufferedFacts.clear();
            throw new IllegalStateException("Stale staged transaction root");
        }
        return next;
    }

    /**
     * Validates before publication. Publisher must be a prevalidated, nonthrowing,
     * single-owner atomic state swap; arbitrary Game mutations are not permitted.
     * No buffered fact is published by this value-state foundation.
     * Legacy callback-based publication is NOT failure-atomic. Use commitAtomic
     * with an immutable AtomicReference state root for safe publication.
     */
    @Deprecated
    public Snapshot commit(Validator validator, Publisher publisher) {
        requireOpen();
        Objects.requireNonNull(validator, "validator");
        Objects.requireNonNull(publisher, "publisher");
        Snapshot next = new Snapshot(staged);
        try {
            validator.validate(next);
        } catch (RuntimeException | Error failure) {
            finished = true;
            bufferedFacts.clear();
            throw failure;
        }
        finished = true;
        publisher.publish(next);
        return next;
    }
}
