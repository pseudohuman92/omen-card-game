extends Control
## Read-only Interactive Match Replay Viewer (OMEN-HISTORY-001).
## Supports step-forward/step-back, jump-to-start/end, turn jump, play/pause
## speed toggle (0.5x / 1x / 2x / 4x), timeline scrubber, and fog-of-war
## perspective toggle (Player 1 / Player 2 / Open Hands).

const ProfileStateStore = preload("res://src/Profile/ProfileStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")

const MODAL_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const CARD_SLOT_STYLE = preload("res://assets/ui/kit/styles/ui_panel_card_slot.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

const PERSPECTIVE_P1 := "player1"
const PERSPECTIVE_P2 := "player2"
const PERSPECTIVE_OPEN := "open"
const SPEED_OPTIONS: Array[float] = [0.5, 1.0, 2.0, 4.0]
const BASE_STEP_INTERVAL_SEC := 1.25

var _profile_socket: RankedProfileSocket
var _auto_connect: bool = true
var _replay: Dictionary = {}
var _frames: Array[Dictionary] = []
var _current_index: int = 0
var _perspective: String = PERSPECTIVE_P1
var _playing: bool = false
var _speed_index: int = 1
var _playback_accum: float = 0.0
var _turn_first_frame: Dictionary = {}

var _backdrop: ColorRect
var _root_margin: MarginContainer
var _title_label: Label
var _meta_label: Label
var _perspective_button: Button
var _action_banner_label: Label
var _phase_badge_label: Label

var _top_hud_label: Label
var _top_hand_hbox: HBoxContainer
var _top_board_hbox: HBoxContainer
var _stack_label: Label
var _bottom_board_hbox: HBoxContainer
var _bottom_hand_hbox: HBoxContainer
var _bottom_hud_label: Label

var _play_pause_button: Button
var _speed_button: Button
var _turn_jump_option: OptionButton
var _timeline_slider: HSlider
var _frame_counter_label: Label
var _updating_slider: bool = false

func set_auto_connect(enabled: bool) -> void:
	_auto_connect = enabled

func get_current_frame_index() -> int:
	return _current_index

func get_frame_count() -> int:
	return _frames.size()

func get_perspective() -> String:
	return _perspective

func is_playing() -> bool:
	return _playing

func get_playback_speed() -> float:
	return SPEED_OPTIONS[_speed_index]

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_build_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	if get_viewport() != null and not get_viewport().size_changed.is_connected(_apply_safe_area):
		get_viewport().size_changed.connect(_apply_safe_area)
	_on_theme_changed()
	_apply_safe_area()

	var pending_id := ProfileStateStore.consume_pending_replay_match_id()
	var cached := ProfileStateStore.get_active_replay()
	if not cached.is_empty() and (pending_id.is_empty() or str(cached.get("match_id", "")) == pending_id):
		load_replay_data(cached)
	elif _auto_connect and not pending_id.is_empty():
		_fetch_replay(pending_id)
	else:
		_render_empty_state("Select a match from Profile & Match History to load a replay.")

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	if get_viewport() != null and get_viewport().size_changed.is_connected(_apply_safe_area):
		get_viewport().size_changed.disconnect(_apply_safe_area)

func _process(delta: float) -> void:
	if not _playing or _frames.is_empty():
		return
	var step_sec := BASE_STEP_INTERVAL_SEC / get_playback_speed()
	_playback_accum += delta
	if _playback_accum >= step_sec:
		_playback_accum = 0.0
		if _current_index < _frames.size() - 1:
			seek_frame(_current_index + 1)
		else:
			set_playing(false)

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		match event.keycode:
			KEY_RIGHT:
				step_forward()
				get_viewport().set_input_as_handled()
			KEY_LEFT:
				step_backward()
				get_viewport().set_input_as_handled()
			KEY_SPACE:
				toggle_play_pause()
				get_viewport().set_input_as_handled()
			KEY_F:
				cycle_perspective()
				get_viewport().set_input_as_handled()

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	if is_instance_valid(_backdrop):
		var pal := O.get_active_palette()
		_backdrop.color = pal.get("bg_color", Color("#0C0F14"))

func _apply_safe_area() -> void:
	if not is_instance_valid(_root_margin) or get_viewport() == null:
		return
	var safe := TouchInput.get_safe_insets(get_viewport())
	_root_margin.add_theme_constant_override("margin_left", int(maxf(22.0, float(safe["left"]) + 16.0)))
	_root_margin.add_theme_constant_override("margin_right", int(maxf(22.0, float(safe["right"]) + 16.0)))
	_root_margin.add_theme_constant_override("margin_top", int(maxf(18.0, float(safe["top"]) + 12.0)))
	_root_margin.add_theme_constant_override("margin_bottom", int(maxf(18.0, float(safe["bottom"]) + 12.0)))

func _build_ui() -> void:
	_backdrop = ColorRect.new()
	_backdrop.name = "ReplayBackdrop"
	_backdrop.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_backdrop.color = Color("#0C0F14")
	add_child(_backdrop)

	_root_margin = MarginContainer.new()
	_root_margin.name = "ReplayRootMargin"
	_root_margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(_root_margin)

	var vbox := VBoxContainer.new()
	vbox.name = "ReplayMainVBox"
	vbox.add_theme_constant_override("separation", 12)
	_root_margin.add_child(vbox)

	# ── Header Bar ──────────────────────────────────────────────────────────
	var header := PanelContainer.new()
	header.name = "ReplayHeaderPanel"
	header.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
	vbox.add_child(header)

	var hm := MarginContainer.new()
	hm.add_theme_constant_override("margin_left", 18)
	hm.add_theme_constant_override("margin_top", 10)
	hm.add_theme_constant_override("margin_right", 18)
	hm.add_theme_constant_override("margin_bottom", 10)
	header.add_child(hm)

	var hrow := HBoxContainer.new()
	hrow.add_theme_constant_override("separation", 12)
	hm.add_child(hrow)

	var title_box := VBoxContainer.new()
	title_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_box.add_theme_constant_override("separation", 2)
	hrow.add_child(title_box)

	_title_label = Label.new()
	_title_label.name = "ReplayMatchTitle"
	_title_label.text = "MATCH REPLAY VIEWER"
	_title_label.add_theme_font_override("font", NAV_FONT)
	_title_label.add_theme_font_size_override("font_size", 26)
	_title_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	title_box.add_child(_title_label)

	_meta_label = Label.new()
	_meta_label.name = "ReplayMatchMeta"
	_meta_label.text = "Read-Only Replay"
	_meta_label.add_theme_font_override("font", BODY_FONT)
	_meta_label.add_theme_font_size_override("font_size", 15)
	_meta_label.add_theme_color_override("font_color", Color("#AEB4B2"))
	title_box.add_child(_meta_label)

	_perspective_button = Button.new()
	_perspective_button.name = "FogPerspectiveButton"
	_perspective_button.text = "FOG: PLAYER 1"
	_perspective_button.theme_type_variation = &"GhostButton"
	_perspective_button.custom_minimum_size = Vector2(204, 44)
	_perspective_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	_perspective_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		cycle_perspective()
	)
	hrow.add_child(_perspective_button)

	var back_btn := Button.new()
	back_btn.name = "BackToHistoryButton"
	back_btn.text = "BACK TO HISTORY"
	back_btn.theme_type_variation = &"PrimaryButton"
	back_btn.custom_minimum_size = Vector2(180, 44)
	back_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	back_btn.pressed.connect(func():
		SFX.play(&"ui_cancel")
		set_playing(false)
		if is_inside_tree() and get_tree() != null:
			get_tree().change_scene_to_file("res://src/Profile/ProfileHistoryScreen.tscn")
	)
	hrow.add_child(back_btn)

	# ── Battlefield Stage ───────────────────────────────────────────────────
	var stage := PanelContainer.new()
	stage.name = "ReplayBoardStage"
	stage.size_flags_vertical = Control.SIZE_EXPAND_FILL
	stage.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	vbox.add_child(stage)

	var sm := MarginContainer.new()
	sm.add_theme_constant_override("margin_left", 18)
	sm.add_theme_constant_override("margin_top", 12)
	sm.add_theme_constant_override("margin_right", 18)
	sm.add_theme_constant_override("margin_bottom", 12)
	stage.add_child(sm)

	var sv := VBoxContainer.new()
	sv.add_theme_constant_override("separation", 10)
	sm.add_child(sv)

	# Top Player (Opponent relative to perspective)
	_top_hud_label = _make_hud_strip(sv, "TopPlayerHud")
	_top_hand_hbox = _make_zone_strip(sv, "TopHandRow", 96)
	_top_board_hbox = _make_zone_strip(sv, "TopBoardRow", 132)

	# Center Phase / Stack / Action Banner
	var center_bar := PanelContainer.new()
	center_bar.name = "ReplayCenterBanner"
	center_bar.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color(0.92, 0.88, 0.78, 0.96), 14.0, 6.0))
	sv.add_child(center_bar)

	var ch := HBoxContainer.new()
	ch.add_theme_constant_override("separation", 14)
	center_bar.add_child(ch)

	_phase_badge_label = Label.new()
	_phase_badge_label.name = "ReplayPhaseLabel"
	_phase_badge_label.text = "TURN 1 · MAIN"
	_phase_badge_label.add_theme_font_override("font", NAV_FONT)
	_phase_badge_label.add_theme_font_size_override("font_size", 16)
	_phase_badge_label.add_theme_color_override("font_color", Color("#E2BE6A"))
	ch.add_child(_phase_badge_label)

	_action_banner_label = Label.new()
	_action_banner_label.name = "ReplayActionSummary"
	_action_banner_label.text = "Match Start"
	_action_banner_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_action_banner_label.add_theme_font_override("font", BODY_FONT)
	_action_banner_label.add_theme_font_size_override("font_size", 16)
	_action_banner_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	ch.add_child(_action_banner_label)

	_stack_label = Label.new()
	_stack_label.name = "ReplayStackLabel"
	_stack_label.text = "Stack: Empty"
	_stack_label.add_theme_font_override("font", BODY_FONT)
	_stack_label.add_theme_font_size_override("font_size", 15)
	_stack_label.add_theme_color_override("font_color", Color("#7CC0E4"))
	ch.add_child(_stack_label)

	# Bottom Player (Active perspective)
	_bottom_board_hbox = _make_zone_strip(sv, "BottomBoardRow", 132)
	_bottom_hand_hbox = _make_zone_strip(sv, "BottomHandRow", 96)
	_bottom_hud_label = _make_hud_strip(sv, "BottomPlayerHud")

	# ── Playback Controls Bar ───────────────────────────────────────────────
	var controls := PanelContainer.new()
	controls.name = "ReplayControlsBar"
	controls.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
	vbox.add_child(controls)

	var cm := MarginContainer.new()
	cm.add_theme_constant_override("margin_left", 18)
	cm.add_theme_constant_override("margin_top", 10)
	cm.add_theme_constant_override("margin_right", 18)
	cm.add_theme_constant_override("margin_bottom", 10)
	controls.add_child(cm)

	var crow := HBoxContainer.new()
	crow.add_theme_constant_override("separation", 10)
	cm.add_child(crow)

	_add_ctrl_btn(crow, "StartButton", "|<", 52, func(): seek_frame(0))
	_add_ctrl_btn(crow, "StepBackButton", "< PREV", 86, step_backward)

	_play_pause_button = _add_ctrl_btn(crow, "PlayPauseButton", "PLAY", 96, toggle_play_pause, &"PrimaryButton")
	_add_ctrl_btn(crow, "StepForwardButton", "NEXT >", 86, step_forward)
	_add_ctrl_btn(crow, "EndButton", ">|", 52, func(): seek_frame(_frames.size() - 1))

	_speed_button = _add_ctrl_btn(crow, "SpeedToggleButton", "1.0x", 72, cycle_speed)

	_turn_jump_option = OptionButton.new()
	_turn_jump_option.name = "TurnJumpOption"
	_turn_jump_option.custom_minimum_size = Vector2(138, 44)
	_turn_jump_option.item_selected.connect(_on_turn_jump_selected)
	crow.add_child(_turn_jump_option)

	_timeline_slider = HSlider.new()
	_timeline_slider.name = "ReplayTimelineSlider"
	_timeline_slider.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_timeline_slider.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	_timeline_slider.min_value = 0
	_timeline_slider.max_value = 0
	_timeline_slider.step = 1
	_timeline_slider.value_changed.connect(_on_slider_changed)
	crow.add_child(_timeline_slider)

	_frame_counter_label = Label.new()
	_frame_counter_label.name = "ReplayFrameCounter"
	_frame_counter_label.text = "0 / 0"
	_frame_counter_label.custom_minimum_size = Vector2(90, 0)
	_frame_counter_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	_frame_counter_label.add_theme_font_override("font", NAV_FONT)
	_frame_counter_label.add_theme_font_size_override("font_size", 16)
	_frame_counter_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	crow.add_child(_frame_counter_label)

