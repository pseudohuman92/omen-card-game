# Omen — Debt implementation guide

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](Omen_Action_Fast_Implementation.md).

## Scope
Companion to Omen_Insight_Forecast_Implementation.md. Debt is primary in Covenant and secondary in Ash. Eleven designs below are now included in the card database (181 total). No implementation changes are authorized.

## Rules and representation
Debt {N}: pay N essence at the beginning of your next own turn, after resource refresh and before beginning-of-turn triggers or discretionary actions. Failure to pay the full total loses the game. Multiple obligations sum; debt belongs to the player and survives source removal. No forgiveness, transfer or postponement. Debt does not grant essence or knowledge. Printed Debt is a numbered keyword; conditional Debt remains in text. Approved: incur printed Debt once on successful resolution before ordinary effects; cancelled cards incur none. Direct creation in Play does not incur printed Debt. Free plays still incur Debt. Emit one incurrence event with player, amount and due turn; repayment is not incurrence.

## Pricing
Immediate printed cost + Debt = estimated equivalent non-Debt cost + 1. For essence-generating cards also require cost + Debt > essence gained, and gain > immediate cost. These are design checks, not runtime restrictions. Benchmarks are estimates. Warn about unaffordable debt rather than prohibiting it. Repayment precedes regular study.

## Server integration
Inspect Card.Keyword, Playable, Player, Turns, Actions, Events, Event, ClientActions, protocol/client state and existing card classes. Add numbered Debt without reusing retired Research wire identifiers. Store obligations by player and next own turn identifier, not source UUID. Evaluate Aegis Asset Transform, refresh essence and permanent Shield, then check total due; after successful repayment draw (none on first turn, one thereafter). If insufficient, invoke existing game-end path and stop turn processing; otherwise spend through standard essence payment (temporary essence first if available), clear obligations exactly once, then draw as specified and process beginning-of-turn events. No partial payment. Preserve later obligations for the next own turn. Expose pending amount and due turn; show immediate cost separately. Ensure copies, cancellation, re-entry, control changes and reconnect cannot duplicate or erase obligations. Approved ordering: Debt first, then Forecast, then ordinary effects. Pact Keeper's ordinary payoff observes incurrence without a frequency cap; its Transform condition separately observes successful repayment.

## Card specifications
Proposed stable IDs; units have species/job subtypes and printed shield 0; spells have null printedStats. No rarity. Printed keywords excluded from text. The 11 records are now integrated; preserve the existing 170 records and stable IDs.

### Infernal Contract

ID: `base.InfernalContract`; type: Action; cost: {1}; knowledge: {P}; stats: null; keywords: `{"Debt":3,"Forecast":1}`.

```text
Draw 2 cards.
```

Incur Debt and Forecast before drawing.
Normal cost benchmark: 3; combined cost: 4.

### Soul Broker

ID: `base.SoulBroker`; type: Unit — Human Occultist; cost: {2}; knowledge: {P}; stats: 3/3; keywords: `{"Debt":3}`.

```text
When this unit enters play, draw a card and lose 2{H}.
```

Entry draws then loses health; direct creation follows general rules.
Normal cost benchmark: 4; combined cost: 5.

### Death Warrant

ID: `base.DeathWarrant`; type: Fast Action; cost: {1}; knowledge: {P}{P}; stats: null; keywords: `{"Debt":4}`.

```text
Destroy target enemy unit.
```

Validate enemy target; fully invalidated resolution incurs no Debt.
Normal cost benchmark: 4; combined cost: 5.

### Forbidden Resurrection

ID: `base.ForbiddenResurrection`; type: Action; cost: {3}; knowledge: {P}{P}; stats: null; keywords: `{"Debt":3}`.

```text
Return target unit card with cost {5} or less from your discard pile to play.
{P}{P}{P}{P} - Return a unit card with cost {7} or less instead.
```

Upgrade replaces cost cap; select legal discard target and use zone lifecycle; revival is not play.
Normal cost benchmark: 5; combined cost: 6.

### Pact Keeper

