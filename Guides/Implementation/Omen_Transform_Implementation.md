# Omen — Transform and Graft retirement implementation guide

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


## Scope
Retrofit six existing units across all five factions. No new independently deck-buildable units. Six generated-only transformed forms are added to the database. Remove Graft from the two existing cards and retire its runtime support in the authorized implementation migration. Preserve unrelated mechanics and IDs.

## Rules and data contract
Transform is Boolean (`Transform: 1` in keywords); its text names the condition and destination. `transformInto` is the stable destination ID. Destination records use `generatedOnly: true`, retain source printed cost and knowledge for rules references, and cannot be independently deck-built or randomly generated; transformed instances may be replayed normally. No chains in this initial set. Transform automatically once per source instance (the transformed form persists across zones) when its condition is met. Evaluate on entry after entry effects, after relevant events and after lasting stat changes, at safe effect checkpoints; finish the current effect and resolve lethal/death checks first. Do not transform a dead or departed permanent. Units and Assets may Transform into Units or Assets under the dedicated Asset Transform guide; Asset-to-Unit readies the result, an exception to depletion preservation. No optional choice, payment, stack object, play, draw, death, sacrifice or enter-play event. Emit one transform event.

## State transition
Keep the same instance ID, controller, owner, zone, depletion, deployment/study history, combat assignment and legal attachments; revalidate illegal attachments and targets using ordinary rules. Replace printed characteristics and intrinsic abilities; unregister old handlers and register new handlers exactly once. Clear completed transformation progress; preserve all existing permanent and temporary stat bonuses with their original expiration. External continuous effects recalculate without double-counting. Intrinsic printed keywords are replaced; all independently granted keywords persist through transformation with their original durations. Preserve marked health damage and spent shield amount (clamp remaining shield at zero); do not heal or refresh on transform. Recheck lethal state immediately. Preserve per-turn ability usage where an evolved ability is a direct upgrade, including Pact Keeper and Hit Team attack timing. On leaving Play retain the transformed printed form in every zone, including discard, hand and deck, and on future play. Copies of transformed units use the transformed definition in every zone; ordinary copy rules govern whether modifiers are copied. Generated-only restrictions prohibit independent deck construction and random generation, not replay or explicit copying of an already transformed card. These state-transition rules are user-approved; test engine compatibility. No extra combat damage step or attack trigger on transformation.

## Card specifications

### Neural Analyst → Neural Ascendant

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

### Discarded Specimen → Reconstituted Specimen

Source ID: `base.DiscardedSpecimen`; destination: `base.RecoveredAberration`.

Source keywords: `{"Adapt":1,"Transform":1}`; stats: `{"attack":2,"health":2,"shield":0}`.

```text
Transform: This unit has at least 4{A}, excluding temporary bonuses. Transform into Reconstituted Specimen.
```

Destination keywords: `{"Adapt":1,"Trample":1}`; stats: `{"attack":3,"health":3,"shield":0}`.

```text

```

### The Prime Organism → The Perfect Organism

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

### Pact Keeper → Exalted Pactkeeper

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

### Hit Team → Veteran Hit Team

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

### Security Officer → Aegis Marshal

Source ID: `base.SecurityOfficer`; destination: `base.AegisMarshal`.

Source keywords: `{"Vigilance":1,"Transform":1}`; stats: `{"attack":1,"health":3,"shield":1}`.

```text
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

Destination keywords: `{"Vigilance":1,"Reach":1}`; stats: `{"attack":3,"health":4,"shield":2}`.

```text
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

## Condition tracking
Neural Analyst: count distinct knowledge-gain events outside study containing Blue, not individual symbols; multi-symbol gain counts once. Discarded Specimen and Prime Organism: check non-temporary effective Attack, including lasting buffs and continuous effects not marked temporary; check after Adapt/Harvest and entry bonuses. Pact Keeper: count actual successfully repaid essence, not debt incurred; sum repayment events while in Play, including multiple obligations paid together. Hit Team: positive attack damage to opposing player, once per global turn; no direct damage or Killer damage to units. Security Officer: completed combat as a blocker, alive after all damage stages and death checks, once per global turn; fully shielded survival counts. Track progress per instance and expose to controller/client. Conditions use current controller's events; preserve event-count progress on control change and across all zones (stat conditions recalculate). Only count qualifying events while in Play as specified; preserve distinct-turn history across zone changes.

