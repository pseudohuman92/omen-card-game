# Goal: OMEN-MECHANICS-001 — Design 5 New Candidate Mechanics per Faction

- **Goal ID:** `OMEN-MECHANICS-001`
- **Status:** `Ready for Merge` (design-only complete 2026-12-11; awaiting coordinator merge & user mechanic selection)
- **Priority:** `P2`
- **Branch:** `work/omen-mechanics-001`
- **Dependencies:** `OMEN-BALANCE-001`, `OMEN-LORE-001` (informs mechanical gaps & thematic identity)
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

- [x] Audit existing faction mechanics, keywords, and color-pie boundaries across `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md`, `Guides/OMEN_Rules_Reference.md`, and `Guides/omen_cards.json` so every candidate fills a genuine gap rather than duplicating an existing mechanic.
- [x] Design **5 distinct candidate mechanics per faction (25 total)** — for each candidate specify: name, keyword/ability-word/trigger form, exact rules template (following `Guides/OMEN_Card_Text_Conventions.md`), flavor rationale, 2–3 illustrative example cards, cross-faction/hybrid synergy hooks, rules/engine complexity estimate, and primary balance/play-pattern risks.
- [x] Evaluate each faction's 5 candidates side-by-side (design space, draft vs. constructed appeal, board complexity, uniqueness) and recommend top 1–2 picks per faction for user selection.
- [x] Deliver `Guides/docs/FACTION_CANDIDATE_MECHANICS.md` and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Deliverables & Local Verification (2026-12-11)

- **Deliverable:** `Guides/docs/FACTION_CANDIDATE_MECHANICS.md` (25 candidates across all 5 factions, 75 illustrative example cards, 5 side-by-side comparison matrices, top-2 picks per faction).
- **Recommended Top-2 Picks per Faction:**
  - **Parallax (Blue):** `Extrapolate` (B1), `Displace N` (B2)
  - **Primordial Strain (Green):** `Shelter N` (G1), `Molt N` (G2)
  - **Hollow Covenant (Purple):** `Underwrite N` (P1), `Lien N` (P2)
  - **Ash Front (Red):** `Shrapnel N` (R1), `Sabotage` (R2)
  - **Aegis Directorate (Yellow):** `Overwatch N` (Y1), `Lockdown N` (Y2)
- **Verification:** `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 tests PASS** (0 failures, 0 warnings).
- **User Approved Selections (2026-12-10):**
  - **Parallax (Blue) — 2/2 Approved (Complete):** `Extrapolate` (B1), `Displace N` (B2).
  - **Primordial Strain (Green) — 0/2 Approved:** 2 open slots → delegated to `OMEN-MECHANICS-002`.
  - **Hollow Covenant (Purple) — 1/2 Approved:** `Lien N` (P2) approved; 1 open slot → delegated to `OMEN-MECHANICS-002`.
  - **Ash Front (Red) — 1/2 Approved:** `Shrapnel N` (R1) approved; 1 open slot → delegated to `OMEN-MECHANICS-002`.
  - **Aegis Directorate (Yellow) — 1/2 Approved:** `Lockdown N` (Y2) approved; 1 open slot → delegated to `OMEN-MECHANICS-002`.
