extends Control

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const FACTION_ACCENTS := {
	"B": Color("#7CC0E4"),
	"G": Color("#84C497"),
	"P": Color("#C49CDC"),
	"R": Color("#E07870"),
	"Y": Color("#E2BE6A"),
}
const NEUTRAL_ACCENT := Color("#636E77")

var card
var draft_key := ""
var _draft_mode := false
var _draft_callback: Callable
var minus_button: Button
var plus_button: Button
var name_label: Label
var count_label: Label
var _touch_index := -1
var _touch_start_global := Vector2.ZERO
var _touch_current_global := Vector2.ZERO
var _touch_elapsed := 0.0
var _touch_long_pressed := false
var _touch_canceled := false
var _touch_ring: CanvasLayer

func _ready():
	custom_minimum_size.y = maxf(custom_minimum_size.y, TouchInput.MIN_TOUCH_TARGET_SIZE)
	name_label = find_child("Name", true, false) as Label
	count_label = find_child("Count", true, false) as Label
	var cost_bg := find_child("CostBG", true, false) as TextureRect
	if is_instance_valid(cost_bg):
		cost_bg.custom_minimum_size = Vector2(34, 34)
	if is_instance_valid(name_label):
		name_label.clip_text = true
		name_label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS

func _exit_tree():
	_reset_touch()
	if is_instance_valid(_touch_ring):
		_touch_ring.queue_free()
		_touch_ring = null

func _apply_row_chrome(accent: Color) -> void:
	var container := find_child("InternalContainer", true, false) as PanelContainer
	if not is_instance_valid(container):
		return
	var style := StyleBoxFlat.new()
	style.bg_color = Color("#14191D")
	style.border_color = accent
	style.border_width_left = 4
	style.border_width_top = 1
	style.border_width_right = 1
	style.border_width_bottom = 1
	style.set_corner_radius_all(3)
	style.content_margin_left = 8.0
	style.content_margin_right = 8.0
	style.content_margin_top = 4.0
	style.content_margin_bottom = 4.0
	container.add_theme_stylebox_override("panel", style)

func _faction_accent_for_card(card_obj) -> Color:
	if card_obj == null:
		return NEUTRAL_ACCENT
	var costs = card_obj.get_knowledgeCost()
	if costs != null and not costs.is_empty():
		var code: String = str(CS.to_knowledge_string(costs[0].get_knowledge()))
		return FACTION_ACCENTS.get(code, NEUTRAL_ACCENT)
	return NEUTRAL_ACCENT

func _style_name_label() -> void:
	name_label = find_child("Name", true, false) as Label
	if not is_instance_valid(name_label):
		return
	name_label.clip_text = true
	name_label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	name_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
	var flat := StyleBoxEmpty.new()
	flat.content_margin_left = 6.0
	flat.content_margin_right = 8.0
	flat.content_margin_top = 2.0
	flat.content_margin_bottom = 2.0
	name_label.add_theme_stylebox_override("normal", flat)

func setup(card_obj, count):
	_draft_mode = false
	draft_key = ""
	_style_name_label()
	count_label = find_child("Count", true, false) as Label
	if card_obj:
		self.card = card_obj
		var cost_bg := find_child("CostBG", true, false) as TextureRect
		if is_instance_valid(cost_bg):
			cost_bg.custom_minimum_size = Vector2(34, 34)
			CS.set_cost_texture(cost_bg, card_obj.get_cost())
		name_label.set_text(card_obj.get_name())
		name_label.tooltip_text = card_obj.get_name()
		_apply_row_chrome(_faction_accent_for_card(card_obj))
		count_label.set_text(str(count) + "x")
		count_label.add_theme_color_override("font_color", Color("#C8A24B"))

func setup_draft_row(key: String, display_name: String, card_obj, selected_qty: int, pool_qty: int, on_change: Callable) -> void:
	_draft_mode = true
	draft_key = key
	_draft_callback = on_change
	self.card = card_obj
	_style_name_label()
	count_label = find_child("Count", true, false) as Label
	var cost_bg := find_child("CostBG", true, false) as TextureRect
	if is_instance_valid(cost_bg):
		cost_bg.custom_minimum_size = Vector2(34, 34)
	if card_obj != null:
		CS.set_cost_texture(cost_bg, card_obj.get_cost())
		if is_instance_valid(cost_bg):
			cost_bg.visible = true
	elif is_instance_valid(cost_bg):
		cost_bg.visible = false
	_apply_row_chrome(_faction_accent_for_card(card_obj))
	name_label.text = display_name
	name_label.tooltip_text = display_name
	_ensure_draft_steppers()
	update_draft_state(selected_qty, pool_qty)

