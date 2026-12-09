package com.visitor.game.events;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.function.Function;
import org.junit.Test;
import static org.junit.Assert.*;

/** Mandatory ordering only: no optional decisions, live Game mutation or trigger dispatch. */
public class MandatoryReplacementResolverTest {
    private final EventCause cause = new EventCause(EventCause.Kind.RULE,null,null);
    private final UUID player = UUID.randomUUID(), card = UUID.randomUUID();
    private final EventAbilities.RulesView view = id -> new SourceSnapshot(card,player,"Play",1);
    private TypedAttempts.DealDamage damage(int amount) {
        return new TypedAttempts.DealDamage(EventId.fresh(),null,cause,player,card,UUID.randomUUID(),amount,false);
    }
    private EventAbilities.Replacement<TypedAttempts.DealDamage> ability(UUID id,
            Function<TypedAttempts.DealDamage,ReplacementResult> effect,
            java.util.function.Predicate<TypedAttempts.DealDamage> condition) {
        return new EventAbilities.Replacement<TypedAttempts.DealDamage>() {
            public UUID id(){return id;}
            public UUID sourceCardId(){return card;}
            public EventAbility.SourcePolicy sourcePolicy(){return EventAbility.SourcePolicy.WHILE_IN_PLAY;}
            public Class<TypedAttempts.DealDamage> attemptType(){return TypedAttempts.DealDamage.class;}
            public boolean applies(TypedAttempts.DealDamage a,EventAbilities.RulesView v){return condition.test(a);}
            public ReplacementResult propose(TypedAttempts.DealDamage a,EventAbilities.RulesView v){return effect.apply(a);}
        };
    }
    private EventFoundation.Registry registry(UUID... ids) {
        EventFoundation.Registry registry = new EventFoundation.Registry();
        for(UUID id:ids) registry.register(id,new SourceSnapshot(card,player,"Play",1),true);
        return registry;
    }
    private MandatoryReplacementResolver.Result resolve(TypedAttempts.DealDamage attempt,
            EventFoundation.Registry registry, EventAbilities.Replacement<?>... abilities) {
        return new MandatoryReplacementResolver().resolve(attempt,new EventFoundation.Lineage(attempt.id()),
                registry,Arrays.asList(abilities),view);
    }
    @Test public void noReplacementPreservesOriginalAttempt() {
        TypedAttempts.DealDamage a=damage(2);
        assertSame(a,resolve(a,registry()).attempts().get(0));
    }
    @Test public void registrationOrderOverridesInputListOrder() {
        UUID first=UUID.randomUUID(),second=UUID.randomUUID();
        TypedAttempts.DealDamage a=damage(1);
        EventAbilities.Replacement<TypedAttempts.DealDamage> one=ability(first,x->ReplacementResult.rewrite(damage(x.amount()+1)),x->true);
        EventAbilities.Replacement<TypedAttempts.DealDamage> two=ability(second,x->ReplacementResult.rewrite(damage(x.amount()*2)),x->true);
        MandatoryReplacementResolver.Result result=resolve(a,registry(first,second),two,one);
        assertEquals(4,((TypedAttempts.DealDamage)result.attempts().get(0)).amount());
        assertEquals(Arrays.asList(first,second),result.appliedAbilityIds());
    }
    @Test public void applicabilityReevaluatesAfterRewrite() {
        UUID first=UUID.randomUUID(),second=UUID.randomUUID();
        EventAbilities.Replacement<TypedAttempts.DealDamage> one=ability(first,x->ReplacementResult.rewrite(damage(5)),x->true);
        EventAbilities.Replacement<TypedAttempts.DealDamage> two=ability(second,x->ReplacementResult.prevent(),x->x.amount()==5);
        assertTrue(resolve(damage(1),registry(second,first),one,two).prevented());
    }
    @Test public void preventionStopsFurtherReplacements() {
        UUID first=UUID.randomUUID(),second=UUID.randomUUID();
        EventAbilities.Replacement<TypedAttempts.DealDamage> one=ability(first,x->ReplacementResult.prevent(),x->true);
        EventAbilities.Replacement<TypedAttempts.DealDamage> two=ability(second,x->{fail("Must not run");return ReplacementResult.prevent();},x->true);
        assertEquals(Collections.singletonList(first),resolve(damage(1),registry(first,second),one,two).appliedAbilityIds());
    }
    @Test public void sameAbilityAppliesAtMostOnceAfterRewrite() {
        UUID id=UUID.randomUUID();
        EventAbilities.Replacement<TypedAttempts.DealDamage> one=ability(id,x->ReplacementResult.rewrite(damage(x.amount()+1)),x->true);
        assertEquals(2,((TypedAttempts.DealDamage)resolve(damage(1),registry(id),one).attempts().get(0)).amount());
    }
    @Test public void expansionChildrenInheritConsumedLineage() {
        UUID id=UUID.randomUUID();
        EventAbilities.Replacement<TypedAttempts.DealDamage> one=ability(id,x->ReplacementResult.expand(Arrays.asList(damage(2),damage(3))),x->true);
        MandatoryReplacementResolver.Result result=resolve(damage(1),registry(id),one);
        assertEquals(2,result.attempts().size());
        assertEquals(Collections.singletonList(id),result.appliedAbilityIds());
    }
    @Test public void eachExpandedChildCanApplyAnotherReplacement() {
        UUID first=UUID.randomUUID(),second=UUID.randomUUID();
        EventAbilities.Replacement<TypedAttempts.DealDamage> one=ability(first,x->ReplacementResult.expand(Arrays.asList(damage(2),damage(3))),x->true);
        EventAbilities.Replacement<TypedAttempts.DealDamage> two=ability(second,x->ReplacementResult.rewrite(damage(x.amount()+10)),x->true);
        MandatoryReplacementResolver.Result result=resolve(damage(1),registry(first,second),one,two);
        assertEquals(12,((TypedAttempts.DealDamage)result.attempts().get(0)).amount());
        assertEquals(13,((TypedAttempts.DealDamage)result.attempts().get(1)).amount());
    }
    @Test public void unmatchedTypeIsNotInvoked() {
        UUID id=UUID.randomUUID();
        EventAbilities.Replacement<TypedAttempts.DealDamage> one=ability(id,x->ReplacementResult.prevent(),x->true);
        TypedAttempts.DrawOne draw=new TypedAttempts.DrawOne(EventId.fresh(),null,cause,player);
        MandatoryReplacementResolver.Result result=new MandatoryReplacementResolver().resolve(draw,
                new EventFoundation.Lineage(draw.id()),registry(id),Collections.singletonList(one),view);
        assertSame(draw,result.attempts().get(0));
    }
    @Test public void unregisteredReplacementIsIgnored() {
        UUID id=UUID.randomUUID();
        assertEquals(1,resolve(damage(1),registry(),ability(id,x->ReplacementResult.prevent(),x->true)).attempts().size());
    }
    @Test public void resultListsAreImmutable() {
        MandatoryReplacementResolver.Result result=resolve(damage(1),registry());
        assertThrows(UnsupportedOperationException.class,()->result.attempts().clear());
        assertThrows(UnsupportedOperationException.class,()->result.appliedAbilityIds().clear());
    }
}
