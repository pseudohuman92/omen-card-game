# OMEN Alternate Card Art Style Catalog & Purchasable Cosmetics Architecture

**Goal:** `OMEN-ALT-ART-STYLES-001`  
**Status:** Complete & Verified  
**Companion Lookbook PDFs:**
- [`OMEN_Alternate_Card_Art_Styles.pdf`](OMEN_Alternate_Card_Art_Styles.pdf) — Reproducible 18-style high-DPI showcase lookbook (built via [`Scripts/build_alt_art_styles_pdf.py`](../../Scripts/build_alt_art_styles_pdf.py))
- [`OMEN_Purchasable_Cosmetics_Catalog.pdf`](OMEN_Purchasable_Cosmetics_Catalog.pdf) — Reproducible 12-category non-P2W cosmetics catalog PDF (built via [`Scripts/build_cosmetics_catalog_pdf.py`](../../Scripts/build_cosmetics_catalog_pdf.py))

---

## 1. Standing Invariants & Design Philosophy

1. **Strictly Cosmetics-Only Pledge (`STORE-1A`):** Every alternate art style and cosmetic category in this catalog is 100% gameplay-neutral. All playable cards remain free from day one, zero pay-to-win stats or deck-slot advantages exist, and zero lootboxes or randomized gacha mechanics are permitted. Every store item uses transparent direct Omen Shard pricing (`COSMETICS_STORE_DESIGN.md`).
2. **Canonical Identity & Competitive Integrity:** Alternate-art cards share the exact canonical card ID (`base.*` / `set2.*`), printed rules, stats, and 3-copy deckbuilding ceiling (`OMEN-CARD-VARIANTS-001`). Textless frames (`OMEN-TEXTLESS-VARIANTS-001`) always display full authoritative rules text inside `CardPreview` and respect the client's `"Always Show Rules Text on Textless Cards"` accessibility option.
3. **Maximum Stylistic Variance:** The 18 alternate-art treatments intentionally span radically different historical eras, physical media, printmaking traditions, and graphic grammars—never repeating minor painterly variations—so every collector drop feels unmistakably distinct even at miniature contact-sheet scale.
4. **Asset Production Standard:** All card art showcase assets are delivered as full-bleed `5:7` (`750×1050` RGB PNG, zero alpha, zero watermarks, zero baked-in card text or borders) under `Card Art/concepts/alt_art_styles/`. Cosmetic category showcase concepts live under `Card Art/concepts/cosmetics_catalog/` in native aspect-preserved RGB PNG.
5. **Accessibility & Reduced-Motion Compliance:** Every foil (`BRUSHED_METAL`, `PRISM_SHEEN`, `ETCHED_GOLD`, `VOID_FOIL`), 3D parallax (`parallax_depth`), and VFX recommendation includes a deterministic Reduced-Motion static fallback (`MotionTokens`) and preserves silhouette legibility at battlefield thumbnail scale.

---

## 2. Master Index of 18 Alternate Card Art Styles

