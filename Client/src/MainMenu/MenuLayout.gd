extends VBoxContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const COMPACT_HEIGHT_THRESHOLD := 820.0
var _default_button_heights: Dictionary = {}

func _ready() -> void:
	minimum_size_changed.connect(_fit_buttons)
	get_viewport().size_changed.connect(_fit_buttons)
	call_deferred("_fit_buttons")

func _cache_default_heights() -> void:
	for child in get_children():
		if child is Control and not _default_button_heights.has(child.get_instance_id()):
			_default_button_heights[child.get_instance_id()] = child.custom_minimum_size.y

func _fit_buttons() -> void:
	_cache_default_heights()
	var parent_control := get_parent() as Control
	var parent_size: Vector2 = parent_control.size if is_instance_valid(parent_control) else get_viewport_rect().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var safe_left := float(safe["left"])
	var safe_top := float(safe["top"])
	var safe_right := float(safe["right"])
	var safe_bottom := float(safe["bottom"])
	var compact := parent_size.y <= COMPACT_HEIGHT_THRESHOLD

	add_theme_constant_override("separation", 5 if compact else 12)
	for child in get_children():
		if child is HSeparator:
			child.custom_minimum_size.y = 4.0 if compact else 10.0
		elif child is Control:
			var base_h := float(_default_button_heights.get(child.get_instance_id(), child.custom_minimum_size.y))
			if compact:
				child.custom_minimum_size.y = maxf(TouchInput.MIN_TOUCH_TARGET_SIZE, minf(base_h, 44.0))
			else:
				child.custom_minimum_size.y = base_h

	var content_size := get_combined_minimum_size()
	size = content_size
	var logo_clear := 106.0 if compact else 216.0
	var pad := Vector2(26.0, 14.0) if compact else Vector2(36.0, 28.0)
	var top_bound := safe_top + logo_clear + pad.y
	var bottom_margin := (12.0 if compact else 32.0) + pad.y
	var usable_w := maxf(content_size.x, parent_size.x - safe_left - safe_right)
	var usable_h := maxf(content_size.y, parent_size.y - top_bound - safe_bottom - bottom_margin)
	var target_y := top_bound + (usable_h - content_size.y) * 0.5
	var max_y := parent_size.y - safe_bottom - pad.y - content_size.y - 6.0
	if target_y > max_y:
		target_y = maxf(safe_top + pad.y + 4.0, max_y)
	position = Vector2(
		safe_left + (usable_w - content_size.x) * 0.5,
		target_y
	)
	var frame := get_parent().get_node_or_null("MenuFrame") as Control
	if is_instance_valid(frame):
		frame.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		frame.position = position - pad
		frame.size = content_size + pad * 2.0
