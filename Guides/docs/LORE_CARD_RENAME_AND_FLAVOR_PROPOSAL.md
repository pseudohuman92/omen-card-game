# OMEN-LORE-006 — Card Rename, Subtype & Flavor-Text Proposal (Phase 1 Design Gate)

- **Goal:** `OMEN-LORE-006` (*Rename cards and adjust their subtypes to be more lore-accurate. Give them flavor text to be displayed on right-click modal.*)
- **Status:** **Phase 1 Proposal — Awaiting Explicit User Sign-Off** (Zero edits made to `Guides/omen_cards.json`, `Server/`, `Client/`, `Card Art/`, or `Website/`.)
- **Canon Authority:** `Lore/glossary.md` (`OMEN-LORE-005`), `Lore/world/entity-taxonomy.md`, `Lore/factions/subfactions-and-doctrines.md`, `Lore/factions/dual-faction-borderlands.md`, `Lore/timeline/incidents-and-chronology.md`, `Lore/characters/relationships-and-arcs.md`, and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.
- **Audit Coverage:** **257 / 257** cards in `Guides/omen_cards.json` (100%).

---

## 1. Executive Summary

| Audit Dimension | Count | Notes |
| --- | --- | --- |
| **Total Cards Audited** | **257** | 100% of `Guides/omen_cards.json` (mono-faction, dual-faction, colorless/Tomes, generated-only forms). |
| **Proposed Display-Name Renames** | **24** | All stable `base.*` card IDs preserved verbatim. Eliminates generic placeholders, pulp/sci-fi clichés, and Aegis sovereign-state language while preserving all canonical supernatural/occult/sci-fi terminology. |
| **Proposed Subtype Adjustments** | **11** | All 11 use existing canonical `CardSubtype` values with **zero mechanical breakage** in `Server/`. Includes a JSON/Java parity note on `Zombie Amalgam` and an optional `Drone` subtype question. |
| **Dark Low Fantasy Flavor Texts** | **257 / 257** | Concise 1–2 sentence in-world flavor texts grounded in canonical sites, incidents, sub-factions, borderlands, and characters. |

### Standing Guardrails Verified Across All 257 Entries
1. **Stable IDs Preserved:** Zero `base.*` card IDs are changed.
2. **Supernatural & Sci-Fi Canon Preserved:** `Demon`, `Vampire`, `Alien`, `Necromancer`, `Undead`, `Mutant`, `Chimera`, `Machine`, `Quantum Reactor`, `Orbital Strike`, `Singularity Manifestation`, and `Parallax Entity` remain grounded in Dark Low Fantasy physicality and institutional cost.
3. **Aegis Directorate Consortium Framing:** Zero sovereign/nation/kingdom/empire/state/throne/crown/regime wording anywhere in Aegis names or flavor text.
4. **Edda Vale & Oren Vale:** Preserved strictly as estranged relatives across Strain (`{G}`) and Aegis (`{Y}`).
5. **Retired Keywords:** Zero mechanical references to retired `Research` or `Graft` keywords (`Graftkeeper` and surgical *grafts* appear strictly as Strain narrative roles/practices).

---

## 2. Proposed Card Display-Name Renames (24 Cards)

