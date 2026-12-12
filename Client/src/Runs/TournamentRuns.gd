extends Control
## Dark Low Fantasy 7-Win / 3-Loss Tournament Runs Hub (OMEN-RUNS-001 / RUN-1B).
## Supports Constructed Runs (locked >=45-card deck) and Draft Runs (40-card immutable drafted
## pool with between-match 30-40 card active deck editing), 7W/3L pip progress indicators,
## Play Next Match, Resign Run, and Trophy/Elimination completion summary modal.

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

const PANEL_ELEVATED: StyleBox = preload("res://assets/ui/kit/styles/ui_panel_elevated.tres")
const PANEL_STANDARD: StyleBox = preload("res://assets/ui/kit/styles/ui_panel_standard.tres")
const PANEL_INSET: StyleBox = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const PANEL_MODAL: StyleBox = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const DIVIDER_ORNATE: StyleBox = preload("res://assets/ui/kit/styles/ui_divider_ornate_h.tres")
const TAB_ACTIVE: StyleBox = preload("res://assets/ui/kit/styles/ui_tab_active.tres")
const TAB_INACTIVE: StyleBox = preload("res://assets/ui/kit/styles/ui_tab_inactive.tres")
const BTN_DANGER_NORMAL: StyleBox = preload("res://assets/ui/kit/styles/ui_btn_danger_normal.tres")
const BTN_DANGER_HOVER: StyleBox = preload("res://assets/ui/kit/styles/ui_btn_danger_hover.tres")
const BTN_DANGER_PRESSED: StyleBox = preload("res://assets/ui/kit/styles/ui_btn_danger_pressed.tres")
const BTN_DANGER_DISABLED: StyleBox = preload("res://assets/ui/kit/styles/ui_btn_danger_disabled.tres")
const BACK_ICON: Texture2D = preload("res://assets/ui/kit/icons/png_64/ui_icon_back_64.png")
const DECK_ICON: Texture2D = preload("res://assets/ui/kit/icons/png_64/ui_icon_deck_64.png")
const RUN_TROPHY_CREST: Texture2D = preload("res://assets/ui/runs/run_trophy_crest.png")
const RUN_ELIMINATED_CREST: Texture2D = preload("res://assets/ui/runs/run_eliminated_crest.png")
const NAV_FONT: Font = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
const TRACKED_FONT: Font = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")

const WIN_NUMERALS := ["I", "II", "III", "IV", "V", "VI", "VII"]
const FACTION_ACCENTS := {
	"B": Color("#7CC0E4"),
	"G": Color("#84C497"),
	"P": Color("#C49CDC"),
	"R": Color("#E07870"),
	"Y": Color("#E2BE6A"),
	"C": Color("#7A848B"),
}

const COLOR_GOLD := Color("#C8A24B")
const COLOR_GOLD_BRIGHT := Color("#F0D078")
const COLOR_TEXT_PRIMARY := Color("#EEEAE1")
const COLOR_TEXT_MUTED := Color("#A8B0AE")
const COLOR_CRIMSON := Color("#D65C54")
const COLOR_CRIMSON_DARK := Color("#4B1B1A")
const COLOR_EMERALD := Color("#6BB88A")
const COLOR_SLATE_INSET := Color("#121619")
const COLOR_BORDER_MUTED := Color("#3E474C")

@export var auto_connect := true

var _selected_format := "constructed"
var _selected_bo3 := false
var _socket = null
var _displayed_run: Dictionary = {}

# UI references exposed for clean inspection & regression testing
var outer_margin: MarginContainer
var back_button: Button
var constructed_tab: Button
var draft_tab: Button
var series_toggle_row: HBoxContainer
var series_bo1_button: Button
var series_bo3_button: Button
var format_title_label: Label
var status_badge_panel: PanelContainer
var status_badge_label: Label
var win_counter_label: Label
var loss_counter_label: Label
var win_pip_panels: Array[PanelContainer] = []
var win_pip_labels: Array[Label] = []
var loss_pip_panels: Array[PanelContainer] = []
var loss_pip_labels: Array[Label] = []
var record_summary_label: Label
var lock_badge_panel: PanelContainer
var lock_badge_label: Label
var lock_hint_label: Label
var feedback_label: Label

var play_match_button: Button
var edit_deck_button: Button
var resign_button: Button
var start_constructed_button: Button
var open_deck_builder_button: Button
var start_ai_draft_button: Button
var start_pvp_draft_button: Button
var recent_summary_row: HBoxContainer
var recent_summary_label: Label
var view_recent_button: Button

var deck_header_label: Label
var deck_meta_label: Label
var deck_scroll: ScrollContainer
var deck_list_vbox: VBoxContainer

var resign_overlay: Control
var resign_dimmer: ColorRect
var resign_panel: PanelContainer
var resign_message_label: Label
var confirm_resign_button: Button
var cancel_resign_button: Button

var completion_overlay: Control
var completion_dimmer: ColorRect
var completion_panel: PanelContainer
var completion_crest_rect: TextureRect
var completion_emblem_label: Label
var completion_title_label: Label
var completion_format_label: Label
var completion_record_label: Label
var completion_pips_host: HBoxContainer
var completion_detail_label: Label
var completion_new_run_button: Button
var completion_close_button: Button

var deck_select_overlay: CanvasLayer

func _ready() -> void:
	var preferred: String = RunStateStore.consume_preferred_tab()
	if preferred == "draft" or preferred == "constructed" or preferred == "sealed" or preferred == "gauntlet":
		_selected_format = preferred
	elif not RunStateStore.get_active_run_for_format("draft").is_empty() and RunStateStore.get_active_run_for_format("constructed").is_empty():
		_selected_format = "draft"
	_selected_bo3 = Bo3StateStore.is_bo3_selected()

	_build_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	_apply_safe_area()
	get_viewport().size_changed.connect(_apply_safe_area)
	_refresh_view()

	if auto_connect:
		_connect_profile()

func set_series_bo3(enabled: bool) -> void:
	_selected_bo3 = enabled
	Bo3StateStore.set_match_format("bo3" if enabled else "bo1")
	_refresh_series_toggle()

func is_bo3_selected() -> bool:
	return _selected_bo3

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var active_theme := O.get_active_theme()
	for pnl_name in ["RunOverviewPanel", "DeckListPanel"]:
		var pnl := find_child(pnl_name, true, false) as PanelContainer
		if is_instance_valid(pnl) and active_theme.has_stylebox("panel", "ElevatedPanel"):
			pnl.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ElevatedPanel"))
	for inset_name in ["PipTrackerCard", "LockBadgePanel"]:
		var ip := find_child(inset_name, true, false) as PanelContainer
		if is_instance_valid(ip) and active_theme.has_stylebox("panel", "InsetPanel"):
			ip.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "InsetPanel"))
	if is_instance_valid(format_title_label):
		_refresh_view()

