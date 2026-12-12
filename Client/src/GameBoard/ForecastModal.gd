extends CanvasLayer
## Dark Low Fantasy Magic Arena-style visual Forecast modal.
## Displays real CardScene views with right-click zoom preview, ordered Top of Deck
## and Bottom of Deck zones, drag/click/reorder controls, and zero cancel-softlock risk.

signal confirmed
signal canceled
signal order_submitted(top_ids: Array, bottom_ids: Array)

const MODAL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const HEADING_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

const CARD_DISPLAY_SIZE := Vector2(160.0, 224.0)

var _decision_id := ""
var _top_cards: Array = []
var _bottom_cards: Array = []
var _submitted := false

var _root_control: Control
var _backdrop: ColorRect
var _panel: PanelContainer
var _top_cards_row: HBoxContainer
var _bottom_cards_row: HBoxContainer
var _top_empty_label: Label
var _bottom_empty_label: Label
var _top_count_label: Label
var _bottom_count_label: Label
var _confirm_button: Button

func setup(cards: Array, decision_id: String = "") -> void:
	name = "ForecastModal"
	layer = 135
	_decision_id = decision_id
	_submitted = false
	_top_cards = cards.duplicate()
	_bottom_cards = []
	_build_ui()
	_rebuild_zones()
	MotionTokens.animate_modal_open(self, _backdrop, _panel, 0.16)

func get_decision_id() -> String:
	return _decision_id

func get_top_card_ids() -> Array[String]:
	var ids: Array[String] = []
	for c in _top_cards:
		if c != null:
			ids.append(str(c.get_id()))
	return ids

func get_bottom_card_ids() -> Array[String]:
	var ids: Array[String] = []
	for c in _bottom_cards:
		if c != null:
			ids.append(str(c.get_id()))
	return ids

func move_to_bottom(card_id: String) -> bool:
	for i in range(_top_cards.size()):
		if str(_top_cards[i].get_id()) == card_id:
			_bottom_cards.append(_top_cards.pop_at(i))
			_rebuild_zones()
			return true
	return false

func move_to_top(card_id: String) -> bool:
	for i in range(_bottom_cards.size()):
		if str(_bottom_cards[i].get_id()) == card_id:
			_top_cards.append(_bottom_cards.pop_at(i))
			_rebuild_zones()
			return true
	return false

func reorder_in_zone(zone: String, from_index: int, to_index: int) -> bool:
	var arr: Array = _top_cards if zone == "top" else _bottom_cards
	if from_index < 0 or from_index >= arr.size():
		return false
	var target := clampi(to_index, 0, arr.size() - 1)
	if target == from_index:
		return false
	var item = arr.pop_at(from_index)
	arr.insert(target, item)
	_rebuild_zones()
	return true

func confirm() -> void:
	_submit(false)

func cancel() -> void:
	_submit(true)

func _submit(from_cancel: bool) -> void:
	if _submitted:
		return
	_submitted = true
	var top_ids := get_top_card_ids()
	var bottom_ids := get_bottom_card_ids()
	order_submitted.emit(top_ids, bottom_ids)
	if from_cancel:
		canceled.emit()
	else:
		confirmed.emit()

func _build_ui() -> void:
	_root_control = Control.new()
	_root_control.name = "ForecastRoot"
	_root_control.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_root_control.mouse_filter = Control.MOUSE_FILTER_STOP
	_root_control.theme = O.get_active_theme()
	add_child(_root_control)

	_backdrop = ColorRect.new()
	_backdrop.name = "ForecastBackdrop"
	_backdrop.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_backdrop.color = Color(0.02, 0.025, 0.03, 0.84)
	_backdrop.mouse_filter = Control.MOUSE_FILTER_STOP
	_root_control.add_child(_backdrop)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_root_control.add_child(center)

	_panel = PanelContainer.new()
	_panel.name = "ForecastPanel"
	_panel.custom_minimum_size = Vector2(880, 0)
	_panel.add_theme_stylebox_override("panel", MODAL_STYLE)
	center.add_child(_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 24)
	margin.add_theme_constant_override("margin_right", 24)
	margin.add_theme_constant_override("margin_top", 20)
	margin.add_theme_constant_override("margin_bottom", 20)
	_panel.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 14)
	margin.add_child(vbox)

	var header := VBoxContainer.new()
	header.add_theme_constant_override("separation", 4)
	vbox.add_child(header)

	var title := Label.new()
	title.name = "ForecastTitle"
	title.text = "FORECAST"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_override("font", HEADING_FONT)
	title.add_theme_font_size_override("font_size", 30)
	title.add_theme_color_override("font_color", Color("#E8C86E"))
	header.add_child(title)

	var subtitle := Label.new()
	subtitle.name = "ForecastSubtitle"
	subtitle.text = "Order cards for the Top of Deck (leftmost is drawn next), or move any to the Bottom. Right-click any card to inspect."
	subtitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	subtitle.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	subtitle.add_theme_font_override("font", BODY_FONT)
	subtitle.add_theme_font_size_override("font_size", 16)
	subtitle.add_theme_color_override("font_color", Color("#C4C8C6"))
	header.add_child(subtitle)

	var top_section := _build_zone_box("TopZone", "TOP OF DECK  ·  DRAWN NEXT →", Color("#C8A24B"))
	vbox.add_child(top_section["panel"])
	_top_cards_row = top_section["row"]
	_top_empty_label = top_section["empty"]
	_top_count_label = top_section["count"]

	var bottom_section := _build_zone_box("BottomZone", "BOTTOM OF DECK", Color("#68A8C8"))
	vbox.add_child(bottom_section["panel"])
	_bottom_cards_row = bottom_section["row"]
	_bottom_empty_label = bottom_section["empty"]
	_bottom_count_label = bottom_section["count"]

	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_CENTER
	footer.add_theme_constant_override("separation", 12)
	vbox.add_child(footer)

	_confirm_button = Button.new()
	_confirm_button.name = "ConfirmForecastButton"
	_confirm_button.text = "CONFIRM ORDER"
	_confirm_button.theme_type_variation = &"PrimaryButton"
	_confirm_button.custom_minimum_size = Vector2(240, 48)
	_confirm_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	_confirm_button.add_theme_font_override("font", HEADING_FONT)
	_confirm_button.add_theme_font_size_override("font_size", 20)
	_confirm_button.pressed.connect(confirm)
	footer.add_child(_confirm_button)

