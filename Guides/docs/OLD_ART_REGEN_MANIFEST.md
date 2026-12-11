# OMEN-ART-003 — Old / Legacy Card Art Regeneration Manifest

**Generated:** 2026-12-11 (Phase 1 Triage on `work/omen-art-003`, base `a1ad68c`)  
**Authority:** `Guides/omen_cards.json` (272 cards: 205 `base/`, 67 `set2/`), `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (Dark Low Fantasy standard), `Scripts/artwork_audit.py --strict`.  
**Purpose:** Actionable, batch-prioritized regeneration manifest for parent `generate_image` waves, including ready-to-paste Dark Low Fantasy prompts for **Batch 1 (16 cards)** and **Batch 2 (16 cards)**.

---

## 1. Executive Summary — Exact 272-Card Catalog Audit

All **272** card PNGs (`Card Art/base/` + `Card Art/set2/`) exist, pass `Scripts/artwork_audit.py --strict` (`missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`), and satisfy exact `5:7` aspect ratio.

| Category | `base/` | `set2/` | Total | Action |
|---|---:|---:|---:|---|
| **Total Catalog (`Guides/omen_cards.json`)** | **205** | **67** | **272** | Audited |
| **Excluded — Fresh Modern Dark Low Fantasy (`750×1050`)** | 22 | 0 | **22** | **Skip** (already modern) |
| **Kept — Clean Full-Bleed Existing (`≥500×700`)** | 69 | 42 | **111** | **Keep** (`750×1050`: 37; `700×980`: 68; clean mid-res `595×833`/`505×707`: 6) |
| **Deduplicated Total Needing Regeneration** | **114** | **25** | **139** | **Regenerate in Batches 1–9** |

### Defect Category Breakdown (with Overlaps)

| Defect Category | `base/` | `set2/` | Raw Count | Overlap Notes |
|---|---:|---:|---:|---|
| **1. Legacy Aesthetic Holdovers** | 4 | 0 | **4** | 2 are `750×1050` (`The Book of Blood`, `Doctrine of Order`); 2 overlap Low-Res (`Exalted Pactkeeper` `250×350`, `Infernal Accountant` `245×343`) |
| **2. Near-Duplicate Pairs (7 pairs → 10 targets)** | 7 | 3 | **10** | 4 non-low-res targets (`Forbidden Resurrection` `505×707`, `Living Rampart`, `Funeral Sentinel`, `Defensive Calculation` `700×980`); 6 overlap Low-Res (both members of 3 pairs are `≤250×350`: `Directorate Headquarters`/`The Iron Citadel`, `Infamous Mercenary`/`Insurgent Commander`, `The Progenitor`/`Undying Mutant`) |
| **3. Low-Resolution (`<500×700`)** | 69 | 12 | **81** | Smallest: `Bone Altar` (`190×266`), `Reckless Mercenary` & `Civil Defense Protocol` (`200×280`), `Urban Warfare Manual` (`225×315`), `Ammunition Cache` (`240×336`), 35 at `245×343`, 41 at `250×350` |
| **4. Hard-Edged Letterboxed (`700×980`)** | 15 | 10 | **25** | 15 Set 1 Parallax (Blue) + 10 Set 2 Covenant/Ash (Purple+Red); includes `OMEN-LORE-004` renames (`Accelerated Calibration`, `Field Observer`) |
| **5. Soft-Blurred Gradient Padding (`750×1050`)** | 27 | 0 | **27** | 15 Set 1 Ash (Red) + 12 Set 1 Aegis (Yellow); includes 22 remaining from `OMEN-ART-002` (updated for `OMEN-LORE-004` renames) **+ 5 newly caught Aegis cards** (`Combat Retrofit`, `Directorate Apex Rig`, `Exclusion Order`, `Forced Withdrawal`, `Protective Field`) |

*Deduplicated verification:* `81 (Low-Res) + 25 (Hard-LB) + 27 (Soft-LB) + 2 (non-low-res Legacy) + 4 (non-low-res Near-Dup) = 139` (`22 + 111 + 139 = 272`).

### Excluded Fresh Modern Dark Low Fantasy Cards (22 — Do Not Regenerate)
- **`OMEN-ART-002` Tier 2 (7):** `Anatomy of the Dead`, `Biological Engineering`, `Biology of Warfare`, `Guardian Drone`, `Mobile Fortress`, `Principles of Adaptation`, `Theories of Mutation`.
- **`OMEN-BALANCE-002` (15):** `Ashfront Siegebreaker`, `Bat`, `Cinder Row Breacher`, `Compliance Hold`, `Containment Lockdown`, `Demolition Charge`, `Foreclosure Writ`, `Ledger Audit`, `Ordnance Vanguard`, `Sanctuary Quarantine`, `Scorchline Demolisher`, `Signal Interruption`, `Soul Foreclosure`, `Structural Reclamation`, `Zombie`.

---

## 2. Production Standards & Export Checklist

Every regenerated PNG must satisfy:
1. **Format & Dimensions:** Exact `750×1050` (`5:7` portrait) RGB PNG, full-bleed edge-to-edge (zero white/black/transparent borders, zero blurred letterbox bars, zero card frames/UI chrome/text/watermarks).
2. **Dark Low Fantasy Visual Language:** Expressive painterly brushwork (oil/gouache/charcoal weight), moody chiaroscuro, weathered contemporary-industrial grounding, 70–75% desaturated neutral foundation + 10–15% charged faction accent(s).
3. **Faction Separation (`Guides/OMEN_Visual_Aesthetic_Guidelines.md` §§2–5):**
   - **Parallax (Blue):** Cold 6000–7500K fluorescent glass wards, voyeuristic framing through observation panes, slender instruments, crisp cyan telemetry.
   - **Strain (Green):** Overcast 4500–5200K humid factory/canal skylight, wet scarred chimeric flesh/chitin/moss, intrusive close-medium framing, olive/verdigris + bile-green accents.
   - **Covenant (Purple):** 2200K candlelit tenebrism (60%+ obsidian shadow), formal centered stillness, leather ledgers, crimson sealing wax, dry bone, tarnished silver, bruised plum/amethyst wisps.
   - **Ash (Red):** 1800–2800K backlit combustion/sodium flare through choking black smoke, 8–15° Dutch tilt, kitbashed welded steel/rust, crimson-orange ignition accents (no Trample kaiju framing).
   - **Aegis (Yellow):** 3800–4800K cool floodlit clean brutalist concrete (zero rust/smoke), strict bilateral symmetry / 1-point perspective, chamfered hexagonal armor, pure industrial amber-gold ward-barriers (no orange fire, no medieval gold filigree).
   - **Hybrids:** 70/30 Environment-vs-Subject split per Guidelines §5 (never muddy colour averaging).
4. **QA Gate:** Visually inspect every PNG at full resolution + thumbnail grayscale check before overwriting `Card Art/<set>/<Name>.png`, then run `python3 -B Scripts/artwork_audit.py --strict`.

---

## 3. Prioritized Regeneration Batches (9 Batches — 139 Cards)

| Batch | Count | Focus | Set Split |
|---|---:|---|---|
| **Batch 1** | 16 | Legacy Holdovers (4) + Set 1 Near-Dup Pairs (7) + Worst `<245px` Low-Res Staples (5) | 16 `base/` |
| **Batch 2** | 16 | Set 2 Near-Dup Targets (3) + Set 1 Low-Res Blue & Green `245×343` Flagships (13) | 13 `base/`, 3 `set2/` |
| **Batch 3** | 16 | Set 1 Low-Res Purple/Red/Yellow `245×343` (12) + Blue `250×350` (4) | 16 `base/` |
| **Batch 4** | 16 | Set 1 Low-Res `250×350` Blue (2), Green (6), Purple (4), Red (4) | 16 `base/` |
| **Batch 5** | 16 | Set 1 Low-Res `250×350` Red (3), Yellow (7) + Set 1 Hard-LB Blue Pt. 1 (6) | 16 `base/` |
| **Batch 6** | 15 | Set 1 Hard-LB Blue Pt. 2 (9) + Set 1 Soft-LB Red Pt. 1 (6) | 15 `base/` |
| **Batch 7** | 15 | Set 1 Soft-LB Red Pt. 2 (9) + Set 1 Soft-LB Yellow Pt. 1 (6) | 15 `base/` |
| **Batch 8** | 15 | Set 1 Soft-LB Yellow Pt. 2 (6) + Set 2 Hard-LB Purple+Red Pt. 1 (9) | 6 `base/`, 9 `set2/` |
| **Batch 9** | 14 | Set 2 Hard-LB Pt. 2 (1) + `Universal Compendium` (1) + Set 2 Low-Res Tomes & Hybrids (12) | 1 `base/`, 13 `set2/` |

---

## 4. Batch 1 (16 Cards) — Ready-to-Paste `generate_image` Prompts

> **Shared suffix for every prompt below:** `Vertical 5:7 portrait, full-bleed edge-to-edge dark low fantasy painterly oil-and-gouache illustration, weathered contemporary-industrial realism, moody chiaroscuro, zero borders, zero frames, zero text, zero watermarks.`

### 1. The Book of Blood (`base.MysticalMixology`) — `Card Art/base/The Book of Blood.png`
- **Current:** `750×1050` | **Tags:** `Legacy` | **Faction/Type:** Purple (`{P}{P}`) Tome
- **Prompt:** A heavy cracked oxblood-leather ledger resting open on a dark slate mortuary table, bound with tarnished silver clasps and dripped crimson sealing wax over dry blood-ink clauses, a single tallow candle casting a tight 2200K warm pool against 65% obsidian-violet shadow, faint amethyst incense smoke curling from the spine, formal centered still-life composition, Covenant occult archive aesthetic, no alchemy flasks.

### 2. Doctrine of Order (`base.PathofEnlightenment`) — `Card Art/base/Doctrine of Order.png`
- **Current:** `750×1050` | **Tags:** `Legacy` | **Faction/Type:** Yellow (`{Y}{Y}`) Tome
- **Prompt:** A thick, weathered dark-graphite technical service charter bound in matte composite covers with an embossed hexagonal Aegis consortium seal, resting centered on a clean poured-concrete briefing desk beside a metal security badge and an amber-glowing keycard, crisp cool 4200K architectural overhead floodlight with hard-edged shadows, strict symmetrical top-down angled framing, zero rust, zero medieval monks or fantasy filigree.

### 3. Exalted Pactkeeper (`base.PactAscendant`) — `Card Art/base/Exalted Pactkeeper.png`
- **Current:** `250×350` | **Tags:** `Low-Res, Legacy` | **Faction/Type:** Purple Unit — Demon Occultist (`3`, `4/5`, Drain)
- **Prompt:** A tall, gaunt contemporary-occult demon seated at the head of a subterranean mahogany vault table, wearing a tailored charcoal-wool overcoat draped over pale bone-ridged shoulders and shadowed vestigial horns, long pale fingers pressing a glowing crimson wax seal onto six stacked ledgers, tenebristic Caravaggio chiaroscuro from a shaded brass banker lamp against deep violet-black darkness, amethyst smoke curling from the seals, formal centered portrait.

### 4. Infernal Accountant (`base.InfernalAccountant`) — `Card Art/base/Infernal Accountant.png`
- **Current:** `245×343` | **Tags:** `Low-Res, Legacy` | **Faction/Type:** Purple Unit — Demon Collector (`3`, `2/3`, Debt → Bat)
- **Prompt:** A hunched, spindly subterranean demon clerk in weathered dark vest and tarnished wire-rim spectacles, gaunt claws sliding blackened bone beads across a tarnished iron abacus beneath dim cellar eaves while small shadowy bats flutter out of the deep violet-black rafters behind it, tight 2200K candlelight cutting through obsidian shadow, Covenant archival horror, no cartoonish bright-red devil horns.

### 5. Forbidden Resurrection (`base.ForbiddenResurrection`) — `Card Art/base/Forbidden Resurrection.png`
- **Current:** `505×707` | **Tags:** `Near-Dup` (vs. `Grave Retrieval`) | **Faction/Type:** Purple Action (`3`, Debt 3)
- **Prompt:** Dynamic mid-event freeze-frame inside a cold tiled basement mortuary: a pale, stiff corpse wearing a rumpled damp wool overcoat rising upright off a steel autopsy slab as violet-black smoke unspools from a wax-sealed parchment tag pinned to its lapel, dim practical overhead lamp and a single candle piercing 65% obsidian shadow, no open outdoor graves or digging (distinct from `Grave Retrieval`).

### 6. Bone Altar (`base.BoneAltar`) — `Card Art/base/Bone Altar.png`
- **Current:** `190×266` | **Tags:** `Low-Res` (smallest in catalog) | **Faction/Type:** Purple Asset (`1`)
- **Prompt:** Architectural still-life of a subterranean Covenant cellar alcove: dry bleached ribs and vertebrae inlaid into a worn dark-stone slab polished smooth by decades of ritual use, tarnished silver tokens and dripped plum sealing wax resting on the stone, tight warm 2200K taper-candle light against deep obsidian-violet shadow, stagnant incense haze, formal symmetrical framing.

### 7. Reckless Mercenary (`base.RecklessMercenary`) — `Card Art/base/Reckless Mercenary.png`
- **Current:** `200×280` | **Tags:** `Low-Res` | **Faction/Type:** Red Unit — Human Mercenary (`2`, `3/3`, Debt 3, Blitz, Transform)
- **Prompt:** A scarred, grim street mercenary in mismatched scavenged flak webbing and soot-streaked canvas coat sprinting diagonally across a rain-slicked rubble alley, clutching an improvised short-barreled breacher shotgun, harsh 2200K sodium flare and burning oil-drum backlight cutting through thick black smoke and flying embers, aggressive 12-degree Dutch tilt, Ash Front kinetic frontline framing.

### 8. Civil Defense Protocol (`base.CivilDefenseProtocol`) — `Card Art/base/Civil Defense Protocol.png`
- **Current:** `200×280` | **Tags:** `Low-Res` | **Faction/Type:** Yellow Tome (`Study: {Y}`, creates Shield Station)
- **Prompt:** A crisp, worn Aegis municipal enclave emergency manual with a stark hexagonal hazard-amber chevron emblem on its matte charcoal cover, resting on a brushed gunmetal wall shelf beside an emergency siren switch and an amber ward-status beacon, cool 4200K floodlit brutalist concrete corridor behind, locked-off symmetrical framing, zero rust or smoke.

### 9. Urban Warfare Manual (`base.UrbanWarfareManual`) — `Card Art/base/Urban Warfare Manual.png`
- **Current:** `225×315` | **Tags:** `Low-Res` | **Faction/Type:** Red Tome (`Study: {R}`, creates Ammunition Cache)
- **Prompt:** A battered stack of stapled mimeograph field sheets and hand-drawn street-barricade diagrams spread across a scorched corrugated-iron crate beside a red chalk stencil, spent brass primers, and a dented fuel canister, warm 2400K workshop trouble-lamp glow and drifting soot in a cramped cinder-block basement, slight kinetic diagonal framing, Ash Front improvised insurgency aesthetic.

### 10. Ammunition Cache (`base.AmmunitionCache`) — `Card Art/base/Ammunition Cache.png`
- **Current:** `240×336` | **Tags:** `Low-Res` | **Faction/Type:** Red Asset (`1`)
- **Prompt:** A hidden Ash Front supply stash tucked behind a pried-open rusted coal chute in a soot-blackened brick cellar, revealing welded scrap-steel ammo tins marked with a white-and-crimson chalk chevron, banded magazines, and wrapped incendiary charges, harsh warm 2200K worklamp rim light piercing dusty smoke, gritty weathered iron and flaking rust materiality.

### 11. Directorate Headquarters (`base.DirectorateHeadquarters`) — `Card Art/base/Directorate Headquarters.png`
- **Current:** `245×343` | **Tags:** `Low-Res, Near-Dup` (vs. `The Iron Citadel`) | **Faction/Type:** Yellow Asset (`4`, Command)
- **Prompt:** Interior-to-exterior monumental view of an elevated Aegis brutalist glass-and-concrete operations command atrium overlooking a floodlit enclave plaza: symmetrical tiered gunmetal balconies, crisp hexagonal amber status displays, and cool 4400K architectural searchlights sweeping clean night air, locked-off one-point perspective emphasizing administrative headquarters authority (distinct from exterior fortress gate of `The Iron Citadel`).

### 12. The Iron Citadel (`base.TheIronCitadel`) — `Card Art/base/The Iron Citadel.png`
- **Current:** `245×343` | **Tags:** `Low-Res, Near-Dup` (vs. `Directorate Headquarters`) | **Faction/Type:** Yellow Asset (`2`, Command, Transform form)
- **Prompt:** Towering low-angle exterior view of a monolithic completed Aegis brutalist containment fortress gatehouse: massive chamfered poured-concrete bastions, interlocking hexagonal amber-gold energy ward curtains spanning the sealed heavy blast gate, twin stadium floodlights piercing crisp rain-streaked night air, strict bilateral symmetry, zero rust, imposing armored exterior citadel (distinct from interior HQ of `Directorate Headquarters`).

### 13. Infamous Mercenary (`base.InfamousMercenary`) — `Card Art/base/Infamous Mercenary.png`
- **Current:** `245×343` | **Tags:** `Low-Res, Near-Dup` (vs. `Insurgent Commander`) | **Faction/Type:** Red Unit — Human Mercenary (`2`, `5/4`, Debt 3, Blitz, First Strike; Transform of `Reckless Mercenary`)
- **Prompt:** Solo close-medium action portrait of the hardened, scarred mercenary from `Reckless Mercenary` now heavily outfitted in scorched salvaged ceramic plates and a cracked respirator mask, leaping through a shattered concrete checkpoint barrier with a blazing incendiary carbine, choking black smoke and molten crimson-orange sparks streaking past the lens, 14-degree Dutch tilt, lone-wolf terror (distinct from crowd-leading `Insurgent Commander`).

### 14. Insurgent Commander (`base.InsurgentCommander`) — `Card Art/base/Insurgent Commander.png`
- **Current:** `245×343` | **Tags:** `Low-Res, Near-Dup` (vs. `Infamous Mercenary`) | **Faction/Type:** Red Unit — Human Commander (`3`, `2/3`, Blitz lord)
- **Prompt:** Medium-wide gritty street scene: a weathered Ash Front field organizer in a soot-stained work jacket and canvas webbing standing atop an overturned barricaded van, arm raised pointing forward to rally a surge of rushing street fighters emerging from smoky alleyways behind her, harsh 2200K flickering sodium streetlight and crimson flare glow, 10-degree Dutch tilt, collective revolutionary leadership (distinct from solo `Infamous Mercenary`).

### 15. The Progenitor (`base.TheProgenitor`) — `Card Art/base/The Progenitor.png`
- **Current:** `250×350` | **Tags:** `Low-Res, Near-Dup` (vs. `Undying Mutant`) | **Faction/Type:** Green Unit — Mutant Abomination (`2`, `5/6`, Adapt 2, Regenerate 2, Trample)
- **Prompt:** Massive, towering asymmetrical chimeric abomination bursting upward out of a shattered glass industrial containment vat inside a flooded overgrown machine shop, knotted bone-plated shoulders and branching tendril-musculature scraping the broken skylight rafters, humid 4800K overcast greenish daylight streaming through steam and wet moss, low-angle monumental monster silhouette (distinct from grounded bullet-riddled `Undying Mutant`).

### 16. Undying Mutant (`base.ImmortalMutant`) — `Card Art/base/Undying Mutant.png`
- **Current:** `250×350` | **Tags:** `Low-Res, Near-Dup` (vs. `The Progenitor`) | **Faction/Type:** Green Unit — Mutant Regenerator (`3`, `3/5`, Regenerate 3, Adapt, Trample)
- **Prompt:** Intrusive close-medium portrait of a hulking, hunched human-chimera brawler in torn oil-stained work trousers trudging forward down a rain-slicked concrete drainage culvert, pale bullet-impact dimples visibly knitting closed across wet scarred olive-ochre flesh and stapled chitin plates while spent brass casings scatter on the wet floor, overcast 4800K canal mist, grounded visceral endurance (distinct from towering vat-born `The Progenitor`).

---

## 5. Batch 2 (16 Cards) — Ready-to-Paste `generate_image` Prompts

> **Shared suffix for every prompt below:** `Vertical 5:7 portrait, full-bleed edge-to-edge dark low fantasy painterly oil-and-gouache illustration, weathered contemporary-industrial realism, moody chiaroscuro, zero borders, zero frames, zero text, zero watermarks.`

### 1. Living Rampart (`set2.LivingRampart`) — `Card Art/set2/Living Rampart.png`
- **Current:** `700×980` | **Tags:** `Near-Dup` (vs. `Armored Survivor`) | **Faction/Type:** Green+Yellow Unit — Mutant Guardian (`2`, `1/3`)
- **Prompt:** Hybrid Green+Yellow (70% Aegis cool floodlit concrete barricade environment / 30% Strain focal subject): a massive, broad-shouldered chimeric guardian planted immovable in a narrow concrete choke-point, a heavy salvaged Aegis hexagonal riot shield riveted directly into living chitinous shoulder plates with wet moss-green tissue knitting over chipped ceramic armor and amber ward seams, low-angle immovable wall silhouette (distinct from mobile scout `Armored Survivor`).

### 2. Funeral Sentinel (`set2.FuneralSentinel`) — `Card Art/set2/Funeral Sentinel.png`
- **Current:** `700×980` | **Tags:** `Near-Dup` (vs. `Fallen Guardian`) | **Faction/Type:** Purple+Yellow Unit — Human Sentinel (`2`, `2/2`)
- **Prompt:** Hybrid Purple+Yellow (70% Aegis monolithic brutalist cenotaph hall / 30% Covenant vigil): a motionless armored Aegis watchman standing at attention beside a tall inscribed black-stone memorial ledger draped in heavy mourning wool, holding an amber-rimmed baton while faint violet incense smoke rises from a brass brazier at his boots, strict locked-off eye-level symmetry, solemn living custodian (distinct from ghostly/fallen `Fallen Guardian`).

### 3. Defensive Calculation (`set2.DefensiveCalculation`) — `Card Art/set2/Defensive Calculation.png`
- **Current:** `700×980` | **Tags:** `Near-Dup` (vs. `Combat Intelligence Center`) | **Faction/Type:** Blue+Yellow Fast Action (`2`)
- **Prompt:** Hybrid Blue+Yellow dynamic Action freeze-frame: close-up over a Parallax analyst's gloved hands rapidly plotting crisp cyan trajectory arcs across a cracked glass tactical pane while through the window below, an Aegis hexagonal amber ward-shield snaps into place mid-impact to deflect incoming shrapnel, cold 6500K optical glare clashing with sharp 3000K amber shield flash, kinetic split-second intervention (distinct from wide room Asset `Combat Intelligence Center`).

### 4. Oracle of Singularity (`base.OracleofSingularity`) — `Card Art/base/Oracle of Singularity.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Blue Unit — Machine Oracle (`2`, `4/5`, Evasive; Transform of `Probability Engine`)
- **Prompt:** A tall, slender, uncanny arcane-scientific machine entity suspended slightly above a dark tiled calibration chamber: concentric brushed-aluminium measurement rings, etched quartz prisms, and exposed copper-wire bundles orbiting a central cold cyan optical aperture that casts split, disagreeing reflections across cracked observation glass, sterile 6500K clinical fluorescent chiaroscuro, Parallax Institute aesthetic.

