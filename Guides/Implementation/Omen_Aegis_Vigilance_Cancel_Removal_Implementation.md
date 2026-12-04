# Omen — Aegis Vigilance and Cancel removal

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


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

### Prohibit

ID: `base.Prohibit`; keywords: `{}`.

```text
Suppress target enemy unit twice.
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

### Aegis High Commander

ID: `base.AegisHighCommander`; keywords: `{"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Command 3: Other allied units gain +1{A}/+1{H}.
```

## Acceptance tests
Verify all Yellow records lack printed or granted Vigilance and Cancel effects; non-Yellow records unchanged. Prohibit adds two counters to one target, including already suppressed units; invalid target follows normal rules. Test High Commander at 0–1, 2, and 3+ other ready units, cumulative bonuses, immediate recalculation and lethal checks. Preserve 227 records and 21 Transform pairs. No runtime changes in this commit.
