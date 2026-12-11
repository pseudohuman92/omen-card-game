# Goal: OMEN-LORE-002 — Aegis Organization Lore Redesign & Canon Hygiene (incl. Folded `LORE-003`)

- **Goal ID:** `OMEN-LORE-002`
- **Status:** `Planned` (Wave 4B; P2 — absorbs `OMEN-LORE-003` canon hygiene, dead-link cleanup & 10/10 dual-pair parity)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-002`
- **Dependencies:** `OMEN-LORE-001` (done, `bf4078b`), `OMEN-ART-GUIDE-001` (done, `b5a59eb`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Lore/`
  - `Guides/design_ideas.md`
  - `Guides/OMEN_Visual_Aesthetic_Guidelines.md`
  - `goals/OMEN-LORE-002.md`
- **Parallelism:** Disjoint from `Server/`, `Client/`, `Card Art/`, `Website/`, `.github/`.

## Scope & Standing Invariants

Update `Lore/` once cleanly across two unified tracks:
1. **Aegis Organization Redesign:** Reframe **Aegis (The Aegis Directorate)** across `Lore/factions/aegis.md`, `Lore/conflict.md`, `Lore/README.md`, Aegis character dossiers, `Guides/design_ideas.md`, and `Guides/OMEN_Visual_Aesthetic_Guidelines.md` so Aegis reads as a **private/transnational security, containment, and defense organization** (corporate-paramilitary consortium, contracted municipal defense grids, private checkpoints, industrial R&D facilities, compliance divisions) rather than a sovereign country/regime — preserving Shield/Defender/Transform mechanics and cool-graphite + pure amber-gold visuals.
2. **Canon Hygiene & Dual-Pair Parity (folded from `OMEN-LORE-003` / `LORE-001` R1.1–R1.4, R2.3):**
   - Remove leftover draft disclaimers in `Lore/factions/parallax.md` and cross-reference Dr. Mara Vey in `parallax-history.md`.
   - Replace all private `chatgpt.com/space/...` URLs and hardcoded GitHub URLs across all 5 faction bibles & 15 character dossiers with portable relative links; fix capitalization in `Lore/ancient-hidden-reality.md`.
   - Escalate & resolve the `Edda Vale` / `Oren Vale` surname collision (canonize as estranged relatives vs. rename one).
   - Add the 3 missing dual-color pairs (`B/R`, `G/P`, `G/Y`) to `Lore/conflict.md` for 10/10 parity.
   - Add diegetic canon notes for **Tomes**, **Knowledge**, and **Essence**, differentiate repetitive dossier templates, and complete cross-faction counterparts for Selene Voss, Nera Quill, and Jax Orin.

## Acceptance Criteria

- [ ] Confirm `Edda Vale` / `Oren Vale` ruling (estranged relatives vs. rename) and any major Aegis character shifts if needed.
- [ ] Rewrite Aegis lore as a security/containment organization across `Lore/` and aligned `Guides/` docs.
- [ ] Apply all folded `LORE-003` canon hygiene, relative-link cleanup, 10/10 dual-pair parity in `Lore/conflict.md`, and diegetic Tomes/Knowledge/Essence notes.
- [ ] Pass `python3 -B -W error -m unittest discover -s Scripts -v` with zero broken relative links or private external URLs.
