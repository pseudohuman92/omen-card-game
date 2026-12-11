# Goal: OMEN-ART-003 — Regenerate Old / Legacy Card Art (Tier 3 Polish)

- **Goal ID:** `OMEN-ART-003`
- **Status:** `Complete — All 139/139 Legacy/Low-Res/Letterboxed/Near-Dup Cards Regenerated (Batches 1–9)` (all 139 targets visually inspected and installed as exact `750×1050` RGB full-bleed Dark Low Fantasy PNGs across `Card Art/base/` and `Card Art/set2/`)
- **Priority:** `P2`
- **Branch:** `work/omen-art-003`
- **Dependencies:** `OMEN-ART-002` (done, `88cac35`), `OMEN-ART-GUIDE-001` (done, `b5a59eb`), `OMEN-LORE-004` (done), `OMEN-BALANCE-002` (done, `d487e6e`), `OMEN-SET-001` (done, `1035e1d`)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Sonnet 5.5` (parent `generate_image` required for PNG generation)
- **Declared Write Prefixes:**
  - `Card Art/`
  - `Guides/docs/OLD_ART_REGEN_MANIFEST.md`
  - `goals/OMEN-ART-003.md`
- **Parallelism:** Disjoint from `Server/`, `Client/src/`, `Website/`, `.github/`, and `Scripts/`; safe to run in parallel with Server/Client/Docs goals.

## Scope & Standing Invariants

Regenerate legacy, low-resolution, letterboxed, near-duplicate, and off-aesthetic card illustrations deferred from `OMEN-ART-002` Tier 3 (`goals/OMEN-ART-002.md` §§5–8) across the full **272-card catalog** (`205 base/` + `67 set2/`) so every card matches `Guides/OMEN_Visual_Aesthetic_Guidelines.md` at full high-resolution `5:7` (`750×1050`) full-bleed quality.

**Phase 1 Audit & Full 9-Batch Prompt Manifest:** [`Guides/docs/OLD_ART_REGEN_MANIFEST.md`](../Guides/docs/OLD_ART_REGEN_MANIFEST.md)
- **Catalog breakdown (272 total):** **22** fresh modern Dark Low Fantasy (`750×1050` from `OMEN-ART-002` Tier 2 + `OMEN-BALANCE-002`, excluded) + **111** clean full-bleed existing (`≥500×700`, kept) + **139** deduplicated regeneration targets (`114 base/`, `25 set2/`) organized into **9 batches** — **139/139 completed (100%)**:
  1. **Mild legacy-name / aesthetic holdovers (4/4):** completed in Batch 1.
  2. **Near-duplicate compositions (10/10 across 7 pairs):** completed in Batches 1–2.
  3. **Low-resolution legacy assets (81/81 `<500×700`):** completed across Batches 1–5 & 9 (`0` cards `<500×700` remain in the entire 272-card catalog).
  4. **Letterboxed / blurred-padding cards (52/52):** completed across Batches 5–9 (including visual-QA modern-industrial regenerations of `Crimson Warmonger` and `Last Stand`).

- **Non-negotiable invariants:** Exact `5:7` (`750×1050`) full-bleed PNGs, zero borders/letterboxing/embedded text, faction palette/theme fidelity to `Guides/omen_cards.json` & `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, visual inspection of every regenerated PNG before replacement, and batched user triage/checkpointing across waves.

## Acceptance Criteria

- [x] Audit all 272 current card PNGs (`Card Art/base/` + `Card Art/set2/`) against `Guides/omen_cards.json` and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, and publish the prioritized 9-batch regeneration manifest with ready-to-paste Dark Low Fantasy prompts for all 139 targets (Batches 1–9) in `Guides/docs/OLD_ART_REGEN_MANIFEST.md`. *(Completed 2026-12-11; 139 deduplicated targets across 9 batches; all 139 prompts authored.)*
- [x] Regenerate all 9 batches adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and exact `750×1050` (`5:7`) full-bleed PNG dimensions, inspecting every PNG visually before replacing files under `Card Art/base/` and `Card Art/set2/`. *(Completed 2026-12-11: **139/139** cards regenerated, visually inspected, and installed at `750×1050` RGB PNGs; regenerated `Crimson Warmonger` and `Last Stand` on visual QA to remove medieval weapon bleed.)*
- [x] Re-run `python3 -B Scripts/artwork_audit.py --strict` and `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` with `total=272`, `existing=272`, `missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`, and all tests passing.