### 5. Prediction Terminal (`base.PredictionTerminal`) — `Card Art/base/Prediction Terminal.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Blue Asset (`1`)
- **Prompt:** A weathered beige-and-charcoal Parallax analog-digital telemetry console in a dim tiled corridor, cold cyan oscilloscope waveform glowing on a recessed CRT glass screen while ribbons of thermal printout paper spool onto the floor, voyeuristic off-center framing viewed partially through a narrow glass doorway, sterile 6500K clinical lighting and deep slate shadows.

### 6. Predictive Drone (`base.PredictiveDrone`) — `Card Art/base/Predictive Drone.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Blue Unit — Machine Analyst (`3`, `2/3`, Evasive, Forecast 2)
- **Prompt:** A slender, asymmetrical Parallax laboratory reconnaissance prototype hovering silently in a sterile tiled hospital corridor, fragile exposed copper cabling, delicate articulated sensor arms, and multi-aperture glass optical lenses rotating toward a closed numbered specimen door, cold 6500K fluorescent reflections and a crisp narrow cyan telemetry beam, zero heavy Aegis armor plating.

### 7. Principles of Prediction (`base.PrinciplesofPrediction`) — `Card Art/base/Principles of Prediction.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Blue Tome (`Study: {B}`, creates Prediction Terminal)
- **Prompt:** A worn slate-grey spiral-bound Parallax calibration manual lying open on a brushed aluminium lab bench beside three tarnished analog chronometers showing slightly mismatched times and a cracked quartz lens, cold 6500K backlit X-ray viewer casting crisp ice-blue highlights across handwritten discrepancy tables and deep charcoal shadow.

