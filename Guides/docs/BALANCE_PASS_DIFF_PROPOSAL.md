# OMEN — Balance Pass Diff Proposal (`OMEN-BALANCE-002` Phase 1)

> **Goal:** `OMEN-BALANCE-002` (Phase 1 — Design & Diff Proposal Only) · **Date:** 2026-12-11  
> **Authorization Boundary:** This document is a **pre-implementation diff proposal for explicit user sign-off**. It makes **zero** mutations to `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, `Client/`, or `GOALS.md`.  
> **Governing Authorities:** `Guides/OMEN_Color_Pie.md` (all 7 Option A rulings approved 2026-12-10; standing Ash Trample and Aegis Vigilance/Cancel bans removed by user), `Guides/docs/CARD_POOL_ANALYSIS.md`, `Guides/OMEN_Card_Text_Conventions.md`, and `Server/src/main/java/com/visitor/sets/token/UnitToken.java`.

---

## Executive Summary & Catalog Delta

| Metric | Current (`Guides/omen_cards.json`) | Proposed After Phase 2 | Net Change |
|---|---:|---:|---:|
| **Total Cards** | 257 | **272** | `+15` |
| **Main-Deckable Cards** | 226 | **239** | `+13` |
| **Generated-Only Cards** | 31 | **33** | `+2` (`base.Bat`, `base.Zombie`) |
| **Existing Cards Modified** | — | **37** | `0` stable `base.*` IDs renamed |
| **Mono-Red Main Units** | 7 (0 at E≥4) | **11** (3 at E=4–5) | `+4` |
| **Main `Insight` Enablers** | 3 (2 at E=7) | **9** (E=2–7: 6 Actions, 3 Units) | `+6` |
| **Asset Interaction Cards** | 0 | **6** (all 5 factions covered) | `+6` |
| **Narrow Blue `Cancel` Cards** | 0 | **1** (`SignalInterruption`) | `+1` |
| **Hand Disruption Cards** | 0 | **2** (`LedgerAudit`, `ComplianceHold`) | `+2` |
| **Opponent Discard `Purge` Cards** | 0 | **3** (`SoulForeclosure`, `SanctuaryQuarantine`, `RecycledBiomass`) | `+3` |

**Standing Convention Verification:**
- All 37 modified cards preserve their exact stable `base.*` IDs (including legacy `base.OutofCommision` and `base.ASoulforASoul`).
- All proposed card text obeys `Guides/OMEN_Card_Text_Conventions.md`: 1–5 repeated icons (`{B}{B}{B}{B}{B}`), >5 compact (`6{B}`), canonical icon order `{B} → {G} → {P} → {R} → {Y}`, paired signed stat modifiers (`+1{A}/+0{H}`, `-2{A}/-0{H}`, `+0{A}/+1{H}`), permanent-by-default duration, newline before every `{X} - ` threshold clause, `{Essence}, {Use}, [cost]:` order, zero retired `Research`/`Graft`, two-subtype Unit taxonomy (`Species`, `Role`), Dark Low Fantasy tone, and Aegis framed as a private/transnational security, containment, and defense consortium.

---

## 1. Color-Pie Break & Major Bend Fixes (10 Existing Cards — Approved Option A Rulings)

| Card ID (`Name`) | Ruling | Before (Printed) | After (Proposed) | Rationale |
|---|---|---|---|---|
| `base.Prick` (`Cheap Shot`) | **6A** | Colorless (`{}`), E=0, Fast Action: *"Deal 1 damage to any enemy."* | **Rec. A1:** Red (`{"RED": 1}`), **E=1**, Fast Action: *"Deal 1 damage to up to two target enemy units."* *(Alt A2: Colorless `{}`, E=1, Fast Action: "Deal 1 damage to target unit without Shield.")* | Eliminates 0-cost Colorless Fast burn and free Shield-stripping across all factions; distinct from Red's `Explosive Shot` (E=1 single-target 2/3 to any enemy). |
| `base.RealityRejection` (`Reality Rejection`) | **5A** | Blue (`{"BLUE": 4}`), E=5, Action: *"Return target enemy unit to its controller's hand.\n6{B} - Purge that unit instead."* | Blue (`{"BLUE": 4}`), E=5, Action: *"Displace target enemy unit or Asset 3.\n6{B} - Displace it 5 and draw a card instead."* | Removes mono-Blue permanent `Purge` (hard prohibition), adopts approved `Displace N`, and adds Asset coverage. |
| `base.SingularityProtocol` (`Singularity Protocol`) | **5A** | Blue (`{"BLUE": 3}`), E=5, Asset: *"The first time each turn you gain {B}, Forecast 2.\nWhenever you play an Action with a printed cost greater than the essence paid to play it, deal 1 damage to target enemy unit."* | Blue (`{"BLUE": 3}`), E=5, Asset: *"The first time each turn you gain {B}, Forecast 2.\nThe first time each turn you play a card for less than its printed cost, give target enemy unit -2{A}/-0{H} until end of turn and draw a card."* | Removes off-pie mono-Blue direct unit damage; wires cleanly to both `Insight` (Units & Actions) and `Extrapolate` with a once-per-turn draw guard. |
| `base.SpoilsofWar` (`Spoils of War`) | **4A** | Red (`{"RED": 2}`), E=3, Action: *"If your opponent lost {H} this turn, draw 2 cards.\n{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead."* | Red (`{"RED": 2}`), E=3, Action: *"Reveal the top 2 cards of your deck. Until end of turn, you may play them. At the end of your turn, purge any of those cards not played this way.\n{R}{R}{R} - If your opponent lost {H} this turn, reveal the top 3 cards instead."* | Converts Red's cheap raw draw-3 into OMEN-native impulse play, preserving Blue's draw primacy and Red's resource-exhaustion weakness. |
| `base.CombatSupplies` (`Combat Supplies`) | **4A** | Red (`{"RED": 1}`), E=2, Fast Action: *"Draw a card.\nIf you attacked with a unit this turn, draw an additional card."* | Red (`{"RED": 1}`), E=2, Fast Action: *"Discard a card, then draw 2 cards.\nIf you attacked with a unit this turn, target allied unit gains +1{A}/+0{H} until end of turn."* | Converts Fast E=2 Divination in Red into card-neutral rummage plus an on-pie combat-gated tempo buff. |
| `base.BlitzRobbers` (`Shock Raiders`) | **4A** | Red (`{"RED": 2}`), E=1, Fast Unit, `1/1/S0`, `Blitz`, `Transform`: *"Whenever this unit deals attack damage to a player, draw a card.\nTransform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders."* | Red (`{"RED": 2}`), E=1, Fast Unit, `1/1/S0`, `Blitz`, `Transform`: *"The first time this unit deals attack damage to your opponent, gain {1} this turn and draw a card.\nTransform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders."* | Removes repeatable Turn-1 Ophidian draw engine in Red; caps base form to one-shot cantrip + `{1}` burst. |
| `base.NotoriousRaiders` (`Notorious Raiders`, `generatedOnly`) | **4A** | Red (`{"RED": 2}`), E=1, Fast Unit, `2/2/S0`, `Blitz`: *"Whenever this unit deals attack damage to a player, draw a card."* | Red (`{"RED": 2}`), E=1, Fast Unit, `2/2/S0`, `Blitz`, **`Shrapnel: 1`**: *"Whenever this unit deals attack damage to your opponent, reveal the top card of your deck. Until end of turn, you may play it. At the end of your turn, purge it if it was not played this way."* | Upgrades transformed reward to impulse + approved `Shrapnel 1` instead of repeatable raw draw. |
| `base.EmergencyResupply` (`Emergency Resupply`) | **4A** | Yellow (`{"YELLOW": 1}`), E=2, Fast Action: *"Draw a card.\nIf you control a unit with Shield, draw an additional card."* | Yellow (`{"YELLOW": 1}`), E=2, Fast Action: *"Mobilize 1. Draw a card.\nIf an allied unit's Shield absorbed damage this turn, draw an additional card."* | Replaces trivial "control a Shield unit" draw-2 with defensive Shield-absorption gating + `Mobilize 1` cantrip floor. |
| `base.BarrierRecyclingSystem` (`Barrier Recycling System`) | **4A** | Yellow (`{"YELLOW": 2}`), E=2, Asset: *"The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn. Draw a card."* | Yellow (`{"YELLOW": 2}`), **E=3**, Asset: *"The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn.\n{Y}{Y}{Y} - Also draw a card."* | Moves repeatable Shield-absorb draw from E=2 to E=3 with `{Y}{Y}{Y}` mono-Yellow commitment. |
| `base.OrbitalStrike` (`Orbital Strike`) | **4A / §5.3** | Yellow (`{"YELLOW": 2}`), E=4, Action: *"Destroy all units without shields. Remove all shields from units with shields."* | Yellow (`{"YELLOW": 3}`), **E=5**, Action: *"Destroy all units without Shield, then remove all {S} from remaining units and deplete them."* | Raises cost to E=5 `{Y}{Y}{Y}` and depletes surviving shielded units (preventing immediate lethal crack-back and disabling `Command` readiness that turn). |

---

## 2. P0 Interaction, Dominated Rework & `Insight` Ecosystem

### 2.1 Existing Card Reworks & `Insight` Enablers (6 Existing Cards Modified)

| Card ID (`Name`) | Role | Before (Printed) | After (Proposed) | Rationale |
|---|---|---|---|---|
| `base.CalculatedErasure` (`Spatial Displacement`) | Dominated Rework + Blue Asset `Displace` + `Insight` | Blue (`{"BLUE": 3}`), E=4, Action, `keywords: {}`: *"Return target enemy unit to its controller's hand.\n{B}{B}{B}{B}{B} - Put it on top of its controller's deck instead."* | Blue (`{"BLUE": 2}`), **E=3**, **Fast Action**, **`keywords: {"Insight": 1}`**: *"Displace target enemy unit or Asset 3.\n{B}{B}{B}{B} - Displace it 4 instead."* | Eliminates 100% strict domination by `base.KnowledgeOverload`; provides Blue's Fast `Displace N` Asset+Unit answer (Decision 1A) and an E=3 `Insight 1` Action. |
| `base.CognitiveSuppression` (`Cognitive Suppression`) | `Insight` Enabler | Blue (`{"BLUE": 2}`), E=3, Fast Action, `keywords: {}` | Add **`"Insight": 1`** to `keywords` (cost, KR, text unchanged). | Expands E=3 `Insight` Action pool for `RealityArchitect` & `SingularityProtocol`. |
| `base.PhaseInterceptor` (`Phase Disruptor`) | `Insight` Enabler | Blue (`{"BLUE": 2}`), E=3, Unit (`2/3/S0`), `keywords: {}` | Add **`"Insight": 1`** to `keywords` (cost, KR, stats, text unchanged). | Gives `NeuralCollective` and `RealityArchitect` an E=3 `Insight` Unit. |
| `base.EnergyConversion` (`Cognitive Transduction`) | `Insight` Enabler | Blue (`{"BLUE": 2}`), E=2, Fast Action, `keywords: {}` | Add **`"Insight": 1`** to `keywords` (cost, KR, text unchanged). | Provides an E=2 `Insight 1` Fast Action to smooth Blue's early curve and trigger `SingularityProtocol`. |
| `base.ExperimentalBreakthrough` (`Experimental Breakthrough`) | `Insight` Enabler | Blue (`{"BLUE": 2}`), E=3, Action, `keywords: {"Forecast": 2}` | Add **`"Insight": 1`** (`keywords: {"Forecast": 2, "Insight": 1}`; cost, KR, text unchanged). | Connects `Forecast` and `Insight` engines at E=3. |
| `base.RecycledBiomass` (`Recycled Biomass`) | Green Tertiary Graveyard Hate (7A) | `GREEN+PURPLE` (`{"GREEN": 1, "PURPLE": 1}`), E=2, Action: *"Purge target unit card from your discard pile. Give target allied unit +2{A}/+2{H}.\n{G}{G}{P}{P} - Draw a card."* | Change `"from your discard pile"` → **`"from any discard pile"`** (all other fields unchanged). | Fulfills Decision 7A Green Tertiary graveyard hate cleanly via `GP` Assimilate with zero added bloat. |

### 2.2 New Interaction Cards (9 Main-Deckable Cards — Decisions 1A, 2A, 3A, 7A)

| New Card ID (`Name`) | Decision / Slot | Faction & KR | Cost | Type / Supertypes | Keywords | Exact Proposed Text |
|---|---|---|---:|---|---|---|
| `base.DemolitionCharge` (`Demolition Charge`) | **1A** (Red Primary Asset Destroy) | Red `{"RED": 1}` | `{2}` | `Fast Action` | `{}` | `Destroy target enemy Asset. Deal 1 damage to its controller.\n{R}{R}{R} - Deal 2 damage instead.` |
| `base.StructuralReclamation` (`Structural Reclamation`) | **1A** (Green Secondary Asset Destroy) | Green `{"GREEN": 2}` | `{3}` | `Action` | `{}` | `Destroy target enemy Asset. Heal 2{H} from target allied unit.\n{G}{G}{G} - Also give that allied unit +1{A}/+1{H}.` |
| `base.ForeclosureWrit` (`Foreclosure Writ`) | **1A** (Purple `Lien N` Asset/Unit Tax) | Purple `{"PURPLE": 2}` | `{2}` | `Action` | `{"Forecast": 1}` | `Lien target enemy unit or Asset 2.\n{P}{P}{P} - Lien it 3 instead.` |
| `base.ContainmentLockdown` (`Containment Lockdown`) | **1A** (Yellow `Lockdown N` Asset Disable) | Yellow `{"YELLOW": 1}` | `{2}` | `Fast Action` | `{}` | `Lockdown target enemy Asset 2. Draw a card.\n{Y}{Y}{Y} - Lockdown it 3 instead.` |
| `base.SignalInterruption` (`Signal Interruption`) | **2A** (Narrow Blue `Cancel`) | Blue `{"BLUE": 2}` | `{2}` | `Fast Action` | `{"Insight": 1}` | `Cancel target Action or Asset unless its controller pays {2}.\n{B}{B}{B}{B} - Cancel it unless its controller pays {4} instead.` |
| `base.LedgerAudit` (`Ledger Audit`) | **3A** (Purple Primary Discard) | Purple `{"PURPLE": 2}` | `{2}` | `Action` | `{}` | `Look at your opponent's hand and choose a non-Tome card in it. Your opponent discards that card and you lose 2{H}.` |
| `base.ComplianceHold` (`Compliance Hold`) | **3A** (Blue Secondary Reveal/Tax) | Blue `{"BLUE": 1}` | `{2}` | `Fast Action` | `{"Forecast": 1}` | `Look at your opponent's hand and choose a non-Tome card in it. That card costs {2} more to play until the end of your opponent's next turn.` |
| `base.SoulForeclosure` (`Soul Foreclosure`) | **7A** (Purple Primary Graveyard Purge) | Purple `{"PURPLE": 1}` | `{1}` | `Fast Action` | `{}` | `Purge up to 3 target cards from any discard piles. Heal 1{H} from you for each card purged this way.` |
| `base.SanctuaryQuarantine` (`Sanctuary Quarantine`) | **7A** (Yellow Secondary Graveyard Purge) | Yellow `{"YELLOW": 1}` | `{1}` | `Fast Action` | `{}` | `Purge up to 3 target cards from your opponent's discard pile. Give target allied unit 1{S} until end of turn.\n{Y}{Y}{Y} - Draw a card.` |