func _ensure_draft_steppers() -> void:
	if is_instance_valid(minus_button) and is_instance_valid(plus_button):
		return
	var hbox := find_child("HBoxContainer", true, false) as HBoxContainer
	if not is_instance_valid(hbox):
		return
	hbox.add_theme_constant_override("separation", 4)
	minus_button = Button.new()
	minus_button.name = "MinusButton"
	minus_button.text = "−"
	minus_button.custom_minimum_size = Vector2(44, 44)
	minus_button.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	minus_button.theme_type_variation = &"GhostButton"
	minus_button.pressed.connect(func():
		if _draft_callback.is_valid():
			_draft_callback.call(draft_key, -1)
	)
	hbox.add_child(minus_button)
	plus_button = Button.new()
	plus_button.name = "PlusButton"
	plus_button.text = "+"
	plus_button.custom_minimum_size = Vector2(44, 44)
	plus_button.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	plus_button.theme_type_variation = &"GhostButton"
	plus_button.pressed.connect(func():
		if _draft_callback.is_valid():
			_draft_callback.call(draft_key, 1)
	)
	hbox.add_child(plus_button)

func update_draft_state(selected_qty: int, pool_qty: int) -> void:
	if is_instance_valid(count_label):
		count_label.text = "%d/%d" % [selected_qty, pool_qty]
		count_label.add_theme_color_override("font_color", Color("#C8A24B") if selected_qty > 0 else Color("#6B747A"))
	if is_instance_valid(name_label):
		name_label.modulate = Color.WHITE if selected_qty > 0 else Color(0.62, 0.65, 0.68, 0.85)
	if is_instance_valid(minus_button):
		minus_button.disabled = selected_qty <= 0
	if is_instance_valid(plus_button):
		plus_button.disabled = selected_qty >= pool_qty

func _process(delta):
	if _touch_index != -1 and not _touch_long_pressed and not _touch_canceled:
		if TouchInput.is_touch_scroll_active() or is_instance_valid(GS.bigger_popup):
			_reset_touch()
		elif card != null:
			_touch_elapsed += delta
			if _touch_elapsed >= TouchInput.LONG_PRESS_RING_DELAY:
				var progress := (_touch_elapsed - TouchInput.LONG_PRESS_RING_DELAY) / maxf(0.01, TouchInput.LONG_PRESS_DURATION - TouchInput.LONG_PRESS_RING_DELAY)
				_update_touch_ring(_touch_current_global, progress)
			if _touch_elapsed >= TouchInput.LONG_PRESS_DURATION:
				var preview_card = card
				_reset_touch()
				GS.show_card_preview(preview_card, true)

func _remove_from_deck():
	if _draft_mode:
		if _draft_callback.is_valid():
			_draft_callback.call(draft_key, -1)
		return
	if card:
		GS.decklist.erase(card)
		GS.decklist_changed = true

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if event is InputEventMouseButton:
		if TouchInput.is_desktop_left_press(event):
			_remove_from_deck()
		elif TouchInput.is_desktop_right_event(event):
			if event.pressed and card:
				GS.show_card_preview(card, true)
			accept_event()
		return
	if event is InputEventScreenTouch and event.pressed:
		if _touch_index != -1 and event.index != _touch_index:
			_reset_touch()
			return
		_touch_index = event.index
		_touch_start_global = TouchInput.to_viewport_position(self, event.position)
		_touch_current_global = _touch_start_global
		_touch_elapsed = 0.0
		_touch_long_pressed = false
		_touch_canceled = false

func _input(event: InputEvent) -> void:
	if _touch_index == -1:
		return
	if event is InputEventScreenDrag and event.index == _touch_index:
		TouchInput.record_pointer_event(event)
		_touch_current_global = event.position
		if event.position.distance_to(_touch_start_global) >= TouchInput.DRAG_THRESHOLD:
			_touch_canceled = true
			_clear_touch_ring()
	elif event is InputEventScreenTouch:
		TouchInput.record_pointer_event(event)
		if event.pressed and event.index != _touch_index:
			_reset_touch()
			return
		if event.index == _touch_index and (not event.pressed or TouchInput.is_touch_canceled(event)):
			var canceled := TouchInput.is_touch_canceled(event)
			if not canceled and not _touch_canceled and not _touch_long_pressed and not TouchInput.is_touch_scroll_active():
				if TouchInput.control_canvas_rect(self).grow(12.0).has_point(event.position):
					_remove_from_deck()
			_reset_touch()

func _update_touch_ring(center: Vector2, progress: float) -> void:
	if not is_instance_valid(_touch_ring):
		var host: Node = get_tree().root if get_tree() else self
		_touch_ring = TouchInput.create_long_press_ring(host)
	if is_instance_valid(_touch_ring):
		_touch_ring.update_progress(center, progress)

func _clear_touch_ring() -> void:
	if is_instance_valid(_touch_ring):
		_touch_ring.clear()

func _reset_touch() -> void:
	_touch_index = -1
	_touch_elapsed = 0.0
	_touch_long_pressed = false
	_touch_canceled = false
	_clear_touch_ring()
