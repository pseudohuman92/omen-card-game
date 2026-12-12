extends Control
## Dark Low Fantasy modal overlay for Private Match Lobbies, Challenge Codes,
## and Read-Only Live Spectator Mode (OMEN-SOCIAL-001).

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const PrivateDraftScene = preload("res://src/MainMenu/PrivateDraftScene.gd")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
const MODAL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const DIVIDER_STYLE = preload("res://assets/ui/kit/styles/ui_divider_ornate_h.tres")

signal panel_closed()
signal launch_game_board_requested(payload: Dictionary)
signal launch_private_draft_requested(payload: Dictionary)

var _dimmer: ColorRect
var _modal_panel: PanelContainer
var _tab_create_btn: Button
var _tab_join_btn: Button
var _tab_spectate_btn: Button
var _create_section: VBoxContainer
var _join_section: VBoxContainer
var _spectate_section: VBoxContainer

# Create tab controls
var _fmt_constructed_btn: Button
var _fmt_draft_btn: Button
var _series_bo1_btn: Button
var _series_bo3_btn: Button
var _allow_spectators_check: CheckButton
var _create_deck_box: VBoxContainer
var _create_deck_option: OptionButton
var _create_deck_summary: Label
var _create_action_btn: Button
var _create_form_box: VBoxContainer
var _waiting_room_box: PanelContainer
var _waiting_code_label: Label
var _waiting_meta_label: Label
var _copy_code_btn: Button
var _cancel_room_btn: Button

# Join tab controls
var _join_code_input: LineEdit
var _join_deck_option: OptionButton
var _join_deck_summary: Label
var _join_action_btn: Button

# Spectate tab controls
var _spectate_code_input: LineEdit
var _watch_action_btn: Button

# Shared banner & file dialog
var _status_banner: PanelContainer
var _status_label: Label
var _deck_file_dialog: FileDialog
var _deck_browse_target := "create"

var _active_tab := "create"
var _selected_format := "constructed"
var _selected_bo3 := false
var _allow_spectators := true
var _waiting_room_code := ""
var _available_decks: Array[Dictionary] = []
var _selected_create_deck: Dictionary = {}
var _selected_join_deck: Dictionary = {}

var _profile_socket = null
var _socket_authenticated := false
var _pending_socket_action: Callable
var _suppress_scene_change := false

func _ready() -> void:
	name = "PrivateLobbyOverlay"
	layout_mode = 1
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	visible = false
	_build_ui()
	_reload_available_decks()
	_refresh_tab_visibility()
	_refresh_create_controls()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	_dispose_socket()

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var active_theme := O.get_active_theme()
	if is_instance_valid(_modal_panel) and active_theme.has_stylebox("panel", "ModalPanel"):
		_modal_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ModalPanel"))

func _process(delta: float) -> void:
	if is_instance_valid(_profile_socket) and _profile_socket.has_method("_process"):
		_profile_socket._process(delta)

func _unhandled_key_input(event: InputEvent) -> void:
	if not visible:
		return
	if event is InputEventKey and event.pressed and not event.echo and event.keycode == KEY_ESCAPE:
		close_panel()
		get_viewport().set_input_as_handled()

func set_suppress_scene_change(suppress: bool) -> void:
	_suppress_scene_change = suppress

func set_profile_socket_override(socket_obj, already_authenticated: bool = true) -> void:
	_dispose_socket()
	_profile_socket = socket_obj
	_socket_authenticated = already_authenticated
	_connect_socket_signals(_profile_socket)

func open_panel(initial_tab: String = "create") -> void:
	_reload_available_decks()
	select_tab(initial_tab)
	clear_status_banner()
	O.apply_current_theme(self)
	visible = true
	MotionTokens.animate_modal_open(self, _dimmer, _modal_panel, 0.18)

func close_panel() -> void:
	if not _waiting_room_code.is_empty() and is_instance_valid(_profile_socket) and _socket_authenticated:
		_profile_socket.cancel_private_lobby(_waiting_room_code)
	_waiting_room_code = ""
	_refresh_create_controls()
	visible = false
	panel_closed.emit()

func select_tab(tab_name: String) -> void:
	if tab_name in ["create", "join", "spectate"]:
		_active_tab = tab_name
	else:
		_active_tab = "create"
	_refresh_tab_visibility()

func set_create_format(fmt: String) -> void:
	_selected_format = "draft" if fmt == "draft" else "constructed"
	_refresh_create_controls()

func set_create_bo3(enabled: bool) -> void:
	_selected_bo3 = enabled
	_refresh_create_controls()

func set_allow_spectators(enabled: bool) -> void:
	_allow_spectators = enabled
	if is_instance_valid(_allow_spectators_check):
		_allow_spectators_check.set_pressed_no_signal(enabled)

func show_status_banner(message: String, is_error: bool = false) -> void:
	if not is_instance_valid(_status_banner) or not is_instance_valid(_status_label):
		return
	if message.strip_edges().is_empty():
		_status_banner.visible = false
		return
	var style := StyleBoxFlat.new()
	style.bg_color = Color("#1B1012") if is_error else Color("#0F171D")
	style.border_color = Color("#D65A5A") if is_error else Color("#52B8D8")
	style.set_border_width_all(1)
	style.set_corner_radius_all(5)
	style.content_margin_left = 14
	style.content_margin_right = 14
	style.content_margin_top = 10
	style.content_margin_bottom = 10
	_status_banner.add_theme_stylebox_override("panel", style)
	_status_label.text = message
	_status_label.add_theme_color_override("font_color", Color("#F5B7B7") if is_error else Color("#CFE9F4"))
	_status_banner.visible = true

