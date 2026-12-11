extends RefCounted
## Render phase chips without owning board state.

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

static func update(state, indicator, steps, chips, labels):
	if not is_instance_valid(indicator) or state == null:
		return
	var current_index = -1
	for index in range(steps.size()):
		if steps[index]["phase"] == state.get_phase():
			current_index = index
			break
	var prev_index: int = int(indicator.get_meta("_omen_phase_index")) if indicator.has_meta("_omen_phase_index") else -1
	indicator.set_meta("_omen_phase_index", current_index)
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
	if current_index >= 0 and current_index != prev_index and prev_index >= 0 and current_index < chips.size():
		var active_chip: Control = chips[current_index]
		var d := MotionTokens.duration(MotionTokens.SNAPPY)
		if d > 0.0 and is_instance_valid(active_chip) and active_chip.is_inside_tree():
			active_chip.pivot_offset = active_chip.size * 0.5
			active_chip.scale = Vector2(1.05, 1.05)
			var tw := active_chip.create_tween()
			tw.tween_property(active_chip, "scale", Vector2.ONE, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)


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
	var target_glow := Color(0.722, 0.267, 0.243, 0.28) if is_opponent_active else Color(0.784, 0.635, 0.294, 0.28)
	var target_tri := Color("#B8443E") if is_opponent_active else Color("#C8A24B")
	var glow := arrow.get_child(0) as Polygon2D if arrow.get_child_count() >= 2 else null
	var triangle := arrow.get_child(1) as Polygon2D if arrow.get_child_count() >= 2 else null
	if active_player_id == active_id:
		if is_instance_valid(glow):
			glow.color = target_glow
		if is_instance_valid(triangle):
			triangle.color = target_tri
		return {"active_id": active_id, "tween": tween}
	var target_rotation = 0.0 if is_opponent_active else PI
	var rot_duration := MotionTokens.duration(0.28)
	if active_id.is_empty() or rot_duration <= 0.0:
		arrow.rotation = target_rotation
		if is_instance_valid(glow):
			glow.color = target_glow
		if is_instance_valid(triangle):
			triangle.color = target_tri
	else:
		if tween and tween.is_running():
			tween.kill()
		var destination = arrow.rotation + wrapf(target_rotation - arrow.rotation, -PI, PI)
		tween = board.create_tween().set_parallel(true)
		tween.set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		tween.tween_property(arrow, "rotation", destination, rot_duration)
		if is_instance_valid(glow):
			tween.tween_property(glow, "color", target_glow, rot_duration)
		if is_instance_valid(triangle):
			tween.tween_property(triangle, "color", target_tri, rot_duration)
	active_id = active_player_id

	return {"active_id": active_id, "tween": tween}


static func maybe_spawn_banner(board: Node, previous_state, new_state) -> void:
	if not is_instance_valid(board) or new_state == null:
		return
	var player = new_state.get_player()
	if player == null:
		return
	var next_turn := str(new_state.get_turnPlayer())
	var next_phase: int = int(new_state.get_phase())
	var had_prev: bool = board.has_meta("_omen_last_turn_player")
	var prev_turn: String = str(board.get_meta("_omen_last_turn_player")) if had_prev else ""
	var prev_phase: int = int(board.get_meta("_omen_last_phase")) if board.has_meta("_omen_last_phase") else -1
	board.set_meta("_omen_last_turn_player", next_turn)
	board.set_meta("_omen_last_phase", next_phase)
	if not had_prev or previous_state == null:
		return
	if not next_turn.is_empty() and next_turn != prev_turn:
		var is_mine: bool = next_turn == str(player.get_id())
		MotionTokens.spawn_turn_banner(
			board,
			"YOUR TURN" if is_mine else "OPPONENT TURN",
			"MAIN PHASE" if is_mine else "STANDBY",
			Color("#C8A24B") if is_mine else Color("#B8443E")
		)
		return
	if next_phase != prev_phase:
		if next_phase == GS.Types.Phase.ATTACK:
			MotionTokens.spawn_turn_banner(board, "ATTACK PHASE", "DECLARE ATTACKERS", Color("#D9554C"))
		elif next_phase == GS.Types.Phase.BLOCK:
			MotionTokens.spawn_turn_banner(board, "BLOCK PHASE", "ASSIGN BLOCKERS", Color("#6BA8DC"))
