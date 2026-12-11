# OMEN Ranked Matchmaking & Rating System Design (`OMEN-RANK-001`)

**Status:** Approved (`RANK-1A`, 2026-12-11)  
**Scope:** Server-authoritative PvP rating engine, expanding-window skill-based matchmaking, DynamoDB/in-memory persistence, additive protobuf wire contract, and Godot client rank presentation.

---

## 1. Approved Tier Ladder (`RANK-1A`)

OMEN uses a seven-tier Dark Low Fantasy ladder with three divisions (`III`, `II`, `I`) for `Initiate` through `Sovereign`, and an undivided rating-ordered `Apex` tier at the top:

| Tier | Division III | Division II | Division I | Notes |
|---|---|---|---|---|
| **Initiate** | `100 – 1099` | `1100 – 1199` | `1200 – 1299` | Default starting rating `1200` (`Initiate I`) |
| **Operative** | `1300 – 1399` | `1400 – 1499` | `1500 – 1599` | |
| **Analyst** | `1600 – 1699` | `1700 – 1799` | `1800 – 1899` | |
| **Warden** | `1900 – 1999` | `2000 – 2099` | `2100 – 2199` | |
| **Arbiter** | `2200 – 2299` | `2300 – 2399` | `2400 – 2499` | High-rank K-factor stability band |
| **Sovereign** | `2500 – 2599` | `2600 – 2699` | `2700 – 2799` | High-rank K-factor stability band |
| **Apex** | `2800+` (no division) | — | — | Rating-ordered top tier |

