package com.visitor.game.events;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable decision issued for one optional replacement. Subsequent preference
 * edits cannot modify the already-issued prompt or its answer.
 */
public final class PendingOptionalReplacement {
    public enum Answer { APPLY, DECLINE }
    private final UUID decisionId;
    private final UUID abilityId;
    private final UUID controllerId;
    private final EventId attemptId;
    private final SourceSnapshot sourceAtIssue;
    private final OptionalReplacementPreferences.Choice preferenceAtIssue;
    private final EventAttempt proposedAttempt;
    private final String approvedText;

    public PendingOptionalReplacement(UUID decisionId, UUID abilityId, UUID controllerId,
            EventId attemptId, SourceSnapshot sourceAtIssue,
            OptionalReplacementPreferences.Choice preferenceAtIssue) {
        this(decisionId,abilityId,controllerId,attemptId,sourceAtIssue,preferenceAtIssue,null,null);
    }

    public PendingOptionalReplacement(UUID decisionId, UUID abilityId, UUID controllerId,
            EventId attemptId, SourceSnapshot sourceAtIssue,
            OptionalReplacementPreferences.Choice preferenceAtIssue,
            EventAttempt proposedAttempt, String approvedText) {
        this.decisionId = Objects.requireNonNull(decisionId, "decision");
        this.abilityId = Objects.requireNonNull(abilityId, "ability");
        this.controllerId = Objects.requireNonNull(controllerId, "controller");
        this.attemptId = Objects.requireNonNull(attemptId, "attempt");
        this.sourceAtIssue = Objects.requireNonNull(sourceAtIssue, "source");
        this.preferenceAtIssue = Objects.requireNonNull(preferenceAtIssue, "preference");
        if(proposedAttempt!=null && !attemptId.equals(proposedAttempt.id()))
            throw new IllegalArgumentException("Proposed attempt identity mismatch");
        this.proposedAttempt=proposedAttempt;
        this.approvedText=approvedText;
        if (!controllerId.equals(sourceAtIssue.controllerId()))
            throw new IllegalArgumentException("Controller mismatch at issuance");
    }
    public UUID decisionId() { return decisionId; }
    public UUID abilityId() { return abilityId; }
    public UUID controllerId() { return controllerId; }
    public EventId attemptId() { return attemptId; }
    public SourceSnapshot sourceAtIssue() { return sourceAtIssue; }
    public OptionalReplacementPreferences.Choice preferenceAtIssue() { return preferenceAtIssue; }
    public EventAttempt proposedAttempt() { return proposedAttempt; }
    public String approvedText() { return approvedText; }

    /** Validation of a response is separate from current preference state. */
    public Answer validateResponse(UUID respondingController, UUID respondingDecision, Answer answer) {
        Objects.requireNonNull(answer, "answer");
        if (!controllerId.equals(respondingController)) throw new SecurityException("Wrong controller");
        if (!decisionId.equals(respondingDecision)) throw new IllegalArgumentException("Wrong decision");
        return answer;
    }
}
