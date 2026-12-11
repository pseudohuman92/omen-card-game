# Goal: OMEN-ART-003 — Regenerate Old / Legacy Card Art (Tier 3 Polish)

- **Goal ID:** `OMEN-ART-003`
- **Status:** `In Progress — Phase 1 Manifest Ready` (Phase 1 272-card audit & 9-batch manifest completed 2026-12-11; awaiting parent `generate_image` waves starting with Batch 1 & Batch 2)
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

**Phase 1 Audit & Prioritized Manifest:** [`Guides/docs/OLD_ART_REGEN_MANIFEST.md`](../Guides/docs/OLD_ART_REGEN_MANIFEST.md)
- **Catalog breakdown (272 total):** **22** fresh modern Dark Low Fantasy (`750×1050` from `OMEN-ART-002` Tier 2 + `OMEN-BALANCE-002`, excluded) + **111** clean full-bleed existing (`≥500×700`, kept) + **139** deduplicated regeneration targets (`114 base/`, `25 set2/`) organized into **9 batches** (14–16 cards each):
  1. **Mild legacy-name / aesthetic holdovers (4 cards):** `The Book of Blood`, `Doctrine of Order` (`750×1050`), plus `Exalted Pactkeeper` (`250×350`) and `Infernal Accountant` (`245×343`).
  2. **Near-duplicate compositions (7 pairs → 10 targets):** 4 non-low-res targets (`Forbidden Resurrection`, `Living Rampart`, `Funeral Sentinel`, `Defensive Calculation`) + 6 low-res pair members (`Directorate Headquarters`/`The Iron Citadel`, `Infamous Mercenary`/`Insurgent Commander`, `The Progenitor`/`Undying Mutant`).
  3. **Low-resolution legacy assets (81 cards `<500×700`):** 69 `base/` + 12 `set2/` (smallest `190×266` `Bone Altar`; overlaps 2 legacy + 6 near-dup targets).
  4. **Letterboxed / blurred-padding cards (52 cards):** 25 hard-edged `700×980` (`15 base/` + `10 set2/`, updated for `OMEN-LORE-004` renames) + 27 soft-blurred `750×1050` (`27 base/` — 22 remaining from `OMEN-ART-002` + **5 newly caught** Aegis cards: `Combat Retrofit`, `Directorate Apex Rig`, `Exclusion Order`, `Forced Withdrawal`, `Protective Field`).

- **Non-negotiable invariants:** Exact `5:7` (`750×1050`) full-bleed PNGs, zero borders/letterboxing/embedded text, faction palette/theme fidelity to `Guides/omen_cards.json` & `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, visual inspection of every regenerated PNG before replacement, and batched user triage/checkpointing across waves.

## Acceptance Criteria

- [x] Audit all 272 current card PNGs (`Card Art/base/` + `Card Art/set2/`) against `Guides/omen_cards.json` and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, and publish the prioritized 9-batch regeneration manifest with ready-to-paste Batch 1 & Batch 2 Dark Low Fantasy prompts in `Guides/docs/OLD_ART_REGEN_MANIFEST.md`. *(Completed 2026-12-11; 139 deduplicated targets across 9 batches; 22 fresh Dark Low Fantasy cards excluded.)*
- [ ] Confirm prioritized regeneration batches with the user and regenerate approved batches adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and exact `750×1050` (`5:7`) full-bleed PNG dimensions, inspecting every PNG visually before replacing files under `Card Art/base/` and `Card Art/set2/`.
- [ ] Re-run `python3 -B Scripts/artwork_audit.py --strict` and `python3 Scripts/run_quiet_tests.py python` with `total=272`, `existing=272`, `missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`, and all tests passing.
