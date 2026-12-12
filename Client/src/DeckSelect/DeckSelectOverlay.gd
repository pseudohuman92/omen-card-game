extends CanvasLayer
## Dedicated In-Game Deck Selection Screen (OMEN-DECK-UX-001).
## Replaces system/Godot FileDialog pickers across MainMenu, DeckBuilder,
## TournamentRuns, and PrivateLobbyPanel with a Dark Low Fantasy PNG 9-patch
## visual deck library supporting local saved decks (user://decks/), bundled
## starter/example decks (res://decks/*.deck), cloud-deck provider hooks,
## faction/search filtering, and Web/mobile-safe clipboard import/export.

const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const MODAL_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const CARD_SLOT_STYLE = preload("res://assets/ui/kit/styles/ui_panel_card_slot.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

signal deck_selected(deck_summary: Dictionary)
signal deck_edit_requested(deck_summary: Dictionary)
signal picker_cancelled()

var _all_decks: Array[Dictionary] = []
var _filtered_decks: Array[Dictionary] = []
var _source_filter: String = "all"
var _faction_filters: Dictionary = {}
var _search_query: String = ""
var _require_legal: bool = true
var _show_edit_action: bool = true
var _allow_manage: bool = true
var _open_options: Dictionary = {}

var _root: Control
var dimmer: ColorRect
var modal_panel: PanelContainer
var title_label: Label
var subtitle_label: Label
var search_input: LineEdit
var source_buttons: Dictionary = {}
var faction_buttons: Dictionary = {}
var deck_grid: GridContainer
var deck_scroll: ScrollContainer
var empty_label: Label
var feedback_label: Label
var count_label: Label
var import_drawer: PanelContainer
var import_text_edit: TextEdit
var import_error_label: Label
var import_toggle_btn: Button

func _ready() -> void:
	name = "DeckSelectOverlay"
	layer = 110
	visible = false
	_build_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	if get_viewport() != null and not get_viewport().size_changed.is_connected(_fit_to_viewport):
		get_viewport().size_changed.connect(_fit_to_viewport)
	_on_theme_changed()
	_fit_to_viewport()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	if get_viewport() != null and get_viewport().size_changed.is_connected(_fit_to_viewport):
		get_viewport().size_changed.disconnect(_fit_to_viewport)

func _on_theme_changed(_theme_id: String = "") -> void:
	if is_instance_valid(_root):
		O.apply_current_theme(_root)
	var active_theme := O.get_active_theme()
	var pal := O.get_active_palette()
	if is_instance_valid(modal_panel) and active_theme.has_stylebox("panel", "ModalPanel"):
		modal_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ModalPanel"))
	if is_instance_valid(dimmer):
		var veil: Color = pal.get("veil_color", Color(0.016, 0.020, 0.026, 0.88))
		dimmer.color = Color(veil.r, veil.g, veil.b, maxf(0.84, veil.a))
	if is_instance_valid(import_drawer) and active_theme.has_stylebox("panel", "InsetPanel"):
		import_drawer.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "InsetPanel"))

func _fit_to_viewport() -> void:
	if not is_instance_valid(modal_panel) or get_viewport() == null:
		return
	var vp := get_viewport().get_visible_rect().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var max_w := maxf(640.0, vp.x - float(safe["left"]) - float(safe["right"]) - 64.0)
	var max_h := maxf(500.0, vp.y - float(safe["top"]) - float(safe["bottom"]) - 48.0)
	var panel_w := minf(1320.0, max_w)
	var panel_h := minf(860.0, max_h)
	modal_panel.custom_minimum_size = Vector2(panel_w, panel_h)
	if is_instance_valid(deck_grid):
		deck_grid.columns = 3 if panel_w >= 1060.0 else (2 if panel_w >= 720.0 else 1)

