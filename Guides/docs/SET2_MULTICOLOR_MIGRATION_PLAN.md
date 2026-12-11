# Set 2 Multicolored Migration Plan (`OMEN-SET-001` — Phase 1 Audit)

**Status:** Phase 1 Audit Complete — **Awaiting Explicit User Sign-Off on Decisions 1–4 Before Phase 2 Code/Data Edits**  
**Audited Base Commit:** `7ae58c8c5b47` (`origin/main`)  
**Authoritative Catalogue:** `Guides/omen_cards.json` (257 total cards; top-level `"set": "base"`)

---

## 1. Executive Summary & Exact Inventory Counts

Auditing all **257** cards in `Guides/omen_cards.json` yields the following exact partition:

| Category | Total | Main-Deckable | Generated-Only | Has `transformInto` | Notes |
| --- | ---: | ---: | ---: | ---: | --- |
| **Multicolored (`>= 2` knowledge colors)** | **57** | **57** | **0** | **0** | 24 Units, 21 Actions, 12 Assets across all 10 color pairs |
| **Dual-Color Choice + Creation Tomes** | **10** | **10** | **0** | **0** | `Study: Gain {X} or {Y}. Create a <Multicolored Card> in your hand.` |
| **Pure Dual-Color Tomes** | **10** | **10** | **0** | **0** | `Study: Gain {X}{Y}.` (1 per color pair) |
| **Five-Color Tome** | **1** | **1** | **0** | **0** | `base.UniversalCompendium` (`Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1.`) |
| **Mono-Color Tomes** | **15** | **15** | **0** | **0** | 5 double-color, 5 create Asset, 5 create hand card |
| **Colorless Non-Tome** | **1** | **1** | **0** | **0** | `base.Prick` (`Cheap Shot` — Action) |
| **Mono-Color Non-Tome (`1` knowledge color)** | **163** | **132** | **31** | **26** | All 26 `transformInto` chains and all 31 `generatedOnly` cards are strictly mono-color |
| **Catalogue Total** | **257** | **226** | **31** | **26** | Exact match with `Server/src/main/java/com/visitor/sets/base/` (257 classes) and `Card Art/base/` (257 PNGs) |

### Key Structural Findings

1. **Zero multicolored generated-only or Transform forms:** None of the 57 multicolored cards have `generatedOnly: true` or `transformInto`, and no mono-color card transforms into a multicolored card.
2. **Critical Tome-to-Multicolor coupling:** All **10 Dual-Color Choice + Creation Tomes** create one of the 57 multicolored cards in hand (`Precision Detonation`, `Directed Evolution`, `Reinforced Tissue`, `Frenzied Mutation`, `Covering Fire`, `Fallen Guardian`, `Recycled Biomass`, `Forbidden Autopsy`, `Defensive Calculation`, `Desperate Bargain`). Keeping those 10 Tomes in Set 1 while moving the 57 multicolored cards to Set 2 would allow Set 1-only pools to generate Set 2 cards during gameplay.
3. **Multicolor cross-references:** Only two multicolored cards name another card in rules text:
   - `base.CrimsonWarmonger` (PURPLE+RED) creates `base.Stormtrooper` (mono-RED, Set 1).
   - `base.TheBloodworks` (PURPLE+RED) creates `base.Bloodrunner` (PURPLE+RED, moves with Set 2).
4. **AI Default Deck Impact:** None of the 5 mono-color starter decks in `Client/decks/` contain multicolored cards or dual-color Tomes. However, `Server/src/main/java/com/visitor/game/AiPlayer.java` (`DEFAULT_DECKLIST`, line 26) includes `3;base.CrimsonWarmonger` (PURPLE+RED) in an otherwise mono-RED deck, and `GameServer.java:542` validates the AI decklist via `Deck.validateConstructedDecklist()`.

---

## 2. Complete Multicolored & Dual-Color Tome Inventory

### 2.1 Summary by Color Pair & Card Type (57 Multicolored Cards)