func _build_ui() -> void:
	outer_margin = MarginContainer.new()
	outer_margin.name = "OuterMargin"
	outer_margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	outer_margin.add_theme_constant_override("margin_left", 48)
	outer_margin.add_theme_constant_override("margin_right", 48)
	outer_margin.add_theme_constant_override("margin_top", 28)
	outer_margin.add_theme_constant_override("margin_bottom", 28)
	add_child(outer_margin)

	var root_vbox := VBoxContainer.new()
	root_vbox.name = "RootLayout"
	root_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	root_vbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
	root_vbox.add_theme_constant_override("separation", 20)
	outer_margin.add_child(root_vbox)

	# ── Header Bar ──────────────────────────────────────────────────────────
	var header := HBoxContainer.new()
	header.name = "HeaderBar"
	header.add_theme_constant_override("separation", 20)
	root_vbox.add_child(header)

	back_button = Button.new()
	back_button.name = "BackButton"
	back_button.text = "MAIN MENU"
	back_button.icon = BACK_ICON
	back_button.expand_icon = true
	back_button.custom_minimum_size = Vector2(172, 52)
	back_button.theme_type_variation = &"GhostButton"
	back_button.add_theme_font_override("font", NAV_FONT)
	back_button.add_theme_font_size_override("font_size", 19)
	back_button.pressed.connect(_on_back_pressed)
	header.add_child(back_button)

	var title_col := VBoxContainer.new()
	title_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_col.add_theme_constant_override("separation", 2)
	header.add_child(title_col)

	var main_title := Label.new()
	main_title.name = "PageTitle"
	main_title.text = "TOURNAMENT RUNS"
	main_title.add_theme_font_override("font", NAV_FONT)
	main_title.add_theme_font_size_override("font_size", 36)
	main_title.add_theme_color_override("font_color", COLOR_TEXT_PRIMARY)
	title_col.add_child(main_title)

	var subtitle := Label.new()
	subtitle.name = "PageSubtitle"
	subtitle.text = "7 WINS FOR TROPHY   ·   3 LOSSES ELIMINATES"
	subtitle.add_theme_font_override("font", TRACKED_FONT)
	subtitle.add_theme_font_size_override("font_size", 15)
	subtitle.add_theme_color_override("font_color", COLOR_GOLD)
	title_col.add_child(subtitle)

	var tab_row := HBoxContainer.new()
	tab_row.name = "FormatTabs"
	tab_row.add_theme_constant_override("separation", 10)
	header.add_child(tab_row)

	constructed_tab = Button.new()
	constructed_tab.name = "ConstructedTab"
	constructed_tab.text = "CONSTRUCTED"
	constructed_tab.custom_minimum_size = Vector2(180, 52)
	constructed_tab.add_theme_font_override("font", NAV_FONT)
	constructed_tab.add_theme_font_size_override("font_size", 18)
	constructed_tab.pressed.connect(_select_format.bind("constructed"))
	tab_row.add_child(constructed_tab)

	draft_tab = Button.new()
	draft_tab.name = "DraftTab"
	draft_tab.text = "DRAFT"
	draft_tab.custom_minimum_size = Vector2(160, 52)
	draft_tab.add_theme_font_override("font", NAV_FONT)
	draft_tab.add_theme_font_size_override("font_size", 18)
	draft_tab.pressed.connect(_select_format.bind("draft"))
	tab_row.add_child(draft_tab)

	var sealed_tab := Button.new()
	sealed_tab.name = "SealedTab"
	sealed_tab.text = "6-PACK SEALED"
	sealed_tab.custom_minimum_size = Vector2(180, 52)
	sealed_tab.add_theme_font_override("font", NAV_FONT)
	sealed_tab.add_theme_font_size_override("font_size", 18)
	sealed_tab.pressed.connect(_select_format.bind("sealed"))
	tab_row.add_child(sealed_tab)

	var gauntlet_tab := Button.new()
	gauntlet_tab.name = "GauntletTab"
	gauntlet_tab.text = "AI GAUNTLET"
	gauntlet_tab.custom_minimum_size = Vector2(180, 52)
	gauntlet_tab.add_theme_font_override("font", NAV_FONT)
	gauntlet_tab.add_theme_font_size_override("font_size", 18)
	gauntlet_tab.pressed.connect(_select_format.bind("gauntlet"))
	tab_row.add_child(gauntlet_tab)

	# ── Main Two-Column Body ────────────────────────────────────────────────
	var body := HBoxContainer.new()
	body.name = "BodyColumns"
	body.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	body.size_flags_vertical = Control.SIZE_EXPAND_FILL
	body.add_theme_constant_override("separation", 24)
	root_vbox.add_child(body)

	# Left Column: Tracker, Pips, Lock Status, and Actions
	var overview_panel := PanelContainer.new()
	overview_panel.name = "RunOverviewPanel"
	overview_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	overview_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	overview_panel.size_flags_stretch_ratio = 1.2
	overview_panel.add_theme_stylebox_override("panel", PANEL_ELEVATED)
	body.add_child(overview_panel)

	var left_margin := MarginContainer.new()
	left_margin.add_theme_constant_override("margin_left", 24)
	left_margin.add_theme_constant_override("margin_right", 24)
	left_margin.add_theme_constant_override("margin_top", 20)
	left_margin.add_theme_constant_override("margin_bottom", 20)
	overview_panel.add_child(left_margin)

	var left_vbox := VBoxContainer.new()
	left_vbox.name = "OverviewVBox"
	left_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	left_vbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
	left_vbox.add_theme_constant_override("separation", 18)
	left_margin.add_child(left_vbox)

	var title_row := HBoxContainer.new()
	title_row.add_theme_constant_override("separation", 12)
	left_vbox.add_child(title_row)

	format_title_label = Label.new()
	format_title_label.name = "FormatTitle"
	format_title_label.text = "CONSTRUCTED TOURNAMENT RUN"
	format_title_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	format_title_label.add_theme_font_override("font", NAV_FONT)
	format_title_label.add_theme_font_size_override("font_size", 28)
	format_title_label.add_theme_color_override("font_color", COLOR_TEXT_PRIMARY)
	title_row.add_child(format_title_label)

	status_badge_panel = PanelContainer.new()
	status_badge_panel.name = "StatusBadge"
	status_badge_panel.add_theme_stylebox_override("panel", _make_pill_style(Color("#1A2226"), COLOR_GOLD))
	title_row.add_child(status_badge_panel)

	status_badge_label = Label.new()
	status_badge_label.name = "StatusBadgeLabel"
	status_badge_label.text = "READY"
	status_badge_label.add_theme_font_override("font", TRACKED_FONT)
	status_badge_label.add_theme_font_size_override("font_size", 16)
	status_badge_label.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
	status_badge_panel.add_child(status_badge_label)

	var div1 := HSeparator.new()
	div1.custom_minimum_size = Vector2(0, 8)
	div1.add_theme_stylebox_override("separator", DIVIDER_ORNATE)
	left_vbox.add_child(div1)

	# Pip Tracker Inset Card
	var pip_card := PanelContainer.new()
	pip_card.name = "PipTrackerCard"
	pip_card.add_theme_stylebox_override("panel", PANEL_INSET)
	left_vbox.add_child(pip_card)

	var pip_margin := MarginContainer.new()
	pip_margin.add_theme_constant_override("margin_left", 22)
	pip_margin.add_theme_constant_override("margin_right", 22)
	pip_margin.add_theme_constant_override("margin_top", 18)
	pip_margin.add_theme_constant_override("margin_bottom", 18)
	pip_card.add_child(pip_margin)

	var pip_vbox := VBoxContainer.new()
	pip_vbox.add_theme_constant_override("separation", 16)
	pip_margin.add_child(pip_vbox)

	# 7-Win Track
	var win_header := HBoxContainer.new()
	pip_vbox.add_child(win_header)
	var win_title := Label.new()
	win_title.text = "VICTORY PROGRESS  (7 FOR TROPHY)"
	win_title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	win_title.add_theme_font_override("font", TRACKED_FONT)
	win_title.add_theme_font_size_override("font_size", 16)
	win_title.add_theme_color_override("font_color", COLOR_GOLD)
	win_header.add_child(win_title)

	win_counter_label = Label.new()
	win_counter_label.name = "WinCounterLabel"
	win_counter_label.text = "0 / 7 WINS"
	win_counter_label.add_theme_font_override("font", NAV_FONT)
	win_counter_label.add_theme_font_size_override("font_size", 20)
	win_counter_label.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
	win_header.add_child(win_counter_label)

	var win_pips_row := HBoxContainer.new()
	win_pips_row.name = "WinPips"
	win_pips_row.add_theme_constant_override("separation", 12)
	pip_vbox.add_child(win_pips_row)

	for i in range(RunStateStore.MAX_WINS):
		var pip := PanelContainer.new()
		pip.name = "WinPip_%d" % (i + 1)
		pip.custom_minimum_size = Vector2(68, 60)
		pip.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var lbl := Label.new()
		lbl.name = "PipLabel"
		lbl.text = WIN_NUMERALS[i]
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		lbl.add_theme_font_override("font", NAV_FONT)
		lbl.add_theme_font_size_override("font_size", 22 if i == 6 else 19)
		pip.add_child(lbl)
		win_pips_row.add_child(pip)
		win_pip_panels.append(pip)
		win_pip_labels.append(lbl)

	# 3-Loss Track
	var loss_header := HBoxContainer.new()
	pip_vbox.add_child(loss_header)
	var loss_title := Label.new()
	loss_title.text = "ELIMINATION STRIKES  (3 LOSSES ENDS RUN)"
	loss_title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	loss_title.add_theme_font_override("font", TRACKED_FONT)
	loss_title.add_theme_font_size_override("font_size", 16)
	loss_title.add_theme_color_override("font_color", COLOR_CRIMSON)
	loss_header.add_child(loss_title)

	loss_counter_label = Label.new()
	loss_counter_label.name = "LossCounterLabel"
	loss_counter_label.text = "0 / 3 LOSSES"
	loss_counter_label.add_theme_font_override("font", NAV_FONT)
	loss_counter_label.add_theme_font_size_override("font_size", 20)
	loss_counter_label.add_theme_color_override("font_color", COLOR_CRIMSON)
	loss_header.add_child(loss_counter_label)

	var loss_pips_row := HBoxContainer.new()
	loss_pips_row.name = "LossPips"
	loss_pips_row.add_theme_constant_override("separation", 14)
	pip_vbox.add_child(loss_pips_row)

	for i in range(RunStateStore.MAX_LOSSES):
		var pip := PanelContainer.new()
		pip.name = "LossPip_%d" % (i + 1)
		pip.custom_minimum_size = Vector2(92, 54)
		pip.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var lbl := Label.new()
		lbl.name = "PipLabel"
		lbl.text = "STRIKE %d" % (i + 1)
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		lbl.add_theme_font_override("font", TRACKED_FONT)
		lbl.add_theme_font_size_override("font_size", 16)
		pip.add_child(lbl)
		loss_pips_row.add_child(pip)
		loss_pip_panels.append(pip)
		loss_pip_labels.append(lbl)

	record_summary_label = Label.new()
	record_summary_label.name = "RecordSummaryLabel"
	record_summary_label.text = "No active run in this format."
	record_summary_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	record_summary_label.add_theme_font_override("font", TRACKED_FONT)
	record_summary_label.add_theme_font_size_override("font_size", 17)
	record_summary_label.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
	pip_vbox.add_child(record_summary_label)

	# Lock / Pool Rules Card
	lock_badge_panel = PanelContainer.new()
	lock_badge_panel.name = "LockBadgePanel"
	lock_badge_panel.add_theme_stylebox_override("panel", PANEL_INSET)
	left_vbox.add_child(lock_badge_panel)

	var lock_margin := MarginContainer.new()
	lock_margin.add_theme_constant_override("margin_left", 18)
	lock_margin.add_theme_constant_override("margin_right", 18)
	lock_margin.add_theme_constant_override("margin_top", 12)
	lock_margin.add_theme_constant_override("margin_bottom", 12)
	lock_badge_panel.add_child(lock_margin)

	var lock_vbox := VBoxContainer.new()
	lock_vbox.add_theme_constant_override("separation", 4)
	lock_margin.add_child(lock_vbox)

	lock_badge_label = Label.new()
	lock_badge_label.name = "LockBadgeLabel"
	lock_badge_label.text = "DECK LOCKED FOR ENTIRE RUN"
	lock_badge_label.add_theme_font_override("font", NAV_FONT)
	lock_badge_label.add_theme_font_size_override("font_size", 18)
	lock_badge_label.add_theme_color_override("font_color", COLOR_GOLD)
	lock_vbox.add_child(lock_badge_label)

	lock_hint_label = Label.new()
	lock_hint_label.name = "LockHintLabel"
	lock_hint_label.text = "Constructed entries require at least 45 legal cards (max 3 copies each) and lock until the run ends."
	lock_hint_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	lock_hint_label.add_theme_font_size_override("font_size", 15)
	lock_hint_label.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
	lock_vbox.add_child(lock_hint_label)

	# Feedback Label
	feedback_label = Label.new()
	feedback_label.name = "FeedbackLabel"
	feedback_label.visible = false
	feedback_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	feedback_label.add_theme_font_override("font", TRACKED_FONT)
	feedback_label.add_theme_font_size_override("font_size", 16)
	left_vbox.add_child(feedback_label)

	# Spacer pushing actions neatly toward bottom
	var spacer := Control.new()
	spacer.size_flags_vertical = Control.SIZE_EXPAND_FILL
	left_vbox.add_child(spacer)

	# Action Buttons
	var actions_vbox := VBoxContainer.new()
	actions_vbox.name = "ActionsBox"
	actions_vbox.add_theme_constant_override("separation", 12)
	left_vbox.add_child(actions_vbox)

	series_toggle_row = HBoxContainer.new()
	series_toggle_row.name = "RunSeriesFormatToggle"
	series_toggle_row.add_theme_constant_override("separation", 8)
	actions_vbox.add_child(series_toggle_row)

	series_bo1_button = Button.new()
	series_bo1_button.name = "RunFormatBo1Button"
	series_bo1_button.text = "BEST OF 1"
	series_bo1_button.custom_minimum_size = Vector2(0, 44)
	series_bo1_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	series_bo1_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	series_bo1_button.add_theme_font_override("font", NAV_FONT)
	series_bo1_button.add_theme_font_size_override("font_size", 17)
	series_bo1_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_series_bo3(false)
	)
	series_toggle_row.add_child(series_bo1_button)

	series_bo3_button = Button.new()
	series_bo3_button.name = "RunFormatBo3Button"
	series_bo3_button.text = "BEST OF 3 · SIDEBOARD"
	series_bo3_button.custom_minimum_size = Vector2(0, 44)
	series_bo3_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	series_bo3_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	series_bo3_button.add_theme_font_override("font", NAV_FONT)
	series_bo3_button.add_theme_font_size_override("font_size", 17)
	series_bo3_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_series_bo3(true)
	)
	series_toggle_row.add_child(series_bo3_button)

	play_match_button = Button.new()
	play_match_button.name = "PlayMatchButton"
	play_match_button.text = "PLAY NEXT MATCH"
	play_match_button.custom_minimum_size = Vector2(0, 58)
	play_match_button.theme_type_variation = &"PrimaryButton"
	play_match_button.add_theme_font_override("font", NAV_FONT)
	play_match_button.add_theme_font_size_override("font_size", 23)
	play_match_button.pressed.connect(_on_play_match_pressed)
	actions_vbox.add_child(play_match_button)

	var secondary_row := HBoxContainer.new()
	secondary_row.name = "SecondaryActionsRow"
	secondary_row.add_theme_constant_override("separation", 12)
	actions_vbox.add_child(secondary_row)

	edit_deck_button = Button.new()
	edit_deck_button.name = "EditDeckButton"
	edit_deck_button.text = "EDIT DRAFT DECK (30–40)"
	edit_deck_button.custom_minimum_size = Vector2(0, 52)
	edit_deck_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	edit_deck_button.add_theme_font_override("font", NAV_FONT)
	edit_deck_button.add_theme_font_size_override("font_size", 19)
	edit_deck_button.pressed.connect(_on_edit_deck_pressed)
	secondary_row.add_child(edit_deck_button)

	resign_button = Button.new()
	resign_button.name = "ResignButton"
	resign_button.text = "RESIGN RUN"
	resign_button.custom_minimum_size = Vector2(200, 52)
	resign_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	resign_button.add_theme_stylebox_override("normal", BTN_DANGER_NORMAL)
	resign_button.add_theme_stylebox_override("hover", BTN_DANGER_HOVER)
	resign_button.add_theme_stylebox_override("pressed", BTN_DANGER_PRESSED)
	resign_button.add_theme_stylebox_override("disabled", BTN_DANGER_DISABLED)
	resign_button.add_theme_font_override("font", NAV_FONT)
	resign_button.add_theme_font_size_override("font_size", 19)
	resign_button.pressed.connect(_on_resign_pressed)
	secondary_row.add_child(resign_button)

	start_constructed_button = Button.new()
	start_constructed_button.name = "StartConstructedRunButton"
	start_constructed_button.text = "SELECT DECK & START CONSTRUCTED RUN"
	start_constructed_button.custom_minimum_size = Vector2(0, 58)
	start_constructed_button.theme_type_variation = &"PrimaryButton"
	start_constructed_button.add_theme_font_override("font", NAV_FONT)
	start_constructed_button.add_theme_font_size_override("font_size", 22)
	start_constructed_button.pressed.connect(_on_start_constructed_pressed)
	actions_vbox.add_child(start_constructed_button)

	open_deck_builder_button = Button.new()
	open_deck_builder_button.name = "OpenDeckBuilderButton"
	open_deck_builder_button.text = "BUILD / EDIT CONSTRUCTED DECKS"
	open_deck_builder_button.custom_minimum_size = Vector2(0, 48)
	open_deck_builder_button.theme_type_variation = &"GhostButton"
	open_deck_builder_button.add_theme_font_override("font", NAV_FONT)
	open_deck_builder_button.add_theme_font_size_override("font_size", 18)
	open_deck_builder_button.pressed.connect(_on_open_deck_builder_pressed)
	actions_vbox.add_child(open_deck_builder_button)

	start_ai_draft_button = Button.new()
	start_ai_draft_button.name = "StartAiDraftRunButton"
	start_ai_draft_button.text = "DRAFT NEW 40-CARD POOL (VS AI)"
	start_ai_draft_button.custom_minimum_size = Vector2(0, 58)
	start_ai_draft_button.theme_type_variation = &"PrimaryButton"
	start_ai_draft_button.add_theme_font_override("font", NAV_FONT)
	start_ai_draft_button.add_theme_font_size_override("font_size", 22)
	start_ai_draft_button.pressed.connect(_on_start_draft_pressed.bind(true))
	actions_vbox.add_child(start_ai_draft_button)

	start_pvp_draft_button = Button.new()
	start_pvp_draft_button.name = "StartPvpDraftRunButton"
	start_pvp_draft_button.text = "DRAFT NEW 40-CARD POOL (PVP POD)"
	start_pvp_draft_button.custom_minimum_size = Vector2(0, 50)
	start_pvp_draft_button.add_theme_font_override("font", NAV_FONT)
	start_pvp_draft_button.add_theme_font_size_override("font_size", 19)
	start_pvp_draft_button.pressed.connect(_on_start_draft_pressed.bind(false))
	actions_vbox.add_child(start_pvp_draft_button)

	recent_summary_row = HBoxContainer.new()
	recent_summary_row.name = "RecentSummaryRow"
	recent_summary_row.visible = false
	recent_summary_row.add_theme_constant_override("separation", 12)
	left_vbox.add_child(recent_summary_row)

	recent_summary_label = Label.new()
	recent_summary_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	recent_summary_label.add_theme_font_size_override("font_size", 15)
	recent_summary_label.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
	recent_summary_row.add_child(recent_summary_label)

	view_recent_button = Button.new()
	view_recent_button.name = "ViewRecentSummaryButton"
	view_recent_button.text = "VIEW RESULT"
	view_recent_button.custom_minimum_size = Vector2(148, 42)
	view_recent_button.theme_type_variation = &"GhostButton"
	view_recent_button.add_theme_font_override("font", NAV_FONT)
	view_recent_button.add_theme_font_size_override("font_size", 16)
	view_recent_button.pressed.connect(_on_view_recent_pressed)
	recent_summary_row.add_child(view_recent_button)

	# Right Column: Locked / Active Decklist Panel
	var deck_panel := PanelContainer.new()
	deck_panel.name = "RunDeckPanel"
	deck_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	deck_panel.size_flags_stretch_ratio = 0.85
	deck_panel.add_theme_stylebox_override("panel", PANEL_STANDARD)
	body.add_child(deck_panel)

	var right_margin := MarginContainer.new()
	right_margin.add_theme_constant_override("margin_left", 22)
	right_margin.add_theme_constant_override("margin_right", 22)
	right_margin.add_theme_constant_override("margin_top", 20)
	right_margin.add_theme_constant_override("margin_bottom", 20)
	deck_panel.add_child(right_margin)

	var right_vbox := VBoxContainer.new()
	right_vbox.name = "DeckPanelVBox"
	right_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	right_vbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
	right_vbox.add_theme_constant_override("separation", 12)
	right_margin.add_child(right_vbox)

	var deck_hdr_row := HBoxContainer.new()
	deck_hdr_row.add_theme_constant_override("separation", 10)
	right_vbox.add_child(deck_hdr_row)

	var deck_icon_rect := TextureRect.new()
	deck_icon_rect.texture = DECK_ICON
	deck_icon_rect.custom_minimum_size = Vector2(26, 26)
	deck_icon_rect.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	deck_icon_rect.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	deck_hdr_row.add_child(deck_icon_rect)

	deck_header_label = Label.new()
	deck_header_label.name = "DeckHeaderLabel"
	deck_header_label.text = "RUN DECKLIST"
	deck_header_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_header_label.add_theme_font_override("font", NAV_FONT)
	deck_header_label.add_theme_font_size_override("font_size", 24)
	deck_header_label.add_theme_color_override("font_color", COLOR_TEXT_PRIMARY)
	deck_hdr_row.add_child(deck_header_label)

	deck_meta_label = Label.new()
	deck_meta_label.name = "DeckMetaLabel"
	deck_meta_label.text = "0 CARDS"
	deck_meta_label.add_theme_font_override("font", TRACKED_FONT)
	deck_meta_label.add_theme_font_size_override("font_size", 17)
	deck_meta_label.add_theme_color_override("font_color", COLOR_GOLD)
	deck_hdr_row.add_child(deck_meta_label)

	var div2 := HSeparator.new()
	div2.custom_minimum_size = Vector2(0, 8)
	div2.add_theme_stylebox_override("separator", DIVIDER_ORNATE)
	right_vbox.add_child(div2)

	deck_scroll = ScrollContainer.new()
	deck_scroll.name = "DeckScroll"
	deck_scroll.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	deck_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	right_vbox.add_child(deck_scroll)
	TouchInput.attach_touch_scroll(deck_scroll)

	deck_list_vbox = VBoxContainer.new()
	deck_list_vbox.name = "DeckListContainer"
	deck_list_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_list_vbox.add_theme_constant_override("separation", 6)
	deck_scroll.add_child(deck_list_vbox)

	# ── Modals & Deck Selection Screen ──────────────────────────────────────
	_build_resign_modal()
	_build_completion_modal()

	var DeckSelectOverlay = preload("res://src/DeckSelect/DeckSelectOverlay.gd")
	deck_select_overlay = DeckSelectOverlay.new()
	deck_select_overlay.name = "RunsDeckSelectOverlay"
	deck_select_overlay.deck_selected.connect(_on_deck_summary_selected)
	deck_select_overlay.deck_edit_requested.connect(_on_runs_deck_edit_requested)
	add_child(deck_select_overlay)

