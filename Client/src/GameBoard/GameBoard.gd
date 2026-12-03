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
var _board_hud_root: Control
var _phase_backdrop: Control
var _opponent_hud: Control
var _player_hud: Control
var _stack_container: Control
var _action_buttons: HBoxContainer
var _selection_text: Label
var _selection_message_panel: PanelContainer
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
@export_range(0.0, 2.0, 0.01) var card_move_duration := 0.28
var _card_movement
const CARD_ZONES = ["PlayerHand", "PlayerUnitArea", "PlayerAssetArea", "PlayerDiscard", "OpponentUnitArea", "OpponentAssetArea", "OpponentDiscard", "Stack"]

func _find_board_node(node_name: String):
	return find_child(node_name, true, false)

func _ready():
	# The profile socket finds or starts a match; its response then opens the
	# match socket. Tutorial mode supplies local snapshots through the same view.
	if OS.get_cmdline_user_args().has("--ai-vs-ai-demo"):
		GS.queue_type = GS.Types.GameType.AI_VS_AI
		GS.game_decklist = GS.ai_vs_ai_demo_decklist.duplicate()
	GS.close_connections()
	_apply_reference_board_composition()
	SFX.reset_match()
	if tutorial_mode:
		_prepare_tutorial_client()
		return
	var socket = Websocket.new()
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
	battle_row.add_child(play_area)
	_battle_right_spacer = Control.new()
	_battle_right_spacer.name = "BattleHudClearance"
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
		_selection_text.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		_selection_text.size_flags_vertical = Control.SIZE_EXPAND_FILL
		_selection_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		_selection_text.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_selection_message_panel = PanelContainer.new()
		_selection_message_panel.name = "SelectionMessageArea"
		_selection_message_panel.custom_minimum_size.y = 64
		_selection_message_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var message_style := StyleBoxFlat.new()
		message_style.bg_color = Color("#111416ee")
		message_style.border_color = Color("#68d8e6")
		message_style.set_border_width_all(1)
		message_style.set_corner_radius_all(4)
		message_style.content_margin_left = 8
		message_style.content_margin_right = 8
		message_style.content_margin_top = 6
		message_style.content_margin_bottom = 6
		_selection_message_panel.add_theme_stylebox_override("panel", message_style)
		_selection_text.get_parent().remove_child(_selection_text)
		_selection_message_panel.add_child(_selection_text)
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
	_create_phase_indicator()
	_create_turn_direction_indicator()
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
		deck.mouse_entered.connect(_set_deck_count_visibility.bind(count, true))
		deck.mouse_exited.connect(_set_deck_count_visibility.bind(count, false))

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
		var outline_style := StyleBoxFlat.new()
		outline_style.bg_color = Color(0.02, 0.04, 0.05, 0.08)
		outline_style.border_color = Color("#68d8e6")
		outline_style.set_border_width_all(2)
		outline_style.set_corner_radius_all(4)
		outline.add_theme_stylebox_override("panel", outline_style)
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

