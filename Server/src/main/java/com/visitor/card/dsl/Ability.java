package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Fluent builder over {@link ActivatedAbility} eliminating opaque boolean flags
 * and eager {@code controller} capture in ability targeting.
 */
public final class Ability {
    private final Card card;
    private final ActivatedAbility delegate;

    private Ability(Card card, int cost, String text, boolean slow) {
        this.card = Objects.requireNonNull(card, "card");
        this.delegate = new ActivatedAbility(card.gameForTransform(), card, cost, text);
        if (slow) {
            this.delegate.setSlow();
        }
    }

    public static Ability slow(Card card, int cost, String text) {
        return new Ability(card, cost, text, true);
    }

    public static Ability fast(Card card, int cost, String text) {
        return new Ability(card, cost, text, false);
    }

    public Ability depleting() {
        delegate.setDepleting();
        return this;
    }

    public Ability sacrificeSelf() {
        delegate.setSelfSacrificing();
        return this;
    }

    public Ability knowledge(CounterMap<Types.Knowledge> requirement) {
        if (requirement != null) {
            delegate.setKnowledgeRequirement(requirement);
        }
        return this;
    }

    public Ability condition(Supplier<Boolean> condition) {
        if (condition != null) {
            delegate.addCanActivateAdditional(condition);
        }
        return this;
    }

    public Ability cost(Targets.TargetSpec spec, Consumer<UUID> action) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(action, "action");
        delegate.addTargeting(spec.zone, target -> spec.test(card, target),
                spec.min, spec.max, spec.prompt, action, true);
        return this;
    }

    public Ability target(Targets.TargetSpec spec, Consumer<UUID> action) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(action, "action");
        delegate.addTargeting(spec.zone, target -> spec.test(card, target),
                spec.min, spec.max, spec.prompt, action, false);
        return this;
    }

    public Ability effect(Runnable action) {
        Objects.requireNonNull(action, "action");
        delegate.addAbility(delegate.getText(), action, false);
        return this;
    }

    public Ability onSuccess(Runnable callback) {
        delegate.onSuccessfulActivation(callback);
        return this;
    }

    public ActivatedAbility build() {
        return delegate;
    }

    public ActivatedAbility register() {
        card.getActivatable().addActivatedAbility(delegate);
        return delegate;
    }
}