func _build_resign_modal() -> void:
	resign_overlay = Control.new()
	resign_overlay.name = "ResignConfirmOverlay"
	resign_overlay.visible = false
	resign_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(resign_overlay)

	resign_dimmer = ColorRect.new()
	resign_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	resign_dimmer.color = Color(0.015, 0.02, 0.024, 0.82)
	resign_overlay.add_child(resign_dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	resign_overlay.add_child(center)

	resign_panel = PanelContainer.new()
	resign_panel.name = "ResignConfirmPanel"
	resign_panel.custom_minimum_size = Vector2(540, 0)
	resign_panel.add_theme_stylebox_override("panel", PANEL_MODAL)
	center.add_child(resign_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 28)
	margin.add_theme_constant_override("margin_right", 28)
	margin.add_theme_constant_override("margin_top", 20)
	margin.add_theme_constant_override("margin_bottom", 24)
	resign_panel.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 16)
	margin.add_child(vbox)

	var title := Label.new()
	title.text = "RESIGN TOURNAMENT RUN?"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_override("font", NAV_FONT)
	title.add_theme_font_size_override("font_size", 30)
	title.add_theme_color_override("font_color", COLOR_CRIMSON)
	vbox.add_child(title)

	resign_message_label = Label.new()
	resign_message_label.text = "Resigning closes this run permanently at its current record."
	resign_message_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	resign_message_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	resign_message_label.add_theme_font_size_override("font_size", 18)
	resign_message_label.add_theme_color_override("font_color", COLOR_TEXT_PRIMARY)
	vbox.add_child(resign_message_label)

	var btn_row := HBoxContainer.new()
	btn_row.add_theme_constant_override("separation", 12)
	vbox.add_child(btn_row)

	cancel_resign_button = Button.new()
	cancel_resign_button.name = "CancelResignButton"
	cancel_resign_button.text = "KEEP PLAYING"
	cancel_resign_button.custom_minimum_size = Vector2(0, 50)
	cancel_resign_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	cancel_resign_button.theme_type_variation = &"GhostButton"
	cancel_resign_button.add_theme_font_override("font", NAV_FONT)
	cancel_resign_button.add_theme_font_size_override("font_size", 19)
	cancel_resign_button.pressed.connect(func(): resign_overlay.hide())
	btn_row.add_child(cancel_resign_button)

	confirm_resign_button = Button.new()
	confirm_resign_button.name = "ConfirmResignButton"
	confirm_resign_button.text = "CONFIRM RESIGN"
	confirm_resign_button.custom_minimum_size = Vector2(0, 50)
	confirm_resign_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	confirm_resign_button.add_theme_stylebox_override("normal", BTN_DANGER_NORMAL)
	confirm_resign_button.add_theme_stylebox_override("hover", BTN_DANGER_HOVER)
	confirm_resign_button.add_theme_stylebox_override("pressed", BTN_DANGER_PRESSED)
	confirm_resign_button.add_theme_font_override("font", NAV_FONT)
	confirm_resign_button.add_theme_font_size_override("font_size", 19)
	confirm_resign_button.pressed.connect(_on_confirm_resign_pressed)
	btn_row.add_child(confirm_resign_button)

