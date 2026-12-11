# OMEN Card Pool — Mechanics, Cohesion & Balance Analysis

> **Status:** Analysis-Only Report (`OMEN-BALANCE-001`) · **Date:** 2026-12-11  
> **Source Snapshot:** `Guides/omen_cards.json` (**257** total cards: **226** main-deckable, **31** generated-only) audited against `Guides/OMEN_Rules_Reference.md`, `Guides/design_ideas.md`, and `Guides/multicolor_design_ideas.md`.  
> **Authorization Boundary:** This document contains **no** card-data or engine mutations. All recommendations in Section 5 require explicit user approval before modifying `Guides/omen_cards.json`, `Server/`, or `Client/`.

---

## Executive Summary & Headline Findings

The OMEN 257-card base pool demonstrates strong structural discipline: **100% compliance** with all color-pie and retired-keyword invariants (0 Red Trample, 0 Yellow Vigilance/Cancel, 0 Research/Graft), **26/26** intact Transform links, a clean **36-Tome** knowledge-fixing matrix, and crisp mono-faction mechanical identities. However, quantitative auditing exposes **five high-impact structural and balance gaps**:

1. **Zero Non-Unit Interaction Vacuum:** Across all 257 cards, there are **0 Asset-removal/interaction cards**, **0 Stack-cancel cards**, and **0 opponent hand-disruption cards** — leaving all **43** main-deckable Assets, **5** Alternate Victory Assets, and **5** Transform Assets permanently unanswerable once resolved.
2. **Severe `Insight` Enabler Famine & Near-Dead-End Payoff:** Only **3** main-deckable cards carry the `Insight` keyword (`base.RealityArchitect` E=4, `base.ParallaxEntity` E=7, `base.AbsoluteUnderstanding` E=7), yet **4** Blue cards depend on playing `Insight` or discounted cards (`base.RealityArchitect` Transform, `base.NeuralCollective`, `base.QuantumReactor`, and `base.SingularityProtocol` — whose second ability triggers on discounted **Actions**, matching literally **1** card in the entire game: `base.AbsoluteUnderstanding`).
3. **100% Strictly Dominated Card & Redundant Hybrid Slots:** `base.KnowledgeOverload` (E=4, `{B}{B}{B}`, `Forecast 1`) is **strictly superior** to `base.CalculatedErasure` (E=4, `{B}{B}{B}`, identical text and `{B}{B}{B}{B}{B}` threshold, no `Forecast`). Additionally, 3 of the 5-card dual-color pairs (`BLUE+GREEN`, `BLUE+RED`, `BLUE+YELLOW`) spend 2 of their 5 slots on near-duplicate Actions.
4. **Mono-Red Unit Famine & Purple+Red Hybrid Bloat:** Mono-Red has only **7** main-deckable Units (0 costing 4+ Essence; average Unit cost `2.00`), compared to 10–13 in every other faction, while `PURPLE+RED` has **12** hybrid cards (6 Units) vs. **5** in each of the other 9 dual-color pairs (`2.4×` disparity).
5. **Colorless 0-Cost Ping & Shield/Removal Polarity:** `base.Prick` (E=0 Colorless Fast Action, 1 damage to any enemy) is the sole non-Tome Colorless card, giving every faction free Shield-stripping and trigger enabling. Meanwhile, Aegis (Yellow) Units average the highest total durability per Essence (`2.18` `(A+H+S)/E`) with replenishing permanent Shields, polarizing matchups against Red's damage-based removal while `base.OrbitalStrike` acts as a one-sided sweeper.

---

## 1. Objective Card-Pool Distribution Metrics

### 1.1 Pool & Faction Breakdown

| Faction / Pair | Planned Theme | Main-Deckable | Generated-Only | Total | Units (Main) | Actions | Fast Actions | Assets | Tomes |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| **BLUE** (Parallax) | Knowledge / Insight / Forecast | 26 | 6 | 32 | 11 | 5 | 4 | 6 | 0 |
| **GREEN** (Strain) | Growth / Adapt / Transform | 28 | 7 | 35 | 13 | 7 | 2 | 6 | 0 |
| **PURPLE** (Covenant) | Sacrifice / Death / Debt | 28 | 6 | 34 | 12 | 6 | 4 | 6 | 0 |
| **RED** (Ash) | Blitz / Burn / Tempo | 24 | 6 | 30 | **7** | 7 | 3 | 7 | 0 |
| **YELLOW** (Aegis) | Shield / Mobilize / Command | 26 | 6 | 32 | 10 | 3 | 7 | 6 | 0 |
| **BLUE+GREEN** | Synthesis | 5 | 0 | 5 | 2 | 2 | 0 | 1 | 0 |
| **BLUE+PURPLE** | Forbidden Knowledge | 5 | 0 | 5 | 2 | 2 | 0 | 1 | 0 |
| **BLUE+RED** | Overclock | 5 | 0 | 5 | 3 | 0 | 2 | 0 | 0 |
| **BLUE+YELLOW** | Protocol | 5 | 0 | 5 | 1 | 0 | 2 | 2 | 0 |
| **GREEN+PURPLE** | Assimilate | 5 | 0 | 5 | 2 | 2 | 0 | 1 | 0 |
| **GREEN+RED** | Bloodrush | 5 | 0 | 5 | 2 | 0 | 2 | 1 | 0 |
| **GREEN+YELLOW** | Fortify | 5 | 0 | 5 | 2 | 0 | 1 | 2 | 0 |
| **PURPLE+RED** | Martyrdom | **12** | 0 | **12** | **6** | 3 | 2 | 1 | 0 |
| **PURPLE+YELLOW** | Memorial | 5 | 0 | 5 | 2 | 1 | 0 | 2 | 0 |
| **RED+YELLOW** | Formation | 5 | 0 | 5 | 2 | 0 | 2 | 1 | 0 |
| **COLORLESS** | Tomes + `base.Prick` | 37 | 0 | 37 | 0 | 0 | 1 | 0 | 36 |
| **Total** | | **226** | **31** | **257** | **77** | **38** | **32** | **43** | **36** |

