package com.visitor.ai;

import java.nio.file.Path;

/**
 * Immutable configuration controlling seeded AI-vs-AI simulation execution, stall limits,
 * invariant verification, and failure-replay preservation.
 */
public final class SimulationConfig {
    public static final long DEFAULT_BASE_SEED = 20261211L;
    public static final int DEFAULT_MAX_TURNS = 80;
    public static final int DEFAULT_MAX_COMMANDS = 1500;
    public static final long DEFAULT_STEP_TIMEOUT_SECONDS = 10L;

    public final long baseSeed;
    public final int matchesPerPair;
    public final int maxTurns;
    public final int maxCommands;
    public final long stepTimeoutSeconds;
    public final boolean validateInvariantsEachStep;
    public final boolean pauseClocks;
    public final Path failureReplayDir;

    private SimulationConfig(Builder builder) {
        this.baseSeed = builder.baseSeed;
        this.matchesPerPair = builder.matchesPerPair;
        this.maxTurns = builder.maxTurns;
        this.maxCommands = builder.maxCommands;
        this.stepTimeoutSeconds = builder.stepTimeoutSeconds;
        this.validateInvariantsEachStep = builder.validateInvariantsEachStep;
        this.pauseClocks = builder.pauseClocks;
        this.failureReplayDir = builder.failureReplayDir;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static SimulationConfig defaults() {
        return builder().build();
    }

    public static final class Builder {
        private long baseSeed = DEFAULT_BASE_SEED;
        private int matchesPerPair = 1;
        private int maxTurns = DEFAULT_MAX_TURNS;
        private int maxCommands = DEFAULT_MAX_COMMANDS;
        private long stepTimeoutSeconds = DEFAULT_STEP_TIMEOUT_SECONDS;
        private boolean validateInvariantsEachStep = true;
        private boolean pauseClocks = true;
        private Path failureReplayDir = null;

        public Builder baseSeed(long baseSeed) {
            this.baseSeed = baseSeed;
            return this;
        }

        public Builder matchesPerPair(int matchesPerPair) {
            if (matchesPerPair <= 0) {
                throw new IllegalArgumentException("matchesPerPair must be positive");
            }
            this.matchesPerPair = matchesPerPair;
            return this;
        }

        public Builder maxTurns(int maxTurns) {
            if (maxTurns <= 0) {
                throw new IllegalArgumentException("maxTurns must be positive");
            }
            this.maxTurns = maxTurns;
            return this;
        }

        public Builder maxCommands(int maxCommands) {
            if (maxCommands <= 0) {
                throw new IllegalArgumentException("maxCommands must be positive");
            }
            this.maxCommands = maxCommands;
            return this;
        }

        public Builder stepTimeoutSeconds(long stepTimeoutSeconds) {
            if (stepTimeoutSeconds <= 0) {
                throw new IllegalArgumentException("stepTimeoutSeconds must be positive");
            }
            this.stepTimeoutSeconds = stepTimeoutSeconds;
            return this;
        }

        public Builder validateInvariantsEachStep(boolean validateInvariantsEachStep) {
            this.validateInvariantsEachStep = validateInvariantsEachStep;
            return this;
        }

        public Builder pauseClocks(boolean pauseClocks) {
            this.pauseClocks = pauseClocks;
            return this;
        }

        public Builder failureReplayDir(Path failureReplayDir) {
            this.failureReplayDir = failureReplayDir;
            return this;
        }

        public SimulationConfig build() {
            return new SimulationConfig(this);
        }
    }
}
