extends Control
## Between-game Best-of-3 Sideboarding Overlay (OMEN-BO3-001: BO3-2, BO3-3A, BO3-4A).
## Dark Low Fantasy modal displaying series score, BO3-2 starting-player indicator,
## 120s server-authoritative countdown timer, asymmetric Main <-> Sideboard swap lists,
## legality status, Reset to Registered, Ready / Lock In, and Forfeit Match.

const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const DeckAnalyticsPanel = preload("res://src/DeckBuilder/DeckAnalyticsPanel.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
const MODAL_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const MAIN_THEME = preload("res://src/Themes/MainTheme.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

const FACTION_ACCENTS := {
	"B": Color("#7CC0E4"),
	"G": Color("#84C497"),
	"P": Color("#C49CDC"),
	"R": Color("#E07870"),
	"Y": Color("#E2BE6A"),
	"C": Color("#636E77"),
}
const COLOR_SORT_ORDER := {"B": 0, "G": 1, "P": 2, "R": 3, "Y": 4, "C": 5}

signal sideboard_submitted(main_lines: Array, sideboard_lines: Array, ready: bool)
signal forfeit_series_requested()

var _state: Dictionary = {}
var _main_counts: Dictionary = {}
var _sb_counts: Dictionary = {}
var _reg_main_counts: Dictionary = {}
var _reg_sb_counts: Dictionary = {}
var _locked := false
var _received_msec := 0
var _initial_remaining_sec := 120
var _sort_mode: String = "cost"

var dimmer: ColorRect
var modal_panel: PanelContainer
var title_label: Label
var score_pill_label: Label
var starter_badge_panel: PanelContainer
var starter_badge_label: Label
var timer_label: Label
var analytics_panel: PanelContainer
var sort_buttons: Dictionary = {}
var main_header_label: Label
var main_status_label: Label
var main_list: VBoxContainer
var sb_header_label: Label
var sb_status_label: Label
var sb_list: VBoxContainer
var opponent_status_label: Label
var error_banner_label: Label
var reset_button: Button
var ready_button: Button
var forfeit_button: Button

func _ready() -> void:
	name = "SideboardOverlay"
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	theme = O.get_active_theme()
	visible = false
	_build_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	if get_viewport() != null and not get_viewport().size_changed.is_connected(_fit_modal_to_viewport):
		get_viewport().size_changed.connect(_fit_modal_to_viewport)
	_on_theme_changed()
	_fit_modal_to_viewport()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	if get_viewport() != null and get_viewport().size_changed.is_connected(_fit_modal_to_viewport):
		get_viewport().size_changed.disconnect(_fit_modal_to_viewport)

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var active_theme := O.get_active_theme()
	var pal := O.get_active_palette()
	if is_instance_valid(modal_panel) and active_theme.has_stylebox("panel", "ModalPanel"):
		modal_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ModalPanel"))
	if is_instance_valid(dimmer):
		var veil: Color = pal.get("veil_color", Color(0.016, 0.020, 0.026, 0.88))
		dimmer.color = Color(veil.r, veil.g, veil.b, maxf(0.84, veil.a))
	for col_name in ["MainDeckColumn", "SideboardColumn"]:
		var col := find_child(col_name, true, false) as PanelContainer
		if is_instance_valid(col) and active_theme.has_stylebox("panel", "InsetPanel"):
			col.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "InsetPanel"))

func _fit_modal_to_viewport() -> void:
	if not is_instance_valid(modal_panel) or get_viewport() == null:
		return
	var vp := get_viewport().get_visible_rect().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var max_w := maxf(540.0, vp.x - float(safe["left"]) - float(safe["right"]) - 48.0)
	var max_h := maxf(460.0, vp.y - float(safe["top"]) - float(safe["bottom"]) - 36.0)
	modal_panel.custom_minimum_size = Vector2(minf(1180.0, max_w), minf(760.0, max_h))

