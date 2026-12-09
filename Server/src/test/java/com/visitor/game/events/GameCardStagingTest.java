package com.visitor.game.events;

import com.visitor.game.parts.Game;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import org.junit.Test;
import static org.junit.Assert.*;

public class GameCardStagingTest {
    @Test public void zoneAndDamageChildrenCommitTogether() {
        try(Game game=new Game()){
            UUID id=UUID.randomUUID(),owner=UUID.randomUUID();
            game.executeAction(()->{
                Map<UUID,StagedCardState.CardValue> cards=new LinkedHashMap<>();
                cards.put(id,new StagedCardState.CardValue(owner,"Play",5));
                game.initializeCardStaging(new StagedCardState.Snapshot(cards));
                StagedCardState tx=game.beginCardStaging();
                tx.damage(id,2);
                tx.move(id,"Play","Discard_Pile");
                assertEquals(5,game.cardStagingSnapshot().cards().get(id).health);
                assertEquals("Play",game.cardStagingSnapshot().cards().get(id).zone);
                game.publishCardStaging(tx,s->{
                    assertEquals(3,s.cards().get(id).health);
                    assertEquals("Discard_Pile",s.cards().get(id).zone);
                });
                assertEquals(3,game.cardStagingSnapshot().cards().get(id).health);
            }).join();
        }
    }
    @Test public void laterInvalidChildLeavesOriginalCardAndZone() {
        try(Game game=new Game()){
            UUID id=UUID.randomUUID(),owner=UUID.randomUUID();
            game.executeAction(()->{
                game.initializeCardStaging(new StagedCardState.Snapshot(
                        Collections.singletonMap(id,new StagedCardState.CardValue(owner,"Play",5))));
                StagedCardState tx=game.beginCardStaging();
                tx.damage(id,2);
                assertThrows(IllegalArgumentException.class,()->tx.move(id,"Hand","Discard_Pile"));
                tx.abort();
                assertEquals(5,game.cardStagingSnapshot().cards().get(id).health);
                assertEquals("Play",game.cardStagingSnapshot().cards().get(id).zone);
            }).join();
        }
    }
    @Test public void validationFailureDoesNotPublish() {
        try(Game game=new Game()){
            game.executeAction(()->{
                StagedCardState tx=game.beginCardStaging();
                assertThrows(IllegalArgumentException.class,()->game.publishCardStaging(tx,s->{
                    throw new IllegalArgumentException("later child invalid");
                }));
                assertTrue(game.cardStagingSnapshot().cards().isEmpty());
            }).join();
        }
    }
    @Test public void staleCardTransactionCannotOverwriteNewRoot() {
        try(Game game=new Game()){
            game.executeAction(()->{
                StagedCardState first=game.beginCardStaging(),stale=game.beginCardStaging();
                game.publishCardStaging(first,s->{});
                assertThrows(IllegalStateException.class,()->game.publishCardStaging(stale,s->{}));
            }).join();
        }
    }
    @Test public void repeatedCardPublicationRejected() {
        try(Game game=new Game()){
            game.executeAction(()->{
                StagedCardState tx=game.beginCardStaging();
                game.publishCardStaging(tx,s->{});
                assertThrows(IllegalStateException.class,()->game.publishCardStaging(tx,s->{}));
            }).join();
        }
    }
    @Test public void cardStageRequiresOwner() {
        try(Game game=new Game()){
            assertThrows(IllegalStateException.class,game::beginCardStaging);
            assertThrows(IllegalStateException.class,()->game.initializeCardStaging(
                    new StagedCardState.Snapshot(Collections.emptyMap())));
        }
    }
    @Test public void cardSnapshotCannotBeMutated() {
        UUID id=UUID.randomUUID();
        StagedCardState.Snapshot snap=new StagedCardState.Snapshot(Collections.singletonMap(id,
                new StagedCardState.CardValue(UUID.randomUUID(),"Play",4)));
        assertThrows(UnsupportedOperationException.class,()->snap.cards().clear());
        assertEquals(4,snap.cards().get(id).health);
    }
    @Test public void typedMoveAndDamageAreStagedBeforeAtomicPublication() {
        try(Game game=new Game()) {
            UUID id=UUID.randomUUID(),owner=UUID.randomUUID();
            EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
            game.executeAction(()->{
                game.initializeCardStaging(new StagedCardState.Snapshot(Collections.singletonMap(id,
                        new StagedCardState.CardValue(owner,"Play",6))));
                StagedCardState tx=game.beginCardStaging();
                tx.apply(new TypedAttempts.DealDamage(EventId.fresh(),null,cause,owner,null,id,2,false));
                tx.apply(new TypedAttempts.MoveCard(EventId.fresh(),null,cause,owner,id,"Play","Hand"));
                assertEquals(6,game.cardStagingSnapshot().cards().get(id).health);
                game.publishCardStaging(tx,s->assertEquals(4,s.cards().get(id).health));
                assertEquals("Hand",game.cardStagingSnapshot().cards().get(id).zone);
            }).join();
        }
    }
    @Test public void wrongControllerTypedMoveCannotPublish() {
        try(Game game=new Game()) {
            UUID id=UUID.randomUUID(),owner=UUID.randomUUID();
            EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
            game.executeAction(()->{
                game.initializeCardStaging(new StagedCardState.Snapshot(Collections.singletonMap(id,
                        new StagedCardState.CardValue(owner,"Play",6))));
                StagedCardState tx=game.beginCardStaging();
                assertThrows(IllegalArgumentException.class,()->tx.apply(new TypedAttempts.MoveCard(
                        EventId.fresh(),null,cause,UUID.randomUUID(),id,"Play","Hand")));
                tx.abort();
                assertEquals("Play",game.cardStagingSnapshot().cards().get(id).zone);
            }).join();
        }
    }
    @Test public void unsupportedTypedAttemptFailsClosed() {
        try(Game game=new Game()) {
            EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
            game.executeAction(()->{
                StagedCardState tx=game.beginCardStaging();
                assertThrows(IllegalArgumentException.class,()->tx.apply(new TypedAttempts.DrawOne(
                        EventId.fresh(),null,cause,UUID.randomUUID())));
                tx.abort();
            }).join();
        }
    }

