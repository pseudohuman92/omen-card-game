# Omen — Multicolor Card Implementation Guide

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


> Type migration: use Action instead of Spell, Fast supertype instead of Cantrip, and no Ritual subtype. Historical timing references describe equivalent legacy behavior. See [migration guide](Omen_Action_Fast_Implementation.md).

**Scope:** 45 new two-faction cards (five for each of nine combinations), comprising 18 original designs and 27 additional designs. The existing ten Purple/Red hybrids are preserved. The database now contains **170 cards**. **No Java implementation code was modified.**

**Source of truth:** [omen_cards.json](../omen_cards.json) on the `main` branch. See [rules reference](../OMEN_Rules_Reference.md), [text conventions](../OMEN_Card_Text_Conventions.md), and [hybrid ideas](../multicolor_design_ideas.md).

## Design constraints

- These cards deliberately **reuse existing effects**: knowledge gained, permanent +Attack/+Health, temporary buffs, Blitz, Vigilance, shields, card draw, damage, sacrifice, death events, purge, healing, and attack history. No new named keyword mechanics are introduced.
- Mixed knowledge requirements are **conjunctive** and are not paid. Essence costs are numeric in JSON; displayed costs use `{N}`. Knowledge thresholds use repeated symbols.
- Cantrip means fast spell, Ritual slow spell, and Units/Assets are ordinarily slow. Cantrip does not automatically draw.
- Permanent Shield replenishes at the start of its controller's turn; temporary Shield expires at turn end. A card's printed shield is recorded in `printedStats`.
- The Java engine, not the JSON card text, implements gameplay. Coding agent should inspect actual APIs and existing cards before implementation.
- **User constraint:** Do not modify any implementation code unless separately authorized. This guide describes intended implementation for another coding agent only.

## Card-by-card specifications

### 1. Synaptic Symbiote

- **ID:** `base.SynapticSymbiote`
- **Type:** Unit — Mutant Researcher
- **Cost:** `{2}`; **knowledge:** `{B}{G}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

**Interaction and implementation intent:** Knowledge gain becomes biological growth; once-per-turn cap.

### 2. Directed Evolution

- **ID:** `base.DirectedEvolution`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{B}{B}{G}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

**Interaction and implementation intent:** Blue card selection and Green permanent growth; upgraded buff replaces base.

### 3. Mnemonic Reclaimer

- **ID:** `base.MnemonicReclaimer`
- **Type:** Unit — Human Necromancer
- **Cost:** `{3}`; **knowledge:** `{B}{P}{P}`
- **Printed stats:** 2/3, Shield 0
- **Structured keywords:** none

```text
The first time each turn another allied unit dies, gain {B}.
```

**Interaction and implementation intent:** Purple death creates Blue knowledge, capped once per turn.

### 4. Forbidden Autopsy

- **ID:** `base.ForbiddenAutopsy`
- **Type:** Action
- **Cost:** `{2}`; **knowledge:** `{B}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Additional Cost — Sacrifice an allied unit.
Gain {B}. Draw a card.
{B}{B}{P}{P} - Draw an additional card.
```

**Interaction and implementation intent:** Sacrifice triggers Covenant and gains Blue knowledge; cost occurs before resolution.

### 5. Overclocked Raider

- **ID:** `base.OverclockedRaider`
- **Type:** Unit — Human Raider
- **Cost:** `{3}`; **knowledge:** `{B}{R}`
- **Printed stats:** 3/2, Shield 0
- **Structured keywords:** {"Blitz":1}

```text
Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.
```

**Interaction and implementation intent:** Knowledge turns Blitz into a stronger aggressive attack.

### 6. Precision Detonation

- **ID:** `base.CombustionFormula`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{B}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead. If that damage kills the unit, draw a card.
```

**Interaction and implementation intent:** Red removal scales through Blue knowledge and card advantage.

### 7. Predictive Shielding

- **ID:** `base.PredictiveShielding`
- **Type:** Asset
- **Cost:** `{3}`; **knowledge:** `{B}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever you gain knowledge, give target allied unit 1{S} until end of turn.
```