**Tome Architecture (36 cards, `essenceCost: null`):** Completely symmetric across all 5 factions and 10 pairs:
- **5** mono double-pip Tomes (`Xenoengineering`, `PersonalRelations`, `MysticalMixology`, `TacticalBriefing`, `PathofEnlightenment`)
- **10** dual both-pip Tomes (`TransformYourself`, `NeuromancyVolI`, `ArtofWar`, `EndlessSkies`, `DarkPhonebook`, `DestructiveLeadership`, `Naturality`, `HorrorsinBattle`, `EternalLaw`, `JustWar`)
- **5** mono pip + create generated Asset in play (`PrinciplesofPrediction` → `PredictionTerminal`, `AppliedRegeneration` → `IncubationPod`, `ScriptureoftheDeparted` → `BoneAltar`, `UrbanWarfareManual` → `AmmunitionCache`, `CivilDefenseProtocol` → `ShieldStation`)
- **5** mono pip + create card in hand (`AdvancedCognitiveTheory`, `EncyclopediaofMutations`, `TheForbiddenTestament`, `ImprovisedDemolitions`, `ProtectiveEngineering`)
- **10** dual-choice pip + create card in hand (`Bioinformatics`, `OccultSciences`, `BallisticTheory`, `PredictiveDefense`, `Necrobiology`, `CombatEvolution`, `BiologicalFortification`, `RitesofRuin`, `FuneralRites`, `CombinedArms`)
- **1** 5-color flexible Tome (`UniversalCompendium`: choose any 1 pip + `Forecast 1`)

### 1.2 Essence Cost Curves & Knowledge Depth (Main-Deckable, Non-Tome, N = 190)

| Faction | E=0 | E=1 | E=2 | E=3 | E=4 | E=5 | E=6 | E=7+ | Mean E | Med E | Max E | Mean Pips | `>=3` Pips | Threshold Upgrades |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **ALL_MAIN** | 1 | 19 | 59 | 58 | 31 | 13 | 7 | 2 | 2.93 | 3.0 | 7 | — | — | 50 |
| **BLUE** | 0 | 2 | 5 | 8 | 3 | 5 | 1 | 2 | **3.58** | 3.0 | 7 | **2.54** | **11** (42%) | **16** (62%) |
| **GREEN** | 0 | 2 | 8 | 8 | 7 | 1 | 2 | 0 | 3.11 | 3.0 | 6 | 2.11 | 8 (29%) | 7 (25%) |
| **PURPLE** | 0 | 5 | 11 | 5 | 5 | 1 | 1 | 0 | 2.61 | 2.0 | 6 | 1.82 | 5 (18%) | 4 (14%) |
| **RED** | 0 | 5 | 8 | 7 | 2 | 1 | 1 | 0 | **2.54** | 2.0 | 6 | **1.75** | 5 (21%) | 2 (8%) |
| **YELLOW** | 0 | 3 | 7 | 7 | 5 | 3 | 1 | 0 | 3.04 | 3.0 | 6 | 1.92 | 7 (27%) | 6 (23%) |
| **ALL_HYBRID** | 0 | 2 | 20 | 23 | 9 | 2 | 1 | 0 | 2.86 | 3.0 | 6 | **2.72** | **29** (51%) | 15 (26%) |
| **COLORLESS** | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0.00 | 0.0 | 0 | 0.00 | 0 | 0 |

**Key Curve Observations:**
- **Blue is markedly top-heavy:** Mean Essence `3.58` (+0.65 above pool average) and mean Knowledge `2.54` pips, with 7 cards requiring 4 `{B}` pips (`AbsoluteUnderstanding`, `CognitiveOverseer`, `ParallaxEntity`, `QuantumReactor`, `RealityRejection`, `SingularityManifestation`, `TheTheoryofEverything`). While Blue has 14 non-Tome `{B}` generators (6 mono-Blue, 8 Blue-hybrid), its early board defense at E=1–2 is thin (only 2 Units: `JuniorResearcher` 1/1 and `KnowledgeHarvester` 1/3).
- **Hybrid Knowledge Steepness:** Over half of hybrid cards (**29/57**, 51%) require `>=3` total Knowledge pips (and 11 require 4–5 pips), while 15 also carry 4-pip `{X}{X}{Y}{Y}` threshold upgrades (`base.AcceleratedWarhead` requires `{B}{B}{B}{R}{R}` = 5 pips). This is healthy for Constructed with dual-pip Tomes, but harsh in Draft where dual-pip Tomes are scarce.

### 1.3 Keyword Frequency & Color-Pie Invariant Audit

