package com.visitor.game.events;

import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Typed ability definitions and captured immutable facts, without event dispatch. */
public class EventAbilityContractTest {
    private final EventCause cause = new EventCause(EventCause.Kind.ACTION, null, null);
    private final UUID card = UUID.randomUUID(), controller = UUID.randomUUID(), ability = UUID.randomUUID();
    private SourceSnapshot source() { return new SourceSnapshot(card,controller,"Play",2); }
    private TypedFacts.CardDrawn fact() {
        return new TypedFacts.CardDrawn(EventId.fresh(),cause,0,controller,UUID.randomUUID());
    }
    private EventAbilities.Trigger<TypedFacts.CardDrawn> trigger() {
        return new EventAbilities.Trigger<TypedFacts.CardDrawn>() {
            public UUID id() { return ability; }
            public UUID sourceCardId() { return card; }
            public EventAbility.SourcePolicy sourcePolicy() { return EventAbility.SourcePolicy.WHILE_IN_PLAY; }
            public Class<TypedFacts.CardDrawn> factType() { return TypedFacts.CardDrawn.class; }
            public boolean matches(TypedFacts.CardDrawn fact, SourceSnapshot snapshot) {
                return fact.playerId().equals(snapshot.controllerId());
            }
            public EventAbilities.CapturedTrigger capture(TypedFacts.CardDrawn fact, SourceSnapshot snapshot) {
                return new EventAbilities.CapturedTrigger(id(),snapshot,fact);
            }
        };
    }
    @Test public void triggerDefinitionExposesTypedFactFamily() {
        assertEquals(TypedFacts.CardDrawn.class,trigger().factType());
        EventAbility.validate(trigger());
    }
    @Test public void triggerMatchesOccurrenceSnapshotNotLiveCard() {
        TypedFacts.CardDrawn fact=fact();
        assertTrue(trigger().matches(fact,source()));
        assertFalse(trigger().matches(fact,new SourceSnapshot(card,UUID.randomUUID(),"Play",2)));
    }
    @Test public void capturedTriggerRetainsOccurrenceControllerAndGeneration() {
        TypedFacts.CardDrawn fact=fact();
        EventAbilities.CapturedTrigger captured=trigger().capture(fact,source());
        assertEquals(controller,captured.source().controllerId());
        assertEquals(2,captured.source().battlefieldGeneration());
        assertSame(fact,captured.fact());
        assertEquals(ability,captured.abilityId());
    }
    @Test public void capturedTriggerRejectsMissingInputs() {
        assertThrows(NullPointerException.class,()->new EventAbilities.CapturedTrigger(null,source(),fact()));
        assertThrows(NullPointerException.class,()->new EventAbilities.CapturedTrigger(ability,null,fact()));
        assertThrows(NullPointerException.class,()->new EventAbilities.CapturedTrigger(ability,source(),null));
    }
    @Test public void sourcePolicyRemainsExplicit() {
        assertEquals(EventAbility.SourcePolicy.WHILE_IN_PLAY,trigger().sourcePolicy());
        assertEquals(3,EventAbility.SourcePolicy.values().length);
    }
    @Test public void replacementDeclarationDoesNotExecuteOrSelectEffects() {
        EventAbilities.Replacement<TypedAttempts.DrawOne> replacement =
                new EventAbilities.Replacement<TypedAttempts.DrawOne>() {
                    public UUID id(){return ability;}
                    public UUID sourceCardId(){return card;}
                    public EventAbility.SourcePolicy sourcePolicy(){return EventAbility.SourcePolicy.WHILE_IN_PLAY;}
                    public Class<TypedAttempts.DrawOne> attemptType(){return TypedAttempts.DrawOne.class;}
                    public boolean applies(TypedAttempts.DrawOne attempt,EventAbilities.RulesView view){
                        return view.source(card)!=null;
                    }
                    public ReplacementResult propose(TypedAttempts.DrawOne attempt,EventAbilities.RulesView view){
                        return ReplacementResult.prevent();
                    }
                };
        TypedAttempts.DrawOne draw=new TypedAttempts.DrawOne(EventId.fresh(),null,cause,controller);
        assertTrue(replacement.applies(draw,id->id.equals(card)?source():null));
        assertEquals(ReplacementResult.Kind.PREVENT,replacement.propose(draw,id->source()).kind());
    }
}
