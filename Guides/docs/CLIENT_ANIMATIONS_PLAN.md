# OMEN Client Animations & Motion Design Plan

- **Goal:** `OMEN-CLIENT-ANIM-001` — Improve & Prettify Client Animations (Phase 1 — Motion Audit & Design Proposal)
- **Status:** Draft for Explicit User Sign-Off (`D1`–`D4`)
- **Target Engine:** Godot 4.7.2 (`Client/`, 1920×1080 design viewport, desktop + mobile touch)
- **Authoritative Visual & Audio References:**
  - `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (**Dark Low Fantasy** — tactile physical weight, desaturated weathered bases, restrained charged accents)
  - `Guides/docs/CLIENT_SOUND_EFFECTS_DESIGN.md` & `Client/src/GlobalScripts/SoundEffects.gd` (`OMEN-AUDIO-002`)
  - `Client/AGENTS.md` (approved half-height resting hand, `OMEN-REVEAL-001` upright revealed opponent cards, touch parity)
- **Implementation Boundary:** Phase 1 is strictly read-only on `Client/src/`, `Client/assets/`, and `Server/`. No runtime code or assets are modified until the user approves `D1`–`D4`.

---

## 1. Audit of Current Client Animations, Tweens & Transitions

A full scan of `Client/src/` (`grep -rnE "create_tween|Tween|lerp|AnimationPlayer|ShaderMaterial"`) confirms **zero `AnimationPlayer` nodes and zero `ShaderMaterial` effects** exist in the client today. All live motion is driven by **6 `Tween` sites**, **1 exponential `lerpf`**, and **1 `_process` procedural draw loop**.

### 1.1 Surface-by-Surface Inventory

| File (`Client/src/`) | Current Motion / Mechanism | Exact Durations & Curves | Gaps & Visual Rough Edges |
|---|---|---|---|
| `GameBoard/CardMovement.gd` | `animate()`: ghost copy on `CanvasLayer` (`layer = 20`), linear `origin.lerp(target, progress)` for position & size.<br>`animate_impact()`: ghost lunge + return (`ImpactCard_<id>`). | Zone move: `0.28s` (`GameBoard.card_move_duration`), `TRANS_CUBIC` + `EASE_OUT`.<br>Impact: `0.18s` lunge + `0.23s` return (`0.41s`), `TRANS_CUBIC` + `EASE_IN_OUT`. | Straight-line sliding feels flat and mechanical (no Bezier arc, no rotation interpolation, no subtle elevation scale/shadow). Impact uses `EASE_IN_OUT` on lunge, making contact feel floaty instead of weighty. Zero arrival settle, zero purge/dissolve exit, zero Shield VFX. |
| `GameBoard/BoardMotionPlan.gd` | Tracks 9 `CARD_ZONES` (`PlayerHand`, `PlayerUnitArea`, `PlayerAssetArea`, `PlayerDiscard`, `OpponentHand`, `OpponentUnitArea`, `OpponentAssetArea`, `OpponentDiscard`, `Stack`). Animates only cards present in `previous` whose `zone` changed. | Delegates `card_move_duration` (`0.28s`). | **Draws from deck** (`Deck → Hand`) are never animated (decks are outside `CARD_ZONES`). **Study** (`Hand → InformationPanel`) and **Purge** (`Zone → Void`) vanish with no exit motion. **Transform** (same zone, `transformed: false → true`) snaps instantaneously. **Revealed opponent cards** (`OMEN-REVEAL-001`) swap `position:N → card:<id>` without a flip. |
| `GameBoard/BoardZones.gd` | Pure zone partitioning and `reconcile()` via serialized byte signatures. | Instantaneous (`0ms`). | No metadata tag distinguishing draw vs. play vs. study vs. discard vs. purge vs. reveal; Phase 2 will pass lightweight transition hints from `GameBoard` snapshot diffs without altering `BoardZones` purity. |
| `GameBoard/HandFan.gd` | `_layout_fan()` computes arc position, pivot, rotation (`±18°`, `arc_height = 24px`, `overlap_ratio = 0.36`), and upright revealed opponent-hand placement. | Instantaneous snap on `NOTIFICATION_SORT_CHILDREN`. | Adding/removing a card teleports every sibling to its new fan slot with zero reflow easing. |
| `GameBoard/CardContainer.gd` | Reconciles stable card views by `card:<id>` / `position:<n>`; sets `view.rotation = deg_to_rad(15.0)` for depleted battlefield cards. | Instantaneous (`0ms`). | Depletion/readying snaps instantaneously. *(Test invariant: `suite_zone_movement.gd:78` asserts `rotation_degrees ≈ 15.0` immediately after `update_game_state`; see Section 4.3.)* |
| `GameBoard/StackPile.gd` | `_layout_pile()` stacks cards vertically (`overlap_ratio = 0.8`). | Instantaneous (`0ms`). | No entry settle, no active-top highlight, and no resolve pulse when a Stack item executes. |
| `GameBoard/BoardDamagePresentation.gd` & `BoardDamageEvents.gd` | `schedule()` staggers events on a board `Tween` at `0.46s` intervals. `flash()` tints `self_modulate` `#ff5144 → WHITE`. `play()` triggers `SFX.play(...)` + `flash` + `impact_at`. | Stagger: `0.46s`.<br>Damage flash: `0.42s` linear (`TRANS_LINEAR`). | **Same crimson flash for Shield absorb/break and HP damage** — no amber hexagonal Shield flash or shatter. No floating `-N` / `+N` damage/heal popups, no micro-shake, no healing/shield-gain detection in `BoardDamageEvents.collect()`. |
| `GameBoard/BoardPhasePresentation.gd` | `update()` rebuilds chip `StyleBoxFlat` per phase. `update_direction()` rotates `ActivePlayerTriangle` via shortest-path `wrapf` tween. | Phase chips: instant (`0ms`).<br>Turn arrow: `0.45s`, `TRANS_CUBIC` + `EASE_IN_OUT`; color swap (`#C8A24B` / `#B8443E`) instant. | No active-phase chip pulse or transition; no non-blocking Turn/Phase banner glide (`YOUR TURN`, `OPPONENT TURN`, `COMBAT`). Legacy `TurnArrow.gd` still snaps `±PI/4` in `_process`. |
| `GameBoard/InformationPanel.gd` | `animate_health_damage()` pulses `_health_label` (`scale 1.22 → 1.0`, `self_modulate #ff5144 → WHITE`). | `0.42s`, parallel `TRANS_BACK` + `EASE_OUT` (scale) & linear (color). | Only player health loss animates. Essence, Study, Knowledge pips, Health gain, and Debt badge appearance/escalation snap with zero visual feedback. |
| `Cards/HoverLift.gd` & `Cards/Card.gd` | `HoverLift.update()` smoothly lifts card `16.0px` upward on `top_level = true`, `z_index = 20`. `Card.gd` swaps flat border colors (`#4edfa7` ready, `#f16b61` attack, `#70b7f5` block, `#e5d06d` selected) & width `3→4px`. | Exponential decay `1 - exp(-18 * dt)` (~`150ms` to 93%). Border swap: instant (`0ms`). | Hand hover lifts vertically without subtle scale or straightening fanned tilt; flat mint `#4edfa7` playable border clashes with OMEN's warm amber-gold/weathered-iron palette; desktop & touch drags lack velocity tilt and smooth drop-zone fade. |
| `GameBoard/TargetArrow.gd` | Procedural `Line2D` cubic Bezier (`41` samples) + `_draw_accents()` pulsing destination reticle (`sin(_clock * 2.8)`) + 3 traveling glints (`_clock * 0.26`). | Continuous `_process` animation; spawn/despawn instant (`0ms`). | Already well-structured; lacks smooth fade-in/out on spawn/despawn and does not pause/simplify under Reduced Motion. |
| `GlobalScripts/CardScript.gd` | Static card assembly (`setup_card`, `set_stat_label`, `set_card_property_icons`). | Instantaneous (`0ms`). | Buffed/debuffed stat changes (`#8ee48f` / `#ee756f`) and Shield/Studied/Deploying badges snap without subtle pulse feedback. |
| `Cards/CardPreview.gd`, `GameBoard/Popup.gd`, `GameBoard/OptionsMenu.gd`, `MainMenu/MainMenu.gd` | Full-screen inspection modal, discard/selection modal, pause/options overlay, and main menu. | Instant `show()` / `hide()` / `queue_free()` (`0ms`). | Abrupt hard cuts on open/close for all modals and overlays; main menu buttons have no subtle press/hover micro-motion beyond static StyleBox swaps. |

