# Omen — Asset Transform implementation

## Approved Asset Transform cycle

Transform is universal on Units and Assets. Five new deck-buildable Assets cost 2 essence and require two knowledge of their faction; their generated-only transformed forms retain the same cost and requirements. Asset-to-Unit and Asset-to-Asset transitions preserve instance identity, ownership, controller, zone, original deployment history, legal attachments and applicable modifiers. Asset-to-Unit readies the new Unit (explicit exception to normal Transform depletion preservation); Asset-to-Asset preserves depletion. No entry, play, creation or death event is emitted, only Transform. Use destination printed stats for Asset-to-Unit, with no invented prior damage or shield expenditure. Preserve existing Unit Transform rules.

For Parallax, Strain, Covenant and Ash, count at most one qualifying controller turn per instance, non-consecutive, with threshold three. Observe only while the source is in Play, on its controller's turn. Evaluate before other end-of-turn abilities resolve. Parallax requires completed Forecast inspecting at least one card; Strain requires allied survival of actual Health damage; Covenant requires allied sacrifice; Ash requires combat or non-combat damage to opponent (actual Health damage under existing damage convention). Preserve accumulated progress across zones. No retroactive event credit.

Aegis observes the entire interval between starts of its controller's turns, requiring no actual player Health damage; shield-only damage and non-damage Health loss do not disqualify. Its interval necessarily closes at turn start, not end of turn. Proposed operational interpretation pending confirmation: require a full interval with Asset continuously in Play under the same controller; first partial interval after entry does not count; evaluate at next controller turn start before other start-turn abilities, with exact placement relative to refresh/Debt/draw pending approval. For other Assets, whether an observed qualifying event remains eligible after leaving/reentering in the same turn or changing controller before the checkpoint requires confirmation. Do not invent these edge-case rules in runtime.

All initial and transformed abilities are approved. No new keyword. Existing frequency restriction guideline applies; Oracle's draw cap is intentional.

## Card specifications

### Probability Engine

ID: `base.ProbabilityEngine`; type: Asset ; cost: 2; knowledge: `{"BLUE":2}`; stats: `null`; keywords: `{"Transform":1}`; generated-only: false.

```text
{1}, {Use}: Forecast 1.
Transform: At the end of your turn, You have completed a Forecast that inspected at least one card on three of your turns while this Asset is in play. Transform into Oracle of Singularity.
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
Transform: At the end of your turn, An allied unit has survived actual Health damage on three of your turns while this Asset is in play. Transform into The Progenitor.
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
Transform: At the end of your turn, You have sacrificed an allied unit on three of your turns while this Asset is in play. Transform into The Unhallowed.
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
Transform: At the end of your turn, You have dealt damage to your opponent on three of your turns while this Asset is in play. Transform into Doomsday Arsenal.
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
Transform: At the start of your turn, You have completed three intervals between the starts of your turns without taking Health damage while this Asset is in play. Transform into The Iron Citadel.
```

### The Iron Citadel

ID: `base.TheIronCitadel`; type: Asset ; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{"Command":1}`; generated-only: true.

```text
At the start of your turn, gain 3{S} until end of turn. Mobilize 2.
Command 3: Other allied units gain +1{A}/+1{H}.
{2}, {Use}: Suppress target enemy unit twice.
```

## Acceptance tests
Test three nonconsecutive qualifying turns, multiple events per turn, opponent turns excluded except Aegis, entry observation boundaries, empty Forecast, shield-only damage, lethal survival, sacrifice versus destruction, opponent damage versus Health loss, end-turn checkpoint before triggers, full Aegis intervals once clarified, type changes, readying exception, preserved deployment history, legal attachments, no entry events, generated-only replay and copying, 237 unique records and 26 valid Transform links. Verify transformed Unit replay balance at cost 2. No runtime code changes.
