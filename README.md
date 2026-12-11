# OMEN

OMEN is a two-player, turn-based tactical card game featuring five factions — **Parallax** (`{B}`), **The Primordial Strain** (`{G}`), **Covenant** (`{P}`), **Ash** (`{R}`), and **Aegis** (`{Y}`) — with persistent Knowledge thresholds, Spendable Essence, Action/Fast timing, Transform, Debt, Forecast, Insight, Mobilize, Command, Suppress, Retaliate, and alternate victory conditions.

## Repository Architecture

| Subsystem | Path | Stack / Role |
| --- | --- | --- |
| **Rules Engine & Server** | [`Server/`](Server/README.md) | Java (Maven WAR, `com.visitor.*` packages), Jetty WebSockets, JUnit 4 |
| **Wire Protocol** | [`Server/src/main/proto/`](Server/src/main/proto/README.md) | Authoritative protobuf3 schemas generating Java (Maven) and GDScript ([`Client/src/proto/`](Client/src/proto/README.md)) |
| **Godot Client** | `Client/` | Godot 4.7, GDScript, 1920×1080 design viewport (`Client/src/MainMenu/MainMenu.tscn`) |
| **Tooling & Audits** | `Scripts/` | Python 3 protocol codegen, test impact selector, artwork/asset audits, backend integration smoke |
| **Specs & Lore** | `Guides/`, [`Lore/`](Lore/README.md) | Authoritative 257-card database, Comprehensive Rulebook, Implementation Guide, and narrative canon |

## Local Build & Verification

All verification runs locally:

- **Server (offline Maven):**
  ```sh
  mvn -B -o -f Server/pom.xml test
  ```
- **Protocol schema check & GDScript regeneration:**
  ```sh
  python3 Scripts/protocol_schema.py --check
  python3 Scripts/protocol_schema.py --generate
  ```
- **Python tooling & audits:**
  ```sh
  python3 -B -W error -m unittest discover -s Scripts -v
  ```
- **Godot Client headless import & regression suites:**
  ```sh
  godot --headless --editor --path Client --import --quit
  godot --headless --path Client res://tests/regression.tscn
  ```
- **Local backend integration smoke (ephemeral port):**
  ```sh
  python3 Scripts/run_backend_integration.py --port 0
  ```

## Canonical Documentation Map

| Domain | Authoritative Source | Companion Docs |
| --- | --- | --- |
| **Card Catalogue (257 cards)** | [`Guides/omen_cards.json`](Guides/omen_cards.json) | [`Guides/OMEN_Card_Text_Conventions.md`](Guides/OMEN_Card_Text_Conventions.md) |
| **Gameplay Rules & Timing** | [`Guides/OMEN_Comprehensive_Rulebook.md`](Guides/OMEN_Comprehensive_Rulebook.md) | [`Guides/OMEN_Rules_Reference.md`](Guides/OMEN_Rules_Reference.md) |
| **Architecture & Implementation** | [`Guides/Implementation/OMEN_Implementation_Guide.md`](Guides/Implementation/OMEN_Implementation_Guide.md) | [`RULES_ENGINE_GUIDE.md`](Guides/docs/RULES_ENGINE_GUIDE.md), [`MATCH_EXECUTION.md`](Guides/docs/MATCH_EXECUTION.md), [`MATCH_REPLAY_LOG.md`](Guides/docs/MATCH_REPLAY_LOG.md), [`UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`](Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md) |
| **Visual & Art Direction** | [`Guides/OMEN_Visual_Aesthetic_Guidelines.md`](Guides/OMEN_Visual_Aesthetic_Guidelines.md) | [`Scripts/NATIVE_ART_TOOLS.md`](Scripts/NATIVE_ART_TOOLS.md) |
| **Design Backlog & Proposals** | [`Guides/design_ideas.md`](Guides/design_ideas.md), [`Guides/multicolor_design_ideas.md`](Guides/multicolor_design_ideas.md) | — |
| **Narrative Canon** | [`Lore/README.md`](Lore/README.md) | `Lore/factions/`, `Lore/characters/` |
| **Wire Protocol** | [`Server/src/main/proto/README.md`](Server/src/main/proto/README.md) | [`Client/src/proto/README.md`](Client/src/proto/README.md) |
| **Historical Archive** | [`Guides/archive/README.md`](Guides/archive/README.md) | Superseded snapshots preserved for provenance |
