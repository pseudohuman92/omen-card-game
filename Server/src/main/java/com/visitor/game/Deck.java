package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;

import java.security.SecureRandom;
import java.util.Collections;
import java.util.UUID;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;
import java.util.Random;
import java.util.function.Predicate;

import static java.lang.Integer.parseInt;

/**
 * Ordered card zone whose index zero is the top of the deck. Extraction and
 * insertion helpers keep card.zone aligned with membership; deck lists use
 * count;set.CardClass entries so they can be recreated for a new match.
 */
public class Deck extends Arraylist<Card> {

    private final Game game;

    public Deck(UUID playerId) {
        this.game = null;
    }

    public Deck(Game game, UUID playerId, String[] decklist) {
        this.game = game;
        for (String s : decklist) {
            if (s == null) throw new IllegalArgumentException("Null decklist entry");
            String[] tokens = s.split(";", -1);
            if (tokens.length != 2 || tokens[0].isBlank() || tokens[1].isBlank())
                throw new IllegalArgumentException("Invalid decklist entry: " + s);
            int count = parseInt(tokens[0]);
            if (count <= 0) throw new IllegalArgumentException("Decklist count must be positive: " + s);
            com.visitor.card.CardVariantRegistry.ParsedDeckCardToken parsed =
                    com.visitor.card.CardVariantRegistry.parseDeckCardToken(tokens[1]);
            if (parsed.rawCardName.isBlank())
                throw new IllegalArgumentException("Invalid decklist entry: " + s);
            String name = HelperFunctions.resolveCardName(parsed.rawCardName.replace(" ", "")
                    .replace("-", "")
                    .replace("'", ""));
            if (isGeneratedOnly(name)) {
                throw new IllegalArgumentException("Generated-only card cannot be imported into a deck: " + name);
            }
            for (int j = 0; j < count; j++) {
                Card c = HelperFunctions.createCard(game, playerId, name);
                if (c == null) throw new IllegalArgumentException("Unknown card in decklist: " + name);
                c.setCosmeticVariant(parsed.rawSpec);
                c.zone = Game.Zone.Deck;
                add(c);
            }
        }
    }

    /**
     * Create an ordered deck (index 0 = top) without shuffling. Enforces generated-only
     * restrictions and canonical card resolution identically to constructed decklists.
     */
    public static Deck createOrdered(Game game, UUID playerId, List<String> orderedCardNames) {
        Deck deck = new Deck(game, playerId, new String[0]);
        if (orderedCardNames == null) {
            return deck;
        }
        for (String raw : orderedCardNames) {
            if (raw == null || raw.isBlank()) {
                throw new IllegalArgumentException("Blank card entry in ordered deck");
            }
            com.visitor.card.CardVariantRegistry.ParsedDeckCardToken parsed =
                    com.visitor.card.CardVariantRegistry.parseDeckCardToken(raw.trim());
            if (parsed.rawCardName.isBlank()) {
                throw new IllegalArgumentException("Blank card entry in ordered deck");
            }
            String name = HelperFunctions.resolveCardName(parsed.rawCardName.trim()
                    .replace(" ", "")
                    .replace("-", "")
                    .replace("'", ""));
            if (isGeneratedOnly(name)) {
                throw new IllegalArgumentException("Generated-only card cannot be imported into a deck: " + name);
            }
            Card c = HelperFunctions.createCard(game, playerId, name);
            if (c == null) {
                throw new IllegalArgumentException("Unknown card in ordered deck: " + name);
            }
            c.setCosmeticVariant(parsed.rawSpec);
            c.zone = Game.Zone.Deck;
            deck.add(c);
        }
        return deck;
    }


    public static final int CONSTRUCTED_MIN_CARDS = 45;
    public static final int CONSTRUCTED_MAX_COPIES = 3;
    public static final int CONSTRUCTED_MAX_SIDEBOARD = 15;

    /** Generated-only infrastructure, unit tokens, and all approved Transform destinations. */
    private static final Set<String> GENERATED_INFRASTRUCTURE = Set.of(
            "PredictionTerminal", "IncubationPod", "BoneAltar",
            "AmmunitionCache", "ShieldStation", "Bat", "Zombie");