### 8. Probability Engine (`base.ProbabilityEngine`) — `Card Art/base/Probability Engine.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Blue Asset (`2`, Transform → `Oracle of Singularity`)
- **Prompt:** An intricate floor-mounted Parallax arcane-scientific apparatus inside a quiet subterranean vault: stacked brass mechanical relays, concentric calibration dials, and etched quartz prisms wired to flickering cyan oscilloscope tubes, framed voyeuristically through reinforced observation glass, cold 6500K clinical light, grounded precursor machinery to `Oracle of Singularity`.

### 9. Singularity Protocol (`base.SingularityProtocol`) — `Card Art/base/Singularity Protocol.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Blue Asset (`5`)
- **Prompt:** A high-security Parallax subterranean containment chamber viewed through hairline-cracked reinforced observation glass: heavy articulated aluminium emitter arms aimed inward at a suspended, violently refracting cold blue-white spatial fracture that bends the tiled walls around it, austere 7000K fluorescent light and crisp cyan telemetry glare, tense scientific hubris.

### 10. The Unified Theorem (`base.TheTheoryofEverything`) — `Card Art/base/The Unified Theorem.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Blue Asset (`5`, alternate victory at 15 `{B}`)
- **Prompt:** A vast, shadowy Parallax archive chamber dominated by three overlapping suspended glass schematic panes covered in dense geometric diagrams, concentric eye-reticles, and chalk-white equations that physically align into a single luminous ice-blue refractive convergence point in midair, cold 6500K projector beam cutting through dry dust motes, deep slate-navy shadow mass.

