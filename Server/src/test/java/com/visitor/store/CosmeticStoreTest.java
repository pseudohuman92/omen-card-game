package com.visitor.store;

import com.visitor.card.CardVariantRegistry;
import com.visitor.game.EmoteRegistry;
import com.visitor.persistence.CosmeticPurchaseCommit;
import com.visitor.persistence.DynamoDbProfileRepository;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.ProfileRepository;
import com.visitor.persistence.StoreTransactionRecord;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.ClientMessages;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;
import com.visitor.server.GameServer;
import com.visitor.server.SessionRegistry;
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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Consolidated regression suite for {@code OMEN-STORE-001} ({@code STORE-1A}):
 * strictly cosmetics-only catalog, Omen Shards earning policy, atomic idempotent purchases,
 * concurrent purchase safety, duplicate/insufficient-balance rejection, pluggable
 * {@link PurchaseProvider} + {@link OfflineTestReceiptProvider}, instant equip,
 * {@link StoreEntitlementPolicy} integration with {@link CardVariantRegistry},
 * InMemory + DynamoDB persistence round-trip, and {@link GameServer} / protobuf integration.
 */
public class CosmeticStoreTest {

    private AtomicLong clock;
    private InMemoryPersistenceProvider persistence;
    private OfflineTestReceiptProvider testReceiptProvider;
    private CosmeticStoreService storeService;

    @Before
    public void setUp() {
        CardVariantRegistry.clearCustomArtVariants();
        CardVariantRegistry.setEntitlementPolicy(CardVariantRegistry.DEFAULT_ENTITLEMENT_POLICY);
        clock = new AtomicLong(1_700_000_000_000L);
        persistence = new InMemoryPersistenceProvider(clock::get);
        byte[] deterministicTestKey = "omen-offline-test-verifier-key-32b".getBytes(StandardCharsets.UTF_8);
        testReceiptProvider = new OfflineTestReceiptProvider(deterministicTestKey);
        storeService = new CosmeticStoreService(
                CosmeticCatalog.defaultCatalog(),
                persistence.profiles(),
                Arrays.asList(new CurrencyPurchaseProvider(), testReceiptProvider),
                new CurrencyRewardPolicy(),
                clock::get);
    }

    @After
    public void tearDown() {
        CardVariantRegistry.clearCustomArtVariants();
        CardVariantRegistry.setEntitlementPolicy(CardVariantRegistry.DEFAULT_ENTITLEMENT_POLICY);
    }

    // ── 1. Strictly Cosmetics-Only Catalog & Direct Pricing ──────────────────

    @Test
    public void defaultCatalogIsStrictlyCosmeticsOnlyWithDirectPricingAndAllCategories() {
        CosmeticCatalog catalog = CosmeticCatalog.defaultCatalog();
        assertEquals(27, catalog.allItems().size());
        assertEquals(5, catalog.itemsByCategory(CosmeticCategory.CARD_VARIANT).size());
        assertEquals(4, catalog.itemsByCategory(CosmeticCategory.FOIL_STYLE).size());
        assertEquals(1, catalog.itemsByCategory(CosmeticCategory.CARD_FRAME).size());
        assertEquals(1, catalog.itemsByCategory(CosmeticCategory.PARALLAX).size());
        assertEquals(5, catalog.itemsByCategory(CosmeticCategory.THEME).size());
        assertEquals(5, catalog.itemsByCategory(CosmeticCategory.CARD_BACK).size());
        assertEquals(6, catalog.itemsByCategory(CosmeticCategory.EMOTE).size());
        assertTrue("Featured tab must surface multiple curated cosmetics", catalog.featuredItems().size() >= 6);

        Set<String> seenIds = new HashSet<>();
        for (CosmeticItem item : catalog.allItems()) {
            assertTrue("Duplicate itemId: " + item.itemId, seenIds.add(item.itemId));
            assertNotNull(item.category);
            assertFalse(item.displayName.isBlank());
            String lowerName = item.displayName.toLowerCase();
            assertFalse("No lootboxes/packs allowed: " + item.displayName,
                    lowerName.contains("lootbox") || lowerName.contains("booster") || lowerName.contains("pack"));
            if (item.starterFree) {
                assertEquals(0, item.shardPrice);
            } else {
                assertTrue("Direct price must be > 0 for " + item.itemId, item.shardPrice > 0);
            }
        }
    }

    @Test
    public void catalogAndItemValidationRejectsUnsafeIdsZeroPaidPriceAndDuplicates() {
        assertThrows(IllegalArgumentException.class, () -> new CosmeticItem(
                "BAD ID!", CosmeticCategory.THEME, "Bad", "", "NEUTRAL", 100, false, false,
                "", Collections.emptySet(), "x", "", Types.FoilStyle.STANDARD, "", "#FFFFFF"));
        assertThrows(IllegalArgumentException.class, () -> new CosmeticItem(
                "neg_price", CosmeticCategory.THEME, "Neg", "", "NEUTRAL", -5, false, false,
                "", Collections.emptySet(), "x", "", Types.FoilStyle.STANDARD, "", "#FFFFFF"));
        assertThrows(IllegalArgumentException.class, () -> new CosmeticItem(
                "free_with_price", CosmeticCategory.THEME, "Free", "", "NEUTRAL", 50, false, true,
                "", Collections.emptySet(), "x", "", Types.FoilStyle.STANDARD, "", "#FFFFFF"));
        assertThrows(IllegalArgumentException.class, () -> new CosmeticItem(
                "paid_zero", CosmeticCategory.THEME, "PaidZero", "", "NEUTRAL", 0, false, false,
                "", Collections.emptySet(), "x", "", Types.FoilStyle.STANDARD, "", "#FFFFFF"));

        CosmeticItem a = new CosmeticItem(
                "dup_item", CosmeticCategory.EMOTE, "One", "", "AEGIS", 100, false, false,
                "emote:one", Collections.emptySet(), "one", "", Types.FoilStyle.STANDARD, "", "#E6B33D");
        assertThrows(IllegalArgumentException.class, () -> new CosmeticCatalog(Arrays.asList(a, a)));
    }

