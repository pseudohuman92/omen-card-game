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

---

## 7. Batches 3–9 (107 Cards) — Ready-to-Paste `generate_image` Prompts

> **Shared suffix for every prompt below:** `Vertical 5:7 portrait, full-bleed edge-to-edge dark low fantasy painterly oil-and-gouache illustration, weathered contemporary-industrial realism, moody chiaroscuro, zero borders, zero frames, zero readable text or words, zero watermarks.`
> **Global guardrails:** No medieval knights, plate armor, or swords; no readable letters/words on books, ledgers, signs, or screens (use abstract illegible ink lines, geometric diagrams, or waveforms only); Set 2 hybrids enforce strict 70/30 Environment-vs-Subject split per `Guides/OMEN_Visual_Aesthetic_Guidelines.md` §5.

### Batch 3 Prompts (16 Cards)

#### 3.1 Altar of Ascension (`base.AltarofAscension`) — `Card Art/base/Altar of Ascension.png`
- **Faction/Type:** Purple Asset (`2`, Transform → `The Unhallowed`)
- **Prompt:** Subterranean Covenant ritual alcove: a heavy dark-basalt altar slab set into damp cellar masonry, three spent crimson wax seals and tarnished silver offering bowls arranged symmetrically around a hairline fissure in the stone glowing faintly with bruised violet-black smoke, tight warm 2200K taper-candlelight against 65% obsidian shadow, ominous precursor to `The Unhallowed`.

#### 3.2 Creditor of Souls (`base.CreditorofSouls`) — `Card Art/base/Creditor of Souls.png`
- **Faction/Type:** Purple Unit — Demon Collector (`4`, `5/5`, Debt 4, Drain, Trample)
- **Prompt:** Towering, imposing contemporary-occult demon debt-collector stepping forward through a narrow subterranean brick archway, wearing a heavy ankle-length charcoal wool greatcoat with tarnished silver ledger-chains hanging from its cuffs, gaunt shadowed visage with dark curved bone-ridges, nearby candle flames bending toward its coat hem as violet-black shadow-wisps curl around its boots, Caravaggio tenebrism.

#### 3.3 Economy of Souls (`base.EconomyofSouls`) — `Card Art/base/Economy of Souls.png`
- **Faction/Type:** Purple Asset (`2`)
- **Prompt:** A dim subterranean Covenant clearinghouse beneath concrete commuter-rail arches: rows of dark mahogany teller desks lit by green-and-brass shaded banker lamps (2200K), stacked leather-bound ledgers tied with oxblood cord, tarnished brass balance scales weighing wax-sealed bone tokens, deep obsidian-violet shadow filling 65% of the vaulted ceiling, formal symmetrical architectural composition.

#### 3.4 Keeper of the Dead (`base.KeeperoftheDead`) — `Card Art/base/Keeper of the Dead.png`
- **Faction/Type:** Purple Unit — Human Necromancer (`4`, `3/5`, Deadly)
- **Prompt:** A composed, pale middle-aged Covenant mortuary archivist in a tailored black wool coat over dark practical attire, standing beside a wall of tarnished brass-and-steel subterranean mortuary drawers, turning an antique brass key in a numbered drawer as faint amethyst-violet mist curls from the seam, warm 2200K handheld lantern light against deep obsidian shadow, formal eye-level portrait.

#### 3.5 Pact Keeper (`base.PactKeeper`) — `Card Art/base/Pact Keeper.png`
- **Faction/Type:** Purple Unit — Demon Occultist (`3`, `2/4`, Transform → `Exalted Pactkeeper`)
- **Prompt:** A gaunt, shadowy contemporary-occult demon broker standing quietly behind a candlelit oak consultation desk, draped in a dark wool coat with tarnished silver clasps, long pale fingers resting patiently beside an open blank ledger with illegible ink lines and a crimson sealing-wax stamp, 65% obsidian-violet shadow, restrained menace before ascending into `Exalted Pactkeeper`.

#### 3.6 Scripture of the Departed (`base.ScriptureoftheDeparted`) — `Card Art/base/Scripture of the Departed.png`
- **Faction/Type:** Purple Tome (`Study: {P}`, creates Bone Altar)
- **Prompt:** An ancient, cracked dark-calfskin funerary codex lying open on a cold subterranean stone ledge beside a small bleached knucklebone and a stub of dripping tallow candle, pages filled with faded illegible ink rubrics and subtle bone-arch geometric sketches (no readable words), tight 2200K candlelight against velvet obsidian-plum shadow, formal centered still-life.

#### 3.7 The Unhallowed (`base.TheUnhallowed`) — `Card Art/base/The Unhallowed.png`
- **Faction/Type:** Purple Unit — Demon Entity (`2`, `5/5`, Deadly, Drain; Transform of `Altar of Ascension`)
- **Prompt:** Monumental, terrifyingly quiet primordial Covenant demon entity rising out of a split basalt altar inside a subterranean vault, elongated skeletal-draped silhouette of tattered obsidian wool and dry bleached bone-ribs wreathed in slow-curling amethyst-violet smoke, dim candle flames guttering low around the floor, formal centered low-angle composition, escalated supernatural dread from `Altar of Ascension`.

#### 3.8 Burn the Barricades (`base.BorrowedVictory`) — `Card Art/base/Burn the Barricades.png`
- **Faction/Type:** Red Action (`3`, Debt 4)
- **Prompt:** Dynamic kinetic freeze-frame of a barricaded urban street intersection erupting in furious combustion: jagged piles of bent rebar, overturned concrete dividers, and torn banners engulfed in roaring 2200K crimson-orange fire as silhouettes of Ash street fighters charge forward through choking black smoke and flying embers, aggressive 12-degree Dutch tilt, raw revolutionary desperation.

#### 3.9 Chain Reaction (`base.ChainReaction`) — `Card Art/base/Chain Reaction.png`
- **Faction/Type:** Red Asset (`4`)
- **Prompt:** Ruined industrial street-corner infrastructure: a ruptured pressurized fuel pipe snaking beneath cracked asphalt and a toppled concrete barrier pylon, igniting a cascading line of secondary orange-crimson blasts and welding-bright sparks down a smoky alley, harsh 2400K backlit combustion cutting through heavy soot and debris dust, diagonal frontline perspective.

#### 3.10 Overdrawn Grid (`base.EmergencyOverdrive`) — `Card Art/base/Overdrawn Grid.png`
- **Faction/Type:** Red Action (`1`, Debt 3)
- **Prompt:** Close dynamic mid-event shot inside a grimy brick municipal substation: improvised heavy jumper cables clamped onto a smoking iron transformer bank, blinding crimson-orange electrical arcs and molten copper sparks blasting outward as rusted circuit breakers blow apart in choking black smoke, 12-degree Dutch tilt, Ash Front desperate sabotage.

#### 3.11 Barrier Engineer (`base.BarrierEngineer`) — `Card Art/base/Barrier Engineer.png`
- **Faction/Type:** Yellow Unit — Human Engineer (`3`, `3/4`)
- **Prompt:** A focused Aegis female technical engineer in matte dark-graphite composite coveralls and tool harness standing beside a modular hexagonal amber ward-emitter mounted on a clean poured-concrete wall, adjusting its recessed amber emitter core with precision calipers, crisp 4200K architectural floodlighting, locked-off eye-level framing, zero rust or smoke.

#### 3.12 Citadel Construction Site (`base.CitadelConstructionSite`) — `Card Art/base/Citadel Construction Site.png`
- **Faction/Type:** Yellow Asset (`2`, Transform → `The Iron Citadel`)
- **Prompt:** Monumental low-angle exterior view of a massive Aegis brutalist fortress gatehouse mid-construction: towering raw poured-concrete piers, dark gunmetal gantry cranes, and half-installed hexagonal amber ward-pylons illuminated by crisp 4400K stadium floodlight cones in clean night air, strict symmetrical one-point perspective, precursor landmark to `The Iron Citadel`.

