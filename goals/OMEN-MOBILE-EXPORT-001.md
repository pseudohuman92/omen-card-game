# Goal: OMEN-MOBILE-EXPORT-001 — Mobile Export Presets (Android/iOS) & Unified Release Packaging

- **Goal ID:** `OMEN-MOBILE-EXPORT-001`
- **Status:** `Planned` (Wave 4B; P3 — unblocks physical device check for `OMEN-CLIENT-TOUCH-001`)
- **Priority:** `P3`
- **Branch:** `work/omen-mobile-export-001`
- **Dependencies:** `OMEN-CLIENT-HYGIENE-001`
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Client/export_presets.cfg`
  - `Client/project.godot`
  - `Scripts/` (excluding `Scripts/deploy-ec2.sh` host/key defaults)
  - `goals/OMEN-MOBILE-EXPORT-001.md`
- **Conflicts With (Serialize):** `OMEN-CLIENT-HYGIENE-001` (`export_presets.cfg`, `project.godot`). Disjoint from `Server/`, `Client/src/`, `Client/assets/`, `Guides/`.

## Scope & Standing Invariants

Add validated Android (APK/AAB) and iOS export presets to `Client/export_presets.cfg`, remove the redundant `macosx13.1` preset, and add a local dry-run release-packaging validation script reading one authoritative version string (never deploy or alter `Scripts/deploy-ec2.sh` hardcoded host/key defaults).

## Acceptance Criteria

- [ ] `Client/export_presets.cfg` defines clean Android and iOS presets and removes the duplicate `macosx13.1` preset.
- [ ] Local dry-run validation script verifies export preset integrity and single-source version alignment across client/packaging metadata.
- [ ] `python3 -B -W error -m unittest discover -s Scripts -v` and Client headless suites pass locally.
