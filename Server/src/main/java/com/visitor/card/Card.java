package com.visitor.card;

import com.visitor.card.properties.*;
import com.visitor.game.Transforming;
import com.visitor.game.Player;
import com.visitor.game.events.EventCause;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.EventId;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.card.containers.Damage;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.protocol.Types;
import com.visitor.game.parts.Base;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types.CounterGroup;
import com.visitor.protocol.Types.Knowledge;
import com.visitor.protocol.Types.KnowledgeGroup;
import com.visitor.protocol.Types.KeywordP;

import java.util.UUID;
import java.util.EnumSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.visitor.game.parts.Base.Zone.*;
import static java.util.UUID.randomUUID;

/**
 * Runtime identity and shared state of one physical card. Optional property objects own
 * playing, studying, combat, activation, attachment, and triggered behavior; this class
 * coordinates their lifecycle and exposes one card to the rest of the rules engine.
 * A fresh copy receives a new UUID, while zone moves keep the same UUID.
 */
public abstract class Card implements Targetable {

    protected final Game game;
    private UUID id;
    public String name;
    public String text;
    public String flavorText;
    public Arraylist<CardType> types;
    public Arraylist<CardSubtype> subtypes;
    public CounterMap<Knowledge> knowledge;
    private final EnumSet<Keyword> keywords;
    private final EnumSet<Keyword> turnlyKeywords;
    private final EnumSet<Keyword> intrinsicKeywords = EnumSet.noneOf(Keyword.class);
    private final EnumSet<Keyword> turnlyIntrinsicKeywords = EnumSet.noneOf(Keyword.class);
    private final CounterMap<Keyword> numberedKeywords;
    private final CounterMap<Keyword> intrinsicNumberedKeywords = new CounterMap<>();
    private final CounterMap<Keyword> turnlyNumberedKeywords;
    private boolean adaptedThisTurn;
    private Transforming transforming;
    private String artVariantId = "";
    private Types.FoilStyle foilStyle = Types.FoilStyle.STANDARD;
    private boolean textless = false;
    private boolean parallaxEnabled = false;

    /** Canonical set-qualified catalog identifier (e.g. {@code base.AlchemicalCataclysm}). */
    public final String getCanonicalCardId() {
        String pkg = getClass().getPackageName();
        String set = pkg.substring(pkg.lastIndexOf('.') + 1);
        return set + "." + getClass().getSimpleName();
    }

    public final String getArtVariantId() {
        return artVariantId == null ? "" : artVariantId;
    }

    public final Types.FoilStyle getFoilStyle() {
        return foilStyle == null ? Types.FoilStyle.STANDARD : foilStyle;
    }

    public final boolean isTextless() {
        return textless;
    }

    public final boolean isParallaxEnabled() {
        return parallaxEnabled;
    }

    /**
     * Apply a cosmetic art variant and foil treatment to this card instance.
     * Unknown or invalid values gracefully fall back to standard presentation.
     */
    public final void setCosmeticVariant(String rawArtVariantId, Types.FoilStyle rawFoilStyle) {
        setCosmeticVariant(rawArtVariantId, rawFoilStyle, false, false);
    }

    /**
     * Apply a cosmetic art variant, foil treatment, textless frame, and 3D parallax depth
     * to this card instance. Unknown or invalid values gracefully fall back to standard presentation.
     */
    public final void setCosmeticVariant(String rawArtVariantId,
                                         Types.FoilStyle rawFoilStyle,
                                         boolean rawTextless,
                                         boolean rawParallaxEnabled) {
        CardVariantRegistry.CardVariantSpec normalized = CardVariantRegistry.normalizeForCard(
                getCanonicalCardId(), rawArtVariantId, rawFoilStyle, rawTextless, rawParallaxEnabled,
                null, java.util.Collections.emptySet());
        this.artVariantId = normalized.artVariantId;
        this.foilStyle = normalized.foilStyle;
        this.textless = normalized.textless;
        this.parallaxEnabled = normalized.parallaxEnabled;
    }

    public final void setCosmeticVariant(CardVariantRegistry.CardVariantSpec spec) {
        if (spec == null) {
            this.artVariantId = "";
            this.foilStyle = Types.FoilStyle.STANDARD;
            this.textless = false;
            this.parallaxEnabled = false;
            return;
        }
        setCosmeticVariant(spec.artVariantId, spec.foilStyle, spec.textless, spec.parallaxEnabled);
    }

    /** Progress and form references are shared by the source and replacement objects. */
    public final com.visitor.game.TransformProgress getTransformProgress() { return transforming.progress(); }
    public final Transforming getTransforming() { return transforming; }

    /** Source-owned construction of the concrete Transform destination. */
    public Card createTransformDestination() {
        throw new IllegalStateException("No concrete Transform destination for " + getClass().getName());
    }

    public UUID controller;
    public Game.Zone zone;
    /** Increments whenever this physical card leaves Play; distinguishes re-entry from its old presence. */
    private long battlefieldGeneration;

    public final long getBattlefieldGeneration() { return battlefieldGeneration; }

    /** Submit a provisional win tied to this exact battlefield presence. */
    public final void claimBattlefieldVictory(java.util.function.BooleanSupplier condition) {
        long claimedGeneration = battlefieldGeneration;
        UUID claimedController = controller;
        game.claimAlternateVictory(claimedController, () -> zone == Base.Zone.Play
                && battlefieldGeneration == claimedGeneration
                && claimedController.equals(controller)
                && !isLockedDown()
                && condition.getAsBoolean());
    }

    private final java.util.List<com.visitor.card.dsl.Auras.ContinuousAura> continuousAuras = new java.util.ArrayList<>();
    private final java.util.List<Runnable> leavePlayHooks = new java.util.ArrayList<>();

    public final void addContinuousAura(com.visitor.card.dsl.Auras.ContinuousAura aura) {
        if (aura != null) continuousAuras.add(aura);
    }

    public final void addLeavePlayHook(Runnable hook) {
        if (hook != null) leavePlayHooks.add(hook);
    }

    public final Playable getPlayable() { return playable; }
    public final Activatable getActivatable() { return activatable; }

    protected boolean depleted;
    protected CounterMap<String> counters;
    public Arraylist<UUID> attachments;
    private boolean impulsePurgeAtEndOfTurn;
    private int temporaryCostTax;
    private int costTaxRemainingControllerTurns;

    public final boolean isLockedDown() {
        return hasCounters("lockdown", 1);
    }

    public final int getCounterCount(String name) {
        return name == null ? 0 : counters.getOrDefault(name, 0);
    }

