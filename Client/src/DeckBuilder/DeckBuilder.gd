extends Node2D

# Deck builder scene coordinator. Supports both Constructed mode (full server
# collection + save/load) and Draft mode (completed draft pool + copy caps +
# authoritative submission into a draft match).

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const DeckClipboard = preload("res://src/DeckBuilder/DeckClipboard.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const CardVariantPickerModal = preload("res://src/DeckBuilder/CardVariantPickerModal.gd")
const DeckSelectOverlay = preload("res://src/DeckSelect/DeckSelectOverlay.gd")
const DeckAnalyticsPanel = preload("res://src/DeckBuilder/DeckAnalyticsPanel.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const MODAL_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const MAIN_THEME = preload("res://src/Themes/MainTheme.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")
const MIN_DECK_SIZE := 30
const MAX_DECK_SIZE := 40
const CONSTRUCTED_MIN_MAIN := 45
const CONSTRUCTED_MAX_SIDEBOARD := 15
const CONSTRUCTED_MAX_COPIES := 3

const KEYWORD_FILTER_OPTIONS := [
	"All Keywords", "Adapt", "Blitz", "Command", "Deadly", "Debt", "Decay",
	"Defender", "Drain", "Evasive", "FirstStrike", "Forecast", "Harvest",
	"Insight", "Killer", "Lifelink", "Mobilize", "Reach", "Regenerate",
	"Retaliate", "Shrapnel", "Trample", "Transform", "Unblockable", "Vigilance",
]
const COST_FILTER_OPTIONS := ["All Costs", "0", "1", "2", "3", "4", "5", "6+"]
const STAT_FILTER_OPTIONS := ["Any", "1+", "2+", "3+", "4+", "5+"]

var _base_panel_margins := Vector4(20.0, 20.0, 20.0, 20.0)
var _draft_mode := false
var _run_edit_mode := false
var _editing_run_id := ""
var _active_zone := "main"
var _pool: Dictionary = {}
var _selected: Dictionary = {}
var _cards_by_key: Dictionary = {}
var _deck_rows: Dictionary = {}
var _submitted := false

var deck_list: VBoxContainer
var submit_button: Button
var play_draft_bo3_button: Button
var start_draft_run_button: Button
var deck_count_label: Label
var error_label: Label
var page_status_label: Label
var set_filter_button: OptionButton
var deep_filter_bar: HBoxContainer
var keyword_filter_button: OptionButton
var subtype_filter_button: OptionButton
var cost_filter_button: OptionButton
var atk_filter_button: OptionButton
var hp_filter_button: OptionButton
var clear_filters_button: Button
var deck_analytics_panel: PanelContainer
var deck_select_overlay: CanvasLayer
var zone_tabs_row: HBoxContainer
var main_tab_button: Button
var sideboard_tab_button: Button
var copy_import_row: HBoxContainer
var copy_deck_button: Button
var import_deck_button: Button
var style_picker_button: Button
var variant_picker_modal
var clipboard_feedback_label: Label
var import_overlay: Control
var import_panel: PanelContainer
var import_dimmer: ColorRect
var import_text_edit: TextEdit
var import_validation_label: Label

const SET_FILTER_OPTIONS := [
	{"label": "All Sets", "code": "all"},
	{"label": "Set 1", "code": "base"},
	{"label": "Set 2", "code": "set2"},
]

func is_draft_mode() -> bool:
	return _draft_mode

func is_run_edit_mode() -> bool:
	return _run_edit_mode

func get_active_zone() -> String:
	return _active_zone

func get_active_zone_cards() -> Array:
	return Bo3StateStore.get_editor_sideboard() if _active_zone == "sideboard" else GS.decklist

func set_active_zone(zone: String) -> void:
	_active_zone = "sideboard" if zone == "sideboard" else "main"
	_update_zone_tab_visuals()
	GS.decklist_changed = true
	update_deck_count()

func _ready():
	_setup_mobile_layout()
	get_viewport().size_changed.connect(_apply_safe_area)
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
	_editing_run_id = RunStateStore.get_editing_run_id()
	_draft_mode = not GS.draft_pool_decklist.is_empty()
	_run_edit_mode = _draft_mode and not _editing_run_id.is_empty()
	_configure_mode_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	if _draft_mode:
		_init_draft_mode()
		return
	var new_socket = false
	if !GS.socket:
		new_socket = true
		GS.socket = Websocket.new()
	GS.socket.connect("got_collection", got_collection)
	GS.socket.connect("connection_failed", CS.show_error)
	if new_socket:
		GS.socket.connect("got_login_response", request_collection)
		GS.socket.connect_to_server()
	else:
		GS.socket.get_collection()
	update_deck_count()

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var active_theme := O.get_active_theme()
	if is_instance_valid(import_overlay):
		import_overlay.theme = active_theme
	if is_instance_valid(import_panel) and active_theme.has_stylebox("panel", "ModalPanel"):
		import_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ModalPanel"))

func _setup_zone_tabs() -> void:
	var deck_scroll := find_child("DecklistScroll", true, false) as Control
	var sidebar_vbox := deck_scroll.get_parent() as VBoxContainer if is_instance_valid(deck_scroll) else null
	if not is_instance_valid(sidebar_vbox) or sidebar_vbox.get_node_or_null("ZoneTabsRow") != null:
		return
	zone_tabs_row = HBoxContainer.new()
	zone_tabs_row.name = "ZoneTabsRow"
	zone_tabs_row.add_theme_constant_override("separation", 6)

	main_tab_button = Button.new()
	main_tab_button.name = "MainTabButton"
	main_tab_button.text = "MAIN (0)"
	main_tab_button.custom_minimum_size = Vector2(0, 44)
	main_tab_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	main_tab_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	main_tab_button.add_theme_font_override("font", NAV_FONT)
	main_tab_button.add_theme_font_size_override("font_size", 16)
	main_tab_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_active_zone("main")
	)
	zone_tabs_row.add_child(main_tab_button)

	sideboard_tab_button = Button.new()
	sideboard_tab_button.name = "SideboardTabButton"
	sideboard_tab_button.text = "SIDEBOARD (0/15)"
	sideboard_tab_button.custom_minimum_size = Vector2(0, 44)
	sideboard_tab_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	sideboard_tab_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	sideboard_tab_button.add_theme_font_override("font", NAV_FONT)
	sideboard_tab_button.add_theme_font_size_override("font_size", 16)
	sideboard_tab_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_active_zone("sideboard")
	)
	zone_tabs_row.add_child(sideboard_tab_button)

	sidebar_vbox.add_child(zone_tabs_row)
	sidebar_vbox.move_child(zone_tabs_row, deck_scroll.get_index())
	_update_zone_tab_visuals()

func _update_zone_tab_visuals() -> void:
	if is_instance_valid(main_tab_button):
		main_tab_button.text = "MAIN (%d)" % GS.decklist.size()
		main_tab_button.theme_type_variation = &"PrimaryButton" if _active_zone == "main" else &"GhostButton"
	if is_instance_valid(sideboard_tab_button):
		var sb_count := Bo3StateStore.get_editor_sideboard().size()
		sideboard_tab_button.text = "SIDEBOARD (%d/%d)" % [sb_count, CONSTRUCTED_MAX_SIDEBOARD]
		sideboard_tab_button.theme_type_variation = &"PrimaryButton" if _active_zone == "sideboard" else &"GhostButton"

