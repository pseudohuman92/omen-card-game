package com.visitor.card.properties;

import com.visitor.card.containers.Effect;
import com.visitor.card.containers.TargetSelections;
import com.visitor.card.Card;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.helpers.UUIDHelper;
import com.visitor.protocol.Types;

import java.util.Arrays;
import java.util.UUID;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.visitor.game.parts.Base.Zone.*;
import static com.visitor.helpers.Predicates.*;

/**
 * Defines a card's play cost, timing, targets, and ordered effect stages. Playing
 * pays costs and places the card on the stack; resolving runs effects, moves the
 * card to its destination, then runs effects that need the card already placed.
 */
public class Playable {

    public Card card;
    private final Game game;
    private int cost; //Energy cost
    private final int printedCost;

    private final Arraylist<Supplier<Boolean>> playAdditionalConditions;
    private Supplier<Boolean> playTimingCondition;
    private Supplier<Boolean> playResourceCondition;

    // Each stage runs in registration order; UUIDs identify effects, not their ordering.
    private final Map<UUID, Effect> costEffects; //For paying additional costs
    private final Arraylist<Consumer<Boolean>> play;  //Pays the energy cost and places card into the stack.

    private Runnable resolvePlaceCard; //Places card into its resolve zone
    private final Map<UUID, Effect> afterResolveEffects;   //Runs after card is placed into its resolve zone

    private final Map<UUID, Effect> resolveEffects;
    private Integer lockedPlayCost;
    private CounterMap<Types.Knowledge> resolutionKnowledgeSnapshot;

    public Playable(Game game, Card card, int cost) {
        this.card = card;
        this.game = game;
        this.cost = cost;
        this.printedCost = cost;
        this.afterResolveEffects = new LinkedHashMap<>();
        this.playAdditionalConditions = new Arraylist<>();
        this.play = new Arraylist<>();
        this.costEffects = new LinkedHashMap<>();
        this.resolveEffects = new LinkedHashMap<>();
        
        // Default Implementations
        setDefaultPlayResourceCondition();
        setDefaultPlayTimingResource();
        setDefaultResolvePlaceCard();
        setDefaultPlay();
        setDefaultPlayAdditionalConditions();
    }

    public Playable(Game game, Card card) {
        this(game, card, 0);
        setNotPlayable();
    }

    public Playable(Game game, Card card, int cost, Runnable resolveEffect) {
        this(game, card, cost);
        addResolveEffect(resolveEffect);
    }


    public Playable setNotPlayable() {
        playAdditionalConditions.add(() -> false);
        return this;
    }

    public Playable setResearch(int count) {
        if (count < 1 || !card.isStudiable())
            throw new IllegalArgumentException("Research requires a studiable card and a positive value");
        card.addKeyword(Card.Keyword.Research, count, false);
        return this;
    }

    public Playable setSlow() {
        playTimingCondition = () -> game.canPlaySlow(card.controller);
        return this;
    }

    public Playable setFast() {
        playTimingCondition = () -> game.canPlayFast(card.controller);
        return this;
    }

    private Playable setResolveZone(Game.Zone zone) {
        resolvePlaceCard = () -> {
            card.zone = zone;
            game.putTo(card.controller, card, zone);
            if (zone == Play) {
                card.enterPlay();
            }
        };
        return this;
    }

    public Playable setPersistent() {
        return setResolveZone(Play);
    }

    public Playable setEphemeral() {
        return setResolveZone(Discard_Pile);
    }

    public Playable setDisappearing() {
        resolvePlaceCard = () -> {
            card.zone = None;
        };
        return this;
    }

    /**
     * Called by client to check if you can play this card in current game state.
     */
    public final boolean canPlay(boolean withResources) {
        // Research must reach zero. A normal study blocks play for this turn,
        // whereas spending a Research point does not.
        boolean result = (!withResources || (playResourceCondition.get() && playTimingCondition.get())) &&
                card.zone == Hand && card.getKeywordValue(Card.Keyword.Research) == 0 &&
                (!card.isStudiedThisTurn() || card.wasStudiedWithResearchThisTurn());
        for (Supplier<Boolean> additionalCondition : playAdditionalConditions) {
            result = result && additionalCondition.get();
        }
        return result;
    }


    public final void lockPlayCost(int essenceCost) {
        this.lockedPlayCost = Math.max(0, essenceCost);
    }

    public final boolean hasResolutionKnowledgeSnapshot() {
        return resolutionKnowledgeSnapshot != null;
    }

