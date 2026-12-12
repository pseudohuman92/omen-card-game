package com.visitor.sets;

import com.visitor.card.Card;
import com.visitor.card.CardFlavorCatalog;
import com.visitor.game.GameStateDeltaBuilder;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import com.visitor.sets.base.ThresholdAssassin;
import com.visitor.sets.base.SwornExecutioner;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

import static org.junit.Assert.*;

/**
 * Consolidated regressions for OMEN-LORE-006:
 * - 272/272 card flavorText serialization parity between Guides/omen_cards.json and CardP.flavor_text
 * - All 24 lore-accurate display-name renames (preserving stable base.* IDs)
 * - All 11 canonical subtype adjustments
 * - Delta sync preservation of CardP.flavor_text across CardPatchOp and updates across Transform
 */
public class OmenLore006RegressionTest {

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> loadCatalogCards() throws Exception {
        Path fromServer = Paths.get("..", "Guides", "omen_cards.json");
        Path jsonPath = Files.exists(fromServer) ? fromServer : Paths.get("Guides", "omen_cards.json");
        String raw = Files.readString(jsonPath, StandardCharsets.UTF_8);
        Map<String, Object> root = new com.google.gson.Gson().fromJson(raw, Map.class);
        return (List<Map<String, Object>>) root.get("cards");
    }

    @Test
    public void all272CatalogCardsSerializeExactNonEmptyFlavorText() throws Exception {
        List<Map<String, Object>> jsonCards = loadCatalogCards();
        assertEquals("Catalog must contain 272 cards", 272, jsonCards.size());
        assertEquals("CardFlavorCatalog must contain 272 entries", 272, CardFlavorCatalog.all().size());

        try (GameTestFixture fixture = new GameTestFixture()) {
            for (Map<String, Object> entry : jsonCards) {
                String id = (String) entry.get("id");
                String expectedFlavor = (String) entry.get("flavorText");
                assertNotNull("flavorText missing in omen_cards.json for " + id, expectedFlavor);
                assertFalse("flavorText empty in omen_cards.json for " + id, expectedFlavor.trim().isEmpty());

                Card card = HelperFunctions.createCard(fixture.game, fixture.player.getId(), id);
                assertNotNull("Failed to instantiate " + id, card);
                Types.CardP msg = card.toCardMessage().build();
                assertEquals("CardP.flavor_text mismatch for " + id, expectedFlavor, msg.getFlavorText());
            }
        }
    }

    @Test
    public void all24RenamedCardsKeepStableIdsAndUpdatedDisplayNames() throws Exception {
        Map<String, String> expectedNames = new LinkedHashMap<>();
        expectedNames.put("base.AcceleratedCalibration", "Accelerated Calibration");
        expectedNames.put("base.FieldObserver", "Field Observer");
        expectedNames.put("base.TheUnifiedTheorem", "The Unified Theorem");
        expectedNames.put("base.StrainGraftkeeper", "Strain Graftkeeper");
        expectedNames.put("base.AscendantCultivator", "Ascendant Cultivator");
        expectedNames.put("base.ThresholdAssassin", "Threshold Assassin");
        expectedNames.put("base.SwornExecutioner", "Sworn Executioner");
        expectedNames.put("base.FinalForeclosure", "Final Foreclosure");
        expectedNames.put("base.ForeclosureMark", "Foreclosure Mark");
        expectedNames.put("base.CinderMilitant", "Cinder Militant");
        expectedNames.put("base.SalvageOrdnanceShop", "Salvage Ordnance Shop");
        expectedNames.put("base.StrikeCellSafehouse", "Strike Cell Safehouse");
        expectedNames.put("base.BreachCell", "Breach Cell");
        expectedNames.put("base.VeteranBreachCell", "Veteran Breach Cell");
        expectedNames.put("base.BarricadeVolley", "Barricade Volley");
        expectedNames.put("base.AlchemicalCataclysm", "Alchemical Cataclysm");
        expectedNames.put("base.OverdrawnGrid", "Overdrawn Grid");
        expectedNames.put("base.BurntheBarricades", "Burn the Barricades");
        expectedNames.put("base.ClandestineOrdnanceShop", "Clandestine Ordnance Shop");
        expectedNames.put("base.TotalInsurrection", "Total Insurrection");
        expectedNames.put("base.DirectorateApexRig", "Directorate Apex Rig");
        expectedNames.put("base.ExclusionOrder", "Exclusion Order");
        expectedNames.put("base.AegisSectorDirector", "Aegis Sector Director");
        expectedNames.put("base.TotalContainmentMandate", "Total Containment Mandate");

        try (GameTestFixture fixture = new GameTestFixture()) {
            for (Map.Entry<String, String> e : expectedNames.entrySet()) {
                Card card = HelperFunctions.createCard(fixture.game, fixture.player.getId(), e.getKey());
                assertNotNull(e.getKey(), card);
                assertEquals(e.getKey(), e.getValue(), card.name);
            }
            // Linked Transform & token rules-text references
            assertTrue(HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base.ThresholdAssassin")
                    .text.contains("Sworn Executioner"));
            assertTrue(HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base.BreachCell")
                    .text.contains("Veteran Breach Cell"));
            assertTrue(HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base.AegisCommander")
                    .text.contains("Aegis Sector Director"));
            assertTrue(HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base.StrikeCellSafehouse")
                    .text.contains("Cinder Militant"));
            assertTrue(HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base.TroopCarrier")
                    .text.contains("Cinder Militants"));
            assertTrue(HelperFunctions.createCard(fixture.game, fixture.player.getId(), "set2.CrimsonWarmonger")
                    .text.contains("Cinder Militants"));
        }
    }