| Color Pair | Factions | Units | Actions | Assets | Total | Main-Deckable | Generated-Only |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `BLUE+GREEN` | Parallax + Strain | 2 | 2 | 1 | **5** | 5 | 0 |
| `BLUE+PURPLE` | Parallax + Covenant | 2 | 2 | 1 | **5** | 5 | 0 |
| `BLUE+RED` | Parallax + Ash | 3 | 2 | 0 | **5** | 5 | 0 |
| `BLUE+YELLOW` | Parallax + Aegis | 1 | 2 | 2 | **5** | 5 | 0 |
| `GREEN+PURPLE` | Strain + Covenant | 2 | 2 | 1 | **5** | 5 | 0 |
| `GREEN+RED` | Strain + Ash | 2 | 2 | 1 | **5** | 5 | 0 |
| `GREEN+YELLOW` | Strain + Aegis | 2 | 1 | 2 | **5** | 5 | 0 |
| `PURPLE+RED` | Covenant + Ash | 6 | 5 | 1 | **12** | 12 | 0 |
| `PURPLE+YELLOW` | Covenant + Aegis | 2 | 1 | 2 | **5** | 5 | 0 |
| `RED+YELLOW` | Ash + Aegis | 2 | 2 | 1 | **5** | 5 | 0 |
| **Total** | **All 10 Pairs** | **24** | **21** | **12** | **57** | **57** | **0** |

### 2.2 Complete 57-Card Multicolored Inventory

All 57 entries below have `generatedOnly: false` and `transformInto: null`.

