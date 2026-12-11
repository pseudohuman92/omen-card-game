# OMEN — Authoritative Faction Mechanical Color Pie

> **Status:** Authoritative Design Specification (`OMEN-COLOR-PIE-001`, synchronized 2026-12-11 post-`OMEN-BALANCE-002` & `OMEN-SET-001`)  
> **Scope:** Mechanical strengths, weaknesses, hard prohibitions, capability matrix, dual-color/hybrid/colorless rules, live **272-card** pool status (`205` Set 1 `base` + `67` Set 2 `set2`; `239` deck-buildable, `33` generated-only), and the historical pre-balance audit trail that governed `OMEN-BALANCE-002`.  
> **Authorization Boundary:** This document governs card design and does not mutate `Guides/omen_cards.json`, `Server/`, `Client/`, `Lore/`, `Website/`, or `Card Art/`. Controversial boundary rulings in **Section 6** were approved by the user (all Option A, 2026-12-10) and implemented in `OMEN-BALANCE-002`.  
> **Cross-References:** [OMEN Design Ideas](design_ideas.md) · [Multicolor Design Ideas](multicolor_design_ideas.md) · [OMEN Visual Aesthetic Guidelines](OMEN_Visual_Aesthetic_Guidelines.md) · [Card Pool Analysis](docs/CARD_POOL_ANALYSIS.md) · [Faction Candidate Mechanics](docs/FACTION_CANDIDATE_MECHANICS.md)

---

## 1. Philosophy, Tiers & OMEN Structural Foundations

OMEN is a **Dark Low Fantasy** tactical card game set in a weathered contemporary-industrial world where real occult, dark-fantasy, and restrained sci-fi phenomena carry tangible physical and institutional cost. Each of the five factions represents a distinct survival doctrine and must have **unmistakable mechanical strengths** paired with **exploitable weaknesses** and **non-negotiable hard prohibitions ("Cannot Do")**. A faction's identity is defined as much by what it *cannot* do as by what it does best.

### 1.1 Access Tier Definitions
- **Primary (`P`):** Core faction identity. Appears frequently across rarities/costs at the most efficient rates, with minimal or thematic conditions.
- **Secondary (`S`):** Supported supporting tool. Appears regularly, but at higher Essence/Knowledge cost, narrower scope, or gated behind faction synergy (e.g., sacrifice, attacking, surviving damage, Command).
- **Tertiary (`T`):** Rare accent. Appears only on occasional high-cost finishers, Transform payoffs, or steep Knowledge-threshold upgrades; never defines the faction's baseline gameplan.
- **Forbidden (`X`):** Hard Prohibition ("Cannot Do"). Never printed on mono-faction cards, generated-only forms, or dual-color cards requiring that faction's Knowledge (see Section 4).

