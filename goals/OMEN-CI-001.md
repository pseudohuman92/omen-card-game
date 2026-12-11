# Goal: OMEN-CI-001 — Retire Obsolete `runner-reports` GitHub Workflows & Dead CI Scripts

- **Goal ID:** `OMEN-CI-001`
- **Status:** `Ready to Merge` (Wave 3A; Phase 1 audit approved, Phase 2 execution & local verification passed)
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

`AGENTS.md` §3 globally retired remote CI and `runner-reports` polling in favor of local verification, yet 11 of 12 workflows in `.github/workflows/` still contain 55 `runner-reports` references (with 7 auto-triggering on `push`), `Scripts/publish_protocol_report.py` is dead code (4 `runner-reports` refs), and `Scripts/test_impact.py` retains `runner-reports` ledger reads (1 `runner-reports` ref). Also clean up obsolete Google Drive `sync-art.py` workflow hooks (folded from `OMEN-ART-001`).

## Acceptance Criteria

- [x] Audit all 12 files in `.github/workflows/`, `Scripts/publish_protocol_report.py`, and `runner-reports` ledger code in `Scripts/test_impact.py`; present the exact keep (`workflow_dispatch` / `pages.yml`) vs. retire plan for user sign-off before editing `pages.yml` or deleting workflows.
- [x] Remove all `runner-reports` references across `.github/workflows/` and `Scripts/`, remove obsolete Drive `sync-art.py` workflow hooks, and retire `Scripts/publish_protocol_report.py`.
- [x] Ensure no retired test workflows auto-trigger on `push` while `pages.yml` preserves `upload-pages-artifact@v3` and valid YAML.
- [x] Update `Scripts/test_test_impact.py` as needed and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

---

## Phase 2 Execution & Local Verification (2026-12-11)

- **User Sign-Off:** Approved Phase 1 plan executed on `work/omen-ci-001`.
- **Modified (5):** `.github/workflows/pages.yml`, `.github/workflows/desktop-exports.yml`, `.github/workflows/desktop-native-smoke.yml`, `Scripts/test_impact.py`, `Scripts/test_test_impact.py`.
- **Deleted (10):** `.github/workflows/{server-tests,client-tests,integration-tests,catalogue-validation,protocol-schema,generate-protocol-bindings,native-art-tools,verify-environment,website-validation}.yml`, `Scripts/publish_protocol_report.py`.
- **Local Verification Commands & Results:**
  - `rg -n "runner-reports" .github/workflows Scripts` → `0` active references (only intentional safety-gate regression assertions in `Scripts/test_parallel_agent_infra.py:175,182`).
  - `/usr/bin/python3` PyYAML `yaml.safe_load` + invariant check on `.github/workflows/*.yml` → `PASS (3/3 workflows valid)` (`pages.yml` preserves `push` + `workflow_dispatch`, `upload-pages-artifact@v3`, `deploy-pages@v4`, `rm -f _site/sync-art.py`, no `sync-art.py` run, no `contents: write`; `desktop-exports.yml` & `desktop-native-smoke.yml` are `workflow_dispatch`-only).
  - `python3 -B -W error -m unittest discover -s Scripts -v` → `Ran 59 tests in 2.559s — OK`.

---

## Phase 1 Audit & Sign-Off Plan (2026-12-11, base `d0cfbf7`)

> **Gate status:** `APPROVED_AND_EXECUTED`

### 1. All 12 `.github/workflows/*.yml` Files

