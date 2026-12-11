# Goal: OMEN-MECHANICS-001 — Design 5 New Candidate Mechanics per Faction

- **Goal ID:** `OMEN-MECHANICS-001`
- **Status:** `Planned` (design-only; registered by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-mechanics-001`
- **Dependencies:** None (`Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md`, `Guides/OMEN_Rules_Reference.md`, `Guides/omen_cards.json` authoritative; pairs well with `OMEN-BALANCE-001`)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Opus 5.5 -> Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/FACTION_CANDIDATE_MECHANICS.md`
  - `goals/OMEN-MECHANICS-001.md`
- **Parallelism:** Design-only documentation scope; 100% disjoint from `Server/`, `Client/`, `Website/`, `Card Art/`, `.github/`, and `Guides/omen_cards.json`. Safe to run in parallel with any implementation wave.

## Scope & Boundaries

Design **25 new candidate mechanics (5 per faction)** across all five OMEN factions — **Parallax (Blue)**, **Strain (Green)**, **Covenant (Purple)**, **Ash (Red)**, and **Aegis (Yellow)** — aligned with each faction's mechanical identity, color-pie boundaries, and contemporary dark-realism theme.

- **Design-only authorization boundary:** Delivers a structured design catalogue in `Guides/docs/FACTION_CANDIDATE_MECHANICS.md` for user review and selection. Does **not** mutate `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, or `Client/` without explicit user approval.
- **Standing invariants:** Respect Action + independent Fast supertype (no retired Research/Graft), persistent Knowledge, no Red Trample, no Yellow Vigilance/Cancel, OMEN turn/stack/priority timing, and contemporary dark-realism flavor.

## Acceptance Criteria

- [ ] Audit existing faction mechanics, keywords, and color-pie boundaries across `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md`, `Guides/OMEN_Rules_Reference.md`, and `Guides/omen_cards.json` so every candidate fills a genuine gap rather than duplicating an existing mechanic.
- [ ] Design **5 distinct candidate mechanics per faction (25 total)** — for each candidate specify: name, keyword/ability-word/trigger form, exact rules template (following `Guides/OMEN_Card_Text_Conventions.md`), flavor rationale, 2–3 illustrative example cards, cross-faction/hybrid synergy hooks, rules/engine complexity estimate, and primary balance/play-pattern risks.
- [ ] Evaluate each faction's 5 candidates side-by-side (design space, draft vs. constructed appeal, board complexity, uniqueness) and recommend top 1–2 picks per faction for user selection.
- [ ] Deliver `Guides/docs/FACTION_CANDIDATE_MECHANICS.md` and pass `python3 -B -W error -m unittest discover -s Scripts -v`.
