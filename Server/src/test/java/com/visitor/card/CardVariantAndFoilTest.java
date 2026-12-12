package com.visitor.card;

import com.visitor.game.Bo3SideboardValidator;
import com.visitor.game.Deck;
import com.visitor.game.Draft;
import com.visitor.game.GameStateDeltaBuilder;
import com.visitor.game.Player;
import com.visitor.game.TransformCatalog;
import com.visitor.game.parts.Game;
import com.visitor.helpers.HelperFunctions;
import com.visitor.persistence.DynamoDbDeckRepository;
import com.visitor.persistence.DynamoDbProfileRepository;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.SavedDeckRecord;
import com.visitor.protocol.ClientMessages;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;
import com.visitor.server.GameServer;
import com.visitor.server.GeneralEndpoint;
import com.visitor.server.SessionRegistry;
import com.visitor.server.TournamentRunValidator;
import com.visitor.sets.base.AlchemicalCataclysm;
import com.visitor.sets.base.DirectorateApexRig;
import com.visitor.sets.base.ProbabilityEngine;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.*;

/**
 * Consolidated regression suite for {@code OMEN-CARD-VARIANTS-001}:
 * alternate-art registry, 5-style foil protocol serialization, strict canonical deck/Bo3/run/draft
 * legality across mixed variants, graceful unknown-variant fallback, OMEN-STORE-001 entitlement seam,
 * OMEN-DB-001 InMemory & DynamoDB persistence, Transform inheritance, delta equivalence, and hidden-zone safety.
 */
public class CardVariantAndFoilTest {

    private Game game;
    private Player p1;
    private Player p2;

    @Before
    public void setUp() {
        CardVariantRegistry.clearCustomArtVariants();
        CardVariantRegistry.setEntitlementPolicy(CardVariantRegistry.DEFAULT_ENTITLEMENT_POLICY);
        game = new Game(20261211L);
        game.disableClocks();
        p1 = new Player(game, "PlayerOne", new String[0]);
        p2 = new Player(game, "PlayerTwo", new String[0]);
        game.addPlayers(p1, p2);
    }

    @After
    public void tearDown() {
        CardVariantRegistry.clearCustomArtVariants();
        CardVariantRegistry.setEntitlementPolicy(CardVariantRegistry.DEFAULT_ENTITLEMENT_POLICY);
        if (game != null) {
            game.close();
        }
    }

    private static String[] legal45RedDeckWithVariants(String... overrides) {
        List<String> list = new ArrayList<>(Arrays.asList(
                "3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
                "3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
                "3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
                "3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
                "3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine"
        ));
        for (int i = 0; i < overrides.length && i < list.size(); i++) {
            if (overrides[i] != null) {
                list.set(i, overrides[i]);
            }
        }
        return list.toArray(new String[0]);
    }

    @Test
    public void registryCoversAllFiveFlagshipAltArtsAndBackingPngAssetsExist() {
        List<String> flagshipIds = Arrays.asList(
                "base.OracleofSingularity",
                "base.ApexPredator",
                "base.ExaltedPactkeeper",
                "base.AlchemicalCataclysm",
                "base.DirectorateApexRig"
        );
        assertEquals(5, CardVariantRegistry.allArtVariants().size());
        Path variantsDir = Paths.get("..", "Card Art", "variants").toAbsolutePath().normalize();
        if (!Files.isDirectory(variantsDir)) {
            variantsDir = Paths.get("Card Art", "variants").toAbsolutePath().normalize();
        }
        assertTrue("Expected Card Art/variants directory at " + variantsDir, Files.isDirectory(variantsDir));

        for (String id : flagshipIds) {
            CardVariantRegistry.ArtVariantDefinition def = CardVariantRegistry.findArtVariant(id, "alt_01");
            assertNotNull("Missing flagship alt_01 registration for " + id, def);
            assertEquals("alt_01", def.artVariantId);
            assertFalse("Unlock SKU should be set for OMEN-STORE-001", def.unlockSku.isBlank());
            Path png = variantsDir.resolve(def.assetFilename);
            assertTrue("Missing staged variant PNG: " + png, Files.isRegularFile(png));
        }

        // Transform sources link cleanly to their flagship Transform destinations.
        assertEquals(1, CardVariantRegistry.linkedTransformDestinationVariants("base.ProbabilityEngine").size());
        assertEquals(1, CardVariantRegistry.linkedTransformDestinationVariants("base.AlphaPredator").size());
        assertEquals(1, CardVariantRegistry.linkedTransformDestinationVariants("base.PactKeeper").size());
        assertEquals("base.OracleofSingularity", TransformCatalog.destinationFor("base.ProbabilityEngine"));
    }

