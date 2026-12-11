# OMEN Comprehensive Rulebook

**Status:** Authoritative Rules Specification  
**Catalogue Baseline:** 272 cards (`205` Set 1 `base` + `67` Set 2 `set2`; **239** deck-buildable [`172` base + `67` set2], **33** generated-only: `26` Transform destinations, `5` Infrastructure Assets, and `2` named token Units [`base.Bat`, `base.Zombie`]), **24** structured keywords (`7` numbered, `17` presence-based; `21` printed in `Guides/omen_cards.json` + `3` retained global engine keywords), 4 card types (`107` Units, `78` Actions, `51` Assets, `36` Tomes), 1 supertype (`Fast`, `40` cards).  
**Scope:** This rulebook consolidates all approved gameplay semantics for OMEN. Every rule is numbered for precise citation and cross-referencing.

---

## Table of Contents

- [100. Game Concepts & Golden Rules](#100-game-concepts--golden-rules)
- [200. Card Parts, Types, Supertypes & Notation](#200-card-parts-types-supertypes--notation)
- [300. Zones, Identity & Incarnations](#300-zones-identity--incarnations)
- [400. Turn Structure & Start/End Checkpoints](#400-turn-structure--startend-checkpoints)
- [500. Essence, Persistent Knowledge & Debt](#500-essence-persistent-knowledge--debt)
- [600. Casting/Playing, Costs, Targeting, Priority & Stack](#600-castingplaying-costs-targeting-priority--stack)
- [700. Combat, Damage, Shields, Healing, Sacrifice & Lethal/Death](#700-combat-damage-shields-healing-sacrifice--lethaldeath)
- [800. Keywords & Faction Mechanics](#800-keywords--faction-mechanics)
- [900. Transform & Generated-Only Cards](#900-transform--generated-only-cards)
- [1000. Replacement/Prevention Effects & Optional Choices](#1000-replacementprevention-effects--optional-choices)
- [1100. Triggered Abilities, Simultaneous Events & Ordering](#1100-triggered-abilities-simultaneous-events--ordering)
- [1200. Winning, Losing & Alternate-Victory Settlement](#1200-winning-losing--alternate-victory-settlement)
- [1300. Constructed & Draft Rules](#1300-constructed--draft-rules)
- [1400. Complete Glossary](#1400-complete-glossary)

---

## 100. Game Concepts & Golden Rules

### 101. Overview
- **101.1.** OMEN is a two-player, turn-based collectible card game. Each player brings a legal deck (see section 1300) and competes to defeat the opposing player or satisfy an alternate victory condition (see section 1200).
- **101.2.** Each player begins a match with:
  - **101.2a.** **30 Health** (`30{H}`) and **0 Shield** (`0{S}`).
  - **101.2b.** **0 current ordinary Essence**, **0 maximum Essence**, and **0 temporary Essence** (see rule 501).
  - **101.2c.** **0 Knowledge** of every faction color (see rule 502).
  - **101.2d.** **1 regular Study allowance** per own turn (see rule 503).
  - **101.2e.** A **20-minute (1,200-second) match clock** (see rule 1202.3).
- **101.3.** Before turn 1 begins, decks are shuffled, the first turn player is chosen at random (or deterministically in Game 2/3 of a Best-of-3 series; see rule 1304.2), each player draws an opening hand of 5 cards, and the match enters the opening `REDRAW` phase (see rule 402).

### 102. Golden Rules
- **102.1.** **Card Text Overrides General Rules:** Whenever a card's approved rules text directly contradicts a general rule in this rulebook, the card's text takes precedence for that specific interaction.
- **102.2.** **Prohibition Overrides Permission ("Can't Beats Can"):** If one effect states that a player or object can do something and another effect states that it cannot, the prohibition takes precedence.
- **102.3.** **Server-Authoritative Legality:** All game actions—whether taken by a human player or an AI player—are validated by the authoritative rules engine before any game state mutates. Illegal commands are rejected without partial state mutation.
- **102.4.** **Do as Much as Possible:** When a resolving effect instructs a player to perform multiple actions and one portion is impossible or has no legal target, perform all remaining legal and independent instructions (see rule 603.5).
- **102.5.** **Numeric Floors:** Effective Unit Attack (`{A}`), current Health (`{H}`), current Shield (`{S}`), Essence costs after reductions, and spendable Essence are floored at 0 unless a rule explicitly tracks a signed modifier component (see rule 205.4).
- **102.6.** **Terminal Settlement Halts Processing:** As soon as a player wins or loses the game at a terminal checkpoint, the match ends immediately and no further game actions, triggers, or mutations are processed (see rule 1201.2).

### 103. Players, Ownership, and Control
- **103.1.** **Turn Player and Active Player:** The *turn player* is the player whose turn is currently in progress. The *active player* is the player who currently holds initiative (priority) to take the next game action or pass (see rule 604). During a turn, the active player is not always the turn player.
- **103.2.** **Controller:** A card's *controller* is the player who currently controls it in its zone (or who played/activated it on the Stack). Phrases such as "you," "your," and "allied" refer to the source card's or ability's controller; "your opponent" and "enemy" refer to the opposing player and objects they control.
- **103.3.** **Owner:** A card's *owner* is the player in whose deck the card started the match, or the player for whom a generated card was initially created. Control may change during a match without changing ownership.

---

## 200. Card Parts, Types, Supertypes & Notation

### 201. Parts of a Card
- **201.1.** Every OMEN card definition specifies:
  - **201.1a.** **Stable ID:** A unique set-qualified identifier (for example, `base.AlphaPredator` for Set 1 or `set2.ArmoredSurvivor` for Set 2).
  - **201.1b.** **Name:** The card's English title (for example, `Alpha Predator`).
  - **201.1c.** **Types:** One of the four card types: `Unit`, `Asset`, `Action`, or `Tome` (see rule 202).
  - **201.1d.** **Supertypes:** An optional array of supertypes. Currently, the sole supertype is `Fast` (see rule 203).
  - **201.1e.** **Subtypes:** Optional descriptive subtypes. Units carry two subtypes in **species, role** order (for example, `Human Assassin` or `Machine Sentry`).
  - **201.1f.** **Essence Cost:** A non-negative integer Essence cost paid to play the card (Tomes have no Essence cost because they are studied rather than played; see rule 503.4).
  - **201.1g.** **Knowledge Requirements:** Minimum persistent Knowledge thresholds required to play the card (see rule 502.3).
  - **201.1h.** **Printed Stats:** For Units, printed Attack (`{A}`), Health (`{H}`), and Shield (`{S}`). Non-Units have no printed combat stats.
  - **201.1i.** **Structured Keywords:** Printed keywords from the 24-keyword catalog (see section 800).
  - **201.1j.** **Rules Text:** Abilities, conditional upgrades, activated abilities, `Harvest:`/`Transform:`/`Command`/`Retaliate:` clauses, named keyword actions (`Suppress`, `Displace`, `Lien`, `Lockdown`), and one-shot instructions.
  - **201.1k.** **Generated-Only Flag & Transform Destination:** Optional metadata marking generated-only cards and linking Transform sources to their destination stable IDs (see section 900).
- **201.2.** **No Rarities:** OMEN has no card rarity tiers. All deck-buildable cards follow identical deck-construction availability rules (see section 1300).

### 202. Card Types
- **202.1.** **Unit:** A persistent card played at slow timing (unless it has the `Fast` supertype; see rule 203.2). Upon resolution, a Unit enters Play with its printed Attack, Health, and Shield, and is subject to deployment restriction on the turn it enters Play unless it has `Blitz` (see rules 701.2 and 802.1).
- **202.2.** **Asset:** A persistent card played at slow timing (unless it has `Fast`). Upon resolution, an Asset enters Play. Assets do not have combat stats and cannot attack or block, but may have ongoing, triggered, activated, or Transform abilities. Assets may activate eligible abilities on the turn they enter Play; activated Asset abilities are slow unless explicitly stated to be fast (see rule 602.4).
- **202.3.** **Action:** A one-shot card played at slow timing (unless it has `Fast`). Upon resolution, an Action executes its instructions and moves to its controller's Discard Pile (see rule 601.4).
- **202.4.** **Tome:** A study-only card with no Essence cost. A Tome cannot be played onto the Stack; instead, it is studied from Hand using a Study allowance, purging itself and granting its specified study rewards (see rule 503.4).
- **202.5.** **Permanents:** Cards in the Play zone (Units and Assets) are *permanents*. Outside Play, cards are referred to by type plus "card" (for example, "unit card" in Hand, Deck, or Discard Pile; see rule 205.6).

### 203. Supertypes
- **203.1.** **Fast:** `Fast` is a supertype independent of card type. A card with the `Fast` supertype may be played whenever its controller has initiative and legal targets, including during combat play windows and in response to objects on the Stack (see rule 604.2).
- **203.2.** **Fast Does Not Grant Implicit Bonuses:**
  - **203.2a.** A `Fast Action` (such as `Prohibit`, `base.Prohibit`) does **not** automatically draw a card unless its text explicitly instructs drawing.
  - **203.2b.** A `Fast Unit` (such as `Shock Raiders`, `base.BlitzRobbers`) retains ordinary deployment restrictions unless it also has `Blitz`.

### 204. Factions & Knowledge Symbols
- **204.1.** OMEN has five factions, each associated with one Knowledge color and symbol:
  - `{B}` — **Blue** (**Parallax**)
  - `{G}` — **Green** (**The Primordial Strain**, short name **The Strain**)
  - `{P}` — **Purple** (**Hollow Covenant**)
  - `{R}` — **Red** (**Ash**)
  - `{Y}` — **Yellow** (**Aegis**)
- **204.2.** **Canonical Faction Ordering:** Whenever Knowledge symbols from multiple factions appear together (in requirements, gains, or thresholds), they are ordered alphabetically by English color name: `{B} -> {G} -> {P} -> {R} -> {Y}`, with repeated symbols of the same color grouped together (for example, `{B}{B}{R}{R}`).
- **204.3.** **Knowledge Quantity Notation:**
  - **204.3a.** For **1 to 5** consecutive symbols of the same color, the icon is repeated that exact number of times (for example, `{B}`, `{R}{R}`, `{B}{B}{B}{B}{B}`).
  - **204.3b.** For **more than 5** consecutive symbols of the same color, a numeral precedes a single color icon (for example, `6{B}` on `Absolute Understanding`, `base.AbsoluteUnderstanding`, or `15{B}` on `The Unified Theorem`, `base.TheTheoryofEverything`).
  - **204.3c.** In mixed-color groups, the 1–5 / >5 rule applies independently to each consecutive same-color group (for example, `6{B}{G}{G}`).

### 205. Stat Symbols, Costs, Modifiers & Canonical Terminology
- **205.1.** **Stat Icons:** Numeric Attack, Health, and Shield quantities use `{A}`, `{H}`, and `{S}` (for example, `2{A}`, `2{H}`, `2{S}`). Variable Health quantities also use `{H}`.
- **205.2.** **Paired Signed Stat Modifiers:** Explicit signed Attack/Health modifiers always display both Attack (first) and Health (second), including zero components: `+1{A}/+0{H}`, `+0{A}/+1{H}`, `-3{A}/-0{H}`, `+2{A}/+2{H}`. Shield grants (`2{S}`), healing (`Heal 2{H}`), and stat comparisons (`at least 5{A} and 5{H}`) are not paired modifiers.
- **205.3.** **Permanent by Default:** Stat modifications and Shield grants without an explicit duration are permanent (lasting as long as the card remains in that battlefield incarnation, or permanently on the card where specified). Temporary effects explicitly state their duration (for example, `until end of turn`).
- **205.4.** **Activated Ability Cost Notation:** Costs precede a colon (`:`), and effects follow it. When an activated ability requires both Essence and `{Use}` (depleting the source), Essence always appears before `{Use}` (for example, `{1}, {Use}: Target allied unit gains 2{S}.` on `Mobile Fortress`, `base.Fortress`).
- **205.5.** **Knowledge-Conditional Notation:** A line beginning with Knowledge symbols followed by a dash (`{B}{B} - [Effect]`) denotes a Knowledge threshold check, **not** a payment (see rule 502.4). `instead` replaces only the specified base effect while preserving conditions and independent effects.
- **205.6.** **Canonical Terminology:**
  - `allied unit`: A Unit controlled by the source's controller in Play.
  - `enemy unit`: A Unit controlled by the opposing player in Play.
  - `any enemy`: Either an enemy unit or the opposing player.
  - `unit` vs. `unit card`: `unit` refers to a Unit in Play; `unit card` refers to a Unit outside Play (Hand, Deck, or Discard Pile).
  - `Deplete`: Exhaust/turn a permanent sideways; `Ready`: restore a depleted permanent upright.
  - `Give` vs. `gains`: `Give` denotes an imperative stat/ability change applied by an effect; `gains` denotes a declarative or continuous bonus.
  - `Create`: Without a specified destination, `Create` places a fresh card directly into Play. Creation in Hand (`Create a copy of it in your hand.`) is explicitly stated and is not drawing (see rule 304.2).
  - `When` vs. `Whenever`: `When` introduces one-time lifecycle triggers (entry, death); `Whenever` introduces repeatable event triggers.
  - `{~}`: Self-reference placeholder for the source card's name.

---

## 300. Zones, Identity & Incarnations

### 301. Game Zones
- **301.1.** OMEN defines six game zones:
  - **301.1a.** **Deck** (private, ordered): Each player's draw pile. Index 0 is the top of the Deck. Players may know the number of cards in any Deck, but not their identities or order unless an effect (such as `Forecast`) reveals or inspects them.
  - **301.1b.** **Hand** (private, unordered to opponent): Cards held by a player that may be played or studied. A player may view their own Hand; the opponent sees only its card count.
  - **301.1c.** **Play** (public, shared battlefield partitioned by controller): Where Units and Assets reside after entering Play. Both players may inspect all permanents, their stats, shields, depletion, counters, attachments, and abilities.
  - **301.1d.** **Discard Pile** (public, ordered): Where resolved Actions, destroyed/sacrificed permanents, and discarded cards are placed. Both players may inspect any Discard Pile.
  - **301.1e.** **Stack** (public, shared, LIFO): Where played cards and triggered/activated abilities wait to resolve (see rule 605).
  - **301.1f.** **Purged (`None`):** Cards that have been purged (such as studied Tomes or purged Discard Pile cards) are removed from the active match zones and cannot be interacted with by ordinary zone effects.

### 302. Card Identity & Battlefield Incarnations
- **302.1.** Every card instance in a match has a unique instance identifier (UUID).
- **302.2.** **Battlefield Incarnation:** Whenever a card enters Play, it begins a new *battlefield incarnation* (generation). Leaving Play and later re-entering Play creates a **new** incarnation of that card:
  - **302.2a.** On leaving Play, marked damage, temporary modifiers, combat assignments, suppression counters, `Cognitive Suppression` (`base.CognitiveSuppression`), named Asset progress counters (such as ritual counters on `The Endless Funeral`, `base.TheEndlessFuneral`, or alternate-victory counters on `The Great Offering`, `base.TheGreatOffering`, `Total War`, `base.TotalWar`, and `Absolute Dominion`, `base.AbsoluteDominion`), and optional-replacement automation preferences are cleared (see rules 803.1f, 902.3, 1003.3, and 1203.2).
  - **302.2b.** Returning a Unit to Play restores its `Killer` availability (once per battlefield entry; see rule 802.10) and starts with fresh printed stats plus any explicitly persistent card-level modifiers.
  - **302.2c.** **Exceptions that Persist Across Zones:** Transformed form identity persists in all zones (see rule 901.5), and Transform progress counters survive zone and controller changes (subject to the Asset Transform observation-window reset rule; see rule 902.3).

### 303. Zone Transitions & Purge vs. Death
- **303.1.** **Purge Is Not Death:** Moving a card to the Purged zone (from Play, Hand, Deck, or Discard Pile) does not constitute destruction, sacrifice, or death, and does not emit a `Died` or `Sacrificed` event (see rule 706.4).
- **303.2.** **Departure Cleanup:** When a permanent leaves Play, its pre-exit state and ability registrations are captured before cleanup, and departure cleanup executes exactly once after the final destination is determined by any replacement effects (see rules 1001.2 and 1103.3).

### 304. Card Creation & Copies
- **304.1.** **Direct Creation in Play:** Creating a card directly in Play bypasses Essence cost, Knowledge requirements, timing restrictions, printed `Forecast`, and printed `Debt`, and does **not** count as playing a card. Normal entering-Play events (including printed `Mobilize` on permanents; see rule 801.5) still occur.
- **304.2.** **Creation in Hand:** Creating a card in Hand (such as from an Acquisition Tome or `Deathless Spawn`, `base.EternalSpawn`) is neither drawing a card nor playing a card. It does not trigger draw triggers, cannot cause deck exhaustion, and does not trigger printed `Forecast` or `Debt`. The created card retains all ordinary play costs, Knowledge requirements, `Debt`, and additional costs when later played.
- **304.3.** **Copies:** A copy is a fresh, independent card instance with its own UUID.
  - **304.3a.** Copying a transformed card produces a copy of its **transformed form** (see rule 901.5).
  - **304.3b.** Copies never inherit optional-replacement automation preferences (see rule 1003.3).
  - **304.3c.** Copies of alternate-victory Assets accumulate their own counters independently (see rule 1203.2).

---

## 400. Turn Structure & Start/End Checkpoints

### 401. Phase Sequence
- **401.1.** Every match begins in the opening `REDRAW` phase, then proceeds through repeating turns consisting of the following phases in order:
  ```text
  REDRAW -> BEGIN -> MAIN_BEFORE -> ATTACK -> ATTACK_PLAY -> BLOCK -> BLOCK_PLAY -> MAIN_AFTER -> END -> next BEGIN
  ```
- **401.2.** If the turn player declares **no attackers** during `ATTACK`, the turn skips `ATTACK_PLAY`, `BLOCK`, and `BLOCK_PLAY` and proceeds directly from `ATTACK` to `MAIN_AFTER`.
- **401.3.** Before any phase transition exposes a new action window, any queued `Transform` ready at a checkpoint finishes resolving (see rule 901.2).

### 402. Opening `REDRAW` Phase
- **402.1.** At match start, each player draws 5 cards from their shuffled Deck.
- **402.2.** Each player chooses to **Keep** or **Redraw**. Choosing Redraw places that player's current Hand on the bottom of their Deck, shuffles their Deck, and draws one fewer card than they previously held (4, then 3, 2, 1, 0).
- **402.3.** Once both players have chosen Keep, the match advances to the `BEGIN` phase of turn 1.

### 403. `BEGIN` Phase — Mandatory Turn-Start Ordering
- **403.1.** The `BEGIN` phase is automatic and executes the following steps in **strict, mandatory order**:
  1. **Aegis Asset Transform Interval Closure & Evaluation:** Close the turn player's observation interval for `Citadel Construction Site` (`base.CitadelConstructionSite`) and evaluate its Transform condition (see rule 902.4). If it transforms into `The Iron Citadel` (`base.TheIronCitadel`), it becomes eligible for its start-of-turn ability in Step 5 of this same turn.
  2. **Resource Refresh, Readying & Permanent Shield Replenishment:**
     - **403.1a.** The turn player's ordinary Essence is set equal to their maximum Essence, and their regular Study allowance resets to 1.
     - **403.1b.** The turn player's depleted permanents ready, except that each suppressed unit consumes 1 suppression counter instead of readying (see rule 803.1b). Units that entered Play on a prior turn clear their deployment restriction; units with `Decay` apply their turn-start stat reduction (`-1{A}/-1{H}` and `-1` max Health; see rule 802.4).
     - **403.1c.** The turn player's permanent Shield and the permanent Shield of each of their Units in Play replenish to their current maximum permanent Shield. Only the turn player and their in-Play Units replenish. Replenishment is not a shield-grant, healing, readying, or `Mobilize` event, and suppression does not prevent it (see rule 704.3c).
  3. **Debt Repayment:** The turn player must pay the full sum of all due `Debt` obligations (see rule 504.4). If their available Essence (including any temporary Essence available at this checkpoint) is less than the total due, **the turn player immediately loses the game before Step 4 (draw)**.
  4. **Normal Turn Draw:** The turn player draws 1 card from their Deck, **except on the first turn of the match** (turn 1 has no automatic turn draw). If a normal draw leaves the Deck empty, the turn player loses by deck exhaustion (see rule 1202.2).
  5. **Lien Upkeep & Other Start-of-Turn Abilities:** Permanents with `Lien` counters require their controller to pay `{N}` (equal to the Lien counter count) or sacrifice that permanent (see rule 803.3). Then other start-of-turn triggered abilities (including newly transformed `The Iron Citadel`, `base.TheIronCitadel`, and `Total Containment Mandate`, `base.AbsoluteDominion`) trigger and resolve through the normal event/trigger system.
- **403.2.** After `BEGIN` completes (and if the match has not ended), the turn advances to `MAIN_BEFORE` with initiative given to the turn player.

### 404. Main & Combat Phases
- **404.1.** **`MAIN_BEFORE`:** The turn player has initiative and may take slow actions (playing slow cards, studying a card, activating slow abilities, using `Killer`) or fast actions, or pass. Two consecutive passes with an empty Stack advance the turn to `ATTACK`.
- **404.2.** **`ATTACK`:** The turn player declares zero or more legal attackers targeting the opposing player (see rule 701). Submitting the declaration advances to `ATTACK_PLAY` (if at least one attacker was declared) or directly to `MAIN_AFTER` (if zero attackers were declared).
- **404.3.** **`ATTACK_PLAY`:** Fast-timing play window starting with the turn player. Two consecutive passes with an empty Stack advance to `BLOCK`.
- **404.4.** **`BLOCK`:** The defending player (opponent of the turn player) declares legal blockers—at most one blocker per attacker (see rule 702). Submitting the declaration advances to `BLOCK_PLAY`.
- **404.5.** **`BLOCK_PLAY`:** Fast-timing play window starting with the turn player. Two consecutive passes with an empty Stack resolve combat damage (see rule 703), clear combat assignments, and advance to `MAIN_AFTER`.
- **404.6.** **`MAIN_AFTER`:** Second main phase, following the same slow/fast rules as `MAIN_BEFORE`. Two consecutive passes with an empty Stack advance to `END`.

### 405. `END` Phase — Mandatory End-of-Turn Checkpoints
- **405.1.** The `END` phase executes automatically in the following order:
  1. **End-of-Turn Transform Evaluation:** End-of-turn Transform conditions—including `Aegis Commander` (`base.AegisCommander`) and the four end-of-turn Asset Transform cards (`Probability Engine`, `base.ProbabilityEngine`; `Evolutionary Incubator`, `base.EvolutionaryIncubator`; `Altar of Ascension`, `base.AltarofAscension`; `Clandestine Ordnance Shop`, `base.WeaponsDevelopmentFacility`)—are evaluated **before** other end-of-turn abilities resolve (see rules 901.6 and 902.2). For example, `Defense Network` (`base.DefenseNetwork`) readying a unit at end of turn cannot retroactively satisfy `Aegis Commander`'s Transform condition.
  2. **End-of-Turn Abilities, Lockdown Decrement & Alternate-Victory Checkpoints:** End-of-turn triggered abilities (including `Regenerate` healing on the turn player's Units; see rule 801.6), `Lockdown` counter decrements on the turn player's Assets (removing 1 Lockdown counter; see rule 803.4), and end-of-turn alternate-victory Assets (see rule 1203) are evaluated. For `Total Containment Mandate` (`base.AbsoluteDominion`), its `Command 5` dominion counter is awarded before its victory condition is evaluated.
  3. **End-of-Turn Cleanup & Impulse Purge:** Any unplayed cards revealed via `Impulse` effects this turn are purged before hand-size discard (see rule 803.5). Temporary Essence (`turnlyEnergy`), temporary Attack/Health modifiers, temporary Shields, temporary keyword grants, studied marks, and combat target records expire for both players. Permanent Shield does **not** replenish at turn end, and ordinary lost Unit Health does **not** automatically refill.
  4. **Hand-Size Limit (7 Cards):** If the turn player holds more than 7 cards in Hand, they must discard cards until their Hand contains 7 cards.
  5. **Final Event Processing & Turn Handover:** Remaining end-of-turn events are processed. If the match has not ended, turn ownership passes to the opposing player and the next `BEGIN` phase starts.

---

## 500. Essence, Persistent Knowledge & Debt

### 501. Essence
- **501.1.** **Essence** pays for playing cards, activating abilities, and repaying `Debt`. Essence and Knowledge are strictly separate resources: gaining Knowledge never automatically grants Essence, and spending Essence never reduces Knowledge.
- **501.2.** Each player tracks three Essence values:
  - **501.2a.** **Maximum Essence:** The player's permanent Essence capacity, ordinarily increased by Studying (see rule 503.1).
  - **501.2b.** **Ordinary Essence:** Spendable Essence refreshed to Maximum Essence at Step 2 of the player's `BEGIN` phase (see rule 403.1a).
  - **501.2c.** **Temporary Essence:** Short-lived Essence granted by card effects. Temporary Essence is **spent before ordinary Essence** and expires during end-of-turn cleanup (see rule 405.1).

### 502. Persistent Knowledge
- **502.1.** **Knowledge** is a persistent, non-consumed threshold pool tracked separately for each of the five colors (`{B}`, `{G}`, `{P}`, `{R}`, `{Y}`).
- **502.2.** **Knowledge Is Never Spent:** Meeting a card's Knowledge requirements or triggering a Knowledge-conditional upgrade never reduces a player's Knowledge pool.
- **502.3.** **Play Gate:** To play a card, the player must possess at least the required Knowledge of every color listed in `knowledgeRequirements` (for example, `Precision Detonation`, `base.CombustionFormula`, requires `{B}{R}`).
- **502.4.** **Knowledge Snapshot Timing:**
  - **502.4a.** For a card's Knowledge-conditional upgrades (`{B}{B} - [Effect]`), including entry effects of that play, the engine snapshots the controller's Knowledge immediately **before** the card begins resolving and uses that snapshot for its conditional upgrades.
  - **502.4b.** Continuous Knowledge-dependent effects (such as `Singularity Manifestation`, `base.SingularityManifestation`) continuously recalculate as Knowledge changes.
  - **502.4c.** Explicit self-counting entry triggers (such as `Synaptic Symbiote`, `base.SynapticSymbiote`) count their own entry Knowledge gain as specified by their text.

### 503. Studying & Tomes
- **503.1.** **Normal Study:** Once per own turn during a main phase (`MAIN_BEFORE` or `MAIN_AFTER`) while holding initiative with an empty Stack (slow timing), a player may Study a studiable card in their Hand. Normal Study:
  1. Consumes 1 regular Study allowance;
  2. Marks the card as studied (preventing it from being played during that turn; studied marks clear at turn end);
  3. Grants **+1 current ordinary Essence** and **+1 maximum Essence**;
  4. Adds 1 chosen Knowledge symbol offered by that card.
- **503.2.** Study is a single action that produces both Essence and Knowledge; it is not an automatic conversion between Knowledge and Essence.
- **503.3.** Studying a non-Tome card keeps that card in Hand (marked studied).
- **503.4.** **Studying a Tome:** Tomes are study-only cards (`types: ["Tome"]`). Studying a Tome executes in this order:
  1. Consume 1 regular Study allowance and **purge** the Tome from Hand;
  2. Grant +1 current ordinary Essence and +1 maximum Essence (exactly once);
  3. Grant the exact Knowledge specified by the Tome's text (not in addition to an unspecified default);
  4. Create any named card specified by the Tome (in Hand or directly in Play);
  5. Finish the study event.
- **503.5.** **Five Tome Categories:**
  - **Knowledge Tomes** (for example, `Art of War`, `base.ArtofWar`): Grant two specified Knowledge symbols (`Study: Gain {B}{R}.`).
  - **Acquisition Tomes:** Grant one specified Knowledge symbol and create a named card in Hand.
  - **Infrastructure Tomes:** Grant one specified Knowledge symbol and create one of the five generated-only Infrastructure Assets directly in Play (`Prediction Terminal`, `base.PredictionTerminal`; `Incubation Pod`, `base.IncubationPod`; `Bone Altar`, `base.BoneAltar`; `Ammunition Cache`, `base.AmmunitionCache`; `Shield Station`, `base.ShieldStation`).
  - **Hybrid Acquisition Tomes:** Offer a choice of one of two specified Knowledge colors and create a named card in Hand.
  - **`Universal Compendium` (`base.UniversalCompendium`):** Offers a choice of one of all five Knowledge colors, with no created card.

### 504. Debt
- **504.1.** **Debt** (`Debt N`, numbered keyword; conditional text: `incur Debt {N}`) is a mandatory player Essence obligation due at the start of the indebted player's **next own turn** (see rule 801.2).
- **504.2.** **Incurrence Timing:**
  - **504.2a.** Printed `Debt N` (for example, `Infernal Contract`, `base.InfernalContract`, `Debt 3`) is incurred **once on successful resolution**, **before** printed `Forecast` and ordinary card effects.
  - **504.2b.** Cancelled cards and fully target-invalidated cards incur **no** Debt.
  - **504.2c.** Direct creation in Play incurs **no** printed Debt.
  - **504.2d.** **Free plays still incur printed Debt** when they resolve.
- **504.3.** **Accumulation & Persistence:** Multiple Debt obligations accumulate into one aggregate amount due on the indebted player's next own turn. Debt belongs to the player and survives removal or leaving Play of the source card.
- **504.4.** **Repayment Checkpoint:** At Step 3 of the indebted player's `BEGIN` phase—after Essence refresh and permanent Shield replenishment, and **before** normal draw or start-of-turn abilities—the player must pay the full aggregate Debt due:
  - **504.4a.** Any Essence available at that checkpoint (including temporary Essence) may pay Debt.
  - **504.4b.** There is **no partial repayment**, and a regular Study cannot rescue an already-due Debt.
  - **504.4c.** If available Essence is less than the total due, **the indebted player immediately loses the game before drawing**.
  - **504.4d.** Repayment emits **one** aggregate Debt-repayment event regardless of how many obligations were combined (for example, `Infernal Accountant`, `base.InfernalAccountant`, triggers once per aggregate repayment). Repayment is not an incurrence event; failed repayment or zero Debt due emits no repayment event.

---

## 600. Casting/Playing, Costs, Targeting, Priority & Stack

### 601. Playing a Card
- **601.1.** A player may play a card from Hand if they control it, hold initiative, satisfy timing (`slow` vs. `Fast`), have not marked it studied this turn, meet all Knowledge requirements, can pay its Essence cost (or hold a valid free-play credit) and all additional costs, and can select all required legal targets.
- **601.2.** **Play Sequence:** Playing a card executes atomically as one command:
  1. Validate play legality, timing, resources, and targets;
  2. Lock `Insight` cost reduction (if any; see rule 801.4) and store selected targets;
  3. Extract the card from Hand;
  4. Pay Essence (or consume a valid free-play credit);
  5. Pay all additional costs (for example, sacrificing an allied unit);
  6. Place the card on top of the Stack (index 0);
  7. Emit the accepted play fact (and place any triggers captured during cost payment/play at the enclosing command boundary; see rule 1102.2);
  8. Hand initiative to the opposing player.
- **601.3.** **Free Play Is Not Unrestricted:** A free-play credit bypasses ordinary Essence payment only. Knowledge requirements, timing, legal targets, additional costs, and printed `Debt` still apply. For effects comparing printed cost against Essence paid (such as `Singularity Protocol`, `base.SingularityProtocol`), a free Action qualifies if its printed Essence cost exceeds 0 and actual Essence paid is 0; a printed 0-cost Action paid with 0 Essence does not qualify.
- **601.4.** **Resolution Order of a Card on the Stack:** When a card resolves from the Stack:
  1. Revalidate targets (see rule 603.5); if all targets are illegal, the card fails to resolve (incurring no `Debt` and no `Forecast`) and moves to Discard Pile;
  2. Snapshot controller's Knowledge for conditional upgrades (see rule 502.4a);
  3. Incur printed `Debt` (if any; see rule 504.2a);
  4. Execute printed `Forecast` (if any; see rule 801.3);
  5. Execute primary resolution effects in written order;
  6. Place the card in its destination zone (Play for Units/Assets; Discard Pile for Actions);
  7. Execute after-resolution effects (including entry effects for permanents);
  8. Run required state checks and place captured triggers at the enclosing resolution boundary (see rule 1102.2).

### 602. Activated Abilities & Additional Costs
- **602.1.** Activated abilities have the syntax `[Cost]: [Effect]` (optionally gated by a Knowledge or `Command` threshold).
- **602.2.** **Additional Costs vs. Effects:** An `Additional Cost — [Cost]` on a card, or a sacrifice/purge cost before `:` on an activated ability (such as `Bone Altar`, `base.BoneAltar`), is paid at play/activation time before the object enters the Stack. It is not a resolution effect.
- **602.3.** **Depletion (`{Use}`):** Paying `{Use}` requires the permanent to be in Play and ready (not depleted), and depletes it as part of the activation cost. A readied unit (for example, via `Mobilize`) may activate a legal `{Use}` ability again if all other requirements are met.
- **602.4.** **Timing of Activated Abilities:** Activated abilities on Assets and Units are **slow** unless explicitly designated fast. Assets may activate eligible abilities on the same turn they enter Play.
- **602.5.** **Threshold Validation Timing:** Activated-ability conditions (such as `Command N`) are checked at **acceptance** (activation time). One-shot Action conditions are checked at **resolution start**.

### 603. Targeting & Resolution Legality
- **603.1.** Targets must be chosen legally at play or activation time and must match the specified zone, controller alignment (`allied` / `enemy` / `any enemy`), and card type.
- **603.2.** **Zero-Target Permissions:** Effects worded "up to N" (such as `Mobilize N` or `Apex Predation`, `base.ApexPredation`) may legally select zero targets and still execute independent effects (for example, `Apex Predation` may select zero enemy units and still heal its allied target).
- **603.3.** **Units with Targeted Entry Abilities:** A Unit whose entry ability requires a target may still be played even if no legal entry target exists; the Unit enters Play normally and the targeted entry effect is skipped.
- **603.4.** **Mandatory Triggers Without Legal Targets:** If a mandatory triggered ability has no legal target when it would be placed or resolved, that targeted trigger is skipped.
- **603.5.** **Partial vs. Full Target Invalidation:**
  - **603.5a.** If a multi-target card or ability has **some** targets become illegal before resolution, it still resolves for all remaining legal targets and all independent effects.
  - **603.5b.** If **all** targets of a targeted card become illegal before resolution, the card is invalidated: it resolves no dependent effects, incurs no printed `Debt`, performs no printed `Forecast`, and moves to its controller's Discard Pile.

### 604. Initiative (Priority) & Timing Windows
- **604.1.** **Slow Timing:** Available only to the **turn player** during `MAIN_BEFORE` or `MAIN_AFTER` while holding initiative and while the **Stack is empty**.
- **604.2.** **Fast Timing:** Available to whichever player currently holds **initiative** during `MAIN_BEFORE`, `ATTACK_PLAY`, `BLOCK_PLAY`, `MAIN_AFTER`, or in response to any object on the Stack.
- **604.3.** **Passing Initiative:**
  - **604.3a.** Taking a play or activation action hands initiative to the opponent and resets consecutive passes to 0.
  - **604.3b.** Passing once hands initiative to the opponent.
  - **604.3c.** Two consecutive passes resolve the top object of the Stack (if non-empty) or advance to the next phase (if the Stack is empty).

### 605. The Stack
- **605.1.** **Unified LIFO Stack:** OMEN uses **one unified Stack** shared by played cards, activated abilities, and captured triggered abilities. Two independent resolving stacks never exist.
- **605.2.** New objects are placed at the top of the Stack (index 0) and resolve in **Last-In, First-Out (LIFO)** order.
- **605.3.** **Cancellation:** An effect that cancels a card on the Stack removes it from the Stack and places it in its controller's Discard Pile without resolving it. A cancelled card incurs no printed `Debt`, executes no printed `Forecast`, and executes no resolution effects. (Note: Cancellation is not available to Aegis/Yellow cards; see rule 804.5.)
- **605.4.** **Nonrespondable Checkpoints:** Alternate-victory settlement settles at its established checkpoint without opening a new priority window (see rule 1203.1).

---

## 700. Combat, Damage, Shields, Healing, Sacrifice & Lethal/Death

### 701. Declaring Attackers
- **701.1.** **Normal Attacks Target the Opposing Player Only:** In the `ATTACK` phase, the turn player declares zero or more eligible allied Units as attackers targeting the opposing player. Ordinary attacks can **never** target enemy Units directly (`Killer` is an explicit, separate main-phase exception; see rule 802.10).
- **701.2.** **Attacker Eligibility:** A Unit may be declared as an attacker only if it is in Play, controlled by the turn player, **ready** (not depleted), not restricted by `Defender`, not locked, and either did not enter Play this turn (not deploying) or has `Blitz`.
- **701.3.** **Depletion on Attack:** Declaring a Unit as an attacker depletes it unless it has `Vigilance` (see rule 802.17). If a `Vigilance` aura later disappears during combat, already-declared attackers are **not** retroactively depleted.

### 702. Declaring Blockers
- **702.1.** In the `BLOCK` phase, the defending player declares blockers for attacking Units.
- **702.2.** **Single Blocker Limit:** At most **one** blocker may be assigned to each attacking Unit.
- **702.3.** **Blocker Eligibility:** A Unit may block an attacker only if it is in Play, controlled by the defending player, **ready** (not depleted), and not prevented by evasion keywords:
  - **702.3a.** An `Unblockable` attacker cannot be blocked (see rule 802.16).
  - **702.3b.** An `Evasive` attacker can only be blocked by a Unit with `Evasive` or `Reach` (see rules 802.7 and 802.12).
- **702.4.** Declaring a blocker does not deplete the blocker.
- **702.5.** **Blocker-Declaration Triggers (`Shrapnel N`):** Whenever an attacking Unit with `Shrapnel N` is blocked, it immediately deals `N` damage to the defending player upon blocker declaration (see rule 801.7).

### 703. Combat Damage Stages
- **703.1.** Combat damage resolves at the end of `BLOCK_PLAY` in **two stages**, with lethal/death checks and event processing between them:
  1. **First-Strike Stage:** Units with `FirstStrike` deal their combat damage first (see rule 802.8). Lethal checks run immediately; any Unit killed in the First-Strike stage leaves Play before the Normal stage and does not deal normal-stage combat damage.
  2. **Normal Stage:** All remaining surviving attackers and blockers that did not deal damage in the First-Strike stage deal their combat damage simultaneously. Post-combat lethal checks and `Retaliate` / surviving-blocker events process afterward (see rule 802.13).
- **703.2.** **Unblocked vs. Blocked Damage:**
  - **703.2a.** An unblocked attacker deals combat damage equal to its current Attack to the opposing player.
  - **703.2b.** A blocked attacker deals combat damage equal to its current Attack to its blocker, and the blocker deals combat damage equal to its current Attack to the attacker.
  - **703.2c.** If a blocker leaves Play or ceases to be a valid enemy blocker before combat damage is dealt, the attacker remains blocked and deals no damage to the opposing player **unless** the attacker has `Trample` (see rule 802.14).

### 704. Damage, Shields & Absorption
- **704.1.** **Damage Absorption Order:** Incoming damage to a Unit or player is applied in strict order:
  1. **Temporary Shield** (absorbed first; expires at end of turn);
  2. **Permanent Shield** (absorbed second; replenishes at controller's `BEGIN` phase);
  3. **Temporary Health** (absorbed third; expires at end of turn);
  4. **Ordinary Health** (absorbed last; does not automatically refill at turn end).
- **704.2.** **Actual Health Damage Requirement (`§13.14` Option 1 Ruling):**
  - **704.2a.** *"Survives damage"* and all damage-taken/damage-dealt triggers (including `Adapt`, `Evolutionary Incubator`, `Living Rampart`, `Deadly` lethality, `Lifelink`, and `Drain`) strictly require **actual Health damage greater than 0** after Shield absorption and prevention.
  - **704.2b.** A hit fully absorbed by Shield emits **no** `DamageDealt` fact and satisfies neither *"deals damage"* nor *"survives damage."* Positive Shield absorption emits a distinct `Shield_Damage_Absorbed` fact observed only by cards whose rules text explicitly checks Shield absorption (for example, `set2.ArmoredSurvivor` once per turn and `set2.BastionEvolution`, which state *"survives damage or its Shield absorbs damage"*).
- **704.3.** **Shield Conditions & Replenishment:**
  - **704.3a.** "With Shield" or Shield-conditional text checks for **positive current Shield** (`current Shield > 0`).
  - **704.3b.** Permanent Shield grants increase both current and maximum permanent Shield. Temporary Shield grants increase current temporary Shield only and expire during `END` cleanup. Per OMEN's permanent-by-default convention (`§13.14`), omitting a duration grants permanent Shield (for example, `base.ProtectiveField`'s base mode *"Give target allied unit 1{S} until end of turn."* grants temporary Shield, while its `{Y}{Y}` upgrade *"Give it 1{S} instead."* grants permanent Shield).
  - **704.3c.** Permanent Shield replenishes to its current maximum at Step 2 of its controller's `BEGIN` phase for that player and their in-Play Units only (see rule 403.1c). `Transform` does not replenish Shield (see rule 901.3).
- **704.4.** **Health Loss vs. Damage:** Effects that explicitly cause a player or Unit to *lose Health* (such as `Blood Price`, `base.BloodPrice`, or `Decay`) bypass Shield and are **not** damage. They do not trigger damage triggers, `Drain`, `Lifelink`, or `Citadel Construction Site` damage disqualification.

### 705. Healing & Stat Modifications
- **705.1.** **Healing (`Heal N{H}`):** Healing removes marked damage from a Unit (restoring ordinary Health up to its current maximum Health) or restores Health to a player. Healing does not increase maximum Health. Overheal (healing beyond maximum Health) does not count as actual damage healed.
- **705.2.** **Permanent vs. Temporary Stat Bonuses:** Permanent `+X{A}/+Y{H}` bonuses raise both current and maximum Health; temporary `+X{A}/+Y{H} until end of turn` bonuses add temporary Attack and temporary Health that expire at `END` cleanup.
- **705.3.** **Continuous Auras:** Continuous stat bonuses (such as `Command` auras or `Singularity Manifestation`, `base.SingularityManifestation`) recalculate immediately—including during combat—without double-counting. Losing a continuous Health bonus triggers an immediate lethal check if the Unit's resulting Health is 0 or less.
- **705.4.** **Healing vs. Permanent Attack Grants:** For triggers requiring positive permanent Attack stat grants (such as `Evolutionary Overseer`, `base.EvolutionaryOverseer`), printed Attack changes from `Transform`, temporary bonuses, and continuous aura recalculations do not qualify.

### 706. Destruction, Sacrifice & Lethal/Death
- **706.1.** **Lethal State Check:** A Unit in Play dies (is destroyed and moved to its controller's Discard Pile) whenever:
  - Its current total Health (`ordinary Health + temporary Health + continuous Health bonus`) is 0 or less; or
  - It took actual combat damage (> 0 Health damage) from a source with `Deadly` (see rule 802.3).
- **706.2.** **Death (`Died`) Fact:** `Died` is derived from a committed Play-to-Discard move caused by destruction, lethal damage, or sacrifice. If a replacement effect prevents the move or redirects it to another zone (such as Purge or Hand), **no `Died` fact is emitted** (see rule 1001.2).
- **706.3.** **Sacrifice (`Sacrificed`) vs. Destruction:** Voluntary destruction of an allied Unit—whether as an additional cost, activation cost, or explicit `Sacrifice` instruction—is a **Sacrifice**. A Sacrifice emits both a `Sacrificed` fact and (if the Unit reaches the Discard Pile) a `Died` fact. Ordinary destruction effects are not Sacrifices and do not satisfy "Whenever you sacrifice an allied unit" triggers (such as `The Great Offering`, `base.TheGreatOffering`).
- **706.4.** **Attributable Kill Credit:** Effects that reward killing a Unit with their own damage (such as `Savage Pounce`, `base.SavagePounce`, and `Precision Detonation`, `base.CombustionFormula`) or via their own destruction (such as `Natural Selection`, `base.NaturalSelection`) grant their bonus only if that specific damage or destruction actually caused the kill.

---

## 800. Keywords & Faction Mechanics

OMEN defines **24 approved structured keywords**: **7 numbered** and **17 presence-based** (`21` currently printed across `Guides/omen_cards.json` plus `3` retained global engine keywords: `Lifelink`, `Unblockable`, `Vigilance`). Printed keywords are stored in `keywords` and are not duplicated in `text`, except for the four required text-prefix keywords: `Command`, `Harvest`, `Retaliate`, and `Transform`. `Suppress`, `Displace N`, `Lien N`, `Lockdown N`, and `Impulse` play are named actions/mechanics expressed in card text (not structured keywords).

### 801. Numbered Structured Keywords (7)

- **801.1. `Adapt N`** *(Green / The Strain)* — Example: `Discarded Specimen` (`base.DiscardedSpecimen`, `Adapt 1`).
  - **801.1a.** Once per turn (resetting at the start of each turn), when this Unit is in Play and survives actual Health damage (> 0 Health damage with remaining Health > 0), permanently give this Unit `+N{A}/+N{H}`.
  - **801.1b.** Fully shield-absorbed damage does not trigger `Adapt`.

- **801.2. `Debt N`** *(Purple primary, Red secondary)* — Example: `Infernal Contract` (`base.InfernalContract`, `Debt 3`).
  - **801.2a.** When this card resolves successfully, its controller incurs an Essence obligation of `N` due at Step 3 of their next own `BEGIN` phase (see rule 504).
  - **801.2b.** Printed `Debt` is incurred once on resolution before `Forecast` and ordinary effects; conditional Debt appears in text as `incur Debt {N}`.

- **801.3. `Forecast N`** *(Blue / Parallax and Purple / Covenant)* — Example: `Absolute Understanding` (`base.AbsoluteUnderstanding`, `Forecast 2`).
  - **801.3a.** Privately inspect up to `N` cards from the top of your Deck. Place any number of them on the bottom of your Deck and the rest on top in any order.
  - **801.3b.** Printed `Forecast` resolves once on successful play resolution, after printed `Debt` and before ordinary card effects. Conditional or activated `Forecast` resolves at its written position.
  - **801.3c.** `Forecast` causes no implicit draw, discard, shuffle, or Knowledge gain. An empty Deck requires no action (and inspects 0 cards, which does not satisfy conditions requiring at least 1 inspected card such as `Probability Engine`, `base.ProbabilityEngine`). Cancelled cards and direct creations in Play do not execute printed `Forecast`.

- **801.4. `Insight N`** *(Blue / Parallax)* — Example: `Absolute Understanding` (`base.AbsoluteUnderstanding`, `Insight 3`).
  - **801.4a.** Reduces the card's Essence cost by 1 for each `{B}` Knowledge its controller has **above** the card's printed `{B}` Knowledge requirement, capped at `N` and floored at 0.
  - **801.4b.** Knowledge is not spent. The reduction is evaluated using the playing player's `{B}` Knowledge at announcement and locked when the play is accepted and paid. Knowledge requirements and additional costs are unchanged.

- **801.5. `Mobilize N`** *(Yellow / Aegis)* — Example: `Guardian Drone` (`base.AirBlaster`, `Mobilize 1`).
  - **801.5a.** Select up to `N` distinct depleted allied Units (including zero), **excluding the source**. For each selected Unit: if its suppression counter is positive, decrement its suppression counter by 1 and leave it depleted (even if the counter reaches 0); otherwise, ready it.
  - **801.5b.** `Mobilize` does **not** replenish Shield, heal Health, reset deployment or attack history, or grant extra attack declarations. A readied Unit may activate a legal `{Use}` ability again.
  - **801.5c.** Printed `Mobilize N` is restricted to permanents and triggers whenever the permanent enters Play (including direct creation and return to Play, but **not** `Transform`). Actions express `Mobilize N` in ordinary card text and resolve it in written effect order.

- **801.6. `Regenerate N`** *(Green / The Strain)* — Example: `Regenerative Mutant` (`base.RapidRegenerator`, `Regenerate 2`).
  - **801.6a.** At the end of its controller's turn while this Unit is in Play, heal `N{H}` from this Unit (removing up to `N` marked damage; does not increase maximum Health).

- **801.7. `Shrapnel N`** *(Red / Ash)* — Example: `Notorious Raiders` (`base.NotoriousRaiders`, `Shrapnel 1`), `Cinder Row Breacher` (`base.CinderRowBreacher`, `Shrapnel 2`), `Ordnance Vanguard` (`base.OrdnanceVanguard`, `Shrapnel 2`), `Ashfront Siegebreaker` (`base.AshfrontSiegebreaker`, `Shrapnel 3`).
  - **801.7a.** Whenever an attacking Unit with `Shrapnel N` is blocked, it immediately deals `N` damage to the defending player upon blocker declaration (before `BLOCK_PLAY` and combat damage).
  - **801.7b.** `Shrapnel N` damage is non-combat damage dealt by the attacking Unit to the defending player (absorbed normally by the defending player's Shield before Health).

### 802. Presence-Based Structured Keywords (17)

- **802.1. `Blitz`** — Example: `Shock Raiders` (`base.BlitzRobbers`).
  - A Unit with `Blitz` ignores the normal deployment restriction and may attack on the same turn it enters Play.

- **802.2. `Command`** *(Yellow / Aegis; text prefix `Command N:`)* — Example: `Dropship` (`base.Dropship`), `Aegis Commander` (`base.AegisCommander`).
  - **802.2a.** Presence-based structured keyword (`"Command": 1`) with one or more `Command N:` thresholds in text.
  - **802.2b.** `Command N` is satisfied while you control at least `N` **other** ready allied Units (for a Unit source) or at least `N` ready allied Units total (for a non-Unit Asset source, such as `Combat Intelligence Center`, `base.CommandCenter`, or `Total Containment Mandate`, `base.AbsoluteDominion`). `Defender` and deployment-restricted ready allied Units count; the source itself need not be ready.
  - **802.2c.** Continuous `Command` auras recalculate immediately (including during combat) and trigger lethal checks if Health drops to 0. Multiple `Command` thresholds on one card (such as `Aegis High Commander`, `base.AegisHighCommander`, with `Command 2` and `Command 3`) are independent and cumulative (`+2{A}/+2{H}` total at `Command 3`). Triggered `Command` conditions check at the triggering event; activated conditions at acceptance; Action conditions at resolution start.

- **802.3. `Deadly`** — Example: `Threshold Assassin` (`base.Assassin`).
  - Any Unit that receives actual combat damage (> 0 Health damage) from a source with `Deadly` is marked with lethal combat damage and dies at the combat lethal check regardless of its remaining Health.

- **802.4. `Decay`** — Example: `Deathless Spawn` (`base.EternalSpawn`).
  - At the start of its controller's turn while in Play (Step 2 of `BEGIN`), a Unit with `Decay` permanently loses 1 maximum Health, 1 current Health, and 1 Attack (`-1{A}/-1{H}`). If its Health reaches 0, it dies.

- **802.5. `Defender`** — Example: `Mobile Fortress` (`base.Fortress`).
  - A Unit with `Defender` cannot be declared as an attacker (it may still block and still counts as a ready allied Unit for `Command`).

- **802.6. `Drain`** — Example: `Ravenous Vampire` (`base.RavenousVampire`).
  - Whenever a Unit with `Drain` deals actual Health damage (> 0), heal that Unit for the amount of actual Health damage dealt.

- **802.7. `Evasive`** — Example: `Recon Drone` (`base.Drone`).
  - An attacking Unit with `Evasive` can only be blocked by a Unit with `Evasive` or `Reach`.

- **802.8. `FirstStrike`** — Example: `Veteran Hit Team` (`base.VeteranHitTeam`).
  - In combat (and `Killer` combat), a Unit with `FirstStrike` deals its combat damage in the First-Strike stage before Units without `FirstStrike` (see rule 703.1).

- **802.9. `Harvest`** *(text prefix `Harvest:`)* — Example: `Carrion Feeder` (`base.CarrionFeeder`).
  - Presence-based structured keyword (`"Harvest": 1`) marking a triggered ability that fires whenever another allied Unit dies while the source is in Play.

- **802.10. `Killer`** — Example: `Alpha Predator` (`base.AlphaPredator`).
  - Grants the Unit a slow, once-per-battlefield-entry activated combat action (`Killer: Attack an enemy unit.`) that depletes the Unit (unless it has `Vigilance`) and initiates a direct unit-versus-unit combat against a target enemy Unit during a main phase.
  - `Killer` combat uses the two-stage `FirstStrike`/normal combat-damage and lethal rules, counts as an accepted attack for attack-counting effects such as `Total Insurrection` (`base.TotalWar`), and does **not** qualify as blocking combat for `Retaliate`. Leaving and re-entering Play restores `Killer`.

- **802.11. `Lifelink`** *(global keyword; not printed on any current catalogue card)*
  - Whenever a source with `Lifelink` deals actual Health damage (> 0), its controller gains that much Health.

- **802.12. `Reach`** — Example: `Aegis Marshal` (`base.AegisMarshal`).
  - A Unit with `Reach` can block attacking Units with `Evasive`.

- **802.13. `Retaliate`** *(Yellow / Aegis; text prefix `Retaliate:`)* — Example: `Security Officer` (`base.SecurityOfficer`), `Aegis Marshal` (`base.AegisMarshal`).
  - **802.13a.** Presence-based structured keyword (`"Retaliate": 1`). Triggers **once per completed blocking combat** after lethal checks if this Unit survived as a blocker, using the surviving Unit's form at that event.
  - **802.13b.** Shield-only and zero-damage blocking combats qualify. Multiple damage packets in the same combat do not multiply triggers. `Killer` attacks do not qualify. There is no implicit per-turn cap.

- **802.14. `Trample`** — Example: `Aegis Prime` (`base.OptimalPrimo`), `The Progenitor` (`base.TheProgenitor`).
  - When an attacking Unit with `Trample` deals combat damage to a blocker in excess of the blocker's remaining Health (or if its blocker is no longer a valid enemy blocker in Play), the excess combat damage is dealt to the defending player as a separate replaceable damage attempt (see rule 1001.1).
  - **Faction Design Restriction:** `Trample` is never printed on or granted by Red/Ash cards (including Red hybrids and their transformed forms), though non-Red effects may still grant `Trample` to any Unit (see rule 804.4).

- **802.15. `Transform`** *(all factions; text prefix `Transform:`)* — Example: `Alpha Predator` (`base.AlphaPredator`), `Citadel Construction Site` (`base.CitadelConstructionSite`).
  - Presence-based structured keyword (`"Transform": 1`) designating a Unit or Asset that automatically transforms in place into its `transformInto` destination when its printed condition is satisfied (see section 900).

- **802.16. `Unblockable`** *(global keyword; not printed on any current catalogue card)*
  - An attacking Unit with `Unblockable` cannot be blocked by any Unit.

- **802.17. `Vigilance`** *(global keyword; not printed on any current catalogue card)*
  - Declaring a Unit with `Vigilance` as an attacker does not deplete it.
  - **Faction Design Restriction:** `Vigilance` is never printed on or granted by Yellow/Aegis cards (including Yellow hybrids; see rule 804.5).

### 803. Named Keyword Actions & Text Mechanics (Non-Structured)
- **803.1. `Suppress`** *(Yellow / Aegis)* — Example: `Prohibit` (`base.Prohibit`), `Recon Drone` (`base.Drone`).
  - **803.1a.** `Suppress` is a named action in card text, not a structured keyword. Suppressing a target enemy Unit depletes it (even if already depleted) and places **1 suppression counter** on it.
  - **803.1b.** At each normal turn-start ready step (Step 2 of `BEGIN`), a suppressed Unit consumes 1 suppression counter **instead** of readying.
  - **803.1c.** Repeated applications stack (for example, `Prohibit`, `base.Prohibit`, applies `Suppress` twice to the same target, adding 2 suppression counters).
  - **803.1d.** Independent readying effects cannot ready a suppressed Unit. `Mobilize` specifically decrements the suppression counter by 1 without readying on that same application (see rule 801.5a).
  - **803.1e.** Suppression does **not** remove combat assignments and does **not** prevent permanent Shield replenishment.
  - **803.1f.** Suppression counters clear when the Unit leaves Play, and **all** suppression counters are preserved through in-place `Transform`.

- **803.2. `Displace N`** *(Blue / Parallax)* — Example: `Spatial Displacement` (`base.CalculatedErasure`), `Reality Rejection` (`base.RealityRejection`).
  - **803.2a.** Move target enemy Unit or Asset from Play into its controller's Deck as the `N`th card from the top (1-indexed: `Displace 1` puts it on top of the Deck; `Displace 3` puts it 3rd from top).
  - **803.2b.** If the controller's Deck contains fewer than `N - 1` cards, the displaced card is clamped to the bottom of the Deck.
  - **803.2c.** `Displace N` runs ordinary leave-play cleanup (clearing counters, marked damage, temporary modifiers, and attachments) and is **not** destruction or death.

- **803.3. `Lien N`** *(Purple / Hollow Covenant)* — Example: `Foreclosure Writ` (`base.ForeclosureWrit`).
  - **803.3a.** Place `N` Lien counters on target enemy Unit or Asset.
  - **803.3b.** At the start of that permanent's controller's turn (Step 5 of `BEGIN`, after Essence refresh, Debt repayment, and normal draw), its controller must pay `{N}` (Essence equal to its Lien counters) or sacrifice that permanent.
  - **803.3c.** Lien counters persist while the permanent remains in Play and clear when it leaves Play.

- **803.4. `Lockdown N`** *(Yellow / Aegis)* — Example: `Containment Lockdown` (`base.ContainmentLockdown`).
  - **803.4a.** Place `N` Lockdown counters on target enemy Asset.
  - **803.4b.** While an Asset has one or more Lockdown counters, its activated abilities, triggered/observer abilities, `Transform` checks, and alternate-victory claims are disabled.
  - **803.4c.** At the end of its controller's turn (Step 2 of `END`), remove 1 Lockdown counter from that Asset. Lockdown counters clear if the Asset leaves Play.

- **803.5. `Impulse` Play** *(Red / Ash)* — Example: `Spoils of War` (`base.SpoilsofWar`), `Notorious Raiders` (`base.NotoriousRaiders`).
  - **803.5a.** Reveal the top `N` cards of your Deck without drawing them (does not trigger draw triggers or deck-exhaustion loss).
  - **803.5b.** Until end of turn, you may play those revealed cards by paying their ordinary costs and meeting their timing and Knowledge requirements; cards revealed via Impulse **cannot be studied**.
  - **803.5c.** At the end of your turn, before hand-size discard (Step 3 of `END`), purge any of those revealed cards that were not played this way.

### 804. Faction Identities & Standing Design Restrictions
- **804.1. Blue / Parallax:** Direct Knowledge acquisition, Knowledge scaling, `Insight`, `Forecast`, narrow stack `Cancel`, hand reveal/tax, and `Displace N` positional removal.
- **804.2. Green / The Primordial Strain (The Strain):** Biological growth, survival, `Adapt`, `Regenerate`, `Harvest`, `Killer`, permanent stat development, secondary Asset destruction, and `Transform`.
- **804.3. Purple / Hollow Covenant:** Death, sacrifice, `Drain`, `Decay`, recursion, `Forecast`, `Debt` (primary), opponent discard, graveyard purge, and `Lien N` upkeep taxation.
- **804.4. Red / Ash:** Aggression, `Blitz`, `Shrapnel N`, direct damage, primary Asset destruction, `Impulse` play, expendable troops, and `Debt` (secondary). **Standing Restriction:** Ash has **no `Trample`** on any Red card (including Red hybrids and transformed forms).
- **804.5. Yellow / Aegis:** Permanent Shield, `Mobilize`, `Command`, `Suppress`, `Lockdown N`, `Retaliate`, secondary graveyard containment, and battlefield control. **Standing Restriction:** Aegis has **no `Vigilance`** and **no Cancel** on any Yellow card (including Yellow hybrids). Both mechanics remain valid global rules outside Aegis.

---

## 900. Transform & Generated-Only Cards

### 901. Universal Transform Rules
- **901.1.** `Transform` is a universal presence-based mechanic available across all five factions on both Units and Assets (26 Transform pairs in the current catalogue: 21 Unit pairs and 5 Asset pairs).
- **901.2.** **Timing & Events:** When a card's `Transform:` condition is satisfied, transformation resolves automatically after the current effect and lethal checks complete (and before any phase transition exposes a new action window). Transformation emits **only one `Transform` event**—never a play, enter-Play, creation, death, or sacrifice event.
- **901.3.** **State Preservation on Unit Transform:** In-place Unit transformation preserves:
  - Instance UUID, owner, controller, and zone;
  - All existing permanent and temporary stat bonuses (with their original durations);
  - Marked damage (remaining Health adjusts by the difference between destination and source printed Health) and **spent Shield amount** (transformation does **not** replenish Shield);
  - Depletion state, deployment history, study history, combat assignments, `Deadly` combat-damage marks, and **all suppression counters**;
  - Independently granted keywords (with their original durations) and all legal attachments (illegal attachments are revalidated and removed if no longer legal).
- **901.4.** **Characteristic Replacement:** Printed name, subtypes, printed stats, intrinsic printed keywords, and intrinsic printed abilities are replaced by the destination form's printed characteristics. External continuous effects recalculate without double-counting, and a lethal check runs immediately afterward. If a Unit transforms during combat, combat continues using its transformed characteristics.
- **901.5.** **Zone Persistence, Copies & Costs:**
  - **901.5a.** Once transformed, the card remains in its transformed form in **all** zones (including Discard Pile, Hand, and Deck).
  - **901.5b.** Copies of a transformed card copy its transformed form.
  - **901.5c.** Transformed forms retain the original source card's printed Essence cost and Knowledge requirements.
  - **901.5d.** Transformation progress survives zone changes and controller changes (subject to the Asset observation-window rule in rule 902.3).
  - **901.5e.** Transforming into a new card identity resets any per-ability optional-replacement automation preferences to `Ask Every Time` (see rule 1003.3).
- **901.6.** **End-of-Turn Transform Checkpoints:** End-of-turn Transform conditions (such as `Aegis Commander`, `base.AegisCommander`) are evaluated in Step 1 of `END`, **before** other end-of-turn abilities resolve (see rule 405.1).

### 902. Asset Transform Cycle
- **902.1.** Five deck-buildable 2-cost Assets transform into generated-only destinations:
  - **Asset-to-Unit (3 pairs):** `Probability Engine` (`base.ProbabilityEngine`) -> `Oracle of Singularity` (`base.OracleofSingularity`); `Evolutionary Incubator` (`base.EvolutionaryIncubator`) -> `The Progenitor` (`base.TheProgenitor`); `Altar of Ascension` (`base.AltarofAscension`) -> `The Unhallowed` (`base.TheUnhallowed`).
  - **Asset-to-Asset (2 pairs):** `Clandestine Ordnance Shop` (`base.WeaponsDevelopmentFacility`) -> `Doomsday Arsenal` (`base.DoomsdayArsenal`); `Citadel Construction Site` (`base.CitadelConstructionSite`) -> `The Iron Citadel` (`base.TheIronCitadel`).
- **902.2.** **Asset-to-Unit Readying & Stats Exception:**
  - **902.2a.** An **Asset-to-Unit** Transform **readies** the newly transformed Unit (explicit exception to ordinary Transform depletion preservation) and uses the destination Unit's printed stats with no invented prior damage or spent Shield.
  - **902.2b.** An **Asset-to-Asset** Transform preserves depletion state.
  - **902.2c.** Both preserve instance identity, ownership, controller, zone, original deployment history, legal attachments, and applicable modifiers, and emit only a `Transform` event.
- **902.3.** **Observation Windows & Banked Progress:**
  - **902.3a.** Parallax (`Probability Engine`: completed `Forecast` inspecting >= 1 card), Strain (`Evolutionary Incubator`: allied Unit survives actual Health damage), Covenant (`Altar of Ascension`: allied Unit sacrificed), and Ash (`Clandestine Ordnance Shop`: actual Health damage dealt to opponent) observe only while in Play on their controller's turn, count at most 1 progress per qualifying turn (non-consecutive, threshold 3), and evaluate before other end-of-turn abilities.
  - **902.3b.** Leaving and re-entering Play or changing controller **preserves banked progress** but **resets the current observation window**, discarding unbanked events and open interval state. No retroactive credit is granted.
- **902.4.** **Aegis Interval Rule (`Citadel Construction Site` -> `The Iron Citadel`):**
  - **902.4a.** Observes complete intervals from one controller turn start to the next controller turn start, continuously in Play under the same controller, requiring no actual player Health damage during the interval (shield-only damage and non-damage Health loss do not disqualify).
  - **902.4b.** The partial interval after entering Play never counts; a new full interval opens at the next controller turn start following entry or controller change.
  - **902.4c.** The interval closes and evaluates at Step 1 of `BEGIN` (before Essence/Shield refresh; see rule 403.1). If it transforms into `The Iron Citadel`, it is eligible for its start-of-turn ability in Step 5 of that same turn.

### 903. Generated-Only Cards
- **903.1.** A card marked `generatedOnly: true` (**33** cards total: the **26** Transform destinations, the **5** Infrastructure Assets `Prediction Terminal`, `Incubation Pod`, `Bone Altar`, `Ammunition Cache`, and `Shield Station`, and the **2** named token Units `Bat` [`base.Bat`] and `Zombie` [`base.Zombie`]) **cannot** be included in Constructed decklists or sideboards, exported into decklists, offered in Draft packs, or produced by random card-generation effects.
- **903.2.** Generated-only cards may enter a match only via explicit named creation (such as Infrastructure Tomes or token-creating effects) or via `Transform`.

---

## 1000. Replacement/Prevention Effects & Optional Choices

OMEN uses a unified typed event pipeline: **Propose Attempt -> Apply Replacement/Prevention Effects -> Commit & Run Required State Checks -> Freeze Immutable Committed Facts -> Capture Triggered Abilities -> Place Pending Triggers at Enclosing Boundary**.

### 1001. Event Attempts, Lineages & Atomic Staging
- **1001.1.** **Granularity:** Each single draw (`DrawOneAttempt`), each damage application to a target (`DealDamageAttempt`), and each zone move (`MoveCardAttempt`) is its own attempt. Drawing `N` cards is an ordered series of `N` `DrawOneAttempt`s. `Trample` spillover is a separate replaceable attempt.
- **1001.2.** **Replacement Results:** An applicable replacement or prevention ability produces one of three structured outcomes without mutating live game state:
  - **Rewrite** the attempt's parameters (for example, redirecting a Play-to-Discard move to Purge so no `Died` fact occurs);
  - **Prevent** the attempt entirely (producing no committed fact); or
  - **Expand** the attempt into an ordered sequence of child attempts (for example, replacing one draw with two child draws).
- **1001.3.** **Once-Per-Lineage Rule:** Each replacement ability may be applied or declined **at most once** per event lineage. Replacement-generated child attempts inherit their parent's consumed-ability set, preventing self-loops (such as a draw doubler endlessly doubling its own generated draws). A separate event caused later by a triggered ability or card effect begins a fresh lineage.
- **1001.4.** **Sequential Depth-First Child Processing:** When a replacement expands an attempt into ordered child attempts, each child (including its nested descendants) is evaluated and resolved completely in generated order before advancing to its next sibling.
- **1001.5.** **Transactional Isolation & Whole-Parent Atomic Abort:** The entire parent operation—including all sequential depth-first replacement-generated children and required state checks—is evaluated against an isolated staged state before any live mutation, fact publication, or terminal settlement occurs. If **any** child fails validation, the **entire parent operation aborts atomically**: no earlier sibling, ancestor, descendant, resource payment, or triggered fact from that operation remains committed.

### 1002. Mixed Mandatory & Optional Replacement Ordering
- **1002.1.** **Single Deterministic Registration Order:** Mandatory and optional replacement abilities share **one deterministic ability-registration order**.
- **1002.2.** **Iterative Re-Evaluation:** At each step of evaluating an attempt:
  1. Find the earliest currently applicable, unconsumed replacement ability in registration order against the read-only pre-state view;
  2. If it is **mandatory**, apply it automatically without prompting;
  3. If it is **optional**, resolve it according to its current controller's per-ability preference (`Auto-Yes`, `Auto-No`, or `Ask Every Time`; see rule 1003);
  4. Mark that ability consumed for the current event lineage (whether applied or declined);
  5. Re-evaluate all remaining applicable unconsumed abilities against the rewritten attempt (or each generated child in depth-first order).
- **1002.3.** **No Affected Player:** Even if an event has no affected player, an optional replacement choice always belongs to the **current controller of that registered replacement ability**, and mandatory replacements continue in deterministic registration order.

### 1003. Optional Replacement Choices & Automation Preferences
- **1003.1.** **Controller Authority & Prompt Contents:** When an optional replacement requires a manual choice (`Ask Every Time`), the server suspends the entire parent staged transaction (committing no partial state) and issues a validated pending decision to the replacement ability's **current controller** with two legal options: **Apply** or **Decline**.
  - **1003.1a.** The pending decision carries stable decision and ability IDs, the replacement ability's approved rules text, and a short summary of the proposed event. Reconnecting displays the same pending choice.
  - **1003.1b.** Human and AI controllers receive the exact same legal choice set. The server derives and validates controller authority from the pending match decision.
- **1003.2.** **Per-Ability Automation Preferences:** The current controller of a card with an optional replacement ability may independently set, change, or revoke a per-ability preference for that ability:
  - **Auto-Yes:** Automatically Apply when applicable (consuming the ability for the lineage);
  - **Auto-No:** Automatically Decline when applicable (consuming the ability for the lineage);
  - **Ask Every Time:** Require a manual Apply/Decline prompt (default; revoking an automatic setting returns to Ask Every Time).
- **1003.3.** **Preference Lifecycle Reset:** Each preference is scoped strictly to the **current controller and current battlefield incarnation** of its originating card. Any controller change, battlefield departure/re-entry, `Transform` into a new card identity, or copying immediately resets the preference to `Ask Every Time`. Copies never inherit preferences.
- **1003.4.** **Future-Only Edits While Pending:** Changing or revoking a preference affects **future optional replacement decisions only**. An already-issued pending Apply/Decline prompt remains immutable and is never resolved, cancelled, or reinterpreted by a subsequent preference edit.
- **1003.5.** **Unavailable Controller:** If the authorized controller of a pending optional choice is disconnected or unavailable, the entire parent staged transaction remains suspended until an authorized response or an established match-level terminal/timeout/concession rule resolves the situation. The engine never silently applies, declines, or invents a fallback.

---

## 1100. Triggered Abilities, Simultaneous Events & Ordering

### 1101. Immutable Committed Facts & Trigger Capture
- **1101.1.** Triggered abilities observe **committed immutable facts** only—never uncommitted proposals or prevented events.
- **1101.2.** Matching triggers are **captured** at the moment each committed fact occurs, storing an immutable snapshot of the triggering fact, the ability's controller, and last-known source information.
- **1101.3.** **Source Lifetime:**
  - **1101.3a.** An entering permanent sees its own entry fact using post-entry state.
  - **1101.3b.** A departing permanent sees its own death/exit fact using its pre-exit snapshot. Once captured, a trigger persists even if its source leaves Play before placement or resolution.

### 1102. Enclosing-Boundary Trigger Placement & Ordering
- **1102.1.** **Never Resolve Inline:** Captured triggers are never resolved midway through their originating effect, cost payment, or combat-damage step.
- **1102.2.** **Enclosing Boundaries:** Captured triggers accumulate across the enclosing operation and are placed onto the unified Stack only when that enclosing boundary completes along with its required state checks:
  - Completing a player command (such as playing a card or activating an ability, including cost payment);
  - Completing a combat-damage stage;
  - Completing the resolution of a Stack item;
  - Completing a turn-phase automatic step.
- **1102.3.** **Collection & LIFO Resolution Order:** At the enclosing boundary, accumulated triggers are collected in deterministic order:
  1. **Turn player's** captured triggers first, in **ability registration order**;
  2. **Opponent's** captured triggers second, in **ability registration order**.
  - Because the Stack is LIFO (rule 605.2), insertion accounts explicitly for LIFO ordering so resolution order is deterministic and preserves ordinary `Fast`/Stack priority.
- **1102.4.** **Resolution-Time Validation:** Placed triggers retain their last-known source snapshots and undergo normal resolution-time target and legality checks when they resolve from the Stack.
- **1102.5.** **Aborted Operations:** If a parent staged operation aborts atomically (see rule 1001.5), all triggers captured within that aborted operation are discarded.

### 1103. Simultaneous Events & Simultaneous Exits
- **1103.1.** **Atomic Simultaneous Group:** A simultaneous event group (such as multi-target damage or simultaneous combat deaths) executes as **one atomic parent operation** with no externally visible intermediate child state and one shared trigger-placement checkpoint.
- **1103.2.** **Causal Input Fact Order:** Within an atomic simultaneous group, immutable committed facts are published in the originating operation's explicit **causal input order** (for example, damage facts always precede the death facts they cause). This fact order does not alter the turn-player-first trigger collection order at the shared boundary (rule 1102.3).
- **1103.3.** **Simultaneous Deaths & Exits:** When multiple permanents leave Play simultaneously, the engine captures the group's pre-exit source snapshots first, then performs departure cleanup **exactly once** per departing battlefield incarnation. Eligible self-death and last-known-source triggers are preserved for all departing permanents; any redirected or prevented departure emits no `Died` fact.

---

## 1200. Winning, Losing & Alternate-Victory Settlement

### 1201. General Terminal Rules
- **1201.1.** A match ends immediately when a terminal win or loss condition is reached at a rules checkpoint.
- **1201.2.** **First Sequential Result Wins:** If terminal conditions occur sequentially, stop all processing immediately after the first terminal result.
- **1201.3.** **Simultaneous Terminal Tiebreaker:** If **both** players simultaneously satisfy terminal victory conditions (or simultaneously reach terminal outcomes) at the exact same rules checkpoint, **the turn player wins the match**. OMEN has no draw match outcome.

### 1202. Standard Defeat Conditions
- **1202.1.** **Zero Health:** A player whose Health reaches 0 or less loses the game.
- **1202.2.** **Deck Exhaustion:** A player whose Deck becomes empty as the result of a normal draw attempt (after replacement processing; see rule 1001.1) loses the game. A prevented or redirected draw, or creating a card in Hand, does not cause deck exhaustion.
- **1202.3.** **Clock Expiration:** A player whose 20-minute match clock reaches 0 loses the game.
- **1202.4.** **Failed Debt Repayment:** A player who cannot pay their full due `Debt` at Step 3 of their `BEGIN` phase loses the game immediately before drawing (see rule 504.4c).
- **1202.5.** **Concession:** A player may concede at any time, immediately losing the match.

### 1203. Alternate-Victory Settlement
- **1203.1.** **Nonrespondable Settlement:** Alternate-victory claims settle directly at their established event checkpoint **without opening a player response window**. At settlement, the engine revalidates the victory condition and verifies that the same source Asset remains in Play under the same controller and is not disabled by `Lockdown` (see rule 803.4). Ordinary defeat conditions (including failed Debt repayment) and normal response windows for unrelated effects remain unchanged.
- **1203.2.** **Progress Counters & Copies:** Named progress counters on alternate-victory Assets clear when the Asset leaves Play. Multiple copies of an alternate-victory Asset accumulate counters independently.
- **1203.3.** **The Five Alternate-Victory Assets (`OMEN-BALANCE-002` Thresholds):**
  - **1203.3a. `The Unified Theorem` (`base.TheTheoryofEverything`, Blue, `{5}`, `{B}{B}{B}{B}`):** At the end of your turn, if you have at least `15{B}`, you win the game.
  - **1203.3b. `The Final Evolution` (`base.TheFinalEvolution`, Green, `{4}`, `{G}{G}{G}`):** At the end of your turn, if you control at least three distinct allied transformed Units in Play, each with **current Attack >= `5{A}`** and **current remaining Health >= `5{H}`** (not maximum Health), you win the game. Copies of transformed forms qualify even if the copy itself never underwent `Transform`; generated-only status alone does not qualify.
  - **1203.3c. `The Great Offering` (`base.TheGreatOffering`, Purple, `{4}`, `{P}{P}{P}`):** Gains 1 soul counter whenever you sacrifice an allied Unit (including as an activation cost; generic destruction does not count). At the end of your turn, if it has at least **14** soul counters, you win the game.
  - **1203.3d. `Total Insurrection` (`base.TotalWar`, Red, `{4}`, `{R}{R}{R}`):** Gains 1 assault counter whenever an allied Unit attacks—counting both ordinary declared attackers and accepted `Killer` attacks, once per attacking allied Unit per accepted attack (damage packets and rejected attacks do not count). At the end of your turn, if it has at least **15** assault counters, you win the game.
  - **1203.3e. `Total Containment Mandate` (`base.AbsoluteDominion`, Yellow, `{5}`, `{Y}{Y}{Y}`):** `Command 5: At the end of your turn, give this Asset a dominion counter.` Awards its qualifying dominion counter **before** evaluating victory, so the fifth qualifying turn wins immediately at that end-of-turn checkpoint.

---

## 1300. Constructed & Draft Rules

### 1301. General Deck Legality & Set Pools
- **1301.1.** Every card in a decklist or sideboard must be a valid, deck-buildable card from the active legal set(s) with a positive integer quantity.
  - **Set 1 (`base`):** **205** cards total (**172** deck-buildable, **33** generated-only). Legal by default in Constructed and Draft (`OMEN-SET-001` Ruling 4A).
  - **Set 2 (`set2`):** **67** deck-buildable cards (**57** dual-faction multicolored + **10** dual-color choice+creation Tomes), enabled via opt-in Set 1 + Set 2 formats (`239` combined deck-buildable cards). Legacy `base.<Card>` IDs for migrated Set 2 cards resolve via alias to `set2.<Card>`.
- **1301.2.** **Generated-Only Exclusion:** Generated-only cards (**33** total: the 26 Transform destinations, 5 Infrastructure Assets, and 2 named token Units `base.Bat` and `base.Zombie`; see rule 903) are strictly prohibited in Constructed Main Decks, Constructed Sideboards, and Draft pools/decks.
- **1301.3.** **No Rarity Limits:** Because OMEN has no rarities, all deck-buildable cards share the same copy-limit rules.

### 1302. Constructed Format
- **1302.1.** Players build decks from the active legal deck-buildable collection (**172** cards in Set 1 `base` default; **239** cards across Set 1 + Set 2).
- **1302.2.** **Copy Limit:** Constructed formats enforce a maximum of **3 copies** of any single canonical card (across Main Deck and Sideboard combined in Bo3; see rule 1304.1).
- **1302.3.** **Server Deck Loading & Queue Validation (Approved Ruling 2026-12-10, extended by `OMEN-BO3-001`):** Before enqueueing a player for Constructed play (`BO1_CONSTRUCTED`, `BO3_CONSTRUCTED`, `AI_BO1_CONSTRUCTED`, `AI_BO3_CONSTRUCTED`, or a Constructed Tournament Run), the match server validates that the submitted Main Deck contains **at least 45 cards** (with **no maximum**), an optional Sideboard of **0 to 15 cards**, at most **3 copies** of any single canonical card combined, only legal-set deck-buildable card IDs, and **no generated-only or token cards**. Illegal decklists are rejected cleanly before match pairing without disrupting other queued players.

### 1303. Two-Player Draft Format
- **1303.1.** **Draft Pool:** Draft offers are drawn uniformly without within-pack duplicates from the active legal deck-buildable card pool (all **33** generated-only cards are excluded).
- **1303.2.** **20-Round Pick-and-Swap Structure:**
  1. A Draft lasts **20 rounds** (`TOTAL_ROUNDS = 20`).
  2. At the start of each round, each of the two players is offered a fresh 3-card pack.
  3. Each player secretly picks 1 card from their 3-card pack and adds it to their drafted pool.
  4. The remaining 2 cards from each pack are **swapped** to the other player.
  5. Each player picks 1 card from the 2-card swapped pack and adds it to their drafted pool (the 1 leftover card is discarded).
  6. After 20 rounds, each player has a **40-card drafted pool** (2 picks per round x 20 rounds).
- **1303.3.** **Draft Deck Construction:** After the 20 rounds complete, each player constructs a match deck of **30 to 40 cards** using only cards from their drafted pool, with no card exceeding the quantity drafted. Draft matches do not impose the Constructed 3-copy cap if a player drafted more than 3 copies of a card.

### 1304. Best-of-3 (Bo3) Match Variants & 15-Card Sideboarding (`OMEN-BO3-001`)
Best-of-3 match variants operate alongside Best-of-1 across Constructed and Draft play (including Ranked queues and optional Bo3 Tournament Runs). The first player to win 2 games wins the Bo3 series (`2–0` or `2–1`).
- **1304.1. Combined 3-Copy Limit (`BO3-1A`):** A Constructed Bo3 deck consists of a Main Deck of **at least 45 cards** (no maximum) and an optional Sideboard of **0 to 15 cards**. The **3-copy limit** per canonical card applies across the **Main Deck and Sideboard combined** (only legal-set, non-token, non-generated-only cards are permitted).
- **1304.2. Deterministic Game 2 / Game 3 Starting Player (`BO3-2`):** The starting player of Game 1 is chosen uniformly at random by the server. In Game 2 and Game 3 of a Bo3 series, the **loser of the immediately preceding game automatically plays first** (server-authoritative; no play-or-draw modal).
- **1304.3. Constructed Between-Game Sideboarding, Timer & Auto-Revert (`BO3-3A`):** Between games of a Constructed Bo3 series, players enter a **120-second** server-authoritative sideboarding window. Asymmetric swaps between the registered Main Deck and registered Sideboard are allowed provided that:
  1. The post-sideboard Main Deck contains **at least 45 cards**;
  2. The post-sideboard Sideboard contains **at most 15 cards**; and
  3. The exact multiset union (`postMain ∪ postSideboard`) equals the player's registered pool (`registeredMain ∪ registeredSideboard`).
  Players cannot modify their configuration after locking in (`Ready`). If the 120-second timer expires before a player locks in, the server locks their latest valid configuration (falling back to their registered configuration if needed). At match end, both players' decks **automatically revert** to their registered original Main Deck and Sideboard.
- **1304.4. Draft Bo3 Sideboarding (`BO3-4A`):** In Draft Bo3, a player's entire **40-card drafted pool** serves as their registered pool: the registered Main Deck contains **30 to 40** cards from that drafted pool, and the remaining **0 to 10** drafted cards form the Sideboard. Between games, players may perform asymmetric swaps within the same 120-second timer provided the post-sideboard Main Deck contains **30 to 40** cards and `postMain ∪ postSideboard` equals the exact same 40-card drafted pool. Decks automatically revert at match end.
- **1304.5. Series Scoring, Concession, Forfeit & Single Atomic Settlement:** Conceding a live game ends only that game (advancing to sideboarding if neither player has 2 wins, or concluding the series on the opponent's 2nd win). Explicitly forfeiting the series (or conceding during sideboarding) awards the Bo3 match immediately. Ranked MMR (`OMEN-RANK-001`) and Tournament Run records (`OMEN-RUNS-001`) settle atomically and idempotently **once per completed Bo3 match**, never per individual game.

### 1305. Tournament Runs (`OMEN-RUNS-001`) & Ranked Matchmaking (`OMEN-RANK-001`)
- **1305.1. 7-Win / 3-Loss Tournament Runs (`RUN-1B`):** Constructed Runs (`RUN_FORMAT_CONSTRUCTED`) and Draft Runs (`RUN_FORMAT_DRAFT`) conclude upon reaching **7 Wins** (`COMPLETED_TROPHY`), **3 Losses** (`ELIMINATED`), or explicit `ResignRun` (`RESIGNED`, blocked while in an active match). A player may maintain at most **1 active Constructed Run** and **1 active Draft Run** concurrently.
- **1305.2. Run Deck Mutability (`RUN-1B`):**
  - **Constructed Runs:** The registered Constructed deck is **locked** for the entire run.
  - **Draft Runs:** The server extracts the immutable **40-card drafted pool** directly from the player's completed server-owned Draft. Between matches (while neither queued nor in-match), the player may edit their **30 to 40 card** active deck strictly as a subset of that same 40-card pool.
- **1305.3. Run & Ranked Matchmaking:** Constructed Runs pair only against Constructed Runs and Draft Runs only against Draft Runs using record-differential expanding-window matchmaking. Ranked PvP maintains independent Constructed and Draft rating ladders across seven tiers (`Initiate`, `Operative`, `Analyst`, `Warden`, `Arbiter`, `Sovereign` with divisions `III–I`, and rating-ordered `Apex` at `2800+`), excluding AI, Tutorial, and Solitaire modes.

---

## 1400. Complete Glossary

- **Action:** A one-shot card type that resolves its effects and moves to its controller's Discard Pile. Slow unless it has the `Fast` supertype. (See rule 202.3.)
- **Active Player:** The player who currently holds initiative to take an action or pass. (See rule 103.1.)
- **Adapt N:** Numbered keyword. Once per turn, when this Unit survives actual Health damage (> 0), permanently give it `+N{A}/+N{H}`. (See rule 801.1.)
- **Allied Unit:** A Unit in Play controlled by the source's controller. (See rule 205.6.)
- **Any Enemy:** Either an enemy Unit in Play or the opposing player. (See rule 205.6.)
- **Asset:** A persistent non-combat card type in Play with ongoing, triggered, activated, or Transform abilities. (See rule 202.2.)
- **Attempt:** A proposed, pre-mutation game event evaluated against replacement and prevention effects before commit. (See rule 1001.1.)
- **Battlefield Incarnation:** One continuous stay of a card in Play from entry until departure. Leaving and re-entering Play creates a new incarnation. (See rule 302.2.)
- **Best-of-3 (Bo3):** A match variant where the first player to win 2 games wins the match, with 120-second between-game sideboarding, loser-first Game 2/3, and automatic post-match deck revert. (See rule 1304.)
- **Blitz:** Presence-based keyword allowing a Unit to attack on the turn it enters Play. (See rule 802.1.)
- **Command (`Command N:`):** Presence-based Aegis keyword checking whether you control at least `N` other ready allied Units (or `N` ready allied Units total for non-Unit Assets). (See rule 802.2.)
- **Controller:** The player who currently controls a card or ability. (See rule 103.2.)
- **Deadly:** Presence-based keyword making any actual combat damage (> 0 Health damage) dealt by the source lethal to a Unit. (See rule 802.3.)
- **Debt N:** Numbered keyword representing an Essence obligation due at Step 3 of the indebted player's next own `BEGIN` phase; inability to pay in full causes immediate game loss before draw. (See rules 504 and 801.2.)
- **Decay:** Presence-based keyword that permanently reduces a Unit's maximum Health, current Health, and Attack by 1 at the start of its controller's turn. (See rule 802.4.)
- **Deck:** A player's private, ordered draw pile. (See rule 301.1a.)
- **Defender:** Presence-based keyword preventing a Unit from attacking. (See rule 802.5.)
- **Deplete:** To exhaust/turn a permanent sideways (for example, by attacking, paying `{Use}`, or being suppressed). (See rule 205.6.)
- **Deployment Restriction:** The rule preventing a Unit from attacking on the turn it enters Play unless it has `Blitz`. (See rule 701.2.)
- **Discard Pile:** A player's public pile of resolved Actions, discarded cards, and destroyed/sacrificed permanents. (See rule 301.1d.)
- **Displace N:** Named Blue positional removal action (not a structured keyword) moving a target enemy Unit or Asset from Play into its controller's Deck as the `N`th card from the top (1-indexed, clamped to bottom), running ordinary leave-play cleanup. (See rule 803.2.)
- **Drain:** Presence-based keyword that heals its source Unit by the amount of actual Health damage (> 0) it deals. (See rule 802.6.)
- **Essence:** Spendable resource used to play cards, activate abilities, and repay `Debt`. Distinct from persistent Knowledge. (See rule 501.)
- **Evasive:** Presence-based keyword restricting blockers to Units with `Evasive` or `Reach`. (See rule 802.7.)
- **Fact:** An immutable record of a committed game event used to match and capture triggered abilities. (See rule 1101.1.)
- **Fast:** The sole card supertype, independent of card type, granting fast play timing without automatic card draw or `Blitz`. (See rule 203.1.)
- **FirstStrike:** Presence-based keyword causing a Unit to deal combat damage in the First-Strike stage before normal-stage Units. (See rule 802.8.)
- **Forecast N:** Numbered keyword allowing private inspection of up to `N` top cards of your Deck, putting any number on the bottom and the rest on top in any order. (See rule 801.3.)
- **Generated-Only:** A card (`generatedOnly: true`) excluded from decklists, sideboards, Draft packs, and random generation, entering play only via explicit creation or `Transform`. (See rule 903.)
- **Hand:** A player's private zone of playable/studiable cards. Subject to a 7-card limit at the turn player's `END` phase. (See rules 301.1b and 405.1.)
- **Harvest (`Harvest:`):** Presence-based keyword marking a triggered ability that fires whenever another allied Unit dies while the source is in Play. (See rule 802.9.)
- **Impulse Play:** Red card-access mechanic revealing the top `N` cards of your Deck (without drawing) so you may play them until end of turn (cannot be studied), purging any unplayed cards at end of turn before hand-size discard. (See rule 803.5.)
- **Initiative (Priority):** Authority to take the next legal game action or pass. (See rule 604.)
- **Insight N:** Numbered Parallax keyword reducing a card's Essence cost by 1 per `{B}` Knowledge above its printed `{B}` requirement, capped at `N` and floored at 0. (See rule 801.4.)
- **Killer:** Presence-based keyword granting a slow, once-per-battlefield-entry activated combat action to attack an enemy Unit directly in a main phase. (See rule 802.10.)
- **Knowledge:** Persistent, non-consumed faction threshold pool (`{B}`, `{G}`, `{P}`, `{R}`, `{Y}`) that gates card play and unlocks conditional upgrades. (See rule 502.)
- **Lien N:** Named Purple upkeep-tax action (not a structured keyword) placing `N` Lien counters on a target enemy Unit or Asset; at the start of its controller's turn (Step 5 of `BEGIN`), they must pay `{N}` or sacrifice that permanent. (See rule 803.3.)
- **Lifelink:** Presence-based keyword causing the source's controller to gain Health equal to actual Health damage (> 0) dealt by the source. (See rule 802.11.)
- **Lineage:** An event attempt together with all replacement-generated rewrites and child attempts derived from it; each replacement ability applies or is declined at most once per lineage. (See rule 1001.3.)
- **Lockdown N:** Named Yellow Asset-containment action (not a structured keyword) placing `N` Lockdown counters on a target enemy Asset, disabling its activated/triggered/observer abilities, `Transform` checks, and alternate-victory claims while counters remain; 1 counter is removed at the end of its controller's turn. (See rule 803.4.)
- **Mobilize N:** Numbered Aegis keyword selecting up to `N` distinct depleted other allied Units; decrements suppression by 1 on suppressed targets (leaving them depleted) or readies unsuppressed targets. (See rule 801.5.)
- **Owner:** The player whose deck started with a card, or for whom a generated card was created. (See rule 103.3.)
- **Permanent:** A Unit or Asset currently in the Play zone. (See rule 202.5.)
- **Play:** The shared public battlefield zone where permanents reside. (See rule 301.1c.)
- **Purge:** To remove a card from active game zones into `None`. Purge is not death or sacrifice. (See rules 301.1f and 303.1.)
- **Reach:** Presence-based keyword permitting a Unit to block `Evasive` attackers. (See rule 802.12.)
- **Ready:** An upright (non-depleted) permanent able to attack, block, or pay `{Use}` costs. (See rule 205.6.)
- **Regenerate N:** Numbered Strain keyword healing `N{H}` from the Unit at the end of its controller's turn while in Play. (See rule 801.6.)
- **Replacement Effect:** An event ability that rewrites, prevents, or expands a proposed attempt before mutation. (See section 1000.)
- **Retaliate (`Retaliate:`):** Presence-based Aegis keyword triggering once per completed blocking combat after lethal checks if the source survived as a blocker. (See rule 802.13.)
- **Sacrifice:** Voluntary destruction of an allied Unit (cost or explicit instruction), emitting both `Sacrificed` and (if moving to Discard) `Died` facts. (See rule 706.3.)
- **Shield (`N{S}`):** A damage-absorbing layer consumed before Health. Temporary Shield expires at turn end; permanent Shield replenishes at Step 2 of its controller's `BEGIN` phase. Fully Shield-absorbed hits do not count as "survives damage." (See rule 704.)
- **Shrapnel N:** Numbered Ash combat keyword. Whenever a Unit with `Shrapnel N` is blocked, it immediately deals `N` damage to the defending player upon blocker declaration. (See rule 801.7.)
- **Sideboard:** Optional reserve pool of `0–15` cards in Constructed Bo3 (sharing the combined 3-copy limit with the Main Deck) or the remaining `0–10` cards of a 40-card drafted pool in Draft Bo3, used for 120-second between-game swaps. (See rule 1304.)
- **Slow Timing:** Play/activation timing restricted to the turn player during `MAIN_BEFORE` or `MAIN_AFTER` with initiative and an empty Stack. (See rule 604.1.)
- **Stack:** The single shared LIFO zone where played cards, activated abilities, and placed triggered abilities await resolution. (See rule 605.)
- **Study:** A once-per-own-turn slow action on a Hand card granting +1 ordinary Essence, +1 maximum Essence, and Knowledge (purging Tomes and applying Tome rewards). (See rule 503.)
- **Suppress:** Named Aegis action (not a structured keyword) that depletes a target enemy Unit and adds 1 suppression counter, causing future normal ready steps (or `Mobilize`) to consume a counter instead of readying. (See rule 803.1.)
- **Tome:** A study-only, costless card type that purges itself on Study to grant Essence, Knowledge, and optional created cards. (See rules 202.4 and 503.4.)
- **Tournament Run:** A 7-Win / 3-Loss multi-match gauntlet for Constructed (locked deck) or Draft (active 30–40 card deck editable between matches strictly from the 40-card drafted pool). (See rule 1305.)
- **Trample:** Presence-based keyword allowing an attacking Unit's excess combat damage over a blocker's remaining Health to spill over to the defending player. (See rule 802.14.)
- **Transform (`Transform:`):** Presence-based keyword transforming a Unit or Asset in place into its designated `transformInto` destination when its condition is met. (See rules 802.15 and 900.)
- **Triggered Ability:** An event ability that captures when a matching committed fact occurs and is placed on the Stack at the enclosing boundary. (See section 1100.)
- **Turn Player:** The player whose turn is currently in progress. Wins simultaneous terminal tiebreakers. (See rules 103.1 and 1201.3.)
- **Unblockable:** Presence-based keyword preventing any Unit from blocking the attacker. (See rule 802.16.)
- **Unit:** A persistent combat card type with printed Attack, Health, and Shield. (See rule 202.1.)
- **Vigilance:** Presence-based keyword allowing a Unit to attack without depleting. (See rule 802.17.)
