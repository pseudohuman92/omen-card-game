/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.card.properties;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Attachment lifecycle for a persistent card. The chosen target is remembered
 * until entry into play, then registered on that target; departure removes the
 * relationship and invokes the card's cleanup callback.
 */
public class Attachable {

    private Card card;
    private final Game game;

    private final Predicate<Targetable> validTarget;
    private UUID attachedTo;
    private final Consumer<UUID> afterAttached;
    private final Consumer<UUID> afterRemoved;

    // Constructors
    public Attachable(Game game, Card card, Predicate<Targetable> validTarget,
                      Consumer<UUID> afterAttached, Consumer<UUID> afterRemoved) {
        this.game = game;
        this.card = card;
        this.validTarget = validTarget;
        this.afterAttached = afterAttached;
        this.afterRemoved = afterRemoved;
    }

    /** Preserve the remembered attachment relationship across a form-object replacement. */
    public void copyRuntimeStateFrom(Attachable source) {
        if (source == null) throw new IllegalArgumentException("Missing source attachment state");
        attachedTo = source.attachedTo;
    }

    public final void setAttachTo(UUID attachedId) {
        if (java.util.Objects.equals(attachedTo, attachedId)) return;
        if (attachedTo != null) {
            Card previousHost = game.getCard(attachedTo);
            if (previousHost != null && previousHost.attachments.contains(card.getId()))
                removeFromAttached();
        }
        attachedTo = attachedId;
    }

    /**
     * Gets automatically called from Card's enterPlay().
     */
    public final void attach() {
        if (attachedTo == null || !isLegalTargetForCurrentForm())
            throw new IllegalStateException("Attachment target is missing or no longer legal");
        Card host = game.getCard(attachedTo);
        if (host.attachments.contains(card.getId())) return;
        game.addAttachmentTo(attachedTo, card.getId());
        try {
            afterAttached.accept(attachedTo);
        } catch (RuntimeException | Error failure) {
            UUID failedTarget = attachedTo;
            attachedTo = null;
            try {
                game.removeAttachmentFrom(failedTarget, card.getId());
            } catch (RuntimeException | Error cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }

    /**
     * Gets automatically called from Card's leavePlay().
     */
    /** True when the remembered target remains legal under the evolved form. */
    public final boolean isLegalTargetForCurrentForm() {
        if (attachedTo == null) return true;
        Targetable target = game.getCard(attachedTo);
        return target instanceof Card && ((Card) target).zone == Game.Zone.Play && validTarget.test(target);
    }

    /** Detach through the ordinary callback when the evolved form rejects its target. */
    public final boolean reconcileAfterTransform() {
        if (attachedTo == null || isLegalTargetForCurrentForm()) return false;
        removeFromAttached();
        return true;
    }

    public final UUID getAttachedTo() { return attachedTo; }

    public final void removeFromAttached() {
        UUID previousTarget = attachedTo;
        if (previousTarget == null) return;
        try {
            Card host = game.getCard(previousTarget);
            if (host != null) game.removeAttachmentFrom(previousTarget, card.getId());
            afterRemoved.accept(previousTarget);
        } finally {
            // A throwing cleanup callback must not leave a stale attachment pointer.
            attachedTo = null;
        }
    }


    public void clear() {
        attachedTo = null;
    }
}
