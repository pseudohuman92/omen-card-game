package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.function.Consumer;
import java.util.function.Function;

/** Executes the ordered, identity-preserving portion of an approved Transform checkpoint. */
public final class TransformCheckpointTransaction {
    private final Game game;
    private final Consumer<Card> replaceFormAndIntrinsicAbilities;
    private final Consumer<Card> reconcileAttachments;
    private final Consumer<Event> eventEmitter;
    private final Runnable lethalCheck;
    private final Function<PendingTransform, TransformFormDefinition> formFactory;

    public TransformCheckpointTransaction(Game game,
            Consumer<Card> replaceFormAndIntrinsicAbilities,
            Consumer<Card> reconcileAttachments) {
        this(game, replaceFormAndIntrinsicAbilities, reconcileAttachments,
                event -> game.addEvent(event, true), game::checkLethalUnits);
    }

    TransformCheckpointTransaction(Game game,
            Consumer<Card> replaceFormAndIntrinsicAbilities,
            Consumer<Card> reconcileAttachments,
            Consumer<Event> eventEmitter, Runnable lethalCheck) {
        if (game == null || replaceFormAndIntrinsicAbilities == null || reconcileAttachments == null
                || eventEmitter == null || lethalCheck == null)
            throw new IllegalArgumentException("Incomplete Transform transaction dependencies");
        this.game = game;
        this.formFactory = null;
        this.replaceFormAndIntrinsicAbilities = replaceFormAndIntrinsicAbilities;
        this.reconcileAttachments = reconcileAttachments;
        this.eventEmitter = eventEmitter;
        this.lethalCheck = lethalCheck;
    }

    /** Source-owned destination construction, preserving fresh intrinsic handler closures. */
    public static TransformFormDefinition sourceOwnedDefinition(Card source, String destinationId) {
        if (source == null || destinationId == null) throw new IllegalArgumentException("Missing Transform form");
        String sourceId = "base." + source.getClass().getSimpleName();
        if (!destinationId.equals(TransformCatalog.destinationFor(sourceId)))
            throw new IllegalArgumentException("Unapproved Transform destination");
        Card destination = source.createTransformDestination();
        if (destination == null || destination == source
                || destination.gameForTransform() != source.gameForTransform()
                || !destination.controller.equals(source.controller))
            throw new IllegalStateException("Invalid source-owned destination");
        return new TransformFormDefinition(destinationId, destination,
                destination.activatableForTransform().snapshotIntrinsicAbilities(),
                destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
    }

    /** Require a complete approved catalogue before any queued request can execute. */
    public TransformCheckpointTransaction(Game game, TransformFormRegistry registry) {
        this(game, request -> registry.create(request));
        if (registry == null) throw new IllegalArgumentException("Missing Transform form registry");
        registry.requireComplete();
    }

    /** Build destination-bound ability/checker instances against a distinct replacement form. */
    public TransformCheckpointTransaction(Game game,
            Function<PendingTransform, TransformFormDefinition> formFactory) {
        if (game == null || formFactory == null) throw new IllegalArgumentException("Missing Transform form factory");
        this.game = game;
        this.formFactory = formFactory;
        this.replaceFormAndIntrinsicAbilities = card -> {};
        this.reconcileAttachments = Card::reconcileHostedAttachmentsAfterTransform;
        this.eventEmitter = event -> game.addEvent(event, true);
        this.lethalCheck = game::checkLethalUnits;
    }

    /** Testable form-factory transaction with an injected attachment stage. */
    TransformCheckpointTransaction(Game game,
            Function<PendingTransform, TransformFormDefinition> formFactory,
            Consumer<Card> reconcileAttachments,
            Consumer<Event> eventEmitter, Runnable lethalCheck) {
        if (game == null || formFactory == null || reconcileAttachments == null
                || eventEmitter == null || lethalCheck == null)
            throw new IllegalArgumentException("Incomplete Transform transaction dependencies");
        this.game = game;
        this.formFactory = formFactory;
        this.replaceFormAndIntrinsicAbilities = card -> {};
        this.reconcileAttachments = reconcileAttachments;
        this.eventEmitter = eventEmitter;
        this.lethalCheck = lethalCheck;
    }

    /**
     * Form and intrinsic handlers are replaced first, legal attachments reconciled
     * second, then one Transform event is emitted, and lethal state is checked last.
     * Collaborators must perform their stage atomically and must not change card identity
     * or leave Play. The progress marker is committed immediately before event emission.
     */
    public void execute(PendingTransform request) {
        if (request == null) throw new IllegalArgumentException("Missing pending Transform");
        request.validateStillPending();
        Card source = request.card();
        if (source.zone != Base.Zone.Play)
            throw new IllegalStateException("Only a card still in Play can Transform");
        Card replacement = null;
        try {
            if (formFactory != null) {
                TransformFormDefinition definition = formFactory.apply(request);
                if (definition == null) throw new IllegalStateException("No destination Transform form definition");
                replacement = definition.applyTo(source);
            } else {
                replacement = source.freshCopy(source.controller);
                replacement.inheritTransformRuntimeStateFrom(source);
                replaceFormAndIntrinsicAbilities.accept(replacement);
            }
            requireReplacement(request, replacement);
            game.replaceCardObject(source, replacement);
            reconcileAttachments.accept(replacement);
            requireReplacement(request, replacement);
        } catch (RuntimeException failure) {
            if (replacement != null && replacement != source && game.getCard(request.cardId()) == replacement)
                game.replaceCardObject(replacement, source);
            source.getTransforming().restoreSourceForm();
            throw failure;
        }
        source.getTransformProgress().markTransformedFrom(request.sourceId());
        source.getTransforming().setDestinationForm(replacement, request.destinationId());
        eventEmitter.accept(Event.transform(replacement, request.sourceId(), request.destinationId()));
        lethalCheck.run();
    }

    private void requireReplacement(PendingTransform request, Card replacement) {
        if (replacement == null || replacement == request.card()
                || !request.cardId().equals(replacement.getId()) || replacement.zone != Base.Zone.Play)
            throw new IllegalStateException("Transform replacement changed identity or left Play");
    }
}
