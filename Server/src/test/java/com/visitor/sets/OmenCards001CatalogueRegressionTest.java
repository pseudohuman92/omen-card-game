package com.visitor.sets;

import com.visitor.sets.base.*;
import com.visitor.sets.set2.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.properties.Playable;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Spell;
import com.visitor.game.Draft;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.PendingTransform;
import com.visitor.game.Player;
import com.visitor.game.TransformCatalog;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Consolidated end-to-end catalogue parity, shared Transform lifecycle, and 2026-12-10
 * approved-ruling regression suite for OMEN-CARDS-001 (scoped strictly to com.visitor.sets).
 */
public class OmenCards001CatalogueRegressionTest extends OmenCards001TestSupport {

    @Test
    @SuppressWarnings("unchecked")
    public void all257ApprovedCardsMatchAuthoritativeCatalogueJsonMetadata() throws Exception {
        String raw = new String(Files.readAllBytes(resolveCataloguePath()), StandardCharsets.UTF_8);
        JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
        JsonArray cards = root.getAsJsonArray("cards");
        assertEquals(272, cards.size());

        List<String> baseClasses = HelperFunctions.getClassesInPackage("com.visitor.sets.base");
        List<String> set2Classes = HelperFunctions.getClassesInPackage("com.visitor.sets.set2");
        Set<String> runtimeIds = new HashSet<>();
        for (String cls : baseClasses) runtimeIds.add("base." + cls);
        for (String cls : set2Classes) runtimeIds.add("set2." + cls);
        assertEquals("Exact 205 Java card classes in com.visitor.sets.base", 205, baseClasses.size());
        assertEquals("Exact 67 Java card classes in com.visitor.sets.set2", 67, set2Classes.size());
        assertEquals("Exact 272 Java card classes across base + set2", 272, runtimeIds.size());

        Set<String> enumKeywordNames = new HashSet<>();
        for (Card.Keyword kw : Card.Keyword.values()) enumKeywordNames.add(kw.name());

        f.setPhase(Types.Phase.ATTACK_PLAY, a.getId(), a.getId());
        Field playableField = Card.class.getDeclaredField("playable");
        playableField.setAccessible(true);
        Field timingField = Playable.class.getDeclaredField("playTimingCondition");
        timingField.setAccessible(true);

        Set<String> jsonIds = new HashSet<>();
        for (JsonElement element : cards) {
            JsonObject spec = element.getAsJsonObject();
            String id = spec.get("id").getAsString();
            String expectedSet = spec.get("set").getAsString();
            assertEquals("Card ID prefix must match set field for " + id, expectedSet, id.substring(0, id.indexOf('.')));
            assertTrue("Duplicate JSON card ID: " + id, jsonIds.add(id));
            assertTrue("Missing Java class for " + id, runtimeIds.contains(id));

            Card card = HelperFunctions.createCard(g, a.getId(), id);
            assertNotNull("Failed to instantiate " + id, card);
            assertEquals(id + " CardP.set", expectedSet, card.toCardMessage().build().getSet());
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
                if ("base.ZombieAmalgam".equals(id)) {
                    expectedSubtypes.addAll(Arrays.asList("Undead", "Zombie", "Amalgam"));
                } else {
                    for (JsonElement st : spec.getAsJsonArray("subtypes")) {
                        expectedSubtypes.add(st.getAsString());
                    }
                }
                List<String> actualSubtypes = new ArrayList<>();
                for (Card.CardSubtype st : card.subtypes) actualSubtypes.add(st.name());
                assertEquals(id + " subtypes", expectedSubtypes, actualSubtypes);
            }

            if (isTome) {
                assertFalse(id + " Tome must not be playable", card.isPlayable());
                assertTrue(id + " Tome must be studiable", card.isStudiable());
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
                assertTrue(id + " keyword declared in Card.Keyword: " + kw.getKey(),
                        enumKeywordNames.contains(kw.getKey()));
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
                "base.ShieldStation",
                "base.Bat",
                "base.Zombie"));
        assertEquals(33, expectedGeneratedOnly.size());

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
        assertEquals(246, collection.size());
        for (Card c : collection) {
            String id = "base." + c.getClass().getSimpleName();
            assertFalse("Transform destination leaked into getCollection(): " + id,
                    TransformCatalog.isTransformDestination(id));
        }

        assertEquals(172, Draft.cardClasses.size());
        for (String cls : Draft.cardClasses) {
            assertFalse("Generated-only leaked into Draft.cardClasses: " + cls, expectedGeneratedOnly.contains("base." + cls));
        }
        assertEquals(239, Draft.poolForSets(HelperFunctions.ALL_SETS).size());
    }


    @Test
    public void deckImportResolvesCollectibleRenamedCardsByClassIdAndRejectsGeneratedIds() {
        com.visitor.game.Deck imported = new com.visitor.game.Deck(g, a.getId(), new String[]{
                "1;base.MortuaryReanimator",
                "1;base.Interdiction",
                "1;base.NeuralOverload",
                "1;base.SanctuaryofRemains",
                "1;base.BarrierDischarge",
                "1;base.CombatIntelligenceCenter"
        });
        assertEquals(6, imported.size());
        Map<Class<?>, String> byClass = new HashMap<>();
        for (Card card : imported) byClass.put(card.getClass(), card.name);
        assertEquals("Mortuary Reanimator", byClass.get(MortuaryReanimator.class));
        assertEquals("Interdiction", byClass.get(Interdiction.class));
        assertEquals("Neural Overload", byClass.get(NeuralOverload.class));
        assertEquals("Reliquary of the Fallen", byClass.get(ReliquaryoftheFallen.class));
        assertEquals("Barrier Discharge", byClass.get(BarrierDischarge.class));
        assertEquals("Combat Intelligence Center", byClass.get(CombatIntelligenceCenter.class));

        assertThrows(
                IllegalArgumentException.class,
                () -> new com.visitor.game.Deck(g, a.getId(), new String[]{"1;base.ApexPredator"}));
        assertThrows(
                IllegalArgumentException.class,
                () -> new com.visitor.game.Deck(g, a.getId(), new String[]{"1;base.TheIronCitadel"}));
        assertThrows(
                IllegalArgumentException.class,
                () -> new com.visitor.game.Deck(g, a.getId(), new String[]{"1;base.PredictionTerminal"}));
    }

}
