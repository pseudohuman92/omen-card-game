# OMEN Changelog

Chronological milestone log across Waves 0–10 of the OMEN monorepo. Full per-goal specifications and verification receipts live under `goals/` and [`GOALS_HISTORY.md`](GOALS_HISTORY.md).

## Wave 10A (In Progress — 2026-12-11)

- **Authoritative Spec, Rulebook & Repo Documentation Sync (`OMEN-DOCS-003`):**
  - Synchronized exact **272-card** metrics (`205` Set 1 `base` + `67` Set 2 `set2`; `239` deck-buildable + `33` `generatedOnly`), `OMEN-BALANCE-002` mechanics (`Shrapnel N`, `Displace N`, `Lien N`, `Lockdown N`, `Impulse`, `§13.14` Shield rulings, `5{A}`/`5{H}`, `14` soul, `15` assault alt-win thresholds), and Wave 7–9B systems across [`README.md`](README.md), [`Guides/OMEN_Comprehensive_Rulebook.md`](Guides/OMEN_Comprehensive_Rulebook.md), [`Guides/Implementation/OMEN_Implementation_Guide.md`](Guides/Implementation/OMEN_Implementation_Guide.md), [`Guides/OMEN_Card_Text_Conventions.md`](Guides/OMEN_Card_Text_Conventions.md), [`Guides/OMEN_Color_Pie.md`](Guides/OMEN_Color_Pie.md), and [`Guides/OMEN_Rules_Reference.md`](Guides/OMEN_Rules_Reference.md).
  - Authored missing repository and subsystem indexes: [`Guides/README.md`](Guides/README.md), [`Client/README.md`](Client/README.md), [`Scripts/README.md`](Scripts/README.md), [`CONTRIBUTING.md`](CONTRIBUTING.md), and [`CHANGELOG.md`](CHANGELOG.md).
  - Added automated doc-coherence verification guard in [`Scripts/test_docs_coherence.py`](Scripts/test_docs_coherence.py).

## Wave 9B (2026-12-11 — Emotes Complete)

- **In-Match Sticker Emotes (`OMEN-EMOTES-001`, `6681784`):** Added additive protobuf messages (`SendEmote = 22`, `EmoteEvent = 15`), canonical 6-medallion Dark Low Fantasy emote registry (`Client/assets/ui/emotes/`), server-side per-player rate limiting, `GameBoard` emote picker wheel, animated popups, and persisted **Mute Opponent Emotes** toggle.

## Wave 9A (2026-12-11 — Competitive Play Complete)

- **Best-of-3 Match Variants & 15-Card Sideboarding (`OMEN-BO3-001`, `c40f805`):** Implemented `Bo3Series`, `Bo3SideboardValidator`, `BO3-1A` (combined 3-copy limit across Main Deck + 15-card Sideboard), `BO3-2` (deterministic loser-first Game 2/3), `BO3-3A` (120s server-authoritative asymmetric Constructed sideboarding with auto-revert), `BO3-4A` (40-card Draft pool sideboarding), single atomic Rank/Run settlement, and `MainMenu`/`DeckBuilder`/`SideboardOverlay` UI.
- **7-Win / 3-Loss Tournament Runs (`OMEN-RUNS-001`, `8fb8049`):** Added server-authoritative Constructed Runs (locked deck) and Draft Runs (`RUN-1B`: active 30–40 card deck editable between matches from the server-owned 40-card pool), record-based expanding-window matchmaking (`RunMatchmakingQueue`), `<prefix>runs` persistence, additive protobuf contracts, and Dark Low Fantasy `TournamentRuns.tscn` UI.
- **Ranked Matchmaking & Rating Ladders (`OMEN-RANK-001`, `2772b28`):** Implemented independent Constructed and Draft PvP rating ladders across 7 tiers (`Initiate` through `Apex`, `RANK-1A`), RD-driven Elo updates, expanding-window `RankedMatchmakingQueue`, DynamoDB/in-memory profile persistence, `MainMenu` rank badges, and post-match `GameEnd` rating deltas.

## Wave 8 (2026-12-11 — Refactor, Themes, QA & Full 272-Card Art Complete)

- **Legacy Card Art Regeneration (`OMEN-ART-003`, `59d9ec9`):** Regenerated all **139/139** legacy/letterboxed/mismatched cards across 9 batches to full-bleed `750×1050` (`5:7`) Dark Low Fantasy PNGs with `272/272` strict `artwork_audit.py` parity (`0` missing, `0` orphaned, `0` duplicates).
- **Server Test Suite Refactor (`OMEN-QA-004`, `7eedafa`):** Consolidated Server JUnit regression tests with shared fixtures and synchronized `Scripts/test_impact.py`.
- **Switchable Client Themes (`OMEN-THEMES-001`, `ea7996e`):** Added `ThemeManager.gd` with 7 WCAG-verified Dark Low Fantasy presets, 5 board backdrops, 6 card-back accents, live runtime switching, and `APPEARANCE` Options tab.
- **Rules-Engine Refactor & Card Authoring DSL (`OMEN-ENGINE-003`, `7d5ecf6`):** Collapsed the 17-class `Game` hierarchy into 8 cohesive layers + 3 composed collaborators (`TurnManager`, `CombatEngine`, `EventStagingEngine`), introduced `com.visitor.card.dsl`, enforced 272-card `CardCatalogMetadataParityTest`, and migrated 76 cards cleanly.
- **Client UX Polish (`OMEN-CLIENT-UX-001`, `2c8e2b8`):** Added persistent `user://settings.cfg` options, collapsible in-match Action Log, and `.deck`/clipboard deck import/export.
- **Network Resilience (`OMEN-NET-001`, `a47dd01`):** Added bounded `MatchExecutor` queues, FIFO `OutboundFrameSender`, slow-client isolation, and load benchmarks.

