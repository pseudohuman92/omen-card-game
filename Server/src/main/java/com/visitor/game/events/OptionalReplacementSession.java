package com.visitor.game.events;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One suspended optional-replacement decision. Evaluation is pure: this session
 * never mutates Game, publishes facts, or opens a response window itself.
 * A match owner must retain the session until the authenticated answer arrives.
 */
public final class OptionalReplacementSession {
    private final MixedReplacementResolver resolver;
    private final PendingOptionalReplacement decision;
    private final MixedReplacementResolver.Step suspended;
    private final EventFoundation.Registry registry;
    private final List<MixedReplacementResolver.Binding> bindings;
    private final EventAbilities.RulesView view;
    private boolean answered;

    public OptionalReplacementSession(MixedReplacementResolver resolver,
            MixedReplacementResolver.Step suspended,
            EventFoundation.Registry registry,
            List<MixedReplacementResolver.Binding> bindings,
            EventAbilities.RulesView view) {
        this(resolver, suspended, registry, bindings, view, UUID.randomUUID());
    }

    public OptionalReplacementSession(MixedReplacementResolver resolver,
            MixedReplacementResolver.Step suspended,
            EventFoundation.Registry registry,
            List<MixedReplacementResolver.Binding> bindings,
            EventAbilities.RulesView view,
            UUID decisionId) {
        this.resolver=Objects.requireNonNull(resolver,"resolver");
        this.suspended=Objects.requireNonNull(suspended,"suspended");
        this.registry=Objects.requireNonNull(registry,"registry");
        this.bindings=java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(Objects.requireNonNull(bindings,"bindings")));
        if(this.bindings.contains(null))throw new IllegalArgumentException("Null binding");
        this.view=Objects.requireNonNull(view,"view");
        if(!suspended.awaitingChoice() || suspended.pendingSource()==null
                || suspended.attempt()==null)
            throw new IllegalArgumentException("No suspended optional replacement");
        String approvedText=null;
        boolean found=false;
        for(MixedReplacementResolver.Binding binding:this.bindings)
            if(binding.ability.id().equals(suspended.pendingAbility())) {
                if(found)throw new IllegalArgumentException("Duplicate pending ability binding");
                found=true;
                approvedText=binding.approvedText;
            }
        if(!found)throw new IllegalArgumentException("Missing pending ability binding");
        decision=new PendingOptionalReplacement(Objects.requireNonNull(decisionId,"decisionId"),
                suspended.pendingAbility(),suspended.pendingController(),
                suspended.attempt().id(),suspended.pendingSource(),
                OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,
                suspended.attempt(),approvedText);
    }

    public PendingOptionalReplacement decision(){return decision;}
    public boolean answered(){return answered;}

    /**
     * A preference edit after issuance never answers or reinterprets this
     * decision. Revalidate the live source and applicable replacement on answer.
     * A rejected answer leaves the original prompt available for a valid retry.
     */
    public synchronized MixedReplacementResolver.Step answer(UUID actor,UUID decisionId,
            PendingOptionalReplacement.Answer response) {
        if(answered)throw new IllegalStateException("Decision already answered");
        decision.validateResponse(actor,decisionId,response);
        MixedReplacementResolver.Step resolved=resolver.answer(suspended,actor,
                decision.abilityId(),response,registry,bindings,view);
        if(resolved.awaitingChoice())
            throw new IllegalStateException("Response did not resolve pending choice");
        answered=true;
        return resolved;
    }
}
