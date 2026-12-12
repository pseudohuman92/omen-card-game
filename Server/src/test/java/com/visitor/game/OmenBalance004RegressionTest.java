package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.Types;
import com.visitor.sets.base.Bonebreaker;
import com.visitor.sets.base.InsurgentCommander;
import com.visitor.sets.base.NeuralShutdown;
import com.visitor.sets.base.RecklessMercenary;
import com.visitor.sets.base.SignalInterruption;
import com.visitor.sets.set2.AshenReclaimer;
import com.visitor.sets.set2.DefensiveCalculation;
import com.visitor.sets.set2.MemorialWard;
import com.visitor.sets.set2.MnemonicReclaimer;
import com.visitor.sets.set2.PredictiveShielding;
import org.junit.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.*;
import static org.junit.Assert.*;

/**
 * Consolidated regressions for OMEN-BALANCE-004:
 * 1. Approved Set 2 hybrid buffs & Blue disruption soft nerfs.
 * 2. Draft hybrid-pair normalized collation (eliminating Purple/Red 2x skew).
 * 3. DraftAi valuation fix for narrow Blitz lords / inefficient bodies (InsurgentCommander).
 * 4. AiStrategy self-sacrifice sequencing (defer pre-combat ready attackers, avoid sacrificing bombs,
 *    and score enemy targets properly on sacrifice+removal spells).
 */
public class OmenBalance004RegressionTest {

    @Test
    public void approvedCardBalanceAdjustmentsMatchSpec() {
        Game game = new Game(404L);
        try {
            Player p1 = new Player(game, "P1", new String[0]);
            Player p2 = new Player(game, "P2", new String[0]);
            game.addPlayers(p1, p2);
            game.stopActiveClock();
            p1.clock.interrupt();
            p2.clock.interrupt();
            UUID owner = p1.getId();

            MnemonicReclaimer mr = new MnemonicReclaimer(game, owner);
            assertEquals(3, mr.getCost());
            assertEquals(Integer.valueOf(1), mr.knowledge.get(BLUE));
            assertEquals(Integer.valueOf(1), mr.knowledge.get(PURPLE));
            assertEquals(2, mr.getAttack());
            assertEquals(4, mr.getHealth());

            AshenReclaimer ar = new AshenReclaimer(game, owner);
            assertEquals(4, ar.getCost());
            assertEquals(Integer.valueOf(1), ar.knowledge.get(PURPLE));
            assertEquals(Integer.valueOf(1), ar.knowledge.get(RED));
            assertEquals(4, ar.getAttack());
            assertEquals(4, ar.getHealth());

            MemorialWard mw = new MemorialWard(game, owner);
            assertEquals(2, mw.getCost());
            assertEquals(Integer.valueOf(1), mw.knowledge.get(PURPLE));
            assertEquals(Integer.valueOf(1), mw.knowledge.get(YELLOW));

            DefensiveCalculation dc = new DefensiveCalculation(game, owner);
            assertEquals(2, dc.getCost());
            assertEquals(Integer.valueOf(1), dc.knowledge.get(BLUE));
            assertEquals(Integer.valueOf(1), dc.knowledge.get(YELLOW));
            assertTrue("DefensiveCalculation should include Forecast 1", dc.text.contains("Forecast 1."));

            PredictiveShielding ps = new PredictiveShielding(game, owner);
            assertEquals(3, ps.getCost());
            assertEquals(Integer.valueOf(1), ps.knowledge.get(BLUE));
            assertEquals(Integer.valueOf(1), ps.knowledge.get(YELLOW));
            assertTrue("PredictiveShielding should include Forecast 1 on enter play",
                    ps.text.contains("When this Asset enters play, Forecast 1."));

            NeuralShutdown ns = new NeuralShutdown(game, owner);
            assertEquals(2, ns.getCost());
            assertEquals(Integer.valueOf(2), ns.knowledge.get(BLUE));

            SignalInterruption si = new SignalInterruption(game, owner);
            assertEquals(2, si.getCost());
            assertEquals(Integer.valueOf(3), si.knowledge.get(BLUE));
        } finally {
            game.close();
        }
    }