func _build_ui() -> void:
	dimmer = ColorRect.new()
	dimmer.name = "SideboardDimmer"
	dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dimmer.color = Color(0.016, 0.020, 0.026, 0.88)
	add_child(dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(center)

	modal_panel = PanelContainer.new()
	modal_panel.name = "SideboardModalPanel"
	modal_panel.custom_minimum_size = Vector2(1180, 760)
	modal_panel.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
	center.add_child(modal_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 28)
	margin.add_theme_constant_override("margin_top", 22)
	margin.add_theme_constant_override("margin_right", 28)
	margin.add_theme_constant_override("margin_bottom", 22)
	modal_panel.add_child(margin)

	var root_vbox := VBoxContainer.new()
	root_vbox.add_theme_constant_override("separation", 14)
	margin.add_child(root_vbox)

	# ── Header Row ──────────────────────────────────────────────────────────
	var header_row := HBoxContainer.new()
	header_row.add_theme_constant_override("separation", 14)
	root_vbox.add_child(header_row)

	var title_col := VBoxContainer.new()
	title_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_col.add_theme_constant_override("separation", 4)
	header_row.add_child(title_col)

	title_label = Label.new()
	title_label.name = "SideboardTitle"
	title_label.text = "SIDEBOARDING  ·  GAME 2"
	title_label.add_theme_font_override("font", NAV_FONT)
	title_label.add_theme_font_size_override("font_size", 30)
	title_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	title_col.add_child(title_label)

	var sub_row := HBoxContainer.new()
	sub_row.add_theme_constant_override("separation", 12)
	title_col.add_child(sub_row)

	var score_pill := _make_pill(Color("#12171B"), Color("#C8A24B"))
	score_pill_label = Label.new()
	score_pill_label.name = "SeriesScoreLabel"
	score_pill_label.text = "Bo3  ·  YOU 0 – 0 OPP"
	score_pill_label.add_theme_font_override("font", NAV_FONT)
	score_pill_label.add_theme_font_size_override("font_size", 17)
	score_pill_label.add_theme_color_override("font_color", Color("#E2BE6A"))
	score_pill.add_child(score_pill_label)
	sub_row.add_child(score_pill)

	starter_badge_panel = _make_pill(Color("#1C1A12"), Color("#C8A24B"))
	starter_badge_label = Label.new()
	starter_badge_label.name = "StarterBadgeLabel"
	starter_badge_label.text = "YOU PLAY FIRST IN GAME 2"
	starter_badge_label.add_theme_font_override("font", NAV_FONT)
	starter_badge_label.add_theme_font_size_override("font_size", 16)
	starter_badge_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	starter_badge_panel.add_child(starter_badge_label)
	sub_row.add_child(starter_badge_panel)

	var timer_box := _make_pill(Color("#0E1216"), Color("#72685B"))
	timer_box.custom_minimum_size = Vector2(148, 56)
	var timer_vbox := VBoxContainer.new()
	timer_vbox.alignment = BoxContainer.ALIGNMENT_CENTER
	timer_box.add_child(timer_vbox)
	var timer_caption := Label.new()
	timer_caption.text = "TIME REMAINING"
	timer_caption.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	timer_caption.add_theme_font_override("font", NAV_FONT)
	timer_caption.add_theme_font_size_override("font_size", 12)
	timer_caption.add_theme_color_override("font_color", Color("#9EA6A8"))
	timer_vbox.add_child(timer_caption)
	timer_label = Label.new()
	timer_label.name = "SideboardTimerLabel"
	timer_label.text = "02:00"
	timer_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	timer_label.add_theme_font_override("font", NAV_FONT)
	timer_label.add_theme_font_size_override("font_size", 26)
	timer_label.add_theme_color_override("font_color", Color("#E2BE6A"))
	timer_vbox.add_child(timer_label)
	header_row.add_child(timer_box)

	# ── Error Banner ────────────────────────────────────────────────────────
	error_banner_label = Label.new()
	error_banner_label.name = "SideboardErrorBanner"
	error_banner_label.visible = false
	error_banner_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	error_banner_label.add_theme_font_override("font", BODY_FONT)
	error_banner_label.add_theme_font_size_override("font_size", 16)
	error_banner_label.add_theme_color_override("font_color", Color("#E07870"))
	root_vbox.add_child(error_banner_label)

	# ── Live Main-Deck Analytics + Sort Controls ────────────────────────────
	var analytics_row := HBoxContainer.new()
	analytics_row.name = "SideboardAnalyticsRow"
	analytics_row.add_theme_constant_override("separation", 12)
	root_vbox.add_child(analytics_row)

	analytics_panel = DeckAnalyticsPanel.new()
	analytics_panel.compact_mode = true
	analytics_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	analytics_row.add_child(analytics_panel)

	var sort_box := VBoxContainer.new()
	sort_box.alignment = BoxContainer.ALIGNMENT_CENTER
	sort_box.add_theme_constant_override("separation", 4)
	analytics_row.add_child(sort_box)

	var sort_lbl := Label.new()
	sort_lbl.text = "SORT LISTS"
	sort_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	sort_lbl.add_theme_font_override("font", NAV_FONT)
	sort_lbl.add_theme_font_size_override("font_size", 12)
	sort_lbl.add_theme_color_override("font_color", Color("#9EA6A8"))
	sort_box.add_child(sort_lbl)

	var sort_btn_row := HBoxContainer.new()
	sort_btn_row.add_theme_constant_override("separation", 4)
	sort_box.add_child(sort_btn_row)
	for mode_info in [
		{"key": "cost", "label": "COST"},
		{"key": "color", "label": "COLOR"},
		{"key": "name", "label": "NAME"},
	]:
		var sbtn := Button.new()
		sbtn.name = "SortBy_" + str(mode_info["key"])
		sbtn.text = str(mode_info["label"])
		sbtn.custom_minimum_size = Vector2(64, 44)
		sbtn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		sbtn.add_theme_font_override("font", NAV_FONT)
		sbtn.add_theme_font_size_override("font_size", 13)
		var m_key: String = str(mode_info["key"])
		sbtn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			set_sort_mode(m_key)
		)
		sort_btn_row.add_child(sbtn)
		sort_buttons[m_key] = sbtn
	_update_sort_button_visuals()

	# ── Split Columns: Main Deck (Left) & Sideboard (Right) ─────────────────
	var columns := HBoxContainer.new()
	columns.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	columns.size_flags_vertical = Control.SIZE_EXPAND_FILL
	columns.add_theme_constant_override("separation", 18)
	root_vbox.add_child(columns)

	var main_col := _build_zone_column("MainDeckColumn", "MAIN DECK", true)
	columns.add_child(main_col.panel)
	main_header_label = main_col.header
	main_status_label = main_col.status
	main_list = main_col.list

	var sb_col := _build_zone_column("SideboardColumn", "SIDEBOARD", false)
	columns.add_child(sb_col.panel)
	sb_header_label = sb_col.header
	sb_status_label = sb_col.status
	sb_list = sb_col.list

	# ── Footer Status & Action Buttons ──────────────────────────────────────
	var footer_row := HBoxContainer.new()
	footer_row.add_theme_constant_override("separation", 12)
	root_vbox.add_child(footer_row)

	opponent_status_label = Label.new()
	opponent_status_label.name = "OpponentReadyLabel"
	opponent_status_label.text = "Opponent: Sideboarding..."
	opponent_status_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	opponent_status_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	opponent_status_label.add_theme_font_override("font", NAV_FONT)
	opponent_status_label.add_theme_font_size_override("font_size", 18)
	opponent_status_label.add_theme_color_override("font_color", Color("#AEB4B2"))
	footer_row.add_child(opponent_status_label)

	forfeit_button = Button.new()
	forfeit_button.name = "ForfeitSeriesButton"
	forfeit_button.text = "FORFEIT MATCH"
	forfeit_button.theme_type_variation = &"GhostButton"
	forfeit_button.custom_minimum_size = Vector2(160, 48)
	forfeit_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	forfeit_button.pressed.connect(func():
		SFX.play(&"ui_cancel")
		forfeit_series_requested.emit()
	)
	footer_row.add_child(forfeit_button)

	reset_button = Button.new()
	reset_button.name = "ResetSideboardButton"
	reset_button.text = "RESET TO REGISTERED"
	reset_button.theme_type_variation = &"GhostButton"
	reset_button.custom_minimum_size = Vector2(210, 48)
	reset_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	reset_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		reset_to_registered()
	)
	footer_row.add_child(reset_button)

	ready_button = Button.new()
	ready_button.name = "ReadySideboardButton"
	ready_button.text = "READY / LOCK IN"
	ready_button.theme_type_variation = &"PrimaryButton"
	ready_button.custom_minimum_size = Vector2(230, 48)
	ready_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	ready_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		lock_in()
	)
	footer_row.add_child(ready_button)

