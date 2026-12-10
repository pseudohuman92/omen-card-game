# Goal: OMEN-AUDIT-001 — Repository Analysis & Goal Proposal

- **Goal ID:** `OMEN-AUDIT-001`
- **Status:** `Awaiting User Review` (read-only analysis & roadmap proposal completed 2026-12-10; criteria 1–3 verified, criterion 4 awaits explicit user approval before registering any proposed goals in `GOALS.md`)
- **Priority:** `P1` (Wave 2 in `GOALS.md`; originally registered P2)
- **Branch:** `work/omen-audit-001`
- **Base `main` SHA:** `68022bb2b804`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for wide read-only scans)
- **Declared Write Prefixes:**
  - `goals/OMEN-AUDIT-001.md`
  - `GOALS.md` (only upon explicit user approval of proposed goals — NOT touched during this audit)
- **Parallelism:** Read-only across the repository; fully disjoint from active Server/Client/Art implementation goals and safe to run in parallel with any wave.

## Scope & Standing Invariants

Conduct a thorough, evidence-backed read-only audit of the entire OMEN repository (`Server/`, `Client/`, `Server/src/main/proto/`, `Scripts/`, `Guides/`, `Website/`, `Card Art/`, `.agents/`, `.github/`) to uncover technical debt, missing gameplay/UX/tooling capabilities, reliability/security/performance gaps, and high-leverage improvements not already covered by `GOALS.md`, then synthesize a prioritized set of concrete proposed goals for user review.

- **Non-negotiable invariants:**
  - Read-only analysis — do not modify production code, assets, or deployment configs during this goal.
  - Cross-check all existing goals in `GOALS.md` and `goals/*.md` so proposed goals are genuinely net-new (or explicitly flag consolidations/splits of existing goals).
  - Never register proposed goals as active/authorized without explicit user approval; present rationale, priority, dependencies, write prefixes, and effort/impact trade-offs clearly.

## Acceptance Criteria

- [x] Audit all major subsystems (`Server/`, `Client/`, `proto/`, `Scripts/`, `Guides/`, `Website/`, `Card Art/`, `.agents/`, `.github/`) using targeted deterministic scans, citing exact file paths and concrete evidence for every finding.
- [x] Cross-reference findings against `GOALS.md`, `goals/*.md`, and `GOALS_HISTORY.md` to filter out already-tracked work and identify true gaps, risk areas, and high-ROI opportunities.
- [x] Produce a structured, prioritized list of suggested goals (each with proposed Goal ID, Priority, Problem/Evidence, Scope, Dependencies, Write Prefixes, Acceptance Criteria, and Parallelism fit) in `goals/OMEN-AUDIT-001.md` (and a concise summary for the user).
- [ ] Present the proposed goals to the user for approval before adding any approved items to `GOALS.md`. *(Escalated to Coordinator / user for review.)*

---

## 1. Subsystem Audit Summary (2026-12-10, Base `68022bb2b804`)