func clear_status_banner() -> void:
	if is_instance_valid(_status_banner):
		_status_banner.visible = false

func apply_lobby_state_dict(lobby: Dictionary) -> void:
	var status := str(lobby.get("status", ""))
	var code := str(lobby.get("room_code", ""))
	var err := str(lobby.get("error_message", ""))
	match status:
		"waiting":
			_waiting_room_code = code
			_selected_format = str(lobby.get("format", _selected_format))
			_selected_bo3 = bool(lobby.get("best_of_three", _selected_bo3))
			_allow_spectators = bool(lobby.get("allow_spectators", _allow_spectators))
			select_tab("create")
			_refresh_create_controls()
			show_status_banner("Room %s is open. Share the code with your opponent." % code, false)
		"started":
			_waiting_room_code = ""
			_refresh_create_controls()
			show_status_banner("Opponent joined room %s! Launching match..." % code, false)
		"cancelled":
			_waiting_room_code = ""
			_refresh_create_controls()
			show_status_banner("Private room %s was cancelled." % code, false)
		"expired":
			_waiting_room_code = ""
			_refresh_create_controls()
			show_status_banner(err if not err.is_empty() else "This private lobby has expired.", true)
		"rejected":
			show_status_banner(err if not err.is_empty() else "Private lobby request was rejected.", true)

func get_waiting_room_code() -> String:
	return _waiting_room_code

func get_active_tab() -> String:
	return _active_tab

func _build_ui() -> void:
	_dimmer = ColorRect.new()
	_dimmer.name = "Dimmer"
	_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_dimmer.color = Color(0.02, 0.025, 0.03, 0.84)
	_dimmer.gui_input.connect(_on_dimmer_input)
	add_child(_dimmer)

	var center := CenterContainer.new()
	center.name = "CenterContainer"
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(center)

	_modal_panel = PanelContainer.new()
	_modal_panel.name = "PrivateLobbyPanel"
	_modal_panel.custom_minimum_size = Vector2(720, 560)
	_modal_panel.add_theme_stylebox_override("panel", MODAL_STYLE)
	center.add_child(_modal_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 28)
	margin.add_theme_constant_override("margin_right", 28)
	margin.add_theme_constant_override("margin_top", 22)
	margin.add_theme_constant_override("margin_bottom", 22)
	_modal_panel.add_child(margin)

	var root_vbox := VBoxContainer.new()
	root_vbox.name = "RootVBox"
	root_vbox.add_theme_constant_override("separation", 14)
	margin.add_child(root_vbox)

	# Header
	var header := HBoxContainer.new()
	header.add_theme_constant_override("separation", 12)
	root_vbox.add_child(header)

	var title_vbox := VBoxContainer.new()
	title_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_vbox.add_theme_constant_override("separation", 2)
	header.add_child(title_vbox)

	var title := Label.new()
	title.name = "ModalTitle"
	title.text = "PRIVATE MATCH & SPECTATE"
	title.add_theme_font_override("font", NAV_FONT)
	title.add_theme_font_size_override("font_size", 30)
	title.add_theme_color_override("font_color", Color("#F0E6D2"))
	title_vbox.add_child(title)

	var subtitle := Label.new()
	subtitle.text = "Challenge friends by room code (unranked) or spectate live matches read-only"
	subtitle.add_theme_font_size_override("font_size", 15)
	subtitle.add_theme_color_override("font_color", Color("#A4ABB0"))
	title_vbox.add_child(subtitle)

	var close_btn := Button.new()
	close_btn.name = "ClosePrivateLobbyButton"
	close_btn.text = "CLOSE"
	close_btn.custom_minimum_size = Vector2(96, 44)
	close_btn.theme_type_variation = &"GhostButton"
	close_btn.add_theme_font_override("font", NAV_FONT)
	close_btn.add_theme_font_size_override("font_size", 17)
	close_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	close_btn.pressed.connect(func():
		SFX.play(&"ui_cancel")
		close_panel()
	)
	header.add_child(close_btn)

	var divider := HSeparator.new()
	divider.custom_minimum_size = Vector2(0, 8)
	divider.add_theme_stylebox_override("separator", DIVIDER_STYLE)
	root_vbox.add_child(divider)

	# Tabs row
	var tabs := HBoxContainer.new()
	tabs.name = "LobbyTabs"
	tabs.add_theme_constant_override("separation", 10)
	root_vbox.add_child(tabs)

	_tab_create_btn = _make_tab_button("TabCreateButton", "CREATE ROOM", "create")
	_tab_join_btn = _make_tab_button("TabJoinButton", "JOIN BY CODE", "join")
	_tab_spectate_btn = _make_tab_button("TabSpectateButton", "SPECTATE LIVE", "spectate")
	tabs.add_child(_tab_create_btn)
	tabs.add_child(_tab_join_btn)
	tabs.add_child(_tab_spectate_btn)

	# Content sections
	_create_section = _build_create_section()
	_join_section = _build_join_section()
	_spectate_section = _build_spectate_section()
	root_vbox.add_child(_create_section)
	root_vbox.add_child(_join_section)
	root_vbox.add_child(_spectate_section)

	# Shared status/error banner
	_status_banner = PanelContainer.new()
	_status_banner.name = "StatusBanner"
	_status_banner.visible = false
	root_vbox.add_child(_status_banner)

	_status_label = Label.new()
	_status_label.name = "StatusBannerLabel"
	_status_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_status_label.add_theme_font_size_override("font_size", 16)
	_status_banner.add_child(_status_label)

	# Deck browser file dialog
	_deck_file_dialog = FileDialog.new()
	_deck_file_dialog.name = "PrivateLobbyDeckDialog"
	_deck_file_dialog.title = "Choose Deck"
	_deck_file_dialog.file_mode = FileDialog.FILE_MODE_OPEN_FILE
	_deck_file_dialog.access = FileDialog.ACCESS_RESOURCES if OS.has_feature("web") else FileDialog.ACCESS_USERDATA
	_deck_file_dialog.size = Vector2i(620, 520)
	_deck_file_dialog.add_filter("*.deck", "OMEN decks")
	_deck_file_dialog.file_selected.connect(_on_deck_file_selected)
	add_child(_deck_file_dialog)