| Keyword (Structured) | Main | Gen | Total | Faction Distribution (All) | Status / Notes |
|---|---:|---:|---:|---|---|
| `Transform` | 26 | 0 | 26 | G:6, B:5, P:5, R:5, Y:5 | Universal; well-distributed |
| `Blitz` | 12 | 2 | 14 | R:6, PR:3, BR:2, GR:2, RY:1 | Clean Red primary |
| `Evasive` | 6 | 4 | 10 | B:5, P:3, Y:2 | Healthy flying/evasion spread |
| `Command` | 8 | 2 | 10 | Y:10 | Clean Yellow primary |
| `Debt` | 9 | 1 | 10 | P:5, R:4, PR:1 (+`DoomsdayCultist` text) | Clean Purple/Red primary/secondary |
| `Forecast` | 7 | 1 | 8 | B:5, P:3 (+15 main text mentions) | Clean Blue/Purple |
| `Adapt` | 4 | 4 | 8 | G:8 | Clean Green primary |
| `Trample` | 3 | 5 | 8 | G:5, P:2, Y:1 (**R:0**) | **Invariant PASS** (0 Red) |
| `Regenerate` | 1 | 5 | 6 | G:6 | **Under-represented on main cards** (1) |
| `Deadly` | 2 | 3 | 5 | P:5 | Clean Purple; low main count (2) |
| `Drain` | 3 | 2 | 5 | P:5 | Clean Purple |
| `Insight` | **3** | 1 | 4 | B:4 | **Critically under-supported** (see §2.2) |
| `Harvest` | 4 | 0 | 4 | G:4 | Clean Green |
| `Killer` | 2 | 1 | 3 | G:3 | Low count (2 main) |
| `Mobilize` | 2 | 0 | 2 | Y:2 (+6 main text mentions = 8 total) | Healthy via Action/Asset text |
| `Decay` | 2 | 0 | 2 | P:2 (+`ViolentResurrection` text) | Low count (2 main) |
| `Defender` | **1** | 1 | 2 | Y:2 | **Single-card mechanic** (`Fortress`) |
| `Retaliate` | **1** | 1 | 2 | Y:2 | **Single-card mechanic** (`SecurityOfficer`) |
| `FirstStrike` | **0** | 2 | 2 | R:2 | **Transform-only** (0 main cards) |
| `Reach` | **0** | 2 | 2 | Y:2 | **Transform-only** (0 main cards) |

**Color-Pie & Retired-Keyword Invariant Audit:**
- **No Red Trample (mono or hybrid):** **PASS (0 violations)**
- **No Yellow Vigilance (mono or hybrid):** **PASS (0 violations)**
- **No Yellow Cancel (mono or hybrid):** **PASS (0 violations)**
- **No Retired `Research` or `Graft`:** **PASS (0 violations)**

### 1.4 Transform Chains & Generated-Only Audit

- **26 Transform sources → 26 generated-only targets:** 100% valid `transformInto` references, 0 broken IDs, 0 multi-step chains, 0 cycles.
  - **21 Unit-to-Unit Transforms:** Blue (4), Green (5), Purple (4), Red (4), Yellow (4).
  - **5 Asset Transforms (all E=2, 2 pips):** 3 Asset-to-Unit (`ProbabilityEngine` → `OracleofSingularity`, `EvolutionaryIncubator` → `TheProgenitor`, `AltarofAscension` → `TheUnhallowed`) and 2 Asset-to-Asset (`WeaponsDevelopmentFacility` → `DoomsdayArsenal`, `CitadelConstructionSite` → `TheIronCitadel`).
- **5 Non-Transform Generated-Only Assets:** Exact 1-to-1 match with the 5 mono-faction Asset-creating Tomes (`PredictionTerminal`, `IncubationPod`, `BoneAltar`, `AmmunitionCache`, `ShieldStation`). Zero orphaned generated-only entries.
- **Unlisted Dynamic Tokens:** `Bat` (created by 5 cards: `GravefrontRecruiter`, `InfernalAccountant`, `RavenousVampire`, `Reanimator`, `Vampireling`) and `Zombie` (created by 2 cards: `Ressurrector`, `ZombieAmalgam`) are **not** listed as `generatedOnly` entries in `Guides/omen_cards.json`, unlike `Stormtrooper`, `Sentry`, and `Bloodrunner`. Their printed stats/keywords are invisible to JSON-driven tools, deckbuilders, and players inspecting card tooltips.

### 1.5 Unit Stat-to-Cost Efficiency Baselines (Main-Deckable Units, N = 77)

| Essence Cost | N | Avg A | Avg H | Avg S | Avg A+H | Avg A+H+S | StdDev (A+H+S) | Baseline Rule of Thumb |
|---:|---:|---:|---:|---:|---:|---:|---:|---|
| **1** | 8 | 1.12 | 1.12 | 0.12 | 2.25 | 2.38 | 0.52 | 1/1 + ability (or 1/2) |
| **2** | 23 | 1.78 | 2.26 | 0.30 | 4.04 | 4.35 | 1.15 | 2/2 or 1/3 + ability |
| **3** | 26 | 2.31 | 2.92 | 0.19 | 5.23 | 5.42 | 0.86 | 2/3 or 3/2 + ability |
| **4** | 9 | 3.00 | 4.11 | 0.22 | 7.11 | 7.33 | 1.32 | 3/4 or 4/4 + ability |
| **5** | 5 | 2.40 | 5.60 | 1.40 | 8.00 | 9.40 | 0.89 | 3/5/S2 or 5/5 |
| **6** | 5 | 5.40 | 5.40 | 0.80 | 10.80 | 11.60 | 1.67 | 5/5 to 6/6 + high-impact |
| **7** | 1 | 6.00 | 6.00 | 0.00 | 12.00 | 12.00 | 0.00 | 6/6 Evasive + draw 3 (`ParallaxEntity`) |

**Unit Efficiency by Faction:**
- **YELLOW:** `n=10`, avg E=`3.40`, avg `(A+H)/E = 1.59` (lowest), avg **`(A+H+S)/E = 2.18`** (**highest** — permanent replenishing Shields add `+0.59` effective stat/E)
- **GREEN:** `n=13`, avg E=`3.15`, avg `(A+H)/E = 2.03`, avg `(A+H+S)/E = 2.03`
- **RED:** `n=7`, avg E=`2.00`, avg `(A+H)/E = 2.02`, avg `(A+H+S)/E = 2.02`
- **PURPLE:** `n=12`, avg E=`3.08`, avg `(A+H)/E = 2.01`, avg `(A+H+S)/E = 2.01`
- **HYBRID:** `n=24`, avg E=`2.67`, avg `(A+H)/E = 1.89`, avg `(A+H+S)/E = 2.00`
- **BLUE:** `n=11`, avg E=`3.64`, avg `(A+H)/E = 1.70`, avg `(A+H+S)/E = 1.70` (lowest overall raw stats, compensated by Knowledge/Forecast/Insight)

---

## 2. Mechanical Integrity, Rules Cohesion & Complexity Audit