**Interaction and implementation intent:** Knowledge gain powers temporary Yellow protection; capped.

### 8. Defensive Calculation

- **ID:** `base.DefensiveCalculation`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{B}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit 2{S} until end of turn. Draw a card.
{B}{B}{Y}{Y} - Give it 3{S} instead.
```

**Interaction and implementation intent:** Yellow protection plus Blue card advantage; upgraded shield replaces base.

### 9. Corpse Assimilator

- **ID:** `base.CorpseGrafter`
- **Type:** Unit — Mutant Scavenger
- **Cost:** `{3}`; **knowledge:** `{G}{P}`
- **Printed stats:** 2/3, Shield 0
- **Structured keywords:** none

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

**Interaction and implementation intent:** Death becomes Green growth, no novel keyword.

### 10. Recycled Biomass

- **ID:** `base.RecycledBiomass`
- **Type:** Action
- **Cost:** `{2}`; **knowledge:** `{G}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Purge target unit card from your discard pile. Give target allied unit +2{A}/+2{H}.
{G}{G}{P}{P} - Draw a card.
```

**Interaction and implementation intent:** Purple graveyard consumption pays for Green evolution.

### 11. Frenzied Mutation

- **ID:** `base.FrenziedMutation`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{G}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit +2{A}/+0{H} and Blitz until end of turn.
If that unit deals attack damage to a player this turn, give it +1{A}/+1{H}.
```

**Interaction and implementation intent:** Red combat pressure turns into Green lasting growth.

### 12. Riotborn Predator

- **ID:** `base.RiotbornPredator`
- **Type:** Unit — Mutant Berserker
- **Cost:** `{3}`; **knowledge:** `{G}{R}{R}`
- **Printed stats:** 3/2, Shield 0
- **Structured keywords:** {"Blitz":1,"Trample":1}

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

**Interaction and implementation intent:** Each qualifying attack damage event to the opposing player grants lasting growth; Blitz supports aggression. No entry bonus.

### 13. Armored Survivor

- **ID:** `base.ArmoredSurvivor`
- **Type:** Unit — Mutant Guardian
- **Cost:** `{3}`; **knowledge:** `{G}{Y}`
- **Printed stats:** 2/3, Shield 1
- **Structured keywords:** none

```text
Whenever this unit survives damage, give it +1{A}/+1{H}.
```

**Interaction and implementation intent:** Permanent Shield supports survival and adaptation.

### 14. Adaptive Bulwark

- **ID:** `base.AdaptiveBulwark`
- **Type:** Asset
- **Cost:** `{3}`; **knowledge:** `{G}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
At the start of your turn, give target allied unit 1{S} until end of turn.
{G}{G}{Y}{Y} - Heal 2{H} from that unit.
```

**Interaction and implementation intent:** Yellow protects, Green heals; temporary shield avoids excessive stacking.

### 15. Fallen Guardian

- **ID:** `base.FallenGuardian`
- **Type:** Unit — Human Guardian
- **Cost:** `{2}`; **knowledge:** `{P}{Y}`
- **Printed stats:** 2/2, Shield 1
- **Structured keywords:** none

```text
When this unit dies, give another allied unit 2{S} until end of turn.
```

**Interaction and implementation intent:** Purple death triggers Yellow protection.

### 16. Memorial Ward