func _make_tab_button(node_name: String, label: String, tab_key: String) -> Button:
	var btn := Button.new()
	btn.name = node_name
	btn.text = label
	btn.custom_minimum_size = Vector2(0, 46)
	btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	btn.add_theme_font_override("font", NAV_FONT)
	btn.add_theme_font_size_override("font_size", 18)
	btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		select_tab(tab_key)
	)
	return btn

func _build_create_section() -> VBoxContainer:
	var sec := VBoxContainer.new()
	sec.name = "CreateSection"
	sec.size_flags_vertical = Control.SIZE_EXPAND_FILL
	sec.add_theme_constant_override("separation", 12)

	_create_form_box = VBoxContainer.new()
	_create_form_box.name = "CreateFormBox"
	_create_form_box.add_theme_constant_override("separation", 12)
	sec.add_child(_create_form_box)

	# Format selector
	var fmt_label := _make_section_label("MATCH FORMAT")
	_create_form_box.add_child(fmt_label)

	var fmt_row := HBoxContainer.new()
	fmt_row.add_theme_constant_override("separation", 10)
	_create_form_box.add_child(fmt_row)

	_fmt_constructed_btn = Button.new()
	_fmt_constructed_btn.name = "FormatConstructedButton"
	_fmt_constructed_btn.text = "CONSTRUCTED"
	_fmt_constructed_btn.custom_minimum_size = Vector2(0, 46)
	_fmt_constructed_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_fmt_constructed_btn.add_theme_font_override("font", NAV_FONT)
	_fmt_constructed_btn.add_theme_font_size_override("font_size", 18)
	_fmt_constructed_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_create_format("constructed")
	)
	fmt_row.add_child(_fmt_constructed_btn)

	_fmt_draft_btn = Button.new()
	_fmt_draft_btn.name = "FormatDraftButton"
	_fmt_draft_btn.text = "DRAFT (2-PLAYER POD)"
	_fmt_draft_btn.custom_minimum_size = Vector2(0, 46)
	_fmt_draft_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_fmt_draft_btn.add_theme_font_override("font", NAV_FONT)
	_fmt_draft_btn.add_theme_font_size_override("font_size", 18)
	_fmt_draft_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_create_format("draft")
	)
	fmt_row.add_child(_fmt_draft_btn)

	# Series selector
	var series_label := _make_section_label("SERIES LENGTH")
	_create_form_box.add_child(series_label)

	var series_row := HBoxContainer.new()
	series_row.add_theme_constant_override("separation", 10)
	_create_form_box.add_child(series_row)

	_series_bo1_btn = Button.new()
	_series_bo1_btn.name = "SeriesBo1Button"
	_series_bo1_btn.text = "BEST OF 1"
	_series_bo1_btn.custom_minimum_size = Vector2(0, 44)
	_series_bo1_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_series_bo1_btn.add_theme_font_override("font", NAV_FONT)
	_series_bo1_btn.add_theme_font_size_override("font_size", 17)
	_series_bo1_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_create_bo3(false)
	)
	series_row.add_child(_series_bo1_btn)

	_series_bo3_btn = Button.new()
	_series_bo3_btn.name = "SeriesBo3Button"
	_series_bo3_btn.text = "BEST OF 3 · SIDEBOARD"
	_series_bo3_btn.custom_minimum_size = Vector2(0, 44)
	_series_bo3_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_series_bo3_btn.add_theme_font_override("font", NAV_FONT)
	_series_bo3_btn.add_theme_font_size_override("font_size", 17)
	_series_bo3_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_create_bo3(true)
	)
	series_row.add_child(_series_bo3_btn)

	# Allow Spectators toggle
	_allow_spectators_check = CheckButton.new()
	_allow_spectators_check.name = "AllowSpectatorsCheck"
	_allow_spectators_check.text = "Allow Live Spectators (Read-Only · Hands Hidden)"
	_allow_spectators_check.button_pressed = _allow_spectators
	_allow_spectators_check.custom_minimum_size = Vector2(0, 44)
	_allow_spectators_check.add_theme_font_size_override("font_size", 17)
	_allow_spectators_check.toggled.connect(func(pressed: bool):
		_allow_spectators = pressed
	)
	_create_form_box.add_child(_allow_spectators_check)

	# Deck selector for Constructed
	_create_deck_box = VBoxContainer.new()
	_create_deck_box.name = "CreateDeckSection"
	_create_deck_box.add_theme_constant_override("separation", 6)
	_create_form_box.add_child(_create_deck_box)

	_create_deck_box.add_child(_make_section_label("HOST DECK (CONSTRUCTED)"))
	var deck_row := HBoxContainer.new()
	deck_row.add_theme_constant_override("separation", 8)
	_create_deck_box.add_child(deck_row)

	_create_deck_option = OptionButton.new()
	_create_deck_option.name = "CreateDeckOption"
	_create_deck_option.custom_minimum_size = Vector2(0, 44)
	_create_deck_option.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_create_deck_option.item_selected.connect(_on_create_deck_selected)
	deck_row.add_child(_create_deck_option)

	var browse_btn := Button.new()
	browse_btn.name = "CreateBrowseDeckButton"
	browse_btn.text = "BROWSE..."
	browse_btn.custom_minimum_size = Vector2(124, 44)
	browse_btn.add_theme_font_override("font", NAV_FONT)
	browse_btn.add_theme_font_size_override("font_size", 16)
	browse_btn.pressed.connect(func(): _open_deck_browser("create"))
	deck_row.add_child(browse_btn)

	_create_deck_summary = Label.new()
	_create_deck_summary.name = "CreateDeckSummaryLabel"
	_create_deck_summary.add_theme_font_size_override("font_size", 14)
	_create_deck_summary.add_theme_color_override("font_color", Color("#9EA7AD"))
	_create_deck_box.add_child(_create_deck_summary)

	_create_action_btn = Button.new()
	_create_action_btn.name = "CreateRoomButton"
	_create_action_btn.text = "CREATE PRIVATE ROOM"
	_create_action_btn.custom_minimum_size = Vector2(0, 52)
	_create_action_btn.theme_type_variation = &"PrimaryButton"
	_create_action_btn.add_theme_font_override("font", NAV_FONT)
	_create_action_btn.add_theme_font_size_override("font_size", 21)
	_create_action_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	_create_action_btn.pressed.connect(_on_create_room_pressed)
	_create_form_box.add_child(_create_action_btn)

	# Waiting room panel (replaces form while waiting)
	_waiting_room_box = PanelContainer.new()
	_waiting_room_box.name = "WaitingRoomBox"
	_waiting_room_box.visible = false
	var wait_style := StyleBoxFlat.new()
	wait_style.bg_color = Color("#111519")
	wait_style.border_color = Color("#C8A24B")
	wait_style.set_border_width_all(2)
	wait_style.set_corner_radius_all(6)
	wait_style.content_margin_left = 24
	wait_style.content_margin_right = 24
	wait_style.content_margin_top = 22
	wait_style.content_margin_bottom = 22
	_waiting_room_box.add_theme_stylebox_override("panel", wait_style)
	sec.add_child(_waiting_room_box)

	var wait_vbox := VBoxContainer.new()
	wait_vbox.alignment = BoxContainer.ALIGNMENT_CENTER
	wait_vbox.add_theme_constant_override("separation", 12)
	_waiting_room_box.add_child(wait_vbox)

	var wait_caption := Label.new()
	wait_caption.text = "WAITING FOR OPPONENT  ·  SHARE THIS ROOM CODE"
	wait_caption.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	wait_caption.add_theme_font_override("font", NAV_FONT)
	wait_caption.add_theme_font_size_override("font_size", 17)
	wait_caption.add_theme_color_override("font_color", Color("#C8A24B"))
	wait_vbox.add_child(wait_caption)

	_waiting_code_label = Label.new()
	_waiting_code_label.name = "WaitingRoomCodeLabel"
	_waiting_code_label.text = "--- ---"
	_waiting_code_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_waiting_code_label.add_theme_font_override("font", NAV_FONT)
	_waiting_code_label.add_theme_font_size_override("font_size", 46)
	_waiting_code_label.add_theme_color_override("font_color", Color("#F5E2B3"))
	wait_vbox.add_child(_waiting_code_label)

	_waiting_meta_label = Label.new()
	_waiting_meta_label.name = "WaitingRoomMetaLabel"
	_waiting_meta_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_waiting_meta_label.add_theme_font_size_override("font_size", 16)
	_waiting_meta_label.add_theme_color_override("font_color", Color("#B4BCC2"))
	wait_vbox.add_child(_waiting_meta_label)

	var wait_btns := HBoxContainer.new()
	wait_btns.add_theme_constant_override("separation", 12)
	wait_vbox.add_child(wait_btns)

	_copy_code_btn = Button.new()
	_copy_code_btn.name = "CopyRoomCodeButton"
	_copy_code_btn.text = "COPY CODE"
	_copy_code_btn.custom_minimum_size = Vector2(0, 48)
	_copy_code_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_copy_code_btn.theme_type_variation = &"PrimaryButton"
	_copy_code_btn.add_theme_font_override("font", NAV_FONT)
	_copy_code_btn.add_theme_font_size_override("font_size", 19)
	_copy_code_btn.pressed.connect(_on_copy_room_code_pressed)
	wait_btns.add_child(_copy_code_btn)

	_cancel_room_btn = Button.new()
	_cancel_room_btn.name = "CancelRoomButton"
	_cancel_room_btn.text = "CANCEL ROOM"
	_cancel_room_btn.custom_minimum_size = Vector2(0, 48)
	_cancel_room_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_cancel_room_btn.theme_type_variation = &"GhostButton"
	_cancel_room_btn.add_theme_font_override("font", NAV_FONT)
	_cancel_room_btn.add_theme_font_size_override("font_size", 19)
	_cancel_room_btn.pressed.connect(_on_cancel_room_pressed)
	wait_btns.add_child(_cancel_room_btn)

	return sec

