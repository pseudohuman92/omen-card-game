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


## Preserve shortest-path turn arrow rotation and board-owned tween lifetime.
static func update_direction(board: Node, state, arrow, active_id: String, tween) -> Dictionary:
	if not state or not is_instance_valid(arrow):
		return {"active_id": active_id, "tween": tween}
	var player = state.get_player()
	var opponent = state.get_opponent()
	if not player or not opponent:
		return {"active_id": active_id, "tween": tween}
	var active_player_id = state.get_activePlayer()
	if active_player_id.is_empty():
		active_player_id = state.get_turnPlayer()
	if active_player_id != player.get_id() and active_player_id != opponent.get_id():
		return {"active_id": active_id, "tween": tween}
	if active_player_id == active_id:
		return {"active_id": active_id, "tween": tween}
	var target_rotation = 0.0 if active_player_id == opponent.get_id() else PI
	if active_id.is_empty():
		arrow.rotation = target_rotation
	else:
		if tween and tween.is_running():
			tween.kill()
		var destination = arrow.rotation + wrapf(target_rotation - arrow.rotation, -PI, PI)
		tween = board.create_tween()
		tween.set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
		tween.tween_property(arrow, "rotation", destination, 0.45)
	active_id = active_player_id

	return {"active_id": active_id, "tween": tween}