func _count_canonical_in(cards: Array, target_key: String) -> int:
	var n := 0
	var lower_target := target_key.to_lower()
	for entry in cards:
		if entry != null and CS.canonical_card_key(entry).to_lower() == lower_target:
			n += 1
	return n

func combined_copy_count(card) -> int:
	if card == null:
		return 0
	var key := CS.canonical_card_key(card)
	return _count_canonical_in(GS.decklist, key) + _count_canonical_in(Bo3StateStore.get_editor_sideboard(), key)

func add_card_from_collection(card) -> bool:
	if card == null or _draft_mode:
		return false
	if combined_copy_count(card) >= CONSTRUCTED_MAX_COPIES:
		_set_clipboard_feedback("Max %d copies of %s across Main + Sideboard (BO3-1A)." % [CONSTRUCTED_MAX_COPIES, card.get_name()], true)
		SFX.play(&"ui_error")
		return false
	var card_copy = CardVariantCatalog.clone_card_with_cosmetics(
		card,
		CardVariantCatalog.get_card_art_variant_id(card),
		CardVariantCatalog.get_card_foil_style(card),
		CardVariantCatalog.get_card_textless(card),
		CardVariantCatalog.get_card_parallax_enabled(card)
	)
	if _active_zone == "sideboard":
		var sb: Array = Bo3StateStore.get_editor_sideboard()
		if sb.size() >= CONSTRUCTED_MAX_SIDEBOARD:
			_set_clipboard_feedback("Sideboard is full (%d / %d)." % [CONSTRUCTED_MAX_SIDEBOARD, CONSTRUCTED_MAX_SIDEBOARD], true)
			SFX.play(&"ui_error")
			return false
		sb.append(card_copy)
		sb.sort_custom(CS.compare_cost_name_cardP)
		Bo3StateStore.set_editor_sideboard(sb)
		_set_clipboard_feedback("", false)
		GS.decklist_changed = true
		update_deck_count()
		return true
	GS.decklist.append(card_copy)
	GS.decklist.sort_custom(CS.compare_cost_name_cardP)
	_set_clipboard_feedback("", false)
	GS.decklist_changed = true
	update_deck_count()
	return true

func remove_card_from_active_zone(card, zone_name: String = "") -> bool:
	if card == null or _draft_mode:
		return false
	var target_zone := _active_zone if zone_name.is_empty() else zone_name
	var target_key := CS.canonical_card_key(card).to_lower()
	if target_zone == "sideboard":
		var sb: Array = Bo3StateStore.get_editor_sideboard()
		for i in range(sb.size()):
			if sb[i] != null and CS.canonical_card_key(sb[i]).to_lower() == target_key:
				sb.remove_at(i)
				Bo3StateStore.set_editor_sideboard(sb)
				GS.decklist_changed = true
				update_deck_count()
				return true
		return false
	for i in range(GS.decklist.size()):
		if GS.decklist[i] != null and CS.canonical_card_key(GS.decklist[i]).to_lower() == target_key:
			GS.decklist.remove_at(i)
			GS.decklist_changed = true
			update_deck_count()
			return true
	return false

func move_card_between_zones(card, from_zone: String) -> bool:
	if card == null or _draft_mode:
		return false
	var target_key := CS.canonical_card_key(card).to_lower()
	if from_zone == "main":
		var sb: Array = Bo3StateStore.get_editor_sideboard()
		if sb.size() >= CONSTRUCTED_MAX_SIDEBOARD:
			_set_clipboard_feedback("Sideboard is full (%d / %d)." % [CONSTRUCTED_MAX_SIDEBOARD, CONSTRUCTED_MAX_SIDEBOARD], true)
			SFX.play(&"ui_error")
			return false
		for i in range(GS.decklist.size()):
			if GS.decklist[i] != null and CS.canonical_card_key(GS.decklist[i]).to_lower() == target_key:
				var moved = GS.decklist[i]
				GS.decklist.remove_at(i)
				sb.append(moved)
				sb.sort_custom(CS.compare_cost_name_cardP)
				Bo3StateStore.set_editor_sideboard(sb)
				_set_clipboard_feedback("", false)
				GS.decklist_changed = true
				update_deck_count()
				return true
		return false
	else:
		var sb: Array = Bo3StateStore.get_editor_sideboard()
		for i in range(sb.size()):
			if sb[i] != null and CS.canonical_card_key(sb[i]).to_lower() == target_key:
				var moved = sb[i]
				sb.remove_at(i)
				Bo3StateStore.set_editor_sideboard(sb)
				GS.decklist.append(moved)
				GS.decklist.sort_custom(CS.compare_cost_name_cardP)
				_set_clipboard_feedback("", false)
				GS.decklist_changed = true
				update_deck_count()
				return true
		return false

func _setup_set_filter() -> void:
	if not is_instance_valid(set_filter_button):
		return
	set_filter_button.clear()
	for option in SET_FILTER_OPTIONS:
		set_filter_button.add_item(option.label)
	var fmt_store = preload("res://src/MainMenu/FormatModeStore.gd")
	var default_idx: int = 1 if fmt_store.get_card_format() == fmt_store.FORMAT_SET1_STANDARD else 0
	set_filter_button.select(default_idx)
	if not set_filter_button.item_selected.is_connected(_on_set_filter_selected):
		set_filter_button.item_selected.connect(_on_set_filter_selected)

func _on_set_filter_selected(index: int) -> void:
	if index < 0 or index >= SET_FILTER_OPTIONS.size():
		return
	var coll := find_child("Collection", true, false)
	if is_instance_valid(coll):
		coll.set_filter = SET_FILTER_OPTIONS[index].code
		coll.page = 0
		coll.populate()