func _build_join_section() -> VBoxContainer:
	var sec := VBoxContainer.new()
	sec.name = "JoinSection"
	sec.size_flags_vertical = Control.SIZE_EXPAND_FILL
	sec.add_theme_constant_override("separation", 12)

	sec.add_child(_make_section_label("ENTER ROOM CODE"))

	_join_code_input = LineEdit.new()
	_join_code_input.name = "JoinRoomCodeInput"
	_join_code_input.placeholder_text = "6-CHARACTER CODE (E.G. K7M4PX)"
	_join_code_input.max_length = 10
	_join_code_input.custom_minimum_size = Vector2(0, 50)
	_join_code_input.add_theme_font_override("font", NAV_FONT)
	_join_code_input.add_theme_font_size_override("font_size", 24)
	_join_code_input.text_changed.connect(func(new_text: String):
		var up := new_text.to_upper()
		if up != new_text:
			var caret := _join_code_input.caret_column
			_join_code_input.text = up
			_join_code_input.caret_column = caret
	)
	sec.add_child(_join_code_input)

	sec.add_child(_make_section_label("GUEST DECK (REQUIRED FOR CONSTRUCTED · IGNORED FOR DRAFT)"))
	var deck_row := HBoxContainer.new()
	deck_row.add_theme_constant_override("separation", 8)
	sec.add_child(deck_row)

	_join_deck_option = OptionButton.new()
	_join_deck_option.name = "JoinDeckOption"
	_join_deck_option.custom_minimum_size = Vector2(0, 44)
	_join_deck_option.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_join_deck_option.item_selected.connect(_on_join_deck_selected)
	deck_row.add_child(_join_deck_option)

	var browse_btn := Button.new()
	browse_btn.name = "JoinBrowseDeckButton"
	browse_btn.text = "BROWSE..."
	browse_btn.custom_minimum_size = Vector2(124, 44)
	browse_btn.add_theme_font_override("font", NAV_FONT)
	browse_btn.add_theme_font_size_override("font_size", 16)
	browse_btn.pressed.connect(func(): _open_deck_browser("join"))
	deck_row.add_child(browse_btn)

	_join_deck_summary = Label.new()
	_join_deck_summary.name = "JoinDeckSummaryLabel"
	_join_deck_summary.add_theme_font_size_override("font_size", 14)
	_join_deck_summary.add_theme_color_override("font_color", Color("#9EA7AD"))
	sec.add_child(_join_deck_summary)

	_join_action_btn = Button.new()
	_join_action_btn.name = "JoinRoomButton"
	_join_action_btn.text = "JOIN PRIVATE MATCH"
	_join_action_btn.custom_minimum_size = Vector2(0, 52)
	_join_action_btn.theme_type_variation = &"PrimaryButton"
	_join_action_btn.add_theme_font_override("font", NAV_FONT)
	_join_action_btn.add_theme_font_size_override("font_size", 21)
	_join_action_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	_join_action_btn.pressed.connect(_on_join_room_pressed)
	sec.add_child(_join_action_btn)

	return sec

