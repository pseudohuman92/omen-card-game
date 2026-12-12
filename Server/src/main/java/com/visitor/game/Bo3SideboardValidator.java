package com.visitor.game;

import com.visitor.helpers.HelperFunctions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Authoritative validation and canonicalization helpers for Best-of-3 decks, 15-card sideboards,
 * Draft 40-card sideboard pools, and between-game asymmetric sideboard swaps
 * ({@code OMEN-BO3-001}: {@code BO3-1A}, {@code BO3-3A}, {@code BO3-4A}).
 */
public final class Bo3SideboardValidator {

    public static final int CONSTRUCTED_MIN_MAIN = Deck.CONSTRUCTED_MIN_CARDS;
    public static final int CONSTRUCTED_MAX_SIDEBOARD = Deck.CONSTRUCTED_MAX_SIDEBOARD;
    public static final int CONSTRUCTED_MAX_COPIES = Deck.CONSTRUCTED_MAX_COPIES;

    public static final int DRAFT_POOL_SIZE = 40;
    public static final int DRAFT_MIN_MAIN = 30;
    public static final int DRAFT_MAX_MAIN = 40;
    public static final int DRAFT_MAX_SIDEBOARD = DRAFT_POOL_SIZE - DRAFT_MIN_MAIN;

    public static final int SEALED_POOL_SIZE = SealedPoolGenerator.SEALED_POOL_SIZE;
    public static final int SEALED_MIN_MAIN = SealedPoolGenerator.SEALED_MIN_DECK_SIZE;
    public static final int SEALED_MAX_MAIN = SealedPoolGenerator.SEALED_MAX_DECK_SIZE;
    public static final int SEALED_MAX_SIDEBOARD = SealedPoolGenerator.SEALED_MAX_SIDEBOARD_SIZE;

    private Bo3SideboardValidator() {
    }

    /** Immutable canonical representation of a validated Main Deck + Sideboard pair and their union pool. */
    public static final class ValidatedDeckConfig {
        public final List<String> mainDeck;
        public final List<String> sideboard;
        public final Map<String, Integer> combinedPool;
        public final int mainCount;
        public final int sideboardCount;

        public ValidatedDeckConfig(List<String> mainDeck,
                                   List<String> sideboard,
                                   Map<String, Integer> combinedPool,
                                   int mainCount,
                                   int sideboardCount) {
            this.mainDeck = Collections.unmodifiableList(new ArrayList<>(mainDeck));
            this.sideboard = Collections.unmodifiableList(new ArrayList<>(sideboard));
            this.combinedPool = Collections.unmodifiableMap(new TreeMap<>(combinedPool));
            this.mainCount = mainCount;
            this.sideboardCount = sideboardCount;
        }

        public String[] mainDeckArray() {
            return mainDeck.toArray(new String[0]);
        }

        public String[] sideboardArray() {
            return sideboard.toArray(new String[0]);
        }
    }

    /** Parsed representation of a `.deck` text file containing optional `# Sideboard` entries. */
    public static final class ParsedDeckFile {
        public final String name;
        public final List<String> mainDeck;
        public final List<String> sideboard;

        public ParsedDeckFile(String name, List<String> mainDeck, List<String> sideboard) {
            this.name = name;
            this.mainDeck = Collections.unmodifiableList(new ArrayList<>(mainDeck));
            this.sideboard = Collections.unmodifiableList(new ArrayList<>(sideboard));
        }
    }

    /**
     * Validates a Constructed registered Main Deck + optional 0–15 card Sideboard ({@code BO3-1A}).
     */
    public static ValidatedDeckConfig validateConstructedRegistration(String[] mainDeck, String[] sideboard) {
        return validateConstructedRegistration(mainDeck, sideboard,
                CardFormatRules.legalSetsFor(com.visitor.protocol.Types.CardFormat.CARD_FORMAT_EXPANDED_ALL));
    }

