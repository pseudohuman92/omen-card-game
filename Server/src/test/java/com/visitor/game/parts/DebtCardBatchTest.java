package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Approved Debt card metadata, resolution ordering and controller isolation. */
public class DebtCardBatchTest {
    @Test public void printedCharacteristicsMatchApprovedCatalogue() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card[] cards = {
                new InfernalContract(f.game, f.player.getId()),
                new SoulBroker(f.game, f.player.getId()),
                new CreditorofSouls(f.game, f.player.getId()),
                new EmergencyOverdrive(f.game, f.player.getId()),
                new LastCredit(f.game, f.player.getId()),
                new BorrowedVictory(f.game, f.player.getId())
            };
            int[] costs = {1, 2, 4, 1, 2, 3};
            int[] debts = {3, 3, 4, 3, 4, 4};
            for (int i = 0; i < cards.length; i++) {
                assertEquals(cards[i].name, costs[i], cards[i].getCost());
                assertEquals(cards[i].name, debts[i], cards[i].getKeywordValue(Card.Keyword.Debt));
            }
            assertEquals(1, cards[0].getKeywordValue(Card.Keyword.Forecast));
            assertEquals(1, cards[2].getKeywordValue(Card.Keyword.Drain));
            assertEquals(1, cards[2].getKeywordValue(Card.Keyword.Trample));
        }
    }

    @Test public void temporaryEssenceAndDebtResolveWithoutChargingOpponent() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.deck.clear();
            int opponentDebt = f.game.getDebtDue(f.opponent.getId());
            EmergencyOverdrive reserve = new EmergencyOverdrive(f.game, f.player.getId());
            reserve.zone = Base.Zone.Stack;
            reserve.resolve();
            assertEquals(3, f.game.getDebtDue(f.player.getId()));
            assertEquals(opponentDebt, f.game.getDebtDue(f.opponent.getId()));
            LastCredit bargain = new LastCredit(f.game, f.player.getId());
            bargain.zone = Base.Zone.Stack;
            bargain.resolve();
            assertEquals(7, f.game.getDebtDue(f.player.getId()));
            assertEquals(opponentDebt, f.game.getDebtDue(f.opponent.getId()));
        }
    }

    @Test public void unitEntryPayoffsAndDebtAreNotAppliedOnDirectCreation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            // Keep the deck populated: an empty-deck draw ends the match and
            // suppresses subsequent entry effects, unrelated to Debt behavior.
            int before = f.player.damagable.getHealth();
            SoulBroker broker = new SoulBroker(f.game, f.player.getId());
            assertEquals(0, f.game.getDebtDue(f.player.getId()));
            broker.zone = Base.Zone.Stack;
            broker.resolve();
            assertEquals(3, f.game.getDebtDue(f.player.getId()));
            assertEquals(before - 2, f.player.damagable.getHealth());
            int other = f.opponent.damagable.getHealth();
            CreditorofSouls creditor = new CreditorofSouls(f.game, f.player.getId());
            creditor.zone = Base.Zone.Stack;
            creditor.resolve();
            assertEquals(7, f.game.getDebtDue(f.player.getId()));
            assertEquals(other - 3, f.opponent.damagable.getHealth());
            assertEquals(before + 1, f.player.damagable.getHealth());
        }
    }
}
