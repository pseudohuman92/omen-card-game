# Omen — Approved mechanical coherence implementation

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


22 approved redesigns; 227 records and 21 Transform pairs remain. Stable IDs preserved. This guide supersedes earlier conflicting specifications. No runtime changes authorized.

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

### Tissue Transplant

ID: `base.TissueTransplant`; type: Action; cost: 3; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Give target allied unit +2{A}/+2{H}. Heal all damage from it.
{G}{G}{G}{G} - Give it Regenerate 1.
```

Use ordinary keyword stacking rules; count only actual healing.

### Blood Communion

ID: `base.InfuseLife`; type: Fast Action; cost: 2; knowledge: `{"PURPLE":1}`; stats: `null`; keywords: `{}`.

```text
Additional Cost — Sacrifice an allied unit.
Gain {H} equal to the sacrificed unit's remaining Health. Draw 2 cards.
```

Capture remaining Health immediately before sacrifice; preserve Fast and cost 2.

### Assassin

ID: `base.Assassin`; type: Unit Human Assassin; cost: 1; knowledge: `{"PURPLE":1}`; stats: `{"attack":1,"health":1,"shield":0}`; keywords: `{"Deadly":1,"Transform":1}`.

```text
Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.
```

Count distinct enemy deaths attributable to allied Deadly combat sources, including Assassin; preserve progress across zones and control changes; lethal checks first.

### Reanimation Chamber

ID: `base.Reanimator`; type: Asset; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit without the Bat subtype dies, create a Bat and lose 1{H}.
```

Check subtype at death, not name or ID.

### Barracks

ID: `base.Barracks`; type: Asset; cost: 3; knowledge: `{"RED":1}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.
```

Require two distinct units in a single accepted declaration; do not aggregate declarations.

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

### Security Officer

ID: `base.SecurityOfficer`; type: Unit Human Guardian; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Vigilance":1,"Transform":1}`.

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

### Coordinated Barrage

ID: `base.CoordinatedBarrage`; type: Fast Action; cost: 3; knowledge: `{"RED":2,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.
Each attacking allied unit gains 1{S} until end of turn.
```

Count distinct surviving allied units that attacked this turn at resolution; shields only to currently attacking allied units.

### Vanguard Captain

ID: `base.VanguardCaptain`; type: Unit Human Commander; cost: 3; knowledge: `{"RED":1,"YELLOW":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Vigilance":1}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

Retain Vigilance; no shield grant.

### Quantum Engineer

ID: `base.QuantumEngineer`; type: Unit Human Technician; cost: 3; knowledge: `{"BLUE":3}`; stats: `{"attack":3,"health":5,"shield":0}`; keywords: `{}`.

```text
{Use}: Gain {2} this turn. Forecast 1.
```

Forecast after essence gain; preserve existing activation rules.

### Universal Compendium

ID: `base.UniversalCompendium`; type: Tome; cost: null; knowledge: `{}`; stats: `null`; keywords: `{}`.

```text
Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1.
```

Explicit neutral Tome exception; Forecast after knowledge grant before study completion.

## Migration and acceptance tests

Guardian Drone retains base.AirBlaster; migrate display name, art references and legacy aliases (Air Blaster and Repulsion Drone). Verify all 22 definitions against JSON. Test knowledge snapshots, mandatory selection and empty reveal, lasting hand modifiers, sacrifice Health snapshot, Bat subtype exclusion, single attack declaration, shield depletion including lethal damage, temporary shield absorption, permanent shield replenishment, Forecast completion with empty deck, paid purge activation, distinct surviving attackers versus current combat assignment, and Transform persistence. Preserve all unrelated cards and existing frequency restrictions. Verify engine keyword stacking and event attribution against approved rules; ask user if an unresolved design choice emerges. No gameplay balance or runtime tests performed.


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Barracks

```text
At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.
```

### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```


## Approved Aegis expansion overrides

Latest specifications supersede earlier conflicting card definitions and conditions. See [Aegis expansion](Omen_Aegis_Expansion_Implementation.md).

### Guardian Drone

ID: `base.AirBlaster`; cost: 3; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":2,"shield":2}`; keywords: `{"Vigilance":1,"Mobilize":1}`.

```text

```

### Forced Withdrawal

ID: `base.Disassemble`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Return target allied unit to your hand. Draw a card.
{Y}{Y}{Y} - Mobilize 1.
```

### Mobile Citadel

ID: `base.Citadel`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":2,"health":6,"shield":6}`; keywords: `{"Defender":1,"Reach":1}`.

```text
{1}, {Use}: Target allied unit gains 3{S}.
{2}, {Use}: Suppress target enemy unit.
```

### Security Officer

ID: `base.SecurityOfficer`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":3,"shield":1}`; keywords: `{"Vigilance":1,"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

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

### Guardian Drone

ID: `base.AirBlaster`; keywords: `{"Mobilize":1}`.

```text

```

### Security Officer

ID: `base.SecurityOfficer`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

### Vanguard Captain

ID: `base.VanguardCaptain`; keywords: `{}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```


## Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.
