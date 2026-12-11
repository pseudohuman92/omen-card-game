# Goal: OMEN-WEB-002 — Modern Card Game Webpage Redesign (incl. Folded `WEB-001` Sync & `sync-art.py`)

- **Goal ID:** `OMEN-WEB-002`
- **Status:** `Done — Phase 2 Complete & Locally Verified (2026-12-11)` (Wave 5A; P2 — absorbs `OMEN-WEB-001` rules sync, `sync-art.py` Drive removal, and `check-site.py` guards)
- **Priority:** `P2`
- **Branch:** `work/omen-web-002`
- **Dependencies:** `OMEN-RULES-001` (done), `OMEN-ART-GUIDE-001` (done), `OMEN-LORE-002` (Aegis org lore + canon hygiene)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Website/`
  - `goals/OMEN-WEB-002.md`
- **Parallelism:** Disjoint from `Server/`, `Client/`, `Card Art/`, `Guides/`, `.github/`. (`pages.yml` is manual `workflow_dispatch`-only.)

## Scope & Standing Invariants

Redesign `Website/` once cleanly into a polished, modern digital card-game website aligned with the revised `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Lore/`, and dynamic `Guides/omen_cards.json` (absorbing all remaining `OMEN-WEB-001` / `OMEN-ART-001` website hygiene):
1. **Modern Card-Game Design & IA:** Atmospheric hero showcasing OMEN's 5 distinct factions and signature card art, interactive faction showcase, fast filterable Card Gallery (faction/type/cost/keyword search + high-res card modal), accurate How-to-Play / Rules overview (zero stale *"Adapt and Harvest"* disclaimers or `Visitor%20-%20...` placeholders), Lore hub, and Download/Play CTA — responsive across desktop and mobile.
2. **Design Approval Gate:** Present layout architecture, visual mockups, and palette/typography system for explicit user approval before rewriting production `Website/` pages. *(Approved 2026-12-11: Option A for all four choices `D1`–`D4`.)*
3. **Retire Google Drive `sync-art.py` & Harden `check-site.py` (folded from `OMEN-WEB-001`):** Replace Google Drive logic in `Website/sync-art.py` with direct repo/raw-GitHub `Card Art/` syncing; extend `Website/check-site.py` to fail on broken links, retired OMEN terms (`Research`/`Graft`/`Visitor` placeholders), and `Guides/omen_cards.json` drift; update `Website/smoke-test.cjs` for new routes/selectors.

## Acceptance Criteria

- [x] Audit existing `Website/` pages/assets and present a modern card-game redesign proposal (layout, typography, per-faction palette, interactive card gallery) for user approval. *(Phase 1 complete; user approved Option A for `D1`–`D4` on 2026-12-11.)*
- [x] Implement the redesigned responsive website under `Website/` reflecting current OMEN mechanics with zero retired terms, zero `Visitor` placeholders, and Drive-free `Website/sync-art.py`.
- [x] Harden `Website/check-site.py` for link integrity, retired-term checks, and dynamic `Guides/omen_cards.json` consistency; capture and locally inspect desktop & mobile Playwright screenshots; pass `Website/check-site.py`, `Website/smoke-test.cjs`, and `python3 -B -W error -m unittest discover -s Scripts -v`.

---

## Phase 1 Audit — Existing `Website/` Inventory & Defects (2026-12-11)

### 1.1 File Inventory (35 files under `Website/`)
- **Core Pages (9):** `index.html`, `cards.html`, `factions.html`, `rules.html`, `lore.html`, `learn.html`, `learn-games.html`, `tutorial.html`, `quiz.html`
- **Crossover Guides (11):** `learn-eternal.html`, `learn-flesh-and-blood.html`, `learn-hearthstone.html`, `learn-lorcana.html`, `learn-magic.html`, `learn-one-piece.html`, `learn-pokemon.html`, `learn-riftbound.html`, `learn-runeterra.html`, `learn-star-wars.html`, `learn-yugioh.html`
- **Styles & Scripts (7):** `styles.css`, `learn.css`, `lore.css`, `quiz.css`, `app.js`, `lessons.js`, `quiz.js`
- **Tooling & Docs (8):** `sync-art.py`, `check-site.py`, `optimise-art.py`, `smoke-test.cjs`, `browser-report.cjs`, `DESIGN.md`, `README.md`, `.impeccable/design.json`
- **Card Art Reality Check:** `Guides/omen_cards.json` has **257** cards; `Card Art/base/` has **257/257** PNGs (plus 3 in `Card Art/token/` and 8 in `Card Art/placeholders/`), whereas `Client/assets/card-images/` currently has **0** PNGs.

### 1.2 Confirmed Defects & Canon/Rules Drift
1. **Stale Rules Disclaimers & Color-Pie / Keyword Violations:**
   - `Website/rules.html`: Contains obsolete `.source-note`: *"Adapt and Harvest require implementation confirmation. Research and Graft are retired. Action/Fast, Insight, Forecast, Debt, Transform and revised Tomes describe intended design; runtime migration is pending. The Aegis expansion and revised Shield timing are approved design rules; implementation has not been independently verified."* Body prose also still notes `"Research is retired."`
   - `Website/factions.html`: Lists **Trample** under **Ash Front** (`Blitz, Trample, attack triggers...`), directly violating OMEN's standing invariant (**Ash has no Trample on Red cards, incl. hybrids**). Lists **Adapt, Harvest** under **Primordial Strain** (`Adapt, Harvest, Transform, Regenerate and Killer`).
   - `Website/factions.html` & `Website/index.html`: Use legacy mottos instead of canonical mottos from `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (*"Record what cannot agree"*, *"No body is owed to anyone"*, *"A promise survives its speaker"*, *"Nothing built above us without us"*, *"Continuity is care"*).
