# Omen — Ash Trample removal

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Ashen Reclaimer

ID: `base.AshenReclaimer`; keywords: `{}`.

```text
Whenever another allied unit dies, this unit gains +1{A}/+0{H} until end of turn.
```

### Crimson Warmonger

ID: `base.CrimsonWarmonger`; keywords: `{"Blitz":1}`.

```text
Whenever another allied unit dies, deal 1 damage to your opponent.
When this unit dies, create 2 Stormtroopers.
```

### Puncturing Rounds

ID: `base.PuncturingRounds`; keywords: `{}`.

```text
Target allied unit gains +3{A}/+0{H} until end of turn.
```

### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

### Reckless Mercenary

ID: `base.RecklessMercenary`; keywords: `{"Debt":3,"Blitz":1,"Transform":1}`.

```text
Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.
```

### Notorious Raiders

ID: `base.NotoriousRaiders`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to a player, draw a card.
```

### Infamous Mercenary

ID: `base.InfamousMercenary`; keywords: `{"Debt":3,"Blitz":1,"FirstStrike":1}`.

```text

```

## Acceptance tests
Verify all Red records lack printed and text-granted Trample, non-Red records unchanged, all costs and stats preserved, 227 records and 21 Transform links retained. Remove obsolete runtime keyword registrations and grant triggers for the seven cards; preserve ordinary combat and external grants. No runtime code changes or gameplay testing in this design commit.