### 11. Apex Predator (`base.ApexPredator`) — `Card Art/base/Apex Predator.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Green Unit — Beast Predator (`4`, `6/6`, Killer, Trample, Regenerate 2)
- **Prompt:** A massive, asymmetrical scarred chimeric apex beast crouching low atop rain-slicked concrete canal pilings beneath a rusted industrial bridge, jagged bone-spurs protruding from knotted wet olive-umber musculature, pale predatory eyes catching overcast 4800K greenish skylight and drainage mist, hanging vines and dark canal water below, intrusive low-angle framing.

### 12. Applied Regeneration (`base.AppliedRegeneration`) — `Card Art/base/Applied Regeneration.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Green Tome (`Study: {G}`, creates Incubation Pod)
- **Prompt:** A stained, oil-smudged grey-zone field clinic binder propped open on a damp corroded workbench beside coiled verdigris copper tubing, surgical staples, and glass ampoules of pale bile-green culture, humid 4800K overcast skylight filtering through cracked factory glass onto wet concrete and creeping moss, Strain mutual-aid grit.

### 13. Encyclopedia of Mutations (`base.EncyclopediaofMutations`) — `Card Art/base/Encyclopedia of Mutations.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Green Tome (`Study: {G}`, creates Mutagenic Serum)
- **Prompt:** A thick, weathered cloth-bound anatomical field catalog lying open on a wet mossy concrete ledge, showing detailed ink sketches of chimeric ribcages and branching tissue spirals pinned beside dried bone-spur specimens and a glass vial of murky greenish serum, overcast 4800K humid industrial daylight, tactile wet concrete and raw umber tones.

