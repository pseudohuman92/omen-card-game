# Goal: OMEN-DOCS-003 — Authoritative Spec, Rulebook & Repo Documentation Sync (272-Card / Wave 9)

- **Goal ID:** `OMEN-DOCS-003`
- **Status:** `Active (Wave 10A)` (approved by user 2026-12-11)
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

- [ ] Zero stale `257`-card counts or pre-`BALANCE-002` threshold contradictions remain in `README.md` or active `Guides/` specs.
- [ ] `OMEN_Comprehensive_Rulebook.md` and `OMEN_Implementation_Guide.md` accurately document Set 2, `Shrapnel`/`Displace`/`Lien`/`Lockdown`, Bo3, Ranked, Runs, Themes, Emotes, and `Website/`.
- [ ] `Guides/README.md`, `Client/README.md`, `Scripts/README.md`, `CONTRIBUTING.md`, and `CHANGELOG.md` created with zero broken Markdown links, guarded by passing `Scripts/test_docs_coherence.py` and full Python unit tests.
