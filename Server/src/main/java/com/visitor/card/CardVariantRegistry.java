package com.visitor.card;

import com.visitor.game.TransformCatalog;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Authoritative cosmetic card variant & foiling registry ({@code OMEN-CARD-VARIANTS-001}).
 *
 * <p>Cosmetic variants never alter canonical card IDs, gameplay rules, or Constructed copy limits.
 * Unknown, malformed, or unowned variant specifications always fall back gracefully to standard
 * presentation without failing deck loading or match startup.
 *
 * <p>Includes a clean {@link EntitlementPolicy} seam for {@code OMEN-STORE-001} cosmetic unlocks.
 */
public final class CardVariantRegistry {

    private static final Pattern SAFE_VARIANT_ID = Pattern.compile("^[a-z0-9][a-z0-9_-]{0,47}$");

    /** Immutable definition of one registered alternate-art variant for a canonical card. */
    public static final class ArtVariantDefinition {
        public final String canonicalCardId;
        public final String artVariantId;
        public final String displayLabel;
        public final String assetFilename;
        public final String unlockSku;
        public final boolean unlockedByDefault;

        public ArtVariantDefinition(String canonicalCardId,
                                    String artVariantId,
                                    String displayLabel,
                                    String assetFilename,
                                    String unlockSku,
                                    boolean unlockedByDefault) {
            this.canonicalCardId = Objects.requireNonNull(canonicalCardId, "canonicalCardId");
            this.artVariantId = Objects.requireNonNull(artVariantId, "artVariantId");
            this.displayLabel = displayLabel == null ? artVariantId : displayLabel;
            this.assetFilename = assetFilename == null ? "" : assetFilename;
            this.unlockSku = unlockSku == null ? "" : unlockSku;
            this.unlockedByDefault = unlockedByDefault;
        }

        public String ownershipKey() {
            return artOwnershipKey(canonicalCardId, artVariantId);
        }

        public Types.CardVariantCatalogEntryP toProto() {
            return Types.CardVariantCatalogEntryP.newBuilder()
                    .setCardId(canonicalCardId)
                    .setArtVariantId(artVariantId)
                    .setLabel(displayLabel)
                    .setUnlockSku(unlockSku)
                    .build();
        }
    }

    /** Immutable metadata for one supported {@link Types.FoilStyle} treatment. */
    public static final class FoilDefinition {
        public final Types.FoilStyle style;
        public final String displayLabel;
        public final String unlockSku;
        public final boolean unlockedByDefault;

        public FoilDefinition(Types.FoilStyle style,
                              String displayLabel,
                              String unlockSku,
                              boolean unlockedByDefault) {
            this.style = Objects.requireNonNull(style, "style");
            this.displayLabel = displayLabel == null ? style.name() : displayLabel;
            this.unlockSku = unlockSku == null ? "" : unlockSku;
            this.unlockedByDefault = unlockedByDefault;
        }
    }

    public static final String TEXTLESS_UNLOCK_SKU = "sku_frame_textless";
    public static final String PARALLAX_UNLOCK_SKU = "sku_parallax_depth";

    /** Immutable normalized cosmetic selection (alternate art + foil + textless + 3D parallax) for a card. */
    public static final class CardVariantSpec {
        public static final CardVariantSpec STANDARD = new CardVariantSpec("", Types.FoilStyle.STANDARD, false, false);

        public final String artVariantId;
        public final Types.FoilStyle foilStyle;
        public final boolean textless;
        public final boolean parallaxEnabled;

        public CardVariantSpec(String artVariantId, Types.FoilStyle foilStyle) {
            this(artVariantId, foilStyle, false, false);
        }

        public CardVariantSpec(String artVariantId,
                               Types.FoilStyle foilStyle,
                               boolean textless,
                               boolean parallaxEnabled) {
            this.artVariantId = artVariantId == null ? "" : artVariantId.trim();
            this.foilStyle = (foilStyle == null || foilStyle == Types.FoilStyle.UNRECOGNIZED)
                    ? Types.FoilStyle.STANDARD : foilStyle;
            this.textless = textless;
            this.parallaxEnabled = parallaxEnabled;
        }