    public final int getResolutionKnowledgeCount(Types.Knowledge knowledge) {
        return resolutionKnowledgeSnapshot == null ? 0 : resolutionKnowledgeSnapshot.getOrDefault(knowledge, 0);
    }

    /**
     * Called by server when this card is played.
     * Default behavior is that it deducts the energy cost of the card,
     * removes it from player's hand and then puts on the stack.
     */
    public final void play(boolean withCost) {
        play.forEach(p -> p.accept(withCost));
    }

    /**
     * This is the function that describes what is the effect of the card when it is resolved.
     * Run registered resolution effects, place the card, then run after-resolution effects.
     */
    public final void resolve() {
        // LinkedHashMap preserves card-definition registration order at each stage.
        try {
            resolutionKnowledgeSnapshot = new CounterMap<>();
            if (game != null && card != null && card.controller != null && game.isPlayer(card.controller)) {
                for (Types.Knowledge k : Types.Knowledge.values()) {
                    if (k != Types.Knowledge.NONE && k != Types.Knowledge.UNRECOGNIZED) {
                        int count = game.getKnowledgeCount(card.controller, k);
                        if (count > 0) resolutionKnowledgeSnapshot.put(k, count);
                    }
                }
            }
            boolean fullyInvalidatedAction = card != null
                    && card.hasType(Card.CardType.Spell)
                    && !resolveEffects.isEmpty()
                    && resolveEffects.values().stream().allMatch(e -> !e.getTargets().isEmpty())
                    && resolveEffects.values().stream().noneMatch(Effect::hasAnyTargetInSelectedZone);
            if (!fullyInvalidatedAction) {
                int debt = card.getKeywordValue(Card.Keyword.Debt);
                // A card removed from the stack before resolution cannot incur printed Debt.
                // Direct resolution of ordinary card instances remains supported.
                if (debt > 0 && card.zone != Base.Zone.None && card.zone != Base.Zone.Discard_Pile)
                    game.incurDebt(card.controller, debt);
                int forecast = card.getKeywordValue(Card.Keyword.Forecast);
                boolean ownPrintedForecastCompleted = false;
                if (forecast > 0) {
                    int inspected = game != null && card.controller != null && game.isPlayer(card.controller)
                            ? Math.min(forecast, game.getDeckSize(card.controller))
                            : 0;
                    game.forecast(card.controller, forecast);
                    ownPrintedForecastCompleted = inspected > 0;
                }
                for (Effect effect : resolveEffects.values()) {
                    if (game.isEnded()) return;
                    effect.runEffect();
                }
                if (game.isEnded()) return;
                resolvePlaceCard.run();
                if (ownPrintedForecastCompleted && card.zone == Play) {
                    card.onOwnPrintedForecastResolved();
                }
                for (Effect effect : afterResolveEffects.values()) {
                    if (game.isEnded()) return;
                    effect.runEffect();
                }
            } else {
                if (game.isEnded()) return;
                resolvePlaceCard.run();
            }
        } finally {
            clear();
        }
    }


    private boolean compareZones(Base.Zone z1, Base.Zone z2){
        if (z1 == Both_Play || z1 == Both_Play_With_Players || z1 == Play_With_Player)
            z1 = Play;
        if (z2 == Both_Play || z2 == Both_Play_With_Players || z2 == Play_With_Player)
            z2 = Play;
        return z1 == z2;
    }
    /**
     * Multiple Targets Setters
     */
    public void addTargetMultipleCardsOrPlayers(Game.Zone zone, Predicate<Targetable> predicate,
                                                int minCount, int maxCount, String message, Consumer<UUID> perTargetEffect, boolean withPlayers, boolean forCost) {

        String targetingMessage = message != null ? message : "Select " + (minCount < maxCount ? "between " + minCount + " and " + maxCount : minCount) + " cards" + (withPlayers ? " or players." : ".");

        Effect t = new Effect(game, card, zone, minCount, maxCount, predicate, targetingMessage, perTargetEffect);
        if (forCost) {
            costEffects.put(t.getId(), t);
        } else {
            resolveEffects.put(t.getId(), t);
        }
    }

    public void addTargetDynamicCards(Game.Zone zone, Predicate<Targetable> cardPredicate,
                                      java.util.function.IntSupplier minCount, java.util.function.IntSupplier maxCount,
                                      String message, Consumer<UUID> perTargetEffect, boolean forCost) {
        Effect t = new Effect(game, card, zone, minCount, maxCount, and(Predicates::isCard, cardPredicate),
                message != null ? message : "Select target(s).", perTargetEffect);
        if (forCost) {
            costEffects.put(t.getId(), t);
        } else {
            resolveEffects.put(t.getId(), t);
        }
    }