func _setup_deep_filters() -> void:
	var filter_panel := find_child("FilterBarPanel", true, false) as Control
	var coll_col := filter_panel.get_parent() as VBoxContainer if is_instance_valid(filter_panel) else null
	if not is_instance_valid(coll_col) or coll_col.get_node_or_null("DeepFilterBar") != null:
		return
	deep_filter_bar = HBoxContainer.new()
	deep_filter_bar.name = "DeepFilterBar"
	deep_filter_bar.add_theme_constant_override("separation", 8)

	keyword_filter_button = OptionButton.new()
	keyword_filter_button.name = "KeywordFilter"
	keyword_filter_button.custom_minimum_size = Vector2(142, 38)
	keyword_filter_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for kw in KEYWORD_FILTER_OPTIONS:
		keyword_filter_button.add_item(kw)
	keyword_filter_button.select(0)
	keyword_filter_button.item_selected.connect(func(idx: int):
		var coll := find_child("Collection", true, false)
		if is_instance_valid(coll):
			coll.keyword_filter = "" if idx <= 0 else KEYWORD_FILTER_OPTIONS[idx]
			coll.page = 0
			coll.populate()
	)
	deep_filter_bar.add_child(keyword_filter_button)

	subtype_filter_button = OptionButton.new()
	subtype_filter_button.name = "SubtypeFilter"
	subtype_filter_button.custom_minimum_size = Vector2(132, 38)
	subtype_filter_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	subtype_filter_button.add_item("All Subtypes")
	subtype_filter_button.select(0)
	subtype_filter_button.item_selected.connect(func(idx: int):
		var coll := find_child("Collection", true, false)
		if is_instance_valid(coll):
			coll.subtype_filter = "" if idx <= 0 else subtype_filter_button.get_item_text(idx)
			coll.page = 0
			coll.populate()
	)
	deep_filter_bar.add_child(subtype_filter_button)

	cost_filter_button = OptionButton.new()
	cost_filter_button.name = "CostFilter"
	cost_filter_button.custom_minimum_size = Vector2(106, 38)
	for c_opt in COST_FILTER_OPTIONS:
		cost_filter_button.add_item(c_opt)
	cost_filter_button.select(0)
	cost_filter_button.item_selected.connect(func(idx: int):
		var coll := find_child("Collection", true, false)
		if is_instance_valid(coll):
			coll.cost_filter = "all" if idx <= 0 else COST_FILTER_OPTIONS[idx]
			coll.page = 0
			coll.populate()
	)
	deep_filter_bar.add_child(cost_filter_button)

	atk_filter_button = OptionButton.new()
	atk_filter_button.name = "MinAttackFilter"
	atk_filter_button.custom_minimum_size = Vector2(96, 38)
	for i in range(STAT_FILTER_OPTIONS.size()):
		atk_filter_button.add_item("ATK " + STAT_FILTER_OPTIONS[i])
	atk_filter_button.select(0)
	atk_filter_button.item_selected.connect(func(idx: int):
		var coll := find_child("Collection", true, false)
		if is_instance_valid(coll):
			coll.min_attack_filter = -1 if idx <= 0 else idx
			coll.page = 0
			coll.populate()
	)
	deep_filter_bar.add_child(atk_filter_button)

	hp_filter_button = OptionButton.new()
	hp_filter_button.name = "MinHealthFilter"
	hp_filter_button.custom_minimum_size = Vector2(96, 38)
	for i in range(STAT_FILTER_OPTIONS.size()):
		hp_filter_button.add_item("HP " + STAT_FILTER_OPTIONS[i])
	hp_filter_button.select(0)
	hp_filter_button.item_selected.connect(func(idx: int):
		var coll := find_child("Collection", true, false)
		if is_instance_valid(coll):
			coll.min_health_filter = -1 if idx <= 0 else idx
			coll.page = 0
			coll.populate()
	)
	deep_filter_bar.add_child(hp_filter_button)

	clear_filters_button = Button.new()
	clear_filters_button.name = "ClearDeepFiltersButton"
	clear_filters_button.text = "CLEAR"
	clear_filters_button.theme_type_variation = &"GhostButton"
	clear_filters_button.custom_minimum_size = Vector2(76, 38)
	clear_filters_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	clear_filters_button.pressed.connect(clear_all_deep_filters)
	deep_filter_bar.add_child(clear_filters_button)

	coll_col.add_child(deep_filter_bar)
	coll_col.move_child(deep_filter_bar, filter_panel.get_index() + 1)

func _populate_subtype_options() -> void:
	if not is_instance_valid(subtype_filter_button):
		return
	var seen: Dictionary = {}
	for card in GS.collection:
		if card == null:
			continue
		for st in card.get_subtypes():
			var s := str(st).strip_edges()
			if not s.is_empty():
				seen[s] = true
	var subtypes := seen.keys()
	subtypes.sort()
	subtype_filter_button.clear()
	subtype_filter_button.add_item("All Subtypes")
	for s in subtypes:
		subtype_filter_button.add_item(str(s))
	subtype_filter_button.select(0)

func clear_all_deep_filters() -> void:
	SFX.play(&"ui_cancel")
	if is_instance_valid(set_filter_button):
		set_filter_button.select(0)
	if is_instance_valid(keyword_filter_button):
		keyword_filter_button.select(0)
	if is_instance_valid(subtype_filter_button):
		subtype_filter_button.select(0)
	if is_instance_valid(cost_filter_button):
		cost_filter_button.select(0)
	if is_instance_valid(atk_filter_button):
		atk_filter_button.select(0)
	if is_instance_valid(hp_filter_button):
		hp_filter_button.select(0)
	var search_edit := find_child("Search", true, false) as LineEdit
	if is_instance_valid(search_edit):
		search_edit.text = ""
	var coll := find_child("Collection", true, false)
	if is_instance_valid(coll):
		coll.clear_deep_filters()
		coll.populate()

func _setup_analytics_panel() -> void:
	var deck_scroll := find_child("DecklistScroll", true, false) as Control
	var sidebar_vbox := deck_scroll.get_parent() as VBoxContainer if is_instance_valid(deck_scroll) else null
	if not is_instance_valid(sidebar_vbox) or sidebar_vbox.get_node_or_null("DeckAnalyticsPanel") != null:
		return
	deck_analytics_panel = DeckAnalyticsPanel.new()
	deck_analytics_panel.compact_mode = false
	sidebar_vbox.add_child(deck_analytics_panel)
	sidebar_vbox.move_child(deck_analytics_panel, deck_scroll.get_index())

func _setup_deck_select_overlay() -> void:
	if is_instance_valid(deck_select_overlay):
		return
	deck_select_overlay = DeckSelectOverlay.new()
	deck_select_overlay.name = "DeckBuilderDeckSelectOverlay"
	deck_select_overlay.deck_selected.connect(load_deck_summary)
	deck_select_overlay.deck_edit_requested.connect(load_deck_summary)
	add_child(deck_select_overlay)

func open_load_deck_selector() -> void:
	_setup_deck_select_overlay()
	if is_instance_valid(deck_select_overlay):
		deck_select_overlay.open_picker({
			"title": "LOAD DECK",
			"subtitle": "Select any saved, starter, or cloud deck to edit in DeckBuilder",
			"require_legal": false,
			"show_edit_action": false,
		})

func load_deck_summary(deck_summary: Dictionary) -> bool:
	if deck_summary.is_empty():
		return false
	var CloudDeckStore = load("res://src/DeckSelect/CloudDeckStore.gd")
	var src := str(deck_summary.get("source", ""))
	if CloudDeckStore != null:
		if src == "cloud":
			CloudDeckStore.set_active_cloud_deck_id(str(deck_summary.get("id", "")))
		else:
			CloudDeckStore.clear_active_cloud_deck_id()
	var lines: Array = deck_summary.get("lines", [])
	var sb_lines: Array = deck_summary.get("sideboard_lines", [])
	var deck_name := str(deck_summary.get("name", "Loaded Deck")).strip_edges()
	var main_cards := _resolve_lines_for_editor(lines)
	var sb_cards := _resolve_lines_for_editor(sb_lines)
	GS.decklist = main_cards
	Bo3StateStore.set_editor_sideboard(sb_cards)
	GS.deck_name = deck_name
	var deck_name_edit := find_child("DeckName", true, false) as LineEdit
	if is_instance_valid(deck_name_edit):
		deck_name_edit.text = deck_name
	GS.decklist_changed = true
	update_deck_count()
	_set_clipboard_feedback("Loaded '%s' (%d Main / %d SB)." % [deck_name, main_cards.size(), sb_cards.size()], false)
	return true

