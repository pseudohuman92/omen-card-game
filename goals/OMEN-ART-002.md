# Goal: OMEN-ART-002 — Card Artwork Inspection & Regeneration

- **Goal ID:** `OMEN-ART-002`
- **Status:** `Complete` (User approved Tier 1 + Tier 2, deferring Tier 3 to a follow-up art polish pass; all 2 orphans deleted, 22 Tier 1 crops + 7 Tier 2 regenerations visually inspected & verified 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-art-002`
- **Dependencies:** `OMEN-ART-QA-002` (done)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for metadata/audit triage)
- **Declared Write Prefixes:**
  - `Card Art/`
  - `goals/OMEN-ART-002.md`
- **Parallelism:** Disjoint from `Server/`, `Client/src/`, `Website/`, `.github/`, and `Scripts/`; safe to run in parallel with Server/CI/Docs goals.

## Scope & Standing Invariants

Inspect all 257 OMEN card illustrations under `Card Art/` against `Guides/omen_cards.json`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/design_ideas.md`, and `Scripts/artwork_audit.py` findings, identify defective, off-theme, misframed, bordered, orphaned, or low-quality artwork, and regenerate replacements where necessary.

- **Known `OMEN-ART-QA-002` audit baseline (2026-12-10):** `total=257`, `existing=257`, `missing=0`, `orphaned=2` (`base/Path of Enlightment.png`, `base/Sky Marcher.png`), `exact_duplicates=0`, `border review candidates=7` (`possible_black_border:bottom` x6, `possible_black_border:top` x1).
- **Non-negotiable invariants:**
  - Preserve exact PNG `5:7` card-art canvas dimensions and padding (no unintended borders, cropping artifacts, embedded text, or aspect-ratio drift).
  - Match each card's faction palette, tone, subject, and identity from `Guides/omen_cards.json` and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.
  - Visually inspect every regenerated PNG locally (and sample in-client card rendering under `xvfb-run -a` if needed) before accepting.
  - Escalate before deleting/renaming orphaned files if ambiguous, and halt for explicit user approval before merging any change that touches deployment-triggering paths (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`).

## Acceptance Criteria

- [x] Run `python3 -B -W error Scripts/artwork_audit.py` and visually inspect the card art catalog (starting with all 7 flagged border-review candidates, the 2 orphaned files, and systematic faction-by-faction visual review across `Card Art/`). *(Completed 2026-12-10: all 257 PNGs inspected via 11 contact sheets + full-resolution close-ups + pixel-level edge/seam scan.)*
- [x] Compile a clear triage list of cards requiring regeneration (defect category: black borders/framing, off-theme/faction mismatch, anatomy/artifact flaws, low clarity, or mismatch with current `Guides/omen_cards.json` name/type/flavor) and confirm any ambiguous replacements with the user. *(User approved Tier 1 + Tier 2; Tier 3 deferred to follow-up art polish pass.)*
- [x] Regenerate every approved/necessary card illustration adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and exact `5:7` PNG dimensions/padding, inspecting each output visually before replacing the file under `Card Art/`. *(Tier 1 22-card lossless 5:7 crops + Tier 2 7-card regenerations completed, center-cropped to exact `750x1050` 5:7 PNGs, and visually verified 2026-12-11.)*
- [x] Resolve the 2 orphaned artwork entries cleanly and record the final audit summary in `goals/OMEN-ART-002.md` (`Guides/archive/OMEN_Card_Artwork_Status.txt` is archived; `Scripts/artwork_audit.py` is authoritative). *(Deleted `Card Art/base/Path of Enlightment.png` and `Card Art/base/Sky Marcher.png`; `orphaned=0` verified.)*
- [x] Re-run `python3 -B -W error Scripts/artwork_audit.py` and `python3 -B -W error -m unittest discover -s Scripts -v` with 0 missing assets, 0 unintended borders, 0 duplicates, and all tests passing. *(Verified 2026-12-11: `total=257`, `existing=257`, `missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`; `Scripts` unittest OK.)*

---

## Phase 1 Full Audit & Visual Triage Report (2026-12-10)

**Verification command:** `python3 -B -W error Scripts/artwork_audit.py` (exit 0)
- **Catalog totals:** `total=257`, `existing=257`, `missing=0`, `exact_duplicates=0`, `orphaned=2`, `audit_flagged_borders=7`.
- **Dimension distribution (all 257 are exact 5:7):** `750x1050` (73), `700x980` (96), `595x833` (3), `505x707` (4), `250x350` (41), `245x343` (35), `240x336` (1), `225x315` (1), `200x280` (2), `190x266` (1).
- **No Card Art/ files modified yet** — awaiting user approval on deletions, crops, and regeneration scope.

### 1. Seven `artwork_audit.py` Black-Border Candidates (7/7 True Positives — Must Fix)

All 7 are **true unintended black strips** (3–5 px) from batch grid extraction, not dark artwork. All 7 can be fixed losslessly by trimming the black strip + proportional side trim to preserve `5:7` and resizing back to `750x1050` (note: `Biological Engineering` also has a legacy-name subject mismatch; see §5).

| File (`Card Art/`) | Card ID | Size | Exact Pixel Measurement | Verdict & Recommended Action |
|---|---|---|---|---|
| `base/Accelerated Mutation.png` | `base.AcceleratedMutation` | 750×1050 | Bottom 5 rows mean 0.7–3.8 (max ≤11) | **True black border** → Crop bottom 6 px (5:7) & rescale to 750×1050 |
| `base/Biological Engineering.png` | `base.Naturality` | 750×1050 | Bottom 4 rows mean 0.1–0.7 (max ≤15) | **True black border** (+ legacy stag art; see §5) → Crop or Regenerate |
| `base/Bonebreaker.png` | `base.Bonebreaker` | 750×1050 | Bottom 5 rows mean 1.5–5.7 (max ≤15) | **True black border** → Crop bottom 6 px (5:7) & rescale to 750×1050 |
| `base/Eternal Law.png` | `base.EternalLaw` | 750×1050 | Top 3 rows mean 0.4–4.7 (max ≤23) | **True black border** → Crop top 4 px (5:7) & rescale to 750×1050 |
| `base/Mutagenic Serum.png` | `base.ExperimentalSerum` | 750×1050 | Bottom 5 rows mean 0.2–4.2 (max ≤9) | **True black border** → Crop bottom 6 px (5:7) & rescale to 750×1050 |
| `base/Patient Zero.png` | `base.PatientZero` | 750×1050 | Bottom 5 rows mean 1.0–5.4 (max ≤20) | **True black border** → Crop bottom 6 px (5:7) & rescale to 750×1050 |
| `base/Pitborn Bruiser.png` | `base.PitbornBruiser` | 750×1050 | Bottom 5 rows mean 0.4–3.6 (max ≤9) | **True black border** → Crop bottom 6 px (5:7) & rescale to 750×1050 |

### 2. Two Orphaned Files (Requires User Sign-Off)

| File (`Card Art/`) | Size | Visual & Spec Findings | Recommended Action |
|---|---|---|---|
| `base/Path of Enlightment.png` | 640×640 (1:1) | Misspelled legacy art for `base.PathofEnlightenment`, renamed to `Doctrine of Order` (already has `Doctrine of Order.png`, 750×1050). Off-aesthetic colorful cosmic open book with pencils on white table, wrong aspect ratio. | **Delete** |
| `base/Sky Marcher.png` | 750×1050 | Ash-styled red-marked military gunship flying over ruined city with soft blurred top/bottom letterbox bands. Not referenced anywhere in `Guides/omen_cards.json` or `Server/` (retired/removed card; `Dropship` and `Troop Carrier` already have distinct art). | **Delete** |

### 3. Nine Severe Neighboring-Card Crop Bleeds (Must Fix — Missed by `artwork_audit.py`)

Visual inspection + internal-seam scan discovered **9 cards** with visible black/white grid separators and slices of adjacent cards bleeding into the frame:

| File (`Card Art/`) | Card ID | Exact Seam Location | Defect Description | Recommended Action |
|---|---|---|---|---|
| `base/Alpha Predator.png` | `base.AlphaPredator` | Right x=649..655 (**101 px / 13.5%**) | Vertical black bar + slice of another card on right edge | Crop right 105 px (5:7) or Regenerate |
| `base/Doctrine of Order.png` | `base.PathofEnlightenment` | Bottom y=953 (**97 px / 9.2%**) | Black bar + blood-spattered neighboring card at bottom (+ legacy monk art) | Crop bottom 100 px (5:7) or Regenerate |
| `base/Horrors in Battle.png` | `base.HorrorsinBattle` | Bottom y=946 (**104 px / 9.9%**) | Black+white grid bar + neighboring card at bottom | Crop bottom 108 px (5:7) & rescale |
| `base/Neuromancy Vol. I.png` | `base.NeuromancyVolI` | Bottom y=983 (**67 px / 6.4%**) | Black+white grid bar + neighboring card at bottom | Crop bottom 70 px (5:7) & rescale |
| `base/Principles of Adaptation.png` | `base.PersonalRelations` | Bottom y=854 (**196 px / 18.7%**) | Thick black+white bar + bald man's forehead at bottom (+ legacy handshake art; see §5) | **Regenerate** (too deep to crop cleanly + subject mismatch) |
| `base/Tactical Briefing.png` | `base.TacticalBriefing` | Bottom y=947 (**103 px / 9.8%**) | Black bar + glowing red neighboring card at bottom | Crop bottom 108 px (5:7) & rescale |
| `base/The Book of Blood.png` | `base.MysticalMixology` | Bottom y=1014 (**36 px / 3.4%**) | White grid bar + neighboring card at bottom (+ legacy alchemy flask art; see §5) | Crop bottom 40 px (5:7) or Regenerate |
| `base/Theories of Mutation.png` | `base.TransformYourself` | Bottom y=884 (**166 px / 15.8%**) | Black+white grid bar + neighboring card's hair at bottom | **Regenerate** (or deep 16% crop if acceptable) |
| `base/Xenoengineering.png` | `base.Xenoengineering` | Bottom y=951 (**99 px / 9.4%**) | Black bar + blood-spattered neighboring card at bottom | Crop bottom 102 px (5:7) & rescale |

### 4. Nine 2-px White-Edge Separator Bleeds (Must Fix — Deterministic 5:7 Crop)

Outer column pixel scan caught **9 `700x980` cards** with a crisp 2-px white separator line left over from 4×4 batch cropping (col 0 or col 699 mean 224–234, dropping to 18–75 by col 2):
- **Left edge (`col 0..1`):** `Predatory Instinct`, `Natural Selection`, `Regenerative Chamber`, `Grave Retrieval`, `Defense Network`, `Emergency Resupply`
- **Right edge (`col 698..699`):** `Evolutionary Crucible`, `Soul Archivist`, `Combat Supplies`
- *(False positives verified clean: `Shielded Skirmisher`, `Forward Command` — bright sky/glow across all columns.)*
- **Recommended Action:** Trim 3 px on affected edge + proportional 5:7 trim & rescale to `700x980`.

### 5. Card Identity / Legacy-Name Mismatches (User Decision: Regenerate vs. Keep)

Several illustrations were clearly generated for pre-rename card names (matching their `base.*` IDs) rather than current `Guides/omen_cards.json` names:
- **Must-Review Clear Mismatches (6):**
  1. `base/Anatomy of the Dead.png` (`base.DarkPhonebook`, Tome `{G}{P}`): Depicts a **vintage rotary telephone** on a noir book cover with cigarettes/photos.
  2. `base/Biological Engineering.png` (`base.Naturality`, Tome `{G}{Y}`): Depicts a peaceful stag in overgrown ruins (also violates Strain's "avoid peaceful forest-druid imagery" guideline + has bottom black border).
  3. `base/Biology of Warfare.png` (`base.DestructiveLeadership`, Tome `{G}{R}`): Depicts a Soviet-style political leader raising an arm on a red propaganda book cover, unrelated to biology.
  4. `base/Principles of Adaptation.png` (`base.PersonalRelations`, Tome `{G}{G}`): Depicts silhouetted people shaking hands in front of a city (+ severe 18.7% bottom crop bleed).
  5. `base/Guardian Drone.png` (`base.AirBlaster`, Unit): Depicts an armored human soldier firing a cannon at a flying person, **not a drone** (+ soft blurred letterbox).
  6. `base/Mobile Fortress.png` (`base.Fortress`, Unit): Depicts a stationary stone castle/fortress on a cliff over a waterfall, **not a mobile fortress** (+ soft blurred letterbox).
- **Optional / Mild Mismatches (4):**
  - `base/The Book of Blood.png` (`base.MysticalMixology`, Tome `{P}{P}`): Purple alchemy flask cover (+ 3.4% bottom bleed).
  - `base/Doctrine of Order.png` (`base.PathofEnlightenment`, Tome `{Y}{Y}`): Meditating monk cover (+ 9.2% bottom bleed).
  - `base/Exalted Pactkeeper.png` & `base/Infernal Accountant.png`: Generic horned fantasy demons (mild tension with OMEN's contemporary dark-realism aesthetic).

### 6. Blurred Top/Bottom Letterbox Framing (49 Cards — Scope Decision Needed)

49 landscape/square illustrations were padded to `5:7` using blurred top & bottom bars:
- **Hard-edged letterbox seams (25 cards, `700x980`):** `Absolute Understanding`, `Accelerated Learning`, `Ashen Reclaimer`, `Blood Ammunition`, `Bloodfire Demolitionist`, `Bloodrunner`, `Cognitive Converter`, `Cognitive Director`, `Cognitive Transduction`, `Crimson Warmonger`, `Experimental Breakthrough`, `Experimental Drone`, `Gravefront Summoner`, `Junior Researcher`, `Last Stand`, `Mass Execution`, `Neural Analyst`, `Neural Overload`, `Parallax Entity`, `Predictive Research Lab`, `Quantum Reactor`, `Quantum Technician`, `Reality Architect`, `The Bloodworks`, `Violent Resurrection`.
- **Soft-blurred gradient padding (24 cards, `750x1050`):** `Ammo Factory`, `Barracks`, `Barrier Discharge`, `Cheap Shot`, `Dropship`, `Explosive Shot`, `Field Tactician`, `Firing Line`, `Guardian Drone`, `Hit Team`, `Incendiary Doctrine`, `Incendiary Strike`, `Interdiction`, `Mobile Fortress`, `Nuclear Blast`, `Orbital Strike`, `Puncturing Rounds`, `Recon Drone`, `Scorched Earth`, `Sentry`, `Shield Dome`, `Shock Raiders`, `Stormtrooper`, `Troop Carrier`.

### 7. Near-Duplicate Compositions (7 Pairs — Optional)

Visually distinct files (`exact_duplicates=0`), but very similar compositions/subjects:
1. `Armored Survivor` ↔ `Living Rampart`
2. `Fallen Guardian` ↔ `Funeral Sentinel`
3. `Forbidden Resurrection` ↔ `Grave Retrieval`
4. `Directorate Headquarters` ↔ `The Iron Citadel`
5. `Infamous Mercenary` ↔ `Insurgent Commander`
6. `Combat Intelligence Center` ↔ `Defensive Calculation`
7. `The Progenitor` ↔ `Undying Mutant`

### 8. Low-Resolution Assets (Informational)

81 of 257 cards are `<=250x350` (smallest: `Bone Altar` `190x266`; `Civil Defense Protocol`, `Reckless Mercenary` `200x280`; `Urban Warfare Manual` `225x315`; `Ammunition Cache` `240x336`). All satisfy exact `5:7` aspect ratio and have clean edges, so regeneration/upscaling is optional unless requested.

### Proposed Sign-Off Tiers for User Approval

- **Tier 1 (Immediate Mechanical Fixes — 0 regeneration, lossless 5:7 crop + orphan cleanup):**
  - Delete the 2 confirmed orphans (`base/Path of Enlightment.png`, `base/Sky Marcher.png`).
  - Cleanly 5:7-crop the 7 `artwork_audit.py` black-border cards + 9 2-px white-edge cards + 7 shallow crop-bleed cards (`Alpha Predator`, `Doctrine of Order`, `Horrors in Battle`, `Neuromancy Vol. I`, `Tactical Briefing`, `The Book of Blood`, `Xenoengineering`).
- **Tier 2 (High-Priority Regenerations — 7 cards):**
  - Regenerate the 2 deep crop-bleed cards (`Principles of Adaptation`, `Theories of Mutation`) + remaining 5 clear legacy-name subject mismatches (`Anatomy of the Dead`, `Biological Engineering`, `Biology of Warfare`, `Guardian Drone`, `Mobile Fortress`).
- **Tier 3 (Optional Large-Batch Scope — User Call):**
  - Hard-edged letterboxed cards (25), soft-blurred letterboxed cards (24), near-duplicate differentiation (up to 7), mild legacy-name/aesthetic updates (4), or low-res upscaling (81). *(Deferred by user to a follow-up art polish pass.)*

---

## Phase 2 Execution Log (2026-12-11)

### Tier 1 — Completed & Visually Verified
- **Deleted 2 orphaned files:** `Card Art/base/Path of Enlightment.png`, `Card Art/base/Sky Marcher.png`.
- **Clean 5:7 crop & LANCZOS rescale (22 PNGs, all visually inspected via before/after contact sheets):**
  - 6 black-border cards (`750x1050`): `Accelerated Mutation`, `Bonebreaker`, `Eternal Law`, `Mutagenic Serum`, `Patient Zero`, `Pitborn Bruiser`.
  - 9 2-px white-edge separator cards (`700x980`): `Predatory Instinct`, `Natural Selection`, `Regenerative Chamber`, `Grave Retrieval`, `Defense Network`, `Emergency Resupply`, `Evolutionary Crucible`, `Soul Archivist`, `Combat Supplies`.
  - 7 shallow crop-bleed cards (`750x1050`): `Alpha Predator`, `Doctrine of Order`, `Horrors in Battle`, `Neuromancy Vol. I`, `Tactical Briefing`, `The Book of Blood`, `Xenoengineering`.
- **Post-Tier-1 local verification:**
  - `python3 -B -W error Scripts/artwork_audit.py`: `total=257`, `existing=257`, `missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=1` (solely `base/Biological Engineering.png` `possible_black_border:bottom`, scheduled for Tier 2 regeneration).
  - `python3 -B -W error -m unittest discover -s Scripts -v`: `Ran 66 tests in 2.122s — OK`.

### Tier 2 — Completed & Visually Verified (7 Cards)
- Regenerated all 7 approved Tier 2 illustrations adhering to `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/omen_cards.json`, and exact `750x1050` (`5:7`) full-bleed PNG dimensions (visually inspected before replacing):
  1. `Principles of Adaptation` (`base.PersonalRelations`, Tome, Study: `{G}{G}` — Strain)
  2. `Theories of Mutation` (`base.TransformYourself`, Tome, Study: `{B}{G}` — Parallax/Strain)
  3. `Anatomy of the Dead` (`base.DarkPhonebook`, Tome, Study: `{G}{P}` — Strain/Covenant)
  4. `Biological Engineering` (`base.Naturality`, Tome, Study: `{G}{Y}` — Strain/Aegis)
  5. `Biology of Warfare` (`base.DestructiveLeadership`, Tome, Study: `{G}{R}` — Strain/Ash)
  6. `Guardian Drone` (`base.AirBlaster`, Unit - Machine Artillerist, cost 3 `{Y}`, 2/2 Shield 2, Mobilize — Aegis)
  7. `Mobile Fortress` (`base.Fortress`, Unit - Machine Defender, cost 5 `{Y}{Y}{Y}`, 0/5 Shield 5, Defender, Transform into Mobile Citadel — Aegis)
- **Final local verification:**
  - `python3 -B -W error Scripts/artwork_audit.py`: `total=257`, `existing=257`, `missing=0`, `orphaned=0`, `exact_duplicates=0`, `issues=0`.
  - `python3 -B -W error -m unittest discover -s Scripts -v`: `PASS` (all tests OK).
- **Tier 3:** Deferred by user to a follow-up art polish pass.


