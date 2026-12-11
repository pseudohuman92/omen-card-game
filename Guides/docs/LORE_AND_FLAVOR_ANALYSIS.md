# OMEN — Game Lore & Card Flavor Analysis

- **Goal:** `OMEN-LORE-001` (Analysis Only — no edits made to `Lore/`, `Guides/omen_cards.json`, `Website/`, `Server/`, or `Client/`)
- **Audit Date:** 2026-12-10
- **Authoritative Sources Audited:**
  - All 28 documents under `Lore/` (`README.md`, `ancient-hidden-reality.md`, `conflict.md`, 5 faction histories, 5 faction bibles, 15 character dossiers)
  - All 257 card records in `Guides/omen_cards.json` (37 Colorless, 163 Mono-Faction, 57 Dual-Color; 26 Transform pairs; 101 Units)
  - `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md`

---

## Executive Summary — Top 5 Headline Findings

1. **Zero Lore-to-Card Integration (0% Canon Entity Representation):** Across all 257 cards in `Guides/omen_cards.json`, **0 of 15** canonical characters, **0 of 5** canonical locations (`Meridian Annex`, `Weir Nests`, `Ninth Ledger House`, `Cinder Row`, `Bastion Nine`), and **0 of 7** canonical historical events (`The Unsealing`, `Meridian Discrepancy`, `Glass Ward Review`, `Floodline Evacuation`, `Unclaimed Vigil`, `Blackout Assembly`, `Seventh Gate Closure`) appear on any card. Even faction names are lopsided (`Aegis`: 5 cards + `Directorate Headquarters`; `Parallax`: 1; `Primordial Strain`, `Hollow Covenant`, `Ash Front`: 0).
2. **Aesthetic & Metaphysical Drift on ~30+ Cards:** While `Lore/` and `OMEN_Visual_Aesthetic_Guidelines.md` establish grounded contemporary dark realism with *unresolved* metaphysics, `Guides/omen_cards.json` retains Gothic-fantasy, diabolical, and space-opera holdovers: **5 `Demon` units** + `Infernal` framing (Purple), **2 `Vampire` units + 5 `Bat`-token cards** (Purple/PR), **2 `Alien` units + `Xenoengineering`** (Blue), **6 `Necromancer` / 2 `Undead` (`Zombie`) units**, and scale-breaking superweapons (`Nuclear Blast`, `Orbital Strike`, `Doomsday Arsenal`).
3. **Internal Canon Contradictions & Broken Links in `Lore/`:** `Lore/factions/parallax.md` still contains pre-approval draft disclaimers contradicting its own `STATUS: CANON` header and `Lore/conflict.md` (marking `Glass Ward Review` as a "draft incident" and `Mara Vey` / `Ilya Sorn` as "awaiting approval"). All 5 faction bibles link to private external `chatgpt.com/space/...` URLs instead of local `*-history.md` files, and `Lore/conflict.md` omits **3 of 10** dual-color faction pairs (`B/R`, `G/P`, `G/Y`).
4. **Unresolved Surname Collision & Cross-Faction Terminology Clashes:** **Edda Vale** (Primordial Strain) and **Oren Vale** (Aegis Directorate) share the surname **Vale** with zero acknowledgment in either dossier. Meanwhile, **Ascendants** are a **Green (Strain)** political tendency in `Lore/`, but `Neural Ascendant` is a **Blue (Parallax)** unit (and `base.PactAscendant` is a **Purple** Demon ID).
5. **Dual-Color Imbalance & Name-Stem Fatigue:** Nine of ten dual-color pairs have exactly 5 cards, while **Purple/Red (`PR`) has 12 cards** (2.4× the others) and skews much more apocalyptic (`Mass Execution`, `Doomsday Cultist`, `The Bloodworks`) than `Lore/`'s tense Ash–Covenant relationship. Across the 257-card catalogue, heavy stem repetition (`Predict*`: 8, `Evolution*`: 7, `Blood*`: 7, `Soul*`: 6, `War`: 6, `Neural`: 5, `Cognitive`: 5) and two Yellow `Citadel` Transform destinations (`Mobile Citadel` vs. `The Iron Citadel`) dilute card distinctiveness.

---

## Part 1: Canon & Continuity Audit (`Lore/`)

### 1.1 Inventory Summary (28 Documents, 1,386 Lines)

