# Omen — Insight and Forecast implementation guide

> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](Omen_Action_Fast_Implementation.md).

## Scope

Migrate Research to Insight and Forecast. This document is a specification only; no implementation code is changed by this commit. Obtain separate authorization before implementing or publishing code. Preserve ordinary studying, Tomes, knowledge, essence, and unrelated cards. Stable ID base.ResearchLaboratory remains for Prediction Laboratory.

### Insight N — Parallax (Blue)

Numbered keyword. Reduce the essence cost by one for each Blue knowledge above the printed Blue requirement, capped at N and floored at zero. Knowledge is not spent. Use the playing player's knowledge at announcement; lock payment on acceptance (proposed implementation timing). Preserve other play gates and additional costs.

### Forecast N — Parallax (Blue) and Covenant (Purple)

Numbered keyword. Privately inspect up to N cards from the top of your deck. Put any number on the bottom and the rest on top in any order. Printed Forecast resolves once on successful card resolution before ordinary effects; conditional and activated Forecast occurs at its instruction. No implicit draw, discard, shuffle or knowledge gain. Empty decks require no action. Cancelled cards do not Forecast. Direct creation in Play does not trigger printed Forecast (proposed interpretation).

Research is retired from intended gameplay; legacy server paths remain until the coding agent implements the migration.

## Server migration

Inspect Card.Keyword, Studiable, Playable, ClientActions, card constructors, protocol/client consumers, saved decks and tests. Remove Research counters, study branch, play gate, same-turn exception and obsolete effects. Do not remove unrelated names/subtypes. Register Insight and Forecast as numbered. Use a single effective-cost calculation for legality, payment and display; never mutate printed cost. Test temporary essence, free play, other modifiers and knowledge changes after announcement. Forecast must use private selection and validate a complete partition of inspected IDs, preserve uninspected order, suspend/resume resolution exactly once, and never expose card identities to opponents. Verify deck ordering and no draw events. Proposed timing: check upgraded effects after preceding knowledge gain; no automatic Forecast on direct creation. Flag missing APIs and unresolved interactions rather than silently changing rules.

## Card specifications

### Experimental Drone

ID: `base.ExperimentalDrone`; cost: 2; knowledge: {"BLUE":1}; stats: {"attack":1,"health":2,"shield":0}; keywords: {"Forecast":1}.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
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
{B}{B}{B}{B}{B}{B} - Draw an additional card.
```

### Prediction Laboratory

ID: `base.ResearchLaboratory`; cost: 2; knowledge: {"BLUE":2}; stats: null; keywords: {}.

```text
The first time each turn you gain {B}, gain {1} this turn.
{Use}, {1}: Forecast 1.
```

### Quantum Reactor

ID: `base.QuantumReactor`; cost: 4; knowledge: {"BLUE":4}; stats: null; keywords: {}.

```text
At the start of your turn, gain {1} this turn for each {B}{B} you have, up to {3}.
The first time each turn you play a card with Insight, draw a card.
```

### Blood Price

ID: `base.BloodPrice`; cost: 2; knowledge: {"PURPLE":1}; stats: null; keywords: {}.

```text
At the start of your turn, Forecast 1. Draw a card and lose life equal to its cost.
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
```

### Greater Sacrifice

ID: `base.GreaterSacrifice`; cost: 3; knowledge: {"PURPLE":2}; stats: null; keywords: {"Forecast":2}.

```text
Additional Cost — Sacrifice an allied unit.
Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.
{P}{P}{P}{P} - Gain 2{H} for each card drawn this way.
```

### Eternal Spawn

ID: `base.EternalSpawn`; cost: 2; knowledge: {"PURPLE":2}; stats: {"attack":2,"health":2,"shield":0}; keywords: {"Decay":1}.

```text
When this unit dies, Forecast 1. Create a copy of it in your hand.
```

## Card-specific timing and tests

Experimental Drone: Forecast before entry draw; attack reduced to 1. Experimental Breakthrough and Absolute Understanding: Forecast before draw; threshold after gain (proposed). Reality Architect: conditional Forecast after entry gain. Parallax Entity: draw min(3, floor(Blue knowledge/2)). Prediction Laboratory: pay use and one essence; Forecast once. Quantum Reactor: first Insight play each turn, not resolution; preserve start-turn essence. Blood Price: Forecast before its extra draw, not the normal turn draw; lose health based on drawn card cost, clarify Tomes/no-cost cards. Grave Retrieval: Forecast before recursion, health loss once. Soul Archivist: Forecast and optional recursion share one death trigger and cap. Greater Sacrifice: pay sacrifice before Forecast, snapshot printed cost, then draw and heal based on actual cards drawn. Eternal Spawn: Forecast before creating copy in hand; no extra death trigger. Test empty/short decks, all top/bottom partitions, cancellation, private visibility, cost floor, knowledge gates, threshold crossings, turn reset, sacrifice, recursion, and no Research gameplay dependencies in design data. Run existing regression suite after authorized implementation.
