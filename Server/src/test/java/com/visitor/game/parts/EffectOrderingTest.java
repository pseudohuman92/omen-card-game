package com.visitor.game.parts;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Unit;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;
import com.visitor.sets.base.BarrierDischarge;
import com.visitor.sets.base.CinderMilitant;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static com.visitor.game.parts.Base.Zone.*;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static org.junit.Assert.*;

public class EffectOrderingTest {
    private GameTestFixture f;
    private final List<String> trace=new ArrayList<>();
    @Before public void setUp() { f=new GameTestFixture(); }
    @After public void tearDown() throws Exception { f.close(); }
    private void resolve() { f.game.pass(f.opponent.getId()); f.game.pass(f.player.getId()); }

    @Test public void refreshPrecedesNormalDrawAndOpeningTurnSkipsDraw() throws Exception {
        final List<Integer> energyAtDraw = new ArrayList<>();
        Game observed = new Game() {
            @Override public Arraylist<UUID> draw(UUID playerId, int count) {
                energyAtDraw.add(getPlayerEnergy(playerId));
                return super.draw(playerId, count);
            }
        };
        try (GameTestFixture fixture = new GameTestFixture(observed)) {
            energyAtDraw.clear();
            fixture.player.addMaxEnergy(3);
            fixture.opponent.addMaxEnergy(4);
            fixture.setPhase(Types.Phase.REDRAW, fixture.player.getId(), fixture.player.getId());
            observed.changePhase();
            assertTrue(energyAtDraw.isEmpty());
            assertEquals(3, fixture.player.getEnergy());
            fixture.setPhase(Types.Phase.END, fixture.player.getId(), fixture.player.getId());
            observed.changePhase();
            assertEquals(Arrays.asList(4), energyAtDraw);
            assertEquals(fixture.opponent.getId(), observed.activePlayer);
        }
    }

    @Test public void debtRepaymentOccursAfterRefreshBeforeDrawAndTurnTriggers() throws Exception {
        final List<String> order = new ArrayList<>();
        Game observed = new Game() {
            @Override public Arraylist<UUID> draw(UUID playerId, int count) {
                order.add("draw:" + getPlayerEnergy(playerId) + ":" + getDebtDue(playerId));
                return super.draw(playerId, count);
            }
            @Override protected void onDebtRepaid(UUID playerId, int amount) {
                order.add("repay:" + amount + ":" + getPlayerEnergy(playerId));
                super.onDebtRepaid(playerId, amount);
            }
        };
        try (GameTestFixture fixture = new GameTestFixture(observed)) {
            fixture.opponent.addMaxEnergy(5);
            observed.incurDebt(fixture.opponent.getId(), 3);
            java.lang.reflect.Field turnCount = Base.class.getDeclaredField("turnCount");
            turnCount.setAccessible(true);
            turnCount.setInt(observed, 1);
            fixture.setPhase(Types.Phase.END, fixture.player.getId(), fixture.player.getId());
            observed.changePhase();
            assertEquals(Arrays.asList("repay:3:2", "draw:2:0"), order);
            assertEquals(0, observed.getDebtDue(fixture.opponent.getId()));
        }
    }

    @Test public void failedDebtRepaymentDefeatsBeforeDrawOrBeginEvents() throws Exception {
        final List<String> trace = new ArrayList<>();
        Game observed = new Game() {
            @Override public Arraylist<UUID> draw(UUID playerId, int count) {
                trace.add("draw");
                return super.draw(playerId, count);
            }
            @Override public void gameEnd(UUID playerId, boolean win) {
                assertFalse(win);
                trace.add("defeat:" + playerId);
            }
        };
        try (GameTestFixture fixture = new GameTestFixture(observed)) {
            fixture.opponent.addMaxEnergy(2);
            observed.incurDebt(fixture.opponent.getId(), 3);
            java.lang.reflect.Field turnCount = Base.class.getDeclaredField("turnCount");
            turnCount.setAccessible(true);
            turnCount.setInt(observed, 1);
            fixture.setPhase(Types.Phase.END, fixture.player.getId(), fixture.player.getId());
            observed.changePhase();
            assertEquals(Arrays.asList("defeat:" + fixture.opponent.getId()), trace);
            assertEquals(3, observed.getDebtDue(fixture.opponent.getId()));
            assertEquals(2, fixture.opponent.getEnergy());
            assertEquals(Types.Phase.BEGIN, observed.phase);
        }
    }

