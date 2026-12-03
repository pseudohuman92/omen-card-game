# Omen — Transform and Graft retirement implementation guide

## Scope
Retrofit six existing units across all five factions. No new independently deck-buildable units. Six generated-only transformed forms are added to the database. Remove Graft from the two existing cards and retire its runtime support in the authorized implementation migration. Preserve unrelated mechanics and IDs.

## Rules and data contract
Transform is Boolean (`Transform: 1` in keywords); its text names the condition and destination. `transformInto` is the stable destination ID. Destination records use `generatedOnly: true`, retain source printed cost and knowledge for rules references, and cannot be independently deck-built or randomly generated; transformed instances may be replayed normally. No chains in this initial set. Transform automatically once per source instance (the transformed form persists across zones) when its condition is met. Evaluate on entry after entry effects, after relevant events and after lasting stat changes, at safe effect checkpoints; finish the current effect and resolve lethal/death checks first. Do not transform a dead or departed unit. No optional choice, payment, stack object, play, draw, death, sacrifice or enter-play event. Emit one transform event.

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

### Discarded Specimen → Recovered Aberration

Source ID: `base.DiscardedSpecimen`; destination: `base.RecoveredAberration`.

Source keywords: `{"Adapt":1,"Transform":1}`; stats: `{"attack":2,"health":2,"shield":0}`.

```text
Transform: This unit has at least 4{A}, excluding temporary bonuses. Transform into Recovered Aberration.
```

Destination keywords: `{"Adapt":1,"Trample":1}`; stats: `{"attack":3,"health":3,"shield":0}`.

```text

```

### The Prime Organism → The Perfect Organism

Source ID: `base.ThePrimeOrganism`; destination: `base.ThePerfectOrganism`.

Source keywords: `{"Harvest":1,"Transform":1}`; stats: `{"attack":6,"health":6,"shield":0}`.

```text
When this unit enters play, give it +1{A}/+1{H} for each other friendly unit that died this turn, up to +3{A}/+3{H}.
Harvest: The first time each turn another allied unit dies, give this unit +1{A}/+1{H}.
Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.
```

Destination keywords: `{"Trample":1,"Regenerate":2}`; stats: `{"attack":7,"health":7,"shield":0}`.

```text
The first time each turn another allied unit dies, give this unit +1{A}/+1{H}.
```

### Pact Keeper → Pact Ascendant

Source ID: `base.PactKeeper`; destination: `base.PactAscendant`.

Source keywords: `{"Transform":1}`; stats: `{"attack":2,"health":4,"shield":0}`.

```text
The first time each turn you incur Debt, Forecast 1. Gain 2{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Pact Ascendant.
```

Destination keywords: `{"Drain":1}`; stats: `{"attack":4,"health":5,"shield":0}`.

```text
The first time each turn you incur Debt, Forecast 2. Gain 3{H}.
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
Transform: This unit survives combat as a blocker on two different turns. Transform into Aegis Marshal.
```

Destination keywords: `{"Vigilance":1,"Reach":1}`; stats: `{"attack":3,"health":4,"shield":2}`.

```text
The first time each turn another allied unit blocks, give it 1{S} until end of turn.
```

## Condition tracking
Neural Analyst: count distinct knowledge-gain events outside study containing Blue, not individual symbols; multi-symbol gain counts once. Discarded Specimen and Prime Organism: check non-temporary effective Attack, including lasting buffs and continuous effects not marked temporary; check after Adapt/Harvest and entry bonuses. Pact Keeper: count actual successfully repaid essence, not debt incurred; sum repayment events while in Play, including multiple obligations paid together. Hit Team: positive attack damage to opposing player, once per global turn; no direct damage or Killer damage to units. Security Officer: completed combat as a blocker, alive after all damage stages and death checks, once per global turn; fully shielded survival counts. Track progress per instance and expose to controller/client. Conditions use current controller's events; preserve event-count progress on control change and across all zones (stat conditions recalculate). Only count qualifying events while in Play as specified; preserve distinct-turn history across zone changes.

## Migration and tests
Inspect existing transform event, zone lifecycle, combat references, Card/Damagable/Playable, event registration, serialization and client rendering. Remove Graft helper and enum only after migrating both cards and verifying no other runtime users; preserve legacy wire compatibility. Add Transform keyword and destination metadata; display condition and evolved preview, update art references and card archive; enforce generated-only restrictions. Test entry threshold, lethal damage, temporary vs lasting stats, multi-symbol gain, debt repayment, multiple combats, same-turn cap, source departure, control change, bounce/replay with persistent transformed form, copies of transformed form, preserved permanent and temporary bonuses and their expiration, granted keyword persistence and expiry, progress across hand/discard/deck and re-entry, unchanged transformed costs and requirements, attachments, damage/shields, depletion, event deduplication, no entry/play/death triggers, combat continuity and reconnect. Verify all 213 records, unique IDs, no active Graft, six source/destination links, unchanged unrelated cards. Run regression suite after separate implementation authorization.

## Approved decisions and thresholds
All stat bonuses persist through transformation; damage and spent shields persist; depletion and deployment history persist; transformed form persists in all zones; progress survives controller changes; legal attachments persist; transform event only; lethal checks precede transformation; combat continues with transformed characteristics; copies use transformed form. Neural Analyst: 3 qualifying events; Discarded Specimen: 4 non-temporary Attack; The Prime Organism: 10 non-temporary Attack; Pact Keeper: 6 essence repaid; Hit Team: 2 distinct turns; Security Officer: 2 distinct turns. Preserve ordinary zone-change modifier cleanup rules independently of form persistence. Untransformed progress persists across all zones. Independently granted keywords persist through transformation with original durations. Transformed forms retain source printed essence cost and knowledge requirements. Recovered Aberration has printed 3/3 and The Perfect Organism printed 7/7; preserved bonuses are added normally.