| Layer | Files | Canonical Entities Established |
|---|---|---|
| **Core World** | `README.md`, `ancient-hidden-reality.md`, `conflict.md` | *The Unsealing* (central conflict), *Meridian Discrepancy* (flashpoint), 4 historical phases (undated) |
| **Parallax Institute (B)** | `parallax-history.md`, `parallax.md`, 3 dossiers | **Site:** Meridian Annex · **Event:** Glass Ward Review · **Offices:** Directorate of Methods, Field Observatories, Clinical Programs, Archive of Discrepancies · **Caucuses:** Replication Bloc, Intervention Circle, Consent Caucus, Containment Secretariat · **Characters:** Dr. Mara Vey, Ilya Sorn, Nadi Rahal |
| **Primordial Strain (G)** | `primordial-strain-history.md`, `primordial-strain.md`, 3 dossiers | **Site:** Weir Nests · **Event:** Floodline Evacuation · **Roles:** Nests, Graftkeepers, Trackers, Ascendants · **Tendencies:** Shelterkeepers, Restorationists, Ascendants, Free Trackers · **Characters:** Edda Vale, Sable Korr, Tomas Reed |
| **Hollow Covenant (P)** | `hollow-covenant-history.md`, `hollow-covenant.md`, 3 dossiers | **Site:** Ninth Ledger House · **Event:** Unclaimed Vigil · **Roles:** Witnesses, Keepers of Accounts, Physicians of the Threshold, Patrons · **Alignments:** Literalists, Reform Witnesses, Continuity Physicians, Patron Houses · **Characters:** Mother Selene Voss, Dr. Corin Hale, Nera Quill |
| **Ash Front (R)** | `ash-front-history.md`, `ash-front.md`, 3 dossiers | **Site:** Cinder Row · **Event:** Blackout Assembly · **Networks:** Street Assemblies, Salvage Crews, Strike Cells, Relay Network · **Tendencies:** Liberationists, Annihilationists, Mutualists, War Cadres · **Characters:** Rhea Calder, Jax Orin, Mina Sol |
| **Aegis Directorate (Y)** | `aegis-directorate-history.md`, `aegis-directorate.md`, 3 dossiers | **Site:** Bastion Nine · **Event:** Seventh Gate Closure · **Bureaus:** Civic Protection Bureaus, Containment Command, Systems Directorate, Internal Assurance · **Tendencies:** Civic Guardians, Containment Hardliners, Systems Optimisers, Public Assurance Reformers · **Characters:** Director Elian Rusk, Inspector Hana Saye, Lieutenant Oren Vale |

### 1.2 Contradictions, Draft Holdovers & Link Hygiene

| Severity | File & Line | Finding | Impact |
|---|---|---|---|
| **High** | `Lore/factions/parallax.md:17` | States *"This is a draft incident, not established history"* for **Glass Ward Review**. | Directly contradicts `parallax.md:3`, `parallax.md:57` (*"Glass Ward Review ... are established lore"*), and `conflict.md:161`. |
| **High** | `Lore/factions/parallax.md:23` | States *"Both are new characters awaiting approval"* for **Dr. Mara Vey** and **Ilya Sorn**. | Directly contradicts `parallax.md:3,57`, `Lore/README.md`, and their approved dossiers (`mara-vey.md`, `ilya-sorn.md`). |
| **Medium** | `Lore/factions/parallax-history.md:37` | States *"no named leader or exact founding date has been established."* | Superseded by `parallax.md` establishing Dr. Mara Vey (acting convenor, Methods Council) with no cross-reference note. |
| **Medium** | `Lore/characters/edda-vale.md` & `oren-vale.md` | **Edda Vale** (Strain) and **Oren Vale** (Aegis) share the exact surname **Vale**. | Neither dossier mentions the other. Unclear whether this is an accidental collision or an unstated familial link across rival factions. |
| **Medium** | `Lore/conflict.md:119-128` | `## Relationships and temporary alliances` lists only **7 of 10** faction pairs. | Omits **Parallax + Ash (B/R)**, **Strain + Covenant (G/P)**, and **Strain + Aegis (G/Y)**, even though the individual faction bibles cover them. |
| **Medium** | All 5 `Lore/factions/*.md` (line 5) | `Canon foundation` links to private `https://chatgpt.com/space/page_...` URLs. | Dead/inaccessible links for repo readers and agents; should point to relative `*-history.md` files. |
| **Low** | All 15 `Lore/characters/*.md` (line 5) | `Canon source` links use hardcoded `https://github.com/pseudohuman92/omen-card-game/blob/main/...` URLs. | Fragile on branches/forks/offline reads; should use relative `../factions/<faction>.md` links. |
| **Low** | `Lore/ancient-hidden-reality.md:9` | Paragraph begins with lowercase `"rather than a single world-changing catastrophe..."`. | Copyedit typo in core world-origin document. |

