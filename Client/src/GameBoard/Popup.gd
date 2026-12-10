extends PanelContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const POPUP_BANNER = preload("res://assets/ui/library/panels/radar_transparent.png")

var popup_setup = false
var displayed_cards = []
var displayed_message = ""
var _dialog: PanelContainer
var _touch_index := -1
var _touch_start := Vector2.ZERO

func _ready():
	var backdrop := StyleBoxFlat.new()
	backdrop.bg_color = Color(0.02, 0.025, 0.03, 0.88)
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
	var dialog_style := StyleBoxFlat.new()
	dialog_style.bg_color = Color("#171b1f")
	dialog_style.border_color = Color("#9b8271")
	dialog_style.set_border_width_all(3)
	dialog_style.set_corner_radius_all(6)
	dialog_style.set_content_margin_all(18)
	_dialog.add_theme_stylebox_override("panel", dialog_style)
	overlay.add_child(_dialog)
	_dialog.add_child(card_area)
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
	_layout_dialog()
	get_viewport().size_changed.connect(_layout_dialog)
	var title := find_child("PopupText", true, false) as Label
	if title:
		if title.label_settings:
			var title_settings := title.label_settings.duplicate() as LabelSettings
			title_settings.font_size = 22
			title.label_settings = title_settings
		var banner := StyleBoxTexture.new()
		banner.texture = POPUP_BANNER
		banner.texture_margin_left = 30.0
		banner.texture_margin_right = 30.0
		banner.texture_margin_top = 12.0
		banner.texture_margin_bottom = 12.0
		banner.content_margin_left = 26.0
		banner.content_margin_right = 26.0
		banner.content_margin_top = 12.0
		banner.content_margin_bottom = 12.0
		title.add_theme_stylebox_override("normal", banner)
		title.custom_minimum_size = Vector2(800.0, 72.0)
		title.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
		title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	set_size(get_viewport_rect().size)
	hide()

func _layout_dialog():
	if not is_instance_valid(_dialog):
		return
	var viewport_size := get_viewport_rect().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var left_pad := 16.0 + float(safe["left"])
	var top_pad := 16.0 + float(safe["top"])
	var right_pad := 16.0 + float(safe["right"])
	var bottom_pad := 16.0 + float(safe["bottom"])
	_dialog.size = Vector2(
		maxf(320.0, viewport_size.x - left_pad - right_pad),
		maxf(240.0, viewport_size.y - top_pad - bottom_pad)
	)
	_dialog.position = Vector2(left_pad, top_pad)
	set_size(viewport_size)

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
		popup_setup = true
		show()
	if popup_setup:
		find_child("PopupText", true, false).text = GS.popup_message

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