func _build_completion_modal() -> void:
	completion_overlay = Control.new()
	completion_overlay.name = "CompletionModalOverlay"
	completion_overlay.visible = false
	completion_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(completion_overlay)

	completion_dimmer = ColorRect.new()
	completion_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	completion_dimmer.color = Color(0.012, 0.016, 0.02, 0.86)
	completion_overlay.add_child(completion_dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	completion_overlay.add_child(center)

	completion_panel = PanelContainer.new()
	completion_panel.name = "CompletionSummaryPanel"
	completion_panel.custom_minimum_size = Vector2(640, 0)
	completion_panel.add_theme_stylebox_override("panel", PANEL_MODAL)
	center.add_child(completion_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 32)
	margin.add_theme_constant_override("margin_right", 32)
	margin.add_theme_constant_override("margin_top", 22)
	margin.add_theme_constant_override("margin_bottom", 26)
	completion_panel.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 14)
	margin.add_child(vbox)

	completion_crest_rect = TextureRect.new()
	completion_crest_rect.name = "CompletionCrest"
	completion_crest_rect.texture = RUN_TROPHY_CREST
	completion_crest_rect.custom_minimum_size = Vector2(112, 112)
	completion_crest_rect.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	completion_crest_rect.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	completion_crest_rect.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	completion_crest_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	vbox.add_child(completion_crest_rect)

	completion_emblem_label = Label.new()
	completion_emblem_label.name = "CompletionEmblem"
	completion_emblem_label.text = "VII  ·  TROPHY"
	completion_emblem_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	completion_emblem_label.add_theme_font_override("font", TRACKED_FONT)
	completion_emblem_label.add_theme_font_size_override("font_size", 18)
	completion_emblem_label.add_theme_color_override("font_color", COLOR_GOLD)
	vbox.add_child(completion_emblem_label)

	completion_title_label = Label.new()
	completion_title_label.name = "CompletionTitle"
	completion_title_label.text = "TROPHY CLAIMED"
	completion_title_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	completion_title_label.add_theme_font_override("font", NAV_FONT)
	completion_title_label.add_theme_font_size_override("font_size", 42)
	completion_title_label.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
	vbox.add_child(completion_title_label)

	completion_format_label = Label.new()
	completion_format_label.name = "CompletionFormat"
	completion_format_label.text = "CONSTRUCTED TOURNAMENT RUN"
	completion_format_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	completion_format_label.add_theme_font_override("font", TRACKED_FONT)
	completion_format_label.add_theme_font_size_override("font_size", 16)
	completion_format_label.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
	vbox.add_child(completion_format_label)

	var sep := HSeparator.new()
	sep.custom_minimum_size = Vector2(0, 8)
	sep.add_theme_stylebox_override("separator", DIVIDER_ORNATE)
	vbox.add_child(sep)

	completion_record_label = Label.new()
	completion_record_label.name = "CompletionRecord"
	completion_record_label.text = "7 WINS  —  1 LOSS"
	completion_record_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	completion_record_label.add_theme_font_override("font", NAV_FONT)
	completion_record_label.add_theme_font_size_override("font_size", 32)
	completion_record_label.add_theme_color_override("font_color", COLOR_TEXT_PRIMARY)
	vbox.add_child(completion_record_label)

	completion_pips_host = HBoxContainer.new()
	completion_pips_host.name = "CompletionPipsHost"
	completion_pips_host.alignment = BoxContainer.ALIGNMENT_CENTER
	completion_pips_host.add_theme_constant_override("separation", 8)
	vbox.add_child(completion_pips_host)

	completion_detail_label = Label.new()
	completion_detail_label.name = "CompletionDetail"
	completion_detail_label.text = "Seven opponents defeated. Your record is etched in the ledger."
	completion_detail_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	completion_detail_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	completion_detail_label.add_theme_font_size_override("font_size", 17)
	completion_detail_label.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
	vbox.add_child(completion_detail_label)

	var btn_row := HBoxContainer.new()
	btn_row.add_theme_constant_override("separation", 14)
	vbox.add_child(btn_row)

	completion_new_run_button = Button.new()
	completion_new_run_button.name = "ModalNewRunButton"
	completion_new_run_button.text = "START NEW RUN"
	completion_new_run_button.custom_minimum_size = Vector2(0, 52)
	completion_new_run_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	completion_new_run_button.theme_type_variation = &"PrimaryButton"
	completion_new_run_button.add_theme_font_override("font", NAV_FONT)
	completion_new_run_button.add_theme_font_size_override("font_size", 20)
	completion_new_run_button.pressed.connect(_on_modal_new_run_pressed)
	btn_row.add_child(completion_new_run_button)

	completion_close_button = Button.new()
	completion_close_button.name = "ModalCloseButton"
	completion_close_button.text = "CONTINUE"
	completion_close_button.custom_minimum_size = Vector2(0, 52)
	completion_close_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	completion_close_button.theme_type_variation = &"GhostButton"
	completion_close_button.add_theme_font_override("font", NAV_FONT)
	completion_close_button.add_theme_font_size_override("font_size", 20)
	completion_close_button.pressed.connect(func(): completion_overlay.hide())
	btn_row.add_child(completion_close_button)