        public boolean isStandard() {
            return artVariantId.isEmpty()
                    && foilStyle == Types.FoilStyle.STANDARD
                    && !textless
                    && !parallaxEnabled;
        }

        /** Compact storage format for {@code PlayerProfileRecord} and {@code SavedDeckRecord}. */
        public String encodeStorageValue() {
            if (isStandard()) {
                return "";
            }
            if (!textless && !parallaxEnabled) {
                return artVariantId + "|" + foilStyle.name();
            }
            StringBuilder sb = new StringBuilder();
            boolean wrote = false;
            if (!artVariantId.isEmpty()) {
                sb.append("art=").append(artVariantId);
                wrote = true;
            }
            if (foilStyle != Types.FoilStyle.STANDARD) {
                if (wrote) sb.append(',');
                sb.append("foil=").append(foilStyle.name());
                wrote = true;
            }
            if (textless) {
                if (wrote) sb.append(',');
                sb.append("textless=1");
                wrote = true;
            }
            if (parallaxEnabled) {
                if (wrote) sb.append(',');
                sb.append("parallax=1");
            }
            return sb.toString();
        }

        public static CardVariantSpec decodeStorageValue(String raw) {
            if (raw == null || raw.isBlank()) {
                return STANDARD;
            }
            String trimmed = raw.trim();
            if (trimmed.contains("=")) {
                return parseInlineSpec(trimmed);
            }
            int sep = trimmed.indexOf('|');
            if (sep < 0) {
                Types.FoilStyle maybeFoil = parseFoilStyleOrNull(trimmed);
                if (maybeFoil != null) {
                    return new CardVariantSpec("", maybeFoil, false, false);
                }
                return new CardVariantSpec(trimmed, Types.FoilStyle.STANDARD, false, false);
            }
            String art = trimmed.substring(0, sep).trim();
            String foilRaw = trimmed.substring(sep + 1).trim();
            return new CardVariantSpec(art, parseFoilStyle(foilRaw), false, false);
        }

        /**
         * Formats a decklist entry while preserving legacy {@code "qty;set.CardId"} format
         * whenever all cosmetic fields are standard.
         */
        public String formatDeckEntry(int count, String canonicalCardId) {
            if (isStandard()) {
                return count + ";" + canonicalCardId;
            }
            StringBuilder sb = new StringBuilder();
            sb.append(count).append(';').append(canonicalCardId).append('|');
            boolean wrote = false;
            if (!artVariantId.isEmpty()) {
                sb.append("art=").append(artVariantId);
                wrote = true;
            }
            if (foilStyle != Types.FoilStyle.STANDARD) {
                if (wrote) sb.append(',');
                sb.append("foil=").append(foilStyle.name());
                wrote = true;
            }
            if (textless) {
                if (wrote) sb.append(',');
                sb.append("textless=1");
                wrote = true;
            }
            if (parallaxEnabled) {
                if (wrote) sb.append(',');
                sb.append("parallax=1");
            }
            return sb.toString();
        }

