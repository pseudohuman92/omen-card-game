extends RefCounted
## Consolidated headless client regressions for OMEN-COHERENCE-001:
## 1. Essence Cost Readability across Card, CollectionCard, SquareCard, DecklistCard, and CardPreview
## 2. Shrapnel keyword icon, square-card badge, CardPreview tooltip, and SFX/ActionLog parity
## 3. DeckBuilder Action/Fast filters & page reset on toggle
## 4. TournamentRuns Bo1/Bo3 series selector, # Sideboard parsing, Bo3 queue/sideboard routing, and 999,999 StoreState default
## 5. Live ThemeManager updates across overlays & panels + 720p MainMenu/SideboardOverlay fit + 44px touch targets
## 6. Music bus wiring (omen_dead_signal.ogg) & missing SFX cues (ui_hover, emote_ping, bo3_sideboard, shrapnel_blast, rank_promotion, tournament_trophy)
## 7. ActionLog parity (attacks, blocks, Shrapnel, Bo3 series, emotes, match end) with zero hidden-info leakage.

const StoreState = preload("res://src/Store/StoreState.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const BoardActionLog = preload("res://src/GameBoard/BoardActionLog.gd")
const SideboardOverlay = preload("res://src/GameBoard/SideboardOverlay.gd")
const EmoteOverlay = preload("res://src/GameBoard/EmoteOverlay.gd")
const ActionLogDrawer = preload("res://src/GameBoard/ActionLogDrawer.gd")
const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")

class CaptureRunSocket:
	extends Node
	var started_constructed: Array = []
	var started_draft: Array = []
	func _process(_d: float) -> void:
		pass
	func start_constructed_run(decklist: Array, sideboard: Array = [], best_of_three: bool = false):
		started_constructed.append({"decklist": decklist.duplicate(), "sideboard": sideboard.duplicate(), "bo3": best_of_three})
		return OK
	func start_draft_run(draft_id: String, decklist: Array, best_of_three: bool = false):
		started_draft.append({"draft_id": draft_id, "decklist": decklist.duplicate(), "bo3": best_of_three})
		return OK
	func get_active_runs():
		return OK
	func close():
		pass

class OfflineDeckBuilderForCoherence:
	extends "res://src/DeckBuilder/DeckBuilder.gd"
	func _ready() -> void:
		_setup_mobile_layout()
		deck_list = find_child("Decklist", true, false) as VBoxContainer
		submit_button = find_child("SubmitDeck", true, false) as Button
		deck_count_label = find_child("DeckCount", true, false) as Label
		error_label = find_child("DraftError", true, false) as Label
		page_status_label = find_child("PageStatus", true, false) as Label
		set_filter_button = find_child("SetFilter", true, false) as OptionButton
		_setup_set_filter()
		_setup_zone_tabs()
		_setup_clipboard_controls()
		_setup_variant_picker()
		_setup_draft_run_controls()
		_draft_mode = false
		_run_edit_mode = false
		_configure_mode_ui()
		if not O.theme_changed.is_connected(_on_theme_changed):
			O.theme_changed.connect(_on_theme_changed)
		_on_theme_changed()

static func _make_typed_card(id: String, name: String, cost: String, types: Array, shrapnel_val: int = 0):
	var c = GS.Types.CardP.new()
	c.set_id(id)
	c.set_set("base")
	c.set_name(name)
	c.set_Zone("Play")
	c.set_controller("player")
	for t in types:
		c.add_types(t)
	c.new_playable().set_cost(cost)
	if types.has("Unit"):
		var combat = c.new_damagable().new_combat()
		combat.set_attack(3)
		combat.set_health(3)
	if shrapnel_val > 0:
		var nk = c.add_numberedKeywords()
		nk.set_name("Shrapnel")
		nk.set_value(shrapnel_val)
	return c

static func run(ctx) -> void:
	var prev_theme := O.theme_id
	var prev_music_muted := O.music_muted
	var prev_collection := GS.collection.duplicate()

	# ── 1. Essence Cost Readability across Card, SquareCard, CollectionCard, DecklistCard, CardPreview ──
	var card_10 = _make_typed_card("coh-cost-10", "Titan Vanguard", "10", ["Unit"], 2)
	var card_view = GS.CardScene.instantiate()
	ctx.root.add_child(card_view)
	card_view.size = Vector2(200, 280)
	card_view.setup(card_10, false)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	var cost_bg := card_view.find_child("CostBG", true, false) as TextureRect
	var badge := cost_bg.get_node_or_null("EssenceCostBadge") as Panel if cost_bg != null else null
	var val_lbl := badge.get_node_or_null("EssenceValueLabel") as Label if badge != null else null
	ctx.expect(cost_bg != null and badge != null and badge.visible and val_lbl != null and val_lbl.text == "10",
		"Card mounts crisp EssenceCostBadge overlay showing multi-digit cost '10'")
	ctx.expect(cost_bg != null and cost_bg.texture != null and cost_bg.texture.resource_path == "res://assets/card-components/Icons/EssenceCost/10.png",
		"EssenceCostBadge preserves authoritative CostBG.texture path")
	ctx.expect(val_lbl != null and val_lbl.get_theme_font_size("font_size") >= 13 and val_lbl.get_theme_constant("outline_size") >= 2,
		"EssenceValueLabel enforces legible bold font size and dark contrast outline for multi-digit cost")
	ctx.expect(card_view.find_child("Cost", true, false) == null,
		"EssenceCostBadge does not re-introduce legacy 'Cost' node name")
	var name_slot := card_view.find_child("NameSlot", true, false) as Control
	ctx.expect(name_slot != null and cost_bg != null and absf(name_slot.custom_minimum_size.y - cost_bg.custom_minimum_size.y) <= 1.0 and cost_bg.custom_minimum_size.y >= 34.0,
		"Enlarged Essence cost header height (>=34px) matches NameSlot height cleanly")

	# Clearing cost hides both CostBG and EssenceCostBadge.
	CS.set_cost_texture(cost_bg, "")
	ctx.expect(not cost_bg.visible and not badge.visible,
		"Clearing Essence cost hides both CostBG and EssenceCostBadge")
	CS.set_cost_texture(cost_bg, "3")
	ctx.expect(cost_bg.visible and badge.visible and val_lbl.text == "3" and val_lbl.get_theme_font_size("font_size") >= 16,
		"Single-digit Essence cost '3' renders at >=16px bold inside EssenceCostBadge")
	card_view.queue_free()

	# DecklistCard cost badge enlargement (34x34 + EssenceValueLabel)
	var dl_card = load("res://src/Cards/DecklistCard.tscn").instantiate()
	ctx.root.add_child(dl_card)
	dl_card.setup(card_10, 2)
	await ctx.get_tree().process_frame
	var dl_cost := dl_card.find_child("CostBG", true, false) as TextureRect
	var dl_lbl := dl_cost.find_child("EssenceValueLabel", true, false) as Label if dl_cost != null else null
	ctx.expect(dl_cost != null and dl_cost.custom_minimum_size.x >= 34.0 and dl_lbl != null and dl_lbl.text == "10",
		"DecklistCard enlarges CostBG to >=34px with crisp EssenceValueLabel")
	dl_card.queue_free()

	# ── 2. Shrapnel Keyword Parity (Icon asset, SquareCard edge badge, CardPreview tooltip) ──
	ctx.expect(CS.KEYWORD_ICON_ORDER.has("Shrapnel"),
		"CardScript.KEYWORD_ICON_ORDER includes Shrapnel")
	var shrapnel_tex := load("res://assets/card-components/Icons/Keywords/shrapnel.png") as Texture2D
	ctx.expect(shrapnel_tex != null and shrapnel_tex.get_width() == 128 and shrapnel_tex.get_height() == 128,
		"Pre-staged 128x128 Keywords/shrapnel.png loads cleanly as Texture2D")
	var sq_shrap = GS.SquareCardScene.instantiate()
	ctx.root.add_child(sq_shrap)
	sq_shrap.setup(card_10, true)
	await ctx.get_tree().process_frame
	var shrap_icon := sq_shrap.find_child("ShrapnelIcon", true, false) as TextureRect
	var shrap_val := sq_shrap.find_child("ShrapnelValue", true, false) as Label
	ctx.expect(shrap_icon != null and shrap_icon.texture is Texture2D and shrap_val != null and shrap_val.text == "2",
		"SquareCard renders loaded Shrapnel edge icon and numeric value pill '2'")
	sq_shrap.queue_free()

	GS.show_card_preview(card_10, false, false)
	await ctx.get_tree().process_frame
	var preview_modal = GS.bigger_popup
	var shrap_tip_icon := preview_modal.find_child("ShrapnelTooltipIcon", true, false) as TextureRect if is_instance_valid(preview_modal) else null
	ctx.expect(shrap_tip_icon != null and shrap_tip_icon.texture is Texture2D,
		"CardPreview renders Shrapnel reminder row with loaded Shrapnel icon")
	# Live ThemeManager check on CardPreview
	O.set_theme_id("parallax_steel", false)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(preview_modal) and preview_modal._surface.theme == ThemeManager.get_theme("parallax_steel"),
		"CardPreview reacts live to ThemeManager theme switches")
	GS.close_bigger_popup()
	O.set_theme_id("obsidian_amber", false)
	await ctx.get_tree().process_frame

	# ── 3. DeckBuilder Action/Fast Filters & Page Reset ──
	var builder = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	builder.set_script(OfflineDeckBuilderForCoherence)
	ctx.root.add_child(builder)
	await ctx.get_tree().process_frame
	var type_filter := builder.find_child("TypeFilter", true, false) as HBoxContainer
	ctx.expect(type_filter != null
		and type_filter.get_node_or_null("Unit") != null
		and type_filter.get_node_or_null("Action") != null
		and type_filter.get_node_or_null("Fast") != null
		and type_filter.get_node_or_null("Asset") != null
		and type_filter.get_node_or_null("Tome") != null
		and type_filter.get_node_or_null("Ritual") == null
		and type_filter.get_node_or_null("Cantrip") == null,
		"DeckBuilder TypeFilter exposes Unit/Action/Fast/Asset/Tome with zero retired Ritual/Cantrip buttons")
	var sample_coll: Array = []
	for i in range(40):
		var t_arr := ["Action", "Fast"] if i % 4 == 0 else (["Action"] if i % 4 == 1 else ["Unit"])
		sample_coll.append(_make_typed_card("coh-db-%d" % i, "Card %d" % i, "2", t_arr))
	GS.collection = sample_coll
	var coll_grid = builder.find_child("Collection", true, false)
	coll_grid.populate()
	coll_grid.page = 1
	var action_btn := type_filter.get_node("Action") as TextureButton
	action_btn.button_pressed = true
	await ctx.get_tree().process_frame
	ctx.expect(coll_grid.page == 0,
		"Toggling Action filter resets DeckBuilder collection page to 0")
	var fast_btn := type_filter.get_node("Fast") as TextureButton
	coll_grid.page = 1
	fast_btn.button_pressed = true
	await ctx.get_tree().process_frame
	ctx.expect(coll_grid.page == 0,
		"Toggling Fast filter resets DeckBuilder collection page to 0")
	action_btn.button_pressed = false
	fast_btn.button_pressed = false

	# Live theme check on DeckBuilder & ImportDeckLayer
	O.set_theme_id("covenant_amethyst", false)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(builder.import_overlay) and builder.import_overlay.theme == ThemeManager.get_theme("covenant_amethyst"),
		"DeckBuilder ImportDeckLayer updates live on ThemeManager theme switches")
	O.set_theme_id("obsidian_amber", false)
	builder.queue_free()
	await ctx.get_tree().process_frame

	# ── 4. TournamentRuns Bo1/Bo3 Selector, # Sideboard Parsing, Bo3 Queue Routing & 999,999 Default Shards ──
	StoreState.clear_all()
	StoreState.build_offline_preview_catalog()
	ctx.expect(StoreState.get_balance() == 999999 and StoreState.format_shards_label(StoreState.get_balance()) == "999,999 OMEN SHARDS",
		"StoreState default offline preview balance is 999,999 Omen Shards formatted cleanly")

	RunStateStore.clear_all()
	Bo3StateStore.clear_all()
	var runs = load("res://src/Runs/TournamentRuns.tscn").instantiate()
	runs.auto_connect = false
	ctx.root.add_child(runs)
	await ctx.get_tree().process_frame
	var cap_sock := CaptureRunSocket.new()
	runs.add_child(cap_sock)
	runs._socket = cap_sock

	ctx.expect(is_instance_valid(runs.series_bo1_button) and is_instance_valid(runs.series_bo3_button)
		and runs.series_bo1_button.custom_minimum_size.y >= 44.0 and runs.series_bo3_button.custom_minimum_size.y >= 44.0,
		"TournamentRuns mounts Bo1/Bo3 format selector buttons meeting 44px touch height")
	runs.set_series_bo3(true)
	ctx.expect(runs.is_bo3_selected() and "(Bo3)" in runs.start_constructed_button.text,
		"Selecting Bo3 in TournamentRuns updates start button label and Bo3 state")

	var sb_deck_path := "user://test_coherence_bo3_run_%d.deck" % Time.get_ticks_usec()
	var f := FileAccess.open(sb_deck_path, FileAccess.WRITE)
	f.store_string("Coherence Bo3 Deck\n")
	for cid in [
		"base.TacticalBriefing", "base.ShockRaiders", "base.ExplosiveShot",
		"base.PuncturingRounds", "base.CinderMilitant", "base.BarricadeVolley",
		"base.IncendiaryStrike", "base.BreachCell", "base.FieldTactician",
		"base.StrikeCellSafehouse", "base.TroopCarrier", "base.ScorchedEarth",
		"base.InsurgentCommander", "base.IncendiaryDoctrine", "base.SalvageOrdnanceShop",
	]:
		f.store_string("3;%s\n" % cid)
	f.store_string("# Sideboard\n2;base.AlchemicalCataclysm\n1;base.WarEconomy\n")
	f.close()
	runs._on_deck_file_selected(sb_deck_path)
	DirAccess.remove_absolute(ProjectSettings.globalize_path(sb_deck_path))
	ctx.expect(cap_sock.started_constructed.size() == 1
		and bool(cap_sock.started_constructed[0]["bo3"])
		and (cap_sock.started_constructed[0]["sideboard"] as Array).size() == 2,
		"TournamentRuns parses # Sideboard via DeckSideboardFile and sends sideboard + best_of_three=true")

	# Active Constructed Bo3 Run renders LOCKED SIDEBOARD section and Bo3 badge.
	runs.apply_run_state({
		"run_id": "coh-bo3-run-1",
		"format": "constructed",
		"status": "ACTIVE",
		"wins": 2,
		"losses": 1,
		"best_of_three": true,
		"active_deck": ["45;base.CinderMilitant"],
		"sideboard": ["2;base.IncendiaryStrike", "1;base.ExplosiveShot"],
		"draft_pool": [],
		"match_ids": ["m1", "m2", "m3"],
		"deck_locked": true,
		"in_queue": false,
		"in_match": false,
	})
	await ctx.get_tree().process_frame
	ctx.expect("Bo3" in runs.format_title_label.text and "3 SB" in runs.deck_meta_label.text
		and runs.find_child("SideboardHeader", true, false) != null,
		"Active Constructed Bo3 Run displays Bo3 badge and LOCKED SIDEBOARD section")

	# Live ThemeManager update on TournamentRuns
	O.set_theme_id("ash_iron", false)
	await ctx.get_tree().process_frame
	ctx.expect(runs.theme == ThemeManager.get_theme("ash_iron"),
		"TournamentRuns responds live to ThemeManager switches")
	O.set_theme_id("obsidian_amber", false)
	runs.queue_free()
	await ctx.get_tree().process_frame

	# ── 5. Live Theme on Overlays + 720p MainMenu & SideboardOverlay Fit ──
	var sb_overlay := SideboardOverlay.new()
	var emote_overlay := EmoteOverlay.new()
	var log_drawer := ActionLogDrawer.new()
	var rank_panel := RankBadgePanel.new()
	ctx.root.add_child(sb_overlay)
	ctx.root.add_child(emote_overlay)
	ctx.root.add_child(log_drawer)
	ctx.root.add_child(rank_panel)
	await ctx.get_tree().process_frame
	O.set_theme_id("strain_moss", false)
	await ctx.get_tree().process_frame
	var moss_theme: Theme = ThemeManager.get_theme("strain_moss")
	ctx.expect(sb_overlay.theme == moss_theme and emote_overlay.theme == moss_theme
		and log_drawer.theme == moss_theme and rank_panel.theme == moss_theme,
		"SideboardOverlay, EmoteOverlay, ActionLogDrawer, and RankBadgePanel react live to ThemeManager switches")
	O.set_theme_id("obsidian_amber", false)
	sb_overlay.queue_free()
	emote_overlay.queue_free()
	log_drawer.queue_free()
	rank_panel.queue_free()
	await ctx.get_tree().process_frame

	# 720p MainMenu fit check
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(menu)
	menu.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	menu.size = Vector2(1280, 720)
	var vbox = menu.get_node("VBoxContainer")
	vbox._fit_buttons()
	await ctx.get_tree().process_frame
	var frame := menu.get_node("MenuFrame") as Control
	var all_btns_44 := true
	for child in vbox.get_children():
		if child is Button and child.custom_minimum_size.y < 44.0:
			all_btns_44 = false
	ctx.expect(frame.position.y >= 0.0 and (frame.position.y + frame.size.y) <= 720.0 and all_btns_44,
		"MainMenu MenuFrame and all 11 buttons fit cleanly inside 1280x720 with >=44px touch targets (top=%.1f bottom=%.1f)" % [frame.position.y, frame.position.y + frame.size.y])
	menu.queue_free()
	await ctx.get_tree().process_frame

	# ── 6. Audio Bus, Looping Music, & Missing SFX Cues ──
	for cue in [&"ui_hover", &"emote_ping", &"bo3_sideboard", &"shrapnel_blast", &"rank_promotion", &"tournament_trophy"]:
		ctx.expect(SFX.SOUNDS.has(cue), "SoundEffects registers coherence cue '%s'" % str(cue))
	var mp := SFX.get_music_player()
	ctx.expect(mp != null and mp.bus == SFX.BUS_MUSIC and mp.stream != null,
		"SoundEffects wires omen_dead_signal.ogg to BackgroundMusicPlayer on Music bus")
	SFX.start_music()
	ctx.expect(SFX.is_music_playing(), "SFX.start_music() starts looping music playback on Music bus")
	O.set_music_muted(true, false)
	var mbus := AudioServer.get_bus_index("Music")
	ctx.expect(mbus >= 0 and AudioServer.is_bus_mute(mbus), "Music mute option mutes the Music bus")
	SFX.stop_music()
	ctx.expect(not SFX.is_music_playing(), "SFX.stop_music() cleanly stops music playback")

	# Shrapnel audio trigger via SFX.observe()
	var heard_sfx: Array = []
	var sfx_cb := func(eff): heard_sfx.append(eff)
	SFX.effect_played.connect(sfx_cb)
	SFX.reset_match()
	var s1 = ctx.populate_state(GS.Types.GameStateP.new())
	s1.set_id("coh-shrap-sfx")
	var atk_u = _make_typed_card("atk-shrap", "Cinder-Row Breacher", "3", ["Unit"], 2)
	var blk_u = _make_typed_card("blk-def", "Defender Unit", "2", ["Unit"], 0)
	blk_u.set_controller("opponent")
	s1.get_player().get_play().append(atk_u)
	s1.get_opponent().get_play().append(blk_u)
	SFX.observe(s1)
	heard_sfx.clear()
	s1.add_attackers("atk-shrap")
	SFX.observe(s1)
	ctx.expect(heard_sfx.has(&"attack"), "SFX.observe plays attack cue on attacker declaration")
	heard_sfx.clear()
	s1.add_blockers("blk-def")
	blk_u.get_combat().set_blockedAttacker("atk-shrap")
	SFX.observe(s1)
	ctx.expect(heard_sfx.has(&"block_declare") and heard_sfx.has(&"shrapnel_blast"),
		"SFX.observe plays both block_declare and shrapnel_blast when Shrapnel attacker is blocked")
	SFX.effect_played.disconnect(sfx_cb)
	SFX.reset_match()

	# ── 7. BoardActionLog Parity (Attacks, Blocks, Shrapnel, Bo3/Emote/End, Zero Hidden Leakage) ──
	var log := BoardActionLog.new()
	var st_a = ctx.populate_state(GS.Types.GameStateP.new())
	st_a.set_id("coh-log-1")
	var opp_secret = _make_typed_card("opp-secret-card", "SECRET_OPPONENT_HAND_CARD", "4", ["Unit"])
	opp_secret.set_controller("opponent")
	st_a.get_opponent().get_hand().append(opp_secret)
	st_a.get_opponent().set_handSize(1)
	var log_atk = _make_typed_card("log-atk", "Cinder-Row Breacher", "3", ["Unit"], 2)
	var log_blk = _make_typed_card("log-blk", "Iron Sentinel", "2", ["Unit"], 0)
	log_blk.set_controller("opponent")
	st_a.get_player().get_play().append(log_atk)
	st_a.get_opponent().get_play().append(log_blk)
	log.record_snapshot(null, st_a)

	var st_b = GS.Types.GameStateP.new()
	st_b.from_bytes(st_a.to_bytes())
	st_b.add_attackers("log-atk")
	var atk_added := log.record_snapshot(st_a, st_b)
	ctx.expect(atk_added.any(func(e): return "attacked with Cinder-Row Breacher" in str(e.text)),
		"BoardActionLog records declared attackers")

	var st_c = GS.Types.GameStateP.new()
	st_c.from_bytes(st_b.to_bytes())
	st_c.add_blockers("log-blk")
	st_c.get_opponent().get_play()[0].get_combat().set_blockedAttacker("log-atk")
	st_c.get_opponent().set_debt(2)
	var sup_ctr = st_c.get_opponent().get_play()[0].add_counters()
	sup_ctr.set_name("Suppression")
	sup_ctr.set_count(1)
	var blk_added := log.record_snapshot(st_b, st_c)
	ctx.expect(blk_added.any(func(e): return "blocked with Iron Sentinel" in str(e.text))
		and blk_added.any(func(e): return "triggered Shrapnel 2" in str(e.text))
		and blk_added.any(func(e): return "incurred 2 Debt" in str(e.text))
		and blk_added.any(func(e): return "Suppression (Lockdown)" in str(e.text)),
		"BoardActionLog records declared blockers, Shrapnel, Lien/Debt, and Lockdown/Suppression triggers")

	log.record_event("system", "Bo3 Series — Game 2 started (You 1 – 0 Opp).")
	log.record_event("system", "Opponent emoted: Salute.")
	log.record_event("system", "Match ended: Victory!")
	var all_log_text := "\n".join(log.entries.map(func(e): return str(e.text)))
	ctx.expect("Bo3 Series — Game 2" in all_log_text
		and "Opponent emoted: Salute." in all_log_text
		and "Match ended: Victory!" in all_log_text
		and not ("SECRET_OPPONENT_HAND_CARD" in all_log_text),
		"BoardActionLog records Bo3/Emote/MatchEnd events with zero opponent hidden-hand leakage")

	# Cleanup globals
	GS.collection = prev_collection
	StoreState.clear_all()
	RunStateStore.clear_all()
	Bo3StateStore.clear_all()
	O.set_theme_id(prev_theme, false)
	O.set_music_muted(prev_music_muted, false)
	await ctx.get_tree().process_frame
