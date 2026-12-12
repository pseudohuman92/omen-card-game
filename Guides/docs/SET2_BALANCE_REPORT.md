# OMEN Post-Set-2 272-Card Metagame, Draft & Bo3 Balance Audit Report

- **Goal:** `OMEN-BALANCE-003`
- **Catalog Audited:** `Guides/omen_cards.json` — **272 cards** (`205` Set 1 `base.*` + `67` Set 2 `set2.*`; `239` deck-buildable, `33` `generatedOnly`)
- **Color-Pie Guardrails:** **0 violations** (0 Red Trample, 0 Yellow Vigilance, 0 Yellow Cancel)
- **Simulation Seed:** `20261212` (deterministic, zero-failure execution across **176 total games**: 105 Bo1 + 35 Bo3 + 20 Draft + 16 Sealed)
- **Card Mutation Policy:** **Read-only audit.** Zero card stats, costs, keywords, or rules text were modified in `Guides/omen_cards.json` or `Server/src/main/java/com/visitor/sets/`. All proposed card balance edits in §6 are bounded recommendations escalated for explicit user approval.

---

## 1. Executive Summary & Methodology

This report combines two complementary, reproducible sources of truth:
1. **Static 272-Card Catalog Audit** ([`Scripts/card_balance_audit.py`](../../Scripts/card_balance_audit.py)): Evaluates cost curves, Unit stat/Shield/keyword efficiency budgets, cost-tier z-scores, dual-color hybrid Knowledge spread, structured keyword density, functional role coverage, and color-pie invariants across all 272 cards.
2. **Deterministic Seeded AI Simulation Harness** ([`Set2BalanceSimulationTest.java`](../../Server/src/test/java/com/visitor/ai/Set2BalanceSimulationTest.java), [`AiMatchSimulator.java`](../../Server/src/main/java/com/visitor/ai/AiMatchSimulator.java), [`AiStrategyBenchmark.java`](../../Server/src/main/java/com/visitor/ai/AiStrategyBenchmark.java)): Runs all **15 canonical archetypes** (`5` Set 1 mono-faction + `10` Set 2 dual-faction hybrids from `AiDeckCatalog`) in Constructed Bo1 round-robin, Constructed Bo3 with live `AiSideboarder` swaps (`BO3-2` loser-goes-first seating), Set 1+2 239-card Draft, and Set 1+2 6-Pack Sealed.

> **Telemetry Caveat:** AI-vs-AI win rates reflect both underlying card power and current `AiStrategy` / `DraftAi` / `AiSideboarder` heuristics (in particular, self-sacrifice sequencing and complex reactive control lines are harder for heuristic AI than linear tempo/growth curves). Recommendations below cross-reference simulation deltas with static efficiency and pool-structure findings before proposing any card change.

### Headline Metrics (Seed `20261212`)

| Format | Scope | Games | Failures / Stalls | Going-First Win % | Avg Turns | Median / P90 Turns | Set 2 Main-Deck Share |
| --- | --- | ---: | ---: | ---: | ---: | --- | ---: |
| **Constructed Bo1** | 15 archetypes round-robin (105 pairs) | 105 | 0 | **55.2%** (58–47) | 14.24 | 15 / 22 (min 5, max 39) | Fixed per archetype |
| **Constructed Bo3** | 15 series (`AiSideboarder`, 149 swaps) | 35 | 0 | Loser chooses G2/G3 | — | 13.3% flip rate (2/15) | Fixed per archetype |
| **Set 1+2 Draft** | 10 drafts (`239`-card `ALL_SETS` pool) | 20 | 0 | **55.0%** (11–9) | 15.15 | — | **25.5%** (pool: 28.0%) |
| **Set 1+2 Sealed** | 8 paired 6-Pack pools (`30.0` avg deck) | 16 | 0 | **62.5%** (10–6) | 12.63 | — | **36.3%** |

---

## 2. Static 272-Card Catalog Audit

### 2.1 Cost Curve Comparison (Deck-Buildable Non-Tomes)