| # | Card ID | Display Name | Color Pair | Type | Cost | Knowledge | Supertypes | Cross-Refs |
| ---: | --- | --- | --- | --- | ---: | --- | --- | --- |
| 1 | `base.DirectedEvolution` | Directed Evolution | BLUE+GREEN | Action | 3 | `{B:2, G:1}` | — | Created by `base.Bioinformatics` |
| 2 | `base.EvolutionaryInsight` | Evolutionary Insight | BLUE+GREEN | Action | 2 | `{B:1, G:1}` | — | — |
| 3 | `base.GenomeArchive` | Genome Archive | BLUE+GREEN | Asset | 5 | `{B:2, G:2}` | — | — |
| 4 | `base.NeurogeneticCultivator` | Neurogenetic Cultivator | BLUE+GREEN | Unit | 3 | `{B:1, G:2}` | — | — |
| 5 | `base.SynapticSymbiote` | Synaptic Symbiote | BLUE+GREEN | Unit | 2 | `{B:1, G:1}` | — | — |
| 6 | `base.ForbiddenAutopsy` | Forbidden Autopsy | BLUE+PURPLE | Action | 2 | `{B:1, P:1}` | — | Created by `base.OccultSciences` |
| 7 | `base.GraveScholar` | Grave Scholar | BLUE+PURPLE | Unit | 2 | `{B:1, P:1}` | — | — |
| 8 | `base.MnemonicReclaimer` | Mnemonic Reclaimer | BLUE+PURPLE | Unit | 3 | `{B:1, P:2}` | — | — |
| 9 | `base.NecroticInquiry` | Postmortem Analysis | BLUE+PURPLE | Action | 3 | `{B:1, P:2}` | — | — |
| 10 | `base.SoulResearchFacility` | Thanatology Laboratory | BLUE+PURPLE | Asset | 4 | `{B:2, P:2}` | — | — |
| 11 | `base.AcceleratedWarhead` | Warhead Drone | BLUE+RED | Unit | 4 | `{B:2, R:2}` | — | — |
| 12 | `base.CalculatedAssault` | Ballistic Analysis | BLUE+RED | Action | 3 | `{B:1, R:2}` | Fast | — |
| 13 | `base.CombustionFormula` | Precision Detonation | BLUE+RED | Action | 2 | `{B:1, R:1}` | Fast | Created by `base.BallisticTheory` |
| 14 | `base.OverclockedRaider` | Overclocked Raider | BLUE+RED | Unit | 3 | `{B:1, R:1}` | — | — |
| 15 | `base.TacticalDataRunner` | Tactical Data Runner | BLUE+RED | Unit | 2 | `{B:1, R:1}` | — | — |
| 16 | `base.ContingencyMatrix` | Contingency Matrix | BLUE+YELLOW | Action | 3 | `{B:2, Y:1}` | Fast | — |
| 17 | `base.DefensiveCalculation` | Defensive Calculation | BLUE+YELLOW | Action | 2 | `{B:1, Y:1}` | Fast | Created by `base.PredictiveDefense` |
| 18 | `base.KnowledgeBastion` | Predictive Defense Grid | BLUE+YELLOW | Asset | 4 | `{B:2, Y:2}` | — | — |
| 19 | `base.PredictiveShielding` | Predictive Shielding | BLUE+YELLOW | Asset | 3 | `{B:1, Y:1}` | — | — |
| 20 | `base.ShieldSystemsAnalyst` | Shield Systems Analyst | BLUE+YELLOW | Unit | 2 | `{B:1, Y:1}` | — | — |
| 21 | `base.AncestralTissue` | Ancestral Tissue | GREEN+PURPLE | Action | 3 | `{G:2, P:1}` | — | — |
| 22 | `base.CarrionMutator` | Carrion Mutator | GREEN+PURPLE | Unit | 2 | `{G:1, P:1}` | — | — |
| 23 | `base.CorpseGrafter` | Corpse Assimilator | GREEN+PURPLE | Unit | 3 | `{G:1, P:1}` | — | — |
| 24 | `base.DeathfedGrowth` | Necrobiotic Reactor | GREEN+PURPLE | Asset | 5 | `{G:2, P:2}` | — | — |
| 25 | `base.RecycledBiomass` | Recycled Biomass | GREEN+PURPLE | Action | 2 | `{G:1, P:1}` | — | Created by `base.Necrobiology` |
| 26 | `base.FeralAssault` | Feral Assault | GREEN+RED | Action | 3 | `{G:2, R:1}` | Fast | — |
| 27 | `base.FrenziedMutation` | Frenzied Mutation | GREEN+RED | Action | 2 | `{G:1, R:1}` | Fast | Created by `base.CombatEvolution` |
| 28 | `base.RiotMutant` | Rageborn Mutant | GREEN+RED | Unit | 2 | `{G:1, R:1}` | — | — |
| 29 | `base.RiotbornPredator` | Riotborn Predator | GREEN+RED | Unit | 3 | `{G:1, R:2}` | — | — |
| 30 | `base.WarbornEvolution` | Combat Adaptation | GREEN+RED | Asset | 4 | `{G:2, R:2}` | — | — |
| 31 | `base.AdaptiveBulwark` | Adaptive Bulwark | GREEN+YELLOW | Asset | 3 | `{G:1, Y:1}` | — | — |
| 32 | `base.ArmoredSurvivor` | Armored Survivor | GREEN+YELLOW | Unit | 3 | `{G:1, Y:1}` | — | — |
| 33 | `base.BastionEvolution` | Reactive Bioarmor | GREEN+YELLOW | Asset | 4 | `{G:2, Y:2}` | — | — |
| 34 | `base.LivingRampart` | Living Rampart | GREEN+YELLOW | Unit | 2 | `{G:1, Y:1}` | — | — |
| 35 | `base.ReinforcedTissue` | Reinforced Tissue | GREEN+YELLOW | Action | 3 | `{G:2, Y:1}` | — | Created by `base.BiologicalFortification` |
| 36 | `base.AshenReclaimer` | Ashen Reclaimer | PURPLE+RED | Unit | 4 | `{P:1, R:2}` | — | — |
| 37 | `base.BloodAmmunition` | Blood Ammunition | PURPLE+RED | Action | 1 | `{P:1, R:1}` | — | — |
| 38 | `base.BloodfireDemolitionist` | Bloodfire Demolitionist | PURPLE+RED | Unit | 3 | `{P:1, R:2}` | — | — |
| 39 | `base.Bloodrunner` | Bloodrunner | PURPLE+RED | Unit | 1 | `{P:1, R:1}` | — | Created by `base.TheBloodworks` |
| 40 | `base.CrimsonWarmonger` | Crimson Warmonger | PURPLE+RED | Unit | 6 | `{P:2, R:3}` | — | Creates `base.Stormtrooper`; **in `AiPlayer.DEFAULT_DECKLIST`** |
| 41 | `base.DoomsdayCultist` | Doomsday Cultist | PURPLE+RED | Unit | 3 | `{P:1, R:1}` | — | — |
| 42 | `base.GravefrontRecruiter` | Gravefront Summoner | PURPLE+RED | Unit | 2 | `{P:2, R:1}` | — | Creates `token.Bat` |
| 43 | `base.LastCredit` | Desperate Bargain | PURPLE+RED | Action | 2 | `{P:1, R:1}` | — | Created by `base.RitesofRuin` |
| 44 | `base.LastStand` | Last Stand | PURPLE+RED | Action | 3 | `{P:1, R:2}` | — | — |
| 45 | `base.MassExecution` | Mass Execution | PURPLE+RED | Action | 4 | `{P:2, R:2}` | — | — |
| 46 | `base.TheBloodworks` | The Bloodworks | PURPLE+RED | Asset | 3 | `{P:2, R:1}` | — | Creates `base.Bloodrunner` |
| 47 | `base.ViolentResurrection` | Violent Resurrection | PURPLE+RED | Action | 2 | `{P:2, R:1}` | — | — |
| 48 | `base.FallenGuardian` | Fallen Guardian | PURPLE+YELLOW | Unit | 2 | `{P:1, Y:1}` | — | Created by `base.FuneralRites` |
| 49 | `base.FuneralSentinel` | Funeral Sentinel | PURPLE+YELLOW | Unit | 2 | `{P:1, Y:1}` | — | — |
| 50 | `base.LastingTribute` | Final Tribute | PURPLE+YELLOW | Action | 3 | `{P:2, Y:1}` | — | — |
| 51 | `base.MemorialWard` | Memorial Ward | PURPLE+YELLOW | Asset | 3 | `{P:1, Y:1}` | — | — |
| 52 | `base.SanctuaryofRemains` | Reliquary of the Fallen | PURPLE+YELLOW | Asset | 4 | `{P:2, Y:2}` | — | — |
| 53 | `base.CoordinatedBarrage` | Coordinated Barrage | RED+YELLOW | Action | 3 | `{R:2, Y:1}` | — | — |
| 54 | `base.CoveringFire` | Covering Fire | RED+YELLOW | Action | 2 | `{R:1, Y:1}` | — | Created by `base.CombinedArms` |
| 55 | `base.ForwardCommand` | Forward Command | RED+YELLOW | Asset | 4 | `{R:2, Y:2}` | — | — |
| 56 | `base.ShieldedSkirmisher` | Shielded Skirmisher | RED+YELLOW | Unit | 2 | `{R:1, Y:1}` | — | — |
| 57 | `base.VanguardCaptain` | Vanguard Captain | RED+YELLOW | Unit | 3 | `{R:1, Y:1}` | — | — |