func _make_pill_style(bg: Color, border: Color, _border_width: int = 2) -> StyleBoxTexture:
	var tm := preload("res://src/Themes/ThemeManager.gd")
	var tint := Color.WHITE.lerp(border, 0.28)
	tint.a = bg.a
	return tm.make_textured_pill(tint, 14.0, 6.0)

func _apply_safe_area() -> void:
	if not is_instance_valid(outer_margin):
		return
	var safe := TouchInput.get_safe_insets(get_viewport())
	outer_margin.add_theme_constant_override("margin_left", int(roundf(48.0 + float(safe["left"]))))
	outer_margin.add_theme_constant_override("margin_right", int(roundf(48.0 + float(safe["right"]))))
	outer_margin.add_theme_constant_override("margin_top", int(roundf(28.0 + float(safe["top"]))))
	outer_margin.add_theme_constant_override("margin_bottom", int(roundf(28.0 + float(safe["bottom"]))))

func _connect_profile() -> void:
	GS.close_connections()
	_socket = RankedProfileSocket.new()
	GS.socket = _socket
	_socket.got_login_response.connect(_on_login_response)
	_socket.active_runs_received.connect(_on_active_runs_received)
	_socket.run_state_updated.connect(_on_run_state_updated)
	_socket.connection_failed.connect(_on_connection_failed)
	_socket.connect_to_server()

func _process(delta: float) -> void:
	if is_instance_valid(_socket):
		_socket._process(delta)

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	if is_instance_valid(_socket) and GS.socket == _socket:
		GS.close_connections()
	_socket = null

func _on_login_response() -> void:
	if not is_instance_valid(_socket):
		return
	var pending_start := RunStateStore.consume_pending_start_draft_run()
	if not pending_start.is_empty():
		_selected_format = "draft"
		var start_bo3 := bool(pending_start.get("best_of_three", _selected_bo3))
		_set_feedback("Submitting drafted 40-card pool & active deck...", false)
		_socket.start_draft_run(str(pending_start.get("draft_id", "")), pending_start.get("decklist", []), start_bo3)
		return
	var pending_edit := RunStateStore.consume_pending_run_deck_update()
	if not pending_edit.is_empty():
		_selected_format = "draft"
		_set_feedback("Saving updated Draft Run deck...", false)
		_socket.update_draft_run_deck(str(pending_edit.get("run_id", "")), pending_edit.get("decklist", []))
		return
	_socket.get_active_runs()

func _on_active_runs_received(_active_runs: Array, _recent_completed: Array) -> void:
	_refresh_view()

func _on_run_state_updated(run_dict: Dictionary, rejected: bool, error_message: String) -> void:
	if rejected:
		_set_feedback(error_message if not error_message.is_empty() else "Tournament run request rejected.", true)
		_refresh_view()
		return
	if not run_dict.is_empty():
		_selected_format = str(run_dict.get("format", _selected_format))
		var status := str(run_dict.get("status", ""))
		if status == "ACTIVE":
			if bool(run_dict.get("in_queue", false)):
				_set_feedback("Queued for record-based match (%dW–%dL)..." % [int(run_dict.get("wins", 0)), int(run_dict.get("losses", 0))], false)
			else:
				_set_feedback("Tournament run synchronized.", false)
		_refresh_view()
		if status in ["COMPLETED_TROPHY", "ELIMINATED", "RESIGNED"]:
			show_completion_modal(run_dict)
	else:
		_refresh_view()

func _on_connection_failed(reason: String) -> void:
	_set_feedback("Server connection offline: %s" % reason, true)

func _select_format(fmt: String) -> void:
	if fmt == "draft" or fmt == "sealed" or fmt == "gauntlet":
		_selected_format = fmt
	else:
		_selected_format = "constructed"
	_set_feedback("", false)
	_refresh_view()

func select_format(fmt: String) -> void:
	_select_format(fmt)

## Public API for deterministic headless / graphical testing without a live socket.
func apply_run_state(run_dict: Dictionary) -> void:
	if not run_dict.is_empty():
		RunStateStore.apply_run_dict(run_dict)
		_selected_format = str(run_dict.get("format", _selected_format))
	_refresh_view()

func _set_feedback(msg: String, is_error: bool) -> void:
	if not is_instance_valid(feedback_label):
		return
	feedback_label.text = msg
	feedback_label.visible = not msg.is_empty()
	feedback_label.add_theme_color_override("font_color", COLOR_CRIMSON if is_error else COLOR_GOLD_BRIGHT)

func _refresh_series_toggle() -> void:
	if is_instance_valid(series_bo1_button):
		series_bo1_button.theme_type_variation = &"GhostButton" if _selected_bo3 else &"PrimaryButton"
	if is_instance_valid(series_bo3_button):
		series_bo3_button.theme_type_variation = &"PrimaryButton" if _selected_bo3 else &"GhostButton"
	if is_instance_valid(start_constructed_button):
		if _selected_format == "gauntlet":
			var fmt_store = preload("res://src/MainMenu/FormatModeStore.gd")
			var diff_lbl: String = fmt_store.ai_difficulty_label()
			start_constructed_button.text = "START AI GAUNTLET (%s · Bo3)" % diff_lbl if _selected_bo3 else "START AI GAUNTLET (%s)" % diff_lbl
		elif _selected_format == "sealed":
			start_constructed_button.text = "OPEN 6-PACK SEALED RUN (Bo3)" if _selected_bo3 else "OPEN 6-PACK SEALED RUN"
		else:
			start_constructed_button.text = "SELECT DECK & START CONSTRUCTED RUN (Bo3)" if _selected_bo3 else "SELECT DECK & START CONSTRUCTED RUN"

func _refresh_view() -> void:
	_update_tabs()
	_refresh_series_toggle()
	var active_run := RunStateStore.get_active_run_for_format(_selected_format)
	var recent_run := RunStateStore.get_recent_completed_for_format(_selected_format)
	_displayed_run = active_run

	var is_draft: bool = _selected_format == "draft"
	var is_sealed: bool = _selected_format == "sealed"
	var is_gauntlet: bool = _selected_format == "gauntlet"
	var run_bo3: bool = bool(active_run.get("best_of_three", false)) if not active_run.is_empty() else false
	var base_title: String = "CONSTRUCTED TOURNAMENT RUN"
	if is_draft:
		base_title = "DRAFT TOURNAMENT RUN"
	elif is_sealed:
		base_title = "6-PACK SEALED RUN (60-CARD POOL)"
	elif is_gauntlet:
		var fmt_store = preload("res://src/MainMenu/FormatModeStore.gd")
		base_title = "AI PRACTICE GAUNTLET  ·  %s" % fmt_store.ai_difficulty_label()
	format_title_label.text = (base_title + "  ·  Bo3") if run_bo3 else base_title

	if active_run.is_empty():
		_render_empty_state(is_draft or is_sealed, recent_run)
	else:
		_render_active_run(active_run, recent_run)

func _update_tabs() -> void:
	var c_run := RunStateStore.get_active_run_for_format("constructed")
	var d_run := RunStateStore.get_active_run_for_format("draft")
	var s_run := RunStateStore.get_active_run_for_format("sealed")
	var g_run := RunStateStore.get_active_run_for_format("gauntlet")
	constructed_tab.text = "CONSTRUCTED" if c_run.is_empty() else "CONSTRUCTED · %dW–%dL" % [int(c_run["wins"]), int(c_run["losses"])]
	draft_tab.text = "DRAFT" if d_run.is_empty() else "DRAFT · %dW–%dL" % [int(d_run["wins"]), int(d_run["losses"])]
	var sealed_tab := find_child("SealedTab", true, false) as Button
	var gauntlet_tab := find_child("GauntletTab", true, false) as Button
	if is_instance_valid(sealed_tab):
		sealed_tab.text = "6-PACK SEALED" if s_run.is_empty() else "SEALED · %dW–%dL" % [int(s_run["wins"]), int(s_run["losses"])]
	if is_instance_valid(gauntlet_tab):
		gauntlet_tab.text = "AI GAUNTLET" if g_run.is_empty() else "GAUNTLET · %dW–%dL" % [int(g_run["wins"]), int(g_run["losses"])]

	var pal := O.get_active_palette()
	var accent_txt: Color = pal.get("accent_hover", COLOR_GOLD_BRIGHT)
	var muted_txt: Color = pal.get("text_secondary", COLOR_TEXT_MUTED)
	var tab_pairs: Array = [
		[constructed_tab, _selected_format == "constructed"],
		[draft_tab, _selected_format == "draft"],
		[sealed_tab, _selected_format == "sealed"],
		[gauntlet_tab, _selected_format == "gauntlet"],
	]
	for pair in tab_pairs:
		var btn: Button = pair[0] as Button
		var active: bool = bool(pair[1])
		if is_instance_valid(btn):
			btn.add_theme_stylebox_override("normal", TAB_ACTIVE if active else TAB_INACTIVE)
			btn.add_theme_stylebox_override("hover", TAB_ACTIVE if active else TAB_INACTIVE)
			btn.add_theme_color_override("font_color", accent_txt if active else muted_txt)