2. **`Visitor` Placeholders & Obsolete External Repo Links:**
   - `Website/index.html` (5×) & `Website/factions.html` (5×): Reference `assets/client/card-backs/Visitor%20-%20<Color>%20Card%20Back.png` instead of signature painterly card art or neutral `Card Back.png`.
   - `Website/styles.css` (1×): `.closing-backdrop` loads `assets/client/card-backs/Visitor_All_Factions_Card_Back%282%29.png`.
   - `Website/app.js` (1×): Card modal fallback builds `Visitor - <Color> Card Back.png` paths dynamically.
   - `Website/learn.css` (1×) & `Website/quiz.css` (1×): Hardcode external URL `https://raw.githubusercontent.com/pseudohuman92/visitor-godot-client/work/assets/backgrounds/omen_board_background.png` instead of local `assets/client/backgrounds/omen_board_background.png`.
   - `Website/README.md`: Still references obsolete `pseudohuman92/visitor-godot-client`, `work` branch, `Card Design/Omen_Rules_Reference.md`, and Google Drive art sync.
3. **Google Drive Dependency (`OMEN-WEB-001`):**
   - `Website/sync-art.py`: Scrapes public Google Drive folder `1WSF5v_nwU24isfVdMM6Vt4LBmwcoqtDA` via `drive.google.com/embeddedfolderview` and `drive.usercontent.google.com/download` instead of syncing directly from repo `Card Art/`.
4. **Canon & Dark Low Fantasy Alignment (`OMEN-LORE-002` / `OMEN-ART-GUIDE-001`):**
   - `Website/app.js` labels Aegis `"Authoritarian"` and `lore.html` / `factions.html` predate the 2026-12-10 rulings: Aegis must be framed as a **private, transnational security, containment, and defense consortium** (not a sovereign nation-state/regime), the world copy must reflect **Dark Low Fantasy** (real supernatural/occult/fantasy/sci-fi phenomena colliding with weathered contemporary-industrial reality), and `lore.html` omits the canonical **Edda Vale & Oren Vale estranged-relatives** connection.
5. **UX, Accessibility & Verification Gaps:**
   - `Website/rules.html` and `Website/learn-games.html` are missing an `<h1>` landmark.
   - All 11 `Website/learn-*.html` crossover pages have an out-of-sync `<nav>` that omits `World & Lore` (`lore.html`).
   - Homepage hero and faction grid feel static/flat (legacy card backs instead of signature Dark Low Fantasy card illustrations); Card Archive toolbar is crowded with 10+ raw `<select>` boxes (12/page default, no dual-faction hybrid pair quick-filter, minimal faction visual framing).
   - `Website/check-site.py` (35 lines) only validates local HTML links/anchors and skips `assets/card-images/`, retired terms, CSS URLs, and `omen_cards.json` drift.
   - `Website/smoke-test.cjs` omits `lore.html`.