    public static boolean isGeneratedOnly(String name) {
        if (name == null) return false;
        String trimmed = name.trim();
        if (trimmed.isEmpty()) return false;
        String lower = trimmed.toLowerCase(java.util.Locale.ROOT);
        if (lower.startsWith("token.") || lower.equals("unittoken") || lower.endsWith(".unittoken")) {
            return true;
        }
        int dot = trimmed.indexOf('.');
        String bareId = dot >= 0 ? trimmed.substring(dot + 1) : trimmed;
        if (GENERATED_INFRASTRUCTURE.contains(bareId)) {
            return true;
        }
        if (TransformCatalog.isTransformDestination(trimmed)) {
            return true;
        }
        String resolved = HelperFunctions.resolveCardName(trimmed);
        if (TransformCatalog.isTransformDestination(resolved)) {
            return true;
        }
        return TransformCatalog.isTransformDestinationClass(bareId);
    }

    /**
     * Validates a Constructed decklist per OMEN rule §1302.3 using the active default legal sets
     * (Set 1 {@code base} only by default, or Set 1 + Set 2 when {@code -Domen.sets.includeSet2=true}):
     * minimum 45 cards, no maximum, at most 3 copies per canonical card,
     * valid deck-buildable card IDs in the active legal sets only, and no generated-only or token cards.
     *
     * @throws IllegalArgumentException if any rule is violated
     */
    public static void validateConstructedDecklist(String[] decklist) {
        validateConstructedDecklist(decklist, CardFormatRules.legalSetsFor(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL));
    }

    public static void validateConstructedDecklist(String[] decklist, Types.CardFormat format) {
        validateConstructedDecklist(decklist, CardFormatRules.legalSetsFor(format));
    }

    /**
     * Validates a Constructed decklist against an explicit collection of legal set codes
     * (e.g., {@code List.of("base")} or {@code List.of("base", "set2")}).
     *
     * @throws IllegalArgumentException if any rule is violated
     */
    public static void validateConstructedDecklist(String[] decklist, java.util.Collection<String> legalSets) {
        validateConstructedDeckWithSideboard(decklist, null, legalSets);
    }

    /**
     * Validates a Constructed main deck and optional 0-15 card sideboard per approved ruling {@code BO3-1A}:
     * main deck >= 45 cards, sideboard 0..15 cards, and at most 3 copies per canonical card across
     * main deck + sideboard combined, legal sets only, and no generated-only or token cards.
     *
     * @throws IllegalArgumentException if any rule is violated
     */
    public static void validateConstructedDeckWithSideboard(String[] mainDeck, String[] sideboard) {
        validateConstructedDeckWithSideboard(mainDeck, sideboard,
                CardFormatRules.legalSetsFor(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL));
    }

    public static void validateConstructedDeckWithSideboard(String[] mainDeck,
                                                            String[] sideboard,
                                                            Types.CardFormat format) {
        validateConstructedDeckWithSideboard(mainDeck, sideboard, CardFormatRules.legalSetsFor(format));
    }

    public static void validateConstructedDeckWithSideboard(String[] mainDeck,
                                                            String[] sideboard,
                                                            java.util.Collection<String> legalSets) {
        if (mainDeck == null || mainDeck.length == 0) {
            throw new IllegalArgumentException(
                    "Constructed deck must contain at least " + CONSTRUCTED_MIN_CARDS + " cards");
        }
        Set<String> allowedSets = resolveAllowedSets(legalSets);
        java.util.Map<String, Integer> combinedCounts = new java.util.HashMap<>();
        int mainTotal = parseAndAccumulateConstructedZone(mainDeck, allowedSets, combinedCounts, "deck");
        if (mainTotal < CONSTRUCTED_MIN_CARDS) {
            throw new IllegalArgumentException("Constructed deck must contain at least "
                    + CONSTRUCTED_MIN_CARDS + " cards (got " + mainTotal + ")");
        }
        if (sideboard != null && sideboard.length > 0) {
            int sideboardTotal = parseAndAccumulateConstructedZone(sideboard, allowedSets, combinedCounts, "sideboard");
            if (sideboardTotal > CONSTRUCTED_MAX_SIDEBOARD) {
                throw new IllegalArgumentException("Constructed sideboard may contain at most "
                        + CONSTRUCTED_MAX_SIDEBOARD + " cards (got " + sideboardTotal + ")");
            }
        }
    }

