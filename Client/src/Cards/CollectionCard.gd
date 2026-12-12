extends Control

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var card
var _hover = false
var _hover_lift
var _deferred_hover_exit = false
var _draft_badge: PanelContainer
var _draft_badge_label: Label
var _touch_index := -1
var _touch_start_global := Vector2.ZERO
var _touch_current_global := Vector2.ZERO
var _touch_elapsed := 0.0
var _touch_long_pressed := false
var _touch_canceled := false
var _touch_ring: CanvasLayer

func _ready():
	var visual = find_child("InternalContainer")
	_set_mouse_filter_pass_through(visual)
	_hover_lift = preload("res://src/Cards/HoverLift.gd").new(visual)
	visual.mouse_entered.connect(_on_mouse_entered)
	visual.mouse_exited.connect(_on_mouse_exited)
	if is_instance_valid(O) and O.has_signal("settings_changed") and not O.settings_changed.is_connected(_on_options_settings_changed):
		O.settings_changed.connect(_on_options_settings_changed)

func _exit_tree():
	if is_instance_valid(O) and O.has_signal("settings_changed") and O.settings_changed.is_connected(_on_options_settings_changed):
		O.settings_changed.disconnect(_on_options_settings_changed)
	_reset_touch()
	if is_instance_valid(_touch_ring):
		_touch_ring.queue_free()
		_touch_ring = null

func _on_options_settings_changed() -> void:
	if card != null:
		CS.apply_textless_presentation(self, card)

func _set_mouse_filter_pass_through(node):
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_PASS
	for child in node.get_children():
		_set_mouse_filter_pass_through(child)

func _process(delta):
	if _deferred_hover_exit and not _pointer_in_card():
		_end_hover()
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
	if _hover_lift != null:
		_hover_lift.update(delta, (_hover or (_touch_index != -1 and not _touch_canceled and not _touch_long_pressed)) and not GS.is_dragging)

func setup(card_obj=null):
	CS.setup_card(self, card_obj)

func set_draft_counts(in_deck: int, pool: int) -> void:
	var host := find_child("CardImage", true, false) as Control
	if not is_instance_valid(host):
		return
	if not is_instance_valid(_draft_badge):
		_draft_badge = PanelContainer.new()
		_draft_badge.name = "DraftPoolBadge"
		_draft_badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_draft_badge.z_index = 2
		_draft_badge.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_RIGHT)
		_draft_badge.offset_left = -56.0
		_draft_badge.offset_top = -28.0
		_draft_badge.offset_right = -6.0
		_draft_badge.offset_bottom = -6.0
		var pill := StyleBoxFlat.new()
		pill.bg_color = Color(0.067, 0.082, 0.098, 0.94)
		pill.border_color = Color("#C8A24B")
		pill.set_border_width_all(1)
		pill.set_corner_radius_all(4)
		pill.content_margin_left = 6.0
		pill.content_margin_right = 6.0
		pill.content_margin_top = 2.0
		pill.content_margin_bottom = 2.0
		_draft_badge.add_theme_stylebox_override("panel", pill)
		_draft_badge_label = Label.new()
		_draft_badge_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_draft_badge_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		_draft_badge_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_draft_badge_label.add_theme_font_size_override("font_size", 13)
		_draft_badge.add_child(_draft_badge_label)
		host.add_child(_draft_badge)
	var remaining := maxi(0, pool - in_deck)
	_draft_badge.visible = remaining > 0
	if is_instance_valid(_draft_badge_label):
		_draft_badge_label.text = "%dx left" % remaining
		_draft_badge_label.add_theme_color_override("font_color", Color("#EDEBE5"))

func _pointer_in_card():
	var point = get_global_mouse_position()
	return get_global_rect().has_point(point) or find_child("InternalContainer").get_global_rect().has_point(point)

func _on_mouse_entered():
	if TouchInput.is_touch_active_recently():
		return
	_deferred_hover_exit = false
	_hover = true

func _on_mouse_exited():
	if TouchInput.is_touch_active_recently():
		_end_hover()
		return
	if _pointer_in_card():
		_deferred_hover_exit = true
		return
	_end_hover()

func _end_hover():
	_deferred_hover_exit = false
	_hover = false

func _add_to_deck():
	if not card:
		return
	var builder := find_parent("DeckBuilder")
	if is_instance_valid(builder) and builder.has_method("is_draft_mode") and builder.is_draft_mode():
		builder.call("_change_quantity", builder.call("_card_key", card), 1)
		return
	if GS.decklist.count(card) < 3:
		GS.decklist.append(card)
		GS.decklist.sort_custom(CS.compare_cost_name_cardP)
		GS.decklist_changed = true

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if event is InputEventMouseButton:
		if TouchInput.is_desktop_left_press(event):
			_add_to_deck()
		elif TouchInput.is_desktop_right_event(event) and event.pressed and card:
			GS.show_card_preview(card, true)
			accept_event()
		return
	if event is InputEventScreenTouch and event.pressed:
		if _touch_index != -1 and event.index != _touch_index:
			_reset_touch()
			return
		var visual := find_child("InternalContainer") as Control
		_touch_index = event.index
		_touch_start_global = TouchInput.to_viewport_position(visual if is_instance_valid(visual) else self, event.position)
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
					_add_to_deck()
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
