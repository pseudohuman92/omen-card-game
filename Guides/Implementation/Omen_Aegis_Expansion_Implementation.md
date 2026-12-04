# Omen — Aegis expansion implementation

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


## Approved Aegis mechanical expansion

Mobilize and Command are primary Yellow mechanics; Suppress and Retaliate are secondary Yellow mechanics. Preserve Shield; Vigilance and cancellation are removed from Aegis only. No hybrid redesigns in this patch.

### Mobilize N
Select up to N distinct depleted allied units, including zero; exclude the source. For each selected unit, if its suppression counter is positive, decrement it by exactly one and leave it depleted, even if the counter becomes zero. Otherwise ready it. Do not restore shields, heal, reset deployment or attack history, or grant additional attack declarations. A readied unit may activate a legal use ability again. Printed Mobilize is a numbered structured keyword. On permanents it triggers whenever the card enters Play, including direct creation and return to Play, not Transform. Actions use Mobilize in ordinary card text, not as a printed keyword. Conditional and triggered Mobilize remain in text.

### Command N
Presence-based structured Command:1 with each threshold in text. Count other ready allied units; for non-unit sources count all ready allied units. Include Defender and deployment-restricted units. Source need not be ready. Continuous effects recalculate immediately including during combat; recheck lethal state after Health bonus loss. Triggered conditions checked at triggering event; activated conditions at acceptance; one-shot Action conditions at resolution start. Do not retroactively deplete attackers if a Vigilance aura disappears. Multiple thresholds independent. Avoid double-counting continuous bonuses.

### Suppress
Named action in text, not structured keyword. Deplete target enemy unit and add one suppression counter, even if already depleted. Each normal ready step consumes one counter instead of readying the unit. Repeated applications stack. Independent readying cannot ready a suppressed unit; Mobilize specifically consumes one counter instead, without readying on that same application. Clear counters on leaving Play; do not remove combat assignments. Preserve all suppression counters through in-place Transform. 

### Retaliate
Presence-based structured Retaliate:1 with Retaliate: prefix in text. Trigger once per completed blocking combat after lethal checks, using the surviving source's form at that event. Shield-only and zero-damage combat qualify. Multiple damage packets do not multiply triggers. Killer attacks do not qualify unless ordinary blocking combat applies. No additional per-turn cap. Combat Intelligence Center observes the same completed-block survival event; retain its existing draw frequency guard, but not for its Command shield reward.

### Templating
Printed Mobilize only in keywords; conditional Mobilize in text. Command and Retaliate are exceptions to keyword text deduplication alongside Harvest and Transform. Suppress is a named action. Preserve essence-before-use and paired stat modifier conventions. Intended catalogue expands by three structured keywords to 23 (six numbered, seventeen presence-based).

## Card specifications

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

### Strategic Reinforcements

ID: `base.StrategicReinforcements`; cost: 4; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Mobilize 2.
Search your deck for a unit card with cost {3} or less, reveal it, and put it into your hand. Then shuffle your deck.
```

### Defense Network

ID: `base.DefenseNetwork`; cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

### Sentry

ID: `base.Sentry`; cost: 1; knowledge: `{"YELLOW":1}`; stats: `{"attack":1,"health":1,"shield":1}`; keywords: `{"Vigilance":1,"Command":1}`.

```text
Command 2: This unit gains +1{A}/+1{H}.
```

### Dropship

ID: `base.Dropship`; cost: 4; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":4,"shield":2}`; keywords: `{"Evasive":1,"Command":1}`.

```text
{Y}{Y}{Y} - {2}: Create a Sentry.
Command 3: This unit gains +1{A}/+1{H}.
```

### Aegis Commander

ID: `base.AegisCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":3,"health":5,"shield":2}`; keywords: `{"Vigilance":1,"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

### Aegis High Commander

ID: `base.AegisHighCommander`; cost: 5; knowledge: `{"YELLOW":3}`; stats: `{"attack":4,"health":6,"shield":3}`; keywords: `{"Vigilance":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

### Aegis Prime

ID: `base.OptimalPrimo`; cost: 6; knowledge: `{"YELLOW":4}`; stats: `{"attack":5,"health":5,"shield":4}`; keywords: `{"Trample":1,"Vigilance":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

### Recon Drone

ID: `base.Drone`; cost: 2; knowledge: `{"YELLOW":1}`; stats: `{"attack":2,"health":1,"shield":1}`; keywords: `{"Evasive":1}`.

```text
{Y}{Y}{Y} - When this unit enters play, Suppress target enemy unit.
```

### Interdiction

ID: `base.Banish`; cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Suppress target enemy unit.
{Y}{Y}{Y}{Y} - Suppress up to two target enemy units instead.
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

## Acceptance tests

Test Mobilize zero/fewer/full distinct targets, self exclusion, direct creation and re-entry, cancellation, Transform not entry, Action lifecycle, legal repeated activations and no extra attacks. Test suppression counter 2 -> 1 -> 0 -> ready across three Mobilize applications, normal ready step decrement, stacked applications, other ready effects blocked, zone reset and ongoing combat. Test Command thresholds for units and Assets, deployment-restricted and Defender units, source depletion, simultaneous readiness changes, continuous lethal checks, trigger snapshot and activation acceptance, Vigilance aura loss without retroactive depletion. Test Retaliate shield-only, zero damage, lethal, multiple packets, Killer exclusion, transformed form at completed combat and no duplicate triggers. Test Defense Network replacement threshold, Interdiction target count, Dropship essence-only activation, Commander end-turn condition, and all 15 records. Evaluate Commander Transform before end-of-turn abilities resolve; test that Defense Network cannot retroactively qualify it. Preserve all 227 records, 21 Transform links and stable IDs. No runtime implementation or balance testing in this commit.


## Final approved Aegis clarifications

Printed Mobilize is restricted to permanents and triggers on entry into Play. Actions express Mobilize in ordinary card text and resolve it in written effect order. Transform preserves all suppression counters. Evaluate Aegis Commander's end-of-turn Transform condition before end-of-turn abilities resolve; Defense Network's subsequent Mobilize cannot retroactively satisfy that check.


## Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

### Guardian Drone

ID: `base.AirBlaster`; keywords: `{"Mobilize":1}`.

```text

```

### Aegis Prime

ID: `base.OptimalPrimo`; keywords: `{"Trample":1,"Command":1}`.

```text
Command 3: This unit gains +2{A}/+2{H}.
Command 5: Other allied units gain +1{A}/+1{H}.
```

### Sentry

ID: `base.Sentry`; keywords: `{"Command":1}`.

```text
Command 2: This unit gains +1{A}/+1{H}.
```

### Security Officer

ID: `base.SecurityOfficer`; keywords: `{"Transform":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

### Aegis Commander

ID: `base.AegisCommander`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

### Aegis Marshal

ID: `base.AegisMarshal`; keywords: `{"Reach":1,"Retaliate":1}`.

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.
Whenever another allied unit blocks, give it 1{S} until end of turn.
```

### Aegis High Commander

ID: `base.AegisHighCommander`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```


## Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, first evaluate the completed Aegis Asset Transform interval, then refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.