| Subsystem | Scale | Key Verified Findings (Net-New / Unowned) |
| :--- | :--- | :--- |
| **`Server/`** | 744 files (708 `.java`, 107 test classes / 909 `@Test` methods; 257/257 `base.*` cards) | 1. **Confirmed spec-vs-code bugs (`OMEN_Implementation_Guide.md` §8.2):** `Turns.java:93-110` runs `Player.newTurn()` before Aegis Asset Transform (`CitadelConstructionSite`); `Card.Keyword` (`Card.java:1082-1089`) lacks `Retaliate` enum; retired `Research`/`Graft` runtime hooks remain active in `Card.java:114, 323-327, 619, 702, 766-767, 1079-1088`.<br>2. **Constructed deck legality gap:** `GameServer.java:448-484` passes PvP and vs-AI decks straight to `new Player(...)` with no minimum size, max-copy, or `token.*` checks; invalid IDs throw uncaught `IllegalArgumentException` during match pairing rather than rejecting at queue entry.<br>3. **Draft heap leak:** `GameServer.java:47` (`drafts` map) inserts at L394/L410 and has **0** `drafts.remove(...)` calls.<br>4. **Observability/ops:** 35 raw `System.out`/`System.err`/`printStackTrace` calls (`Draft.java` 15, `GameServer.java` 9, `Turns.java:16`, etc.); zero `/health` endpoint; zero graceful shutdown drain; zero server-side persistence. |
| **`Client/`** | 1,402 files (100 `.gd`, 400 `.png`, 432 `.import`, 190 protobuf `.v2ref`/`.v3ref` fixtures) | 1. **Broken/legacy starter decks (`Client/decks/`):** `Purple Deck.deck` references nonexistent `base.Baiter` and retired color name; `Yellow Deck.deck` references nonexistent `base.Reassembler`; `New Deck.deck` has 21 cards; Blue/Green/Black have no starter decks.<br>2. **Missing player QoL:** `Options.gd` is 9 lines with zero `user://` persistence (no audio/display/gameplay settings UI); **0** in-match action/combat log; **0** decklist clipboard import/export.<br>3. **Repo/asset hygiene:** 4 committed `.tmp` files (`Client/src/maiF387.tmp`, `Client/src/DeckBuilder/{ColE8E0,Dec275,DecB38B}.tmp`); `Client/assets/` is 95.6 MB across 407 images with 334 having no literal code reference (`client_asset_audit.py`); `client_asset_audit.py` flags `"missing_nameplate_types": ["Action"]` while `CardScript.gd:318-321` still branches on `Spell`/`Ritual`/`Cantrip`; `Client/addons/protobuf/test/` bundles 190 test fixtures; `project.godot` still uses `config/name="visitor-godot-client"`.<br>4. **Mobile export gap:** `export_presets.cfg` has no Android/iOS preset despite `OMEN-CLIENT-TOUCH-001` and duplicates macOS (`macOS`, `macosx13.1`). |
| **`Server/src/main/proto/`** | 5 `.proto` files (62 messages, 5 enums) | Wire schema is clean and synchronized; `Types.proto` retains legacy field names (`Energy`, `Loyalty`) that must stay wire-compatible (covered by `PROTO-002`/`PROTO-003` when evolving protocol). No private-lobby or spectator message contracts exist yet. |
| **`Scripts/` & `.agents/`** | 19 files in `Scripts/`; 12 files in `.agents/` | Local verification tooling (`goal_ctl.py`, `run_quiet_tests.py`, `test_impact.py`, `artwork_audit.py`, `client_asset_audit.py`) is clean and tested (61/61 Python tests pass). `Scripts/publish_protocol_report.py` is dead code from retired `runner-reports` CI. |
| **`.github/workflows/`** | 12 workflow `.yml` files | **11 of 12 workflows** still contain **57 `runner-reports` references** (`client-tests.yml` 937L/13 refs, `server-tests.yml` 467L/9 refs, `native-art-tools.yml` 7, `integration-tests.yml` 6, `generate-protocol-bindings.yml` 5, `catalogue-validation.yml` 4, `verify-environment.yml` 4, `protocol-schema.yml` 3, `desktop-exports.yml` 2, `desktop-native-smoke.yml` 2, `pages.yml` 2) despite global retirement of `runner-reports` in `AGENTS.md` §3; 7 workflows still trigger on every `push`. |
| **`Website/`** | 35 files (20 `.html`, 4 `.css`, 3 `.js`, 3 `.py`) | `Website/rules.html:30` still says *"Adapt and Harvest require implementation confirmation"* (stale post-`OMEN-CARDS-001`); `Website/app.js` references `Visitor%20-%20...` placeholder paths; `Website/index.html` hardcodes `v0.1.0-prerelease` download links (342.2 MB macOS ZIP); `Website/check-site.py` has no automated drift check against `Guides/omen_cards.json`. (`Website/sync-art.py` Drive removal is already tracked by `OMEN-ART-001`.) |
| **`Card Art/`** | 276 files (`base/`: 259 PNG, `placeholders/`: 8 PNG, `token/`: 3 PNG, `test/`: 6 legacy JPG) | Exact-duplicate check passes (0 duplicates); `Card Art/test/` holds 6 legacy `.jpg` files; quality/dimension inspection and regeneration are already tracked by `OMEN-ART-002`, and distribution migration is tracked by `OMEN-ART-001`. |
| **`Guides/` & `Lore/`** | 17 files in `Guides/`, 28 files in `Lore/` | `OMEN_Implementation_Guide.md` was freshly rewritten (`OMEN-DOCS-002`). Remaining deduplication/reorganization is tracked by `OMEN-DOCS-001`, and numbered rulebook authoring is tracked by `OMEN-RULES-001`. |

