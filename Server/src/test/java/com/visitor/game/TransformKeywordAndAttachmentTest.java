package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.CinderMilitant;
import org.junit.Test;
import java.util.EnumSet;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class TransformKeywordAndAttachmentTest {
    @Test public void intrinsicKeywordReplacementPreservesExternalGrantsAndDurations() {
        CinderMilitant card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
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
            CinderMilitant target = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant attachment = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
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
    @Test public void hostedAttachmentCleanupContinuesAndClearsPointersWhenCallbacksThrow() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant host = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant first = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant second = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            AtomicBoolean legal = new AtomicBoolean(true);
            AtomicInteger firstRemoved = new AtomicInteger();
            AtomicInteger secondRemoved = new AtomicInteger();
            first.setAttachable(candidate -> legal.get() && candidate.getId().equals(host.getId()),
                    ignored -> {}, ignored -> { firstRemoved.incrementAndGet(); throw new IllegalStateException("cleanup failed"); });
            second.setAttachable(candidate -> legal.get() && candidate.getId().equals(host.getId()),
                    ignored -> {}, ignored -> secondRemoved.incrementAndGet());
            first.setAttachmentTarget(host.getId());
            second.setAttachmentTarget(host.getId());
            first.attachToSelectedTarget();
            second.attachToSelectedTarget();
            assertEquals(2, host.attachments.size());

            legal.set(false);
            assertThrows(IllegalStateException.class, host::reconcileHostedAttachmentsAfterTransform);
            assertTrue(host.attachments.isEmpty());
            assertNull(first.getAttachmentTarget());
            assertNull(second.getAttachmentTarget());
            assertEquals(1, firstRemoved.get());
            assertEquals(1, secondRemoved.get());
            host.reconcileHostedAttachmentsAfterTransform();
            assertEquals(1, firstRemoved.get());
            assertEquals(1, secondRemoved.get());
        }
    }

    @Test public void attachmentEntryRejectsInvalidTargetWithoutRegisteringOrRunningCallback() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant host = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant attachment = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            AtomicBoolean legal = new AtomicBoolean(false);
            AtomicInteger attached = new AtomicInteger();
            attachment.setAttachable(candidate -> legal.get() && candidate.getId().equals(host.getId()),
                    ignored -> attached.incrementAndGet(), ignored -> {});
            attachment.setAttachmentTarget(host.getId());
            assertThrows(IllegalStateException.class, attachment::attachToSelectedTarget);
            assertFalse(host.attachments.contains(attachment.getId()));
            assertEquals(0, attached.get());
            legal.set(true);
            attachment.attachToSelectedTarget();
            assertTrue(host.attachments.contains(attachment.getId()));
            assertEquals(1, attached.get());
        }
    }

    @Test public void attachmentCallbackFailureRollsBackHostRegistration() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant host = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant attachment = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            attachment.setAttachable(candidate -> candidate.getId().equals(host.getId()),
                    ignored -> { throw new IllegalStateException("attachment failed"); }, ignored -> {});
            attachment.setAttachmentTarget(host.getId());
            assertThrows(IllegalStateException.class, attachment::attachToSelectedTarget);
            assertFalse("Failed attachment must not leave a stale host reference",
                    host.attachments.contains(attachment.getId()));
        }
    }

    @Test public void departingHostDestroysAllAttachmentsDespiteDetachListMutation() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant host = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant first = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant second = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            AtomicInteger removed = new AtomicInteger();
            first.setAttachable(target -> target.getId().equals(host.getId()),
                    ignored -> {}, ignored -> removed.incrementAndGet());
            second.setAttachable(target -> target.getId().equals(host.getId()),
                    ignored -> {}, ignored -> removed.incrementAndGet());
            first.setAttachmentTarget(host.getId());
            second.setAttachmentTarget(host.getId());
            first.attachToSelectedTarget();
            second.attachToSelectedTarget();
            assertEquals(2, host.attachments.size());
            host.returnToHand();
            assertEquals(com.visitor.game.parts.Base.Zone.Hand, host.zone);
            assertEquals(com.visitor.game.parts.Base.Zone.Discard_Pile, first.zone);
            assertEquals(com.visitor.game.parts.Base.Zone.Discard_Pile, second.zone);
            assertNull(first.getAttachmentTarget());
            assertNull(second.getAttachmentTarget());
            assertEquals(2, removed.get());
            assertTrue(host.attachments.isEmpty());
        }
    }

    @Test public void repeatedAttachmentRegistrationDoesNotDuplicateHostLinkOrEffects() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant host = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant attachment = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            AtomicInteger applied = new AtomicInteger();
            AtomicInteger removed = new AtomicInteger();
            attachment.setAttachable(target -> target.getId().equals(host.getId()),
                    ignored -> applied.incrementAndGet(), ignored -> removed.incrementAndGet());
            attachment.setAttachmentTarget(host.getId());
            attachment.attachToSelectedTarget();
            attachment.attachToSelectedTarget();
            assertEquals(1, host.attachments.size());
            assertEquals(1, applied.get());
            attachment.returnToHand();
            assertEquals(1, removed.get());
            assertTrue(host.attachments.isEmpty());
        }
    }

    @Test public void retargetingRegisteredAttachmentDetachesPreviousHostExactlyOnce() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant firstHost = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant secondHost = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant attachment = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            AtomicInteger applied = new AtomicInteger();
            AtomicInteger removed = new AtomicInteger();
            attachment.setAttachable(target -> target.getId().equals(firstHost.getId())
                            || target.getId().equals(secondHost.getId()),
                    ignored -> applied.incrementAndGet(), ignored -> removed.incrementAndGet());
            attachment.setAttachmentTarget(firstHost.getId());
            attachment.attachToSelectedTarget();
            assertEquals(1, firstHost.attachments.size());
            attachment.setAttachmentTarget(secondHost.getId());
            assertTrue(firstHost.attachments.isEmpty());
            assertEquals(1, removed.get());
            attachment.attachToSelectedTarget();
            assertEquals(1, secondHost.attachments.size());
            assertEquals(2, applied.get());
            attachment.returnToHand();
            assertTrue(secondHost.attachments.isEmpty());
            assertEquals(2, removed.get());
        }
    }

    @Test public void attachmentCannotRegisterOnHostThatHasLeftPlay() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant host = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            CinderMilitant attachment = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            AtomicInteger applied = new AtomicInteger();
            attachment.setAttachable(target -> target.getId().equals(host.getId()),
                    ignored -> applied.incrementAndGet(), ignored -> {});
            attachment.setAttachmentTarget(host.getId());
            host.returnToHand();
            assertThrows(IllegalStateException.class, attachment::attachToSelectedTarget);
            assertEquals(0, applied.get());
            assertTrue(host.attachments.isEmpty());
            assertTrue(attachment.reconcileAttachmentAfterTransform());
            assertNull(attachment.getAttachmentTarget());
        }
    }

    @Test public void missingAttachmentHostStillRunsRemovalCallbackAndClearsPointer() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant attachment = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            AtomicInteger removed = new AtomicInteger();
            attachment.setAttachable(target -> true, ignored -> {}, ignored -> removed.incrementAndGet());
            attachment.setAttachmentTarget(UUID.randomUUID());
            assertTrue(attachment.reconcileAttachmentAfterTransform());
            assertEquals(1, removed.get());
            assertNull(attachment.getAttachmentTarget());
            assertFalse(attachment.reconcileAttachmentAfterTransform());
            assertEquals(1, removed.get());
        }
    }

}
