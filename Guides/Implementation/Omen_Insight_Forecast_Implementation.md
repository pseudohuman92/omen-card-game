# Omen — Insight and Forecast implementation guide

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](Omen_Action_Fast_Implementation.md).

## Scope

Migrate Research to Insight and Forecast. This document is a specification only; no implementation code is changed by this commit. Obtain separate authorization before implementing or publishing code. Preserve ordinary studying, Tomes, knowledge, essence, and unrelated cards. Stable ID base.ResearchLaboratory remains for Predictive Research Lab.

### Insight N — Parallax (Blue)

Numbered keyword. Reduce the essence cost by one for each Blue knowledge above the printed Blue requirement, capped at N and floored at zero. Knowledge is not spent. Use the playing player's knowledge at announcement; lock payment on acceptance. Preserve other play gates and additional costs.

### Forecast N — Parallax (Blue) and Covenant (Purple)

Numbered keyword. Privately inspect up to N cards from the top of your deck. Put any number on the bottom and the rest on top in any order. Printed Forecast resolves once on successful card resolution before ordinary effects; conditional and activated Forecast occurs at its instruction. No implicit draw, discard, shuffle or knowledge gain. Empty decks require no action. Cancelled cards do not Forecast. Direct creation in Play does not trigger printed Forecast.

Research is retired from intended gameplay; legacy server paths remain until the coding agent implements the migration.

## Server migration

Inspect Card.Keyword, Studiable, Playable, ClientActions, card constructors, protocol/client consumers, saved decks and tests. Remove Research counters, study branch, play gate, same-turn exception and obsolete effects. Do not remove unrelated names/subtypes. Register Insight and Forecast as numbered. Use a single effective-cost calculation for legality, payment and display; never mutate printed cost. Test temporary essence, free play, other modifiers and knowledge changes after announcement. Forecast must use private selection and validate a complete partition of inspected IDs, preserve uninspected order, suspend/resume resolution exactly once, and never expose card identities to opponents. Verify deck ordering and no draw events. Snapshot knowledge before resolution; no automatic Forecast on direct creation. Flag missing APIs and unresolved interactions rather than silently changing rules.

## Card specifications

### Experimental Drone

ID: `base.ExperimentalDrone`; cost: 2; knowledge: {"BLUE":1}; stats: {"attack":1,"health":2,"shield":0}; keywords: {"Forecast":1}.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

### Experimental Breakthrough

ID: `base.ExperimentalBreakthrough`; cost: 3; knowledge: {"BLUE":2}; stats: null; keywords: {"Forecast":2}.

```text
Gain {B}. Draw a card.
{B}{B}{B}{B}{B} - Draw an additional card.
```

### Reality Architect

ID: `base.RealityArchitect`; cost: 4; knowledge: {"BLUE":2}; stats: {"attack":3,"health":4,"shield":0}; keywords: {"Insight":2}.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

### Parallax Entity

ID: `base.ParallaxEntity`; cost: 7; knowledge: {"BLUE":4}; stats: {"attack":6,"health":6,"shield":0}; keywords: {"Evasive":1,"Insight":3}.

```text
When this unit enters play, draw a card for each {B}{B} you have, up to 3 cards.
```

### Absolute Understanding

ID: `base.AbsoluteUnderstanding`; cost: 7; knowledge: {"BLUE":4}; stats: null; keywords: {"Insight":3,"Forecast":2}.

```text
Gain {B}. Draw 3 cards.
6{B} - Draw an additional card.
```

### Predictive Research Lab

ID: `base.ResearchLaboratory`; cost: 2; knowledge: {"BLUE":2}; stats: null; keywords: {}.

```text
The first time each turn you gain {B}, gain {1} this turn.
{1}, {Use}: Forecast 1.
```

### Quantum Reactor

ID: `base.QuantumReactor`; cost: 4; knowledge: {"BLUE":4}; stats: null; keywords: {}.

```text
At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.
The first time each turn you play a card with Insight, draw a card.
```

### Blood Price

ID: `base.BloodPrice`; cost: 2; knowledge: {"PURPLE":1}; stats: null; keywords: {}.

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

### Grave Retrieval

ID: `base.GraveRetrieval`; cost: 2; knowledge: {"PURPLE":1}; stats: null; keywords: {"Forecast":1}.

```text
Return target unit card from your discard pile to your hand. Lose 2{H}.
{P}{P}{P} - Return up to two unit cards instead.
```

### Soul Archivist

ID: `base.SoulArchivist`; cost: 4; knowledge: {"PURPLE":2}; stats: {"attack":2,"health":4,"shield":0}; keywords: {}.

```text
The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {2} or less from your discard pile to your hand.
Transform: You return three unit cards from your discard pile to your hand while this unit is in play. Transform into Keeper of the Dead.
```

