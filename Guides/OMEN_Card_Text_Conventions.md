# Omen — Card Text Conventions and Templating Guide

**Reference:** `Guides/omen_cards.json` (207 records at this revision).  
**Purpose:** Standardize card text for designers and coding agents. The JSON is authoritative for intended card definitions; the server is authoritative for actual runtime behavior. Flag discrepancies.

## 1. Data and resource conventions

Cards use `id`, `name`, `types`, `supertypes`, `subtypes`, `essenceCost`, `knowledgeRequirements`, `printedStats`, `keywords`, `text`, and optionally `designId`. Omen has **no rarities**. Units have printed `attack`, `health`, and `shield`; non-units usually have `printedStats: null`. Tomes generally have no essence cost.

**Knowledge and essence are separate resources.** Knowledge gates card eligibility and may scale effects. Essence pays for playing cards and activating abilities. Meeting a knowledge threshold never spends knowledge, and gaining knowledge does not automatically generate essence. A card must explicitly grant essence.

`knowledgeRequirements` expresses minimum knowledge needed to play the card; knowledge-dependent effects belong in `text`. Research is retired from the intended game. Insight modifies essence cost, not knowledge requirements.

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

**Represent every explicit colored-knowledge quantity by repeating the color symbol exactly that many times. Never use a numeral followed by a knowledge symbol, and never use apostrophe-s plurals such as `{B}'s`.**

| Avoid | Prefer |
|---|---|
| `3 Blue knowledge` or `3 {B}'s` | `{B}{B}{B}` |
| `5 or more Blue knowledge` | `at least {B}{B}{B}{B}{B}` |
| `2 Red knowledge` | `{R}{R}` |
| `4 Green knowledge` | `{G}{G}{G}{G}` |
| `2 Purple knowledge` | `{P}{P}` |
| `3 Yellow knowledge` | `{Y}{Y}{Y}` |
| `1 Blue knowledge` | `{B}` |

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
Give target allied unit +2{A} until end of turn.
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
Whenever another friendly unit dies, [effect].
Whenever this unit attacks, [effect].
At the start of your turn, [effect].
At the end of your turn, [effect].
The first time each turn [event], [effect].
```

`another` or `other` excludes the source itself when relevant. Specify once-per-turn limits explicitly. The source database uses both `ally` and `friendly`; do not assume they are interchangeable without consulting the engine.

## 4. Activated abilities and additional costs

```text
{Use}: Create a Stormtrooper.
{1}, Purge a unit from your discard pile: Create an Insect.
{2}, Destroy an ally unit: Draw a card.
{Y}{Y}{Y} - {2}: Create a Sentry.
```

Before the colon: activation cost or conditions. After the colon: effect. A knowledge threshold before a dash is **not** an essence cost. A spell's additional cost is different from an activated ability:

```text
Additional Cost — Destroy an ally unit.
Destroy target enemy unit.
```

Existing cards use both hyphen and em dash for `Additional Cost`. Prefer the em dash in new cards if the parser supports it. Do not replace `Destroy` with `Sacrifice` without verifying rules semantics.

## 5. Targeting and zones

**Normal attacks target the opposing player only.** Units may block attacks, but cannot be declared as attack targets under ordinary combat rules. Killer is an explicit exception allowing its special unit-versus-unit attack; do not generalize this exception to normal attacks or design effects assuming ordinary attacks can target units. Direct damage, destruction and other targeted effects are unaffected.

Observed target vocabulary includes `target enemy unit`, `target ally unit`, `target friendly unit`, `target card`, `any enemy`, `each unit`, and `all units`. These are not necessarily equivalent. `Any enemy` may include a player; `enemy unit` does not.

Use explicit destinations for unusual creation or movement:
- `Draw a card.`
- `Return target unit to its controller's hand.`
- `Purge target unit from your discard pile.`
- `Create a Bat.` (default destination defined by the engine)
- `Create a copy of it in your hand.` (Deathless Spawn)
- `Create a copy of that unit. It gains Blitz and Decay.`

Distinguish `create`, `create and draw`, and `create ... in your hand`.

## 6. Statistics, shields, and duration