    public static ValidatedDeckConfig validateConstructedRegistration(String[] mainDeck,
                                                                      String[] sideboard,
                                                                      com.visitor.protocol.Types.CardFormat format) {
        return validateConstructedRegistration(mainDeck, sideboard, CardFormatRules.legalSetsFor(format));
    }

    public static ValidatedDeckConfig validateConstructedRegistration(String[] mainDeck,
                                                                      String[] sideboard,
                                                                      Collection<String> legalSets) {
        Deck.validateConstructedDeckWithSideboard(mainDeck, sideboard, legalSets);
        Map<String, Integer> mainCounts = parseCanonicalCounts(mainDeck == null ? Collections.emptyList() : Arrays.asList(mainDeck), "main deck");
        Map<String, Integer> sbCounts = parseCanonicalCounts(sideboard == null ? Collections.emptyList() : Arrays.asList(sideboard), "sideboard");
        Map<String, Integer> union = unionCounts(mainCounts, sbCounts);
        return new ValidatedDeckConfig(
                formatCanonicalEntries(mainCounts),
                formatCanonicalEntries(sbCounts),
                union,
                sumCounts(mainCounts),
                sumCounts(sbCounts));
    }

    /**
     * Validates a Draft Bo3 registered Main Deck against a completed 40-card drafted pool ({@code BO3-4A}).
     * If {@code explicitSideboard} is empty/null, the remaining drafted cards are derived automatically.
     * If {@code explicitSideboard} is supplied, {@code mainDeck ∪ explicitSideboard} must equal the 40-card pool.
     */
    public static ValidatedDeckConfig validateDraftRegistration(Collection<String> rawDraftPool,
                                                                Collection<String> mainDeckSelection,
                                                                Collection<String> explicitSideboard) {
        return validateLimitedRegistration(rawDraftPool, mainDeckSelection, explicitSideboard,
                DRAFT_POOL_SIZE, DRAFT_MIN_MAIN, DRAFT_MAX_MAIN, "Draft");
    }

    /**
     * Validates a 6-Pack Sealed registered Main Deck (30–40 cards) against a 60-card Sealed pool ({@code OMEN-MODES-001}).
     * Remaining cards (20–30) form the sideboard automatically or must match {@code explicitSideboard}.
     */
    public static ValidatedDeckConfig validateSealedRegistration(Collection<String> rawSealedPool,
                                                                 Collection<String> mainDeckSelection,
                                                                 Collection<String> explicitSideboard) {
        return validateLimitedRegistration(rawSealedPool, mainDeckSelection, explicitSideboard,
                SEALED_POOL_SIZE, SEALED_MIN_MAIN, SEALED_MAX_MAIN, "Sealed");
    }

    private static ValidatedDeckConfig validateLimitedRegistration(Collection<String> rawPool,
                                                                   Collection<String> mainDeckSelection,
                                                                   Collection<String> explicitSideboard,
                                                                   int expectedPoolSize,
                                                                   int minMain,
                                                                   int maxMain,
                                                                   String label) {
        if (rawPool == null || rawPool.isEmpty()) {
            throw new IllegalArgumentException(label + " pool is missing");
        }
        Map<String, Integer> poolCounts = parseCanonicalCounts(rawPool, label.toLowerCase(Locale.ROOT) + " pool");
        int poolTotal = sumCounts(poolCounts);
        if (poolTotal != expectedPoolSize) {
            throw new IllegalArgumentException(label + " pool must contain exactly "
                    + expectedPoolSize + " cards (got " + poolTotal + ")");
        }
        if (mainDeckSelection == null || mainDeckSelection.isEmpty()) {
            throw new IllegalArgumentException(label + " deck must contain "
                    + minMain + " to " + maxMain + " cards");
        }
        Map<String, Integer> mainCounts = parseCanonicalCounts(mainDeckSelection, label.toLowerCase(Locale.ROOT) + " main deck");
        int mainTotal = sumCounts(mainCounts);
        if (mainTotal < minMain || mainTotal > maxMain) {
            throw new IllegalArgumentException(label + " deck must contain "
                    + minMain + " to " + maxMain + " cards (got " + mainTotal + ")");
        }
        Map<String, Integer> derivedSideboard = subtractMultiset(poolCounts, mainCounts);
        if (explicitSideboard != null && !explicitSideboard.isEmpty()) {
            Map<String, Integer> submittedSb = parseCanonicalCounts(explicitSideboard, label.toLowerCase(Locale.ROOT) + " sideboard");
            if (!unionCounts(mainCounts, submittedSb).equals(poolCounts)) {
                throw new IllegalArgumentException(label + " main deck and sideboard must equal the exact "
                        + expectedPoolSize + "-card pool");
            }
            derivedSideboard = submittedSb;
        }
        return new ValidatedDeckConfig(
                formatCanonicalEntries(mainCounts),
                formatCanonicalEntries(derivedSideboard),
                poolCounts,
                mainTotal,
                sumCounts(derivedSideboard));
    }