func _board_area_label_style() -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = Color("#081013")
	style.border_color = Color("#68d8e6")
	style.set_border_width_all(1)
	style.set_corner_radius_all(3)
	style.content_margin_left = 5
	style.content_margin_right = 5
	style.content_margin_top = 1
	style.content_margin_bottom = 1
	return style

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
	_phase_indicator.custom_minimum_size = Vector2(0, 46)
	_phase_indicator.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_phase_indicator.z_index = 0
	var shell = StyleBoxFlat.new()
	shell.bg_color = Color("#111416")
	shell.border_color = Color("#72685B")
	shell.set_border_width_all(1)
	shell.corner_radius_top_left = 5
	shell.corner_radius_top_right = 5
	shell.corner_radius_bottom_left = 5
	shell.corner_radius_bottom_right = 5
	shell.shadow_color = Color(0, 0, 0, 0.65)
	shell.shadow_size = 8
	shell.shadow_offset = Vector2(0, 3)
	_phase_indicator.add_theme_stylebox_override("panel", shell)
	_phase_backdrop.add_child(_phase_indicator)
	var margins = MarginContainer.new()
	margins.add_theme_constant_override("margin_left", 6)
	margins.add_theme_constant_override("margin_top", 4)
	margins.add_theme_constant_override("margin_right", 6)
	margins.add_theme_constant_override("margin_bottom", 4)
	_phase_indicator.add_child(margins)
	var row = HBoxContainer.new()
	row.add_theme_constant_override("separation", 4)
	margins.add_child(row)
	for index in range(_phase_steps.size()):
		var step = _phase_steps[index]
		var chip = PanelContainer.new()
		chip.custom_minimum_size = Vector2(0, 34)
		chip.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		chip.mouse_filter = Control.MOUSE_FILTER_IGNORE
		chip.tooltip_text = step["name"]
		var label = Label.new()
		label.text = step["label"]
		label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		label.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
		label.add_theme_font_size_override("font_size", 16)
		label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		chip.add_child(label)
		row.add_child(chip)
		_phase_step_chips.append(chip)
		_phase_step_labels.append(label)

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
	glow.color = Color(0.40, 0.87, 0.96, 0.22)
	_turn_direction_arrow.add_child(glow)
	var triangle = Polygon2D.new()
	triangle.polygon = PackedVector2Array([Vector2(0, -12), Vector2(12, 9), Vector2(-12, 9)])
	triangle.color = Color("#67DDF5")
	_turn_direction_arrow.add_child(triangle)

func _update_turn_direction_indicator(state) -> void:
	if not state or not is_instance_valid(_turn_direction_arrow):
		return
	var player = state.get_player()
	var opponent = state.get_opponent()
	if not player or not opponent:
		return
	var active_player_id = state.get_activePlayer()
	if active_player_id.is_empty():
		active_player_id = state.get_turnPlayer()
	if active_player_id != player.get_id() and active_player_id != opponent.get_id():
		return
	if active_player_id == _turn_direction_active_player_id:
		return
	var target_rotation = 0.0 if active_player_id == opponent.get_id() else PI
	if _turn_direction_active_player_id.is_empty():
		_turn_direction_arrow.rotation = target_rotation
	else:
		if _turn_direction_tween and _turn_direction_tween.is_running():
			_turn_direction_tween.kill()
		var destination = _turn_direction_arrow.rotation + wrapf(target_rotation - _turn_direction_arrow.rotation, -PI, PI)
		_turn_direction_tween = create_tween()
		_turn_direction_tween.set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
		_turn_direction_tween.tween_property(_turn_direction_arrow, "rotation", destination, 0.45)
	_turn_direction_active_player_id = active_player_id

func _update_phase_indicator(state):
	if not is_instance_valid(_phase_indicator) or state == null:
		return
	var current_index = -1
	for index in range(_phase_steps.size()):
		if _phase_steps[index]["phase"] == state.get_phase():
			current_index = index
			break
	for index in range(_phase_step_chips.size()):
		var chip_style = StyleBoxFlat.new()
		chip_style.set_border_width_all(1)
		chip_style.corner_radius_top_left = 3
		chip_style.corner_radius_top_right = 3
		chip_style.corner_radius_bottom_left = 3
		chip_style.corner_radius_bottom_right = 3
		var label_color = Color("#8D8880")
		if index == current_index:
			chip_style.bg_color = Color("#18333B")
			chip_style.border_color = Color("#67DDF5")
			chip_style.set_border_width_all(2)
			chip_style.shadow_color = Color(0.18, 0.78, 0.94, 0.65)
			chip_style.shadow_size = 6
			label_color = Color("#F3F1E9")
		elif index < current_index:
			chip_style.bg_color = Color("#28231E")
			chip_style.border_color = Color("#796448")
			label_color = Color("#D1C0A3")
		else:
			chip_style.bg_color = Color("#17191A")
			chip_style.border_color = Color("#45433F")
		_phase_step_chips[index].add_theme_stylebox_override("panel", chip_style)
		_phase_step_labels[index].add_theme_color_override("font_color", label_color)

