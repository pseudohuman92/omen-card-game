package com.visitor.game.events;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure depth-first replacement operation. No authoritative state is committed
 * until all generated descendants and manual optional decisions finish.
 */
public final class MixedReplacementOperation {
    private final ReplacementChildContinuation continuation = new ReplacementChildContinuation();
    private final MixedReplacementResolver resolver = new MixedReplacementResolver();
    private final EventFoundation.Registry registry;
    private final List<MixedReplacementResolver.Binding> bindings;
    private final OptionalReplacementPreferences preferences;
    private final EventAbilities.RulesView view;
    private final java.util.function.Supplier<UUID> decisionIdSupplier;
    private ReplacementChildContinuation.State state;
    private OptionalReplacementSession pending;
    private MixedReplacementResolver.Step evaluatedPending;

    public MixedReplacementOperation(EventFoundation.Registry registry,
            List<MixedReplacementResolver.Binding> bindings,
            OptionalReplacementPreferences preferences, EventAbilities.RulesView view) {
        this(registry, bindings, preferences, view, UUID::randomUUID);
    }

    public MixedReplacementOperation(EventFoundation.Registry registry,
            List<MixedReplacementResolver.Binding> bindings,
            OptionalReplacementPreferences preferences, EventAbilities.RulesView view,
            java.util.function.Supplier<UUID> decisionIdSupplier) {
        this.registry=Objects.requireNonNull(registry,"registry");
        this.bindings=Collections.unmodifiableList(new java.util.ArrayList<>(
                Objects.requireNonNull(bindings,"bindings")));
        if(this.bindings.contains(null))throw new IllegalArgumentException("Null binding");
        this.preferences=Objects.requireNonNull(preferences,"preferences");
        this.view=Objects.requireNonNull(view,"view");
        this.decisionIdSupplier=Objects.requireNonNull(decisionIdSupplier,"decisionIdSupplier");
    }

    public void start(EventAttempt root) {
        if(state!=null)throw new IllegalStateException("Operation already started");
        Objects.requireNonNull(root,"root");
        state=continuation.start(root,new EventFoundation.Lineage(root.id()),this::evaluate);
        capturePending();
    }

    private ReplacementChildContinuation.Outcome evaluate(EventAttempt attempt,
            EventFoundation.Lineage lineage) {
        MixedReplacementResolver.Step step=resolver.evaluate(attempt,lineage,registry,bindings,preferences,view);
        if(step.awaitingChoice())evaluatedPending=step;
        return convert(step);
    }

    private static ReplacementChildContinuation.Outcome convert(MixedReplacementResolver.Step step) {
        if(step.awaitingChoice())
            return ReplacementChildContinuation.Outcome.pending(
                    step.attempt(),step.lineage(),step.pendingAbility());
        if(step.prevented())return ReplacementChildContinuation.Outcome.prevent(step.lineage());
        if(step.expanded())return ReplacementChildContinuation.Outcome.expand(
                step.children(),step.lineage());
        return ReplacementChildContinuation.Outcome.commit(step.attempt(),step.lineage());
    }

    private void capturePending() {
        pending=null;
        if(state.awaitingChoice()) {
            // Re-evaluating here could invoke replacement predicates twice and
            // reinterpret an already-issued prompt after preference edits.
            MixedReplacementResolver.Step step=evaluatedPending;
            if(step==null || !step.awaitingChoice()
                    || !step.pendingAbility().equals(state.pendingAbility())
                    || !step.attempt().id().equals(state.pendingAttempt().id())
                    || !step.lineage().root().equals(state.pendingLineage().root()))
                throw new IllegalStateException("Pending replacement identity changed");
            pending=new OptionalReplacementSession(resolver,step,registry,bindings,view,decisionIdSupplier.get());
        }
        evaluatedPending=null;
    }

    private EventFoundation.Lineage pendingLineage() {
        // A continuation exposes the pending attempt but not its consumed
        // lineage. Until it exposes both, issuance must fail closed rather
        // than reconstructing an incorrect lineage from the root.
        return state.pendingLineage();
    }

    public boolean complete(){return state!=null && state.complete();}
    /** Whether the current one-shot response token has been consumed. */
    public boolean pendingAnswerConsumed(){
        return pending!=null && pending.answered();
    }
    public PendingOptionalReplacement pendingDecision(){
        return pending==null?null:pending.decision();
    }
    public List<EventAttempt> committedAttempts(){
        if(!complete())throw new IllegalStateException("Operation incomplete");
        return state.committedAttempts();
    }

    public void answer(UUID actor,UUID decisionId,PendingOptionalReplacement.Answer answer) {
        if(pending==null)throw new IllegalStateException("No pending optional decision");
        MixedReplacementResolver.Step step=pending.answer(actor,decisionId,answer);
        // Re-evaluate the same rewritten or declined event with its consumed
        // effects before advancing to the next sibling.
        ReplacementChildContinuation.Outcome outcome;
        if(step.prevented())outcome=ReplacementChildContinuation.Outcome.prevent(step.lineage());
        else if(step.expanded())outcome=ReplacementChildContinuation.Outcome.expand(
                step.children(),step.lineage());
        else outcome=ReplacementChildContinuation.Outcome.reevaluate(
                step.attempt(),step.lineage());
        state=continuation.resume(state,outcome,this::evaluate);
        capturePending();
    }
}
