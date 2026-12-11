# Goal: OMEN-LORE-002 — Aegis Organization Lore Redesign & Canon Hygiene (incl. Folded `LORE-003`)

- **Goal ID:** `OMEN-LORE-002`
- **Status:** `Ready for Merge` (Wave 4B; P2 — 4/4 criteria closed, incl. folded `OMEN-LORE-003` canon hygiene, dead-link cleanup, 10/10 dual-pair parity, and 2026-12-10 final canon rulings)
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

## Approved User Rulings (2026-12-10)

1. **Edda Vale / Oren Vale (Option A Approved):** Canonized **Edda Vale** (Primordial Strain) and **Oren Vale** (Aegis Directorate) as estranged relatives across rival factions across `Lore/characters/edda-vale.md`, `Lore/characters/oren-vale.md`, `Lore/conflict.md` (`Strain + Aegis (G/Y)`), and `Lore/README.md`.
2. **Supernatural / Occult / Fantasy / Sci-Fi Canon Ruling:** User ruled that OMEN lore explicitly embraces **real supernatural phenomena blending occult, dark-fantasy, and sci-fi elements** (demons/binding pacts, necromancy/vampiric bloodlines, alien/anomalous xenobiology, and advanced/orbital military-industrial sci-fi hardware) filtered through OMEN's contemporary dark-realism tone. Updated `Lore/ancient-hidden-reality.md`, `Lore/README.md`, `Lore/conflict.md`, and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.

## Acceptance Criteria

- [x] Confirm `Edda Vale` / `Oren Vale` ruling (**Option A Approved 2026-12-10**): Canonized **Edda Vale** (Primordial Strain) and **Oren Vale** (Aegis Directorate) as estranged relatives across rival factions in `Lore/characters/edda-vale.md`, `Lore/characters/oren-vale.md`, `Lore/conflict.md`, and `Lore/README.md`; applied 2026-12-10 supernatural/occult/fantasy/sci-fi canon ruling across `Lore/ancient-hidden-reality.md`, `Lore/README.md`, `Lore/conflict.md`, and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.
- [x] Rewrite Aegis lore as a private/transnational security, containment, and defense organization across `Lore/` (`aegis-directorate.md`, `aegis-directorate-history.md`, `conflict.md`, `README.md`, `ancient-hidden-reality.md`, `parallax.md`, `hollow-covenant.md`, Aegis dossiers) and `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (`Guides/design_ideas.md` audited: mechanical-only, zero sovereign/state Aegis text).
- [x] Apply all folded `LORE-003` canon hygiene, relative-link cleanup (`62/62` links valid, `0` `chatgpt.com` / `github.com` URLs), `10/10` dual-pair parity in `Lore/conflict.md`, diegetic Tomes/Knowledge/Essence notes in `Lore/ancient-hidden-reality.md` + `Lore/README.md`, unique defensive/voice/story-pressure entries across all 15 dossiers, and completed cross-faction counterparts (Selene Voss, Nera Quill, Jax Orin, Edda Vale, Oren Vale).
- [x] Pass `python3 -B -W error -m unittest discover -s Scripts -v` (`77/77` OK) and `python3 .agents/scripts/goal_ctl.py verify OMEN-LORE-002 --cwd /tmp/omen-wt/omen-lore-002` (`PASS`) with zero broken relative links or private external URLs.

## Verification Log (2026-12-11)

- `rg "chatgpt\.com|github\.com" Lore/` → `0` matches.
- Relative link & anchor audit across `Lore/` → `62/62` valid, `0` broken.
- `python3 -B -W error -m unittest discover -s Scripts -v` → `Ran 77 tests — OK`.
- `python3 .agents/scripts/goal_ctl.py verify OMEN-LORE-002 --cwd /tmp/omen-wt/omen-lore-002` → `PASS (changed=27)`.