func _prepare_tutorial_client():
	GS.gameType = GS.Types.GameType.BO1_CONSTRUCTED
	GS.playerId = "tutorial-player"
	GS.is_waiting = false
	GS.is_spectating_ai_match = false
	GS.connection_error = ""
	GS.pending_decision = ""
	GS.clear_popup()
	if is_instance_valid(_action_buttons):
		_action_buttons.hide()
	var socket = preload("res://src/Tutorial/TutorialGameSocket.gd").new()
	socket.name = "TutorialGameSocket"
	socket.action_requested.connect(_on_tutorial_socket_action)
	add_child(socket)
	GS.gameSocket = socket
	_create_tutorial_submit_button()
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
	if tutorial_mode and event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed:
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
	submit.theme = preload("res://src/Themes/MainTheme.tres")
	submit.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
	submit.add_theme_font_size_override("font_size", 22)
	submit.add_theme_stylebox_override("normal", preload("res://assets/ui/styles/button_primary_default.tres"))
	submit.add_theme_stylebox_override("hover", preload("res://assets/ui/styles/button_primary_hover.tres"))
	submit.add_theme_stylebox_override("pressed", preload("res://assets/ui/styles/button_primary_pressed.tres"))
	submit.add_theme_stylebox_override("disabled", preload("res://assets/ui/styles/button_primary_disabled.tres"))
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

func _layout_board_hud():
	if not is_instance_valid(_board_hud_root):
		return
	var viewport_size = get_viewport_rect().size
	_phase_backdrop.size = viewport_size
	var front_width = 372.0
	var front_height = 120.0
	var front_scale = minf(1.0, viewport_size.x / 1920.0)
	var deck_scale = 0.4
	var deck_size = Vector2(400, 280)
	var deck_width = deck_size.x * deck_scale
	var deck_height = deck_size.y * deck_scale
	var deck_x = viewport_size.x - deck_width - 32
	var front_x = viewport_size.x - front_width * front_scale - 8.0
	var hand_edge_height = viewport_size.y * O.card_height * 0.5
	if is_instance_valid(_opponent_layout_row):
		_opponent_layout_row.custom_minimum_size.y = hand_edge_height
	if is_instance_valid(_player_layout_row):
		_player_layout_row.custom_minimum_size.y = hand_edge_height
	if is_instance_valid(_battle_right_spacer):
		_battle_right_spacer.custom_minimum_size.x = maxf(0.0, viewport_size.x - front_x)
	var opponent_deck_y = 4.0
	var opponent_info_y = opponent_deck_y + deck_height + 8
	var player_deck_y = viewport_size.y - deck_height - 4
	var player_info_y = player_deck_y - front_height * front_scale - 8
	_place_board_hud_control(_opponent_front,
		Vector2(front_x, opponent_info_y), Vector2(front_width, front_height), front_scale)
	_place_board_hud_control(_player_front,
		Vector2(front_x, player_info_y), Vector2(front_width, front_height), front_scale)
	var action_height = 48.0
	var action_y = player_info_y - (action_height + 8.0) * front_scale
	_place_board_hud_control(_action_buttons,
		Vector2(front_x, action_y), Vector2(front_width, action_height), front_scale)
	var message_y = action_y - (64.0 + 8.0) * front_scale
	if is_instance_valid(_selection_message_panel):
		_place_board_hud_control(_selection_message_panel,
			Vector2(front_x, message_y), Vector2(front_width, 64.0), front_scale)
	if is_instance_valid(_stack_container):
		var stack_width = _stack_container.custom_minimum_size.x
		var info_column_width = front_width * front_scale
		var stack_x = front_x + (info_column_width - stack_width) * 0.5
		var stack_y = opponent_info_y + (front_height + 8.0) * front_scale
		var stack_bottom = message_y - 8.0 * front_scale
		_place_board_hud_control(_stack_container,
			Vector2(stack_x, stack_y), Vector2(stack_width, maxf(0.0, stack_bottom - stack_y)))
	if is_instance_valid(_phase_indicator):
		var phase_width = minf(1080.0, maxf(0.0, front_x - 86.0))
		var phase_size = Vector2(phase_width, 46.0)
		var phase_x = minf((front_x - phase_width) * 0.5, front_x - phase_width - 62.0)
		var phase_y = (viewport_size.y - phase_size.y) * 0.5
		_place_board_hud_control(_phase_indicator,
			Vector2(phase_x, phase_y),
			phase_size)
		_place_board_hud_control(_turn_direction_frame,
			Vector2(phase_x + phase_width + 8.0, phase_y), Vector2(46, 46))
		for label in _phase_step_labels:
			label.add_theme_font_size_override("font_size", 16 if phase_width >= 780.0 else 13)
	var opponent_hand_width = viewport_size.x * 0.76
	var opponent_card_height = viewport_size.y * O.card_height
	var opponent_visible_height = opponent_card_height * 0.5
	_place_board_hud_control(_opponent_hand_mask,
		Vector2(0, 0),
		Vector2(opponent_hand_width, opponent_visible_height))
	_place_board_hud_control(_opponent_hand, Vector2(0, -opponent_visible_height),
		Vector2(opponent_hand_width, opponent_card_height))
	_place_board_hud_control(_opponent_deck_area,
		Vector2(deck_x, opponent_deck_y), deck_size, deck_scale)
	_place_board_hud_control(_player_deck_area,
		Vector2(deck_x, player_deck_y), deck_size, deck_scale)
	var hand_width = viewport_size.x * 0.76
	var hand_height = viewport_size.y * O.card_height * 0.5
	_place_board_hud_control(_player_hand,
		Vector2(0, viewport_size.y - hand_height),
		Vector2(hand_width, hand_height))
	if _board_area_labels_enabled:
		call_deferred("_update_board_area_overlay")

