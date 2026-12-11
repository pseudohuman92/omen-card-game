# Omen — Multicolor Design Ideas

**Status:** Design proposals only. No cards in this document have been added to the database.

## Design principles

Omen has five factions and ten two-faction combinations. Hybrid mechanics should combine two identities into one gameplay loop, not just place unrelated effects together. Favor reusable engine capabilities, meaningful enablers and payoffs, and interesting decisions. Not every pair requires a new keyword.

| Faction | Identity |
|---|---|
| Blue — Parallax | Direct knowledge acquisition, knowledge scaling, Insight, Forecast |
| Green — The Primordial Strain (The Strain) | Adaptation, survival, permanent growth |
| Purple — Covenant | Sacrifice, death triggers, recursion, Forecast, primary Debt |
| Red — Ash | Aggression, direct damage, Blitz, secondary Debt |
| Yellow — Aegis | Shields, Mobilize, Command, Suppress, Retaliate, defensive control |

## Inspirations from Magic and Eternal

The earlier analysis of the uploaded databases identified these transferable patterns. Counts below are textual matches (Magic sampled once per card name), not official keyword totals.

| Mechanic | Magic matches | Eternal matches | Pattern |
|---|---:|---:|---|
| Devour | 28 | 29 | Sacrifice units to grow a threat |
| Exploit | 24 | — | Sacrifice for a bonus |
| Scavenge | 19 | — | Convert dead units into permanent growth |
| Proliferate | 109 | — | Increase existing counters/progression |
| Raid | 48 | — | Reward having attacked |
| Spectacle | 12 | — | Reward damaging the opponent |
| Casualty | 21 | — | Sacrifice to copy spells |
| Convoke | 120 | — | Units help pay for spells |
| Mentor | 26 | 16 | Improve smaller units |
| Bolster | 25 | 18 | Reinforce vulnerable units |
| Revenge | — | 55 | Return threats after death |
| Entomb | — | 136 | Death triggers |
| Infiltrate | — | 39 | Combat damage to players |
| Onslaught | — | 50 | Reward attacking this turn |
| Lifeforce | — | 15 | Reward gaining health |
| Warp | — | 98 | Access cards from deck top |
| Amplify | — | 106 | Pay more for stronger effects |

Adapt patterns, not exact rules text or implementations.

## Ten hybrid mechanics

### 1. Blue + Green — Synthesis

**Identity:** Knowledge → Evolution. Inspired by Evolve, Adapt, and Proliferate.

**Synthesis N:** Whenever you gain knowledge, you may give this unit +N/+N permanently. Triggers at most once each turn.

**Example — Adaptive Researcher**  
Unit — Mutant Scientist · Cost `{3}` · Knowledge `{B}{G}` · 2/3

> Synthesis 1.  
> When this unit enters play, gain `{B}`.  
> `{B}{B}{G}{G}` - Synthesis 2 instead.

**Engine fit:** Knowledge-gained event and permanent stat modifications exist. Clarify whether the threshold modifies the Synthesis trigger at resolution and whether gaining multiple symbols in one event counts once. **Recommendation: Adopt.**

### 2. Blue + Purple — Forbidden Knowledge

**Identity:** Death → Knowledge. Inspired by Exploit, Tribute, and Entomb.

**Forbidden Knowledge (archetype):** Sacrificing a unit as an additional cost grants specified knowledge or intellectual benefits.

**Example — Neural Extraction**  
Action · Cost `{2}` · Knowledge `{B}{P}`

> Additional Cost — Sacrifice an allied unit.  
> Gain `{B}`. Draw a card.  
> `{B}{B}{P}{P}` - Draw an additional card.

**Engine fit:** Sacrifice and knowledge-gained events exist. Clarify when knowledge gain occurs relative to upgrade checks. **Recommendation: Archetype, not keyword.**

### 3. Blue + Red — Overclock

**Identity:** Knowledge → Burst. Inspired by Prowess, Spectacle, and Spark.