### Rite of Revelation

ID: `base.GreaterSacrifice`; cost: 3; knowledge: {"PURPLE":2}; stats: null; keywords: {"Forecast":2}.

```text
Additional Cost — Sacrifice an allied unit.
Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.
{P}{P}{P}{P} - Gain 2{H} for each card drawn this way.
```

### Deathless Spawn

ID: `base.EternalSpawn`; cost: 2; knowledge: {"PURPLE":2}; stats: {"attack":2,"health":2,"shield":0}; keywords: {"Decay":1}.

```text
When this unit dies, Forecast 1. Create a copy of it in your hand.
```

## Card-specific timing and tests

Experimental Drone: Forecast before entry draw; attack reduced to 1. Experimental Breakthrough and Absolute Understanding: Forecast before draw; threshold from pre-resolution snapshot. Reality Architect: conditional Forecast using pre-resolution snapshot. Parallax Entity: draw min(3, floor(Blue knowledge/2)). Predictive Research Lab: pay use and one essence; Forecast once. Quantum Reactor: first Insight play each turn, not resolution; preserve start-turn essence. Blood Price: Forecast before its extra draw, not the normal turn draw; lose health based on drawn card cost, Tomes/no-cost cards cause zero Health loss. Grave Retrieval: Forecast before recursion, health loss once. Soul Archivist: Forecast and optional recursion share one death trigger and cap. Rite of Revelation: pay sacrifice before Forecast, snapshot printed cost, then draw and heal based on actual cards drawn. Deathless Spawn: Forecast before creating copy in hand; no extra death trigger. Test empty/short decks, all top/bottom partitions, cancellation, private visibility, cost floor, knowledge gates, threshold crossings, turn reset, sacrifice, recursion, and no Research gameplay dependencies in design data. Run existing regression suite after authorized implementation.


## Approved design clarifications applicable to this guide

### Damage, shields and statistics
- Damage triggers require actual Health damage; fully shield-absorbed damage does not qualify. Shield conditions mean positive current Shield. Temporary shields increase current Shield only and expire at end of turn; unspecified duration remains permanent.
- Effective Attack is floored at zero. Evolutionary Crucible compares current Attack with printed Attack, including temporary bonuses. Singularity Manifestation continuously recalculates its knowledge-dependent bonus and Trample.

### Removal and targeting
- Cognitive Suppression clears on leaving Play. Savage Pounce and Precision Detonation reward only kills caused by their own damage. Natural Selection grants its upgraded bonus only if destruction succeeds. Apex Predation may select zero enemy units and heal its allied target.
- Units with targeted entry abilities may be played without legal entry targets; skip the targeted effect. Mandatory triggers without legal targets are skipped. Purge is not death. For partially invalid targets resolve remaining legal targets and independent effects.

### Insight, Forecast and knowledge
- Lock Insight cost when play is accepted and paid. Snapshot knowledge before the card begins resolving; use that snapshot for its conditional upgrades, including entry effects of that play. Continuous knowledge effects remain continuously recalculated. Synaptic Symbiote counts its own entry knowledge gain.
- Printed Forecast requires successful play resolution, not direct creation. Blood Price loses zero Health for a costless Tome. Failed deck searches continue independent effects and shuffle if instructed.

### Debt
- Incur printed Debt on successful resolution, before Forecast and ordinary effects. Cancelled or fully target-invalidated cards incur no Debt. Direct creation incurs no Debt; free play still incurs Debt. Any available essence, including temporary essence, may repay.
- Turn start: refresh essence, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


## Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](Omen_Frequency_Review_Implementation.md).

### Synaptic Symbiote

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

### Experimental Drone

ID: `base.ExperimentalDrone`. Cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Forecast":1,"Transform":1}`.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

### Reality Architect

ID: `base.RealityArchitect`. Cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":3,"health":4,"shield":0}`; keywords: `{"Insight":1,"Transform":1}`.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

### Parallax Entity

ID: `base.ParallaxEntity`. Cost: 7; knowledge: `{"BLUE":4}`; stats: `{"attack":6,"health":6,"shield":0}`; keywords: `{"Evasive":1,"Insight":2}`.

```text
When this unit enters play, draw a card for each {B}{B} you have, up to 3 cards.
```

### Quantum Reactor

ID: `base.QuantumReactor`. Cost: 5; knowledge: `{"BLUE":4}`; stats: `null`; keywords: `{}`.

```text
At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.
The first time each turn you play a card with Insight, draw a card.
```

### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


### Quantum Reactor — latest approved balance adjustment

Cost 5; gain temporary essence equal to min(2, floor(Blue knowledge / 3)) at the start of your turn. Preserve the existing once-per-turn Insight draw ability. This supersedes earlier resource-generation specifications.


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```
