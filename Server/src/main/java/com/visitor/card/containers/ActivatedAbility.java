package com.visitor.card.containers;

import com.visitor.card.properties.Targetable;
import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.visitor.game.parts.Base.Zone.*;

/**
 * A single activated action attached to a battlefield card. Activation pays
 * costs immediately and creates a separate AbilityCard on the stack; its
 * resolution captures selected targets so later activations cannot overwrite it.
 */
public class ActivatedAbility {

    private final Game game;
    public final UUID id;
    private Card card;
    private int cost;
    private boolean depleting;
    private boolean slow;
    private boolean selfDestroying;
    private Runnable onSuccessfulActivation = () -> {};
    private final String text;
    private CounterMap<Types.Knowledge> knowledgeRequirement;
    private final Arraylist<Supplier<Boolean>> canActivateAdditional;
    // Additional costs and resolution effects each retain their registration order.
    private final Map<UUID, Effect> costEffects;
    private final Map<UUID, Effect> effects;
    private Function<List<Arraylist<UUID>>, Runnable> stackEffectFactory;


    public ActivatedAbility(Game game, Card card, int cost, String text) {
        this.id = game != null ? game.nextUuid() : UUID.randomUUID();
        this.game = game;
        this.card = card;
        this.cost = cost;
        this.text = text;
        this.depleting = false;
        this.slow = false;
        this.selfDestroying = false;
        this.knowledgeRequirement = new CounterMap<>();
        this.canActivateAdditional = new Arraylist<>();
        this.costEffects = new LinkedHashMap<>();
        this.effects = new LinkedHashMap<>();
    }

    public ActivatedAbility(Game game, Card card, int cost, String text, Runnable effect) {
        this.id = game != null ? game.nextUuid() : UUID.randomUUID();
        this.game = game;
        this.card = card;
        this.cost = cost;
        this.text = text;
        this.depleting = false;
        this.slow = false;
        this.selfDestroying = false;
        this.knowledgeRequirement = new CounterMap<>();
        this.canActivateAdditional = new Arraylist<>();
        this.costEffects = new LinkedHashMap<>();
        this.effects = new LinkedHashMap<>();
        addTargeting(Play, Predicates::none, 0, 0, text, i -> effect.run(), false);
    }


    /** Called only after costs are paid and the ability is successfully placed on the stack. */
    public ActivatedAbility onSuccessfulActivation(Runnable callback) {
        if (callback == null) throw new IllegalArgumentException("Missing activation callback");
        onSuccessfulActivation = callback;
        return this;
    }

    public final boolean canActivate() {
        // Combine timing, resources, depletion, card-specific predicates, and
        // the availability of every mandatory target group.
        boolean canActivate = game.hasKnowledge(card.controller, knowledgeRequirement) &&
                game.hasEnergy(card.controller, cost) &&
                (!depleting || !card.isDepleted()) &&
                ((!slow && game.canPlayFast(card.controller))|| game.canPlaySlow(card.controller));
        for (Supplier<Boolean> caa : canActivateAdditional) {
            canActivate = canActivate && caa.get();
        }
        for (Effect t : costEffects.values()){
            canActivate = canActivate && t.hasEnoughTargets();
        }
        for (Effect t : effects.values()){
            canActivate = canActivate && t.hasEnoughTargets();
        }
        return canActivate;
    }

    public final void activate() {
        // Snapshot the effect before clearing target selections for reuse.
        try {
            Runnable resolution = snapshotResolutionEffect();
            Arraylist<UUID> resolutionTargets = getResolutionTargets();
            game.payAdditionalCosts(() -> costEffects.values().forEach(Effect::runEffect));
            if (game.isEnded()) return;
            game.removeEnergy(card.controller, cost);
            if (depleting) {
                game.deplete(card.getId());
            }
            if (selfDestroying) {
                game.payAdditionalCosts(() -> game.destroy(card.getId()));
            }
            game.addToStack(new AbilityCard(game, card, text, resolution, resolutionTargets));
            onSuccessfulActivation.run();
        } finally {
            clear();
        }
    }

    public final Runnable snapshotResolutionEffect() {
        // Preserve effect registration order in the stack object's closure.
        List<Arraylist<UUID>> selectedTargets = new ArrayList<>();
        costEffects.values().forEach(effect -> selectedTargets.add(new Arraylist<>(effect.getTargets())));
        effects.values().forEach(effect -> selectedTargets.add(new Arraylist<>(effect.getTargets())));
        Arraylist<Runnable> resolutionEffects = new Arraylist<>();
        effects.values().forEach(effect -> resolutionEffects.add(effect.snapshot()));
        return stackEffectFactory == null
                ? () -> resolutionEffects.forEach(Runnable::run)
                : stackEffectFactory.apply(selectedTargets);
    }

