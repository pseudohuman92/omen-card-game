# OMEN Guides & Authoritative Specifications

This directory holds OMEN's authoritative card database, gameplay rulebook, engineering architecture specs, faction color pie, visual standards, and subsystem design documents.

> **Targeted Lookup Tip:** Avoid dumping large specifications raw into agent context. Use the repo query tool to inspect individual cards, tables of contents, or bounded sections:
> ```sh
> python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py card base.AlphaPredator --json
> python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py toc rules
> python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py section rules "Transform|Turn Start" --max-bytes 5000
> ```

## Core Authoritative Specifications

| Document | Scope & Authority |
| --- | --- |
| [`omen_cards.json`](omen_cards.json) | Authoritative **272-card** catalogue (`205` Set 1 `base.*` + `67` Set 2 `set2.*`; `239` deck-buildable, `33` `generatedOnly`), costs, stats, structured keywords, types/supertypes/subtypes, `transformInto`, and flavor text |
| [`OMEN_Comprehensive_Rulebook.md`](OMEN_Comprehensive_Rulebook.md) | Authoritative numbered gameplay rules (`§100–§1400`), turn-start/end ordering, combat, `Shrapnel`/`Displace`/`Lien`/`Lockdown`/`Impulse`, Transform, unified event pipeline, alternate victories, Bo3 sideboarding, and Tournament Runs |
| [`OMEN_Rules_Reference.md`](OMEN_Rules_Reference.md) | Engine-grounded card-design quick reference and chronological log of approved rulings (`OMEN-BALANCE-002`, `OMEN-BO3-001`, etc.) |
| [`OMEN_Card_Text_Conventions.md`](OMEN_Card_Text_Conventions.md) | Canonical wording, Knowledge/stat symbol notation (`{B}`–`{Y}`, `{A}`, `{H}`, `{S}`, paired signed modifiers), structured keyword deduplication, and templating standards |
| [`OMEN_Color_Pie.md`](OMEN_Color_Pie.md) | Five-faction + colorless mechanical capability matrix, hard prohibitions, dual-color blending rules, and 272-card pie compliance |
| [`OMEN_Visual_Aesthetic_Guidelines.md`](OMEN_Visual_Aesthetic_Guidelines.md) | Dark Low Fantasy visual direction, faction palettes, art proportions (`5:7` full-bleed), and UI presentation discipline |
| [`Implementation/OMEN_Implementation_Guide.md`](Implementation/OMEN_Implementation_Guide.md) | Current-state engineering architecture covering Server (`com.visitor.*`), Protobuf wire contract, Godot 4.7.2 Client, Website, persistence, competitive modes, and local verification |

## Design Ideation & Proposals

| Document | Description |
| --- | --- |
| [`design_ideas.md`](design_ideas.md) | Core game and faction design notes and backlog proposals (non-binding until explicitly approved) |
| [`multicolor_design_ideas.md`](multicolor_design_ideas.md) | Dual-faction / multicolor mechanical archetype proposals and pairing identities |

## Subsystem Technical & Design Documentation (`Guides/docs/`)

### Rules Engine, Execution & Event Pipeline
- [`RULES_ENGINE_GUIDE.md`](docs/RULES_ENGINE_GUIDE.md) — `OMEN-ENGINE-003` refactored architecture (`TurnManager`, `CombatEngine`, `EventStagingEngine`) and `com.visitor.card.dsl` card-authoring guide.
- [`MATCH_EXECUTION.md`](docs/MATCH_EXECUTION.md) — `MatchExecutor` single-threaded ownership and decision-awaiting contract.
- [`MATCH_REPLAY_LOG.md`](docs/MATCH_REPLAY_LOG.md) — Deterministic UTF-8 JSON Lines match replay log format (`MatchRecorder`).
- [`UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`](docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md) — Transactional event attempt, replacement, fact, and trigger pipeline specification (`OMEN-EVENT-001`).
- [`UNIFIED_EVENT_ABILITIES_CALLSITE_CLASSIFICATION.md`](docs/UNIFIED_EVENT_ABILITIES_CALLSITE_CLASSIFICATION.md) — Semantic call-site classification for unified event migration.

### Security, Persistence, Networking & Wire Contract
- [`SECURITY_AUTH_DESIGN.md`](docs/SECURITY_AUTH_DESIGN.md) — Opaque session tokens, protobuf WebSocket authentication, seat/mode binding, Origin checks, and DoS hardening (`OMEN-SEC-001`).
- [`AUTH_LOGIN_DESIGN.md`](docs/AUTH_LOGIN_DESIGN.md) — Dedicated Dark Low Fantasy Login Screen, session auto-resume & sign-out, pluggable env-configured OAuth seam, CSRF `state` verification, and provider-to-`playerId` linking (`OMEN-AUTH-UI-001`).
- [`DYNAMODB_PERSISTENCE_DESIGN.md`](docs/DYNAMODB_PERSISTENCE_DESIGN.md) — Pluggable AWS SDK v2 DynamoDB persistence (`D1`–`D4` Option A) and offline in-memory default (`OMEN-DB-001`).
- [`DELTA_SYNC_WIRE_CONTRACT.md`](docs/DELTA_SYNC_WIRE_CONTRACT.md) — Delta / change-based server-to-client game state synchronization wire contract (`OMEN-PROTO-003`).
- [`NETWORK_RESILIENCE_BENCHMARK.md`](docs/NETWORK_RESILIENCE_BENCHMARK.md) — Bounded `MatchExecutor` queues, FIFO `OutboundFrameSender`, slow-client isolation, and load baseline (`OMEN-NET-001`).