    // ── 2. Earned In-Game Omen Shards Reward Policy ──────────────────────────

    @Test
    public void currencyRewardPolicyAwardsExpectedShardsAndNeverRewardsTutorialOrSpectator() {
        CurrencyRewardPolicy policy = new CurrencyRewardPolicy();
        assertEquals(CurrencyRewardPolicy.PVP_MATCH_WIN_SHARDS, policy.rewardForMatch(Types.GameType.BO1_CONSTRUCTED, true));
        assertEquals(CurrencyRewardPolicy.PVP_MATCH_LOSS_SHARDS, policy.rewardForMatch(Types.GameType.BO1_CONSTRUCTED, false));
        assertEquals(CurrencyRewardPolicy.PVP_MATCH_WIN_SHARDS, policy.rewardForMatch(Types.GameType.BO3_CONSTRUCTED, true));
        assertEquals(CurrencyRewardPolicy.PVP_MATCH_WIN_SHARDS, policy.rewardForMatch(Types.GameType.P2_DRAFT_GAME, true));
        assertEquals(CurrencyRewardPolicy.AI_MATCH_WIN_SHARDS, policy.rewardForMatch(Types.GameType.AI_BO1_CONSTRUCTED, true));
        assertEquals(CurrencyRewardPolicy.AI_MATCH_LOSS_SHARDS, policy.rewardForMatch(Types.GameType.AI_BO1_CONSTRUCTED, false));
        assertEquals(0, policy.rewardForMatch(Types.GameType.TUTORIAL, true));
        assertEquals(0, policy.rewardForMatch(Types.GameType.AI_VS_AI, true));

        Types.RankUpdateP promoted = Types.RankUpdateP.newBuilder().setPromoted(true).build();
        Types.RankUpdateP notPromoted = Types.RankUpdateP.newBuilder().setPromoted(false).build();
        assertEquals(CurrencyRewardPolicy.RANK_PROMOTION_SHARDS, policy.rewardForRankPromotion(promoted));
        assertEquals(0, policy.rewardForRankPromotion(notPromoted));

        UUID pid = UUID.randomUUID();
        TournamentRunRecord active = TournamentRunRecord.newConstructedRun(
                UUID.randomUUID(), pid, Collections.singletonList("3;base.CinderMilitant"), 1000L);
        assertEquals(0, policy.rewardForTournamentRunCompletion(active));

        TournamentRunRecord trophy = new TournamentRunRecord(
                UUID.randomUUID(), pid, TournamentRunRecord.Format.CONSTRUCTED,
                TournamentRunRecord.Status.COMPLETED_TROPHY, 7, 1,
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                null, 1000L, 2000L, 2000L, 1);
        assertEquals(CurrencyRewardPolicy.TOURNAMENT_TROPHY_SHARDS, policy.rewardForTournamentRunCompletion(trophy));

        TournamentRunRecord eliminated = new TournamentRunRecord(
                UUID.randomUUID(), pid, TournamentRunRecord.Format.DRAFT,
                TournamentRunRecord.Status.ELIMINATED, 4, 3,
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                null, 1000L, 2000L, 2000L, 1);
        assertEquals(4 * CurrencyRewardPolicy.TOURNAMENT_ELIMINATED_PER_WIN_SHARDS,
                policy.rewardForTournamentRunCompletion(eliminated));

        TournamentRunRecord resigned = active.withResigned(2000L);
        assertEquals(0, policy.rewardForTournamentRunCompletion(resigned));
    }

    // ── 3. Atomic Idempotent Purchases & Rejections ──────────────────────────