- **Rating Floor:** `100` (a player's rating never drops below `100`).
- **Default Unranked Profile:** `rating = 1200`, `rd = 350`, `tier = "Initiate"`, `division = "I"`, `wins = 0`, `losses = 0`, `provisional = true`.

---

## 2. Strict Mode Separation & Non-PvP Exclusion

Constructed PvP and Draft PvP are tracked as completely independent ladders on each player's profile:

| `GameType` | Ladder Mutated | Notes |
|---|---|---|
| `BO1_CONSTRUCTED` | **Constructed** | Ranked PvP only (2 distinct human sessions) |
| `P2_DRAFT_GAME` | **Draft** | Ranked PvP only (2 distinct human sessions) |
| `P2_DRAFT` | None | Draft pick phase uses Draft MMR for queue pairing, but does not mutate rating |
| `AI_BO1_CONSTRUCTED` | None | Excluded |
| `AI_VS_AI` | None | Excluded |
| `AI_DRAFT` / `AI_DRAFT_GAME` | None | Excluded |
| `TUTORIAL` | None | Excluded |
| `NOGAME` / Solitaire | None | Excluded |

---

## 3. Deterministic Rating Formula (Elo with RD-Driven Provisional K-Factor)

Given two human players $A$ and $B$ with pre-match ratings $R_A, R_B$, rating deviations $\text{RD}_A, \text{RD}_B \in [50, 350]$, and completed ladder games $G_A, G_B$:

1. **Expected Score:**
   $$E_A = \frac{1}{1 + 10^{(R_B - R_A) / 400}}, \qquad E_B = 1 - E_A$$
2. **Effective K-Factor ($K_i$):**
   - **Provisional ($G_i < 10$):** $K_i = 48$ (rapid placement convergence).
   - **High-Rank ($G_i \ge 10$ and $R_i \ge 2200$):** $K_i = 16$ (anti-volatility at Arbiter/Sovereign/Apex).
   - **Standard ($G_i \ge 10$ and $R_i < 2200$):**
     $$K_i = 24 + \operatorname{round}\!\left(16 \cdot \frac{\text{RD}_i - 50}{300}\right) \in [24, 40]$$
3. **Rating Update ($S_i \in \{1, 0\}$):**
   - $\Delta_i^{\text{raw}} = \operatorname{round}(K_i \cdot (S_i - E_i))$
   - Decisive-match floor: winner gains at least $+1$; loser loses at least $-1$ (clamped by `RATING_FLOOR = 100`).
   - $R_i' = \max(100, R_i + \Delta_i)$, with reported $\Delta_i = R_i' - R_i$.
4. **RD Decay:**
   - $\text{RD}_i' = \max(50, \text{RD}_i - 25)$ after each completed ranked match.
   - A player is marked `provisional = (wins + losses) < 10`.

---

## 4. Expanding-Window Skill-Based Matchmaking (`RankedMatchmakingQueue`)

Both `BO1_CONSTRUCTED` and `P2_DRAFT` queues use `RankedMatchmakingQueue` with an injectable `LongSupplier clockMillis`:

- **Initial Window ($t = 0\text{s}$):** $\pm 100$ MMR.
- **Expansion Curve:** $+50$ MMR per $10\text{s}$ waited:
  $$W(t) = 100 + \left\lfloor \frac{\max(0, t_{\text{ms}})}{10{,}000} \right\rfloor \cdot 50$$
- **Low-Population Unbounded Fallback:** After $180\text{s}$ ($3\text{ minutes}$) of waiting, a player's window becomes unbounded (`Integer.MAX_VALUE`) so queues never starve.
- **Compatibility:** Two distinct players $A$ and $B$ can pair at time $T$ iff:
  $$|R_A - R_B| \le \max\big(W(T - t_A),\, W(T - t_B)\big)$$
- **Pairing Priority:** Among all compatible candidates, pair the **smallest $|R_A - R_B|$** first; break ties by **longest wait time** (earliest enqueue timestamp), then queue order.
- **Anti-Exploit Guards:**
  - Duplicate queue submissions by the same `sessionId` (or same `username` when unauthenticated in legacy tests) are ignored without altering existing queue entries.
  - A player can never be paired with themselves.
  - Disconnecting removes the player from all queues immediately.
- **Sweep Cadence:** `GameServer` attempts pairing immediately on `joinQueue(...)` and runs a periodic daemon sweep every `2s` (shut down cleanly on `GameServer.shutdown()`).

---

## 5. Persistence Schema Extensions (`OMEN-DB-001`)

### `PlayerProfileRecord` (`<prefix>profiles`, PK: `playerId`)
Additive attributes (all optional on read with backward-compatible defaults `1200 / 350 / "Initiate" / "I" / 0 / 0`):
- Constructed: `constructedRating`, `constructedRd`, `constructedTier`, `constructedDivision`, `constructedWins`, `constructedLosses`
- Draft: `draftRating`, `draftRd`, `draftTier`, `draftDivision`, `draftWins`, `draftLosses`

`ProfileRepository.updateRank(playerId, ladder, updatedRank, updatedAtEpochMs)` performs an atomic DynamoDB `UpdateItem` (and atomic `ConcurrentHashMap.compute` in memory) for only the affected ladder.

### `MatchSummaryRecord` (`<prefix>matches`)
Additive attribute `rankDeltas` (DynamoDB `M` map keyed by `playerId`), storing per-player `ladder`, `oldRating`, `newRating`, `delta`, `oldTier`, `newTier` on ranked PvP matches. Omitted on AI/Tutorial/legacy records.

---

## 6. Protocol Contract (`Server/src/main/proto/`)

All additions are strictly additive with zero tag reuse:
- `Types.proto`: `RankLadder` enum, `RankInfoP` message (tags `1..7`), `RankUpdateP` message (tags `1..11`).
- `ServerMessages.proto`: `LoginResponse` adds `RankInfoP constructedRank = 6;` and `RankInfoP draftRank = 7;`.
- `ServerGameMessages.proto`: `GameEnd` adds `RankUpdateP rankUpdate = 4;` (populated only on ranked PvP matches).

---

## 7. Client UI (`Client/`)

- **MainMenu (`RankBadgePanel`):** Displays Constructed and Draft tier badges, ratings, and W-L records in Dark Low Fantasy obsidian/brass styling (`ThemeManager`), anchored top-left with safe-area awareness.
- **GameBoard (`GameEnd` Overlay):** Displays post-match ladder, rating delta (`old -> new (+/-delta)`), and tier badge / promotion or demotion callout for PvP matches; completely omitted for AI, AI-vs-AI, Solitaire, and Tutorial matches.