func _make_hud_strip(parent: Control, node_name: String) -> Label:
	var panel := PanelContainer.new()
	panel.name = node_name + "Panel"
	panel.add_theme_stylebox_override("panel", CARD_SLOT_STYLE)
	parent.add_child(panel)

	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_left", 14)
	m.add_theme_constant_override("margin_top", 6)
	m.add_theme_constant_override("margin_right", 14)
	m.add_theme_constant_override("margin_bottom", 6)
	panel.add_child(m)

	var lbl := Label.new()
	lbl.name = node_name
	lbl.text = "—"
	lbl.add_theme_font_override("font", NAV_FONT)
	lbl.add_theme_font_size_override("font_size", 17)
	lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
	m.add_child(lbl)
	return lbl

func _make_zone_strip(parent: Control, node_name: String, min_h: int) -> HBoxContainer:
	var scroll := ScrollContainer.new()
	scroll.name = node_name + "Scroll"
	scroll.custom_minimum_size = Vector2(0, min_h)
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	parent.add_child(scroll)

	var hbox := HBoxContainer.new()
	hbox.name = node_name
	hbox.add_theme_constant_override("separation", 10)
	scroll.add_child(hbox)
	return hbox

func _add_ctrl_btn(parent: Control, node_name: String, label: String, min_w: int, cb: Callable, variation: StringName = &"GhostButton") -> Button:
	var b := Button.new()
	b.name = node_name
	b.text = label
	b.theme_type_variation = variation
	b.custom_minimum_size = Vector2(min_w, 44)
	b.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	b.add_theme_font_override("font", NAV_FONT)
	b.add_theme_font_size_override("font_size", 15)
	b.pressed.connect(func():
		SFX.play(&"ui_confirm")
		cb.call()
	)
	parent.add_child(b)
	return b

