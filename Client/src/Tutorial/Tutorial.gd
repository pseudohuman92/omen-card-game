extends Control

## Server-backed interactive tutorial overlay controller (OMEN-TUTORIAL-002).
## Runs the real GameBoard + ServerSocket + GameSocket against authoritative Java server legality.
## Implements DD-1..DD-6:
## - DD-1/DD-2: Server-driven 7-chapter checkpoints + Chapter Selector
## - DD-3: Adaptive responsive layout (380px docked left desktop / collapsible top banner mobile)
##         with unified TouchInput phrasing
## - DD-4: Local progress persistence in user://tutorial_progress.cfg (TutorialProgress)
## - DD-5: Dedicated TutorialControl / TutorialStateUpdate protobufs
## - DD-6: Server-only (zero offline rule simulation; clear connection prompt on failure)

const MAIN_THEME = preload("res://src/Themes/MainTheme.tres")
const TITLE_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")
const ARROW_OVERLAY = preload("res://src/Tutorial/TutorialArrowOverlay.gd")
const GAME_BOARD_SCENE = preload("res://src/GameBoard/GameBoard.tscn")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TutorialProgressScript = preload("res://src/Tutorial/TutorialProgress.gd")

const PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_elevated.tres")
const INSET_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const PRIMARY_BUTTON_NORMAL = preload("res://assets/ui/kit/styles/ui_btn_primary_normal.tres")
const PRIMARY_BUTTON_HOVER = preload("res://assets/ui/kit/styles/ui_btn_primary_hover.tres")
const PRIMARY_BUTTON_PRESSED = preload("res://assets/ui/kit/styles/ui_btn_primary_pressed.tres")
const PRIMARY_BUTTON_DISABLED = preload("res://assets/ui/kit/styles/ui_btn_primary_disabled.tres")
const SECONDARY_BUTTON_NORMAL = preload("res://assets/ui/kit/styles/ui_btn_secondary_normal.tres")
const SECONDARY_BUTTON_HOVER = preload("res://assets/ui/kit/styles/ui_btn_secondary_hover.tres")
const SECONDARY_BUTTON_PRESSED = preload("res://assets/ui/kit/styles/ui_btn_secondary_pressed.tres")
const SECONDARY_BUTTON_DISABLED = preload("res://assets/ui/kit/styles/ui_btn_secondary_disabled.tres")
const BUTTON_FOCUS = preload("res://assets/ui/kit/styles/ui_btn_focus_ring.tres")

const PAPER := Color("#EDEBE5")
const MUTED := Color("#A9AAA5")
const BRASS := Color("#C8A24B")
const CORAL := Color("#E06C65")
const GREEN := Color("#84C497")

const DESKTOP_BREAKPOINT := 1280.0
const DESKTOP_COACH_WIDTH := 380.0

## When true (headless UI test harness only), skips live server socket connection
## so tests can inject synthetic TutorialStateUpdate protobufs deterministically.
var test_offline_harness := false
var progress_config_path := TutorialProgressScript.DEFAULT_PATH

signal tutorial_control_requested(action: int, target_scenario_id: String)

var _progress
var _game_board: Node
var _tutorial_layer: CanvasLayer
var _arrow_overlay: Control
var _coach_panel: PanelContainer
var _coach_scroll: ScrollContainer
var _coach_content: VBoxContainer
var _collapse_button: Button
var _chapter_label: Label
var _chapter_title_label: Label
var _step_label: Label
var _progress_bar: ProgressBar
var _prompt_title_label: Label
var _prompt_body_label: Label
var _hint_frame: PanelContainer
var _hint_label: Label
var _feedback_label: Label
var _nudge_label: Label
var _continue_button: Button
var _next_chapter_button: Button
var _restart_button: Button
var _chapters_button: Button
var _skip_button: Button

var _chapter_overlay: Control
var _chapter_dimmer: ColorRect
var _chapter_panel: PanelContainer
var _chapter_list_box: VBoxContainer
var _offline_overlay: Control
var _offline_dimmer: ColorRect
var _offline_panel: PanelContainer
var _offline_reason_label: Label
var _completion_overlay: Control
var _completion_dimmer: ColorRect
var _completion_panel: PanelContainer

var _bound_game_socket: Node = null
var _bound_profile_socket: Node = null
var _current_update = null
var _mobile_collapsed := false
var _highlighted_control: Control = null
var _highlighted_prev_modulate := Color.WHITE
var _control_log: Array = []


