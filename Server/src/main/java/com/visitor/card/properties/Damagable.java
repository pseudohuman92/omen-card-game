package com.visitor.card.properties;

import com.visitor.card.Card;
import com.visitor.game.events.EventCause;
import com.visitor.game.events.EventId;
import com.visitor.game.events.SourceSnapshot;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.card.containers.Damage;
import com.visitor.protocol.Types;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.visitor.card.Card.Keyword.*;

/**
 * Mutable combat stats and state for a unit or player. Printed stats establish
 * the baseline; permanent, turn-only, and continuous bonuses are tracked
 * separately so zone changes and turn cleanup can reset the right layers.
 */
public class Damagable {

    private final Card card;
    private final Game game;

    private UUID playerId;

    private int attack;
    private int printedAttack;
    private int printedHealth;
    private int printedShield;
    private int turnlyAttack;
    private int health;
    private int turnlyHealth;
    private int maxHealth;
    private int shield;
    private int maxShield;
    private int turnlyShield;
    private int persistentAttackBonus;
    private int persistentHealthBonus;
    private boolean lockNextControllerTurn;
    private boolean lockedThisControllerTurn;

    private boolean deploying;
    private boolean attackedThisTurn;
    private boolean receivedDeadlyCombatDamage;
    private UUID lastCombatDamageSource;
    private UUID blockedAttacker;
    private UUID blockedBy;
    private UUID attackTarget;

    private final Arraylist<Supplier<Boolean>> canAttackAdditional;
    private final Arraylist<Predicate<Card>> canBlockAdditional;
;

    public Damagable(Game game, Card card, int attack, int health, int shield) {
        this.card = card;
        this.game = game;
        this.attack = attack;
        this.printedAttack = attack;
        this.printedHealth = health;
        this.printedShield = shield;
        this.health = health;
        this.shield = shield;
        this.maxShield = shield;
        this.maxHealth = health;
        this.playerId = null;
        canAttackAdditional = new Arraylist<>();
        canBlockAdditional = new Arraylist<>();
    }


    public void loseMaxHealth(int i) {
        if (i <= 0) return;
        maxHealth = Math.max(maxHealth - i, 0);
    }


    public Damagable(Game game, Card card, int health) {
        this(game, card, -1, health, 0);
        canAttackAdditional.add(() -> false);
        canBlockAdditional.add(u -> false);
    }


    public final boolean canAttack() {
        boolean b =  game.canAttack(card.controller) &&
                !card.isDepleted() &&
                !lockedThisControllerTurn &&
                (!deploying || hasCombatAbility(Blitz)) &&
                !hasCombatAbility(Defender) &&
                card.zone == Base.Zone.Play;
        for (Supplier<Boolean> s : canAttackAdditional){
            b = b && s.get();
        }
        return b;
    }

    public final boolean canBlock() {
        return game.canBlock(card.controller) && !card.isDepleted() && !lockedThisControllerTurn && card.getZone() == Base.Zone.Play;
    }

    public final boolean canBlock(Card unit) {
        // Evasive attackers require an evasive or reach blocker; other restrictions
        // supplied by cards are applied after the common combat restrictions.
        boolean b = !card.isDepleted() && !lockedThisControllerTurn &&
                !unit.hasCombatAbility(Unblockable) &&
                (!unit.hasCombatAbility(Evasive) || hasCombatAbility(Evasive) || hasCombatAbility(Reach));
        for (Predicate<Card> p : canBlockAdditional){
            b = b && p.test(unit);
        }
        return b;
    }

    public final void unsetAttacking() {
        attackTarget = null;
        blockedBy = null;
        receivedDeadlyCombatDamage = false;
    }

    public final void setBlocking(UUID unit) {
        card.deplete();
        blockedAttacker = unit;
    }