#### 3.13 Advanced Cognitive Theory (`base.AdvancedCognitiveTheory`) — `Card Art/base/Advanced Cognitive Theory.png`
- **Faction/Type:** Blue Tome (`Study: {B}`, creates Experimental Breakthrough)
- **Prompt:** A thick stack of worn clinical grey binders and loose photocopied schematic sheets spread across a brushed-aluminium Parallax lab table, pages covered in dense illegible geometric diagrams, concentric eye-reticles, and crossed-out abstract waveforms (no readable words), lit by a cold 6500K overhead fluorescent tube and a crisp cyan CRT reflection, voyeuristic angled framing.

#### 3.14 Neural Collective (`base.NeuralCollective`) — `Card Art/base/Neural Collective.png`
- **Faction/Type:** Blue Unit — Human Researcher (`3`, `2/3`)
- **Prompt:** Voyeuristic shot framed through a reinforced observation-room glass window: three calm Parallax researchers in dark charcoal lab coats seated in a row at aging beige-and-aluminium telemetry consoles, slender copper-wire neural headsets linking them to a shared glowing cyan oscilloscope display, sterile 6500K fluorescent light and cold slate shadows.

#### 3.15 Neural Savant (`base.NeuralAscendant`) — `Card Art/base/Neural Savant.png`
- **Faction/Type:** Blue Unit — Human Analyst (`3`, `3/5`; Transform of `Neural Analyst`)
- **Prompt:** Intense off-center portrait of a sleepless, composed Parallax analyst standing inside a mirrored calibration ward, wearing a dark tailored lab coat with slender copper sensor electrodes at her temples, her reflection in the cracked observation glass beside her visibly angled in a disagreeing pose while crisp ice-blue refractive light fractures around her silhouette, sterile 6500K illumination.

#### 3.16 Quantum Engineer (`base.QuantumEngineer`) — `Card Art/base/Quantum Engineer.png`
- **Faction/Type:** Blue Unit — Human Engineer (`3`, `3/5`; Transform of `Quantum Technician`)
- **Prompt:** A seasoned Parallax arcane-optical engineer in heavy insulated dark rubber gloves and dark lab coat standing beside a frost-rimmed brushed-aluminium resonator column, calmly tuning exposed copper-and-quartz coils crackling with restrained cold ice-blue refractive arcs, sterile 6500K fluorescent chiaroscuro, framed partially through a narrow glass lab partition.

---

### Batch 4 Prompts (16 Cards)

#### 4.1 Reality Shaper (`base.RealityShaper`) — `Card Art/base/Reality Shaper.png`
- **Faction/Type:** Blue Unit — Human Architect (`4`, `4/5`, Insight, Evasive; Transform of `Reality Architect`)
- **Prompt:** A tall, austere Parallax architect standing in a sterile tiled hospital corridor whose walls and ceiling tiles are subtly splitting along razor-sharp cold ice-blue refractive seams, his gloved hand resting lightly against a hovering geometric fracture in midair while his shadow falls at an impossible angle, 6500K fluorescent chiaroscuro, voyeuristic off-center framing.

#### 4.2 Recursive Prediction (`base.RecursivePrediction`) — `Card Art/base/Recursive Prediction.png`
- **Faction/Type:** Blue Asset (`3`)
- **Prompt:** A dim Parallax subterranean telemetry room housing a bank of four stacked vintage CRT oscilloscopes and mirror-linked quartz lenses creating an infinite receding hall-of-mirrors reflection of crisp cyan waveforms, thermal paper ribbons curling across cold ceramic floor tiles, dry sterile 6500K lighting, voyeuristic framing through a glass doorway.

#### 4.3 Ascendant Cultivator (`base.EvolutionaryOverseer`) — `Card Art/base/Ascendant Cultivator.png`
- **Faction/Type:** Green Unit — Mutant Scientist (`3`, `2/4`)
- **Prompt:** A resolute, weathered Strain mutant clinic overseer in a battered canvas apron modified over one heavily scarred, chitin-ridged shoulder and elongated clawed forearm, tending living fungal and bone-graft jars along a wet mossy concrete workbench, overcast 4800K humid factory skylight filtering through condensation, intrusive close-medium portrait.

#### 4.4 Evolutionary Incubator (`base.EvolutionaryIncubator`) — `Card Art/base/Evolutionary Incubator.png`
- **Faction/Type:** Green Asset (`2`, Transform → `The Progenitor`)
- **Prompt:** Inside a humid, overgrown former machine shop: a massive reinforced industrial glass tank strapped with corroded verdigris copper coils and riveted iron bands, murky olive-green fluid bubbling around a massive coiled asymmetrical chimeric silhouette pressing a bone-crested limb against the cracked glass, overcast 4800K skylight mist, precursor to `The Progenitor`.

#### 4.5 Living Ecosystem (`base.LivingEcosystem`) — `Card Art/base/Living Ecosystem.png`
- **Faction/Type:** Green Asset (`4`)
- **Prompt:** Wide interior of a flooded, collapsed industrial turbine hall completely reclaimed by Strain biology: thick gnarled roots splitting cracked concrete pillars, wet emerald-olive moss and pulsing bioluminescent pale-green mycelium blanketing rusted machinery and hanging cables, humid 4800K overcast daylight pouring through broken roof skylights, visceral urban-wild reclamation.

#### 4.6 Patient Omega (`base.PatientOmega`) — `Card Art/base/Patient Omega.png`
- **Faction/Type:** Green Unit — Mutant Survivor (`1`, `2/3`, Adapt, Regenerate; Transform of `Patient Zero`)
- **Prompt:** Low-angle close-medium portrait of a formidable, reshaped Strain survivor striding forward out of a burst concrete floodgate tunnel: tattered damp work-jacket hanging from massive asymmetrical bone-armored shoulders, wet scarred olive-ochre skin gleaming in rain and drainage mist, overcast 4800K skylight, escalated resilience from `Patient Zero`.

#### 4.7 Reconstituted Specimen (`base.RecoveredAberration`) — `Card Art/base/Reconstituted Specimen.png`
- **Faction/Type:** Green Unit — Mutant Experiment (`2`, `3/3`, Adapt, Trample)
- **Prompt:** A hulking, lopsided chimeric creature lunging out of a damp concrete drainage corridor, heavy surgical staples and torn hospital restraints snapping free as jagged pale bone-plates burst through wet scarred musculature, corroded iron pipes and hanging tarps encroaching on the frame edges, overcast 4800K humid skylight, visceral Strain body horror.

#### 4.8 The Final Evolution (`base.TheFinalEvolution`) — `Card Art/base/The Final Evolution.png`
- **Faction/Type:** Green Asset (`4`, alternate victory)
- **Prompt:** Monumental low-angle urban vista beneath an overcast 4800K storm-grey sky: three towering, distinct asymmetrical chimeric titans standing unbroken atop moss-covered ruined concrete overpass piers and flooded canal locks, knotted bone-armored silhouettes framed by creeping vines, mist, and wet specular highlights, epic dark low fantasy survival triumph.

#### 4.9 Soul Sculptor (`base.SoulPainter`) — `Card Art/base/Soul Sculptor.png`
- **Faction/Type:** Purple Unit — Human Necromancer (`2`, `2/3`)
- **Prompt:** A quiet, hollow-eyed Covenant woman in a paint-and-ash-smudged black wool coat standing in a candlelit subterranean studio, holding a slender bone-handled brush dripping with bruised violet-crimson pigment as pale spectral smoke rises off a shrouded mortuary form on a dark table before her, Caravaggio 2200K tenebrism against 65% obsidian shadow.

