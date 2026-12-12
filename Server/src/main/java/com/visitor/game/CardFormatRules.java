package com.visitor.game;

import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;

import java.util.List;
import java.util.Locale;

/**
 * Runtime format selection and AI difficulty resolution ({@code OMEN-MODES-001}).
 *
 * <p>Replaces JVM-startup-only Set 2 gating with explicit runtime {@link Types.CardFormat}
 * selection: {@link Types.CardFormat#CARD_FORMAT_EXPANDED_ALL} (Set 1 + Set 2) is the default,
 * while {@link Types.CardFormat#CARD_FORMAT_SET1_STANDARD} restricts decklists, drafts, and
 * sealed pools to Set 1 ({@code base.*}) only.
 */
public final class CardFormatRules {

    public static final String DEFAULT_FORMAT_PROPERTY = "omen.sets.defaultFormat";

    private CardFormatRules() {
    }

    /**
     * Normalizes an incoming {@link Types.CardFormat}. {@code null} or
     * {@link Types.CardFormat#CARD_FORMAT_UNSPECIFIED} resolves to
     * {@link Types.CardFormat#CARD_FORMAT_EXPANDED_ALL} by default.
     */
    public static Types.CardFormat normalize(Types.CardFormat format) {
        if (format == Types.CardFormat.CARD_FORMAT_SET1_STANDARD) {
            return Types.CardFormat.CARD_FORMAT_SET1_STANDARD;
        }
        if (format == Types.CardFormat.CARD_FORMAT_EXPANDED_ALL) {
            return Types.CardFormat.CARD_FORMAT_EXPANDED_ALL;
        }
        String override = System.getProperty(DEFAULT_FORMAT_PROPERTY, "").trim().toUpperCase(Locale.ROOT);
        if ("SET1_STANDARD".equals(override) || "SET1".equals(override) || "BASE".equals(override)) {
            return Types.CardFormat.CARD_FORMAT_SET1_STANDARD;
        }
        return Types.CardFormat.CARD_FORMAT_EXPANDED_ALL;
    }

    /** Returns the authoritative list of legal card-set codes for {@code format}. */
    public static List<String> legalSetsFor(Types.CardFormat format) {
        Types.CardFormat normalized = normalize(format);
        if (normalized == Types.CardFormat.CARD_FORMAT_SET1_STANDARD) {
            return List.of(HelperFunctions.COLLECTION_SET);
        }
        return HelperFunctions.ALL_SETS;
    }

    /** Returns {@code true} when Set 2 ({@code set2.*}) is legal in {@code format}. */
    public static boolean isSet2Allowed(Types.CardFormat format) {
        return normalize(format) == Types.CardFormat.CARD_FORMAT_EXPANDED_ALL;
    }

    /** Human-readable label for UI, logs, and diagnostics. */
    public static String displayName(Types.CardFormat format) {
        return normalize(format) == Types.CardFormat.CARD_FORMAT_SET1_STANDARD
                ? "Set 1 Standard"
                : "Expanded (Set 1 + Set 2)";
    }

    /** Normalizes {@link Types.AiDifficulty}, defaulting {@code UNSPECIFIED} to {@code STANDARD}. */
    public static Types.AiDifficulty normalizeDifficulty(Types.AiDifficulty difficulty) {
        if (difficulty == null || difficulty == Types.AiDifficulty.AI_DIFFICULTY_UNSPECIFIED) {
            return Types.AiDifficulty.AI_DIFFICULTY_STANDARD;
        }
        return difficulty;
    }

    /** Maps wire {@link Types.AiDifficulty} to {@link AiStrategy.StrategyProfile}. */
    public static AiStrategy.StrategyProfile toStrategyProfile(Types.AiDifficulty difficulty) {
        Types.AiDifficulty normalized = normalizeDifficulty(difficulty);
        switch (normalized) {
            case AI_DIFFICULTY_NOVICE:
                return AiStrategy.StrategyProfile.BASELINE;
            case AI_DIFFICULTY_TACTICAL:
                return AiStrategy.StrategyProfile.TACTICAL;
            case AI_DIFFICULTY_STANDARD:
            default:
                return AiStrategy.StrategyProfile.IMPROVED;
        }
    }

    /** Maps {@link AiStrategy.StrategyProfile} back to wire {@link Types.AiDifficulty}. */
    public static Types.AiDifficulty fromStrategyProfile(AiStrategy.StrategyProfile profile) {
        if (profile == AiStrategy.StrategyProfile.BASELINE) {
            return Types.AiDifficulty.AI_DIFFICULTY_NOVICE;
        }
        if (profile == AiStrategy.StrategyProfile.TACTICAL) {
            return Types.AiDifficulty.AI_DIFFICULTY_TACTICAL;
        }
        return Types.AiDifficulty.AI_DIFFICULTY_STANDARD;
    }
}
