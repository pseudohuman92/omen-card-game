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

        private Move(UUID playerId, UUID cardId, Zone from, Zone to) {
            this.playerId = playerId;
            this.cardId = cardId;
            this.from = from;
            this.to = to;
        }
    }

    private final Map<UUID, EnumMap<Zone, List<UUID>>> staged = new LinkedHashMap<>();
    private final Map<UUID, Map<Zone, List<UUID>>> initial;
    private final List<Move> moves = new ArrayList<>();
    private boolean sealed;
    private boolean invalidated;

    public StagedInactiveZonePlan(Map<UUID, Map<Zone, List<UUID>>> initial) {
        Objects.requireNonNull(initial, "initial");
        Set<UUID> identities = new HashSet<>();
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
        if (sealed) throw new IllegalStateException("Plan sealed");
        if (invalidated) throw new IllegalStateException("Plan invalidated by failed child");
        try {
            if (cardId == null || from == to || !inactive(from) || !inactive(to))
                throw new IllegalArgumentException("Invalid inactive-zone move");
            EnumMap<Zone, List<UUID>> zones = staged.get(playerId);
            if (zones == null) throw new IllegalArgumentException("Unknown player");
            List<UUID> source = zones.get(from), destination = zones.get(to);
            if (Collections.frequency(source, cardId) != 1 || destination.contains(cardId))
                throw new IllegalArgumentException("Stale staged source or destination");
            source.remove(cardId);
            destination.add(cardId);
            moves.add(new Move(playerId, cardId, from, to));
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    private static boolean inactive(Zone zone) {
        return zone == Zone.Deck || zone == Zone.Hand || zone == Zone.Discard_Pile;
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