func _build_ui() -> void:
	_root = Control.new()
	_root.name = "DeckSelectRoot"
	_root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_root.theme = O.get_active_theme()
	add_child(_root)

	dimmer = ColorRect.new()
	dimmer.name = "DeckSelectDimmer"
	dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dimmer.color = Color(0.016, 0.020, 0.026, 0.88)
	dimmer.gui_input.connect(_on_dimmer_input)
	_root.add_child(dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_root.add_child(center)

	modal_panel = PanelContainer.new()
	modal_panel.name = "DeckSelectModalPanel"
	modal_panel.custom_minimum_size = Vector2(1260, 820)
	modal_panel.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
	center.add_child(modal_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 26)
	margin.add_theme_constant_override("margin_top", 20)
	margin.add_theme_constant_override("margin_right", 26)
	margin.add_theme_constant_override("margin_bottom", 20)
	modal_panel.add_child(margin)

	var root_vbox := VBoxContainer.new()
	root_vbox.add_theme_constant_override("separation", 12)
	margin.add_child(root_vbox)

	# ── Header ──────────────────────────────────────────────────────────────
	var header_row := HBoxContainer.new()
	header_row.add_theme_constant_override("separation", 12)
	root_vbox.add_child(header_row)

	var title_box := VBoxContainer.new()
	title_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_box.add_theme_constant_override("separation", 2)
	header_row.add_child(title_box)

	title_label = Label.new()
	title_label.name = "DeckSelectTitle"
	title_label.text = "SELECT DECK"
	title_label.add_theme_font_override("font", NAV_FONT)
	title_label.add_theme_font_size_override("font_size", 30)
	title_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	title_box.add_child(title_label)

	subtitle_label = Label.new()
	subtitle_label.name = "DeckSelectSubtitle"
	subtitle_label.text = "Constructed · 45+ Main Deck · Up to 15 Sideboard"
	subtitle_label.add_theme_font_override("font", BODY_FONT)
	subtitle_label.add_theme_font_size_override("font_size", 16)
	subtitle_label.add_theme_color_override("font_color", Color("#AEB4B2"))
	title_box.add_child(subtitle_label)

	import_toggle_btn = Button.new()
	import_toggle_btn.name = "ImportClipboardToggleButton"
	import_toggle_btn.text = "IMPORT DECKLIST"
	import_toggle_btn.theme_type_variation = &"GhostButton"
	import_toggle_btn.custom_minimum_size = Vector2(180, 44)
	import_toggle_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	import_toggle_btn.pressed.connect(_toggle_import_drawer)
	header_row.add_child(import_toggle_btn)

	var close_btn := Button.new()
	close_btn.name = "CloseDeckSelectButton"
	close_btn.text = "✕"
	close_btn.theme_type_variation = &"GhostButton"
	close_btn.custom_minimum_size = Vector2(44, 44)
	close_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	close_btn.pressed.connect(cancel_picker)
	header_row.add_child(close_btn)

	# ── Filter Toolbar (Source tabs + Search + Faction pills) ───────────────
	var toolbar := HBoxContainer.new()
	toolbar.name = "DeckSelectToolbar"
	toolbar.add_theme_constant_override("separation", 10)
	root_vbox.add_child(toolbar)

	var source_row := HBoxContainer.new()
	source_row.add_theme_constant_override("separation", 6)
	toolbar.add_child(source_row)
	for tab_info in [
		{"key": "all", "label": "ALL"},
		{"key": "local", "label": "MY DECKS"},
		{"key": "bundled", "label": "STARTERS"},
		{"key": "cloud", "label": "CLOUD"},
	]:
		var btn := Button.new()
		btn.name = "SourceTab_" + str(tab_info["key"])
		btn.text = str(tab_info["label"])
		btn.custom_minimum_size = Vector2(92, 44)
		btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		btn.add_theme_font_override("font", NAV_FONT)
		btn.add_theme_font_size_override("font_size", 15)
		var key_str: String = str(tab_info["key"])
		btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			set_source_filter(key_str)
		)
		source_row.add_child(btn)
		source_buttons[key_str] = btn

	search_input = LineEdit.new()
	search_input.name = "DeckSearchInput"
	search_input.placeholder_text = "Search decks or factions..."
	search_input.clear_button_enabled = true
	search_input.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	search_input.custom_minimum_size = Vector2(200, 44)
	search_input.text_changed.connect(func(new_text: String):
		_search_query = new_text.strip_edges().to_lower()
		_render_grid()
	)
	toolbar.add_child(search_input)

	var faction_row := HBoxContainer.new()
	faction_row.name = "FactionFilterRow"
	faction_row.add_theme_constant_override("separation", 6)
	toolbar.add_child(faction_row)
	for code in DeckCatalog.COLOR_ORDER:
		var fbtn := Button.new()
		fbtn.name = "FactionFilter_" + code
		fbtn.toggle_mode = true
		fbtn.custom_minimum_size = Vector2(44, 44)
		fbtn.theme_type_variation = &"GhostButton"
		fbtn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		fbtn.tooltip_text = str(DeckCatalog.FACTION_NAMES.get(code, code))
		var icon_path: String = str(CS.text_icons.get("{%s}" % code, ""))
		if not icon_path.is_empty() and ResourceLoader.exists(icon_path):
			fbtn.icon = load(icon_path)
			fbtn.expand_icon = true
			fbtn.icon_alignment = HORIZONTAL_ALIGNMENT_CENTER
		else:
			fbtn.text = code
		var code_str: String = str(code)
		fbtn.toggled.connect(func(pressed: bool):
			SFX.play(&"ui_confirm")
			if pressed:
				_faction_filters[code_str] = true
			else:
				_faction_filters.erase(code_str)
			_update_faction_button_visuals()
			_render_grid()
		)
		faction_row.add_child(fbtn)
		faction_buttons[code_str] = fbtn

	# ── Web/Mobile-Safe Clipboard Import Drawer ─────────────────────────────
	import_drawer = PanelContainer.new()
	import_drawer.name = "ClipboardImportDrawer"
	import_drawer.visible = false
	import_drawer.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	root_vbox.add_child(import_drawer)

	var imp_margin := MarginContainer.new()
	imp_margin.add_theme_constant_override("margin_left", 14)
	imp_margin.add_theme_constant_override("margin_top", 10)
	imp_margin.add_theme_constant_override("margin_right", 14)
	imp_margin.add_theme_constant_override("margin_bottom", 10)
	import_drawer.add_child(imp_margin)

	var imp_vbox := VBoxContainer.new()
	imp_vbox.add_theme_constant_override("separation", 8)
	imp_margin.add_child(imp_vbox)

	var imp_hint := Label.new()
	imp_hint.text = "Paste a decklist (`# Deck Name`, `3;base.ShockRaiders`, optional `# Sideboard`) — works on Web, Desktop & Mobile."
	imp_hint.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	imp_hint.add_theme_font_override("font", BODY_FONT)
	imp_hint.add_theme_font_size_override("font_size", 15)
	imp_hint.add_theme_color_override("font_color", Color("#AEB4B2"))
	imp_vbox.add_child(imp_hint)

	import_text_edit = TextEdit.new()
	import_text_edit.name = "ClipboardImportTextEdit"
	import_text_edit.custom_minimum_size = Vector2(0, 120)
	import_text_edit.placeholder_text = "# My Deck\n3;base.UrbanWarfareManual\n3;base.ShockRaiders\n# Sideboard\n3;base.ScorchedEarth"
	import_text_edit.add_theme_font_override("font", BODY_FONT)
	import_text_edit.add_theme_font_size_override("font_size", 15)
	imp_vbox.add_child(import_text_edit)

	import_error_label = Label.new()
	import_error_label.name = "ClipboardImportError"
	import_error_label.visible = false
	import_error_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	import_error_label.add_theme_font_override("font", BODY_FONT)
	import_error_label.add_theme_font_size_override("font_size", 15)
	import_error_label.add_theme_color_override("font_color", Color("#E07870"))
	imp_vbox.add_child(import_error_label)

	var imp_btn_row := HBoxContainer.new()
	imp_btn_row.add_theme_constant_override("separation", 8)
	imp_vbox.add_child(imp_btn_row)

	var paste_btn := Button.new()
	paste_btn.name = "ClipboardPasteButton"
	paste_btn.text = "PASTE CLIPBOARD"
	paste_btn.theme_type_variation = &"GhostButton"
	paste_btn.custom_minimum_size = Vector2(160, 44)
	paste_btn.pressed.connect(func():
		import_text_edit.text = DisplayServer.clipboard_get()
		SFX.play(&"ui_confirm")
	)
	imp_btn_row.add_child(paste_btn)

	var save_imp_btn := Button.new()
	save_imp_btn.name = "ClipboardSaveImportButton"
	save_imp_btn.text = "SAVE TO MY DECKS"
	save_imp_btn.theme_type_variation = &"PrimaryButton"
	save_imp_btn.custom_minimum_size = Vector2(180, 44)
	save_imp_btn.pressed.connect(func(): _execute_clipboard_import(false))
	imp_btn_row.add_child(save_imp_btn)

	var select_imp_btn := Button.new()
	select_imp_btn.name = "ClipboardImportAndSelectButton"
	select_imp_btn.text = "IMPORT & SELECT"
	select_imp_btn.theme_type_variation = &"PrimaryButton"
	select_imp_btn.custom_minimum_size = Vector2(170, 44)
	select_imp_btn.pressed.connect(func(): _execute_clipboard_import(true))
	imp_btn_row.add_child(select_imp_btn)

	# ── Deck Cards Grid ─────────────────────────────────────────────────────
	var grid_panel := PanelContainer.new()
	grid_panel.name = "DeckGridPanel"
	grid_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	grid_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	grid_panel.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	root_vbox.add_child(grid_panel)

	var grid_margin := MarginContainer.new()
	grid_margin.add_theme_constant_override("margin_left", 14)
	grid_margin.add_theme_constant_override("margin_top", 14)
	grid_margin.add_theme_constant_override("margin_right", 14)
	grid_margin.add_theme_constant_override("margin_bottom", 14)
	grid_panel.add_child(grid_margin)

	var grid_stack := VBoxContainer.new()
	grid_stack.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	grid_stack.size_flags_vertical = Control.SIZE_EXPAND_FILL
	grid_margin.add_child(grid_stack)

	empty_label = Label.new()
	empty_label.name = "DeckSelectEmptyLabel"
	empty_label.visible = false
	empty_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	empty_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	empty_label.size_flags_vertical = Control.SIZE_EXPAND_FILL
	empty_label.add_theme_font_override("font", BODY_FONT)
	empty_label.add_theme_font_size_override("font_size", 18)
	empty_label.add_theme_color_override("font_color", Color("#9EA6A8"))
	grid_stack.add_child(empty_label)

	deck_scroll = ScrollContainer.new()
	deck_scroll.name = "DeckSelectScroll"
	deck_scroll.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	deck_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	grid_stack.add_child(deck_scroll)
	TouchInput.attach_touch_scroll(deck_scroll)

	deck_grid = GridContainer.new()
	deck_grid.name = "DeckCardGrid"
	deck_grid.columns = 3
	deck_grid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_grid.add_theme_constant_override("h_separation", 14)
	deck_grid.add_theme_constant_override("v_separation", 14)
	deck_scroll.add_child(deck_grid)

	# ── Footer ──────────────────────────────────────────────────────────────
	var footer := HBoxContainer.new()
	footer.add_theme_constant_override("separation", 12)
	root_vbox.add_child(footer)

	feedback_label = Label.new()
	feedback_label.name = "DeckSelectFeedback"
	feedback_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	feedback_label.clip_text = true
	feedback_label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	feedback_label.add_theme_font_override("font", BODY_FONT)
	feedback_label.add_theme_font_size_override("font_size", 16)
	feedback_label.add_theme_color_override("font_color", Color("#C8A24B"))
	footer.add_child(feedback_label)

	count_label = Label.new()
	count_label.name = "DeckSelectCountLabel"
	count_label.add_theme_font_override("font", NAV_FONT)
	count_label.add_theme_font_size_override("font_size", 16)
	count_label.add_theme_color_override("font_color", Color("#AEB4B2"))
	footer.add_child(count_label)

	var cancel_btn := Button.new()
	cancel_btn.name = "CancelDeckSelectButton"
	cancel_btn.text = "CANCEL"
	cancel_btn.theme_type_variation = &"GhostButton"
	cancel_btn.custom_minimum_size = Vector2(130, 44)
	cancel_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	cancel_btn.pressed.connect(cancel_picker)
	footer.add_child(cancel_btn)