    public final void markImpulseUntilEndOfTurn() {
        impulsePurgeAtEndOfTurn = true;
    }

    public final boolean isImpulseCard() {
        return impulsePurgeAtEndOfTurn;
    }

    public final void clearImpulseFlag() {
        impulsePurgeAtEndOfTurn = false;
    }

    public final void applyCostTax(int amount, int controllerTurnEnds) {
        if (amount <= 0 || controllerTurnEnds <= 0) return;
        temporaryCostTax += amount;
        costTaxRemainingControllerTurns = Math.max(costTaxRemainingControllerTurns, controllerTurnEnds);
    }

    public final int getCostTax() {
        return temporaryCostTax;
    }

    public final void clearCostTax() {
        temporaryCostTax = 0;
        costTaxRemainingControllerTurns = 0;
    }

    public final void onControllerTurnEnd() {
        if (zone == Play && hasCounters("lockdown", 1)) {
            removeCounters("lockdown", 1);
        }
        if (costTaxRemainingControllerTurns > 0) {
            costTaxRemainingControllerTurns--;
            if (costTaxRemainingControllerTurns <= 0) {
                temporaryCostTax = 0;
            }
        }
    }

    protected Activatable activatable;
    protected boolean supportsEventObservers;
    private final java.util.List<TypedObserver<?>> intrinsicObservers = new java.util.ArrayList<>();
    private final java.util.List<TypedObserver<?>> externallyGrantedObservers = new java.util.ArrayList<>();
    private final java.util.List<TypedObserver<?>> untilTurnEndObservers = new java.util.ArrayList<>();
    public Damagable damagable;
    protected Playable playable;
    protected Studiable studiable;
    protected Attachable attachable;

    public Card(Game game, String name,
                CounterMap<Knowledge> knowledge,
                CardType type, String text, UUID controller) {
        this.game = game;
        id = game != null ? game.nextUuid() : randomUUID();
        transforming = new Transforming(this);
        counters = new CounterMap<>();
        keywords = EnumSet.noneOf(Keyword.class);
        turnlyKeywords = EnumSet.noneOf(Keyword.class);
        numberedKeywords = new CounterMap<>();
        turnlyNumberedKeywords = new CounterMap<>();
        types = new Arraylist<>(type);
        subtypes = new Arraylist<>();
        attachments = new Arraylist<>();
        zone = None;

        this.name = name;
        if (knowledge != null)
            this.knowledge = knowledge;
        else
            this.knowledge = new CounterMap<>();
        this.text = text;
        this.flavorText = CardFlavorCatalog.forCard(this);
        if (text.contains("Harvest:")) intrinsicKeywords.add(Keyword.Harvest);
        if (com.visitor.game.TransformCatalog.destinationFor("base." + getClass().getSimpleName()) != null)
            intrinsicKeywords.add(Keyword.Transform);
        this.controller = controller;
        this.depleted = false;
    }

    /** Adopt logical identity and runtime state before installing this replacement in match zones. */
    public final void inheritTransformRuntimeStateFrom(Card source) {
        if (source == null || source == this || source.game != game)
            throw new IllegalArgumentException("Invalid Transform source instance");
        id = source.id;
        battlefieldGeneration = source.battlefieldGeneration;
        controller = source.controller;
        zone = source.zone;
        depleted = source.depleted;
        transforming = source.transforming;
        counters = new CounterMap<>();
        counters.merge(source.counters);
        attachments = new Arraylist<>(source.attachments);
        adaptedThisTurn = source.adaptedThisTurn;
        keywords.addAll(source.keywords);
        turnlyKeywords.addAll(source.turnlyKeywords);
        numberedKeywords.merge(source.numberedKeywords);
        turnlyNumberedKeywords.merge(source.turnlyNumberedKeywords);
        if (source.damagable != null && damagable != null)
            damagable.inheritTransformStateFrom(source.damagable);
        else if (source.damagable == null && damagable != null)
            depleted = false;
        if (source.activatable != null && activatable != null)
            activatable.copyExternalRuntimeStateFrom(source.activatable);
        if (source.supportsEventObservers && supportsEventObservers)
            copyExternalObserverStateFrom(source);
        if (source.attachable != null && attachable != null)
            attachable.copyRuntimeStateFrom(source.attachable);
        // Cosmetic variants carry across Transform: check controller's destination preference first,
        // falling back to the source card's foil and matching art variant if registered for this form.
        String destCanonical = getCanonicalCardId();
        CardVariantRegistry.CardVariantSpec destPref = (game != null && controller != null)
                ? game.resolvePlayerCardVariant(controller, destCanonical)
                : CardVariantRegistry.CardVariantSpec.STANDARD;
        String inheritedArt = !destPref.artVariantId.isEmpty() ? destPref.artVariantId : source.artVariantId;
        Types.FoilStyle inheritedFoil = destPref.foilStyle != Types.FoilStyle.STANDARD
                ? destPref.foilStyle : source.foilStyle;
        boolean inheritedTextless = destPref.textless || source.textless;
        boolean inheritedParallax = destPref.parallaxEnabled || source.parallaxEnabled;
        setCosmeticVariant(inheritedArt, inheritedFoil, inheritedTextless, inheritedParallax);
    }

    public void addCounters(String name, int count) {
        if (name == null || name.trim().isEmpty() || count < 0)
            throw new IllegalArgumentException("Invalid counter addition");
        if (count == 0) return;
        int current = counters.getOrDefault(name, 0);
        if ((long) current + count > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Counter overflow");
        counters.add(name, count);
    }

    public void removeCounters(String name, int count) {
        if (name == null || name.trim().isEmpty() || count < 0)
            throw new IllegalArgumentException("Invalid counter removal");
        if (count == 0) return;
        counters.decrease(name, count);
    }

    public boolean hasCounters(String name, int i) {
        return name != null && !name.trim().isEmpty() && i >= 0 && counters.getOrDefault(name, 0) >= i;
    }

    public java.util.Map<String, Integer> getCountersSnapshot() {
        return java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(counters));
    }

    public void deplete() {
        depleted = true;
    }

    public boolean readyIndependently() {
        if (zone != Play || !depleted || hasCounters("suppression", 1)) return false;
        depleted = false;
        return true;
    }

    public boolean readyByMobilize() {
        if (zone != Play || !depleted) return false;
        if (hasCounters("suppression", 1)) {
            removeCounters("suppression", 1);
            return false;
        }
        depleted = false;
        return true;
    }

    /**
     * Evaluate pre-refresh start-of-turn Transform conditions (Rule 403.1 Step 1).
     * Runs before resource/Shield refresh so a newly transformed card can trigger
     * in the same turn's ordinary start-of-turn phase.
     */
    public void onPreRefreshTurnStart(int turn) {}