ID: `base.PactKeeper`; type: Unit — Demon Occultist; cost: {3}; knowledge: {P}{P}; stats: 2/4; keywords: `{}`.

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```

One trigger per turn per source; Forecast then heal controller.

### Creditor of Souls

ID: `base.CreditorofSouls`; type: Unit — Demon Collector; cost: {4}; knowledge: {P}{P}{P}; stats: 6/6; keywords: `{"Debt":4,"Drain":1,"Trample":1}`.

```text
When this unit enters play, your opponent loses 3{H} and you gain 3{H}.
```

Health loss is not damage; do not trigger Drain from this effect.
Normal cost benchmark: 7; combined cost: 8.

### Emergency Reserve

ID: `base.EmergencyOverdrive`; type: Action; cost: {1}; knowledge: {R}; stats: null; keywords: `{"Debt":3}`.

```text
Gain {3} this turn.
```

Temporary essence only; net loss 1 across turns.
Normal cost benchmark: 3; combined cost: 4.

### Reckless Mercenary

ID: `base.RecklessMercenary`; type: Unit — Human Mercenary; cost: {2}; knowledge: {R}; stats: 4/3; keywords: `{"Debt":3,"Blitz":1,"Trample":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

Printed keywords only.
Normal cost benchmark: 4; combined cost: 5.

### All or Nothing

ID: `base.BorrowedVictory`; type: Action; cost: {3}; knowledge: {R}{R}{R}; stats: null; keywords: `{"Debt":4}`.

```text
Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.
```

Apply temporary modifiers to current allies; expire normally.
Normal cost benchmark: 6; combined cost: 7.

### Desperate Bargain

ID: `base.LastCredit`; type: Action; cost: {2}; knowledge: {P}{R}; stats: null; keywords: `{"Debt":4}`.

```text
Gain {4} this turn. Draw a card.
```

Temporary essence only; net loss 2 across turns.
Normal cost benchmark: 5; combined cost: 6.

### Doomsday Cultist

ID: `base.DoomsdayCultist`; type: Unit — Human Cultist; cost: {3}; knowledge: {P}{R}; stats: 3/2; keywords: `{"Blitz":1}`.

```text
When this unit dies, deal 3 damage to your opponent.
{P}{P}{R}{R} - When this unit enters play, you may incur Debt {3}. If you do, give it +2{A}/+2{H}.
```

Optional entry obligation; decline means no buff or debt; benchmark applies only to upgraded branch.
Normal cost benchmark: 5; combined cost: 6.

## Acceptance tests
- Exact, surplus and insufficient repayment; multiple debts; no partial payment; game ends before start-turn effects; first turn and opponent-turn incurrence; regular study cannot rescue due debt.
- Source death, control change, cancellation, free play, copies, direct creation, reconnect, duplicate resolution and game already ended.
- Pact Keeper cap, multiple sources, event ordering and no trigger on repayment; Forecast privacy and ordering.
- Temporary essence gain and expiry; printed costs unchanged; both pricing checks for resource spells.
- Each card's targeting, knowledge thresholds, optional choices, recursion, health loss, damage and temporary buffs; no unintended death or play events.
- Database: 181 after integration, unique IDs/names, existing 170 unchanged, canonical symbols, no rarity; run regression suite after authorized code changes.

## Resolved decisions

See approved clarifications below. Technical verification of subtype support and balance testing remains required.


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
- Turn start: refresh essence and replenish permanent Shield, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


## Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](Omen_Frequency_Review_Implementation.md).

### Synaptic Symbiote

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

### Pact Keeper

```text
Whenever you incur Debt, Forecast 1. Gain 1{H}.
Transform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.
```


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

### Creditor of Souls

ID: `base.CreditorofSouls`. Cost: 4; knowledge: `{"PURPLE":3}`; stats: `{"attack":5,"health":5,"shield":0}`; keywords: `{"Debt":4,"Drain":1,"Trample":1}`.

```text
When this unit enters play, your opponent loses 3{H} and you gain 3{H}.
```

### All or Nothing

ID: `base.BorrowedVictory`. Cost: 3; knowledge: `{"RED":3}`; stats: `null`; keywords: `{"Debt":4}`.

```text
Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.
```

### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```


## Final approved shield refresh ordering

At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Reckless Mercenary

ID: `base.RecklessMercenary`; keywords: `{"Debt":3,"Blitz":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```


## Final approved Asset Transform clarifications

Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

Turn-start order: close Aegis observation interval and evaluate its Transform; refresh essence and replenish permanent Shield; repay Debt; draw subject to first-turn exception; resolve ordinary start-of-turn abilities, including newly transformed Iron Citadel. Test partial interval exclusion, three complete nonconsecutive intervals, interrupted windows, controller changes, preserved banked progress, and same-turn Iron Citadel trigger. No change to other turn-start ordering.