func open_picker(options: Dictionary = {}) -> void:
	_open_options = options.duplicate(true)
	_require_legal = bool(options.get("require_legal", true))
	_show_edit_action = bool(options.get("show_edit_action", true))
	_allow_manage = bool(options.get("allow_manage", true))
	if is_instance_valid(title_label):
		title_label.text = str(options.get("title", "SELECT DECK")).to_upper()
	if is_instance_valid(subtitle_label):
		subtitle_label.text = str(options.get("subtitle", "Constructed · 45+ Main Deck · Up to 15 Sideboard"))
	if is_instance_valid(import_drawer):
		import_drawer.visible = false
	if is_instance_valid(import_error_label):
		import_error_label.visible = false
	_set_feedback("", false)
	_fit_to_viewport()
	refresh_decks()
	visible = true
	MotionTokens.animate_modal_open(self, dimmer, modal_panel, 0.16)

func close_picker() -> void:
	visible = false

func cancel_picker() -> void:
	SFX.play(&"ui_cancel")
	visible = false
	picker_cancelled.emit()

func refresh_decks() -> void:
	_all_decks = DeckCatalog.list_all_decks()
	_update_source_button_visuals()
	_update_faction_button_visuals()
	_render_grid()

func set_source_filter(source: String) -> void:
	_source_filter = source
	_update_source_button_visuals()
	_render_grid()

