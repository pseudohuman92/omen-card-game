# Goal: OMEN-MOBILE-EXPORT-001 — Mobile Export Presets (Android/iOS) & Unified Release Packaging

- **Goal ID:** `OMEN-MOBILE-EXPORT-001`
- **Status:** `Completed` (ready for merge; Wave 4A)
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

Add validated Android (APK/AAB) and iOS export presets to `Client/export_presets.cfg`, remove the redundant `macosx13.1` preset/SDK metadata, and add a local dry-run release-packaging validation script reading one authoritative version string (never deploy or alter `Scripts/deploy-ec2.sh` hardcoded host/key defaults).

## Acceptance Criteria

- [x] `Client/export_presets.cfg` defines clean Android and iOS presets and removes the duplicate `macosx13.1` preset/stale SDK metadata (`preset.4` Android APK, `preset.5` Android AAB, `preset.6` iOS; `addons/protobuf/test/*` excluded on all 7 presets; `window/handheld/orientation=4` sensor_landscape in `Client/project.godot`).
- [x] Local dry-run validation script (`Scripts/validate_release_exports.py` + `Scripts/test_validate_release_exports.py`) verifies export preset integrity and single-source version alignment (`0.1.0`) across client/packaging metadata.
- [x] `python3 -B -W error -m unittest discover -s Scripts -v` and Client headless suites pass locally.

## Local Verification (2026-12-11)

- `python3 -B -W error Scripts/validate_release_exports.py` → `OK: version=0.1.0 presets=7 android_apk=['Android (APK)'] android_aab=['Android (AAB)'] ios=['iOS']` (exit 0)
- `python3 -B -W error -m unittest discover -s Scripts -v` → `Ran 77 tests` — `OK` (0 failures, 0 errors, 0 skipped)
- `python3 .agents/scripts/goal_ctl.py verify OMEN-MOBILE-EXPORT-001 --cwd /tmp/omen-wt/omen-mobile-export-001` → `VERIFY_COMPLETE | goal=OMEN-MOBILE-EXPORT-001 | status=PASS | changed=4` (Python 77/77 + 11/11 Godot 4.7.2 headless suites: `regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`)
