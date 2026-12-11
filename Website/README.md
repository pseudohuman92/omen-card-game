# OMEN Website

Framework-free static multi-page website for **OMEN**, aligned with the monorepo's canonical card data (`Guides/omen_cards.json`), visual aesthetic guidelines (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`), rules reference (`Guides/OMEN_Rules_Reference.md`), and narrative canon (`Lore/`).

## Pages

- `index.html` — Dark Low Fantasy landing page with signature card fan, interactive 5-faction showcase, core pillars, dual Play (`itch.io`) / Download (`GitHub Releases`) CTAs, and World teaser.
- `cards.html` — Visual-first 5:7 Card Gallery (`24` cards/page default) with instant search, 5-faction insignia pills, Any / Exact / Dual-Faction Hybrid filtering, inline Type/Cost/Keyword/Knowledge/Availability selectors, and faction-trimmed card modal with bidirectional Transform switching.
- `factions.html` — Five faction dossiers + 10 Dual-Faction Borderlands reference strip.
- `lore.html` — World & Lore hub (The Unsealing, Meridian Discrepancy, Aegis private containment consortium, Dark Low Fantasy supernatural canon, interactive faction filter tabs, and all 15 canonical character dossiers).
- `learn.html`, `tutorial.html`, `rules.html`, `learn-games.html`, `learn-*.html` — 7-lesson interactive tutorial, complete rules reference, and 11 crossover guides.
- `quiz.html` — Seven-question client-side faction affinity quiz.

## Local Assembly & Verification

From the repository root:

```sh
# 1. Assemble _site/ with canonical card data, client assets, and Card Art/
rm -rf _site && mkdir -p _site/assets/client _site/assets/card-images
cp -R Website/. _site/
cp Guides/omen_cards.json _site/assets/omen_cards.json
for dir in ui/omen_components/logo card-backs card-components/Icons backgrounds fonts icons ui/kit tutorial/screenshots; do
  if [ -d "Client/assets/$dir" ]; then
    mkdir -p "_site/assets/client/$dir"
    cp -R "Client/assets/$dir/." "_site/assets/client/$dir/"
  fi
done
find _site -type f \( -name '*.import' -o -name '*.zip' \) -delete
rm -f _site/sync-art.py

# 2. Sync card artwork directly from repo Card Art/ (no Google Drive)
python3 Website/sync-art.py --dest _site --source "Card Art" --database Guides/omen_cards.json

# 3. Generate WebP thumbnails and detail images
python3 Website/optimise-art.py

# 4. Syntax check JS + validate links, CSS URLs, landmarks, retired terms, and omen_cards.json parity
for file in Website/*.js; do node --check "$file"; done
python3 Website/check-site.py _site

# 5. Run Playwright smoke tests (desktop 1440x900 + mobile 390x844)
python3 -m http.server 8765 --directory _site > /tmp/omen-http.log 2>&1 &
server=$!
trap 'kill "$server" 2>/dev/null || true' EXIT
node Website/smoke-test.cjs
```

Pass `--raw-github` to `Website/sync-art.py` only when running standalone outside a full repository checkout.
