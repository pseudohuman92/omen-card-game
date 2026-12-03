package com.visitor.card.containers;

public class Damage {
    public int amount;
    public boolean mayKill;
    public boolean combat;
    /** Whether the target had positive shield before this hit reached its health. */
    public boolean shieldedBefore;

    public Damage(int amount, boolean mayKill, boolean combat) {
        this.amount = amount;
        this.mayKill = mayKill;
        this.combat = combat;
    }

    public Damage(int amount) {
        this(amount, true, false);
    }

    public Damage withShieldedBefore(boolean shieldedBefore) {
        this.shieldedBefore = shieldedBefore;
        return this;
    }

}
