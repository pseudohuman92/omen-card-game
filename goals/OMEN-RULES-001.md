# Goal: OMEN-RULES-001 — Comprehensive OMEN Rulebook

- **Goal ID:** `OMEN-RULES-001`
- **Status:** `Planned` (documentation-only; registered by user 2026-12-10; awaiting authorization to begin)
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

- [ ] Audit `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/omen_cards.json`, and approved rulings in `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md` (via `omen-scout` + `query_specs.py`) to list all rules sections, keywords, edge cases, and any conflicts/gaps.
- [ ] Escalate any unresolved material rules ambiguities or contradictions for explicit user ruling before finalizing dependent sections.
- [ ] Draft the numbered, cross-referenced `Guides/OMEN_Comprehensive_Rulebook.md` covering: (1) Game Concepts & Golden Rules, (2) Card Parts, Types, Supertypes & Notation, (3) Zones, Identity & Incarnations, (4) Turn Structure & Start/End Checkpoints, (5) Essence, Persistent Knowledge & Debt, (6) Casting/Playing, Costs, Targeting, Priority & Stack, (7) Combat, Damage, Shields, Healing, Sacrifice & Lethal/Death, (8) All 23 Approved Keywords & Faction Mechanics, (9) Transform & Generated-Only Cards, (10) Replacement/Prevention Effects & Optional Choices, (11) Triggered Abilities, Simultaneous Events & Ordering, (12) Winning, Losing & Alternate-Victory Settlement, (13) Constructed & Draft Rules, and (14) Complete Glossary.
- [ ] Validate every referenced card example, keyword, and numeric notation against `Guides/omen_cards.json` via deterministic Python script and confirm zero stale/retired references (`Research`/`Graft`, outdated draw tiebreakers, etc.).