| # | Style Name | Medium / Era | Best-Fit Factions | Recommended Pairing | Showcase Asset |
|---|---|---|---|---|---|
| 01 | Medieval Woodcut & Copperplate Etching | 15th–16th c. Relief & Intaglio Print | Covenant (Black), Aegis (Yellow) | `ETCHED_GOLD` + Standard Frame | [`style_01_woodcut_etching.png`](../../Card%20Art/concepts/alt_art_styles/style_01_woodcut_etching.png) |
| 02 | Cathedral Stained Glass Mosaic | Gothic Architectural Glass & Lead | Aegis (Yellow), Covenant (Black) | `PRISM_SHEEN` + `frame_textless` | [`style_02_stained_glass.png`](../../Card%20Art/concepts/alt_art_styles/style_02_stained_glass.png) |
| 03 | Architectural / Military Technical Blueprint | 19th–20th c. Cyanotype Drafting | Parallax (Blue), Colorless | `BRUSHED_METAL` + `parallax_depth` | [`style_03_blueprint.png`](../../Card%20Art/concepts/alt_art_styles/style_03_blueprint.png) |
| 04 | Minimalist Swiss / Bauhaus Flat Vector | 1920s–1960s International Typographic | Parallax (Blue), Ash (Red) | `BRUSHED_METAL` + `frame_textless` | [`style_04_swiss_bauhaus.png`](../../Card%20Art/concepts/alt_art_styles/style_04_swiss_bauhaus.png) |
| 05 | Sumi-e Ink & Single-Accent Wash | East Asian Brushwork & Rice Paper | Ash (Red), Covenant (Black) | `VOID_FOIL` + `frame_textless` | [`style_05_sumi_e.png`](../../Card%20Art/concepts/alt_art_styles/style_05_sumi_e.png) |
| 06 | Art Nouveau Gilded Lithograph Poster | Belle Époque Decorative Lithography | Strain (Green), Aegis (Yellow) | `ETCHED_GOLD` + `frame_textless` | [`style_06_art_nouveau.png`](../../Card%20Art/concepts/alt_art_styles/style_06_art_nouveau.png) |
| 07 | Constructivist / Risograph Halftone Print | Early 20th c. Agitprop & Riso Ink | Ash (Red), Parallax (Blue) | `BRUSHED_METAL` + Standard Frame | [`style_07_risograph_constructivist.png`](../../Card%20Art/concepts/alt_art_styles/style_07_risograph_constructivist.png) |
| 08 | 1-Bit Dithered / Retro Pixel-Art CRT | 1980s–1990s Arcade & CRT Phosphor | Parallax (Blue), Colorless | `PRISM_SHEEN` + `parallax_depth` | [`style_08_pixel_art_crt.png`](../../Card%20Art/concepts/alt_art_styles/style_08_pixel_art_crt.png) |
| 09 | Layered Paper-Cut Shadowbox Diorama | Contemporary Multi-Plane Papercraft | Strain (Green), Aegis (Yellow) | `parallax_depth` + `frame_textless` | [`style_09_papercut_shadowbox.png`](../../Card%20Art/concepts/alt_art_styles/style_09_papercut_shadowbox.png) |
| 10 | Gilded Illuminated Manuscript | Medieval Vellum, Tempera & Gold Leaf | Aegis (Yellow), Covenant (Black) | `ETCHED_GOLD` + `frame_textless` | [`style_10_illuminated_manuscript.png`](../../Card%20Art/concepts/alt_art_styles/style_10_illuminated_manuscript.png) |
| 11 | High-Contrast Noir Graphic Novel | Mid-20th c. Hardboiled Ink & Spot Red | Ash (Red), Covenant (Black) | `VOID_FOIL` + `frame_textless` | [`style_11_noir_graphic_novel.png`](../../Card%20Art/concepts/alt_art_styles/style_11_noir_graphic_novel.png) |
| 12 | 19th-Century Botanical & Anatomical Plate | Enlightenment Natural-History Engraving | Strain (Green), Parallax (Blue) | `BRUSHED_METAL` + Standard Frame | [`style_12_botanical_plate.png`](../../Card%20Art/concepts/alt_art_styles/style_12_botanical_plate.png) |
| 13 | Surrealist Double-Exposure Darkroom | Early 20th c. Silver-Gelatin Photography | Covenant (Black), Parallax (Blue) | `VOID_FOIL` + `parallax_depth` | [`style_13_double_exposure.png`](../../Card%20Art/concepts/alt_art_styles/style_13_double_exposure.png) |
| 14 | Byzantine Gold-Leaf & Tempera Icon | Eastern Roman Panel Iconography | Covenant (Black), Aegis (Yellow) | `ETCHED_GOLD` + `frame_textless` | [`style_14_byzantine_icon.png`](../../Card%20Art/concepts/alt_art_styles/style_14_byzantine_icon.png) |
| 15 | Carved Bas-Relief Stone & Bronze | Classical Architectural Relief Sculpture | Aegis (Yellow), Colorless | `BRUSHED_METAL` + `parallax_depth` | [`style_15_bas_relief_sculpture.png`](../../Card%20Art/concepts/alt_art_styles/style_15_bas_relief_sculpture.png) |
| 16 | Bleed Watercolor & Splatter Ink | Expressive Wet-on-Wet Pigment Wash | Ash (Red), Multicolor Hybrids | `PRISM_SHEEN` + `frame_textless` | [`style_16_watercolor_splatter.png`](../../Card%20Art/concepts/alt_art_styles/style_16_watercolor_splatter.png) |
| 17 | Op-Art / Sacred-Geometry Kinetic Linework | 1960s Optical Art & Sacred Drafting | Parallax (Blue), Colorless | `PRISM_SHEEN` + `parallax_depth` | [`style_17_op_art_sacred_geometry.png`](../../Card%20Art/concepts/alt_art_styles/style_17_op_art_sacred_geometry.png) |
| 18 | Heavy Palette-Knife Expressionist Impasto | Post-Impressionist Sculptural Oil | Ash (Red), Strain (Green) | `ETCHED_GOLD` + `frame_textless` | [`style_18_palette_knife_impasto.png`](../../Card%20Art/concepts/alt_art_styles/style_18_palette_knife_impasto.png) |