func _resolve_lines_for_editor(lines: Array) -> Array:
	var cards: Array = []
	for raw_line in lines:
		var line := str(raw_line).strip_edges()
		var sep := line.find(";")
		if sep <= 0:
			continue
		var qty := maxi(1, line.substr(0, sep).to_int())
		var token := line.substr(sep + 1).strip_edges()
		var parsed := CardVariantCatalog.parse_deck_card_token(token)
		var card_key := str(parsed.get("card_token", token)).strip_edges()
		var proto = DeckRowPreviewHelper.resolve_card_proto(card_key)
		if proto == null:
			continue
		var art_id := CardVariantCatalog.sanitize_art_variant_id(card_key, str(parsed.get("art_variant_id", "")))
		var foil := CardVariantCatalog.sanitize_foil_style(parsed.get("foil_style", CardVariantCatalog.FOIL_STANDARD))
		var textless := bool(parsed.get("textless", false))
		var parallax := bool(parsed.get("parallax_enabled", false))
		var resolved = proto
		if not art_id.is_empty() or foil != CardVariantCatalog.FOIL_STANDARD or textless or parallax:
			resolved = CardVariantCatalog.clone_card_with_cosmetics(proto, art_id, foil, textless, parallax)
		for _i in range(qty):
			cards.append(resolved)
	cards.sort_custom(CS.compare_cost_name_cardP)
	return cards

func _setup_clipboard_controls() -> void:
	var buttons_box := find_child("Buttons", true, false) as VBoxContainer
	var load_btn := find_child("Load", true, false) as Control
	if is_instance_valid(buttons_box) and buttons_box.get_node_or_null("CopyImportRow") == null:
		copy_import_row = HBoxContainer.new()
		copy_import_row.name = "CopyImportRow"
		copy_import_row.add_theme_constant_override("separation", 8)

		copy_deck_button = Button.new()
		copy_deck_button.name = "CopyDeck"
		copy_deck_button.text = "Copy Deck"
		copy_deck_button.custom_minimum_size = Vector2(0, TouchInput.MIN_TOUCH_TARGET_SIZE)
		copy_deck_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		copy_deck_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		copy_deck_button.pressed.connect(_on_copy_deck_pressed)
		copy_import_row.add_child(copy_deck_button)

		import_deck_button = Button.new()
		import_deck_button.name = "ImportDeck"
		import_deck_button.text = "Import Deck"
		import_deck_button.custom_minimum_size = Vector2(0, TouchInput.MIN_TOUCH_TARGET_SIZE)
		import_deck_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		import_deck_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		import_deck_button.pressed.connect(_on_import_deck_pressed)
		copy_import_row.add_child(import_deck_button)

		buttons_box.add_child(copy_import_row)
		var insert_at := load_btn.get_index() + 1 if is_instance_valid(load_btn) else buttons_box.get_child_count() - 1
		buttons_box.move_child(copy_import_row, insert_at)

		clipboard_feedback_label = Label.new()
		clipboard_feedback_label.name = "ClipboardFeedback"
		clipboard_feedback_label.visible = false
		clipboard_feedback_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		clipboard_feedback_label.add_theme_font_override("font", BODY_FONT)
		clipboard_feedback_label.add_theme_font_size_override("font_size", 15)
		buttons_box.add_child(clipboard_feedback_label)
		buttons_box.move_child(clipboard_feedback_label, copy_import_row.get_index() + 1)

	if get_node_or_null("ImportDeckLayer") == null:
		var layer := CanvasLayer.new()
		layer.name = "ImportDeckLayer"
		layer.layer = 90
		add_child(layer)

		import_overlay = Control.new()
		import_overlay.name = "ImportDeckOverlay"
		import_overlay.visible = false
		import_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		import_overlay.theme = MAIN_THEME
		layer.add_child(import_overlay)

		import_dimmer = ColorRect.new()
		import_dimmer.name = "Dimmer"
		import_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		import_dimmer.color = Color(0.015, 0.02, 0.024, 0.84)
		import_dimmer.gui_input.connect(_on_import_dimmer_input)
		import_overlay.add_child(import_dimmer)

		var center := CenterContainer.new()
		center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		center.mouse_filter = Control.MOUSE_FILTER_IGNORE
		import_overlay.add_child(center)

		import_panel = PanelContainer.new()
		import_panel.name = "ImportDeckPanel"
		import_panel.custom_minimum_size = Vector2(620, 0)
		import_panel.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
		center.add_child(import_panel)

		var margin := MarginContainer.new()
		margin.add_theme_constant_override("margin_left", 24)
		margin.add_theme_constant_override("margin_top", 20)
		margin.add_theme_constant_override("margin_right", 24)
		margin.add_theme_constant_override("margin_bottom", 20)
		import_panel.add_child(margin)

		var vbox := VBoxContainer.new()
		vbox.add_theme_constant_override("separation", 12)
		margin.add_child(vbox)

		var title := Label.new()
		title.name = "ImportTitle"
		title.text = "IMPORT DECK"
		title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		title.add_theme_font_override("font", NAV_FONT)
		title.add_theme_font_size_override("font_size", 28)
		title.add_theme_color_override("font_color", Color("#F3EFE6"))
		vbox.add_child(title)

		var hint := Label.new()
		hint.name = "ImportHint"
		hint.text = "Paste canonical `qty;set.CardId` or `qty Card Name` lines. Add `# Sideboard` for up to 15 sideboard cards (max 3 combined copies)."
		hint.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		hint.add_theme_font_override("font", BODY_FONT)
		hint.add_theme_font_size_override("font_size", 16)
		hint.add_theme_color_override("font_color", Color("#AEB4B2"))
		vbox.add_child(hint)

		import_text_edit = TextEdit.new()
		import_text_edit.name = "ImportTextEdit"
		import_text_edit.custom_minimum_size = Vector2(560, 260)
		import_text_edit.placeholder_text = "# My Ash Deck\n3;base.ShockRaiders\n# Sideboard\n2;base.ScorchedEarth"
		import_text_edit.add_theme_font_override("font", BODY_FONT)
		import_text_edit.add_theme_font_size_override("font_size", 17)
		vbox.add_child(import_text_edit)

		import_validation_label = Label.new()
		import_validation_label.name = "ImportValidationLabel"
		import_validation_label.visible = false
		import_validation_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		import_validation_label.add_theme_font_override("font", BODY_FONT)
		import_validation_label.add_theme_font_size_override("font_size", 16)
		import_validation_label.add_theme_color_override("font_color", Color("#E07870"))
		vbox.add_child(import_validation_label)

		var btn_row := HBoxContainer.new()
		btn_row.add_theme_constant_override("separation", 10)
		vbox.add_child(btn_row)

		var paste_btn := Button.new()
		paste_btn.name = "PasteClipboardButton"
		paste_btn.text = "PASTE CLIPBOARD"
		paste_btn.custom_minimum_size = Vector2(0, 48)
		paste_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		paste_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		paste_btn.pressed.connect(_on_paste_clipboard_pressed)
		btn_row.add_child(paste_btn)

		var confirm_btn := Button.new()
		confirm_btn.name = "ConfirmImportButton"
		confirm_btn.text = "IMPORT"
		confirm_btn.theme_type_variation = &"PrimaryButton"
		confirm_btn.custom_minimum_size = Vector2(0, 48)
		confirm_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		confirm_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		confirm_btn.pressed.connect(_on_confirm_import_pressed)
		btn_row.add_child(confirm_btn)

		var cancel_btn := Button.new()
		cancel_btn.name = "CancelImportButton"
		cancel_btn.text = "CANCEL"
		cancel_btn.theme_type_variation = &"GhostButton"
		cancel_btn.custom_minimum_size = Vector2(0, 48)
		cancel_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		cancel_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		cancel_btn.pressed.connect(_close_import_modal)
		btn_row.add_child(cancel_btn)