func _fetch_replay(match_id: String) -> void:
	if GS.socket != null and GS.socket.has_method("get_match_replay"):
		_profile_socket = GS.socket
	else:
		_profile_socket = RankedProfileSocket.new()
		GS.socket = _profile_socket
		_profile_socket.connect_to_server()
	if not _profile_socket.match_replay_received.is_connected(_on_replay_received):
		_profile_socket.match_replay_received.connect(_on_replay_received)
	_meta_label.text = "Loading replay %s..." % match_id.left(8)
	_profile_socket.get_match_replay(match_id, 0, 400)

func _on_replay_received(replay_dict: Dictionary) -> void:
	load_replay_data(replay_dict)

func load_replay_data(replay_dict: Dictionary) -> void:
	_replay = replay_dict
	_frames.clear()
	_turn_first_frame.clear()
	set_playing(false)

	if not bool(replay_dict.get("success", false)):
		_render_empty_state(str(replay_dict.get("error_message", "Replay unavailable.")))
		return

	var raw_frames = replay_dict.get("frames", [])
	for i in range(raw_frames.size()):
		var f = raw_frames[i]
		if f is Dictionary:
			_frames.append(f)
			var t := int(f.get("turn_number", 1))
			if not _turn_first_frame.has(t):
				_turn_first_frame[t] = _frames.size() - 1

	var p1_name := str(replay_dict.get("player1_name", "Player 1"))
	var p2_name := str(replay_dict.get("player2_name", "Player 2"))
	_title_label.text = "%s  vs  %s" % [p1_name, p2_name]
	var summary: Dictionary = replay_dict.get("summary", {})
	var mode_str := ProfileStateStore.format_game_type_label(
		str(summary.get("game_type", "MATCH")),
		int(summary.get("game_number", 0)))
	_meta_label.text = "%s  ·  %d Turns  ·  %d Snapshots  ·  Read-Only Replay" % [
		mode_str,
		int(replay_dict.get("total_turns", 0)),
		_frames.size(),
	]

	_turn_jump_option.clear()
	var sorted_turns := _turn_first_frame.keys()
	sorted_turns.sort()
	for t in sorted_turns:
		_turn_jump_option.add_item("Turn %d" % int(t), int(t))

	_updating_slider = true
	_timeline_slider.min_value = 0
	_timeline_slider.max_value = maxi(0, _frames.size() - 1)
	_timeline_slider.value = 0
	_updating_slider = false

	_update_perspective_label()
	if _frames.is_empty():
		_render_empty_state("Replay contains no board snapshots.")
	else:
		seek_frame(0)

