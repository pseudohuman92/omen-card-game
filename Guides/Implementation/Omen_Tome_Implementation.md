# Omen — Creation and flexible-knowledge Tome implementation guide

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


## Scope
The database now includes 21 new Tomes and five generated-only Assets, preserving all 181 previous records (207 total, 36 Tomes). This is design data only; no implementation code is authorized.

## Study lifecycle
Use the existing Tome study lifecycle, not Action play. Validate controller, hand zone, initiative and available regular study; consume one allowance, purge the Tome, grant normal +1 current and maximum essence exactly once, and grant only specified knowledge. Inspect concrete Tome constructors and ClientActions: Studiable currently executes constructor-supplied additional effect before default resource/purge effect. Ensure knowledge precedes creation without double grants or duplicate study events. Coordinate with Research retirement. Validate exactly one allowed color before mutation; cancellation must not consume resources. Legacy two-knowledge Tomes remain unchanged.

## Data representation
Tomes have null cost/stats, empty knowledgeRequirements, keywords, subtypes and supertypes. Assets have cost 1, matching single-color requirement, null stats and empty keywords/subtypes/supertypes. The approved `generatedOnly: true` field marks five Assets; enforce exclusion from deck construction and ordinary imports, not runtime creation. Confirm schema support. Resolve references by stable ID, not display name. No rarities.

## Infrastructure Tomes and generated Assets

| Tome | Study text | Generated Asset ID | Asset text |
|---|---|---|---|
| Principles of Prediction | Study: Gain {B}. Create a Prediction Terminal. | base.PredictionTerminal | {1}, {Use}: Forecast 1. |
| Applied Regeneration | Study: Gain {G}. Create an Incubation Pod. | base.IncubationPod | {1}, {Use}: Heal 1{H} from target allied unit. |
| Scripture of the Departed | Study: Gain {P}. Create a Bone Altar. | base.BoneAltar | {Use}, Sacrifice an allied unit: Forecast 1. |
| Urban Warfare Manual | Study: Gain {R}. Create an Ammunition Cache. | base.AmmunitionCache | {1}, {Use}: Give target allied unit +1{A}/+0{H} until end of turn. |
| Civil Defense Protocol | Study: Gain {Y}. Create a Shield Station. | base.ShieldStation | {1}, {Use}: Give target allied unit 1{S} until end of turn. |

Create a fresh controlled instance directly in Play using normal zone lifecycle; bypass play costs and knowledge gates; no play event or printed Debt/Forecast. Entry events still occur. Register abilities once. Use normal activation timing and depletion. Bone Altar sacrifice is an activation cost. Validate targets and expiration. No free recurring draw, essence, tokens or permanent growth.

## Acquisition Tomes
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

## Universal Compendium
Neutral Tome, ID base.UniversalCompendium. Text: Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1. Offer all five colors; grant exactly one. No created card or extra knowledge. Normal Tome study lifecycle applies.

## Acceptance tests
- 207 records, 36 Tomes, five generated-only Assets, unique IDs/names; all 15 existing creation targets resolve.
- Fixed and choice knowledge: all legal choices, invalid/multiple choices, cancellation, wrong controller/zone, no allowance; exactly one resource increment and study consumption.
- Legacy Tomes unchanged; creation is not draw or play; entry triggers work; no duplicate effects, Debt or printed Forecast on creation. Hand-created Debt cards incur Debt only on subsequent successful play.
- Activation costs, depletion, targets, temporary shield/Attack expiration, sacrifice/death events, repeated copies, generated-only deck restrictions and zone transitions.
- Forecast privacy and empty deck; hand-limit cleanup; reconnect and choice validation; no stale selections or duplicate creation.
- Compare against ordinary study and two-knowledge Tomes; test Bone Altar sacrifice loops and stacking free Assets.

## Resolved decisions

See approved clarifications below. Verify schema and concrete resource grants; choice UI/protocol implementation remains technical work.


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


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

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


## Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](Omen_Mechanical_Coherence_Implementation.md).

### Universal Compendium

ID: `base.UniversalCompendium`; type: Tome; cost: null; knowledge: `{}`; stats: `null`; keywords: `{}`.

```text
Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1.
```

Explicit neutral Tome exception; Forecast after knowledge grant before study completion.


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

### Mutagenic Serum

```text
Deal 1 damage to a allied unit. If it survives, give it +2{A}/+2{H}.
```

### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

### Directed Evolution

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

### Principles of Prediction

```text
Study: Gain {B}. Create a Prediction Terminal.
```

### Applied Regeneration

```text
Study: Gain {G}. Create an Incubation Pod.
```

### Incubation Pod

```text
{1}, {Use}: Heal 1{H} from target allied unit.
```

### Scripture of the Departed

```text
Study: Gain {P}. Create a Bone Altar.
```

### Urban Warfare Manual

```text
Study: Gain {R}. Create an Ammunition Cache.
```

### Civil Defense Protocol

```text
Study: Gain {Y}. Create a Shield Station.
```

### Encyclopedia of Mutations

```text
Study: Gain {G}. Create a Mutagenic Serum in your hand.
```