    public final void unsetBlocking() {
        if (card != null && blockedAttacker != null && card.zone == Base.Zone.Play && getHealth() > 0
                && !receivedDeadlyCombatDamage)
            game.publishFact(new TypedFacts.BlockerCombatSurvived(
                    EventId.fresh(), new EventCause(EventCause.Kind.COMBAT, card.getId(), null),
                    game.liveEventCoordinator().nextFactSequence(), card.getId(), card.controller));
        blockedAttacker = null;
        receivedDeadlyCombatDamage = false;
    }

    public final void addBlocker(UUID blocker) {
        blockedBy = blocker;
    }

    public final void newTurn() {
        lockedThisControllerTurn = lockNextControllerTurn;
        lockNextControllerTurn = false;
        if (hasCombatAbility(Decay)) {
            loseMaxHealth(1);
            loseHealth(1);
            loseAttack(1);
        }
        deploying = false;
    }

    public void markAttackedThisTurn() { attackedThisTurn = true; }
    public boolean attackedThisTurn() { return attackedThisTurn; }
    public void clearAttackHistory() { attackedThisTurn = false; }

    public final void dealAttackDamage() {
        if (card.zone != Base.Zone.Play || getHealth() <= 0) return;
        UUID id = card.getId();
        if (blockedBy == null) {
            game.dealDamage(id, attackTarget, new Damage(getAttack(), false, true));
        } else {
            Card blocker = game.getCard(blockedBy);
            if (blocker != null && blocker.zone == Base.Zone.Play
                    && !blocker.controller.equals(card.controller)
                    && game.isDeclaredBlocker(blockedBy)) {
                game.dealDamage(id, blockedBy, new Damage(getAttack(), false, true));
            } else if (hasCombatAbility(Trample)) {
                game.dealDamage(id, attackTarget, new Damage(getAttack(), false, true));
            }
        }
    }

    public final void dealBlockDamage() {
        if (card.zone != Base.Zone.Play || getHealth() <= 0) return;
        UUID id = card.getId();
        Card attacker = game.getCard(blockedAttacker);
        if (blockedAttacker != null && attacker != null && attacker.zone == Base.Zone.Play
                && !attacker.controller.equals(card.controller)
                && game.isDeclaredAttacker(blockedAttacker))
            game.dealDamage(id, blockedAttacker, new Damage(getAttack(), false, true));
    }