### 1.3 Structural Depth, Character Web & Under-Developed Threads

- **Strengths:** OMEN's `Lore/` canon is unusually disciplined, morally adult, and cohesive. Every faction has a compelling civic virtue paired with an organic institutional failure mode, and the "unresolved metaphysics" rule prevents generic fantasy bloat.
- **Schematic Symmetry Risk:** All 5 faction bibles are identically 57 lines long with the exact same structural template (1 site, 1 incident, 4 offices, 4 political tendencies, 3 characters: Institutionalist + Dissident/Hardliner + Ground-level conscience). While excellent for baseline parity, it makes the world feel slightly engineered rather than lived-in.
- **Character Dossier Boilerplate:** All 15 dossiers are identically 46 lines long and repeat:
  - Identical `Defensive pattern` sentence verbatim across all 15 characters.
  - Identical `Story pressure` template across all 15 characters (only swapping the name).
  - `Voice guidance` is a verbatim copy-paste of `Surface and everyday behaviour` in all 15 dossiers.
- **Asymmetric Cross-Faction Character Web:**
  - Reciprocated hypothetical links: Mara Vey ↔ Elian Rusk (B↔Y), Ilya Sorn ↔ Hana Saye (B↔Y), Nadi Rahal ↔ Edda Vale (B↔G), Tomas Reed ↔ Mina Sol (G↔R), Rhea Calder ↔ Oren Vale (R↔Y).
  - Unreciprocated links: **Sable Korr → Selene Voss** (G→P, not in `selene-voss.md`), **Corin Hale → Edda Vale** (P→G, not in `edda-vale.md`).
  - Isolated characters (no outbound cross-faction link): **Selene Voss**, **Nera Quill**, and **Jax Orin**.
- **Under-Developed Worldbuilding Threads:**
  1. **Zero in-world grounding for core game resources:** `Lore/` never explains what **Essence**, **Knowledge** (as a persistent threshold), or **Tomes** represent diegetically in the contemporary setting.
  2. **Zero named non-human / anomalous phenomena or historical figures:** No named pre-present figures (e.g., from the Industrial Disturbance era) and no named recurring anomalous artifacts/specimens to anchor marquee cards.
  3. **Terminology overlap with retired mechanics:** `Graftkeepers` and `grafts` are canonical in `Lore/factions/primordial-strain.md` and `OMEN_Visual_Aesthetic_Guidelines.md`, whereas `Graft` is a retired card keyword (`0` cards in `omen_cards.json`). This is fine diegetically, but should be explicitly distinguished in style guidance so designers do not confuse surgical grafts with the retired keyword.

---

## Part 2: Card-Name & Flavor-to-Mechanics Audit (`Guides/omen_cards.json` — 257 Cards)

### 2.1 Catalogue Distribution

| Color Identity | Total | Generated-Only | Units | Actions | Assets | Tomes | Lore-to-Card Alignment Assessment |
|---|---:|---:|---:|---:|---:|---:|---|
| **Colorless** | 37 | 0 | 0 | 1 | 0 | 36 | Mostly strong academic/manual Tomes; a few pulp/fantasy outliers (`Xenoengineering`, `Neuromancy Vol. I`, `The Book of Blood`). |
| **Blue — Parallax (`B`)** | 32 | 6 | 16 | 9 | 7 | 0 | Strong mechanical identity; flavor drifts toward generic sci-fi (`Quantum*`, `Singularity*`, `Alien` subtypes) over clinical/archival Parallax lore. |
| **Green — Strain (`G`)** | 35 | 7 | 19 | 9 | 7 | 0 | Strong urban body-horror & survival resonance; zero forest-druid clichés. Lacks Strain's mutual-aid/Nest/Graftkeeper community voice. |
| **Purple — Covenant (`P`)** | 34 | 6 | 17 | 10 | 7 | 0 | **Split identity:** Debt/contract cards fit Covenant lore well (barring `Demon`/`Infernal`); Vampire/Bat/Zombie/Necromancer cluster feels like generic Gothic fantasy. |
| **Red — Ash (`R`)** | 30 | 6 | 11 | 10 | 9 | 0 | Strong tempo/insurgency core, diluted by conventional military/superweapon cards (`Barracks`, `Stormtrooper`, `Troop Carrier`, `Nuclear Blast`, `Doomsday Arsenal`). |
| **Yellow — Aegis (`Y`)** | 32 | 6 | 14 | 10 | 8 | 0 | **Strongest overall alignment** with faction bible (`Security Officer`, `Directorate Headquarters`, `Interdiction`, `Prohibit`). Minor outliers: `Orbital Strike`, `Aegis Prime`, dual `Citadel` Transforms. |
| **Dual-Color (9 pairs)** | 45 (5 ea) | 0 | 17 | 16 | 12 | 0 | `BP` and `PY` are standout OMEN flavor; `GR` has near-duplicate names (`Riotborn`/`Rageborn`); `BY` overuses `Predictive`/`Defense`. |
| **Purple/Red (`PR`)** | **12** | 0 | 6 | 5 | 1 | 0 | **2.4× larger than all other dual pairs**; leans into apocalyptic blood-cult violence (`Mass Execution`, `Doomsday Cultist`, `The Bloodworks`) rather than Lore's strained Ash–Covenant finance/aid dynamic. |
| **TOTAL** | **257** | **31** | **101** | **65** | **55** | **36** | **100% of Units (101/101) follow the 2-subtype `Species/Role` convention.** |