*(Blue `Displace N` Asset interaction is already covered by reworked `base.CalculatedErasure` [E=3 Fast] and `base.RealityRejection` [E=5], completing all five faction Asset-interaction identities.)*

---

## 3. P1 Curve, Stat Outliers, Loop Caps, Hybrid Differentiation & Alt-Win Tuning

### 3.1 New Mono-Red Top-End Units (4 Main-Deckable Units — Mono-Red Units 7 → 11)

| New Card ID (`Name`) | Subtypes | KR | Cost | Stats (`A/H/S`) | Keywords | Exact Proposed Text |
|---|---|---|---:|---|---|---|
| `base.CinderRowBreacher` (`Cinder Row Breacher`) | `["Human", "Sapper"]` | `{"RED": 2}` | `{3}` | `3/3/0` | `{"Shrapnel": 2}` | `When this unit enters play, deal 1 damage to target enemy unit. If that unit has Shield, remove 1{S} from it before dealing damage.` |
| `base.OrdnanceVanguard` (`Ordnance Vanguard`) | `["Human", "Gunner"]` | `{"RED": 2}` | `{4}` | `4/3/0` | `{"Blitz": 1, "Shrapnel": 2}` | `When this unit enters play, deal 2 damage to target enemy unit.` |
| `base.ScorchlineDemolisher` (`Scorchline Demolisher`) | `["Human", "Demolitionist"]` | `{"RED": 3}` | `{4}` | `5/4/0` | `{"Debt": 2}` | `Whenever this unit attacks, deal 2 damage to your opponent.` |
| `base.AshfrontSiegebreaker` (`Ashfront Siegebreaker`) | `["Human", "Insurgent"]` | `{"RED": 3}` | `{5}` | `5/5/0` | `{"Blitz": 1, "Shrapnel": 3}` | `When this unit enters play, deal 2 damage to each enemy unit.` |