    public final void receiveDamage(Damage damage, Card source) {
        // Shield absorbs damage first. A fully absorbed hit has no damage event,
        // so damage-dealt and damage-survived triggers do not see that hit.
        int absorbed = Math.min(Math.max(damage.amount, 0), getShield());
        boolean shieldedBefore = getShield() > 0;
        removeShield(absorbed, false);
        if (card != null && card.zone == Base.Zone.Play && absorbed > 0) {
            if (card.hasType(Card.CardType.Unit)) {
                game.recordShieldAbsorbed(card.controller);
            }
            game.publishFact(new TypedFacts.ShieldDamageAbsorbed(
                    EventId.fresh(), new EventCause(damage.combat ? EventCause.Kind.COMBAT : EventCause.Kind.ACTION,
                            source == null ? null : source.getId(), null),
                    game.liveEventCoordinator().nextFactSequence(), card.getId(), card.controller, absorbed));
        }
        int damageAmount = damage.amount - absorbed;

        if (damageAmount <= 0) {
            if (card != null && damage.mayKill && card.zone == Base.Zone.Play && getHealth() <= 0)
                game.destroy(card.getId());
            return;
        }

        int dealtDamageAmount = Math.min(damageAmount, Math.max(0, getHealth()));
        if (playerId != null && dealtDamageAmount > 0) game.recordPlayerHealthLoss(playerId);

        if (card != null && damage.combat && source != null && source.isAttacking() &&
                source.hasCombatAbility(Trample) &&
                damageAmount > getHealth()) {

            int leftoverDamage = damageAmount - getHealth();
            this.turnlyHealth = 0;
            this.health = card != null ? -card.getContinuousHealthBonus() : 0;
            // A failed descendant must reach the authoritative parent transaction.
            // Never swallow recursive Trample failures and commit partial damage.
            game.dealDamage(source.getId(), card.controller, new Damage(leftoverDamage));
        } else { //Normal damage
            if (turnlyHealth >= damageAmount) {
                turnlyHealth -= damageAmount;
            } else {
                damageAmount -= turnlyHealth;
                turnlyHealth = 0;
                int bonus = card != null ? card.getContinuousHealthBonus() : 0;
                this.health -= Math.min(damageAmount, Math.max(0, this.health + bonus));
            }
        }

        if (source != null && source.hasCombatAbility(Lifelink)) {
            game.gainHealth(source.controller, dealtDamageAmount);
        }
        if (source != null && source.hasCombatAbility(Drain)) {
            game.heal(source.getId(), dealtDamageAmount);
        }



        if (damage.combat && source != null && source.hasCombatAbility(Deadly) && dealtDamageAmount > 0) {
            receivedDeadlyCombatDamage = true;
        }
        if (dealtDamageAmount > 0) {
            lastCombatDamageSource = damage.combat && source != null ? source.getId() : null;
        }
        if (card != null && damage.mayKill
                && (getHealth() <= 0 || (dealtDamageAmount > 0 && damage.combat
                && source != null && source.hasCombatAbility(Deadly)))) {
            if (!damage.combat && dealtDamageAmount > 0 && source != null
                    && source.hasType(Card.CardType.Spell) && card.hasType(Card.CardType.Unit))
                game.publishFact(new TypedFacts.ActionUnitKilled(
                        EventId.fresh(), new EventCause(EventCause.Kind.ACTION, source.getId(), null),
                        game.liveEventCoordinator().nextFactSequence(),
                        source.getId(), source.controller, card.getId(), card.controller));
            if (damage.combat) game.destroyFromCombat(card.getId());
            else game.destroy(card.getId());
        }

        if (card != null && card.zone == Base.Zone.Play && dealtDamageAmount > 0 && getHealth() > 0)
            game.publishFact(new TypedFacts.HealthDamageSurvived(
                    EventId.fresh(), new EventCause(damage.combat ? EventCause.Kind.COMBAT : EventCause.Kind.ACTION,
                            source == null ? null : source.getId(), null),
                    game.liveEventCoordinator().nextFactSequence(), card.getId(), card.controller, dealtDamageAmount));
        if (dealtDamageAmount > 0) {
            SourceSnapshot sourceSnap = source == null ? null
                    : new SourceSnapshot(source.getId(), source.controller, source.zone.name(), source.getBattlefieldGeneration());
            game.publishFact(new TypedFacts.DamageDealt(
                    EventId.fresh(),
                    new EventCause(damage.combat ? EventCause.Kind.COMBAT : EventCause.Kind.ACTION,
                            source == null ? null : source.getId(), null),
                    game.liveEventCoordinator().nextFactSequence(),
                    playerId != null ? playerId : card.getId(),
                    dealtDamageAmount, damage.combat, damage.mayKill, shieldedBefore,
                    sourceSnap,
                    card == null ? playerId : card.controller,
                    card != null && card.hasType(Card.CardType.Unit)));
        }
    }

    public final void clearTurnly() {
        turnlyAttack = 0;
        turnlyHealth = 0;
        turnlyShield = 0;
        if (card != null) card.clearTurnlyKeywords();
    }

    public final void clearCombatTargetData() {
        attackTarget = null;
        blockedAttacker = null;
        blockedBy = null;
        receivedDeadlyCombatDamage = false;
        lastCombatDamageSource = null;
    }

    public final void clear() {
        clearTurnly();
        clearCombatTargetData();
        clearAttackHistory();
        deploying = false;
        lockNextControllerTurn = false;
        lockedThisControllerTurn = false;
    }

