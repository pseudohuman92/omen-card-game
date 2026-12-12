# OMEN — Concept Proposal: Sunset-Gold Pale Court (`{Y}`) & Covenant (`{P}`) Patron Re-Anchor

> **Status:** `CONCEPT PDF GATE — PENDING USER SIGN-OFF (PALE-COURT-PDF-GATE)`
> **Goal:** `OMEN-FACTION-006` (P1 — Concept PDF Gate)
> **Companion Visual Lookbook:** [`OMEN_Pale_Court_Shift_Concept.pdf`](OMEN_Pale_Court_Shift_Concept.pdf) *(reproducibly built via `Scripts/build_pale_court_concept_pdf.py`)*
> **Gate Guarantee:** Zero canonical files (`Lore/`, `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, `Client/`) have been mutated. All gameplay mechanics, card IDs (`base.*` / `set2.*`), costs, stats, and color-pie invariants remain **100% unchanged**; implementation (`OMEN-PALE-COURT-SHIFT-001`) will begin only after explicit user approval of the [Section 6 `PALE-COURT-PDF-GATE` Checklist](#6-pale-court-pdf-gate--explicit-user-sign-off-checklist).

---

## 1. Executive Summary & Strategic Direction

Following the 2026-12-12 user directive, OMEN retains its tight, balanced **5-faction architecture** (`{B}`, `{G}`, `{P}`, `{R}`, `{Y}`) rather than adding a 6th color:

1. **Aegis Directorate (`{Y}`) becomes The Pale Court (`{Y}`):**
   - **Mechanics 100% Preserved:** Every Yellow statline, Essence cost, Knowledge requirement, `Shield` (`{S}`), `Mobilize`, `Command`, `Suppress`, `Lockdown`, `Retaliate`, Asset/Unit `Transform`, and hard color-pie prohibition (zero Yellow `Vigilance` or `Cancel`, including hybrids) remains mathematically identical.
   - **Theme & Aesthetic Re-Anchored:** Modern corporate defense-consortium hardware (drones, concrete bunkers, security officers) transforms into grounded Dark Low Fantasy supernatural lineages—**Twilight Fae**, **Dusk-Vampires**, **Moonlit Gargoyles**, **Lycan Pack-Stalkers**, and **Bog-Dryads & Spirit-Weavers**—guarding ruined gothic sanctuaries and ancient Oathstones beneath a burning **Sunset-Gold** eclipse sky.
2. **Hollow Covenant (`{P}`) Re-Anchors to Angelic, Infernal & Old-God Patrons:**
   - **Vampires belong 100% to `{Y}` The Pale Court.**
   - Hollow Covenant sheds its residual vampire/bat motifs and deepens its occult ledger-economy around **Three Threshold Patrons**: **Blindfolded Fallen Seraphs**, **Infernal Debt-Brokers**, and **Abyssal Old Gods**.
3. **Zero Breaking Changes to Saved Decks, Replays, or Wire Protocol:**
   - Every canonical card ID (`base.*`, `set2.*`) and Knowledge color enum (`YELLOW`, `PURPLE`) remains stable. Only display names, subtypes, flavor text, artwork, and (if approved in `PALE-COURT-PDF-GATE`) optional keyword display labels shift.

---

## 2. Sunset-Gold Palette, Crest & 5-Faction Visual Cohesion (`{Y}` The Pale Court)

### 2.1 Official Sunset-Gold Palette Swatches

Shifting The Pale Court from Moonstone Teal to **Sunset Gold (`{Y}`)** keeps OMEN's existing Yellow UI tokens, Knowledge pips, and deck-builder sorting intact while replacing sterile corporate amber floodlights with atmospheric twilight gold, tarnished brass, and warm eclipse silhouettes.

| Swatch Name | Hex Code | RGB | Visual Role in Cards & UI |
| --- | :---: | :---: | --- |
| **Sunset Gold** | `#E8A638` | `(232, 166, 56)` | Primary luminous accent: solar-eclipse coronas, `{Y}` Knowledge pip fill, Dusk Ward runes, active card glow. |
| **Burnished Amber** | `#C27D24` | `(194, 125, 36)` | Secondary metallic trim: wrought-brass filigree, tarnished plate highlights, `{Y}` card frame borders & badges. |
| **Twilight Ochre** | `#7A4E1D` | `(122, 78, 29)` | Atmospheric midtones: dusk storm clouds, weathered bronze, carved limestone wash, secondary UI panels. |
| **Warm Obsidian** | `#181412` | `(24, 20, 18)` | Deep shadow anchor: ruined gothic masonry, ironwork, eclipsed sun disc, dark card-frame substrate. |
| **Ivory Mist** | `#E5DCCB` | `(229, 220, 203)` | High-contrast pale accents: weathered bone charms, limestone highlights, mist-veiled eyes, crisp UI typography. |

### 2.2 Crest & UI Border Shift

- **Crest (`Card Art/concepts/pale_court_shift/pale_court_gold_crest.png`, `512×512` RGBA):** A burnished-gold crescent moon cradling branching stag antlers and thorn-scrollwork around a faceted glowing sunset-amber crystal. Replaces Aegis's hexagonal corporate shield with an unmistakable organic-gothic silhouette.
- **UI & Frame Treatment:** Retains `{Y}` in warm gold/amber hues so muscle memory for Yellow cards is unbroken, while swapping chamfered industrial steel bevels for carved stone borders, antique-brass corner rivets, and subtle twilight-eclipse filigree.

### 2.3 Five-Faction Visual Separation Matrix (Zero Palette Collisions)

| Dimension | **`{B}` Parallax** | **`{G}` Strain** | **`{P}` Covenant** | **`{R}` Ash** | **`{Y}` The Pale Court (New)** |
| --- | --- | --- | --- | --- | --- |
| **Core Palette** | 6500K Clinical Cyan `#38BDF8` & Glass | 4800K Humid Moss `#6B8E23` & Wet Rust | 2200K Candlelight Obsidian & Amethyst `#8B5CF6` | Soot Charcoal & Incendiary Crimson `#E04832` | **Sunset Gold `#E8A638`, Burnished Amber `#C27D24`, Warm Obsidian** |
| **Visual Archetype** | Arcane-Clinical Glass & Telemetry | Overgrown Chimeric Flesh | Fallen Seraphs, Infernal Ledgers & Old Gods | Kinetic Street Insurgency & Demolition | **Sunset-Eclipsed Gothic Sanctuaries & Old Kin** |
| **Lighting & Sky** | Sterile fluorescent lab interiors | Overcast humid daylight / canal steam | Dim candlelit tenebrism & violet incense | Harsh night flares, choking black smoke | **Low golden-hour dusk, burning solar eclipse, mist** |
| **Signature Silhouettes** | Slender lenses, cables, oscilloscopes | Asymmetrical stitched chitin & vines | Multi-winged blindfolded halos, chains, abyssal eyes | Welded iron, jagged diagonals, torches | **Stag antlers, gothic spires, stone wings, tattered mantles** |
| **Core Verb** | *Observes* | *Adapts* | *Bargains* | *Destroys* | ***Wards*** *(Protects & Awakens)* |

### 2.4 Staged Concept Art Catalogue (`Card Art/concepts/pale_court_shift/`)

Eight Dark Low Fantasy concept artworks have been standardized (`512×512` RGBA crest; `750×1050` `5:7` RGB card concepts):

| File | Size | Faction & Lineage | Visual Subject |
| --- | :---: | --- | --- |
| [`pale_court_gold_crest.png`](../../Card%20Art/concepts/pale_court_shift/pale_court_gold_crest.png) | `512×512` RGBA | `{Y}` Pale Court Crest | Tarnished-gold crescent moon, branching stag antlers, gothic scrollwork, glowing sunset-amber crystal. |
| [`pale_court_gold_fae_warden.png`](../../Card%20Art/concepts/pale_court_shift/pale_court_gold_fae_warden.png) | `750×1050` RGB | `{Y}` Twilight Fae | Antlered birch-fen Archon carrying a sunset-gold ward lantern through mist-veiled standing stones. |
| [`pale_court_gold_vampire_knight.png`](../../Card%20Art/concepts/pale_court_shift/pale_court_gold_vampire_knight.png) | `750×1050` RGB | `{Y}` Dusk-Vampire | Severe aristocratic warden in gilded weathered plate and oxblood cloak on a gothic parapet beneath a burning solar eclipse. |
| [`pale_court_gold_gargoyle_colossus.png`](../../Card%20Art/concepts/pale_court_shift/pale_court_gold_gargoyle_colossus.png) | `750×1050` RGB | `{Y}` Stone Gargoyle | Colossal winged limestone sentinel veined with molten sunset-gold ward-light perched atop a crumbling belfry. |
| [`pale_court_gold_lycan_warden.png`](../../Card%20Art/concepts/pale_court_shift/pale_court_gold_lycan_warden.png) | `750×1050` RGB | `{Y}` Lycan Pack-Stalker | Scarred lupine boundary-stalker crouched on an ancient carved dolmen in golden twilight mist. |
| [`pale_court_gold_coven_spirit.png`](../../Card%20Art/concepts/pale_court_shift/pale_court_gold_coven_spirit.png) | `750×1050` RGB | `{Y}` Bog-Dryad & Spirit-Weaver | Bark-fleshed Dryad and skull-masked Spirit-Weaver weaving glowing golden ward-threads inside a stone circle. |
| [`covenant_seraph_inquisitor.png`](../../Card%20Art/concepts/pale_court_shift/covenant_seraph_inquisitor.png) | `750×1050` RGB | `{P}` Fallen Seraph | Blindfolded four-winged penitential seraph in chained dark iron plate swinging amethyst-incense censers in a candlelit nave. |
| [`covenant_old_god_pact.png`](../../Card%20Art/concepts/pale_court_shift/covenant_old_god_pact.png) | `750×1050` RGB | `{P}` Abyssal Old God | Occult debtor signing a wax-sealed parchment contract as a colossal multi-eyed eldritch patron looms out of violet incense shadow. |

---

## 3. Mechanical Preservation & Thematic Rewording (100% Same `{Y}` Mechanics)

Every single `{Y}` mechanical rule, timing checkpoint, and color-pie boundary is **preserved verbatim**. Only the *fictional framing*—and optionally selected keyword names awaiting your sign-off—shifts from military containment to ancient twilight sanctuary defense:

| Yellow Mechanic (100% Same Rules) | Pale Court Thematic Framing | Option A: Keep Rules Term (Zero Engine/Tutorial Churn) | Option B: Thematic Keyword Rename (Display & Card Text) | Recommendation |
| --- | --- | --- | --- | --- |
| **`Shield` (`{S}`)** — absorbs damage before Health; permanent `{S}` refreshes at controller's turn start | **Dusk Ward** — sunset-gold ward-barriers cast by Fae lanterns, stone runes, and Oathstones | Keep **`Shield`** & `{S}` icon everywhere; refer to *Dusk Wards* in flavor & card titles | Rename display term to **`Ward`** (keep `{S}` or switch icon) | **Option A (`Shield` / `{S}`)** — universally understood by players and referenced by non-Yellow cards (`Cinder Row Breacher`). |
| **Turn-Start `Transform`** — Asset/Unit Transform runs first in turn-start sequence (`Transform → refresh → Debt → draw`) | **Twilight Awakening** — dormant stone gargoyles, slumbering vampire lords, and ancient sanctuaries awaken when their vigil holds | Keep **`Transform`** (already faction-agnostic across `{G}`, `{P}`, `{Y}`) | *(No rename needed — `Transform` is already universal)* | **Keep `Transform`** — naturally expresses stone-to-flesh and dusk awakening. |
| **`Mobilize N`** — select up to N depleted allied units; decrement 1 suppression counter or ready | **Rousing the Vigil** — waking slumbering gargoyles, rallying eclipse knights, or calling pack-mates back to stance | Keep **`Mobilize N`** | Rename to **`Rouse N`** (or **`Rally N`**) — *Rouse* fits awakening stone, vampires, and beasts | **Decision for Gate (`GATE-2`):** `Rouse N` is far more thematic for Dark Low Fantasy; `Mobilize N` avoids rulebook/test churn. |
| **`Command N`** — presence threshold counting ready allied units (`Command 2`, `Command 3`, etc.) | **Court Conclave** — supernatural power surging when enough allied wardens stand ready in formation | Keep **`Command N`** | Rename to **`Conclave N`** (or **`Court N`**) | **Decision for Gate (`GATE-3`):** `Conclave N` reads richly Gothic without colliding with "Covenant". |
| **`Suppress`** — deplete enemy unit & add 1 suppression counter (skips next normal ready step) | **Stone-Binding / Dusk-Torpor** — petrifying roots, Fae binding oaths, or vampiric mesmerism holding foes motionless | Keep **`Suppress`** | Rename to **`Bind`** (or **`Torpor`**) | **Decision for Gate (`GATE-4`):** `Bind` is concise and evocative; `Suppress` is already battle-tested. |
| **`Lockdown N`** — disable enemy Asset for N turns | **Sanctuary Sealing** — sealing profane artifacts or hostile machinery behind Oathstone wards | Keep **`Lockdown N`** | Rename to **`Seal N`** | **Decision for Gate (`GATE-4`):** Keep `Lockdown N` or pair with `Bind` → `Seal N`. |
| **`Retaliate`** — triggers when surviving combat as a blocker | **Territorial Reprisal** — wardens punishing trespassers who strike the boundary | Keep **`Retaliate`** | *(No rename needed — already fits Pale Court verbatim)* | **Keep `Retaliate`**. |
| **Hard Color-Pie Prohibitions** | Zero `{Y}` **`Vigilance`**, zero `{Y}` **`Cancel`** (including hybrids), zero burn/unconditional Destroy | **100% Preserved** | **Non-Negotiable Invariant** | Preserves OMEN's balanced 5-color pie and `OMEN-BALANCE-003` equilibrium. |

---

## 4. Complete 1:1 Card Rename & Rewording Matrix (All 65 `{Y}`-Scope Cards)

> **Invariant:** Every card below keeps its **exact canonical `id`**, `essenceCost`, `knowledgeRequirements`, `printedStats` (`{A}/{H}/{S}`), `keywords`, `transformInto` target, and **100% identical mechanical behavior**. Only `name`, `subtypes` (replacing `Machine`/`Officer`/`Engineer` with `Gargoyle`/`Vampire`/`Fae`/`Lycan`/`Dryad`/`Spirit`), `flavorText`, and artwork change.

### 4.1 Mono-Yellow (`{Y}`) Cards — All 34 Cards (28 Deck-Buildable + 6 `generatedOnly`)

| # | Current ID | Current Name | Proposed Pale Court Name | Lineage / Art Direction | Subtype Shift | Preserved Mechanics (100% Identical) |
| :-: | --- | --- | --- | --- | --- | --- |
| 1 | `base.Sentry` | Sentry | **Oathstone Gargoyle** | Stone Gargoyle — small perched spire-imp veined in gold | `Gargoyle Sentinel` | `{1}`, `{Y}`, `1/1/1{S}`, `Command 2: +1/+1` |
| 2 | `base.ProtectiveField` | Protective Field | **Dusk-Lantern Ward** | Twilight Fae — golden spirit-lantern flaring around a warden | Fast Action | `{1}`, `{Y}`, Give allied unit `1{S}` EOT (`{Y}{Y}`: permanent `1{S}`) |
| 3 | `base.BarrierDischarge` | Barrier Discharge | **Shattered Ward** | Dusk-Vampire — breaking golden ward-glass into lethal shards | Fast Action | `{1}`, `{Y}`, Remove all `{S}` from allied unit; deal that much dmg to enemy unit |
| 4 | `base.SanctuaryQuarantine` | Sanctuary Quarantine | **Hallow the Threshold** | Bog-Dryad & Spirit-Weaver — golden salt-ring sealing a cairn | Fast Action | `{1}`, `{Y}`, Purge up to 3 enemy discard cards; give allied unit `1{S}` EOT (`{Y}{Y}{Y}`: draw 1) |
| 5 | `base.ShieldStation` `[GEN]` | Shield Station | **Oathstone Cairn** `[GEN]` | Standing-Stone Asset — carved gold-veined boundary monolith | Asset | `{1}`, `{Y}`, `{1}, {Use}`: Give target allied unit `1{S}` EOT |
| 6 | `base.ReconDrone` | Recon Drone | **Fen-Lantern Wisp** | Spirit-Weaver — drifting golden willow-wisp scouting misty ruins | `Spirit Scout` | `{2}`, `{Y}`, `2/1/1{S}`, `Evasive`; `{Y}{Y}{Y}`: ETB Suppress enemy unit |
| 7 | `base.SecurityOfficer` | Security Officer | **Belfry Vigilant** | Dusk-Vampire — young eclipse knight guarding abbey steps | `Vampire Guardian` | `{2}`, `{Y}`, `1/3/1{S}`, `Retaliate` (Mobilize 1), `Transform` → `base.AegisMarshal` |
| 8 | `base.AegisMarshal` `[GEN]` | Aegis Marshal | **Vespera, Eclipse Warden** `[GEN]` | Dusk-Vampire (`pale_court_gold_vampire_knight.png`) | `Vampire Knight` | `{2}`, `{Y}`, `3/4/2{S}`, `Reach`, `Retaliate` (Mobilize 2); allied blockers gain `1{S}` EOT |
| 9 | `base.ForcedWithdrawal` | Forced Withdrawal | **Retreat to the Mist** | Twilight Fae — beckoning an ally back into golden fen-fog | Fast Action | `{2}`, `{Y}`, Bounce allied unit to hand, draw 1 (`{Y}{Y}{Y}`: Mobilize 1) |
| 10 | `base.EmergencyResupply` | Emergency Resupply | **Second Dusk** | Lycan & Fae — amber twilight reinvigorating bruised wardens | Fast Action | `{2}`, `{Y}`, Mobilize 1, draw 1 (+1 card if allied Shield absorbed dmg) |
| 11 | `base.ContainmentLockdown` | Containment Lockdown | **Oathstone Seal** | Twilight Fae — golden briar-runes binding a hostile relic | Fast Action | `{2}`, `{Y}`, Lockdown enemy Asset 2, draw 1 (`{Y}{Y}{Y}`: Lockdown 3) |
| 12 | `base.CitadelConstructionSite` | Citadel Construction Site | **Dormant Standing Ring** | Standing-Ring Asset — cracked sunset-lit megalithic henge | Asset | `{2}`, `{Y}{Y}`, `{1},{Use}`: Gain `2{S}` EOT; 3 turn-intervals w/o Health dmg → `Transform` |
| 13 | `base.TheIronCitadel` `[GEN]` | The Iron Citadel | **The Gilded Sanctuary** `[GEN]` | Awakened Pale Court Abbey — towering sunlit gothic citadel | Asset | `{2}`, `{Y}{Y}`, Turn start: gain `3{S}` EOT, Mobilize 2; `Command 3`: others `+1/+1`; `{2},{Use}`: Suppress ×2 |
| 14 | `base.ExclusionOrder` | Exclusion Order | **Edict of Stone** | Stone Gargoyle — heavy amber petrifying gaze locking a foe | Fast Action | `{2}`, `{Y}{Y}{Y}`, Suppress target enemy unit twice |
| 15 | `base.GuardianDrone` | Guardian Drone | **Briar-Stag Warden** | Twilight Fae — antlered sentry standing guard over a ford | `Fae Guardian` | `{3}`, `{Y}`, `2/2/2{S}`, `Mobilize` |
| 16 | `base.CombatRetrofit` | Combat Retrofit | **Gilding of the Court** | Spirit-Weaver — weaving sunset-gold ward-threads over allies | Action | `{3}`, `{Y}`, Each allied unit gains `1{S}` |
| 17 | `base.Interdiction` | Interdiction | **Thorns of the Boundary** | Bog-Dryad — gilded peat-roots erupting to bind trespassers | Fast Action | `{3}`, `{Y}{Y}`, Suppress enemy unit (`{Y}{Y}{Y}{Y}`: up to 2 enemy units) |
| 18 | `base.ShieldDome` | Shield Dome | **Eclipse Canopy** | Twilight Fae — sweeping golden eclipse arc shielding the court | Fast Action | `{3}`, `{Y}{Y}`, Each allied unit gains `2{S}` until end of turn |
| 19 | `base.ShieldTechnician` | Shield Technician | **Standing-Ring Weaver** | Bog-Dryad & Spirit-Weaver (`pale_court_gold_coven_spirit.png`) | `Dryad Mystic` | `{3}`, `{Y}{Y}`, `2/3/1{S}`, ETB give other ally `1{S}`; grant `5{S}` → `Transform` |
| 20 | `base.BarrierEngineer` `[GEN]` | Barrier Engineer | **Archon of the Loom** `[GEN]` | Awakened Spirit-Weaver — radiant golden loom of wards | `Dryad Archon` | `{3}`, `{Y}{Y}`, `3/4/2{S}`, ETB give other ally `1{S}`; `{1},{Use}`: give other ally `1{S}` |
| 21 | `base.LogisticsCoordinator` | Logistics Coordinator | **Pack-Caller Lycan** | Lycan Pack-Stalker (`pale_court_gold_lycan_warden.png`) | `Lycan Warden` | `{3}`, `{Y}{Y}`, `2/3/1{S}`, `Mobilize`, `Command 3`: others `+0/+1`; Mobilized allies gain `1{S}` EOT |
| 22 | `base.DefenseNetwork` | Defense Network | **Lantern-Line Watch** | Twilight Fae Asset — row of sunset-lit fen lanterns | Asset | `{3}`, `{Y}{Y}`, End of turn: Mobilize 1 (`{Y}{Y}{Y}{Y}`: Mobilize 2) |
| 23 | `base.BarrierRecyclingSystem` | Barrier Recycling System | **Shattered-Ward Crucible** | Gargoyle/Fae Asset — basin catching broken ward-sparks | Asset | `{3}`, `{Y}{Y}`, 1st time/turn allied Shield absorbs dmg: gain `{1}` (`{Y}{Y}{Y}`: +draw 1) |
| 24 | `base.Dropship` | Dropship | **Belfry Rookery** | Stone Gargoyle — colossal gothic bell-tower launching stone imps | `Gargoyle Construct` | `{4}`, `{Y}`, `2/4/2{S}`, `Evasive`, `Command 3`: `+1/+1`; `{Y}{Y}{Y}`: `{2}` create Oathstone Gargoyle |
| 25 | `base.StrategicReinforcements` | Strategic Reinforcements | **Call of the Pale Horn** | Lycan & Fae — bone hunting-horn echoing across dusk moors | Action | `{4}`, `{Y}{Y}`, Mobilize 2; tutor unit cost `{3}` or less to hand |
| 26 | `base.CombatIntelligenceCenter` | Combat Intelligence Center | **Hall of the Briar Conclave** | Twilight Fae Asset — antlered council chamber in ruined abbey | Asset | `{4}`, `{Y}{Y}{Y}`, 1st time/turn allied blocker survives: draw 1; `Command 3`: surviving blocker gains `1{S}` EOT |
| 27 | `base.DirectorateHeadquarters` | Directorate Headquarters | **Seat of the Pale Court** | Grand Pale Court Asset — sunset-crowned megalithic cathedral | Asset | `{4}`, `{Y}{Y}{Y}`, `Command 2`: turn start draw 1; `Command 4`: EOT Mobilize 2; `Command 6`: allies `+2/+2` |
| 28 | `base.MobileFortress` | Mobile Fortress | **Slumbering Belfry Colossus** | Stone Gargoyle — dormant limestone titan clutching abbey ruins | `Gargoyle Defender` | `{5}`, `{Y}{Y}{Y}`, `0/5/5{S}`, `Defender`, `{1},{Use}`: ally `+2{S}`; grant `6{S}` → `Transform` |
| 29 | `base.MobileBulwark` `[GEN]` | Mobile Bulwark | **Awakened Spire Colossus** `[GEN]` | Stone Gargoyle (`pale_court_gold_gargoyle_colossus.png`) | `Gargoyle Defender` | `{5}`, `{Y}{Y}{Y}`, `2/6/6{S}`, `Defender`, `Reach`, `{1},{Use}`: ally `+3{S}`; `{2},{Use}`: Suppress |
| 30 | `base.OrbitalStrike` | Orbital Strike | **Judgement of the Eclipse** | Dusk-Vampire & Fae — burning solar eclipse incinerating unwarded trespassers | Action | `{5}`, `{Y}{Y}{Y}`, Destroy all units without Shield; remove all `{S}` from remaining & deplete them |
| 31 | `base.AegisCommander` | Aegis Commander | **Caelen, Birch-Weir Archon** | Twilight Fae (`pale_court_gold_fae_warden.png`) | `Fae Archon` | `{5}`, `{Y}{Y}{Y}`, `3/5/2{S}`, `Command 2`: others `+1/+1`; EOT ≥4 other ready allies → `Transform` |
| 32 | `base.AegisSectorDirector` `[GEN]` | Aegis Sector Director | **Caelen, Sovereign of Dusk** `[GEN]` | Twilight Fae — crowned antler-lord bathed in sunset gold | `Fae Sovereign` | `{5}`, `{Y}{Y}{Y}`, `4/6/3{S}`, `Command 2`: others `+1/+1`; `Command 3`: others `+1/+1` |
| 33 | `base.TotalContainmentMandate` | Total Containment Mandate | **The Eternal Eclipse** | Alt-Win Asset — burning sun locked in permanent twilight above Oathstones | Asset | `{5}`, `{Y}{Y}{Y}`, `Command 3`: turn start Mobilize 1; `Command 5`: EOT +1 dominion counter; ≥5 → win |
| 34 | `base.DirectorateApexRig` | Directorate Apex Rig | **Sovereign of the Old Blood** | Dusk-Vampire / Gargoyle Apex — colossal gilded vampire-titan leading the Court | `Vampire Champion` | `{6}`, `{Y}{Y}{Y}{Y}`, `5/5/4{S}`, `Trample`, `Command 3`: `+2/+2`; `Command 5`: others `+1/+1` |

---

### 4.2 Yellow Hybrid Cards (`set2.*`) — All 20 Cards (5 per Dual-Color Pair)

#### `{B}{Y}` — Parallax + The Pale Court *(Ley-Line Cartography & Ward Telemetry)*
| # | Current ID | Current Name | Proposed Pale Court Hybrid Name | Hybrid Lore & Art Direction | Preserved Mechanics |
| :-: | --- | --- | --- | --- | --- |
| 35 | `set2.ShieldSystemsAnalyst` | Shield Systems Analyst | **Ley-Ward Cartographer** | Parallax surveyor mapping golden Fae boundary runes (`Human Analyst`) | `{2}`, `{B}{Y}`, `1/3/1{S}`, ETB gain `{B}` |
| 36 | `set2.DefensiveCalculation` | Defensive Calculation | **Harmonic Ward-Weave** | Cyan telemetry rings locking around a golden Dusk Ward | `{2}`, `{B}{Y}`, Fast Action: ally `2{S}` EOT, draw 1 (`{B}{B}{Y}{Y}`: `3{S}`) |
| 37 | `set2.PredictiveShielding` | Predictive Shielding | **Oathstone Astrolabe** | Brass Parallax astrolabe tuned to golden standing-stone pulses | `{3}`, `{B}{Y}`, Asset: whenever you gain knowledge, ally `1{S}` EOT |
| 38 | `set2.ContingencyMatrix` | Contingency Matrix | **Stasis of the Weir** | Frozen cyan-and-gold reflections binding a trespasser in mist | `{3}`, `{B}{B}{Y}`, Fast Action, `Forecast 2`: Suppress enemy unit (`{B}{B}{Y}{Y}`: draw 1) |
| 39 | `set2.ContainmentTelemetryGrid` | Containment Telemetry Grid | **Meridian Ward-Array** | Field glass pylons wired into ancient golden boundary stones | `{4}`, `{B}{B}{Y}{Y}`, Asset: whenever you Forecast, ally `2{S}` EOT |

#### `{G}{Y}` — Primordial Strain + The Pale Court *(Wild-Fen Symbiosis & Living Stone)*
| # | Current ID | Current Name | Proposed Pale Court Hybrid Name | Hybrid Lore & Art Direction | Preserved Mechanics |
| :-: | --- | --- | --- | --- | --- |
| 40 | `set2.LivingRampart` | Living Rampart | **Moss-Grown Gargoyle** | Limestone sentinel overgrown with regenerative Strain vines (`Mutant Gargoyle`) | `{2}`, `{G}{Y}`, `1/3/1{S}`, survive combat dmg → heal `1{H}` |
| 41 | `set2.ArmoredSurvivor` | Armored Survivor | **Briar-Hide Lycan** | Scarred wolf-beast armored in grafted bark and golden runes (`Mutant Lycan`) | `{3}`, `{G}{Y}`, `2/3/1{S}`, 1st time/turn survive dmg or Shield absorbs → `+1/+1` |
| 42 | `set2.AdaptiveBulwark` | Adaptive Bulwark | **Heartwood Oathstone** | Living peat-tree fused around a cracked sunset-gold monolith | `{3}`, `{G}{Y}`, Asset: turn start ally `1{S}` EOT (`{G}{G}{Y}{Y}`: heal `2{H}`) |
| 43 | `set2.ReinforcedTissue` | Reinforced Tissue | **Bark-and-Ward Graft** | Golden sap sealing wounds into iron-hard bark plating | `{3}`, `{G}{G}{Y}`, Fast Action: ally `2{S}` EOT and `+1/+1` |
| 44 | `set2.ReactiveBioarmor` | Reactive Bioarmor | **Living Limestone Shell** | Regenerating stone-and-chitin carapace flaring gold on impact | `{4}`, `{G}{G}{Y}{Y}`, Asset: whenever ally survives dmg or Shield absorbs → `+0/+1` |

#### `{P}{Y}` — Hollow Covenant + The Pale Court *(Fallen Sanctuary & Eclipse Tithe)*
| # | Current ID | Current Name | Proposed Pale Court Hybrid Name | Hybrid Lore & Art Direction | Preserved Mechanics |
| :-: | --- | --- | --- | --- | --- |
| 45 | `set2.FallenGuardian` | Fallen Guardian | **Oath-Bound Martyr** | Chained Dusk-Vampire squire passing its golden ward at death (`Vampire Guardian`) | `{2}`, `{P}{Y}`, `2/2/1{S}`, When dies: another ally `2{S}` EOT |
| 46 | `set2.FuneralSentinel` | Funeral Sentinel | **Crypt-Gate Seraph** | Blindfolded watcher guarding ruined abbey tombs (`Angel Sentinel`) | `{2}`, `{P}{Y}`, `2/2/1{S}`, When dies: return unit cost `{1}` or less from discard to hand |
| 47 | `set2.MemorialWard` | Memorial Ward | **Chantry of Sunset Ash** | Candlelit gothic shrine honoring fallen wardens & seraphs | `{3}`, `{P}{Y}`, Asset: whenever ally dies, heal `1{H}` from target ally |
| 48 | `set2.FinalTribute` | Final Tribute | **Sacrament of the Dusk** | Willing sacrifice fueling twin golden eclipse wards | `{3}`, `{P}{P}{Y}`, Action: Sac ally; up to 2 other allies `2{S}` EOT, draw 1 |
| 49 | `set2.ReliquaryoftheFallen` | Reliquary of the Fallen | **Ossuary of the Eclipse** | Gilded bone reliquary radiating violet incense and sunset gold | `{4}`, `{P}{P}{Y}{Y}`, Asset: whenever other ally dies, ally `2{S}` EOT & gain `1{H}` |

#### `{R}{Y}` — Ash Front + The Pale Court *(Unchained Hunt & Dusk Raid)*
| # | Current ID | Current Name | Proposed Pale Court Hybrid Name | Hybrid Lore & Art Direction | Preserved Mechanics |
| :-: | --- | --- | --- | --- | --- |
| 50 | `set2.ShieldedSkirmisher` | Shielded Skirmisher | **Chain-Breaker Raider** | Escaped Lycan charging alongside Ash rebels in sunset dust (`Lycan Raider`) | `{2}`, `{R}{Y}`, `2/2/1{S}`, `Blitz`, on attack give another attacker `1{S}` EOT |
| 51 | `set2.CoveringFire` | Covering Fire | **Dusk-Torch Volley** | Alchemical fire-arrows covering a vampire knight's advance | `{2}`, `{R}{Y}`, Fast Action: deal 2 dmg to enemy unit; ally `1{S}` EOT (`{R}{R}{Y}{Y}`: 3 dmg) |
| 52 | `set2.VanguardCaptain` | Vanguard Captain | **Garrick, Pack-Lord** | Scarred Lycan war-leader rallying twilight raiders (`Lycan Commander`) | `{3}`, `{R}{Y}`, `3/3`, on attack give each other attacker `+1/+0` EOT |
| 53 | `set2.CoordinatedBarrage` | Coordinated Barrage | **Twilight Reckoning** | Coordinated street-fire and gargoyle dive-strike at dusk | `{3}`, `{R}{R}{Y}`, Fast Action: dmg = attacking allies; each attacker gains `1{S}` EOT |
| 54 | `set2.ForwardCommand` | Forward Command | **Hunting-Camp Beacon** | Blazing sunset-gold signal brazier outside a ruined border wall | `{4}`, `{R}{R}{Y}{Y}`, Asset: whenever ally attacks, give another attacker `2{S}` EOT |

---

### 4.3 Yellow & Dual-Yellow Tomes — All 11 Cards

| # | Current ID | Current Name | Proposed Pale Court Tome Name | Preserved Mechanics (100% Identical) |
| :-: | --- | --- | --- | --- |
| 55 | `base.DoctrineofOrder` | Doctrine of Order | **Chronicle of the Pale Court** | `Study: Gain {Y}{Y}.` |
| 56 | `base.CivilDefenseProtocol` | Civil Defense Protocol | **Rites of the Oathstone** | `Study: Gain {Y}. Create an Oathstone Cairn.` *(was `Shield Station`)* |
| 57 | `base.ProtectiveEngineering` | Protective Engineering | **Codex of the Standing Ring** | `Study: Gain {Y}. Create a Standing-Ring Weaver in your hand.` *(was `Shield Technician`)* |
| 58 | `base.SystemsEngineering` | Systems Engineering | **Ley-Line Cartography** | `Study: Gain {B}{Y}.` |
| 59 | `base.BiologicalEngineering` | Biological Engineering | **Fen-Root Symbiosis** | `Study: Gain {G}{Y}.` |
| 60 | `base.EternalLaw` | Eternal Law | **Concordat of Dusk** | `Study: Gain {P}{Y}.` |
| 61 | `base.JustWar` | Just War | **Oath of the Hunt** | `Study: Gain {R}{Y}.` |
| 62 | `set2.PredictiveDefense` | Predictive Defense | **Harmonic Augury** | `Study: Gain {B} or {Y}. Create a Harmonic Ward-Weave in your hand.` |
| 63 | `set2.BiologicalFortification` | Biological Fortification | **Living Sanctuary** | `Study: Gain {G} or {Y}. Create a Bark-and-Ward Graft in your hand.` |
| 64 | `set2.FuneralRites` | Funeral Rites | **Vigil of the Fallen** | `Study: Gain {P} or {Y}. Create an Oath-Bound Martyr in your hand.` |
| 65 | `set2.CombinedArms` | Combined Arms | **Pact of Torch and Fang** | `Study: Gain {R} or {Y}. Create a Dusk-Torch Volley in your hand.` |

---

## 5. Hollow Covenant (`{P}`) Re-Anchor: Angelic, Infernal & Old-God Patrons

### 5.1 Faction Lore Shift (Zero Vampires in `{P}`)

With **Vampires belonging 100% exclusively to `{Y}` The Pale Court**, Hollow Covenant (`{P}`) becomes far sharper, more terrifying, and more cohesive. Its mortal occult brokers, mortuary auditors, and ledger-priests no longer answer to aristocratic vampire houses; instead, they broker **Debt**, **Sacrifice**, **Drain**, and **Void recursion** on behalf of **Three Threshold Patrons**:

1. **The Penitential Choir (Blindfolded Fallen Seraphs):** Four-winged iron-armored angels cast out of an older celestial order (`covenant_seraph_inquisitor.png`). Blindfolded to enforce impartial balance, they swing censers of violet incense and demand literal soul-for-soul restitution.
2. **The Ledger-Demons (Infernal Debt-Brokers):** Tarnished-brass demonic collectors (`base.InfernalAccountant`, `base.SoulBroker`) who underwrite mortal desperation at predatory Essence interest (`Debt N`) and foreclose without mercy.
3. **The Unwritten Patrons (Abyssal Old Gods):** Colossal, silent, multi-eyed eldritch entities looming beyond the Threshold (`covenant_old_god_pact.png`). Mortal witnesses sign wax-sealed clauses they cannot fully read to borrow forbidden foresight and obliteration.

### 5.2 Complete Covenant Vampire & Bat Migration Audit

Every existing `{P}` card referencing Vampires or Bats is cleanly re-flavored to Angelic/Infernal/Old-God equivalents with **zero stat, cost, or mechanical changes**:

| Current ID | Current Name & Subtypes | Proposed `{P}` Angelic/Infernal/Old-God Name | New Subtypes | Preserved Mechanics (100% Identical) |
| --- | --- | --- | --- | --- |
| `base.Bat` `[GEN]` | Bat (`Beast, Bat`) | **Censer Wisp** *(or **Abyssal Cherub**)* | `Spirit` *(or `Demon`)* | `{1}`, `{P}`, `1/1`, `Evasive` `[GEN]` |
| `base.Vampireling` | Vampireling (`Vampire, Spawn`) | **Penitent Acolyte** *(or **Ash-Winged Cherub**)* | `Angel, Spawn` | `{2}`, `{P}`, `2/2`, `Drain`, `Evasive`; When dies: create a Censer Wisp |
| `base.RavenousVampire` | Ravenous Vampire (`Vampire, Predator`) | **Seraph of the Hollow Tithe** | `Angel, Predator` | `{6}`, `{P}{P}{P}`, `6/6`, `Drain`, `Evasive`; Attack dmg to opponent → create 2 Censer Wisps (`covenant_seraph_inquisitor.png`) |
| `base.ReanimationChamber` | Reanimation Chamber (`Asset`) | **Censer Ossuary** *(or keep name)* | `Asset` | `{2}`, `{P}{P}`, Whenever allied non-Wisp unit dies: create a Censer Wisp & lose `1{H}` |
| `base.InfernalAccountant` | Infernal Accountant (`Demon, Collector`) | **Infernal Accountant** *(keep name!)* | `Demon, Collector` | `{3}`, `{P}{P}`, `2/3`, Incur Debt → create Censer Wisp; repay Debt → allied Censer Wisps `+1/+1` |
| `set2.GravefrontSummoner` | Gravefront Summoner (`Human, Occultist`) | **Gravefront Summoner** *(keep name!)* | `Human, Occultist` | `{2}`, `{P}{P}{R}`, `2/2`, Whenever allied Blitz unit dies → create a Censer Wisp |
| *14 Patron/Blood Flavor Cards* | `TheBookofBlood`, `BloodPrice`, `BloodCommunion`, `FinalForeclosure`, `ForeclosureMark`, `SoulForeclosure`, `ASoulforaSoul`, `BloodAmmunition`, `BloodfireDemolitionist`, `Bloodrunner`, `CrimsonWarmonger`, `TheBloodworks`, `AncestralTissue`, `LastStand` | **Keep names** *(sacrificial blood-oaths ≠ vampires!)* | *Unchanged* | Update flavor text where `"Patron House"` implies vampires so it explicitly references **Fallen Seraphs, Infernal Brokers, and Abyssal Old Gods** (`covenant_old_god_pact.png`). |

---

## 6. `PALE-COURT-PDF-GATE` — Explicit User Sign-Off Checklist

Before `OMEN-PALE-COURT-SHIFT-001` executes any canonical edits to `Lore/`, `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, or `Client/`, please confirm your choices on these **6 gate items**:

- [ ] **`GATE-1` — Sunset-Gold Visual Identity & 5-Faction Cohesion:** Approve the Sunset-Gold (`#E8A638` / `#C27D24` / `#7A4E1D` / `#181412` / `#E5DCCB`) palette, crest (`pale_court_gold_crest.png`), and 5 lineage art directions for `{Y}` The Pale Court?
- [ ] **`GATE-2` — `Shield` (`{S}`) & `Mobilize N` Terminology:**
  - *Shield:* **Option A (Recommended):** Keep `Shield` (`{S}`) rules term, flavor as *Dusk Ward* in card titles/lore — OR **Option B:** Rename to `Ward`.
  - *Mobilize:* **Option A:** Keep `Mobilize N` — OR **Option B:** Rename to **`Rouse N`** (thematic awakening of dormant gargoyles, vampires, and packs).
- [ ] **`GATE-3` — `Command N` Terminology:** **Option A:** Keep `Command N` — OR **Option B:** Rename to **`Conclave N`** (or **`Court N`**).
- [ ] **`GATE-4` — `Suppress` & `Lockdown N` Terminology:** **Option A:** Keep `Suppress` & `Lockdown N` — OR **Option B:** Rename to **`Bind`** & **`Seal N`**.
- [ ] **`GATE-5` — Complete 65-Card `{Y}` Rename Matrix:** Approve the 1:1 renames across all 34 mono-Yellow cards, 20 Yellow hybrids, and 11 Yellow Tomes (preserving all stable `base.*`/`set2.*` IDs and 100% identical mechanics)?
- [ ] **`GATE-6` — Covenant (`{P}`) Patron Re-Anchor & `Bat` Token Name:** Approve re-anchoring Covenant to Fallen Seraphs, Infernal Brokers, and Abyssal Old Gods, renaming `base.RavenousVampire` → *Seraph of the Hollow Tithe*, `base.Vampireling` → *Penitent Acolyte*, and `base.Bat` → **`Censer Wisp`** (or **`Abyssal Cherub`** / **`Herald Imp`**)?
