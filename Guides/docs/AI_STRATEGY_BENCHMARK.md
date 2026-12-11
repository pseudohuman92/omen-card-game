# OMEN AI Strategy Audit, Principles & Paired-Seed Benchmark (`OMEN-AI-002`)

## 1. Standing Invariants (Preserved 100%)

1. **Server-Authoritative Legality:** `AiStrategy` reads legality flags (`canPlay`, `canStudy`, `canActivate`, `canAttack`, `canBlock`), `possibleTargets`, `possibleBlockTargets`, and `activateTargets` directly from the authoritative engine snapshot and never mutates `Game` state directly.
2. **Hidden-Information Boundaries:** `AiStrategy.respond(ServerGameMessage, UUID, StrategyProfile)` operates strictly on the viewer-visible protobuf snapshot (`Types.GameStateP` built by `Game.toGameState(viewerId, false)`). Opponent hand cards are only visible when explicitly authorized by `OMEN-REVEAL-001`; unrevealed opponent hand and library contents are never accessed.
3. **Deterministic Reproducibility:** Zero randomness in `AiStrategy` or `DraftAi`; all tie-breaking uses deterministic card/target IDs so identical `MatchRng` seeds produce identical games and telemetry.

---

## 2. Audit of Pre-`OMEN-AI-002` Baseline Weaknesses

### 2.1 Match AI (`AiStrategy` Baseline)
1. **Blind Index-0 Study (`bestStudy`):** Studied the first studiable card in hand (`index 0`) unconditionally, ignoring `studyScore()`, throwing away Turn-1 curve plays and late-game bombs, and continuing to study away live gas in late-game topdeck wars.
2. **Knowledge Selection Self-Counting (`bestKnowledge`):** Included the card being studied when scoring Knowledge demand, over-crediting colors for a card that was leaving hand.
3. **Shield vs. Deadly Combat Math Bug (`diesFrom`):** Treated `Deadly && damage > 0` as lethal even when `target.shield >= damage`. In OMEN (`StagedDamagePlan`), Shield absorbs damage before Health and Deadly only kills when `damage > shield` (non-zero health damage).
4. **Backwards Trample Blocking Math (`blockScore`):** Scored Trample blocks using `max(0, attack - effectiveHealth(blocker))` instead of `min(attack, effectiveHealth(blocker))`, preferring *smaller* blockers that absorbed *less* Trample damage.
5. **No Team-Lethal Alpha-Strike or Anti-Lethal Blocking:** Evaluated attackers and blockers in isolation (`health <= singleAttacker.attack`), missing guaranteed multi-unit lethal attacks and failing to chump-block when combined incoming damage was lethal.
6. **Suboptimal Greedy 1-to-1 Blocking:** Used greedy edge sorting without checking global 1-to-1 matching optimality (OMEN strictly enforces 1 blocker per attacker).
7. **Single-Target Damage Assignment (`assignDamage`):** Dumped all combat damage onto one target instead of assigning exact lethal (`shield + health`) to a blocker and routing Trample overflow to the opponent.
8. **Essence-Curve & Sequencing Flaws:** Penalized card cost linearly (`-cost * 0.33`) instead of rewarding Essence utilization and 2-card turns; ignored `Command` ordering, `Debt` next-turn lock, `Transform` threat priority, `Retaliate` surviving-blocker triggers, `Killer` combat simulation, and symmetrical board-wipe parity; and did not block hostile targeted spells from firing at friendly units when only friendly targets existed.
9. **Pairwise Targeting Constraint:** Did not pair ally/enemy targets for `"less attack"` constraints (e.g., `NaturalSelection`).

### 2.2 Draft AI (`DraftAi` Baseline)
1. **No 30–40 Card Deck Construction:** `Draft.getAiDecklist()` submitted all 40 drafted cards directly, including off-color picks from rounds 1–5 and clunky fillers, instead of cutting down to a focused 30-card deck.
2. **Weak Color Commitment & Pip Awareness:** Modest 2-color bonus (`+4.0`) and no Knowledge pip-intensity penalty caused frequent 3-color splashes with poor consistency (56.7% on-color average).
3. **Undervalued Draft Fundamentals:** Did not track full mana-curve buckets (`<=2`, `3`, `4`, `5+`), limited Unit density targets (~60%), or explicit removal/card-advantage premiums.

---

## 3. Transferable CCG Strategy Principles Adapted to OMEN

