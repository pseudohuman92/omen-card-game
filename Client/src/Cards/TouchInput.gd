extends RefCounted
## Shared touchscreen input, gesture disambiguation, safe-area, touch scrolling,
## and feedback utilities. Keeps desktop mouse/keyboard/gamepad behavior intact
## while preventing duplicate emulated-mouse + screen-touch dispatch.

const LONG_PRESS_DURATION := 0.42
const LONG_PRESS_RING_DELAY := 0.10
const DRAG_THRESHOLD := 18.0
const SCROLL_DEADZONE := 14.0
const SWIPE_THRESHOLD := 72.0
const MIN_TOUCH_TARGET_SIZE := 44.0
const RECENT_TOUCH_WINDOW_MS := 300
const SUPPRESS_PRESS_WINDOW_MS := 450

static var _state := {
	"last_touch_msec": -1,
	"touch_drag_active": false,
	"touch_scroll_active": false,
	"suppressed_presses": {},
	"safe_area_override_enabled": false,
	"safe_area_override": Rect2i(),
	"window_rect_override_enabled": false,
	"window_rect_override": Rect2i(),
}

static func reset_state() -> void:
	_state["last_touch_msec"] = -1
	_state["touch_drag_active"] = false
	_state["touch_scroll_active"] = false
	_state["suppressed_presses"] = {}
	_state["safe_area_override_enabled"] = false
	_state["safe_area_override"] = Rect2i()
	_state["window_rect_override_enabled"] = false
	_state["window_rect_override"] = Rect2i()

static func is_emulated_mouse(event: InputEvent) -> bool:
	return event is InputEventMouse and event.device == InputEvent.DEVICE_ID_EMULATION

static func is_desktop_left_press(event: InputEvent) -> bool:
	return event is InputEventMouseButton \
		and not is_emulated_mouse(event) \
		and event.button_index == MOUSE_BUTTON_LEFT \
		and event.pressed

static func is_desktop_right_event(event: InputEvent) -> bool:
	return event is InputEventMouseButton \
		and not is_emulated_mouse(event) \
		and event.button_index == MOUSE_BUTTON_RIGHT

static func is_touch_canceled(event: InputEvent) -> bool:
	if not (event is InputEventScreenTouch):
		return false
	return bool(event.get("canceled"))

static func record_pointer_event(event: InputEvent) -> void:
	if event is InputEventScreenTouch or event is InputEventScreenDrag:
		_state["last_touch_msec"] = Time.get_ticks_msec()
	elif event is InputEventMouse and not is_emulated_mouse(event):
		_state["last_touch_msec"] = -1

static func is_touch_active_recently() -> bool:
	var last_msec: int = int(_state["last_touch_msec"])
	if last_msec < 0:
		return false
	return Time.get_ticks_msec() - last_msec <= RECENT_TOUCH_WINDOW_MS

static func set_touch_drag_active(active: bool) -> void:
	_state["touch_drag_active"] = active

static func is_touch_drag_active() -> bool:
	return bool(_state["touch_drag_active"])

static func set_touch_scroll_active(active: bool) -> void:
	_state["touch_scroll_active"] = active

static func is_touch_scroll_active() -> bool:
	return bool(_state["touch_scroll_active"])

static func is_touch_emulation_guard_active() -> bool:
	return is_touch_drag_active() or is_touch_scroll_active() or is_touch_active_recently()

static func suppress_press(node: Object, duration_ms: int = SUPPRESS_PRESS_WINDOW_MS) -> void:
	if not is_instance_valid(node):
		return
	var map: Dictionary = _state["suppressed_presses"]
	map[node.get_instance_id()] = Time.get_ticks_msec() + duration_ms

static func cancel_button_press(button: BaseButton) -> void:
	if not is_instance_valid(button):
		return
	suppress_press(button)
	if not button.disabled:
		button.disabled = true
		button.disabled = false