func set_search_query(query: String) -> void:
	_search_query = query.strip_edges().to_lower()
	if is_instance_valid(search_input) and search_input.text != query:
		search_input.text = query
	_render_grid()

func toggle_faction_filter(code: String, enabled: bool) -> void:
	if enabled:
		_faction_filters[code] = true
	else:
		_faction_filters.erase(code)
	if faction_buttons.has(code) and is_instance_valid(faction_buttons[code]):
		(faction_buttons[code] as Button).set_pressed_no_signal(enabled)
	_update_faction_button_visuals()
	_render_grid()

func get_visible_decks() -> Array[Dictionary]:
	return _filtered_decks.duplicate()

func _update_source_button_visuals() -> void:
	for k in source_buttons.keys():
		var btn: Button = source_buttons[k]
		if is_instance_valid(btn):
			btn.theme_type_variation = &"PrimaryButton" if k == _source_filter else &"GhostButton"

func _update_faction_button_visuals() -> void:
	for code in faction_buttons.keys():
		var btn: Button = faction_buttons[code]
		if is_instance_valid(btn):
			var active: bool = _faction_filters.has(code)
			btn.theme_type_variation = &"PrimaryButton" if active else &"GhostButton"
			btn.modulate = Color.WHITE if (active or _faction_filters.is_empty()) else Color(0.65, 0.68, 0.72, 0.8)

