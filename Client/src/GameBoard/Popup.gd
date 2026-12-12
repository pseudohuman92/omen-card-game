extends PanelContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MODAL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const HEADER_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const CLOSE_ICON = preload("res://assets/ui/kit/icons/png_64/ui_icon_close_64.png")
const MAIN_THEME = preload("res://src/Themes/MainTheme.tres")

var popup_setup = false
var displayed_cards = []
var displayed_message = ""
var _dialog: PanelContainer
var _close_button: Button
var _zone_toolbar: HBoxContainer
var _void_tab_button: Button
var _purged_tab_button: Button
var _count_badge_label: Label
var _sort_option: OptionButton
var _empty_label: Label
var _sort_mode: int = 0 # 0=Order, 1=Cost, 2=Name, 3=Type
var _zone_viewer_forced_open := false
var _touch_index := -1
var _touch_start := Vector2.ZERO

const SORT_LABELS := ["Sort: Order", "Sort: Cost", "Sort: Name", "Sort: Type"]

func _ready():
	theme = O.get_active_theme()
	var tm := preload("res://src/Themes/ThemeManager.gd")
	add_theme_stylebox_override("panel", tm.make_textured_panel("scrim", Color.WHITE, 12.0, 12.0))
	var card_area := find_child("CardArea", true, false) as Control
	var overlay := Control.new()
	overlay.name = "PopupOverlay"
	overlay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	card_area.get_parent().remove_child(card_area)
	add_child(overlay)
	_dialog = PanelContainer.new()
	_dialog.name = "DiscardDialog"
	_dialog.mouse_filter = Control.MOUSE_FILTER_STOP
	_dialog.theme = O.get_active_theme()
	_dialog.add_theme_stylebox_override("panel", MODAL_STYLE)
	overlay.add_child(_dialog)
	var inner_margin := MarginContainer.new()
	inner_margin.name = "DialogMargin"
	inner_margin.add_theme_constant_override("margin_left", 20)
	inner_margin.add_theme_constant_override("margin_top", 16)
	inner_margin.add_theme_constant_override("margin_right", 20)
	inner_margin.add_theme_constant_override("margin_bottom", 16)
	_dialog.add_child(inner_margin)
	inner_margin.add_child(card_area)
	var top_spacer := card_area.get_node_or_null("Control") as Control
	if is_instance_valid(top_spacer):
		top_spacer.size_flags_vertical = Control.SIZE_FILL
		top_spacer.visible = false
	var scroll := card_area.find_child("ScrollContainer", true, false) as ScrollContainer
	if is_instance_valid(scroll):
		scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
		scroll.size_flags_stretch_ratio = 1.0
		TouchInput.attach_touch_scroll(scroll)
	var button_bar := card_area.get_node_or_null("HBoxContainer") as Control
	if is_instance_valid(button_bar):
		button_bar.size_flags_vertical = Control.SIZE_FILL
	for button_name in ["Submit", "Cancel"]:
		var btn := card_area.find_child(button_name, true, false) as Button
		if is_instance_valid(btn):
			btn.custom_minimum_size = Vector2(maxf(btn.custom_minimum_size.x, 140.0), maxf(btn.custom_minimum_size.y, 48.0))
			if button_name == "Submit":
				btn.theme_type_variation = &"PrimaryButton"
	var title := find_child("PopupText", true, false) as Label
	if is_instance_valid(title):
		var title_parent := title.get_parent()
		var title_index := title.get_index()
		var header_row := HBoxContainer.new()
		header_row.name = "PopupHeaderRow"
		header_row.add_theme_constant_override("separation", 12)
		title_parent.remove_child(title)
		title_parent.add_child(header_row)
		title_parent.move_child(header_row, title_index)
		if title.label_settings:
			var title_settings := title.label_settings.duplicate() as LabelSettings
			title_settings.font_size = 22
			title.label_settings = title_settings
		title.add_theme_stylebox_override("normal", HEADER_STYLE)
		title.custom_minimum_size = Vector2(0.0, 52.0)
		title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		header_row.add_child(title)
		_close_button = Button.new()
		_close_button.name = "ClosePopupButton"
		_close_button.text = "CLOSE"
		_close_button.icon = CLOSE_ICON
		_close_button.expand_icon = true
		_close_button.custom_minimum_size = Vector2(112.0, 48.0)
		_close_button.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		_close_button.pressed.connect(_dismiss_on_backdrop)
		header_row.add_child(_close_button)
		_build_zone_toolbar(title_parent, header_row.get_index() + 1)
	_build_empty_label(card_area, scroll)
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	_layout_dialog()
	get_viewport().size_changed.connect(_layout_dialog)
	set_size(get_viewport_rect().size)
	hide()