### Cross-Reference Filter (Already Tracked — Excluded from Net-New Proposals)
- **Engine/Event/Protocol:** `OMEN-EVENT-001` (staged transactions), `OMEN-ENGINE-002` (deterministic replay), `OMEN-ENGINE-003` (full rules-engine refactor & card-authoring primitives), `OMEN-PROTO-002` (decision prompt correlation), `OMEN-PROTO-003` (delta sync), `OMEN-REVEAL-001` (revealed-card visibility), `OMEN-REPLAY-RECOVERY-001` (deferred crash recovery).
- **Client/Art/Audio/Tutorial:** `OMEN-CLIENT-TOUCH-001` (mobile touch), `OMEN-CLIENT-UI-001` (UI theme/layout overhaul), `OMEN-ART-001` (repo-backed art download), `OMEN-ART-002` (art inspection/regeneration), `OMEN-TUTORIAL-001` (server-backed tutorial design), `OMEN-AUDIO-001` (SFX design).
- **QA/Docs/AI/Sec/Infra:** `OMEN-QA-002` (selective suites), `OMEN-QA-003` (interactive playtest), `OMEN-DOCS-001` (docs reorg), `OMEN-RULES-001` (rulebook), `OMEN-AI-001`/`002` (simulations/AI), `OMEN-SEC-001` (deferred auth), `OMEN-NET-001` (load/resilience), `OMEN-INFRA-001` (build/dependency modernization).

---

## 2. Prioritized Proposed Goals (Awaiting User Approval)

### Proposal 1: `OMEN-ENGINE-004` — Spec-vs-Code Rules Parity Fixes (`CitadelConstructionSite`, `Retaliate`, Retired Hooks)
- **Priority:** `P1` (High impact, low-to-medium effort — closes verified gameplay bugs before Wave 3 refactors)
- **Problem / Evidence:**
  - `Guides/Implementation/OMEN_Implementation_Guide.md` §8.2 & `Server/src/main/java/com/visitor/game/parts/Turns.java:93-110`: `newTurn()` runs `Player.newTurn()` (resource/Shield refresh) → `repayDebtAtTurnStart()` → `draw()` → `processBeginEvents()`, while `CitadelConstructionSite` listens to `Turn_Start` inside `processBeginEvents()`. `OMEN_Rules_Reference.md` requires Aegis Asset Transform *before* resource/Shield refresh so a newly transformed `The Iron Citadel` triggers in that same turn's start-of-turn phase.
  - `Server/src/main/java/com/visitor/card/Card.java:1082-1089`: `Card.Keyword` does not declare `Retaliate`, even though `Guides/omen_cards.json` and `OMEN_Rules_Reference.md` define `Retaliate: 1` as a structured keyword on `base.SecurityOfficer` and `base.AegisMarshal`.
  - `Server/src/main/java/com/visitor/card/Card.java:114, 213, 323-327, 619, 702, 766-767, 1079, 1084, 1088`: retired `Research` and `Graft` hooks still run on cards with 0 catalogue usage.
