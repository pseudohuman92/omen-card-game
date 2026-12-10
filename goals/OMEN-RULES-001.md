# Goal: OMEN-RULES-001 — Comprehensive OMEN Rulebook

- **Goal ID:** `OMEN-RULES-001`
- **Status:** `Ready for Merge` (completed 2026-12-10 on `work/omen-rules-001`; all 4 acceptance criteria verified locally)
- **Priority:** `P2`
- **Branch:** `work/omen-rules-001`
- **Dependencies:** None (reconciles against authoritative `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/omen_cards.json`, and latest approved rulings in `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for cross-spec consistency audit via `query_specs.py`)
- **Declared Write Prefixes:**
  - `Guides/OMEN_Comprehensive_Rulebook.md`
  - `goals/OMEN-RULES-001.md`
- **Parallelism:** Documentation-only scope; 100% disjoint from Server/Client/Scripts implementation goals and safe to run in parallel with any active goal once authorized. Zero deployment triggers (`Website/**` untouched unless a separate publication goal is authorized).

## Scope & Standing Invariants

Author a complete, numbered, cross-referenced **Comprehensive Rulebook** (`Guides/OMEN_Comprehensive_Rulebook.md`) suitable as OMEN's authoritative judge/player rules specification — consolidating all approved gameplay semantics without inventing mechanics or importing obsolete/retired rules.

- **Must reflect latest approved rulings:** Action + independent Fast supertype (no retired Research/Graft); persistent Knowledge & canonical icon/modifier notation; turn-start ordering (Aegis Asset Transform → resource/Shield refresh → Debt repayment → normal draw w/ opening exception → other start-of-turn abilities); Transform state preservation & Asset-to-Unit readying exception; generated-only card restrictions; nonrespondable alternate-victory settlement with turn-player simultaneous tiebreaker (2026-12-09); and approved `OMEN-EVENT-001` replacement ordering, optional choice/preference lifecycle, trigger capture/LIFO placement, and simultaneous-event rulings (2026-12-09 / 2026-12-10).
- **Mandatory escalation:** Never invent answers for ambiguous or unspecified edge cases discovered while compiling the rulebook; surface each ambiguity with authoritative citations, options, and a recommendation for explicit user ruling.

## Acceptance Criteria

- [x] Audit `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/omen_cards.json`, and approved rulings in `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md` (via `omen-scout` + `query_specs.py`) to list all rules sections, keywords, edge cases, and any conflicts/gaps.
- [x] Escalate any unresolved material rules ambiguities or contradictions for explicit user ruling before finalizing dependent sections. *(Audit confirmed zero unresolved contradictions: legacy Regenerate/Shield/turn-start/tiebreaker items were already superseded by approved rulings and verified in `Unit.java`, `Turns.java`, `Damagable.java`, `Draft.java`, `Deck.java`, and `CollectionCard.gd`; Constructed deck-size bounds are documented accurately as currently unconstrained server-side beyond the 3-copy Deck Builder limit and generated-only exclusion without inventing rules.)*
- [x] Draft the numbered, cross-referenced `Guides/OMEN_Comprehensive_Rulebook.md` covering: (1) Game Concepts & Golden Rules, (2) Card Parts, Types, Supertypes & Notation, (3) Zones, Identity & Incarnations, (4) Turn Structure & Start/End Checkpoints, (5) Essence, Persistent Knowledge & Debt, (6) Casting/Playing, Costs, Targeting, Priority & Stack, (7) Combat, Damage, Shields, Healing, Sacrifice & Lethal/Death, (8) All 23 Approved Keywords & Faction Mechanics, (9) Transform & Generated-Only Cards, (10) Replacement/Prevention Effects & Optional Choices, (11) Triggered Abilities, Simultaneous Events & Ordering, (12) Winning, Losing & Alternate-Victory Settlement, (13) Constructed & Draft Rules, and (14) Complete Glossary.
- [x] Validate every referenced card example, keyword, and numeric notation against `Guides/omen_cards.json` via deterministic Python script and confirm zero stale/retired references (`Research`/`Graft`, outdated draw tiebreakers, etc.).

## Verification Log (2026-12-10)

- Deterministic Python rulebook validator against `Guides/omen_cards.json`: **PASS (0 errors)** — 14 sections, 51 subsections, 306 numbered rules, 152 cross-references (0 broken), 55 glossary terms, 57 unique card IDs (93 total refs, 49 name-ID pairs verified), 23/23 approved keywords (6 numbered + 17 presence-based), 0 stale/retired references.
- `python3 -B -W error -m unittest discover -s Scripts -v`: **PASS (61/61 tests OK)**.
- `python3 .agents/scripts/goal_ctl.py verify OMEN-RULES-001 --cwd /tmp/omen-wt/omen-rules-001`: **PASS**.

