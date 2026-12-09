package com.visitor.game.events;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Isolated coordinator contracts: no legacy event dispatch or gameplay mutation. */
public class EventCoordinatorTest {
    private final EventCause cause = new EventCause(EventCause.Kind.RULE, null, null);
    private TypedFacts.CardDrawn draw(EventId id, long sequence) {
        return new TypedFacts.CardDrawn(id, cause, sequence, UUID.randomUUID(), UUID.randomUUID());
    }
    private SourceSnapshot source(UUID card, long generation) {
        return new SourceSnapshot(card, UUID.randomUUID(), "Play", generation);
    }
    @Test public void recordsChronologicalFactsAcrossOutcomes() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        EventId a = EventId.fresh(), b = EventId.fresh();
        frame.record(CommittedOutcome.committed(a, Arrays.asList(draw(a,0), draw(a,1))));
        frame.record(CommittedOutcome.committed(b, Collections.singletonList(draw(b,2))));
        assertEquals(3, frame.nextSequence());
        assertEquals(3, frame.facts().size());
        assertEquals(2, frame.outcomes().size());
    }
    @Test public void rejectedOutOfOrderOutcomeDoesNotPartiallyAppend() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        EventId id = EventId.fresh();
        assertThrows(IllegalArgumentException.class, () -> frame.record(
                CommittedOutcome.committed(id, Arrays.asList(draw(id,0),draw(id,3)))));
        assertEquals(0, frame.nextSequence());
        assertTrue(frame.outcomes().isEmpty());
    }
    @Test public void preventionRecordsNoFactAndPreservesSequence() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        frame.record(CommittedOutcome.prevented(EventId.fresh()));
        assertEquals(0, frame.nextSequence());
        assertEquals(1, frame.outcomes().size());
        assertTrue(frame.outcomes().get(0).isPrevented());
    }
    @Test public void committedZeroFactOutcomeIsNotPrevention() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        frame.record(CommittedOutcome.committed(EventId.fresh(), Collections.emptyList()));
        assertFalse(frame.outcomes().get(0).isPrevented());
        assertTrue(frame.facts().isEmpty());
    }
    @Test public void closedFrameRejectsFurtherOutcomes() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        frame.close();
        assertTrue(frame.isClosed());
        assertThrows(IllegalStateException.class, () -> frame.record(CommittedOutcome.prevented(EventId.fresh())));
    }
    @Test public void snapshotsAreImmutableAndNotLiveViews() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        List<CommittedOutcome> before = frame.outcomes();
        frame.record(CommittedOutcome.prevented(EventId.fresh()));
        assertTrue(before.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> frame.outcomes().clear());
        assertThrows(UnsupportedOperationException.class, () -> frame.facts().clear());
    }
    @Test public void distinctFramesDoNotShareFacts() {
        EventCoordinator coordinator = new EventCoordinator();
        EventCoordinator.ActionFrame a = coordinator.newFrame(), b = coordinator.newFrame();
        a.record(CommittedOutcome.prevented(EventId.fresh()));
        assertEquals(1, a.outcomes().size());
        assertEquals(0, b.outcomes().size());
    }
    @Test public void registryExpiresOnlyMatchingBattlefieldGeneration() {
        EventFoundation.Registry registry = new EventCoordinator().registry();
        UUID card = UUID.randomUUID(), old = UUID.randomUUID(), fresh = UUID.randomUUID();
        registry.register(old, source(card,1), true);
        registry.register(fresh, source(card,2), false);
        assertEquals(1, registry.unregisterSource(card,1));
        assertEquals(1, registry.size());
        assertEquals(fresh, registry.snapshot().get(0).abilityId());
    }
    @Test public void unrelatedSourceRemainsRegistered() {
        EventFoundation.Registry registry = new EventCoordinator().registry();
        UUID card = UUID.randomUUID(), other = UUID.randomUUID();
        registry.register(UUID.randomUUID(), source(card,1), true);
        registry.register(UUID.randomUUID(), source(other,1), false);
        assertEquals(1, registry.unregisterSource(card,1));
        assertEquals(other, registry.snapshot().get(0).source().cardId());
    }
    @Test public void snapshotSourceRetainsRegistrationOrder() {
        EventFoundation.Registry registry = new EventCoordinator().registry();
        UUID card = UUID.randomUUID(), a = UUID.randomUUID(), b = UUID.randomUUID();
        registry.register(a, source(card,1), true);
        registry.register(UUID.randomUUID(), source(UUID.randomUUID(),1), false);
        registry.register(b, source(card,2), false);
        assertEquals(Arrays.asList(a,b), Arrays.asList(
                registry.snapshotSource(card).get(0).abilityId(),
                registry.snapshotSource(card).get(1).abilityId()));
        assertThrows(UnsupportedOperationException.class, () -> registry.snapshotSource(card).clear());
    }
    @Test public void expiryRejectsNegativeGeneration() {
        EventFoundation.Registry registry = new EventCoordinator().registry();
        assertThrows(IllegalArgumentException.class, () -> registry.unregisterSource(UUID.randomUUID(),-1));
        assertThrows(NullPointerException.class, () -> registry.unregisterSource(null,1));
    }
    @Test public void reentryRegistrationDoesNotReuseExpiredOrder() {
        EventFoundation.Registry registry = new EventCoordinator().registry();
        UUID card = UUID.randomUUID(), old = UUID.randomUUID(), next = UUID.randomUUID();
        registry.register(old, source(card,1), true);
        registry.unregisterSource(card,1);
        registry.register(next, source(card,2), true);
        assertEquals(1, registry.snapshot().get(0).order());
    }
}