## Migration and tests
Inspect existing transform event, zone lifecycle, combat references, Card/Damagable/Playable, event registration, serialization and client rendering. Remove Graft helper and enum only after migrating both cards and verifying no other runtime users; preserve legacy wire compatibility. Add Transform keyword and destination metadata; display condition and evolved preview, update art references and card archive; enforce generated-only restrictions. Test entry threshold, lethal damage, temporary vs lasting stats, multi-symbol gain, debt repayment, multiple combats, same-turn cap, source departure, control change, bounce/replay with persistent transformed form, copies of transformed form, preserved permanent and temporary bonuses and their expiration, granted keyword persistence and expiry, progress across hand/discard/deck and re-entry, unchanged transformed costs and requirements, attachments, damage/shields, depletion, event deduplication, no entry/play/death triggers, combat continuity and reconnect. Verify all 228 records, unique IDs, no active Graft, 21 source/destination links, unchanged unrelated cards. Run regression suite after separate implementation authorization.

## Approved decisions and thresholds
All stat bonuses persist through transformation; damage and spent shields persist; depletion and deployment history persist; transformed form persists in all zones; progress survives controller changes; legal attachments persist; transform event only; lethal checks precede transformation; combat continues with transformed characteristics; copies use transformed form. Neural Analyst: 3 qualifying events; Discarded Specimen: 4 non-temporary Attack; The Prime Organism: 10 non-temporary Attack; Pact Keeper: 6 essence repaid; Hit Team: 2 distinct turns; Security Officer: 2 distinct turns. Preserve ordinary zone-change modifier cleanup rules independently of form persistence. Untransformed progress persists across all zones. Independently granted keywords persist through transformation with original durations. Transformed forms retain source printed essence cost and knowledge requirements. Reconstituted Specimen has printed 3/3 and The Perfect Organism printed 7/7; preserved bonuses are added normally.


## Additional Transform expansion — 15 approved retrofits

Preserve original source costs, stats, abilities, subtypes and supertypes. Each new destination is generated-only and retains source cost and knowledge. All existing approved Transform state rules apply. The database now contains 228 records and 21 source/destination pairs.

### Experimental Drone → Predictive Drone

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

### Quantum Technician → Quantum Engineer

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

### Reality Architect → Reality Shaper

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

### Patient Zero → Patient Omega

Source: `base.PatientZero`; destination: `base.PatientOmega`. Cost: 1; knowledge: `{"GREEN":1}`; subtypes: `["Mutant","Survivor"]`; supertypes: `[]`.

Source stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Adapt":1,"Transform":1}`.

```text
Transform: This unit survives actual Health damage on three different turns. Transform into Patient Omega.
```

Destination stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Adapt":1,"Regenerate":1}`.

```text

```

Implementation and test: Count positive Health damage survived once per global turn; finish Adapt and lethal checks first.

### Alpha Predator → Apex Predator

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

### Regenerative Mutant → Undying Mutant

Source: `base.RapidRegenerator`; destination: `base.ImmortalMutant`. Cost: 3; knowledge: `{"GREEN":2}`; subtypes: `["Mutant","Regenerator"]`; supertypes: `[]`.

Source stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

Destination stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{"Regenerate":3,"Adapt":1,"Trample":1}`.

```text

```

Implementation and test: Count actual marked damage removed by any healing source including Regenerate; exclude overheal.

### Assassin → Deathbringer

Source: `base.Assassin`; destination: `base.Deathbringer`. Cost: 1; knowledge: `{"PURPLE":1}`; subtypes: `["Human","Assassin"]`; supertypes: `[]`.

Source stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Deadly":1,"Transform":1}`.

```text
Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.
```

Destination stats: `{"attack":2,"health":2,"shield":0}`; keywords: `{"Deadly":1,"Evasive":1}`.

```text

```

Implementation and test: Count enemy combat death attributable to this unit, including Deadly; source must survive.

### Mortuary Artist → Soul Sculptor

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

### Soul Archivist → Keeper of the Dead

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

### Shock Raiders → Notorious Raiders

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

### Field Tactician → War Strategist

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

### Reckless Mercenary → Infamous Mercenary

Source: `base.RecklessMercenary`; destination: `base.InfamousMercenary`. Cost: 2; knowledge: `{"RED":1}`; subtypes: `["Human","Mercenary"]`; supertypes: `[]`.

Source stats: `{"attack":4,"health":3,"shield":0}`; keywords: `{"Debt":3,"Blitz":1,"Trample":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

Destination stats: `{"attack":5,"health":4,"shield":0}`; keywords: `{"Debt":3,"Blitz":1,"Trample":1,"FirstStrike":1}`.

```text

```

Implementation and test: Count actual attack damage to opposing player; no Debt on transform, normal Debt on later play.

### Shield Technician → Barrier Engineer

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

### Mobile Fortress → Mobile Citadel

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

### Aegis Commander → Aegis High Commander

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

## Expansion acceptance tests
Validate 228 unique records, 21 valid Transform links, no new independently deck-buildable cards, original costs and requirements preserved, no Graft. Test each condition at below/exact/above threshold, repeated events, zone and controller changes, lethal checks, cancellation of accepted activation, own printed Forecast credit, shield grants versus refresh, temporary shield absorption without Health damage, and no duplicated evolved triggers. Preserve all prior approved rules and tests. No runtime changes in this design commit.


## Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](Omen_Frequency_Review_Implementation.md).

### Aegis Marshal

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

### Soul Sculptor

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

### The Prime Organism

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

### The Perfect Organism

```text
Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

