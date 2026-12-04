# OMEN — Unified Implementation Guide

Current baseline: 257 card records and 26 Transform pairs. The [card database](../omen_cards.json) and [rules reference](../OMEN_Rules_Reference.md) govern current definitions and rules. Historical patch counts are context only. Later approved clarifications override earlier conflicting instructions. No runtime changes authorized.

## Implementation sections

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
