# Goal: OMEN-CLIENT-HYGIENE-001 — Client Asset Bloat, Orphan `.tmp`/Fixture Cleanup & `Action` Nameplate

- **Goal ID:** `OMEN-CLIENT-HYGIENE-001`
- **Status:** `Planned` (Wave 3B; P2 client hygiene — run before `OMEN-CLIENT-UI-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-client-hygiene-001`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Client/src/`
  - `Client/assets/`
  - `Client/project.godot`
  - `Client/export_presets.cfg`
  - `Client/addons/protobuf/test/`
  - `goals/OMEN-CLIENT-HYGIENE-001.md`
- **Conflicts With (Serialize):** `OMEN-CLIENT-UI-001`, `OMEN-CLIENT-UX-001`, `OMEN-MOBILE-EXPORT-001`. Disjoint from `Server/`, `Website/`, `Guides/`, `.github/`.
- **Deployment Trigger:** Touches `Client/assets/**` (`pages.yml` trigger) — requires explicit user approval before merging to `main`.

## Scope & Standing Invariants

Clean up client repository hygiene before `OMEN-CLIENT-UI-001` audits and rethemes the UI:
1. Delete the 4 tracked `.tmp` files (`Client/src/maiF387.tmp`, `Client/src/DeckBuilder/{ColE8E0,Dec275,DecB38B}.tmp`).
2. Exclude `addons/protobuf/test/**` (190 `.v2ref`/`.v3ref` fixtures) from exports or remove unused addon test fixtures safely.
3. Audit & prune confirmed-dead assets under `Client/assets/` (95.6 MB / 334 unreferenced images per `Scripts/client_asset_audit.py`), preserving all dynamically loaded paths and `5:7` / `1:1` dimensions.
4. Resolve `missing_nameplate_types: ["Action"]` and clean legacy `Spell`/`Ritual`/`Cantrip` branching in `CardScript.gd` while updating `Client/project.godot` (`config/name`) to OMEN.

## Acceptance Criteria

- [ ] Zero `.tmp` files remain under `Client/`.
- [ ] `Scripts/client_asset_audit.py` reports `missing_nameplate_types: []` and materially reduced unused asset count/bytes without breaking any card or UI rendering.
- [ ] `Client/project.godot` reflects OMEN branding and exports exclude addon test fixtures.
- [ ] Godot headless + `xvfb-run -a` client suites (11/11) and `Scripts/` Python tests pass locally; viewport captures inspected before requesting merge approval.