All 24 renames preserve the underlying `base.*` card ID. Cards whose display names are already lore-accurate or explicitly cited in `Lore/` / `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (233 cards) are left untouched to avoid unnecessary churn.

| Stable ID (Preserved) | Faction | Current Display Name | Proposed Display Name | Linked Rules-Text / Art Impact | Canon Rationale |
| --- | --- | --- | --- | --- | --- |
| `base.AcceleratedLearning` | `{B}` | Accelerated Learning | **Accelerated Calibration** | `Card Art/` `git mv` | Replaces generic RPG phrasing with Parallax clinical-observational register (`glossary.md` §3). |
| `base.JuniorResearcher` | `{B}` | Junior Researcher | **Field Observer** | `Card Art/` `git mv` | Grounds the card in Parallax's Paired-Observer Calibration doctrine (`subfactions-and-doctrines.md`). |
| `base.TheTheoryofEverything` | `{B}` | The Theory of Everything | **The Unified Theorem** | `Card Art/` `git mv` | Replaces pop-science cliché with stark Parallax observational weight. |
| `base.MutationCatalyst` | `{G}` | Mutation Inducer | **Strain Graftkeeper** | `Card Art/` `git mv` | Anchors a `{G}` Human Scientist support unit in Strain's canonical surgical role (`subfactions-and-doctrines.md`). |
| `base.EvolutionaryOverseer` | `{G}` | Evolutionary Overseer | **Ascendant Cultivator** | `Card Art/` `git mv` | Moves "Overseer" out of Strain (an Aegis/Covenant institutional title) into Sable Korr's Ascendant tendency. |
| `base.Assassin` | `{P}` | Assassin | **Threshold Assassin** | `Card Art/` `git mv` | Replaces bare generic class name with Covenant Threshold identity. |
| `base.Deathbringer` | `{P}` | Deathbringer | **Sworn Executioner** | `Card Art/` `git mv`; updates `base.Assassin` Transform text | Replaces generic high-fantasy villain title with Covenant legal-occult finality. |
| `base.Contagion` | `{P}` | Mass Extinction | **Final Foreclosure** | `Card Art/` `git mv` | `Mass Extinction` reads as Strain/sci-fi bio-disaster; `Final Foreclosure` fits Covenant's debt/ledger wipe. |
| `base.OutofCommision` | `{P}` | Marked for Death | **Foreclosure Mark** | `Card Art/` `git mv` | Replaces action-movie idiom with Covenant contractual dread. |
| `base.Stormtrooper` | `{R}` | Stormtrooper | **Cinder Militant** | `Card Art/` `git mv`; updates token name in `base.Barracks`, `base.DeploymentTruck`, `base.CrimsonWarmonger` | Eliminates pulp/imperial association; grounds Ash's core infantry token in *Cinder Row*. |
| `base.AmmoFactory` | `{R}` | Ammo Factory | **Salvage Ordnance Shop** | `Card Art/` `git mv` | Replaces generic factory name with Ash's cooperative Salvage Crew workshops (`subfactions-and-doctrines.md`). |
| `base.Barracks` | `{R}` | Barracks | **Strike Cell Safehouse** | `Card Art/` `git mv`; updates token text to `Cinder Militant` | Ash is an insurgent network of Street Assemblies and Strike Cells, not a standing army with barracks. |
| `base.HitTeam` | `{R}` | Hit Team | **Breach Cell** | `Card Art/` `git mv`; updates Transform text to `Veteran Breach Cell` | Replaces generic crime-thriller phrasing with canonical Ash Strike Cell language. |
| `base.VeteranHitTeam` | `{R}` | Veteran Hit Team | **Veteran Breach Cell** | `Card Art/` `git mv` | Pair consistency with `base.HitTeam`. |
| `base.FireAtWill` | `{R}` | Firing Line | **Barricade Volley** | `Card Art/` `git mv` | Replaces generic military command with Ash street-barricade kinetics. |
| `base.NuclearBlast` | `{R}` | Nuclear Blast | **Alchemical Cataclysm** | `Card Art/` `git mv` | Aligns Ash's 10-damage board wipe with Dark Low Fantasy arcane-industrial ordnance (`OMEN_Visual_Aesthetic_Guidelines.md` §4.4). |
| `base.EmergencyOverdrive` | `{R}` | Emergency Reserve | **Overdrawn Grid** | `Card Art/` `git mv` | Replaces generic finance/military phrase with Ash's tapped-substation salvage imagery. |
| `base.BorrowedVictory` | `{R}` | All or Nothing | **Burn the Barricades** | `Card Art/` `git mv` | Replaces generic idiom with defiant Ash insurgent voice. |
| `base.WeaponsDevelopmentFacility` | `{R}` | Weapons Development Facility | **Clandestine Ordnance Shop** | `Card Art/` `git mv` | Corporate R&D phrasing belongs to Aegis/Parallax; Ash builds weapons in hidden cooperative shops. |
| `base.TotalWar` | `{R}` | Total War | **Total Insurrection** | `Card Art/` `git mv` | Grounded in Ash's street-uprising identity rather than state-on-state warfare. |
| `base.OptimalPrimo` | `{Y}` | Aegis Prime | **Directorate Apex Rig** | `Card Art/` `git mv` | Eliminates pop-sci-fi naming while preserving Aegis's monolithic containment-automaton identity. |
| `base.Prohibit` | `{Y}` | Prohibit | **Exclusion Order** | `Card Art/` `git mv` | Directly invokes Aegis's canonical indefinite exclusion directives (`subfactions-and-doctrines.md`). |
| `base.AegisHighCommander` | `{Y}` | Aegis High Commander | **Aegis Sector Director** | `Card Art/` `git mv`; updates `base.AegisCommander` Transform text | Replaces feudal/military-regime rank with private-consortium executive command framing. |
| `base.AbsoluteDominion` | `{Y}` | Absolute Dominion | **Total Containment Mandate** | `Card Art/` `git mv` | **Guardrail fix:** Removes sovereign/imperial "Dominion" language from Aegis's alternate-victory Asset. |

*(Optional Colorless Tome Polish — **not** counted in the 24 above unless approved as an extended batch: `base.Prick` `Cheap Shot` → `Opportunistic Shot`, `base.ArtofWar` `Art of War` → `Manual of Asymmetric Strikes`, `base.JustWar` `Just War` → `Rules of Engagement`, `base.EternalLaw` `Eternal Law` → `Codex of Sworn Duty`, `base.HorrorsinBattle` `Horrors in Battle` → `Dossier of Attrition`, `base.MysticalMixology` `The Book of Blood` → `The Oxblood Ledger`. Flagged in Section 5 for user choice.)*

---

## 3. Proposed Subtype Adjustments (11 Units) & Mechanical-Impact Verification

### 3.1 Mechanical-Impact Audit (`Server/` & `Guides/omen_cards.json`)
A full codebase scan of `hasSubtype(` across `Server/src/` and rules-text subtype mentions across `Guides/omen_cards.json` confirms:
- **Only two token subtypes are mechanically checked by production cards:** `CardSubtype.Bat` (`InfernalAccountant.java`, `Reanimator.java`) and `CardSubtype.Zombie` (`Ressurrector.java`).
- **Zero catalog Unit subtypes** among the 11 proposed adjustments below are referenced by any production trigger, targeting filter, or rules-text condition.
- **Existing JSON-vs-Server Parity Note (`base.ZombieAmalgam`):** `Guides/omen_cards.json` lists `["Undead", "Amalgam"]`, while `Server/` (`OmenCards001CombatAndGraveyardRegressionTest.java`) also asserts `CardSubtype.Zombie` on `ZombieAmalgam` so `Ressurrector` excludes it. Preserve `Zombie` in `Server/` (or mirror it in JSON in Phase 2) — do **not** remove `Zombie` from `ZombieAmalgam.java`.
- **Optional `Drone` Enum Question:** Four units (`Experimental Drone`, `Predictive Drone`, `Guardian Drone`, `Recon Drone`, `Warhead Drone` — 5 total) are unmanned `Machine` drones. The table below keeps all 11 adjustments strictly inside the existing 58 `CardSubtype` enum values; if desired in Phase 2, `Drone` (`glossary.md` §2.4) can be added as an additive `CardSubtype`.

### 3.2 Proposed Subtype Adjustments (11 Units)

| Stable ID | Display Name | Faction | Current Subtypes | Proposed Subtypes | Mechanical Impact | Rationale |
| --- | --- | --- | --- | --- | --- | --- |
| `base.ExperimentalDrone` | Experimental Drone | `{B}` | `Machine, Researcher` | **`Machine, Experiment`** | None | An unmanned telemetry rig is a prototype subject, not a human researcher. |
| `base.PredictiveDrone` | Predictive Drone | `{B}` | `Machine, Researcher` | **`Machine, Analyst`** | None | Reflects its autonomous `Forecast` telemetry role after transforming. |
| `base.QuantumEngineer` | Quantum Engineer | `{B}` | `Human, Technician` | **`Human, Engineer`** | None | Aligns transformed form with its display name (`Quantum Technician` → `Quantum Engineer`). |
| `base.Bonebreaker` | Bonebreaker | `{G}` | `Mutant, Enforcer` | **`Mutant, Brawler`** | None | `Enforcer` is an Aegis/Covenant institutional role (`glossary.md` §2.3); `Brawler` matches Strain's pit-fighter profile. |
| `base.MnemonicReclaimer` | Mnemonic Reclaimer | `{B}{P}` | `Human, Necromancer` | **`Human, Reclaimer`** | None | `glossary.md` §2.2 explicitly defines `Reclaimer` around `Mnemonic Reclaimer`. |
| `base.ShieldSystemsAnalyst` | Shield Systems Analyst | `{B}{Y}` | `Human, Engineer` | **`Human, Analyst`** | None | Aligns subtype with display name and `{B}{Y}` predictive-modeling role. |
| `base.RiotbornPredator` | Riotborn Predator | `{G}{R}` | `Mutant, Berserker` | **`Mutant, Predator`** | None | Aligns subtype with display name (`glossary.md` §2.3 cites feral mutants under `Predator`). |
| `base.GravefrontRecruiter` | Gravefront Summoner | `{P}{R}` | `Human, Recruiter` | **`Human, Occultist`** | None | Matches its `{P}{R}` ritual-summoning rules text (creating Bats when `Blitz` units die). |
| `base.BlitzRobbers` | Shock Raiders | `{R}` | `Human, Robber` | **`Human, Raider`** | None | Consolidates legacy `Robber` holdover into canonical `Raider` subtype. |
| `base.NotoriousRaiders` | Notorious Raiders | `{R}` | `Human, Robber` | **`Human, Raider`** | None | Pair consistency with `base.BlitzRobbers`; retires redundant `Robber` subtype. |
| `base.AirBlaster` | Guardian Drone | `{Y}` | `Machine, Artillerist` | **`Machine, Guardian`** | None | Matches display name and Aegis defensive drone role (`AirBlaster` was a legacy ID). |
| `base.SecurityOfficer` *(note: 12th optional)* | Security Officer | `{Y}` | `Human, Guardian` | *(Keep `Human, Guardian` OR `Human, Officer`)* | None | Flagged as optional in Section 5; keeping the core table at **11** clear fixes (or **12** if `Security Officer` → `Human, Officer` is included). |

*(Exact core count: **11** proposed subtype adjustments; **12** if optional `Security Officer` is included.)*

---

## 4. Complete Dark Low Fantasy Flavor-Text Catalog (All 257 Cards)

*Conventions: 1–2 sentences per card; concrete, weathered Dark Low Fantasy voice; proposed display names shown as `Proposed Name (was: Old Name)` where applicable.*

### 4.1 Parallax Institute (`{B}` — 32 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.AbsoluteUnderstanding` | Absolute Understanding | *When all three clocks in Meridian Annex finally agreed, Dr. Mara Vey ordered the room sealed before anyone could read the printout.* |
| `base.AcceleratedLearning` | Accelerated Calibration *(was: Accelerated Learning)* | *First-year observers learn to trust the oscilloscope before their own eyes; second-year observers learn to doubt both.* |
| `base.CognitiveOverseer` | Cognitive Director | *"File the contradiction verbatim. An edited anomaly is merely a lie with cleaner margins."* —Dr. Mara Vey |
| `base.EnergyConversion` | Cognitive Transduction | *Every recorded discrepancy leaves a measurable charge in the glass—enough to run a ward if you don't mind what it illuminates.* |
| `base.ExperimentalBreakthrough` | Experimental Breakthrough | *The quartz lens cracked down the center, and both halves reflected a room no one on the floor had ever built.* |
| `base.ExperimentalDrone` | Experimental Drone | *Built from salvaged aluminum and exposed fiber-optics, it flies into breach wards where human memory refuses to hold.* |
| `base.JuniorResearcher` | Field Observer *(was: Junior Researcher)* | *Paired-observer rule one: log what you saw behind the frosted glass before your partner speaks a single word.* |
| `base.KnowledgeHarvester` | Cognitive Converter | *She transcribes incompatible witness statements until the static between them hums with usable current.* |
| `base.KnowledgeOverload` | Neural Overload | *A mortal mind can endure a frightening fact; it breaks when forced to hold two mutually exclusive facts at once.* |
| `base.NeuralAnalyst` | Neural Analyst | *His nose bleeds every time the probability tree forks, yet he refuses to step back from the terminal.* |
| `base.ParallaxEntity` | Parallax Entity | *No camera in the Annex captures the same silhouette twice, yet every frame shows it standing closer to the observation glass.* |
| `base.QuantumReactor` | Quantum Reactor | *It draws no fuel from the municipal grid—only from the narrow margin where three synchronized instruments disagree.* |
| `base.QuantumTechnician` | Quantum Technician | *Calibrating an arcane-optical core requires steady hands, insulated gloves, and a willingness to ignore the whisper in the copper coils.* |
| `base.RealityArchitect` | Reality Architect | *He does not bend the world by force; he locates the hairline seam where measurement already failed and widens it.* |
| `base.ResearchLaboratory` | Predictive Research Lab | *Fluorescent tubes buzz at 6500K over three wall clocks that have not agreed since the Meridian Discrepancy.* |
| `base.NeuralShutdown` | Neural Shutdown | *A single calibrated pulse across the optical nerve leaves the target standing upright, unable to remember the step it was about to take.* |
| `base.CognitiveSuppression` | Cognitive Suppression | *The Containment Secretariat calls it "sensory dampening." Former clinical participants like Nadi Rahal call it a cage without bars.* |
| `base.CalculatedErasure` | Spatial Displacement | *The intruder was not destroyed—merely filed six seconds earlier in a corridor that no longer connects to this door.* |
| `base.RealityRejection` | Reality Rejection | *When the Methods Council declares an entity statistically impossible, the ward's refractive lenses enforce the ruling.* |
| `base.PhaseInterceptor` | Phase Disruptor | *Its glass emitter bends incoming momentum into an adjacent reflection, leaving security teams swinging at cold air.* |
| `base.SingularityManifestation` | Singularity Manifestation | *Cold cyan fractures spider-webbed across the concrete floor, and something geometric stepped through without casting a shadow.* |
| `base.PredictionTerminal` | Prediction Terminal | *Thermal paper spools onto the tile all night, listing contingencies for incidents that have not yet been reported.* |
| `base.NeuralAscendant` | Neural Savant | *She stopped sleeping after the Glass Ward Review; her waking mind now tracks three divergent afternoons at once.* |
| `base.PredictiveDrone` | Predictive Drone | *Its lenses rotate toward the doorway four seconds before the latch clicks.* |
| `base.QuantumEngineer` | Quantum Engineer | *"The coils aren't leaking Essence," he muttered, wiping frost from the housing. "They're borrowing it from Tuesday."* |
| `base.RealityShaper` | Reality Shaper | *Once an observer learns to edit the margin of error, the margin begins obeying without being asked.* |
| `base.ProbabilityEngine` | Probability Engine | *Brass relays and etched quartz prisms calculate every outcome the Directorate of Methods refuses to publish.* |
| `base.OracleofSingularity` | Oracle of Singularity | *Built to model anomalies, it quietly crossed the threshold and became the only witness left in the room.* |
| `base.RecursivePrediction` | Recursive Prediction | *Discard the impossible futures and the remaining ones pay for themselves.* |
| `base.NeuralCollective` | Neural Collective | *Twelve paired observers wired to one discrepancy log—each sworn never to ask whose memory just surfaced on the screen.* |
| `base.SingularityProtocol` | Singularity Protocol | *Authorized only when passive telemetry fails and the Methods Council decides an anomaly must be provoked to be measured.* |
| `base.TheTheoryofEverything` | The Unified Theorem *(was: The Theory of Everything)* | *"Record what cannot agree long enough, and the contradictions stop fighting—they snap into a single, terrifying grammar."* —Ilya Sorn |

### 4.2 Primordial Strain (`{G}` — 35 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.AcceleratedMutation` | Accelerated Mutation | *In the Weir Nests, a wound that refuses to close is given bone-graft, damp gauze, and permission to grow back meaner.* |
| `base.AlphaPredator` | Alpha Predator | *Canal runoff turned a stray hound into a silent, wet-pelted hunter that knows every blind spot of an Aegis floodlight.* |
| `base.Bonebreaker` | Bonebreaker | *Scar-thickened knuckles and calcified forearms—proof that a quarantine baton breaks long before a Nest defender does.* |
| `base.CarrionFeeder` | Carrion Feeder | *Nothing goes to waste along the flooded factory margins; the scavengers clear the culverts before the drones can sample them.* |
| `base.DiscardedSpecimen` | Discarded Specimen | *Left outside a sealed clinical ward with a numbered plastic band still cutting into its wrist.* |
| `base.ExperimentalSerum` | Mutagenic Serum | *Edda Vale locks the harsher vials behind iron; Sable Korr's cells pass them out before a raid.* |
| `base.FleshHarvester` | Flesh Harvester | *Even the fallen keep the Nest alive—viable marrow and intact grafts are salvaged before the canal mist settles.* |
| `base.FleshboundColossus` | Fleshbound Colossus | *Three factory girders bent around its ribcage like splint-wire as it hauled itself out of the drainage pit.* |
| `base.MutationCatalyst` | Strain Graftkeeper *(was: Mutation Inducer)* | *She names every scar aloud and waits for verbal consent before the first staple bites home.* |
| `base.PatientZero` | Patient Zero | *The Floodline Evacuation report listed him as a biohazard; the Weir Nests list him as the man who held the sluice gate open.* |
| `base.PitbornBruiser` | Pitborn Bruiser | *Every bruise hardens into ridge-cartilage; every knockdown teaches his ribs a sturdier angle.* |
| `base.RapidRegenerator` | Regenerative Mutant | *Steam rises off her torn jacket as the laceration knits shut in wet, uneven seams.* |
| `base.ThePrimeOrganism` | The Prime Organism | *No clinic engineered it—only decades of industrial runoff, desperate grafts, and a refusal to die quietly.* |
| `base.TissueTransplant` | Tissue Transplant | *"No body is owed to anyone," Edda Vale says, wiping surgical steel, "which means we mend our own."* |
| `base.UnstableChimera` | Unstable Chimera | *Its mismatched limbs outgrow its heart by the hour, tearing through canvas bracing in agonizing bursts of strength.* |
| `base.PredatoryInstinct` | Predatory Instinct | *In the overgrown culverts, hesitation is a luxury reserved for people behind Aegis concrete.* |
| `base.SavagePounce` | Savage Pounce | *Wet claws scrape rusted iron once—then the patrol lamp drops into the dark water.* |
| `base.NaturalSelection` | Natural Selection | *Containment walls only delay the audit; in the canal ruins, the heavier silhouette keeps the corridor.* |
| `base.ApexPredation` | Apex Predation | *Two perimeter guards opened fire at once and succeeded only in feeding the thing that stepped out of the mist.* |
| `base.GeneticMemory` | Genetic Reconstruction | *Even after the Floodline records vanished, the survivors' marrow remembered every toxin the water carried.* |
| `base.SurvivaloftheFittest` | Survival of the Fittest | *"We didn't choose adaptation out of vanity," Tomas Reed told the outsider. "We chose it over being sealed in the dark."* |
| `base.RegenerativeChamber` | Regenerative Chamber | *Plastic tarps, salvaged heat lamps, and humid moss—crude by hospital standards, yet it brings back bodies Aegis wrote off.* |
| `base.EvolutionaryCrucible` | Evolutionary Crucible | *Under the broken clerestory skylights of the Weir Nests, Ascendant trainees test how much trauma a frame can turn into armour.* |
| `base.IncubationPod` | Incubation Pod | *Warm condensation beads inside the repurposed industrial vat while stitched tissue knits in the quiet dark.* |
| `base.RecoveredAberration` | Reconstituted Specimen | *The ward tag finally snapped off when its second shoulder-plate pushed through the sutures.* |
| `base.ThePerfectOrganism` | The Perfect Organism | *Every scar it ever carried has fused into living armour, towering above the concrete pilings in silent defiance.* |
| `base.PatientOmega` | Patient Omega | *They sealed the floodgates to erase him; he walked back through the concrete wearing the storm's own resilience.* |
| `base.ApexPredator` | Apex Predator | *Even the Ash Salvage Crews leave meat on the canal steps and take the long bridge home.* |
| `base.ImmortalMutant` | Undying Mutant | *Bullets leave pale dimples that close before the brass hits the wet floor.* |
| `base.EvolutionaryIncubator` | Evolutionary Incubator | *Sable Korr calls it insurance against extinction; Edda Vale calls it the line no clinic should ever cross.* |
| `base.TheProgenitor` | The Progenitor | *When the vat glass shattered, the entire machine-shop roof groaned under a silhouette no anatomy chart could name.* |
| `base.SymbioticColony` | Symbiotic Colony | *Mycelial threads cross the wet concrete between cots, carrying fever-heat and immune resilience from the strong to the wounded.* |
| `base.EvolutionaryOverseer` | Ascendant Cultivator *(was: Evolutionary Overseer)* | *"Comfort is a slower quarantine," Sable Korr warns the Nests. "Change now, or be catalogued later."* |
| `base.LivingEcosystem` | Living Ecosystem | *Moss splits the rebar, vines choke the floodlight pylons, and the ruined factory breathes again on Strain's terms.* |
| `base.TheFinalEvolution` | The Final Evolution | *When three reshaped titans stand unbroken beneath the open sky, no charter or concrete wall can claim the city's flesh again.* |

### 4.3 Hollow Covenant (`{P}` — 34 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.ASoulforASoul` | A Soul for A Soul | *The Witness does not weigh innocence or guilt—only whether both columns of the oxblood ledger balance.* |
| `base.Assassin` | Threshold Assassin *(was: Assassin)* | *He carries a wax-sealed warrant in his coat pocket and a scalpel clean enough for a mortuary table.* |
| `base.BloodPrice` | Blood Price | *Every foreknowledge clause in the Ninth Ledger House is paid in living pulse before the page is turned.* |
| `base.Contagion` | Final Foreclosure *(was: Mass Extinction)* | *When a Patron House calls in every defaulted seal at once, the room empties in silence and cold wax.* |
| `base.EternalSpawn` | Deathless Spawn | *You can break its ribs and burn its coat, yet the Threshold clause brings it back to the alley by midnight.* |
| `base.InfuseLife` | Blood Communion | *A willing vessel pours its last warmth into the cup, and the circle's candle flames lean inward.* |
| `base.Necropainter` | Mortuary Artist | *She works by a single 2200K taper, tracing violet-black ink along embalmed veins until the ledger accepts the likeness.* |
| `base.OutofCommision` | Foreclosure Mark *(was: Marked for Death)* | *A thumbprint of plum sealing wax on a doorframe means the Patron House has stopped accepting extensions.* |
| `base.RavenousVampire` | Ravenous Vampire | *Behind the parlor drapes of an old Patron House, aristocratic stillness lasts only until living blood-heat crosses the threshold.* |
| `base.Reanimator` | Reanimation Chamber | *Formaldehyde, brass toe-tags, and whispered clauses—nothing dies inside a Covenant vault without leaving a winged receipt.* |
| `base.Ressurrector` | Mortuary Reanimator | *Dr. Corin Hale insists on verifying every restored patient's name; lesser Physicians merely check that the corpse still stands.* |
| `base.SiphonLife` | Siphon Life | *A dry cough, a sudden chill across the collar, and two years of vitality quietly transfer to the creditor's column.* |
| `base.Vampireling` | Vampireling | *Starved fledglings cling to condemned subway arches, waiting for an Aegis patrol to stray beyond the floodlights.* |
| `base.ZombieAmalgam` | Zombie Amalgam | *Stitched from unclaimed mortuary drawers after the Unclaimed Vigil, it lurches forward on three separate debts.* |
| `base.GraveRetrieval` | Grave Retrieval | *The Ninth Ledger House never truly loses an asset; it simply charges interest to pull the drawer open again.* |
| `base.SoulArchivist` | Soul Archivist | *Nera Quill keeps duplicate books in separate vaults—and still cannot explain the entry opened in her name before she was born.* |
| `base.GreaterSacrifice` | Rite of Revelation | *Mother Selene Voss recites the clause without flinching; the heavier the offering, the clearer the Threshold speaks.* |
| `base.InfernalContract` | Infernal Contract | *"Read every syllable aloud," the Witness reminded him. "The entity on the other side of the seal certainly will."* |
| `base.SoulBroker` | Soul Broker | *He buys distressed hospital debt at a discount and collects in favours no municipal court recognizes.* |
| `base.DeathWarrant` | Death Warrant | *Signed in duplicate, stamped in dried crimson wax, and served without appeal.* |
| `base.ForbiddenResurrection` | Forbidden Resurrection | *The dead walk out of the mortuary wearing their own coats—yet never quite matching the signature on file.* |
| `base.PactKeeper` | Pact Keeper | *A gaunt silhouette draped in tarnished silver, patiently waiting for the contractor to misread a single clause.* |
| `base.CreditorofSouls` | Creditor of Souls | *Candle flames bend toward its coat hem as it tallies arrears that outlived three generations of borrowers.* |
| `base.BoneAltar` | Bone Altar | *Dry bleached ribs set into cellar stone, polished smooth by decades of sworn witnesses laying down their tokens.* |
| `base.PactAscendant` | Exalted Pactkeeper | *Once six ledgers close in its favor, the demon no longer waits behind the wax seal—it chairs the table.* |
| `base.Deathbringer` | Sworn Executioner *(was: Deathbringer)* | *Two sealed contracts fulfilled without a stray drop of ink earned him the brass key to the inner vault.* |
| `base.SoulPainter` | Soul Sculptor | *Her brush no longer paints the dead; it rearranges what remains of them into testimony the living cannot refute.* |
| `base.KeeperoftheDead` | Keeper of the Dead | *"A promise survives its speaker," she murmurs, unlocking a brass drawer whose tag predates the hospital above.* |
| `base.AltarofAscension` | Altar of Ascension | *Three nights of sworn offerings warm the cold stone until something older than the city answers the knock.* |
| `base.TheUnhallowed` | The Unhallowed | *Even Mother Selene Voss closes the ledger when it enters the room; its contract was written before ink had a name.* |
| `base.EconomyofSouls` | Economy of Souls | *Every bereavement in the grey-zone tenements feeds a quiet clearinghouse beneath the commuter tracks.* |
| `base.InfernalAccountant` | Infernal Accountant | *Its tarnished abacus clicks in the dark, converting every overdue Essence mark into a fresh swarm beneath the eaves.* |
| `base.TheEndlessFuneral` | The Endless Funeral | *Three vigils, three sealed receipts, and the casket lid slides back as if the burial were merely a recess.* |
| `base.TheGreatOffering` | The Great Offering | *Twenty sworn witnesses laid their brass keys upon the vault table—and the Threshold opened wide enough to swallow the block.* |

### 4.4 Ash Front (`{R}` — 30 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.AmmoFactory` | Salvage Ordnance Shop *(was: Ammo Factory)* | *Half the Cinder Row machine shop welds clinic generators; the other half packs cordite shells before curfew.* |
| `base.Barracks` | Strike Cell Safehouse *(was: Barracks)* | *Chalked mandate schedules cover the soot-stained brick—every fighter inside can be recalled by the Street Assembly before dawn.* |
| `base.BlitzRobbers` | Shock Raiders | *Bolt-cutters, flare smoke, and ninety seconds to clear a consortium supply van before the amber beacons lock down the street.* |
| `base.DeploymentTruck` | Troop Carrier | *Welded scrap steel over a scavenged municipal chassis, built to smash one concrete barricade and dump a Strike Cell into the breach.* |
| `base.ExplosiveShot` | Explosive Shot | *Taped detonators and salvaged alchemical primer—ugly to look at, impossible to ignore.* |
| `base.FireAtWill` | Barricade Volley *(was: Firing Line)* | *"Nothing built above us without us!" echoed down Cinder Row as every rooftop muzzle flashed at once.* |
| `base.FlameStrike` | Incendiary Strike | *The fiercer the district's fury, the hotter the alchemical mixture burns through composite plating.* |
| `base.FlameSweep` | Scorched Earth | *Jax Orin lit the fuel trench himself; Mina Sol spent the next assembly demanding his mandate be revoked.* |
| `base.HitTeam` | Breach Cell *(was: Hit Team)* | *Gas masks, spoofed maintenance badges, and a thirty-minute assembly mandate to crack the perimeter.* |
| `base.NuclearBlast` | Alchemical Cataclysm *(was: Nuclear Blast)* | *When an insurgent cell overloads an arcane-industrial core beneath a contested block, neither side keeps the street.* |
| `base.Prefire` | Incendiary Doctrine | *Every breach begins with shrapnel and flare smoke—never let a containment grid settle into symmetry.* |
| `base.PuncturingRounds` | Puncturing Rounds | *Hand-lathed tungsten cores scavenged from ruined factory presses, milled specifically for Aegis ceramic vests.* |
| `base.Stormtrooper` | Cinder Militant *(was: Stormtrooper)* | *Mismatched surplus webbing, soot on the cheekbones, and a live primer pinned to the jacket in case he goes down.* |
| `base.TacticalGenius` | Field Tactician | *Rhea Calder maps water mains and clinic feeders first—then draws the breach vector where the consortium never expects it.* |
| `base.CombatSupplies` | Combat Supplies | *Salvage Crews deliver clean bandages and taped magazines in the same oil-stained canvas crate.* |
| `base.SpoilsofWar` | Spoils of War | *Every cracked Aegis transit van buys Cinder Row another week of heat, insulin, and salvaged wiring.* |
| `base.EmergencyOverdrive` | Overdrawn Grid *(was: Emergency Reserve)* | *Tap the substation transformer past redline—if the street lights blow, at least the breach charges fire first.* |
| `base.RecklessMercenary` | Reckless Mercenary | *He doesn't attend Street Assemblies or read manifestos, but he clears a checkpoint faster than anyone on the payroll.* |
| `base.BorrowedVictory` | Burn the Barricades *(was: All or Nothing)* | *"If they seal the quarter tonight, they'll inherit nothing but warm ash and bent rebar!"* —Jax Orin |
| `base.AmmunitionCache` | Ammunition Cache | *Hidden behind a false coal chute, stamped with a chalk chevron only Relay couriers know how to read.* |
| `base.VeteranHitTeam` | Veteran Breach Cell *(was: Veteran Hit Team)* | *Three cracked checkpoints and zero captured couriers—their jackets still smell of cordite and the Blackout Assembly.* |
| `base.NotoriousRaiders` | Notorious Raiders | *Aegis Internal Assurance lists them as a Class-3 logistics hazard; Cinder Row calls them the reason the soup kitchen still has flour.* |
| `base.WarStrategist` | War Strategist | *She never orders a cell into an alley she hasn't already walked with a crowbar and a burner relay.* |
| `base.InfamousMercenary` | Infamous Mercenary | *Consortium dispatchers recognize his silhouette on thermal feed and immediately request heavy barrier reinforcement.* |
| `base.WeaponsDevelopmentFacility` | Clandestine Ordnance Shop *(was: Weapons Development Facility)* | *Behind riveted storm doors, Ash welders strip salvaged Aegis ward-capacitors into volatile breach mortars.* |
| `base.DoomsdayArsenal` | Doomsday Arsenal | *When the Salvage Crews finally lift the veto, Cinder Row's basements empty enough ordnance to level a fortified enclave.* |
| `base.WarEconomy` | War Economy | *Every breached convoy puts fresh copper, fuel cells, and stolen consortium credit straight back into the street.* |
| `base.InsurgentCommander` | Insurgent Commander | *Elected by raised hands under a flickering sodium lamp, and ready to resign the instant the last checkpoint falls.* |
| `base.ChainReaction` | Chain Reaction | *One ruptured fuel line beneath a barrier pylon turns a single makeshift charge into a block-wide breach.* |
| `base.TotalWar` | Total Insurrection *(was: Total War)* | *When twenty-five barricades ignite across the city at once, no private charter can hold the streets together.* |

### 4.5 Aegis Directorate (`{Y}` — 32 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.AirBlaster` | Guardian Drone | *Matte graphite casing, amber visor strip, and zero hesitation when an unbadged silhouette crosses the perimeter line.* |
| `base.Banish` | Interdiction | *Three-Point Verification failed: biometric badge suspended, transit corridor locked, subject held for containment review.* |
| `base.Disassemble` | Forced Withdrawal | *Standard Containment Command SOP: extract the squad intact, seal the bulkhead, and let the automated pylons absorb the breach.* |
| `base.Drone` | Recon Drone | *It sweeps silently above the concrete T-walls, feeding threat-tier scores straight to the Bastion Nine operations bridge.* |
| `base.Dropship` | Dropship | *A sealed hexagonal carrier descending through clean floodlight cones, deploying stencilled Sentry units before its skids touch concrete.* |
| `base.Fortress` | Mobile Fortress | *Twelve tons of beveled composite armour rolling down the boulevard to turn an open intersection into a contracted chokepoint.* |
| `base.MassUpgrade` | Combat Retrofit | *Systems Directorate technicians snap fresh hexagonal ward-emitters onto every chest rig before the night shift rotates.* |
| `base.OptimalPrimo` | Directorate Apex Rig *(was: Aegis Prime)* | *Director Elian Rusk's proudest fabrication: a monolithic containment automaton engineered to hold a breach no human squad could survive.* |
| `base.OrbitalStrike` | Orbital Strike | *A private orbital-relay discharge calibrated to vaporize every unshielded target inside the containment grid while leaving contracted wards intact.* |
| `base.Prohibit` | Exclusion Order *(was: Prohibit)* | *Inspector Hana Saye has flagged forty-two indefinite exclusion orders this quarter; not one has been overturned.* |
| `base.ProtectiveField` | Protective Field | *Hard-edged amber geometry snaps into place around the responder, turning shrapnel into harmless sparks.* |
| `base.Sentry` | Sentry | *Stencilled serial number, standardized ceramic plate, and a shift checklist that leaves zero room for improvisation.* |
| `base.ShieldBarrage` | Barrier Discharge | *Systems Optimisers discovered that collapsing a hexagonal ward-shield outward clears a doorway faster than any rifle.* |
| `base.ShieldDome` | Shield Dome | *Interlocking amber pylons hum in unison, sealing the residential enclave beneath an unbroken geometric canopy.* |
| `base.SecurityOfficer` | Security Officer | *Lieutenant Oren Vale checks every transit badge twice—hoping the scanner never flashes a family name he recognizes.* |
| `base.ShieldTechnician` | Shield Technician | *With a multimeter and a pouch of calibrated amber capacitors, she keeps Bastion Nine's perimeter humming through the rain.* |
| `base.AegisCommander` | Aegis Commander | *"Continuity is care. Hold the formation, log the breach, and let no anomaly cross the line."* |
| `base.DefenseNetwork` | Defense Network | *Floodlight towers and automated ward-relays cycle power down the concrete wall without a single wasted volt.* |
| `base.CommandCenter` | Combat Intelligence Center | *Tiered consoles track every badge scan and barrier impact across the enclave—silent, symmetrical, and relentlessly logged.* |
| `base.EmergencyResupply` | Emergency Resupply | *Sealed consortium crates drop precisely on schedule to any squad still holding a verified shield perimeter.* |
| `base.StrategicReinforcements` | Strategic Reinforcements | *When a checkpoint triggers a Class-3 alert, Containment Command dispatches fresh ceramic-plated responders within ninety seconds.* |
| `base.ShieldStation` | Shield Station | *A modular amber emitter bolted to poured concrete, recharging passing patrol wards on a thirty-second cycle.* |
| `base.AegisMarshal` | Aegis Marshal | *Promoted after holding the perimeter through two consecutive breaches, he carries the quiet weight of every gate he had to close.* |
| `base.BarrierEngineer` | Barrier Engineer | *She drafts hexagonal containment tolerances by hand—knowing a two-millimeter gap in the ward costs lives on the inside.* |
| `base.Citadel` | Mobile Bulwark | *Hydraulic anchors lock into the asphalt, transforming an armoured carrier into an immovable amber-lit checkpoint.* |
| `base.AegisHighCommander` | Aegis Sector Director *(was: Aegis High Commander)* | *From a locked-off bridge overlooking Bastion Nine, he allocates barriers and exclusion zones like municipal utilities.* |
| `base.CitadelConstructionSite` | Citadel Construction Site | *Poured concrete piers and cranes working under 4500K floodlights—three quiet shifts away from a permanent containment enclave.* |
| `base.TheIronCitadel` | The Iron Citadel | *Completed ahead of charter schedule: clean air, reliable water, unbroken amber wards, and a gate that never opens without clearance.* |
| `base.BarrierRecyclingSystem` | Barrier Recycling System | *Kinetic impact absorbed by a hexagonal ward-shield feeds directly back into the enclave's reserve capacitors.* |
| `base.LogisticsCoordinator` | Logistics Coordinator | *She keeps twelve checkpoints fed, rotated, and shielded—proof that endurance is an engineering problem.* |
| `base.DirectorateHeadquarters` | Directorate Headquarters | *Where Elian Rusk signs municipal defense charters on the upper floors while Hana Saye audits the Seventh Gate logs below.* |
| `base.AbsoluteDominion` | Total Containment Mandate *(was: Absolute Dominion)* | *Every corridor verified, every perimeter locked, every discrepancy sealed behind poured concrete—continuity achieved at total cost.* |

### 4.6 Dual-Faction Borderlands (All 10 Pairs — 62 Cards)

#### Blue + Green (`{B}{G}` — *Synthesis*: Parallax + Strain, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.SynapticSymbiote` | Synaptic Symbiote | *Fluorescent biosensors map the wet chimeric tissue climbing the glass—learning faster than the ward can recalibrate.* |
| `base.DirectedEvolution` | Directed Evolution | *Parallax imaging locates the lethal cellular fault; a Strain Graftkeeper turns the flaw into living armour.* |
| `base.NeurogeneticCultivator` | Neurogenetic Cultivator | *She works where frosted observation glass meets damp canal moss, refusing to let either side reduce her patients to specimens.* |
| `base.EvolutionaryInsight` | Evolutionary Insight | *The longitudinal chart revealed a frightening truth: the Nest survivors weren't mutating randomly—they were answering the city.* |
| `base.GenomeArchive` | Genome Archive | *Refrigerated tissue slides lined up beside discrepancy logs—valuable enough to save a Nest, dangerous enough to betray it.* |

#### Blue + Purple (`{B}{P}` — *Forbidden Knowledge*: Parallax + Covenant, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.MnemonicReclaimer` | Mnemonic Reclaimer | *Cold cyan neural probes descend into a candlelit mortuary drawer, harvesting fading testimony before Threshold decay wipes it clean.* |
| `base.ForbiddenAutopsy` | Forbidden Autopsy | *Parallax denies occult agency in public reports—yet still pays Covenant Keepers for quiet access to fresh Threshold subjects.* |
| `base.GraveScholar` | Grave Scholar | *He cross-references yellowed Ninth Ledger House death certificates against Meridian Annex instrument printouts that shouldn't match.* |
| `base.NecroticInquiry` | Postmortem Analysis | *The dead rarely volunteer answers, unless you pair a brass witness key with a calibrated oscilloscope.* |
| `base.SoulResearchFacility` | Thanatology Laboratory | *Overhead surgical lamps hum above oxblood ledgers—two competing theories of death sharing a single cold basement.* |

#### Blue + Red (`{B}{R}` — *Overclock*: Parallax + Ash, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.OverclockedRaider` | Overclocked Raider | *Stolen Institute optics wired straight to a Cinder Row power pack—blindingly fast until the copper melts.* |
| `base.CombustionFormula` | Precision Detonation | *Parallax whistleblowers leaked the barrier schematics; Ash demolitionists calculated the exact load-bearing bolt.* |
| `base.TacticalDataRunner` | Tactical Data Runner | *She sprints through storm drains with a burner drive full of discrepancy logs and a Strike Cell clearing her exit.* |
| `base.CalculatedAssault` | Ballistic Analysis | *Exposed-wire targeting lenses lock onto the structural seam before the salvaged mortar even leaves the tube.* |
| `base.AcceleratedWarhead` | Warhead Drone | *A fragile Parallax telemetry frame stripped of its safety governor and strapped to an Ash alchemical payload.* |

#### Blue + Yellow (`{B}{Y}` — *Protocol*: Parallax + Aegis, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.PredictiveShielding` | Predictive Shielding | *Cyan trajectory lines flicker across the amber ward-grid, reinforcing the exact concrete panel three seconds before impact.* |
| `base.DefensiveCalculation` | Defensive Calculation | *When Aegis Containment Command contracts Parallax analysts, every shield allocation becomes a probability curve.* |
| `base.ShieldSystemsAnalyst` | Shield Systems Analyst | *He watches two monitors at once: Aegis barrier telemetry on the left, and the discrepancy readings he isn't allowed to file on the right.* |
| `base.ContingencyMatrix` | Contingency Matrix | *Twelve failure scenarios modeled in advance—none of which account for the human conscience standing at Gate Seven.* |
| `base.KnowledgeBastion` | Containment Telemetry Grid | *Glass observation towers bolted onto brutalist concrete, turning every Forecast into a harder amber wall.* |

#### Green + Purple (`{G}{P}` — *Assimilate*: Strain + Covenant, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.CorpseGrafter` | Corpse Assimilator | *In the damp ossuaries beneath the canals, wet chimeric mycelium knits dry mortuary bone back into hungry mass.* |
| `base.RecycledBiomass` | Recycled Biomass | *Covenant Physicians preserve what falls; Strain scavengers ensure the living Nest inherits every usable gram.* |
| `base.CarrionMutator` | Carrion Mutator | *It haunts the flooded vaults between Weir Nests and Ninth Ledger House, growing thicker on every unclaimed burial.* |
| `base.AncestralTissue` | Ancestral Tissue | *A wax-sealed vial of preserved bloodline marrow—enough to save a failing mutant, if you can stomach the Patron's terms.* |
| `base.DeathfedGrowth` | Necrobiotic Reactor | *Surgical staples, wet roots, and candlelit mortuary vats—turning quiet decay into relentless cellular momentum.* |

#### Green + Red (`{G}{R}` — *Bloodrush*: Strain + Ash, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.FrenziedMutation` | Frenzied Mutation | *Adrenaline, flare smoke, and shock-adapted muscle surging straight through a burning street barricade.* |
| `base.RiotbornPredator` | Riotborn Predator | *Scarred wet flesh gleaming under sodium firelight—it hits the checkpoint faster than any baseline insurgent can follow.* |
| `base.RiotMutant` | Barricade Mutant | *Ash districts gave his family shelter from the quarantine sweeps; now he pays the debt in bent riot shields.* |
| `base.FeralAssault` | Feral Assault | *No tactic survives a chimeric ambush launched out of thick black smoke.* |
| `base.WarbornEvolution` | Combat Adaptation | *Every street skirmish hardens the survivors—until Ash War Cadres forget they are fighting beside neighbors, not weapons.* |

#### Green + Yellow (`{G}{Y}` — *Fortify*: Strain + Aegis, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.ArmoredSurvivor` | Armored Survivor | *Bolted Aegis ceramic plates groan against living chitin beneath—two incompatible doctrines keeping one heart beating.* |
| `base.AdaptiveBulwark` | Adaptive Bulwark | *At the quarantine clinic's edge, amber ward-seams and damp surgical gauze hold back the night together.* |
| `base.LivingRampart` | Living Rampart | *He wears a salvaged checkpoint shield riveted over scar-armoured shoulders, standing where neither Edda nor Oren Vale can yield.* |
| `base.ReinforcedTissue` | Reinforced Tissue | *Composite plating stops the first blow; living Strain cartilage makes sure the second blow never lands the same way.* |
| `base.BastionEvolution` | Reactive Bioarmor | *Contracted medical triage was supposed to be temporary—until the enamel fused permanently with the patient's ribs.* |

#### Purple + Red (`{P}{R}` — *Martyrdom / Debt*: Covenant + Ash, 12 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.AshenReclaimer` | Ashen Reclaimer | *She walks the cooling rubble after a raid, collecting brass witness keys and spent shells in the same leather satchel.* |
| `base.BloodAmmunition` | Blood Ammunition | *Wax-sealed bone splinters packed into improvised shells—every volley writes a fresh line in a Patron's ledger.* |
| `base.BloodfireDemolitionist` | Bloodfire Demolitionist | *He lights alchemical fuses with a Covenant taper, swearing the barricade will fall before the interest comes due.* |
| `base.Bloodrunner` | Bloodrunner | *Signed a deathbed credit to feed his block, then sprinted into the crossfire with a live charge under his coat.* |
| `base.CrimsonWarmonger` | Crimson Warmonger | *Funded by silent Patron Houses, he preaches escalation to desperate streets that cannot afford the repayment clause.* |
| `base.GravefrontRecruiter` | Gravefront Summoner | *When a Strike Cell falls in the alley, his chalked cellar circle ensures the evening's losses still have wings.* |
| `base.LastStand` | Last Stand | *One final mandate, signed in ash and blood-ink—no retreat, no surrender, and no survivors left to audit.* |
| `base.MassExecution` | Mass Execution | *In the scorched slaughterhouse vaults, a desperate cell cashes in every sworn life at once to break the siege.* |
| `base.TheBloodworks` | The Bloodworks | *A condemned basement workshop where Covenant debt-brokers trade volatile munitions for freshly signed casualty rosters.* |
| `base.ViolentResurrection` | Violent Resurrection | *Pulled back across the Threshold with a live detonator in hand—decaying too fast to care who ordered the charge.* |
| `base.LastCredit` | Desperate Bargain | *Cinder Row's assemblies voted down Covenant financing twice; the besieged cell signed anyway before sunrise.* |
| `base.DoomsdayCultist` | Doomsday Cultist | *Tattered coat, chalked cellar sigils, and a borrowed Debt he has zero intention of living long enough to pay.* |

#### Purple + Yellow (`{P}{Y}` — *Memorial*: Covenant + Aegis, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.FallenGuardian` | Fallen Guardian | *His transit badge still hangs inside the cenotaph, anchoring an amber ward-field that outlived his shift.* |
| `base.MemorialWard` | Memorial Ward | *Officially, Aegis charters blacklist Covenant rites; covertly, enclave cenotaphs burn violet incense beneath the floodlights.* |
| `base.FuneralSentinel` | Funeral Sentinel | *He stands motionless beside the inscribed stone ledger, guarding both the fallen officers' names and the secret budget that bound them.* |
| `base.LastingTribute` | Final Tribute | *A quiet vigil behind locked brutalist doors—one defender's sworn clearance transferred to the squad holding the gate.* |
| `base.SanctuaryofRemains` | Reliquary of the Fallen | *Inspector Hana Saye found the hidden line item under "structural continuity"—black mourning drapes and sealed brass drawers.* |

#### Red + Yellow (`{R}{Y}` — *Formation*: Ash + Aegis, 5 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.VanguardCaptain` | Vanguard Captain | *Soot-scarred hexagonal riot shields advancing through flare smoke—an uneasy utility ceasefire forged when the district grid collapsed.* |
| `base.CoveringFire` | Covering Fire | *Ash tracer fire pins the breach while an Aegis squad snaps its amber barrier across the hospital doorway.* |
| `base.ShieldedSkirmisher` | Shielded Skirmisher | *Ex-Directorate composite plates welded with Cinder Row chevrons—a defector who kept the armour and ditched the charter.* |
| `base.CoordinatedBarrage` | Coordinated Barrage | *For twenty tense minutes, Salvage Crew mortars and Civic Protection shields answered the same radio frequency.* |
| `base.ForwardCommand` | Forward Command | *An amber beacon bolted to a scorched street barricade—proof that both sides can cooperate until the crisis ends and the badges come back out.* |

### 4.7 Colorless & Neutral Tomes (`C` — 37 Cards)

| Stable ID | Display Name | Proposed Flavor Text |
| --- | --- | --- |
| `base.ArtofWar` | Art of War *(opt. rename: Manual of Asymmetric Strikes)* | *Dog-eared field notes traded by grey-zone couriers—half Parallax optics schematics, half Cinder Row breach timings.* |
| `base.DarkPhonebook` | Anatomy of the Dead | *A stained clothbound manual passed between unlicensed apothecaries, pairing Strain tissue charts with Covenant embalming tables.* |
| `base.DestructiveLeadership` | Biology of Warfare | *Annotated in red grease pencil: how shock-adapted muscle behaves under urban siege and choking smoke.* |
| `base.EndlessSkies` | Systems Engineering | *A neutral contractor's binder combining Parallax probability trees with Aegis hexagonal ward tolerances.* |
| `base.EternalLaw` | Eternal Law *(opt. rename: Codex of Sworn Duty)* | *Bound in dark grey linen, comparing municipal defense charters with older obligations that never expire at death.* |
| `base.HorrorsinBattle` | Horrors in Battle *(opt. rename: Dossier of Attrition)* | *Printed on cheap newsprint by an independent witness who survived both a street uprising and the debt that funded it.* |
| `base.JustWar` | Just War *(opt. rename: Rules of Engagement)* | *Minutes from a neutral fixer's truce room, detailing how rival squads hold a shared power main without shooting each other.* |
| `base.MysticalMixology` | The Book of Blood *(opt. rename: The Oxblood Ledger)* | *Every broker in the city knows the rule: never sign an unnumbered receipt, and never read a sealed clause aloud by candlelight.* |
| `base.Naturality` | Biological Engineering | *Triage handbooks smuggled across quarantine checkpoints, explaining how to rivet composite bracing without tearing living sutures.* |
| `base.NeuromancyVolI` | Neuromancy Vol. I | *Volume II was confiscated after the Meridian Discrepancy; Volume I still circulates in sealed tea-room envelopes.* |
| `base.PathofEnlightenment` | Doctrine of Order | *A worn municipal service charter outlining badge tiers, barrier maintenance, and the exact cost of uninterrupted tap water.* |
| `base.PersonalRelations` | Principles of Adaptation | *Hand-copied clinic notes on scar stabilization, clean water filtration, and surviving a flooded industrial district.* |
| `base.Prick` | Cheap Shot *(opt. rename: Opportunistic Shot)* | *In the grey-zone tenements, a thrown brick or a stray bolt from an alley window settles more arguments than grand doctrine.* |
| `base.TacticalBriefing` | Tactical Briefing | *Chalk-smudged district maps folded inside a courier's boot, marking every camera blind spot and generator switch.* |
| `base.TransformYourself` | Theories of Mutation | *Clinical imaging plates bound beside handwritten Nest survival logs—disagreeing on every page except the urgency.* |
| `base.Xenoengineering` | Xenoengineering | *Unclassified optical diagrams salvaged from an abandoned hillside observatory; the margins warn against testing them alone.* |
| `base.PrinciplesofPrediction` | Principles of Prediction | *Rule one of independent telemetry: synchronize three clocks, and treat the mismatch as the real message.* |
| `base.AppliedRegeneration` | Applied Regeneration | *A grey-zone medic's guide to keeping an improvised recovery vat sterile with nothing but boiled water and salvaged coils.* |
| `base.ScriptureoftheDeparted` | Scripture of the Departed | *Funerary rubrics copied from subterranean stone alcoves—older than any modern city plat.* |
| `base.UrbanWarfareManual` | Urban Warfare Manual | *Stapled mimeograph sheets teaching civilians how to stash clean water, fuel, and spare primers before a lockdown.* |
| `base.CivilDefenseProtocol` | Civil Defense Protocol | *Standard enclave emergency booklet issued to every badge-holder, detailing shelter sirens and ward-station activation.* |
| `base.AdvancedCognitiveTheory` | Advanced Cognitive Theory | *Photocopied lecture notes from a defunct university wing—half the equations are crossed out with the warning "Do not replicate."* |
| `base.EncyclopediaofMutations` | Encyclopedia of Mutations | *An unaligned field catalog documenting canal fauna, chimeric scar patterns, and which runoff toxins prove irreversible.* |
| `base.TheForbiddenTestament` | The Forbidden Testament | *Kept locked in a neutral antique shop's iron safe; every prior owner returned it with one extra signature inside the cover.* |
| `base.ImprovisedDemolitions` | Improvised Demolitions | *Grease-stained diagrams for turning scrap pipe and industrial fertilizer into a doorway where concrete used to be.* |
| `base.ProtectiveEngineering` | Protective Engineering | *A retired civil engineer's blueprint collection for modular ward-emitters and mobile barrier rigs.* |
| `base.Bioinformatics` | Bioinformatics | *Cross-indexed clinical spreadsheets linking anomaly exposure curves to rapid cellular adaptation.* |
| `base.OccultSciences` | Occult Sciences | *An uneasy synthesis of forensic pathology and ritual jurisprudence, compiled by an archivist who refused to join either side.* |
| `base.BallisticTheory` | Ballistic Theory | *Trajectory tables scribbled beside stripped-down telemetry schematics for high-velocity urban breaches.* |
| `base.PredictiveDefense` | Predictive Defense | *Risk-scoring models sold by independent consultants to any enclave willing to pay for three seconds of warning.* |
| `base.Necrobiology` | Necrobiology | *Field sketches of damp subterranean ecosystems where preserved mortuary tissue refuses to stay inert.* |
| `base.CombatEvolution` | Combat Evolution | *Eyewitness reports from burned factory strips describing how trauma accelerates physical resilience mid-skirmish.* |
| `base.BiologicalFortification` | Biological Fortification | *Comparative stress tests measuring poured concrete and ceramic plates against living chitin under sustained fire.* |
| `base.RitesofRuin` | Rites of Ruin | *Intercepted manifestos and wax-sealed promissory notes documenting the steep price of desperation.* |
| `base.FuneralRites` | Funeral Rites | *Ceremonial rosters detailing how fallen responders are logged, commemorated, and quietly kept on active ward duty.* |
| `base.CombinedArms` | Combined Arms | *An independent observer's study of temporary ceasefire corridors where riot shields and street militias moved in lockstep.* |
| `base.UniversalCompendium` | Universal Compendium | *Compiled by night-freighters and neutral Tome fences—five incompatible truths bound between a single weathered cover.* |

---

## 5. Phase 2 Schema & UI Design Gate (Explicit User Sign-Off Required)

Before Phase 2 edits `Guides/omen_cards.json`, `Server/`, `Client/`, or `Card Art/`, please confirm the three decisions below:

### Decision 1 — Where `flavorText` Is Stored & Served
- **Option A (Recommended):** Add `"flavorText": "..."` to every entry in `Guides/omen_cards.json` **and** add an additive proto field `string flavor_text = 38;` to `message CardP` in `Server/src/main/proto/Types.proto` (tag `38` is unused and respects all `reserved` tags), wired through `Server/src/main/java/com/visitor/card/Card.java` and regenerated into `Client/src/proto/` via `Scripts/protocol_schema.py --generate`.
  - *Why Recommended:* Keeps Server as the single authoritative source of truth for live match cards, generated-only Transform forms, tokens, and collection/decklist previews with zero client-side JSON divergence.
- **Option B:** Store `"flavorText"` only in `Guides/omen_cards.json` and bundle/load a client-side lookup map in Godot (avoids a proto bump, but splits card metadata across two sources and requires keeping a client copy of `omen_cards.json` synced).

### Decision 2 — Right-Click `CardPreview` Modal Presentation (`Client/src/Cards/CardPreview.gd`)
- **Option A (Recommended):** Render the italicized flavor text inside the **dedicated right-hand side panel** of `CardPreview.gd` (as a styled, subtle Lore quote block above or below the keyword reminder tooltips—and display the side panel whenever a card has flavor text, even if it has no keywords).
  - *Why Recommended:* `CardPreview.gd` already manages a responsive right-hand `_tooltip_panel` beside the enlarged card and related/Transform cards. Placing flavor text there guarantees **zero rules-text overflow** on dense cards (`The Iron Citadel`, `Oracle of Singularity`, `Total War`, etc.) and keeps the card face crisp and readable at all viewport scales.
- **Option B:** Render an italicized flavor block below the rules text inside the previewed card frame itself, separated by a subtle horizontal divider (authentic tabletop feel, but requires dynamic font-scaling/truncation safeguards on rules-heavy cards in `CardTextScale.gd`).

### Decision 3 — Approval Scope for Renames & Subtype Adjustments
- **Option A (Recommended — Full Core Batch):** Approve all **24 display-name renames** (Section 2, including `Card Art/` `git mv` and linked token/Transform rules-text updates for `Cinder Militant`, `Sworn Executioner`, `Veteran Breach Cell`, `Aegis Sector Director`), all **11 core subtype adjustments** (Section 3, zero mechanical impact; keeping `ZombieAmalgam` server `Zombie` subtype intact), and all **257 flavor texts** (Section 4).
- **Option B (Extended Batch):** Same as Option A, **plus** the 6 optional Colorless Tome/Action renames (`Cheap Shot` → `Opportunistic Shot`, etc.), optional 12th subtype (`Security Officer` → `Human, Officer`), and/or optional new `Drone` subtype enum for the 5 drone units.
- **Option C (Selective / Flavor-Only):** Approve all 257 flavor texts and specify which individual renames or subtype adjustments to include or exclude.
