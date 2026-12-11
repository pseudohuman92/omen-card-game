# OMEN — Faction Candidate Mechanics Catalogue (25 Proposals)

> **Goal:** `OMEN-MECHANICS-001` (Design Only) · **Date:** 2026-12-11  
> **Authorization Boundary:** This document is a **design catalogue for user review and selection**. It makes **zero** mutations to `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Lore/`, `Server/`, or `Client/`. No candidate mechanic or illustrative card below is canon or approved until explicitly selected by the user.  
> **Authoritative Sources Audited:** `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md`, `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/docs/CARD_POOL_ANALYSIS.md`, `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md`, and `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`.

---

## 1. Pre-Design Audit: Mechanical Gaps, Lore Alignment & Standing Invariants

Before proposing new mechanics, the existing 257-card pool, 20 active structured keywords, and 10 dual-color themes were audited so every candidate fills a **genuine structural, gameplay, or thematic gap** with zero duplication.

### 1.1 Existing Mechanics Covered (Excluded from Duplication)
- **Mono-Faction Primaries & Secondaries:** Blue (`Insight`, `Forecast`, `Evasive`, bounce/top-deck, direct `{B}` gain), Green (`Adapt`, `Harvest`, `Regenerate`, `Killer`, `Trample`), Purple (`Debt` primary, `Drain`, `Deadly`, `Decay`, `Forecast`, sacrifice/recursion), Red (`Blitz`, `Debt` secondary, `FirstStrike` transform-only, direct damage), Yellow (`Shield`, `Mobilize`, `Command`, `Suppress`, `Retaliate`, `Defender`, `Reach` transform-only), Universal (`Transform`).
- **Dual-Color Themes (`Guides/multicolor_design_ideas.md`):** `BG` Synthesis (knowledge → growth), `BP` Forbidden Knowledge (sacrifice → knowledge/draw), `BR` Overclock (knowledge → burst Essence/burn), `BY` Protocol (knowledge → temporary `{S}`), `GP` Assimilate (purge own discard → growth), `GR` Bloodrush (attacked → growth), `GY` Fortify (survive damage/Shield → growth), `PR` Martyrdom (sacrifice → damage), `PY` Memorial (death → defense/recursion), `RY` Formation (attack together → buff/Shield).

### 1.2 Priority Structural & Thematic Gaps Targeted
1. **Zero Non-Unit Interaction Vacuum:** 0 cards across 257 interact with enemy Assets (43 main + 7 generated, including all 5 Alt-Win Assets), 0 interact with the stack, and 0 disrupt opponent hands. Every faction below receives at least one color-pie-authentic Asset or non-unit interaction candidate.
2. **`Insight` & Blue Curve Bottleneck:** Only 3 main-deckable `Insight` cards exist (`SingularityProtocol` triggers on literally 1 Action in the pool), and Blue's curve is top-heavy (mean E=3.58).
3. **Green Self-Damage & Lore Voice Gap:** Only 3 self-damage enablers support 8 survive-damage payoffs; mono-Green has only 2 Fast Actions; and Strain's canonical mutual-aid *Weir Nests* / *Shelterkeepers* / *Trackers* identity is absent from cards.
4. **Purple Debt Payoff & Graveyard Counterplay Gap:** 0 cards can purge an opponent's discard pile; only 2 mono-Purple `Debt` payoffs exist; Covenant flavor needs contemporary ledger/mortuary horror (*Witnesses*, *Keepers of Accounts*, *Ninth Ledger House*) rather than vampires/demons.
5. **Mono-Red Unit Famine & Shield Polarity:** Mono-Red has only 7 Units (0 costing E≥4), struggles against replenishing Aegis Shields (`2.18` `(A+H+S)/E`), and needs grounded *Cinder Row* insurgency mechanics rather than standing-army tropes.
6. **Yellow Containment & Active Shield Play:** `Retaliate` (1 main) and `Suppress` (3 main) are thin; Aegis needs active civic-security mechanics (*Containment Command*, *Civic Protection Bureaus*, *Systems Directorate*) that avoid passive stat-wall stalemates.
7. **Dual-Color Parity:** Cross-faction hooks intentionally prioritize the **9 underserved 5-card dual pairs** (`BG`, `BP`, `BR`, `BY`, `GP`, `GR`, `GY`, `PY`, `RY`) rather than further expanding `PR` (already 12 cards).

### 1.3 Standing OMEN Invariants (100% Enforced Across All 25 Candidates)
- **Card types & speed:** `Action` + independent `Fast` supertype (`Fast Action`); zero retired `Research` or `Graft`.
- **Resources:** Persistent Knowledge (never spent); Essence refreshes at turn start; temporary Essence expires at turn end.
- **Color-pie bans:** Zero Red `Trample` (mono or hybrid); zero Yellow `Vigilance` or `Cancel` (mono or hybrid).
- **Combat & timing:** Normal attacks target the opposing player only; damage triggers require actual Health damage (fully Shield-absorbed damage does not qualify); permanent stat/Shield grants omit "permanently"; paired signed stat modifiers (`+1{A}/+0{H}`); canonical icon order `{B} → {G} → {P} → {R} → {Y}`; activated cost order `{Essence}, {Use}, [cost]:`.
- **Setting & tone:** Grounded contemporary dark realism with unresolved metaphysics; Aegis is a civic security and containment organization, not a tyrannical regime.

---

## 2. Parallax Institute (Blue — `{B}`)

**Faction Gaps:** `Insight` / discounted-Action famine (`SingularityProtocol` matches 1 card); heavy curve (mean E=3.58) with weak E=1–2 defense; zero Asset, stack, or hand interaction; sci-fi flavor drift away from grounded observational science (*Meridian Annex*, *Directorate of Methods*, *Archive of Discrepancies*).

---

### B1. `Extrapolate`
- **Form:** Keyword Action (`Extrapolate.`)
- **Exact Rules Template:**
  > `Extrapolate.` *(Reveal the top card of your deck. Until end of turn, you may play it from the top of your deck, and it costs `{1}` less to play. You must still meet its Knowledge requirements.)*
- **Flavor Rationale:** Embodies Parallax's *Directorate of Methods* and *Field Observatories* — turning a single verified observation into immediate operational leverage before the window of statistical validity closes.
- **Illustrative Example Cards:**
  1. **Meridian Analyst** — Unit (`Human/Analyst`) · Cost `{2}` · `{B}` · `1{A}/3{H}`  
     `When this unit enters play, Forecast 1.`  
     `{2}, {Use}: Extrapolate.`
  2. **Projection Loop** — Fast Action · Cost `{2}` · `{B}{B}`  
     `Forecast 2, then Extrapolate.`  
     `{B}{B}{B}{B} - Gain {B}.`
  3. **Methods Field Unit** — Unit (`Human/Researcher`) · Cost `{3}` · `{B}{B}` · `2{A}/3{H}`  
     `When this unit enters play, Extrapolate.`  
     `The first time each turn you play a card for less than its printed cost, draw a card.`
- **Cross-Faction & Hybrid Synergy Hooks:** Directly unlocks `base.SingularityProtocol` (every Action played via `Extrapolate` is played below printed cost!) and supercharges `Forecast` (`B`/`BP`). Smooths `BR` (Overclock) burst turns, `BG` (Synthesis) curve-outs, and `BY` (Protocol) reactive turns.
- **Rules & Engine Complexity:** **Medium.** Requires a temporary per-card playable-from-top-of-deck permission + `{1}` cost modifier expiring at end of turn (`StagedMatchTransaction` / `Game` play-legality check). Zero new zones; reveals top card via existing snapshot visibility.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Chaining multiple `{1}`-discounted cantrips into free loops on one turn.
  - *Guardrail:* Never reduce total cost below `{0}` (or floor at `{1}` on high-frequency engines if needed), keep `Extrapolate` on E=2+ cards or `{Use}`-gated abilities, and remember Tomes have `essenceCost: null` (cannot be "played" as spells, only Studied normally — state explicitly in comprehensive rules).

