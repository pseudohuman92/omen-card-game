extends Node
## Run on a virtual X display: godot --path . res://tests/tutorial_flow.tscn

var _tutorial: Node

func _ready() -> void:
	call_deferred("_run")

func _run() -> void:
	var tutorial = load("res://src/Tutorial/Tutorial.tscn").instantiate()
	_tutorial = tutorial
	get_tree().root.add_child(tutorial)
	await get_tree().process_frame
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "tutorial_start")
	var completed := 0
	while not tutorial.get("_lesson_complete") and completed < 100:
		var step: Dictionary = tutorial.call("_current_step")
		var target: String = str(step.get("target", ""))
		var controls: Dictionary = tutorial.get("_target_controls")
		if target.is_empty() or not controls.has(target) or not is_instance_valid(controls[target]):
			_fail("Step %d has no usable target: %s" % [completed + 1, target])
			return
		var chapter: int = tutorial.get("_lesson_index")
		var index: int = tutorial.get("_step_index")
		await get_tree().process_frame
		var step_coach: Control = tutorial.get("_coach_panel")
		var step_board = tutorial.get("_game_board")
		var step_phase: Control = step_board.find_child("GamePhaseIndicator", true, false)
		if step_phase == null or step_coach.get_global_rect().end.y > step_phase.get_global_rect().position.y - 16.0:
			_fail("Tutorial coach overlaps phase-bar clearance at step %d" % (completed + 1))
			return
		if completed == 14:
			await get_tree().process_frame
			var coach: Control = tutorial.get("_coach_panel")
			var board = tutorial.get("_game_board")
			var phase_bar: Control = board.find_child("GamePhaseIndicator", true, false)
			await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "tutorial_step_14")
			if phase_bar == null or coach.get_global_rect().end.y > phase_bar.get_global_rect().position.y - 16.0:
				_fail("Tutorial coach overlaps the phase-bar clearance at step 15")
				return
		if completed in [11, 14, 17]:
			await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "tutorial_step_%02d" % completed)
		if target.begins_with("card:"):
			tutorial.call("_on_game_board_action", "card_click",
				{"card_id": target.trim_prefix("card:"), "zone": "PlayerHand"})
		elif target.begins_with("unit:"):
			var card_id: String = target.trim_prefix("unit:")
			var zone := "PlayerUnitArea"
			for opponent_card in tutorial.get("_opponent_units"):
				if opponent_card.get("card_id", "") == card_id:
					zone = "OpponentUnitArea"
			tutorial.call("_on_game_board_action", "card_click", {"card_id": card_id, "zone": zone})
		elif target == "player_hand_area":
			tutorial.call("_on_game_board_action", "card_click",
				{"card_id": tutorial.get("_player_hand")[0].card_id, "zone": "PlayerHand"})
		elif target == "opponent_hand":
			tutorial.call("_on_game_board_action", "card_click", {"zone": "OpponentHand"})
		elif target == "stack_item":
			tutorial.call("_on_game_board_action", "card_click", {"zone": "Stack"})
		elif target == "play_zone":
			tutorial.call("_on_game_board_action", "card_drop",
				{"card_id": tutorial.get("_selected_card_id"), "target": "play_zone"})
		elif target == "player_info" and step.get("effect") == "study_card":
			tutorial.call("_on_game_board_action", "study_card",
				{"card_id": tutorial.get("_selected_card_id")})
		elif target == "submit_button":
			tutorial.call("_on_game_board_action", "select_attackers", null)
		elif target in ["resolve_button", "resolve_combat_button"]:
			tutorial.call("_on_action_button_pressed")
		else:
			tutorial.call("_on_game_board_action", "target_click", target)
		await get_tree().process_frame
		if completed == 14:
			await preload("res://tests/VisualEvidence.gd").frames(get_tree(), "tutorial_transition")
		if chapter == tutorial.get("_lesson_index") and index == tutorial.get("_step_index") \
				and not tutorial.get("_lesson_complete"):
			_fail("Step %d did not advance: %s" % [completed + 1, target])
			return
		completed += 1
	if not tutorial.get("_lesson_complete") or not tutorial.get("_game_won"):
		_fail("Tutorial stopped before victory after %d steps" % completed)
		return
	print("Tutorial completed %d steps across %d chapters" % [completed, tutorial.LESSONS.size()])
	await _finish(0)

func _fail(message: String) -> void:
	push_error(message)
	await _finish(1)

func _finish(exit_code: int) -> void:
	# Exercise scene teardown before engine shutdown, including deferred frees.
	GS.close_connections()
	if is_instance_valid(_tutorial):
		_tutorial.queue_free()
	_tutorial = null
	await get_tree().process_frame
	await get_tree().process_frame
	if is_instance_valid(GS.gameSocket) or GS.gameState != null:
		push_error("Tutorial teardown retained match state")
		exit_code = 1
	# Stop all cues while the audio mixer is still processing frames.
	SFX.release_playback()
	for player in SFX._players.values():
		if player.playing or player.stream != null:
			push_error("Tutorial teardown retained audio playback")
			exit_code = 1
	await get_tree().create_timer(0.15).timeout
	get_tree().quit(exit_code)
