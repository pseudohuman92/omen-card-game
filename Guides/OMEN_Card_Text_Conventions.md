# Omen — Card Text Conventions and Templating Guide

**Reference:** `Guides/omen_cards.json` (**272** records at this revision: **205** Set 1 `base` + **67** Set 2 `set2`; **239** deck-buildable, **33** `generatedOnly`).  
**Purpose:** Standardize card text for designers and coding agents. The JSON is authoritative for intended card definitions; [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) is authoritative for gameplay rules; the server is authoritative for actual runtime behavior. Flag discrepancies.

## 1. Data and resource conventions

Cards use `id`, `set` (`"base"` or `"set2"`), `name`, `types`, `supertypes`, `subtypes`, `essenceCost`, `knowledgeRequirements`, `printedStats`, `keywords`, `text`, `flavorText`, and optionally `designId`, `generatedOnly`, and `transformInto`. Omen has **no rarities**. Units have printed `attack`, `health`, and `shield`; non-units usually have `printedStats: null`. Tomes generally have no essence cost.

**Knowledge and essence are separate resources.** Knowledge gates card eligibility and may scale effects. Essence pays for playing cards and activating abilities. Meeting a knowledge threshold never spends knowledge, and gaining knowledge does not automatically generate essence. A card must explicitly grant essence.

`knowledgeRequirements` expresses minimum knowledge needed to play the card; knowledge-dependent effects belong in `text`. Research is retired. Insight modifies essence cost, not knowledge requirements.

## 2. Knowledge symbols and conditional upgrades

| Symbol | Meaning |
|---|---|
| `{B}` | Blue knowledge |
| `{G}` | Green knowledge |
| `{P}` | Purple knowledge |
| `{R}` | Red knowledge |
| `{Y}` | Yellow knowledge |
| `{1}`, `{2}` | Essence payment when used in activated costs |
| `{Use}` | Activated use action |
| `{~}` | Placeholder for source card name |

**Formatting rule (mandatory):** Always insert a newline immediately before every knowledge-conditional ability of the form `{B} - [Effect]`, including repeated-symbol thresholds such as `{B}{B}` and mixed-color thresholds such as `{B}{R}`. Each threshold-and-effect clause must start on its own line, never immediately after another sentence. Apply this rule to all five knowledge colors and to multiple conditional abilities on the same card.

**Preferred template for newly created cards:**

```text
[Base effect].
{B}{B} - [Extra or replacement effect].
```

The repeated knowledge symbols indicate a threshold, not a payment. Use `instead` when an upgrade replaces the base effect; use an additional sentence when it adds a benefit. For example:

```text
Deal 2 damage to any enemy.
{R}{R}{R} - Deal 3 damage instead.
```

An effect requiring `{B}{B}{B}` may appear on a card requiring only one Blue knowledge to play. Multifaction threshold notation should be verified against the engine before use. Use symbol-based quantities in all new card prose, including knowledge thresholds, gains, and scaling; the symbol-dash syntax is the preferred authoring style for conditional upgrades.

### 2.1. Knowledge gain notation (canonical template)

Use symbol notation whenever an effect **grants knowledge**, rather than spelling out the color name:

```text
Gain {B}.
Gain {B}{B}.
Gain {B}{G}.
When this unit enters play, gain {B}.
```

**Template:** `Gain {COLOR_SYMBOLS}.` Each symbol grants one knowledge of that color. Repeated symbols grant multiple knowledge; mixed symbols grant the indicated combination. For example, `Gain {B}` means gain one Blue knowledge and **does not** grant essence. Use lowercase `gain` when the verb occurs mid-sentence. This applies to spell effects, triggered abilities, and activated abilities, as well as Tome study rewards.

**Scope:** The `Gain` template covers acquisition. The general quantity convention in §2.2 also applies to knowledge counts, scaling, and trigger descriptions. The `{B}{B} -` prefix remains a **threshold**, not a gain or payment.

### 2.2. Knowledge quantities in all card prose (canonical template)

