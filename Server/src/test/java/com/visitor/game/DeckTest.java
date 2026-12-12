package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.base.IncendiaryStrike;
import com.visitor.sets.base.CinderMilitant;
import org.junit.Test;

import java.util.Arrays;
import java.util.Random;
import java.util.UUID;

import static org.junit.Assert.*;

public class DeckTest {
    private final Game game = new Game();
    private final UUID owner = UUID.randomUUID();
    private Card card() { return new CinderMilitant(game, owner); }

    @Test public void forecastCandidatesAreBoundedOrderedAndReadOnly() {
        Deck deck = new Deck(owner);
        assertEquals(Arrays.asList(), deck.forecastCandidates(3));
        Card a=card(), b=card(), c=card();
        deck.putToBottom(a,b,c);
        assertEquals(Arrays.asList(a.getId(),b.getId()), deck.forecastCandidates(2));
        assertEquals(Arrays.asList(a.getId(),b.getId(),c.getId()), deck.forecastCandidates(99));
        assertThrows(IllegalArgumentException.class, () -> deck.forecastCandidates(-1));
        assertThrows(UnsupportedOperationException.class, () -> deck.forecastCandidates(2).clear());
        assertEquals(Arrays.asList(a,b,c), deck);
    }

    @Test public void forecastPartitionReordersOnlyInspectedCards() {
        Deck deck = new Deck(owner);
        Card a=card(), b=card(), c=card(), d=card(), e=card();
        deck.putToBottom(a,b,c,d,e);
        deck.reorderForecast(3, Arrays.asList(c.getId(), a.getId()), Arrays.asList(b.getId()));
        assertEquals(Arrays.asList(c,a,d,e,b), deck);
        for (Card item : deck) assertEquals(Base.Zone.Deck, item.zone);
        deck.reorderForecast(0, Arrays.asList(), Arrays.asList());
        assertEquals(Arrays.asList(c,a,d,e,b), deck);
    }

    @Test public void forecastRejectsInvalidPartitionsWithoutMutation() {
        Deck deck = new Deck(owner);
        Card a=card(), b=card(), c=card(), d=card();
        deck.putToBottom(a,b,c,d);
        assertThrows(IllegalArgumentException.class, () -> deck.reorderForecast(5, Arrays.asList(), Arrays.asList()));
        assertThrows(IllegalArgumentException.class, () -> deck.reorderForecast(2, Arrays.asList(a.getId()), Arrays.asList(a.getId())));
        assertThrows(IllegalArgumentException.class, () -> deck.reorderForecast(2, Arrays.asList(a.getId()), Arrays.asList(d.getId())));
        assertThrows(IllegalArgumentException.class, () -> deck.reorderForecast(2, Arrays.asList(a.getId()), Arrays.asList()));
        assertThrows(IllegalArgumentException.class, () -> deck.reorderForecast(2, null, Arrays.asList()));
        assertEquals(Arrays.asList(a,b,c,d), deck);
        for (Card item : deck) assertEquals(Base.Zone.Deck, item.zone);
    }

    @Test public void allTransformDestinationsAreGeneratedOnly() {
        String[] destinations = {
                "NeuralSavant", "ReconstitutedSpecimen", "ThePerfectOrganism",
                "ExaltedPactkeeper", "VeteranBreachCell", "AegisMarshal",
                "PredictiveDrone", "QuantumEngineer", "RealityShaper",
                "PatientOmega", "ApexPredator", "UndyingMutant",
                "SwornExecutioner", "SoulSculptor", "KeeperoftheDead",
                "NotoriousRaiders", "WarStrategist", "InfamousMercenary",
                "BarrierEngineer", "MobileBulwark", "AegisSectorDirector",
                "OracleofSingularity", "TheProgenitor", "TheUnhallowed",
                "DoomsdayArsenal", "TheIronCitadel"
        };
        assertEquals(26, destinations.length);
        for (String id : destinations) {
            assertTrue(id, Deck.isGeneratedOnly(id));
            assertTrue(id, Deck.isGeneratedOnly("base." + id));
            assertThrows(id, IllegalArgumentException.class,
                    () -> new Deck(game, owner, new String[]{"1;base." + id}));
            assertFalse(id, Draft.cardClasses.contains(id));
        }
        assertFalse(Deck.isGeneratedOnly("CinderMilitant"));
        assertFalse(Deck.isGeneratedOnly("base.ExperimentalDrone"));
    }

    @Test public void generatedOnlyAssetsCannotEnterImportedDecklists() {
        for (String id : new String[]{"PredictionTerminal", "IncubationPod", "BoneAltar",
                "AmmunitionCache", "ShieldStation"}) {
            for (String prefix : new String[]{"base.", ""}) {
                assertThrows(id, IllegalArgumentException.class,
                        () -> new Deck(game, owner, new String[]{"1;" + prefix + id}));
            }
        }
        Deck ordinary = new Deck(game, owner, new String[]{"2;base.CinderMilitant"});
        assertEquals(2, ordinary.size());
    }