static func consume_suppressed_press(node: Object) -> bool:
	if not is_instance_valid(node):
		return false
	var map: Dictionary = _state["suppressed_presses"]
	var id := node.get_instance_id()
	if not map.has(id):
		return false
	var expiry: int = int(map[id])
	map.erase(id)
	return Time.get_ticks_msec() <= expiry

static func to_viewport_position(control: Control, local_position: Vector2) -> Vector2:
	if not is_instance_valid(control):
		return local_position
	return control.get_global_transform_with_canvas() * local_position

static func control_canvas_rect(control: Control) -> Rect2:
	if not is_instance_valid(control):
		return Rect2()
	var xform := control.get_global_transform_with_canvas()
	return Rect2(xform * Vector2.ZERO, control.size * xform.get_scale().abs())

static func set_safe_area_override(enabled: bool, safe_area: Rect2i = Rect2i(), window_rect: Rect2i = Rect2i()) -> void:
	_state["safe_area_override_enabled"] = enabled
	_state["safe_area_override"] = safe_area
	_state["window_rect_override_enabled"] = enabled and window_rect.size.x > 0 and window_rect.size.y > 0
	_state["window_rect_override"] = window_rect

static func compute_safe_insets(viewport_size: Vector2, window_rect: Rect2i, safe_area: Rect2i) -> Dictionary:
	var zero := {"left": 0.0, "top": 0.0, "right": 0.0, "bottom": 0.0}
	if viewport_size.x <= 0.0 or viewport_size.y <= 0.0:
		return zero
	if window_rect.size.x <= 0 or window_rect.size.y <= 0:
		return zero
	if safe_area.size.x <= 0 or safe_area.size.y <= 0:
		return zero
	var win_left := float(window_rect.position.x)
	var win_top := float(window_rect.position.y)
	var win_right := float(window_rect.end.x)
	var win_bottom := float(window_rect.end.y)
	var left_px := maxf(0.0, float(safe_area.position.x) - win_left)
	var top_px := maxf(0.0, float(safe_area.position.y) - win_top)
	var right_px := maxf(0.0, win_right - float(safe_area.end.x))
	var bottom_px := maxf(0.0, win_bottom - float(safe_area.end.y))
	if left_px == 0.0 and top_px == 0.0 and right_px == 0.0 and bottom_px == 0.0:
		return zero
	var scale_x := viewport_size.x / float(window_rect.size.x)
	var scale_y := viewport_size.y / float(window_rect.size.y)
	var max_x := viewport_size.x * 0.14
	var max_y := viewport_size.y * 0.14
	return {
		"left": clampf(left_px * scale_x, 0.0, max_x),
		"top": clampf(top_px * scale_y, 0.0, max_y),
		"right": clampf(right_px * scale_x, 0.0, max_x),
		"bottom": clampf(bottom_px * scale_y, 0.0, max_y),
	}

static func get_safe_insets(viewport: Viewport) -> Dictionary:
	if not is_instance_valid(viewport):
		return {"left": 0.0, "top": 0.0, "right": 0.0, "bottom": 0.0}
	var viewport_size := viewport.get_visible_rect().size
	var safe_area: Rect2i = _state["safe_area_override"] if bool(_state["safe_area_override_enabled"]) else DisplayServer.get_display_safe_area()
	var window_rect: Rect2i
	if bool(_state["window_rect_override_enabled"]):
		window_rect = _state["window_rect_override"]
	else:
		var win_pos := DisplayServer.window_get_position()
		var win_size := DisplayServer.window_get_size()
		if win_size.x <= 0 or win_size.y <= 0:
			win_size = Vector2i(int(roundf(viewport_size.x)), int(roundf(viewport_size.y)))
			win_pos = Vector2i.ZERO
		window_rect = Rect2i(win_pos, win_size)
	return compute_safe_insets(viewport_size, window_rect, safe_area)