---

## 3. Detailed Alternate Card Art Style Specifications

### Style 01 — Medieval Woodcut & Copperplate Etching
- **Medium & Era:** 15th–16th century Northern European woodblock carving and Albrecht Dürer–era copperplate intaglio engraving.
- **Visual Grammar:** Dense directional cross-hatching, stippled midtones, stark charcoal-black linework on aged rag paper, and dramatic gothic architectural framing with zero digital gradients.
- **Best-Fit Factions & Card Types:** **Covenant (Black)**, **Aegis (Yellow)**; excels on *Tomes*, *Curses*, *Relic Assets*, and *Soul-Economy Units*.
- **Recommended Foil & Variant Pairing:** `ETCHED_GOLD` foil highlights warm metallic ink catches along engraved ridges; standard ornate frame or `frame_textless` for iconic Tomes.
- **Repeatable Prompt Recipe:** `15th-century copperplate engraving and medieval woodcut print of [SUBJECT], intricate cross-hatching, dense burin linework, stark black ink on aged cream rag paper, dramatic gothic chiaroscuro, full-bleed 5:7 vertical composition, no text, no letters, no watermark.`

### Style 02 — Cathedral Stained Glass Mosaic
- **Medium & Era:** High Gothic cathedral lancet windows with thick dark lead cames and jewel-toned backlit glass panes.
- **Visual Grammar:** Bold geometric segmentation, luminous translucent jewel hues (amber, cobalt, ruby, emerald), radiating symmetry, and strong central silhouette framed inside a pointed arch.
- **Best-Fit Factions & Card Types:** **Aegis (Yellow)**, **Covenant (Black)**, **Multicolor Set 2 Hybrids**; ideal for *Legend/Apex Units*, *Shielded Defenders*, and *Alternate-Victory Assets*.
- **Recommended Foil & Variant Pairing:** `PRISM_SHEEN` + `frame_textless` makes every colored glass pane shimmer like sunlit cathedral glass on tilt.
- **Repeatable Prompt Recipe:** `Gothic cathedral stained glass lancet window depicting [SUBJECT], heavy dark lead cames separating jewel-toned amber, ruby, cobalt, and gold glass segments, radiant backlit sunburst halo, symmetrical vertical 5:7 composition, no text, no watermark.`

### Style 03 — Architectural / Military Technical Blueprint Schematic
- **Medium & Era:** 19th–20th century Prussian-blue cyanotype engineering and military ordnance drafting.
- **Visual Grammar:** Crisp chalk-white isometric assembly rendering paired with orthographic front/side/rear sub-elevations, concentric compass ticks, hairline grid coordinates, and callout leader lines (strictly non-textual).
- **Best-Fit Factions & Card Types:** **Parallax (Blue)**, **Colorless**; tailor-made for *Mechs*, *Assets*, *Fortifications*, and *Artifact Units*.
- **Recommended Foil & Variant Pairing:** `BRUSHED_METAL` + `parallax_depth` gives the drafting lines an etched metallic sheen floating over deep Prussian blue.
- **Repeatable Prompt Recipe:** `Technical military cyanotype blueprint schematic of [SUBJECT], crisp white isometric mechanical drafting on deep Prussian blue engineering grid paper, orthographic projection elevations below, geometric compass arcs, no text, no numbers, no labels, full-bleed 5:7 vertical.`

### Style 04 — Minimalist Swiss / Bauhaus Flat Vector Graphic
- **Medium & Era:** 1920s Weimar Bauhaus geometry fused with 1960s Swiss International Style poster design.
- **Visual Grammar:** Razor-sharp flat color planes (cobalt, vermilion, obsidian, bone white), strict modular grids, concentric arcs, and iconic reduced-form symbolism with zero painterly texture.
- **Best-Fit Factions & Card Types:** **Parallax (Blue)**, **Ash (Red)**; shines on *Fast Actions*, *Tomes*, *Counter/Control Spells*, and *Combo Engines*.
- **Recommended Foil & Variant Pairing:** `BRUSHED_METAL` + `frame_textless` emphasizes crisp modernist poster edges without muddying flat color blocks.
- **Repeatable Prompt Recipe:** `Minimalist Bauhaus and Swiss modernist flat vector poster symbolizing [SUBJECT], bold interlocking geometric circles, triangles, and bars in cobalt blue, vermilion red, matte black, and bone white, strict asymmetric grid, zero gradients, no text, no typography, 5:7 vertical.`