func _build_zone_box(zone_name: String, heading_text: String, accent: Color) -> Dictionary:
	var panel := PanelContainer.new()
	panel.name = zone_name
	panel.custom_minimum_size = Vector2(820, 296)
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.06, 0.075, 0.09, 0.94)
	style.border_color = accent
	style.set_border_width_all(1)
	style.set_corner_radius_all(6)
	style.content_margin_left = 14.0
	style.content_margin_right = 14.0
	style.content_margin_top = 10.0
	style.content_margin_bottom = 12.0
	panel.add_theme_stylebox_override("panel", style)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 8)
	panel.add_child(vbox)

	var header_row := HBoxContainer.new()
	vbox.add_child(header_row)

	var heading := Label.new()
	heading.text = heading_text
	heading.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	heading.add_theme_font_override("font", HEADING_FONT)
	heading.add_theme_font_size_override("font_size", 18)
	heading.add_theme_color_override("font_color", accent)
	header_row.add_child(heading)

	var count_lbl := Label.new()
	count_lbl.name = zone_name + "Count"
	count_lbl.text = "0 cards"
	count_lbl.add_theme_font_override("font", HEADING_FONT)
	count_lbl.add_theme_font_size_override("font_size", 16)
	count_lbl.add_theme_color_override("font_color", Color("#9EA6AA"))
	header_row.add_child(count_lbl)

	var scroll := ScrollContainer.new()
	scroll.custom_minimum_size = Vector2(0, 258)
	scroll.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	vbox.add_child(scroll)

	var row := HBoxContainer.new()
	row.name = zone_name + "Cards"
	row.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 16)
	scroll.add_child(row)

	var empty_lbl := Label.new()
	empty_lbl.name = zone_name + "Empty"
	empty_lbl.text = "No cards placed here"
	empty_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	empty_lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	empty_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	empty_lbl.custom_minimum_size = Vector2(0, 220)
	empty_lbl.add_theme_font_override("font", BODY_FONT)
	empty_lbl.add_theme_font_size_override("font_size", 16)
	empty_lbl.add_theme_color_override("font_color", Color("#6C747A"))
	row.add_child(empty_lbl)

	return {"panel": panel, "row": row, "empty": empty_lbl, "count": count_lbl}

func _rebuild_zones() -> void:
	_populate_zone(_top_cards_row, _top_empty_label, _top_count_label, _top_cards, "top")
	_populate_zone(_bottom_cards_row, _bottom_empty_label, _bottom_count_label, _bottom_cards, "bottom")

func _populate_zone(row: HBoxContainer, empty_lbl: Label, count_lbl: Label, cards: Array, zone: String) -> void:
	if not is_instance_valid(row):
		return
	for child in row.get_children():
		if child != empty_lbl:
			row.remove_child(child)
			child.queue_free()
	if is_instance_valid(count_lbl):
		count_lbl.text = "%d card%s" % [cards.size(), "" if cards.size() == 1 else "s"]
	if is_instance_valid(empty_lbl):
		empty_lbl.visible = cards.is_empty()
	for i in range(cards.size()):
		var card_obj = cards[i]
		row.add_child(_build_card_slot(card_obj, i, cards.size(), zone))

