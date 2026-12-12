extends Label

func compute_fit_height(panel_width: float, max_height: float = 220.0) -> float:
	var content_w := maxf(80.0, panel_width - 20.0)
	var font: Font = label_settings.font if label_settings and label_settings.font else get_theme_font("font")
	var fsize: int = label_settings.font_size if label_settings and label_settings.font_size > 0 else get_theme_font_size("font_size")
	if fsize <= 0:
		fsize = 16
	var text_h := 24.0
	if font != null and not text.is_empty():
		var measured := font.get_multiline_string_size(text, horizontal_alignment, content_w, fsize)
		text_h = ceilf(measured.y)
	return clampf(text_h + 16.0, 36.0, maxf(36.0, max_height))

func _fit_parent_panel() -> void:
	var panel := get_parent() as Control
	if not is_instance_valid(panel) or panel.name != "SelectionMessageArea":
		return
	var target_w: float = float(panel.get_meta("_omen_max_width")) if panel.has_meta("_omen_max_width") else maxf(panel.size.x, 240.0)
	var max_h: float = float(panel.get_meta("_omen_max_height")) if panel.has_meta("_omen_max_height") else 220.0
	var fit_h := compute_fit_height(target_w, max_h)
	panel.custom_minimum_size = Vector2(0.0, 0.0)
	panel.size = Vector2(target_w, fit_h)

func _process(_delta):
	var message: String = GS.connection_error if not GS.connection_error.is_empty() else SS.selection_message
	var changed: bool = text != message
	if changed:
		text = message
	visible = not message.is_empty()
	var panel := get_parent() as Control
	if panel and panel.name == "SelectionMessageArea":
		var was_visible := panel.visible
		panel.visible = visible
		if visible and (changed or not was_visible):
			_fit_parent_panel()