### Competitive Modes & Matchmaking
- [`RANKED_MATCHMAKING_DESIGN.md`](docs/RANKED_MATCHMAKING_DESIGN.md) — Seven-tier Dark Low Fantasy ladder (`RANK-1A`), RD-driven Elo formula, and expanding-window matchmaking (`OMEN-RANK-001`).
- [`TOURNAMENT_RUNS_DESIGN.md`](docs/TOURNAMENT_RUNS_DESIGN.md) — 7-Win / 3-Loss Constructed & Draft Tournament Runs (`RUN-1B`), pool provenance, and record-based matchmaking (`OMEN-RUNS-001`).
- [`BO3_SIDEBOARD_DESIGN.md`](docs/BO3_SIDEBOARD_DESIGN.md) — Best-of-3 match variants and 15-card sideboarding (`BO3-1A`, `BO3-2`, `BO3-3A`, `BO3-4A`; `OMEN-BO3-001`).
- [`SEALED_AND_FORMATS_DESIGN.md`](docs/SEALED_AND_FORMATS_DESIGN.md) — Runtime Set 1/Set 2 format selection, 6-Pack Sealed, universal `CancelQueue`, upgraded AI & Gauntlet, and activated-vs-triggered stack ruling (`OMEN-MODES-001`).

### Card Pool, Balance, Mechanics & Set 2
- [`CARD_POOL_ANALYSIS.md`](docs/CARD_POOL_ANALYSIS.md) — Quantitative card-pool mechanics, cohesion, and balance analysis (`OMEN-BALANCE-001`).
- [`BALANCE_PASS_DIFF_PROPOSAL.md`](docs/BALANCE_PASS_DIFF_PROPOSAL.md) — Exact card diff proposal, `Shrapnel`/`Displace`/`Lien`/`Lockdown`/`Impulse`, and `§13.14` Shield rulings implemented in `OMEN-BALANCE-002`.
- [`SET2_MULTICOLOR_MIGRATION_PLAN.md`](docs/SET2_MULTICOLOR_MIGRATION_PLAN.md) — Set 2 (`set2.*`) 67-card multicolor & dual-color Tome partitioning plan (`OMEN-SET-001`).
- [`SET2_BALANCE_REPORT.md`](docs/SET2_BALANCE_REPORT.md) — Post-Set-2 272-card metagame, Constructed Bo1/Bo3, Draft, and 6-Pack Sealed deterministic AI simulation & static efficiency balance audit (`OMEN-BALANCE-003`).
- [`FACTION_CANDIDATE_MECHANICS.md`](docs/FACTION_CANDIDATE_MECHANICS.md) — Round-1 catalogue of 25 faction candidate mechanic proposals (`OMEN-MECHANICS-001`).
- [`FACTION_CANDIDATE_MECHANICS_ROUND2.md`](docs/FACTION_CANDIDATE_MECHANICS_ROUND2.md) — Round-2 catalogue of 20 faction candidate mechanic proposals (`OMEN-MECHANICS-002`).

### Client UI, Themes, Audio, Motion & Tutorial
- [`UI_AUDIT_AND_OVERHAUL.md`](docs/UI_AUDIT_AND_OVERHAUL.md) — Dark Low Fantasy client UI audit and design-system overhaul (`OMEN-CLIENT-UI-001`).
- [`CLIENT_UI_ASSET_KIT.md`](docs/CLIENT_UI_ASSET_KIT.md) — 69-asset / 87-PNG client UI kit and companion `.tres` `StyleBoxTexture` presets (`OMEN-CLIENT-UI-KIT-001`).
- [`CLIENT_THEMES_DESIGN.md`](docs/CLIENT_THEMES_DESIGN.md) — 7 WCAG-verified switchable Dark Low Fantasy client themes, 5 board backdrops, and 6 card-back accents (`OMEN-THEMES-001`).
- [`COSMETICS_STORE_DESIGN.md`](docs/COSMETICS_STORE_DESIGN.md) — Strictly cosmetics-only storefront, Omen Shards currency policy, atomic idempotent ledger, and pluggable checkout receipt seam (`OMEN-STORE-001`, `STORE-1A`).
- [`CLIENT_ANIMATIONS_PLAN.md`](docs/CLIENT_ANIMATIONS_PLAN.md) — Client motion audit, Dark Low Fantasy card/combat animations, and motion settings (`OMEN-CLIENT-ANIM-001`).
- [`CLIENT_SOUND_EFFECTS_DESIGN.md`](docs/CLIENT_SOUND_EFFECTS_DESIGN.md) — Client sound-effect taxonomy, mixing, and playback architecture (`OMEN-AUDIO-001` / `OMEN-AUDIO-002`).
- [`SOUNDTRACK_GUIDE.md`](docs/SOUNDTRACK_GUIDE.md) — Original 10-track Dark Low Fantasy soundtrack specification, musical metadata (keys, BPM, loop points, instrumentation), mastering standards, and scene/adaptive audio mapping (`OMEN-AUDIO-003`).
- [`INTERACTIVE_TUTORIAL_DESIGN.md`](docs/INTERACTIVE_TUTORIAL_DESIGN.md) — Server-backed interactive tutorial flow and lesson architecture (`OMEN-TUTORIAL-001` / `OMEN-TUTORIAL-002`).
- [`CLIENT_VISUAL_VALIDATION_REPORT.md`](docs/CLIENT_VISUAL_VALIDATION_REPORT.md) — End-to-end 22-screen `xvfb-run -a` visual audit, defect remediations, and automated perceptual-diff gate (`OMEN-VISUAL-QA-001`).

