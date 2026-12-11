package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;
import com.visitor.sets.base.*;
import com.visitor.sets.set2.*;
import org.junit.Test;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.*;
import static org.junit.Assert.*;

/** Creation Tomes: correct choice, single resource grant and no premature Debt. */
public class AcquisitionTomeBatchTest {
    @Test public void forbiddenTestamentCreatesUnplayedContract() throws Exception {
        verify(PURPLE, 0, 0, InfernalContract.class);
    }
    @Test public void ballisticTheoryCreatesDetonationForBothChoices() throws Exception {
        verify(BLUE, 1, 0, CombustionFormula.class);
        verify(RED, 1, 0, CombustionFormula.class);
    }
    @Test public void ritesOfRuinCreatesUnplayedBargainForBothChoices() throws Exception {
        verify(PURPLE, 2, 0, LastCredit.class);
        verify(RED, 2, 0, LastCredit.class);
    }
    private void verify(Knowledge choice, int tomeKind, int expectedDebt,
                        Class<? extends Card> expectedClass) throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            UUID owner = f.player.getId();
            Card tome = tomeKind == 0 ? new TheForbiddenTestament(f.game, owner)
                    : tomeKind == 1 ? new BallisticTheory(f.game, owner)
                    : new RitesofRuin(f.game, owner);
            f.hand(tome, f.player);
            int handSize = f.player.hand.size();
            int deckSize = f.player.deck.size();
            int energy = f.player.getEnergy();
            int maximum = f.player.getMaxEnergy();
            int knowledge = f.player.getKnowledgeCount(choice);
            int opponentDebt = f.game.getDebtDue(f.opponent.getId());
            assertTrue(tome.canStudy());
            tome.study(f.player, true, new CounterMap<>(choice, 1));
            assertEquals(handSize, f.player.hand.size());
            assertFalse(f.player.hand.contains(tome));
            Card created = null;
            for (Card card : f.player.hand)
                if (expectedClass.isInstance(card)) created = card;
            assertNotNull(created);
            assertEquals(owner, created.controller);
            assertEquals(Base.Zone.Hand, created.zone);
            assertNotEquals(tome.getId(), created.getId());
            assertEquals(deckSize, f.player.deck.size());
            assertEquals(energy + 1, f.player.getEnergy());
            assertEquals(maximum + 1, f.player.getMaxEnergy());
            assertEquals(knowledge + 1, f.player.getKnowledgeCount(choice));
            assertEquals(expectedDebt, f.game.getDebtDue(owner));
            assertEquals(opponentDebt, f.game.getDebtDue(f.opponent.getId()));
        }
    }
}
