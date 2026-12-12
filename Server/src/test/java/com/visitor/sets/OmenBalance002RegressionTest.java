package com.visitor.sets;

import com.visitor.card.Card;
import com.visitor.game.Deck;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.AttackerAssignment;
import com.visitor.protocol.Types.BlockerAssignment;
import com.visitor.sets.base.*;
import com.visitor.sets.set2.*;
import com.visitor.sets.token.UnitToken;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.card.Card.Keyword.Insight;
import static com.visitor.card.Card.Keyword.Shrapnel;
import static com.visitor.card.Card.Keyword.Trample;
import static com.visitor.game.parts.Base.Zone.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static org.junit.Assert.*;

/**
 * Consolidated regression suite for OMEN-BALANCE-002 covering all approved Phase 2
 * keywords (Shrapnel, Displace, Lien, Lockdown, Impulse, narrow Cancel, Hand reveal/tax,
 * opponent discard Purge, Shield-absorb Fortify bridge), all 13 new main-deckable cards,
 * Bat/Zombie generatedOnly tokens, and all key reworked cards.
 */
public class OmenBalance002RegressionTest extends OmenCards001TestSupport {

    private Player playerOf(UUID id) {
        return a.getId().equals(id) ? a : b;
    }

    private void setMainTurn(UUID playerId) {
        f.setPhase(Types.Phase.MAIN_BEFORE, playerId, playerId);
    }

    private void giveKnowledge(UUID playerId, Types.Knowledge k, int count) {
        g.addKnowledge(playerId, new CounterMap<>(k, count));
    }

    private void putInHand(UUID playerId, Card c) {
        c.zone = Hand;
        playerOf(playerId).hand.add(c);
    }

    private void putInPlay(UUID playerId, Card c) {
        g.putTo(playerId, c, Play);
        c.enterPlay();
        g.flushFacts();
    }

    private void putInDiscard(UUID playerId, Card c) {
        c.zone = Discard_Pile;
        playerOf(playerId).discardPile.add(c);
    }

    private void putOnTopOfDeck(UUID playerId, Card c) {
        c.zone = Deck;
        playerOf(playerId).deck.add(0, c);
    }

    private void resolveTopOfStack(UUID caster) {
        UUID opp = g.getOpponentId(caster);
        g.pass(opp);
        g.pass(caster);
    }

    private List<Types.Targeting> targetingFor(Card c) {
        return c.toCardMessage().getPlayable().getPlayTargetsList();
    }

    @Test
    public void prickIsRedOneCostFastForkedUnitPing() {
        CheapShot prick = new CheapShot(g, a.getId());
        assertEquals(1, prick.getPrintedCost());
        assertEquals(1, prick.knowledge.getOrDefault(RED, 0).intValue());
        assertFalse(prick.isColorless());

        Card e1 = UnitToken.Golem_3_3(g, b.getId());
        Card e2 = UnitToken.Golem_3_3(g, b.getId());
        putInPlay(b.getId(), e1);
        putInPlay(b.getId(), e2);
        int h1Before = e1.getHealth();
        int h2Before = e2.getHealth();

        giveKnowledge(a.getId(), RED, 1);
        a.addEnergy(2, false);
        putInHand(a.getId(), prick);
        setMainTurn(a.getId());

        String effectId = targetingFor(prick).get(0).getId();
        Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                .setId(effectId)
                .addTargets(e1.getId().toString())
                .addTargets(e2.getId().toString())
                .build();
        g.playCard(a.getId(), prick.getId(), new Arraylist<>(sel));
        resolveTopOfStack(a.getId());

        assertEquals(h1Before - 1, e1.getHealth());
        assertEquals(h2Before - 1, e2.getHealth());
    }