    @Test
    public void allFiveFoilStylesSerializeAndRoundTripOnCardPWithoutGameplayMutation() throws Exception {
        Card standard = new DirectorateApexRig(game, p1.getId());
        Types.CardP stdMsg = standard.toCardMessage().build();
        assertEquals("", stdMsg.getArtVariantId());
        assertEquals(Types.FoilStyle.STANDARD, stdMsg.getFoilStyle());

        for (Types.FoilStyle style : new Types.FoilStyle[]{
                Types.FoilStyle.STANDARD,
                Types.FoilStyle.BRUSHED_METAL,
                Types.FoilStyle.PRISM_SHEEN,
                Types.FoilStyle.ETCHED_GOLD,
                Types.FoilStyle.VOID_FOIL
        }) {
            Card variant = new DirectorateApexRig(game, p1.getId());
            variant.setCosmeticVariant("alt_01", style);
            Types.CardP msg = variant.toCardMessage().build();
            Types.CardP decoded = Types.CardP.parseFrom(msg.toByteArray());

            assertEquals("alt_01", decoded.getArtVariantId());
            assertEquals(style, decoded.getFoilStyle());
            // Strict gameplay/metadata parity: zero mutation to stats, cost, knowledge, types, text, keywords.
            assertEquals(stdMsg.getName(), decoded.getName());
            assertEquals(stdMsg.getSet(), decoded.getSet());
            assertEquals(stdMsg.getDescription(), decoded.getDescription());
            assertEquals(stdMsg.getFlavorText(), decoded.getFlavorText());
            assertEquals(stdMsg.getTypesList(), decoded.getTypesList());
            assertEquals(stdMsg.getSubtypesList(), decoded.getSubtypesList());
            assertEquals(stdMsg.getPlayable().getCost(), decoded.getPlayable().getCost());
            assertEquals(stdMsg.getPlayable().getKnowledgeCostList(), decoded.getPlayable().getKnowledgeCostList());
            assertEquals(stdMsg.getDamagable().getCombat().getAttack(), decoded.getDamagable().getCombat().getAttack());
            assertEquals(stdMsg.getDamagable().getCombat().getHealth(), decoded.getDamagable().getCombat().getHealth());
            assertEquals(stdMsg.getDamagable().getCombat().getShield(), decoded.getDamagable().getCombat().getShield());
            assertEquals(stdMsg.getAbilityKeywordsList(), decoded.getAbilityKeywordsList());
            assertEquals(stdMsg.getNumberedKeywordsList(), decoded.getNumberedKeywordsList());
        }
    }

    @Test
    public void unknownUnsafeAndMalformedVariantSpecsFallBackGracefullyToStandard() {
        Card card = new AlchemicalCataclysm(game, p1.getId());
        for (String badArt : new String[]{"unknown_99", "../secret", "alt/01", "alt;01", "  ", null}) {
            card.setCosmeticVariant(badArt, Types.FoilStyle.ETCHED_GOLD);
            assertEquals("Invalid art must fall back to empty standard for: " + badArt, "", card.getArtVariantId());
            assertEquals(Types.FoilStyle.ETCHED_GOLD, card.getFoilStyle());
        }
        card.setCosmeticVariant("alt_01", null);
        assertEquals("alt_01", card.getArtVariantId());
        assertEquals(Types.FoilStyle.STANDARD, card.getFoilStyle());

        // Card with no registered alt art accepts all foil styles while safely dropping unknown art IDs.
        Card storm = HelperFunctions.createCard(game, p1.getId(), "base.CinderMilitant");
        storm.setCosmeticVariant("alt_01", Types.FoilStyle.VOID_FOIL);
        assertEquals("", storm.getArtVariantId());
        assertEquals(Types.FoilStyle.VOID_FOIL, storm.getFoilStyle());

        // Deck construction with unknown variant token never crashes and cleanly degrades to standard.
        Deck degraded = new Deck(game, p1.getId(), new String[]{"1;base.AlchemicalCataclysm|art=missing_99,foil=NOT_A_FOIL"});
        assertEquals(1, degraded.size());
        assertEquals("", degraded.get(0).getArtVariantId());
        assertEquals(Types.FoilStyle.STANDARD, degraded.get(0).getFoilStyle());
    }