| Principle | OMEN-Specific Adaptation Implemented |
|---|---|
| **Resource & Knowledge Planning** | `chooseBestStudy` evaluates Knowledge unlocked for *other* cards in hand, newly castable curve plays this turn, duplicate shedding, Tome priority (`Knowledge.NONE` per `Tome.java`), protection of only playable Turn-1 units and lethal spells, and stops studying at `>= 6` Essence when hand is small and fully castable. |
| **Curve & Essence Efficiency** | Rewards spending available Essence on curve (`+min(cost, energy) * 0.45`) plus 2-card Essence-curve lookahead (`remEnergy` enabling a second play), with early-turn `Debt` caution. |
| **Tempo & Sequencing** | Prioritizes `Command` units before other plays on multi-spell turns, pre-combat blocker removal and `Blitz` units in `MAIN_BEFORE`, holds pure `Fast` (`Cantrip`) combat tricks for combat windows, and avoids symmetrical wipes when ahead on board. |
| **Threat Assessment & Targeting** | Dedicated `threatValue` elevates `Evasive`, `Unblockable`, `Deadly`, `FirstStrike`, `Trample`, `Drain`/`Lifelink`, `Retaliate`, `Killer`, `Command`, and `Transform` permanents. Direct lethal burn (`dmg >= opp.health + opp.shield`) gets immediate priority; Shield-absorbed burn is penalized; hostile effects never target own units. |
| **Combat & Blocking Math** | Accurate `Shield`-before-`Deadly` mortality; guaranteed team-lethal alpha-strike detection; `Vigilance`/`Drain` crack-back awareness; `Retaliate` surviving-blocker value; `Killer` combat simulation; exact optimal 1-to-1 blocker matching (`nB, nA <= 6`) with survival penalty against lethal incoming damage and corrected Trample damage-saved (`min(atk, effectiveHealth(blocker))`); exact-lethal + Trample overflow `assignDamage`. |
| **Draft Evaluation & Deckbuilding** | Preserves 5-pack observation before committing; strengthens 2-color consistency and pip valuation; tracks curve buckets (`<=2`, `3`, `4`, `5+`), Unit ratio, and removal premiums; constructs a focused 30-card deck (`DraftAi.buildDeck` / `buildDecklist`, wired into `Draft.getAiDecklist()`). |

---

## 4. Reproducible Paired-Seed Benchmark Results

### 4.1 Match AI: Paired-Seed `IMPROVED` vs. `BASELINE` (All 5 Faction Decks)

**Methodology:** Executed via `com.visitor.ai.AiStrategyBenchmark` (`--seed 20261211 --seeds-per-pair 2 --drafts 6`) using `AiMatchSimulator` across all 15 unordered pairs (including mirrors) of the 5 representative faction decks (`Client/decks/*.deck`: Blue, Green, Purple, Red, Yellow). For every `(deckA, deckB, seed)`, both seatings are played on the **exact same `MatchRng` seed**:
1. `IMPROVED` (P1) vs. `BASELINE` (P2)
2. `BASELINE` (P1) vs. `IMPROVED` (P2)

This eliminates first-player advantage, deck asymmetry, and draw-order variance.

| Metric | Result |
|---|---|
| **Total Paired Matches** | **60** (15 pairs × 2 seeds × 2 seatings) |
| **Overall Score (`IMPROVED` vs. `BASELINE`)** | **36 – 24** (0 draws) |
| **Improved Win Rate** | **60.0%** (+20.0% net win-rate margin over 50% parity) |
| **Improved as P1 (On the Play)** | **17 – 13** (56.7%) |
| **Improved as P2 (On the Draw)** | **19 – 11** (63.3%) |
| **Illegal Actions** | **0** |
| **Invariant Violations** | **0** |
| **Stalls (`maxTurns` / `maxCommands`)** | **0** |
| **Uncaught Exceptions** | **0** |
| **Avg Turns / Match** | **17.20** |
| **Avg Commands / Match** | **262.5** |
| **Avg Match Wall Time** | **2,800.7 ms** (~10.67 ms / command including full engine execution + recording) |

**Per-Faction Paired Breakdown (`IMPROVED` – `BASELINE`):**

| Faction | `IMPROVED` Wins | `BASELINE` Wins | Draws | Win Rate |
|---|---:|---:|---:|---:|
| **Blue** | 7 | 5 | 0 | 58.3% |
| **Green** | 9 | 3 | 0 | 75.0% |
| **Purple** | 7 | 5 | 0 | 58.3% |
| **Red** | 7 | 5 | 0 | 58.3% |
| **Yellow** | 6 | 6 | 0 | 50.0% |

### 4.2 Draft AI: Quality & Deck Construction Benchmark (6 Seeded 20-Round Drafts)

| Metric | `BASELINE` DraftAi | `IMPROVED` DraftAi | Delta |
|---|---:|---:|---:|
| **Built Deck Size** | 40.0 cards (raw pool) | **30.0 cards** (focused cut) | **-10.0 fillers cut** |
| **On-Color Card Rate (2-color core)** | 56.7% | **74.4%** | **+17.7%** |
| **Early Curve (`cost <= 3`)** | 72.5% | **75.0%** | **+2.5%** |

*(Note: Draft AI also passed deterministic unit tests showing 0/30 off-color cards retained when 32+ on-color cards exist in the 40-card pool, and 100% compatibility with `DraftAiTest` 5-pack observation and `Draft.buildDecklist` validation.)*
