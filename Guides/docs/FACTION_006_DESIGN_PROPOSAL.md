# OMEN — Sixth Faction Design Proposal: The Pale Court (`OMEN-FACTION-006`)

> **Status:** `DESIGN PROPOSAL — PHASE 1 (PENDING FACTION-6-GATE USER APPROVAL)`
> **Authority:** Non-binding design proposal authored under `OMEN-FACTION-006`. Per the standing `FACTION-6-GATE` directive, **no canonical files** (`Lore/`, `Guides/design_ideas.md`, `Guides/OMEN_Color_Pie.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/omen_cards.json`, or `Server/`/`Client/` code) have been modified. Phase 2 canon integration will begin only after explicit user sign-off on the decisions in [Section 8](#8-faction-6-gate--explicit-user-decision-checklist).

---

## 1. Executive Summary & Core Identity

OMEN's five existing factions represent modern, human-era institutional or survivalist responses to the Ancient Hidden Reality: **Parallax** (`{B}`, clinical observation), **Primordial Strain** (`{G}`, biological/chimeric adaptation), **Hollow Covenant** (`{P}`, occult accounting and necromancy), **Ash Front** (`{R}`, street insurgency and demolition), and **Aegis Directorate** (`{Y}`, private defense-consortium containment).

**The Pale Court** introduces OMEN's **sixth faction**: grounded Dark Low Fantasy **supernatural and pre-institutional lineages**—**Twilight Fae**, **Dusk-Vampires**, **Moonlit Gargoyles**, **Lycan Pack-Stalkers**, and **Bog-Dryads & Spirit-Weavers**—who persisted at the unmapped margins of human civilization long before the Unsealing began. Neither whimsical high-fantasy elves nor omniscient ancient gods, they are territorial, physically burdened, archaic survivors whose ancient boundary-stones (*Oathstones*) are now being fractured by modern excavation, containment grids, and institutional intrusion.

| Identity Pillar | Proposed Specification | Separation from Existing 5 Factions |
| --- | --- | --- |
| **Faction Name** | **The Pale Court** *(colloquially: The Old Kin, The Uncounted)* | Distinct from human institutions (`Institute`, `Directorate`, `Front`, `Covenant`) and biological collectives (`Strain`). |
| **Color & Knowledge Symbol** | **Moonstone Teal (`{T}`)** *(Pale Silver-Teal)* — canonical sort order `{B} → {G} → {P} → {R} → {T} → {Y}` | Avoids `{S}` (already reserved for **Shield** in `OMEN_Card_Text_Conventions.md`). Visually distinct from Parallax's clinical cyan (`{B}`) and Strain's bile-olive (`{G}`). |
| **Crest / Sigil** | **Crescent Moon, Branching Stag Antlers & Faceted Moonstone** (`faction6_concept_crest.png`) | Organic-gothic wrought silver and antler silhouette; zero overlap with circular lenses (`{B}`), bio-cells (`{G}`), wax seals (`{P}`), jagged chevrons (`{R}`), or hexagonal shields (`{Y}`). |
| **Core Verb** | ***Wards*** *(Endures & Reclaims)* | Parallax *Observes* · Strain *Adapts* · Covenant *Bargains* · Ash *Destroys* · Aegis *Controls* · **Pale Court *Wards***. |
| **Signature Mechanics** | **`Veil N`** (proactive targeting Essence tax) & **`Nocturne`** (end-of-turn unspent-Essence triggers + `Fast` off-turn ambush posture), plus primary **`Vigilance`** | Carves 100% unowned mechanical territory: targeting-tax wards, unspent-Essence restraint (poetic inverse of Purple's `Debt`), off-turn flash tempo, and activates OMEN's dormant `Vigilance` engine keyword. |
| **Visual Archetype** | **Megalithic Moorland & Moonlit Gothic Ruins** | Cold slate-mist, weathered limestone, flooded birch-fens, gothic spires, and pale silver-teal luminescence—zero overlap with glass labs, wet factories, candlelit mortuaries, burning streets, or brutalist citadels. |

---

## 2. Visual Identity, Colorblind Accessibility & Example Concept Art

### 2.1 Color Palette & Aesthetic Pillars (Matching `OMEN_Visual_Aesthetic_Guidelines.md`)

To satisfy the **Grayscale & Blur Test** and prevent palette-swap collisions with Parallax (`{B}`) or Covenant (`{P}`), The Pale Court enforces a strict material, lighting, and environmental grammar:

| Dimension | The Pale Court (`{T}`) Standard | Anti-Collision Guardrail |
| --- | --- | --- |
| **Color Budget (Base / Mid / Accent)** | **70%** cold slate-mist, weathered limestone, wet birch-bark charcoal (`#1B2024`–`#3A4348`) · **20%** tarnished pewter, bone-ash, peat-brown, rare dried-oxblood cloth (`#5C534A` / `#4A2024`) · **10%** **pale moonstone / silver-teal luminescence** (`#8BD6CE`–`#C9E6E2`). | Never use Parallax's saturated 6500K clinical cyan (`#38BDF8`), Strain's warm humid bile-green (`#6B8E23`), or Covenant's 2200K warm candlelight + violet (`#8B5CF6`). |
| **Lighting & Temperature** | **Cold lunar rim-lighting & overcast twilight (5200–5800K desaturated silver-grey)** paired with soft localized pale moonstone-teal bioluminescence/spirit-light (lanterns, ley-veins, wisps). | No clinical fluorescent overhead bars (`{B}`), no warm orange combustion (`{R}`), no brutalist amber floodlights (`{Y}`), no indoor candle tenebrism (`{P}`). |
| **Atmosphere** | Ground-hugging fen mist, cold rain on gothic stone, visible frost-breath, drifting spirit wisps, circling corvids. | Crisp-cold outdoor night/twilight air—distinct from Strain's hot humid canal steam or Ash's choking black smoke. |
| **Signature Materials** | Weathered limestone, carved megalithic granite, tarnished silver-iron plate, bone charms, rawhide, wet birch bark, tattered dark wool, glowing moonstone quartz. | Pre-industrial, hand-forged, stone-carved, and organic-archaic; zero modern concrete, glass terminals, surgical staples, or welded scrap. |
| **Silhouette & Shapes** | Branching stag antlers, pointed gothic arches, heavy standing-stone trilithons, tattered mantles, jagged stone wings, lunar crescents and eclipses. | Immediately identifiable at `140×196` grayscale thumbnail scale via organic-gothic verticality and lunar sky framing. |
| **Colorblind Accessibility** | High-luminance pale silver-teal (`L* ≈ 82`) paired with an unmistakable **Crescent + Antler** icon silhouette. | Separates cleanly across deuteranopia, protanopia, and tritanopia from Blue (mid-luminance saturated cyan), Green (warm mid-dark olive), Purple (dark violet), Red (warm crimson), and Yellow (saturated amber-gold). |

### 2.2 Staged Concept Art Catalogue (`Card Art/concepts/faction_006/`)

Six Dark Low Fantasy concept artworks have been prepared, standardized (`750×1050` `5:7` RGB PNGs for cards; `512×512` RGBA PNG for the crest), and visually inspected:

| Asset File | Format & Size | Subject & Lineage | Visual Role in Proposal |
| --- | --- | --- | --- |
| [`faction6_concept_crest.png`](../../Card%20Art/concepts/faction_006/faction6_concept_crest.png) | `512×512` RGBA PNG | **Crest of the Pale Court** | Engraved tarnished-silver crescent moon cradling branching stag antlers and thorn-roots around a faceted glowing moonstone crystal, framed in gothic iron filigree. |
| [`faction6_concept_fae_archon.png`](../../Card%20Art/concepts/faction_006/faction6_concept_fae_archon.png) | `750×1050` RGB PNG | **Twilight Fae Archon** (*Caelen, Birch-Weir Archon*) | Gaunt, silver-haired, antlered Fae warden in weathered dark plate wading through misty birch-fen water with a pale moonstone spirit-lantern and gnarled staff. |
| [`faction6_concept_vampire_noble.png`](../../Card%20Art/concepts/faction_006/faction6_concept_vampire_noble.png) | `750×1050` RGB PNG | **Dusk-Vampire Knight** (*Vespera, Eclipse Warden*) | Severe aristocratic warden on a rain-slicked gothic cathedral parapet beneath a total lunar eclipse, wearing tarnished engraved plate and tattered oxblood mantle, gripping a runed mist-trailing blade. |
| [`faction6_concept_gargoyle_sentinel.png`](../../Card%20Art/concepts/faction_006/faction6_concept_gargoyle_sentinel.png) | `750×1050` RGB PNG | **Moonlit Gargoyle Sentinel** (*Spire-Bound Gargoyle*) | Colossal winged limestone sentinel perched atop a ruined gothic belfry against a full moon and circling ravens, cracked stone hide veined with pale silver-teal lunar light. |
| [`faction6_concept_lycan_hunter.png`](../../Card%20Art/concepts/faction_006/faction6_concept_lycan_hunter.png) | `750×1050` RGB PNG | **Lycan Pack-Stalker** (*Chain-Breaker Lycan*) | Scarred silver-grey lupine hunter crouched atop a moss-covered megalithic dolmen under a full moon, wearing bone-studded rawhide and broken iron containment shackles, frosty breath curling from its jaws. |
| [`faction6_concept_witch_coven.png`](../../Card%20Art/concepts/faction_006/faction6_concept_witch_coven.png) | `750×1050` RGB PNG | **Bog-Dryad & Spirit-Weaver** (*Standing-Ring Coven*) | Bark-fleshed Bog-Dryad gripping a bone-topped staff beside a hooded, antlered skull-masked Spirit-Weaver drawing luminous silver-teal threads inside a flooded megalithic stone circle with floating wisps. |

---

## 3. Deep Lore, Supernatural Lineages & World Integration

### 3.1 Canon Continuity Guardrails (`Lore/ancient-hidden-reality.md` & `Lore/conflict.md`)

This proposal strictly preserves OMEN's approved narrative guardrails:
- **No Unified Origin or Omniscient Faction:** The Pale Court did **not** create the Ancient Hidden Reality, nor do they possess the single true explanation of the Unsealing. Their oral histories and stone-carved boundary oaths are older than modern records, yet just as partial, biased, and contested as Parallax telemetry or Covenant ledgers.
- **Physicality & Material Cost:** Every Pale Court lineage suffers tangible biological, territorial, or ritual burdens (cold-iron vulnerability, lunar compulsion, stone dormancy, caloric/blood hunger, or territorial tethering). Nothing is consequence-free high-fantasy spectacle.
- **Why They Emerge Now:** For centuries, the Old Kin survived through deliberate obscurity behind weathered **Oathstones**—carved limestone boundary markers in flooded fens, abandoned ecclesiastical ruins, and uninhabited moorland. Modern industrial tunneling, Aegis perimeter grids, Parallax field arrays, and the **Meridian Discrepancy** have fractured those boundary-stones, forcing scattered lineages into an uneasy defensive compact: **The Pale Court**.

### 3.2 The Five Grounded Supernatural Lineages

1. **Twilight Fae (*The Alder-Kin / Archons*):**
   - *Nature:* Long-lived, gaunt, antlered non-human jurists of flooded birch-fens and mist-bound marshes. Their antlers calcify slowly over decades and serve as natural resonators for boundary-wards.
   - *Cost & Constraint:* Severely weakened by forged industrial steel/cold iron and sterile urban air; bound by literal reciprocal oaths—breaking a sworn boundary-pact physically fractures their antler-crown and dims their spirit-lanterns.
2. **Dusk-Vampires (*The Eclipse Wardens*):**
   - *Nature:* Ancient monastic hemophagic lineages who predate the Hollow Covenant's modern Patron Houses. While Covenant vampires (`Lore/world/entity-taxonomy.md §2.2`) embedded themselves inside urban mortuaries and Debt-ledgers, the Dusk-Vampires rejected mortal commerce and swore vigil over ruined gothic sanctuaries and limestone crypts.
   - *Cost & Constraint:* Still bound by hemophagic hunger and daylight necrosis, they ration blood through ascetic vows and lunar-eclipse rites rather than Covenant debt-extraction—creating a bitter ideological schism between the two vampiric traditions.
3. **Moonlit Gargoyles (*The Spire-Kin*):**
   - *Nature:* Living limestone and slate sentinels anchored to ruined belfries, abbey parapets, and cliff-crypts, animated by pale moonstone ley-veins running through ancient mortar.
   - *Cost & Constraint:* Heavy, brittle under sustained concussion, and prone to stone-dormancy during bright daylight or heavy Aegis electromagnetic suppression. They awaken fully at twilight or when an Oathstone perimeter is breached.
4. **Lycan Pack-Stalkers (*The Moor-Hounds / Chain-Breakers*):**
   - *Nature:* Hereditary or lunar-cursed shapeshifters haunting windswept dolmens and dead-wood barrows. Unlike Primordial Strain's surgical/mutagenic Chimeras, Lycanthropy is a cyclical, agonizing lunar metamorphosis between gaunt mortal form and scarred lupine predator.
   - *Cost & Constraint:* Shift-trauma causes chronic joint scarring and sensory overload; many younger Lycans bear broken Aegis containment manacles and iron collar-scars from clandestine holding pens.
5. **Bog-Dryads & Spirit-Weavers (*The Standing-Ring Covens*):**
   - *Nature:* Symbiotic partnerships between ancient bark-and-root Bog-Dryads (rooted to peat-bogs and submerged timber) and skull-masked liminal Spirit-Weavers who maintain megalithic trilithon rings, guiding unquiet wisps into protective wards rather than binding them into Covenant ledgers.
   - *Cost & Constraint:* Bog-Dryads wither rapidly if severed from wet peat or poisoned by industrial runoff; Spirit-Weavers suffer progressive sensory detachment from human speech and warmth.

### 3.3 Internal Hierarchy, Named Figures & Anchor Site

The Pale Court is not a monolith; it is a fragile winter-truce held together by three competing internal factions:
- **The Briar Conclave** *(Twilight Fae Archons & Bog-Dryads):* Traditionalists demanding strict territorial isolation, restoration of shattered Oathstones, and lethal deterrence against all human trespassers.
- **The Eclipse Vigil** *(Dusk-Vampire Wardens & Moonlit Gargoyles):* Pragmatic militarists arguing that passive hiding has failed; the Court must actively reclaim ruined urban-edge sanctuaries before Aegis and Parallax pave over every ley-line.
- **The Unchained Packs** *(Lycan Stalkers & Younger Spirit-Weavers):* Militant raiders scarred by Aegis capture sweeps who favor nocturnal ambushes on containment convoys and uneasy tactical truces with Ash Front cells.

**Proposed Canonical Figures (Matching the 3-Dossier Pattern of Existing Factions):**
1. **Archon Caelen of the Birch-Weir** (*Twilight Fae — Briar Conclave*): Keeper of the flooded fen-lanterns (`faction6_concept_fae_archon.png`). Remembers industrial-era surveyors who vanished at the Weir; believes every broken Oathstone bleeds the boundary between living and liminal ground.
2. **Vespera Morvane, Warden of the Eclipsed Belfry** (*Dusk-Vampire — Eclipse Vigil*): Aristocratic cathedral knight (`faction6_concept_vampire_noble.png`) who severed ties with Hollow Covenant's Patron Houses centuries ago; commands the Spire-Kin gargoyles and negotiates cold truces with mortal trespassers who respect sanctuary law.
3. **Garrick Fen-Scar** (*Lycan Pack-Stalker — Unchained Packs*): Escaped an Aegis Sector-7 containment pen still wearing snapped iron shackles (`faction6_concept_lycan_hunter.png`); distrusts Fae legalism as fiercely as he hates Aegis cages.

**Proposed Anchor Site — The Pale Weir & Standing Ring of Oakhaven:**
An unmapped stretch of flooded birch-fen, half-sunken gothic abbey walls, and carved megalithic dolmens sitting atop a subterranean limestone aquifer. Municipal surveys list it as condemned drainage marsh; no geographic proximity to Meridian Annex, Bastion Nine, or Weir Nests is assumed unless later established.

### 3.4 Diplomatic & Conflict Tensions with All Five Existing Factions

| Existing Faction | Relationship | Core Fault Line |
| --- | --- | --- |
| **Parallax Institute (`{B}`)** | **Cold Hostility** | Parallax classifies Fae, Dryads, and Gargoyles as anomalous specimens and megalithic rings as spatial telemetry arrays. The Pale Court views Parallax's glass observation wards as clinical desecration. |
| **Primordial Strain (`{G}`)** | **Uneasy Margin Kinship** | Both are hunted, othered, and displaced by Aegis. Yet Strain's wet industrial mutagens poison peat-bogs, and Fae traditionalists view Strain's surgical grafting as a desperate mortal mimicry of ancient bloodlines. |
| **Hollow Covenant (`{P}`)** | **Bitter Ancestral Schism** | Covenant commodifies death, spirits, and vampiric bloodlines through *Debt ledgers* and necromantic servitude. Dusk-Vampires and Spirit-Weavers view Covenant as *usurers of the Threshold* who sell sacred lineage for mortal leverage. |
| **Ash Front (`{R}`)** | **Volatile Friction / Tactical Truces** | Ash's arson, demolition, and street fires scorch boundary-woods and wake Spire-Kin gargoyles; yet Unchained Lycans occasionally coordinate dusk strikes with Ash cells against shared Aegis checkpoints. |
| **Aegis Directorate (`{Y}`)** | **Open Existential War** | Aegis classifies every Pale Court lineage as a Class-IV/V containment hazard, deploys cold-iron shackles, and erects brutalist perimeter pylons directly atop standing-stone rings. |

---

## 4. Distinct Mechanical Identity & Color Pie Placement

### 4.1 Signature Mechanics (100% Unowned Territory in OMEN)

#### Signature Mechanic #1: `Veil N` *(Numbered Structured Keyword)*
> **Rules Definition:** *Whenever an opponent targets this permanent with a card or activated ability, they must pay `{N}` additional Essence to do so.* (Enforced at target-legality / payment time in `MatchExecutor`—zero extra stack prompts or nested confirmation dialogues!)
> - **Why It Fits OMEN's Pie Without Overlap:**
>   - Distinct from **Aegis `Shield` (`{S}`):** Shield absorbs combat and burn damage but is bypassed by `Destroy`, `Deadly`, `Suppress`, and `Lien`. `Veil N` taxes *targeted removal and lockdown* (`Destroy`, `Burn`, `Displace`, `Suppress`, `Lien`), while offering **zero protection against combat damage or untargeted sweepers**.
>   - Distinct from **Parallax `Cancel`:** `Cancel` is reactive stack denial from hand; `Veil N` is proactive territorial ward-protection printed on Units and Sanctuary Assets.
>   - **Engine Simplicity:** Deterministic targeting-cost surcharge (`effectiveCost = baseCost + target.veilValue`), fully transparent to both players and AI.

#### Signature Mechanic #2: `Nocturne` *(Triggered Keyword Condition — Unspent Essence & Off-Turn Restraint)*
> **Rules Definition:** **`Nocturne: [Effect].`** — *At the end of your turn, if you have at least `{1}` unspent Essence, trigger `[Effect]`.*
> - *(Note: Like `Harvest:`, `Command N:`, and `Retaliate:`, `Nocturne:` retains its card-specific payoff in card text per `OMEN_Card_Text_Conventions.md` §7.)*
> - **Why It Fits OMEN's Pie Without Overlap:**
>   - **Poetic Inverse of Covenant's `Debt`:** Purple borrows *future* Essence (going negative via `Debt`); The Pale Court holds *present* Essence unspent (staying positive via `Nocturne`).
>   - **Synergizes Naturally with `Fast` Ambush Units & Tricks:** Holding 1–3 Essence open lets The Pale Court threaten `Fast` Lycan ambushes, `Mist` ward tricks, or keyword-stripping curses on the opponent's turn—and if the opponent plays cautiously to avoid a blowout, `Nocturne` rewards the Pale Court's restraint at end of turn!
>   - **Drives Lunar `Transform`:** Dormant Gargoyles awaken from stone and Lycans shift into wolves via `Nocturne`, giving The Pale Court a signature lunar-rhythm gameplay feel.

#### Signature Returning Global Keyword: `Vigilance` *(Primary)*
> - OMEN's engine already retains `Card.Keyword.Vigilance` (`OMEN_Card_Text_Conventions.md` §7), currently with **0 printed cards** and explicitly **excluded from Aegis (`{Y}`)**. Making **The Pale Court** the primary home of `Vigilance` (on Twilight Fae Archons, Dusk-Vampire Knights, and Awakened Gargoyles) gives a dormant engine keyword an iconic thematic and mechanical home—attacking while still standing guard over the boundary!

### 4.2 Color Pie Profile — The Pale Court (`{T}`)

- **Win Vectors:** Controlling the pace of combat through `Fast` ambush units, `Vigilance` attackers, and `Veil N` hard-to-remove threats; out-valuing reactive decks via `Nocturne` end-of-turn triggers and Standing-Stone Assets; punishing aggressive trespassers with retaliatory banishment and keyword-stripping curses; or closing with `The Eternal Eclipse`.
- **Strengths (Primary):**
  - **Targeting-Tax Protection (`Veil N`):** Sole primary owner of `Veil N` on Units and Sanctuary Assets.
  - **Unspent-Essence & Off-Turn Tempo (`Nocturne` + `Fast` Units):** Highest density of `Fast` Units (ambushing Lycans, Fae scouts) and `Nocturne:` end-of-turn payoffs.
  - **Combat Readiness (`Vigilance`):** Primary owner of `Vigilance`.
  - **Keyword-Stripping Curses & Stat-Inversion Hexes:** Removing enemy keywords (`Evasive`, `Trample`, `Blitz`, `Shield`-synergy text) and temporary `-A/+0` or `{A}/{H}`-swap hexes.
  - **Lineage Cohesion & Lunar `Transform`:** Strongest subtype synergy (`Fae`, `Vampire`, `Gargoyle`, `Lycan`, `Dryad`, `Spirit`) and lunar-awakening `Transform` units/assets.
- **Secondary / Tertiary:**
  - *Secondary:* `Reach` (Bog-Dryads, Gargoyles), `Evasive` (Awakened Gargoyles, Spirit Wisp tokens), `FirstStrike` (Dusk-Vampires, ambushing Lycans), Spirit Wisp (`1{A}/1{H}` `Evasive`) token generation, conditional **retaliatory `Purge`** strictly against units that attacked or are depleted (`Claim of the Old Boundary`), conditional card draw strictly tied to playing off-turn or controlling `Veil`/Lineage thresholds.
  - *Tertiary:* Self-readying/untapping allied units via `Nocturne`; temporary Essence refunding (`{1}`) for holding up `Fast` cards; single-unit bounce of *own* units back to hand to replay as `Fast` ambushes.
- **Explicit Weaknesses:**
  - **Vulnerable to Untargeted Sweepers & Wide Aggro:** `Veil N` does nothing against Covenant destroy-all sweepers, Ash damage sweepers, or wide `Shrapnel`/`Mobilize` token boards.
  - **No Unconditional Hard Removal or Direct Burn:** Cannot cleanly remove passive back-row engine units that refuse to attack, and cannot burn out a low-Health opponent.
  - **No Raw Card Draw or Knowledge Ramp:** Must earn card advantage through `Nocturne` engines and off-turn tempo rather than Blue draw or Purple life-draw.
  - **Restraint Tax:** Holding Essence open for `Nocturne` creates real board-tempo vulnerability if an aggro opponent forces The Pale Court to spend out on-curve.
- **Hard Prohibitions ("Cannot Do" in Mono-Teal `{T}`):**
  - **NO** direct damage to players ("burn") or `Shrapnel N`.
  - **NO** unconditional unit `Destroy` or destroy-all board wipes.
  - **NO** permanent direct Asset destruction (uses `Veil` protection or curse-stripping; leaves Asset destruction to Green/Red).
  - **NO** `Shield` (`{S}`), `Debt`, `Cancel`, `Blitz`, `Trample`, `Deadly`, `Killer`, or `Decay`.
  - **NO** direct non-Tome Knowledge gain or unconditional raw card draw.
  - **NO** graveyard creature reanimation or opponent hand discard.

### 4.3 Color Pie Separation Check (6-Faction Delta Matrix)

| Mechanical Axis | `{B}` Parallax | `{G}` Strain | `{P}` Covenant | `{R}` Ash | `{Y}` Aegis | **`{T}` Pale Court (New)** |
| --- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Targeting Tax (`Veil N`)** | X | X | X | X | X | **P** |
| **Unspent-Essence Payoff (`Nocturne`)** | X | X | X | X | X | **P** |
| **`Fast` Ambush Units** | T | X | X | X | T | **P** |
| **`Vigilance`** | X | S (engine) | X | X | X (banned) | **P** |
| **Keyword-Stripping Curses** | X | X | X | X | T (`Suppress`) | **P** |
| **Retaliatory Attacker `Purge`** | X | X | T (High-cost) | X | T (High-cost) | **S** (Attacking/Depleted only) |
| **Unconditional `Destroy` / Burn / `Shield` / `Debt` / `Cancel`** | `Cancel` (P) | X | `Destroy` / `Debt` (P) | Burn (P) | `Shield` (P) | **X (All Prohibited)** |

---

## 5. Five New Dual-Color Hybrid Archetypes

Following `OMEN_Card_Text_Conventions.md` §2.4 (alphabetical color order: `{B} → {G} → {P} → {R} → {T} → {Y}`), introducing `{T}` creates **5 new dual-color pairs** (expanding OMEN from 10 to 15 dual-color archetypes):

| Pair | Archetype Name | Mechanical Synergy | Lore Intersection |
| --- | --- | --- | --- |
| **`{B}{T}`** | **Ley-Refraction** *(Draw-Go Flash Control)* | Pairs Blue's `Fast` Actions (`Cancel`, `Displace`, `Forecast`) with Teal's `Nocturne` and `Veil N`—holding Essence open funds both stack interaction and end-of-turn payoffs. | Rogue Parallax field cartographers who strike quiet agreements with Birch-Weir Fae to map standing-stone harmonics without Aegis oversight. |
| **`{G}{T}`** | **Wild-Fen Symbiosis** *(Hex-Proof Midrange)* | Pairs Green's `Adapt`/`Regenerate` growth with Teal's `Veil N`, `Reach`, and Bog-Dryad/Lycan lineages—building resilient, hard-to-target beasts that punish removal-heavy decks. | Marginal Strain Nest healers and Bog-Dryad covens defending shared marshland perimeters against industrial drainage and Aegis sweeps. |
| **`{P}{T}`** | **Eclipse Bloodline** *(Nocturnal Aristocracy)* | Pairs Purple's `Drain`, Spirit/Bat tokens, and Vampire payoffs with Teal's `Vigilance`, `Veil N`, and Dusk-Vampire Wardens—trading controlled attrition for untouchable aristocratic finishers. | Uneasy bloodline ceasefires between disaffected Covenant Patron heirs and Vespera Morvane's Eclipse Vigil when threatened by Aegis purges. |
| **`{R}{T}`** | **Unchained Hunt** *(Dusk Ambush Tempo)* | Pairs Red's `FirstStrike`, temporary `+A/+0` bursts, and combat pressure with Teal's `Fast` Lycan ambushers and `Nocturne` transforms—striking hard at twilight and retreating behind wards. | Garrick Fen-Scar's escaped Lycan packs coordinating night raids with Ash Front strike cells to crack Aegis holding pens. |
| **`{T}{Y}`** | **Spire Bastion** *(Fortified Sanctuary)* | Pairs Teal's `Veil N`, `Vigilance`, and Gargoyle `Transform` with Yellow's `Shield` (`{S}`), `Defender`, and `Retaliate`—creating layered defenses resistant to both damage and targeted removal. | Disillusioned Aegis containment architects fortifying ruined cathedral perimeters alongside Moonlit Gargoyles to shelter civilians from wider Unsealing fallout. |

---

## 6. Illustrative Sample Card Set (14 Concepts)

All 14 sample cards below strictly obey `OMEN_Card_Text_Conventions.md` (`{A}`, `{H}`, `{S}`, `{T}`, paired signed modifiers, permanent-by-default duration, structured keywords omitted from prose except `Nocturne:` and `Transform:`, and `Fast` as a supertype).

### 6.1 Faction Tome

#### 1. **Tome of the Pale Weir**
- **Type:** `Tome` | **Cost:** `{1}` | **Knowledge:** —
- **Text:** `Gain {T}.`
  `Study: Draw a card. If you have at least {T}{T}{T}, give target allied unit Veil 1 until your next turn.`
- **Design Role:** Standard faction Knowledge enabler introducing `Veil` tempo protection at threshold.

---

### 6.2 Signature Concept-Art Units (All 5 Lineages)

#### 2. **Caelen, Birch-Weir Archon** *(Concept Art: `faction6_concept_fae_archon.png`)*
- **Type:** `Unit` — `Fae Archon` | **Cost:** `{4}` | **Knowledge:** `{T}{T}` | **Stats:** `3{A}/5{H}`
- **Keywords:** `Vigilance`, `Veil 2`
- **Text:** `Nocturne: Ready another target allied unit and give it Veil 1 until your next turn.`
  `{T}{T}{T}{T} - Whenever an opponent pays Essence for Veil, draw a card.`
- **Design Role:** Signature Twilight Fae mythic anchor; rewards holding Essence open and punishes opponents who force through `Veil` taxes.

#### 3. **Vespera, Eclipse Warden** *(Concept Art: `faction6_concept_vampire_noble.png`)*
- **Type:** `Unit` — `Vampire Knight` | **Cost:** `{4}` | **Knowledge:** `{T}{T}{T}` | **Stats:** `4{A}/4{H}`
- **Keywords:** `FirstStrike`, `Vigilance`, `Veil 1`
- **Text:** `Whenever you play a card during an opponent's turn, give Vespera, Eclipse Warden +1{A}/+1{H}.`
  `Nocturne: If you played a card during your opponent's last turn, draw a card.`
- **Design Role:** Signature Dusk-Vampire knight; cleanly separates Pale Court Vampires (disciplined off-turn tempo & `Vigilance` swordplay) from Covenant Vampires (`Drain`/`Debt`).

#### 4. **Spire-Bound Gargoyle** *(Concept Art: `faction6_concept_gargoyle_sentinel.png`)*
- **Type:** `Unit` — `Gargoyle` | **Cost:** `{3}` | **Knowledge:** `{T}{T}` | **Stats:** `2{A}/5{H}`
- **Keywords:** `Defender`, `Reach`, `Veil 1`, `Transform`
- **Text:** `Nocturne: If you have at least {2} unspent Essence, Transform into Awakened Belfry Sentinel.`
- **Transformed Face — `Awakened Belfry Sentinel` (`generatedOnly`):** `Unit` — `Gargoyle`, `4{A}/5{H}`, Keywords: `Evasive`, `Vigilance`, `Veil 2`.
- **Design Role:** Iconic stone-to-sky Gargoyle awakening driven by `Nocturne` restraint.

#### 5. **Chain-Breaker Lycan** *(Concept Art: `faction6_concept_lycan_hunter.png`)*
- **Supertype / Type:** `Fast Unit` — `Lycan` | **Cost:** `{3}` | **Knowledge:** `{T}` | **Stats:** `3{A}/3{H}`
- **Keywords:** `FirstStrike`, `Transform`
- **Text:** `Nocturne: Transform into Moon-Frenzied Stalker.`
- **Transformed Face — `Moon-Frenzied Stalker` (`generatedOnly`):** `Unit` — `Lycan`, `5{A}/4{H}`, Keywords: `FirstStrike`, `Veil 1`. Text: `At the start of your turn, if you have no other Lycan units, you may pay {1}. If you don't, Transform into Chain-Breaker Lycan.`
- **Design Role:** Ambush predator playable during combat on the opponent's turn, shifting into a formidable lunar threat via `Nocturne`.

#### 6. **Standing-Ring Coven** *(Concept Art: `faction6_concept_witch_coven.png`)*
- **Type:** `Unit` — `Dryad Mystic` | **Cost:** `{3}` | **Knowledge:** `{T}{T}` | **Stats:** `2{A}/4{H}`
- **Keywords:** `Reach`, `Veil 1`
- **Text:** `Nocturne: Summon a 1{A}/1{H} Spirit Wisp token with Evasive.`
  `{T}{T}{T} - Allied Dryad, Fae, and Spirit units have +0{A}/+1{H}.`
- **Design Role:** Bog-Dryad & Spirit-Weaver value engine generating delicate `Evasive` Spirit Wisps without touching Covenant's graveyard/sacrifice space.

---

### 6.3 Early-Curve Lineage Units

#### 7. **Fen-Lantern Scout**
- **Supertype / Type:** `Fast Unit` — `Fae` | **Cost:** `{1}` | **Knowledge:** `{T}` | **Stats:** `1{A}/2{H}`
- **Keywords:** `Veil 1`
- **Text:** `When this enters play during an opponent's turn, give target allied unit +0{A}/+2{H} until end of turn.`
- **Design Role:** 1-drop flash blocker and combat trick demonstrating The Pale Court's reactive off-turn identity.

#### 8. **Moorland Tracker**
- **Type:** `Unit` — `Lycan` | **Cost:** `{2}` | **Knowledge:** `{T}` | **Stats:** `2{A}/3{H}`
- **Keywords:** `Vigilance`
- **Text:** `Nocturne: Give this unit +1{A}/+0{H} and FirstStrike until your next turn.`
- **Design Role:** Clean 2-drop illustrating `Vigilance` + `Nocturne` defensive posture.

---

### 6.4 Sanctuary & Relic Assets

#### 9. **Oathstone Standing Ring**
- **Type:** `Asset` — `Sanctuary` | **Cost:** `{2}` | **Knowledge:** `{T}`
- **Keywords:** `Veil 2`, `Transform`
- **Text:** `During each opponent's turn, allied units have Veil 1.`
  `Nocturne: Put a Lunar counter on this Asset. Then if it has 3 or more Lunar counters, Transform into Eclipsed Sanctum.`
- **Transformed Face — `Eclipsed Sanctum` (`generatedOnly`):** `Asset` — `Sanctuary`, Keywords: `Veil 2`. Text: `Allied units have +1{A}/+1{H} and Veil 1. Nocturne: Summon a 1{A}/1{H} Spirit Wisp token with Evasive.`
- **Design Role:** Core territorial Sanctuary Asset rewarding 3 turns of lunar restraint.

#### 10. **Silver-Bough Lantern**
- **Type:** `Asset` — `Relic` | **Cost:** `{2}` | **Knowledge:** `{T}`
- **Keywords:** `Veil 1`
- **Text:** `Once per turn, when you play a Fast card during an opponent's turn, gain {1} Essence until end of turn.`
  `Deplete, {1}: Target allied unit gains Vigilance until end of turn.`
- **Design Role:** Tempo-smoothing engine that subsidizes off-turn reactivity without providing unconditional mana ramp.

---

### 6.5 Actions, Fast Actions & Alternate Victory

#### 11. **Mist of the Birch-Weir**
- **Supertype / Type:** `Fast Action` | **Cost:** `{1}` | **Knowledge:** `{T}`
- **Text:** `Give target allied unit +0{A}/+2{H} and Veil 2 until end of turn.`
  `{T}{T}{T} - Ready that unit.`
- **Design Role:** Signature 1-Essence protective combat/ward trick (note: adding `Veil 2` in response to an opponent's spell does not retroactively tax an already-targeted spell unless rules specify—see `FACTION-6-GATE` Decision 5; instead, it shields against follow-up targeting and wins combat!).

#### 12. **Unweave the Name**
- **Supertype / Type:** `Fast Action` | **Cost:** `{2}` | **Knowledge:** `{T}{T}`
- **Text:** `Target enemy unit loses all keywords and gets -3{A}/+0{H} until end of turn.`
  `If it is an opponent's turn, draw a card.`
- **Design Role:** Signature keyword-stripping curse answering `Trample`, `Blitz`, `Deadly`, or `Evasive` blowouts without breaking Purple's `Destroy` monopoly.

#### 13. **Claim of the Old Boundary**
- **Type:** `Action` | **Cost:** `{3}` | **Knowledge:** `{T}{T}`
- **Text:** `Purge target enemy unit that attacked since your last turn.`
  `{T}{T}{T}{T} - You may instead Purge target depleted enemy unit.`
- **Design Role:** Conditional retaliatory removal punishing trespassers; preserves Purple's exclusive ownership of unconditional `Destroy` and leaves passive engine units untouched unless thresholded and depleted.

#### 14. **The Eternal Eclipse** *(6th-Faction Alternate Victory Asset)*
- **Type:** `Asset` — `Ritual` | **Cost:** `{6}` | **Knowledge:** `{T}{T}{T}{T}{T}`
- **Keywords:** `Veil 2`
- **Text:** `Nocturne: Put an Eclipse counter on this Asset.`
  `Whenever you play a card during an opponent's turn, put an Eclipse counter on this Asset.`
  `At the start of your turn, if this Asset has 6 or more Eclipse counters, you win the game.`
- **Design Role:** Completes the 6-faction alternate-victory cycle (`The Theory of Everything`, `The Final Evolution`, `The Great Offering`, `The Last Uprising`, `The Iron Mandate`), obeying the 2026-12-09 **nonrespondable alternate-victory settlement with turn-player simultaneous tiebreaker** invariant.

---

## 7. Future Implementation Impact Assessment (Phase 2 & Beyond)

No code or canon files are touched in Phase 1. For transparency before approval, adopting The Pale Court across future phases would scope cleanly into three isolated milestones:
1. **Phase 2 (Docs & Lore Canon — `OMEN-FACTION-006` post-gate):** Add `Lore/factions/pale-court.md`, `Lore/factions/pale-court-history.md`, 3 character dossiers, update `Lore/glossary.md`, `Lore/world/entity-taxonomy.md`, `Guides/OMEN_Color_Pie.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, and `Guides/OMEN_Card_Text_Conventions.md` (`{T}` ordering).
2. **Phase 3 (Engine & Wire Protocol — separate future goal):** Add `TEAL` (`{T}`) to `Knowledge` enum in `Server/src/main/proto/` (new tag only, never reusing tags), add `Card.Keyword.Veil` and `Card.Keyword.Nocturne`, implement targeting-cost surcharge in `MatchExecutor` and end-of-turn unspent-Essence trigger in `TurnManager`, and regenerate GDScript protocol bindings.
3. **Phase 4 (Set 3 / 6th-Faction Card Pool & Client Assets — separate future goal):** Author full mono-`{T}` and 5-pair dual-color card pool, Knowledge icon (`1:1`), card frame palette, and board/theme accents.

---

## 8. `FACTION-6-GATE` — Explicit User Decision Checklist

Per `goals/OMEN-FACTION-006.md`, **execution pauses here** until you approve or revise the following 5 design decisions:

1. **Decision 1 — Faction Name:**
   - **Option A (Recommended):** **The Pale Court** *(archaic, territorial, fits Fae/Dusk-Vampires/Gargoyles/Lycans/Dryads)*.
   - **Option B:** **The Veilward Kin** *(emphasizes boundary-warding and supernatural kinship)*.
   - **Option C:** **The Moonward Pact** *(emphasizes lunar cycles and oath-binding)*.
2. **Decision 2 — Color Name & Knowledge Symbol:**
   - **Option A (Recommended):** **Moonstone Teal — `{T}`** *(avoids `{S}` Shield collision; slots cleanly into `{B} → {G} → {P} → {R} → {T} → {Y}`)*.
   - **Option B:** **Moonstone Silver — `{M}`** *(slots into `{B} → {G} → {M} → {P} → {R} → {Y}`)*.
   - **Option C:** **Pale / White — `{W}`** *(slots into `{B} → {G} → {P} → {R} → {W} → {Y}`)*.
3. **Decision 3 — Supernatural Lineage Roster & Covenant Vampire Schism:**
   - **Option A (Recommended):** Approve all 5 lineages (**Twilight Fae**, **Dusk-Vampires**, **Moonlit Gargoyles**, **Lycan Pack-Stalkers**, **Bog-Dryads & Spirit-Weavers**) including the canonical schism distinguishing Pale Court *Eclipse Warden* Vampires from Hollow Covenant's *Patron/Mortuary* Vampires.
   - **Option B:** Reserve Vampires exclusively for Hollow Covenant (`{P}` / `{P}{T}`) and replace mono-`{T}` Dusk-Vampires with another Dark Low Fantasy lineage (e.g., **Wight-Knights** or **Revenant Wardens**).
4. **Decision 4 — Signature Mechanical Pair (`Veil N` + `Nocturne` + Primary `Vigilance`):**
   - **Option A (Recommended):** Approve **`Veil N`** (targeting Essence surcharge), **`Nocturne`** (end-of-turn unspent-Essence trigger + `Fast` ambush posture), and **Primary `Vigilance`**.
   - **Option B:** Replace `Nocturne` with a pure **Lineage/Kinship** tribal keyword (`Kinship N` — bonuses for sharing a subtype) while keeping `Veil N` and `Vigilance`.
5. **Decision 5 — `Veil N` Stack Timing Semantics (for Future Engine Spec):**
   - **Option A (Recommended — Cleaner Engine):** Static targeting-cost surcharge checked when casting/activating (cannot retroactively tax a spell already on the stack; granting `Veil` at `Fast` speed protects against subsequent targeting).
   - **Option B (MTG Ward-Style Trigger):** Triggered stack ability when targeted that cancels the spell/ability unless `{N}` is paid (allows `Fast` `Veil` tricks to tax an already-targeted spell on the stack, at higher stack-prompt complexity).
