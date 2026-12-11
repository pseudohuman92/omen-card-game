# OMEN — Round-2 Faction Candidate Mechanics Catalogue (20 Fresh Proposals for 5 Open Slots)

> **Goal:** `OMEN-MECHANICS-002` (Design Only) · **Date:** 2026-12-11  
> **Authorization Boundary:** This document is a **design catalogue for user review and selection**. It makes **zero** mutations to `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Color_Pie.md`, `Lore/`, `Server/`, or `Client/`. No candidate mechanic or illustrative card below is canon or approved until explicitly selected by the user.  
> **Authoritative Sources Audited:** `Guides/OMEN_Color_Pie.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/multicolor_design_ideas.md`, `Guides/docs/FACTION_CANDIDATE_MECHANICS.md` (Round 1), and `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`.

---

## 1. Round-2 Mandate, Approved Baseline & Standing Invariants

### 1.1 Approved Round-1 Slate (5 / 10 Slots Filled)
Following user review of `OMEN-MECHANICS-001`, **Parallax (Blue)** is complete (**2/2**), and **5 faction mechanic slots** remain open across the other four factions:

| Faction | Approved Round-1 Pick(s) | Open Slots | Round-1 Rejected (Excluded from Duplication) | Round-2 Proposals |
|---|---|---:|---|---|
| **Parallax (Blue — `{B}`)** | **`Extrapolate`** *(B1)*, **`Displace N`** *(B2)* | **0 (Complete)** | B3 `Discrepancy`, B4 `Audit N`, B5 `Override N` | *None (2/2 complete)* |
| **Primordial Strain (Green — `{G}`)** | *None (0/2)* | **2** | G1 `Shelter N`, G2 `Molt N`, G3 `Track`, G4 `Mend N`, G5 `Diverge` | **5** (`G6`–`G10`) |
| **Hollow Covenant (Purple — `{P}`)** | **`Lien N`** *(P2)* | **1** | P1 `Underwrite N`, P3 `Witness`, P4 `Inter N`, P5 `Toll N` | **5** (`P6`–`P10`) |
| **Ash Front (Red — `{R}`)** | **`Shrapnel N`** *(R1)* | **1** | R2 `Sabotage`, R3 `Salvage N`, R4 `Relay`, R5 `Flashpoint` | **5** (`R6`–`R10`) |
| **Aegis Directorate (Yellow — `{Y}`)** | **`Lockdown N`** *(Y2)* | **1** | Y1 `Overwatch N`, Y3 `Reallocate N`, Y4 `Cordon N`, Y5 `Requisition N` | **5** (`Y6`–`Y10`) |

### 1.2 Non-Negotiable Design, Color-Pie & World Invariants (100% Enforced)
1. **Strict Color-Pie Compliance (`Guides/OMEN_Color_Pie.md`):** Zero pie breaks across all 20 candidates and all 60 illustrative cards.
   - **Green:** No board-independent unit removal, no burn, no sweepers, no unit token generation, no player healing, no mono-Green Shield/Evasive/Blitz, no unconditional draw.
   - **Purple:** No permanent direct Asset destruction (uses `Lien N`), no mono-Purple Shield/Blitz/unit healing, no direct damage burn (uses non-damage Health loss and `Drain`), no unconditional/cost-free draw.
   - **Red:** **ZERO `Trample`** (mono or hybrid), no unconditional unit `Destroy`, no healing/Shield, no cheap raw card draw (uses impulse/rummage/combat-gated flow), no permanent mono-Red stat growth.
   - **Yellow:** **ZERO `Vigilance`** and **ZERO `Cancel`** (mono or hybrid), no player burn, no unconditional unit `Destroy`, no permanent direct Asset destruction (uses `Lockdown N`), no enemy bounce (allied self-bounce only), no unconditional draw.