    @Test public void multipleDeferredCleanupFailuresRetainOrderAndContinueCleanup() {
        Game game=f.game;
        UUID owner=f.player.getId();
        IllegalStateException first=new IllegalStateException("first cleanup");
        AssertionError second=new AssertionError("second cleanup");
        final int[] completed={0};
        Card firstCard=new Asset(game,"First failure",0,null,"",owner) {
            @Override public void deregister() { super.deregister(); throw first; }
        };
        Card secondCard=new Asset(game,"Second failure",0,null,"",owner) {
            @Override public void deregister() { super.deregister(); throw second; }
        };
        Card lastCard=new Asset(game,"Successful cleanup",0,null,"",owner) {
            @Override public void deregister() { completed[0]++; super.deregister(); }
        };
        for (Card card : Arrays.asList(firstCard,secondCard,lastCard)) {
            f.play(card,f.player);
            card.enterPlay();
        }
        for (Card card : Arrays.asList(firstCard,secondCard,lastCard))
            game.deferDeregisterObserverCard(card);
        IllegalStateException actual=assertThrows(IllegalStateException.class,game::flushFacts);
        assertSame(first,actual);
        assertEquals(1,actual.getSuppressed().length);
        assertSame(second,actual.getSuppressed()[0]);
        assertEquals(1,completed[0]);
        assertTrue(game.liveEventCoordinator().pendingDeregisterView().isEmpty());
        for (Card card : Arrays.asList(firstCard,secondCard,lastCard))
            assertFalse(game.liveEventCoordinator().observerBucketsView().get(owner).contains(card));
    }

    @Test public void deferredCleanupContinuesAfterErrorAndPreservesErrorType() {
        Game game=f.game;
        UUID owner=f.player.getId();
        AssertionError error=new AssertionError("cleanup error");
        final int[] cleaned={0};
        Card failing=new Asset(game,"Error cleanup",0,null,"",owner) {
            @Override public void deregister() {
                super.deregister();
                throw error;
            }
        };
        Card succeeding=new Asset(game,"After error",0,null,"",owner) {
            @Override public void deregister() {
                cleaned[0]++;
                super.deregister();
            }
        };
        f.play(failing,f.player);
        f.play(succeeding,f.player);
        failing.enterPlay();
        succeeding.enterPlay();
        game.deferDeregisterObserverCard(failing);
        game.deferDeregisterObserverCard(succeeding);
        assertSame(error,assertThrows(AssertionError.class,game::flushFacts));
        assertEquals(1,cleaned[0]);
        assertTrue(game.liveEventCoordinator().pendingDeregisterView().isEmpty());
        assertFalse(game.liveEventCoordinator().observerBucketsView().get(owner).contains(succeeding));
    }