### Pact Keeper

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```

### Exalted Pactkeeper

```text
Whenever you incur Debt, Forecast 2. Gain 2{H}.
```


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

### Experimental Drone

ID: `base.ExperimentalDrone`. cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Forecast":1,"Transform":1}`.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

### Predictive Drone

ID: `base.PredictiveDrone`. cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Evasive":1,"Forecast":2}`.

```text
At the start of your turn, Forecast 1.
```

### Reality Architect

ID: `base.RealityArchitect`. cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":3,"health":4,"shield":0}`; keywords: `{"Insight":1,"Transform":1}`.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

### Reality Shaper

ID: `base.RealityShaper`. cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Insight":1,"Evasive":1}`.

```text
When this unit enters play, gain {B}. Forecast 1.
The first time each turn you play another card with Insight, draw a card.
```

### Quantum Engineer

ID: `base.QuantumEngineer`. cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

### Regenerative Mutant

ID: `base.RapidRegenerator`. cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

### Mortuary Artist

ID: `base.Necropainter`. cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Transform":1}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Transform: You sacrifice three allied units while this unit is in play. Transform into Soul Sculptor.
```

### Soul Sculptor

ID: `base.SoulPainter`. cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

### Notorious Raiders

ID: `base.NotoriousRaiders`. cost: 1; knowledge: `{"RED":2}`; stats: `{"attack":2,"health":2,"shield":0}`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

### Veteran Hit Team

ID: `base.VeteranHitTeam`. cost: 2; knowledge: `{"RED":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"FirstStrike":1}`.

```text
Whenever this unit attacks, deal 2 damage to your opponent.
```

### Mobile Fortress

ID: `base.Fortress`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

### Mobile Citadel

ID: `base.Citadel`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

### Aegis High Commander

ID: `base.AegisHighCommander`. cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```


## Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](Omen_Mechanical_Coherence_Implementation.md).

### Assassin

ID: `base.Assassin`; type: Unit Human Assassin; cost: 1; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Deadly":1,"Transform":1}`.

```text
Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.
```

Count distinct enemy deaths attributable to allied Deadly combat sources, including Assassin; preserve progress across zones and control changes; lethal checks first.

### Security Officer

ID: `base.SecurityOfficer`; type: Unit Human Guardian; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

Track both routes independently; count all actual shield absorption including temporary shields; lethal checks first.

### Mobile Fortress

ID: `base.Fortress`; type: Unit Machine Defender; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

Count actual shield grants from its own resolved ability to other allied units only.

### Quantum Engineer

ID: `base.QuantumEngineer`; type: Unit Human Technician; cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

Forecast after essence gain; preserve existing activation rules.


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Shock Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```

### The Prime Organism

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

### Notorious Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
```


## Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](Omen_Aegis_Expansion_Implementation.md).

### Aegis Commander

ID: `base.AegisCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":3,"health":5,"shield":2}`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

### Aegis High Commander

ID: `base.AegisHighCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

### Mobile Citadel

ID: `base.Citadel`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

### Security Officer

ID: `base.SecurityOfficer`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

### Aegis Marshal

ID: `base.AegisMarshal`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":3,"health":4,"shield":2}`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```


## Final approved Aegis clarifications

Printed Mobilize is restricted to permanents and triggers on entry into Play. Actions express Mobilize in ordinary card text and resolve it in written effect order. Transform preserves all suppression counters. Evaluate Aegis Commander's end-of-turn Transform condition before end-of-turn abilities resolve; Defense Network's subsequent Mobilize cannot retroactively satisfy that check.


## Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

### Security Officer

ID: `base.SecurityOfficer`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

### Aegis Commander

ID: `base.AegisCommander`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

### Aegis High Commander

ID: `base.AegisHighCommander`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```


## Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Reckless Mercenary

ID: `base.RecklessMercenary`; keywords: `{"Debt":3,"Blitz":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

### Infamous Mercenary

ID: `base.InfamousMercenary`; keywords: `{"Debt":3,"Blitz":1,"FirstStrike":1}`.

```text

