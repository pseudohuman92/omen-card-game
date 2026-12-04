# Omen — Action and Fast supertype migration

> **Current implementation baseline:** 257 card records, 26 Transform pairs. Earlier expansion counts in this guide describe historical patch sizes, not current catalogue acceptance targets. Use the current [card database](../omen_cards.json) for complete metadata and exact card text, and the [rules reference](../OMEN_Rules_Reference.md) for current mechanics. Later approved changes take precedence over historical patch descriptions. Do not restore superseded effects or frequency caps. Turn start: evaluate Aegis Asset Transform, refresh essence and permanent Shield, repay Debt, draw, then resolve other start-of-turn abilities. No runtime changes authorized by this documentation audit.


## Scope and intended rules
Rename Spell to Action. Remove Cantrip and Ritual subtypes. Fast is a supertype independent of card type. An Action is slow unless Fast; Fast Action retains former Cantrip timing and does not inherently draw. Fast Unit retains fast timing but normal deployment restrictions; Blitz is independent. Assets and Tomes retain existing behavior unless explicitly Fast and supported by their capabilities. No balance changes.

## Design data
The database now has a supertypes array on every record. Former Cantrips are Fast Actions, former Rituals are Actions, and Shock Raiders has Fast in supertypes instead of its standalone text declaration. All IDs, costs, knowledge, stats, other subtypes, keywords and effects are preserved. Baseline: 181 cards, 70 Actions, 31 Fast Actions, 39 ordinary Actions, one Fast Unit. Render Fast before Action or Unit. Example: `{"types":["Action"],"supertypes":["Fast"],"subtypes":[]}`.

## Coding agent implementation
1. Inspect Card.java (CardType, CardSubtype, constructors, queries and serialization), Playable.java (setFast/setSlow and eligibility), ClientActions.java, card type classes, concrete cards, protocol schemas, client rendering, filters, deck import/export, persistence and tests. Search source references to Spell, Cantrip, Ritual, Fast and speed helpers. Do not blindly rename generic spell-damage terminology or unrelated identifiers.
2. Introduce CardSupertype enum with Fast and a structured collection and query API. Make speed checks use the supertype as the single authoritative source; migrate setFast/setSlow callers or adapt them to update that collection. Preserve timing and initiative including fast units. Avoid independent flags drifting out of sync. Fast is not Blitz.
3. Rename CardType.Spell to Action and remove CardSubtype.Cantrip/Ritual. Migrate constructors and predicates, preserving stack resolution, discard destination, targeting, costs, additional costs, free plays and cancellation. No automatic draw. Preserve internal class names if needed for compatibility; otherwise update references atomically.
4. Migrate serialization and protocol consumers. Use a fresh wire tag for supertype if needed; do not reuse retired tags or enum numbers. Legacy import mapping: Spell/Cantrip -> Fast Action; Spell/Ritual -> Action. Preserve stable IDs and old saved decks. Decide older-client compatibility explicitly. Ensure generated protocol code and clients agree.
5. Render Fast Action, Action, Fast Unit — species job, etc. Do not repeat Fast in rules text. Update filters/tooltips and preserve ordinary subtypes and keywords. Migrate effects referring to old types without changing intent.
6. Current design rules and templating are updated. Historical guides may retain old terminology only with explicit migration notes. No implementation code changes are authorized by this design commit.

## Acceptance tests
- All 181 records preserved; 70 Actions, 31 Fast Actions, 39 slow Actions, one Fast Unit; no Spell type or Cantrip/Ritual subtype; valid supertypes arrays.
- Former Cantrip legal in same response windows; former Ritual rejected in those windows; both obey initiative, targets, essence and knowledge. Fast does not grant draw or Blitz.
- Shock Raiders retains Fast and Blitz; Fast alone does not bypass deployment. Units/assets remain persistent; Actions resolve to discard. Test cancel, copy, free play, additional costs and Debt/Forecast/Insight interactions.
- Legacy deck imports and serialization round trips preserve identity and speed; client display and filters agree with legality. Run regression tests after separate implementation authorization.


## Approved text normalization overrides

See [normalization implementation](Omen_Text_Normalization_Implementation.md). Latest text supersedes earlier conflicting specifications.

### Shock Raiders

```text
Whenever this unit deals attack damage to a player, draw a card.
Transform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.
```
