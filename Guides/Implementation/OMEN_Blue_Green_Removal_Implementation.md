# Omen — Blue & Green Removal Spells: Implementation Specification

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](Omen_Action_Fast_Implementation.md).

**Status:** Design specifications for 26 cards. Java implementations are **not** included; do not change implementation code without explicit authorization.
**Source of truth:** [omen_cards.json](../omen_cards.json). This document specifies eight newly added card records. The database now has 125 cards (8 earlier removal cards plus 18 faction-improvement cards).
**References:** [Omen Rules Reference](../OMEN_Rules_Reference.md), [Card Text Conventions](../OMEN_Card_Text_Conventions.md).

## 1. Card definitions

### 1. Neural Shutdown

- **ID:** `base.NeuralShutdown`
- **Type:** Fast Action
- **Cost:** `{2}`
- **Knowledge:** `{B}`
- **Card text:**

```text
Deplete target enemy unit.
{B}{B}{B} - Return it to its controller's hand instead.
```

### 2. Cognitive Suppression

- **ID:** `base.CognitiveSuppression`
- **Type:** Fast Action
- **Cost:** `{3}`
- **Knowledge:** `{B}{B}`
- **Card text:**

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

### 3. Spatial Displacement

- **ID:** `base.CalculatedErasure`
- **Type:** Action
- **Cost:** `{4}`
- **Knowledge:** `{B}{B}{B}`
- **Card text:**

```text
Return target enemy unit to its controller's hand.
{B}{B}{B}{B}{B} - Put it on top of its controller's deck instead.
```

### 4. Reality Rejection

- **ID:** `base.RealityRejection`
- **Type:** Action
- **Cost:** `{5}`
- **Knowledge:** `{B}{B}{B}{B}`
- **Card text:**

```text
Return target enemy unit to its controller's hand.
6{B} - Purge that unit instead.
```

### 5. Predatory Instinct

- **ID:** `base.PredatoryInstinct`
- **Type:** Fast Action
- **Cost:** `{2}`
- **Knowledge:** `{G}`
- **Card text:**

```text
Target allied unit and target enemy unit deal damage equal to their Attack to each other.
If your unit survives, heal 2{H} from it.
```

### 6. Savage Pounce

- **ID:** `base.SavagePounce`
- **Type:** Fast Action
- **Cost:** `{3}`
- **Knowledge:** `{G}{G}`
- **Card text:**

```text
Target allied unit deals damage equal to its Attack to target enemy unit.
{G}{G}{G} - If that damage kills the enemy unit, give the allied unit +1{A}/+1{H}.
```

### 7. Natural Selection

- **ID:** `base.NaturalSelection`
- **Type:** Action
- **Cost:** `{4}`
- **Knowledge:** `{G}{G}`
- **Card text:**

```text
Destroy target enemy unit with less Attack than target allied unit.
{G}{G}{G}{G} - If the enemy unit is destroyed this way, give the allied unit +1{A}/+1{H}.
```

### 8. Apex Predation

- **ID:** `base.ApexPredation`
- **Type:** Action
- **Cost:** `{5}`
- **Knowledge:** `{G}{G}{G}`
- **Card text:**

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

## 2. Integration instructions for the coding agent

1. **Inspect the actual Java engine first.** Read `Server/src/main/java/com/visitor/card/properties/{Playable,Damagable}.java`, `Server/src/main/java/com/visitor/game/parts/{ClientActions,Actions,Combat,Turns,Stack,Events}.java`, and the existing `com.visitor.sets.base` spell implementations.
2. **Implement all eight spell classes**, matching existing constructors (normally `(Game, UUID)`), card types, costs, knowledge thresholds, timing, target predicates, and ephemeral resolution. The JSON and display text do not execute rules automatically.
3. **Use the right speed:** Cantrip is fast; Ritual is slow. Cantrip does not inherently draw a card.
4. **Do not spend knowledge** for upgrades. Knowledge checks are thresholds. The base cost is numeric essence; `{B}` and `{G}` denote persistent knowledge.
5. **Validate targets at announcement** and safely handle target zone changes by resolution. For Green spells require an allied unit and enemy unit in Play, and distinct enemy units where multiple are selected.
6. **Do not confuse damage with combat.** Spell damage should not invoke normal attack/block procedures, Killer, or Trample unless the engine explicitly implements that interaction.
7. **Use zone movement helpers** for bounce, deck-top placement, and purge, preserving correct cleanup, controller, and death-trigger semantics.
8. **Preserve all existing database records.** These eight entries are additive and have no rarity.

