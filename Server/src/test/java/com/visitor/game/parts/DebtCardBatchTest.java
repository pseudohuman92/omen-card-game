package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.protocol.Types;
import com.visitor.sets.base.*;
import com.visitor.sets.set2.*;
import com.visitor.sets.token.UnitToken;
import org.junit.Test;

import java.util.UUID;
import java.util.function.Predicate;

import static com.visitor.card.Card.CardSubtype.Bat;
import static com.visitor.game.parts.Base.Zone.Discard_Pile;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;
import static org.junit.Assert.*;

/** Approved Debt card metadata, resolution ordering and controller isolation. */
public class DebtCardBatchTest {
    private static final class ChoosingGame extends Game {
        private final boolean acceptDebt;
        int debtPrompts;

        ChoosingGame(boolean acceptDebt) { this.acceptDebt = acceptDebt; }

        @Override public Arraylist<UUID> selectFromList(UUID player, Arraylist<Targetable> choices,
                Predicate<Targetable> valid, int min, int max, String message) {
            debtPrompts++;
            Arraylist<UUID> selected = new Arraylist<>();
            if (acceptDebt) {
                for (Targetable choice : choices) {
                    if (valid.test(choice) && selected.size() < max) selected.add(choice.getId());
                }
            }
            assertTrue(message, selected.size() >= min);
            return selected;
        }
    }

    private static final class DebtGame extends Game {
        UUID failedRepayment;
        boolean repay(UUID player) { return repayDebtAtTurnStart(player); }
        @Override public void gameEnd(UUID player, boolean win) {
            if (win) throw new AssertionError("A failed Debt payment cannot win");
            failedRepayment = player;
        }
    }