### 14. Incubation Pod (`base.IncubationPod`) — `Card Art/base/Incubation Pod.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Green Asset (`1`)
- **Prompt:** A repurposed industrial steel-and-glass recovery vat inside a dim humid Strain basement clinic, warm condensation beading down the cloudy glass while coiled verdigris copper heating pipes and hanging tarps frame a shadowy healing chimeric silhouette inside, soft sickly yellow-green internal glow against 4800K overcast skylight and wet concrete.

### 15. Symbiotic Colony (`base.SymbioticColony`) — `Card Art/base/Symbiotic Colony.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Green Asset (`2`)
- **Prompt:** A lived-in underground Strain shelter ward inside a flooded former factory: glowing pale-olive mycelial threads and living root-tendrils spreading across wet cracked concrete between improvised steel cots, linking weathered sleepers beneath hanging damp canvas tarps, humid 4800K skylight mist, quiet unsettling biological mutual-aid atmosphere.

### 16. The Perfect Organism (`base.ThePerfectOrganism`) — `Card Art/base/The Perfect Organism.png`
- **Current:** `245×343` | **Tags:** `Low-Res` | **Faction/Type:** Green Unit — Aberration Chimera (`6`, `7/7`, Trample, Regenerate 2)
- **Prompt:** Monumental low-angle view of a towering, dreadfully evolved chimeric aberration standing waist-deep in a flooded urban canal basin among crumbling concrete bridge pilings, dense overlapping plates of fused scar-bone, wet chitin, and knotted muscle breaking the skyline against overcast 4800K storm-grey mist and drifting spores, mossy verdigris and muted bile-ochre accents.

---

## 6. Batches 3–9 — Complete Prioritized Card Schedule (107 Remaining Cards)