func _ready() -> void:
	theme = O.get_active_theme()
	_progress = TutorialProgressScript.new(progress_config_path)
	if GS.tutorial_scenario_id.is_empty():
		GS.tutorial_scenario_id = _progress.get_last_scenario_id()
	GS.queue_type = GS.Types.GameType.TUTORIAL
	_build_interface()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	get_viewport().size_changed.connect(_layout_responsive_coach)
	call_deferred("_layout_responsive_coach")


func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	_clear_highlight()
	_unbind_sockets()

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var active_theme := O.get_active_theme()
	for ctrl in [_coach_panel, _chapter_overlay, _offline_overlay, _completion_overlay]:
		if is_instance_valid(ctrl):
			ctrl.theme = active_theme


func _process(_delta: float) -> void:
	_bind_active_sockets()
	if is_instance_valid(_game_board) and is_instance_valid(_coach_panel):
		var options: Control = _game_board.find_child("OptionsOverlay", true, false) as Control
		var options_open: bool = is_instance_valid(options) and options.visible
		var popup: Control = _game_board.find_child("Popup", true, false) as Control
		var modal_open: bool = options_open or (is_instance_valid(popup) and popup.visible)
		var overlay_open: bool = (is_instance_valid(_chapter_overlay) and _chapter_overlay.visible) \
			or (is_instance_valid(_offline_overlay) and _offline_overlay.visible) \
			or (is_instance_valid(_completion_overlay) and _completion_overlay.visible)
		_coach_panel.visible = not modal_open and not overlay_open
		_arrow_overlay.visible = _coach_panel.visible and not (_is_narrow_viewport() and _mobile_collapsed)
	_refresh_target_and_arrow()


func _build_interface() -> void:
	_game_board = GAME_BOARD_SCENE.instantiate()
	_game_board.name = "GameBoard"
	if test_offline_harness:
		_game_board.set("tutorial_mode", true)
	else:
		_game_board.set("tutorial_mode", false)
	add_child(_game_board)

	_tutorial_layer = CanvasLayer.new()
	_tutorial_layer.name = "TutorialOverlayLayer"
	_tutorial_layer.layer = 200
	add_child(_tutorial_layer)

	_arrow_overlay = ARROW_OVERLAY.new()
	_arrow_overlay.name = "TutorialArrowOverlay"
	_arrow_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_arrow_overlay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_tutorial_layer.add_child(_arrow_overlay)

	_coach_panel = _make_panel(PANEL_STYLE)
	_coach_panel.name = "TutorialCoachPanel"
	_coach_panel.position = Vector2(16, 16)
	_coach_panel.custom_minimum_size = Vector2(DESKTOP_COACH_WIDTH, 0)
	_coach_panel.size = Vector2(DESKTOP_COACH_WIDTH, 280)
	_tutorial_layer.add_child(_coach_panel)

	_coach_scroll = ScrollContainer.new()
	_coach_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	_coach_scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_AUTO
	_coach_panel.add_child(_coach_scroll)

	_coach_content = VBoxContainer.new()
	_coach_content.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_coach_content.add_theme_constant_override("separation", 6)
	_coach_scroll.add_child(_coach_content)
	_build_coach_panel(_coach_content)
	_coach_content.minimum_size_changed.connect(_layout_responsive_coach, CONNECT_DEFERRED)

	_build_chapter_selector()
	_build_offline_prompt()
	_build_completion_modal()