### 2.2 Lore Representation vs. Card-Only Entities

- **Canonical Lore Entities Missing from Cards:**
  - **All 15 Characters (0/15):** Mara Vey, Ilya Sorn, Nadi Rahal, Edda Vale, Sable Korr, Tomas Reed, Selene Voss, Corin Hale, Nera Quill, Rhea Calder, Jax Orin, Mina Sol, Elian Rusk, Hana Saye, Oren Vale.
  - **All 5 Canonical Sites (0/5):** Meridian Annex, Weir Nests, Ninth Ledger House, Cinder Row, Bastion Nine.
  - **All 7 Canonical Events (0/7):** The Unsealing, Meridian Discrepancy, Glass Ward Review, Floodline Evacuation, Unclaimed Vigil, Blackout Assembly, Seventh Gate Closure.
  - **Key Sub-Institutions Missing:** Directorate of Methods, Archive of Discrepancies, Graftkeepers, Trackers, Witnesses, Physicians of the Threshold, Street Assemblies, Salvage Crews, Strike Cells, Relay Network, Containment Command, Internal Assurance.
- **Card-Only Entities & Concepts Absent from `Lore/`:**
  - Named/marquee figures & structures on cards with no lore backing: `Aegis Prime`, `The Iron Citadel`, `Doomsday Arsenal`, `The Bloodworks`, `The Unhallowed`, `The Progenitor`, `The Perfect Organism`, `Oracle of Singularity`, `The Theory of Everything`, `The Final Evolution`, `The Great Offering`, `Total War`, `Absolute Dominion`.
  - Unexplained creature/token populations: `Bat` (referenced by 5 cards: `Ravenous Vampire`, `Vampireling`, `Reanimation Chamber`, `Gravefront Summoner`, `Infernal Accountant`), `Zombie` (2 cards: `Mortuary Reanimator`, `Zombie Amalgam`), `Stormtrooper` (3 cards: `Barracks`, `Troop Carrier`, `Crimson Warmonger`), `Alien` (2 units: `Parallax Entity`, `Singularity Manifestation`), `Demon` (5 units), `Vampire` (2 units).

### 2.3 Mono-Faction Resonance Highlights & Gaps

- **Blue (Parallax — 32 cards):**
  - *Best fits:* `Junior Researcher`, `Cognitive Suppression`, `Predictive Research Lab`, `Experimental Drone` → `Predictive Drone`, `Prediction Terminal`.
  - *Resonance gaps:* `Parallax Entity` (`Alien/Entity`) and `Singularity Manifestation` (`Alien/Anomaly`) contradict `ancient-hidden-reality.md` by codifying anomalies as literal `Alien`s. `Quantum Reactor`, `Quantum Technician` → `Quantum Engineer`, `Reality Architect` → `Reality Shaper`, and `Oracle of Singularity` (`Machine/Oracle`) read as generic sci-fi/cosmic fantasy rather than Parallax's grounded, paranoid observational science. `Neural Ascendant` collides with Strain's canonical **Ascendants**.
- **Green (Primordial Strain — 35 cards):**
  - *Best fits:* `Patient Zero` → `Patient Omega`, `Discarded Specimen` → `Reconstituted Specimen`, `Tissue Transplant`, `Pitborn Bruiser`, `Regenerative Chamber`, `Symbiotic Colony`, `Mutagenic Serum`.
  - *Resonance gaps:* Every card depicts mutation, predation, or laboratory incubation (`Evolutionary Incubator`, `Evolutionary Overseer`, `The Prime Organism`), with zero cards representing Strain's canonical community resilience (Nests, Graftkeepers, Trackers, or unaltered allies like Tomas Reed). `Alpha Predator` → `Apex Predator` (`Beast/Predator`) and `Carrion Feeder` (`Beast/Scavenger`) feel generic wildlife/monster rather than *urban* body horror.