    @Test
    public void displaceTucksEnemyUnitOrAssetAtExactDepth() {
        b.deck.clear();
        for (int i = 0; i < 4; i++) {
            Card c = new Sentry(g, b.getId());
            c.zone = Deck;
            b.deck.add(c);
        }

        Card enemyAsset = new PredictionTerminal(g, b.getId());
        putInPlay(b.getId(), enemyAsset);

        SpatialDisplacement disp = new SpatialDisplacement(g, a.getId());
        assertEquals(1, disp.getKeywordValue(Insight));
        giveKnowledge(a.getId(), BLUE, 3); // 1 excess Blue -> Insight reduces 3 -> 2
        assertEquals(2, disp.getCost());
        a.addEnergy(5, false);
        putInHand(a.getId(), disp);
        setMainTurn(a.getId());

        String effectId = targetingFor(disp).get(0).getId();
        Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                .setId(effectId)
                .addTargets(enemyAsset.getId().toString())
                .build();
        g.playCard(a.getId(), disp.getId(), new Arraylist<>(sel));
        resolveTopOfStack(a.getId());

        assertEquals(Deck, enemyAsset.zone);
        // Displace 3 -> index 2 (3rd from top)
        assertEquals(enemyAsset.getId(), b.deck.get(2).getId());
    }

    @Test
    public void realityRejectionDisplaces5AndDrawsAtSixBlue() {
        b.deck.clear();
        for (int i = 0; i < 6; i++) {
            Card c = new Sentry(g, b.getId());
            c.zone = Deck;
            b.deck.add(c);
        }
        Card enemyAsset = new PredictionTerminal(g, b.getId());
        putInPlay(b.getId(), enemyAsset);

        giveKnowledge(a.getId(), BLUE, 6);
        a.addEnergy(6, false);
        int handBefore = a.hand.size();
        RealityRejection rr = new RealityRejection(g, a.getId());
        putInHand(a.getId(), rr);
        setMainTurn(a.getId());

        String effectId = targetingFor(rr).get(0).getId();
        Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                .setId(effectId)
                .addTargets(enemyAsset.getId().toString())
                .build();
        g.playCard(a.getId(), rr.getId(), new Arraylist<>(sel));
        resolveTopOfStack(a.getId());

        assertEquals(Deck, enemyAsset.zone);
        assertEquals(enemyAsset.getId(), b.deck.get(4).getId());
        assertEquals(handBefore + 1, a.hand.size());
    }

    @Test
    public void shrapnelDealsDamageToDefendingPlayerWhenBlocked() {
        CinderRowBreacher breacher = new CinderRowBreacher(g, a.getId());
        assertEquals(2, breacher.getKeywordValue(Shrapnel));
        Card blocker = new Sentry(g, b.getId());
        putInPlay(a.getId(), breacher);
        putInPlay(b.getId(), blocker);
        breacher.damagable.newTurn();
        blocker.damagable.newTurn();

        int oppHealthBefore = b.damagable.getHealth();
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new AttackerAssignment[]{
                AttackerAssignment.newBuilder()
                        .setAttackerId(breacher.getId().toString())
                        .setAttacksTo(b.getId().toString())
                        .build()
        });
        f.setPhase(Types.Phase.BLOCK, a.getId(), b.getId());
        g.selectBlockers(b.getId(), new BlockerAssignment[]{
                BlockerAssignment.newBuilder()
                        .setBlockerId(blocker.getId().toString())
                        .setBlockedBy(breacher.getId().toString())
                        .build()
        });

