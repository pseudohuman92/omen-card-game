package com.visitor.game.events;

import com.visitor.card.properties.Damagable.TransformCombatSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Isolated arithmetic for the existing restricted, noncombat, nonlethal packet path. */
public final class StagedNonlethalDamagePlan {
    private static final class Target {
        int health, temporaryHealth, shield, temporaryShield;
        final int continuousHealth;
        Target(TransformCombatSnapshot snapshot, int continuousHealth) {
            health=snapshot.health();
            temporaryHealth=snapshot.temporaryHealth();
            shield=snapshot.shield();
            temporaryShield=snapshot.temporaryShield();
            this.continuousHealth=continuousHealth;
        }
        int effectiveHealth() { return health+temporaryHealth+continuousHealth; }
        int effectiveShield() { return shield+temporaryShield; }
    }

    public static final class Packet {
        public final UUID targetId;
        public final int requested, absorbed, dealt, healthAfter;
        private Packet(UUID targetId,int requested,int absorbed,int dealt,int healthAfter) {
            this.targetId=targetId;
            this.requested=requested;
            this.absorbed=absorbed;
            this.dealt=dealt;
            this.healthAfter=healthAfter;
        }
    }

    private final Map<UUID,Target> targets=new LinkedHashMap<>();
    private final List<Packet> packets=new ArrayList<>();
    private boolean invalidated, sealed;

    public StagedNonlethalDamagePlan(Map<UUID,TransformCombatSnapshot> snapshots,
            Map<UUID,Integer> continuousHealth) {
        Objects.requireNonNull(snapshots,"snapshots");
        Objects.requireNonNull(continuousHealth,"continuousHealth");
        for(Map.Entry<UUID,TransformCombatSnapshot> entry:snapshots.entrySet()) {
            UUID id=Objects.requireNonNull(entry.getKey(),"target");
            Integer bonus=Objects.requireNonNull(continuousHealth.get(id),"continuous Health");
            targets.put(id,new Target(Objects.requireNonNull(entry.getValue(),"combat snapshot"),bonus));
        }
    }

    public void damage(UUID targetId,int amount) {
        if(sealed || invalidated)throw new IllegalStateException("Damage plan closed");
        try {
            Target target=targets.get(targetId);
            if(target==null || amount<=0 || target.effectiveHealth()<=0)
                throw new IllegalArgumentException("Invalid damage packet");
            int before=target.effectiveHealth();
            int absorbed=Math.min(amount,target.effectiveShield());
            int temporaryAbsorbed=Math.min(absorbed,target.temporaryShield);
            target.temporaryShield-=temporaryAbsorbed;
            target.shield-=absorbed-temporaryAbsorbed;
            int remaining=amount-absorbed;
            int temporaryLoss=Math.min(remaining,target.temporaryHealth);
            target.temporaryHealth-=temporaryLoss;
            int permanentLoss=Math.min(remaining-temporaryLoss,
                    Math.max(0,target.health+target.continuousHealth));
            target.health-=permanentLoss;
            int after=target.effectiveHealth();
            if(after<=0)throw new IllegalArgumentException("Potentially lethal damage packet");
            packets.add(new Packet(targetId,amount,absorbed,before-after,after));
        } catch(RuntimeException | Error failure) {
            invalidated=true;
            throw failure;
        }
    }

    public List<Packet> seal() {
        if(invalidated)throw new IllegalStateException("Damage plan invalidated by failed child");
        sealed=true;
        return Collections.unmodifiableList(new ArrayList<>(packets));
    }
}
