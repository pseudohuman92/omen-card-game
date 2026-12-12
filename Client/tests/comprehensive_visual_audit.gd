extends Node
## Comprehensive deterministic graphical visual validation suite (OMEN-VISUAL-QA-001).
## Run under xvfb-run -a:
##   OMEN_VISUAL_AUDIT_DIR=/tmp/omen-visual-audit timeout 90s xvfb-run -a godot --rendering-driver opengl3 --path Client res://tests/comprehensive_visual_audit.tscn
##
## Captures 22 deterministic screenshots across every major Client screen, modal,
## card variant, theme, and viewport (1920x1080, 1280x720, mobile 960x540).

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TutorialProgress = preload("res://src/Tutorial/TutorialProgress.gd")
const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const StoreState = preload("res://src/Store/StoreState.gd")
const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
const SideboardOverlay = preload("res://src/GameBoard/SideboardOverlay.gd")
const EmoteCatalog = preload("res://src/GameBoard/EmoteCatalog.gd")
const ForecastModal = preload("res://src/GameBoard/ForecastModal.gd")

const DEFAULT_OUT_DIR := "/tmp/omen-visual-audit"

class DummySocket extends Node:
	func _process(_delta: float) -> void: pass
	func pass_() -> void: pass
	func select_attackers() -> void: pass
	func select_blockers() -> void: pass
	func close() -> void: pass

class VisualBoard extends "res://src/GameBoard/GameBoard.gd":
	func _ready() -> void:
		_apply_reference_board_composition()
		_apply_deck_card_backs()
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()
		if is_instance_valid(_board_hud_root):
			_board_hud_root.visible = true
	func initialize_game_socket() -> void:
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()
	func _exit_tree() -> void:
		_state_revision += 1

class OfflineDeckBuilder extends "res://src/DeckBuilder/DeckBuilder.gd":
	func _ready() -> void:
		_setup_mobile_layout()
		deck_list = find_child("Decklist", true, false) as VBoxContainer
		submit_button = find_child("SubmitDeck", true, false) as Button
		deck_count_label = find_child("DeckCount", true, false) as Label
		error_label = find_child("DraftError", true, false) as Label
		page_status_label = find_child("PageStatus", true, false) as Label
		set_filter_button = find_child("SetFilter", true, false) as OptionButton
		_setup_set_filter()
		_setup_deep_filters()
		_setup_zone_tabs()
		_setup_analytics_panel()
		_setup_deck_select_overlay()
		_setup_clipboard_controls()
		_setup_variant_picker()
		_setup_draft_run_controls()
		_draft_mode = false
		_run_edit_mode = false
		_configure_mode_ui()
		_on_theme_changed()
		update_deck_count()
	func _process(_delta: float) -> void:
		pass
	func _exit_tree() -> void:
		pass

class OfflineDraft extends "res://src/Draft/Draft.gd":
	func _ready() -> void:
		_ai_draft = true
		GS.is_waiting = false
		_ensure_pick_timer_label()
		_ensure_analytics_panel()
		status_label.text = "Choose a card"
		progress_label.text = "ROUND 4 / 20     PICK 1 / 2"
		O.apply_current_theme(self)
		_apply_safe_area()
		_render_decklist([])
	func _process(_delta: float) -> void:
		# Freeze countdown timer deterministically for golden comparison
		pass
	func _exit_tree() -> void:
		pass

var _out_dir: String = DEFAULT_OUT_DIR
var _captured_count: int = 0

func _ready() -> void:
	get_tree().create_timer(180.0, true, false, true).timeout.connect(func():
		printerr("FAIL: COMPREHENSIVE_VISUAL_AUDIT_WATCHDOG")
		get_tree().quit(1)
	)
	call_deferred("_run_audit")

func _wait_frames(n: int = 2) -> void:
	for _i in range(n):
		await get_tree().process_frame

