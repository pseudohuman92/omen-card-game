# Omen — Engine-Grounded Rules Reference for Card Design

> **Status:** Engine-grounded quick reference for card design; defer to [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) as the formally approved authoritative numbered rulebook and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md) for current engineering architecture.  
> **Repository:** `pseudohuman92/omen-card-game`, branch `main`.  
> **Audience:** Card designers, implementation agents, balance reviewers.  
> **Sources:** Direct inspection of `Server/src/main/java/com/visitor/game/parts/{Base,TurnManager,ClientActions,CombatEngine,Stack,Events}.java`, `Server/src/main/java/com/visitor/game/{Player.java,events/EventFoundation.java}`, `Server/src/main/java/com/visitor/card/Card.java`, `Server/src/main/java/com/visitor/card/properties/{Damagable,Studiable,Playable}.java`, and the repository's [engine guide](docs/RULES_ENGINE_GUIDE.md). Inspect linked code and tests before treating a subtle edge case as guaranteed.

## 1. Game structure and victory

OMEN (preserving `com.visitor.*` Java packages) is a two-player, turn-based card game. Each player has a deck, hand, battlefield (`Play`), discard pile, health, knowledge, spendable essence (called `energy` in Java), maximum essence, temporary essence, and a number of regular studies remaining.

- **Starting health:** 30, according to `Player`.
- **Starting essence / maximum essence:** 0 / 0.
- **Starting knowledge:** none.
- **Regular studies:** 1 available per turn.
- **Opening hand:** 5 cards, with an opening `REDRAW` decision.
- **Health loss:** player health reaching 0 ends the game.
- **End-of-turn hand limit:** 7; the turn player discards excess cards.
- **Turnly card draw:** The first turn has no automatic draw. At the start of every subsequent turn, the incoming turn player draws exactly one card, after turn-start refresh and Debt repayment and before ordinary start-of-turn abilities.
- **Other win/loss conditions:** deck exhaustion, clock expiration, failed Debt repayment, and nonrespondable alternate victory conditions (with turn-player tiebreaker for simultaneous terminal victory) are defined in [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md).

Source: [Player.java](../Server/src/main/java/com/visitor/game/Player.java), [TurnManager.java](../Server/src/main/java/com/visitor/game/parts/TurnManager.java), [engine guide](docs/RULES_ENGINE_GUIDE.md).

## 2. Essence and knowledge — critical distinction

**Essence and knowledge are separate.** Essence pays for playing cards and activated abilities. Knowledge is a persistent threshold that determines play eligibility and upgrades effects. **Knowledge is not spent when a card is played.** Gaining knowledge does not by itself generate essence.

The Java engine names essence `energy` and maintains:
- `energy`: ordinary spendable essence;
- `maxEnergy`: ordinary essence refreshed at the start of that player's turn;
- `turnlyEnergy`: temporary essence, consumed before ordinary essence and cleared at end of turn.

`Player.removeEnergy` spends temporary essence first. `Player.newTurn` sets ordinary essence to maximum essence and resets studies to one. Card play checks both sufficient essence (or a valid free-play credit) and all color-specific knowledge requirements.

**Important nuance:** A **normal study** does increase both maximum essence and current ordinary essence by one **and** adds one chosen knowledge. This is a *study action producing both resources*, not an automatic conversion between knowledge and essence. An explicit effect saying `Gain 1 Blue knowledge` only adds knowledge; it does not itself increase essence.

Source: [Player.java](../Server/src/main/java/com/visitor/game/Player.java), [Studiable.java](../Server/src/main/java/com/visitor/card/properties/Studiable.java), [Playable.java](../Server/src/main/java/com/visitor/card/properties/Playable.java).

### 2.1 Knowledge colors

- `{B}`: Blue (Parallax)
- `{G}`: Green (The Primordial Strain; short name: The Strain)
- `{P}`: Purple (Covenant)
- `{R}`: Red (Ash)
- `{Y}`: Yellow (Aegis)

A card with `knowledgeRequirements: {"BLUE": 3}` requires at least three Blue knowledge, independently of its essence cost. Mixed requirements must all be satisfied. The `knowledgeRequirements` JSON object is a play gate, **not** a payment.

### 2.2 Knowledge-conditional text

Preferred card design notation: `{B}{B} - [extra ability]`. Two Blue symbols mean **at least two Blue knowledge**; they are not consumed. Use `instead` when replacing a base effect, and a separate clause when adding a bonus. Multiple faction symbols represent a conjunction of thresholds.

**Caution:** The symbol-dash format is a **card-text authoring convention**. It is not evidence that the Java rules engine automatically parses prose. The card's Java implementation must check the threshold.

## 3. Studying, Tomes, Insight, Forecast and Debt

### 3.1 Normal study

A player normally studies a card in their hand while eligible to take a slow action. The action:
1. uses one regular study allowance;
2. marks the card as studied, normally preventing play that turn;
3. grants +1 current ordinary essence and +1 maximum essence;
4. adds the chosen one knowledge symbol offered by that card.

The server validates that the chosen knowledge belongs to the card's offered knowledge and that the card is in the player's hand. Studied marks are cleared on turn cleanup. Non-regular studies are reserved for trusted effects rather than arbitrary client commands.

### 3.2 Insight, Forecast, and Debt

### Insight — Parallax (Blue)

Reduces the essence cost based on the card's qualifying condition (such as Blue knowledge above the printed Blue requirement, floored at zero). Knowledge is not spent. Use the playing player's knowledge at announcement and lock payment on acceptance. Preserve other play gates and additional costs.

### Forecast N — Parallax (Blue) and Covenant (Purple)

Numbered keyword. Privately inspect up to N cards from the top of your deck. Put any number on the bottom and the rest on top in any order. Printed Forecast resolves once on successful card resolution before ordinary effects; conditional and activated Forecast occurs at its instruction. No implicit draw, discard, shuffle or knowledge gain. Empty decks require no action. Cancelled cards do not Forecast. Direct creation in Play does not trigger printed Forecast.