**For one to five consecutive icons of the same knowledge color, repeat the color symbol exactly that many times. For more than five consecutive icons of the same color, use the number immediately followed by a single knowledge icon (for example, `6{B}` or `15{B}`). Never use apostrophe-s plurals such as `{B}'s`.**

Apply the rule independently to each consecutive same-color group in mixed-color text; preserve canonical faction ordering. This is a card-text notation rule only and does not change knowledge quantities, costs, or mechanics.

| Avoid | Prefer |
|---|---|
| `3 Blue knowledge` or `3 {B}'s` | `{B}{B}{B}` |
| `5 or more Blue knowledge` | `at least {B}{B}{B}{B}{B}` |
| `2 Red knowledge` | `{R}{R}` |
| `4 Green knowledge` | `{G}{G}{G}{G}` |
| `2 Purple knowledge` | `{P}{P}` |
| `3 Yellow knowledge` | `{Y}{Y}{Y}` |
| `1 Blue knowledge` | `{B}` |
| Six consecutive Blue icons | `6{B}` |
| Fifteen consecutive Blue icons | `15{B}` |
| Six Blue icons followed by two Green icons | `6{B}{G}{G}` |

**Templates:**

```text
If you have at least {B}{B}{B}{B}{B}, draw a card.
Deal 1 damage for each {R}{R} you have.
Gain {B}{G}.
{B}{B} - Draw an additional card.
```

- For **knowledge gains**, `Gain {B}{B}.` grants two Blue knowledge; mixed symbols grant the indicated combination.
- For **thresholds**, `If you have at least {B}{B}{B}` checks three Blue knowledge without spending it. The compact upgrade prefix `{B}{B} -` also expresses a threshold.
- For **scaling**, use a repeated-symbol group as the unit of measurement (for example, `for each {R}{R} you have`). If rounding is relevant, define it explicitly.
- For **variable quantities** that cannot be expanded into a fixed number of symbols, describe the variable in prose rather than inventing a symbol or writing `X {B}'s`.
- These symbols denote knowledge, **not essence**. Knowledge requirements and knowledge-based effects do not spend knowledge.

This convention applies to every faction and to both new card designs and future prose revisions.

## 2.3. Stat symbols and permanent-by-default duration (mandatory)

**Use explicit stat icons in all card text** instead of writing the words Shield, Attack, or Health when referring to numeric stat amounts:

| Avoid | Use |
|---|---|
| `Shield 2` or `2 Shield` | `2{S}` |
| `Attack 2` or `2 Attack` | `2{A}` |
| `2 Health` | `2{H}` |
| `+1/+1` | `+1{A}/+1{H}` |
| `+2/+2` | `+2{A}/+2{H}` |
| `+3/+1` | `+3{A}/+1{H}` |
| `-1/-2` | `-1{A}/-2{H}` |

Apply `{A}`, `{H}`, and `{S}` consistently to numerical references in gains, losses, healing, damage-related stat changes, and comparisons where appropriate. For example:

```text
Give target allied unit 2{S}.
Give target allied unit +2{A}/+0{H} until end of turn.
Heal 2{H} from target allied unit.
Give target allied unit +1{A}/+1{H}.
{G}{G}{G} - Give it +2{A}/+2{H} instead.
```

**Duration rule: permanent is the default.** Do not write `permanently` for a lasting effect. Specify a duration only when an effect is temporary (for example, `until end of turn`) or conditional. This applies to stat bonuses, shield grants, and other lasting effects unless the underlying rules explicitly define a different duration.

```text
Give target allied unit +1{A}/+1{H}.
Give target allied unit 2{S}.
Give target allied unit +1{A}/+1{H} until end of turn.
```

The no-duration convention changes **wording**, not the engine's actual duration semantics. Coding agents must confirm that each intended lasting or temporary modifier is implemented correctly; do not assume that removing `permanently` from display text automatically changes engine behavior. Existing knowledge threshold formatting remains unchanged: start every `{B}{B} - [Effect]` (or other color combination) on a new line.

## 2.4. Canonical faction icon ordering (mandatory)