| Set | Playable Avg Cost | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7+ |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `base` (Set 1) | 2.49 | 1 | 20 | 44 | 39 | 22 | 13 | 6 | 2 |
| `set2` (Set 2) | 2.42 | 0 | 2 | 20 | 23 | 10 | 1 | 1 | 0 |

**Key Structural Observations:**
- **Set 2 is heavily compressed into 2–3 Essence:** 43 of 57 non-Tome Set 2 cards (**75.4%**) cost 2 or 3 Essence, with only 2 one-drops and 2 cards at 5+ Essence.
- **Set 2 structured keyword density is sparse:** Set 1 uses **19** distinct structured keywords (`Transform: 26`, `Insight: 9`, `Forecast: 9`, `Debt: 9`, `Command: 8`, `Blitz: 6`, `Evasive: 6`, `Harvest: 4`, `Adapt: 4`, `Drain: 3`, `Shrapnel: 3`, `Mobilize: 2`, `Killer: 2`, `Deadly: 2`, `Decay: 2`, `Trample: 2`, `Defender: 1`, `Regenerate: 1`, `Retaliate: 1`), whereas Set 2 uses only **3** (`Blitz: 8`, `Forecast: 2`, `Debt: 1`).

### 2.2 Dual-Color Hybrid Knowledge Spread

| Hybrid Pair | Total Cards (`base` + `set2`) | Units / Actions / Assets / Tomes | Avg Cost (Non-Tome) | Avg Knowledge Pips | Dual Tome Present |
| --- | ---: | --- | ---: | ---: | --- |
| **Purple/Red** (Covenant-Ash) | **14** (1 + 13) | 6 / 5 / 1 / 2 | 2.83 | 2.92 | Yes |
| **Blue/Green** (Parallax-Strain) | 7 (1 + 6) | 2 / 2 / 1 / 2 | 2.80 | 2.80 | Yes |
| **Blue/Purple** (Parallax-Covenant) | 7 (1 + 6) | 2 / 2 / 1 / 2 | 2.80 | 2.80 | Yes |
| **Green/Red** (Strain-Ash) | 7 (1 + 6) | 2 / 2 / 1 / 2 | 2.80 | 2.80 | Yes |
| **Blue/Red** (Parallax-Ash) | 7 (1 + 6) | 3 / 1 / 1 / 2 | 2.80 | 2.60 | Yes |
| **Blue/Yellow** (Parallax-Aegis) | 7 (1 + 6) | 1 / 2 / 2 / 2 | 2.80 | 2.60 | Yes |
| **Purple/Yellow** (Covenant-Aegis) | 7 (1 + 6) | 2 / 1 / 2 / 2 | 2.80 | 2.60 | Yes |
| **Red/Yellow** (Ash-Aegis) | 7 (1 + 6) | 2 / 2 / 1 / 2 | 2.80 | 2.60 | Yes |
| **Green/Purple** (Covenant-Strain) | 7 (1 + 6) | 2 / 2 / 1 / 2 | 3.00 | 2.60 | Yes |
| **Green/Yellow** (Aegis-Strain) | 7 (1 + 6) | 2 / 1 / 2 / 2 | 3.00 | 2.60 | Yes |

**Structural Finding:** `Purple/Red` has **2x the hybrid card count (14 vs 7)** of every other dual-color pair due to its legacy Set 2 pilot expansion. Additionally, `Blue/Yellow` has only **1 hybrid Unit** (vs 2–3 in other 7-card pairs), contributing to its poor Draft pickup rate and low Constructed board presence.

### 2.3 Static Unit Stat-Efficiency Outliers (Deck-Buildable Units)

Effective budget = `Attack + Health + 0.75 * Shield + KeywordWeight`; baseline = `2.0 * max(Cost, 1) + 1.5 + 0.35 * max(0, Pips - 1)`.

#### Over-Rate Outliers (`Tier Z >= +1.50` or `Ratio >= 1.28x`)