## 3. Blue-specific implementation details

### Neural Shutdown

Base: deplete/exhaust target enemy unit. At three Blue knowledge, **replace** exhaustion with return to controller's hand. Verify the engine's depletion/ready terminology; the upgraded branch must not also exhaust.

### Cognitive Suppression

Base: apply -3 Attack until end of turn. At four Blue knowledge, **add** a restriction preventing the unit from attacking or blocking during its controller's next turn. This is not equivalent to ordinary depletion: the restriction must survive normal readying and expire at the right boundary. Check whether the engine supports negative temporary Attack modifiers; if not, add a safe modifier API. Clear restriction on leaving Play. Effective Attack is floored at zero.

### Spatial Displacement

Base: return the enemy unit to its controller's hand. At five Blue knowledge, replace the destination with the **top of its controller's deck**. Verify `Deck.putToTop` ordering and use correct lifecycle cleanup. Do not return to hand before moving to deck.

### Reality Rejection

Base: return the enemy unit to hand. At six Blue knowledge, **purge instead**. Purge does not emit death events.

## 4. Green-specific implementation details

### Predatory Instinct

At resolution snapshot both units' current Attack. Each deals that much damage to the other. This should be simultaneous damage: do not let the first damage application change or prevent the second damage unless the engine's defined semantics require it. Process lethal state and events, then if the allied unit remains alive in Play, heal 2. Test shield absorption, Adapt, and death triggers.

### Savage Pounce

Allied unit deals damage equal to current Attack; at three Green knowledge grant +1{A}/+1{H} only if that damage kills the enemy.

### Natural Selection

Compare current Attack values; destroy only if allied Attack is strictly greater. At four Green knowledge grant +1{A}/+1{H} only if destruction succeeds.

### Apex Predation

Choose one allied unit and up to two **distinct** enemy units. Snapshot allied Attack and deal that amount of spell damage to each chosen enemy. Then heal all damage from the allied unit. Zero enemy targets are legal; heal the allied unit even with zero enemies. Test partial target invalidation and shielded enemies.

## 5. Engine integration risks

| Area | Risk / requirement |
|---|---|
| Exhaust | Map to existing depletion semantics |
| Next-turn lockdown | Explicit temporary attack/block restriction and cleanup |
| -3 Attack | Negative temporary modifier support |
| Return to hand | Correct zone and controller; clean modifiers |
| Deck-top placement | Verify ordering and owner/controller semantics |
| Purge from Play | Correct removal without unintended death effects |
| Mutual damage | Simultaneous damage and event ordering |
| Survival / Adapt | Correct timing after damage and lethal checks |
| Delayed death | Track the intended enemy target through the turn |
| Multi-target spells | Distinct targets and safe partial invalidation |

## 6. Required tests

- Play legality: insufficient essence, insufficient knowledge, wrong speed/phase, wrong initiative, invalid targets.
- Threshold boundaries: below, at, and above each upgrade threshold.
- Blue: exhaustion vs bounce; lockdown expiration; -Attack expiration; bounce vs deck-top vs purge destinations.
- Green: shield absorption, simultaneous damage, Adapt triggers, lethal/nonlethal cases, correct permanent bonuses, and healing.
- Multiple targets: one/two enemies, duplicates, target leaving play, zero-target legality as resolved by the designer.
- Regression: JSON parses, all 107 IDs/names are unique, no rarity fields, old cards unchanged.

