extends VBoxContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")

func _ready() -> void:
	minimum_size_changed.connect(_fit_buttons)
	get_viewport().size_changed.connect(_fit_buttons)
	call_deferred("_fit_buttons")

func _fit_buttons() -> void:
	var content_size := get_combined_minimum_size()
	size = content_size
	var parent_size: Vector2 = get_parent().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var safe_left := float(safe["left"])
	var safe_top := float(safe["top"])
	var safe_right := float(safe["right"])
	var safe_bottom := float(safe["bottom"])
	var logo_clear := 216.0
	var top_bound := safe_top + logo_clear
	var usable_w := maxf(content_size.x, parent_size.x - safe_left - safe_right)
	var usable_h := maxf(content_size.y, parent_size.y - top_bound - safe_bottom - 32.0)
	position = Vector2(
		safe_left + (usable_w - content_size.x) * 0.5,
		top_bound + (usable_h - content_size.y) * 0.5
	)
	var frame := get_parent().get_node_or_null("MenuFrame") as Control
	if is_instance_valid(frame):
		var pad := Vector2(36.0, 28.0)
		frame.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		frame.position = position - pad
		frame.size = content_size + pad * 2.0