### 2.1 Non-Unit Interaction Vacuum (Critical Structural Risk)
- **Assets (43 main + 7 generated):** **0** cards in the entire 257-card pool can destroy, purge, bounce, or suppress an enemy Asset. Because OMEN also has **0** `Cancel` (stack counter) cards and **0** opponent hand-disruption cards, every resolved Asset is permanent for the rest of the match.
- **Gameplay Consequence:** Build-around Assets (`base.Reanimator`, `base.TheBloodworks`, `base.ChainReaction`, `base.DirectorateHeadquarters`, `base.CommandCenter`), Asset-to-Asset Transforms (`base.DoomsdayArsenal`, `base.TheIronCitadel`), and all 5 Alternate Victory Assets (`base.TheTheoryofEverything`, `base.AbsoluteDominion`, etc.) cannot be answered directly. Matches against Asset-centric decks collapse into pure damage races, undermining control/midrange interactivity.

### 2.2 Under-Supported, Single-Card & Dead-End Mechanics
1. **`Insight` Bottleneck (Critical):**
   - **Enablers (3 main):** `base.RealityArchitect` (E=4, Insight 1), `base.ParallaxEntity` (E=7, Insight 2), `base.AbsoluteUnderstanding` (E=7, Insight 3).
   - **Payoffs (4 main):** `base.RealityArchitect` (Transform: *play 3 other cards with Insight while in play*), `base.NeuralCollective` (E=3, buffs self and *other allied units with Insight* — only 2 other Insight units exist!), `base.QuantumReactor` (E=5, draw on first Insight card/turn), `base.SingularityProtocol` (E=5, *Whenever you play an Action with a printed cost greater than the essence paid to play it, deal 1 damage* — **literally only 1 card in the entire game**, `base.AbsoluteUnderstanding`, can ever trigger this!).
   - In Draft (30–40 cards), `Insight` payoffs are effectively blank; even in Constructed (max 9 copies across 3 cards, 6 of which cost 7 Essence), transforming `RealityArchitect` or triggering `SingularityProtocol` is near-impossible.
2. **Single-Card & Transform-Only Keywords:**
   - `Retaliate` (1 main: `base.SecurityOfficer` → `base.AegisMarshal`) — promoted as a core Aegis mechanic in `Guides/design_ideas.md`, yet absent from 25/26 mono-Yellow cards.
   - `Defender` (1 main: `base.Fortress` → `base.Citadel`) — isolated on one 5-drop.
   - `Regenerate` (1 main: `base.RapidRegenerator`, plus 5 transformed Green units) — players rarely encounter printed `Regenerate` outside Transform payoffs.
   - `FirstStrike` (0 main; only on `base.InfamousMercenary`, `base.VeteranHitTeam`) and `Reach` (0 main; only on `base.AegisMarshal`, `base.Citadel`). Note that **0 main-deckable units have `Reach`**, leaving early `Evasive` threats (`base.Drone`, `base.Vampireling`) uncontestable on the ground except by other `Evasive` units or removal.
3. **`Purge` & Discard-Pile Hate:** Only **6** main-deckable cards use `Purge` (**5** self-discard purges: `base.ViolentResurrection`, `base.CarrionMutator`, `base.RecycledBiomass`, `base.CorpseGrafter`, `base.GraveScholar`; plus **1** enemy-unit purge at `6{B}`: `base.RealityRejection`). **0** cards can purge cards from an *opponent's* discard pile, giving Covenant/Purple recursion (`base.GraveRetrieval`, `base.ForbiddenResurrection`, `base.SoulArchivist`, `base.TheEndlessFuneral`) zero graveyard counterplay.
4. **Debt Enabler/Payoff Ratio:** 10 main Debt enablers exist (5 Purple, 3 Red, 2 Purple+Red), but only **2** Debt payoffs (`base.PactKeeper`, `base.InfernalAccountant`, both mono-Purple). `base.PactKeeper` requires repaying `{6}` Debt while in play (2+ Debt spells) to transform.

### 2.3 Wording, Templating & Schema Anomalies
- **Grammar typos:** `"a allied unit"` instead of `"an allied unit"` on `base.AcceleratedMutation` and `base.ExperimentalSerum`.
- **Awkward phrasing:** `base.Contagion` reads `"Lose 1{H} for each enemy destroyed unit."` (should be `"each enemy unit destroyed this way"`).
- **Unbraced Essence icon:** `base.OutofCommision` reads `"with cost 4 or less"` instead of `"with cost {4} or less"` (compare `base.FuneralSentinel`, `base.StrategicReinforcements`, `base.ForbiddenResurrection`).
- **Implicit Permanent Shield Ambiguity:** `base.ProtectiveField` reads `"Target allied unit gains 1{S} until end of turn. | {Y}{Y} - That unit gains 1{S} instead."` While technically conforming to "permanent by default", the contrast between temporary `1{S}` and permanent `1{S}` is easy for players to misread without explicit clarification or visual cue.
- **Legacy ID Typos (preserved per stable-ID policy):** `base.OutofCommision` ("Marked for Death") and `base.Ressurrector` ("Mortuary Reanimator") — do not rename IDs, but note in documentation.
- **Missing JSON Token Definitions:** `Bat` and `Zombie` lack `generatedOnly` entries in `Guides/omen_cards.json` (unlike `Stormtrooper`, `Sentry`, `Bloodrunner`).