    @Test public void dispatchFailureRemainsPrimaryWhenDeferredCleanupAlsoFails() {
        Game game=f.game;
        UUID owner=f.player.getId();
        IllegalStateException primary=new IllegalStateException("dispatch");
        IllegalStateException secondary=new IllegalStateException("cleanup");
        Card watcher=new Asset(game,"Dual failure",0,null,"",owner) {{
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                game.deferDeregisterObserverCard(this);
                throw primary;
            }));
        }
            @Override public void deregister() {
                super.deregister();
                throw secondary;
            }
        };
        f.play(watcher,f.player);
        watcher.enterPlay();
        IllegalStateException actual=assertThrows(IllegalStateException.class,
                () -> game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true));
        assertSame(primary,actual);
        assertEquals(1,actual.getSuppressed().length);
        assertSame(secondary,actual.getSuppressed()[0]);
        assertTrue(game.liveEventCoordinator().pendingDeregisterView().isEmpty());
    }

    @Test public void turnEndFailureStillExpiresTemporaryCheckers() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card watcher=new Asset(game,"Turn-end cleanup",0,null,"",owner) {{
            addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, c -> true, c -> { throw new IllegalStateException("fixture"); }));
        }};
        f.play(watcher,f.player);
        watcher.enterPlay();
        watcher.watchUntilTurnEnd(TypedObserver.onPlayCard(watcher, c -> true, c -> trace.add("temporary")));
        assertThrows(IllegalStateException.class,
                () -> watcher.dispatchFact(TestFacts.turnEnd(owner)));
        watcher.dispatchFact(TestFacts.playCard(new TraceSpell(game,owner,trace)));
        assertTrue(trace.isEmpty());
    }

    @Test public void temporaryCheckerAddedDuringPermanentDispatchStartsOnNextEvent() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card watcher=new Asset(game,"Temporary registration",0,null,"",owner) {{
            final boolean[] registered={false};
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                trace.add("permanent");
                if (!registered[0]) {
                    registered[0]=true;
                    watchUntilTurnEnd(
                            TypedObserver.onPlayCard(this, x -> true, x -> trace.add("temporary")));
                }
            }));
        }};
        f.play(watcher,f.player);
        watcher.enterPlay();
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("permanent"),trace);
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("permanent","permanent","temporary"),trace);
    }

    @Test public void permanentCheckerAddedDuringDispatchStartsOnNextEvent() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card watcher=new Asset(game,"Growing checker",0,null,"",owner) {{
            final boolean[] registered={false};
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                trace.add("original");
                if (!registered[0]) {
                    registered[0]=true;
                    addObserver(TypedObserver.onPlayCard(this, x -> true, x -> trace.add("new")));
                }
            }));
        }};
        f.play(watcher,f.player);
        watcher.enterPlay();
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("original"),trace);
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("original","original","new"),trace);
    }

    @Test public void deferredCleanupFailureStillProcessesRemainingCardsAndClearsQueue() {
        Game game=f.game;
        UUID owner=f.player.getId();
        final int[] cleaned={0};
        Card failing=new Asset(game,"Cleanup failure",0,null,"",owner) {
            @Override public void deregister() {
                super.deregister();
                throw new IllegalStateException("fixture");
            }
        };
        Card succeeding=new Asset(game,"Cleanup successor",0,null,"",owner) {
            @Override public void deregister() {
                cleaned[0]++;
                super.deregister();
            }
        };
        f.play(failing,f.player);
        f.play(succeeding,f.player);
        failing.enterPlay();
        succeeding.enterPlay();
        game.deferDeregisterObserverCard(failing);
        game.deferDeregisterObserverCard(succeeding);
        assertThrows(IllegalStateException.class,game::flushFacts);
        assertEquals(1,cleaned[0]);
        assertTrue(game.liveEventCoordinator().pendingDeregisterView().isEmpty());
        assertFalse(game.liveEventCoordinator().observerBucketsView().get(owner).contains(failing));
        assertFalse(game.liveEventCoordinator().observerBucketsView().get(owner).contains(succeeding));
        game.flushFacts();
        assertEquals(1,cleaned[0]);
    }

    @Test public void queuedEventsAfterFailurePrecedeEventsQueuedByCallback() {
        Game game=f.game;
        UUID owner=f.player.getId();
        final boolean[] first={true};
        Card watcher=new Asset(game,"Queue order",0,null,"",owner) {{
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                trace.add(game.getCard(c.cardId()).name);
                if (first[0]) {
                    first[0]=false;
                    game.publishFact(TestFacts.playCard(
                            f.hand(new TraceSpell(game,owner,trace),f.player)),false);
                    throw new IllegalStateException("fixture");
                }
            }));
        }};
        f.play(watcher,f.player);
        watcher.enterPlay();
        Card firstCard=f.hand(new Cantrip(game,"first",0,null,"",owner) {},f.player);
        Card secondCard=f.hand(new Cantrip(game,"second",0,null,"",owner) {},f.player);
        game.publishFact(TestFacts.playCard(firstCard),false);
        game.publishFact(TestFacts.playCard(secondCard),false);
        assertThrows(IllegalStateException.class,game::flushFacts);
        assertEquals(2,game.liveEventCoordinator().pendingFactCount());
        game.flushFacts();
        assertEquals(Arrays.asList("first","second","Trace spell"),trace);
    }

    @Test public void eventDispatchFailurePreservesRemainingQueuedEvents() {
        Game game=f.game;
        UUID owner=f.player.getId();
        final boolean[] failFirst={true};
        Card watcher=new Asset(game,"Fail once",0,null,"",owner) {{
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                if (failFirst[0]) {
                    failFirst[0]=false;
                    throw new IllegalStateException("fixture");
                }
                trace.add("processed");
            }));
        }};
        f.play(watcher,f.player);
        watcher.enterPlay();
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),false);
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),false);
        assertThrows(IllegalStateException.class,game::flushFacts);
        assertEquals(1,game.liveEventCoordinator().pendingFactCount());
        game.flushFacts();
        assertEquals(Arrays.asList("processed"),trace);
        assertTrue(game.liveEventCoordinator().pendingFactsView().isEmpty());
    }

    @Test public void nullEventIsRejectedWithoutDisruptingQueuedEvents() {
        Game game=f.game;
        UUID owner=f.player.getId();
        asset(owner,false,"valid");
        game.publishFact(null,false);
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),false);
        game.publishFact(null,true);
        assertTrue(trace.isEmpty());
        game.flushFacts();
        assertEquals(Arrays.asList("valid"),trace);
        assertTrue(game.liveEventCoordinator().pendingFactsView().isEmpty());
    }

    @Test public void deferredDeregistrationIsIdempotentWithinEventBatch() {
        Game game=f.game;
        UUID owner=f.player.getId();
        final int[] cleanupCount={0};
        Card card=new Asset(game,"Deferred cleanup",0,null,"",owner) {
            @Override public void deregister() {
                cleanupCount[0]++;
                super.deregister();
            }
        };
        f.play(card,f.player);
        card.enterPlay();
        game.deferDeregisterObserverCard(card);
        game.deferDeregisterObserverCard(card);
        game.deferDeregisterObserverCard(null);
        game.flushFacts();
        assertEquals(1,cleanupCount[0]);
        assertFalse(game.liveEventCoordinator().observerBucketsView().get(owner).contains(card));
        game.flushFacts();
        assertEquals(1,cleanupCount[0]);
    }

    @Test public void controllerChangeDuringEventDoesNotRepeatSameCallback() {
        Game game=f.game;
        UUID owner=f.player.getId(), opponent=f.opponent.getId();
        Card moved=new Asset(game,"Moving trigger",0,null,"",owner) {{
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                trace.add("moved");
                controller=opponent;
                game.registerObserverCard(opponent,this);
            }));
        }};
        f.play(moved,f.player);
        moved.enterPlay();
        asset(opponent,false,"opponent");
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("moved","opponent"),trace);
        trace.clear();
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("opponent","moved"),trace);
    }

    @Test public void triggerRegistrationMovesBetweenControllersWithoutDuplication() {
        Game game=f.game;
        UUID owner=f.player.getId(), opponent=f.opponent.getId();
        Card moved=asset(owner,false,"moved");
        asset(owner,false,"remaining");
        asset(opponent,false,"existing");
        moved.controller=opponent;
        game.registerObserverCard(opponent,moved);
        game.registerObserverCard(opponent,moved);
        assertFalse(game.liveEventCoordinator().observerBucketsView().get(owner).contains(moved));
        assertTrue(game.liveEventCoordinator().observerBucketsView().get(opponent).contains(moved));
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("remaining","existing","moved"),trace);
    }

    @Test public void repeatedTriggerRegistrationDoesNotDuplicateCallbacks() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card card=asset(owner,false,"once");
        game.registerObserverCard(owner,card);
        game.registerObserverCard(owner,card);
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("once"),trace);
        game.unregisterObserverCard(card);
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("once"),trace);
    }

    @Test public void failedResolutionClearsUnexecutedTargetGroups() {
        Game game=f.game;
        Card target=f.player.hand.get(0);
        Card spell=new Cantrip(game,"Failing groups",0,null,"",f.player.getId()) {{
            playable.addResolveEffect(() -> { throw new IllegalStateException("fixture"); });
            playable.addTargetSingleCard(Hand,x -> true,"later",id -> fail("Must not execute"),false);
        }};
        Types.Targeting group=spell.toCardMessage().getPlayable().getPlayTargetsList().stream()
                .filter(x -> x.getMaxTargets()>0).findFirst().get();
        spell.setPlayableTargets(new Arraylist<>(Types.TargetSelection.newBuilder()
                .setId(group.getId()).addTargets(target.getId().toString()).build()));
        assertFalse(spell.getAllTargets().isEmpty());
        assertThrows(IllegalStateException.class,spell::resolve);
        assertTrue(spell.getAllTargets().isEmpty());
    }

    @Test public void failedActivationClearsUnexecutedTargetGroups() {
        Game game=f.game;
        Card source=f.play(new CinderMilitant(game,f.player.getId()),f.player);
        Card target=f.player.hand.get(0);
        ActivatedAbility ability=new ActivatedAbility(game,source,0,"fixture");
        ability.addAbility("fail",() -> { throw new IllegalStateException("fixture"); },true);
        ability.addTargeting(Hand,x -> true,1,1,"later",id -> fail("Must not execute"),false);
        Types.Targeting group=ability.getTargetingAbility().getTargetsList().stream()
                .filter(x -> x.getMaxTargets()>0).findFirst().get();
        ability.setTargets(new Arraylist<>(Types.TargetSelection.newBuilder()
                .setId(group.getId()).addTargets(target.getId().toString()).build()));
        assertThrows(IllegalStateException.class,ability::activate);
        assertTrue(ability.getAllTargets().isEmpty());
        assertTrue(game.stack.isEmpty());
        assertFalse(game.isPayingAdditionalCost());
    }

    @Test public void failedStackResolutionClearsTransientResolvingReference() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card spell=new Cantrip(game,"Failing spell",0,null,"",owner) {{
            playable.addResolveEffect(() -> { throw new IllegalStateException("fixture"); });
        }};
        game.addToStack(spell);
        game.activePlayer=f.opponent.getId();
        assertThrows(IllegalStateException.class,this::resolve);
        assertNull(game.currentlyResolving);
        assertNull(game.getCard(spell.getId()));
        assertFalse(game.stack.contains(spell));
    }

    @Test public void terminalMatchCannotAddStackItems() {
        Game game=f.game;
        Card card=new TraceSpell(game,f.player.getId(),trace);
        card.zone=None;
        game.close();
        GameTestFixture.StateSnapshot before=f.snapshot();
        game.addToStack(card);
        assertEquals(before,f.snapshot());
        assertEquals(None,card.zone);
        assertTrue(game.stack.isEmpty());
    }

    @Test public void terminalEffectStopsLaterSelectedTargets() {
        Game game=f.game;
        Card source=f.player.hand.get(0);
        Card first=f.player.hand.get(1), second=f.player.hand.get(2);
        com.visitor.card.containers.Effect effect=new com.visitor.card.containers.Effect(
                game,source,Hand,2,2,x -> true,"",id -> {
                    trace.add(id.toString());
                    game.close();
                });
        effect.setTargets(new Arraylist<>(new UUID[]{first.getId(),second.getId()}));
        effect.runEffect();
        assertEquals(Arrays.asList(first.getId().toString()),trace);
        assertTrue(effect.getTargets().isEmpty());
    }

    @Test public void failedEffectClearsLiveTargetSelections() {
        Game game=f.game;
        Card source=f.player.hand.get(0), target=f.player.hand.get(1);
        com.visitor.card.containers.Effect effect=new com.visitor.card.containers.Effect(
                game,source,Hand,1,1,x -> true,"",id -> {
                    throw new IllegalStateException("fixture");
                });
        effect.setTargets(new Arraylist<>(target.getId()));
        assertThrows(IllegalStateException.class,effect::runEffect);
        assertTrue(effect.getTargets().isEmpty());
    }

    @Test public void terminalResolutionStopsLaterEffectsAndPlacement() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card spell=new Cantrip(game,"Terminal spell",0,null,"",owner) {{
            playable.addResolveEffect(() -> { trace.add("terminal"); game.close(); });
            playable.addResolveEffect(() -> trace.add("later"));
            playable.setResolvePlaceCard(() -> trace.add("placement"));
            playable.addAfterResolveEffect(() -> trace.add("after"));
        }};
        spell.resolve();
        assertEquals(Arrays.asList("terminal"),trace);
        assertTrue(game.isEnded());
    }

    @Test public void terminalPlacementStopsAfterResolutionEffects() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card spell=new Cantrip(game,"Terminal placement",0,null,"",owner) {{
            playable.addResolveEffect(() -> trace.add("resolve"));
            playable.setResolvePlaceCard(() -> { trace.add("placement"); game.close(); });
            playable.addAfterResolveEffect(() -> trace.add("after"));
        }};
        spell.resolve();
        assertEquals(Arrays.asList("resolve","placement"),trace);
        assertTrue(game.isEnded());
    }

    @Test public void terminalCheckerStopsRemainingCheckersOnSameCard() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card card=new Asset(game,"Terminal checkers",0,null,"",owner) {{
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                trace.add("terminal");
                game.close();
            }));
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> trace.add("permanent")));
        }};
        f.play(card,f.player);
        card.watchUntilTurnEnd(TypedObserver.onPlayCard(card, c -> true, c -> trace.add("temporary")));
        card.enterPlay();
        game.publishFact(TestFacts.playCard(new TraceSpell(game,owner,trace)),true);
        assertEquals(Arrays.asList("terminal"),trace);
        assertTrue(game.isEnded());
    }

    @Test public void terminalMatchDoesNotAdvancePhaseOrQueueEvents() {
        Game game=f.game;
        game.close();
        GameTestFixture.StateSnapshot before=f.snapshot();
        game.changePhase();
        game.publishFact(TestFacts.turnStart(f.player.getId()),true);
        assertEquals(before,f.snapshot());
    }

    @Test public void terminalTriggerStopsLaterCardsAndTurnAdvance() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card first=new Asset(game,"Terminal trigger",0,null,"",owner) {{
            addObserver(TypedObserver.onPlayCard(this, c -> true, c -> {
                trace.add("terminal");
                game.close();
            }));
        }};
        f.play(first,f.player);
        first.enterPlay();
        asset(owner,false,"later");
        asset(f.opponent.getId(),false,"opponent");
        Card spell=new TraceSpell(game,owner,trace);
        game.publishFact(TestFacts.playCard(spell),true);
        assertEquals(Arrays.asList("terminal"),trace);
        assertTrue(game.isEnded());
        Types.Phase phase=game.phase;
        game.changePhase();
        assertEquals(phase,game.phase);
    }

    @Test public void nestedCostContextUnwindsAfterException() {
        assertFalse(f.game.isPayingAdditionalCost());
        f.game.payAdditionalCosts(() -> {
            assertTrue(f.game.isPayingAdditionalCost());
            assertThrows(IllegalStateException.class, () -> f.game.payAdditionalCosts(() -> {
                assertTrue(f.game.isPayingAdditionalCost());
                throw new IllegalStateException("fixture");
            }));
            assertTrue(f.game.isPayingAdditionalCost());
        });
        assertFalse(f.game.isPayingAdditionalCost());
        assertThrows(IllegalStateException.class, () -> f.game.payAdditionalCosts(() -> {
            throw new IllegalStateException("fixture");
        }));
        assertFalse(f.game.isPayingAdditionalCost());
    }

    @Test public void cardCostsResolutionPlacementAndAfterEffectsFollowRegistrationOrder() {
        f.player.addEnergy(1,false);
        Card card=f.hand(new OrderedSpell(f.game,f.player.getId(),trace),f.player);
        f.game.playCard(f.player.getId(),card.getId(),new Arraylist<>());
        assertEquals(Arrays.asList("cost-a","cost-b"),trace);
        resolve();
        List<String> expected=new ArrayList<>(Arrays.asList("cost-a","cost-b"));
        for (int i=0;i<8;i++) expected.add("resolve-"+i);
        expected.addAll(Arrays.asList("place","after-a","after-b"));
        assertEquals(expected,trace);
        assertEquals(Discard_Pile,card.zone);
    }
    private static class OrderedSpell extends Cantrip {
        OrderedSpell(Game game,UUID owner,List<String> trace) {
            super(game,"Ordered spell",1,null,"",owner);
            for (String label : Arrays.asList("a","b")) {
                playable.addTargetMultipleCardsOrPlayers(None,Predicates::none,0,0,"cost-"+label,id -> {
                    assertEquals("Printed energy is paid before card additional costs",0,game.getPlayerEnergy(owner));
                    trace.add("cost-"+label);
                },false,true);
            }
            for (int i=0;i<8;i++) {
                final int step=i;
                playable.addResolveEffect(() -> trace.add("resolve-"+step));
            }
            playable.setResolvePlaceCard(() -> { trace.add("place"); game.putTo(owner,this,Discard_Pile); });
            playable.addAfterResolveEffect(() -> trace.add("after-a"));
            playable.addAfterResolveEffect(() -> trace.add("after-b"));
        }
    }

    @Test public void activatedAbilityCostsAndDependentEffectsFollowRegistrationOrder() {
        f.player.addEnergy(1,false);
        Card unit=f.play(new OrderedUnit(f.game,f.player.getId(),trace),f.player);
        List<Types.TargetingAbility> abilities=unit.toCardMessage().getActivatable().getActivateTargetsList();
        assertEquals(Arrays.asList("ordered","other"),Arrays.asList(abilities.get(0).getText(),abilities.get(1).getText()));
        f.game.activateCard(f.player.getId(),unit.getId(),UUID.fromString(abilities.get(0).getId()),new Arraylist<>());
        assertEquals(Arrays.asList("cost-a","cost-b"),trace);
        assertEquals(0,f.player.getEnergy());
        resolve();
        assertEquals(Arrays.asList("cost-a","cost-b","set-three","add-two"),trace);
        assertEquals(5,unit.getAttack());
    }
    private static class OrderedUnit extends Unit {
        OrderedUnit(Game game,UUID owner,List<String> trace) {
            super(game,"Ordered unit",0,null,"",0,1,owner);
            ActivatedAbility ability=new ActivatedAbility(game,this,1,"ordered");
            for (String label : Arrays.asList("a","b")) {
                ability.addAbility("cost-"+label,() -> {
                    assertEquals("Ability additional costs run before printed energy payment",1,game.getPlayerEnergy(owner));
                    trace.add("cost-"+label);
                },true);
            }
            ability.addAbility("set",() -> { setAttack(3); trace.add("set-three"); },false);
            ability.addAbility("add",() -> { addAttackAndHealth(2,0,false); trace.add("add-two"); },false);
            activatable.addActivatedAbility(ability);
            activatable.addActivatedAbility(new ActivatedAbility(game,this,0,"other",() -> {}));
        }
    }

    @Test public void shieldBarrageRemovesShieldsBeforeCalculatingDamage() {
        f.player.addEnergy(1,false); f.player.addKnowledge(new CounterMap<>(YELLOW,1));
        Card ally=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        Card enemy=f.play(new CinderMilitant(f.game,f.opponent.getId()),f.opponent);
        enemy.setHealth(10); ally.addShield(4,false);
        Card spell=f.hand(new BarrierDischarge(f.game,f.player.getId()),f.player);
        List<Types.Targeting> groups=spell.toCardMessage().getPlayable().getPlayTargetsList();
        assertEquals("Remove all shields from ally unit.",groups.get(0).getTargetMessage());
        Arraylist<Types.TargetSelection> selections=new Arraylist<>();
        selections.add(Types.TargetSelection.newBuilder().setId(groups.get(0).getId()).addTargets(ally.getId().toString()).build());
        selections.add(Types.TargetSelection.newBuilder().setId(groups.get(1).getId()).addTargets(enemy.getId().toString()).build());
        // Client selection order must not override the card definition.
        java.util.Collections.reverse(selections);
        f.game.playCard(f.player.getId(),spell.getId(),selections); resolve();
        assertEquals(0,ally.getShields()); assertEquals(6,enemy.getHealth());
    }

    private Card asset(UUID owner,boolean queued,String... labels) {
        Card asset=new TraceAsset(f.game,owner,trace,queued,labels);
        f.play(asset,owner.equals(f.player.getId()) ? f.player : f.opponent);
        asset.enterPlay();
        return asset;
    }
    private static class TraceAsset extends Asset {
        TraceAsset(Game game,UUID owner,List<String> trace,boolean queued,String... labels) {
            super(game,"Trigger",0,null,"",owner);
            for (String label : labels) {
                TypedObserver<?> checker=TypedObserver.onPlayCard(this, c -> true, c -> trace.add(label));
                if (queued) checker.asStackAbility(label);
                addObserver(checker);
            }
        }
    }
    private static class TraceSpell extends Cantrip {
        TraceSpell(Game game,UUID owner,List<String> trace) {
            super(game,"Trace spell",0,null,"",owner);
            playable.addResolveEffect(() -> trace.add("spell"));
        }
    }

    @Test public void replacingStackItemDuringResolutionRestoresInitiative() {
        Game game=f.game;
        UUID owner=f.player.getId();
        Card replacement=new TraceSpell(game,owner,trace);
        Card lower=new TraceSpell(game,owner,trace);
        Card upper=new Cantrip(game,"Replace stack item",0,null,"",owner) {{
            playable.addResolveEffect(() -> {
                game.stack.remove(lower);
                game.addToStack(replacement);
            });
        }};
        game.addToStack(lower);
        game.addToStack(upper);
        game.activePlayer=f.opponent.getId();
        resolve();
        assertEquals(Arrays.asList(replacement),game.stack);
        assertEquals(0,game.passCount);
        assertEquals(owner,game.activePlayer);
        assertTrue(trace.isEmpty());
        game.pass(owner);
        game.pass(f.opponent.getId());
        assertEquals(Arrays.asList("spell"),trace);
        assertTrue(game.stack.isEmpty());
    }

    @Test public void immediateTriggersUseTurnPlayerThenCardAndCheckerRegistrationOrder() {
        asset(f.opponent.getId(),false,"opponent");
        asset(f.player.getId(),false,"first-a","first-b");
        asset(f.player.getId(),false,"second");
        Card spell=f.hand(new TraceSpell(f.game,f.player.getId(),trace),f.player);
        f.game.playCard(f.player.getId(),spell.getId(),new Arraylist<>());
        assertEquals(Arrays.asList("first-a","first-b","second","opponent"),trace);
        assertEquals(1,f.game.stack.size());
        resolve(); assertEquals("spell",trace.get(4));
    }

    @Test public void explicitlyStackedTriggersAreCreatedInOrderAndResolveLastInFirstOut() {
        asset(f.player.getId(),true,"first"); asset(f.player.getId(),true,"second");
        Card spell=f.hand(new TraceSpell(f.game,f.player.getId(),trace),f.player);
        f.game.playCard(f.player.getId(),spell.getId(),new Arraylist<>());
        assertTrue(trace.isEmpty()); assertEquals(3,f.game.stack.size());
        resolve();
        assertEquals(Arrays.asList("second"),trace); assertEquals(2,f.game.stack.size());
        f.game.pass(f.player.getId()); f.game.pass(f.opponent.getId());
        assertEquals(Arrays.asList("second","first"),trace); assertEquals(1,f.game.stack.size());
        f.game.pass(f.player.getId()); f.game.pass(f.opponent.getId());
        assertEquals(Arrays.asList("second","first","spell"),trace); assertTrue(f.game.stack.isEmpty());
    }
}