    /** Derives the canonical Limited (Draft or Sealed) Bo3 sideboard entries ({@code pool - activeDeck}). */
    public static List<String> deriveDraftSideboard(Collection<String> rawDraftPool,
                                                    Collection<String> activeDeck) {
        if (rawDraftPool == null || rawDraftPool.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, Integer> poolCounts = parseCanonicalCounts(rawDraftPool, "draft pool");
        Map<String, Integer> mainCounts = (activeDeck == null || activeDeck.isEmpty())
                ? Collections.emptyMap()
                : parseCanonicalCounts(activeDeck, "draft main deck");
        return formatCanonicalEntries(subtractMultiset(poolCounts, mainCounts));
    }

    /**
     * Validates a between-game sideboard submission ({@code BO3-3A} for Constructed, {@code BO3-4A} for Draft/Sealed)
     * strictly against the immutable {@code registeredPool} multiset.
     *
     * <p>Asymmetric swaps are permitted provided the post-sideboard Main Deck and Sideboard obey size
     * bounds and their exact multiset union equals {@code registeredPool}.
     */
    public static ValidatedDeckConfig validateBetweenGameSubmission(Map<String, Integer> registeredPool,
                                                                    boolean isDraft,
                                                                    Collection<String> submittedMain,
                                                                    Collection<String> submittedSideboard) {
        if (registeredPool == null || registeredPool.isEmpty()) {
            throw new IllegalStateException("Registered Bo3 card pool is missing");
        }
        if (submittedMain == null || submittedMain.isEmpty()) {
            throw new IllegalArgumentException("Post-sideboard main deck cannot be empty");
        }
        Map<String, Integer> mainCounts = parseCanonicalCounts(submittedMain, "main deck");
        Map<String, Integer> sbCounts = submittedSideboard == null || submittedSideboard.isEmpty()
                ? new TreeMap<>()
                : parseCanonicalCounts(submittedSideboard, "sideboard");

        int mainTotal = sumCounts(mainCounts);
        int sbTotal = sumCounts(sbCounts);

        if (isDraft) {
            int poolTotal = sumCounts(registeredPool);
            int maxLimitedSideboard = Math.max(DRAFT_MAX_SIDEBOARD, poolTotal - DRAFT_MIN_MAIN);
            if (mainTotal < DRAFT_MIN_MAIN || mainTotal > DRAFT_MAX_MAIN) {
                throw new IllegalArgumentException("Limited main deck must contain "
                        + DRAFT_MIN_MAIN + " to " + DRAFT_MAX_MAIN + " cards (got " + mainTotal + ")");
            }
            if (sbTotal > maxLimitedSideboard) {
                throw new IllegalArgumentException("Limited sideboard may contain at most "
                        + maxLimitedSideboard + " cards (got " + sbTotal + ")");
            }
        } else {
            if (mainTotal < CONSTRUCTED_MIN_MAIN) {
                throw new IllegalArgumentException("Constructed main deck must contain at least "
                        + CONSTRUCTED_MIN_MAIN + " cards (got " + mainTotal + ")");
            }
            if (sbTotal > CONSTRUCTED_MAX_SIDEBOARD) {
                throw new IllegalArgumentException("Constructed sideboard may contain at most "
                        + CONSTRUCTED_MAX_SIDEBOARD + " cards (got " + sbTotal + ")");
            }
        }

        Map<String, Integer> submittedUnion = unionCounts(mainCounts, sbCounts);
        if (!submittedUnion.equals(registeredPool)) {
            throw new IllegalArgumentException(
                    "Submitted main deck + sideboard does not match the registered card pool");
        }

        return new ValidatedDeckConfig(
                formatCanonicalEntries(mainCounts),
                formatCanonicalEntries(sbCounts),
                registeredPool,
                mainTotal,
                sbTotal);
    }

    /**
     * Parses a `.deck` file text supporting legacy Bo1 files (no sideboard section) as well as
     * optional `# Sideboard` / `[Sideboard]` / `Sideboard:` sections, enforcing {@code BO3-1A}.
     */
    public static ParsedDeckFile parseDeckFileText(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException("Deck file text is empty");
        }
        String normalized = rawText.replace("\r\n", "\n").replace("\r", "\n");
        String[] lines = normalized.split("\n", -1);
        String deckName = null;
        List<String> mainEntries = new ArrayList<>();
        List<String> sideboardEntries = new ArrayList<>();
        boolean inSideboard = false;

        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (deckName == null) {
                if (trimmed.startsWith("#")) {
                    String candidate = trimmed.substring(1).trim();
                    if (!candidate.isEmpty() && !isSideboardHeader(trimmed)) {
                        deckName = candidate;
                        continue;
                    }
                }
                if (!trimmed.contains(";") && !isSideboardHeader(trimmed)) {
                    deckName = trimmed;
                    continue;
                }
                throw new IllegalArgumentException("Deck file must start with a deck name");
            }
            if (isSideboardHeader(trimmed)) {
                inSideboard = true;
                continue;
            }
            if (trimmed.startsWith("#") || trimmed.startsWith("//")) {
                continue;
            }
            if (inSideboard) {
                sideboardEntries.add(trimmed);
            } else {
                mainEntries.add(trimmed);
            }
        }
        if (deckName == null || deckName.isEmpty()) {
            throw new IllegalArgumentException("Deck file must contain a deck name");
        }
        Map<String, Integer> mainCounts = parseCanonicalCounts(mainEntries, "main deck");
        Map<String, Integer> sbCounts = parseCanonicalCounts(sideboardEntries, "sideboard");
        if (sumCounts(sbCounts) > CONSTRUCTED_MAX_SIDEBOARD) {
            throw new IllegalArgumentException("Sideboard may contain at most "
                    + CONSTRUCTED_MAX_SIDEBOARD + " cards (got " + sumCounts(sbCounts) + ")");
        }
        Map<String, Integer> combined = unionCounts(mainCounts, sbCounts);
        for (Map.Entry<String, Integer> entry : combined.entrySet()) {
            if (entry.getValue() > CONSTRUCTED_MAX_COPIES) {
                throw new IllegalArgumentException("Deck + sideboard exceeds maximum of "
                        + CONSTRUCTED_MAX_COPIES + " combined copies for " + entry.getKey()
                        + ": " + entry.getValue());
            }
        }
        return new ParsedDeckFile(deckName, formatCanonicalEntries(mainCounts), formatCanonicalEntries(sbCounts));
    }

    /** Formats a `.deck` file text; omits `# Sideboard` when sideboard is empty for Bo1 backward compatibility. */
    public static String formatDeckFileText(String deckName, List<String> mainEntries, List<String> sideboardEntries) {
        String cleanName = deckName == null ? "Unnamed Deck" : deckName.replace("\r", " ").replace("\n", " ").trim();
        if (cleanName.isEmpty()) {
            cleanName = "Unnamed Deck";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(cleanName).append('\n');
        if (mainEntries != null) {
            for (String entry : mainEntries) {
                if (entry != null && !entry.isBlank()) {
                    sb.append(entry.trim()).append('\n');
                }
            }
        }
        if (sideboardEntries != null && !sideboardEntries.isEmpty()) {
            sb.append("# Sideboard\n");
            for (String entry : sideboardEntries) {
                if (entry != null && !entry.isBlank()) {
                    sb.append(entry.trim()).append('\n');
                }
            }
        }
        return sb.toString();
    }

    public static boolean isSideboardHeader(String trimmedLine) {
        if (trimmedLine == null) return false;
        String lower = trimmedLine.trim().toLowerCase(Locale.ROOT);
        return lower.equals("# sideboard")
                || lower.equals("#sideboard")
                || lower.equals("[sideboard]")
                || lower.equals("sideboard")
                || lower.equals("sideboard:")
                || lower.equals("// sideboard");
    }

    public static Map<String, Integer> parseCanonicalCounts(Collection<String> entries, String label) {
        Map<String, Integer> counts = new TreeMap<>();
        if (entries == null) {
            return counts;
        }
        for (String line : entries) {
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
            if (qty <= 0) {
                throw new IllegalArgumentException("Quantity must be positive in " + label + ": " + line);
            }
            String canonical = canonicalizeCardId(parts[1]);
            if (Deck.isGeneratedOnly(canonical)) {
                throw new IllegalArgumentException("Generated-only or token card is not legal: " + canonical);
            }
            Deck.validateConstructibleCardClass(canonical);
            counts.merge(canonical, qty, Integer::sum);
        }
        return counts;
    }

    public static Map<String, Integer> unionCounts(Map<String, Integer> a, Map<String, Integer> b) {
        Map<String, Integer> union = new TreeMap<>();
        if (a != null) {
            for (Map.Entry<String, Integer> e : a.entrySet()) {
                if (e.getValue() != null && e.getValue() > 0) {
                    union.merge(e.getKey(), e.getValue(), Integer::sum);
                }
            }
        }
        if (b != null) {
            for (Map.Entry<String, Integer> e : b.entrySet()) {
                if (e.getValue() != null && e.getValue() > 0) {
                    union.merge(e.getKey(), e.getValue(), Integer::sum);
                }
            }
        }
        return union;
    }

    public static Map<String, Integer> subtractMultiset(Map<String, Integer> pool, Map<String, Integer> sub) {
        Map<String, Integer> remainder = new TreeMap<>(pool);
        for (Map.Entry<String, Integer> entry : sub.entrySet()) {
            String card = entry.getKey();
            int used = entry.getValue();
            int owned = remainder.getOrDefault(card, 0);
            if (used > owned) {
                throw new IllegalArgumentException("Card exceeds drafted pool ownership: " + card
                        + " (requested " + used + ", pool has " + owned + ")");
            }
            int left = owned - used;
            if (left == 0) {
                remainder.remove(card);
            } else {
                remainder.put(card, left);
            }
        }
        return remainder;
    }

    public static int sumCounts(Map<String, Integer> counts) {
        int total = 0;
        if (counts != null) {
            for (int v : counts.values()) {
                total += v;
            }
        }
        return total;
    }

    public static List<String> formatCanonicalEntries(Map<String, Integer> sortedCounts) {
        if (sortedCounts == null || sortedCounts.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> out = new ArrayList<>(sortedCounts.size());
        for (Map.Entry<String, Integer> entry : sortedCounts.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) {
                out.add(entry.getValue() + ";" + entry.getKey());
            }
        }
        return Collections.unmodifiableList(out);
    }

    public static String canonicalizeCardId(String rawCardName) {
        com.visitor.card.CardVariantRegistry.ParsedDeckCardToken parsed =
                com.visitor.card.CardVariantRegistry.parseDeckCardToken(rawCardName);
        String cleaned = parsed.rawCardName.trim()
                .replace(" ", "")
                .replace("-", "")
                .replace("'", "");
        return HelperFunctions.resolveCardName(cleaned);
    }
}