    @Test
    public void draftCollationNormalizesAllTenHybridPairsToEqualWeightAndOfferRate() {
        List<String> pool = Draft.poolForSets(HelperFunctions.ALL_SETS);
        double[] weights = Draft.normalizedPoolWeights(pool);
        assertEquals(pool.size(), weights.length);

        Game dummy = new Game(405L);
        Map<Set<Types.Knowledge>, Double> pairTotalWeight = new HashMap<>();
        Map<Set<Types.Knowledge>, Integer> pairCardCounts = new HashMap<>();
        Map<String, Set<Types.Knowledge>> hybridPairByClass = new HashMap<>();
        try {
            Player p1 = new Player(dummy, "Probe1", new String[0]);
            Player p2 = new Player(dummy, "Probe2", new String[0]);
            dummy.addPlayers(p1, p2);
            dummy.stopActiveClock();
            p1.clock.interrupt();
            p2.clock.interrupt();

            for (int i = 0; i < pool.size(); i++) {
                Card c = HelperFunctions.createCard(dummy, p1.getId(), pool.get(i));
                EnumSet<Types.Knowledge> colors = EnumSet.noneOf(Types.Knowledge.class);
                for (Map.Entry<Types.Knowledge, Integer> e : c.knowledge.entrySet()) {
                    if (e.getKey() != NONE && e.getValue() != null && e.getValue() > 0) {
                        colors.add(e.getKey());
                    }
                }
                if (colors.isEmpty() && c.types.contains(Card.CardType.Tome) && c.text != null) {
                    if (c.text.contains("{B}")) colors.add(BLUE);
                    if (c.text.contains("{G}")) colors.add(GREEN);
                    if (c.text.contains("{P}")) colors.add(PURPLE);
                    if (c.text.contains("{R}")) colors.add(RED);
                    if (c.text.contains("{Y}")) colors.add(YELLOW);
                }
                if (colors.size() == 2) {
                    hybridPairByClass.put(pool.get(i), colors);
                    pairTotalWeight.merge(colors, weights[i], Double::sum);
                    pairCardCounts.merge(colors, 1, Integer::sum);
                } else {
                    assertEquals("Non-hybrid card should keep weight 1.0: " + pool.get(i), 1.0, weights[i], 1e-9);
                }
            }
        } finally {
            dummy.close();
        }

        assertEquals("Expected all 10 dual-color hybrid pairs in Set 1+2 pool", 10, pairTotalWeight.size());
        EnumSet<Types.Knowledge> pr = EnumSet.of(PURPLE, RED);
        assertEquals("Purple/Red has 14 hybrid cards", Integer.valueOf(14), pairCardCounts.get(pr));
        for (Map.Entry<Set<Types.Knowledge>, Double> e : pairTotalWeight.entrySet()) {
            assertEquals("Every hybrid pair must have normalized total weight 7.0: " + e.getKey(),
                    7.0, e.getValue(), 1e-6);
        }

        // Monte Carlo verification over 3,000 packs: Purple/Red offer share matches the average of the other 9 pairs.
        Random rng = new Random(20261212L);
        Map<Set<Types.Knowledge>, Integer> offersByPair = new HashMap<>();
        for (int i = 0; i < 3000; i++) {
            List<String> pack = Draft.sampleNormalizedPack(pool, 3, rng::nextDouble);
            assertEquals(3, pack.size());
            for (String cls : pack) {
                Set<Types.Knowledge> pair = hybridPairByClass.get(cls);
                if (pair != null) {
                    offersByPair.merge(pair, 1, Integer::sum);
                }
            }
        }
        int prOffers = offersByPair.getOrDefault(pr, 0);
        double otherAvg = offersByPair.entrySet().stream()
                .filter(e -> !e.getKey().equals(pr))
                .mapToInt(Map.Entry::getValue)
                .average()
                .orElse(0.0);
        assertTrue("Expected Purple/Red offers (" + prOffers + ") within 20% of other hybrid pairs avg (" + otherAvg + ")",
                Math.abs(prOffers - otherAvg) / otherAvg < 0.20);
    }

    @Test
    public void draftAiDoesNotOvervalueInsurgentCommanderOverEfficientBodies() {
        Game game = new Game(406L);
        try {
            Player p1 = new Player(game, "Drafter", new String[0]);
            Player p2 = new Player(game, "Opp", new String[0]);
            game.addPlayers(p1, p2);
            game.stopActiveClock();
            p1.clock.interrupt();
            p2.clock.interrupt();
            UUID owner = p1.getId();

            Card commander = new InsurgentCommander(game, owner);
            Card mercenary = new RecklessMercenary(game, owner);
            Card bonebreaker = new Bonebreaker(game, owner);

            double cmdVal = DraftAi.improvedCardValue(commander, commander.toCardMessage().build());
            double mercVal = DraftAi.improvedCardValue(mercenary, mercenary.toCardMessage().build());
            double boneVal = DraftAi.improvedCardValue(bonebreaker, bonebreaker.toCardMessage().build());

            assertTrue("Efficient 2-drop RecklessMercenary (" + mercVal + ") should outscore narrow Blitz lord InsurgentCommander (" + cmdVal + ")",
                    mercVal > cmdVal);
            assertTrue("Premier threat Bonebreaker (" + boneVal + ") should outscore InsurgentCommander (" + cmdVal + ")",
                    boneVal > cmdVal);

            DraftAi ai = new DraftAi(DraftAi.StrategyProfile.IMPROVED);
            Card chosen = ai.choose(Arrays.asList(commander, mercenary), List.of(), 0);
            assertSame("DraftAi should pick RecklessMercenary over InsurgentCommander pack 1 pick 1", mercenary, chosen);
        } finally {
            game.close();
        }
    }