    /** A return to play starts a fresh battlefield instance without changing death-event data. */
    public void resetForBattlefieldEntry() {
        attack = printedAttack + persistentAttackBonus;
        health = printedHealth + persistentHealthBonus;
        maxHealth = printedHealth + persistentHealthBonus;
        shield = printedShield;
        maxShield = printedShield;
    }

    /** Refresh permanent Shield only at the start of this controller's turn. */
    public final void replenishPermanentShield() {
        if (card == null || card.zone == Base.Zone.Play) shield = maxShield;
    }

    public final void endTurn() {
        // End-turn cleanup expires temporary combat modifiers without replenishing Shield.
        clearTurnly();
        if (card != null && game.isTurnPlayer(card.controller)) lockedThisControllerTurn = false;
        clearCombatTargetData();
        clearAttackHistory();
    }

    public Types.Combat.Builder toCombatMessage() {
        return Types.Combat.newBuilder()
                .setAttack(getAttack())
                .setAttackTarget(attackTarget != null ? attackTarget.toString() : "")
                .setBlockedAttacker(blockedAttacker != null ? blockedAttacker.toString() : "")
                .setDeploying(!hasCombatAbility(Blitz) && deploying)
                .setHealth(getHealth())
                .setShield(getShield())
                .addAllCombatAbilities(card.getCombatKeywords().transformToStringList())
                .addAllPossibleBlockTargets(new Arraylist<String>((List<String>) game.getPossibleBlockTargets(this::canBlock).transform(c -> c.getId().toString())));
    }

    public final boolean hasCombatAbility(Card.Keyword keyword) {
        return card.hasKeyword(keyword);
    }

    /** Attack without turn-only or continuous bonuses, for printed Transform thresholds. */
    public int getNonTemporaryAttack() { return Math.max(0, attack + persistentAttackBonus); }

    public int getAttack() {
        return Math.max(0, attack + turnlyAttack + (card != null ? card.getContinuousAttackBonus() : 0));
    }

    /**
     * Change the printed combat baseline in place without refreshing the unit.
     * Preserve lasting and temporary modifiers, marked damage, spent shields,
     * combat assignment and deployment state. The caller must perform lethal
     * checks at the approved safe Transform checkpoint.
     */
    public void applyTransformedPrintedStats(int nextAttack, int nextHealth, int nextShield) {
        if (playerId != null || card == null)
            throw new IllegalStateException("Only card combat stats can transform");
        if (nextAttack < 0 || nextHealth <= 0 || nextShield < 0)
            throw new IllegalArgumentException("Invalid transformed combat stats");
        int attackDelta = Math.subtractExact(nextAttack, printedAttack);
        int healthDelta = Math.subtractExact(nextHealth, printedHealth);
        int spentShields = Math.max(0, Math.subtractExact(maxShield, shield));
        // Validate the entire replacement before changing any live combat state.
        int updatedAttack = Math.addExact(attack, attackDelta);
        int updatedHealth = Math.addExact(health, healthDelta);
        int updatedMaxHealth = Math.addExact(maxHealth, healthDelta);
        int updatedMaxShield = Math.max(0,
                Math.addExact(Math.subtractExact(maxShield, printedShield), nextShield));
        int updatedShield = updatedMaxShield <= spentShields ? 0
                : Math.subtractExact(updatedMaxShield, spentShields);
        attack = updatedAttack;
        health = updatedHealth;
        maxHealth = updatedMaxHealth;
        maxShield = updatedMaxShield;
        shield = updatedShield;
        printedAttack = nextAttack;
        printedHealth = nextHealth;
        printedShield = nextShield;
    }

