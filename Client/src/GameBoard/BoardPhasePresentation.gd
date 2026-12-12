extends RefCounted
## Render phase chips without owning board state.

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

static func _phase_accent(phase_value: int) -> Dictionary:
	if phase_value == GS.Types.Phase.ATTACK or phase_value == GS.Types.Phase.ATTACK_PLAY:
		return {
			"bg": Color("#3B1C1E"),
			"border": Color("#D9554C"),
			"glow": Color(0.851, 0.333, 0.298, 0.48),
			"text": Color("#FCEBE8"),
		}
	if phase_value == GS.Types.Phase.BLOCK or phase_value == GS.Types.Phase.BLOCK_PLAY:
		return {
			"bg": Color("#1A2D3D"),
			"border": Color("#6BA8DC"),
			"glow": Color(0.420, 0.659, 0.863, 0.48),
			"text": Color("#EBF5FC"),
		}
	return {
		"bg": Color("#3A301A"),
		"border": Color("#C8A24B"),
		"glow": Color(0.784, 0.635, 0.294, 0.45),
		"text": Color("#F6F2E8"),
	}

static func update(state, indicator, steps, chips, labels):
	if not is_instance_valid(indicator) or state == null:
		return
	var current_index := -1
	for index in range(steps.size()):
		if steps[index]["phase"] == state.get_phase():
			current_index = index
			break
	var prev_index: int = int(indicator.get_meta("_omen_phase_index")) if indicator.has_meta("_omen_phase_index") else -1
	indicator.set_meta("_omen_phase_index", current_index)
	var step: Dictionary = steps[current_index] if current_index >= 0 and current_index < steps.size() else {"phase": state.get_phase(), "label": "PHASE", "name": "Phase"}
	var palette := _phase_accent(int(step.get("phase", 0)))
	if chips.size() == 1 and labels.size() == 1:
		var chip: Control = chips[0]
		var label: Label = labels[0]
		var chip_style := StyleBoxFlat.new()
		chip_style.bg_color = palette["bg"]
		chip_style.border_color = palette["border"]
		chip_style.set_border_width_all(2)
		chip_style.set_corner_radius_all(4)
		chip_style.shadow_color = palette["glow"]
		chip_style.shadow_size = 5
		chip.add_theme_stylebox_override("panel", chip_style)
		chip.tooltip_text = str(step.get("name", ""))
		label.text = str(step.get("label", ""))
		label.add_theme_color_override("font_color", palette["text"])
		var pips: Node = indicator.find_child("PhaseStepPips", true, false)
		if is_instance_valid(pips):
			for i in range(pips.get_child_count()):
				var pip := pips.get_child(i) as ColorRect
				if not is_instance_valid(pip):
					continue
				if i == current_index:
					pip.color = palette["border"]
				elif i < current_index:
					pip.color = Color("#7A6A4B")
				else:
					pip.color = Color("#2C3338")
		if current_index >= 0 and current_index != prev_index and prev_index >= 0:
			var d := MotionTokens.duration(MotionTokens.SNAPPY)
			if d > 0.0 and is_instance_valid(chip) and chip.is_inside_tree():
				var prev_tw = chip.get_meta("_omen_phase_tween") if chip.has_meta("_omen_phase_tween") else null
				if prev_tw is Tween and prev_tw.is_valid():
					prev_tw.kill()
				chip.pivot_offset = chip.size * 0.5
				chip.scale = Vector2(1.08, 1.08)
				label.modulate.a = 0.25
				var tw := chip.create_tween().set_parallel(true)
				chip.set_meta("_omen_phase_tween", tw)
				tw.tween_property(chip, "scale", Vector2.ONE, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
				tw.tween_property(label, "modulate:a", 1.0, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		return
	for index in range(chips.size()):
		var chip_style = StyleBoxFlat.new()
		chip_style.set_border_width_all(1)
		chip_style.set_corner_radius_all(3)
		var label_color = Color("#87939C")
		if index == current_index:
			chip_style.bg_color = palette["bg"]
			chip_style.border_color = palette["border"]
			chip_style.set_border_width_all(2)
			chip_style.shadow_color = palette["glow"]
			chip_style.shadow_size = 5
			label_color = palette["text"]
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
