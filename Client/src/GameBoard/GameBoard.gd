extends Node2D

# Live match view. Server snapshots are reconciled into stable card nodes,
# while local selection, animation, HUD layout, and tutorial input stay here.
# Live-match action availability follows flags supplied by the server.

signal tutorial_action(action: String, payload: Variant)

var tutorial_mode := false
var tutorial_submit_enabled := false
var arrows = []
var block_arrows = []
var _state_revision = 0
var _zone_bytes = {}
var _display_values = {}
var _damage_values := {}
var _presented_state = null
var _combat_presentation_busy := false
var _queued_combat_states: Array = []
var _board_hud_root: Control
var _phase_backdrop: Control
var _opponent_hud: Control
var _player_hud: Control
var _stack_container: Control
var _action_buttons: HBoxContainer
var _selection_text: Label
var _selection_message_panel: Panel
var _phase_indicator: PanelContainer
var _phase_step_chips: Array[PanelContainer] = []
var _phase_step_labels: Array[Label] = []
var _phase_steps: Array = []
var _turn_direction_frame: PanelContainer
var _turn_direction_arrow: Node2D
var _turn_direction_tween: Tween
var _turn_direction_active_player_id := ""
var _information_panels := {}
var _opponent_front: Control
var _opponent_deck_area: Control
var _opponent_hand: Control
var _opponent_hand_mask: Control
var _player_front: Control
var _player_deck_area: Control
var _player_hand: Control
var _opponent_layout_row: Control
var _player_layout_row: Control
var _battle_right_spacer: Control
var _board_area_overlay: Control
var _board_area_labels: Array = []
var _board_area_labels_enabled := false
var auto_pass_pending := false
var _player_time_ms := 0
var _opponent_time_ms := 0
var _clock_active_player_id := ""
var _clock_snapshot_msec := 0
var _clock_initialized := false
var _clock_running := true
var _match_loading_started_msec := 0
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")
const MATCH_LOADING_TIMEOUT_MS := 20000
@export_range(0.0, 2.0, 0.01) var card_move_duration := MotionTokens.CARD_MOVE
var _card_movement
var _battle_left_spacer: Control
var _options_button: Button
var _auto_pass_button: Button
var _auto_pass_touch_index := -1
var _auto_pass_touch_start := Vector2.ZERO
var _auto_pass_token := 0
var _deck_count_badges := {}
var _void_count_badges := {}
var _post_game_refs := {}
var _action_log = preload("res://src/GameBoard/BoardActionLog.gd").new()
var _action_log_button: Button
var _action_log_drawer: PanelContainer
var _action_log_unread := 0
var _series_pill: PanelContainer
var _series_pill_label: Label
var _sideboard_overlay: Control
var _emote_button: Button
var _mute_emotes_button: Button
var _emote_overlay: Control
var _spectator_hud_pill: PanelContainer
var _spectator_hud_label: Label
var _leave_spectate_button: Button
var _spectator_sideboard_banner: PanelContainer
var _spectator_sideboard_label: Label
var _deck_touch_state := {}
var _tutorial_target_touches := {}
const CARD_ZONES = ["PlayerHand", "PlayerUnitArea", "PlayerAssetArea", "PlayerDiscard", "OpponentHand", "OpponentUnitArea", "OpponentAssetArea", "OpponentDiscard", "Stack"]

func _find_board_node(node_name: String):
	return find_child(node_name, true, false)

func _on_board_theme_changed(_theme_id: String = "") -> void:
	_apply_deck_card_backs()

func _apply_deck_card_backs() -> void:
	var tex := GS.get_card_back_texture(O.card_back_accent_id, O.theme_id)
	if tex == null:
		return
	for deck_name in ["PlayerDeck", "OpponentDeck"]:
		var deck_panel := _find_board_node(deck_name) as Control
		if not is_instance_valid(deck_panel):
			continue
		var sb := deck_panel.get_theme_stylebox("panel")
		if sb is StyleBoxTexture:
			var dup := (sb as StyleBoxTexture).duplicate() as StyleBoxTexture
			dup.texture = tex
			deck_panel.add_theme_stylebox_override("panel", dup)

func _ready():
	# The profile socket finds or starts a match; its response then opens the
	# match socket. Tutorial mode supplies local snapshots through the same view.
	if OS.get_cmdline_user_args().has("--ai-vs-ai-demo"):
		GS.queue_type = GS.Types.GameType.AI_VS_AI
		GS.game_decklist = GS.ai_vs_ai_demo_decklist.duplicate()
	var pending_direct := SocialStateStore.consume_pending_direct_match()
	GS.close_connections()
	_match_loading_started_msec = Time.get_ticks_msec()
	_apply_reference_board_composition()
	_apply_deck_card_backs()
	if not O.theme_changed.is_connected(_on_board_theme_changed):
		O.theme_changed.connect(_on_board_theme_changed)
	if not O.settings_changed.is_connected(_on_board_settings_changed):
		O.settings_changed.connect(_on_board_settings_changed)
	SFX.reset_match()
	SFX.set_board_damage_presentation_active(true)
	if tutorial_mode:
		_prepare_tutorial_client()
		return
	preload("res://src/MainMenu/RankBadgePanel.gd").clear_last_rank_update()
	if not pending_direct.is_empty() and pending_direct.get("game") != null:
		var is_spec := bool(pending_direct.get("is_spectator", false))
		var room_code := str(pending_direct.get("room_code", ""))
		var spec_count := int(pending_direct.get("spectator_count", 0))
		GS.gameType = int(pending_direct.get("game_type", GS.Types.GameType.BO1_CONSTRUCTED))
		GS.aiId = str(pending_direct.get("ai_id", ""))
		if pending_direct.get("series") != null:
			Bo3StateStore.store_series_from_proto(pending_direct.get("series"))
		else:
			Bo3StateStore.clear_series_state()
		SocialStateStore.set_match_social_meta(
			room_code,
			bool(pending_direct.get("is_private", false)),
			bool(pending_direct.get("allow_spectators", false)),
			spec_count)
		if is_spec:
			SocialStateStore.set_spectator_session(true, pending_direct["game"].get_id(), room_code, spec_count)
			GS.is_waiting = true
		else:
			SocialStateStore.clear_spectator_session()
			GS.is_spectating_ai_match = false
		initialize_game_state(pending_direct["game"])
		return
	SocialStateStore.clear_spectator_session()
	SocialStateStore.set_match_social_meta("", false, false, 0)
	Bo3StateStore.clear_series_state()
	var socket = preload("res://src/MainMenu/RankedProfileSocket.gd").new()
	socket.connect("initialize_game_state", initialize_game_state)
	socket.connect("got_login_response", func(): socket.joinQueue(GS.queue_type))
	GS.socket = socket
	socket.connect_to_server()

func _apply_reference_board_composition():
	# Reparent scene-authored controls into the current top/center/bottom layout.
	# The original nodes retain their signals and behavior after the move.
	var main_container = _find_board_node("MainContainer")
	var old_layout = _find_board_node("HBoxContainer")
	var old_display_area = _find_board_node("DisplayArea")
	var old_opponent_display = _find_board_node("OpponentDisplay")
	var old_player_display = _find_board_node("PlayerDisplay")
	var play_area = _find_board_node("PlayArea")
	var stack_container = _find_board_node("StackContainer")
	_stack_container = stack_container
	_action_buttons = stack_container.get_node_or_null("Buttons") as HBoxContainer if stack_container else null
	var opponent_hand_zone = _find_board_node("OpponentHand")
	_player_hand = _find_board_node("ScrollContainer4")
	if not main_container or not old_layout or not old_display_area or not old_opponent_display \
			or not old_player_display or not play_area or not stack_container or not _action_buttons \
			or not opponent_hand_zone or not _player_hand:
		return

	_opponent_hand = opponent_hand_zone.get_parent()
	_opponent_front = old_opponent_display.find_child("OpponentDisplayFront", true, false)
	_opponent_deck_area = old_opponent_display.find_child("OpponentDeckArea", true, false)
	_player_front = old_player_display.find_child("PlayerDisplayFront", true, false)
	_player_deck_area = old_player_display.find_child("PlayerDeckArea", true, false)
	if not _opponent_front or not _opponent_deck_area or not _player_front or not _player_deck_area:
		return

	# Replace the left-side HUD column with top and bottom rows around the board.
	var board_layout = VBoxContainer.new()
	board_layout.name = "BoardLayout"
	board_layout.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	board_layout.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	board_layout.size_flags_vertical = Control.SIZE_EXPAND_FILL
	board_layout.add_theme_constant_override("separation", 0)
	main_container.remove_child(old_layout)
	main_container.add_child(board_layout)

	var opponent_row = Control.new()
	opponent_row.name = "OpponentHudRow"
	opponent_row.custom_minimum_size = Vector2(0, 260)
	_opponent_layout_row = opponent_row
	board_layout.add_child(opponent_row)
	var battle_row = HBoxContainer.new()
	battle_row.name = "BattleRow"
	battle_row.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	battle_row.size_flags_vertical = Control.SIZE_EXPAND_FILL
	battle_row.add_theme_constant_override("separation", 8)
	board_layout.add_child(battle_row)
	var player_row = Control.new()
	player_row.name = "PlayerHudRow"
	player_row.custom_minimum_size = Vector2(0, 260)
	_player_layout_row = player_row
	board_layout.add_child(player_row)

	old_layout.remove_child(play_area)
	old_layout.remove_child(stack_container)
	_battle_left_spacer = Control.new()
	_battle_left_spacer.name = "BattleHudLeftClearance"
	_battle_left_spacer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	battle_row.add_child(_battle_left_spacer)
	battle_row.add_child(play_area)
	_battle_right_spacer = Control.new()
	_battle_right_spacer.name = "BattleHudClearance"
	_battle_right_spacer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	battle_row.add_child(_battle_right_spacer)
	play_area.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	play_area.size_flags_vertical = Control.SIZE_EXPAND_FILL
	play_area.clip_contents = true
	var play_container = _find_board_node("PlayContainer") as PanelContainer
	if play_container:
		play_container.add_theme_stylebox_override("panel", StyleBoxEmpty.new())
	stack_container.custom_minimum_size.x = 180
	stack_container.size_flags_horizontal = Control.SIZE_FILL
	stack_container.size_flags_vertical = Control.SIZE_EXPAND_FILL
	stack_container.clip_contents = true
	_selection_text = _find_board_node("SelectionText") as Label
	if _selection_text:
		_selection_text.custom_minimum_size = Vector2.ZERO
		_selection_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		_selection_text.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_selection_text.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		_selection_text.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_selection_message_panel = Panel.new()
		_selection_message_panel.name = "SelectionMessageArea"
		_selection_message_panel.custom_minimum_size = Vector2.ZERO
		_selection_message_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var tm := preload("res://src/Themes/ThemeManager.gd")
		_selection_message_panel.add_theme_stylebox_override("panel", tm.make_textured_panel("popup", Color(0.84, 1.02, 1.08, 0.96), 10.0, 6.0))
		_selection_text.get_parent().remove_child(_selection_text)
		_selection_message_panel.add_child(_selection_text)
		_selection_text.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		_selection_text.offset_left = 10.0
		_selection_text.offset_right = -10.0
		_selection_text.offset_top = 6.0
		_selection_text.offset_bottom = -6.0
		_selection_message_panel.hide()
	old_layout.queue_free()

	_phase_backdrop = Control.new()
	_phase_backdrop.name = "BoardPhaseBackdrop"
	_phase_backdrop.size = get_viewport_rect().size
	_phase_backdrop.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_phase_backdrop)
	move_child(_phase_backdrop, main_container.get_index())

	var hud_layer = CanvasLayer.new()
	hud_layer.name = "BoardHudLayer"
	hud_layer.layer = 2
	add_child(hud_layer)
	_board_hud_root = Control.new()
	_board_hud_root.name = "BoardHudRoot"
	_board_hud_root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_board_hud_root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_board_hud_root.visible = false
	hud_layer.add_child(_board_hud_root)

	_opponent_hud = Control.new()
	_opponent_hud.name = "OpponentDisplay"
	_opponent_hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_opponent_hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_board_hud_root.add_child(_opponent_hud)
	_opponent_hand_mask = Control.new()
	_opponent_hand_mask.name = "OpponentHandMask"
	_opponent_hand_mask.clip_contents = true
	_opponent_hand_mask.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_opponent_hud.add_child(_opponent_hand_mask)
	_player_hud = Control.new()
	_player_hud.name = "PlayerDisplay"
	_player_hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_player_hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_board_hud_root.add_child(_player_hud)
	_board_hud_root.add_child(_stack_container)
	_opponent_front.reparent(_opponent_hud)
	_opponent_deck_area.reparent(_opponent_hud)
	_opponent_hand.reparent(_opponent_hand_mask)
	_player_front.reparent(_player_hud)
	_player_deck_area.reparent(_player_hud)
	_player_hand.reparent(_player_hud)
	_action_buttons.reparent(_player_hud)
	if _selection_message_panel:
		_player_hud.add_child(_selection_message_panel)
	old_display_area.queue_free()
	_prepare_information_panels()
	_setup_deck_count_hover()
	_setup_deck_and_void_badges()
	_create_options_button()
	_create_auto_pass_button()
	_create_action_log_ui()
	_setup_touch_scroll_containers()
	_setup_loading_panel_touch()
	_create_phase_indicator()
	_create_turn_direction_indicator()
	_create_bo3_series_ui()
	_create_emote_ui()
	_create_spectator_hud_ui()
	_setup_board_area_overlay()
	var divider = _find_board_node("PlayAreaSeparator")
	if divider is ColorRect:
		divider.show()
		divider.color = Color.TRANSPARENT
		divider.mouse_filter = Control.MOUSE_FILTER_IGNORE
		divider.custom_minimum_size.y = 84.0
		var mark = divider.get_node_or_null("SeparatorMark")
		if mark:
			mark.hide()
	for area_name in ["OpponentAssetArea", "PlayerAssetArea"]:
		var asset_area = _find_board_node(area_name)
		var asset_scroll = asset_area.get_parent() as ScrollContainer if asset_area else null
		if asset_scroll:
			asset_scroll.custom_minimum_size.y = 80.0
			asset_scroll.size_flags_vertical = Control.SIZE_FILL
	var old_phase_label = _find_board_node("Phase")
	if old_phase_label:
		old_phase_label.hide()

	get_viewport().size_changed.connect(_layout_board_hud)
	_action_buttons.minimum_size_changed.connect(_layout_board_hud)
	_layout_board_hud()
	O.apply_current_theme(self)