Research is retired from OMEN.

### Debt N — Covenant (primary), Ash (secondary)

Debt is a numbered keyword representing a player obligation. At the beginning of the indebted player's next own turn, after essence refresh and permanent Shield replenishment and before draw or beginning-of-turn abilities, pay the full sum of debts due. If insufficient essence is available, that player loses the game. No partial repayment. Repayment spends actual essence; regular study cannot rescue an already due debt. Obligations survive source removal and accumulate; no forgiveness, transfer or postponement is designed. Debt does not grant essence or knowledge.

Printed Debt is stored as a numeric keyword (for example `"Debt": 3`); conditional Debt is written `incur Debt {3}`. Incur printed Debt once on successful resolution, before Forecast and ordinary effects; cancelled cards incur none, free plays still incur Debt. Direct creation and fully invalidated resolution incur no Debt. Repayment is not an incurrence event. Temporary essence may pay if available at the checkpoint. Turn-start order: close Aegis Asset Transform interval, refresh essence and replenish permanent Shield, repay Debt, draw (first-turn exception), then other start-of-turn abilities; failed repayment ends the game before draw.

See [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md) for authoritative rules and runtime details.

### 3.3 Tomes

Tomes are study-only cards, not Actions. Studying a Tome consumes the normal study allowance, purges it from hand, and applies its specified study effects. Normal study grants one current and maximum essence; verify concrete Tome implementations to ensure this happens exactly once. Knowledge is granted according to the Tome text, not in addition to an unspecified default knowledge grant.

- Knowledge Tomes grant two specified knowledge symbols.
- Acquisition Tomes grant one specified knowledge and create a named card in hand.
- Infrastructure Tomes grant one specified knowledge and create a weak Asset directly in Play.
- Hybrid Acquisition Tomes offer a choice of exactly one of two specified colors and create a named card in hand.
- Universal Compendium offers exactly one of all five colors, with no created card.

Creation in hand is not drawing or playing. Created cards retain all normal costs, knowledge gates, Debt and additional costs when played. Creation directly in Play bypasses play costs and requirements and does not count as playing; normal entering-play events still occur. Printed Forecast and Debt do not trigger on direct creation. The five infrastructure Assets are generated-only (`generatedOnly: true`).

See [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md) for full Tome rules and implementation details.

## 4. Turn phases, initiative, and speed

The turn state machine is:

```text
REDRAW -> BEGIN -> MAIN_BEFORE -> ATTACK -> ATTACK_PLAY
                                      | (no attackers)
                                      v
                                   MAIN_AFTER -> END -> next BEGIN
ATTACK_PLAY -> BLOCK -> BLOCK_PLAY -> MAIN_AFTER
```

`turnPlayer` is the owner of the turn; `activePlayer` has initiative for the next action. These are not always the same person.

- The engine distinguishes **slow** and **fast** play conditions.
- Actions, Units and Assets are ordinarily slow unless they have the Fast supertype.
- Fast is a supertype independent of card type. Fast Actions retain former Cantrip timing and do not automatically draw a card. Fast Units retain ordinary deployment restrictions unless they have Blitz.
- Playing a card or activating an ability hands initiative to the opponent.
- Passing once hands initiative to the opponent; two consecutive passes resolve the stack or advance phase if the stack is empty.
- Attacker and blocker declarations are special actions that advance phases.
- `BEGIN` and `END` are primarily automatic.

**Do not infer that any action is usable at any time merely because it has a low cost.** Use the card type's timing implementation and `canPlaySlow` / `canPlayFast`.

Source: [TurnManager.java](../Server/src/main/java/com/visitor/game/parts/TurnManager.java), [ClientActions.java](../Server/src/main/java/com/visitor/game/parts/ClientActions.java), [Playable.java](../Server/src/main/java/com/visitor/card/properties/Playable.java).

## 5. Playing cards, the stack, and targets

Cards are played from hand, subject to controller, initiative, zone, timing, essence, knowledge, and target legality. `ClientActions.playCard` validates before mutating state.

A typical card play:
1. validates play and targets;
2. stores selected targets;
3. extracts the card from hand;
4. pays essence (unless a valid free-play effect applies);
5. pays additional costs;
6. puts the card on the shared stack;
7. emits a play event and gives initiative to the opponent.

The stack is last-in, first-out (new entries at index 0, resolved from index 0). `Playable.resolve` executes registered resolution effects, places the card in its destination zone, then runs after-resolution effects. Actions ordinarily move to discard; persistent units/assets enter Play.

**Free play is not free of all constraints:** a valid free-play credit can bypass essence payment, but knowledge, timing, targets, and additional costs still require checking as applicable.

Targeting can distinguish cards, units, players, allies/enemies, zones, and counts. `Effect` records target zones; resolution checks some target state, but not every original predicate. Write unambiguous targets and test whether they remain legal if the board changes.

**Resolution nuance:** `Stack.resolveStack` may continue through multiple entries after two passes based on a stack-size heuristic. Do not assume a response window is guaranteed between every object.

Source: [Playable.java](../Server/src/main/java/com/visitor/card/properties/Playable.java), [Stack.java](../Server/src/main/java/com/visitor/game/parts/Stack.java), [ClientActions.java](../Server/src/main/java/com/visitor/game/parts/ClientActions.java).

## 6. Card types and zones

**Card type taxonomy:** `Action` is the authoritative one-shot card type (`Spell`, `Cantrip`, and `Ritual` are retired design terms; Java implementation classes `Spell`/`Cantrip`/`Ritual` remain legacy class names per [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md)). Every card has a `supertypes` array; `Fast` is stored there as an independent supertype.

The Java rules engine composes cards from capabilities rather than parsing the JSON's prose automatically. Relevant categories:

| Category | Typical implementation |
|---|---|
| Unit | Slow persistent card; attack, health, shield, combat abilities, deployment |
| Asset | Slow persistent card with ongoing or activated abilities |
| Action | One-shot card that resolves to discard; slow unless Fast |
| Fast (supertype) | Fast play timing, independent of card type; no automatic draw |
| Tome | Study-oriented card with special purging behavior |
| Attachment | Persistent attached card with attachment rules |
| AbilityCard | Internal stack object representing an ability |

