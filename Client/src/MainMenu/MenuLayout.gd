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
	var usable_size := Vector2(
		maxf(content_size.x, parent_size.x - safe_left - safe_right),
		maxf(content_size.y, parent_size.y - safe_top - safe_bottom)
	)
	position = Vector2(safe_left, safe_top) + (usable_size - content_size) * 0.5
