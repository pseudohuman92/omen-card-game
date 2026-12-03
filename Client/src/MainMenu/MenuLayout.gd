extends VBoxContainer

func _ready() -> void:
	minimum_size_changed.connect(_fit_buttons)
	get_viewport().size_changed.connect(_fit_buttons)
	call_deferred("_fit_buttons")

func _fit_buttons() -> void:
	var content_size := get_combined_minimum_size()
	size = content_size
	position = (get_parent().size - content_size) * 0.5