- **Purple (Hollow Covenant — 34 cards):**
  - *Best fits:* `Soul Broker`, `Blood Price`, `Death Warrant`, `Economy of Souls`, `The Endless Funeral`, `The Great Offering`, `Mortuary Artist` (conceptually, though `Soul Sculptor` leans fantasy).
  - *Resonance gaps:* The **Vampire/Bat/Zombie** suite (`Ravenous Vampire`, `Vampireling`, `Zombie Amalgam`, `Deathless Spawn`, `Reanimation Chamber` making Bats) clashes sharply with Covenant's contemporary ledger/mortuary horror. The **Demon/Infernal** suite (`Pact Keeper` → `Exalted Pactkeeper`, `Creditor of Souls`, `The Unhallowed`, `Infernal Accountant`, `Infernal Contract`) prematurely canonizes literal demons/hell, violating `hollow-covenant.md:57` (*"The true nature of any supernatural counterparty remains unresolved"*). `Assassin` → `Deathbringer` is generic RPG nomenclature.
- **Red (Ash Front — 30 cards):**
  - *Best fits:* `Explosive Shot`, `Improvised Demolitions`, `Insurgent Commander`, `Hit Team` → `Veteran Hit Team`, `Scorched Earth`, `War Economy`, `All or Nothing`, `Emergency Reserve`, `Ammunition Cache`.
  - *Resonance gaps:* `Barracks`, `Troop Carrier`, and `Stormtrooper` (3 cards) depict a standardized standing army rather than decentralized Street Assemblies and Salvage Crews (`OMEN_Visual_Aesthetic_Guidelines.md:58` explicitly contrasts Ash's improvised surplus with Aegis's standardized gear). `Nuclear Blast` (*"Deal 10 damage to everything"*) and `Weapons Development Facility` → `Doomsday Arsenal` shatter OMEN's local urban scale. `Shock Raiders` → `Notorious Raiders` use the awkward `Human/Robber` subtype.
- **Yellow (Aegis Directorate — 32 cards):**
  - *Best fits:* `Security Officer` → `Aegis Marshal`, `Shield Technician` → `Barrier Engineer`, `Aegis Commander` → `Aegis High Commander`, `Directorate Headquarters`, `Combat Intelligence Center`, `Defense Network`, `Logistics Coordinator`, `Interdiction`, `Prohibit`, `Forced Withdrawal`, `Barrier Recycling System`, `Absolute Dominion`.
  - *Resonance gaps:* `Orbital Strike` jumps to space-opera warfare; `Aegis Prime` (`Machine/Champion`) sounds like a mecha/Transformers hero rather than an Aegis containment asset; two distinct Transform destinations share the `Citadel` name (`Mobile Fortress` → `Mobile Citadel` and `Citadel Construction Site` → `The Iron Citadel`).

### 2.4 Dual-Color Resonance Highlights (All 10 Pairs)

