# Omen — Text normalization implementation

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


Use allied unit; unit means in play, unit card means outside play. Any enemy means an enemy unit or opposing player. Use {H} for variable Health quantities as well as numeric amounts; Heal N{H} removes damage, not maximum Health. Use Deplete for exhaustion. Use Give for imperative stat changes and gains for declarative effects. Voluntary destruction costs are Sacrifice and emit sacrifice and death events under ordinary rules; destruction effects that are not costs remain unchanged. Create without a destination means in play; explicitly specify hand and other zones. Use When for entry/death and Whenever for repeatable triggers. Knowledge replacements affect only the specified effect, preserving conditions and independent effects.

## Runtime changes

A Soul for A Soul, Blood Ammunition and Bloodfire Demolitionist pay sacrifice costs instead of destruction costs. Capture sacrificed unit Attack before removal for Blood Ammunition. Verify sacrifice and death event delivery exactly once, cost payment before resolution, and cancellation behavior. Preserve non-cost destruction (e.g. Mass Execution and Last Stand). Verify implicit creation enters Play without play or draw events; hand creation stays explicit. Healing icons remove damage only; Deplete maps to existing depletion state. Preserve existing targeting scope, including unspecified selection; no new targeting requirements authorized. Verify knowledge replacements and independent draw effects. Single-stat modifiers retain their original magnitudes and display an explicit zero component.

## Changed card texts

### A Soul for A Soul (`base.ASoulforASoul`)

```text
Additional Cost — Sacrifice an allied unit.
Destroy target enemy unit.
```

### Accelerated Mutation (`base.AcceleratedMutation`)

```text
Give a allied unit +1{A}/+2{H}. Heal 2{H} from it.
```

### Barracks (`base.Barracks`)

```text
At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.
```

### Shock Raiders (`base.BlitzRobbers`)

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```

### Blood Ammunition (`base.BloodAmmunition`)

```text
Additional Cost — Sacrifice an allied unit.
Deal damage to any enemy equal to the sacrificed unit's Attack.
```

### Blood Price (`base.BloodPrice`)

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

### Bloodfire Demolitionist (`base.BloodfireDemolitionist`)

```text
{1}, Sacrifice another allied unit: Deal 2 damage to any enemy.
```

### Bonebreaker (`base.Bonebreaker`)

```text
Whenever this unit kills another unit in combat, give it +1{A}/+1{H}.
```

### Mutagenic Serum (`base.ExperimentalSerum`)

```text
Deal 1 damage to a allied unit. If it survives, give it +2{A}/+2{H}.
```

### Incendiary Strike (`base.FlameStrike`)

```text
Deal damage to any enemy equal to the number of {R} you have.
```

### Flesh Harvester (`base.FleshHarvester`)

```text
Harvest: Whenever another allied unit dies, heal 1{H} from another allied unit. Give that unit +1{A}/+0{H}.
```

### Pitborn Bruiser (`base.PitbornBruiser`)

```text
Whenever this unit survives combat damage, give it +1{A}/+0{H}.
```

### Puncturing Rounds (`base.PuncturingRounds`)

```text
Target allied unit gains +3{A}/+0{H} until end of turn.
```

### The Prime Organism (`base.ThePrimeOrganism`)

```text
When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.
Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

### Violent Resurrection (`base.ViolentResurrection`)

```text
Purge target unit card from your discard pile. Create a copy of that card. Give it Blitz and Decay.
```

### Neural Shutdown (`base.NeuralShutdown`)

```text
Deplete target enemy unit.
{B}{B}{B} - Return it to its controller's hand instead.
```

### Cognitive Suppression (`base.CognitiveSuppression`)

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

### Predatory Instinct (`base.PredatoryInstinct`)

```text
Target allied unit and target enemy unit deal damage equal to their Attack to each other.
If your unit survives, heal 2{H} from it.
```

### Phase Disruptor (`base.PhaseInterceptor`)

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

### Regenerative Chamber (`base.RegenerativeChamber`)

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

### Spoils of War (`base.SpoilsofWar`)

```text
If your opponent lost {H} this turn, draw 2 cards.
{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead.
```

### Directed Evolution (`base.DirectedEvolution`)

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

### Overclocked Raider (`base.OverclockedRaider`)

```text
Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.
```

### Adaptive Bulwark (`base.AdaptiveBulwark`)

```text
At the start of your turn, give target allied unit 1{S} until end of turn.
{G}{G}{Y}{Y} - Heal 2{H} from that unit.
```

### Memorial Ward (`base.MemorialWard`)

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

### Ballistic Analysis (`base.CalculatedAssault`)

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```

### Living Rampart (`base.LivingRampart`)

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

### Shielded Skirmisher (`base.ShieldedSkirmisher`)

```text
Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.
```

### Principles of Prediction (`base.PrinciplesofPrediction`)

```text
Study: Gain {B}. Create a Prediction Terminal.
```

### Applied Regeneration (`base.AppliedRegeneration`)

```text
Study: Gain {G}. Create an Incubation Pod.
```

### Incubation Pod (`base.IncubationPod`)

```text
{1}, {Use}: Heal 1{H} from target allied unit.
```

### Scripture of the Departed (`base.ScriptureoftheDeparted`)

```text
Study: Gain {P}. Create a Bone Altar.
```

### Urban Warfare Manual (`base.UrbanWarfareManual`)

```text
Study: Gain {R}. Create an Ammunition Cache.
```

### Civil Defense Protocol (`base.CivilDefenseProtocol`)

```text
Study: Gain {Y}. Create a Shield Station.
```

### Encyclopedia of Mutations (`base.EncyclopediaofMutations`)

```text
Study: Gain {G}. Create a Mutagenic Serum in your hand.
```

### Notorious Raiders (`base.NotoriousRaiders`)

```text
Whenever this unit deals attack damage to a player, draw a card.
```


## Approved paired stat modifier convention

All explicit signed Attack/Health modifiers must display both components, Attack first and Health second, including zero components. Examples: `+1{A}/+0{H}`, `+0{A}/+1{H}`, `-3{A}/-0{H}`. This is formatting only: preserve magnitudes, signs, duration and mechanics. Shield grants, healing and stat comparisons are not paired modifiers.


## Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Puncturing Rounds

ID: `base.PuncturingRounds`; keywords: `{}`.

```text
Target allied unit gains +3{A}/+0{H} until end of turn.
```

### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```