**Overclock N (candidate):** When you play this card, if you have at least one more Blue knowledge than its minimum Blue requirement, gain N temporary essence this turn.

**Example — Overclocked Operative**  
Unit — Human Operative · Cost `{3}` · Knowledge `{B}{R}` · 3/2

> Blitz.  
> `{B}{B}{R}` - When this unit enters play, gain `{2}` this turn.

**Engine fit:** Threshold checks and temporary essence exist. Playing and entering play differ; the example's entry timing is not identical to the candidate keyword definition. **Recommendation: Explicit threshold text.**

### 4. Blue + Yellow — Protocol

**Identity:** Knowledge → Protection. Inspired by shield counters, Aegis, and Spellcraft.

**Protocol N:** Whenever you gain knowledge, give a friendly unit Shield N until end of turn. Triggers at most once each turn.

**Example — Adaptive Defense Grid**  
Asset · Cost `{3}` · Knowledge `{B}{Y}`

> Protocol 1.  
> `{B}{B}{Y}{Y}` - Protocol 2 instead.

**Engine fit:** Knowledge events and temporary shields exist. Distinguish temporary shields from replenishing permanent shields. **Recommendation: Adopt.**

### 5. Green + Purple — Assimilate

**Identity:** Death → Growth. Inspired by Scavenge, Devour, Undying, and Entomb.

**Assimilate:** Purge a unit card from your discard pile to transfer some of its biological value into permanent growth for a friendly unit.

**Example — Corpse Assimilator**  
Unit — Mutant Scavenger · Cost `{3}` · Knowledge `{G}{P}` · 2/3

> `{Use}, {2}, Purge a unit card from your discard pile: Give another friendly unit +1/+1 permanently.`  
> `{G}{G}{P}{P}` - Give it +2/+2 instead.

**Engine fit:** Discard-pile purge and stat buffs exist. Additional cost payment, targeting, and thresholds need tests. **Recommendation: Adopt; strongest candidate.**

### 6. Green + Red — Bloodrush

**Identity:** Aggression → Evolution. Inspired by Bloodthirst, Raid, Evolve, and Onslaught.

**Bloodrush N:** If you attacked with a unit this turn, this unit enters play with +N/+N permanently.

**Example — Frenzied Mutant**  
Unit — Mutant Berserker · Cost `{3}` · Knowledge `{G}{R}` · 2/2

> Blitz. Bloodrush 2.

**Engine fit:** Attack history and permanent buffs exist. Specify how the bonus applies on entry and whether it persists across zone changes. **Recommendation: Adopt.**

### 7. Green + Yellow — Fortify

**Identity:** Protection → Adaptation. Inspired by Bolster and shield counters.

**Fortify N:** Whenever this unit loses Shield, if it survives, give it +N/+N permanently. Triggers at most once each turn.

**Example — Reactive Carapace**  
Unit — Mutant Guardian · Cost `{3}` · Knowledge `{G}{Y}` · 2/3 · Shield 2

> Fortify 1.  
> `{G}{G}{Y}{Y}` - Fortify 2 instead.

**Engine fit:** Shield-loss events may require new engine support; fully shield-absorbed damage may not produce a useful damage event. Permanent shields replenish, creating repeated-scaling risk. **Recommendation: Adopt only after engine support.**

### 8. Purple + Red — Martyrdom

**Identity:** Sacrifice → Damage. Inspired by Casualty, Exploit, Entomb, and Tribute.

**Martyrdom N:** Whenever you sacrifice this unit, deal N damage to the enemy player.

**Example — Suicide Operative**  
Unit — Human Saboteur · Cost `{2}` · Knowledge `{P}{R}` · 2/1

> Blitz. Martyrdom 2.

**Engine fit:** Sacrifice events and damage exist. Do not trigger on ordinary destruction unless expressly stated. Existing support includes Blood Ammunition, The Bloodworks, and Crimson Warmonger. **Recommendation: Adopt selectively.**

### 9. Purple + Yellow — Memorial