### 2.3 Multi-Color Tomes Inventory (20 Dual-Color + 1 Five-Color)

All Tomes have `knowledgeRequirements: {}` and `generatedOnly: false`.

#### A. Pure Dual-Color Tomes (10 cards — `Study: Gain {X}{Y}.`)

| # | Card ID | Display Name | Colors Granted | Rules Text |
| ---: | --- | --- | --- | --- |
| 1 | `base.TransformYourself` | Theories of Mutation | `B+G` | `Study: Gain {B}{G}.` |
| 2 | `base.NeuromancyVolI` | Neuromancy Vol. I | `B+P` | `Study: Gain {B}{P}.` |
| 3 | `base.ArtofWar` | Art of War | `B+R` | `Study: Gain {B}{R}.` |
| 4 | `base.EndlessSkies` | Systems Engineering | `B+Y` | `Study: Gain {B}{Y}.` |
| 5 | `base.DarkPhonebook` | Anatomy of the Dead | `G+P` | `Study: Gain {G}{P}.` |
| 6 | `base.DestructiveLeadership` | Biology of Warfare | `G+R` | `Study: Gain {G}{R}.` |
| 7 | `base.Naturality` | Biological Engineering | `G+Y` | `Study: Gain {G}{Y}.` |
| 8 | `base.HorrorsinBattle` | Horrors in Battle | `P+R` | `Study: Gain {P}{R}.` |
| 9 | `base.EternalLaw` | Eternal Law | `P+Y` | `Study: Gain {P}{Y}.` |
| 10 | `base.JustWar` | Just War | `R+Y` | `Study: Gain {R}{Y}.` |

#### B. Dual-Color Choice + Creation Tomes (10 cards — Create a Multicolored Card)