    public void newTurn() {
        // Suppression consumes one counter instead of readying at the normal refresh.
        if (hasCounters("suppression", 1)) removeCounters("suppression", 1);
        else depleted = false;
        adaptedThisTurn = false;
        if (damagable != null) {
            damagable.replenishPermanentShield();
            damagable.newTurn();
        }
        if (activatable != null)
            activatable.newTurn();
        if (studiable != null)
            studiable.clear();
    }

    /**
     * Clear transient state when this battlefield instance ends or the match is cancelled.
     * Persistent keyword values survive this reset.
     */
    public void clear() {
        depleted = false;
        if (playable != null)
            playable.clear();
        if (activatable != null)
            activatable.clear();
        attachments.clear();
        if (damagable != null)
            damagable.clear();
        if (attachable != null)
            attachable.clear();
        if (studiable != null)
            studiable.clear();
        turnlyKeywords.clear();
        counters.clear();
        impulsePurgeAtEndOfTurn = false;
        temporaryCostTax = 0;
        costTaxRemainingControllerTurns = 0;
    }

    /**
     * Gets added to Playable.resolvePlaceCard if Playable.resolveZone is Play.
     */
    public void enterPlay() {
        if (damagable != null) damagable.resetForBattlefieldEntry();
        if (supportsEventObservers) {
            game.registerObserverCard(controller, this);
        }
        if (attachable != null) {
            attachable.attach();
        }
        game.publishFact(new TypedFacts.CardEnteredPlay(
                EventId.fresh(), new EventCause(EventCause.Kind.RULE, getId(), null),
                game.liveEventCoordinator().nextFactSequence(), getId(), controller), true);
    }

    /**
     * Gets called by Card.moveToZone() if old Zone is play and new zone is not Play
     */

    public void deregister() {
        if (supportsEventObservers) {
            untilTurnEndObservers.clear();
            game.unregisterObserverCard(this);
        }
    }

    public final boolean supportsEventObservers() {
        return supportsEventObservers;
    }

    public final Card addObserver(TypedObserver<?> observer) {
        if (observer == null) throw new IllegalArgumentException("Missing observer");
        intrinsicObservers.add(observer);
        return this;
    }

    /** Externally granted permanent observer, retained across an in-place Transform. */
    public final Card addExternallyGrantedObserver(TypedObserver<?> observer) {
        if (observer == null) throw new IllegalArgumentException("Missing granted observer");
        externallyGrantedObservers.add(observer);
        return this;
    }

    public final void watchUntilTurnEnd(TypedObserver<?> observer) {
        if (zone != Play || !supportsEventObservers)
            throw new IllegalStateException("Only a card in play can watch until turn end");
        if (observer == null) throw new IllegalArgumentException("Missing turn-scoped observer");
        observer.untilTurnEnd();
        untilTurnEndObservers.add(observer);
    }

    public final void dispatchFact(EventFact fact) {
        if (!supportsEventObservers || fact == null) return;
        if (isLockedDown()) {
            if (fact instanceof TypedFacts.TurnEnded) untilTurnEndObservers.clear();
            return;
        }
        java.util.List<TypedObserver<?>> permanent = new java.util.ArrayList<>(intrinsicObservers);
        java.util.List<TypedObserver<?>> external = new java.util.ArrayList<>(externallyGrantedObservers);
        java.util.List<TypedObserver<?>> temporary = new java.util.ArrayList<>(untilTurnEndObservers);
        try {
            for (TypedObserver<?> observer : permanent) {
                if (game.isEnded()) break;
                observer.dispatch(game, fact);
            }
            for (TypedObserver<?> observer : external) {
                if (game.isEnded()) break;
                observer.dispatch(game, fact);
            }
            for (TypedObserver<?> observer : temporary) {
                if (game.isEnded()) break;
                observer.dispatch(game, fact);
            }
        } finally {
            if (fact instanceof TypedFacts.TurnEnded) untilTurnEndObservers.clear();
        }
    }

    public final void copyExternalObserverStateFrom(Card source) {
        if (source == null) throw new IllegalArgumentException("Missing source observer state");
        for (TypedObserver<?> observer : source.externallyGrantedObservers) {
            observer.rebindCard(this);
            externallyGrantedObservers.add(observer);
        }
        for (TypedObserver<?> observer : source.untilTurnEndObservers) {
            observer.rebindCard(this);
            untilTurnEndObservers.add(observer);
        }
    }

    public final java.util.List<TypedObserver<?>> snapshotIntrinsicObservers() {
        return new java.util.ArrayList<>(intrinsicObservers);
    }

    public final void restoreIntrinsicObservers(java.util.Collection<TypedObserver<?>> snapshot) {
        if (snapshot == null || snapshot.contains(null))
            throw new IllegalArgumentException("Invalid observer snapshot");
        intrinsicObservers.clear();
        intrinsicObservers.addAll(snapshot);
    }

    public final void replaceIntrinsicObservers(java.util.Collection<TypedObserver<?>> replacements) {
        if (replacements == null || replacements.contains(null))
            throw new IllegalArgumentException("Invalid intrinsic observer replacement");
        intrinsicObservers.clear();
        intrinsicObservers.addAll(replacements);
    }

    public final void resetIntrinsicObservers() {
        intrinsicObservers.clear();
    }

    public void leavePlay() {
        for (Runnable hook : new java.util.ArrayList<>(leavePlayHooks)) {
            hook.run();
        }
        // Expire typed draw observers for the departing incarnation before advancing it.
        // Already captured facts retain their immutable last-known source snapshots.
        if (!game.isEnded()) {
            game.cancelPendingTransform(getId());
            game.retireTypedDrawTriggersOnCardExit(getId(), battlefieldGeneration);
            game.unregisterLiveReplacementsForSource(getId(), battlefieldGeneration);
        }
        battlefieldGeneration++;
        adaptedThisTurn = false;
        game.removeCombatParticipantOnExit(getId());
        game.resetKiller(getId());
        if (damagable != null) damagable.clearAttackHistory();
        if (supportsEventObservers) {
            game.deferDeregisterObserverCard(this);
        }
        if (attachable != null) {
            attachable.removeFromAttached();
        }
        // Detaching each hosted card mutates this list; iterate a stable snapshot.
        for (UUID attachmentId : new Arraylist<>(attachments)) game.destroy(attachmentId);
        clear();
    }