| Card | Set | Colors | Cost (Pips) | A/H/S | Eff. Budget | Ratio | Tier Z | Context |
| --- | --- | --- | --- | --- | ---: | ---: | ---: | --- |
| `base.RecklessMercenary` | `base` | Red | 2 (1) | 3/3/0 | 7.50 | 1.36x | +2.44 | Downside drawback in rules text; highest raw 2-drop statline |
| `base.CreditorofSouls` | `base` | Purple | 4 (2) | 5/5/0 | 12.25 | 1.20x | +2.27 | Heavy Debt/Covenant payoff; offset by Purple's 42.9% mono WR |
| `base.SoulBroker` | `base` | Purple | 2 (1) | 3/3/0 | 6.50 | 1.18x | +1.59 | High raw stats but only 25% Draft WR (8 games) |
| `base.CinderRowBreacher` | `base` | Red | 3 (2) | 3/3/0 | 7.24 | 0.92x | +1.89 | Above-tier 3-drop with keyword pressure |
| `base.LogisticsCoordinator` | `base` | Yellow | 3 (1) | 2/3/1 | 7.00 | 0.89x | +1.58 | Efficient Shield body |
| `base.RegenerativeMutant` | `base` | Green | 3 (2) | 2/3/0 | 7.00 | 0.89x | +1.58 | Regenerate + Growth synergy |
| `base.AshfrontSiegebreaker` | `base` | Red | 5 (2) | 5/5/0 | 12.22 | 1.00x | +1.53 | 100% Draft pick rate (9/9 offers), 42.9% Draft WR |

#### Under-Rate Units (`Ratio <= 0.65x`, Excluding Pure Utility Engines Where Noted)

| Card | Set | Colors | Cost (Pips) | A/H/S | Eff. Budget | Ratio | Tier Z | Simulation Signal |
| --- | --- | --- | --- | --- | ---: | ---: | ---: | --- |
| `base.MortuaryArtist` | `base` | Purple | 2 (1) | 1/2/0 | 3.00 | 0.46x | -1.49 | 25.0% Draft WR (4 games); fragile body |
| `set2.MnemonicReclaimer` | `set2` | Blue/Purple | 3 (3) | 2/3/0 | 5.00 | 0.61x | -1.01 | `Parallax-Covenant Tempo` 14.3% Bo1 WR (0-2 Bo3) |
| `set2.NeurogeneticCultivator` | `set2` | Blue/Green | 3 (3) | 2/3/0 | 5.00 | 0.61x | -1.01 | 25.0% Draft WR (4 games); 3-pip gate on a 2/3 |
| `base.InsurgentCommander` | `base` | Red | 5 (2) | 3/5/0 | 8.00 | 0.64x | -1.37 | 100% Draft pick (7/7) but **20.0% Draft WR** (2–8) — classic AI trap |
| `base.CognitiveDirector` | `base` | Blue | 5 (4) | 3/5/0 | 8.00 | 0.64x | -1.37 | High-value Blue engine (`Parallax Control` 85.7% Bo1 WR — no buff needed) |

---

## 3. Constructed Bo1 & Bo3 Metagame Simulation

### 3.1 Full 15-Archetype Constructed Bo1 Round-Robin (`105` Matches, `0` Failures)

| Rank | Archetype | Faction | Tier | W–L–D | Bo1 Win Rate | Bo3 Record (Swaps) |
| ---: | --- | --- | --- | --- | ---: | --- |
| 1 | **Parallax-Ash Burn** | Blue/Red | Hybrid | 12–2–0 | **85.7%** | 1–1 (7) |
| 1 | **Parallax Control** | Blue | Mono | 12–2–0 | **85.7%** | 2–0 (8) |
| 3 | **Parallax-Strain Adaptation** | Blue/Green | Hybrid | 10–4–0 | **71.4%** | 2–0 (8) |
| 3 | **Strain Growth** | Green | Mono | 10–4–0 | **71.4%** | 2–0 (8) |
| 5 | **Aegis Bastion** | Yellow | Mono | 9–5–0 | **64.3%** | 2–0 (12) |
| 6 | **Strain-Ash Aggro** | Green/Red | Hybrid | 8–6–0 | **57.1%** | 1–1 (12) |
| 6 | **Aegis-Strain Bulwark** | Green/Yellow | Hybrid | 8–6–0 | **57.1%** | 1–1 (8) |
| 8 | **Ash-Aegis Midrange** | Red/Yellow | Hybrid | 7–7–0 | **50.0%** | 1–1 (16) |
| 9 | **Covenant Sacrifice** | Purple | Mono | 6–8–0 | **42.9%** | 0–2 (8) |
| 9 | **Ash Aggro** | Red | Mono | 6–8–0 | **42.9%** | 2–0 (10) |
| 11 | **Covenant-Strain Recursion** | Green/Purple | Hybrid | 5–9–0 | **35.7%** | 0–2 (16) |
| 12 | **Parallax-Aegis Control** | Blue/Yellow | Hybrid | 4–10–0 | **28.6%** | 0–2 (12) |
| 12 | **Covenant-Ash Sacrifice** | Purple/Red | Hybrid | 4–10–0 | **28.6%** | 1–1 (8) |
| 14 | **Parallax-Covenant Tempo** | Blue/Purple | Hybrid | 2–12–0 | **14.3%** | 0–2 (8) |
| 14 | **Covenant-Aegis Attrition** | Purple/Yellow | Hybrid | 2–12–0 | **14.3%** | 0–2 (8) |

