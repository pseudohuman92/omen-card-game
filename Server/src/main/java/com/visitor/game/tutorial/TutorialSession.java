package com.visitor.game.tutorial;

import com.visitor.game.parts.Game;
import com.visitor.protocol.ServerGameMessages.TutorialStateUpdate;
import com.visitor.protocol.Types.Phase;

import java.util.UUID;

/**
 * Per-match mutable tutorial controller owned by {@link com.visitor.server.GameServer}.
 * Tracks the active scenario, step cursor, feedback/nudge banner, idle-TTL timestamp,
 * and builds {@link TutorialStateUpdate} snapshots from authoritative {@link Game} state.
 */
public final class TutorialSession {

    private final UUID gameId;
    private final String username;
    private final UUID playerId;
    private final UUID opponentId;
    private volatile TutorialScenarioCatalog.ScenarioDefinition scenario;
    private volatile int stepIndex;
    private volatile boolean chapterComplete;
    private volatile boolean tutorialComplete;
    private volatile String feedbackText = "";
    private volatile String nudgeText = "";
    private volatile long lastActivityMillis;
    private volatile TutorialStateUpdate lastUpdate;

    public TutorialSession(UUID gameId, String username, UUID playerId, UUID opponentId,
                           TutorialScenarioCatalog.ScenarioDefinition initialScenario) {
        this.gameId = gameId;
        this.username = username;
        this.playerId = playerId;
        this.opponentId = opponentId;
        resetToScenario(initialScenario);
    }

    public synchronized void resetToScenario(TutorialScenarioCatalog.ScenarioDefinition nextScenario) {
        this.scenario = nextScenario != null ? nextScenario : TutorialScenarioCatalog.getById(null);
        this.stepIndex = 0;
        this.chapterComplete = false;
        this.tutorialComplete = false;
        this.feedbackText = "";
        this.nudgeText = "";
        touch();
    }

    public UUID getGameId() { return gameId; }
    public String getUsername() { return username; }
    public UUID getPlayerId() { return playerId; }
    public UUID getOpponentId() { return opponentId; }
    public TutorialScenarioCatalog.ScenarioDefinition getScenario() { return scenario; }
    public int getStepIndex() { return stepIndex; }
    public boolean isChapterComplete() { return chapterComplete; }
    public boolean isTutorialComplete() { return tutorialComplete; }
    public long getLastActivityMillis() { return lastActivityMillis; }
    public TutorialStateUpdate getLastUpdate() { return lastUpdate; }

    public void touch() {
        this.lastActivityMillis = System.currentTimeMillis();
    }

    public synchronized TutorialStep currentStep() {
        if (scenario == null || scenario.steps.isEmpty()) return null;
        int bounded = Math.min(stepIndex, scenario.steps.size() - 1);
        return scenario.steps.get(bounded);
    }

    public synchronized void recordNudge(String nudge) {
        this.nudgeText = nudge == null ? "" : nudge;
        touch();
    }

    public synchronized void clearNudge() {
        this.nudgeText = "";
    }

    /** Acknowledge an explain-only step (`awaitingAck == true`). Returns true if advanced. */
    public synchronized boolean acknowledgeStep() {
        touch();
        TutorialStep step = currentStep();
        if (step == null || !step.awaitingAck || chapterComplete) {
            return false;
        }
        this.nudgeText = "";
        this.feedbackText = step.feedbackText;
        advanceCursor();
        return true;
    }

    /** Evaluate authoritative game state after an accepted action or opponent response. */
    public synchronized boolean evaluateProgress(Game game) {
        touch();
        if (game == null || chapterComplete) {
            return false;
        }
        if (!scenario.strictSteps) {
            if (game.isEnded()) {
                boolean playerWon = playerId.equals(game.getWinnerId());
                this.nudgeText = "";
                if (playerWon) {
                    this.chapterComplete = true;
                    this.tutorialComplete = true;
                    this.feedbackText = "Congratulations—you graduated the OMEN Interactive Tutorial!";
                } else {
                    this.feedbackText = "The sparring AI prevailed this time. Select Restart Chapter to try again!";
                }
                return true;
            }
            return false;
        }
        boolean advanced = false;
        while (!chapterComplete) {
            TutorialStep step = currentStep();
            if (step == null || step.awaitingAck || step.postCondition == null) {
                break;
            }
            if (!step.postCondition.test(game, playerId)) {
                break;
            }
            this.nudgeText = "";
            this.feedbackText = step.feedbackText;
            advanceCursor();
            advanced = true;
        }
        return advanced;
    }