### 1.2 OMEN-Specific Structural Invariants (Non-Negotiable)
1. **Persistent Knowledge & Tomes:** Knowledge (`{B}`, `{G}`, `{P}`, `{R}`, `{Y}`) is persistent and never spent; Essence refreshes at turn start. Only **Parallax (Blue)** directly accelerates Knowledge outside Tomes.
2. **Card Speed & Types:** `Action` + independent `Fast` supertype (`Fast Action`). Retired keywords **`Research`** and **`Graft`** remain banned (0 cards).
3. **Combat Model:** Normal attacks target the opposing player only; `Killer` (Green) is the sole keyword allowing direct unit-vs-unit attack declarations.
4. **Damage vs. Shield:** Damage triggers require **actual Health damage**; fully Shield-absorbed damage does not qualify. Permanent Shield replenishes at its controller's turn start (before Debt repayment and draw).
5. **Approved Expansion Mechanics Integrated (10/10 Slots Complete):**
   - **Parallax (Blue):** `Extrapolate` (top-of-deck discounted play), `Displace N` (tuck enemy unit or Asset Nth from top).
   - **Primordial Strain (Green):** `Overgrow` (modal: destroy target enemy Asset, or give target allied unit `+1{A}/+1{H}` and `Reach` until EOT), `Gorge N` (whenever an enemy unit dealt damage by this unit this turn dies, `+N{A}/+N{H}` and heal `N{H}` from it).
   - **Hollow Covenant (Purple):** `Lien N` (upkeep tax on enemy unit or Asset: pay `{N}` or sacrifice), `Bloodpact N` (pay `N{H}` on play for bonus effect).
   - **Ash (Red):** `Shrapnel N` (when blocked, deal N damage to opposing player), `Surge {N}` (alternate accelerated/amped cost or burst effect).
   - **Aegis (Yellow):** `Lockdown N` (disable enemy Asset's abilities and Transform for N turns), `Escort N` (protective Shield/formation pairing).
6. **Canon World Framing:** Aegis is a **private/transnational security, containment, and defense consortium** (never a sovereign nation, monarchy, or state regime).

---

## 2. Five-Faction + Colorless Capability Matrix

> **Legend:** `P` = Primary · `S` = Secondary · `T` = Tertiary · `X` = Forbidden (Hard Prohibition) · `*` = Pending user sign-off in Section 6.

| Capability Family | Specific Mechanic / Effect | **Blue** (Parallax) | **Green** (Strain) | **Purple** (Covenant) | **Red** (Ash) | **Yellow** (Aegis) | **Colorless** |
|---|---|:-:|:-:|:-:|:-:|:-:|:-:|
| **Card Advantage** | Unconditional Raw Card Draw | **P** | **X** | **X** | **X** | **X** | **X** |
| | Costed / Conditional Card Draw (Life, Debt, Sacrifice, Combat, Board) | **P** (Knowledge/Insight) | **S** (Unit/Transform/Growth) | **P** (Life/Sacrifice/Debt) | **S*** (Impulse / Combat-gated) | **S*** (Block/Command/Shield-gated) | **X** |
| | Deck Selection (`Forecast` / Top-Deck Filtering) | **P** (`Forecast`, `Extrapolate`) | **S** (Unit-only dig) | **S** (`Forecast`) | **X** | **X** | **T** (`UniversalCompendium`) |
| | Deck Search / Tutoring | **S** (Actions/Knowledge) | **S** (Units) | **S** (Any, w/ Life/Debt) | **X** | **S** (Small Units/Assets) | **X** |
| **Unit Removal** | Unconditional Hard `Destroy` | **X** | **X** | **P** | **X** | **X** | **X** |
| | Conditional Hard `Destroy` (Stat/Shield/Cost-gated) | **X** | **T** (Allied Attack > Enemy) | **P** | **X** | **T*** (Sweeper/Retaliation) | **X** |
| | Direct Damage to Units | **X*** | **X** | **T** (`Drain` only) | **P** | **T** (Shield-sacrifice only) | **X*** |
| | Fight / Bite (Unit-deals-Attack damage) | **X** | **P** | **X** | **T** (Hybrid `GR`) | **X** | **X** |
| | Bounce / Tuck / `Displace N` (Enemy Units) | **P** | **X** | **X** | **X** | **X** (Self-bounce only) | **X** |
| | Permanent `Purge` of Enemy Units | **X*** | **X** | **T** (High-cost) | **X** | **T** (High-cost containment) | **X** |
| | `Suppress` / Deplete / Freeze Enemy Units | **S** (Deplete / `-A` freeze) | **X** | **X** | **X** | **P** (`Suppress`) | **X** |
| | Attack / Health Debuffs (`-A/-H`) | **S** (`-A/-0` only) | **X** | **S** (`-A/-H`) | **X** | **T** (`-A/-0` defensive) | **X** |
| **Asset Interaction** | Permanent Direct Asset Destruction | **X** | **P*** (Bio-reclamation) | **X** (Uses `Lien N`) | **P*** (Demolition) | **X** (Uses `Lockdown N`) | **X** |
| | Soft / Delayed Asset Answer (`Displace` / `Lien` / `Lockdown`) | **P** (`Displace N`) | **X** | **P** (`Lien N`) | **X** | **P** (`Lockdown N`) | **X** |
| **Board Wipes** | Destroy-All Unit Sweepers | **X** | **X** | **P** (With Life/Sac cost) | **X** | **S*** (Symmetrical/Conditional) | **X** |
| | Damage-Based Unit/Board Sweepers | **X** | **X** | **X** | **P** | **X** | **X** |
| **Burn & Drain** | Direct Damage to Enemy Player ("Burn") | **X** | **X** | **X** | **P** (`Shrapnel`, Burn) | **X** | **X*** |
| | Direct Health Loss / `Drain` (Non-Damage) | **X** | **X** | **P** | **X** | **X** | **X** |
| **Hand & Stack** | Opponent Hand Discard | **X** | **X** | **P*** | **X** | **X** | **X** |
| | Hand Reveal / Cost-Tax Disruption | **S*** | **X** | **S** | **X** | **T** (Containment tax) | **X** |
| | Stack `Cancel` (Counterspells) | **P*** (Narrow/Action) | **X** | **X*** | **X** | **X** | **X** |
| **Resources** | Direct Knowledge Gain (Non-Tome) | **P** (`{B}`) | **X** | **X** | **X** | **X** | **P** (Tomes only) |
| | Temporary Essence Burst (This Turn) | **P** (Knowledge-scaled) | **X** | **S** (Sacrifice / `Debt`) | **S** (`Debt` / Combat) | **T** (Shield-recycle) | **X** |
| | Cost Reduction (`Insight` / `Extrapolate`) | **P** | **X** | **T** (Sacrifice/Graveyard) | **X** | **T** (Command) | **X** |
| | `Debt` (Incurring & Payoffs) | **X** | **X** | **P** | **S** | **X** | **X** |
| **Defense & Life** | `Shield` (Printed, Permanent, Temporary) | **X** (Hybrid `BY` only) | **X** (Hybrid `GY` only) | **X** (Hybrid `PY` only) | **X** (Hybrid `RY` only) | **P** | **T** (Tome-created only) |
| | Unit Healing & `Regenerate` | **X** | **P** | **X** | **X** | **T** (Hybrid `GY`/`PY`) | **X** |
| | Player Healing / Health Gain | **X** | **X** | **P** (`Drain` / Sacrifice) | **X** | **T** (Shield-first; no raw heal) | **X** |
| **Buffs & Combat** | Permanent Stat Growth (`+A/+H`, `Adapt`, `Harvest`) | **T** (Insight/Knowledge) | **P** | **T** (Sacrifice/Debt) | **X** (Hybrid `GR` only) | **T** (Command auras) | **X** |
| | Temporary Offensive Pump (`+A/+0`) | **T** (Knowledge-trigger) | **S** (`+A/+H`) | **T** (Death-trigger) | **P** | **S** (Formation/Command) | **T** (Tome Asset) |
| | Team-Wide Buffs / Auras | **X** | **T** (Trample aura) | **X** | **S** (`+A/+0` + `Blitz` EOT) | **P** (`Command`) | **X** |
| **Tokens & Graveyard** | Unit Token Generation | **X** | **X** | **P** (Bats, Zombies) | **S** (Stormtroopers, Bloodrunners) | **S** (Sentries) | **X** |
| | Allied Unit Sacrifice (Outlets & Payoffs) | **X** (Hybrid `BP` only) | **T** (`Harvest` watches death) | **P** | **T** (Hybrid `PR` only) | **X** | **X** |
| | Graveyard Recursion (Discard → Hand / Play) | **X** (Hybrid `BP` only) | **X** (Hybrid `GP` only) | **P** | **X** | **T** (Hybrid `PY` small units) | **X** |
| | Self-Discard `Purge` (Fuel) | **T** (Hybrid `BP`) | **S** (Hybrid `GP`) | **P** | **X** | **X** | **X** |
| | Opponent-Discard `Purge` (Graveyard Hate) | **X** | **T*** | **P*** | **X** | **S*** (Containment) | **X** |
| **Keywords** | `Blitz` | **X** | **X** (Hybrid `GR`) | **X** (Hybrid `PR`) | **P** | **X** (Hybrid `RY`) | **X** |
| | `Evasive` | **P** | **X** | **S** | **X** | **S** (Drones/Aircraft) | **X** |
| | `Trample` | **X** | **P** | **T** (Large horrors) | **X** | **X** (See §5 audit) | **X** |
| | `Deadly` | **X** | **X** | **P** | **X** | **X** | **X** |
| | `Killer` | **X** | **P** | **X** | **X** | **X** | **X** |
| | `FirstStrike` | **X** | **X** | **X** | **S** | **T** (Defensive only) | **X** |
| | `Reach` | **X** | **S** (Proposed gap-fill) | **X** | **X** | **S** | **X** |
| | `Defender` / `Retaliate` / `Mobilize` / `Command` | **X** | **X** | **X** | **X** | **P** | **X** |
| | `Adapt` / `Harvest` / `Regenerate` | **X** | **P** | **X** | **X** | **X** | **X** |
| | `Decay` / `Drain` | **X** | **X** | **P** | **X** | **X** | **X** |
| | `Shrapnel N` | **X** | **X** | **X** | **P** | **X** | **X** |
| | `Vigilance` | **X** | **S** (Proposed/Engine) | **X** | **X** | **X** | **X** |
| **Universal** | `Transform` (Unit & Asset) | **P** | **P** | **P** | **P** | **P** | **X** |

---

## 3. Faction Mechanical Profiles

### 3.1 Parallax — The Parallax Institute (Blue — `{B}`)
- **Core Philosophy & Dark Low Fantasy Voice:** *Observes, models, and exploits discrepancies.* Clandestine research wards, arcane-clinical instrumentation, and institutional hubris that turns forbidden knowledge into inevitability.
- **Win Vectors:** Accumulating `{B}` Knowledge past normal Tome limits; chaining `Forecast`, `Insight`, and `Extrapolate` for card/Essence advantage; winning via `Evasive` late-game finishers or `The Theory of Everything` (`15{B}`).
- **Strengths (Primary):**
  - **Direct Knowledge Acceleration:** Sole faction that generates `{B}` outside of Tomes.
  - **Unconditional Card Draw & Selection:** Best raw card draw, `Forecast`, and `Extrapolate` (discounted top-of-deck play).
  - **Knowledge-Scaled Temporary Essence & Cost Reduction:** `Insight`, `Extrapolate`, and `{B}`-scaled temporary Essence bursts.
  - **Tempo & Positional Removal:** Bounce to hand, top-of-deck tuck, and `Displace N` (Units and Assets).
  - **Evasion:** Primary `Evasive` threats.
- **Secondary / Tertiary:**
  - *Secondary:* Depleting enemy units, temporary `-A/-0` combat debuffs, hand-reveal/cost-tax disruption (pending §6.3), Action/Asset `Cancel` (pending §6.2).
  - *Tertiary:* Temporary Knowledge-triggered stat buffs on own units; Action/Knowledge tutoring.
- **Explicit Weaknesses:**
  - **Worst raw unit stats per Essence** (`1.70 (A+H)/E` baseline) and thin early-game (E=1–2) board defense.
  - **No permanent removal of resolved threats:** Once a Unit or Asset resolves, Blue can only delay, deplete, bounce, or `Displace` it — never permanently destroy or burn it.
  - **No life recovery or Shield:** Damage stuck on Blue's life total is permanent.
- **Hard Prohibitions ("Cannot Do"):**
  - **NO** unconditional unit destruction (`Destroy`), **NO** direct damage to players, and **NO** mono-Blue direct damage to units.
  - **NO** permanent Asset destruction (uses `Displace N` only).
  - **NO** player healing, unit healing, `Regenerate`, or mono-Blue `Shield`.
  - **NO** `Blitz`, `Trample`, `Deadly`, `Debt`, or graveyard recursion.

---

### 3.2 Strain — The Primordial Strain (Green — `{G}`)
- **Core Philosophy & Dark Low Fantasy Voice:** *Adapts, endures, and outgrows.* Chimeric biology, mutual-aid Nests, wet industrial overgrowth, and visceral body horror where surviving pain makes the organism stronger.
- **Win Vectors:** Dominating combat with above-rate bodies that grow permanently via `Adapt`, `Harvest`, and `Transform`; punching through blockers with `Trample` and `Killer`; outlasting attrition with unit healing/`Regenerate`; or closing via `The Final Evolution`.
- **Strengths (Primary):**
  - **Permanent Unit Growth & Resilience:** `Adapt`, `Harvest`, permanent `+A/+H` buffs, unit healing, and `Regenerate`.
  - **Board-Dependent Removal:** Fight and bite spells (`Predatory Instinct`, `Savage Pounce`, `Apex Predation`) and `Killer` (the only faction whose units attack enemy units directly).
  - **Combat Breakthrough:** Primary `Trample` faction; strongest mid-to-late-game raw `(A+H)/E` stats.
  - **Asset Reclamation *(proposed §6.1)*:** Primary/Secondary permanent Asset destruction (biological/structural reclamation).
- **Secondary / Tertiary:**
  - *Secondary:* Unit-only top-of-deck digging (`Genetic Memory`, `Survival of the Fittest`); conditional card draw tied to big/grown/transformed units; self-damage enablers on own units; `Reach` (for anti-`Evasive` defense).
  - *Tertiary:* Conditional `Destroy` strictly requiring an allied unit with higher Attack (`Natural Selection`); self-discard `Purge` (via `GP` Assimilate).
- **Explicit Weaknesses:**
  - **Unit-dependent interaction:** With an empty board, Green's fight/bite removal and buffs are dead cards.
  - **Low Fast-speed reach & zero sweepers:** Weak at answering wide token boards or stopping non-combat win conditions without board presence.
  - **Vulnerable to `Deadly`, hard `Destroy`, and `Evasive`** (unless packing `Reach` or `Killer`).
- **Hard Prohibitions ("Cannot Do"):**
  - **NO** board-independent unit removal (no unconditional `Destroy`, no direct spell damage without a unit's Attack).
  - **NO** direct damage to players ("burn") and **NO** board wipes / sweepers.
  - **NO** `Cancel`, **NO** opponent hand disruption, **NO** `Debt`, **NO** `Evasive`, and **NO** `Blitz` (mono-Green).
  - **NO** unconditional card draw, **NO** direct Knowledge gain, and **NO** player healing or mono-Green `Shield`.

---

### 3.3 Covenant — The Hollow Covenant (Purple — `{P}`)
- **Core Philosophy & Dark Low Fantasy Voice:** *Bargains, extracts, and collects.* Occult mortuaries, binding wax-sealed ledgers, necromancy, vampiric bloodlines, and `Debt` — every advantage has a lethal price, and death is merely an accounting transfer.
- **Win Vectors:** Trading Health, `Debt`, and expendable bodies (Bats/Zombies) for superior removal, recursion, and cards; draining the opponent out via `Drain`, sacrifice triggers, and `The Unhallowed`; locking down enemy permanents with `Lien N`; or finishing with `The Great Offering`.
- **Strengths (Primary):**
  - **Hard Unit Removal & Destroy Sweepers:** Unconditional and cost-gated `Destroy` (`Death Warrant`, `A Soul for a Soul`, `Out of Commission`, `Contagion`), plus `Deadly`.
  - **Sacrifice, Tokens & Graveyard Recursion:** Primary allied sacrifice outlets/payoffs, fodder tokens (`Bat`, `Zombie`), and Discard → Hand / Play reanimation.
  - **`Debt` (Primary):** Highest-efficiency Debt spells, units, and Debt-repayment payoffs.
  - **Life Transfer (`Drain` & Health Loss):** Primary player healing (always framed as vampiric `Drain`, sacrifice, or occult bargain) and non-damage opponent Health loss.
  - **Costed Card Draw & `Lien N`:** Powerful card draw paid in Health, Sacrifice, or `Debt`; `Lien N` upkeep pressure on enemy Units and Assets.
  - **Opponent Hand Discard & Graveyard `Purge` *(proposed §6.3, §6.7)*:** Primary hand disruption and discard-pile hate.
- **Secondary / Tertiary:**
  - *Secondary:* `Forecast`, `Evasive` (vampires/bats/assassins), `-A/-H` debuffs, temporary Essence via sacrifice/Debt, deck tutoring (with Life/Debt cost).
  - *Tertiary:* `Trample` (rarely, on oversized Debt/Decay horrors only); high-cost enemy unit `Purge`; permanent stat buffs strictly tied to death/Debt.
- **Explicit Weaknesses:**
  - **Self-inflicted attrition:** Constant Health payments, `Debt` default risk, and sacrifice requirements make Purple vulnerable to Red burn and tempo disruption.
  - **No clean permanent Asset destruction:** Must tax enemy Assets via `Lien N` (giving the opponent a choice to pay) rather than blowing them up outright.
  - **Fragile against graveyard hate and `Shield`:** `Drain` combat damage blocked by Shield yields zero Health gain; enemy `Purge` blanks recursion engines.
- **Hard Prohibitions ("Cannot Do"):**
  - **NO** permanent direct Asset destruction (uses `Lien N` only).
  - **NO** mono-Purple `Shield`, **NO** unit healing/`Regenerate`, and **NO** `Mobilize` / `Command`.
  - **NO** unconditional/cost-free card draw (must cost Health, Sacrifice, `Debt`, or death).
  - **NO** direct damage burn (uses non-damage Health loss and `Drain` instead), **NO** `Blitz` (mono-Purple), and **NO** `Killer`.

---

### 3.4 Ash — The Ash Front (Red — `{R}`)
- **Core Philosophy & Dark Low Fantasy Voice:** *Ignites, breaches, and overwhelms.* Street insurgency, kitbashed demolitions, scorched iron, and volatile alchemical ordnance — spend everything now to shatter fortified lines before tomorrow arrives.
- **Win Vectors:** High-tempo `Blitz` pressure and `Shrapnel N` chip damage that punishes blocking; flexible burn (`Explosive Shot`, `Flame Strike`) clearing blockers or closing out player Health; `Debt`-fueled burst turns; or `Total War`.
- **Strengths (Primary):**
  - **Direct Damage (Units, Players, and Board Sweepers):** Sole primary owner of unrestricted burn (`any enemy`), unit burn, and damage-based sweepers (`Flame Sweep`, `Nuclear Blast`).
  - **Immediate Aggression:** Primary `Blitz`, `Shrapnel N` (anti-blocker chip), and temporary `+A/+0` combat tricks.
  - **Asset Demolition *(proposed §6.1)*:** Primary permanent Asset destruction (explosives/sabotage).
- **Secondary / Tertiary:**
  - *Secondary:* `Debt` (aggressive tempo bursts), `FirstStrike` (on aggressive skirmishers/Transform forms), disposable aggro tokens (`Stormtrooper`), temporary Essence bursts (`Debt`/attack-triggered), impulse/combat-gated card flow *(pending §6.4)*.
  - *Tertiary:* Team-wide temporary `+A/+0` + `Blitz` finishers; sacrifice-for-damage (via `PR` Martyrdom).
- **Explicit Weaknesses:**
  - **Fragile units & poor late-game defense:** Low Health, zero healing, zero Shield; once behind on board against high-Health or Shielded units, damage spells trade down.
  - **Resource exhaustion:** Weak sustained card advantage and zero graveyard recursion; `Debt` misfires are fatal.
  - **Struggles against oversized high-Health threats** that exceed burn thresholds.
- **Hard Prohibitions ("Cannot Do"):**
  - **NO** unconditional hard `Destroy` on units (must use damage).
  - **NO** player healing, unit healing, `Regenerate`, or mono-Red `Shield`.
  - **NO** `Cancel`, **NO** `Forecast`, **NO** `Evasive`, **NO** `Deadly`, **NO** `Suppress`, **NO** bounce/`Displace`, **NO** permanent stat growth (mono-Red), and **NO** graveyard recursion.

---

### 3.5 Aegis — The Aegis Directorate (Yellow — `{Y}`)
- **Core Philosophy & Dark Low Fantasy Voice:** *Contains, fortifies, and coordinates.* A private/transnational security, containment, and defense consortium — monolithic brutalist checkpoints, hexagonal amber ward-barriers, disciplined unit formations, and quarantine protocols.
- **Win Vectors:** Winning attrition through replenishing permanent `Shield` and `Retaliate` blockers; scaling a wide board with `Command` thresholds and `Mobilize` readying; locking down enemy threats with `Suppress` and `Lockdown N`; or winning via `Absolute Dominion`.
- **Strengths (Primary):**
  - **Shield & Defensive Durability:** Sole primary owner of printed, permanent, and temporary `Shield` (`{S}`); highest `(A+H+S)/E` unit durability.
  - **Formation & Readiness:** Primary `Mobilize N`, `Command N` (team auras & scaling), `Defender`, and `Retaliate`.
  - **Containment Control:** Primary `Suppress` (stacking unit lockdown) and `Lockdown N` (multi-turn Asset disabling).
  - **Fast-Speed Defensive Combat Tricks:** Best suite of `Fast Action` Shields, saves, and `Suppress`.
- **Secondary / Tertiary:**
  - *Secondary:* `Evasive` (aerial drones/dropships), `Reach` (perimeter defense), `Sentry` tokens, small-unit tutoring (`Strategic Reinforcements`), defensive/Shield/Command-gated card draw *(pending §6.4)*, symmetrical/conditional sweepers *(pending §5)*, opponent graveyard `Purge` *(pending §6.7)*.
  - *Tertiary:* Allied self-bounce/rescue (`Disassemble`); Shield-sacrifice unit damage (`Shield Barrage` — units only, never face); temporary Essence via Shield recycling.
- **Explicit Weaknesses:**
  - **Low raw Attack & slow closing speed:** Relies on `Command` board mass and attrition; struggles to race combo or burn if its board is cleared.
  - **No clean permanent removal:** Containment (`Suppress`, `Lockdown N`) delays threats rather than permanently removing them (save rare conditional sweepers).
  - **Vulnerable to hard `Destroy`, `Deadly`, and `Lien N`**, which bypass permanent `Shield` entirely.
- **Hard Prohibitions ("Cannot Do"):**
  - **NO** direct damage to players ("burn") and **NO** unconditional unit `Destroy`.
  - **NO** permanent direct Asset destruction (uses `Lockdown N` containment instead).
  - **NO** `Blitz` (mono-Yellow), **NO** `Trample` (see §5 audit on `OptimalPrimo`), **NO** `Debt`, **NO** `Deadly`, **NO** allied sacrifice, and **NO** unconditional card draw.

---

### 3.6 Colorless (Neutral — No Knowledge Requirement)
- **Role:** Universal Knowledge-fixing (**36 Tomes**), neutral infrastructure, and narrow emergency utilities accessible to any deck.
- **Golden Rule ("Strictly Worse / Narrower"):** Any non-Tome Colorless card must be **strictly less efficient, higher-cost, or narrower** than the mono-faction specialist for that effect. Colorless may **never** erase a faction's core weakness (e.g., giving Blue free burn, giving Red free healing, or giving every faction 0-cost Fast Shield-stripping).
- **Hard Prohibitions ("Cannot Do"):**
  - **NO** 0-cost Fast direct damage (`base.Prick` is a break — see §5 and §6.6).
  - **NO** unconditional card draw, **NO** `Cancel`, **NO** hard `Destroy`, **NO** `Debt`, and **NO** `Transform`.

---

## 4. Dual-Color & Hybrid Blending Rules

### 4.1 Gold Multicolor Cards (`{X}{Y}` — Standard OMEN Dual-Color)
All 57 current dual-color cards in `Guides/omen_cards.json` require Knowledge of **both** factions (`{X}{Y}` or steeper). They follow three rules:
1. **Unified Loop Over Stapled Effects:** Combine one faction's enabler with the other's payoff into a single coherent gameplay loop (the 10 canonical archetypes in `Guides/multicolor_design_ideas.md`: `BG` Synthesis, `BP` Forbidden Knowledge, `BR` Overclock, `BY` Protocol, `GP` Assimilate, `GR` Bloodrush, `GY` Fortify, `PR` Martyrdom, `PY` Memorial, `RY` Formation).
2. **Union of Strengths & Secondaries:** A `{X}{Y}` card may combine a Primary/Secondary capability of `X` with a Primary/Secondary capability of `Y` (e.g., `GR` pairs Red `Blitz` with Green permanent `+1/+1` growth; `BY` pairs Blue `Forecast` with Yellow temporary `{S}`).
3. **Hard Prohibitions Always Win (Zero Loopholes):** If a capability is an **approved Hard Prohibition** for *either* faction `X` or faction `Y`, the `{X}{Y}` card **cannot** have it:
   - Dual-color cards should not patch a shared weakness of both colors (e.g., `BG` still has no direct burn; `RY` still has no graveyard recursion).

### 4.2 True Hybrid Cost Cards (Future Rule, If Ever Adopted)
If OMEN ever introduces `either-or` hybrid requirements (playable in mono-`X` *or* mono-`Y`), such cards must obey the **Intersection Rule**: every effect on the card must be legal in mono-`X` alone **AND** legal in mono-`Y` alone.

---

## 5. Live 272-Card Pool Status & Historical Pre-Balance Audit (`OMEN-BALANCE-002` / `OMEN-SET-001`)

The live authoritative catalogue in `Guides/omen_cards.json` contains **272 cards**: **205** Set 1 (`base.*`: `172` deck-buildable + `33` generated-only) and **67** Set 2 (`set2.*`: `67` deck-buildable: `57` dual-color multicolored + `10` dual-color choice+creation Tomes), comprising **239** deck-buildable cards, **33** `generatedOnly` cards (`26` Transform destinations, `5` Infrastructure Assets, `2` token Units: `base.Bat` and `base.Zombie`), **179** mono-faction cards, **57** dual-color cards, **36** Colorless Tomes, and **0** non-Tome Colorless cards (`base.Prick` moved to Red in `OMEN-BALANCE-002`).

### 5.1 Standing Invariant Verification (272-Card Pool)
| Invariant | Result | Violations |
|---|---|---:|
| Zero retired `Research` or `Graft` keywords | **PASS** | 0 / 272 |
| Zero `Trample` on Red / Ash cards (incl. hybrids & transformed forms) | **PASS** | 0 / 272 |
| Zero `Vigilance` or `Cancel` on Yellow / Aegis cards (incl. hybrids) | **PASS** | 0 / 272 |
| Zero non-Tome Colorless cards (Decision 6 Option A implemented) | **PASS** | 0 / 272 |

### 5.2 Structural Interaction Coverage (Post-`OMEN-BALANCE-002`)
All four vacuums identified in the initial pre-balance pool audit were filled in `OMEN-BALANCE-002` following the approved Option A pie rulings in Section 6:
- **Asset Removal & Soft Interaction:** Direct Asset destruction in Red (`base.DemolitionCharge`) and Green (`base.StructuralReclamation`), plus soft/taxed Asset interaction in Blue (`Displace N`: `base.CalculatedErasure`, `base.RealityRejection`), Purple (`Lien N`: `base.ForeclosureWrit`), and Yellow (`Lockdown N`: `base.ContainmentLockdown`).
- **Stack `Cancel`:** Blue-only narrow stack interaction (`base.SignalInterruption`).
- **Opponent Hand Disruption:** Purple discard / hand pressure (`base.LedgerAudit`) and Blue reveal/tax (`base.ComplianceHold`, alongside existing hand-pressure cards).
- **Opponent Discard-Pile `Purge`:** Anti-recursion graveyard containment (`base.SanctuaryQuarantine`).
- **Red Anti-Blocker Pressure (`Shrapnel N`):** Four Ash units carry structured `Shrapnel N` (`base.NotoriousRaiders` `1`, `base.CinderRowBreacher` `2`, `base.OrdnanceVanguard` `2`, `base.AshfrontSiegebreaker` `3`).

### 5.3 Historical Pre-`OMEN-BALANCE-002` Bends & Breaks Audit Table (Provenance Archive)

> **Historical Note:** The table below preserves the pre-`OMEN-BALANCE-002` baseline findings that drove the Option A pie reworks implemented in `OMEN-BALANCE-002` (`base.Prick` moved to Red, `base.RealityRejection` reworked to `Displace 3`/`5`, `base.SpoilsofWar` and `base.NotoriousRaiders` converted to Impulse play, `base.CombatSupplies` converted to rummage, `base.EmergencyResupply` and `base.BarrierRecyclingSystem` tied to Shield absorption, `base.OrbitalStrike` raised to E=5, `base.SingularityProtocol` ping replaced with `-2{A}/-0{H}` + draw, `base.ZombieAmalgam` trimmed to `3/4` without `Trample`, and `set2.ArmoredSurvivor` / `set2.BastionEvolution` updated with §13.14 wording).

| Severity (Pre-Balance) | Card ID | Faction | Historical Pre-Balance Summary | Pie Finding & Rationale | Resolution (`OMEN-BALANCE-002`) |
|---|---|---|---|---|---|
| **BREAK** | `base.Prick` | Colorless → Red | Was E=0 Colorless Fast Action: 1 damage to any enemy. | Colorless 0-cost Fast burn broke Red's direct-damage exclusivity. | **Resolved:** Moved to Red (`{R}`, E=1: 1 damage to up to two enemy units). |
| **BREAK** | `base.RealityRejection` | Blue | Was E=5 Action: Bounce / `6{B}` Purge. | Permanent unconditional unit removal broke Blue's core weakness. | **Resolved:** Reworked to `Displace 3` (`6{B}`: `Displace 5` + draw). |
| **MAJOR BEND** | `base.SpoilsofWar` | Red | Was E=3 Action: draw 2 / `{R}{R}{R}` draw 3. | Cheap raw draw-3 eroded Red's card-exhaustion weakness. | **Resolved:** Converted to Impulse play (reveal top 2 / `{R}{R}{R}` top 3 until EOT). |
| **MAJOR BEND** | `base.CombatSupplies` | Red | Was E=2 Fast Action: draw 1 / attacked draw 2. | Fast E=2 Divination in Red. | **Resolved:** Converted to rummage (discard 1, draw 2; attack grants `+1{A}/+0{H}` until EOT). |
| **MAJOR BEND** | `base.BlitzRobbers` / `base.NotoriousRaiders*` | Red | Was E=1 Fast 1/1 (→2/2) `Blitz`: repeatable draw on player hit. | Repeatable Turn-1 draw engine in Red. | **Resolved:** Base draw capped to first hit (+ `{1}`); `Notorious Raiders` uses `Shrapnel 1` + Impulse play. |
| **MAJOR BEND** | `base.EmergencyResupply` | Yellow | Was E=2 Fast Action: draw 1 / Shield unit draw 2. | Trivial conditional draw-2 in Yellow. | **Resolved:** Reworked to `Mobilize 1. Draw a card.` + bonus draw only if an allied Shield absorbed damage this turn. |
| **MAJOR BEND** | `base.OrbitalStrike` | Yellow | Was E=4 Action: destroy all unshielded units. | Cheap one-sided hard sweeper in Yellow. | **Resolved:** Raised to E=5 and depletes remaining shielded units after stripping Shields. |
| **BEND** | `base.SingularityProtocol` | Blue | Was E=5 Asset: discounted Action dealt 1 damage to enemy unit. | Direct unit damage in mono-Blue. | **Resolved:** Replaced 1-damage ping with `-2{A}/-0{H}` until EOT + draw (once/turn). |
| **BEND** | `base.SingularityManifestation` | Blue | E=6 5/5 `Evasive`: `6{B}` - `+3/+3` and `Trample`. | Extreme `6{B}` tertiary bend on a top-end finisher. | **Grandfathered:** Retained as rare `6{B}` tertiary finisher accent. |
| **BEND** | `base.OptimalPrimo` | Yellow | E=6 5/5/S4 `Trample` `Command`. | Sole mono-Yellow `Trample` finisher. | **Grandfathered:** Retained as rare E=6 top-end outlier. |
| **BEND** | `base.DirectorateHeadquarters` & `base.BarrierRecyclingSystem` | Yellow | Repeatable draw Assets in Yellow. | Ensure Yellow draw stays strictly defensive / board-gated. | **Resolved:** `BarrierRecyclingSystem` raised to E=3 (first Shield absorb/turn: `{1}`; `{Y}{Y}{Y}`: also draw). |
| **MILD BEND** | `base.NaturalSelection` | Green | E=4 Action: destroy enemy unit with less Attack than allied unit. | Board-gated Tertiary removal in Green. | **Retained:** Strictly gated on allied board Attack. |
| **MILD BEND** | `base.ZombieAmalgam` | Purple | Was E=3 4/4 `Decay` `Trample`. | Efficient E=3 Purple unit with `Trample`. | **Resolved:** Trimmed to `3/4` `Decay` (removed `Trample`). |
| **MILD BEND** | `base.ShieldBarrage` | Yellow | E=1 Fast Action: remove allied Shield → deal that damage to enemy unit. | Narrow Shield-sacrifice unit damage (never targets player). | **Clean / Kept:** Valid Yellow Tertiary template. |
| **CLEAN (NOTE)** | `base.EnergyConversion` + Blue Essence cards | Blue | Temporary Essence generation via `{B}` conversion. | Distinct OMEN Blue identity. | **Preserved.** |
| **CLEAN (NOTE)** | All 57 Set 2 Dual-Color cards (`set2.*`) | Dual | 10 pairs (`BG`, `BP`, `BR`, `BY`, `GP`, `GR`, `GY`, `PR`, `PY`, `RY`). | Zero hard-prohibition violations across all 57 dual-color cards. | **Preserved & Clarified:** Migrated to `set2.*` (`OMEN-SET-001`); `set2.ArmoredSurvivor` & `set2.BastionEvolution` use explicit §13.14 Shield-absorption wording. |

---

## 6. Approved Pie Boundary Rulings (User Approved 2026-12-10 — All Option A; Implemented in `OMEN-BALANCE-002`)

> **User Ruling (2026-12-10):** **Option A (Recommended)** was **APPROVED** for all **7 decisions** below (`Decisions 1–7`) and implemented across the 272-card catalogue in `OMEN-BALANCE-002`.

### Decision 1 — Permanent Asset Destruction Ownership (**APPROVED: Option A**)
- **Context (Pre-Balance Baseline):** Prior to `OMEN-BALANCE-002`, zero cards permanently destroyed an Asset; Round-1 had approved soft/taxed Asset answers for Blue (`Displace N`), Purple (`Lien N`), and Yellow (`Lockdown N`).
- **Approved Rule (Option A):** **Red Primary** (demolition/sabotage, e.g. `base.DemolitionCharge`) + **Green Secondary** (biological reclamation/overgrowth, e.g. `base.StructuralReclamation`). Blue (`Displace N`), Purple (`Lien N`), and Yellow (`Lockdown N`) never get permanent direct Asset destruction — preserving five distinct Asset-interaction identities.

### Decision 2 — Stack `Cancel` (Counterspell) Ownership (**APPROVED: Option A**)
- **Context (Pre-Balance Baseline):** Prior to `OMEN-BALANCE-002`, zero cards used `Cancel`.
- **Approved Rule (Option A):** **Blue Primary only**, restricted to narrow/conditional `Cancel` (e.g., `base.SignalInterruption` targeting an Action or Asset, or *"Cancel unless opponent pays `{2}`"*) so Units still resolve onto the board and gameplay stays proactive. Strictly prohibited on Yellow/Aegis.

### Decision 3 — Opponent Hand Disruption Ownership (**APPROVED: Option A**)
- **Context (Pre-Balance Baseline):** Prior to `OMEN-BALANCE-002`, zero dedicated cards interacted directly with the opponent's hand.
- **Approved Rule (Option A):** **Purple Primary** (targeted/conditional discard, e.g. `base.LedgerAudit`) + **Blue Secondary** (hand reveal + temporary cost-tax, e.g. `base.ComplianceHold`, never permanent discard).

### Decision 4 — Red & Yellow Card-Draw Boundaries (**APPROVED: Option A**)
- **Context (Pre-Balance Baseline):** Pre-balance Red had cheap raw draw (`CombatSupplies`, `SpoilsofWar`, `BlitzRobbers`) and Yellow had cheap conditional draw (`EmergencyResupply`, `BarrierRecyclingSystem`).
- **Approved Rule (Option A):** Tighten **Red** to impulse (play from top until EOT), rummage (discard-then-draw), or single-card combat-damage cantrips; tighten **Yellow** to strictly defensive/Shield-absorb/`Command`-gated draw.

### Decision 5 — Blue's `base.RealityRejection` & `base.SingularityProtocol` (**APPROVED: Option A**)
- **Context (Pre-Balance Baseline):** `RealityRejection` previously gave mono-Blue permanent `Purge` at `6{B}`, and `SingularityProtocol` dealt 1 direct damage to an enemy unit.
- **Approved Rule (Option A):** Enforce strict Blue hard prohibitions — `RealityRejection` uses `Displace 3` / `6{B}: Displace 5 + draw`, and `SingularityProtocol` applies `-2{A}/-0{H}` until EOT + draw instead of direct damage.

### Decision 6 — Colorless `base.Prick` & Non-Tome Colorless Policy (**APPROVED: Option A**)
- **Context (Pre-Balance Baseline):** `base.Prick` was previously an E=0 Colorless Fast Action dealing 1 damage to any enemy.
- **Approved Rule (Option A):** Adopt strict Colorless guardrail (Tomes + overpriced narrow utility only; zero 0-cost Fast damage); `base.Prick` moved to **Red (`{R}`, E=1)** in `OMEN-BALANCE-002`.

### Decision 7 — Opponent Discard-Pile `Purge` (Graveyard Hate) Ownership (**APPROVED: Option A**)
- **Context (Pre-Balance Baseline):** Prior to `OMEN-BALANCE-002`, zero cards could purge cards from an opponent's discard pile.
- **Approved Rule (Option A):** **Purple Primary** (soul-collection/foreclosure) + **Yellow Secondary** (biohazard/occult containment, e.g. `base.SanctuaryQuarantine`) + **Green Tertiary** (biomass consumption, primarily via `GP`).