### 3.2 Constructed Analysis & Bo3 Sideboard Swing

- **Mono vs. Hybrid Gap:** Mono-faction decks averaged **61.4%** Bo1 win rate vs. **44.3%** for Set 2 dual-color hybrids. Three-pip Knowledge gates (`avg_pips` 2.60–2.92) slow hybrid curves by ~1 turn compared to mono decks, except where Blue card draw (`Parallax-Ash`, `Parallax-Strain`) or Green growth (`Strain-Ash`, `Aegis-Strain`) compensates.
- **Faction Dominance vs. Deficit:**
  - **Blue (Parallax)** leads Constructed (`Parallax Control` 85.7%, `Parallax-Ash Burn` 85.7%, `Parallax-Strain Adaptation` 71.4%) via efficient card advantage (`17` card-advantage spells in mono-Blue) plus cheap interaction (`NeuralShutdown`, `SignalInterruption`, `SpatialDisplacement`).
  - **Green (Strain)** is consistently strong across all pairings (`Strain Growth` 71.4%, `Parallax-Strain` 71.4%, `Strain-Ash` 57.1%, `Aegis-Strain` 57.1%).
  - **Purple (Covenant)** underperforms across **all 5** of its archetypes (Mono 42.9%, G/P 35.7%, P/R 28.6%, B/P 14.3%, P/Y 14.3%) and went **1–9** in Bo3 series.
  - **Parallax-Aegis Control (B/Y)** underperforms sharply (28.6% Bo1, 0–2 Bo3) despite both Blue and Yellow being strong mono factions — its Set 2 cards (`ContainmentTelemetryGrid`, `DefensiveCalculation`, `PredictiveShielding`) are passive/reactive and lack board-stabilizing threats.
- **Bo3 Sideboard Impact:** `AiSideboarder` executed **149 swaps across 15 series** (9.93/series) with **0 validator/legality errors** and **2 series flips (13.3%)** where the Game 1 loser won the series after sideboarding. Notably, `Ash Aggro` improved from 42.9% in Bo1 to **2–0** in Bo3 thanks to sideboard reach/sweepers (`ScorchedEarth`, `AlchemicalCataclysm`).

---

## 4. Set 1 + Set 2 Draft & 6-Pack Sealed Telemetry

### 4.1 Draft Color-Pair Distribution (`10` Drafts = `20` Drafted Decks)

| Drafted Color Pair | Decks | Share | Notes |
| --- | ---: | ---: | --- |
| **Purple/Red** | 7 | **35.0%** | Over-represented due to 14 hybrid cards (2x every other pair) |
| **Green/Red** | 6 | **30.0%** | Strongest linear creature + burn combination in Draft |
| **Green/Yellow** | 2 | 10.0% | Solid mid-curve defensive units |
| **Blue/Purple**, **Blue/Red**, **Green/Purple**, **Purple/Yellow**, **Red/Yellow** | 1 each | 5.0% each | Viable when lane is open |
| **Blue/Green**, **Blue/Yellow** | 0 | **0.0%** | Under-drafted due to lower creature density & passive Set 2 payoffs |

### 4.2 Draft Pick & Win-Rate Outliers (`>=4` Offers or `>=4` Games)

