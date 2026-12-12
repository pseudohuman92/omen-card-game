package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.events.TestFacts;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Real engine objects with fixed initiative, structural state snapshots, and fluent test helpers. */
public final class GameTestFixture implements AutoCloseable {
    private static final Field TURN_COUNT_FIELD;
    static {
        try {
            TURN_COUNT_FIELD = Base.class.getDeclaredField("turnCount");
            TURN_COUNT_FIELD.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Structural snapshot of match state for both players. Uses generated Protobuf {@code equals}
     * instead of eager {@code TextFormat.toString()} serialization; formats text lazily only on mismatch.
     */
    public static final class StateSnapshot {
        private final Types.GameStateP firstView;
        private final Types.GameStateP secondView;
        private final int passCount;
        private final int pendingEvents;
        private final int turnCount;
        private final boolean ended;

        StateSnapshot(Types.GameStateP firstView, Types.GameStateP secondView,
                      int passCount, int pendingEvents, int turnCount, boolean ended) {
            this.firstView = firstView;
            this.secondView = secondView;
            this.passCount = passCount;
            this.pendingEvents = pendingEvents;
            this.turnCount = turnCount;
            this.ended = ended;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof StateSnapshot)) return false;
            StateSnapshot that = (StateSnapshot) other;
            return passCount == that.passCount
                    && pendingEvents == that.pendingEvents
                    && turnCount == that.turnCount
                    && ended == that.ended
                    && firstView.equals(that.firstView)
                    && secondView.equals(that.secondView);
        }

        @Override
        public int hashCode() {
            return Objects.hash(firstView, secondView, passCount, pendingEvents, turnCount, ended);
        }

        @Override
        public String toString() {
            return firstView.toString() + "|" + secondView.toString()
                    + "|passes=" + passCount
                    + "|events=" + pendingEvents
                    + "|turn=" + turnCount
                    + "|ended=" + ended;
        }
    }

    public final Game game;
    public final Player player;
    public final Player opponent;

    public GameTestFixture() {
        this(new Game());
    }

    public GameTestFixture(Game game) {
        this.game = game;
        player = new Player(game, "player", new String[]{"20;base.CinderMilitant"});
        opponent = new Player(game, "opponent", new String[]{"20;base.CinderMilitant"});
        game.addPlayers(player, opponent);
        player.clock.pause();
        opponent.clock.pause();
        setPhase(Types.Phase.MAIN_BEFORE, player.getId(), player.getId());
    }

    public void setPhase(Types.Phase phase, UUID turn, UUID active) {
        game.phase = phase;
        game.turnPlayer = turn;
        game.activePlayer = active;
        game.passCount = 0;
    }

    public <T extends Card> T hand(T card, Player owner) {
        card.zone = Base.Zone.Hand;
        owner.hand.add(card);
        return card;
    }

    public <T extends Card> T play(T card, Player owner) {
        card.zone = Base.Zone.Play;
        owner.playArea.add(card);
        return card;
    }

    public <T extends Card> T board(T card, Player owner) {
        play(card, owner);
        card.enterPlay();
        game.flushFacts();
        return card;
    }

    public <T extends Card> T discard(T card, Player owner) {
        card.zone = Base.Zone.Discard_Pile;
        owner.discardPile.add(card);
        return card;
    }

    public void fund(Player owner, int energy, Types.Knowledge color, int amount) {
        owner.addEnergy(energy, false);
        if (color != null && amount > 0) {
            owner.knowledgePool.put(color, amount);
        }
    }

    public void fundMax(Player owner, int energy, CounterMap<Types.Knowledge> knowledge) {
        if (knowledge != null) {
            owner.addKnowledge(knowledge);
        }
        owner.addEnergy(energy, false);
        owner.addMaxEnergy(energy);
    }

    public void resolveTop() {
        game.pass(opponent.getId());
        game.pass(player.getId());
    }

    public static void setGlobalTurn(Game game, int turn) {
        try {
            TURN_COUNT_FIELD.setInt(game, turn);
        } catch (IllegalAccessException e) {
            throw new AssertionError("Unable to set Base.turnCount", e);
        }
    }

    public void setGlobalTurn(int turn) {
        setGlobalTurn(game, turn);
    }