func _build_spectate_section() -> VBoxContainer:
	var sec := VBoxContainer.new()
	sec.name = "SpectateSection"
	sec.size_flags_vertical = Control.SIZE_EXPAND_FILL
	sec.add_theme_constant_override("separation", 14)

	sec.add_child(_make_section_label("ROOM CODE OR LIVE MATCH ID"))

	_spectate_code_input = LineEdit.new()
	_spectate_code_input.name = "SpectateCodeInput"
	_spectate_code_input.placeholder_text = "ENTER 6-CHAR ROOM CODE OR MATCH UUID"
	_spectate_code_input.max_length = 64
	_spectate_code_input.custom_minimum_size = Vector2(0, 50)
	_spectate_code_input.add_theme_font_override("font", NAV_FONT)
	_spectate_code_input.add_theme_font_size_override("font_size", 22)
	sec.add_child(_spectate_code_input)

	var privacy_panel := PanelContainer.new()
	privacy_panel.name = "SpectatorPrivacyNotice"
	privacy_panel.add_theme_stylebox_override("panel", INSET_STYLE)
	sec.add_child(privacy_panel)

	var privacy_margin := MarginContainer.new()
	privacy_margin.add_theme_constant_override("margin_left", 16)
	privacy_margin.add_theme_constant_override("margin_right", 16)
	privacy_margin.add_theme_constant_override("margin_top", 12)
	privacy_margin.add_theme_constant_override("margin_bottom", 12)
	privacy_panel.add_child(privacy_margin)

	var privacy_label := Label.new()
	privacy_label.text = "READ-ONLY LIVE VIEW — Both players' unrevealed hands, deck orders, and private sideboards remain strictly hidden. You can inspect public cards and the Action Log without affecting the match."
	privacy_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	privacy_label.add_theme_font_size_override("font_size", 15)
	privacy_label.add_theme_color_override("font_color", Color("#A9C4D0"))
	privacy_margin.add_child(privacy_label)

	_watch_action_btn = Button.new()
	_watch_action_btn.name = "WatchMatchButton"
	_watch_action_btn.text = "WATCH LIVE MATCH"
	_watch_action_btn.custom_minimum_size = Vector2(0, 52)
	_watch_action_btn.theme_type_variation = &"PrimaryButton"
	_watch_action_btn.add_theme_font_override("font", NAV_FONT)
	_watch_action_btn.add_theme_font_size_override("font_size", 21)
	_watch_action_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	_watch_action_btn.pressed.connect(_on_watch_match_pressed)
	sec.add_child(_watch_action_btn)

	return sec

