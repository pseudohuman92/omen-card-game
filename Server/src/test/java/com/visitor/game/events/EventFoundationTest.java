package com.visitor.game.events;

import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Isolated contracts only; no legacy dispatch or production mutation is changed. */
public class EventFoundationTest {
    private final EventCause cause = new EventCause(EventCause.Kind.ACTION, null, null);
    @Test public void eventIdsHaveValueIdentityAndRejectNull() {
        UUID id = UUID.randomUUID();
        assertEquals(new EventId(id), new EventId(id));
        assertEquals(new EventId(id).hashCode(), new EventId(id).hashCode());
        assertThrows(NullPointerException.class, () -> new EventId(null));
    }
    @Test public void attemptsRejectSelfParentAndPreserveCause() {
        EventId id = EventId.fresh();
        assertThrows(IllegalArgumentException.class, () ->
                new TypedAttempts.DrawOne(id, id, cause, UUID.randomUUID()));
        TypedAttempts.DrawOne draw = new TypedAttempts.DrawOne(id, null, cause, UUID.randomUUID());
        assertSame(cause, draw.cause());
        assertNull(draw.parentId());
    }
    @Test public void typedDamageRejectsNegativeAndPreservesCombatFlag() {
        UUID target = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () ->
                new TypedAttempts.DealDamage(EventId.fresh(), null, cause, null, null, target, -1, true));
        TypedAttempts.DealDamage damage = new TypedAttempts.DealDamage(
                EventId.fresh(), null, cause, null, null, target, 3, true);
        assertEquals(3, damage.amount());
        assertTrue(damage.combat());
    }
    @Test public void typedMovesPreserveProposedZonesAndIdentity() {
        UUID card = UUID.randomUUID();
        TypedAttempts.MoveCard move = new TypedAttempts.MoveCard(
                EventId.fresh(), null, cause, null, card, "Play", "Discard_Pile");
        assertEquals(card, move.cardId());
        assertEquals("Discard_Pile", move.toZone());
    }
    @Test public void sourceSnapshotDoesNotExposeMutableCard() {
        UUID card = UUID.randomUUID(), controller = UUID.randomUUID();
        SourceSnapshot snapshot = new SourceSnapshot(card, controller, "Play", 4);
        assertEquals(card, snapshot.cardId());
        assertEquals(controller, snapshot.controllerId());
        assertEquals(4, snapshot.battlefieldGeneration());
        assertThrows(IllegalArgumentException.class, () ->
                new SourceSnapshot(card, controller, "Play", -1));
    }
    @Test public void committedDamageRequiresPositiveActualAmount() {
        assertThrows(IllegalArgumentException.class, () ->
                new TypedFacts.DamageDealt(EventId.fresh(), cause, 0, UUID.randomUUID(), 0, false));
        TypedFacts.DamageDealt fact = new TypedFacts.DamageDealt(
                EventId.fresh(), cause, 0, UUID.randomUUID(), 2, false);
        assertEquals(2, fact.actualAmount());
    }
    @Test public void frameRecordsContiguousFactsAndReturnsImmutableSnapshot() {
        EventFoundation.Frame frame = new EventFoundation.Frame();
        List<EventFact> empty = frame.facts();
        frame.record(new TypedFacts.CardDrawn(EventId.fresh(), cause, frame.nextSequence(),
                UUID.randomUUID(), UUID.randomUUID()));
        assertTrue(empty.isEmpty());
        assertEquals(1, frame.facts().size());
        assertThrows(UnsupportedOperationException.class, () -> frame.facts().clear());
        assertThrows(IllegalArgumentException.class, () ->
                frame.record(new TypedFacts.CardDrawn(EventId.fresh(), cause, 9,
                        UUID.randomUUID(), UUID.randomUUID())));
    }
    @Test public void registryUsesStableRegistrationOrderAndNoDuplicateActiveIds() {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        SourceSnapshot source = new SourceSnapshot(UUID.randomUUID(), UUID.randomUUID(), "Play", 1);
        registry.register(first, source, true);
        registry.register(second, source, false);
        assertEquals(first, registry.snapshot().get(0).abilityId());
        assertEquals(second, registry.snapshot().get(1).abilityId());
        assertThrows(IllegalArgumentException.class, () -> registry.register(first, source, true));
        assertTrue(registry.unregister(first));
        registry.register(first, source, true);
        assertEquals(first, registry.snapshot().get(1).abilityId());
        assertThrows(UnsupportedOperationException.class, () -> registry.snapshot().clear());
    }
    @Test public void lineageChildInheritsConsumedEffectsWithoutMutatingParent() {
        UUID ability = UUID.randomUUID(), other = UUID.randomUUID();
        EventFoundation.Lineage root = new EventFoundation.Lineage(EventId.fresh());
        EventFoundation.Lineage child = root.mark(ability).child();
        assertFalse(root.consumed(ability));
        assertTrue(child.consumed(ability));
        assertFalse(child.consumed(other));
        assertThrows(IllegalArgumentException.class, () -> child.mark(ability));
    }
    @Test public void independentLineagesDoNotShareConsumedEffects() {
        UUID ability = UUID.randomUUID();
        EventFoundation.Lineage first = new EventFoundation.Lineage(EventId.fresh()).mark(ability);
        EventFoundation.Lineage second = new EventFoundation.Lineage(EventId.fresh());
        assertTrue(first.consumed(ability));
        assertFalse(second.consumed(ability));
    }
    @Test public void causeRequiresCardForAbilityAttribution() {
        assertThrows(IllegalArgumentException.class, () ->
                new EventCause(EventCause.Kind.ABILITY, null, UUID.randomUUID()));
        assertEquals(EventCause.Kind.COMBAT,
                new EventCause(EventCause.Kind.COMBAT, UUID.randomUUID(), null).kind());
    }
    @Test public void factsRetainFinalSourceAndZoneSnapshots() {
        UUID card = UUID.randomUUID(), controller = UUID.randomUUID();
        SourceSnapshot before = new SourceSnapshot(card, controller, "Play", 3);
        TypedFacts.CardMoved moved = new TypedFacts.CardMoved(
                EventId.fresh(), cause, 0, card, "Play", "Discard_Pile", before);
        assertSame(before, moved.before());
        assertEquals("Discard_Pile", moved.toZone());
        assertEquals(3, moved.before().battlefieldGeneration());
    }
}