    /** Copy combat state to a replacement object using its installed printed baseline. */
    public void inheritTransformStateFrom(Damagable source) {
        if (source == null || card == null || source.card == null)
            throw new IllegalArgumentException("Invalid Transform combat source");
        int nextAttack = printedAttack;
        int nextHealth = printedHealth;
        int nextShield = printedShield;
        int attackDelta = Math.subtractExact(nextAttack, source.printedAttack);
        int healthDelta = Math.subtractExact(nextHealth, source.printedHealth);
        int spentShields = Math.max(0, Math.subtractExact(source.maxShield, source.shield));
        int nextMaxShield = Math.max(0, Math.addExact(
                Math.subtractExact(source.maxShield, source.printedShield), nextShield));
        attack = Math.addExact(source.attack, attackDelta);
        health = Math.addExact(source.health, healthDelta);
        maxHealth = Math.addExact(source.maxHealth, healthDelta);
        maxShield = nextMaxShield;
        shield = nextMaxShield <= spentShields ? 0 : nextMaxShield - spentShields;
        turnlyAttack = source.turnlyAttack;
        turnlyHealth = source.turnlyHealth;
        turnlyShield = source.turnlyShield;
        persistentAttackBonus = source.persistentAttackBonus;
        persistentHealthBonus = source.persistentHealthBonus;
        lockNextControllerTurn = source.lockNextControllerTurn;
        lockedThisControllerTurn = source.lockedThisControllerTurn;
        deploying = source.deploying;
        attackedThisTurn = source.attackedThisTurn;
        receivedDeadlyCombatDamage = source.receivedDeadlyCombatDamage;
        lastCombatDamageSource = source.lastCombatDamageSource;
        blockedAttacker = source.blockedAttacker;
        blockedBy = source.blockedBy;
        attackTarget = source.attackTarget;
    }

    /** Immutable combat snapshot used to assert Transform preserves runtime state. */
    public TransformCombatSnapshot transformCombatSnapshot() {
        return new TransformCombatSnapshot(
                printedAttack, printedHealth, printedShield,
                attack, health, shield, maxHealth, maxShield,
                turnlyAttack, turnlyHealth, turnlyShield,
                persistentAttackBonus, persistentHealthBonus,
                deploying, attackedThisTurn, blockedAttacker, blockedBy, attackTarget,
                lockNextControllerTurn, lockedThisControllerTurn, receivedDeadlyCombatDamage, lastCombatDamageSource);
    }

    /** Java 9 compatible immutable snapshot. */
    public static final class TransformCombatSnapshot {
        private final int printedAttack;
        private final int printedHealth;
        private final int printedShield;
        private final int attack;
        private final int health;
        private final int shield;
        private final int maxHealth;
        private final int maxShield;
        private final int temporaryAttack;
        private final int temporaryHealth;
        private final int temporaryShield;
        private final int persistentAttackBonus;
        private final int persistentHealthBonus;
        private final boolean deploying;
        private final boolean attackedThisTurn;
        private final UUID blockedAttacker;
        private final UUID blockedBy;
        private final UUID attackTarget;
        private final boolean lockNextControllerTurn;
        private final boolean lockedThisControllerTurn;
        private final boolean receivedDeadlyCombatDamage;
        private final UUID lastCombatDamageSource;