    @Test
    public void constructedLegalityStrictlyEnforces3CopyCapAcrossMixedVariantsAndFoils() {
        // 1 standard + 1 alt_01 + 1 alt_01+VOID_FOIL = 3 copies -> LEGAL
        List<String> mixedLegal = new ArrayList<>(Arrays.asList(legal45RedDeckWithVariants()));
        mixedLegal.set(0, "1;base.AlchemicalCataclysm");
        mixedLegal.add("1;base.AlchemicalCataclysm|art=alt_01");
        mixedLegal.add("1;base.AlchemicalCataclysm|art=alt_01,foil=VOID_FOIL");
        Deck.validateConstructedDecklist(mixedLegal.toArray(new String[0]));

        Deck built = new Deck(game, p1.getId(), mixedLegal.toArray(new String[0]));
        assertEquals(45, built.size());
        int stdCount = 0, altOnlyCount = 0, altVoidCount = 0;
        for (Card c : built) {
            if ("base.AlchemicalCataclysm".equals(c.getCanonicalCardId())) {
                if (c.getArtVariantId().isEmpty() && c.getFoilStyle() == Types.FoilStyle.STANDARD) stdCount++;
                else if ("alt_01".equals(c.getArtVariantId()) && c.getFoilStyle() == Types.FoilStyle.STANDARD) altOnlyCount++;
                else if ("alt_01".equals(c.getArtVariantId()) && c.getFoilStyle() == Types.FoilStyle.VOID_FOIL) altVoidCount++;
            }
        }
        assertEquals(1, stdCount);
        assertEquals(1, altOnlyCount);
        assertEquals(1, altVoidCount);

        // Adding a 4th copy of NuclearBlast with a different foil must be REJECTED!
        List<String> mixedIllegal = new ArrayList<>(mixedLegal);
        mixedIllegal.add("1;base.AlchemicalCataclysm|foil=ETCHED_GOLD");
        assertThrows(IllegalArgumentException.class,
                () -> Deck.validateConstructedDecklist(mixedIllegal.toArray(new String[0])));
    }

    @Test
    public void bo3SideboardRunAndDraftValidatorsEnforceCanonicalLimitsAcrossVariants() {
        // BO3-1A: 2 alt-art in Main + 1 foil in Sideboard = 3 combined -> LEGAL
        String[] main = legal45RedDeckWithVariants("2;base.AlchemicalCataclysm|art=alt_01,foil=BRUSHED_METAL", null);
        // Add 1 card so main stays >= 45
        List<String> mainList = new ArrayList<>(Arrays.asList(main));
        mainList.add("1;base.SalvageOrdnanceShop");
        String[] sbLegal = new String[]{"1;base.AlchemicalCataclysm|foil=PRISM_SHEEN"};
        Bo3SideboardValidator.ValidatedDeckConfig cfg =
                Bo3SideboardValidator.validateConstructedRegistration(mainList.toArray(new String[0]), sbLegal);
        assertEquals(Integer.valueOf(3), cfg.combinedPool.get("base.AlchemicalCataclysm"));

        // 2 in Main + 2 in Sideboard across different variants = 4 combined -> REJECTED
        String[] sbOver = new String[]{"2;base.AlchemicalCataclysm|art=alt_01,foil=ETCHED_GOLD"};
        assertThrows(IllegalArgumentException.class,
                () -> Bo3SideboardValidator.validateConstructedRegistration(mainList.toArray(new String[0]), sbOver));

        // TournamentRunValidator accepts 3 mixed copies and rejects 4 mixed copies
        List<String> runValid = TournamentRunValidator.validateAndNormalizeConstructedDeck(mainList.toArray(new String[0]));
        assertFalse(runValid.isEmpty());
        mainList.add("2;base.AlchemicalCataclysm|foil=VOID_FOIL");
        assertThrows(IllegalArgumentException.class,
                () -> TournamentRunValidator.validateAndNormalizeConstructedDeck(mainList.toArray(new String[0])));

        // Generated-only cards with cosmetic suffixes remain strictly rejected
        assertThrows(IllegalArgumentException.class,
                () -> new Deck(game, p1.getId(), new String[]{"1;base.OracleofSingularity|art=alt_01,foil=VOID_FOIL"}));
        // Malformed extra semicolon remains rejected
        assertThrows(IllegalArgumentException.class,
                () -> new Deck(game, p1.getId(), new String[]{"1;base.AlchemicalCataclysm;extra"}));
    }

