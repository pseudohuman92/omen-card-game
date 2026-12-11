package com.visitor.game.events;

import com.visitor.card.properties.Damagable.TransformCombatSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Full declarative staged damage model over an isolated rules view.
 * Covers unit and player targets, combat and noncombat damage, Shield absorption,
 * temporary and permanent health, continuous health bonuses, Trample spillover
 * children, Lifelink player health gain, Drain source healing, Deadly combat
 * lethality, and ordered lethal unit/player derivation without touching live state.
 */
public final class StagedDamagePlan {

    public static final class UnitSnapshot {
        public final UUID cardId;
        public final UUID controllerId;
        public final long battlefieldGeneration;
        public final TransformCombatSnapshot combat;
        public final int continuousHealth;
        public final boolean unit;
        public final boolean spell;
        public final boolean attacking;
        public final boolean trample;
        public final boolean lifelink;
        public final boolean drain;
        public final boolean deadly;

        public UnitSnapshot(UUID cardId, UUID controllerId, long battlefieldGeneration,
                TransformCombatSnapshot combat, int continuousHealth,
                boolean unit, boolean spell, boolean attacking,
                boolean trample, boolean lifelink, boolean drain, boolean deadly) {
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.controllerId = Objects.requireNonNull(controllerId, "controllerId");
            this.battlefieldGeneration = battlefieldGeneration;
            this.combat = Objects.requireNonNull(combat, "combat");
            this.continuousHealth = continuousHealth;
            this.unit = unit;
            this.spell = spell;
            this.attacking = attacking;
            this.trample = trample;
            this.lifelink = lifelink;
            this.drain = drain;
            this.deadly = deadly;
        }
    }

    public static final class PlayerSnapshot {
        public final UUID playerId;
        public final int health;
        public final int shield;
        public final int temporaryShield;

        public PlayerSnapshot(UUID playerId, int health, int shield, int temporaryShield) {
            this.playerId = Objects.requireNonNull(playerId, "playerId");
            this.health = health;
            this.shield = Math.max(0, shield);
            this.temporaryShield = Math.max(0, temporaryShield);
        }
    }

    private static final class StagedUnit {
        final UnitSnapshot initial;
        int health;
        int maxHealth;
        int temporaryHealth;
        int shield;
        int temporaryShield;
        boolean receivedDeadlyCombatDamage;
        UUID lastCombatDamageSource;

        StagedUnit(UnitSnapshot initial) {
            this.initial = initial;
            this.health = initial.combat.health();
            this.maxHealth = initial.combat.maxHealth();
            this.temporaryHealth = initial.combat.temporaryHealth();
            this.shield = initial.combat.shield();
            this.temporaryShield = initial.combat.temporaryShield();
            this.receivedDeadlyCombatDamage = initial.combat.receivedDeadlyCombatDamage();
            this.lastCombatDamageSource = initial.combat.lastCombatDamageSource();
        }

        int effectiveHealth() {
            return health + temporaryHealth + initial.continuousHealth;
        }

        int effectiveShield() {
            return Math.max(0, shield + temporaryShield);
        }
    }

    private static final class StagedPlayer {
        final UUID playerId;
        int health;
        int shield;
        int temporaryShield;

        StagedPlayer(PlayerSnapshot initial) {
            this.playerId = initial.playerId;
            this.health = initial.health;
            this.shield = initial.shield;
            this.temporaryShield = initial.temporaryShield;
        }

        int effectiveShield() {
            return Math.max(0, shield + temporaryShield);
        }
    }

    public static final class Packet {
        public final UUID sourceId;
        public final UUID targetId;
        public final boolean targetIsPlayer;
        public final int requested;
        public final int absorbed;
        public final int dealt;
        public final int healthAfter;
        public final boolean combat;
        public final boolean mayKill;
        public final boolean shieldedBefore;
        public final boolean survived;
        public final boolean lethal;
        public final boolean trampleSpillover;

        private Packet(UUID sourceId, UUID targetId, boolean targetIsPlayer,
                int requested, int absorbed, int dealt, int healthAfter,
                boolean combat, boolean mayKill, boolean shieldedBefore,
                boolean survived, boolean lethal, boolean trampleSpillover) {
            this.sourceId = sourceId;
            this.targetId = targetId;
            this.targetIsPlayer = targetIsPlayer;
            this.requested = requested;
            this.absorbed = absorbed;
            this.dealt = dealt;
            this.healthAfter = healthAfter;
            this.combat = combat;
            this.mayKill = mayKill;
            this.shieldedBefore = shieldedBefore;
            this.survived = survived;
            this.lethal = lethal;
            this.trampleSpillover = trampleSpillover;
        }
    }

    public static final class LifelinkGain {
        public final UUID playerId;
        public final int amount;
        LifelinkGain(UUID playerId, int amount) {
            this.playerId = playerId;
            this.amount = amount;
        }
    }