        public TransformCombatSnapshot(int printedAttack, int printedHealth, int printedShield, int attack, int health, int shield, int maxHealth, int maxShield, int temporaryAttack, int temporaryHealth, int temporaryShield, int persistentAttackBonus, int persistentHealthBonus, boolean deploying, boolean attackedThisTurn, UUID blockedAttacker, UUID blockedBy, UUID attackTarget, boolean lockNextControllerTurn, boolean lockedThisControllerTurn, boolean receivedDeadlyCombatDamage, UUID lastCombatDamageSource) {
            this.printedAttack = printedAttack;
            this.printedHealth = printedHealth;
            this.printedShield = printedShield;
            this.attack = attack;
            this.health = health;
            this.shield = shield;
            this.maxHealth = maxHealth;
            this.maxShield = maxShield;
            this.temporaryAttack = temporaryAttack;
            this.temporaryHealth = temporaryHealth;
            this.temporaryShield = temporaryShield;
            this.persistentAttackBonus = persistentAttackBonus;
            this.persistentHealthBonus = persistentHealthBonus;
            this.deploying = deploying;
            this.attackedThisTurn = attackedThisTurn;
            this.blockedAttacker = blockedAttacker;
            this.blockedBy = blockedBy;
            this.attackTarget = attackTarget;
            this.lockNextControllerTurn = lockNextControllerTurn;
            this.lockedThisControllerTurn = lockedThisControllerTurn;
            this.receivedDeadlyCombatDamage = receivedDeadlyCombatDamage;
            this.lastCombatDamageSource = lastCombatDamageSource;
        }
        public int printedAttack() { return printedAttack; }
        public int printedHealth() { return printedHealth; }
        public int printedShield() { return printedShield; }
        public int attack() { return attack; }
        public int health() { return health; }
        public int shield() { return shield; }
        public int maxHealth() { return maxHealth; }
        public int maxShield() { return maxShield; }
        public int temporaryAttack() { return temporaryAttack; }
        public int temporaryHealth() { return temporaryHealth; }
        public int temporaryShield() { return temporaryShield; }
        public int persistentAttackBonus() { return persistentAttackBonus; }
        public int persistentHealthBonus() { return persistentHealthBonus; }
        public boolean deploying() { return deploying; }
        public boolean attackedThisTurn() { return attackedThisTurn; }
        public UUID blockedAttacker() { return blockedAttacker; }
        public UUID blockedBy() { return blockedBy; }
        public UUID attackTarget() { return attackTarget; }
        public boolean lockNextControllerTurn() { return lockNextControllerTurn; }
        public boolean lockedThisControllerTurn() { return lockedThisControllerTurn; }
        public boolean receivedDeadlyCombatDamage() { return receivedDeadlyCombatDamage; }
        public UUID lastCombatDamageSource() { return lastCombatDamageSource; }
    }

    public int getPrintedAttack() { return printedAttack; }
    public int getPrintedHealth() { return printedHealth; }
    public int getPrintedShield() { return printedShield; }

    /** Restore every mutable combat field after a pre-event Transform stage aborts. */
    public void restoreTransformCombatSnapshot(TransformCombatSnapshot state) {
        if (state == null) throw new IllegalArgumentException("Missing combat snapshot");
        printedAttack = state.printedAttack(); printedHealth = state.printedHealth(); printedShield = state.printedShield();
        attack = state.attack(); health = state.health(); shield = state.shield();
        maxHealth = state.maxHealth(); maxShield = state.maxShield();
        turnlyAttack = state.temporaryAttack(); turnlyHealth = state.temporaryHealth(); turnlyShield = state.temporaryShield();
        persistentAttackBonus = state.persistentAttackBonus(); persistentHealthBonus = state.persistentHealthBonus();
        deploying = state.deploying(); attackedThisTurn = state.attackedThisTurn();
        blockedAttacker = state.blockedAttacker(); blockedBy = state.blockedBy(); attackTarget = state.attackTarget();
        lockNextControllerTurn = state.lockNextControllerTurn(); lockedThisControllerTurn = state.lockedThisControllerTurn();
        receivedDeadlyCombatDamage = state.receivedDeadlyCombatDamage(); lastCombatDamageSource = state.lastCombatDamageSource();
    }
    public UUID getLastCombatDamageSource() { return lastCombatDamageSource; }

    public int getShield() {
        return shield + turnlyShield;
    }

    public int getHealth() {
        return health + turnlyHealth + (card != null ? card.getContinuousHealthBonus() : 0);
    }


    public final void heal(int health) {
        if (health <= 0) return;
        if (this.health < maxHealth) {
            this.health = Math.min(maxHealth, this.health + health);
        }
    }

    public final void restoreHealthToMax() {
        health = maxHealth;
    }

