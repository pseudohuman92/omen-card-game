package com.visitor.game.parts;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Killer's second wave cannot target a new battlefield entry after first-wave callbacks. */
public class KillerWaveEntryRegressionTest {
    @Test public void firstStrikeAttackerReentryPreventsDefenderOrdinaryRetaliation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper attacker = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper defender = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            attacker.addKeyword(Card.Keyword.FirstStrike, false);
            defender.addAttackAndHealth(0, 3, false);
            Stormtrooper observer = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.onDamage(observer, fact -> f.game.getCard(fact.sourceCardId()) == attacker && fact.targetId().equals(defender.getId())
                            && fact.combat() && fact.actualAmount() > 0, fact -> {
                        attacker.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.player.getId(), attacker.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(Base.Zone.Play, attacker.zone);
            assertEquals(1, attacker.getHealth());
        }
    }

    @Test public void firstStrikeDefenderReentryPreventsAttackerOrdinaryDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper attacker = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper defender = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            defender.addKeyword(Card.Keyword.FirstStrike, false);
            attacker.addAttackAndHealth(0, 3, false);
            Stormtrooper observer = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.onDamage(observer, fact -> f.game.getCard(fact.sourceCardId()) == defender && fact.targetId().equals(attacker.getId())
                            && fact.combat() && fact.actualAmount() > 0, fact -> {
                        defender.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.opponent.getId(), defender.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(Base.Zone.Play, defender.zone);
            assertEquals(1, defender.getHealth());
        }
    }
}
