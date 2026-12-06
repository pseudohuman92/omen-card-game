package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** Destination printed metadata and handlers already constructed against the live card. */
public final class TransformFormDefinition {
    private final String destinationId;
    private final Card destinationPrototype;
    private final List<ActivatedAbility> activatedAbilities;
    private final List<EventChecker> eventCheckers;

    public TransformFormDefinition(Card destinationPrototype,
            Collection<ActivatedAbility> activatedAbilities,
            Collection<EventChecker> eventCheckers) {
        this(destinationPrototype == null ? null : "base." + destinationPrototype.getClass().getSimpleName(),
                destinationPrototype, activatedAbilities, eventCheckers);
    }

    public TransformFormDefinition(String destinationId, Card destinationPrototype,
            Collection<ActivatedAbility> activatedAbilities, Collection<EventChecker> eventCheckers) {
        if (destinationId == null || !destinationId.startsWith("base.") || destinationPrototype == null
                || activatedAbilities == null || eventCheckers == null
                || activatedAbilities.contains(null) || eventCheckers.contains(null))
            throw new IllegalArgumentException("Invalid destination Transform definition");
        this.destinationId = destinationId;
        this.destinationPrototype = destinationPrototype;
        this.activatedAbilities = Collections.unmodifiableList(new ArrayList<>(activatedAbilities));
        this.eventCheckers = Collections.unmodifiableList(new ArrayList<>(eventCheckers));
    }

    public String destinationId() { return destinationId; }

    /** Build a distinct active-form object while preserving the logical card UUID. */
    public Card applyTo(Card sourceCard) {
        if (sourceCard == null || sourceCard == destinationPrototype
                || sourceCard.gameForTransform() != destinationPrototype.gameForTransform())
            throw new IllegalArgumentException("Invalid Transform source/prototype");
        destinationPrototype.inheritTransformRuntimeStateFrom(sourceCard);
        destinationPrototype.replaceIntrinsicRuntimeAbilities(activatedAbilities, eventCheckers);
        destinationPrototype.getTransforming().setDestinationForm(destinationPrototype, destinationId);
        return destinationPrototype;
    }
}
