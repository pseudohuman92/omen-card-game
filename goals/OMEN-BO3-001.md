# Goal: OMEN-BO3-001 — Best-of-3 Match Variants & 15-Card Sideboarding

- **Goal ID:** `OMEN-BO3-001`
- **Status:** `Approved / Queued (Wave 9A)` (rules approved by user 2026-12-11: **BO3-1A** max 3 copies across main+sideboard combined, **BO3-2** loser of previous game automatically plays first, **BO3-3A** asymmetric swaps keeping main ≥45 & sideboard ≤15 + 120s timer + auto-revert, **BO3-4A** Draft Bo3 uses remaining 40-card drafted pool as sideboard)
- **Priority:** `P2`
- **Branch:** `work/omen-bo3-001`
- **Dependencies:** `OMEN-SEC-001`, `OMEN-DB-001`, `OMEN-RANK-001`, `OMEN-RUNS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/OMEN_Rules_Reference.md`
  - `Guides/docs/BO3_SIDEBOARD_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/DeckBuilder/`
  - `Client/src/GameBoard/`
  - `Client/src/MainMenu/`
  - `Client/tests/`
  - `goals/OMEN-BO3-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `Client/src/DeckBuilder/`.

## Scope & Standing Invariants

Add **Best-of-3 (Bo3)** match variants with **15-card sideboards** across Constructed (and optionally Draft / Tournament Runs), preserving Bo1 as a supported mode:
1. **Phase 1 — Rules Design Gate (Explicit User Approval Required per Standing Directive):**
   - Escalate rules-level Bo3 & sideboarding decisions before editing `Guides/OMEN_Rules_Reference.md` or production code:
     1. **Copy-Limit Rule:** Max 3 copies per canonical card across `main deck + 15-card sideboard` combined (standard CCG rule) vs. separate.
     2. **Game 2 / Game 3 Play-or-Draw Choice:** Loser of previous game chooses first/second vs. strict alternating.
     3. **Between-Game Sideboarding Rules:** Must maintain ≥45 main-deck cards and ≤15 sideboard cards (free 1-for-1 or asymmetric swaps from registered 15-card pool), sideboard timer (e.g., 120s), and auto-revert to registered main deck at match end.
     4. **Draft Bo3:** Whether Draft Bo3 uses remaining drafted cards as the sideboard (matching existing `DeckBuilder` draft pool) vs. fixed 15-card cap.
2. **Phase 2 — Server, Protocol & Client Implementation:**
   - **Deck Format & Validation (`Server/` + `DeckBuilder`):** Support optional up-to-15-card sideboard in saved decks (`.deck` & `OMEN-DB-001` `DeckRepository`) and server-authoritative legality checks.
   - **Bo3 Series Orchestration (`Server/`):** Track series score (`2` game wins to take the match), transition cleanly into a timed server-authoritative sideboarding phase between games, validate submitted sideboarded configurations against the registered main+sideboard pool, and start Game 2 / Game 3 on the same series session (updating `OMEN-RANK-001` / `OMEN-RUNS-001` once per completed Bo3 match).
   - **Additive Protocol & Client Sideboarding UI (`Proto` + `Client/`):** Add additive Bo3 / sideboarding protobuf messages (never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`), add Main/Sideboard tab in `DeckBuilder`, and build a clean Dark Low Fantasy between-game Sideboarding overlay reusing `DeckBuilder` mechanics (`xvfb-run -a` verified).

## Acceptance Criteria

- [ ] **Phase 1:** Escalate Bo3 & 15-card sideboarding rules decisions and record approved rulings in `Guides/OMEN_Rules_Reference.md`.
- [ ] **Phase 2:** Server-authoritative Bo3 series lifecycle, 15-card sideboard legality & swap validation, timed between-game sideboarding, and Game 2/3 transitions implemented and tested.
- [ ] Additive protobuf messages added without tag reuse (`Scripts/protocol_schema.py --check` passes); `DeckBuilder` supports 15-card sideboards and between-game sideboarding UI (`xvfb-run -a` verified).
- [ ] Pass full local verification (`mvn -B -o test`, `Client/` headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