func _build_coach_panel(parent: VBoxContainer) -> void:
	var header_frame := _make_panel(INSET_STYLE)
	parent.add_child(header_frame)
	var header := HBoxContainer.new()
	header.add_theme_constant_override("separation", 6)
	header_frame.add_child(header)

	var brand := VBoxContainer.new()
	brand.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	brand.add_theme_constant_override("separation", 2)
	header.add_child(brand)

	_chapter_label = _make_label("TUTORIAL · CH 01 / 07", 18, NAV_FONT, BRASS)
	brand.add_child(_chapter_label)
	_chapter_title_label = _make_label("Connecting to tutorial server...", 20, TITLE_FONT, PAPER)
	_chapter_title_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	brand.add_child(_chapter_title_label)

	_collapse_button = _make_button("HIDE", false)
	_collapse_button.name = "CollapseCoachButton"
	_collapse_button.custom_minimum_size = Vector2(68, 34)
	_collapse_button.visible = false
	_collapse_button.pressed.connect(_toggle_mobile_collapsed)
	header.add_child(_collapse_button)

	_chapters_button = _make_button("CHAPTERS", false)
	_chapters_button.name = "ChaptersButton"
	_chapters_button.custom_minimum_size = Vector2(96, 34)
	_chapters_button.pressed.connect(_open_chapter_selector)
	header.add_child(_chapters_button)

	_progress_bar = ProgressBar.new()
	_progress_bar.custom_minimum_size = Vector2(0, 8)
	_progress_bar.show_percentage = false
	_progress_bar.min_value = 0
	_progress_bar.max_value = 1
	_progress_bar.value = 0
	parent.add_child(_progress_bar)

	_step_label = _make_label("STEP 1 / 1", 14, NAV_FONT, MUTED)
	parent.add_child(_step_label)

	_prompt_title_label = _make_label("Preparing lesson...", 20, TITLE_FONT, PAPER)
	_prompt_title_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	parent.add_child(_prompt_title_label)

	_prompt_body_label = _make_label("Connecting to the authoritative OMEN rules engine.", 15, BODY_FONT, PAPER)
	_prompt_body_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	parent.add_child(_prompt_body_label)

	_hint_frame = _make_panel(INSET_STYLE)
	parent.add_child(_hint_frame)
	_hint_label = _make_label("", 15, BODY_FONT, BRASS)
	_hint_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_hint_frame.add_child(_hint_label)

	_feedback_label = _make_label("", 14, BODY_FONT, GREEN)
	_feedback_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_feedback_label.visible = false
	parent.add_child(_feedback_label)

	_nudge_label = _make_label("", 14, BODY_FONT, CORAL)
	_nudge_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_nudge_label.visible = false
	parent.add_child(_nudge_label)

	var actions := HBoxContainer.new()
	actions.add_theme_constant_override("separation", 6)
	parent.add_child(actions)

	_continue_button = _make_button("CONTINUE", true)
	_continue_button.name = "TutorialContinueButton"
	_continue_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_continue_button.custom_minimum_size = Vector2(0, 42)
	_continue_button.visible = false
	_continue_button.pressed.connect(_on_continue_pressed)
	actions.add_child(_continue_button)

	_next_chapter_button = _make_button("NEXT CHAPTER", true)
	_next_chapter_button.name = "TutorialNextChapterButton"
	_next_chapter_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_next_chapter_button.custom_minimum_size = Vector2(0, 42)
	_next_chapter_button.visible = false
	_next_chapter_button.pressed.connect(_on_next_chapter_pressed)
	actions.add_child(_next_chapter_button)

	var footer := HBoxContainer.new()
	footer.add_theme_constant_override("separation", 6)
	parent.add_child(footer)

	_restart_button = _make_button("RESTART", false)
	_restart_button.name = "TutorialRestartButton"
	_restart_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_restart_button.custom_minimum_size = Vector2(0, 38)
	_restart_button.pressed.connect(_on_restart_pressed)
	footer.add_child(_restart_button)

	_skip_button = _make_button("MAIN MENU", false)
	_skip_button.name = "TutorialSkipButton"
	_skip_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_skip_button.custom_minimum_size = Vector2(0, 38)
	_skip_button.pressed.connect(_on_skip_pressed)
	footer.add_child(_skip_button)


func _build_chapter_selector() -> void:
	_chapter_overlay = Control.new()
	_chapter_overlay.name = "ChapterSelectorOverlay"
	_chapter_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_chapter_overlay.visible = false
	_tutorial_layer.add_child(_chapter_overlay)

	_chapter_dimmer = ColorRect.new()
	_chapter_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_chapter_dimmer.color = Color(0.05, 0.06, 0.08, 0.72)
	_chapter_overlay.add_child(_chapter_dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_chapter_overlay.add_child(center)

	_chapter_panel = _make_panel(PANEL_STYLE)
	_chapter_panel.custom_minimum_size = Vector2(540, 0)
	center.add_child(_chapter_panel)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 8)
	_chapter_panel.add_child(vbox)

	var header := HBoxContainer.new()
	vbox.add_child(header)
	var title := _make_label("SELECT TUTORIAL CHAPTER", 24, TITLE_FONT, BRASS)
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	header.add_child(title)
	var close_btn := _make_button("CLOSE", false)
	close_btn.custom_minimum_size = Vector2(90, 44)
	close_btn.pressed.connect(func(): _chapter_overlay.hide())
	header.add_child(close_btn)

	_chapter_list_box = VBoxContainer.new()
	_chapter_list_box.add_theme_constant_override("separation", 6)
	vbox.add_child(_chapter_list_box)
	_rebuild_chapter_buttons()