func _make_pill(bg: Color, border: Color) -> PanelContainer:
	var p := PanelContainer.new()
	var tm := preload("res://src/Themes/ThemeManager.gd")
	var tint := Color.WHITE.lerp(border, 0.28)
	tint.a = bg.a
	p.add_theme_stylebox_override("panel", tm.make_textured_pill(tint, 12.0, 4.0))
	return p

func _build_zone_column(panel_name: String, heading: String, is_main: bool) -> Dictionary:
	var panel := PanelContainer.new()
	panel.name = panel_name
	panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	panel.size_flags_stretch_ratio = 1.25 if is_main else 1.0
	panel.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 14)
	margin.add_theme_constant_override("margin_top", 12)
	margin.add_theme_constant_override("margin_right", 14)
	margin.add_theme_constant_override("margin_bottom", 12)
	panel.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 8)
	margin.add_child(vbox)

	var hdr_row := HBoxContainer.new()
	vbox.add_child(hdr_row)

	var hdr := Label.new()
	hdr.text = heading
	hdr.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	hdr.add_theme_font_override("font", NAV_FONT)
	hdr.add_theme_font_size_override("font_size", 21)
	hdr.add_theme_color_override("font_color", Color("#F3EFE6"))
	hdr_row.add_child(hdr)

	var status := Label.new()
	status.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	status.add_theme_font_override("font", NAV_FONT)
	status.add_theme_font_size_override("font_size", 16)
	hdr_row.add_child(status)

	var scroll := ScrollContainer.new()
	scroll.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	vbox.add_child(scroll)
	TouchInput.attach_touch_scroll(scroll)

	var list := VBoxContainer.new()
	list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	list.add_theme_constant_override("separation", 5)
	scroll.add_child(list)

	return {"panel": panel, "header": hdr, "status": status, "list": list}

