# OMEN — Unified Implementation Guide

Current baseline: 257 card records and 26 Transform pairs. The [card database](../omen_cards.json) and [rules reference](../OMEN_Rules_Reference.md) govern current definitions and rules. Historical patch counts are context only. Later approved clarifications override earlier conflicting instructions. No runtime changes authorized.

## Implementation sections

- [Omen — Action and Fast supertype migration](#omen--action-and-fast-supertype-migration)
- [Omen — Insight and Forecast implementation guide](#omen--insight-and-forecast-implementation-guide)
- [Omen — Debt implementation guide](#omen--debt-implementation-guide)
- [Omen — Creation and flexible-knowledge Tome implementation guide](#omen--creation-and-flexible-knowledge-tome-implementation-guide)
- [Omen — Transform and Graft retirement implementation guide](#omen--transform-and-graft-retirement-implementation-guide)
- [Omen — Asset Transform implementation](#omen--asset-transform-implementation)
- [Omen — Shield replenishment timing](#omen--shield-replenishment-timing)
- [Omen — Aegis expansion implementation](#omen--aegis-expansion-implementation)
- [Omen — Aegis Vigilance and Cancel removal](#omen--aegis-vigilance-and-cancel-removal)
- [Omen — Ash Trample removal](#omen--ash-trample-removal)
- [Omen — Blue & Green Removal Spells: Implementation Specification](#omen--blue--green-removal-spells-implementation-specification)
- [Omen — Multicolor Card Implementation Guide](#omen--multicolor-card-implementation-guide)
- [Omen — Approved mechanical review corrections](#omen--approved-mechanical-review-corrections)
- [Omen — Frequency restriction review implementation](#omen--frequency-restriction-review-implementation)
- [Omen — Approved balance patch implementation](#omen--approved-balance-patch-implementation)
- [Omen — Card display-name migration](#omen--card-display-name-migration)
- [Omen — Approved mechanical coherence implementation](#omen--approved-mechanical-coherence-implementation)
- [Omen — Text normalization implementation](#omen--text-normalization-implementation)
- [Omen — Build-around engine card implementation](#omen--build-around-engine-card-implementation)
- [Omen — Alternate victory condition implementation](#omen--alternate-victory-condition-implementation)

## Omen — Action and Fast supertype migration



### Scope and intended rules
Rename Spell to Action. Remove Cantrip and Ritual subtypes. Fast is a supertype independent of card type. An Action is slow unless Fast; Fast Action retains former Cantrip timing and does not inherently draw. Fast Unit retains fast timing but normal deployment restrictions; Blitz is independent. Assets and Tomes retain existing behavior unless explicitly Fast and supported by their capabilities. No balance changes.

### Design data
The database now has a supertypes array on every record. Former Cantrips are Fast Actions, former Rituals are Actions, and Shock Raiders has Fast in supertypes instead of its standalone text declaration. All IDs, costs, knowledge, stats, other subtypes, keywords and effects are preserved. Baseline: 181 cards, 70 Actions, 31 Fast Actions, 39 ordinary Actions, one Fast Unit. Render Fast before Action or Unit. Example: `{"types":["Action"],"supertypes":["Fast"],"subtypes":[]}`.

### Coding agent implementation
1. Inspect Card.java (CardType, CardSubtype, constructors, queries and serialization), Playable.java (setFast/setSlow and eligibility), ClientActions.java, card type classes, concrete cards, protocol schemas, client rendering, filters, deck import/export, persistence and tests. Search source references to Spell, Cantrip, Ritual, Fast and speed helpers. Do not blindly rename generic spell-damage terminology or unrelated identifiers.
2. Introduce CardSupertype enum with Fast and a structured collection and query API. Make speed checks use the supertype as the single authoritative source; migrate setFast/setSlow callers or adapt them to update that collection. Preserve timing and initiative including fast units. Avoid independent flags drifting out of sync. Fast is not Blitz.
3. Rename CardType.Spell to Action and remove CardSubtype.Cantrip/Ritual. Migrate constructors and predicates, preserving stack resolution, discard destination, targeting, costs, additional costs, free plays and cancellation. No automatic draw. Preserve internal class names if needed for compatibility; otherwise update references atomically.
4. Migrate serialization and protocol consumers. Use a fresh wire tag for supertype if needed; do not reuse retired tags or enum numbers. Legacy import mapping: Spell/Cantrip -> Fast Action; Spell/Ritual -> Action. Preserve stable IDs and old saved decks. Decide older-client compatibility explicitly. Ensure generated protocol code and clients agree.
5. Render Fast Action, Action, Fast Unit — species job, etc. Do not repeat Fast in rules text. Update filters/tooltips and preserve ordinary subtypes and keywords. Migrate effects referring to old types without changing intent.
6. Current design rules and templating are updated. Historical guides may retain old terminology only with explicit migration notes. No implementation code changes are authorized by this design commit.

### Acceptance tests
- All 181 records preserved; 70 Actions, 31 Fast Actions, 39 slow Actions, one Fast Unit; no Spell type or Cantrip/Ritual subtype; valid supertypes arrays.
- Former Cantrip legal in same response windows; former Ritual rejected in those windows; both obey initiative, targets, essence and knowledge. Fast does not grant draw or Blitz.
- Shock Raiders retains Fast and Blitz; Fast alone does not bypass deployment. Units/assets remain persistent; Actions resolve to discard. Test cancel, copy, free play, additional costs and Debt/Forecast/Insight interactions.
- Legacy deck imports and serialization round trips preserve identity and speed; client display and filters agree with legality. Run regression tests after separate implementation authorization.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Shock Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```


---

## Omen — Insight and Forecast implementation guide



> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](#implementation-sections).

### Scope

Migrate Research to Insight and Forecast. This document is a specification only; no implementation code is changed by this commit. Obtain separate authorization before implementing or publishing code. Preserve ordinary studying, Tomes, knowledge, essence, and unrelated cards. Stable ID base.ResearchLaboratory remains for Predictive Research Lab.

#### Insight N — Parallax (Blue)

Numbered keyword. Reduce the essence cost by one for each Blue knowledge above the printed Blue requirement, capped at N and floored at zero. Knowledge is not spent. Use the playing player's knowledge at announcement; lock payment on acceptance. Preserve other play gates and additional costs.

#### Forecast N — Parallax (Blue) and Covenant (Purple)

Numbered keyword. Privately inspect up to N cards from the top of your deck. Put any number on the bottom and the rest on top in any order. Printed Forecast resolves once on successful card resolution before ordinary effects; conditional and activated Forecast occurs at its instruction. No implicit draw, discard, shuffle or knowledge gain. Empty decks require no action. Cancelled cards do not Forecast. Direct creation in Play does not trigger printed Forecast.

Research is retired from intended gameplay; legacy server paths remain until the coding agent implements the migration.

### Server migration

Inspect Card.Keyword, Studiable, Playable, ClientActions, card constructors, protocol/client consumers, saved decks and tests. Remove Research counters, study branch, play gate, same-turn exception and obsolete effects. Do not remove unrelated names/subtypes. Register Insight and Forecast as numbered. Use a single effective-cost calculation for legality, payment and display; never mutate printed cost. Test temporary essence, free play, other modifiers and knowledge changes after announcement. Forecast must use private selection and validate a complete partition of inspected IDs, preserve uninspected order, suspend/resume resolution exactly once, and never expose card identities to opponents. Verify deck ordering and no draw events. Snapshot knowledge before resolution; no automatic Forecast on direct creation. Flag missing APIs and unresolved interactions rather than silently changing rules.

### Card specifications

#### Experimental Drone

ID: `base.ExperimentalDrone`; cost: 2; knowledge: {"BLUE":1}; stats: {"attack":1,"health":2,"shield":0}; keywords: {"Forecast":1}.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

#### Experimental Breakthrough

ID: `base.ExperimentalBreakthrough`; cost: 3; knowledge: {"BLUE":2}; stats: null; keywords: {"Forecast":2}.

```text
Gain {B}. Draw a card.
{B}{B}{B}{B}{B} - Draw an additional card.
```

#### Reality Architect

ID: `base.RealityArchitect`; cost: 4; knowledge: {"BLUE":2}; stats: {"attack":3,"health":4,"shield":0}; keywords: {"Insight":2}.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

#### Parallax Entity

ID: `base.ParallaxEntity`; cost: 7; knowledge: {"BLUE":4}; stats: {"attack":6,"health":6,"shield":0}; keywords: {"Evasive":1,"Insight":3}.

```text
When this unit enters play, draw a card for each {B}{B} you have, up to 3 cards.
```

#### Absolute Understanding

ID: `base.AbsoluteUnderstanding`; cost: 7; knowledge: {"BLUE":4}; stats: null; keywords: {"Insight":3,"Forecast":2}.

```text
Gain {B}. Draw 3 cards.
6{B} - Draw an additional card.
```

#### Predictive Research Lab

ID: `base.ResearchLaboratory`; cost: 2; knowledge: {"BLUE":2}; stats: null; keywords: {}.

```text
The first time each turn you gain {B}, gain {1} this turn.
{1}, {Use}: Forecast 1.
```

#### Quantum Reactor

ID: `base.QuantumReactor`; cost: 4; knowledge: {"BLUE":4}; stats: null; keywords: {}.

```text
At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.
The first time each turn you play a card with Insight, draw a card.
```

#### Blood Price

ID: `base.BloodPrice`; cost: 2; knowledge: {"PURPLE":1}; stats: null; keywords: {}.

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

#### Grave Retrieval

ID: `base.GraveRetrieval`; cost: 2; knowledge: {"PURPLE":1}; stats: null; keywords: {"Forecast":1}.

```text
Return target unit card from your discard pile to your hand. Lose 2{H}.
{P}{P}{P} - Return up to two unit cards instead.
```

#### Soul Archivist

ID: `base.SoulArchivist`; cost: 4; knowledge: {"PURPLE":2}; stats: {"attack":2,"health":4,"shield":0}; keywords: {}.

```text
The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {2} or less from your discard pile to your hand.
Transform: You return three unit cards from your discard pile to your hand while this unit is in play. Transform into Keeper of the Dead.
```

#### Rite of Revelation

ID: `base.GreaterSacrifice`; cost: 3; knowledge: {"PURPLE":2}; stats: null; keywords: {"Forecast":2}.

```text
Additional Cost — Sacrifice an allied unit.
Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.
{P}{P}{P}{P} - Gain 2{H} for each card drawn this way.
```

#### Deathless Spawn

ID: `base.EternalSpawn`; cost: 2; knowledge: {"PURPLE":2}; stats: {"attack":2,"health":2,"shield":0}; keywords: {"Decay":1}.

```text
When this unit dies, Forecast 1. Create a copy of it in your hand.
```

### Card-specific timing and tests

Experimental Drone: Forecast before entry draw; attack reduced to 1. Experimental Breakthrough and Absolute Understanding: Forecast before draw; threshold from pre-resolution snapshot. Reality Architect: conditional Forecast using pre-resolution snapshot. Parallax Entity: draw min(3, floor(Blue knowledge/2)). Predictive Research Lab: pay use and one essence; Forecast once. Quantum Reactor: first Insight play each turn, not resolution; preserve start-turn essence. Blood Price: Forecast before its extra draw, not the normal turn draw; lose health based on drawn card cost, Tomes/no-cost cards cause zero Health loss. Grave Retrieval: Forecast before recursion, health loss once. Soul Archivist: Forecast and optional recursion share one death trigger and cap. Rite of Revelation: pay sacrifice before Forecast, snapshot printed cost, then draw and heal based on actual cards drawn. Deathless Spawn: Forecast before creating copy in hand; no extra death trigger. Test empty/short decks, all top/bottom partitions, cancellation, private visibility, cost floor, knowledge gates, threshold crossings, turn reset, sacrifice, recursion, and no Research gameplay dependencies in design data. Run existing regression suite after authorized implementation.


### Approved design clarifications applicable to this guide

#### Damage, shields and statistics
- Damage triggers require actual Health damage; fully shield-absorbed damage does not qualify. Shield conditions mean positive current Shield. Temporary shields increase current Shield only and expire at end of turn; unspecified duration remains permanent.
- Effective Attack is floored at zero. Evolutionary Crucible compares current Attack with printed Attack, including temporary bonuses. Singularity Manifestation continuously recalculates its knowledge-dependent bonus and Trample.

#### Removal and targeting
- Cognitive Suppression clears on leaving Play. Savage Pounce and Precision Detonation reward only kills caused by their own damage. Natural Selection grants its upgraded bonus only if destruction succeeds. Apex Predation may select zero enemy units and heal its allied target.
- Units with targeted entry abilities may be played without legal entry targets; skip the targeted effect. Mandatory triggers without legal targets are skipped. Purge is not death. For partially invalid targets resolve remaining legal targets and independent effects.

#### Insight, Forecast and knowledge
- Lock Insight cost when play is accepted and paid. Snapshot knowledge before the card begins resolving; use that snapshot for its conditional upgrades, including entry effects of that play. Continuous knowledge effects remain continuously recalculated. Synaptic Symbiote counts its own entry knowledge gain.
- Printed Forecast requires successful play resolution, not direct creation. Blood Price loses zero Health for a costless Tome. Failed deck searches continue independent effects and shuffle if instructed.

#### Debt
- Incur printed Debt on successful resolution, before Forecast and ordinary effects. Cancelled or fully target-invalidated cards incur no Debt. Direct creation incurs no Debt; free play still incurs Debt. Any available essence, including temporary essence, may repay.
- Turn start: refresh essence, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

#### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


### Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](#implementation-sections).

#### Synaptic Symbiote

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Experimental Drone

ID: `base.ExperimentalDrone`. Cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Forecast":1,"Transform":1}`.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

#### Reality Architect

ID: `base.RealityArchitect`. Cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":3,"health":4,"shield":0}`; keywords: `{"Insight":1,"Transform":1}`.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

#### Parallax Entity

ID: `base.ParallaxEntity`. Cost: 7; knowledge: `{"BLUE":4}`; stats: `{"attack":6,"health":6,"shield":0}`; keywords: `{"Evasive":1,"Insight":2}`.

```text
When this unit enters play, draw a card for each {B}{B} you have, up to 3 cards.
```

#### Quantum Reactor

ID: `base.QuantumReactor`. Cost: 5; knowledge: `{"BLUE":4}`; stats: `null`; keywords: `{}`.

```text
At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.
The first time each turn you play a card with Insight, draw a card.
```

#### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

#### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


#### Quantum Reactor — latest approved balance adjustment

Cost 5; gain temporary essence equal to min(2, floor(Blue knowledge / 3)) at the start of your turn. Preserve the existing once-per-turn Insight draw ability. This supersedes earlier resource-generation specifications.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

#### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```


---

## Omen — Debt implementation guide



> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](#implementation-sections).

### Scope
Companion to Omen_Insight_Forecast_Implementation.md. Debt is primary in Covenant and secondary in Ash. Eleven designs below are now included in the card database (181 total). No implementation changes are authorized.

### Rules and representation
Debt {N}: pay N essence at the beginning of your next own turn, after resource refresh and before beginning-of-turn triggers or discretionary actions. Failure to pay the full total loses the game. Multiple obligations sum; debt belongs to the player and survives source removal. No forgiveness, transfer or postponement. Debt does not grant essence or knowledge. Printed Debt is a numbered keyword; conditional Debt remains in text. Approved: incur printed Debt once on successful resolution before ordinary effects; cancelled cards incur none. Direct creation in Play does not incur printed Debt. Free plays still incur Debt. Emit one incurrence event with player, amount and due turn; repayment is not incurrence.

### Pricing
Immediate printed cost + Debt = estimated equivalent non-Debt cost + 1. For essence-generating cards also require cost + Debt > essence gained, and gain > immediate cost. These are design checks, not runtime restrictions. Benchmarks are estimates. Warn about unaffordable debt rather than prohibiting it. Repayment precedes regular study.

### Server integration
Inspect Card.Keyword, Playable, Player, Turns, Actions, Events, Event, ClientActions, protocol/client state and existing card classes. Add numbered Debt without reusing retired Research wire identifiers. Store obligations by player and next own turn identifier, not source UUID. Evaluate Aegis Asset Transform, refresh essence and permanent Shield, then check total due; after successful repayment draw (none on first turn, one thereafter). If insufficient, invoke existing game-end path and stop turn processing; otherwise spend through standard essence payment (temporary essence first if available), clear obligations exactly once, then draw as specified and process beginning-of-turn events. No partial payment. Preserve later obligations for the next own turn. Expose pending amount and due turn; show immediate cost separately. Ensure copies, cancellation, re-entry, control changes and reconnect cannot duplicate or erase obligations. Approved ordering: Debt first, then Forecast, then ordinary effects. Pact Keeper's ordinary payoff observes incurrence without a frequency cap; its Transform condition separately observes successful repayment.

### Card specifications
Proposed stable IDs; units have species/job subtypes and printed shield 0; spells have null printedStats. No rarity. Printed keywords excluded from text. The 11 records are now integrated; preserve the existing 170 records and stable IDs.

#### Infernal Contract

ID: `base.InfernalContract`; type: Action; cost: {1}; knowledge: {P}; stats: null; keywords: `{"Debt":3,"Forecast":1}`.

```text
Draw 2 cards.
```

Incur Debt and Forecast before drawing.
Normal cost benchmark: 3; combined cost: 4.

#### Soul Broker

ID: `base.SoulBroker`; type: Unit — Human Occultist; cost: {2}; knowledge: {P}; stats: 3/3; keywords: `{"Debt":3}`.

```text
When this unit enters play, draw a card and lose 2{H}.
```

Entry draws then loses health; direct creation follows general rules.
Normal cost benchmark: 4; combined cost: 5.

#### Death Warrant

ID: `base.DeathWarrant`; type: Fast Action; cost: {1}; knowledge: {P}{P}; stats: null; keywords: `{"Debt":4}`.

```text
Destroy target enemy unit.
```

Validate enemy target; fully invalidated resolution incurs no Debt.
Normal cost benchmark: 4; combined cost: 5.

#### Forbidden Resurrection

ID: `base.ForbiddenResurrection`; type: Action; cost: {3}; knowledge: {P}{P}; stats: null; keywords: `{"Debt":3}`.

```text
Return target unit card with cost {5} or less from your discard pile to play.
{P}{P}{P}{P} - Return a unit card with cost {7} or less instead.
```

Upgrade replaces cost cap; select legal discard target and use zone lifecycle; revival is not play.
Normal cost benchmark: 5; combined cost: 6.

#### Pact Keeper

ID: `base.PactKeeper`; type: Unit — Demon Occultist; cost: {3}; knowledge: {P}{P}; stats: 2/4; keywords: `{}`.

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```

One trigger per turn per source; Forecast then heal controller.

#### Creditor of Souls

ID: `base.CreditorofSouls`; type: Unit — Demon Collector; cost: {4}; knowledge: {P}{P}{P}; stats: 6/6; keywords: `{"Debt":4,"Drain":1,"Trample":1}`.

```text
When this unit enters play, your opponent loses 3{H} and you gain 3{H}.
```

Health loss is not damage; do not trigger Drain from this effect.
Normal cost benchmark: 7; combined cost: 8.

#### Emergency Reserve

ID: `base.EmergencyOverdrive`; type: Action; cost: {1}; knowledge: {R}; stats: null; keywords: `{"Debt":3}`.

```text
Gain {3} this turn.
```

Temporary essence only; net loss 1 across turns.
Normal cost benchmark: 3; combined cost: 4.

#### Reckless Mercenary

ID: `base.RecklessMercenary`; type: Unit — Human Mercenary; cost: {2}; knowledge: {R}; stats: 4/3; keywords: `{"Debt":3,"Blitz":1,"Trample":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

Printed keywords only.
Normal cost benchmark: 4; combined cost: 5.

#### All or Nothing

ID: `base.BorrowedVictory`; type: Action; cost: {3}; knowledge: {R}{R}{R}; stats: null; keywords: `{"Debt":4}`.

```text
Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.
```

Apply temporary modifiers to current allies; expire normally.
Normal cost benchmark: 6; combined cost: 7.

#### Desperate Bargain

ID: `base.LastCredit`; type: Action; cost: {2}; knowledge: {P}{R}; stats: null; keywords: `{"Debt":4}`.

```text
Gain {4} this turn. Draw a card.
```

Temporary essence only; net loss 2 across turns.
Normal cost benchmark: 5; combined cost: 6.

#### Doomsday Cultist

ID: `base.DoomsdayCultist`; type: Unit — Human Cultist; cost: {3}; knowledge: {P}{R}; stats: 3/2; keywords: `{"Blitz":1}`.

```text
When this unit dies, deal 3 damage to your opponent.
{P}{P}{R}{R} - When this unit enters play, you may incur Debt {3}. If you do, give it +2{A}/+2{H}.
```

Optional entry obligation; decline means no buff or debt; benchmark applies only to upgraded branch.
Normal cost benchmark: 5; combined cost: 6.

### Acceptance tests
- Exact, surplus and insufficient repayment; multiple debts; no partial payment; game ends before start-turn effects; first turn and opponent-turn incurrence; regular study cannot rescue due debt.
- Source death, control change, cancellation, free play, copies, direct creation, reconnect, duplicate resolution and game already ended.
- Pact Keeper cap, multiple sources, event ordering and no trigger on repayment; Forecast privacy and ordering.
- Temporary essence gain and expiry; printed costs unchanged; both pricing checks for resource spells.
- Each card's targeting, knowledge thresholds, optional choices, recursion, health loss, damage and temporary buffs; no unintended death or play events.
- Database: 181 after integration, unique IDs/names, existing 170 unchanged, canonical symbols, no rarity; run regression suite after authorized code changes.

### Resolved decisions

See approved clarifications below. Technical verification of subtype support and balance testing remains required.


### Approved design clarifications applicable to this guide

#### Damage, shields and statistics
- Damage triggers require actual Health damage; fully shield-absorbed damage does not qualify. Shield conditions mean positive current Shield. Temporary shields increase current Shield only and expire at end of turn; unspecified duration remains permanent.
- Effective Attack is floored at zero. Evolutionary Crucible compares current Attack with printed Attack, including temporary bonuses. Singularity Manifestation continuously recalculates its knowledge-dependent bonus and Trample.

#### Removal and targeting
- Cognitive Suppression clears on leaving Play. Savage Pounce and Precision Detonation reward only kills caused by their own damage. Natural Selection grants its upgraded bonus only if destruction succeeds. Apex Predation may select zero enemy units and heal its allied target.
- Units with targeted entry abilities may be played without legal entry targets; skip the targeted effect. Mandatory triggers without legal targets are skipped. Purge is not death. For partially invalid targets resolve remaining legal targets and independent effects.

#### Insight, Forecast and knowledge
- Lock Insight cost when play is accepted and paid. Snapshot knowledge before the card begins resolving; use that snapshot for its conditional upgrades, including entry effects of that play. Continuous knowledge effects remain continuously recalculated. Synaptic Symbiote counts its own entry knowledge gain.
- Printed Forecast requires successful play resolution, not direct creation. Blood Price loses zero Health for a costless Tome. Failed deck searches continue independent effects and shuffle if instructed.

#### Debt
- Incur printed Debt on successful resolution, before Forecast and ordinary effects. Cancelled or fully target-invalidated cards incur no Debt. Direct creation incurs no Debt; free play still incurs Debt. Any available essence, including temporary essence, may repay.
- Turn start: refresh essence and replenish permanent Shield, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

#### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


### Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](#implementation-sections).

#### Synaptic Symbiote

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

#### Pact Keeper

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

#### Creditor of Souls

ID: `base.CreditorofSouls`. Cost: 4; knowledge: `{"PURPLE":3}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Debt":4,"Drain":1,"Trample":1}`.

```text
When this unit enters play, your opponent loses 3{H} and you gain 3{H}.
```

#### All or Nothing

ID: `base.BorrowedVictory`. Cost: 3; knowledge: `{"RED":3}`; stats: `null`; keywords: `{"Debt":4}`.

```text
Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.
```

#### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

#### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```


### Final approved shield refresh ordering

At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Reckless Mercenary

ID: `base.RecklessMercenary`; keywords: `{"Debt":3,"Blitz":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```


### Final approved Asset Transform clarifications

Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

Turn-start order: close Aegis observation interval and evaluate its Transform; refresh essence and replenish permanent Shield; repay Debt; draw subject to first-turn exception; resolve ordinary start-of-turn abilities, including newly transformed Iron Citadel. Test partial interval exclusion, three complete nonconsecutive intervals, interrupted windows, controller changes, preserved banked progress, and same-turn Iron Citadel trigger. No change to other turn-start ordering.


---

## Omen — Creation and flexible-knowledge Tome implementation guide



### Scope
The database now includes 21 new Tomes and five generated-only Assets, preserving all 181 previous records (207 total, 36 Tomes). This is design data only; no implementation code is authorized.

### Study lifecycle
Use the existing Tome study lifecycle, not Action play. Validate controller, hand zone, initiative and available regular study; consume one allowance, purge the Tome, grant normal +1 current and maximum essence exactly once, and grant only specified knowledge. Inspect concrete Tome constructors and ClientActions: Studiable currently executes constructor-supplied additional effect before default resource/purge effect. Ensure knowledge precedes creation without double grants or duplicate study events. Coordinate with Research retirement. Validate exactly one allowed color before mutation; cancellation must not consume resources. Legacy two-knowledge Tomes remain unchanged.

### Data representation
Tomes have null cost/stats, empty knowledgeRequirements, keywords, subtypes and supertypes. Assets have cost 1, matching single-color requirement, null stats and empty keywords/subtypes/supertypes. The approved `generatedOnly: true` field marks five Assets; enforce exclusion from deck construction and ordinary imports, not runtime creation. Confirm schema support. Resolve references by stable ID, not display name. No rarities.

### Infrastructure Tomes and generated Assets

| Tome | Study text | Generated Asset ID | Asset text |
|---|---|---|---|
| Principles of Prediction | Study: Gain {B}. Create a Prediction Terminal. | base.PredictionTerminal | {1}, {Use}: Forecast 1. |
| Applied Regeneration | Study: Gain {G}. Create an Incubation Pod. | base.IncubationPod | {1}, {Use}: Heal 1{H} from target allied unit. |
| Scripture of the Departed | Study: Gain {P}. Create a Bone Altar. | base.BoneAltar | {Use}, Sacrifice an allied unit: Forecast 1. |
| Urban Warfare Manual | Study: Gain {R}. Create an Ammunition Cache. | base.AmmunitionCache | {1}, {Use}: Give target allied unit +1{A}/+0{H} until end of turn. |
| Civil Defense Protocol | Study: Gain {Y}. Create a Shield Station. | base.ShieldStation | {1}, {Use}: Give target allied unit 1{S} until end of turn. |

Create a fresh controlled instance directly in Play using normal zone lifecycle; bypass play costs and knowledge gates; no play event or printed Debt/Forecast. Entry events still occur. Register abilities once. Use normal activation timing and depletion. Bone Altar sacrifice is an activation cost. Validate targets and expiration. No free recurring draw, essence, tokens or permanent growth.

### Acquisition Tomes
Create a fresh instance in the studying player's hand, without draw/play events or automatic Debt/Forecast. Preserve all normal play restrictions on subsequent play. Do not copy modified state.

| Tome | Exact study text | Existing target ID |
|---|---|---|
| Advanced Cognitive Theory | Study: Gain {B}. Create an Experimental Breakthrough in your hand. | base.ExperimentalBreakthrough |
| Encyclopedia of Mutations | Study: Gain {G}. Create a Mutagenic Serum in your hand. | base.ExperimentalSerum |
| The Forbidden Testament | Study: Gain {P}. Create an Infernal Contract in your hand. | base.InfernalContract |
| Improvised Demolitions | Study: Gain {R}. Create an Explosive Shot in your hand. | base.ExplosiveShot |
| Protective Engineering | Study: Gain {Y}. Create a Shield Technician in your hand. | base.ShieldTechnician |
| Bioinformatics | Study: Gain {B} or {G}. Create a Directed Evolution in your hand. | base.DirectedEvolution |
| Occult Sciences | Study: Gain {B} or {P}. Create a Forbidden Autopsy in your hand. | base.ForbiddenAutopsy |
| Ballistic Theory | Study: Gain {B} or {R}. Create a Precision Detonation in your hand. | base.CombustionFormula |
| Predictive Defense | Study: Gain {B} or {Y}. Create a Defensive Calculation in your hand. | base.DefensiveCalculation |
| Necrobiology | Study: Gain {G} or {P}. Create a Recycled Biomass in your hand. | base.RecycledBiomass |
| Combat Evolution | Study: Gain {G} or {R}. Create a Frenzied Mutation in your hand. | base.FrenziedMutation |
| Biological Fortification | Study: Gain {G} or {Y}. Create a Reinforced Tissue in your hand. | base.ReinforcedTissue |
| Rites of Ruin | Study: Gain {P} or {R}. Create a Desperate Bargain in your hand. | base.LastCredit |
| Funeral Rites | Study: Gain {P} or {Y}. Create a Fallen Guardian in your hand. | base.FallenGuardian |
| Combined Arms | Study: Gain {R} or {Y}. Create a Covering Fire in your hand. | base.CoveringFire |

### Universal Compendium
Neutral Tome, ID base.UniversalCompendium. Text: Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1. Offer all five colors; grant exactly one. No created card or extra knowledge. Normal Tome study lifecycle applies.

### Acceptance tests
- 207 records, 36 Tomes, five generated-only Assets, unique IDs/names; all 15 existing creation targets resolve.
- Fixed and choice knowledge: all legal choices, invalid/multiple choices, cancellation, wrong controller/zone, no allowance; exactly one resource increment and study consumption.
- Legacy Tomes unchanged; creation is not draw or play; entry triggers work; no duplicate effects, Debt or printed Forecast on creation. Hand-created Debt cards incur Debt only on subsequent successful play.
- Activation costs, depletion, targets, temporary shield/Attack expiration, sacrifice/death events, repeated copies, generated-only deck restrictions and zone transitions.
- Forecast privacy and empty deck; hand-limit cleanup; reconnect and choice validation; no stale selections or duplicate creation.
- Compare against ordinary study and two-knowledge Tomes; test Bone Altar sacrifice loops and stacking free Assets.

### Resolved decisions

See approved clarifications below. Verify schema and concrete resource grants; choice UI/protocol implementation remains technical work.


### Approved design clarifications applicable to this guide

#### Damage, shields and statistics
- Damage triggers require actual Health damage; fully shield-absorbed damage does not qualify. Shield conditions mean positive current Shield. Temporary shields increase current Shield only and expire at end of turn; unspecified duration remains permanent.
- Effective Attack is floored at zero. Evolutionary Crucible compares current Attack with printed Attack, including temporary bonuses. Singularity Manifestation continuously recalculates its knowledge-dependent bonus and Trample.

#### Removal and targeting
- Cognitive Suppression clears on leaving Play. Savage Pounce and Precision Detonation reward only kills caused by their own damage. Natural Selection grants its upgraded bonus only if destruction succeeds. Apex Predation may select zero enemy units and heal its allied target.
- Units with targeted entry abilities may be played without legal entry targets; skip the targeted effect. Mandatory triggers without legal targets are skipped. Purge is not death. For partially invalid targets resolve remaining legal targets and independent effects.

#### Insight, Forecast and knowledge
- Lock Insight cost when play is accepted and paid. Snapshot knowledge before the card begins resolving; use that snapshot for its conditional upgrades, including entry effects of that play. Continuous knowledge effects remain continuously recalculated. Synaptic Symbiote counts its own entry knowledge gain.
- Printed Forecast requires successful play resolution, not direct creation. Blood Price loses zero Health for a costless Tome. Failed deck searches continue independent effects and shuffle if instructed.

#### Debt
- Incur printed Debt on successful resolution, before Forecast and ordinary effects. Cancelled or fully target-invalidated cards incur no Debt. Direct creation incurs no Debt; free play still incurs Debt. Any available essence, including temporary essence, may repay.
- Turn start: refresh essence, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

#### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

#### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


### Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](#implementation-sections).

#### Universal Compendium

ID: `base.UniversalCompendium`; type: Tome; cost: null; knowledge: `{}`; stats: `null`; keywords: `{}`.

```text
Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1.
```

Explicit neutral Tome exception; Forecast after knowledge grant before study completion.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

#### Mutagenic Serum

```text
Deal 1 damage to a allied unit. If it survives, give it +2{A}/+2{H}.
```

#### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

#### Directed Evolution

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

#### Principles of Prediction

```text
Study: Gain {B}. Create a Prediction Terminal.
```

#### Applied Regeneration

```text
Study: Gain {G}. Create an Incubation Pod.
```

#### Incubation Pod

```text
{1}, {Use}: Heal 1{H} from target allied unit.
```

#### Scripture of the Departed

```text
Study: Gain {P}. Create a Bone Altar.
```

#### Urban Warfare Manual

```text
Study: Gain {R}. Create an Ammunition Cache.
```

#### Civil Defense Protocol

```text
Study: Gain {Y}. Create a Shield Station.
```

#### Encyclopedia of Mutations

```text
Study: Gain {G}. Create a Mutagenic Serum in your hand.
```


---

## Omen — Transform and Graft retirement implementation guide



### Scope
Retrofit six existing units across all five factions. No new independently deck-buildable units. Six generated-only transformed forms are added to the database. Remove Graft from the two existing cards and retire its runtime support in the authorized implementation migration. Preserve unrelated mechanics and IDs.

### Rules and data contract
Transform is Boolean (`Transform: 1` in keywords); its text names the condition and destination. `transformInto` is the stable destination ID. Destination records use `generatedOnly: true`, retain source printed cost and knowledge for rules references, and cannot be independently deck-built or randomly generated; transformed instances may be replayed normally. No chains in this initial set. Transform automatically once per source instance (the transformed form persists across zones) when its condition is met. Evaluate on entry after entry effects, after relevant events and after lasting stat changes, at safe effect checkpoints; finish the current effect and resolve lethal/death checks first. Do not transform a dead or departed permanent. Units and Assets may Transform into Units or Assets under the dedicated Asset Transform guide; Asset-to-Unit readies the result, an exception to depletion preservation. No optional choice, payment, stack object, play, draw, death, sacrifice or enter-play event. Emit one transform event.

### Approved concrete-card Transform implementation methodology (2026-12-06)

This user-approved architecture supersedes all earlier centralized destination factory and registry implementation instructions, without changing approved gameplay semantics.

- Implement each of the 26 destination forms as its own concrete Java card class extending Unit or Asset as appropriate, with stable set-qualified ID and constructor-owned printed metadata, intrinsic keywords, abilities and event handlers matching the latest approved card database and rules.
- Each concrete source card owns its condition tracking and destination construction through a common polymorphic card API. Do not centralize card-specific condition or destination behavior in a factory, switch or registry.
- Remove TransformDestinationFactories and TransformFormRegistry and migrate their callers and regression tests. TransformCatalog may remain solely as approved link metadata, not as a behavior dispatcher.
- Retain Transforming and the shared atomic checkpoint transaction. Construct a distinct destination object, preserve logical UUID, shared component, runtime modifiers, external grants, attachments and applicable combat state, replace active references and trigger registrations, and emit exactly one Transform event without entry or exit events. Preserve the approved Asset-to-Unit readying exception.
- Rebuild transformed copies from their concrete destination class with independent identity and handlers; preserve transformed replay and generated-only exclusion from deck construction and random generation.
- Verify all 26 pairs, exact metadata, destination abilities, source conditions, safe checkpoint timing, copies, replay, cross-type migration, attachment legality, lethal checks and event registration. Preserve existing regression intent and coverage. No deployment.

### Latest approved Transform lifecycle execution contract (2026-12-06)

The following five decisions supersede any contradictory historical sequencing examples in this guide:

1. **Timing:** Once a qualifying condition is satisfied, queue the automatic Transform and execute it at the next safe game-state checkpoint **before accepting another player action**. Complete the currently resolving effect and its already-required lethal/death processing before the checkpoint. Do not transform an instance that has died or left Play.
2. **Intrinsic abilities:** Replace the source form's intrinsic printed abilities, printed keywords and registered intrinsic event handlers with those of the destination, deregistering old handlers and registering new handlers exactly once. Preserve independently granted abilities/keywords and their original durations; preserve existing ability-usage history for direct upgrades.
3. **Events and replacement identity:** Emit exactly one Transform event, and **no** leave-play, enter-play or play event. Transformation is not a zone change or a new logical card instance. The runtime replaces the active source-form `Card` object with a distinct destination-form `Card` object that shares the same UUID and `Transforming` component; the source and destination form references remain available through that shared component, and only the active form is present in match zones, stack and trigger registration. It must not create an additional attack or combat-damage step.
4. **Attachments:** Keep attachments that remain legal for the evolved form. Revalidate attachments and targets after changing form, and detach illegal attachments using the ordinary attachment-removal rules, including their ordinary consequences.
5. **Lethal checkpoint:** Once intrinsic abilities and attachments have been updated, perform a lethal-state check **at that same safe checkpoint**, before the next player action. This post-Transform check is in addition to (not a replacement for) the normal pre-Transform death processing of the resolving effect.

Retain the same logical card UUID, owner/controller, zone, combat assignments, depletion (except the separately approved Asset-to-Unit readying exception), marked damage, spent shields, and persistent/temporary modifiers while replacing the active runtime `Card` object. Both form objects share one `Transforming` component and its progress; preserve source/destination references and serialize the active form's Transforming state. The transformed definition persists across zones. Replace every match-owned reference to the old object (player zones, stack/current resolution and trigger registration) before continuing; rebuild destination-bound intrinsic handlers and preserve independently granted abilities/keywords. Implement the runtime checkpoint and handler/attachment transitions together with regression tests; do not use the legacy three-card object-replacement helper or claim the existing stat/progress utilities alone perform live Transform.

### State transition
Keep the same instance ID, controller, owner, zone, depletion, deployment/study history, combat assignment and legal attachments; revalidate illegal attachments and targets using ordinary rules. Replace printed characteristics and intrinsic abilities; unregister old handlers and register new handlers exactly once. Clear completed transformation progress; preserve all existing permanent and temporary stat bonuses with their original expiration. External continuous effects recalculate without double-counting. Intrinsic printed keywords are replaced; all independently granted keywords persist through transformation with their original durations. Preserve marked health damage and spent shield amount (clamp remaining shield at zero); do not heal or refresh on transform. Recheck lethal state immediately. Preserve per-turn ability usage where an evolved ability is a direct upgrade, including Pact Keeper and Hit Team attack timing. On leaving Play retain the transformed printed form in every zone, including discard, hand and deck, and on future play. Copies of transformed units use the transformed definition in every zone; ordinary copy rules govern whether modifiers are copied. Generated-only restrictions prohibit independent deck construction and random generation, not replay or explicit copying of an already transformed card. These state-transition rules are user-approved; test engine compatibility. No extra combat damage step or attack trigger on transformation.

### Card specifications

#### Neural Analyst → Neural Ascendant

Source ID: `base.NeuralAnalyst`; destination: `base.NeuralAscendant`.

Source keywords: `{"Transform":1}`; stats: `{"attack":2,"health":3,"shield":0}`.

```text
Whenever you gain knowledge, this unit gains +1{A}/+1{H} until end of turn.
{B}{B}{B}{B}{B} - It gains +2{A}/+2{H} instead.
Transform: You gain {B} outside of studying three times while this unit is in play. Transform into Neural Ascendant.
```

Destination keywords: `{}`; stats: `{"attack":3,"health":5,"shield":0}`.

```text
The first time each turn you gain {B}, draw a card.
Whenever you gain knowledge, give this unit +2{A}/+2{H} until end of turn.
```

#### Discarded Specimen → Reconstituted Specimen

Source ID: `base.DiscardedSpecimen`; destination: `base.RecoveredAberration`.

Source keywords: `{"Adapt":1,"Transform":1}`; stats: `{"attack":2,"health":2,"shield":0}`.

```text
Transform: This unit has at least 4{A}, excluding temporary bonuses. Transform into Reconstituted Specimen.
```

Destination keywords: `{"Adapt":1,"Trample":1}`; stats: `{"attack":3,"health":3,"shield":0}`.

```text

```

#### The Prime Organism → The Perfect Organism

Source ID: `base.ThePrimeOrganism`; destination: `base.ThePerfectOrganism`.

Source keywords: `{"Harvest":1,"Transform":1}`; stats: `{"attack":6,"health":6,"shield":0}`.

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

Destination keywords: `{"Trample":1,"Regenerate":2}`; stats: `{"attack":7,"health":7,"shield":0}`.

```text
Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

#### Pact Keeper → Exalted Pactkeeper

Source ID: `base.PactKeeper`; destination: `base.PactAscendant`.

Source keywords: `{"Transform":1}`; stats: `{"attack":2,"health":4,"shield":0}`.

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```

Destination keywords: `{"Drain":1}`; stats: `{"attack":4,"health":5,"shield":0}`.

```text
Whenever you incur Debt, Forecast 2. Gain 2{H}.
```

#### Hit Team → Veteran Hit Team

Source ID: `base.HitTeam`; destination: `base.VeteranHitTeam`.

Source keywords: `{"Transform":1}`; stats: `{"attack":2,"health":2,"shield":0}`.

```text
Whenever this unit attacks, deal 1 damage to your opponent.
Transform: This unit deals attack damage to your opponent on two different turns. Transform into Veteran Hit Team.
```

Destination keywords: `{"FirstStrike":1}`; stats: `{"attack":4,"health":3,"shield":0}`.

```text
Whenever this unit attacks, deal 2 damage to your opponent.
```

#### Security Officer → Aegis Marshal

Source ID: `base.SecurityOfficer`; destination: `base.AegisMarshal`.

Source keywords: `{"Vigilance":1,"Transform":1}`; stats: `{"attack":1,"health":3,"shield":1}`.

```text
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

Destination keywords: `{"Vigilance":1,"Reach":1}`; stats: `{"attack":3,"health":4,"shield":2}`.

```text
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

### Condition tracking
Neural Analyst: count distinct knowledge-gain events outside study containing Blue, not individual symbols; multi-symbol gain counts once. Discarded Specimen and Prime Organism: check non-temporary effective Attack, including lasting buffs and continuous effects not marked temporary; check after Adapt/Harvest and entry bonuses. Pact Keeper: count actual successfully repaid essence, not debt incurred; sum repayment events while in Play, including multiple obligations paid together. Hit Team: positive attack damage to opposing player, once per global turn; no direct damage or Killer damage to units. Security Officer: completed combat as a blocker, alive after all damage stages and death checks, once per global turn; fully shielded survival counts. Track progress per instance and expose to controller/client. Conditions use current controller's events; preserve event-count progress on control change and across all zones (stat conditions recalculate). Only count qualifying events while in Play as specified; preserve distinct-turn history across zone changes.

### Migration and tests
Inspect existing transform event, zone lifecycle, combat references, Card/Damagable/Playable, event registration, serialization and client rendering. Remove Graft helper and enum only after migrating both cards and verifying no other runtime users; preserve legacy wire compatibility. Add Transform keyword and destination metadata; display condition and evolved preview, update art references and card archive; enforce generated-only restrictions. Test entry threshold, lethal damage, temporary vs lasting stats, multi-symbol gain, debt repayment, multiple combats, same-turn cap, source departure, control change, bounce/replay with persistent transformed form, copies of transformed form, preserved permanent and temporary bonuses and their expiration, granted keyword persistence and expiry, progress across hand/discard/deck and re-entry, unchanged transformed costs and requirements, attachments, damage/shields, depletion, event deduplication, no entry/play/death triggers, combat continuity and reconnect. Verify all 228 records, unique IDs, no active Graft, 21 source/destination links, unchanged unrelated cards. Run regression suite after separate implementation authorization.

### Approved decisions and thresholds
All stat bonuses persist through transformation; damage and spent shields persist; depletion and deployment history persist; transformed form persists in all zones; progress survives controller changes; legal attachments persist; transform event only; lethal checks precede transformation; combat continues with transformed characteristics; copies use transformed form. Neural Analyst: 3 qualifying events; Discarded Specimen: 4 non-temporary Attack; The Prime Organism: 10 non-temporary Attack; Pact Keeper: 6 essence repaid; Hit Team: 2 distinct turns; Security Officer: 2 distinct turns. Preserve ordinary zone-change modifier cleanup rules independently of form persistence. Untransformed progress persists across all zones. Independently granted keywords persist through transformation with original durations. Transformed forms retain source printed essence cost and knowledge requirements. Reconstituted Specimen has printed 3/3 and The Perfect Organism printed 7/7; preserved bonuses are added normally.


### Additional Transform expansion — 15 approved retrofits

Preserve original source costs, stats, abilities, subtypes and supertypes. Each new destination is generated-only and retains source cost and knowledge. All existing approved Transform state rules apply. The database now contains 228 records and 21 source/destination pairs.

#### Experimental Drone → Predictive Drone

Source: `base.ExperimentalDrone`; destination: `base.PredictiveDrone`. Cost: 2; knowledge: `{"BLUE":1}`; subtypes: `["Machine","Researcher"]`; supertypes: `[]`.

Source stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Forecast":1,"Transform":1}`.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

Destination stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Evasive":1,"Forecast":2}`.

```text
At the start of your turn, Forecast 1.
```

Implementation and test: Count completed Forecast operations once per global turn; Include its own printed Forecast on successful play even if that operation precedes entry, as explicitly specified for this card; credit only the entering instance.

#### Quantum Technician → Quantum Engineer

Source: `base.QuantumTechnician`; destination: `base.QuantumEngineer`. Cost: 3; knowledge: `{"BLUE":3}`; subtypes: `["Human","Technician"]`; supertypes: `[]`.

Source stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{"Transform":1}`.

```text
{Use}: Gain {1} this turn.
{B}{B}{B}{B}{B} - Gain {2} instead.
Transform: You activate this unit's ability three times. Transform into Quantum Engineer.
```

Destination stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

Implementation and test: Count accepted activations after costs are paid, even if later cancelled. Pending ability retains original effect.

#### Reality Architect → Reality Shaper

Source: `base.RealityArchitect`; destination: `base.RealityShaper`. Cost: 4; knowledge: `{"BLUE":2}`; subtypes: `["Human","Architect"]`; supertypes: `[]`.

Source stats: `{"attack":3,"health":4,"shield":0}`; keywords: `{"Insight":2,"Transform":1}`.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

Destination stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Insight":2,"Evasive":1}`.

```text
When this unit enters play, gain {B}. Forecast 1.
The first time each turn you play another card with Insight, draw a card.
```

Implementation and test: Count accepted plays, not successful resolutions; exclude self.

#### Patient Zero → Patient Omega

Source: `base.PatientZero`; destination: `base.PatientOmega`. Cost: 1; knowledge: `{"GREEN":1}`; subtypes: `["Mutant","Survivor"]`; supertypes: `[]`.

Source stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Adapt":1,"Transform":1}`.

```text
Transform: This unit survives actual Health damage on three different turns. Transform into Patient Omega.
```

Destination stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Adapt":1,"Regenerate":1}`.

```text

```

Implementation and test: Count positive Health damage survived once per global turn; finish Adapt and lethal checks first.

#### Alpha Predator → Apex Predator

Source: `base.AlphaPredator`; destination: `base.ApexPredator`. Cost: 4; knowledge: `{"GREEN":3}`; subtypes: `["Beast","Predator"]`; supertypes: `[]`.

Source stats: `{"attack":4,"health":4,"shield":0}`; keywords: `{"Killer":1,"Transform":1}`.

```text
Whenever this unit kills another unit in combat, heal all damage from it.
Transform: This unit kills two enemy units in combat. Transform into Apex Predator.
```

Destination stats: `{"attack":6,"health":6,"shield":0}`; keywords: `{"Killer":1,"Trample":1,"Regenerate":2}`.

```text
Whenever this unit kills another unit in combat, heal all damage from it.
```

Implementation and test: Count distinct enemy deaths attributable to its combat damage, including Killer; source must survive.

#### Regenerative Mutant → Undying Mutant

Source: `base.RapidRegenerator`; destination: `base.ImmortalMutant`. Cost: 3; knowledge: `{"GREEN":2}`; subtypes: `["Mutant","Regenerator"]`; supertypes: `[]`.

Source stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

Destination stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{"Regenerate":3,"Adapt":1,"Trample":1}`.

```text

```

Implementation and test: Count actual marked damage removed by any healing source including Regenerate; exclude overheal.

#### Assassin → Deathbringer

Source: `base.Assassin`; destination: `base.Deathbringer`. Cost: 1; knowledge: `{"PURPLE":1}`; subtypes: `["Human","Assassin"]`; supertypes: `[]`.

Source stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Deadly":1,"Transform":1}`.

```text
Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.
```

Destination stats: `{"attack":2,"health":2,"shield":0}`; keywords: `{"Deadly":1,"Evasive":1}`.

```text

```

Implementation and test: Count enemy combat death attributable to this unit, including Deadly; source must survive.

#### Mortuary Artist → Soul Sculptor

Source: `base.Mortuary Artist`; destination: `base.SoulPainter`. Cost: 1; knowledge: `{"PURPLE":1}`; subtypes: `["Human","Necromancer"]`; supertypes: `[]`.

Source stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Transform":1}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Transform: You sacrifice three allied units while this unit is in play. Transform into Soul Sculptor.
```

Destination stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

Implementation and test: Count actual sacrificed units, not ordinary deaths; no retroactive evolved trigger.

#### Soul Archivist → Keeper of the Dead

Source: `base.SoulArchivist`; destination: `base.KeeperoftheDead`. Cost: 4; knowledge: `{"PURPLE":2}`; subtypes: `["Human","Necromancer"]`; supertypes: `[]`.

Source stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{"Transform":1}`.

```text
The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {2} or less from your discard pile to your hand.
Transform: You return three unit cards from your discard pile to your hand while this unit is in play. Transform into Keeper of the Dead.
```

Destination stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{"Deadly":1}`.

```text
The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {3} or less from your discard pile to your hand.
```

Implementation and test: Count successful individual zone moves; preserve shared once-per-turn guard.

#### Shock Raiders → Notorious Raiders

Source: `base.BlitzRobbers`; destination: `base.NotoriousRaiders`. Cost: 1; knowledge: `{"RED":2}`; subtypes: `["Human","Robber"]`; supertypes: `["Fast"]`.

Source stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Blitz":1,"Transform":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```

Destination stats: `{"attack":3,"health":2,"shield":0}`; keywords: `{"Blitz":1,"Trample":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

Implementation and test: Count actual attack damage to opposing player; preserve Fast supertype and do not duplicate draw.

#### Field Tactician → War Strategist

Source: `base.TacticalGenius`; destination: `base.WarStrategist`. Cost: 2; knowledge: `{"RED":1}`; subtypes: `["Human","Strategist"]`; supertypes: `[]`.

Source stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Transform":1}`.

```text
When this unit enters play, each allied unit gains +1{A}/+0{H} and Blitz until end of turn.
Transform: You declare an attack with at least three allied units on two different turns while this unit is in play. Transform into War Strategist.
```

Destination stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, each allied unit gains +1{A}/+0{H} and Blitz until end of turn.
Whenever you declare an attack with at least three allied units, each attacking allied unit gains +1{A}/+0{H} until end of turn.
```

Implementation and test: Require three units in a single declaration; count once per global turn, never aggregate separate declarations.

#### Reckless Mercenary → Infamous Mercenary

Source: `base.RecklessMercenary`; destination: `base.InfamousMercenary`. Cost: 2; knowledge: `{"RED":1}`; subtypes: `["Human","Mercenary"]`; supertypes: `[]`.

Source stats: `{"attack":4,"health":3,"shield":0}`; keywords: `{"Debt":3,"Blitz":1,"Trample":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

Destination stats: `{"attack":5,"health":4,"shield":0}`; keywords: `{"Debt":3,"Blitz":1,"Trample":1,"FirstStrike":1}`.

```text

```

Implementation and test: Count actual attack damage to opposing player; no Debt on transform, normal Debt on later play.

#### Shield Technician → Barrier Engineer

Source: `base.ShieldTechnician`; destination: `base.BarrierEngineer`. Cost: 3; knowledge: `{"YELLOW":2}`; subtypes: `["Human","Engineer"]`; supertypes: `[]`.

Source stats: `{"attack":2,"health":3,"shield":1}`; keywords: `{"Transform":1}`.

```text
When this unit enters play, give another allied unit 1{S}.
Transform: You grant a total of at least 5{S} to other allied units while this unit is in play. Transform into Barrier Engineer.
```

Destination stats: `{"attack":3,"health":4,"shield":2}`; keywords: `{}`.

```text
When this unit enters play, give another allied unit 1{S}.
{1}, {Use}: Give another allied unit 1{S}.
```

Implementation and test: Count actual permanent and temporary shield grants to other allied units, including own entry grant; exclude natural replenishment.

#### Mobile Fortress → Mobile Citadel

Source: `base.Mobile Fortress`; destination: `base.Mobile Citadel`. Cost: 5; knowledge: `{"YELLOW":3}`; subtypes: `["Machine","Defender"]`; supertypes: `[]`.

Source stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

Destination stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
```

Implementation and test: Count actual shield absorption including temporary shields, independently of Health damage events.

#### Aegis Commander → Aegis High Commander

Source: `base.AegisCommander`; destination: `base.AegisHighCommander`. Cost: 5; knowledge: `{"YELLOW":3}`; subtypes: `["Human","Commander"]`; supertypes: `[]`.

Source stats: `{"attack":3,"health":5,"shield":2}`; keywords: `{"Vigilance":1,"Transform":1}`.

```text
Other allied units with Shield gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other units with Shield. Transform into Aegis High Commander.
```

Destination stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Vigilance":1}`.

```text
Other allied units with Shield gain +1{A}/+1{H} and Vigilance.
```

Implementation and test: Check positive current Shield on four distinct other allied units at end-of-turn condition; continuous aura recalculates without stacking.

### Expansion acceptance tests
Validate 228 unique records, 21 valid Transform links, no new independently deck-buildable cards, original costs and requirements preserved, no Graft. Test each condition at below/exact/above threshold, repeated events, zone and controller changes, lethal checks, cancellation of accepted activation, own printed Forecast credit, shield grants versus refresh, temporary shield absorption without Health damage, and no duplicated evolved triggers. Preserve all prior approved rules and tests. No runtime changes in this design commit.


### Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](#implementation-sections).

#### Aegis Marshal

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

#### Soul Sculptor

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

#### The Prime Organism

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

#### The Perfect Organism

```text
Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

#### Pact Keeper

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```

#### Exalted Pactkeeper

```text
Whenever you incur Debt, Forecast 2. Gain 2{H}.
```


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Experimental Drone

ID: `base.ExperimentalDrone`. cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Forecast":1,"Transform":1}`.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

#### Predictive Drone

ID: `base.PredictiveDrone`. cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Evasive":1,"Forecast":2}`.

```text
At the start of your turn, Forecast 1.
```

#### Reality Architect

ID: `base.RealityArchitect`. cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":3,"health":4,"shield":0}`; keywords: `{"Insight":1,"Transform":1}`.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

#### Reality Shaper

ID: `base.RealityShaper`. cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Insight":1,"Evasive":1}`.

```text
When this unit enters play, gain {B}. Forecast 1.
The first time each turn you play another card with Insight, draw a card.
```

#### Quantum Engineer

ID: `base.QuantumEngineer`. cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

#### Regenerative Mutant

ID: `base.RapidRegenerator`. cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

#### Mortuary Artist

ID: `base.Necropainter`. cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Transform":1}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Transform: You sacrifice three allied units while this unit is in play. Transform into Soul Sculptor.
```

#### Soul Sculptor

ID: `base.SoulPainter`. cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

#### Notorious Raiders

ID: `base.NotoriousRaiders`. cost: 1; knowledge: `{"RED":2}`; stats: `{"attack":2,"health":2,"shield":0}`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

#### Veteran Hit Team

ID: `base.VeteranHitTeam`. cost: 2; knowledge: `{"RED":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"FirstStrike":1}`.

```text
Whenever this unit attacks, deal 2 damage to your opponent.
```

#### Mobile Fortress

ID: `base.Fortress`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

#### Mobile Citadel

ID: `base.Citadel`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```


### Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](#implementation-sections).

#### Assassin

ID: `base.Assassin`; type: Unit Human Assassin; cost: 1; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Deadly":1,"Transform":1}`.

```text
Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.
```

Count distinct enemy deaths attributable to allied Deadly combat sources, including Assassin; preserve progress across zones and control changes; lethal checks first.

#### Security Officer

ID: `base.SecurityOfficer`; type: Unit Human Guardian; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

Track both routes independently; count all actual shield absorption including temporary shields; lethal checks first.

#### Mobile Fortress

ID: `base.Fortress`; type: Unit Machine Defender; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

Count actual shield grants from its own resolved ability to other allied units only.

#### Quantum Engineer

ID: `base.QuantumEngineer`; type: Unit Human Technician; cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

Forecast after essence gain; preserve existing activation rules.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Shock Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```

#### The Prime Organism

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

#### Notorious Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
```


### Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](#implementation-sections).

#### Aegis Commander

ID: `base.AegisCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":3,"health":5,"shield":2}`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

#### Mobile Citadel

ID: `base.Citadel`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

#### Security Officer

ID: `base.SecurityOfficer`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

#### Aegis Marshal

ID: `base.AegisMarshal`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":3,"health":4,"shield":2}`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```


### Final approved Aegis clarifications

Printed Mobilize is restricted to permanents and triggers on entry into Play. Actions express Mobilize in ordinary card text and resolve it in written effect order. Transform preserves all suppression counters. Evaluate Aegis Commander's end-of-turn Transform condition before end-of-turn abilities resolve; Defense Network's subsequent Mobilize cannot retroactively satisfy that check.


### Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

#### Security Officer

ID: `base.SecurityOfficer`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

#### Aegis Commander

ID: `base.AegisCommander`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

#### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```


### Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Reckless Mercenary

ID: `base.RecklessMercenary`; keywords: `{"Debt":3,"Blitz":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

#### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

#### Infamous Mercenary

ID: `base.InfamousMercenary`; keywords: `{"Debt":3,"Blitz":1,"FirstStrike":1}`.

```text

```


### Approved Asset Transform cycle

Transform is universal on Units and Assets. Five new deck-buildable Assets cost 2 essence and require two knowledge of their faction; their generated-only transformed forms retain the same cost and requirements. Asset-to-Unit and Asset-to-Asset transitions preserve instance identity, ownership, controller, zone, original deployment history, legal attachments and applicable modifiers. Asset-to-Unit readies the new Unit (explicit exception to normal Transform depletion preservation); Asset-to-Asset preserves depletion. No entry, play, creation or death event is emitted, only Transform. Use destination printed stats for Asset-to-Unit, with no invented prior damage or shield expenditure. Preserve existing Unit Transform rules.

For Parallax, Strain, Covenant and Ash, count at most one qualifying controller turn per instance, non-consecutive, with threshold three. Observe only while the source is in Play, on its controller's turn. Evaluate before other end-of-turn abilities resolve. Parallax requires completed Forecast inspecting at least one card; Strain requires allied survival of actual Health damage; Covenant requires allied sacrifice; Ash requires combat or non-combat damage to opponent (actual Health damage under existing damage convention). Preserve accumulated progress across zones. No retroactive event credit.

Aegis observes the entire interval between starts of its controller's turns, requiring no actual player Health damage; shield-only damage and non-damage Health loss do not disqualify. Its interval necessarily closes at turn start, not end of turn. Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

All initial and transformed abilities are approved. No new keyword. Existing frequency restriction guideline applies; Oracle's draw cap is intentional.

#### Probability Engine

ID: `base.ProbabilityEngine`; type: Asset ; cost: 2; knowledge: `{"BLUE":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Forecast 1.
Transform: At the end of your turn, if you have completed a Forecast that inspected at least one card on three of your turns while this Asset is in play, transform into Oracle of Singularity.
```

#### Oracle of Singularity

ID: `base.OracleofSingularity`; type: Unit Machine Oracle; cost: 2; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Evasive":1}`; generated-only: true.

```text
At the start of your turn, Forecast 2.
Whenever you gain {B}, give this unit +1{A}/+1{H} until end of turn.
The first time each turn you Forecast, draw a card.
```

#### Evolutionary Incubator

ID: `base.EvolutionaryIncubator`; type: Asset ; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Deal 1 damage to target allied unit.
Transform: At the end of your turn, if an allied unit has survived actual Health damage on three of your turns while this Asset is in play, transform into The Progenitor.
```

#### The Progenitor

ID: `base.TheProgenitor`; type: Unit Mutant Abomination; cost: 2; knowledge: `{"GREEN":2}`; stats: `{"attack":5,"health":6,"shield":0}`; keywords: `{"Adapt":2,"Regenerate":2,"Trample":1}`; generated-only: true.

```text
Whenever another allied unit survives damage, give that unit +1{A}/+1{H}.
```

#### Altar of Ascension

ID: `base.AltarofAscension`; type: Asset ; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.
Transform: At the end of your turn, if you have sacrificed an allied unit on three of your turns while this Asset is in play, transform into The Unhallowed.
```

#### The Unhallowed

ID: `base.TheUnhallowed`; type: Unit Demon Entity; cost: 2; knowledge: `{"PURPLE":2}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Deadly":1,"Drain":1}`; generated-only: true.

```text
Whenever you sacrifice an allied unit, your opponent loses 2{H} and you gain 2{H}.
{Use}, Sacrifice another allied unit: Draw a card.
```

#### Weapons Development Facility

ID: `base.WeaponsDevelopmentFacility`; type: Asset ; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Deal 1 damage to your opponent.
Transform: At the end of your turn, if you have dealt damage to your opponent on three of your turns while this Asset is in play, transform into Doomsday Arsenal.
```

#### Doomsday Arsenal

ID: `base.DoomsdayArsenal`; type: Asset ; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{}`; generated-only: true.

```text
At the start of your turn, create an Explosive Shot in your hand.
Whenever an allied unit attacks, deal 1 damage to your opponent.
{2}, {Use}: Deal 3 damage to any enemy.
```

#### Citadel Construction Site

ID: `base.CitadelConstructionSite`; type: Asset ; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Gain 2{S} until end of turn.
Transform: At the start of your turn, if this Asset has been in play under your control for three complete intervals between the starts of your turns during which you took no Health damage, transform into The Iron Citadel.
```

#### The Iron Citadel

ID: `base.TheIronCitadel`; type: Asset ; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{"Command":1}`; generated-only: true.

```text
At the start of your turn, gain 3{S} until end of turn. Mobilize 2.
Command 3: Other allied units gain +1{A}/+1{H}.
{2}, {Use}: Suppress target enemy unit twice.
```


### Final approved Asset Transform clarifications

Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

Turn-start order: close Aegis observation interval and evaluate its Transform; refresh essence and replenish permanent Shield; repay Debt; draw subject to first-turn exception; resolve ordinary start-of-turn abilities, including newly transformed Iron Citadel. Test partial interval exclusion, three complete nonconsecutive intervals, interrupted windows, controller changes, preserved banked progress, and same-turn Iron Citadel trigger. No change to other turn-start ordering.


---

## Omen — Asset Transform implementation



### Approved Asset Transform cycle

Transform is universal on Units and Assets. Five new deck-buildable Assets cost 2 essence and require two knowledge of their faction; their generated-only transformed forms retain the same cost and requirements. Asset-to-Unit and Asset-to-Asset transitions preserve instance identity, ownership, controller, zone, original deployment history, legal attachments and applicable modifiers. Asset-to-Unit readies the new Unit (explicit exception to normal Transform depletion preservation); Asset-to-Asset preserves depletion. No entry, play, creation or death event is emitted, only Transform. Use destination printed stats for Asset-to-Unit, with no invented prior damage or shield expenditure. Preserve existing Unit Transform rules.

For Parallax, Strain, Covenant and Ash, count at most one qualifying controller turn per instance, non-consecutive, with threshold three. Observe only while the source is in Play, on its controller's turn. Evaluate before other end-of-turn abilities resolve. Parallax requires completed Forecast inspecting at least one card; Strain requires allied survival of actual Health damage; Covenant requires allied sacrifice; Ash requires combat or non-combat damage to opponent (actual Health damage under existing damage convention). Preserve accumulated progress across zones. No retroactive event credit.

Aegis observes the entire interval between starts of its controller's turns, requiring no actual player Health damage; shield-only damage and non-damage Health loss do not disqualify. Its interval necessarily closes at turn start, not end of turn. Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

All initial and transformed abilities are approved. No new keyword. Existing frequency restriction guideline applies; Oracle's draw cap is intentional.

### Card specifications

#### Probability Engine

ID: `base.ProbabilityEngine`; type: Asset ; cost: 2; knowledge: `{"BLUE":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Forecast 1.
Transform: At the end of your turn, if you have completed a Forecast that inspected at least one card on three of your turns while this Asset is in play, transform into Oracle of Singularity.
```

#### Oracle of Singularity

ID: `base.OracleofSingularity`; type: Unit Machine Oracle; cost: 2; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Evasive":1}`; generated-only: true.

```text
At the start of your turn, Forecast 2.
Whenever you gain {B}, give this unit +1{A}/+1{H} until end of turn.
The first time each turn you Forecast, draw a card.
```

#### Evolutionary Incubator

ID: `base.EvolutionaryIncubator`; type: Asset ; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Deal 1 damage to target allied unit.
Transform: At the end of your turn, if an allied unit has survived actual Health damage on three of your turns while this Asset is in play, transform into The Progenitor.
```

#### The Progenitor

ID: `base.TheProgenitor`; type: Unit Mutant Abomination; cost: 2; knowledge: `{"GREEN":2}`; stats: `{"attack":5,"health":6,"shield":0}`; keywords: `{"Adapt":2,"Regenerate":2,"Trample":1}`; generated-only: true.

```text
Whenever another allied unit survives damage, give that unit +1{A}/+1{H}.
```

#### Altar of Ascension

ID: `base.AltarofAscension`; type: Asset ; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.
Transform: At the end of your turn, if you have sacrificed an allied unit on three of your turns while this Asset is in play, transform into The Unhallowed.
```

#### The Unhallowed

ID: `base.TheUnhallowed`; type: Unit Demon Entity; cost: 2; knowledge: `{"PURPLE":2}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Deadly":1,"Drain":1}`; generated-only: true.

```text
Whenever you sacrifice an allied unit, your opponent loses 2{H} and you gain 2{H}.
{Use}, Sacrifice another allied unit: Draw a card.
```

#### Weapons Development Facility

ID: `base.WeaponsDevelopmentFacility`; type: Asset ; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Deal 1 damage to your opponent.
Transform: At the end of your turn, if you have dealt damage to your opponent on three of your turns while this Asset is in play, transform into Doomsday Arsenal.
```

#### Doomsday Arsenal

ID: `base.DoomsdayArsenal`; type: Asset ; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{}`; generated-only: true.

```text
At the start of your turn, create an Explosive Shot in your hand.
Whenever an allied unit attacks, deal 1 damage to your opponent.
{2}, {Use}: Deal 3 damage to any enemy.
```

#### Citadel Construction Site

ID: `base.CitadelConstructionSite`; type: Asset ; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Gain 2{S} until end of turn.
Transform: At the start of your turn, if this Asset has been in play under your control for three complete intervals between the starts of your turns during which you took no Health damage, transform into The Iron Citadel.
```

#### The Iron Citadel

ID: `base.TheIronCitadel`; type: Asset ; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{"Command":1}`; generated-only: true.

```text
At the start of your turn, gain 3{S} until end of turn. Mobilize 2.
Command 3: Other allied units gain +1{A}/+1{H}.
{2}, {Use}: Suppress target enemy unit twice.
```

### Acceptance tests
Test three nonconsecutive qualifying turns, multiple events per turn, opponent turns excluded except Aegis, entry observation boundaries, empty Forecast, shield-only damage, lethal survival, sacrifice versus destruction, opponent damage versus Health loss, end-turn checkpoint before triggers, full Aegis intervals, type changes, readying exception, preserved deployment history, legal attachments, no entry events, generated-only replay and copying, 237 unique records and 26 valid Transform links. Verify transformed Unit replay balance at cost 2. No runtime code changes.


### Final approved Asset Transform clarifications

Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

Turn-start order: close Aegis observation interval and evaluate its Transform; refresh essence and replenish permanent Shield; repay Debt; draw subject to first-turn exception; resolve ordinary start-of-turn abilities, including newly transformed Iron Citadel. Test partial interval exclusion, three complete nonconsecutive intervals, interrupted windows, controller changes, preserved banked progress, and same-turn Iron Citadel trigger. No change to other turn-start ordering.


---

## Omen — Shield replenishment timing



Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.

Remove the old global end-turn permanent shield refresh. Test alternating turns, damage on both turns, temporary shield expiration, permanent maximum changes, player shields, suppressed units, controller changes, Transform preserving spent shield, and no grant-trigger progress from refresh. Test shield replenishment before Debt repayment, including failed repayment, and before draw and other start-of-turn abilities. No card definitions or runtime code changes required in this design commit.


### Final approved Asset Transform clarifications

Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

Turn-start order: close Aegis observation interval and evaluate its Transform; refresh essence and replenish permanent Shield; repay Debt; draw subject to first-turn exception; resolve ordinary start-of-turn abilities, including newly transformed Iron Citadel. Test partial interval exclusion, three complete nonconsecutive intervals, interrupted windows, controller changes, preserved banked progress, and same-turn Iron Citadel trigger. No change to other turn-start ordering.


---

## Omen — Aegis expansion implementation



### Approved Aegis mechanical expansion

Mobilize and Command are primary Yellow mechanics; Suppress and Retaliate are secondary Yellow mechanics. Preserve Shield; Vigilance and cancellation are removed from Aegis only. No hybrid redesigns in this patch.

#### Mobilize N
Select up to N distinct depleted allied units, including zero; exclude the source. For each selected unit, if its suppression counter is positive, decrement it by exactly one and leave it depleted, even if the counter becomes zero. Otherwise ready it. Do not restore shields, heal, reset deployment or attack history, or grant additional attack declarations. A readied unit may activate a legal use ability again. Printed Mobilize is a numbered structured keyword. On permanents it triggers whenever the card enters Play, including direct creation and return to Play, not Transform. Actions use Mobilize in ordinary card text, not as a printed keyword. Conditional and triggered Mobilize remain in text.

#### Command N
Presence-based structured Command:1 with each threshold in text. Count other ready allied units; for non-unit sources count all ready allied units. Include Defender and deployment-restricted units. Source need not be ready. Continuous effects recalculate immediately including during combat; recheck lethal state after Health bonus loss. Triggered conditions checked at triggering event; activated conditions at acceptance; one-shot Action conditions at resolution start. Do not retroactively deplete attackers if a Vigilance aura disappears. Multiple thresholds independent. Avoid double-counting continuous bonuses.

#### Suppress
Named action in text, not structured keyword. Deplete target enemy unit and add one suppression counter, even if already depleted. Each normal ready step consumes one counter instead of readying the unit. Repeated applications stack. Independent readying cannot ready a suppressed unit; Mobilize specifically consumes one counter instead, without readying on that same application. Clear counters on leaving Play; do not remove combat assignments. Preserve all suppression counters through in-place Transform. 

#### Retaliate
Presence-based structured Retaliate:1 with Retaliate: prefix in text. Trigger once per completed blocking combat after lethal checks, using the surviving source's form at that event. Shield-only and zero-damage combat qualify. Multiple damage packets do not multiply triggers. Killer attacks do not qualify unless ordinary blocking combat applies. No additional per-turn cap. Combat Intelligence Center observes the same completed-block survival event; retain its existing draw frequency guard, but not for its Command shield reward.

#### Templating
Printed Mobilize only in keywords; conditional Mobilize in text. Command and Retaliate are exceptions to keyword text deduplication alongside Harvest and Transform. Suppress is a named action. Preserve essence-before-use and paired stat modifier conventions. Intended catalogue expands by three structured keywords to 23 (six numbered, seventeen presence-based).

### Card specifications

#### Guardian Drone

ID: `base.AirBlaster`; cost: 3; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":2,"shield":2}`; keywords: `{"Mobilize":1}`.

```text

```

#### Forced Withdrawal

ID: `base.Disassemble`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Return target allied unit to your hand. Draw a card.
{Y}{Y}{Y} - Mobilize 1.
```

#### Strategic Reinforcements

ID: `base.StrategicReinforcements`; cost: 4; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Mobilize 2.
Search your deck for a unit card with cost {3} or less, reveal it, and put it into your hand. Then shuffle your deck.
```

#### Defense Network

ID: `base.DefenseNetwork`; cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

#### Sentry

ID: `base.Sentry`; cost: 1; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":1,"shield":1}`; keywords: `{"Command":1}`.

```text
Command 2: This unit gains +1{A}/+1{H}.
```

#### Dropship

ID: `base.Dropship`; cost: 4; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":4,"shield":2}`; keywords: `{"Evasive":1,"Command":1}`.

```text
{Y}{Y}{Y} - {2}: Create a Sentry.
Command 3: This unit gains +1{A}/+1{H}.
```

#### Aegis Commander

ID: `base.AegisCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":3,"health":5,"shield":2}`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

#### Aegis Prime

ID: `base.OptimalPrimo`; cost: 6; knowledge: `{"YELLOW":4}`; stats: `{"attack":5,"health":5,"shield":4}`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

#### Recon Drone

ID: `base.Drone`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":1,"shield":1}`; keywords: `{"Evasive":1}`.

```text
{Y}{Y}{Y} - When this unit enters play, Suppress target enemy unit.
```

#### Interdiction

ID: `base.Banish`; cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Suppress target enemy unit.
{Y}{Y}{Y}{Y} - Suppress up to two target enemy units instead.
```

#### Mobile Citadel

ID: `base.Citadel`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

#### Security Officer

ID: `base.SecurityOfficer`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

#### Aegis Marshal

ID: `base.AegisMarshal`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":3,"health":4,"shield":2}`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

#### Combat Intelligence Center

ID: `base.CommandCenter`; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{"Command":1}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

### Acceptance tests

Test Mobilize zero/fewer/full distinct targets, self exclusion, direct creation and re-entry, cancellation, Transform not entry, Action lifecycle, legal repeated activations and no extra attacks. Test suppression counter 2 -> 1 -> 0 -> ready across three Mobilize applications, normal ready step decrement, stacked applications, other ready effects blocked, zone reset and ongoing combat. Test Command thresholds for units and Assets, deployment-restricted and Defender units, source depletion, simultaneous readiness changes, continuous lethal checks, trigger snapshot and activation acceptance, Vigilance aura loss without retroactive depletion. Test Retaliate shield-only, zero damage, lethal, multiple packets, Killer exclusion, transformed form at completed combat and no duplicate triggers. Test Defense Network replacement threshold, Interdiction target count, Dropship essence-only activation, Commander end-turn condition, and all 15 records. Evaluate Commander Transform before end-of-turn abilities resolve; test that Defense Network cannot retroactively qualify it. Preserve all 227 records, 21 Transform links and stable IDs. No runtime implementation or balance testing in this commit.


### Final approved Aegis clarifications

Printed Mobilize is restricted to permanents and triggers on entry into Play. Actions express Mobilize in ordinary card text and resolve it in written effect order. Transform preserves all suppression counters. Evaluate Aegis Commander's end-of-turn Transform condition before end-of-turn abilities resolve; Defense Network's subsequent Mobilize cannot retroactively satisfy that check.


### Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

#### Guardian Drone

ID: `base.AirBlaster`; keywords: `{"Mobilize":1}`.

```text

```

#### Aegis Prime

ID: `base.OptimalPrimo`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

#### Sentry

ID: `base.Sentry`; keywords: `{"Command":1}`.

```text
Command 2: This unit gains +1{A}/+1{H}.
```

#### Security Officer

ID: `base.SecurityOfficer`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

#### Aegis Commander

ID: `base.AegisCommander`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

#### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```


### Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


---

## Omen — Aegis Vigilance and Cancel removal



Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

#### Guardian Drone

ID: `base.AirBlaster`; keywords: `{"Mobilize":1}`.

```text

```

#### Aegis Prime

ID: `base.OptimalPrimo`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

#### Prohibit

ID: `base.Prohibit`; keywords: `{}`.

```text
Suppress target enemy unit twice.
```

#### Sentry

ID: `base.Sentry`; keywords: `{"Command":1}`.

```text
Command 2: This unit gains +1{A}/+1{H}.
```

#### Security Officer

ID: `base.SecurityOfficer`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

#### Aegis Commander

ID: `base.AegisCommander`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

#### Vanguard Captain

ID: `base.VanguardCaptain`; keywords: `{}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

#### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

### Acceptance tests
Verify all Yellow records lack printed or granted Vigilance and Cancel effects; non-Yellow records unchanged. Prohibit adds two counters to one target, including already suppressed units; invalid target follows normal rules. Test High Commander at 0–1, 2, and 3+ other ready units, cumulative bonuses, immediate recalculation and lethal checks. Preserve 227 records and 21 Transform pairs. No runtime changes in this commit.


---

## Omen — Ash Trample removal



Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Ashen Reclaimer

ID: `base.AshenReclaimer`; keywords: `{}`.

```text
Whenever another allied unit dies, this unit gains +1{A}/+0{H} until end of turn.
```

#### Crimson Warmonger

ID: `base.CrimsonWarmonger`; keywords: `{"Blitz":1}`.

```text
Whenever another allied unit dies, deal 1 damage to your opponent.
When this unit dies, create 2 Stormtroopers.
```

#### Puncturing Rounds

ID: `base.PuncturingRounds`; keywords: `{}`.

```text
Target allied unit gains +3{A}/+0{H} until end of turn.
```

#### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

#### Reckless Mercenary

ID: `base.RecklessMercenary`; keywords: `{"Debt":3,"Blitz":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

#### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

#### Infamous Mercenary

ID: `base.InfamousMercenary`; keywords: `{"Debt":3,"Blitz":1,"FirstStrike":1}`.

```text

```

### Acceptance tests
Verify all Red records lack printed and text-granted Trample, non-Red records unchanged, all costs and stats preserved, 227 records and 21 Transform links retained. Remove obsolete runtime keyword registrations and grant triggers for the seven cards; preserve ordinary combat and external grants. No runtime code changes or gameplay testing in this design commit.


---

## Omen — Blue & Green Removal Spells: Implementation Specification



> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](#implementation-sections).

**Status:** Design specifications for 26 cards. Java implementations are **not** included; do not change implementation code without explicit authorization.
**Source of truth:** [omen_cards.json](../omen_cards.json). This document specifies eight newly added card records. The database now has 125 cards (8 earlier removal cards plus 18 faction-improvement cards).
**References:** [Omen Rules Reference](../OMEN_Rules_Reference.md), [Card Text Conventions](../OMEN_Card_Text_Conventions.md).

### 1. Card definitions

#### 1. Neural Shutdown

- **ID:** `base.NeuralShutdown`
- **Type:** Fast Action
- **Cost:** `{2}`
- **Knowledge:** `{B}`
- **Card text:**

```text
Deplete target enemy unit.
{B}{B}{B} - Return it to its controller's hand instead.
```

#### 2. Cognitive Suppression

- **ID:** `base.CognitiveSuppression`
- **Type:** Fast Action
- **Cost:** `{3}`
- **Knowledge:** `{B}{B}`
- **Card text:**

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

#### 3. Spatial Displacement

- **ID:** `base.CalculatedErasure`
- **Type:** Action
- **Cost:** `{4}`
- **Knowledge:** `{B}{B}{B}`
- **Card text:**

```text
Return target enemy unit to its controller's hand.
{B}{B}{B}{B}{B} - Put it on top of its controller's deck instead.
```

#### 4. Reality Rejection

- **ID:** `base.RealityRejection`
- **Type:** Action
- **Cost:** `{5}`
- **Knowledge:** `{B}{B}{B}{B}`
- **Card text:**

```text
Return target enemy unit to its controller's hand.
6{B} - Purge that unit instead.
```

#### 5. Predatory Instinct

- **ID:** `base.PredatoryInstinct`
- **Type:** Fast Action
- **Cost:** `{2}`
- **Knowledge:** `{G}`
- **Card text:**

```text
Target allied unit and target enemy unit deal damage equal to their Attack to each other.
If your unit survives, heal 2{H} from it.
```

#### 6. Savage Pounce

- **ID:** `base.SavagePounce`
- **Type:** Fast Action
- **Cost:** `{3}`
- **Knowledge:** `{G}{G}`
- **Card text:**

```text
Target allied unit deals damage equal to its Attack to target enemy unit.
{G}{G}{G} - If that damage kills the enemy unit, give the allied unit +1{A}/+1{H}.
```

#### 7. Natural Selection

- **ID:** `base.NaturalSelection`
- **Type:** Action
- **Cost:** `{4}`
- **Knowledge:** `{G}{G}`
- **Card text:**

```text
Destroy target enemy unit with less Attack than target allied unit.
{G}{G}{G}{G} - If the enemy unit is destroyed this way, give the allied unit +1{A}/+1{H}.
```

#### 8. Apex Predation

- **ID:** `base.ApexPredation`
- **Type:** Action
- **Cost:** `{5}`
- **Knowledge:** `{G}{G}{G}`
- **Card text:**

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

### 2. Integration instructions for the coding agent

1. **Inspect the actual Java engine first.** Read `Server/src/main/java/com/visitor/card/properties/{Playable,Damagable}.java`, `Server/src/main/java/com/visitor/game/parts/{ClientActions,Actions,Combat,Turns,Stack,Events}.java`, and the existing `com.visitor.sets.base` spell implementations.
2. **Implement all eight spell classes**, matching existing constructors (normally `(Game, UUID)`), card types, costs, knowledge thresholds, timing, target predicates, and ephemeral resolution. The JSON and display text do not execute rules automatically.
3. **Use the right speed:** Cantrip is fast; Ritual is slow. Cantrip does not inherently draw a card.
4. **Do not spend knowledge** for upgrades. Knowledge checks are thresholds. The base cost is numeric essence; `{B}` and `{G}` denote persistent knowledge.
5. **Validate targets at announcement** and safely handle target zone changes by resolution. For Green spells require an allied unit and enemy unit in Play, and distinct enemy units where multiple are selected.
6. **Do not confuse damage with combat.** Spell damage should not invoke normal attack/block procedures, Killer, or Trample unless the engine explicitly implements that interaction.
7. **Use zone movement helpers** for bounce, deck-top placement, and purge, preserving correct cleanup, controller, and death-trigger semantics.
8. **Preserve all existing database records.** These eight entries are additive and have no rarity.

### 3. Blue-specific implementation details

#### Neural Shutdown

Base: deplete/exhaust target enemy unit. At three Blue knowledge, **replace** exhaustion with return to controller's hand. Verify the engine's depletion/ready terminology; the upgraded branch must not also exhaust.

#### Cognitive Suppression

Base: apply -3 Attack until end of turn. At four Blue knowledge, **add** a restriction preventing the unit from attacking or blocking during its controller's next turn. This is not equivalent to ordinary depletion: the restriction must survive normal readying and expire at the right boundary. Check whether the engine supports negative temporary Attack modifiers; if not, add a safe modifier API. Clear restriction on leaving Play. Effective Attack is floored at zero.

#### Spatial Displacement

Base: return the enemy unit to its controller's hand. At five Blue knowledge, replace the destination with the **top of its controller's deck**. Verify `Deck.putToTop` ordering and use correct lifecycle cleanup. Do not return to hand before moving to deck.

#### Reality Rejection

Base: return the enemy unit to hand. At six Blue knowledge, **purge instead**. Purge does not emit death events.

### 4. Green-specific implementation details

#### Predatory Instinct

At resolution snapshot both units' current Attack. Each deals that much damage to the other. This should be simultaneous damage: do not let the first damage application change or prevent the second damage unless the engine's defined semantics require it. Process lethal state and events, then if the allied unit remains alive in Play, heal 2. Test shield absorption, Adapt, and death triggers.

#### Savage Pounce

Allied unit deals damage equal to current Attack; at three Green knowledge grant +1{A}/+1{H} only if that damage kills the enemy.

#### Natural Selection

Compare current Attack values; destroy only if allied Attack is strictly greater. At four Green knowledge grant +1{A}/+1{H} only if destruction succeeds.

#### Apex Predation

Choose one allied unit and up to two **distinct** enemy units. Snapshot allied Attack and deal that amount of spell damage to each chosen enemy. Then heal all damage from the allied unit. Zero enemy targets are legal; heal the allied unit even with zero enemies. Test partial target invalidation and shielded enemies.

### 5. Engine integration risks

| Area | Risk / requirement |
|---|---|
| Exhaust | Map to existing depletion semantics |
| Next-turn lockdown | Explicit temporary attack/block restriction and cleanup |
| -3 Attack | Negative temporary modifier support |
| Return to hand | Correct zone and controller; clean modifiers |
| Deck-top placement | Verify ordering and owner/controller semantics |
| Purge from Play | Correct removal without unintended death effects |
| Mutual damage | Simultaneous damage and event ordering |
| Survival / Adapt | Correct timing after damage and lethal checks |
| Delayed death | Track the intended enemy target through the turn |
| Multi-target spells | Distinct targets and safe partial invalidation |

### 6. Required tests

- Play legality: insufficient essence, insufficient knowledge, wrong speed/phase, wrong initiative, invalid targets.
- Threshold boundaries: below, at, and above each upgrade threshold.
- Blue: exhaustion vs bounce; lockdown expiration; -Attack expiration; bounce vs deck-top vs purge destinations.
- Green: shield absorption, simultaneous damage, Adapt triggers, lethal/nonlethal cases, correct permanent bonuses, and healing.
- Multiple targets: one/two enemies, duplicates, target leaving play, zero-target legality as resolved by the designer.
- Regression: JSON parses, all 107 IDs/names are unique, no rarity fields, old cards unchanged.

### 7. Resolved design decisions

See approved clarifications below.

**Repository publication policy:** The user explicitly authorized publishing this design document and JSON addition. Further implementation changes, commits, or pushes require fresh explicit authorization.


---

## Part II — Faction Improvement Expansion (18 Additional Cards)

These 18 cards address faction gaps: Blue knowledge payoffs (2), Green card advantage and Assets (4), Purple recursion and sacrifice (3), Red aggressive card draw (2), and Yellow defensive infrastructure (7). They are now included in `Guides/omen_cards.json` on `main`, bringing the database to 125 cards. The instructions below are for a coding agent; **do not modify implementation code without separate authorization**.

### Card specifications and implementation notes

#### Phase Disruptor

- ID: `base.PhaseInterceptor`
- Type: Unit — Machine Sentinel
- Cost: `{3}`; knowledge: `{B}{B}`
- Printed stats: 2/3, Shield 0; keywords: none

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

**Implementation:** On entering play target an enemy unit. At four Blue knowledge bounce it INSTEAD of exhausting. Verify whether the engine supports a targeted enters-play trigger and that it does not require a target if no enemies exist.

#### Singularity Manifestation

- ID: `base.SingularityManifestation`
- Type: Unit — Alien Anomaly
- Cost: `{6}`; knowledge: `{B}{B}{B}{B}`
- Printed stats: 5/5, Shield 0; keywords: {"Evasive":1}

```text
6{B} - This unit gains +3{A}/+3{H} and Trample.
```

**Implementation:** Apply a CONTINUOUS +3/+3 and Trample at six Blue knowledge; do not permanently add modifiers repeatedly. Recalculate when controller or knowledge changes. Ensure Evasive is structured.

#### Genetic Reconstruction

- ID: `base.GeneticMemory`
- Type: Action
- Cost: `{2}`; knowledge: `{G}{G}`
- Printed stats: N/A; keywords: none

```text
Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G} - Give that unit card +1{A}/+1{H}.
```

**Implementation:** Return a unit card from discard to hand. At three Green knowledge apply a persistent +1/+1 modifier to that card in hand. Verify that off-battlefield modifiers survive the move and future play.

#### Survival of the Fittest

- ID: `base.SurvivaloftheFittest`
- Type: Action
- Cost: `{3}`; knowledge: `{G}{G}`
- Printed stats: N/A; keywords: none

```text
Reveal the top 4 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G}{G} - Put up to two unit cards into your hand instead.
```

**Implementation:** Reveal top four cards, select one unit, or up to two units at four Green knowledge; bottom the rest in chosen order. Handle fewer than four cards and zero eligible units, and verify deck ordering.

#### Regenerative Chamber

- ID: `base.RegenerativeChamber`
- Type: Asset
- Cost: `{3}`; knowledge: `{G}{G}`
- Printed stats: N/A; keywords: none

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

**Implementation:** Whenever an allied unit survives actual Health damage, heal 1{H} from it; at three Green knowledge give it +1{A}/+0{H}. Fully shield-absorbed damage does not qualify.

#### Evolutionary Crucible

- ID: `base.EvolutionaryCrucible`
- Type: Asset
- Cost: `{4}`; knowledge: `{G}{G}{G}`
- Printed stats: N/A; keywords: none

```text
At the end of your turn, if you control a unit with greater Attack than its printed Attack, draw a card.
```

**Implementation:** At your end step draw once if any allied unit has current Attack above its printed Attack. Temporary Attack buffs count.

#### Grave Retrieval

- ID: `base.GraveRetrieval`
- Type: Action
- Cost: `{2}`; knowledge: `{P}`
- Printed stats: N/A; keywords: none

```text
Return target unit card from your discard pile to your hand. Lose 2{H}.
{P}{P}{P} - Return up to two unit cards instead.
```

**Implementation:** Return one unit from discard to hand and lose 2 health. At three Purple knowledge return up to two instead, but pay health loss once. Confirm target selection counts and ordering.

#### Soul Archivist

- ID: `base.SoulArchivist`
- Type: Unit — Human Necromancer
- Cost: `{4}`; knowledge: `{P}{P}`
- Printed stats: 2/4, Shield 0; keywords: none

```text
The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {2} or less from your discard pile to your hand.
Transform: You return three unit cards from your discard pile to your hand while this unit is in play. Transform into Keeper of the Dead.
```

**Implementation:** Once per turn when ANOTHER allied unit dies, optionally return a unit card costing at most {2} from discard. Do not allow own death to count; handle simultaneous deaths and zone timing.

#### Rite of Revelation

- ID: `base.GreaterSacrifice`
- Type: Action
- Cost: `{3}`; knowledge: `{P}{P}`
- Printed stats: N/A; keywords: none

```text
Additional Cost — Sacrifice an allied unit.
Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.
{P}{P}{P}{P} - Gain 2{H} for each card drawn this way.
```

**Implementation:** Sacrifice as an additional cost, snapshot the sacrificed unit's PRINTED cost, draw min(3, ceil(cost/2)) cards. At four Purple knowledge gain 2 health per card actually drawn. Use created unit printed cost; verify sacrifice event.

#### Combat Supplies

- ID: `base.CombatSupplies`
- Type: Fast Action
- Cost: `{2}`; knowledge: `{R}`
- Printed stats: N/A; keywords: none

```text
Draw a card.
If you attacked with a unit this turn, draw an additional card.
```

**Implementation:** Fast spell: always draw one; draw another if you attacked with a unit this turn. Attack declaration counts even if unit died. Verify attack-history scope across opponent turns.

#### Spoils of War

- ID: `base.SpoilsofWar`
- Type: Action
- Cost: `{3}`; knowledge: `{R}{R}`
- Printed stats: N/A; keywords: none

```text
If your opponent lost {H} this turn, draw 2 cards.
{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead.
```

**Implementation:** Slow spell: only draw if opponent lost HEALTH this turn (shield loss is not health loss). At three Red knowledge draw three instead of two. Verify the engine tracks health loss from damage and other effects.

#### Security Officer

- ID: `base.SecurityOfficer`
- Type: Unit — Human Guardian
- Cost: `{2}`; knowledge: `{Y}`
- Printed stats: 1/3, Shield 1; keywords: {"Vigilance":1}

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

**Implementation:** Printed 1/3 Shield 1, structured Vigilance. No additional text. Test that shield refresh and vigilance operate normally.

#### Shield Technician

- ID: `base.ShieldTechnician`
- Type: Unit — Human Engineer
- Cost: `{3}`; knowledge: `{Y}{Y}`
- Printed stats: 2/3, Shield 1; keywords: none

```text
When this unit enters play, give another allied unit 1{S}.
Transform: You grant a total of at least 5{S} to other allied units while this unit is in play. Transform into Barrier Engineer.
```

**Implementation:** On entry give Shield 1 to ANOTHER allied unit. Verify targeting if no other unit exists. Granted Shield is permanent.

#### Aegis Commander

- ID: `base.AegisCommander`
- Type: Unit — Human Commander
- Cost: `{5}`; knowledge: `{Y}{Y}{Y}`
- Printed stats: 3/5, Shield 2; keywords: {"Vigilance":1}

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

**Implementation:** Other allied units currently with Shield gain +1/+1 continuously. Recalculate as shields appear/disappear; never stack permanent buffs. Require positive current Shield.

#### Defense Network

- ID: `base.DefenseNetwork`
- Type: Asset
- Cost: `{3}`; knowledge: `{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

**Implementation:** At start of your turn give an allied unit Shield 1. Handle empty board and specify whether the shield is permanent or temporary.

#### Combat Intelligence Center

- ID: `base.CommandCenter`
- Type: Asset
- Cost: `{4}`; knowledge: `{Y}{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

**Implementation:** First time each turn a shielded allied unit is dealt damage, draw. Determine whether shield-absorbed hits count, and whether shield condition is checked before or after damage.

#### Emergency Resupply

- ID: `base.EmergencyResupply`
- Type: Fast Action
- Cost: `{2}`; knowledge: `{Y}`
- Printed stats: N/A; keywords: none

```text
Draw a card.
If you control a unit with Shield, draw an additional card.
```

**Implementation:** Fast spell draw one, plus one if you control a unit with Shield on resolution. Require positive current Shield.

#### Strategic Reinforcements

- ID: `base.StrategicReinforcements`
- Type: Action
- Cost: `{4}`; knowledge: `{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
Mobilize 2.
Search your deck for a unit card with cost {3} or less, reveal it, and put it into your hand. Then shuffle your deck.
```

**Implementation:** Search deck for unit cost at most {3}, reveal, put into hand, shuffle; then give up to two distinct allied units Shield 1. On no match continue independent effects and shuffle; granted Shield is permanent.

### Implementation requirements

1. Use the actual Java rules engine: `Playable`, `Damagable`, `Events`, `Turns`, `Actions`, `ClientActions`, `Player`, and existing card classes. JSON text does not execute rules.
2. Use the card type's speed (Cantrip fast; Ritual slow; units/assets slow), legal targeting and stack resolution. Knowledge thresholds never spend knowledge. Essence costs remain numeric JSON fields.
3. Preserve all 107 existing records. New records use unique IDs, species/job subtypes for units, structured combat keywords, no rarities.
4. Test both sides of each knowledge threshold, end-of-turn resets, target disappearance, shield absorption, temporary/permanent stats, discard/deck/hand zone moves, and once-per-turn trigger ordering.
5. Verify no unexpected infinite draw, shield, sacrifice, or recursion loops. Run regression tests before implementing the cards in Java.

### Resolved design decisions

See approved clarifications below. Unspecified Shield duration is permanent.

### Scope boundary

This document provides **implementation instructions only**. No Java or other implementation code was modified as part of this update. Future changes and pushes require explicit user approval.


### Approved design clarifications applicable to this guide

#### Damage, shields and statistics
- Damage triggers require actual Health damage; fully shield-absorbed damage does not qualify. Shield conditions mean positive current Shield. Temporary shields increase current Shield only and expire at end of turn; unspecified duration remains permanent.
- Effective Attack is floored at zero. Evolutionary Crucible compares current Attack with printed Attack, including temporary bonuses. Singularity Manifestation continuously recalculates its knowledge-dependent bonus and Trample.

#### Removal and targeting
- Cognitive Suppression clears on leaving Play. Savage Pounce and Precision Detonation reward only kills caused by their own damage. Natural Selection grants its upgraded bonus only if destruction succeeds. Apex Predation may select zero enemy units and heal its allied target.
- Units with targeted entry abilities may be played without legal entry targets; skip the targeted effect. Mandatory triggers without legal targets are skipped. Purge is not death. For partially invalid targets resolve remaining legal targets and independent effects.

#### Insight, Forecast and knowledge
- Lock Insight cost when play is accepted and paid. Snapshot knowledge before the card begins resolving; use that snapshot for its conditional upgrades, including entry effects of that play. Continuous knowledge effects remain continuously recalculated. Synaptic Symbiote counts its own entry knowledge gain.
- Printed Forecast requires successful play resolution, not direct creation. Blood Price loses zero Health for a costless Tome. Failed deck searches continue independent effects and shuffle if instructed.

#### Debt
- Incur printed Debt on successful resolution, before Forecast and ordinary effects. Cancelled or fully target-invalidated cards incur no Debt. Direct creation incurs no Debt; free play still incurs Debt. Any available essence, including temporary essence, may repay.
- Turn start: refresh essence, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

#### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


### Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](#implementation-sections).

#### Synaptic Symbiote

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

#### Regenerative Chamber

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

#### Defense Network

ID: `base.DefenseNetwork`. Cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

#### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


### Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](#implementation-sections).

#### Genetic Reconstruction

ID: `base.GeneticMemory`; type: Action; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G} - Give that unit card +1{A}/+1{H}.
```

Mandatory selection if any unit revealed; no selection if none. Apply lasting modifier to selected instance in hand.

#### Combat Intelligence Center

ID: `base.CommandCenter`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

Positive current shield transitions to zero due to damage; qualifies even if unit dies; no trigger for expiry or voluntary removal.

#### Security Officer

ID: `base.SecurityOfficer`; type: Unit Human Guardian; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Vigilance":1,"Transform":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

Track both routes independently; count all actual shield absorption including temporary shields; lethal checks first.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

#### Neural Shutdown

```text
Deplete target enemy unit.
{B}{B}{B} - Return it to its controller's hand instead.
```

#### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

#### Predatory Instinct

```text
Target allied unit and target enemy unit deal damage equal to their Attack to each other.
If your unit survives, heal 2{H} from it.
```

#### Phase Disruptor

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

#### Regenerative Chamber

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

#### Spoils of War

```text
If your opponent lost {H} this turn, draw 2 cards.
{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead.
```


---

## Omen — Multicolor Card Implementation Guide



> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](#implementation-sections).

**Scope:** 45 new two-faction cards (five for each of nine combinations), comprising 18 original designs and 27 additional designs. The existing ten Purple/Red hybrids are preserved. The database now contains **170 cards**. **No Java implementation code was modified.**

**Source of truth:** [omen_cards.json](../omen_cards.json) on the `main` branch. See [rules reference](../OMEN_Rules_Reference.md), [text conventions](../OMEN_Card_Text_Conventions.md), and [hybrid ideas](../multicolor_design_ideas.md).

### Design constraints

- These cards deliberately **reuse existing effects**: knowledge gained, permanent +Attack/+Health, temporary buffs, Blitz, Vigilance, shields, card draw, damage, sacrifice, death events, purge, healing, and attack history. No new named keyword mechanics are introduced.
- Mixed knowledge requirements are **conjunctive** and are not paid. Essence costs are numeric in JSON; displayed costs use `{N}`. Knowledge thresholds use repeated symbols.
- Cantrip means fast spell, Ritual slow spell, and Units/Assets are ordinarily slow. Cantrip does not automatically draw.
- Permanent Shield replenishes at the start of its controller's turn; temporary Shield expires at turn end. A card's printed shield is recorded in `printedStats`.
- The Java engine, not the JSON card text, implements gameplay. Coding agent should inspect actual APIs and existing cards before implementation.
- **User constraint:** Do not modify any implementation code unless separately authorized. This guide describes intended implementation for another coding agent only.

### Card-by-card specifications

#### 1. Synaptic Symbiote

- **ID:** `base.SynapticSymbiote`
- **Type:** Unit — Mutant Researcher
- **Cost:** `{2}`; **knowledge:** `{B}{G}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

**Interaction and implementation intent:** Knowledge gain becomes biological growth; once-per-turn cap.

#### 2. Directed Evolution

- **ID:** `base.DirectedEvolution`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{B}{B}{G}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

**Interaction and implementation intent:** Blue card selection and Green permanent growth; upgraded buff replaces base.

#### 3. Mnemonic Reclaimer

- **ID:** `base.MnemonicReclaimer`
- **Type:** Unit — Human Necromancer
- **Cost:** `{3}`; **knowledge:** `{B}{P}{P}`
- **Printed stats:** 2/3, Shield 0
- **Structured keywords:** none

```text
The first time each turn another allied unit dies, gain {B}.
```

**Interaction and implementation intent:** Purple death creates Blue knowledge, capped once per turn.

#### 4. Forbidden Autopsy

- **ID:** `base.ForbiddenAutopsy`
- **Type:** Action
- **Cost:** `{2}`; **knowledge:** `{B}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Additional Cost — Sacrifice an allied unit.
Gain {B}. Draw a card.
{B}{B}{P}{P} - Draw an additional card.
```

**Interaction and implementation intent:** Sacrifice triggers Covenant and gains Blue knowledge; cost occurs before resolution.

#### 5. Overclocked Raider

- **ID:** `base.OverclockedRaider`
- **Type:** Unit — Human Raider
- **Cost:** `{3}`; **knowledge:** `{B}{R}`
- **Printed stats:** 3/2, Shield 0
- **Structured keywords:** {"Blitz":1}

```text
Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.
```

**Interaction and implementation intent:** Knowledge turns Blitz into a stronger aggressive attack.

#### 6. Precision Detonation

- **ID:** `base.CombustionFormula`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{B}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead. If that damage kills the unit, draw a card.
```

**Interaction and implementation intent:** Red removal scales through Blue knowledge and card advantage.

#### 7. Predictive Shielding

- **ID:** `base.PredictiveShielding`
- **Type:** Asset
- **Cost:** `{3}`; **knowledge:** `{B}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever you gain knowledge, give target allied unit 1{S} until end of turn.
```

**Interaction and implementation intent:** Knowledge gain powers temporary Yellow protection; capped.

#### 8. Defensive Calculation

- **ID:** `base.DefensiveCalculation`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{B}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit 2{S} until end of turn. Draw a card.
{B}{B}{Y}{Y} - Give it 3{S} instead.
```

**Interaction and implementation intent:** Yellow protection plus Blue card advantage; upgraded shield replaces base.

#### 9. Corpse Assimilator

- **ID:** `base.CorpseGrafter`
- **Type:** Unit — Mutant Scavenger
- **Cost:** `{3}`; **knowledge:** `{G}{P}`
- **Printed stats:** 2/3, Shield 0
- **Structured keywords:** none

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

**Interaction and implementation intent:** Death becomes Green growth, no novel keyword.

#### 10. Recycled Biomass

- **ID:** `base.RecycledBiomass`
- **Type:** Action
- **Cost:** `{2}`; **knowledge:** `{G}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Purge target unit card from your discard pile. Give target allied unit +2{A}/+2{H}.
{G}{G}{P}{P} - Draw a card.
```

**Interaction and implementation intent:** Purple graveyard consumption pays for Green evolution.

#### 11. Frenzied Mutation

- **ID:** `base.FrenziedMutation`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{G}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit +2{A}/+0{H} and Blitz until end of turn.
If that unit deals attack damage to a player this turn, give it +1{A}/+1{H}.
```

**Interaction and implementation intent:** Red combat pressure turns into Green lasting growth.

#### 12. Riotborn Predator

- **ID:** `base.RiotbornPredator`
- **Type:** Unit — Mutant Berserker
- **Cost:** `{3}`; **knowledge:** `{G}{R}{R}`
- **Printed stats:** 3/2, Shield 0
- **Structured keywords:** {"Blitz":1,"Trample":1}

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

**Interaction and implementation intent:** Each qualifying attack damage event to the opposing player grants lasting growth; Blitz supports aggression. No entry bonus.

#### 13. Armored Survivor

- **ID:** `base.ArmoredSurvivor`
- **Type:** Unit — Mutant Guardian
- **Cost:** `{3}`; **knowledge:** `{G}{Y}`
- **Printed stats:** 2/3, Shield 1
- **Structured keywords:** none

```text
Whenever this unit survives damage, give it +1{A}/+1{H}.
```

**Interaction and implementation intent:** Permanent Shield supports survival and adaptation.

#### 14. Adaptive Bulwark

- **ID:** `base.AdaptiveBulwark`
- **Type:** Asset
- **Cost:** `{3}`; **knowledge:** `{G}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
At the start of your turn, give target allied unit 1{S} until end of turn.
{G}{G}{Y}{Y} - Heal 2{H} from that unit.
```

**Interaction and implementation intent:** Yellow protects, Green heals; temporary shield avoids excessive stacking.

#### 15. Fallen Guardian

- **ID:** `base.FallenGuardian`
- **Type:** Unit — Human Guardian
- **Cost:** `{2}`; **knowledge:** `{P}{Y}`
- **Printed stats:** 2/2, Shield 1
- **Structured keywords:** none

```text
When this unit dies, give another allied unit 2{S} until end of turn.
```

**Interaction and implementation intent:** Purple death triggers Yellow protection.

#### 16. Memorial Ward

- **ID:** `base.MemorialWard`
- **Type:** Asset
- **Cost:** `{3}`; **knowledge:** `{P}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

**Interaction and implementation intent:** Death provides a temporary defensive shield, capped.

#### 17. Vanguard Captain

- **ID:** `base.VanguardCaptain`
- **Type:** Unit — Human Commander
- **Cost:** `{3}`; **knowledge:** `{R}{Y}`
- **Printed stats:** 3/3, Shield 0
- **Structured keywords:** {"Vigilance":1}

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

**Interaction and implementation intent:** Red attacks with Yellow tactical protection.

#### 18. Covering Fire

- **ID:** `base.CoveringFire`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{R}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal 2 damage to target enemy unit. Give target allied unit 1{S} until end of turn.
{R}{R}{Y}{Y} - Deal 3 damage instead.
```

**Interaction and implementation intent:** Red removal combined with Yellow shielding.

### Engineering requirements

#### 1. Card registration and schema

Create a Java card implementation only after separate permission. Use the established base-set constructor/registration conventions. Preserve the existing 125 records and append the 18 records with unique IDs. Keep `rarity` absent. Do not convert numeric `knowledgeRequirements` into textual symbol arrays. Test that cards can be studied and played using the correct timing and knowledge gates.

#### 2. Event timing and triggers

- **Synaptic Symbiote:** Entry gains `{B}`; its knowledge-gained trigger may observe its own entry gain. Decide whether that is intended (current text permits it). Do not cap permanent growth per turn.
- **Mnemonic Reclaimer / Corpse Assimilator / Memorial Ward:** Count **another** allied unit dying, not the source itself. First-time triggers must reset each turn. Death event ordering and deferred deregistration require testing.
- **Riotborn Predator:** Query the current turn's attack history at battlefield entry, not whether an attacker is still in Play.
- **Frenzied Mutation:** Track the specifically buffed unit until turn end. Apply permanent growth only if it deals attack damage to a player, not merely attacks. A copied or zone-changed unit should not inherit a stale watcher.
- **Overclocked Raider / Vanguard Captain:** Check attack timing and attacking-target legality. The latter's other attacking allied unit may not exist; specify whether its trigger simply does nothing.
- **Predictive Shielding:** Each knowledge-gained event qualifies. Confirm target selection timing and behavior if no allied units exist.

#### 3. Zone movement, costs, and damage

- **Forbidden Autopsy:** Sacrifice is an additional cost and must produce a sacrifice event. Gain `{B}` only on resolution. Check the upgraded draw threshold at the normal resolution timing; do not use the newly gained knowledge to bypass the card's initial play requirements.
- **Recycled Biomass:** Purge a unit card from the caster's discard pile as an effect, then grant a permanent +2/+2 to an allied unit. Verify the purge does not count as a death. If either target disappears, apply engine-consistent partial resolution.
- **Precision Detonation / Covering Fire:** Use spell damage rather than combat damage; shields absorb damage first. Precision Detonation rewards only a kill caused by its damage.
- **Directed Evolution:** Upgrade replaces the +1/+1 with +2/+2; draw one card regardless of threshold.
- **Defensive Calculation:** Upgrade replaces Shield 2 with Shield 3, but draw remains.
- **Adaptive Bulwark:** Shield 1 is temporary. The knowledge upgrade **adds** healing, not a replacement.

#### 4. Shields and continuous state

- **Armored Survivor:** Shield-only absorption may not emit a damage event in the current engine. The growth trigger should fire only when the unit actually survives a qualifying damage event; fully absorbed damage does not qualify.
- **Fallen Guardian / Memorial Ward / Vanguard Captain:** Shields granted are temporary, expire at turn end, and should not raise printed or replenishing shield maximum.
- **Vanguard Captain:** Vigilance is a structured keyword and should not be duplicated in card text.

#### 5. Automated tests

1. Database: 143 total cards, 18 new cards, no duplicate names/IDs, no rarities, valid two-subtype Units, preserved 125 old records.
2. Mixed knowledge: require both colors; fail at one symbol below either requirement, succeed at exact threshold; upgrades never consume knowledge.
3. Timing: Cantrip fast, Ritual slow, Units/Assets slow; target and controller legality; no unintended Cantrip draw.
4. Trigger caps: once-per-turn knowledge and death triggers; simultaneous deaths; new turn resets; zone change cleanup.
5. Damage: shields, lethal damage, player health loss, attack damage vs spell damage, temporary vs permanent buffs.
6. Sacrifice/purge: additional-cost payment and events, discard zone targets, no unintentional death trigger from purging.
7. Attack history: attacked earlier this turn, attacked and died, attack blocked, and attack damage reaching player.
8. Upgrades: base and upgraded branches at exact knowledge threshold, replacement vs additive effects.
9. No Java implementation changes included in this design-data commit.

### Resolved design questions

See approved clarifications below.

Do not silently invent missing engine rules. Document discrepancies and request a design decision before implementation.


---

## Part II — 27 Additional Multicolor Cards

These cards add three more designs to each of the nine two-faction combinations other than Purple/Red. Each package now has five cards, usually including a low-cost Unit, a mid-cost Spell, and a higher-cost Asset or Unit payoff. The designs use existing mechanics only; **no implementation code has been changed**.

### New card specifications

#### 1. Neurogenetic Cultivator

- **ID:** `base.NeurogeneticCultivator`
- **Type:** Unit — Mutant Scientist
- **Cost:** `{3}`; **knowledge:** `{B}{G}{G}`
- **Printed stats:** 2/3, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, gain {B}.
{B}{B}{G}{G} - Give another allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Blue acquisition fuels Green growth; explicit threshold on entry.

#### 2. Evolutionary Insight

- **ID:** `base.EvolutionaryInsight`
- **Type:** Action
- **Cost:** `{2}`; **knowledge:** `{B}{G}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Draw a card. Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Draw an additional card.
```

**Design / implementation intent:** A small permanent buff and card advantage, scaling with combined knowledge.

#### 3. Genome Archive

- **ID:** `base.GenomeArchive`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{B}{B}{G}{G}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Knowledge-to-growth engine with once-per-turn cap; requires an allied unit.

#### 4. Grave Scholar

- **ID:** `base.GraveScholar`
- **Type:** Unit — Human Scholar
- **Cost:** `{2}`; **knowledge:** `{B}{P}`
- **Printed stats:** 1/3, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, you may purge a unit card from your discard pile. If you do, gain {B}.
```

**Design / implementation intent:** Purple discard-pile use produces Blue knowledge.

#### 5. Postmortem Analysis

- **ID:** `base.NecroticInquiry`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{B}{P}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Return target unit card from your discard pile to your hand. Draw a card.
{B}{B}{P}{P} - Gain {B}.
```

**Design / implementation intent:** Purple recursion plus Blue draw and optional knowledge progression.

#### 6. Thanatology Laboratory

- **ID:** `base.SoulResearchFacility`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{B}{B}{P}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
The first time each turn another allied unit dies, draw a card.
```

**Design / implementation intent:** Death powers Blue card advantage; capped once per turn.

#### 7. Tactical Data Runner

- **ID:** `base.TacticalDataRunner`
- **Type:** Unit — Human Scout
- **Cost:** `{2}`; **knowledge:** `{B}{R}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** {"Blitz":1}

```text
Whenever this unit deals attack damage to a player, gain {B}.
```

**Design / implementation intent:** Red's attack connects to Blue's permanent knowledge gain.

#### 8. Ballistic Analysis

- **ID:** `base.CalculatedAssault`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{B}{R}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```

**Design / implementation intent:** Blue card advantage combined with Red removal; upgraded damage replaces base.

#### 9. Warhead Drone

- **ID:** `base.AcceleratedWarhead`
- **Type:** Unit — Machine Artillerist
- **Cost:** `{4}`; **knowledge:** `{B}{B}{R}{R}`
- **Printed stats:** 3/3, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, deal 2 damage to target enemy unit.
{B}{B}{B}{R}{R} - Deal 4 damage instead.
```

**Design / implementation intent:** Knowledge scales Red's damage; battlefield unit payoff.

#### 10. Shield Systems Analyst

- **ID:** `base.ShieldSystemsAnalyst`
- **Type:** Unit — Human Engineer
- **Cost:** `{2}`; **knowledge:** `{B}{Y}`
- **Printed stats:** 1/3, Shield 1
- **Structured keywords:** none

```text
When this unit enters play, gain {B}.
```

**Design / implementation intent:** Shielded unit supports Yellow's board while accelerating Blue knowledge.

#### 11. Contingency Matrix

- **ID:** `base.ContingencyMatrix`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{B}{B}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit 2{S} until end of turn. Draw a card.
{B}{B}{Y}{Y} - Draw an additional card.
```

**Design / implementation intent:** Defense plus knowledge-scaling draw.

#### 12. Predictive Defense Grid

- **ID:** `base.KnowledgeBastion`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{B}{B}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

**Design / implementation intent:** Knowledge triggers stronger temporary protection.

#### 13. Carrion Mutator

- **ID:** `base.CarrionMutator`
- **Type:** Unit — Mutant Scavenger
- **Cost:** `{2}`; **knowledge:** `{G}{P}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, you may purge a unit card from your discard pile. If you do, give this unit +1{A}/+1{H}.
```

**Design / implementation intent:** Uses Purple dead resources for Green growth.

#### 14. Ancestral Tissue

- **ID:** `base.AncestralTissue`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{G}{G}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Return target unit card from your discard pile to your hand. Give target allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Recursion and growth in one spell.

#### 15. Necrobiotic Reactor

- **ID:** `base.DeathfedGrowth`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{G}{G}{P}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Death-to-growth engine; cap and targeting.

#### 16. Rageborn Mutant

- **ID:** `base.RiotMutant`
- **Type:** Unit — Mutant Raider
- **Cost:** `{2}`; **knowledge:** `{G}{R}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** {"Blitz":1}

```text
When this unit enters play, if you attacked with a unit this turn, give it +1{A}/+1{H}.
```

**Design / implementation intent:** Low-curve attacker rewards aggression with permanent growth.

#### 17. Feral Assault

- **ID:** `base.FeralAssault`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{G}{G}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Target allied unit deals damage equal to its Attack to target enemy unit.
{G}{G}{R}{R} - Give the allied unit +1{A}/+1{H} if the enemy unit dies from this damage.
```

**Design / implementation intent:** Unit-based removal with upgraded growth from combat-style predation.

#### 18. Combat Adaptation

- **ID:** `base.WarbornEvolution`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{G}{G}{R}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.
```

**Design / implementation intent:** Red attacks fuel Green growth; once per turn.

#### 19. Living Rampart

- **ID:** `base.LivingRampart`
- **Type:** Unit — Mutant Guardian
- **Cost:** `{2}`; **knowledge:** `{G}{Y}`
- **Printed stats:** 1/3, Shield 1
- **Structured keywords:** none

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

**Design / implementation intent:** Shields enable survival; Green healing helps hold the board.

#### 20. Reinforced Tissue

- **ID:** `base.ReinforcedTissue`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{G}{G}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit 2{S} until end of turn. Give it +1{A}/+1{H}.
```

**Design / implementation intent:** Yellow temporary protection plus Green growth.

#### 21. Reactive Bioarmor

- **ID:** `base.BastionEvolution`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{G}{G}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit survives damage, give it +0{A}/+1{H}.
```

**Design / implementation intent:** Damage survival drives growth; test shield-absorbed damage.

#### 22. Funeral Sentinel

- **ID:** `base.FuneralSentinel`
- **Type:** Unit — Human Sentinel
- **Cost:** `{2}`; **knowledge:** `{P}{Y}`
- **Printed stats:** 2/3, Shield 1
- **Structured keywords:** none

```text
When this unit dies, return target unit card with cost {1} or less from your discard pile to your hand.
```

**Implementation intent:** Death-triggered recursion of a unit with printed cost at most 1. Skip if no legal target; revalidate at resolution. No play or draw event.

#### 23. Final Tribute

- **ID:** `base.LastingTribute`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{P}{P}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Additional Cost — Sacrifice an allied unit.
Give up to two other allied units 2{S} until end of turn. Draw a card.
```

**Design / implementation intent:** Sacrifice for Yellow protection and modest Purple value.

#### 24. Reliquary of the Fallen

- **ID:** `base.SanctuaryofRemains`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{P}{P}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.
```

**Design / implementation intent:** Death creates defense and sustain; capped.

#### 25. Shielded Skirmisher

- **ID:** `base.ShieldedSkirmisher`
- **Type:** Unit — Human Soldier
- **Cost:** `{2}`; **knowledge:** `{R}{Y}`
- **Printed stats:** 2/2, Shield 1
- **Structured keywords:** {"Blitz":1}

```text
Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.
```

**Design / implementation intent:** Aggression and protection, low-cost support.

#### 26. Coordinated Barrage

- **ID:** `base.CoordinatedBarrage`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{R}{R}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.
Each attacking allied unit gains 1{S} until end of turn.
```

**Design / implementation intent:** Red removal paired with Yellow tactical protection.

#### 27. Forward Command

- **ID:** `base.ForwardCommand`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{R}{R}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.
```

**Design / implementation intent:** Attack-triggered defensive formation without a new keyword.

### Implementation guidance for the additional 27 cards

#### Shared requirements

- Use the actual Java card classes and rules engine conventions as documented in [OMEN_Rules_Reference.md](../OMEN_Rules_Reference.md). JSON is declarative, not executable. The user has **not** authorized modifying implementation code.
- Each hybrid card requires both knowledge colors. Knowledge requirements are minimums, not paid. Additional threshold effects use repeated symbols and `instead` to replace base effects.
- Cantrip spells are fast, Rituals slow. Blitz and other combat keywords are structured in `keywords` and should not be duplicated in text.
- At turn start, after the first turn, the incoming player draws **one** card. This matters for evaluating card advantage.
- All temporary shields expire at end of turn; permanent +1/+1 modifiers persist. Printed shields regenerate according to engine rules.

#### Knowledge-gain triggers (Blue/Green, Blue/Purple, Blue/Red, Blue/Yellow)

- **Neurogenetic Cultivator / Shield Systems Analyst:** Entering play grants `{B}`. Cultivator's upgraded growth is part of the entering-play ability and should use a knowledge check at resolution. Test whether knowledge gained by its own entry can satisfy the threshold.
- **Genome Archive / Predictive Defense Grid:** Listen to knowledge-gained events. Limit to the first trigger each turn per Asset. Select a legal allied unit at resolution; handle no eligible unit without a crash. Archive gives a permanent +1/+1; Bastion grants temporary Shield 2.
- **Grave Scholar:** Purging from the caster's discard pile is optional. Gain `{B}` only if a unit card is actually purged. Purge is not death.
- **Postmortem Analysis:** Return one unit from discard and draw one card. At `{B}{B}{P}{P}`, also gain `{B}`. Return-to-hand zone handling must clean up state appropriately.
- **Tactical Data Runner:** Gain `{B}` only for attack damage to a player, not damage to units or spell damage. Check damage event source and attack-damage flag.
- **Warhead Drone:** Deal 2 damage on entry, upgraded to 4 at `{B}{B}{B}{R}{R}`. The upgrade replaces the base damage. If no enemy unit exists, allow entry and skip the targeted effect.

#### Draw, damage, and removal (Blue/Green, Blue/Red, Blue/Yellow, Green/Red)

- **Evolutionary Insight:** Draw one and permanently buff a target ally; upgraded threshold adds another draw. Handle ally target disappearing before resolution.
- **Ballistic Analysis:** Damage target enemy unit for 2, upgraded to 4, and draw a card in either branch. Use spell-damage API and account for shield absorption.
- **Contingency Matrix:** Grant temporary Shield 2 and draw a card, upgraded to an additional draw. Ensure shield expires at end of turn.
- **Feral Assault:** Allied unit deals its current Attack as spell damage to enemy unit. At `{G}{G}{R}{R}`, if that damage kills the enemy, permanently buff the allied unit. Unlike Savage Pounce, the condition explicitly says 'dies from this damage'; check death processing and shield mitigation.
- **Coordinated Barrage:** Deal 3 spell damage to an enemy unit and give an allied unit temporary Shield 1. Both targets are required unless engine allows partial target resolution.

#### Death, recursion, and sacrifice (Green/Purple, Purple/Yellow)

- **Carrion Mutator:** Optional purge of a unit card from discard on entry; permanent growth only when purge succeeds.
- **Ancestral Tissue:** Return a unit from discard and permanently buff a currently allied unit. Requires two legal targets in different zones.
- **Necrobiotic Reactor / Reliquary of the Fallen:** First time each turn another allied unit dies, select a living ally. Necrobiotic Reactor grants permanent +1/+1; Sanctuary grants temporary Shield 2 and 1 health to controller. Once-per-turn cap resets on turn change.
- **Funeral Sentinel:** On own death, shield another ally. Trigger source may already be in discard; select among survivors.
- **Final Tribute:** Sacrifice an allied unit as an additional cost, then grant up to two **other** allied units temporary Shield 2 and draw a card. Distinguish sacrifice from generic destruction. The sacrificed unit must not be a valid shield target.

#### Attacks, shield survival, and growth (Green/Red, Green/Yellow, Red/Yellow)

- **Rageborn Mutant:** Entry checks whether any allied unit attacked this turn, even if no longer in Play; grant permanent +1/+1.
- **Combat Adaptation:** The first time each turn an allied unit deals attack damage to a player, grant it permanent +1/+1. If it leaves Play before the trigger resolves, do not buff a stale object.
- **Living Rampart / Reactive Bioarmor:** 'Survives damage' requires unit alive in Play after damage/death processing. Fully shield-absorbed damage may not emit the expected event; flag this for the rules designer rather than changing engine behavior silently.
- **Reinforced Tissue:** Grant temporary Shield 2 and permanent +1/+1 to the same target ally. Test order and expiration.
- **Shielded Skirmisher / Forward Command:** On attack, give **another attacking allied unit** temporary Shield 1 or 2. If there is no other attacker, do nothing; do not allow self-targeting. Attack events must occur early enough for shields to matter in combat.

### Required automated tests

1. **Data validation:** 170 total cards, 27 newly appended, 143 preexisting records unchanged, no duplicate IDs/names, no rarities, two-subtype units, valid knowledgeRequirements.
2. **Mixed knowledge gates:** each color separately insufficient; both sufficient; extra knowledge upgrades. No knowledge consumption.
3. **Play speed:** fast Cantrips, slow Rituals, slow Units/Assets. Target legality and initiative.
4. **Trigger timing:** entering-play knowledge gains, knowledge triggers once per turn, attack-damage triggers, first death triggers, and turn reset.
5. **Damage and shields:** shield-absorbed vs health damage, shield expiration, permanent buffs, death from damage vs delayed death.
6. **Zones:** purge from discard, return to hand, modifiers in Play, source leaves zone before effect.
7. **Sacrifice:** additional-cost sacrifice emits correct event; other target restrictions and partial resolution.
8. **Regression:** previously existing cards and the 18 earlier hybrids behave unchanged.

### Outstanding design questions

- Should shield-only absorbed damage count as 'surviving damage' for Living Rampart and Reactive Bioarmor?
- Do cards that say 'when this unit enters play, deal damage to target' require an enemy to enter, or may the ability fail harmlessly?
- Can death-triggered cards target surviving allies when the battlefield is empty?
- Should temporary Shield and +1/+1 be applied before or after drawing cards where effects are combined?
- How does the engine track first-time-per-turn attack damage when multiple attacks connect simultaneously?

**Implementation boundary:** This commit contains only card data and implementation guidance. No Java source files were changed.


### Approved design clarifications applicable to this guide

#### Damage, shields and statistics
- Damage triggers require actual Health damage; fully shield-absorbed damage does not qualify. Shield conditions mean positive current Shield. Temporary shields increase current Shield only and expire at end of turn; unspecified duration remains permanent.
- Effective Attack is floored at zero. Evolutionary Crucible compares current Attack with printed Attack, including temporary bonuses. Singularity Manifestation continuously recalculates its knowledge-dependent bonus and Trample.

#### Removal and targeting
- Cognitive Suppression clears on leaving Play. Savage Pounce and Precision Detonation reward only kills caused by their own damage. Natural Selection grants its upgraded bonus only if destruction succeeds. Apex Predation may select zero enemy units and heal its allied target.
- Units with targeted entry abilities may be played without legal entry targets; skip the targeted effect. Mandatory triggers without legal targets are skipped. Purge is not death. For partially invalid targets resolve remaining legal targets and independent effects.

#### Insight, Forecast and knowledge
- Lock Insight cost when play is accepted and paid. Snapshot knowledge before the card begins resolving; use that snapshot for its conditional upgrades, including entry effects of that play. Continuous knowledge effects remain continuously recalculated. Synaptic Symbiote counts its own entry knowledge gain.
- Printed Forecast requires successful play resolution, not direct creation. Blood Price loses zero Health for a costless Tome. Failed deck searches continue independent effects and shuffle if instructed.

#### Debt
- Incur printed Debt on successful resolution, before Forecast and ordinary effects. Cancelled or fully target-invalidated cards incur no Debt. Direct creation incurs no Debt; free play still incurs Debt. Any available essence, including temporary essence, may repay.
- Turn start: refresh essence, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

#### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


### Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](#implementation-sections).

#### Corpse Assimilator

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

#### Riotborn Predator

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

#### Armored Survivor

```text
Whenever this unit survives damage, give it +1{A}/+1{H}.
```

#### Predictive Shielding

```text
Whenever you gain knowledge, give target allied unit 1{S} until end of turn.
```

#### Predictive Defense Grid

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

#### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

#### Combat Adaptation

```text
Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.
```

#### Necrobiotic Reactor

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

#### Reliquary of the Fallen

```text
Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.
```

#### Forward Command

```text
Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.
```

#### Genome Archive

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

#### Synaptic Symbiote

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

#### Living Rampart

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

#### Reactive Bioarmor

```text
Whenever an allied unit survives damage, give it +0{A}/+1{H}.
```


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

#### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

#### Genome Archive

ID: `base.GenomeArchive`. Cost: 5; knowledge: `{"BLUE":2,"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

#### Necrobiotic Reactor

ID: `base.DeathfedGrowth`. Cost: 5; knowledge: `{"GREEN":2,"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```


### Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](#implementation-sections).

#### Predictive Defense Grid

ID: `base.KnowledgeBastion`; type: Asset; cost: 4; knowledge: `{"BLUE":2,"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

One trigger per completed Forecast inspecting at least one card, not per inspected card.

#### Corpse Assimilator

ID: `base.CorpseGrafter`; type: Unit Mutant Scavenger; cost: 3; knowledge: `{"GREEN":1,"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

All three activation costs paid on acceptance; purge is not death.

#### Memorial Ward

ID: `base.MemorialWard`; type: Asset; cost: 3; knowledge: `{"PURPLE":1,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

Skip if no legal target; no frequency cap.

#### Coordinated Barrage

ID: `base.CoordinatedBarrage`; type: Fast Action; cost: 3; knowledge: `{"RED":2,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.
Each attacking allied unit gains 1{S} until end of turn.
```

Count distinct surviving allied units that attacked this turn at resolution; shields only to currently attacking allied units.

#### Vanguard Captain

ID: `base.VanguardCaptain`; type: Unit Human Commander; cost: 3; knowledge: `{"RED":1,"YELLOW":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Vigilance":1}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

Retain Vigilance; no shield grant.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

#### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

#### Directed Evolution

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

#### Overclocked Raider

```text
Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.
```

#### Adaptive Bulwark

```text
At the start of your turn, give target allied unit 1{S} until end of turn.
{G}{G}{Y}{Y} - Heal 2{H} from that unit.
```

#### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

#### Ballistic Analysis

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```

#### Living Rampart

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

#### Shielded Skirmisher

```text
Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.
```


### Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

#### Vanguard Captain

ID: `base.VanguardCaptain`; keywords: `{}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```


---

## Omen — Approved mechanical review corrections



### Riotborn Predator
ID base.RiotbornPredator. Preserve cost {3}, knowledge {G}{R}{R}, stats 3/2, shield 0 and subtypes. Keywords Blitz and Trample. Replace entry effect with:
```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```
Count positive attack damage to the opposing player, including Trample spillover, not direct damage or Killer damage to units. No per-turn cap; apply lasting bonus after lethal checks if still in Play. Preserve Rageborn Mutant unchanged.

### Protective Field
ID base.ProtectiveField. Preserve Fast, cost and requirements.
```text
Target allied unit gains 1{S} until end of turn.
{Y}{Y} - That unit gains 1{S} instead.
```
Snapshot knowledge before resolution. Base grants temporary current shield only; upgraded branch replaces base with lasting 1 shield, using ordinary permanent shield semantics. Do not grant both.

### Ammo Factory
ID base.AmmoFactory. Preserve cost and requirements.
```text
At the start of your turn, create an Explosive Shot in your hand.
```
Trigger only at controller's turn start, after approved refresh, Debt and normal draw sequence. Create a fresh base.ExplosiveShot in hand; no draw event, no deck mutation, normal hand rules apply.

### Funeral Sentinel
ID base.FuneralSentinel. Cost {2}, knowledge {P}{Y}, stats 2/3, shield 1, no keywords. Preserve Human Sentinel subtypes.

```text
When this unit dies, return target unit card with cost {1} or less from your discard pile to your hand.
```

On death return a legal unit card with printed cost at most 1 from your discard pile to hand. Skip if no legal target; revalidate at resolution. This is neither drawing nor playing. Test eligible and ineligible targets, empty discard and target invalidation.

### Unchanged
Interdiction and Prohibit intentionally remain distinct cost/knowledge variants.

### Tests
Verify every qualifying damage event, no entry bonus, no growth on lethal damage or non-attack damage; temporary versus lasting shield and replacement rather than addition; Ammo Factory only on own turn, exactly one creation per trigger and no draw event. Preserve all 228 records and unrelated cards. No implementation code changes authorized.


### Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](#implementation-sections).

#### Riotborn Predator

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```


---

## Omen — Frequency restriction review implementation



Approved design changes supersede earlier card specifications and frequency guards. The authoritative JSON is the source of truth. Preserve all other card fields, Transform progression conditions, effect magnitude limits and ordinary timing rules.

### Fleshbound Colossus

Stable ID: `base.FleshboundColossus`.

```text
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Mutation Inducer

Stable ID: `base.MutationCatalyst`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Corpse Assimilator

Stable ID: `base.CorpseGrafter`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Riotborn Predator

Stable ID: `base.RiotbornPredator`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Armored Survivor

Stable ID: `base.ArmoredSurvivor`.

```text
Whenever this unit survives damage, give it +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Predictive Shielding

Stable ID: `base.PredictiveShielding`.

```text
Whenever you gain knowledge, give target allied unit 1{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Predictive Defense Grid

Stable ID: `base.KnowledgeBastion`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Memorial Ward

Stable ID: `base.MemorialWard`.

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Combat Adaptation

Stable ID: `base.WarbornEvolution`.

```text
Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Necrobiotic Reactor

Stable ID: `base.DeathfedGrowth`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Reliquary of the Fallen

Stable ID: `base.SanctuaryofRemains`.

```text
Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Forward Command

Stable ID: `base.ForwardCommand`.

```text
Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Aegis Marshal

Stable ID: `base.AegisMarshal`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Soul Sculptor

Stable ID: `base.SoulPainter`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Genome Archive

Stable ID: `base.GenomeArchive`.

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Synaptic Symbiote

Stable ID: `base.SynapticSymbiote`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### The Prime Organism

Stable ID: `base.ThePrimeOrganism`.

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### The Perfect Organism

Stable ID: `base.ThePerfectOrganism`.

```text
Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Regenerative Chamber

Stable ID: `base.RegenerativeChamber`.

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Living Rampart

Stable ID: `base.LivingRampart`.

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Reactive Bioarmor

Stable ID: `base.BastionEvolution`.

```text
Whenever an allied unit survives damage, give it +0{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Pact Keeper

Stable ID: `base.PactKeeper`.

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Exalted Pactkeeper

Stable ID: `base.PactAscendant`.

```text
Whenever you incur Debt, Forecast 2. Gain 2{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

### Retained restrictions

- Cognitive Director
- Cognitive Converter
- Quantum Reactor
- Predictive Research Lab
- The Bloodworks
- Soul Archivist
- Keeper of the Dead
- Combat Intelligence Center
- Mnemonic Reclaimer
- Thanatology Laboratory
- Neural Ascendant
- Reality Shaper

### Acceptance tests
Test repeated qualifying events in the same turn, actual Health damage rather than shield-only absorption, combat-only healing for Living Rampart, knowledge snapshots, temporary shield expiration, sacrifice and death interactions, attack damage attribution, and Debt incurrence (not repayment). Pact Keeper and Exalted Pactkeeper trigger on each incurrence with reduced Health gains. Preserve Transform progress and its distinct-turn conditions. Test loops and resource interactions; report balance concerns rather than silently restoring caps. No runtime changes authorized.


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Reality Shaper

ID: `base.RealityShaper`. Cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Insight":1,"Evasive":1}`.

```text
When this unit enters play, gain {B}. Forecast 1.
The first time each turn you play another card with Insight, draw a card.
```

#### Quantum Reactor

ID: `base.QuantumReactor`. Cost: 5; knowledge: `{"BLUE":4}`; stats: `null`; keywords: `{}`.

```text
At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.
The first time each turn you play a card with Insight, draw a card.
```

#### Mutation Inducer

ID: `base.MutationCatalyst`. Cost: 4; knowledge: `{"GREEN":3}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
```

#### Soul Sculptor

ID: `base.SoulPainter`. Cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

#### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

#### Genome Archive

ID: `base.GenomeArchive`. Cost: 5; knowledge: `{"BLUE":2,"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

#### Necrobiotic Reactor

ID: `base.DeathfedGrowth`. Cost: 5; knowledge: `{"GREEN":2,"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```


#### Quantum Reactor — latest approved balance adjustment

Cost 5; gain temporary essence equal to min(2, floor(Blue knowledge / 3)) at the start of your turn. Preserve the existing once-per-turn Insight draw ability. This supersedes earlier resource-generation specifications.


### Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](#implementation-sections).

#### Combat Intelligence Center

ID: `base.CommandCenter`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

Positive current shield transitions to zero due to damage; qualifies even if unit dies; no trigger for expiry or voluntary removal.

#### Predictive Defense Grid

ID: `base.KnowledgeBastion`; type: Asset; cost: 4; knowledge: `{"BLUE":2,"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

One trigger per completed Forecast inspecting at least one card, not per inspected card.

#### Corpse Assimilator

ID: `base.CorpseGrafter`; type: Unit Mutant Scavenger; cost: 3; knowledge: `{"GREEN":1,"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

All three activation costs paid on acceptance; purge is not death.

#### Memorial Ward

ID: `base.MemorialWard`; type: Asset; cost: 3; knowledge: `{"PURPLE":1,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

Skip if no legal target; no frequency cap.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### The Prime Organism

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

#### Regenerative Chamber

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

#### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

#### Living Rampart

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```


### Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](#implementation-sections).

#### Aegis Marshal

ID: `base.AegisMarshal`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":3,"health":4,"shield":2}`; keywords: `{"Vigilance":1,"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

#### Combat Intelligence Center

ID: `base.CommandCenter`; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{"Command":1}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```


### Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

#### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```


---

## Omen — Approved balance patch implementation



32 existing records revised and Aerial Raider removed (227 records remain). Latest JSON supersedes all earlier conflicting specifications. Preserve stable IDs, unrelated fields and all approved mechanics. No implementation code changes in this commit.

#### Junior Researcher

ID: `base.JuniorResearcher`. cost: 1; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
```

#### Experimental Drone

ID: `base.ExperimentalDrone`. cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Forecast":1,"Transform":1}`.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

#### Predictive Drone

ID: `base.PredictiveDrone`. cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Evasive":1,"Forecast":2}`.

```text
At the start of your turn, Forecast 1.
```

#### Reality Architect

ID: `base.RealityArchitect`. cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":3,"health":4,"shield":0}`; keywords: `{"Insight":1,"Transform":1}`.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

#### Reality Shaper

ID: `base.RealityShaper`. cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Insight":1,"Evasive":1}`.

```text
When this unit enters play, gain {B}. Forecast 1.
The first time each turn you play another card with Insight, draw a card.
```

#### Parallax Entity

ID: `base.ParallaxEntity`. cost: 7; knowledge: `{"BLUE":4}`; stats: `{"attack":6,"health":6,"shield":0}`; keywords: `{"Evasive":1,"Insight":2}`.

```text
When this unit enters play, draw a card for each {B}{B} you have, up to 3 cards.
```

#### Quantum Reactor

ID: `base.QuantumReactor`. cost: 5; knowledge: `{"BLUE":4}`; stats: `null`; keywords: `{}`.

```text
At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.
The first time each turn you play a card with Insight, draw a card.
```

#### Quantum Engineer

ID: `base.QuantumEngineer`. cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

#### Carrion Feeder

ID: `base.CarrionFeeder`. cost: 1; knowledge: `{"GREEN":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Harvest":1}`.

```text
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

#### Regenerative Mutant

ID: `base.RapidRegenerator`. cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

#### Flesh Harvester

ID: `base.FleshHarvester`. cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Harvest":1}`.

```text
Harvest: Whenever another allied unit dies, heal 1{H} from another allied unit. Give that unit +1{A}/+0{H}.
```

#### Mutation Inducer

ID: `base.MutationCatalyst`. cost: 4; knowledge: `{"GREEN":3}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
```

#### Apex Predation

ID: `base.ApexPredation`. cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

#### Mortuary Artist

ID: `base.Necropainter`. cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Transform":1}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Transform: You sacrifice three allied units while this unit is in play. Transform into Soul Sculptor.
```

#### Soul Sculptor

ID: `base.SoulPainter`. cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

#### Mortuary Reanimator

ID: `base.Ressurrector`. cost: 5; knowledge: `{"PURPLE":3}`; stats: `{"attack":1,"health":8,"shield":0}`; keywords: `{"Deadly":1}`.

```text
Whenever an allied non-Zombie unit dies, if it has more than 0{H}, create a Zombie.
```

#### Ravenous Vampire

ID: `base.RavenousVampire`. cost: 6; knowledge: `{"PURPLE":3}`; stats: `{"attack":6,"health":6,"shield":0}`; keywords: `{"Drain":1,"Evasive":1}`.

```text
Whenever this unit deals attack damage to your opponent, create 2 Bats.
```

#### Zombie Amalgam

ID: `base.ZombieAmalgam`. cost: 3; knowledge: `{"PURPLE":2}`; stats: `{"attack":4,"health":4,"shield":0}`; keywords: `{"Decay":1,"Trample":1}`.

```text
When this unit dies, create 2 Zombies with Decay.
```

#### Creditor of Souls

ID: `base.CreditorofSouls`. cost: 4; knowledge: `{"PURPLE":3}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Debt":4,"Drain":1,"Trample":1}`.

```text
When this unit enters play, your opponent loses 3{H} and you gain 3{H}.
```

#### Troop Carrier

ID: `base.DeploymentTruck`. cost: 3; knowledge: `{"RED":2}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Blitz":1}`.

```text
When this unit dies, create 2 Stormtroopers.
```

#### Notorious Raiders

ID: `base.NotoriousRaiders`. cost: 1; knowledge: `{"RED":2}`; stats: `{"attack":2,"health":2,"shield":0}`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

#### Veteran Hit Team

ID: `base.VeteranHitTeam`. cost: 2; knowledge: `{"RED":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"FirstStrike":1}`.

```text
Whenever this unit attacks, deal 2 damage to your opponent.
```

#### All or Nothing

ID: `base.BorrowedVictory`. cost: 3; knowledge: `{"RED":3}`; stats: `null`; keywords: `{"Debt":4}`.

```text
Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.
```

#### Aegis Prime

ID: `base.OptimalPrimo`. cost: 6; knowledge: `{"YELLOW":4}`; stats: `{"attack":5,"health":5,"shield":4}`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

#### Mobile Fortress

ID: `base.Fortress`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

#### Mobile Citadel

ID: `base.Citadel`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

#### Defense Network

ID: `base.DefenseNetwork`. cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

#### Synaptic Symbiote

ID: `base.SynapticSymbiote`. cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

#### Genome Archive

ID: `base.GenomeArchive`. cost: 5; knowledge: `{"BLUE":2,"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

#### Necrobiotic Reactor

ID: `base.DeathfedGrowth`. cost: 5; knowledge: `{"GREEN":2,"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

#### Crimson Warmonger

ID: `base.CrimsonWarmonger`. cost: 6; knowledge: `{"PURPLE":2,"RED":3}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Blitz":1}`.

```text
Whenever another allied unit dies, deal 1 damage to your opponent.
When this unit dies, create 2 Stormtroopers.
```

### Removed card

Remove Aerial Raider (`base.SkyMarcher`) from active card registries, deck construction and generation pools; update client/archive and report existing saved decks containing it rather than silently replacing it. Do not reuse its ID. Historical rename mappings may retain the ID for migration only.

### Implementation details and tests

Mortuary Reanimator triggers only for allied non-Zombie unit deaths with more than 0 Health at the death checkpoint, including created non-Zombies that qualify. Preserve the original positive Health predicate; enemy deaths and deaths at zero or negative Health do not qualify. Exclude Zombie units; verify the runtime representation of Zombie identity (name, ID, subtype) before implementation and request clarification if these disagree. Do not assume the exclusion prevents all sacrifice loops: test other token replacement chains and simultaneous deaths, including source death under ordinary event rules. Ravenous Vampire creates exactly two Bats per qualifying positive attack damage event to opponent. Mutation Inducer requires actual Health damage from combat and survival. Quantum Engineer grants two temporary essence without threshold upgrade. Fortress/Citadel pay one essence plus depletion. Defense Network uses Mobilize 1, or Mobilize 2 at four Yellow knowledge. Preserve transformed costs, progress and modifiers; no new frequency caps. Test all changed stats, cost gates, Insight discounts, shield expiry, token counts, death attribution, and 21 valid Transform pairs. Aerial Raider removal supersedes the proposed essence cap. Run regression and matchup tests after implementation authorization.


#### Quantum Reactor — latest approved balance adjustment

Cost 5; gain temporary essence equal to min(2, floor(Blue knowledge / 3)) at the start of your turn. Preserve the existing once-per-turn Insight draw ability. This supersedes earlier resource-generation specifications.


### Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](#implementation-sections).

#### Mobile Fortress

ID: `base.Fortress`; type: Unit Machine Defender; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

Count actual shield grants from its own resolved ability to other allied units only.

#### Quantum Engineer

ID: `base.QuantumEngineer`; type: Unit Human Technician; cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

Forecast after essence gain; preserve existing activation rules.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Flesh Harvester

```text
Harvest: Whenever another allied unit dies, heal 1{H} from another allied unit. Give that unit +1{A}/+0{H}.
```

#### Notorious Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
```


### Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](#implementation-sections).

#### Defense Network

ID: `base.DefenseNetwork`; cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

#### Aegis Prime

ID: `base.OptimalPrimo`; cost: 6; knowledge: `{"YELLOW":4}`; stats: `{"attack":5,"health":5,"shield":4}`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

#### Mobile Citadel

ID: `base.Citadel`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```


### Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

#### Aegis Prime

ID: `base.OptimalPrimo`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

#### Aegis High Commander

ID: `base.AegisHighCommander`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```


### Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Crimson Warmonger

ID: `base.CrimsonWarmonger`; keywords: `{"Blitz":1}`.

```text
Whenever another allied unit dies, deal 1 damage to your opponent.
When this unit dies, create 2 Stormtroopers.
```

#### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```


---

## Omen — Card display-name migration



### Scope
Apply the 67 approved display-name changes below. Stable IDs, transformInto links, costs, stats, keywords, types and gameplay remain unchanged. The separate mechanical issues identified during the naming review are not approved mechanical changes and must not be fixed as part of this migration.

### Mapping

| Stable ID | Old display name | New display name |
|---|---|---|
| base.AirBlaster | Air Blaster | Repulsion Drone |
| base.OptimalPrimo | Optimal Primo | Aegis Prime |
| base.OutofCommision | Out of Commision | Marked for Death |
| base.Ressurrector | Ressurrector | Mortuary Reanimator |
| base.DarkPhonebook | Dark Phonebook | Anatomy of the Dead |
| base.Naturality | Naturality | Biological Engineering |
| base.PersonalRelations | Personal Relations | Principles of Adaptation |
| base.MysticalMixology | Mystical Mixology | The Book of Blood |
| base.EndlessSkies | Endless Skies | Systems Engineering |
| base.DestructiveLeadership | Destructive Leadership | Biology of Warfare |
| base.Prick | Prick | Cheap Shot |
| base.InfuseLife | Infuse Life | Blood Communion |
| base.Disassemble | Disassemble | Forced Withdrawal |
| base.Prefire | Prefire | Incendiary Doctrine |
| base.AcceleratedWarhead | Accelerated Warhead | Warhead Drone |
| base.LastingTribute | Lasting Tribute | Final Tribute |
| base.ImmortalMutant | Immortal Mutant | Undying Mutant |
| base.KnowledgeHarvester | Knowledge Harvester | Cognitive Converter |
| base.CognitiveOverseer | Cognitive Overseer | Cognitive Director |
| base.EnergyConversion | Essence Conversion | Cognitive Transduction |
| base.KnowledgeOverload | Knowledge Overload | Neural Overload |
| base.CalculatedErasure | Calculated Erasure | Spatial Displacement |
| base.PhaseInterceptor | Phase Interceptor | Phase Disruptor |
| base.ResearchLaboratory | Prediction Laboratory | Predictive Research Lab |
| base.MutationCatalyst | Mutation Catalyst | Mutation Inducer |
| base.GeneticMemory | Genetic Memory | Genetic Reconstruction |
| base.ExperimentalSerum | Experimental Serum | Mutagenic Serum |
| base.RecoveredAberration | Recovered Aberration | Reconstituted Specimen |
| base.RapidRegenerator | Rapid Regenerator | Regenerative Mutant |
| base.TransformYourself | Transform Yourself | Theories of Mutation |
| base.Necropainter | Necropainter | Mortuary Artist |
| base.SoulPainter | Soul Painter | Soul Sculptor |
| base.Reanimator | Reanimator | Reanimation Chamber |
| base.Contagion | Contagion | Mass Extinction |
| base.EternalSpawn | Eternal Spawn | Deathless Spawn |
| base.GreaterSacrifice | Greater Sacrifice | Rite of Revelation |
| base.PactAscendant | Pact Ascendant | Exalted Pactkeeper |
| base.BlitzRobbers | Blitz Robbers | Shock Raiders |
| base.DeploymentTruck | Deployment Truck | Troop Carrier |
| base.SkyMarcher | Sky Marcher | Aerial Raider |
| base.TacticalGenius | Tactical Genius | Field Tactician |
| base.FireAtWill | Fire At Will | Firing Line |
| base.FlameStrike | Flame Strike | Incendiary Strike |
| base.FlameSweep | Flame Sweep | Scorched Earth |
| base.EmergencyOverdrive | Emergency Overdrive | Emergency Reserve |
| base.BorrowedVictory | Borrowed Victory | All or Nothing |
| base.Drone | Drone | Recon Drone |
| base.Fortress | Fortress | Mobile Fortress |
| base.Citadel | Citadel | Mobile Citadel |
| base.Banish | Banish | Interdiction |
| base.ShieldBarrage | Shield Barrage | Barrier Discharge |
| base.MassUpgrade | Mass Upgrade | Combat Retrofit |
| base.CommandCenter | Command Center | Combat Intelligence Center |
| base.PathofEnlightenment | Path of Enlightenment | Doctrine of Order |
| base.NecroticInquiry | Necrotic Inquiry | Postmortem Analysis |
| base.SoulResearchFacility | Soul Research Facility | Thanatology Laboratory |
| base.CombustionFormula | Combustion Formula | Precision Detonation |
| base.CalculatedAssault | Calculated Assault | Ballistic Analysis |
| base.KnowledgeBastion | Knowledge Bastion | Predictive Defense Grid |
| base.CorpseGrafter | Corpse Grafter | Corpse Assimilator |
| base.DeathfedGrowth | Deathfed Growth | Necrobiotic Reactor |
| base.RiotMutant | Riot Mutant | Rageborn Mutant |
| base.WarbornEvolution | Warborn Evolution | Combat Adaptation |
| base.BastionEvolution | Bastion Evolution | Reactive Bioarmor |
| base.GravefrontRecruiter | Gravefront Recruiter | Gravefront Summoner |
| base.LastCredit | Last Credit | Desperate Bargain |
| base.SanctuaryofRemains | Sanctuary of Remains | Reliquary of the Fallen |

### Coding agent instructions
- Inspect Server card constructors and registries, Client card data and display logic, Website card archive, deck import/export, tests and artwork lookup. Update display names and explicit name references using the mapping, not global substring replacement. Preserve stable IDs and class names unless separately authorized. Resolve creation and transformation by stable ID. Do not rename unrelated cards containing words such as Drone or Fortress.
- Inventory existing artwork before moving files. Migrate name-based PNG paths and references to the new display names where assets exist; preserve artwork content and avoid overwriting collisions. Update external artwork sync mappings and caches as needed. Missing art must be reported, not invented. Prefer ID-based lookup where supported. Maintain legacy name aliases for imports if needed; never change saved stable IDs.
- Update all runtime card descriptions to match the authoritative JSON, including Tome creation and Transform destination names. Check grammar around renamed cards and preserve mechanics. Do not implement the separate balance or wording issues from the review without approval.
- Test all 228 records, 67 renamed cards, 21 Transform links, all Tome creation targets, old deck imports, artwork lookup, server/client serialization and website display. Verify no gameplay fields changed. No runtime or artwork changes are included in this design commit.


### Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](#implementation-sections).

#### Regenerative Mutant

ID: `base.RapidRegenerator`. Cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

#### Mutation Inducer

ID: `base.MutationCatalyst`. Cost: 4; knowledge: `{"GREEN":3}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
```

#### Mortuary Artist

ID: `base.Necropainter`. Cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Transform":1}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Transform: You sacrifice three allied units while this unit is in play. Transform into Soul Sculptor.
```

#### Soul Sculptor

ID: `base.SoulPainter`. Cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

#### Mortuary Reanimator

ID: `base.Ressurrector`. Cost: 5; knowledge: `{"PURPLE":3}`; stats: `{"attack":1,"health":8,"shield":0}`; keywords: `{"Deadly":1}`.

```text
Whenever an allied non-Zombie unit dies, if it has more than 0{H}, create a Zombie.
```

#### Troop Carrier

ID: `base.DeploymentTruck`. Cost: 3; knowledge: `{"RED":2}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Blitz":1}`.

```text
When this unit dies, create 2 Stormtroopers.
```

#### All or Nothing

ID: `base.BorrowedVictory`. Cost: 3; knowledge: `{"RED":3}`; stats: `null`; keywords: `{"Debt":4}`.

```text
Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.
```

#### Aegis Prime

ID: `base.OptimalPrimo`. Cost: 6; knowledge: `{"YELLOW":4}`; stats: `{"attack":6,"health":6,"shield":4}`; keywords: `{"Trample":1,"Vigilance":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

#### Mobile Fortress

ID: `base.Fortress`. Cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

#### Mobile Citadel

ID: `base.Citadel`. Cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

#### Necrobiotic Reactor

ID: `base.DeathfedGrowth`. Cost: 5; knowledge: `{"GREEN":2,"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

Aerial Raider (`base.SkyMarcher`) is retired from the active database; historical references are migration-only.


### Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](#implementation-sections).

#### Neural Overload

ID: `base.KnowledgeOverload`; type: Action; cost: 4; knowledge: `{"BLUE":3}`; stats: `null`; keywords: `{"Forecast":1}`.

```text
Return target enemy unit to its controller's hand.
{B}{B}{B}{B}{B} - Put that unit on top of its controller's deck instead.
```

Printed Forecast resolves before ordinary effects; knowledge snapshot determines replacement.

#### Genetic Reconstruction

ID: `base.GeneticMemory`; type: Action; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G} - Give that unit card +1{A}/+1{H}.
```

Mandatory selection if any unit revealed; no selection if none. Apply lasting modifier to selected instance in hand.

#### Blood Communion

ID: `base.InfuseLife`; type: Fast Action; cost: 2; knowledge: `{"PURPLE":1}`; stats: `null`; keywords: `{}`.

```text
Additional Cost — Sacrifice an allied unit.
Gain {H} equal to the sacrificed unit's remaining Health. Draw 2 cards.
```

Capture remaining Health immediately before sacrifice; preserve Fast and cost 2.

#### Reanimation Chamber

ID: `base.Reanimator`; type: Asset; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit without the Bat subtype dies, create a Bat and lose 1{H}.
```

Check subtype at death, not name or ID.

#### Incendiary Doctrine

ID: `base.Prefire`; type: Asset; cost: 3; knowledge: `{"RED":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit attacks, deal 1 damage to your opponent.
```

One trigger per attacking unit; no frequency cap.

#### Guardian Drone

ID: `base.AirBlaster`; type: Unit Machine Artillerist; cost: 3; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":2,"shield":2}`; keywords: `{"Vigilance":1}`.

```text

```

No damage immunity or bounce; preserve stable ID and stats.

#### Forced Withdrawal

ID: `base.Disassemble`; type: Fast Action; cost: 2; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Return target allied unit to your hand. Draw a card.
{Y}{Y}{Y} - Mobilize 1.
```

Use approved target invalidation and independent-effect rules.

#### Combat Retrofit

ID: `base.MassUpgrade`; type: Action; cost: 3; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Each allied unit gains 1{S}.
```

Permanent shield grant; ordinary replenishment.

#### Barrier Discharge

ID: `base.ShieldBarrage`; type: Fast Action; cost: 1; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Remove all current shields from target allied unit. Deal damage to target enemy unit equal to the number of shields removed this way.
```

Consume current shields only, preserve permanent maximum; count actual removed shields.

#### Combat Intelligence Center

ID: `base.CommandCenter`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

Positive current shield transitions to zero due to damage; qualifies even if unit dies; no trigger for expiry or voluntary removal.

#### Mobile Fortress

ID: `base.Fortress`; type: Unit Machine Defender; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

Count actual shield grants from its own resolved ability to other allied units only.

#### Predictive Defense Grid

ID: `base.KnowledgeBastion`; type: Asset; cost: 4; knowledge: `{"BLUE":2,"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

One trigger per completed Forecast inspecting at least one card, not per inspected card.

#### Corpse Assimilator

ID: `base.CorpseGrafter`; type: Unit Mutant Scavenger; cost: 3; knowledge: `{"GREEN":1,"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

All three activation costs paid on acceptance; purge is not death.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Shock Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```

#### Mutagenic Serum

```text
Deal 1 damage to a allied unit. If it survives, give it +2{A}/+2{H}.
```

#### Incendiary Strike

```text
Deal damage to any enemy equal to the number of {R} you have.
```

#### Phase Disruptor

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

#### Ballistic Analysis

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```


---

## Omen — Approved mechanical coherence implementation



22 approved redesigns; 227 records and 21 Transform pairs remain. Stable IDs preserved. This guide supersedes earlier conflicting specifications. No runtime changes authorized.

#### Neural Overload

ID: `base.KnowledgeOverload`; type: Action; cost: 4; knowledge: `{"BLUE":3}`; stats: `null`; keywords: `{"Forecast":1}`.

```text
Return target enemy unit to its controller's hand.
{B}{B}{B}{B}{B} - Put that unit on top of its controller's deck instead.
```

Printed Forecast resolves before ordinary effects; knowledge snapshot determines replacement.

#### Genetic Reconstruction

ID: `base.GeneticMemory`; type: Action; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G} - Give that unit card +1{A}/+1{H}.
```

Mandatory selection if any unit revealed; no selection if none. Apply lasting modifier to selected instance in hand.

#### Tissue Transplant

ID: `base.TissueTransplant`; type: Action; cost: 3; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Give target allied unit +2{A}/+2{H}. Heal all damage from it.
{G}{G}{G}{G} - Give it Regenerate 1.
```

Use ordinary keyword stacking rules; count only actual healing.

#### Blood Communion

ID: `base.InfuseLife`; type: Fast Action; cost: 2; knowledge: `{"PURPLE":1}`; stats: `null`; keywords: `{}`.

```text
Additional Cost — Sacrifice an allied unit.
Gain {H} equal to the sacrificed unit's remaining Health. Draw 2 cards.
```

Capture remaining Health immediately before sacrifice; preserve Fast and cost 2.

#### Assassin

ID: `base.Assassin`; type: Unit Human Assassin; cost: 1; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Deadly":1,"Transform":1}`.

```text
Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.
```

Count distinct enemy deaths attributable to allied Deadly combat sources, including Assassin; preserve progress across zones and control changes; lethal checks first.

#### Reanimation Chamber

ID: `base.Reanimator`; type: Asset; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit without the Bat subtype dies, create a Bat and lose 1{H}.
```

Check subtype at death, not name or ID.

#### Barracks

ID: `base.Barracks`; type: Asset; cost: 3; knowledge: `{"RED":1}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.
```

Require two distinct units in a single accepted declaration; do not aggregate declarations.

#### Incendiary Doctrine

ID: `base.Prefire`; type: Asset; cost: 3; knowledge: `{"RED":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit attacks, deal 1 damage to your opponent.
```

One trigger per attacking unit; no frequency cap.

#### Guardian Drone

ID: `base.AirBlaster`; type: Unit Machine Artillerist; cost: 3; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":2,"shield":2}`; keywords: `{"Vigilance":1}`.

```text

```

No damage immunity or bounce; preserve stable ID and stats.

#### Forced Withdrawal

ID: `base.Disassemble`; type: Fast Action; cost: 2; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Return target allied unit to your hand. Draw a card.
{Y}{Y}{Y} - Mobilize 1.
```

Use approved target invalidation and independent-effect rules.

#### Combat Retrofit

ID: `base.MassUpgrade`; type: Action; cost: 3; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Each allied unit gains 1{S}.
```

Permanent shield grant; ordinary replenishment.

#### Barrier Discharge

ID: `base.ShieldBarrage`; type: Fast Action; cost: 1; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Remove all current shields from target allied unit. Deal damage to target enemy unit equal to the number of shields removed this way.
```

Consume current shields only, preserve permanent maximum; count actual removed shields.

#### Combat Intelligence Center

ID: `base.CommandCenter`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

Positive current shield transitions to zero due to damage; qualifies even if unit dies; no trigger for expiry or voluntary removal.

#### Security Officer

ID: `base.SecurityOfficer`; type: Unit Human Guardian; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Vigilance":1,"Transform":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

Track both routes independently; count all actual shield absorption including temporary shields; lethal checks first.

#### Mobile Fortress

ID: `base.Fortress`; type: Unit Machine Defender; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

Count actual shield grants from its own resolved ability to other allied units only.

#### Predictive Defense Grid

ID: `base.KnowledgeBastion`; type: Asset; cost: 4; knowledge: `{"BLUE":2,"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

One trigger per completed Forecast inspecting at least one card, not per inspected card.

#### Corpse Assimilator

ID: `base.CorpseGrafter`; type: Unit Mutant Scavenger; cost: 3; knowledge: `{"GREEN":1,"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

All three activation costs paid on acceptance; purge is not death.

#### Memorial Ward

ID: `base.MemorialWard`; type: Asset; cost: 3; knowledge: `{"PURPLE":1,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

Skip if no legal target; no frequency cap.

#### Coordinated Barrage

ID: `base.CoordinatedBarrage`; type: Fast Action; cost: 3; knowledge: `{"RED":2,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.
Each attacking allied unit gains 1{S} until end of turn.
```

Count distinct surviving allied units that attacked this turn at resolution; shields only to currently attacking allied units.

#### Vanguard Captain

ID: `base.VanguardCaptain`; type: Unit Human Commander; cost: 3; knowledge: `{"RED":1,"YELLOW":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Vigilance":1}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

Retain Vigilance; no shield grant.

#### Quantum Engineer

ID: `base.QuantumEngineer`; type: Unit Human Technician; cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

Forecast after essence gain; preserve existing activation rules.

#### Universal Compendium

ID: `base.UniversalCompendium`; type: Tome; cost: null; knowledge: `{}`; stats: `null`; keywords: `{}`.

```text
Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1.
```

Explicit neutral Tome exception; Forecast after knowledge grant before study completion.

### Migration and acceptance tests

Guardian Drone retains base.AirBlaster; migrate display name, art references and legacy aliases (Air Blaster and Repulsion Drone). Verify all 22 definitions against JSON. Test knowledge snapshots, mandatory selection and empty reveal, lasting hand modifiers, sacrifice Health snapshot, Bat subtype exclusion, single attack declaration, shield depletion including lethal damage, temporary shield absorption, permanent shield replenishment, Forecast completion with empty deck, paid purge activation, distinct surviving attackers versus current combat assignment, and Transform persistence. Preserve all unrelated cards and existing frequency restrictions. Verify engine keyword stacking and event attribution against approved rules; ask user if an unresolved design choice emerges. No gameplay balance or runtime tests performed.


### Approved text normalization overrides

See [normalization implementation](#implementation-sections). Latest text supersedes earlier conflicting specifications.

#### Barracks

```text
At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.
```

#### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```


### Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](#implementation-sections).

#### Guardian Drone

ID: `base.AirBlaster`; cost: 3; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":2,"shield":2}`; keywords: `{"Vigilance":1,"Mobilize":1}`.

```text

```

#### Forced Withdrawal

ID: `base.Disassemble`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Return target allied unit to your hand. Draw a card.
{Y}{Y}{Y} - Mobilize 1.
```

#### Mobile Citadel

ID: `base.Citadel`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

#### Security Officer

ID: `base.SecurityOfficer`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Vigilance":1,"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

#### Aegis Marshal

ID: `base.AegisMarshal`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":3,"health":4,"shield":2}`; keywords: `{"Vigilance":1,"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

#### Combat Intelligence Center

ID: `base.CommandCenter`; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{"Command":1}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```


### Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

#### Guardian Drone

ID: `base.AirBlaster`; keywords: `{"Mobilize":1}`.

```text

```

#### Security Officer

ID: `base.SecurityOfficer`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

#### Vanguard Captain

ID: `base.VanguardCaptain`; keywords: `{}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

#### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```


### Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


---

## Omen — Text normalization implementation



Use allied unit; unit means in play, unit card means outside play. Any enemy means an enemy unit or opposing player. Use {H} for variable Health quantities as well as numeric amounts; Heal N{H} removes damage, not maximum Health. Use Deplete for exhaustion. Use Give for imperative stat changes and gains for declarative effects. Voluntary destruction costs are Sacrifice and emit sacrifice and death events under ordinary rules; destruction effects that are not costs remain unchanged. Create without a destination means in play; explicitly specify hand and other zones. Use When for entry/death and Whenever for repeatable triggers. Knowledge replacements affect only the specified effect, preserving conditions and independent effects.

### Runtime changes

A Soul for A Soul, Blood Ammunition and Bloodfire Demolitionist pay sacrifice costs instead of destruction costs. Capture sacrificed unit Attack before removal for Blood Ammunition. Verify sacrifice and death event delivery exactly once, cost payment before resolution, and cancellation behavior. Preserve non-cost destruction (e.g. Mass Execution and Last Stand). Verify implicit creation enters Play without play or draw events; hand creation stays explicit. Healing icons remove damage only; Deplete maps to existing depletion state. Preserve existing targeting scope, including unspecified selection; no new targeting requirements authorized. Verify knowledge replacements and independent draw effects. Single-stat modifiers retain their original magnitudes and display an explicit zero component.

### Changed card texts

#### A Soul for A Soul (`base.ASoulforASoul`)

```text
Additional Cost — Sacrifice an allied unit.
Destroy target enemy unit.
```

#### Accelerated Mutation (`base.AcceleratedMutation`)

```text
Give a allied unit +1{A}/+2{H}. Heal 2{H} from it.
```

#### Barracks (`base.Barracks`)

```text
At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.
```

#### Shock Raiders (`base.BlitzRobbers`)

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```

#### Blood Ammunition (`base.BloodAmmunition`)

```text
Additional Cost — Sacrifice an allied unit.
Deal damage to any enemy equal to the sacrificed unit's Attack.
```

#### Blood Price (`base.BloodPrice`)

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

#### Bloodfire Demolitionist (`base.BloodfireDemolitionist`)

```text
{1}, Sacrifice another allied unit: Deal 2 damage to any enemy.
```

#### Bonebreaker (`base.Bonebreaker`)

```text
Whenever this unit kills another unit in combat, give it +1{A}/+1{H}.
```

#### Mutagenic Serum (`base.ExperimentalSerum`)

```text
Deal 1 damage to a allied unit. If it survives, give it +2{A}/+2{H}.
```

#### Incendiary Strike (`base.FlameStrike`)

```text
Deal damage to any enemy equal to the number of {R} you have.
```

#### Flesh Harvester (`base.FleshHarvester`)

```text
Harvest: Whenever another allied unit dies, heal 1{H} from another allied unit. Give that unit +1{A}/+0{H}.
```

#### Pitborn Bruiser (`base.PitbornBruiser`)

```text
Whenever this unit survives combat damage, give it +1{A}/+0{H}.
```

#### Puncturing Rounds (`base.PuncturingRounds`)

```text
Target allied unit gains +3{A}/+0{H} until end of turn.
```

#### The Prime Organism (`base.ThePrimeOrganism`)

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

#### Violent Resurrection (`base.ViolentResurrection`)

```text
Purge target unit card from your discard pile. Create a copy of that card. Give it Blitz and Decay.
```

#### Neural Shutdown (`base.NeuralShutdown`)

```text
Deplete target enemy unit.
{B}{B}{B} - Return it to its controller's hand instead.
```

#### Cognitive Suppression (`base.CognitiveSuppression`)

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

#### Predatory Instinct (`base.PredatoryInstinct`)

```text
Target allied unit and target enemy unit deal damage equal to their Attack to each other.
If your unit survives, heal 2{H} from it.
```

#### Phase Disruptor (`base.PhaseInterceptor`)

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

#### Regenerative Chamber (`base.RegenerativeChamber`)

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

#### Spoils of War (`base.SpoilsofWar`)

```text
If your opponent lost {H} this turn, draw 2 cards.
{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead.
```

#### Directed Evolution (`base.DirectedEvolution`)

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

#### Overclocked Raider (`base.OverclockedRaider`)

```text
Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.
```

#### Adaptive Bulwark (`base.AdaptiveBulwark`)

```text
At the start of your turn, give target allied unit 1{S} until end of turn.
{G}{G}{Y}{Y} - Heal 2{H} from that unit.
```

#### Memorial Ward (`base.MemorialWard`)

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

#### Ballistic Analysis (`base.CalculatedAssault`)

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```

#### Living Rampart (`base.LivingRampart`)

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

#### Shielded Skirmisher (`base.ShieldedSkirmisher`)

```text
Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.
```

#### Principles of Prediction (`base.PrinciplesofPrediction`)

```text
Study: Gain {B}. Create a Prediction Terminal.
```

#### Applied Regeneration (`base.AppliedRegeneration`)

```text
Study: Gain {G}. Create an Incubation Pod.
```

#### Incubation Pod (`base.IncubationPod`)

```text
{1}, {Use}: Heal 1{H} from target allied unit.
```

#### Scripture of the Departed (`base.ScriptureoftheDeparted`)

```text
Study: Gain {P}. Create a Bone Altar.
```

#### Urban Warfare Manual (`base.UrbanWarfareManual`)

```text
Study: Gain {R}. Create an Ammunition Cache.
```

#### Civil Defense Protocol (`base.CivilDefenseProtocol`)

```text
Study: Gain {Y}. Create a Shield Station.
```

#### Encyclopedia of Mutations (`base.EncyclopediaofMutations`)

```text
Study: Gain {G}. Create a Mutagenic Serum in your hand.
```

#### Notorious Raiders (`base.NotoriousRaiders`)

```text
Whenever this unit deals attack damage to a player, draw a card.
```


### Approved paired stat modifier convention

All explicit signed Attack/Health modifiers must display both components, Attack first and Health second, including zero components. Examples: `+1{A}/+0{H}`, `+0{A}/+1{H}`, `-3{A}/-0{H}`. This is formatting only: preserve magnitudes, signs, duration and mechanics. Shield grants, healing and stat comparisons are not paired modifiers.


### Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


### Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

#### Puncturing Rounds

ID: `base.PuncturingRounds`; keywords: `{}`.

```text
Target allied unit gains +3{A}/+0{H} until end of turn.
```

#### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```


---

## Omen — Build-around engine card implementation



### Scope

15 approved mono-faction designs, three per faction; 252 total records, 26 Transform pairs. Design data only. No runtime implementation or balance changes to existing cards authorized. Use the authoritative JSON for exact text and stable IDs. No new named keyword; ritual counters are named state, not a keyword. All five new Units use ordinary deployment and all ten Assets use ordinary persistent lifecycle.

### Card specifications and acceptance criteria

#### Recursive Prediction

ID: `base.RecursivePrediction`; type: Asset; cost: 3; knowledge: `{"BLUE":2}`; stats: `null`; keywords: `{}`.

```text
The first time each turn you Forecast, gain {1} this turn for each card you put on the bottom of your deck that way.
```

Expose completed Forecast with the number of inspected cards placed on the bottom, including zero; no hidden identities in public events. Frequency guard applies per source per global turn, even when zero cards are bottomed. Test multiple Forecasts and empty decks.

#### Neural Collective

ID: `base.NeuralCollective`; type: Unit — Human Researcher; cost: 3; knowledge: `{"BLUE":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever you play a card with Insight, give this unit +1{A}/+0{H}.
{B}{B}{B}{B}{B} - Other allied units with Insight gain +1{A}/+1{H}.
```

Observe accepted plays with Insight, not direct creation or resolution. Continuous threshold aura recalculates when knowledge, keywords or zone changes; check lethal after Health loss.

#### Singularity Protocol

ID: `base.SingularityProtocol`; type: Asset; cost: 5; knowledge: `{"BLUE":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn you gain {B}, Forecast 2.
Whenever you play an Action with a printed cost greater than the essence paid to play it, deal 1 damage to target enemy unit.
```

Observe accepted Action plays with actual essence paid, including free plays with zero payment; capture printed cost and payment at acceptance. Target selection and cancellation follow ordinary trigger rules. Test free Actions with positive printed cost and zero-cost Actions.

#### Symbiotic Colony

ID: `base.SymbioticColony`; type: Asset; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit survives damage, heal 1{H} from another target allied unit.
```

Use actual Health damage survived after lethal checks, not shield-only absorption; exclude the damaged unit from target candidates. Test no eligible target.

#### Evolutionary Overseer

ID: `base.EvolutionaryOverseer`; type: Unit — Mutant Scientist; cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit gains permanent Attack, heal 1{H} from it.
The first time each turn another allied unit Transforms, draw a card.
```

Observe positive lasting Attack grants, not temporary buffs or continuous aura recalculation. Observe completed Transform of another allied unit; guard draw once per global turn. Printed Attack changes on Transform do not qualify.

#### Living Ecosystem

ID: `base.LivingEcosystem`; type: Asset; cost: 4; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit dies, give target allied unit +1{A}/+1{H}.
{G}{G}{G}{G}{G} - Allied units with at least 6{A} have Trample.
```

Observe allied death including sacrifice; choose surviving legal target. Continuous Trample aura uses current Attack, recalculates immediately; non-Red source may grant Trample to Red units.

#### Economy of Souls

ID: `base.EconomyofSouls`; type: Asset; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you sacrifice an allied unit, gain {1} this turn.
```

Observe sacrifice event once per sacrificed allied unit, not generic death. Temporary essence expires normally. Test token loops and multiple copies; no new cap approved.

#### Infernal Accountant

ID: `base.InfernalAccountant`; type: Unit — Demon Collector; cost: 3; knowledge: `{"PURPLE":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever you incur Debt, create a Bat.
Whenever you repay Debt, give each allied Bat +1{A}/+1{H}.
```

Observe Debt incurrence and successful repayment separately. Create Bat directly in Play. Emit one event per successful aggregate repayment, not per obligation; do not trigger on failed repayment or zero Debt due.

#### The Endless Funeral

ID: `base.TheEndlessFuneral`; type: Asset; cost: 4; knowledge: `{"PURPLE":3}`; stats: `null`; keywords: `{}`.

```text
Whenever you sacrifice an allied unit, give this Asset a ritual counter.
{Use}, Remove three ritual counters from this Asset: Return target unit card with cost {4} or less from your discard pile to play.
```

Track named ritual counters per Asset instance. Validate target and all costs before mutation; remove exactly three counters and deplete once. Return to Play is not play. Clear ritual counters on leaving Play; re-entry starts at zero. No new global counter policy assumed.

#### War Economy

ID: `base.WarEconomy`; type: Asset; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit deals attack damage to your opponent, gain {2} this turn.
```

Observe positive attack damage to opponent including spillover, not noncombat damage. Once per source per global turn; test off-turn damage and multiple attackers.

#### Insurgent Commander

ID: `base.InsurgentCommander`; type: Unit — Human Commander; cost: 3; knowledge: `{"RED":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit with Blitz enters play, deal 1 damage to your opponent.
Other allied units with Blitz gain +1{A}/+0{H} during your turn.
```

Entry checks Blitz at event; direct creation qualifies, Transform does not. Continuous Attack bonus applies during controller turn only; recalculate on keyword and controller changes.

#### Chain Reaction

ID: `base.ChainReaction`; type: Asset; cost: 4; knowledge: `{"RED":3}`; stats: `null`; keywords: `{}`.

```text
Whenever an Action you control deals damage to an enemy unit, deal 1 damage to your opponent.
Whenever an Action you control kills an enemy unit, create an Explosive Shot in your hand.
```

Preserve Action source identity and controller through damage and lethal events. Trigger once per qualifying damage event and per attributable enemy death; no trigger from the Asset's own damage. Test multi-target Actions, shield-only damage and simultaneous lethal attribution.

#### Barrier Recycling System

ID: `base.BarrierRecyclingSystem`; type: Asset; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn. Draw a card.
```

Expose Shield absorption even when no Health damage event occurs. Trigger once per source per global turn on positive absorption by allied unit; no trigger from player Shield or replenishment.

#### Logistics Coordinator

ID: `base.LogisticsCoordinator`; type: Unit — Human Officer; cost: 3; knowledge: `{"YELLOW":2}`; stats: `{"attack":2,"health":3,"shield":1}`; keywords: `{"Mobilize":1,"Command":1}`.

```text
Whenever another allied unit is readied by Mobilize, give it 1{S} until end of turn.
Command 3: Other allied units gain +0{A}/+1{H}.
```

Printed Mobilize on entry; Command is presence-based. Observe actual ready transition caused by Mobilize, not suppression-counter consumption. Exclude source from reward; temporary Shield expires normally. Continuous Health bonus rechecks lethal.

#### Directorate Headquarters

ID: `base.DirectorateHeadquarters`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{"Command":1}`.

```text
Command 2: At the start of your turn, draw a card.
Command 4: At the end of your turn, Mobilize 2.
Command 6: Allied units gain +2{A}/+2{H}.
```

Asset Command counts all ready allied units. Evaluate triggered thresholds at event and continuous threshold immediately; end-turn Mobilize cannot retroactively satisfy earlier checks. Test start-turn ordering, threshold changes and lethal on aura loss.

### Integration and balance verification

Inspect event payloads, resolution ordering, target validation, continuous modifiers, player resource accounting, AI, serialization and client display. Keep hidden Forecast identities private. Use existing stack and trigger lifecycle; no special bypass. Test multiple copies, controller changes, source departure, cancellation, zone transitions, event attribution and recursion. Stress-test Economy of Souls for unbounded sacrifice loops, Recursive Prediction for excessive essence, Chain Reaction for repeatable ammunition, The Endless Funeral for cheap transformed-unit recursion, and Directorate Headquarters for board lock. Do not silently introduce caps or change approved costs. No gameplay tests performed in this design patch.


### Final approved engine card clarifications

- **Singularity Protocol:** Free Actions qualify when their printed essence cost exceeds zero; compare printed cost against actual essence paid at accepted play, including zero payment. A printed zero-cost Action paid for with zero essence does not qualify.
- **Evolutionary Overseer:** Only positive permanent Attack stat grants qualify for healing. Printed Attack changes on Transform, temporary bonuses and continuous aura recalculations do not qualify. The separate Transform draw trigger remains unchanged.
- **Infernal Accountant:** Emit one successful Debt repayment event per aggregate repayment, regardless of the number of obligations paid. No repayment event on failed payment or when no Debt is due.
- **The Endless Funeral:** Clear ritual counters when the Asset leaves Play. Re-entry starts with zero ritual counters. No change to ordinary counter rules for other cards.

These decisions supersede earlier open questions in the engine card implementation guide. No card text, costs, stats or frequency limits change.

#### Additional acceptance tests

Test free positive-cost versus printed zero-cost Actions; permanent Attack grants versus Transform, temporary buffs and aura changes; repayment of multiple obligations in one aggregate payment versus failure or no Debt; and ritual counter reset on bounce, destruction, purge and re-entry.


---

## Omen — Alternate victory condition implementation



### Scope

Five approved Assets; design only, no runtime changes authorized. Preserve all existing records and mechanics. The JSON is authoritative.


### Approved alternate victory conditions

Five mono-faction Assets introduce alternate victory through 15 Blue knowledge, three transformed allied units each with at least 7 Attack and 7 Health, 20 soul counters, 25 assault counters, or 5 dominion counters respectively. See this guide. Alternate-win triggers resolve without a player response window at their existing event checkpoint; revalidate the condition at settlement and require the same source Asset to remain in Play under the same controller. Named progress counters clear on leaving Play; copies accumulate independently. Ordinary defeat conditions including failed Debt repayment remain applicable. No new structured keyword. Absolute Dominion awards its qualifying counter before evaluating victory, so the fifth qualifying turn can win. The catalogue now contains 257 records and 26 Transform pairs.

### Card specifications

#### The Theory of Everything

ID: `base.TheTheoryofEverything`; cost: 5; knowledge: `{"BLUE":4}`; keywords: `{}`.

```text
At the start of your turn, Forecast 2.
At the end of your turn, if you have at least 15{B}, you win the game.
```

Check current persistent Blue knowledge at end-turn trigger and resolution; Forecast does not itself grant knowledge. Test 14/15/16 and source removal.

#### The Final Evolution

ID: `base.TheFinalEvolution`; cost: 4; knowledge: `{"GREEN":3}`; keywords: `{}`.

```text
Whenever an allied unit Transforms, give it +1{A}/+1{H}.
At the end of your turn, if you control at least three transformed units, each with at least 7{A} and 7{H}, you win the game.
```

Use transformed form identity, including copies, not merely generated-only status; count distinct allied units in Play with current Attack and Health at least seven. Test stat loss, damage, control change, death and Transform bonus. Use current remaining Health; copies of transformed forms qualify.

#### The Great Offering

ID: `base.TheGreatOffering`; cost: 4; knowledge: `{"PURPLE":3}`; keywords: `{}`.

```text
Whenever you sacrifice an allied unit, give this Asset a soul counter.
{1}, {Use}, Sacrifice an allied unit: Forecast 1.
At the end of your turn, if this Asset has at least 20 soul counters, you win the game.
```

Count each actual allied sacrifice once, including activation cost; generic destruction does not qualify. Validate essence, depletion and sacrifice before mutation. Test 19/20/21, multiple copies and zone reset.

#### Total War

ID: `base.TotalWar`; cost: 4; knowledge: `{"RED":3}`; keywords: `{}`.

```text
Whenever an allied unit attacks, give this Asset an assault counter.
Whenever an allied unit dies during your turn, deal 1 damage to your opponent.
At the end of your turn, if this Asset has at least 25 assault counters, you win the game.
```

Count each accepted allied attacking unit declaration once, not damage packets or blockers. Test multi-unit attacks, rejected declarations, death during controller turn and counter reset. Accepted Killer attacks qualify.

#### Absolute Dominion

ID: `base.AbsoluteDominion`; cost: 5; knowledge: `{"YELLOW":3}`; keywords: `{"Command":1}`.

```text
Command 3: At the start of your turn, Mobilize 1.
Command 5: At the end of your turn, give this Asset a dominion counter.
At the end of your turn, if this Asset has at least 5 dominion counters, you win the game.
```

Command counts all ready allied units for Asset source. Snapshot Command 5 at end-turn event. Resolve qualifying counter award before evaluating victory; allow fifth qualifying turn to win. Victory condition is counter total, not a new Command check. Test 4/5 counters, source removal, threshold changes and end-turn ordering.

### Engine integration and acceptance tests

Use the existing authoritative game-end path, stop subsequent mutations after a terminal result, and preserve normal response and cancellation semantics. Track source instance and controller at trigger and revalidate at resolution; a departed and reentered source must not satisfy the old trigger. Test independent copies, counter reset on zone exit, ordinary lethal and Debt defeat, invalidated conditions, opponent responses and simultaneous victory claims. Apply the finalized rulings below; simultaneous terminal victories are a draw. Verify serialization and AI awareness of progress counters and victory triggers. Balance thresholds are approved but not playtested.


### Final approved alternate victory clarifications

- The Final Evolution checks current remaining Health (not maximum Health) and current Attack, each at least 7, for three distinct allied transformed units in Play. Copies of transformed forms qualify even if the copy itself never underwent Transform. Generated-only status alone does not establish eligibility.
- Total War counts accepted Killer attacks as well as ordinary attacking unit declarations, once per attacking allied unit per accepted attack. Damage packets and rejected attacks do not count.
- If both players simultaneously satisfy terminal victory conditions at the same rules checkpoint, the player whose turn it is wins. Sequentially resolved terminal outcomes are not simultaneous; stop processing after the first terminal result. Preserve ordinary defeat conditions and response windows for unrelated effects; alternate-win claims themselves are not respondable. This turn-player tiebreaker supersedes the previously approved simultaneous-draw ruling; it requires no draw outcome in the wire protocol.

These rulings supersede earlier open questions. No printed card text, costs, thresholds or other card definitions change.

#### Additional acceptance tests

Test current Health 6 versus 7 with maximum Health above 7; copied transformed forms versus unrelated generated-only units; accepted and rejected Killer attacks; simultaneous terminal victories awarding the turn player versus sequential resolution, including ordinary defeat interactions.

### Approved EVENT-001 nested-damage transaction ruling (2026-12-09)

**User-approved option A:** If any nested damage operation fails, abort the **entire parent authoritative damage transaction**, not merely the failing child. Restore all affected authoritative match state, including card/player Health and Shield, zone membership and order, combat/death bookkeeping, pending terminal state, and other mutations caused by the parent or descendants. Discard the parent and descendants' staged event facts, trigger captures, recorder/replay writes, network-visible messages and terminal effects. No partial gameplay or outward effect may commit. The rule applies to recursive Trample and other nested damage, including Lifelink, Drain, death, and shield interactions. Preserve existing approved damage calculation, replacement/trigger ordering and nonrespondable alternate-victory checkpoints; do not infer permission to change those semantics. Prevalidate or stage the complete operation and its descendants before one authoritative commit; a caught child failure must poison the parent transaction. Crash-consistent persistence remains deferred. The existing direct mutable `Damagable.receiveDamage` and `Combat.dealDamage` paths are not yet proven to meet this ruling; implementation and real-engine rollback regressions remain required.

### Approved CARDS-001 Zombie subtype, Killer-across-Transform, and Unit activated-ability rulings (2026-12-10)

- **Mortuary Reanimator (`base.Ressurrector`) and Zombie Amalgam (`base.ZombieAmalgam`):** Check `!dead.hasSubtype(CardSubtype.Zombie)` for Mortuary Reanimator's non-Zombie exclusion and add `Zombie` to `base.ZombieAmalgam`'s subtypes (`["Undead", "Zombie", "Amalgam"]`) in `Guides/omen_cards.json` and `ZombieAmalgam.java`.
- **Killer across Transform (`base.AlphaPredator` → `base.ApexPredator`):** Preserve once-per-battlefield-entry `Killer` usage state across Transform. Since Transform does not start a new battlefield entry, if `Alpha Predator` already used `Killer` during its current entry, `Apex Predator` cannot activate `Killer` again until it leaves and re-enters Play; if unused before Transform, `Apex Predator` can activate `Killer` once.
- **Unit activated abilities (`Slow` timing and deployment-turn `{Use}` eligibility):** Default Unit activated abilities to **Slow** timing unless explicitly Fast (matching Assets and `Killer`). Deployment sickness restricts only attacking, so ready Units can activate `{Use}` abilities on the turn they enter Play without `Blitz`.