### 1.2 Coordination with `SoundEffects.gd` (`OMEN-AUDIO-002`)

Understanding audio ownership is mandatory so Phase 2 produces **zero double-triggered SFX** and tight audio-visual sync:

1. **Snapshot-driven cues (`SFX.observe(new_state)` in `GameBoard._apply_game_state_visual:770`):**
   - Owns `card_draw_opening`, `card_draw`, `card_discard`, `card_play_*` (`unit`/`asset`/`action`/`fast`/`ability_activate`), `study`, `knowledge_gain_*`, `attack`, `block_declare`, `unit_death`, `transform_unit`/`transform_asset`, and `turn_start_*`/`turn_end`.
   - Fires immediately when the authoritative snapshot arrives — meaning visual animations for draw, play, study, discard, transform, and turn-start **must launch on the same frame** (zero artificial pre-delay) so visual transients align with the already-playing audio transients.
2. **Presentation-driven hit/shield cues (`BoardDamagePresentation.play()` in `BoardDamagePresentation.gd:31`):**
   - `GameBoard._ready():81` calls `SFX.set_board_damage_presentation_active(true)`, which suppresses `SFX._observe_headless_damage_and_shield()`.
   - `BoardDamagePresentation.play()` is the **sole owner** of `&"combat_clash"`, `&"shield_absorb"`, `&"shield_break"`, `&"damage"`, and `&"damage_unit"`.
   - **Invariant for Phase 2:** Keep `BoardDamagePresentation.play()` as the single SFX trigger point for combat/damage/shield events. Visual enhancements (impact micro-shake, floating damage/shield popups, Shield-absorb hex flash, Shield-break shatter) attach directly inside `BoardDamagePresentation.play()` and `CardMovement.animate_impact()` without adding any second `SFX.play()` call.
   - **Contact-sync refinement:** In `animate_impact()`, moving from `EASE_IN_OUT (0.18s)` to a crisp **`EASE_IN` lunge (`0.11s`)** with contact VFX/shake firing at the apex (`0.11s`) makes the collision thud feel physically connected rather than desynced.