func apply_sideboard_state(sb_dict: Dictionary) -> void:
	if sb_dict.is_empty():
		return
	var was_visible := visible
	var is_new_phase := _state.is_empty() \
		or str(_state.get("series_id", "")) != str(sb_dict.get("series_id", "")) \
		or int(_state.get("next_game_number", 0)) != int(sb_dict.get("next_game_number", 0))
	_state = sb_dict.duplicate(true)
	_reg_main_counts = Bo3StateStore.parse_deck_map(_state.get("registered_main_deck", []))
	_reg_sb_counts = Bo3StateStore.parse_deck_map(_state.get("registered_sideboard", []))
	# Preserve in-progress local edits if this update only reports opponent readiness;
	# overwrite on fresh sideboarding phase, lock-in confirmation, or server rejection.
	if is_new_phase or bool(_state.get("player_ready", false)) or bool(_state.get("rejected", false)) or _main_counts.is_empty():
		_main_counts = Bo3StateStore.parse_deck_map(_state.get("current_main_deck", []))
		_sb_counts = Bo3StateStore.parse_deck_map(_state.get("current_sideboard", []))
	_locked = bool(_state.get("player_ready", false))
	_initial_remaining_sec = maxi(0, int(_state.get("remaining_seconds", 120)))
	_received_msec = int(_state.get("received_msec", Time.get_ticks_msec()))
	_fit_modal_to_viewport()
	visible = true
	_refresh_all()
	if not was_visible or is_new_phase:
		MotionTokens.animate_modal_open(self, dimmer, modal_panel, 0.18)