func _matches_filters(deck: Dictionary) -> bool:
	var src: String = str(deck.get("source", ""))
	if _source_filter != "all" and src != _source_filter:
		return false
	if not _faction_filters.is_empty():
		var deck_colors: Array = deck.get("colors", [])
		for req_code in _faction_filters.keys():
			if not deck_colors.has(req_code):
				return false
	if not _search_query.is_empty():
		var hay := (str(deck.get("name", "")) + " " + str(deck.get("archetype_hint", "")) + " " + str(deck.get("legality_label", ""))).to_lower()
		if not hay.contains(_search_query):
			return false
	return true

func _render_grid() -> void:
	if not is_instance_valid(deck_grid):
		return
	for child in deck_grid.get_children():
		deck_grid.remove_child(child)
		child.queue_free()
	_filtered_decks.clear()
	for deck in _all_decks:
		if _matches_filters(deck):
			_filtered_decks.append(deck)
	if is_instance_valid(count_label):
		count_label.text = "%d / %d DECKS" % [_filtered_decks.size(), _all_decks.size()]
	if is_instance_valid(empty_label) and is_instance_valid(deck_scroll):
		var is_empty := _filtered_decks.is_empty()
		empty_label.visible = is_empty
		deck_scroll.visible = not is_empty
		if is_empty:
			if _source_filter == "cloud" and not DeckCatalog.has_cloud_deck_provider():
				empty_label.text = "Cloud deck sync will appear here once signed in with cloud sync enabled."
			elif _source_filter == "local":
				empty_label.text = "No saved decks yet. Duplicate a Starter deck, build one in DeckBuilder, or Import from Clipboard."
			else:
				empty_label.text = "No decks match your search or faction filters."
			return
	for deck in _filtered_decks:
		deck_grid.add_child(_make_deck_card(deck))