| # | Card ID | Display Name | Colors | Created Multicolored Card |
| ---: | --- | --- | --- | --- |
| 1 | `base.Bioinformatics` | Bioinformatics | `B` or `G` | `base.DirectedEvolution` (`Directed Evolution`) |
| 2 | `base.OccultSciences` | Occult Sciences | `B` or `P` | `base.ForbiddenAutopsy` (`Forbidden Autopsy`) |
| 3 | `base.BallisticTheory` | Ballistic Theory | `B` or `R` | `base.CombustionFormula` (`Precision Detonation`) |
| 4 | `base.PredictiveDefense` | Predictive Defense | `B` or `Y` | `base.DefensiveCalculation` (`Defensive Calculation`) |
| 5 | `base.Necrobiology` | Necrobiology | `G` or `P` | `base.RecycledBiomass` (`Recycled Biomass`) |
| 6 | `base.CombatEvolution` | Combat Evolution | `G` or `R` | `base.FrenziedMutation` (`Frenzied Mutation`) |
| 7 | `base.BiologicalFortification` | Biological Fortification | `G` or `Y` | `base.ReinforcedTissue` (`Reinforced Tissue`) |
| 8 | `base.RitesofRuin` | Rites of Ruin | `P` or `R` | `base.LastCredit` (`Desperate Bargain`) |
| 9 | `base.FuneralRites` | Funeral Rites | `P` or `Y` | `base.FallenGuardian` (`Fallen Guardian`) |
| 10 | `base.CombinedArms` | Combined Arms | `R` or `Y` | `base.CoveringFire` (`Covering Fire`) |

#### C. Five-Color Tome (1 card — for awareness)

| # | Card ID | Display Name | Colors | Rules Text |
| ---: | --- | --- | --- | --- |
| 1 | `base.UniversalCompendium` | Universal Compendium | `B/G/P/R/Y` | `Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1.` |

---

## 3. Cross-Stack Impact Map

### 3.1 Catalogue (`Guides/omen_cards.json`)
- Top-level currently has `"set": "base"` and `"cards": [...]`; individual card objects do **not** currently carry a `"set"` field.
- Adding per-card `"set": "base"` / `"set": "<set2_code>"` (and optionally a top-level `"sets"` metadata array) makes multi-set membership explicit across Server, Client, Website, and Scripts regardless of whether card IDs keep the `base.` prefix or migrate to `<set2_code>.`.

### 3.2 Server (`Server/`)
- **Card Registration & Resolution (`Server/src/main/java/com/visitor/helpers/HelperFunctions.java`):**
  - `COLLECTION_SET = "base"` (line 27) is the sole scanned package for `getCardAliasMap()`, `getCollection()`, `Deck`, and `Draft`.
  - `resolveCardName()` and `createCardDirect()` load classes via `Class.forName("com.visitor.sets." + cardName)`.
  - If Set 2 cards remain in `com.visitor.sets.base` (Option 1A), reflection and `Card.freshCopy()` work unchanged, and `Card` only needs a `getSetCode()` override / catalogue-driven set metadata. If moved to `com.visitor.sets.<set2>` (Option 1B), `HelperFunctions` must scan multiple set packages and maintain a legacy `base.<Card>` -> `<set2>.<Card>` alias map.
- **Protobuf Serialization (`Server/src/main/java/com/visitor/card/Card.java`):**
  - `toCardMessage()` (lines 1025–1029) currently computes `.setSet(set)` from `this.getClass().getPackageName()` (`base`). If Set 2 cards stay in `com.visitor.sets.base`, `toCardMessage()` must emit the card's logical set (or separate `set` vs. art-folder field) rather than assuming package name == set.
- **Constructed Deck Validation (`Server/src/main/java/com/visitor/game/Deck.java`):**
  - `validateConstructedDecklist()` (lines 89–142) enforces `canonical.startsWith(HelperFunctions.COLLECTION_SET + ".")` (line 122). Must be updated to check active legal sets for the selected format.
- **Draft Pool (`Server/src/main/java/com/visitor/game/Draft.java`):**
  - `cardClasses` (lines 31–32) statically scans `com.visitor.sets.base` minus `Deck.isGeneratedOnly()`. Must be parameterized by set/format pool (Set 1 only vs. Set 1+2).
- **Server Endpoints & AI (`Server/src/main/java/com/visitor/server/GameServer.java`, `GeneralEndpoint.java`, `AiPlayer.java`):**
  - `GeneralEndpoint.java:113` returns `HelperFunctions.getCollection()` to the Client DeckBuilder.
  - `GameServer.java:445,467,509,540,542` constructs Drafts and validates Constructed & AI decklists.
  - **`AiPlayer.java:26`:** `DEFAULT_DECKLIST` contains `"3;base.CrimsonWarmonger"` (PURPLE+RED). If Set 1-only Constructed is the default (or if IDs change to `set2.*`), `AiPlayer.DEFAULT_DECKLIST` must replace `base.CrimsonWarmonger` with a Set 1 mono-RED card (or update its ID).