---

## Phase 1 Proposal — Dark Low Fantasy Modern Card-Game Redesign

### 2.1 Proposed Sitemap & Information Architecture
1. **Home (`index.html`):**
   - **Atmospheric Hero:** Full-bleed dark low fantasy painterly backdrop (signature card art + subtle chiaroscuro vignette), concise value proposition (*"Made to be played. Not purchased."* — all 257 cards free from day one, zero dedicated resource cards, unlimited AI drafts), primary **Play / Download CTA**, and a clean fanned showcase of real 5:7 faction card art + authentic client battlefield preview.
   - **Interactive 5-Faction Showcase:** Tabbed/card-selectable showcase where clicking each faction reveals its canonical Dark Low Fantasy identity, core verb (*Observes / Adapts / Bargains / Destroys / Controls*), canonical motto, silhouette/palette signature, and 2–3 clickable signature cards opening the card modal or deep-linking to `cards.html`.
   - **Core Pillars & Mechanics Preview:** Concise cards covering Free-From-Day-One, Study (Essence & persistent Knowledge), Interactive Stack & Fast Actions, Transform/Digital-First depth, and AI Draft Practice.
   - **World & Unsealing Teaser + Download/Play Section + Closing Faction Quiz CTA.**
2. **Card Gallery (`cards.html`):**
   - Fast, responsive **257-card** filterable gallery sourced directly from `assets/omen_cards.json` + WebP derivatives (`optimise-art.py`).
   - Streamlined filter bar: instant search (name/text/subtype/keyword), 5-faction + Factionless insignia toggles, **Any / Exact / Dual-Faction Hybrid** selector, inline Type/Cost/Keyword/Availability filters, Sort + Gallery/List view toggle, shareable URL query state, and removable active-filter chips.
   - **5:7 Card Tiles & Accessible Modal:** Tactile hover elevation with subtle faction-colored 1px rim (split seam for dual-faction hybrids), high-res modal with Escape/focus-trap, inline OMEN symbol rendering, **Transform pair switcher** (Pre ↔ Post form), and neutral `Card Back.png` fallback (zero `Visitor` paths).
3. **Factions (`factions.html`):**
   - Five distinct Dark Low Fantasy dossiers aligned with `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and `Lore/factions/` (including Aegis private containment consortium framing, corrected mechanical profiles with zero Trample on Ash and zero Adapt/Harvest on Strain), plus a compact **10 Dual-Faction Archetypes** reference strip linking straight into filtered `cards.html` views.
4. **Rules & How-to-Play (`learn.html`, `rules.html`, `tutorial.html`, `learn-games.html`, `learn-*.html`):**
   - Unified header/nav/footer across every page (adding `World & Lore` to all 11 crossover guides) and restored `<h1>` landmarks on `rules.html` and `learn-games.html`.
   - Clean, disclaimer-free rules reference synchronized with current 257-card mechanics (Study, Essence & persistent Knowledge, Action + independent Fast, Shields, Tomes, Insight/Forecast/Debt/Transform/Mobilize/Command/Suppress/Retaliate, and canonical turn-start order).
5. **World & Lore Hub (`lore.html`) & Faction Quiz (`quiz.html`):**
   - Updated `lore.html` grounded in `Lore/README.md` (2026-12-10 canon): Dark Low Fantasy supernatural/occult/fantasy/sci-fi framing, The Unsealing & Meridian Discrepancy, Aegis private consortium, and all 15 canonical character dossiers (including Edda Vale & Oren Vale estranged-relatives note).
   - `quiz.html` preserved and restyled with local `assets/client/backgrounds/omen_board_background.png` (zero external `visitor-godot-client` URLs).

### 2.2 Visual System (Aligned with `Guides/OMEN_Visual_Aesthetic_Guidelines.md`)
- **Color Discipline (70–75% desaturated foundation / 15–20% material / 10% faction accent):**
  - Base surfaces: Obsidian `#0b0c0d`, Charcoal panel `#121416`, Raised slate `#181b1e`, Hairline borders `#262a2e`.
  - Reading text: Warm paper `#e6e2d8`, Secondary muted `#9da09c` (verified WCAG AA >= 4.5:1 on `#121416`), Focus ring `#f0c2b3`.
  - Primary CTA: Ember rust `#b34838` (hover `#c95847`, light paper text `#f7f1e8`).
  - Five Faction Accents & Structural Trim:
    - **Parallax (Blue):** `#4e9bb8` — cold 6500K clinical cyan-steel, crisp thin reticle/glass dividers.
    - **Primordial Strain (Green):** `#82914a` — overcast mossy olive, subtle weathered rivet/seam borders.
    - **Hollow Covenant (Purple):** `#8e68aa` — tenebristic bruised amethyst + wax-crimson `#8c3342` secondary seal accents, tall archival borders.
    - **Ash Front (Red):** `#c25542` — scorched rust/ember ignition, sharp diagonal/stencil corner accents.
    - **Aegis Directorate (Yellow):** `#c4a34f` — clean industrial hazard amber-gold (never orange-rust), 45°/60° chamfered/hexagonal trim.
    - **Factionless / Neutral:** `#a8a69d` — weathered concrete stone.