| Pair | Cards | Flavor Verdict | Standout Cards | Friction / Gaps |
|---|---:|---|---|---|
| **BG** (Parallax/Strain) | 5 | **Strong** | `Synaptic Symbiote`, `Genome Archive`, `Neurogenetic Cultivator` | High overlap with `Evolution*` stem (`Directed Evolution`, `Evolutionary Insight`). |
| **BP** (Parallax/Covenant) | 5 | **Standout** | `Forbidden Autopsy`, `Postmortem Analysis`, `Thanatology Laboratory`, `Mnemonic Reclaimer` | `Mnemonic Reclaimer` uses `Human/Necromancer` subtype (could be `Archivist`/`Forensic`). |
| **BR** (Parallax/Ash) | 5 | **Good** | `Tactical Data Runner`, `Precision Detonation`, `Overclocked Raider` | Missing from `Lore/conflict.md` alliances section. |
| **BY** (Parallax/Aegis) | 5 | **Good** | `Shield Systems Analyst`, `Contingency Matrix` | Repetitive naming (`Predictive Shielding`, `Predictive Defense Grid`, plus Tome `Predictive Defense`). |
| **GP** (Strain/Covenant) | 5 | **Strong** | `Corpse Assimilator`, `Recycled Biomass`, `Ancestral Tissue` | Missing from `Lore/conflict.md` alliances section; `Necrobiotic Reactor` leans sci-fi. |
| **GR** (Strain/Ash) | 5 | **Good** | `Frenzied Mutation`, `Combat Adaptation` | Near-duplicate coined names (`Riotborn Predator` vs. `Rageborn Mutant`) in a 5-card pair; `Berserker` subtype leans fantasy. |
| **GY** (Strain/Aegis) | 5 | **Strong** | `Armored Survivor`, `Reinforced Tissue`, `Reactive Bioarmor` | Missing from `Lore/conflict.md` alliances section. |
| **PR** (Covenant/Ash) | **12** | **Over-weighted & Drifted** | `Desperate Bargain`, `Last Stand`, `Blood Ammunition` | 12 cards vs. 5 for every other pair; `Doomsday Cultist`, `Mass Execution`, `Crimson Warmonger` (spawns `Stormtroopers`), `Gravefront Summoner` (spawns `Bats`) drift into death-cult/army tropes. |
| **PY** (Covenant/Aegis) | 5 | **Standout** | `Fallen Guardian`, `Memorial Ward`, `Funeral Sentinel`, `Final Tribute` | `Reliquary of the Fallen` leans slightly medieval-ecclesiastical. |
| **RY** (Ash/Aegis) | 5 | **Strong** | `Covering Fire`, `Coordinated Barrage`, `Forward Command`, `Vanguard Captain` | Clean tactical synergy; could nod to uneasy Ash–Aegis civic ceasefires. |

---

## Part 3: Aesthetic, Tonal & Convention Consistency Audit

### 3.1 Violations of `OMEN_Visual_Aesthetic_Guidelines.md`

| Category | Flagged Cards / Subtypes | Why It Clashes with OMEN Aesthetic |
|---|---|---|
| **Gothic / Classic Fantasy Creatures** | `Ravenous Vampire` (`Vampire/Predator`), `Vampireling` (`Vampire/Spawn`), `Bat` tokens (5 cards), `Zombie Amalgam` (`Undead/Amalgam`), `Deathless Spawn` (`Undead/Spawn`), `Mortuary Reanimator` (creates `Zombie`s) | Violates *"No generic medieval fantasy default"* and Covenant's grounded contemporary occultism (*"Horror comes from violated boundaries, not spectacular spell effects"*). |
| **Confirmed Literal Demons / Hell** | `Pact Keeper` → `Exalted Pactkeeper`, `Creditor of Souls`, `The Unhallowed`, `Infernal Accountant` (all `Demon` subtype); `Infernal Contract` | Contradicts `ancient-hidden-reality.md` & `hollow-covenant.md` (*"true nature of any supernatural counterparty remains unresolved"*). |
| **Confirmed Literal Aliens / Xeno-Sci-Fi** | `Parallax Entity` (`Alien/Entity`), `Singularity Manifestation` (`Alien/Anomaly`), `Xenoengineering` (Tome) | Contradicts `ancient-hidden-reality.md` (*"not confirmed to be a deity, dimension, species, energy source or single event"*). |
| **Scale-Breaking Superweapons** | `Nuclear Blast` (R), `Orbital Strike` (Y), `Doomsday Arsenal` (R) | Breaks grounded local urban-district stakes (*"apparent supernatural effects remain local, costly and materially consequential"*). |
| **Generic RPG / Pop-Culture Baggage** | `Stormtrooper` (R, 3 cards), `Aegis Prime` (Y), `Assassin` → `Deathbringer` (P), `Art of War` (Tome), `Human/Robber` (`Shock Raiders` / `Notorious Raiders`), `Human/Necromancer` (6 units), `Machine/Oracle` (`Oracle of Singularity`), `Human/Cultist` (`Doomsday Cultist`) | Generic fantasy/sci-fi/pop-culture labels weaken OMEN's distinct contemporary voice. |

### 3.2 Name-Stem Fatigue & Naming Collisions