## Wave 7 (2026-12-11 — Security, Persistence, Set 2 & Animations Complete)

- **Set 2 Multicolor Partition (`OMEN-SET-001`, `1035e1d`):** Partitioned all **67** multicolored cards and dual-color choice+creation Tomes into Set 2 (`set2.*`, `com.visitor.sets.set2`, `Card Art/set2/`) with legacy `base.*` alias resolution and Set 1 default / Set 1+2 opt-in legality (`205` base + `67` set2 = `272`).
- **Pluggable DynamoDB Persistence (`OMEN-DB-001`, `87fe771`):** Implemented repository abstractions (`ProfileRepository`, `DeckRepository`, `MatchLogRepository`, `SessionRepository`, `ReplayBlobStore`) with `OMEN_DB_BACKEND=memory` offline default and AWS SDK v2 DynamoDB backend (`D1`–`D4` Option A).
- **Authentication & Transport Security (`OMEN-SEC-001`, `e1f9131`):** Remediated all 15 security audit findings (`SEC-01`–`SEC-15`) with opaque session tokens, protobuf WebSocket auth, strict seat/mode binding, Origin checks, and DoS limits.
- **Dark Low Fantasy Client Animations (`OMEN-CLIENT-ANIM-001`, `dd3a1e7`):** Implemented card play/combat/zone animations and configurable motion preferences.

## Wave 6 (2026-12-11 — Balance Pass, Lore, Delta Sync, Website, Audio, Tutorial & AI Complete)

- **Card Renames, Subtypes & Flavor Text (`OMEN-LORE-006`, `0ca06ed`):** Applied 24 canonical card renames, normalized subtypes, populated `flavorText` for all 272 cards (`CardP.flavor_text = 38`), and added the `CardPreview` Lore modal.
- **Delta Game-State Synchronization (`OMEN-PROTO-003`, `b5ee6cb`):** Implemented change-based `GameStateDeltaP` wire updates between Server and Client.
- **Balance Pass & Interaction Mechanics (`OMEN-BALANCE-002`, `d487e6e`):** Expanded the catalogue from `257` to **272** cards (`+13` main-deck interaction cards + `base.Bat` & `base.Zombie` `generatedOnly` tokens; `37` card updates), added `Shrapnel N`, `Displace N`, `Lien N`, `Lockdown N`, and `Impulse` play, ratified `§13.14` Shield-absorption and `ProtectiveField` rulings, and updated alternate-victory thresholds (`5{A}`/`5{H}`, `14` soul, `15` assault).
- **Dark Low Fantasy Website Redesign (`OMEN-WEB-002`):** Redesigned the static multi-page site (`Website/`), eliminated Google Drive art scraping in favor of direct `Card Art/` sync, hardened `Website/check-site.py`, and added Playwright desktop/mobile smoke verification.
- **Audio, Interactive Tutorial, AI & Observability (`OMEN-AUDIO-002`, `OMEN-TUTORIAL-002`, `OMEN-AI-001`/`002`, `OMEN-CLIENT-UI-001`, `OMEN-SERVER-OBS-001`):** Shipped full client SFX, server-backed interactive tutorial, paired-seed benchmarked server-authoritative AI, Dark Low Fantasy UI overhaul, and `/health` server observability.

## Waves 0–5 (2026-12-07 to 2026-12-10 — Foundation, Core Rules, 257-Card Baseline & Canon)

- **Core Rules Engine & Unified Events (`OMEN-ENGINE-001`/`002`/`004`, `OMEN-EVENT-001`, `OMEN-RULES-001`):** Established single-threaded `MatchExecutor` ownership, deterministic replay logging, transactional event/replacement pipeline with whole-parent abort, nonrespondable alternate-victory settlement with turn-player tiebreaker, and the numbered [`OMEN_Comprehensive_Rulebook.md`](Guides/OMEN_Comprehensive_Rulebook.md).
- **Card Pool & Design Specs (`OMEN-CARDS-001`, `OMEN-COLOR-PIE-001`, `OMEN-MECHANICS-001`/`002`, `OMEN-BALANCE-001`):** Delivered full Java implementation and regression coverage for the 257-card base catalogue (including 26 Transform pairs and Aegis/Ash mechanical standards), established the authoritative [`OMEN_Color_Pie.md`](Guides/OMEN_Color_Pie.md), and evaluated expansion candidate mechanics.
- **Protocol, Client, Art & Lore (`OMEN-PROTO-001`/`002`, `OMEN-REVEAL-001`, `OMEN-CLIENT-001..004`, `OMEN-CLIENT-UI-KIT-001`, `OMEN-ART-GUIDE-001`/`002`/`004`, `OMEN-LORE-001`/`002`/`004`/`005`):** Consolidated single-source protobuf schemas, correlated prompts, persistent revealed-card visibility, 11-suite Godot headless/graphical test harness, Dark Low Fantasy UI asset kit and visual guidelines, and approved world/faction/character narrative canon (`Lore/`).
- **Local Tooling & Parallel Agent Infrastructure (`OMEN-QA-001..003`, `OMEN-ART-QA-002`, `OMEN-DOCS-001`/`002`, `INFRA-PARALLEL-AGENTS`):** Established local-first offline verification (`goal_ctl.py`, `run_quiet_tests.py`, `test_impact.py`, `run_backend_integration.py`, `artwork_audit.py`, `client_asset_audit.py`).