### Batch 3 (16 cards — Set 1 Low-Res `245×343` Purple/Red/Yellow + `250×350` Blue)
| # | Card ID | Card Name | Path | Size | Faction | Type | Tags |
|---:|---|---|---|---|---|---|---|
| 1 | `base.AltarofAscension` | Altar of Ascension | `Card Art/base/Altar of Ascension.png` | 245×343 | Purple | Asset | Low-Res |
| 2 | `base.CreditorofSouls` | Creditor of Souls | `Card Art/base/Creditor of Souls.png` | 245×343 | Purple | Unit | Low-Res |
| 3 | `base.EconomyofSouls` | Economy of Souls | `Card Art/base/Economy of Souls.png` | 245×343 | Purple | Asset | Low-Res |
| 4 | `base.KeeperoftheDead` | Keeper of the Dead | `Card Art/base/Keeper of the Dead.png` | 245×343 | Purple | Unit | Low-Res |
| 5 | `base.PactKeeper` | Pact Keeper | `Card Art/base/Pact Keeper.png` | 245×343 | Purple | Unit | Low-Res |
| 6 | `base.ScriptureoftheDeparted` | Scripture of the Departed | `Card Art/base/Scripture of the Departed.png` | 245×343 | Purple | Tome | Low-Res |
| 7 | `base.TheUnhallowed` | The Unhallowed | `Card Art/base/The Unhallowed.png` | 245×343 | Purple | Unit | Low-Res |
| 8 | `base.BorrowedVictory` | Burn the Barricades | `Card Art/base/Burn the Barricades.png` | 245×343 | Red | Action | Low-Res |
| 9 | `base.ChainReaction` | Chain Reaction | `Card Art/base/Chain Reaction.png` | 245×343 | Red | Asset | Low-Res |
| 10 | `base.EmergencyOverdrive` | Overdrawn Grid | `Card Art/base/Overdrawn Grid.png` | 245×343 | Red | Action | Low-Res |
| 11 | `base.BarrierEngineer` | Barrier Engineer | `Card Art/base/Barrier Engineer.png` | 245×343 | Yellow | Unit | Low-Res |
| 12 | `base.CitadelConstructionSite` | Citadel Construction Site | `Card Art/base/Citadel Construction Site.png` | 245×343 | Yellow | Asset | Low-Res |
| 13 | `base.AdvancedCognitiveTheory` | Advanced Cognitive Theory | `Card Art/base/Advanced Cognitive Theory.png` | 250×350 | Blue | Tome | Low-Res |
| 14 | `base.NeuralCollective` | Neural Collective | `Card Art/base/Neural Collective.png` | 250×350 | Blue | Unit | Low-Res |
| 15 | `base.NeuralAscendant` | Neural Savant | `Card Art/base/Neural Savant.png` | 250×350 | Blue | Unit | Low-Res |
| 16 | `base.QuantumEngineer` | Quantum Engineer | `Card Art/base/Quantum Engineer.png` | 250×350 | Blue | Unit | Low-Res |

### Batch 4 (16 cards — Set 1 Low-Res `250×350` Blue, Green, Purple & Red)
| # | Card ID | Card Name | Path | Size | Faction | Type | Tags |
|---:|---|---|---|---|---|---|---|
| 1 | `base.RealityShaper` | Reality Shaper | `Card Art/base/Reality Shaper.png` | 250×350 | Blue | Unit | Low-Res |
| 2 | `base.RecursivePrediction` | Recursive Prediction | `Card Art/base/Recursive Prediction.png` | 250×350 | Blue | Asset | Low-Res |
| 3 | `base.EvolutionaryOverseer` | Ascendant Cultivator | `Card Art/base/Ascendant Cultivator.png` | 250×350 | Green | Unit | Low-Res |
| 4 | `base.EvolutionaryIncubator` | Evolutionary Incubator | `Card Art/base/Evolutionary Incubator.png` | 250×350 | Green | Asset | Low-Res |
| 5 | `base.LivingEcosystem` | Living Ecosystem | `Card Art/base/Living Ecosystem.png` | 250×350 | Green | Asset | Low-Res |
| 6 | `base.PatientOmega` | Patient Omega | `Card Art/base/Patient Omega.png` | 250×350 | Green | Unit | Low-Res |
| 7 | `base.RecoveredAberration` | Reconstituted Specimen | `Card Art/base/Reconstituted Specimen.png` | 250×350 | Green | Unit | Low-Res |
| 8 | `base.TheFinalEvolution` | The Final Evolution | `Card Art/base/The Final Evolution.png` | 250×350 | Green | Asset | Low-Res |
| 9 | `base.SoulPainter` | Soul Sculptor | `Card Art/base/Soul Sculptor.png` | 250×350 | Purple | Unit | Low-Res |
| 10 | `base.Deathbringer` | Sworn Executioner | `Card Art/base/Sworn Executioner.png` | 250×350 | Purple | Unit | Low-Res |
| 11 | `base.TheEndlessFuneral` | The Endless Funeral | `Card Art/base/The Endless Funeral.png` | 250×350 | Purple | Asset | Low-Res |
| 12 | `base.TheForbiddenTestament` | The Forbidden Testament | `Card Art/base/The Forbidden Testament.png` | 250×350 | Purple | Tome | Low-Res |
| 13 | `base.WeaponsDevelopmentFacility` | Clandestine Ordnance Shop | `Card Art/base/Clandestine Ordnance Shop.png` | 250×350 | Red | Asset | Low-Res |
| 14 | `base.DoomsdayArsenal` | Doomsday Arsenal | `Card Art/base/Doomsday Arsenal.png` | 250×350 | Red | Asset | Low-Res |
| 15 | `base.ImprovisedDemolitions` | Improvised Demolitions | `Card Art/base/Improvised Demolitions.png` | 250×350 | Red | Tome | Low-Res |
| 16 | `base.NotoriousRaiders` | Notorious Raiders | `Card Art/base/Notorious Raiders.png` | 250×350 | Red | Fast Unit | Low-Res |

### Batch 5 (16 cards — Set 1 Low-Res `250×350` Red/Yellow + Set 1 Hard-LB Blue Pt. 1)
| # | Card ID | Card Name | Path | Size | Faction | Type | Tags |
|---:|---|---|---|---|---|---|---|
| 1 | `base.VeteranHitTeam` | Veteran Breach Cell | `Card Art/base/Veteran Breach Cell.png` | 250×350 | Red | Unit | Low-Res |
| 2 | `base.WarEconomy` | War Economy | `Card Art/base/War Economy.png` | 250×350 | Red | Asset | Low-Res |
| 3 | `base.WarStrategist` | War Strategist | `Card Art/base/War Strategist.png` | 250×350 | Red | Unit | Low-Res |
| 4 | `base.AegisMarshal` | Aegis Marshal | `Card Art/base/Aegis Marshal.png` | 250×350 | Yellow | Unit | Low-Res |
| 5 | `base.AegisHighCommander` | Aegis Sector Director | `Card Art/base/Aegis Sector Director.png` | 250×350 | Yellow | Unit | Low-Res |
| 6 | `base.BarrierRecyclingSystem` | Barrier Recycling System | `Card Art/base/Barrier Recycling System.png` | 250×350 | Yellow | Asset | Low-Res |
| 7 | `base.LogisticsCoordinator` | Logistics Coordinator | `Card Art/base/Logistics Coordinator.png` | 250×350 | Yellow | Unit | Low-Res |
| 8 | `base.Citadel` | Mobile Bulwark | `Card Art/base/Mobile Bulwark.png` | 250×350 | Yellow | Unit | Low-Res |
| 9 | `base.ProtectiveEngineering` | Protective Engineering | `Card Art/base/Protective Engineering.png` | 250×350 | Yellow | Tome | Low-Res |
| 10 | `base.ShieldStation` | Shield Station | `Card Art/base/Shield Station.png` | 250×350 | Yellow | Asset | Low-Res |
| 11 | `base.AbsoluteUnderstanding` | Absolute Understanding | `Card Art/base/Absolute Understanding.png` | 700×980 | Blue | Action | Hard-LB |
| 12 | `base.AcceleratedLearning` | Accelerated Calibration | `Card Art/base/Accelerated Calibration.png` | 700×980 | Blue | Fast Action | Hard-LB |
| 13 | `base.KnowledgeHarvester` | Cognitive Converter | `Card Art/base/Cognitive Converter.png` | 700×980 | Blue | Unit | Hard-LB |
| 14 | `base.CognitiveOverseer` | Cognitive Director | `Card Art/base/Cognitive Director.png` | 700×980 | Blue | Unit | Hard-LB |
| 15 | `base.EnergyConversion` | Cognitive Transduction | `Card Art/base/Cognitive Transduction.png` | 700×980 | Blue | Fast Action | Hard-LB |
| 16 | `base.ExperimentalBreakthrough` | Experimental Breakthrough | `Card Art/base/Experimental Breakthrough.png` | 700×980 | Blue | Action | Hard-LB |

