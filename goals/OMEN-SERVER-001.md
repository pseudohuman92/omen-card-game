# Goal: OMEN-SERVER-001 — Constructed Deck Legality, Draft Heap-Leak Fix & Starter Decks

- **Goal ID:** `OMEN-SERVER-001`
- **Status:** `Planned` (Wave 3B; P1 server integrity — trimmed post-`OMEN-QA-003`)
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
  - `goals/OMEN-SERVER-001.md`
- **Conflicts With (Serialize):** `OMEN-SERVER-OBS-001` (`GameServer.java`, `Draft.java`). Disjoint from `Client/src/`, `Client/assets/`, `Website/`, `Guides/`, `.github/`.

## Scope & Standing Invariants

*(Note: `OMEN-QA-003` already fixed renamed-card canonical ID resolution in `HelperFunctions`/`Deck` and `GeneralEndpoint` `JOINQUEUE` `VIOLATED_POLICY` close.)*
Complete remaining server matchmaking & deck integrity fixes:
1. **Constructed deck legality at queue entry (`GameServer.java`, `Deck.java`):** Enforce authoritative Constructed deck rules from `Guides/OMEN_Comprehensive_Rulebook.md` §1300 (minimum size, max copies per card, no generated-only/token cards, valid card IDs) *before* enqueueing `Bo1Constructed` or starting `AiGame`, rejecting cleanly without crashing pairing for other players.
2. **Draft heap-leak eviction (`GameServer.java`, `Draft.java`):** Deterministically evict completed and abandoned drafts from `GameServer.drafts` (currently 0 `remove` calls).
3. **5 legal mono-faction starter decks (`Client/decks/`):** Replace broken/legacy starter decks (`Purple Deck.deck`, `Yellow Deck.deck`, 21-card `New Deck.deck`) with 5 legal mono-faction starter decks (Blue/Green/Black/Red/Yellow) verified against `Guides/omen_cards.json` and the server Constructed validator.

## Acceptance Criteria

- [ ] Server validates Constructed decks at queue entry (`Bo1Constructed`, `AiGame`) and rejects illegal sizes, excess copies, unknown IDs, generated-only cards, and tokens cleanly before match pairing.
- [ ] Completed and abandoned drafts are deterministically evicted from `GameServer.drafts` (covered by unit tests).
- [ ] All bundled `Client/decks/*.deck` starter decks represent the 5 active OMEN factions and pass server Constructed validation and `Guides/omen_cards.json` checks.
- [ ] Full impacted local verification passes (`mvn -B -o test`, `Client/` suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