- **ID:** `base.MemorialWard`
- **Type:** Asset
- **Cost:** `{3}`; **knowledge:** `{P}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

**Interaction and implementation intent:** Death provides a temporary defensive shield, capped.

### 17. Vanguard Captain

- **ID:** `base.VanguardCaptain`
- **Type:** Unit — Human Commander
- **Cost:** `{3}`; **knowledge:** `{R}{Y}`
- **Printed stats:** 3/3, Shield 0
- **Structured keywords:** {"Vigilance":1}

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

**Interaction and implementation intent:** Red attacks with Yellow tactical protection.

### 18. Covering Fire

- **ID:** `base.CoveringFire`
- **Type:** Fast Action
- **Cost:** `{2}`; **knowledge:** `{R}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal 2 damage to target enemy unit. Give target allied unit 1{S} until end of turn.
{R}{R}{Y}{Y} - Deal 3 damage instead.
```

**Interaction and implementation intent:** Red removal combined with Yellow shielding.

## Engineering requirements

### 1. Card registration and schema

Create a Java card implementation only after separate permission. Use the established base-set constructor/registration conventions. Preserve the existing 125 records and append the 18 records with unique IDs. Keep `rarity` absent. Do not convert numeric `knowledgeRequirements` into textual symbol arrays. Test that cards can be studied and played using the correct timing and knowledge gates.

### 2. Event timing and triggers

- **Synaptic Symbiote:** Entry gains `{B}`; its knowledge-gained trigger may observe its own entry gain. Decide whether that is intended (current text permits it). Do not cap permanent growth per turn.
- **Mnemonic Reclaimer / Corpse Assimilator / Memorial Ward:** Count **another** allied unit dying, not the source itself. First-time triggers must reset each turn. Death event ordering and deferred deregistration require testing.
- **Riotborn Predator:** Query the current turn's attack history at battlefield entry, not whether an attacker is still in Play.
- **Frenzied Mutation:** Track the specifically buffed unit until turn end. Apply permanent growth only if it deals attack damage to a player, not merely attacks. A copied or zone-changed unit should not inherit a stale watcher.
- **Overclocked Raider / Vanguard Captain:** Check attack timing and attacking-target legality. The latter's other attacking allied unit may not exist; specify whether its trigger simply does nothing.
- **Predictive Shielding:** Each knowledge-gained event qualifies. Confirm target selection timing and behavior if no allied units exist.

### 3. Zone movement, costs, and damage

- **Forbidden Autopsy:** Sacrifice is an additional cost and must produce a sacrifice event. Gain `{B}` only on resolution. Check the upgraded draw threshold at the normal resolution timing; do not use the newly gained knowledge to bypass the card's initial play requirements.
- **Recycled Biomass:** Purge a unit card from the caster's discard pile as an effect, then grant a permanent +2/+2 to an allied unit. Verify the purge does not count as a death. If either target disappears, apply engine-consistent partial resolution.
- **Precision Detonation / Covering Fire:** Use spell damage rather than combat damage; shields absorb damage first. Precision Detonation rewards only a kill caused by its damage.
- **Directed Evolution:** Upgrade replaces the +1/+1 with +2/+2; draw one card regardless of threshold.
- **Defensive Calculation:** Upgrade replaces Shield 2 with Shield 3, but draw remains.
- **Adaptive Bulwark:** Shield 1 is temporary. The knowledge upgrade **adds** healing, not a replacement.

### 4. Shields and continuous state

- **Armored Survivor:** Shield-only absorption may not emit a damage event in the current engine. The growth trigger should fire only when the unit actually survives a qualifying damage event; fully absorbed damage does not qualify.
- **Fallen Guardian / Memorial Ward / Vanguard Captain:** Shields granted are temporary, expire at turn end, and should not raise printed or replenishing shield maximum.
- **Vanguard Captain:** Vigilance is a structured keyword and should not be duplicated in card text.

### 5. Automated tests

1. Database: 143 total cards, 18 new cards, no duplicate names/IDs, no rarities, valid two-subtype Units, preserved 125 old records.
2. Mixed knowledge: require both colors; fail at one symbol below either requirement, succeed at exact threshold; upgrades never consume knowledge.
3. Timing: Cantrip fast, Ritual slow, Units/Assets slow; target and controller legality; no unintended Cantrip draw.
4. Trigger caps: once-per-turn knowledge and death triggers; simultaneous deaths; new turn resets; zone change cleanup.
5. Damage: shields, lethal damage, player health loss, attack damage vs spell damage, temporary vs permanent buffs.
6. Sacrifice/purge: additional-cost payment and events, discard zone targets, no unintentional death trigger from purging.
7. Attack history: attacked earlier this turn, attacked and died, attack blocked, and attack damage reaching player.
8. Upgrades: base and upgraded branches at exact knowledge threshold, replacement vs additive effects.
9. No Java implementation changes included in this design-data commit.

## Resolved design questions

See approved clarifications below.

Do not silently invent missing engine rules. Document discrepancies and request a design decision before implementation.


---

# Part II — 27 Additional Multicolor Cards

These cards add three more designs to each of the nine two-faction combinations other than Purple/Red. Each package now has five cards, usually including a low-cost Unit, a mid-cost Spell, and a higher-cost Asset or Unit payoff. The designs use existing mechanics only; **no implementation code has been changed**.

## New card specifications

### 1. Neurogenetic Cultivator

- **ID:** `base.NeurogeneticCultivator`
- **Type:** Unit — Mutant Scientist
- **Cost:** `{3}`; **knowledge:** `{B}{G}{G}`
- **Printed stats:** 2/3, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, gain {B}.
{B}{B}{G}{G} - Give another allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Blue acquisition fuels Green growth; explicit threshold on entry.

### 2. Evolutionary Insight

- **ID:** `base.EvolutionaryInsight`
- **Type:** Action
- **Cost:** `{2}`; **knowledge:** `{B}{G}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Draw a card. Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Draw an additional card.
```

**Design / implementation intent:** A small permanent buff and card advantage, scaling with combined knowledge.

### 3. Genome Archive

- **ID:** `base.GenomeArchive`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{B}{B}{G}{G}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Knowledge-to-growth engine with once-per-turn cap; requires an allied unit.

### 4. Grave Scholar

- **ID:** `base.GraveScholar`
- **Type:** Unit — Human Scholar
- **Cost:** `{2}`; **knowledge:** `{B}{P}`
- **Printed stats:** 1/3, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, you may purge a unit card from your discard pile. If you do, gain {B}.
```