func _create_auto_pass_button() -> void:
	if not is_instance_valid(_action_buttons) or is_instance_valid(_auto_pass_button):
		return
	var btn := Button.new()
	btn.name = "AutoPassButton"
	btn.toggle_mode = true
	btn.custom_minimum_size = Vector2(108.0, 46.0)
	btn.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	btn.theme = O.get_active_theme()
	btn.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
	btn.add_theme_font_size_override("font_size", 16)
	btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	btn.tooltip_text = "Toggle Auto-Pass when you have no legal actions"
	btn.toggled.connect(_on_auto_pass_toggled)
	btn.gui_input.connect(_on_auto_pass_gui_input)
	_action_buttons.add_child(btn)
	_action_buttons.move_child(btn, 0)
	_auto_pass_button = btn
	_sync_auto_pass_button()

func _sync_auto_pass_button() -> void:
	if not is_instance_valid(_auto_pass_button):
		return
	var spectating: bool = bool(GS.is_spectating_ai_match) or SocialStateStore.is_spectating() or tutorial_mode
	_auto_pass_button.visible = not spectating
	_auto_pass_button.set_pressed_no_signal(O.smart_pass)
	_auto_pass_button.text = "AUTO: ON" if O.smart_pass else "AUTO: OFF"
	_auto_pass_button.theme_type_variation = &"PrimaryButton" if O.smart_pass else &"GhostButton"

func _on_auto_pass_toggled(pressed: bool) -> void:
	if TouchInput.consume_suppressed_press(_auto_pass_button):
		return
	O.set_smart_pass(pressed)
	SFX.play(&"ui_confirm" if pressed else &"ui_cancel")

func _on_auto_pass_gui_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if event is InputEventScreenTouch and is_instance_valid(_auto_pass_button):
		if event.pressed:
			if _auto_pass_touch_index == -1:
				_auto_pass_touch_index = event.index
				_auto_pass_touch_start = event.position
		elif event.index == _auto_pass_touch_index:
			var start_pos := _auto_pass_touch_start
			_auto_pass_touch_index = -1
			if not TouchInput.is_touch_canceled(event) \
					and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD \
					and Rect2(Vector2.ZERO, _auto_pass_button.size).grow(12.0).has_point(event.position):
				var next_val := not O.smart_pass
				_auto_pass_button.set_pressed_no_signal(next_val)
				TouchInput.suppress_press(_auto_pass_button)
				O.set_smart_pass(next_val)
				SFX.play(&"ui_confirm" if next_val else &"ui_cancel")
				_auto_pass_button.accept_event()

func _on_board_settings_changed() -> void:
	_sync_auto_pass_button()
	if not O.smart_pass:
		_auto_pass_token += 1
		auto_pass_pending = false
	elif GS.gameState != null and should_smart_pass(GS.gameState):
		check_smart_pass_deferred(GS.gameState, _state_revision)

func _setup_deck_and_void_badges() -> void:
	var tm := preload("res://src/Themes/ThemeManager.gd")
	var badge_font: Font = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")
	for prefix in ["Opponent", "Player"]:
		var deck := _find_board_node(prefix + "Deck") as Control
		if is_instance_valid(deck) and deck.get_node_or_null(prefix + "DeckBadge") == null:
			var pill := PanelContainer.new()
			pill.name = prefix + "DeckBadge"
			pill.mouse_filter = Control.MOUSE_FILTER_IGNORE
			pill.set_anchors_preset(Control.PRESET_BOTTOM_WIDE)
			pill.offset_left = 10.0
			pill.offset_right = -10.0
			pill.offset_top = -54.0
			pill.offset_bottom = -8.0
			pill.add_theme_stylebox_override("panel", tm.make_textured_pill(Color(0.95, 0.90, 0.78, 0.96), 8.0, 2.0))
			var lbl := Label.new()
			lbl.name = prefix + "DeckBadgeLabel"
			lbl.text = "DECK 0"
			lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
			lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
			lbl.add_theme_font_override("font", badge_font)
			lbl.add_theme_font_size_override("font_size", 28)
			lbl.add_theme_color_override("font_color", Color("#F3DFA8"))
			lbl.add_theme_color_override("font_outline_color", Color("#080A0C"))
			lbl.add_theme_constant_override("outline_size", 5)
			pill.add_child(lbl)
			deck.add_child(pill)
			_deck_count_badges[prefix] = lbl
		var discard_click := _find_board_node(prefix + "DiscardClick") as Control
		if is_instance_valid(discard_click) and discard_click.get_node_or_null(prefix + "VoidBadge") == null:
			var vpill := PanelContainer.new()
			vpill.name = prefix + "VoidBadge"
			vpill.mouse_filter = Control.MOUSE_FILTER_IGNORE
			vpill.set_anchors_preset(Control.PRESET_BOTTOM_WIDE)
			vpill.offset_left = 10.0
			vpill.offset_right = -10.0
			vpill.offset_top = -54.0
			vpill.offset_bottom = -8.0
			vpill.add_theme_stylebox_override("panel", tm.make_textured_pill(Color(0.86, 0.80, 0.98, 0.96), 8.0, 2.0))
			var vlbl := Label.new()
			vlbl.name = prefix + "VoidBadgeLabel"
			vlbl.text = "VOID 0"
			vlbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			vlbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
			vlbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
			vlbl.add_theme_font_override("font", badge_font)
			vlbl.add_theme_font_size_override("font_size", 26)
			vlbl.add_theme_color_override("font_color", Color("#EAE4F5"))
			vlbl.add_theme_color_override("font_outline_color", Color("#080A0C"))
			vlbl.add_theme_constant_override("outline_size", 5)
			vpill.add_child(vlbl)
			discard_click.add_child(vpill)
			_void_count_badges[prefix] = vlbl

func _update_deck_and_void_badges(player, prefix: String) -> void:
	var deck_size: int = int(player.get_deckSize()) if player != null else 0
	var void_size: int = player.get_discardPile().size() if player != null else 0
	var purged_size: int = get_purged_cards(prefix == "Opponent").size()
	var deck_lbl := _deck_count_badges.get(prefix) as Label
	if is_instance_valid(deck_lbl):
		deck_lbl.text = "DECK %d" % deck_size
	var void_lbl := _void_count_badges.get(prefix) as Label
	if is_instance_valid(void_lbl):
		void_lbl.text = ("VOID %d · P%d" % [void_size, purged_size]) if purged_size > 0 else ("VOID %d" % void_size)

func get_purged_cards(is_opponent: bool) -> Array:
	return _action_log.get_purged_cards(is_opponent)

func _create_options_button():
	if not is_instance_valid(_board_hud_root) or is_instance_valid(_options_button):
		return
	var button := Button.new()
	button.name = "BoardOptionsButton"
	button.text = "MENU"
	button.icon = preload("res://assets/ui/kit/icons/png_64/ui_icon_settings_64.png")
	button.expand_icon = true
	button.custom_minimum_size = Vector2(104, 46)
	button.theme = O.get_active_theme()
	button.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
	button.add_theme_font_size_override("font_size", 18)
	button.pressed.connect(_on_board_options_pressed)
	_board_hud_root.add_child(button)
	_options_button = button

func _on_board_options_pressed():
	SFX.play(&"ui_confirm")
	var options := _find_board_node("OptionsOverlay") as Control
	if is_instance_valid(options):
		options.visible = not options.visible

func _create_action_log_ui() -> void:
	if not is_instance_valid(_board_hud_root):
		return
	if not is_instance_valid(_action_log_button):
		var button := Button.new()
		button.name = "ActionLogToggleButton"
		button.text = "LOG"
		button.toggle_mode = true
		button.custom_minimum_size = Vector2(104, 46)
		button.theme = O.get_active_theme()
		button.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		button.add_theme_font_size_override("font_size", 18)
		button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		button.toggled.connect(_on_action_log_toggled)
		_board_hud_root.add_child(button)
		_action_log_button = button
	if not is_instance_valid(_action_log_drawer):
		var drawer := preload("res://src/GameBoard/ActionLogDrawer.gd").new()
		drawer.close_requested.connect(_on_action_log_close_requested)
		_board_hud_root.add_child(drawer)
		_action_log_drawer = drawer
	var default_open: bool = bool(O.action_log_visible_by_default) and not tutorial_mode
	set_action_log_open(default_open, false)