    public void advanceGlobalTurn() {
        setGlobalTurn(game, game.currentGlobalTurn() + 1);
    }

    public void advanceGlobalTurnAndStart(Player turnOwner) {
        advanceGlobalTurn();
        game.publishFact(TestFacts.turnStart(turnOwner.getId()), true);
    }

    public static Types.TargetSelection selectGroup(Types.Targeting group, UUID... ids) {
        Types.TargetSelection.Builder builder = Types.TargetSelection.newBuilder().setId(group.getId());
        for (UUID id : ids) builder.addTargets(id.toString());
        return builder.build();
    }

    public static Arraylist<Types.TargetSelection> selections(Types.TargetSelection... items) {
        Arraylist<Types.TargetSelection> list = new Arraylist<>();
        list.addAll(Arrays.asList(items));
        return list;
    }

    public static Types.AttackerAssignment assignAttack(Card attacker, UUID targetId) {
        return Types.AttackerAssignment.newBuilder()
                .setAttackerId(attacker.getId().toString())
                .setAttacksTo(targetId.toString())
                .build();
    }

    public static Types.BlockerAssignment assignBlock(Card blocker, Card attacker) {
        return Types.BlockerAssignment.newBuilder()
                .setBlockerId(blocker.getId().toString())
                .setBlockedBy(attacker.getId().toString())
                .build();
    }

    public static ServerGameMessage awaitPrompt(
            Game game,
            UUID playerId,
            Predicate<ServerGameMessage> matcher,
            ServerGameMessage previous) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            ServerGameMessage msg = game.getLastMessage(playerId);
            if (msg != null && msg != previous && matcher.test(msg)) {
                return msg;
            }
            Thread.sleep(1);
        }
        fail("Timed out waiting for expected prompt to " + playerId);
        return null;
    }

    public ServerGameMessage awaitPrompt(
            UUID playerId,
            Predicate<ServerGameMessage> matcher,
            ServerGameMessage previous) throws InterruptedException {
        return awaitPrompt(game, playerId, matcher, previous);
    }

    /** Executes an action that triggers a private Forecast prompt and keeps the inspected cards on top. */
    public void runWithForecastTopOrder(Runnable action) {
        try {
            ServerGameMessage previous = game.getLastMessage(player.getId());
            CompletableFuture<Void> pending = game.executeAction(action);
            ServerGameMessage prompt = awaitPrompt(
                    player.getId(),
                    msg -> msg.hasOrderCards() && msg.getOrderCards().getForecast(),
                    previous);
            assertNotNull("Forecast prompt", prompt);
            assertTrue("Forecast prompt expected", prompt.hasOrderCards() && prompt.getOrderCards().getForecast());
            ClientGameMessages.OrderCardsResponse.Builder response =
                    ClientGameMessages.OrderCardsResponse.newBuilder()
                            .setDecisionId(prompt.getOrderCards().getDecisionId());
            for (Types.CardP candidate : prompt.getOrderCards().getCardsToOrderList()) {
                response.addOrderedCards(candidate.getId());
            }
            assertTrue(game.acceptResponse(player.getId(),
                    ClientGameMessages.ClientGameMessage.newBuilder()
                            .setOrderCardsResponse(response).build()));
            pending.get(3, TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw new AssertionError("Forecast execution failed", ex);
        }
    }

    public StateSnapshot snapshot() {
        return snapshotMatch(game, player, opponent);
    }

    public static StateSnapshot snapshotMatch(Game game, Player p1, Player p2) {
        return new StateSnapshot(
                view(game, p1),
                view(game, p2),
                game.passCount,
                game.liveEventCoordinator().pendingFactCount(),
                game.currentGlobalTurn(),
                game.isEnded());
    }

    private static Types.GameStateP view(Game game, Player player) {
        Types.GameStateP.Builder state = game.toGameState(player.getId(), false);
        // Wall-clock ticks are independent of whether a command changes the rules state.
        state.getPlayerBuilder().clearTime();
        state.getOpponentBuilder().clearTime();
        return state.build();
    }

    @Override
    public void close() throws InterruptedException {
        game.close();
        player.clock.interrupt();
        opponent.clock.interrupt();
        player.clock.join(1000);
        opponent.clock.join(1000);
    }
}