func _set_clipboard_feedback(msg: String, is_error := false) -> void:
	if not is_instance_valid(clipboard_feedback_label):
		return
	clipboard_feedback_label.text = msg
	clipboard_feedback_label.visible = not msg.is_empty()
	clipboard_feedback_label.add_theme_color_override("font_color", Color("#E07870") if is_error else Color("#C8A24B"))

func export_current_deck_text() -> String:
	return DeckClipboard.format_deck_export(GS.deck_name, GS.decklist, Bo3StateStore.get_editor_sideboard())

func copy_deck_to_clipboard() -> String:
	if GS.decklist.is_empty():
		_set_clipboard_feedback("Add cards to your deck before copying.", true)
		SFX.play(&"ui_error")
		return ""
	var exported := export_current_deck_text()
	DisplayServer.clipboard_set(exported)
	var sb_count := Bo3StateStore.get_editor_sideboard().size()
	var msg := "Copied %d cards (+%d SB) to clipboard." % [GS.decklist.size(), sb_count] if sb_count > 0 else "Copied %d cards to clipboard." % GS.decklist.size()
	_set_clipboard_feedback(msg, false)
	SFX.play(&"ui_confirm")
	return exported

func _on_copy_deck_pressed() -> void:
	copy_deck_to_clipboard()

func open_import_modal(initial_text: String = "") -> void:
	if not is_instance_valid(import_overlay):
		return
	if is_instance_valid(import_validation_label):
		import_validation_label.visible = false
		import_validation_label.text = ""
	if is_instance_valid(import_text_edit):
		var seed_text := initial_text
		if seed_text.is_empty():
			seed_text = DisplayServer.clipboard_get()
		import_text_edit.text = seed_text
	import_overlay.show()
	MotionTokens.animate_modal_open(self, import_dimmer, import_panel, 0.18)

func _on_import_deck_pressed() -> void:
	SFX.play(&"ui_confirm")
	open_import_modal()

func _on_paste_clipboard_pressed() -> void:
	if is_instance_valid(import_text_edit):
		import_text_edit.text = DisplayServer.clipboard_get()
	SFX.play(&"ui_confirm")

func _close_import_modal() -> void:
	SFX.play(&"ui_cancel")
	if is_instance_valid(import_overlay):
		import_overlay.hide()

func _on_import_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event) or (event is InputEventScreenTouch and not event.pressed and not TouchInput.is_touch_canceled(event)):
		_close_import_modal()
		if is_instance_valid(import_dimmer):
			import_dimmer.accept_event()

func _on_confirm_import_pressed() -> void:
	var raw_text := import_text_edit.text if is_instance_valid(import_text_edit) else ""
	var result := import_deck_from_text(raw_text)
	if result.ok and is_instance_valid(import_overlay):
		import_overlay.hide()

func import_deck_from_text(raw_text: String) -> Dictionary:
	var result := DeckClipboard.parse_deck_text(raw_text, GS.collection)
	if not result.ok:
		var shown_errors: Array = result.errors.slice(0, 6)
		if result.errors.size() > 6:
			shown_errors.append("...and %d more error(s)." % (result.errors.size() - 6))
		var msg := "\n".join(shown_errors)
		if is_instance_valid(import_validation_label):
			import_validation_label.text = msg
			import_validation_label.visible = true
		_set_clipboard_feedback(shown_errors[0], true)
		SFX.play(&"ui_error")
		return result
	GS.decklist = result.cards
	Bo3StateStore.set_editor_sideboard(result.get("sideboard_cards", []))
	if not str(result.name).is_empty():
		GS.deck_name = str(result.name)
		var deck_name_edit := find_child("DeckName", true, false) as LineEdit
		if is_instance_valid(deck_name_edit):
			deck_name_edit.text = GS.deck_name
	GS.decklist_changed = true
	update_deck_count()
	if is_instance_valid(import_validation_label):
		import_validation_label.visible = false
		import_validation_label.text = ""
	var sb_count := Bo3StateStore.get_editor_sideboard().size()
	var ok_msg := "Imported %d cards (+%d SB)." % [result.cards.size(), sb_count] if sb_count > 0 else "Imported %d cards (%d unique)." % [result.cards.size(), result.entries.size()]
	_set_clipboard_feedback(ok_msg, false)
	SFX.play(&"ui_confirm")
	return result

func _setup_variant_picker() -> void:
	var buttons_box := find_child("Buttons", true, false) as VBoxContainer
	if is_instance_valid(buttons_box) and buttons_box.get_node_or_null("StyleFoilButton") == null:
		style_picker_button = Button.new()
		style_picker_button.name = "StyleFoilButton"
		style_picker_button.text = "✦ Style & Foil"
		style_picker_button.custom_minimum_size = Vector2(0, TouchInput.MIN_TOUCH_TARGET_SIZE)
		style_picker_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		style_picker_button.pressed.connect(_on_sidebar_style_pressed)
		buttons_box.add_child(style_picker_button)
		if is_instance_valid(copy_import_row):
			buttons_box.move_child(style_picker_button, copy_import_row.get_index() + 1)
	if get_node_or_null("CardVariantPickerLayer") == null:
		variant_picker_modal = CardVariantPickerModal.new()
		variant_picker_modal.variant_applied.connect(_on_variant_applied)
		add_child(variant_picker_modal)

func _on_sidebar_style_pressed() -> void:
	var target = null
	if not GS.decklist.is_empty():
		target = GS.decklist[0]
	else:
		for card in GS.collection:
			if card != null and CardVariantCatalog.has_any_art_variant_or_transform_variant(CS.canonical_card_key(card)):
				target = card
				break
		if target == null and not GS.collection.is_empty():
			target = GS.collection[0]
	if target == null:
		_set_clipboard_feedback("Load your collection or add a card before customizing style.", true)
		SFX.play(&"ui_error")
		return
	SFX.play(&"ui_confirm")
	open_variant_picker(target)

func open_variant_picker(card_proto, prefer_transform_form := false) -> void:
	if card_proto == null or not is_instance_valid(variant_picker_modal):
		return
	variant_picker_modal.open_for_card(card_proto, prefer_transform_form)

