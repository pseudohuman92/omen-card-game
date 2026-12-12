# Goal: OMEN-NET-TERMINOLOGY-001 — Idle WebSocket Keepalive, Void→Discard Rename & Action Terminology Parity

- **Goal ID:** `OMEN-NET-TERMINOLOGY-001`
- **Status:** `Approved / Queued (Wave 12C — After CLIENT-POLISH-002)` (split from `OMEN-CLIENT-POLISH-002` during 2026-12-12 goal restructuring; explicit user terminology ruling: rename `Void` → `Discard`)
- **Priority:** `P1`
- **Branch:** `work/omen-net-terminology-001`
- **Dependencies:** `OMEN-MODES-001`, `OMEN-CLIENT-POLISH-002`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Guides/OMEN_Rules_Reference.md`
  - `Guides/OMEN_Card_Text_Conventions.md`
  - `Guides/omen_cards.json`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/GlobalScripts/`
  - `Client/src/Tutorial/`
  - `Client/src/GameSocket.gd`
  - `Client/tests/`
  - `goals/OMEN-NET-TERMINOLOGY-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/java/com/visitor/{server,card,game}/`, `Guides/omen_cards.json`, or `Client/src/{Cards,GameBoard}/`.

## Scope & Standing Invariants

Deliver the 3 cross-stack connection-stability and terminology-parity fixes in one surgical P1 vertical slice (split out of `OMEN-CLIENT-POLISH-002` so Client visual polish can run in parallel with `OMEN-BALANCE-003` and `OMEN-ALT-ART-STYLES-001`):

1. **Prevent WebSocket Disconnection Due to Idleness (`Server/` + `Client/`):**
   - Implement periodic WebSocket heartbeat/ping-pong keepalive across `GeneralEndpoint`, `GameEndpoint`, `DraftEndpoint`, `SpectatorEndpoint`, `SocketTransport.gd`, `GameSocket.gd`, and `RankedProfileSocket.gd`, plus generous Jetty idle-timeout configuration (`setMaxIdleTimeout`), ensuring idle clients in menus, DeckBuilder, Draft, or long turns never disconnect from Jetty or reverse-proxy idle timeouts.
2. **Rename `Void` → `Discard` Across Rules, Cards, Logs & UI (User Ruling 2026-12-12):**
   - Rename user-facing `"Void"` zone labels, pile headers, tabs, action log strings, tooltips, and card/rules text (`Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/omen_cards.json`, `Server/` card text, `Client/src/` `DiscardPile.gd`, `Popup.gd`, `BoardActionLog.gd`, `GameBoard.gd`, `Tutorial`) to **`"Discard"`** while preserving wire/proto field compatibility cleanly.
3. **Eliminate Legacy `'Cantrip Spell'` & `'Ritual Spell'` Discrepancies:**
   - Audit and fix every remaining `'Cantrip Spell'` / `'Ritual Spell'` string across `Server/` (`Card.java`, card classes, subtypes/type display), `Guides/omen_cards.json`, and `Client/src/` (`CardScript.gd`, `CardPreview.gd`, type badges/nameplates) so all cards display canonical **`Fast Action`** / **`Action`** terminology, guarded by an automated regression test.

## Acceptance Criteria

- [ ] Idle WebSocket keepalive prevents spurious idle disconnects across all endpoints (covered by JUnit + headless socket tests).
- [ ] User-facing `"Void"` is renamed to `"Discard"` across UI, rules/card text, JSON, and logs while preserving wire compatibility.
- [ ] Zero `'Cantrip Spell'` or `'Ritual Spell'` strings remain anywhere in Server, `Guides/omen_cards.json`, or Client (guarded by automated regression tests).
- [ ] Full local verification passes (`Server` Maven, Client `11/11` headless suites, `integration:full` `--port 0`, `protocol_schema.py --check`, and Python suites).
