package com.visitor.server;

import com.visitor.game.Deck;
import com.visitor.helpers.HelperFunctions;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Authoritative validation and canonicalization helpers for Constructed & Draft Tournament Runs
 * ({@code OMEN-RUNS-001 / RUN-1B}).
 */
public final class TournamentRunValidator {
    public static final int DRAFT_POOL_SIZE = 40;
    public static final int SEALED_POOL_SIZE = com.visitor.game.SealedPoolGenerator.SEALED_POOL_SIZE;
    public static final int DRAFT_MIN_DECK_SIZE = 30;
    public static final int DRAFT_MAX_DECK_SIZE = 40;

    private TournamentRunValidator() {
    }

    /**
     * Validates a Constructed run deck (>=45 cards, <=3 copies per card, legal sets, no generated-only)
     * and returns a canonical sorted list of {@code "qty;set.CardName"} entries.
     */
    public static List<String> validateAndNormalizeConstructedDeck(String[] decklist) {
        return validateAndNormalizeConstructedDeck(decklist,
                com.visitor.game.CardFormatRules.legalSetsFor(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL));
    }

    public static List<String> validateAndNormalizeConstructedDeck(String[] decklist, Types.CardFormat format) {
        return validateAndNormalizeConstructedDeck(decklist, com.visitor.game.CardFormatRules.legalSetsFor(format));
    }

    public static List<String> validateAndNormalizeConstructedDeck(String[] decklist, Collection<String> legalSets) {
        Deck.validateConstructedDecklist(decklist, legalSets);
        Map<String, Integer> canonicalCounts = new TreeMap<>();
        for (String entry : decklist) {
            String[] tokens = entry.split(";", -1);
            int count = Integer.parseInt(tokens[0].trim());
            String canonical = canonicalizeCardId(tokens[1]);
            canonicalCounts.merge(canonical, count, Integer::sum);
        }
        return formatCanonicalEntries(canonicalCounts);
    }

    /**
     * Validates a completed 40-card drafted pool and normalizes it to sorted {@code "qty;set.CardName"} entries.
     */
    public static List<String> validateAndNormalizeDraftPool(Collection<String> rawPool) {
        return validateAndNormalizeLimitedPool(rawPool, DRAFT_POOL_SIZE, "Drafted");
    }

    /**
     * Validates a 60-card Sealed pool and normalizes it to sorted {@code "qty;set.CardName"} entries.
     */
    public static List<String> validateAndNormalizeSealedPool(Collection<String> rawPool) {
        return validateAndNormalizeLimitedPool(rawPool, SEALED_POOL_SIZE, "Sealed");
    }

    private static List<String> validateAndNormalizeLimitedPool(Collection<String> rawPool, int expectedSize, String label) {
        if (rawPool == null || rawPool.isEmpty()) {
            throw new IllegalArgumentException(label + " pool is missing");
        }
        Map<String, Integer> poolCounts = parseMultiset(rawPool, label.toLowerCase(java.util.Locale.ROOT) + " pool");
        int total = sumCounts(poolCounts);
        if (total != expectedSize) {
            throw new IllegalArgumentException(label + " pool must contain exactly "
                    + expectedSize + " cards (got " + total + ")");
        }
        return formatCanonicalEntries(poolCounts);
    }

    /**
     * Validates a Draft (40-card pool) or Sealed (60-card pool) Run active deck strictly against
     * the immutable limited pool: every card must belong to {@code limitedPool}, copy counts cannot
     * exceed pool ownership, and total deck size must lie in {@code [30, 40]}.
     */
    public static List<String> validateAndNormalizeDraftDeck(List<String> draftPool, Collection<String> selection) {
        if (draftPool == null || draftPool.isEmpty()) {
            throw new IllegalArgumentException("Limited run pool is missing");
        }
        if (selection == null || selection.isEmpty()) {
            throw new IllegalArgumentException("Limited deck must contain "
                    + DRAFT_MIN_DECK_SIZE + " to " + DRAFT_MAX_DECK_SIZE + " cards");
        }
        Map<String, Integer> available = parseMultiset(draftPool, "limited pool");
        int poolTotal = sumCounts(available);
        if (poolTotal != DRAFT_POOL_SIZE && poolTotal != SEALED_POOL_SIZE) {
            throw new IllegalArgumentException("Limited pool must contain exactly "
                    + DRAFT_POOL_SIZE + " (Draft) or " + SEALED_POOL_SIZE + " (Sealed) cards (got " + poolTotal + ")");
        }

        Map<String, Integer> chosen = new TreeMap<>();
        int total = 0;
        for (String line : selection) {
            if (line == null) {
                throw new IllegalArgumentException("Null draft deck entry");
            }
            String[] parts = line.split(";", -1);
            if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                throw new IllegalArgumentException("Malformed draft deck entry: " + line);
            }
            int qty;
            try {
                qty = Integer.parseInt(parts[0].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Malformed draft deck quantity: " + line, e);
            }
            if (qty < 1) {
                throw new IllegalArgumentException("Draft deck quantity must be at least 1: " + line);
            }
            String canonical = canonicalizeCardId(parts[1]);
            Integer owned = available.get(canonical);
            if (owned == null || owned <= 0) {
                throw new IllegalArgumentException("Card is not in the limited pool: " + canonical);
            }
            int nextQty = chosen.merge(canonical, qty, Integer::sum);
            if (nextQty > owned) {
                throw new IllegalArgumentException("Too many copies of limited card " + canonical
                        + " (requested " + nextQty + ", pool has " + owned + ")");
            }
            total += qty;
        }
        if (total < DRAFT_MIN_DECK_SIZE || total > DRAFT_MAX_DECK_SIZE) {
            throw new IllegalArgumentException("Limited deck must contain "
                    + DRAFT_MIN_DECK_SIZE + " to " + DRAFT_MAX_DECK_SIZE + " cards (got " + total + ")");
        }
        return formatCanonicalEntries(chosen);
    }