**Design / implementation intent:** Purple discard-pile use produces Blue knowledge.

### 5. Postmortem Analysis

- **ID:** `base.NecroticInquiry`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{B}{P}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Return target unit card from your discard pile to your hand. Draw a card.
{B}{B}{P}{P} - Gain {B}.
```

**Design / implementation intent:** Purple recursion plus Blue draw and optional knowledge progression.

### 6. Thanatology Laboratory

- **ID:** `base.SoulResearchFacility`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{B}{B}{P}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
The first time each turn another allied unit dies, draw a card.
```

**Design / implementation intent:** Death powers Blue card advantage; capped once per turn.

### 7. Tactical Data Runner

- **ID:** `base.TacticalDataRunner`
- **Type:** Unit — Human Scout
- **Cost:** `{2}`; **knowledge:** `{B}{R}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** {"Blitz":1}

```text
Whenever this unit deals attack damage to a player, gain {B}.
```

**Design / implementation intent:** Red's attack connects to Blue's permanent knowledge gain.

### 8. Ballistic Analysis

- **ID:** `base.CalculatedAssault`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{B}{R}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```

**Design / implementation intent:** Blue card advantage combined with Red removal; upgraded damage replaces base.

### 9. Warhead Drone

- **ID:** `base.AcceleratedWarhead`
- **Type:** Unit — Machine Artillerist
- **Cost:** `{4}`; **knowledge:** `{B}{B}{R}{R}`
- **Printed stats:** 3/3, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, deal 2 damage to target enemy unit.
{B}{B}{B}{R}{R} - Deal 4 damage instead.
```

**Design / implementation intent:** Knowledge scales Red's damage; battlefield unit payoff.

### 10. Shield Systems Analyst

- **ID:** `base.ShieldSystemsAnalyst`
- **Type:** Unit — Human Engineer
- **Cost:** `{2}`; **knowledge:** `{B}{Y}`
- **Printed stats:** 1/3, Shield 1
- **Structured keywords:** none

```text
When this unit enters play, gain {B}.
```

**Design / implementation intent:** Shielded unit supports Yellow's board while accelerating Blue knowledge.

### 11. Contingency Matrix

- **ID:** `base.ContingencyMatrix`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{B}{B}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit 2{S} until end of turn. Draw a card.
{B}{B}{Y}{Y} - Draw an additional card.
```

**Design / implementation intent:** Defense plus knowledge-scaling draw.