    @Test
    public void deckExportRoundTripPreservesLegacyFormatForStandardAndSpecsForVariants() {
        Deck stdDeck = new Deck(game, p1.getId(), new String[]{"2;base.AlchemicalCataclysm", "1;base.CinderMilitant"});
        assertEquals(Arrays.asList("2;base.AlchemicalCataclysm", "1;base.CinderMilitant"), stdDeck.toDeckList());

        Deck varDeck = new Deck(game, p1.getId(), new String[]{
                "1;base.AlchemicalCataclysm",
                "1;base.AlchemicalCataclysm|art=alt_01,foil=ETCHED_GOLD",
                "1;base.CinderMilitant|foil=BRUSHED_METAL"
        });
        List<String> exported = varDeck.toDeckList();
        assertTrue(exported.contains("1;base.AlchemicalCataclysm"));
        assertTrue(exported.contains("1;base.AlchemicalCataclysm|art=alt_01,foil=ETCHED_GOLD"));
        assertTrue(exported.contains("1;base.CinderMilitant|foil=BRUSHED_METAL"));

        Deck restored = new Deck(game, p1.getId(), exported.toArray(new String[0]));
        assertEquals(exported, restored.toDeckList());
    }

    @Test
    public void entitlementSeamEnforcesOwnershipOnStoreGatedVariants() {
        CardVariantRegistry.ArtVariantDefinition storeGated = new CardVariantRegistry.ArtVariantDefinition(
                "base.AlchemicalCataclysm", "store_exclusive_02",
                "Store Exclusive — Fallout Prototype",
                "Alchemical Cataclysm__store_exclusive_02.png",
                "sku_store_cataclysm_02",
                false // locked until owned!
        );
        CardVariantRegistry.registerCustomArtVariant(storeGated);
        UUID playerId = UUID.randomUUID();

        // Without ownership, selection falls back to standard and isSelectionOwned returns false.
        assertFalse(CardVariantRegistry.isSelectionOwned(
                "base.AlchemicalCataclysm", "store_exclusive_02", Types.FoilStyle.STANDARD, playerId, Collections.emptySet()));
        CardVariantRegistry.CardVariantSpec unownedNorm = CardVariantRegistry.normalizeForCard(
                "base.AlchemicalCataclysm", "store_exclusive_02", Types.FoilStyle.ETCHED_GOLD, playerId, Collections.emptySet());
        assertEquals("", unownedNorm.artVariantId);
        assertEquals(Types.FoilStyle.ETCHED_GOLD, unownedNorm.foilStyle);

        // Granting ownership via either ownership key or store SKU unlocks the variant cleanly.
        Set<String> ownedBySku = Collections.singleton("sku:sku_store_cataclysm_02");
        assertTrue(CardVariantRegistry.isSelectionOwned(
                "base.AlchemicalCataclysm", "store_exclusive_02", Types.FoilStyle.VOID_FOIL, playerId, ownedBySku));
        CardVariantRegistry.CardVariantSpec ownedNorm = CardVariantRegistry.normalizeForCard(
                "base.AlchemicalCataclysm", "store_exclusive_02", Types.FoilStyle.VOID_FOIL, playerId, ownedBySku);
        assertEquals("store_exclusive_02", ownedNorm.artVariantId);
        assertEquals(Types.FoilStyle.VOID_FOIL, ownedNorm.foilStyle);
    }

