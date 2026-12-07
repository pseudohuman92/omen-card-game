package com.visitor.game;

import com.visitor.card.Card;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Complete, explicit source-to-destination live-form factory registry. */
public final class TransformFormRegistry {
    private final Map<String, Function<Card, TransformFormDefinition>> factories = new LinkedHashMap<>();

    public void register(String sourceId, Function<Card, TransformFormDefinition> factory) {
        String destination = TransformCatalog.destinationFor(sourceId);
        if (destination == null || factory == null)
            throw new IllegalArgumentException("Unapproved Transform factory registration");
        if (factories.putIfAbsent(sourceId, factory) != null)
            throw new IllegalStateException("Transform factory already registered: " + sourceId);
    }

    /**
     * Register a source-owned destination constructor. The catalogue supplies the
     * canonical destination ID; the destination supplies its intrinsic handlers.
     */
    public void registerSourceOwned(String sourceId) {
        final String destinationId = TransformCatalog.destinationFor(sourceId);
        if (destinationId == null) throw new IllegalArgumentException("Unapproved Transform source");
        register(sourceId, live -> {
            Card destination = live.createTransformDestination();
            if (destination == null)
                throw new IllegalStateException("Source has no Transform destination: " + sourceId);
            return new TransformFormDefinition(destinationId, destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
    }

    /** Register every approved source using its own destination constructor. */
    public void registerAllSourceOwned() {
        for (String sourceId : TransformCatalog.links().keySet())
            registerSourceOwned(sourceId);
    }

    public Set<String> missingSources() {
        Set<String> missing = new LinkedHashSet<>(TransformCatalog.links().keySet());
        missing.removeAll(factories.keySet());
        return Collections.unmodifiableSet(missing);
    }

    public boolean isComplete() { return missingSources().isEmpty(); }

    public void requireComplete() {
        if (!isComplete()) throw new IllegalStateException("Missing Transform factories: " + missingSources());
    }

    public TransformFormDefinition create(PendingTransform request) {
        if (request == null) throw new IllegalArgumentException("Missing pending Transform");
        Card replacement = request.card().freshCopy(request.card().controller);
        return create(request, replacement);
    }

    /** Rebuild a transformed definition for a fresh copy without reusing live handler closures. */
    public TransformFormDefinition createCopy(String sourceId, String destinationId, Card replacement) {
        if (sourceId == null || destinationId == null || replacement == null
                || !destinationId.equals(TransformCatalog.destinationFor(sourceId)))
            throw new IllegalArgumentException("Invalid transformed-card copy definition");
        Function<Card, TransformFormDefinition> factory = factories.get(sourceId);
        if (factory == null) throw new IllegalStateException("No Transform factory for " + sourceId);
        TransformFormDefinition definition = factory.apply(replacement);
        if (definition == null || !destinationId.equals(definition.destinationId()))
            throw new IllegalStateException("Transform copy factory returned the wrong destination form");
        return definition;
    }

    /** Factories receive the distinct destination runtime object, not the source object. */
    public TransformFormDefinition create(PendingTransform request, Card replacement) {
        if (request == null || replacement == null) throw new IllegalArgumentException("Missing Transform form");
        request.validateStillPending();
        if (replacement == request.card() || replacement.gameForTransform() != request.card().gameForTransform()
                || !replacement.controller.equals(request.card().controller))
            throw new IllegalArgumentException("Transform factory requires a distinct destination form");
        Function<Card, TransformFormDefinition> factory = factories.get(request.sourceId());
        if (factory == null) throw new IllegalStateException("No Transform factory for " + request.sourceId());
        TransformFormDefinition definition = factory.apply(replacement);
        if (definition == null || !request.destinationId().equals(definition.destinationId()))
            throw new IllegalStateException("Transform factory returned the wrong destination form");
        return definition;
    }
}