| Category | Card | Set | Offers / Picks (Pick %) | Games (Win %) | Observation |
| --- | --- | --- | --- | --- | --- |
| **Top Pick + High WR** | `base.Bonebreaker` | `base` | 8 / 8 (100.0%) | 10 (**70.0%**) | Premier Green midgame threat |
| **Top Pick + High WR** | `base.DeathWarrant` | `base` | 6 / 6 (100.0%) | 4 (**75.0%**) | Efficient unconditional removal |
| **High Set 2 WR** | `set2.FeralAssault` | `set2` | — | 8 (**75.0%**) | Strongest Set 2 combat finisher in Draft |
| **Over-Picked Trap** | `base.InsurgentCommander` | `base` | 7 / 7 (100.0%) | 10 (**20.0%**) | 5-cost 3/5 (0.64x efficiency); AI over-values stats/cost |
| **Low-WR Removal** | `base.ASoulforaSoul` | `base` | — | 8 (**12.5%**) | Sacrifice requirement strands hand in Draft |
| **Unpicked Set 2** | `set2.ContainmentTelemetryGrid` | `set2` | 6 / 0 (**0.0%**) | 0 (—) | Too slow/narrow for Limited |
| **Unpicked Set 2** | `set2.ReactiveBioarmor` | `set2` | 5 / 0 (**0.0%**) | 0 (—) | Low immediate board impact |
| **Unpicked Set 2** | `set2.DefensiveCalculation` | `set2` | 7 / 1 (**14.3%**) | 0 (—) | Never makes main deck even when picked |
| **Unpicked Set 2** | `set2.PredictiveShielding` | `set2` | 7 / 1 (**14.3%**) | 0 (—) | Never makes main deck even when picked |

### 4.3 6-Pack Sealed Telemetry (`8` Pairs = `16` Matches)

- **Going-first delta is elevated at 62.5% (10–6)** across 16 games (small sample, but faster average turn length `12.63` vs `15.15` in Draft indicates curve-out tempo snowballs harder in 30-card Sealed decks).
- **Set 2 main-deck share is 36.3%**, confirming `SealedPoolGenerator`'s per-pack Tome/color collation makes Set 2 hybrids reliably castable in Sealed.

---

## 5. Reproducibility Commands

```sh
# 1. Static 272-card balance audit (JSON / Markdown / strict color-pie check)
python3 Scripts/card_balance_audit.py --markdown --strict
python3 -B -W error -m unittest discover -s Scripts -p "test_card_balance_audit.py" -v

# 2. Server JUnit deterministic Set 1+2 Bo1, Bo3, Draft & Sealed harness
python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --test Set2BalanceSimulationTest

# 3. Full 176-game deterministic telemetry batch (seed 20261212)
mvn -B -o -f Server/pom.xml -q test-compile
CP=$(find "$HOME/.m2/repository" -name '*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' | tr '\n' ':')
java -cp "Server/target/test-classes:Server/target/classes:$CP" \
  com.visitor.ai.Set2BalanceSimulationTest \
  --seed 20261212 --matches-per-pair 1 --bo3-pairs 15 --drafts 10 --sealed 8 \
  --out /tmp/omen-set2-balance-sim.json
python3 Scripts/card_balance_audit.py --sim-json /tmp/omen-set2-balance-sim.json --markdown
```

---

## 6. Escalated Balance Recommendations (Awaiting Explicit User Approval)

> **CRITICAL:** Per OMEN's standing card-mutation policy, **none** of the changes below have been applied. Each proposal is bounded, preserves all color-pie invariants (no Red Trample, no Yellow Vigilance/Cancel), and targets a confirmed multi-signal outlier.

### 6.1 High-Priority Buffs (Underperforming Set 2 Hybrids & Purple)

1. **`set2.MnemonicReclaimer` (Blue/Purple — `Parallax-Covenant Tempo` 14.3% Bo1, 0–2 Bo3):**
   - *Current:* 3 Essence (`{B}{P}` + 1 extra pip = 3 pips), `2/3` (`0.61x` efficiency).
   - *Proposal:* Reduce Knowledge requirement from 3 pips to **2 pips (`{B}{P}`)** and buff stats to **`2/4`** (or **`3/3`**).
   - *Rationale:* Relieves early dual-pip bottleneck and improves board presence without increasing card-advantage ceiling.