func _make_section_label(text: String) -> Label:
	var lbl := Label.new()
	lbl.text = text
	lbl.add_theme_font_override("font", NAV_FONT)
	lbl.add_theme_font_size_override("font_size", 16)
	lbl.add_theme_color_override("font_color", Color("#D2B46E"))
	return lbl

func _refresh_tab_visibility() -> void:
	if is_instance_valid(_create_section):
		_create_section.visible = _active_tab == "create"
	if is_instance_valid(_join_section):
		_join_section.visible = _active_tab == "join"
	if is_instance_valid(_spectate_section):
		_spectate_section.visible = _active_tab == "spectate"
	if is_instance_valid(_tab_create_btn):
		_tab_create_btn.theme_type_variation = &"PrimaryButton" if _active_tab == "create" else &"GhostButton"
	if is_instance_valid(_tab_join_btn):
		_tab_join_btn.theme_type_variation = &"PrimaryButton" if _active_tab == "join" else &"GhostButton"
	if is_instance_valid(_tab_spectate_btn):
		_tab_spectate_btn.theme_type_variation = &"PrimaryButton" if _active_tab == "spectate" else &"GhostButton"

func _refresh_create_controls() -> void:
	var waiting := not _waiting_room_code.is_empty()
	if is_instance_valid(_create_form_box):
		_create_form_box.visible = not waiting
	if is_instance_valid(_waiting_room_box):
		_waiting_room_box.visible = waiting
	if is_instance_valid(_fmt_constructed_btn):
		_fmt_constructed_btn.theme_type_variation = &"PrimaryButton" if _selected_format == "constructed" else &"GhostButton"
	if is_instance_valid(_fmt_draft_btn):
		_fmt_draft_btn.theme_type_variation = &"PrimaryButton" if _selected_format == "draft" else &"GhostButton"
	if is_instance_valid(_series_bo1_btn):
		_series_bo1_btn.theme_type_variation = &"GhostButton" if _selected_bo3 else &"PrimaryButton"
	if is_instance_valid(_series_bo3_btn):
		_series_bo3_btn.theme_type_variation = &"PrimaryButton" if _selected_bo3 else &"GhostButton"
	if is_instance_valid(_create_deck_box):
		_create_deck_box.visible = _selected_format == "constructed"
	if is_instance_valid(_allow_spectators_check):
		_allow_spectators_check.set_pressed_no_signal(_allow_spectators)
	if waiting:
		if is_instance_valid(_waiting_code_label):
			_waiting_code_label.text = SocialStateStore.format_room_code_display(_waiting_room_code)
		if is_instance_valid(_waiting_meta_label):
			var fmt_txt := "DRAFT (2P POD)" if _selected_format == "draft" else "CONSTRUCTED"
			var bo_txt := "BEST OF 3" if _selected_bo3 else "BEST OF 1"
			var spec_txt := "SPECTATORS ALLOWED" if _allow_spectators else "SPECTATORS OFF"
			_waiting_meta_label.text = "%s  ·  %s  ·  %s" % [fmt_txt, bo_txt, spec_txt]

func _reload_available_decks() -> void:
	_available_decks.clear()
	for base_dir in ["user://", "res://decks/"]:
		var dir := DirAccess.open(base_dir)
		if dir == null:
			continue
		for file_name in dir.get_files():
			if file_name.get_extension().to_lower() != "deck":
				continue
			var full_path: String = base_dir + file_name
			var parsed: Dictionary = DeckSideboardFile.read_deck_file(full_path)
			if parsed.has("error"):
				continue
			var lines: Array = parsed.get("lines", [])
			var sb_lines: Array = parsed.get("sideboard_lines", [])
			_available_decks.append({
				"label": file_name.get_basename() + (" (Saved)" if base_dir == "user://" else " (Sample)"),
				"path": full_path,
				"lines": lines,
				"sideboard_lines": sb_lines,
			})
	if _available_decks.is_empty():
		_available_decks.append({
			"label": "Starter Tactical Deck (Default)",
			"path": "",
			"lines": GS.ai_vs_ai_demo_decklist.duplicate(),
			"sideboard_lines": [],
		})
	_populate_deck_option(_create_deck_option, _selected_create_deck)
	_populate_deck_option(_join_deck_option, _selected_join_deck)
	_update_deck_summaries()

func _populate_deck_option(opt: OptionButton, current_choice: Dictionary) -> void:
	if not is_instance_valid(opt):
		return
	opt.clear()
	var selected_idx := 0
	var current_path := str(current_choice.get("path", ""))
	for i in range(_available_decks.size()):
		var deck: Dictionary = _available_decks[i]
		opt.add_item(str(deck["label"]), i)
		if not current_path.is_empty() and str(deck["path"]) == current_path:
			selected_idx = i
	opt.select(selected_idx)
	if opt == _create_deck_option and _selected_create_deck.is_empty():
		_selected_create_deck = _available_decks[selected_idx]
	elif opt == _join_deck_option and _selected_join_deck.is_empty():
		_selected_join_deck = _available_decks[selected_idx]

func _on_create_deck_selected(index: int) -> void:
	if index >= 0 and index < _available_decks.size():
		_selected_create_deck = _available_decks[index]
		_update_deck_summaries()

