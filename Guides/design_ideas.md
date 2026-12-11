# Omen — Design Ideas

## Mandatory design approval

Whenever there are pending design choices, ask the user before finalizing the designs. Identify unresolved rules, balance choices, timing, interactions and data-model decisions; present concrete options and recommendations where useful. Do not silently resolve them or treat provisional assumptions as approved. Incorporate the user's answers into the card database, rules and implementation guides before marking designs final. This applies to new cards, redesigns and mechanics.

**Status:** Design backlog and adopted mechanic history. Individual sections indicate approval and implementation status.  
**Authoritative card database:** [omen_cards.json](omen_cards.json) on the `main` branch.  
**Authoritative rulebook:** [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) (quick reference: [OMEN_Rules_Reference.md](OMEN_Rules_Reference.md)).  
**Authoritative color pie:** [OMEN_Color_Pie.md](OMEN_Color_Pie.md) (faction mechanical strengths, weaknesses, hard prohibitions, dual-color/hybrid/colorless rules, 257-card audit, and escalated boundary decisions).

## 1. Debt — Borrowing from the future

**Concept:** Debt grants immediate power at the risk of losing the game if the player cannot repay a specified amount of essence on their next turn. This mechanic represents borrowing resources from the future with a binding obligation.

**Status:** Approved active design implemented in `Guides/omen_cards.json` and `Server/`. See [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md) for current authoritative rules and runtime details.

**Factions:** Purple (Covenant), primary; Red (Ash), secondary; also Purple/Red hybrids.

- **Purple:** Forbidden bargains, life-or-death obligations, sacrifice, and desperate recursion. Debt creates a meaningful price for powerful short-term effects.
- **Red:** Explosive tempo, direct damage, and all-in attacks. Debt supports aggressive plays that must win quickly or leave enough resources to survive the next turn.
- **Purple/Red:** A natural home for risky finishers and sacrifice-driven bursts that convert future survival into present pressure.

### Proposed rules text

```text
Debt {3}.
```

**Proposed meaning:** When a player incurs `Debt {N}`, they must pay `{N}` essence on **their next turn**. If they cannot pay the full amount when the debt comes due, they **lose the game**. This is a mandatory payment, not an optional choice.

`{N}` is the existing numeric essence notation. Debt does not spend knowledge, increase maximum essence, or automatically grant essence. Any immediate benefit must be written separately on the card.

### Historical illustrative concepts (superseded by the approved card specifications)

See [Debt implementation guide](Implementation/OMEN_Implementation_Guide.md) for current values.

**Desperate Bargain** — Purple/Red Action, cost `{2}`, knowledge `{P}{R}`

```text
Gain {5} this turn.
Debt {4}.
```

An aggressive essence burst that lets the player act now but demands repayment on their next turn.

**All or Nothing** — Red Action, cost `{4}`, knowledge `{R}{R}`

```text
Give allied units +3/+0 and Blitz until end of turn.
Debt {5}.
```

An all-in attack that threatens immediate victory but leaves a dangerous future obligation.

**Infernal Contract** — Purple Action, cost `{3}`, knowledge `{P}{P}`

```text
Draw 3 cards.
Debt {3}.
```

A forbidden bargain that trades future survival for present card advantage.

### Timing and engine decisions to settle before implementation

1. **When does the debt come due?** Recommended: at the beginning of the debtor's next turn, **after** the normal turn-resource refresh but **before** other beginning-of-turn triggers or discretionary actions. This is a proposal, not current engine behavior.
2. **Can temporary essence pay debt?** Recommended: yes, if already available at the exact payment checkpoint; temporary essence from effects triggered later in that turn cannot retroactively pay it.
3. **How do multiple debts stack?** Recommended: combine all debts due at the same checkpoint into one mandatory payment. If the total cannot be paid, the player loses.
4. **Does repayment reduce available essence for that turn?** Yes. The payment must be spent from the player's actual essence pool, not merely checked as an affordability condition.
5. **Can debt be prevented, reduced, or transferred?** No such effects are proposed initially. Add them only after debt itself has been tested.
6. **Can a player incur debt on an opponent's turn?** If so, define “next turn” as the next turn controlled by the indebted player, not the next turn in the global sequence.
7. **How does debt interact with free plays, cancellation, and copies?** Define when the obligation is incurred (recommended: on resolution of the Debt-bearing effect). Cancelled effects should not incur debt unless debt is explicitly an additional cost.
8. **What if the player already has a pending debt?** Track the due turn and total owed, display it clearly, and never silently discard obligations.

