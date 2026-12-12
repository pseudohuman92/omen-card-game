package com.visitor.sets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.card.Card;
import com.visitor.card.CardFlavorCatalog;
import com.visitor.game.AiPlayer;
import com.visitor.game.Deck;
import com.visitor.game.Draft;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.HelperFunctions;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

import static org.junit.Assert.*;

/**
 * Consolidated regressions for OMEN-SET-001 (Approved Rulings 1B, 2A, 3A, 4A):
 * - Exact 205 Set 1 (base) / 67 Set 2 (set2) partition across omen_cards.json & Java packages
 * - 10 dual-color choice+creation Tomes in Set 2; 10 pure Gain {X}{Y} Tomes + UniversalCompendium in Set 1
 * - Legacy base.<Card> -> set2.<Card> alias map (resolveCardName, createCard, CardFlavorCatalog, Deck)
 * - Set 1 default vs. Set 1+2 toggle for Constructed Deck validation, Draft pools, and AiPlayer default deck
 */
public class OmenSet001Set2RegressionTest {

    private static final Set<String> SET2_CHOICE_TOMES = Set.of(
            "Bioinformatics", "OccultSciences", "BallisticTheory", "PredictiveDefense",
            "Necrobiology", "CombatEvolution", "BiologicalFortification", "RitesofRuin",
            "FuneralRites", "CombinedArms"
    );

    private static final Set<String> SET1_PURE_DUAL_TOMES = Set.of(
            "TheoriesofMutation", "NeuromancyVolI", "ArtofWar", "SystemsEngineering",
            "AnatomyoftheDead", "BiologyofWarfare", "BiologicalEngineering", "HorrorsinBattle",
            "EternalLaw", "JustWar", "UniversalCompendium"
    );

    private static JsonArray loadCatalogueCards() throws Exception {
        Path fromServer = Paths.get("..", "Guides", "omen_cards.json");
        Path jsonPath = Files.exists(fromServer) ? fromServer : Paths.get("Guides", "omen_cards.json");
        String raw = Files.readString(jsonPath, StandardCharsets.UTF_8);
        return JsonParser.parseString(raw).getAsJsonObject().getAsJsonArray("cards");
    }

    @Test
    public void catalogueAndRuntimePackagesMatchExact205BaseAnd67Set2Partition() throws Exception {
        JsonArray cards = loadCatalogueCards();
        assertEquals(272, cards.size());

        List<String> baseClasses = HelperFunctions.getClassesInPackage("com.visitor.sets.base");
        List<String> set2Classes = HelperFunctions.getClassesInPackage("com.visitor.sets.set2");
        assertEquals(205, baseClasses.size());
        assertEquals(67, set2Classes.size());

        int jsonBase = 0;
        int jsonSet2 = 0;
        int multicolorCount = 0;
        for (JsonElement elem : cards) {
            JsonObject spec = elem.getAsJsonObject();
            String id = spec.get("id").getAsString();
            String set = spec.get("set").getAsString();
            String cls = id.substring(id.indexOf('.') + 1);
            int colorCount = spec.getAsJsonObject("knowledgeRequirements").size();
            boolean shouldBeSet2 = colorCount >= 2 || SET2_CHOICE_TOMES.contains(cls);

            if (shouldBeSet2) {
                assertEquals("Expected set2 for " + id, "set2", set);
                assertTrue("Expected set2.* prefix for " + id, id.startsWith("set2."));
                assertTrue("Missing set2 Java class for " + cls, set2Classes.contains(cls));
                jsonSet2++;
                if (colorCount >= 2) multicolorCount++;
            } else {
                assertEquals("Expected base for " + id, "base", set);
                assertTrue("Expected base.* prefix for " + id, id.startsWith("base."));
                assertTrue("Missing base Java class for " + cls, baseClasses.contains(cls));
                jsonBase++;
            }
        }
        assertEquals(205, jsonBase);
        assertEquals(67, jsonSet2);
        assertEquals(57, multicolorCount);

        for (String tome : SET2_CHOICE_TOMES) {
            assertTrue("Dual-color choice Tome must be in set2: " + tome, set2Classes.contains(tome));
            assertFalse("Dual-color choice Tome must not remain in base: " + tome, baseClasses.contains(tome));
        }
        for (String tome : SET1_PURE_DUAL_TOMES) {
            assertTrue("Pure dual/five-color Tome must stay in base: " + tome, baseClasses.contains(tome));
            assertFalse("Pure dual/five-color Tome must not move to set2: " + tome, set2Classes.contains(tome));
        }
    }