func _render_empty_state(msg: String) -> void:
	_action_banner_label.text = msg
	_frame_counter_label.text = "0 / 0"
	_clear_box(_top_hand_hbox)
	_clear_box(_top_board_hbox)
	_clear_box(_bottom_board_hbox)
	_clear_box(_bottom_hand_hbox)

func seek_frame(index: int) -> void:
	if _frames.is_empty():
		return
	_current_index = clampi(index, 0, _frames.size() - 1)
	_updating_slider = true
	_timeline_slider.value = _current_index
	_updating_slider = false
	_render_current_frame()

func step_forward() -> void:
	if _current_index < _frames.size() - 1:
		seek_frame(_current_index + 1)

func step_backward() -> void:
	if _current_index > 0:
		seek_frame(_current_index - 1)

func jump_to_turn(turn_number: int) -> bool:
	if not _turn_first_frame.has(turn_number):
		return false
	seek_frame(int(_turn_first_frame[turn_number]))
	return true

func toggle_play_pause() -> void:
	set_playing(not _playing)

func set_playing(active: bool) -> void:
	_playing = active and not _frames.is_empty()
	_playback_accum = 0.0
	if is_instance_valid(_play_pause_button):
		_play_pause_button.text = "PAUSE" if _playing else "PLAY"

func cycle_speed() -> void:
	_speed_index = (_speed_index + 1) % SPEED_OPTIONS.size()
	if is_instance_valid(_speed_button):
		_speed_button.text = "%.1fx" % get_playback_speed()