- **Overused Name Stems across 257 cards:** `Predict*` (8: `Predictive Research Lab`, `Predictive Shielding`, `Predictive Defense Grid`, `Predictive Defense`, `Predictive Drone`, `Principles of Prediction`, `Prediction Terminal`, `Recursive Prediction`), `Evolution*` (7), `Blood*` (7), `Soul*` (6), `War` (6), `Drone` (5), `Cognitive` (5), `Neural` (5), `Combat` (5), `Aegis` (4), `Shield` (4), `Defense` (4), `Mutation` (4), `Citadel` (3).
- **Same-Faction Transform Collision:** Yellow has two distinct Transform destinations named `Citadel`: `Mobile Fortress` → `Mobile Citadel` and `Citadel Construction Site` → `The Iron Citadel`.
- **Cross-Domain Terminology Collision:** `Ascendant` = Green (Strain) faction in `Lore/`, Blue unit (`Neural Ascendant`) and Purple ID (`base.PactAscendant`) in `omen_cards.json`.
- **Near-Duplicate Pairings:** `Riotborn Predator` / `Rageborn Mutant` (both GR); `Neural Overload` / `Spatial Displacement` (both Blue bounce-to-hand / top-of-deck upgrades).

### 3.3 `OMEN_Card_Text_Conventions.md` & Data-Hygiene Findings

| Issue | Affected Cards | Detail |
|---|---|---|
| **Grammar typo (`a allied`)** | `Accelerated Mutation` (G), `Mutagenic Serum` (G) | Text reads `"a allied unit"` instead of `"an allied unit"` (or `"target allied unit"`). |
| **Awkward word order** | `Mass Extinction` (P) | Text reads `"for each enemy destroyed unit"` instead of `"for each destroyed enemy unit"`. |
| **Undefined target term** | `Nuclear Blast` (R) | Text reads `"Deal 10 damage to everything."` — `"everything"` is not a canonical target phrase in `OMEN_Card_Text_Conventions.md` §5 (`"each unit and each player"`). |
| **Title capitalization quirk** | `A Soul for A Soul` (P) | Capitalized second `"A"` mid-title (standard title case: `A Soul for a Soul`). |
| **Legacy internal ID drift (65 cards)** | e.g. `base.Prick` (`Cheap Shot`), `base.DarkPhonebook` (`Anatomy of the Dead`), `base.MysticalMixology` (`The Book of Blood`), `base.OutofCommision` (`Marked for Death`), `base.Ressurrector` (`Mortuary Reanimator`), `base.CorpseGrafter` (`Corpse Assimilator`) | **Do NOT rename `base.*` IDs** (breaks engine/save/deck stability per `AGENTS.md` §5); documented here so future card additions avoid typos or placeholder jokes in permanent IDs. |

---

## Part 4: Prioritized Recommendations (For Explicit User Approval)

> **Authorization Notice:** None of the changes below have been executed. Each item requires explicit user approval before modifying `Lore/`, `Guides/omen_cards.json`, or `Website/`.

### Priority 1 — Quick Canon & Text Fixes (Low Effort, High Clarity)

| ID | Target | Proposed Action | Rationale |
|---|---|---|---|
| **R1.1** | `Lore/factions/parallax.md:17,23` & `parallax-history.md:37` | Remove leftover draft disclaimers (*"draft incident"*, *"awaiting approval"*) in `parallax.md` and add a cross-reference note in `parallax-history.md` noting Dr. Mara Vey's canon status. | Eliminates direct internal canon contradiction within Parallax lore. |
| **R1.2** | `Lore/factions/*.md` (5 files), `Lore/characters/*.md` (15 files), `Lore/ancient-hidden-reality.md:9` | Replace private `chatgpt.com/space/...` links with relative `*-history.md` links; replace hardcoded GitHub URLs in dossiers with `../factions/...`; capitalize `"Rather"` on line 9 of `ancient-hidden-reality.md`. | Fixes broken external references and improves repo portability. |
| **R1.3** | `Lore/characters/edda-vale.md` & `oren-vale.md` | **User decision required:** Either (a) canonize Edda Vale and Oren Vale as estranged relatives across Strain/Aegis (high narrative payoff!), or (b) rename one character's surname to eliminate the collision. | Resolves the only surname collision in the 15-character cast. |
| **R1.4** | `Lore/conflict.md:119-128` | Add the 3 missing dual-color pairs to `## Relationships and temporary alliances`: **Parallax + Ash (B/R)**, **Strain + Covenant (G/P)**, and **Strain + Aegis (G/Y)**. | Achieves 10/10 dual-color parity in the central conflict document. |
| **R1.5** | `Guides/omen_cards.json` (4 cards) | Fix grammar/templating polish: `a allied` → `an allied` (`Accelerated Mutation`, `Mutagenic Serum`), `enemy destroyed unit` → `destroyed enemy unit` (`Mass Extinction`), `A Soul for A Soul` → `A Soul for a Soul`. | Zero mechanical change; aligns text with `OMEN_Card_Text_Conventions.md`. |

