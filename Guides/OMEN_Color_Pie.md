# OMEN — Authoritative Faction Mechanical Color Pie

> **Status:** Authoritative Design Specification (`OMEN-COLOR-PIE-001`) · **Date:** 2026-12-11  
> **Scope:** Mechanical strengths, weaknesses, hard prohibitions, capability matrix, dual-color/hybrid/colorless rules, and a full 257-card audit of `Guides/omen_cards.json` to govern `OMEN-BALANCE-002` and all future card design.  
> **Authorization Boundary:** This document makes **zero** mutations to `Guides/omen_cards.json`, `Server/`, `Client/`, `Lore/`, `Website/`, or `Card Art/`. Controversial boundary rulings in **Section 6** require explicit user sign-off before any card-database edits occur.  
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
5. **Standing Approved Prohibitions:**
   - **Ash (Red):** **ZERO `Trample`** on any card requiring `{R}` (mono-Red, Red hybrids, and transformed forms).
   - **Aegis (Yellow):** **ZERO `Vigilance`** and **ZERO `Cancel`** on any card requiring `{Y}` (mono-Yellow, Yellow hybrids, and transformed forms).
6. **Approved Round-1 Expansion Mechanics Integrated:**
   - **Parallax (Blue):** `Extrapolate` (top-of-deck discounted play), `Displace N` (tuck enemy unit or Asset Nth from top).
   - **Covenant (Purple):** `Lien N` (upkeep tax on enemy unit or Asset: pay `{N}` or sacrifice).
   - **Ash (Red):** `Shrapnel N` (when blocked, deal N damage to opposing player).
   - **Aegis (Yellow):** `Lockdown N` (disable enemy Asset's abilities and Transform for N turns).
7. **Canon World Framing:** Aegis is a **private/transnational security, containment, and defense consortium** (never a sovereign nation, monarchy, or state regime).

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
| | Stack `Cancel` (Counterspells) | **P*** (Narrow/Action) | **X** | **X*** | **X** | **X** (Approved Ban) | **X** |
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
| | `Trample` | **X** | **P** | **T** (Large horrors) | **X** (Approved Ban) | **X** (See §5 audit) | **X** |
| | `Deadly` | **X** | **X** | **P** | **X** | **X** | **X** |
| | `Killer` | **X** | **P** | **X** | **X** | **X** | **X** |
| | `FirstStrike` | **X** | **X** | **X** | **S** | **T** (Defensive only) | **X** |
| | `Reach` | **X** | **S** (Proposed gap-fill) | **X** | **X** | **S** | **X** |
| | `Defender` / `Retaliate` / `Mobilize` / `Command` | **X** | **X** | **X** | **X** | **P** | **X** |
| | `Adapt` / `Harvest` / `Regenerate` | **X** | **P** | **X** | **X** | **X** | **X** |
| | `Decay` / `Drain` | **X** | **X** | **P** | **X** | **X** | **X** |
| | `Shrapnel N` | **X** | **X** | **X** | **P** | **X** | **X** |
| | `Vigilance` | **X** | **S** (Proposed/Engine) | **X** | **X** | **X** (Approved Ban) | **X** |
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
  - **NO `Trample` — APPROVED STANDING BAN** (mono-Red, all Red hybrids, and all transformed forms). Use `Shrapnel N`, `Blitz`, and burn instead to push damage past blockers.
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
  - **NO `Vigilance` — APPROVED STANDING BAN** (mono-Yellow, all Yellow hybrids, and all transformed forms). Use `Mobilize` instead.
  - **NO `Cancel` — APPROVED STANDING BAN** (mono-Yellow, all Yellow hybrids, and all transformed forms).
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
   - Any `{R}` dual-color card (`BR`, `GR`, `PR`, `RY`) has **ZERO `Trample`**.
   - Any `{Y}` dual-color card (`BY`, `GY`, `PY`, `RY`) has **ZERO `Vigilance`** and **ZERO `Cancel`**.
   - Dual-color cards should not patch a shared weakness of both colors (e.g., `BG` still has no direct burn; `RY` still has no graveyard recursion).

### 4.2 True Hybrid Cost Cards (Future Rule, If Ever Adopted)
If OMEN ever introduces `either-or` hybrid requirements (playable in mono-`X` *or* mono-`Y`), such cards must obey the **Intersection Rule**: every effect on the card must be legal in mono-`X` alone **AND** legal in mono-`Y` alone.

---

## 5. Full 257-Card Pool Audit (Existing Bends, Breaks & Vacuums)

A read-only Python audit (`/tmp/omen-pie-audit.py`) scanned all **257 cards** in `Guides/omen_cards.json` (226 main-deckable, 31 generated-only; 36 Tomes, 57 dual-color, 163 mono-faction, 1 non-Tome Colorless).

### 5.1 Standing Invariant Verification
| Invariant | Result | Violations |
|---|---|---:|
| Zero Red `Trample` (mono, hybrid, transformed) | **PASS** | 0 / 257 |
| Zero Yellow `Vigilance` (mono, hybrid, transformed) | **PASS** | 0 / 257 |
| Zero Yellow `Cancel` (mono, hybrid, transformed) | **PASS** | 0 / 257 |
| Zero retired `Research` or `Graft` keywords | **PASS** | 0 / 257 |

### 5.2 Structural Interaction Vacuums (0 / 257 Cards)
- **Asset Removal / Interaction:** `0 / 257` cards (all 43 main + 7 generated Assets unanswerable; Round-1 `Displace N`, `Lien N`, `Lockdown N` approved; Green/Red Asset destruction escalated in §6.1).
- **Stack `Cancel`:** `0 / 257` cards (escalated in §6.2).
- **Opponent Hand Disruption:** `0 / 257` cards (escalated in §6.3).
- **Opponent Discard-Pile `Purge`:** `0 / 257` cards (escalated in §6.7).

### 5.3 Existing Card Bends & Breaks Audit Table (Advisory for `OMEN-BALANCE-002`)

> **Reminder:** Zero cards in `Guides/omen_cards.json` were modified by this audit.

| Severity | Card ID | Faction | Printed Summary | Pie Finding & Rationale | Recommended Direction (`OMEN-BALANCE-002`) |
|---|---|---|---|---|---|
| **BREAK** | `base.Prick` | Colorless | E=0 Fast Action: *"Deal 1 damage to any enemy."* | **Colorless 0-cost Fast burn.** Strips Aegis Shields for free, kills 1/1s, enables Red triggers in every faction, and breaks Red's direct-damage exclusivity. | Escalated (§6.6): Move to Red (`{R}`), raise to E=1, or restrict to non-player / non-Shield utility. |
| **BREAK** | `base.RealityRejection` | Blue | E=5 Action: *"Return target enemy unit to hand. \| `6{B}` - Purge that unit instead."* | **Permanent unconditional unit removal in Blue.** Directly undermines Blue's core weakness against resolved threats, even at `6{B}`. | Escalated (§6.5): Replace `6{B}` Purge with `Displace 5` / top-of-deck tuck + draw, or approve as rare `6{B}` exception. |
| **MAJOR BEND** | `base.SpoilsofWar` | Red | E=3 Action: *"If opponent lost `{H}` this turn, draw 2 (`{R}{R}{R}`: draw 3)."* | **Cheap raw draw-3 in Red.** Erodes Red's card-exhaustion weakness and Blue's draw primacy. | Escalated (§6.4): Convert to impulse/exile-until-EOT play, cap at draw 2, or add discard/combat-damage gate. |
| **MAJOR BEND** | `base.CombatSupplies` | Red | E=2 Fast Action: *"Draw 1; if you attacked, draw 2."* | **Fast E=2 Divination in Red** for the trivial condition of attacking. | Escalated (§6.4): Change to rummage (discard-then-draw), impulse, or E=3 slow. |
| **MAJOR BEND** | `base.BlitzRobbers` / `base.NotoriousRaiders*` | Red | E=1 Fast 1/1 (→2/2) `Blitz`: *"Attack damage to player → draw a card."* | **Repeatable 1-cost Fast Blitz Ophidian** in Red; gives Red a Blue-style repeatable draw engine on Turn 1. | Escalated (§6.4): Gate to first-time/impulse, or trade draw for `Shrapnel` / temporary Essence. |
| **MAJOR BEND** | `base.EmergencyResupply` | Yellow | E=2 Fast Action: *"Draw 1; if you control a unit with Shield, draw 2."* | **Fast E=2 draw-2 in Yellow** for trivially controlling any Shield unit; erodes Blue's draw primacy. | Escalated (§6.4): Tie bonus to Shield *absorbing damage* or `Command 3`, or convert to `Mobilize` + cantrip. |
| **MAJOR BEND** | `base.OrbitalStrike` | Yellow | E=4 Action: *"Destroy all units without shields. Remove all shields from units with shields."* | **One-sided hard `Destroy` sweeper in Yellow.** Turns a symmetrical control reset into a 4-cost one-sided wipe in the Shield faction. | Rebalance cost/symmetry (e.g., E=5–6 or damage-based / symmetrical `Suppress` wipe) in `OMEN-BALANCE-002`. |
| **BEND** | `base.SingularityProtocol` | Blue | E=5 Asset: *"First `{B}`/turn → Forecast 2. Discounted Action → deal 1 damage to enemy unit."* | **Direct unit damage in mono-Blue** (plus triggers on only 1 Action today). | Escalated (§6.5): Replace 1-damage ping with `-2{A}/-0{H}`, deplete, or `Displace`/draw payoff tied to `Extrapolate`/`Insight`. |
| **BEND** | `base.SingularityManifestation` | Blue | E=6 5/5 `Evasive`: *"`6{B}` - +3/+3 and Trample."* | **`Trample` in mono-Blue** on an already `Evasive` 8/8 finisher. | Replace `Trample` with an on-pie `6{B}` keyword/effect (e.g., untargetable/bounce/draw) or leave as extreme `6{B}` tertiary bend. |
| **BEND** | `base.OptimalPrimo` | Yellow | E=6 5/5/S4 `Trample` `Command` | **`Trample` in mono-Yellow** (sole Yellow `Trample` card). | Replace `Trample` with `Retaliate`/`Reach`/`Mobilize` or formally grandfather as a single top-end outlier. |
| **BEND** | `base.DirectorateHeadquarters` & `base.BarrierRecyclingSystem` | Yellow | E=4 Asset (`Command 2`: draw every turn); E=2 Asset (Shield absorbs → `{1}` + draw) | **Repeatable card-draw creep in Yellow** (5 total mono-Yellow draw cards, 3 repeatable Assets). | Ensure Yellow's draw remains strictly defensive/board-gated (never unconditional); review E=2 `BarrierRecyclingSystem` rate. |
| **MILD BEND** | `base.NaturalSelection` | Green | E=4 Action: *"Destroy target enemy unit with less Attack than target allied unit."* | Uses `Destroy` instead of fight/bite damage (bypasses `Shield`), though strictly board-dependent on allied Attack. | Acceptable as Tertiary board-gated removal, or convert to bite if strict Shield respect is desired. |
| **MILD BEND** | `base.ZombieAmalgam` | Purple | E=3 4/4 `Decay` `Trample` (spawns 2 Zombies on death) | `Trample` on an efficient E=3 Purple unit (`z = +3.01` stat outlier). | Trim stats (`3/4`) or remove `Trample` so Purple `Trample` stays strictly Tertiary on E=4+ finishers (`CreditorofSouls`). |
| **MILD BEND** | `base.ShieldBarrage` | Yellow | E=1 Fast Action: *"Remove all Shield from ally → deal that much damage to enemy unit."* | Direct unit damage in Yellow, but cleanly gated on sacrificing allied Shield and restricted to enemy units only. | **Clean / Keep** as Yellow's narrow Tertiary unit-damage template (never allow face targeting). |
| **CLEAN (NOTE)** | `base.EnergyConversion` + 6 Blue Essence cards | Blue | 7 mono-Blue cards generate temporary Essence (`{1}`–`{4}` this turn). | Distinct OMEN identity: **Blue** (not Green) is primary for temporary Essence generation via `{B}` conversion. | **Preserve** as a signature OMEN Blue strength (distinct from MTG). |
| **CLEAN (NOTE)** | All 57 Dual-Color cards | Dual | 10 pairs (`BG`, `BP`, `BR`, `BY`, `GP`, `GR`, `GY`, `PR`, `PY`, `RY`). | **Zero** hard-prohibition violations across all 57 dual-color cards. (`GY` `ArmoredSurvivor`/`BastionEvolution` have rules-friction with Shield, not a pie break.) | Keep; resolve `GY` Shield-vs-damage-survival wording in `OMEN-BALANCE-002`. |

---

## 6. Escalated Pie Boundary Decisions (For User Sign-Off)

Before `OMEN-BALANCE-002` edits `Guides/omen_cards.json` or adds gap-fill cards, the following **7 material color-pie boundary decisions** require explicit user approval:

### Decision 1 — Permanent Asset Destruction Ownership
- **Context:** Round-1 approved soft/taxed Asset answers for Blue (`Displace N`), Purple (`Lien N`), and Yellow (`Lockdown N`). Currently **0 / 257** cards permanently destroy an Asset.
- **Options:**
  - **Option A (Recommended):** **Red Primary** (demolition/sabotage) + **Green Secondary** (biological reclamation/overgrowth). Blue (`Displace`), Purple (`Lien`), and Yellow (`Lockdown`) never get permanent direct Asset destruction — preserving five distinct Asset-interaction identities.
  - **Option B:** **Green Primary** + **Red Secondary** (same 2-color split, emphasizing Green as the primary anti-infrastructure faction).
  - **Option C:** Give **Red, Green, and Yellow** permanent Asset destruction (blurs Yellow's `Lockdown N` containment identity).

### Decision 2 — Stack `Cancel` (Counterspell) Ownership
- **Context:** Yellow is explicitly banned from `Cancel` (approved invariant), and currently **0 / 257** cards use `Cancel`.
- **Options:**
  - **Option A (Recommended):** **Blue Primary only**, restricted to narrow/conditional `Cancel` (e.g., *"Cancel target Action or Asset"* or *"Cancel unless opponent pays `{2}`"*) so Units still resolve onto the board and gameplay stays proactive.
  - **Option B:** **Blue Primary** + **Purple Tertiary** (narrow Cancel costing Life or `Debt`).
  - **Option C:** **Retire `Cancel` from the base set** (0 cards) and rely exclusively on `Displace N`, `Lockdown N`, `Lien N`, and hand disruption.

### Decision 3 — Opponent Hand Disruption Ownership
- **Context:** Currently **0 / 257** cards interact with the opponent's hand.
- **Options:**
  - **Option A (Recommended):** **Purple Primary** (targeted/conditional discard, e.g., *"Look at enemy hand, choose a non-Tome card to discard"*) + **Blue Secondary** (hand reveal + temporary cost-tax like `Audit N`, never permanent discard).
  - **Option B:** **Purple-only** discard; Blue gets zero hand interaction.
  - **Option C:** No permanent opponent discard in OMEN (only temporary cost-tax / reveal) to avoid non-games.

### Decision 4 — Red & Yellow Card-Draw Boundaries
- **Context:** Current pool gives Red cheap raw draw (`CombatSupplies` E=2 Fast draw 2, `SpoilsofWar` E=3 draw 3, `BlitzRobbers` E=1 repeatable draw) and Yellow cheap draw (`EmergencyResupply` E=2 Fast draw 2 + 3 repeatable draw Assets), eroding Blue's card-draw primacy and Red's card-exhaustion weakness.
- **Options:**
  - **Option A (Recommended):** Tighten **Red** to impulse (play from top until EOT), rummage (discard-then-draw), or single-card combat-damage cantrips; tighten **Yellow** to strictly defensive/Shield-absorb/`Command`-gated draw (reworking `EmergencyResupply`, `CombatSupplies`, `SpoilsofWar`).
  - **Option B:** Keep current conditional draw-2s in Red/Yellow and differentiate Blue solely via *unconditional* draw + `Forecast`/`Extrapolate`.

### Decision 5 — Blue's `base.RealityRejection` (`6{B}` Purge) & `base.SingularityProtocol` (1 Damage Ping)
- **Context:** `RealityRejection` gives mono-Blue permanent unit `Purge` at `6{B}`, and `SingularityProtocol` deals 1 direct damage to an enemy unit.
- **Options:**
  - **Option A (Recommended):** Enforce strict Blue hard prohibitions — rework `RealityRejection`'s `6{B}` upgrade to `Displace 5` (or top-of-deck + draw) and replace `SingularityProtocol`'s 1-damage ping with `-2{A}/-0{H}` or deplete/draw.
  - **Option B:** Grandfather `RealityRejection`'s `6{B}` Purge as an ultra-steep threshold exception, and rework only `SingularityProtocol`.

### Decision 6 — Colorless `base.Prick` & Non-Tome Colorless Policy
- **Context:** `base.Prick` (E=0 Colorless Fast Action: 1 damage to any enemy) is the sole non-Tome Colorless card and gives every faction free Shield-stripping and burn.
- **Options:**
  - **Option A (Recommended):** Adopt strict Colorless guardrail (Tomes + overpriced narrow utility only; zero 0-cost Fast damage) and in `OMEN-BALANCE-002` either move `base.Prick` to **Red (`{R}`)** or rework it to **E=1** non-player / non-Shield utility.
  - **Option B:** Keep `base.Prick` Colorless at **E=1** (*"Deal 1 damage to target unit"* — no player damage, still slower/worse than Red's `Explosive Shot`).

### Decision 7 — Opponent Discard-Pile `Purge` (Graveyard Hate) Ownership
- **Context:** Currently **0 / 257** cards can purge cards from an *opponent's* discard pile, leaving Covenant recursion uncounterable.
- **Options:**
  - **Option A (Recommended):** **Purple Primary** (soul-collection/foreclosure) + **Yellow Secondary** (biohazard/occult containment) + **Green Tertiary** (biomass consumption, primarily via `GP`).
  - **Option B:** **Purple + Yellow only** (keeps Green focused purely on its own discard/board).