### Batch 6 (15 cards — Set 1 Hard-LB Blue Pt. 2 + Set 1 Soft-LB Red Pt. 1)
| # | Card ID | Card Name | Path | Size | Faction | Type | Tags |
|---:|---|---|---|---|---|---|---|
| 1 | `base.ExperimentalDrone` | Experimental Drone | `Card Art/base/Experimental Drone.png` | 700×980 | Blue | Unit | Hard-LB |
| 2 | `base.JuniorResearcher` | Field Observer | `Card Art/base/Field Observer.png` | 700×980 | Blue | Unit | Hard-LB |
| 3 | `base.NeuralAnalyst` | Neural Analyst | `Card Art/base/Neural Analyst.png` | 700×980 | Blue | Unit | Hard-LB |
| 4 | `base.KnowledgeOverload` | Neural Overload | `Card Art/base/Neural Overload.png` | 700×980 | Blue | Action | Hard-LB |
| 5 | `base.ParallaxEntity` | Parallax Entity | `Card Art/base/Parallax Entity.png` | 700×980 | Blue | Unit | Hard-LB |
| 6 | `base.ResearchLaboratory` | Predictive Research Lab | `Card Art/base/Predictive Research Lab.png` | 700×980 | Blue | Asset | Hard-LB |
| 7 | `base.QuantumReactor` | Quantum Reactor | `Card Art/base/Quantum Reactor.png` | 700×980 | Blue | Asset | Hard-LB |
| 8 | `base.QuantumTechnician` | Quantum Technician | `Card Art/base/Quantum Technician.png` | 700×980 | Blue | Unit | Hard-LB |
| 9 | `base.RealityArchitect` | Reality Architect | `Card Art/base/Reality Architect.png` | 700×980 | Blue | Unit | Hard-LB |
| 10 | `base.NuclearBlast` | Alchemical Cataclysm | `Card Art/base/Alchemical Cataclysm.png` | 750×1050 | Red | Action | Soft-LB |
| 11 | `base.FireAtWill` | Barricade Volley | `Card Art/base/Barricade Volley.png` | 750×1050 | Red | Action | Soft-LB |
| 12 | `base.HitTeam` | Breach Cell | `Card Art/base/Breach Cell.png` | 750×1050 | Red | Unit | Soft-LB |
| 13 | `base.Prick` | Cheap Shot | `Card Art/base/Cheap Shot.png` | 750×1050 | Red | Fast Action | Soft-LB |
| 14 | `base.Stormtrooper` | Cinder Militant | `Card Art/base/Cinder Militant.png` | 750×1050 | Red | Unit | Soft-LB |
| 15 | `base.ExplosiveShot` | Explosive Shot | `Card Art/base/Explosive Shot.png` | 750×1050 | Red | Fast Action | Soft-LB |

### Batch 7 (15 cards — Set 1 Soft-LB Red Pt. 2 + Set 1 Soft-LB Yellow Pt. 1)
| # | Card ID | Card Name | Path | Size | Faction | Type | Tags |
|---:|---|---|---|---|---|---|---|
| 1 | `base.TacticalGenius` | Field Tactician | `Card Art/base/Field Tactician.png` | 750×1050 | Red | Unit | Soft-LB |
| 2 | `base.Prefire` | Incendiary Doctrine | `Card Art/base/Incendiary Doctrine.png` | 750×1050 | Red | Asset | Soft-LB |
| 3 | `base.FlameStrike` | Incendiary Strike | `Card Art/base/Incendiary Strike.png` | 750×1050 | Red | Action | Soft-LB |
| 4 | `base.PuncturingRounds` | Puncturing Rounds | `Card Art/base/Puncturing Rounds.png` | 750×1050 | Red | Fast Action | Soft-LB |
| 5 | `base.AmmoFactory` | Salvage Ordnance Shop | `Card Art/base/Salvage Ordnance Shop.png` | 750×1050 | Red | Asset | Soft-LB |
| 6 | `base.FlameSweep` | Scorched Earth | `Card Art/base/Scorched Earth.png` | 750×1050 | Red | Action | Soft-LB |
| 7 | `base.BlitzRobbers` | Shock Raiders | `Card Art/base/Shock Raiders.png` | 750×1050 | Red | Fast Unit | Soft-LB |
| 8 | `base.Barracks` | Strike Cell Safehouse | `Card Art/base/Strike Cell Safehouse.png` | 750×1050 | Red | Asset | Soft-LB |
| 9 | `base.DeploymentTruck` | Troop Carrier | `Card Art/base/Troop Carrier.png` | 750×1050 | Red | Unit | Soft-LB |
| 10 | `base.ShieldBarrage` | Barrier Discharge | `Card Art/base/Barrier Discharge.png` | 750×1050 | Yellow | Fast Action | Soft-LB |
| 11 | `base.MassUpgrade` | Combat Retrofit | `Card Art/base/Combat Retrofit.png` | 750×1050 | Yellow | Action | Soft-LB *(newly caught)* |
| 12 | `base.OptimalPrimo` | Directorate Apex Rig | `Card Art/base/Directorate Apex Rig.png` | 750×1050 | Yellow | Unit | Soft-LB *(newly caught)* |
| 13 | `base.Dropship` | Dropship | `Card Art/base/Dropship.png` | 750×1050 | Yellow | Unit | Soft-LB |
| 14 | `base.Prohibit` | Exclusion Order | `Card Art/base/Exclusion Order.png` | 750×1050 | Yellow | Fast Action | Soft-LB *(newly caught)* |
| 15 | `base.Disassemble` | Forced Withdrawal | `Card Art/base/Forced Withdrawal.png` | 750×1050 | Yellow | Fast Action | Soft-LB *(newly caught)* |

