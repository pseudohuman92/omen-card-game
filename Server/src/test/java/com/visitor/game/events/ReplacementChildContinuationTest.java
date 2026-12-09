package com.visitor.game.events;

import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReplacementChildContinuationTest {
    private final ReplacementChildContinuation continuation=new ReplacementChildContinuation();
    private final EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
    private TypedAttempts.DrawOne draw(){return new TypedAttempts.DrawOne(EventId.fresh(),null,cause,UUID.randomUUID());}
    @Test public void orderedChildrenAreCommittedInGenerationOrder(){
        EventAttempt a=draw(),b=draw(),root=draw();
        ReplacementChildContinuation.State state=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->x==root?ReplacementChildContinuation.Outcome.expand(Arrays.asList(a,b),l):
                        ReplacementChildContinuation.Outcome.commit(x,l));
        assertTrue(state.complete());
        assertEquals(Arrays.asList(a,b),state.committedAttempts());
    }
    @Test public void nestedChildrenFinishBeforeSibling(){
        EventAttempt root=draw(),a=draw(),b=draw(),nested=draw();
        ReplacementChildContinuation.State state=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->x==root?ReplacementChildContinuation.Outcome.expand(Arrays.asList(a,b),l):
                x==a?ReplacementChildContinuation.Outcome.expand(Arrays.asList(nested),l):
                ReplacementChildContinuation.Outcome.commit(x,l));
        assertEquals(Arrays.asList(nested,b),state.committedAttempts());
    }
    @Test public void pendingChildSuspendsEntireParentWithoutExposingPartialCommits(){
        EventAttempt root=draw(),a=draw(),b=draw();
        ReplacementChildContinuation.State state=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->x==root?ReplacementChildContinuation.Outcome.expand(Arrays.asList(a,b),l):
                x==a?ReplacementChildContinuation.Outcome.pending(a,l,UUID.randomUUID()):
                ReplacementChildContinuation.Outcome.commit(x,l));
        assertTrue(state.awaitingChoice());
        assertSame(a,state.pendingAttempt());
        assertThrows(IllegalStateException.class,state::committedAttempts);
        assertEquals(2,state.queuedCount());
    }
    @Test public void resumedChildFinishesBeforeNextSibling(){
        EventAttempt root=draw(),a=draw(),b=draw();
        ReplacementChildContinuation.State state=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->x==root?ReplacementChildContinuation.Outcome.expand(Arrays.asList(a,b),l):
                x==a?ReplacementChildContinuation.Outcome.pending(a,l,UUID.randomUUID()):
                ReplacementChildContinuation.Outcome.commit(x,l));
        ReplacementChildContinuation.State done=continuation.resume(state,
                ReplacementChildContinuation.Outcome.commit(a,new EventFoundation.Lineage(root.id())),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l));
        assertEquals(Arrays.asList(a,b),done.committedAttempts());
    }
    @Test public void preventionDropsChildWithoutDroppingSibling(){
        EventAttempt root=draw(),a=draw(),b=draw();
        ReplacementChildContinuation.State done=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->x==root?ReplacementChildContinuation.Outcome.expand(Arrays.asList(a,b),l):
                x==a?ReplacementChildContinuation.Outcome.prevent(l):
                ReplacementChildContinuation.Outcome.commit(x,l));
        assertEquals(Arrays.asList(b),done.committedAttempts());
    }
    @Test public void consumedEffectsAreInheritedByChildren(){
        EventAttempt root=draw(),a=draw();UUID ability=UUID.randomUUID();
        ReplacementChildContinuation.State done=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->x==root?ReplacementChildContinuation.Outcome.expand(Arrays.asList(a),l.mark(ability)):
                l.consumed(ability)?ReplacementChildContinuation.Outcome.commit(x,l):
                ReplacementChildContinuation.Outcome.prevent(l));
        assertEquals(1,done.committedAttempts().size());
    }
    @Test public void cannotResumeNonpendingState(){
        EventAttempt root=draw();
        ReplacementChildContinuation.State done=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l));
        assertThrows(IllegalStateException.class,()->continuation.resume(done,
                ReplacementChildContinuation.Outcome.prevent(new EventFoundation.Lineage(root.id())),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l)));
    }
    @Test public void pendingAnswerMustBeResolved(){
        EventAttempt root=draw();
        ReplacementChildContinuation.State pending=continuation.start(root,new EventFoundation.Lineage(root.id()),
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,l,UUID.randomUUID()));
        assertThrows(IllegalArgumentException.class,()->continuation.resume(pending,
                ReplacementChildContinuation.Outcome.pending(root,new EventFoundation.Lineage(root.id()),UUID.randomUUID()),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l)));
    }
}