Whenever knowledge symbols from **multiple factions** appear together in card text or a knowledge cost/requirement, **sort the symbols alphabetically by their corresponding English color names**.

**Canonical order:** `{B} → {G} → {P} → {R} → {Y}` (Blue, Green, Purple, Red, Yellow).

Group repeated symbols of the same color together. Apply this convention to knowledge requirements, knowledge gains, and knowledge-conditional ability thresholds, including hybrid cards.

| Incorrect | Correct |
|---|---|
| `{R}{B}` | `{B}{R}` |
| `{P}{G}{B}` | `{B}{G}{P}` |
| `{Y}{R}{B}{G}` | `{B}{G}{R}{Y}` |
| `{R}{B}{R}{B}` | `{B}{B}{R}{R}` |

```text
Gain {B}{G}.
{B}{B}{R}{R} - Deal 4 damage instead.
```

This rule applies only to **grouped faction symbols**. It does not reorder separate effects, change their meaning, or alter numeric essence icons such as `{3}`. It is a formatting convention and does not change the underlying knowledge requirements or payment rules.

## 3. Triggered abilities

Use `When` for an event-triggered effect and `Whenever` for repeatable event triggers; the engine determines exact timing. Common templates:

```text
When this unit enters play, [effect].
When {~} dies, [effect].
Whenever another allied unit dies, [effect].
Whenever this unit attacks, [effect].
At the start of your turn, [effect].
At the end of your turn, [effect].
The first time each turn [event], [effect].
```

`another` or `other` excludes the source itself when relevant. Specify once-per-turn limits explicitly. Use allied unit consistently.

## 4. Activated abilities and additional costs

```text
{Use}: Create a Stormtrooper.
{1}, Purge a unit from your discard pile: Create an Insect.
{2}, Sacrifice an allied unit: Draw a card.
{Y}{Y}{Y} - {2}: Create a Sentry.
```

Before the colon: activation cost or conditions. After the colon: effect. A knowledge threshold before a dash is **not** an essence cost. A spell's additional cost is different from an activated ability:

```text
Additional Cost — Sacrifice an allied unit.
Destroy target enemy unit.
```

Existing cards use both hyphen and em dash for `Additional Cost`. Prefer the em dash in new cards if the parser supports it. Voluntary destruction costs use Sacrifice, including sacrifice event semantics.

## 5. Targeting and zones

**Normal attacks target the opposing player only.** Units may block attacks, but cannot be declared as attack targets under ordinary combat rules. Killer is an explicit exception allowing its special unit-versus-unit attack; do not generalize this exception to normal attacks or design effects assuming ordinary attacks can target units. Direct damage, destruction and other targeted effects are unaffected.

Use target allied unit, target enemy unit, any enemy, each unit and explicit zone-qualified unit card terminology. Any enemy means enemy unit or opposing player.

Use explicit destinations for unusual creation or movement:
- `Draw a card.`
- `Return target unit to its controller's hand.`
- `Purge target unit from your discard pile.`
- `Create a Bat.` (in play)
- `Create a copy of it in your hand.` (Deathless Spawn)
- `Create a copy of that unit. It gains Blitz and Decay.`

Create without a destination means in play; hand creation is not drawing.

## 6. Statistics, shields, and duration

Use stat icons and permanent-by-default duration as specified in §2.3. Heal N{H} from a unit removes existing damage. Use {H} for variable Health quantities. Use Give for imperative stat changes and gains for declarative effects.

## 7. Named mechanics and structured keywords

The authoritative keyword catalogue contains **24 structured keywords** (**21** active in `Guides/omen_cards.json`, plus **3** retained global engine keywords with 0 printed cards):

| Category | Keywords | Representation |
|---|---|---|
| **Active numbered (7)** | Adapt, Debt, Forecast, Insight, Mobilize, Regenerate, Shrapnel | Store the numeric value in `keywords`, e.g. `"Adapt": 2`, `"Debt": 3`, `"Insight": 2`, `"Shrapnel": 2` |
| **Active presence-based (14)** | Blitz, Command, Deadly, Decay, Defender, Drain, Evasive, FirstStrike, Harvest, Killer, Reach, Retaliate, Trample, Transform | Store `1` in `keywords`, e.g. `"Blitz": 1`, `"Transform": 1` |
| **Retained global engine keywords (3)** | Lifelink, Unblockable, Vigilance | Valid global mechanics (0 printed cards currently; Vigilance is excluded from Aegis/Yellow) |