## 7. Resolved design decisions

See approved clarifications below.

**Repository publication policy:** The user explicitly authorized publishing this design document and JSON addition. Further implementation changes, commits, or pushes require fresh explicit authorization.


---

# Part II — Faction Improvement Expansion (18 Additional Cards)

These 18 cards address faction gaps: Blue knowledge payoffs (2), Green card advantage and Assets (4), Purple recursion and sacrifice (3), Red aggressive card draw (2), and Yellow defensive infrastructure (7). They are now included in `Guides/omen_cards.json` on `main`, bringing the database to 125 cards. The instructions below are for a coding agent; **do not modify implementation code without separate authorization**.

## Card specifications and implementation notes

### Phase Disruptor

- ID: `base.PhaseInterceptor`
- Type: Unit — Machine Sentinel
- Cost: `{3}`; knowledge: `{B}{B}`
- Printed stats: 2/3, Shield 0; keywords: none

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

**Implementation:** On entering play target an enemy unit. At four Blue knowledge bounce it INSTEAD of exhausting. Verify whether the engine supports a targeted enters-play trigger and that it does not require a target if no enemies exist.

### Singularity Manifestation

- ID: `base.SingularityManifestation`
- Type: Unit — Alien Anomaly
- Cost: `{6}`; knowledge: `{B}{B}{B}{B}`
- Printed stats: 5/5, Shield 0; keywords: {"Evasive":1}

```text
6{B} - This unit gains +3{A}/+3{H} and Trample.
```

**Implementation:** Apply a CONTINUOUS +3/+3 and Trample at six Blue knowledge; do not permanently add modifiers repeatedly. Recalculate when controller or knowledge changes. Ensure Evasive is structured.

### Genetic Reconstruction

- ID: `base.GeneticMemory`
- Type: Action
- Cost: `{2}`; knowledge: `{G}{G}`
- Printed stats: N/A; keywords: none

```text
Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G} - Give that unit card +1{A}/+1{H}.
```

**Implementation:** Return a unit card from discard to hand. At three Green knowledge apply a persistent +1/+1 modifier to that card in hand. Verify that off-battlefield modifiers survive the move and future play.

### Survival of the Fittest

- ID: `base.SurvivaloftheFittest`
- Type: Action
- Cost: `{3}`; knowledge: `{G}{G}`
- Printed stats: N/A; keywords: none

```text
Reveal the top 4 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G}{G} - Put up to two unit cards into your hand instead.
```

**Implementation:** Reveal top four cards, select one unit, or up to two units at four Green knowledge; bottom the rest in chosen order. Handle fewer than four cards and zero eligible units, and verify deck ordering.

### Regenerative Chamber

- ID: `base.RegenerativeChamber`
- Type: Asset
- Cost: `{3}`; knowledge: `{G}{G}`
- Printed stats: N/A; keywords: none

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

**Implementation:** Whenever an allied unit survives actual Health damage, heal 1{H} from it; at three Green knowledge give it +1{A}/+0{H}. Fully shield-absorbed damage does not qualify.

### Evolutionary Crucible

- ID: `base.EvolutionaryCrucible`
- Type: Asset
- Cost: `{4}`; knowledge: `{G}{G}{G}`
- Printed stats: N/A; keywords: none

```text
At the end of your turn, if you control a unit with greater Attack than its printed Attack, draw a card.
```

**Implementation:** At your end step draw once if any allied unit has current Attack above its printed Attack. Temporary Attack buffs count.

### Grave Retrieval

- ID: `base.GraveRetrieval`
- Type: Action
- Cost: `{2}`; knowledge: `{P}`
- Printed stats: N/A; keywords: none