func set_perspective(mode: String) -> void:
	if mode != PERSPECTIVE_P1 and mode != PERSPECTIVE_P2 and mode != PERSPECTIVE_OPEN:
		return
	_perspective = mode
	_update_perspective_label()
	if not _frames.is_empty():
		_render_current_frame()

func cycle_perspective() -> void:
	if _perspective == PERSPECTIVE_P1:
		set_perspective(PERSPECTIVE_P2)
	elif _perspective == PERSPECTIVE_P2:
		set_perspective(PERSPECTIVE_OPEN)
	else:
		set_perspective(PERSPECTIVE_P1)

func _update_perspective_label() -> void:
	if not is_instance_valid(_perspective_button):
		return
	var p1 := str(_replay.get("player1_name", "Player 1")).left(10)
	var p2 := str(_replay.get("player2_name", "Player 2")).left(10)
	if _perspective == PERSPECTIVE_P1:
		_perspective_button.text = "FOG: %s" % p1.to_upper()
	elif _perspective == PERSPECTIVE_P2:
		_perspective_button.text = "FOG: %s" % p2.to_upper()
	else:
		_perspective_button.text = "FOG: OPEN HANDS"

func _on_slider_changed(val: float) -> void:
	if _updating_slider:
		return
	seek_frame(int(val))

func _on_turn_jump_selected(idx: int) -> void:
	if idx < 0 or idx >= _turn_jump_option.item_count:
		return
	var turn_id := _turn_jump_option.get_item_id(idx)
	jump_to_turn(turn_id)

