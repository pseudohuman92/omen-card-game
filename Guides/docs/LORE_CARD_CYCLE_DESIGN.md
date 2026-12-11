# OMEN — Canonical Lore Card Cycle Design & Supernatural Canon Grounding

> **Goal:** `OMEN-LORE-004` (Phase 1 — Design & Naming-Collision Proposal) · **Date:** 2026-12-11  
> **Authorization Boundary:** This document is a **Phase 1 design specification**. It makes **zero** mutations to `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, `Card Art/`, `Lore/`, `Client/`, or `Website/`. All proposed naming-collision fixes in Section 6 require explicit user sign-off before Phase 2 implementation.  
> **Authoritative Sources:** `Lore/README.md`, `Lore/ancient-hidden-reality.md`, `Lore/factions/*.md`, `Lore/characters/*.md`, `Guides/OMEN_Color_Pie.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, and `Guides/docs/FACTION_CANDIDATE_MECHANICS.md` (Round-1 approved mechanics: `Extrapolate`, `Displace N`, `Lien N`, `Shrapnel N`, `Lockdown N`).

---

## 1. Design Mandate & Non-Negotiable Canon Invariants

Across all 257 cards currently in `Guides/omen_cards.json`, **0 of 15** canonical characters, **0 of 5** canonical sites, and **0 of 5** faction-defining historical incidents appear on any card. This design closes that 0% lore-to-card gap with a balanced **25-card Canonical Lore Cycle** (5 cards per faction: 3 Character Units + 1 Site Asset + 1 Historical Incident Action) while honoring every standing OMEN invariant:

1. **Dark Low Fantasy + Real Supernatural/Occult/Fantasy/Sci-Fi Canon (User Ruling 2026-12-10):** OMEN explicitly embraces real occult, dark-fantasy, and restrained sci-fi phenomena—demons, binding pacts, necromancy, vampiric bloodlines, chimeric biology, alien anomalies, and orbital/arcane-industrial containment hardware—grounded in weathered contemporary-industrial physicality and tangible institutional cost. Existing Demon, Vampire, Alien, Necromancer, and sci-fi cards are **preserved and lore-grounded** (Section 5), never sanitized.
2. **Strict Color-Pie Compliance (`Guides/OMEN_Color_Pie.md`):**
   - **Zero Red `Trample`** (mono, hybrid, or transformed).
   - **Zero Yellow `Vigilance`** and **Zero Yellow `Cancel`** (mono, hybrid, or transformed).
   - **Zero reliance on pending Section 6 pie decisions:** All 25 designs stay strictly within already-approved faction capabilities and approved Round-1 mechanics (`Extrapolate`, `Displace N`, `Lien N`, `Shrapnel N`, `Lockdown N`).
3. **Strict Templating Compliance (`Guides/OMEN_Card_Text_Conventions.md`):**
   - `Action` + independent `Fast` supertype (`Fast Action`); **zero** retired `Research` or `Graft` keywords (Strain's narrative *Graftkeepers* are referenced in lore/flavor only, never as a keyword).
   - Explicit stat icons (`{A}`, `{H}`, `{S}`), paired signed modifiers (`+2{A}/+0{H}`, `+0{A}/+1{H}`), permanent-by-default duration (omitting `"permanently"`), newline before every `{X} - [Effect]` threshold, essence before `{Use}` (`{2}, {Use}:`), structured keyword deduplication (only `Harvest:`, `Command N:`, `Retaliate:`, `Transform:` keep text prefixes), and 2-subtype `Species/Role` on all 15 Units. No rarities.
4. **Canon World Framing (`OMEN-LORE-002`):**
   - **Aegis Directorate** is a private/transnational security, containment, and defense consortium (never a sovereign nation, monarchy, or state regime).
   - **Edda Vale** (Primordial Strain) and **Oren Vale** (Aegis Directorate) are **estranged relatives** across rival factions, reflected subtly in their mirrored defensive-care mechanics.

---

## 2. Cycle Overview Matrix (25 Cards — 5 Per Faction)

| Faction | Character 1 (Institutional/Leader) | Character 2 (Rival/Dissident) | Character 3 (Ground-Level Voice) | Canonical Site Asset | Historical Incident Action | Approved Round-1 Mechanic Featured |
|---|---|---|---|---|---|---|
| **Parallax (`{B}`)** | Dr. Mara Vey (`{3}` `{B}{B}`) | Ilya Sorn (`{2}` `{B}`) | Nadi Rahal (`{4}` `{B}{B}`) | Meridian Annex (`{3}` `{B}{B}`) | Glass Ward Review (`{3}` `{B}{B}` Fast) | `Extrapolate`, `Displace N` |
| **Strain (`{G}`)** | Edda Vale (`{3}` `{G}{G}`) | Sable Korr (`{4}` `{G}{G}{G}`) | Tomas Reed (`{2}` `{G}`) | Weir Nests (`{3}` `{G}{G}`) | Floodline Evacuation (`{2}` `{G}{G}` Fast) | Survive-damage & `Reach` gap-fill |
| **Covenant (`{P}`)** | Mother Selene Voss (`{4}` `{P}{P}{P}`) | Dr. Corin Hale (`{3}` `{P}{P}`) | Nera Quill (`{2}` `{P}`) | Ninth Ledger House (`{3}` `{P}{P}`) | Unclaimed Vigil (`{3}` `{P}{P}`) | `Lien N` |
| **Ash (`{R}`)** | Rhea Calder (`{3}` `{R}{R}`) | Jax Orin (`{4}` `{R}{R}{R}`) | Mina Sol (`{2}` `{R}`) | Cinder Row (`{3}` `{R}{R}`) | Blackout Assembly (`{3}` `{R}{R}`) | `Shrapnel N` |
| **Aegis (`{Y}`)** | Director Elian Rusk (`{5}` `{Y}{Y}{Y}`) | Inspector Hana Saye (`{3}` `{Y}{Y}`) | Lieutenant Oren Vale (`{2}` `{Y}`) | Bastion Nine (`{4}` `{Y}{Y}`) | Seventh Gate Closure (`{3}` `{Y}{Y}` Fast) | `Lockdown N` |

---

## 3. The 15 Canonical Character Units (3 Per Faction)

### 3.1 Parallax Institute (Blue — `{B}`)

#### 1. Dr. Mara Vey
- **Proposed ID:** `base.DrMaraVey` | **Type:** `Unit` | **Subtypes:** `Human`, `Analyst`
- **Cost:** `{3}` | **Knowledge:** `{B}{B}` | **Stats:** `2{A}/4{H}` | **Keywords:** `{"Forecast": 1}`
- **Rules Text:**
  ```text
  The first time each turn you complete a Forecast, Extrapolate.
  {B}{B}{B}{B} - At the start of your turn, gain {B}.
  ```
- **Lore & Mechanical Rationale:** Acting convenor of the Methods Council and careful statistician (`Lore/characters/mara-vey.md`). Turns disciplined observation (`Forecast`) into immediate operational leverage (`Extrapolate`)—directly unlocking `base.SingularityProtocol`—and accelerates `{B}` Knowledge once her institutional model reaches critical mass.
- **Dark Low Fantasy Art Brief:** Off-center view through frosted observation glass inside Meridian Annex; Mara in a dark tailored lab coat studying dual mismatched clinical printouts under cold 6500K fluorescent light, faint cyan refractive distortion splitting her reflection in the glass.

#### 2. Ilya Sorn
- **Proposed ID:** `base.IlyaSorn` | **Type:** `Unit` | **Subtypes:** `Human`, `Archivist`
- **Cost:** `{2}` | **Knowledge:** `{B}` | **Stats:** `1{A}/3{H}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  When this unit enters play, Forecast 2.
  {2}, {Use}: Reveal the top card of your deck. If it is an Action or Asset, put it into your hand. Otherwise, put it on the bottom of your deck.
  ```
- **Lore & Mechanical Rationale:** Archivist of Discrepancies who insists on exposing conflicting records (`Lore/characters/ilya-sorn.md`). Fills Blue's thin E=2 curve with a resilient `1/3` defensive body and a clean top-of-deck reveal engine that pairs naturally with `Forecast`.
- **Dark Low Fantasy Art Brief:** Narrow vertical framing down tiled archive stacks; Ilya examining two conflicting stamped dossiers beside a glowing cyan microfiche viewer, dust motes suspended in a cold projector beam.

#### 3. Nadi Rahal
- **Proposed ID:** `base.NadiRahal` | **Type:** `Unit` | **Subtypes:** `Human`, `Survivor`
- **Cost:** `{4}` | **Knowledge:** `{B}{B}` | **Stats:** `2{A}/4{H}` | **Keywords:** `{"Evasive": 1}`
- **Rules Text:**
  ```text
  When this unit enters play, Displace target enemy unit or Asset 3.
  {B}{B}{B} - Draw a card.
  ```
- **Lore & Mechanical Rationale:** Former clinical participant and patient-rights advocate demanding ownership of her own records (`Lore/characters/nadi-rahal.md`). `Evasive` reflects her hard-won refusal to remain under institutional custody, while `Displace 3` removes an adversary's unit or Asset from circulation without violating Blue's hard ban on permanent destruction.
- **Dark Low Fantasy Art Brief:** Framed through a half-open glass ward doorway; Nadi stepping out of an observation room clutching a sealed clinical binder, her calm silhouette backlit by cold cyan telemetry monitors and cracked glass panes.

---

### 3.2 Primordial Strain (Green — `{G}`)

#### 4. Edda Vale
- **Proposed ID:** `base.EddaVale` | **Type:** `Unit` | **Subtypes:** `Human`, `Physician`
- **Cost:** `{3}` | **Knowledge:** `{G}{G}` | **Stats:** `2{A}/4{H}` | **Keywords:** `{"Regenerate": 1}`
- **Rules Text:**
  ```text
  Whenever another allied unit survives damage, heal 2{H} from it and give it +0{A}/+1{H}.
  {1}, {Use}: Heal 2{H} from target allied unit.
  ```
- **Lore & Mechanical Rationale:** Veteran Graftkeeper who protects altered patients without forcing compulsory mutation (`Lore/characters/edda-vale.md`) and canonical **estranged relative** of Aegis's Oren Vale. Pure Strain triage and permanent resilience (`+0{A}/+1{H}` only—fortifying survival rather than weaponizing patients).
- **Dark Low Fantasy Art Brief:** Intrusive medium shot under 4800K humid skylight in a machine-shop clinic; Edda in weathered workwear with surgical suture roll and damp gauze, steadying a scarred chimeric patient's arm amid hanging tarps and wet concrete.

#### 5. Sable Korr
- **Proposed ID:** `base.SableKorr` | **Type:** `Unit` | **Subtypes:** `Mutant`, `Strategist`
- **Cost:** `{4}` | **Knowledge:** `{G}{G}{G}` | **Stats:** `4{A}/4{H}` | **Keywords:** `{"Adapt": 2, "Trample": 1}`
- **Rules Text:**
  ```text
  When this unit enters play, deal 1 damage to another target allied unit.
  Whenever another allied unit survives damage, give that unit +1{A}/+1{H}.
  ```
- **Lore & Mechanical Rationale:** Ascendant organiser arguing that bodies must evolve faster than hostile institutions can respond (`Lore/characters/sable-korr.md`). Fills Green's critical self-damage enabler gap (activating `Adapt` and survive-damage payoffs on entry) while rewarding forced evolution with permanent `+1{A}/+1{H}` growth.
- **Dark Low Fantasy Art Brief:** Low-angle close-medium shot inside a rain-slicked concrete drainage hall; Sable's asymmetrical, chitin-reinforced shoulder and bone-ridged forearm breaking the vertical frame edge under greenish overcast skylight.

#### 6. Tomas Reed
- **Proposed ID:** `base.TomasReed` | **Type:** `Unit` | **Subtypes:** `Human`, `Scout`
- **Cost:** `{2}` | **Knowledge:** `{G}` | **Stats:** `2{A}/3{H}` | **Keywords:** `{"Reach": 1}`
- **Rules Text:**
  ```text
  When this unit enters play, look at the top 3 cards of your deck. You may reveal a unit card from among them and put it into your hand. Put the rest on the bottom of your deck in any order.
  {G}{G}{G} - This unit gains +1{A}/+1{H}.
  ```
- **Lore & Mechanical Rationale:** Unaltered Tracker raised in a Nest who rescues missing residents (`Lore/characters/tomas-reed.md`). Explicitly `Human/Scout` (proving belonging in Strain is care, not mandatory mutation), fills Green's secondary `Reach` anti-`Evasive` gap, and uses Strain's secondary unit-only deck digging to find missing allies.
- **Dark Low Fantasy Art Brief:** Tight wet canal-margin framing; Tomas—visibly unaltered, wearing oil-stained canvas gear, a hand-drawn tunnel map, and a salvaged climbing harness—crouched beside moss-choked culvert grates in overcast mist.

---

### 3.3 Hollow Covenant (Purple — `{P}`)

#### 7. Mother Selene Voss
- **Proposed ID:** `base.MotherSeleneVoss` | **Type:** `Unit` | **Subtypes:** `Human`, `Occultist`
- **Cost:** `{4}` | **Knowledge:** `{P}{P}{P}` | **Stats:** `3{A}/4{H}` | **Keywords:** `{"Deadly": 1}`
- **Rules Text:**
  ```text
  When this unit enters play, Lien target enemy unit or Asset 2.
  Whenever an opponent sacrifices a unit or Asset, draw a card and lose 1{H}.
  ```
- **Lore & Mechanical Rationale:** Senior Witness whose authority rests on never altering a contract's wording (`Lore/characters/selene-voss.md`). Enforces binding upkeep pressure via `Lien 2` (answering enemy Assets on-pie without permanent destruction) and collects tribute whenever an adversary defaults—always paying Purple's mandatory 1{H} draw cost.
- **Dark Low Fantasy Art Brief:** Formal centered tenebristic portrait in 65% obsidian shadow; Selene in a long dark wool coat over tarnished silver witness-clasps, pressing a crimson-plum wax seal onto a vellum ledger by warm 2200K taper candlelight as faint violet smoke curls from the ink.

#### 8. Dr. Corin Hale
- **Proposed ID:** `base.DrCorinHale` | **Type:** `Unit` | **Subtypes:** `Human`, `Physician`
- **Cost:** `{3}` | **Knowledge:** `{P}{P}` | **Stats:** `2{A}/4{H}` | **Keywords:** `{"Drain": 1}`
- **Rules Text:**
  ```text
  When this unit enters play, return target unit card from your discard pile to your hand. You lose 2{H}.
  Whenever you repay Debt, gain 2{H}.
  ```
- **Lore & Mechanical Rationale:** Dissident Physician of the Threshold who saved patients through ethically compromised bargains (`Lore/characters/corin-hale.md`). Pairs Covenant's primary graveyard recursion (at Health cost) with a rare `Debt`-repayment Health recovery trigger, rewarding decks that honor obligations rather than defaulting.
- **Dark Low Fantasy Art Brief:** Eye-level portrait in a dimly lit subterranean mortuary consultation room; Corin in a rumpled dark coat holding a brass-tagged clinical chart and embalming instruments under a single shaded brass banker lamp.

#### 9. Nera Quill
- **Proposed ID:** `base.NeraQuill` | **Type:** `Unit` | **Subtypes:** `Human`, `Scholar`
- **Cost:** `{2}` | **Knowledge:** `{P}` | **Stats:** `2{A}/2{H}` | **Keywords:** `{"Debt": 1}`
- **Rules Text:**
  ```text
  When this unit enters play, Forecast 2.
  {1}, {Use}, Sacrifice another allied unit: Draw a card.
  ```
- **Lore & Mechanical Rationale:** Junior Keeper of Accounts auditing an obligation opened before her birth (`Lore/characters/nera-quill.md`). Compact E=2 engine blending Purple's primary `Debt` and sacrifice-gated card draw with Covenant's secondary `Forecast 2` archival inspection.
- **Dark Low Fantasy Art Brief:** Quiet golden-ratio vertical composition; Nera leaning over duplicate carbon-copy ledgers and tarnished brass keys in a shadowed vault alcove, a cold violet rim-light catching dried wax seals along the shelves.

---

### 3.4 Ash Front (Red — `{R}`)

#### 10. Rhea Calder
- **Proposed ID:** `base.RheaCalder` | **Type:** `Unit` | **Subtypes:** `Human`, `Commander`
- **Cost:** `{3}` | **Knowledge:** `{R}{R}` | **Stats:** `3{A}/3{H}` | **Keywords:** `{"Blitz": 1}`
- **Rules Text:**
  ```text
  Whenever this unit attacks, give another target allied unit +2{A}/+0{H} until end of turn.
  {R}{R}{R} - When this unit enters play, deal 2 damage to target enemy unit.
  ```
- **Lore & Mechanical Rationale:** Former logistics officer and coalition organiser who keeps communities supplied and accountable (`Lore/characters/rhea-calder.md`). Delivers immediate `Blitz` momentum, temporary `+2{A}/+0{H}` tactical coordination, and `{R}{R}{R}` unit burn—strictly honoring Ash's zero-`Trample` ban.
- **Dark Low Fantasy Art Brief:** 10° Dutch-tilt street composition; Rhea in a soot-dusted surplus field jacket signaling across a welded rebar barricade with a crimson signal flare, sodium streetlamp light slicing through heavy smoke.

#### 11. Jax Orin
- **Proposed ID:** `base.JaxOrin` | **Type:** `Unit` | **Subtypes:** `Human`, `Demolitionist`
- **Cost:** `{4}` | **Knowledge:** `{R}{R}{R}` | **Stats:** `4{A}/3{H}` | **Keywords:** `{"Blitz": 1, "Shrapnel": 2}`
- **Rules Text:**
  ```text
  When this unit enters play, deal 2 damage to any enemy.
  {R}{R}{R}{R} - Deal 3 damage to any enemy instead.
  ```
- **Lore & Mechanical Rationale:** Revolutionary demolitionist who distrusts negotiation and forces irreversible strikes (`Lore/characters/jax-orin.md`). Fills mono-Red's E=4 Unit famine while showcasing `Shrapnel 2` (punishing Aegis Shield blockers without `Trample`) and flexible burn.
- **Dark Low Fantasy Art Brief:** Aggressive low-angle diagonal framing; Jax mid-stride in a scavenged respirator and welded chest rig, hurling a kitbashed alchemical breaching charge as sparks and orange-crimson blast embers streak past the lens.

#### 12. Mina Sol
- **Proposed ID:** `base.MinaSol` | **Type:** `Unit` | **Subtypes:** `Human`, `Engineer`
- **Cost:** `{2}` | **Knowledge:** `{R}` | **Stats:** `2{A}/2{H}` | **Keywords:** `{"Shrapnel": 1}`
- **Rules Text:**
  ```text
  Whenever this unit attacks, add {1} until end of turn.
  {2}, {Use}: Deal 1 damage to target enemy unit.
  ```
- **Lore & Mechanical Rationale:** Civilian electrician and Street Assembly delegate who measures liberation by heat, water, and live power (`Lore/characters/mina-sol.md`). Translates salvaged grid power into Red's secondary attack-triggered temporary Essence burst alongside `Shrapnel 1` and precision arc-discharge pings.
- **Dark Low Fantasy Art Brief:** Gritty workshop-to-alley framing; Mina wearing insulated leather gauntlets and a battered headlamp, rerouting a sparking copper junction box beside a stencilled Cinder Row assembly wall bathed in warm welding-arc glare.

---

### 3.5 Aegis Directorate (Yellow — `{Y}`)

#### 13. Director Elian Rusk
- **Proposed ID:** `base.DirectorElianRusk` | **Type:** `Unit` | **Subtypes:** `Human`, `Commander`
- **Cost:** `{5}` | **Knowledge:** `{Y}{Y}{Y}` | **Stats:** `3{A}/5{H}/2{S}` | **Keywords:** `{"Command": 1, "Mobilize": 1}`
- **Rules Text:**
  ```text
  Command 2: Other allied units gain +0{A}/+1{H}.
  Command 3: At the start of your turn, give target allied unit 2{S}.
  ```
- **Lore & Mechanical Rationale:** Directorate executive and former civil engineer (`"Continuity is care"`, `Lore/characters/elian-rusk.md`). Embodies Aegis as a disciplined containment consortium: entry `Mobilize 1`, defensive `Command 2` formation durability, and `Command 3` permanent Shield deployment—zero `Vigilance`, zero `Cancel`.
- **Dark Low Fantasy Art Brief:** Locked-off symmetrical one-point composition on an elevated brutalist operations bridge; Elian in a tailored matte-graphite consortium coat reviewing hexagonal amber perimeter schematics under crisp 4200K floodlights.

#### 14. Inspector Hana Saye
- **Proposed ID:** `base.InspectorHanaSaye` | **Type:** `Unit` | **Subtypes:** `Human`, `Officer`
- **Cost:** `{3}` | **Knowledge:** `{Y}{Y}` | **Stats:** `2{A}/4{H}/1{S}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  When this unit enters play, Lockdown target enemy Asset 2.
  {2}, {Use}: Suppress target enemy unit.
  ```
- **Lore & Mechanical Rationale:** Internal Assurance compliance investigator demanding reviewable containment orders (`Lore/characters/hana-saye.md`). Showcases Aegis's approved `Lockdown 2` Asset containment alongside repeatable `Suppress` unit lockdown—controlling threats through formal suspension rather than reckless destruction.
- **Dark Low Fantasy Art Brief:** Strict vertical architectural framing inside a poured-concrete checkpoint corridor; Hana in matte ceramic-trimmed Internal Assurance uniform holding an amber-lit compliance tablet as a hexagonal quarantine barrier seals behind her.

#### 15. Lieutenant Oren Vale
- **Proposed ID:** `base.LieutenantOrenVale` | **Type:** `Unit` | **Subtypes:** `Human`, `Defender`
- **Cost:** `{2}` | **Knowledge:** `{Y}` | **Stats:** `1{A}/3{H}/2{S}` | **Keywords:** `{"Defender": 1, "Retaliate": 1}`
- **Rules Text:**
  ```text
  Retaliate: Give another target allied unit 1{S} until end of turn and Mobilize 1.
  ```
- **Lore & Mechanical Rationale:** Private checkpoint commander torn between standing exclusion orders and human lives (`Lore/characters/oren-vale.md`), and canonical **estranged relative** of Strain's Edda Vale. Mechanically mirrors Edda's protective ethos through Aegis's lens: holding the gate (`Defender`, `2{S}`) and turning survived blocks (`Retaliate`) into shield coverage and `Mobilize 1` readiness.
- **Dark Low Fantasy Art Brief:** Symmetrical low-angle checkpoint framing in clean rain-streaked floodlight; Oren standing braced behind a beveled ballistic polycarbonate riot shield projecting a crisp hexagonal amber rim, stencilled Bastion Nine gate numbers behind him.

---

## 4. The 5 Canonical Site Assets & 5 Historical Incident Actions

### 4.1 Five Canonical Site Assets (1 Per Faction)

#### 16. Meridian Annex (Parallax — Blue)
- **Proposed ID:** `base.MeridianAnnex` | **Type:** `Asset` | **Cost:** `{3}` | **Knowledge:** `{B}{B}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  When this Asset enters play, Forecast 2.
  {2}, {Use}: Extrapolate.
  {B}{B}{B}{B} - The first time each turn you play a card for less than its printed cost, gain {B}.
  ```
- **Canon Anchor (`Lore/factions/parallax.md`):** Disused teaching hospital housing three independently maintained clocks that never agree during anomaly exposure. Engines `Forecast` → `Extrapolate` → `{B}` acceleration.
- **Art Brief:** Architectural exterior-to-interior cutaway through rain-streaked observation windows; three analog wall clocks showing different hours above cold fluorescent diagnostic rigs and cyan oscilloscope arcs.

#### 17. Weir Nests (Primordial Strain — Green)
- **Proposed ID:** `base.WeirNests` | **Type:** `Asset` | **Cost:** `{3}` | **Knowledge:** `{G}{G}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  {1}, {Use}: Heal 2{H} from target allied unit. If it took damage this turn, give it +1{A}/+1{H}.
  {G}{G}{G}{G} - Allied units with at least 4{H} gain Reach.
  ```
- **Canon Anchor (`Lore/factions/primordial-strain.md`):** Network of service tunnels, drainage culverts, and a machine-shop medical wing sustaining altered and unaltered residents alike. Rewards survival after damage and fortifies high-Health defenders with `Reach`.
- **Art Brief:** Overcast humid wide-medium shot of mossy concrete canal culverts rigged with hanging waterproof tarps, warm worklamps, improvised surgical benches, and creeping root-braided rafters.

#### 18. Ninth Ledger House (Hollow Covenant — Purple)
- **Proposed ID:** `base.NinthLedgerHouse` | **Type:** `Asset` | **Cost:** `{3}` | **Knowledge:** `{P}{P}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  When this Asset enters play, Lien target enemy unit or Asset 1.
  {2}, {Use}, Lose 2{H}: Draw a card.
  {P}{P}{P}{P} - Whenever an opponent pays Essence for a Lien or sacrifices a permanent to a Lien, they lose 1{H}.
  ```
- **Canon Anchor (`Lore/factions/hollow-covenant.md`):** Subterranean municipal records office beneath a transit interchange where duplicate bound obligations are kept under mutual distrust. Anchors `Lien` attrition and Health-costed archival draw.
- **Art Brief:** Symmetrical subterranean vault beneath heavy concrete transit pillars; towering shelves of cracked calfskin ledgers, wax-sealed pigeonholes, and twin brass reading lamps piercing deep violet-black shadow.

#### 19. Cinder Row (Ash Front — Red)
- **Proposed ID:** `base.CinderRow` | **Type:** `Asset` | **Cost:** `{3}` | **Knowledge:** `{R}{R}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  Whenever an allied unit with Blitz or Shrapnel attacks, deal 1 damage to the opposing player. (Triggers at most once per turn.)
  {2}, {Use}: Give target allied unit +2{A}/+0{H} and Blitz until end of turn.
  ```
- **Canon Anchor (`Lore/factions/ash-front.md`):** Damaged manufacturing quarter with shared kitchens, elected assembly hall, and cooperative machine shops forging generators and improvised ordnance from the same scarce stock.
- **Art Brief:** Kinetic diagonal wide shot of a soot-blackened factory street barricaded with rebar and rusted sheet metal; welding arcs and forge-orange sparks lighting stencilled assembly banners through drifting ash.

#### 20. Bastion Nine (Aegis Directorate — Yellow)
- **Proposed ID:** `base.BastionNine` | **Type:** `Asset` | **Cost:** `{4}` | **Knowledge:** `{Y}{Y}` | **Keywords:** `{"Command": 1}`
- **Rules Text:**
  ```text
  Command 2: Allied units gain +0{A}/+1{H}.
  {2}, {Use}: Give target allied unit 2{S} until end of turn and Mobilize 1.
  ```
- **Canon Anchor (`Lore/factions/aegis-directorate.md`):** Contracted residential enclave whose integrated hexagonal shielding network powers hospitals, transit, and perimeter checkpoints alike. Uses `"Allied units"` per Asset aura convention.
- **Art Brief:** Monumental locked-off one-point perspective of poured-concrete residential towers ringed by towering chamfered containment pylons projecting a clean amber-gold hexagonal barrier into crisp night air.

---

### 4.2 Five Historical Incident Actions (1 Per Faction)

#### 21. Glass Ward Review (Parallax — Blue)
- **Proposed ID:** `base.GlassWardReview` | **Type:** `Action` | **Supertypes:** `["Fast"]` | **Cost:** `{3}` | **Knowledge:** `{B}{B}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  Forecast 2, then Displace target enemy unit or Asset 3.
  {B}{B}{B}{B} - Draw a card.
  ```
- **Canon Anchor (`Lore/factions/parallax.md`):** Two independent observation teams record incompatible patient outcomes in the same sealed ward; the Directorate preserves both files and seals the witnesses from testimony.
- **Art Brief:** Freeze-frame through a double-pane observation window showing two gloved hands simultaneously stamping contradictory cyan-lit reports while a blurred figure behind the glass refracts into twin silhouettes.

#### 22. Floodline Evacuation (Primordial Strain — Green)
- **Proposed ID:** `base.FloodlineEvacuation` | **Type:** `Action` | **Supertypes:** `["Fast"]` | **Cost:** `{2}` | **Knowledge:** `{G}{G}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  Give target allied unit +2{A}/+2{H} until end of turn. Heal 2{H} from it.
  {G}{G}{G} - Give it +1{A}/+1{H}.
  ```
- **Canon Anchor (`Lore/factions/primordial-strain.md`):** A contaminated district is sealed during rising floodwaters; residents survive through sudden, irreversible adaptation. Fills mono-Green's sparse `Fast Action` slot with emergency triage plus permanent `{G}{G}{G}` adaptation.
- **Art Brief:** Visceral mid-motion shot of scarred, partially chitin-armored hands hauling a survivor up through rushing greenish-brown culvert floodwater beneath a slammed concrete sluice gate.

#### 23. Unclaimed Vigil (Hollow Covenant — Purple)
- **Proposed ID:** `base.UnclaimedVigil` | **Type:** `Action` | **Supertypes:** `[]` | **Cost:** `{3}` | **Knowledge:** `{P}{P}` | **Keywords:** `{"Debt": 2}`
- **Rules Text:**
  ```text
  Return up to two unit cards from your discard pile to your hand.
  {P}{P}{P}{P} - Create a Zombie.
  ```
- **Canon Anchor (`Lore/factions/hollow-covenant.md`):** Hospital death certificates and Covenant ledgers disagree over the same patients; a circle honors its binding contracts anyway, restoring bodies whose identities remain contested. Grounded directly in Covenant's necromantic & `Debt` identity.
- **Art Brief:** Candlelit mortuary table shrouded in deep shadow; an unlabelled toe-tag tied beside an open blood-sealed ledger as a pale, stitched hand stirs beneath heavy wool shrouding in curling violet incense smoke.

#### 24. Blackout Assembly (Ash Front — Red)
- **Proposed ID:** `base.BlackoutAssembly` | **Type:** `Action` | **Supertypes:** `[]` | **Cost:** `{3}` | **Knowledge:** `{R}{R}` | **Keywords:** `{"Debt": 1}`
- **Rules Text:**
  ```text
  Deal 3 damage to target enemy unit and 2 damage to the opposing player.
  {R}{R}{R}{R} - Deal 4 damage to target enemy unit instead.
  ```
- **Canon Anchor (`Lore/factions/ash-front.md`):** Sabotage of a surveillance relay plunges a clinic into darkness, sparking a fierce Street Assembly reckoning over revolutionary cost (`Debt 1`). *(Color-Pie Note: If `OMEN_Color_Pie.md` Decision 1 Option A approves Red Primary permanent Asset destruction, this card is a natural candidate for a future modal or `{R}{R}{R}{R}` Asset-demolition upgrade.)*
- **Art Brief:** Dutch-angle nighttime explosion at a concrete relay pylon showering sparks over a darkened clinic roof, silhouetted assembly delegates raising fists and battery lanterns amid thick black smoke.

#### 25. Seventh Gate Closure (Aegis Directorate — Yellow)
- **Proposed ID:** `base.SeventhGateClosure` | **Type:** `Action` | **Supertypes:** `["Fast"]` | **Cost:** `{3}` | **Knowledge:** `{Y}{Y}` | **Keywords:** `{}`
- **Rules Text:**
  ```text
  Suppress target enemy unit and Lockdown target enemy Asset 2.
  {Y}{Y}{Y}{Y} - Give each allied unit 1{S} until end of turn.
  ```
- **Canon Anchor (`Lore/factions/aegis-directorate.md`):** A containment officer slams a perimeter gate shut during an emergency, saving thousands inside Bastion Nine while locking others out. Combines `Suppress` + `Lockdown 2` + emergency perimeter Shielding with zero `Cancel` or `Vigilance`.
- **Art Brief:** Locked-off symmetrical low-angle view of a massive beveled steel-and-concrete containment blast gate slamming shut, an amber hexagonal ward-grid flaring across the seam as floodlights cut cleanly through falling rain.

---

## 5. Canon Grounding for Existing Occult, Fantasy & Sci-Fi Archetypes

Per the **2026-12-10 User Canon Ruling** and `Lore/ancient-hidden-reality.md`, OMEN's existing supernatural and speculative-tech cards are **canonical features of the Dark Low Fantasy world**, not errors to be removed. The table below ties every major archetype cleanly into the five institutions without violating the setting's unresolved-ultimate-origin rule:

| Card Archetype (Existing Pool) | Representative Cards (Preserved Intact) | Canonical Dark Low Fantasy Grounding |
|---|---|---|
| **Demons & Binding Pacts** (`Demon`, `Infernal*`, Purple) | `Pact Keeper` → `Exalted Pactkeeper`, `Creditor of Souls`, `The Unhallowed`, `Infernal Accountant`, `Infernal Contract` | Real, terrifying non-human **Counterparties** and bound enforcers summoned or contracted through the Hollow Covenant's deepest ledgers. Literalists treat them as lawful adjudicators of debt; Reform Witnesses fear what collects when a mortal defaults. |
| **Vampires, Bats & Necromancy** (`Vampire`, `Undead`, `Necromancer`, Purple / `PR`) | `Ravenous Vampire`, `Vampireling`, `Mortuary Reanimator`, `Zombie Amalgam`, `Deathless Spawn`, `Reanimation Chamber` | Hereditary bloodline curses, nocturnal hematophagic anomalies, and costly Threshold restorations catalogued by Covenant Physicians and Patron Houses—unmistakably supernatural yet scarred by embalming fluid, hospital tags, and mortal consequence. |
| **Aliens & Anomalous Xenobiology** (`Alien`, `Xenoengineering`, Blue / Colorless) | `Parallax Entity`, `Singularity Manifestation`, `Xenoengineering` (Tome), `Quantum Reactor`, `Oracle of Singularity` | Unclassified non-terrestrial or extra-dimensional phenomena encountered in Parallax's sealed observatories and deep excavations. Parallax's instruments can measure their geometry and harvest their output, even when no two clocks agree on where they came from. |
| **Chimeric Monsters & Body Horror** (`Aberration`, `Chimera`, `Abomination`, Green) | `The Prime Organism`, `The Perfect Organism`, `The Progenitor`, `Fleshbound Colossus`, `Unstable Chimera` | Extreme biological and xenobiological divergences emerging from Unsealing exposures and Ascendant experiments—visceral, wet, and physically burdensome rather than sleek comic-book superpowers. |
| **Orbital & Strategic Sci-Fi Hardware** (Yellow / Red) | `Orbital Strike`, `Aegis Prime`, `Mobile Fortress`, `Nuclear Blast`, `Doomsday Arsenal` | Reverse-engineered containment and deterrence hardware built by Aegis's Systems Directorate (including leased high-altitude defense relays) and unstable salvaged/black-market ordnance seized by Ash's most desperate Strike Cells—always carrying catastrophic urban collateral cost. |

---

## 6. Minimal Naming-Collision Audit & Rename Proposal (Awaiting User Sign-Off)

A read-only audit of all **257 cards** in `Guides/omen_cards.json` identified **0 exact duplicate names** and **4 genuine naming collisions** (1 cross-faction lore clash, 1 same-faction Transform destination collision, and 2 near-duplicate pairings inside the same dual-color archetype). All `base.*` IDs, mechanics, stats, subtypes, and supernatural/occult/fantasy/sci-fi themes are **100% preserved**.

| # | Stable ID (Preserved) | Current Display Name | Faction / Type | Collision Type & Exact Conflict | Proposed Display Name | Dependent Text / Art Updates (Phase 2) |
|---|---|---|---|---|---|---|
| **1** | `base.NeuralAscendant` | `Neural Ascendant` | Blue (`{B}{B}`) Generated Unit (Transform of `base.NeuralAnalyst`) | **Cross-Faction Lore Collision:** `Ascendants` is a canonical **Green (Primordial Strain)** political tendency (`Lore/factions/primordial-strain.md`). *(Note: `base.PactAscendant` already displays as `Exalted Pactkeeper`, so no display collision there.)* | **`Neural Savant`** | Update `base.NeuralAnalyst` Transform text (`"Transform into Neural Savant."`) and rename `Neural Ascendant.png` art asset if present. |
| **2** | `base.Citadel` | `Mobile Citadel` | Yellow (`{Y}{Y}{Y}`) Generated Unit (Transform of `base.Fortress`) | **Same-Faction Transform Collision:** Yellow has two distinct Transform destinations sharing `Citadel`: `Mobile Fortress` → **`Mobile Citadel`** (`base.Citadel`) and `Citadel Construction Site` → **`The Iron Citadel`** (`base.TheIronCitadel`). | **`Mobile Bulwark`** | Update `base.Fortress` Transform text (`"Transform into Mobile Bulwark."`) and rename `Mobile Citadel.png` art asset if present. *(Avoids `Bastion` to prevent colliding with `Bastion Nine`.)* |
| **3** | `base.KnowledgeBastion` | `Predictive Defense Grid` | Blue/Yellow (`{B}{B}{Y}{Y}`) Asset | **Near-Duplicate Archetype Collision:** Nearly identical to the `BY` Tome `Predictive Defense` (`base.PredictiveDefense`) within the same archetype, alongside `Predictive Shielding` (`base.PredictiveShielding`). | **`Containment Telemetry Grid`** | Display name & art filename only (`base.KnowledgeBastion` ID unchanged). |
| **4** | `base.RiotMutant` | `Rageborn Mutant` | Green/Red (`{G}{R}`) Unit | **Near-Duplicate Coined Name Collision:** Nearly identical coined prefix to `Riotborn Predator` (`base.RiotbornPredator`) inside the exact same 5-card `GR` pair. | **`Barricade Mutant`** | Display name & art filename only (`base.RiotMutant` ID unchanged). |

### Explicitly Excluded from Renaming (Zero Sanitization)
All Demon, Vampire, Alien, Necromancer, Undead, and sci-fi cards (`Orbital Strike`, `Nuclear Blast`, `Doomsday Arsenal`, `Xenoengineering`, `Parallax Entity`, `Singularity Manifestation`, `Ravenous Vampire`, `Pact Keeper`, `Infernal Accountant`, `Zombie Amalgam`, `Aegis Prime`, `Stormtrooper`, etc.) remain **untouched** per the 2026-12-10 Dark Low Fantasy canon ruling.