    @Test public void bottomInsertionAppendsAndPreservesBatchOrder() {
        Deck deck = new Deck(owner);
        Card a=card(), b=card(), c=card(), d=card();
        deck.putToBottom(a, b);
        deck.putToBottom(c, d);
        assertEquals(Arrays.asList(a,b,c,d), deck);
        for (Card card : deck) assertEquals(Base.Zone.Deck, card.zone);
        assertEquals(Arrays.asList(a,b,c,d), deck.extractFromTop(4));
    }

    @Test public void topInsertionWorksOnEmptyDeckAndPreservesBatchOrder() {
        Deck deck = new Deck(owner);
        Card a=card(), b=card(), c=card();
        deck.putToTop(c);
        deck.putToTop(a,b);
        assertEquals(Arrays.asList(a,b,c), deck.extractFromTop(3));
    }

    @Test public void emptyInsertionsAreNoOps() {
        Deck deck = new Deck(owner);
        deck.putToBottom(); deck.putToTop(); deck.shuffleInto();
        assertTrue(deck.isEmpty());
    }

    @Test public void invalidIndexDoesNotChangeCardZoneOrDeck() {
        Deck deck = new Deck(owner);
        Card card=card();
        assertThrows(IndexOutOfBoundsException.class, () -> deck.putToIndex(-1,card));
        assertThrows(IndexOutOfBoundsException.class, () -> deck.putToIndex(1,card));
        assertEquals(Base.Zone.None, card.zone);
        assertTrue(deck.isEmpty());
    }

    @Test public void randomInsertionWorksOnEmptyAndSingleCardDecks() {
        Deck deck = new Deck(owner);
        Card a=card(), b=card();
        deck.shuffleInto(a);
        assertSame(a,deck.get(0));
        deck.shuffleInto(b);
        assertEquals(2,deck.size());
        assertTrue(deck.containsAll(Arrays.asList(a,b)));
        for (Card card : deck) assertEquals(Base.Zone.Deck, card.zone);
    }

    @Test public void randomInsertionCanChooseBottomAndUpdatesBoundForEachCard() {
        Deck deck = new Deck(owner);
        Card a=card(), b=card(), c=card();
        deck.putToTop(a);
        deck.shuffleInto(new Random() {
            int expected=2;
            @Override public int nextInt(int bound) {
                assertEquals(expected++,bound);
                return bound-1;
            }
        }, b,c);
        assertEquals(Arrays.asList(a,b,c),deck);
    }

    @Test public void exportUsesRealClassIdentifiersWithoutReorderingDeck() {
        Deck deck = new Deck(owner);
        Card a=card(), b=new IncendiaryStrike(game,owner), c=card();
        deck.putToBottom(a,b,c);
        assertEquals(Arrays.asList("2;base.CinderMilitant","1;base.IncendiaryStrike"), deck.toDeckList());
        assertEquals(Arrays.asList(a,b,c),deck);
        Deck restored = new Deck(game, owner, deck.toDeckList().toArray(new String[0]));
        assertEquals(3,restored.size());
        assertEquals(deck.toDeckList(),restored.toDeckList());
    }
    @Test public void generatedOnlyCardsCannotBeExportedAsImportableDecklists() {
        Deck deck = new Deck(owner);
        Card generated = new com.visitor.sets.base.ApexPredator(game, owner);
        deck.putToBottom(generated);
        assertThrows(IllegalStateException.class, deck::toDeckList);
        assertEquals(1, deck.size());
        assertSame(generated, deck.get(0));
        deck.clear();
        deck.putToBottom(new com.visitor.sets.base.PredictionTerminal(game, owner));
        assertThrows(IllegalStateException.class, deck::toDeckList);
    }

    @Test public void importedDecklistRejectsMalformedOrNonpositiveEntries() {
        for (String entry : new String[]{"0;base.CinderMilitant", "-2;base.CinderMilitant",
                "1", "1;", ";base.CinderMilitant", "1;base.CinderMilitant;extra"}) {
            assertThrows(entry, IllegalArgumentException.class,
                    () -> new Deck(game, owner, new String[]{entry}));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new Deck(game, owner, new String[]{null}));
        assertEquals(2, new Deck(game, owner, new String[]{"2;base.CinderMilitant"}).size());
    }

    @Test public void importedDecklistRejectsUnknownCardsInsteadOfSilentlyDroppingThem() {
        assertThrows(IllegalArgumentException.class,
                () -> new Deck(game, owner, new String[]{"1;base.ThisCardDoesNotExist"}));
    }

