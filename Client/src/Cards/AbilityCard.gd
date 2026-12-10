extends PanelContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var card
var targeting_ability
var _touch_index := -1
var _touch_start_global := Vector2.ZERO
var _touch_current_global := Vector2.ZERO
var _touch_elapsed := 0.0
var _touch_long_pressed := false
var _touch_canceled := false
var _touch_ring: CanvasLayer

func _exit_tree() -> void:
	_reset_touch()
	if is_instance_valid(_touch_ring):
		_touch_ring.queue_free()
		_touch_ring = null

func setup(source_card, _is_triggered, ability) -> void:
	card = source_card
	targeting_ability = ability
	var image_box = find_child("CardImage").get_theme_stylebox("panel").duplicate()
	var card_type: String = source_card.get_types()[0]
	if card_type == "Spell" and source_card.get_subtypes():
		card_type = source_card.get_subtypes()[0]
	var image = CS.get_card_image(source_card.get_set(), source_card.get_name())
	if not image:
		image = CS.get_placeholder_image(card_type)
	image_box.set_texture(image)
	find_child("CardImage").add_theme_stylebox_override("panel", image_box)
	find_child("Ability").set_text_custom(ability.get_text(), source_card.get_name())
	set_name(ability.get_id())

func _process(delta: float) -> void:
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
				GS.show_card_preview(preview_card)

func _activate_ability() -> void:
	if targeting_ability == null or card == null:
		return
	GS.popup_cards = []
	GS.popup_message = ""
	SS.process_selections(targeting_ability.get_targets(), card, GS.gameSocket.activate_card,
		SS.selection_type.ACTIVATE, targeting_ability.get_id())
	GS.block_arrow_targets.clear()

func _on_gui_input(event) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if event is InputEventMouseButton:
		if TouchInput.is_desktop_left_press(event):
			_activate_ability()
			accept_event()
		elif TouchInput.is_desktop_right_event(event) and event.pressed and card:
			GS.show_card_preview(card)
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
					_activate_ability()
					get_viewport().set_input_as_handled()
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