    public static Types.RunStateP toProto(TournamentRunRecord run, boolean inQueue, boolean inMatch) {
        return toProto(run, inQueue, inMatch, null,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                Types.AiDifficulty.AI_DIFFICULTY_STANDARD,
                false);
    }

    public static Types.RunStateP toProto(TournamentRunRecord run,
                                          boolean inQueue,
                                          boolean inMatch,
                                          Types.RunFormat formatOverride,
                                          Types.CardFormat cardFormat,
                                          Types.AiDifficulty aiDifficulty,
                                          boolean vsAi) {
        if (run == null) {
            return Types.RunStateP.getDefaultInstance();
        }
        Types.RunFormat effectiveFormat = (formatOverride != null
                && formatOverride != Types.RunFormat.RUN_FORMAT_UNSPECIFIED)
                ? formatOverride
                : toProtoFormat(run.format);
        Types.RunStateP.Builder builder = Types.RunStateP.newBuilder()
                .setRunId(run.runId.toString())
                .setPlayerId(run.playerId.toString())
                .setFormat(effectiveFormat)
                .setStatus(toProtoStatus(run.status))
                .setWins(run.wins)
                .setLosses(run.losses)
                .addAllActiveDeck(run.activeDeck)
                .addAllDraftPool(run.draftPool)
                .addAllSideboard(run.sideboard)
                .setBestOfThree(run.bestOfThree)
                .addAllMatchIds(run.matchIds)
                .setDeckLocked(run.isDeckLocked())
                .setInQueue(inQueue)
                .setInMatch(inMatch)
                .setCreatedAtEpochMs(run.createdAtEpochMs)
                .setUpdatedAtEpochMs(run.updatedAtEpochMs)
                .setCompletedAtEpochMs(run.completedAtEpochMs)
                .setSourceDraftId(run.sourceDraftId != null ? run.sourceDraftId.toString() : "")
                .setCardFormat(com.visitor.game.CardFormatRules.normalize(cardFormat))
                .setAiDifficulty(com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty))
                .setVsAi(vsAi);
        return builder.build();
    }

    public static Types.RunFormat toProtoFormat(TournamentRunRecord.Format format) {
        if (format == null) return Types.RunFormat.RUN_FORMAT_UNSPECIFIED;
        return format == TournamentRunRecord.Format.DRAFT
                ? Types.RunFormat.RUN_FORMAT_DRAFT
                : Types.RunFormat.RUN_FORMAT_CONSTRUCTED;
    }

    public static Types.RunStatus toProtoStatus(TournamentRunRecord.Status status) {
        if (status == null) return Types.RunStatus.RUN_STATUS_UNSPECIFIED;
        switch (status) {
            case ACTIVE:
                return Types.RunStatus.RUN_STATUS_ACTIVE;
            case COMPLETED_TROPHY:
                return Types.RunStatus.RUN_STATUS_COMPLETED_TROPHY;
            case ELIMINATED:
                return Types.RunStatus.RUN_STATUS_ELIMINATED;
            case RESIGNED:
                return Types.RunStatus.RUN_STATUS_RESIGNED;
            default:
                return Types.RunStatus.RUN_STATUS_UNSPECIFIED;
        }
    }

    private static Map<String, Integer> parseMultiset(Collection<String> lines, String label) {
        Map<String, Integer> counts = new TreeMap<>();
        for (String line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("Null entry in " + label);
            }
            String[] parts = line.split(";", -1);
            if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                throw new IllegalArgumentException("Malformed entry in " + label + ": " + line);
            }
            int qty;
            try {
                qty = Integer.parseInt(parts[0].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Malformed quantity in " + label + ": " + line, e);
            }
            if (qty < 1) {
                throw new IllegalArgumentException("Quantity must be positive in " + label + ": " + line);
            }
            String canonical = canonicalizeCardId(parts[1]);
            counts.merge(canonical, qty, Integer::sum);
        }
        return counts;
    }

    private static int sumCounts(Map<String, Integer> counts) {
        int sum = 0;
        for (int v : counts.values()) {
            sum += v;
        }
        return sum;
    }

    private static String canonicalizeCardId(String rawCardName) {
        com.visitor.card.CardVariantRegistry.ParsedDeckCardToken parsed =
                com.visitor.card.CardVariantRegistry.parseDeckCardToken(rawCardName);
        String cleaned = parsed.rawCardName.trim()
                .replace(" ", "")
                .replace("-", "")
                .replace("'", "");
        return HelperFunctions.resolveCardName(cleaned);
    }

    private static List<String> formatCanonicalEntries(Map<String, Integer> sortedCounts) {
        List<String> out = new ArrayList<>(sortedCounts.size());
        for (Map.Entry<String, Integer> entry : sortedCounts.entrySet()) {
            out.add(entry.getValue() + ";" + entry.getKey());
        }
        return Collections.unmodifiableList(out);
    }
}