func _set_viewport(w: int, h: int) -> void:
	get_window().size = Vector2i(w, h)
	O.screen_size = Vector2(w, h)
	await _wait_frames(2)

func _capture(filename: String) -> void:
	await _wait_frames(2)
	await RenderingServer.frame_post_draw
	var img: Image = get_viewport().get_texture().get_image()
	if img == null or img.get_width() <= 0 or img.get_height() <= 0:
		printerr("FAIL: Empty viewport image for ", filename)
		get_tree().quit(1)
		return
	var save_path: String = _out_dir.path_join(filename)
	var err: int = img.save_png(save_path)
	if err != OK:
		printerr("FAIL: Could not save ", save_path, " err=", err)
		get_tree().quit(1)
		return
	_captured_count += 1
	print("AUDIT_SHOT: %s (%dx%d)" % [filename, img.get_width(), img.get_height()])

func _make_card(id: String, cname: String, cost: String, colors: Array, atk: int, hp: int,
		shield: int = 0, card_type: String = "Unit", desc: String = "",
		depleted: bool = false, studied: bool = false, zone: String = "Play",
		controller: String = "player", set_code: String = "base",
		art_variant: String = "", foil_style: int = 0, shrapnel: int = 0) -> Variant:
	var c = GS.Types.CardP.new()
	c.set_id(id)
	c.set_set(set_code)
	c.set_name(cname)
	c.set_Zone(zone)
	c.set_controller(controller)
	c.set_depleted(depleted)
	c.add_types(card_type)
	if not desc.is_empty():
		c.set_description(desc)
	if not art_variant.is_empty():
		c.set_art_variant_id(art_variant)
	if foil_style != 0:
		c.set_foil_style(foil_style)
	var playable = c.new_playable()
	playable.set_cost(cost)
	for col in colors:
		var kc = playable.add_knowledgeCost()
		kc.set_knowledge(int(col))
		kc.set_count(1)
	if card_type == "Unit":
		var dmg = c.new_damagable()
		dmg.set_canAttack(not depleted)
		var combat = dmg.new_combat()
		combat.set_attack(atk)
		combat.set_health(hp)
		combat.set_shield(shield)
	if shrapnel > 0:
		var nk = c.add_numberedKeywords()
		nk.set_name("Shrapnel")
		nk.set_value(shrapnel)
	if zone == "Hand":
		var st = c.new_studiable()
		st.set_canStudy(not studied)
		st.set_studied(studied)
	return c

