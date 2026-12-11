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
		var label_color = Color("#87939C")
		if index == current_index:
			chip_style.bg_color = Color("#3A301A")
			chip_style.border_color = Color("#C8A24B")
			chip_style.set_border_width_all(2)
			chip_style.shadow_color = Color(0.784, 0.635, 0.294, 0.45)
			chip_style.shadow_size = 5
			label_color = Color("#F6F2E8")
		elif index < current_index:
			chip_style.bg_color = Color("#24201B")
			chip_style.border_color = Color("#6B5836")
			label_color = Color("#C7B89B")
		else:
			chip_style.bg_color = Color("#161A1D")
			chip_style.border_color = Color("#3D464D")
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
	var is_opponent_active: bool = active_player_id == opponent.get_id()
	if arrow.get_child_count() >= 2:
		var glow := arrow.get_child(0) as Polygon2D
		var triangle := arrow.get_child(1) as Polygon2D
		if is_instance_valid(glow):
			glow.color = Color(0.722, 0.267, 0.243, 0.28) if is_opponent_active else Color(0.784, 0.635, 0.294, 0.28)
		if is_instance_valid(triangle):
			triangle.color = Color("#B8443E") if is_opponent_active else Color("#C8A24B")
	if active_player_id == active_id:
		return {"active_id": active_id, "tween": tween}
	var target_rotation = 0.0 if is_opponent_active else PI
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