**Identity:** Death → Defense. Inspired by Afterlife, Bolster, and Revenge.

**Memorial N:** When this unit dies, give another friendly unit Shield N.

**Example — Fallen Peacekeeper**  
Unit — Human Guardian · Cost `{2}` · Knowledge `{P}{Y}` · 2/2

> Memorial 2.  
> `{P}{P}{Y}{Y}` - Give Shield 3 instead.

**Engine fit:** Death events and shields exist. Specify whether Shield is permanent; the proposal favors permanent Shield for Aegis identity. **Recommendation: Adopt.**

### 10. Red + Yellow — Formation

**Identity:** Coordination → Offense. Inspired by Battalion, Mentor, Backup, and Eternal Mentor.

**Formation N:** Whenever this unit attacks, give up to N other attacking friendly units Shield 1 until end of turn.

**Example — Vanguard Commander**  
Unit — Human Commander · Cost `{3}` · Knowledge `{R}{Y}` · 3/3

> Formation 2.  
> `{R}{R}{Y}{Y}` - The affected units also gain +1/+0 until end of turn.

**Engine fit:** Attack events and attacker tracking exist. Check trigger timing, target choice, and shield application before blocking. **Recommendation: Adopt.**

## Adoption matrix

| Pair | Mechanic | Design value | Engine effort | Direction |
|---|---|---|---|---|
| Blue/Green | Synthesis | High | Low–medium | Adopt |
| Blue/Purple | Forbidden Knowledge | High | Medium | Archetype |
| Blue/Red | Overclock | Medium | Low | Threshold text |
| Blue/Yellow | Protocol | High | Low–medium | Adopt |
| Green/Purple | Assimilate | Very high | Low–medium | Adopt |
| Green/Red | Bloodrush | High | Low | Adopt |
| Green/Yellow | Fortify | Very high | High | Requires engine work |
| Purple/Red | Martyrdom | High | Low | Selective adoption |
| Purple/Yellow | Memorial | High | Low | Adopt |
| Red/Yellow | Formation | High | Medium | Adopt |

**Five priority mechanics:** Assimilate, Bloodrush, Fortify, Synthesis, and Formation.

## Engine and templating considerations

1. **Shields:** Permanent shields replenish at the start of their controller's turn; temporary shields expire at end of turn. Fortify needs a shield-loss trigger and once-per-turn limit.
2. **Knowledge:** Research is retired from active OMEN design. Trigger knowledge mechanics only on actual knowledge gain.
3. **Sacrifice vs. death:** Martyrdom rewards sacrifice specifically; Memorial rewards any death.
4. **Knowledge thresholds:** Use repeated symbols, e.g. `{B}{B}{G}`; these represent thresholds, not costs paid.
5. **Essence:** Use numeric icons such as `{2}` and `{3}` for fixed essence amounts.
6. **Engine support:** Card text is not an executable parser; implement keyword timing explicitly in Java. Confirm Adapt, Harvest, and any new keywords are registered (Graft is retired).
7. **Copies and zones:** Specify modifier persistence, creation destination, and loop prevention.
8. **Faction restrictions:** Ash (including Red hybrids) has no Trample; Aegis (including Yellow hybrids) has no Vigilance or Cancel.

## Suggested first expansion: 30 hybrid cards

Build **three cards per faction pair**: a low-cost enabler, a mid-cost payoff, and a high-impact expression of the hybrid identity. Suggested overall allocation: **20 Units, 8 Actions, 2 Assets**. Playtest costs, stats, and caps before adding designs to the master database.

## Additional future inspirations

- **Eternal's Warp:** Blue/Red or Blue/Yellow top-of-deck access, requiring visibility and special play permissions.
- **Magic's Proliferate:** Blue/Green counter manipulation; Omen's permanent stat changes may not be counters, so avoid importing unchanged.

---

**Repository policy:** The authoritative card database is `Guides/omen_cards.json` on branch `main`. This document contains proposals only. Do not commit or push further changes without explicit user authorization.