### 12. Predictive Defense Grid

- **ID:** `base.KnowledgeBastion`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{B}{B}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

**Design / implementation intent:** Knowledge triggers stronger temporary protection.

### 13. Carrion Mutator

- **ID:** `base.CarrionMutator`
- **Type:** Unit — Mutant Scavenger
- **Cost:** `{2}`; **knowledge:** `{G}{P}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** none

```text
When this unit enters play, you may purge a unit card from your discard pile. If you do, give this unit +1{A}/+1{H}.
```

**Design / implementation intent:** Uses Purple dead resources for Green growth.

### 14. Ancestral Tissue

- **ID:** `base.AncestralTissue`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{G}{G}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Return target unit card from your discard pile to your hand. Give target allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Recursion and growth in one spell.

### 15. Necrobiotic Reactor

- **ID:** `base.DeathfedGrowth`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{G}{G}{P}{P}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

**Design / implementation intent:** Death-to-growth engine; cap and targeting.

### 16. Rageborn Mutant

- **ID:** `base.RiotMutant`
- **Type:** Unit — Mutant Raider
- **Cost:** `{2}`; **knowledge:** `{G}{R}`
- **Printed stats:** 2/2, Shield 0
- **Structured keywords:** {"Blitz":1}

```text
When this unit enters play, if you attacked with a unit this turn, give it +1{A}/+1{H}.
```

**Design / implementation intent:** Low-curve attacker rewards aggression with permanent growth.

### 17. Feral Assault

- **ID:** `base.FeralAssault`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{G}{G}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Target allied unit deals damage equal to its Attack to target enemy unit.
{G}{G}{R}{R} - Give the allied unit +1{A}/+1{H} if the enemy unit dies from this damage.
```

**Design / implementation intent:** Unit-based removal with upgraded growth from combat-style predation.

### 18. Combat Adaptation

- **ID:** `base.WarbornEvolution`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{G}{G}{R}{R}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.
```

**Design / implementation intent:** Red attacks fuel Green growth; once per turn.

### 19. Living Rampart

- **ID:** `base.LivingRampart`
- **Type:** Unit — Mutant Guardian
- **Cost:** `{2}`; **knowledge:** `{G}{Y}`
- **Printed stats:** 1/3, Shield 1
- **Structured keywords:** none

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

**Design / implementation intent:** Shields enable survival; Green healing helps hold the board.

### 20. Reinforced Tissue

- **ID:** `base.ReinforcedTissue`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{G}{G}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Give target allied unit 2{S} until end of turn. Give it +1{A}/+1{H}.
```

**Design / implementation intent:** Yellow temporary protection plus Green growth.

### 21. Reactive Bioarmor

- **ID:** `base.BastionEvolution`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{G}{G}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit survives damage, give it +0{A}/+1{H}.
```

**Design / implementation intent:** Damage survival drives growth; test shield-absorbed damage.

### 22. Funeral Sentinel

- **ID:** `base.FuneralSentinel`
- **Type:** Unit — Human Sentinel
- **Cost:** `{2}`; **knowledge:** `{P}{Y}`
- **Printed stats:** 2/3, Shield 1
- **Structured keywords:** none

```text
When this unit dies, return target unit card with cost {1} or less from your discard pile to your hand.
```

**Implementation intent:** Death-triggered recursion of a unit with printed cost at most 1. Skip if no legal target; revalidate at resolution. No play or draw event.

### 23. Final Tribute

- **ID:** `base.LastingTribute`
- **Type:** Action
- **Cost:** `{3}`; **knowledge:** `{P}{P}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Additional Cost — Sacrifice an allied unit.
Give up to two other allied units 2{S} until end of turn. Draw a card.
```

**Design / implementation intent:** Sacrifice for Yellow protection and modest Purple value.

### 24. Reliquary of the Fallen

- **ID:** `base.SanctuaryofRemains`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{P}{P}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.
```

**Design / implementation intent:** Death creates defense and sustain; capped.

### 25. Shielded Skirmisher

