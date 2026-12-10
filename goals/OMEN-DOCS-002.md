# Goal: OMEN-DOCS-002 — Full Codebase Audit & Implementation Guide Rewrite

- **Goal ID:** `OMEN-DOCS-002`
- **Status:** `Verified Locally` (docs-only: full codebase audit & Implementation Guide rewrite completed 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-docs-002`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for wide codebase scans)
- **Declared Write Prefixes:**
  - `Guides/Implementation/OMEN_Implementation_Guide.md`
  - `goals/OMEN-DOCS-002.md`
- **Conflicts With (Serialize):** `OMEN-DOCS-001` (shared `Guides/` docs write scope); fully disjoint from `Server/`, `Client/`, and `Scripts/` implementation goals.

## Scope & Standing Invariants

Perform a comprehensive read-only audit of the actual OMEN codebase (`Server/`, `Client/`, `Server/src/main/proto/`, `Scripts/`, `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`) and rewrite `Guides/Implementation/OMEN_Implementation_Guide.md` from the ground up so it accurately documents the current architecture, engine invariants, protocol contract, card authoring patterns, client pipeline, testing/verification harness, and open vs. settled implementation decisions — removing stale historical patches, retired mechanics (`Research`/`Graft`), and contradicted guidance.

- **Non-negotiable invariants:**
  - Never treat unverified source code quirks as approved gameplay rulings; distinguish **implemented behavior** vs. **authoritative spec** (`Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`) and escalate any genuine discrepancies.
  - Keep `Guides/Implementation/OMEN_Implementation_Guide.md` cleanly structured with explicit section headings compatible with `.agents/skills/omen-spec-lookup/scripts/query_specs.py`.
  - Docs-only goal: do not modify production `Server/`, `Client/`, or deployment-triggering paths (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`).

## Acceptance Criteria

- [x] Audit every major subsystem (`Server/` rules engine, match executor, event pipeline, card base classes & sets; `Server/src/main/proto/` schemas; `Client/` scenes, state/network layer, UI/controls, audio; `Scripts/` verification & asset tooling) and inventory all stale, missing, or contradicted sections in the current `Guides/Implementation/OMEN_Implementation_Guide.md`.
- [x] Cross-check all card mechanics, keywords, turn-start ordering, Transform/Mobilize/Debt/Forecast/Insight/Command/Shield/Retaliate/alternate-victory semantics against `Guides/omen_cards.json` and `Guides/OMEN_Rules_Reference.md`.
- [x] Rewrite `Guides/Implementation/OMEN_Implementation_Guide.md` as a clear, concise, authoritative, current-state implementation guide with accurate file/class references, architecture overviews, invariants, card-authoring recipes, protocol/client contracts, and local verification workflows.
- [x] Verify `query_specs.py` TOC/section lookup on the rewritten guide and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Audit Summary & Local Verification (2026-12-10)

- **Legacy guide replaced:** Reduced `Guides/Implementation/OMEN_Implementation_Guide.md` from 6,261 lines (282 KB; 22 `Research`, 15 `Graft`, 37 `override`, 48 `supersede` occurrences) to a clean 8-section current-state reference (293 lines) with zero retired mechanic mentions.
- **Catalogue parity verified:** 257 `base.*` records in `Guides/omen_cards.json` (101 Unit, 70 Action, 50 Asset, 36 Tome; 34 Fast; 26 Transform pairs; 31 `generatedOnly`; 20 active structured keywords) match 1:1 with 257 classes in `Server/src/main/java/com/visitor/sets/base/`.
- **Implemented-vs-spec gaps documented (§8.2, no invented rulings):**
  1. `CitadelConstructionSite` currently triggers on `EventType.Turn_Start` (after refresh/Debt/draw in `Turns.newTurn()`), whereas `OMEN_Rules_Reference.md` requires pre-refresh evaluation.
  2. `Card.Keyword` does not yet declare `Retaliate` (implemented via `Blocker_Combat_Survived` + card text on `SecurityOfficer`/`AegisMarshal`).
  3. Legacy enum/class names (`CardType.Spell`/`Cantrip`/`Ritual` for `Action`/`Fast`; deprecated enum constants in `Card.Keyword`) remain in `Server/`.
  4. Direct mutable damage paths (`Damagable.receiveDamage`, `Combat.dealDamage`) remain to be fully migrated under the 2026-12-09 nested-damage transaction ruling.
- **Local Verification:**
  - `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py toc impl` — PASS (all 8 top-level sections + subsections indexed cleanly)
  - `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py section impl "Approved EVENT-001|Current Code vs"` — PASS (bounded sections extracted)
  - `grep -inE "\b(research|graft)\b" Guides/Implementation/OMEN_Implementation_Guide.md` — PASS (0 matches)
  - `python3 -B -W error -m unittest discover -s Scripts -v` — PASS (61/61 tests OK)
  - `python3 .agents/scripts/goal_ctl.py verify OMEN-DOCS-002 --cwd /tmp/omen-wt/omen-docs-002` — PASS