### Style 05 — Sumi-e Ink & Single-Accent Wash
- **Medium & Era:** Traditional East Asian *suibokuga* / *sumi-e* black pine-soot ink wash on textured *washi* rice paper.
- **Visual Grammar:** Generous negative space, dry-brush velocity strokes, wet ink bleed blooms, and a single electrifying accent slash (vermilion red for Ash, or jade/indigo for other factions).
- **Best-Fit Factions & Card Types:** **Ash (Red)**, **Covenant (Black)**, **Strain (Green)**; ideal for *Haste/Skirmisher Units*, *Fast Combat Tricks*, and *Assassins*.
- **Recommended Foil & Variant Pairing:** `VOID_FOIL` + `frame_textless` lets the obsidian ink strokes gleam while preserving the serene parchment negative space.
- **Repeatable Prompt Recipe:** `Traditional East Asian sumi-e ink wash painting of [SUBJECT] in dynamic motion, expressive dry-brush charcoal calligraphy strokes, atmospheric ink smoke, single dramatic vermilion crimson brushstroke accent, vast textured cream rice paper negative space, full-bleed 5:7, no calligraphy text, no seal stamp.`

### Style 06 — Art Nouveau Gilded Lithograph Poster
- **Medium & Era:** Turn-of-the-century Belle Époque Alphonse Mucha–inspired chromolithography.
- **Visual Grammar:** Sinuous organic whiplash curves, botanical vine borders, celestial halo medallions, muted sage/ochre/rose pastels, and delicate gold-ink contour outlines.
- **Best-Fit Factions & Card Types:** **Strain (Green)**, **Aegis (Yellow)**; excels on *Beasts*, *Mythic Units*, *Transform Cards*, and *Enchantment-style Assets*.
- **Recommended Foil & Variant Pairing:** `ETCHED_GOLD` + `frame_textless` catches the sinuous gilded border filigree and halo ring.
- **Repeatable Prompt Recipe:** `Art Nouveau chromolithograph illustration of [SUBJECT], graceful sinuous ink contours, ornate celestial gold halo medallion, intertwined botanical vines and blossoms in muted sage, antique gold, ivory, and dusty rose, full-bleed 5:7 vertical composition, no text, no lettering.`

### Style 07 — Constructivist / Risograph Halftone Propaganda Print
- **Medium & Era:** 1920s Russian Constructivist poster art printed through modern two-drum Risograph halftone screens.
- **Visual Grammar:** Heroic low-angle diagonal thrust, radiating sunbeam wedges, coarse halftone ink grain, slight misregistration texture, and high-impact crimson/obsidian/cream palette.
- **Best-Fit Factions & Card Types:** **Ash (Red)**, **Parallax (Blue)**; built for *Industrial Units*, *Direct Damage Actions*, *Shrapnel Triggers*, and *Foundry Assets*.
- **Recommended Foil & Variant Pairing:** `BRUSHED_METAL` + standard frame preserves the raw poster grit while lending industrial metallic weight.
- **Repeatable Prompt Recipe:** `Constructivist propaganda poster printed via two-color Risograph halftone of [SUBJECT], heroic low-angle diagonal silhouette, radiating crimson and cream sunburst wedges, industrial gears and smokestacks, tactile coarse screenprint grain, stark black and vermilion ink on warm cream paper, no text, no slogans, 5:7 vertical.`

### Style 08 — 1-Bit Dithered / Retro Pixel-Art CRT
- **Medium & Era:** Late-1980s / early-1990s 16-bit arcade pixel art and dithering viewed through subtle CRT phosphor glow.
- **Visual Grammar:** Deliberate crisp pixel clusters, ordered Bayer dithering gradients, glowing neon cyan/indigo highlights against deep obsidian recesses, and architectural pixel perspective.
- **Best-Fit Factions & Card Types:** **Parallax (Blue)**, **Colorless**; ideal for *Singularity Spells*, *Energy Generators*, *Drones*, and *Digital/Arcane Relics*.
- **Recommended Foil & Variant Pairing:** `PRISM_SHEEN` + `parallax_depth` recreates luminous CRT glass depth and holographic pixel shimmer.
- **Repeatable Prompt Recipe:** `High-craft retro 16-bit pixel art illustration of [SUBJECT], crisp visible pixel clusters, ordered dithering shading, glowing cyan and electric violet arcane energy over deep midnight indigo architecture, subtle CRT scanline ambiance, full-bleed 5:7 vertical, no HUD, no text.`

