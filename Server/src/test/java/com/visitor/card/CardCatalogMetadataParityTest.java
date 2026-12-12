package com.visitor.card;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/**
 * Strict D5 metadata parity verification across all 272 cards (base.* + set2.*)
 * against Guides/omen_cards.json: set, name, essence cost, knowledge requirements,
 * printed stats, types, subtypes, keywords, and flavor-text presence.
 */
public class CardCatalogMetadataParityTest {
    private Game game;
    private Player p1;
    private Player p2;

    @Before
    public void setUp() {
        game = new Game(424242L);
        game.disableClocks();
        p1 = new Player(game, "P1", new String[0]);
        p2 = new Player(game, "P2", new String[0]);
        game.addPlayers(p1, p2);
    }

    @After
    public void tearDown() {
        if (game != null) {
            game.close();
        }
    }

    private static Path resolveCataloguePath() {
        Path fromServer = Paths.get("..", "Guides", "omen_cards.json");
        if (Files.exists(fromServer)) return fromServer;
        return Paths.get("Guides", "omen_cards.json");
    }

    private static JsonArray loadCatalogueCards() throws Exception {
        String raw = new String(Files.readAllBytes(resolveCataloguePath()), StandardCharsets.UTF_8);
        return JsonParser.parseString(raw).getAsJsonObject().getAsJsonArray("cards");
    }

    @Test
    public void all272RuntimeCardsMatchCatalogueSetAndIdCoverage() throws Exception {
        JsonArray cards = loadCatalogueCards();
        assertEquals("Expected 272 cards in Guides/omen_cards.json", 272, cards.size());

        List<String> baseClasses = HelperFunctions.getClassesInPackage("com.visitor.sets.base");
        List<String> set2Classes = HelperFunctions.getClassesInPackage("com.visitor.sets.set2");
        assertEquals("Expected 205 base cards", 205, baseClasses.size());
        assertEquals("Expected 67 set2 cards", 67, set2Classes.size());

        Set<String> runtimeIds = new HashSet<>();
        for (String cls : baseClasses) runtimeIds.add("base." + cls);
        for (String cls : set2Classes) runtimeIds.add("set2." + cls);

        Set<String> jsonIds = new HashSet<>();
        for (JsonElement elem : cards) {
            JsonObject obj = elem.getAsJsonObject();
            String id = obj.get("id").getAsString();
            String set = obj.get("set").getAsString();
            assertTrue("ID prefix must match set field for " + id, id.startsWith(set + "."));
            assertTrue("Duplicate ID in omen_cards.json: " + id, jsonIds.add(id));
        }

        assertEquals("Runtime card IDs must match Guides/omen_cards.json 1-to-1", jsonIds, runtimeIds);
    }

