# Omen — Approved mechanical review corrections

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


## Riotborn Predator
ID base.RiotbornPredator. Preserve cost {3}, knowledge {G}{R}{R}, stats 3/2, shield 0 and subtypes. Keywords Blitz and Trample. Replace entry effect with:
```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```
Count positive attack damage to the opposing player, including Trample spillover, not direct damage or Killer damage to units. No per-turn cap; apply lasting bonus after lethal checks if still in Play. Preserve Rageborn Mutant unchanged.

## Protective Field
ID base.ProtectiveField. Preserve Fast, cost and requirements.
```text
Target allied unit gains 1{S} until end of turn.
{Y}{Y} - That unit gains 1{S} instead.
```
Snapshot knowledge before resolution. Base grants temporary current shield only; upgraded branch replaces base with lasting 1 shield, using ordinary permanent shield semantics. Do not grant both.

## Ammo Factory
ID base.AmmoFactory. Preserve cost and requirements.
```text
At the start of your turn, create an Explosive Shot in your hand.
```
Trigger only at controller's turn start, after approved refresh, Debt and normal draw sequence. Create a fresh base.ExplosiveShot in hand; no draw event, no deck mutation, normal hand rules apply.

## Funeral Sentinel
ID base.FuneralSentinel. Cost {2}, knowledge {P}{Y}, stats 2/3, shield 1, no keywords. Preserve Human Sentinel subtypes.

```text
When this unit dies, return target unit card with cost {1} or less from your discard pile to your hand.
```

On death return a legal unit card with printed cost at most 1 from your discard pile to hand. Skip if no legal target; revalidate at resolution. This is neither drawing nor playing. Test eligible and ineligible targets, empty discard and target invalidation.

## Unchanged
Interdiction and Prohibit intentionally remain distinct cost/knowledge variants.

## Tests
Verify every qualifying damage event, no entry bonus, no growth on lethal damage or non-attack damage; temporary versus lasting shield and replacement rather than addition; Ammo Factory only on own turn, exactly one creation per trigger and no draw event. Preserve all 228 records and unrelated cards. No implementation code changes authorized.


## Approved frequency review overrides

The following current card texts supersede any earlier conflicting specifications, frequency guards or effect magnitudes in this guide. Remove old caps for these abilities only; retain other timing and Transform progression rules. See [frequency review implementation](Omen_Frequency_Review_Implementation.md).

### Riotborn Predator

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```