### Style 09 — Layered Paper-Cut Shadowbox Diorama
- **Medium & Era:** Contemporary backlit multi-plane architectural papercraft and laser-cut shadowbox theater.
- **Visual Grammar:** Distinct stacked matte-paper silhouettes creating tangible foreground/midground/background depth, soft cast drop shadows between cut layers, and warm internal backlighting.
- **Best-Fit Factions & Card Types:** **Strain (Green)**, **Aegis (Yellow)**; extraordinary on *Wilderness Units*, *Tomes*, *Grove/Terrain Assets*, and *Token Generators*.
- **Recommended Foil & Variant Pairing:** `parallax_depth` + `frame_textless` is a signature match—the 3D parallax shader physically separates the cut-paper strata on hover!
- **Repeatable Prompt Recipe:** `Multi-layered paper-cut shadowbox diorama of [SUBJECT], 7 distinct stacked matte cardstock depth planes casting soft realistic shadows, warm golden backlit glow piercing through cut forest foliage and silhouettes, rich emerald, moss, amber, and deep pine palette, full-bleed 5:7 vertical, no text.`

### Style 10 — Gilded Illuminated Manuscript (Gold Leaf & Vellum)
- **Medium & Era:** 13th–14th century Gothic Books of Hours painted in egg tempera, ultramarine lapis lazuli, and burnished gold leaf on calfskin vellum.
- **Visual Grammar:** Flat regal perspective, star-spangled ultramarine skies, burnished gold halos and architecture, and intricate foliate acanthus marginalia framing the central scene.
- **Best-Fit Factions & Card Types:** **Aegis (Yellow)**, **Covenant (Black)**; suited for *Law/Tax Assets*, *Lien/Lockdown Cards*, *Sovereign Units*, and *Tomes*.
- **Recommended Foil & Variant Pairing:** `ETCHED_GOLD` + `frame_textless` brings the burnished gold leaf and starfield to life under tilt lighting.
- **Repeatable Prompt Recipe:** `Medieval illuminated manuscript miniature on aged vellum depicting [SUBJECT], rich lapis lazuli ultramarine sky dotted with gold stars, burnished gold leaf details, crimson and royal blue robes, ornate gothic floral acanthus border marginalia, flat medieval tempera aesthetic, full-bleed 5:7 vertical, no Latin text, no letters.`

### Style 11 — High-Contrast Noir Comic / Inked Graphic Novel
- **Medium & Era:** Mid-20th century hardboiled *Sin City*–style brush-and-india-ink graphic novel art.
- **Visual Grammar:** Brutal binary black-and-white shadow shapes, torrential rain streaks, dramatic chiaroscuro wet-pavement reflections, and one explosive spot-color crimson focal element.
- **Best-Fit Factions & Card Types:** **Ash (Red)**, **Covenant (Black)**; unmatched on *Removal Actions*, *Saboteurs*, *Ambush Units*, and *Black-Market Spells*.
- **Recommended Foil & Variant Pairing:** `VOID_FOIL` + `frame_textless` amplifies the stark black ink contrast and razor-sharp red focal burst.
- **Repeatable Prompt Recipe:** `High-contrast noir graphic novel ink illustration of [SUBJECT], stark pure black shadows and crisp white highlights, heavy india ink brush texture, rain-slicked alley reflections, single explosive spot-color crimson focal blast, zero midtone gray gradients, full-bleed 5:7 vertical, no speech bubbles, no text.`

### Style 12 — 19th-Century Botanical & Anatomical Scientific Plate
- **Medium & Era:** Victorian natural-history folio plates (Ernst Haeckel / Maria Sibylla Merian archival hand-tinted engravings).
- **Visual Grammar:** Centered symmetrical specimen illustration with exposed root/cellular structure, flanked by smaller anatomical cross-sections and spore studies on spotless cream archival paper.
- **Best-Fit Factions & Card Types:** **Strain (Green)**, **Parallax (Blue)**; tailored to *Mutating Units*, *Spore/Flora Cards*, *Transformation Chains*, and *Bio-Alchemy Actions*.
- **Recommended Foil & Variant Pairing:** `BRUSHED_METAL` + standard frame retains scientific plate clarity with a subtle museum-glass sheen.
- **Repeatable Prompt Recipe:** `19th-century Victorian botanical and anatomical scientific illustration plate of [SUBJECT], hyper-detailed hand-tinted watercolor and fine ink engraving on clean cream archival paper, symmetrical central specimen with exposed roots and smaller surrounding cross-section diagrams, no text, no Latin labels, no numbers, full-bleed 5:7 vertical.`