    // For targeting MULTIPLE CARDS from a zone.
    public void addTargetMultipleCards(Game.Zone zone, Predicate<Targetable> cardPredicate,
                                       int minCount, int maxCount, String message,
                                       Consumer<UUID> perTargetEffect, boolean forCost) {
        addTargetMultipleCardsOrPlayers(zone, and(Predicates::isCard, cardPredicate), minCount, maxCount, message, perTargetEffect, false, forCost);
    }

    // For targeting MULTIPLE UNITS from a zone.
    public void addTargetMultipleUnits(Game.Zone zone, int minCount, int maxCount, Consumer<UUID> perTargetEffect, boolean forCost) {
        addTargetMultipleCards(zone, Predicates::isUnit, minCount, maxCount, "Select " +  (minCount < maxCount ? "between " + minCount + " and " + maxCount : minCount) + " units.", perTargetEffect, forCost);
    }

    /**
     * Single Target Setters
     */
    // For targeting a SINGLE CARD with RESTRICTIONS from a zone or a PLAYER.
    public void addTargetSingleCardOrPlayer(Game.Zone zone, Predicate<Targetable> predicate,
                                            String message, Consumer<UUID> perTargetEffect, boolean withPlayers, boolean forCost) {
        String finalMessage = message != null ? message : "Select a card" + (withPlayers ? " or a player." : ".");
        addTargetMultipleCardsOrPlayers(zone, predicate, 1, 1, finalMessage, perTargetEffect, withPlayers, forCost);
    }

    // For targeting a SINGLE CARD with RESTRICTIONS from a zone.
    public void addTargetSingleCard(Game.Zone zone, Predicate<Targetable> predicate,
                                    String message, Consumer<UUID> perTargetEffect, boolean forCost) {

        addTargetSingleCardOrPlayer(zone, Predicates.and(Predicates::isCard, predicate), message, perTargetEffect, false, forCost);
    }

    // For targeting a SINGLE UNIT from a zone or a PLAYER.
    public void addTargetSingleUnitOrPlayer(Game.Zone zone, Predicate<Targetable> predicate, Consumer<UUID> perTargetEffect, boolean forCost) {
        addTargetSingleCardOrPlayer(zone, and (predicate, or(Predicates::isPlayer, Predicates::isUnit)), null, perTargetEffect, true, forCost);
    }

    public void addTargetSingleUnitOrPlayer(Game.Zone zone, Consumer<UUID> perTargetEffect, boolean forCost) {
        addTargetSingleCardOrPlayer(zone, or(Predicates::isPlayer, Predicates::isUnit), null, perTargetEffect, true, forCost);
    }

    public void addTargetSingleUnitOrPlayer(Consumer<UUID> perTargetEffect, boolean forCost) {
        addTargetSingleCardOrPlayer(Both_Play_With_Players, or(Predicates::isPlayer, Predicates::isUnit), null, perTargetEffect, true, forCost);
    }

    /**
     * For targeting a SINGLE UNIT with RESTRICTIONS from a zone.
     *
     * @param zone               = Both_Play
     * @param perTargetEffect
     */
    public void addTargetSingleUnit(Game.Zone zone, Predicate<Targetable> predicate, Consumer<UUID> perTargetEffect, String message, boolean forCost) {
        message = message != null ? message : "Select a unit.";
        addTargetSingleCard(zone, and(Predicates::isUnit, predicate), message, perTargetEffect, forCost);
    }


    /**
     * Default values for class attributes.
     */
    private void setDefaultPlay() {
        // Additional costs are evaluated before the card becomes a stack object.
        play.add((withCost) -> {
            int toPay = lockedPlayCost != null ? lockedPlayCost : getCost();
            lockedPlayCost = null;
            if (withCost) {
                game.removeEnergy(card.controller, toPay);
            }
            game.payAdditionalCosts(() -> costEffects.values().forEach(Effect::runEffect));
            game.addToStack(card);
        });
    }

    private void setDefaultResolvePlaceCard() {
        setEphemeral();
    }

    private void setDefaultPlayTimingResource() {
        setFast();
    }

    public void setDefaultPlayResourceCondition() {
        playResourceCondition =
                () -> (game.hasEnergy(card.controller, getCost()) || game.hasFreePlayCredit(card.controller)) &&
                        game.hasKnowledge(card.controller, card.knowledge);
    }