- **ID:** `base.ShieldedSkirmisher`
- **Type:** Unit — Human Soldier
- **Cost:** `{2}`; **knowledge:** `{R}{Y}`
- **Printed stats:** 2/2, Shield 1
- **Structured keywords:** {"Blitz":1}

```text
Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.
```

**Design / implementation intent:** Aggression and protection, low-cost support.

### 26. Coordinated Barrage

- **ID:** `base.CoordinatedBarrage`
- **Type:** Fast Action
- **Cost:** `{3}`; **knowledge:** `{R}{R}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.
Each attacking allied unit gains 1{S} until end of turn.
```

**Design / implementation intent:** Red removal paired with Yellow tactical protection.

### 27. Forward Command

- **ID:** `base.ForwardCommand`
- **Type:** Asset
- **Cost:** `{4}`; **knowledge:** `{R}{R}{Y}{Y}`
- **Printed stats:** N/A
- **Structured keywords:** none

```text
Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.
```

**Design / implementation intent:** Attack-triggered defensive formation without a new keyword.

## Implementation guidance for the additional 27 cards

### Shared requirements

- Use the actual Java card classes and rules engine conventions as documented in [OMEN_Rules_Reference.md](../OMEN_Rules_Reference.md). JSON is declarative, not executable. The user has **not** authorized modifying implementation code.
- Each hybrid card requires both knowledge colors. Knowledge requirements are minimums, not paid. Additional threshold effects use repeated symbols and `instead` to replace base effects.
- Cantrip spells are fast, Rituals slow. Blitz and other combat keywords are structured in `keywords` and should not be duplicated in text.
- At turn start, after the first turn, the incoming player draws **one** card. This matters for evaluating card advantage.
- All temporary shields expire at end of turn; permanent +1/+1 modifiers persist. Printed shields regenerate according to engine rules.

### Knowledge-gain triggers (Blue/Green, Blue/Purple, Blue/Red, Blue/Yellow)

- **Neurogenetic Cultivator / Shield Systems Analyst:** Entering play grants `{B}`. Cultivator's upgraded growth is part of the entering-play ability and should use a knowledge check at resolution. Test whether knowledge gained by its own entry can satisfy the threshold.
- **Genome Archive / Predictive Defense Grid:** Listen to knowledge-gained events. Limit to the first trigger each turn per Asset. Select a legal allied unit at resolution; handle no eligible unit without a crash. Archive gives a permanent +1/+1; Bastion grants temporary Shield 2.
- **Grave Scholar:** Purging from the caster's discard pile is optional. Gain `{B}` only if a unit card is actually purged. Purge is not death.
- **Postmortem Analysis:** Return one unit from discard and draw one card. At `{B}{B}{P}{P}`, also gain `{B}`. Return-to-hand zone handling must clean up state appropriately.
- **Tactical Data Runner:** Gain `{B}` only for attack damage to a player, not damage to units or spell damage. Check damage event source and attack-damage flag.
- **Warhead Drone:** Deal 2 damage on entry, upgraded to 4 at `{B}{B}{B}{R}{R}`. The upgrade replaces the base damage. If no enemy unit exists, allow entry and skip the targeted effect.

### Draw, damage, and removal (Blue/Green, Blue/Red, Blue/Yellow, Green/Red)

- **Evolutionary Insight:** Draw one and permanently buff a target ally; upgraded threshold adds another draw. Handle ally target disappearing before resolution.
- **Ballistic Analysis:** Damage target enemy unit for 2, upgraded to 4, and draw a card in either branch. Use spell-damage API and account for shield absorption.
- **Contingency Matrix:** Grant temporary Shield 2 and draw a card, upgraded to an additional draw. Ensure shield expires at end of turn.
- **Feral Assault:** Allied unit deals its current Attack as spell damage to enemy unit. At `{G}{G}{R}{R}`, if that damage kills the enemy, permanently buff the allied unit. Unlike Savage Pounce, the condition explicitly says 'dies from this damage'; check death processing and shield mitigation.
- **Coordinated Barrage:** Deal 3 spell damage to an enemy unit and give an allied unit temporary Shield 1. Both targets are required unless engine allows partial target resolution.