### 3.2 Top Stat Outlier Trims (3 Existing Units Modified)

| Card ID (`Name`) | Before | After | Rationale |
|---|---|---|---|
| `base.ZombieAmalgam` (`Zombie Amalgam`) | E=3 `{"PURPLE": 2}`, `4/4/S0`, `Decay`, `Trample`, *"When this unit dies, create 2 Zombies with Decay."* | E=3 `{"PURPLE": 2}`, **`3/4/S0`**, **`Decay`** (remove `Trample`), text unchanged. | Trims `z = +3.01` outlier and keeps Purple `Trample` strictly Tertiary on E=4+ finishers (`CreditorofSouls`). |
| `base.RecklessMercenary` (`Reckless Mercenary`) | E=2 `{"RED": 1}`, `4/3/S0`, `Debt 3`, `Blitz`, `Transform` (8 attack damage → `InfamousMercenary` 5/4 `FirstStrike` `Blitz`). | E=2 `{"RED": 1}`, **`3/3/S0`**, `Debt 3`, `Blitz`, `Transform` (**6** attack damage → `InfamousMercenary`). | Trims `z = +2.30` Turn-2 4-damage Blitz clock while preserving the 2-hit Transform pacing. |
| `base.FuneralSentinel` (`Funeral Sentinel`) | E=2 `{"PURPLE": 1, "YELLOW": 1}`, `2/3/S1`, death recursion (`<= {1}` unit). | E=2 `{"PURPLE": 1, "YELLOW": 1}`, **`2/2/S1`**, text unchanged. | Trims `z = +1.43` outlier (`A+H+S` 6 → 5) while keeping replenishing Shield 1 + recursion intact. |

