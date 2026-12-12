package com.visitor.game.events;

import com.visitor.game.MatchExecutor;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import static org.junit.Assert.*;

public class StagedMatchTransactionTest {
    @SuppressWarnings("deprecation")
    @Test public void isolatedStateAndOwnerPublication() {
        try (MatchExecutor executor = new MatchExecutor("staged-isolation")) {
            UUID card = UUID.randomUUID();
            Map<UUID,Integer> live = new HashMap<>(); live.put(card, 2);
            executor.action(() -> {
                StagedMatchTransaction tx = new StagedMatchTransaction(executor,
                        new StagedMatchTransaction.Snapshot(live));
                tx.put(card, 7);
                assertEquals(Integer.valueOf(2), live.get(card));
                assertEquals(7, tx.get(card));
                tx.commit(s -> assertEquals(Integer.valueOf(7), s.values().get(card)),
                        s -> { assertTrue(executor.isOwnerThread()); live.clear(); live.putAll(s.values()); });
            }).join();
            assertEquals(Integer.valueOf(7), live.get(card));
        }
    }
    @SuppressWarnings("deprecation")
    @Test public void laterChildFailureDoesNotPublishEarlierStage() {
        try (MatchExecutor executor = new MatchExecutor("staged-abort")) {
            UUID a=UUID.randomUUID(),b=UUID.randomUUID();
            Map<UUID,Integer> live=new HashMap<>();live.put(a,1);live.put(b,2);
            AtomicInteger published=new AtomicInteger();
            executor.action(() -> {
                StagedMatchTransaction tx=new StagedMatchTransaction(executor,new StagedMatchTransaction.Snapshot(live));
                tx.put(a,9);tx.bufferFact("child-a");tx.put(b,8);
                assertThrows(IllegalArgumentException.class,()->tx.commit(s -> {
                    throw new IllegalArgumentException("child-b invalid");
                },s -> published.incrementAndGet()));
                assertThrows(IllegalStateException.class,tx::preview);
            }).join();
            assertEquals(Integer.valueOf(1),live.get(a));
            assertEquals(Integer.valueOf(2),live.get(b));
            assertEquals(0,published.get());
        }
    }
    @Test public void abortedOperationDiscardsBufferedFacts() {
        try (MatchExecutor executor=new MatchExecutor("staged-facts")) {
            UUID id=UUID.randomUUID();
            executor.action(() -> {
                StagedMatchTransaction tx=new StagedMatchTransaction(executor,
                        new StagedMatchTransaction.Snapshot(Collections.singletonMap(id,1)));
                tx.put(id,3);tx.bufferFact("nested");tx.bufferFact("sibling");
                assertEquals(Arrays.asList("nested","sibling"),tx.bufferedFacts());
                assertEquals(Integer.valueOf(1),tx.abort().values().get(id));
                assertThrows(IllegalStateException.class,tx::bufferedFacts);
                assertThrows(IllegalStateException.class,()->tx.put(id,4));
            }).join();
        }
    }
    @Test public void workerOwnershipRequiredForConstruction() {
        try (MatchExecutor executor=new MatchExecutor("staged-owner")) {
            assertThrows(IllegalStateException.class,()->new StagedMatchTransaction(executor,
                    new StagedMatchTransaction.Snapshot(Collections.emptyMap())));
        }
    }
    @Test public void snapshotsDoNotAliasCallerMap() {
        UUID id=UUID.randomUUID();Map<UUID,Integer> values=new HashMap<>();values.put(id,2);
        StagedMatchTransaction.Snapshot snapshot=new StagedMatchTransaction.Snapshot(values);
        values.put(id,9);
        assertEquals(Integer.valueOf(2),snapshot.values().get(id));
        assertThrows(UnsupportedOperationException.class,()->snapshot.values().put(id,10));
    }
    @SuppressWarnings("deprecation")
    @Test public void repeatedCommitIsRejected() {
        try (MatchExecutor executor=new MatchExecutor("staged-once")) {
            executor.action(() -> {
                StagedMatchTransaction tx=new StagedMatchTransaction(executor,
                        new StagedMatchTransaction.Snapshot(Collections.emptyMap()));
                tx.commit(s -> {},s -> {});
                assertThrows(IllegalStateException.class,()->tx.commit(s -> {},s -> {}));
                assertThrows(IllegalStateException.class,tx::abort);
            }).join();
        }
    }
    @Test public void atomicCommitPublishesOnlyOneImmutableRoot() {
        try (MatchExecutor executor=new MatchExecutor("atomic-root")) {
            UUID id=UUID.randomUUID();
            StagedMatchTransaction.Snapshot initial=new StagedMatchTransaction.Snapshot(Collections.singletonMap(id,1));
            java.util.concurrent.atomic.AtomicReference<StagedMatchTransaction.Snapshot> root=
                    new java.util.concurrent.atomic.AtomicReference<>(initial);
            executor.action(() -> {
                StagedMatchTransaction tx=new StagedMatchTransaction(executor,root.get());
                tx.put(id,5);
                assertSame(initial,root.get());
                tx.commitAtomic(s -> assertEquals(Integer.valueOf(5),s.values().get(id)),root);
                assertEquals(Integer.valueOf(5),root.get().values().get(id));
                assertEquals(Integer.valueOf(1),initial.values().get(id));
            }).join();
        }
    }
    @Test public void staleRootRejectsWithoutOverwritingConcurrentChange() {
        try (MatchExecutor executor=new MatchExecutor("atomic-stale")) {
            UUID id=UUID.randomUUID();
            StagedMatchTransaction.Snapshot initial=new StagedMatchTransaction.Snapshot(Collections.singletonMap(id,1));
            java.util.concurrent.atomic.AtomicReference<StagedMatchTransaction.Snapshot> root=
                    new java.util.concurrent.atomic.AtomicReference<>(initial);
            executor.action(() -> {
                StagedMatchTransaction tx=new StagedMatchTransaction(executor,initial);
                tx.put(id,9);
                StagedMatchTransaction.Snapshot changed=new StagedMatchTransaction.Snapshot(Collections.singletonMap(id,3));
                root.set(changed);
                assertThrows(IllegalStateException.class,()->tx.commitAtomic(s -> {},root));
                assertSame(changed,root.get());
                assertThrows(IllegalStateException.class,tx::preview);
            }).join();
        }
    }
    @Test public void failedAtomicValidationNeverPublishes() {
        try (MatchExecutor executor=new MatchExecutor("atomic-validation")) {
            UUID id=UUID.randomUUID();
            StagedMatchTransaction.Snapshot initial=new StagedMatchTransaction.Snapshot(Collections.singletonMap(id,1));
            java.util.concurrent.atomic.AtomicReference<StagedMatchTransaction.Snapshot> root=
                    new java.util.concurrent.atomic.AtomicReference<>(initial);
            executor.action(() -> {
                StagedMatchTransaction tx=new StagedMatchTransaction(executor,initial);
                tx.put(id,9);
                assertThrows(IllegalArgumentException.class,()->tx.commitAtomic(s -> {
                    throw new IllegalArgumentException("invalid child");
                },root));
                assertSame(initial,root.get());
            }).join();
        }
    }
    @Test public void atomicPublicationCannotBeReplayed() {
        try (MatchExecutor executor=new MatchExecutor("atomic-replay")) {
            UUID id=UUID.randomUUID();
            StagedMatchTransaction.Snapshot initial=new StagedMatchTransaction.Snapshot(Collections.singletonMap(id,1));
            java.util.concurrent.atomic.AtomicReference<StagedMatchTransaction.Snapshot> root=
                    new java.util.concurrent.atomic.AtomicReference<>(initial);
            executor.action(() -> {
                StagedMatchTransaction tx=new StagedMatchTransaction(executor,initial);
                tx.put(id,2);
                tx.commitAtomic(s -> {},root);
                assertThrows(IllegalStateException.class,()->tx.commitAtomic(s -> {},root));
                assertEquals(Integer.valueOf(2),root.get().values().get(id));
            }).join();
        }
    }

}
