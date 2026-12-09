package com.visitor.game.events;

import java.util.Arrays;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReplacementChildLineageIntegrityTest {
    private final ReplacementChildContinuation runner=new ReplacementChildContinuation();
    private final EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
    private TypedAttempts.DrawOne draw(){return new TypedAttempts.DrawOne(EventId.fresh(),null,cause,UUID.randomUUID());}
    @Test public void evaluatorCannotChangeLineageRoot(){
        EventAttempt a=draw(),b=draw();
        assertThrows(IllegalArgumentException.class,()->runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.commit(b,new EventFoundation.Lineage(b.id()))));
    }
    @Test public void evaluatorCannotForgetConsumedEffect(){
        EventAttempt a=draw();UUID ability=UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,()->runner.start(a,
                new EventFoundation.Lineage(a.id()).mark(ability),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,new EventFoundation.Lineage(a.id()))));
    }
    @Test public void pendingResumeCannotSwapAttempt(){
        EventAttempt a=draw(),b=draw();
        ReplacementChildContinuation.State pending=runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,l,UUID.randomUUID()));
        assertThrows(IllegalArgumentException.class,()->runner.resume(pending,
                ReplacementChildContinuation.Outcome.commit(b,new EventFoundation.Lineage(a.id())),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l)));
        assertTrue(pending.awaitingChoice());
    }
    @Test public void pendingResumeCannotForgetConsumedEffects(){
        EventAttempt a=draw();UUID ability=UUID.randomUUID();
        EventFoundation.Lineage consumed=new EventFoundation.Lineage(a.id()).mark(ability);
        ReplacementChildContinuation.State pending=runner.start(a,consumed,
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,l,UUID.randomUUID()));
        assertThrows(IllegalArgumentException.class,()->runner.resume(pending,
                ReplacementChildContinuation.Outcome.commit(a,new EventFoundation.Lineage(a.id())),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l)));
    }
    @Test public void legitimateAdditionalConsumptionIsAllowed(){
        EventAttempt a=draw();UUID ability=UUID.randomUUID();
        ReplacementChildContinuation.State done=runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l.mark(ability)));
        assertEquals(Arrays.asList(a),done.committedAttempts());
    }
    @Test public void evaluatorPendingCannotForgeRoot(){
        EventAttempt a=draw(),b=draw();
        assertThrows(IllegalArgumentException.class,()->runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,new EventFoundation.Lineage(b.id()),UUID.randomUUID())));
    }
    @Test public void evaluatorPendingCannotForgetConsumedEffect(){
        EventAttempt a=draw();UUID effect=UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,()->runner.start(a,new EventFoundation.Lineage(a.id()).mark(effect),
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,new EventFoundation.Lineage(a.id()),UUID.randomUUID())));
    }
    @Test public void evaluatorPendingCannotSwapAttempt(){
        EventAttempt a=draw(),b=draw();
        assertThrows(IllegalArgumentException.class,()->runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.pending(b,l,UUID.randomUUID())));
    }
    @Test public void nestedPendingCannotSwapChildAttempt(){
        EventAttempt a=draw(),child=draw(),other=draw();
        assertThrows(IllegalArgumentException.class,()->runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->x==a?ReplacementChildContinuation.Outcome.expand(Arrays.asList(child),l):
                ReplacementChildContinuation.Outcome.pending(other,l,UUID.randomUUID())));
    }
    @Test public void pendingCanConsumeAdditionalEffects(){
        EventAttempt a=draw();UUID effect=UUID.randomUUID();
        ReplacementChildContinuation.State state=runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,l.mark(effect),UUID.randomUUID()));
        assertTrue(state.awaitingChoice());
        assertEquals(Arrays.asList(a),runner.resume(state,ReplacementChildContinuation.Outcome.commit(a,
                new EventFoundation.Lineage(a.id()).mark(effect)),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l)).committedAttempts());
    }
    @Test public void duplicateResumeRejectedBeforeEvaluatorRuns(){
        EventAttempt a=draw();UUID ability=UUID.randomUUID();
        ReplacementChildContinuation.State state=runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,l,ability));
        ReplacementChildContinuation.Outcome response=ReplacementChildContinuation.Outcome.commit(a,new EventFoundation.Lineage(a.id()));
        runner.resume(state,response,(x,l)->{throw new AssertionError("Unexpected evaluator");});
        assertThrows(IllegalStateException.class,()->runner.resume(state,response,
                (x,l)->{throw new AssertionError("Duplicate evaluation");}));
    }
    @Test public void invalidResumeDoesNotConsumePendingState(){
        EventAttempt a=draw(),b=draw();UUID ability=UUID.randomUUID();
        ReplacementChildContinuation.State state=runner.start(a,new EventFoundation.Lineage(a.id()),
                (x,l)->ReplacementChildContinuation.Outcome.pending(x,l,ability));
        assertThrows(IllegalArgumentException.class,()->runner.resume(state,
                ReplacementChildContinuation.Outcome.commit(b,new EventFoundation.Lineage(a.id())),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l)));
        assertEquals(Arrays.asList(a),runner.resume(state,
                ReplacementChildContinuation.Outcome.commit(a,new EventFoundation.Lineage(a.id())),
                (x,l)->ReplacementChildContinuation.Outcome.commit(x,l)).committedAttempts());
    }

}