### 3.3 Per-Turn Caps on Uncapped Loop Snowballs (4 Existing Cards Modified)

| Card ID (`Name`) | Before | After | Rationale |
|---|---|---|---|
| `base.ChainReaction` (`Chain Reaction`) | *"Whenever an Action you control deals damage to an enemy unit, deal 1 damage to your opponent.\nWhenever an Action you control kills an enemy unit, create an Explosive Shot in your hand."* | *"Whenever an Action you control deals damage to an enemy unit, deal 1 damage to your opponent.\n**The first time each turn** an Action you control kills an enemy unit, create an Explosive Shot in your hand."* | Prevents infinite `Explosive Shot` chains against 1–2 Health token boards while keeping per-hit burn intact. |
| `base.EconomyofSouls` (`Economy of Souls`) | *"Whenever you sacrifice an allied unit, gain {1} this turn."* | *"Whenever you sacrifice an allied unit, gain {1} this turn. **This ability triggers at most three times each turn.**"* | Caps explosive ritual-chain burst at `{3}`/turn per copy while remaining a strong E=2 sacrifice engine. |
| `base.SynapticSymbiote` (`Synaptic Symbiote`) | *"When this unit enters play, gain {B}.\nWhenever you gain knowledge, give this unit +1{A}/+1{H}."* | *"When this unit enters play, gain {B}.\n**The first time each turn** you gain knowledge, give this unit +1{A}/+1{H}."* | Aligns with `Guides/multicolor_design_ideas.md` Synthesis once-per-turn cap; still counts its own ETB `{B}`. |
| `base.GenomeArchive` (`Genome Archive`) | E=5 `{"BLUE": 2, "GREEN": 2}`, Asset: *"Whenever you gain knowledge, give target allied unit +1{A}/+1{H}."* | **E=4** `{"BLUE": 2, "GREEN": 2}`, Asset: *"**The first time each turn** you gain knowledge, give target allied unit +1{A}/+1{H}."* | Aligns with Synthesis once-per-turn cap and lowers cost E=5 → E=4 to keep it Constructed/Draft viable. |