    @Test public void printedCharacteristicsMatchApprovedCatalogue() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card[] cards = {
                new InfernalContract(f.game, f.player.getId()),
                new SoulBroker(f.game, f.player.getId()),
                new CreditorofSouls(f.game, f.player.getId()),
                new OverdrawnGrid(f.game, f.player.getId()),
                new DesperateBargain(f.game, f.player.getId()),
                new BurntheBarricades(f.game, f.player.getId()),
                new ForbiddenResurrection(f.game, f.player.getId()),
                new DoomsdayCultist(f.game, f.player.getId()),
                new InfernalAccountant(f.game, f.player.getId())
            };
            int[] costs = {1, 2, 4, 1, 2, 3, 3, 3, 3};
            int[] debts = {3, 3, 4, 3, 4, 4, 3, 0, 0};
            for (int i = 0; i < cards.length; i++) {
                assertEquals(cards[i].name, costs[i], cards[i].getCost());
                assertEquals(cards[i].name, debts[i], cards[i].getKeywordValue(Card.Keyword.Debt));
            }
            assertEquals(1, cards[0].getKeywordValue(Card.Keyword.Forecast));
            assertEquals(1, cards[2].getKeywordValue(Card.Keyword.Drain));
            assertEquals(1, cards[2].getKeywordValue(Card.Keyword.Trample));
            assertTrue(cards[7].hasCombatAbility(Card.Keyword.Blitz));
            assertTrue(cards[7].subtypes.contains(Card.CardSubtype.Human));
            assertTrue(cards[7].subtypes.contains(Card.CardSubtype.Cultist));
            assertTrue(cards[8].subtypes.contains(Card.CardSubtype.Demon));
            assertTrue(cards[8].subtypes.contains(Card.CardSubtype.Collector));
        }
    }

    @Test public void forbiddenResurrectionUsesPurpleUpgradeAndReturnsUnitsToPlay() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.addEnergy(30, false);
            f.player.knowledgePool.put(PURPLE, 3);
            ParallaxEntity expensive = discard(new ParallaxEntity(f.game, f.player.getId()), f.player);
            UnitToken wurm = discard(UnitToken.Wurm_5_5(f.game, f.player.getId()), f.player);
            ForbiddenResurrection basic = f.hand(new ForbiddenResurrection(f.game, f.player.getId()), f.player);
            assertFalse(basic.subtypes.contains(Card.CardSubtype.Ritual));

            Types.PlayableP basicMessage = basic.toCardMessage().getPlayable();
            assertTrue(basicMessage.getCanPlay());
            assertTrue(basicMessage.getPlayTargets(0).getPossibleTargetsList().contains(wurm.getId().toString()));
            assertFalse(basicMessage.getPlayTargets(0).getPossibleTargetsList().contains(expensive.getId().toString()));
            castAndResolve(f, basic, wurm.getId());
            assertEquals(Base.Zone.Play, wurm.zone);
            assertEquals(3, f.game.getDebtDue(f.player.getId()));

            f.player.knowledgePool.put(PURPLE, 4);
            ForbiddenResurrection upgraded = f.hand(new ForbiddenResurrection(f.game, f.player.getId()), f.player);
            Types.PlayableP upgradedMessage = upgraded.toCardMessage().getPlayable();
            assertTrue(upgradedMessage.getCanPlay());
            assertTrue(upgradedMessage.getPlayTargets(0).getPossibleTargetsList().contains(expensive.getId().toString()));
            castAndResolve(f, upgraded, expensive.getId());
            assertEquals(Base.Zone.Play, expensive.zone);
            assertEquals(6, f.game.getDebtDue(f.player.getId()));
        }
    }

    @Test public void doomsdayCultistGatesOptionalDebtAndDealsDeathDamage() throws Exception {
        ChoosingGame game = new ChoosingGame(true);
        try (GameTestFixture f = new GameTestFixture(game)) {
            f.player.knowledgePool.put(PURPLE, 2);
            f.player.knowledgePool.put(RED, 1);
            DoomsdayCultist cultist = new DoomsdayCultist(game, f.player.getId());
            cultist.resolve();
            assertEquals(0, game.debtPrompts);
            assertEquals(0, game.getDebtDue(f.player.getId()));
            assertEquals(3, cultist.getAttack());
            assertEquals(2, cultist.getHealth());

            f.player.knowledgePool.put(RED, 2);
            game.possessTo(f.player.getId(), cultist.getId(), Discard_Pile);
            game.possessTo(f.player.getId(), cultist.getId(), Base.Zone.Play);
            assertEquals(1, game.debtPrompts);
            assertEquals(3, game.getDebtDue(f.player.getId()));
            assertEquals(5, cultist.getAttack());
            assertEquals(4, cultist.getHealth());

            int opponentHealth = f.opponent.damagable.getHealth();
            game.destroy(cultist.getId());
            game.flushFacts();
            assertEquals(opponentHealth - 3, f.opponent.damagable.getHealth());
        }
    }

    @Test public void doomsdayCultistCanDeclineEntryDebt() throws Exception {
        ChoosingGame game = new ChoosingGame(false);
        try (GameTestFixture f = new GameTestFixture(game)) {
            f.player.knowledgePool.put(PURPLE, 2);
            f.player.knowledgePool.put(RED, 2);
            DoomsdayCultist cultist = new DoomsdayCultist(game, f.player.getId());
            cultist.resolve();
            assertEquals(1, game.debtPrompts);
            assertEquals(0, game.getDebtDue(f.player.getId()));
            assertEquals(3, cultist.getAttack());
            assertEquals(2, cultist.getHealth());
        }
    }

    @Test public void infernalAccountantCreatesBatsAndRewardsOnlySuccessfulAggregateRepayment() throws Exception {
        DebtGame game = new DebtGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            InfernalAccountant accountant = f.play(new InfernalAccountant(game, f.player.getId()), f.player);
            accountant.enterPlay();
            UnitToken enemyBat = UnitToken.Bat_1_1(game, f.opponent.getId());
            enemyBat.resolve();

            game.incurDebt(f.player.getId(), 2);
            game.incurDebt(f.player.getId(), 3);
            game.incurDebt(f.opponent.getId(), 4);
            Arraylist<Targetable> allied = game.getAllFrom(f.player.getId(), Base.Zone.Play,
                    target -> target instanceof Card && ((Card) target).hasSubtype(Bat));
            assertEquals(2, allied.size());
            assertEquals(1, f.game.getAllFrom(f.opponent.getId(), Base.Zone.Play,
                    target -> target instanceof Card && ((Card) target).hasSubtype(Bat)).size());

            f.player.addEnergy(5, false);
            assertTrue(game.repay(f.player.getId()));
            assertEquals(0, game.getDebtDue(f.player.getId()));
            for (Targetable target : allied) {
                Card bat = (Card) target;
                assertEquals(2, bat.getAttack());
                assertEquals(2, bat.getHealth());
            }
            assertTrue(game.repay(f.player.getId()));
            assertEquals(2, ((Card) f.game.getAllFrom(f.player.getId(), Base.Zone.Play,
                    target -> target instanceof Card && ((Card) target).hasSubtype(Bat)).get(0)).getAttack());

            f.player.removeEnergy(f.player.getEnergy());
            game.incurDebt(f.player.getId(), 2);
            assertFalse(game.repay(f.player.getId()));
            assertEquals(f.player.getId(), game.failedRepayment);
            Card newestBat = null;
            for (Targetable target : game.getAllFrom(f.player.getId(), Base.Zone.Play,
                    candidate -> candidate instanceof Card && ((Card) candidate).hasSubtype(Bat))) {
                Card bat = (Card) target;
                if (bat.getAttack() == 1) newestBat = bat;
            }
            assertNotNull(newestBat);
            assertEquals(1, newestBat.getHealth());
        }
    }

    @Test public void temporaryEssenceAndDebtResolveWithoutChargingOpponent() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.deck.clear();
            int opponentDebt = f.game.getDebtDue(f.opponent.getId());
            OverdrawnGrid reserve = new OverdrawnGrid(f.game, f.player.getId());
            reserve.zone = Base.Zone.Stack;
            reserve.resolve();
            assertEquals(3, f.game.getDebtDue(f.player.getId()));
            assertEquals(opponentDebt, f.game.getDebtDue(f.opponent.getId()));
            DesperateBargain bargain = new DesperateBargain(f.game, f.player.getId());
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

    private static <T extends Card> T discard(T card, Player owner) {
        card.zone = Discard_Pile;
        owner.discardPile.add(card);
        return card;
    }

    private static void castAndResolve(GameTestFixture f, Card card, UUID target) {
        Arraylist<Types.TargetSelection> selections = new Arraylist<>();
        for (Types.Targeting group : card.toCardMessage().getPlayable().getPlayTargetsList()) {
            if (group.getMaxTargets() == 0) continue;
            selections.add(Types.TargetSelection.newBuilder().setId(group.getId())
                    .addTargets(target.toString()).build());
        }
        f.game.playCard(f.player.getId(), card.getId(), selections);
        f.game.pass(f.opponent.getId());
        f.game.pass(f.player.getId());
    }
}