The engine's primary zones are `Deck`, `Hand`, `Play`, `Discard_Pile`, `Stack`, and `None`. Composite zone constants such as `Both_Play`, `Players`, and `Both_Play_With_Players` are query selectors, not extra storage zones.

**Zone-sensitive effects** (copy, return to hand, purge, discard, revive) need explicit source/destination and must use the proper lifecycle functions. A card can have a distinct UUID and controller; do not assume the engine tracks a separate original owner in every path.

Source: [Base.java](../Server/src/main/java/com/visitor/game/parts/Base.java), [Card.java](../Server/src/main/java/com/visitor/card/Card.java), [engine guide](docs/RULES_ENGINE_GUIDE.md).

## 7. Combat: attacking and blocking

### 7.1 Attacking

**Normal attacks target the opposing player only.** Units may block attacks, but cannot be declared as attack targets under ordinary combat rules. Killer is an explicit exception allowing its special unit-versus-unit attack; do not generalize this exception to normal attacks or design effects assuming ordinary attacks can target units. Direct damage, destruction and other targeted effects are unaffected.

Attacks are declared in the `ATTACK` phase against the opposing player only. A normal attacker depletes. It must be in play, ready, and allowed to attack. Units normally cannot attack during their deployment turn; **Blitz** bypasses that restriction. **Defender** prevents attacking. **Vigilance** allows an attack without normal depletion.

### 7.2 Blocking

The defending player declares blockers in `BLOCK`. A blocker must be in play, not depleted, and legally able to block the chosen attacker. **Unblockable** prevents blocking. **Evasive** requires the blocker to have Evasive or Reach. The present implementation records at most one blocker per attacker.

### 7.3 Combat damage

The engine processes a first-strike stage and a normal stage, with death checks and events between stages. FirstStrike-capable attackers and blockers act in the first stage; other units act in the normal stage. Combat damage is marked separately from ordinary spell damage.

- Unblocked ordinary attacks deal attack damage to the opposing player; Killer uses its separate unit-targeting rules.
- Blocked attacks normally damage the blocker; the blocker damages the attacker.
- **Trample** can pass excess damage to the defending controller, subject to the engine's damage implementation.
- **Deadly** is tracked for combat damage and can make a unit lethal even if damage would not ordinarily reduce its health to zero.
- **Killer** is implemented as a limited activated action allowing a unit to attack an enemy unit directly in a main phase. It is not identical to an ordinary player attack.

Source: [CombatEngine.java](../Server/src/main/java/com/visitor/game/parts/CombatEngine.java), [Damagable.java](../Server/src/main/java/com/visitor/card/properties/Damagable.java), [ClientActions.java](../Server/src/main/java/com/visitor/game/parts/ClientActions.java).

## 8. Health, damage, shields, healing, and growth

- Damage is absorbed by shields first, then temporary health, then ordinary health.
- Shields may be printed/permanent or temporary. Temporary shields are consumed first; temporary shields expire at end of turn.
- **Permanent shield refreshes to maximum at the start of its controller's turn** for units still in Play and for players. This makes shielded units much more resilient than equal-health unshielded units.
- Lost ordinary health does **not** automatically refill at turn end.
- **Healing** restores ordinary health up to current maximum health.
- **Regenerate** is implemented through a unit's turn behavior, not necessarily as a generic end-of-every-turn shield effect; verify its exact amount/timing in the keyword handler.
- **Decay** on the unit's new turn reduces maximum health, current health, and attack by one.
- **Lifelink** heals the damage source's controller; **Drain** heals the source card.
- `addAttackAndHealth(..., turnly)` distinguishes temporary bonuses from persistent bonuses; permanent bonuses may raise maximum health, while temporary health is tracked separately.

**Design consequence:** a +0/+2 permanent health buff, a temporary +0/+2, a heal 2, and Shield 2 are mechanically different. Do not price them as interchangeable.

Source: [Damagable.java](../Server/src/main/java/com/visitor/card/properties/Damagable.java), [Player.java](../Server/src/main/java/com/visitor/game/Player.java).

## 9. Destruction, sacrifice, and death events

`Death` and `Sacrifice` are distinct event concepts in the unified event pipeline (`EventFoundation.java` / `Events.java`). The engine also tracks the number of friendly unit deaths per controller during the current turn. Death history is cleared on a new turn.

A card that requires an allied unit to die as an **additional cost** should be implemented as a cost effect, not as a post-resolution effect. Sacrifice-related payoffs must check the actual sacrifice event; destruction is not automatically equivalent to sacrifice unless the relevant action emits the corresponding event.

Death-trigger abilities can fire even after a unit has left play because deregistration of event listeners is deferred until the event batch completes. Newly created events may wait for another event-processing call unless nested processing is invoked.

**Design consequence:** wording such as `Whenever another allied unit dies`, `Whenever you sacrifice an allied unit`, and `When this unit dies` denotes materially different trigger conditions.

Source: [Base.java](../Server/src/main/java/com/visitor/game/parts/Base.java), [EventFoundation.java](../Server/src/main/java/com/visitor/game/events/EventFoundation.java), [Events.java](../Server/src/main/java/com/visitor/game/parts/Events.java).

## 10. Triggered and activated abilities

**Authoritative stack rule (approved 2026-12-12):** **Activated abilities use the stack; triggered abilities do not use the stack and resolve immediately.**

The event system includes turn start/end, draw, discard, study, knowledge gained, sacrifice, transform, play, enter play, damage, death, and attack. Triggered abilities register event observers (`TypedObserver`); when their trigger condition fires, they **do not use the stack and resolve immediately** at the event checkpoint. Triggered processing is FIFO by event batch; for each event, the turn player's registered cards are processed before the opponent's, then registration order. Nested event processing is possible.

