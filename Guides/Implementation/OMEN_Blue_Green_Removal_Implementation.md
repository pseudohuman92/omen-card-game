# Omen — Blue & Green Removal Spells: Implementation Specification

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
Exhaust target enemy unit.
{B}{B}{B} - Return it to its controller's hand instead.
```

### 2. Cognitive Suppression

- **ID:** `base.CognitiveSuppression`
- **Type:** Fast Action
- **Cost:** `{3}`
- **Knowledge:** `{B}{B}`
- **Card text:**

```text
Target enemy unit gets -3 Attack until end of turn.
{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.
```

### 3. Calculated Erasure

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
{B}{B}{B}{B}{B}{B} - Purge that unit instead.
```

### 5. Predatory Instinct

- **ID:** `base.PredatoryInstinct`
- **Type:** Fast Action
- **Cost:** `{2}`
- **Knowledge:** `{G}`
- **Card text:**

```text
Target allied unit and target enemy unit deal damage equal to their Attack to each other.
If your unit survives, heal 2 damage from it.
```

### 6. Savage Pounce

- **ID:** `base.SavagePounce`
- **Type:** Fast Action
- **Cost:** `{3}`
- **Knowledge:** `{G}{G}`
- **Card text:**

```text
Target allied unit deals damage equal to its Attack to target enemy unit.
{G}{G}{G} - Give the allied unit +1/+1 permanently if the enemy unit dies this turn.
```

### 7. Natural Selection

- **ID:** `base.NaturalSelection`
- **Type:** Action
- **Cost:** `{4}`
- **Knowledge:** `{G}{G}`
- **Card text:**

```text
Destroy target enemy unit with less Attack than target allied unit.
{G}{G}{G}{G} - Give the allied unit +1/+1 permanently.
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

Base: apply -3 Attack until end of turn. At four Blue knowledge, **add** a restriction preventing the unit from attacking or blocking during its controller's next turn. This is not equivalent to ordinary depletion: the restriction must survive normal readying and expire at the right boundary. Check whether the engine supports negative temporary Attack modifiers; if not, add a safe modifier API. Clarify whether a unit entering a new zone loses the restriction.

### Calculated Erasure

Base: return the enemy unit to its controller's hand. At five Blue knowledge, replace the destination with the **top of its controller's deck**. Verify `Deck.putToTop` ordering and use correct lifecycle cleanup. Do not return to hand before moving to deck.

### Reality Rejection

Base: return the enemy unit to hand. At six Blue knowledge, **purge instead**. Confirm whether purging a unit from Play fires death events; follow engine semantics and do not fabricate a death trigger.

## 4. Green-specific implementation details

### Predatory Instinct

At resolution snapshot both units' current Attack. Each deals that much damage to the other. This should be simultaneous damage: do not let the first damage application change or prevent the second damage unless the engine's defined semantics require it. Process lethal state and events, then if the allied unit remains alive in Play, heal 2. Test shield absorption, Adapt, and death triggers.

### Savage Pounce

Allied unit deals damage equal to its current Attack to target enemy unit. At three Green knowledge, if the enemy unit dies **this turn**, give the allied unit +1/+1 permanently. The phrase "dies this turn" can imply a delayed watch rather than an immediate kill check. Ask for a design decision before silently narrowing it to "dies from this damage." Handle the enemy changing zones or the allied unit leaving play.

### Natural Selection

At resolution compare current Attack values. The allied unit must have **strictly greater** Attack than the enemy for destruction. At four Green knowledge, give the allied unit +1/+1 permanently. The upgrade is written as a separate sentence; confirm whether it applies even if the destruction condition fails. Preserve the permanent modifier through end-of-turn cleanup.

### Apex Predation

Choose one allied unit and up to two **distinct** enemy units. Snapshot allied Attack and deal that amount of spell damage to each chosen enemy. Then heal all damage from the allied unit. Clarify whether choosing zero enemy units is legal; the card text says "up to two" but should probably require at least one for meaningful removal. Test partial target invalidation and shielded enemies.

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

## 7. Open design decisions

Before implementing uncertain behaviors, resolve:
1. Whether Cognitive Suppression's next-turn restriction survives zone changes.
2. Whether Savage Pounce rewards a death later in the same turn or only a death caused by its damage.
3. Whether Natural Selection's bonus applies when destruction does not occur.
4. Whether Apex Predation may legally select zero enemies.
5. Whether a temporary attack reduction can produce negative Attack, and how that is displayed.

**Repository publication policy:** The user explicitly authorized publishing this design document and JSON addition. Further implementation changes, commits, or pushes require fresh explicit authorization.


---

# Part II — Faction Improvement Expansion (18 Additional Cards)

These 18 cards address faction gaps: Blue knowledge payoffs (2), Green card advantage and Assets (4), Purple recursion and sacrifice (3), Red aggressive card draw (2), and Yellow defensive infrastructure (7). They are now included in `Guides/omen_cards.json` on `main`, bringing the database to 125 cards. The instructions below are for a coding agent; **do not modify implementation code without separate authorization**.

## Card specifications and implementation notes

### Phase Interceptor

- ID: `base.PhaseInterceptor`
- Type: Unit — Machine Sentinel
- Cost: `{3}`; knowledge: `{B}{B}`
- Printed stats: 2/3, Shield 0; keywords: none

```text
When this unit enters play, exhaust target enemy unit.
{B}{B}{B}{B} - Return that unit to its controller's hand instead.
```

**Implementation:** On entering play target an enemy unit. At four Blue knowledge bounce it INSTEAD of exhausting. Verify whether the engine supports a targeted enters-play trigger and that it does not require a target if no enemies exist.

### Singularity Manifestation

- ID: `base.SingularityManifestation`
- Type: Unit — Alien Anomaly
- Cost: `{6}`; knowledge: `{B}{B}{B}{B}`
- Printed stats: 5/5, Shield 0; keywords: {"Evasive":1}

```text
{B}{B}{B}{B}{B}{B} - This unit gains +3/+3 and Trample.
```

**Implementation:** Apply a CONTINUOUS +3/+3 and Trample at six Blue knowledge; do not permanently add modifiers repeatedly. Recalculate when controller or knowledge changes. Ensure Evasive is structured.

### Genetic Memory

- ID: `base.GeneticMemory`
- Type: Action
- Cost: `{2}`; knowledge: `{G}{G}`
- Printed stats: N/A; keywords: none

```text
Return target unit card from your discard pile to your hand.
{G}{G}{G} - Give that card +1/+1 permanently.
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
The first time each turn an allied unit survives damage, heal 2 damage from it.
{G}{G}{G} - Give that unit +1/+1 permanently.
```

**Implementation:** Trigger once per turn when an allied unit survives damage, heal 2, and at three Green knowledge permanently give +1/+1. Clarify whether fully shield-absorbed damage qualifies, since the damage event may not fire.

### Evolutionary Crucible

- ID: `base.EvolutionaryCrucible`
- Type: Asset
- Cost: `{4}`; knowledge: `{G}{G}{G}`
- Printed stats: N/A; keywords: none

```text
At the end of your turn, if you control a unit with greater Attack than its printed Attack, draw a card.
```

**Implementation:** At your end step draw once if any allied unit has current Attack above its printed Attack. Current wording also counts temporary Attack buffs; confirm this is intended.

### Grave Retrieval

- ID: `base.GraveRetrieval`
- Type: Action
- Cost: `{2}`; knowledge: `{P}`
- Printed stats: N/A; keywords: none

```text
Return target unit card from your discard pile to your hand. Lose 2 health.
{P}{P}{P} - Return up to two unit cards instead.
```

**Implementation:** Return one unit from discard to hand and lose 2 health. At three Purple knowledge return up to two instead, but pay health loss once. Confirm target selection counts and ordering.

### Soul Archivist

- ID: `base.SoulArchivist`
- Type: Unit — Human Necromancer
- Cost: `{4}`; knowledge: `{P}{P}`
- Printed stats: 2/4, Shield 0; keywords: none

```text
The first time each turn another allied unit dies, you may return a unit card with cost {2} or less from your discard pile to your hand.
```

**Implementation:** Once per turn when ANOTHER allied unit dies, optionally return a unit card costing at most {2} from discard. Do not allow own death to count; handle simultaneous deaths and zone timing.

### Greater Sacrifice

- ID: `base.GreaterSacrifice`
- Type: Action
- Cost: `{3}`; knowledge: `{P}{P}`
- Printed stats: N/A; keywords: none

```text
Additional Cost — Sacrifice an allied unit.
Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.
{P}{P}{P}{P} - Gain 2 health for each card drawn this way.
```

**Implementation:** Sacrifice as an additional cost, snapshot the sacrificed unit's PRINTED cost, draw min(3, ceil(cost/2)) cards. At four Purple knowledge gain 2 health per card actually drawn. Confirm token cost behavior and sacrifice event.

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
If your opponent lost health this turn, draw 2 cards.
{R}{R}{R} - Draw 3 cards instead.
```

**Implementation:** Slow spell: only draw if opponent lost HEALTH this turn (shield loss is not health loss). At three Red knowledge draw three instead of two. Verify the engine tracks health loss from damage and other effects.

### Security Officer

- ID: `base.SecurityOfficer`
- Type: Unit — Human Guardian
- Cost: `{2}`; knowledge: `{Y}`
- Printed stats: 1/3, Shield 1; keywords: {"Vigilance":1}

```text
(No additional text; structured keywords only.)
```

**Implementation:** Printed 1/3 Shield 1, structured Vigilance. No additional text. Test that shield refresh and vigilance operate normally.

### Shield Technician

- ID: `base.ShieldTechnician`
- Type: Unit — Human Engineer
- Cost: `{3}`; knowledge: `{Y}{Y}`
- Printed stats: 2/3, Shield 1; keywords: none

```text
When this unit enters play, give another allied unit Shield 1.
```

**Implementation:** On entry give Shield 1 to ANOTHER allied unit. Verify targeting if no other unit exists. Specify whether granted shield is permanent or temporary before implementation.

### Aegis Commander

- ID: `base.AegisCommander`
- Type: Unit — Human Commander
- Cost: `{5}`; knowledge: `{Y}{Y}{Y}`
- Printed stats: 3/5, Shield 2; keywords: {"Vigilance":1}

```text
Other allied units with Shield gain +1/+1.
```

**Implementation:** Other allied units currently with Shield gain +1/+1 continuously. Recalculate as shields appear/disappear; never stack permanent buffs. Clarify current shield versus maximum shield.

### Defense Network

- ID: `base.DefenseNetwork`
- Type: Asset
- Cost: `{3}`; knowledge: `{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
At the start of your turn, give an allied unit Shield 1.
```

**Implementation:** At start of your turn give an allied unit Shield 1. Handle empty board and specify whether the shield is permanent or temporary.

### Command Center

- ID: `base.CommandCenter`
- Type: Asset
- Cost: `{4}`; knowledge: `{Y}{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
The first time each turn an allied unit with Shield is dealt damage, draw a card.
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

**Implementation:** Fast spell draw one, plus one if you control a unit with Shield on resolution. Clarify whether this means current positive shield.

### Strategic Reinforcements

- ID: `base.StrategicReinforcements`
- Type: Action
- Cost: `{4}`; knowledge: `{Y}{Y}`
- Printed stats: N/A; keywords: none

```text
Search your deck for a unit card with cost {3} or less, reveal it, and put it into your hand. Then shuffle your deck.
Give up to two allied units Shield 1.
```

**Implementation:** Search deck for unit cost at most {3}, reveal, put into hand, shuffle; then give up to two distinct allied units Shield 1. Handle no match and clarify shield duration.

## Implementation requirements

1. Use the actual Java rules engine: `Playable`, `Damagable`, `Events`, `Turns`, `Actions`, `ClientActions`, `Player`, and existing card classes. JSON text does not execute rules.
2. Use the card type's speed (Cantrip fast; Ritual slow; units/assets slow), legal targeting and stack resolution. Knowledge thresholds never spend knowledge. Essence costs remain numeric JSON fields.
3. Preserve all 107 existing records. New records use unique IDs, species/job subtypes for units, structured combat keywords, no rarities.
4. Test both sides of each knowledge threshold, end-of-turn resets, target disappearance, shield absorption, temporary/permanent stats, discard/deck/hand zone moves, and once-per-turn trigger ordering.
5. Verify no unexpected infinite draw, shield, sacrifice, or recursion loops. Run regression tests before implementing the cards in Java.

## Design decisions requiring clarification

- Is Shield 1 granted by Yellow cards permanent or temporary when not specified?
- Does fully absorbed damage count as being dealt damage for Command Center and Regenerative Chamber?
- Does Aegis Commander require positive current shield or printed/maximum shield?
- Does Evolutionary Crucible count temporary Attack buffs? (Current wording does.)
- Is Singularity Manifestation's knowledge bonus continuously recalculated? (Recommended: yes.)
- How should empty deck searches, optional zero targets, and costs of created tokens work?

## Scope boundary

This document provides **implementation instructions only**. No Java or other implementation code was modified as part of this update. Future changes and pushes require explicit user approval.
