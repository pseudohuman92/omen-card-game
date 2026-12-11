# Goal: OMEN-SET-001 — Move Multicolored Cards to Set 2

- **Goal ID:** `OMEN-SET-001`
- **Status:** `In Progress (Phase 2 Implementation)` (user approved 2026-12-11: **1B** migrate IDs to `set2.<Card>` + legacy alias map + `Card Art/set2/`, **2A** `"set2"` / `"Set 2"`, **3A** move 10 dual-color choice+creation Tomes to Set 2 [67 cards] & keep 10 pure `Gain {X}{Y}` + `UniversalCompendium` in Set 1, **4A** Set 1 only by default + Set 1+2 toggle & replace `AiPlayer` `CrimsonWarmonger`)
- **Priority:** `P2`
- **Branch:** `work/omen-set-001`
- **Dependencies:** `OMEN-SERVER-001` (done, `68af7ce`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/SET2_MULTICOLOR_MIGRATION_PLAN.md`
  - `Guides/omen_cards.json`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/`
  - `Client/decks/`
  - `Client/tests/`
  - `Card Art/`
  - `Website/`
  - `Scripts/`
  - `goals/OMEN-SET-001.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, `Card Art/`, or `Website/`.

## Scope & Standing Invariants

Separate all multicolored (dual-faction / multi-knowledge) cards out of Set 1 (`base`) into **Set 2** cleanly across the card database, server, client, artwork, and website, while surfacing all material schema/ID/format design decisions before mutating stable identifiers:
1. **Mandatory Design Decisions (Escalated in `Guides/docs/SET2_MULTICOLOR_MIGRATION_PLAN.md` §4 per `AGENTS.md` §2):**
   - **Decision 1 — Card ID stability vs. set prefix:** Keep stable `base.<Card>` IDs with a `set: "set2"` metadata field (recommended) vs. migrating IDs/packages/art to `set2.<Card>` (plus legacy alias map).
   - **Decision 2 — Set 2 identifier & display name:** `"set2"` / `"Set 2"` (recommended) vs. named lore expansion.
   - **Decision 3 — Dual-color Tomes placement:** Move the 10 dual-color choice+creation Tomes (which each create a Set 2 multicolored card) to Set 2 while keeping the 10 pure `Gain {X}{Y}` dual-color Tomes + `UniversalCompendium` in Set 1 (recommended) vs. moving all 20 dual-color Tomes vs. keeping all 20 in Set 1.
   - **Decision 4 — Draft & Constructed format legality defaults:** Set 1 (`base`) only by default with explicit Set 1+2 toggle/format option (recommended; requires replacing `3;base.CrimsonWarmonger` in `AiPlayer.DEFAULT_DECKLIST`) vs. Set 1+2 legal by default.
2. **Cross-Stack Implementation (Post-Ruling):** Update `Guides/omen_cards.json`, Server set/card registration & Draft/Constructed pool builders, Client Collection/DeckBuilder set filters & artwork path resolution, `Scripts/artwork_audit.py` & catalogue tests, and `Website/` gallery filters.

## Phase 1 Audit Summary (2026-12-11)

- Full inventory & cross-stack impact map written to `Guides/docs/SET2_MULTICOLOR_MIGRATION_PLAN.md` (base `7ae58c8c5b47`).
- Exact inventory across 257 cards in `Guides/omen_cards.json`: **57 multicolored cards** (all main-deckable, 0 `generatedOnly`, 0 `transformInto`; 24 Units, 21 Actions, 12 Assets; 9 color pairs × 5 + `PURPLE+RED` × 12), **10 dual-color choice+creation Tomes** (each creates a multicolored card), **10 pure dual-color Tomes** (`Gain {X}{Y}`), **1 five-color Tome** (`base.UniversalCompendium`), **15 mono-color Tomes**, **1 colorless Action** (`base.Prick`), and **163 mono-color cards** (132 deckable + 31 `generatedOnly`).
- Starter deck check: all 5 decks in `Client/decks/` are mono-color (0 affected); `Server/src/main/java/com/visitor/game/AiPlayer.java:26` includes `3;base.CrimsonWarmonger`.

## Acceptance Criteria

- [x] Inventory all multicolored cards (and dual-color Tomes) in `Guides/omen_cards.json` and escalate Set 2 ID/prefix, Tome inclusion, and format-legality rulings for explicit user approval before editing code/data (`Guides/docs/SET2_MULTICOLOR_MIGRATION_PLAN.md`).
- [ ] Move all approved multicolored cards to Set 2 cleanly across `Guides/omen_cards.json`, `Server/`, `Client/`, `Card Art/` (if path-partitioned), and `Website/` with zero orphaned art or broken starter decks. *(Blocked on user sign-off for Decisions 1–4.)*
- [ ] Pass full local verification (`mvn -B -o test`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/artwork_audit.py`, `Scripts/client_asset_audit.py`, and `python3 -B -W error -m unittest discover -s Scripts -v`).