2. **`set2.AshenReclaimer` (Purple/Red — `Covenant-Ash Sacrifice` 28.6% Bo1, 25% Draft WR):**
   - *Current:* 4 Essence (`{P}{R}{R}`), `3/4` (`0.69x` efficiency).
   - *Proposal:* Buff base stats from `3/4` to **`4/4`** (or reduce Knowledge to `{P}{R}`).
   - *Rationale:* Keeps sacrifice payoff intact while making the 4-drop body competitive with Green/Yellow 4-drops.
3. **`set2.FallenGuardian` / `set2.MemorialWard` (Purple/Yellow — `Covenant-Aegis Attrition` 14.3% Bo1, 0–2 Bo3, 0% Draft WR for `MemorialWard`):**
   - *Proposal:* Lower `set2.MemorialWard` Essence cost by **1** (or add `+1` Shield/immediate board impact on entry) and audit `Covenant-Aegis Attrition` curve density.
4. **`set2.DefensiveCalculation` & `set2.PredictiveShielding` (Blue/Yellow — `Parallax-Aegis Control` 28.6% Bo1, 14.3% Draft pick, 0% main-deck):**
   - *Proposal:* Reduce Knowledge requirement by **1 pip** (from 3 pips to `{B}{Y}`) or add a cantrip/Forecast 1 rider so reactive B/Y spells don't strand in hand.

### 6.2 Targeted Nerfs / Watchlist (Overperforming Blue & Red Efficiency)

5. **Blue Tempo/Control Package (`Parallax Control` 85.7% Bo1 / 2–0 Bo3; `Parallax-Ash Burn` 85.7% Bo1):**
   - *Proposal (Watchlist / Soft Nerf):* Evaluate increasing cost or Knowledge requirement by `{B}` on 1–2 premier low-cost Blue disruption spells (`base.NeuralShutdown` or `base.SignalInterruption`) if human playtesting confirms the AI's 85.7% win rate isn't purely an artifact of linear AI opponents walking into bounce/cancel lines.
6. **`base.RecklessMercenary` (Red — `1.36x` efficiency, `+2.44` tier Z):**
   - *Proposal (Watchlist):* Keep as-is for now unless Red Aggro climbs above 55% in human play; its drawback kept mono-Ash Aggro at 42.9% Bo1 (2–0 Bo3).

### 6.3 Structural Pool & Draft Recommendations (Non-Stat)

7. **Rebalance Draft Pool Weighting / Future Set 2 Expansion:** `Purple/Red` currently has **14** hybrid cards vs **7** for the other 9 pairs, causing `Purple/Red` to appear in **35%** of all Draft decks. Either expand the other 9 pairs in a future mini-set or apply pair-normalized collation in Draft pack generation.
8. **Increase Set 2 Keyword Diversity:** Only 3 structured keywords (`Blitz`, `Forecast`, `Debt`) appear in Set 2 vs 19 in Set 1. Future Set 2/Set 3 cards should incorporate `Shrapnel`, `Displace`, `Lien`, `Lockdown`, and `Impulse` to strengthen faction-pair identity.
9. **AI Heuristic Follow-up (Non-Card):** Improve `DraftAi` valuation of `base.InsurgentCommander` (100% pick / 20% WR trap) and `AiStrategy` self-sacrifice sequencing so Purple's simulated win rate better reflects optimal human play.

---

## 7. Post-Patch Delta (`OMEN-BALANCE-004`, Approved & Applied)

