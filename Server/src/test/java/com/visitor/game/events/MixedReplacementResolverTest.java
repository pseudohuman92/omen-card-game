package com.visitor.game.events;

import java.util.Arrays;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class MixedReplacementResolverTest {
    private final UUID card=UUID.randomUUID(), controller=UUID.randomUUID();
    private final EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
    private final EventFoundation.Registry registry=new EventFoundation.Registry();
    private final OptionalReplacementPreferences prefs=new OptionalReplacementPreferences(registry);
    private final MixedReplacementResolver resolver=new MixedReplacementResolver();
    private final EventAbilities.RulesView view=id->new SourceSnapshot(card,controller,"Play",1);
    private TypedAttempts.DealDamage damage(int n) {
        return new TypedAttempts.DealDamage(EventId.fresh(),null,cause,controller,card,UUID.randomUUID(),n,false);
    }
    private EventAbilities.Replacement<TypedAttempts.DealDamage> replacement(UUID id,int delta) {
        return new EventAbilities.Replacement<TypedAttempts.DealDamage>() {
            public UUID id(){return id;}
            public UUID sourceCardId(){return card;}
            public EventAbility.SourcePolicy sourcePolicy(){return EventAbility.SourcePolicy.WHILE_IN_PLAY;}
            public Class<TypedAttempts.DealDamage> attemptType(){return TypedAttempts.DealDamage.class;}
            public boolean applies(TypedAttempts.DealDamage a,EventAbilities.RulesView v){return true;}
            public ReplacementResult propose(TypedAttempts.DealDamage a,EventAbilities.RulesView v){
                return ReplacementResult.rewrite(damage(a.amount()+delta));
            }
        };
    }
    private void register(UUID... ids) {
        for(UUID id:ids) registry.register(id,new SourceSnapshot(card,controller,"Play",1),true);
    }
    private MixedReplacementResolver.Step eval(TypedAttempts.DealDamage attempt,MixedReplacementResolver.Binding... bindings){
        return resolver.evaluate(attempt,new EventFoundation.Lineage(attempt.id()),registry,Arrays.asList(bindings),prefs,view);
    }
    @Test public void mixedOrderPromptsBeforeLaterMandatory() {
        UUID opt=UUID.randomUUID(), mandatory=UUID.randomUUID(); register(opt,mandatory);
        MixedReplacementResolver.Step s=eval(damage(1),new MixedReplacementResolver.Binding(replacement(mandatory,10),false),
                new MixedReplacementResolver.Binding(replacement(opt,2),true));
        assertTrue(s.awaitingChoice()); assertEquals(opt,s.pendingAbility());
        assertEquals(1,((TypedAttempts.DealDamage)s.attempt()).amount());
    }
    @Test public void autoYesAppliesThenMandatory() {
        UUID opt=UUID.randomUUID(), mandatory=UUID.randomUUID(); register(opt,mandatory);
        prefs.set(controller,opt,OptionalReplacementPreferences.Choice.AUTO_YES);
        MixedReplacementResolver.Step s=eval(damage(1),new MixedReplacementResolver.Binding(replacement(opt,2),true),
                new MixedReplacementResolver.Binding(replacement(mandatory,10),false));
        assertEquals(13,((TypedAttempts.DealDamage)s.attempt()).amount());
    }
    @Test public void autoNoSkipsAndConsumes() {
        UUID opt=UUID.randomUUID(); register(opt);
        prefs.set(controller,opt,OptionalReplacementPreferences.Choice.AUTO_NO);
        MixedReplacementResolver.Step s=eval(damage(1),new MixedReplacementResolver.Binding(replacement(opt,2),true));
        assertEquals(1,((TypedAttempts.DealDamage)s.attempt()).amount());
        assertTrue(s.lineage().consumed(opt));
    }
    @Test public void answerDoesNotReadLaterPreferenceEdit() {
        UUID opt=UUID.randomUUID(); register(opt);
        MixedReplacementResolver.Binding b=new MixedReplacementResolver.Binding(replacement(opt,2),true);
        MixedReplacementResolver.Step pending=eval(damage(1),b);
        prefs.set(controller,opt,OptionalReplacementPreferences.Choice.AUTO_NO);
        MixedReplacementResolver.Step answered=resolver.answer(pending,controller,opt,PendingOptionalReplacement.Answer.APPLY,
                registry,Arrays.asList(b),view);
        assertEquals(3,((TypedAttempts.DealDamage)answered.attempt()).amount());
    }
    @Test public void declineConsumesWithoutMutation() {
        UUID opt=UUID.randomUUID(); register(opt);
        MixedReplacementResolver.Binding b=new MixedReplacementResolver.Binding(replacement(opt,2),true);
        MixedReplacementResolver.Step pending=eval(damage(1),b);
        MixedReplacementResolver.Step answered=resolver.answer(pending,controller,opt,PendingOptionalReplacement.Answer.DECLINE,
                registry,Arrays.asList(b),view);
        assertEquals(1,((TypedAttempts.DealDamage)answered.attempt()).amount());
        assertTrue(answered.lineage().consumed(opt));
    }
    @Test public void foreignControllerCannotAnswer() {
        UUID opt=UUID.randomUUID(); register(opt);
        MixedReplacementResolver.Binding b=new MixedReplacementResolver.Binding(replacement(opt,2),true);
        MixedReplacementResolver.Step pending=eval(damage(1),b);
        assertThrows(SecurityException.class,()->resolver.answer(pending,UUID.randomUUID(),opt,
                PendingOptionalReplacement.Answer.APPLY,registry,Arrays.asList(b),view));
    }
    @Test public void expiredAbilityCannotAnswer() {
        UUID opt=UUID.randomUUID(); register(opt);
        MixedReplacementResolver.Binding b=new MixedReplacementResolver.Binding(replacement(opt,2),true);
        MixedReplacementResolver.Step pending=eval(damage(1),b);
        registry.unregister(opt);
        assertThrows(IllegalStateException.class,()->resolver.answer(pending,controller,opt,
                PendingOptionalReplacement.Answer.APPLY,registry,Arrays.asList(b),view));
    }
    @Test public void mandatoryExpansionReturnsChildrenWithConsumedLineage() {
        UUID id=UUID.randomUUID();register(id);
        TypedAttempts.DealDamage original=damage(1);
        EventAbilities.Replacement<TypedAttempts.DealDamage> expanding=new EventAbilities.Replacement<TypedAttempts.DealDamage>() {
            public UUID id(){return id;}
            public UUID sourceCardId(){return card;}
            public EventAbility.SourcePolicy sourcePolicy(){return EventAbility.SourcePolicy.WHILE_IN_PLAY;}
            public Class<TypedAttempts.DealDamage> attemptType(){return TypedAttempts.DealDamage.class;}
            public boolean applies(TypedAttempts.DealDamage a,EventAbilities.RulesView v){return true;}
            public ReplacementResult propose(TypedAttempts.DealDamage a,EventAbilities.RulesView v){
                return ReplacementResult.expand(Arrays.asList(damage(2),damage(3)));
            }
        };
        MixedReplacementResolver.Step result=eval(original,new MixedReplacementResolver.Binding(expanding,false));
        assertTrue(result.expanded());
        assertEquals(2,result.children().size());
        assertTrue(result.lineage().consumed(id));
        assertNull(result.attempt());
        assertThrows(UnsupportedOperationException.class,()->result.children().clear());
    }

}
