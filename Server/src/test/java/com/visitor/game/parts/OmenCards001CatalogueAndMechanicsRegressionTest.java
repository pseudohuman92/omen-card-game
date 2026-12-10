package com.visitor.game.parts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.properties.Playable;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Spell;
import com.visitor.game.Deck;
import com.visitor.game.Draft;
import com.visitor.game.Event;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.Player;
import com.visitor.game.TransformCatalog;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import com.visitor.sets.base.AbsoluteUnderstanding;
import com.visitor.sets.base.AcceleratedLearning;
import com.visitor.sets.base.AegisCommander;
import com.visitor.sets.base.AegisHighCommander;
import com.visitor.sets.base.AlphaPredator;
import com.visitor.sets.base.AltarofAscension;
import com.visitor.sets.base.ApexPredator;
import com.visitor.sets.base.Banish;
import com.visitor.sets.base.BarrierEngineer;
import com.visitor.sets.base.Bioinformatics;
import com.visitor.sets.base.BloodPrice;
import com.visitor.sets.base.CitadelConstructionSite;
import com.visitor.sets.base.CommandCenter;
import com.visitor.sets.base.CorpseGrafter;
import com.visitor.sets.base.DefenseNetwork;
import com.visitor.sets.base.EvolutionaryIncubator;
import com.visitor.sets.base.EvolutionaryInsight;
import com.visitor.sets.base.ExperimentalBreakthrough;
import com.visitor.sets.base.ExperimentalDrone;
import com.visitor.sets.base.ForbiddenResurrection;
import com.visitor.sets.base.GraveRetrieval;
import com.visitor.sets.base.InsurgentCommander;
import com.visitor.sets.base.KeeperoftheDead;
import com.visitor.sets.base.KnowledgeOverload;
import com.visitor.sets.base.PredictiveDrone;
import com.visitor.sets.base.ProbabilityEngine;
import com.visitor.sets.base.Prohibit;
import com.visitor.sets.base.ProtectiveField;
import com.visitor.sets.base.QuantumReactor;
import com.visitor.sets.base.QuantumTechnician;
import com.visitor.sets.base.RealityArchitect;
import com.visitor.sets.base.Ressurrector;
import com.visitor.sets.base.SanctuaryofRemains;
import com.visitor.sets.base.SecurityOfficer;
import com.visitor.sets.base.ShieldBarrage;
import com.visitor.sets.base.ShieldTechnician;
import com.visitor.sets.base.SingularityProtocol;
import com.visitor.sets.base.SoulArchivist;
import com.visitor.sets.base.Stormtrooper;
import com.visitor.sets.base.TheBloodworks;
import com.visitor.sets.base.TheIronCitadel;
import com.visitor.sets.base.TheProgenitor;
import com.visitor.sets.base.TheUnhallowed;
import com.visitor.sets.base.ZombieAmalgam;
import com.visitor.sets.token.UnitToken;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.visitor.card.Card.CardSubtype.Amalgam;
import static com.visitor.card.Card.CardSubtype.Undead;
import static com.visitor.card.Card.CardSubtype.Zombie;
import static com.visitor.card.Card.Keyword.Forecast;
import static com.visitor.card.Card.Keyword.Insight;
import static com.visitor.card.Card.Keyword.Killer;
import static com.visitor.card.Card.Keyword.Regenerate;
import static com.visitor.card.Card.Keyword.Retaliate;
import static com.visitor.card.Card.Keyword.Trample;
import static com.visitor.game.parts.Base.Zone.Deck;
import static com.visitor.game.parts.Base.Zone.Discard_Pile;
import static com.visitor.game.parts.Base.Zone.Hand;
import static com.visitor.game.parts.Base.Zone.Play;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Consolidated end-to-end catalogue parity, shared lifecycle, and 2026-12-10 user-ruling
 * regression suite for OMEN-CARDS-001.
 */
public class OmenCards001CatalogueAndMechanicsRegressionTest {

    private static final class DeterministicGame extends Game {
        @Override
        public Arraylist<UUID> selectFromZone(
                UUID player,
                Base.Zone zone,
                Predicate<Targetable> valid,
                int min,
                int max,
                String message) {
            Arraylist<UUID> result = new Arraylist<>();
            for (Targetable candidate : getAllFrom(player, zone, valid)) {
                if (result.size() >= max) break;
                result.add(candidate.getId());
            }
            if (result.size() < min) {
                throw new AssertionError("Insufficient valid targets for prompt: " + message);
            }
            return result;
        }

        @Override
        public void forecast(UUID playerId, int count) {
            if (count < 0) throw new IllegalArgumentException("Negative Forecast count");
            com.visitor.game.Deck deck = getPlayer(playerId).deck;
            Arraylist<Card> inspected = deck.getFromTop(count);
            if (inspected.isEmpty()) return;
            List<UUID> top = new ArrayList<>();
            for (Card card : inspected) top.add(card.getId());
            deck.reorderForecast(inspected.size(), top, Collections.emptyList());
            onForecastCompleted(playerId, inspected.size(), 0);
        }
    }

    private GameTestFixture f;
    private Game g;
    private Player a;
    private Player b;

    @Before
    public void setUp() {
        f = new GameTestFixture(new DeterministicGame());
        g = f.game;
        a = f.player;
        b = f.opponent;
        g.installSourceOwnedTransforms();
    }

    @After
    public void tearDown() throws Exception {
        f.close();
    }

    private void fund(Player p, int energy, Types.Knowledge color, int amount) {
        p.addEnergy(energy, false);
        if (amount > 0) {
            p.knowledgePool.put(color, amount);
        }
    }

    private <T extends Card> T board(T card, Player owner) {
        f.play(card, owner);
        card.enterPlay();
        g.processEvents();
        return card;
    }

    private <T extends Card> T discard(T card, Player owner) {
        card.zone = Discard_Pile;
        owner.discardPile.add(card);
        return card;
    }

    private void resolveTop() {
        g.pass(b.getId());
        g.pass(a.getId());
    }

    private Types.TargetSelection selectGroup(Types.Targeting group, UUID... ids) {
        Types.TargetSelection.Builder builder = Types.TargetSelection.newBuilder().setId(group.getId());
        for (UUID id : ids) builder.addTargets(id.toString());
        return builder.build();
    }

    private Arraylist<Types.TargetSelection> selections(Types.TargetSelection... items) {
        Arraylist<Types.TargetSelection> list = new Arraylist<>();
        list.addAll(Arrays.asList(items));
        return list;
    }

    private Types.AttackerAssignment assignAttack(Card attacker, UUID targetId) {
        return Types.AttackerAssignment.newBuilder()
                .setAttackerId(attacker.getId().toString())
                .setAttacksTo(targetId.toString())
                .build();
    }

    private Types.BlockerAssignment assignBlock(Card blocker, Card attacker) {
        return Types.BlockerAssignment.newBuilder()
                .setBlockerId(blocker.getId().toString())
                .setBlockedBy(attacker.getId().toString())
                .build();
    }

