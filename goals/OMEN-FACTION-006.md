# Goal: OMEN-FACTION-006 — Concept PDF Gate: Turn Aegis `{Y}` into Sunset-Gold The Pale Court & Re-Anchor Covenant `{P}`

- **Goal ID:** `OMEN-FACTION-006`
- **Status:** `Ready for Gate Review (PALE-COURT-PDF-GATE)` — User directive (2026-12-12): Instead of a 6th color, turn **Aegis (`{Y}`)** into Sunset-Gold **The Pale Court** (100% same Yellow mechanics, fitting Pale Court names/rewording, Vampires 100% in `{Y}`) and re-anchor **Hollow Covenant (`{P}`)** to Angelic, Infernal, and Old-God patrons; produce Concept PDF before implementing the shift (`OMEN-PALE-COURT-SHIFT-001`).
- **Priority:** `P1`
- **Branch:** `work/omen-faction-006`
- **Dependencies:** `OMEN-ART-005` (done), `OMEN-MODES-001`
- **Declared Write Prefixes:**
  - `Card Art/concepts/pale_court_shift/`
  - `Guides/docs/PALE_COURT_SHIFT_CONCEPT.md`
  - `Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf`
  - `Scripts/build_pale_court_concept_pdf.py`
  - `Guides/README.md`
  - `Scripts/README.md`
  - `goals/OMEN-FACTION-006.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/README.md` or `Scripts/README.md`.

## Scope & Standing Invariants

Deliver the pre-implementation **Concept PDF Gate (`PALE-COURT-PDF-GATE`)** with **zero mutations to canonical files** (`Lore/`, `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, `Client/`):

1. Standardize all 8 Dark Low Fantasy concept artworks under `Card Art/concepts/pale_court_shift/` (`512×512` RGBA Sunset-Gold crest + 5 `750×1050` `5:7` RGB Pale Court lineage concepts + 2 `750×1050` `5:7` RGB Covenant Angelic/Old-God concepts).
2. Author `Guides/docs/PALE_COURT_SHIFT_CONCEPT.md` covering the Sunset-Gold `{Y}` palette & 5-faction cohesion matrix, 100% preserved Yellow mechanics with thematic keyword naming options (`Shield`/`Ward`, `Mobilize`/`Rouse`, `Command`/`Conclave`, `Suppress`/`Bind`, `Lockdown`/`Seal`), complete 1:1 65-card rename matrix (`34` mono-Yellow + `20` Yellow hybrids + `11` Yellow Tomes, keeping all `base.*`/`set2.*` IDs and mechanics identical), complete Covenant `{P}` Angelic/Infernal/Old-God re-anchor & Vampire/Bat migration audit, and explicit `PALE-COURT-PDF-GATE` sign-off checklist (`GATE-1`–`GATE-6`).
3. Author reproducible 150-DPI Pillow PDF builder `Scripts/build_pale_court_concept_pdf.py` generating `Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf` (12 pages), visually inspect rendered pages, and index all deliverables in `Guides/README.md` & `Scripts/README.md`.

## Acceptance Criteria

- [x] Phase 1 historical proposal (`Guides/docs/FACTION_006_DESIGN_PROPOSAL.md` + `Card Art/concepts/faction_006/`) preserved for provenance.
- [x] All 8 Sunset-Gold Pale Court (`{Y}`) & Covenant (`{P}`) concept artworks converted to exact OMEN standards (`512×512` RGBA crest, `750×1050` RGB card concepts) under `Card Art/concepts/pale_court_shift/`.
- [x] Comprehensive `Guides/docs/PALE_COURT_SHIFT_CONCEPT.md` authored covering Sunset-Gold palette, 100% preserved `{Y}` mechanics & thematic rewording options, complete 65-card 1:1 rename matrix (34 mono-`{Y}`, 20 `{Y}` hybrids, 11 `{Y}` Tomes), complete `{P}` Covenant Angelic/Infernal/Old-God re-anchor & Vampire/Bat migration audit, and `PALE-COURT-PDF-GATE` checklist (`GATE-1`–`GATE-6`).
- [x] Reproducible 150-DPI PDF builder `Scripts/build_pale_court_concept_pdf.py` authored and executed to generate `Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf` (12 pages, 3.08 MB); 6 rendered pages (`1, 2, 4, 8, 10, 12`) visually inspected via `view_file` with crisp typography and zero clipping.
- [x] `Guides/README.md` and `Scripts/README.md` updated; `artwork_audit.py --strict` and full Python test suite pass with zero canon mutations.
- [ ] **BLOCKER / USER GATE (`PALE-COURT-PDF-GATE`):** Explicit user sign-off on `GATE-1` through `GATE-6` required before `OMEN-PALE-COURT-SHIFT-001` executes canonical edits to `Lore/`, `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, or `Client/`.

## Local Verification Log (2026-12-12)

- `python3 Scripts/build_pale_court_concept_pdf.py --preview-dir /tmp/pale_court_preview` → **PASS** (`12 pages, 3.08 MB @ 150 DPI`; pages `01, 02, 04, 08, 10, 12` visually verified via `view_file`).
- `python3 Scripts/artwork_audit.py --strict` → **PASS** (exit 0, 0 issues, 0 exact/variant duplicates).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` → **PASS** (`tests=120 | failures=0 | errors=0 | skipped=1 | elapsed=44.6s`, incl. `test_docs_coherence.py` & `test_lore_coherence.py`).
- Zero canonical files (`Lore/`, `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/`, `Client/`) modified.
