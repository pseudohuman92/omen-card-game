package com.visitor.card;

import com.visitor.game.parts.Base;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.sets.base.ShockRaiders;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Regression for OMEN-CLIENT-VISUAL-FIXES-001 Item 1:
 * Studied state must remain serialized as studied=true across turn boundaries
 * so the client keeps displaying the Studied badge on cards that cannot be studied again.
 */
public class StudiedPersistenceRegressionTest {

    @Test
    public void studiedFlagPersistsInCardMessageAcrossEndTurn() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card card = new ShockRaiders(f.game, f.player.getId());
            f.player.hand.add(card);
            card.zone = Base.Zone.Hand;

            assertFalse("Unstudied card starts with studied=false", card.toCardMessage().getStudiable().getStudied());
            assertFalse("Unstudied card starts with isStudiedThisGame=false", card.studiable.isStudiedThisGame());

            f.game.studyCard(f.player.getId(), card.getId(), true, new CounterMap<>(Types.Knowledge.RED, 1));

            assertTrue("Card is marked studied right after study", card.toCardMessage().getStudiable().getStudied());
            assertFalse("Card cannot be studied a second time", card.canStudy());

            // Simulate turn change clearing per-turn flags.
            card.endTurn();
            f.player.addStudyCount(1);

            assertEquals(Base.Zone.Hand, card.zone);
            assertTrue("StudiableP.studied must persist across turn boundaries",
                    card.toCardMessage().getStudiable().getStudied());
            assertFalse("Card still cannot be studied on subsequent turns", card.canStudy());
        }
    }
}
