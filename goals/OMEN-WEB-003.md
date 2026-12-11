# Goal: OMEN-WEB-003 — Website v2: Pages Art-Sync Fix, Wave 7–9 Parity, Web Deckbuilder & SEO

- **Goal ID:** `OMEN-WEB-003`
- **Status:** `Active (Wave 10A)` (approved by user 2026-12-11)
- **Priority:** `P1`
- **Branch:** `work/omen-web-003`
- **Dependencies:** `OMEN-ART-003` (done), `OMEN-BO3-001` (done), `OMEN-EMOTES-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Website/`
  - `.github/workflows/pages.yml`
  - `goals/OMEN-WEB-003.md`
- **Conflicts With (Serialize):** Disjoint from `Server/`, `Client/src/`, `Card Art/`, `Guides/`, `Lore/`. *(Note: `Website/` and `pages.yml` are deploy-trigger paths; preserve `workflow_dispatch`-only in `pages.yml` and `upload-pages-artifact@v3`.)*

## Scope & Standing Invariants

Fix broken Pages art assembly and elevate `Website/` to full 272-card & Wave 9 feature parity:
1. **Fix Pages Card-Art Pipeline (`.github/workflows/pages.yml`):** Replace broken `Client/assets/card-images/` copy with `python3 Website/sync-art.py --dest _site --source "Card Art" --database Guides/omen_cards.json` prior to `Website/optimise-art.py`, and include `Client/assets/ui/emotes/` in site asset copy (keep `workflow_dispatch`-only and `upload-pages-artifact@v3`).
2. **272-Card Gallery, `flavorText` & Rules Parity (`Website/`):**
   - Fix `app.js:432` hardcoding `'BASE SET'` so Set 2 cards render `'SET 2'`; track modal transform history by `card.id` instead of title text.
   - Display and search all 272 `flavorText` strings in `#card-modal` and gallery search; normalize `FirstStrike` → `First Strike` and extract `Shrapnel`, `Displace`, `Lien`, `Lockdown`.
   - Update `rules.html` with `Shrapnel N`, `Displace`/`Lien`/`Lockdown`, Constructed (`>=45`) & Draft (`30–40`) deck sizes, Bo3 120s sideboarding & loser-first Game 2/3, §13.14 Shield absorption vs `survives damage`, Impulse play, and Alternate Victory rules.
   - Spotlight Ranked Ladder (7 tiers), 7W/3L Tournament Runs, Best-of-3, 7 Dark Low Fantasy Themes, Emotes, and Set 2 Borderlands on `index.html` and `factions.html`.
3. **Web Deckbuilder, Lore ↔ Card Cross-Links & Changelog:**
   - Add subtype, ATK/HP/Shield stat, and 10-Borderland quick filters + mobile collapsible `<details>` filter drawer (`cards.html`).
   - Add an interactive client-compatible **Web Deckbuilder & Deck-Code Export/Import** drawer on `cards.html` (generating Main + `# Sideboard` text directly pasteable into Godot `DeckBuilder.gd`).
   - Cross-link the 15 `lore.html` character dossiers ↔ cards naming them in `flavorText`, and replace hardcoded `v0.1.0-prerelease` download metadata in `index.html` with a clean release manifest + Changelog / Patch Notes section/page.
4. **SEO, Markup Hygiene & Verification:**
   - Add `og:*`, `twitter:*`, canonical links, `<link rel="icon">`, `sitemap.xml`, `robots.txt`; deduplicate inline nav/year scripts and unminify/add `<meta name="description">` to all 11 `learn-*.html` pages; fix `styles.css` `color-mix()` fallback.
   - Expand `Website/check-site.py` and `Website/smoke-test.cjs` to validate all 20 routes, Set 2 filtering, `flavorText`, `Shrapnel` rules coverage, and Web Deckbuilder export.

## Acceptance Criteria

- [ ] `.github/workflows/pages.yml` runs `Website/sync-art.py` + `optimise-art.py` cleanly (tested locally building `_site` with all 272 WebPs + emotes) while remaining `workflow_dispatch`-only with `upload-pages-artifact@v3`.
- [ ] `cards.html` / `app.js` correctly badge `SET 2`, display/search `flavorText`, normalize all keywords, add subtype/stat/Borderland filters + mobile `<details>`, and ship interactive `# Sideboard`-compatible Web Deckbuilder.
- [ ] `index.html`, `factions.html`, `rules.html`, and `lore.html` achieve full Wave 9 & 272-card parity with Lore ↔ Card cross-links, release manifest/changelog, and full SEO/OG/favicon/sitemap tags.
- [ ] `Website/check-site.py`, JS syntax checks (`node --check`), Playwright `Website/smoke-test.cjs` (all 20 routes), and Python tests pass locally.
