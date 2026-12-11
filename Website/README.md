# OMEN Website

Framework-free static multi-page website for **OMEN**, aligned with the monorepo's canonical 272-card database (`Guides/omen_cards.json`), visual aesthetic guidelines (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`), rules reference (`Guides/OMEN_Rules_Reference.md`), and narrative canon (`Lore/`).

## Pages & Assets

- `index.html` — Dark Low Fantasy landing page with signature card fan, interactive 5-faction showcase, Set 2 & Wave 9 competitive systems spotlight (7-tier Ranked Ladder, 7W/3L Tournament Runs, Best-of-3 sideboarding, 7 themes, 6 synced starter emotes), manifest-driven Download section (`releases.json`), and World teaser.
- `cards.html` — Visual-first 5:7 Card Gallery (`272` cards across Set 1 & Set 2) with flavor text search & display, subtype/ATK/HP/Shield/10-Borderland filters, mobile collapsible `<details>` disclosure, faction-trimmed card modal with `card.id` Transform history & Lore cross-links, and an interactive **Web Deckbuilder** exporting `# Sideboard` lists compatible with Godot `DeckBuilder.gd`.
- `factions.html` — Five faction dossiers + Set 2's 10 Dual-Faction Borderlands & Choice Tomes + 7 client themes and 6 emotes.
- `lore.html` — World & Lore hub (The Unsealing, Meridian Discrepancy, Aegis private containment consortium, interactive faction filter tabs, and all 15 canonical character dossiers cross-linked to the cards referencing them in `flavorText`).
- `learn.html`, `tutorial.html`, `rules.html`, `learn-games.html`, `learn-*.html` — 7-lesson interactive tutorial, complete Wave 9 rules reference (`Shrapnel`, `Displace`, `Lien`, `Lockdown`, Bo3 sideboarding, §13.14 Shield rulings, Impulse play, Alternate Victory), and 11 formatted crossover guides.
- `quiz.html` — Seven-question client-side faction affinity quiz.
- `changelog.html` & `releases.json` — Structured release manifest and patch history.
- `site.js`, `favicon.svg`, `sitemap.xml`, `robots.txt` — Shared chrome helper and full SEO/OG metadata across all 21 HTML routes.

## Local Assembly & Verification

From the repository root:

```sh
# 1. Assemble _site/ with canonical card data, client assets (including ui/emotes), and Card Art/
rm -rf _site && mkdir -p _site/assets/client _site/assets/card-images
cp -R Website/. _site/
cp Guides/omen_cards.json _site/assets/omen_cards.json
for dir in ui/omen_components/logo card-backs card-components/Icons backgrounds fonts icons ui/kit ui/emotes tutorial/screenshots; do
  if [ -d "Client/assets/$dir" ]; then
    mkdir -p "_site/assets/client/$dir"
    cp -R "Client/assets/$dir/." "_site/assets/client/$dir/"
  fi
done
find _site -type f \( -name '*.import' -o -name '*.zip' \) -delete
rm -f _site/sync-art.py

# 2. Sync all 272 card artworks directly from repo Card Art/
python3 Website/sync-art.py --dest _site --source "Card Art" --database Guides/omen_cards.json

# 3. Generate WebP thumbnails and detail images
python3 Website/optimise-art.py _site

# 4. Syntax check JS + validate links, CSS URLs, SEO/OG/favicon tags, landmarks, retired terms, and omen_cards.json parity
for file in Website/*.js; do node --check "$file"; done
python3 Website/check-site.py _site

# 5. Run Playwright smoke tests across all 21 routes (desktop 1440x900 + mobile 390x844)
python3 -m http.server 8765 --directory _site > /tmp/omen-http.log 2>&1 &
server=$!
trap 'kill "$server" 2>/dev/null || true' EXIT
node Website/smoke-test.cjs
```

Pass `--raw-github` to `Website/sync-art.py` only when running standalone outside a full repository checkout.