### Style 13 — Surrealist Double-Exposure / Silver-Gelatin Darkroom Collage
- **Medium & Era:** 1920s–1930s Man Ray–era monochrome silver-gelatin darkroom photomontage and surrealist double exposure.
- **Visual Grammar:** Ghostly translucent profile silhouette containing impossible Escher-like staircases, clockwork gears, and deep-space nebulae in atmospheric silver-gray grain.
- **Best-Fit Factions & Card Types:** **Covenant (Black)**, **Parallax (Blue)**; ideal for *Discard/Mill Actions*, *Phantoms*, *Memory/Impulse Spells*, and *Soul-Drain Effects*.
- **Recommended Foil & Variant Pairing:** `VOID_FOIL` + `parallax_depth` creates an eerie floating darkroom-negative depth illusion.
- **Repeatable Prompt Recipe:** `Surrealist monochrome silver-gelatin darkroom double-exposure photography of [SUBJECT], ghostly translucent silhouette filled with impossible staircases, celestial starfields, and delicate antique clockwork gears, fine analog film grain, luminous silver highlights and deep velvet blacks, full-bleed 5:7 vertical, no text.`

### Style 14 — Byzantine Gold-Leaf & Tempera Icon
- **Medium & Era:** Eastern Roman / Byzantine egg-tempera wood-panel iconography with tooled gold-leaf background.
- **Visual Grammar:** Frontal solemn hieratic posture, elongated reverent proportions, crackled aged varnish (*craquelure*), hammered gold-leaf halo, and warm ochre/burgundy vestments.
- **Best-Fit Factions & Card Types:** **Covenant (Black)**, **Aegis (Yellow)**; tailor-made for *Pactkeepers*, *Clerics*, *Martyrs*, and *Ancient Relics*.
- **Recommended Foil & Variant Pairing:** `ETCHED_GOLD` + `frame_textless` makes the hammered gold-leaf panel shimmer authentically like a museum icon.
- **Repeatable Prompt Recipe:** `Authentic Byzantine egg-tempera icon painted on an aged wooden panel depicting [SUBJECT], solemn frontal hieratic pose, crackled hammered gold-leaf background with embossed halo pattern, deep burgundy, ochre, and umber robes, fine aged craquelure patina, full-bleed 5:7 vertical, no Greek text, no inscriptions.`

### Style 15 — Carved Bas-Relief / Weathered Stone & Bronze Sculpture
- **Medium & Era:** Classical architectural temple frieze carved in weathered dark slate and verdigris-patinated bronze.
- **Visual Grammar:** Sculptural high-relief forms emerging from fractured masonry, raking side-light emphasizing chiseled recesses, moss/verdigris oxidation accents, and monumental weight.
- **Best-Fit Factions & Card Types:** **Aegis (Yellow)**, **Colorless**; ideal for *Defenders*, *Walls*, *Fortress Assets*, and *Ancient Constructs*.
- **Recommended Foil & Variant Pairing:** `BRUSHED_METAL` + `parallax_depth` catches the bronze highlights and gives the carved stone physical depth.
- **Repeatable Prompt Recipe:** `Ancient carved stone bas-relief frieze sculpture of [SUBJECT], high-relief figures chiseled from dark weathered slate with oxidized verdigris bronze shields and armor accents, dramatic raking directional lighting, fractured temple stone cracks, full-bleed 5:7 vertical, no carved text, no runes.`

### Style 16 — Bleed Watercolor & Splatter Ink
- **Medium & Era:** Contemporary expressive wet-on-wet watercolor pigment bleed paired with kinetic splatter ink.
- **Visual Grammar:** Explosive chromatic blooms (magenta, saffron, violet, teal), organic paper-tooth granulation, crisp ink focal anchoring at the explosion's heart, and breathing white cold-press margins.
- **Best-Fit Factions & Card Types:** **Ash (Red)**, **Multicolor Set 2 Hybrids**; shines on *Cataclysmic Board Wipes*, *Alchemical Spells*, and *Impulse Draw Actions*.
- **Recommended Foil & Variant Pairing:** `PRISM_SHEEN` + `frame_textless` amplifies the iridescent pigment blooms across the entire card canvas.
- **Repeatable Prompt Recipe:** `Expressive wet-on-wet watercolor and splatter ink illustration of [SUBJECT], explosive iridescent pigment plumes in crimson, saffron gold, violet, and indigo bleeding organically across textured cold-press watercolor paper, crisp dark ink focal contours, dynamic paint droplets, full-bleed 5:7 vertical, no text.`