Activated abilities use registered `ActivatedAbility` objects, activation costs (including essence, knowledge, and depletion), conditions, and target selection. Paying activation costs places an `AbilityCard` onto the LIFO stack, where both players receive priority and may respond with Fast Actions or stack interactions before the ability resolves. `{Use}` in card text is a presentation convention for an activated ability; inspect the card implementation for its actual cost and timing.

Source: [EventFoundation.java](../Server/src/main/java/com/visitor/game/events/EventFoundation.java), [Events.java](../Server/src/main/java/com/visitor/game/parts/Events.java), [ActivatedAbility.java](../Server/src/main/java/com/visitor/card/containers/ActivatedAbility.java), [Activatable.java](../Server/src/main/java/com/visitor/card/properties/Activatable.java).

## 11. Keywords and mechanics: design checklist

The authoritative keyword catalogue contains **24 structured keywords** (**21** active in `Guides/omen_cards.json` plus **3** retained global engine keywords: `Lifelink`, `Unblockable`, `Vigilance`). `Research` and `Graft` are **retired** (0 cards in `Guides/omen_cards.json`, 0 entries in `Card.Keyword`). **Do not assume every named mechanic in card text is automatically parsed; implement and test it in Java.**

- **Blitz:** attacks despite deployment restriction.
- **Vigilance:** attacks without normal depletion (global mechanic; excluded from Aegis/Yellow).
- **Defender:** cannot attack.
- **Evasive / Reach / Unblockable:** change block eligibility.
- **FirstStrike:** earlier combat damage step.
- **Deadly:** lethal combat-damage condition.
- **Trample:** excess combat damage can spill over (global mechanic; excluded from Ash/Red).
- **Shrapnel N:** Red numbered combat keyword — whenever blocked, deals `N` damage to the defending player upon blocker declaration.
- **Lifelink:** source's controller gains health from damage.
- **Drain:** source heals itself from damage.
- **Decay:** recurring attack/health deterioration.
- **Regenerate:** healing mechanic; check the registered handler.
- **Killer:** once-limited activated unit-to-unit combat action.
- **Debt:** mandatory next-own-turn essence repayment or game loss.
- **Insight / Forecast:** cost reduction and top-of-deck inspection/reordering keywords.
- **Mobilize / Command / Retaliate:** Aegis primary/secondary structured keywords (see Approved Aegis mechanical expansion below).
- **Named keyword actions (non-structured, in text):** `Suppress` (Yellow unit depletion/lock), `Displace N` (Blue deck-tuck removal), `Lien N` (Purple turn-start upkeep tax), `Lockdown N` (Yellow Asset disabling), and Red `Impulse` play (see `OMEN-BALANCE-002` rulings below).
- **Research / Graft:** retired from active OMEN design (0 cards in `Guides/omen_cards.json`; removed from `Card.Keyword`).

**Adapt, Harvest:** The Strain mechanics are present in the card database; confirm their Java implementations, event semantics, per-turn limits, and exact timing before creating additional cards that depend on them. Their presence in card text alone is not proof of a rules-engine keyword.

### Transform — all factions

Transform is a universal presence-based mechanic on Units and Assets. A permanent automatically transforms into its designated stronger form when its card-specific condition is satisfied. Use `Transform: [Condition]. Transform into [Name].` and `"Transform": 1`, with `transformInto` containing the destination stable ID. The destination is generated-only and not independently deck-buildable. Resolve after the current effect and lethal checks; emit only one transform event, not play, entry, death or sacrifice. Preserve instance identity, controller, owner, zone, all existing stat bonuses (permanent and temporary, with original expiration), marked damage, spent shield amount, depletion (except Asset-to-Unit Transform, which readies the new Unit), deployment history, combat assignment, suppression counters, and legal attachments. Replace printed characteristics and intrinsic abilities; recalculate external continuous effects without double-counting and recheck lethal state. Combat continues using transformed characteristics. All independently granted keywords persist through transformation with their original durations; intrinsic printed keywords are replaced. Transformation progress survives controller changes and all zone changes, but qualifying events count only as specified by the condition. The transformed form persists in all zones; copies use the transformed form. Transformed forms retain the original printed essence cost and knowledge requirements. See [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md) for authoritative rules and implementation details.

## 12. Card design standards for Omen

Transform is available to all factions, not exclusive to Strain.

### 12.1 Faction identities

| Faction | Core gameplay identity | Typical advantage |
|---|---|---|
| Blue / Parallax | Direct knowledge acquisition, knowledge scaling, Insight and Forecast | Threshold upgrades, precise interaction, cards and essence explicitly earned through effects |
| Green / The Primordial Strain (The Strain) | Survival, adaptation, biological growth, combat, Transform | Permanent unit development, healing, evolution |
| Purple / Covenant | Death, sacrifice, drain, recursion, Forecast, Debt (primary) | Convert life and units into removal, cards, or tokens |
| Red / Ash | Aggression, Blitz, direct damage, expendable troops, Debt (secondary); no Trample | Tempo, damage, pressure, short-lived resource access |
| Yellow / Aegis | Shield, Mobilize, Command, Suppress, Retaliate, defensive control; no Vigilance or Cancel | Durable battlefield, tactical readying, containment |

These are **card-design policy**, not hard-coded engine restrictions. The engine is authoritative for actual runtime behavior; the card database and approved design decisions are authoritative for intended card definitions and faction identity.

### 12.2 Debt pricing and card text template

For a Debt card, immediate essence cost plus Debt should equal the estimated cost of an equivalent non-Debt card plus one essence. For essence generation also require combined cost greater than essence gained. These are design benchmarks, not runtime restrictions; test repayment capacity and tempo.

```text
[Base effect].
{B}{B} - [Extra effect].
```

Knowledge threshold symbols are not payments. `{1}` or `{2}` in an activated cost refers to essence; `{Use}` denotes an activation. Use numeric essence icons, stat icons (`2{S}`, `2{A}`, `2{H}`, `+1{A}/+1{H}`), permanent duration by default, alphabetical grouped knowledge icons, and a new line before each threshold. Printed keywords belong in structured data except required `Harvest:`, `Command`, `Retaliate:`, and `Transform:` text prefixes. State targets, destinations and temporary durations explicitly.

