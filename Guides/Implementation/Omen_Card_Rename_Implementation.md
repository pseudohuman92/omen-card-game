# Omen — Card display-name migration

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


## Scope
Apply the 67 approved display-name changes below. Stable IDs, transformInto links, costs, stats, keywords, types and gameplay remain unchanged. The separate mechanical issues identified during the naming review are not approved mechanical changes and must not be fixed as part of this migration.

## Mapping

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

## Coding agent instructions
- Inspect Server card constructors and registries, Client card data and display logic, Website card archive, deck import/export, tests and artwork lookup. Update display names and explicit name references using the mapping, not global substring replacement. Preserve stable IDs and class names unless separately authorized. Resolve creation and transformation by stable ID. Do not rename unrelated cards containing words such as Drone or Fortress.
- Inventory existing artwork before moving files. Migrate name-based PNG paths and references to the new display names where assets exist; preserve artwork content and avoid overwriting collisions. Update external artwork sync mappings and caches as needed. Missing art must be reported, not invented. Prefer ID-based lookup where supported. Maintain legacy name aliases for imports if needed; never change saved stable IDs.
- Update all runtime card descriptions to match the authoritative JSON, including Tome creation and Transform destination names. Check grammar around renamed cards and preserve mechanics. Do not implement the separate balance or wording issues from the review without approval.
- Test all 228 records, 67 renamed cards, 21 Transform links, all Tome creation targets, old deck imports, artwork lookup, server/client serialization and website display. Verify no gameplay fields changed. No runtime or artwork changes are included in this design commit.


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

### Regenerative Mutant

ID: `base.RapidRegenerator`. Cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{"Regenerate":2,"Adapt":1,"Transform":1}`.

```text
Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.
```

### Mutation Inducer

ID: `base.MutationCatalyst`. Cost: 4; knowledge: `{"GREEN":3}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.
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

### Troop Carrier

ID: `base.DeploymentTruck`. Cost: 3; knowledge: `{"RED":2}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Blitz":1}`.

```text
When this unit dies, create 2 Stormtroopers.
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

### Necrobiotic Reactor

ID: `base.DeathfedGrowth`. Cost: 5; knowledge: `{"GREEN":2,"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

Aerial Raider (`base.SkyMarcher`) is retired from the active database; historical references are migration-only.


## Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](Omen_Mechanical_Coherence_Implementation.md).

### Neural Overload

ID: `base.KnowledgeOverload`; type: Action; cost: 4; knowledge: `{"BLUE":3}`; stats: `null`; keywords: `{"Forecast":1}`.

```text
Return target enemy unit to its controller's hand.
{B}{B}{B}{B}{B} - Put that unit on top of its controller's deck instead.
```

Printed Forecast resolves before ordinary effects; knowledge snapshot determines replacement.

### Genetic Reconstruction

ID: `base.GeneticMemory`; type: Action; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G} - Give that unit card +1{A}/+1{H}.
```

Mandatory selection if any unit revealed; no selection if none. Apply lasting modifier to selected instance in hand.

### Blood Communion

ID: `base.InfuseLife`; type: Fast Action; cost: 2; knowledge: `{"PURPLE":1}`; stats: `null`; keywords: `{}`.

```text
Additional Cost — Sacrifice an allied unit.
Gain {H} equal to the sacrificed unit's remaining Health. Draw 2 cards.
```

Capture remaining Health immediately before sacrifice; preserve Fast and cost 2.

### Reanimation Chamber

ID: `base.Reanimator`; type: Asset; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit without the Bat subtype dies, create a Bat and lose 1{H}.
```

Check subtype at death, not name or ID.

### Incendiary Doctrine

ID: `base.Prefire`; type: Asset; cost: 3; knowledge: `{"RED":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit attacks, deal 1 damage to your opponent.
```

One trigger per attacking unit; no frequency cap.

### Guardian Drone

ID: `base.AirBlaster`; type: Unit Machine Artillerist; cost: 3; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":2,"shield":2}`; keywords: `{"Vigilance":1}`.

```text

```

No damage immunity or bounce; preserve stable ID and stats.

### Forced Withdrawal

ID: `base.Disassemble`; type: Fast Action; cost: 2; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Return target allied unit to your hand. Draw a card.
{Y}{Y}{Y} - Mobilize 1.
```

Use approved target invalidation and independent-effect rules.

### Combat Retrofit

ID: `base.MassUpgrade`; type: Action; cost: 3; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Each allied unit gains 1{S}.
```

Permanent shield grant; ordinary replenishment.

### Barrier Discharge

ID: `base.ShieldBarrage`; type: Fast Action; cost: 1; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Remove all current shields from target allied unit. Deal damage to target enemy unit equal to the number of shields removed this way.
```

Consume current shields only, preserve permanent maximum; count actual removed shields.

### Combat Intelligence Center

ID: `base.CommandCenter`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

Positive current shield transitions to zero due to damage; qualifies even if unit dies; no trigger for expiry or voluntary removal.

### Mobile Fortress

ID: `base.Fortress`; type: Unit Machine Defender; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":0,"health":5,"shield":5}`; keywords: `{"Defender":1,"Transform":1}`.

```text
{1}, {Use}: Target allied unit gains 2{S}.
Transform: This unit grants a total of at least 6{S} to other allied units. Transform into Mobile Citadel.
```

Count actual shield grants from its own resolved ability to other allied units only.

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


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Shock Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```

### Mutagenic Serum

```text
Deal 1 damage to a allied unit. If it survives, give it +2{A}/+2{H}.
```

### Incendiary Strike

```text
Deal damage to any enemy equal to the number of {R} you have.
```

### Phase Disruptor

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

### Ballistic Analysis

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```
