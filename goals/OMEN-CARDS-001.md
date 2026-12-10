# Goal: OMEN-CARDS-001 — Complete 257-Card Catalogue & Transform Lifecycle

- **Goal ID:** `OMEN-CARDS-001`
- **Status:** `Active` (P1; independent approved batches authorized)
- **Priority:** `P1`
- **Branch:** `work/omen-cards-001`
- **Dependencies:** `OMEN-PROTO-001` (complete)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` or `Claude Sonnet 5.5` (escalate selectively for shared engine fixes)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/sets/`
  - `goals/OMEN-CARDS-001.md`
- **Parallelism:** Disjoint from `Server/.../game/` core edits; safe to run in parallel with `OMEN-ENGINE-001` (or `OMEN-EVENT-001`), `OMEN-ART-QA-002`, and Client-only goals.

## Approved Rulings & Latest Verified State

- **Catalogue parity baseline:** 257 approved card records, 26 Transform pairs, 0 missing Java classes, 1 legacy extra class `base.SkyMarcher` (do not delete without explicit disposition ruling), 257 artwork filename matches.
- **Alternate-victory rulings (2026-12-09):** Nonrespondable settlement at existing event checkpoints (no Fast/priority response window); revalidate source/controller/condition at settlement; simultaneous qualifying claims award victory to the **turn player** (no draw protocol outcome needed).
- **Verified milestones (archived verbatim in [GOALS_HISTORY.md](../GOALS_HISTORY.md)):** Command/Mobilize, named counter protocol (`CounterMap<String>`), all 5 alternate-victory Assets + positive/negative/source-removal regressions, all 26 Transform pair checkpoint/copy/protocol-snapshot regressions, Asset-to-Unit readying exception, Unit-to-Unit marked damage/spent Shield/combat assignment/attachment/suppression regressions, Killer attack target validation + battlefield-entry generation revalidation (verified through server 983/983 at `93991fc7`; first-wave entry invalidation follow-up at expected 985 pending local final re-verification).

## Open Acceptance Criteria

- [ ] Recalculate current catalogue coverage locally and resolve explicit disposition of extra legacy `base.SkyMarcher` and generated-only implementations.
- [ ] Verify and complete any remaining card-specific rules discrepancies against `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, and `Guides/Implementation/OMEN_Implementation_Guide.md` (batched at 10+ related card classes when feasible).
- [ ] Complete and locally verify full Transform lifecycle invariants across all 26 pairs: identity, ownership/controller, zone persistence, printed cost/knowledge, permanent/temporary modifiers, marked damage, spent shields, depletion + Asset-to-Unit readying exception, deployment history, combat assignments, legal attachments, intrinsic vs. granted keywords, progress persistence & observation-window resets, trigger registration, continuous-effect recalculation, lethal checkpoints, generated-only restrictions, copies, and Transform-only event emission.
- [ ] Complete consolidated card-specific real-engine regressions (including generated-card lifecycle, Transform state across zones, combat/lethal/Killer ordering, alternate-victory checkpoints) without redundant generic permutations.
- [ ] Synchronize server, client, catalogue, and artwork references and verify locally across Server, Client (headless + `xvfb-run -a` graphical), and standalone backend integration (`Scripts/run_backend_integration.py --port 0`).

## Next Coherent Batch

Run a targeted `omen-scout` audit of remaining card-behavior gaps, Transform edge cases, and generated-card lifecycle invariants, implement all actionable fixes in one batch, `/compact`, author consolidated regressions, and verify locally.