    @Test
    public void all11SubtypeAdjustedCardsMatchCanonicalSubtypes() throws Exception {
        Map<String, List<String>> expectedSubtypes = new LinkedHashMap<>();
        expectedSubtypes.put("base.ExperimentalDrone", Arrays.asList("Machine", "Experiment"));
        expectedSubtypes.put("base.PredictiveDrone", Arrays.asList("Machine", "Analyst"));
        expectedSubtypes.put("base.QuantumEngineer", Arrays.asList("Human", "Engineer"));
        expectedSubtypes.put("base.Bonebreaker", Arrays.asList("Mutant", "Brawler"));
        expectedSubtypes.put("set2.MnemonicReclaimer", Arrays.asList("Human", "Reclaimer"));
        expectedSubtypes.put("set2.ShieldSystemsAnalyst", Arrays.asList("Human", "Analyst"));
        expectedSubtypes.put("set2.RiotbornPredator", Arrays.asList("Mutant", "Predator"));
        expectedSubtypes.put("set2.GravefrontSummoner", Arrays.asList("Human", "Occultist"));
        expectedSubtypes.put("base.ShockRaiders", Arrays.asList("Human", "Raider"));
        expectedSubtypes.put("base.NotoriousRaiders", Arrays.asList("Human", "Raider"));
        expectedSubtypes.put("base.GuardianDrone", Arrays.asList("Machine", "Guardian"));

        try (GameTestFixture fixture = new GameTestFixture()) {
            for (Map.Entry<String, List<String>> e : expectedSubtypes.entrySet()) {
                Card card = HelperFunctions.createCard(fixture.game, fixture.player.getId(), e.getKey());
                assertNotNull(e.getKey(), card);
                assertEquals(e.getKey(), e.getValue(), card.toCardMessage().build().getSubtypesList());
            }
        }
    }

    @Test
    public void flavorTextPreservedAcrossDeltaPatchAndUpdatedOnTransform() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            ThresholdAssassin source = new ThresholdAssassin(fixture.game, fixture.player.getId());
            Types.CardP initialCard = source.toCardMessage().build();
            assertFalse(initialCard.getFlavorText().isEmpty());

            Types.GameStateP prev = Types.GameStateP.newBuilder()
                    .setId("g1").setRevision(1)
                    .setPlayer(Types.Player.newBuilder().setId(fixture.player.getId().toString()).addPlay(initialCard))
                    .setOpponent(Types.Player.newBuilder().setId(fixture.opponent.getId().toString()))
                    .build();

            // Ordinary state change (deplete) -> CardPatchOp preserves flavor_text
            Types.CardP depletedCard = initialCard.toBuilder().setDepleted(true).build();
            Types.GameStateP afterDeplete = prev.toBuilder()
                    .setRevision(2)
                    .setPlayer(prev.getPlayer().toBuilder().setPlay(0, depletedCard))
                    .build();
            Types.GameStateDeltaP patchDelta = GameStateDeltaBuilder.buildDelta(prev, afterDeplete);
            assertNotNull(patchDelta);
            assertTrue("Ordinary state change must use CardPatchOp",
                    patchDelta.getOpsList().stream().anyMatch(Types.StateDeltaOp::hasCardPatch));
            Types.GameStateP appliedPatch = GameStateDeltaBuilder.applyDelta(prev, patchDelta);
            assertEquals(initialCard.getFlavorText(), appliedPatch.getPlayer().getPlay(0).getFlavorText());

            // Transform into Deathbringer (same UUID, new display name + flavor_text) -> CardUpsertOp updates flavor_text
            SwornExecutioner transformed = new SwornExecutioner(fixture.game, fixture.player.getId());
            Types.CardP transformedCard = transformed.toCardMessage().setId(initialCard.getId()).build();
            assertNotEquals(initialCard.getFlavorText(), transformedCard.getFlavorText());
            Types.GameStateP afterTransform = afterDeplete.toBuilder()
                    .setRevision(3)
                    .setPlayer(afterDeplete.getPlayer().toBuilder().setPlay(0, transformedCard))
                    .build();
            Types.GameStateDeltaP transformDelta = GameStateDeltaBuilder.buildDelta(afterDeplete, afterTransform);
            assertNotNull(transformDelta);
            assertTrue("Transform must emit CardUpsertOp",
                    transformDelta.getOpsList().stream().anyMatch(Types.StateDeltaOp::hasCardUpsert));
            Types.GameStateP appliedTransform = GameStateDeltaBuilder.applyDelta(afterDeplete, transformDelta);
            assertEquals("Sworn Executioner", appliedTransform.getPlayer().getPlay(0).getName());
            assertEquals(transformedCard.getFlavorText(), appliedTransform.getPlayer().getPlay(0).getFlavorText());
        }
    }
}