func _on_variant_applied(card_id: String, art_variant_id: String, foil_style: int, textless: bool = false, parallax_enabled: bool = false) -> void:
	apply_card_variant_selection(card_id, art_variant_id, foil_style, textless, parallax_enabled)

func apply_card_variant_selection(card_id: String, art_variant_id: String, foil_style: int, textless: bool = false, parallax_enabled: bool = false) -> void:
	var lower_id := card_id.to_lower()
	CardVariantCatalog.set_preference(card_id, art_variant_id, foil_style, true, textless, parallax_enabled)
	if is_instance_valid(GS.socket):
		CardVariantCatalog.send_preference_to_server(GS.socket, card_id, art_variant_id, foil_style, textless, parallax_enabled)
	for card in GS.collection:
		if card != null and CS.canonical_card_key(card).to_lower() == lower_id:
			CardVariantCatalog.set_card_cosmetics(card, art_variant_id, foil_style, textless, parallax_enabled)
	for card in GS.decklist:
		if card != null and CS.canonical_card_key(card).to_lower() == lower_id:
			CardVariantCatalog.set_card_cosmetics(card, art_variant_id, foil_style, textless, parallax_enabled)
	var sb: Array = Bo3StateStore.get_editor_sideboard()
	var sb_changed := false
	for card in sb:
		if card != null and CS.canonical_card_key(card).to_lower() == lower_id:
			CardVariantCatalog.set_card_cosmetics(card, art_variant_id, foil_style, textless, parallax_enabled)
			sb_changed = true
	if sb_changed:
		Bo3StateStore.set_editor_sideboard(sb)
	var coll := find_child("Collection", true, false)
	if is_instance_valid(coll) and not GS.collection.is_empty():
		coll.populate()
	GS.decklist_changed = true
	var label_parts: Array[String] = []
	if not art_variant_id.is_empty():
		label_parts.append("Alt Art")
	if textless:
		label_parts.append("Textless")
	if parallax_enabled:
		label_parts.append("3D Parallax")
	if foil_style != CardVariantCatalog.FOIL_STANDARD:
		label_parts.append(CardVariantCatalog.foil_label(foil_style))
	var summary := " + ".join(label_parts) if not label_parts.is_empty() else "Standard"
	_set_clipboard_feedback("Applied %s style to %s." % [summary, card_id], false)

func _setup_draft_run_controls() -> void:
	var buttons_box := find_child("Buttons", true, false) as VBoxContainer
	if not is_instance_valid(buttons_box):
		return
	if buttons_box.get_node_or_null("PlayDraftBo3") == null:
		play_draft_bo3_button = Button.new()
		play_draft_bo3_button.name = "PlayDraftBo3"
		play_draft_bo3_button.text = "PLAY DRAFT Bo3"
		play_draft_bo3_button.visible = false
		play_draft_bo3_button.custom_minimum_size = Vector2(0, 46)
		play_draft_bo3_button.theme_type_variation = &"PrimaryButton"
		play_draft_bo3_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		play_draft_bo3_button.pressed.connect(_on_play_draft_bo3_pressed)
		buttons_box.add_child(play_draft_bo3_button)
		if is_instance_valid(submit_button):
			buttons_box.move_child(play_draft_bo3_button, submit_button.get_index() + 1)
	if buttons_box.get_node_or_null("StartDraftRun") == null:
		start_draft_run_button = Button.new()
		start_draft_run_button.name = "StartDraftRun"
		start_draft_run_button.text = "ENTER 7-WIN DRAFT RUN"
		start_draft_run_button.visible = false
		start_draft_run_button.custom_minimum_size = Vector2(0, 48)
		start_draft_run_button.theme_type_variation = &"PrimaryButton"
		start_draft_run_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		start_draft_run_button.pressed.connect(_on_start_draft_run_pressed)
		buttons_box.add_child(start_draft_run_button)
		if is_instance_valid(play_draft_bo3_button):
			buttons_box.move_child(start_draft_run_button, play_draft_bo3_button.get_index() + 1)
		elif is_instance_valid(submit_button):
			buttons_box.move_child(start_draft_run_button, submit_button.get_index() + 1)

func _configure_mode_ui() -> void:
	var deck_name_edit := find_child("DeckName", true, false) as Control
	var draft_header := find_child("DraftHeader", true, false) as Label
	var save_btn := find_child("Save", true, false) as Control
	var load_btn := find_child("Load", true, false) as Control
	var new_btn := find_child("New", true, false) as Control
	var back_btn := find_child("Back", true, false) as Button
	if is_instance_valid(deck_name_edit):
		deck_name_edit.visible = not _draft_mode
	if is_instance_valid(zone_tabs_row):
		zone_tabs_row.visible = not _draft_mode
	var fmt_store = preload("res://src/MainMenu/FormatModeStore.gd")
	var is_sealed_pool: bool = _draft_mode and (fmt_store.is_sealed_mode() or _pool_total_cards() >= 60)
	if is_instance_valid(draft_header):
		draft_header.visible = _draft_mode
		if is_sealed_pool:
			draft_header.text = "SEALED RUN DECK (60-CARD POOL)" if _run_edit_mode else "6-PACK SEALED DECK (60-CARD POOL)"
		else:
			draft_header.text = "EDIT DRAFT RUN DECK" if _run_edit_mode else "DRAFT DECK"
	if is_instance_valid(submit_button):
		submit_button.visible = _draft_mode
		if _run_edit_mode:
			submit_button.text = "SAVE SEALED DECK" if is_sealed_pool else "SAVE RUN DECK"
		else:
			submit_button.text = "PLAY SEALED DECK" if is_sealed_pool else "PLAY DRAFT DECK"
	if is_instance_valid(play_draft_bo3_button):
		play_draft_bo3_button.visible = _draft_mode and not _run_edit_mode
		if is_sealed_pool:
			play_draft_bo3_button.text = "PLAY SEALED Bo3"
	if is_instance_valid(start_draft_run_button):
		start_draft_run_button.visible = _draft_mode and not _run_edit_mode
		if is_sealed_pool:
			start_draft_run_button.text = "START 7W/3L SEALED RUN"
	if is_instance_valid(back_btn):
		back_btn.text = "Back to Run" if _run_edit_mode else "Main Menu"
	if is_instance_valid(save_btn):
		save_btn.visible = not _draft_mode
	if is_instance_valid(load_btn):
		load_btn.visible = not _draft_mode
	if is_instance_valid(new_btn):
		new_btn.visible = not _draft_mode
	if is_instance_valid(copy_import_row):
		copy_import_row.visible = not _draft_mode
	if is_instance_valid(style_picker_button):
		style_picker_button.visible = not _draft_mode
	if is_instance_valid(clipboard_feedback_label):
		clipboard_feedback_label.visible = false
	if is_instance_valid(set_filter_button):
		set_filter_button.visible = not _draft_mode
	if is_instance_valid(error_label):
		error_label.visible = false
		error_label.text = ""

