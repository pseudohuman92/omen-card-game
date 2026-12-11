# Goal: OMEN-WEB-001 — Website Rules Sync, Art Sync Migration & Automated Validation

- **Goal ID:** `OMEN-WEB-001`
- **Status:** `Closed (Folded into OMEN-WEB-002)` (2026-12-10: rules/257-card sync, Drive `sync-art.py` retirement, and `check-site.py` drift guards folded into the modern website redesign `OMEN-WEB-002` so `Website/` is rebuilt once cleanly)
- **Priority:** `P2`
- **Branch:** `work/omen-web-001`
- **Dependencies:** `OMEN-RULES-001` (done)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Website/`
  - `goals/OMEN-WEB-001.md`
- **Conflicts With (Serialize):** None (disjoint from `Server/`, `Client/`, `Guides/`, `Card Art/`).
- **Deployment Trigger:** Touches `Website/**` (`pages.yml` trigger) — requires explicit user approval before merging to `main`.

## Scope & Standing Invariants

1. **Sync website content with 257-card OMEN specs:** Update `Website/rules.html` (remove stale *"Adapt and Harvest require implementation confirmation"*), `Website/factions.html`, `Website/app.js` (remove `Visitor%20-%20...` placeholder URLs), `Website/learn-*.html`, and `Website/index.html` release metadata; cross-link `Guides/OMEN_Comprehensive_Rulebook.md` where appropriate.
2. **Retire Google Drive art sync (folded from `OMEN-ART-001`):** Replace Google Drive logic in `Website/sync-art.py` with direct repo/raw-GitHub `Card Art/` syncing.
3. **Automated drift validation:** Extend `Website/check-site.py` to fail on broken internal links, stale implementation disclaimers, retired OMEN terms (`Research`/`Graft`/`Visitor` placeholders), or `Guides/omen_cards.json` count/metadata drift.

## Acceptance Criteria

- [ ] `Website/rules.html`, `Website/factions.html`, `Website/app.js`, and `Website/learn-*.html` reflect current 257-card OMEN mechanics with zero retired terminology or `Visitor` placeholders.
- [ ] `Website/sync-art.py` has zero Google Drive dependencies and syncs cleanly from repository `Card Art/`.
- [ ] `Website/check-site.py` enforces link integrity, retired-term checks, and `Guides/omen_cards.json` consistency.
- [ ] Local site validation (`Website/check-site.py`, plus `smoke-test.cjs` if available) and `Scripts/` Python tests pass; explicit user approval obtained before merging to `main`.