---

## 2. Unified Dark Low Fantasy Motion Language

Grounded in `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, OMEN's motion aesthetic is **tactile, weighted, and restrained** — heavy matte archival cardstock, brushed gunmetal latches, poured concrete impact, and controlled occult/industrial energy. Avoid bouncy cartoon squash-and-stretch, neon arcade explosions, or sluggish cinematic locks.

### 2.1 Motion Tokens (`Client/src/GlobalScripts/MotionTokens.gd` — Phase 2)

| Token | Normal | Fast (`0.55×`) | Reduced Motion | Easing Curve | Intended Usage |
|---|---:|---:|---:|---|---|
| `SNAPPY` | `120 ms` (`0.12s`) | `66 ms` | `0 ms` | `TRANS_CUBIC` + `EASE_OUT` | Hover lift/scale, border/glow cross-fade, button micro-press, modal dismiss, stat tick pulse, target arrow fade. |
| `STANDARD` | `200 ms` (`0.20s`) | `110 ms` | `0 ms` | `TRANS_CUBIC` + `EASE_OUT` (or `TRANS_BACK` overshoot ≤ `1.04` on modal open) | Hand fan reflow, card draw/play/study/discard flight, modal fade+scale open, stack resolve pulse, phase chip transition. |
| `DRAMATIC` | `320 ms` (`0.32s`) | `175 ms` | `0 ms` (or `120 ms` static cross-fade only) | `TRANS_QUINT` / `TRANS_CUBIC` + `EASE_OUT` | Transform card flip & flash, Shield-break shatter, purge ash-dissolve, Turn/Phase banner glide, lethal/victory settle. |
| `IMPACT_LUNGE` | `110 ms` in / `170 ms` return | `65 ms` / `95 ms` | `0 ms` (flash only) | `TRANS_QUAD` `EASE_IN` → `TRANS_CUBIC` `EASE_OUT` | Combat collision & direct player/unit strike (replaces sluggish `180ms/230ms` `EASE_IN_OUT`). |
| `DAMAGE_STAGGER` | `340 ms` (`0.34s`) | `190 ms` | `0 ms` | Sequential tween interval | Multi-hit stagger in `BoardDamagePresentation.schedule()` & `GameBoard.update_game_state()` (tightened from `0.46s`). |

### 2.2 Standing Motion Invariants

1. **Zero Input Lockout:** Every animation (except the existing `_combat_presentation_busy` guard when a dying combat pair must stay visible during its collision lunge) is **strictly non-blocking**. Legal clicks, drags, and server snapshots immediately interrupt, retarget, or cancel in-flight visuals safely.
2. **Headless / Zero-Duration Instant Finish:** Whenever `duration <= 0.0` (e.g., `board.card_move_duration = 0.0` in `suite_zone_movement.gd`, or `Reduced Motion` mode), every motion helper resolves to its final state synchronously with zero lingering ghosts or timers.
3. **Resting Hand & Reveal Invariants:** Resting player hand remains half-height (`Client/AGENTS.md`); revealed opponent-hand cards remain upright with top half visible (`OMEN-REVEAL-001`).
4. **Overshoot Restraint:** `TRANS_BACK` is permitted only for subtle tactile settle (max overshoot `≤ 4%` scale or `≤ 3px` position) — never rubbery cartoon bounce.

---

## 3. Concrete Animation Upgrades

### 3.1 Card Zone Transitions (`CardMovement.gd`, `BoardMotionPlan.gd`, `GameBoard.gd`)

1. **Curved Quadratic/Cubic Bezier Arcs:** Replace straight `origin.position.lerp(target.position, progress)` in `CardMovement._sample()` with a subtle parabolic arc (`control = midpoint + perpendicular * arc_lift`, where `arc_lift = clampf(distance * 0.14, 18.0, 72.0)` biased upward), paired with:
   - Subtle mid-flight elevation scale (`1.0 + sin(progress * PI) * 0.07`) and soft dark drop-shadow offset proportional to elevation.
   - Smooth rotation interpolation from source slot angle (e.g., fanned hand angle) to destination angle (`0°` on Stack/Battlefield, or target fan angle).
2. **Deck-Origin Card Draw (`Deck → Hand`):** When a new card appears in `PlayerHand` (or hidden card count increases in `OpponentHand`) after the initial deal, synthesize its origin rect from `PlayerDeck` / `OpponentDeck` so drawn cards sweep smoothly along a low arc into the hand fan (staggered by `45 ms` per card on multi-draw). Initial deal remains instant (`suite_zone_movement.gd:20`).
3. **Play-to-Board & Play-to-Stack:**
   - Hand → Battlefield (Units/Assets): Crisp `STANDARD` (`200 ms`) curved arc with a subtle tactile **land settle** (`scale 1.04 → 1.0` over `90 ms` + faint slate dust/ring pulse on contact).
   - Hand → Stack (Actions/Fast Actions): Faster arc (`170 ms`) with a subtle high-contrast gold/cyan edge glint for `Fast` Actions.
4. **Study Arc (`Hand → PlayerInformationPanel`):** When a card leaves `PlayerHand` and `maxEnergy` or `knowledgePool` increases on the same snapshot (not entering `Play`/`Stack`/`Discard`), launch a transient ghost flying from the card's last hand rect into `PlayerInformationPanel`, shrinking (`1.0 → 0.35`) and fading out (`STANDARD 200 ms`) as the gained Knowledge pip pulses.
5. **Discard & Purge Exit Animations:**
   - **Discard (`Play`/`Hand`/`Stack → Discard`):** Arc into `PlayerDiscard`/`OpponentDiscard` with slight desaturation and `-8°` settle tilt.
   - **Purge (removed from play/hand/discard without appearing in another public zone):** Spawn a `DRAMATIC` (`320 ms`) transient ghost at its last known rect that desaturates, rises `14 px`, and dissolves via alpha/ember fade (pure CanvasItem or optional dissolve shader per `D2`).
6. **Revealed Opponent-Hand Flip (`OMEN-REVEAL-001`):** When an opponent hand slot transitions from hidden (`null`) to revealed (`CardP`), play a crisp `220 ms` horizontal 2.5D card-flip (`scale.x: 1.0 → 0.0` card back, swap to front face, `0.0 → 1.0` upright revealed card) so the player immediately notices newly revealed intel.

### 3.2 Hand & Hover Feel (`HandFan.gd`, `HoverLift.gd`, `Card.gd`, `TargetArrow.gd`)

1. **Spring-Eased Hand Fan Reflow (`HandFan.gd`):** Instead of teleporting cards on `NOTIFICATION_SORT_CHILDREN`, store per-child target `{position, rotation}` and smoothly interpolate existing hand cards toward their new fan slots over `STANDARD` (`180 ms`, `TRANS_CUBIC` + `EASE_OUT`) whenever a card is drawn, played, or discarded. Keep instant placement when `Reduced Motion` or `duration <= 0`.
2. **Tactile Hover Lift, Scale & Straighten (`HoverLift.gd` + `Card.gd`):**
   - Lift hand cards cleanly (`24 px` upward, `scale 1.0 → 1.06`, rotation eased toward `0°` so text is effortless to read) while preserving the half-height resting hand when unhovered.
   - Keep battlefield card hover subtle (no vertical lift per `_disable_hover_lift`, subtle `1.0 → 1.03` border brightness boost on hover).
3. **Warm Amber-Gold Playable Glow (`Card.gd`):**
   - Replace the harsh flat mint-green (`#4edfa7`) `BORDER_READY` glow with OMEN's dark low fantasy **warm amber-gold (`#D6AE58`)** with a slow, restrained breathing alpha pulse (`0.65 ↔ 1.0` over `1.8s` sine) on playable/activatable cards, while keeping distinct semantic borders for Attack (`#D9554C`), Block (`#6BA8DC`), and Selected (`#F0DC82`).
