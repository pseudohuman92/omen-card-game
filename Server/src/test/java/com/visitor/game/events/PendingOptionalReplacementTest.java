package com.visitor.game.events;

import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Pending prompt captures its original choice independent of later preference edits. */
public class PendingOptionalReplacementTest {
    private final EventFoundation.Registry registry = new EventFoundation.Registry();
    private final OptionalReplacementPreferences preferences = new OptionalReplacementPreferences(registry);
    private final UUID card = UUID.randomUUID(), controller = UUID.randomUUID(), ability = UUID.randomUUID();
    private final SourceSnapshot source = new SourceSnapshot(card,controller,"Play",1);
    private PendingOptionalReplacement issue() {
        return new PendingOptionalReplacement(UUID.randomUUID(),ability,controller,EventId.fresh(),source,
                preferences.get(ability));
    }
    @Test public void promptRetainsAskAfterAutoYesEdit() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        preferences.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prompt.preferenceAtIssue());
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_YES,preferences.get(ability));
    }
    @Test public void promptRetainsAskAfterAutoNoEdit() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        preferences.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_NO);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prompt.preferenceAtIssue());
    }
    @Test public void revocationDoesNotChangeIssuedPrompt() {
        registry.register(ability,source,true);
        preferences.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        PendingOptionalReplacement prompt=issue();
        preferences.set(controller,ability,OptionalReplacementPreferences.Choice.ASK_EVERY_TIME);
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_YES,prompt.preferenceAtIssue());
    }
    @Test public void currentPromptStillAcceptsApplyAfterPreferenceEdit() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        preferences.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_NO);
        assertEquals(PendingOptionalReplacement.Answer.APPLY,
                prompt.validateResponse(controller,prompt.decisionId(),PendingOptionalReplacement.Answer.APPLY));
    }
    @Test public void currentPromptStillAcceptsDeclineAfterPreferenceEdit() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        preferences.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        assertEquals(PendingOptionalReplacement.Answer.DECLINE,
                prompt.validateResponse(controller,prompt.decisionId(),PendingOptionalReplacement.Answer.DECLINE));
    }
    @Test public void wrongControllerCannotAnswer() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        assertThrows(SecurityException.class,()->prompt.validateResponse(UUID.randomUUID(),prompt.decisionId(),
                PendingOptionalReplacement.Answer.APPLY));
    }
    @Test public void staleDecisionIdCannotAnswer() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        assertThrows(IllegalArgumentException.class,()->prompt.validateResponse(controller,UUID.randomUUID(),
                PendingOptionalReplacement.Answer.APPLY));
    }
    @Test public void nullAnswerIsRejected() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        assertThrows(NullPointerException.class,()->prompt.validateResponse(controller,prompt.decisionId(),null));
    }
    @Test public void sourceControllerMismatchAtIssuanceIsRejected() {
        assertThrows(IllegalArgumentException.class,()->new PendingOptionalReplacement(UUID.randomUUID(),ability,
                UUID.randomUUID(),EventId.fresh(),source,OptionalReplacementPreferences.Choice.ASK_EVERY_TIME));
    }
    @Test public void capturesStableAttemptAndSourceIdentity() {
        registry.register(ability,source,true);
        PendingOptionalReplacement prompt=issue();
        assertEquals(ability,prompt.abilityId());
        assertSame(source,prompt.sourceAtIssue());
        assertNotNull(prompt.attemptId());
    }
}