func _make_deck_card(deck: Dictionary) -> PanelContainer:
	var colors: Array = deck.get("colors", ["C"])
	var primary_code: String = str(colors[0]) if not colors.is_empty() else "C"
	var accent: Color = DeckCatalog.FACTION_ACCENTS.get(primary_code, DeckCatalog.FACTION_ACCENTS["C"])
	var secondary_accent: Color = DeckCatalog.FACTION_ACCENTS.get(str(colors[1]), accent) if colors.size() > 1 else accent

	var card := PanelContainer.new()
	card.name = "DeckCard_" + str(deck.get("name", "Deck")).validate_filename().replace(" ", "_")
	card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	card.custom_minimum_size = Vector2(320, 188)
	card.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color.WHITE.lerp(accent, 0.16), 12.0, 10.0))

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 8)
	card.add_child(vbox)

	# Top faction color banner strip (split bar for dual-faction decks)
	var banner := HBoxContainer.new()
	banner.custom_minimum_size = Vector2(0, 6)
	banner.add_theme_constant_override("separation", 0)
	vbox.add_child(banner)
	var left_bar := ColorRect.new()
	left_bar.color = accent
	left_bar.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	left_bar.custom_minimum_size = Vector2(0, 6)
	banner.add_child(left_bar)
	if colors.size() > 1:
		var right_bar := ColorRect.new()
		right_bar.color = secondary_accent
		right_bar.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		right_bar.custom_minimum_size = Vector2(0, 6)
		banner.add_child(right_bar)

	# Title + Source badge
	var top_row := HBoxContainer.new()
	top_row.add_theme_constant_override("separation", 8)
	vbox.add_child(top_row)

	var name_lbl := Label.new()
	name_lbl.text = str(deck.get("name", "Unnamed Deck"))
	name_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	name_lbl.clip_text = true
	name_lbl.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	name_lbl.add_theme_font_override("font", NAV_FONT)
	name_lbl.add_theme_font_size_override("font_size", 21)
	name_lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
	top_row.add_child(name_lbl)

	var src := str(deck.get("source", "local"))
	var src_lbl := Label.new()
	src_lbl.text = "STARTER" if src == "bundled" else ("CLOUD" if src == "cloud" else "SAVED")
	src_lbl.add_theme_font_override("font", NAV_FONT)
	src_lbl.add_theme_font_size_override("font_size", 12)
	src_lbl.add_theme_color_override("font_color", Color("#E2BE6A") if src == "bundled" else (Color("#7CC0E4") if src == "cloud" else Color("#84C497")))
	top_row.add_child(src_lbl)

	# Faction pips + archetype hint
	var meta_row := HBoxContainer.new()
	meta_row.add_theme_constant_override("separation", 6)
	vbox.add_child(meta_row)

	for code in colors:
		var icon_path: String = str(CS.text_icons.get("{%s}" % str(code), ""))
		if not icon_path.is_empty() and ResourceLoader.exists(icon_path):
			var pip := TextureRect.new()
			pip.texture = load(icon_path)
			pip.custom_minimum_size = Vector2(20, 20)
			pip.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
			pip.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
			meta_row.add_child(pip)

	var arch_lbl := Label.new()
	arch_lbl.text = str(deck.get("archetype_hint", ""))
	arch_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	arch_lbl.clip_text = true
	arch_lbl.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	arch_lbl.add_theme_font_override("font", BODY_FONT)
	arch_lbl.add_theme_font_size_override("font_size", 15)
	arch_lbl.add_theme_color_override("font_color", Color("#AEB4B2"))
	meta_row.add_child(arch_lbl)

	# Counts + Format Legality Badge
	var stats_row := HBoxContainer.new()
	stats_row.add_theme_constant_override("separation", 8)
	vbox.add_child(stats_row)

	var counts_lbl := Label.new()
	counts_lbl.text = "%d Main  ·  %d SB" % [int(deck.get("main_count", 0)), int(deck.get("sideboard_count", 0))]
	counts_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	counts_lbl.add_theme_font_override("font", BODY_FONT)
	counts_lbl.add_theme_font_size_override("font_size", 15)
	counts_lbl.add_theme_color_override("font_color", Color("#D8D6CE"))
	stats_row.add_child(counts_lbl)

	var legal_ok: bool = bool(deck.get("legality_ok", false))
	var legal_lbl := Label.new()
	legal_lbl.text = str(deck.get("legality_label", "INVALID"))
	legal_lbl.add_theme_font_override("font", NAV_FONT)
	legal_lbl.add_theme_font_size_override("font_size", 13)
	legal_lbl.add_theme_color_override("font_color", Color("#6CC896") if legal_ok else Color("#E07870"))
	stats_row.add_child(legal_lbl)

	# Action Buttons Row (Select, Edit, Duplicate, Export, Delete)
	var actions := HBoxContainer.new()
	actions.add_theme_constant_override("separation", 6)
	vbox.add_child(actions)

	var select_btn := Button.new()
	select_btn.name = "SelectButton"
	select_btn.text = "SELECT"
	select_btn.theme_type_variation = &"PrimaryButton"
	select_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	select_btn.custom_minimum_size = Vector2(80, 44)
	select_btn.disabled = _require_legal and not legal_ok
	select_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	select_btn.add_theme_font_size_override("font_size", 14)
	select_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		visible = false
		deck_selected.emit(deck)
	)
	actions.add_child(select_btn)

	if _show_edit_action:
		var edit_btn := Button.new()
		edit_btn.name = "EditButton"
		edit_btn.text = "EDIT"
		edit_btn.theme_type_variation = &"GhostButton"
		edit_btn.custom_minimum_size = Vector2(58, 44)
		edit_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		edit_btn.add_theme_font_size_override("font_size", 13)
		edit_btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			visible = false
			deck_edit_requested.emit(deck)
		)
		actions.add_child(edit_btn)

	if _allow_manage:
		var dup_btn := Button.new()
		dup_btn.name = "DuplicateButton"
		dup_btn.text = "DUP"
		dup_btn.tooltip_text = "Duplicate to My Decks"
		dup_btn.theme_type_variation = &"GhostButton"
		dup_btn.custom_minimum_size = Vector2(52, 44)
		dup_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		dup_btn.add_theme_font_size_override("font_size", 13)
		dup_btn.pressed.connect(func(): _on_duplicate_pressed(deck))
		actions.add_child(dup_btn)

		var exp_btn := Button.new()
		exp_btn.name = "ExportButton"
		exp_btn.text = "COPY"
		exp_btn.tooltip_text = "Copy Decklist to Clipboard"
		exp_btn.theme_type_variation = &"GhostButton"
		exp_btn.custom_minimum_size = Vector2(56, 44)
		exp_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		exp_btn.add_theme_font_size_override("font_size", 13)
		exp_btn.pressed.connect(func(): _on_export_pressed(deck))
		actions.add_child(exp_btn)

		if src == "local" or src == "cloud":
			var del_btn := Button.new()
			del_btn.name = "DeleteButton"
			del_btn.text = "DEL"
			del_btn.tooltip_text = "Delete Cloud Deck" if src == "cloud" else "Delete Saved Deck"
			del_btn.theme_type_variation = &"GhostButton"
			del_btn.custom_minimum_size = Vector2(50, 44)
			del_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
			del_btn.add_theme_font_size_override("font_size", 13)
			del_btn.add_theme_color_override("font_color", Color("#E07870"))
			del_btn.pressed.connect(func(): _on_delete_pressed(deck))
			actions.add_child(del_btn)

	return card