    @Test
    public void atomicPurchaseDebitsShardsGrantsEntitlementsAndPersistsReceipt() {
        UUID playerId = UUID.randomUUID();
        storeService.awardCurrency(playerId, 1000);

        ServerMessages.PurchaseResult res = storeService.purchase(
                playerId, "art_rig_alt_01", "idem-rig-001", CurrencyPurchaseProvider.PROVIDER_ID, "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED, res.getStatus());
        assertFalse(res.getIdempotentReplay());
        assertEquals(550, res.getCurrencyBalance());
        assertTrue(res.getItem().getOwned());
        assertEquals("art_rig_alt_01", res.getReceipt().getItemId());
        assertEquals("idem-rig-001", res.getReceipt().getIdempotencyKey());
        assertEquals(450, res.getReceipt().getShardsCharged());
        assertEquals(550, res.getReceipt().getBalanceAfter());
        assertEquals(CurrencyPurchaseProvider.PROVIDER_ID, res.getReceipt().getProviderId());
        assertTrue(res.getOwnedItemIdsList().contains("art_rig_alt_01"));

        PlayerProfileRecord loaded = persistence.profiles().findById(playerId).orElseThrow(AssertionError::new);
        assertEquals(550, loaded.cosmeticCurrencyBalance);
        assertTrue(loaded.ownedCosmetics.contains("art_rig_alt_01"));
        assertTrue(loaded.ownedCardVariants.contains("art:base.DirectorateApexRig:alt_01"));
        assertTrue(loaded.ownedCardVariants.contains("sku:sku_art_base_optimalprimo_alt_01"));
        assertEquals(1, loaded.storeTransactions.size());
    }

    @Test
    public void idempotentReplayReturnsOriginalReceiptWithoutDoubleCharging() {
        UUID playerId = UUID.randomUUID();
        storeService.awardCurrency(playerId, 1000);

        ServerMessages.PurchaseResult first = storeService.purchase(
                playerId, "foil_etched_gold", "idem-gold-42", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED, first.getStatus());
        assertEquals(600, first.getCurrencyBalance());

        // Exact retry with the same idempotency key returns the original receipt without charging again.
        ServerMessages.PurchaseResult replay = storeService.purchase(
                playerId, "foil_etched_gold", "idem-gold-42", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENT_REPLAY, replay.getStatus());
        assertTrue(replay.getIdempotentReplay());
        assertEquals(600, replay.getCurrencyBalance());
        assertEquals(first.getReceipt().getTransactionId(), replay.getReceipt().getTransactionId());
        assertEquals(1, persistence.profiles().findById(playerId).get().storeTransactions.size());

        // Reusing the same idempotency key for a DIFFERENT item is strictly rejected.
        ServerMessages.PurchaseResult conflict = storeService.purchase(
                playerId, "foil_void_foil", "idem-gold-42", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENCY_CONFLICT, conflict.getStatus());
        assertFalse(conflict.getIdempotentReplay());
        assertEquals(600, conflict.getCurrencyBalance());
        assertFalse(persistence.profiles().findById(playerId).get().ownedCosmetics.contains("foil_void_foil"));
    }

    @Test
    public void duplicateOwnedInsufficientBalanceUnknownItemInvalidProviderAndStarterFreeRejected() {
        UUID playerId = UUID.randomUUID();
        storeService.awardCurrency(playerId, 500);

        // First purchase succeeds (500 -> 150)
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "theme_gilded_ledger", "key-1", "", "").getStatus());

        // Duplicate purchase with a NEW idempotency key is rejected as ALREADY_OWNED without debit.
        ServerMessages.PurchaseResult dup = storeService.purchase(
                playerId, "theme_gilded_ledger", "key-2", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_ALREADY_OWNED, dup.getStatus());
        assertEquals(150, dup.getCurrencyBalance());

        // Insufficient balance (150 < 400) rejected with zero debit.
        ServerMessages.PurchaseResult poor = storeService.purchase(
                playerId, "art_cataclysm_alt_01", "key-3", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_INSUFFICIENT_BALANCE, poor.getStatus());
        assertEquals(150, poor.getCurrencyBalance());
        assertTrue(poor.getErrorMessage().contains("150 / 400"));

        // Starter-free item rejected as ALREADY_OWNED.
        ServerMessages.PurchaseResult starter = storeService.purchase(
                playerId, "theme_obsidian_amber", "key-4", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_ALREADY_OWNED, starter.getStatus());

        // Unknown item rejected as ITEM_NOT_FOUND.
        ServerMessages.PurchaseResult missing = storeService.purchase(
                playerId, "nonexistent_card_pack", "key-5", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_ITEM_NOT_FOUND, missing.getStatus());

        // Invalid provider rejected.
        ServerMessages.PurchaseResult badProvider = storeService.purchase(
                playerId, "cardback_parallax_cyan", "key-6", "fake_provider", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_INVALID_PROVIDER, badProvider.getStatus());

