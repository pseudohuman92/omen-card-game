# Omen — Build-around engine card implementation

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


## Scope

15 approved mono-faction designs, three per faction; 252 total records, 26 Transform pairs. Design data only. No runtime implementation or balance changes to existing cards authorized. Use the authoritative JSON for exact text and stable IDs. No new named keyword; ritual counters are named state, not a keyword. All five new Units use ordinary deployment and all ten Assets use ordinary persistent lifecycle.

## Card specifications and acceptance criteria

### Recursive Prediction

ID: `base.RecursivePrediction`; type: Asset; cost: 3; knowledge: `{"BLUE":2}`; stats: `null`; keywords: `{}`.

```text
The first time each turn you Forecast, gain {1} this turn for each card you put on the bottom of your deck that way.
```

Expose completed Forecast with the number of inspected cards placed on the bottom, including zero; no hidden identities in public events. Frequency guard applies per source per global turn, even when zero cards are bottomed. Test multiple Forecasts and empty decks.

### Neural Collective

ID: `base.NeuralCollective`; type: Unit — Human Researcher; cost: 3; knowledge: `{"BLUE":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever you play a card with Insight, give this unit +1{A}/+0{H}.
{B}{B}{B}{B}{B} - Other allied units with Insight gain +1{A}/+1{H}.
```

Observe accepted plays with Insight, not direct creation or resolution. Continuous threshold aura recalculates when knowledge, keywords or zone changes; check lethal after Health loss.

### Singularity Protocol

ID: `base.SingularityProtocol`; type: Asset; cost: 5; knowledge: `{"BLUE":3}`; stats: `null`; keywords: `{}`.

```text
The first time each turn you gain {B}, Forecast 2.
Whenever you play an Action with a printed cost greater than the essence paid to play it, deal 1 damage to target enemy unit.
```

Observe accepted Action plays with actual essence paid, including free plays with zero payment; capture printed cost and payment at acceptance. Target selection and cancellation follow ordinary trigger rules. Test free Actions with positive printed cost and zero-cost Actions.

### Symbiotic Colony