func _render_empty_state(is_draft: bool, recent_run: Dictionary) -> void:
	var pal := O.get_active_palette()
	var fmt_store = preload("res://src/MainMenu/FormatModeStore.gd")
	var is_sealed: bool = _selected_format == "sealed"
	var is_gauntlet: bool = _selected_format == "gauntlet"
	status_badge_label.text = fmt_store.card_format_label()
	status_badge_label.add_theme_color_override("font_color", pal.get("text_secondary", COLOR_TEXT_MUTED))
	status_badge_panel.add_theme_stylebox_override("panel", _make_pill_style(pal.get("surface_inset", Color("#15191D")), pal.get("border", COLOR_BORDER_MUTED)))

	_render_pips(0, 0)
	if is_gauntlet:
		record_summary_label.text = "Test your deck in a 7-Win / 3-Loss practice gauntlet against 15 tiered mono & Set 2 hybrid AI archetypes."
		lock_badge_label.text = "AI GAUNTLET PRACTICE  ·  INSTANT MATCHMAKING  ·  %s" % fmt_store.ai_difficulty_label()
		lock_badge_label.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
		lock_hint_label.text = "Face rotating mono-faction and Set 2 hybrid AI decks with real Bo3 sideboarding. Zero queue wait."
	elif is_sealed:
		record_summary_label.text = "Open 6 × 10-card packs (60-card pool with guaranteed 5-color & Tome collation) and build a 30–40 card deck."
		lock_badge_label.text = "6-PACK SEALED POOL  ·  REMAINING 20–30 CARDS AS SIDEBOARD"
		lock_badge_label.add_theme_color_override("font_color", COLOR_EMERALD)
		lock_hint_label.text = "Adjust your 30–40 card deck freely from your immutable 60-card Sealed pool between matches or Bo3 games."
	elif is_draft:
		record_summary_label.text = "Enter a 7-Win / 3-Loss gauntlet. Match against players with similar records."
		lock_badge_label.text = "RUN-1B DRAFT POOL RULES  ·  EDITABLE BETWEEN MATCHES"
		lock_badge_label.add_theme_color_override("font_color", COLOR_EMERALD)
		lock_hint_label.text = "Draft a 40-card pool, build a 30–40 card deck, and adjust freely from your pool between matches (Bo3 uses unused pool as sideboard)."
	else:
		record_summary_label.text = "Enter a 7-Win / 3-Loss gauntlet. Match against players with similar records."
		lock_badge_label.text = "CONSTRUCTED LOCK RULES  ·  DECK LOCKS ON ENTRY"
		lock_badge_label.add_theme_color_override("font_color", pal.get("accent", COLOR_GOLD))
		lock_hint_label.text = "Submit any legal Constructed deck (≥45 cards, ≤3 combined copies + optional 15-card # Sideboard for Bo3). Locks until 7W, 3L, or resign."

	if is_instance_valid(series_toggle_row):
		series_toggle_row.visible = true
	play_match_button.visible = false
	edit_deck_button.visible = false
	resign_button.visible = false
	start_constructed_button.visible = not is_draft or is_sealed
	open_deck_builder_button.visible = not is_draft
	start_ai_draft_button.visible = is_draft and not is_sealed
	start_pvp_draft_button.visible = is_draft and not is_sealed

	_render_recent_strip(recent_run)
	_render_deck_panel({}, is_draft)

func _render_active_run(run: Dictionary, recent_run: Dictionary) -> void:
	var is_draft := str(run.get("format", "")) == "draft"
	var is_bo3 := bool(run.get("best_of_three", false))
	var wins := int(run.get("wins", 0))
	var losses := int(run.get("losses", 0))
	var in_queue := bool(run.get("in_queue", false))
	var in_match := bool(run.get("in_match", false))
	var match_count: int = (run.get("match_ids", []) as Array).size()
	var pal := O.get_active_palette()

	if in_match:
		status_badge_label.text = "IN MATCH (Bo3)" if is_bo3 else "IN MATCH"
		status_badge_label.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
		status_badge_panel.add_theme_stylebox_override("panel", _make_pill_style(Color("#2A2212"), pal.get("accent_hover", COLOR_GOLD_BRIGHT)))
	elif in_queue:
		status_badge_label.text = "SEARCHING (Bo3)" if is_bo3 else "SEARCHING"
		status_badge_label.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
		status_badge_panel.add_theme_stylebox_override("panel", _make_pill_style(Color("#252014"), pal.get("accent", COLOR_GOLD)))
	else:
		status_badge_label.text = "ACTIVE Bo3 RUN" if is_bo3 else "ACTIVE RUN"
		status_badge_label.add_theme_color_override("font_color", COLOR_EMERALD)
		status_badge_panel.add_theme_stylebox_override("panel", _make_pill_style(Color("#13241C"), COLOR_EMERALD))

	_render_pips(wins, losses)
	var diff := wins - losses
	var diff_str := "+%d" % diff if diff >= 0 else "%d" % diff
	record_summary_label.text = "RECORD: %dW – %dL   ·   DIFFERENTIAL: %s   ·   %d MATCH%s PLAYED" % [
		wins, losses, diff_str, match_count, "" if match_count == 1 else "ES"
	]

	if is_draft:
		var pool_size := RunStateStore.count_deck_cards(run.get("draft_pool", []))
		lock_badge_label.text = "DRAFT POOL (%d CARDS)  ·  EDITABLE BETWEEN MATCHES" % pool_size
		lock_badge_label.add_theme_color_override("font_color", COLOR_EMERALD)
		lock_hint_label.text = "RUN-1B: You may adjust your 30–40 card active deck strictly from this run's 40-card drafted pool whenever not queued or in-match."
	else:
		lock_badge_label.text = "DECK LOCKED FOR ENTIRE RUN"
		lock_badge_label.add_theme_color_override("font_color", pal.get("accent", COLOR_GOLD))
		lock_hint_label.text = "Constructed decks cannot be modified once locked into a Tournament Run."

	if is_instance_valid(series_toggle_row):
		series_toggle_row.visible = false
	play_match_button.visible = true
	play_match_button.disabled = in_match
	if in_match:
		play_match_button.text = "MATCH IN PROGRESS"
	elif in_queue:
		play_match_button.text = "CANCEL QUEUE  (SEARCHING...)"
	else:
		play_match_button.text = "PLAY NEXT %sMATCH  (%dW–%dL)" % ["Bo3 " if is_bo3 else "", wins, losses]

	edit_deck_button.visible = is_draft
	edit_deck_button.disabled = in_queue or in_match or bool(run.get("deck_locked", false))

	resign_button.visible = true
	resign_button.disabled = in_match

	start_constructed_button.visible = false
	open_deck_builder_button.visible = false
	start_ai_draft_button.visible = false
	start_pvp_draft_button.visible = false

	_render_recent_strip(recent_run)
	_render_deck_panel(run, is_draft)

func _render_pips(wins: int, losses: int) -> void:
	win_counter_label.text = "%d / %d WINS" % [wins, RunStateStore.MAX_WINS]
	loss_counter_label.text = "%d / %d LOSSES" % [losses, RunStateStore.MAX_LOSSES]
	var pal := O.get_active_palette()
	var inset_bg: Color = pal.get("surface_inset", COLOR_SLATE_INSET)
	var muted_border: Color = pal.get("border", COLOR_BORDER_MUTED)

	for i in range(win_pip_panels.size()):
		var earned := i < wins
		var is_trophy := i == RunStateStore.MAX_WINS - 1
		var pip := win_pip_panels[i]
		var lbl := win_pip_labels[i]
		if earned:
			var bg := Color("#543D14") if is_trophy else Color("#3E2E13")
			var border: Color = pal.get("accent_hover", COLOR_GOLD_BRIGHT) if is_trophy else pal.get("accent", COLOR_GOLD)
			pip.add_theme_stylebox_override("panel", _make_pill_style(bg, border, 3 if is_trophy else 2))
			lbl.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
		else:
			var border := Color("#6E5931") if is_trophy else muted_border
			pip.add_theme_stylebox_override("panel", _make_pill_style(inset_bg, border, 2 if is_trophy else 1))
			lbl.add_theme_color_override("font_color", Color("#76684C") if is_trophy else Color("#586166"))

	for i in range(loss_pip_panels.size()):
		var struck := i < losses
		var pip := loss_pip_panels[i]
		var lbl := loss_pip_labels[i]
		if struck:
			pip.add_theme_stylebox_override("panel", _make_pill_style(COLOR_CRIMSON_DARK, COLOR_CRIMSON, 2))
			lbl.text = "DEFEAT %d" % (i + 1)
			lbl.add_theme_color_override("font_color", Color("#F5C8C4"))
		else:
			pip.add_theme_stylebox_override("panel", _make_pill_style(inset_bg, muted_border, 1))
			lbl.text = "STRIKE %d" % (i + 1)
			lbl.add_theme_color_override("font_color", Color("#5A6368"))