For detailed prose conventions see [OMEN_Card_Text_Conventions.md](OMEN_Card_Text_Conventions.md).

### 12.3 JSON source of truth

**Card database:** [`Guides/omen_cards.json`](omen_cards.json), branch `main`. Always read the latest repository version before modifying it. Omen has **no rarities**. Units use two subtypes in **species, job/role** order. Preserve stable IDs and unrelated card fields. The JSON describes cards; Java engine classes/callbacks implement their actual behavior.

## 13. Specific design hazards and open rules questions

1. **Study vs knowledge:** Normal study grants essence/max essence plus knowledge. Research is retired.
2. **Essence refresh:** Temporary essence expires at turn end and is spent first; permanent max essence is distinct.
3. **Shields:** Permanent shields replenish at the start of their controller's turn; this greatly affects removal efficiency.
4. **Event loops:** Purple sacrifice and death engines can trigger multiple follow-up events. Confirm cost-vs-effect and trigger ordering.
5. **Adapt and self-damage:** Check survival timing and per-turn trigger limits before adding repeatable self-damage.
6. **Free play:** Essence bypass does not imply bypassing knowledge, additional costs, or target legality.
7. **Target legality:** Some checks are performed at announcement; resolution does not necessarily re-evaluate all predicates.
8. **Stack priority:** The stack resolver may continue through several entries without reopening a response window between each.
9. **Copies and recursion:** Specify destination (hand vs battlefield), fresh instance identity, printed vs modified stats, and whether death abilities can loop.
10. **Knowledge thresholds:** Symbol-dash formatting is a convention, not an automatic interpreter.
11. **Turn draw count:** The first turn has no automatic draw; each subsequent turn draws one card. Balance card-advantage effects against this baseline.
12. **Blocking:** Engine currently supports one blocker per attacker; avoid designing effects assuming multi-block unless engine changes.
13. **Keyword implementation:** Card text may describe mechanics not yet implemented in Java. Verify before declaring support.
14. **Damage:** Shields prevent health loss and may prevent some damage-trigger interactions; test damage events with fully shielded targets.
15. **Fast:** Independent supertype replacing retired Cantrip/Ritual speed categories; it does not grant draw or Blitz.

## 14. Implementation and testing checklist for new cards

1. Fetch current `main` branch card database and relevant Java card/type/keyword classes.
2. Confirm the effect is expressible with existing engine callbacks, events, targeting, and zone helpers.
3. Specify card name, ID, types, species/job subtypes for units, essence cost, knowledge requirements, printed stats, keywords, and exact card text.
4. Write conditional upgrades with `{B}{B} -`-style syntax; explicitly implement knowledge checks.
5. Test insufficient essence, insufficient knowledge, wrong timing, studied state, invalid targets, and opponent initiative.
6. Test effect resolution when a target changes zones, is destroyed, or loses legality.
7. Test damage vs shields, permanent vs temporary stats, and end-of-turn cleanup.
8. Test triggered abilities for own/other deaths, sacrifice vs destruction, simultaneous deaths, and event loops.
9. Test repeatable activations, cost payment, free-play interactions, and once-per-turn reset.
10. Validate JSON and ensure no rarity field; keep the branch `main` authoritative.
11. Flag any ambiguity instead of inventing a rule; update this reference when the engine's behavior changes.

## 15. Source index

- [Comprehensive Rulebook](OMEN_Comprehensive_Rulebook.md) — authoritative numbered gameplay rules specification.
- [Implementation Guide](Implementation/OMEN_Implementation_Guide.md) — current-state engineering architecture, invariants, and verification workflows.
- [Detailed engine guide](docs/RULES_ENGINE_GUIDE.md) — code-level walkthrough and historical baseline analysis.
- [Base.java](../Server/src/main/java/com/visitor/game/parts/Base.java) — game state, zones, death counts, match execution.
- [TurnManager.java](../Server/src/main/java/com/visitor/game/parts/TurnManager.java) — phases, pre-refresh Transforms, turn draws, Lien upkeep, cleanup.
- [ClientActions.java](../Server/src/main/java/com/visitor/game/parts/ClientActions.java) — legal player commands, studies, attacks, blockers.
- [Player.java](../Server/src/main/java/com/visitor/game/Player.java) — resources, health, hand, study allowances.
- [Studiable.java](../Server/src/main/java/com/visitor/card/properties/Studiable.java) — ordinary study and Tome purging.
- [Playable.java](../Server/src/main/java/com/visitor/card/properties/Playable.java) — play costs, eligibility, targets, resolution.
- [CombatEngine.java](../Server/src/main/java/com/visitor/game/parts/CombatEngine.java) — combat stages, Shrapnel, and Killer.
- [Damagable.java](../Server/src/main/java/com/visitor/card/properties/Damagable.java) — shields, damage, stat modifications.
- [Stack.java](../Server/src/main/java/com/visitor/game/parts/Stack.java) — stack order and resolution.
- [Events.java](../Server/src/main/java/com/visitor/game/parts/Events.java) — event batching and trigger dispatch.
- [EventFoundation.java](../Server/src/main/java/com/visitor/game/events/EventFoundation.java) — unified typed event attempts, facts, and replacement contracts.
- [Card.java](../Server/src/main/java/com/visitor/card/Card.java) — card identity, keywords, zones, capabilities.
- [Card-text conventions](OMEN_Card_Text_Conventions.md) — prose and symbol templates.

---
**Maintenance rule:** When source code and this document disagree, the source code wins for implementation facts. When engine behavior and intended game design disagree, record the discrepancy and ask for a rule decision before modifying gameplay. This document should be updated with any approved rules changes.


## Approved design clarifications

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


## Approved terminology and event clarifications