### 3.4 Blue-Hybrid Duplicate Action Differentiation (3 Existing Dual-Color Cards Reworked)

| Card ID (`Name`) | Pair (Theme) | Before (Overlapping Pair) | After (Proposed Distinct Role) | Rationale |
|---|---|---|---|---|
| `base.DirectedEvolution` (`Directed Evolution`) | `BG` (Synthesis) | E=3 `{"BLUE": 2, "GREEN": 1}`, Action: *"Give target allied unit +1{A}/+1{H}.\n{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.\nDraw a card."* *(overlapped `EvolutionaryInsight`)* | E=3 `{"BLUE": 2, "GREEN": 1}`, Action, **`keywords: {"Forecast": 2}`**: *"Gain {B}. Target allied unit deals damage equal to its Attack to target enemy unit.\n{B}{B}{G}{G} - Give that allied unit +1{A}/+1{H} before it deals damage."* | Gives `BG` interactive Green bite removal + `{B}` gain that directly triggers `SynapticSymbiote` and `GenomeArchive`. |
| `base.CalculatedAssault` (`Ballistic Analysis`) | `BR` (Overclock) | E=3 `{"BLUE": 1, "RED": 2}`, Fast Action: *"Deal 2 damage to target enemy unit.\n{B}{B}{R}{R} - Deal 4 damage instead.\nDraw a card."* *(overlapped `CombustionFormula`)* | E=3 `{"BLUE": 1, "RED": 2}`, **Asset**, `supertypes: []`: *"The first time each turn you gain {B}, deal 1 damage to any enemy.\n{1}, {Use}: Forecast 1."* | Fills `BR`'s empty Asset slot (0 → 1) with an Overclock `{B}`-to-burn engine. |
| `base.ContingencyMatrix` (`Contingency Matrix`) | `BY` (Protocol) | E=3 `{"BLUE": 2, "YELLOW": 1}`, Fast Action: *"Give target allied unit 2{S} until end of turn. Draw a card.\n{B}{B}{Y}{Y} - Draw an additional card."* *(overlapped `DefensiveCalculation`)* | E=3 `{"BLUE": 2, "YELLOW": 1}`, Fast Action, **`keywords: {"Forecast": 2}`**: *"Suppress target enemy unit.\n{B}{B}{Y}{Y} - Draw a card."* | Distinct Protocol tempo-control Fast Action pairing Yellow `Suppress` with Blue `Forecast 2`/draw. |