func _rebuild_chapter_buttons() -> void:
	if not is_instance_valid(_chapter_list_box):
		return
	for child in _chapter_list_box.get_children():
		child.queue_free()
	for chapter in TutorialProgressScript.CHAPTERS:
		var scenario_id: String = chapter["id"]
		var done: bool = _progress != null and _progress.is_chapter_completed(scenario_id)
		var mark := "[DONE] " if done else ""
		var label := "%sChapter %d: %s" % [mark, int(chapter["index"]), str(chapter["title"])]
		var is_current: bool = _current_update != null and _current_update.get_scenarioId() == scenario_id
		var btn := _make_button(label, is_current)
		btn.alignment = HORIZONTAL_ALIGNMENT_LEFT
		btn.custom_minimum_size = Vector2(0, 44)
		btn.pressed.connect(_on_jump_chapter_pressed.bind(scenario_id))
		_chapter_list_box.add_child(btn)


func _build_offline_prompt() -> void:
	_offline_overlay = Control.new()
	_offline_overlay.name = "TutorialOfflineOverlay"
	_offline_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_offline_overlay.visible = false
	_tutorial_layer.add_child(_offline_overlay)

	_offline_dimmer = ColorRect.new()
	_offline_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_offline_dimmer.color = Color(0.05, 0.06, 0.08, 0.80)
	_offline_overlay.add_child(_offline_dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_offline_overlay.add_child(center)

	_offline_panel = _make_panel(PANEL_STYLE)
	_offline_panel.custom_minimum_size = Vector2(480, 0)
	center.add_child(_offline_panel)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 10)
	_offline_panel.add_child(vbox)

	vbox.add_child(_make_label("TUTORIAL SERVER UNAVAILABLE", 24, TITLE_FONT, CORAL))
	_offline_reason_label = _make_label(
		"The OMEN interactive tutorial runs against the authoritative rules server so you always learn accurate rules. Check your connection and try again.",
		16, BODY_FONT, PAPER)
	_offline_reason_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	vbox.add_child(_offline_reason_label)

	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	vbox.add_child(row)

	var retry_btn := _make_button("RETRY CONNECTION", true)
	retry_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	retry_btn.custom_minimum_size = Vector2(0, 44)
	retry_btn.pressed.connect(_retry_connection)
	row.add_child(retry_btn)

	var menu_btn := _make_button("MAIN MENU", false)
	menu_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	menu_btn.custom_minimum_size = Vector2(0, 44)
	menu_btn.pressed.connect(_return_to_menu)
	row.add_child(menu_btn)


# ── Socket Binding & Server Synchronization ──────────────────────────────────

func _bind_active_sockets() -> void:
	if test_offline_harness:
		return
	if is_instance_valid(GS.socket) and GS.socket != _bound_profile_socket:
		_bound_profile_socket = GS.socket
		if _bound_profile_socket.has_signal("connection_failed") \
				and not _bound_profile_socket.connection_failed.is_connected(_on_connection_failed):
			_bound_profile_socket.connection_failed.connect(_on_connection_failed)
	if is_instance_valid(GS.gameSocket) and GS.gameSocket != _bound_game_socket:
		_bound_game_socket = GS.gameSocket
		if _bound_game_socket.has_signal("tutorial_state_updated") \
				and not _bound_game_socket.tutorial_state_updated.is_connected(apply_tutorial_update):
			_bound_game_socket.tutorial_state_updated.connect(apply_tutorial_update)
		if _bound_game_socket.has_signal("connection_failed") \
				and not _bound_game_socket.connection_failed.is_connected(_on_connection_failed):
			_bound_game_socket.connection_failed.connect(_on_connection_failed)


func _unbind_sockets() -> void:
	if is_instance_valid(_bound_profile_socket) and _bound_profile_socket.has_signal("connection_failed"):
		if _bound_profile_socket.connection_failed.is_connected(_on_connection_failed):
			_bound_profile_socket.connection_failed.disconnect(_on_connection_failed)
	if is_instance_valid(_bound_game_socket):
		if _bound_game_socket.has_signal("tutorial_state_updated") \
				and _bound_game_socket.tutorial_state_updated.is_connected(apply_tutorial_update):
			_bound_game_socket.tutorial_state_updated.disconnect(apply_tutorial_update)
		if _bound_game_socket.has_signal("connection_failed") \
				and _bound_game_socket.connection_failed.is_connected(_on_connection_failed):
			_bound_game_socket.connection_failed.disconnect(_on_connection_failed)
	_bound_profile_socket = null
	_bound_game_socket = null