    @Test public void caughtInvalidLaterTypedChildCannotPublishEarlierSibling() {
        try(Game game=new Game()) {
            UUID id=UUID.randomUUID(),owner=UUID.randomUUID();
            EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
            game.executeAction(()->{
                game.initializeCardStaging(new StagedCardState.Snapshot(Collections.singletonMap(id,
                        new StagedCardState.CardValue(owner,"Play",5))));
                StagedCardState tx=game.beginCardStaging();
                tx.apply(new TypedAttempts.DealDamage(EventId.fresh(),null,cause,owner,null,id,2,false));
                assertThrows(IllegalArgumentException.class,()->tx.apply(new TypedAttempts.MoveCard(
                        EventId.fresh(),null,cause,owner,id,"Deck","Hand")));
                assertThrows(IllegalStateException.class,tx::preview);
                assertThrows(IllegalStateException.class,()->game.publishCardStaging(tx,s->{}));
                tx.abort();
                assertEquals(5,game.cardStagingSnapshot().cards().get(id).health);
            }).join();
        }
    }
    @Test public void unsupportedTypedChildPoisonsStagingEvenWhenCaught() {
        try(Game game=new Game()) {
            game.executeAction(()->{
                StagedCardState tx=game.beginCardStaging();
                EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
                assertThrows(IllegalArgumentException.class,()->tx.apply(new TypedAttempts.DrawOne(
                        EventId.fresh(),null,cause,UUID.randomUUID())));
                assertThrows(IllegalStateException.class,()->game.publishCardStaging(tx,s->{}));
                tx.abort();
                assertTrue(game.cardStagingSnapshot().cards().isEmpty());
            }).join();
        }
    }

    @Test public void caughtDirectMoveFailureCannotPublishEarlierDamage() {
        try(Game game=new Game()) {
            UUID id=UUID.randomUUID(),owner=UUID.randomUUID();
            game.executeAction(()->{
                game.initializeCardStaging(new StagedCardState.Snapshot(Collections.singletonMap(id,
                        new StagedCardState.CardValue(owner,"Play",5))));
                StagedCardState tx=game.beginCardStaging();
                tx.damage(id,2);
                assertThrows(IllegalArgumentException.class,()->tx.move(id,"Deck","Hand"));
                assertThrows(IllegalStateException.class,()->game.publishCardStaging(tx,s->{}));
                tx.abort();
                assertEquals(5,game.cardStagingSnapshot().cards().get(id).health);
            }).join();
        }
    }
    @Test public void caughtDirectDamageFailureCannotPublishEarlierMove() {
        try(Game game=new Game()) {
            UUID id=UUID.randomUUID(),owner=UUID.randomUUID();
            game.executeAction(()->{
                game.initializeCardStaging(new StagedCardState.Snapshot(Collections.singletonMap(id,
                        new StagedCardState.CardValue(owner,"Play",5))));
                StagedCardState tx=game.beginCardStaging();
                tx.move(id,"Play","Hand");
                assertThrows(IllegalArgumentException.class,()->tx.damage(id,6));
                assertThrows(IllegalStateException.class,tx::preview);
                tx.abort();
                assertEquals("Play",game.cardStagingSnapshot().cards().get(id).zone);
            }).join();
        }
    }

}