        // Blank idempotency key rejected.
        ServerMessages.PurchaseResult blankKey = storeService.purchase(
                playerId, "cardback_parallax_cyan", "   ", "", "");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_REJECTED, blankKey.getStatus());
        assertEquals(150, persistence.profiles().findById(playerId).get().cosmeticCurrencyBalance);
    }

    @Test
    public void concurrentPurchasesWithSingleItemBalanceAreAtomicAndNeverDoubleCharge() throws Exception {
        UUID playerId = UUID.randomUUID();
        storeService.awardCurrency(playerId, 200); // Exactly enough for ONE 200-shard purchase.

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<ServerMessages.PurchaseResult>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                final String item = (i % 2 == 0) ? "emote_gilded_salute" : "cardback_ash_ember";
                final String key = "concurrent-" + i;
                tasks.add(() -> storeService.purchase(playerId, item, key, "", ""));
            }
            List<Future<ServerMessages.PurchaseResult>> futures = pool.invokeAll(tasks);
            int succeeded = 0;
            for (Future<ServerMessages.PurchaseResult> f : futures) {
                if (f.get().getStatus() == Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED) {
                    succeeded++;
                }
            }
            assertEquals("Exactly one concurrent 200-shard purchase must succeed", 1, succeeded);
            PlayerProfileRecord after = persistence.profiles().findById(playerId).orElseThrow(AssertionError::new);
            assertEquals(0, after.cosmeticCurrencyBalance);
            assertEquals(1, after.storeTransactions.size());
        } finally {
            pool.shutdownNow();
        }
    }

    // ── 4. Pluggable External Receipt Provider Seam ──────────────────────────

    @Test
    public void offlineTestReceiptProviderVerifiesSignedReceiptsAndRejectsTampering() {
        UUID playerId = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();
        storeService.awardCurrency(playerId, 75);

        String validReceipt = testReceiptProvider.issueReceipt(playerId, "foil_void_foil", "ord-9001");
        ServerMessages.PurchaseResult ok = storeService.purchase(
                playerId, "foil_void_foil", "ext-idem-1", OfflineTestReceiptProvider.PROVIDER_ID, validReceipt);
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED, ok.getStatus());
        assertEquals("External checkout must not debit in-game Shards", 75, ok.getCurrencyBalance());
        assertEquals(0, ok.getReceipt().getShardsCharged());
        assertEquals(OfflineTestReceiptProvider.PROVIDER_ID, ok.getReceipt().getProviderId());
        assertTrue(ok.getOwnedItemIdsList().contains("foil_void_foil"));

        // Replay with same idempotency key succeeds idempotently.
        ServerMessages.PurchaseResult replay = storeService.purchase(
                playerId, "foil_void_foil", "ext-idem-1", OfflineTestReceiptProvider.PROVIDER_ID, validReceipt);
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENT_REPLAY, replay.getStatus());
        assertTrue(replay.getIdempotentReplay());

        // Tampered signature rejected.
        String tampered = validReceipt.substring(0, validReceipt.length() - 2) + "ff";
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                storeService.purchase(playerId, "theme_cinder_foundry", "ext-idem-2",
                        OfflineTestReceiptProvider.PROVIDER_ID, tampered).getStatus());

        // Mismatched item rejected.
        String wrongItemReceipt = testReceiptProvider.issueReceipt(playerId, "emote_void_nod", "ord-9002");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                storeService.purchase(playerId, "theme_cinder_foundry", "ext-idem-3",
                        OfflineTestReceiptProvider.PROVIDER_ID, wrongItemReceipt).getStatus());

        // Receipt signed for another player rejected.
        String otherPlayerReceipt = testReceiptProvider.issueReceipt(otherPlayer, "theme_cinder_foundry", "ord-9003");
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                storeService.purchase(playerId, "theme_cinder_foundry", "ext-idem-4",
                        OfflineTestReceiptProvider.PROVIDER_ID, otherPlayerReceipt).getStatus());

        // Empty receipt rejected.
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                storeService.purchase(playerId, "theme_cinder_foundry", "ext-idem-5",
                        OfflineTestReceiptProvider.PROVIDER_ID, "").getStatus());
    }

    // ── 5. Instant Equip & CardVariantRegistry Entitlement Integration ───────

    @Test
    public void equipCosmeticPersistsAllCategoriesAndRejectsUnownedItems() {
        UUID playerId = UUID.randomUUID();
        storeService.awardCurrency(playerId, 2000);

        // Unowned equip is rejected.
        ServerMessages.EquipCosmeticResponse denied = storeService.equip(playerId, "theme_gilded_ledger", "");
        assertFalse(denied.getSuccess());
        assertTrue(denied.getErrorMessage().contains("do not own"));

        // Purchase & equip Theme, Card Back, Emote, Card Variant, and Foil Style.
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "theme_gilded_ledger", "eq-1", "", "").getStatus());
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "cardback_ash_ember", "eq-2", "", "").getStatus());
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "emote_gilded_salute", "eq-3", "", "").getStatus());
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "art_rig_alt_01", "eq-4", "", "").getStatus());
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "foil_etched_gold", "eq-5", "", "").getStatus());

        ServerMessages.EquipCosmeticResponse eqTheme = storeService.equip(playerId, "theme_gilded_ledger", "");
        assertTrue(eqTheme.getSuccess());
        assertEquals("gilded_ledger", eqTheme.getEquippedThemeId());

        ServerMessages.EquipCosmeticResponse eqBack = storeService.equip(playerId, "cardback_ash_ember", "");
        assertTrue(eqBack.getSuccess());
        assertEquals("ash_ember", eqBack.getEquippedCardBackId());

        ServerMessages.EquipCosmeticResponse eqEmote = storeService.equip(playerId, "emote_gilded_salute", "");
        assertTrue(eqEmote.getSuccess());
        assertEquals("emote_gilded_salute", eqEmote.getEquippedEmoteId());

        ServerMessages.EquipCosmeticResponse eqArt = storeService.equip(playerId, "art_rig_alt_01", "");
        assertTrue(eqArt.getSuccess());
        assertEquals("base.DirectorateApexRig", eqArt.getUpdatedCardVariant().getCardId());
        assertEquals("alt_01", eqArt.getUpdatedCardVariant().getArtVariantId());

        // Equipping foil onto the same card preserves its alt_01 artwork!
        ServerMessages.EquipCosmeticResponse eqFoil = storeService.equip(playerId, "foil_etched_gold", "base.DirectorateApexRig");
        assertTrue(eqFoil.getSuccess());
        assertEquals("alt_01", eqFoil.getUpdatedCardVariant().getArtVariantId());
        assertEquals(Types.FoilStyle.ETCHED_GOLD, eqFoil.getUpdatedCardVariant().getFoilStyle());

        // Catalog reflects all equipped flags cleanly.
        ServerMessages.StoreCatalogResponse cat = storeService.buildCatalogResponse(playerId);
        assertEquals("gilded_ledger", cat.getEquippedThemeId());
        assertEquals("ash_ember", cat.getEquippedCardBackId());
        assertEquals("emote_gilded_salute", cat.getEquippedEmoteId());
        assertTrue(cat.getItemsList().stream().anyMatch(i -> i.getItemId().equals("theme_gilded_ledger") && i.getEquipped()));
        assertTrue(cat.getItemsList().stream().anyMatch(i -> i.getItemId().equals("art_rig_alt_01") && i.getEquipped()));
        assertTrue(cat.getItemsList().stream().anyMatch(i -> i.getItemId().equals("foil_etched_gold") && i.getEquipped()));
    }

    @Test
    public void storeEntitlementPolicyIntegratesWithCardVariantRegistryInStrictAndDefaultModes() {
        UUID playerId = UUID.randomUUID();
        CosmeticCatalog catalog = CosmeticCatalog.defaultCatalog();

        // Strict store-catalog gating blocks unowned purchasable alt arts and foils while allowing STANDARD.
        StoreEntitlementPolicy strict = StoreEntitlementPolicy.strictCatalogGating(catalog);
        CardVariantRegistry.setEntitlementPolicy(strict);

        PlayerProfileRecord emptyProfile = PlayerProfileRecord.newProfile(playerId, "Tester", 1000L);
        assertFalse(strict.isVariantOwned(playerId, emptyProfile, "base.DirectorateApexRig", "alt_01"));
        assertFalse(strict.isFoilOwned(playerId, emptyProfile, "base.DirectorateApexRig", Types.FoilStyle.VOID_FOIL));
        assertTrue(strict.isFoilOwned(playerId, emptyProfile, "base.DirectorateApexRig", Types.FoilStyle.STANDARD));
        assertFalse(CardVariantRegistry.isSelectionOwned(
                "base.DirectorateApexRig", "alt_01", Types.FoilStyle.VOID_FOIL, playerId, emptyProfile.allEntitlementKeys()));

        // After purchasing in the store, both alt_01 and VOID_FOIL unlock seamlessly via CardVariantRegistry!
        storeService.awardCurrency(playerId, 1200);
        storeService.purchase(playerId, "art_rig_alt_01", "ent-1", "", "");
        storeService.purchase(playerId, "foil_void_foil", "ent-2", "", "");
        PlayerProfileRecord ownedProfile = persistence.profiles().findById(playerId).orElseThrow(AssertionError::new);
        assertTrue(strict.isVariantOwned(playerId, ownedProfile, "base.DirectorateApexRig", "alt_01"));
        assertTrue(strict.isFoilOwned(playerId, ownedProfile, "base.DirectorateApexRig", Types.FoilStyle.VOID_FOIL));
        assertTrue(CardVariantRegistry.isSelectionOwned(
                "base.DirectorateApexRig", "alt_01", Types.FoilStyle.VOID_FOIL, playerId, ownedProfile.allEntitlementKeys()));

        // Store-aware default mode preserves backwards compatibility for built-ins while gating store-exclusive custom variants.
        StoreEntitlementPolicy defaultPolicy = StoreEntitlementPolicy.storeAwareDefault(catalog);
        CardVariantRegistry.setEntitlementPolicy(defaultPolicy);
        CardVariantRegistry.registerCustomArtVariant(new CardVariantRegistry.ArtVariantDefinition(
                "base.AlchemicalCataclysm", "store_exclusive_02", "Store Prototype",
                "Alchemical Cataclysm__store_exclusive_02.png", "sku_store_exclusive_02", false));
        assertTrue(CardVariantRegistry.isSelectionOwned(
                "base.AlchemicalCataclysm", "alt_01", Types.FoilStyle.ETCHED_GOLD, playerId, Collections.emptySet()));
        assertFalse(CardVariantRegistry.isSelectionOwned(
                "base.AlchemicalCataclysm", "store_exclusive_02", Types.FoilStyle.STANDARD, playerId, Collections.emptySet()));
        assertTrue(CardVariantRegistry.isSelectionOwned(
                "base.AlchemicalCataclysm", "store_exclusive_02", Types.FoilStyle.STANDARD, playerId,
                Collections.singleton("sku:sku_store_exclusive_02")));
    }

    // ── 6. OMEN-DB-001 InMemory & DynamoDB Persistence Round-Trip ────────────

    @Test
    public void dynamoDbProfileRepositoryRoundTripsStoreFieldsLegacyRowsAndBoundedLedger() {
        Map<String, Map<String, AttributeValue>> table = new ConcurrentHashMap<>();
        DynamoDbClient fakeClient = (DynamoDbClient) Proxy.newProxyInstance(
                DynamoDbClient.class.getClassLoader(),
                new Class<?>[]{DynamoDbClient.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "putItem": {
                            PutItemRequest req = (PutItemRequest) args[0];
                            table.put(req.item().get("playerId").s(), new HashMap<>(req.item()));
                            return PutItemResponse.builder().build();
                        }
                        case "getItem": {
                            GetItemRequest req = (GetItemRequest) args[0];
                            Map<String, AttributeValue> found = table.get(req.key().get("playerId").s());
                            return found == null ? GetItemResponse.builder().build()
                                    : GetItemResponse.builder().item(new HashMap<>(found)).build();
                        }
                        default:
                            throw new UnsupportedOperationException(method.getName());
                    }
                });

        ProfileRepository ddbProfiles = new DynamoDbProfileRepository(fakeClient, "omen_profiles");
        UUID playerId = UUID.randomUUID();

        // Legacy profile without store attributes deserializes cleanly with defaults.
        Map<String, AttributeValue> legacy = new HashMap<>();
        legacy.put("playerId", AttributeValue.fromS(playerId.toString()));
        legacy.put("displayName", AttributeValue.fromS("LegacyCollector"));
        table.put(playerId.toString(), legacy);
        PlayerProfileRecord loadedLegacy = ddbProfiles.findById(playerId).orElseThrow(AssertionError::new);
        assertEquals(0, loadedLegacy.cosmeticCurrencyBalance);
        assertTrue(loadedLegacy.ownedCosmetics.isEmpty());
        assertEquals(PlayerProfileRecord.DEFAULT_THEME_ID, loadedLegacy.equippedThemeId);
        assertEquals(PlayerProfileRecord.DEFAULT_CARD_BACK_ID, loadedLegacy.equippedCardBackId);
        assertEquals(PlayerProfileRecord.DEFAULT_EMOTE_ID, loadedLegacy.equippedEmoteId);
        assertTrue(loadedLegacy.storeTransactions.isEmpty());

        // Credit, purchase, idempotent replay, equip, and reload through DynamoDB.
        ddbProfiles.creditCosmeticCurrency(playerId, 900, 2000L);
        CosmeticPurchaseCommit commit = ddbProfiles.commitCosmeticPurchase(
                playerId, "theme_gilded_ledger", "ddb-key-1", CurrencyPurchaseProvider.PROVIDER_ID,
                350, Collections.singleton("sku_theme_gilded_ledger"), Collections.emptySet(), 2100L);
        assertEquals(CosmeticPurchaseCommit.Outcome.COMMITTED, commit.outcome);
        assertEquals(550, commit.profile.cosmeticCurrencyBalance);

        CosmeticPurchaseCommit replay = ddbProfiles.commitCosmeticPurchase(
                playerId, "theme_gilded_ledger", "ddb-key-1", CurrencyPurchaseProvider.PROVIDER_ID,
                350, Collections.singleton("sku_theme_gilded_ledger"), Collections.emptySet(), 2200L);
        assertEquals(CosmeticPurchaseCommit.Outcome.IDEMPOTENT_REPLAY, replay.outcome);
        assertEquals(commit.transaction.transactionId, replay.transaction.transactionId);

        ddbProfiles.updateEquippedCosmetics(playerId, "gilded_ledger", "ash_ember", "emote_gilded_salute", 2300L);
        PlayerProfileRecord reloaded = ddbProfiles.findById(playerId).orElseThrow(AssertionError::new);
        assertEquals(550, reloaded.cosmeticCurrencyBalance);
        assertTrue(reloaded.ownedCosmetics.contains("theme_gilded_ledger"));
        assertTrue(reloaded.ownedCosmetics.contains("sku_theme_gilded_ledger"));
        assertEquals("gilded_ledger", reloaded.equippedThemeId);
        assertEquals("ash_ember", reloaded.equippedCardBackId);
        assertEquals("emote_gilded_salute", reloaded.equippedEmoteId);
        assertEquals(1, reloaded.storeTransactions.size());
        assertEquals("ddb-key-1", reloaded.storeTransactions.get(0).idempotencyKey);

        // Bounded ledger cap at MAX_PERSISTED_TRANSACTIONS (64)
        List<StoreTransactionRecord> many = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            many.add(new StoreTransactionRecord("tx_" + i, "k_" + i, "item_" + i, "omen_shards", 10, 100, 1000L + i));
        }
        PlayerProfileRecord capped = new PlayerProfileRecord(
                playerId, "Capped", 1000L, 2000L, 0, 0, 0,
                Collections.emptySet(), false, null, null,
                Collections.emptySet(), Collections.emptyMap(),
                100, Collections.emptySet(), "obsidian_amber", "theme_matched", "emote_salute", many);
        assertEquals(StoreTransactionRecord.MAX_PERSISTED_TRANSACTIONS, capped.storeTransactions.size());
    }

    // ── 7. GameServer Integration, Emote Gating & Wire Protobuf Round-Trip ──

    @Test
    public void gameServerStoreHandlersEmoteGatingAndRewardHooksWorkEndToEnd() throws Exception {
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        GameServer server = new GameServer(clock.get(), null, provider);
        try {
            SessionRegistry.IssuedSession issued = server.getSessionRegistry().createGuestSession("Vesper");
            UUID sid = issued.record.sessionId;
            CosmeticStoreService svc = server.getCosmeticStoreService();

            // Starter emotes allowed unconditionally; unowned collector emote gated.
            assertTrue(svc.canUseEmote(sid, EmoteRegistry.EMOTE_SALUTE));
            assertFalse(svc.canUseEmote(sid, "emote_gilded_salute"));
            assertFalse(svc.canUseEmote(sid, "emote_unknown_xyz"));

            // Award match + rank promotion + tournament run Shards via store service hooks.
            assertEquals(50, svc.awardMatchShards(sid, Types.GameType.BO1_CONSTRUCTED, true));
            assertEquals(100, svc.awardRankPromotionShards(sid, Types.RankUpdateP.newBuilder().setPromoted(true).build()));
            TournamentRunRecord trophy = new TournamentRunRecord(
                    UUID.randomUUID(), sid, TournamentRunRecord.Format.CONSTRUCTED,
                    TournamentRunRecord.Status.COMPLETED_TROPHY, 7, 1,
                    Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                    null, 1000L, 2000L, 2000L, 1);
            assertEquals(250, svc.awardTournamentRunCompletionShards(sid, trophy));
            assertEquals(400, provider.profiles().findById(sid).get().cosmeticCurrencyBalance);

            // Catalog + purchase + equip via GameServer profile API.
            ServerMessages.StoreCatalogResponse cat = server.sendStoreCatalog(sid, "Vesper");
            assertEquals(400, cat.getCurrencyBalance());
            assertEquals(27, cat.getItemsCount());

            ClientMessages.PurchaseCosmetic buyReq = ClientMessages.PurchaseCosmetic.newBuilder()
                    .setItemId("emote_gilded_salute")
                    .setIdempotencyKey("srv-buy-1")
                    .setProviderId(CurrencyPurchaseProvider.PROVIDER_ID)
                    .build();
            ServerMessages.PurchaseResult buyRes = server.purchaseCosmetic(sid, "Vesper", buyReq);
            assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED, buyRes.getStatus());
            assertEquals(200, buyRes.getCurrencyBalance());

            // Now the collector emote is authorized for live match use!
            assertTrue(svc.canUseEmote(sid, "emote_gilded_salute"));

            ServerMessages.EquipCosmeticResponse eqRes = server.equipCosmetic(sid, "Vesper",
                    ClientMessages.EquipCosmetic.newBuilder().setItemId("emote_gilded_salute").build());
            assertTrue(eqRes.getSuccess());
            assertEquals("emote_gilded_salute", eqRes.getEquippedEmoteId());

            // Protobuf wire round-trip for ClientMessage & ServerMessage store envelopes.
            ClientMessages.ClientMessage cm = ClientMessages.ClientMessage.newBuilder()
                    .setPurchaseCosmetic(buyReq)
                    .build();
            ClientMessages.ClientMessage decodedCm = ClientMessages.ClientMessage.parseFrom(cm.toByteArray());
            assertEquals(ClientMessages.ClientMessage.PayloadCase.PURCHASECOSMETIC, decodedCm.getPayloadCase());
            assertEquals("emote_gilded_salute", decodedCm.getPurchaseCosmetic().getItemId());
            assertEquals("srv-buy-1", decodedCm.getPurchaseCosmetic().getIdempotencyKey());

            ServerMessages.ServerMessage sm = ServerMessages.ServerMessage.newBuilder()
                    .setStoreCatalogResponse(cat)
                    .build();
            ServerMessages.ServerMessage decodedSm = ServerMessages.ServerMessage.parseFrom(sm.toByteArray());
            assertEquals(ServerMessages.ServerMessage.PayloadCase.STORECATALOGRESPONSE, decodedSm.getPayloadCase());
            assertEquals(27, decodedSm.getStoreCatalogResponse().getItemsCount());
            assertEquals("Omen Shards", decodedSm.getStoreCatalogResponse().getCurrencyName());
        } finally {
            server.shutdown(1000L);
        }
    }

    @Test
    public void guestSessionReceives999999DefaultStartingShardsAndCanBuyAndEquipItems() {
        String prevProp = System.getProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS);
        System.clearProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS);
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        GameServer server = new GameServer(clock.get(), null, provider);
        try {
            SessionRegistry.IssuedSession issued = server.getSessionRegistry().createGuestSession("Archivist");
            UUID sid = issued.record.sessionId;

            PlayerProfileRecord ensured = server.ensureGuestProfile(sid, "Archivist");
            assertNotNull(ensured);
            assertEquals(CosmeticStoreService.DEFAULT_GUEST_STARTING_SHARDS, ensured.cosmeticCurrencyBalance);
            assertEquals(999_999, ensured.cosmeticCurrencyBalance);

            ServerMessages.StoreCatalogResponse cat = server.sendStoreCatalog(sid, "Archivist");
            assertEquals(999_999, cat.getCurrencyBalance());

            ServerMessages.PurchaseResult buyArt = server.purchaseCosmetic(sid, "Archivist",
                    ClientMessages.PurchaseCosmetic.newBuilder()
                            .setItemId("art_rig_alt_01")
                            .setIdempotencyKey("guest-999k-art-1")
                            .setProviderId(CurrencyPurchaseProvider.PROVIDER_ID)
                            .build());
            assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED, buyArt.getStatus());
            assertEquals(999_999 - 450, buyArt.getCurrencyBalance());

            ServerMessages.PurchaseResult buyTheme = server.purchaseCosmetic(sid, "Archivist",
                    ClientMessages.PurchaseCosmetic.newBuilder()
                            .setItemId("theme_gilded_ledger")
                            .setIdempotencyKey("guest-999k-theme-1")
                            .setProviderId(CurrencyPurchaseProvider.PROVIDER_ID)
                            .build());
            assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED, buyTheme.getStatus());
            assertEquals(999_999 - 450 - 350, buyTheme.getCurrencyBalance());

            ServerMessages.EquipCosmeticResponse equipTheme = server.equipCosmetic(sid, "Archivist",
                    ClientMessages.EquipCosmetic.newBuilder()
                            .setItemId("theme_gilded_ledger")
                            .build());
            assertTrue(equipTheme.getSuccess());
            assertEquals("gilded_ledger", equipTheme.getEquippedThemeId());
        } finally {
            server.shutdown(1000L);
            if (prevProp != null) {
                System.setProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS, prevProp);
            } else {
                System.clearProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS);
            }
        }
    }

    @Test
    public void guestStartingShardsHonorsSystemPropertyOverrideAndNonNegativeClamping() {
        assertEquals(999_999, CosmeticStoreService.parseGuestStartingShards(null, null));
        assertEquals(12_345, CosmeticStoreService.parseGuestStartingShards("12345", "500"));
        assertEquals(500, CosmeticStoreService.parseGuestStartingShards(" ", "500"));
        assertEquals(0, CosmeticStoreService.parseGuestStartingShards("-250", null));
        assertEquals(Integer.MAX_VALUE, CosmeticStoreService.parseGuestStartingShards("999999999999", null));
        assertEquals(999_999, CosmeticStoreService.parseGuestStartingShards("not-a-number", null));

        String prevProp = System.getProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS);
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        GameServer server = new GameServer(clock.get(), null, provider);
        try {
            System.setProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS, "2500");
            SessionRegistry.IssuedSession guest1 = server.getSessionRegistry().createGuestSession("CustomBalance");
            PlayerProfileRecord p1 = server.ensureGuestProfile(guest1.record.sessionId, "CustomBalance");
            assertEquals(2500, p1.cosmeticCurrencyBalance);

            System.setProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS, "-99");
            SessionRegistry.IssuedSession guest2 = server.getSessionRegistry().createGuestSession("ZeroClamped");
            PlayerProfileRecord p2 = server.ensureGuestProfile(guest2.record.sessionId, "ZeroClamped");
            assertEquals(0, p2.cosmeticCurrencyBalance);
        } finally {
            server.shutdown(1000L);
            if (prevProp != null) {
                System.setProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS, prevProp);
            } else {
                System.clearProperty(CosmeticStoreService.PROP_GUEST_STARTING_SHARDS);
            }
        }
    }

    @Test
    public void textlessAndParallaxStoreItemsPurchaseEquipAndStrictEntitlementGating() {
        UUID playerId = UUID.randomUUID();
        CosmeticCatalog catalog = CosmeticCatalog.defaultCatalog();

        CosmeticItem textlessItem = catalog.findById("frame_textless").orElseThrow(AssertionError::new);
        CosmeticItem parallaxItem = catalog.findById("parallax_depth").orElseThrow(AssertionError::new);
        assertEquals(CosmeticCategory.CARD_FRAME, textlessItem.category);
        assertTrue(textlessItem.textless);
        assertFalse(textlessItem.parallaxEnabled);
        assertEquals(CosmeticCategory.PARALLAX, parallaxItem.category);
        assertFalse(parallaxItem.textless);
        assertTrue(parallaxItem.parallaxEnabled);

        StoreEntitlementPolicy strict = StoreEntitlementPolicy.strictCatalogGating(catalog);
        CardVariantRegistry.setEntitlementPolicy(strict);

        PlayerProfileRecord emptyProfile = PlayerProfileRecord.newProfile(playerId, "Collector", 1000L);
        assertFalse(strict.isTextlessOwned(playerId, emptyProfile, "base.DirectorateApexRig"));
        assertFalse(strict.isParallaxOwned(playerId, emptyProfile, "base.DirectorateApexRig"));
        assertFalse(CardVariantRegistry.isSelectionOwned(
                "base.DirectorateApexRig", "", Types.FoilStyle.STANDARD, true, true,
                playerId, emptyProfile.allEntitlementKeys()));

        // Purchase alt art, foil, textless, and parallax, then stack-equip all 4 onto Directorate Apex Rig.
        storeService.awardCurrency(playerId, 2000);
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "art_rig_alt_01", "tp-1", "", "").getStatus());
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "foil_etched_gold", "tp-2", "", "").getStatus());
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "frame_textless", "tp-3", "", "").getStatus());
        assertEquals(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED,
                storeService.purchase(playerId, "parallax_depth", "tp-4", "", "").getStatus());

        PlayerProfileRecord owned = persistence.profiles().findById(playerId).orElseThrow(AssertionError::new);
        assertTrue(strict.isTextlessOwned(playerId, owned, "base.DirectorateApexRig"));
        assertTrue(strict.isParallaxOwned(playerId, owned, "base.DirectorateApexRig"));
        assertTrue(CardVariantRegistry.isSelectionOwned(
                "base.DirectorateApexRig", "alt_01", Types.FoilStyle.ETCHED_GOLD, true, true,
                playerId, owned.allEntitlementKeys()));

        assertTrue(storeService.equip(playerId, "art_rig_alt_01", "").getSuccess());
        assertTrue(storeService.equip(playerId, "foil_etched_gold", "base.DirectorateApexRig").getSuccess());
        ServerMessages.EquipCosmeticResponse eqTextless =
                storeService.equip(playerId, "frame_textless", "base.DirectorateApexRig");
        assertTrue(eqTextless.getSuccess());
        assertEquals("alt_01", eqTextless.getUpdatedCardVariant().getArtVariantId());
        assertEquals(Types.FoilStyle.ETCHED_GOLD, eqTextless.getUpdatedCardVariant().getFoilStyle());
        assertTrue(eqTextless.getUpdatedCardVariant().getTextless());
        assertFalse(eqTextless.getUpdatedCardVariant().getParallaxEnabled());

        ServerMessages.EquipCosmeticResponse eqParallax =
                storeService.equip(playerId, "parallax_depth", "base.DirectorateApexRig");
        assertTrue(eqParallax.getSuccess());
        assertEquals("alt_01", eqParallax.getUpdatedCardVariant().getArtVariantId());
        assertEquals(Types.FoilStyle.ETCHED_GOLD, eqParallax.getUpdatedCardVariant().getFoilStyle());
        assertTrue(eqParallax.getUpdatedCardVariant().getTextless());
        assertTrue(eqParallax.getUpdatedCardVariant().getParallaxEnabled());

        ServerMessages.StoreCatalogResponse cat = storeService.buildCatalogResponse(playerId);
        assertTrue(cat.getItemsList().stream().anyMatch(i -> i.getItemId().equals("frame_textless") && i.getOwned() && i.getEquipped() && i.getTextless()));
        assertTrue(cat.getItemsList().stream().anyMatch(i -> i.getItemId().equals("parallax_depth") && i.getOwned() && i.getEquipped() && i.getParallaxEnabled()));
    }
}
