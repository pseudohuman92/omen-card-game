package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Deterministic 6-Pack Sealed pool generator ({@code OMEN-MODES-001}).
 *
 * <p>Generates 6 × 10-card packs (60 cards total) using a seeded {@link MatchRng} with
 * guaranteed per-pack color collation (at least one card of each of the 5 Knowledge colors)
 * and Tome collation (at least one Tome per pack when present in the legal format pool).
 */
public final class SealedPoolGenerator {

    public static final int PACK_COUNT = 6;
    public static final int CARDS_PER_PACK = 10;
    public static final int SEALED_POOL_SIZE = PACK_COUNT * CARDS_PER_PACK; // 60
    public static final int SEALED_MIN_DECK_SIZE = 30;
    public static final int SEALED_MAX_DECK_SIZE = 40;
    public static final int SEALED_MAX_SIDEBOARD_SIZE = SEALED_POOL_SIZE - SEALED_MIN_DECK_SIZE; // 30

    private static final Types.Knowledge[] FIVE_COLORS = {
            Types.Knowledge.PURPLE,
            Types.Knowledge.GREEN,
            Types.Knowledge.RED,
            Types.Knowledge.BLUE,
            Types.Knowledge.YELLOW
    };

    private SealedPoolGenerator() {
    }

    /** Immutable generated 6-pack Sealed pool with per-pack provenance and canonical sorted entries. */
    public static final class GeneratedPool {
        public final Types.CardFormat cardFormat;
        public final long seed;
        public final List<List<String>> packs;
        public final List<String> canonicalEntries;
        public final int totalCards;

        public GeneratedPool(Types.CardFormat cardFormat,
                             long seed,
                             List<List<String>> packs,
                             List<String> canonicalEntries,
                             int totalCards) {
            this.cardFormat = cardFormat;
            this.seed = seed;
            this.packs = packs;
            this.canonicalEntries = canonicalEntries;
            this.totalCards = totalCards;
        }
    }

    private static final class FormatBuckets {
        final List<String> allLegal = new ArrayList<>();
        final Map<Types.Knowledge, List<String>> byColor = new EnumMap<>(Types.Knowledge.class);
        final List<String> tomes = new ArrayList<>();
        final List<String> hybrids = new ArrayList<>();

        FormatBuckets() {
            for (Types.Knowledge k : FIVE_COLORS) {
                byColor.put(k, new ArrayList<>());
            }
        }
    }

    private static final Map<Types.CardFormat, FormatBuckets> BUCKET_CACHE = new EnumMap<>(Types.CardFormat.class);

    /** Generates a deterministic 60-card (6 × 10) Sealed pool for {@code format} and {@code seed}. */
    public static GeneratedPool generate(Types.CardFormat format, long seed) {
        Types.CardFormat normalized = CardFormatRules.normalize(format);
        FormatBuckets buckets = bucketsFor(normalized);
        if (buckets.allLegal.size() < CARDS_PER_PACK) {
            throw new IllegalStateException("Legal card pool too small for Sealed pack generation: " + buckets.allLegal.size());
        }

        MatchRng rng = new MatchRng(seed);
        List<List<String>> packs = new ArrayList<>(PACK_COUNT);
        Map<String, Integer> poolCounts = new TreeMap<>();

        for (int p = 0; p < PACK_COUNT; p++) {
            List<String> pack = generatePack(buckets, rng);
            packs.add(Collections.unmodifiableList(pack));
            for (String cardId : pack) {
                poolCounts.merge(cardId, 1, Integer::sum);
            }
        }

        List<String> canonical = new ArrayList<>(poolCounts.size());
        int total = 0;
        for (Map.Entry<String, Integer> e : poolCounts.entrySet()) {
            canonical.add(e.getValue() + ";" + e.getKey());
            total += e.getValue();
        }
        return new GeneratedPool(normalized, seed, Collections.unmodifiableList(packs),
                Collections.unmodifiableList(canonical), total);
    }