func _place_board_hud_control(control: Control, position: Vector2, size: Vector2,
			control_scale: float = 1.0):
	if not is_instance_valid(control):
		return
	control.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	control.position = position
	control.size = size
	control.scale = Vector2.ONE * control_scale

func initialize_game_state(new_state):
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
	update_game_state(new_state)
	if is_instance_valid(_board_hud_root):
		_board_hud_root.visible = true

func initialize_game_socket():
	var gameSocket = GameSocket.new()
	gameSocket.connect("update_game_state", update_game_state)
	gameSocket.connect("game_ended", show_game_result)
	GS.gameSocket = gameSocket
	gameSocket.connect_to_server()
	_find_board_node("LoadingPanel").set_visible(false)
	_find_board_node("AiVsAiResult").set_visible(false)

func show_game_result(won):
	_clock_running = false
	_update_game_clocks()
	if not GS.is_spectating_ai_match:
		return
	var state = GS.gameState
	if state == null:
		return
	var winner = state.get_player().get_username() if won else state.get_opponent().get_username()
	_find_board_node("AiVsAiResultText").text = "AI VS AI MATCH COMPLETE\n%s WINS\nPress Escape for options." % winner.to_upper()
	_find_board_node("AiVsAiResult").set_visible(true)

func update_game_state(new_state):
	# Compare serialized zone contents to reuse unchanged views. Keep previous
	# positions for movement and previous stats for damage animation.
	SFX.observe(new_state)
	var previous_state = GS.gameState
	# Capture before reconciliation detaches obsolete source views. Initial deal
	# has no previous visible positions and intentionally does not animate.
	var origins = _capture_card_origins() if not _zone_bytes.is_empty() else {}
	GS.gameState = new_state
	_update_phase_indicator(new_state)
	_update_turn_direction_indicator(new_state)
	_snapshot_game_clocks(new_state)
	_state_revision += 1
	if new_state.get_activePlayer() != GS.playerId:
		GS.is_waiting = true

	_sync_player(new_state.get_player(), "Player")
	_sync_player(new_state.get_opponent(), "Opponent")
	_sync_zone("Stack", new_state.get_stack())
	_animate_zone_changes(origins)
	_animate_damage(new_state, previous_state)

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

	if O.smart_pass and not tutorial_mode:
		check_smart_pass_deferred(new_state, _state_revision)

