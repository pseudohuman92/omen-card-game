package com.visitor.game;

import com.visitor.card.Card;
import java.util.UUID;

/** Immutable identity-bound request awaiting an approved safe checkpoint. */
public final class PendingTransform {
    private final Card card;
    private final UUID cardId;
    private final String sourceId;
    private final String destinationId;

    public PendingTransform(Card card, String sourceId, String destinationId) {
        if (card == null) throw new IllegalArgumentException("Missing Transform card");
        card.getTransformProgress().validatePendingTransform(sourceId, destinationId);
        this.card = card;
        this.cardId = card.getId();
        card.getTransforming().bindSourceFormId(sourceId);
        this.sourceId = sourceId;
        this.destinationId = destinationId;
    }

    public Card card() { return card; }
    public UUID cardId() { return cardId; }
    public String sourceId() { return sourceId; }
    public String destinationId() { return destinationId; }

    /** Recheck against a potentially evolved instance before checkpoint execution. */
    public void validateStillPending() {
        if (!cardId.equals(card.getId()))
            throw new IllegalStateException("Transform card identity changed");
        card.getTransformProgress().validatePendingTransform(sourceId, destinationId);
    }
}