### Style 17 — Op-Art / Sacred-Geometry Kinetic Linework
- **Medium & Era:** 1960s Bridget Riley / Victor Vasarely Optical Art merged with sacred-geometry esoteric drafting.
- **Visual Grammar:** Hypnotic black-and-white moiré contour waves creating optical motion and 3D topographic relief around a glowing crystalline geometric core.
- **Best-Fit Factions & Card Types:** **Parallax (Blue)**, **Colorless**; ideal for *Lockdown/Stasis Assets*, *Counterspells*, *Tesseract Relics*, and *Alternate-Victory Engines*.
- **Recommended Foil & Variant Pairing:** `PRISM_SHEEN` + `parallax_depth` produces an unmistakable hypnotic kinetic refraction on card tilt (with static Reduced-Motion fallback).
- **Repeatable Prompt Recipe:** `Hypnotic Op-Art and sacred geometry linework illustration of [SUBJECT], dense undulating monochrome black-and-white moire contour waves forming an interlocking sacred knot around a glowing cyan crystalline icosahedron core, optical depth illusion, razor-sharp precision, full-bleed 5:7 vertical, no text.`

### Style 18 — Heavy Palette-Knife Expressionist Impasto
- **Medium & Era:** Post-Impressionist / German Expressionist oil painting applied with broad steel palette knives.
- **Visual Grammar:** Thick sculptural ridges of unblended oil pigment, visceral diagonal energy, fiery molten vermilion and burnt ochre colliding against stormy slate-blue strokes.
- **Best-Fit Factions & Card Types:** **Ash (Red)**, **Strain (Green)**; ideal for *Berserkers*, *Apex Attackers*, *Overwhelming Combat Finishers*, and *Siege Units*.
- **Recommended Foil & Variant Pairing:** `ETCHED_GOLD` + `frame_textless` highlights the sculptural oil ridges and ember sparks without obscuring the brushwork.
- **Repeatable Prompt Recipe:** `Heavy palette-knife expressionist impasto oil painting of [SUBJECT], thick sculptural slabs of unblended vermilion, molten orange, burnt sienna, obsidian, and slate-blue oil paint, visceral diagonal brushwork energy, dramatic rim lighting, full-bleed 5:7 vertical composition, no text, no signature.`

---

## 4. Twelve Strictly Non-P2W Purchasable Cosmetics Categories

Aligned with `COSMETICS_STORE_DESIGN.md` (`STORE-1A`, deterministic **Omen Shards** earned via gameplay + optional direct Store purchase, zero lootboxes, zero gameplay advantage):