func _render_recent_strip(recent_run: Dictionary) -> void:
	if recent_run.is_empty():
		recent_summary_row.visible = false
		return
	recent_summary_row.visible = true
	var status := str(recent_run.get("status", ""))
	var tag := "TROPHY" if status == "COMPLETED_TROPHY" else "ELIMINATED" if status == "ELIMINATED" else "RESIGNED"
	recent_summary_label.text = "LAST RUN: %s  (%dW–%dL)" % [tag, int(recent_run.get("wins", 0)), int(recent_run.get("losses", 0))]

func _render_deck_panel(run: Dictionary, is_draft: bool) -> void:
	for child in deck_list_vbox.get_children():
		child.queue_free()

	if run.is_empty():
		deck_header_label.text = "DRAFT DECKLIST" if is_draft else "LOCKED DECKLIST"
		deck_meta_label.text = "NO RUN ACTIVE"
		var empty_lbl := Label.new()
		empty_lbl.text = "Draft a 40-card pool and enter a Draft Run to inspect your active deck and sideboard pool here." if is_draft else "Select a legal Constructed deck (≥45 cards) to lock it into your next 7-Win Constructed Run."
		empty_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		empty_lbl.add_theme_font_size_override("font_size", 17)
		empty_lbl.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
		deck_list_vbox.add_child(empty_lbl)
		return

	var active_lines: Array = run.get("active_deck", [])
	var pool_lines: Array = run.get("draft_pool", [])
	var sideboard_lines: Array = run.get("sideboard", [])
	var active_count := RunStateStore.count_deck_cards(active_lines)
	if is_draft:
		var pool_count := RunStateStore.count_deck_cards(pool_lines)
		deck_header_label.text = "ACTIVE DRAFT DECK"
		deck_meta_label.text = "%d ACTIVE  /  %d POOL" % [active_count, pool_count]
	else:
		var sb_count := RunStateStore.count_deck_cards(sideboard_lines)
		deck_header_label.text = "LOCKED DECKLIST"
		deck_meta_label.text = ("%d CARDS + %d SB  ·  LOCKED" % [active_count, sb_count]) if sb_count > 0 else ("%d CARDS  ·  LOCKED" % active_count)

	for line in active_lines:
		_add_deck_card_row(str(line), false)

	if is_draft and not pool_lines.is_empty():
		var unused := RunStateStore.unused_pool_lines(pool_lines, active_lines)
		if not unused.is_empty():
			var unused_total := RunStateStore.count_deck_cards(unused)
			var sb_sep := HSeparator.new()
			sb_sep.custom_minimum_size = Vector2(0, 10)
			sb_sep.add_theme_stylebox_override("separator", DIVIDER_ORNATE)
			deck_list_vbox.add_child(sb_sep)

			var sb_hdr := Label.new()
			sb_hdr.name = "SideboardHeader"
			sb_hdr.text = "SIDEBOARD / UNUSED POOL  (%d CARDS)" % unused_total
			sb_hdr.add_theme_font_override("font", TRACKED_FONT)
			sb_hdr.add_theme_font_size_override("font_size", 15)
			sb_hdr.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
			deck_list_vbox.add_child(sb_hdr)

			for line in unused:
				_add_deck_card_row(str(line), true)
	elif not is_draft and not sideboard_lines.is_empty():
		var sb_total := RunStateStore.count_deck_cards(sideboard_lines)
		var sb_sep := HSeparator.new()
		sb_sep.custom_minimum_size = Vector2(0, 10)
		sb_sep.add_theme_stylebox_override("separator", DIVIDER_ORNATE)
		deck_list_vbox.add_child(sb_sep)

		var sb_hdr := Label.new()
		sb_hdr.name = "SideboardHeader"
		sb_hdr.text = "LOCKED SIDEBOARD  (%d CARDS)" % sb_total
		sb_hdr.add_theme_font_override("font", TRACKED_FONT)
		sb_hdr.add_theme_font_size_override("font_size", 15)
		sb_hdr.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
		deck_list_vbox.add_child(sb_hdr)

		for line in sideboard_lines:
			_add_deck_card_row(str(line), true)

func _add_deck_card_row(line: String, muted: bool) -> void:
	var parts := line.split(";", false, 1)
	if parts.size() != 2:
		return
	var qty := maxi(1, int(parts[0]))
	var card_key := parts[1]
	var meta := RunStateStore.resolve_card_meta(card_key)
	var color_code := str(meta.get("color", "C"))
	var accent: Color = FACTION_ACCENTS.get(color_code, FACTION_ACCENTS["C"])

	var panel := PanelContainer.new()
	panel.custom_minimum_size = Vector2(0, 38)
	var tm := preload("res://src/Themes/ThemeManager.gd")
	var tint := Color.WHITE.lerp(accent, 0.16 if muted else 0.28)
	if muted:
		tint = tint.darkened(0.18)
	panel.add_theme_stylebox_override("panel", tm.make_textured_pill(tint, 10.0, 5.0))
	deck_list_vbox.add_child(panel)

	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 10)
	panel.add_child(row)

	var qty_lbl := Label.new()
	qty_lbl.text = "%dx" % qty
	qty_lbl.custom_minimum_size = Vector2(30, 0)
	qty_lbl.add_theme_font_override("font", TRACKED_FONT)
	qty_lbl.add_theme_font_size_override("font_size", 16)
	qty_lbl.add_theme_color_override("font_color", COLOR_TEXT_MUTED if muted else COLOR_GOLD)
	row.add_child(qty_lbl)

	var name_lbl := Label.new()
	name_lbl.text = str(meta.get("name", card_key))
	name_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	name_lbl.clip_text = true
	name_lbl.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	name_lbl.add_theme_font_size_override("font_size", 16)
	name_lbl.add_theme_color_override("font_color", COLOR_TEXT_MUTED if muted else COLOR_TEXT_PRIMARY)
	row.add_child(name_lbl)

	var cost_str := str(meta.get("cost", ""))
	if not cost_str.is_empty():
		var cost_lbl := Label.new()
		cost_lbl.text = cost_str
		cost_lbl.add_theme_font_override("font", TRACKED_FONT)
		cost_lbl.add_theme_font_size_override("font_size", 17)
		cost_lbl.add_theme_color_override("font_color", Color("#F3DFA8") if not muted else accent)
		row.add_child(cost_lbl)

	var DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
	panel.mouse_filter = Control.MOUSE_FILTER_STOP
	DeckRowPreviewHelper.attach(panel, card_key, true, true)

## Opens the Trophy / Elimination / Resigned completion summary modal.
func show_completion_modal(run: Dictionary) -> void:
	if run.is_empty():
		return
	var status := str(run.get("status", ""))
	var is_draft := str(run.get("format", "")) == "draft"
	var wins := int(run.get("wins", 0))
	var losses := int(run.get("losses", 0))
	var match_count: int = (run.get("match_ids", []) as Array).size()

	completion_format_label.text = "DRAFT TOURNAMENT RUN" if is_draft else "CONSTRUCTED TOURNAMENT RUN"
	completion_record_label.text = "%d WIN%s   —   %d LOSS%s" % [
		wins, "" if wins == 1 else "S",
		losses, "" if losses == 1 else "ES",
	]

	match status:
		"COMPLETED_TROPHY":
			if is_instance_valid(completion_crest_rect):
				completion_crest_rect.texture = RUN_TROPHY_CREST
				completion_crest_rect.modulate = Color.WHITE
			completion_emblem_label.text = "VII  ·  TOURNAMENT TROPHY"
			completion_emblem_label.add_theme_color_override("font_color", COLOR_GOLD)
			completion_title_label.text = "TROPHY CLAIMED"
			completion_title_label.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT)
			completion_detail_label.text = "Seven victories secured across %d matches. The run concludes in triumph." % maxi(wins + losses, match_count)
			SFX.play(&"tournament_trophy")
		"ELIMINATED":
			if is_instance_valid(completion_crest_rect):
				completion_crest_rect.texture = RUN_ELIMINATED_CREST
				completion_crest_rect.modulate = Color.WHITE
			completion_emblem_label.text = "III STRIKES  ·  ELIMINATION"
			completion_emblem_label.add_theme_color_override("font_color", COLOR_CRIMSON)
			completion_title_label.text = "RUN ELIMINATED"
			completion_title_label.add_theme_color_override("font_color", COLOR_CRIMSON)
			completion_detail_label.text = "Third defeat suffered after %d matches. Review your list and enter anew." % maxi(wins + losses, match_count)
			SFX.play(&"defeat")
		_:
			if is_instance_valid(completion_crest_rect):
				completion_crest_rect.texture = RUN_ELIMINATED_CREST
				completion_crest_rect.modulate = Color(0.76, 0.78, 0.80, 0.85)
			completion_emblem_label.text = "VOLUNTARY WITHDRAWAL"
			completion_emblem_label.add_theme_color_override("font_color", COLOR_TEXT_MUTED)
			completion_title_label.text = "RUN RESIGNED"
			completion_title_label.add_theme_color_override("font_color", COLOR_TEXT_PRIMARY)
			completion_detail_label.text = "Run closed voluntarily at %dW–%dL after %d matches." % [wins, losses, maxi(wins + losses, match_count)]

	for child in completion_pips_host.get_children():
		child.queue_free()
	for i in range(RunStateStore.MAX_WINS):
		var p := PanelContainer.new()
		p.custom_minimum_size = Vector2(44, 38)
		var earned := i < wins
		p.add_theme_stylebox_override("panel", _make_pill_style(
			Color("#4A3714") if earned else COLOR_SLATE_INSET,
			COLOR_GOLD_BRIGHT if earned else COLOR_BORDER_MUTED,
			2 if earned else 1))
		var l := Label.new()
		l.text = WIN_NUMERALS[i]
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		l.add_theme_font_override("font", NAV_FONT)
		l.add_theme_font_size_override("font_size", 16)
		l.add_theme_color_override("font_color", COLOR_GOLD_BRIGHT if earned else Color("#586166"))
		p.add_child(l)
		completion_pips_host.add_child(p)

	var gap := Control.new()
	gap.custom_minimum_size = Vector2(14, 0)
	completion_pips_host.add_child(gap)

	for i in range(RunStateStore.MAX_LOSSES):
		var p := PanelContainer.new()
		p.custom_minimum_size = Vector2(38, 38)
		var struck := i < losses
		p.add_theme_stylebox_override("panel", _make_pill_style(
			COLOR_CRIMSON_DARK if struck else COLOR_SLATE_INSET,
			COLOR_CRIMSON if struck else COLOR_BORDER_MUTED,
			2 if struck else 1))
		var l := Label.new()
		l.text = "X" if struck else "·"
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		l.add_theme_font_override("font", NAV_FONT)
		l.add_theme_font_size_override("font_size", 18)
		l.add_theme_color_override("font_color", Color("#F5C8C4") if struck else Color("#586166"))
		p.add_child(l)
		completion_pips_host.add_child(p)

	completion_overlay.show()
	MotionTokens.animate_modal_open(self, completion_dimmer, completion_panel, 0.18)

