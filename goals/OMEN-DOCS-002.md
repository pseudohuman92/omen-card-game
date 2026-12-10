# Goal: OMEN-DOCS-002 — Full Codebase Audit & Implementation Guide Rewrite

- **Goal ID:** `OMEN-DOCS-002`
- **Status:** `Planned` (docs-only: full codebase audit & Implementation Guide rewrite; registered by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-docs-002`
- **Dependencies:** None (ideally run after major active engine/card batches like `OMEN-CARDS-001` / `OMEN-EVENT-001` settle so the rewritten guide reflects current code)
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

- [ ] Audit every major subsystem (`Server/` rules engine, match executor, event pipeline, card base classes & sets; `Server/src/main/proto/` schemas; `Client/` scenes, state/network layer, UI/controls, audio; `Scripts/` verification & asset tooling) and inventory all stale, missing, or contradicted sections in the current `Guides/Implementation/OMEN_Implementation_Guide.md`.
- [ ] Cross-check all card mechanics, keywords, turn-start ordering, Transform/Mobilize/Debt/Forecast/Insight/Command/Shield/Retaliate/alternate-victory semantics against `Guides/omen_cards.json` and `Guides/OMEN_Rules_Reference.md`.
- [ ] Rewrite `Guides/Implementation/OMEN_Implementation_Guide.md` as a clear, concise, authoritative, current-state implementation guide with accurate file/class references, architecture overviews, invariants, card-authoring recipes, protocol/client contracts, and local verification workflows.
- [ ] Verify `query_specs.py` TOC/section lookup on the rewritten guide and pass `python3 -B -W error -m unittest discover -s Scripts -v`.