### 3.5 Win-More Alternate Victory Threshold Tuning (3 Existing Assets Modified)

| Card ID (`Name`) | Before | After | Rationale |
|---|---|---|---|
| `base.TheFinalEvolution` (`The Final Evolution`) | *"...at least three transformed units, each with at least **7{A} and 7{H}**, you win the game."* | *"...at least three transformed units, each with at least **5{A} and 5{H}**, you win the game."* | Achievable before 21+ power of Trample units already ends combat. |
| `base.TheGreatOffering` (`The Great Offering`) | *"...at least **20** soul counters, you win the game."* | *"...at least **14** soul counters, you win the game."* | Achievable in dedicated sacrifice shells without being strictly slower than `TheBloodworks`/`MassExecution`. |
| `base.TotalWar` (`Total War`) | *"...at least **25** assault counters, you win the game."* | *"...at least **15** assault counters, you win the game."* | Realistic threshold alongside the 4 new mono-Red Units before lethal damage already closes the match. |

---

## 4. Folded `OMEN-CARDS-002` Text Polish, §13.14 Rules Ruling & Token Schema

### 4.1 Exact Wording & Fortify Text Fixes (8 Existing Cards Modified)

| Card ID (`Name`) | Field | Before | After |
|---|---|---|---|
| `base.AcceleratedMutation` (`Accelerated Mutation`) | `text` | `"Give a allied unit +1{A}/+2{H}. Heal 2{H} from it."` | `"Give an allied unit +1{A}/+2{H}. Heal 2{H} from it."` |
| `base.ExperimentalSerum` (`Mutagenic Serum`) | `text` | `"Deal 1 damage to a allied unit. If it survives, give it +2{A}/+2{H}."` | `"Deal 1 damage to an allied unit. If it survives, give it +2{A}/+2{H}."` |
| `base.Contagion` (`Mass Extinction`) | `text` | `"Destroy all units. Lose 1{H} for each enemy destroyed unit."` | `"Destroy all units. Lose 1{H} for each enemy unit destroyed this way."` |
| `base.ASoulforASoul` (`A Soul for A Soul`) | `name` | `"A Soul for A Soul"` | `"A Soul for a Soul"` |
| `base.OutofCommision` (`Marked for Death`) | `text` | `"Destroy target enemy unit with cost 4 or less."` | `"Destroy target enemy unit with cost {4} or less."` |
| `base.ProtectiveField` (`Protective Field`) | `text` | `"Target allied unit gains 1{S} until end of turn.\n{Y}{Y} - That unit gains 1{S} instead."` | `"Give target allied unit 1{S} until end of turn.\n{Y}{Y} - Give it 1{S} instead."` |
| `base.ArmoredSurvivor` (`Armored Survivor`) | `text` | `"Whenever this unit survives damage, give it +1{A}/+1{H}."` | `"The first time each turn this unit survives damage or its Shield absorbs damage, give it +1{A}/+1{H}."` |
| `base.BastionEvolution` (`Reactive Bioarmor`) | `text` | `"Whenever an allied unit survives damage, give it +0{A}/+1{H}."` | `"Whenever an allied unit survives damage or its Shield absorbs damage, give it +0{A}/+1{H}."` |