func _on_duplicate_pressed(deck: Dictionary) -> void:
	var res := DeckCatalog.duplicate_deck(deck)
	if bool(res.get("ok", false)):
		SFX.play(&"ui_confirm")
		var new_name: String = str(res["summary"].get("name", "Deck Copy"))
		_set_feedback("Duplicated to '%s' in My Decks." % new_name, false)
		refresh_decks()
	else:
		SFX.play(&"ui_error")
		_set_feedback(str(res.get("error", "Could not duplicate deck.")), true)

func _on_export_pressed(deck: Dictionary) -> void:
	var text := DeckCatalog.export_deck_text(deck)
	DisplayServer.clipboard_set(text)
	SFX.play(&"ui_confirm")
	_set_feedback("Copied '%s' (%d Main / %d SB) to clipboard." % [
		str(deck.get("name", "Deck")),
		int(deck.get("main_count", 0)),
		int(deck.get("sideboard_count", 0)),
	], false)

func _on_delete_pressed(deck: Dictionary) -> void:
	if str(deck.get("source", "")) == "cloud":
		var deck_id := str(deck.get("id", "")).strip_edges()
		var CloudDeckStore = load("res://src/DeckSelect/CloudDeckStore.gd")
		if CloudDeckStore != null:
			CloudDeckStore.remove_entry(deck_id)
		if GS.socket != null and GS.socket.has_method("delete_deck") and not deck_id.is_empty():
			GS.socket.delete_deck(deck_id)
		SFX.play(&"ui_confirm")
		_set_feedback("Deleted cloud deck '%s'." % str(deck.get("name", "Deck")), false)
		refresh_decks()
		return
	var res := DeckCatalog.delete_deck(deck)
	if bool(res.get("ok", false)):
		SFX.play(&"ui_confirm")
		_set_feedback("Deleted '%s'." % str(deck.get("name", "Deck")), false)
		refresh_decks()
	else:
		SFX.play(&"ui_error")
		_set_feedback(str(res.get("error", "Could not delete deck.")), true)