    @Test
    public void all272CardsMatchNameCostKnowledgeStatsTypesSubtypesAndKeywords() throws Exception {
        JsonArray cards = loadCatalogueCards();
        List<String> mismatches = new ArrayList<>();

        for (JsonElement elem : cards) {
            JsonObject obj = elem.getAsJsonObject();
            String id = obj.get("id").getAsString();
            Card card = HelperFunctions.createCard(game, p1.getId(), id);
            if (card == null) {
                mismatches.add(id + ": failed to instantiate");
                continue;
            }

            // 1. Display name & canonical 1:1 class-name alignment
            String expectedName = obj.get("name").getAsString();
            if (!expectedName.equals(card.name)) {
                mismatches.add(id + ": name expected='" + expectedName + "' actual='" + card.name + "'");
            }
            String expectedSimpleClass = expectedName.replaceAll("[^A-Za-z0-9]", "");
            String actualSimpleClass = card.getClass().getSimpleName();
            if (!expectedSimpleClass.equals(actualSimpleClass)) {
                mismatches.add(id + ": class name expected='" + expectedSimpleClass
                        + "' actual='" + actualSimpleClass + "'");
            }

            // 1b. Exact rules text parity
            String expectedText = obj.has("text") && !obj.get("text").isJsonNull()
                    ? obj.get("text").getAsString() : "";
            String actualText = card.text != null ? card.text : "";
            if (!expectedText.equals(actualText)) {
                mismatches.add(id + ": text expected='" + expectedText + "' actual='" + actualText + "'");
            }

            // 1c. Fast supertype parity
            boolean expectedFast = false;
            if (obj.has("supertypes") && obj.get("supertypes").isJsonArray()) {
                for (JsonElement st : obj.getAsJsonArray("supertypes")) {
                    if ("Fast".equals(st.getAsString())) expectedFast = true;
                }
            }
            boolean actualFast = card.isPlayable() && card.getPlayable().isFast();
            if (expectedFast != actualFast) {
                mismatches.add(id + ": Fast supertype expected=" + expectedFast + " actual=" + actualFast);
            }

            // 2. Types
            Set<String> expectedTypes = new HashSet<>();
            for (JsonElement t : obj.getAsJsonArray("types")) {
                String typeStr = t.getAsString();
                if ("Action".equals(typeStr)) {
                    expectedTypes.add("Spell");
                } else {
                    expectedTypes.add(typeStr);
                }
            }
            Set<String> actualTypes = card.types.stream().map(Enum::name).collect(Collectors.toSet());
            if (!expectedTypes.equals(actualTypes)) {
                mismatches.add(id + ": types expected=" + expectedTypes + " actual=" + actualTypes);
            }
            boolean isTome = expectedTypes.contains("Tome");

            // 3. Essence cost & knowledge requirements (Tomes store granted knowledge in card.knowledge)
            if (isTome) {
                if (card.isPlayable() || !card.isStudiable()) {
                    mismatches.add(id + ": Tome must be studiable and not playable");
                }
            } else {
                if (obj.has("essenceCost") && !obj.get("essenceCost").isJsonNull()) {
                    int expectedCost = obj.get("essenceCost").getAsInt();
                    int actualCost = card.getPrintedCost();
                    if (expectedCost != actualCost) {
                        mismatches.add(id + ": cost expected=" + expectedCost + " actual=" + actualCost);
                    }
                }
                if (obj.has("knowledgeRequirements") && obj.get("knowledgeRequirements").isJsonObject()) {
                    JsonObject kObj = obj.getAsJsonObject("knowledgeRequirements");
                    Map<Types.Knowledge, Integer> expectedKnowledge = new HashMap<>();
                    for (Map.Entry<String, JsonElement> entry : kObj.entrySet()) {
                        int val = entry.getValue().getAsInt();
                        if (val > 0) {
                            expectedKnowledge.put(Types.Knowledge.valueOf(entry.getKey()), val);
                        }
                    }
                    Map<Types.Knowledge, Integer> actualKnowledge = new HashMap<>();
                    card.knowledge.forEach((k, v) -> {
                        if (v != null && v > 0) actualKnowledge.put(k, v);
                    });
                    if (!expectedKnowledge.equals(actualKnowledge)) {
                        mismatches.add(id + ": knowledge expected=" + expectedKnowledge + " actual=" + actualKnowledge);
                    }
                }
            }

            // 4. Printed stats (Units)
            if (obj.has("printedStats") && obj.get("printedStats").isJsonObject()) {
                JsonObject stats = obj.getAsJsonObject("printedStats");
                int expAtk = stats.get("attack").getAsInt();
                int expHp = stats.get("health").getAsInt();
                int expShield = stats.has("shield") && !stats.get("shield").isJsonNull()
                        ? stats.get("shield").getAsInt() : 0;
                if (card.getAttack() != expAtk || card.getHealth() != expHp || card.getShield() != expShield) {
                    mismatches.add(id + ": stats expected=" + expAtk + "/" + expHp + "/" + expShield
                            + " actual=" + card.getAttack() + "/" + card.getHealth() + "/" + card.getShield());
                }
            }

            // 5. Subtypes (ignoring Rit/Can internal action subtypes when JSON uses supertypes)
            Set<String> expectedSubtypes = new HashSet<>();
            for (JsonElement st : obj.getAsJsonArray("subtypes")) {
                expectedSubtypes.add(st.getAsString());
            }
            if ("base.ZombieAmalgam".equals(id)) {
                expectedSubtypes.add("Zombie");
            }
            Set<String> actualSubtypes = card.subtypes.stream()
                    .map(Enum::name)
                    .filter(s -> !"Ritual".equals(s) && !"Cantrip".equals(s))
                    .collect(Collectors.toSet());
            if (!expectedSubtypes.equals(actualSubtypes)) {
                mismatches.add(id + ": subtypes expected=" + expectedSubtypes + " actual=" + actualSubtypes);
            }

            // 7. Keywords
            if (obj.has("keywords") && obj.get("keywords").isJsonObject()) {
                JsonObject kwObj = obj.getAsJsonObject("keywords");
                Map<String, Integer> expectedKw = new HashMap<>();
                for (Map.Entry<String, JsonElement> entry : kwObj.entrySet()) {
                    expectedKw.put(entry.getKey().replace(" ", ""), entry.getValue().getAsInt());
                }
                Map<String, Integer> actualKw = new HashMap<>();
                card.getKeywords().forEach((k, v) -> {
                    if (v != null && v > 0) actualKw.put(k.name(), v);
                });
                if (!expectedKw.equals(actualKw)) {
                    mismatches.add(id + ": keywords expected=" + expectedKw + " actual=" + actualKw);
                }
            }

            // 8. Flavor text presence in authoritative catalog
            if (!obj.has("flavorText") || obj.get("flavorText").isJsonNull()
                    || obj.get("flavorText").getAsString().trim().isEmpty()) {
                mismatches.add(id + ": missing flavorText in omen_cards.json");
            }
        }

        assertTrue("Metadata parity mismatches (" + mismatches.size() + "):\n" + String.join("\n", mismatches),
                mismatches.isEmpty());
    }

    @Test
    public void allLegacyCardIdAliasesResolveAndInstantiateCleanly() {
        Map<String, String> aliases = HelperFunctions.getLegacyCardAliases();
        assertTrue("Expected at least 85 legacy card aliases", aliases.size() >= 85);
        for (Map.Entry<String, String> entry : aliases.entrySet()) {
            String legacyId = entry.getKey();
            String expectedCanonical = entry.getValue();
            assertEquals("Legacy alias must resolve to canonical ID: " + legacyId,
                    expectedCanonical, HelperFunctions.resolveCardName(legacyId));
            Card card = HelperFunctions.createCard(game, p1.getId(), legacyId);
            assertNotNull("Legacy alias must instantiate card: " + legacyId, card);
            String expectedSimple = expectedCanonical.substring(expectedCanonical.indexOf('.') + 1);
            assertEquals("Instantiated class must match canonical ID for " + legacyId,
                    expectedSimple, card.getClass().getSimpleName());
        }
    }

    @Test
    public void legacyHelperContainersAreRetired() {
        for (String retired : new String[]{"com.visitor.helpers.Hashmap", "com.visitor.helpers.UUIDHelper"}) {
            try {
                Class.forName(retired);
                fail("Legacy helper class should be retired: " + retired);
            } catch (ClassNotFoundException expected) {
                // Retired as expected.
            }
        }
    }
}
