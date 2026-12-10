package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.base.FlameStrike;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;

import java.util.Arrays;
import java.util.Random;
import java.util.UUID;

import static org.junit.Assert.*;

public class DeckTest {
    private final Game game = new Game();
    private final UUID owner = UUID.randomUUID();
    private Card card() { return new Stormtrooper(game, owner); }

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
                "NeuralAscendant", "RecoveredAberration", "ThePerfectOrganism",
                "PactAscendant", "VeteranHitTeam", "AegisMarshal",
                "PredictiveDrone", "QuantumEngineer", "RealityShaper",
                "PatientOmega", "ApexPredator", "ImmortalMutant",
                "Deathbringer", "SoulPainter", "KeeperoftheDead",
                "NotoriousRaiders", "WarStrategist", "InfamousMercenary",
                "BarrierEngineer", "Citadel", "AegisHighCommander",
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
        assertFalse(Deck.isGeneratedOnly("Stormtrooper"));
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
        Deck ordinary = new Deck(game, owner, new String[]{"2;base.Stormtrooper"});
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
        Card a=card(), b=new FlameStrike(game,owner), c=card();
        deck.putToBottom(a,b,c);
        assertEquals(Arrays.asList("1;base.FlameStrike","2;base.Stormtrooper"), deck.toDeckList());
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
        for (String entry : new String[]{"0;base.Stormtrooper", "-2;base.Stormtrooper",
                "1", "1;", ";base.Stormtrooper", "1;base.Stormtrooper;extra"}) {
            assertThrows(entry, IllegalArgumentException.class,
                    () -> new Deck(game, owner, new String[]{entry}));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new Deck(game, owner, new String[]{null}));
        assertEquals(2, new Deck(game, owner, new String[]{"2;base.Stormtrooper"}).size());
    }

    @Test public void importedDecklistRejectsUnknownCardsInsteadOfSilentlyDroppingThem() {
        assertThrows(IllegalArgumentException.class,
                () -> new Deck(game, owner, new String[]{"1;base.ThisCardDoesNotExist"}));
    }

    @Test public void importedDecklistResolvesCaseInsensitiveAndDisplayNameAliases() {
        Deck deck = new Deck(game, owner, new String[]{
                "1;base.AllorNothing",
                "1;base.AnatomyoftheDead",
                "1;base.ShockRaiders",
                "1;base.FiringLine",
                "1;base.IncendiaryStrike",
                "1;base.CheapShot"
        });
        assertEquals(6, deck.size());
        assertEquals(Arrays.asList(
                "1;base.BlitzRobbers",
                "1;base.BorrowedVictory",
                "1;base.DarkPhonebook",
                "1;base.FireAtWill",
                "1;base.FlameStrike",
                "1;base.Prick"), deck.toDeckList());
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

}