### 4.2 Proposed `Guides/OMEN_Rules_Reference.md` §13.14 Ruling (`Protective Field` & Shield-Absorption vs. *"survives damage"*)

Add the following binding clarification to `Guides/OMEN_Rules_Reference.md` §13.14 (and Approved Design Clarifications):

1. **Shield-Absorption vs. *"survives damage"* (Recommended — Option 1: Preserve Global Invariant + Explicit Fortify Bridge):**
   - **Global Rule Preserved:** *"Survives damage"* and all damage-taken triggers (`Adapt`, `Evolutionary Incubator`, `Living Rampart`, `Drain`, etc.) strictly require **at least 1 point of actual Health damage** dealt to the unit after Shield absorption. Damage that is completely absorbed by Shield does **not** count as *"survives damage"*.
   - **Fortify (`GREEN+YELLOW`) Resolution:** Because `base.ArmoredSurvivor` (`2/3/S1`) and `base.BastionEvolution` are explicitly designed to bridge Green survival with Yellow Shield, their card text is updated to trigger on **`"survives damage or its Shield absorbs damage"`** (with a once-per-turn cap on `ArmoredSurvivor` to prevent multi-packet snowballing). This resolves the `GREEN+YELLOW` anti-synergy without breaking OMEN's standing global Shield-absorption invariant.
   - *(Alternative Option 2 — NOT Recommended: Redefine `"survives damage"` globally to include fully Shield-absorbed damage. Rejected because it contradicts the standing approved clarification in `OMEN_Rules_Reference.md` §Approved design clarifications and alters `Adapt` and `Evolutionary Incubator` interactions.)*