    @Test
    public void legacyBaseAliasMapResolvesAll67Set2CardsAcrossFactoriesFlavorAndDecks() throws Exception {
        List<String> set2Classes = HelperFunctions.getClassesInPackage("com.visitor.sets.set2");
        assertEquals(67, set2Classes.size());

        try (GameTestFixture fixture = new GameTestFixture()) {
            UUID pid = fixture.player.getId();
            for (String cls : set2Classes) {
                String canonical = "set2." + cls;
                String legacy = "base." + cls;

                assertEquals("Legacy class alias must resolve for " + legacy,
                        canonical, HelperFunctions.resolveCardName(legacy));
                assertEquals("Canonical ID must resolve for " + canonical,
                        canonical, HelperFunctions.resolveCardName(canonical));

                Card viaCanonical = HelperFunctions.createCard(fixture.game, pid, canonical);
                Card viaLegacy = HelperFunctions.createCard(fixture.game, pid, legacy);
                assertNotNull(canonical, viaCanonical);
                assertNotNull(legacy, viaLegacy);
                assertEquals("set2", viaCanonical.toCardMessage().build().getSet());
                assertEquals("set2", viaLegacy.toCardMessage().build().getSet());
                assertEquals(viaCanonical.getClass(), viaLegacy.getClass());

                // Display-name legacy alias
                String legacyDisplay = "base." + viaCanonical.name.replace(" ", "").replace("-", "").replace("'", "");
                assertEquals("Legacy display alias must resolve for " + legacyDisplay,
                        canonical, HelperFunctions.resolveCardName(legacyDisplay));

                // Flavor lookup via canonical and legacy IDs
                String flavor = CardFlavorCatalog.forCardId(canonical);
                assertFalse("Flavor missing for " + canonical, flavor.isBlank());
                assertEquals("Legacy flavor lookup must match for " + legacy,
                        flavor, CardFlavorCatalog.forCardId(legacy));
            }

            // Legacy saved decklist containing base.CrimsonWarmonger & base.Bioinformatics loads cleanly
            Deck legacyDeck = new Deck(fixture.game, pid, new String[]{
                    "2;base.CrimsonWarmonger",
                    "1;base.Bioinformatics",
                    "2;base.CinderMilitant"
            });
            assertEquals(5, legacyDeck.size());
            Arraylist<String> exported = legacyDeck.toDeckList();
            assertTrue(exported.contains("2;set2.CrimsonWarmonger"));
            assertTrue(exported.contains("1;set2.Bioinformatics"));
            assertTrue(exported.contains("2;base.CinderMilitant"));
        }
    }

    @Test
    public void aiDefaultDecklistIsPureSet1AndPassesDefaultConstructedValidation() {
        String[] aiDeck = AiPlayer.defaultDecklist();
        for (String entry : aiDeck) {
            String cardId = HelperFunctions.resolveCardName(entry.split(";")[1]);
            assertTrue("AiPlayer default deck must contain only Set 1 base.* cards: " + cardId,
                    cardId.startsWith("base."));
        }
        String prev = System.getProperty(HelperFunctions.INCLUDE_SET2_PROPERTY);
        try {
            System.clearProperty(HelperFunctions.INCLUDE_SET2_PROPERTY);
            Deck.validateConstructedDecklist(aiDeck);
        } finally {
            restoreProperty(HelperFunctions.INCLUDE_SET2_PROPERTY, prev);
        }
    }