func apply_tutorial_update(update) -> void:
	if update == null:
		return
	_current_update = update
	if is_instance_valid(_offline_overlay):
		_offline_overlay.hide()
	var scenario_id: String = str(update.get_scenarioId())
	if _progress != null and not scenario_id.is_empty():
		GS.tutorial_scenario_id = scenario_id
		_progress.set_last_scenario_id(scenario_id)
		if update.get_chapterComplete():
			_progress.mark_chapter_completed(scenario_id)
		if update.get_tutorialComplete():
			_progress.mark_tutorial_completed()

	var ch_idx := maxi(1, int(update.get_chapterIndex()))
	var ch_total := maxi(1, int(update.get_chapterTotal()))
	var step_idx := maxi(1, int(update.get_stepIndex()))
	var step_total := maxi(1, int(update.get_stepTotal()))
	_chapter_label.text = "CHAPTER %02d / %02d" % [ch_idx, ch_total]
	_chapter_title_label.text = str(update.get_chapterTitle())
	_step_label.text = "STEP %d / %d" % [step_idx, step_total]
	_progress_bar.max_value = float(step_total)
	_progress_bar.value = float(step_total if update.get_chapterComplete() else step_idx)

	_prompt_title_label.text = str(update.get_promptTitle())
	_prompt_body_label.text = _format_input_copy(str(update.get_promptBody()))

	var hint_text := _format_input_copy(str(update.get_hintText()))
	_hint_label.text = hint_text
	_hint_frame.visible = not hint_text.is_empty()

	var feedback := str(update.get_feedbackText())
	_feedback_label.text = feedback
	_feedback_label.visible = not feedback.is_empty()

	var nudge := _format_input_copy(str(update.get_nudgeText()))
	_nudge_label.text = nudge
	_nudge_label.visible = not nudge.is_empty()

	_continue_button.visible = bool(update.get_awaitingAck()) and not bool(update.get_chapterComplete())
	_next_chapter_button.visible = bool(update.get_chapterComplete()) and not bool(update.get_tutorialComplete())
	_restart_button.visible = bool(update.get_canRestart())
	_skip_button.text = "FINISH" if bool(update.get_tutorialComplete()) else "MAIN MENU"

	_rebuild_chapter_buttons()
	call_deferred("_layout_responsive_coach")
	_refresh_target_and_arrow()
	if bool(update.get_tutorialComplete()):
		_open_completion_modal()


func _build_completion_modal() -> void:
	_completion_overlay = Control.new()
	_completion_overlay.name = "TutorialCompletionOverlay"
	_completion_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_completion_overlay.visible = false
	_tutorial_layer.add_child(_completion_overlay)

	_completion_dimmer = ColorRect.new()
	_completion_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_completion_dimmer.color = Color(0.015, 0.018, 0.022, 0.80)
	_completion_dimmer.mouse_filter = Control.MOUSE_FILTER_STOP
	_completion_overlay.add_child(_completion_dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_completion_overlay.add_child(center)

	_completion_panel = _make_panel(preload("res://assets/ui/kit/styles/ui_panel_modal.tres"))
	_completion_panel.name = "TutorialCompletionPanel"
	_completion_panel.custom_minimum_size = Vector2(540, 340)
	center.add_child(_completion_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 28)
	margin.add_theme_constant_override("margin_top", 24)
	margin.add_theme_constant_override("margin_right", 28)
	margin.add_theme_constant_override("margin_bottom", 24)
	_completion_panel.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 14)
	margin.add_child(vbox)

	var title := _make_label("TUTORIAL COMPLETE", 30, TITLE_FONT, BRASS)
	title.name = "TutorialCompletionTitle"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vbox.add_child(title)

	var subtitle := _make_label("You have mastered OMEN's core rules. Choose your next step:", 16, BODY_FONT, PAPER)
	subtitle.name = "TutorialCompletionSubtitle"
	subtitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	subtitle.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	vbox.add_child(subtitle)

	var play_ai_btn := _make_button("PLAY VS AI", true)
	play_ai_btn.name = "OnboardingPlayAiButton"
	play_ai_btn.custom_minimum_size = Vector2(0, 50)
	play_ai_btn.pressed.connect(_on_onboarding_play_ai)
	vbox.add_child(play_ai_btn)

	var deck_btn := _make_button("OPEN DECK BUILDER", false)
	deck_btn.name = "OnboardingDeckBuilderButton"
	deck_btn.custom_minimum_size = Vector2(0, 48)
	deck_btn.pressed.connect(_on_onboarding_deck_builder)
	vbox.add_child(deck_btn)

	var ranked_btn := _make_button("TRY RANKED", false)
	ranked_btn.name = "OnboardingTryRankedButton"
	ranked_btn.custom_minimum_size = Vector2(0, 48)
	ranked_btn.pressed.connect(_on_onboarding_try_ranked)
	vbox.add_child(ranked_btn)

	var menu_btn := _make_button("RETURN TO MENU", false)
	menu_btn.name = "OnboardingMenuButton"
	menu_btn.custom_minimum_size = Vector2(0, 44)
	menu_btn.pressed.connect(_return_to_menu)
	vbox.add_child(menu_btn)