All user-approved adjustments from §6 were applied cleanly with 100% `Guides/omen_cards.json` ↔ Java catalog parity (`CardCatalogMetadataParityTest` PASS, `Scripts/card_balance_audit.py --markdown --strict` PASS, **0 color-pie violations**):
- **Set 2 Hybrid Buffs:** `set2.MnemonicReclaimer` (`{B}{P}{P}` 2/3 → `{B}{P}` 2/4), `set2.AshenReclaimer` (`{P}{R}{R}` 3/4 → `{P}{R}` 4/4), `set2.MemorialWard` (Essence `3` → `2`), `set2.DefensiveCalculation` (`{B}{Y}` + `Forecast 1` before draw), `set2.PredictiveShielding` (`{B}{Y}` + `When this Asset enters play, Forecast 1.`).
- **Blue Disruption Soft Nerf:** `base.NeuralShutdown` (`{B}` → `{B}{B}`), `base.SignalInterruption` (`{B}{B}` → `{B}{B}{B}`).
- **Draft Collation & AI Tuning:** `Draft.sampleNormalizedPack` normalizes all 10 dual-color hybrid pairs to equal total pair weight (`7.0` each; Purple/Red's 14 hybrids weigh `0.5` each); `DraftAi` penalizes inefficient 4+ cost bodies and narrow Blitz lords and excludes face-only pings from unit removal; `AiStrategy` defers pre-combat ready-attacker sacrifices, refuses to sacrifice high-value bombs into minor outlets, fixes enemy threat scoring on sacrifice+removal spells (`base.ASoulforaSoul`), and fixes `NaturalSelection` pairwise targeting when `Playable` emits a 0-target resolve effect.

### 7.1 Format Headline Delta (Seed `20261212`, `0` Failures Across `175` Total Games)

| Metric | Pre-Patch (`OMEN-BALANCE-003`) | Post-Patch (`OMEN-BALANCE-004`) | Delta |
| --- | ---: | ---: | ---: |
| **Constructed Bo1 Going-First Win %** | 55.2% (58–47) | **50.5%** (53–52) | **-4.7 pp** |
| **Constructed Bo1 Mono vs. Hybrid Avg WR** | 61.4% vs. 44.3% (17.1 pp gap) | **55.7% vs. 47.1%** (**8.6 pp gap**) | **-8.5 pp gap** |
| **Constructed Bo1 Avg / P90 Turns** | 14.24 / 22 | **13.76 / 21** | -0.48 turns |
| **Constructed Bo3 Swaps / Flips** | 149 swaps / 2 flips (35 games) | **143 swaps / 1 flip** (34 games) | 0 legality errors |
| **Draft Purple/Red Share (20 Decks)** | **35.0%** (7/20) | **15.0%** (3/20) | **-20.0 pp** |
| **Draft Distinct Color Pairs Drafted** | 8 / 10 (max 35%) | **9 / 10** (max 15%) | Balanced spread |
| **Sealed Going-First Win % (16 Games)** | 62.5% (10–6) | **56.3%** (9–7) | **-6.2 pp** |
| **Color-Pie Guardrail Violations** | 0 | **0** | Clean |

### 7.2 Targeted Archetype & Draft Card Deltas (Seed `20261212`)

| Target | Pre-Patch | Post-Patch | Delta |
| --- | --- | --- | --- |
| **Parallax Control** (Mono-Blue Bo1) | 85.7% (12–2) | **78.6%** (11–3) | **-7.1 pp** |
| **Covenant-Strain Recursion** (G/P Bo1 / Bo3) | 35.7% (5–9) / 0–2 | **50.0%** (7–7) / **1–1** | **+14.3 pp** / +1 Bo3 |
| **Covenant-Ash Sacrifice** (P/R Bo1) | 28.6% (4–10) | **35.7%** (5–9) | **+7.1 pp** |
| **Parallax-Covenant Tempo** (B/P Bo1) | 14.3% (2–12) | **21.4%** (3–11) | **+7.1 pp** |
| `set2.PredictiveShielding` (Draft Pick / Main / WR) | 14.3% (1/7) / 0 / — | **81.8%** (9/11) / **6** / **70.0%** (7–3) | **+67.5 pp pick** |
| `set2.MemorialWard` (Draft Pick Rate) | 0.0% | **83.3%** (5/6) | **+83.3 pp pick** |
| `base.ASoulforaSoul` (Draft WR) | 12.5% (1–7) | **33.3%** (2–4) | **+20.8 pp** |
| `base.InsurgentCommander` (Draft WR) | 20.0% (2–8) | **50.0%** (4–4) | **+30.0 pp** |