    @Test public void importedDecklistResolvesCaseInsensitiveAndDisplayNameAliases() {
        Deck deck = new Deck(game, owner, new String[]{
                "1;base.BurntheBarricades",
                "1;base.AnatomyoftheDead",
                "1;base.ShockRaiders",
                "1;base.BarricadeVolley",
                "1;base.IncendiaryStrike",
                "1;base.CheapShot"
        });
        assertEquals(6, deck.size());
        assertEquals(Arrays.asList(
                "1;base.AnatomyoftheDead",
                "1;base.BarricadeVolley",
                "1;base.BurntheBarricades",
                "1;base.CheapShot",
                "1;base.IncendiaryStrike",
                "1;base.ShockRaiders"), deck.toDeckList());
    }

    @Test public void importedDecklistRejectsGeneratedOnlyCardsViaCaseInsensitiveAliases() {
        for (String alias : new String[]{"1;base.shieldstation", "1;base.bonealtar",
                "1;base.predictionterminal", "1;base.incubationpod", "1;base.ammunitioncache"}) {
            assertThrows(alias, IllegalArgumentException.class,
                    () -> new Deck(game, owner, new String[]{alias}));
        }
    }

    @Test public void allCollectibleCollectionEntriesImportByCanonicalIdAndDisplayAlias() {
        com.visitor.helpers.Arraylist<Card> collection = com.visitor.helpers.HelperFunctions.getCollection();
        assertFalse(collection.isEmpty());
        for (Card c : collection) {
            String canonical = "base." + c.getClass().getSimpleName();
            if (Deck.isGeneratedOnly(canonical)) {
                assertThrows(canonical, IllegalArgumentException.class,
                        () -> new Deck(game, owner, new String[]{"1;" + canonical}));
            } else {
                Deck imported = new Deck(game, owner, new String[]{"1;" + canonical});
                assertEquals(1, imported.size());
                String displayAlias = "base." + c.name.replace(" ", "").replace(".", "").replace("-", "").replace("'", "");
                Deck importedByAlias = new Deck(game, owner, new String[]{"1;" + displayAlias});
                assertEquals(1, importedByAlias.size());
            }
        }
    }

    private static String[] legal45CardRedDeck() {
        return new String[]{
                "3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
                "3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
                "3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
                "3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
                "3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine"
        };
    }

    @Test public void constructedValidatorAccepts45CardMinimumAndUnboundedLargerDecks() {
        String[] fortyFive = legal45CardRedDeck();
        Deck.validateConstructedDecklist(fortyFive);

        String[] sixty = Arrays.copyOf(fortyFive, 20);
        sixty[15] = "3;base.SalvageOrdnanceShop";
        sixty[16] = "3;base.AlchemicalCataclysm";
        sixty[17] = "3;base.WarEconomy";
        sixty[18] = "3;base.ChainReaction";
        sixty[19] = "3;base.TotalInsurrection";
        Deck.validateConstructedDecklist(sixty);
    }

