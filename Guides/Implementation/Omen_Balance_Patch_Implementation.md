# Omen — Approved balance patch implementation

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


32 existing records revised and Aerial Raider removed (227 records remain). Latest JSON supersedes all earlier conflicting specifications. Preserve stable IDs, unrelated fields and all approved mechanics. No implementation code changes in this commit.

### Junior Researcher

ID: `base.JuniorResearcher`. Cost: 1; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
```

### Experimental Drone

ID: `base.ExperimentalDrone`. Cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{"Forecast":1,"Transform":1}`.

```text
When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a card.
Transform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.
```

### Predictive Drone

ID: `base.PredictiveDrone`. Cost: 3; knowledge: `{"BLUE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Evasive":1,"Forecast":2}`.

```text
At the start of your turn, Forecast 1.
```

### Reality Architect

ID: `base.RealityArchitect`. Cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":3,"health":4,"shield":0}`; keywords: `{"Insight":1,"Transform":1}`.

```text
When this unit enters play, gain {B}.
{B}{B}{B}{B}{B} - Forecast 1.
Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.
```

### Reality Shaper

ID: `base.RealityShaper`. Cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Insight":1,"Evasive":1}`.

```text
When this unit enters play, gain {B}. Forecast 1.
The first time each turn you play another card with Insight, draw a card.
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

### Quantum Engineer

ID: `base.QuantumEngineer`. Cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

### Carrion Feeder

ID: `base.CarrionFeeder`. Cost: 1; knowledge: `{"GREEN":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Harvest":1}`.

```text
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

### Regenerative Mutant

ID: `base.RapidRegenerator`. Cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

### Flesh Harvester

ID: `base.FleshHarvester`. Cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Harvest":1}`.

```text
Harvest: Whenever another allied unit dies, heal 1{H} from another allied unit. Give that unit +1{A}/+0{H}.
```

### Mutation Inducer

ID: `base.MutationCatalyst`. Cost: 4; knowledge: `{"GREEN":3}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
```

### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

### Mortuary Artist

ID: `base.Necropainter`. Cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Transform":1}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Transform: You sacrifice three allied units while this unit is in play. Transform into Soul Sculptor.
```

### Soul Sculptor

ID: `base.SoulPainter`. Cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

### Mortuary Reanimator

ID: `base.Ressurrector`. Cost: 5; knowledge: `{"PURPLE":3}`; stats: `{"attack":1,"health":8,"shield":0}`; keywords: `{"Deadly":1}`.

```text
Whenever an allied non-Zombie unit dies, if it has more than 0{H}, create a Zombie.
```

### Ravenous Vampire

ID: `base.RavenousVampire`. Cost: 6; knowledge: `{"PURPLE":3}`; stats: `{"attack":6,"health":6,"shield":0}`; keywords: `{"Drain":1,"Evasive":1}`.

```text
Whenever this unit deals attack damage to your opponent, create 2 Bats.
```

### Zombie Amalgam

ID: `base.ZombieAmalgam`. Cost: 3; knowledge: `{"PURPLE":2}`; stats: `{"attack":4,"health":4,"shield":0}`; keywords: `{"Decay":1,"Trample":1}`.

```text
When this unit dies, create 2 Zombies with Decay.
```

### Creditor of Souls

ID: `base.CreditorofSouls`. Cost: 4; knowledge: `{"PURPLE":3}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Debt":4,"Drain":1,"Trample":1}`.

```text
When this unit enters play, your opponent loses 3{H} and you gain 3{H}.
```

### Troop Carrier

ID: `base.DeploymentTruck`. Cost: 3; knowledge: `{"RED":2}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Blitz":1}`.

```text
When this unit dies, create 2 Stormtroopers.
```

### Notorious Raiders

ID: `base.NotoriousRaiders`. Cost: 1; knowledge: `{"RED":2}`; stats: `{"attack":2,"health":2,"shield":0}`; keywords: `{"Blitz":1,"Trample":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

### Veteran Hit Team

ID: `base.VeteranHitTeam`. Cost: 2; knowledge: `{"RED":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"FirstStrike":1}`.

```text
Whenever this unit attacks, deal 2 damage to your opponent.
```

### All or Nothing

ID: `base.BorrowedVictory`. Cost: 3; knowledge: `{"RED":3}`; stats: `null`; keywords: `{"Debt":4}`.

```text
Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.
```

### Aegis Prime

ID: `base.OptimalPrimo`. Cost: 6; knowledge: `{"YELLOW":4}`; stats: `{"attack":6,"health":6,"shield":4}`; keywords: `{"Trample":1,"Vigilance":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

### Mobile Fortress

ID: `base.Fortress`. Cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

### Mobile Citadel

ID: `base.Citadel`. Cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

### Defense Network

ID: `base.DefenseNetwork`. Cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

### Aegis High Commander

ID: `base.AegisHighCommander`. Cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Vigilance":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

### Genome Archive

ID: `base.GenomeArchive`. Cost: 5; knowledge: `{"BLUE":2,"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

### Necrobiotic Reactor

ID: `base.DeathfedGrowth`. Cost: 5; knowledge: `{"GREEN":2,"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

### Crimson Warmonger

ID: `base.CrimsonWarmonger`. Cost: 6; knowledge: `{"PURPLE":2,"RED":3}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Blitz":1,"Trample":1}`.

```text
Whenever another allied unit dies, deal 1 damage to your opponent.
When this unit dies, create 2 Stormtroopers.
```

## Removed card

Remove Aerial Raider (`base.SkyMarcher`) from active card registries, deck construction and generation pools; update client/archive and report existing saved decks containing it rather than silently replacing it. Do not reuse its ID. Historical rename mappings may retain the ID for migration only.

## Implementation details and tests

Mortuary Reanimator triggers only for allied non-Zombie unit deaths with more than 0 Health at the death checkpoint, including created non-Zombies that qualify. Preserve the original positive Health predicate; enemy deaths and deaths at zero or negative Health do not qualify. Exclude Zombie units; verify the runtime representation of Zombie identity (name, ID, subtype) before implementation and request clarification if these disagree. Do not assume the exclusion prevents all sacrifice loops: test other token replacement chains and simultaneous deaths, including source death under ordinary event rules. Ravenous Vampire creates exactly two Bats per qualifying positive attack damage event to opponent. Mutation Inducer requires actual Health damage from combat and survival. Quantum Engineer grants two temporary essence without threshold upgrade. Fortress/Citadel pay one essence plus depletion. Defense Network uses Mobilize 1, or Mobilize 2 at four Yellow knowledge. Preserve transformed costs, progress and modifiers; no new frequency caps. Test all changed stats, cost gates, Insight discounts, shield expiry, token counts, death attribution, and 21 valid Transform pairs. Aerial Raider removal supersedes the proposed essence cap. Run regression and matchup tests after implementation authorization.


### Quantum Reactor — latest approved balance adjustment

Cost 5; gain temporary essence equal to min(2, floor(Blue knowledge / 3)) at the start of your turn. Preserve the existing once-per-turn Insight draw ability. This supersedes earlier resource-generation specifications.


## Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](Omen_Mechanical_Coherence_Implementation.md).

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

### Flesh Harvester

```text
Harvest: Whenever another allied unit dies, heal 1{H} from another allied unit. Give that unit +1{A}/+0{H}.
```

### Notorious Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
```


## Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](Omen_Aegis_Expansion_Implementation.md).

### Defense Network

ID: `base.DefenseNetwork`; cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

### Aegis High Commander

ID: `base.AegisHighCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Vigilance":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

### Aegis Prime

ID: `base.OptimalPrimo`; cost: 6; knowledge: `{"YELLOW":4}`; stats: `{"attack":5,"health":5,"shield":4}`; keywords: `{"Trample":1,"Vigilance":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

### Mobile Citadel

ID: `base.Citadel`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```


## Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

### Aegis Prime

ID: `base.OptimalPrimo`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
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

### Crimson Warmonger

ID: `base.CrimsonWarmonger`; keywords: `{"Blitz":1}`.

```text
Whenever another allied unit dies, deal 1 damage to your opponent.
When this unit dies, create 2 Stormtroopers.
```

### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```