func _refresh_all() -> void:
	var next_game := maxi(2, int(_state.get("next_game_number", 2)))
	var pw := int(_state.get("player_wins", 0))
	var ow := int(_state.get("opponent_wins", 0))
	var is_draft := bool(_state.get("is_draft", false))
	var you_first := bool(_state.get("you_play_first_next", false))
	var opp_ready := bool(_state.get("opponent_ready", false))
	var rejected := bool(_state.get("rejected", false))
	var err_msg := str(_state.get("error_message", ""))

	if is_instance_valid(title_label):
		title_label.text = ("DRAFT SIDEBOARDING  ·  GAME %d" if is_draft else "SIDEBOARDING  ·  GAME %d") % next_game
	if is_instance_valid(score_pill_label):
		score_pill_label.text = "Bo3  ·  YOU %d – %d OPP" % [pw, ow]
	if is_instance_valid(starter_badge_label):
		starter_badge_label.text = ("YOU PLAY FIRST IN GAME %d" if you_first else "OPPONENT PLAYS FIRST IN GAME %d") % next_game
		starter_badge_label.add_theme_color_override("font_color", Color("#F3EFE6") if you_first else Color("#AEB4B2"))
	if is_instance_valid(starter_badge_panel):
		var tm := preload("res://src/Themes/ThemeManager.gd")
		var tint := Color(1.12, 0.98, 0.72, 1.0) if you_first else Color(0.86, 0.88, 0.90, 1.0)
		tm.tint_panel_override(starter_badge_panel, tint, "pill_dark")
	if is_instance_valid(opponent_status_label):
		opponent_status_label.text = "Opponent: Ready ✓" if opp_ready else "Opponent: Sideboarding..."
		opponent_status_label.add_theme_color_override("font_color", Color("#6CC896") if opp_ready else Color("#AEB4B2"))
	if is_instance_valid(error_banner_label):
		error_banner_label.text = err_msg
		error_banner_label.visible = rejected and not err_msg.is_empty()

	_rebuild_lists()
	_refresh_counts_and_buttons()
	_update_timer_display()

func set_sort_mode(mode: String) -> void:
	if mode != "cost" and mode != "color" and mode != "name":
		return
	_sort_mode = mode
	_update_sort_button_visuals()
	_rebuild_lists()

func get_sort_mode() -> String:
	return _sort_mode

func _update_sort_button_visuals() -> void:
	for k in sort_buttons.keys():
		var btn: Button = sort_buttons[k]
		if is_instance_valid(btn):
			btn.theme_type_variation = &"PrimaryButton" if k == _sort_mode else &"GhostButton"

func _rebuild_lists() -> void:
	_populate_zone_list(main_list, _main_counts, true)
	_populate_zone_list(sb_list, _sb_counts, false)
	if is_instance_valid(analytics_panel):
		analytics_panel.update_from_count_map(_main_counts)

func _sort_card_keys(keys: Array) -> Array:
	var sorted := keys.duplicate()
	sorted.sort_custom(func(a, b) -> bool:
		var ma := Bo3StateStore.resolve_card_meta(str(a))
		var mb := Bo3StateStore.resolve_card_meta(str(b))
		var ca_str := str(ma.get("cost", "0"))
		var cb_str := str(mb.get("cost", "0"))
		var ca := ca_str.to_int() if ca_str.is_valid_int() else 0
		var cb := cb_str.to_int() if cb_str.is_valid_int() else 0
		var cola: int = int(COLOR_SORT_ORDER.get(str(ma.get("color", "C")), 5))
		var colb: int = int(COLOR_SORT_ORDER.get(str(mb.get("color", "C")), 5))
		var na := str(ma.get("name", str(a))).to_lower()
		var nb := str(mb.get("name", str(b))).to_lower()
		if _sort_mode == "cost":
			if ca != cb:
				return ca < cb
			if cola != colb:
				return cola < colb
			return na < nb
		elif _sort_mode == "color":
			if cola != colb:
				return cola < colb
			if ca != cb:
				return ca < cb
			return na < nb
		return na < nb
	)
	return sorted

