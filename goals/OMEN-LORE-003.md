# Goal: OMEN-LORE-003 — Lore Canon Hygiene, Dead-Link Cleanup & Dual-Pair Parity

- **Goal ID:** `OMEN-LORE-003`
- **Status:** `Closed (Folded into OMEN-LORE-002)` (2026-12-10: canon hygiene, dead-link cleanup, `Edda`/`Oren Vale` ruling, 10/10 dual-pair parity, and diegetic Tomes/Knowledge/Essence notes folded into `OMEN-LORE-002` so `Lore/` is updated once cleanly)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-003`
- **Dependencies:** `OMEN-LORE-001` (done, `bf4078b`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Lore/`
  - `goals/OMEN-LORE-003.md`
- **Conflicts With (Serialize):** `OMEN-LORE-002` (both edit `Lore/` — safe to run sequentially or combine). Disjoint from `Server/`, `Client/`, `Card Art/`, `Website/`, `.github/`.

## Scope & Standing Invariants

Execute the Priority 1 & Priority 2 `Lore/` hygiene and worldbuilding fixes identified in `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md` §4 (R1.1–R1.4, R2.3):
1. Remove leftover draft/unapproved disclaimers in `Lore/factions/parallax.md` and cross-reference Dr. Mara Vey in `parallax-history.md`.
2. Replace all private `chatgpt.com/space/...` URLs and hardcoded GitHub URLs across all 5 faction bibles & 15 character dossiers with portable relative links; fix capitalization in `Lore/ancient-hidden-reality.md`.
3. Escalate and resolve the `Edda Vale` / `Oren Vale` surname collision (canonize as estranged relatives vs. rename one).
4. Add the 3 missing dual-color pairs (`B/R`, `G/P`, `G/Y`) to `Lore/conflict.md` for 10/10 parity.
5. Add diegetic canon notes for **Tomes**, **Knowledge**, and **Essence**, differentiate repetitive dossier templates, and complete cross-faction counterparts for Selene Voss, Nera Quill, and Jax Orin.

## Acceptance Criteria

- [ ] Confirm `Edda Vale` / `Oren Vale` ruling with user before editing character dossiers.
- [ ] Apply all R1.1–R1.4 and R2.3 `Lore/` fixes with zero private external links, zero draft contradictions, and 10/10 dual-color parity in `Lore/conflict.md`.
- [ ] Pass `python3 -B -W error -m unittest discover -s Scripts -v` with zero broken relative links.