func _build_zone_toolbar(parent: Node, insert_idx: int) -> void:
	var tm := preload("res://src/Themes/ThemeManager.gd")
	var nav_font: Font = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
	_zone_toolbar = HBoxContainer.new()
	_zone_toolbar.name = "PopupZoneToolbar"
	_zone_toolbar.add_theme_constant_override("separation", 10)
	_zone_toolbar.visible = false
	parent.add_child(_zone_toolbar)
	parent.move_child(_zone_toolbar, insert_idx)

	_void_tab_button = Button.new()
	_void_tab_button.name = "PopupVoidTabButton"
	_void_tab_button.text = "DISCARD (0)"
	_void_tab_button.custom_minimum_size = Vector2(138.0, 44.0)
	_void_tab_button.add_theme_font_override("font", nav_font)
	_void_tab_button.add_theme_font_size_override("font_size", 16)
	_void_tab_button.pressed.connect(_on_zone_tab_pressed.bind("discard"))
	_zone_toolbar.add_child(_void_tab_button)

	_purged_tab_button = Button.new()
	_purged_tab_button.name = "PopupPurgedTabButton"
	_purged_tab_button.text = "PURGED (0)"
	_purged_tab_button.custom_minimum_size = Vector2(132.0, 44.0)
	_purged_tab_button.add_theme_font_override("font", nav_font)
	_purged_tab_button.add_theme_font_size_override("font_size", 16)
	_purged_tab_button.pressed.connect(_on_zone_tab_pressed.bind("purged"))
	_zone_toolbar.add_child(_purged_tab_button)

	var count_pill := PanelContainer.new()
	count_pill.name = "PopupCountBadge"
	count_pill.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	count_pill.add_theme_stylebox_override("panel", tm.make_textured_pill(Color(0.95, 0.90, 0.78, 0.96), 12.0, 4.0))
	_count_badge_label = Label.new()
	_count_badge_label.name = "PopupCountLabel"
	_count_badge_label.text = "0 CARDS"
	_count_badge_label.add_theme_font_override("font", nav_font)
	_count_badge_label.add_theme_font_size_override("font_size", 15)
	_count_badge_label.add_theme_color_override("font_color", Color("#F3DFA8"))
	count_pill.add_child(_count_badge_label)
	_zone_toolbar.add_child(count_pill)

	var spacer := Control.new()
	spacer.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	spacer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_zone_toolbar.add_child(spacer)

	_sort_option = OptionButton.new()
	_sort_option.name = "PopupSortOption"
	_sort_option.custom_minimum_size = Vector2(168.0, 44.0)
	for i in range(SORT_LABELS.size()):
		_sort_option.add_item(SORT_LABELS[i], i)
	_sort_option.selected = _sort_mode
	_sort_option.item_selected.connect(_on_sort_selected)
	_zone_toolbar.add_child(_sort_option)