    public void setDefaultPlayAdditionalConditions() {
        // A card with mandatory target groups is unavailable if any group is empty.
        playAdditionalConditions.add(() -> {
            boolean canPlay = true;
            for (Effect value : costEffects.values()) {
                canPlay = canPlay && value.hasEnoughTargets();
            }
            for (Effect value : resolveEffects.values()) {
                canPlay = canPlay && value.hasEnoughTargets();
            }
            return canPlay;
        });
    }

    /**
     * Adders and setters of attributes
     */
    public final Playable addPlayAdditionalConditions(Supplier<Boolean>... canPlayAdditional) {
        this.playAdditionalConditions.addAll(Arrays.asList(canPlayAdditional));
        return this;
    }

    public void setPlayTimingCondition(Supplier<Boolean> playTimingCondition) {
        this.playTimingCondition = playTimingCondition;
    }

    public void setPlayResourceCondition(Supplier<Boolean> playResourceCondition) {
        this.playResourceCondition = playResourceCondition;
    }

    public final void addPlay(Consumer<Boolean>... play) {
        this.play.addAll(Arrays.asList(play));
    }

    public Playable addResolveEffect(Runnable resolveEffect) {
        Effect t = new Effect(game, card, resolveEffect);
        this.resolveEffects.put(t.getId(), t);
        return this;
    }

    public void setResolvePlaceCard(Runnable resolvePlaceCard) {
        this.resolvePlaceCard = resolvePlaceCard;
    }

    public Playable addAfterResolveEffect(Runnable afterResolveEffect) {
        Effect t = new Effect(game, card, afterResolveEffect);
        this.afterResolveEffects.put(t.getId(), t);
        return this;
    }

    public void setCost(int cost) {
        this.cost = cost;
    }

    public int getBaseCost() {
        return cost;
    }

    public int getCost() {
        int base = cost;
        if (card == null || game == null || card.controller == null || !game.isPlayer(card.controller)) {
            return Math.max(0, base);
        }
        int insight = card.getKeywordValue(Card.Keyword.Insight);
        if (insight <= 0) {
            return Math.max(0, base);
        }
        int currentBlue = game.getKnowledgeCount(card.controller, Types.Knowledge.BLUE);
        int requiredBlue = card.knowledge == null ? 0 : card.knowledge.getOrDefault(Types.Knowledge.BLUE, 0);
        int excessBlue = Math.max(0, currentBlue - requiredBlue);
        int discount = Math.min(insight, excessBlue);
        return Math.max(0, base - discount);
    }

    public int getPrintedCost() { return printedCost; }

    public boolean needsTargets() {return !costEffects.isEmpty() || !resolveEffects.isEmpty(); }

    public Arraylist<Types.Targeting> getTargetingBuilder() {
        Arraylist<Types.Targeting> builders = new Arraylist<>();
        for (Effect t : costEffects.values())
            builders.add(t.toTargetingBuilder().build());
        for (Effect t : resolveEffects.values())
            builders.add(t.toTargetingBuilder().build());
        return builders;
    }

    public void clear() {
        lockedPlayCost = null;
        resolutionKnowledgeSnapshot = null;
        for (Effect t : costEffects.values()){
            t.clear();
        }
        for (Effect t : resolveEffects.values()){
            t.clear();
        }
        for (Effect t : afterResolveEffects.values()){
            t.clear();
        }
    }

    public void setTargets(Arraylist<Types.TargetSelection> targets) {
        clear();
        for (Types.TargetSelection t : targets) {
            Effect tr = costEffects.get(UUID.fromString(t.getId()));
            if (tr != null){
                tr.setTargets(UUIDHelper.toUUIDList(t.getTargetsList()));
            } else {
                tr = resolveEffects.get(UUID.fromString(t.getId()));
                if (tr != null){
                    tr.setTargets(UUIDHelper.toUUIDList(t.getTargetsList()));
                } else {
                    tr = afterResolveEffects.get(UUID.fromString(t.getId()));
                    if (tr != null){
                        tr.setTargets(UUIDHelper.toUUIDList(t.getTargetsList()));
                    }
                }
            }
        }
    }

    public void validateTargets(Arraylist<Types.TargetSelection> targets) {
        TargetSelections.validate(targets, costEffects.values(), resolveEffects.values());
    }

    public Arraylist<UUID> getAllTargets() {
        Arraylist<UUID> targets = new Arraylist<>();
        for (Effect t : costEffects.values()){
            targets.addAll(t.getTargets());
        }
        for (Effect t : resolveEffects.values()){
            targets.addAll(t.getTargets());
        }
        for (Effect t : afterResolveEffects.values()){
            targets.addAll(t.getTargets());
        }
        return targets;
    }
}