- **Typography & Layout:**
  - `Barlow Condensed` (700–800) for compact display headings; `Barlow` (400–600, 16–18px, 65–75ch measure) for body/rules/lore; `ui-monospace` strictly for card stats/IDs/technical metadata. (Optional editorial serif accent for Lore/Mottos — see Decision D2.)
  - Mobile-first responsive grid (`1440px` desktop, `768px` tablet, `390px` mobile), >=44px touch targets, `prefers-reduced-motion` support, zero horizontal overflow.

### 2.3 Folded `OMEN-WEB-001` Tooling & Verification Plan
- **`Website/sync-art.py`:** Remove all Google Drive folder scraping/downloads (`drive.google.com`, `1WSF5v_nwU24isfVdMM6Vt4LBmwcoqtDA`). Sync directly from local repo `../Card Art/` (`base/`, `token/`, `placeholders/`) into `assets/card-images/`, with an optional `--raw-github` fallback to `https://raw.githubusercontent.com/pseudohuman92/omen-card-game/main/Card%20Art/...` for standalone runs.
- **`Website/check-site.py`:** Expand into a strict site gate that fails on:
  1. Broken local links, anchors, scripts, images, and CSS `url(...)` references.
  2. Forbidden/retired terms: `Visitor` asset/repo references, `visitor-godot-client`, `drive.google`, stale `Adapt`/`Harvest` implementation disclaimers, `Research` as a card type/keyword, `Graft` as a card keyword, and `Trample` in Ash faction descriptions.
  3. `Guides/omen_cards.json` drift: verify `_site/assets/omen_cards.json` matches `Guides/omen_cards.json` (257 cards) and that every `?card=<id>` or featured card name referenced in HTML/JS exists in `omen_cards.json`.
  4. Accessibility basics: every HTML page has a non-empty `<title>` and `<h1>`.
- **`Website/smoke-test.cjs` & Visual Inspection:** Add `lore.html` to automated routes, test redesigned interactive faction showcase + card gallery filters + card modal + tutorial widgets at `1440×900` and `390×844`, and capture desktop & mobile Playwright screenshots for local visual inspection before completion.
- **`Website/README.md`:** Rewrite to reflect the monorepo assembly, `Card Art/` sync, `check-site.py`, and Playwright verification.

---

## Design Decisions Requiring Explicit User Sign-Off (Before Phase 2 `Website/` Edits)

1. **D1 — Multi-Page Shell vs. Single-Page App (SPA):**
   - *Option A (Recommended):* Keep static multi-page HTML (`index.html`, `cards.html`, `factions.html`, `rules.html`, `lore.html`, `learn*.html`, `tutorial.html`, `quiz.html`) with a unified header/nav/footer across all pages (adding `World & Lore` to all 11 crossover guides) — zero framework overhead, fast GitHub Pages deep-linking, SEO/shareable URLs, compatible with existing `pages.yml` assembly.
   - *Option B:* Consolidate into a client-side SPA shell.