    private static List<String> generatePack(FormatBuckets buckets, MatchRng rng) {
        List<String> pack = new ArrayList<>(CARDS_PER_PACK);
        Set<String> seenInPack = new HashSet<>();

        // 1. Guaranteed 5-color collation: 1 unique card of each Knowledge color.
        for (Types.Knowledge color : FIVE_COLORS) {
            List<String> colorList = buckets.byColor.get(color);
            String picked = pickUnique(colorList, seenInPack, rng);
            if (picked != null) {
                pack.add(picked);
                seenInPack.add(picked);
            }
        }

        // 2. Guaranteed Tome collation: 1 Tome card per pack when available.
        if (pack.size() < CARDS_PER_PACK && !buckets.tomes.isEmpty()) {
            String tome = pickUnique(buckets.tomes, seenInPack, rng);
            if (tome != null) {
                pack.add(tome);
                seenInPack.add(tome);
            }
        }

        // 3. In Expanded (Set 1 + Set 2), guarantee at least 1 hybrid/multicolor flex slot when available.
        if (pack.size() < CARDS_PER_PACK && !buckets.hybrids.isEmpty()) {
            String hybrid = pickUnique(buckets.hybrids, seenInPack, rng);
            if (hybrid != null) {
                pack.add(hybrid);
                seenInPack.add(hybrid);
            }
        }

        // 4. Fill remaining slots with unique-within-pack legal cards.
        while (pack.size() < CARDS_PER_PACK) {
            String next = pickUnique(buckets.allLegal, seenInPack, rng);
            if (next == null) {
                // Fallback if pool is tiny: allow repeat
                next = buckets.allLegal.get(rng.nextInt(buckets.allLegal.size()));
            }
            pack.add(next);
            seenInPack.add(next);
        }

        return pack;
    }

    private static String pickUnique(List<String> candidates, Set<String> used, MatchRng rng) {
        if (candidates == null || candidates.isEmpty()) return null;
        int n = candidates.size();
        // Fast random probe first
        for (int attempt = 0; attempt < 16; attempt++) {
            String c = candidates.get(rng.nextInt(n));
            if (!used.contains(c)) {
                return c;
            }
        }
        // Deterministic scan of remaining unused candidates
        List<String> remaining = new ArrayList<>();
        for (String c : candidates) {
            if (!used.contains(c)) {
                remaining.add(c);
            }
        }
        if (remaining.isEmpty()) return null;
        return remaining.get(rng.nextInt(remaining.size()));
    }

    private static FormatBuckets bucketsFor(Types.CardFormat format) {
        synchronized (BUCKET_CACHE) {
            FormatBuckets cached = BUCKET_CACHE.get(format);
            if (cached != null) return cached;

            FormatBuckets built = new FormatBuckets();
            List<String> legal = new ArrayList<>(Draft.poolForSets(CardFormatRules.legalSetsFor(format)));
            Collections.sort(legal);

            Game dummy = new Game();
            UUID owner = UUID.randomUUID();

            for (String cardId : legal) {
                built.allLegal.add(cardId);
                Card card = HelperFunctions.createCard(dummy, owner, cardId);
                if (card == null) continue;

                boolean isTome = card.types.contains(Card.CardType.Tome);
                if (isTome) {
                    built.tomes.add(cardId);
                }

                Map<Types.Knowledge, Integer> reqs = card.knowledge;
                List<Types.Knowledge> colors = new ArrayList<>();
                if (reqs != null) {
                    for (Map.Entry<Types.Knowledge, Integer> e : reqs.entrySet()) {
                        if (e.getKey() != null && e.getKey() != Types.Knowledge.NONE
                                && e.getValue() != null && e.getValue() > 0) {
                            colors.add(e.getKey());
                        }
                    }
                }
                if (colors.size() >= 2) {
                    built.hybrids.add(cardId);
                }
                for (Types.Knowledge k : colors) {
                    List<String> list = built.byColor.get(k);
                    if (list != null) {
                        list.add(cardId);
                    }
                }
            }

            BUCKET_CACHE.put(format, built);
            return built;
        }
    }
}