    @Test public void constructedValidatorRejectsUnder45CardsAndEmptyOrNullDeck() {
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(null));
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(new String[0]));

        String[] fortyFour = legal45CardRedDeck();
        fortyFour[0] = "2;base.TacticalBriefing";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(fortyFour));
    }

    @Test public void constructedValidatorRejectsExcessCopiesIncludingSplitAndAliasedEntries() {
        String[] fourInOneLine = legal45CardRedDeck();
        fourInOneLine[4] = "4;base.CinderMilitant";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(fourInOneLine));

        String[] splitEntries = Arrays.copyOf(legal45CardRedDeck(), 16);
        splitEntries[4] = "2;base.CinderMilitant";
        splitEntries[15] = "2;base.CinderMilitant";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(splitEntries));

        // base.ShockRaiders is the display-name alias for base.ShockRaiders.
        String[] aliasedOverflow = Arrays.copyOf(legal45CardRedDeck(), 16);
        aliasedOverflow[1] = "2;base.ShockRaiders";
        aliasedOverflow[15] = "2;base.ShockRaiders";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(aliasedOverflow));
    }

    @Test public void constructedValidatorRejectsUnknownGeneratedOnlyAndTokenCards() {
        String[] unknownCard = legal45CardRedDeck();
        unknownCard[0] = "3;base.NonExistentCard";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(unknownCard));

        String[] generatedInfra = legal45CardRedDeck();
        generatedInfra[0] = "3;base.PredictionTerminal";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(generatedInfra));

        String[] transformDest = legal45CardRedDeck();
        transformDest[0] = "3;base.ApexPredator";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(transformDest));

        String[] tokenCard = legal45CardRedDeck();
        tokenCard[0] = "3;token.UnitToken";
        assertThrows(IllegalArgumentException.class, () -> Deck.validateConstructedDecklist(tokenCard));
        assertTrue(Deck.isGeneratedOnly("token.UnitToken"));
        assertTrue(Deck.isGeneratedOnly("UnitToken"));
    }

    @Test public void allBundledStarterDecksRepresentFiveFactionsAndPassConstructedValidation() throws Exception {
        java.nio.file.Path decksDir = java.nio.file.Paths.get("..", "Client", "decks").toAbsolutePath().normalize();
        assertTrue("Expected Client/decks directory at " + decksDir, java.nio.file.Files.isDirectory(decksDir));

        java.util.List<java.nio.file.Path> deckFiles;
        try (java.util.stream.Stream<java.nio.file.Path> stream = java.nio.file.Files.list(decksDir)) {
            deckFiles = stream
                    .filter(p -> p.getFileName().toString().endsWith(".deck"))
                    .sorted()
                    .collect(java.util.stream.Collectors.toList());
        }
        java.util.List<String> expectedNames = Arrays.asList(
                "Blue Deck.deck", "Green Deck.deck", "Purple Deck.deck", "Red Deck.deck", "Yellow Deck.deck");
        java.util.List<String> actualNames = deckFiles.stream().map(p -> p.getFileName().toString())
                .collect(java.util.stream.Collectors.toList());
        assertTrue("Client/decks must include all 5 mono-faction starter decks: " + actualNames,
                actualNames.containsAll(expectedNames));
        deckFiles = deckFiles.stream()
                .filter(p -> expectedNames.contains(p.getFileName().toString()))
                .collect(java.util.stream.Collectors.toList());

        java.nio.file.Path cardsJson = java.nio.file.Paths.get("..", "Guides", "omen_cards.json").toAbsolutePath().normalize();
        String jsonText = java.nio.file.Files.readString(cardsJson);

        java.util.Map<String, com.visitor.protocol.Types.Knowledge> expectedFaction = java.util.Map.of(
                "Blue Deck.deck", com.visitor.protocol.Types.Knowledge.BLUE,
                "Green Deck.deck", com.visitor.protocol.Types.Knowledge.GREEN,
                "Purple Deck.deck", com.visitor.protocol.Types.Knowledge.PURPLE,
                "Red Deck.deck", com.visitor.protocol.Types.Knowledge.RED,
                "Yellow Deck.deck", com.visitor.protocol.Types.Knowledge.YELLOW
        );

        for (java.nio.file.Path deckFile : deckFiles) {
            String filename = deckFile.getFileName().toString();
            java.util.List<String> lines = new java.util.ArrayList<>();
            for (String rawLine : java.nio.file.Files.readAllLines(deckFile)) {
                String trimmed = rawLine.trim();
                if (trimmed.isEmpty()) continue;
                if (trimmed.startsWith("#")) {
                    if (trimmed.toLowerCase(java.util.Locale.ROOT).contains("sideboard")) break;
                    continue;
                }
                lines.add(trimmed);
            }
            assertTrue(filename + " must have a deck name header and card entries", lines.size() > 1);
            String[] entries = lines.subList(1, lines.size()).toArray(new String[0]);

            Deck.validateConstructedDecklist(entries);
            Deck loaded = new Deck(game, owner, entries);
            assertTrue(filename + " must have at least 45 cards", loaded.size() >= Deck.CONSTRUCTED_MIN_CARDS);

            com.visitor.protocol.Types.Knowledge expectedColor = expectedFaction.get(filename);
            com.visitor.helpers.CounterMap<com.visitor.protocol.Types.Knowledge> colors = loaded.getDeckColors();
            assertEquals(filename + " must be strictly mono-faction (" + expectedColor + ")",
                    java.util.Set.of(expectedColor), colors.keySet());

            for (String entry : entries) {
                String cardId = entry.split(";", 2)[1];
                assertTrue(filename + " card " + cardId + " must exist in Guides/omen_cards.json",
                        jsonText.contains("\"id\": \"" + cardId + "\""));
            }
        }
    }

    @Test public void isGeneratedOnlyIsSetAgnosticAcrossBaseSet2AndFutureSets() {
        assertTrue(Deck.isGeneratedOnly("base.ApexPredator"));
        assertTrue(Deck.isGeneratedOnly("set2.ApexPredator"));
        assertTrue(Deck.isGeneratedOnly("future.PredictionTerminal"));
        assertTrue(Deck.isGeneratedOnly("set2.UnitToken"));
        assertTrue(Deck.isGeneratedOnly("token.Bat"));
        assertTrue(Deck.isGeneratedOnly("NotoriousRaiders"));
        assertTrue(TransformCatalog.isTransformDestinationClass("set2.NotoriousRaiders"));
        assertFalse(Deck.isGeneratedOnly("base.CinderMilitant"));
        assertFalse(Deck.isGeneratedOnly("set2.VanguardScout"));
        assertFalse(Deck.isGeneratedOnly("   "));
        assertFalse(Deck.isGeneratedOnly(null));
    }

}
