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
        if (destinationPrototype == null || activatedAbilities == null || eventCheckers == null
                || activatedAbilities.contains(null) || eventCheckers.contains(null))
            throw new IllegalArgumentException("Invalid destination Transform definition");
        this("base." + destinationPrototype.getClass().getSimpleName(), destinationPrototype, activatedAbilities, eventCheckers);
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

    public void applyTo(Card liveCard) {
        if (liveCard == null || liveCard == destinationPrototype || liveCard.getId().equals(destinationPrototype.getId()))
            throw new IllegalArgumentException("Destination prototype must be distinct from live card");
        liveCard.replaceIntrinsicFormMetadata(destinationPrototype);
        liveCard.replaceIntrinsicRuntimeAbilities(activatedAbilities, eventCheckers);
    }
}
