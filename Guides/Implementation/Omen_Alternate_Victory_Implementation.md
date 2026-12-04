# Omen — Alternate victory condition implementation

## Scope

Five approved Assets; design only, no runtime changes authorized. Preserve all existing records and mechanics. The JSON is authoritative.


## Approved alternate victory conditions

Five mono-faction Assets introduce alternate victory through 15 Blue knowledge, three transformed allied units each with at least 7 Attack and 7 Health, 20 soul counters, 25 assault counters, or 5 dominion counters respectively. See this guide. Victory conditions resolve as triggered abilities with ordinary response windows; revalidate the condition at resolution and require the same source Asset to remain in Play under the same controller. Named progress counters clear on leaving Play; copies accumulate independently. Ordinary defeat conditions including failed Debt repayment remain applicable. No new structured keyword. Absolute Dominion awards its qualifying counter before evaluating victory, so the fifth qualifying turn can win. The catalogue now contains 257 records and 26 Transform pairs.

## Card specifications

### The Theory of Everything

ID: `base.TheTheoryofEverything`; cost: 5; knowledge: `{"BLUE":4}`; keywords: `{}`.

```text
At the start of your turn, Forecast 2.
At the end of your turn, if you have at least {B}{B}{B}{B}{B}{B}{B}{B}{B}{B}{B}{B}{B}{B}{B}, you win the game.
```

Check current persistent Blue knowledge at end-turn trigger and resolution; Forecast does not itself grant knowledge. Test 14/15/16 and source removal.

### The Final Evolution

ID: `base.TheFinalEvolution`; cost: 4; knowledge: `{"GREEN":3}`; keywords: `{}`.

```text
Whenever an allied unit Transforms, give it +1{A}/+1{H}.
At the end of your turn, if you control at least three transformed units, each with at least 7{A} and 7{H}, you win the game.
```

Use actual transformed instance state, not merely generated-only definition; count distinct allied units in Play with current Attack and Health at least seven. Test stat loss, damage, control change, death and Transform bonus. Confirm current versus maximum Health and copied transformed forms before runtime implementation.

### The Great Offering

ID: `base.TheGreatOffering`; cost: 4; knowledge: `{"PURPLE":3}`; keywords: `{}`.

```text
Whenever you sacrifice an allied unit, give this Asset a soul counter.
{1}, {Use}, Sacrifice an allied unit: Forecast 1.
At the end of your turn, if this Asset has at least 20 soul counters, you win the game.
```

Count each actual allied sacrifice once, including activation cost; generic destruction does not qualify. Validate essence, depletion and sacrifice before mutation. Test 19/20/21, multiple copies and zone reset.

### Total War

ID: `base.TotalWar`; cost: 4; knowledge: `{"RED":3}`; keywords: `{}`.

```text
Whenever an allied unit attacks, give this Asset an assault counter.
Whenever an allied unit dies during your turn, deal 1 damage to your opponent.
At the end of your turn, if this Asset has at least 25 assault counters, you win the game.
```

Count each accepted allied attacking unit declaration once, not damage packets or blockers. Test multi-unit attacks, rejected declarations, death during controller turn and counter reset. Confirm Killer interaction before runtime implementation.

### Absolute Dominion

ID: `base.AbsoluteDominion`; cost: 5; knowledge: `{"YELLOW":3}`; keywords: `{"Command":1}`.

```text
Command 3: At the start of your turn, Mobilize 1.
Command 5: At the end of your turn, give this Asset a dominion counter.
At the end of your turn, if this Asset has at least 5 dominion counters, you win the game.
```

Command counts all ready allied units for Asset source. Snapshot Command 5 at end-turn event. Resolve qualifying counter award before evaluating victory; allow fifth qualifying turn to win. Victory condition is counter total, not a new Command check. Test 4/5 counters, source removal, threshold changes and end-turn ordering.

## Engine integration and acceptance tests

Use the existing authoritative game-end path, stop subsequent mutations after a terminal result, and preserve normal response and cancellation semantics. Track source instance and controller at trigger and revalidate at resolution; a departed and reentered source must not satisfy the old trigger. Test independent copies, counter reset on zone exit, ordinary lethal and Debt defeat, invalidated conditions, opponent responses and simultaneous victory claims. Clarify simultaneous terminal outcomes, transformed-copy eligibility, Health comparison and Killer attack counting before implementation; no new global tie rule or combat rule is authorized. Verify serialization and AI awareness of progress counters and victory triggers. Balance thresholds are approved but not playtested.