func _populate_zone_list(container: VBoxContainer, counts: Dictionary, is_main: bool) -> void:
	if not is_instance_valid(container):
		return
	for child in container.get_children():
		container.remove_child(child)
		child.queue_free()
	var keys := _sort_card_keys(counts.keys())
	if keys.is_empty():
		var empty_lbl := Label.new()
		empty_lbl.text = "No cards in Main Deck." if is_main else "Sideboard is empty."
		empty_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		empty_lbl.add_theme_font_override("font", BODY_FONT)
		empty_lbl.add_theme_font_size_override("font_size", 16)
		empty_lbl.add_theme_color_override("font_color", Color("#7C858B"))
		container.add_child(empty_lbl)
		return
	for key in keys:
		var qty := int(counts[key])
		if qty <= 0:
			continue
		container.add_child(_make_card_row(str(key), qty, is_main))

func _make_card_row(card_key: String, qty: int, is_main: bool) -> PanelContainer:
	var meta := Bo3StateStore.resolve_card_meta(card_key)
	var accent: Color = FACTION_ACCENTS.get(str(meta.get("color", "C")), FACTION_ACCENTS["C"])
	var row := PanelContainer.new()
	row.mouse_filter = Control.MOUSE_FILTER_STOP
	var tm := preload("res://src/Themes/ThemeManager.gd")
	row.add_theme_stylebox_override("panel", tm.make_textured_pill(Color.WHITE.lerp(accent, 0.24), 10.0, 5.0))

	var hbox := HBoxContainer.new()
	hbox.add_theme_constant_override("separation", 8)
	row.add_child(hbox)

	var cost_lbl := Label.new()
	cost_lbl.text = str(meta.get("cost", ""))
	cost_lbl.custom_minimum_size = Vector2(28, 0)
	cost_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	cost_lbl.add_theme_font_override("font", NAV_FONT)
	cost_lbl.add_theme_font_size_override("font_size", 18)
	cost_lbl.add_theme_color_override("font_color", Color("#F3DFA8"))
	hbox.add_child(cost_lbl)

	var name_lbl := Label.new()
	name_lbl.text = str(meta.get("name", card_key))
	name_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	name_lbl.clip_text = true
	name_lbl.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	name_lbl.add_theme_font_override("font", BODY_FONT)
	name_lbl.add_theme_font_size_override("font_size", 17)
	name_lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
	hbox.add_child(name_lbl)

	var qty_lbl := Label.new()
	qty_lbl.text = "%dx" % qty
	qty_lbl.custom_minimum_size = Vector2(34, 0)
	qty_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	qty_lbl.add_theme_font_override("font", NAV_FONT)
	qty_lbl.add_theme_font_size_override("font_size", 17)
	qty_lbl.add_theme_color_override("font_color", Color("#E2BE6A"))
	hbox.add_child(qty_lbl)

	var move_btn := Button.new()
	move_btn.text = "→ SB" if is_main else "← MAIN"
	move_btn.theme_type_variation = &"GhostButton"
	move_btn.custom_minimum_size = Vector2(82, 44)
	move_btn.disabled = _locked
	move_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	move_btn.add_theme_font_size_override("font_size", 14)
	move_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		if is_main:
			move_to_sideboard(card_key, 1)
		else:
			move_to_main(card_key, 1)
	)
	hbox.add_child(move_btn)
	DeckRowPreviewHelper.attach(row, card_key, true, true)
	return row

func get_main_count() -> int:
	return Bo3StateStore.count_map_total(_main_counts)

func get_sideboard_count() -> int:
	return Bo3StateStore.count_map_total(_sb_counts)

func get_main_lines() -> Array[String]:
	return Bo3StateStore.map_to_sorted_lines(_main_counts)

func get_sideboard_lines() -> Array[String]:
	return Bo3StateStore.map_to_sorted_lines(_sb_counts)

func is_current_selection_legal() -> bool:
	var min_main := int(_state.get("min_main_deck_size", 45))
	var max_main := int(_state.get("max_main_deck_size", 0))
	var max_sb := int(_state.get("max_sideboard_size", 15))
	var main_total := get_main_count()
	var sb_total := get_sideboard_count()
	if main_total < min_main:
		return false
	if max_main > 0 and main_total > max_main:
		return false
	if sb_total > max_sb:
		return false
	return true