static func has_safe_insets(insets: Dictionary) -> bool:
	return float(insets.get("left", 0.0)) > 0.0 \
		or float(insets.get("top", 0.0)) > 0.0 \
		or float(insets.get("right", 0.0)) > 0.0 \
		or float(insets.get("bottom", 0.0)) > 0.0

static func attach_touch_scroll(scroll: ScrollContainer, prefer_vertical_drag_escape := false) -> Node:
	if not is_instance_valid(scroll):
		return null
	scroll.scroll_deadzone = maxi(scroll.scroll_deadzone, int(SCROLL_DEADZONE))
	var existing := scroll.get_node_or_null("TouchScrollHelper")
	if is_instance_valid(existing):
		return existing
	var helper := TouchScrollHelper.new()
	helper.name = "TouchScrollHelper"
	helper.prefer_vertical_drag_escape = prefer_vertical_drag_escape
	helper.shared_state = _state
	scroll.add_child(helper)
	return helper

static func create_long_press_ring(host: Node) -> CanvasLayer:
	if not is_instance_valid(host):
		return null
	var ring := LongPressRingOverlay.new()
	ring.name = "TouchLongPressRing"
	host.add_child(ring)
	return ring

class LongPressRingOverlay extends CanvasLayer:
	var _draw_node: Control
	var _center := Vector2.ZERO
	var _progress := 0.0

	func _ready() -> void:
		layer = 125
		visible = false
		_draw_node = Control.new()
		_draw_node.name = "RingCanvas"
		_draw_node.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		_draw_node.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_draw_node.draw.connect(_on_draw)
		add_child(_draw_node)

	func update_progress(center: Vector2, progress: float) -> void:
		_center = center
		_progress = clampf(progress, 0.0, 1.0)
		visible = _progress > 0.0
		if is_instance_valid(_draw_node):
			_draw_node.queue_redraw()

	func clear() -> void:
		_progress = 0.0
		visible = false
		if is_instance_valid(_draw_node):
			_draw_node.queue_redraw()

	func _on_draw() -> void:
		if _progress <= 0.0:
			return
		var radius := 28.0
		_draw_node.draw_arc(_center, radius, 0.0, TAU, 36, Color(0.05, 0.08, 0.10, 0.65), 6.0, true)
		_draw_node.draw_arc(_center, radius, -PI * 0.5, -PI * 0.5 + TAU * _progress, 36, Color("#68d8e6"), 4.0, true)

