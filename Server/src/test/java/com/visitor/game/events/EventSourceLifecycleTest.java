package com.visitor.game.events;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Isolated source ownership and frame identity contracts, without legacy dispatch. */
public class EventSourceLifecycleTest {
    private SourceSnapshot source(UUID card, UUID controller, long generation) {
        return new SourceSnapshot(card, controller, "Play", generation);
    }
    @Test public void rebindOnlyMatchingIncarnation() {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        UUID card = UUID.randomUUID(), oldController = UUID.randomUUID(), newController = UUID.randomUUID();
        UUID old = UUID.randomUUID(), fresh = UUID.randomUUID();
        registry.register(old, source(card,oldController,1),true);
        registry.register(fresh, source(card,oldController,2),false);
        assertEquals(1,registry.rebindController(card,1,newController));
        assertEquals(newController,registry.snapshotSource(card).get(1).source().controllerId());
        assertEquals(oldController,registry.snapshotSource(card).get(0).source().controllerId());
    }
    @Test public void rebindPreservesAbilityIdentityAndType() {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        UUID card = UUID.randomUUID(), ability = UUID.randomUUID();
        registry.register(ability,source(card,UUID.randomUUID(),1),true);
        registry.rebindController(card,1,UUID.randomUUID());
        assertEquals(ability,registry.snapshot().get(0).abilityId());
        assertTrue(registry.snapshot().get(0).replacement());
    }
    @Test public void rebindMovesRegistrationsToEndInPriorOrder() {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        UUID card = UUID.randomUUID(), other = UUID.randomUUID();
        UUID first = UUID.randomUUID(), second = UUID.randomUUID(), unrelated = UUID.randomUUID();
        registry.register(first,source(card,UUID.randomUUID(),1),true);
        registry.register(unrelated,source(other,UUID.randomUUID(),1),false);
        registry.register(second,source(card,UUID.randomUUID(),1),false);
        assertEquals(2,registry.rebindController(card,1,UUID.randomUUID()));
        assertEquals(Arrays.asList(unrelated,first,second),Arrays.asList(
                registry.snapshot().get(0).abilityId(),registry.snapshot().get(1).abilityId(),
                registry.snapshot().get(2).abilityId()));
    }
    @Test public void rebindUnknownSourceIsNoOp() {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        assertEquals(0,registry.rebindController(UUID.randomUUID(),1,UUID.randomUUID()));
        assertEquals(0,registry.size());
    }
    @Test public void rebindRejectsInvalidInputsBeforeMutation() {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        UUID card = UUID.randomUUID(), ability = UUID.randomUUID();
        registry.register(ability,source(card,UUID.randomUUID(),1),false);
        assertThrows(NullPointerException.class,()->registry.rebindController(card,1,null));
        assertThrows(IllegalArgumentException.class,()->registry.rebindController(card,-1,UUID.randomUUID()));
        assertEquals(0,registry.snapshot().get(0).order());
    }
    @Test public void oldGenerationExpiryDoesNotRemoveReboundRegistration() {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        UUID card = UUID.randomUUID(), ability = UUID.randomUUID();
        registry.register(ability,source(card,UUID.randomUUID(),2),true);
        registry.rebindController(card,2,UUID.randomUUID());
        assertEquals(0,registry.unregisterSource(card,1));
        assertEquals(1,registry.size());
    }
    @Test public void duplicateAttemptIdRejectedWithoutMutatingFrame() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        EventId id = EventId.fresh();
        frame.record(CommittedOutcome.prevented(id));
        assertThrows(IllegalArgumentException.class,()->frame.record(CommittedOutcome.prevented(id)));
        assertEquals(1,frame.outcomes().size());
        assertEquals(0,frame.nextSequence());
    }
    @Test public void failedFactSequenceDoesNotConsumeAttemptIdentity() {
        EventCoordinator.ActionFrame frame = new EventCoordinator().newFrame();
        EventId id = EventId.fresh();
        EventCause cause = new EventCause(EventCause.Kind.RULE,null,null);
        assertThrows(IllegalArgumentException.class,()->frame.record(CommittedOutcome.committed(id,
                Collections.singletonList(new TypedFacts.CardDrawn(id,cause,2,UUID.randomUUID(),UUID.randomUUID())))));
        frame.record(CommittedOutcome.prevented(id));
        assertEquals(1,frame.outcomes().size());
    }
    @Test public void differentFramesMayRecordSameAttemptIdIndependently() {
        EventCoordinator coordinator = new EventCoordinator();
        EventId id = EventId.fresh();
        coordinator.newFrame().record(CommittedOutcome.prevented(id));
        EventCoordinator.ActionFrame second = coordinator.newFrame();
        second.record(CommittedOutcome.prevented(id));
        assertEquals(1,second.outcomes().size());
    }
}
