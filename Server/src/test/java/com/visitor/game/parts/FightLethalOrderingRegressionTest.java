package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Fight uses simultaneous noncombat damage and never treats a zero-damage Deadly hit as lethal. */
public class FightLethalOrderingRegressionTest {
    @Test public void invalidOrDepartedFightParticipantsAreIgnored() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            String before = f.snapshot();
            f.game.fight(first.getId(), java.util.UUID.randomUUID());
            f.game.fight(java.util.UUID.randomUUID(), second.getId());
            f.game.fight(first.getId(), first.getId());
            assertEquals(before, f.snapshot());
        }
    }

    @Test public void zeroAttackDeadlyDoesNotKillUndamagedUnit() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            first.damagable.setAttack(0);
            first.addKeyword(Card.Keyword.Deadly, false);
            second.damagable.setAttack(0);
            f.game.fight(first.getId(), second.getId());
            assertEquals(Base.Zone.Play, first.zone);
            assertEquals(Base.Zone.Play, second.zone);
            assertEquals(1, second.getHealth());
        }
    }

    @Test public void fightExchangesPreHitDamageAndSettlesBothLethalUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.fight(first.getId(), second.getId());
            assertEquals(Base.Zone.Discard_Pile, first.zone);
            assertEquals(Base.Zone.Discard_Pile, second.zone);
        }
    }
}