    public void moveToZone(Game.Zone zone) {
        // Leaving play runs detach/deregister cleanup before zone containers are changed.
        boolean leftPlay = this.zone == Play && zone != Play;
        if (leftPlay) {
            leavePlay();
        }
        game.extractCard(id);
        game.putTo(controller, this, zone);
        if (leftPlay) game.checkLethalUnits();
    }

    /** Adapt triggers once each turn after this card survives damage. */
    protected final void adapt(int amount) {
        addIntrinsicPrintedKeyword(Keyword.Adapt, amount);
        addObserver(TypedObserver.onAnyTurnStart(this, () -> adaptedThisTurn = false).asLifecycle());
        addObserver(TypedObserver.onDamage(this,
                fact -> fact.targetId().equals(getId()) && fact.actualAmount() > 0
                        && zone == Base.Zone.Play && getHealth() > 0 && !adaptedThisTurn,
                fact -> {
                    adaptedThisTurn = true;
                    addAttackAndHealth(amount, amount, false);
                }));
    }

    protected final void regenerate(int amount) {
        addIntrinsicPrintedKeyword(Keyword.Regenerate, amount);
    }

    protected final void harvest(Consumer<Card> effect) {
        addObserver(TypedObserver.onDeath(this,
                fact -> zone == Base.Zone.Play && fact.wasUnit()
                        && !fact.cardId().equals(getId()) && fact.before().controllerId().equals(controller),
                fact -> {
                    Card dead = game.getCard(fact.cardId());
                    if (dead != null) effect.accept(dead);
                }));
    }

    protected final boolean anotherFriendlyUnit(Targetable target) {
        return Predicates.isAllyUnit(controller).test(target) && !target.getId().equals(getId());
    }

    protected final void killer() {
        addKeyword(Keyword.Killer, false);
        game.enableKiller(this);
    }

    public final void addActivatedAbility(ActivatedAbility ability) {
        activatable.addActivatedAbility(ability);
    }

    protected final void onCombatKill(Runnable effect) {
        addObserver(TypedObserver.onDeath(this,
                fact -> zone == Base.Zone.Play && getId().equals(fact.combatKillerId())
                        && !fact.cardId().equals(getId()),
                fact -> effect.run()));
    }

    public void destroy() {
        moveToZone(Discard_Pile);
    }

    public void returnToHand() {
        moveToZone(Hand);
    }


	/*
	public void copyPropertiesFrom (Card c) {

		id = c.id;
		owner = c.owner;
		controller = c.controller;
		counters = c.counters;
		depleted = c.depleted;
		targets = c.targets;
	}
	*/

    private void runIfNotNull(Object object, Runnable runnable) {
        if (object != null) {
            runnable.run();
        } else {
            java.util.logging.Logger.getLogger(Card.class.getName())
                    .fine(() -> "Missing card property card=" + name + " cardId=" + id
                            + " matchId=" + (game != null ? game.getId() : null));
        }
    }

    private <T> T runIfNotNull(Object object, Supplier<T> supplier) {
        if (object != null) {
            return supplier.get();
        }
        java.util.logging.Logger.getLogger(Card.class.getName())
                .fine(() -> "Missing card property card=" + name + " cardId=" + id
                        + " matchId=" + (game != null ? game.getId() : null));
        return null;
    }

    public final void play(boolean withCost) {
        runIfNotNull(playable, () -> playable.play(withCost));
    }

    public final void study(Player player, boolean regular, CounterMap<Types.Knowledge> knowledge) {
        runIfNotNull(studiable, () -> studiable.study(player, regular, knowledge));
    }

    public final void resolve() {
        runIfNotNull(playable, () -> playable.resolve());
    }

    public final void receiveDamage(Damage damage, Card source) {
        runIfNotNull(damagable, () -> damagable.receiveDamage(damage, source));
    }

    public void heal(int healAmount) {
        if (damagable == null || healAmount <= 0) return;
        int before = getHealth();
        damagable.heal(healAmount);
        int restored = Math.max(0, getHealth() - before);
        if (restored > 0 && zone == Base.Zone.Play)
            game.publishFact(new TypedFacts.HealthHealed(
                    EventId.fresh(), new EventCause(EventCause.Kind.ACTION, getId(), null),
                    game.liveEventCoordinator().nextFactSequence(), getId(), controller, restored));
    }

    public final int getAttack() {
        return runIfNotNull(damagable, () -> damagable.getAttack());
    }

    public void addAttackAndHealth(int attack, int health, boolean turnly) {
        runIfNotNull(damagable, () -> damagable.addAttackAndHealth(attack, health, turnly));
        if (!turnly && attack > 0 && zone == Base.Zone.Play && hasType(CardType.Unit))
            game.publishFact(new TypedFacts.PermanentAttackGained(
                    EventId.fresh(), new EventCause(EventCause.Kind.ACTION, getId(), null),
                    game.liveEventCoordinator().nextFactSequence(), getId(), controller, attack));
    }

    public final void unsetAttacking() {
        runIfNotNull(damagable, damagable::unsetAttacking);
    }

    public final void addBlocker(UUID blockerId) {
        runIfNotNull(damagable, () -> damagable.addBlocker(blockerId));
    }

    public final void setBlocking(UUID blockedBy) {
        runIfNotNull(damagable, () -> damagable.setBlocking(blockedBy));
    }

    public final void dealAttackDamage() {
        runIfNotNull(damagable, damagable::dealAttackDamage);
    }

    public final void dealBlockDamage() {
        runIfNotNull(damagable, damagable::dealBlockDamage);
    }

    public final void activate(UUID abilityId) {
        runIfNotNull(activatable, () -> activatable.activate(abilityId));
    }

    public final void unsetBlocking() {
        runIfNotNull(damagable, damagable::unsetBlocking);
    }

    public boolean canDieFromBlock() {
        return Boolean.TRUE.equals(runIfNotNull(damagable, damagable::canDieFromBlock));
    }

    public boolean canDieFromAttack() {
        return Boolean.TRUE.equals(runIfNotNull(damagable, damagable::canDieFromAttack));
    }

    public void maybeDieFromBlock() {
        if (zone == Play && canDieFromBlock()) {
            game.destroyFromCombat(id);
        }
    }

    public void maybeDieFromAttack() {
        if (zone == Play && canDieFromAttack()) {
            game.destroyFromCombat(id);
        }
    }

    /** Printed keyword provenance, independent from grants supplied by other effects. */
    public Game gameForTransform() { return game; }

    public void addIntrinsicPrintedKeyword(Keyword keyword, int count) {
        if (keyword == null || count < 0) throw new IllegalArgumentException("Invalid intrinsic printed keyword");
        if (count == 0) return;
        if (keyword.isNumbered()) intrinsicNumberedKeywords.add(keyword, count);
        else intrinsicKeywords.add(keyword);
    }

