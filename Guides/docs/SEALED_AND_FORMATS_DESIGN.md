# OMEN Runtime Formats, 6-Pack Sealed, Universal `CancelQueue` & Upgraded AI (`OMEN-MODES-001`)

> **Status:** Approved & Implemented (2026-12-12).
> **Authoritative Rules Summary:** See [`OMEN_Rules_Reference.md`](../OMEN_Rules_Reference.md).

## 1. Runtime Card Format Selection (`CardFormat`)

Previously, Set 2 (`set2.*`) legality was gated solely behind a JVM startup property (`-Domen.sets.includeSet2=true`). `OMEN-MODES-001` replaces JVM-only gating with an explicit, server-validated runtime `CardFormat` enum carried across queues, DeckBuilder, Draft, Sealed, Private Lobbies, Tournament Runs, and AI matches:

| Proto Enum | Legal Sets | Default | Description |
| --- | --- | --- | --- |
| `CARD_FORMAT_EXPANDED_ALL` (`1`) | `base`, `set2` | **Yes** (`UNSPECIFIED` normalizes here) | Full Set 1 + Set 2 multicolor card pool |
| `CARD_FORMAT_SET1_STANDARD` (`2`) | `base` | Toggleable | Set 1 (`base.*`) mono-faction format |

### Server Enforcement Invariants
1. **Deck & Sideboard Validation:** Every Constructed queue (`BO1_CONSTRUCTED`, `BO3_CONSTRUCTED`, `AI_BO1_CONSTRUCTED`, `AI_BO3_CONSTRUCTED`, `AI_VS_AI`, `StartRun`, `CreatePrivateLobby`, `JoinPrivateLobby`) validates both Main Deck and Sideboard strictly against `CardFormatRules.legalSetsFor(cardFormat)`. Submitting any `set2.*` card into `CARD_FORMAT_SET1_STANDARD` is rejected server-side.
2. **Matchmaking Segregation:** All PvP queues (`Bo1ConstructedQueue`, `Bo3ConstructedQueue`, `P2DraftQueue`, `SealedBo1Queue`, `SealedBo3Queue`, `RankedMatchmakingQueue`, `RunMatchmakingQueue`) partition matchmaking by normalized `CardFormat` so `SET1_STANDARD` players never pair against `EXPANDED_ALL` players.
3. **Limited Pool Generation:** Draft (`Draft`) and Sealed (`SealedPoolGenerator`) draw packs exclusively from `CardFormatRules.legalSetsFor(cardFormat)` (excluding tokens and `generatedOnly` cards).

---

## 2. 6-Pack Sealed Mode

### Pack Collation & Pool Structure
- **Pool Size:** **60 cards**, generated deterministically from a seeded `MatchRng` across **6 × 10-card packs**.
- **Guaranteed Collation per 10-Card Pack:**
  1. **5 Color Slots:** 1 unique card of each Knowledge color (`PURPLE`, `GREEN`, `RED`, `BLUE`, `YELLOW`).
  2. **1 Tome Slot:** 1 Tome card (guaranteed when Tomes exist in the legal format pool).
  3. **4 Flex Slots:** 4 additional unique-within-pack legal cards (preferring 1 dual-color/hybrid card when `CARD_FORMAT_EXPANDED_ALL` is active, then uniform from the remaining legal pool).
- **Immutability & Ownership:** Opening a Sealed pool (`OpenSealedPool` → `SealedPoolResponse`) registers an immutable session-owned `SealedPoolRecord` on `GameServer` identified by `poolId`.

### Deckbuilding & Sideboarding
- **Main Deck:** **30 to 40 cards** chosen strictly from the player's owned 60-card Sealed pool (`DeckBuilder` Sealed mode).
- **Sideboard:** All remaining cards from the 60-card pool (`20 to 30` cards) automatically form the player's sideboard.
- **Bo3 & Sealed Run Reconfiguration:**
  - In **Bo3 Sealed** (`SEALED_BO3`, `AI_SEALED_BO3`), players may perform asymmetric between-game swaps within the standard 120-second timer provided `30 <= |postMain| <= 40` and `postMain ∪ postSideboard == exact 60-card pool`.
  - In **7W/3L Sealed Runs** (`RUN_FORMAT_SEALED`), players may edit their 30–40 card active deck between matches from their immutable 60-card pool via `UpdateDraftRunDeck`.