func set_action_log_open(open_state: bool, play_sound := false) -> void:
	if is_instance_valid(_action_log_drawer):
		_action_log_drawer.visible = open_state
	if is_instance_valid(_action_log_button):
		_action_log_button.set_pressed_no_signal(open_state)
	if open_state:
		_action_log_unread = 0
	_update_action_log_button_label()
	_layout_board_hud()
	if play_sound:
		SFX.play(&"ui_confirm" if open_state else &"ui_cancel")

func _on_action_log_toggled(pressed: bool) -> void:
	set_action_log_open(pressed, true)

func _on_action_log_close_requested() -> void:
	set_action_log_open(false, true)

func _update_action_log_button_label() -> void:
	if not is_instance_valid(_action_log_button):
		return
	var is_open := is_instance_valid(_action_log_drawer) and _action_log_drawer.visible
	if not is_open and _action_log_unread > 0:
		_action_log_button.text = "LOG (%d)" % mini(_action_log_unread, 99)
	else:
		_action_log_button.text = "LOG"

func _record_action_log(previous_state, new_state) -> void:
	var added: Array[Dictionary] = _action_log.record_snapshot(previous_state, new_state)
	if added.is_empty():
		return
	if is_instance_valid(_action_log_drawer):
		_action_log_drawer.append_entries(added)
		if not _action_log_drawer.visible:
			_action_log_unread += added.size()
			_update_action_log_button_label()

func _setup_touch_scroll_containers():
	if _player_hand is ScrollContainer:
		TouchInput.attach_touch_scroll(_player_hand as ScrollContainer, true)
	for zone_name in ["OpponentAssetArea", "OpponentUnitArea", "PlayerUnitArea", "PlayerAssetArea", "Stack"]:
		var zone: Node = _find_board_node(zone_name)
		var scroll := zone.get_parent() as ScrollContainer if is_instance_valid(zone) else null
		if is_instance_valid(scroll):
			TouchInput.attach_touch_scroll(scroll)

func _setup_loading_panel_touch():
	var loading := _find_board_node("LoadingPanel") as Control
	if is_instance_valid(loading):
		loading.gui_input.connect(_on_loading_panel_input)

func _on_loading_panel_input(event: InputEvent):
	if GS.connection_error.is_empty():
		return
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event) or (event is InputEventScreenTouch and not event.pressed and not TouchInput.is_touch_canceled(event)):
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func _prepare_information_panels():
	for prefix in ["Opponent", "Player"]:
		var front = _opponent_front if prefix == "Opponent" else _player_front
		if not front:
			continue
		front.get_node("VBoxContainer").hide()
		var panel = preload("res://src/GameBoard/InformationPanel.gd").new()
		panel.name = prefix + "InformationPanel"
		front.add_child(panel)
		panel.configure(prefix == "Opponent")
		_information_panels[prefix] = panel

func _setup_deck_count_hover():
	for prefix in ["Opponent", "Player"]:
		var deck = _find_board_node(prefix + "Deck") as Control
		var count = _find_board_node(prefix + "DeckSize") as Control
		if not deck or not count:
			continue
		count.visible = false
		count.mouse_filter = Control.MOUSE_FILTER_IGNORE
		deck.mouse_entered.connect(_on_deck_mouse_hover.bind(count, true))
		deck.mouse_exited.connect(_on_deck_mouse_hover.bind(count, false))
		deck.gui_input.connect(_on_deck_touch_input.bind(deck, count))

func _on_deck_mouse_hover(count: Control, visible_state: bool):
	if TouchInput.is_touch_active_recently():
		return
	_set_deck_count_visibility(count, visible_state)

func _on_deck_touch_input(event: InputEvent, deck: Control, count: Control):
	if tutorial_mode or not (event is InputEventScreenTouch):
		return
	TouchInput.record_pointer_event(event)
	var key := deck.get_instance_id()
	if event.pressed:
		_deck_touch_state[key] = {"index": event.index, "pos": TouchInput.to_viewport_position(deck, event.position)}
	elif _deck_touch_state.has(key) and int(_deck_touch_state[key]["index"]) == event.index:
		var start_pos: Vector2 = _deck_touch_state[key]["pos"]
		_deck_touch_state.erase(key)
		var end_pos := TouchInput.to_viewport_position(deck, event.position)
		if not TouchInput.is_touch_canceled(event) and start_pos.distance_to(end_pos) < TouchInput.DRAG_THRESHOLD:
			_set_deck_count_visibility(count, not count.visible)

func _set_deck_count_visibility(count: Control, visible: bool):
	if is_instance_valid(count):
		count.visible = visible

func _setup_board_area_overlay() -> void:
	if is_instance_valid(_board_area_overlay):
		return
	var layer := CanvasLayer.new()
	layer.name = "BoardAreaLabelsLayer"
	layer.layer = 120
	add_child(layer)
	_board_area_overlay = Control.new()
	_board_area_overlay.name = "BoardAreaLabels"
	_board_area_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_board_area_overlay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	layer.add_child(_board_area_overlay)
	var areas := [
		["OPPONENT HAND", "OpponentHandMask"], ["OPPONENT INFO", "OpponentInformationPanel"],
		["OPP\nDECK", "OpponentDeck"], ["OPP\nDISCARD", "OpponentDiscardClick"],
		["OPPONENT ASSETS", "OpponentAssetArea"], ["OPPONENT UNITS", "OpponentUnitArea"],
		["PLAY AREA", "PlayContainer"], ["STACK", "StackContainer"],
		["GAME MESSAGE", "SelectionMessageArea"],
		["PLAYER ASSETS", "PlayerAssetArea"], ["PLAYER UNITS", "PlayerUnitArea"],
		["PLAYER HAND", "PlayerHand"], ["PLAYER INFO", "PlayerInformationPanel"],
		["PLAYER\nDECK", "PlayerDeckBorder"], ["PLAYER\nDISCARD", "PlayerDiscardClick"],
		["ACTIONS", "Buttons"], ["PHASE", "GamePhaseIndicator"],
		["ACTIVE PLAYER", "TurnDirectionIndicator"],
	]
	for area in areas:
		var node := _find_board_node(area[1]) as Control
		if not is_instance_valid(node):
			continue
		var outline := Panel.new()
		outline.name = area[0].replace(" ", "") + "Outline"
		outline.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var tm := preload("res://src/Themes/ThemeManager.gd")
		outline.add_theme_stylebox_override("panel", tm.make_textured_panel("card_slot", Color(0.55, 0.92, 1.0, 0.55), 2.0, 2.0))
		_board_area_overlay.add_child(outline)
		var label := Label.new()
		label.text = area[0]
		label.clip_text = true
		label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		label.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		label.add_theme_font_size_override("font_size", 11)
		label.add_theme_color_override("font_color", Color("#f2ede2"))
		label.add_theme_color_override("font_outline_color", Color("#050809"))
		label.add_theme_constant_override("outline_size", 4)
		label.add_theme_stylebox_override("normal", _board_area_label_style())
		_board_area_overlay.add_child(label)
		_board_area_labels.append({"node": node, "outline": outline, "label": label})
	_board_area_labels_enabled = OS.get_cmdline_user_args().has("--board-area-labels")
	_board_area_overlay.visible = _board_area_labels_enabled
	if _board_area_labels_enabled:
		call_deferred("_update_board_area_overlay")

func _board_area_label_style() -> StyleBoxTexture:
	var tm := preload("res://src/Themes/ThemeManager.gd")
	return tm.make_textured_panel("badge_compact", Color(0.75, 0.96, 1.06, 0.95), 5.0, 1.0)

func _update_board_area_overlay() -> void:
	if not _board_area_labels_enabled or not is_instance_valid(_board_area_overlay):
		return
	for entry in _board_area_labels:
		var node: Control = entry.node
		var outline: Control = entry.outline
		var label: Control = entry.label
		if not is_instance_valid(node) or not node.is_visible_in_tree() or node.size.x <= 0 or node.size.y <= 0:
			outline.hide()
			label.hide()
			continue
		var transform := node.get_global_transform_with_canvas()
		var rect := Rect2(transform * Vector2.ZERO, node.size * transform.get_scale().abs())
		outline.position = rect.position
		outline.size = rect.size
		label.size = Vector2(minf(maxf(110, label.get_combined_minimum_size().x), maxf(72, rect.size.x - 8)), 30)
		label.position = rect.position + Vector2(4, 4)
		if node.name == "OpponentDeck" or node.name == "PlayerDeckBorder":
			label.position.x = minf(rect.position.x + rect.size.x - label.size.x - 4,
				get_viewport_rect().size.x - label.size.x - 4)
		outline.show()
		label.show()

func _unhandled_key_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo and event.keycode == KEY_F3:
		_board_area_labels_enabled = not _board_area_labels_enabled
		if is_instance_valid(_board_area_overlay):
			_board_area_overlay.visible = _board_area_labels_enabled
			if _board_area_labels_enabled:
				call_deferred("_update_board_area_overlay")
		get_viewport().set_input_as_handled()

func _create_phase_indicator():
	if not is_instance_valid(_board_hud_root) or is_instance_valid(_phase_indicator):
		return
	_phase_steps = [
		{"phase": GS.Types.Phase.MAIN_BEFORE, "label": "MAIN 1", "name": "Main Before"},
		{"phase": GS.Types.Phase.ATTACK, "label": "ATTACK", "name": "Attack"},
		{"phase": GS.Types.Phase.ATTACK_PLAY, "label": "ATK PLAY", "name": "Attack Play"},
		{"phase": GS.Types.Phase.BLOCK, "label": "BLOCK", "name": "Block"},
		{"phase": GS.Types.Phase.BLOCK_PLAY, "label": "BLK PLAY", "name": "Block Play"},
		{"phase": GS.Types.Phase.MAIN_AFTER, "label": "MAIN 2", "name": "Main After"},
	]
	_phase_indicator = PanelContainer.new()
	_phase_indicator.name = "GamePhaseIndicator"
	_phase_indicator.custom_minimum_size = Vector2(180, 48)
	_phase_indicator.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_phase_indicator.z_index = 0
	var tm := preload("res://src/Themes/ThemeManager.gd")
	_phase_indicator.add_theme_stylebox_override("panel", tm.make_textured_panel("popup", Color.WHITE, 4.0, 4.0))
	_phase_backdrop.add_child(_phase_indicator)
	var margins := MarginContainer.new()
	margins.add_theme_constant_override("margin_left", 5)
	margins.add_theme_constant_override("margin_top", 4)
	margins.add_theme_constant_override("margin_right", 5)
	margins.add_theme_constant_override("margin_bottom", 4)
	_phase_indicator.add_child(margins)
	var col := VBoxContainer.new()
	col.add_theme_constant_override("separation", 3)
	col.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margins.add_child(col)
	var chip := PanelContainer.new()
	chip.name = "CurrentPhaseCell"
	chip.custom_minimum_size = Vector2(0, 30)
	chip.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	chip.size_flags_vertical = Control.SIZE_EXPAND_FILL
	chip.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var label := Label.new()
	label.name = "CurrentPhaseLabel"
	label.text = "MAIN 1"
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	label.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
	label.add_theme_font_size_override("font_size", 17)
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	chip.add_child(label)
	col.add_child(chip)
	_phase_step_chips.append(chip)
	_phase_step_labels.append(label)
	var pips := HBoxContainer.new()
	pips.name = "PhaseStepPips"
	pips.alignment = BoxContainer.ALIGNMENT_CENTER
	pips.add_theme_constant_override("separation", 4)
	pips.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for index in range(_phase_steps.size()):
		var pip := ColorRect.new()
		pip.name = "StepPip%d" % index
		pip.custom_minimum_size = Vector2(18, 3)
		pip.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		pip.color = Color("#2C3338")
		pip.mouse_filter = Control.MOUSE_FILTER_IGNORE
		pips.add_child(pip)
	col.add_child(pips)

