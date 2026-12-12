# Goal: OMEN-NET-TERMINOLOGY-001 — Idle WebSocket Keepalive, Void→Discard Rename & Action Terminology Parity

- **Goal ID:** `OMEN-NET-TERMINOLOGY-001`
- **Status:** `Completed (Ready for Merge — Verified Locally 2026-12-12)` (split from `OMEN-CLIENT-POLISH-002` during 2026-12-12 goal restructuring; explicit user terminology ruling: rename `Void` → `Discard`)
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

- [x] Idle WebSocket keepalive prevents spurious idle disconnects across all endpoints (covered by JUnit + headless socket tests).
- [x] User-facing `"Void"` is renamed to `"Discard"` across UI, rules/card text, JSON, and logs while preserving wire compatibility.
- [x] Zero `'Cantrip Spell'` or `'Ritual Spell'` strings remain anywhere in Server, `Guides/omen_cards.json`, or Client (guarded by automated regression tests).
- [x] Full local verification passes (`Server` Maven, Client `11/11` headless suites, `integration:full` `--port 0`, `protocol_schema.py --check`, and Python suites).

## Local Verification (2026-12-12)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` → `PASS | tests=1655 | failures=0 | errors=0 | skipped=0` (incl. `WebSocketKeepaliveAndTerminologyTest` 4/4 and `StrainCardsTest` 14/14).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all` → `PASS` `11/11` headless suites (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` → `PASS | tests=120 | failures=0 | errors=0 | skipped=0`.
- `python3 Scripts/protocol_schema.py --check` → `PASS` (exit 0).
- `python3 Scripts/run_backend_integration.py --root . --report /tmp/net_term_int.json --port 0 --scenario full` → `PASS` (`import=passed, server=passed, checks=146, failures=0`).