    //Do not use to lose health (e.g. negative input)
    //Also raises the max health
    public final void addAttackAndHealth(int attack, int health, boolean turnly) {
        if (turnly) {
            if (attack > 0)
                this.turnlyAttack += attack;

            if (health > 0) {
                this.turnlyHealth += health;
            }
        } else {
            if (attack > 0)
                this.attack += attack;

            if (health > 0) {
                this.health += health;
                this.maxHealth += health;
            }
        }
    }

    /** A modifier that survives leaving play and is reapplied on the next battlefield entry. */
    public void addPersistentAttackAndHealth(int attack, int health) {
        persistentAttackBonus += attack;
        persistentHealthBonus += health;
        this.attack += attack;
        this.health += health;
        this.maxHealth += health;
    }

    public void reduceAttackUntilEndOfTurn(int amount) { turnlyAttack -= Math.max(0, amount); }
    public void lockDuringNextControllerTurn() { lockNextControllerTurn = true; }

    public boolean canDieFromBlock() {
        return getHealth() == 0 || receivedDeadlyCombatDamage;
    }

    public boolean canDieFromAttack() {
        return getHealth() == 0 || receivedDeadlyCombatDamage;
    }

    public boolean isAttacking() {
        return attackTarget != null;
    }

    public final void setAttacking(UUID target) {
        if (!hasCombatAbility(Vigilance))
            card.deplete();
        attackTarget = target;
    }

    public void setDeploying() {
        deploying = true;
    }

    public void loseHealth(int amount) {
        if (amount <= 0) return;
        if (playerId != null && getHealth() > 0) game.recordPlayerHealthLoss(playerId);
        if (turnlyHealth >= amount) {
            turnlyHealth -= amount;
        } else {
            amount -= turnlyHealth;
            turnlyHealth = 0;
            int bonus = card != null ? card.getContinuousHealthBonus() : 0;
            this.health -= Math.min(amount, Math.max(0, this.health + bonus));
            if (getHealth() <= 0 && card != null) {
                game.destroy(card.getId());
            }
        }
    }

    public void setAttack(int i) {
        attack = i;
    }

    //Also sets the max health
    public void setHealth(int i) {
        health = i;
        maxHealth = i;
    }

    public boolean isDeploying() {
        return deploying;
    }

    public void addShield(int i, boolean turnly) {
        if (i <= 0) return;
        if (turnly) {
            turnlyShield += i;
        } else {
            shield += i;
            maxShield += i;
            if (card != null && card.zone == Base.Zone.None) printedShield += i;
        }
    }



    public void loseAttack(int i) {
        if (i <= 0) return;
        attack = Math.max(attack - i, 0);
    }

    public int drain(int amount) {
        if (amount <= 0) return 0;
        int drained = Math.min(turnlyHealth, amount);
        turnlyHealth -= drained;
        int remaining = amount - drained;
        if (remaining > 0) {
            int bonus = card != null ? card.getContinuousHealthBonus() : 0;
            int fromHealth = Math.min(Math.max(0, health + bonus), remaining);
            drained += fromHealth;
            health -= fromHealth;
            if (getHealth() <= 0 && card != null) {
                game.destroy(card.getId());
            }
        }
        return drained;
    }

    public int getMaxHealth() {
        return maxHealth + (card != null ? card.getContinuousHealthBonus() : 0);
    }

    public void removeShield(int shieldAmount) {
        removeShield(shieldAmount, true);
    }

    private void removeShield(int shieldAmount, boolean checkLethal) {
        if (shieldAmount <= 0) return;
        if (turnlyShield >= shieldAmount){
            turnlyShield -= shieldAmount;
        } else {
            shieldAmount -= turnlyShield;
            turnlyShield = 0;
            shield = Math.max(shield - shieldAmount, 0);
        }
        if (checkLethal && card != null && card.zone == Base.Zone.Play && getHealth() <= 0)
            game.destroy(card.getId());
    }

    public void setPlayerId(UUID id) {
        playerId = id;
    }

}
