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
var _touch_index := -1
var _touch_start := Vector2.ZERO

func _ready():
	theme = O.get_active_theme()
	var backdrop := StyleBoxFlat.new()
	backdrop.bg_color = Color(0.02, 0.025, 0.03, 0.86)
	backdrop.content_margin_left = 12.0
	backdrop.content_margin_right = 12.0
	backdrop.content_margin_top = 12.0
	backdrop.content_margin_bottom = 12.0
	add_theme_stylebox_override("panel", backdrop)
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
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	_layout_dialog()
	get_viewport().size_changed.connect(_layout_dialog)
	set_size(get_viewport_rect().size)
	hide()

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
	if GS.popup_cards.is_empty():
		if popup_setup:
			cards.clear()
		popup_setup = false
		displayed_cards.clear()
		displayed_message = ""
		GS.popup_discard_pile = false
		cards.set_discard_layout(false)
		hide()
	elif not popup_setup or displayed_cards != GS.popup_cards or displayed_message != GS.popup_message:
		cards.clear()
		cards.set_discard_layout(GS.popup_discard_pile)
		find_child("PopupText", true, false).text = GS.popup_message
		if GS.ability_selection_popup:
			for entry in GS.popup_cards:
				cards.add_child(entry)
		else:
			cards.populate(GS.popup_cards)
		displayed_cards = GS.popup_cards.duplicate()
		displayed_message = GS.popup_message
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
	if GS.popup_discard_pile:
		if SS.select_from_type == null:
			if not SS.selection_id.is_empty():
				SS.clear_selection_data()
			GS.clear_popup()
	elif not SS.is_selecting():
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