---

## 3. Universal `CancelQueue`

- Clients send `ClientMessage.cancelQueue(CancelQueue { gameType })` over the active profile WebSocket without closing or reconnecting the socket.
- `gameType = NOGAME` cancels any active PvP queue (`BO1_CONSTRUCTED`, `BO3_CONSTRUCTED`, `P2_DRAFT`, `P2_DRAFT_GAME`, `P2_BO3_DRAFT_GAME`, `SEALED_BO1`, `SEALED_BO3`) held by the session; specifying a concrete `GameType` cancels only that queue.
- The server responds with `ServerMessage.cancelQueueResponse(CancelQueueResponse { cancelled, gameType, statusMessage })` while keeping the WebSocket session authenticated and ready to re-queue immediately.

---

## 4. Upgraded AI, 15 Archetype Decks, Real Bo3 Sideboarding & AI Gauntlet

1. **Three Selectable AI Difficulty Tiers (`AiDifficulty` → `AiStrategy.StrategyProfile`):**
   - `AI_DIFFICULTY_NOVICE` (`BASELINE`): Pre-upgrade heuristic baseline.
   - `AI_DIFFICULTY_STANDARD` (`IMPROVED`, default): OMEN-aware curve, study, and combat heuristics.
   - `AI_DIFFICULTY_TACTICAL` (`TACTICAL`): Enhanced lethal-on-board detection, threat-prioritized removal, sharper combat trick timing, and tighter energy efficiency.
2. **15 Canonical AI Archetype Decks (`AiDeckCatalog`):**
   - 5 mono-faction Set 1 decks (`base.*`, legal in both `SET1_STANDARD` and `EXPANDED_ALL`) + 10 dual-faction Set 2 hybrid decks (`base.*` + `set2.*`, covering all 10 color pairs in `EXPANDED_ALL`), each with a 45-card Main Deck and 15-card Sideboard validated under `BO3-1A`.
3. **Real Between-Game AI Bo3 Sideboarding (`AiSideboarder`):**
   - Fixed `startAiBo3DraftGame` to populate the AI's unused drafted cards as its actual sideboard instead of an empty list.
   - Removed immediate `seat.ready = seat.ai` auto-ready in `Bo3Series.recordGameOutcome`; instead, `GameServer.handleBo3GameEnded` invokes `AiSideboarder` using the opponent's last `GameStateP` snapshot to perform legal matchup-aware swaps before locking in via `series.submitSideboard(..., true)`.
4. **Set 2 Keyword & Hybrid Valuation (`AiStrategy` & `DraftAi`):**
   - Added explicit scoring for `Shrapnel`, `Lien`, `Lockdown`, `Displace`, and dual-color hybrid synergy.
5. **Run vs. AI Practice / Gauntlet (`RUN_FORMAT_AI_GAUNTLET` & `StartRun.vsAi`):**
   - Allows players to run a full 7-Win / 3-Loss Constructed, Draft, or Sealed practice gauntlet against tiered AI opponents with immediate match starts (no PvP queue wait) and atomic run win/loss settlement.

---

## 5. Activated vs. Triggered Ability Stack Rule (2026-12-12)

> **Authoritative Ruling:** **Activated abilities use the stack; triggered abilities do not use the stack and resolve immediately.**

Engine audit verified that `ActivatedAbility.activate()` universally places an `AbilityCard` onto the LIFO stack (respondable by Fast Actions) and fixed `FleshHarvester`'s `Harvest` triggered ability (the sole card-level violation) so all triggered abilities resolve immediately without entering the stack.