- **Server Tests (`Server/src/test/java/com/visitor/`):**
  - `sets/OmenCards001CatalogueRegressionTest.java` (lines 85, 90): asserts exact `257` cards in `omen_cards.json` and `257` classes in `com.visitor.sets.base`.
  - `game/CardCatalogTest.java`: asserts `AiPlayer` deck cards live in `com.visitor.sets.base` (line 20), `Draft.cardClasses` construction (line 43), and exported draft lines contain `;base.` (line 89).
  - `game/DeckTest.java`, `game/DraftAiTest.java`, `server/GameServerConstructedQueueTest.java`, `server/GameServerDraftQueueTest.java`: reference `base.*` cards and Constructed/Draft pools.

### 3.3 Client (`Client/`)
- **Starter Decks (`Client/decks/*.deck`):** All 5 decks (`Blue`, `Green`, `Purple`, `Red`, `Yellow`) are strictly mono-color — **0 multicolored cards, 0 dual-color Tomes**. Zero starter deck breakage!
- **Artwork Path Resolution (`Client/src/GlobalScripts/CardScript.gd`, `Client/src/Startup/CardArtDownloader.gd`):**
  - `CardScript.gd:187–192`: resolves `res://assets/card-images/<set_name>/<card_name>.png` and `user://card-art/<set_name>/<card_name>.png` using `card.get_set()` from protobuf `CardP`.
  - `CardArtDownloader.gd:107–112`: derives `set_name = id.get_slice(".", 0)` from `omen_cards.json` and fetches `Card Art/<set_name>/<card_name>.png` from GitHub.
  - **Coupling warning:** If `CardP.set` changes to `"set2"` while `Card Art/` stays under `Card Art/base/` (or vice versa), `CardScript.gd` and `CardArtDownloader.gd` must agree on whether art paths use `card.id` prefix or `card.set`.
- **Related Card Previews (`Client/src/Cards/RelatedCardPreview.gd`):**
  - Hardcodes `base.*` IDs for all 10 dual-color choice Tomes (lines 73–101), `Crimson Warmonger` (line 10), and `The Bloodworks` (line 34). Must be updated if IDs change to `set2.*`.
- **Collection & DeckBuilder UI (`Client/src/DeckBuilder/`):**
  - `FilterButtons.gd` currently filters by color and card type only — **no Set filter exists yet**. Phase 2 should add a Set filter control (e.g., All / Set 1 / Set 2) in `DeckBuilder.tscn` + `FilterButtons.gd` / `Collection.gd`.
  - `Decklist.gd:12` already groups copies by `card.get_name()` and `card.get_set()`.
- **Client Tests (`Client/tests/`):** `suite_deck_collection.gd`, `suite_draft_builder.gd`, `suite_card_ui_controls.gd`, `suite_touch_controls.gd`, `integration_smoke.gd`, `regression.gd` construct mock `CardP` with `set = "base"` and `base.*` IDs.

### 3.4 Artwork & Tooling (`Card Art/`, `Scripts/`, `.github/workflows/`)
- **`Card Art/base/`:** Contains all 257 PNGs in a single directory.
- **`Scripts/artwork_audit.py:16–20`:** Computes expected path as `f"{group}/{name}.png"` where `group = card["id"].partition(".")[0]`. Any ID prefix change requires moving PNGs under `Card Art/<set2>/` OR updating `artwork_audit.py` to use an explicit art-path rule.
- **`Scripts/run_backend_integration.py:218,224`:** Hardcodes staging `for folder in ("base", "placeholders"):`. Must include `<set2>` if `Card Art/` is partitioned by set.
- **`Scripts/test_impact.py:19`:** `SET_CARD = re.compile(r"Server/src/main/java/com/visitor/sets/(?:base|token)/([A-Za-z0-9_]+)\.java")`. Must include `<set2>` if a new Java set package is added.
- **`.github/workflows/desktop-exports.yml:100–101`:** Copies `Card Art/base/.` into `Client/assets/card-images/`. Must be updated if `Card Art/` adds a Set 2 subfolder.