### 2.4 Complexity & Timing Hotspots
- **Highest Text Complexity (Word Count):** `base.SoulArchivist` (54w), `base.CitadelConstructionSite` (47w — complex "three complete intervals between the starts of your turns" tracking), `base.ThePrimeOrganism` (45w), `base.TotalWar` (44w), `base.AbsoluteDominion` (43w), `base.TacticalGenius` (41w), `base.SurvivaloftheFittest` (41w), `base.EvolutionaryIncubator` (40w).
- **Uncapped Triggered Abilities vs. Frequency Guideline:** `Guides/design_ideas.md` mandates frequency restrictions on resource/card-advantage engines. While 18 cards properly use `"The first time each turn..."`, several potent engines remain **uncapped**:
  - `base.EconomyofSouls` (E=2): `"Whenever you sacrifice an allied unit, gain {1} this turn."` Paired with `base.Reanimator` + `base.AltarofAscension` / `base.BloodfireDemolitionist`, this can convert a wide board into burst Essence + damage in one turn.
  - `base.ChainReaction` (E=4): `"Whenever an Action you control kills an enemy unit, create an Explosive Shot in your hand."` Against 1–2 Health token boards (Bats, Stormtroopers, Sentries), each `Explosive Shot` (E=1) chains into another `Explosive Shot` + 1 face damage, limited only by Essence.
  - `base.SynapticSymbiote` (E=2) & `base.GenomeArchive` (E=5): Uncapped `"Whenever you gain knowledge, give ... +1{A}/+1{H}"` — deviates from `multicolor_design_ideas.md`'s proposed Synthesis *"Triggers at most once each turn"* cap.
  - `base.ArmoredSurvivor` (E=3, 2/3/S1) & `base.BastionEvolution` (E=4) in `GREEN+YELLOW`: Trigger on `"survives damage"`, creating potential rules friction with `Shield` (if Shield fully absorbs damage, does it count as "survives damage"? `OMEN_Rules_Reference.md` §13.14 explicitly flags this hazard!).

---

## 3. Faction & Dual-Color Archetype Cohesion (Constructed vs. Draft)

### 3.1 Mono-Faction Evaluation (Constructed `>=45` cards / 3-copy vs. Draft 30–40 cards)

| Faction | Identity Alignment | Constructed Viability (45-card, 3-copy) | Draft Viability (30–40 cards) | Primary Cohesion Gap |
|---|---|---|---|---|
| **Parallax (Blue)** | High (Knowledge, Forecast, Bounce) | **Moderate-High** (Control/Forecast/Theory wincon), but `Insight` archetype is non-functional. | **Low-Moderate** — curve too heavy (mean E=3.58), weak E=1–2 defense, `Insight` payoffs are dead picks. | Only **3** `Insight` enablers; `SingularityProtocol` near-dead; `CalculatedErasure` redundant. |
| **Strain (Green)** | High (Growth, Adapt, Harvest, Transform) | **High** — 13 Units, strong mid-game stats (`2.03` A+H/E), cohesive Transform + Harvest lines. | **High** — reliable creature curve, though low Fast interaction (only 2 Fast Actions). | Only **3** self-damage enablers (`ExperimentalSerum`, `UnstableChimera`, `EvolutionaryIncubator`) for **8** survive-damage payoffs; **0** Fast removal beyond fight/bite. |
| **Covenant (Purple)** | Very High (Sacrifice, Recursion, Debt, Drain) | **Very High** — 12 Units, 12 sacrifice outlets, 7 token/fodder makers, strong Fast removal (`DeathWarrant`, `OutofCommision`). | **High** — self-sufficient removal, recursion, and curve (mean E=2.61). | Debt payoff package (`PactKeeper`, `InfernalAccountant`) relies on only 5 mono-Purple Debt enablers; `TheGreatOffering` (20 sacs) is win-more. |
| **Ash (Red)** | Moderate (Blitz, Burn, Tempo) | **Constrained** — only **7** mono-Red Units (21 max copies!), 0 Units at E>=4. Mono-Red must stretch into Assets/burn or splash Purple. | **Low** — creature-starved unless paired with Purple (`PURPLE+RED` has 6 hybrid Units). | **Acute Unit famine** (7 Units vs 10–13 in other colors) and zero 4+ cost Units. |
| **Aegis (Yellow)** | High (Shield, Mobilize, Command, Suppress) | **High** — 7 Fast Actions, 8 Mobilize, 8 Command, dominant `2.18` (A+H+S)/E durability, viable `AbsoluteDominion` stall. | **Moderate-High** — sturdy blockers and combat tricks, though heavy reliance on Command thresholds. | `Retaliate` stranded on **1** card; `Suppress` on only **3** cards; Shield vs. Red burn polarity. |

### 3.2 Dual-Color Pair Audit vs. `Guides/multicolor_design_ideas.md`