func _on_join_deck_selected(index: int) -> void:
	if index >= 0 and index < _available_decks.size():
		_selected_join_deck = _available_decks[index]
		_update_deck_summaries()

func _count_deck_cards(lines: Array) -> int:
	var total := 0
	for entry in lines:
		var parts := str(entry).split(";", false, 1)
		if parts.size() == 2 and parts[0].is_valid_int():
			total += int(parts[0])
	return total

func _update_deck_summaries() -> void:
	if is_instance_valid(_create_deck_summary):
		var m := _count_deck_cards(_selected_create_deck.get("lines", []))
		var s := _count_deck_cards(_selected_create_deck.get("sideboard_lines", []))
		_create_deck_summary.text = "%s  ·  %d Main  ·  %d Sideboard" % [
			str(_selected_create_deck.get("label", "No deck")), m, s]
	if is_instance_valid(_join_deck_summary):
		var m := _count_deck_cards(_selected_join_deck.get("lines", []))
		var s := _count_deck_cards(_selected_join_deck.get("sideboard_lines", []))
		_join_deck_summary.text = "%s  ·  %d Main  ·  %d Sideboard" % [
			str(_selected_join_deck.get("label", "No deck")), m, s]

func _open_deck_browser(target: String) -> void:
	_deck_browse_target = target
	if not is_instance_valid(_deck_file_dialog):
		return
	if OS.has_feature("web"):
		_deck_file_dialog.access = FileDialog.ACCESS_RESOURCES
		_deck_file_dialog.current_dir = "res://decks"
	else:
		_deck_file_dialog.access = FileDialog.ACCESS_USERDATA
		_deck_file_dialog.current_dir = "user://"
	_deck_file_dialog.popup_centered()

func _on_deck_file_selected(path: String) -> void:
	var parsed: Dictionary = DeckSideboardFile.read_deck_file(path)
	if parsed.has("error"):
		show_status_banner(str(parsed["error"]), true)
		return
	var entry := {
		"label": path.get_file().get_basename() + " (Selected)",
		"path": path,
		"lines": parsed.get("lines", []),
		"sideboard_lines": parsed.get("sideboard_lines", []),
	}
	_available_decks.insert(0, entry)
	if _deck_browse_target == "join":
		_selected_join_deck = entry
	else:
		_selected_create_deck = entry
	_populate_deck_option(_create_deck_option, _selected_create_deck)
	_populate_deck_option(_join_deck_option, _selected_join_deck)
	_update_deck_summaries()

func _on_copy_room_code_pressed() -> void:
	if _waiting_room_code.is_empty():
		return
	DisplayServer.clipboard_set(_waiting_room_code)
	SFX.play(&"ui_confirm")
	if is_instance_valid(_copy_code_btn):
		_copy_code_btn.text = "COPIED!"
		get_tree().create_timer(1.4).timeout.connect(func():
			if is_instance_valid(_copy_code_btn):
				_copy_code_btn.text = "COPY CODE"
		)

func _on_create_room_pressed() -> void:
	SFX.play(&"ui_confirm")
	var fmt_enum: int = GS.Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT if _selected_format == "draft" \
			else GS.Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED
	var deck_lines: Array = []
	var sb_lines: Array = []
	if _selected_format == "constructed":
		deck_lines = _selected_create_deck.get("lines", [])
		sb_lines = _selected_create_deck.get("sideboard_lines", [])
		if deck_lines.is_empty():
			show_status_banner("Choose a valid 45-card deck before creating a Constructed room.", true)
			return
		GS.game_decklist = deck_lines.duplicate()
		Bo3StateStore.set_game_sideboard(sb_lines)
		Bo3StateStore.set_registered_decks(deck_lines, sb_lines)
	show_status_banner("Creating private room...", false)
	_run_profile_action(func(sock):
		sock.create_private_lobby(fmt_enum, _selected_bo3, _allow_spectators, deck_lines, sb_lines)
	)

func _on_cancel_room_pressed() -> void:
	SFX.play(&"ui_cancel")
	var code := _waiting_room_code
	if code.is_empty():
		return
	_run_profile_action(func(sock):
		sock.cancel_private_lobby(code)
	)

func _on_join_room_pressed() -> void:
	SFX.play(&"ui_confirm")
	var raw_code := _join_code_input.text.strip_edges() if is_instance_valid(_join_code_input) else ""
	var normalized := SocialStateStore.normalize_room_code(raw_code)
	if normalized.is_empty():
		show_status_banner("Enter a valid 6-character room code (excluding O, 0, I, 1).", true)
		return
	var deck_lines: Array = _selected_join_deck.get("lines", [])
	var sb_lines: Array = _selected_join_deck.get("sideboard_lines", [])
	if not deck_lines.is_empty():
		GS.game_decklist = deck_lines.duplicate()
		Bo3StateStore.set_game_sideboard(sb_lines)
		Bo3StateStore.set_registered_decks(deck_lines, sb_lines)
	show_status_banner("Joining private room %s..." % normalized, false)
	_run_profile_action(func(sock):
		sock.join_private_lobby(normalized, deck_lines, sb_lines)
	)

func _on_watch_match_pressed() -> void:
	SFX.play(&"ui_confirm")
	var raw := _spectate_code_input.text.strip_edges() if is_instance_valid(_spectate_code_input) else ""
	if raw.is_empty():
		show_status_banner("Enter a live match room code or match ID.", true)
		return
	show_status_banner("Connecting as read-only spectator...", false)
	_run_profile_action(func(sock):
		sock.join_spectate(raw)
	)