func _build_empty_label(card_area: Control, scroll: Control) -> void:
	_empty_label = Label.new()
	_empty_label.name = "PopupEmptyLabel"
	_empty_label.text = "No cards in this zone."
	_empty_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_empty_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_empty_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_empty_label.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_empty_label.add_theme_font_override("font", preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres"))
	_empty_label.add_theme_font_size_override("font_size", 22)
	_empty_label.add_theme_color_override("font_color", Color("#B6B9B7"))
	_empty_label.visible = false
	card_area.add_child(_empty_label)
	if is_instance_valid(scroll):
		card_area.move_child(_empty_label, scroll.get_index() + 1)

func open_zone_viewer(owner: String, tab: String = "discard") -> void:
	GS.popup_discard_pile = true
	GS.ability_selection_popup = false
	GS.popup_zone_owner = owner
	GS.popup_zone_tab = "purged" if tab == "purged" else "discard"
	_zone_viewer_forced_open = true
	_sync_zone_tab_cards()
	popup_setup = false
	show()

func set_sort_mode(mode: int) -> void:
	_sort_mode = clampi(mode, 0, SORT_LABELS.size() - 1)
	if is_instance_valid(_sort_option) and _sort_option.selected != _sort_mode:
		_sort_option.select(_sort_mode)
	if popup_setup or _zone_viewer_forced_open:
		_rebuild_popup_cards()

func _on_sort_selected(index: int) -> void:
	SFX.play(&"ui_confirm")
	set_sort_mode(index)

func _on_zone_tab_pressed(tab: String) -> void:
	var normalized_tab := "purged" if tab == "purged" else "discard"
	if GS.popup_zone_tab == normalized_tab:
		return
	SFX.play(&"ui_confirm")
	GS.popup_zone_tab = normalized_tab
	_zone_viewer_forced_open = true
	_sync_zone_tab_cards()
	_rebuild_popup_cards()

func _sync_zone_tab_cards() -> void:
	if GS.gameState == null or GS.popup_zone_owner.is_empty():
		return
	var is_opp := GS.popup_zone_owner == "opponent"
	var owner_label := "Opponent's" if is_opp else "Player's"
	var discard_cards: Array = GS.gameState.get_opponent().get_discardPile() if is_opp else GS.gameState.get_player().get_discardPile()
	var purged_cards: Array = GS.popup_purged_cards
	if GS.popup_zone_tab == "purged":
		GS.popup_message = "%s Purged (%d)" % [owner_label, purged_cards.size()]
		GS.popup_cards = purged_cards.duplicate()
	else:
		GS.popup_message = "%s Discard (%d)" % [owner_label, discard_cards.size()]
		GS.popup_cards = discard_cards.duplicate()

func _sorted_cards(raw_cards: Array) -> Array:
	if raw_cards.size() <= 1 or _sort_mode == 0 or GS.ability_selection_popup:
		return raw_cards.duplicate()
	var copy := raw_cards.duplicate()
	match _sort_mode:
		1: # Cost
			copy.sort_custom(func(a, b): return CS.compare_cost_name_cardP(a, b))
		2: # Name
			copy.sort_custom(func(a, b):
				return str(a.get_name()).naturalnocasecmp_to(str(b.get_name())) < 0
			)
		3: # Type
			copy.sort_custom(func(a, b):
				var ta := str(a.get_types()[0]) if not a.get_types().is_empty() else ""
				var tb := str(b.get_types()[0]) if not b.get_types().is_empty() else ""
				var cmp := ta.naturalnocasecmp_to(tb)
				if cmp != 0:
					return cmp < 0
				return CS.compare_cost_name_cardP(a, b)
			)
	return copy

func _update_zone_toolbar() -> void:
	if not is_instance_valid(_zone_toolbar):
		return
	var show_toolbar: bool = (GS.popup_discard_pile or not GS.popup_cards.is_empty()) and not GS.ability_selection_popup
	_zone_toolbar.visible = show_toolbar
	if not show_toolbar:
		return
	var has_owner: bool = GS.popup_discard_pile and not GS.popup_zone_owner.is_empty() and GS.gameState != null
	if is_instance_valid(_void_tab_button):
		_void_tab_button.visible = has_owner
	if is_instance_valid(_purged_tab_button):
		_purged_tab_button.visible = has_owner
	if has_owner:
		var is_opp := GS.popup_zone_owner == "opponent"
		var discard_count: int = (GS.gameState.get_opponent().get_discardPile() if is_opp else GS.gameState.get_player().get_discardPile()).size()
		var purged_count: int = GS.popup_purged_cards.size()
		_void_tab_button.text = "DISCARD (%d)" % discard_count
		_purged_tab_button.text = "PURGED (%d)" % purged_count
		_void_tab_button.theme_type_variation = &"PrimaryButton" if GS.popup_zone_tab != "purged" else &"GhostButton"
		_purged_tab_button.theme_type_variation = &"PrimaryButton" if GS.popup_zone_tab == "purged" else &"GhostButton"
	if is_instance_valid(_count_badge_label):
		var c := GS.popup_cards.size()
		_count_badge_label.text = "%d CARD%s" % [c, "" if c == 1 else "S"]

func _rebuild_popup_cards() -> void:
	var cards = find_child("Cards", true, false)
	var scroll := find_child("ScrollContainer", true, false) as Control
	cards.clear()
	cards.set_discard_layout(GS.popup_discard_pile)
	find_child("PopupText", true, false).text = GS.popup_message
	if GS.ability_selection_popup:
		for entry in GS.popup_cards:
			cards.add_child(entry)
	elif not GS.popup_cards.is_empty():
		cards.populate(_sorted_cards(GS.popup_cards))
	displayed_cards = GS.popup_cards.duplicate()
	displayed_message = GS.popup_message
	if is_instance_valid(_empty_label):
		var is_empty: bool = GS.popup_cards.is_empty()
		_empty_label.visible = is_empty
		if is_empty:
			_empty_label.text = "No purged cards yet." if GS.popup_zone_tab == "purged" else "Discard is empty."
		if is_instance_valid(scroll):
			scroll.visible = not is_empty
	_update_zone_toolbar()

func _exit_tree():
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var active_theme := O.get_active_theme()
	if is_instance_valid(_dialog):
		_dialog.theme = active_theme
		if active_theme.has_stylebox("panel", "ModalPanel"):
			_dialog.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ModalPanel"))

func _layout_dialog():
	if not is_instance_valid(_dialog):
		return
	var viewport_size := get_viewport_rect().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var safe_left := float(safe["left"])
	var safe_top := float(safe["top"])
	var safe_right := float(safe["right"])
	var safe_bottom := float(safe["bottom"])
	var usable_w := maxf(320.0, viewport_size.x - safe_left - safe_right - 32.0)
	var usable_h := maxf(240.0, viewport_size.y - safe_top - safe_bottom - 32.0)
	var target_w := minf(usable_w, maxf(640.0, viewport_size.x * 0.82))
	var target_h := minf(usable_h, maxf(440.0, viewport_size.y * 0.78))
	_dialog.size = Vector2(target_w, target_h)
	_dialog.position = Vector2(
		safe_left + (viewport_size.x - safe_left - safe_right - target_w) * 0.5,
		safe_top + (viewport_size.y - safe_top - safe_bottom - target_h) * 0.5
	)
	set_size(viewport_size)

func _update_close_button_visibility() -> void:
	if not is_instance_valid(_close_button):
		return
	var can_close: bool = (GS.popup_discard_pile and SS.select_from_type == null) or (not GS.popup_discard_pile and not SS.is_selecting())
	_close_button.visible = can_close

func _process(_delta):
	var cards = find_child("Cards", true, false)
	if GS.popup_cards.is_empty() and not _zone_viewer_forced_open:
		if popup_setup:
			cards.clear()
		popup_setup = false
		displayed_cards.clear()
		displayed_message = ""
		GS.popup_discard_pile = false
		cards.set_discard_layout(false)
		if is_instance_valid(_empty_label):
			_empty_label.visible = false
		var scroll := find_child("ScrollContainer", true, false) as Control
		if is_instance_valid(scroll):
			scroll.visible = true
		hide()
	elif not popup_setup or displayed_cards != GS.popup_cards or displayed_message != GS.popup_message:
		_rebuild_popup_cards()
		var was_visible := visible
		popup_setup = true
		_update_close_button_visibility()
		show()
		if not was_visible:
			var MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
			MotionTokens.animate_modal_open(self, null, _dialog, 0.18)
	if popup_setup:
		find_child("PopupText", true, false).text = GS.popup_message
		_update_close_button_visibility()

func _dismiss_on_backdrop():
	if GS.popup_discard_pile or _zone_viewer_forced_open:
		if SS.select_from_type == null:
			if not SS.selection_id.is_empty():
				SS.clear_selection_data()
			_zone_viewer_forced_open = false
			GS.clear_popup()
	elif not SS.is_selecting():
		_zone_viewer_forced_open = false
		GS.clear_popup()

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		_dismiss_on_backdrop()
		return
	if event is InputEventScreenTouch:
		if event.pressed:
			if _touch_index == -1:
				_touch_index = event.index
				_touch_start = event.position
		elif event.index == _touch_index:
			var start_pos := _touch_start
			_touch_index = -1
			if not TouchInput.is_touch_canceled(event) \
					and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD:
				_dismiss_on_backdrop()
				accept_event()