### Balance considerations

**Canonical pricing:** Immediate essence cost + Debt = estimated equivalent non-Debt cost + 1. For essence-generating cards, combined cost must also strictly exceed essence gained; immediate gain should exceed immediate cost for acceleration. Exceptions require explicit balance justification. Benchmarks are estimates, not runtime restrictions.

Debt is an unusually severe downside: failure means an immediate loss, not merely lost health or a skipped turn. Costs should therefore be calibrated against the engine's actual essence refresh and study economy. Avoid cards that create unavoidable losses without a plausible repayment path, and avoid giving low-cost aggressive decks effectively free wins before debt becomes due.

Initial playtesting should compare debt cards against ordinary temporary-essence generation, burst damage, and card draw. Pay particular attention to how debt interacts with the first turn (no automatic draw), the one-card-per-turn baseline thereafter, and any effects that increase maximum essence.

### Implementation guidance for a future coding agent

**Do not change implementation code without explicit authorization.** If approved later, implement debt as a tracked player obligation with: amount, controller, due turn, a mandatory payment checkpoint, and a loss-on-nonpayment condition. Add UI/state visibility for pending debt. Test the turn refresh ordering, insufficient payment, exact payment, multiple obligations, temporary essence, turn transitions, cancellation, copies, and game-end precedence. The rules reference now describes intended Debt rules; this does not establish runtime support.

---

## 2. Research N — Preparation (retired)

**Status:** Retired from active design; retained for future reconsideration. Candidate faction: Blue (Parallax).

A card with Research N must be studied N times before it can be played. Each Research study removes one point without granting essence or knowledge. It consumes the ordinary study allowance when performed regularly. This mechanic was removed because it competes with ordinary resource progression and Parallax's knowledge acceleration. Potential future uses include delayed rituals, experimental technology and unusually powerful entities. Do not reintroduce without approval.

## 3. Tome design and balance guidelines

Knowledge budget: two fixed knowledge; or one knowledge plus a card in hand; or one knowledge plus a weak Asset in Play. Hybrid acquisition chooses one of two colors. Universal choice grants one of five colors without a created card. Directly created Assets should be significantly weaker than ordinary Assets and generally require essence, sacrifice or another meaningful resource for repeatable effects. Avoid free recurring draw, essence, unit creation, permanent stat growth and shield accumulation. Prefer temporary bonuses, specialized effects and generated-only Assets. Hand-created cards retain ordinary play restrictions and may have ordinary power levels. Evaluate sacrifice loops, stacking, resource loops and faction synergies. Creation Tomes must not obsolete two-knowledge Tomes; exceptions require explicit balance justification and testing.

## 4. Combat design constraint

**Normal attacks target the opposing player only.** Units may block attacks, but cannot be declared as attack targets under ordinary combat rules. Killer is an explicit exception allowing its special unit-versus-unit attack; do not generalize this exception to normal attacks or design effects assuming ordinary attacks can target units. Direct damage, destruction and other targeted effects are unaffected.

## Transform — universal unit and asset mechanic

Transform is a universal presence-based mechanic on Units and Assets. A permanent automatically transforms into its designated stronger form when its card-specific condition is satisfied. Use `Transform: [Condition]. Transform into [Name].` and `"Transform": 1`, with `transformInto` containing the destination stable ID. The destination is generated-only and not independently deck-buildable. Resolve after the current effect and lethal checks; emit only one transform event, not play, entry, death or sacrifice. Preserve instance identity, controller, owner, zone, all existing stat bonuses (permanent and temporary, with original expiration), marked damage, spent shield amount, depletion (except Asset-to-Unit Transform, which readies the new Unit), deployment history, combat assignment and legal attachments. Replace printed characteristics and intrinsic abilities; recalculate external continuous effects without double-counting and recheck lethal state. Combat continues using transformed characteristics. All independently granted keywords persist through transformation with their original durations; intrinsic printed keywords are replaced. Transformation progress survives controller changes and all zone changes, but qualifying events count only as specified by the condition. The transformed form persists in all zones; copies use the transformed form. Transformed forms retain the original printed essence cost and knowledge requirements. See [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md) for authoritative rules and runtime details.

## Graft — biological inheritance (retired)

