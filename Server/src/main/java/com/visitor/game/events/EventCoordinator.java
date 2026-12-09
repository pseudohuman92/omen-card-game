package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Isolated frame coordinator. It records caller-supplied committed outcomes only:
 * it cannot select replacements, mutate Game or dispatch legacy/typed triggers.
 */
public final class EventCoordinator {
    private final EventFoundation.Registry registry = new EventFoundation.Registry();
    public EventFoundation.Registry registry() { return registry; }

    public static final class ActionFrame {
        private final EventFoundation.Frame frame = new EventFoundation.Frame();
        private final List<CommittedOutcome> outcomes = new ArrayList<>();
        private boolean closed;
        private java.util.Set<EventId> recordedAttemptIds = new java.util.HashSet<>();

        public long nextSequence() { return frame.nextSequence(); }

        /** Caller must supply the actual committed outcome and chronologically numbered facts. */
        public void record(CommittedOutcome outcome) {
            if (closed) throw new IllegalStateException("Frame closed");
            Objects.requireNonNull(outcome, "outcome");
            if (recordedAttemptIds.contains(outcome.attemptId()))
                throw new IllegalArgumentException("Attempt already recorded in this frame");
            if (outcome.isPrevented() && !outcome.facts().isEmpty())
                throw new IllegalArgumentException("Prevented outcome has facts");
            long expected = frame.nextSequence();
            for (EventFact fact : outcome.facts()) {
                if (fact.sequence() != expected++)
                    throw new IllegalArgumentException("Noncontiguous fact sequence");
            }
            ((ArrayList<CommittedOutcome>)outcomes).ensureCapacity(outcomes.size()+1);
            // Reserve the identity first; if fact publication fails, remove
            // it so the caller can safely retry the rejected frame entry.
            if(!recordedAttemptIds.add(outcome.attemptId()))
                throw new IllegalArgumentException("Attempt already recorded in this frame");
            try {
                frame.recordAll(outcome.facts());
                outcomes.add(outcome);
            } catch(RuntimeException | Error failure) {
                recordedAttemptIds.remove(outcome.attemptId());
                throw failure;
            }
        }
        /** Validate the entire parent transcript before publishing any child. */
        public void recordAll(List<CommittedOutcome> batch) {
            if(closed)throw new IllegalStateException("Frame closed");
            Objects.requireNonNull(batch,"batch");
            java.util.Set<EventId> nextIds=new java.util.HashSet<>(recordedAttemptIds);
            java.util.List<EventFact> nextFacts=new ArrayList<>();
            long expected=frame.nextSequence();
            for(CommittedOutcome outcome:batch) {
                Objects.requireNonNull(outcome,"outcome");
                if(!nextIds.add(outcome.attemptId()))
                    throw new IllegalArgumentException("Duplicate parent attempt");
                if(outcome.isPrevented() && !outcome.facts().isEmpty())
                    throw new IllegalArgumentException("Prevented outcome has facts");
                for(EventFact fact:outcome.facts()) {
                    Objects.requireNonNull(fact,"fact");
                    if(fact.sequence()!=expected++)
                        throw new IllegalArgumentException("Noncontiguous parent fact sequence");
                    nextFacts.add(fact);
                }
            }
            ((ArrayList<CommittedOutcome>)outcomes).ensureCapacity(outcomes.size()+batch.size());
            frame.reserve(nextFacts.size());
            frame.recordAll(nextFacts);
            outcomes.addAll(batch);
            recordedAttemptIds=nextIds;
        }
        public void close() { closed = true; }
        public boolean isClosed() { return closed; }
        public List<EventFact> facts() { return frame.facts(); }
        public List<CommittedOutcome> outcomes() {
            return Collections.unmodifiableList(new ArrayList<>(outcomes));
        }
    }

    public ActionFrame newFrame() { return new ActionFrame(); }
}
