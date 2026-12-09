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
}
