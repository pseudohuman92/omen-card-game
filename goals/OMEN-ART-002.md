# Goal: OMEN-ART-002 — Card Artwork Inspection & Regeneration

- **Goal ID:** `OMEN-ART-002`
- **Status:** `Planned` (registered by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-art-002`
- **Dependencies:** `OMEN-ART-QA-002` (done)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for metadata/audit triage)
- **Declared Write Prefixes:**
  - `Card Art/`
  - `goals/OMEN-ART-002.md`
- **Parallelism:** Disjoint from `Server/`, `Client/src/`, `Website/`, `.github/`, and `Scripts/`; safe to run in parallel with Server/CI/Docs goals.

## Scope & Standing Invariants

Inspect all 257 OMEN card illustrations under `Card Art/` against `Guides/omen_cards.json`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/design_ideas.md`, and `Scripts/artwork_audit.py` findings, identify defective, off-theme, misframed, bordered, orphaned, or low-quality artwork, and regenerate replacements where necessary.

- **Known `OMEN-ART-QA-002` audit baseline (2026-12-10):** `total=257`, `existing=257`, `missing=0`, `orphaned=2` (`base/Path of Enlightment.png`, `base/Sky Marcher.png`), `exact_duplicates=0`, `border review candidates=7` (`possible_black_border:bottom` x6, `possible_black_border:top` x1).
- **Non-negotiable invariants:**
  - Preserve exact PNG `5:7` card-art canvas dimensions and padding (no unintended borders, cropping artifacts, embedded text, or aspect-ratio drift).
  - Match each card's faction palette, tone, subject, and identity from `Guides/omen_cards.json` and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.
  - Visually inspect every regenerated PNG locally (and sample in-client card rendering under `xvfb-run -a` if needed) before accepting.
  - Escalate before deleting/renaming orphaned files if ambiguous, and halt for explicit user approval before merging any change that touches deployment-triggering paths (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`).

## Acceptance Criteria

- [ ] Run `python3 -B -W error Scripts/artwork_audit.py` and visually inspect the card art catalog (starting with all 7 flagged border-review candidates, the 2 orphaned files, and systematic faction-by-faction visual review across `Card Art/`).
- [ ] Compile a clear triage list of cards requiring regeneration (defect category: black borders/framing, off-theme/faction mismatch, anatomy/artifact flaws, low clarity, or mismatch with current `Guides/omen_cards.json` name/type/flavor) and confirm any ambiguous replacements with the user.
- [ ] Regenerate every approved/necessary card illustration adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and exact `5:7` PNG dimensions/padding, inspecting each output visually before replacing the file under `Card Art/`.
- [ ] Resolve the 2 orphaned artwork entries cleanly and record the final audit summary in `goals/OMEN-ART-002.md` (`Guides/archive/OMEN_Card_Artwork_Status.txt` is archived; `Scripts/artwork_audit.py` is authoritative).
- [ ] Re-run `python3 -B -W error Scripts/artwork_audit.py` and `python3 -B -W error -m unittest discover -s Scripts -v` with 0 missing assets, 0 unintended borders, 0 duplicates, and all tests passing.