func _make_board_state() -> Variant:
	var s = GS.Types.GameStateP.new()
	s.set_id("audit-board-state")
	s.set_activePlayer("player")
	s.set_turnPlayer("player")
	s.set_phase(GS.Types.Phase.MAIN_BEFORE)

	var p = s.new_player()
	p.set_id("player")
	p.set_username("Warden")
	p.set_health(21)
	p.set_energy(5)
	p.set_maxEnergy(6)
	p.set_studiesLeft(1)
	p.set_debt(2)
	p.set_deckSize(32)
	p.set_time(600000)
	var pk1 = p.add_knowledgePool()
	pk1.set_knowledge(GS.Types.Knowledge.RED)
	pk1.set_count(2)
	var pk2 = p.add_knowledgePool()
	pk2.set_knowledge(GS.Types.Knowledge.YELLOW)
	pk2.set_count(2)

	var o = s.new_opponent()
	o.set_id("opponent")
	o.set_username("Archivist")
	o.set_health(15)
	o.set_energy(4)
	o.set_maxEnergy(5)
	o.set_studiesLeft(0)
	o.set_debt(1)
	o.set_deckSize(29)
	o.set_handSize(4)
	o.set_time(540000)
	var ok1 = o.add_knowledgePool()
	ok1.set_knowledge(GS.Types.Knowledge.BLUE)
	ok1.set_count(2)
	var ok2 = o.add_knowledgePool()
	ok2.set_knowledge(GS.Types.Knowledge.PURPLE)
	ok2.set_count(1)

	# Player play: x 3 stacked Shock Raiders + 1 depleted Shock Raiders + 1 hybrid unit + 1 asset
	for i in range(3):
		p.add_play().from_bytes(_make_card(
			"sr_%d" % i, "Shock Raiders", "2", [GS.Types.Knowledge.RED], 2, 2, 0,
			"Unit", "Blitz.", false, false, "Play", "player"
		).to_bytes())
	p.add_play().from_bytes(_make_card(
		"sr_dep", "Shock Raiders", "2", [GS.Types.Knowledge.RED], 2, 2, 0,
		"Unit", "Blitz.", true, false, "Play", "player"
	).to_bytes())
	p.add_play().from_bytes(_make_card(
		"hyb_1", "Directorate Apex Rig", "6", [GS.Types.Knowledge.YELLOW, GS.Types.Knowledge.BLUE], 5, 7, 2,
		"Unit", "Retaliate. Command 2.", false, false, "Play", "player", "base", "alt_01", CardVariantCatalog.FOIL_STANDARD, 2
	).to_bytes())
	p.add_play().from_bytes(_make_card(
		"as_1", "Strike Cell Safehouse", "3", [GS.Types.Knowledge.RED], 0, 0, 0,
		"Asset", "Your units have +1/+0.", false, false, "Play", "player"
	).to_bytes())

	# Player hand: 4 cards including studied + hybrid + action
	p.add_hand().from_bytes(_make_card(
		"h1", "Cinder Militant", "1", [GS.Types.Knowledge.RED], 2, 1, 0,
		"Unit", "Shrapnel 1.", false, true, "Hand", "player", "base", "", 0, 1
	).to_bytes())
	p.add_hand().from_bytes(_make_card(
		"h2", "Oracle of Singularity", "8", [GS.Types.Knowledge.BLUE], 5, 7, 0,
		"Unit", "Forecast 3.", false, false, "Hand", "player"
	).to_bytes())
	p.add_hand().from_bytes(_make_card(
		"h3", "Explosive Shot", "2", [GS.Types.Knowledge.RED], 0, 0, 0,
		"Action", "Deal 3 damage to target unit.", false, false, "Hand", "player"
	).to_bytes())
	p.add_hand().from_bytes(_make_card(
		"h4", "Field Tactician", "3", [GS.Types.Knowledge.YELLOW, GS.Types.Knowledge.RED], 3, 3, 1,
		"Unit", "When this enters play, grant an ally +1/+1.", false, false, "Hand", "player"
	).to_bytes())

	# Void pile
	p.add_discardPile().from_bytes(_make_card(
		"v1", "Tactical Briefing", "2", [GS.Types.Knowledge.BLUE], 0, 0, 0,
		"Action", "Draw 2 cards.", false, false, "Discard_Pile", "player"
	).to_bytes())
	p.add_discardPile().from_bytes(_make_card(
		"v2", "Scorched Earth", "4", [GS.Types.Knowledge.RED], 0, 0, 0,
		"Action", "Deal 3 damage to all units.", false, false, "Discard_Pile", "player"
	).to_bytes())

	# Opponent play
	for k in range(2):
		o.add_play().from_bytes(_make_card(
			"opp_%d" % k, "Doomsday Cultist", "2", [GS.Types.Knowledge.PURPLE], 2, 1, 0,
			"Unit", "Drain.", false, false, "Play", "opponent"
		).to_bytes())
	o.add_play().from_bytes(_make_card(
		"opp_dep", "Reckless Mercenary", "2", [GS.Types.Knowledge.RED], 3, 1, 0,
		"Unit", "Blitz.", true, false, "Play", "opponent"
	).to_bytes())

	return s