| Pair | Planned Theme | Cards | Types (U/A/FA/As) | Enabler / Payoff Balance & Cohesion Assessment |
|---|---|---:|---|---|
| **BLUE+GREEN** | Synthesis | 5 | 2 / 2 / 0 / 1 | **Cohesive** (`SynapticSymbiote`, `GenomeArchive` scale off `{B}` gain), **but** `EvolutionaryInsight` (E=2) and `DirectedEvolution` (E=3) are near-duplicate buff+cantrip Actions (2 of 5 slots). |
| **BLUE+PURPLE** | Forbidden Knowledge | 5 | 2 / 2 / 0 / 1 | **Strong** — clean Sacrifice/Discard → `{B}`/Draw loop (`ForbiddenAutopsy`, `GraveScholar`, `MnemonicReclaimer`, `SoulResearchFacility`). Well-paced E=2–4 curve. |
| **BLUE+RED** | Overclock | 5 | 3 / 0 / 2 / 0 | **Moderate** — `OverclockedRaider` & `TacticalDataRunner` fit tempo+`{B}`, **but** `CombustionFormula` (E=2) and `CalculatedAssault` (E=3) are near-duplicate 2→4 damage Fast burn spells (2 of 5 slots); 0 Assets. |
| **BLUE+YELLOW** | Protocol | 5 | 1 / 0 / 2 / 2 | **Unit-thin (1 Unit)** — `PredictiveShielding` & `KnowledgeBastion` cleanly bridge Knowledge/Forecast → Shield, **but** `DefensiveCalculation` (E=2) and `ContingencyMatrix` (E=3) are near-duplicate 2`{S}`+draw Fast Actions. |
| **GREEN+PURPLE** | Assimilate | 5 | 2 / 2 / 0 / 1 | **Strongest 5-card pair** — tight discard-purge → permanent growth identity (`CarrionMutator`, `RecycledBiomass`, `CorpseGrafter`, `DeathfedGrowth`). Note `CorpseGrafter` retains "Grafter" in name despite Graft retirement (flavor only, no keyword). |
| **GREEN+RED** | Bloodrush | 5 | 2 / 0 / 2 / 1 | **Strong** — crisp attack-triggered permanent growth (`RiotMutant`, `RiotbornPredator`, `FrenziedMutation`, `WarbornEvolution`) + bite (`FeralAssault`). |
| **GREEN+YELLOW** | Fortify | 5 | 2 / 0 / 1 / 2 | **Rules Friction Risk** — `multicolor_design_ideas.md` proposed Shield-loss triggers; actual cards (`LivingRampart`, `ArmoredSurvivor`, `BastionEvolution`) use "survives damage". Permanent Shields can prevent Health damage, potentially anti-synergizing unless Shield-absorbed damage qualifies! |
| **PURPLE+RED** | Martyrdom | **12** | **6 / 3 / 2 / 1** | **Over-allocated (`2.4×` other pairs)** — hyper-supported sacrifice-burn & Blitz-death archetype (`Bloodrunner`, `TheBloodworks`, `BloodAmmunition`, `MassExecution`, `LastStand`, `CrimsonWarmonger`). Crowds Draft packs and overshadows all other 9 pairs. |
| **PURPLE+YELLOW** | Memorial | 5 | 2 / 1 / 0 / 2 | **Cohesive** — death → temporary Shield/healing/recursion (`FallenGuardian`, `FuneralSentinel`, `LastingTribute`, `SanctuaryofRemains`). `FuneralSentinel` (2/3/S1 for E=2) is notably above-rate. |
| **RED+YELLOW** | Formation | 5 | 2 / 0 / 2 / 1 | **Cohesive** — attacking-together Shield/buff synergy (`ShieldedSkirmisher`, `VanguardCaptain`, `CoveringFire`, `CoordinatedBarrage`, `ForwardCommand`). |

---

## 4. Concrete Balance Outliers & Dominated Designs

### 4.1 Strictly Dominated & Near-Redundant Cards

1. **Strictly Dominated (100%):**
   - `base.CalculatedErasure` (Action, E=4, `{B}{B}{B}`, no keywords: *"Return target enemy unit to its controller's hand. | `{B}{B}{B}{B}{B}` - Put it on top of its controller's deck instead."*)
   - **Strictly beaten by** `base.KnowledgeOverload` (Action, E=4, `{B}{B}{B}`, **`Forecast 1`**: identical base effect and identical `{B}{B}{B}{B}{B}` upgrade).
2. **Near-Dominated / Role-Redundant Pairs:**
   - `base.BorrowedVictory` (Action, E=3, `{R}{R}{R}`, **Debt 4**: team +2/`+0` and Blitz) vs. `base.LastStand` (**Fast Action**, E=3, `{P}{R}{R}`, **no Debt**: team +2/`+0` and Blitz, destroy attackers at end of turn). When used as a finisher, `LastStand` is strictly faster, easier to cast, avoids lethal Debt, and synergizes with Martyrdom death triggers.
   - `base.CombustionFormula` (E=2, `{B}{R}`, Fast: 2 dmg, `{B}{B}{R}{R}` 4 dmg + draw on kill) vs. `base.CalculatedAssault` (E=3, `{B}{R}{R}`, Fast: 2 dmg, `{B}{B}{R}{R}` 4 dmg + unconditional draw) — excessive overlap inside a 5-card pair.
   - `base.DefensiveCalculation` (E=2, `{B}{Y}`) vs. `base.ContingencyMatrix` (E=3, `{B}{B}{Y}`) — both are `2{S}` until end of turn + draw 1 Fast Actions inside a 5-card pair.
   - `base.EvolutionaryInsight` (E=2, `{B}{G}`) vs. `base.DirectedEvolution` (E=3, `{B}{B}{G}`) — both are `+1/+1` + draw 1 Actions inside a 5-card pair.

### 4.2 Over-Rate / Oppressive / Snowball Outliers

