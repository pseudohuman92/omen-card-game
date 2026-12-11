# Goal: OMEN-CI-001 — Retire Obsolete `runner-reports` GitHub Workflows & Dead CI Scripts

- **Goal ID:** `OMEN-CI-001`
- **Status:** `Planned` (Wave 3A; P1 CI & script cleanup)
- **Priority:** `P1`
- **Branch:** `work/omen-ci-001`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (`subagent: flash` for workflow scan)
- **Declared Write Prefixes:**
  - `.github/workflows/`
  - `Scripts/publish_protocol_report.py`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `goals/OMEN-CI-001.md`
- **Conflicts With (Serialize):** Any goal editing `.github/workflows/` or `Scripts/test_impact.py`. Disjoint from `Server/`, `Client/`, `Card Art/`, `Guides/`.
- **Deployment / Approval Boundary:** Explicit user sign-off is required before modifying `.github/workflows/pages.yml` or deleting/retiring workflows (preserve `upload-pages-artifact@v3` in `pages.yml` and remove Google Drive `sync-art.py` workflow refs folded from `OMEN-ART-001`).

## Scope & Standing Invariants

`AGENTS.md` §3 globally retired remote CI and `runner-reports` polling in favor of local verification, yet 11 of 12 workflows in `.github/workflows/` still contain 57 `runner-reports` references (with 7 auto-triggering on `push`), `Scripts/publish_protocol_report.py` is dead code, and `Scripts/test_impact.py` retains `runner-reports` ledger reads. Also clean up obsolete Google Drive `sync-art.py` workflow hooks (folded from `OMEN-ART-001`).

## Acceptance Criteria

- [ ] Audit all 12 files in `.github/workflows/`, `Scripts/publish_protocol_report.py`, and `runner-reports` ledger code in `Scripts/test_impact.py`; present the exact keep (`workflow_dispatch` / `pages.yml`) vs. retire plan for user sign-off before editing `pages.yml` or deleting workflows.
- [ ] Remove all `runner-reports` references across `.github/workflows/` and `Scripts/`, remove obsolete Drive `sync-art.py` workflow hooks, and retire `Scripts/publish_protocol_report.py`.
- [ ] Ensure no retired test workflows auto-trigger on `push` while `pages.yml` preserves `upload-pages-artifact@v3` and valid YAML.
- [ ] Update `Scripts/test_test_impact.py` as needed and pass `python3 -B -W error -m unittest discover -s Scripts -v`.