# ── Button Handlers ─────────────────────────────────────────────────────────

func _on_back_pressed() -> void:
	SFX.play(&"ui_confirm")
	RunStateStore.set_draft_for_tournament_run(false)
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func _on_play_match_pressed() -> void:
	if _displayed_run.is_empty():
		return
	SFX.play(&"ui_confirm")
	var run_id := str(_displayed_run.get("run_id", ""))
	if bool(_displayed_run.get("in_queue", false)):
		if is_instance_valid(_socket):
			_socket.cancel_run_queue(run_id)
		return
	var is_draft := _selected_format == "draft"
	var is_bo3 := bool(_displayed_run.get("best_of_three", false))
	RunStateStore.set_pending_run_match_id(run_id)
	RunStateStore.set_preferred_tab(_selected_format)
	if is_draft:
		GS.queue_type = GS.Types.GameType.P2_BO3_DRAFT_GAME if is_bo3 else GS.Types.GameType.P2_DRAFT_GAME
	else:
		GS.queue_type = GS.Types.GameType.BO3_CONSTRUCTED if is_bo3 else GS.Types.GameType.BO1_CONSTRUCTED
	var active_lines: Array = _displayed_run.get("active_deck", []).duplicate()
	GS.game_decklist = active_lines
	if is_bo3:
		var sb_lines: Array = RunStateStore.unused_pool_lines(_displayed_run.get("draft_pool", []), active_lines) if is_draft else _displayed_run.get("sideboard", []).duplicate()
		Bo3StateStore.set_game_sideboard(sb_lines)
		Bo3StateStore.set_registered_decks(active_lines, sb_lines)
	else:
		Bo3StateStore.set_game_sideboard([])
	get_tree().change_scene_to_file("res://src/GameBoard/GameBoard.tscn")

func _on_edit_deck_pressed() -> void:
	if _displayed_run.is_empty() or str(_displayed_run.get("format", "")) != "draft":
		return
	if bool(_displayed_run.get("in_queue", false)) or bool(_displayed_run.get("in_match", false)):
		_set_feedback("Cannot edit Draft Run deck while queued or in a live match.", true)
		return
	SFX.play(&"ui_confirm")
	RunStateStore.begin_draft_run_edit(_displayed_run)
	RunStateStore.set_preferred_tab("draft")
	get_tree().change_scene_to_file("res://src/DeckBuilder/DeckBuilder.tscn")

func _on_resign_pressed() -> void:
	if _displayed_run.is_empty():
		return
	SFX.play(&"ui_confirm")
	resign_message_label.text = "Resigning closes this %s Run permanently at %dW–%dL. Continue?" % [
		"Draft" if _selected_format == "draft" else "Constructed",
		int(_displayed_run.get("wins", 0)),
		int(_displayed_run.get("losses", 0)),
	]
	resign_overlay.show()
	MotionTokens.animate_modal_open(self, resign_dimmer, resign_panel, 0.16)

func _on_confirm_resign_pressed() -> void:
	resign_overlay.hide()
	if _displayed_run.is_empty():
		return
	var run_id := str(_displayed_run.get("run_id", ""))
	if is_instance_valid(_socket):
		_socket.resign_run(run_id)

func _on_start_constructed_pressed() -> void:
	SFX.play(&"ui_confirm")
	if _selected_format == "sealed":
		if is_instance_valid(_socket) and _socket.has_method("start_sealed_run"):
			_set_feedback("Opening 6-Pack Sealed pool & starting %srun..." % ("Bo3 " if _selected_bo3 else ""), false)
			_socket.start_sealed_run("", [], _selected_bo3, false)
		return
	if not is_instance_valid(deck_select_overlay):
		return
	var is_gauntlet: bool = _selected_format == "gauntlet"
	deck_select_overlay.open_picker({
		"title": "CHOOSE AI GAUNTLET DECK" if is_gauntlet else "CHOOSE CONSTRUCTED RUN DECK",
		"subtitle": ("AI Practice Gauntlet · Best-of-3" if _selected_bo3 else "7-Win AI Practice Gauntlet · Instant AI Opponents") if is_gauntlet else ("Best-of-3 Run · 45+ Main · Up to 15 Sideboard" if _selected_bo3 else "7-Win Constructed Run · 45+ Card Deck"),
		"require_legal": true,
		"show_edit_action": true,
	})

func _on_deck_summary_selected(deck_summary: Dictionary) -> void:
	var lines: Array = deck_summary.get("lines", [])
	var sideboard_lines: Array = deck_summary.get("sideboard_lines", [])
	_submit_constructed_run_deck(lines, sideboard_lines)

func _on_runs_deck_edit_requested(deck_summary: Dictionary) -> void:
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	RunStateStore.clear_draft_run_edit()
	GS.set_meta("pending_edit_deck_summary", deck_summary.duplicate(true))
	get_tree().call_deferred("change_scene_to_file", "res://src/DeckBuilder/DeckBuilder.tscn")

func _on_deck_file_selected(path: String) -> void:
	var result = DeckSideboardFile.read_deck_file(path)
	if result.has("error"):
		_set_feedback(str(result.error), true)
		return
	_submit_constructed_run_deck(result.get("lines", []), result.get("sideboard_lines", []))

func _submit_constructed_run_deck(lines: Array, sideboard_lines: Array) -> void:
	var total := RunStateStore.count_deck_cards(lines)
	if total < 45:
		_set_feedback("Constructed Runs require at least 45 cards (selected deck has %d)." % total, true)
		return
	var sb_total := RunStateStore.count_deck_cards(sideboard_lines)
	if sb_total > Bo3StateStore.CONSTRUCTED_MAX_SIDEBOARD:
		_set_feedback("Constructed sideboard may contain at most %d cards (selected deck has %d)." % [Bo3StateStore.CONSTRUCTED_MAX_SIDEBOARD, sb_total], true)
		return
	if is_instance_valid(_socket):
		var is_gauntlet: bool = _selected_format == "gauntlet"
		if is_gauntlet and _socket.has_method("start_ai_gauntlet_run"):
			_set_feedback("Starting AI Practice Gauntlet (%s)..." % ("Bo3" if _selected_bo3 else "Bo1"), false)
			_socket.start_ai_gauntlet_run(lines, sideboard_lines, _selected_bo3)
		else:
			_set_feedback("Locking Constructed deck & starting %srun..." % ("Bo3 " if _selected_bo3 else ""), false)
			_socket.start_constructed_run(lines, sideboard_lines, _selected_bo3)

func _on_open_deck_builder_pressed() -> void:
	SFX.play(&"ui_confirm")
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	RunStateStore.clear_draft_run_edit()
	get_tree().change_scene_to_file("res://src/DeckBuilder/DeckBuilder.tscn")

func _on_start_draft_pressed(vs_ai: bool) -> void:
	SFX.play(&"ui_confirm")
	RunStateStore.set_draft_for_tournament_run(true)
	RunStateStore.set_preferred_tab("draft")
	GS.queue_type = GS.Types.GameType.AI_DRAFT if vs_ai else GS.Types.GameType.P2_DRAFT
	get_tree().change_scene_to_file("res://src/Draft/Draft.tscn")

func _on_view_recent_pressed() -> void:
	var recent := RunStateStore.get_recent_completed_for_format(_selected_format)
	if not recent.is_empty():
		show_completion_modal(recent)

func _on_modal_new_run_pressed() -> void:
	completion_overlay.hide()
	if _selected_format == "draft":
		_on_start_draft_pressed(true)
	else:
		_on_start_constructed_pressed()

func _unhandled_key_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
		if is_instance_valid(resign_overlay) and resign_overlay.visible:
			resign_overlay.hide()
		elif is_instance_valid(completion_overlay) and completion_overlay.visible:
			completion_overlay.hide()
		else:
			_on_back_pressed()