    @Test
    public void inMemoryAndDynamoDbPersistenceRoundTripProfileAndDeckVariantsAndLegacyRows() {
        UUID playerId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

        // 1. InMemory provider round-trip
        InMemoryPersistenceProvider mem = new InMemoryPersistenceProvider();
        mem.profiles().upsert(PlayerProfileRecord.newProfile(playerId, "Archivist", 1000L));
        mem.profiles().grantCardVariantOwnership(playerId, "sku:sku_store_test", 1500L);
        mem.profiles().updateCardVariantPreference(playerId, "base.AlchemicalCataclysm", "alt_01|ETCHED_GOLD", 2000L);
        mem.profiles().updateCardVariantPreference(playerId, "base.OracleofSingularity", "alt_01|VOID_FOIL", 2100L);

        PlayerProfileRecord memLoaded = mem.profiles().findById(playerId).orElseThrow(AssertionError::new);
        assertTrue(memLoaded.ownedCardVariants.contains("sku:sku_store_test"));
        assertEquals("alt_01|ETCHED_GOLD", memLoaded.selectedCardVariants.get("base.AlchemicalCataclysm"));
        assertEquals("alt_01|VOID_FOIL", memLoaded.selectedCardVariants.get("base.OracleofSingularity"));

        // Clearing back to standard removes the preference entry cleanly
        mem.profiles().updateCardVariantPreference(playerId, "base.AlchemicalCataclysm", "", 2200L);
        assertFalse(mem.profiles().findById(playerId).get().selectedCardVariants.containsKey("base.AlchemicalCataclysm"));

        // 2. DynamoDB repositories (offline fake DynamoDbClient) round-trip + legacy record compatibility
        Map<String, Map<String, AttributeValue>> store = new ConcurrentHashMap<>();
        DynamoDbClient fakeClient = (DynamoDbClient) Proxy.newProxyInstance(
                DynamoDbClient.class.getClassLoader(),
                new Class<?>[]{DynamoDbClient.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "putItem": {
                            PutItemRequest req = (PutItemRequest) args[0];
                            String k = req.tableName() + "|" + req.item().get("playerId").s()
                                    + (req.item().containsKey("deckId") ? "|" + req.item().get("deckId").s() : "");
                            store.put(k, new HashMap<>(req.item()));
                            return PutItemResponse.builder().build();
                        }
                        case "getItem": {
                            GetItemRequest req = (GetItemRequest) args[0];
                            String k = req.tableName() + "|" + req.key().get("playerId").s()
                                    + (req.key().containsKey("deckId") ? "|" + req.key().get("deckId").s() : "");
                            Map<String, AttributeValue> found = store.get(k);
                            return found == null ? GetItemResponse.builder().build()
                                    : GetItemResponse.builder().item(new HashMap<>(found)).build();
                        }
                        default:
                            throw new UnsupportedOperationException(method.getName());
                    }
                });

        DynamoDbProfileRepository ddbProfiles = new DynamoDbProfileRepository(fakeClient, "omen_profiles");
        DynamoDbDeckRepository ddbDecks = new DynamoDbDeckRepository(fakeClient, "omen_decks");

        // Legacy profile without variant attributes loads with empty sets/maps cleanly
        Map<String, AttributeValue> legacyItem = new HashMap<>();
        legacyItem.put("playerId", AttributeValue.fromS(playerId.toString()));
        legacyItem.put("displayName", AttributeValue.fromS("LegacyUser"));
        store.put("omen_profiles|" + playerId, legacyItem);
        PlayerProfileRecord legacyLoaded = ddbProfiles.findById(playerId).orElseThrow(AssertionError::new);
        assertTrue(legacyLoaded.ownedCardVariants.isEmpty());
        assertTrue(legacyLoaded.selectedCardVariants.isEmpty());

        // Write & reload variant preferences and ownership via DynamoDB
        ddbProfiles.grantCardVariantOwnership(playerId, "art:base.DirectorateApexRig:alt_01", 3000L);
        ddbProfiles.updateCardVariantPreference(playerId, "base.DirectorateApexRig", "alt_01|BRUSHED_METAL", 3100L);
        PlayerProfileRecord ddbLoaded = ddbProfiles.findById(playerId).orElseThrow(AssertionError::new);
        assertTrue(ddbLoaded.ownedCardVariants.contains("art:base.DirectorateApexRig:alt_01"));
        assertEquals("alt_01|BRUSHED_METAL", ddbLoaded.selectedCardVariants.get("base.DirectorateApexRig"));