### Lore & Artwork Audits
- [`LORE_AND_FLAVOR_ANALYSIS.md`](docs/LORE_AND_FLAVOR_ANALYSIS.md) — Card flavor and narrative alignment audit (`OMEN-LORE-001`).
- [`LORE_CARD_CYCLE_DESIGN.md`](docs/LORE_CARD_CYCLE_DESIGN.md) — Canonical lore card cycle design and supernatural canon grounding (`OMEN-LORE-004`).
- [`LORE_CARD_RENAME_AND_FLAVOR_PROPOSAL.md`](docs/LORE_CARD_RENAME_AND_FLAVOR_PROPOSAL.md) — 24 card renames, subtype normalization, and 272-card flavor-text specification (`OMEN-LORE-006`).
- [`OLD_ART_REGEN_MANIFEST.md`](docs/OLD_ART_REGEN_MANIFEST.md) — 9-batch / 139-card legacy artwork regeneration manifest completed in `OMEN-ART-003`.
- [`ALTERNATE_CARD_ART_STYLE_CATALOG.md`](docs/ALTERNATE_CARD_ART_STYLE_CATALOG.md) — 18 maximally distinct alternate card art styles (`Card Art/concepts/alt_art_styles/`) and 12 strictly non-P2W purchasable cosmetic categories (`Card Art/concepts/cosmetics_catalog/`), accompanied by print-ready lookbook PDFs [`OMEN_Alternate_Card_Art_Styles.pdf`](docs/OMEN_Alternate_Card_Art_Styles.pdf) and [`OMEN_Purchasable_Cosmetics_Catalog.pdf`](docs/OMEN_Purchasable_Cosmetics_Catalog.pdf) (`OMEN-ALT-ART-STYLES-001`).
- [`FACTION_006_DESIGN_PROPOSAL.md`](docs/FACTION_006_DESIGN_PROPOSAL.md) — Phase 1 Design Proposal (superseded by Sunset-Gold `{Y}` shift below) for **The Pale Court** supernatural lineages and 6 staged concept artworks (`Card Art/concepts/faction_006/`, `OMEN-FACTION-006`).
- [`PALE_COURT_SHIFT_CONCEPT.md`](docs/PALE_COURT_SHIFT_CONCEPT.md) — Concept PDF Gate (`PALE-COURT-PDF-GATE` pending user sign-off) turning **Aegis (`{Y}`)** into Sunset-Gold **The Pale Court** (100% preserved Yellow mechanics, complete 65-card 1:1 rename matrix, 8 staged artworks in `Card Art/concepts/pale_court_shift/`) and re-anchoring **Hollow Covenant (`{P}`)** to Angelic, Infernal, and Old-God patrons; accompanied by visual lookbook [`OMEN_Pale_Court_Shift_Concept.pdf`](docs/OMEN_Pale_Court_Shift_Concept.pdf) (`OMEN-FACTION-006`).

### AI, Toolchain & Quality Assurance
- [`AI_STRATEGY_BENCHMARK.md`](docs/AI_STRATEGY_BENCHMARK.md) — Server-authoritative match & draft AI design principles and paired-seed benchmark (`OMEN-AI-002`).
- [`SERVER_TEST_SUITE_AUDIT.md`](docs/SERVER_TEST_SUITE_AUDIT.md) — Server JUnit regression suite audit and domain-consolidation blueprint (`OMEN-QA-004`).
- [`TOOLCHAIN_MODERNIZATION.md`](docs/TOOLCHAIN_MODERNIZATION.md) — Audited JDK/Maven/Jetty/Protobuf/AWS-SDK baseline, offline `Server/pom.xml` modernizations, and future Jetty 12 / Java 21 migration checklist (`OMEN-INFRA-001`).

## Historical Archive

- [`archive/README.md`](archive/README.md) — Superseded historical snapshots preserved strictly for provenance. Do **not** treat files under `Guides/archive/` as active gameplay rules or current card specs.
