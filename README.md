# OMEN

OMEN is a two-player, turn-based tactical Dark Low Fantasy card game featuring five factions — **Parallax** (`{B}`), **The Primordial Strain** (`{G}`), **Hollow Covenant** (`{P}`), **Ash** (`{R}`), and **Aegis** (`{Y}`) — with persistent Knowledge thresholds, spendable Essence, `Action`/`Fast` timing, `Transform`, `Debt`, `Forecast`, `Insight`, `Mobilize`, `Command`, `Suppress`, `Retaliate`, `Shrapnel`, `Displace`, `Lien`, `Lockdown`, and nonrespondable alternate victory conditions.

## Gameplay Modes & Features

- **Card Pool (272 cards):** **205** Set 1 (`base.*`) + **67** Set 2 (`set2.*` multicolored cards and dual-color choice Tomes) — **239** deck-buildable and **33** `generatedOnly` cards (`26` Transform destinations, `5` Infrastructure Assets, and `2` token Units: `Bat`, `Zombie`).
- **Constructed & Best-of-3 Sideboarding:** Play Best-of-1 or **Best-of-3 (Bo3)** Constructed with `>= 45`-card Main Decks and optional `0–15`-card Sideboards (combined 3-copy limit, 120s server-authoritative between-game sideboarding, loser-first Game 2/3, automatic post-match revert).
- **Two-Player Draft (Bo1 / Bo3):** 20-round pick-and-swap Draft yielding a 40-card drafted pool (`30–40`-card active deck; remaining drafted cards form the Bo3 sideboard).
- **Ranked Matchmaking:** Independent Constructed and Draft PvP rating ladders across 7 Dark Low Fantasy tiers (`Initiate`, `Operative`, `Analyst`, `Warden`, `Arbiter`, `Sovereign`, `Apex`) with expanding-window skill-based queues.
- **7-Win / 3-Loss Tournament Runs:** Durable Constructed (locked deck) and Draft (editable between matches from the 40-card pool) gauntlet runs with record-based matchmaking.
- **Presentation & Social:** 7 curated switchable Dark Low Fantasy Client Themes (`ThemeManager`), rate-limited In-Match Sticker Emotes with opponent mute, Dark Low Fantasy card animations, sound effects, and interactive tutorial.

## Repository Architecture

| Subsystem | Path | Stack / Role |
| --- | --- | --- |
| **Rules Engine & Server** | [`Server/`](Server/README.md) | Java (Maven WAR, `com.visitor.*` packages), Jetty WebSockets, DynamoDB/in-memory persistence, JUnit 4 |
| **Wire Protocol** | [`Server/src/main/proto/`](Server/src/main/proto/README.md) | Authoritative protobuf3 schemas generating Java (Maven) and GDScript ([`Client/src/proto/`](Client/src/proto/README.md)) |
| **Godot Client** | [`Client/`](Client/README.md) | Godot 4.7.2, GDScript, 1920×1080 design viewport (`Client/src/MainMenu/MainMenu.tscn`), 7 switchable themes |
| **Static Website** | [`Website/`](Website/README.md) | Framework-free multi-page site, 272-card 5:7 gallery, faction/lore hubs, crossover guides, Playwright smoke checks |
| **Tooling & Audits** | [`Scripts/`](Scripts/README.md) | Python 3 protocol codegen, test impact selector, artwork/asset/doc audits, backend integration smoke |
| **Specs & Lore** | [`Guides/`](Guides/README.md), [`Lore/`](Lore/README.md) | Authoritative 272-card database, Comprehensive Rulebook, Implementation Guide, Color Pie, and narrative canon |

## Local Build & Verification

All verification runs locally (remote CI polling is retired; see [`CONTRIBUTING.md`](CONTRIBUTING.md) for prerequisites and workflows):

- **Server (offline Maven):**
  ```sh
  mvn -B -o -f Server/pom.xml test
  ```
- **Protocol schema check & GDScript regeneration:**
  ```sh
  python3 Scripts/protocol_schema.py --check
  python3 Scripts/protocol_schema.py --generate
  ```
- **Python tooling, audits & doc-coherence tests:**
  ```sh
  python3 -B -W error -m unittest discover -s Scripts -v
  ```
- **Godot Client headless import, regression suites & graphical checks:**
  ```sh
  godot --headless --editor --path Client --import --quit
  godot --headless --path Client res://tests/regression.tscn
  xvfb-run -a godot --path Client --resolution 1920x1080 res://tests/regression.tscn
  ```
- **Local backend integration smoke (ephemeral port):**
  ```sh
  python3 Scripts/run_backend_integration.py --port 0
  ```
- **Quiet goal-scoped runner:**
  ```sh
  python3 .agents/scripts/goal_ctl.py verify <GOAL-ID> --cwd <worktree>
  ```

## Canonical Documentation Map

| Domain | Authoritative Source | Companion Docs |
| --- | --- | --- |
| **Card Catalogue (272 cards)** | [`Guides/omen_cards.json`](Guides/omen_cards.json) | [`Guides/OMEN_Card_Text_Conventions.md`](Guides/OMEN_Card_Text_Conventions.md), [`Guides/OMEN_Color_Pie.md`](Guides/OMEN_Color_Pie.md) |
| **Gameplay Rules & Timing** | [`Guides/OMEN_Comprehensive_Rulebook.md`](Guides/OMEN_Comprehensive_Rulebook.md) | [`Guides/OMEN_Rules_Reference.md`](Guides/OMEN_Rules_Reference.md) |
| **Architecture & Implementation** | [`Guides/Implementation/OMEN_Implementation_Guide.md`](Guides/Implementation/OMEN_Implementation_Guide.md) | [`Guides/README.md`](Guides/README.md), [`RULES_ENGINE_GUIDE.md`](Guides/docs/RULES_ENGINE_GUIDE.md), [`MATCH_EXECUTION.md`](Guides/docs/MATCH_EXECUTION.md), [`UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`](Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md) |
| **Subsystem & Contributor Guides** | [`CONTRIBUTING.md`](CONTRIBUTING.md), [`CHANGELOG.md`](CHANGELOG.md) | [`Server/README.md`](Server/README.md), [`Client/README.md`](Client/README.md), [`Website/README.md`](Website/README.md), [`Scripts/README.md`](Scripts/README.md) |
| **Visual & Art Direction** | [`Guides/OMEN_Visual_Aesthetic_Guidelines.md`](Guides/OMEN_Visual_Aesthetic_Guidelines.md) | [`Scripts/NATIVE_ART_TOOLS.md`](Scripts/NATIVE_ART_TOOLS.md) |
| **Design Backlog & Proposals** | [`Guides/design_ideas.md`](Guides/design_ideas.md), [`Guides/multicolor_design_ideas.md`](Guides/multicolor_design_ideas.md) | [`Guides/README.md`](Guides/README.md) |
| **Narrative Canon** | [`Lore/README.md`](Lore/README.md) | `Lore/factions/`, `Lore/characters/` |
| **Wire Protocol** | [`Server/src/main/proto/README.md`](Server/src/main/proto/README.md) | [`Client/src/proto/README.md`](Client/src/proto/README.md) |
| **Historical Archive** | [`Guides/archive/README.md`](Guides/archive/README.md) | Superseded snapshots preserved for provenance |
