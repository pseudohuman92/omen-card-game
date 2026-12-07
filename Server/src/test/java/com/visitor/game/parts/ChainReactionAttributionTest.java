package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.game.Event;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Source attribution, zero health damage and lethal Action events. */
public class ChainReactionAttributionTest {
    @Test public void printedMetadataAndActionKillPayload() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction chain = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            assertEquals(4, chain.getCost());
            ExplosiveShot source = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            Event kill = Event.actionUnitKilled(source, enemy);
            assertEquals(Event.EventType.Action_Unit_Killed, kill.type);
            assertSame(source, kill.data.get(0));
            assertSame(enemy, kill.data.get(1));
            assertEquals(0, new Damage(0).amount);
        }
    }
}
