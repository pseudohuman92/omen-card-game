package com.visitor.store;

import com.visitor.card.CardVariantRegistry;
import com.visitor.game.EmoteRegistry;
import com.visitor.persistence.CosmeticPurchaseCommit;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.ProfileRepository;
import com.visitor.persistence.StoreTransactionRecord;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Authoritative server-side cosmetics store coordinator ({@code OMEN-STORE-001} / {@code STORE-1A}).
 *
 * <p>Enforces:
 * <ul>
 *   <li>Strictly cosmetics-only catalog with direct server-authoritative pricing (zero client price trust).</li>
 *   <li>Atomic per-player purchase execution with idempotency-key deduplication.</li>
 *   <li>Pluggable {@link PurchaseProvider} seam (Omen Shards default + offline/external receipt providers).</li>
 *   <li>Clean integration with {@link ProfileRepository}, {@link CardVariantRegistry}, and {@link EmoteRegistry}.</li>
 * </ul>
 */
public final class CosmeticStoreService {
    public static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;
    public static final int DEFAULT_GUEST_STARTING_SHARDS = 999_999;
    public static final String ENV_GUEST_STARTING_SHARDS = "OMEN_GUEST_STARTING_SHARDS";
    public static final String PROP_GUEST_STARTING_SHARDS = "omen.guestStartingShards";

    /**
     * Resolves starting Omen Shards granted to newly created guest profiles.
     * Precedence: {@code -Domen.guestStartingShards=...} > {@code OMEN_GUEST_STARTING_SHARDS} env > {@code 999_999},
     * clamped to {@code [0, Integer.MAX_VALUE]}.
     */
    public static int resolveGuestStartingShards() {
        return parseGuestStartingShards(
                System.getProperty(PROP_GUEST_STARTING_SHARDS),
                System.getenv(ENV_GUEST_STARTING_SHARDS));
    }

