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
    public static final int DRAFT_MIN_DECK_SIZE = 30;
    public static final int DRAFT_MAX_DECK_SIZE = 40;

    private TournamentRunValidator() {
    }

    /**
     * Validates a Constructed run deck (>=45 cards, <=3 copies per card, legal sets, no generated-only)
     * and returns a canonical sorted list of {@code "qty;set.CardName"} entries.
     */
    public static List<String> validateAndNormalizeConstructedDeck(String[] decklist) {
        return validateAndNormalizeConstructedDeck(decklist, HelperFunctions.getDefaultLegalSets());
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
        if (rawPool == null || rawPool.isEmpty()) {
            throw new IllegalArgumentException("Completed draft pool is missing");
        }
        Map<String, Integer> poolCounts = parseMultiset(rawPool, "draft pool");
        int total = sumCounts(poolCounts);
        if (total != DRAFT_POOL_SIZE) {
            throw new IllegalArgumentException("Drafted pool must contain exactly "
                    + DRAFT_POOL_SIZE + " cards (got " + total + ")");
        }
        return formatCanonicalEntries(poolCounts);
    }

    /**
     * Validates a Draft Run active deck strictly against the immutable 40-card drafted pool ({@code RUN-1B}):
     * every card must belong to {@code draftPool}, copy counts cannot exceed pool ownership,
     * and total deck size must lie in {@code [30, 40]}.
     */
    public static List<String> validateAndNormalizeDraftDeck(List<String> draftPool, Collection<String> selection) {
        if (draftPool == null || draftPool.isEmpty()) {
            throw new IllegalArgumentException("Draft run pool is missing");
        }
        if (selection == null || selection.isEmpty()) {
            throw new IllegalArgumentException("Draft deck must contain "
                    + DRAFT_MIN_DECK_SIZE + " to " + DRAFT_MAX_DECK_SIZE + " cards");
        }
        Map<String, Integer> available = parseMultiset(draftPool, "draft pool");
        int poolTotal = sumCounts(available);
        if (poolTotal != DRAFT_POOL_SIZE) {
            throw new IllegalArgumentException("Drafted pool must contain exactly "
                    + DRAFT_POOL_SIZE + " cards (got " + poolTotal + ")");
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
                throw new IllegalArgumentException("Card is not in the drafted pool: " + canonical);
            }
            int nextQty = chosen.merge(canonical, qty, Integer::sum);
            if (nextQty > owned) {
                throw new IllegalArgumentException("Too many copies of drafted card " + canonical
                        + " (requested " + nextQty + ", pool has " + owned + ")");
            }
            total += qty;
        }
        if (total < DRAFT_MIN_DECK_SIZE || total > DRAFT_MAX_DECK_SIZE) {
            throw new IllegalArgumentException("Draft deck must contain "
                    + DRAFT_MIN_DECK_SIZE + " to " + DRAFT_MAX_DECK_SIZE + " cards (got " + total + ")");
        }
        return formatCanonicalEntries(chosen);
    }

    public static Types.RunStateP toProto(TournamentRunRecord run, boolean inQueue, boolean inMatch) {
        if (run == null) {
            return Types.RunStateP.getDefaultInstance();
        }
        Types.RunStateP.Builder builder = Types.RunStateP.newBuilder()
                .setRunId(run.runId.toString())
                .setPlayerId(run.playerId.toString())
                .setFormat(toProtoFormat(run.format))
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
                .setSourceDraftId(run.sourceDraftId != null ? run.sourceDraftId.toString() : "");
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