func _animate_damage(state, previous_state = null) -> void:
	# Infer visible hits from health/shield deltas in consecutive snapshots;
	# protobuf snapshots do not carry a separate animation instruction.
	var current := {}
	var state_cards := []
	var previous_cards := []
	var previous_play := {}
	var current_discard := {}
	if previous_state:
		for previous_player in [previous_state.get_player(), previous_state.get_opponent()]:
			if previous_player:
				previous_cards.append_array(previous_player.get_play())
				for previous_card in previous_player.get_play():
					previous_play[previous_card.get_id()] = true
	for player in [state.get_player(), state.get_opponent()]:
		if player == null:
			continue
		var player_key: String = "player:" + player.get_id()
		current[player_key] = player.get_health()
		for discarded_card in player.get_discardPile():
			current_discard[discarded_card.get_id()] = true
		for card in player.get_play() + player.get_discardPile():
			state_cards.append(card)
			if card.get_combat() != null:
				current["card:" + card.get_id()] = {
					"health": card.get_combat().get_health(),
					"shield": card.get_combat().get_shield()
				}
	var linked_cards := previous_cards + state_cards
	var animated_collisions := {}
	var damage_events: Array[Dictionary] = []
	for key in current:
		if not _damage_values.has(key):
			continue
		if key.begins_with("player:"):
			if current[key] >= _damage_values[key]:
				continue
			var player_id: String = key.trim_prefix("player:")
			var panel = _information_panels.get("Player" if player_id == state.get_player().get_id() else "Opponent")
			if is_instance_valid(panel):
				var found_attackers := {}
				for source_card in linked_cards:
					if source_card.get_combat() and source_card.get_combat().get_attackTarget() == player_id:
						found_attackers[source_card.get_id()] = true
				if found_attackers.is_empty():
					damage_events.append({"kind": "player", "panel": panel, "source": ""})
				else:
					for attacker_id in found_attackers:
						damage_events.append({"kind": "player", "panel": panel, "source": attacker_id})
			continue
		var before: Dictionary = _damage_values[key]
		var after: Dictionary = current[key]
		var card_id: String = key.trim_prefix("card:")
		if after.health >= before.health and after.shield >= before.shield \
				and not (previous_play.has(card_id) and current_discard.has(card_id)):
			continue
		var card: GS.ServerGameMessages.CardP = _find_state_card(state_cards, card_id)
		var other_id := _find_blocker_for_attacker(linked_cards, card_id)
		if other_id.is_empty() and card and card.get_combat():
			other_id = card.get_combat().get_blockedAttacker()
		if other_id.is_empty():
			var previous_card = _find_state_card(previous_cards, card_id)
			if previous_card and previous_card.get_combat():
				other_id = previous_card.get_combat().get_blockedAttacker()
		if not other_id.is_empty():
			var pair := [card_id, other_id]
			pair.sort()
			var pair_key := "%s:%s" % [pair[0], pair[1]]
			if not animated_collisions.has(pair_key):
				damage_events.append({"kind": "card", "source": pair[0], "target": pair[1]})
				damage_events.append({"kind": "card", "source": pair[1], "target": pair[0]})
				animated_collisions[pair_key] = true
		else:
			damage_events.append({"kind": "card", "source": "", "target": card_id})
	_damage_values = current
	if not damage_events.is_empty():
		var sequence := create_tween()
		for damage_event in damage_events:
			sequence.tween_callback(_play_damage_event.bind(damage_event))
			sequence.tween_interval(0.46)

func _play_damage_event(event: Dictionary) -> void:
	SFX.play(&"damage")
	if event.kind == "player":
		var panel: Control = event.panel
		if is_instance_valid(panel):
			_flash_damage(panel._health_label)
			_animate_card_impact(event.source, panel)
	else:
		var target_view := _find_card_view(event.target)
		if not is_instance_valid(target_view):
			return
		_flash_damage(target_view)
		var source_view := _find_card_view(event.source)
		if is_instance_valid(source_view):
			_animate_card_impact_at(source_view, target_view.get_global_rect().get_center(), 0.5)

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
			if internal and internal.card and internal.card.get_id() == card_id:
				if is_instance_valid(_card_movement) and _card_movement.motions.has(card_id):
					return _card_movement.motions[card_id].ghost
				return view
	return null

func _animate_card_collision(attacker_id: String, blocker_id: String) -> void:
	var attacker := _find_card_view(attacker_id)
	var blocker := _find_card_view(blocker_id)
	if not is_instance_valid(attacker) or not is_instance_valid(blocker):
		return
	_flash_damage(attacker)
	_flash_damage(blocker)
	_animate_card_impact_at(attacker, blocker.get_global_rect().get_center(), 0.5)
	_animate_card_impact_at(blocker, attacker.get_global_rect().get_center(), 0.5)