### Priority 2 — Lore-to-Card Integration & Character/Location Spotlights (Medium Effort, Highest Impact)

| ID | Target | Proposed Action | Rationale |
|---|---|---|---|
| **R2.1** | Next Card Expansion / Named Cycle | Introduce a **15-card Canonical Character cycle** (3 per faction, e.g., Transform or build-around Units) spotlighting all 15 `Lore/characters/` figures (e.g., *Dr. Mara Vey*, *Edda Vale*, *Mother Selene Voss*, *Rhea Calder*, *Director Elian Rusk*, etc.). | Bridges the 0% lore-to-card gap and gives players recognizable faces for all 5 factions. |
| **R2.2** | Next Card Expansion / Location Assets | Introduce a **5-card Canonical Site Asset cycle** (`Meridian Annex`, `Weir Nests`, `Ninth Ledger House`, `Cinder Row`, `Bastion Nine`) and/or a **5-card Historical Incident Action cycle** (`Glass Ward Review`, `Floodline Evacuation`, `Unclaimed Vigil`, `Blackout Assembly`, `Seventh Gate Closure`). | Anchors gameplay in OMEN's established urban geography and history. |
| **R2.3** | Future `Lore/` Expansion | Add a short canonical worldbuilding note defining how **Tomes**, **Knowledge**, and **Essence** are understood diegetically (e.g., field manuals/dossiers, institutional insight/clearance, and operational capacity/anomalous energy), plus flesh out unique `Defensive pattern` and `Voice guidance` fields in the 15 character dossiers and complete the cross-faction counterpart web for Selene Voss, Nera Quill, and Jax Orin. | Grounds card mechanics in setting fiction and removes dossier template repetition. |

### Priority 3 — Aesthetic & Naming Refinements for Existing Cards (Requires User Sign-Off + Art Check)

| ID | Target | Proposed Action | Rationale |
|---|---|---|---|
| **R3.1** | Gothic / Demon / Alien Subtype Re-theming (Purple & Blue) | Consider re-skinning the most off-setting fantasy/sci-fi holdovers (keeping `base.*` IDs and mechanics identical): e.g., `Demon` → `Entity`/`Patron`/`Vessel` (or `Aberration`), `Alien` → `Anomaly`/`Aberration`, `Vampire`/`Bat` → grounded Covenant hematology/threshold horror (or explicitly canonize blood-parasite anomalies in `Lore/`), `Xenoengineering` → `Anomalous Engineering`, `Infernal Contract` → `Binding Contract`, `Infernal Accountant` → `Threshold Accountant`. | Aligns the card database with `OMEN_Visual_Aesthetic_Guidelines.md` and `ancient-hidden-reality.md`'s unresolved-metaphysics rule. |
| **R3.2** | Scale & Military-Trope Adjustments (Red & Yellow) | Re-flavor `Stormtrooper` → `Shock Trooper` / `Strike Militant`, `Barracks` → `Safehouse Garrison` / `Staging Depot`, `Nuclear Blast` → `Catastrophic Detonation` / `Grid Meltdown` (and clarify `"each unit and each player"`), `Orbital Strike` → `Perimeter Purge` / `Aegis Bombardment`, `Aegis Prime` → `Aegis Warden Unit` / `Bastion Colossus`, `Mobile Citadel` → `Mobile Bastion` (or `Armored Redoubt`) to avoid colliding with `The Iron Citadel`. | Restores local urban-district scale and sharpens Ash (insurgency) vs. Aegis (standardized security) contrast. |
| **R3.3** | Terminology & Stem De-duplication | Rename `Neural Ascendant` (Blue) → `Neural Savant` / `Cognitive Apex` to eliminate collision with Strain's **Ascendants**; differentiate `Riotborn Predator` / `Rageborn Mutant` (GR) and `Human/Robber` → `Human/Raider` or `Human/Scavenger`; diversify future Blue/Green/Purple card names away from `Predict*`, `Evolution*`, `Blood*`, and `Soul*`. | Improves card memorability and removes cross-faction lore/card terminology clashes. |
| **R3.4** | Dual-Color Expansion Parity (`Guides/multicolor_design_ideas.md`) | When expanding dual-color cards, prioritize the 9 five-card pairs (especially `B/R`, `G/P`, `G/Y`, `B/G`, `G/R`) before adding more `PR` (already 12 cards), and ensure future `PR` cards reflect Lore's Ash–Covenant emergency-aid/debt tension rather than purely apocalyptic blood cults. | Balances faction-pair representation and brings `PR` flavor back in line with canon. |