    private void advanceGlobalTurnAndStart(Player turnOwner) throws Exception {
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, g.currentGlobalTurn() + 1);
        g.addEvent(Event.turnStart(turnOwner.getId()), true);
    }

    private static Path resolveCataloguePath() {
        Path fromServer = Paths.get("..", "Guides", "omen_cards.json");
        if (Files.exists(fromServer)) return fromServer;
        return Paths.get("Guides", "omen_cards.json");
    }

    // -------------------------------------------------------------------------
    // 1. 257-Card Runtime-to-JSON Parity & Catalogue Hygiene (3 tests)
    // -------------------------------------------------------------------------

    @Test
    @SuppressWarnings("unchecked")
    public void all257ApprovedCardsMatchAuthoritativeCatalogueJsonMetadata() throws Exception {
        String raw = new String(Files.readAllBytes(resolveCataloguePath()), StandardCharsets.UTF_8);
        JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
        JsonArray cards = root.getAsJsonArray("cards");
        assertEquals(257, cards.size());

        List<String> packageClasses = HelperFunctions.getClassesInPackage("com.visitor.sets.base");
        Set<String> runtimeIds = new HashSet<>();
        for (String cls : packageClasses) runtimeIds.add("base." + cls);
        assertEquals("Exact 257 Java card classes in com.visitor.sets.base", 257, runtimeIds.size());

        f.setPhase(Types.Phase.ATTACK_PLAY, a.getId(), a.getId());
        Field playableField = Card.class.getDeclaredField("playable");
        playableField.setAccessible(true);
        Field timingField = Playable.class.getDeclaredField("playTimingCondition");
        timingField.setAccessible(true);

        Set<String> jsonIds = new HashSet<>();
        for (JsonElement element : cards) {
            JsonObject spec = element.getAsJsonObject();
            String id = spec.get("id").getAsString();
            assertTrue("Duplicate JSON card ID: " + id, jsonIds.add(id));
            assertTrue("Missing Java class for " + id, runtimeIds.contains(id));

            Card card = HelperFunctions.createCard(g, a.getId(), id);
            assertNotNull("Failed to instantiate " + id, card);
            assertEquals(id + " name", spec.get("name").getAsString(), card.name);
            assertEquals(id + " text", spec.get("text").getAsString(), card.text);

            Set<String> expectedTypes = new HashSet<>();
            for (JsonElement t : spec.getAsJsonArray("types")) {
                String typeName = t.getAsString();
                expectedTypes.add("Action".equals(typeName) ? "Spell" : typeName);
            }
            Set<String> actualTypes = new HashSet<>();
            for (Card.CardType ct : card.types) actualTypes.add(ct.name());
            assertEquals(id + " types", expectedTypes, actualTypes);

            boolean isTome = expectedTypes.contains("Tome");
            boolean isAction = expectedTypes.contains("Spell");

            if (!isAction) {
                List<String> expectedSubtypes = new ArrayList<>();
                for (JsonElement st : spec.getAsJsonArray("subtypes")) expectedSubtypes.add(st.getAsString());
                List<String> actualSubtypes = new ArrayList<>();
                for (Card.CardSubtype st : card.subtypes) actualSubtypes.add(st.name());
                assertEquals(id + " subtypes", expectedSubtypes, actualSubtypes);
            }

            if (isTome) {
                assertFalse(id + " Tome must not be playable", card.isPlayable());
                assertTrue(id + " Tome must be studiable", card.isStudiable());
                assertEquals(id + " Tome printedCost fallback", 0, card.getPrintedCost());
            } else {
                assertTrue(id + " non-Tome must be playable", card.isPlayable());
                assertEquals(id + " essenceCost", spec.get("essenceCost").getAsInt(), card.getPrintedCost());

                Map<String, Integer> expectedKnowledge = new HashMap<>();
                JsonObject kr = spec.getAsJsonObject("knowledgeRequirements");
                for (Map.Entry<String, JsonElement> entry : kr.entrySet()) {
                    if (entry.getValue().getAsInt() > 0) {
                        expectedKnowledge.put(entry.getKey(), entry.getValue().getAsInt());
                    }
                }
                Map<String, Integer> actualKnowledge = new HashMap<>();
                card.knowledge.forEach((k, v) -> {
                    if (v > 0) actualKnowledge.put(k.name(), v);
                });
                assertEquals(id + " knowledgeRequirements", expectedKnowledge, actualKnowledge);

                boolean expectedFast = false;
                for (JsonElement st : spec.getAsJsonArray("supertypes")) {
                    if ("Fast".equals(st.getAsString())) expectedFast = true;
                }
                Playable p = (Playable) playableField.get(card);
                Supplier<Boolean> timing = (Supplier<Boolean>) timingField.get(p);
                assertEquals(id + " Fast/Slow play timing", expectedFast, Boolean.TRUE.equals(timing.get()));
            }

            if (!spec.get("printedStats").isJsonNull()) {
                JsonObject stats = spec.getAsJsonObject("printedStats");
                assertNotNull(id + " damagable", card.damagable);
                assertEquals(id + " attack", stats.get("attack").getAsInt(), card.damagable.getPrintedAttack());
                assertEquals(id + " health", stats.get("health").getAsInt(), card.damagable.getPrintedHealth());
                assertEquals(id + " shield", stats.get("shield").getAsInt(), card.damagable.getPrintedShield());
            }

            Map<String, Integer> expectedKeywords = new HashMap<>();
            for (Map.Entry<String, JsonElement> kw : spec.getAsJsonObject("keywords").entrySet()) {
                expectedKeywords.put(kw.getKey(), kw.getValue().getAsInt());
            }
            Map<String, Integer> actualKeywords = new HashMap<>();
            card.getKeywords().forEach((k, v) -> actualKeywords.put(k.name(), v));
            assertEquals(id + " keywords", expectedKeywords, actualKeywords);
        }
        assertEquals("No extra classes outside omen_cards.json", jsonIds, runtimeIds);
    }

    @Test
    public void all26TransformPairsAnd31GeneratedOnlyCardsEnforceCollectionAndDraftExclusion() {
        assertEquals(26, TransformCatalog.links().size());
        Set<String> expectedGeneratedOnly = new HashSet<>(TransformCatalog.links().values());
        expectedGeneratedOnly.addAll(Arrays.asList(
                "base.PredictionTerminal",
                "base.IncubationPod",
                "base.BoneAltar",
                "base.AmmunitionCache",
                "base.ShieldStation"));
        assertEquals(31, expectedGeneratedOnly.size());

        for (Map.Entry<String, String> pair : TransformCatalog.links().entrySet()) {
            Card source = HelperFunctions.createCard(g, a.getId(), pair.getKey());
            assertNotNull(pair.getKey(), source);
            Card dest = source.createTransformDestination();
            assertNotNull(pair.getValue(), dest);
            assertEquals(pair.getValue(), "base." + dest.getClass().getSimpleName());
            assertFalse(pair.getKey() + " source must be collectible", com.visitor.game.Deck.isGeneratedOnly(pair.getKey()));
            assertTrue(pair.getValue() + " destination must be generated-only", com.visitor.game.Deck.isGeneratedOnly(pair.getValue()));
        }

        for (String generatedId : expectedGeneratedOnly) {
            assertTrue(generatedId, com.visitor.game.Deck.isGeneratedOnly(generatedId));
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new com.visitor.game.Deck(g, a.getId(), new String[]{"1;" + generatedId}));
        }

        Arraylist<Card> collection = HelperFunctions.getCollection();
        assertEquals(226, collection.size());
        for (Card c : collection) {
            String id = "base." + c.getClass().getSimpleName();
            assertFalse("Generated-only leaked into getCollection(): " + id, expectedGeneratedOnly.contains(id));
        }

        assertEquals(226, Draft.cardClasses.size());
        for (String cls : Draft.cardClasses) {
            assertFalse("Generated-only leaked into Draft.cardClasses: " + cls, expectedGeneratedOnly.contains("base." + cls));
        }
    }

    @Test
    public void deckDisplayNameLookupResolvesRenamedCatalogueNamesAndRejectsGeneratedDisplayNames() {
        com.visitor.game.Deck imported = new com.visitor.game.Deck(g, a.getId(), new String[]{
                "1;base.Mortuary Reanimator",
                "1;base.Interdiction",
                "1;base.Neural Overload",
                "1;base.Reliquary of the Fallen",
                "1;base.Barrier Discharge",
                "1;base.Combat Intelligence Center"
        });
        assertEquals(6, imported.size());
        Set<Class<?>> resolvedClasses = new HashSet<>();
        for (Card card : imported) resolvedClasses.add(card.getClass());
        assertTrue(resolvedClasses.contains(Ressurrector.class));
        assertTrue(resolvedClasses.contains(Banish.class));
        assertTrue(resolvedClasses.contains(KnowledgeOverload.class));
        assertTrue(resolvedClasses.contains(SanctuaryofRemains.class));
        assertTrue(resolvedClasses.contains(ShieldBarrage.class));
        assertTrue(resolvedClasses.contains(CommandCenter.class));

        assertThrows(
                IllegalArgumentException.class,
                () -> new com.visitor.game.Deck(g, a.getId(), new String[]{"1;base.Apex Predator"}));
        assertThrows(
                IllegalArgumentException.class,
                () -> new com.visitor.game.Deck(g, a.getId(), new String[]{"1;base.The Iron Citadel"}));
        assertThrows(
                IllegalArgumentException.class,
                () -> new com.visitor.game.Deck(g, a.getId(), new String[]{"1;base.Prediction Terminal"}));
    }

    // -------------------------------------------------------------------------
    // 2. Insight N Cost Discount, Cost Locking, QuantumReactor & SingularityProtocol (3 tests)
    // -------------------------------------------------------------------------

    @Test
    public void insightDiscountsByExcessBlueRespectsCapAndZeroFloor() {
        RealityArchitect architect = f.hand(new RealityArchitect(g, a.getId()), a);
        AbsoluteUnderstanding understanding = f.hand(new AbsoluteUnderstanding(g, a.getId()), a);
        Card cheapInsight = f.hand(new Spell(g, "Cheap Insight", 1, new CounterMap<>(BLUE, 1), "", a.getId()) {
            {
                addIntrinsicPrintedKeyword(Insight, 3);
            }
        }, a);

        a.knowledgePool.put(BLUE, 2);
        assertEquals(4, architect.getCost());
        assertEquals(0, cheapInsight.getCost()); // 1 excess Blue over {B} floors cost 1 -> 0.

        a.knowledgePool.put(BLUE, 3);
        assertEquals(3, architect.getCost());

        a.knowledgePool.put(BLUE, 4);
        assertEquals(3, architect.getCost()); // Capped at Insight 1.
        assertEquals(7, understanding.getCost()); // Exact {B}{B}{B}{B} requirement -> 0 excess.

        a.knowledgePool.put(BLUE, 6);
        assertEquals(5, understanding.getCost()); // 2 excess Blue.

        a.knowledgePool.put(BLUE, 10);
        assertEquals(4, understanding.getCost()); // Capped at Insight 3 (7 - 3 = 4).
        assertEquals(0, cheapInsight.getCost()); // Floored at {0}.
    }

    @Test
    public void insightLocksPlayCostAtAcceptanceAndTriggersSingularityProtocol() {
        fund(a, 10, BLUE, 6);
        board(new SingularityProtocol(g, a.getId()), a);
        SecurityOfficer enemy = board(new SecurityOfficer(g, b.getId()), b);
        enemy.removeShields(1);
        assertEquals(3, enemy.getHealth());

        // Undiscounted Action (cost 1 == printed 1) must NOT trigger Singularity Protocol damage.
        AcceleratedLearning learning = f.hand(new AcceleratedLearning(g, a.getId()), a);
        g.playCard(a.getId(), learning.getId(), new Arraylist<>());
        assertEquals(3, enemy.getHealth());
        resolveTop();

        // Now at 7{B} (after AcceleratedLearning), AbsoluteUnderstanding (printed 7, {B}4, Insight 3) costs 4.
        AbsoluteUnderstanding understanding = f.hand(new AbsoluteUnderstanding(g, a.getId()), a);
        assertEquals(4, understanding.getCost());
        int energyBefore = a.getEnergy();
        g.playCard(a.getId(), understanding.getId(), new Arraylist<>());
        assertEquals(energyBefore - 4, a.getEnergy());
        assertEquals("Singularity Protocol deals 1 damage when essencePaid < printedCost", 2, enemy.getHealth());
        resolveTop();
    }

    @Test
    public void quantumReactorScalesStartOfTurnEssenceAndDrawsOncePerTurnOnInsightPlay() throws Exception {
        fund(a, 10, BLUE, 2);
        board(new QuantumReactor(g, a.getId()), a);

        int energyAtTwoBlue = a.getEnergy();
        g.addEvent(Event.turnStart(a.getId()), true);
        assertEquals(energyAtTwoBlue, a.getEnergy());

        a.knowledgePool.put(BLUE, 3);
        g.addEvent(Event.turnStart(a.getId()), true);
        assertEquals(energyAtTwoBlue + 1, a.getEnergy());

        a.knowledgePool.put(BLUE, 9);
        int beforeNineBlue = a.getEnergy();
        g.addEvent(Event.turnStart(a.getId()), true);
        assertEquals("Capped at {2} temporary essence", beforeNineBlue + 2, a.getEnergy());

        // First Insight play this turn draws 1 card; second Insight play same turn does not.
        RealityArchitect first = f.hand(new RealityArchitect(g, a.getId()), a);
        RealityArchitect second = f.hand(new RealityArchitect(g, a.getId()), a);
        int deckBeforeFirst = a.deck.size();
        g.playCard(a.getId(), first.getId(), new Arraylist<>());
        assertEquals(deckBeforeFirst - 1, a.deck.size());
        resolveTop();

        int deckBeforeSecond = a.deck.size();
        g.playCard(a.getId(), second.getId(), new Arraylist<>());
        assertEquals("Once-per-turn Insight draw must not fire twice in one turn", deckBeforeSecond, a.deck.size());
        resolveTop();

        advanceGlobalTurnAndStart(a);
        RealityArchitect third = f.hand(new RealityArchitect(g, a.getId()), a);
        int deckBeforeThird = a.deck.size();
        g.playCard(a.getId(), third.getId(), new Arraylist<>());
        assertEquals("Resets on next turn", deckBeforeThird - 1, a.deck.size());
        resolveTop();
    }

    // -------------------------------------------------------------------------
    // 3. 2026-12-10 Ruling #2: Killer Across AlphaPredator -> ApexPredator Transform (2 tests)
    // -------------------------------------------------------------------------

    @Test
    public void killerUnusedBeforeAlphaToApexTransformRemainsActivatableOnce() {
        fund(a, 10, GREEN, 3);
        AlphaPredator alpha = board(new AlphaPredator(g, a.getId()), a);
        Stormtrooper victim1 = board(new Stormtrooper(g, b.getId()), b);
        Stormtrooper victim2 = board(new Stormtrooper(g, b.getId()), b);
        Stormtrooper victim3 = board(new Stormtrooper(g, b.getId()), b);

        // Kill victim1 via normal combat (no Killer activation).
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(alpha, b.getId())});
        g.changePhase(); // ATTACK_PLAY -> BLOCK
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[]{assignBlock(victim1, alpha)});
        g.changePhase(); // BLOCK_PLAY -> combat damage -> MAIN_AFTER
        assertEquals(Discard_Pile, victim1.zone);
        assertFalse(g.isKillerUsed(alpha.getId()));
        alpha.readyIndependently();
        alpha.damagable.clearAttackHistory();

        // Kill victim2 via normal combat -> reaches 2 combat kills and transforms into ApexPredator at checkpoint!
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(alpha, b.getId())});
        g.changePhase();
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[]{assignBlock(victim2, alpha)});
        g.changePhase();
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertEquals(0, g.pendingTransformCount());
        Card transformed = g.getCard(alpha.getId());
        assertTrue(transformed instanceof ApexPredator);
        assertEquals(6, transformed.getAttack());
        assertTrue(transformed.hasKeyword(Trample));
        assertEquals(2, transformed.getKeywordValue(Regenerate));

        // Ready ApexPredator in MAIN_BEFORE: Killer was NOT used before Transform, so ApexPredator can activate it once!
        transformed.readyIndependently();
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        assertFalse(g.isKillerUsed(transformed.getId()));
        assertTrue(transformed.hasKeyword(Killer));
        assertTrue(transformed.canActivate());

        Types.TargetingAbility killerAbility = transformed.toCardMessage().getActivatable().getActivateTargets(0);
        Types.Targeting killerTarget = killerAbility.getTargetsList().stream()
                .filter(t -> t.getMaxTargets() > 0).findFirst().get();
        g.activateCard(a.getId(), transformed.getId(), UUID.fromString(killerAbility.getId()),
                selections(selectGroup(killerTarget, victim3.getId())));
        resolveTop();
        assertEquals(Discard_Pile, victim3.zone);
        assertTrue(g.isKillerUsed(transformed.getId()));
        assertFalse("Killer keyword suppressed once used for this battlefield entry", transformed.hasKeyword(Killer));
        transformed.readyIndependently();
        assertFalse("ApexPredator cannot activate Killer a second time in same entry", transformed.canActivate());
    }

    @Test
    public void killerUsedBeforeAlphaToApexTransformStaysConsumedUntilLeaveAndReenterPlay() {
        fund(a, 10, GREEN, 3);
        AlphaPredator alpha = board(new AlphaPredator(g, a.getId()), a);
        Stormtrooper victim1 = board(new Stormtrooper(g, b.getId()), b);
        Stormtrooper victim2 = board(new Stormtrooper(g, b.getId()), b);
        Stormtrooper victim3 = board(new Stormtrooper(g, b.getId()), b);

        // Kill victim1 by activating AlphaPredator's Killer ability!
        Types.TargetingAbility killerAbility = alpha.toCardMessage().getActivatable().getActivateTargets(0);
        Types.Targeting killerTarget = killerAbility.getTargetsList().stream()
                .filter(t -> t.getMaxTargets() > 0).findFirst().get();
        g.activateCard(a.getId(), alpha.getId(), UUID.fromString(killerAbility.getId()),
                selections(selectGroup(killerTarget, victim1.getId())));
        resolveTop();
        assertEquals(Discard_Pile, victim1.zone);
        assertTrue(g.isKillerUsed(alpha.getId()));
        assertFalse(alpha.hasKeyword(Killer));

        // Ready AlphaPredator and kill victim2 via normal combat -> transforms into ApexPredator at checkpoint.
        alpha.readyIndependently();
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(alpha, b.getId())});
        g.changePhase();
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[]{assignBlock(victim2, alpha)});
        g.changePhase();
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertEquals(0, g.pendingTransformCount());

        Card apex = g.getCard(alpha.getId());
        assertTrue(apex instanceof ApexPredator);
        apex.readyIndependently();
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());

        // 2026-12-10 Ruling #2: Killer usage persists across Transform on the same battlefield entry!
        assertTrue(g.isKillerUsed(apex.getId()));
        assertFalse("ApexPredator must not regain Killer when AlphaPredator already consumed it", apex.hasKeyword(Killer));
        assertFalse(apex.canActivate());
        assertEquals("Consumed Killer must not be advertised as activatable",
                0, apex.toCardMessage().getActivatable().getActivateTargetsCount());
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), apex.getId(), UUID.randomUUID(), new Arraylist<>()));

        // Leaving Play and re-entering Play creates a new battlefield entry, resetting Killer eligibility!
        long genBefore = apex.getBattlefieldGeneration();
        apex.moveToZone(Hand);
        assertFalse(g.isKillerUsed(apex.getId()));
        a.addEnergy(10, false);
        g.playCard(a.getId(), apex.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(Play, apex.zone);
        assertTrue(apex.getBattlefieldGeneration() > genBefore);
        assertTrue(apex.hasKeyword(Killer));
        assertTrue("Re-entered ApexPredator can activate Killer on its new entry", apex.canActivate());
        assertEquals(1, apex.toCardMessage().getActivatable().getActivateTargetsCount());
        assertNotNull(victim3);
    }

    // -------------------------------------------------------------------------
    // 4. 2026-12-10 Ruling #1: Mortuary Reanimator & Zombie Amalgam (2 tests)
    // -------------------------------------------------------------------------

    @Test
    public void mortuaryReanimatorExcludesLethalDamageEnemiesZombieTokensAndZombieAmalgam() {
        ZombieAmalgam amalgamCheck = new ZombieAmalgam(g, a.getId());
        assertEquals(4, amalgamCheck.getAttack());
        assertEquals(4, amalgamCheck.getHealth());
        assertTrue(amalgamCheck.hasSubtype(Undead));
        assertTrue(amalgamCheck.hasSubtype(Zombie));
        assertTrue(amalgamCheck.hasSubtype(Amalgam));

        board(new Ressurrector(g, a.getId()), a);

        // 1) Lethal-damage allied non-Zombie death (healthAtDeath <= 0) must NOT create a Zombie.
        Stormtrooper burned = board(new Stormtrooper(g, a.getId()), a);
        g.dealDamage(burned.getId(), burned.getId(), 1);
        g.processEvents();
        assertEquals(Discard_Pile, burned.zone);
        assertEquals(1, a.playArea.size());

        // 2) Enemy non-Zombie unit destroyed above 0{H} must NOT create a Zombie.
        Stormtrooper enemy = board(new Stormtrooper(g, b.getId()), b);
        g.destroy(enemy.getId());
        g.processEvents();
        assertEquals(1, a.playArea.size());

        // 3) Allied Zombie Amalgam destroyed above 0{H}: ZombieAmalgam's own death trigger creates 2 Zombies
        //    (playArea = Ressurrector + 2 Zombies = 3, NOT 4), proving Mortuary Reanimator did NOT trigger!
        ZombieAmalgam amalgam = board(new ZombieAmalgam(g, a.getId()), a);
        g.destroy(amalgam.getId());
        g.processEvents();
        assertEquals(Discard_Pile, amalgam.zone);
        assertEquals(3, a.playArea.size());

        // 4) Allied Zombie tokens destroyed above 0{H} must NOT trigger Mortuary Reanimator either!
        Card spawnedZombie1 = a.playArea.get(1);
        Card spawnedZombie2 = a.playArea.get(2);
        g.destroy(spawnedZombie1.getId());
        g.destroy(spawnedZombie2.getId());
        g.processEvents();
        assertEquals(1, a.playArea.size());

        // 5) Allied non-Zombie unit destroyed/sacrificed above 0{H} DOES create a 2/2 Zombie!
        Stormtrooper validSacrifice = board(new Stormtrooper(g, a.getId()), a);
        g.destroy(validSacrifice.getId());
        g.processEvents();
        assertEquals(2, a.playArea.size());
        Card spawned = a.playArea.get(1);
        assertEquals("Zombie", spawned.name);
        assertEquals(2, spawned.getAttack());
        assertEquals(2, spawned.getHealth());
        assertTrue(spawned.hasSubtype(Zombie));
    }

    @Test
    public void mortuaryReanimatorTriggersUncappedWheneverEligibleAlliedNonZombieDiesAboveZeroHealth() {
        board(new Ressurrector(g, a.getId()), a);
        Stormtrooper first = board(new Stormtrooper(g, a.getId()), a);
        Stormtrooper second = board(new Stormtrooper(g, a.getId()), a);

        g.destroy(first.getId());
        g.processEvents();
        assertEquals(3, a.playArea.size()); // Ressurrector + second + Zombie #1.

        g.destroy(second.getId());
        g.processEvents();
        assertEquals("Uncapped Whenever trigger spawns Zombie #2 on second eligible death", 3, a.playArea.size());
        assertEquals("Zombie", a.playArea.get(1).name);
        assertEquals("Zombie", a.playArea.get(2).name);
    }

    // -------------------------------------------------------------------------
    // 5. 2026-12-10 Ruling #3: Unit Slow Activated Abilities & Deployment-Turn {Use} (2 tests)
    // -------------------------------------------------------------------------

    @Test
    public void newlyDeployedUnitWithoutBlitzCanActivateUseAbilityAtSlowSpeedOnEntryTurn() {
        fund(a, 10, BLUE, 3);
        QuantumTechnician tech = f.hand(new QuantumTechnician(g, a.getId()), a);
        g.playCard(a.getId(), tech.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(Play, tech.zone);

        // Entering play via normal play gives deployment sickness for attacking...
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        assertFalse("Newly deployed unit without Blitz cannot attack", tech.canAttack());

        // ...but 2026-12-10 Ruling #3 allows {Use} activated abilities on deployment turn at Slow timing!
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        assertTrue("Deployment sickness must not block {Use} activated ability", tech.canActivate());
        UUID abilityId = UUID.fromString(tech.toCardMessage().getActivatable().getActivateTargets(0).getId());
        int energyBefore = a.getEnergy();
        g.activateCard(a.getId(), tech.getId(), abilityId, new Arraylist<>());
        assertTrue(tech.isDepleted());
        assertEquals(1, tech.getTransformProgress().total());
        resolveTop();
        assertEquals(energyBefore + 1, a.getEnergy());
    }

    @Test
    public void unitUseActivatedAbilitiesEnforceSlowTimingRejectingAttackPlayAndNonEmptyStack() {
        fund(a, 10, BLUE, 3);
        a.knowledgePool.put(PURPLE, 2);
        a.knowledgePool.put(GREEN, 2);
        QuantumTechnician tech = board(new QuantumTechnician(g, a.getId()), a);
        CorpseGrafter grafter = board(new CorpseGrafter(g, a.getId()), a);
        Stormtrooper corpse = discard(new Stormtrooper(g, a.getId()), a);

        UUID techAbility = UUID.fromString(tech.toCardMessage().getActivatable().getActivateTargets(0).getId());
        Types.TargetingAbility grafterAbility = grafter.toCardMessage().getActivatable().getActivateTargets(0);
        UUID grafterAbilityId = UUID.fromString(grafterAbility.getId());

        assertTrue(tech.canActivate(techAbility));
        assertTrue(grafter.canActivate(grafterAbilityId));

        // Fast window (ATTACK_PLAY): unit activated abilities are Slow by default and illegal here.
        f.setPhase(Types.Phase.ATTACK_PLAY, a.getId(), a.getId());
        assertFalse(tech.canActivate(techAbility));
        assertFalse(grafter.canActivate(grafterAbilityId));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), tech.getId(), techAbility, new Arraylist<>()));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), grafter.getId(), grafterAbilityId,
                        selections(selectGroup(grafterAbility.getTargets(0), corpse.getId()))));

        // Non-empty stack during MAIN_BEFORE: Slow unit abilities are also illegal while stack is non-empty!
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        AcceleratedLearning fastAction = f.hand(new AcceleratedLearning(g, a.getId()), a);
        g.playCard(a.getId(), fastAction.getId(), new Arraylist<>());
        g.pass(b.getId()); // Priority returns to player A while fastAction is still on the stack.
        assertEquals(a.getId(), g.activePlayer);
        assertEquals(1, g.stack.size());
        assertFalse(tech.canActivate(techAbility));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), tech.getId(), techAbility, new Arraylist<>()));
    }

    // -------------------------------------------------------------------------
    // 6. CitadelConstructionSite -> TheIronCitadel Pre-Refresh Turn-Start Transform (2 tests)
    // -------------------------------------------------------------------------

    @Test
    public void citadelConstructionSiteTransformsPreRefreshAfterThreeUndamagedIntervalsAndFiresIronCitadelTurnStart() throws Exception {
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, 1);

        CitadelConstructionSite site = board(new CitadelConstructionSite(g, a.getId()), a);
        SecurityOfficer ally1 = board(new SecurityOfficer(g, a.getId()), a);
        SecurityOfficer ally2 = board(new SecurityOfficer(g, a.getId()), a);

        // Partial entry interval: reaching next controller turn start sets baseline (0/3 banked).
        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase(); // Player A turn start #1 (baseline observed, 0/3).
        assertEquals(0, site.getTransformProgress().total());
        assertTrue(g.getCard(site.getId()) instanceof CitadelConstructionSite);

        // Complete intervals 1 and 2 undamaged.
        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase(); // Player A turn start #2 -> 1/3.
        assertEquals(1, site.getTransformProgress().total());

        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase(); // Player A turn start #3 -> 2/3.
        assertEquals(2, site.getTransformProgress().total());

        // Suppress ally1 & ally2 with 1 counter: refresh clears the 1 counter while keeping both depleted,
        // and then TheIronCitadel's Turn_Start Mobilize 2 readies both on the SAME turn!
        g.suppress(ally1.getId(), 1);
        g.suppress(ally2.getId(), 1);
        int shieldBefore = a.damagable.getShield();

        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase(); // Player A turn start #4 -> pre-refresh 3/3 -> Transforms into TheIronCitadel -> fires Turn_Start!

        Card transformed = g.getCard(site.getId());
        assertTrue("Expected TheIronCitadel at pre-refresh turn start", transformed instanceof TheIronCitadel);
        assertEquals("TheIronCitadel grants +3{S} on the very turn it transforms", shieldBefore + 3, a.damagable.getShield());
        assertFalse("TheIronCitadel Mobilize 2 readies ally1 after refresh cleared suppression", ally1.isDepleted());
        assertFalse("TheIronCitadel Mobilize 2 readies ally2 after refresh cleared suppression", ally2.isDepleted());
    }

    @Test
    public void citadelConstructionSitePlayerHealthDamageResetsOnlyCurrentIntervalWhileShieldHitDoesNot() throws Exception {
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, 1);

        CitadelConstructionSite site = board(new CitadelConstructionSite(g, a.getId()), a);
        Stormtrooper enemy = board(new Stormtrooper(g, b.getId()), b);

        // Establish baseline start + 2 banked intervals.
        for (int i = 0; i < 3; i++) {
            f.setPhase(Types.Phase.END, b.getId(), b.getId());
            g.changePhase();
        }
        assertEquals(2, site.getTransformProgress().total());

        // Unshielded Health damage during 3rd interval prevents credit at upcoming turn start, preserving 2 banked.
        g.dealDamage(enemy.getId(), a.getId(), 1);
        g.processEvents();
        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase();
        assertEquals("Banked 2 intervals preserved, damaged 3rd interval discarded", 2, site.getTransformProgress().total());
        assertTrue(g.getCard(site.getId()) instanceof CitadelConstructionSite);

        // Next interval: player A gains 2{S} and takes 1 fully-shielded hit (0 Health damage!) -> interval STILL qualifies!
        g.addShield(a.getId(), 2, true);
        g.dealDamage(enemy.getId(), a.getId(), 1);
        g.processEvents();
        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase();
        assertTrue("Fully Shield-absorbed hit causes 0 Health damage and completes 3/3 Transform",
                g.getCard(site.getId()) instanceof TheIronCitadel);
    }

    // -------------------------------------------------------------------------
    // 7. AegisCommander vs DefenseNetwork Ordering & Cumulative Command Auras (3 tests)
    // -------------------------------------------------------------------------

    @Test
    public void aegisCommanderEvaluatesEndOfTurnTransformBeforeDefenseNetworkMobilizeTrigger() {
        AegisCommander commander = board(new AegisCommander(g, a.getId()), a);
        board(new DefenseNetwork(g, a.getId()), a);
        board(new SecurityOfficer(g, a.getId()), a);
        board(new SecurityOfficer(g, a.getId()), a);
        board(new SecurityOfficer(g, a.getId()), a);
        SecurityOfficer fourth = board(new SecurityOfficer(g, a.getId()), a);
        fourth.deplete();

        // At end of turn: only 3 OTHER ready allies exist before Turn_End triggers; DefenseNetwork readies fourth
        // during Turn_End triggers, which must NOT retroactively transform AegisCommander!
        g.addEvent(Event.turnEnd(a.getId()), true);
        assertFalse("DefenseNetwork Mobilize 1 readied the 4th ally", fourth.isDepleted());
        assertEquals(0, g.pendingTransformCount());
        assertTrue(g.getCard(commander.getId()) instanceof AegisCommander);

        // Next turn end with all 4 other allies ready BEFORE Turn_End: AegisCommander queues Transform and installs at checkpoint!
        g.addEvent(Event.turnEnd(a.getId()), true);
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertEquals(0, g.pendingTransformCount());
        Card highCommander = g.getCard(commander.getId());
        assertTrue(highCommander instanceof AegisHighCommander);
    }

    @Test
    public void aegisHighCommanderAppliesCumulativeCommandTwoAndCommandThreeAuras() {
        AegisHighCommander high = board(new AegisHighCommander(g, a.getId()), a);
        Stormtrooper ally1 = board(new Stormtrooper(g, a.getId()), a);
        Stormtrooper ally2 = board(new Stormtrooper(g, a.getId()), a);
        Stormtrooper ally3 = board(new Stormtrooper(g, a.getId()), a);
        ally2.deplete();
        ally3.deplete();

        // Only 1 OTHER ready ally (< Command 2): +0/+0.
        assertEquals(1, ally1.getAttack());
        assertEquals(1, ally1.getHealth());

        // Ready ally2 -> 2 other ready allies (Command 2 active, Command 3 inactive): +1/+1 to other allies.
        ally2.readyIndependently();
        assertEquals(2, ally1.getAttack());
        assertEquals(2, ally1.getHealth());
        assertEquals(2, ally3.getAttack());
        assertEquals(2, ally3.getHealth());

        // Ready ally3 -> 3 other ready allies (Command 2 AND Command 3 both active): cumulative +2/+2!
        ally3.readyIndependently();
        assertEquals(3, ally1.getAttack());
        assertEquals(3, ally1.getHealth());
        assertEquals(3, ally2.getAttack());
        assertEquals(3, ally2.getHealth());
        assertEquals("AegisHighCommander buffs OTHER allied units, not itself (printed 4)", 4, high.getAttack());
    }

    @Test
    public void depletingUnitDropsCommandAuraAndRunsLethalCheckWithoutEmittingSacrifice() {
        board(new AegisCommander(g, a.getId()), a);
        board(new TheBloodworks(g, a.getId()), a);
        AltarofAscension altar = board(new AltarofAscension(g, a.getId()), a);
        Card wounded = board(UnitToken.Warrior_1_1(g, a.getId()), a);
        Stormtrooper helper = board(new Stormtrooper(g, a.getId()), a);
        // 2 other ready allies (wounded + helper) activates Command 2 -> wounded is 2/2.
        assertEquals(2, wounded.getHealth());

        // Deal 1 damage to wounded (now at 1/2 Health, kept alive only by Command 2's +1/+1 aura).
        wounded.receiveDamage(new Damage(1), null);
        g.processEvents();
        assertEquals(Play, wounded.zone);
        assertEquals(1, wounded.getHealth());

        int opponentHealthBefore = b.damagable.getHealth();
        // Deplete helper inside payAdditionalCosts: other ready allies drops 2 -> 1, removing +1/+1 -> wounded drops to 0{H}
        // and dies via checkLethalUnits(), WITHOUT emitting a bogus Sacrifice event to TheBloodworks or AltarofAscension!
        g.payAdditionalCosts(() -> g.deplete(helper.getId()));
        g.processEvents();
        assertEquals(Discard_Pile, wounded.zone);
        assertEquals("Collateral aura-loss death must not trigger TheBloodworks Sacrifice damage",
                opponentHealthBefore, b.damagable.getHealth());
        assertEquals("Collateral aura-loss death must not credit AltarofAscension Sacrifice progress",
                0, altar.getTransformProgress().total());
    }

    // -------------------------------------------------------------------------
    // 8. End-of-Turn Transform Assets, Non-Temporary Attack & Deployment Preservation (2 tests)
    // -------------------------------------------------------------------------

    @Test
    public void nonTemporaryAttackGateAndAssetToUnitTransformDeploymentPreservation() throws Exception {
        // 1) DiscardedSpecimen requires base/permanent Attack >= 4 (getNonTemporaryAttack() >= 4), ignoring temporary buffs.
        com.visitor.sets.base.DiscardedSpecimen specimen = board(new com.visitor.sets.base.DiscardedSpecimen(g, a.getId()), a);
        specimen.addAttackAndHealth(2, 0, true); // Printed 2 + 2 temporary = 4 total, 2 non-temporary.
        assertEquals(4, specimen.getAttack());
        assertEquals(2, specimen.damagable.getNonTemporaryAttack());
        g.addEvent(Event.turnEnd(a.getId()), true);
        assertEquals("Temporary Attack buff must not transform DiscardedSpecimen", 0, g.pendingTransformCount());

        specimen.addAttackAndHealth(-2, 0, true);
        specimen.addAttackAndHealth(2, 0, false); // Printed 2 + 2 permanent = 4 non-temporary -> transforms!
        assertEquals(4, specimen.damagable.getNonTemporaryAttack());
        g.addEvent(Event.turnEnd(a.getId()), true);
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertTrue(g.getCard(specimen.getId()) instanceof com.visitor.sets.base.RecoveredAberration);
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());

        // 2) EvolutionaryIncubator: allied unit survives actual Health damage on 3 controller turns -> readies depleted Asset
        //    and produces TheProgenitor without deployment sickness when controlled since start of turn!
        EvolutionaryIncubator incubator = board(new EvolutionaryIncubator(g, a.getId()), a);
        Card golem = board(UnitToken.Golem_3_3(g, a.getId()), a);
        golem.addAttackAndHealth(0, 3, false); // 3/6 so it survives three 1-damage hits across 3 turns.

        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        for (int t = 1; t <= 3; t++) {
            turnCount.setInt(g, t);
            if (t == 2) {
                incubator.newTurn();
                incubator.deplete();
            }
            golem.receiveDamage(new Damage(1), null);
            g.processEvents();
            g.addEvent(Event.turnEnd(a.getId()), true);
        }
        assertEquals(1, g.pendingTransformCount());
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        g.changePhase(); // Executes Transform checkpoint and advances to ATTACK.
        Card progenitor = g.getCard(incubator.getId());
        assertTrue(progenitor instanceof TheProgenitor);
        assertFalse("Asset-to-Unit Transform must ready a depleted Asset", progenitor.isDepleted());
        assertEquals(Types.Phase.ATTACK, g.phase);
        assertTrue("Asset controlled since start of turn transforms into a Unit without deployment sickness",
                progenitor.canAttack());

        // 3) Conversely, an Asset that entered Play THIS turn transforms into a Unit WITH deployment sickness!
        AltarofAscension freshAltar = f.hand(new AltarofAscension(g, a.getId()), a);
        fund(a, 10, PURPLE, 3);
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        g.playCard(a.getId(), freshAltar.getId(), new Arraylist<>());
        resolveTop();
        for (int t = 10; t <= 12; t++) {
            turnCount.setInt(g, t);
            freshAltar.getTransformProgress().creditQualifiedTurn(t, true);
        }
        g.addEvent(Event.turnEnd(a.getId()), true);
        assertEquals(1, g.pendingTransformCount());
        g.changePhase(); // Executes Transform checkpoint and advances MAIN_BEFORE -> ATTACK.
        Card unhallowed = g.getCard(freshAltar.getId());
        assertTrue(unhallowed instanceof TheUnhallowed);
        assertEquals(Types.Phase.ATTACK, g.phase);
        assertFalse("Same-turn Asset-to-Unit Transform retains deployment sickness", unhallowed.canAttack());
    }

    @Test
    public void endOfTurnTransformAssetDiscardsUnbankedMidTurnProgressAndCancelsPendingTransformOnLeavePlay() throws Exception {
        ProbabilityEngine engine = board(new ProbabilityEngine(g, a.getId()), a);
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);

        // Turn 1: Forecast + Turn_End banks 1/3 (so discardUnbankedTurn(1) refuses to roll back banked turn 1).
        turnCount.setInt(g, 1);
        g.forecast(a.getId(), 1);
        g.processEvents();
        assertEquals(1, engine.getTransformProgress().total());
        g.addEvent(Event.turnEnd(a.getId()), true);
        assertFalse("Banked turn 1 cannot be discarded", engine.getTransformProgress().discardUnbankedTurn(1));
        assertEquals(1, engine.getTransformProgress().total());

        // Turn 2: Forecast mid-turn (total 2), then leaving Play mid-turn discards unbanked turn 2 while preserving banked turn 1,
        // and cancels any queued PendingTransform!
        turnCount.setInt(g, 2);
        g.forecast(a.getId(), 1);
        g.processEvents();
        assertEquals(2, engine.getTransformProgress().total());
        g.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                engine, "base.ProbabilityEngine", "base.OracleofSingularity"));
        assertEquals(1, g.pendingTransformCount());
        engine.moveToZone(Hand);
        assertEquals("Leaving Play cancels queued PendingTransform", 0, g.pendingTransformCount());
        assertEquals("Leaving Play mid-turn discards unbanked turn 2 while preserving banked turn 1",
                1, engine.getTransformProgress().total());
    }

    // -------------------------------------------------------------------------
    // 9. Own Printed Forecast Credit & Pre-Resolution Knowledge Snapshots (2 tests)
    // -------------------------------------------------------------------------

    @Test
    public void experimentalDroneCreditsOwnPrintedForecastOnStackResolutionButNotDirectEnterPlay() throws Exception {
        fund(a, 10, BLUE, 2);
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, 1);

        ExperimentalDrone directDrone = board(new ExperimentalDrone(g, a.getId()), a);
        assertEquals("Direct enterPlay() without stack Forecast must start at 0/3",
                0, directDrone.getTransformProgress().total());

        ExperimentalDrone playedDrone = f.hand(new ExperimentalDrone(g, a.getId()), a);
        g.playCard(a.getId(), playedDrone.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(Play, playedDrone.zone);
        assertEquals(1, playedDrone.getKeywordValue(Forecast));
        assertEquals("Played ExperimentalDrone credits its own printed Forecast 1 on entry turn (1/3)",
                1, playedDrone.getTransformProgress().total());

        // Same-turn Forecast does not double-credit ("three different turns"), while turns 2 and 3 reach 3/3!
        g.forecast(a.getId(), 1);
        g.processEvents();
        assertEquals(1, playedDrone.getTransformProgress().total());
        assertEquals(1, directDrone.getTransformProgress().total());

        turnCount.setInt(g, 2);
        g.forecast(a.getId(), 1);
        g.processEvents();
        assertEquals(2, playedDrone.getTransformProgress().total());
        assertEquals(2, directDrone.getTransformProgress().total());

        // Turn 1 had already been credited to directDrone via the extra same-turn Forecast above, so test a fresh directDrone2!
        ExperimentalDrone directDrone2 = board(new ExperimentalDrone(g, a.getId()), a);
        turnCount.setInt(g, 3);
        g.forecast(a.getId(), 1);
        g.processEvents();
        assertEquals(1, directDrone2.getTransformProgress().total());
        assertTrue(g.pendingTransformCount() >= 1);
        g.changePhase();
        assertTrue(g.getCard(playedDrone.getId()) instanceof PredictiveDrone);
    }

    @Test
    public void preResolutionKnowledgeSnapshotPreventsSelfQualifyingThresholdOnExperimentalBreakthrough() {
        fund(a, 10, BLUE, 4);
        ExperimentalBreakthrough first = f.hand(new ExperimentalBreakthrough(g, a.getId()), a);
        int deckBeforeFirst = a.deck.size();
        g.playCard(a.getId(), first.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(5, a.getKnowledgeCount(BLUE));
        assertEquals("At 4{B} pre-resolution, Experimental Breakthrough gains {B} to 5{B} but draws only 1 card",
                deckBeforeFirst - 1, a.deck.size());

        ExperimentalBreakthrough second = f.hand(new ExperimentalBreakthrough(g, a.getId()), a);
        int deckBeforeSecond = a.deck.size();
        g.playCard(a.getId(), second.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(6, a.getKnowledgeCount(BLUE));
        assertEquals("At 5{B} pre-resolution, Experimental Breakthrough draws 2 cards",
                deckBeforeSecond - 2, a.deck.size());
    }

    // -------------------------------------------------------------------------
    // 10. ShieldTechnician, Suppress, Interdiction, Retaliate, SoulArchivist, BloodPrice & Debt Skip (7 tests)
    // -------------------------------------------------------------------------

    @Test
    public void shieldTechnicianCountsTemporaryAndPermanentShieldGrantsToOtherAlliesAndTransforms() {
        fund(a, 10, YELLOW, 2);
        Stormtrooper ally = board(new Stormtrooper(g, a.getId()), a);
        ShieldTechnician tech = f.hand(new ShieldTechnician(g, a.getId()), a);

        // Playing ShieldTechnician ({Y}{Y}) grants +1{S} permanent to ally -> 1/5 Transform progress.
        g.playCard(a.getId(), tech.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(1, tech.getTransformProgress().total());

        // Self-shield on ShieldTechnician itself must NOT count toward "to other allied units".
        tech.addShield(3, true);
        g.processEvents();
        assertEquals(1, tech.getTransformProgress().total());

        // ProtectiveField at 1{Y} grants temporary 1{S} until end of turn -> counts for +1 (2/5)!
        a.knowledgePool.put(YELLOW, 1);
        ProtectiveField tempField = f.hand(new ProtectiveField(g, a.getId()), a);
        Types.Targeting pfGroup = tempField.toCardMessage().getPlayable().getPlayTargets(0);
        g.playCard(a.getId(), tempField.getId(), selections(selectGroup(pfGroup, ally.getId())));
        resolveTop();
        assertEquals(2, tech.getTransformProgress().total());

        // ProtectiveField at 2{Y} grants lasting 1{S} -> counts for +1 (3/5)!
        a.knowledgePool.put(YELLOW, 2);
        ProtectiveField permField = f.hand(new ProtectiveField(g, a.getId()), a);
        Types.Targeting pfGroup2 = permField.toCardMessage().getPlayable().getPlayTargets(0);
        g.playCard(a.getId(), permField.getId(), selections(selectGroup(pfGroup2, ally.getId())));
        resolveTop();
        assertEquals(3, tech.getTransformProgress().total());

        // Granting +2{S} to ally reaches 5/5 -> transforms into BarrierEngineer at checkpoint!
        ally.addShield(2, true);
        g.processEvents();
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertTrue(g.getCard(tech.getId()) instanceof BarrierEngineer);
    }

    @Test
    public void suppressStacksCountersBlocksNormalRefreshAndDecrementsOnMobilize() {
        fund(a, 10, YELLOW, 3);
        Stormtrooper enemy = board(new Stormtrooper(g, b.getId()), b);
        Prohibit prohibit = f.hand(new Prohibit(g, a.getId()), a);
        Types.Targeting group = prohibit.toCardMessage().getPlayable().getPlayTargets(0);

        g.playCard(a.getId(), prohibit.getId(), selections(selectGroup(group, enemy.getId())));
        resolveTop();
        assertTrue(enemy.isDepleted());
        assertTrue(enemy.hasCounters("suppression", 2));
        assertFalse(enemy.hasCounters("suppression", 3));

        // Controller refresh removes 1 suppression counter (2 -> 1) and leaves enemy depleted!
        b.newTurn();
        assertTrue(enemy.isDepleted());
        assertTrue(enemy.hasCounters("suppression", 1));
        assertFalse(enemy.hasCounters("suppression", 2));

        // Mobilize removes the remaining 1 suppression counter (1 -> 0) WITHOUT readying enemy!
        g.mobilize(b.getId(), UUID.randomUUID(), 1);
        assertTrue(enemy.isDepleted());
        assertFalse(enemy.hasCounters("suppression", 1));

        // Next Mobilize actually readies enemy!
        g.mobilize(b.getId(), UUID.randomUUID(), 1);
        assertFalse(enemy.isDepleted());
    }

    @Test
    public void interdictionDynamicTargetBoundsRequireOneTargetBelowFourYellowAndAllowZeroToTwoAtFourYellow() {
        fund(a, 10, YELLOW, 2);
        Stormtrooper enemy1 = board(new Stormtrooper(g, b.getId()), b);
        Stormtrooper enemy2 = board(new Stormtrooper(g, b.getId()), b);

        Banish atTwoYellow = f.hand(new Banish(g, a.getId()), a);
        Types.Targeting groupAtTwo = atTwoYellow.toCardMessage().getPlayable().getPlayTargets(0);
        assertEquals(1, groupAtTwo.getMinTargets());
        assertEquals(1, groupAtTwo.getMaxTargets());
        assertThrows(
                IllegalGameActionException.class,
                () -> g.playCard(a.getId(), atTwoYellow.getId(), selections(selectGroup(groupAtTwo))));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.playCard(a.getId(), atTwoYellow.getId(),
                        selections(selectGroup(groupAtTwo, enemy1.getId(), enemy2.getId()))));

        // At 4{Y}, Interdiction allows 0..2 targets ("up to two target enemy units").
        a.knowledgePool.put(YELLOW, 4);
        Types.Targeting groupAtFour = atTwoYellow.toCardMessage().getPlayable().getPlayTargets(0);
        assertEquals(0, groupAtFour.getMinTargets());
        assertEquals(2, groupAtFour.getMaxTargets());
        g.playCard(a.getId(), atTwoYellow.getId(),
                selections(selectGroup(groupAtFour, enemy1.getId(), enemy2.getId())));
        resolveTop();
        assertTrue(enemy1.hasCounters("suppression", 1));
        assertFalse(enemy1.hasCounters("suppression", 2));
        assertTrue(enemy2.hasCounters("suppression", 1));
        assertFalse(enemy2.hasCounters("suppression", 2));
        assertTrue(enemy1.isDepleted());
        assertTrue(enemy2.isDepleted());
    }

    @Test
    public void retaliateFiresMobilizeWhenSurvivingCombatAsBlockerAndTriggersCombatIntelligenceCenter() {
        SecurityOfficer officer = board(new SecurityOfficer(g, a.getId()), a);
        Stormtrooper depletedAlly = board(new Stormtrooper(g, a.getId()), a);
        depletedAlly.deplete();
        assertTrue(officer.hasKeyword(Retaliate));
        board(new CommandCenter(g, a.getId()), a);

        // 1) When SecurityOfficer attacks (not blocking), Retaliate ("Whenever this unit survives combat as a blocker, Mobilize 1")
        //    must NOT fire!
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(officer, b.getId())});
        g.changePhase();
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[0]);
        g.changePhase();
        assertTrue("Attacking must not fire blocker-only Retaliate Mobilize 1", depletedAlly.isDepleted());
        officer.readyIndependently();

        // 2) When SecurityOfficer blocks an enemy 2/2 Zombie:
        //    Officer (1/3, 1{S}) absorbs 1 on Shield and takes 1 Health damage -> survives at 2 Health!
        //    Retaliate fires Mobilize 1 (readying depletedAlly), credits 1/2 Transform, AND triggers CommandCenter draw!
        Card attacker = board(UnitToken.Zombie_2_2(g, b.getId()), b);
        int deckBeforeBlock = a.deck.size();
        f.setPhase(Types.Phase.ATTACK, b.getId(), b.getId());
        g.selectAttackers(b.getId(), new Types.AttackerAssignment[]{assignAttack(attacker, a.getId())});
        g.changePhase();
        g.selectBlockers(a.getId(), new Types.BlockerAssignment[]{assignBlock(officer, attacker)});
        g.changePhase();

        assertEquals(Play, officer.zone);
        assertEquals(2, officer.getHealth());
        assertFalse("SecurityOfficer Retaliate Mobilize 1 readies depletedAlly", depletedAlly.isDepleted());
        assertEquals(1, officer.getTransformProgress().total());
        assertEquals("Combat Intelligence Center draws 1 card on first surviving blocker",
                deckBeforeBlock - 1, a.deck.size());
    }

    @Test
    public void soulArchivistCountsExternalDiscardToHandReturnsAndSharesOncePerTurnAcrossKeeperTransform() throws Exception {
        fund(a, 10, PURPLE, 3);
        SoulArchivist archivist = board(new SoulArchivist(g, a.getId()), a);
        Stormtrooper fodder1 = board(new Stormtrooper(g, a.getId()), a);
        Stormtrooper corpse2 = discard(new Stormtrooper(g, a.getId()), a);
        Stormtrooper corpse3 = discard(new Stormtrooper(g, a.getId()), a);

        // 1) Allied death triggers SoulArchivist's once-per-turn return (1/3 Transform progress).
        g.destroy(fodder1.getId());
        g.processEvents();
        assertEquals(1, archivist.getTransformProgress().total());

        // Ensure corpse2 and corpse3 are in Discard_Pile, then return BOTH via GraveRetrieval at 3{P} (+2 -> 3/3)!
        if (corpse2.zone != Discard_Pile) discard(corpse2, a);
        if (corpse3.zone != Discard_Pile) discard(corpse3, a);
        GraveRetrieval retrieval = f.hand(new GraveRetrieval(g, a.getId()), a);
        List<Types.Targeting> groups = retrieval.toCardMessage().getPlayable().getPlayTargetsList();
        g.playCard(a.getId(), retrieval.getId(), selections(
                selectGroup(groups.get(0), corpse2.getId()),
                selectGroup(groups.get(1), corpse3.getId())));
        resolveTop();
        assertEquals(Hand, corpse2.zone);
        assertEquals(Hand, corpse3.zone);
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();

        Card keeper = g.getCard(archivist.getId());
        assertTrue("External discard-to-hand returns must transform SoulArchivist into KeeperoftheDead",
                keeper instanceof KeeperoftheDead);

        // Because SoulArchivist already fired its once-per-turn death trigger this turn, KeeperoftheDead
        // inherits lastOncePerTurnTriggerGlobalTurn and must NOT fire a second time on the same turn!
        a.discardPile.clear();
        Stormtrooper extraCorpse = discard(new Stormtrooper(g, a.getId()), a);
        Stormtrooper sameTurnDeath = board(new Stormtrooper(g, a.getId()), a);
        g.destroy(sameTurnDeath.getId());
        g.processEvents();
        assertEquals("KeeperoftheDead inherits same-turn once-per-turn usage across Transform",
                Discard_Pile, extraCorpse.zone);
        assertEquals(Discard_Pile, sameTurnDeath.zone);

        // Next turn: KeeperoftheDead's once-per-turn window resets and returns extraCorpse from Discard_Pile!
        advanceGlobalTurnAndStart(a);
        Stormtrooper nextTurnDeath = board(new Stormtrooper(g, a.getId()), a);
        g.destroy(nextTurnDeath.getId());
        g.processEvents();
        assertEquals(Hand, extraCorpse.zone);
    }

    @Test
    public void bloodPriceLosesZeroHealthWhenDrawingNullCostTomeAndPrintedCostWhenDrawingPlayableCard() {
        board(new BloodPrice(g, a.getId()), a);
        a.deck.clear();
        ExperimentalDrone threeCost = new ExperimentalDrone(g, a.getId());
        threeCost.zone = Deck;
        Bioinformatics tome = new Bioinformatics(g, a.getId());
        tome.zone = Deck;
        a.deck.add(tome);      // index 0 (top of deck)
        a.deck.add(threeCost); // index 1

        int healthBeforeTome = a.damagable.getHealth();
        g.addEvent(Event.turnStart(a.getId()), true);
        assertEquals(Hand, tome.zone);
        assertEquals("Drawing a Tome with Blood Price must lose 0 Health", healthBeforeTome, a.damagable.getHealth());

        g.addEvent(Event.turnStart(a.getId()), true);
        assertEquals(Hand, threeCost.zone);
        assertEquals("Drawing a {3}-cost unit loses 3 Health", healthBeforeTome - 3, a.damagable.getHealth());
    }

    @Test
    public void fullTargetInvalidationSkipsPrintedDebtOnPureTargetedActionWhilePreservingPartialResolutionDraw() {
        fund(a, 10, PURPLE, 3);
        a.knowledgePool.put(BLUE, 2);
        a.knowledgePool.put(GREEN, 2);

        // 1) Pure-targeted ForbiddenResurrection (Debt 3): if target leaves Discard_Pile before resolution,
        //    the Action fails on full target invalidation and incurs ZERO Debt!
        Stormtrooper corpse = discard(new Stormtrooper(g, a.getId()), a);
        ForbiddenResurrection resurrection = f.hand(new ForbiddenResurrection(g, a.getId()), a);
        Types.Targeting resTarget = resurrection.toCardMessage().getPlayable().getPlayTargets(0);
        g.playCard(a.getId(), resurrection.getId(), selections(selectGroup(resTarget, corpse.getId())));
        a.discardPile.remove(corpse);
        corpse.zone = Base.Zone.None;
        resolveTop();
        assertEquals(Discard_Pile, resurrection.zone);
        assertEquals("Full target invalidation skips printed Debt 3", 0, g.getDebtDue(a.getId()));

        // 2) Mixed targeted + untargeted EvolutionaryInsight: if target leaves Play before resolution,
        //    partial target invalidation still resolves the independent untargeted draw!
        Stormtrooper doomedAlly = board(new Stormtrooper(g, a.getId()), a);
        EvolutionaryInsight insight = f.hand(new EvolutionaryInsight(g, a.getId()), a);
        Types.Targeting insightTarget = insight.toCardMessage().getPlayable().getPlayTargetsList().stream()
                .filter(t -> t.getMaxTargets() > 0).findFirst().get();
        int deckBefore = a.deck.size();
        g.playCard(a.getId(), insight.getId(), selections(selectGroup(insightTarget, doomedAlly.getId())));
        g.destroy(doomedAlly.getId());
        g.processEvents();
        assertEquals(Discard_Pile, doomedAlly.zone);
        resolveTop();
        assertEquals("Untargeted draw still resolves under partial target invalidation",
                deckBefore - 2, a.deck.size());
    }
}