func _animate_card_impact(card_id: String, target: Control) -> void:
	var view := _find_card_view(card_id)
	if is_instance_valid(view) and is_instance_valid(target):
		_animate_card_impact_at(view, target.get_global_rect().get_center(), 0.9)

func _animate_card_impact_at(view: Control, target: Vector2, travel: float) -> void:
	if not is_instance_valid(view):
		return
	if is_instance_valid(_card_movement):
		_card_movement.animate_impact(view, target, travel)

func _flash_damage(target: CanvasItem) -> void:
	target.self_modulate = Color("#ff5144")
	var flash = create_tween()
	flash.tween_property(target, "self_modulate", Color.WHITE, 0.42)

func _capture_card_origins():
	var origins = {}
	for zone_name in CARD_ZONES:
		for view in _find_board_node(zone_name).get_children():
			var data = view.find_child("InternalContainer", true, false).card
			if data and not data.get_id().is_empty():
				var rect = _card_movement.current_rect(data.get_id(), view) if is_instance_valid(_card_movement) else _screen_card_rect(view)
				origins[data.get_id()] = {"zone": zone_name, "rect": rect}
	return origins

func _screen_card_rect(view):
	var transform = view.get_global_transform_with_canvas()
	var offset = Vector2.ZERO
	var internal = view.find_child("InternalContainer", true, false)
	if internal != null and internal.has_method("get_hover_offset"):
		offset = internal.get_hover_offset()
	return Rect2(transform * offset, view.size * transform.get_scale().abs())

func _animate_zone_changes(origins):
	var destinations = {}
	for zone_name in CARD_ZONES:
		for view in _find_board_node(zone_name).get_children():
			var data = view.find_child("InternalContainer", true, false).card
			if data and not data.get_id().is_empty():
				destinations[data.get_id()] = {"zone": zone_name, "view": view, "data": data}
	if is_instance_valid(_card_movement):
		for id in _card_movement.motions.keys():
			if not destinations.has(id):
				_card_movement.cancel(id)
	for id in destinations:
		var target = destinations[id]
		if not origins.has(id) or origins[id].zone == target.zone:
			if is_instance_valid(_card_movement):
				_card_movement.refresh(id, target.data, target.zone.ends_with("UnitArea") or target.zone.ends_with("AssetArea"))
			continue
		if not is_instance_valid(_card_movement):
			_card_movement = preload("res://src/GameBoard/CardMovement.gd").new()
			_card_movement.name = "CardMovement"
			add_child(_card_movement)
		_card_movement.duration = card_move_duration
		_card_movement.animate(id, target.view, target.data, target.zone.ends_with("UnitArea") or target.zone.ends_with("AssetArea"), origins[id].rect)

func _card_center(id, view):
	if is_instance_valid(_card_movement) and _card_movement.motions.has(id):
		var rect = _card_movement.current_rect(id, view)
		return get_global_transform_with_canvas().affine_inverse() * rect.get_center()
	var offset = Vector2.ZERO
	var internal = view.find_child("InternalContainer", true, false)
	if internal != null and internal.has_method("get_hover_offset"):
		offset = internal.get_hover_offset()
	var center = view.get_global_transform_with_canvas() * (view.size * 0.5 + offset)
	return get_global_transform_with_canvas().affine_inverse() * center

func _sync_player(player, prefix):
	# Player hand is public to this client, opponent hand is represented only by
	# hidden card backs. Battlefield cards are split into unit and asset zones.
	_set_text_if_changed(prefix + "DeckSize", str(player.get_deckSize()) if player else "0")
	var panel = _information_panels.get(prefix)
	var energy = [player.get_energy(), player.get_maxEnergy(), player.get_health()] if player else []
	if _display_values.get(prefix + "Energy") != energy:
		_find_board_node(prefix + "EnergyDisplay").update_player(player)
		_display_values[prefix + "Energy"] = energy
	if is_instance_valid(panel):
		panel.update_player(player)
	var knowledge = []
	if player:
		for group in player.get_knowledgePool():
			knowledge.append([group.get_knowledge(), group.get_count()])
	if _display_values.get(prefix + "Knowledge") != knowledge:
		_find_board_node(prefix + "KnowledgeDisplay").update_pool(player.get_knowledgePool() if player else [])
		_display_values[prefix + "Knowledge"] = knowledge
		if is_instance_valid(panel):
			panel.update_pool(player.get_knowledgePool() if player else [])

	if prefix == "Opponent":
		var hand = []
		hand.resize(player.get_handSize() if player else 0)
		_sync_zone("OpponentHand", hand, false, false)
	else:
		_sync_zone("PlayerHand", player.get_hand() if player else [])
	var units = []
	var assets = []
	if player:
		for card in player.get_play():
			if card.get_types().has("Unit"):
				units.append(card)
			else:
				assets.append(card)
	_sync_zone(prefix + "UnitArea", units, true)
	_sync_zone(prefix + "AssetArea", assets, true)
	var discarded = player.get_discardPile() if player else []
	_sync_zone(prefix + "Discard", [discarded.back()] if discarded else [])

