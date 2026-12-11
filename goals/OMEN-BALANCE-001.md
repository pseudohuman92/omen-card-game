# Goal: OMEN-BALANCE-001 — Card Pool Mechanics, Cohesion & Balance Analysis

- **Goal ID:** `OMEN-BALANCE-001`
- **Status:** `Completed` (analysis-only deliverable ready for merge & user review; 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-balance-001`
- **Dependencies:** None (`Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md` authoritative)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Opus 5.5 -> Sonnet 5.5` (with Python analytics + `omen-scout` `model: flash` for card pool metrics)
- **Declared Write Prefixes:**
  - `Guides/docs/CARD_POOL_ANALYSIS.md`
  - `goals/OMEN-BALANCE-001.md`
- **Parallelism:** Analysis-only documentation scope; 100% disjoint from `Server/`, `Client/`, `Website/`, `Card Art/`, `.github/`, and `Guides/omen_cards.json`. Safe to run in parallel with any implementation wave.

## Scope & Boundaries

Conduct a comprehensive, data-driven analysis of the entire OMEN card pool (`Guides/omen_cards.json`, 257 cards) from three perspectives:
1. **Mechanics:** Card types (Units, Assets, Actions, Fast Actions, Tomes, Tokens/Generated-Only), keyword distribution, timing/priority interactions, Transform chains, Knowledge curves, Debt/Shield/Purge/Drain/Retaliate/alternate-victory subsystems, mechanical orphans, and complexity budget.
2. **Cohesion:** Alignment of all 5 factions (Parallax/Blue, Strain/Green, Covenant/Purple, Ash/Red, Aegis/Yellow) and 10 dual-color pairs against `Guides/design_ideas.md` and `Guides/multicolor_design_ideas.md`, color-pie invariants (no Red Trample, no Yellow Vigilance/Cancel), enabler-vs-payoff ratios, and Constructed (≥45-card, 3-copy) vs. Draft (30–40 card) archetype support.
3. **Balance:** Essence cost & Knowledge requirement curves, stat-to-cost baselines (Attack/Health/Shield/keywords), removal/interaction density, combo/snowball/alternate-victory risk outliers, and strictly dominated or redundant designs.

- **Analysis-only authorization boundary:** Delivers a structured report and prioritized recommendation table in `Guides/docs/CARD_POOL_ANALYSIS.md`. Does **not** mutate `Guides/omen_cards.json`, `Server/`, or `Client/` without explicit user approval.

## Acceptance Criteria

- [x] Compute objective card-pool distribution metrics directly from `Guides/omen_cards.json` (counts by faction/hybrid/colorless, type/subtype, Essence cost curve, Knowledge depth, keyword frequency, stat baselines, generated-only/Transform chains).
- [x] Audit mechanical integrity & rules cohesion: flag single-card/dead-end mechanics, under-supported keywords, color-pie/wording anomalies, and high-complexity or interaction-risk cards.
- [x] Evaluate faction & dual-faction archetype cohesion against `Guides/design_ideas.md` and `Guides/multicolor_design_ideas.md` (enabler/payoff ratios, identity clarity, mono-faction and pair gaps in both Constructed and Draft).
- [x] Identify concrete balance outliers (over-rate/under-rate stat curves, oppressive removal/lock/alternate-win patterns, strictly dominated cards, curve bottlenecks) with card-by-card evidence.
- [x] Deliver `Guides/docs/CARD_POOL_ANALYSIS.md` with prioritized, actionable balance/cohesion proposals for explicit user review before any card-data changes, and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Verification Record (2026-12-11)

- **Analytics:** Executed read-only Python analytics over `Guides/omen_cards.json` (257 cards: 226 main-deckable, 31 generated-only) — 0 color-pie violations (Red Trample: 0, Yellow Vigilance: 0, Yellow Cancel: 0, Research/Graft: 0), 26/26 valid Transform chains, 36/36 symmetric Tomes.
- **Test Command:** `python3 -B -W error -m unittest discover -s Scripts -v` → **59/59 passed** (`Ran 59 tests in 4.328s — OK`).
- **Deliverable:** `Guides/docs/CARD_POOL_ANALYSIS.md` (analysis-only; zero card-data, server, client, or website mutations).