func _open_completion_modal() -> void:
	if is_instance_valid(_completion_overlay) and not _completion_overlay.visible:
		_completion_overlay.show()
		MotionTokens.animate_modal_open(self, _completion_dimmer, _completion_panel, 0.20)


func _on_onboarding_play_ai() -> void:
	SFX.play(&"ui_confirm")
	GS.set_meta("post_tutorial_action", "play_ai")
	_return_to_menu()


func _on_onboarding_deck_builder() -> void:
	SFX.play(&"ui_confirm")
	GS.close_connections()
	get_tree().change_scene_to_file("res://src/DeckBuilder/DeckBuilder.tscn")


func _on_onboarding_try_ranked() -> void:
	SFX.play(&"ui_confirm")
	GS.set_meta("post_tutorial_action", "try_ranked")
	_return_to_menu()


func _send_control(action: int, target_scenario_id: String = "") -> void:
	_control_log.append({"action": action, "target_scenario_id": target_scenario_id})
	tutorial_control_requested.emit(action, target_scenario_id)
	if is_instance_valid(GS.gameSocket) and GS.gameSocket.has_method("send_tutorial_control"):
		GS.gameSocket.send_tutorial_control(action, target_scenario_id)


func _on_continue_pressed() -> void:
	SFX.play(&"ui_confirm")
	_send_control(GS.ClientGameMessages.TutorialControlAction.TUTORIAL_ACK_STEP)


func _on_next_chapter_pressed() -> void:
	SFX.play(&"ui_confirm")
	_send_control(GS.ClientGameMessages.TutorialControlAction.TUTORIAL_NEXT_CHAPTER)


func _on_restart_pressed() -> void:
	SFX.play(&"ui_confirm")
	_send_control(GS.ClientGameMessages.TutorialControlAction.TUTORIAL_RESTART_CHAPTER)


func _on_jump_chapter_pressed(scenario_id: String) -> void:
	SFX.play(&"ui_confirm")
	if is_instance_valid(_chapter_overlay):
		_chapter_overlay.hide()
	_send_control(GS.ClientGameMessages.TutorialControlAction.TUTORIAL_JUMP_CHAPTER, scenario_id)


func _on_skip_pressed() -> void:
	SFX.play(&"ui_confirm")
	_send_control(GS.ClientGameMessages.TutorialControlAction.TUTORIAL_SKIP)
	_return_to_menu()


func _open_chapter_selector() -> void:
	SFX.play(&"ui_confirm")
	_rebuild_chapter_buttons()
	if is_instance_valid(_chapter_overlay):
		_chapter_overlay.show()
		MotionTokens.animate_modal_open(self, _chapter_dimmer, _chapter_panel, 0.16)


func _on_connection_failed(reason: String) -> void:
	if is_instance_valid(_offline_reason_label):
		_offline_reason_label.text = "Could not connect to the OMEN tutorial server (%s).\n\nThe tutorial requires an authoritative server connection so rules and card text are always accurate." % reason
	if is_instance_valid(_offline_overlay):
		_offline_overlay.show()
		MotionTokens.animate_modal_open(self, _offline_dimmer, _offline_panel, 0.16)


func _retry_connection() -> void:
	SFX.play(&"ui_confirm")
	GS.queue_type = GS.Types.GameType.TUTORIAL
	get_tree().change_scene_to_file("res://src/Tutorial/Tutorial.tscn")


func _return_to_menu() -> void:
	GS.close_connections()
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")


# ── Adaptive Responsive Layout (DD-3) ────────────────────────────────────────

func _is_narrow_viewport() -> bool:
	var logical_w := get_viewport_rect().size.x
	var win := get_window()
	var physical_w := float(win.size.x) if win != null and win.size.x > 0 else logical_w
	return minf(logical_w, physical_w) < DESKTOP_BREAKPOINT