**Status:** Retired from active design (0 cards in `Guides/omen_cards.json`); retained here for historical reference only. Former faction: The Primordial Strain.

Graft was a presence-based keyword with a card-specific death effect (`Graft: When this unit dies, give another allied unit [stat bonus].`) transferring lasting growth to another allied unit. Do not introduce new Graft cards without approval. Discarded Specimen and The Prime Organism were redesigned around Transform; only a deprecated legacy enum entry remains in `Card.Keyword`. Retirement focuses Strain on survival, growth, and Transform rather than inheritance.

## Backlog

Further ideas can be added to this document as separate numbered sections. Only move a proposal into [omen_cards.json](omen_cards.json) after its wording and intended rules are approved.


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


## Frequency restrictions — mandatory design guideline

Use once-per-turn and similar frequency restrictions sparingly. Reserve them for extremely powerful effects whose unrestricted repetition would create excessive value, oppressive interactions or problematic loops. Ordinary triggered and activated abilities should generally remain unrestricted by artificial frequency caps; prefer appropriate costs, conditions and effect magnitudes. Evaluate existing restrictions individually rather than removing them indiscriminately. Obtain user approval before finalizing any card redesign or removing an existing restriction.


## After-Transform effects (design idea)

Explore adding After-Transform effects to Transform cards: card-specific effects that occur after a unit transforms. Effects should reflect the faction identity and reward satisfying the transformation condition. This is a backlog idea, not an approved mechanic; timing, templating and balance require user approval before finalization.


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

The cycle supports Forecast/Insight combo, survival/evolution, sacrifice/Debt recursion, Blitz/burn, and Shield/Mobilize/Command. Build-around cards should require complementary deck construction rather than unconditional efficiency. Monitor resource-positive loops and repeated triggers without silently imposing frequency caps.


## Final approved engine card clarifications

- **Singularity Protocol:** Free Actions qualify when their printed essence cost exceeds zero; compare printed cost against actual essence paid at accepted play, including zero payment. A printed zero-cost Action paid for with zero essence does not qualify.
- **Evolutionary Overseer:** Only positive permanent Attack stat grants qualify for healing. Printed Attack changes on Transform, temporary bonuses and continuous aura recalculations do not qualify. The separate Transform draw trigger remains unchanged.
- **Infernal Accountant:** Emit one successful Debt repayment event per aggregate repayment, regardless of the number of obligations paid. No repayment event on failed payment or when no Debt is due.
- **The Endless Funeral:** Clear ritual counters when the Asset leaves Play. Re-entry starts with zero ritual counters. No change to ordinary counter rules for other cards.

These decisions supersede earlier open questions in the engine card implementation guide. No card text, costs, stats or frequency limits change.


## Approved alternate victory conditions

Five mono-faction Assets introduce alternate victory through 15 Blue knowledge, three transformed allied units each with at least 7 Attack and 7 Health, 20 soul counters, 25 assault counters, or 5 dominion counters respectively. See [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md). Alternate-win triggers resolve without a player response window at their existing event checkpoint; revalidate the condition at settlement and require the same source Asset to remain in Play under the same controller. Named progress counters clear on leaving Play; copies accumulate independently. Ordinary defeat conditions including failed Debt repayment remain applicable. No new structured keyword. Absolute Dominion awards its qualifying counter before evaluating victory, so the fifth qualifying turn can win. The catalogue contains 257 records and 26 Transform pairs.


## Final approved alternate victory clarifications

- The Final Evolution checks current remaining Health (not maximum Health) and current Attack, each at least 7, for three distinct allied transformed units in Play. Copies of transformed forms qualify even if the copy itself never underwent Transform. Generated-only status alone does not establish eligibility.
- Total War counts accepted Killer attacks as well as ordinary attacking unit declarations, once per attacking allied unit per accepted attack. Damage packets and rejected attacks do not count.
- If both players simultaneously satisfy terminal victory conditions at the same rules checkpoint, the player whose turn it is wins. Sequentially resolved terminal outcomes are not simultaneous; stop processing after the first terminal result. Preserve ordinary defeat conditions and response windows for unrelated effects; alternate-win claims themselves are not respondable. This turn-player tiebreaker supersedes the previously approved simultaneous-draw ruling; it requires no draw outcome in the wire protocol.

These rulings supersede earlier open questions. No printed card text, costs, thresholds or other card definitions change.
