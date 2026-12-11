# Goal: OMEN-SERVER-001 — Constructed Deck Legality, Draft Heap-Leak Fix & Starter Decks

- **Goal ID:** `OMEN-SERVER-001`
- **Status:** `Verified (Ready for Merge)` (Wave 3B; P1 server integrity — trimmed post-`OMEN-QA-003`)
- **Priority:** `P1`
- **Branch:** `work/omen-server-001`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/server/GameServer.java`
  - `Server/src/main/java/com/visitor/game/Deck.java`
  - `Server/src/main/java/com/visitor/game/Draft.java`
  - `Server/src/test/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/game/DeckTest.java`
  - `Client/decks/`
  - `Client/tests/integration_smoke.gd`
  - `Guides/OMEN_Comprehensive_Rulebook.md` (§1302.3 ruling only)
  - `goals/OMEN-SERVER-001.md`
- **Conflicts With (Serialize):** `OMEN-SERVER-OBS-001` (`GameServer.java`, `Draft.java`). Disjoint from `Client/src/`, `Client/assets/`, `Website/`, `.github/`.

## Scope & Standing Invariants

*(Note: `OMEN-QA-003` already fixed renamed-card canonical ID resolution in `HelperFunctions`/`Deck` and `GeneralEndpoint` `JOINQUEUE` `VIOLATED_POLICY` close.)*
Complete remaining server matchmaking & deck integrity fixes:
1. **Constructed deck legality at queue entry (`GameServer.java`, `Deck.java`):** Enforce authoritative Constructed deck rules from `Guides/OMEN_Comprehensive_Rulebook.md` §1302.3 (approved 2026-12-10: minimum 45 cards, no maximum, max 3 copies per canonical card, valid `base.*` card IDs only, no generated-only/token cards) *before* enqueueing `Bo1Constructed` or starting `AiGame` (`AI_BO1_CONSTRUCTED`, including non-empty `aiDecklist`), rejecting cleanly via `IllegalArgumentException` without crashing pairing for other players.
2. **Draft heap-leak eviction (`GameServer.java`, `Draft.java`):** Deterministically evict and close completed (`startAiDraftGame`, `joinP2DraftGameQueue`) and abandoned (profile disconnect with no remaining connected humans, superseded AI draft start, and deterministic TTL sweep) drafts from `GameServer.drafts`.
3. **5 legal mono-faction starter decks (`Client/decks/`):** Replace broken/legacy starter decks (`Purple Deck.deck`, `Yellow Deck.deck`, 21-card `New Deck.deck`) with 5 legal 48-card mono-faction starter decks (`Blue Deck.deck`, `Green Deck.deck`, `Purple Deck.deck`, `Red Deck.deck`, `Yellow Deck.deck`) verified against `Guides/omen_cards.json` and `Deck.validateConstructedDecklist`.

## Acceptance Criteria

- [x] Server validates Constructed decks at queue entry (`Bo1Constructed`, `AiGame`) and rejects illegal sizes, excess copies, unknown IDs, generated-only cards, and tokens cleanly before match pairing.
- [x] Completed and abandoned drafts are deterministically evicted from `GameServer.drafts` (covered by unit tests).
- [x] All bundled `Client/decks/*.deck` starter decks represent the 5 active OMEN factions and pass server Constructed validation and `Guides/omen_cards.json` checks.
- [x] Full impacted local verification passes (`mvn -B -o test`, `Client/` suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Local Verification (2026-12-11)

- `python3 .agents/scripts/goal_ctl.py verify OMEN-SERVER-001 --cwd /tmp/omen-wt/omen-server-001`:
  - `server`: `1302` tests, `0` failures, `0` errors, `0` skipped (`37.2s`)
  - `client` (11/11 headless suites: `regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`): all `PASS`
  - `integration:full` (`Scripts/run_backend_integration.py --port 0`): `120` checks, `0` failures (`121.8s`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python`:
  - `python(test_*.py)`: `59` tests, `0` failures, `0` errors, `0` skipped (`4.2s`)