```text
Return target unit card from your discard pile to your hand. Lose 2{H}.
{P}{P}{P} - Return up to two unit cards instead.
```

**Implementation:** Return one unit from discard to hand and lose 2 health. At three Purple knowledge return up to two instead, but pay health loss once. Confirm target selection counts and ordering.

### Soul Archivist

- ID: `base.SoulArchivist`
- Type: Unit — Human Necromancer
- Cost: `{4}`; knowledge: `{P}{P}`
- Printed stats: 2/4, Shield 0; keywords: none

```text
The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {2} or less from your discard pile to your hand.
Transform: You return three unit cards from your discard pile to your hand while this unit is in play. Transform into Keeper of the Dead.
```

**Implementation:** Once per turn when ANOTHER allied unit dies, optionally return a unit card costing at most {2} from discard. Do not allow own death to count; handle simultaneous deaths and zone timing.

### Rite of Revelation

- ID: `base.GreaterSacrifice`
- Type: Action
- Cost: `{3}`; knowledge: `{P}{P}`
- Printed stats: N/A; keywords: none

```text
Additional Cost — Sacrifice an allied unit.
Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.
{P}{P}{P}{P} - Gain 2{H} for each card drawn this way.
```

**Implementation:** Sacrifice as an additional cost, snapshot the sacrificed unit's PRINTED cost, draw min(3, ceil(cost/2)) cards. At four Purple knowledge gain 2 health per card actually drawn. Use created unit printed cost; verify sacrifice event.

### Combat Supplies

- ID: `base.CombatSupplies`
- Type: Fast Action
- Cost: `{2}`; knowledge: `{R}`
- Printed stats: N/A; keywords: none

```text
Draw a card.
If you attacked with a unit this turn, draw an additional card.
```

**Implementation:** Fast spell: always draw one; draw another if you attacked with a unit this turn. Attack declaration counts even if unit died. Verify attack-history scope across opponent turns.

### Spoils of War

- ID: `base.SpoilsofWar`
- Type: Action
- Cost: `{3}`; knowledge: `{R}{R}`
- Printed stats: N/A; keywords: none

```text
If your opponent lost {H} this turn, draw 2 cards.
{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead.
```

**Implementation:** Slow spell: only draw if opponent lost HEALTH this turn (shield loss is not health loss). At three Red knowledge draw three instead of two. Verify the engine tracks health loss from damage and other effects.

### Security Officer

- ID: `base.SecurityOfficer`
- Type: Unit — Human Guardian
- Cost: `{2}`; knowledge: `{Y}`
- Printed stats: 1/3, Shield 1; keywords: {"Vigilance":1}

```text
Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.
Transform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.
```

**Implementation:** Printed 1/3 Shield 1, structured Vigilance. No additional text. Test that shield refresh and vigilance operate normally.

### Shield Technician

- ID: `base.ShieldTechnician`
- Type: Unit — Human Engineer
- Cost: `{3}`; knowledge: `{Y}{Y}`
- Printed stats: 2/3, Shield 1; keywords: none

```text
When this unit enters play, give another allied unit 1{S}.
Transform: You grant a total of at least 5{S} to other allied units while this unit is in play. Transform into Barrier Engineer.
```

**Implementation:** On entry give Shield 1 to ANOTHER allied unit. Verify targeting if no other unit exists. Granted Shield is permanent.

### Aegis Commander