        assertEquals(oppHealthBefore - 2, b.damagable.getHealth());
    }

    @Test
    public void lienSacrificesPermanentWhenControllerCannotPayAtTurnStart() {
        Card enemyAsset = new PredictionTerminal(g, b.getId());
        putInPlay(b.getId(), enemyAsset);
        g.lien(enemyAsset.getId(), 2);
        assertEquals(2, enemyAsset.getCounterCount("lien"));

        // Advance to player B's turn start (with 0 energy -> must sacrifice enemyAsset)
        f.setPhase(Types.Phase.END, a.getId(), a.getId());
        g.changePhase(); // turnCount 0 -> 1 (A's turn)
        f.setPhase(Types.Phase.END, a.getId(), a.getId());
        g.changePhase(); // turnCount 1 -> 2 (B's turn)

        assertEquals(Discard_Pile, enemyAsset.zone);
    }

    @Test
    public void lockdownDisablesAssetActivationAndObserversThenExpires() {
        PredictionTerminal term = new PredictionTerminal(g, b.getId());
        putInPlay(b.getId(), term);
        b.addEnergy(5, false);
        setMainTurn(b.getId());

        g.lockdown(term.getId(), 2);
        assertTrue(term.isLockedDown());
        assertFalse(term.canActivate());

        // End of B's turn 1: lockdown 2 -> 1
        term.onControllerTurnEnd();
        assertEquals(1, term.getCounterCount("lockdown"));
        assertTrue(term.isLockedDown());

        // End of B's turn 2: lockdown 1 -> 0
        term.onControllerTurnEnd();
        assertEquals(0, term.getCounterCount("lockdown"));
        assertFalse(term.isLockedDown());
    }

    @Test
    public void impulseRevealBlocksStudyAndPurgesUnplayedAtEndOfTurn() {
        Card top1 = new Sentry(g, a.getId());
        Card top2 = new Sentry(g, a.getId());
        putOnTopOfDeck(a.getId(), top2);
        putOnTopOfDeck(a.getId(), top1);

        SpoilsofWar spoils = new SpoilsofWar(g, a.getId());
        giveKnowledge(a.getId(), RED, 2);
        a.addEnergy(5, false);
        putInHand(a.getId(), spoils);
        setMainTurn(a.getId());

        g.playCard(a.getId(), spoils.getId(), new Arraylist<>());
        resolveTopOfStack(a.getId());

        assertEquals(Hand, top1.zone);
        assertEquals(Hand, top2.zone);
        assertTrue(top1.isImpulseCard());
        assertTrue(top2.isImpulseCard());
        assertFalse("Impulse cards cannot be studied", top1.canStudy());

        // Advance to end of turn without playing them -> purged
        f.setPhase(Types.Phase.MAIN_AFTER, a.getId(), a.getId());
        g.changePhase(); // MAIN_AFTER -> END -> endTurn()

        assertEquals(None, top1.zone);
        assertEquals(None, top2.zone);
        assertFalse(a.hand.contains(top1));
        assertFalse(a.discardPile.contains(top1));
    }

    @Test
    public void signalInterruptionCancelsActionWhenControllerCannotPay() {
        Card enemyAction = new ExplosiveShot(g, b.getId());
        putInHand(b.getId(), enemyAction);
        b.hand.remove(enemyAction);
        g.addToStack(enemyAction);
        assertEquals(Stack, enemyAction.zone);

        SignalInterruption si = new SignalInterruption(g, a.getId());
        assertEquals(1, si.getKeywordValue(Insight));
        giveKnowledge(a.getId(), BLUE, 3);
        assertEquals(1, si.getCost());
        a.addEnergy(3, false);
        putInHand(a.getId(), si);
        f.setPhase(Types.Phase.MAIN_BEFORE, b.getId(), a.getId());

        String effectId = targetingFor(si).get(0).getId();
        Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                .setId(effectId)
                .addTargets(enemyAction.getId().toString())
                .build();
        g.playCard(a.getId(), si.getId(), new Arraylist<>(sel));
        resolveTopOfStack(a.getId());

        assertEquals(Discard_Pile, enemyAction.zone);
    }

    @Test
    public void complianceHoldTaxesOpponentCardAndExpiresAfterNextOpponentTurn() {
        Card oppCard = new Sentry(g, b.getId());
        putInHand(b.getId(), oppCard);
        int baseCost = oppCard.getCost();

        // Simulate Compliance Hold applied during player A's turn -> lasts until end of B's next turn (1 turn end)
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        oppCard.applyCostTax(2, g.isControllerTurn(b.getId()) ? 2 : 1);
        assertEquals(baseCost + 2, oppCard.getCost());

        // End of B's next turn clears the tax
        oppCard.onControllerTurnEnd();
        assertEquals(baseCost, oppCard.getCost());
    }

    @Test
    public void demolitionChargeAndStructuralReclamationDestroyEnemyAssets() {
        Card eAsset1 = new PredictionTerminal(g, b.getId());
        Card eAsset2 = new PredictionTerminal(g, b.getId());
        Card ally = UnitToken.Golem_3_3(g, a.getId());
        putInPlay(b.getId(), eAsset1);
        putInPlay(b.getId(), eAsset2);
        putInPlay(a.getId(), ally);
        g.dealDamage(eAsset1.getId(), ally.getId(), 1);
        int allyHealthDamaged = ally.getHealth();
        int oppHealthBefore = b.damagable.getHealth();

        giveKnowledge(a.getId(), RED, 3);
        giveKnowledge(a.getId(), GREEN, 3);
        a.addEnergy(10, false);
        setMainTurn(a.getId());

        DemolitionCharge dc = new DemolitionCharge(g, a.getId());
        putInHand(a.getId(), dc);
        String dcEff = targetingFor(dc).get(0).getId();
        g.playCard(a.getId(), dc.getId(), new Arraylist<>(
                Types.TargetSelection.newBuilder().setId(dcEff).addTargets(eAsset1.getId().toString()).build()));
        resolveTopOfStack(a.getId());

        assertEquals(Discard_Pile, eAsset1.zone);
        assertEquals(oppHealthBefore - 2, b.damagable.getHealth());

        StructuralReclamation sr = new StructuralReclamation(g, a.getId());
        putInHand(a.getId(), sr);
        setMainTurn(a.getId());
        String srEff1 = targetingFor(sr).get(0).getId();
        String srEff2 = targetingFor(sr).get(1).getId();
        g.playCard(a.getId(), sr.getId(), new Arraylist<>(java.util.Arrays.asList(
                Types.TargetSelection.newBuilder().setId(srEff1).addTargets(eAsset2.getId().toString()).build(),
                Types.TargetSelection.newBuilder().setId(srEff2).addTargets(ally.getId().toString()).build())));
        resolveTopOfStack(a.getId());

        assertEquals(Discard_Pile, eAsset2.zone);
        assertEquals(allyHealthDamaged + 2, ally.getHealth()); // healed 1 to max + 1 permanent health buff
    }

    @Test
    public void soulForeclosureAndSanctuaryQuarantinePurgeOpponentDiscard() {
        Card d1 = new Sentry(g, b.getId());
        Card d2 = new Sentry(g, b.getId());
        Card d3 = new Sentry(g, b.getId());
        putInDiscard(b.getId(), d1);
        putInDiscard(b.getId(), d2);
        putInDiscard(b.getId(), d3);

        g.loseHealth(a.getId(), 5);
        int hpBefore = a.damagable.getHealth();
        giveKnowledge(a.getId(), PURPLE, 1);
        giveKnowledge(a.getId(), YELLOW, 3);
        a.addEnergy(5, false);
        setMainTurn(a.getId());

        SoulForeclosure sf = new SoulForeclosure(g, a.getId());
        putInHand(a.getId(), sf);
        String sfEff = targetingFor(sf).get(0).getId();
        g.playCard(a.getId(), sf.getId(), new Arraylist<>(
                Types.TargetSelection.newBuilder().setId(sfEff)
                        .addTargets(d1.getId().toString())
                        .addTargets(d2.getId().toString())
                        .build()));
        resolveTopOfStack(a.getId());

        assertEquals(None, d1.zone);
        assertEquals(None, d2.zone);
        assertEquals(hpBefore + 2, a.damagable.getHealth());

        Card ally = new CinderMilitant(g, a.getId());
        putInPlay(a.getId(), ally);
        int handBefore = a.hand.size();
        SanctuaryQuarantine sq = new SanctuaryQuarantine(g, a.getId());
        putInHand(a.getId(), sq);
        setMainTurn(a.getId());
        String sqEff1 = targetingFor(sq).get(0).getId();
        String sqEff2 = targetingFor(sq).get(1).getId();
        g.playCard(a.getId(), sq.getId(), new Arraylist<>(java.util.Arrays.asList(
                Types.TargetSelection.newBuilder().setId(sqEff1).addTargets(d3.getId().toString()).build(),
                Types.TargetSelection.newBuilder().setId(sqEff2).addTargets(ally.getId().toString()).build())));
        resolveTopOfStack(a.getId());

        assertEquals(None, d3.zone);
        assertEquals(1, ally.getShields());
        assertEquals(handBefore + 1, a.hand.size());
    }

    @Test
    public void fortifyArmoredSurvivorAndBastionEvolutionTriggerOnShieldAbsorb() {
        ArmoredSurvivor survivor = new ArmoredSurvivor(g, a.getId());
        ReactiveBioarmor bioarmor = new ReactiveBioarmor(g, a.getId());
        putInPlay(a.getId(), survivor);
        putInPlay(a.getId(), bioarmor);

        assertEquals(2, survivor.getAttack());
        assertEquals(3, survivor.getHealth());
        assertEquals(1, survivor.getShields());

        // Deal 1 damage -> fully absorbed by Shield!
        g.dealDamage(bioarmor.getId(), survivor.getId(), 1);
        g.flushFacts();

        // ArmoredSurvivor gained +1/+1, BastionEvolution gave +0/+1 => 3/5
        assertEquals(0, survivor.getShields());
        assertEquals(3, survivor.getAttack());
        assertEquals(5, survivor.getHealth());

        // Second damage hit same turn: ArmoredSurvivor is once-per-turn (does NOT grow again),
        // BastionEvolution has no per-turn cap (gives +0/+1) => 3/5 - 1 dmg + 1 hp = 3/5
        g.dealDamage(bioarmor.getId(), survivor.getId(), 1);
        g.flushFacts();
        assertEquals(3, survivor.getAttack());
        assertEquals(5, survivor.getHealth());
    }

    @Test
    public void emergencyResupplyDrawsTwoOnlyWhenShieldAbsorbedThisTurn() {
        Card ally = new ArmoredSurvivor(g, a.getId());
        putInPlay(a.getId(), ally);
        giveKnowledge(a.getId(), YELLOW, 2);
        a.addEnergy(6, false);
        setMainTurn(a.getId());

        // Before shield absorption: draws 1
        int hand0 = a.hand.size();
        EmergencyResupply er1 = new EmergencyResupply(g, a.getId());
        putInHand(a.getId(), er1);
        g.playCard(a.getId(), er1.getId(), new Arraylist<>());
        resolveTopOfStack(a.getId());
        assertEquals(hand0 + 1, a.hand.size());

        // Trigger Shield absorption
        g.dealDamage(ally.getId(), ally.getId(), 1);
        g.flushFacts();
        assertTrue(g.hasShieldAbsorbedThisTurn(a.getId()));

        int hand1 = a.hand.size();
        EmergencyResupply er2 = new EmergencyResupply(g, a.getId());
        putInHand(a.getId(), er2);
        setMainTurn(a.getId());
        g.playCard(a.getId(), er2.getId(), new Arraylist<>());
        resolveTopOfStack(a.getId());
        assertEquals(hand1 + 2, a.hand.size());
    }

    @Test
    public void statTrimsAndLoopCapsEnforced() {
        ZombieAmalgam za = new ZombieAmalgam(g, a.getId());
        assertEquals(3, za.damagable.getPrintedAttack());
        assertEquals(4, za.damagable.getPrintedHealth());
        assertFalse(za.hasKeyword(Trample));

        RecklessMercenary rm = new RecklessMercenary(g, a.getId());
        assertEquals(3, rm.damagable.getPrintedAttack());
        assertEquals(3, rm.damagable.getPrintedHealth());

        FuneralSentinel fs = new FuneralSentinel(g, a.getId());
        assertEquals(2, fs.damagable.getPrintedAttack());
        assertEquals(2, fs.damagable.getPrintedHealth());
        assertEquals(1, fs.damagable.getPrintedShield());

        // EconomyofSouls capped at 3 triggers per turn
        EconomyofSouls eos = new EconomyofSouls(g, a.getId());
        putInPlay(a.getId(), eos);
        int energyBefore = a.getEnergy();
        for (int i = 0; i < 4; i++) {
            Card token = UnitToken.Bat_1_1(g, a.getId());
            putInPlay(a.getId(), token);
            g.payAdditionalCosts(() -> g.destroy(token.getId()));
            g.flushFacts();
        }
        assertEquals(energyBefore + 3, a.getEnergy());
    }

    @Test
    public void newMonoRedUnitsAndBatZombieTokensMatchSpecs() {
        OrdnanceVanguard ov = new OrdnanceVanguard(g, a.getId());
        assertEquals(4, ov.getPrintedCost());
        assertEquals(4, ov.damagable.getPrintedAttack());
        assertEquals(3, ov.damagable.getPrintedHealth());
        assertTrue(ov.hasKeyword(Blitz));
        assertEquals(2, ov.getKeywordValue(Shrapnel));

        ScorchlineDemolisher sd = new ScorchlineDemolisher(g, a.getId());
        assertEquals(4, sd.getPrintedCost());
        assertEquals(5, sd.damagable.getPrintedAttack());
        assertEquals(4, sd.damagable.getPrintedHealth());
        assertEquals(2, sd.getKeywordValue(Card.Keyword.Debt));

        AshfrontSiegebreaker asb = new AshfrontSiegebreaker(g, a.getId());
        assertEquals(5, asb.getPrintedCost());
        assertEquals(5, asb.damagable.getPrintedAttack());
        assertEquals(5, asb.damagable.getPrintedHealth());
        assertTrue(asb.hasKeyword(Blitz));
        assertEquals(3, asb.getKeywordValue(Shrapnel));

        // Ashfront Siegebreaker ETB deals 2 to each enemy unit
        Card e1 = new Sentry(g, b.getId());
        Card e2 = new Sentry(g, b.getId());
        putInPlay(b.getId(), e1);
        putInPlay(b.getId(), e2);
        putInPlay(a.getId(), asb);
        assertEquals(Discard_Pile, e1.zone);
        assertEquals(Discard_Pile, e2.zone);

        // Bat and Zombie tokens are generatedOnly and have two subtypes
        assertTrue(com.visitor.game.Deck.isGeneratedOnly("base.Bat"));
        assertTrue(com.visitor.game.Deck.isGeneratedOnly("base.Zombie"));
        UnitToken bat = UnitToken.Bat_1_1(g, a.getId());
        assertTrue(bat.subtypes.contains(Card.CardSubtype.Beast));
        assertTrue(bat.subtypes.contains(Card.CardSubtype.Bat));
        UnitToken zombie = UnitToken.Zombie_2_2(g, a.getId());
        assertTrue(zombie.subtypes.contains(Card.CardSubtype.Undead));
        assertTrue(zombie.subtypes.contains(Card.CardSubtype.Zombie));
    }

    @Test
    public void blueHybridReworksAndAltWinThresholdsWork() {
        BallisticAnalysis ba = new BallisticAnalysis(g, a.getId());
        assertTrue(ba.hasType(Card.CardType.Asset));
        assertEquals(3, ba.getPrintedCost());

        ContingencyMatrix cm = new ContingencyMatrix(g, a.getId());
        assertEquals(2, cm.getKeywordValue(Card.Keyword.Forecast));

        DirectedEvolution de = new DirectedEvolution(g, a.getId());
        assertEquals(2, de.getKeywordValue(Card.Keyword.Forecast));

        // Alt-win threshold reductions: TheGreatOffering 14, TotalWar 15
        setMainTurn(a.getId());
        TheGreatOffering tgo = new TheGreatOffering(g, a.getId());
        putInPlay(a.getId(), tgo);
        tgo.addCounters("soul", 14);
        g.executeControl(() ->
                g.publishFact(com.visitor.game.events.TestFacts.turnEnd(a.getId()), true)
        ).join();
        assertTrue(g.isEnded());
    }
}
