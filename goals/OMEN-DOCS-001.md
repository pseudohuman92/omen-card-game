# Goal: OMEN-DOCS-001 — Repository Documentation Revision, Refactor & Reorganization

- **Goal ID:** `OMEN-DOCS-001`
- **Status:** `Ready for Merge` (Phase 1 audit + user-approved Phase 2 reorganization, revisions, alias updates, and local verification complete 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-docs-001`
- **Dependencies:** None (`OMEN-RULES-001` Comprehensive Rulebook and `OMEN-DOCS-002` Implementation Guide rewrite are already landed on base `1ac9a52dd929`)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for full repository documentation inventory)
- **Declared Write Prefixes:**
  - `README.md`
  - `Guides/` (excluding `Guides/omen_cards.json`, which triggers `pages.yml` deployment!)
  - `Lore/`
  - `Server/README.md` *(explicitly user-approved for Phase 2 modernization)*
  - `Server/docs/`
  - `Client/src/proto/README.md`
  - `Scripts/NATIVE_ART_TOOLS.md`
  - `.agents/skills/omen-spec-lookup/scripts/query_specs.py`
  - `goals/OMEN-DOCS-001.md`
- **Safety & Deployment Boundaries:** Never touch `Guides/omen_cards.json`, `Website/**`, or `Client/assets/**` (which trigger `.github/workflows/pages.yml`); preserve `AGENTS.md` (<8 KB), nested `AGENTS.md` files, `AGENTS_HISTORY.md`, `GOALS_HISTORY.md`, and latest approved design rulings verbatim without losing provenance.

## Scope & Standing Invariants

Audit, revise, deduplicate, and reorganize repository documentation across `README.md`, `Guides/`, `Guides/Implementation/`, `Guides/docs/`, `Guides/archive/`, `Lore/`, `Server/README.md`, and tooling READMEs so every authoritative spec has a single clear home, zero contradictory obsolete patches, accurate cross-links, and concise navigable structure.

- **Preserve authority & history:** Do not silently alter approved gameplay mechanics, card metadata, or settled user rulings while reorganizing; move superseded historical patches into clearly labeled archives rather than deleting provenance. Update `.agents/skills/omen-spec-lookup/scripts/query_specs.py` aliases if any `Guides/` paths move.

## Acceptance Criteria

- [x] Inventory all Markdown/text documentation files across the repository, mapping current authority, duplication, obsolete/superseded patches (especially in `Guides/Implementation/OMEN_Implementation_Guide.md` and `Guides/docs/`), broken internal links, and stale counts/instructions. *(Completed 2026-12-10; see Phase 1 Audit below.)*
- [x] Propose the target documentation directory layout, archive strategy, and canonical ownership map for explicit user approval before moving or deleting files. *(Explicitly approved by user for Phase 2, including `Server/README.md` modernization.)*
- [x] Revise, deduplicate, and reorganize approved documentation into the target layout, ensuring every doc matches current approved rules (Action + Fast supertype, retired Research/Graft, persistent Knowledge, local verification, per-goal branching, latest rulings) with zero broken relative links. *(Completed 2026-12-11: 6 historical docs moved via `git mv` to `Guides/archive/` + `Guides/archive/README.md`, new root `README.md`, modernized `Server/README.md`, revised 7 docs in-place, all 36+1 broken relative links fixed.)*
- [x] Update any script/skill path references (e.g., `query_specs.py` aliases, `Scripts/test_impact.py` if needed) and verify locally via link/reference audit + `python3 -B -W error -m unittest discover -s Scripts -v`. *(Completed 2026-12-11: `query_specs.py` updated with `rulebook` + 3 archived paths; 14/14 aliases pass; 0/184 broken relative links; 61/61 Python tests pass.)*

---

## Phase 1 Audit Summary (2026-12-10, base `1ac9a52dd929`)

### 1. Repository Inventory (69 non-`.agents`/non-`goals` `.md`/`.txt` files)
- **Protected / Out-of-Scope (48 files — untouched):**
  - Agent & goal control (9): `AGENTS.md`, `AGENTS_HISTORY.md`, `AGENTS_TIMINGS.md`, `AGENTS_TIMING_HISTORY.md`, `GOALS.md`, `GOALS_HISTORY.md`, `Server/AGENTS.md`, `Client/AGENTS.md`, `Server/src/main/proto/AGENTS.md`.
  - Deployment-trigger asset/site docs (9): `Client/assets/**` (7 files) and `Website/{DESIGN,README}.md` (2 files).
  - Vendored / dependency files (2): `Server/resources/protoc-26.1-win64/readme.txt`, `Scripts/native-art-tools-requirements.txt`.
  - Author-approved Canon Lore (28): `Lore/README.md`, `Lore/ancient-hidden-reality.md`, `Lore/conflict.md`, `Lore/factions/*.md` (10), `Lore/characters/*.md` (15) — preserve verbatim.
- **In-Scope Documentation (21 existing files + 1 missing root `README.md`; `Server/docs/` does not exist):**
  - **Missing:** Root `README.md` (no top-level project/docs index).
  - **Broken relative links (36 total):**
    - `Guides/OMEN_Rules_Reference.md` (4 broken links to `../Server/docs/RULES_ENGINE_GUIDE.md` — file was moved to `Guides/docs/RULES_ENGINE_GUIDE.md`).
    - `Guides/docs/RULES_ENGINE_GUIDE.md` (32 broken links to `../pom.xml` and `../src/main/java/com/visitor/...` — stale relative prefix from former `Server/docs/` location; must be `../../Server/...`).
  - **Stale / Duplicate / Superseded Docs:**
    - `Guides/OMEN_Rules_Reference.md` (477L): Claims no formal comprehensive rulebook exists (superseded by `Guides/OMEN_Comprehensive_Rulebook.md`), retains stale `Research`/`Graft` Java-runtime caveats, and has 4 broken links.
    - `Guides/OMEN_Card_Text_Conventions.md` (473L): Stale catalogue count (`227 records` vs authoritative `257` cards in `Guides/omen_cards.json`) and active-looking `Research` (3) / `Graft` (13) references.
    - `Guides/design_ideas.md` (247L) & `Guides/multicolor_design_ideas.md` (223L): Minor unmarked `Research`/`Graft` mentions in backlog text.
    - `Guides/docs/RULES_ENGINE_GUIDE.md` (386L): Calls the game `Visitor`, cites old commit `dcdd267c` and retired protobuf submodule, and has 32 broken links.
    - `Guides/docs/STRAIN_IMPLEMENTATION.md` (36L): Superseded provisional Green/Strain notes describing retired `Graft` mechanic.
    - `Guides/docs/UNIFIED_EVENT_ABILITIES_BASELINE.md` (347L) & `Guides/docs/UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md` (684L): Point-in-time `OMEN-EVENT-001` audit snapshots (commit `04a11dd1`, stale `runner-reports`/CI notes and old card counts).
    - `Guides/COMPLETED.md` (100L), `Guides/TODO.md` (3L), `Guides/OMEN_Card_Artwork_Status.txt` (66L): Pre-`GOALS.md` checklists and stale static art snapshot (`228` cards; superseded by `Scripts/artwork_audit.py`).
    - `Scripts/NATIVE_ART_TOOLS.md` (34L): Cites retired `runner-reports` evidence directories instead of local `xvfb-run -a` captures.
    - `Server/README.md` (62L, *currently outside declared write prefixes*): Titled `# Visitor: the Card Game`, cites `mvn jetty:run`, `protobuf-js`, wrong `scripts/deploy-ec2.sh` casing.
    - `Server/src/main/java/com/visitor/Notes.txt` (5L, *outside declared write prefixes*): Legacy `addEnterPlayEffect` scratchpad.
  - **Current & Clean:** `Guides/OMEN_Comprehensive_Rulebook.md` (689L, `OMEN-RULES-001`), `Guides/Implementation/OMEN_Implementation_Guide.md` (293L, rewritten 2026-12-10 by `OMEN-DOCS-002`; check 1 CI/runner mention), `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (132L), `Guides/docs/MATCH_EXECUTION.md` (94L), `Guides/docs/MATCH_REPLAY_LOG.md` (12L), `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md` (288L), `Client/src/proto/README.md` (23L), `Server/src/main/proto/README.md` (3L).
  - **`query_specs.py` Aliases (13):** Missing `rulebook` alias for `Guides/OMEN_Comprehensive_Rulebook.md`; `strain`, `event-baseline`, and `event-callsites` will be updated if archived.

---

## Phase 2 Proposal — Target Layout, Archive Strategy & Ownership Map (Awaiting User Approval)

### Proposed Target Directory Layout
Preserve all 6 canonical `Guides/` paths hardcoded in `AGENTS.md` and `.agents/` so agent instructions never break; centralize superseded historical snapshots in `Guides/archive/` (zero deletion of provenance); add a concise root `README.md`.

```text
README.md                                          [NEW] Concise repo overview, architecture, local build/test & doc map
Guides/
  omen_cards.json                                  [KEEP / UNTOUCHED] Authoritative 257-card database (pages.yml trigger)
  OMEN_Comprehensive_Rulebook.md                   [KEEP] Authoritative numbered rules specification (257 cards)
  OMEN_Rules_Reference.md                          [REVISE] Quick engine-grounded designer reference; defer to Rulebook; fix 4 links; remove stale Research/Graft caveats
  OMEN_Card_Text_Conventions.md                    [REVISE] Authoritative templating guide; update 227->257 count; mark Research/Graft retired
  OMEN_Visual_Aesthetic_Guidelines.md              [KEEP] Authoritative visual & faction aesthetic guide
  design_ideas.md                                  [REVISE] Design backlog; label retired Research/Graft history clearly
  multicolor_design_ideas.md                       [REVISE] Multicolor proposals; label retired terms clearly
  Implementation/
    OMEN_Implementation_Guide.md                   [KEEP / MINOR CHECK] Current-state implementation guide (rewritten 2026-12-10)
  docs/
    RULES_ENGINE_GUIDE.md                          [REVISE] Update Visitor->OMEN, remove submodule note, fix all 32 Server/ links
    MATCH_EXECUTION.md                             [KEEP] MatchExecutor & effect-ordering specification
    MATCH_REPLAY_LOG.md                            [KEEP] Post-match JSONL replay format
    UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md [KEEP] Active OMEN-EVENT-001 architecture guide
  archive/                                         [NEW] Clearly labeled historical archive (README banner; zero deleted provenance)
    README.md                                      [NEW] Archive index explaining provenance & current replacements
    COMPLETED.md                                   [MOVE from Guides/COMPLETED.md] Pre-GOALS.md checklist
    TODO.md                                        [MOVE from Guides/TODO.md] Obsolete 1-line UI stub
    OMEN_Card_Artwork_Status.txt                   [MOVE from Guides/OMEN_Card_Artwork_Status.txt] Pre-audit 228-card art snapshot
    STRAIN_IMPLEMENTATION.md                       [MOVE from Guides/docs/STRAIN_IMPLEMENTATION.md] Superseded pre-rulebook Strain/Graft notes
    UNIFIED_EVENT_ABILITIES_BASELINE.md            [MOVE from Guides/docs/UNIFIED_EVENT_ABILITIES_BASELINE.md] Historical EVENT-001 audit snapshot
    UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md  [MOVE from Guides/docs/UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md] Historical EVENT-001 call-site snapshot
Lore/                                              [KEEP / UNTOUCHED] Author-approved 2026-12-07 narrative canon (linked from root README.md)
Client/src/proto/README.md                         [KEEP] Godot protobuf regeneration instructions
Server/src/main/proto/README.md                    [KEEP] Authoritative protobuf schema source note
Scripts/NATIVE_ART_TOOLS.md                        [REVISE] Replace retired runner-reports reference with local xvfb-run -a capture path
```

### Canonical Ownership Map
| Domain | Single Authoritative Source | Companion / Derived Docs |
| --- | --- | --- |
| Card metadata, stats, text, IDs | `Guides/omen_cards.json` | `Guides/OMEN_Card_Text_Conventions.md` |
| Gameplay rules & timing | `Guides/OMEN_Comprehensive_Rulebook.md` | `Guides/OMEN_Rules_Reference.md` (engine-grounded quick reference) |
| Server/Client architecture & verification | `Guides/Implementation/OMEN_Implementation_Guide.md` | `Guides/docs/{RULES_ENGINE_GUIDE,MATCH_EXECUTION,MATCH_REPLAY_LOG,UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE}.md` |
| Visual & faction art direction | `Guides/OMEN_Visual_Aesthetic_Guidelines.md` | `Scripts/NATIVE_ART_TOOLS.md` |
| Design backlog & proposals | `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md` | — |
| Narrative canon | `Lore/README.md` (`Lore/**`) | — |
| Protocol schemas | `Server/src/main/proto/README.md` | `Client/src/proto/README.md` |
| Active goals & work history | `GOALS.md`, `goals/*.md` | `GOALS_HISTORY.md`, `Guides/archive/*` |

### Approved Phase 2 Decisions (2026-12-11)
1. **Approved target layout & `Guides/archive/` moves:** 6 historical docs moved via `git mv` with zero deletions (`COMPLETED.md`, `TODO.md`, `OMEN_Card_Artwork_Status.txt`, `STRAIN_IMPLEMENTATION.md`, `UNIFIED_EVENT_ABILITIES_BASELINE.md`, `UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md`), `Guides/archive/README.md` added, concise root `README.md` created, and `query_specs.py` updated with `rulebook` alias + 3 archived paths.
2. **Approved write-prefix expansion for `Server/README.md`:** Modernized from legacy `# Visitor: the Card Game` to current OMEN Server build/test/protocol/WSS/EC2 helper documentation.

## Local Verification Log
- **Phase 1 (2026-12-10):** `python3 -B -W error -m unittest discover -s Scripts -v` — PASS (61/61 tests in 1.52s).
- **Phase 2 (2026-12-11):**
  - Relative-link audit across 50 in-scope Markdown docs (`README.md`, `Server/README.md`, `Scripts/NATIVE_ART_TOOLS.md`, `Client/src/proto/README.md`, `Server/src/main/proto/README.md`, `Guides/**/*.md`, `Lore/**/*.md`) — PASS (`184` relative links checked, `0` broken).
  - `.agents/skills/omen-spec-lookup/scripts/query_specs.py toc <alias> --max-depth 1` across all 14 aliases (`rulebook`, `rules`, `conventions`, `impl`, `design`, `multicolor`, `visual`, `event`, `event-baseline`, `event-callsites`, `engine`, `match`, `replay`, `strain`) — PASS (`14/14` aliases resolved cleanly).
  - `python3 -B -W error -m unittest discover -s Scripts -v` — PASS (`61/61` tests in 1.58s).