4. **Smooth Drag Tilt & Targeting Arrow Polish (`Card.gd` + `TargetArrow.gd`):**
   - Desktop & touch drag previews tilt subtly (`clampf(velocity.x * 0.015, -8°, +8°)`) as the card moves, and return to `0°` when held still.
   - Drop-zone highlights (`PlayContainer` / `PlayerInformationPanel`) fade smoothly (`SNAPPY 120 ms`) instead of snapping.
   - `TargetArrow.gd` fades in (`100 ms`) on creation and fades out (`90 ms`) on removal; under `Reduced Motion`, glint travel stops and reticle stays static.

### 3.3 Combat, Damage & Shield Impact (`BoardDamagePresentation.gd`, `BoardDamageEvents.gd`, `CardMovement.gd`, `InformationPanel.gd`)

1. **Directional Attacker Lunge + Contact Micro-Shake:**
   - Upgrade `CardMovement.animate_impact()` from `0.18s / 0.23s EASE_IN_OUT` to a purposeful **`0.11s QUAD EASE_IN` strike** + optional brief contact pause (`D3`) + **`0.17s CUBIC EASE_OUT` recoil**.
   - At contact apex, apply a subtle **directional micro-shake** (`4–6 px` damped oscillation over `140 ms`) on the struck card/panel (or board viewport on heavy player hits `≥ 4` damage, gated by `D3`).
   - Preserve `ImpactCard_<id>` naming on `_overlay` and `self_modulate.r > self_modulate.g` on unit HP damage so `suite_zone_movement.gd` passes untouched.
