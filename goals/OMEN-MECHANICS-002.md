# Goal: OMEN-MECHANICS-002 — Design Round-2 Candidate Mechanics for Unapproved Faction Slots

- **Goal ID:** `OMEN-MECHANICS-002`
- **Status:** `Complete` (Wave 5B; merged `adbe121`; all 5 recommended Round-2 mechanics approved by user 2026-12-10: `Overgrow`, `Gorge N`, `Bloodpact N`, `Surge {N}`, `Escort N` — completing 10/10 faction mechanic slots)
- **Priority:** `P2`
- **Branch:** `work/omen-mechanics-002`
- **Dependencies:** `OMEN-MECHANICS-001` (done, `14d6a5b`), `OMEN-COLOR-PIE-001` (authoritative faction strengths, weaknesses & prohibitions)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/FACTION_CANDIDATE_MECHANICS_ROUND2.md`
  - `goals/OMEN-MECHANICS-002.md`
- **Parallelism:** Design-only documentation scope; 100% disjoint from `Server/`, `Client/`, `Website/`, `Card Art/`, `.github/`, and `Guides/omen_cards.json`. Safe to run in parallel with Wave 5B card-data or proto goals.

## Scope & Boundaries

Following user selections from `OMEN-MECHANICS-001` (`Extrapolate`, `Displace N`, `Lien N`, `Shrapnel N`, `Lockdown N`), **Parallax (Blue)** is complete (2/2), leaving **5 unapproved faction mechanic slots** across 4 factions:
1. **Primordial Strain (Green) — 2 open slots** (0/2 approved in Round 1; design **5 fresh candidates** distinct from `Shelter`/`Molt`/Round-1 G1–G5).
2. **Hollow Covenant (Purple) — 1 open slot** (`Lien N` approved; design **4–5 fresh candidates** complementing `Lien N` and distinct from Round-1 P1/P3–P5).
3. **Ash Front (Red) — 1 open slot** (`Shrapnel N` approved; design **4–5 fresh candidates** complementing `Shrapnel N` and distinct from Round-1 R2–R5).
4. **Aegis Directorate (Yellow) — 1 open slot** (`Lockdown N` approved; design **4–5 fresh candidates** complementing `Lockdown N` and distinct from Round-1 Y1/Y3–Y5).

- **Standing invariants:** Strictly obey `Guides/OMEN_Color_Pie.md` (Strengths, Weaknesses & Hard Prohibitions), **Dark Low Fantasy** + supernatural/occult/fantasy/sci-fi canon, Aegis as a security/containment organization, Action + independent Fast supertype (no retired Research/Graft), persistent Knowledge, no Red Trample, no Yellow Vigilance/Cancel, and `Guides/OMEN_Card_Text_Conventions.md`.
- **Design-only authorization boundary:** Delivers `Guides/docs/FACTION_CANDIDATE_MECHANICS_ROUND2.md` for user selection; does **not** mutate `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, or `Client/`.

## Acceptance Criteria

- [x] Review Round-1 rejected candidates in `Guides/docs/FACTION_CANDIDATE_MECHANICS.md` and `Guides/OMEN_Color_Pie.md` so every Round-2 candidate explores genuinely fresh, color-pie-pure design space that pairs cleanly with the 5 already-approved mechanics (`Extrapolate`, `Displace N`, `Lien N`, `Shrapnel N`, `Lockdown N`).
- [x] Design **17–20 fresh Round-2 candidates** (5 for Strain/Green, 4–5 each for Covenant/Purple, Ash/Red, and Aegis/Yellow) with exact rules templates, Dark Low Fantasy flavor rationale, 2–3 illustrative example cards each, hybrid synergy hooks, engine complexity against `TypedObserver`/`LiveEventCoordinator`, and balance guardrails. *(Delivered **20 fresh candidates** — 5 per open faction: `G6`–`G10`, `P6`–`P10`, `R6`–`R10`, `Y6`–`Y10` — with 3 illustrative cards each.)*
- [x] Include per-faction comparison matrices recommending top picks for each open slot (2 for Green, 1 each for Purple/Red/Yellow) and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Deliverable & Local Verification (2026-12-11)

- **Deliverable:** `Guides/docs/FACTION_CANDIDATE_MECHANICS_ROUND2.md` (zero mutations to `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Color_Pie.md`, `Lore/`, `Server/`, `Client/`, or `GOALS.md`).
- **Top Recommended Picks (for User Selection):**
  - **Primordial Strain (Green — 2 slots):** `G6. Overgrow` + `G8. Gorge N` *(Runner-up: `G10. Symbiosis N`)*
  - **Hollow Covenant (Purple — 1 slot, w/ `Lien N`):** `P6. Bloodpact N` *(Runner-ups: `P8. Revenant {N}`, `P9. Condemn N`)*
  - **Ash Front (Red — 1 slot, w/ `Shrapnel N`):** `R9. Surge {N}` *(Runner-up: `R7. Raze N`)*
  - **Aegis Directorate (Yellow — 1 slot, w/ `Lockdown N`):** `Y8. Escort N` *(Runner-ups: `Y9. Countermeasure`, `Y6. Quarantine N`)*
- **Local Verification:** `python3 -B -W error -m unittest discover -s Scripts -v` → **77 / 77 passed (OK, 4.748s)**.
