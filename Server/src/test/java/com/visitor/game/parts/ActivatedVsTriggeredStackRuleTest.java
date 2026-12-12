package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.AbilityCard;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.Types;
import com.visitor.sets.base.FleshHarvester;
import com.visitor.sets.base.PatientZero;
import com.visitor.sets.base.PitbornBruiser;
import com.visitor.sets.base.PredictiveResearchLab;
import com.visitor.sets.base.SignalInterruption;
import com.visitor.sets.base.TacticalBriefing;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static org.junit.Assert.*;

/**
 * Dedicated regression tests for the 2026-12-12 user-approved ruling ({@code OMEN-MODES-001}):
 * "Activated abilities use the stack; triggered abilities do not use the stack and resolve immediately."
 */
public class ActivatedVsTriggeredStackRuleTest {

    private GameTestFixture f;

    @Before
    public void setUp() {
        f = new GameTestFixture();
    }

    @After
    public void tearDown() throws Exception {
        f.close();
    }

    private <T extends Card> T board(T card, Player owner) {
        f.play(card, owner);
        card.enterPlay();
        return card;
    }

    @Test
    public void activatedAbilityEntersStackAndCanBeRespondedToByFastAction() {
        f.player.addMaxEnergy(10);
        f.player.addEnergy(10, false);
        f.player.addKnowledge(new CounterMap<>(BLUE, 3));
        f.opponent.addMaxEnergy(10);
        f.opponent.addEnergy(10, false);
        f.opponent.addKnowledge(new CounterMap<>(BLUE, 3));

        PredictiveResearchLab lab = board(new PredictiveResearchLab(f.game, f.player.getId()), f.player);

        // Give opponent a Fast Action to respond on the stack while the activated ability is waiting
        com.visitor.sets.base.AcceleratedCalibration fastResponse =
                f.hand(new com.visitor.sets.base.AcceleratedCalibration(f.game, f.opponent.getId()), f.opponent);

        // Put a card in both decks so Forecast 1 and Fast Action draw can resolve cleanly
        f.player.deck.putIn(new TacticalBriefing(f.game, f.player.getId()));
        f.opponent.deck.putIn(new TacticalBriefing(f.game, f.opponent.getId()));

        Types.TargetingAbility ability = lab.toCardMessage().getActivatable().getActivateTargets(0);
        f.game.activateCard(f.player.getId(), lab.getId(), UUID.fromString(ability.getId()), new Arraylist<>());

        // Activated ability MUST be on the stack (not immediately resolved) and opponent receives priority
        assertEquals("Activated ability must enter the stack", 1, f.game.stack.size());
        assertTrue("Top of stack must be an AbilityCard", f.game.stack.get(0) instanceof AbilityCard);
        assertEquals("Opponent should hold priority to respond", f.opponent.getId(), f.game.activePlayer);
        assertTrue("Fast Action must be playable in response to an activated ability on the stack",
                fastResponse.canPlay(false));

        // Opponent actually responds with the Fast Action on top of the activated ability (LIFO stack size = 2)
        f.game.playCard(f.opponent.getId(), fastResponse.getId(), new Arraylist<>());
        assertEquals("Stack must contain both the Fast Action response and the activated ability", 2, f.game.stack.size());
        assertEquals("Fast Action response must be on top of the stack", fastResponse, f.game.stack.get(0));
        assertTrue("Activated AbilityCard must be underneath on the stack", f.game.stack.get(1) instanceof AbilityCard);
    }

    @Test
    public void triggeredAbilityFleshHarvesterResolvesImmediatelyWithoutEnteringStack() throws Exception {
        f.close();
        f = new GameTestFixture(new Game() {
            @Override
            public Arraylist<UUID> selectFromZone(UUID player, Zone zone,
                                                  java.util.function.Predicate<com.visitor.card.properties.Targetable> valid,
                                                  int min, int max, String message) {
                return new Arraylist<>(getAllFrom(player, zone, valid).get(0).getId());
            }
        });
        f.player.addMaxEnergy(10);
        f.player.addEnergy(10, false);
        f.player.addKnowledge(new CounterMap<>(GREEN, 3));

        PitbornBruiser recipient = board(new PitbornBruiser(f.game, f.player.getId()), f.player);
        int baseAttack = recipient.getAttack();

        board(new FleshHarvester(f.game, f.player.getId()), f.player);
        PatientZero victim = board(new PatientZero(f.game, f.player.getId()), f.player);

        assertEquals(0, f.game.stack.size());

        // Destroy allied unit -> Harvest triggers and MUST resolve immediately WITHOUT entering the stack
        f.game.destroy(victim.getId());
        f.game.flushFacts();

        assertEquals("Triggered ability must NOT enter the stack", 0, f.game.stack.size());
        assertEquals("Harvest buff must have resolved immediately without needing stack passes",
                baseAttack + 1, recipient.getAttack());
    }
}