| # | Workflow File | Current Triggers | `runner-reports` Refs | Drive `sync-art.py` Refs | Artifact / Pages Actions | Proposed Action | Rationale & Exact Edit |
|---|---|---|---|---|---|---|---|
| 1 | `pages.yml` | `push` (`main`: `Website/**`, `Guides/omen_cards.json`, `Client/assets/**`), `workflow_dispatch` | 2 (L82, L85) | 3 (L48–50 run, L52 `rm`) | `actions/upload-pages-artifact@v3` (L94), `actions/deploy-pages@v4` (L106) | **MODIFY** | Active GitHub Pages deploy. Remove `Publish sanitized Pages build report` step (L68–93) & `build` job `contents: write` (L20–21). Remove Drive `sync-art.py` execution (L48–50); keep `rm -f _site/sync-art.py` so script is never published. Preserve `push` triggers, `upload-pages-artifact@v3`, and `deploy-pages@v4`. |
| 2 | `desktop-exports.yml` | `workflow_dispatch` (`version`, `prerelease`) | 2 (L198, L201) | 0 | None (publishes via `gh release create`) | **KEEP (`workflow_dispatch`) + MODIFY** | Manual multi-OS (Windows/Linux/macOS) Godot release export builder; cannot run cross-OS locally. Remove `Publish sanitized desktop verification report` step (L180–210). |
| 3 | `desktop-native-smoke.yml` | `workflow_dispatch` (`release_tag`) | 2 (L130, L133) | 0 | None | **KEEP (`workflow_dispatch`) + MODIFY** | Manual post-release native Windows/Linux/macOS binary smoke test. Remove `Publish sanitized desktop verification report` step (L112–142); keep `GITHUB_STEP_SUMMARY` step. *(Alternative: DELETE if user prefers no remote smoke checks.)* |
| 4 | `server-tests.yml` | `workflow_dispatch`, `push` (`main`, `work/**`: `Server/**`, etc.) | 9 (L295–465) | 0 | None | **DELETE** | Superseded by local `mvn -B -o` via `goal_ctl.py verify` / `run_quiet_tests.py server`. Auto-triggers on every `push`. |
| 5 | `client-tests.yml` | `workflow_dispatch` (`graphical`) | 13 (L691–935) | 0 | None | **DELETE** | Superseded by local Godot 4.7.2 headless & `xvfb-run -a` via `goal_ctl.py verify` / `run_quiet_tests.py client`. |
| 6 | `integration-tests.yml` | `push` (`main`, stale `work/omen-cards-001-*`), `workflow_dispatch` | 6 (L132–296) | 0 | None | **DELETE** | Superseded by local `Scripts/run_backend_integration.py --port 0`. Auto-triggers on `push`. |
| 7 | `catalogue-validation.yml` | `workflow_dispatch`, `push` (`main`, `work/**`: `Guides/**`, `sets/**`, `Card Art/**`) | 4 (L144–185) | 0 | None | **DELETE** | Superseded by local `CardCatalogTest`, `OmenCards001CatalogueRegressionTest`, and `Scripts/artwork_audit.py`. Auto-triggers on `push`. |
| 8 | `protocol-schema.yml` | `workflow_dispatch`, `push` (`main`, `work/**`: `proto/**`, `Scripts/protocol_schema.py`, `publish_protocol_report.py`) | 1 (L78) + calls `publish_protocol_report.py` (L13, L95) | 0 | None | **DELETE** | Superseded by local `Scripts/protocol_schema.py` & `Scripts/test_protocol_schema.py`. Auto-triggers on `push`. |
| 9 | `generate-protocol-bindings.yml` | `push` (`main`, stale `work/omen-cards-001-transform-completion`), `workflow_dispatch` | 5 (L102–251) | 0 | None | **DELETE** | Superseded by local `Scripts/protocol_schema.py` & `Client/tools/sync_card_property_accessors.py`. Auto-triggers on `push`. |
| 10 | `native-art-tools.yml` | `workflow_dispatch`, `push` (`main`: `Card Art/**`, `Client/assets/**`, `Client/src/**`, `Scripts/*audit*`) | 7 (L48–115) | 0 | None | **DELETE** | Superseded by local `Scripts/artwork_audit.py`, `Scripts/client_asset_audit.py`, and Python unittests. Auto-triggers on `push`. |
| 11 | `verify-environment.yml` | `workflow_dispatch` | 4 (L114–151) | 0 | None | **DELETE** | Remote self-hosted runner environment probe; obsolete after retiring remote CI. |
| 12 | `website-validation.yml` | `workflow_dispatch` | 0 (pushes to orphan branch `website-validation` L142–156) | 3 (L40–42 run, L44 `rm`, L52 `artwork-sync.json`) | None | **DELETE** | `pages.yml` already runs `check-site.py`, `node --check`, and `smoke-test.cjs`; pushes to obsolete `website-validation` branch and runs Drive `sync-art.py`. *(Alternative: KEEP `workflow_dispatch` without Drive sync / branch push.)* |