2. **Floating Damage, Heal & Shield Delta Popups:**
   - Extend `BoardDamageEvents.collect()` to report exact deltas (`hp_delta`, `shield_delta`, including **healing** `hp_delta > 0` and **shield gain** `shield_delta > 0`).
   - Spawn lightweight, non-interactive `Label` badges on the `CardMovement` overlay (`layer = 20`) that pop (`scale 0.7 → 1.1 → 1.0`), drift upward `28 px`, and fade over `520 ms`:
     - HP Damage: bold crimson-bone (`#F26B63`, e.g., `-3`)
     - Heal: restrained muted sage-emerald (`#7ED492`, e.g., `+2`)
     - Shield Absorb / Gain: industrial amber-gold (`#E2BE6A`, e.g., `🛡 -2` / `🛡 +2`)
3. **Metallic Amber Hexagonal Shield VFX (Aegis Visual Grammar):**
   - **Shield Absorb (`shield_after < shield_before` and `shield_after > 0`):** Instead of flashing crimson, draw a crisp **Aegis hexagonal amber-gold ripple/rim flash** (`#E2BE6A` over `#C8A24B`, `240 ms`) around the protected unit/player panel, matching `SFX.play(&"shield_absorb")` owned by `BoardDamagePresentation.play()`.
   - **Shield Break (`shield_after == 0 < shield_before`):** Flash bright amber-white (`60 ms`) followed by **6–8 small chamfered amber hex-shard polygons** fracturing outward and fading over `300 ms`, matching `SFX.play(&"shield_break")`.
   - **Mixed Hit (Shield breaks AND HP drops):** Trigger Shield-break shard burst immediately followed by crimson HP flash + both floating badges (`🛡 -N` and `-M`).