func _set_text_if_changed(node_name, value):
	if _display_values.get(node_name) != value:
		_find_board_node(node_name).text = value
		_display_values[node_name] = value

func _sync_zone(node_name, cards, square=false, setup=true):
	# Avoid rebuilding a zone when its serialized cards have not changed; that
	# preserves hover state, drag state, and in-flight movement references.
	var values = []
	if setup:
		for card in cards:
			values.append(card.to_bytes())
	else:
		values.append(cards.size())
	if _zone_bytes.get(node_name) == values and _find_board_node(node_name).get_child_count() == cards.size():
		# Refresh data references without touching the scene tree or presentation.
		if setup:
			var zone = _find_board_node(node_name)
			var ordered = cards.duplicate()
			if node_name == "Stack":
				ordered.reverse()
			for i in range(ordered.size()):
				zone.get_child(i).find_child("InternalContainer", true, false).card = ordered[i]
		return
	var created = _find_board_node(node_name).sync_cards(cards, square, setup)
	_zone_bytes[node_name] = values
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
	var store = block_arrows if block else arrows
	var desired = {}
	for pair in targets:
		desired[JSON.stringify(pair)] = pair
	var existing = {}
	for arrow in store.duplicate():
		var key = JSON.stringify([arrow.get_meta("start_id"), arrow.get_meta("end_id")])
		if desired.has(key) and not existing.has(key):
			existing[key] = arrow
		else:
			store.erase(arrow)
			remove_child(arrow)
			arrow.queue_free()
	for key in desired:
		if not existing.has(key):
			var pair = desired[key]
			draw_arrow(pair[0], pair[1], Color("80bddb") if block else Color("e5c180"), store)

func check_smart_pass_deferred(new_state, revision):
	auto_pass_pending = true
	await get_tree().create_timer(0.85).timeout
	if not is_inside_tree():
		return
	if revision != _state_revision:
		return
	auto_pass_pending = false
	if O.smart_pass and GS.pending_decision.is_empty() and not GS.popup_cards:
		check_smart_pass(new_state)

func check_smart_pass(new_state):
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
	var target = find_child(end_id, true, false)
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

func _process(_delta):
	_update_game_clocks()
	for arrow in arrows + block_arrows:
		if is_instance_valid(arrow):
			update_arrow(arrow)
	if not GS.connection_error.is_empty():
		_find_board_node("LoadingText").text = GS.connection_error + "\nPress Escape to return to the menu."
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
	var player = GS.gameState.get_player()
	var opponent = GS.gameState.get_opponent()
	var player_time = _player_time_ms
	var opponent_time = _opponent_time_ms
	if player and _clock_active_player_id == player.get_id():
		player_time = maxi(0, player_time - elapsed_msec)
	if opponent and _clock_active_player_id == opponent.get_id():
		opponent_time = maxi(0, opponent_time - elapsed_msec)
	_set_text_if_changed("PlayerClock", _format_clock(player_time))
	_set_text_if_changed("OpponentClock", _format_clock(opponent_time))

func _format_clock(time_msec: int) -> String:
	var total_seconds = ceili(float(maxi(0, time_msec)) / 1000.0)
	return "%02d:%02d" % [floori(float(total_seconds) / 60.0), total_seconds % 60]

func _exit_tree():
	_state_revision += 1
	GS.close_connections()