func move_to_sideboard(card_key: String, qty: int = 1) -> bool:
	if _locked or qty <= 0:
		return false
	var owned := int(_main_counts.get(card_key, 0))
	if owned < qty:
		return false
	var next_main := owned - qty
	if next_main <= 0:
		_main_counts.erase(card_key)
	else:
		_main_counts[card_key] = next_main
	_sb_counts[card_key] = int(_sb_counts.get(card_key, 0)) + qty
	_rebuild_lists()
	_refresh_counts_and_buttons()
	return true

func move_to_main(card_key: String, qty: int = 1) -> bool:
	if _locked or qty <= 0:
		return false
	var owned := int(_sb_counts.get(card_key, 0))
	if owned < qty:
		return false
	var next_sb := owned - qty
	if next_sb <= 0:
		_sb_counts.erase(card_key)
	else:
		_sb_counts[card_key] = next_sb
	_main_counts[card_key] = int(_main_counts.get(card_key, 0)) + qty
	_rebuild_lists()
	_refresh_counts_and_buttons()
	return true

func reset_to_registered() -> void:
	if _locked:
		return
	_main_counts = _reg_main_counts.duplicate(true)
	_sb_counts = _reg_sb_counts.duplicate(true)
	if is_instance_valid(error_banner_label):
		error_banner_label.visible = false
	_rebuild_lists()
	_refresh_counts_and_buttons()

func lock_in() -> bool:
	if _locked or not is_current_selection_legal():
		return false
	_locked = true
	_refresh_counts_and_buttons()
	sideboard_submitted.emit(get_main_lines(), get_sideboard_lines(), true)
	return true

func _refresh_counts_and_buttons() -> void:
	var min_main := int(_state.get("min_main_deck_size", 45))
	var max_main := int(_state.get("max_main_deck_size", 0))
	var max_sb := int(_state.get("max_sideboard_size", 15))
	var main_total := get_main_count()
	var sb_total := get_sideboard_count()
	var main_ok := main_total >= min_main and (max_main <= 0 or main_total <= max_main)
	var sb_ok := sb_total <= max_sb
	var legal := main_ok and sb_ok

	if is_instance_valid(main_header_label):
		main_header_label.text = "MAIN DECK (%d)" % main_total
	if is_instance_valid(main_status_label):
		if max_main > 0:
			main_status_label.text = "%d–%d REQUIRED · %s" % [min_main, max_main, "LEGAL" if main_ok else "INVALID"]
		else:
			main_status_label.text = "MIN %d · %s" % [min_main, "LEGAL" if main_ok else "NEED %d+" % min_main]
		main_status_label.add_theme_color_override("font_color", Color("#6CC896") if main_ok else Color("#E07870"))

	if is_instance_valid(sb_header_label):
		sb_header_label.text = "SIDEBOARD (%d / %d)" % [sb_total, max_sb]
	if is_instance_valid(sb_status_label):
		sb_status_label.text = "LEGAL" if sb_ok else "MAX %d EXCEEDED" % max_sb
		sb_status_label.add_theme_color_override("font_color", Color("#6CC896") if sb_ok else Color("#E07870"))

	if is_instance_valid(reset_button):
		reset_button.disabled = _locked
	if is_instance_valid(ready_button):
		ready_button.disabled = _locked or not legal
		ready_button.text = "LOCKED IN · WAITING..." if _locked else "READY / LOCK IN"

func _process(_delta: float) -> void:
	if visible and not _state.is_empty():
		_update_timer_display()

func _update_timer_display() -> void:
	if not is_instance_valid(timer_label):
		return
	var elapsed_sec := int(floor(float(maxi(0, Time.get_ticks_msec() - _received_msec)) / 1000.0))
	var rem := maxi(0, _initial_remaining_sec - elapsed_sec)
	var mins := rem / 60
	var secs := rem % 60
	timer_label.text = "%02d:%02d" % [mins, secs]
	timer_label.add_theme_color_override("font_color", Color("#E07870") if rem <= 20 else Color("#E2BE6A"))