#### 4.10 Sworn Executioner (`base.Deathbringer`) — `Card Art/base/Sworn Executioner.png`
- **Faction/Type:** Purple Unit — Human Assassin (`1`, `2/2`, Deadly, Evasive)
- **Prompt:** A lean, silent Covenant contract-killer emerging from a narrow, pitch-dark tiled subway tunnel alcove, wearing a high-collared black wool overcoat, dark leather gloves gripping a slim matte surgical stiletto, a tarnished brass vault key hanging from his belt beside a crimson wax seal, single distant 2200K sodium bulb carving his sharp silhouette out of deep obsidian-violet shadow.

#### 4.11 The Endless Funeral (`base.TheEndlessFuneral`) — `Card Art/base/The Endless Funeral.png`
- **Faction/Type:** Purple Asset (`4`)
- **Prompt:** Formal centered view down a quiet, candlelit subterranean Covenant chapel-crypt: a heavy dark-oak casket resting on an iron bier with its lid slid partially open, three melted crimson wax seals and faded black mourning ribbons draped over the edges as cold violet-grey smoke drifts silently from within, 65% velvet obsidian shadow, stagnant incense haze.

#### 4.12 The Forbidden Testament (`base.TheForbiddenTestament`) — `Card Art/base/The Forbidden Testament.png`
- **Faction/Type:** Purple Tome (`Study: {P}`, creates Infernal Contract)
- **Prompt:** A weathered, iron-clasped black leather testament resting inside an open heavy antique iron wall-safe, bound with dried oxblood sealing wax and yellowed vellum pages covered in illegible spidery ink signatures (no readable words), tight 2200K candle glow illuminating tarnished brass tumblers and deep plum-obsidian shadow, formal still-life framing.

#### 4.13 Clandestine Ordnance Shop (`base.WeaponsDevelopmentFacility`) — `Card Art/base/Clandestine Ordnance Shop.png`
- **Faction/Type:** Red Asset (`2`, Transform → `Doomsday Arsenal`)
- **Prompt:** Cramped underground Ash Front cooperative machine shop behind riveted iron storm doors: two masked welders in soot-streaked canvas aprons stripping salvaged Aegis equipment into improvised steel breach-mortars on a scarred workbench, fierce 2400K welding-arc sparks and orange forge glow cutting through heavy black smoke, diagonal gritty framing, precursor to `Doomsday Arsenal`.

#### 4.14 Doomsday Arsenal (`base.DoomsdayArsenal`) — `Card Art/base/Doomsday Arsenal.png`
- **Faction/Type:** Red Asset (`2`; Transform of `Clandestine Ordnance Shop`)
- **Prompt:** Vast, smoky subterranean Cinder Row munitions depot packed floor-to-ceiling with welded scrap-steel rocket tubes, stacked crimson-stenciled ordnance crates, and glowing alchemical demolition drums wired to central detonator buses, harsh 2200K molten-orange furnace backlight and drifting embers cutting through choking black smoke, escalated scale from `Clandestine Ordnance Shop`.

#### 4.15 Improvised Demolitions (`base.ImprovisedDemolitions`) — `Card Art/base/Improvised Demolitions.png`
- **Faction/Type:** Red Tome (`Study: {R}`, creates Explosive Shot)
- **Prompt:** Grease-and-soot-stained folded blueprint sheets showing abstract pipe-bomb and structural-breach diagrams (no readable words) spread across a scarred steel workbench beside a taped iron pipe charge, coiled copper wire, red flare sticks, and spilled black powder, harsh 2400K bare workshop bulb and ember-red shadows, kinetic angled still-life.

#### 4.16 Notorious Raiders (`base.NotoriousRaiders`) — `Card Art/base/Notorious Raiders.png`
- **Faction/Type:** Red Fast Unit — Human Raider (`1`, `2/2`, Blitz, Shrapnel; Transform of `Shock Raiders`)
- **Prompt:** Three seasoned Ash Front street raiders in mismatched gas masks, soot-blackened trench coats, and scavenged chest rigs leaping off a burning overturned consortium supply truck with stolen crates and sawed-off shotguns, choking black smoke, red flare glare, and flying shrapnel sparks streaking past the lens, aggressive 14-degree Dutch tilt, escalated from `Shock Raiders`.

---

### Batch 5 Prompts (16 Cards)

#### 5.1 Veteran Breach Cell (`base.VeteranHitTeam`) — `Card Art/base/Veteran Breach Cell.png`
- **Faction/Type:** Red Unit — Human Operative (`2`, `3/3`, First Strike; Transform of `Breach Cell`)
- **Prompt:** A battle-hardened three-person Ash Front breach team in scorched respirator masks, welded shoulder guards, and soot-caked canvas rigs storming through a freshly blown concrete checkpoint hole, lead operative firing a short breacher carbine amid blinding 2200K muzzle flash, choking smoke, and flying rubble, 12-degree Dutch tilt, veteran escalation of `Breach Cell`.

#### 5.2 War Economy (`base.WarEconomy`) — `Card Art/base/War Economy.png`
- **Faction/Type:** Red Asset (`2`)
- **Prompt:** Busy nocturnal Ash Front salvage yard under flickering 2200K sodium lamps and burning oil barrels: insurgent mechanics stripping copper coils, fuel cells, and armored plates from a captured wrecked convoy vehicle and loading them onto hand-carts bound for the street, thick black smoke, flaking rust, gritty diagonal framing.

#### 5.3 War Strategist (`base.WarStrategist`) — `Card Art/base/War Strategist.png`
- **Faction/Type:** Red Unit — Human Strategist (`2`, `2/3`; Transform of `Field Tactician`)
- **Prompt:** A hardened, soot-streaked Ash Front female field commander crouched behind a shattered brick corner barricade with a battered crowbar slung on her back and a glowing handheld radio relay in one hand, gesturing forward across a burning street intersection as street fighters surge past her, fierce 2200K flare rim-light, 10-degree Dutch tilt, escalated from `Field Tactician`.

#### 5.4 Aegis Marshal (`base.AegisMarshal`) — `Card Art/base/Aegis Marshal.png`
- **Faction/Type:** Yellow Unit — Human Guardian (`2`, `3/4`, Reach, Retaliate)
- **Prompt:** A stalwart, weathered Aegis senior containment marshal standing square-shouldered in matte dark-graphite beveled composite armor and open-faced tactical visor helmet, planting a heavy interlocking hexagonal amber-rimmed riot shield in front of a clean floodlit brutalist concrete gate, crisp 4200K architectural lighting, strict upright symmetrical composition, zero rust or smoke.

#### 5.5 Aegis Sector Director (`base.AegisHighCommander`) — `Card Art/base/Aegis Sector Director.png`
- **Faction/Type:** Yellow Unit — Human Commander (`5`, `4/6`, Command)
- **Prompt:** Imposing low-angle portrait of a stern, silver-haired Aegis corporate-security director in a tailored dark-graphite armored coat with subtle machined-bronze collar bars, standing centered on a locked-off glass-and-concrete operations bridge overlooking a grid of floodlit containment enclaves and glowing amber ward-pylons, crisp 4400K lighting, strict bilateral symmetry.

#### 5.6 Barrier Recycling System (`base.BarrierRecyclingSystem`) — `Card Art/base/Barrier Recycling System.png`
- **Faction/Type:** Yellow Asset (`3`)
- **Prompt:** Clean subterranean Aegis engineering hall: a towering symmetrical array of matte-graphite hexagonal ward-capacitors and machined-bronze energy conduits channeling glowing 3000K amber-gold light downward from a ceiling barrier-grid into heavy battery banks, crisp 4200K overhead architectural floodlights on spotless poured concrete, strict one-point perspective.