| # | Category | Showcase Asset | Omen Shard Tier | Positioning | Impl. Complexity | Player Appeal & OMEN Fit |
|---|---|---|---|---|---|---|
| 01 | **Custom Battlefield Playmats / Boards** | [`cosmetic_01_playmat.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_01_playmat.png) | `450–650` Shards | Direct Store + Season Pass Milestone | **Medium** (Client board shader/texture + `EquipCosmetic` slot) | Highest continuous screen presence; transforms the battlefield into obsidian astrolabe slate, foundry iron, or mycelial stone without hurting card contrast. |
| 02 | **Animated & Faction Card Backs / Sleeves** | *(Live in `ThemeManager`)* | `150–300` Shards | Direct Store + Ranked Season Reward | **Low** (Already wired via `COSMETIC_CATEGORY_CARD_BACK`; add shader tier) | Visible in opponent hand, deck pile, and Draft packs; low-friction entry cosmetic with strong faction identity. |
| 03 | **Custom Deck Boxes** | [`cosmetic_03_deck_box.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_03_deck_box.png) | `250–400` Shards | Direct Store + Collection Bundle | **Low** (DeckBuilder/Queue selector icon + per-deck metadata) | Tactile collector pride in DeckBuilder, Bo3 sideboard screen, and pre-match reveal (charred velvet chests, brass lockboxes, bone reliquaries). |
| 04 | **Avatar Portraits & Sculpted Avatar Frames** | [`cosmetic_02_avatar_frame.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_02_avatar_frame.png) | `200–450` Shards | Direct Store + Ranked Tier Flair | **Low–Medium** (Profile/HUD medallion overlay + Server profile field) | High social visibility on match HUD, lobby, and Ranked leaderboard; sculpted brass/gemstone frames pair cleanly with any portrait. |
| 05 | **Emote & Animated Sticker Packs** | [`cosmetic_08_emote_pack.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_08_emote_pack.png) | `200–350` Shards | Direct Store + Battle Pass Track | **Low** (Already wired via `EmoteRegistry` & `COSMETIC_CATEGORY_EMOTE`) | Expressive, sportsmanlike table talk (Plague Doctor tip-of-hat, Mushroom cheer, Aegis salute, Spectral grin); mute-respecting. |
| 06 | **Lethal / Victory Finisher VFX** | [`cosmetic_05_lethal_finisher.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_05_lethal_finisher.png) | `500–750` Shards | Premium Store Flagship + Pass Capstone | **High** (Godot GPU particle/shader sequence + Reduced-Motion static crest) | Memorable climax reward when dealing lethal damage or triggering an alternate victory (Singularity Rift Collapse, Ash Meteor, Pact Seal). |
| 07 | **Custom Attack, Study & Damage Trail VFX** | *(VFX Shader Tier)* | `300–450` Shards | Direct Store + Faction Bundles | **Medium–High** (Godot `CardAnimationController` trail swap + motion fallback) | Frequent micro-delight on every attack arrow, Study pulse, and Shrapnel trigger; strictly respects gameplay clarity and timing budgets. |
| 08 | **Card Borders, Textless Frames & Foil/3D Parallax** | [`cosmetic_07_card_frame.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_07_card_frame.png) | `200–500` Shards | Direct Store + Collector Upgrades | **Low** (Core pipeline shipped in `OMEN-CARD-VARIANTS-001` & `OMEN-TEXTLESS-VARIANTS-001`) | Deepest deck-customization sink; stackable emerald filigree borders, textless frames, 4 WebGL2 foils, and 3D parallax depth. |
| 09 | **Profile Banners, Titles & Rank Flair** | *(Profile UI Asset)* | `150–300` Shards | Battle Pass + Achievement / Direct Store | **Low** (Profile header art + localized title string in `PlayerProfileRecord`) | Identity signaling on match-found splash screens and Tournament Run brackets (e.g., *"Archivist of the Rift"*, *"Covenant Auditor"*). |
| 10 | **Ambient Music & Announcer / Audio Packs** | *(Audio Bus Pack)* | `350–550` Shards | Direct Store + Expansion Launch Pack | **Medium** (Godot `AudioManager` stem swap + volume-normalized OGG assets) | Transforms match atmosphere (cathedral organ, industrial foundry percussion, whispered arcane narrator) strictly client-side. |
| 11 | **Set-Specific Collector Booster Wrappers** | [`cosmetic_06_booster_wrapper.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_06_booster_wrapper.png) | `200–350` Shards | Draft / Sealed Event Pass & Direct Store | **Low–Medium** (Draft/Sealed pack-opening visual skin; zero card-pool impact) | Elevates Draft and 6-Pack Sealed pack-opening ceremonies with gilded obsidian foil wrappers and tactile tear animations. |
| 12 | **Battlefield Desk Relics / Board Pets** | [`cosmetic_04_board_relic.png`](../../Card%20Art/concepts/cosmetics_catalog/cosmetic_04_board_relic.png) | `450–700` Shards | Premium Direct Store + Season Capstone | **Medium–High** (Corner tabletop prop with subtle idle/click animation) | Charming corner-of-board Dark Low Fantasy companion (spinning brass armillary moth-lantern, ticking hourglass, sleeping stone gargoyle) that never obscures cards. |

---

## 5. Reproducible PDF Generation

Both print-ready 150 DPI PDF lookbooks are generated deterministically from the committed PNG showcase assets using Python + Pillow (`PIL`):

```sh
python3 Scripts/build_alt_art_styles_pdf.py
python3 Scripts/build_cosmetics_catalog_pdf.py
```

- Output 1: [`Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf`](OMEN_Alternate_Card_Art_Styles.pdf) (20 pages: Cover + 18-Style Contact-Sheet Index + 18 Dedicated Style Showcase Pages with auto-extracted 5-color artwork palettes).
- Output 2: [`Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf`](OMEN_Purchasable_Cosmetics_Catalog.pdf) (12 pages: Cover + Executive 12-Category Matrix + 8 Dedicated Illustrated Category Showcases + 4-Category Audio/VFX/Identity Spread + Implementation & Economy Roadmap).
