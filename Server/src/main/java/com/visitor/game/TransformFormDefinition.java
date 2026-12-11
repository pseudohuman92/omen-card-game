package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.events.TypedObserver;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** Destination printed metadata and handlers constructed against the replacement form. */
public final class TransformFormDefinition {
    private final String destinationId;
    private final Card destinationPrototype;
    private final List<ActivatedAbility> activatedAbilities;
    private final List<TypedObserver<?>> observers;

    public TransformFormDefinition(Card destinationPrototype,
            Collection<ActivatedAbility> activatedAbilities,
            Collection<TypedObserver<?>> observers) {
        this(destinationPrototype == null ? null : "base." + destinationPrototype.getClass().getSimpleName(),
                destinationPrototype, activatedAbilities, observers);
    }

    public TransformFormDefinition(String destinationId, Card destinationPrototype,
            Collection<ActivatedAbility> activatedAbilities, Collection<TypedObserver<?>> observers) {
        if (destinationId == null || !destinationId.startsWith("base.") || destinationPrototype == null
                || activatedAbilities == null || observers == null
                || activatedAbilities.contains(null) || observers.contains(null))
            throw new IllegalArgumentException("Invalid destination Transform definition");
        this.destinationId = destinationId;
        this.destinationPrototype = destinationPrototype;
        this.activatedAbilities = Collections.unmodifiableList(new ArrayList<>(activatedAbilities));
        this.observers = Collections.unmodifiableList(new ArrayList<>(observers));
    }

    public String destinationId() { return destinationId; }

    /** Build a distinct active-form object while preserving the logical card UUID. */
    public Card applyTo(Card sourceCard) {
        if (sourceCard == null || sourceCard == destinationPrototype
                || sourceCard.gameForTransform() != destinationPrototype.gameForTransform())
            throw new IllegalArgumentException("Invalid Transform source/prototype");
        destinationPrototype.inheritTransformRuntimeStateFrom(sourceCard);
        destinationPrototype.replaceIntrinsicRuntimeAbilities(activatedAbilities, observers);
        destinationPrototype.getTransforming().setDestinationForm(destinationPrototype, destinationId);
        return destinationPrototype;
    }
}
