# Goal: OMEN-DOCS-003 — Authoritative Spec, Rulebook & Repo Documentation Sync (272-Card / Wave 9)

- **Goal ID:** `OMEN-DOCS-003`
- **Status:** `Verified Locally (Ready for Coordinator Merge)` (completed & locally verified 2026-12-11 on `work/omen-docs-003`)
- **Priority:** `P2`
- **Branch:** `work/omen-docs-003`
- **Dependencies:** `OMEN-BO3-001` (done), `OMEN-RUNS-001` (done), `OMEN-EMOTES-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `README.md`
  - `CHANGELOG.md`
  - `CONTRIBUTING.md`
  - `Guides/README.md`
  - `Guides/OMEN_Comprehensive_Rulebook.md`
  - `Guides/Implementation/OMEN_Implementation_Guide.md`
  - `Guides/OMEN_Card_Text_Conventions.md`
  - `Guides/OMEN_Color_Pie.md`
  - `Guides/OMEN_Rules_Reference.md`
  - `Client/README.md`
  - `Scripts/README.md`
  - `Scripts/test_docs_coherence.py`
  - `goals/OMEN-DOCS-003.md`
- **Conflicts With (Serialize):** Disjoint from `Server/`, `Client/src/`, `Website/`, `Card Art/`, `Guides/omen_cards.json`, `Lore/`.

## Scope & Standing Invariants

Eliminate all stale `257`-card counts and pre-Set-2/pre-Wave-9 drift across authoritative specs and repository entry points:
1. Sync exact `272`-card metrics (`205 base` + `67 set2`; `239` deck-buildable + `33` generated-only) and approved mechanics (`BALANCE-002` alt-win `14`/`15`, `Shrapnel N`, `Displace`/`Lien`/`Lockdown`, `OMEN-BO3-001`, `OMEN-RANK-001`, `OMEN-RUNS-001`, `OMEN-THEMES-001`, `OMEN-EMOTES-001`, `Website/`) across `README.md`, `Guides/OMEN_Comprehensive_Rulebook.md`, `Guides/Implementation/OMEN_Implementation_Guide.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/OMEN_Color_Pie.md`, and `Guides/OMEN_Rules_Reference.md`.
2. Author missing navigation & contributor indexes: `Guides/README.md` (indexing all files under `Guides/` & `Guides/docs/`), `Client/README.md`, `Scripts/README.md`, `CONTRIBUTING.md`, and `CHANGELOG.md`.
3. Add `Scripts/test_docs_coherence.py` asserting zero broken relative Markdown links, catalog card count parity against `Guides/omen_cards.json`, and zero outdated pre-`BALANCE-002` threshold contradictions.

## Acceptance Criteria

- [x] Zero stale `257`-card counts or pre-`BALANCE-002` threshold contradictions remain in `README.md` or active `Guides/` specs. *(Verified against live `Guides/omen_cards.json`: `272` total = `205 base` + `67 set2`; `239` deck-buildable + `33` generated-only [`26` Transform destinations, `5` Infrastructure Assets, `base.Bat`, `base.Zombie`]; `107` Units, `78` Actions, `51` Assets, `36` Tomes; `40` `Fast`; `24` structured keywords [`7` numbered incl. `Shrapnel`, `17` presence-based]; alt-win thresholds `5{A}`/`5{H}`, `14` soul, `15` assault; fixed 8 stale `Turns.java`/`Combat.java`/`Event.java` links in `Guides/OMEN_Rules_Reference.md`.)*
- [x] `OMEN_Comprehensive_Rulebook.md` and `OMEN_Implementation_Guide.md` accurately document Set 2, `Shrapnel`/`Displace`/`Lien`/`Lockdown`, Bo3, Ranked, Runs, Themes, Emotes, and `Website/`. *(Added `§801.7` `Shrapnel N`, `§803.2–§803.5` `Displace N`/`Lien N`/`Lockdown N`/`Impulse`, `§704.2`–`§704.3` `§13.14` Shield rulings, `§1304` `OMEN-BO3-001` [`BO3-1A`, `BO3-2`, `BO3-3A`, `BO3-4A`], `§1305` `OMEN-RUNS-001` [`RUN-1B`] & `OMEN-RANK-001` [`RANK-1A`], updated Glossary, and synced `OMEN_Implementation_Guide.md` to `OMEN-ENGINE-003`, `OMEN-DB-001`, `OMEN-SEC-001`, `OMEN-NET-001`, `OMEN-PROTO-003`, `OMEN-THEMES-001`, `OMEN-EMOTES-001`, and `Website/`.)*
- [x] `Guides/README.md`, `Client/README.md`, `Scripts/README.md`, `CONTRIBUTING.md`, and `CHANGELOG.md` created with zero broken Markdown links, guarded by passing `Scripts/test_docs_coherence.py` and full Python unit tests. *(All 29 `Guides/docs/*.md` files indexed in `Guides/README.md`, all `Scripts/` files indexed in `Scripts/README.md`, 12 new unit/guard tests added in `Scripts/test_docs_coherence.py`.)*

## Local Verification Log (2026-12-11)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-docs-003` → **PASS** (`90/90` tests, `0` failures, `0` errors, `0` skipped — includes `12/12` in `Scripts/test_docs_coherence.py`)
- `python3 .agents/scripts/goal_ctl.py verify OMEN-DOCS-003 --cwd /tmp/omen-wt/omen-docs-003` → **PASS** (`VERIFY_COMPLETE | goal=OMEN-DOCS-003 | status=PASS | changed=12`):
  - `python(test_*.py)`: `90/90` passed (`0` failures, `0` errors, `0` skipped)
  - `client` (all `11/11` headless suites: `regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`): **PASS**
  - `deploy_triggers`: none (`[]`)
