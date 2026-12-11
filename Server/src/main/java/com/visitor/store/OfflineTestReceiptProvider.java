package com.visitor.store;

import com.visitor.protocol.Types;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.UUID;

/**
 * Deterministic offline {@link ReceiptVerificationProvider} default for local verification and tests.
 *
 * <p>Contains zero hardcoded secrets: unless an explicit runtime verification key is injected via
 * constructor (for deterministic offline test fixtures), each provider instance generates a fresh
 * ephemeral 256-bit key in memory.
 *
 * <p>Receipt wire format: {@code v1:<orderId>:<itemId>:<hexHmacSha256>}
 */
public final class OfflineTestReceiptProvider extends ReceiptVerificationProvider {
    public static final String PROVIDER_ID = "offline_test_receipt";
    private static final String RECEIPT_VERSION = "v1";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final byte[] verificationKey;

    /** Creates an instance with a fresh ephemeral 256-bit in-memory verification key. */
    public OfflineTestReceiptProvider() {
        this(randomEphemeralKey());
    }

    /** Creates an instance with a caller-supplied runtime verification key (tests / local harness). */
    public OfflineTestReceiptProvider(byte[] verificationKey) {
        if (verificationKey == null || verificationKey.length < 16) {
            throw new IllegalArgumentException("verificationKey must be at least 16 bytes");
        }
        this.verificationKey = verificationKey.clone();
    }

    private static byte[] randomEphemeralKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return key;
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    /** Signs a deterministic local test receipt bound to {@code playerId}, {@code itemId}, and {@code orderId}. */
    public String issueReceipt(UUID playerId, String itemId, String orderId) {
        if (playerId == null || itemId == null || itemId.isBlank() || orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("playerId, itemId, and orderId are required");
        }
        String cleanOrder = orderId.trim();
        String cleanItem = itemId.trim();
        if (cleanOrder.contains(":") || cleanItem.contains(":")) {
            throw new IllegalArgumentException("orderId and itemId must not contain ':'");
        }
        String sigHex = signHex(playerId, cleanItem, cleanOrder);
        return RECEIPT_VERSION + ":" + cleanOrder + ":" + cleanItem + ":" + sigHex;
    }

    @Override
    protected AuthorizationResult verifyReceipt(PurchaseContext context) {
        String raw = context.externalReceipt;
        String[] parts = raw.split(":", -1);
        if (parts.length != 4 || !RECEIPT_VERSION.equals(parts[0])) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                    "Malformed external receipt format.");
        }
        String orderId = parts[1].trim();
        String receiptItemId = parts[2].trim();
        String providedSig = parts[3].trim();
        if (orderId.isEmpty() || receiptItemId.isEmpty() || providedSig.isEmpty()) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                    "Incomplete external receipt payload.");
        }
        if (!context.item.itemId.equals(receiptItemId)) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                    "External receipt item does not match requested cosmetic.");
        }
        String expectedSig = signHex(context.playerId, receiptItemId, orderId);
        if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                providedSig.getBytes(StandardCharsets.UTF_8))) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                    "External receipt signature verification failed.");
        }
        return AuthorizationResult.approve(0);
    }

    private String signHex(UUID playerId, String itemId, String orderId) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(verificationKey, HMAC_ALGORITHM));
            String payload = RECEIPT_VERSION + "|" + playerId + "|" + itemId + "|" + orderId;
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", ex);
        }
    }
}
