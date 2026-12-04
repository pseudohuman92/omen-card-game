extends RefCounted
## Render phase chips without owning board state.

static func update(state, indicator, steps, chips, labels):
	if not is_instance_valid(indicator) or state == null:
		return
	var current_index = -1
	for index in range(steps.size()):
		if steps[index]["phase"] == state.get_phase():
			current_index = index
			break
	for index in range(chips.size()):
		var chip_style = StyleBoxFlat.new()
		chip_style.set_border_width_all(1)
		chip_style.corner_radius_top_left = 3
		chip_style.corner_radius_top_right = 3
		chip_style.corner_radius_bottom_left = 3
		chip_style.corner_radius_bottom_right = 3
		var label_color = Color("#8D8880")
		if index == current_index:
			chip_style.bg_color = Color("#18333B")
			chip_style.border_color = Color("#67DDF5")
			chip_style.set_border_width_all(2)
			chip_style.shadow_color = Color(0.18, 0.78, 0.94, 0.65)
			chip_style.shadow_size = 6
			label_color = Color("#F3F1E9")
		elif index < current_index:
			chip_style.bg_color = Color("#28231E")
			chip_style.border_color = Color("#796448")
			label_color = Color("#D1C0A3")
		else:
			chip_style.bg_color = Color("#17191A")
			chip_style.border_color = Color("#45433F")
		chips[index].add_theme_stylebox_override("panel", chip_style)
		labels[index].add_theme_color_override("font_color", label_color)