    public static final class DrainHeal {
        public final UUID sourceCardId;
        public final int amount;
        DrainHeal(UUID sourceCardId, int amount) {
            this.sourceCardId = sourceCardId;
            this.amount = amount;
        }
    }

    public static final class Result {
        public final List<Packet> packets;
        public final List<LifelinkGain> lifelinkGains;
        public final List<DrainHeal> drainHeals;
        public final List<UUID> lethalUnits;
        public final List<UUID> lethalPlayers;
        public final Map<UUID, Integer> finalUnitHealth;
        public final Map<UUID, Integer> finalPlayerHealth;

        private Result(List<Packet> packets, List<LifelinkGain> lifelinkGains,
                List<DrainHeal> drainHeals, List<UUID> lethalUnits,
                List<UUID> lethalPlayers, Map<UUID, Integer> finalUnitHealth,
                Map<UUID, Integer> finalPlayerHealth) {
            this.packets = Collections.unmodifiableList(new ArrayList<>(packets));
            this.lifelinkGains = Collections.unmodifiableList(new ArrayList<>(lifelinkGains));
            this.drainHeals = Collections.unmodifiableList(new ArrayList<>(drainHeals));
            this.lethalUnits = Collections.unmodifiableList(new ArrayList<>(lethalUnits));
            this.lethalPlayers = Collections.unmodifiableList(new ArrayList<>(lethalPlayers));
            this.finalUnitHealth = Collections.unmodifiableMap(new LinkedHashMap<>(finalUnitHealth));
            this.finalPlayerHealth = Collections.unmodifiableMap(new LinkedHashMap<>(finalPlayerHealth));
        }
    }

    private final Map<UUID, StagedUnit> units = new LinkedHashMap<>();
    private final Map<UUID, StagedPlayer> players = new LinkedHashMap<>();
    private final List<Packet> packets = new ArrayList<>();
    private final List<LifelinkGain> lifelinkGains = new ArrayList<>();
    private final List<DrainHeal> drainHeals = new ArrayList<>();
    private final Set<UUID> lethalUnits = new LinkedHashSet<>();
    private final Set<UUID> lethalPlayers = new LinkedHashSet<>();
    private boolean sealed;
    private boolean invalidated;

    public StagedDamagePlan(Map<UUID, UnitSnapshot> unitSnapshots,
            Map<UUID, PlayerSnapshot> playerSnapshots) {
        Objects.requireNonNull(unitSnapshots, "unitSnapshots");
        Objects.requireNonNull(playerSnapshots, "playerSnapshots");
        for (Map.Entry<UUID, UnitSnapshot> entry : unitSnapshots.entrySet()) {
            UUID id = Objects.requireNonNull(entry.getKey(), "unitId");
            units.put(id, new StagedUnit(Objects.requireNonNull(entry.getValue(), "unitSnapshot")));
        }
        for (Map.Entry<UUID, PlayerSnapshot> entry : playerSnapshots.entrySet()) {
            UUID id = Objects.requireNonNull(entry.getKey(), "playerId");
            players.put(id, new StagedPlayer(Objects.requireNonNull(entry.getValue(), "playerSnapshot")));
        }
    }

    public void stageDamage(UUID sourceId, UUID targetId, int amount, boolean combat, boolean mayKill) {
        stageDamageInternal(sourceId, targetId, amount, combat, mayKill, false);
    }