- **Scope:** Fix Aegis Asset Transform turn-start checkpoint ordering in `Turns.java`/`CitadelConstructionSite.java`, add `Card.Keyword.Retaliate` and wire `SecurityOfficer`/`AegisMarshal`, and remove dead `Research`/`Graft` runtime hooks while preserving wire compatibility and existing tests.
- **Dependencies:** None (prefer landing before or alongside `OMEN-EVENT-001` / `OMEN-ENGINE-003`).
- **Write Prefixes:** `Server/src/main/java/com/visitor/game/parts/Turns.java`, `Server/src/main/java/com/visitor/card/`, `Server/src/main/java/com/visitor/sets/base/{CitadelConstructionSite,SecurityOfficer,AegisMarshal}.java`, `Server/src/test/java/`.
- **Acceptance Criteria:**
  1. `CitadelConstructionSite` transforms before essence/Shield refresh at turn start and `The Iron Citadel` triggers in the same turn's ordinary start-of-turn phase (verified with unit + integration regressions).
  2. `Card.Keyword.Retaliate` is declared and emitted as a structured keyword on `SecurityOfficer` and `AegisMarshal`, matching `Guides/omen_cards.json`.
  3. Dead `Research`/`Graft` runtime hooks are removed from `Card.java` without breaking any tests or wire serialization.
  4. Full impacted Server + Python + backend integration suites pass locally.
- **Parallelism Fit:** Serialize with `OMEN-EVENT-001` and `OMEN-ENGINE-003`; disjoint from `Client/`, `Website/`, `Guides/`, `.github/`.

---

### Proposal 2: `OMEN-SERVER-001` — Constructed Deck Legality Enforcement, Draft Heap-Leak Fix & Starter Deck Repair
- **Priority:** `P1` (High reliability/integrity impact, low-to-medium effort)
- **Problem / Evidence:**
  - `Server/src/main/java/com/visitor/server/GameServer.java:448-484` & `Server/src/main/java/com/visitor/game/Deck.java:34-55`: Constructed PvP (`join1Bo1ConstructedQueue`) and vs-AI (`startAiGame`) do not validate Constructed deck size, max copies per card, or non-token legality. Moreover, invalid deck entries throw uncaught `IllegalArgumentException` during match pairing (affecting both queued players) instead of rejecting cleanly at queue entry.
  - `Server/src/main/java/com/visitor/server/GameServer.java:47, 394, 410`: `ConcurrentMap<UUID, Draft> drafts` has **0** `drafts.remove(...)` calls — completed and abandoned drafts leak in heap memory indefinitely.
  - `Client/decks/`: `Purple Deck.deck` contains nonexistent `base.Baiter` (and retired color name), `Yellow Deck.deck` contains nonexistent `base.Reassembler`, `New Deck.deck` has 21 cards, and Blue/Green/Black factions have no starter decks.
- **Scope:** Add authoritative server-side Constructed deck validator (enforcing approved deck size, copy limit, no generated-only/token cards, clean rejection before enqueueing), add Draft completion/abandonment eviction from `GameServer.drafts`, and replace broken `Client/decks/*.deck` files with 5 legal mono-faction starter decks (Blue/Green/Black/Red/Yellow) verified against `Guides/omen_cards.json`. *(Confirm exact Constructed min-size/max-copies ruling from `OMEN_Rules_Reference.md` before coding.)*
- **Dependencies:** None.
- **Write Prefixes:** `Server/src/main/java/com/visitor/server/GameServer.java`, `Server/src/main/java/com/visitor/game/Deck.java`, `Server/src/main/java/com/visitor/game/Draft.java`, `Server/src/test/java/com/visitor/server/`, `Client/decks/`.
- **Acceptance Criteria:**
  1. Server validates Constructed decks at queue entry (`Bo1Constructed`, `AiGame`) and rejects illegal sizes, excess copies, unknown IDs, generated-only cards, and tokens without crashing matchmaking for other players.
  2. Completed and abandoned drafts are deterministically evicted from `GameServer.drafts` (verified by unit tests).
  3. All bundled `Client/decks/*.deck` starter decks represent the 5 active OMEN factions and pass server Constructed validation and `omen_cards.json` ID checks.
  4. Full impacted Server + Client + backend integration suites pass locally.