func _run_audit() -> void:
	var env_dir: String = OS.get_environment("OMEN_VISUAL_AUDIT_DIR")
	if not env_dir.is_empty():
		_out_dir = env_dir
	DirAccess.make_dir_recursive_absolute(_out_dir)

	# Deterministic global settings
	var tmp_variant_cfg: String = "user://audit_variants.cfg"
	var tmp_emote_cfg: String = "user://audit_emotes.cfg"
	var tmp_tut_cfg: String = "user://audit_tutorial.cfg"
	CardVariantCatalog.set_settings_path_override(tmp_variant_cfg)
	EmoteCatalog.set_settings_path_override(tmp_emote_cfg)
	EmoteCatalog.set_opponent_muted(false)
	var prev_anim_speed: int = O.animation_speed
	var prev_smart_pass: bool = O.smart_pass
	var prev_theme_id: String = O.theme_id
	O.smart_pass = true
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	O.set_theme_id("obsidian_amber", false)
	ArtDownload.has_started = true
	GS.playerId = "player"
	GS.is_waiting = false
	GS.is_spectating_ai_match = false
	GS.gameType = GS.Types.GameType.BO1_CONSTRUCTED
	GS.gameSocket = DummySocket.new()
	add_child(GS.gameSocket)

	# Populate deterministic Store, Runs, Rank, Tutorial badge state for MainMenu
	StoreState.clear_all()
	StoreState.build_offline_preview_catalog(1250)
	RunStateStore.clear_all()
	var constructed_run: Dictionary = {
		"run_id": "audit-run-1",
		"player_id": "player",
		"format": "constructed",
		"status": "ACTIVE",
		"wins": 5,
		"losses": 1,
		"active_deck": ["3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot"],
		"draft_pool": [],
		"match_ids": ["m1", "m2", "m3", "m4", "m5", "m6"],
		"deck_locked": true,
		"in_queue": false,
		"in_match": false,
	}
	RunStateStore.store_active_runs([constructed_run], [])
	var tut_prog := TutorialProgress.new(tmp_tut_cfg)
	tut_prog.mark_tutorial_completed()

	# ── 1-3. MainMenu across 1920x1080, 1280x720, and mobile 960x540 ──
	await _set_viewport(1920, 1080)
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	add_child(menu)
	await _wait_frames(3)
	menu.refresh_tutorial_badge(tmp_tut_cfg)
	await _capture("01_main_menu_1920x1080.png")

	await _set_viewport(1280, 720)
	await _capture("02_main_menu_1280x720.png")

	await _set_viewport(960, 540)
	await _capture("03_main_menu_mobile_960x540.png")

	# ── 4. DeckSelectOverlay (1920x1080) ──
	await _set_viewport(1920, 1080)
	menu.open_deck_selector({
		"title": "CHOOSE CONSTRUCTED DECK",
		"subtitle": "Constructed Best-of-3 · 45+ Main · Up to 15 Sideboard",
		"require_legal": true,
		"show_edit_action": true,
	})
	await _capture("04_deck_select_overlay.png")
	if is_instance_valid(menu.deck_select_overlay):
		menu.deck_select_overlay.hide()
	await _wait_frames(2)

	# ── 18. PrivateLobbyPanel (Waiting Room) over MainMenu ──
	menu.open_private_lobby_panel("create")
	if is_instance_valid(menu.private_lobby_panel):
		menu.private_lobby_panel.apply_lobby_state_dict({
			"room_code": "K7M4PX",
			"format": "constructed",
			"best_of_three": true,
			"allow_spectators": true,
			"status": "waiting",
			"is_host": true,
		})
	await _capture("18_modal_private_lobby.png")
	if is_instance_valid(menu.private_lobby_panel):
		menu.private_lobby_panel.hide()
	await _wait_frames(2)

	# ── 19. AccountPanel over MainMenu ──
	menu.open_account_panel()
	await _capture("19_modal_account_panel.png")
	if is_instance_valid(menu.account_panel):
		menu.account_panel.hide()
	await _wait_frames(2)

	# ── 20. Options Modal over MainMenu ──
	menu._on_options_pressed()
	await _capture("20_modal_options.png")
	menu.queue_free()
	await _wait_frames(3)

	# ── 5-6. DeckBuilder & CardVariantPickerModal (1920x1080) ──
	var bundled: Array[Dictionary] = DeckCatalog.list_bundled_decks()
	var hybrid_deck: Dictionary = bundled[5] if bundled.size() > 5 else bundled[0]
	var db = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	db.set_script(OfflineDeckBuilder)
	add_child(db)
	await _wait_frames(3)
	DeckRowPreviewHelper.ensure_catalogue_loaded()
	var sample_coll: Array = []
	for entry in GS.preview_catalogue.slice(0, 24):
		if entry is Dictionary:
			var proto = DeckRowPreviewHelper.resolve_card_proto(str(entry.get("id", "")))
			if proto != null:
				sample_coll.append(proto)
	db.got_collection(sample_coll)
	db.load_deck_summary(hybrid_deck)
	await _capture("05_deck_builder_desktop.png")

	var flagship_rig = _make_card(
		"rig_var", "Directorate Apex Rig", "6", [GS.Types.Knowledge.YELLOW], 5, 7, 2,
		"Unit", "Retaliate. Command 2.", false, false, "None", "player", "base",
		"alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD
	)
	db.open_variant_picker(flagship_rig)
	if is_instance_valid(db.variant_picker_modal):
		db.variant_picker_modal._select_art("alt_01")
		db.variant_picker_modal._select_foil(CardVariantCatalog.FOIL_ETCHED_GOLD)
	await _wait_frames(4)
	await _capture("06_deck_builder_variant_picker.png")
	db.queue_free()
	await _wait_frames(3)

	# ── 7. Draft Screen (1920x1080) ──
	var draft = load("res://src/Draft/Draft.tscn").instantiate()
	draft.set_script(OfflineDraft)
	add_child(draft)
	await _wait_frames(3)
	var ds = GS.Types.DraftState.new()
	ds.set_id("audit-draft-1")
	ds.set_round_number(4)
	ds.set_pick_in_round(1)
	ds.set_pick_timeout_seconds(45)
	ds.set_pick_remaining_seconds(32)
	for dl in ["2;base.ShockRaiders", "1;base.CinderMilitant", "1;base.ExplosiveShot", "1;base.TacticalBriefing", "1;base.FieldTactician"]:
		ds.add_decklist(dl)
	var draft_cands: Array = [
		_make_card("dc1", "Oracle of Singularity", "8", [GS.Types.Knowledge.BLUE], 5, 7, 0, "Unit", "Forecast 3.", false, false, "None"),
		_make_card("dc2", "Alchemical Cataclysm", "7", [GS.Types.Knowledge.RED], 0, 0, 0, "Action", "Deal 5 damage to all units and players.", false, false, "None"),
		_make_card("dc3", "Apex Predator", "6", [GS.Types.Knowledge.GREEN], 6, 6, 0, "Unit", "Adapt 2, Trample.", false, false, "None"),
	]
	draft._on_pick_requested(ds, draft_cands, "Pick 1 of 2 — Round 4")
	if is_instance_valid(draft._pick_timer_label):
		draft._pick_timer_label.text = "PICK TIMER: 32s"
	await _capture("07_draft_screen.png")
	draft.queue_free()
	await _wait_frames(3)

	# ── 8-14. GameBoard (1920x1080, 1280x720, mobile 960x540) + Modals ──
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(VisualBoard)
	board.card_move_duration = 0.0
	add_child(board)
	await _wait_frames(4)
	var state = _make_board_state()
	board.update_game_state(state)
	SS.selection_message = "Main Phase — Play cards, study a card, or declare attackers."
	await _wait_frames(3)
	var preview_card = _make_card(
		"prev_1", "Directorate Apex Rig", "6", [GS.Types.Knowledge.YELLOW, GS.Types.Knowledge.BLUE], 5, 7, 2,
		"Unit", "Retaliate. Command 2 — Allied units gain +1/+1.", false, false, "Play", "player", "base", "alt_01", 0, 2
	)
	GS.show_card_preview(preview_card, false, true)
	await _wait_frames(4)
	await _capture("08_gameboard_desktop_1920x1080.png")
	GS.close_bigger_popup()
	await _wait_frames(2)

	# 11. ForecastModal over GameBoard (1920x1080)
	var fc_modal = ForecastModal.new()
	add_child(fc_modal)
	fc_modal.setup([
		_make_card("fc1", "Cinder Militant", "1", [GS.Types.Knowledge.RED], 2, 1, 0, "Unit", "Shrapnel 1.", false, false, "Deck"),
		_make_card("fc2", "Oracle of Singularity", "8", [GS.Types.Knowledge.BLUE], 5, 7, 0, "Unit", "Forecast 3.", false, false, "Deck"),
		_make_card("fc3", "Doomsday Cultist", "2", [GS.Types.Knowledge.PURPLE], 2, 1, 0, "Unit", "Drain.", false, false, "Deck"),
	], "audit-forecast")
	fc_modal.move_to_bottom("fc3")
	await _capture("11_modal_forecast.png")
	fc_modal.queue_free()
	await _wait_frames(2)

	# 12. Void/Purged Zone Viewer Popup over GameBoard (1920x1080)
	board._find_board_node("PlayerDiscardClick")._open_discard_pile("void")
	await _capture("12_modal_void_purged.png")
	GS.clear_popup()
	board._find_board_node("Popup")._zone_viewer_forced_open = false
	await _wait_frames(2)

	# 13. EmoteOverlay (tray + local & opponent popups) over GameBoard (1920x1080)
	var emote_overlay := board.find_child("EmoteOverlay", true, false) as Control
	var emote_btn := board.find_child("EmoteToggleButton", true, false) as Button
	if is_instance_valid(emote_overlay):
		emote_overlay.popup_dwell_seconds = 10.0
	board.set_action_log_open(false, false)
	if is_instance_valid(emote_btn):
		emote_btn.button_pressed = true
	board._on_emote_received("player", "emote_salute", 1000)
	board._on_emote_received("opponent", "emote_thinking", 1010)
	await _wait_frames(4)
	await _capture("13_modal_emote_overlay.png")
	if is_instance_valid(emote_btn):
		emote_btn.button_pressed = false
	await _wait_frames(2)

	# 14. PostGameSummary over GameBoard (1920x1080)
	var ge = GS.ServerGameMessages.GameEnd.new()
	ge.set_win(true)
	var ru = ge.new_rankUpdate()
	ru.set_ladder(GS.Types.RankLadder.RANK_LADDER_CONSTRUCTED)
	ru.set_oldRating(1240)
	ru.set_newRating(1268)
	ru.set_delta(28)
	ru.set_oldTier("Initiate")
	ru.set_oldDivision("II")
	ru.set_newTier("Initiate")
	ru.set_newDivision("I")
	ru.set_promoted(true)
	RankBadgePanel.store_from_game_end(ge)
	GS.set_meta(RunStateStore.META_LAST_RUN_UPDATE, {"wins": 5, "losses": 1, "status": "ACTIVE"})
	board.show_game_result(true)
	await _capture("14_modal_post_game_summary.png")
	board._find_board_node("AiVsAiResult").hide()
	await _wait_frames(2)

	# 9. GameBoard at 1280x720 with Action Log open
	await _set_viewport(1280, 720)
	board.set_action_log_open(true, false)
	board._layout_board_hud()
	await _capture("09_gameboard_1280x720.png")
	board.set_action_log_open(false, false)

	# 10. GameBoard at compact mobile 960x540 (larger hand + AutoPassButton)
	await _set_viewport(960, 540)
	board._layout_board_hud()
	var ph = board._find_board_node("PlayerHand")
	if is_instance_valid(ph):
		ph.queue_sort()
	await _capture("10_gameboard_mobile_960x540.png")

	SS.selection_message = ""
	board.queue_free()
	await _wait_frames(3)

	# ── 15. SideboardOverlay (1920x1080) ──
	await _set_viewport(1920, 1080)
	var sb := SideboardOverlay.new()
	add_child(sb)
	await _wait_frames(2)
	sb.apply_sideboard_state({
		"series_id": "audit_bo3",
		"next_game_number": 2,
		"player_wins": 1,
		"opponent_wins": 0,
		"current_main_deck": hybrid_deck.get("lines", []),
		"current_sideboard": hybrid_deck.get("sideboard_lines", []),
		"registered_main_deck": hybrid_deck.get("lines", []),
		"registered_sideboard": hybrid_deck.get("sideboard_lines", []),
		"min_main_deck_size": 45,
		"max_main_deck_size": 0,
		"max_sideboard_size": 15,
		"max_copies_per_card": 3,
		"is_draft": false,
		"remaining_seconds": 118,
		"player_ready": false,
		"opponent_ready": true,
		"you_play_first_next": true,
	})
	await _capture("15_modal_sideboard_overlay.png")
	sb.queue_free()
	await _wait_frames(2)

	# ── 16. Store (1920x1080) ──
	var store = load("res://src/Store/Store.tscn").instantiate()
	store.auto_connect = false
	store.persist_local_equip = false
	add_child(store)
	await _wait_frames(4)
	store.select_tab("featured")
	store.select_item("foil_etched_gold")
	await _wait_frames(6)
	await _capture("16_store_featured.png")
	store.queue_free()
	await _wait_frames(2)

	# ── 17. TournamentRuns (1920x1080) ──
	var runs = load("res://src/Runs/TournamentRuns.tscn").instantiate()
	runs.auto_connect = false
	add_child(runs)
	await _wait_frames(3)
	runs.select_format("constructed")
	await _capture("17_tournament_runs.png")
	runs.queue_free()
	await _wait_frames(2)

	# ── 21-22. Theme Spot Checks on MainMenu (1280x720) ──
	await _set_viewport(1280, 720)
	O.set_theme_id("parallax_steel", false)
	var menu_steel = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	add_child(menu_steel)
	await _wait_frames(3)
	menu_steel.refresh_tutorial_badge(tmp_tut_cfg)
	await _capture("21_theme_parallax_steel.png")
	menu_steel.queue_free()
	await _wait_frames(2)

	O.set_theme_id("high_contrast", false)
	var menu_hc = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	add_child(menu_hc)
	await _wait_frames(3)
	menu_hc.refresh_tutorial_badge(tmp_tut_cfg)
	await _capture("22_theme_high_contrast.png")
	menu_hc.queue_free()
	await _wait_frames(2)

	# Cleanup temporary state & configs
	O.set_theme_id(prev_theme_id, false)
	O.set_animation_speed(prev_anim_speed, true)
	O.smart_pass = prev_smart_pass
	StoreState.clear_all()
	RunStateStore.clear_all()
	SocialStateStore.clear_all()
	RankBadgePanel.clear_last_rank_update()
	GS.set_meta(RunStateStore.META_LAST_RUN_UPDATE, {})
	CardVariantCatalog.set_settings_path_override("")
	EmoteCatalog.set_settings_path_override("")
	for tmp_cfg in [tmp_variant_cfg, tmp_emote_cfg, tmp_tut_cfg]:
		if FileAccess.file_exists(tmp_cfg):
			DirAccess.remove_absolute(ProjectSettings.globalize_path(tmp_cfg))

	print("COMPREHENSIVE_VISUAL_AUDIT_OK: count=%d dir=%s" % [_captured_count, _out_dir])
	get_tree().quit(0)
