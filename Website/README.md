# Omen website

A responsive, framework-free website concept for Omen. It contains a landing page, five faction dossiers, and a searchable/filterable card archive.

## Run locally

The card archive is loaded from the public `work` branch of `pseudohuman92/visitor-godot-client`, using the canonical file `assets/card-data/omen_cards.json`. A local HTTP server is required because browsers do not allow `fetch()` from `file://` URLs.

```sh
python3 -m http.server 8000
```

Open <http://localhost:8000>.

## Data and design sources

- Card catalogue: `visitor-godot-client`, branch `work`, `assets/card-data/omen_cards.json`.
- Brand mark, board backdrop, and faction card backs: same client branch under `assets/`.
- Faction descriptions and visual direction: `assets/Guidelines/Omen_Visual_Aesthetic_Guidelines.md` in the client repository.
- The site uses the canonical faction names: Parallax (Blue), Strain (Green), Covenant (Purple), Ash (Red), and Aegis (Yellow).

The faction descriptions are concise website adaptations of the repository's visual-aesthetic guide, not a substitute for the full lorebook. No live matchmaking, account, deck-save, or game-launch flow is represented: the current server contract is protobuf over WebSockets, not a public JSON/REST API for a browser website.

## Deployment

This is a static site. Deploy the contents of this folder to any static host (GitHub Pages, Cloudflare Pages, Netlify, or an ordinary web server). The card-data URL is currently pinned to the `work` branch for consistency with the requested repositories; change `CARD_DATA_URL` in `app.js` when publishing from a stable release branch.

## Faction quiz
Open `quiz.html` for the seven-question affinity assessment. Answers stay in browser memory; no server or account required.

## Card artwork
Run `python3 sync-art.py` with internet access to copy original PNGs from the same public Drive folder used by the Godot client. Alternatively copy the client card-art cache into `assets/card-images/` (set/name.png). The library uses local images first, then repository paths, and labels missing art. Drive sync has not been verified against the live folder.

## Learn to play
Open `learn.html` for the engine-grounded beginner guide and searchable keyword glossary. Source: server work branch, Card Design/Omen_Rules_Reference.md.

## Free card access
The homepage, card archive and learning guide communicate the product policy: every card is available for free from day one, with no purchases or grinding required. This is a messaging update, not a change to server entitlements.

EC2 deployment automatically runs artwork sync after the game server health check, using a persistent card-art-cache under the deployment directory. Python 3 and outbound HTTPS access are needed. Failed downloads produce warnings; available artwork is still published.

The dedicated card archive is at `cards.html`. Faction and search deep links use `cards.html?faction=BLUE&q=...`. Legacy homepage archive links redirect automatically.

Version 9: homepage strategic-depth section and Learn to Play interaction guidance.

Ten crossover guides are linked from learn.html under Already play a card game?