2. **`base.ProtectiveField` Permanent-vs-Temporary Shield Clarification:**
   - Base mode (`"Give target allied unit 1{S} until end of turn."`) grants **temporary Shield** (increases current Shield only; expires at end of turn; does not replenish).
   - `{Y}{Y}` threshold replacement (`"Give it 1{S} instead."`) omits duration per OMEN's permanent-by-default convention and grants **permanent Shield** (increases both current and maximum Shield; replenishes at the controller's turn start).

### 4.3 Proposed `generatedOnly` JSON Entries for `Bat` and `Zombie` Tokens (2 New Entries)

Derived directly from `Server/src/main/java/com/visitor/sets/token/UnitToken.java` (`Bat_1_1` and `Zombie_2_2`):

```json
{
  "id": "base.Bat",
  "name": "Bat",
  "types": ["Unit"],
  "supertypes": [],
  "subtypes": ["Beast", "Bat"],
  "essenceCost": 1,
  "knowledgeRequirements": {"PURPLE": 1},
  "printedStats": {"attack": 1, "health": 1, "shield": 0},
  "keywords": {"Evasive": 1},
  "text": "",
  "designId": null,
  "generatedOnly": true
}
```

```json
{
  "id": "base.Zombie",
  "name": "Zombie",
  "types": ["Unit"],
  "supertypes": [],
  "subtypes": ["Undead", "Zombie"],
  "essenceCost": 2,
  "knowledgeRequirements": {"PURPLE": 1},
  "printedStats": {"attack": 2, "health": 2, "shield": 0},
  "keywords": {"Decay": 1},
  "text": "",
  "designId": null,
  "generatedOnly": true
}
```

*(Note: `subtypes` follows `OMEN_Card_Text_Conventions.md` §9 two-subtype taxonomy while preserving `"Bat"` and `"Zombie"` for `base.Reanimator` and `base.Ressurrector` subtype checks; Phase 2 will verify `UnitToken.java` subtype list parity.)*

---

## 5. User Sign-Off Checklist (Required Before Phase 2 Implementation)

Please confirm approval (or specify adjustments) for the following items to unlock `OMEN-BALANCE-002` Phase 2 (`Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, `Client/decks/`):

- [ ] **Item 1 (`base.Prick`):** Approve **Rec. A1** (move to Red `{R}`, E=1 Fast: *"Deal 1 damage to up to two target enemy units."*) **or** select **Alt A2** (Colorless, E=1 Fast: *"Deal 1 damage to target unit without Shield."*).
- [ ] **Item 2 (Color-Pie Fixes — §1):** Approve the 9 other Color-Pie / Draw / Sweeper reworks (`RealityRejection`, `SingularityProtocol`, `SpoilsofWar`, `CombatSupplies`, `BlitzRobbers`/`NotoriousRaiders`, `EmergencyResupply`, `BarrierRecyclingSystem`, `OrbitalStrike`).
- [ ] **Item 3 (P0 Interaction & `Insight` — §2):** Approve the 6 existing reworks (`CalculatedErasure`, 4 `Insight 1` additions, `RecycledBiomass`) + 9 new interaction cards (`DemolitionCharge`, `StructuralReclamation`, `ForeclosureWrit`, `ContainmentLockdown`, `SignalInterruption`, `LedgerAudit`, `ComplianceHold`, `SoulForeclosure`, `SanctuaryQuarantine`).
- [ ] **Item 4 (P1 Curve, Outliers, Caps, Hybrids, Alt-Win — §3):** Approve the 4 new mono-Red Units (`CinderRowBreacher`, `OrdnanceVanguard`, `ScorchlineDemolisher`, `AshfrontSiegebreaker`), 3 stat trims, 4 per-turn caps, 3 Blue-hybrid Action differentiations, and 3 alt-win threshold reductions.
- [ ] **Item 5 (Folded `CARDS-002` — §4):** Approve the 8 text/Fortify polish edits, §13.14 **Option 1** Shield-absorption + `ProtectiveField` ruling, and the `base.Bat` / `base.Zombie` `generatedOnly` JSON entries.