func _create_turn_direction_indicator() -> void:
	_turn_direction_frame = PanelContainer.new()
	_turn_direction_frame.name = "TurnDirectionIndicator"
	_turn_direction_frame.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_turn_direction_frame.z_index = 0
	_turn_direction_frame.add_theme_stylebox_override("panel", _phase_indicator.get_theme_stylebox("panel").duplicate())
	_phase_backdrop.add_child(_turn_direction_frame)
	_turn_direction_arrow = Node2D.new()
	_turn_direction_arrow.name = "ActivePlayerTriangle"
	_turn_direction_arrow.position = Vector2(23, 23)
	_turn_direction_frame.add_child(_turn_direction_arrow)
	var glow = Polygon2D.new()
	glow.polygon = PackedVector2Array([Vector2(0, -16), Vector2(16, 12), Vector2(-16, 12)])
	glow.color = Color(0.784, 0.635, 0.294, 0.28)
	_turn_direction_arrow.add_child(glow)
	var triangle = Polygon2D.new()
	triangle.polygon = PackedVector2Array([Vector2(0, -12), Vector2(12, 9), Vector2(-12, 9)])
	triangle.color = Color("#C8A24B")
	_turn_direction_arrow.add_child(triangle)

func _update_turn_direction_indicator(state) -> void:
	var result = preload("res://src/GameBoard/BoardPhasePresentation.gd").update_direction(self, state, _turn_direction_arrow, _turn_direction_active_player_id, _turn_direction_tween)
	_turn_direction_active_player_id = result.active_id
	_turn_direction_tween = result.tween


func _update_phase_indicator(state):
	preload("res://src/GameBoard/BoardPhasePresentation.gd").update(state, _phase_indicator, _phase_steps, _phase_step_chips, _phase_step_labels)


func _prepare_tutorial_client():
	GS.gameType = GS.Types.GameType.TUTORIAL
	GS.is_waiting = false
	GS.is_spectating_ai_match = false
	GS.connection_error = ""
	GS.pending_decision = ""
	GS.clear_popup()
	_find_board_node("LoadingPanel").hide()
	_find_board_node("AiVsAiResult").hide()
	_find_board_node("OptionsOverlay").hide()
	_install_tutorial_input_targets()

func _install_tutorial_input_targets():
	var targets = {
		"OpponentDisplayFront": "opponent_info",
		"OpponentDeck": "opponent_deck",
		"OpponentUnitArea": "opponent_zone",
		"PlayerDisplayFront": "player_info",
		"PlayerDeckBorder": "player_deck",
		"PlayerUnitArea": "player_zone"
	}
	for node_name in targets:
		var control = _find_board_node(node_name)
		if not control is Control:
			continue
		if node_name in ["OpponentUnitArea", "PlayerUnitArea", "PlayerDeckBorder", "OpponentDeck"]:
			control.mouse_filter = Control.MOUSE_FILTER_PASS
		control.gui_input.connect(_on_tutorial_target_input.bind(targets[node_name]))
	for deck_node_name in ["PlayerDeck", "PlayerDeckSize", "OpponentDeckSize"]:
		var deck_child = _find_board_node(deck_node_name)
		if deck_child is Control:
			deck_child.mouse_filter = Control.MOUSE_FILTER_PASS
	var submit = _find_board_node("TutorialSubmit")
	if submit:
		submit.pressed.connect(_on_tutorial_submit_pressed)

func _on_tutorial_target_input(event, target_id: String):
	if not tutorial_mode:
		return
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		notify_tutorial_action("target_click", target_id)
	elif event is InputEventScreenTouch:
		if event.pressed:
			_tutorial_target_touches[target_id] = {"index": event.index, "pos": event.position}
		elif _tutorial_target_touches.has(target_id) and int(_tutorial_target_touches[target_id]["index"]) == event.index:
			var start_pos: Vector2 = _tutorial_target_touches[target_id]["pos"]
			_tutorial_target_touches.erase(target_id)
			if not TouchInput.is_touch_canceled(event) and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD:
				notify_tutorial_action("target_click", target_id)

func _on_tutorial_socket_action(action: String, payload: Variant):
	notify_tutorial_action(action, payload)

func notify_tutorial_action(action: String, payload: Variant = null):
	if tutorial_mode:
		tutorial_action.emit(action, payload)

func _create_tutorial_submit_button():
	var action_layer = CanvasLayer.new()
	action_layer.name = "TutorialActionLayer"
	action_layer.layer = 120
	add_child(action_layer)
	var submit = Button.new()
	submit.name = "TutorialSubmit"
	submit.custom_minimum_size = Vector2(240, 56)
	submit.size = submit.custom_minimum_size
	submit.theme = O.get_active_theme()
	submit.theme_type_variation = &"PrimaryButton"
	submit.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
	submit.add_theme_font_size_override("font_size", 22)
	submit.text = "SUBMIT"
	submit.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	submit.visible = false
	action_layer.add_child(submit)
	_layout_tutorial_submit_button()
	get_viewport().size_changed.connect(_layout_tutorial_submit_button)

func _layout_tutorial_submit_button():
	var submit = _find_board_node("TutorialSubmit")
	if not submit or not is_instance_valid(_player_front):
		return
	submit.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	var info_rect = _player_front.get_global_rect()
	var hud_scale = _player_front.scale.x
	submit.scale = Vector2.ONE * hud_scale
	submit.position = Vector2(info_rect.end.x - submit.size.x * hud_scale,
		info_rect.position.y - (submit.size.y + 8.0) * hud_scale)

func _on_tutorial_submit_pressed():
	if not tutorial_mode or not GS.gameState or not GS.gameSocket:
		return
	match GS.gameState.get_phase():
		GS.Types.Phase.ATTACK:
			GS.gameSocket.select_attackers()
		GS.Types.Phase.BLOCK:
			GS.gameSocket.select_blockers()

func set_tutorial_submit_enabled(enabled: bool):
	tutorial_submit_enabled = enabled
	var submit = _find_board_node("TutorialSubmit")
	if submit:
		submit.visible = enabled
		if enabled and GS.gameState:
			submit.text = "DECLARE ATTACK" if GS.gameState.get_phase() == GS.Types.Phase.ATTACK else "CONFIRM BLOCKS"
		submit.disabled = (GS.gameState.get_phase() == GS.Types.Phase.ATTACK \
			and SS.selected_single.is_empty()) or (GS.gameState.get_phase() == GS.Types.Phase.BLOCK \
			and SS.selected.is_empty())

func _create_bo3_series_ui() -> void:
	if is_instance_valid(_board_hud_root) and not is_instance_valid(_series_pill):
		_series_pill = PanelContainer.new()
		_series_pill.name = "Bo3SeriesPill"
		_series_pill.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_series_pill.visible = false
		var tm := preload("res://src/Themes/ThemeManager.gd")
		_series_pill.add_theme_stylebox_override("panel", tm.make_textured_pill(Color(1.08, 0.98, 0.78, 1.0), 10.0, 4.0))
		_series_pill_label = Label.new()
		_series_pill_label.name = "Bo3SeriesPillLabel"
		_series_pill_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_series_pill_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		_series_pill_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_series_pill_label.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		_series_pill_label.add_theme_font_size_override("font_size", 16)
		_series_pill_label.add_theme_color_override("font_color", Color("#E2BE6A"))
		_series_pill.add_child(_series_pill_label)
		_board_hud_root.add_child(_series_pill)
	if not is_instance_valid(_sideboard_overlay):
		var sb_layer := CanvasLayer.new()
		sb_layer.name = "Bo3SideboardLayer"
		sb_layer.layer = 95
		add_child(sb_layer)
		_sideboard_overlay = preload("res://src/GameBoard/SideboardOverlay.gd").new()
		_sideboard_overlay.sideboard_submitted.connect(_on_sideboard_submitted)
		_sideboard_overlay.forfeit_series_requested.connect(_on_forfeit_series_requested)
		sb_layer.add_child(_sideboard_overlay)
	_refresh_series_pill()

func _refresh_series_pill() -> void:
	if not is_instance_valid(_series_pill) or not is_instance_valid(_series_pill_label):
		return
	if tutorial_mode or not Bo3StateStore.has_active_series():
		_series_pill.visible = false
		return
	_series_pill_label.text = Bo3StateStore.format_series_pill(Bo3StateStore.get_series_state())
	_series_pill.visible = true

func _on_sideboard_updated(sb_dict: Dictionary) -> void:
	if SocialStateStore.is_spectating():
		return
	var was_open := is_instance_valid(_sideboard_overlay) and _sideboard_overlay.visible
	_clock_running = false
	_update_game_clocks()
	var result_panel := _find_board_node("AiVsAiResult") as Control
	if is_instance_valid(result_panel):
		result_panel.hide()
	_hide_rank_delta_panel()
	_refresh_series_pill()
	if is_instance_valid(_sideboard_overlay):
		_sideboard_overlay.apply_sideboard_state(sb_dict)
		if not was_open:
			SFX.play(&"bo3_sideboard")

func _on_series_next_game_started(series_dict: Dictionary, next_state, _ai_id: String) -> void:
	if is_instance_valid(_sideboard_overlay):
		_sideboard_overlay.hide()
	var result_panel := _find_board_node("AiVsAiResult") as Control
	if is_instance_valid(result_panel):
		result_panel.hide()
	_hide_rank_delta_panel()
	# Reset visual caches so Game 2 / Game 3 renders cleanly with zero phantom cards from prior games.
	_zone_bytes.clear()
	_display_values.clear()
	_damage_values.clear()
	_presented_state = null
	_queued_combat_states.clear()
	_combat_presentation_busy = false
	remove_target_arrows(false)
	remove_target_arrows(true)
	GS.block_arrow_targets.clear()
	SS.clear_selection_data()
	GS.clear_popup()
	_action_log.reset()
	_action_log_unread = 0
	if is_instance_valid(_action_log_drawer):
		_action_log_drawer.clear_entries()
	if is_instance_valid(_emote_overlay) and _emote_overlay.has_method("clear_active_popups"):
		_emote_overlay.clear_active_popups()
	var gnum := maxi(2, int(series_dict.get("current_game_number", 2)))
	var pw := int(series_dict.get("player_wins", 0))
	var ow := int(series_dict.get("opponent_wins", 0))
	_append_action_log_system_event("system", "Bo3 Series — Game %d started (You %d – %d Opp)." % [gnum, pw, ow])
	_update_action_log_button_label()
	_refresh_series_pill()
	_refresh_spectator_hud()
	update_game_state(next_state)

func _append_action_log_system_event(category: String, text: String) -> void:
	if text.is_empty():
		return
	var entry: Dictionary = _action_log.record_event(category, text)
	var list: Array[Dictionary] = [entry]
	if is_instance_valid(_action_log_drawer):
		_action_log_drawer.append_entries(list)
		if not _action_log_drawer.visible:
			_action_log_unread += 1
			_update_action_log_button_label()