    public void addIntrinsicKeyword(Keyword keyword, boolean turnly) {
        if (keyword == null || keyword.isNumbered())
            throw new IllegalArgumentException("Intrinsic keyword must be a non-numbered keyword");
        (turnly ? turnlyIntrinsicKeywords : intrinsicKeywords).add(keyword);
    }

    /** Replace printed keyword flags while retaining externally granted keywords and durations. */
    public void replaceIntrinsicKeywords(java.util.Set<Keyword> replacement) {
        if (replacement == null || replacement.stream().anyMatch(k -> k == null || k.isNumbered()))
            throw new IllegalArgumentException("Invalid intrinsic keyword replacement");
        intrinsicKeywords.clear();
        intrinsicKeywords.addAll(replacement);
        turnlyIntrinsicKeywords.clear();
    }

    /** Snapshot of mutable printed-form state for safe pre-event Transform rollback. */
    public static final class IntrinsicTransformState {
        private final String name, text;
        private final Arraylist<CardType> types;
        private final Arraylist<CardSubtype> subtypes;
        private final CounterMap<Knowledge> knowledge;
        private final java.util.Set<Keyword> keywords;
        private final CounterMap<Keyword> intrinsicNumberedKeywords;
        private final java.util.List<ActivatedAbility> abilities;
        private final java.util.List<TypedObserver<?>> handlers;
        private final Damagable damagable;
        private final Damagable.TransformCombatSnapshot combat;
        private final int playableCost;
        private IntrinsicTransformState(Card card) {
            name = card.name; text = card.text;
            types = new Arraylist<>(card.types); subtypes = new Arraylist<>(card.subtypes);
            knowledge = new CounterMap<>(); knowledge.merge(card.knowledge);
            keywords = card.getIntrinsicKeywords();
            intrinsicNumberedKeywords = new CounterMap<>(); intrinsicNumberedKeywords.merge(card.intrinsicNumberedKeywords);
            abilities = card.activatable == null ? java.util.Collections.emptyList() : card.activatable.snapshotIntrinsicAbilities();
            handlers = !card.supportsEventObservers ? java.util.Collections.emptyList() : card.snapshotIntrinsicObservers();
            damagable = card.damagable;
            combat = card.damagable == null ? null : card.damagable.transformCombatSnapshot();
            playableCost = card.playable == null ? -1 : card.playable.getCost();
        }
    }

    public IntrinsicTransformState snapshotIntrinsicTransformState() {
        return new IntrinsicTransformState(this);
    }

    public void restoreIntrinsicTransformState(IntrinsicTransformState state) {
        if (state == null) throw new IllegalArgumentException("Missing Transform rollback state");
        name = state.name; text = state.text;
        types = new Arraylist<>(state.types); subtypes = new Arraylist<>(state.subtypes);
        knowledge = new CounterMap<>(); knowledge.merge(state.knowledge);
        replaceIntrinsicKeywords(state.keywords);
        intrinsicNumberedKeywords.clear(); intrinsicNumberedKeywords.merge(state.intrinsicNumberedKeywords);
        if (activatable != null) activatable.restoreIntrinsicAbilities(state.abilities);
        if (supportsEventObservers) restoreIntrinsicObservers(state.handlers);
        damagable = state.damagable;
        if (damagable != null) damagable.restoreTransformCombatSnapshot(state.combat);
        if (playable != null && state.playableCost >= 0) playable.setCost(state.playableCost);
    }

    /**
     * Copy printed form metadata from a destination prototype onto this live instance.
     * Runtime identity, controller, zone, damage, modifiers, attachments and external grants
     * remain owned by the existing card; property handlers are migrated by their own owners.
     */
    public void replaceIntrinsicFormMetadata(Card destinationPrototype) {
        if (destinationPrototype == null || destinationPrototype == this || destinationPrototype.game != game)
            throw new IllegalArgumentException("Invalid destination form prototype");
        name = destinationPrototype.name;
        text = destinationPrototype.text;
        types = new Arraylist<>(destinationPrototype.types);
        subtypes = new Arraylist<>(destinationPrototype.subtypes);
        knowledge = new CounterMap<>();
        knowledge.merge(destinationPrototype.knowledge);
        replaceIntrinsicPrintedKeywords(destinationPrototype.getKeywords());
        if (destinationPrototype.damagable == null) {
            // Unit-to-Asset conversion removes combat-only state; the card instance remains in Play.
            damagable = null;
        } else {
            int attack = destinationPrototype.damagable.getPrintedAttack();
            int health = destinationPrototype.damagable.getPrintedHealth();
            int shield = destinationPrototype.damagable.getPrintedShield();
            if (damagable == null) {
                // Approved Asset-to-Unit Transform: create the new combat property ready, without entry effects.
                damagable = new Damagable(game, this, attack, health, shield);
                depleted = false;
            } else {
                damagable.applyTransformedPrintedStats(attack, health, shield);
            }
        }
        if (playable != null && destinationPrototype.playable != null)
            playable.setCost(destinationPrototype.playable.getPrintedCost());
    }

    /** Reset every keyword layer on a detached destination prototype before assigning its printed form. */
    public void replacePrototypePrintedKeywords(CounterMap<Keyword> replacement) {
        if (zone != None || !attachments.isEmpty())
            throw new IllegalStateException("Only a detached destination prototype can reset all keyword layers");
        keywords.clear(); turnlyKeywords.clear(); numberedKeywords.clear(); turnlyNumberedKeywords.clear();
        replaceIntrinsicPrintedKeywords(replacement);
    }

    /** Replace only printed keyword values, retaining independently granted keyword layers. */
    public void replaceIntrinsicPrintedKeywords(CounterMap<Keyword> replacement) {
        if (replacement == null || replacement.entrySet().stream().anyMatch(e -> e.getKey() == null || e.getValue() == null || e.getValue() < 0))
            throw new IllegalArgumentException("Invalid intrinsic printed keywords");
        EnumSet<Keyword> flags = EnumSet.noneOf(Keyword.class);
        CounterMap<Keyword> numbered = new CounterMap<>();
        replacement.forEach((keyword, count) -> {
            if (count <= 0) return;
            if (keyword.isNumbered()) numbered.put(keyword, count);
            else flags.add(keyword);
        });
        replaceIntrinsicKeywords(flags);
        intrinsicNumberedKeywords.clear(); intrinsicNumberedKeywords.merge(numbered);
    }

