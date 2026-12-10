package com.visitor.game.events;

import com.visitor.game.parts.Base.Zone;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Declarative, ordered Deck/Hand/Discard transfers evaluated without touching
 * live cards or containers. One plan can validate sequential children against
 * their predecessors; the match owner applies its immutable log later.
 * Active zones and card effects require the wider staged match model.
 */
public final class StagedInactiveZonePlan {
    public static final class Move {
        public final UUID playerId;
        public final UUID cardId;
        public final Zone from;
        public final Zone to;
        /** Final destination index; same-zone Deck reorders emit no move fact. */
        public final int destinationIndex;

        private Move(UUID playerId, UUID cardId, Zone from, Zone to, int destinationIndex) {
            this.playerId = playerId;
            this.cardId = cardId;
            this.from = from;
            this.to = to;
            this.destinationIndex = destinationIndex;
        }
    }

    private final Map<UUID, EnumMap<Zone, List<UUID>>> staged = new LinkedHashMap<>();
    private final Map<UUID, Map<Zone, List<UUID>>> initial;
    private final List<Move> moves = new ArrayList<>();
    private final Set<UUID> identities = new HashSet<>();
    private boolean sealed;
    private boolean invalidated;

    public StagedInactiveZonePlan(Map<UUID, Map<Zone, List<UUID>>> initial) {
        Objects.requireNonNull(initial, "initial");
        for (Map.Entry<UUID, Map<Zone, List<UUID>>> player : initial.entrySet()) {
            UUID playerId = Objects.requireNonNull(player.getKey(), "player");
            Map<Zone, List<UUID>> supplied = Objects.requireNonNull(player.getValue(), "zones");
            EnumMap<Zone, List<UUID>> zones = new EnumMap<>(Zone.class);
            for (Zone zone : new Zone[]{Zone.Deck, Zone.Hand, Zone.Discard_Pile}) {
                List<UUID> cards = new ArrayList<>(Objects.requireNonNull(supplied.get(zone), "zone"));
                for (UUID card : cards)
                    if (card == null || !identities.add(card))
                        throw new IllegalArgumentException("Duplicate/null staged card identity");
                zones.put(zone, cards);
            }
            staged.put(playerId, zones);
        }
        this.initial = preview();
    }

    public void move(UUID playerId, UUID cardId, Zone from, Zone to) {
        stageMove(playerId,cardId,from,to,false);
    }

    public void moveToTopOfDeck(UUID playerId, UUID cardId, Zone from) {
        stageMove(playerId,cardId,from,Zone.Deck,true);
    }

    /** Creation in Hand is an insertion, not a Deck draw. */
    public void createInHand(UUID playerId, UUID cardId) {
        if (sealed) throw new IllegalStateException("Plan sealed");
        if (invalidated) throw new IllegalStateException("Plan invalidated by failed child");
        try {
            EnumMap<Zone, List<UUID>> zones = staged.get(playerId);
            if (zones == null || cardId == null || !identities.add(cardId))
                throw new IllegalArgumentException("Invalid generated card identity");
            List<UUID> hand = zones.get(Zone.Hand);
            int index = hand.size();
            hand.add(cardId);
            moves.add(new Move(playerId,cardId,Zone.None,Zone.Hand,index));
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    private void stageMove(UUID playerId, UUID cardId, Zone from, Zone to, boolean top) {
        if (sealed) throw new IllegalStateException("Plan sealed");
        if (invalidated) throw new IllegalStateException("Plan invalidated by failed child");
        try {
            if (cardId == null || from == to || !inactive(from) || !inactive(to)
                    || (top && to != Zone.Deck))
                throw new IllegalArgumentException("Invalid inactive-zone move");
            EnumMap<Zone, List<UUID>> zones = staged.get(playerId);
            if (zones == null) throw new IllegalArgumentException("Unknown player");
            List<UUID> source = zones.get(from), destination = zones.get(to);
            if (Collections.frequency(source, cardId) != 1 || destination.contains(cardId))
                throw new IllegalArgumentException("Stale staged source or destination");
            source.remove(cardId);
            int destinationIndex = top ? 0 : destination.size();
            destination.add(destinationIndex,cardId);
            moves.add(new Move(playerId, cardId, from, to, destinationIndex));
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    private static boolean inactive(Zone zone) {
        return zone == Zone.Deck || zone == Zone.Hand || zone == Zone.Discard_Pile;
    }

    /** Reorder an existing Deck card without fabricating a zone-change fact. */
    public void reorderDeck(UUID playerId, UUID cardId, boolean top) {
        if (sealed) throw new IllegalStateException("Plan sealed");
        if (invalidated) throw new IllegalStateException("Plan invalidated by failed child");
        try {
            EnumMap<Zone, List<UUID>> zones = staged.get(playerId);
            if (zones == null || cardId == null)
                throw new IllegalArgumentException("Unknown deck card or player");
            List<UUID> deck = zones.get(Zone.Deck);
            if (Collections.frequency(deck, cardId) != 1)
                throw new IllegalArgumentException("Stale staged deck card");
            deck.remove(cardId);
            int index = top ? 0 : deck.size();
            deck.add(index, cardId);
            moves.add(new Move(playerId, cardId, Zone.Deck, Zone.Deck, index));
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public List<Move> seal() {
        if (invalidated) throw new IllegalStateException("Plan invalidated by failed child");
        sealed = true;
        return Collections.unmodifiableList(new ArrayList<>(moves));
    }

    public Map<UUID, Map<Zone, List<UUID>>> initial() { return initial; }

    /** Detached preview for later validation and deterministic replay. */
    public Map<UUID, Map<Zone, List<UUID>>> preview() {
        if (invalidated) throw new IllegalStateException("Plan invalidated by failed child");
        Map<UUID, Map<Zone, List<UUID>>> result = new LinkedHashMap<>();
        for (Map.Entry<UUID, EnumMap<Zone, List<UUID>>> player : staged.entrySet()) {
            Map<Zone, List<UUID>> zones = new EnumMap<>(Zone.class);
            for (Map.Entry<Zone, List<UUID>> zone : player.getValue().entrySet())
                zones.put(zone.getKey(), Collections.unmodifiableList(new ArrayList<>(zone.getValue())));
            result.put(player.getKey(), Collections.unmodifiableMap(zones));
        }
        return Collections.unmodifiableMap(result);
    }
}