func _on_sideboard_submitted(main_lines: Array, sb_lines: Array, ready: bool) -> void:
	if SocialStateStore.is_spectating() or GS.is_spectating_ai_match:
		return
	if GS.gameSocket and GS.gameSocket.has_method("submit_sideboard"):
		GS.gameSocket.submit_sideboard(main_lines, sb_lines, ready)

func _on_forfeit_series_requested() -> void:
	if SocialStateStore.is_spectating() or GS.is_spectating_ai_match:
		return
	if GS.gameSocket and GS.gameSocket.has_method("forfeit_series"):
		GS.gameSocket.forfeit_series()

func _create_spectator_hud_ui() -> void:
	if not is_instance_valid(_board_hud_root):
		return
	var tm := preload("res://src/Themes/ThemeManager.gd")
	if not is_instance_valid(_spectator_hud_pill):
		_spectator_hud_pill = PanelContainer.new()
		_spectator_hud_pill.name = "SpectatorHudPill"
		_spectator_hud_pill.visible = false
		_spectator_hud_pill.add_theme_stylebox_override("panel", tm.make_textured_pill(Color(0.76, 0.96, 1.12, 0.94), 12.0, 4.0))

		var row := HBoxContainer.new()
		row.name = "SpectatorHudRow"
		row.alignment = BoxContainer.ALIGNMENT_CENTER
		row.add_theme_constant_override("separation", 10)
		_spectator_hud_pill.add_child(row)

		var dot := ColorRect.new()
		dot.name = "SpectatorLiveDot"
		dot.custom_minimum_size = Vector2(10, 10)
		dot.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		dot.color = Color("#52B8D8")
		dot.mouse_filter = Control.MOUSE_FILTER_IGNORE
		row.add_child(dot)

		_spectator_hud_label = Label.new()
		_spectator_hud_label.name = "SpectatorHudLabel"
		_spectator_hud_label.text = "SPECTATING"
		_spectator_hud_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		_spectator_hud_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_spectator_hud_label.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		_spectator_hud_label.add_theme_font_size_override("font_size", 16)
		_spectator_hud_label.add_theme_color_override("font_color", Color("#DDF2FA"))
		row.add_child(_spectator_hud_label)

		_leave_spectate_button = Button.new()
		_leave_spectate_button.name = "LeaveSpectateButton"
		_leave_spectate_button.text = "LEAVE SPECTATE"
		_leave_spectate_button.custom_minimum_size = Vector2(138, 34)
		_leave_spectate_button.theme = O.get_active_theme()
		_leave_spectate_button.theme_type_variation = &"GhostButton"
		_leave_spectate_button.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		_leave_spectate_button.add_theme_font_size_override("font_size", 15)
		_leave_spectate_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		_leave_spectate_button.pressed.connect(leave_spectate_mode)
		row.add_child(_leave_spectate_button)

		_board_hud_root.add_child(_spectator_hud_pill)

	if not is_instance_valid(_spectator_sideboard_banner):
		_spectator_sideboard_banner = PanelContainer.new()
		_spectator_sideboard_banner.name = "SpectatorSideboardBanner"
		_spectator_sideboard_banner.visible = false
		_spectator_sideboard_banner.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_spectator_sideboard_banner.add_theme_stylebox_override("panel", tm.make_textured_panel("popup", Color(1.06, 0.98, 0.82, 0.96), 18.0, 12.0))

		_spectator_sideboard_label = Label.new()
		_spectator_sideboard_label.name = "SpectatorSideboardLabel"
		_spectator_sideboard_label.text = "PLAYERS ARE SIDEBOARDING BETWEEN GAMES\nNext game will start automatically."
		_spectator_sideboard_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_spectator_sideboard_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		_spectator_sideboard_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_spectator_sideboard_label.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		_spectator_sideboard_label.add_theme_font_size_override("font_size", 18)
		_spectator_sideboard_label.add_theme_color_override("font_color", Color("#F3DFA8"))
		_spectator_sideboard_banner.add_child(_spectator_sideboard_label)
		_board_hud_root.add_child(_spectator_sideboard_banner)

	_refresh_spectator_hud()

func _refresh_spectator_hud() -> void:
	var is_live_spec := SocialStateStore.is_spectating()
	var room_code := SocialStateStore.get_active_room_code()
	var spec_count := SocialStateStore.get_spectator_count()
	var sideboarding := SocialStateStore.is_spectator_sideboarding()
	if is_instance_valid(_spectator_hud_pill):
		if is_live_spec:
			_spectator_hud_pill.visible = true
			if is_instance_valid(_spectator_hud_label):
				_spectator_hud_label.text = SocialStateStore.format_spectator_hud_label(
					room_code, spec_count, sideboarding, GS.gameId)
			if is_instance_valid(_leave_spectate_button):
				_leave_spectate_button.visible = true
		elif SocialStateStore.is_private_match() and not room_code.is_empty():
			_spectator_hud_pill.visible = true
			if is_instance_valid(_spectator_hud_label):
				var suffix := ("  ·  %d WATCHING" % spec_count) if spec_count > 0 else ""
				_spectator_hud_label.text = "PRIVATE ROOM  ·  %s%s" % [room_code.to_upper(), suffix]
			if is_instance_valid(_leave_spectate_button):
				_leave_spectate_button.visible = false
		else:
			_spectator_hud_pill.visible = false
	if is_instance_valid(_spectator_sideboard_banner):
		_spectator_sideboard_banner.visible = is_live_spec and sideboarding
	_layout_board_hud()

func _on_spectator_status_updated(_status_dict: Dictionary) -> void:
	_refresh_series_pill()
	_refresh_spectator_hud()

func leave_spectate_mode() -> void:
	SFX.play(&"ui_cancel")
	if is_instance_valid(GS.gameSocket) and GS.gameSocket.has_method("leave_spectate"):
		GS.gameSocket.leave_spectate()
	SocialStateStore.clear_spectator_session()
	GS.is_spectating_ai_match = false
	if is_inside_tree():
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func _create_emote_ui() -> void:
	if not is_instance_valid(_board_hud_root):
		return
	if not is_instance_valid(_emote_button):
		var button := Button.new()
		button.name = "EmoteToggleButton"
		button.text = "EMOTE"
		button.icon = preload("res://assets/ui/emotes/emote_salute.png")
		button.expand_icon = true
		button.toggle_mode = true
		button.custom_minimum_size = Vector2(104, 46)
		button.theme = O.get_active_theme()
		button.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		button.add_theme_font_size_override("font_size", 17)
		button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		button.tooltip_text = "Open in-match sticker emotes"
		button.toggled.connect(_on_emote_button_toggled)
		_board_hud_root.add_child(button)
		_emote_button = button
	if not is_instance_valid(_mute_emotes_button):
		var mute_btn := Button.new()
		mute_btn.name = "MuteEmotesButton"
		mute_btn.text = "MUTE OPP"
		mute_btn.icon = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_on_64.png")
		mute_btn.expand_icon = true
		mute_btn.toggle_mode = true
		mute_btn.custom_minimum_size = Vector2(104, 46)
		mute_btn.theme = O.get_active_theme()
		mute_btn.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		mute_btn.add_theme_font_size_override("font_size", 16)
		mute_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		mute_btn.tooltip_text = "Mute or unmute opponent emotes"
		mute_btn.toggled.connect(_on_mute_emotes_button_toggled)
		_board_hud_root.add_child(mute_btn)
		_mute_emotes_button = mute_btn
	if not is_instance_valid(_emote_overlay):
		var overlay := preload("res://src/GameBoard/EmoteOverlay.gd").new()
		overlay.emote_selected.connect(_on_emote_selected)
		overlay.opponent_mute_changed.connect(_on_emote_mute_changed)
		overlay.tray_visibility_changed.connect(_on_emote_tray_visibility_changed)
		_board_hud_root.add_child(overlay)
		_emote_overlay = overlay
	_sync_emote_controls_state()

func _sync_emote_controls_state() -> void:
	var spectating: bool = bool(GS.is_spectating_ai_match) or SocialStateStore.is_spectating()
	var muted: bool = is_instance_valid(_emote_overlay) and bool(_emote_overlay.is_opponent_muted())
	if is_instance_valid(_emote_button):
		_emote_button.visible = not spectating
		_emote_button.set_pressed_no_signal(is_instance_valid(_emote_overlay) and bool(_emote_overlay.is_tray_open()))
	if is_instance_valid(_mute_emotes_button):
		_mute_emotes_button.set_pressed_no_signal(muted)
		_mute_emotes_button.text = "OPP MUTED" if muted else "MUTE OPP"
		_mute_emotes_button.icon = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_off_64.png") if muted else preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_on_64.png")

func _on_emote_button_toggled(pressed: bool) -> void:
	if is_instance_valid(_emote_overlay):
		_emote_overlay.toggle_tray(pressed)
	SFX.play(&"ui_confirm" if pressed else &"ui_cancel")

func _on_emote_tray_visibility_changed(open_state: bool) -> void:
	if is_instance_valid(_emote_button):
		_emote_button.set_pressed_no_signal(open_state)

func _on_mute_emotes_button_toggled(pressed: bool) -> void:
	if is_instance_valid(_emote_overlay):
		_emote_overlay.set_opponent_muted(pressed, true)
	SFX.play(&"ui_confirm")

func _on_emote_mute_changed(_muted: bool) -> void:
	_sync_emote_controls_state()

func _on_emote_selected(emote_id: String) -> void:
	send_emote(emote_id)

func send_emote(emote_id: String) -> int:
	if GS.is_spectating_ai_match or SocialStateStore.is_spectating() or emote_id.is_empty():
		return ERR_UNAUTHORIZED if (GS.is_spectating_ai_match or SocialStateStore.is_spectating()) else ERR_INVALID_PARAMETER
	if GS.gameSocket and GS.gameSocket.has_method("send_emote"):
		var err: int = int(GS.gameSocket.send_emote(emote_id))
		if err == OK:
			SFX.play(&"ui_confirm")
		return err
	# Local/offline fixture board fallback (no live socket): animate locally so tests & previews work.
	if is_instance_valid(_emote_overlay):
		_emote_overlay.show_emote(true, emote_id)
		SFX.play(&"ui_confirm")
		return OK
	return ERR_UNAVAILABLE

func _on_emote_received(sender_id: String, emote_id: String, _sent_at_ms: int) -> void:
	if not is_instance_valid(_emote_overlay):
		return
	var shown: bool = bool(_emote_overlay.handle_emote_event(sender_id, GS.playerId, emote_id))
	if shown:
		SFX.play(&"emote_ping")
		var em_catalog = preload("res://src/GameBoard/EmoteCatalog.gd")
		var label: String = str(em_catalog.get_emote(emote_id).get("label", emote_id))
		var actor := "You" if sender_id == GS.playerId else "Opponent"
		_append_action_log_system_event("system", "%s emoted: %s." % [actor, label])

func _update_emote_button_cooldown_label() -> void:
	if not is_instance_valid(_emote_button) or not is_instance_valid(_emote_overlay):
		return
	var wait_ms: int = int(_emote_overlay.get_cooldown_remaining_ms())
	var target_text: String = ("WAIT %.1fs" % (float(wait_ms) / 1000.0)) if wait_ms > 0 else "EMOTE"
	if _emote_button.text != target_text:
		_emote_button.text = target_text

