package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;
import com.visitor.game.events.TypedFacts;

import com.visitor.card.Card;
import java.util.Arrays;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real match-worker checks for the authoritative Deck-to-Hand batch boundary. */
public class GameInactiveZoneTransactionTest {
    @Test public void transfersRealCardsTogetherOnOwnerWorker() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            int before=f.player.hand.size();
            f.game.executeAction(()->f.game.transferDeckCardsAtomically(
                    f.player.getId(),Arrays.asList(first.getId(),second.getId()))).join();
            assertEquals(before+2,f.player.hand.size());
            assertFalse(f.player.deck.contains(first));
            assertFalse(f.player.deck.contains(second));
            assertEquals(Base.Zone.Hand,first.zone);
            assertEquals(Base.Zone.Hand,second.zone);
        }
    }
    @Test public void invalidLaterChildLeavesEarlierRealCardUnchanged() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            java.util.List<Card> before=new java.util.ArrayList<>(f.player.deck);
            int handBefore=f.player.hand.size();
            assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                    ()->f.game.transferDeckCardsAtomically(f.player.getId(),
                            Arrays.asList(first.getId(),UUID.randomUUID()))).join());
            assertEquals(before,new java.util.ArrayList<>(f.player.deck));
            assertEquals(handBefore,f.player.hand.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }
    @Test public void rejectsDuplicateIdsAndNonOwnerExecution() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            assertThrows(IllegalStateException.class,()->f.game.transferDeckCardsAtomically(
                    f.player.getId(),java.util.Collections.singletonList(first.getId())));
            assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                    ()->f.game.transferDeckCardsAtomically(f.player.getId(),
                            Arrays.asList(first.getId(),first.getId()))).join());
            assertTrue(f.player.deck.contains(first));
        }
    }
    @Test public void productionCountDrawRoutesThroughOwnerBatch() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            int handBefore=f.player.hand.size();
            f.game.executeAction(()->{
                com.visitor.helpers.Arraylist<UUID> ids=f.game.draw(f.player.getId(),2);
                assertEquals(Arrays.asList(first.getId(),second.getId()),ids);
            }).join();
            assertEquals(handBefore+2,f.player.hand.size());
            assertEquals(Base.Zone.Hand,first.zone);
            assertEquals(Base.Zone.Hand,second.zone);
        }
    }

    @Test public void productionCountDrawInvalidLaterCardDoesNotMoveEarlier() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            Base.Zone original=second.zone;
            second.zone=Base.Zone.Hand;
            java.util.List<Card> deckBefore=new java.util.ArrayList<>(f.player.deck);
            int handBefore=f.player.hand.size();
            try {
                assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                        ()->f.game.draw(f.player.getId(),2)).join());
                assertEquals(deckBefore,new java.util.ArrayList<>(f.player.deck));
                assertEquals(handBefore,f.player.hand.size());
                assertEquals(Base.Zone.Deck,first.zone);
            } finally {second.zone=original;}
        }
    }

    @Test public void committedFactsAppearOnlyAfterSuccessfulAuthoritativeBatch() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            f.game.executeAction(()->{
                int baseline=f.game.committedDrawFacts().size();
                assertEquals(10,baseline);
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsAtomically(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID())));
                assertEquals(baseline,f.game.committedDrawFacts().size());
                f.game.transferDeckCardsAtomically(f.player.getId(),
                        Arrays.asList(first.getId(),second.getId()));
                java.util.List<com.visitor.game.events.EventFact> facts=f.game.committedDrawFacts();
                assertEquals(baseline+2,facts.size());
                assertEquals(baseline,facts.get(baseline).sequence());
                assertEquals(baseline+1,facts.get(baseline+1).sequence());
                assertEquals(first.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)facts.get(baseline)).cardId());
                assertEquals(second.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)facts.get(baseline+1)).cardId());
            }).join();
        }
    }

    @Test public void coordinatorFrameIsInvisibleUntilCompleteBatchCommits() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            f.game.executeAction(()->{
                int baseline=f.game.committedDrawFrames().size();
                assertEquals(1,baseline);
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsAtomically(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID())));
                assertEquals(baseline,f.game.committedDrawFrames().size());
                f.game.transferDeckCardsAtomically(f.player.getId(),
                        Arrays.asList(first.getId(),second.getId()));
                java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame> frames =
                        f.game.committedDrawFrames();
                assertEquals(baseline+1,frames.size());
                com.visitor.game.events.EventCoordinator.ActionFrame committed=frames.get(baseline);
                assertTrue(committed.isClosed());
                assertEquals(2,committed.outcomes().size());
                assertEquals(2,committed.facts().size());
                assertEquals(first.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)
                        committed.facts().get(0)).cardId());
                assertEquals(second.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)
                        committed.facts().get(1)).cardId());
            }).join();
        }
    }

    @Test public void depthFirstExpandedDrawCommitsAllChildrenTogether() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.RULE,null,null);
            com.visitor.game.events.TypedAttempts.DrawOne root=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,f.player.getId());
            final int[] baseline=new int[1];
            f.game.executeAction(()->{
                baseline[0]=f.game.committedDrawFacts().size();
                f.game.executeExpandedDrawAtomically(root,(attempt,lineage)->{
                    if(attempt==root)return com.visitor.game.events.ReplacementChildContinuation.Outcome.expand(
                            Arrays.asList(
                                new com.visitor.game.events.TypedAttempts.DrawOne(
                                    com.visitor.game.events.EventId.fresh(),root.id(),cause,f.player.getId()),
                                new com.visitor.game.events.TypedAttempts.DrawOne(
                                    com.visitor.game.events.EventId.fresh(),root.id(),cause,f.player.getId())),
                            lineage);
                    return com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(attempt,lineage);
                });
            }).join();
            assertEquals(Base.Zone.Hand,first.zone);
            assertEquals(Base.Zone.Hand,second.zone);
            f.game.executeAction(()->assertEquals(baseline[0]+2,f.game.committedDrawFacts().size())).join();
        }
    }

    @Test public void failedExpandedLaterChildCannotMutateLiveDeckOrPublishFacts() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            int handBefore=f.player.hand.size();
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.RULE,null,null);
            com.visitor.game.events.TypedAttempts.DrawOne root=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,f.player.getId());
            final int[] baseline=new int[1];
            f.game.executeAction(()->baseline[0]=f.game.committedDrawFacts().size()).join();
            assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                    ()->f.game.executeExpandedDrawAtomically(root,(attempt,lineage)->{
                        if(attempt==root)return com.visitor.game.events.ReplacementChildContinuation.Outcome.expand(
                                Arrays.asList(
                                    new com.visitor.game.events.TypedAttempts.DrawOne(
                                        com.visitor.game.events.EventId.fresh(),root.id(),cause,f.player.getId()),
                                    new com.visitor.game.events.TypedAttempts.DrawOne(
                                        com.visitor.game.events.EventId.fresh(),root.id(),cause,UUID.randomUUID())),
                                lineage);
                        return com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(attempt,lineage);
                    })).join());
            assertTrue(f.player.deck.contains(first));
            assertEquals(Base.Zone.Deck,first.zone);
            assertEquals(handBefore,f.player.hand.size());
            f.game.executeAction(()->assertEquals(baseline[0],f.game.committedDrawFacts().size())).join();
        }
    }

    @Test public void registeredDrawUsesCoordinatorAndRejectsReplay() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.RULE,null,null);
            com.visitor.game.events.TypedAttempts.DrawOne root=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,f.player.getId());
            com.visitor.game.events.EventFoundation.Registry registry=new com.visitor.game.events.EventFoundation.Registry();
            com.visitor.game.events.OptionalReplacementPreferences preferences=
                    new com.visitor.game.events.OptionalReplacementPreferences(registry);
            int deckBefore=f.player.deck.size();
            f.game.executeAction(()->{
                int baseline=f.game.committedDrawFacts().size();
                f.game.executeRegisteredDrawAtomically(root,registry,
                        java.util.Collections.emptyList(),preferences,id->null);
                assertEquals(baseline+1,f.game.committedDrawFacts().size());
                assertThrows(IllegalStateException.class,()->f.game.executeRegisteredDrawAtomically(
                        root,registry,java.util.Collections.emptyList(),preferences,id->null));
                assertEquals(baseline+1,f.game.committedDrawFacts().size());
            }).join();
            assertEquals(deckBefore-1,f.player.deck.size());
        }
    }

    @Test public void failedExpandedDrawCanRetrySameRoot() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.RULE,null,null);
            com.visitor.game.events.TypedAttempts.DrawOne root=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,f.player.getId());
            f.game.executeAction(()->{
                int baseline=f.game.committedDrawFacts().size();
                assertThrows(IllegalArgumentException.class,()->f.game.executeExpandedDrawAtomically(
                        root,(attempt,lineage)->{
                            if(attempt==root)return com.visitor.game.events.ReplacementChildContinuation.Outcome.expand(
                                java.util.Collections.singletonList(new com.visitor.game.events.TypedAttempts.DrawOne(
                                    com.visitor.game.events.EventId.fresh(),root.id(),cause,UUID.randomUUID())),
                                lineage);
                            return com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(attempt,lineage);
                        }));
                assertEquals(baseline,f.game.committedDrawFacts().size());
                f.game.executeExpandedDrawAtomically(root,(attempt,lineage)->
                        com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(attempt,lineage));
                assertEquals(baseline+1,f.game.committedDrawFacts().size());
            }).join();
        }
    }

    @Test public void registeredMandatoryExpansionCommitsTwoRealDraws() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            Card sourceCard=f.play(new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.RULE,null,null);
            com.visitor.game.events.TypedAttempts.DrawOne root=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,f.player.getId());
            UUID ability=UUID.randomUUID(),source=sourceCard.getId();
            com.visitor.game.events.SourceSnapshot sourceSnap=new com.visitor.game.events.SourceSnapshot(
                    source,f.player.getId(),Base.Zone.Play.name(),sourceCard.getBattlefieldGeneration());
            com.visitor.game.events.EventFoundation.Registry registry=new com.visitor.game.events.EventFoundation.Registry();
            registry.register(ability,sourceSnap,true);
            com.visitor.game.events.EventAbilities.Replacement<com.visitor.game.events.TypedAttempts.DrawOne> replacement=
                    new com.visitor.game.events.EventAbilities.Replacement<com.visitor.game.events.TypedAttempts.DrawOne>() {
                public UUID id(){return ability;}
                public UUID sourceCardId(){return source;}
                public com.visitor.game.events.EventAbility.SourcePolicy sourcePolicy(){
                    return com.visitor.game.events.EventAbility.SourcePolicy.WHILE_IN_PLAY;}
                public Class<com.visitor.game.events.TypedAttempts.DrawOne> attemptType(){
                    return com.visitor.game.events.TypedAttempts.DrawOne.class;}
                public boolean applies(com.visitor.game.events.TypedAttempts.DrawOne a,
                        com.visitor.game.events.EventAbilities.RulesView v){return true;}
                public com.visitor.game.events.ReplacementResult propose(
                        com.visitor.game.events.TypedAttempts.DrawOne a,
                        com.visitor.game.events.EventAbilities.RulesView v){
                    return com.visitor.game.events.ReplacementResult.expand(Arrays.asList(
                            new com.visitor.game.events.TypedAttempts.DrawOne(
                                    com.visitor.game.events.EventId.fresh(),a.id(),cause,f.player.getId()),
                            new com.visitor.game.events.TypedAttempts.DrawOne(
                                    com.visitor.game.events.EventId.fresh(),a.id(),cause,f.player.getId())));
                }
            };
            final int[] baseline=new int[1];
            f.game.executeAction(()->{
                baseline[0]=f.game.committedDrawFacts().size();
                f.game.executeRegisteredDrawAtomically(root,registry,
                        java.util.Collections.singletonList(
                                new com.visitor.game.events.MixedReplacementResolver.Binding(replacement,false)),
                        new com.visitor.game.events.OptionalReplacementPreferences(registry),
                        id->source.equals(id)?sourceSnap:null);
            }).join();
            assertEquals(Base.Zone.Hand,first.zone);
            assertEquals(Base.Zone.Hand,second.zone);
            f.game.executeAction(()->assertEquals(baseline[0]+2,f.game.committedDrawFacts().size())).join();
        }
    }

    @Test public void replayedExpandedChildCannotCommitUnderNewRoot() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.RULE,null,null);
            UUID owner=f.player.getId();
            com.visitor.game.events.TypedAttempts.DrawOne root1=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,owner);
            com.visitor.game.events.TypedAttempts.DrawOne root2=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,owner);
            com.visitor.game.events.EventId reused=com.visitor.game.events.EventId.fresh();
            f.game.executeAction(()->{
                f.game.executeExpandedDrawAtomically(root1,(attempt,lineage)->{
                    if(attempt==root1)return com.visitor.game.events.ReplacementChildContinuation.Outcome.expand(
                            java.util.Collections.singletonList(new com.visitor.game.events.TypedAttempts.DrawOne(
                                    reused,root1.id(),cause,owner)),lineage);
                    return com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(attempt,lineage);
                });
                int deckBefore=f.player.deck.size(),factsBefore=f.game.committedDrawFacts().size();
                assertThrows(IllegalStateException.class,()->f.game.executeExpandedDrawAtomically(
                        root2,(attempt,lineage)->{
                            if(attempt==root2)return com.visitor.game.events.ReplacementChildContinuation.Outcome.expand(
                                    java.util.Collections.singletonList(new com.visitor.game.events.TypedAttempts.DrawOne(
                                            reused,root2.id(),cause,owner)),lineage);
                            return com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(attempt,lineage);
                        }));
                assertEquals(deckBefore,f.player.deck.size());
                assertEquals(factsBefore,f.game.committedDrawFacts().size());
            }).join();
        }
    }

    @Test public void typedDrawTriggerCapturesOnlyAfterCommittedFacts() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            Card observerCard=f.play(new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            UUID abilityId=UUID.randomUUID(),sourceId=observerCard.getId();
            com.visitor.game.events.SourceSnapshot source=
                    new com.visitor.game.events.SourceSnapshot(
                            sourceId,f.player.getId(),Base.Zone.Play.name(),observerCard.getBattlefieldGeneration());
            com.visitor.game.events.EventAbilities.Trigger<com.visitor.game.events.TypedFacts.CardDrawn> trigger=
                    new com.visitor.game.events.EventAbilities.Trigger<com.visitor.game.events.TypedFacts.CardDrawn>() {
                public UUID id(){return abilityId;}
                public UUID sourceCardId(){return sourceId;}
                public com.visitor.game.events.EventAbility.SourcePolicy sourcePolicy(){
                    return com.visitor.game.events.EventAbility.SourcePolicy.WHILE_IN_PLAY;}
                public Class<com.visitor.game.events.TypedFacts.CardDrawn> factType(){
                    return com.visitor.game.events.TypedFacts.CardDrawn.class;}
                public boolean matches(com.visitor.game.events.TypedFacts.CardDrawn fact,
                        com.visitor.game.events.SourceSnapshot s){return true;}
                public com.visitor.game.events.EventAbilities.CapturedTrigger capture(
                        com.visitor.game.events.TypedFacts.CardDrawn fact,
                        com.visitor.game.events.SourceSnapshot s){
                    return new com.visitor.game.events.EventAbilities.CapturedTrigger(abilityId,s,fact);
                }
            };
            f.game.executeAction(()->{
                f.game.registerTypedDrawTrigger(trigger,source);
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsAtomically(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID())));
                assertTrue(f.game.committedDrawTriggerCaptures().isEmpty());
                f.game.transferDeckCardsAtomically(f.player.getId(),
                        java.util.Collections.singletonList(first.getId()));
                assertEquals(1,f.game.committedDrawTriggerCaptures().size());
                assertEquals(abilityId,f.game.committedDrawTriggerCaptures().get(0).abilityId());
            }).join();
        }
    }

    @Test public void rejectedTriggerCaptureCannotPublishLiveDrawOrFacts() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            Card observerCard=f.play(new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            UUID abilityId=UUID.randomUUID(),sourceId=observerCard.getId();
            com.visitor.game.events.SourceSnapshot source=
                    new com.visitor.game.events.SourceSnapshot(
                            sourceId,f.player.getId(),Base.Zone.Play.name(),observerCard.getBattlefieldGeneration());
            com.visitor.game.events.EventAbilities.Trigger<com.visitor.game.events.TypedFacts.CardDrawn> rejecting=
                    new com.visitor.game.events.EventAbilities.Trigger<com.visitor.game.events.TypedFacts.CardDrawn>() {
                public UUID id(){return abilityId;}
                public UUID sourceCardId(){return sourceId;}
                public com.visitor.game.events.EventAbility.SourcePolicy sourcePolicy(){
                    return com.visitor.game.events.EventAbility.SourcePolicy.WHILE_IN_PLAY;}
                public Class<com.visitor.game.events.TypedFacts.CardDrawn> factType(){
                    return com.visitor.game.events.TypedFacts.CardDrawn.class;}
                public boolean matches(com.visitor.game.events.TypedFacts.CardDrawn fact,
                        com.visitor.game.events.SourceSnapshot s){return true;}
                public com.visitor.game.events.EventAbilities.CapturedTrigger capture(
                        com.visitor.game.events.TypedFacts.CardDrawn fact,
                        com.visitor.game.events.SourceSnapshot s){
                    throw new IllegalStateException("Capture rejected");
                }
            };
            int handBefore=f.player.hand.size(),deckBefore=f.player.deck.size();
            f.game.executeAction(()->{
                int factsBefore=f.game.committedDrawFacts().size();
                int framesBefore=f.game.committedDrawFrames().size();
                f.game.registerTypedDrawTrigger(rejecting,source);
                assertThrows(IllegalStateException.class,()->f.game.transferDeckCardsAtomically(
                        f.player.getId(),java.util.Collections.singletonList(first.getId())));
                assertEquals(factsBefore,f.game.committedDrawFacts().size());
                assertEquals(framesBefore,f.game.committedDrawFrames().size());
                assertTrue(f.game.committedDrawTriggerCaptures().isEmpty());
            }).join();
            assertEquals(deckBefore,f.player.deck.size());
            assertEquals(handBefore,f.player.hand.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void authoritativeDrawAndLegacyEventsCommitTogether() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            com.visitor.game.events.EventFact event=TestFacts.turnStart(f.player.getId());
            f.game.executeAction(()->{
                int queueBefore=f.game.liveEventCoordinator().pendingFactCount();
                f.game.transferDeckCardsWithBufferedFacts(f.player.getId(),
                        java.util.Collections.singletonList(first.getId()),
                        java.util.Collections.singletonList(event),false);
                assertEquals(queueBefore+1,f.game.liveEventCoordinator().pendingFactCount());
                assertSame(event,f.game.liveEventCoordinator().pendingFactsView().get(queueBefore));
            }).join();
            assertEquals(Base.Zone.Hand,first.zone);
        }
    }

    @Test public void invalidLaterChildAbortsBufferedLegacyEventsAndLiveDraw() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            int deckBefore=f.player.deck.size(),handBefore=f.player.hand.size();
            f.game.executeAction(()->{
                int queueBefore=f.game.liveEventCoordinator().pendingFactCount();
                int factsBefore=f.game.committedDrawFacts().size();
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsWithBufferedFacts(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID()),
                        java.util.Collections.singletonList(
                                TestFacts.turnStart(f.player.getId())),false));
                assertEquals(queueBefore,f.game.liveEventCoordinator().pendingFactCount());
                assertEquals(factsBefore,f.game.committedDrawFacts().size());
                f.game.beginBufferedFactPublication();
                f.game.abortBufferedFactPublication();
            }).join();
            assertEquals(deckBefore,f.player.deck.size());
            assertEquals(handBefore,f.player.hand.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void combinedEffectOutboxAbortsBothBuffersOnInvalidLaterDraw() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            int deckBefore=f.player.deck.size(),handBefore=f.player.hand.size();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder()
                            .setUpdateGameStateP(com.visitor.protocol.ServerGameMessages.UpdateGameStateP
                                    .newBuilder().setGame(f.game.toGameState(f.player.getId(),false))).build();
            f.game.executeAction(()->{
                int queueBefore=f.game.liveEventCoordinator().pendingFactCount();
                int factsBefore=f.game.committedDrawFacts().size();
                com.visitor.protocol.ServerGameMessages.ServerGameMessage previous=
                        f.game.getLastMessage(f.player.getId());
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsWithBufferedEffects(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID()),
                        java.util.Collections.singletonList(TestFacts.turnStart(f.player.getId())),
                        java.util.Collections.singletonMap(f.player.getId(),message)));
                assertEquals(queueBefore,f.game.liveEventCoordinator().pendingFactCount());
                assertEquals(previous,f.game.getLastMessage(f.player.getId()));
                assertEquals(factsBefore,f.game.committedDrawFacts().size());
                f.game.beginBufferedFactPublication();
                f.game.abortBufferedFactPublication();
                f.game.beginBufferedOutboundMessages();
                f.game.abortBufferedOutboundMessages();
            }).join();
            assertEquals(deckBefore,f.player.deck.size());
            assertEquals(handBefore,f.player.hand.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void expandedDrawFailureDiscardsBothOutwardBuffers() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            int deckBefore=f.player.deck.size(),handBefore=f.player.hand.size();
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.RULE,null,null);
            com.visitor.game.events.TypedAttempts.DrawOne root=new com.visitor.game.events.TypedAttempts.DrawOne(
                    com.visitor.game.events.EventId.fresh(),null,cause,f.player.getId());
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder()
                            .setUpdateGameStateP(com.visitor.protocol.ServerGameMessages.UpdateGameStateP
                                    .newBuilder().setGame(f.game.toGameState(f.player.getId(),false))).build();
            f.game.executeAction(()->{
                int queueBefore=f.game.liveEventCoordinator().pendingFactCount();
                int factsBefore=f.game.committedDrawFacts().size();
                int framesBefore=f.game.committedDrawFrames().size();
                com.visitor.protocol.ServerGameMessages.ServerGameMessage previous=
                        f.game.getLastMessage(f.player.getId());
                assertThrows(IllegalArgumentException.class,()->f.game.executeExpandedDrawWithBufferedEffects(
                        root,(attempt,lineage)->{
                            if(attempt==root)return com.visitor.game.events.ReplacementChildContinuation.Outcome.expand(
                                    Arrays.asList(
                                        new com.visitor.game.events.TypedAttempts.DrawOne(
                                                com.visitor.game.events.EventId.fresh(),root.id(),cause,f.player.getId()),
                                        new com.visitor.game.events.TypedAttempts.DrawOne(
                                                com.visitor.game.events.EventId.fresh(),root.id(),cause,UUID.randomUUID())),
                                    lineage);
                            return com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(attempt,lineage);
                        },java.util.Collections.singletonList(TestFacts.turnStart(f.player.getId())),
                        java.util.Collections.singletonMap(f.player.getId(),message)));
                assertEquals(queueBefore,f.game.liveEventCoordinator().pendingFactCount());
                assertEquals(previous,f.game.getLastMessage(f.player.getId()));
                assertEquals(factsBefore,f.game.committedDrawFacts().size());
                assertEquals(framesBefore,f.game.committedDrawFrames().size());
            }).join();
            assertEquals(deckBefore,f.player.deck.size());
            assertEquals(handBefore,f.player.hand.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void inactiveZoneBatchTransfersActualCardsAndPreservesSourceOrder() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            java.util.List<Card> remainder=new java.util.ArrayList<>(
                    f.player.deck.subList(2,f.player.deck.size()));
            int discardBefore=f.player.discardPile.size();
            f.game.executeAction(()->f.game.transferInactiveCardsAtomically(f.player.getId(),
                    Arrays.asList(first.getId(),second.getId()),
                    Base.Zone.Deck,Base.Zone.Discard_Pile)).join();
            assertEquals(remainder,new java.util.ArrayList<>(f.player.deck));
            assertEquals(discardBefore+2,f.player.discardPile.size());
            assertEquals(Base.Zone.Discard_Pile,first.zone);
            assertEquals(Base.Zone.Discard_Pile,second.zone);
        }
    }

    @Test public void invalidLaterInactiveZoneChildCannotMoveEarlierCard() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            java.util.List<Card> before=new java.util.ArrayList<>(f.player.deck);
            int discardBefore=f.player.discardPile.size();
            assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                    ()->f.game.transferInactiveCardsAtomically(f.player.getId(),
                            Arrays.asList(first.getId(),UUID.randomUUID()),
                            Base.Zone.Deck,Base.Zone.Discard_Pile)).join());
            assertEquals(before,new java.util.ArrayList<>(f.player.deck));
            assertEquals(discardBefore,f.player.discardPile.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void inactiveZoneBoundaryRejectsBattlefieldWithoutMutation() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                    ()->f.game.transferInactiveCardsAtomically(f.player.getId(),
                            java.util.Collections.singletonList(first.getId()),
                            Base.Zone.Deck,Base.Zone.Play)).join());
            assertTrue(f.player.deck.contains(first));
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void inactiveZoneEventBatchRejectsLaterChildWithoutLeakingEvent() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            int deckBefore=f.player.deck.size(),discardBefore=f.player.discardPile.size();
            f.game.executeAction(()->{
                int queueBefore=f.game.liveEventCoordinator().pendingFactCount();
                assertThrows(IllegalArgumentException.class,()->f.game.transferInactiveCardsWithBufferedFacts(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID()),
                        Base.Zone.Deck,Base.Zone.Discard_Pile,
                        java.util.Collections.singletonList(TestFacts.turnStart(f.player.getId()))));
                assertEquals(queueBefore,f.game.liveEventCoordinator().pendingFactCount());
                f.game.beginBufferedFactPublication();
                f.game.abortBufferedFactPublication();
            }).join();
            assertEquals(deckBefore,f.player.deck.size());
            assertEquals(discardBefore,f.player.discardPile.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void inactiveZoneEventBatchPublishesAfterActualCardTransfer() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            com.visitor.game.events.EventFact event=TestFacts.turnStart(f.player.getId());
            f.game.executeAction(()->{
                int before=f.game.liveEventCoordinator().pendingFactCount();
                f.game.transferInactiveCardsWithBufferedFacts(f.player.getId(),
                        java.util.Collections.singletonList(first.getId()),
                        Base.Zone.Deck,Base.Zone.Discard_Pile,java.util.Collections.singletonList(event));
                assertEquals(before+1,f.game.liveEventCoordinator().pendingFactCount());
                assertSame(event,f.game.liveEventCoordinator().pendingFactsView().get(before));
            }).join();
            assertEquals(Base.Zone.Discard_Pile,first.zone);
        }
    }

    @Test public void corruptDuplicateSourceMembershipRejectsWithoutPartialTransfer() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            f.player.deck.add(second);
            try {
                java.util.List<Card> before=new java.util.ArrayList<>(f.player.deck);
                int discardBefore=f.player.discardPile.size();
                assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                        ()->f.game.transferInactiveCardsAtomically(f.player.getId(),
                                Arrays.asList(first.getId(),second.getId()),
                                Base.Zone.Deck,Base.Zone.Discard_Pile)).join());
                assertEquals(before,new java.util.ArrayList<>(f.player.deck));
                assertEquals(discardBefore,f.player.discardPile.size());
                assertEquals(Base.Zone.Deck,first.zone);
                assertEquals(Base.Zone.Deck,second.zone);
            } finally { f.player.deck.remove(f.player.deck.size()-1); }
        }
    }

    @Test public void duplicateSourceMembershipCannotLeakBufferedLegacyEvent() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            f.player.deck.add(first);
            try {
                f.game.executeAction(()->{
                    int queueBefore=f.game.liveEventCoordinator().pendingFactCount();
                    assertThrows(IllegalArgumentException.class,()->f.game.transferInactiveCardsWithBufferedFacts(
                            f.player.getId(),java.util.Collections.singletonList(first.getId()),
                            Base.Zone.Deck,Base.Zone.Discard_Pile,
                            java.util.Collections.singletonList(TestFacts.turnStart(f.player.getId()))));
                    assertEquals(queueBefore,f.game.liveEventCoordinator().pendingFactCount());
                    assertTrue(f.player.discardPile.stream().noneMatch(c->c==first));
                }).join();
                assertEquals(Base.Zone.Deck,first.zone);
            } finally { f.player.deck.remove(f.player.deck.size()-1); }
        }
    }

    @Test public void inactiveZoneDualOutboxRejectsLaterChildWithoutEffects() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            java.util.List<Card> before=new java.util.ArrayList<>(f.player.deck);
            int discardBefore=f.player.discardPile.size();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder()
                    .setUpdateGameStateP(com.visitor.protocol.ServerGameMessages.UpdateGameStateP
                    .newBuilder().setGame(f.game.toGameState(f.player.getId(),false))).build();
            f.game.executeAction(()->{
                int queueBefore=f.game.liveEventCoordinator().pendingFactCount();
                com.visitor.protocol.ServerGameMessages.ServerGameMessage previous=
                        f.game.getLastMessage(f.player.getId());
                assertThrows(IllegalArgumentException.class,()->f.game.transferInactiveCardsWithBufferedEffects(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID()),
                        Base.Zone.Deck,Base.Zone.Discard_Pile,
                        java.util.Collections.singletonList(TestFacts.turnStart(f.player.getId())),
                        java.util.Collections.singletonMap(f.player.getId(),message)));
                assertEquals(queueBefore,f.game.liveEventCoordinator().pendingFactCount());
                assertEquals(previous,f.game.getLastMessage(f.player.getId()));
                f.game.beginBufferedFactPublication();
                f.game.abortBufferedFactPublication();
                f.game.beginBufferedOutboundMessages();
                f.game.abortBufferedOutboundMessages();
            }).join();
            assertEquals(before,new java.util.ArrayList<>(f.player.deck));
            assertEquals(discardBefore,f.player.discardPile.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void inactiveZoneDualOutboxPublishesOnlyAfterRealTransfer() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            com.visitor.game.events.EventFact event=TestFacts.turnStart(f.player.getId());
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder()
                    .setUpdateGameStateP(com.visitor.protocol.ServerGameMessages.UpdateGameStateP
                    .newBuilder().setGame(f.game.toGameState(f.player.getId(),false))).build();
            f.game.executeAction(()->{
                int before=f.game.liveEventCoordinator().pendingFactCount();
                f.game.transferInactiveCardsWithBufferedEffects(f.player.getId(),
                        java.util.Collections.singletonList(first.getId()),
                        Base.Zone.Deck,Base.Zone.Discard_Pile,
                        java.util.Collections.singletonList(event),
                        java.util.Collections.singletonMap(f.player.getId(),message));
                assertEquals(before+1,f.game.liveEventCoordinator().pendingFactCount());
                assertSame(event,f.game.liveEventCoordinator().pendingFactsView().get(before));
                assertEquals(message,f.game.getLastMessage(f.player.getId()));
                assertEquals(Base.Zone.Discard_Pile,first.zone);
            }).join();
        }
    }

    @Test public void inactiveZoneDualOutboxRejectsUnknownRecipientBeforeMutation() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            java.util.List<Card> before=new java.util.ArrayList<>(f.player.deck);
            int discardBefore=f.player.discardPile.size();
            UUID unknown=UUID.randomUUID();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build();
            f.game.executeAction(()->{
                int queued=f.game.liveEventCoordinator().pendingFactCount();
                assertThrows(IllegalArgumentException.class,()->f.game.transferInactiveCardsWithBufferedEffects(
                        f.player.getId(),java.util.Collections.singletonList(first.getId()),
                        Base.Zone.Deck,Base.Zone.Discard_Pile,
                        java.util.Collections.singletonList(TestFacts.turnStart(f.player.getId())),
                        java.util.Collections.singletonMap(unknown,message)));
                assertEquals(queued,f.game.liveEventCoordinator().pendingFactCount());
                assertNull(f.game.getLastMessage(unknown));
            }).join();
            assertEquals(before,new java.util.ArrayList<>(f.player.deck));
            assertEquals(discardBefore,f.player.discardPile.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void drawDualOutboxRejectsUnknownRecipientBeforeCommittedFacts() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            java.util.List<Card> before=new java.util.ArrayList<>(f.player.deck);
            int handBefore=f.player.hand.size();
            UUID unknown=UUID.randomUUID();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build();
            f.game.executeAction(()->{
                int queued=f.game.liveEventCoordinator().pendingFactCount();
                int facts=f.game.committedDrawFacts().size();
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsWithBufferedEffects(
                        f.player.getId(),java.util.Collections.singletonList(first.getId()),
                        java.util.Collections.singletonList(TestFacts.turnStart(f.player.getId())),
                        java.util.Collections.singletonMap(unknown,message)));
                assertEquals(queued,f.game.liveEventCoordinator().pendingFactCount());
                assertEquals(facts,f.game.committedDrawFacts().size());
                assertNull(f.game.getLastMessage(unknown));
            }).join();
            assertEquals(before,new java.util.ArrayList<>(f.player.deck));
            assertEquals(handBefore,f.player.hand.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }

    @Test public void restrictedNonlethalDamageBatchRejectsInvalidLaterTargetWithoutHealthOrEvents() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            int health=target.getHealth(),shield=target.getShield();
            f.game.executeAction(()->{
                int queue=f.game.liveEventCoordinator().pendingFactCount();
                assertThrows(IllegalArgumentException.class,()->f.game.dealNonlethalCardDamageAtomically(
                        source.getId(),Arrays.asList(target.getId(),UUID.randomUUID()),1));
                assertEquals(queue,f.game.liveEventCoordinator().pendingFactCount());
            }).join();
            assertEquals(health,target.getHealth());
            assertEquals(shield,target.getShield());
        }
    }

    @Test public void restrictedNonlethalDamageBatchCommitsRealHealthAndEvents() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            int health=target.getHealth(),shield=target.getShield();
            // One point is safely nonlethal only when the unit has spare Health.
            assertTrue(health>1);
            f.game.executeAction(()->f.game.dealNonlethalCardDamageAtomically(
                    source.getId(),java.util.Collections.singletonList(target.getId()),1)).join();
            assertEquals(health-(shield>0?0:1),target.getHealth());
            assertEquals(Math.max(0,shield-1),target.getShield());
        }
    }

    @Test public void restrictedDamageRejectsDetachedSourceBeforeMutation() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            int before=target.getHealth();
            f.player.playArea.remove(source);
            try {
                f.game.executeAction(()->{
                    int events=f.game.liveEventCoordinator().pendingFactCount();
                    assertThrows(IllegalArgumentException.class,()->f.game.dealNonlethalCardDamageAtomically(
                            source.getId(),java.util.Collections.singletonList(target.getId()),1));
                    assertEquals(events,f.game.liveEventCoordinator().pendingFactCount());
                }).join();
                assertEquals(before,target.getHealth());
            } finally {f.player.playArea.add(source);}
        }
    }

    @Test public void restrictedDamageRejectsDuplicateLaterTargetMembershipAtomically() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant first=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            com.visitor.sets.base.CinderMilitant second=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            first.addAttackAndHealth(0,3,false);
            second.addAttackAndHealth(0,3,false);
            int before=first.getHealth();
            f.opponent.playArea.add(second);
            try {
                f.game.executeAction(()->{
                    int events=f.game.liveEventCoordinator().pendingFactCount();
                    assertThrows(IllegalArgumentException.class,()->f.game.dealNonlethalCardDamageAtomically(
                            source.getId(),Arrays.asList(first.getId(),second.getId()),1));
                    assertEquals(events,f.game.liveEventCoordinator().pendingFactCount());
                }).join();
                assertEquals(before,first.getHealth());
            } finally {f.opponent.playArea.remove(f.opponent.playArea.size()-1);}
        }
    }

    @Test public void restrictedDamageAllowsShieldToPreventOtherwiseLethalAmount() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addShield(2,false);
            int health=target.getHealth(),shield=target.getShield();
            assertTrue(health<=2);
            f.game.executeAction(()->f.game.dealNonlethalCardDamageAtomically(
                    source.getId(),java.util.Collections.singletonList(target.getId()),2)).join();
            assertEquals(health,target.getHealth());
            assertEquals(shield-2,target.getShield());
            assertEquals(Base.Zone.Play,target.zone);
        }
    }

    @Test public void restrictedDamageRejectsShieldInsufficientForSurvivalBeforeAnyChild() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant first=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            com.visitor.sets.base.CinderMilitant second=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            first.addAttackAndHealth(0,3,false);
            second.addShield(1,false);
            int health=first.getHealth(),shield=second.getShield();
            f.game.executeAction(()->{
                int events=f.game.liveEventCoordinator().pendingFactCount();
                assertThrows(IllegalArgumentException.class,()->f.game.dealNonlethalCardDamageAtomically(
                        source.getId(),Arrays.asList(first.getId(),second.getId()),2));
                assertEquals(events,f.game.liveEventCoordinator().pendingFactCount());
            }).join();
            assertEquals(health,first.getHealth());
            assertEquals(shield,second.getShield());
        }
    }

    @Test public void damageDualOutboxRejectsInvalidLaterTargetWithoutMessages() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            int health=target.getHealth();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build();
            f.game.executeAction(()->{
                int queued=f.game.liveEventCoordinator().pendingFactCount();
                com.visitor.protocol.ServerGameMessages.ServerGameMessage previous=
                        f.game.getLastMessage(f.player.getId());
                assertThrows(IllegalArgumentException.class,()->f.game.dealNonlethalCardDamageWithBufferedEffects(
                        source.getId(),Arrays.asList(target.getId(),UUID.randomUUID()),1,
                        java.util.Collections.singletonMap(f.player.getId(),message)));
                assertEquals(queued,f.game.liveEventCoordinator().pendingFactCount());
                assertEquals(previous,f.game.getLastMessage(f.player.getId()));
            }).join();
            assertEquals(health,target.getHealth());
        }
    }

    @Test public void damageDualOutboxRejectsUnknownRecipientBeforeMutation() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            int health=target.getHealth();
            UUID unknown=UUID.randomUUID();
            f.game.executeAction(()->{
                int queued=f.game.liveEventCoordinator().pendingFactCount();
                assertThrows(IllegalArgumentException.class,()->f.game.dealNonlethalCardDamageWithBufferedEffects(
                        source.getId(),java.util.Collections.singletonList(target.getId()),1,
                        java.util.Collections.singletonMap(unknown,
                                com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build())));
                assertEquals(queued,f.game.liveEventCoordinator().pendingFactCount());
                assertNull(f.game.getLastMessage(unknown));
            }).join();
            assertEquals(health,target.getHealth());
        }
    }

    @Test public void damageDualOutboxPublishesMessageAfterRealDamage() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            int health=target.getHealth();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build();
            f.game.executeAction(()->f.game.dealNonlethalCardDamageWithBufferedEffects(
                    source.getId(),java.util.Collections.singletonList(target.getId()),1,
                    java.util.Collections.singletonMap(f.player.getId(),message))).join();
            assertEquals(health-1,target.getHealth());
            assertEquals(message,f.game.getLastMessage(f.player.getId()));
        }
    }

    @Test public void damageDualOutboxRejectsNonOwnerBeforeReadingMessages() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            int before=target.getHealth();
            assertThrows(IllegalStateException.class,()->f.game.dealNonlethalCardDamageWithBufferedEffects(
                    source.getId(),java.util.Collections.singletonList(target.getId()),1,
                    java.util.Collections.singletonMap(UUID.randomUUID(),
                            com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build())));
            assertEquals(before,target.getHealth());
        }
    }

    @Test public void damageDualOutboxCopiesCallerMessagesBeforeCommit() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            com.visitor.sets.base.CinderMilitant source=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.player.getId()),f.player);
            com.visitor.sets.base.CinderMilitant target=f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game,f.opponent.getId()),f.opponent);
            target.addAttackAndHealth(0,3,false);
            java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages=
                    new java.util.LinkedHashMap<>();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage first=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build();
            messages.put(f.player.getId(),first);
            f.game.executeAction(()->f.game.dealNonlethalCardDamageWithBufferedEffects(
                    source.getId(),java.util.Collections.singletonList(target.getId()),1,messages)).join();
            messages.clear();
            assertEquals(first,f.game.getLastMessage(f.player.getId()));
            assertEquals(3,target.getHealth());
        }
    }

}
