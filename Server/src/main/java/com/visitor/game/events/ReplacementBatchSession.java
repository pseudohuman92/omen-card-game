package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One ordered parent of replacement-aware roots. All generated children are
 * evaluated depth-first; a manual optional choice suspends the entire parent.
 * This class is pure: the match owner alone may commit the completed transcript.
 */
public final class ReplacementBatchSession {
    private final List<EventAttempt> roots;
    private final EventFoundation.Registry registry;
    private final List<MixedReplacementResolver.Binding> bindings;
    private final OptionalReplacementPreferences preferences;
    private final EventAbilities.RulesView view;
    private final java.util.function.Supplier<UUID> decisionIdSupplier;
    private final List<EventAttempt> completed=new ArrayList<>();
    private final java.util.Set<EventId> committedIds=new java.util.HashSet<>();
    private int nextRoot;
    private MixedReplacementOperation current;
    private boolean started;

    public ReplacementBatchSession(List<? extends EventAttempt> roots,
            EventFoundation.Registry registry,List<MixedReplacementResolver.Binding> bindings,
            OptionalReplacementPreferences preferences,EventAbilities.RulesView view) {
        this(roots, registry, bindings, preferences, view, UUID::randomUUID);
    }

    public ReplacementBatchSession(List<? extends EventAttempt> roots,
            EventFoundation.Registry registry,List<MixedReplacementResolver.Binding> bindings,
            OptionalReplacementPreferences preferences,EventAbilities.RulesView view,
            java.util.function.Supplier<UUID> decisionIdSupplier) {
        Objects.requireNonNull(roots,"roots");
        this.roots=Collections.unmodifiableList(new ArrayList<>(roots));
        if(this.roots.contains(null))throw new IllegalArgumentException("Null parent root");
        java.util.Set<EventId> rootIds=new java.util.HashSet<>();
        for(EventAttempt root:this.roots)
            if(!rootIds.add(root.id()))throw new IllegalArgumentException("Duplicate parent root");
        this.registry=Objects.requireNonNull(registry,"registry");
        this.bindings=Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(bindings,"bindings")));
        if(this.bindings.contains(null))throw new IllegalArgumentException("Null binding");
        this.preferences=Objects.requireNonNull(preferences,"preferences");
        this.view=Objects.requireNonNull(view,"view");
        this.decisionIdSupplier=Objects.requireNonNull(decisionIdSupplier,"decisionIdSupplier");
    }

    public void start() {
        if(started)throw new IllegalStateException("Parent already started");
        started=true;
        advance();
    }

    private void appendCompleted() {
        List<EventAttempt> batch=current.committedAttempts();
        java.util.Set<EventId> nextIds=new java.util.HashSet<>(committedIds);
        for(EventAttempt attempt:batch) {
            Objects.requireNonNull(attempt,"completed child");
            if(!nextIds.add(attempt.id()))
                throw new IllegalStateException("Duplicate committed replacement child");
        }
        ((ArrayList<EventAttempt>)completed).ensureCapacity(completed.size()+batch.size());
        completed.addAll(batch);
        committedIds.clear();
        committedIds.addAll(nextIds);
        current=null;
    }

    private void advance() {
        while(current==null && nextRoot<roots.size()) {
            current=new MixedReplacementOperation(registry,bindings,preferences,view,decisionIdSupplier);
            current.start(roots.get(nextRoot++));
            if(current.complete())appendCompleted();
        }
    }

    public boolean complete(){return started && current==null && nextRoot==roots.size();}
    public boolean pendingAnswerConsumed(){
        return current!=null && current.pendingAnswerConsumed();
    }
    public PendingOptionalReplacement pendingDecision(){
        return current==null?null:current.pendingDecision();
    }
    public void answer(UUID actor,UUID decisionId,PendingOptionalReplacement.Answer answer) {
        if(!started || current==null || current.pendingDecision()==null)
            throw new IllegalStateException("No pending parent decision");
        current.answer(actor,decisionId,answer);
        if(current.complete()) {
            appendCompleted();
            advance();
        }
    }
    public List<EventAttempt> committedAttempts() {
        if(!complete())throw new IllegalStateException("Parent still suspended");
        return Collections.unmodifiableList(new ArrayList<>(completed));
    }
}