### Death, recursion, and sacrifice (Green/Purple, Purple/Yellow)

- **Carrion Mutator:** Optional purge of a unit card from discard on entry; permanent growth only when purge succeeds.
- **Ancestral Tissue:** Return a unit from discard and permanently buff a currently allied unit. Requires two legal targets in different zones.
- **Necrobiotic Reactor / Reliquary of the Fallen:** First time each turn another allied unit dies, select a living ally. Necrobiotic Reactor grants permanent +1/+1; Sanctuary grants temporary Shield 2 and 1 health to controller. Once-per-turn cap resets on turn change.
- **Funeral Sentinel:** On own death, shield another ally. Trigger source may already be in discard; select among survivors.
- **Final Tribute:** Sacrifice an allied unit as an additional cost, then grant up to two **other** allied units temporary Shield 2 and draw a card. Distinguish sacrifice from generic destruction. The sacrificed unit must not be a valid shield target.

### Attacks, shield survival, and growth (Green/Red, Green/Yellow, Red/Yellow)

- **Rageborn Mutant:** Entry checks whether any allied unit attacked this turn, even if no longer in Play; grant permanent +1/+1.
- **Combat Adaptation:** The first time each turn an allied unit deals attack damage to a player, grant it permanent +1/+1. If it leaves Play before the trigger resolves, do not buff a stale object.
- **Living Rampart / Reactive Bioarmor:** 'Survives damage' requires unit alive in Play after damage/death processing. Fully shield-absorbed damage may not emit the expected event; flag this for the rules designer rather than changing engine behavior silently.
- **Reinforced Tissue:** Grant temporary Shield 2 and permanent +1/+1 to the same target ally. Test order and expiration.
- **Shielded Skirmisher / Forward Command:** On attack, give **another attacking allied unit** temporary Shield 1 or 2. If there is no other attacker, do nothing; do not allow self-targeting. Attack events must occur early enough for shields to matter in combat.

## Required automated tests

1. **Data validation:** 170 total cards, 27 newly appended, 143 preexisting records unchanged, no duplicate IDs/names, no rarities, two-subtype units, valid knowledgeRequirements.
2. **Mixed knowledge gates:** each color separately insufficient; both sufficient; extra knowledge upgrades. No knowledge consumption.
3. **Play speed:** fast Cantrips, slow Rituals, slow Units/Assets. Target legality and initiative.
4. **Trigger timing:** entering-play knowledge gains, knowledge triggers once per turn, attack-damage triggers, first death triggers, and turn reset.
5. **Damage and shields:** shield-absorbed vs health damage, shield expiration, permanent buffs, death from damage vs delayed death.
6. **Zones:** purge from discard, return to hand, modifiers in Play, source leaves zone before effect.
7. **Sacrifice:** additional-cost sacrifice emits correct event; other target restrictions and partial resolution.
8. **Regression:** previously existing cards and the 18 earlier hybrids behave unchanged.

## Outstanding design questions

- Should shield-only absorbed damage count as 'surviving damage' for Living Rampart and Reactive Bioarmor?
- Do cards that say 'when this unit enters play, deal damage to target' require an enemy to enter, or may the ability fail harmlessly?
- Can death-triggered cards target surviving allies when the battlefield is empty?
- Should temporary Shield and +1/+1 be applied before or after drawing cards where effects are combined?
- How does the engine track first-time-per-turn attack damage when multiple attacks connect simultaneously?

**Implementation boundary:** This commit contains only card data and implementation guidance. No Java source files were changed.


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

### Corpse Assimilator

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

### Riotborn Predator

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```

### Armored Survivor

```text
Whenever this unit survives damage, give it +1{A}/+1{H}.
```

### Predictive Shielding

```text
Whenever you gain knowledge, give target allied unit 1{S} until end of turn.
```

### Predictive Defense Grid

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

### Combat Adaptation

```text
Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.
```

### Necrobiotic Reactor

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```

### Reliquary of the Fallen

```text
Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.
```

### Forward Command

```text
Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.
```

### Genome Archive

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

### Synaptic Symbiote

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

