package com.visitor.game.events;

import com.visitor.game.parts.Game;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class GameTypedCardOperationTest {
    private final EventCause cause=new EventCause(EventCause.Kind.RULE,null,null);
    @Test public void moveAndDamagePublishAsSingleRoot() {
        try(Game game=new Game()) {
            UUID card=UUID.randomUUID(),owner=UUID.randomUUID();
            game.executeAction(()->game.initializeCardStaging(new StagedCardState.Snapshot(
                    Collections.singletonMap(card,new StagedCardState.CardValue(owner,"Play",5))))).join();
            game.executeStagedCardAttempts(Arrays.asList(
                    new TypedAttempts.DealDamage(EventId.fresh(),null,cause,owner,null,card,2,false),
                    new TypedAttempts.MoveCard(EventId.fresh(),null,cause,owner,card,"Play","Hand")),
                    s->assertEquals(3,s.cards().get(card).health)).join();
            assertEquals("Hand",game.cardStagingSnapshot().cards().get(card).zone);
        }
    }
    @Test public void laterInvalidMoveAbortsEarlierDamage() {
        try(Game game=new Game()) {
            UUID card=UUID.randomUUID(),owner=UUID.randomUUID();
            game.executeAction(()->game.initializeCardStaging(new StagedCardState.Snapshot(
                    Collections.singletonMap(card,new StagedCardState.CardValue(owner,"Play",5))))).join();
            assertThrows(CompletionException.class,()->game.executeStagedCardAttempts(Arrays.asList(
                    new TypedAttempts.DealDamage(EventId.fresh(),null,cause,owner,null,card,2,false),
                    new TypedAttempts.MoveCard(EventId.fresh(),null,cause,owner,card,"Deck","Hand")),
                    s->{}).join());
            assertEquals(5,game.cardStagingSnapshot().cards().get(card).health);
            assertEquals("Play",game.cardStagingSnapshot().cards().get(card).zone);
        }
    }
    @Test public void unsupportedDrawFailsClosedWithoutMutation() {
        try(Game game=new Game()) {
            UUID player=UUID.randomUUID();
            assertThrows(CompletionException.class,()->game.executeStagedCardAttempts(
                    Collections.singletonList(new TypedAttempts.DrawOne(EventId.fresh(),null,cause,player)),
                    s->{}).join());
            assertTrue(game.cardStagingSnapshot().cards().isEmpty());
        }
    }
    @Test public void failedValidationNeverPublishes() {
        try(Game game=new Game()) {
            assertThrows(CompletionException.class,()->game.executeStagedCardAttempts(
                    Collections.emptyList(),s->{throw new IllegalArgumentException("invalid");}).join());
            assertTrue(game.cardStagingSnapshot().cards().isEmpty());
        }
    }
    @Test public void typedOperationsSerializeOnMatchWorker() {
        try(Game game=new Game()) {
            AtomicInteger validated=new AtomicInteger();
            game.executeStagedCardAttempts(Collections.emptyList(),s->validated.incrementAndGet()).join();
            game.executeStagedCardAttempts(Collections.emptyList(),s->validated.incrementAndGet()).join();
            assertEquals(2,validated.get());
        }
    }
    @Test public void invalidAttemptListFailsBeforeQueueing() {
        try(Game game=new Game()) {
            assertThrows(IllegalArgumentException.class,()->game.executeStagedCardAttempts(
                    Arrays.asList((EventAttempt)null),s->{}));
        }
    }
    @Test public void duplicateAttemptIdentityFailsBeforeQueueing() {
        try(Game game=new Game()) {
            UUID owner=UUID.randomUUID(),card=UUID.randomUUID();
            EventId id=EventId.fresh();
            TypedAttempts.DealDamage first=new TypedAttempts.DealDamage(id,null,cause,owner,null,card,1,false);
            TypedAttempts.DealDamage second=new TypedAttempts.DealDamage(id,null,cause,owner,null,card,1,false);
            assertThrows(IllegalArgumentException.class,()->game.executeStagedCardAttempts(
                    Arrays.asList(first,second),s->{}));
            assertTrue(game.cardStagingSnapshot().cards().isEmpty());
        }
    }

    @Test public void committedAttemptCannotReplayAcrossBatches() {
        try(Game game=new Game()) {
            UUID owner=UUID.randomUUID(),card=UUID.randomUUID();
            game.executeAction(()->game.initializeCardStaging(new StagedCardState.Snapshot(
                    Collections.singletonMap(card,new StagedCardState.CardValue(owner,"Play",5))))).join();
            TypedAttempts.DealDamage attempt=new TypedAttempts.DealDamage(EventId.fresh(),null,cause,
                    owner,null,card,1,false);
            game.executeStagedCardAttempts(Collections.singletonList(attempt),s->{}).join();
            assertThrows(CompletionException.class,()->game.executeStagedCardAttempts(
                    Collections.singletonList(attempt),s->{}).join());
            assertEquals(4,game.cardStagingSnapshot().cards().get(card).health);
        }
    }
    @Test public void rejectedBatchDoesNotConsumeAttemptIdentity() {
        try(Game game=new Game()) {
            UUID owner=UUID.randomUUID(),card=UUID.randomUUID();
            game.executeAction(()->game.initializeCardStaging(new StagedCardState.Snapshot(
                    Collections.singletonMap(card,new StagedCardState.CardValue(owner,"Play",5))))).join();
            TypedAttempts.DealDamage attempt=new TypedAttempts.DealDamage(EventId.fresh(),null,cause,
                    owner,null,card,1,false);
            assertThrows(CompletionException.class,()->game.executeStagedCardAttempts(
                    Collections.singletonList(attempt),s->{throw new IllegalArgumentException("reject");}).join());
            game.executeStagedCardAttempts(Collections.singletonList(attempt),s->{}).join();
            assertEquals(4,game.cardStagingSnapshot().cards().get(card).health);
        }
    }

    @Test public void childBeforeParentRejectedWithoutQueueing() {
        try(Game game=new Game()) {
            UUID owner=UUID.randomUUID(),card=UUID.randomUUID();
            EventId parent=EventId.fresh(),child=EventId.fresh();
            TypedAttempts.DealDamage first=new TypedAttempts.DealDamage(parent,null,cause,owner,null,card,1,false);
            TypedAttempts.DealDamage second=new TypedAttempts.DealDamage(child,parent,cause,owner,null,card,1,false);
            assertThrows(IllegalArgumentException.class,()->game.executeStagedCardAttempts(
                    Arrays.asList(second,first),s->{}));
            assertTrue(game.cardStagingSnapshot().cards().isEmpty());
        }
    }
    @Test public void cyclicParentReferencesRejectedBeforeQueueing() {
        try(Game game=new Game()) {
            UUID owner=UUID.randomUUID(),card=UUID.randomUUID();
            EventId a=EventId.fresh(),b=EventId.fresh();
            TypedAttempts.DealDamage first=new TypedAttempts.DealDamage(a,b,cause,owner,null,card,1,false);
            TypedAttempts.DealDamage second=new TypedAttempts.DealDamage(b,a,cause,owner,null,card,1,false);
            assertThrows(IllegalArgumentException.class,()->game.executeStagedCardAttempts(
                    Arrays.asList(first,second),s->{}));
        }
    }
    @Test public void orderedParentChildStagesAndCommits() {
        try(Game game=new Game()) {
            UUID owner=UUID.randomUUID(),card=UUID.randomUUID();
            game.executeAction(()->game.initializeCardStaging(new StagedCardState.Snapshot(
                    Collections.singletonMap(card,new StagedCardState.CardValue(owner,"Play",5))))).join();
            EventId parent=EventId.fresh();
            game.executeStagedCardAttempts(Arrays.asList(
                    new TypedAttempts.DealDamage(parent,null,cause,owner,null,card,1,false),
                    new TypedAttempts.DealDamage(EventId.fresh(),parent,cause,owner,null,card,2,false)),
                    s->assertEquals(2,s.cards().get(card).health)).join();
            assertEquals(2,game.cardStagingSnapshot().cards().get(card).health);
        }
    }
    @Test public void externalParentIdentityDoesNotRequireInBatchAncestor() {
        try(Game game=new Game()) {
            UUID owner=UUID.randomUUID(),card=UUID.randomUUID();
            game.executeAction(()->game.initializeCardStaging(new StagedCardState.Snapshot(
                    Collections.singletonMap(card,new StagedCardState.CardValue(owner,"Play",3))))).join();
            game.executeStagedCardAttempts(Collections.singletonList(
                    new TypedAttempts.DealDamage(EventId.fresh(),EventId.fresh(),cause,owner,null,card,1,false)),
                    s->{}).join();
            assertEquals(2,game.cardStagingSnapshot().cards().get(card).health);
        }
    }

}