func _render_current_frame() -> void:
	var frame: Dictionary = _frames[_current_index]
	var turn_num := int(frame.get("turn_number", 1))
	var phase_label := str(frame.get("phase_label", "Main")).to_upper()
	_phase_badge_label.text = "TURN %d · %s" % [turn_num, phase_label]
	_action_banner_label.text = str(frame.get("action_summary", "State Update"))
	_frame_counter_label.text = "%d / %d" % [_current_index + 1, _frames.size()]

	# Sync turn dropdown selection without triggering jump
	for i in range(_turn_jump_option.item_count):
		if _turn_jump_option.get_item_id(i) == turn_num:
			_turn_jump_option.select(i)
			break

	var state = frame.get("state", null)
	if state == null:
		return

	var p1 = _get_field(state, "player")
	var p2 = _get_field(state, "opponent")
	var bottom_player = p1 if _perspective != PERSPECTIVE_P2 else p2
	var top_player = p2 if _perspective != PERSPECTIVE_P2 else p1
	var reveal_top_hand := (_perspective == PERSPECTIVE_OPEN)
	var reveal_bottom_hand := true

	_top_hud_label.text = _format_player_hud(top_player, "Opponent")
	_bottom_hud_label.text = _format_player_hud(bottom_player, "Player")

	var stack_cards = _get_list(state, "stack")
	if stack_cards.is_empty():
		_stack_label.text = "Stack: Empty"
	else:
		var names: Array[String] = []
		for c in stack_cards:
			names.append(_card_name(c))
		_stack_label.text = "Stack (%d): %s" % [stack_cards.size(), ", ".join(names)]

	_render_hand_strip(_top_hand_hbox, _get_list(top_player, "hand"), reveal_top_hand)
	_render_board_strip(_top_board_hbox, _get_list(top_player, "play"))
	_render_board_strip(_bottom_board_hbox, _get_list(bottom_player, "play"))
	_render_hand_strip(_bottom_hand_hbox, _get_list(bottom_player, "hand"), reveal_bottom_hand)

func _render_hand_strip(box: HBoxContainer, cards: Array, reveal: bool) -> void:
	_clear_box(box)
	if cards.is_empty():
		var empty := Label.new()
		empty.text = "(Empty Hand)"
		empty.add_theme_font_override("font", BODY_FONT)
		empty.add_theme_font_size_override("font_size", 14)
		empty.add_theme_color_override("font_color", Color("#7C8488"))
		box.add_child(empty)
		return
	for c in cards:
		var tile := PanelContainer.new()
		tile.custom_minimum_size = Vector2(124, 82)
		tile.add_theme_stylebox_override("panel", CARD_SLOT_STYLE)
		box.add_child(tile)
		var m := MarginContainer.new()
		m.add_theme_constant_override("margin_left", 8)
		m.add_theme_constant_override("margin_top", 6)
		m.add_theme_constant_override("margin_right", 8)
		m.add_theme_constant_override("margin_bottom", 6)
		tile.add_child(m)
		var v := VBoxContainer.new()
		v.add_theme_constant_override("separation", 3)
		m.add_child(v)
		if not reveal:
			var hidden_lbl := Label.new()
			hidden_lbl.name = "HiddenCardBack"
			hidden_lbl.text = "HIDDEN CARD"
			hidden_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			hidden_lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
			hidden_lbl.size_flags_vertical = Control.SIZE_EXPAND_FILL
			hidden_lbl.add_theme_font_override("font", NAV_FONT)
			hidden_lbl.add_theme_font_size_override("font_size", 13)
			hidden_lbl.add_theme_color_override("font_color", Color("#8E969A"))
			v.add_child(hidden_lbl)
		else:
			var name_lbl := Label.new()
			name_lbl.text = _card_name(c)
			name_lbl.clip_text = true
			name_lbl.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
			name_lbl.add_theme_font_override("font", NAV_FONT)
			name_lbl.add_theme_font_size_override("font_size", 14)
			name_lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
			v.add_child(name_lbl)
			var meta := Label.new()
			meta.text = _card_compact_meta(c)
			meta.add_theme_font_override("font", BODY_FONT)
			meta.add_theme_font_size_override("font_size", 13)
			meta.add_theme_color_override("font_color", Color("#E2BE6A"))
			v.add_child(meta)