### Living Rampart

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

### Reactive Bioarmor

```text
Whenever an allied unit survives damage, give it +0{A}/+1{H}.
```


## Approved balance patch overrides

The following specifications supersede all earlier conflicting card values and effects in this guide. See [balance patch](Omen_Balance_Patch_Implementation.md).

### Apex Predation

ID: `base.ApexPredation`. Cost: 6; knowledge: `{"GREEN":3}`; stats: `null`; keywords: `{}`.

```text
Target allied unit deals damage equal to its Attack to up to two target enemy units.
Heal all damage from the allied unit.
```

### Synaptic Symbiote

ID: `base.SynapticSymbiote`. Cost: 2; knowledge: `{"BLUE":1,"GREEN":1}`; stats: `{"attack":1,"health":2,"shield":0}`; keywords: `{}`.

```text
When this unit enters play, gain {B}.
Whenever you gain knowledge, give this unit +1{A}/+1{H}.
```

### Genome Archive

ID: `base.GenomeArchive`. Cost: 5; knowledge: `{"BLUE":2,"GREEN":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.
```

### Necrobiotic Reactor

ID: `base.DeathfedGrowth`. Cost: 5; knowledge: `{"GREEN":2,"PURPLE":2}`; stats: `null`; keywords: `{}`.

```text
Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.
```


## Approved mechanical coherence overrides

These specifications supersede earlier conflicting values, conditions and effects. See [mechanical coherence implementation](Omen_Mechanical_Coherence_Implementation.md).

### Predictive Defense Grid

ID: `base.KnowledgeBastion`; type: Asset; cost: 4; knowledge: `{"BLUE":2,"YELLOW":2}`; stats: `null`; keywords: `{}`.

```text
Whenever you Forecast, give target allied unit 2{S} until end of turn.
```

One trigger per completed Forecast inspecting at least one card, not per inspected card.

### Corpse Assimilator

ID: `base.CorpseGrafter`; type: Unit Mutant Scavenger; cost: 3; knowledge: `{"GREEN":1,"PURPLE":1}`; stats: `{"attack":2,"health":3,"shield":0}`; keywords: `{}`.

```text
{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.
```

All three activation costs paid on acceptance; purge is not death.

### Memorial Ward

ID: `base.MemorialWard`; type: Asset; cost: 3; knowledge: `{"PURPLE":1,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

Skip if no legal target; no frequency cap.

### Coordinated Barrage

ID: `base.CoordinatedBarrage`; type: Fast Action; cost: 3; knowledge: `{"RED":2,"YELLOW":1}`; stats: `null`; keywords: `{}`.

```text
Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.
Each attacking allied unit gains 1{S} until end of turn.
```

Count distinct surviving allied units that attacked this turn at resolution; shields only to currently attacking allied units.

### Vanguard Captain

ID: `base.VanguardCaptain`; type: Unit Human Commander; cost: 3; knowledge: `{"RED":1,"YELLOW":1}`; stats: `{"attack":3,"health":3,"shield":0}`; keywords: `{"Vigilance":1}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```

Retain Vigilance; no shield grant.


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

### Directed Evolution

```text
Give target allied unit +1{A}/+1{H}.
{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.
Draw a card.
```

### Overclocked Raider

```text
Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.
```

### Adaptive Bulwark

```text
At the start of your turn, give target allied unit 1{S} until end of turn.
{G}{G}{Y}{Y} - Heal 2{H} from that unit.
```

### Memorial Ward

```text
Whenever an allied unit dies, heal 1{H} from target allied unit.
```

### Ballistic Analysis

```text
Deal 2 damage to target enemy unit.
{B}{B}{R}{R} - Deal 4 damage instead.
Draw a card.
```

### Living Rampart

```text
Whenever this unit survives combat damage, heal 1{H} from it.
```

### Shielded Skirmisher

```text
Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.
```


## Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

### Vanguard Captain

ID: `base.VanguardCaptain`; keywords: `{}`.

```text
Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.
```


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.

### Riotborn Predator

ID: `base.RiotbornPredator`; keywords: `{"Blitz":1}`.

```text
Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.
```