        public Types.CardVariantPreferenceP toPreferenceProto(String canonicalCardId) {
            return Types.CardVariantPreferenceP.newBuilder()
                    .setCardId(canonicalCardId == null ? "" : canonicalCardId)
                    .setArtVariantId(artVariantId)
                    .setFoilStyle(foilStyle)
                    .setTextless(textless)
                    .setParallaxEnabled(parallaxEnabled)
                    .build();
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CardVariantSpec)) return false;
            CardVariantSpec other = (CardVariantSpec) o;
            return artVariantId.equals(other.artVariantId)
                    && foilStyle == other.foilStyle
                    && textless == other.textless
                    && parallaxEnabled == other.parallaxEnabled;
        }

        @Override
        public int hashCode() {
            return Objects.hash(artVariantId, foilStyle, textless, parallaxEnabled);
        }

        @Override
        public String toString() {
            return isStandard() ? "STANDARD" : encodeStorageValue();
        }
    }

    /** Result of splitting a decklist card token into its raw card identifier and optional cosmetic spec. */
    public static final class ParsedDeckCardToken {
        public final String rawCardName;
        public final CardVariantSpec rawSpec;

        public ParsedDeckCardToken(String rawCardName, CardVariantSpec rawSpec) {
            this.rawCardName = rawCardName == null ? "" : rawCardName;
            this.rawSpec = rawSpec == null ? CardVariantSpec.STANDARD : rawSpec;
        }
    }

    /** Pluggable entitlement seam ready for {@code OMEN-STORE-001} cosmetic unlocks. */
    public interface EntitlementPolicy {
        boolean ownsArtVariant(UUID playerId, Set<String> ownedKeys, ArtVariantDefinition variant);

        boolean ownsFoilStyle(UUID playerId, Set<String> ownedKeys, String canonicalCardId, FoilDefinition foil);

        default boolean ownsTextless(UUID playerId, Set<String> ownedKeys, String canonicalCardId) {
            return true;
        }

        default boolean ownsParallax(UUID playerId, Set<String> ownedKeys, String canonicalCardId) {
            return true;
        }
    }

    public static final EntitlementPolicy DEFAULT_ENTITLEMENT_POLICY = new EntitlementPolicy() {
        @Override
        public boolean ownsArtVariant(UUID playerId, Set<String> ownedKeys, ArtVariantDefinition variant) {
            if (variant == null) return false;
            if (variant.unlockedByDefault) return true;
            if (ownedKeys == null || ownedKeys.isEmpty()) return false;
            return ownedKeys.contains(variant.ownershipKey())
                    || (!variant.unlockSku.isEmpty() && (ownedKeys.contains(variant.unlockSku)
                    || ownedKeys.contains("sku:" + variant.unlockSku)));
        }

        @Override
        public boolean ownsFoilStyle(UUID playerId, Set<String> ownedKeys, String canonicalCardId, FoilDefinition foil) {
            if (foil == null) return false;
            if (foil.style == Types.FoilStyle.STANDARD || foil.unlockedByDefault) return true;
            if (ownedKeys == null || ownedKeys.isEmpty()) return false;
            return ownedKeys.contains(foilOwnershipKey(canonicalCardId, foil.style))
                    || ownedKeys.contains(foilOwnershipKey("*", foil.style))
                    || (!foil.unlockSku.isEmpty() && (ownedKeys.contains(foil.unlockSku)
                    || ownedKeys.contains("sku:" + foil.unlockSku)));
        }

        @Override
        public boolean ownsTextless(UUID playerId, Set<String> ownedKeys, String canonicalCardId) {
            return true;
        }

        @Override
        public boolean ownsParallax(UUID playerId, Set<String> ownedKeys, String canonicalCardId) {
            return true;
        }
    };

    private static final Map<String, Map<String, ArtVariantDefinition>> BUILTIN_ART_VARIANTS;
    private static final Map<String, Map<String, ArtVariantDefinition>> CUSTOM_ART_VARIANTS = new ConcurrentHashMap<>();
    private static final Map<Types.FoilStyle, FoilDefinition> FOIL_DEFINITIONS;
    private static volatile EntitlementPolicy entitlementPolicy = DEFAULT_ENTITLEMENT_POLICY;

    static {
        Map<String, Map<String, ArtVariantDefinition>> art = new LinkedHashMap<>();
        registerBuiltin(art, new ArtVariantDefinition(
                "base.OracleofSingularity", "alt_01",
                "Collector Alt — Singularity Witness",
                "Oracle of Singularity__alt_01.png",
                "sku_art_base_oracleofsingularity_alt_01", true));
        registerBuiltin(art, new ArtVariantDefinition(
                "base.ApexPredator", "alt_01",
                "Collector Alt — Canal Sovereign",
                "Apex Predator__alt_01.png",
                "sku_art_base_apexpredator_alt_01", true));
        registerBuiltin(art, new ArtVariantDefinition(
                "base.ExaltedPactkeeper", "alt_01",
                "Collector Alt — Ninth Ledger Chair",
                "Exalted Pactkeeper__alt_01.png",
                "sku_art_base_pactascendant_alt_01", true));
        registerBuiltin(art, new ArtVariantDefinition(
                "base.AlchemicalCataclysm", "alt_01",
                "Collector Alt — Overloaded Core",
                "Alchemical Cataclysm__alt_01.png",
                "sku_art_base_nuclearblast_alt_01", true));
        registerBuiltin(art, new ArtVariantDefinition(
                "base.DirectorateApexRig", "alt_01",
                "Collector Alt — Bastion Sovereign",
                "Directorate Apex Rig__alt_01.png",
                "sku_art_base_optimalprimo_alt_01", true));
        Map<String, Map<String, ArtVariantDefinition>> frozenArt = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, ArtVariantDefinition>> e : art.entrySet()) {
            frozenArt.put(e.getKey(), Collections.unmodifiableMap(e.getValue()));
        }
        BUILTIN_ART_VARIANTS = Collections.unmodifiableMap(frozenArt);

        Map<Types.FoilStyle, FoilDefinition> foils = new LinkedHashMap<>();
        foils.put(Types.FoilStyle.STANDARD, new FoilDefinition(
                Types.FoilStyle.STANDARD, "Standard", "", true));
        foils.put(Types.FoilStyle.BRUSHED_METAL, new FoilDefinition(
                Types.FoilStyle.BRUSHED_METAL, "Brushed Metal", "sku_foil_brushed_metal", true));
        foils.put(Types.FoilStyle.PRISM_SHEEN, new FoilDefinition(
                Types.FoilStyle.PRISM_SHEEN, "Prism Sheen", "sku_foil_prism_sheen", true));
        foils.put(Types.FoilStyle.ETCHED_GOLD, new FoilDefinition(
                Types.FoilStyle.ETCHED_GOLD, "Etched Gold", "sku_foil_etched_gold", true));
        foils.put(Types.FoilStyle.VOID_FOIL, new FoilDefinition(
                Types.FoilStyle.VOID_FOIL, "Void Foil", "sku_foil_void_foil", true));
        FOIL_DEFINITIONS = Collections.unmodifiableMap(foils);
    }

    private CardVariantRegistry() {
    }

    private static void registerBuiltin(Map<String, Map<String, ArtVariantDefinition>> map, ArtVariantDefinition def) {
        map.computeIfAbsent(def.canonicalCardId, k -> new LinkedHashMap<>()).put(def.artVariantId, def);
    }

    public static String artOwnershipKey(String canonicalCardId, String artVariantId) {
        String id = "*".equals(canonicalCardId) ? "*" : resolveCanonicalId(canonicalCardId);
        return "art:" + id + ":" + artVariantId;
    }

    public static String foilOwnershipKey(String canonicalCardId, Types.FoilStyle style) {
        String id = "*".equals(canonicalCardId) ? "*" : resolveCanonicalId(canonicalCardId);
        return "foil:" + id + ":" + style.name();
    }

    public static String textlessOwnershipKey(String canonicalCardId) {
        String id = "*".equals(canonicalCardId) ? "*" : resolveCanonicalId(canonicalCardId);
        return "frame:" + id + ":TEXTLESS";
    }

    public static String parallaxOwnershipKey(String canonicalCardId) {
        String id = "*".equals(canonicalCardId) ? "*" : resolveCanonicalId(canonicalCardId);
        return "parallax:" + id + ":DEPTH";
    }

    public static void setEntitlementPolicy(EntitlementPolicy policy) {
        entitlementPolicy = policy == null ? DEFAULT_ENTITLEMENT_POLICY : policy;
    }

    public static EntitlementPolicy getEntitlementPolicy() {
        return entitlementPolicy;
    }

    /** Register an additive variant definition (for store catalog extensions or tests). */
    public static void registerCustomArtVariant(ArtVariantDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (!SAFE_VARIANT_ID.matcher(definition.artVariantId).matches()) {
            throw new IllegalArgumentException("Unsafe art_variant_id: " + definition.artVariantId);
        }
        CUSTOM_ART_VARIANTS
                .computeIfAbsent(definition.canonicalCardId, k -> new ConcurrentHashMap<>())
                .put(definition.artVariantId, definition);
    }

    public static void clearCustomArtVariants() {
        CUSTOM_ART_VARIANTS.clear();
    }

    public static List<ArtVariantDefinition> allArtVariants() {
        List<ArtVariantDefinition> out = new ArrayList<>();
        for (Map<String, ArtVariantDefinition> variants : BUILTIN_ART_VARIANTS.values()) {
            out.addAll(variants.values());
        }
        for (Map<String, ArtVariantDefinition> variants : CUSTOM_ART_VARIANTS.values()) {
            out.addAll(variants.values());
        }
        return Collections.unmodifiableList(out);
    }

    public static List<ArtVariantDefinition> artVariantsForCard(String canonicalCardId) {
        if (canonicalCardId == null || canonicalCardId.isBlank()) {
            return Collections.emptyList();
        }
        String resolved = resolveCanonicalId(canonicalCardId);
        Map<String, ArtVariantDefinition> merged = new LinkedHashMap<>();
        Map<String, ArtVariantDefinition> builtin = BUILTIN_ART_VARIANTS.get(resolved);
        if (builtin != null) merged.putAll(builtin);
        Map<String, ArtVariantDefinition> custom = CUSTOM_ART_VARIANTS.get(resolved);
        if (custom != null) merged.putAll(custom);
        return merged.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(merged.values()));
    }

    public static ArtVariantDefinition findArtVariant(String canonicalCardId, String artVariantId) {
        if (canonicalCardId == null || canonicalCardId.isBlank() || artVariantId == null || artVariantId.isBlank()) {
            return null;
        }
        String normalizedArt = artVariantId.trim().toLowerCase(Locale.ROOT);
        if (!SAFE_VARIANT_ID.matcher(normalizedArt).matches()) {
            return null;
        }
        String resolved = resolveCanonicalId(canonicalCardId);
        Map<String, ArtVariantDefinition> custom = CUSTOM_ART_VARIANTS.get(resolved);
        if (custom != null && custom.containsKey(normalizedArt)) {
            return custom.get(normalizedArt);
        }
        Map<String, ArtVariantDefinition> builtin = BUILTIN_ART_VARIANTS.get(resolved);
        return builtin == null ? null : builtin.get(normalizedArt);
    }

    public static boolean hasArtVariant(String canonicalCardId, String artVariantId) {
        return findArtVariant(canonicalCardId, artVariantId) != null;
    }

    /** Returns registered art variants for a Transform source card's destination form, if any. */
    public static List<ArtVariantDefinition> linkedTransformDestinationVariants(String sourceCanonicalCardId) {
        String dest = TransformCatalog.destinationFor(resolveCanonicalId(sourceCanonicalCardId));
        return dest == null ? Collections.emptyList() : artVariantsForCard(dest);
    }

    public static FoilDefinition getFoilDefinition(Types.FoilStyle style) {
        if (style == null || style == Types.FoilStyle.UNRECOGNIZED) {
            return FOIL_DEFINITIONS.get(Types.FoilStyle.STANDARD);
        }
        return FOIL_DEFINITIONS.getOrDefault(style, FOIL_DEFINITIONS.get(Types.FoilStyle.STANDARD));
    }

    public static List<FoilDefinition> allFoilDefinitions() {
        return Collections.unmodifiableList(new ArrayList<>(FOIL_DEFINITIONS.values()));
    }

    public static List<Types.CardVariantCatalogEntryP> toCatalogProtos() {
        List<ArtVariantDefinition> defs = allArtVariants();
        List<Types.CardVariantCatalogEntryP> protos = new ArrayList<>(defs.size());
        for (ArtVariantDefinition def : defs) {
            protos.add(def.toProto());
        }
        return Collections.unmodifiableList(protos);
    }

    /**
     * Validates and normalizes an art variant + foil style for a canonical card and optional player
     * entitlement set. Unknown, invalid, or unowned cosmetics gracefully fall back to standard.
     */
    public static CardVariantSpec normalizeForCard(String canonicalCardId,
                                                   String rawArtVariantId,
                                                   Types.FoilStyle rawFoilStyle,
                                                   UUID playerId,
                                                   Set<String> ownedEntitlements) {
        return normalizeForCard(canonicalCardId, rawArtVariantId, rawFoilStyle, false, false,
                playerId, ownedEntitlements);
    }

    public static CardVariantSpec normalizeForCard(String canonicalCardId,
                                                   String rawArtVariantId,
                                                   Types.FoilStyle rawFoilStyle,
                                                   boolean rawTextless,
                                                   boolean rawParallaxEnabled,
                                                   UUID playerId,
                                                   Set<String> ownedEntitlements) {
        String resolvedCardId = resolveCanonicalId(canonicalCardId);
        String validArt = "";
        if (rawArtVariantId != null && !rawArtVariantId.isBlank()) {
            ArtVariantDefinition def = findArtVariant(resolvedCardId, rawArtVariantId);
            if (def != null && entitlementPolicy.ownsArtVariant(playerId, ownedEntitlements, def)) {
                validArt = def.artVariantId;
            }
        }
        Types.FoilStyle candidateFoil = (rawFoilStyle == null || rawFoilStyle == Types.FoilStyle.UNRECOGNIZED)
                ? Types.FoilStyle.STANDARD : rawFoilStyle;
        FoilDefinition foilDef = getFoilDefinition(candidateFoil);
        Types.FoilStyle validFoil = (foilDef != null && entitlementPolicy.ownsFoilStyle(playerId, ownedEntitlements, resolvedCardId, foilDef))
                ? foilDef.style : Types.FoilStyle.STANDARD;
        boolean validTextless = rawTextless
                && entitlementPolicy.ownsTextless(playerId, ownedEntitlements, resolvedCardId);
        boolean validParallax = rawParallaxEnabled
                && entitlementPolicy.ownsParallax(playerId, ownedEntitlements, resolvedCardId);
        return (validArt.isEmpty() && validFoil == Types.FoilStyle.STANDARD && !validTextless && !validParallax)
                ? CardVariantSpec.STANDARD
                : new CardVariantSpec(validArt, validFoil, validTextless, validParallax);
    }

    public static CardVariantSpec normalizeForCard(String canonicalCardId, CardVariantSpec rawSpec) {
        if (rawSpec == null || rawSpec.isStandard()) {
            return CardVariantSpec.STANDARD;
        }
        return normalizeForCard(canonicalCardId, rawSpec.artVariantId, rawSpec.foilStyle,
                rawSpec.textless, rawSpec.parallaxEnabled, null, Collections.emptySet());
    }

    /** Checks whether a requested preference is owned (used for strict profile-update feedback). */
    public static boolean isSelectionOwned(String canonicalCardId,
                                           String rawArtVariantId,
                                           Types.FoilStyle rawFoilStyle,
                                           UUID playerId,
                                           Set<String> ownedEntitlements) {
        return isSelectionOwned(canonicalCardId, rawArtVariantId, rawFoilStyle, false, false,
                playerId, ownedEntitlements);
    }

    public static boolean isSelectionOwned(String canonicalCardId,
                                           String rawArtVariantId,
                                           Types.FoilStyle rawFoilStyle,
                                           boolean rawTextless,
                                           boolean rawParallaxEnabled,
                                           UUID playerId,
                                           Set<String> ownedEntitlements) {
        String resolvedCardId = resolveCanonicalId(canonicalCardId);
        if (rawArtVariantId != null && !rawArtVariantId.isBlank()) {
            ArtVariantDefinition def = findArtVariant(resolvedCardId, rawArtVariantId);
            if (def == null || !entitlementPolicy.ownsArtVariant(playerId, ownedEntitlements, def)) {
                return false;
            }
        }
        if (rawFoilStyle != null && rawFoilStyle != Types.FoilStyle.STANDARD && rawFoilStyle != Types.FoilStyle.UNRECOGNIZED) {
            FoilDefinition foilDef = getFoilDefinition(rawFoilStyle);
            if (foilDef == null || !entitlementPolicy.ownsFoilStyle(playerId, ownedEntitlements, resolvedCardId, foilDef)) {
                return false;
            }
        }
        if (rawTextless && !entitlementPolicy.ownsTextless(playerId, ownedEntitlements, resolvedCardId)) {
            return false;
        }
        if (rawParallaxEnabled && !entitlementPolicy.ownsParallax(playerId, ownedEntitlements, resolvedCardId)) {
            return false;
        }
        return true;
    }

    /**
     * Parses the card token portion of a deck entry (everything after {@code "qty;"}).
     * Supports plain {@code "base.AlchemicalCataclysm"} as well as optional cosmetic suffix
     * {@code "base.AlchemicalCataclysm|art=alt_01,foil=ETCHED_GOLD,textless=1,parallax=1"}.
     */
    public static ParsedDeckCardToken parseDeckCardToken(String rawToken) {
        if (rawToken == null) {
            return new ParsedDeckCardToken("", CardVariantSpec.STANDARD);
        }
        int pipe = rawToken.indexOf('|');
        if (pipe < 0) {
            return new ParsedDeckCardToken(rawToken, CardVariantSpec.STANDARD);
        }
        String cardPart = rawToken.substring(0, pipe).trim();
        String specPart = rawToken.substring(pipe + 1).trim();
        return new ParsedDeckCardToken(cardPart, parseInlineSpec(specPart));
    }

    public static CardVariantSpec parseInlineSpec(String specPart) {
        if (specPart == null || specPart.isBlank()) {
            return CardVariantSpec.STANDARD;
        }
        String trimmed = specPart.trim();
        String art = "";
        Types.FoilStyle foil = Types.FoilStyle.STANDARD;
        boolean textless = false;
        boolean parallax = false;
        if (trimmed.contains("=")) {
            for (String part : trimmed.split("[,|]")) {
                String p = part.trim();
                int eq = p.indexOf('=');
                if (eq <= 0 || eq >= p.length() - 1) continue;
                String k = p.substring(0, eq).trim().toLowerCase(Locale.ROOT);
                String v = p.substring(eq + 1).trim();
                if ("art".equals(k) || "variant".equals(k) || "art_variant_id".equals(k)) {
                    art = v;
                } else if ("foil".equals(k) || "foil_style".equals(k)) {
                    foil = parseFoilStyle(v);
                } else if ("textless".equals(k) || "frame".equals(k) || "card_frame".equals(k)) {
                    textless = parseCosmeticFlag(v, "textless", "card_frame_textless");
                } else if ("parallax".equals(k) || "parallax_enabled".equals(k) || "depth".equals(k)) {
                    parallax = parseCosmeticFlag(v, "depth", "parallax_depth");
                }
            }
        } else {
            String[] segs = trimmed.split("\\|", -1);
            if (segs.length == 1) {
                Types.FoilStyle maybeFoil = parseFoilStyleOrNull(segs[0].trim());
                if (maybeFoil != null) {
                    foil = maybeFoil;
                } else {
                    art = segs[0].trim();
                }
            } else {
                art = segs[0].trim();
                foil = parseFoilStyle(segs[1].trim());
            }
        }
        return new CardVariantSpec(art, foil, textless, parallax);
    }

    private static boolean parseCosmeticFlag(String raw, String extraTrueA, String extraTrueB) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        return "1".equals(norm) || "true".equals(norm) || "yes".equals(norm) || "on".equals(norm)
                || extraTrueA.equals(norm) || extraTrueB.equals(norm);
    }

    public static Types.FoilStyle parseFoilStyle(String raw) {
        Types.FoilStyle parsed = parseFoilStyleOrNull(raw);
        return parsed == null ? Types.FoilStyle.STANDARD : parsed;
    }

    private static Types.FoilStyle parseFoilStyleOrNull(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        switch (norm) {
            case "0":
            case "STANDARD":
            case "NONE":
                return Types.FoilStyle.STANDARD;
            case "1":
            case "BRUSHED_METAL":
                return Types.FoilStyle.BRUSHED_METAL;
            case "2":
            case "PRISM_SHEEN":
                return Types.FoilStyle.PRISM_SHEEN;
            case "3":
            case "ETCHED_GOLD":
                return Types.FoilStyle.ETCHED_GOLD;
            case "4":
            case "VOID_FOIL":
                return Types.FoilStyle.VOID_FOIL;
            default:
                return null;
        }
    }

    public static String resolveCanonicalId(String cardId) {
        if (cardId == null || cardId.isBlank()) return "";
        String cleaned = cardId.trim()
                .replace(" ", "")
                .replace("-", "")
                .replace("'", "");
        String resolved = HelperFunctions.resolveCardName(cleaned);
        return resolved == null ? cleaned : resolved;
    }
}
