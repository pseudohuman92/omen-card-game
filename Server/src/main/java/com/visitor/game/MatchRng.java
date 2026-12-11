package com.visitor.game;

import java.security.SecureRandom;
import java.util.Random;
import java.util.UUID;

/**
 * Match-owned deterministic PRNG and UUID generator seeded by a single 64-bit match seed.
 * Gameplay randomness (shuffles, coin flip, random discard) and match-scoped UUID generation
 * use separate streams derived from the same seed so internal ID allocation never perturbs
 * gameplay RNG outcomes.
 */
public final class MatchRng {
    private static final long ID_STREAM_SALT = 0x9E3779B97F4A7C15L;
    private static final SecureRandom SEED_SOURCE = new SecureRandom();

    private final long seed;
    private final Random gameplayRandom;
    private final Random idRandom;
    private final Object idLock = new Object();

    public MatchRng(long seed) {
        this.seed = seed;
        this.gameplayRandom = new Random(seed);
        this.idRandom = new Random(seed ^ ID_STREAM_SALT);
    }

    public static long randomSeed() {
        return SEED_SOURCE.nextLong();
    }

    public long seed() {
        return seed;
    }

    /** Authoritative gameplay RNG for shuffles, turn-order coin flip, and random selection. */
    public Random random() {
        return gameplayRandom;
    }

    public int nextInt(int bound) {
        return gameplayRandom.nextInt(bound);
    }

    public boolean nextBoolean() {
        return gameplayRandom.nextBoolean();
    }

    public double nextDouble() {
        return gameplayRandom.nextDouble();
    }

    /** Deterministic RFC-4122 v4-shaped UUID derived from the match seed. */
    public UUID nextUuid() {
        synchronized (idLock) {
            long msb = (idRandom.nextLong() & 0xFFFFFFFFFFFF0FFFL) | 0x0000000000004000L;
            long lsb = (idRandom.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
            return new UUID(msb, lsb);
        }
    }
}