```


## Approved Asset Transform cycle

Transform is universal on Units and Assets. Five new deck-buildable Assets cost 2 essence and require two knowledge of their faction; their generated-only transformed forms retain the same cost and requirements. Asset-to-Unit and Asset-to-Asset transitions preserve instance identity, ownership, controller, zone, original deployment history, legal attachments and applicable modifiers. Asset-to-Unit readies the new Unit (explicit exception to normal Transform depletion preservation); Asset-to-Asset preserves depletion. No entry, play, creation or death event is emitted, only Transform. Use destination printed stats for Asset-to-Unit, with no invented prior damage or shield expenditure. Preserve existing Unit Transform rules.

For Parallax, Strain, Covenant and Ash, count at most one qualifying controller turn per instance, non-consecutive, with threshold three. Observe only while the source is in Play, on its controller's turn. Evaluate before other end-of-turn abilities resolve. Parallax requires completed Forecast inspecting at least one card; Strain requires allied survival of actual Health damage; Covenant requires allied sacrifice; Ash requires combat or non-combat damage to opponent (actual Health damage under existing damage convention). Preserve accumulated progress across zones. No retroactive event credit.

Aegis observes the entire interval between starts of its controller's turns, requiring no actual player Health damage; shield-only damage and non-damage Health loss do not disqualify. Its interval necessarily closes at turn start, not end of turn. Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

All initial and transformed abilities are approved. No new keyword. Existing frequency restriction guideline applies; Oracle's draw cap is intentional.

### Probability Engine

ID: `base.ProbabilityEngine`; type: Asset ; cost: 2; knowledge: `{"BLUE":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Forecast 1.
Transform: At the end of your turn, if you have completed a Forecast that inspected at least one card on three of your turns while this Asset is in play, transform into Oracle of Singularity.
```

### Oracle of Singularity

ID: `base.OracleofSingularity`; type: Unit Machine Oracle; cost: 2; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Evasive":1}`; generated-only: true.

```text
At the start of your turn, Forecast 2.
Whenever you gain {B}, give this unit +1{A}/+1{H} until end of turn.
The first time each turn you Forecast, draw a card.
```

### Evolutionary Incubator

ID: `base.EvolutionaryIncubator`; type: Asset ; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Deal 1 damage to target allied unit.
Transform: At the end of your turn, if an allied unit has survived actual Health damage on three of your turns while this Asset is in play, transform into The Progenitor.
```

### The Progenitor

ID: `base.TheProgenitor`; type: Unit Mutant Abomination; cost: 2; knowledge: `{"GREEN":2}`; stats: `{"attack":5,"health":6,"shield":0}`; keywords: `{"Adapt":2,"Regenerate":2,"Trample":1}`; generated-only: true.

```text
Whenever another allied unit survives damage, give that unit +1{A}/+1{H}.
```

### Altar of Ascension

ID: `base.AltarofAscension`; type: Asset ; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.
Transform: At the end of your turn, if you have sacrificed an allied unit on three of your turns while this Asset is in play, transform into The Unhallowed.
```

### The Unhallowed

ID: `base.TheUnhallowed`; type: Unit Demon Entity; cost: 2; knowledge: `{"PURPLE":2}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Deadly":1,"Drain":1}`; generated-only: true.

```text
Whenever you sacrifice an allied unit, your opponent loses 2{H} and you gain 2{H}.
{Use}, Sacrifice another allied unit: Draw a card.
```

### Weapons Development Facility

ID: `base.WeaponsDevelopmentFacility`; type: Asset ; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Deal 1 damage to your opponent.
Transform: At the end of your turn, if you have dealt damage to your opponent on three of your turns while this Asset is in play, transform into Doomsday Arsenal.
```

### Doomsday Arsenal

ID: `base.DoomsdayArsenal`; type: Asset ; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{}`; generated-only: true.

```text
At the start of your turn, create an Explosive Shot in your hand.
Whenever an allied unit attacks, deal 1 damage to your opponent.
{2}, {Use}: Deal 3 damage to any enemy.
```

### Citadel Construction Site

ID: `base.CitadelConstructionSite`; type: Asset ; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Gain 2{S} until end of turn.
Transform: At the start of your turn, if this Asset has been in play under your control for three complete intervals between the starts of your turns during which you took no Health damage, transform into The Iron Citadel.
```

### The Iron Citadel

ID: `base.TheIronCitadel`; type: Asset ; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{"Command":1}`; generated-only: true.

```text
At the start of your turn, gain 3{S} until end of turn. Mobilize 2.
Command 3: Other allied units gain +1{A}/+1{H}.
{2}, {Use}: Suppress target enemy unit twice.
```


## Final approved Asset Transform clarifications

Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

Turn-start order: close Aegis observation interval and evaluate its Transform; refresh essence and replenish permanent Shield; repay Debt; draw subject to first-turn exception; resolve ordinary start-of-turn abilities, including newly transformed Iron Citadel. Test partial interval exclusion, three complete nonconsecutive intervals, interrupted windows, controller changes, preserved banked progress, and same-turn Iron Citadel trigger. No change to other turn-start ordering.