func _run_profile_action(action: Callable) -> void:
	if is_instance_valid(_profile_socket) and _socket_authenticated:
		action.call(_profile_socket)
		return
	_pending_socket_action = action
	if not is_instance_valid(_profile_socket):
		_profile_socket = RankedProfileSocket.new()
		_socket_authenticated = false
		_connect_socket_signals(_profile_socket)
		_profile_socket.connect_to_server()

func _connect_socket_signals(sock) -> void:
	if not is_instance_valid(sock):
		return
	if not sock.got_login_response.is_connected(_on_socket_authenticated):
		sock.got_login_response.connect(_on_socket_authenticated)
	if not sock.private_lobby_updated.is_connected(_on_private_lobby_updated):
		sock.private_lobby_updated.connect(_on_private_lobby_updated)
	if not sock.join_spectate_received.is_connected(_on_join_spectate_received):
		sock.join_spectate_received.connect(_on_join_spectate_received)
	if not sock.private_game_started.is_connected(_on_private_game_started):
		sock.private_game_started.connect(_on_private_game_started)
	if not sock.private_draft_started.is_connected(_on_private_draft_started):
		sock.private_draft_started.connect(_on_private_draft_started)
	if not sock.connection_failed.is_connected(_on_socket_failed):
		sock.connection_failed.connect(_on_socket_failed)

func _on_socket_authenticated() -> void:
	_socket_authenticated = true
	if _pending_socket_action.is_valid():
		var action := _pending_socket_action
		_pending_socket_action = Callable()
		action.call(_profile_socket)

func _on_socket_failed(reason: String) -> void:
	_socket_authenticated = false
	_pending_socket_action = Callable()
	_dispose_socket()
	show_status_banner(reason if not reason.is_empty() else "Could not connect to server.", true)

func _on_private_lobby_updated(lobby_dict: Dictionary) -> void:
	apply_lobby_state_dict(lobby_dict)

func _on_join_spectate_received(spectate_dict: Dictionary) -> void:
	if not bool(spectate_dict.get("success", false)):
		show_status_banner(str(spectate_dict.get("error_message", "Could not spectate match.")), true)
		return
	var payload := {
		"game": spectate_dict.get("game"),
		"game_type": int(spectate_dict.get("game_type", GS.Types.GameType.BO1_CONSTRUCTED)),
		"ai_id": "",
		"series": spectate_dict.get("series"),
		"is_spectator": true,
		"room_code": str(spectate_dict.get("room_code", "")),
		"spectator_count": int(spectate_dict.get("spectator_count", 0)),
		"is_private": not str(spectate_dict.get("room_code", "")).is_empty(),
		"allow_spectators": true,
	}
	SocialStateStore.set_pending_direct_match(payload)
	launch_game_board_requested.emit(payload)
	if not _suppress_scene_change and is_inside_tree():
		_dispose_socket()
		get_tree().call_deferred("change_scene_to_file", "res://src/GameBoard/GameBoard.tscn")

func _on_private_game_started(new_game_proto) -> void:
	var payload := {
		"game": new_game_proto.get_game(),
		"game_type": int(new_game_proto.get_gameType()),
		"ai_id": str(new_game_proto.get_aiId()),
		"series": new_game_proto.get_series(),
		"is_spectator": bool(new_game_proto.get_is_spectator()),
		"room_code": str(new_game_proto.get_room_code()),
		"spectator_count": int(new_game_proto.get_spectator_count()),
		"is_private": true,
		"allow_spectators": bool(new_game_proto.get_allow_spectators()),
	}
	_waiting_room_code = ""
	SocialStateStore.set_pending_direct_match(payload)
	launch_game_board_requested.emit(payload)
	if not _suppress_scene_change and is_inside_tree():
		_dispose_socket()
		get_tree().call_deferred("change_scene_to_file", "res://src/GameBoard/GameBoard.tscn")

func _on_private_draft_started(new_draft_proto) -> void:
	var meta := {
		"room_code": str(new_draft_proto.get_room_code()),
		"is_private": true,
		"best_of_three": bool(new_draft_proto.get_best_of_three()),
		"allow_spectators": bool(new_draft_proto.get_allow_spectators()),
	}
	_waiting_room_code = ""
	SocialStateStore.set_pending_private_draft(new_draft_proto.get_draft(), meta)
	launch_private_draft_requested.emit({"draft": new_draft_proto.get_draft(), "meta": meta})
	if not _suppress_scene_change and is_inside_tree():
		_dispose_socket()
		call_deferred("_switch_to_private_draft_scene")

func _switch_to_private_draft_scene() -> void:
	if not is_inside_tree():
		return
	var tree := get_tree()
	var old_scene := tree.current_scene
	var draft_scene = load("res://src/Draft/Draft.tscn").instantiate()
	draft_scene.set_script(PrivateDraftScene)
	tree.root.add_child(draft_scene)
	tree.current_scene = draft_scene
	if is_instance_valid(old_scene):
		old_scene.queue_free()

func _dispose_socket() -> void:
	if is_instance_valid(_profile_socket):
		if _profile_socket.has_method("close"):
			_profile_socket.close()
		_profile_socket.queue_free()
	_profile_socket = null
	_socket_authenticated = false

func _on_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event) or (event is InputEventScreenTouch and not event.pressed and not TouchInput.is_touch_canceled(event)):
		SFX.play(&"ui_cancel")
		close_panel()
		accept_event()