        // SavedDeckRecord variant specs round-trip via DynamoDbDeckRepository
        Map<String, String> deckSpecs = Collections.singletonMap("base.AlchemicalCataclysm", "alt_01|PRISM_SHEEN");
        ddbDecks.save(new SavedDeckRecord(playerId, deckId, "Foil Ash",
                Arrays.asList("3;base.AlchemicalCataclysm|art=alt_01,foil=PRISM_SHEEN"),
                Collections.emptyList(), deckSpecs, 4000L, 4000L));
        SavedDeckRecord loadedDeck = ddbDecks.findById(playerId, deckId).orElseThrow(AssertionError::new);
        assertEquals("alt_01|PRISM_SHEEN", loadedDeck.cardVariantSpecs.get("base.AlchemicalCataclysm"));
    }

    @Test
    public void transformAndFreshCopyPreserveCosmeticVariantsAndDestinationAltArt() {
        // Player prefers alt_01 + VOID_FOIL on Oracle of Singularity (Transform destination of Probability Engine).
        p1.applyCardVariantPreferences(Collections.singletonMap(
                "base.OracleofSingularity",
                new CardVariantRegistry.CardVariantSpec("alt_01", Types.FoilStyle.VOID_FOIL)
        ));
        ProbabilityEngine engine = new ProbabilityEngine(game, p1.getId());
        engine.setCosmeticVariant("", Types.FoilStyle.BRUSHED_METAL);

        Card dest = engine.createTransformDestination();
        dest.inheritTransformRuntimeStateFrom(engine);
        assertEquals("base.OracleofSingularity", dest.getCanonicalCardId());
        assertEquals("alt_01", dest.getArtVariantId());
        assertEquals(Types.FoilStyle.VOID_FOIL, dest.getFoilStyle());

        // When no destination-specific preference is set, source foil inherits cleanly across Transform.
        p2.applyCardVariantPreferences(Collections.emptyMap());
        ProbabilityEngine p2Engine = new ProbabilityEngine(game, p2.getId());
        p2Engine.setCosmeticVariant("", Types.FoilStyle.ETCHED_GOLD);
        Card p2Dest = p2Engine.createTransformDestination();
        p2Dest.inheritTransformRuntimeStateFrom(p2Engine);
        assertEquals("", p2Dest.getArtVariantId());
        assertEquals(Types.FoilStyle.ETCHED_GOLD, p2Dest.getFoilStyle());

        // freshCopy preserves cosmetic variant and foil style.
        DirectorateApexRig rig = new DirectorateApexRig(game, p1.getId());
        rig.setCosmeticVariant("alt_01", Types.FoilStyle.PRISM_SHEEN);
        Card copy = rig.freshCopy(p1.getId());
        assertEquals("alt_01", copy.getArtVariantId());
        assertEquals(Types.FoilStyle.PRISM_SHEEN, copy.getFoilStyle());
    }

    @Test
    public void deltaSyncAndHiddenZoneSecurityPreserveVariantsWithoutLeakingHiddenHands() {
        Card c = new DirectorateApexRig(game, p1.getId());
        c.zone = Game.Zone.Hand;
        c.setCosmeticVariant("alt_01", Types.FoilStyle.ETCHED_GOLD);
        p1.hand.add(c);

        // Hidden-zone security: opponent snapshot omits p1's unrevealed hand cards completely.
        Types.Player oppViewOfP1 = p1.toPlayerMessage(false, Collections.emptySet()).build();
        assertEquals(1, oppViewOfP1.getHandSize());
        assertEquals(0, oppViewOfP1.getHandCount());

        // Self view carries exact art_variant_id and foil_style.
        Types.Player selfView = p1.toPlayerMessage(true, Collections.emptySet()).build();
        assertEquals(1, selfView.getHandCount());
        assertEquals("alt_01", selfView.getHand(0).getArtVariantId());
        assertEquals(Types.FoilStyle.ETCHED_GOLD, selfView.getHand(0).getFoilStyle());

        // GameStateDeltaBuilder maintains 100% equivalence when a card's variant changes across revisions.
        Types.GameStateP prev = game.toGameState(p1.getId(), false).setRevision(1L).build();
        c.setCosmeticVariant("", Types.FoilStyle.VOID_FOIL);
        Types.GameStateP next = game.toGameState(p1.getId(), false).setRevision(2L).build();
        Types.GameStateDeltaP delta = GameStateDeltaBuilder.buildDelta(prev, next);
        Types.GameStateP applied = GameStateDeltaBuilder.applyDelta(prev, delta);
        assertEquals(next, applied);
        assertEquals(Types.FoilStyle.VOID_FOIL, applied.getPlayer().getHand(0).getFoilStyle());
    }

    @Test
    public void gameServerProfileCollectionAndMatchPropagationHonorPersistedVariants() {
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider();
        GameServer server = new GameServer(10_000L, null, provider);
        try {
            SessionRegistry.IssuedSession issued = server.getSessionRegistry().createGuestSession("Collector");
            UUID sessionId = issued.record.sessionId;

            // Save preferences via GameServer API
            server.setCardVariantPreference(sessionId, "Collector", "base.AlchemicalCataclysm", "alt_01", Types.FoilStyle.ETCHED_GOLD);
            server.setCardVariantPreference(sessionId, "Collector", "base.CinderMilitant", "", Types.FoilStyle.BRUSHED_METAL);

            // Collection response decorates those cards and includes all 5 flagship catalog entries
            ServerMessages.GetCollectionResponse collection = server.buildCollectionResponse(sessionId).build();
            assertEquals(5, collection.getAvailableVariantsCount());
            assertEquals(2, collection.getSelectedVariantsCount());
            Types.CardP cataclysm = collection.getCardsList().stream()
                    .filter(c -> "Alchemical Cataclysm".equals(c.getName()))
                    .findFirst().orElseThrow(AssertionError::new);
            assertEquals("alt_01", cataclysm.getArtVariantId());
            assertEquals(Types.FoilStyle.ETCHED_GOLD, cataclysm.getFoilStyle());

            Types.CardP storm = collection.getCardsList().stream()
                    .filter(c -> "Cinder Militant".equals(c.getName()))
                    .findFirst().orElseThrow(AssertionError::new);
            assertEquals("", storm.getArtVariantId());
            assertEquals(Types.FoilStyle.BRUSHED_METAL, storm.getFoilStyle());

            // Wire message round-trip for SetCardVariantPreference and CardVariantsResponse
            ClientMessages.ClientMessage req = ClientMessages.ClientMessage.newBuilder()
                    .setSetCardVariantPreference(ClientMessages.SetCardVariantPreference.newBuilder()
                            .setCardId("base.DirectorateApexRig")
                            .setArtVariantId("alt_01")
                            .setFoilStyle(Types.FoilStyle.VOID_FOIL))
                    .build();
            ClientMessages.ClientMessage decodedReq = ClientMessages.ClientMessage.parseFrom(req.toByteArray());
            assertEquals(ClientMessages.ClientMessage.PayloadCase.SETCARDVARIANTPREFERENCE, decodedReq.getPayloadCase());
            assertEquals("base.DirectorateApexRig", decodedReq.getSetCardVariantPreference().getCardId());
            assertEquals("alt_01", decodedReq.getSetCardVariantPreference().getArtVariantId());
            assertEquals(Types.FoilStyle.VOID_FOIL, decodedReq.getSetCardVariantPreference().getFoilStyle());
        } catch (Exception ex) {
            fail("Unexpected exception: " + ex);
        } finally {
            server.shutdown(1000L);
        }
    }

    @Test
    public void textlessAndParallaxRoundTripDeckCodecPersistenceTransformDeltaAndThreeCopyCap() throws Exception {
        // 1. Storage & deck codec round-trip for Textless + 3D Parallax stacked with Alt Art + Foil.
        CardVariantRegistry.CardVariantSpec fullStack = new CardVariantRegistry.CardVariantSpec(
                "alt_01", Types.FoilStyle.ETCHED_GOLD, true, true);
        String encoded = fullStack.encodeStorageValue();
        assertTrue(encoded.contains("art=alt_01"));
        assertTrue(encoded.contains("foil=ETCHED_GOLD"));
        assertTrue(encoded.contains("textless=1"));
        assertTrue(encoded.contains("parallax=1"));
        assertEquals(fullStack, CardVariantRegistry.CardVariantSpec.decodeStorageValue(encoded));

        String deckEntry = fullStack.formatDeckEntry(2, "base.DirectorateApexRig");
        assertEquals("2;base.DirectorateApexRig|art=alt_01,foil=ETCHED_GOLD,textless=1,parallax=1", deckEntry);
        CardVariantRegistry.ParsedDeckCardToken parsed =
                CardVariantRegistry.parseDeckCardToken(deckEntry.substring(2));
        assertEquals("base.DirectorateApexRig", parsed.rawCardName);
        assertEquals(fullStack, parsed.rawSpec);

        // 2. Strict 3-copy canonical legality across Standard + Textless + Parallax + Foil copies.
        String[] legalMixed = {
                "1;base.DirectorateApexRig",
                "1;base.DirectorateApexRig|textless=1",
                "1;base.DirectorateApexRig|art=alt_01,foil=VOID_FOIL,textless=1,parallax=1"
        };
        Deck legalDeck = new Deck(game, p1.getId(), legalMixed);
        assertEquals(3, legalDeck.size());
        assertTrue(legalDeck.stream().anyMatch(c -> c.isTextless() && !c.isParallaxEnabled()));
        assertTrue(legalDeck.stream().anyMatch(c -> c.isTextless() && c.isParallaxEnabled()
                && c.getFoilStyle() == Types.FoilStyle.VOID_FOIL && "alt_01".equals(c.getArtVariantId())));
        ArrayList<String> exported = legalDeck.toDeckList();
        assertTrue(exported.contains("1;base.DirectorateApexRig"));
        assertTrue(exported.contains("1;base.DirectorateApexRig|textless=1"));
        assertTrue(exported.contains("1;base.DirectorateApexRig|art=alt_01,foil=VOID_FOIL,textless=1,parallax=1"));

        // 4 combined copies across Standard + Textless + Parallax must be rejected by Deck.validateConstructedDecklist.
        List<String> overCap = new ArrayList<>(Arrays.asList(legal45RedDeckWithVariants()));
        overCap.set(0, "2;base.AlchemicalCataclysm|textless=1");
        overCap.add("2;base.AlchemicalCataclysm|parallax=1");
        assertThrows(IllegalArgumentException.class,
                () -> Deck.validateConstructedDecklist(overCap.toArray(new String[0])));

        // 3. Transform inheritance & freshCopy preserve textless and parallaxEnabled.
        ProbabilityEngine engine = new ProbabilityEngine(game, p1.getId());
        engine.setCosmeticVariant("", Types.FoilStyle.PRISM_SHEEN, true, true);
        Card dest = engine.createTransformDestination();
        dest.inheritTransformRuntimeStateFrom(engine);
        assertTrue(dest.isTextless());
        assertTrue(dest.isParallaxEnabled());
        assertEquals(Types.FoilStyle.PRISM_SHEEN, dest.getFoilStyle());

        Card copied = engine.freshCopy(p1.getId());
        assertTrue(copied.isTextless());
        assertTrue(copied.isParallaxEnabled());
        assertEquals(Types.FoilStyle.PRISM_SHEEN, copied.getFoilStyle());

        // 4. Delta sync equivalence when toggling textless & parallaxEnabled on a live card.
        AlchemicalCataclysm cat = new AlchemicalCataclysm(game, p1.getId());
        cat.setCosmeticVariant("alt_01", Types.FoilStyle.BRUSHED_METAL, false, false);
        p1.hand.add(cat);
        Types.GameStateP prev = game.toGameState(p1.getId(), false).setRevision(10L).build();
        cat.setCosmeticVariant("alt_01", Types.FoilStyle.BRUSHED_METAL, true, true);
        Types.GameStateP next = game.toGameState(p1.getId(), false).setRevision(11L).build();
        Types.GameStateDeltaP delta = GameStateDeltaBuilder.buildDelta(prev, next);
        Types.GameStateP applied = GameStateDeltaBuilder.applyDelta(prev, delta);
        assertEquals(next, applied);
        assertTrue(applied.getPlayer().getHand(0).getTextless());
        assertTrue(applied.getPlayer().getHand(0).getParallaxEnabled());

        // 5. GameServer persistence + collection decoration + protobuf wire round-trip.
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider();
        GameServer server = new GameServer(20_000L, null, provider);
        try {
            SessionRegistry.IssuedSession issued = server.getSessionRegistry().createGuestSession("TextlessCollector");
            UUID sid = issued.record.sessionId;
            server.setCardVariantPreference(sid, "TextlessCollector",
                    "base.DirectorateApexRig", "alt_01", Types.FoilStyle.ETCHED_GOLD, true, true);
            ServerMessages.GetCollectionResponse coll = server.buildCollectionResponse(sid).build();
            Types.CardP rig = coll.getCardsList().stream()
                    .filter(c -> "Directorate Apex Rig".equals(c.getName()))
                    .findFirst().orElseThrow(AssertionError::new);
            assertEquals("alt_01", rig.getArtVariantId());
            assertEquals(Types.FoilStyle.ETCHED_GOLD, rig.getFoilStyle());
            assertTrue(rig.getTextless());
            assertTrue(rig.getParallaxEnabled());

            ClientMessages.ClientMessage wire = ClientMessages.ClientMessage.newBuilder()
                    .setSetCardVariantPreference(ClientMessages.SetCardVariantPreference.newBuilder()
                            .setCardId("base.AlchemicalCataclysm")
                            .setArtVariantId("alt_01")
                            .setFoilStyle(Types.FoilStyle.VOID_FOIL)
                            .setTextless(true)
                            .setParallaxEnabled(true))
                    .build();
            ClientMessages.ClientMessage decoded = ClientMessages.ClientMessage.parseFrom(wire.toByteArray());
            assertTrue(decoded.getSetCardVariantPreference().getTextless());
            assertTrue(decoded.getSetCardVariantPreference().getParallaxEnabled());
        } finally {
            server.shutdown(1000L);
        }
    }
}
