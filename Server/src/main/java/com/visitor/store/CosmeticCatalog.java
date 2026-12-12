package com.visitor.store;

import com.visitor.card.CardVariantRegistry;
import com.visitor.game.EmoteRegistry;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Authoritative server-side catalog of strictly-cosmetic items ({@code OMEN-STORE-001}).
 *
 * <p>Preserves OMEN's standing invariant: all gameplay cards are free from day one.
 * Zero gameplay cards, zero power boosts, and zero randomized packs/lootboxes are permitted.
 */
public final class CosmeticCatalog {
    public static final String CURRENCY_NAME = "Omen Shards";
    public static final String CURRENCY_CODE = "OMEN_SHARDS";

    private static final CosmeticCatalog DEFAULT_CATALOG = buildDefaultCatalog();

    private final Map<String, CosmeticItem> itemsById;
    private final List<CosmeticItem> allItems;
    private final Map<String, CosmeticItem> emotesByTargetId;
    private final Map<String, CosmeticItem> itemsByEntitlementKey;

    public CosmeticCatalog(List<CosmeticItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("CosmeticCatalog must contain at least one item");
        }
        Map<String, CosmeticItem> byId = new LinkedHashMap<>();
        Map<String, CosmeticItem> byEmote = new LinkedHashMap<>();
        Map<String, CosmeticItem> byEntitlement = new LinkedHashMap<>();
        for (CosmeticItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("Catalog item must not be null");
            }
            if (byId.put(item.itemId, item) != null) {
                throw new IllegalArgumentException("Duplicate cosmetic itemId: " + item.itemId);
            }
            if (!item.entitlementKey.isEmpty()) {
                byEntitlement.put(item.entitlementKey, item);
            }
            if (item.category == CosmeticCategory.EMOTE && !item.targetId.isEmpty()) {
                byEmote.put(item.targetId, item);
            }
        }
        this.itemsById = Collections.unmodifiableMap(byId);
        this.allItems = Collections.unmodifiableList(new ArrayList<>(byId.values()));
        this.emotesByTargetId = Collections.unmodifiableMap(byEmote);
        this.itemsByEntitlementKey = Collections.unmodifiableMap(byEntitlement);
    }

    public static CosmeticCatalog defaultCatalog() {
        return DEFAULT_CATALOG;
    }

    public List<CosmeticItem> allItems() {
        return allItems;
    }

    public Optional<CosmeticItem> findById(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(itemsById.get(itemId.trim()));
    }

    public Optional<CosmeticItem> findByEntitlementKey(String entitlementKey) {
        if (entitlementKey == null || entitlementKey.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(itemsByEntitlementKey.get(entitlementKey.trim()));
    }

    public Optional<CosmeticItem> findEmoteByTargetId(String emoteId) {
        if (emoteId == null || emoteId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(emotesByTargetId.get(emoteId.trim()));
    }

    public boolean isKnownStoreEmote(String emoteId) {
        return findEmoteByTargetId(emoteId).isPresent();
    }

    public List<CosmeticItem> itemsByCategory(CosmeticCategory category) {
        if (category == null) {
            return Collections.emptyList();
        }
        List<CosmeticItem> out = new ArrayList<>();
        for (CosmeticItem item : allItems) {
            if (item.category == category) {
                out.add(item);
            }
        }
        return Collections.unmodifiableList(out);
    }

    public List<CosmeticItem> featuredItems() {
        List<CosmeticItem> out = new ArrayList<>();
        for (CosmeticItem item : allItems) {
            if (item.featured) {
                out.add(item);
            }
        }
        return Collections.unmodifiableList(out);
    }

    private static Set<String> keys(String... values) {
        return new LinkedHashSet<>(Arrays.asList(values));
    }

    private static CosmeticCatalog buildDefaultCatalog() {
        List<CosmeticItem> list = new ArrayList<>();

        // ── 1. Flagship Collector Card Alternate Arts (OMEN-CARD-VARIANTS-001) ──
        list.add(new CosmeticItem(
                "art_rig_alt_01",
                CosmeticCategory.CARD_VARIANT,
                "Directorate Apex Rig — Bastion Sovereign",
                "Collector alternate illustration for Directorate Apex Rig. Cosmetic presentation only; identical gameplay stats and 3-copy limit.",
                "AEGIS",
                450,
                true,
                false,
                "sku:sku_art_base_optimalprimo_alt_01",
                keys("sku:sku_art_base_optimalprimo_alt_01",
                        "sku_art_base_optimalprimo_alt_01",
                        CardVariantRegistry.artOwnershipKey("base.DirectorateApexRig", "alt_01")),
                "base.DirectorateApexRig",
                "alt_01",
                Types.FoilStyle.STANDARD,
                "Directorate Apex Rig",
                "#E6B33D"
        ));
        list.add(new CosmeticItem(
                "art_oracle_alt_01",
                CosmeticCategory.CARD_VARIANT,
                "Oracle of Singularity — Singularity Witness",
                "Collector alternate illustration for Oracle of Singularity (Probability Engine Transform destination). Strictly cosmetic.",
                "PARALLAX",
                400,
                true,
                false,
                "sku:sku_art_base_oracleofsingularity_alt_01",
                keys("sku:sku_art_base_oracleofsingularity_alt_01",
                        "sku_art_base_oracleofsingularity_alt_01",
                        CardVariantRegistry.artOwnershipKey("base.OracleofSingularity", "alt_01")),
                "base.OracleofSingularity",
                "alt_01",
                Types.FoilStyle.STANDARD,
                "Oracle of Singularity",
                "#4EC5E0"
        ));
        list.add(new CosmeticItem(
                "art_cataclysm_alt_01",
                CosmeticCategory.CARD_VARIANT,
                "Alchemical Cataclysm — Overloaded Core",
                "Collector alternate illustration for Alchemical Cataclysm. Strictly cosmetic art replacement.",
                "ASH",
                400,
                true,
                false,
                "sku:sku_art_base_nuclearblast_alt_01",
                keys("sku:sku_art_base_nuclearblast_alt_01",
                        "sku_art_base_nuclearblast_alt_01",
                        CardVariantRegistry.artOwnershipKey("base.AlchemicalCataclysm", "alt_01")),
                "base.AlchemicalCataclysm",
                "alt_01",
                Types.FoilStyle.STANDARD,
                "Alchemical Cataclysm",
                "#DF6450"
        ));
        list.add(new CosmeticItem(
                "art_apex_alt_01",
                CosmeticCategory.CARD_VARIANT,
                "Apex Predator — Canal Sovereign",
                "Collector alternate illustration for Apex Predator (Alpha Predator Transform destination). Strictly cosmetic.",
                "STRAIN",
                400,
                false,
                false,
                "sku:sku_art_base_apexpredator_alt_01",
                keys("sku:sku_art_base_apexpredator_alt_01",
                        "sku_art_base_apexpredator_alt_01",
                        CardVariantRegistry.artOwnershipKey("base.ApexPredator", "alt_01")),
                "base.ApexPredator",
                "alt_01",
                Types.FoilStyle.STANDARD,
                "Apex Predator",
                "#6BB87A"
        ));
        list.add(new CosmeticItem(
                "art_pact_alt_01",
                CosmeticCategory.CARD_VARIANT,
                "Exalted Pactkeeper — Ninth Ledger Chair",
                "Collector alternate illustration for Exalted Pactkeeper (Pact Keeper Transform destination). Strictly cosmetic.",
                "COVENANT",
                400,
                false,
                false,
                "sku:sku_art_base_pactascendant_alt_01",
                keys("sku:sku_art_base_pactascendant_alt_01",
                        "sku_art_base_pactascendant_alt_01",
                        CardVariantRegistry.artOwnershipKey("base.ExaltedPactkeeper", "alt_01")),
                "base.ExaltedPactkeeper",
                "alt_01",
                Types.FoilStyle.STANDARD,
                "Exalted Pactkeeper",
                "#A87AD6"
        ));

        // ── 2. WebGL-Safe Collector Foil Finishes (OMEN-CARD-VARIANTS-001) ──
        list.add(new CosmeticItem(
                "foil_brushed_metal",
                CosmeticCategory.FOIL_STYLE,
                "Brushed Metal Finish",
                "Machined cold-steel micro-grain specular sheen for any card in your decks. Respects Reduced Motion.",
                "PARALLAX",
                200,
                false,
                false,
                "sku:sku_foil_brushed_metal",
                keys("sku:sku_foil_brushed_metal",
                        "sku_foil_brushed_metal",
                        CardVariantRegistry.foilOwnershipKey("*", Types.FoilStyle.BRUSHED_METAL)),
                "base.DirectorateApexRig",
                "",
                Types.FoilStyle.BRUSHED_METAL,
                "Directorate Apex Rig",
                "#B8D0E4"
        ));
        list.add(new CosmeticItem(
                "foil_prism_sheen",
                CosmeticCategory.FOIL_STYLE,
                "Prism Sheen Finish",
                "Jewel-toned refractive diffraction ribbon and facet glint across frame and rim. Respects Reduced Motion.",
                "PARALLAX",
                300,
                false,
                false,
                "sku:sku_foil_prism_sheen",
                keys("sku:sku_foil_prism_sheen",
                        "sku_foil_prism_sheen",
                        CardVariantRegistry.foilOwnershipKey("*", Types.FoilStyle.PRISM_SHEEN)),
                "base.OracleofSingularity",
                "",
                Types.FoilStyle.PRISM_SHEEN,
                "Oracle of Singularity",
                "#7DD8EC"
        ));
        list.add(new CosmeticItem(
                "foil_etched_gold",
                CosmeticCategory.FOIL_STYLE,
                "Etched Gold Finish",
                "Burnished antique gold wash with filigree corner engraving. Respects Reduced Motion.",
                "AEGIS",
                400,
                true,
                false,
                "sku:sku_foil_etched_gold",
                keys("sku:sku_foil_etched_gold",
                        "sku_foil_etched_gold",
                        CardVariantRegistry.foilOwnershipKey("*", Types.FoilStyle.ETCHED_GOLD)),
                "base.AlchemicalCataclysm",
                "",
                Types.FoilStyle.ETCHED_GOLD,
                "Alchemical Cataclysm",
                "#E2BC62"
        ));
        list.add(new CosmeticItem(
                "foil_void_foil",
                CosmeticCategory.FOIL_STYLE,
                "Void Foil Finish",
                "Abyssal obsidian-amethyst rift veil with luminous sigil border. Respects Reduced Motion.",
                "COVENANT",
                500,
                true,
                false,
                "sku:sku_foil_void_foil",
                keys("sku:sku_foil_void_foil",
                        "sku_foil_void_foil",
                        CardVariantRegistry.foilOwnershipKey("*", Types.FoilStyle.VOID_FOIL)),
                "base.ExaltedPactkeeper",
                "",
                Types.FoilStyle.VOID_FOIL,
                "Exalted Pactkeeper",
                "#B884F2"
        ));

        // ── 2b. Full-Art Textless Frame & 3D Parallax Depth Upgrades (OMEN-TEXTLESS-VARIANTS-001) ──
        list.add(new CosmeticItem(
                "frame_textless",
                CosmeticCategory.CARD_FRAME,
                "Full-Art Textless Frame",
                "Reveals unobstructed 5:7 card artwork in hand, collection, and play while keeping cost, pips, stats, and keyword icons crisp. Hovering or inspecting always shows full rules text.",
                "AEGIS",
                350,
                true,
                false,
                "sku:" + CardVariantRegistry.TEXTLESS_UNLOCK_SKU,
                keys("sku:" + CardVariantRegistry.TEXTLESS_UNLOCK_SKU,
                        CardVariantRegistry.TEXTLESS_UNLOCK_SKU,
                        CardVariantRegistry.textlessOwnershipKey("*")),
                "base.DirectorateApexRig",
                "",
                Types.FoilStyle.STANDARD,
                "Directorate Apex Rig",
                "#E6C15A",
                true,
                false
        ));
        list.add(new CosmeticItem(
                "parallax_depth",
                CosmeticCategory.PARALLAX,
                "3D Parallax Depth Upgrade",
                "Subtle perspective tilt, layered artwork parallax offset, and specular depth sheen stackable with any foil finish and textless frame. Respects Reduced Motion.",
                "PARALLAX",
                450,
                true,
                false,
                "sku:" + CardVariantRegistry.PARALLAX_UNLOCK_SKU,
                keys("sku:" + CardVariantRegistry.PARALLAX_UNLOCK_SKU,
                        CardVariantRegistry.PARALLAX_UNLOCK_SKU,
                        CardVariantRegistry.parallaxOwnershipKey("*")),
                "base.OracleofSingularity",
                "",
                Types.FoilStyle.STANDARD,
                "Oracle of Singularity",
                "#56D2F0",
                false,
                true
        ));

        // ── 3. Client Themes (OMEN-THEMES-001 + Collector Store Themes) ──
        list.add(new CosmeticItem(
                "theme_obsidian_amber",
                CosmeticCategory.THEME,
                "Obsidian & Amber (Signature)",
                "Default OMEN Dark Low Fantasy slate and tarnished brass interface theme. Always unlocked.",
                "NEUTRAL",
                0,
                false,
                true,
                "",
                Collections.emptySet(),
                "obsidian_amber",
                "",
                Types.FoilStyle.STANDARD,
                "obsidian_amber",
                "#C8A24B"
        ));
        list.add(new CosmeticItem(
                "theme_gilded_ledger",
                CosmeticCategory.THEME,
                "Gilded Ledger Theme",
                "Collector Covenant vault obsidian, antique bronze, and high-contrast ivory calligraphy (WCAG AAA).",
                "COVENANT",
                350,
                true,
                false,
                "sku_theme_gilded_ledger",
                Collections.emptySet(),
                "gilded_ledger",
                "",
                Types.FoilStyle.STANDARD,
                "gilded_ledger",
                "#D8B15A"
        ));
        list.add(new CosmeticItem(
                "theme_singularity_vault",
                CosmeticCategory.THEME,
                "Singularity Vault Theme",
                "Collector Parallax deep orbital indigo glass with precision cyan telemetry framing (WCAG AA+).",
                "PARALLAX",
                350,
                false,
                false,
                "sku_theme_singularity_vault",
                Collections.emptySet(),
                "singularity_vault",
                "",
                Types.FoilStyle.STANDARD,
                "singularity_vault",
                "#56D2F0"
        ));
        list.add(new CosmeticItem(
                "theme_cinder_foundry",
                CosmeticCategory.THEME,
                "Cinder Foundry Theme",
                "Collector Ash blast-furnace iron, forged slag soot, and heated copper accents (WCAG AA+).",
                "ASH",
                350,
                false,
                false,
                "sku_theme_cinder_foundry",
                Collections.emptySet(),
                "cinder_foundry",
                "",
                Types.FoilStyle.STANDARD,
                "cinder_foundry",
                "#E87158"
        ));
        list.add(new CosmeticItem(
                "theme_quarantine_brass",
                CosmeticCategory.THEME,
                "Quarantine Brass Theme",
                "Collector Aegis containment bunker slate with oxidized brass stencil trim (WCAG AA+).",
                "AEGIS",
                350,
                false,
                false,
                "sku_theme_quarantine_brass",
                Collections.emptySet(),
                "quarantine_brass",
                "",
                Types.FoilStyle.STANDARD,
                "quarantine_brass",
                "#E8BC4E"
        ));

        // ── 4. Card Backs (OMEN-THEMES-001 Card Back Accents) ──
        list.add(new CosmeticItem(
                "cardback_obsidian_gold",
                CosmeticCategory.CARD_BACK,
                "Obsidian Gold Card Back",
                "Signature all-factions engraved dark obsidian card back. Always unlocked.",
                "NEUTRAL",
                0,
                false,
                true,
                "",
                Collections.emptySet(),
                "obsidian_gold",
                "",
                Types.FoilStyle.STANDARD,
                "obsidian_gold",
                "#C8A24B"
        ));
        list.add(new CosmeticItem(
                "cardback_parallax_cyan",
                CosmeticCategory.CARD_BACK,
                "Parallax Cyan Card Back",
                "Cold orbital cyan metallic sheen over the OMEN faction crest.",
                "PARALLAX",
                150,
                false,
                false,
                "sku_cardback_parallax_cyan",
                Collections.emptySet(),
                "parallax_cyan",
                "",
                Types.FoilStyle.STANDARD,
                "parallax_cyan",
                "#4EC5E0"
        ));
        list.add(new CosmeticItem(
                "cardback_strain_verdigris",
                CosmeticCategory.CARD_BACK,
                "Strain Verdigris Card Back",
                "Weathered copper patina and canal lichen tint over the OMEN faction crest.",
                "STRAIN",
                150,
                false,
                false,
                "sku_cardback_strain_verdigris",
                Collections.emptySet(),
                "strain_verdigris",
                "",
                Types.FoilStyle.STANDARD,
                "strain_verdigris",
                "#6BB87A"
        ));
        list.add(new CosmeticItem(
                "cardback_covenant_amethyst",
                CosmeticCategory.CARD_BACK,
                "Covenant Amethyst Card Back",
                "Mortuary ledger amethyst sheen and silver-leaf rim over the OMEN faction crest.",
                "COVENANT",
                200,
                false,
                false,
                "sku_cardback_covenant_amethyst",
                Collections.emptySet(),
                "covenant_amethyst",
                "",
                Types.FoilStyle.STANDARD,
                "covenant_amethyst",
                "#A87AD6"
        ));
        list.add(new CosmeticItem(
                "cardback_ash_ember",
                CosmeticCategory.CARD_BACK,
                "Ash Ember Card Back",
                "Smoldering foundry iron and molten crimson edge over the OMEN faction crest.",
                "ASH",
                200,
                true,
                false,
                "sku_cardback_ash_ember",
                Collections.emptySet(),
                "ash_ember",
                "",
                Types.FoilStyle.STANDARD,
                "ash_ember",
                "#DF6450"
        ));

        // ── 5. Emotes (OMEN-EMOTES-001 Starter + Collector Emotes) ──
        list.add(new CosmeticItem(
                "emote_salute",
                CosmeticCategory.EMOTE,
                "Aegis Salute (Starter)",
                "Starter Aegis Directorate salute sticker emote. Free for all players.",
                "AEGIS",
                0,
                false,
                true,
                "emote:" + EmoteRegistry.EMOTE_SALUTE,
                Collections.emptySet(),
                EmoteRegistry.EMOTE_SALUTE,
                "",
                Types.FoilStyle.STANDARD,
                "res://assets/ui/emotes/emote_salute.png",
                "#E2BE6A"
        ));
        list.add(new CosmeticItem(
                "emote_gg",
                CosmeticCategory.EMOTE,
                "Good Game (Starter)",
                "Starter neutral Good Game sticker emote. Free for all players.",
                "NEUTRAL",
                0,
                false,
                true,
                "emote:" + EmoteRegistry.EMOTE_GG,
                Collections.emptySet(),
                EmoteRegistry.EMOTE_GG,
                "",
                Types.FoilStyle.STANDARD,
                "res://assets/ui/emotes/emote_gg.png",
                "#C8A24B"
        ));
        list.add(new CosmeticItem(
                "emote_gilded_salute",
                CosmeticCategory.EMOTE,
                "Gilded Salute (Collector)",
                "Burnished gold-crested Aegis Commander salute sticker usable in live matches.",
                "AEGIS",
                200,
                true,
                false,
                "emote:emote_gilded_salute",
                Collections.emptySet(),
                "emote_gilded_salute",
                "",
                Types.FoilStyle.STANDARD,
                "res://assets/ui/emotes/emote_salute.png",
                "#F0CE78"
        ));
        list.add(new CosmeticItem(
                "emote_void_nod",
                CosmeticCategory.EMOTE,
                "Void Approval (Collector)",
                "Amethyst-rimmed Covenant Well Played collector medallion sticker for live matches.",
                "COVENANT",
                220,
                false,
                false,
                "emote:emote_void_nod",
                Collections.emptySet(),
                "emote_void_nod",
                "",
                Types.FoilStyle.STANDARD,
                "res://assets/ui/emotes/emote_well_played.png",
                "#C49CDC"
        ));
        list.add(new CosmeticItem(
                "emote_ember_taunt",
                CosmeticCategory.EMOTE,
                "Ember Shockwave (Collector)",
                "Molten Ash foundry-crested Shock collector sticker for live matches.",
                "ASH",
                220,
                false,
                false,
                "emote:emote_ember_taunt",
                Collections.emptySet(),
                "emote_ember_taunt",
                "",
                Types.FoilStyle.STANDARD,
                "res://assets/ui/emotes/emote_shock.png",
                "#E07870"
        ));
        list.add(new CosmeticItem(
                "emote_singularity_awe",
                CosmeticCategory.EMOTE,
                "Singularity Foresight (Collector)",
                "Parallax telemetry-framed Thinking collector sticker for live matches.",
                "PARALLAX",
                250,
                false,
                false,
                "emote:emote_singularity_awe",
                Collections.emptySet(),
                "emote_singularity_awe",
                "",
                Types.FoilStyle.STANDARD,
                "res://assets/ui/emotes/emote_thinking.png",
                "#7CC0E4"
        ));

        return new CosmeticCatalog(list);
    }
}