func _layout_board_hud():
	if not is_instance_valid(_board_hud_root):
		return
	var win := get_window()
	var phys_size := Vector2(win.size) if DisplayServer.get_name() != "headless" and win != null and win.size.x > 0 and win.size.y > 0 else Vector2.ZERO
	preload("res://src/GameBoard/BoardHudLayout.gd").apply(get_viewport_rect().size, {
		"layout_board_hud": _layout_board_hud,
		"phase_backdrop": _phase_backdrop,
		"opponent_layout_row": _opponent_layout_row,
		"player_layout_row": _player_layout_row,
		"battle_left_spacer": _battle_left_spacer,
		"battle_right_spacer": _battle_right_spacer,
		"opponent_front": _opponent_front,
		"player_front": _player_front,
		"options_button": _options_button,
		"action_log_button": _action_log_button,
		"action_log_drawer": _action_log_drawer,
		"series_pill": _series_pill,
		"emote_button": _emote_button,
		"mute_emotes_button": _mute_emotes_button,
		"emote_overlay": _emote_overlay,
		"spectator_hud_pill": _spectator_hud_pill,
		"spectator_sideboard_banner": _spectator_sideboard_banner,
		"action_buttons": _action_buttons,
		"selection_message_panel": _selection_message_panel,
		"stack_container": _stack_container,
		"phase_indicator": _phase_indicator,
		"turn_direction_frame": _turn_direction_frame,
		"phase_step_labels": _phase_step_labels,
		"opponent_hand_mask": _opponent_hand_mask,
		"opponent_hand": _opponent_hand,
		"opponent_deck_area": _opponent_deck_area,
		"player_deck_area": _player_deck_area,
		"player_hand": _player_hand
	}, O.card_height, TouchInput.get_safe_insets(get_viewport()), phys_size)
	if not _post_game_refs.is_empty():
		preload("res://src/GameBoard/PostGameSummary.gd").layout(self, _post_game_refs)
	if _board_area_labels_enabled:
		call_deferred("_update_board_area_overlay")


func _place_board_hud_control(control: Control, position: Vector2, size: Vector2,
			control_scale: float = 1.0):
	preload("res://src/GameBoard/BoardHudLayout.gd").place(control, position, size, control_scale)


func initialize_game_state(new_state):
	_match_loading_started_msec = 0
	_action_log.reset()
	_action_log_unread = 0
	if is_instance_valid(_action_log_drawer):
		_action_log_drawer.clear_entries()
	if is_instance_valid(_emote_overlay) and _emote_overlay.has_method("clear_active_popups"):
		_emote_overlay.clear_active_popups()
	_update_action_log_button_label()
	# Establish IDs before creating the match socket or displaying any zones.
	GS.gameState = new_state
	GS.gameId = new_state.get_id()
	GS.playerId = new_state.get_player().get_id()

	_find_board_node("PlayerEnergyDisplay").find_child("AvatarContainer", true, false).set_name(new_state.get_player().get_id())
	_find_board_node("OpponentEnergyDisplay").find_child("AvatarContainer", true, false).set_name(new_state.get_opponent().get_id())
	if not tutorial_mode:
		initialize_game_socket()
	else:
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()
	_sync_auto_pass_button()
	_sync_emote_controls_state()
	_refresh_series_pill()
	_refresh_spectator_hud()
	update_game_state(new_state)
	if is_instance_valid(_board_hud_root):
		_board_hud_root.visible = true

func initialize_game_socket():
	var gameSocket = preload("res://src/GameBoard/RankedGameSocket.gd").new()
	gameSocket.sync_baseline_from_state(GS.gameState)
	gameSocket.connect("update_game_state", update_game_state)
	gameSocket.connect("game_ended", show_game_result)
	gameSocket.connect("sideboard_updated", _on_sideboard_updated)
	gameSocket.connect("series_next_game_started", _on_series_next_game_started)
	gameSocket.connect("series_state_updated", func(_s): _refresh_series_pill())
	gameSocket.connect("emote_received", _on_emote_received)
	gameSocket.connect("spectator_status_updated", _on_spectator_status_updated)
	gameSocket.connect("connection_status_updated", _on_connection_status_updated)
	GS.gameSocket = gameSocket
	gameSocket.connect_to_server()
	_find_board_node("LoadingPanel").set_visible(false)
	_find_board_node("AiVsAiResult").set_visible(false)
	_hide_rank_delta_panel()

func show_game_result(won):
	_clock_running = false
	_update_game_clocks()
	_hide_opponent_disconnect_banner()
	if is_instance_valid(_sideboard_overlay):
		_sideboard_overlay.hide()
	if is_instance_valid(_spectator_sideboard_banner):
		_spectator_sideboard_banner.hide()
	_refresh_series_pill()
	_refresh_spectator_hud()
	var state = GS.gameState
	if state == null:
		return
	var is_spec: bool = bool(GS.is_spectating_ai_match) or SocialStateStore.is_spectating()
	var run_update: Dictionary = preload("res://src/Runs/RunStateStore.gd").get_last_run_update()
	var summary: Dictionary = _action_log.get_match_summary()
	_post_game_refs = preload("res://src/GameBoard/PostGameSummary.gd").populate(self, state, won, is_spec, summary, run_update)
	_append_action_log_system_event("system", "Match ended: %s" % ("Victory!" if won else "Defeat."))
	if not run_update.is_empty():
		_append_action_log_system_event("system", "Tournament Run updated: %dW–%dL (%s)." % [
			int(run_update.get("wins", 0)),
			int(run_update.get("losses", 0)),
			str(run_update.get("status", "ACTIVE")),
		])
	_update_rank_delta_overlay()
	if not _post_game_refs.is_empty():
		preload("res://src/GameBoard/PostGameSummary.gd").layout(self, _post_game_refs)

func _on_post_game_rematch() -> void:
	GS.close_connections()
	SocialStateStore.clear_spectator_session()
	if is_inside_tree():
		get_tree().change_scene_to_file("res://src/GameBoard/GameBoard.tscn")

func _on_post_game_play_next() -> void:
	var is_spec: bool = bool(GS.is_spectating_ai_match) or SocialStateStore.is_spectating()
	if is_spec:
		leave_spectate_mode()
		return
	var run_update: Dictionary = preload("res://src/Runs/RunStateStore.gd").get_last_run_update()
	if not run_update.is_empty():
		GS.close_connections()
		if is_inside_tree():
			get_tree().change_scene_to_file("res://src/Runs/TournamentRuns.tscn")
		return
	_on_post_game_rematch()

func _on_post_game_return_to_menu() -> void:
	GS.close_connections()
	SocialStateStore.clear_spectator_session()
	GS.is_spectating_ai_match = false
	if is_inside_tree():
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func _is_ranked_pvp_match() -> bool:
	if tutorial_mode or GS.is_spectating_ai_match or SocialStateStore.is_spectating() or SocialStateStore.is_private_match():
		return false
	return GS.gameType == GS.Types.GameType.BO1_CONSTRUCTED \
		or GS.gameType == GS.Types.GameType.P2_DRAFT_GAME \
		or GS.gameType == GS.Types.GameType.BO3_CONSTRUCTED \
		or GS.gameType == GS.Types.GameType.P2_BO3_DRAFT_GAME

func _hide_rank_delta_panel() -> void:
	var existing = _find_board_node("RankDeltaPanel")
	if is_instance_valid(existing):
		existing.visible = false

func _update_rank_delta_overlay() -> void:
	var rank_badge_script = preload("res://src/MainMenu/RankBadgePanel.gd")
	var result_text_script = preload("res://src/GameBoard/BoardResultText.gd")
	var rank_update: Dictionary = rank_badge_script.get_last_rank_update()
	if not _is_ranked_pvp_match() or rank_update.is_empty():
		_hide_rank_delta_panel()
		return
	var formatted: Dictionary = result_text_script.format_rank_delta(rank_update)
	if formatted.is_empty():
		_hide_rank_delta_panel()
		return
	if bool(rank_update.get("promoted", false)):
		SFX.play(&"rank_promotion")
	var host_parent: Node = _post_game_refs.get("rank_slot", null)
	if not is_instance_valid(host_parent):
		host_parent = _find_board_node("AiVsAiResultLayer")
	if not is_instance_valid(host_parent):
		return
	var panel := _find_board_node("RankDeltaPanel") as PanelContainer
	if not is_instance_valid(panel):
		panel = PanelContainer.new()
		panel.name = "RankDeltaPanel"
		panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
		panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		panel.add_theme_stylebox_override("panel", preload("res://assets/ui/kit/styles/ui_panel_inset.tres"))
		var margin := MarginContainer.new()
		margin.name = "Margin"
		margin.add_theme_constant_override("margin_left", 20)
		margin.add_theme_constant_override("margin_right", 20)
		margin.add_theme_constant_override("margin_top", 10)
		margin.add_theme_constant_override("margin_bottom", 10)
		panel.add_child(margin)
		var vbox := VBoxContainer.new()
		vbox.name = "VBox"
		vbox.alignment = BoxContainer.ALIGNMENT_CENTER
		vbox.add_theme_constant_override("separation", 4)
		margin.add_child(vbox)
		var nav_font: Font = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
		var ladder_lbl := Label.new()
		ladder_lbl.name = "LadderLabel"
		ladder_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		ladder_lbl.add_theme_font_override("font", nav_font)
		ladder_lbl.add_theme_font_size_override("font_size", 16)
		ladder_lbl.add_theme_color_override("font_color", Color(0.84, 0.72, 0.48, 1.0))
		vbox.add_child(ladder_lbl)
		var tier_lbl := Label.new()
		tier_lbl.name = "TierLabel"
		tier_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		tier_lbl.add_theme_font_override("font", nav_font)
		tier_lbl.add_theme_font_size_override("font_size", 28)
		vbox.add_child(tier_lbl)
		var rating_lbl := Label.new()
		rating_lbl.name = "RatingLine"
		rating_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		rating_lbl.add_theme_font_size_override("font_size", 20)
		vbox.add_child(rating_lbl)
		var notice_lbl := Label.new()
		notice_lbl.name = "NoticeLabel"
		notice_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		notice_lbl.add_theme_font_override("font", nav_font)
		notice_lbl.add_theme_font_size_override("font_size", 18)
		vbox.add_child(notice_lbl)
		host_parent.add_child(panel)
	elif panel.get_parent() != host_parent:
		panel.reparent(host_parent, false)
	var vbox_node: Node = panel.get_node("Margin/VBox")
	var l_lbl := vbox_node.get_node("LadderLabel") as Label
	var t_lbl := vbox_node.get_node("TierLabel") as Label
	var r_lbl := vbox_node.get_node("RatingLine") as Label
	var n_lbl := vbox_node.get_node("NoticeLabel") as Label
	l_lbl.text = str(formatted.get("ladder_label", "CONSTRUCTED RANK"))
	t_lbl.text = str(formatted.get("tier_label", "INITIATE I"))
	t_lbl.add_theme_color_override("font_color", rank_badge_script.tier_color(str(formatted.get("tier_name", "Initiate"))))
	r_lbl.text = str(formatted.get("rating_line", ""))
	var delta_val := int(formatted.get("delta", 0))
	var delta_color := Color(0.45, 0.85, 0.62, 1.0) if delta_val >= 0 else Color(0.92, 0.42, 0.40, 1.0)
	r_lbl.add_theme_color_override("font_color", delta_color)
	var notice_text := str(formatted.get("notice", ""))
	n_lbl.text = notice_text
	n_lbl.visible = not notice_text.is_empty()
	if bool(formatted.get("promoted", false)):
		n_lbl.add_theme_color_override("font_color", Color(0.98, 0.82, 0.40, 1.0))
	elif bool(formatted.get("demoted", false)):
		n_lbl.add_theme_color_override("font_color", Color(0.90, 0.48, 0.44, 1.0))
	panel.visible = true

