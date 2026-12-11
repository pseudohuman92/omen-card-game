# Goal: OMEN-SET-001 — Move Multicolored Cards to Set 2

- **Goal ID:** `OMEN-SET-001`
- **Status:** `Approved / Queued (Phase 2 starts immediately after OMEN-LORE-006 merges)` (user approved 2026-12-11: **1B** migrate IDs to `set2.<Card>` + legacy alias map + `Card Art/set2/`, **2A** `"set2"` / `"Set 2"`, **3A** move 10 dual-color choice+creation Tomes to Set 2 [67 cards] & keep 10 pure `Gain {X}{Y}` + `UniversalCompendium` in Set 1, **4A** Set 1 only by default + Set 1+2 toggle & replace `AiPlayer` `CrimsonWarmonger`)
- **Priority:** `P2`
- **Branch:** `work/omen-set-001`
- **Dependencies:** `OMEN-SERVER-001` (done, `68af7ce`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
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
1. **Mandatory Design Decisions (Escalate First per `AGENTS.md` §2):**
   - **Card ID stability vs. set prefix:** Keep stable `base.<Card>` IDs with a `set: "set2"` metadata field vs. migrating IDs to `set2.<Card>` (plus legacy alias map for saved decks/replays).
   - **Set 2 identifier & name:** Exact set code/name (e.g., `set2` / named expansion) and whether dual-color Tomes (`Study: Gain {X}{Y}`) move to Set 2 alongside multicolored Units/Assets/Actions or remain in Set 1.
   - **Format & Draft/Constructed pool rules:** Whether Set 1 Draft / Constructed excludes Set 2 by default or allows toggling sets.
2. **Cross-Stack Implementation (Post-Ruling):** Update `Guides/omen_cards.json`, Server set/card registration & Draft/Constructed pool builders, Client Collection/DeckBuilder set filters & artwork path resolution, `Scripts/artwork_audit.py` & catalogue tests, and `Website/` gallery filters.

## Acceptance Criteria

- [ ] Inventory all multicolored cards (and dual-color Tomes) in `Guides/omen_cards.json` and escalate Set 2 ID/prefix, Tome inclusion, and format-legality rulings for explicit user approval before editing code/data.
- [ ] Move all approved multicolored cards to Set 2 cleanly across `Guides/omen_cards.json`, `Server/`, `Client/`, `Card Art/` (if path-partitioned), and `Website/` with zero orphaned art or broken starter decks.
- [ ] Pass full local verification (`mvn -B -o test`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/artwork_audit.py`, `Scripts/client_asset_audit.py`, and `python3 -B -W error -m unittest discover -s Scripts -v`).