    private void advanceCursor() {
        if (stepIndex + 1 < scenario.steps.size()) {
            stepIndex++;
        } else {
            chapterComplete = true;
            tutorialComplete = TutorialScenarioCatalog.nextScenarioId(scenario.scenarioId) == null;
        }
    }

    public synchronized TutorialStateUpdate buildUpdate(Game game) {
        TutorialScenarioCatalog.ScenarioDefinition def = this.scenario;
        TutorialStep step = currentStep();
        TutorialStateUpdate.Builder builder = TutorialStateUpdate.newBuilder()
                .setScenarioId(def.scenarioId)
                .setChapterIndex(def.chapterIndex)
                .setChapterTotal(TutorialScenarioCatalog.chapterCount())
                .setStepIndex(Math.min(stepIndex + 1, Math.max(1, def.steps.size())))
                .setStepTotal(Math.max(1, def.steps.size()))
                .setChapterTitle(def.chapterTitle)
                .setFeedbackText(feedbackText)
                .setNudgeText(nudgeText)
                .setChapterComplete(chapterComplete)
                .setTutorialComplete(tutorialComplete)
                .setCanSkip(true)
                .setCanRestart(true);

        if (chapterComplete) {
            boolean hasNext = TutorialScenarioCatalog.nextScenarioId(def.scenarioId) != null;
            builder.setPromptTitle(tutorialComplete ? "Tutorial Complete!" : "Chapter Complete!")
                    .setPromptBody(hasNext
                            ? "Well played! Select Next Chapter to continue your training, or Restart to practice again."
                            : "You completed all 7 chapters of the OMEN Interactive Tutorial. You are ready for live matches!")
                    .setHintText(hasNext ? "Select Next Chapter to continue." : "Return to Main Menu or replay any chapter.")
                    .setAwaitingAck(false)
                    .setPrimaryTarget("");
        } else if (!def.strictSteps) {
            // Dynamic phase-aware guidance for Chapter 7 free-play skirmish.
            Phase phase = game != null ? game.getPhase() : Phase.MAIN_BEFORE;
            boolean playerTurn = game != null && playerId.equals(game.getActivePlayer());
            builder.setPromptTitle("Graduation Skirmish")
                    .setPromptBody(step != null ? step.promptBody : "Defeat the Sparring AI using real OMEN rules.")
                    .setHintText(freePlayHintFor(phase, playerTurn, game))
                    .setAwaitingAck(false)
                    .setPrimaryTarget(playerTurn ? freePlayTargetFor(phase) : "");
        } else if (step != null) {
            builder.setPromptTitle(step.promptTitle)
                    .setPromptBody(step.promptBody)
                    .setHintText(step.hintText)
                    .setAwaitingAck(step.awaitingAck)
                    .setPrimaryTarget(TutorialStep.resolveTargetSpec(game, playerId, step.primaryTargetSpec));
            for (String sec : step.secondaryTargetSpecs) {
                String resolved = TutorialStep.resolveTargetSpec(game, playerId, sec);
                if (!resolved.isEmpty()) {
                    builder.addSecondaryTargets(resolved);
                }
            }
        }
        TutorialStateUpdate built = builder.build();
        this.lastUpdate = built;
        return built;
    }

    private String freePlayHintFor(Phase phase, boolean playerTurn, Game game) {
        if (game != null && game.isEnded()) {
            return "Match finished! Select Restart Chapter to play again or return to Main Menu.";
        }
        if (!playerTurn) {
            return "Opponent is thinking...";
        }
        switch (phase) {
            case REDRAW:
                return "Keep your opening hand or Redraw for a fresh hand.";
            case MAIN_BEFORE:
            case MAIN_AFTER:
                return "Study a card for Essence/Knowledge, play Units/Actions, or Pass to advance.";
            case ATTACK:
                return "Select ready Units to attack, or confirm with no attackers to Pass.";
            case BLOCK:
                return "Assign ready Units to block incoming attackers, or confirm to take the hit.";
            case ATTACK_PLAY:
            case BLOCK_PLAY:
                return "Cast a Fast Action/Unit to respond, or Pass to continue combat.";
            default:
                return "Take any legal action or Pass.";
        }
    }

    private String freePlayTargetFor(Phase phase) {
        switch (phase) {
            case REDRAW: return "button:keep";
            case ATTACK: return "button:declare_attackers";
            case BLOCK: return "button:declare_blockers";
            case ATTACK_PLAY:
            case BLOCK_PLAY:
                return "button:pass";
            default: return "zone:play_area";
        }
    }
}