2. **Dark Low Fantasy + Canon World Framing (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`):** Supernatural, occult, dark-fantasy, and restrained sci-fi phenomena—chimeric mutations, living fungal/xenobiological overgrowth, blood-ink necromancy, demonic/vampiric ledger pacts, alchemical ordnance, and monolithic amber ward-pylons—are canonically real and collide with weathered contemporary-industrial environments at tangible physical cost. **Aegis Directorate** is a private/transnational security, containment, and defense consortium (never a sovereign nation, monarchy, or state regime).
3. **OMEN Structural & Text Conventions (`Guides/OMEN_Card_Text_Conventions.md`):**
   - `Action` + independent `Fast` supertype (`Fast Action`); **zero** retired `Research` or `Graft`.
   - Persistent Knowledge (`{B} → {G} → {P} → {R} → {Y}` canonical ordering; repeat 1–5 same-color icons, compact >5 like `6{B}`).
   - Explicit stat icons (`{A}`, `{H}`, `{S}`), paired signed modifiers (`+1{A}/+0{H}`), permanent-by-default duration (omit "permanently"), newline before every `{X}{X} -` threshold clause.
   - Normal attacks target the opposing player only (`Killer` is the sole exception); damage triggers require actual Health damage (fully Shield-absorbed damage does not qualify).

---

## 2. Primordial Strain (Green — `{G}`) — 2 Open Slots (5 Fresh Candidates)

**Faction Profile & Gaps Targeted:** Primary in permanent unit growth (`Adapt`, `Harvest`), fight/bite, `Killer`, `Trample`, unit healing/`Regenerate`, and biological Asset reclamation (`P*` in `OMEN_Color_Pie.md`); Secondary in `Reach`, `Vigilance`, and unit-only digging. Needs **zero** overlap with Round-1 `G1 Shelter N`, `G2 Molt N`, `G3 Track`, `G4 Mend N`, or `G5 Diverge`, and **zero** unit token generation or player healing.

---

### G6. `Overgrow`
- **Form:** Modal Keyword Action (`Overgrow.`)
- **Exact Rules Template:**
  > `Overgrow.` *(Choose one: Destroy target enemy Asset; or give target allied unit `+1{A}/+1{H}` and `Reach` until end of turn.)*
- **Dark Low Fantasy Flavor Rationale:** Embodies Strain's living urban-wild reclamation—wet mycelium, bone-hard roots, and chimeric tendrils splitting poured concrete relay towers apart or surging up rusted rebar to snare airborne drones and spectral stalkers.
- **Illustrative Example Cards:**
  1. **Culvert Creeper** — Unit (`Mutant/Plant`) · Cost `{3}` · `{G}{G}` · `2{A}/4{H}`  
     `When this unit enters play, Overgrow.`
  2. **Root-Fracture Surge** — Fast Action · Cost `{2}` · `{G}`  
     `Overgrow.`  
     `{G}{G}{G} - Choose both instead.`
  3. **Mycelial Sapper** — Unit (`Mutant/Tracker`) · Cost `{4}` · `{G}{G}` · `3{A}/4{H}` · `Trample`  
     `When this unit enters play, Overgrow.`  
     `Whenever an enemy Asset is destroyed, draw a card.`
- **Cross-Faction & Hybrid Synergy Hooks:** Closes **two** major Green gaps simultaneously—permanent biological **Asset reclamation** (Decision 1 in `OMEN_Color_Pie.md`) AND **anti-`Evasive` `Reach`**—while remaining 100% main-deckable in Draft when opponents run zero Assets! Complements Blue `Displace N` (`BG` Synthesis: bounce/tuck Units while Green permanently destroys Assets), Purple `Lien N` (`GP` Assimilate: punish opponents who pay `Lien` upkeep by destroying the Asset anyway), and Yellow `Lockdown N` (`GY` Fortify: finish off locked-down Assets). Note that the `+1{A}/+1{H}` is permanent while `Reach` lasts until end of turn.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Standard two-mode choice at play/trigger targeting (`MoveCardAttempt` Play → Discard on enemy Asset, OR permanent `+1{A}/+1{H}` modifier + end-of-turn `Reach` grant on allied unit). Zero new zones, markers, or replacement hooks.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Cheap `Fast Action` Asset destruction at E=2 could invalidate E=4–5 build-around Assets if it also grants permanent stats too cheaply.
  - *Guardrail:* Price standalone `Fast Action` `Overgrow` at E=2 (`{G}`) with single-mode default (requiring `{G}{G}{G}` for both modes), and attach ETB `Overgrow` to E=3+ Units with modest base stats.

---

### G7. `Predate`
- **Form:** Triggered Keyword (`Predate`)
- **Exact Rules Template:**
  > `Predate` *(When this unit enters play, you may have it deal damage equal to its Attack to target enemy unit with less Attack than this unit.)*
- **Dark Low Fantasy Flavor Rationale:** Visceral Strain ambush predation—chimeric stalkers erupting from flooded drainage channels and dark industrial alleys to tear down smaller prey before the target can even raise a weapon.
- **Illustrative Example Cards:**
  1. **Sluice-Gate Stalker** — Unit (`Mutant/Beast`) · Cost `{3}` · `{G}{G}` · `3{A}/3{H}`  
     `Predate.`
  2. **Tendon Ripper** — Unit (`Mutant/Predator`) · Cost `{5}` · `{G}{G}{G}` · `5{A}/4{H}` · `Trample`  
     `Predate.`
  3. **Riotborn Ambusher** — Unit (`Mutant/Predator`) · Cost `{4}` · `{G}{R}` · `3{A}/3{H}`  
     `Bloodrush 2. Predate.`
- **Cross-Faction & Hybrid Synergy Hooks:** Pure board-dependent Green bite removal that respects Aegis `Shield` (deals damage, unlike `NaturalSelection`'s `Destroy`). Creates electric dual-color loops: `GR` Bloodrush enters with `+2{A}/+2{H}` before `Predate` resolves, letting it hunt larger prey; `BG` Synthesis pairs Blue `-A/-0` debuffs with `Predate` to expand legal targets; `GP` pairs Purple `-A/-H` debuffs (`Condemn`) with `Predate`; and `Extrapolate` (`BG`) cheats `Predate` ambushes at a discount!
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Standard ETB `TriggeredAbility<CardMoved>` (`→ Play`) that checks legal enemy units (`target.attack < source.attack`) and submits a `DealDamageAttempt(source, target, source.attack)`. Optional ("you may") avoids forced bad interactions with `Retaliate`/survive-damage foes.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Repeatedly sniping every 1–2 Attack utility unit on curve can snowball tempo hard in Draft.
  - *Guardrail:* Keep base Attack conservative on E=2–3 `Predate` units (`2{A}`–`3{A}`), restrict `Predate` to enemy units with *strictly less* Attack (so equal-size blockers are safe), and never pair `Predate` with `Deadly`.

---

### G8. `Gorge N`
- **Form:** Parameterized Triggered Combat Keyword (`Gorge N`)
- **Exact Rules Template:**
  > `Gorge N` *(Whenever an enemy unit dealt damage by this unit this turn dies, give this unit `+N{A}/+N{H}` and heal `N{H}` from it.)*
- **Dark Low Fantasy Flavor Rationale:** Unapologetic Dark Low Fantasy body horror—chimeric hunters metabolizing felled prey on the spot, knitting lacerated tissue and thickening bone plates from fresh biomass in wet industrial shadow.
- **Illustrative Example Cards:**
  1. **Carrion Chimera** — Unit (`Mutant/Beast`) · Cost `{3}` · `{G}{G}` · `3{A}/4{H}`  
     `Killer. Gorge 1.`
  2. **Canal Maw** — Unit (`Mutant/Horror`) · Cost `{5}` · `{G}{G}{G}` · `4{A}/6{H}`  
     `Trample. Gorge 2.`
  3. **Bile-Stained Hound** — Unit (`Mutant/Beast`) · Cost `{2}` · `{G}` · `2{A}/3{H}`  
     `Gorge 1.`  
     `{G}{G}{G} - This unit has Vigilance.`
- **Cross-Faction & Hybrid Synergy Hooks:** Supercharges Green's iconic **`Killer`** keyword and fight/bite spells (`Predatory Instinct`, `Savage Pounce`, `Predate`)—turning every hunted enemy unit into permanent growth and unit healing! Completely distinct from `Harvest` (which watches *allied* deaths) and obeys Green's **NO player healing** rule (heals *this unit* only). Pairs brilliantly with `Shrapnel N` / Red burn (`GR`: finish off a damaged blocker to trigger `Gorge`!), `Lien N` (`GP`: damage an enemy unit, then force its sacrifice to trigger `Gorge`!), and `Lockdown N` (`GY`).
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low–Medium.** Track a per-turn set of `damagedBySourceIds` on each unit (cleared at end of turn, populated by `TypedObserver<DamageDealt>` on actual Health damage), then fire `TriggeredAbility<CardMoved>` (`Play → Discard` via death/sacrifice) to apply `+N{A}/+N{H}` and heal `N{H}` on the surviving `Gorge` unit.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Paired with `Killer` and `Gorge 2`, a single unit can eat small blockers turn after turn while healing back to full every time.
  - *Guardrail:* Reserve `Gorge 2` for E=5+ units without `Killer`; pair `Killer` only with `Gorge 1` on E=3–4 bodies; require actual Health damage dealt by the `Gorge` unit (fully Shield-absorbed hits do not mark the target for `Gorge`).

---

### G9. `Apex`
- **Form:** Ability Word (`Apex — If you control a unit with greater Attack than every enemy unit, [effect].`)
- **Exact Rules Template:**
  > `Apex — If you control a unit with greater Attack than every enemy unit, [effect].`
- **Dark Low Fantasy Flavor Rationale:** Reflects Strain's ruthless biological hierarchy (*Ascendants* and territorial nest-alphas)—once the largest monstrous silhouette dominates the sector, lesser predators and scavengers press the breach with feral confidence.
- **Illustrative Example Cards:**
  1. **Territory Alpha** — Unit (`Mutant/Predator`) · Cost `{4}` · `{G}{G}` · `4{A}/4{H}`  
     `Apex — This unit has Trample and Vigilance.`
  2. **Feral Dominion** — Action · Cost `{3}` · `{G}{G}`  
     `Target allied unit deals damage equal to its Attack to target enemy unit.`  
     `Apex — Draw a card.`
  3. **Nest Lookout** — Unit (`Mutant/Scout`) · Cost `{2}` · `{G}` · `2{A}/3{H}`  
     `Reach.`  
     `Apex — When this unit enters play, give target allied unit +1{A}/+1{H}.`
- **Cross-Faction & Hybrid Synergy Hooks:** Cleanly distinct from Round-1 `G5 Diverge` (which compared a unit's own current vs. printed stats)—`Apex` creates **live two-player board tension** where both players fight over who holds the single highest Attack! Rewards `Adapt`, `Harvest`, `Gorge`, `Trample`, and `GR` Bloodrush. Pairs directly with **Blue `Displace N`** (`BG`: tuck the opponent's largest threat to turn on `Apex`!) and **Purple `Lien N`** (`GP`: tax the opponent's largest unit off the board to claim `Apex`!). Also gives Green its approved Secondary **unit/growth-gated conditional card draw** and **`Vigilance`**.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Pure read-only predicate on `RulesView` (`maxAlliedAttack > maxEnemyAttack`, where an empty enemy board has `maxEnemyAttack = -1` so any allied unit with `Attack >= 0` qualifies—or specify `> 0` if 0-Attack walls shouldn't qualify; requiring `maxAlliedAttack > 0 && maxAlliedAttack > maxEnemyAttack` is cleanest). Zero new events or markers.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* "Win-more" snowballs when ahead on board, or self-referential stat loops if an `Apex` continuous aura buffs its own Attack.
  - *Guardrail:* Never put an Attack-increasing static buff inside a continuous `Apex` clause (grant keywords like `Trample`/`Vigilance` or trigger ETB/Action bonuses instead), and ensure base cards have fair stats when behind.

---

### G10. `Symbiosis N`
- **Form:** Parameterized Triggered Growth Keyword (`Symbiosis N`)
- **Exact Rules Template:**
  > `Symbiosis N` *(Whenever another allied unit enters play with greater Attack or greater Health than this unit, give this unit `+N{A}/+N{H}`.)*
- **Dark Low Fantasy Flavor Rationale:** Captures Strain's *Weir Nests* and xenobiological symbiosis—when a heavier mutated organism joins a colony, nearby hosts sympathetically knit matching cartilage, muscle, and vascular tissue through shared mycelial networks.
- **Illustrative Example Cards:**
  1. **Mycelial Host** — Unit (`Mutant/Symbiote`) · Cost `{1}` · `{G}` · `1{A}/2{H}`  
     `Symbiosis 1.`
  2. **Suture Weaver** — Unit (`Mutant/Healer`) · Cost `{2}` · `{G}` · `1{A}/3{H}`  
     `Symbiosis 1.`  
     `Whenever this unit gains +A/+H from Symbiosis, heal 1{H} from another target allied unit.`
  3. **Colony Behemoth** — Unit (`Mutant/Beast`) · Cost `{4}` · `{G}{G}` · `3{A}/4{H}`  
     `Symbiosis 2. Reach.`
- **Cross-Faction & Hybrid Synergy Hooks:** Pure Green permanent growth that rewards **curving small-to-big units**—zero overlap with `Adapt` (survive damage), `Harvest` (ally dies), `G1 Shelter`, `G2 Molt`, or retired `Graft` (no counter movement). Explosive synergy with **`GR` Bloodrush** (a Bloodrush unit enters already buffed, triggering `Symbiosis` on bigger allies!), **`BG` Synthesis** + **`Extrapolate`** (cheating a larger unit off the top of the deck!), **`GY` Fortify**, and **`Transform`** (larger transformed units entering/scaling).
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Single `TypedObserver<CardMoved>` (`→ Play` for another allied unit) checking `entering.attack > self.attack || entering.health > self.health` against the post-entry `EventSnapshot` (so entry-replacement buffs like `Bloodrush` are already applied per `UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`).
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Two cheap `Symbiosis` 1-drops rapidly growing into 4/5s on Turn 3 off normal curve plays.
  - *Guardrail:* Start `Symbiosis 1` units with low printed stats (`1/2` at E=1, `1/3` at E=2) so each trigger naturally raises the bar for the next one (self-limiting ceiling!), and reserve `Symbiosis 2` for E=4+ units.

---

### Primordial Strain (Green) Round-2 Comparison Matrix (2 Open Slots)

| Candidate | Form | Design Space | Draft Appeal | Constructed Appeal | Board Complexity | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **G6. `Overgrow`** | Modal Keyword Action | High | Very High | Very High | Very Low | High | Low |
| **G7. `Predate`** | Triggered Keyword | Medium–High | Very High | High | Low | High | Low |
| **G8. `Gorge N`** | Param. Triggered Keyword | High | Very High | High | Low | High | Low–Medium |
| **G9. `Apex`** | Ability Word | High | High | High | Low | Medium–High | Low |
| **G10. `Symbiosis N`** | Param. Triggered Keyword | High | Very High | High | Low | High (self-limiting) | Low |

**Recommended Top 2 Picks (Primordial Strain — 2 Open Slots):**
1. **`G6. Overgrow` (Slot #1):** Single-handedly closes Green's **Asset reclamation** vacuum AND **anti-`Evasive` `Reach`** gap in a Draft-friendly modal keyword with **Low** engine complexity and vivid urban-overgrowth flavor.
2. **`G8. Gorge N` (Slot #2):** Pure Dark Low Fantasy chimeric predation that supercharges Green's signature `Killer` and fight/bite spells while honoring Green's no-player-healing boundary. *(Close Runner-up: `G10. Symbiosis N` if preferring a curve-out colony growth mechanic over combat predation.)*

---

## 3. Hollow Covenant (Purple — `{P}`) — 1 Open Slot (Complementing Approved `Lien N`)

**Approved Round-1 Pick:** **`Lien N`** *(Put a Lien `{N}` marker on target enemy unit or Asset; at the start of its controller's turn, after Debt repayment, they must pay `{N}` or sacrifice it.)*  
**Faction Profile & Gaps Targeted:** Primary in hard `Destroy`, `Deadly`, sacrifice/tokens/graveyard recursion, `Debt`, `Drain`/Health loss, costed card draw, opponent hand discard (`P*`), and opponent discard-pile `Purge` (`P*`). Needs **zero** overlap with Round-1 `P1 Underwrite N`, `P3 Witness`, `P4 Inter N`, or `P5 Toll N`, and **zero** permanent direct Asset destruction, burn, or cost-free draw.

---

### P6. `Bloodpact N`
- **Form:** Parameterized Optional-Cost Play Keyword (`Bloodpact N — [Effect].`)
- **Exact Rules Template:**
  > `Bloodpact N — [Effect].` *(When you play this card, you may pay `N{H}`. If you do, [effect]. You cannot pay more Health than you have.)*
- **Dark Low Fantasy Flavor Rationale:** The defining occult ritual of the *Ninth Ledger House* and *Patron Houses*—pricking a thumb to sign a wax-sealed addendum in warm blood, trading mortal vitality for immediate forbidden leverage.
- **Illustrative Example Cards:**
  1. **Wax-Seal Collector** — Unit (`Human/Bailiff`) · Cost `{2}` · `{P}` · `2{A}/2{H}` · `Drain`  
     `Bloodpact 2 — When this unit enters play, Lien target enemy unit or Asset 1.`
  2. **Sanguine Audit** — Action · Cost `{2}` · `{P}{P}`  
     `Draw a card.`  
     `Bloodpact 3 — Draw two cards instead and Forecast 1.`
  3. **Crimson Foreclosure** — Fast Action · Cost `{3}` · `{P}{P}`  
     `Target enemy unit gets -3{A}/-3{H} until end of turn.`  
     `Bloodpact 3 — Destroy that unit instead.`
- **Cross-Faction & Hybrid Synergy Hooks:** Completely distinct from Round-1 `P1 Underwrite N` (which traded `Debt` for an Essence discount)—`Bloodpact N` trades **Health** for **escalated effects** across Units, Actions, and Assets! Creates a thrilling risk-reward loop with Purple's **`Drain`** (recovering spent Health) and **`Lien N`** (upgrading baseline removal/tax cards into lethal tempo plays). Pairs with `BP` Forbidden Knowledge (draw/Forecast engines), `PY` Memorial (stabilizing behind Aegis Shields after paying Health), and `PR` Martyrdom (aggressive life-as-a-resource races).
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low–Medium.** Single optional boolean flag (`payBloodpact`) during play acceptance; validates `player.health > N` (or `>= N` per OMEN life-payment standard; requiring `player.health > N` prevents accidental self-lethal misclicks) and deducts `N{H}` as an additional cost on play commit.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Cheap `Bloodpact` card draw or hard removal in `PY` (behind Aegis Shields) could feel like "free" upsides when life pressure is low.
  - *Guardrail:* Price Health payments meaningfully (`2{H}`–`3{H}` on E=2–3 cards, `4{H}`+ on sweepers/finishers), ensure base modes are slightly below rate without `Bloodpact`, and remember Red burn + `Shrapnel N` naturally punish reckless `Bloodpact` spending!

---

### P7. `Seize N`
- **Form:** Parameterized Keyword Action (`Seize N.`)
- **Exact Rules Template:**
  > `Seize N.` *(Look at the enemy player's hand. You may choose a non-Tome card in it with cost `{N}` or less. That player discards the chosen card.)*
- **Dark Low Fantasy Flavor Rationale:** Covenant mortuary bailiffs and bound shadow-witnesses enforcing repossession before a rival's plan ever leaves the vault—plucking an unregistered contract or relic straight out of a debtor's grip.
- **Illustrative Example Cards:**
  1. **Ledger Repossessor** — Unit (`Human/Collector`) · Cost `{2}` · `{P}` · `2{A}/1{H}`  
     `When this unit enters play, Seize 2.`
  2. **Confiscation Writ** — Action · Cost `{2}` · `{P}{P}`  
     `Seize 4. You lose 1{H}.`
  3. **Inquisitor of Accounts** — Unit (`Vampire/Inspector`) · Cost `{4}` · `{P}{P}{P}` · `3{A}/4{H}` · `Evasive`  
     `When this unit enters play, Seize 5.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Directly closes OMEN's 0-opponent-hand-disruption vacuum** (Decision 3 in `OMEN_Color_Pie.md`) with clean, targeted Purple discard—completely distinct from Round-1 `P5 Toll N` (opponent-choice punisher). Pairs wickedly with **`Lien N`** (strip cheap defensive answers while `Lien` taxes their board), **`Displace N`** (`BP`: tuck a resolved threat, strip their backup), and **`Lockdown N`** (`PY`: lock down their Asset and strip their follow-up).
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Medium.** Requires a `PendingDecision` hand-reveal selector filtered to non-Tome cards with `essenceCost <= N`, followed by `MoveCardAttempt` (`Hand → Discard`). Reuses the same client hand-peek UI pattern useful for future inspection effects.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Turn-1 unrestricted hand-stripping or Tome-discarding creates miserable non-games.
  - *Guardrail:* Always **exclude Tomes** (hard rules clause), keep `Seize` strictly **slow-speed** (never on `Fast Action`s so opponents can't be locked out on their draw step!), and cap `N=2` on E=1–2 cards and `N=4` on E=2–3 standalone Actions.

---

### P8. `Revenant {N}`
- **Form:** Parameterized Graveyard-Play Keyword (`Revenant {N}`)
- **Exact Rules Template:**
  > `Revenant {N}` *(`{N}`, Pay `2{H}`: Return this unit from your discard pile to play. It gains `Decay`. If it would leave play, purge it instead. Activate only during your turn when the stack is empty.)*
- **Dark Low Fantasy Flavor Rationale:** Quiet, tenebristic necromancy—bound corpses and oath-sworn debtors called back from the mortuary drawers for one final enforced shift before their physical form crumbles and their ledger closes permanently.
- **Illustrative Example Cards:**
  1. **Unclaimed Bailiff** — Unit (`Zombie/Bailiff`) · Cost `{2}` · `{P}` · `2{A}/2{H}`  
     `Revenant {2}.`  
     `When this unit enters play, Lien target enemy unit 1.`
  2. **Ossuary Witness** — Unit (`Spirit/Witness`) · Cost `{3}` · `{P}{P}` · `3{A}/2{H}` · `Deadly`  
     `Revenant {3}.`  
     `When this unit dies, draw a card and lose 1{H}.`
  3. **Dread Creditor** — Unit (`Demon/Collector`) · Cost `{5}` · `{P}{P}{P}` · `5{A}/4{H}` · `Drain`  
     `Revenant {4}.`
- **Cross-Faction & Hybrid Synergy Hooks:** Iconic **Purple Primary graveyard recursion** built natively on OMEN's existing **`Decay`** keyword! Every `Revenant` unit returns for one explosive turn (triggering ETBs like **`Lien N`**, attacking with `Drain`/`Deadly`, or feeding sacrifice outlets in `BP`/`PR`), then dies at end of turn (triggering **`PY` Memorial** and `Harvest`!) and purges itself cleanly so it never creates infinite loops. Creates rich strategic tension with **`GP` Assimilate** (do you purge this unit for growth or pay `Revenant` to bring it back?) and opponent graveyard hate (`Quarantine`).
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Medium.** Activated ability usable from the `Discard` zone (`ZonePolicy.DISCARD`), moving the unit `Discard → Play`, attaching `Decay`, and registering a mandatory `ReplacementAbility<MoveCardAttempt>` (`Play → any non-Purged zone` rewrites destination to `Purged`). Exercises `LiveEventCoordinator` cleanly with zero optional prompts.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Self-recurring units generating endless chump-blockers or infinite sacrifice loops.
  - *Guardrail:* The **mandatory purge-on-leave replacement** guarantees every `Revenant` card can only return **once**; slow-turn activation prevents instant-speed surprise blockers; and the `2{H}` payment keeps Covenant's life-attrition weakness intact.

---

### P9. `Condemn N`
- **Form:** Parameterized Keyword Action (`Condemn target enemy unit N.`)
- **Exact Rules Template:**
  > `Condemn target enemy unit N.` *(Give it `-N{A}/-N{H}`. When it dies, its controller loses `N{H}`.)*
- **Dark Low Fantasy Flavor Rationale:** Stamping a living target with a crimson-violet death warrant from the *Ninth Ledger House*—their strength withers under the curse, and the moment they fall, the Covenant collects the balance directly from their patron's vitality.
- **Illustrative Example Cards:**
  1. **Wax-Stamped Verdict** — Fast Action · Cost `{2}` · `{P}`  
     `Condemn target enemy unit 2.`
  2. **Mortuary Clerk** — Unit (`Human/Mortician`) · Cost `{3}` · `{P}{P}` · `2{A}/3{H}`  
     `When this unit enters play, Condemn target enemy unit 1.`
  3. **Sentence of Default** — Action · Cost `{4}` · `{P}{P}{P}`  
     `Condemn target enemy unit 3. Lien another target enemy unit or Asset 2.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Vicious, natural combo with approved `Lien N`!** Putting `Condemn` and `Lien` on an enemy unit traps the opponent in a brutal fork: pay `Lien` upkeep every turn on a weakened unit, or sacrifice it and immediately lose `N{H}`! Also bypasses Aegis **`Shield`** cleanly (stat reduction is not damage, and `Condemn` causes non-damage Health loss—100% obeying Purple's NO direct-damage burn rule!). Fuels `GP` (`Predate` targets weakened units!), `PR` (accelerates lethal clocks alongside `Shrapnel N`!), and `BP` control.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low–Medium.** Applies permanent `-N{A}/-N{H}` (triggering standard 0-Health state-based death immediately if lethal!) and increments a `condemnedValue` integer on the unit; a `TypedObserver<CardMoved>` (`Play → Discard` via death/sacrifice) deducts `condemnedValue{H}` from the dying unit's controller.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Stacking `Condemn` + cheap kill spells turns Purple into a faster face-burn deck than Red.
  - *Guardrail:* Cap `Condemn` at `N=1–2` on E=2–3 cards and `N=3` on E=4+ cards; require the unit to actually *die* (bouncing via `Displace N` or `Extract`, or `Purge`, cleanly avoids the Health loss—creating great cross-faction counterplay!).

---

### P10. `Requiem`
- **Form:** Ability Word (`Requiem — If there are 4 or more cards in your discard pile, [effect].`)
- **Exact Rules Template:**
  > `Requiem — If there are 4 or more cards in your discard pile, [effect].`
- **Dark Low Fantasy Flavor Rationale:** Named for Covenant's candlelit vigils and subterranean ossuaries—once enough entries fill the mortuary ledger, the accumulated weight of past sacrifices empowers every subsequent rite.
- **Illustrative Example Cards:**
  1. **Vigil Usher** — Unit (`Human/Witness`) · Cost `{2}` · `{P}` · `2{A}/2{H}`  
     `Requiem — This unit has Deadly and Drain.`
  2. **Ledger Tally** — Action · Cost `{2}` · `{P}{P}`  
     `Target enemy unit gets -2{A}/-2{H} until end of turn.`  
     `Requiem — Draw a card and lose 1{H}.`
  3. **Vault Warden** — Unit (`Vampire/Warden`) · Cost `{4}` · `{P}{P}` · `3{A}/4{H}` · `Evasive`  
     `Requiem — When this unit enters play, Lien target enemy unit or Asset 2.`
- **Cross-Faction & Hybrid Synergy Hooks:** Clean, low-complexity set glue distinct from Round-1 `P3 Witness` (single-turn death check). Rewards trading, `Decay`, sacrifice, and `Forecast`, pairs cleanly with **`Lien N`** (midgame upgrade payoff), and creates meaningful cross-faction counterplay against graveyard hate (`Y6 Quarantine`). Works across `BP`, `GP` (tension with `Assimilate` purging your own discard!), `PR`, and `PY`.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Pure read-only predicate on `RulesView` (`player.discardPile.size() >= 4`). Zero new state, markers, or prompts.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Too easy to enable by Turn 3 if threshold is 3, or too slow in Draft if threshold is 6+.
  - *Guardrail:* Tune threshold to **4 cards** (hits reliably around Turn 3–4 in both Draft and Constructed) and gate `Requiem` card draw behind Purple's standard `lose 1{H}` cost.

---

### Hollow Covenant (Purple) Round-2 Comparison Matrix (1 Open Slot, Pairing with `Lien N`)

| Candidate | Form | Synergy w/ `Lien N` | Design Space | Draft Appeal | Constructed Appeal | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **P6. `Bloodpact N`** | Param. Optional-Cost Keyword | High | Very High | Very High | Very High | High | Low–Medium |
| **P7. `Seize N`** | Param. Keyword Action | Very High | Medium–High | Medium–High | Very High | Medium–High | Medium |
| **P8. `Revenant {N}`** | Param. Graveyard Keyword | High | High | Very High | Very High | Very High (Decay-native) | Medium |
| **P9. `Condemn N`** | Param. Keyword Action | Very High | High | Very High | High | High | Low–Medium |
| **P10. `Requiem`** | Ability Word | Medium–High | High | High | High | Medium | Low |

**Recommended Top Pick (Hollow Covenant — 1 Open Slot):**
- **`P6. Bloodpact N` (Top Pick):** Broadest set-wide design space across Units, Actions, and Assets, unmistakable Dark Low Fantasy occult-contract identity, thrilling synergy with `Drain` and `Lien N`, and **Low–Medium** engine complexity. *(Close Runner-ups: `P8. Revenant {N}` for OMEN-native `Decay` necromancy, or `P9. Condemn N` for the tightest direct mechanical combo with `Lien N`.)*

---

## 4. Ash Front (Red — `{R}`) — 1 Open Slot (Complementing Approved `Shrapnel N`)

**Approved Round-1 Pick:** **`Shrapnel N`** *(Whenever this unit becomes blocked, it deals N damage to the opposing player.)*  
**Faction Profile & Gaps Targeted:** Primary in direct damage (units, players, damage sweepers), `Blitz`, `Shrapnel N`, temporary `+A/+0`, and Asset demolition (`P*`); Secondary in `Debt`, `FirstStrike`, disposable tokens, and impulse/rummage card flow (`S*`). Needs **zero** overlap with Round-1 `R2 Sabotage`, `R3 Salvage N`, `R4 Relay`, or `R5 Flashpoint`, **ZERO Red `Trample`**, and **no cheap raw card draw**.

---

### R6. `Volatile N`
- **Form:** Parameterized Triggered Death Keyword (`Volatile N`)
- **Exact Rules Template:**
  > `Volatile N` *(When this unit dies, it deals N damage to any enemy.)*
- **Dark Low Fantasy Flavor Rationale:** Ash Front's *Improvised Demolitions* and alchemical sappers strapping unstable cordite canisters and pressurized ember-cells to their rigs—stopping them with bullets or blades only detonates the payload.
- **Illustrative Example Cards:**
  1. **Ember-Canister Runner** — Unit (`Human/Saboteur`) · Cost `{2}` · `{R}` · `2{A}/1{H}`  
     `Blitz. Volatile 1.`
  2. **Pressurized Breacher** — Unit (`Human/Insurgent`) · Cost `{4}` · `{R}{R}` · `4{A}/3{H}`  
     `Shrapnel 2. Volatile 2.`
  3. **Alchemical Siege Rig** — Unit (`Construct/Vehicle`) · Cost `{5}` · `{R}{R}{R}` · `5{A}/4{H}`  
     `Volatile 3.`  
     `When this unit enters play, deal 2 damage to each enemy unit.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Electric partner to `Shrapnel N`!** Together, `Shrapnel` + `Volatile` give mono-Red threatening **E=4–5 finishers** with **ZERO `Trample`**—opponents face agonizing combat math whether they block, trade, or use hard removal! Explosively fuels **`PR` Martyrdom** (sacrificing a `Volatile` unit deals damage twice!), **`GR` Bloodrush** (forces favorable trades), and **`RY` Formation**. Note: enemy `Displace N` (Blue) or `Purge` cleanly dodges `Volatile`, preserving crisp cross-faction counterplay!
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Standard `TypedObserver<CardMoved>` (`Play → Discard` via death/sacrifice) queuing a `PendingTrigger` with `any enemy` target choice → `DealDamageAttempt`.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* High `Volatile` numbers on cheap `Blitz` units turn games into uninteractive face-burn races.
  - *Guardrail:* Cap `Volatile 1` on E=1–2, `Volatile 2` on E=3–4, and `Volatile 3` strictly on E=5+; avoid pairing `Volatile 2+` with `Decay` on cheap units.

---

### R7. `Raze N`
- **Form:** Parameterized Modal Keyword Action (`Raze N.`)
- **Exact Rules Template:**
  > `Raze N.` *(Choose one: Destroy target enemy Asset and deal N damage to its controller; or deal N damage to target enemy unit.)*
- **Dark Low Fantasy Flavor Rationale:** Scorched-iron insurgency—tossing kitbashed thermite and alchemical satchel charges into Aegis checkpoints, Parallax relay labs, or Covenant ledger vaults, showering defenders in molten slag and flying brick.
- **Illustrative Example Cards:**
  1. **Satchel Charge** — Fast Action · Cost `{2}` · `{R}`  
     `Raze 2.`
  2. **Foundry Wrecker** — Unit (`Human/Saboteur`) · Cost `{4}` · `{R}{R}` · `4{A}/3{H}`  
     `When this unit enters play, Raze 2.`
  3. **Furnace Collapse** — Action · Cost `{3}` · `{R}{R}`  
     `Raze 3.`  
     `{R}{R}{R}{R} - Deal 2 damage to the opposing player.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Directly closes Red's 0-Asset-interaction vacuum** (Red Primary Demolition in `OMEN_Color_Pie.md` Decision 1) while being **100% distinct** from Round-1 `R2 Sabotage` (zero Shield-stripping; respects Aegis Shields in combat!). Always main-deckable in Draft because the unit-burn mode is a clean removal spell when opponents play zero Assets. Combos directly with **`Shrapnel N`** (clear blockers or demolish defensive Assets while pushing face damage!), **`BR` Overclock**, and **`GR` Bloodrush**.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Standard two-mode target choice (`MoveCardAttempt` Play → Discard on enemy Asset + `DealDamageAttempt` to its controller, OR `DealDamageAttempt` to target enemy unit).
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Too-efficient `Raze 3` at E=2 would outclass dedicated burn spells (`Explosive Shot`) AND punish Assets too hard.
  - *Guardrail:* Price `Fast Action` `Raze 2` at E=2 (`{R}`)—strictly narrower than face-targeting burn (`Explosive Shot`) unless an enemy Asset is in play—and price `Raze 3` at E=3 (`{R}{R}`) slow speed.

---

### R8. `Ignite`
- **Form:** Keyword Action (`Ignite.`)
- **Exact Rules Template:**
  > `Ignite.` *(Purge the top card of your deck. Until end of turn, you may play it. If it is a Tome and you have not studied a Tome this turn, you may study it this turn. Cards not played or studied remain purged.)*
- **Dark Low Fantasy Flavor Rationale:** Ash Front's desperate, burn-the-bridges street doctrine (*Cinder Row* workshops)—striking a match to whatever munitions are on hand right now, with zero regard for tomorrow's reserves.
- **Illustrative Example Cards:**
  1. **Cinder Scavenger** — Unit (`Human/Insurgent`) · Cost `{2}` · `{R}` · `2{A}/2{H}`  
     `When this unit enters play, Ignite.`
  2. **Reckless Ignition** — Fast Action · Cost `{2}` · `{R}{R}`  
     `Ignite, then Ignite.`
  3. **Spark-Line Raider** — Unit (`Human/Skirmisher`) · Cost `{3}` · `{R}{R}` · `3{A}/2{H}`  
     `Shrapnel 1.`  
     `Whenever this unit deals combat damage to the opposing player, Ignite.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Solves Red's card-flow identity 100% on-pie** (Decision 4 in `OMEN_Color_Pie.md`: impulse play instead of cheap raw draw!) and creates an iconic mechanical mirror with Parallax's approved **`Extrapolate`** (Blue preserves the top card and discounts it `{1}`; Red purges it and forces immediate action or permanent loss!). Supercharges **`BR` Overclock** (Blue `Forecast` sets up Red `Ignite`!) and fuels low-curve `Shrapnel N` / `Blitz` decks without breaking Red's late-game resource-exhaustion weakness.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Medium.** Reuses the exact same temporary-play-permission infrastructure needed for approved **`Extrapolate`** (`StagedMatchTransaction` / `Game` play-legality check for a marked card in the `Purged` zone expiring at end of turn, plus optional Study permission if the purged card is a Tome).
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Purging a 5-cost card on Turn 2 feels bad if players misuse `Ignite` early, OR chaining cheap `Ignite` spells mimics Blue card advantage.
  - *Guardrail:* Allow Tome studying so early `Ignite` doesn't whiff on Knowledge drops; keep double-`Ignite` at E=2–3 (`{R}{R}`) so Red must hold open Essence to actually cast both hits.

---

### R9. `Surge {N}`
- **Form:** Parameterized Alternate-Cost Play Keyword (`Surge {N}`)
- **Exact Rules Template:**
  > `Surge {N}` *(You may play this unit for `{N}` instead of its Essence cost. If you do, it gains `Blitz` and `Decay`. You must still meet its Knowledge requirements.)*
- **Dark Low Fantasy Flavor Rationale:** Overclocking kitbashed alchemical engines and launching one-way *Cinder Row* breach charges—blazing through enemy checkpoints in a single scorching burst before the rig melts down to slag.
- **Illustrative Example Cards:**
  1. **Molten Ram-Rig** — Unit (`Construct/Vehicle`) · Cost `{5}` · `{R}{R}` · `5{A}/4{H}`  
     `Shrapnel 2. Surge {3}.`
  2. **Soot-Veil Striker** — Unit (`Human/Insurgent`) · Cost `{4}` · `{R}{R}` · `4{A}/3{H}`  
     `FirstStrike. Surge {2}.`
  3. **Detonation Vanguard** — Unit (`Human/Saboteur`) · Cost `{3}` · `{R}` · `3{A}/2{H}`  
     `Surge {2}.`  
     `When this unit enters play, deal 1 damage to any enemy.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Directly solves mono-Red's E=4–5 Unit famine** while **supercharging approved `Shrapnel N`**! A 5-cost `Shrapnel 2` finisher can anchor your midgame OR `Surge {3}` out of nowhere as a `Blitz` + `Decay` shock-threat—**ZERO `Trample` required**! Directly triggers **`base.SingularityProtocol`** (`BR`—played below printed cost!), feeds **`PR` Martyrdom** (sacrifice the `Decay` unit before end of turn!), and pairs with **`GR` Bloodrush** (cheap attack enabler on Turn 2–3!).
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low–Medium.** Single optional alternate-cost flag (`useSurge`) during play acceptance (pay `{N}` instead of `essenceCost`, verify Knowledge requirements, attach `Blitz` and `Decay` on entry). Zero new zones, counters, or prompts.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Too-cheap `Surge` costs (`Surge {1}` for 4 damage) turn Units into strictly better burn spells.
  - *Guardrail:* Price `Surge {N}` at `essenceCost - 1` or `essenceCost - 2` (minimum `Surge {2}` for 3+ Attack units), gate heavy hitters behind `{R}{R}` Knowledge, and remember blockers cleanly trade with `Surge` units (unlike face-burn spells).

---

### R10. `Barrage`
- **Form:** Ability Word (`Barrage — If a non-combat source you control dealt damage this turn, [effect].`)
- **Exact Rules Template:**
  > `Barrage — If a non-combat source you control dealt damage this turn, [effect].`
- **Dark Low Fantasy Flavor Rationale:** Coordinated *Cinder Row* fire-support doctrine—once an alchemical flare, shrapnel blast, or mortar round cracks the smoke, street cells pour through the breach in the chaos.
- **Illustrative Example Cards:**
  1. **Breach Spotter** — Unit (`Human/Skirmisher`) · Cost `{2}` · `{R}` · `2{A}/2{H}`  
     `Barrage — When this unit enters play, it gains Blitz and +1{A}/+0{H} until end of turn.`
  2. **Follow-Up Salvo** — Fast Action · Cost `{2}` · `{R}{R}`  
     `Deal 2 damage to any enemy.`  
     `Barrage — Deal 3 damage instead.`
  3. **Soot-Iron Enforcer** — Unit (`Human/Insurgent`) · Cost `{4}` · `{R}{R}` · `4{A}/4{H}`  
     `Shrapnel 1.`  
     `Barrage — This unit has FirstStrike and +1{A}/+0{H}.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Built-in synergy with approved `Shrapnel N`!** Because `Shrapnel N` deals non-combat damage when a unit becomes blocked, blocking an Ash attacker immediately turns on `Barrage` for Fast combat tricks AND post-combat plays! Unlike Round-1 `R5 Flashpoint` (which only triggered on player damage and felt "win-more"), `Barrage` triggers even when your burn spells clear an **enemy unit**, making it great when behind! Bridges `BR` Overclock, `PR` Martyrdom, and `RY` Formation.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Single per-turn boolean `dealtNonCombatDamageThisTurn` on `Player` state updated by `TypedObserver<DamageDealt>` whenever `!fact.isCombatDamage()` and actual Health damage `> 0`. Zero new prompts.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* `base.Prick` (E=0 Colorless Fast burn) enables `Barrage` for free.
  - *Guardrail:* Reinforces `OMEN_Color_Pie.md` Decision 6 (`base.Prick` rework); keep `Barrage` payoffs fair (`+1` damage, temporary `Blitz`, `+1{A}/+0{H}`) and ensure base stats are playable without `Barrage`.

---

### Ash Front (Red) Round-2 Comparison Matrix (1 Open Slot, Pairing with `Shrapnel N`)

| Candidate | Form | Synergy w/ `Shrapnel N` | Design Space | Draft Appeal | Constructed Appeal | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **R6. `Volatile N`** | Param. Triggered Keyword | Very High | High | Very High | High | Medium–High | Low |
| **R7. `Raze N`** | Param. Modal Keyword Action | High | Medium–High | Very High | Very High | High | Low |
| **R8. `Ignite`** | Keyword Action | High | High | High | Very High | High (mirrors `Extrapolate`) | Medium |
| **R9. `Surge {N}`** | Param. Alt-Cost Keyword | Very High | Very High | Very High | Very High | Very High (Decay-native) | Low–Medium |
| **R10. `Barrage`** | Ability Word | Very High | High | High | High | Medium–High | Low |

**Recommended Top Pick (Ash Front — 1 Open Slot):**
- **`R9. Surge {N}` (Top Pick):** Directly solves mono-Red's E=4–5 Unit famine, pairs explosively with **`Shrapnel N`** without touching `Trample`, gives Red rich tactical choices every turn, and builds natively on OMEN's `Blitz` + `Decay` keywords with **Low–Medium** engine complexity. *(Close Runner-up: `R7. Raze N` if prioritizing Red's Primary Asset demolition in the same expansion wave, or `R8. Ignite` to lock in Red's on-pie impulse card flow alongside Blue's `Extrapolate`.)*

---

## 5. Aegis Directorate (Yellow — `{Y}`) — 1 Open Slot (Complementing Approved `Lockdown N`)

**Approved Round-1 Pick:** **`Lockdown N`** *(Put N lockdown counters on target enemy Asset; while locked down, its abilities are disabled and it cannot transform; remove 1 counter at the start of its controller's turn.)*  
**Faction Profile & Gaps Targeted:** Primary in `Shield` (sole Primary), `Mobilize N`, `Command N`, `Defender`, `Retaliate`, `Suppress`, `Lockdown N`, and Fast defensive combat tricks; Secondary in `Evasive`, `Reach`, `Sentry` tokens, small-unit tutoring, defensive/Shield-gated draw (`S*`), and opponent graveyard containment (`S*`). Needs **zero** overlap with Round-1 `Y1 Overwatch N`, `Y3 Reallocate N`, `Y4 Cordon N`, or `Y5 Requisition N`, **ZERO Yellow `Vigilance`**, **ZERO Yellow `Cancel`**, and strict **private security/containment consortium** framing (never a regime).

---

### Y6. `Quarantine N`
- **Form:** Parameterized Keyword Action (`Quarantine N.`)
- **Exact Rules Template:**
  > `Quarantine N.` *(Purge up to N cards from any discard pile(s). If a unit card was purged this way, give target allied unit `1{S}` until end of turn.)*
- **Dark Low Fantasy Flavor Rationale:** Aegis *Containment Command* hazmat and occult-sealing squads—locking anomalous remains and biohazard debris inside lead-lined amber canisters before Covenant necromancers or Strain scavengers can harvest them.
- **Illustrative Example Cards:**
  1. **Containment Sanitizer** — Unit (`Human/Specialist`) · Cost `{2}` · `{Y}` · `1{A}/3{H}/1{S}`  
     `When this unit enters play, Quarantine 2.`
  2. **Biohazard Seal** — Fast Action · Cost `{1}` · `{Y}`  
     `Quarantine 3.`  
     `{Y}{Y}{Y} - Mobilize 1.`
  3. **Sterilization Pylon** — Asset · Cost `{3}` · `{Y}{Y}`  
     `When this Asset enters play, Lockdown target enemy Asset 2.`  
     `{1}, {Use}: Quarantine 2.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Directly closes OMEN's 0-opponent-graveyard-hate vacuum** (Decision 7 in `OMEN_Color_Pie.md` — Yellow Secondary containment!) while staying 100% distinct from Round-1 `P4 Inter N` (grants Aegis temporary `{S}` instead of Purple player healing). Pairs cleanly with **`Lockdown N`** under a unified *Containment Command* doctrine, answers Covenant recursion (`Revenant`) and `GP` Assimilate, and triggers **`GY` Fortify** / **`BY` Protocol** Shield synergies!
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Uses discard-pile multi-target selection → `MoveCardAttempt` to Purged + temporary `1{S}` grant if any purged card has type `Unit`.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Cheap repeatable `Quarantine` completely locks graveyard decks out of the game.
  - *Guardrail:* Cap repeatable Asset activations at `{1}, {Use}: Quarantine 2` on E=3+ Assets, and keep the Shield bonus strictly temporary (`1{S} until end of turn`) and flat (not per-card-purged) so it's fair in Draft and Constructed.

---

### Y7. `Phalanx`
- **Form:** Ability Word (`Phalanx — If you control two or more units with {S}, [effect].`)
- **Exact Rules Template:**
  > `Phalanx — If you control two or more units with {S}, [effect].`
- **Dark Low Fantasy Flavor Rationale:** Interlocking hexagonal polycarbonate shields and synchronized amber ward-emitters across a *Bastion Nine* perimeter line—when two or more barrier grids overlap, consortium security doctrine locks into peak efficiency.
- **Illustrative Example Cards:**
  1. **Perimeter Enforcer** — Unit (`Human/Officer`) · Cost `{2}` · `{Y}` · `2{A}/2{H}/1{S}`  
     `Phalanx — This unit has +1{A}/+0{H} and Retaliate.`
  2. **Sector Lock** — Fast Action · Cost `{2}` · `{Y}{Y}`  
     `Give target allied unit 2{S} until end of turn.`  
     `Phalanx — Suppress target enemy unit.`
  3. **Bastion Operations Officer** — Unit (`Human/Commander`) · Cost `{4}` · `{Y}{Y}` · `2{A}/4{H}/2{S}`  
     `Phalanx — At the end of your turn, draw a card.`
- **Cross-Faction & Hybrid Synergy Hooks:** Distinct from `Command N` (which counts *ready* units) and `GY Fortify` (which triggers on *losing* Shield)—**`Phalanx`** rewards **maintaining active current `{S}` (`currentShield > 0`)** across your squad! Creates thrilling interactive counterplay: Red burn and `Shrapnel`/ping damage can strip one unit's Shield to turn *off* `Phalanx` before combat, while Aegis can fire Fast temporary-Shield tricks (`BY` Protocol, `RY` Formation) to turn `Phalanx` back *on*! Gives Yellow strictly **Shield-gated conditional card draw** (Decision 4 in `OMEN_Color_Pie.md`) with **ZERO `Vigilance` or `Cancel`**.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Pure read-only predicate on `RulesView` (`count(allied units with currentShield > 0) >= 2`). Zero new markers or events.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Replenishing permanent Shields on cheap 1–2 cost units makes `Phalanx` permanently active from Turn 2 onward.
  - *Guardrail:* Check **current** `{S} > 0` (not printed Shield, so stripping a Shield genuinely disables `Phalanx` for the turn!), and reserve repeatable `Phalanx` draw for E=4+ units (`Command`-tier investment).

---

### Y8. `Escort N`
- **Form:** Parameterized Triggered Combat Keyword (`Escort N`)
- **Exact Rules Template:**
  > `Escort N` *(Whenever this unit attacks or blocks alongside another allied unit, give another target allied unit `N{S}` until end of turn.)*
- **Dark Low Fantasy Flavor Rationale:** Disciplined *Civic Protection Bureau* detail formations—armoured consortium escorts projecting directional hexagonal amber wards onto flanking teammates as they advance or hold a checkpoint under fire.
- **Illustrative Example Cards:**
  1. **Detail Vanguard** — Unit (`Human/Officer`) · Cost `{2}` · `{Y}` · `2{A}/2{H}/1{S}`  
     `Escort 1.`
  2. **Armoured Escort Drone** — Unit (`Construct/Drone`) · Cost `{3}` · `{Y}{Y}` · `2{A}/3{H}/1{S}` · `Evasive`  
     `Escort 2.`
  3. **Bastion Shield-Captain** — Unit (`Human/Commander`) · Cost `{4}` · `{Y}{Y}` · `3{A}/4{H}/2{S}`  
     `Escort 2.`  
     `When this unit enters play, Mobilize 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** Transforms Aegis `Shield` from a passive defensive wall into **active two-way combat choreography**—completely distinct from Round-1 `Y3 Reallocate N` (which drained Shield from one ally to move it) and broader than `RY Formation` (which is attack-only). **Electric synergy with `Mobilize N`:** attack with an `Escort` unit to shield a partner, `Mobilize` to ready it, then block on the opponent's turn to project `Escort` again—**100% without `Vigilance`!** Supercharges `Retaliate`, `Command`, `Phalanx`, `GY` Fortify, `RY` Formation, and `PY` Memorial!
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low–Medium.** Single `TypedObserver` firing on attack-declaration completion (when `attackers.size() >= 2`) and block-declaration completion (when `blockers.size() >= 2`), creating a `PendingTrigger` to grant temporary `N{S}` to another allied unit before combat damage resolves.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Two `Escort 2` units blocking together could generate `4{S}` of free temporary Shield every turn, stalling aggro indefinitely.
  - *Guardrail:* Keep `Escort 1` on E=1–2 units and `Escort 2` on E=3–4+ units; require **at least two allied units** participating in the attack/block (so a lone unit never triggers `Escort`), giving opponents clean counterplay via removal (`Condemn`, `Raze`, `Displace`).

---

### Y9. `Countermeasure`
- **Form:** Reactive Ability Word (`Countermeasure — The first time each turn the enemy player plays an Action, [effect].`)
- **Exact Rules Template:**
  > `Countermeasure — The first time each turn the enemy player plays an Action, [effect].`
- **Dark Low Fantasy Flavor Rationale:** Automated *Systems Directorate* security architecture—motion-triggered amber blast shutters, rapid-response Sentry bays, and hardwired containment protocols that fire automatically the instant hostile ordnance or occult spells breach a guarded zone.
- **Illustrative Example Cards:**
  1. **Automated Ward-Pylon** — Asset · Cost `{2}` · `{Y}`  
     `Countermeasure — Give target allied unit 1{S} until end of turn.`
  2. **Rapid-Response Officer** — Unit (`Human/Officer`) · Cost `{3}` · `{Y}{Y}` · `2{A}/3{H}/1{S}`  
     `Countermeasure — Mobilize 1.`
  3. **Containment Turret** — Unit (`Construct/Turret`) · Cost `{4}` · `{Y}{Y}` · `2{A}/5{H}/2{S}` · `Defender`  
     `Countermeasure — Lockdown target enemy Asset 1 or Suppress target enemy unit.`
- **Cross-Faction & Hybrid Synergy Hooks:** **100% honors the No-Yellow-`Cancel` standing ban!** Enemy Actions always resolve cleanly; Aegis simply responds with engineered defensive protocols! **Brilliant synergy with approved `Lockdown N`:** locking down an opponent's Assets forces them to lean on Actions, which immediately trips `Countermeasure`! Pairs seamlessly with **`BY` Protocol** (control lockdown), **`PY` Memorial**, and **`GY` Fortify**.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** `TypedObserver<CardPlayed>` filtered to enemy `Action` cards with a standard per-turn once-per-turn guard on the ability registration. Triggers resolve on the stack per normal enclosing-boundary timing.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Punishing every enemy Action with card draw or unit destruction would feel as oppressive as counterspells.
  - *Guardrail:* Strictly cap `Countermeasure` at **once per turn**, restrict payoffs to defensive/containment actions (`1{S}` EOT, `Mobilize 1`, `Lockdown 1`, `Suppress`, or `Sentry` creation on E=4+ cards), and never attach unconditional card draw or face burn.

---

### Y10. `Extract`
- **Form:** Keyword Action (`Extract target allied unit.`)
- **Exact Rules Template:**
  > `Extract target allied unit.` *(Return it to your hand. If it had `{S}`, draw a card.)*
- **Dark Low Fantasy Flavor Rationale:** Aegis rapid-extraction units pulling compromised specialists and wounded officers out of hot zones behind collapsing hexagonal amber shields—preserving consortium personnel and gear for immediate redeployment.
- **Illustrative Example Cards:**
  1. **Emergency Evac** — Fast Action · Cost `{1}` · `{Y}`  
     `Extract target allied unit.`
  2. **Evac Dropship** — Unit (`Construct/Vehicle`) · Cost `{3}` · `{Y}{Y}` · `2{A}/3{H}/1{S}` · `Evasive`  
     `When this unit enters play, you may Extract another target allied unit.`
  3. **Tactical Recall Protocol** — Fast Action · Cost `{3}` · `{Y}{Y}`  
     `Extract target allied unit. Create a Sentry.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Strictly allied-only self-bounce** (100% compliant with `OMEN_Color_Pie.md` line 51—never bounces enemy units, preserving Blue's `Displace N` exclusivity!) paired with **Shield-gated conditional draw**! Gives Aegis a surgical, skill-testing answer to its greatest weaknesses—hard **`Destroy`**, **`Condemn`**, and **`Lien N`**—while letting you re-trigger ETB **`Lockdown N`**, `Suppress`, and `Mobilize` units! Huge synergy with **`BY` Protocol** (blink/ETB value), **`PY` Memorial**, and **`GY` Fortify**.
- **Engine Complexity (`TypedObserver` / `LiveEventCoordinator`):** **Low.** Check `target.currentShield > 0` prior to departure, execute `MoveCardAttempt` (`Play → Hand` for allied unit), then submit `DrawOneAttempt` if the pre-departure Shield check was true.
- **Balance Guardrails & Play-Pattern Risks:**
  - *Risk:* Looping an ETB `Lockdown` or `Suppress` unit repeatedly with `Extract` + `Evac Dropship`.
  - *Guardrail:* `Evac Dropship` specifies *another* target allied unit (preventing self-loops), replaying the extracted unit still costs full Essence, and stripping the unit's Shield in response cleanly denies the bonus card draw!

---

### Aegis Directorate (Yellow) Round-2 Comparison Matrix (1 Open Slot, Pairing with `Lockdown N`)

| Candidate | Form | Synergy w/ `Lockdown N` | Design Space | Draft Appeal | Constructed Appeal | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **Y6. `Quarantine N`** | Param. Keyword Action | Very High (unified containment) | Medium–High | High | Very High | High | Low |
| **Y7. `Phalanx`** | Ability Word | Medium | High | High | High | Medium–High | Low |
| **Y8. `Escort N`** | Param. Triggered Keyword | Medium–High | Very High | Very High | Very High | Very High (OMEN-native) | Low–Medium |
| **Y9. `Countermeasure`** | Reactive Ability Word | Very High | High | High | Very High | High (No-Cancel fit) | Low |
| **Y10. `Extract`** | Keyword Action | High | Medium–High | High | Very High | High | Low |

**Recommended Top Pick (Aegis Directorate — 1 Open Slot):**
- **`Y8. Escort N` (Top Pick):** Standout active Shield gameplay that breaks Aegis out of passive stat-wall stalemates, creates deep combat synergy with `Mobilize`, `Retaliate`, and `Command`, and strictly honors the **No-Yellow-`Vigilance` / No-Yellow-`Cancel`** bans with **Low–Medium** engine complexity. *(Close Runner-ups: `Y9. Countermeasure` for the tightest strategic pairing with `Lockdown N`, or `Y6. Quarantine N` if prioritizing closing the 0-graveyard-hate vacuum in the same wave.)*

---

## 6. Master Recommendation Summary (Complete 10-Mechanic Roster)

Combining the **5 approved Round-1 mechanics** with the **5 recommended Round-2 picks** produces a balanced, color-pie-pure, Dark Low Fantasy **10-mechanic expansion slate (2 per faction)** with low-to-medium engine complexity across the board:

| Faction | Slot #1 (Approved / Recommended) | Slot #2 (Approved / Recommended) | Combined Faction Identity & Structural Gaps Closed |
|---|---|---|---|
| **Parallax (Blue)** | **`Extrapolate`** *(R1 Approved)* | **`Displace N`** *(R1 Approved)* | Top-of-deck discounted play (fixes `SingularityProtocol` & heavy curve) + positional Unit/Asset tuck. |
| **Primordial Strain (Green)** | **`Overgrow`** *(R2 Rec — G6)* | **`Gorge N`** *(R2 Rec — G8)* | Biological Asset reclamation + anti-`Evasive` `Reach`, paired with chimeric kill-growth (`Killer`/fight synergy). |
| **Hollow Covenant (Purple)** | **`Lien N`** *(R1 Approved)* | **`Bloodpact N`** *(R2 Rec — P6)* | Upkeep foreclosure on enemy Units/Assets paired with blood-ink Health bargains across Units, Actions, and Assets. |
| **Ash Front (Red)** | **`Shrapnel N`** *(R1 Approved)* | **`Surge {N}`** *(R2 Rec — R9)* | Anti-blocker chip damage + Blitz/Decay shock-finishers that fix mono-Red's E=4–5 Unit famine with **zero Red `Trample`**. |
| **Aegis Directorate (Yellow)** | **`Lockdown N`** *(R1 Approved)* | **`Escort N`** *(R2 Rec — Y8)* | Countdown Asset containment paired with active two-way Shield combat & `Mobilize` choreography (**zero Yellow `Vigilance`/`Cancel`**). |

**Optional Gap-Fill Swap Guide (If Prioritizing Specific Remaining Vacuums):**
- Want **Red Primary Asset Demolition** in this same wave? Swap `R9. Surge {N}` → **`R7. Raze N`** (giving all 5 factions distinct Asset interaction: Blue `Displace`, Green `Overgrow`, Purple `Lien`, Red `Raze`, Yellow `Lockdown`!).
- Want **Opponent Hand Disruption** in this same wave? Swap `P6. Bloodpact N` → **`P7. Seize N`**.
- Want **Opponent Graveyard Hate** in this same wave? Swap `Y8. Escort N` → **`Y6. Quarantine N`**.

> **Next Step (Awaiting User Approval):** Select your preferred Round-2 picks for the 5 open slots (2 for Strain/Green, 1 each for Covenant/Purple, Ash/Red, and Aegis/Yellow). Once approved, all 10 finalized faction mechanics can be codified in `Guides/OMEN_Rules_Reference.md` and `Guides/OMEN_Card_Text_Conventions.md` under a dedicated implementation goal.