**Retired keywords:** `Research` and `Graft` are **retired** from OMEN (0 cards in `Guides/omen_cards.json` and 0 entries in `Card.Keyword`). Do not add `Research` or `Graft` to any card.

**Printed keywords are represented only in `keywords` and are not repeated in `text`. The four active exceptions are `Harvest:`, `Command N:`, `Retaliate:`, and `Transform:`, whose card-specific conditions or effects must remain in `text`.** Other printed keywords (including `Adapt`, `Insight`, `Forecast`, `Debt`, `Mobilize`, `Regenerate`, `Shrapnel`, `Killer`, and `Blitz`) belong exclusively in `keywords`. Conditional or activated `Forecast`, `Debt`, and `Mobilize` remain in `text` (and Actions express `Mobilize` in ordinary card text, not as a printed keyword).

- `Harvest: Whenever another allied unit dies, [card-specific effect].`
- `Command N: [card-specific aura or condition].`
- `Retaliate: [card-specific effect].`
- `Transform: [Condition]. Transform into [Name].`
- `Adapt` / `Shrapnel`: store the numbered value in `keywords` and do not duplicate `Adapt N.` or `Shrapnel N.` in `text`.

Examples:

```json
{
  "keywords": {"Adapt": 2},
  "text": "At the end of your turn, deal 1 damage to this unit."
}
```

```json
{
  "keywords": {"Harvest": 1},
  "text": "Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}."
}
```

`Fast` is a supertype, not a keyword. Shield grants and named keyword actions (`Suppress`, `Displace N`, `Lien N`, `Lockdown N`) are not entries in `keywords`; conditional or temporary keyword grants remain in `text` as abilities:

- **`Displace N` (Blue):** `Displace target enemy unit or Asset N.` (and conditional upgrade `6{B} - Displace it 5 and draw a card instead.`).
- **`Lien N` (Purple):** `Lien target enemy unit or Asset N.` (upkeep tax: pay `{N}` or sacrifice at start of controller's turn).
- **`Lockdown N` (Yellow):** `Lockdown target enemy Asset N.` (disables Asset abilities, Transform, and alternate-victory claims; removes 1 counter at end of controller's turn).
- **`Impulse` play (Red):** Written explicitly without a keyword prefix: `Reveal the top N cards of your deck. Until end of turn, you may play them. At the end of your turn, purge any of those cards not played this way.` (or singular `Reveal the top card... purge it if it was not played this way.`).
- **Shield-absorption bridge (`§13.14`):** Because `"survives damage"` strictly requires actual Health damage (`> 0` after Shield absorption), cards that intentionally trigger on both actual Health damage and Shield absorption must explicitly write `"survives damage or its Shield absorbs damage"` (e.g., `set2.ArmoredSurvivor`, `set2.BastionEvolution`).

### Transform

Transform is a universal presence-based mechanic on Units and Assets. A permanent automatically transforms into its designated stronger form when its card-specific condition is satisfied. Use `Transform: [Condition]. Transform into [Name].` and `"Transform": 1`, with `transformInto` containing the destination stable ID. The destination is generated-only (`generatedOnly: true`) and not independently deck-buildable. Resolve after the current effect and lethal checks; emit only one transform event, not play, entry, death or sacrifice. Preserve instance identity, controller, owner, zone, all existing stat bonuses (permanent and temporary, with original expiration), marked damage, spent shield amount, depletion (except Asset-to-Unit Transform, which readies the new Unit), deployment history, combat assignment, suppression counters, and legal attachments. Replace printed characteristics and intrinsic abilities; recalculate external continuous effects without double-counting and recheck lethal state. Combat continues using transformed characteristics. All independently granted keywords persist through transformation with their original durations; intrinsic printed keywords are replaced. Transformation progress survives controller changes and all zone changes, but qualifying events count only as specified by the condition. The transformed form persists in all zones; copies use the transformed form. Transformed forms retain the original printed essence cost and knowledge requirements. See [OMEN_Comprehensive_Rulebook.md](OMEN_Comprehensive_Rulebook.md) and [OMEN_Implementation_Guide.md](Implementation/OMEN_Implementation_Guide.md) for full rules and runtime details.

### Structured keyword deduplication (mandatory)

If a card's ability is already represented in its structured `keywords` field, **do not repeat that keyword in its `text` field**, **except for the required `Harvest:`, `Command`, `Retaliate:`, and `Transform:` prefixes**. The `keywords` field is the authoritative representation of printed keywords and their values or parameters; `text` contains only additional abilities not already encoded there.

**Incorrect:**

```json
{
  "keywords": {"Blitz": 1, "Trample": 1},
  "text": "Blitz. Trample. When this unit dies, draw a card."
}
```

**Correct:**

```json
{
  "keywords": {"Blitz": 1, "Trample": 1},
  "text": "When this unit dies, draw a card."
}
```

- Store printed keywords in `keywords`; only `Harvest`, `Command`, `Retaliate`, and `Transform` retain required text prefixes in active designs.
- A keyword **granted conditionally or temporarily by an ability** may still be mentioned in `text` (for example, `Give target allied unit Blitz until end of turn.`), because that effect is not a printed keyword on the source card.
- A card with only structured keywords may legitimately have an empty `text` field.
- Avoid removing keyword mentions from triggered or activated effects merely because the same keyword also appears in `keywords`; distinguish an actual grant from redundant printed-keyword text.

## 8. Tomes, studying, and Blue identity

Tomes use `Study: Gain {B}{B}` or mixed symbols such as `Study: Gain {B}{G}`. This is not the same as a card directly generating knowledge. Blue (Parallax) is intended to **acquire more knowledge and scale with accumulated knowledge**, not merely receive extra study actions.

```text
Gain {B}.
When this unit enters play, gain {B}.
{B}{B}{B} - Draw an additional card.
```

Cards may explicitly convert knowledge into temporary essence, but knowledge itself is never essence. Insight reduces essence cost without spending knowledge; Forecast manipulates the deck without drawing.

## 9. Style recommendations

- Prefer short imperative sentences with periods.
- Use one effect per sentence; use newlines to separate activated abilities or threshold upgrades.
- Write targets, owners/controllers, zones, quantities, and durations explicitly.
- Prefer `When this unit enters play` and `When this unit dies` for newly authored unit text unless the engine requires `{~}`.
- Preserve the exact distinction between `when`, `whenever`, `another`, `instead`, and `until end of turn`.
- Use `Action` instead of `Spell`. Cantrip and Ritual are retired subtypes. Store Fast in `supertypes`, not `keywords` or `text`. Every record has a `supertypes` array (empty by default). Render Fast Action or Fast Unit; Fast does not imply draw or Blitz.
- Units follow **species then job/role** as two subtypes (e.g. `Human Assassin`, `Machine Sentry`).
- Never add rarity metadata.

## 10. Runtime verification

Verify targeting, keyword stacking, sacrifice events, copy and creation destinations, and modifier persistence against the engine. Resolved design decisions are not open questions.

## 11. Checklist for an agent

Before implementing or editing a card: inspect the current schema and rules engine; preserve IDs and unrelated fields; keep essence and knowledge separate; use knowledge-threshold symbol-dash notation for new cards; verify targets, zones, timing, and duration; reuse registered mechanics; test card interactions; flag unresolved ambiguities instead of inventing rules; validate JSON after changes.

---
*This is a card-text authoring reference. It does not change the rules engine or the card database.*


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


## Activated ability cost ordering (mandatory)

When an activated ability has both an essence cost and a use cost, always place the essence cost before `{Use}`.

- Correct: `{1}, {Use}: [Ability]`
- Incorrect: `{Use}, {1}: [Ability]`

This is a text templating rule and does not change activation payment semantics.


## Canonical terminology and event semantics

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

### Sentry

ID: `base.Sentry`; keywords: `{"Command":1}`.

```text
Command 2: This unit gains +1{A}/+1{H}.
```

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

Use explicit paired stat symbols, printed Mobilize only in structured keywords, and Command thresholds in text. Named ritual counters are not structured keywords. For Asset auras use 'Allied units' rather than 'Other allied units' because the source is not a unit.


## Final approved engine card clarifications

- **Singularity Protocol:** Free Actions qualify when their printed essence cost exceeds zero; compare printed cost against actual essence paid at accepted play, including zero payment. A printed zero-cost Action paid for with zero essence does not qualify.
- **Evolutionary Overseer:** Only positive permanent Attack stat grants qualify for healing. Printed Attack changes on Transform, temporary bonuses and continuous aura recalculations do not qualify. The separate Transform draw trigger remains unchanged.
- **Infernal Accountant:** Emit one successful Debt repayment event per aggregate repayment, regardless of the number of obligations paid. No repayment event on failed payment or when no Debt is due.
- **The Endless Funeral:** Clear ritual counters when the Asset leaves Play. Re-entry starts with zero ritual counters. No change to ordinary counter rules for other cards.

These decisions supersede earlier open questions in the engine card implementation guide. No card text, costs, stats or frequency limits change.


## Approved alternate victory conditions

Five mono-faction Assets introduce alternate victory through `15{B}` (`The Unified Theorem`, `base.TheTheoryofEverything`), three transformed allied units each with at least `5{A}` and `5{H}` (`The Final Evolution`, `base.TheFinalEvolution`), `14` soul counters (`The Great Offering`, `base.TheGreatOffering`), `15` assault counters (`Total Insurrection`, `base.TotalWar`), or `5` dominion counters (`Total Containment Mandate`, `base.AbsoluteDominion`) respectively (thresholds updated from initial design in `OMEN-BALANCE-002`, 2026-12-11). See [implementation guide](Implementation/OMEN_Implementation_Guide.md). Alternate-win triggers resolve without a player response window at their existing event checkpoint; revalidate the condition at settlement and require the same source Asset to remain in Play under the same controller (and not disabled by `Lockdown`). Named progress counters clear on leaving Play; copies accumulate independently. Ordinary defeat conditions including failed Debt repayment remain applicable. No new structured keyword. `Total Containment Mandate` (`base.AbsoluteDominion`) awards its qualifying counter before evaluating victory, so the fifth qualifying turn can win.

## Final approved alternate victory clarifications & `OMEN-BALANCE-002` / `OMEN-SET-001` sync

- `The Final Evolution` checks current remaining Health (not maximum Health) and current Attack, each at least `5{A}` and `5{H}` (`OMEN-BALANCE-002`), for three distinct allied transformed units in Play. Copies of transformed forms qualify even if the copy itself never underwent Transform. Generated-only status alone does not establish eligibility.
- `Total Insurrection` (`base.TotalWar`) counts accepted Killer attacks as well as ordinary attacking unit declarations, once per attacking allied unit per accepted attack, winning at `15` assault counters (`OMEN-BALANCE-002`). Damage packets and rejected attacks do not count.
- `The Great Offering` (`base.TheGreatOffering`) wins at `14` soul counters (`OMEN-BALANCE-002`).
- If both players simultaneously satisfy terminal victory conditions at the same rules checkpoint, the player whose turn it is wins. Sequentially resolved terminal outcomes are not simultaneous; stop processing after the first terminal result. Preserve ordinary defeat conditions and response windows for unrelated effects; alternate-win claims themselves are not respondable.
- The authoritative catalogue (`Guides/omen_cards.json`) contains **272** records (**205** Set 1 `base.*` + **67** Set 2 `set2.*`; **239** deck-buildable, **33** `generatedOnly` including `base.Bat` and `base.Zombie`), **26** Transform pairs, and **24** structured keywords (`21` active incl. `Shrapnel` + `3` retained global).
