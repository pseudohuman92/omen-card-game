package com.visitor.game.events;

import java.util.Arrays;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Pending optional choices must not survive a different source incarnation. */
public class MixedReplacementSourceSnapshotTest {
    private final UUID card=UUID.randomUUID(),controller=UUID.randomUUID(),abilityId=UUID.randomUUID();
    private final EventFoundation.Registry registry=new EventFoundation.Registry();
    private final OptionalReplacementPreferences preferences=new OptionalReplacementPreferences(registry);
    private final MixedReplacementResolver resolver=new MixedReplacementResolver();
    private final EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
    private final EventAbilities.RulesView view=id->new SourceSnapshot(card,controller,"Play",1);
    private MixedReplacementResolver.Binding binding() {
        return new MixedReplacementResolver.Binding(new EventAbilities.Replacement<TypedAttempts.DrawOne>() {
            public UUID id(){return abilityId;}
            public UUID sourceCardId(){return card;}
            public EventAbility.SourcePolicy sourcePolicy(){return EventAbility.SourcePolicy.WHILE_IN_PLAY;}
            public Class<TypedAttempts.DrawOne> attemptType(){return TypedAttempts.DrawOne.class;}
            public boolean applies(TypedAttempts.DrawOne a,EventAbilities.RulesView v){return true;}
            public ReplacementResult propose(TypedAttempts.DrawOne a,EventAbilities.RulesView v){return ReplacementResult.prevent();}
        },true);
    }
    private MixedReplacementResolver.Step pending() {
        TypedAttempts.DrawOne draw=new TypedAttempts.DrawOne(EventId.fresh(),null,cause,controller);
        return resolver.evaluate(draw,new EventFoundation.Lineage(draw.id()),registry,
                Arrays.asList(binding()),preferences,view);
    }
    private void register(long generation) {
        registry.register(abilityId,new SourceSnapshot(card,controller,"Play",generation),true);
    }
    private void answer(MixedReplacementResolver.Step pending) {
        resolver.answer(pending,controller,abilityId,PendingOptionalReplacement.Answer.APPLY,
                registry,Arrays.asList(binding()),view);
    }
    @Test public void issuedPromptCapturesSourceGeneration() {
        register(1);
        assertEquals(1,pending().pendingSource().battlefieldGeneration());
    }
    @Test public void reentryWithSameAbilityIdInvalidatesOldPrompt() {
        register(1);
        MixedReplacementResolver.Step prompt=pending();
        registry.unregister(abilityId); register(2);
        assertThrows(IllegalStateException.class,()->answer(prompt));
    }
    @Test public void reentryWithSameGenerationButDifferentZoneInvalidatesPrompt() {
        register(1);
        MixedReplacementResolver.Step prompt=pending();
        registry.unregister(abilityId);
        registry.register(abilityId,new SourceSnapshot(card,controller,"Hand",1),true);
        assertThrows(IllegalStateException.class,()->answer(prompt));
    }
    @Test public void oldControllerPromptCannotSurviveRebind() {
        register(1);
        MixedReplacementResolver.Step prompt=pending();
        registry.rebindController(card,1,UUID.randomUUID());
        assertThrows(IllegalStateException.class,()->answer(prompt));
    }
    @Test public void sameSourcePromptCanStillBeAnswered() {
        register(1);
        assertTrue(resolver.answer(pending(),controller,abilityId,PendingOptionalReplacement.Answer.APPLY,
                registry,Arrays.asList(binding()),view).prevented());
    }
}