Use allied unit; unit means in play, unit card means outside play. Any enemy means an enemy unit or opposing player. Use {H} for variable Health quantities as well as numeric amounts; Heal N{H} removes damage, not maximum Health. Use Deplete for exhaustion. Use Give for imperative stat changes and gains for declarative effects. Voluntary destruction costs are Sacrifice and emit sacrifice and death events under ordinary rules; destruction effects that are not costs remain unchanged. Create without a destination means in play; explicitly specify hand and other zones. Use When for entry/death and Whenever for repeatable triggers. Knowledge replacements affect only the specified effect, preserving conditions and independent effects.


## Approved paired stat modifier convention

All explicit signed Attack/Health modifiers must display both components, Attack first and Health second, including zero components. Examples: `+1{A}/+0{H}`, `+0{A}/+1{H}`, `-3{A}/-0{H}`. This is formatting only: preserve magnitudes, signs, duration and mechanics. Shield grants, healing and stat comparisons are not paired modifiers.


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


## Final approved Aegis clarifications

Printed Mobilize is restricted to permanents and triggers on entry into Play. Actions express Mobilize in ordinary card text and resolve it in written effect order. Transform preserves all suppression counters. Evaluate Aegis Commander's end-of-turn Transform condition before end-of-turn abilities resolve; Defense Network's subsequent Mobilize cannot retroactively satisfy that check.


## Approved Aegis Vigilance and Cancel removal

Aegis no longer has Vigilance or Cancel, including all Yellow hybrid cards. Both mechanics remain available outside Aegis; do not remove global rules or engine support. Remove printed Vigilance without compensation. Prohibit applies Suppress twice to the same legal target, adding two suppression counters. Aegis High Commander has independent Command 2 and Command 3 auras, each granting other allied units +1{A}/+1{H}; both apply cumulatively at Command 3 (+2{A}/+2{H}). Preserve all other approved mechanics and stats.

### Aegis Commander

ID: `base.AegisCommander`; keywords: `{"Transform":1,"Command":1}`.

```text
Command 2: Other allied units gain +1{A}/+1{H}.
Transform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.
```


## Approved shield replenishment timing

Permanent Shield replenishes to its current maximum at the start of its controller's turn (for players, their own turn), not at either player's turn end. Only the active controller's units in Play and that player replenish. Temporary Shield still expires at end of turn and is not replenished. Replenishment is not a shield grant, damage, healing, readying or Mobilize event; suppression does not prevent it. Transform does not replenish Shield. At turn start, refresh essence and replenish the active player's permanent Shield and that of their units in Play, then repay Debt, then perform the normal draw (subject to the first-turn exception), then resolve other start-of-turn abilities. Shield replenishment is part of the refresh phase and occurs before Debt repayment.


## Approved Ash Trample removal

Trample is not available to Ash, including any card requiring Red knowledge (hybrids and transformed forms included). Remove printed and granted Trample from these cards without compensation. Preserve Trample on non-Red cards and retain global mechanic support. External effects from other factions may still grant Trample under ordinary rules; this restriction concerns card design, not an immunity.



## Approved Asset Transform cycle

Transform is universal on Units and Assets. Five new deck-buildable Assets cost 2 essence and require two knowledge of their faction; their generated-only transformed forms retain the same cost and requirements. Asset-to-Unit and Asset-to-Asset transitions preserve instance identity, ownership, controller, zone, original deployment history, legal attachments and applicable modifiers. Asset-to-Unit readies the new Unit (explicit exception to normal Transform depletion preservation); Asset-to-Asset preserves depletion. No entry, play, creation or death event is emitted, only Transform. Use destination printed stats for Asset-to-Unit, with no invented prior damage or shield expenditure. Preserve existing Unit Transform rules.

For Parallax, Strain, Covenant and Ash, count at most one qualifying controller turn per instance, non-consecutive, with threshold three. Observe only while the source is in Play, on its controller's turn. Evaluate before other end-of-turn abilities resolve. Parallax requires completed Forecast inspecting at least one card; Strain requires allied survival of actual Health damage; Covenant requires allied sacrifice; Ash requires combat or non-combat damage to opponent (actual Health damage under existing damage convention). Preserve accumulated progress across zones. No retroactive event credit.

Aegis observes the entire interval between starts of its controller's turns, requiring no actual player Health damage; shield-only damage and non-damage Health loss do not disqualify. Its interval necessarily closes at turn start, not end of turn. Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

All initial and transformed abilities are approved. No new keyword. Existing frequency restriction guideline applies; Oracle's draw cap is intentional.


## Final approved Asset Transform clarifications

Aegis counts only complete intervals from one controller turn start to the next, continuously in Play under the same controller. The partial interval after entry never counts. Close the interval and evaluate Citadel Construction Site before essence and permanent Shield refresh. If it transforms, The Iron Citadel is eligible for its start-of-turn ability that same turn, in the ordinary start-of-turn ability phase after refresh, Debt repayment and draw. For all five Assets, leaving and reentering Play or changing controller preserves banked progress but resets the current observation window; discard unbanked qualifying events and interval state. Nonconsecutive completed progress remains valid. No retroactive credit. For Aegis, open a new full interval at the next controller turn start following entry or controller change; for the other four, observe new qualifying events while in Play on the current controller's turn. Count at most one progress per qualifying turn or interval.

Turn-start order: close Aegis observation interval and evaluate its Transform; refresh essence and replenish permanent Shield; repay Debt; draw subject to first-turn exception; resolve ordinary start-of-turn abilities, including newly transformed Iron Citadel. Test partial interval exclusion, three complete nonconsecutive intervals, interrupted windows, controller changes, preserved banked progress, and same-turn Iron Citadel trigger. No change to other turn-start ordering.


## Approved build-around engine expansion

The 15 new mono-faction cards (three per faction) are specified in the [engine card implementation guide](Implementation/OMEN_Implementation_Guide.md). The authoritative catalogue contains 252 records and 26 Transform pairs. Preserve existing faction restrictions, costs, timing, event distinctions and stable IDs. Engine payoffs observe accepted plays, completed Forecast, actual Health damage survival, positive Shield absorption, sacrifice, Debt incurrence/repayment, actual Mobilize readying, and attributable Action damage/death as specified. These are distinct events; do not infer one from another. Continuous bonuses recalculate without duplicate application and recheck lethal state after Health loss. Frequency guards are per source per global turn where explicitly printed; do not introduce additional caps. The four engine-card design edge cases are finalized below.