ID: `base.SymbioticColony`; type: Asset; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit survives damage, heal 1{H} from another target allied unit.
```

Use actual Health damage survived after lethal checks, not shield-only absorption; exclude the damaged unit from target candidates. Test no eligible target.

### Evolutionary Overseer

ID: `base.EvolutionaryOverseer`; type: Unit — Mutant Scientist; cost: 3; knowledge: `{"GREEN":2}`; stats: `{"attack":2,"health":4,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit gains permanent Attack, heal 1{H} from it.
The first time each turn another allied unit Transforms, draw a card.
```

Observe positive lasting Attack grants, not temporary buffs or continuous aura recalculation. Observe completed Transform of another allied unit; guard draw once per global turn. Printed Attack changes on Transform do not qualify.

### Living Ecosystem

ID: `base.LivingEcosystem`; type: Asset; cost: 4; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit dies, give target allied unit +1{A}/+1{H}.
{G}{G}{G}{G}{G} - Allied units with at least 6{A} have Trample.
```

Observe allied death including sacrifice; choose surviving legal target. Continuous Trample aura uses current Attack, recalculates immediately; non-Red source may grant Trample to Red units.

### Economy of Souls

ID: `base.EconomyofSouls`; type: Asset; cost: 2; knowledge: `{"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you sacrifice an allied unit, gain {1} this turn.
```

Observe sacrifice event once per sacrificed allied unit, not generic death. Temporary essence expires normally. Test token loops and multiple copies; no new cap approved.

### Infernal Accountant

ID: `base.InfernalAccountant`; type: Unit — Demon Collector; cost: 3; knowledge: `{"PURPLE":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever you incur Debt, create a Bat.
Whenever you repay Debt, give each allied Bat +1{A}/+1{H}.
```

Observe Debt incurrence and successful repayment separately. Create Bat directly in Play. Emit one event per successful aggregate repayment, not per obligation; do not trigger on failed repayment or zero Debt due.

### The Endless Funeral

ID: `base.TheEndlessFuneral`; type: Asset; cost: 4; knowledge: `{"PURPLE":3}`; stats: `null`; keywords: `{}`.

```text
Whenever you sacrifice an allied unit, give this Asset a ritual counter.
{Use}, Remove three ritual counters from this Asset: Return target unit card with cost {4} or less from your discard pile to play.
```

Track named ritual counters per Asset instance. Validate target and all costs before mutation; remove exactly three counters and deplete once. Return to Play is not play. Clear ritual counters on leaving Play; re-entry starts at zero. No new global counter policy assumed.

### War Economy

ID: `base.WarEconomy`; type: Asset; cost: 2; knowledge: `{"RED":2}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit deals attack damage to your opponent, gain {2} this turn.
```

Observe positive attack damage to opponent including spillover, not noncombat damage. Once per source per global turn; test off-turn damage and multiple attackers.

### Insurgent Commander

ID: `base.InsurgentCommander`; type: Unit — Human Commander; cost: 3; knowledge: `{"RED":2}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
Whenever another allied unit with Blitz enters play, deal 1 damage to your opponent.
Other allied units with Blitz gain +1{A}/+0{H} during your turn.
```

Entry checks Blitz at event; direct creation qualifies, Transform does not. Continuous Attack bonus applies during controller turn only; recalculate on keyword and controller changes.

### Chain Reaction

ID: `base.ChainReaction`; type: Asset; cost: 4; knowledge: `{"RED":3}`; stats: `null`; keywords: `{}`.

```text
Whenever an Action you control deals damage to an enemy unit, deal 1 damage to your opponent.
Whenever an Action you control kills an enemy unit, create an Explosive Shot in your hand.
```

Preserve Action source identity and controller through damage and lethal events. Trigger once per qualifying damage event and per attributable enemy death; no trigger from the Asset's own damage. Test multi-target Actions, shield-only damage and simultaneous lethal attribution.

### Barrier Recycling System

ID: `base.BarrierRecyclingSystem`; type: Asset; cost: 2; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn. Draw a card.
```

Expose Shield absorption even when no Health damage event occurs. Trigger once per source per global turn on positive absorption by allied unit; no trigger from player Shield or replenishment.

### Logistics Coordinator

ID: `base.LogisticsCoordinator`; type: Unit — Human Officer; cost: 3; knowledge: `{"YELLOW":2}`; stats: `{"attack":2,"health":3,"shield":1}`; keywords: `{"Mobilize":1,"Command":1}`.

```text
Whenever another allied unit is readied by Mobilize, give it 1{S} until end of turn.
Command 3: Other allied units gain +0{A}/+1{H}.
```

Printed Mobilize on entry; Command is presence-based. Observe actual ready transition caused by Mobilize, not suppression-counter consumption. Exclude source from reward; temporary Shield expires normally. Continuous Health bonus rechecks lethal.

### Directorate Headquarters

ID: `base.DirectorateHeadquarters`; type: Asset; cost: 4; knowledge: `{"YELLOW":3}`; stats: `null`; keywords: `{"Command":1}`.

```text
Command 2: At the start of your turn, draw a card.
Command 4: At the end of your turn, Mobilize 2.
Command 6: Allied units gain +2{A}/+2{H}.
```

Asset Command counts all ready allied units. Evaluate triggered thresholds at event and continuous threshold immediately; end-turn Mobilize cannot retroactively satisfy earlier checks. Test start-turn ordering, threshold changes and lethal on aura loss.

## Integration and balance verification

Inspect event payloads, resolution ordering, target validation, continuous modifiers, player resource accounting, AI, serialization and client display. Keep hidden Forecast identities private. Use existing stack and trigger lifecycle; no special bypass. Test multiple copies, controller changes, source departure, cancellation, zone transitions, event attribution and recursion. Stress-test Economy of Souls for unbounded sacrifice loops, Recursive Prediction for excessive essence, Chain Reaction for repeatable ammunition, The Endless Funeral for cheap transformed-unit recursion, and Directorate Headquarters for board lock. Do not silently introduce caps or change approved costs. No gameplay tests performed in this design patch.


## Final approved engine card clarifications

- **Singularity Protocol:** Free Actions qualify when their printed essence cost exceeds zero; compare printed cost against actual essence paid at accepted play, including zero payment. A printed zero-cost Action paid for with zero essence does not qualify.
- **Evolutionary Overseer:** Only positive permanent Attack stat grants qualify for healing. Printed Attack changes on Transform, temporary bonuses and continuous aura recalculations do not qualify. The separate Transform draw trigger remains unchanged.
- **Infernal Accountant:** Emit one successful Debt repayment event per aggregate repayment, regardless of the number of obligations paid. No repayment event on failed payment or when no Debt is due.
- **The Endless Funeral:** Clear ritual counters when the Asset leaves Play. Re-entry starts with zero ritual counters. No change to ordinary counter rules for other cards.

These decisions supersede earlier open questions in the engine card implementation guide. No card text, costs, stats or frequency limits change.

### Additional acceptance tests

Test free positive-cost versus printed zero-cost Actions; permanent Attack grants versus Transform, temporary buffs and aura changes; repayment of multiple obligations in one aggregate payment versus failure or no Debt; and ritual counter reset on bounce, destruction, purge and re-entry.
