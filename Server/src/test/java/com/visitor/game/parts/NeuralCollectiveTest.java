package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.base.NeuralCollective;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static org.junit.Assert.*;

/** Accepted Insight plays and live Blue-five aura, with no self-buff. */
public class NeuralCollectiveTest {
    @Test public void insightPlayBuffsOnlyTheControllerCollective() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            NeuralCollective collective = f.play(new NeuralCollective(f.game, f.player.getId()), f.player);
            collective.enterPlay();
            assertEquals(3, collective.getCost());
            assertEquals(2, collective.getAttack());
            Card insight = f.hand(new Stormtrooper(f.game, f.player.getId()), f.player);
            insight.addKeyword(Card.Keyword.Insight, false);
            f.game.publishFact(TestFacts.playCard(insight), true);
            assertEquals(3, collective.getAttack());
            f.game.publishFact(TestFacts.playCard(f.hand(new Stormtrooper(f.game, f.player.getId()), f.player)), true);
            assertEquals(3, collective.getAttack());
            Card opponent = f.hand(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            opponent.addKeyword(Card.Keyword.Insight, false);
            f.game.publishFact(TestFacts.playCard(opponent), true);
            assertEquals(3, collective.getAttack());
        }
    }

    @Test public void auraIsLiveAtFiveBlueAndNeverBuffsItself() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            NeuralCollective collective = f.play(new NeuralCollective(f.game, f.player.getId()), f.player);
            collective.enterPlay();
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            ally.addKeyword(Card.Keyword.Insight, false);
            Stormtrooper opponent = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            opponent.addKeyword(Card.Keyword.Insight, false);
            assertEquals(0, collective.getContinuousAttackBonusFor(ally));
            f.game.addKnowledge(f.player.getId(), new CounterMap<>(BLUE, 5));
            assertEquals(1, collective.getContinuousAttackBonusFor(ally));
            assertEquals(1, collective.getContinuousHealthBonusFor(ally));
            assertEquals(0, collective.getContinuousAttackBonusFor(collective));
            assertEquals(0, collective.getContinuousAttackBonusFor(opponent));
        }
    }
}