    public java.util.Set<Keyword> getIntrinsicKeywords() {
        EnumSet<Keyword> result = EnumSet.noneOf(Keyword.class);
        result.addAll(intrinsicKeywords);
        result.addAll(turnlyIntrinsicKeywords);
        return java.util.Collections.unmodifiableSet(result);
    }

    public void addKeyword(Keyword keyword, int count, boolean turnly) {
        // Numbered keywords accumulate values; ordinary keywords are presence flags.
        if (count <= 0) return;
        if (keyword.isNumbered()) (turnly ? turnlyNumberedKeywords : numberedKeywords).add(keyword, count);
        else (turnly ? turnlyKeywords : keywords).add(keyword);
    }

    public void addKeyword(Keyword keyword, boolean turnly) {
        addKeyword(keyword, 1, turnly);
    }

    public void removeKeyword(Keyword keyword, int count) {
        if (count <= 0) return;
        if (!keyword.isNumbered()) {
            if (!turnlyKeywords.remove(keyword)) keywords.remove(keyword);
            return;
        }
        int fromTurnly = Math.min(turnlyNumberedKeywords.getOrDefault(keyword, 0), count);
        if (fromTurnly > 0) turnlyNumberedKeywords.decrease(keyword, fromTurnly);
        if (count > fromTurnly) numberedKeywords.decrease(keyword, count - fromTurnly);
    }

    public void removeKeyword(Keyword keyword) {
        removeKeyword(keyword, 1);
    }

    public boolean hasKeyword(Keyword keyword) {
        return getKeywordValue(keyword) > 0;
    }

    public int getKeywordValue(Keyword keyword) {
        // Continuous bonuses are recomputed from current allied battlefield cards.
        int value = keyword.isNumbered()
                ? intrinsicNumberedKeywords.getOrDefault(keyword, 0) + numberedKeywords.getOrDefault(keyword, 0) + turnlyNumberedKeywords.getOrDefault(keyword, 0)
                : (keywords.contains(keyword) || turnlyKeywords.contains(keyword)
                    || intrinsicKeywords.contains(keyword) || turnlyIntrinsicKeywords.contains(keyword) ? 1 : 0);
        if (zone == Play) {
            for (com.visitor.card.properties.Targetable source : game.getAllFrom(controller, Play, c -> c instanceof Card))
                value += ((Card) source).getContinuousKeywordBonus(this, keyword);
        }
        return value;
    }

    /** Override or register via {@link com.visitor.card.dsl.Auras}; only battlefield sources are consulted. */
    public int getContinuousAttackBonusFor(Card target) {
        int bonus = 0;
        for (com.visitor.card.dsl.Auras.ContinuousAura aura : continuousAuras) {
            bonus += aura.attackBonusFor(this, target);
        }
        return bonus;
    }

    public int getContinuousHealthBonusFor(Card target) {
        int bonus = 0;
        for (com.visitor.card.dsl.Auras.ContinuousAura aura : continuousAuras) {
            bonus += aura.healthBonusFor(this, target);
        }
        return bonus;
    }

    public int getContinuousKeywordBonus(Card target, Keyword keyword) {
        int bonus = 0;
        for (com.visitor.card.dsl.Auras.ContinuousAura aura : continuousAuras) {
            bonus += aura.keywordBonusFor(this, target, keyword);
        }
        return bonus;
    }

    public int getContinuousAttackBonus() {
        if (zone != Play) return 0;
        int bonus = 0;
        for (com.visitor.card.properties.Targetable source : game.getAllFrom(controller, Play, c -> c instanceof Card))
            bonus += ((Card) source).getContinuousAttackBonusFor(this);
        return bonus;
    }

    public int getContinuousHealthBonus() {
        if (zone != Play) return 0;
        int bonus = 0;
        for (com.visitor.card.properties.Targetable source : game.getAllFrom(controller, Play, c -> c instanceof Card))
            bonus += ((Card) source).getContinuousHealthBonusFor(this);
        return bonus;
    }

    public void addPersistentAttackAndHealth(int attack, int health) {
        if (damagable != null) damagable.addPersistentAttackAndHealth(attack, health);
    }

    public CounterMap<Keyword> getKeywords() {
        CounterMap<Keyword> result = new CounterMap<>();
        result.merge(intrinsicNumberedKeywords);
        result.merge(numberedKeywords);
        result.merge(turnlyNumberedKeywords);
        intrinsicKeywords.forEach(keyword -> result.put(keyword, 1));
        turnlyIntrinsicKeywords.forEach(keyword -> result.put(keyword, 1));
        keywords.forEach(keyword -> result.put(keyword, 1));
        turnlyKeywords.forEach(keyword -> result.put(keyword, 1));
        if (zone == Play) {
            for (Keyword keyword : Keyword.values()) {
                int bonus = 0;
                for (com.visitor.card.properties.Targetable source : game.getAllFrom(controller, Play, c -> c instanceof Card))
                    bonus += ((Card) source).getContinuousKeywordBonus(this, keyword);
                if (bonus > 0) result.add(keyword, bonus);
            }
        }
        return result;
    }

    public CounterMap<Keyword> getCombatKeywords() {
        CounterMap<Keyword> result = new CounterMap<>();
        getKeywords().forEach((keyword, count) -> {
            if (keyword != Keyword.Harvest && keyword != Keyword.Transform)
                result.put(keyword, count);
        });
        return result;
    }

    public void clearTurnlyKeywords() {
        turnlyKeywords.clear();
        turnlyIntrinsicKeywords.clear();
        turnlyNumberedKeywords.clear();
    }

    public void addCombatAbility(Keyword keyword, int count, boolean turnly) {
        addKeyword(keyword, count, turnly);
    }

    public void addCombatAbility(Keyword keyword, boolean turnly) {
        addKeyword(keyword, turnly);
    }

    public void removeCombatAbility(Keyword keyword) {
        removeKeyword(keyword);
    }

    public final boolean canAttack() {
        return damagable != null && damagable.canAttack();
    }

    public final boolean canBlock() {
        return damagable != null && damagable.canBlock();
    }

    public final boolean canBlock(Card c) {
        return damagable != null && damagable.canBlock(c);
    }

    public final boolean canPlay(boolean withCost) {
        return playable != null && playable.canPlay(withCost);
    }

    public final boolean canActivate() {
        return activatable != null && activatable.canActivate();
    }

    public final boolean canActivate(UUID abilityId) {
        return activatable != null && activatable.canActivate(abilityId);
    }

    public void validatePlayableTargets(Arraylist<Types.TargetSelection> targets) {
        playable.validateTargets(targets);
    }

