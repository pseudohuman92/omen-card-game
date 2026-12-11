# Goal: OMEN-ART-003 — Regenerate Old / Legacy Card Art (Tier 3 Polish)

- **Goal ID:** `OMEN-ART-003`
- **Status:** `Planned` (registered by user 2026-12-10; P2; follows `OMEN-ART-002` Tier 1+2 completion)
- **Priority:** `P2`
- **Branch:** `work/omen-art-003`
- **Dependencies:** `OMEN-ART-002` (done, `88cac35`), `OMEN-ART-GUIDE-001` (done, `b5a59eb`), `OMEN-LORE-004` (final card names/themes), `OMEN-SET-001` (final Set 2 layout)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Sonnet 5.5` (parent `generate_image` required for PNG generation)
- **Declared Write Prefixes:**
  - `Card Art/`
  - `goals/OMEN-ART-003.md`
- **Parallelism:** Disjoint from `Server/`, `Client/src/`, `Website/`, `.github/`, and `Scripts/`; safe to run in parallel with Server/Client/Docs goals.

## Scope & Standing Invariants

Regenerate legacy, low-resolution, letterboxed, near-duplicate, and off-aesthetic card illustrations deferred from `OMEN-ART-002` Tier 3 (`goals/OMEN-ART-002.md` §§5–8) so the entire 257-card catalog matches `Guides/OMEN_Visual_Aesthetic_Guidelines.md` at full high-resolution `5:7` (`750x1050`) full-bleed quality:
1. **Blurred top/bottom letterboxed cards (49 cards):** 25 hard-edged letterbox seams (`700x980`) + 24 soft-blurred gradient-padded cards (`750x1050`, excluding `Guardian Drone` and `Mobile Fortress` already regenerated in `OMEN-ART-002`).
2. **Low-resolution legacy assets (81 cards ≤ `250x350`):** Replace small legacy PNGs (down to `190x266`) with crisp `750x1050` full-bleed painterly art.
3. **Mild legacy-name / aesthetic holdovers (4 cards):** `The Book of Blood`, `Doctrine of Order`, `Exalted Pactkeeper`, `Infernal Accountant`.
4. **Near-duplicate compositions (up to 7 pairs):** Differentiate visually overlapping pairs (`Armored Survivor`/`Living Rampart`, `Fallen Guardian`/`Funeral Sentinel`, `Forbidden Resurrection`/`Grave Retrieval`, `Directorate Headquarters`/`The Iron Citadel`, `Infamous Mercenary`/`Insurgent Commander`, `Combat Intelligence Center`/`Defensive Calculation`, `The Progenitor`/`Undying Mutant`).

- **Non-negotiable invariants:** Exact `5:7` (`750x1050`) full-bleed PNGs, zero borders/letterboxing/embedded text, faction palette/theme fidelity to `Guides/omen_cards.json` & `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, visual inspection of every regenerated PNG before replacement, and batched user triage/checkpointing across waves.

## Acceptance Criteria

- [ ] Confirm prioritized regeneration batches (letterboxed 47 remaining, low-res 81, mild legacy 4, near-duplicate pairs) with the user before starting large-batch regeneration.
- [ ] Regenerate every approved batch adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and exact `750x1050` (`5:7`) full-bleed PNG dimensions, inspecting every PNG visually before replacing files under `Card Art/base/`.
- [ ] Re-run `python3 -B -W error Scripts/artwork_audit.py` and `python3 -B -W error -m unittest discover -s Scripts -v` with `total=257`, `existing=257`, `missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`, and all tests passing.