- **Parallelism Fit:** Disjoint from `Website/`, `Guides/`, `Card Art/`, `.github/`; serialize with `OMEN-SERVER-OBS-001` on `GameServer.java`.

---

### Proposal 3: `OMEN-CI-001` — Retire Obsolete `runner-reports` GitHub Workflows & Dead CI Scripts
- **Priority:** `P1` (High maintenance & noise reduction, low effort)
- **Problem / Evidence:**
  - `AGENTS.md` §3 globally retired remote CI and `runner-reports` polling in favor of local verification, yet **11 of 12** workflows in `.github/workflows/` still contain 57 `runner-reports` references (`client-tests.yml`, `server-tests.yml`, `integration-tests.yml`, `catalogue-validation.yml`, `native-art-tools.yml`, `protocol-schema.yml`, `generate-protocol-bindings.yml`, `verify-environment.yml`, `desktop-exports.yml`, `desktop-native-smoke.yml`, `pages.yml`).
  - 7 of those workflows still trigger automatically on every `push`, consuming GitHub Actions minutes and writing orphaned commits to `runner-reports`.
  - `Scripts/publish_protocol_report.py` exists solely to push protocol reports to `runner-reports`.
- **Scope:** Audit each workflow in `.github/workflows/` with explicit user sign-off on which workflows stay `workflow_dispatch`-only vs. deleted (keeping `pages.yml` intact for GitHub Pages deployment, minus any `runner-reports` steps), remove `runner-reports` publishing blocks, and retire dead `Scripts/publish_protocol_report.py` (+ update `Scripts/test_impact.py` if referenced).
- **Dependencies:** None (requires explicit user approval before modifying `.github/workflows/pages.yml` since it is a deployment trigger).
- **Write Prefixes:** `.github/workflows/`, `Scripts/publish_protocol_report.py`, `Scripts/test_impact.py`, `Scripts/test_test_impact.py`.
- **Acceptance Criteria:**
  1. Zero `runner-reports` references remain in `.github/workflows/` and `Scripts/`.
  2. No retired test workflows auto-trigger on `push` (only user-approved deployment/manual workflows remain).
  3. `pages.yml` preserves `upload-pages-artifact@v3` and passes workflow YAML validation.
  4. Python unit tests (`Scripts/`) pass cleanly.
- **Parallelism Fit:** Fully disjoint from `Server/`, `Client/`, `Guides/`, `Card Art/`.

---

### Proposal 4: `OMEN-WEB-001` — Website Rules Synchronization, Stale-Content Cleanup & Automated Validation
- **Priority:** `P2` (Medium-high player-facing polish, low effort)
- **Problem / Evidence:**
  - `Website/rules.html:30` still displays *"Adapt and Harvest require implementation confirmation"* even though all 257 cards are implemented and verified.
  - `Website/app.js` still builds `Visitor%20-%20...` placeholder art URLs.
  - `Website/index.html` hardcodes `v0.1.0-prerelease` download links (342.2 MB macOS ZIP).
  - `Website/check-site.py` does not validate that `rules.html`, `factions.html`, `cards.html`, and `learn-*.html` stay free of retired terminology (`Research`, `Graft`, `Spell` for OMEN cards) or stale card counts vs. `Guides/omen_cards.json`.