#### 5.7 Logistics Coordinator (`base.LogisticsCoordinator`) — `Card Art/base/Logistics Coordinator.png`
- **Faction/Type:** Yellow Unit — Human Officer (`3`, `2/3`, Mobilize, Command)
- **Prompt:** A composed Aegis female operations officer in matte charcoal-graphite tactical uniform standing on a clean elevated concrete loading-bay catwalk, holding a ruggedized amber-lit slate tablet while standardized armored transport pallets and shielded patrols move in crisp rhythmic formation below, 4200K floodlights, locked-off architectural verticals.

#### 5.8 Mobile Bulwark (`base.Citadel`) — `Card Art/base/Mobile Bulwark.png`
- **Faction/Type:** Yellow Unit — Machine Defender (`5`, `2/6`, Defender, Reach)
- **Prompt:** Monolithic, heavily armored Aegis six-wheeled composite defense carrier locked into clean city asphalt with massive hydraulic anchor legs deployed, projecting a towering interlocking hexagonal amber-gold ward wall across the entire street width, crisp 4400K floodlight cones cutting clean rain-streaked night air, strict low-angle symmetrical framing, zero rust.

#### 5.9 Protective Engineering (`base.ProtectiveEngineering`) — `Card Art/base/Protective Engineering.png`
- **Faction/Type:** Yellow Tome (`Study: {Y}`, creates Shield Technician)
- **Prompt:** A neat, weathered dark-graphite architectural blueprint binder lying open on a clean brushed-gunmetal drafting table, pages displaying crisp technical cross-sections of hexagonal ward-emitters and beveled barrier pylons (no readable words), beside steel dividers and a glowing amber test prism, cool 4200K overhead desk lamp, strict symmetrical framing.

#### 5.10 Shield Station (`base.ShieldStation`) — `Card Art/base/Shield Station.png`
- **Faction/Type:** Yellow Asset (`1`)
- **Prompt:** A compact, heavy-duty Aegis modular hexagonal ward-emitter kiosk bolted cleanly to a poured-concrete checkpoint curb, recessed 3000K industrial amber-gold emitter panels humming softly against cool 4400K overhead security floodlights in scrubbed night air, strict upright one-point perspective, zero rust or graffiti.

#### 5.11 Absolute Understanding (`base.AbsoluteUnderstanding`) — `Card Art/base/Absolute Understanding.png`
- **Faction/Type:** Blue Action (`7`, Insight 3, Forecast 2)
- **Prompt:** Eerie clinical freeze-frame inside a sealed Parallax observation chamber: three wall-mounted analog clocks suddenly pointing to the exact same alignment as a silent wave of blinding cold ice-blue refractive light fractures across the tiled room, splitting every chair and glass partition into crisp double-exposures, 7000K sterile chiaroscuro, voyeuristic framing through cracked glass.

#### 5.12 Accelerated Calibration (`base.AcceleratedLearning`) — `Card Art/base/Accelerated Calibration.png`
- **Faction/Type:** Blue Fast Action (`1`)
- **Prompt:** Tight off-center close-up of a Parallax technician's gloved fingers turning a knurled brushed-aluminium dial on an aging oscilloscope unit as its cold cyan glass trace snaps from chaotic static into a razor-sharp concentric ring pattern, casting sterile 6500K blue-white bounce light across cracked observation glass and deep slate shadows.

#### 5.13 Cognitive Converter (`base.KnowledgeHarvester`) — `Card Art/base/Cognitive Converter.png`
- **Faction/Type:** Blue Unit — Human Scholar (`2`, `1/3`)
- **Prompt:** A slender, intense Parallax archivist in a dark charcoal lab coat seated before a twin-reel magnetic tape recorder and glowing cyan glass-tube amplifier, transcribing onto a glowing glass slate while faint cold blue-white static arcs jump between copper binding posts, 6500K fluorescent light, voyeuristic framing through a narrow corridor window.

#### 5.14 Cognitive Director (`base.CognitiveOverseer`) — `Card Art/base/Cognitive Director.png`
- **Faction/Type:** Blue Unit — Human Overseer (`5`, `3/5`)
- **Prompt:** Authoritative off-center portrait of an austere senior Parallax female director in a crisp dark slate overcoat and wire-rim glasses, standing behind a floor-to-ceiling observation glass wall while faint cyan telemetry reflections and impossible secondary shadows cross the glass between her and the viewer, cold 6500K clinical chiaroscuro.

#### 5.15 Cognitive Transduction (`base.EnergyConversion`) — `Card Art/base/Cognitive Transduction.png`
- **Faction/Type:** Blue Fast Action (`2`, Insight)
- **Prompt:** Dynamic mid-event close-up inside a dark Parallax calibration bay: a hairline-cracked quartz prism mounted in brushed aluminium suddenly discharging a sharp, restrained lance of cold ice-blue energy down bundled copper cables into a bank of waking glass capacitors, sterile 6500K highlights against deep charcoal-navy shadow.

#### 5.16 Experimental Breakthrough (`base.ExperimentalBreakthrough`) — `Card Art/base/Experimental Breakthrough.png`
- **Faction/Type:** Blue Action (`3`, Forecast 2, Insight)
- **Prompt:** Dramatic clinical freeze-frame of a large mounted Parallax quartz optical lens cracking cleanly down its center, with the left and right fractured halves reflecting two completely different, impossible subterranean rooms glowing in cold 6500K ice-blue refraction, framed by slender aluminium calipers and exposed copper wires in a dark tiled lab.

---

### Batch 6 Prompts (15 Cards)

#### 6.1 Experimental Drone (`base.ExperimentalDrone`) — `Card Art/base/Experimental Drone.png`
- **Faction/Type:** Blue Unit — Machine Experiment (`3`, `1/2`, Forecast, Transform → `Predictive Drone`)
- **Prompt:** A fragile, asymmetrical Parallax laboratory prototype hovering awkwardly in a tiled concrete test corridor: salvaged brushed-aluminium struts, exposed bundled copper and fiber-optic wires, and a single wobbling glass camera lens projecting a narrow crisp cyan telemetry cone, sterile 6500K fluorescent chiaroscuro, raw precursor to `Predictive Drone`.

#### 6.2 Field Observer (`base.JuniorResearcher`) — `Card Art/base/Field Observer.png`
- **Faction/Type:** Blue Unit — Human Researcher (`1`, `1/1`)
- **Prompt:** Voyeuristic portrait of a young, watchful Parallax field observer in a dark hooded weatherproof lab coat and respirator slung at his neck, standing half-concealed behind a frosted glass hospital partition while clutching a weathered clipboard and staring intently at a faint cold cyan glow outside the frame, 6500K clinical lighting, deep slate shadows.

#### 6.3 Neural Analyst (`base.NeuralAnalyst`) — `Card Art/base/Neural Analyst.png`
- **Faction/Type:** Blue Unit — Human Analyst (`3`, `2/3`, Transform → `Neural Savant`)
- **Prompt:** Tight off-center portrait of a strained, exhausted Parallax analyst in a dark unbuttoned lab coat leaning close to a glowing cyan CRT oscilloscope terminal, a thin trickle of dark blood beneath his nose ignored as his eyes reflect branching ice-blue probability curves on the glass, sterile 6500K clinical lighting, precursor to `Neural Savant`.

#### 6.4 Neural Overload (`base.KnowledgeOverload`) — `Card Art/base/Neural Overload.png`
- **Faction/Type:** Blue Action (`4`, Forecast)
- **Prompt:** Visceral psychological freeze-frame inside a cold tiled Parallax observation ward: a silhouetted figure staggering backward clutching their head as the air around them shatters into overlapping cold ice-blue refractive double-images and discordant optical rings, sterile 7000K overhead fluorescent glare against deep charcoal-navy shadow.