2. **D2 — Typography System (Pure Barlow vs. Dark Low Fantasy Serif Accent):**
   - *Option A (Recommended):* `Barlow Condensed` (display) + `Barlow` (UI/body) + restrained serif accent (e.g., `Cormorant Garamond` / system Georgia fallback) exclusively for Lore epigraphs and canonical faction mottos — elevates Dark Low Fantasy atmosphere while keeping gameplay/archive UI razor-sharp.
   - *Option B:* Strict `Barlow Condensed` + `Barlow` only (preserving `Website/DESIGN.md` verbatim).
3. **D3 — Card Gallery Layout & Filtering Density:**
   - *Option A (Recommended):* Visual-first 5:7 gallery defaulting to **24 cards/page**, compact primary bar (Search + 5-Faction insignia pills + Any/Exact/Hybrid-Pair selector + Type/Cost/Keyword dropdowns + Sort/Gallery-List toggle) with zero hidden `<details>` friction, plus faction-trimmed card modal with Transform pair toggle.
   - *Option B:* Keep current 12 cards/page default and collapsible `<details>` advanced filters.
4. **D4 — Play / Download CTA & Lore Hub Depth:**
   - *Option A (Recommended):* Keep dual Play/Download CTA (`Play on itch.io` + `#download` section linking to GitHub Releases `v0.1.0-prerelease` / latest release) and enrich `lore.html` with interactive faction filter tabs + all 15 character dossier cards (highlighting Aegis private consortium, Dark Low Fantasy supernatural canon, and Edda/Oren Vale estranged-relatives canon).
   - *Option B:* Point Download CTA solely to GitHub Releases `/releases/latest` (removing hardcoded `v0.1.0-prerelease` file sizes) and keep `lore.html` as a single static scroll.

---

## Local Verification Log

- **Phase 1 (2026-12-11):**
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **PASS (77 tests in 2.628s)**
  - `git status` / `git diff --stat`: Zero `Website/` mutations (only `goals/OMEN-WEB-002.md` updated, respecting the Phase 1 Design Approval Gate).
- **Phase 2 (2026-12-11 — Approved D1–D4 Option A):**
  - `for f in Website/*.js Website/*.cjs; do node --check "$f"; done` → **PASS (all JS/CJS syntax valid)**
  - `python3 Website/sync-art.py --dest /tmp/omen-web-site --source "Card Art" --database Guides/omen_cards.json` → **PASS (`Artwork available: 257 of 257`, zero Google Drive calls)**
  - `python3 Website/optimise-art.py /tmp/omen-web-site` → **PASS (`Optimised card illustrations: 257`)**
  - `python3 Website/check-site.py /tmp/omen-web-site` → **PASS (`Checked 20 HTML pages, 257 cards; 0 problems` — links, anchors, CSS URLs, `<title>` + `<h1>` landmarks, `lore.html` nav parity, forbidden/retired terms, Ash color-pie check, dynamic `Guides/omen_cards.json` parity)**
  - `SCREENSHOT_DIR=/tmp/omen-web-screenshots node Website/smoke-test.cjs` → **PASS (`desktop 1440x900` + `mobile 390x844`, 9 routes, zero horizontal overflow, zero page errors; verified interactive 5-faction showcase, Lore 15-character filter tabs + Edda/Oren Vale bond, Card Gallery hybrid filter & Transform pair modal, Tutorial Study & Shield demos)**
  - **Local Screenshot Inspection (`view_file` on 10 PNGs under `/tmp/omen-web-screenshots/`):** Inspected `index`, `cards`, `factions`, `lore`, and `rules` at both `1440×900` and `390×844` — verified Dark Low Fantasy obsidian/charcoal palette, Barlow Condensed/Barlow/Cormorant Garamond typography, 5:7 painterly card art fan & gallery tiles, zero `Visitor` placeholders, clean mobile stacking, and zero clipping/overflow.
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **PASS (77 tests in 8.244s)**