- **Scope:** Update stale rules/faction/placeholder text across `Website/`, align release download metadata, and add automated content/catalogue consistency checks to `Website/check-site.py`. (Keep Google Drive art-sync replacement in `OMEN-ART-001`.)
- **Dependencies:** Coordinate with `OMEN-ART-001` on `Website/sync-art.py` and `OMEN-RULES-001` for final rulebook cross-links.
- **Write Prefixes:** `Website/`.
- **Acceptance Criteria:**
  1. `Website/rules.html`, `Website/factions.html`, `Website/app.js`, and `Website/learn-*.html` accurately reflect current 257-card OMEN mechanics and zero retired OMEN terms (`Research`/`Graft`/`Visitor` placeholders).
  2. `Website/check-site.py` fails on broken internal links, stale implementation disclaimers, or `omen_cards.json` drift.
  3. Local site validation (`Website/check-site.py` + `smoke-test.cjs` if available) passes.
- **Parallelism Fit:** Fully disjoint from `Server/`, `Client/`, `Guides/`, `Card Art/`. *(Deployment trigger `Website/**` — requires explicit merge approval.)*

---

### Proposal 5: `OMEN-CLIENT-UX-001` — Persistent Settings Menu, In-Match Action Log & Decklist Import/Export
- **Priority:** `P2` (High player-experience value, medium effort)
- **Problem / Evidence:**
  - `Client/src/GlobalScripts/Options.gd` is 9 lines (`smart_pass`, `smart_select` hardcoded; zero `ConfigFile`/`user://` persistence; no audio volume/mute, fullscreen/resolution, or saved user preferences).
  - `Client/src/` has **0** matches for an in-match action/combat/event log, leaving players unable to inspect recent triggers, Transforms, or Fast-action resolutions.
  - `Client/src/DeckBuilder/` has **0** clipboard decklist import/export or deck-code sharing support.
- **Scope:** Add `user://settings.cfg` persistence and a Settings modal (audio volume/mute, display mode, `smart_pass`/`smart_select`), add a collapsible in-match Action Log panel driven by authoritative state diffs/events, and add plain-text clipboard import/export in `DeckBuilder` with client-side legality feedback.
- **Dependencies:** Queue after `OMEN-CLIENT-UI-001` (to adopt the new cohesive UI theme cleanly) and coordinate with `OMEN-PROTO-003` (if delta events feed the action log).
- **Write Prefixes:** `Client/src/GlobalScripts/Options.gd`, `Client/src/MainMenu/`, `Client/src/GameBoard/`, `Client/src/DeckBuilder/`, `Client/tests/`.
- **Acceptance Criteria:**
  1. Settings persist across client restarts via `user://settings.cfg` and apply live (audio buses, display mode, smart pass/select).
  2. In-match Action Log records turn transitions, plays, attacks/blocks, damage, and Transforms with clear readable entries.
  3. DeckBuilder supports one-click clipboard export and validated import of OMEN decklists.
  4. Headless Godot regressions + `xvfb-run -a` visual captures pass.
- **Parallelism Fit:** Disjoint from `Server/`, `Website/`, `Guides/`; serialize with `OMEN-CLIENT-UI-001`.

---

### Proposal 6: `OMEN-CLIENT-HYGIENE-001` — Client Asset Bloat, Orphan `.tmp`/Fixture Cleanup & `Action` Nameplate Alignment
- **Priority:** `P2` (Medium-high export-size & maintainability impact, low-to-medium effort)
- **Problem / Evidence:**
  - 4 orphaned Godot `.tmp` files are tracked in git: `Client/src/maiF387.tmp`, `Client/src/DeckBuilder/ColE8E0.tmp`, `Client/src/DeckBuilder/Dec275.tmp`, `Client/src/DeckBuilder/DecB38B.tmp`.
  - `Scripts/client_asset_audit.py` reports `Client/assets/` is **95.6 MB** across 407 images with **334** assets having no literal code reference, and flags `"missing_nameplate_types": ["Action"]` while `Client/src/GlobalScripts/CardScript.gd:318-321` still branches on legacy `Spell`/`Ritual`/`Cantrip`.
  - `Client/addons/protobuf/test/` bundles 190 `.v2ref`/`.v3ref` test fixture files inside the Godot project directory.
  - `Client/project.godot` still sets `config/name="visitor-godot-client"`.