### Batch 8 (15 cards — Set 1 Soft-LB Yellow Pt. 2 + Set 2 Hard-LB Purple+Red Pt. 1)
| # | Card ID | Card Name | Path | Size | Faction | Type | Tags |
|---:|---|---|---|---|---|---|---|
| 1 | `base.Banish` | Interdiction | `Card Art/base/Interdiction.png` | 750×1050 | Yellow | Fast Action | Soft-LB |
| 2 | `base.OrbitalStrike` | Orbital Strike | `Card Art/base/Orbital Strike.png` | 750×1050 | Yellow | Action | Soft-LB |
| 3 | `base.ProtectiveField` | Protective Field | `Card Art/base/Protective Field.png` | 750×1050 | Yellow | Fast Action | Soft-LB *(newly caught)* |
| 4 | `base.Drone` | Recon Drone | `Card Art/base/Recon Drone.png` | 750×1050 | Yellow | Unit | Soft-LB |
| 5 | `base.Sentry` | Sentry | `Card Art/base/Sentry.png` | 750×1050 | Yellow | Unit | Soft-LB |
| 6 | `base.ShieldDome` | Shield Dome | `Card Art/base/Shield Dome.png` | 750×1050 | Yellow | Fast Action | Soft-LB |
| 7 | `set2.AshenReclaimer` | Ashen Reclaimer | `Card Art/set2/Ashen Reclaimer.png` | 700×980 | Purple+Red | Unit | Hard-LB |
| 8 | `set2.BloodAmmunition` | Blood Ammunition | `Card Art/set2/Blood Ammunition.png` | 700×980 | Purple+Red | Fast Action | Hard-LB |
| 9 | `set2.BloodfireDemolitionist` | Bloodfire Demolitionist | `Card Art/set2/Bloodfire Demolitionist.png` | 700×980 | Purple+Red | Unit | Hard-LB |
| 10 | `set2.Bloodrunner` | Bloodrunner | `Card Art/set2/Bloodrunner.png` | 700×980 | Purple+Red | Unit | Hard-LB |
| 11 | `set2.CrimsonWarmonger` | Crimson Warmonger | `Card Art/set2/Crimson Warmonger.png` | 700×980 | Purple+Red | Unit | Hard-LB |
| 12 | `set2.GravefrontRecruiter` | Gravefront Summoner | `Card Art/set2/Gravefront Summoner.png` | 700×980 | Purple+Red | Unit | Hard-LB |
| 13 | `set2.LastStand` | Last Stand | `Card Art/set2/Last Stand.png` | 700×980 | Purple+Red | Fast Action | Hard-LB |
| 14 | `set2.MassExecution` | Mass Execution | `Card Art/set2/Mass Execution.png` | 700×980 | Purple+Red | Action | Hard-LB |
| 15 | `set2.TheBloodworks` | The Bloodworks | `Card Art/set2/The Bloodworks.png` | 700×980 | Purple+Red | Asset | Hard-LB |

### Batch 9 (14 cards — Set 2 Hard-LB Pt. 2 + `Universal Compendium` + Set 2 Low-Res Tomes & Hybrids)
| # | Card ID | Card Name | Path | Size | Faction | Type | Tags |
|---:|---|---|---|---|---|---|---|
| 1 | `set2.ViolentResurrection` | Violent Resurrection | `Card Art/set2/Violent Resurrection.png` | 700×980 | Purple+Red | Action | Hard-LB |
| 2 | `base.UniversalCompendium` | Universal Compendium | `Card Art/base/Universal Compendium.png` | 250×350 | 5-Color | Tome | Low-Res |
| 3 | `set2.Bioinformatics` | Bioinformatics | `Card Art/set2/Bioinformatics.png` | 245×343 | Blue+Green | Tome | Low-Res |
| 4 | `set2.Necrobiology` | Necrobiology | `Card Art/set2/Necrobiology.png` | 245×343 | Green+Purple | Tome | Low-Res |
| 5 | `set2.LastCredit` | Desperate Bargain | `Card Art/set2/Desperate Bargain.png` | 245×343 | Purple+Red | Action | Low-Res |
| 6 | `set2.DoomsdayCultist` | Doomsday Cultist | `Card Art/set2/Doomsday Cultist.png` | 245×343 | Purple+Red | Unit | Low-Res |
| 7 | `set2.FuneralRites` | Funeral Rites | `Card Art/set2/Funeral Rites.png` | 245×343 | Purple+Yellow | Tome | Low-Res |
| 8 | `set2.OccultSciences` | Occult Sciences | `Card Art/set2/Occult Sciences.png` | 250×350 | Blue+Purple | Tome | Low-Res |
| 9 | `set2.BallisticTheory` | Ballistic Theory | `Card Art/set2/Ballistic Theory.png` | 250×350 | Blue+Red | Tome | Low-Res |
| 10 | `set2.PredictiveDefense` | Predictive Defense | `Card Art/set2/Predictive Defense.png` | 250×350 | Blue+Yellow | Tome | Low-Res |
| 11 | `set2.CombatEvolution` | Combat Evolution | `Card Art/set2/Combat Evolution.png` | 250×350 | Green+Red | Tome | Low-Res |
| 12 | `set2.BiologicalFortification` | Biological Fortification | `Card Art/set2/Biological Fortification.png` | 250×350 | Green+Yellow | Tome | Low-Res |
| 13 | `set2.RitesofRuin` | Rites of Ruin | `Card Art/set2/Rites of Ruin.png` | 250×350 | Purple+Red | Tome | Low-Res |
| 14 | `set2.CombinedArms` | Combined Arms | `Card Art/set2/Combined Arms.png` | 250×350 | Red+Yellow | Tome | Low-Res |
