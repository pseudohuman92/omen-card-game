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

    public Deck(UUID playerId) {
    }

    public Deck(Game game, UUID playerId, String[] decklist) {
        for (String s : decklist) {
            if (s == null) throw new IllegalArgumentException("Null decklist entry");
            String[] tokens = s.split(";", -1);
            if (tokens.length != 2 || tokens[0].isBlank() || tokens[1].isBlank())
                throw new IllegalArgumentException("Invalid decklist entry: " + s);
            int count = parseInt(tokens[0]);
            if (count <= 0) throw new IllegalArgumentException("Decklist count must be positive: " + s);
            String name = resolveCanonicalCardIdentifier(tokens[1].replace(" ", "")
                    .replace("-", "")
                    .replace("'", ""));
            if (isGeneratedOnly(name)) {
                throw new IllegalArgumentException("Generated-only card cannot be imported into a deck: " + name);
            }
            for (int j = 0; j < count; j++) {
                Card c = HelperFunctions.createCard(game, playerId, name);
                if (c == null) throw new IllegalArgumentException("Unknown card in decklist: " + name);
                c.zone = Game.Zone.Deck;
                add(c);
            }
        }
    }

    private static volatile java.util.Map<String, String> displayNameToStableId;

    private static java.util.Map<String, String> displayNameLookup() {
        java.util.Map<String, String> cached = displayNameToStableId;
        if (cached != null) return cached;
        synchronized (Deck.class) {
            if (displayNameToStableId != null) return displayNameToStableId;
            java.util.Map<String, String> built = new java.util.HashMap<>();
            try (Game g = new Game()) {
                UUID owner = UUID.randomUUID();
                for (String cls : HelperFunctions.getClassesInPackage("com.visitor.sets.base")) {
                    String stableId = "base." + cls;
                    Card c = HelperFunctions.createCard(g, owner, stableId);
                    if (c != null && c.name != null) {
                        String sanitized = "base." + c.name.replace(" ", "")
                                .replace("-", "")
                                .replace("'", "");
                        built.put(sanitized, stableId);
                    }
                }
            }
            displayNameToStableId = java.util.Collections.unmodifiableMap(built);
            return displayNameToStableId;
        }
    }

    public static String resolveCanonicalCardIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) return identifier;
        try {
            Class.forName("com.visitor.sets." + identifier);
            return identifier;
        } catch (ClassNotFoundException ignored) {
            return displayNameLookup().getOrDefault(identifier, identifier);
        }
    }

    /** Generated-only infrastructure and all approved Transform destinations. */
    private static final Set<String> GENERATED_INFRASTRUCTURE = Set.of(
            "PredictionTerminal", "IncubationPod", "BoneAltar",
            "AmmunitionCache", "ShieldStation");

    public static boolean isGeneratedOnly(String name) {
        if (name == null) return false;
        String canonical = resolveCanonicalCardIdentifier(name);
        String id = canonical.startsWith("base.") ? canonical.substring("base.".length()) : canonical;
        return GENERATED_INFRASTRUCTURE.contains(id)
                || TransformCatalog.isTransformDestination("base." + id);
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
    }

    public void shuffle() {
        Collections.shuffle(this, new SecureRandom());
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
        shuffleInto(new SecureRandom(), cards);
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
            counts.merge(identifier, 1, Integer::sum);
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