Use `+N/+N` for attack/health changes, `+N Attack` when only attack changes, and `Shield N` for shields. Examples:

```text
Give target friendly unit +1/+2 permanently.
Give target friendly unit +2/+0 until end of turn.
Deal 3 damage to each unit.
Heal 2 damage from target friendly unit.
Remove all shields from target ally unit.
Gain 2 essence this turn.
```

**Permanent** and **until end of turn** are different. Some older cards omit durations; consult the rules engine before assuming a default. Shields can be printed or granted; confirm how shield damage and expiration work. The source uses both `life` and `health` for players; standardize only after verifying engine semantics.

For variable effects, state the reference value and cap: `for every 2 Blue knowledge you have, up to 3 cards`. For once-per-turn abilities, state whether the cap is per turn or per trigger.

## 7. Named mechanics and structured keywords

The legacy server defines **18 keywords** in `Server/src/main/java/com/visitor/card/Card.java` (the `Card.Keyword` enum).

| Category | Keywords | Representation |
|---|---|---|
| **Numbered (3)** | Adapt, Regenerate, Research (legacy) | Store the numeric value in `keywords`, e.g. `"Adapt": 2` |
| **Presence-based (15)** | Blitz, Deadly, Decay, Defender, Drain, Evasive, FirstStrike, Graft, Harvest, Killer, Lifelink, Reach, Trample, Unblockable, Vigilance | Store `1` in `keywords`, e.g. `"Graft": 1` |

**Printed keywords are normally represented only in `keywords` and are not repeated in `text`. The exceptions are legacy `Graft` and `Harvest`, whose literal prefixes must remain for server compatibility, and intended `Transform`, whose card-specific condition must remain in text.** Other printed keywords, including Adapt, Insight, Forecast, Regenerate, Killer, and Blitz, remain exclusively in `keywords`.

**Graft and Harvest are server-detected text prefixes.** Keep `Graft:` or `Harvest:` at the start of the corresponding card-specific ability, while also retaining the structured `"Graft": 1` or `"Harvest": 1` entry.

- `Harvest: Whenever another allied unit dies, [card-specific effect].`
- `Graft: When this unit dies, give another allied unit [stat bonus].`
- `Adapt`: store its numbered value in `keywords` and do not duplicate `Adapt N.` in `text`.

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

```json
{
  "keywords": {"Graft": 1},
  "text": "Graft: When this unit dies, give another allied unit +1{A}/+1{H}."
}
```

**Engine behavior:** The `Card` constructor checks for literal `text.contains("Graft:")` and `text.contains("Harvest:")` to register the keywords. These checks do **not** implement the abilities; the separate `graft(...)` and `harvest(...)` methods register their effects. Preserve both the text prefixes and structured database keyword entries until the server's data-loading contract is explicitly changed. No implementation code changes are part of this revision.

`Fast` is a supertype, not a keyword. Shield grants are not entries in the `Card.Keyword` enum; do not add them to `keywords` solely because they appear in text. Conditional or temporary keyword grants remain in `text` as abilities.

### Intended keyword migration

Graft is retired from active design. Do not add it to new cards. Existing Graft cards have been redesigned; the legacy Graft prefix is documented only for runtime migration. The legacy server catalogue below/above is not the intended catalogue.

Remove Research from new design data. Insight, Forecast and Debt are numbered keywords; printed instances belong in `keywords`, while conditional or activated Forecast and Debt remain in `text`. Insight is Blue; Forecast is Blue and Purple; Debt is primary in Purple and secondary in Red. These are intended additions, not verified server support. The target catalog including Transform has 20 keywords (five numbered and fifteen presence-based). Printed Debt uses a numeric value, e.g. `"Debt": 3`; conditional text uses `incur Debt {3}`. Debt pricing: immediate cost plus repayment equals equivalent non-Debt cost plus one; combined cost must exceed essence gained.

### Transform (intended mechanic)