- ID: `base.AegisCommander`
- Type: Unit — Human Commander
- Cost: `{5}`; knowledge: `{Y}{Y}{Y}`
- Printed stats: 3/5, Shield 2; keywords: {"Vigilance":1}

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```

**Implementation:** Other allied units currently with Shield gain +1/+1 continuously. Recalculate as shields appear/disappear; never stack permanent buffs. Require positive current Shield.

### Defense Network

- ID: `base.DefenseNetwork`
- Type: Asset
- Cost: `{3}`; knowledge: `{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

**Implementation:** At start of your turn give an allied unit Shield 1. Handle empty board and specify whether the shield is permanent or temporary.

### Combat Intelligence Center

- ID: `base.CommandCenter`
- Type: Asset
- Cost: `{4}`; knowledge: `{Y}{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
The first time each turn an allied unit survives combat as a blocker, draw a card.
Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.
```

**Implementation:** First time each turn a shielded allied unit is dealt damage, draw. Determine whether shield-absorbed hits count, and whether shield condition is checked before or after damage.

### Emergency Resupply

- ID: `base.EmergencyResupply`
- Type: Fast Action
- Cost: `{2}`; knowledge: `{Y}`
- Printed stats: N/A; keywords: none

```text
Draw a card.
If you control a unit with Shield, draw an additional card.
```

**Implementation:** Fast spell draw one, plus one if you control a unit with Shield on resolution. Require positive current Shield.

### Strategic Reinforcements

- ID: `base.StrategicReinforcements`
- Type: Action
- Cost: `{4}`; knowledge: `{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
Mobilize 2.
Search your deck for a unit card with cost {3} or less, reveal it, and put it into your hand. Then shuffle your deck.
```

**Implementation:** Search deck for unit cost at most {3}, reveal, put into hand, shuffle; then give up to two distinct allied units Shield 1. On no match continue independent effects and shuffle; granted Shield is permanent.

## Implementation requirements

1. Use the actual Java rules engine: `Playable`, `Damagable`, `Events`, `Turns`, `Actions`, `ClientActions`, `Player`, and existing card classes. JSON text does not execute rules.
2. Use the card type's speed (Cantrip fast; Ritual slow; units/assets slow), legal targeting and stack resolution. Knowledge thresholds never spend knowledge. Essence costs remain numeric JSON fields.
3. Preserve all 107 existing records. New records use unique IDs, species/job subtypes for units, structured combat keywords, no rarities.
4. Test both sides of each knowledge threshold, end-of-turn resets, target disappearance, shield absorption, temporary/permanent stats, discard/deck/hand zone moves, and once-per-turn trigger ordering.
5. Verify no unexpected infinite draw, shield, sacrifice, or recursion loops. Run regression tests before implementing the cards in Java.

## Resolved design decisions

See approved clarifications below. Unspecified Shield duration is permanent.

## Scope boundary

This document provides **implementation instructions only**. No Java or other implementation code was modified as part of this update. Future changes and pushes require explicit user approval.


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
- Turn start: refresh essence, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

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

### Regenerative Chamber

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

### Defense Network

ID: `base.DefenseNetwork`. Cost: 3; knowledge: `{"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
At the end of your turn, Mobilize 1.
{Y}{Y}{Y}{Y} - Mobilize 2 instead.
```

### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```


## Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](Omen_Mechanical_Coherence_Implementation.md).

### Genetic Reconstruction

ID: `base.GeneticMemory`; type: Action; cost: 2; knowledge: `{"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.
{G}{G}{G} - Give that unit card +1{A}/+1{H}.
```

Mandatory selection if any unit revealed; no selection if none. Apply lasting modifier to selected instance in hand.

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


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Blood Price

```text
At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.
```

### Neural Shutdown

```text
Deplete target enemy unit.
{B}{B}{B} - Return it to its controller's hand instead.
```

### Cognitive Suppression

```text
Give target enemy unit -3{A}/-0{H} until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

### Predatory Instinct

```text
Target allied unit and target enemy unit deal damage equal to their Attack to each other.
If your unit survives, heal 2{H} from it.
```

### Phase Disruptor

```text
When this unit enters play, deplete target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

### Regenerative Chamber

```text
Whenever an allied unit survives damage, heal 1{H} from it.
{G}{G}{G} - Give that unit +1{A}/+0{H}.
```

### Spoils of War

```text
If your opponent lost {H} this turn, draw 2 cards.
{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead.
```