4. **InformationPanel Stat Pulses (`InformationPanel.gd`):**
   - Keep `animate_health_damage()` (`#ff5144` pulse) and add matching restrained `SNAPPY` (`160 ms`) scale/tint pulses for **Heal** (`#7ED492`), **Essence change**, **Knowledge pip gain** (in that faction's accent color), and **Debt badge** entrance/increment (`#D87989` warning pulse).

### 3.4 Transform, Stack & Phase/Turn Transitions (`GameBoard.gd`, `BoardPhasePresentation.gd`, `StackPile.gd`, Modals)

1. **Dramatic Transform Card-Flip & Flash (`DRAMATIC 320 ms`):**
   - Detect `transformed: false → true` per permanent ID in `GameBoard` snapshot diff (mirroring `SoundEffects._detect_transform()`).
   - Play an in-place **horizontal flip + crest flash**: `scale.x: 1.0 → 0.0` (`140 ms`, `TRANS_CUBIC EASE_IN`) with brief faction-accent edge flare → swap to transformed art/frame → `scale.x: 0.0 → 1.06 → 1.0` (`180 ms`, `TRANS_BACK EASE_OUT`) with a subtle expanding ring/halo behind the permanent.
   - Aligns directly with `SFX.play(&"transform_unit" / &"transform_asset")` already fired by `SFX.observe()`.
2. **Stack Resolve Pulse (`StackPile.gd` + `GameBoard.gd`):**
   - Top-of-stack card shows a subtle breathing highlight border (`#C8A24B`).
   - When a Stack item resolves (leaves `Stack` for `Play` or `Discard`), emit a brief `160 ms` radial/border pulse at the top-of-stack slot before/as the card arcs to its destination.
3. **Sleek Non-Blocking Turn & Phase Banner Glide (`BoardPhasePresentation.gd`):**
   - Smoothly cross-fade active phase chip highlight (`SNAPPY 120 ms`) instead of hard-rebuilding instantaneously, and tighten turn-arrow rotation from `0.45s` to `0.28s` (`TRANS_CUBIC EASE_OUT`) with tweened color blend (`#C8A24B ↔ #B8443E`).
   - Add a **non-blocking, mouse-transparent (`MOUSE_FILTER_IGNORE`) horizontal banner** across the upper-center battlefield divider on **Turn Change** (`YOUR TURN` in weathered amber-gold / `OPPONENT TURN` in muted crimson) and optionally major phase shifts (`ATTACK PHASE` / `BLOCK PHASE`): glides in `160 ms`, holds `420 ms`, glides out `160 ms` (`~740 ms` total, never blocks clicks or snapshots).
4. **Modal & Overlay Settle (`CardPreview.gd`, `Popup.gd`, `OptionsMenu.gd`, `MainMenu.gd`):**
   - **Open:** Backdrop alpha `0 → target` (`140 ms`) + dialog/card `scale 0.94 → 1.0` & `modulate.a 0 → 1` (`STANDARD 180 ms`, `TRANS_CUBIC EASE_OUT`).
   - **Close:** Fast fade-out (`100 ms`) before `hide()` / `queue_free()`, immediately setting `mouse_filter = IGNORE` on dismiss start so rapid player clicks behind the modal are never eaten.
   - **Main Menu:** Subtle staggered entrance fade (`160 ms`) for menu column and crisp `80 ms` scale micro-response (`1.0 → 1.02` hover, `0.98` press) on menu buttons.

### 3.5 Subtle Faction Accents & Animation Speed Setting (`Options.gd`, `OptionsMenu.gd`, `MainMenu.gd`)

1. **Restrained Faction Color Accents (10–15% Accent Budget per Visual Guidelines):**
   - Applied **only** as brief edge flares, Knowledge-gain pip pulses, Transform flash tints, and Purge/Action resolve glints — never full-screen neon washes:
     - **Parallax (Blue):** `#7CC0E4` — crisp thin reticle ring / cold optical flash
     - **Strain (Green):** `#84C497` — organic pulse / muted moss-ochre flare
     - **Covenant (Purple):** `#C49CDC` + `#9C3546` — quiet violet-crimson smoke/wax pulse
     - **Ash (Red):** `#E07870` — sharp diagonal ember/spark streak
     - **Aegis (Yellow):** `#E2BE6A` — crisp chamfered hexagonal amber-gold ward flash
2. **User-Configurable Animation Speed (`Options.gd` + Persistence):**
   - Add `animation_speed` setting with three modes:
     - **`Normal` (`1.0×`):** Full Dark Low Fantasy timing (`120 / 200 / 320 ms`).
     - **`Fast` (`0.55×`):** Competitive speed for rapid turns (`66 / 110 / 175 ms`), shorter banners & damage stagger (`190 ms`).
     - **`Reduced Motion` (`0.0×`):** Disables card flight arcs, screen shake, continuous glow/glint motion, and flips; keeps crisp instant transitions and minimal non-moving color/fade feedback (matching the existing `card_move_duration = 0.0` contract).
   - Exposed in both `MainMenu` (`MenuOptionsOverlay`) and in-match `OptionsMenu` (`OptionsOverlay`), persisted via `ConfigFile` (`user://settings.cfg`) alongside SFX volume (see `D4`).

---

## 4. Architecture & Test-Compatibility Guardrails

1. **Centralized Motion Helper:** Introduce a lightweight `Client/src/GlobalScripts/Motion.gd` (or `MotionTokens.gd` preloaded where needed) providing `scale_duration(base_s: float) -> float`, `is_reduced_motion() -> bool`, and reusable tween builders (`fade_scale_in`, `bezier_arc_point`, `spawn_floating_badge`, `spawn_shield_vfx`, `spawn_banner`).
2. **Delta-Sync (`OMEN-PROTO-003`) & Rapid Snapshot Safety:** Every new tween stores its handle per node/ID and kills/replaces prior tweens cleanly on rapid updates or `_exit_tree()`. Transient VFX nodes live on `CardMovement`'s `CanvasLayer` (`layer = 20`) or a dedicated `BoardVfxLayer` (`MOUSE_FILTER_IGNORE`) so container layouts never shift.
3. **Preserving All 11/11 Client Regression Suites:**
   - `suite_zone_movement.gd`: Preserve `card_move_duration == 0.0` instant-move contract, `ImpactCard_` prefix on `_overlay`, `self_modulate.r > self_modulate.g` on unit HP damage, initial deal non-animation, and **immediate `rotation_degrees ≈ 15.0` on depleted units** (if depletion is visually smoothed in Phase 2, either apply rotation to an inner visual wrapper or honor instant rotation in headless/zero-duration mode so line 78 stays 100% green).
   - `sound_effects.gd`: Zero changes to `SFX.observe()` cue contract; `BoardDamagePresentation.play()` retains exclusive ownership of combat/damage/shield SFX.
   - `suite_touch_controls.gd`: Touch drag previews, safe-area insets, and long-press rings remain intact and never blocked by overlay layers (`MOUSE_FILTER_IGNORE`).

---

## 5. Motion Design Approval Gate (`D1`–`D4`) — Explicit User Sign-Off Required

Before Phase 2 edits any file under `Client/src/`, please approve or adjust these four design trade-offs:

### **D1 — Animation Intensity & Pacing Budget**
How prominent should gameplay animations feel during active matches?
- **Option A — Crisp & Restrained (Recommended):** `SNAPPY 120ms` / `STANDARD 200ms` / `DRAMATIC 320ms`; combat stagger tightened from `460ms → 340ms`; Turn/Phase banner glides non-blockingly (`740ms` total) on turn changes and combat declaration only. Prioritizes competitive responsiveness with tactile polish.
- **Option B — Ultra-Snappy Competitive:** Shorter timings (`90 / 150 / 240ms`), `260ms` combat stagger, turn-change banner only (no phase banners), minimal hover scale (`1.03×`).
- **Option C — Cinematic Dark Fantasy:** Longer dramatic beats (`150 / 260 / 420ms`), full phase banners on every phase step, longer Transform hold (`480ms`). *(Higher risk of feeling slow in long matches.)*

### **D2 — Visual Effects Implementation: Pure Tween/CanvasItem vs. Procedural Shaders & Particles**
How should Purge dissolve, Shield-break shatter, and Transform/faction flares be rendered in Godot 4.7.2 (including Web export & `xvfb-run` headless/software rendering)?
- **Option A — Pure Tween + Procedural `CanvasItem._draw()` / `Polygon2D` (Recommended):** Hexagonal Shield ripples, chamfered shatter shards, floating badges, Bezier card arcs, and ember/ash dissolve particles drawn via lightweight `Node2D`/`Control` + `Tween`. **Zero shader compilation hitch on WebGL/WASM**, 100% deterministic in `xvfb-run` software GL, tiny footprint, easy to test.
- **Option B — Hybrid (`CanvasItem` + 2 Minimal `.gdshader` Effects):** Add a lightweight `CanvasItem` dissolve shader for Purge and a subtle rim-sheen shader for Transform/Shield, with automatic Tween-alpha fallback on Reduced Motion. *(Richer material texture, slightly higher WebGL first-frame compile cost and shader maintenance.)*

### **D3 — Combat Impact Feel: Screen Shake & Hitstop Policy**
How aggressive should physical impact punctuation be on combat clashes and player damage?
- **Option A — Card/Panel Micro-Shake Only + Heavy-Hit Board Nudge (Recommended):** Struck unit cards and `InformationPanel` micro-shake (`4–6px`, `140ms`); subtle board micro-shake (`5px`, `150ms`) **only** on heavy player hits (`≥ 4` damage); **no** frame-freeze hitstop (keeps input & network updates silky smooth). All shake disabled in `Reduced Motion`.
- **Option B — Card/Panel Shake + Brief `35ms` Contact Pause (Hitstop):** Adds a `35ms` visual pause on the lunging ghost at impact apex (non-blocking to input/network) for heavier physical crunch.
- **Option C — Zero Screen Shake:** Limit combat feedback strictly to directional lunge, Shield/HP flash, and floating damage/heal badges.

### **D4 — Animation Speed Setting Scope & Persistence**
Where should `Normal` / `Fast` / `Reduced Motion` live and persist?
- **Option A — Global Persisted Setting in Both Menus (Recommended):** Add a 3-state selector (`Normal` / `Fast` / `Reduced Motion`) to `Options.gd`, exposed in both `MainMenu` (`MenuOptionsOverlay`) and in-match `OptionsMenu`, persisted to `user://settings.cfg` (alongside SFX volume, fixing the current lack of settings persistence across launches).
- **Option B — Session-Only Setting (No Disk Persistence):** Expose in `OptionsMenu` / `MainMenu` backed by `Options.gd` in memory only (resets to `Normal` on restart).
- **Option C — Binary Toggle Only (`Normal` / `Reduced Motion`):** Omit `Fast (0.55×)` mode and keep a simple Reduced Motion checkbox.

---

*Upon user approval of `D1`–`D4`, Phase 2 will implement the approved motion system cleanly in `Client/src/`, verify all 11/11 Client headless suites + `Scripts/run_backend_integration.py --port 0` + `Scripts/` Python tests, and capture & inspect `xvfb-run -a` screenshots/clips proving visual polish with zero regressions.*
