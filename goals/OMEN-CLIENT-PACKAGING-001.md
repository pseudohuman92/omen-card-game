# Goal: OMEN-CLIENT-PACKAGING-001 — Export Preset Fixes, Web/Mobile Ergonomics & 27.3 MB Asset Slimming

- **Goal ID:** `OMEN-CLIENT-PACKAGING-001`
- **Status:** `Approved / Queued (Wave 12B)` (approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-client-packaging-001`
- **Dependencies:** `OMEN-ART-005`, `OMEN-CLIENT-UX-002`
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
  - `goals/OMEN-CLIENT-PACKAGING-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/assets/`, `Client/export_presets.cfg`, or `Server/pom.xml`. *(Never touch `Scripts/deploy-*.sh` or run live deployments; workflows stay `workflow_dispatch`-only.)*

## Scope & Standing Invariants

1. **Export Preset Integrity:** Fix `Client/export_presets.cfg` so all presets (Web, Windows, macOS, Linux, Android, iOS) unify `include_filter="*.deck,*.json"`, enable `html/experimental_virtual_keyboard=true` on Web, configure Mobile/Web compatibility renderer fallback cleanly, and synchronize one authoritative release version across `Server/pom.xml`, `Client/project.godot`, `export_presets.cfg`, and `desktop-exports.yml`.
2. **Dead Asset & Script Pruning (~27.3 MB savings):** Safely audit and prune the 93 unreferenced fonts (`15.45 MB`), 6 unreferenced legacy `Visitor` card backs (`11.45 MB`), 16 legacy `Nameplates/Spell/*.png` (`386 KB`), and 4 dead `Client/src/` files (`Hover.gd`, `MouseDetector.gd`, `TurnArrow.gd`, `CardArtLoading.tscn`).
3. **Export Validation Wiring:** Invoke `Scripts/validate_release_exports.py` in `desktop-exports.yml` and expand `desktop-native-smoke.yml` with graphical `xvfb-run` + Web preset checks (all `workflow_dispatch`-only, zero `upload-artifact`).

## Acceptance Criteria

- [ ] Every preset in `Client/export_presets.cfg` passes `Scripts/validate_release_exports.py` with `*.deck,*.json`, mobile virtual keyboard enabled, and unified version metadata.
- [ ] Confirmed dead fonts/backs/`Nameplates/Spell/` and 4 dead scripts removed (`>25 MB` reduction, `client_asset_audit.py` clean).
- [ ] Full Client headless + `xvfb-run -a`, Server, and Python verification suites pass locally.