func _pool_total_cards() -> int:
	var total: int = 0
	for line in GS.draft_pool_decklist:
		var parts: PackedStringArray = str(line).split(";", false, 1)
		if parts.size() == 2:
			total += maxi(0, int(parts[0]))
	return total

func _init_draft_mode() -> void:
	GS.close_connections()
	_pool.clear()
	_selected.clear()
	_cards_by_key.clear()
	_deck_rows.clear()
	var is_sealed_pool: bool = _pool_total_cards() >= 60
	var auto_selected_count: int = 0
	for line in GS.draft_pool_decklist:
		var parts := str(line).split(";", false, 1)
		if parts.size() != 2 or int(parts[0]) <= 0:
			continue
		var quantity := int(parts[0])
		_pool[parts[1]] = quantity
		if _run_edit_mode:
			_selected[parts[1]] = 0
		elif is_sealed_pool:
			var take: int = mini(quantity, maxi(0, 35 - auto_selected_count))
			_selected[parts[1]] = take
			auto_selected_count += take
		else:
			_selected[parts[1]] = quantity
	if _run_edit_mode:
		var active_map := RunStateStore.parse_deck_map(RunStateStore.get_editing_run_active_deck())
		for key in _pool.keys():
			_selected[key] = clampi(int(active_map.get(key, 0)), 0, int(_pool[key]))
	for card in GS.draft_pool_cards:
		var key := _card_key(card)
		if _pool.has(key) and not _cards_by_key.has(key):
			_cards_by_key[key] = card
	if (GS.draft_id.is_empty() and not _run_edit_mode) or _pool.is_empty():
		_set_draft_error("No completed draft is available.")
		if is_instance_valid(submit_button):
			submit_button.disabled = true
		if is_instance_valid(play_draft_bo3_button):
			play_draft_bo3_button.disabled = true
		if is_instance_valid(start_draft_run_button):
			start_draft_run_button.disabled = true
		return
	_sync_draft_collection()
	_render_draft_deck()
	if _cards_by_key.size() < _pool.size():
		_load_missing_card_data()

func _card_key(card) -> String:
	return CS.canonical_card_key(card)