### 3.5 Website (`Website/`)
- **`Website/cards.html` & `Website/app.js`:**
  - Currently displays a static `DATABASE / BASE SET` badge (`cards.html:40`) and has **no Set filter dropdown**. Phase 2 should add a Set filter (`set-filter`: All Sets / Set 1 / Set 2) synced with URL query params and `reset-filters`.
  - `app.js:64–65` reads `artManifest[card.id]` (generated by `Website/optimise-art.py`).
- **`Website/sync-art.py:8–11` & `Website/optimise-art.py:10`:**
  - Both derive the source art path from `c['id'].split('.', 1)[0] + '/' + c['name'] + '.png'`.
  - **External dependency:** `sync-art.py:50` downloads missing art from Google Drive folder `1WSF5v_nwU24isfVdMM6Vt4LBmwcoqtDA`, which is organized under `base/` (or root display names). Changing `card.id` prefix to `set2.` would require either updating the Drive folder structure or keeping a fallback lookup in `sync-art.py`.
- **`Website/check-site.py`:** Validates internal HTML links/anchors only (no hardcoded set assumptions).

---

## 4. Mandatory Set 2 Design Decisions (Awaiting Explicit User Sign-Off)

Per `AGENTS.md` §2 and `goals/OMEN-SET-001.md`, Phase 2 implementation is blocked on explicit user approval of the following **4 design decisions**:

### Decision 1 — Card ID Stability vs. Set Prefix
- **Ambiguity:** Should Set 2 cards keep their existing `base.<Card>` IDs (with a new `"set": "<set2_code>"` metadata field) or migrate their canonical IDs and Java packages to `<set2_code>.<Card>`?
- **Options:**
  - **Option 1A (Recommended) — Stable `base.<Card>` IDs + explicit `"set"` metadata:** Keep all card IDs (`base.<Card>`), Java classes (`com.visitor.sets.base.*`), and `Card Art/base/*.png` paths stable; add `"set": "base"` vs. `"set": "<set2_code>"` to every card in `Guides/omen_cards.json` and expose `getSetCode()` on `Card`.
    - *Pros:* Zero breakage to saved decks, replays, `RelatedCardPreview.gd`, `Card Art/base/`, `CardArtDownloader.gd`, Google Drive `sync-art.py`, or `AGENTS.md` §5 ("Preserve `com.visitor` packages and stable card IDs (`base.*`)").
    - *Cons:* Card ID prefix (`base.`) becomes a legacy namespace rather than matching the logical set code; `CardScript.gd` must resolve art via card ID prefix (or keep `CardP.set` vs. art folder distinct).
  - **Option 1B — Migrate IDs to `<set2_code>.<Card>` + Java package `com.visitor.sets.<set2_code>` + legacy alias map:** Rename all Set 2 card IDs, move Java classes to `com.visitor.sets.<set2_code>`, move PNGs to `Card Art/<set2_code>/`, and add a `base.<Card>` -> `<set2_code>.<Card>` alias map in `HelperFunctions.resolveCardName()`.
    - *Pros:* Clean 1:1 correspondence between card ID prefix, Java package, `CardP.set`, and `Card Art/<set>/`.
    - *Cons:* High cross-stack churn (Server reflection, `Card Art/` moves, `desktop-exports.yml`, `run_backend_integration.py`, `test_impact.py`, `RelatedCardPreview.gd`, `Website/sync-art.py` Drive folder, and existing saved client `.deck` files).