## Final approved engine card clarifications

- **Singularity Protocol:** Free Actions qualify when their printed essence cost exceeds zero; compare printed cost against actual essence paid at accepted play, including zero payment. A printed zero-cost Action paid for with zero essence does not qualify.
- **Evolutionary Overseer:** Only positive permanent Attack stat grants qualify for healing. Printed Attack changes on Transform, temporary bonuses and continuous aura recalculations do not qualify. The separate Transform draw trigger remains unchanged.
- **Infernal Accountant:** Emit one successful Debt repayment event per aggregate repayment, regardless of the number of obligations paid. No repayment event on failed payment or when no Debt is due.
- **The Endless Funeral:** Clear ritual counters when the Asset leaves Play. Re-entry starts with zero ritual counters. No change to ordinary counter rules for other cards.

These decisions supersede earlier open questions in the engine card implementation guide. No card text, costs, stats or frequency limits change.


## Approved alternate victory conditions

Five mono-faction Assets introduce alternate victory through `15{B}` (`The Unified Theorem`, `base.TheTheoryofEverything`), three transformed allied units each with at least `5{A}` and `5{H}` (`The Final Evolution`, `base.TheFinalEvolution`), `14` soul counters (`The Great Offering`, `base.TheGreatOffering`), `15` assault counters (`Total Insurrection`, `base.TotalWar`), or `5` dominion counters (`Total Containment Mandate`, `base.AbsoluteDominion`) respectively *(thresholds updated from their initial release values in `OMEN-BALANCE-002`, 2026-12-11)*. See [implementation guide](Implementation/OMEN_Implementation_Guide.md). Alternate-win triggers resolve without a player response window at their existing event checkpoint; revalidate the condition at settlement and require the same source Asset to remain in Play under the same controller (and not disabled by `Lockdown`). Named progress counters clear on leaving Play; copies accumulate independently. Ordinary defeat conditions including failed Debt repayment remain applicable. No new structured keyword. `Total Containment Mandate` (`base.AbsoluteDominion`) awards its qualifying counter before evaluating victory, so the fifth qualifying turn can win.


## Final approved alternate victory clarifications

- `The Final Evolution` checks current remaining Health (not maximum Health) and current Attack, each at least `5{A}` and `5{H}` (`OMEN-BALANCE-002`), for three distinct allied transformed units in Play. Copies of transformed forms qualify even if the copy itself never underwent Transform. Generated-only status alone does not establish eligibility.
- `Total Insurrection` (`base.TotalWar`) counts accepted Killer attacks as well as ordinary attacking unit declarations, once per attacking allied unit per accepted attack, winning at `15` assault counters (`OMEN-BALANCE-002`). Damage packets and rejected attacks do not count.
- If both players simultaneously satisfy terminal victory conditions at the same rules checkpoint, the player whose turn it is wins. Sequentially resolved terminal outcomes are not simultaneous; stop processing after the first terminal result. Preserve ordinary defeat conditions and response windows for unrelated effects; alternate-win claims themselves are not respondable. This turn-player tiebreaker supersedes the previously approved simultaneous-draw ruling; it requires no draw outcome in the wire protocol.


## Approved balance pass, interaction keywords, Set 2 & §13.14 rulings (`OMEN-BALANCE-002` / `OMEN-SET-001`, 2026-12-11)

The authoritative catalogue contains **272** records (**205** Set 1 `base.*` + **67** Set 2 `set2.*`; **239** deck-buildable [`172` base + `67` set2], **33** `generatedOnly` including `26` Transform destinations, `5` Infrastructure Assets, and `base.Bat`/`base.Zombie`) and **26** Transform pairs, preserving stable `base.*` IDs and legacy alias resolution for migrated `set2.*` cards.

- **§13.14 Shield-Absorption vs. *"survives damage"* (Option 1 — Approved):** *"Survives damage"* and all damage-taken triggers (`Adapt`, `Evolutionary Incubator`, `Living Rampart`, `Drain`, etc.) strictly require at least 1 point of actual Health damage dealt after Shield absorption; fully Shield-absorbed damage never counts as *"survives damage"*. To resolve the `GREEN+YELLOW` Fortify bridge without altering this global invariant, `set2.ArmoredSurvivor` (once per turn) and `set2.BastionEvolution` explicitly trigger on `"survives damage or its Shield absorbs damage"`.
- **§13.14 `base.ProtectiveField` Permanent vs. Temporary Shield:** Base mode (`"Give target allied unit 1{S} until end of turn."`) grants temporary Shield (increases current Shield only; expires at end of turn; does not replenish). The `{Y}{Y}` threshold replacement (`"Give it 1{S} instead."`) omits duration per OMEN's permanent-by-default convention and grants permanent Shield (increases both current and maximum Shield; replenishes at its controller's turn start).
- **`Shrapnel N` (Red numbered combat keyword):** Whenever a unit with `Shrapnel N` is blocked, it deals `N` damage to the defending player immediately upon blocker declaration.
- **`Displace N` (Blue positional removal):** Move target enemy unit or Asset from Play into its controller's deck as the `N`th card from the top (1-indexed; clamped to the bottom of the deck if fewer than `N - 1` cards are in the deck), running ordinary leave-play cleanup.
- **`Lien N` (Purple upkeep tax):** Place `N` Lien counters on target enemy unit or Asset. At the start of its controller's turn (after essence refresh, Debt repayment, and normal draw), its controller must pay `{N}` or sacrifice that permanent. Lien persists while the permanent remains in Play and clears upon leaving Play.
- **`Lockdown N` (Yellow Asset containment):** Place `N` Lockdown counters on target enemy Asset. While an Asset has one or more Lockdown counters, its activated abilities, triggered/observer abilities, Transform checks, and alternate-victory claims are disabled. At the end of its controller's turn, remove one Lockdown counter.
- **Impulse play (`Spoils of War`, `Notorious Raiders`):** Reveal the top `N` cards of your deck (without drawing or triggering draw-out loss); until end of turn you may play them (they cannot be studied). At the end of your turn, before hand-size discard, purge any of those cards not played this way.
- **Alternate-victory threshold updates:** `The Final Evolution` requires three transformed allied units each with at least `5{A}` and `5{H}`; `The Great Offering` requires `14` soul counters; `Total Insurrection` (`base.TotalWar`) requires `15` assault counters.