### B2. `Displace N`
- **Form:** Parameterized Keyword Action (`Displace N` on Actions/Units)
- **Exact Rules Template:**
  > `Displace target enemy unit or Asset N.` *(Put it into its owner's deck Nth from the top. If that deck has fewer than N-1 cards, put it on the bottom.)*
- **Flavor Rationale:** Grounded in Parallax's *Archive of Discrepancies* and *Containment Secretariat* — removing an anomalous object or hostile operative from active circulation and burying it back in the noise without crude physical destruction.
- **Illustrative Example Cards:**
  1. **Spatial Redaction** — Action · Cost `{3}` · `{B}{B}`  
     `Displace target enemy unit or Asset 3.`  
     `{B}{B}{B}{B} - Displace it 5 instead.`
  2. **Interval Warden** — Unit (`Human/Analyst`) · Cost `{4}` · `{B}{B}{B}` · `2{A}/4{H}` · `Evasive`  
     `When this unit enters play, Displace target enemy Asset 4.`
  3. **Emergency Reclassification** — Fast Action · Cost `{2}` · `{B}{B}`  
     `Displace target enemy unit with cost {3} or less 2.`
- **Cross-Faction & Hybrid Synergy Hooks:** Solves Blue's **0-Asset-interaction** gap cleanly without giving Blue permanent Asset destruction. Pairs with `BY` (Protocol) tempo control, `BP` (Forbidden Knowledge) stall, and `BR` (Overclock) tempo openings.
- **Rules & Engine Complexity:** **Low–Medium.** Uses existing `MoveCardAttempt` (`Play → Deck`) with a positional insertion index `min(N - 1, deck.size())`. Resets battlefield state cleanly just like bounce; triggers `CardMoved` fact in `LiveEventCoordinator`.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Repeatedly tucking the opponent's only draw step (`Displace 1` / `Displace 2`) creates miserable mana-screw lockouts.
  - *Guardrail:* Reserve `Displace 1` for high-threshold upgrades; default to `Displace 3–4` on E=3–4 spells so the opponent still draws fresh cards while the displaced threat is delayed.

### B3. `Discrepancy`
- **Form:** Ability Word (`Discrepancy — If your total Knowledge exceeds your maximum Essence, [effect].`)
- **Exact Rules Template:**
  > `Discrepancy — If your total Knowledge exceeds your maximum Essence, [effect].`
- **Flavor Rationale:** Named for OMEN's canonical *Meridian Discrepancy* and Parallax's *Archive of Discrepancies* — measuring the exact moment institutional understanding outpaces raw operational capacity.
- **Illustrative Example Cards:**
  1. **Archive Clerk** — Unit (`Human/Archivist`) · Cost `{1}` · `{B}` · `1{A}/2{H}`  
     `Discrepancy — When this unit enters play, Forecast 2.`
  2. **Anomalous Reading** — Fast Action · Cost `{2}` · `{B}`  
     `Target enemy unit gets -2{A}/-0{H} until end of turn.`  
     `Discrepancy — Draw a card.`
  3. **Observatory Relay** — Asset · Cost `{3}` · `{B}{B}`  
     `{1}, {Use}: Gain {B}.`  
     `Discrepancy — At the start of your turn, Forecast 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** Uniquely exploits OMEN's core **Essence vs. Knowledge** split! Directly rewards double-pip Tomes, Blue's direct `Gain {B}` cards, `BG` (Synthesis), `BP` (Forbidden Knowledge), `BR` (Overclock), and `BY` (Protocol). Gives Blue real E=1–2 early board presence.
- **Rules & Engine Complexity:** **Low.** Pure read-only predicate on `RulesView` (`player.totalKnowledge() > player.maxEssence()`). Zero new events, counters, or prompts.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Playing a single double-pip Tome on Turn 1 turns `Discrepancy` on permanently for the whole game, making it trivial rather than a deckbuilding puzzle.
  - *Guardrail:* Tune `Discrepancy` bonuses as modest, fair early-game edges (cantrip, `Forecast 1`, `+1{A}/+1{H}`), or on higher-impact cards require `exceeds your maximum Essence by at least 2` (or `your {B} exceeds your maximum Essence`).

### B4. `Audit N`
- **Form:** Parameterized Keyword Action (`Audit N.`)
- **Exact Rules Template:**
  > `Audit N.` *(Look at the enemy player's hand and choose a non-Tome card in it. That card costs `{N}` more to play until the end of its controller's next turn.)*
- **Flavor Rationale:** Draws directly on Parallax's *Glass Ward Review* and *Consent Caucus* — procedural review and compliance holds that expose an opponent's plan and stall a critical deployment by one crucial cycle.
- **Illustrative Example Cards:**
  1. **Review Examiner** — Unit (`Human/Inspector`) · Cost `{2}` · `{B}` · `1{A}/3{H}`  
     `When this unit enters play, Audit 2.`
  2. **Compliance Hold** — Fast Action · Cost `{1}` · `{B}`  
     `Audit 2. Forecast 1.`
  3. **Glass Ward Dossier** — Asset · Cost `{3}` · `{B}{B}`  
     `When this Asset enters play, Audit 2.`  
     `{2}, {Use}: Audit 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** Fills OMEN's **0 opponent hand-disruption** vacuum without encroaching on Purple's discard identity. Delays unanswerable Assets or sweepers (`Orbital Strike`, `Nuclear Blast`) by a turn; strong in `BY` (Protocol) and `BP` (Forbidden Knowledge) control shells.
- **Rules & Engine Complexity:** **Medium–High.** Requires a `PendingDecision` hand-reveal selector (including client UI for viewing opponent hand + picking 1 card), plus a temporary cost-increase tag on a hidden-zone card that expires at the end of the affected player's next turn.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Repeatable `Audit` (like an uncapped Asset) reveals the opponent's hand every turn and locks out their top-end indefinitely.
  - *Guardrail:* Keep `Audit` primarily on one-shot Actions and ETB Units; if placed on an Asset, cost activation at `{3}, {Use}` or cap to `Audit 1` and prevent stacking multiple Audit taxes on the same card.

### B5. `Override N`
- **Form:** Parameterized Keyword Action (`Override N` — Fast Stack Interaction)
- **Exact Rules Template:**
  > `Override target Action, Asset, or activated ability N.` *(Cancel it unless its controller pays `{N}`.)*
- **Flavor Rationale:** Reflects Parallax's *Intervention Circle* — precision signal interruption that disrupts an opponent's timing window without needing brute-force destruction.
- **Illustrative Example Cards:**
  1. **Signal Interruption** — Fast Action · Cost `{2}` · `{B}{B}`  
     `Override target Action or Asset 2.`  
     `{B}{B}{B}{B} - Override it 4 instead.`
  2. **Protocol Jammer** — Fast Action · Cost `{1}` · `{B}`  
     `Override target activated ability 2. Draw a card.`
  3. **Intervention Specialist** — Unit (`Human/Technician`) · Cost `{3}` · `{B}{B}` · `2{A}/2{H}`  
     `{1}, {Use}, Sacrifice this unit: Override target Action or Asset 2.` *(Fast)*
- **Cross-Faction & Hybrid Synergy Hooks:** Addresses **0 stack interaction** and **0 Asset interaction** simultaneously! Soft tax-cancellation is fair against midrange/aggro while giving Blue real agency on the opponent's turn; pairs cleanly with `BR` (Overclock) tempo and `BP` control. *(Strictly excluded from Yellow / `BY` per the No-Yellow-Cancel invariant!)*
- **Rules & Engine Complexity:** **Medium–High.** Requires stack-target legality (including Assets on the stack and activated abilities), plus a `PendingDecision` pay-`{N}`-or-cancel prompt for the spell's controller. Must preserve OMEN's Debt rule (*cancelled cards incur no Debt*).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Too many cheap stack counters turn Blue into a "draw-go" permission deck that punishes proactive play.
  - *Guardrail:* Keep `Override` strictly soft-tax (`N=2–3`, never unconditional hard Cancel), print sparingly (2–3 cards per set), and **never** put `Override` on Yellow or `BY` cards.

### Parallax (Blue) Side-by-Side Comparison

| Candidate | Form | Design Space | Draft Appeal | Constructed Appeal | Board Complexity | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **B1. `Extrapolate`** | Keyword Action | High | High | Very High | Low | High | Medium |
| **B2. `Displace N`** | Param. Keyword Action | Medium–High | High | High | Very Low | High | Low–Medium |
| **B3. `Discrepancy`** | Ability Word | High | Medium | High | Low | Very High (OMEN-native) | Low |
| **B4. `Audit N`** | Param. Keyword Action | Medium | Medium | High | Medium (hidden-zone memory) | High | Medium–High |
| **B5. `Override N`** | Param. Keyword Action | Medium | Low–Medium | High | Low | Medium (classic TCG) | Medium–High |

**Recommended Top 2 Picks (Parallax):**
1. **`Extrapolate` (B1):** Single-handedly fixes `SingularityProtocol`, rewards `Forecast`, smooths Blue's heavy E=3.58 curve, and plays intuitively in both Draft and Constructed.
2. **`Displace N` (B2):** Cleanest, lowest-complexity solution to Blue's 0-Asset-interaction gap with zero new zones and crisp tempo identity. *(Runner-up: `Discrepancy` B3 if prioritizing a low-complexity E=1–2 set mechanic.)*

---

## 3. Primordial Strain (Green — `{G}`)

**Faction Gaps:** Only 3 self-damage enablers for 8 survive-damage payoffs (`Adapt`/`Fortify`); only 2 mono-Green Fast Actions; 0 Asset interaction; 0 main-deckable `Reach` units; total absence of Strain's canonical *Weir Nests* / *Shelterkeepers* / *Trackers* community voice. *(Zero retired `Graft`.)*

---

### G1. `Shelter N`
- **Form:** Parameterized Replacement Keyword (`Shelter N`)
- **Exact Rules Template:**
  > `Shelter N` *(Once each turn, when another allied unit would take damage, you may redirect up to N of that damage to this unit instead.)*
- **Flavor Rationale:** Directly embodies Strain's *Weir Nests* and *Shelterkeepers* (Edda Vale) — altered survivors physically interposing their resilient bodies to shield vulnerable nestmates from Aegis sweeps and Red fire.
- **Illustrative Example Cards:**
  1. **Weir Nest Matron** — Unit (`Mutant/Warden`) · Cost `{3}` · `{G}{G}` · `2{A}/5{H}`  
     `Shelter 2.`  
     `Whenever this unit survives damage, give it +1{A}/+1{H}.`
  2. **Floodline Protector** — Unit (`Mutant/Guardian`) · Cost `{2}` · `{G}` · `1{A}/4{H}`  
     `Shelter 1. Regenerate.`
  3. **Nest Carapace** — Fast Action · Cost `{2}` · `{G}`  
     `Give target allied unit +0{A}/+3{H} and Shelter 3 until end of turn.`
- **Cross-Faction & Hybrid Synergy Hooks:** Massive engine synergy with `Adapt`, `Regenerate`, and `GY` (Fortify) — redirecting damage onto a `Shelter` unit deals real Health damage, triggering survive-damage payoffs! Protects fragile `BG` (Synthesis) and `GP` (Assimilate) engine units. Zero overlap with Yellow's `Shield` (Yellow prevents damage; Green *absorbs* it into flesh and adapts).
- **Rules & Engine Complexity:** **Medium.** Maps natively onto `LiveEventCoordinator`'s `ReplacementAbility<DealDamageAttempt>` with an optional `PendingDecision` (already architected in `UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`!). Once-per-turn cap keeps prompt frequency low.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Two `Shelter` units redirecting the same damage back and forth infinitely, or excessive prompt fatigue on every 1-damage ping.
  - *Guardrail:* `LiveEventCoordinator`'s lineage-tracking already prevents an ability from replacing the same damage lineage twice; additionally, enforce "cannot redirect damage that was already redirected" and keep the once-per-turn cap.

### G2. `Molt N`
- **Form:** Parameterized Activated Keyword (`Molt N`)
- **Exact Rules Template:**
  > `Molt N` *(`{1}`: Deal 1 damage to this unit. If it survives, give it `+N{A}/+N{H}`. Activate only once each turn.)*
- **Flavor Rationale:** Grounded in Strain's urban biological adaptation — intentionally shedding damaged or rigid tissue under controlled stress to force rapid structural growth.
- **Illustrative Example Cards:**
  1. **Shedding Stalker** — Unit (`Mutant/Tracker`) · Cost `{2}` · `{G}` · `2{A}/3{H}`  
     `Molt 1.`
  2. **Clinic Survivor** — Unit (`Mutant/Survivor`) · Cost `{3}` · `{G}{G}` · `2{A}/4{H}`  
     `Molt 1. Reach.`  
     `{G}{G}{G}{G} - Whenever this unit survives damage, heal 1{H} from you.`
  3. **Apex Shedder** — Unit (`Mutant/Predator`) · Cost `{4}` · `{G}{G}` · `3{A}/5{H}`  
     `Molt 2. Trample.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Directly solves Green's 3-enabler famine** for all 8 survive-damage payoffs (`Adapt`, `EvolutionaryIncubator`, `ArmoredSurvivor`, `BastionEvolution`). Creates natural combos with `Regenerate`, `GY` (Fortify), and `GR` (Bloodrush) while giving Green a clean Essence sink in top-deck wars.
- **Rules & Engine Complexity:** **Low.** Standard slow activated ability with a per-turn activation counter; routes 1 damage through `DealDamageAttempt` → `DamageDealt` fact (cleanly satisfying "actual Health damage" rules).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Unchecked `Molt 2` snowballs a 4-drop into an unbeatable monster if left unanswered for 2 turns.
  - *Guardrail:* Keep `Molt` slow-speed (cannot be activated on the opponent's turn to dodge burn unless printed explicitly), start `Molt` units with modest base Attack, and reserve `Molt 2` for E=4+ units (costing `{2}` if needed on top-end).

### G3. `Track`
- **Form:** Keyword Action (`Track target enemy unit or Asset.`)
- **Exact Rules Template:**
  > `Track target enemy unit or Asset.` *(Mark it as Tracked. Whenever an allied unit deals combat damage to its controller, you may destroy a Tracked Asset they control or deal 2 damage to a Tracked unit they control, then remove Tracked from it.)*
- **Flavor Rationale:** Embodies Strain's canonical *Trackers* (Sable Korr, Tomas Reed) — scouting enemy safehouses, supply caches, and high-value targets through urban corridors so a strike team can collapse them on contact.
- **Illustrative Example Cards:**
  1. **Weir Scout** — Unit (`Human/Tracker`) · Cost `{2}` · `{G}` · `2{A}/2{H}`  
     `When this unit enters play, Track target enemy unit or Asset.`
  2. **Scent of Rust** — Fast Action · Cost `{1}` · `{G}`  
     `Track target enemy unit or Asset. Give target allied unit +1{A}/+1{H} until end of turn.`
  3. **Territorial Ambush** — Action · Cost `{3}` · `{G}{G}`  
     `Track target enemy unit or Asset. Target allied unit gains Trample until end of turn.`
- **Cross-Faction & Hybrid Synergy Hooks:** Solves Green's **0-Asset-interaction** gap in a uniquely Green, combat-earned way (you must connect in combat to dismantle an enemy Asset!). Rewards `Trample`, `GR` (Bloodrush), `BG` (Synthesis + `Evasive`), and `GY` (Fortify) ground pressure.
- **Rules & Engine Complexity:** **Medium.** Adds a `tracked` boolean marker on permanents (visible in card snapshot) + a combat-damage-to-player trigger (`TypedObserver<DamageDealt>`) with target choice if multiple permanents are Tracked.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Against an empty board, `Track` destroys an Asset on Turn 2 for 1 Essence; conversely, against a stalemate board, `Track` feels slow.
  - *Guardrail:* Require actual combat damage to the opposing player (blocked units without `Trample` don't trigger it), and consume the `Tracked` mark upon firing so one mark yields one payoff.

### G4. `Mend N`
- **Form:** Parameterized Keyword Action (`Mend N` on Actions/Units)
- **Exact Rules Template:**
  > `Mend target allied unit N.` *(Heal `N{H}` from it. For each point of healing beyond its maximum Health, give it `+0{A}/+1{H}`.)*
- **Flavor Rationale:** Reflects Strain's underground triage and mutual-aid clinics (*Shelterkeepers* and surgical *Graftkeepers*) — tissue repair that doesn't merely restore baseline anatomy, it reinforces scar tissue beyond original limits.
- **Illustrative Example Cards:**
  1. **Nest Triage** — Fast Action · Cost `{1}` · `{G}`  
     `Mend target allied unit 2.`  
     `{G}{G}{G} - Mend it 4 instead.`
  2. **Field Stitcher** — Unit (`Human/Medic`) · Cost `{3}` · `{G}{G}` · `2{A}/3{H}`  
     `When this unit enters play, Mend another target allied unit 2.`
  3. **Bio-Patch Cache** — Asset · Cost `{2}` · `{G}`  
     `{1}, {Use}: Mend target allied unit 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** Solves Green's **Fast Action shortage** (makes healing a universally playable Fast combat trick that is never dead on an undamaged unit!). Directly fuels `Adapt`, `Molt`, `Diverge`, `GY` (Fortify), and `GP` (Assimilate).
- **Rules & Engine Complexity:** **Low.** Single arithmetic step inside heal resolution (`excess = max(0, amount - markedDamage); apply permanent +0{A}/+excess{H}`). Zero new event types or prompts.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Repeatable `Mend` Assets create massive 1/12 walls that stall Draft games indefinitely.
  - *Guardrail:* Cap repeatable `Mend` at `Mend 1` with an Essence activation cost, and keep Attack unchanged (`+0{A}/+1{H}`) so `Mend` builds durability without accelerating clocks on its own.

### G5. `Diverge`
- **Form:** Ability Word (`Diverge — If you control a unit whose current Attack or Health exceeds its printed value, [effect].`)
- **Exact Rules Template:**
  > `Diverge — If you control a unit whose current Attack or Health exceeds its printed value, [effect].`
- **Flavor Rationale:** Grounded in Strain's core biological reality and *Ascendants* philosophy — once a community member crosses the threshold of physical alteration, collective capabilities unlock.
- **Illustrative Example Cards:**
  1. **Altered Lookout** — Unit (`Mutant/Scout`) · Cost `{2}` · `{G}` · `2{A}/2{H}`  
     `Diverge — This unit has Reach and +1{A}/+1{H}.`
  2. **Adaptive Instinct** — Fast Action · Cost `{2}` · `{G}{G}`  
     `Target allied unit deals damage equal to its Attack to target enemy unit.`  
     `Diverge — Heal 2{H} from that allied unit.`
  3. **Strain Coordinator** — Unit (`Human/Organizer`) · Cost `{3}` · `{G}{G}` · `2{A}/4{H}`  
     `Diverge — At the end of your turn, draw a card.`
- **Cross-Faction & Hybrid Synergy Hooks:** Unifies **every** Green and Green-hybrid growth axis (`Adapt`, `Harvest`, `Molt`, `Mend`, `BG` Synthesis, `GP` Assimilate, `GR` Bloodrush, `GY` Fortify) into one cohesive payoff check — and directly builds on `Evolutionary Crucible`'s already-approved printed-vs-current stat comparison!
- **Rules & Engine Complexity:** **Low.** Pure read-only predicate on `RulesView` (check any allied unit where `currentAttack > printedAttack || currentHealth > printedHealth`). Zero new state.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Temporary combat buffs (`+1{A}/+1{H} until end of turn`) turning on continuous `Diverge` buffs unexpectedly mid-combat.
  - *Guardrail:* Explicitly follow `Evolutionary Crucible`'s approved ruling (`design_ideas.md` §Approved clarifications: current stats include temporary bonuses) so rules are 100% consistent; avoid printing `Diverge` units that buff *themselves* and create self-referential loops (compare `other allied unit` when granting a continuous stat bonus to self, or use ETB/triggered `Diverge`).

### Primordial Strain (Green) Side-by-Side Comparison

| Candidate | Form | Design Space | Draft Appeal | Constructed Appeal | Board Complexity | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **G1. `Shelter N`** | Param. Replacement Keyword | High | High | Very High | Medium | Very High | Medium |
| **G2. `Molt N`** | Param. Activated Keyword | High | Very High | High | Low–Medium | High | Low |
| **G3. `Track`** | Keyword Action | Medium–High | High | Medium–High | Medium | High | Medium |
| **G4. `Mend N`** | Param. Keyword Action | High | Very High | Medium–High | Very Low | High | Low |
| **G5. `Diverge`** | Ability Word | Very High | High | High | Low | Medium–High | Low |

**Recommended Top 2 Picks (Primordial Strain):**
1. **`Shelter N` (G1):** Iconic mechanical + lore win — brings *Weir Nests* / *Shelterkeepers* to life, differentiates Green defense from Yellow Shields, and supercharges `Adapt`/`Regenerate`/`Fortify` via `LiveEventCoordinator`.
2. **`Molt N` (G2):** Clean, Low-complexity fix for Green's 3-enabler survive-damage famine with rich combat math and Essence-sink value in Draft and Constructed. *(Runner-up: `Mend N` G4 for Fast combat tricks.)*

---

## 4. Hollow Covenant (Purple — `{P}`)

**Faction Gaps:** Zero opponent discard-pile hate; zero opponent hand disruption; zero Asset interaction; only 2 mono-Purple `Debt` payoffs for 10 enablers; thematic split between contemporary ledger/mortuary horror (*Witnesses*, *Keepers of Accounts*, *Ninth Ledger House*) and off-tone Gothic vampires/demons.

---

### P1. `Underwrite N`
- **Form:** Parameterized Play Keyword (`Underwrite N`)
- **Exact Rules Template:**
  > `Underwrite N` *(When you play this card, you may pay `{N}` less Essence. If you do, incur `Debt N` when it resolves. You must still meet its Knowledge requirements.)*
- **Flavor Rationale:** Pure Hollow Covenant institutional identity (*Keepers of Accounts*, *Patron Houses*, *Ninth Ledger House*) — financing urgent operations on binding ledger credit where default means total forfeiture.
- **Illustrative Example Cards:**
  1. **Ledger Enforcer** — Unit (`Human/Collector`) · Cost `{4}` · `{P}{P}` · `4{A}/4{H}`  
     `Underwrite 2. Drain.`
  2. **Accelerated Settlement** — Fast Action · Cost `{4}` · `{P}{P}`  
     `Underwrite 2.`  
     `Destroy target enemy unit. You lose 2{H}.`
  3. **Threshold Auditor** — Unit (`Human/Accountant`) · Cost `{3}` · `{P}{P}` · `2{A}/3{H}`  
     `Underwrite 1.`  
     `Whenever you repay Debt, draw a card and lose 1{H}.`
- **Cross-Faction & Hybrid Synergy Hooks:** Solves Purple's **Debt enabler/payoff balance** by making Debt *optional* (never a dead topdeck when short on Essence!) while fueling `PactKeeper` and `InfernalAccountant`. Naturally triggers `base.SingularityProtocol` (`BP`), supports `PY` (Memorial) tempo control, and fits Ash–Covenant emergency finance lore (`PR`).
- **Rules & Engine Complexity:** **Medium.** Adds an optional alternate-payment branch at play acceptance (toggle `useUnderwrite` → reduce Essence cost by `N`, queue `Debt N` on resolution per approved Debt timing). Cancelled/invalidated plays incur no Debt.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Underwriting a 4-drop on Turn 2 (`Underwrite 2`) creates explosive non-games similar to `RecklessMercenary`.
  - *Guardrail:* Cap `Underwrite N` at `N <= 2` on early/midgame cards, keep Knowledge requirements at `{P}{P}`+ so Turn-1/2 abuses are gated, and follow `OMEN_Rules_Reference.md` §12.2 Debt pricing baselines.

### P2. `Lien N`
- **Form:** Parameterized Keyword Action (`Lien target enemy unit or Asset N.`)
- **Exact Rules Template:**
  > `Lien target enemy unit or Asset N.` *(Put a Lien `{N}` marker on it. At the start of its controller's turn, after Debt repayment, they must pay `{N}` or sacrifice it.)*
- **Flavor Rationale:** Grounded in Covenant's forensic contract law (*Keepers of Accounts*, Mother Selene Voss) — asserting a binding claim against an adversary's infrastructure or personnel until upkeep forces default.
- **Illustrative Example Cards:**
  1. **Claim of Forfeiture** — Action · Cost `{2}` · `{P}{P}`  
     `Lien target enemy unit or Asset 2.`
  2. **Ninth Ledger Bailiff** — Unit (`Human/Bailiff`) · Cost `{3}` · `{P}{P}` · `2{A}/3{H}`  
     `Deadly.`  
     `When this unit enters play, Lien target enemy Asset 2.`
  3. **Compounding Default** — Action · Cost `{3}` · `{P}{P}{P}`  
     `Lien target enemy unit or Asset 2. If it already has a Lien, destroy it instead.`
- **Cross-Faction & Hybrid Synergy Hooks:** Solves Purple's **0-Asset-interaction** gap in a 100% on-pie Covenant way (forcing the opponent to either sacrifice their Asset or bleed Essence every turn!). Triggers death/sacrifice synergies (`Witness`, `PY` Memorial, `GP` Assimilate) and taxes Blue/Yellow late-game setups.
- **Rules & Engine Complexity:** **Medium.** Stores `lienAmount` on the permanent (non-stacking or highest-value-wins — specify max-value replacement to avoid runaway upkeep!), evaluated at start-of-turn after Essence refresh & Debt repayment via a `PendingDecision` (pay `{N}` vs. sacrifice).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Stacking multiple Liens on Turn 2–3 locks the opponent out of playing the game.
  - *Guardrail:* Liens on the same permanent do not additively stack (keep the highest `N`), reserve `Lien 3` for E=4+ cards, and schedule Lien checks *after* Debt repayment so it never causes unfair turn-start Debt deaths.

### P3. `Witness`
- **Form:** Ability Word (`Witness — If a unit died this turn, [effect].`)
- **Exact Rules Template:**
  > `Witness — If a unit died this turn, [effect].`
- **Flavor Rationale:** Directly honors Covenant's canonical *Witnesses* and *Reform Witnesses* (Nera Quill, *Unclaimed Vigil*) — those who stand present at every loss and record its true cost.
- **Illustrative Example Cards:**
  1. **Vigil Attendant** — Unit (`Human/Witness`) · Cost `{2}` · `{P}` · `2{A}/2{H}`  
     `Witness — When this unit enters play, draw a card and lose 1{H}.`
  2. **Unclaimed Record** — Fast Action · Cost `{2}` · `{P}{P}`  
     `Target enemy unit gets -2{A}/-2{H} until end of turn.`  
     `Witness — Destroy it instead if its Health is 3 or less.`
  3. **Threshold Physician** — Unit (`Human/Physician`) · Cost `{3}` · `{P}{P}` · `2{A}/4{H}`  
     `Witness — At the end of your turn, heal 2{H} from you and Forecast 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** Unifies combat trading, removal, and sacrifice across `P`, `BP` (Forbidden Knowledge), `GP` (Assimilate), `PY` (Memorial), and `PR` — without creating uncapped infinite sacrifice loops (like `EconomyofSouls`)!
- **Rules & Engine Complexity:** **Low.** Single boolean `unitDiedThisTurn` updated by `TypedObserver<CardMoved>` (`Play → Discard` via death/sacrifice; `Purge` is not death). Zero new UI or prompts.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Too easy to trigger with free 1-drop sacrifices, making `Witness` cards over-rate in Constructed.
  - *Guardrail:* Price base modes slightly below rate and make `Witness` the fair-to-strong payoff (e.g., conditional cantrip or upgraded removal, not unconditional 2-for-1s at E=1).

### P4. `Inter N`
- **Form:** Parameterized Keyword Action (`Inter N.`)
- **Exact Rules Template:**
  > `Inter N.` *(Purge up to N cards from any discard pile(s). Heal `1{H}` from you for each card purged this way.)*
- **Flavor Rationale:** Reflects Covenant's solemn mortuary stewardship (*Unclaimed Vigil*, *Physicians of the Threshold*) — properly sealing remains off the ledger so neither rival factions nor necromantic anomalies can exploit them.
- **Illustrative Example Cards:**
  1. **Mortuary Archivist** — Unit (`Human/Mortician`) · Cost `{2}` · `{P}` · `2{A}/2{H}`  
     `When this unit enters play, Inter 2.`
  2. **Final Accounting** — Fast Action · Cost `{1}` · `{P}`  
     `Inter 3. Draw a card.`
  3. **Ledger Vault** — Asset · Cost `{3}` · `{P}{P}`  
     `{1}, {Use}: Inter 2. If a unit card was purged this way, Forecast 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Directly closes the 0-opponent-discard-pile-hate gap** in OMEN! Never a dead sideboard card in Draft (can purge own discard pile to stabilize Health and offset Purple life-payment costs). Creates awesome mirror-match counterplay against Covenant recursion and `GP` (Assimilate) / `R` (`Salvage`).
- **Rules & Engine Complexity:** **Low.** Uses existing discard-pile multi-target selection (extended to allow selecting from either player's discard pile) → `MoveCardAttempt` to Purged + player heal.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Cheap repeatable `Inter` completely shuts down `GP` (Assimilate) and Purple recursion archetypes.
  - *Guardrail:* Keep repeatable `Inter` at `N=1–2` with an Essence cost, and make most `Inter` effects one-shot ETB/Action plays so recursion decks can play around them.

### P5. `Toll N`
- **Form:** Parameterized Keyword Action (`Toll N.`)
- **Exact Rules Template:**
  > `Toll N.` *(The enemy player discards a card unless they lose `N{H}`.)*
- **Flavor Rationale:** Embodies Covenant's *Threshold* philosophy (Dr. Corin Hale) — every boundary crossed demands payment, whether in material preparation or bodily vitality.
- **Illustrative Example Cards:**
  1. **Threshold Collector** — Unit (`Human/Collector`) · Cost `{2}` · `{P}{P}` · `2{A}/2{H}`  
     `When this unit enters play, Toll 2.`
  2. **Unpaid Passage** — Action · Cost `{3}` · `{P}{P}`  
     `Toll 3. Draw a card.`
  3. **Bitter Settlement** — Asset · Cost `{4}` · `{P}{P}{P}`  
     `The first time each turn an enemy unit dies, Toll 2.`
- **Cross-Faction & Hybrid Synergy Hooks:** Addresses **0 opponent hand disruption** while avoiding the frustration of Turn-1 targeted hand-stripping. Synergizes strongly with `PR` / Red burn pressure (lowers opponent life so they *must* discard!) and `BP` (Forbidden Knowledge) / `PY` (Memorial) attrition.
- **Rules & Engine Complexity:** **Low–Medium.** Single `PendingDecision` for the enemy player (choose Discard a card vs. Lose `N{H}`; if hand is empty, automatically lose `N{H}`).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Opponent always chooses the less painful option ("punisher" trap), making `Toll` feel weak when life is high, OR oppressive when stacked on empty hands.
  - *Guardrail:* Attach `Toll N` to already-useful bodies/cantrips (so the base card has a solid floor) and scale `N=2–3` so paying Health genuinely accelerates lethal clocks.

### Hollow Covenant (Purple) Side-by-Side Comparison

| Candidate | Form | Design Space | Draft Appeal | Constructed Appeal | Board Complexity | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **P1. `Underwrite N`** | Param. Play Keyword | Very High | High | Very High | Low | Very High (OMEN-native) | Medium |
| **P2. `Lien N`** | Param. Keyword Action | High | High | High | Medium | High | Medium |
| **P3. `Witness`** | Ability Word | Very High | Very High | High | Low | Medium–High | Low |
| **P4. `Inter N`** | Param. Keyword Action | Medium | High | High | Very Low | Medium–High | Low |
| **P5. `Toll N`** | Param. Keyword Action | Medium | Medium–High | Medium–High | Low | Medium | Low–Medium |

**Recommended Top 2 Picks (Hollow Covenant):**
1. **`Underwrite N` (P1):** Uniquely OMEN, turns `Debt` into an interactive, skill-testing decision rather than a draw-order liability, and immediately revitalizes Covenant's ledger identity and Debt payoffs.
2. **`Lien N` (P2):** Solves Purple's 0-Asset-interaction gap with unmistakable Covenant flavor (*Keepers of Accounts*), rich opponent decision-making, and sacrifice synergy. *(Runner-up: `Witness` P3 for Low-complexity set glue.)*

---

## 5. Ash Front (Red — `{R}`)

**Faction Gaps:** Severe mono-Red Unit famine (only **7** mono-Red Units, **0** costing E≥4!); only 1 mono-Red Fast burn spell; 0 Asset interaction; Shield vs. burn polarity against Aegis; standing-army/superweapon flavor drift away from *Cinder Row* improvised insurgency. *(Strict invariant: **ZERO Red `Trample`**.)*

---

### R1. `Shrapnel N`
- **Form:** Parameterized Combat Keyword (`Shrapnel N`)
- **Exact Rules Template:**
  > `Shrapnel N` *(Whenever this unit becomes blocked, it deals N damage to the opposing player.)*
- **Flavor Rationale:** Grounded in Ash Front's *Improvised Demolitions* and *Strike Cells* (Jax Orin) — jury-rigged breaching charges and scrap munitions that punish defenders who step into the blast radius to block an advance.
- **Illustrative Example Cards:**
  1. **Cinder Row Breacher** — Unit (`Human/Saboteur`) · Cost `{4}` · `{R}{R}` · `4{A}/3{H}`  
     `Blitz. Shrapnel 2.`
  2. **Scrap-Rigged Enforcer** — Unit (`Human/Insurgent`) · Cost `{5}` · `{R}{R}{R}` · `5{A}/5{H}`  
     `Shrapnel 3.`  
     `When this unit enters play, deal 2 damage to target enemy unit.`
  3. **Nail-Charge Runner** — Unit (`Human/Skirmisher`) · Cost `{2}` · `{R}` · `2{A}/2{H}`  
     `Shrapnel 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Directly solves mono-Red's E=4–5 Unit famine** without violating the **No-Red-Trample** invariant! Gives Red fair, skill-testing counterplay against Aegis's replenishing Shield blockers and Purple `Bat`/`Zombie` chump-blockers. Combos seamlessly with `GR` (Bloodrush), `RY` (Formation), and `BR` (Overclock).
- **Rules & Engine Complexity:** **Low.** Single `TypedObserver` on blocker-assignment completion (`UnitBlocked` fact) → `DealDamageAttempt(source, opposingPlayer, N)`. Note: triggers once per combat when the unit becomes blocked (even if multi-blocked).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* High `Shrapnel` values on cheap `Blitz` units create uninteractive burn races where blocking barely helps.
  - *Guardrail:* Keep `Shrapnel 1` on E=1–3 units, `Shrapnel 2` on E=4 units, and `Shrapnel 3` strictly on E=5+ finishers; never stack `Shrapnel` with unblockable/evasion.

### R2. `Sabotage`
- **Form:** Keyword Action (`Sabotage.`)
- **Exact Rules Template:**
  > `Sabotage.` *(Choose one: Destroy target enemy Asset; or remove up to `2{S}` of current Shield from target enemy unit.)*
- **Flavor Rationale:** Pure Ash Front *Cinder Row* guerrilla tactics (Rhea Calder) — tearing down Directorate relay boxes, power conduits, and riot barriers with improvised tools.
- **Illustrative Example Cards:**
  1. **Wirecutter Raid** — Fast Action · Cost `{2}` · `{R}`  
     `Sabotage. Deal 1 damage to any enemy.`
  2. **Demolition Sapper** — Unit (`Human/Saboteur`) · Cost `{3}` · `{R}{R}` · `3{A}/2{H}`  
     `When this unit enters play, Sabotage.`
  3. **Blackout Charge** — Action · Cost `{4}` · `{R}{R}`  
     `Sabotage, then deal 3 damage to target enemy unit.`
- **Cross-Faction & Hybrid Synergy Hooks:** Solves **two** critical gaps at once: Red's **0-Asset-interaction** vacuum AND Aegis **Shield polarity** — while remaining 100% main-deckable in Draft because the Shield-strip mode ensures it's rarely dead! Gives Red much-needed **Fast Actions** and pairs cleanly with `BR` (Overclock), `GR` (Bloodrush), and `RY` (Formation).
- **Rules & Engine Complexity:** **Low.** Modal target selection: destroy enemy Asset (`MoveCardAttempt` Play → Discard) OR decrement `currentShield` by `min(2, currentShield)` (permanent Shield max still replenishes next turn).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Permanently deleting Aegis's max Shield would invalidate Yellow's core mechanic; cheap cantripping `Sabotage` could make 4-cost Assets unplayable.
  - *Guardrail:* Strip **current** `{S}` only (never permanent max `{S}`), and price standalone `Sabotage` + bonus at E=2–3 so Assets still demand real investment to answer.

### R3. `Salvage N`
- **Form:** Parameterized Play Keyword (`Salvage N`)
- **Exact Rules Template:**
  > `Salvage N` *(When you play this card, you may purge up to N cards from your discard pile. It costs `{1}` less to play for each card purged this way. You must still meet its Knowledge requirements.)*
- **Flavor Rationale:** Directly embodies Ash Front's canonical *Salvage Crews* — repurposing spent casings, wrecked vehicles, and scavenged components from earlier skirmishes to field heavy hardware on a shoestring.
- **Illustrative Example Cards:**
  1. **Salvaged Armoured Rig** — Unit (`Construct/Vehicle`) · Cost `{5}` · `{R}{R}` · `4{A}/4{H}`  
     `Salvage 2. Blitz.`
  2. **Scrapyard Foundry** — Unit (`Human/Salvager`) · Cost `{4}` · `{R}{R}` · `3{A}/4{H}`  
     `Salvage 2.`  
     `When this unit enters play, deal 2 damage to target enemy unit.`
  3. **Jury-Rigged Detonation** — Fast Action · Cost `{4}` · `{R}{R}`  
     `Salvage 2.`  
     `Deal 4 damage to any enemy.`
- **Cross-Faction & Hybrid Synergy Hooks:** Gives mono-Red viable **E=4–6 top-end Units** that curve naturally after early burn spells and trades! Directly triggers `base.SingularityProtocol` (`BR`), creates rich tension with `GR`/`PR` discard piles, and rewards `Relay` spell-chaining. Distinct from `GP` (`Assimilate` activates to buff) and `B` (`Insight` checks persistent Knowledge).
- **Rules & Engine Complexity:** **Medium.** Optional additional cost during play acceptance (select `0..N` cards in own discard pile → `MoveCardAttempt` to Purged, reduce Essence cost by count).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Uncapped delve-style discounts break Constructed formats (e.g., Turn-2 5-drops).
  - *Guardrail:* Always use **bounded `Salvage N`** (`N=1–2`, max `3` on E=6+) so cards can never drop to `{0}` for free, and keep `{R}{R}`+ Knowledge gates on heavy threats.

### R4. `Relay`
- **Form:** Ability Word (`Relay — If you have played another card this turn, [effect].`)
- **Exact Rules Template:**
  > `Relay — If you have played another card this turn, [effect].`
- **Flavor Rationale:** Named for Ash Front's canonical *Relay Network* (Mina Sol) — decentralized street couriers and signal chains that turn isolated sparks into coordinated surges.
- **Illustrative Example Cards:**
  1. **Signal Courier** — Unit (`Human/Courier`) · Cost `{2}` · `{R}` · `2{A}/2{H}`  
     `Relay — When this unit enters play, it gains Blitz and +1{A}/+0{H} until end of turn.`
  2. **Street Spark** — Fast Action · Cost `{1}` · `{R}`  
     `Deal 1 damage to any enemy.`  
     `Relay — Deal 2 damage instead.`
  3. **Assembly Agitator** — Unit (`Human/Organizer`) · Cost `{3}` · `{R}{R}` · `3{A}/3{H}`  
     `Relay — When this unit enters play, deal 2 damage to the opposing player.`
- **Cross-Faction & Hybrid Synergy Hooks:** Rewards Ash's signature low-curve velocity and **Fast Actions**, naturally bridges `BR` (Overclock), `GR` (Bloodrush), and `RY` (Formation), and encourages thoughtful sequencing without uncapped storm loops.
- **Rules & Engine Complexity:** **Low.** Reads a per-turn `cardsPlayedThisTurn` integer on `Player` state (already incremented on card play; `> 0` before the current card resolves). Zero new prompts or zones.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* `base.Prick` (E=0 Colorless Fast Action) enables Turn-1 `Relay` for free.
  - *Guardrail:* Reinforces `CARD_POOL_ANALYSIS.md`'s P1 proposal to nerf/rework `base.Prick`; additionally, keep `Relay` bonuses bounded (`+1` damage, temporary `Blitz`, or `+1{A}/+0{H}`).

### R5. `Flashpoint`
- **Form:** Ability Word (`Flashpoint — If the opposing player took damage this turn, [effect].`)
- **Exact Rules Template:**
  > `Flashpoint — If the opposing player took damage this turn, [effect].`
- **Flavor Rationale:** Reflects Ash Front's *Blackout Assembly* and *Liberationist* doctrine — once the perimeter cracks and pressure lands, street cells escalate immediately before authorities can regroup.
- **Illustrative Example Cards:**
  1. **Cinder Row Bruiser** — Unit (`Human/Brawler`) · Cost `{4}` · `{R}{R}` · `4{A}/4{H}`  
     `Flashpoint — When this unit enters play, it gains Blitz and FirstStrike until end of turn.`
  2. **Escalation Volley** — Fast Action · Cost `{2}` · `{R}{R}`  
     `Deal 2 damage to any enemy.`  
     `Flashpoint — Deal 3 damage instead and draw a card.`
  3. **Barricade Arsonist** — Unit (`Human/Insurgent`) · Cost `{3}` · `{R}` · `3{A}/2{H}`  
     `Flashpoint — When this unit enters play, destroy target enemy Asset with cost {3} or less.`
- **Cross-Faction & Hybrid Synergy Hooks:** Bridges Red's **burn spells** and **Unit combat** into one unified archetype! Rewards `Shrapnel`, `Blitz`, `GR` (Bloodrush), `BR` (Overclock), and `RY` (Formation). Note: requires actual Health damage to the opposing player (`DamageDealt` fact).
- **Rules & Engine Complexity:** **Low.** Single boolean `tookDamageThisTurn` on `Player` state updated by `TypedObserver<DamageDealt>`. Zero new prompts.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Snowball ("win-more") pattern where an ahead aggro player triggers `Flashpoint` effortlessly while a behind player cannot; also abusable by 0-cost `base.Prick`.
  - *Guardrail:* Ensure `Flashpoint` cards have playable baseline stats/effects when behind (e.g., 4/4 for `{4}`), and pair with the `base.Prick` rework so enabling `Flashpoint` requires real combat or Essence investment.

### Ash Front (Red) Side-by-Side Comparison

| Candidate | Form | Design Space | Draft Appeal | Constructed Appeal | Board Complexity | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **R1. `Shrapnel N`** | Param. Combat Keyword | High | Very High | Very High | Very Low | High (No-Trample fit) | Low |
| **R2. `Sabotage`** | Keyword Action | Medium–High | High | Very High | Very Low | High | Low |
| **R3. `Salvage N`** | Param. Play Keyword | High | High | Very High | Low | High | Medium |
| **R4. `Relay`** | Ability Word | High | High | High | Low | Medium–High | Low |
| **R5. `Flashpoint`** | Ability Word | High | High | High | Low | Medium | Low |

**Recommended Top 2 Picks (Ash Front):**
1. **`Shrapnel N` (R1):** Solves mono-Red's E=4–5 Unit famine and Aegis Shield-wall stalemate with **Low** engine complexity while 100% honoring the **No-Red-Trample** invariant.
2. **`Sabotage` (R2):** Draft-playable modal Asset destruction + Shield-stripper that solves two top balance gaps at once and fits Ash Front's *Cinder Row* insurgency identity. *(Runner-up: `Salvage N` R3 for mid/late-game Red Unit scaling.)*

---

## 6. Aegis Directorate (Yellow — `{Y}`)

**Faction Gaps:** Zero Asset interaction; `Retaliate` (1 main) and `Suppress` (3 main) are thin; zero main-deckable `Reach` units; Shield stat-walls can feel passive and polarizing against Red burn; Aegis must read as a **civic security and containment organization** (*Bastion Nine*, *Civic Protection Bureaus*, *Containment Command*, *Systems Directorate*, *Internal Assurance*) — **NOT** a regime. *(Strict invariants: **ZERO Yellow `Vigilance`**, **ZERO Yellow `Cancel`**.)*

---

### Y1. `Overwatch N`
- **Form:** Parameterized Triggered Keyword (`Overwatch N`)
- **Exact Rules Template:**
  > `Overwatch N` *(Whenever an enemy unit attacks, if this unit is ready, you may deplete this unit to deal N damage to that attacking unit.)*
- **Flavor Rationale:** Pure Aegis *Containment Command* and *Bastion Nine* perimeter watch (Lieutenant Oren Vale) — disciplined security personnel holding fire lanes to intercept hostile advances before they reach civic zones.
- **Illustrative Example Cards:**
  1. **Perimeter Marksman** — Unit (`Human/Officer`) · Cost `{2}` · `{Y}` · `1{A}/3{H}/1{S}`  
     `Overwatch 1.`
  2. **Gatehouse Warden** — Unit (`Human/Warden`) · Cost `{4}` · `{Y}{Y}` · `2{A}/4{H}/2{S}`  
     `Overwatch 2.`  
     `Command 2 — This unit deals +1 damage with Overwatch.`
  3. **Watchtower Sentinel** — Unit (`Construct/Turret`) · Cost `{3}` · `{Y}{Y}` · `1{A}/4{H}/1{S}`  
     `Defender. Overwatch 2.`
- **Cross-Faction & Hybrid Synergy Hooks:** **Extraordinary internal Yellow synergy** — depleting to fire `Overwatch` creates thrilling tension with `Command` (do you keep readiness for `Command 3` or snipe the attacker?) and directly pays off `Mobilize` (readying a unit after `Overwatch` lets it block or fire again!). Answers early `Evasive` and `Blitz` threats without breaking the **No-Yellow-Vigilance** or **No-Yellow-Cancel** invariants. Strong in `RY` (Formation), `BY` (Protocol), and `PY` (Memorial).
- **Rules & Engine Complexity:** **Medium.** Triggered on attack declaration (`UnitAttacked` fact) with an optional `PendingDecision` (deplete self → `DealDamageAttempt` to attacker). Must resolve before blocker declaration so killed attackers are removed cleanly from combat.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Multiple `Overwatch` units completely lock out small aggro creatures from ever attacking.
  - *Guardrail:* Depleting is a real cost (the unit can no longer block other attackers or count toward `Command`!), keep `Overwatch` at `1` on E=2–3 units and `2` on E=4+ units, and limit board-wide `Overwatch` density in Draft.

### Y2. `Lockdown N`
- **Form:** Parameterized Keyword Action (`Lockdown target enemy Asset N.`)
- **Exact Rules Template:**
  > `Lockdown target enemy Asset N.` *(Put N lockdown counters on it. While an Asset has a lockdown counter on it, its abilities are disabled and it cannot transform. At the start of its controller's turn, remove a lockdown counter from it.)*
- **Flavor Rationale:** Directly mirrors Aegis's *Containment Command* and *Seventh Gate Closure* — sealing anomalous sites and dangerous apparatus under quarantine protocols rather than recklessly blowing them up.
- **Illustrative Example Cards:**
  1. **Containment Seal** — Fast Action · Cost `{2}` · `{Y}`  
     `Lockdown target enemy Asset 2.`  
     `{Y}{Y}{Y} - Lockdown it 4 instead.`
  2. **Assurance Inspector** — Unit (`Human/Inspector`) · Cost `{3}` · `{Y}{Y}` · `2{A}/3{H}/1{S}`  
     `When this unit enters play, Lockdown target enemy Asset 2 or Suppress target enemy unit.`
  3. **Quarantine Directive** — Action · Cost `{4}` · `{Y}{Y}`  
     `Lockdown each enemy Asset 2. Mobilize 2.`
- **Cross-Faction & Hybrid Synergy Hooks:** Solves Yellow's **0-Asset-interaction** gap cleanly while mirroring `Suppress` (countdown containment counters!). Zero `Cancel` violation (acts only on resolved Assets in play). Pairs with `BY` (Protocol) and `PY` (Memorial) control, and the modal `Lockdown or Suppress` template guarantees Draft playability even when opponents play zero Assets.
- **Rules & Engine Complexity:** **Medium.** Adds `lockdownCounters` on Asset permanents, decremented at start-of-turn (after Debt/draw, alongside `Suppress` counter ticks), and gates Asset activated/triggered/static abilities + Transform checks in `RulesView`.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Pure Asset-only cards can be dead in Draft; infinite Lockdown loops could permanently brick build-around Assets.
  - *Guardrail:* Pair `Lockdown` with `Suppress` or `Mobilize` on Draft-focused cards, and avoid cheap repeatable `{Use}: Lockdown` Assets.

### Y3. `Reallocate N`
- **Form:** Parameterized Keyword Action (`Reallocate N.`)
- **Exact Rules Template:**
  > `Reallocate N.` *(Move up to `N{S}` of current Shield from target allied unit to another target allied unit until end of turn.)*
- **Flavor Rationale:** Reflects Aegis's *Systems Directorate* and *Defense Network* — dynamically routing barrier capacity across a civic squad to reinforce whichever unit is absorbing the brunt of an assault.
- **Illustrative Example Cards:**
  1. **Grid Load-Balancer** — Unit (`Human/Engineer`) · Cost `{2}` · `{Y}` · `1{A}/2{H}/2{S}`  
     `{1}, {Use}: Reallocate 2.` *(Fast)*
  2. **Emergency Shunt** — Fast Action · Cost `{1}` · `{Y}`  
     `Reallocate 3. Draw a card.`
  3. **Tactical Shield Captain** — Unit (`Human/Officer`) · Cost `{4}` · `{Y}{Y}` · `3{A}/4{H}/2{S}`  
     `When this unit enters play, Reallocate 2 and Mobilize 1.`
- **Cross-Faction & Hybrid Synergy Hooks:** Transforms Aegis `Shield` from a **passive stat wall** into an active, skill-testing combat puzzle (and creates counterplay — stripping Shield from Unit A opens Unit A up to Red burn!). Deep synergy with `GY` (Fortify), `BY` (Protocol), `RY` (Formation), and `base.ProtectiveField`.
- **Rules & Engine Complexity:** **Low–Medium.** Uses two existing engine primitives: decrement `currentShield` on source unit (permanent max Shield unchanged, replenishes next turn) and grant temporary `+{X}{S} until end of turn` on destination unit. Two-target selector (source with `currentShield > 0`, distinct allied destination).
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Free repeatable `Reallocate` lets a single high-Shield `Defender` donate Shields to attackers every turn with zero cost.
  - *Guardrail:* Require `{1}, {Use}` on repeatable `Reallocate` units, keep transferred Shield strictly temporary (`until end of turn`), and require two *distinct* allied units.

### Y4. `Cordon N`
- **Form:** Parameterized Static Keyword (`Cordon N`)
- **Exact Rules Template:**
  > `Cordon N` *(Enemy Actions and activated abilities that target you or another allied unit cost `{N}` more to play or activate.)*
- **Flavor Rationale:** Embodies Aegis's *Civic Protection Bureaus* (Director Elian Rusk) — establishing regulated security perimeters that deter targeted strikes against civilians and key personnel without making anyone invulnerable.
- **Illustrative Example Cards:**
  1. **Civic Perimeter Guard** — Unit (`Human/Officer`) · Cost `{3}` · `{Y}{Y}` · `2{A}/3{H}/1{S}`  
     `Cordon 1.`
  2. **Bastion Nine Checkpoint** — Asset · Cost `{3}` · `{Y}{Y}`  
     `Cordon 1.`  
     `{2}, {Use}: Give target allied unit 1{S} until end of turn.`
  3. **High-Security Escort** — Unit (`Human/Warden`) · Cost `{5}` · `{Y}{Y}{Y}` · `3{A}/5{H}/2{S}`  
     `Cordon 2. Retaliate.`
- **Cross-Faction & Hybrid Synergy Hooks:** Protects key allied engines in `BY` (Protocol), `GY` (Fortify), `PY` (Memorial), and `RY` (Formation) while slowing Red face-burn — **100% without `Cancel` or `Vigilance`**! Note that `Cordon` protects *other* allied units and the player, so the opponent can always target the `Cordon` unit itself at normal cost to break the perimeter!
- **Rules & Engine Complexity:** **Medium.** Static cost-modifier hook queried during play/activation validation whenever any chosen target is the controller or another allied unit.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Stacking two `Cordon 2` permanents makes interaction virtually impossible (`+4` tax).
  - *Guardrail:* Keep `Cordon 1` as the standard value (reserve `Cordon 2` for E=5+ units), ensure `Cordon` never protects itself (giving opponents a clear removal target), and cap density in Draft.

### Y5. `Requisition N`
- **Form:** Parameterized Keyword Action (`Requisition N.`)
- **Exact Rules Template:**
  > `Requisition N.` *(Look at the top N cards of your deck. You may reveal a Unit or Asset with cost `{3}` or less from among them and put it into your hand. Put the rest on the bottom of your deck in any order.)*
- **Flavor Rationale:** Grounded in Aegis's *Systems Directorate* and *Internal Assurance* (Inspector Hana Saye) — structured supply chains and rapid deployment of standard-issue personnel and defensive equipment.
- **Illustrative Example Cards:**
  1. **Quartermaster Clerk** — Unit (`Human/Quartermaster`) · Cost `{2}` · `{Y}` · `1{A}/3{H}`  
     `When this unit enters play, Requisition 3.`
  2. **Rapid Supply Drop** — Fast Action · Cost `{2}` · `{Y}{Y}`  
     `Requisition 4. Give target allied unit 1{S} until end of turn.`
  3. **Bastion Logistics Hub** — Asset · Cost `{4}` · `{Y}{Y}`  
     `{2}, {Use}: Requisition 3.`
- **Cross-Faction & Hybrid Synergy Hooks:** Gives Yellow reliable, fair card selection for cheap curve-fillers (solving `Command` consistency in Draft!) without encroaching on Blue's unrestricted draw or `Forecast` deck-stacking. Finds key E=1–3 synergy pieces across `BY`, `GY`, `PY`, and `RY`.
- **Rules & Engine Complexity:** **Low–Medium.** Top-N filtered card choice via `PendingDecision` (already supported for deck-search/Forecast patterns), placing unselected cards on bottom of deck.
- **Primary Balance / Play-Pattern Risks & Guardrails:**
  - *Risk:* Repeatedly tutoring cheap Shielded 2-drops turns Aegis into an endless attrition machine.
  - *Guardrail:* Restrict to `cost {3} or less` (never finds top-end sweepers or finishers like `OptimalPrimo` / `OrbitalStrike`), and price repeatable `Requisition` at `{2}, {Use}` on E=4+ Assets.

### Aegis Directorate (Yellow) Side-by-Side Comparison

| Candidate | Form | Design Space | Draft Appeal | Constructed Appeal | Board Complexity | Uniqueness | Engine Complexity |
|---|---|---|---|---|---|---|---|
| **Y1. `Overwatch N`** | Param. Triggered Keyword | High | Very High | Very High | Medium | Very High | Medium |
| **Y2. `Lockdown N`** | Param. Keyword Action | Medium–High | High (when paired) | Very High | Low–Medium | High | Medium |
| **Y3. `Reallocate N`** | Param. Keyword Action | High | High | High | Medium | Very High (OMEN-native) | Low–Medium |
| **Y4. `Cordon N`** | Param. Static Keyword | Medium | Medium–High | High | Low–Medium | Medium–High | Medium |
| **Y5. `Requisition N`** | Param. Keyword Action | High | Very High | High | Very Low | Medium | Low–Medium |

**Recommended Top 2 Picks (Aegis Directorate):**
1. **`Overwatch N` (Y1):** Standout Aegis tactical identity — creates electric decision-making with `Mobilize` and `Command`, answers `Blitz`/`Evasive`, and strictly honors the **No-Yellow-Vigilance / No-Yellow-Cancel** invariants.
2. **`Lockdown N` (Y2):** Cleanest, most lore-authentic Asset interaction for Aegis (*Containment Command*), pairing naturally with `Suppress` so players learn one unified countdown-containment model. *(Runner-up: `Reallocate N` Y3 for active Shield gameplay.)*

---

## 7. Master Recommendation Summary (Top 10 Picks for User Selection)

If adopting **2 mechanics per faction (10 total)** for OMEN's next expansion wave, the recommended slate below maximizes mechanical uniqueness, closes every major structural gap from `CARD_POOL_ANALYSIS.md`, and brings `Lore/` canon to the tabletop:

| Faction | Pick #1 (Primary) | Pick #2 (Secondary) | Structural Gaps Closed Together |
|---|---|---|---|
| **Parallax (Blue)** | **`Extrapolate`** *(B1)* | **`Displace N`** *(B2)* | Fixes `SingularityProtocol` & `Insight`/discount synergy; adds Blue Asset interaction with zero new zones; smooths heavy E=3.58 curve. |
| **Primordial Strain (Green)** | **`Shelter N`** *(G1)* | **`Molt N`** *(G2)* | Bridges *Weir Nests* lore; fixes 3-enabler survive-damage famine (`Adapt`/`Fortify`); exercises `LiveEventCoordinator` replacement hooks. |
| **Hollow Covenant (Purple)** | **`Underwrite N`** *(P1)* | **`Lien N`** *(P2)* | Revives `Debt` as an interactive choice; adds on-pie Purple Asset upkeep pressure; grounds Covenant in contemporary ledger horror. |
| **Ash Front (Red)** | **`Shrapnel N`** *(R1)* | **`Sabotage`** *(R2)* | Enables E=4–5 mono-Red finishers with **zero Red `Trample`**; adds draft-playable Red Asset destruction & Shield-stripping. |
| **Aegis Directorate (Yellow)** | **`Overwatch N`** *(Y1)* | **`Lockdown N`** *(Y2)* | Deepens `Mobilize`/`Command` play with **zero Yellow `Vigilance`/`Cancel`**; adds *Containment Command* Asset lockdown alongside `Suppress`. |

**Cross-Faction Asset Interaction Coverage Achieved (Top 10 Slate):**
- **Blue:** `Displace N` (tuck enemy Asset Nth from top of deck)
- **Green:** *(Pair with `Track` G3 if Green Asset removal is desired in the same wave, or a standalone Green Asset-destroy Action)*
- **Purple:** `Lien N` (start-of-turn `{N}` tax or sacrifice enemy Asset)
- **Red:** `Sabotage` (direct enemy Asset destruction or strip `2{S}`)
- **Yellow:** `Lockdown N` (disable enemy Asset abilities & Transform for N turns)

> **Next Step (Awaiting User Approval):** Select preferred candidates per faction from the catalogue above. Once approved, each selected mechanic can be formalized in `Guides/OMEN_Rules_Reference.md` and `Guides/OMEN_Card_Text_Conventions.md` and scheduled for implementation in a dedicated rules/card goal.
