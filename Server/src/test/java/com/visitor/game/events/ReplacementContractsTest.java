package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Pure outcome contracts: no replacement ordering or gameplay timing decisions. */
public class ReplacementContractsTest {
    private final EventCause cause = new EventCause(EventCause.Kind.RULE, null, null);
    private TypedAttempts.DrawOne draw() {
        return new TypedAttempts.DrawOne(EventId.fresh(), null, cause, UUID.randomUUID());
    }
    @Test public void rewriteRetainsTypedAttempt() {
        EventAttempt attempt = draw();
        ReplacementResult result = ReplacementResult.rewrite(attempt);
        assertEquals(ReplacementResult.Kind.REWRITE, result.kind());
        assertSame(attempt, result.rewritten());
        assertTrue(result.children().isEmpty());
    }
    @Test public void rewriteRejectsNull() {
        assertThrows(NullPointerException.class, () -> ReplacementResult.rewrite(null));
    }
    @Test public void preventHasNoMutationProposal() {
        ReplacementResult result = ReplacementResult.prevent();
        assertEquals(ReplacementResult.Kind.PREVENT, result.kind());
        assertNull(result.rewritten());
        assertTrue(result.children().isEmpty());
    }
    @Test public void expansionRetainsOrderedChildren() {
        EventAttempt a = draw(), b = draw();
        ReplacementResult result = ReplacementResult.expand(Arrays.asList(a,b));
        assertEquals(ReplacementResult.Kind.EXPAND, result.kind());
        assertSame(a, result.children().get(0));
        assertSame(b, result.children().get(1));
        assertNull(result.rewritten());
    }
    @Test public void expansionRejectsNullOrEmptyChildren() {
        assertThrows(NullPointerException.class, () -> ReplacementResult.expand(null));
        assertThrows(IllegalArgumentException.class, () -> ReplacementResult.expand(Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () ->
                ReplacementResult.expand(Arrays.asList(draw(), null)));
    }
    @Test public void expansionCopiesInputAndExposesImmutableList() {
        List<EventAttempt> input = new ArrayList<>();
        input.add(draw());
        ReplacementResult result = ReplacementResult.expand(input);
        input.clear();
        assertEquals(1, result.children().size());
        assertThrows(UnsupportedOperationException.class, () -> result.children().clear());
    }
    @Test public void preventedOutcomeHasNoCommittedFacts() {
        EventId id = EventId.fresh();
        CommittedOutcome outcome = CommittedOutcome.prevented(id);
        assertEquals(id, outcome.attemptId());
        assertTrue(outcome.isPrevented());
        assertTrue(outcome.facts().isEmpty());
    }
    @Test public void committedOutcomeCopiesFactsWithoutLiveMutation() {
        EventId id = EventId.fresh();
        List<EventFact> facts = new ArrayList<>();
        facts.add(new TypedFacts.CardDrawn(id, cause, 0, UUID.randomUUID(), UUID.randomUUID()));
        CommittedOutcome outcome = CommittedOutcome.committed(id, facts);
        facts.clear();
        assertFalse(outcome.isPrevented());
        assertEquals(1, outcome.facts().size());
        assertThrows(UnsupportedOperationException.class, () -> outcome.facts().clear());
    }
    @Test public void committedOutcomeRejectsNullFact() {
        assertThrows(IllegalArgumentException.class, () ->
                CommittedOutcome.committed(EventId.fresh(), Arrays.asList((EventFact)null)));
        assertThrows(NullPointerException.class, () -> CommittedOutcome.committed(EventId.fresh(), null));
    }
    @Test public void committedZeroFactsIsDistinctFromPrevention() {
        EventId id = EventId.fresh();
        assertFalse(CommittedOutcome.committed(id, Collections.emptyList()).isPrevented());
        assertTrue(CommittedOutcome.prevented(id).isPrevented());
    }
}