func _display_name(key: String) -> String:
	if _cards_by_key.has(key):
		return _cards_by_key[key].get_name()
	if GS.preview_catalogue.is_empty():
		var data = JSON.parse_string(FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json"))
		if data is Dictionary and data.get("cards") is Array:
			GS.preview_catalogue = data.cards
	for entry in GS.preview_catalogue:
		if entry is Dictionary and str(entry.get("id", "")) == key:
			return str(entry.get("name", key))
	return key.get_slice(".", 1).to_snake_case().replace("_", " ").capitalize()

func _load_missing_card_data() -> void:
	var socket := Websocket.new()
	GS.socket = socket
	socket.got_login_response.connect(func(): socket.get_collection())
	socket.got_collection.connect(_on_draft_catalogue_loaded)
	socket.connection_failed.connect(func(_reason: String): pass)
	socket.connect_to_server()

func _on_draft_catalogue_loaded(cards: Array) -> void:
	for card in cards:
		var key := _card_key(card)
		if _pool.has(key) and not _cards_by_key.has(key):
			_cards_by_key[key] = card
	_sync_draft_collection()
	_render_draft_deck()

func _sync_draft_collection() -> void:
	var remaining_cards := []
	for key in _sorted_pool_keys():
		if not _cards_by_key.has(key):
			continue
		var remaining := int(_pool.get(key, 0)) - int(_selected.get(key, 0))
		if remaining > 0:
			remaining_cards.append(_cards_by_key[key])
	GS.collection = remaining_cards
	GS.collection.sort_custom(CS.compare_color_cost_name_cardP)
	var coll := find_child("Collection", true, false)
	if is_instance_valid(coll):
		coll.populate()
	_refresh_collection_draft_badges()

func _sorted_pool_keys() -> Array:
	var keys := _pool.keys()
	keys.sort_custom(func(a, b):
		var color_a := _draft_color_key(a)
		var color_b := _draft_color_key(b)
		return color_a < color_b if color_a != color_b else a < b
	)
	return keys

func _draft_color_key(key: String) -> String:
	if _cards_by_key.has(key):
		var costs = _cards_by_key[key].get_knowledgeCost()
		if not costs.is_empty():
			return CS.to_knowledge_string(costs[0].get_knowledge())
	return "Z"

func _deck_size() -> int:
	if not _draft_mode:
		return GS.decklist.size()
	var total := 0
	for qty in _selected.values():
		total += int(qty)
	return total

func _render_draft_deck() -> void:
	if not is_instance_valid(deck_list):
		return
	_deck_rows.clear()
	deck_list.clear()
	for key in _sorted_pool_keys():
		var row = GS.DecklistCardScene.instantiate()
		deck_list.add_child(row)
		var qty := int(_selected[key])
		row.setup_draft_row(key, _display_name(key), _cards_by_key.get(key, null), qty, int(_pool[key]), _change_quantity)
		row.visible = qty > 0
		_deck_rows[key] = row
	_sync_draft_gs_decklist()
	update_deck_count()
	_refresh_collection_draft_badges()

func _change_quantity(key: String, delta: int) -> void:
	if not _draft_mode or not _pool.has(key):
		return
	var next_qty := clampi(int(_selected.get(key, 0)) + delta, 0, int(_pool[key]))
	if next_qty == int(_selected.get(key, 0)):
		return
	_selected[key] = next_qty
	if _deck_rows.has(key) and is_instance_valid(_deck_rows[key]):
		_deck_rows[key].update_draft_state(next_qty, int(_pool[key]))
		_deck_rows[key].visible = next_qty > 0
	_sync_draft_gs_decklist()
	update_deck_count()
	_sync_draft_collection()

func _sync_draft_gs_decklist() -> void:
	var built := []
	for key in _sorted_pool_keys():
		if _cards_by_key.has(key):
			for i in range(int(_selected.get(key, 0))):
				built.append(_cards_by_key[key])
	GS.decklist = built
	GS.decklist_changed = false

func _refresh_collection_draft_badges() -> void:
	if not _draft_mode:
		return
	var coll := find_child("Collection", true, false)
	if not is_instance_valid(coll):
		return
	for child in coll.get_children():
		if child.has_method("set_draft_counts") and child.get("card") != null:
			var key := _card_key(child.card)
			if _pool.has(key):
				child.set_draft_counts(int(_selected.get(key, 0)), int(_pool[key]))

func _set_draft_error(msg: String) -> void:
	if is_instance_valid(error_label):
		error_label.text = msg
		error_label.visible = not msg.is_empty()

func update_deck_count() -> void:
	if not _draft_mode:
		_update_zone_tab_visuals()
	if is_instance_valid(deck_analytics_panel):
		if _draft_mode:
			deck_analytics_panel.update_from_count_map(_selected)
		else:
			deck_analytics_panel.update_from_cards(get_active_zone_cards())
	if not is_instance_valid(deck_count_label):
		return
	var count := _deck_size()
	if _draft_mode:
		var valid := count >= MIN_DECK_SIZE and count <= MAX_DECK_SIZE
		deck_count_label.text = "%d / %d–%d cards" % [count, MIN_DECK_SIZE, MAX_DECK_SIZE]
		deck_count_label.add_theme_color_override("font_color", Color("#C8A24B") if valid else Color("#E07870"))
		if is_instance_valid(submit_button):
			submit_button.disabled = _submitted or not valid
		if is_instance_valid(play_draft_bo3_button):
			play_draft_bo3_button.disabled = _submitted or not valid
		if is_instance_valid(start_draft_run_button):
			start_draft_run_button.disabled = _submitted or not valid
		if not valid:
			_set_draft_error("Select between %d and %d cards." % [MIN_DECK_SIZE, MAX_DECK_SIZE])
		else:
			_set_draft_error("")
	else:
		var sb_count := Bo3StateStore.get_editor_sideboard().size()
		if sb_count > 0 or _active_zone == "sideboard":
			deck_count_label.text = "Main: %d cards  ·  SB: %d / %d" % [count, sb_count, CONSTRUCTED_MAX_SIDEBOARD]
		else:
			deck_count_label.text = "%d cards" % count
		var legal := count >= CONSTRUCTED_MIN_MAIN and sb_count <= CONSTRUCTED_MAX_SIDEBOARD
		deck_count_label.add_theme_color_override("font_color", Color("#C8A24B") if (legal or count == 0) else Color("#E07870"))

func update_page_status(current_page: int, max_page: int) -> void:
	if is_instance_valid(page_status_label):
		page_status_label.text = "Page %d / %d" % [current_page + 1, max_page + 1]

func _build_selected_draft_lines() -> Array:
	var lines: Array = []
	for key in _sorted_pool_keys():
		var qty := int(_selected.get(key, 0))
		if qty > 0:
			lines.append("%d;%s" % [qty, key])
	return lines

func _build_unused_draft_sideboard_lines() -> Array:
	var lines: Array = []
	for key in _sorted_pool_keys():
		var rem := int(_pool.get(key, 0)) - int(_selected.get(key, 0))
		if rem > 0:
			lines.append("%d;%s" % [rem, key])
	return lines

func _on_submit_draft_pressed() -> void:
	if not _draft_mode or _submitted:
		return
	var total := _deck_size()
	if total < MIN_DECK_SIZE or total > MAX_DECK_SIZE:
		_set_draft_error("Select between %d and %d cards." % [MIN_DECK_SIZE, MAX_DECK_SIZE])
		return
	var lines := _build_selected_draft_lines()
	_submitted = true
	if _run_edit_mode:
		RunStateStore.set_pending_run_deck_update(_editing_run_id, lines)
		RunStateStore.clear_draft_run_edit()
		RunStateStore.set_preferred_tab("draft")
		GS.draft_pool_decklist.clear()
		GS.draft_pool_cards.clear()
		get_tree().change_scene_to_file("res://src/Runs/TournamentRuns.tscn")
		return
	GS.game_decklist = lines
	Bo3StateStore.set_game_sideboard([])
	GS.queue_type = GS.Types.GameType.AI_DRAFT_GAME if GS.draft_is_ai else GS.Types.GameType.P2_DRAFT_GAME
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	get_tree().change_scene_to_file("res://src/GameBoard/GameBoard.tscn")

func _on_play_draft_bo3_pressed() -> void:
	if not _draft_mode or _run_edit_mode or _submitted:
		return
	var total := _deck_size()
	if total < MIN_DECK_SIZE or total > MAX_DECK_SIZE:
		_set_draft_error("Select between %d and %d cards." % [MIN_DECK_SIZE, MAX_DECK_SIZE])
		return
	var lines := _build_selected_draft_lines()
	var sb_lines := _build_unused_draft_sideboard_lines()
	_submitted = true
	GS.game_decklist = lines
	Bo3StateStore.set_game_sideboard(sb_lines)
	Bo3StateStore.set_registered_decks(lines, sb_lines)
	GS.queue_type = GS.Types.GameType.AI_BO3_DRAFT_GAME if GS.draft_is_ai else GS.Types.GameType.P2_BO3_DRAFT_GAME
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	get_tree().change_scene_to_file("res://src/GameBoard/GameBoard.tscn")

func _on_start_draft_run_pressed() -> void:
	if not _draft_mode or _run_edit_mode or _submitted:
		return
	var total := _deck_size()
	if total < MIN_DECK_SIZE or total > MAX_DECK_SIZE:
		_set_draft_error("Select between %d and %d cards." % [MIN_DECK_SIZE, MAX_DECK_SIZE])
		return
	var lines := _build_selected_draft_lines()
	_submitted = true
	RunStateStore.set_pending_start_draft_run(GS.draft_id, lines, Bo3StateStore.is_bo3_selected())
	RunStateStore.set_draft_for_tournament_run(false)
	RunStateStore.set_preferred_tab("draft")
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	get_tree().change_scene_to_file("res://src/Runs/TournamentRuns.tscn")

func _setup_mobile_layout():
	var main_container := find_child("MainContainer", true, false) as PanelContainer
	if is_instance_valid(main_container):
		var style := main_container.get_theme_stylebox("panel")
		if style != null:
			var dup := style.duplicate()
			_base_panel_margins = Vector4(
				dup.content_margin_left,
				dup.content_margin_top,
				dup.content_margin_right,
				dup.content_margin_bottom
			)
			main_container.add_theme_stylebox_override("panel", dup)
	var deck_scroll := find_child("DecklistScroll", true, false) as ScrollContainer
	if is_instance_valid(deck_scroll):
		TouchInput.attach_touch_scroll(deck_scroll)
	_apply_safe_area()

func _apply_safe_area():
	var main_container := find_child("MainContainer", true, false) as PanelContainer
	if not is_instance_valid(main_container):
		return
	var viewport_size := get_viewport_rect().size
	main_container.size = viewport_size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var style := main_container.get_theme_stylebox("panel")
	if style != null:
		style.content_margin_left = _base_panel_margins.x + float(safe["left"])
		style.content_margin_top = _base_panel_margins.y + float(safe["top"])
		style.content_margin_right = _base_panel_margins.z + float(safe["right"])
		style.content_margin_bottom = _base_panel_margins.w + float(safe["bottom"])

func got_collection(coll):
	# Collection tiles and the deck list read from the GS autoload.
	GS.collection = coll
	for card in GS.collection:
		if card != null and not CardVariantCatalog.has_nonstandard_cosmetics(card):
			CardVariantCatalog.apply_saved_preference_to_card(card)
	GS.collection.sort_custom(CS.compare_color_cost_name_cardP)
	_populate_subtype_options()
	if GS.has_meta("pending_edit_deck_summary"):
		var pending = GS.get_meta("pending_edit_deck_summary")
		GS.remove_meta("pending_edit_deck_summary")
		if pending is Dictionary and not pending.is_empty():
			load_deck_summary(pending)
	find_child("Collection").populate()

func _process(_delta):
	if GS.socket:
		GS.socket._process(_delta)
	if GS.gameSocket:
		GS.gameSocket._process(_delta)

func request_collection():
	GS.socket.get_collection()

func _exit_tree():
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	GS.close_connections()
