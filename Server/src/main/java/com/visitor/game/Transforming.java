package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.protocol.Types;

/** Shared logical identity and form history for replaceable Transform forms. */
public final class Transforming {
    private final Card sourceForm;
    private Card destinationForm;
    private Card activeForm;
    private String sourceFormId;
    private String destinationFormId;
    private final TransformProgress progress = new TransformProgress();

    public Transforming(Card sourceForm) {
        if (sourceForm == null) throw new IllegalArgumentException("Missing source form");
        this.sourceForm = sourceForm;
        this.activeForm = sourceForm;
        String candidate = "base." + sourceForm.getClass().getSimpleName();
        this.sourceFormId = TransformCatalog.destinationFor(candidate) == null ? "" : candidate;
    }

    public Card sourceForm() { return sourceForm; }
    public Card destinationForm() { return destinationForm; }
    public Card activeForm() { return activeForm; }
    public TransformProgress progress() { return progress; }
    public String sourceFormId() { return sourceFormId == null ? "" : sourceFormId; }
    public String destinationFormId() { return destinationFormId == null ? "" : destinationFormId; }

    public void bindSourceFormId(String sourceId) {
        if (sourceId == null || !sourceId.startsWith("base.")
                || TransformCatalog.destinationFor(sourceId) == null
                || (!sourceFormId().isEmpty() && !sourceFormId.equals(sourceId)))
            throw new IllegalArgumentException("Invalid Transform source form");
        sourceFormId = sourceId;
    }

    public void setDestinationForm(Card replacement, String destinationId) {
        boolean validDestination = sourceFormId().isEmpty()
                ? destinationId != null && destinationId.startsWith("base.")
                : destinationId != null && destinationId.equals(TransformCatalog.destinationFor(sourceFormId()));
        if (replacement == null || !validDestination || !sourceForm.getId().equals(replacement.getId()))
            throw new IllegalArgumentException("Invalid Transform replacement form");
        destinationForm = replacement;
        destinationFormId = destinationId;
        activeForm = replacement;
    }

    public void restoreSourceForm() {
        activeForm = sourceForm;
        destinationForm = null;
        destinationFormId = null;
    }

    public boolean shouldSerialize() { return !sourceFormId().isEmpty() || progress.isTransformed(); }

    public Types.TransformingP toMessage() {
        return Types.TransformingP.newBuilder().setSourceFormId(sourceFormId())
                .setDestinationFormId(destinationFormId()).setTransformed(progress.isTransformed()).build();
    }
}
