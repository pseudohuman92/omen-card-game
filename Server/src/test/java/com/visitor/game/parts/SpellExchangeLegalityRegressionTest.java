package com.visitor.game.parts;

import com.visitor.sets.base.Stormtrooper;
import com.visitor.sets.base.AbsoluteDominion;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real engine noncombat exchange rejects invalid participants before damage. */
public class SpellExchangeLegalityRegressionTest {
    @Test public void repeatedUnitIdentityCannotDamageItselfTwice() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper unit = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            int health = unit.getHealth();
            f.game.exchangeSpellDamage(unit.getId(), unit.getId());
            assertEquals(Base.Zone.Play, unit.zone);
            assertEquals(health, unit.getHealth());
        }
    }

    @Test public void missingOrDepartedParticipantDoesNotDamageRemainingUnit() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.exchangeSpellDamage(first.getId(), java.util.UUID.randomUUID());
            assertEquals(1, first.getHealth());
            second.moveToZone(Base.Zone.Hand);
            f.game.exchangeSpellDamage(first.getId(), second.getId());
            assertEquals(Base.Zone.Play, first.zone);
            assertEquals(1, first.getHealth());
        }
    }

    @Test public void assetIsNotEligibleForUnitDamageExchange() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper unit = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            AbsoluteDominion asset = f.play(new AbsoluteDominion(f.game, f.opponent.getId()), f.opponent);
            f.game.exchangeSpellDamage(unit.getId(), asset.getId());
            assertEquals(Base.Zone.Play, unit.zone);
            assertEquals(1, unit.getHealth());
        }
    }
}