#### 6.5 Parallax Entity (`base.ParallaxEntity`) — `Card Art/base/Parallax Entity.png`
- **Faction/Type:** Blue Unit — Alien Entity (`7`, `6/6`, Evasive, Insight 2)
- **Prompt:** Uncanny eldritch-anomalous alien entity pressed close to the far side of a hairline-cracked reinforced Parallax observation glass wall: a tall, slender, shifting humanoid-geometric silhouette whose edges split into three disagreeing translucent refractive echoes, surrounded by concentric optical measurement rings and cold 7000K ice-blue glare, dry sterile dread.

#### 6.6 Predictive Research Lab (`base.ResearchLaboratory`) — `Card Art/base/Predictive Research Lab.png`
- **Faction/Type:** Blue Asset (`2`)
- **Prompt:** Wide voyeuristic interior of a repurposed Parallax teaching-hospital observation ward viewed through a glass partition: rows of aging brushed-aluminium calibration benches, buzzing 6500K fluorescent banks, three mismatched analog wall clocks, and glowing cyan oscilloscope traces cutting through dry slate-grey shadows.

#### 6.7 Quantum Reactor (`base.QuantumReactor`) — `Card Art/base/Quantum Reactor.png`
- **Faction/Type:** Blue Asset (`5`)
- **Prompt:** Tall subterranean Parallax arcane-scientific core chamber: concentric vertical brushed-aluminium rings and bundled copper cables suspending a quiet, violently refracting cold ice-blue spatial distortion between three calibrated optical prisms, sterile 6500K clinical floodlights on ceramic tile walls, austere voyeuristic framing.

#### 6.8 Quantum Technician (`base.QuantumTechnician`) — `Card Art/base/Quantum Technician.png`
- **Faction/Type:** Blue Unit — Human Technician (`3`, `2/4`, Transform → `Quantum Engineer`)
- **Prompt:** Careful medium portrait of a focused Parallax technician in dark insulated rubber gloves and protective glass visor leaning over an open brushed-aluminium housing, delicately adjusting a glowing cyan quartz core with ceramic-tipped forceps, cold 6500K fluorescent light and deep slate shadow, precursor to `Quantum Engineer`.

#### 6.9 Reality Architect (`base.RealityArchitect`) — `Card Art/base/Reality Architect.png`
- **Faction/Type:** Blue Unit — Human Architect (`4`, `3/4`, Insight, Transform → `Reality Shaper`)
- **Prompt:** Off-center portrait of a calm, watchful Parallax architect in a dark charcoal coat standing in a dimly lit tiled stairwell, tracing a gloved fingertip along a faint hairline ice-blue refractive crack floating vertically along a concrete corner seam, sterile 6500K clinical chiaroscuro, grounded precursor to `Reality Shaper`.

#### 6.10 Alchemical Cataclysm (`base.NuclearBlast`) — `Card Art/base/Alchemical Cataclysm.png`
- **Faction/Type:** Red Action (`6`)
- **Prompt:** Apocalyptic urban-industrial freeze-frame: a contested city block erupting upward as an overloaded subterranean arcane-industrial core blasts open the asphalt in a towering pillar of blinding 2400K molten crimson-orange fire, black soot clouds, and shattered concrete girders tumbling through the air, violent 12-degree Dutch tilt, dark low fantasy devastation.

#### 6.11 Barricade Volley (`base.FireAtWill`) — `Card Art/base/Barricade Volley.png`
- **Faction/Type:** Red Action (`2`)
- **Prompt:** Kinetic frontline freeze-frame looking diagonally up at soot-blackened tenement rooftops and an improvised rebar-and-sandbag street barricade as half a dozen silhouetted Ash militants unleash simultaneous blazing 2200K muzzle flashes and tracer streaks down into the smoky avenue below, choking black smoke, flying embers, 14-degree Dutch tilt.

#### 6.12 Breach Cell (`base.HitTeam`) — `Card Art/base/Breach Cell.png`
- **Faction/Type:** Red Unit — Human Operative (`2`, `2/2`, Transform → `Veteran Breach Cell`)
- **Prompt:** Three wiry Ash Front street operatives in worn gas masks, mismatched surplus webbing, and dark canvas jackets crouched tightly beside a concrete perimeter wall in thick flare smoke, one planting a taped demolition charge while another covers the smoky alley with a scavenged carbine, harsh 2200K crimson-orange backlight, 10-degree Dutch tilt, precursor to `Veteran Breach Cell`.

#### 6.13 Cheap Shot (`base.Prick`) — `Card Art/base/Cheap Shot.png`
- **Faction/Type:** Red Fast Action (`1`)
- **Prompt:** Gritty mid-motion freeze-frame from a shadowed tenement alley window: a gloved, soot-stained hand hurling a heavy jagged half-brick and a salvaged iron bolt diagonally down into a smoky street below where sparks erupt off an enemy helmet, harsh 2200K sodium streetlight rim-light, 14-degree Dutch tilt, scrappy street insurgency.

#### 6.14 Cinder Militant (`base.Stormtrooper`) — `Card Art/base/Cinder Militant.png`
- **Faction/Type:** Red Unit — Human Soldier (`1`, `1/1`, Blitz)
- **Prompt:** Close-medium kinetic portrait of a young, soot-cheeked Ash street militant sprinting forward through drifting embers in a tattered surplus canvas jacket and mismatched chest webbing, gripping a scarred carbine with a taped red-capped primer visibly clipped to his collar, 2200K backlit fire glow cutting through black smoke, 12-degree Dutch tilt.

#### 6.15 Explosive Shot (`base.ExplosiveShot`) — `Card Art/base/Explosive Shot.png`
- **Faction/Type:** Red Fast Action (`1`)
- **Prompt:** Intense mid-impact freeze-frame of a taped, improvised alchemical-cordite shell detonating dead-center against a cracked concrete barricade, blasting jagged shards of rusted scrap metal, blinding 2200K molten crimson-orange fire, and choking black smoke violently toward the camera, aggressive 15-degree Dutch tilt.

---

### Batch 7 Prompts (15 Cards)

#### 7.1 Field Tactician (`base.TacticalGenius`) — `Card Art/base/Field Tactician.png`
- **Faction/Type:** Red Unit — Human Strategist (`2`, `1/1`, Transform → `War Strategist`)
- **Prompt:** Focused Ash Front female tactician in a worn canvas work-coat leaning over a cracked concrete culvert map spread across an oil drum in a smoky alley, marking breach vectors with red chalk while two masked militants watch over her shoulder, warm 2200K burning-barrel rim light, 8-degree Dutch tilt, precursor to `War Strategist`.

#### 7.2 Incendiary Doctrine (`base.Prefire`) — `Card Art/base/Incendiary Doctrine.png`
- **Faction/Type:** Red Asset (`3`)
- **Prompt:** A gritty Ash Front staging alcove in a bombed-out brick warehouse: racks of glowing red road-flares, glass bottles of dark alchemical accelerant, and taped shrapnel canisters lined along a scorched iron table beneath a rough stenciled chevron emblem on soot-blackened brick, harsh 2200K flare light and drifting smoke.

#### 7.3 Incendiary Strike (`base.FlameStrike`) — `Card Art/base/Incendiary Strike.png`
- **Faction/Type:** Red Action (`2`)
- **Prompt:** Visceral mid-event freeze-frame of a concentrated torrent of unstable crimson-orange alchemical flame and burning sparks blasting diagonally across a dark industrial street, melting straight through a discarded composite barricade in billowing black smoke and heat shimmer, aggressive 14-degree Dutch tilt, Ash Front destructive fury.

#### 7.4 Puncturing Rounds (`base.PuncturingRounds`) — `Card Art/base/Puncturing Rounds.png`
- **Faction/Type:** Red Fast Action (`1`)
- **Prompt:** Tight kinetic close-up of a gloved, grease-stained hand slamming a weathered steel magazine loaded with gleaming hand-lathed dark-tungsten armor-piercing rounds into a scarred rifle receiver while glowing ember sparks drift across a dimly lit machine-shop bench, 2200K forge rim light, 10-degree Dutch tilt.