func update_game_state(new_state):
	if _combat_presentation_busy:
		_queued_combat_states.append(new_state)
		return
	if not tutorial_mode and _presented_state != null:
		var detected = preload("res://src/GameBoard/BoardDamageEvents.gd").collect(new_state, _presented_state, _damage_values, _information_panels)
		var collisions: Array = detected.events.filter(func(event): return event.kind == "collision" and _combat_pair_leaves_play(new_state, event))
		if not collisions.is_empty():
			var stagger := MotionTokens.duration(MotionTokens.DAMAGE_STAGGER)
			if stagger <= 0.0:
				for event in collisions:
					_play_damage_event(event)
				_apply_game_state_visual(new_state, true)
				return
			_combat_presentation_busy = true
			# Keep battlefield views intact until the last collision has finished.
			var sequence := create_tween()
			for event in collisions:
				sequence.tween_callback(_play_damage_event.bind(event))
				sequence.tween_interval(stagger)
			await sequence.finished
			if not is_inside_tree():
				return
			_apply_game_state_visual(new_state, true)
			_combat_presentation_busy = false
			if not _queued_combat_states.is_empty():
				var pending = _queued_combat_states.duplicate()
				_queued_combat_states.clear()
				for snapshot in pending:
					update_game_state(snapshot)
			return
	_apply_game_state_visual(new_state, false)

func _combat_pair_leaves_play(state, event: Dictionary) -> bool:
	for player in [state.get_player(), state.get_opponent()]:
		if player == null:
			continue
		for card in player.get_discardPile():
			if card.get_id() == event.source or card.get_id() == event.target:
				return true
	return false

func _apply_game_state_visual(new_state, skip_collisions: bool) -> void:
	# Compare serialized zone contents to reuse unchanged views. Keep previous
	# positions for movement and previous stats for damage animation.
	SFX.observe(new_state)
	var previous_state = _presented_state
	# Capture before reconciliation detaches obsolete source views. Initial deal
	# has no previous visible positions and intentionally does not animate.
	var origins = _capture_card_origins() if not _zone_bytes.is_empty() else {}
	var stack_top_rect := _capture_stack_top_rect()
	var prev_deck_size: int = int(_display_values.get("PlayerDeckSize", -1))
	GS.gameState = new_state
	_update_phase_indicator(new_state)
	_update_turn_direction_indicator(new_state)
	preload("res://src/GameBoard/BoardPhasePresentation.gd").maybe_spawn_banner(self, previous_state, new_state)
	_snapshot_game_clocks(new_state)
	_state_revision += 1
	if GS.is_spectating_ai_match or SocialStateStore.is_spectating() or new_state.get_activePlayer() != GS.playerId:
		GS.is_waiting = true

	_sync_player(new_state.get_player(), "Player")
	_sync_player(new_state.get_opponent(), "Opponent")
	_sync_zone("Stack", new_state.get_stack())
	_animate_zone_changes(origins, previous_state, new_state, stack_top_rect, prev_deck_size)
	_animate_damage(new_state, previous_state, skip_collisions)
	_record_action_log(previous_state, new_state)
	_update_deck_and_void_badges(new_state.get_player(), "Player")
	_update_deck_and_void_badges(new_state.get_opponent(), "Opponent")
	_presented_state = new_state

	_sync_local_block_selections()
	# Reconcile indicators without discarding unchanged hover/block arrows.
	_refresh_hover_arrows()
	if new_state.get_phase() == GS.Types.Phase.MAIN_AFTER:
		if not block_arrows.is_empty() or not GS.block_arrow_targets.is_empty():
			remove_target_arrows(true)
			GS.block_arrow_targets.clear()
	elif new_state.get_phase() == GS.Types.Phase.BLOCK_PLAY:
		populate_block_arrows(new_state)
	else:
		_sync_arrows(GS.block_arrow_targets.values(), true)

	if should_smart_pass(new_state):
		check_smart_pass_deferred(new_state, _state_revision)
	else:
		_auto_pass_token += 1
		auto_pass_pending = false

func _animate_damage(state, previous_state = null, skip_collisions: bool = false) -> void:
	_damage_values = preload("res://src/GameBoard/BoardDamagePresentation.gd").schedule(self, state, previous_state, _damage_values, _information_panels, _play_damage_event, skip_collisions)


func _ensure_vfx_overlay() -> Control:
	if not is_instance_valid(_card_movement):
		_card_movement = preload("res://src/GameBoard/CardMovement.gd").new()
		_card_movement.name = "CardMovement"
		add_child(_card_movement)
	return _card_movement.get_vfx_overlay()

func _play_damage_event(event: Dictionary) -> void:
	preload("res://src/GameBoard/BoardDamagePresentation.gd").play(event, _find_card_view, _flash_damage, _animate_card_impact, _animate_card_impact_at, self, _ensure_vfx_overlay())


func _find_attacker_for_player(cards: Array, player_id: String) -> String:
	for card in cards:
		if card.get_combat() and card.get_combat().get_attackTarget() == player_id:
			return card.get_id()
	return ""

func _find_blocker_for_attacker(cards: Array, attacker_id: String) -> String:
	for card in cards:
		if card.get_combat() and card.get_combat().get_blockedAttacker() == attacker_id:
			return card.get_id()
	return ""

func _find_state_card(cards: Array, card_id: String):
	for card in cards:
		if card.get_id() == card_id:
			return card
	return null

func _find_card_view(card_id: String) -> Control:
	for zone_name in CARD_ZONES:
		var zone: Control = _find_board_node(zone_name) as Control
		if not is_instance_valid(zone):
			continue
		for view in zone.get_children():
			var internal := view.find_child("InternalContainer", true, false)
			var stack_ids: Array = view.get_meta("stack_card_ids", []) if view.has_meta("stack_card_ids") else []
			var matches: bool = (internal and internal.card and internal.card.get_id() == card_id) or stack_ids.has(card_id)
			if matches:
				if is_instance_valid(_card_movement) and _card_movement.motions.has(card_id):
					return _card_movement.motions[card_id].ghost
				return view
	return null

func refresh_play_area_stacking() -> void:
	var state = GS.gameState
	if state == null:
		return
	var board_zones = preload("res://src/GameBoard/BoardZones.gd")
	var player = state.get_player()
	if player != null:
		var pz := board_zones.partition_play(player.get_play())
		_sync_zone("PlayerUnitArea", pz.units, true)
		_sync_zone("PlayerAssetArea", pz.assets, true)
	var opponent = state.get_opponent()
	if opponent != null:
		var oz := board_zones.partition_play(opponent.get_play())
		_sync_zone("OpponentUnitArea", oz.units, true)
		_sync_zone("OpponentAssetArea", oz.assets, true)
	_sync_local_block_selections()
	_refresh_hover_arrows()

func _animate_card_collision(attacker_id: String, blocker_id: String) -> void:
	preload("res://src/GameBoard/BoardDamagePresentation.gd").collision(attacker_id, blocker_id, _find_card_view, _flash_damage, _animate_card_impact_at)

func _animate_card_impact(card_id: String, target: Control) -> void:
	preload("res://src/GameBoard/BoardDamagePresentation.gd").impact(card_id, target, _find_card_view, _animate_card_impact_at)

func _animate_card_impact_at(view: Control, target: Vector2, travel: float) -> void:
	preload("res://src/GameBoard/BoardDamagePresentation.gd").impact_at(_card_movement, view, target, travel)

func _flash_damage(target: CanvasItem) -> void:
	preload("res://src/GameBoard/BoardDamagePresentation.gd").flash(self, target)

func _capture_card_origins():
	return preload("res://src/GameBoard/BoardMotionPlan.gd").origins(CARD_ZONES, _find_board_node, _card_movement, _screen_card_rect)


func _capture_stack_top_rect() -> Rect2:
	var stack := _find_board_node("Stack") as Control
	if is_instance_valid(stack) and stack.get_child_count() > 0:
		var top_view := stack.get_child(stack.get_child_count() - 1) as Control
		if is_instance_valid(top_view):
			return _screen_card_rect(top_view)
	return Rect2()

func _screen_card_rect(view):
	return preload("res://src/GameBoard/BoardCardGeometry.gd").screen_card_rect(view)

func _total_knowledge(player) -> int:
	if player == null:
		return 0
	var total := 0
	for group in player.get_knowledgePool():
		total += int(group.get_count())
	return total

func _animate_zone_changes(origins, previous_state = null, new_state = null, stack_top_rect: Rect2 = Rect2(), prev_deck_size: int = -1):
	var destinations = preload("res://src/GameBoard/BoardMotionPlan.gd").destinations(CARD_ZONES, _find_board_node)
	var context := {"stack_top_rect": stack_top_rect}
	if previous_state != null and new_state != null:
		var prev_p = previous_state.get_player()
		var next_p = new_state.get_player()
		if prev_p != null and next_p != null:
			context["player_drew"] = next_p.get_deckSize() < prev_p.get_deckSize() or (prev_deck_size >= 0 and next_p.get_deckSize() < prev_deck_size)
			context["player_studied"] = next_p.get_maxEnergy() > prev_p.get_maxEnergy() or _total_knowledge(next_p) > _total_knowledge(prev_p)
			var deck_node := _find_board_node("PlayerDeck") as Control
			if is_instance_valid(deck_node):
				context["player_deck_rect"] = _screen_card_rect(deck_node)
			var info_panel = _information_panels.get("Player", null)
			if is_instance_valid(info_panel):
				context["player_info_center"] = info_panel.get_global_rect().get_center()
	_card_movement = preload("res://src/GameBoard/BoardMotionPlan.gd").reconcile(self, _card_movement, origins, destinations, card_move_duration, context)


func _card_center(id, view):
	return preload("res://src/GameBoard/BoardCardGeometry.gd").card_center(self, _card_movement, id, view)

func _sync_player(player, prefix):
	# Player hand is public to this client, opponent hand is represented only by
	# hidden card backs. Battlefield cards are split into unit and asset zones.
	preload("res://src/GameBoard/BoardPlayerPresentation.gd").sync_information(player, prefix, _information_panels, _display_values, _find_board_node, _set_text_if_changed)

	preload("res://src/GameBoard/BoardZones.gd").sync_player_zones(player, prefix, _sync_zone)

func _set_text_if_changed(node_name, value):
	preload("res://src/GameBoard/BoardPlayerPresentation.gd").set_text_if_changed(node_name, value, _display_values, _find_board_node)

func _sync_zone(node_name, cards, square=false, setup=true):
	var created = preload("res://src/GameBoard/BoardZones.gd").reconcile(_find_board_node(node_name), node_name, cards, square, setup, _zone_bytes)
	if created != null:
		connect_arrow_signals(node_name, created)

func connect_arrow_signals(node_name, cards=null):
	var views = _find_board_node(node_name).get_children() if cards == null else cards
	for view in views:
		var internal = view.find_child("InternalContainer", true, false)
		if not internal.draw_target_arrows.is_connected(draw_target_arrows):
			internal.draw_target_arrows.connect(draw_target_arrows)
		if not internal.remove_target_arrows.is_connected(remove_target_arrows):
			internal.remove_target_arrows.connect(remove_target_arrows)