func _toggle_import_drawer() -> void:
	SFX.play(&"ui_confirm")
	if is_instance_valid(import_drawer):
		import_drawer.visible = not import_drawer.visible
		if import_drawer.visible and is_instance_valid(import_text_edit) and import_text_edit.text.strip_edges().is_empty():
			var clip := DisplayServer.clipboard_get()
			if not clip.strip_edges().is_empty():
				import_text_edit.text = clip
		if is_instance_valid(import_error_label):
			import_error_label.visible = false

func _execute_clipboard_import(select_immediately: bool) -> Dictionary:
	var raw_text := import_text_edit.text if is_instance_valid(import_text_edit) else ""
	var res := DeckCatalog.import_deck_from_text(raw_text, true)
	if not bool(res.get("ok", false)):
		var errs: Array = res.get("errors", ["Invalid decklist."])
		var msg := "\n".join(errs.slice(0, 4))
		if is_instance_valid(import_error_label):
			import_error_label.text = msg
			import_error_label.visible = true
		_set_feedback(str(errs[0]), true)
		SFX.play(&"ui_error")
		return res
	var summary: Dictionary = res["summary"]
	if is_instance_valid(import_error_label):
		import_error_label.visible = false
	if is_instance_valid(import_drawer):
		import_drawer.visible = false
	if is_instance_valid(import_text_edit):
		import_text_edit.text = ""
	SFX.play(&"ui_confirm")
	refresh_decks()
	_set_feedback("Imported '%s' (%d Main / %d SB)." % [
		str(summary.get("name", "Deck")),
		int(summary.get("main_count", 0)),
		int(summary.get("sideboard_count", 0)),
	], false)
	if select_immediately:
		if _require_legal and not bool(summary.get("legality_ok", false)):
			_set_feedback("Saved '%s', but it is not Constructed legal (%s)." % [
				str(summary.get("name", "Deck")),
				str(summary.get("legality_label", "INVALID")),
			], true)
		else:
			visible = false
			deck_selected.emit(summary)
	return res

func _set_feedback(msg: String, is_error: bool) -> void:
	if not is_instance_valid(feedback_label):
		return
	feedback_label.text = msg
	feedback_label.add_theme_color_override("font_color", Color("#E07870") if is_error else Color("#C8A24B"))

func _on_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event) or (event is InputEventScreenTouch and not event.pressed and not TouchInput.is_touch_canceled(event)):
		cancel_picker()
		if is_instance_valid(dimmer):
			dimmer.accept_event()

func _unhandled_key_input(event: InputEvent) -> void:
	if visible and event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
		cancel_picker()
		get_viewport().set_input_as_handled()