func _toggle_mobile_collapsed() -> void:
	_mobile_collapsed = not _mobile_collapsed
	_layout_responsive_coach()


func _layout_responsive_coach() -> void:
	if not is_instance_valid(_coach_panel) or not is_instance_valid(_coach_content):
		return
	var viewport_size := get_viewport_rect().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var narrow := _is_narrow_viewport()
	_collapse_button.visible = narrow
	if narrow:
		_collapse_button.text = "SHOW" if _mobile_collapsed else "HIDE"
		_set_coach_body_visible(not _mobile_collapsed)
		var left_margin := 12.0 + float(safe["left"])
		var right_margin := 12.0 + float(safe["right"])
		var top_margin := 8.0 + float(safe["top"])
		var width := maxf(300.0, viewport_size.x - left_margin - right_margin)
		_coach_panel.position = Vector2(left_margin, top_margin)
		_coach_panel.custom_minimum_size = Vector2(width, 0)
		var max_h := 96.0 if _mobile_collapsed else minf(viewport_size.y * 0.44, 340.0)
		var padding: float = PANEL_STYLE.get_minimum_size().y
		var desired := _coach_content.get_combined_minimum_size().y + padding
		_coach_panel.size = Vector2(width, minf(maxf(72.0, desired), max_h))
	else:
		_mobile_collapsed = false
		_set_coach_body_visible(true)
		var left_x := 16.0 + float(safe["left"])
		var top_y := 16.0 + float(safe["top"])
		_coach_panel.position = Vector2(left_x, top_y)
		_coach_panel.custom_minimum_size = Vector2(DESKTOP_COACH_WIDTH, 0)
		var bottom: float = viewport_size.y - 16.0 - float(safe["bottom"])
		if is_instance_valid(_game_board):
			var phase_bar := _game_board.find_child("GamePhaseIndicator", true, false) as Control
			if is_instance_valid(phase_bar) and phase_bar.get_global_rect().position.y > top_y + 120.0:
				bottom = minf(bottom, phase_bar.get_global_rect().position.y - 16.0)
		var available := maxf(180.0, bottom - top_y)
		var padding: float = PANEL_STYLE.get_minimum_size().y
		var desired := maxf(240.0, _coach_content.get_combined_minimum_size().y + padding)
		_coach_panel.size = Vector2(DESKTOP_COACH_WIDTH, minf(desired, available))


func _set_coach_body_visible(expanded: bool) -> void:
	_progress_bar.visible = expanded
	_step_label.visible = expanded
	_prompt_title_label.visible = expanded
	_prompt_body_label.visible = expanded
	_hint_frame.visible = expanded and not _hint_label.text.is_empty()
	_feedback_label.visible = expanded and not _feedback_label.text.is_empty()
	_nudge_label.visible = expanded and not _nudge_label.text.is_empty()
	if _current_update != null:
		_continue_button.visible = expanded and bool(_current_update.get_awaitingAck()) and not bool(_current_update.get_chapterComplete())
		_next_chapter_button.visible = expanded and bool(_current_update.get_chapterComplete()) and not bool(_current_update.get_tutorialComplete())
	_restart_button.visible = expanded
	_skip_button.visible = expanded


func _format_input_copy(raw: String) -> String:
	if raw.is_empty():
		return raw
	if TouchInput.is_touch_active_recently() or _is_narrow_viewport():
		return raw.replace("Click ", "Tap ").replace("click ", "tap ").replace("Drag ", "Tap or drag ")
	return raw


# ── Live Board Target Resolution & Arrow Overlay ─────────────────────────────

func resolve_target_control(target_token: String) -> Control:
	if target_token.is_empty() or not is_instance_valid(_game_board):
		return null
	if target_token.begins_with("card:") or target_token.begins_with("unit:"):
		var card_uuid := target_token.trim_prefix("card:").trim_prefix("unit:")
		return _find_card_control_by_uuid(_game_board, card_uuid)
	match target_token:
		"zone:opponent_info":
			return _game_board.find_child("OpponentDisplayFront", true, false) as Control
		"zone:player_info":
			return _game_board.find_child("PlayerDisplayFront", true, false) as Control
		"zone:phase_bar":
			return _game_board.find_child("GamePhaseIndicator", true, false) as Control
		"zone:play_area":
			return _game_board.find_child("PlayArea", true, false) as Control
		"zone:player_zone":
			return _game_board.find_child("PlayerUnitArea", true, false) as Control
		"zone:opponent_zone":
			return _game_board.find_child("OpponentUnitArea", true, false) as Control
		"zone:player_hand":
			return _game_board.find_child("PlayerHand", true, false) as Control
		"stack_item":
			return _game_board.find_child("Stack", true, false) as Control
		"button:keep":
			return _find_action_button(["Keep"])
		"button:pass":
			return _find_action_button(["Pass", "Resolve", "End"])
		"button:declare_attackers":
			return _find_action_button(["Attack", "Confirm", "Pass"])
		"button:declare_blockers":
			return _find_action_button(["Block", "Confirm", "Pass"])
	return null