- **Scope:** Remove the 4 committed `.tmp` files, exclude `addons/protobuf/test/**` from export filters (or remove unused addon test fixtures), audit & prune confirmed-dead assets under `Client/assets/` (preserving all dynamic runtime paths and `5:7`/`1:1` dimensions), resolve the missing `Action` nameplate taxonomy gap, and update `project.godot` metadata to OMEN.
- **Dependencies:** Serialize with `OMEN-CLIENT-UI-001` and `OMEN-ART-001`.
- **Write Prefixes:** `Client/src/`, `Client/assets/`, `Client/project.godot`, `Client/export_presets.cfg`, `Client/addons/protobuf/test/`.
- **Acceptance Criteria:**
  1. Zero `.tmp` files remain in `Client/`.
  2. `Scripts/client_asset_audit.py` reports `missing_nameplate_types: []` and materially reduced unused asset count/bytes without breaking any card rendering.
  3. `Client/project.godot` reflects OMEN branding and exports exclude addon test fixtures.
  4. Godot headless + `xvfb-run -a` visual regression checks pass.
- **Parallelism Fit:** Disjoint from `Server/`, `Website/`, `Guides/`. *(Touches `Client/assets/**` — deployment trigger `pages.yml`, requires explicit merge approval.)*

---

### Proposal 7: `OMEN-SERVER-OBS-001` — Structured Server Logging, Health Endpoint & Graceful Shutdown
- **Priority:** `P2` (Medium operational reliability impact, low effort)
- **Problem / Evidence:**
  - 35 raw `System.out`/`System.err`/`printStackTrace` calls remain across production `Server/src/main/java/` (`Draft.java`: 15, `GameServer.java`: 9, `HelperFunctions.java`: 3, `Player.java`: 2, `Card.java`: 2, `Turns.java:16`, and 4 endpoint classes), bypassing `java.util.logging` levels and formatting.
  - No HTTP `/health` or `/ready` endpoint exists on the Jetty server; local integration (`Scripts/run_backend_integration.py`) and deployments must poll raw TCP sockets.
  - No shutdown hook drains `MatchExecutor` or closes active WebSocket sessions cleanly on `SIGTERM`.
- **Scope:** Replace all production `System.out`/`System.err`/`printStackTrace` calls with structured `java.util.logging` (with match/draft IDs in context), add a lightweight read-only `/health` JSON endpoint (active matches/drafts/uptime), and wire a graceful shutdown hook.
- **Dependencies:** Serialize with `OMEN-SERVER-001` on `GameServer.java`.
- **Write Prefixes:** `Server/src/main/java/com/visitor/server/`, `Server/src/main/java/com/visitor/game/{Draft,Player}.java`, `Server/src/main/java/com/visitor/game/parts/Turns.java`, `Server/src/main/java/com/visitor/card/Card.java`, `Server/src/main/java/com/visitor/helpers/HelperFunctions.java`, `Server/src/test/java/`.
- **Acceptance Criteria:**
  1. Zero `System.out`/`System.err`/`printStackTrace` calls remain in `Server/src/main/java/`.
  2. `/health` returns HTTP 200 with structured readiness JSON when Jetty is ready.
  3. Shutdown hook cleanly stops `MatchExecutor` and closes WebSockets without hanging.
  4. Server unit + backend integration suites pass locally.
- **Parallelism Fit:** Disjoint from `Client/`, `Website/`, `Guides/`, `.github/`.

---