    @Test
    public void constructedValidationDefaultsToSet1OnlyAndSupportsSet1Plus2Toggle() {
        List<String> set1Deck = new ArrayList<>();
        for (String entry : AiPlayer.defaultDecklist()) {
            set1Deck.add(entry);
        }
        String[] withCanonicalSet2 = new ArrayList<>(set1Deck) {{
            set(0, "3;set2.CrimsonWarmonger");
        }}.toArray(new String[0]);
        String[] withLegacySet2 = new ArrayList<>(set1Deck) {{
            set(0, "3;base.CrimsonWarmonger");
        }}.toArray(new String[0]);

        String prev = System.getProperty(HelperFunctions.INCLUDE_SET2_PROPERTY);
        try {
            System.clearProperty(HelperFunctions.INCLUDE_SET2_PROPERTY);
            assertFalse(HelperFunctions.isSet2EnabledByDefault());
            assertEquals(List.of("base"), HelperFunctions.getDefaultLegalSets());

            // Set 1 only by default: rejects both canonical and legacy Set 2 entries
            Deck.validateConstructedDecklist(set1Deck.toArray(new String[0]));
            assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(withCanonicalSet2));
            assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(withLegacySet2));

            // Explicit ALL_SETS overload accepts both canonical and legacy Set 2 entries
            Deck.validateConstructedDecklist(withCanonicalSet2, HelperFunctions.ALL_SETS);
            Deck.validateConstructedDecklist(withLegacySet2, HelperFunctions.ALL_SETS);

            // System property toggle enables Set 1 + Set 2 by default
            System.setProperty(HelperFunctions.INCLUDE_SET2_PROPERTY, "true");
            assertTrue(HelperFunctions.isSet2EnabledByDefault());
            assertEquals(HelperFunctions.ALL_SETS, HelperFunctions.getDefaultLegalSets());
            Deck.validateConstructedDecklist(withCanonicalSet2);
            Deck.validateConstructedDecklist(withLegacySet2);
        } finally {
            restoreProperty(HelperFunctions.INCLUDE_SET2_PROPERTY, prev);
        }
    }

    @Test
    public void draftPoolDefaultsToSet1OnlyAndSupportsSet1Plus2Toggle() {
        String prev = System.getProperty(HelperFunctions.INCLUDE_SET2_PROPERTY);
        try {
            System.clearProperty(HelperFunctions.INCLUDE_SET2_PROPERTY);
            Draft defaultDraft = new Draft("p1", "p2");
            List<String> defaultPool = defaultDraft.getDraftPool();
            assertFalse(defaultPool.isEmpty());
            for (String id : defaultPool) {
                assertTrue("Default Draft pool must only include base.*: " + id, id.startsWith("base."));
                assertFalse("Default Draft pool must exclude generated-only: " + id, Deck.isGeneratedOnly(id));
            }

            Draft combinedDraft = new Draft("p1", "p2", false, HelperFunctions.ALL_SETS);
            List<String> combinedPool = combinedDraft.getDraftPool();
            assertEquals(defaultPool.size() + 67, combinedPool.size());
            assertTrue(combinedPool.contains("set2.CrimsonWarmonger"));
            assertTrue(combinedPool.contains("set2.Bioinformatics"));

            System.setProperty(HelperFunctions.INCLUDE_SET2_PROPERTY, "true");
            Draft toggledDraft = new Draft("p1", "p2");
            assertEquals(combinedPool.size(), toggledDraft.getDraftPool().size());
        } finally {
            restoreProperty(HelperFunctions.INCLUDE_SET2_PROPERTY, prev);
        }
    }

    @Test
    public void collectionIncludesBothSetsAndSupportsPerSetFiltering() {
        Arraylist<Card> all = HelperFunctions.getCollection();
        Arraylist<Card> set1Only = HelperFunctions.getCollection(List.of("base"));
        Arraylist<Card> set2Only = HelperFunctions.getCollection(List.of("set2"));

        assertEquals(67, set2Only.size());
        assertEquals(set1Only.size() + set2Only.size(), all.size());
        for (Card c : set1Only) {
            assertEquals("base", c.toCardMessage().build().getSet());
        }
        for (Card c : set2Only) {
            assertEquals("set2", c.toCardMessage().build().getSet());
        }
    }

    private static void restoreProperty(String key, String previous) {
        if (previous == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, previous);
        }
    }
}
