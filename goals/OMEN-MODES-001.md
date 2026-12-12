# Goal: OMEN-MODES-001 — Runtime Set 2 Formats, 6-Pack Sealed, `CancelQueue` & Upgraded AI

- **Goal ID:** `OMEN-MODES-001`
- **Status:** `Approved / Queued (Wave 12A)` (rules/design gate approved by user 2026-12-11: **Expanded Set 1+2 default format** with Set 1 Standard selectable toggle; **6-Pack Sealed = 6 × 10-card packs [60-card pool, guaranteed color/Tome collation, 30–40 card deck, remaining pool as sideboard]** playable Bo1/Bo3 and 7W/3L Sealed Run)
- **Priority:** `P1`
- **Branch:** `work/omen-modes-001`
- **Dependencies:** `OMEN-SET-001` (done), `OMEN-BO3-001` (done), `OMEN-RUNS-001` (done), `OMEN-VISUAL-QA-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/SEALED_AND_FORMATS_DESIGN.md`
  - `Guides/OMEN_Rules_Reference.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/Runs/`
  - `Client/decks/`
  - `Client/tests/`
  - `goals/OMEN-MODES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/{server,ai}/`, or `Client/src/DeckBuilder/`.

## Scope & Standing Invariants

Unlock Set 2 at runtime, ship 6-Pack Sealed, add universal queue cancellation, and upgrade AI across Set 2 & Bo3:
1. **Runtime Format Selection:** Replace JVM-flag-only Set 2 gating (`HelperFunctions.getDefaultLegalSets()`) with explicit runtime format selection (`EXPANDED_ALL` Set 1+2 default, `SET1_STANDARD` toggle) validated server-side across Casual, Ranked, Runs, Bo3, Draft, and AI.
2. **6-Pack Sealed Mode:** Seeded `MatchRng` 6×10-card Sealed pool generation (60 cards, color/Tome collation), 30–40 card pool deckbuilding (`DeckBuilder` Sealed mode), remaining pool as between-match/Bo3 sideboard, playable standalone or as a 7W/3L Sealed Run; record rules in `Guides/OMEN_Rules_Reference.md` & `Guides/docs/SEALED_AND_FORMATS_DESIGN.md`.
3. **Universal `CancelQueue`:** Additive `CancelQueue` supporting `BO1_CONSTRUCTED`, `BO3_CONSTRUCTED`, and `P2_DRAFT` without dropping WebSocket connections.
4. **Upgraded AI & Gauntlet:** Expose `Novice` (`BASELINE`) / `Standard` (`IMPROVED`) / `Tactical` AI difficulty tiers, 15 mono + Set 2 hybrid AI archetype decks, real between-game AI Bo3 sideboarding (fixing `startAiBo3DraftGame` empty sideboard and `Bo3Series.recordGameOutcome` auto-ready), `Shrapnel`/`Lien`/`Lockdown`/`Displace`/hybrid valuation in `AiStrategy` & `DraftAi`, and a **Run vs. AI Practice / Gauntlet** mode.

## Acceptance Criteria

- [ ] Runtime `EXPANDED_ALL` (default) vs `SET1_STANDARD` format selector validated server-side across all queues, DeckBuilder, Draft, and AI.
- [ ] 6-Pack Sealed (60-card pool → 30–40 deck + pool sideboard) and universal `CancelQueue` work end-to-end; rules recorded in `OMEN_Rules_Reference.md`.
- [ ] AI supports difficulty tiers, 15 mono + Set 2 hybrid decks, new-keyword scoring, real Bo3 sideboarding, and AI Gauntlet Run practice.
- [ ] Full Server, Protocol, Client, Integration (`--port 0`), and `xvfb-run -a` visual checks pass.
