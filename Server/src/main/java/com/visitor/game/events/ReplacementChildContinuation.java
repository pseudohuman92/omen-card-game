package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Isolated depth-first continuation for replacement-generated attempts.
 * No gameplay commits occur until the complete operation finishes.
 */
public final class ReplacementChildContinuation {
    // A suspended state may be resumed only once by this continuation instance.
    private final Map<State, Boolean> resumedStates = new IdentityHashMap<>();
    public interface Evaluator {
        Outcome evaluate(EventAttempt attempt, EventFoundation.Lineage lineage);
    }
    public static final class Outcome {
        public enum Kind { COMMIT, PREVENT, EXPAND, PENDING, REEVALUATE }
        private final Kind kind;
        private final EventAttempt attempt;
        private final List<EventAttempt> children;
        private final EventFoundation.Lineage lineage;
        private final UUID pendingAbility;
        private Outcome(Kind kind, EventAttempt attempt, List<EventAttempt> children,
                EventFoundation.Lineage lineage, UUID pendingAbility) {
            this.kind=kind; this.attempt=attempt; this.children=children;
            this.lineage=Objects.requireNonNull(lineage,"lineage"); this.pendingAbility=pendingAbility;
        }
        public static Outcome commit(EventAttempt a, EventFoundation.Lineage l) {
            return new Outcome(Kind.COMMIT,Objects.requireNonNull(a),Collections.emptyList(),l,null);
        }
        public static Outcome prevent(EventFoundation.Lineage l) {
            return new Outcome(Kind.PREVENT,null,Collections.emptyList(),l,null);
        }
        public static Outcome expand(List<? extends EventAttempt> children,EventFoundation.Lineage l) {
            Objects.requireNonNull(children,"children");
            if(children.isEmpty()||children.contains(null))throw new IllegalArgumentException("Invalid children");
            return new Outcome(Kind.EXPAND,null,Collections.unmodifiableList(new ArrayList<>(children)),l,null);
        }
        /** Resume a rewritten/declined pending attempt in its existing lineage. */
        public static Outcome reevaluate(EventAttempt a,EventFoundation.Lineage l) {
            return new Outcome(Kind.REEVALUATE,Objects.requireNonNull(a),
                    Collections.emptyList(),l,null);
        }
        public static Outcome pending(EventAttempt a,EventFoundation.Lineage l,UUID ability) {
            return new Outcome(Kind.PENDING,Objects.requireNonNull(a),Collections.emptyList(),l,
                    Objects.requireNonNull(ability));
        }
    }
    private static final class Work {
        final EventAttempt attempt;
        final EventFoundation.Lineage lineage;
        Work(EventAttempt attempt,EventFoundation.Lineage lineage) {
            this.attempt=attempt; this.lineage=lineage;
        }
    }
    public static final class State {
        private final List<Work> remaining;
        private final List<EventAttempt> completed;
        private final UUID pendingAbility;
        private State(List<Work> remaining,List<EventAttempt> completed,UUID pendingAbility) {
            this.remaining=Collections.unmodifiableList(new ArrayList<>(remaining));
            this.completed=Collections.unmodifiableList(new ArrayList<>(completed));
            this.pendingAbility=pendingAbility;
        }
        public boolean awaitingChoice(){return pendingAbility!=null;}
        public UUID pendingAbility(){return pendingAbility;}
        public boolean complete(){return pendingAbility==null&&remaining.isEmpty();}
        public List<EventAttempt> committedAttempts(){
            if(!complete())throw new IllegalStateException("Operation not complete");
            return completed;
        }
        public int queuedCount(){return remaining.size();}
        public EventAttempt pendingAttempt(){
            return awaitingChoice()?remaining.get(0).attempt:null;
        }
        /** Immutable consumed-effect lineage for the currently suspended child. */
        public EventFoundation.Lineage pendingLineage() {
            if(!awaitingChoice())throw new IllegalStateException("No pending child");
            return remaining.get(0).lineage;
        }
    }
    public State start(EventAttempt attempt,EventFoundation.Lineage lineage,Evaluator evaluator){
        List<Work> work=new ArrayList<>();
        work.add(new Work(Objects.requireNonNull(attempt),Objects.requireNonNull(lineage)));
        return advance(new State(work,Collections.emptyList(),null),Objects.requireNonNull(evaluator));
    }
    public synchronized State resume(State suspended,Outcome resolved,Evaluator evaluator){
        Objects.requireNonNull(suspended,"state");
        Objects.requireNonNull(resolved,"resolved");
        if(!suspended.awaitingChoice())throw new IllegalStateException("No pending choice");
        if(resumedStates.containsKey(suspended))throw new IllegalStateException("Pending state already resumed");
        if(resolved.kind==Outcome.Kind.PENDING)throw new IllegalArgumentException("Choice not resolved");
        Work pendingWork=suspended.remaining.get(0);
        validateLineage(pendingWork.lineage,resolved.lineage);
        if(resolved.kind==Outcome.Kind.COMMIT && !pendingWork.attempt.id().equals(resolved.attempt.id()))
            throw new IllegalArgumentException("Different pending attempt identity");
        List<Work> rest=new ArrayList<>(suspended.remaining);
        rest.remove(0);
        List<EventAttempt> complete=new ArrayList<>(suspended.completed);
        prependOutcome(resolved,rest,complete);
        State next=advance(new State(rest,complete,null),Objects.requireNonNull(evaluator));
        resumedStates.put(suspended,Boolean.TRUE);
        return next;
    }
    private State advance(State state,Evaluator evaluator){
        List<Work> remaining=new ArrayList<>(state.remaining);
        List<EventAttempt> completed=new ArrayList<>(state.completed);
        while(!remaining.isEmpty()){
            Work work=remaining.remove(0);
            Outcome result=Objects.requireNonNull(evaluator.evaluate(work.attempt,work.lineage),"outcome");
            validateLineage(work.lineage,result.lineage);
            if(result.kind==Outcome.Kind.PENDING){
                if(!work.attempt.id().equals(result.attempt.id()))
                    throw new IllegalArgumentException("Different pending attempt identity");
                remaining.add(0,new Work(result.attempt,result.lineage));
                return new State(remaining,completed,result.pendingAbility);
            }
            prependOutcome(result,remaining,completed);
        }
        return new State(remaining,completed,null);
    }
    private static void validateLineage(EventFoundation.Lineage original,
            EventFoundation.Lineage updated) {
        if (!original.root().equals(updated.root()))
            throw new IllegalArgumentException("Different event lineage root");
        // A continuation may consume more effects, never forget previously consumed ones.
        // The lineage contract currently exposes membership only; track all consumed IDs
        // through an explicit snapshot before accepting external outcomes.
        for (UUID id : original.consumedIds())
            if (!updated.consumed(id))
                throw new IllegalArgumentException("Consumed effect lost");
    }
    private static void prependOutcome(Outcome result,List<Work> remaining,List<EventAttempt> completed){
        switch(result.kind){
            case COMMIT: completed.add(result.attempt); break;
            case REEVALUATE: remaining.add(0,new Work(result.attempt,result.lineage)); break;
            case PREVENT: break;
            case EXPAND:
                for(int i=result.children.size()-1;i>=0;i--)
                    remaining.add(0,new Work(result.children.get(i),result.lineage.child()));
                break;
            default: throw new IllegalArgumentException("Unexpected pending outcome");
        }
    }
}