- **Recommendation:** **Option 1A** (aligns directly with `AGENTS.md` §5's stable `base.*` card ID invariant and avoids breaking external Google Drive art sync and saved deck files).

### Decision 2 — Set 2 Identifier & Display Name
- **Ambiguity:** What canonical machine identifier (e.g., `"set2"`) and player-facing display name (e.g., `"Set 2"` vs. a named expansion) should be used in `Guides/omen_cards.json`, Client UI filters, and Website gallery badges?
- **Options:**
  - **Option 2A (Recommended):** Machine code `"set2"`, display name `"Set 2"` (with Set 1 remaining code `"base"`, display name `"Base Set"` / `"Set 1"`). Easy to rename display label later without schema churn.
  - **Option 2B:** Named expansion code & title (e.g., `"convergence"` / `"Convergence"` or another user-chosen lore title).
- **Recommendation:** **Option 2A** (`"set2"` / `"Set 2"`) unless a specific lore expansion title is already chosen.

### Decision 3 — Dual-Color Tomes Placement
- **Ambiguity:** `Guides/omen_cards.json` contains **two distinct cycles** of dual-color Tomes (10 pure `Gain {X}{Y}` + 10 choice-and-create `Gain {X} or {Y}. Create <Multicolored Card>`), plus 1 five-color Tome (`UniversalCompendium`). Which Tomes move to Set 2 vs. stay in Set 1?
- **Options:**
  - **Option 3A (Recommended) — Split by card creation:**
    - Move the **10 Dual-Color Choice + Creation Tomes** to **Set 2** (total Set 2 = **67 cards**: 57 multicolored + 10 creation Tomes), because every one of them creates a Set 2 multicolored card in hand.
    - Keep the **10 Pure Dual-Color Tomes (`Gain {X}{Y}`)** and **`UniversalCompendium`** in **Set 1** (total Set 1 = **190 cards**: 163 mono-color + 15 mono Tomes + 10 pure dual Tomes + 1 five-color Tome + 1 colorless `Cheap Shot`), so Set 1 two-color decks built from two mono-color factions still have clean knowledge fixing.
  - **Option 3B — Move ALL 20 Dual-Color Tomes to Set 2:** Total Set 2 = **77 cards** (57 multicolored + 20 dual-color Tomes); Set 1 = **180 cards** (only `UniversalCompendium` remains for multi-color fixing in Set 1).
  - **Option 3C — Keep ALL 20 Dual-Color Tomes in Set 1:** Total Set 2 = **57 cards**; Set 1 = **200 cards**. *Risk:* The 10 choice Tomes in Set 1 would still create Set 2 multicolored cards during Set 1-only games/drafts.
- **Recommendation:** **Option 3A** (preserves Set 1 two-color deckbuilding via pure dual Tomes while preventing Set 1-only formats from leaking Set 2 multicolored cards).

### Decision 4 — Draft & Constructed Format Legality Defaults
- **Ambiguity:** Once Set 2 exists, what should the default legal pool be for Constructed queues, AI matches, and Draft?
- **Options:**
  - **Option 4A (Recommended) — Set 1 Only by default, with explicit Set 1+2 toggle/format option:**
    - Draft and Constructed default to **Set 1 (`base`) only** (matching the goal's motivation to separate multicolored cards into Set 2), while adding an explicit format/set-pool parameter (`base` vs. `all` / `base+set2`) so Set 1+2 queues/drafts and DeckBuilder viewing are supported cleanly.
    - Requires replacing `3;base.CrimsonWarmonger` in `AiPlayer.DEFAULT_DECKLIST` with a Set 1 mono-RED card (e.g., `3;base.WeaponsDevelopmentFacility` or another Set 1 Red finisher) so AI Constructed validation passes in Set 1-only mode.
  - **Option 4B — Set 1 + Set 2 legal by default (tag/filter only):** Both sets remain legal in Constructed and Draft by default; Set 2 is purely a collection/gallery filter and future rotation boundary.
    - *Risk:* Does not actually separate multicolored cards out of Set 1 Draft/Constructed gameplay unless a separate Set 1-only queue is selected.
- **Recommendation:** **Option 4A** (Set 1-only default + opt-in Set 1+2 pool, plus replacing `base.CrimsonWarmonger` in `AiPlayer.DEFAULT_DECKLIST`).

---

## 5. Phase 2 Execution Checklist (Post-Approval)

Once Decisions 1–4 are approved and recorded in `goals/OMEN-SET-001.md`:
1. Update `Guides/omen_cards.json` with per-card `"set"` metadata (and IDs/packages if Option 1B).
2. Update Server (`HelperFunctions`, `Card`, `Deck`, `Draft`, `GameServer`, `AiPlayer`, and `OmenCards001CatalogueRegressionTest` / `CardCatalogTest` / `DeckTest`).
3. Update Client (`DeckBuilder` set filter, `CardScript.gd`, `CardArtDownloader.gd`, `RelatedCardPreview.gd`, and headless suites).
4. Update `Card Art/` (if Option 1B), `Scripts/artwork_audit.py`, `Scripts/run_backend_integration.py`, `Scripts/test_impact.py`, and `Website/` (`cards.html`, `app.js`, `sync-art.py`, `optimise-art.py`).
5. Run full local verification (`mvn -B -o test`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/artwork_audit.py`, `Scripts/client_asset_audit.py`, and `python3 -B -W error -m unittest discover -s Scripts -v`).