    static Set<String> resolveAllowedSets(java.util.Collection<String> legalSets) {
        Set<String> allowedSets = new HashSet<>();
        if (legalSets != null) {
            for (String set : legalSets) {
                if (set != null && !set.isBlank()) {
                    allowedSets.add(set.trim().toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        if (allowedSets.isEmpty()) {
            allowedSets.add(HelperFunctions.COLLECTION_SET);
        }
        return allowedSets;
    }

    private static int parseAndAccumulateConstructedZone(String[] entries,
                                                         Set<String> allowedSets,
                                                         java.util.Map<String, Integer> combinedCounts,
                                                         String zoneLabel) {
        int totalCards = 0;
        for (String entry : entries) {
            if (entry == null) {
                throw new IllegalArgumentException("Null " + zoneLabel + " entry");
            }
            String[] tokens = entry.split(";", -1);
            if (tokens.length != 2 || tokens[0].isBlank() || tokens[1].isBlank()) {
                throw new IllegalArgumentException("Invalid " + zoneLabel + " entry: " + entry);
            }
            int count;
            try {
                count = parseInt(tokens[0].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid " + zoneLabel + " count: " + entry, e);
            }
            if (count <= 0) {
                throw new IllegalArgumentException("Decklist count must be positive: " + entry);
            }
            com.visitor.card.CardVariantRegistry.ParsedDeckCardToken parsedToken =
                    com.visitor.card.CardVariantRegistry.parseDeckCardToken(tokens[1]);
            if (parsedToken.rawCardName.isBlank()) {
                throw new IllegalArgumentException("Invalid " + zoneLabel + " entry: " + entry);
            }
            String rawName = parsedToken.rawCardName.trim()
                    .replace(" ", "")
                    .replace("-", "")
                    .replace("'", "");
            String canonical = HelperFunctions.resolveCardName(rawName);
            if (isGeneratedOnly(canonical)) {
                throw new IllegalArgumentException(
                        "Generated-only or token card is not legal in Constructed: " + canonical);
            }
            int dot = canonical.indexOf('.');
            String cardSet = dot > 0 ? canonical.substring(0, dot).toLowerCase(java.util.Locale.ROOT) : "";
            if (!allowedSets.contains(cardSet)) {
                throw new IllegalArgumentException(
                        "Card is not in the legal Constructed set: " + canonical);
            }
            validateConstructibleCardClass(canonical);
            if (count > CONSTRUCTED_MAX_COPIES) {
                throw new IllegalArgumentException("Constructed deck exceeds maximum of "
                        + CONSTRUCTED_MAX_COPIES + " copies for " + canonical + ": " + count);
            }
            int updated = combinedCounts.merge(canonical, count, Integer::sum);
            if (updated > CONSTRUCTED_MAX_COPIES) {
                throw new IllegalArgumentException("Constructed deck + sideboard exceeds maximum of "
                        + CONSTRUCTED_MAX_COPIES + " combined copies for " + canonical + ": " + updated);
            }
            totalCards += count;
        }
        return totalCards;
    }

    static void validateConstructibleCardClass(String canonical) {
        try {
            Class<?> cardClass = Class.forName("com.visitor.sets." + canonical);
            if (!Card.class.isAssignableFrom(cardClass)
                    || java.lang.reflect.Modifier.isAbstract(cardClass.getModifiers())
                    || com.visitor.sets.token.UnitToken.class.isAssignableFrom(cardClass)) {
                throw new IllegalArgumentException("Card is not a legal Constructed card: " + canonical);
            }
            cardClass.getConstructor(Game.class, UUID.class);
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            throw new IllegalArgumentException("Unknown card in decklist: " + canonical, e);
        }
    }

    public Arraylist<Card> extractFromTop(int count) {
        Arraylist<Card> cards = new Arraylist<>();
        for (int i = 0; i < count && !isEmpty(); i++) {
            cards.add(extractTopmost(Predicates::any));
        }
        return cards;
    }

    public Card extractTopmost(Predicate<Card> pred) {
        for (int i = 0; i < size(); i++) {
            if (pred.test(get(i))) {
                Card c = remove(i);
                c.zone = Base.Zone.None;
                if (game != null) {
                    game.clearCardVisibility(c.getId());
                }
                return c;
            }
        }
        return null;
    }

    public Arraylist<Card> getFromTop(int count) {
        Arraylist<Card> cards = new Arraylist<>();
        for (int i = 0; i < count && i < size(); i++) {
            cards.add(get(i));
        }
        return cards;
    }

    public Card getTopmost(Predicate<Card> pred) {
        for (Card card : this) {
            if (pred.test(card)) {
                return card;
            }
        }
        return null;
    }

    /**
     * Commit a private Forecast choice. The first lists are ordered top and bottom
     * partitions of exactly the inspected top cards. Uninspected cards keep order.
     * Validate everything before mutating the deck.
     */
    public List<UUID> forecastCandidates(int count) {
        if (count < 0) throw new IllegalArgumentException("Negative Forecast count");
        List<UUID> candidates = new java.util.ArrayList<>();
        for (int i = 0; i < Math.min(count, size()); i++) candidates.add(get(i).getId());
        return java.util.Collections.unmodifiableList(candidates);
    }

    public void reorderForecast(int inspectedCount, List<UUID> top, List<UUID> bottom) {
        if (inspectedCount < 0 || inspectedCount > size() || top == null || bottom == null
                || top.size() + bottom.size() != inspectedCount) {
            throw new IllegalArgumentException("Invalid Forecast partition size");
        }
        Set<UUID> expected = new HashSet<>();
        for (int i = 0; i < inspectedCount; i++) expected.add(get(i).getId());
        Set<UUID> seen = new HashSet<>();
        for (UUID id : top) {
            if (id == null || !expected.contains(id) || !seen.add(id))
                throw new IllegalArgumentException("Invalid Forecast top card");
        }
        for (UUID id : bottom) {
            if (id == null || !expected.contains(id) || !seen.add(id))
                throw new IllegalArgumentException("Invalid Forecast bottom card");
        }
        if (seen.size() != inspectedCount)
            throw new IllegalArgumentException("Incomplete Forecast partition");
        java.util.Map<UUID, Card> cards = new java.util.HashMap<>();
        for (int i = 0; i < inspectedCount; i++) cards.put(get(i).getId(), get(i));
        for (int i = inspectedCount - 1; i >= 0; i--) remove(i);
        int at = 0;
        for (UUID id : top) add(at++, cards.get(id));
        for (UUID id : bottom) add(cards.get(id));
        if (game != null && inspectedCount > 0) {
            // Private Forecast reordering invalidates any opponent knowledge of inspected deck cards.
            for (Card card : cards.values()) {
                if (card != null && card.controller != null) {
                    UUID opponentId = game.getOpponentId(card.controller);
                    if (opponentId != null) {
                        game.clearCardVisibilityForViewer(card.getId(), opponentId);
                    }
                }
            }
        }
    }

    private Random rng() {
        return game != null ? game.random() : new SecureRandom();
    }

    public void shuffle() {
        shuffle(rng());
    }

    public void shuffle(Random rand) {
        Collections.shuffle(this, rand);
        if (game != null) {
            game.clearCardVisibilityForCards(this);
        }
    }

    public void putToIndex(int index, Card... cards) {
        // Inserting at zero makes the first supplied card the new top card.
        if (index < 0 || index > size()) {
            throw new IndexOutOfBoundsException("Invalid deck insertion index: " + index);
        }
        new Arraylist<>(cards).forEach(c-> c.zone = Base.Zone.Deck);
        addAll(index, cards);
    }

    public void putToBottom(Card... cards) {
        putToIndex(size(), cards);
    }

    public void putToTop(Card... cards) {
        putToIndex(0, cards);
    }

    public void shuffleInto(Card... cards) {
        shuffleInto(rng(), cards);
    }

    void shuffleInto(Random rand, Card... cards) {
        for (Card card : cards) {
            card.zone = Base.Zone.Deck;
            add(rand.nextInt(size() + 1), card);
        }
    }

    public Arraylist<String> toDeckList() {
        Arraylist<String> decklist = new Arraylist<>();
        TreeMap<String, Integer> counts = new TreeMap<>();
        for (Card c : this) {
            String identifier = c.getClass().getName().substring("com.visitor.sets.".length());
            if (isGeneratedOnly(identifier))
                throw new IllegalStateException("Generated-only card cannot be exported into a decklist: " + identifier);
            com.visitor.card.CardVariantRegistry.CardVariantSpec spec =
                    new com.visitor.card.CardVariantRegistry.CardVariantSpec(
                            c.getArtVariantId(), c.getFoilStyle(), c.isTextless(), c.isParallaxEnabled());
            String entryKey = spec.isStandard()
                    ? identifier
                    : spec.formatDeckEntry(1, identifier).substring(2);
            counts.merge(entryKey, 1, Integer::sum);
        }
        counts.forEach((identifier, count) -> decklist.add(count + ";" + identifier));
        return decklist;
    }

    public CounterMap<Types.Knowledge> getDeckColors() {
        CounterMap<Types.Knowledge> colors = new CounterMap<>();
        this.forEach(c -> colors.merge(c.knowledge));
        return colors;
    }
}