class TouchScrollHelper extends Node:
	var prefer_vertical_drag_escape := false
	var shared_state: Dictionary = {}
	var _touch_index := -1
	var _start_pos := Vector2.ZERO
	var _last_pos := Vector2.ZERO
	var _scrolling := false

	func _scroll_container() -> ScrollContainer:
		return get_parent() as ScrollContainer

	func _is_blocked_by_higher_modal(sc: ScrollContainer) -> bool:
		if is_instance_valid(GS.bigger_popup) and GS.bigger_popup.visible:
			if not GS.bigger_popup.is_ancestor_of(sc):
				return true
		var hosts: Array = []
		var board := sc.find_parent("GameBoard")
		if is_instance_valid(board):
			hosts.append(board)
		var tree := get_tree()
		if tree and is_instance_valid(tree.current_scene) and not hosts.has(tree.current_scene):
			hosts.append(tree.current_scene)
		for host in hosts:
			var options := host.find_child("OptionsOverlay", true, false) as Control
			if is_instance_valid(options) and options.visible and not options.is_ancestor_of(sc):
				return true
			var popup := host.find_child("Popup", true, false) as Control
			if is_instance_valid(popup) and popup.visible and not popup.is_ancestor_of(sc):
				return true
		return false

	func _axis_limits(sc: ScrollContainer) -> Vector2:
		var h_bar := sc.get_h_scroll_bar()
		var v_bar := sc.get_v_scroll_bar()
		var max_x := maxf(0.0, h_bar.max_value - sc.size.x) if h_bar and sc.horizontal_scroll_mode != ScrollContainer.SCROLL_MODE_DISABLED else 0.0
		var max_y := maxf(0.0, v_bar.max_value - sc.size.y) if v_bar and sc.vertical_scroll_mode != ScrollContainer.SCROLL_MODE_DISABLED else 0.0
		return Vector2(max_x, max_y)

	func _cancel_descendant_buttons(node: Node) -> void:
		if node is BaseButton:
			var map: Dictionary = shared_state.get("suppressed_presses", {})
			map[node.get_instance_id()] = Time.get_ticks_msec() + SUPPRESS_PRESS_WINDOW_MS
			if not node.disabled:
				node.disabled = true
				node.disabled = false
		for child in node.get_children():
			_cancel_descendant_buttons(child)

	func _reset_scroll() -> void:
		if _scrolling:
			shared_state["touch_scroll_active"] = false
		_scrolling = false
		_touch_index = -1

	func _input(event: InputEvent) -> void:
		var sc := _scroll_container()
		if not is_instance_valid(sc) or not sc.is_visible_in_tree():
			_reset_scroll()
			return
		if _scrolling and event is InputEventMouse and event.device == InputEvent.DEVICE_ID_EMULATION:
			# Prevent native ScrollContainer double-scroll or accidental button press.
			get_viewport().set_input_as_handled()
			return
		if event is InputEventScreenTouch:
			shared_state["last_touch_msec"] = Time.get_ticks_msec()
			if event.pressed:
				if _touch_index != -1 and event.index != _touch_index:
					_reset_scroll()
					return
				if _is_blocked_by_higher_modal(sc):
					return
				var xform := sc.get_global_transform_with_canvas()
				var rect := Rect2(xform * Vector2.ZERO, sc.size * xform.get_scale().abs())
				if not rect.has_point(event.position):
					return
				var limits := _axis_limits(sc)
				if limits.x <= 0.5 and limits.y <= 0.5:
					return
				_touch_index = event.index
				_start_pos = event.position
				_last_pos = event.position
				_scrolling = false
			elif event.index == _touch_index:
				var was_scrolling := _scrolling
				_reset_scroll()
				if was_scrolling:
					get_viewport().set_input_as_handled()
		elif event is InputEventScreenDrag and event.index == _touch_index:
			shared_state["last_touch_msec"] = Time.get_ticks_msec()
			if bool(shared_state.get("touch_drag_active", false)) or GS.is_dragging:
				_reset_scroll()
				return
			var limits := _axis_limits(sc)
			var total_delta: Vector2 = event.position - _start_pos
			if not _scrolling:
				var can_h := limits.x > 0.5
				var can_v := limits.y > 0.5
				if prefer_vertical_drag_escape:
					if absf(total_delta.y) >= DRAG_THRESHOLD and absf(total_delta.y) >= absf(total_delta.x):
						_reset_scroll()
						return
					if can_h and absf(total_delta.x) >= SCROLL_DEADZONE and absf(total_delta.x) > absf(total_delta.y) * 1.35:
						_scrolling = true
				else:
					var trigger_h := can_h and absf(total_delta.x) >= SCROLL_DEADZONE
					var trigger_v := can_v and absf(total_delta.y) >= SCROLL_DEADZONE
					if trigger_h or trigger_v:
						_scrolling = true
				if _scrolling:
					shared_state["touch_scroll_active"] = true
					_cancel_descendant_buttons(sc)
			if _scrolling:
				var step: Vector2 = event.position - _last_pos
				if limits.x > 0.5:
					sc.scroll_horizontal = clampi(int(roundf(float(sc.scroll_horizontal) - step.x)), 0, int(ceilf(limits.x)))
				if limits.y > 0.5:
					sc.scroll_vertical = clampi(int(roundf(float(sc.scroll_vertical) - step.y)), 0, int(ceilf(limits.y)))
				_last_pos = event.position
				get_viewport().set_input_as_handled()

	func _exit_tree() -> void:
		_reset_scroll()