| Card ID | Faction | Cost / KR | Stats / Type | Metric / Risk Flag | Evidence |
|---|---|---|---|---|---|
| `base.Prick` | COLORLESS | E=0 | Fast Action | **Color-pie & Shield breaker** | Sole non-Tome Colorless card; 0-cost 1 dmg to any enemy strips Aegis Shields for free, kills 1/1s (`Stormtrooper`, `Assassin`, `Sentry` after 1S), and enables `SpoilsofWar`/`ChainReaction` at zero Essence. |
| `base.ZombieAmalgam` | PURPLE | E=3 `{P}{P}` | 4/4 (`Decay`, `Trample`) | **`z = +3.01`** (AHS=8 vs 5.42 avg) | Oversized 3-drop with Trample that spawns 2 Zombies on death — enormous board + sacrifice value even with `Decay`. |
| `base.RecklessMercenary` | RED | E=2 `{R}` | 4/3 (`Blitz`, `Debt 3`, `Transform`) | **`z = +2.30`** (AHS=7 vs 4.35 avg) | Turn-2 4/3 Blitz hits for 4 immediately; combined cost (2+3=5) passes Debt rule, but T2 4-damage Blitz clock + T3/T4 Transform into 5/4 `FirstStrike` `Blitz` creates polarizing non-games. |
| `base.CreditorofSouls` | PURPLE | E=4 `{P}{P}{P}` | 5/5 (`Debt 4`, `Drain`, `Trample`) | **`z = +2.02`** (AHS=10 vs 7.33 avg) | Immediate 6-point life swing ETB + 5/5 Drain Trample body; stabilizes races instantly if Debt 4 is survivable on T5. |
| `base.FuneralSentinel` | PURPLE+YELLOW | E=2 `{P}{Y}` | 2/3/S1 | **`z = +1.43`** (AHS=6 vs 4.35 avg) | Above-rate 2-drop with replenishing Shield 1 **and** death recursion (`<=1` cost unit), outclassing mono-color 2-drops. |
| `base.OptimalPrimo` | YELLOW | E=6 `{Y}{Y}{Y}{Y}` | 5/5/S4 (`Trample`, `Command`) | **`z = +1.43`** (AHS=14 vs 11.60 avg) | Effective 9-toughness replenishing body; at Command 3 becomes 7/7/S4 Trample, at Command 5 buffs entire board. |
| `base.OrbitalStrike` | YELLOW | E=4 `{Y}{Y}` | Action | **One-sided sweeper** | Destroys all unshielded units while merely stripping Shields from Yellow's own units — brutal 4-cost board reset in a Shield faction. |
| `base.ChainReaction` | RED | E=4 `{R}{R}{R}` | Asset | **Uncapped burn loop** | Unanswerable Asset; every Action kill generates a 1-cost `Explosive Shot` + face damage, snowballing uncontrollably against token/aggro boards. |
| `base.EconomyofSouls` | PURPLE | E=2 `{P}{P}` | Asset | **Uncapped ritual engine** | Uncapped `{1}` per allied sacrifice; fuels explosive mid-game sacrifice chains with `Reanimator` / `TheBloodworks`. |

### 4.3 Under-Rate / Clunky / "Win-More" Outliers

| Card ID | Faction | Cost / KR | Stats / Type | Metric / Risk Flag | Evidence |
|---|---|---|---|---|---|
| `base.SingularityProtocol` | BLUE | E=5 `{B}{B}{B}` | Asset | **Near-dead second ability** | Triggers on playing an Action for less than printed cost — only **1** card in the pool (`base.AbsoluteUnderstanding`) can ever trigger it. |
| `base.ExperimentalDrone` | BLUE | E=3 `{B}` | 1/2 (`Forecast 1`, `Transform`) | **`z = -2.83`** (AHS=3 vs 5.42 avg) | Fragile 1/2 for 3 Essence requiring 3 separate turns of Forecast just to transform into a 2/3 Evasive (`PredictiveDrone`). |
| `base.CognitiveOverseer` | BLUE | E=5 `{B}{B}{B}{B}` | 3/5 | **`z = -1.57`** (AHS=8 vs 9.40 avg) | Steep 4-pip requirement on a below-rate 3/5 body that requires external `{B}` gain triggers after Turn 5 to draw. |
| `base.TheFinalEvolution` | GREEN | E=4 `{G}{G}{G}` | Asset (Alt-Win) | **Win-more alt-win** | Controlling 3 transformed units each `>=7/7` (21+ power, mostly Trample) already wins combat before end-of-turn trigger matters. |
| `base.TheGreatOffering` | PURPLE | E=4 `{P}{P}{P}` | Asset (Alt-Win) | **Win-more alt-win** | 20 allied sacrifices *after* playing a 4-cost Asset is far slower than winning via `Necropainter` / `TheBloodworks` / `MassExecution`. |
| `base.TotalWar` | RED | E=4 `{R}{R}{R}` | Asset (Alt-Win) | **Win-more alt-win** | 25 unit attacks *after* playing a 4-cost Asset in a 7-unit faction is virtually unreachable before lethal combat/burn damage. |

### 4.4 Removal & Interaction Asymmetry

| Faction | Hard Destroy | Damage Removal | Bounce / Deplete | Suppress | Sweeper | Fast Removal | Asset Removal |
|---|---:|---:|---:|---:|---:|---:|---:|
| **BLUE** | 0 | 1 (`SingularityProtocol`) | 5 (`CalculatedErasure`, `KnowledgeOverload`, `RealityRejection`, `NeuralShutdown`, `PhaseInterceptor`) | 0 | 0 | 1 | **0** |
| **GREEN** | 1 (`NaturalSelection`) | 3 (fight/bite) | 0 | 0 | 0 | 0 (2 Fast fight/bite) | **0** |
| **PURPLE** | 4 | 0 (+1 Drain) | 0 | 0 | 1 (`Contagion`) | 2 | **0** |
| **RED** | 0 | 11 | 0 | 0 | 2 (`FlameSweep`, `NuclearBlast`) | 1 (`ExplosiveShot`) | **0** |
| **YELLOW** | 1 (`OrbitalStrike`) | 1 (`ShieldBarrage`) | 0 | 3 | 1 (`OrbitalStrike`) | 2 | **0** |

*Note:* Blue's bounce spells (`CalculatedErasure`, `KnowledgeOverload` at E=4; `RealityRejection` at E=5) are all **non-Fast** Actions, leaving Blue with only `NeuralShutdown` (E=2) and `CognitiveSuppression` (E=3) for Fast combat interaction. Meanwhile, Red has 11 damage effects but only **1** mono-Red Fast burn spell (`ExplosiveShot`).

---

## 5. Prioritized Actionable Proposal Table (For User Review)

> **Reminder:** All items below are **proposals only**. No changes have been made to `Guides/omen_cards.json`, `Server/`, or `Client/`.