func _find_card_control_by_uuid(root: Node, card_uuid: String) -> Control:
	for child in root.get_children():
		if child is Control and child.has_method("get_card_id") and str(child.call("get_card_id")) == card_uuid:
			return child
		if child is Control and "card" in child and child.card != null and child.card.has_method("get_id") \
				and str(child.card.get_id()) == card_uuid:
			return child
		var found := _find_card_control_by_uuid(child, card_uuid)
		if found != null:
			return found
	return null


func _find_action_button(keywords: Array) -> Control:
	var buttons_box := _game_board.find_child("Buttons", true, false)
	if buttons_box == null:
		return null
	for child in buttons_box.get_children():
		if child is Button and child.visible:
			for kw in keywords:
				if child.text.to_lower().contains(str(kw).to_lower()):
					return child
	for child in buttons_box.get_children():
		if child is Button and child.visible:
			return child
	return null


func _refresh_target_and_arrow() -> void:
	if not is_instance_valid(_arrow_overlay) or not is_instance_valid(_coach_panel):
		return
	var target_token := ""
	if _current_update != null:
		target_token = str(_current_update.get_primaryTarget())
	var target := resolve_target_control(target_token)
	if target != _highlighted_control:
		_clear_highlight()
		if is_instance_valid(target) and target.is_visible_in_tree():
			_highlighted_control = target
			_highlighted_prev_modulate = target.self_modulate
			target.self_modulate = Color(1.18, 1.12, 0.94, 1.0)
	if not is_instance_valid(target) or not target.is_visible_in_tree() or not _coach_panel.visible:
		_arrow_overlay.call("set_arrows", Vector2.ZERO, Vector2.ZERO, false, [])
		return
	var coach_rect := _coach_panel.get_global_rect()
	var target_rect := target.get_global_rect()
	var start := Vector2(coach_rect.end.x, coach_rect.position.y + minf(90.0, coach_rect.size.y * 0.5))
	if _is_narrow_viewport():
		start = Vector2(coach_rect.get_center().x, coach_rect.end.y)
	var finish := target_rect.get_center()
	_arrow_overlay.call("set_arrows", start, finish, true, [])


func _clear_highlight() -> void:
	if is_instance_valid(_highlighted_control):
		_highlighted_control.self_modulate = _highlighted_prev_modulate
	_highlighted_control = null


# ── UI Kit Builders (OMEN-CLIENT-UI-001 Dark Low Fantasy) ────────────────────

func _make_panel(style: StyleBox) -> PanelContainer:
	var panel := PanelContainer.new()
	panel.add_theme_stylebox_override("panel", style)
	return panel


func _make_label(text_value: String, font_size: int, font_res: Font, color: Color) -> Label:
	var label := Label.new()
	label.text = text_value
	label.add_theme_font_override("font", font_res)
	label.add_theme_font_size_override("font_size", font_size)
	label.add_theme_color_override("font_color", color)
	return label


func _make_button(text_value: String, primary: bool) -> Button:
	var btn := Button.new()
	btn.text = text_value
	btn.add_theme_font_override("font", NAV_FONT)
	btn.add_theme_font_size_override("font_size", 16)
	btn.add_theme_color_override("font_color", PAPER)
	btn.add_theme_color_override("font_hover_color", PAPER)
	btn.add_theme_color_override("font_pressed_color", PAPER)
	btn.add_theme_stylebox_override("normal", PRIMARY_BUTTON_NORMAL if primary else SECONDARY_BUTTON_NORMAL)
	btn.add_theme_stylebox_override("hover", PRIMARY_BUTTON_HOVER if primary else SECONDARY_BUTTON_HOVER)
	btn.add_theme_stylebox_override("pressed", PRIMARY_BUTTON_PRESSED if primary else SECONDARY_BUTTON_PRESSED)
	btn.add_theme_stylebox_override("disabled", PRIMARY_BUTTON_DISABLED if primary else SECONDARY_BUTTON_DISABLED)
	btn.add_theme_stylebox_override("focus", BUTTON_FOCUS)
	return btn