func _build_card_slot(card_obj, index: int, total: int, zone: String) -> Control:
	var cid := str(card_obj.get_id())
	var slot := VBoxContainer.new()
	slot.name = "ForecastCardSlot_%s" % cid.replace("-", "")
	slot.add_theme_constant_override("separation", 6)
	slot.alignment = BoxContainer.ALIGNMENT_CENTER

	var card_wrap := Control.new()
	card_wrap.custom_minimum_size = CARD_DISPLAY_SIZE
	card_wrap.size = CARD_DISPLAY_SIZE
	card_wrap.mouse_filter = Control.MOUSE_FILTER_STOP
	card_wrap.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	card_wrap.gui_input.connect(_on_card_slot_input.bind(card_obj, zone))
	slot.add_child(card_wrap)

	var view = GS.CardScene.instantiate()
	view.name = "ForecastCardView"
	card_wrap.add_child(view)
	view.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	view.setup(card_obj, false)
	var base_w: float = maxf(1.0, view.size.x)
	var fit_scale: float = CARD_DISPLAY_SIZE.x / base_w
	view.position = Vector2.ZERO
	view.scale = Vector2.ONE * fit_scale
	var internal = view.find_child("InternalContainer", true, false)
	if internal != null:
		internal.display = true
	_ignore_mouse_recursive(view)

	var order_badge := PanelContainer.new()
	order_badge.name = "OrderBadge"
	order_badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
	order_badge.position = Vector2(CARD_DISPLAY_SIZE.x - 36.0, 4.0)
	order_badge.size = Vector2(32.0, 24.0)
	order_badge.z_index = 10
	var b_style := StyleBoxFlat.new()
	b_style.bg_color = Color("#12171BE8")
	b_style.border_color = Color("#C8A24B") if zone == "top" else Color("#68A8C8")
	b_style.set_border_width_all(1)
	b_style.set_corner_radius_all(4)
	order_badge.add_theme_stylebox_override("panel", b_style)
	var b_lbl := Label.new()
	b_lbl.text = "#%d" % (index + 1)
	b_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	b_lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	b_lbl.add_theme_font_override("font", HEADING_FONT)
	b_lbl.add_theme_font_size_override("font_size", 14)
	b_lbl.add_theme_color_override("font_color", Color("#F6F2E8"))
	b_lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
	order_badge.add_child(b_lbl)
	card_wrap.add_child(order_badge)

	var controls := HBoxContainer.new()
	controls.alignment = BoxContainer.ALIGNMENT_CENTER
	controls.add_theme_constant_override("separation", 4)
	slot.add_child(controls)

	if total > 1:
		var left_btn := Button.new()
		left_btn.name = "MoveLeftButton"
		left_btn.text = "◀"
		left_btn.custom_minimum_size = Vector2(30, 28)
		left_btn.disabled = index == 0
		left_btn.theme_type_variation = &"GhostButton"
		left_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		left_btn.pressed.connect(func(): reorder_in_zone(zone, index, index - 1))
		controls.add_child(left_btn)

	var toggle_btn := Button.new()
	toggle_btn.name = "ToggleZoneButton"
	toggle_btn.text = "↓ BOTTOM" if zone == "top" else "↑ TOP"
	toggle_btn.custom_minimum_size = Vector2(88, 28)
	toggle_btn.theme_type_variation = &"GhostButton"
	toggle_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	toggle_btn.add_theme_font_override("font", HEADING_FONT)
	toggle_btn.add_theme_font_size_override("font_size", 13)
	toggle_btn.pressed.connect(func():
		if zone == "top":
			move_to_bottom(cid)
		else:
			move_to_top(cid)
	)
	controls.add_child(toggle_btn)

	if total > 1:
		var right_btn := Button.new()
		right_btn.name = "MoveRightButton"
		right_btn.text = "▶"
		right_btn.custom_minimum_size = Vector2(30, 28)
		right_btn.disabled = index >= total - 1
		right_btn.theme_type_variation = &"GhostButton"
		right_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		right_btn.pressed.connect(func(): reorder_in_zone(zone, index, index + 1))
		controls.add_child(right_btn)

	return slot

func _on_card_slot_input(event: InputEvent, card_obj, zone: String) -> void:
	if event is InputEventMouseButton and event.pressed:
		if event.button_index == MOUSE_BUTTON_RIGHT:
			GS.show_card_preview(card_obj, false, false)
			get_viewport().set_input_as_handled()
		elif event.button_index == MOUSE_BUTTON_LEFT:
			if zone == "top":
				move_to_bottom(str(card_obj.get_id()))
			else:
				move_to_top(str(card_obj.get_id()))
			get_viewport().set_input_as_handled()

func _ignore_mouse_recursive(node: Node) -> void:
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for child in node.get_children():
		_ignore_mouse_recursive(child)

func _unhandled_key_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		if event.keycode == KEY_ESCAPE:
			# Forecast is mandatory on the server; Escape submits the current order to prevent softlock.
			get_viewport().set_input_as_handled()
			cancel()
		elif event.keycode == KEY_ENTER or event.keycode == KEY_KP_ENTER:
			get_viewport().set_input_as_handled()
			confirm()