    private void stageDamageInternal(UUID sourceId, UUID targetId, int amount,
            boolean combat, boolean mayKill, boolean trampleSpillover) {
        if (sealed || invalidated) throw new IllegalStateException("Damage plan closed");
        try {
            if (targetId == null || amount < 0)
                throw new IllegalArgumentException("Invalid damage target or negative amount");
            if (amount == 0) return;

            StagedUnit source = sourceId == null ? null : units.get(sourceId);
            if (players.containsKey(targetId)) {
                applyPlayerDamage(sourceId, source, players.get(targetId), amount, combat, trampleSpillover);
                return;
            }
            StagedUnit target = units.get(targetId);
            if (target == null)
                throw new IllegalArgumentException("Unknown damage target: " + targetId);
            applyUnitDamage(sourceId, source, target, amount, combat, mayKill);
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    private void applyPlayerDamage(UUID sourceId, StagedUnit source, StagedPlayer player,
            int amount, boolean combat, boolean trampleSpillover) {
        int shieldBefore = player.effectiveShield();
        boolean shieldedBefore = shieldBefore > 0;
        int absorbed = Math.min(amount, shieldBefore);
        int tempAbsorbed = Math.min(absorbed, player.temporaryShield);
        player.temporaryShield -= tempAbsorbed;
        player.shield -= (absorbed - tempAbsorbed);
        int remaining = amount - absorbed;
        if (remaining <= 0) {
            packets.add(new Packet(sourceId, player.playerId, true, amount, absorbed, 0,
                    player.health, combat, false, shieldedBefore, true, false, trampleSpillover));
            return;
        }
        int dealt = Math.min(remaining, Math.max(0, player.health));
        player.health -= dealt;
        boolean lethal = player.health <= 0;
        if (lethal) lethalPlayers.add(player.playerId);
        packets.add(new Packet(sourceId, player.playerId, true, amount, absorbed, dealt,
                player.health, combat, false, shieldedBefore, !lethal, lethal, trampleSpillover));
        applySourceLifesteal(sourceId, source, dealt);
    }

    private void applyUnitDamage(UUID sourceId, StagedUnit source, StagedUnit target,
            int amount, boolean combat, boolean mayKill) {
        int shieldBefore = target.effectiveShield();
        boolean shieldedBefore = shieldBefore > 0;
        int absorbed = Math.min(amount, shieldBefore);
        int tempAbsorbed = Math.min(absorbed, target.temporaryShield);
        target.temporaryShield -= tempAbsorbed;
        target.shield -= (absorbed - tempAbsorbed);
        int remaining = amount - absorbed;
        if (remaining <= 0) {
            boolean lethal = mayKill && target.effectiveHealth() <= 0;
            if (lethal) lethalUnits.add(target.initial.cardId);
            packets.add(new Packet(sourceId, target.initial.cardId, false, amount, absorbed, 0,
                    target.effectiveHealth(), combat, mayKill, shieldedBefore,
                    target.effectiveHealth() > 0 && !lethal, lethal, false));
            return;
        }

        int healthBefore = target.effectiveHealth();
        int dealt = Math.min(remaining, Math.max(0, healthBefore));
        boolean trampleTriggered = combat && source != null && source.initial.attacking
                && source.initial.trample && remaining > healthBefore;
        int leftover = 0;

        if (trampleTriggered) {
            leftover = remaining - healthBefore;
            target.temporaryHealth = 0;
            target.health = -target.initial.continuousHealth;
        } else {
            if (target.temporaryHealth >= remaining) {
                target.temporaryHealth -= remaining;
            } else {
                int rem = remaining - target.temporaryHealth;
                target.temporaryHealth = 0;
                target.health -= Math.min(rem, Math.max(0, target.health + target.initial.continuousHealth));
            }
        }

        if (combat && source != null && source.initial.deadly && dealt > 0) {
            target.receivedDeadlyCombatDamage = true;
        }
        if (dealt > 0) {
            target.lastCombatDamageSource = (combat && sourceId != null) ? sourceId : null;
        }

        int healthAfter = target.effectiveHealth();
        boolean lethal = mayKill && (healthAfter <= 0
                || (dealt > 0 && combat && source != null && source.initial.deadly));
        if (lethal) lethalUnits.add(target.initial.cardId);
        boolean survived = healthAfter > 0 && !lethal;

        packets.add(new Packet(sourceId, target.initial.cardId, false, amount, absorbed, dealt,
                healthAfter, combat, mayKill, shieldedBefore, survived, lethal, false));

        if (trampleTriggered && leftover > 0) {
            // Trample spillover is a distinct child damage attempt against defending player.
            stageDamageInternal(sourceId, target.initial.controllerId, leftover, false, false, true);
        }

        applySourceLifesteal(sourceId, source, dealt);
    }

    private void applySourceLifesteal(UUID sourceId, StagedUnit source, int dealt) {
        if (source == null || dealt <= 0) return;
        if (source.initial.lifelink) {
            StagedPlayer controller = players.get(source.initial.controllerId);
            if (controller != null) {
                controller.health += dealt;
                lifelinkGains.add(new LifelinkGain(controller.playerId, dealt));
            }
        }
        if (source.initial.drain) {
            int missing = Math.max(0, source.maxHealth - source.health);
            int healed = Math.min(dealt, missing);
            if (healed > 0) {
                source.health += healed;
                drainHeals.add(new DrainHeal(sourceId, healed));
            }
        }
    }

    public int stagedUnitHealth(UUID cardId) {
        StagedUnit unit = units.get(cardId);
        if (unit == null) throw new IllegalArgumentException("Unknown staged unit: " + cardId);
        return unit.effectiveHealth();
    }

    public int stagedPlayerHealth(UUID playerId) {
        StagedPlayer player = players.get(playerId);
        if (player == null) throw new IllegalArgumentException("Unknown staged player: " + playerId);
        return player.health;
    }

    public Result seal() {
        if (invalidated) throw new IllegalStateException("Damage plan invalidated by failed child");
        sealed = true;
        Map<UUID, Integer> unitHealth = new LinkedHashMap<>();
        for (Map.Entry<UUID, StagedUnit> e : units.entrySet())
            unitHealth.put(e.getKey(), e.getValue().effectiveHealth());
        Map<UUID, Integer> playerHealth = new LinkedHashMap<>();
        for (Map.Entry<UUID, StagedPlayer> e : players.entrySet())
            playerHealth.put(e.getKey(), e.getValue().health);
        return new Result(packets, lifelinkGains, drainHeals,
                new ArrayList<>(lethalUnits), new ArrayList<>(lethalPlayers),
                unitHealth, playerHealth);
    }
}