#### 7.5 Salvage Ordnance Shop (`base.AmmoFactory`) — `Card Art/base/Salvage Ordnance Shop.png`
- **Faction/Type:** Red Asset (`5`)
- **Prompt:** Bustling subterranean Cinder Row cooperative workshop: scarred concrete bays split between repaired clinic power-generators on one side and glowing 2400K forge-lit presses stamping heavy brass-and-iron cordite shells on the other, hanging chains, choking weld-smoke, and flaking rust, gritty diagonal framing.

#### 7.6 Scorched Earth (`base.FlameSweep`) — `Card Art/base/Scorched Earth.png`
- **Faction/Type:** Red Action (`3`)
- **Prompt:** Wide kinetic street-level freeze-frame of a ruptured fuel trench igniting in a sweeping wall of roaring 2000K crimson-orange fire across a ruined factory boulevard, engulfing rubble, overturned vehicles, and fleeing silhouettes in choking black smoke and swirling ash, violent 12-degree Dutch tilt.

#### 7.7 Shock Raiders (`base.BlitzRobbers`) — `Card Art/base/Shock Raiders.png`
- **Faction/Type:** Red Fast Unit — Human Raider (`1`, `1/1`, Blitz, Transform → `Notorious Raiders`)
- **Prompt:** Two agile Ash Front raiders in soot-stained hoodies, bandanas, and canvas packs vaulting through blinding crimson flare smoke with heavy bolt-cutters to crack open the rear doors of a stalled armored van, harsh 2200K flare backlight and flying sparks, 14-degree Dutch tilt, precursor to `Notorious Raiders`.

#### 7.8 Strike Cell Safehouse (`base.Barracks`) — `Card Art/base/Strike Cell Safehouse.png`
- **Faction/Type:** Red Asset (`3`)
- **Prompt:** Dim interior of a barricaded soot-stained brick tenement basement serving as an Ash Front safehouse: folding cots, stacked salvaged gear rigs, a bare 2200K hanging bulb over a table of maps and gas masks, and faint chalk chevrons on the brick wall beside a reinforced iron stairwell door, drifting dust and ember-warm shadows.

#### 7.9 Troop Carrier (`base.DeploymentTruck`) — `Card Art/base/Troop Carrier.png`
- **Faction/Type:** Red Unit — Machine Transport (`3`, `3/3`, Blitz)
- **Prompt:** Heavy, jagged kitbashed Ash Front assault truck—a scavenged municipal utility chassis encased in welded rusted scrap-steel plates and a spiked iron plow—smashing diagonally through a shattered concrete barrier as masked militants spill out the open rear ramp into thick black smoke and crimson sparks, 12-degree Dutch tilt.

#### 7.10 Barrier Discharge (`base.ShieldBarrage`) — `Card Art/base/Barrier Discharge.png`
- **Faction/Type:** Yellow Fast Action (`1`)
- **Prompt:** Crisp mid-event freeze-frame in a floodlit brutalist concrete hallway: an Aegis armored responder bracing behind his hexagonal amber-gold ward-shield as it violently discharges outward in a razor-sharp geometric shockwave of blinding 3000K amber-gold hexagons, blasting debris back down the corridor, locked-off symmetrical framing, clean air.

#### 7.11 Combat Retrofit (`base.MassUpgrade`) — `Card Art/base/Combat Retrofit.png`
- **Faction/Type:** Yellow Action (`3`)
- **Prompt:** Clean, high-contrast Aegis armory bay under 4400K overhead floodlights: two technicians in matte dark-graphite coveralls snapping fresh, glowing hexagonal amber ward-emitter modules onto the chest armor of a lined-up row of standardized Aegis responders, strict one-point architectural symmetry, bead-blasted titanium and poured concrete, zero rust.

#### 7.12 Directorate Apex Rig (`base.OptimalPrimo`) — `Card Art/base/Directorate Apex Rig.png`
- **Faction/Type:** Yellow Unit — Machine Champion (`6`, `5/5`, Trample, Command)
- **Prompt:** Monumental low-angle portrait of a towering, broad-shouldered Aegis bipedal containment automaton standing immovable in a floodlit brutalist courtyard: heavy 45-degree beveled matte-graphite ceramic armor plates, recessed glowing 3000K industrial amber-gold visor slit, and interlocking hexagonal shield emitters along both forearms, crisp 4400K floodlights, strict bilateral symmetry, zero rust or smoke.

#### 7.13 Dropship (`base.Dropship`) — `Card Art/base/Dropship.png`
- **Faction/Type:** Yellow Unit — Machine Transport (`4`, `2/4`, Evasive, Command)
- **Prompt:** Sleek yet monolithic chamfered-graphite Aegis VTOL containment carrier descending vertically through crisp 4400K volumetric searchlight cones onto a clean concrete landing pad, glowing 3000K amber-gold thruster vents and an open belly ramp deploying symmetrical stenciled Sentry automatons, locked-off low-angle one-point perspective, scrubbed night air.

#### 7.14 Exclusion Order (`base.Prohibit`) — `Card Art/base/Exclusion Order.png`
- **Faction/Type:** Yellow Fast Action (`2`)
- **Prompt:** Stark, locked-off one-point perspective inside a clean brutalist transit corridor: heavy matte-graphite blast doors slamming shut while a rigid, razor-sharp hexagonal 3000K amber-gold containment barrier snaps across the passage, halting a silhouetted figure on the far side under harsh 4400K security floodlights, cold institutional control.

#### 7.15 Forced Withdrawal (`base.Disassemble`) — `Card Art/base/Forced Withdrawal.png`
- **Faction/Type:** Yellow Fast Action (`2`)
- **Prompt:** Crisp symmetrical freeze-frame of a matte-graphite Aegis containment squad executing a disciplined tactical retreat backward through a closing armored concrete bulkhead while twin hexagonal amber ward-pylons flare brightly in front of the threshold to seal the breach, 4400K architectural floodlighting, clean air, zero chaotic tilt.

---

### Batch 8 Prompts (15 Cards)

#### 8.1 Interdiction (`base.Banish`) — `Card Art/base/Interdiction.png`
- **Faction/Type:** Yellow Fast Action (`3`)
- **Prompt:** Locked-off symmetrical freeze-frame at a clean Aegis concrete security turnstile: a trespasser's badge flashing amber-warning light as three overlapping hexagonal 3000K amber-gold containment rings clamp vertically down from ceiling emitters to immobilize the figure in crisp 4400K floodlit stillness, zero rust or smoke.

#### 8.2 Orbital Strike (`base.OrbitalStrike`) — `Card Art/base/Orbital Strike.png`
- **Faction/Type:** Yellow Action (`5`)
- **Prompt:** Monumental locked-off wide shot of a brutalist concrete city sector at night: a single razor-straight, blinding 3000K industrial amber-gold energy column lancing vertically down from the dark upper atmosphere into an unshielded courtyard while surrounding hexagonal amber enclave domes hold firm and intact, crisp 4400K architectural contrast, strict verticals.

#### 8.3 Protective Field (`base.ProtectiveField`) — `Card Art/base/Protective Field.png`
- **Faction/Type:** Yellow Fast Action (`1`)
- **Prompt:** Crisp close-medium freeze-frame on a clean rain-streaked concrete plaza: a kneeling Aegis responder encased inside a tight, hard-edged geodesic dome of interlocking 3000K industrial amber-gold hexagons that cleanly deflects incoming dark metallic shrapnel into bright harmless sparks, 4400K floodlit brutalist walls behind, zero Dutch tilt.

