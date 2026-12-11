# Goal: OMEN-COLOR-PIE-001 — Define Faction Mechanical Color Pies (Strengths, Weaknesses & Prohibitions)

- **Goal ID:** `OMEN-COLOR-PIE-001`
- **Status:** `Complete` (Wave 5A; merged `7642542`; Ash Trample / Aegis Vigilance+Cancel bans removed `6f8c548`; all 7 Section 6 Option A rulings approved by user 2026-12-10)
- **Priority:** `P1`
- **Branch:** `work/omen-color-pie-001`
- **Dependencies:** `OMEN-BALANCE-001` (done, `4d04dbd`), `OMEN-MECHANICS-001` (done, `14d6a5b`), `OMEN-LORE-002` (done, `9a33f24`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/OMEN_Color_Pie.md`
  - `Guides/design_ideas.md`
  - `goals/OMEN-COLOR-PIE-001.md`
- **Parallelism:** 100% disjoint from `Server/`, `Client/`, `Website/`, `Card Art/`, `.github/`, and `Guides/omen_cards.json`. Runs cleanly in Wave 5A before Wave 5B's `OMEN-BALANCE-002` so all balance/gap-fill cards obey explicit faction boundaries.

## Scope & Standing Invariants

Define an authoritative **OMEN Mechanical Color Pie** in `Guides/OMEN_Color_Pie.md` (and cross-link from `Guides/design_ideas.md`) that carves unmistakably distinct mechanical identities for all five factions (**Parallax / Blue**, **Strain / Green**, **Covenant / Purple**, **Ash / Red**, **Aegis / Yellow**) plus colorless and dual-color rules:
1. **Explicit Strengths, Weaknesses & Hard Prohibitions per Faction:** For every faction, define:
   - **Core Philosophy & Win Vectors** (how the faction wins and generates advantage)
   - **Primary / Secondary / Tertiary** mechanical access across a comprehensive capability matrix (card draw/selection, unit removal, asset removal, board wipes, burn/direct damage, hand disruption, stack interaction/Cancel, ramp/Essence acceleration, Debt, Shield/healing/Drain, buffs/counters, tokens/sacrifice/graveyard recursion, keywords & combat tricks, Transform)
   - **Explicit Weaknesses & Hard Prohibitions ("Cannot Do")** — including existing approved invariants (no Red Trample including hybrids; no Yellow Vigilance or Cancel including hybrids) plus crisp new boundaries (e.g., which factions can/cannot destroy Assets, deal unconditional hard removal, heal/gain Shield, draw raw cards without cost, or interact on the stack)
2. **Dual-Color & Hybrid Blending Rules:** Define when a two-color card can combine two factions' strengths vs. when a hard prohibition still applies (e.g., hybrid vs. gold multicolor rules) and how colorless cards must stay strictly weaker/narrower than colored specialists (preventing color-pie breaks like 0-cost colorless Shield-stripping `Prick`).
3. **Current Card-Pool Audit:** Cross-check the existing 257 cards in `Guides/omen_cards.json` (using `CARD_POOL_ANALYSIS.md` + Python script) against the proposed color pie, flagging every existing bend or break for user review before `OMEN-BALANCE-002` edits any cards.

## Acceptance Criteria

- [x] Deliver `Guides/OMEN_Color_Pie.md` with per-faction Strengths, Weaknesses, Hard Prohibitions ("Cannot Do"), a complete 5-faction + Colorless Primary/Secondary/Tertiary/Forbidden capability matrix, and dual-color/hybrid pie rules.
- [x] Audit all 257 existing cards in `Guides/omen_cards.json` against the proposed pie and include a clear table of current bends/breaks (without mutating `omen_cards.json`).
- [x] Cross-link `Guides/OMEN_Color_Pie.md` from `Guides/design_ideas.md`, surface any controversial pie boundary choices for user sign-off, and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Local Verification & Deliverables (2026-12-11)

- **Deliverables:** `Guides/OMEN_Color_Pie.md` (new), `Guides/design_ideas.md` (cross-link), `goals/OMEN-COLOR-PIE-001.md` (status). Zero mutations to `Guides/omen_cards.json`, `Server/`, `Client/`, `Lore/`, `Website/`, `Card Art/`, or `GOALS.md`.
- **Card-Pool Audit:** Read-only script (`/tmp/omen-pie-audit.py`) scanned all 257 cards (0 standing-invariant violations; 2 Breaks: `base.Prick`, `base.RealityRejection`; 5 Major Bends: `base.SpoilsofWar`, `base.CombatSupplies`, `base.BlitzRobbers`/`NotoriousRaiders`, `base.EmergencyResupply`, `base.OrbitalStrike`; 4 Bends: `base.SingularityProtocol`, `base.SingularityManifestation`, `base.OptimalPrimo`, Yellow repeatable draw creep; 3 Mild Bends: `base.NaturalSelection`, `base.ZombieAmalgam`, `base.ShieldBarrage`).
- **Escalated Pie Boundary Decisions (Section 6 of `Guides/OMEN_Color_Pie.md`):** (1) Permanent Asset destruction ownership (rec: Red Primary + Green Secondary); (2) Stack `Cancel` ownership (rec: Blue Primary narrow only); (3) Opponent hand disruption (rec: Purple Primary discard + Blue Secondary reveal/cost-tax); (4) Red & Yellow card-draw tightening; (5) Blue `RealityRejection` `6{B}` Purge & `SingularityProtocol` ping; (6) Colorless `base.Prick` guardrail; (7) Opponent graveyard `Purge` ownership (rec: Purple Primary + Yellow Secondary + Green Tertiary).
- **Verification:** `python3 -B -W error -m unittest discover -s Scripts -v` → **77 / 77 OK** (`0` failures, `0` errors).
