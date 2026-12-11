# OMEN — Godot Client

This directory contains the Godot 4.7.2 client for **OMEN**, targeting a `1920×1080` design viewport and launching at `src/MainMenu/MainMenu.tscn`. Game state, deck validation, Draft, Ranked matchmaking, Tournament Runs, Best-of-3 sideboarding, and rate-limited in-match emotes are driven by protobuf3 messages over WebSockets against the authoritative Java [`Server/`](../Server/README.md).

For contributor rules and subsystem boundaries, see [`AGENTS.md`](AGENTS.md) and [`Guides/Implementation/OMEN_Implementation_Guide.md`](../Guides/Implementation/OMEN_Implementation_Guide.md).

## Architecture & Directory Map

### Autoload Singletons (`project.godot`)
- `GS` (`src/GlobalScripts/GameState.gd`) — Session/game/series/run state, delta sync (`GameStateDeltaP`), phase/initiative helpers, preview lifecycle, and socket coordination.
- `SS` (`src/GlobalScripts/SelectionState.gd`) — Interactive target, attacker, blocker, and prompt selection state.
- `CS` (`src/GlobalScripts/CardScript.gd`) — Centralized card rendering, frame styling, stat-delta coloring, Knowledge icon formatting, and Set 1 (`base`) / Set 2 (`set2`) artwork lookup (with legacy alias resolution).
- `O` (`src/GlobalScripts/Options.gd`) — Persisted user preferences (`user://settings.cfg`: audio, motion, UX, opponent-emote mute, and switchable appearance settings).
- `SFX` (`src/GlobalScripts/SoundEffects.gd`) — Event-driven sound effects and audio bus mixing.
- `CursorTheme` (`src/GlobalScripts/CursorTheme.gd`) — Context-aware custom pointer cursor styling.
- `ArtDownload` (`src/Startup/CardArtDownloader.gd`) — Runtime card-art staging/download helper.

### Source Subsystems (`src/`)
| Path | Responsibility |
| --- | --- |
| `src/MainMenu/` | Entry menu, authentication/login, Constructed/Draft/AI queues, Ranked tier badges (`RankBadgePanel`), Bo1/Bo3 toggle, Tournament Runs entry, Options overlay |
| `src/GameBoard/` | Playfield zones, player HUD rails, phase bar, collapsible Action Log, Dark Low Fantasy combat/card animations, `SideboardOverlay` (120s Bo3 timer & swap UI), Emote wheel/popups & opponent mute |
| `src/Cards/` | Shared card scenes (`Card.tscn`, `SquareCard.tscn`, `CollectionCard.tscn`, `DecklistCard.tscn`, `AbilityCard.tscn`), `CardPreview.gd` (with Lore/flavor text modal), `RelatedCardPreview.gd` |
| `src/DeckBuilder/` | Collection browser, Constructed Main Deck (`>= 45`) + Sideboard (`0–15`) tabs, Draft Run deck editor (`30–40`), `.deck` / clipboard import & export |
| `src/Draft/` | 20-round pick-and-swap Two-Player & AI Draft UI and `DraftSocket.gd` |
| `src/Runs/` | 7-Win / 3-Loss Tournament Runs hub (`TournamentRuns.tscn`), win/loss pip tracks, deck lock/edit controls, and completion summary modal |
| `src/Themes/` | `MainTheme.tres` and `ThemeManager.gd` powering 7 WCAG-verified Dark Low Fantasy presets (`obsidian_amber`, `parallax_steel`, `strain_moss`, `covenant_amethyst`, `ash_iron`, `aegis_containment`, `high_contrast`), 5 board backdrops, and 6 card-back accents |
| `src/Tutorial/` | Interactive tutorial lessons and local `TutorialGameSocket.gd` |
| `src/proto/` | Generated GDScript protobuf bindings (never hand-edit; see [`src/proto/README.md`](src/proto/README.md)) |
| `src/ServerSocket.gd`, `src/GameSocket.gd` | Profile/queue/runs and live match/Bo3/emote WebSocket transports |

## Clean-Checkout Asset Staging

Before importing or running regression scenes in a clean checkout, stage the authoritative catalogue and artwork into `Client/assets/` (these staged copies are untracked and not authoritative sources):

```sh
mkdir -p Client/assets/card-data Client/assets/card-images
cp Guides/omen_cards.json Client/assets/card-data/omen_cards.json
cp -R "Card Art/base" Client/assets/card-images/
cp -R "Card Art/set2" Client/assets/card-images/
cp -R "Card Art/placeholders" Client/assets/card-images/
```

## Protocol Regeneration

Authoritative `.proto` schemas live solely in [`Server/src/main/proto/`](../Server/src/main/proto/README.md). After editing any `.proto` file, regenerate GDScript bindings and `CardP` accessors from the repository root:

```sh
python3 Scripts/protocol_schema.py --generate
python3 Scripts/protocol_schema.py --check
```

## Running & Local Verification

From the repository root:

```sh
# Open in Godot 4.7.2 editor
godot --path Client

# Headless asset import / editor scan
godot --headless --editor --path Client --import --quit

# Run full headless regression harness (all core suites)
godot --headless --path Client res://tests/regression.tscn

# Run isolated standalone test scenes
godot --headless --path Client res://tests/sound_effects.tscn
godot --headless --path Client res://tests/tutorial_flow.tscn

# Quiet runner supporting all 11 named client suites
python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all
python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite card_ui_controls
```

### Graphical Verification (`xvfb-run -a`)

Visual or layout changes must be verified graphically at `1920×1080` under a virtual X display and inspected locally:

```sh
xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/regression.tscn
xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/bo3_ui_visual_check.tscn
xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/emote_ui_visual_check.tscn
xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/rank_ui_visual_check.tscn
xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/runs_ui_visual_check.tscn
```

For live server-backed client integration smoke (ephemeral port, no manual server needed):

```sh
python3 Scripts/run_backend_integration.py --port 0
```

## Standing Presentation Invariants

- **Resting Hand Height:** The player's resting hand intentionally occupies half the card height below the bottom edge; partial resting visibility is approved design and must not be expanded without explicit approval.
- **Image Padding:** Preserve supplied PNG canvas sizes and transparent padding (`5:7` full-bleed card art, `1:1` icons/emotes); never crop or batch-trim assets.
- **Shared Card Variants:** Any change to shared card presentation must be checked across hand/board, square, collection, deck-list, preview, and ability-card variants.