    public final Arraylist<UUID> getResolutionTargets() {
        Arraylist<UUID> resolutionTargets = new Arraylist<>();
        effects.values().forEach(effect -> resolutionTargets.addAll(effect.getTargets()));
        return resolutionTargets;
    }

    public ActivatedAbility setSlow() {
        this.slow = true;
        return this;
    }

    public ActivatedAbility setDepleting() {
        this.depleting = true;
        return this;
    }

    public ActivatedAbility setSelfSacrificing() {
        this.selfDestroying = true;
        return this;
    }

    public final void runEffects() {
        for (Effect t : effects.values()){
            t.runEffect();
        }
    }

    /** Rebind this retained external ability and its target effects to the active form. */
    public void rebindCard(Card replacement) {
        if (replacement == null) throw new IllegalArgumentException("Missing replacement card");
        card = replacement;
        costEffects.values().forEach(effect -> effect.rebindCard(replacement));
        effects.values().forEach(effect -> effect.rebindCard(replacement));
    }

    public String getText() {
        return text;
    }

    public ActivatedAbility setKnowledgeRequirement(CounterMap<Types.Knowledge> knowledgeRequirement) {
        this.knowledgeRequirement = knowledgeRequirement;
        return this;
    }

    public void setCost(int x) {
        cost = x;
    }

    /** Registers a cost or effect targeting stage (prefer {@link com.visitor.card.dsl.Ability} for new cards). */
    public ActivatedAbility addTargeting(Game.Zone zone, Predicate<Targetable> predicate,
             int minCount, int maxCount, String text, Consumer<UUID> perTargetEffect, boolean forCost) {
        Effect targeting = new Effect(game, card, zone, minCount, maxCount, predicate, text, perTargetEffect);
        if (forCost){
            costEffects.put(targeting.getId(), targeting);
        } else {
            effects.put(targeting.getId(), targeting);
        }
        return this;
    }

    public ActivatedAbility addAbility(String text, Runnable effect, boolean forCost) {
        Effect targeting = new Effect(game, card, None, 0, 0, Predicates::none, text, t->{
            effect.run();
        });
        if (forCost){
            costEffects.put(targeting.getId(), targeting);
        } else {
            effects.put(targeting.getId(), targeting);
        }
        return this;
    }

    @SafeVarargs
    public final ActivatedAbility addCanActivateAdditional(Supplier<Boolean>... canActivateAdditionals) {
        canActivateAdditional.addAll(Arrays.asList(canActivateAdditionals));
        return this;
    }

    public Types.TargetingAbility getTargetingAbility(){
        Arraylist<Types.Targeting> a = new Arraylist<>();
        for (Effect t: costEffects.values()) {
            a.add(t.toTargetingBuilder().build());
        }
        for (Effect t: effects.values()) {
            a.add(t.toTargetingBuilder().build());
        }
        return Types.TargetingAbility.newBuilder().setId(id.toString()).addAllTargets(a).setText(text).build();
    }

    public void clear() {
        for (Effect t : costEffects.values()){
            t.clear();
        }
        for (Effect t : effects.values()){
            t.clear();
        }
    }

    public void setTargets(Arraylist<Types.TargetSelection> targets) {
        clear();
        for (Types.TargetSelection t : targets) {
            Effect tr = costEffects.get(UUID.fromString(t.getId()));
            if (tr != null) {
                tr.setTargets(new Arraylist<>(t.getTargetsList().stream().map(UUID::fromString).collect(java.util.stream.Collectors.toList())));
            } else {
                tr = effects.get(UUID.fromString(t.getId()));
                if (tr != null) {
                    tr.setTargets(new Arraylist<>(t.getTargetsList().stream().map(UUID::fromString).collect(java.util.stream.Collectors.toList())));
                }
            }
        }
    }

    public void validateTargets(Arraylist<Types.TargetSelection> targets) {
        TargetSelections.validate(targets, costEffects.values(), effects.values());
    }

    public ActivatedAbility setStackEffectFactory(Function<List<Arraylist<UUID>>, Runnable> factory) {
        stackEffectFactory = factory;
        return this;
    }

    public Arraylist<UUID> getAllTargets() {
        Arraylist<UUID> targets = new Arraylist<>();
        for (Effect t : costEffects.values()){
            targets.addAll(t.getTargets());
        }
        for (Effect t : effects.values()){
            targets.addAll(t.getTargets());
        }
        return targets;
    }
}