    @Test
    public void aiStrategyDefersSacrificingReadyAttackerPreCombatAndPreservesBombs() {
        UUID aiId = UUID.randomUUID();
        UUID oppId = UUID.randomUUID();
        String altarId = UUID.randomUUID().toString();
        String abilityId = UUID.randomUUID().toString();
        String bombId = UUID.randomUUID().toString();
        String fodderId = UUID.randomUUID().toString();

        Types.CardP bomb = Types.CardP.newBuilder()
                .setId(bombId)
                .setName("Big Demon")
                .setController(aiId.toString())
                .addTypes("Unit")
                .setPlayable(Types.PlayableP.newBuilder().setCost("4"))
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCanAttack(true)
                        .setCombat(Types.Combat.newBuilder()
                                .setAttack(4).setHealth(4).setShield(0)))
                .build();

        Types.CardP fodder = Types.CardP.newBuilder()
                .setId(fodderId)
                .setName("Bone Token")
                .setController(aiId.toString())
                .addTypes("Unit")
                .addAbilityKeywords("Decay")
                .setDescription("When this unit dies, draw a card.")
                .setPlayable(Types.PlayableP.newBuilder().setCost("1"))
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCanAttack(false)
                        .setCombat(Types.Combat.newBuilder()
                                .setAttack(1).setHealth(1).setShield(0)))
                .build();

        Types.CardP altarBombOnly = Types.CardP.newBuilder()
                .setId(altarId)
                .setName("Bone Altar")
                .setController(aiId.toString())
                .addTypes("Asset")
                .setDescription("{Use}, Sacrifice an allied unit: Forecast 1.")
                .setActivatable(Types.ActivatableP.newBuilder()
                        .setCanActivate(true)
                        .addActivateTargets(Types.TargetingAbility.newBuilder()
                                .setId(abilityId)
                                .setText("{Use}, Sacrifice an allied unit: Forecast 1.")
                                .addTargets(Types.Targeting.newBuilder()
                                        .setId("t1").setMinTargets(1).setMaxTargets(1)
                                        .setTargetMessage("Sacrifice an allied unit.")
                                        .addPossibleTargets(bombId))))
                .build();

        // 1. MAIN_AFTER with ONLY a 4/4 bomb: AI must PASS rather than sacrifice its 4/4 to Forecast 1.
        Types.GameStateP bombOnlyState = Types.GameStateP.newBuilder()
                .setActivePlayer(aiId.toString())
                .setPhase(Types.Phase.MAIN_AFTER)
                .setPlayer(Types.Player.newBuilder()
                        .setId(aiId.toString()).setHealth(20).setEnergy(3).setMaxEnergy(4)
                        .addPlay(bomb).addPlay(altarBombOnly))
                .setOpponent(Types.Player.newBuilder().setId(oppId.toString()).setHealth(20))
                .build();
        ClientGameMessages.ClientGameMessage bombResp = AiStrategy.respond(
                ServerGameMessages.ServerGameMessage.newBuilder()
                        .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder().setGame(bombOnlyState))
                        .build(),
                aiId, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue("AI should pass instead of sacrificing a 4/4 bomb to Bone Altar", bombResp.hasPass());

        // 2. MAIN_AFTER with both 4/4 bomb AND 1/1 Decay death-trigger fodder: AI activates Bone Altar targeting fodder!
        Types.CardP altarBoth = altarBombOnly.toBuilder()
                .setActivatable(Types.ActivatableP.newBuilder()
                        .setCanActivate(true)
                        .addActivateTargets(Types.TargetingAbility.newBuilder()
                                .setId(abilityId)
                                .setText("{Use}, Sacrifice an allied unit: Forecast 1.")
                                .addTargets(Types.Targeting.newBuilder()
                                        .setId("t1").setMinTargets(1).setMaxTargets(1)
                                        .setTargetMessage("Sacrifice an allied unit.")
                                        .addPossibleTargets(bombId)
                                        .addPossibleTargets(fodderId))))
                .build();
        Types.GameStateP fodderState = Types.GameStateP.newBuilder()
                .setActivePlayer(aiId.toString())
                .setPhase(Types.Phase.MAIN_AFTER)
                .setPlayer(Types.Player.newBuilder()
                        .setId(aiId.toString()).setHealth(20).setEnergy(3).setMaxEnergy(4)
                        .addPlay(bomb).addPlay(fodder).addPlay(altarBoth))
                .setOpponent(Types.Player.newBuilder().setId(oppId.toString()).setHealth(20))
                .build();
        ClientGameMessages.ClientGameMessage fodderResp = AiStrategy.respond(
                ServerGameMessages.ServerGameMessage.newBuilder()
                        .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder().setGame(fodderState))
                        .build(),
                aiId, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue("AI should activate Bone Altar when cheap Decay fodder is available", fodderResp.hasActivateCard());
        assertEquals(fodderId, fodderResp.getActivateCard().getTargets(0).getTargets(0));
    }

    @Test
    public void aiStrategyScoresEnemyTargetsPositivelyOnSacrificeRemovalSpells() {
        UUID aiId = UUID.randomUUID();
        UUID oppId = UUID.randomUUID();
        String spellId = UUID.randomUUID().toString();
        String fodderId = UUID.randomUUID().toString();
        String smallEnemyId = UUID.randomUUID().toString();
        String bigEnemyId = UUID.randomUUID().toString();

        Types.CardP fodder = Types.CardP.newBuilder()
                .setId(fodderId)
                .setName("Bone Token")
                .setController(aiId.toString())
                .addTypes("Unit")
                .setPlayable(Types.PlayableP.newBuilder().setCost("1"))
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCanAttack(false)
                        .setCombat(Types.Combat.newBuilder().setAttack(1).setHealth(1)))
                .build();

        Types.CardP smallEnemy = Types.CardP.newBuilder()
                .setId(smallEnemyId)
                .setName("Scout")
                .setController(oppId.toString())
                .addTypes("Unit")
                .setPlayable(Types.PlayableP.newBuilder().setCost("1"))
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCombat(Types.Combat.newBuilder().setAttack(1).setHealth(1)))
                .build();

        Types.CardP bigEnemy = Types.CardP.newBuilder()
                .setId(bigEnemyId)
                .setName("Siege Behemoth")
                .setController(oppId.toString())
                .addTypes("Unit")
                .setPlayable(Types.PlayableP.newBuilder().setCost("6"))
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCombat(Types.Combat.newBuilder().setAttack(6).setHealth(6)))
                .build();

        Types.CardP soulForSoul = Types.CardP.newBuilder()
                .setId(spellId)
                .setName("A Soul for a Soul")
                .setController(aiId.toString())
                .addTypes("Action")
                .setDescription("Additional Cost — Sacrifice an allied unit.\nDestroy target enemy unit.")
                .setPlayable(Types.PlayableP.newBuilder()
                        .setCost("1")
                        .setCanPlay(true)
                        .addPlayTargets(Types.Targeting.newBuilder()
                                .setId("g_ally").setMinTargets(1).setMaxTargets(1)
                                .setTargetMessage("Select an ally unit to destroy.")
                                .addPossibleTargets(fodderId))
                        .addPlayTargets(Types.Targeting.newBuilder()
                                .setId("g_enemy").setMinTargets(1).setMaxTargets(1)
                                .setTargetMessage("Select an enemy unit to destroy.")
                                .addPossibleTargets(smallEnemyId)
                                .addPossibleTargets(bigEnemyId)))
                .build();

        Types.GameStateP state = Types.GameStateP.newBuilder()
                .setActivePlayer(aiId.toString())
                .setPhase(Types.Phase.MAIN_BEFORE)
                .setPlayer(Types.Player.newBuilder()
                        .setId(aiId.toString()).setHealth(20).setEnergy(3).setMaxEnergy(3)
                        .addHand(soulForSoul).addPlay(fodder))
                .setOpponent(Types.Player.newBuilder()
                        .setId(oppId.toString()).setHealth(20)
                        .addPlay(smallEnemy).addPlay(bigEnemy))
                .build();

        ClientGameMessages.ClientGameMessage resp = AiStrategy.respond(
                ServerGameMessages.ServerGameMessage.newBuilder()
                        .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder().setGame(state))
                        .build(),
                aiId, AiStrategy.StrategyProfile.IMPROVED);

        assertTrue("AI should cast A Soul for a Soul to trade 1/1 fodder for 6/6 threat", resp.hasPlayCard());
        assertEquals(fodderId, resp.getPlayCard().getTargets(0).getTargets(0));
        assertEquals("AI must target the highest-threat enemy (6/6), not the 1/1",
                bigEnemyId, resp.getPlayCard().getTargets(1).getTargets(0));
    }
}