#### 8.4 Recon Drone (`base.Drone`) — `Card Art/base/Recon Drone.png`
- **Faction/Type:** Yellow Unit — Machine Scout (`2`, `2/1`, Evasive)
- **Prompt:** A compact, sealed, hexagonal-armored Aegis surveillance drone with matte dark-graphite beveled casing and a single glowing 3000K amber optical visor gliding silently above a clean row of brutalist concrete T-walls, casting a crisp narrow downward searchlight cone through clean night air, locked-off symmetrical framing (distinct from fragile Parallax `Predictive Drone`).

#### 8.5 Sentry (`base.Sentry`) — `Card Art/base/Sentry.png`
- **Faction/Type:** Yellow Unit — Machine Sentry (`1`, `1/1`, Command)
- **Prompt:** Standardized upright Aegis humanoid security automaton standing rigid at attention beside a clean poured-concrete enclave checkpoint gate: matte ceramic dark-graphite modular armor plates, chamfered broad shoulders, glowing horizontal 3000K amber visor strip, and a compact stun-carbine held diagonally across its chest, crisp 4400K floodlights, strict bilateral symmetry.

#### 8.6 Shield Dome (`base.ShieldDome`) — `Card Art/base/Shield Dome.png`
- **Faction/Type:** Yellow Fast Action (`3`)
- **Prompt:** Sweeping low-angle symmetrical view of a fortified Aegis residential enclave plaza as four perimeter gunmetal pylons lock beams together, erecting a massive, seamless geometric canopy of glowing 3000K amber-gold hexagons arching cleanly overhead against a dark rain-streaked sky, 4400K architectural floodlights on spotless concrete.

#### 8.7 Ashen Reclaimer (`set2.AshenReclaimer`) — `Card Art/set2/Ashen Reclaimer.png`
- **Faction/Type:** Purple+Red Unit — Human Reclaimer (`4`, `3/4`)
- **Prompt:** Hybrid Purple+Red (70% Ash scorched industrial rubble in cooling ember haze / 30% Covenant focal subject): a gaunt, calm Covenant woman in a soot-dusted dark wool overcoat kneeling amid smoldering concrete ruins, placing tarnished brass witness keys and spent brass shells together into an oxblood leather satchel while faint violet-crimson smoke rises from the cooling ash, moody chiaroscuro.

#### 8.8 Blood Ammunition (`set2.BloodAmmunition`) — `Card Art/set2/Blood Ammunition.png`
- **Faction/Type:** Purple+Red Fast Action (`1`)
- **Prompt:** Hybrid Purple+Red dynamic Action close-up (70% Ash scorched workbench & ember haze / 30% Covenant occult ordnance): gloved hands packing dry bleached bone splinters and dripped crimson-plum sealing wax into heavy salvaged brass shotgun shells beside a guttering taper candle, faint violet-black smoke curling off the primed cartridges, diagonal gritty framing.

#### 8.9 Bloodfire Demolitionist (`set2.BloodfireDemolitionist`) — `Card Art/set2/Bloodfire Demolitionist.png`
- **Faction/Type:** Purple+Red Unit — Human Demolitionist (`3`, `3/2`)
- **Prompt:** Hybrid Purple+Red (70% Ash smoky ruined factory alley / 30% Covenant ritualist): a grim, soot-streaked insurgent wearing a draped charcoal coat over scavenged bandoliers, lighting a coiled demolition fuse with a dripping Covenant tallow taper candle as dark crimson-violet sparks and ember smoke flare around his crouched silhouette, slight kinetic tilt.

#### 8.10 Bloodrunner (`set2.Bloodrunner`) — `Card Art/set2/Bloodrunner.png`
- **Faction/Type:** Purple+Red Unit — Human Raider (`1`, `2/1`, Blitz)
- **Prompt:** Hybrid Purple+Red (70% Ash burning street crossfire & black smoke / 30% Covenant marked debtor): a desperate, pale street runner sprinting headlong down a rubble-choked alley in a tattered dark coat with a crimson wax-sealed receipt pinned over his heart and a glowing alchemical breach charge clutched beneath his arm, harsh 2200K firelight clashing with bruised violet shadow-wisps, 12-degree Dutch tilt.

#### 8.11 Crimson Warmonger (`set2.CrimsonWarmonger`) — `Card Art/set2/Crimson Warmonger.png`
- **Faction/Type:** Purple+Red Unit — Human Warmonger (`6`, `5/5`, Blitz)
- **Prompt:** Hybrid Purple+Red (70% Ash burning industrial intersection & choking smoke / 30% Covenant-backed warlord): a tall, intimidating agitator in a tailored oxblood-and-charcoal greatcoat draped over scavenged iron armor plates, raising a flaring incendiary baton in one hand and a wax-sealed Patron ledger in the other while silhouetted street fighters surge behind him, crimson firelight meeting deep plum-obsidian shadows.

#### 8.12 Gravefront Summoner (`set2.GravefrontRecruiter`) — `Card Art/set2/Gravefront Summoner.png`
- **Faction/Type:** Purple+Red Unit — Human Occultist (`2`, `2/2`)
- **Prompt:** Hybrid Purple+Red (70% Ash bombed-out smoky brick cellar / 30% Covenant occultist): a hollow-eyed occultist in a soot-stained black overcoat kneeling beside a chalked ritual ring on rubble-strewn concrete, crimson sealing wax melting beside spent casings as a swarm of dark shadowy bats erupts upward out of violet-crimson smoke into the burning street light above.

#### 8.13 Last Stand (`set2.LastStand`) — `Card Art/set2/Last Stand.png`
- **Faction/Type:** Purple+Red Fast Action (`3`)
- **Prompt:** Hybrid Purple+Red dramatic freeze-frame (70% Ash crumbling burning barricade in roaring ember smoke / 30% Covenant doomed oath): a tight knot of battered, doomed street fighters charging forward out of collapsing smoke and fire with crimson wax-sealed death-pacts trailing from their coats and dark amethyst-crimson wisps curling from their weapons, fierce 12-degree Dutch tilt.

#### 8.14 Mass Execution (`set2.MassExecution`) — `Card Art/set2/Mass Execution.png`
- **Faction/Type:** Purple+Red Action (`4`)
- **Prompt:** Hybrid Purple+Red (70% Ash scorched industrial slaughterhouse vault with ember-lit smoke / 30% Covenant mass sacrifice): a stark, harrowing mid-event ritual as a row of crimson wax-sealed ledgers ignites simultaneously on an iron catwalk, unleashing a violent wave of bruised amethyst smoke and molten crimson fire blasting outward through the dark brick arches.

#### 8.15 The Bloodworks (`set2.TheBloodworks`) — `Card Art/set2/The Bloodworks.png`
- **Faction/Type:** Purple+Red Asset (`3`)
- **Prompt:** Hybrid Purple+Red architectural interior (70% Ash smoky basement munitions foundry with 2200K forge glow / 30% Covenant debt-brokerage): a condemned subterranean workshop where scarred iron ordnance presses stand beside dark mahogany ledger desks lit by brass lamps, stacked demolition charges traded across crimson wax-sealed casualty rosters in drifting violet-black soot.

---

### Batch 9 Prompts (14 Cards)

#### 9.1 Violent Resurrection (`set2.ViolentResurrection`) — `Card Art/set2/Violent Resurrection.png`
- **Faction/Type:** Purple+Red Action (`2`)
- **Prompt:** Hybrid Purple+Red dynamic Action freeze-frame (70% Ash smoking ruined street rubble / 30% Covenant violent necromancy): a decaying, soot-blackened corpse lurching violently upright out of shattered brick and ash, clutching a sparking improvised detonator as bruised amethyst necromantic smoke and molten crimson embers tear off its tattered coat, aggressive 12-degree Dutch tilt.