### Proposal 8: `OMEN-MOBILE-EXPORT-001` — Mobile Export Presets (Android/iOS) & Unified Release Packaging
- **Priority:** `P3` (Enables physical testing for `OMEN-CLIENT-TOUCH-001`, medium effort)
- **Problem / Evidence:**
  - `OMEN-CLIENT-TOUCH-001` is blocked on external physical mobile/Android emulator testing, yet `Client/export_presets.cfg` only defines `Web`, `Windows Desktop`, `macOS`, `macosx13.1` (duplicate), and `Linux Desktop` — no Android or iOS preset exists.
  - Version strings drift across `Client/project.godot` (`0.1`), `Website/index.html` (`v0.1.0-prerelease`), and `Scripts/deploy-*.sh`.
- **Scope:** Add clean Android (APK/AAB) and iOS export presets to `Client/export_presets.cfg`, remove the redundant `macosx13.1` preset, and add a local dry-run release-packaging script that reads one authoritative version string (no live publishing/deployment).
- **Dependencies:** Queue after `OMEN-CLIENT-HYGIENE-001` and `OMEN-CLIENT-TOUCH-001`.
- **Write Prefixes:** `Client/export_presets.cfg`, `Client/project.godot`, `Scripts/` (excluding `Scripts/deploy-ec2.sh` defaults).
- **Acceptance Criteria:**
  1. `Client/export_presets.cfg` includes validated Android/iOS presets and no duplicate macOS presets.
  2. Local headless export dry-run/validation script verifies preset integrity and version alignment without modifying production hosts.
- **Parallelism Fit:** Disjoint from `Server/` and `Guides/`.

---

### Proposal 9: `OMEN-SOCIAL-001` — Private Match Lobbies, Challenge Codes & Read-Only Spectator Mode
- **Priority:** `P3` (High community/playtest value, medium-high effort)
- **Problem / Evidence:**
  - `Server/src/main/java/com/visitor/server/GameServer.java` only exposes global random PvP queues (`Bo1ConstructedQueue`, `P2DraftQueue`) and vs-AI matches; there is no private room-code matchmaking for friends/tournaments and no spectator endpoint/UI.
- **Scope:** Add ephemeral private lobby creation/join by short room code in `GameServer` + protocol messages + client UI, and add read-only spectator sessions using `MatchStateInvariants` privacy projection (hiding both players' hands/decks unless explicitly revealed).
- **Dependencies:** `OMEN-SERVER-001`, `OMEN-PROTO-002` (and `OMEN-REVEAL-001` if spectators see revealed cards).
- **Write Prefixes:** `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, `Client/src/MainMenu/`, `Client/src/GameBoard/`, `Client/src/proto/`.
- **Acceptance Criteria:**
  1. Two players can create and join a private Constructed or Draft match via room code without entering public queues.
  2. Spectators receive live authoritative state updates with zero hidden-information leaks (`MatchStateInvariants.validatePerspectivePrivacy`) and cannot submit match actions.
  3. Full Server + Client + Protocol + Integration suites pass locally.
- **Parallelism Fit:** Wave 4+; serialize with protocol/client work.

---

### Existing-Goal Consolidation Note (For User Review)
- **`OMEN-CARD-TEST-001`** (`Proposed (unapproved)` in `GOALS.md`) overlaps significantly with **`OMEN-QA-003`** (interactive client-server playtest) and **`OMEN-AI-001`** (automated gameplay simulations). Recommend either:
  - **(A)** Folding single-card interactive verification scenarios into `OMEN-QA-003` and retiring `OMEN-CARD-TEST-001`, or
  - **(B)** Keeping `OMEN-CARD-TEST-001` as a P3 dev-only sandbox mode queued after `OMEN-ENGINE-003`.

---

## 3. Local Verification

- **Date:** 2026-12-10
- **Command:** `python3 -B -W error -m unittest discover -s Scripts -v`
- **Result:** `Ran 61 tests in 1.533s — OK` (61/61 passed, 0 failures, 0 warnings)
- **Additional read-only diagnostic scripts executed:** `python3 Scripts/artwork_audit.py` (rc=0, 0 exact duplicates), `python3 Scripts/client_asset_audit.py` (rc=0, 407 images / 95.6 MB / 334 no literal refs / missing nameplate `Action`).

