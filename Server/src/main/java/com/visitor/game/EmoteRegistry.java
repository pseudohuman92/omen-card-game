package com.visitor.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Canonical server-authoritative catalog of in-match sticker emotes ({@code OMEN-EMOTES-001}).
 *
 * <p>All six starter emotes are free for every player. Each definition carries an explicit
 * {@code starterFree} flag and {@code entitlementKey} so {@code OMEN-STORE-001} can later gate
 * unlockable/premium emotes without changing protocol contracts or match relay code.
 */
public final class EmoteRegistry {

    public static final int MAX_EMOTE_ID_LENGTH = 64;

    public static final String EMOTE_SALUTE = "emote_salute";
    public static final String EMOTE_WELL_PLAYED = "emote_well_played";
    public static final String EMOTE_THINKING = "emote_thinking";
    public static final String EMOTE_SHOCK = "emote_shock";
    public static final String EMOTE_ADAPT = "emote_adapt";
    public static final String EMOTE_GG = "emote_gg";

    public static final class EmoteDefinition {
        public final String id;
        public final String label;
        public final String faction;
        public final boolean starterFree;
        public final String entitlementKey;

        public EmoteDefinition(String id, String label, String faction, boolean starterFree, String entitlementKey) {
            this.id = Objects.requireNonNull(id, "id");
            this.label = Objects.requireNonNull(label, "label");
            this.faction = Objects.requireNonNull(faction, "faction");
            this.starterFree = starterFree;
            this.entitlementKey = entitlementKey == null ? "" : entitlementKey;
        }
    }

    private static final Map<String, EmoteDefinition> BY_ID;
    private static final List<EmoteDefinition> ALL_EMOTES;
    private static final Set<String> STARTER_IDS;

    static {
        Map<String, EmoteDefinition> map = new LinkedHashMap<>();
        register(map, new EmoteDefinition(EMOTE_SALUTE, "Salute", "AEGIS", true, "emote:" + EMOTE_SALUTE));
        register(map, new EmoteDefinition(EMOTE_WELL_PLAYED, "Well Played", "COVENANT", true, "emote:" + EMOTE_WELL_PLAYED));
        register(map, new EmoteDefinition(EMOTE_THINKING, "Thinking", "PARALLAX", true, "emote:" + EMOTE_THINKING));
        register(map, new EmoteDefinition(EMOTE_SHOCK, "Shock", "ASH", true, "emote:" + EMOTE_SHOCK));
        register(map, new EmoteDefinition(EMOTE_ADAPT, "Adapt", "STRAIN", true, "emote:" + EMOTE_ADAPT));
        register(map, new EmoteDefinition(EMOTE_GG, "Good Game", "NEUTRAL", true, "emote:" + EMOTE_GG));
        BY_ID = Collections.unmodifiableMap(map);
        ALL_EMOTES = Collections.unmodifiableList(new ArrayList<>(map.values()));
        Set<String> starters = new LinkedHashSet<>();
        for (EmoteDefinition def : map.values()) {
            if (def.starterFree) {
                starters.add(def.id);
            }
        }
        STARTER_IDS = Collections.unmodifiableSet(starters);
    }

    private EmoteRegistry() {}

    private static void register(Map<String, EmoteDefinition> map, EmoteDefinition def) {
        if (map.put(def.id, def) != null) {
            throw new IllegalStateException("Duplicate emote id: " + def.id);
        }
    }

    /** Fast syntactic gate rejecting null, empty, oversized, whitespace, or non-identifier IDs. */
    public static boolean isValidFormat(String emoteId) {
        if (emoteId == null || emoteId.isEmpty() || emoteId.length() > MAX_EMOTE_ID_LENGTH) {
            return false;
        }
        for (int i = 0; i < emoteId.length(); i++) {
            char c = emoteId.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9')
                    || c == '_';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }

    public static boolean isKnown(String emoteId) {
        return isValidFormat(emoteId) && BY_ID.containsKey(emoteId);
    }

    public static Optional<EmoteDefinition> get(String emoteId) {
        if (!isValidFormat(emoteId)) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_ID.get(emoteId));
    }

    public static List<EmoteDefinition> allEmotes() {
        return ALL_EMOTES;
    }

    public static Set<String> starterEmoteIds() {
        return STARTER_IDS;
    }

    /**
     * Checks whether a player with {@code unlockedEntitlements} may send {@code emoteId}.
     * Starter emotes are unconditionally usable; non-starter emotes require matching entitlement.
     */
    public static boolean canUse(String emoteId, Set<String> unlockedEntitlements) {
        EmoteDefinition def = isValidFormat(emoteId) ? BY_ID.get(emoteId) : null;
        if (def == null) {
            return false;
        }
        return canUse(def, unlockedEntitlements);
    }

    public static boolean canUse(EmoteDefinition def, Set<String> unlockedEntitlements) {
        if (def == null) {
            return false;
        }
        if (def.starterFree) {
            return true;
        }
        return unlockedEntitlements != null
                && !def.entitlementKey.isEmpty()
                && unlockedEntitlements.contains(def.entitlementKey);
    }
}
