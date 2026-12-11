package com.visitor.game.tutorial;

import com.visitor.game.parts.Game;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;

import java.util.UUID;

/**
 * Enforces Hybrid step validation (DD-1): strict scripted step predicates in Chapters 1–6
 * (preventing soft-locks without mutating {@link Game}), and full rules-legal free-play in Chapter 7.
 */
public final class TutorialStepGuard {

    public static final class ValidationResult {
        public final boolean allowed;
        public final String nudgeText;

        private ValidationResult(boolean allowed, String nudgeText) {
            this.allowed = allowed;
            this.nudgeText = nudgeText == null ? "" : nudgeText;
        }

        public static ValidationResult allow() {
            return new ValidationResult(true, "");
        }

        public static ValidationResult reject(String nudgeText) {
            return new ValidationResult(false, nudgeText);
        }
    }

    private TutorialStepGuard() {}

    public static ValidationResult validate(TutorialSession session, Game game, UUID playerId, ClientGameMessage message) {
        if (session == null || game == null || message == null) {
            return ValidationResult.reject("Tutorial session is not active.");
        }
        if (message.hasConcede() || message.hasTutorialControl()) {
            return ValidationResult.allow();
        }
        TutorialScenarioCatalog.ScenarioDefinition scenario = session.getScenario();
        if (!scenario.strictSteps) {
            // Chapter 7 (Graduation Skirmish): all rules-legal moves are permitted.
            return ValidationResult.allow();
        }
        if (session.isChapterComplete()) {
            return ValidationResult.reject("Chapter complete! Select Next Chapter or Restart to continue.");
        }
        TutorialStep step = session.currentStep();
        if (step == null) {
            return ValidationResult.allow();
        }
        if (step.awaitingAck) {
            return ValidationResult.reject(step.nudgeText.isEmpty()
                    ? "Tap Continue or the highlighted zone to proceed."
                    : step.nudgeText);
        }
        if (step.expectedAction == null || step.expectedAction.test(game, playerId, message)) {
            return ValidationResult.allow();
        }
        return ValidationResult.reject(step.nudgeText.isEmpty()
                ? step.hintText
                : step.nudgeText);
    }
}