    static int parseGuestStartingShards(String propertyValue, String envValue) {
        String raw = (propertyValue != null && !propertyValue.isBlank()) ? propertyValue.trim()
                : (envValue != null && !envValue.isBlank() ? envValue.trim() : null);
        if (raw == null) {
            return DEFAULT_GUEST_STARTING_SHARDS;
        }
        try {
            long parsed = Long.parseLong(raw);
            if (parsed < 0L) {
                return 0;
            }
            return parsed > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) parsed;
        } catch (NumberFormatException ignored) {
            return DEFAULT_GUEST_STARTING_SHARDS;
        }
    }

    private final CosmeticCatalog catalog;
    private final ProfileRepository profileRepository;
    private final Map<String, PurchaseProvider> providers;
    private final CurrencyRewardPolicy rewardPolicy;
    private final LongSupplier clockMillis;

    public CosmeticStoreService(ProfileRepository profileRepository, LongSupplier clockMillis) {
        this(CosmeticCatalog.defaultCatalog(),
                profileRepository,
                defaultProviders(),
                new CurrencyRewardPolicy(),
                clockMillis);
    }

    public CosmeticStoreService(CosmeticCatalog catalog,
                                ProfileRepository profileRepository,
                                List<PurchaseProvider> providerList,
                                CurrencyRewardPolicy rewardPolicy,
                                LongSupplier clockMillis) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.profileRepository = Objects.requireNonNull(profileRepository, "profileRepository");
        this.rewardPolicy = rewardPolicy == null ? new CurrencyRewardPolicy() : rewardPolicy;
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        Map<String, PurchaseProvider> map = new LinkedHashMap<>();
        if (providerList != null) {
            for (PurchaseProvider provider : providerList) {
                if (provider != null && provider.providerId() != null && !provider.providerId().isBlank()) {
                    map.put(provider.providerId().trim(), provider);
                }
            }
        }
        if (map.isEmpty()) {
            map.put(CurrencyPurchaseProvider.PROVIDER_ID, new CurrencyPurchaseProvider());
        }
        this.providers = Collections.unmodifiableMap(map);
    }

    public static List<PurchaseProvider> defaultProviders() {
        List<PurchaseProvider> list = new ArrayList<>(2);
        list.add(new CurrencyPurchaseProvider());
        list.add(new OfflineTestReceiptProvider());
        return list;
    }

    public CosmeticCatalog getCatalog() {
        return catalog;
    }

    public CurrencyRewardPolicy getRewardPolicy() {
        return rewardPolicy;
    }

    public Optional<PurchaseProvider> getProvider(String providerId) {
        if (providerId == null || providerId.isBlank()) {
            return Optional.ofNullable(providers.get(CurrencyPurchaseProvider.PROVIDER_ID));
        }
        return Optional.ofNullable(providers.get(providerId.trim()));
    }

    public boolean isItemOwned(PlayerProfileRecord profile, CosmeticItem item) {
        if (item == null) {
            return false;
        }
        if (item.starterFree) {
            return true;
        }
        if (profile == null) {
            return false;
        }
        if (profile.ownedCosmetics.contains(item.itemId)) {
            return true;
        }
        if (!item.entitlementKey.isEmpty()
                && (profile.ownedCosmetics.contains(item.entitlementKey)
                || profile.ownedCardVariants.contains(item.entitlementKey))) {
            return true;
        }
        for (String key : item.cardVariantOwnershipKeys) {
            if (profile.ownedCardVariants.contains(key) || profile.ownedCosmetics.contains(key)) {
                return true;
            }
        }
        return false;
    }

    public boolean isItemEquipped(PlayerProfileRecord profile, CosmeticItem item) {
        if (profile == null || item == null) {
            return false;
        }
        switch (item.category) {
            case THEME:
                return item.targetId.equals(profile.equippedThemeId);
            case CARD_BACK:
                return item.targetId.equals(profile.equippedCardBackId);
            case EMOTE:
                return item.targetId.equals(profile.equippedEmoteId);
            case CARD_VARIANT: {
                String canonicalCard = CardVariantRegistry.resolveCanonicalId(item.targetId);
                String encoded = profile.selectedCardVariants.get(canonicalCard);
                if (encoded == null || encoded.isBlank()) {
                    return false;
                }
                CardVariantRegistry.CardVariantSpec spec = CardVariantRegistry.CardVariantSpec.decodeStorageValue(encoded);
                return item.variantId.equals(spec.artVariantId);
            }
            case FOIL_STYLE: {
                for (String encoded : profile.selectedCardVariants.values()) {
                    CardVariantRegistry.CardVariantSpec spec = CardVariantRegistry.CardVariantSpec.decodeStorageValue(encoded);
                    if (spec.foilStyle == item.foilStyle) {
                        return true;
                    }
                }
                return false;
            }
            case CARD_FRAME: {
                for (String encoded : profile.selectedCardVariants.values()) {
                    CardVariantRegistry.CardVariantSpec spec = CardVariantRegistry.CardVariantSpec.decodeStorageValue(encoded);
                    if (spec.textless == item.textless && item.textless) {
                        return true;
                    }
                }
                return false;
            }
            case PARALLAX: {
                for (String encoded : profile.selectedCardVariants.values()) {
                    CardVariantRegistry.CardVariantSpec spec = CardVariantRegistry.CardVariantSpec.decodeStorageValue(encoded);
                    if (spec.parallaxEnabled == item.parallaxEnabled && item.parallaxEnabled) {
                        return true;
                    }
                }
                return false;
            }
            default:
                return false;
        }
    }

    public List<String> computeOwnedItemIds(PlayerProfileRecord profile) {
        List<String> owned = new ArrayList<>();
        for (CosmeticItem item : catalog.allItems()) {
            if (isItemOwned(profile, item)) {
                owned.add(item.itemId);
            }
        }
        return Collections.unmodifiableList(owned);
    }

    public ServerMessages.StoreCatalogResponse buildCatalogResponse(UUID playerId) {
        PlayerProfileRecord profile = loadOrDefaultProfile(playerId);
        ServerMessages.StoreCatalogResponse.Builder resp = ServerMessages.StoreCatalogResponse.newBuilder()
                .setCurrencyName(CosmeticCatalog.CURRENCY_NAME)
                .setCurrencyBalance(profile.cosmeticCurrencyBalance)
                .setEquippedThemeId(profile.equippedThemeId)
                .setEquippedCardBackId(profile.equippedCardBackId)
                .setEquippedEmoteId(profile.equippedEmoteId);
        List<String> ownedIds = new ArrayList<>();
        for (CosmeticItem item : catalog.allItems()) {
            boolean owned = isItemOwned(profile, item);
            boolean equipped = owned && isItemEquipped(profile, item);
            if (owned) {
                ownedIds.add(item.itemId);
            }
            resp.addItems(item.toProto(owned, equipped));
        }
        resp.addAllOwnedItemIds(ownedIds);
        for (StoreTransactionRecord tx : profile.storeTransactions) {
            resp.addRecentReceipts(tx.toProto());
        }
        return resp.build();
    }

    /**
     * Executes an atomic, idempotent cosmetic purchase using server-authoritative pricing.
     */
    public ServerMessages.PurchaseResult purchase(UUID playerId,
                                                  String rawItemId,
                                                  String rawIdempotencyKey,
                                                  String rawProviderId,
                                                  String externalReceipt) {
        if (playerId == null) {
            return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_REJECTED,
                    "Authenticated session is required.", null, null, 0, Collections.emptyList(), false);
        }
        PlayerProfileRecord currentProfile = loadOrDefaultProfile(playerId);
        String itemId = rawItemId == null ? "" : rawItemId.trim();
        String idempotencyKey = rawIdempotencyKey == null ? "" : rawIdempotencyKey.trim();
        if (itemId.isEmpty() || idempotencyKey.isEmpty() || idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_REJECTED,
                    "itemId and a valid idempotencyKey are required.",
                    null, null, currentProfile.cosmeticCurrencyBalance, computeOwnedItemIds(currentProfile), false);
        }

        Optional<CosmeticItem> itemOpt = catalog.findById(itemId);
        if (!itemOpt.isPresent()) {
            return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_ITEM_NOT_FOUND,
                    "Cosmetic item not found in catalog.",
                    null, null, currentProfile.cosmeticCurrencyBalance, computeOwnedItemIds(currentProfile), false);
        }
        CosmeticItem item = itemOpt.get();

        // Fast-path idempotency check before invoking external checkout verifiers.
        Optional<StoreTransactionRecord> existingTxOpt = currentProfile.findTransactionByIdempotencyKey(idempotencyKey);
        if (existingTxOpt.isPresent()) {
            StoreTransactionRecord existingTx = existingTxOpt.get();
            if (item.itemId.equals(existingTx.itemId)) {
                return ServerMessages.PurchaseResult.newBuilder()
                        .setStatus(Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENT_REPLAY)
                        .setItem(item.toProto(true, isItemEquipped(currentProfile, item)))
                        .setReceipt(existingTx.toProto())
                        .setCurrencyBalance(currentProfile.cosmeticCurrencyBalance)
                        .addAllOwnedItemIds(computeOwnedItemIds(currentProfile))
                        .setIdempotentReplay(true)
                        .build();
            }
            return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENCY_CONFLICT,
                    "Idempotency key was already used for a different cosmetic item.",
                    item.toProto(isItemOwned(currentProfile, item), isItemEquipped(currentProfile, item)),
                    existingTx.toProto(),
                    currentProfile.cosmeticCurrencyBalance,
                    computeOwnedItemIds(currentProfile),
                    false);
        }

        if (isItemOwned(currentProfile, item)) {
            return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_ALREADY_OWNED,
                    "Cosmetic item is already owned.",
                    item.toProto(true, isItemEquipped(currentProfile, item)),
                    null,
                    currentProfile.cosmeticCurrencyBalance,
                    computeOwnedItemIds(currentProfile),
                    false);
        }

        String effectiveProviderId = (rawProviderId == null || rawProviderId.isBlank())
                ? CurrencyPurchaseProvider.PROVIDER_ID
                : rawProviderId.trim();
        PurchaseProvider provider = providers.get(effectiveProviderId);
        if (provider == null) {
            return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_INVALID_PROVIDER,
                    "Unsupported purchase provider: " + effectiveProviderId,
                    item.toProto(false, false),
                    null,
                    currentProfile.cosmeticCurrencyBalance,
                    computeOwnedItemIds(currentProfile),
                    false);
        }

        PurchaseProvider.PurchaseContext context = new PurchaseProvider.PurchaseContext(
                playerId, item, idempotencyKey, externalReceipt, currentProfile);
        PurchaseProvider.AuthorizationResult auth = provider.authorize(context);
        if (!auth.approved) {
            return rejectedResult(auth.failureStatus,
                    auth.errorMessage,
                    item.toProto(false, false),
                    null,
                    currentProfile.cosmeticCurrencyBalance,
                    computeOwnedItemIds(currentProfile),
                    false);
        }

        int authoritativeDebit = provider.debitsInGameCurrency() ? item.shardPrice : 0;
        long now = clockMillis.getAsLong();
        CosmeticPurchaseCommit commit = profileRepository.commitCosmeticPurchase(
                playerId,
                item.itemId,
                idempotencyKey,
                provider.providerId(),
                authoritativeDebit,
                item.grantedCosmeticKeys(),
                item.cardVariantOwnershipKeys,
                now);

        PlayerProfileRecord finalProfile = commit.profile;
        switch (commit.outcome) {
            case COMMITTED:
                return ServerMessages.PurchaseResult.newBuilder()
                        .setStatus(Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED)
                        .setItem(item.toProto(true, isItemEquipped(finalProfile, item)))
                        .setReceipt(commit.transaction.toProto())
                        .setCurrencyBalance(finalProfile.cosmeticCurrencyBalance)
                        .addAllOwnedItemIds(computeOwnedItemIds(finalProfile))
                        .setIdempotentReplay(false)
                        .build();
            case IDEMPOTENT_REPLAY:
                return ServerMessages.PurchaseResult.newBuilder()
                        .setStatus(Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENT_REPLAY)
                        .setItem(item.toProto(true, isItemEquipped(finalProfile, item)))
                        .setReceipt(commit.transaction.toProto())
                        .setCurrencyBalance(finalProfile.cosmeticCurrencyBalance)
                        .addAllOwnedItemIds(computeOwnedItemIds(finalProfile))
                        .setIdempotentReplay(true)
                        .build();
            case IDEMPOTENCY_CONFLICT:
                return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENCY_CONFLICT,
                        "Idempotency key was already used for a different cosmetic item.",
                        item.toProto(isItemOwned(finalProfile, item), isItemEquipped(finalProfile, item)),
                        commit.transaction != null ? commit.transaction.toProto() : null,
                        finalProfile.cosmeticCurrencyBalance,
                        computeOwnedItemIds(finalProfile),
                        false);
            case ALREADY_OWNED:
                return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_ALREADY_OWNED,
                        "Cosmetic item is already owned.",
                        item.toProto(true, isItemEquipped(finalProfile, item)),
                        null,
                        finalProfile.cosmeticCurrencyBalance,
                        computeOwnedItemIds(finalProfile),
                        false);
            case INSUFFICIENT_BALANCE:
                return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_INSUFFICIENT_BALANCE,
                        "Insufficient " + CosmeticCatalog.CURRENCY_NAME + " ("
                                + finalProfile.cosmeticCurrencyBalance + " / " + authoritativeDebit + ").",
                        item.toProto(false, false),
                        null,
                        finalProfile.cosmeticCurrencyBalance,
                        computeOwnedItemIds(finalProfile),
                        false);
            default:
                return rejectedResult(Types.PurchaseStatusP.PURCHASE_STATUS_REJECTED,
                        "Purchase could not be completed.",
                        item.toProto(false, false),
                        null,
                        finalProfile.cosmeticCurrencyBalance,
                        computeOwnedItemIds(finalProfile),
                        false);
        }
    }

    /** Equips an owned cosmetic item immediately and persists the selection to {@link ProfileRepository}. */
    public ServerMessages.EquipCosmeticResponse equip(UUID playerId, String rawItemId, String rawTargetCardId) {
        if (playerId == null) {
            return ServerMessages.EquipCosmeticResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Authenticated session is required.")
                    .build();
        }
        String itemId = rawItemId == null ? "" : rawItemId.trim();
        Optional<CosmeticItem> itemOpt = catalog.findById(itemId);
        if (!itemOpt.isPresent()) {
            return ServerMessages.EquipCosmeticResponse.newBuilder()
                    .setSuccess(false)
                    .setItemId(itemId)
                    .setErrorMessage("Cosmetic item not found.")
                    .build();
        }
        CosmeticItem item = itemOpt.get();
        PlayerProfileRecord profile = loadOrDefaultProfile(playerId);
        if (!isItemOwned(profile, item)) {
            return ServerMessages.EquipCosmeticResponse.newBuilder()
                    .setSuccess(false)
                    .setItemId(item.itemId)
                    .setCategory(item.category.toProto())
                    .setEquippedThemeId(profile.equippedThemeId)
                    .setEquippedCardBackId(profile.equippedCardBackId)
                    .setEquippedEmoteId(profile.equippedEmoteId)
                    .setErrorMessage("You do not own this cosmetic item.")
                    .build();
        }

        long now = clockMillis.getAsLong();
        ServerMessages.EquipCosmeticResponse.Builder resp = ServerMessages.EquipCosmeticResponse.newBuilder()
                .setSuccess(true)
                .setItemId(item.itemId)
                .setCategory(item.category.toProto());

        switch (item.category) {
            case THEME: {
                PlayerProfileRecord updated = profileRepository.updateEquippedCosmetics(
                        playerId, item.targetId, null, null, now);
                resp.setEquippedThemeId(updated.equippedThemeId)
                        .setEquippedCardBackId(updated.equippedCardBackId)
                        .setEquippedEmoteId(updated.equippedEmoteId);
                break;
            }
            case CARD_BACK: {
                PlayerProfileRecord updated = profileRepository.updateEquippedCosmetics(
                        playerId, null, item.targetId, null, now);
                resp.setEquippedThemeId(updated.equippedThemeId)
                        .setEquippedCardBackId(updated.equippedCardBackId)
                        .setEquippedEmoteId(updated.equippedEmoteId);
                break;
            }
            case EMOTE: {
                PlayerProfileRecord updated = profileRepository.updateEquippedCosmetics(
                        playerId, null, null, item.targetId, now);
                resp.setEquippedThemeId(updated.equippedThemeId)
                        .setEquippedCardBackId(updated.equippedCardBackId)
                        .setEquippedEmoteId(updated.equippedEmoteId);
                break;
            }
            case CARD_VARIANT: {
                String canonicalCard = CardVariantRegistry.resolveCanonicalId(item.targetId);
                String existingEncoded = profile.selectedCardVariants.get(canonicalCard);
                CardVariantRegistry.CardVariantSpec existing =
                        CardVariantRegistry.CardVariantSpec.decodeStorageValue(existingEncoded);
                CardVariantRegistry.CardVariantSpec next =
                        new CardVariantRegistry.CardVariantSpec(
                                item.variantId, existing.foilStyle, existing.textless, existing.parallaxEnabled);
                profileRepository.updateCardVariantPreference(playerId, canonicalCard, next.encodeStorageValue(), now);
                resp.setEquippedThemeId(profile.equippedThemeId)
                        .setEquippedCardBackId(profile.equippedCardBackId)
                        .setEquippedEmoteId(profile.equippedEmoteId)
                        .setUpdatedCardVariant(next.toPreferenceProto(canonicalCard));
                break;
            }
            case FOIL_STYLE: {
                String targetCard = (rawTargetCardId == null || rawTargetCardId.isBlank())
                        ? item.targetId
                        : rawTargetCardId.trim();
                String canonicalCard = CardVariantRegistry.resolveCanonicalId(targetCard);
                if (canonicalCard.isBlank() || !canonicalCard.contains(".")) {
                    return ServerMessages.EquipCosmeticResponse.newBuilder()
                            .setSuccess(false)
                            .setItemId(item.itemId)
                            .setCategory(item.category.toProto())
                            .setErrorMessage("Invalid target card for foil finish.")
                            .build();
                }
                String existingEncoded = profile.selectedCardVariants.get(canonicalCard);
                CardVariantRegistry.CardVariantSpec existing =
                        CardVariantRegistry.CardVariantSpec.decodeStorageValue(existingEncoded);
                CardVariantRegistry.CardVariantSpec next =
                        new CardVariantRegistry.CardVariantSpec(
                                existing.artVariantId, item.foilStyle, existing.textless, existing.parallaxEnabled);
                profileRepository.updateCardVariantPreference(playerId, canonicalCard, next.encodeStorageValue(), now);
                resp.setEquippedThemeId(profile.equippedThemeId)
                        .setEquippedCardBackId(profile.equippedCardBackId)
                        .setEquippedEmoteId(profile.equippedEmoteId)
                        .setUpdatedCardVariant(next.toPreferenceProto(canonicalCard));
                break;
            }
            case CARD_FRAME: {
                String targetCard = (rawTargetCardId == null || rawTargetCardId.isBlank())
                        ? item.targetId
                        : rawTargetCardId.trim();
                String canonicalCard = CardVariantRegistry.resolveCanonicalId(targetCard);
                if (canonicalCard.isBlank() || !canonicalCard.contains(".")) {
                    return ServerMessages.EquipCosmeticResponse.newBuilder()
                            .setSuccess(false)
                            .setItemId(item.itemId)
                            .setCategory(item.category.toProto())
                            .setErrorMessage("Invalid target card for textless frame.")
                            .build();
                }
                String existingEncoded = profile.selectedCardVariants.get(canonicalCard);
                CardVariantRegistry.CardVariantSpec existing =
                        CardVariantRegistry.CardVariantSpec.decodeStorageValue(existingEncoded);
                CardVariantRegistry.CardVariantSpec next =
                        new CardVariantRegistry.CardVariantSpec(
                                existing.artVariantId, existing.foilStyle, item.textless, existing.parallaxEnabled);
                profileRepository.updateCardVariantPreference(playerId, canonicalCard, next.encodeStorageValue(), now);
                resp.setEquippedThemeId(profile.equippedThemeId)
                        .setEquippedCardBackId(profile.equippedCardBackId)
                        .setEquippedEmoteId(profile.equippedEmoteId)
                        .setUpdatedCardVariant(next.toPreferenceProto(canonicalCard));
                break;
            }
            case PARALLAX: {
                String targetCard = (rawTargetCardId == null || rawTargetCardId.isBlank())
                        ? item.targetId
                        : rawTargetCardId.trim();
                String canonicalCard = CardVariantRegistry.resolveCanonicalId(targetCard);
                if (canonicalCard.isBlank() || !canonicalCard.contains(".")) {
                    return ServerMessages.EquipCosmeticResponse.newBuilder()
                            .setSuccess(false)
                            .setItemId(item.itemId)
                            .setCategory(item.category.toProto())
                            .setErrorMessage("Invalid target card for 3D parallax upgrade.")
                            .build();
                }
                String existingEncoded = profile.selectedCardVariants.get(canonicalCard);
                CardVariantRegistry.CardVariantSpec existing =
                        CardVariantRegistry.CardVariantSpec.decodeStorageValue(existingEncoded);
                CardVariantRegistry.CardVariantSpec next =
                        new CardVariantRegistry.CardVariantSpec(
                                existing.artVariantId, existing.foilStyle, existing.textless, item.parallaxEnabled);
                profileRepository.updateCardVariantPreference(playerId, canonicalCard, next.encodeStorageValue(), now);
                resp.setEquippedThemeId(profile.equippedThemeId)
                        .setEquippedCardBackId(profile.equippedCardBackId)
                        .setEquippedEmoteId(profile.equippedEmoteId)
                        .setUpdatedCardVariant(next.toPreferenceProto(canonicalCard));
                break;
            }
            default:
                break;
        }
        return resp.build();
    }

    /** Awards earned Omen Shards directly (e.g., match/run/rank rewards or verified grants). */
    public int awardCurrency(UUID playerId, int amount) {
        if (playerId == null || amount <= 0) {
            return 0;
        }
        profileRepository.creditCosmeticCurrency(playerId, amount, clockMillis.getAsLong());
        return amount;
    }

    public int awardMatchShards(UUID playerId, Types.GameType gameType, boolean won) {
        int reward = rewardPolicy.rewardForMatch(gameType, won);
        return awardCurrency(playerId, reward);
    }

    public int awardRankPromotionShards(UUID playerId, Types.RankUpdateP rankUpdate) {
        int reward = rewardPolicy.rewardForRankPromotion(rankUpdate);
        return awardCurrency(playerId, reward);
    }

    public int awardTournamentRunCompletionShards(UUID playerId, TournamentRunRecord completedRun) {
        int reward = rewardPolicy.rewardForTournamentRunCompletion(completedRun);
        return awardCurrency(playerId, reward);
    }

    /** Authoritative check for live-match emote relay covering both starter and store collector emotes. */
    public boolean canUseEmote(UUID playerId, String emoteId) {
        if (!EmoteRegistry.isValidFormat(emoteId)) {
            return false;
        }
        if (EmoteRegistry.canUse(emoteId, null)) {
            return true;
        }
        Optional<CosmeticItem> storeEmote = catalog.findEmoteByTargetId(emoteId);
        if (!storeEmote.isPresent()) {
            return false;
        }
        CosmeticItem item = storeEmote.get();
        if (item.starterFree) {
            return true;
        }
        if (playerId == null) {
            return false;
        }
        PlayerProfileRecord profile = profileRepository.findById(playerId).orElse(null);
        return isItemOwned(profile, item);
    }

    private PlayerProfileRecord loadOrDefaultProfile(UUID playerId) {
        if (playerId == null) {
            return PlayerProfileRecord.newProfile(new UUID(0L, 0L), "", clockMillis.getAsLong());
        }
        return profileRepository.findById(playerId)
                .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", clockMillis.getAsLong()));
    }

    private static ServerMessages.PurchaseResult rejectedResult(Types.PurchaseStatusP status,
                                                                String errorMessage,
                                                                Types.StoreItemP item,
                                                                Types.StorePurchaseReceiptP receipt,
                                                                int balance,
                                                                List<String> ownedItemIds,
                                                                boolean idempotentReplay) {
        ServerMessages.PurchaseResult.Builder b = ServerMessages.PurchaseResult.newBuilder()
                .setStatus(status)
                .setErrorMessage(errorMessage == null ? "" : errorMessage)
                .setCurrencyBalance(Math.max(0, balance))
                .addAllOwnedItemIds(ownedItemIds)
                .setIdempotentReplay(idempotentReplay);
        if (item != null) {
            b.setItem(item);
        }
        if (receipt != null) {
            b.setReceipt(receipt);
        }
        return b.build();
    }
}