#### 9.2 Universal Compendium (`base.UniversalCompendium`) — `Card Art/base/Universal Compendium.png`
- **Faction/Type:** 5-Color Neutral Tome (`Study: any color + Forecast 1`)
- **Prompt:** Unaligned dark low fantasy still-life: a thick, heavily weathered neutral charcoal-leather field compendium bound with tarnished iron clasps resting on a raw concrete freight crate, five subtle muted bookmark ribbons (slate-blue, moss-olive, dried-plum, rust-red, muted-amber) protruding from its worn pages beside a neutral brass compass, overcast tungsten chiaroscuro, zero readable words.

#### 9.3 Bioinformatics (`set2.Bioinformatics`) — `Card Art/set2/Bioinformatics.png`
- **Faction/Type:** Blue+Green Tome (`Study: {B} or {G}`)
- **Prompt:** Hybrid Blue+Green still-life (70% Parallax cold 6500K aluminium lab bench & cyan oscilloscope glare / 30% Strain focal subject): a clinical grey ring-binder lying open to illegible cellular-mutation graphs and glass specimen slides while living wet moss-green tendrils and pale mycelium creep across the binder's edge onto the cold steel surface, zero readable words.

#### 9.4 Necrobiology (`set2.Necrobiology`) — `Card Art/set2/Necrobiology.png`
- **Faction/Type:** Green+Purple Tome (`Study: {G} or {P}`)
- **Prompt:** Hybrid Green+Purple still-life (70% Covenant dim 2200K candlelit stone crypt table & obsidian shadow / 30% Strain biological invasion): an aged black-leather anatomical notebook lying open to illegible skeletal diagrams as wet olive moss, pale mycelial threads, and living root-tendrils sprout visibly from between its damp vellum pages beside a dripping candle, zero readable words.

#### 9.5 Desperate Bargain (`set2.LastCredit`) — `Card Art/set2/Desperate Bargain.png`
- **Faction/Type:** Purple+Red Action (`2`, Debt 4)
- **Prompt:** Hybrid Purple+Red dynamic freeze-frame (70% Ash smoky cellar safehouse with ember rim-light / 30% Covenant binding contract): a soot-stained, bandaged insurgent hand gripping a dark quill to sign an illegible vellum promissory note dripping with crimson sealing wax while a pale shadowy gloved hand slides stacked tarnished silver tokens and live primers across the scarred metal table.

#### 9.6 Doomsday Cultist (`set2.DoomsdayCultist`) — `Card Art/set2/Doomsday Cultist.png`
- **Faction/Type:** Purple+Red Unit — Human Cultist (`3`, `3/2`, Blitz)
- **Prompt:** Hybrid Purple+Red (70% Ash smoky alley lit by burning barrels / 30% Covenant fanatical debtor): a gaunt, wild-eyed street zealot in a tattered charcoal coat chalked with cryptic occult sigils, sprinting diagonally forward clutching a smoking crimson-lit alchemical canister while bruised violet smoke trails from wax-sealed strips pinned to his shoulders, 12-degree Dutch tilt.

#### 9.7 Funeral Rites (`set2.FuneralRites`) — `Card Art/set2/Funeral Rites.png`
- **Faction/Type:** Purple+Yellow Tome (`Study: {P} or {Y}`)
- **Prompt:** Hybrid Purple+Yellow still-life (70% Aegis clean poured-concrete memorial plinth under 4200K floodlight / 30% Covenant ceremonial archive): a dark-graphite Aegis service roster bound with black mourning wool and a crimson-plum wax seal resting beside a tarnished amber security badge and a faint curl of violet incense smoke, strict symmetrical framing, zero readable words.

#### 9.8 Occult Sciences (`set2.OccultSciences`) — `Card Art/set2/Occult Sciences.png`
- **Faction/Type:** Blue+Purple Tome (`Study: {B} or {P}`)
- **Prompt:** Hybrid Blue+Purple still-life (70% Covenant dim subterranean archival desk in obsidian shadow / 30% Parallax clinical instrumentation): a cracked oxblood-leather mortuary ledger open to illegible anatomical diagrams illuminated simultaneously by a cold 6500K overhead surgical lens-lamp and a tiny warm 2200K taper candle, brushed-aluminium calipers resting beside a crimson wax seal, zero readable words.

#### 9.9 Ballistic Theory (`set2.BallisticTheory`) — `Card Art/set2/Ballistic Theory.png`
- **Faction/Type:** Blue+Red Tome (`Study: {B} or {R}`)
- **Prompt:** Hybrid Blue+Red still-life (70% Ash scorched steel workshop bench & ember-orange rim light / 30% Parallax optical telemetry): a soot-smudged Parallax trajectory manual open to crisp cyan geometric impact arcs and illegible calculation tables (no readable words), weighted down by a cracked quartz targeting lens and two heavy salvaged tungsten shells, kinetic angled framing.

#### 9.10 Predictive Defense (`set2.PredictiveDefense`) — `Card Art/set2/Predictive Defense.png`
- **Faction/Type:** Blue+Yellow Tome (`Study: {B} or {Y}`)
- **Prompt:** Hybrid Blue+Yellow still-life (70% Aegis clean brushed-gunmetal briefing desk under 4200K floodlight / 30% Parallax glass telemetry): a matte-graphite Aegis containment handbook lying beneath a translucent cracked glass overlay etched with crisp cyan trajectory rings and glowing 3000K amber hexagonal sector grids, strict symmetrical framing, zero readable words.

#### 9.11 Combat Evolution (`set2.CombatEvolution`) — `Card Art/set2/Combat Evolution.png`
- **Faction/Type:** Green+Red Tome (`Study: {G} or {R}`)
- **Prompt:** Hybrid Green+Red still-life (70% Ash scorched brick factory rubble with 2200K ember smoke / 30% Strain visceral field log): a battered, burn-edged canvas field notebook lying open on wet concrete to rough anatomical sketches of scarred chitin-plated limbs (no readable words), pinned beside a jagged shed bone-spur, spent brass casings, and creeping wet olive moss.

#### 9.12 Biological Fortification (`set2.BiologicalFortification`) — `Card Art/set2/Biological Fortification.png`
- **Faction/Type:** Green+Yellow Tome (`Study: {G} or {Y}`)
- **Prompt:** Hybrid Green+Yellow still-life (70% Aegis clean poured-concrete testing bench under 4200K floodlight / 30% Strain organic growth): a dark-graphite Aegis armor-stress manual resting beside a bolted hexagonal ceramic plate visibly fused with wet scarred living chitin and mossy root-fibers, subtle 3000K amber calibration beacon beside it, zero readable words.

#### 9.13 Rites of Ruin (`set2.RitesofRuin`) — `Card Art/set2/Rites of Ruin.png`
- **Faction/Type:** Purple+Red Tome (`Study: {P} or {R}`)
- **Prompt:** Hybrid Purple+Red still-life (70% Ash soot-blackened corrugated-iron table with 2200K ember glow / 30% Covenant occult pact): a singed bundle of stapled revolutionary leaflets tied directly to a crimson wax-sealed Covenant promissory ledger with charred twine, faint amethyst smoke and orange sparks drifting across the illegible pages, zero readable words.

#### 9.14 Combined Arms (`set2.CombinedArms`) — `Card Art/set2/Combined Arms.png`
- **Faction/Type:** Red+Yellow Tome (`Study: {R} or {Y}`)
- **Prompt:** Hybrid Red+Yellow still-life (70% Aegis clean concrete tactical map table scarred by Ash soot and flare ash / 30% joint breach doctrine): a weathered matte-graphite Aegis sector dossier overlaid with rough red-chalk street-breach arrows (no readable words), weighted down by a scuffed hexagonal amber visor plate and a spent crimson signal flare, dramatic directional chiaroscuro.