Transform is a universal presence-based unit mechanic. A unit automatically transforms into its designated stronger form when its card-specific condition is satisfied. Use `Transform: [Condition]. Transform into [Name].` and `"Transform": 1`, with `transformInto` containing the destination stable ID. The destination is generated-only and not independently deck-buildable. Resolve after the current effect and lethal checks; emit only one transform event, not play, entry, death or sacrifice. Preserve instance identity, controller, owner, zone, all existing stat bonuses (permanent and temporary, with original expiration), marked damage, spent shield amount, depletion, deployment history, combat assignment and legal attachments. Replace printed characteristics and intrinsic abilities; recalculate external continuous effects without double-counting and recheck lethal state. Combat continues using transformed characteristics. All independently granted keywords persist through transformation with their original durations; intrinsic printed keywords are replaced. Transformation progress survives controller changes and all zone changes, but qualifying events count only as specified by the condition. The transformed form persists in all zones; copies use the transformed form. Transformed forms retain the original printed essence cost and knowledge requirements. See [Transform implementation guide](Implementation/Omen_Transform_Implementation.md) for precise conditions and tests. Intended design, not verified runtime behavior.

Use a presence-based structured keyword, `"Transform": 1`, and retain the `Transform:` condition in text. The transformed-form reference is required in `transformInto`; destination records use `generatedOnly: true`. The intended keyword catalog now has 20 keywords (five numbered and fifteen presence-based).

### Structured keyword deduplication (mandatory)

If a card's ability is already represented in its structured `keywords` field, **do not repeat that keyword in its `text` field**, **except for the required `Harvest:` and `Transform:` prefixes**. The `keywords` field is the authoritative representation of printed keywords and their values or parameters; `text` contains only additional abilities not already encoded there.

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

- Store printed keyword values and parameters in `keywords`; keep legacy `Graft:` and `Harvest:` in `text` for server compatibility, and `Transform:` for its card-specific condition.
- A keyword **granted conditionally or temporarily by an ability** may still be mentioned in `text` (for example, `Give target allied unit Blitz until end of turn.`), because that effect is not a printed keyword on the source card.
- A card with only structured keywords may legitimately have an empty `text` field.
- Avoid removing keyword mentions from triggered or activated effects merely because the same keyword also appears in `keywords`; distinguish an actual grant from redundant printed-keyword text.

## 8. Tomes, studying, and Blue identity

Tomes use `Study: Gain {B}{B}` or mixed symbols such as `Study: Gain {B}{G}`. This is not the same as a card directly generating knowledge. Blue (Parallax) is intended to **acquire more knowledge and scale with accumulated knowledge**, not merely receive extra study actions.

```text
Gain {B}.
When this unit enters play, gain 1 Blue knowledge.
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

## 10. Known ambiguities to verify with the engine

1. `Protective Field` has identical base and upgraded Shield amounts.
2. `Combat Retrofit` and `Strengthen` omit explicit durations.
3. `Reassembler` permits purging multiple units with no explicit maximum or buff duration.
4. `Blood Communion` has ambiguous grammar and scope.
5. `Additional Cost -` and `Additional Cost —` both appear.
6. `{Y}{Y}{Y} - {2}:` mixes knowledge threshold and essence activation syntax.
7. Some keywords are in text but not the structured `keywords` field.
8. `Marked for Death` and `Mortuary Reanimator` have spelling inconsistencies.
9. `life` and `health`, and `ally` and `friendly`, need engine-grounded terminology.
10. Copies, discard pile movement, created-unit destinations, and token death triggers must follow the engine.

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
- Turn start: refresh essence, repay Debt, draw (no automatic draw on first turn), then other start-of-turn abilities. Failure to repay ends the game before draw. Rite of Revelation uses the created unit's printed cost.

### Tomes and Assets
- Assets may activate immediately if otherwise eligible; activated Asset abilities are slow unless explicitly fast. Bone Altar sacrifices as an activation cost.
- Study: consume allowance and purge Tome, grant essence and knowledge, create card, finish study event. Generated-only infrastructure Assets are excluded from random generation; explicit creation is allowed.


## Activated ability cost ordering (mandatory)

When an activated ability has both an essence cost and a use cost, always place the essence cost before `{Use}`.

- Correct: `{1}, {Use}: [Ability]`
- Incorrect: `{Use}, {1}: [Ability]`

This is a text templating rule and does not change activation payment semantics.