    public void validateActivatableTargets(UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        activatable.validateTargets(abilityId, targets);
    }

    public final boolean canStudy() {
        return studiable != null && studiable.canStudy();
    }

    public final boolean isStudiedThisTurn() {
        return studiable != null && studiable.isStudied();
    }

    public final boolean isAttacking() {
        return damagable != null && damagable.isAttacking();
    }

    public final void setAttacking(UUID attacker) {
        runIfNotNull(damagable, () -> damagable.setAttacking(attacker));
    }

    public final boolean hasCombatAbility(Keyword keyword) {
        return hasKeyword(keyword);
    }

    public boolean hasType(CardType type) {
        return types.contains(type);
    }

    public boolean hasSubtype(CardSubtype type) {
        return subtypes.contains(type);
    }

    public void endTurn() {
        if (damagable != null)
            damagable.endTurn();
        turnlyKeywords.clear();
        if (activatable != null)
            activatable.endTurn();
        if (studiable != null)
            studiable.endTurn();
    }


    public void addShield(int i, boolean turnly) {
        runIfNotNull(damagable, () -> damagable.addShield(i, turnly));
    }

    public void setAttack(int i) {
        runIfNotNull(damagable, () -> damagable.setAttack(i));
    }

    public void setHealth(int i) {
        runIfNotNull(damagable, () -> damagable.setHealth(i));
    }


    public boolean isDamagable() {
        return damagable != null;
    }

    public boolean isStudiable() {
        return studiable != null;
    }

    public boolean hasColor(Knowledge knowledge) {
        return this.knowledge.contains(knowledge);
    }

    public boolean isDeploying() {
        return damagable != null && damagable.isDeploying();
    }

    public boolean isDepleted() {
        return depleted;
    }


    public int getHealth() {
        return runIfNotNull(damagable, () -> damagable.getHealth());
    }

    public int getShield() {
        return runIfNotNull(damagable, () -> damagable.getShield());
    }

    public boolean isColorless() {
        return knowledge.isEmpty();
    }

    public void markAttackedThisTurn() { runIfNotNull(damagable, damagable::markAttackedThisTurn); }
    public boolean attackedThisTurn() { return damagable != null && damagable.attackedThisTurn(); }

    public Card freshCopy(UUID newController) {
        String prefix = "com.visitor.sets.";
        String className = getClass().getName();
        if (!className.startsWith(prefix)) throw new IllegalStateException("Cannot copy " + className);
        Card copy = HelperFunctions.createCard(game, newController, className.substring(prefix.length()));
        if (copy == null) throw new IllegalStateException("Cannot copy " + className);
        copy.setCosmeticVariant(artVariantId, foilStyle, textless, parallaxEnabled);
        if (transforming != null && transforming.progress().isTransformed()) {
            if (transforming.activeForm() != this)
                throw new IllegalStateException("Only the active transformed form can be copied");
            return game.copyTransformedCard(this, copy);
        }
        return copy;
    }

    /**
     * Enter Play Effect setters
     */

    public boolean isPlayable() {
        return playable != null;
    }

    public int getCost() {
        return playable.getCost();
    }

    public int getPrintedCost() { return playable.getPrintedCost(); }

    public void addAttachment(UUID attachmentId) {
        attachments.add(attachmentId);
    }

    public void removeAttachment(UUID attachmentId) {
        attachments.remove(attachmentId);
    }

    /** Select and establish an attachment using the same lifecycle as battlefield entry. */
    public void setAttachmentTarget(UUID targetId) {
        if (attachable == null) throw new IllegalStateException("Card is not attachable");
        attachable.setAttachTo(targetId);
    }

    public void attachToSelectedTarget() {
        if (attachable == null) throw new IllegalStateException("Card is not attachable");
        attachable.attach();
    }

    public UUID getAttachmentTarget() { return attachable == null ? null : attachable.getAttachedTo(); }

    public boolean reconcileAttachmentAfterTransform() {
        return attachable != null && attachable.reconcileAfterTransform();
    }

    /** Replace destination-bound printed runtime handlers while preserving external grants. */
    public Activatable activatableForTransform() { return activatable; }

    public void replaceIntrinsicRuntimeAbilities(java.util.Collection<ActivatedAbility> abilities,
            java.util.Collection<TypedObserver<?>> handlers) {
        if (activatable == null || !supportsEventObservers)
            throw new IllegalStateException("Card has no activated or triggered ability container");
        abilities.forEach(ability -> ability.rebindCard(this));
        handlers.forEach(handler -> handler.rebindCard(this));
        activatable.replaceIntrinsicAbilities(abilities);
        replaceIntrinsicObservers(handlers);
    }

    /** Reconcile each attachment currently hosted by this card using its ordinary removal callback. */
    public void reconcileHostedAttachmentsAfterTransform() {
        RuntimeException failure = null;
        for (UUID attachmentId : new Arraylist<>(attachments)) {
            Card attachment = game.getCard(attachmentId);
            if (attachment == null) continue;
            try {
                attachment.reconcileAttachmentAfterTransform();
            } catch (RuntimeException callbackFailure) {
                if (failure == null) failure = callbackFailure;
                else failure.addSuppressed(callbackFailure);
            }
        }
        if (failure != null) throw failure;
    }

    public void setAttachable(Predicate<Targetable> validTarget, Consumer<UUID> afterAttachEffect, Consumer<UUID> afterRemoveEffect) {
        attachable = new Attachable(game, this, validTarget, afterAttachEffect, afterRemoveEffect);
        playable.addTargetSingleCard(Game.Zone.Both_Play, validTarget, "Choose a target to attach", attachable::setAttachTo, false);
    }

    public void loseAttack(int attack) {
        runIfNotNull(damagable, () -> damagable.loseAttack(attack));
    }

    //Checks death after life loss
    public void loseHealth(int health) {
        runIfNotNull(damagable, () -> damagable.loseHealth(health));
    }

