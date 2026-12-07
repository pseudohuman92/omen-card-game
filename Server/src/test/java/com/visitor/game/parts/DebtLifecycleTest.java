package com.visitor.game.parts;

import com.visitor.game.Event;
import com.visitor.sets.base.PactKeeper;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

/** Debt is owed by the player, never by the card that incurred it. */
public class DebtLifecycleTest {
    private static final class DebtGame extends Game {
        UUID defeatedPlayer;
        boolean settle(UUID player) { return repayDebtAtTurnStart(player); }
        @Override public void gameEnd(UUID player, boolean win) {
            if (win) throw new AssertionError("Insufficient Debt payment cannot win");
            defeatedPlayer = player;
        }
    }

    @Test public void obligationsAccumulateAndRepayAtomically() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            UUID player = fixture.player.getId();
            game.incurDebt(player, 2);
            game.incurDebt(player, 4);
            assertEquals(6, game.getDebtDue(player));
            fixture.player.addEnergy(6, false);
            int before = fixture.player.getEnergy();
            assertTrue(game.settle(player));
            assertEquals(before - 6, fixture.player.getEnergy());
            assertEquals(0, game.getDebtDue(player));
            assertTrue(game.settle(player));
            assertEquals(before - 6, fixture.player.getEnergy());
            assertThrows(IllegalArgumentException.class, () -> game.incurDebt(player, 0));
        }
    }

    @Test public void insufficientEssenceDoesNotPartiallyRepay() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            UUID player = fixture.player.getId();
            fixture.player.addEnergy(2, false);
            game.incurDebt(player, 3);
            assertFalse(game.settle(player));
            assertEquals(3, game.getDebtDue(player));
            assertEquals(2, fixture.player.getEnergy());
            assertEquals(player, game.defeatedPlayer);
        }
    }

    @Test public void printedDebtIsIncurredOnlyWhenCardResolves() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            UUID player = fixture.player.getId();
            com.visitor.card.Card spell = new com.visitor.sets.base.Stormtrooper(game, player);
            spell.addKeyword(com.visitor.card.Card.Keyword.Debt, 3, false);
            assertEquals(0, game.getDebtDue(player));
            // Cancellation before resolution incurs no Debt.
            assertEquals(0, game.getDebtDue(player));
            spell.zone = Base.Zone.Stack;
            spell.resolve();
            assertEquals(3, game.getDebtDue(player));
            com.visitor.card.Card cancelled = new com.visitor.sets.base.Stormtrooper(game, player);
            cancelled.addKeyword(com.visitor.card.Card.Keyword.Debt, 4, false);
            cancelled.zone = Base.Zone.Discard_Pile;
            cancelled.resolve();
            assertEquals(3, game.getDebtDue(player));
            com.visitor.card.Card invalidated = new com.visitor.sets.base.Stormtrooper(game, player);
            invalidated.addKeyword(com.visitor.card.Card.Keyword.Debt, 5, false);
            invalidated.zone = Base.Zone.None;
            invalidated.resolve();
            assertEquals(3, game.getDebtDue(player));
        }
    }

    @Test public void cancelledAndInvalidatedStackEntriesNeverIncurDebt() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            UUID player = fixture.player.getId();
            com.visitor.card.Card cancelled = new com.visitor.sets.base.Stormtrooper(game, player);
            cancelled.addKeyword(com.visitor.card.Card.Keyword.Debt, 2, false);
            game.addToStack(cancelled);
            assertEquals(1, game.stack.size());
            game.stack.remove(cancelled);
            cancelled.zone = Base.Zone.Discard_Pile;
            assertEquals(0, game.getDebtDue(player));

            com.visitor.card.Card invalidated = new com.visitor.sets.base.Stormtrooper(game, player);
            invalidated.addKeyword(com.visitor.card.Card.Keyword.Debt, 4, false);
            game.addToStack(invalidated);
            invalidated.zone = Base.Zone.None;
            game.passCount = 2;
            game.resolveStack();
            assertEquals(0, game.getDebtDue(player));
            assertTrue(game.stack.isEmpty());
        }
    }

    @Test public void pactKeeperIncurrenceHealsControllerButNotOpponent() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            PactKeeper keeper = fixture.play(new PactKeeper(game, fixture.player.getId()), fixture.player);
            fixture.player.deck.clear(); // Forecast on an empty deck requires no decision.
            int health = fixture.player.damagable.getHealth();
            keeper.triggeringForTransform().checkEvent(Event.debtIncurred(fixture.opponent.getId(), 2));
            assertEquals(health, fixture.player.damagable.getHealth());
            keeper.triggeringForTransform().checkEvent(Event.debtIncurred(fixture.player.getId(), 2));
            assertEquals(health + 1, fixture.player.damagable.getHealth());
            assertEquals(0, keeper.getTransformProgress().total());
            assertEquals(0, game.pendingTransformCount());
        }
    }

    @Test public void actualDebtIncurrenceDispatchesPactKeeperTrigger() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            PactKeeper keeper = fixture.play(new PactKeeper(game, fixture.player.getId()), fixture.player);
            keeper.triggeringForTransform().register();
            fixture.player.deck.clear();
            int health = fixture.player.damagable.getHealth();
            game.incurDebt(fixture.opponent.getId(), 2);
            assertEquals(health, fixture.player.damagable.getHealth());
            game.incurDebt(fixture.player.getId(), 2);
            assertEquals(health + 1, fixture.player.damagable.getHealth());
            assertEquals(2, game.getDebtDue(fixture.player.getId()));
            assertEquals(0, keeper.getTransformProgress().total());
        }
    }

    @Test public void realRepaymentDispatchCreditsPactKeeperAndQueuesTransform() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            UUID player = fixture.player.getId();
            PactKeeper keeper = fixture.play(new PactKeeper(game, player), fixture.player);
            keeper.triggeringForTransform().register();
            // The incurrence trigger Forecasts; an empty deck avoids a remote
            // choice while preserving real event dispatch and repayment checks.
            fixture.player.deck.clear();
            fixture.player.addEnergy(6, false);
            game.incurDebt(player, 2);
            game.incurDebt(player, 4);
            assertEquals(0, keeper.getTransformProgress().total());
            assertTrue(game.settle(player));
            assertEquals(6, keeper.getTransformProgress().total());
            assertEquals(1, game.pendingTransformCount());
            assertEquals(0, game.getDebtDue(player));
            assertTrue(game.settle(player));
            assertEquals(1, game.pendingTransformCount());
        }
    }

    @Test public void pactAscendantIncurrenceTriggersOnlyForController() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            com.visitor.sets.base.PactAscendant ascendant = fixture.play(
                    new com.visitor.sets.base.PactAscendant(game, fixture.player.getId()), fixture.player);
            ascendant.triggeringForTransform().register();
            fixture.player.deck.clear();
            int health = fixture.player.damagable.getHealth();
            game.incurDebt(fixture.opponent.getId(), 2);
            assertEquals(health, fixture.player.damagable.getHealth());
            game.incurDebt(fixture.player.getId(), 1);
            assertEquals(health + 2, fixture.player.damagable.getHealth());
            assertEquals(1, game.getDebtDue(fixture.player.getId()));
        }
    }

    @Test public void pactKeeperCountsOnlyControllersSuccessfulRepayments() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            PactKeeper keeper = fixture.play(new PactKeeper(game, fixture.player.getId()), fixture.player);
            keeper.triggeringForTransform().checkEvent(Event.debtRepaid(fixture.opponent.getId(), 5));
            assertEquals(0, keeper.getTransformProgress().total());
            keeper.triggeringForTransform().checkEvent(Event.debtRepaid(fixture.player.getId(), 2));
            assertEquals(2, keeper.getTransformProgress().total());
            keeper.triggeringForTransform().checkEvent(Event.debtRepaid(fixture.player.getId(), 4));
            assertEquals(6, keeper.getTransformProgress().total());
            assertEquals(1, game.pendingTransformCount());
            keeper.triggeringForTransform().checkEvent(Event.debtRepaid(fixture.player.getId(), 1));
            assertEquals(1, game.pendingTransformCount());
        }
    }
}