## Approved Best-of-3, 15-card sideboarding & Tournament Runs rules (`OMEN-BO3-001` / `OMEN-RUNS-001`, 2026-12-11)

Best-of-3 (Bo3) match variants operate alongside Best-of-1 (Bo1) across Constructed and Draft play (with optional Bo3 support in Ranked queues and Tournament Runs). The first player to win 2 games wins the Bo3 match (`2–0` or `2–1`). All four foundational rules decisions are approved:

- **BO3-1A (Combined 3-Copy Limit across Main Deck + Sideboard):** A Constructed deck consists of a Main Deck of at least **45** cards (no maximum) and an optional Sideboard of **0 to 15** cards. The Constructed copy limit of **at most 3 copies per canonical card** applies across the **Main Deck and Sideboard combined** (only legal-set, non-token, non-generated-only cards are permitted).
- **BO3-2 (Deterministic Game 2 / Game 3 Starting Player):** The starting player of Game 1 is chosen uniformly at random by the server. In Game 2 and Game 3 of a Bo3 series, the **loser of the immediately preceding game automatically plays first** (deterministic server-authoritative starting player; no extra play-or-draw modal).
- **BO3-3A (Constructed Between-Game Sideboarding, Timer & Auto-Revert):** Between games of a Constructed Bo3 series, players enter a **120-second** server-authoritative sideboarding window. Asymmetric swaps between the registered Main Deck and registered Sideboard are allowed provided that:
  1. The post-sideboard Main Deck contains at least **45** cards;
  2. The post-sideboard Sideboard contains at most **15** cards; and
  3. The exact multiset union (`postMain ∪ postSideboard`) equals the player's registered pool (`registeredMain ∪ registeredSideboard`).
  Players cannot modify their configuration after locking in (`Ready`). If the 120-second timer expires before a player locks in, the server cleanly locks their latest valid configuration (falling back to their valid registered configuration if needed). At the end of the Bo3 match, both players' decks **automatically revert** to their registered original Main Deck and Sideboard.
- **BO3-4A (Draft Bo3 Sideboarding):** In Draft Bo3, a player's entire **40-card drafted pool** serves as their registered pool: the registered Main Deck contains **30 to 40** cards from that drafted pool, and all remaining drafted cards (`0 to 10` cards) form the Sideboard. Between games, players may perform asymmetric swaps within the same 120-second timer as long as the post-sideboard Main Deck contains **30 to 40** cards and `postMain ∪ postSideboard` equals the exact same 40-card drafted pool. Decks automatically revert to the registered starting Draft configuration at match end.
- **Series Scoring, Forfeit & Single Atomic Settlement:** Conceding a live game ends only that game (entering sideboarding if neither player has 2 wins yet, or concluding the series on the opponent's 2nd win). Explicitly forfeiting the series (or conceding during sideboarding) awards the Bo3 match victory to the opponent immediately. Ranked MMR (`OMEN-RANK-001`) and Tournament Run records (`OMEN-RUNS-001`) settle atomically and idempotently **once per completed Bo3 match**, never per individual game.
- **RUN-1B (7-Win / 3-Loss Tournament Runs):** Constructed Runs (`RUN_FORMAT_CONSTRUCTED`, locked deck) and Draft Runs (`RUN_FORMAT_DRAFT`, 30–40 card active deck editable between matches strictly from the server-owned immutable 40-card drafted pool) conclude at **7 Wins** (`COMPLETED_TROPHY`), **3 Losses** (`ELIMINATED`), or explicit `ResignRun` (`RESIGNED`, blocked while in-match). See [`TOURNAMENT_RUNS_DESIGN.md`](docs/TOURNAMENT_RUNS_DESIGN.md).

## Approved Runtime Formats, 6-Pack Sealed & Ability Stack Rulings (`OMEN-MODES-001`, 2026-12-12)

- **Runtime Format Selection (`EXPANDED_ALL` default / `SET1_STANDARD` toggle):** Card-set legality is selected at runtime via `CardFormat` and validated server-side across Casual, Ranked, Runs, Bo3, Draft, Sealed, Private Lobbies, and AI matches. `CARD_FORMAT_EXPANDED_ALL` (Set 1 `base.*` + Set 2 `set2.*`) is the default format; `CARD_FORMAT_SET1_STANDARD` restricts decks, drafts, and sealed pools to Set 1 (`base.*`) only. PvP matchmaking queues segregate players by format.
- **6-Pack Sealed Mode:** A Sealed pool consists of **60 cards** generated deterministically via seeded `MatchRng` across **6 × 10-card packs** with guaranteed per-pack color collation (at least 1 card of each of the 5 Knowledge colors) and Tome collation (at least 1 Tome per pack when present in the legal format pool). Players build a **30 to 40 card** Main Deck from their 60-card pool; all remaining cards (`20 to 30`) form their sideboard for between-game Bo3 sideboarding and between-match editing in 7-Win / 3-Loss Sealed Runs (`RUN_FORMAT_SEALED`). See [`SEALED_AND_FORMATS_DESIGN.md`](docs/SEALED_AND_FORMATS_DESIGN.md).
- **Activated vs. Triggered Ability Stack Rule (2026-12-12):** **Activated abilities use the stack; triggered abilities do not use the stack and resolve immediately.** Activated abilities pay costs and place an `AbilityCard` onto the LIFO stack (respondable by Fast Actions and stack interactions). Triggered abilities resolve immediately at their event checkpoint without entering the stack.


