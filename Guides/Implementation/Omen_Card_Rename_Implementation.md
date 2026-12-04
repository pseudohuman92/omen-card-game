# Omen — Card display-name migration

## Scope
Apply the 67 approved display-name changes below. Stable IDs, transformInto links, costs, stats, keywords, types and gameplay remain unchanged. The separate mechanical issues identified during the naming review are not approved mechanical changes and must not be fixed as part of this migration.

## Mapping

| Stable ID | Old display name | New display name |
|---|---|---|
| base.AirBlaster | Air Blaster | Repulsion Drone |
| base.OptimalPrimo | Optimal Primo | Aegis Prime |
| base.OutofCommision | Out of Commision | Marked for Death |
| base.Ressurrector | Ressurrector | Mortuary Reanimator |
| base.DarkPhonebook | Dark Phonebook | Anatomy of the Dead |
| base.Naturality | Naturality | Biological Engineering |
| base.PersonalRelations | Personal Relations | Principles of Adaptation |
| base.MysticalMixology | Mystical Mixology | The Book of Blood |
| base.EndlessSkies | Endless Skies | Systems Engineering |
| base.DestructiveLeadership | Destructive Leadership | Biology of Warfare |
| base.Prick | Prick | Cheap Shot |
| base.InfuseLife | Infuse Life | Blood Communion |
| base.Disassemble | Disassemble | Forced Withdrawal |
| base.Prefire | Prefire | Incendiary Doctrine |
| base.AcceleratedWarhead | Accelerated Warhead | Warhead Drone |
| base.LastingTribute | Lasting Tribute | Final Tribute |
| base.ImmortalMutant | Immortal Mutant | Undying Mutant |
| base.KnowledgeHarvester | Knowledge Harvester | Cognitive Converter |
| base.CognitiveOverseer | Cognitive Overseer | Cognitive Director |
| base.EnergyConversion | Essence Conversion | Cognitive Transduction |
| base.KnowledgeOverload | Knowledge Overload | Neural Overload |
| base.CalculatedErasure | Calculated Erasure | Spatial Displacement |
| base.PhaseInterceptor | Phase Interceptor | Phase Disruptor |
| base.ResearchLaboratory | Prediction Laboratory | Predictive Research Lab |
| base.MutationCatalyst | Mutation Catalyst | Mutation Inducer |
| base.GeneticMemory | Genetic Memory | Genetic Reconstruction |
| base.ExperimentalSerum | Experimental Serum | Mutagenic Serum |
| base.RecoveredAberration | Recovered Aberration | Reconstituted Specimen |
| base.RapidRegenerator | Rapid Regenerator | Regenerative Mutant |
| base.TransformYourself | Transform Yourself | Theories of Mutation |
| base.Necropainter | Necropainter | Mortuary Artist |
| base.SoulPainter | Soul Painter | Soul Sculptor |
| base.Reanimator | Reanimator | Reanimation Chamber |
| base.Contagion | Contagion | Mass Extinction |
| base.EternalSpawn | Eternal Spawn | Deathless Spawn |
| base.GreaterSacrifice | Greater Sacrifice | Rite of Revelation |
| base.PactAscendant | Pact Ascendant | Exalted Pactkeeper |
| base.BlitzRobbers | Blitz Robbers | Shock Raiders |
| base.DeploymentTruck | Deployment Truck | Troop Carrier |
| base.SkyMarcher | Sky Marcher | Aerial Raider |
| base.TacticalGenius | Tactical Genius | Field Tactician |
| base.FireAtWill | Fire At Will | Firing Line |
| base.FlameStrike | Flame Strike | Incendiary Strike |
| base.FlameSweep | Flame Sweep | Scorched Earth |
| base.EmergencyOverdrive | Emergency Overdrive | Emergency Reserve |
| base.BorrowedVictory | Borrowed Victory | All or Nothing |
| base.Drone | Drone | Recon Drone |
| base.Fortress | Fortress | Mobile Fortress |
| base.Citadel | Citadel | Mobile Citadel |
| base.Banish | Banish | Interdiction |
| base.ShieldBarrage | Shield Barrage | Barrier Discharge |
| base.MassUpgrade | Mass Upgrade | Combat Retrofit |
| base.CommandCenter | Command Center | Combat Intelligence Center |
| base.PathofEnlightenment | Path of Enlightenment | Doctrine of Order |
| base.NecroticInquiry | Necrotic Inquiry | Postmortem Analysis |
| base.SoulResearchFacility | Soul Research Facility | Thanatology Laboratory |
| base.CombustionFormula | Combustion Formula | Precision Detonation |
| base.CalculatedAssault | Calculated Assault | Ballistic Analysis |
| base.KnowledgeBastion | Knowledge Bastion | Predictive Defense Grid |
| base.CorpseGrafter | Corpse Grafter | Corpse Assimilator |
| base.DeathfedGrowth | Deathfed Growth | Necrobiotic Reactor |
| base.RiotMutant | Riot Mutant | Rageborn Mutant |
| base.WarbornEvolution | Warborn Evolution | Combat Adaptation |
| base.BastionEvolution | Bastion Evolution | Reactive Bioarmor |
| base.GravefrontRecruiter | Gravefront Recruiter | Gravefront Summoner |
| base.LastCredit | Last Credit | Desperate Bargain |
| base.SanctuaryofRemains | Sanctuary of Remains | Reliquary of the Fallen |

## Coding agent instructions
- Inspect Server card constructors and registries, Client card data and display logic, Website card archive, deck import/export, tests and artwork lookup. Update display names and explicit name references using the mapping, not global substring replacement. Preserve stable IDs and class names unless separately authorized. Resolve creation and transformation by stable ID. Do not rename unrelated cards containing words such as Drone or Fortress.
- Inventory existing artwork before moving files. Migrate name-based PNG paths and references to the new display names where assets exist; preserve artwork content and avoid overwriting collisions. Update external artwork sync mappings and caches as needed. Missing art must be reported, not invented. Prefer ID-based lookup where supported. Maintain legacy name aliases for imports if needed; never change saved stable IDs.
- Update all runtime card descriptions to match the authoritative JSON, including Tome creation and Transform destination names. Check grammar around renamed cards and preserve mechanics. Do not implement the separate balance or wording issues from the review without approval.
- Test all 228 records, 67 renamed cards, 21 Transform links, all Tome creation targets, old deck imports, artwork lookup, server/client serialization and website display. Verify no gameplay fields changed. No runtime or artwork changes are included in this design commit.
