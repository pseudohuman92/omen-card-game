# Omen — Frequency restriction review implementation

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


Approved design changes supersede earlier card specifications and frequency guards. The authoritative JSON is the source of truth. Preserve all other card fields, Transform progression conditions, effect magnitude limits and ordinary timing rules.

## Fleshbound Colossus

Stable ID: `base.FleshboundColossus`.

```text
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Mutation Inducer

Stable ID: `base.MutationCatalyst`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Corpse Assimilator

Stable ID: `base.CorpseGrafter`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Riotborn Predator

Stable ID: `base.RiotbornPredator`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Armored Survivor

Stable ID: `base.ArmoredSurvivor`.

```text
Whenever this unit survives damage, give it +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Predictive Shielding

Stable ID: `base.PredictiveShielding`.

```text
Whenever you gain knowledge, give target allied unit 1{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Predictive Defense Grid

Stable ID: `base.KnowledgeBastion`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Memorial Ward

Stable ID: `base.MemorialWard`.

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Combat Adaptation

Stable ID: `base.WarbornEvolution`.

```text
Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Necrobiotic Reactor

Stable ID: `base.DeathfedGrowth`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Reliquary of the Fallen

Stable ID: `base.SanctuaryofRemains`.

```text
Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Forward Command

Stable ID: `base.ForwardCommand`.

```text
Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Aegis Marshal

Stable ID: `base.AegisMarshal`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Soul Sculptor

Stable ID: `base.SoulPainter`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Genome Archive

Stable ID: `base.GenomeArchive`.

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Synaptic Symbiote

Stable ID: `base.SynapticSymbiote`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## The Prime Organism

Stable ID: `base.ThePrimeOrganism`.

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## The Perfect Organism

Stable ID: `base.ThePerfectOrganism`.

```text
Whenever another allied unit dies, give this unit +1{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Regenerative Chamber

Stable ID: `base.RegenerativeChamber`.

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Living Rampart

Stable ID: `base.LivingRampart`.

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Reactive Bioarmor

Stable ID: `base.BastionEvolution`.

```text
Whenever an allied unit survives damage, give it +0{A}/+1{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Pact Keeper

Stable ID: `base.PactKeeper`.

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Exalted Pactkeeper

Stable ID: `base.PactAscendant`.

```text
Whenever you incur Debt, Forecast 2. Gain 2{H}.
```

Remove the old frequency guard for this ability. Resolve each qualifying event independently, preserving existing targeting, lethal checks and event semantics.

## Retained restrictions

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

## Acceptance tests
Test repeated qualifying events in the same turn, actual Health damage rather than shield-only absorption, combat-only healing for Living Rampart, knowledge snapshots, temporary shield expiration, sacrifice and death interactions, attack damage attribution, and Debt incurrence (not repayment). Pact Keeper and Exalted Pactkeeper trigger on each incurrence with reduced Health gains. Preserve Transform progress and its distinct-turn conditions. Test loops and resource interactions; report balance concerns rather than silently restoring caps. No runtime changes authorized.


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

### Reality Shaper

ID: `base.RealityShaper`. Cost: 4; knowledge: `{"BLUE":2}`; stats: `{"attack":4,"health":5,"shield":0}`; keywords: `{"Insight":1,"Evasive":1}`.

```text
When this unit enters play, gain {B}. Forecast 1.
The first time each turn you play another card with Insight, draw a card.
```

### Quantum Reactor

ID: `base.QuantumReactor`. Cost: 5; knowledge: `{"BLUE":4}`; stats: `null`; keywords: `{}`.

```text
At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.
The first time each turn you play a card with Insight, draw a card.
```

### Mutation Inducer

ID: `base.MutationCatalyst`. Cost: 4; knowledge: `{"GREEN":3}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
```

### Soul Sculptor

ID: `base.SoulPainter`. Cost: 2; knowledge: `{"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.
Whenever you sacrifice an allied unit, Forecast 1.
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


### Quantum Reactor — latest approved balance adjustment

Cost 5; gain temporary essence equal to min(2, floor(Blue knowledge / 3)) at the start of your turn. Preserve the existing once-per-turn Insight draw ability. This supersedes earlier resource-generation specifications.


## Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](Omen_Mechanical_Coherence_Implementation.md).

### Combat Intelligence Center

ID: `base.CommandCenter`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

Positive current shield transitions to zero due to damage; qualifies even if unit dies; no trigger for expiry or voluntary removal.

### Predictive Defense Grid

ID: `base.KnowledgeBastion`; type: Asset; cost: 4; knowledge: `{"BLUE":2,"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

One trigger per completed Forecast inspecting at least one card, not per inspected card.

### Corpse Assimilator

ID: `base.CorpseGrafter`; type: Unit Mutant Scavenger; cost: 3; knowledge: `{"GREEN":1,"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

All three activation costs paid on acceptance; purge is not death.

### Memorial Ward

ID: `base.MemorialWard`; type: Asset; cost: 3; knowledge: `{"PURPLE":1,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

Skip if no legal target; no frequency cap.


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### The Prime Organism

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

### Regenerative Chamber

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

### Living Rampart

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```


## Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](Omen_Aegis_Expansion_Implementation.md).

### Aegis Marshal

ID: `base.AegisMarshal`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":3,"health":4,"shield":2}`; keywords: `{"Vigilance":1,"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

### Combat Intelligence Center

ID: `base.CommandCenter`; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{"Command":1}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```


## Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```