func _sync_local_block_selections():
	# Reused card nodes must not retain flags from a completed selection cycle.
	for key in SS.selected.keys():
		var pair = SS.selected[key]
		if pair is Array and pair.size() == 2:
			if not is_instance_valid(pair[0]) or not is_instance_valid(pair[1]) or not pair[0].is_inside_tree() or not pair[1].is_inside_tree():
				SS.selected.erase(key)
				GS.block_arrow_targets.erase(key)
	for zone_name in ["PlayerUnitArea", "OpponentUnitArea"]:
		for view in _find_board_node(zone_name).get_children():
			var internal = view.find_child("InternalContainer", true, false)
			internal.blocking = false
			internal.blocked = false
	for pair in SS.selected.values():
		if pair is Array and pair.size() == 2:
			pair[0].blocking = true
			pair[1].blocked = true

func _refresh_hover_arrows():
	var targets = []
	for zone_name in ["PlayerHand", "PlayerUnitArea", "PlayerAssetArea", "OpponentUnitArea", "OpponentAssetArea", "Stack"]:
		for view in _find_board_node(zone_name).get_children():
			var internal = view.find_child("InternalContainer", true, false)
			if internal.hover and internal.card:
				for target_id in internal.card.get_targets():
					targets.append([internal.card.get_id(), target_id])
	if GS.arrow_targets != targets:
		GS.arrow_targets = targets
	_sync_arrows(targets, false)

func _sync_arrows(targets, block):
	preload("res://src/GameBoard/BoardArrowPresentation.gd").reconcile(self, targets, block, block_arrows if block else arrows, draw_arrow)

func should_smart_pass(state) -> bool:
	if state == null or not O.smart_pass or tutorial_mode \
			or GS.is_spectating_ai_match or SocialStateStore.is_spectating():
		return false
	if GS.is_waiting or not GS.pending_decision.is_empty() or not GS.popup_cards.is_empty():
		return false
	if state.get_activePlayer() != GS.playerId:
		return false
	if state.get_phase() == GS.Types.Phase.ATTACK and not GS.can_attack():
		return true
	if state.get_phase() == GS.Types.Phase.BLOCK and not GS.can_block():
		return true
	return GS.has_initiative() and not GS.has_action() and not SS.is_selecting()

func check_smart_pass_deferred(new_state, revision):
	_auto_pass_token += 1
	var token := _auto_pass_token
	auto_pass_pending = true
	await get_tree().create_timer(0.85).timeout
	if not is_inside_tree():
		return
	if revision != _state_revision or token != _auto_pass_token:
		if token == _auto_pass_token:
			auto_pass_pending = false
		return
	auto_pass_pending = false
	if O.smart_pass and not GS.is_spectating_ai_match and not SocialStateStore.is_spectating() \
			and GS.pending_decision.is_empty() and not GS.popup_cards:
		check_smart_pass(new_state)

func check_smart_pass(new_state):
	if GS.is_spectating_ai_match or SocialStateStore.is_spectating() or not is_instance_valid(GS.gameSocket):
		return
	if not GS.is_waiting and new_state.get_activePlayer() == GS.playerId:
		if new_state.get_phase() == GS.Types.Phase.ATTACK and not GS.can_attack():
			GS.gameSocket.select_attackers()
		elif new_state.get_phase() == GS.Types.Phase.BLOCK and not GS.can_block():
			GS.gameSocket.select_blockers()
		elif GS.has_initiative() and not GS.has_action() and not SS.is_selecting():
			GS.gameSocket.pass_()

func draw_target_arrows(block = false):
	_sync_arrows(GS.block_arrow_targets.values() if block else GS.arrow_targets, block)

func remove_target_arrows(block = false):
	var store = block_arrows if block else arrows
	for arrow in store:
		if is_instance_valid(arrow):
			remove_child(arrow)
			arrow.queue_free()
	store.clear()
	if not block:
		GS.arrow_targets.clear()

func draw_arrow(start_id, end_id, color, store):
	var arrow = preload("res://src/GameBoard/TargetArrow.gd").new()
	arrow.name = "TargetArrow"
	arrow.tint = color
	arrow.set_meta("start_id", start_id)
	arrow.set_meta("end_id", end_id)
	add_child(arrow)
	store.append(arrow)
	update_arrow(arrow)

func update_arrow(arrow):
	var start_id = arrow.get_meta("start_id")
	var end_id = arrow.get_meta("end_id")
	var source = find_child(start_id, true, false)
	if not is_instance_valid(source):
		source = _find_card_view(str(start_id))
	var target = find_child(end_id, true, false)
	if not is_instance_valid(target):
		target = _find_card_view(str(end_id))
	if not is_instance_valid(source) or not is_instance_valid(target):
		arrow.visible = false
		return
	var source_center = _card_center(start_id, source)
	var target_center = _card_center(end_id, target)
	if source_center.distance_to(target_center) < 24.0:
		arrow.visible = false
		return
	var start = source_center
	var end = target_center
	# Containers can temporarily overlap while sorting; suppress reversed arrows.
	if (end - start).dot(target_center - source_center) <= 0:
		arrow.visible = false
		return
	arrow.visible = true
	arrow.set_endpoints(start, end)

func populate_block_arrows(state):
	var assignments = {}
	for player in [state.get_player(), state.get_opponent()]:
		if not player:
			continue
		for card in player.get_play():
			if card.get_combat() and card.get_combat().get_blockedAttacker():
				assignments[card.get_id()] = [card.get_id(), card.get_combat().get_blockedAttacker()]
	GS.block_arrow_targets = assignments
	_sync_arrows(assignments.values(), true)

var _opponent_disconnect_banner: PanelContainer
var _opponent_disconnect_label: Label
var _opponent_disconnect_deadline_ms: int = 0

func _ensure_opponent_disconnect_banner() -> void:
	if is_instance_valid(_opponent_disconnect_banner):
		return
	_opponent_disconnect_banner = PanelContainer.new()
	_opponent_disconnect_banner.name = "OpponentDisconnectBanner"
	_opponent_disconnect_banner.visible = false
	_opponent_disconnect_banner.z_index = 45
	_opponent_disconnect_banner.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_opponent_disconnect_banner.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_opponent_disconnect_banner.offset_left = -260.0
	_opponent_disconnect_banner.offset_right = 260.0
	_opponent_disconnect_banner.offset_top = 18.0
	_opponent_disconnect_banner.offset_bottom = 64.0
	var tm := preload("res://src/Themes/ThemeManager.gd")
	_opponent_disconnect_banner.add_theme_stylebox_override("panel", tm.make_textured_panel("popup", Color(1.18, 0.72, 0.68, 0.96), 16.0, 8.0))
	_opponent_disconnect_label = Label.new()
	_opponent_disconnect_label.name = "OpponentDisconnectLabel"
	_opponent_disconnect_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_opponent_disconnect_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_opponent_disconnect_label.add_theme_color_override("font_color", Color("#F7C8C2"))
	_opponent_disconnect_label.add_theme_font_size_override("font_size", 18)
	_opponent_disconnect_banner.add_child(_opponent_disconnect_label)
	add_child(_opponent_disconnect_banner)

func _on_connection_status_updated(status_dict: Dictionary) -> void:
	if bool(status_dict.get("disconnected", false)):
		_ensure_opponent_disconnect_banner()
		var deadline_ms: int = int(status_dict.get("forfeit_deadline_epoch_ms", 0))
		var rem_sec: int = int(status_dict.get("remaining_seconds", 90))
		if deadline_ms > 0:
			_opponent_disconnect_deadline_ms = deadline_ms
		else:
			_opponent_disconnect_deadline_ms = int(Time.get_unix_time_from_system() * 1000.0) + rem_sec * 1000
		_opponent_disconnect_banner.visible = true
		_update_opponent_disconnect_banner()
	else:
		_hide_opponent_disconnect_banner()

func _hide_opponent_disconnect_banner() -> void:
	_opponent_disconnect_deadline_ms = 0
	if is_instance_valid(_opponent_disconnect_banner):
		_opponent_disconnect_banner.visible = false

func _update_opponent_disconnect_banner() -> void:
	if _opponent_disconnect_deadline_ms <= 0 or not is_instance_valid(_opponent_disconnect_banner) or not _opponent_disconnect_banner.visible:
		return
	var now_ms: int = int(Time.get_unix_time_from_system() * 1000.0)
	var remaining_sec: int = maxi(0, int(ceil(float(_opponent_disconnect_deadline_ms - now_ms) / 1000.0)))
	if is_instance_valid(_opponent_disconnect_label):
		_opponent_disconnect_label.text = "Opponent disconnected · Auto-forfeit in %ds" % remaining_sec

func _process(_delta):
	_update_game_clocks()
	_update_emote_button_cooldown_label()
	_update_opponent_disconnect_banner()
	for arrow in arrows + block_arrows:
		if is_instance_valid(arrow):
			update_arrow(arrow)
	if _match_loading_started_msec > 0 and GS.gameState == null \
			and Time.get_ticks_msec() - _match_loading_started_msec >= MATCH_LOADING_TIMEOUT_MS:
		_match_loading_started_msec = 0
		if GS.connection_error.is_empty():
			GS.connection_error = "Match startup timed out waiting for the profile service to create the game. Check server availability and try again."
	if not GS.connection_error.is_empty():
		var loading_panel := _find_board_node("LoadingPanel") as Control
		if is_instance_valid(loading_panel) and not loading_panel.visible:
			loading_panel.show()
		var loading_text := _find_board_node("LoadingText") as Label
		if is_instance_valid(loading_text):
			loading_text.text = GS.connection_error + "\nPress Escape or tap to return to the menu."
	if GS.socket:
		GS.socket._process(_delta)
	if GS.gameSocket:
		GS.gameSocket._process(_delta)
	if tutorial_mode and tutorial_submit_enabled:
		var options: Control = _find_board_node("OptionsOverlay") as Control
		var options_open: bool = is_instance_valid(options) and options.visible
		var submit: Button = _find_board_node("TutorialSubmit") as Button
		if is_instance_valid(submit):
			submit.visible = not options_open
			if not options_open:
				set_tutorial_submit_enabled(true)

func _snapshot_game_clocks(state):
	var player = state.get_player()
	var opponent = state.get_opponent()
	_player_time_ms = maxi(0, player.get_time()) if player else 0
	_opponent_time_ms = maxi(0, opponent.get_time()) if opponent else 0
	_clock_active_player_id = state.get_activePlayer()
	_clock_snapshot_msec = Time.get_ticks_msec()
	_clock_initialized = true
	_clock_running = true

func _update_game_clocks():
	if not _clock_initialized or not GS.gameState:
		return
	var elapsed_msec = maxi(0, Time.get_ticks_msec() - _clock_snapshot_msec) if _clock_running else 0
	preload("res://src/GameBoard/BoardPlayerPresentation.gd").sync_clocks(GS.gameState, _player_time_ms, _opponent_time_ms, _clock_active_player_id, elapsed_msec, _set_text_if_changed)

func _format_clock(time_msec: int) -> String:
	return preload("res://src/GameBoard/BoardPlayerPresentation.gd").format_clock(time_msec)

func _exit_tree():
	if O.theme_changed.is_connected(_on_board_theme_changed):
		O.theme_changed.disconnect(_on_board_theme_changed)
	if O.settings_changed.is_connected(_on_board_settings_changed):
		O.settings_changed.disconnect(_on_board_settings_changed)
	_state_revision += 1
	SFX.set_board_damage_presentation_active(false)
	SocialStateStore.clear_spectator_session()
	GS.close_connections()