| Priority | Category | Target Card(s) / Scope | Action Type | Concrete Proposal | Rationale |
|---|---|---|---|---|---|
| **P0** | Interaction | New / Existing (Green, Yellow, Red, Blue) | **Gap-Fill** | Add **4–5 Asset interaction cards** across factions (e.g., Green/Red Asset destruction, Yellow Asset Suppress/lock, Blue Asset bounce) so Assets & Alternate Victory conditions have counterplay. | Eliminates the 0-Asset-removal vacuum across 43 main + 7 generated Assets. |
| **P0** | Redundancy | `base.CalculatedErasure` vs `base.KnowledgeOverload` | **Rework** | Rework `base.CalculatedErasure` into a distinct Blue effect (e.g., **Fast Action** bounce/Asset-bounce or lower-cost tempo bounce, or give it `Insight 2`) so it is no longer 100% strictly dominated by `base.KnowledgeOverload`. | Fixes an objective strictly-dominated duplicate in the base set. |
| **P0** | Mechanics | `Insight` ecosystem (`base.SingularityProtocol`, `base.RealityArchitect`, `base.NeuralCollective`) | **Gap-Fill / Rework** | Add `Insight 1–2` to **4–5** existing/new E=2–5 Blue Actions & Units (e.g., `CalculatedErasure`, `CognitiveSuppression`, `EnergyConversion`, `PhaseInterceptor`) **or** broaden `SingularityProtocol` to trigger on any card played with Insight / Forecast. | Unblocks the 3-enabler `Insight` bottleneck and fixes `SingularityProtocol` triggering on only 1 card in the game. |
| **P1** | Curve / Roster | Mono-**RED** Units | **Gap-Fill** | Add **3–4** mono-Red Units (especially E=3–5 top-end, e.g., a 4-cost Blitz/burn Unit and a 5-cost finisher) to bring mono-Red from 7 Units to 10–11 Units. | Closes Red's severe Unit famine in both Constructed and Draft. |
| **P1** | Balance | `base.Prick` | **Nerf / Rework** | Either cost at **E=1**, restrict to **Red** (`{R}`), or limit to non-player / non-Shield-popping utility (e.g., *"Deal 1 damage to target unit without Shield"*). | Removes 0-cost colorless Shield-stripping and universal trigger enabling. |
| **P1** | Balance | `base.ZombieAmalgam`, `base.RecklessMercenary`, `base.FuneralSentinel` | **Nerf** | Trim top statistical outliers: `ZombieAmalgam` 4/4 → **3/4** (or 1 Zombie on death); `RecklessMercenary` 4/3 → **3/3** (or Debt 4); `FuneralSentinel` 2/3/S1 → **2/2/S1** (or 1/3/S1). | Brings `z > +1.4` to `+3.0` outliers in line with E=2–3 baselines. |
| **P1** | Balance | `base.ChainReaction`, `base.EconomyofSouls`, `base.SynapticSymbiote`, `base.GenomeArchive` | **Nerf / Cap** | Add *"The first time each turn..."* (or per-turn cap) to `ChainReaction`'s Explosive Shot creation, `EconomyofSouls` (e.g., max `{2}`/`{3}` per turn), and `SynapticSymbiote`/`GenomeArchive` (matching `multicolor_design_ideas.md`). | Prevents uncapped token-chain / ritual-loop snowballs and aligns with `design_ideas.md` frequency guidelines. |
| **P1** | Cohesion | `BLUE+GREEN`, `BLUE+RED`, `BLUE+YELLOW` duplicate Action pairs | **Rework** | Differentiate one half of each overlapping pair (`DirectedEvolution` vs `EvolutionaryInsight`; `CalculatedAssault` vs `CombustionFormula`; `ContingencyMatrix` vs `DefensiveCalculation`) into distinct roles (e.g., a Unit, Asset, or Asset-interaction spell). | Recovers 3 wasted hybrid slots across 5-card dual-color pools. |
| **P1** | Balance | `base.TheFinalEvolution`, `base.TheGreatOffering`, `base.TotalWar` | **Buff / Rework** | Lower or refocus "win-more" alt-win thresholds: `TheFinalEvolution` → 3 transformed units (any stats, or `>=5/5`); `TheGreatOffering` → **12–14** soul counters; `TotalWar` → **15** assault counters (or count combat damage events). | Makes Green/Purple/Red alternate wincons realistically achievable before combat/burn already ends the game. |
| **P2** | Mechanics | `Retaliate`, `Reach`, `Self-Damage`, `Fortify` | **Gap-Fill / Clarify** | Add **2–3** `Retaliate` cards in Yellow, **2–3** main-deckable `Reach` units (Green/Yellow), **2** self-damage enablers in Green, and clarify whether Shield-absorbed damage triggers `GREEN+YELLOW` *"survives damage"* (`ArmoredSurvivor`, `BastionEvolution`). | Lifts single-card/transform-only mechanics into draftable archetypes and resolves `OMEN_Rules_Reference.md` §13.14 ambiguity. |
| **P2** | Balance | `base.ExperimentalDrone`, `base.CognitiveOverseer`, `base.BorrowedVictory` | **Buff** | Buff under-rate outliers: `ExperimentalDrone` 1/2 → **2/2** (or Forecast on 2 turns); `CognitiveOverseer` `{B}{B}{B}{B}` → `{B}{B}{B}` (or 4/5); differentiate `BorrowedVictory` from `LastStand` (e.g., E=2 Debt 3 or add FirstStrike). | Improves playability of weak outliers and separates `BorrowedVictory` from `LastStand`. |
| **P2** | Balance | `PURPLE+RED` vs other 9 pairs | **Gap-Fill (Future Set)** | Prioritize the 9 five-card hybrid pairs (especially `BLUE+YELLOW` which has only 1 Unit) in the next expansion wave rather than adding more `PURPLE+RED` cards. | Rebalances multicolor representation from `12 vs 5` toward parity. |
| **P2** | Polish | Wording & JSON Token Schema | **Wording / Schema** | Fix `"a allied unit"` (`AcceleratedMutation`, `ExperimentalSerum`), `"cost 4 or less"` → `"{4}"` (`OutofCommision`), `"enemy destroyed unit"` (`Contagion`), clarify `ProtectiveField` permanent Shield text, and add `generatedOnly` JSON entries for `Bat` and `Zombie` tokens. | Improves rules clarity, templating consistency, and client/tooling completeness. |
