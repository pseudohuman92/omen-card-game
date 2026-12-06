package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.EnumSet;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class TransformKeywordAndAttachmentTest {
    @Test public void intrinsicKeywordReplacementPreservesExternalGrantsAndDurations() {
        Stormtrooper card = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        assertTrue(card.getIntrinsicKeywords().contains(Card.Keyword.Blitz));
        card.addKeyword(Card.Keyword.Blitz, false);
        card.addKeyword(Card.Keyword.Deadly, true);
        card.replaceIntrinsicKeywords(EnumSet.of(Card.Keyword.Killer));
        assertTrue(card.hasKeyword(Card.Keyword.Killer));
        assertTrue(card.hasKeyword(Card.Keyword.Blitz));
        assertTrue(card.hasKeyword(Card.Keyword.Deadly));
        assertFalse(card.getIntrinsicKeywords().contains(Card.Keyword.Blitz));
        card.clearTurnlyKeywords();
        assertFalse(card.hasKeyword(Card.Keyword.Deadly));
        assertTrue(card.hasKeyword(Card.Keyword.Blitz));
    }

    @Test public void illegalAttachmentUsesOrdinaryRemovalCallbackExactlyOnce() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Stormtrooper target = fixture.play(new Stormtrooper(fixture.game, fixture.player.getId()), fixture.player);
            Stormtrooper attachment = fixture.play(new Stormtrooper(fixture.game, fixture.player.getId()), fixture.player);
            AtomicBoolean legal = new AtomicBoolean(true);
            AtomicInteger removed = new AtomicInteger();
            attachment.setAttachable(candidate -> legal.get() && candidate.getId().equals(target.getId()),
                    ignored -> {}, ignored -> removed.incrementAndGet());
            attachment.setAttachmentTarget(target.getId());
            attachment.attachToSelectedTarget();
            assertTrue(target.attachments.contains(attachment.getId()));
            assertFalse(attachment.reconcileAttachmentAfterTransform());
            legal.set(false);
            assertTrue(attachment.reconcileAttachmentAfterTransform());
            assertEquals(1, removed.get());
            assertFalse(target.attachments.contains(attachment.getId()));
            assertNull(attachment.getAttachmentTarget());
            assertFalse(attachment.reconcileAttachmentAfterTransform());
            assertEquals(1, removed.get());
        }
    }
}