**Workflow Totals:** 12 audited → **1 MODIFY (`pages.yml`)**, **2 KEEP (`workflow_dispatch` only) + MODIFY (`desktop-exports.yml`, `desktop-native-smoke.yml`)**, **9 DELETE**. Removes all **55** `.github/workflows/` `runner-reports` references, all **6** Drive `sync-art.py` workflow lines, and all **6** retired auto-`push` triggers (leaving only `pages.yml` on `main` website/asset paths).

### 2. `Scripts/` Audit & Proposed Edits

- **`Scripts/publish_protocol_report.py`** (61 lines, 4 `runner-reports` refs):
  - **Callers across repo:** Zero active callers outside `.github/workflows/protocol-schema.yml` (L13, L95).
  - **Proposed Action:** **DELETE** (`git rm Scripts/publish_protocol_report.py`).
- **`Scripts/test_impact.py`** (400 lines, 1 `runner-reports` ref at L255):
  - **Active callers preserved:**
    - `.agents/scripts/goal_ctl.py`: `CLIENT`, `DRAFT_INTEGRATION_PATHS`, `AI_INTEGRATION_PATHS`, `relevant_paths`, `server_relevant_paths`, `server_selection`, `client_selection`, `integration_selection`.
    - `Scripts/run_backend_integration.py` (L179): `environment_fingerprint`.
  - **Dead `runner-reports` ledger / CI-reuse functions to REMOVE (zero callers outside `test_test_impact.py` & retired workflows):**
    - `read_ledger` (L251–268), `revision_changes` (L271–285), `reusable` (L303–311), `result_aware_client` (L314–316), `result_aware_server` (L319–333), `result_aware_integration` (L336–342), `compatible_rows` (L374–378), `workflow_reusable` (L381–399).
  - **Keep:** All impact-selection constants/functions (`client_selection`, `server_selection`, `integration_selection`, `relevant_paths`, `server_relevant_paths`, `server_unrelated`, `_resolve_set_card_tests`, `is_non_runtime_meta`) and `environment_fingerprint()`.
- **`Scripts/test_test_impact.py`** (408 lines):
  - **Remove** 7 tests exclusively targeting retired ledger/reuse functions (`test_result_aware_client`, `test_result_aware_integration`, `test_result_aware_server`, `test_environment_invalidation`, `test_workflow_gate`, `test_documentation_between_baseline_and_narrow_push`, `test_integration_regression_only_gate`).
  - **Refactor** 9 mixed tests (`test_lore_does_not_impact_server`, `test_website_server_gate`, `test_website_mixed_server_selection`, `test_server_ignores_unrelated_client_history`, `test_documentation_only_client_selection`, `test_isolated_client_suite_files`, `test_sharded_goals_and_agent_infra_meta_paths`, `test_engine_invariants_selection_and_shared_fallback`, `test_expanded_integration_scenario_selection`) to retain every active impact-selection assertion while dropping ledger/reuse calls.
- **Note (untouched):** `Scripts/test_parallel_agent_infra.py` (L175, L182) intentionally tests that `.agents/hooks/safety_gate.py` blocks `git fetch origin runner-reports` and allows `rg runner-reports AGENTS.md`; out of scope and preserved.