func _render_board_strip(box: HBoxContainer, cards: Array) -> void:
	_clear_box(box)
	if cards.is_empty():
		var empty := Label.new()
		empty.text = "(No Permanents on Board)"
		empty.add_theme_font_override("font", BODY_FONT)
		empty.add_theme_font_size_override("font_size", 14)
		empty.add_theme_color_override("font_color", Color("#7C8488"))
		box.add_child(empty)
		return
	for c in cards:
		var tile := PanelContainer.new()
		tile.custom_minimum_size = Vector2(188, 114)
		tile.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
		box.add_child(tile)
		var m := MarginContainer.new()
		m.add_theme_constant_override("margin_left", 10)
		m.add_theme_constant_override("margin_top", 8)
		m.add_theme_constant_override("margin_right", 10)
		m.add_theme_constant_override("margin_bottom", 8)
		tile.add_child(m)
		var v := VBoxContainer.new()
		v.add_theme_constant_override("separation", 4)
		m.add_child(v)
		var name_lbl := Label.new()
		name_lbl.text = _card_name(c)
		name_lbl.clip_text = true
		name_lbl.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		name_lbl.add_theme_font_override("font", NAV_FONT)
		name_lbl.add_theme_font_size_override("font_size", 15)
		name_lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
		v.add_child(name_lbl)
		var meta := Label.new()
		meta.text = _card_compact_meta(c)
		meta.add_theme_font_override("font", BODY_FONT)
		meta.add_theme_font_size_override("font_size", 14)
		meta.add_theme_color_override("font_color", Color("#7CC0E4"))
		v.add_child(meta)
		var flags := _card_status_flags(c)
		if not flags.is_empty():
			var fl := Label.new()
			fl.text = flags
			fl.add_theme_font_override("font", NAV_FONT)
			fl.add_theme_font_size_override("font_size", 12)
			fl.add_theme_color_override("font_color", Color("#E2BE6A"))
			v.add_child(fl)

static func _clear_box(box: Control) -> void:
	if not is_instance_valid(box):
		return
	for child in box.get_children():
		child.queue_free()

static func _get_field(obj, key: String):
	if obj == null:
		return null
	if obj is Dictionary:
		return obj.get(key, null)
	var getter := "get_" + key
	if obj.has_method(getter):
		return obj.call(getter)
	return null

static func _get_list(obj, key: String) -> Array:
	var val = _get_field(obj, key)
	if val is Array:
		return val
	return []

static func _format_player_hud(player, fallback_name: String) -> String:
	if player == null:
		return fallback_name
	var uname := str(_get_field(player, "username"))
	if uname.is_empty():
		uname = fallback_name
	var hp := int(_get_field(player, "health")) if _get_field(player, "health") != null else 0
	var energy := int(_get_field(player, "energy")) if _get_field(player, "energy") != null else 0
	var max_e := int(_get_field(player, "maxEnergy")) if _get_field(player, "maxEnergy") != null else 0
	var deck_sz := int(_get_field(player, "deckSize")) if _get_field(player, "deckSize") != null else 0
	var hand_sz := _get_list(player, "hand").size()
	var disc_sz := _get_list(player, "discardPile").size()
	return "%s   |   HP: %d   ·   Energy: %d/%d   ·   Hand: %d   ·   Deck: %d   ·   Discard: %d" % [
		uname, hp, energy, max_e, hand_sz, deck_sz, disc_sz
	]

static func _card_name(card) -> String:
	if card == null:
		return "Card"
	var n := str(_get_field(card, "name"))
	return n if not n.is_empty() else "Card"

static func _card_compact_meta(card) -> String:
	var cost := str(_get_field(card, "cost"))
	var combat = _get_field(card, "combat")
	if combat != null:
		var atk = _get_field(combat, "attack")
		var hp = _get_field(combat, "health")
		if atk != null and hp != null:
			return "Cost %s  ·  %d/%d" % [cost if not cost.is_empty() else "0", int(atk), int(hp)]
	return "Cost %s" % (cost if not cost.is_empty() else "0")

static func _card_status_flags(card) -> String:
	var parts: Array[String] = []
	var depleted_val = _get_field(card, "depleted")
	if depleted_val != null and bool(depleted_val):
		parts.append("DEPLETED")
	var combat = _get_field(card, "combat")
	if combat != null:
		var shield = _get_field(combat, "shield")
		if shield != null and int(shield) > 0:
			parts.append("SHIELD %d" % int(shield))
	return " · ".join(parts)
