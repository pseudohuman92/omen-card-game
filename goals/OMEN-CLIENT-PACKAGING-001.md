# Goal: OMEN-CLIENT-PACKAGING-001 — Export Preset Fixes, Web/Mobile Ergonomics & 27.3 MB Asset Slimming

- **Goal ID:** `OMEN-CLIENT-PACKAGING-001`
- **Status:** `Approved / Queued (Wave 14C — Final Release Gate)` (approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-client-packaging-001`
- **Dependencies:** `OMEN-ART-005`, `OMEN-VISUAL-QA-001`, `OMEN-CLIENT-UX-002`, `OMEN-A11Y-001`, `OMEN-I18N-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/export_presets.cfg`
  - `Client/project.godot`
  - `Client/assets/`
  - `Client/src/`
  - `Scripts/validate_release_exports.py`
  - `Scripts/test_validate_release_exports.py`
  - `Server/pom.xml`
  - `.github/workflows/desktop-exports.yml`
  - `.github/workflows/desktop-native-smoke.yml`
  - `.github/workflows/pages.yml`
  - `goals/OMEN-CLIENT-PACKAGING-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/assets/`, `Client/export_presets.cfg`, `.github/workflows/`, or `Server/pom.xml`. *(Never touch `Scripts/deploy-*.sh` or run live deployments; `desktop-exports.yml` & `desktop-native-smoke.yml` stay `workflow_dispatch`-only; `pages.yml` is explicitly user-authorized on 2026-12-11 for automatic `push` to `main` on GitHub-hosted runners.)*

## Scope & Standing Invariants

1. **Export Preset Integrity & Web/itch.io Ergonomics:** Fix `Client/export_presets.cfg` so all presets (Web, Windows, macOS, Linux, Android, iOS) unify `include_filter="*.deck,*.json"`, enable `html/experimental_virtual_keyboard=true` on Web, configure Mobile/Web compatibility renderer fallback cleanly, and synchronize one authoritative release version across `Server/pom.xml`, `Client/project.godot`, `export_presets.cfg`, and `desktop-exports.yml`.
2. **Dead Font, Back & Script Pruning (~27 MB savings):** Safely audit and prune the 93 unreferenced fonts (`15.45 MB`), 6 unreferenced legacy `Visitor` card backs (`11.45 MB`), and 4 dead `Client/src/` files (`Hover.gd`, `MouseDetector.gd`, `TurnArrow.gd`, `CardArtLoading.tscn`). *(Legacy `Card Art/test/`, `Spell` placeholders, and `Nameplates/Spell/` are already cleaned by `OMEN-ART-005`.)*
3. **Final Release Validation & Visual Refresh:** Invoke `Scripts/validate_release_exports.py` in `desktop-exports.yml`, expand `desktop-native-smoke.yml` with graphical `xvfb-run` + Web preset checks (all `workflow_dispatch`-only, zero `upload-artifact`), and re-run `run_quiet_tests.py visual` covering all Wave 12–14 screens (`Codex`, `History/Replay`, `Analytics`, `Quests`, `Puzzles`, `A11Y`, `I18N`).
4. **Automatic OMEN Website Deployment on GitHub-Hosted Runners (`.github/workflows/pages.yml`):** Switch `.github/workflows/pages.yml` from `[self-hosted, linux, omen-local]` to GitHub-hosted runners (`ubuntu-latest`) and enable automatic deployment on `push` to `main` (scoped cleanly to website/card/art/asset paths plus `workflow_dispatch` for manual runs), preserving SHA-256 `git init --object-format=sha256` checkout, `Website/check-site.py`, Playwright `Website/smoke-test.cjs`, and `upload-pages-artifact@v3` + `deploy-pages@v4` (and updating `AGENTS.md` / `Scripts/test_parallel_agent_infra.py` if any test asserts `pages.yml` is `workflow_dispatch`-only).

## Acceptance Criteria

- [ ] Every preset in `Client/export_presets.cfg` passes `Scripts/validate_release_exports.py` with `*.deck,*.json`, Web virtual keyboard enabled, and unified version metadata.
- [ ] Confirmed dead fonts, legacy card backs, and 4 dead scripts removed (`>25 MB` reduction, `client_asset_audit.py` clean).
- [ ] `.github/workflows/pages.yml` runs on GitHub-hosted `ubuntu-latest` runners automatically on `push` to `main` (plus `workflow_dispatch`) with SHA-256 checkout, `Website/check-site.py`, `Website/smoke-test.cjs`, and `upload-pages-artifact@v3` + `deploy-pages@v4`.
- [ ] Final `run_quiet_tests.py visual` sweep, Client headless suites, Server, and Python verification suites pass locally.