    public Types.CardP.Builder toCardMessage() {
        // The common envelope carries identity and appearance. Optional protobuf submessages
        // carry the capabilities this card actually has and their current legal actions.
        String packageName = this.getClass().getPackageName();
        String set = packageName.substring(packageName.lastIndexOf(".") + 1);
        Types.CardP.Builder builder = Types.CardP.newBuilder()
                .setId(id.toString())
                .setSet(set)
                .setName(name)
                .setZone(zone.toString())
                .setController(controller.toString())
                .setDepleted(depleted)
                .setDescription(getClientDescription())
                .setFlavorText(flavorText != null ? flavorText : "")
                .setArtVariantId(getArtVariantId())
                .setFoilStyle(getFoilStyle())
                .setTextless(isTextless())
                .setParallaxEnabled(isParallaxEnabled())
                .addAllTypes(getWireTypes())
                .addAllSubtypes(getWireSubtypes())
                .addAllAttachments(attachments.transformToStringList())
                .addAllTargets(getAllTargets().transformToStringList());

        counters.forEach((k, i) -> builder.addCounters(CounterGroup.newBuilder()
                .setName(k)
                .setCount(i).build()));

        getKeywords().forEach((keyword, value) -> {
            if (value <= 0) return;
            if (keyword.isNumbered()) builder.addNumberedKeywords(
                    KeywordP.newBuilder().setName(keyword.name()).setValue(value));
            else builder.addAbilityKeywords(keyword.name());
        });

        if (playable != null) {
            Types.PlayableP.Builder playMessage = Types.PlayableP.newBuilder()
                    .setCost(playable.getCost() + "")
                    .setCanPlay(canPlay(true));
            knowledge.forEach((k, i) -> {
                KnowledgeGroup group = KnowledgeGroup.newBuilder().setKnowledge(k).setCount(i).build();
                playMessage.addKnowledgeCost(group);
            });
            if (playable.needsTargets()){
                playMessage.addAllPlayTargets(playable.getTargetingBuilder());
            }
            builder.setPlayable(playMessage);
        } else {
            // Cards without a Playable property do not pay a play cost.
        }
        if (activatable != null){
            builder.setActivatable(Types.ActivatableP.newBuilder()
                    .setCanActivate(canActivate())
                    .addAllActivateTargets(activatable.getAbilityBuilders()));
        }

        if (studiable != null) builder.setStudiable(Types.StudiableP.newBuilder()
                .setCanStudy(canStudy()).setStudied(studiable.isStudiedThisGame()));

        if (damagable != null) {
            Types.Combat combat = damagable.toCombatMessage().build();
            builder.setDamagable(Types.DamagableP.newBuilder()
                    .setCanAttack(canAttack()).setCanBlock(canBlock()).setCombat(combat));
        }

        if (transforming != null && transforming.shouldSerialize()) builder.setTransforming(transforming.toMessage());
        if (supportsEventObservers) builder.setTriggering(Types.TriggeringP.getDefaultInstance());
        if (attachable != null) builder.setAttachable(Types.AttachableP.getDefaultInstance());

        return builder;
    }

    public void setDisappearing() {
        playable.setDisappearing();
    }

    public int drain(int amount) {
        return damagable.drain(amount);
    }

    public int getMaxHealth() {
        return damagable.getMaxHealth();
    }

    public void setPlayableTargets(Arraylist<Types.TargetSelection> targets) {
        playable.setTargets(targets);
    }

    public void clearPlayableTargets() {
        if (playable != null) playable.clear();
    }

    public void setActivatableTargets(UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        activatable.setAbilityTargets(abilityId, targets);
    }

    public void clearActivatableTargets() {
        if (activatable != null) activatable.clear();
    }

    @Override
    public UUID getId() {
        return id;
    }

    protected void setId(UUID id) {
        this.id = id;
    }

    @Override
    public Game.Zone getZone() {
        return zone;
    }

    public Arraylist<UUID> getAllTargets(){
        Arraylist<UUID> a = new Arraylist<>();
        if (playable != null && playable.needsTargets()) {
            a.addAll(playable.getAllTargets());
        }
        if (activatable != null){
            a.addAll(activatable.getAllTargets());
        }
        return a;
    };

    public int getShields() {
        if (damagable != null){
            return damagable.getShield();
        } else {
            return 0;
        }
    }

    public void removeShields(int shieldAmount) {
        runIfNotNull(damagable, () -> damagable.removeShield(shieldAmount));
    }

    private String getClientDescription() {
        return text;
    }

    /**
     * Canonical wire-facing card types: emits {@code Fast} supertype when playable at Fast speed
     * and maps internal {@link CardType#Spell} to canonical {@code Action}.
     */
    public java.util.List<String> getWireTypes() {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (playable != null && playable.isFast()) {
            out.add("Fast");
        }
        for (CardType t : types) {
            String name = (t == CardType.Spell) ? "Action" : t.name();
            if (!out.contains(name)) {
                out.add(name);
            }
        }
        return out;
    }

    /**
     * Canonical wire-facing card subtypes: omits retired internal {@link CardSubtype#Cantrip}
     * and {@link CardSubtype#Ritual} markers.
     */
    public java.util.List<String> getWireSubtypes() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (CardSubtype st : subtypes) {
            if (st == CardSubtype.Cantrip || st == CardSubtype.Ritual) {
                continue;
            }
            String name = st.name();
            if (!out.contains(name)) {
                out.add(name);
            }
        }
        return out;
    }

    public enum Keyword {
        Deadly, Defender, FirstStrike, Trample, Evasive, Vigilance, Lifelink, Reach,
        Drain, Unblockable, Blitz, Decay, Regenerate, Killer, Adapt, Harvest, Forecast, Transform, Debt, Insight, Mobilize, Command, Retaliate, Shrapnel;

        /** These abilities are printed with a value (for example, "Adapt 2"). */
        public boolean isNumbered() {
            return this == Regenerate || this == Adapt || this == Forecast || this == Debt || this == Mobilize || this == Shrapnel;
        }
    }

    public enum CardType {
        Ally,
        Asset,
        Junk,
        Passive,
        Spell,
        Tome,
        Unit,
        Attachment,

        // Internal types
        Ability,
        Effect
    }

    public enum CardSubtype {
        // Spell subtypes
        Cantrip,
        Ritual,

        // Unit Subtypes
        Zombie,
        Wizard,
        Bat,
        Spirit,
        Warrior,
        Golem,
        Elf,
        Insect, Plant, Wurm, Wolf, Drone,
        Human, Mutant, Beast, Scavenger, Experiment, Predator, Aberration, Scientist, Chimera, Demon, Occultist, Mercenary,
        Alien, Amalgam, Analyst, Architect, Artillerist, Assassin, Brawler, Champion,
        Colossus, Defender, Demolitionist, Enforcer, Entity, Gunner, Insurgent, Machine, Necromancer,
        Officer, Operative, Overseer, Raider, Reclaimer, Recruiter, Regenerator, Researcher,
        Robber, Sapper, Scholar, Scout, Sentry, Soldier, Spawn, Strategist, Survivor,
        Technician, Transport, Undead, Vampire, Warmonger,
        Sentinel, Anomaly, Guardian, Engineer, Commander, Berserker, Oracle, Abomination, Collector, Cultist;
    }

}
