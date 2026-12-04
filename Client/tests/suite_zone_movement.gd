extends RefCounted
## Isolated assertions; shared fixtures and reporting remain in regression.gd.

static func run(ctx):
	O.smart_pass = false
	GS.playerId = "player"
	var state = ctx.populate_state(GS.ServerMessages.GameStateP.new())
	var moving = ctx.sample_card(GS.ServerMessages)
	moving.set_id("moving")
	var untouched = ctx.sample_card(GS.ServerMessages)
	untouched.set_id("untouched")
	state.get_player().get_hand().append_array([moving, untouched])
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.TestBoard)
	board.card_move_duration = 0.20
	ctx.root.add_child(board)
	board.initialize_game_state(state)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	ctx.expect(not is_instance_valid(board._card_movement), "Initial snapshot does not animate the initial deal")
	var hand = board.find_child("PlayerHand")
	var source = hand.get_child(0)
	var stable_view = hand.get_child(1)
	var origin = board._screen_card_rect(source)
	ctx.expect(origin.size.x > 0 and origin.size.y > 0, "Animation captures a laid-out source rectangle")
	moving.get_combat().set_health(5)
	board.update_game_state(state)
	ctx.expect(not is_instance_valid(board._card_movement), "In-place stat changes do not start a movement")

	state.get_player().get_hand().erase(moving)
	state.get_stack().append(moving)
	board.update_game_state(state)
	var animation = board._card_movement
	ctx.expect(is_instance_valid(animation) and animation.motions.has("moving"), "Hand-to-stack move starts an animation")
	var first_motion = animation.motions.moving
	var ghost = first_motion.ghost
	var destination = board.find_child("Stack").get_child(0)
	ctx.expect(animation.screen_rect(ghost).position.is_equal_approx(origin.position), "Moving copy begins at the old screen position")
	ctx.expect(animation.screen_rect(ghost).size.is_equal_approx(origin.size), "Moving copy begins at the old card size")
	ctx.expect(destination.visible and destination.modulate.a == 0, "Destination reserves its slot without drawing a duplicate")
	ctx.expect(ghost.mouse_filter == Control.MOUSE_FILTER_IGNORE and ghost.find_child("InternalContainer").mouse_filter == Control.MOUSE_FILTER_IGNORE, "Moving copy ignores mouse input")
	ctx.expect(destination.find_child("InternalContainer").mouse_filter == Control.MOUSE_FILTER_IGNORE, "Invisible destination cannot receive clicks")
	ctx.expect(hand.get_child(0) == stable_view and stable_view.modulate.a == 1, "Unchanged neighbours remain visible and keep identity")

	ctx.expect(first_motion.progress == 0.0 and first_motion.tween.is_running(), "Card movement starts an active tween at the source")
	var equal_state = GS.ServerGameMessages.GameStateP.new()
	equal_state.from_bytes(state.to_bytes())
	board.update_game_state(equal_state)
	ctx.expect(animation.motions.moving.ghost == ghost, "Equal snapshot does not restart the current movement")
	state = equal_state
	moving = state.get_stack()[0]
	moving.get_combat().set_health(8)
	board.update_game_state(state)
	ctx.expect(animation.motions.moving.ghost == ghost and ghost.find_child("Health").text == "8", "Changed card data refreshes the moving copy without restarting it")

	# Retarget before the first flight completes; start from the visible ghost.
	var interrupted_rect = animation.screen_rect(ghost)
	state.get_stack().clear()
	state.get_player().get_play().append(moving)
	board.update_game_state(state)
	var second_motion = animation.motions.moving
	var square_destination = board.find_child("PlayerUnitArea").get_child(0)
	ctx.expect(second_motion.ghost != ghost, "Consecutive zone changes replace the old presentation copy")
	ctx.expect(second_motion.origin.position.is_equal_approx(interrupted_rect.position) and second_motion.origin.size.is_equal_approx(interrupted_rect.size), "Interrupted movement resumes from its current visible rectangle")
	ctx.expect(ghost.is_queued_for_deletion(), "Interrupted movement releases its old copy")
	ctx.expect(square_destination.modulate.a == 0, "Square destination waits for the moving copy")
	var current_ghost = second_motion.ghost
	await ctx.get_tree().create_timer(0.30).timeout
	ctx.expect(animation.motions.is_empty(), "Completed tween removes its bookkeeping entry")
	ctx.expect(square_destination.modulate.a == 1 and square_destination.visible, "Completion restores destination visibility")
	ctx.expect(square_destination.find_child("InternalContainer").mouse_filter != Control.MOUSE_FILTER_IGNORE, "Completion restores destination mouse handling")
	ctx.expect(not square_destination.find_child("AbilityPanel").visible, "Square battlefield cards keep their text panel hidden")
	ctx.expect(not is_instance_valid(current_ghost), "Completed moving copy is freed")
	ctx.expect(board.find_child("PlayerUnitArea").get_child(0) == square_destination, "Animation does not replace the destination view")
	var resting_position = square_destination.position
	moving.set_depleted(true)
	board.update_game_state(state)
	ctx.expect(absf(square_destination.rotation_degrees - 15.0) < 0.1
		and not square_destination.find_child("DepletePanel").visible,
		"Depleted units rotate without a dimming overlay")
	moving.set_depleted(false)
	board.update_game_state(state)
	ctx.expect(absf(square_destination.rotation_degrees) < 0.1, "Ready units return upright")
	var square_internal = square_destination.find_child("InternalContainer")
	square_internal.hover = true
	square_internal._hover_lift.update(0.2, true)
	moving.get_combat().set_attackTarget("opponent")
	board.update_game_state(state)
	ctx.expect(not square_internal.hover and square_destination.position.is_equal_approx(resting_position), "Attacking resets a raised unit to its battlefield slot")
	moving.get_combat().set_attackTarget("")
	board.update_game_state(state)
	ctx.expect(square_destination.position.is_equal_approx(resting_position), "Unit remains in its slot after combat")
	var impact_calls: Array = []
	var flash_calls: Array = []
	var presentation = preload("res://src/GameBoard/BoardDamagePresentation.gd")
	presentation.collision("missing", "moving", func(id): return square_destination if id == "moving" else null,
		func(view): flash_calls.append(view), func(view, target, travel): impact_calls.append([view, target, travel]))
	ctx.expect(impact_calls.is_empty() and flash_calls.is_empty(), "Collision presentation ignores missing views")
	presentation.impact("moving", square_destination, func(_id): return square_destination,
		func(view, target, travel): impact_calls.append([view, target, travel]))
	ctx.expect(impact_calls.size() == 1 and is_equal_approx(float(impact_calls[0][2]), 0.9), "Impact presentation preserves player travel factor")
	var damage_sounds: Array[StringName] = []
	SFX.effect_played.connect(func(effect: StringName):
		if effect == &"damage":
			damage_sounds.append(effect))
	moving.get_combat().set_health(4)
	board.update_game_state(state)
	await ctx.get_tree().process_frame
	ctx.expect(square_destination.self_modulate.r > square_destination.self_modulate.g, "Combat damage flashes the unit")
	ctx.expect(not damage_sounds.is_empty(), "Damage animation plays its sound effect")
	var combat_attacker = ctx.sample_card(GS.ServerGameMessages)
	combat_attacker.set_id("combat-attacker")
	combat_attacker.get_combat().set_attackTarget("player")
	state.get_opponent().get_play().append(combat_attacker)
	moving.get_combat().set_blockedAttacker("combat-attacker")
	board.update_game_state(state)
	moving.get_combat().set_health(3)
	combat_attacker.get_combat().set_health(2)
	board.update_game_state(state)
	await ctx.get_tree().process_frame
	ctx.expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).size() == 1,
		"Combat damage starts one impact at a time")
	await ctx.get_tree().create_timer(0.48).timeout
	ctx.expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).size() == 1,
		"The second combat card animates after the first")
	await ctx.get_tree().create_timer(0.48).timeout
	ctx.expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).is_empty(),
		"Sequential combat impact copies finish and are freed")
	state.get_opponent().get_play().clear()
	moving.get_combat().set_blockedAttacker("")
	board.update_game_state(state)

	# A card removed by a newer snapshot cancels its movement safely.
	state.get_player().get_play().clear()
	state.get_player().get_discardPile().append(moving)
	board.update_game_state(state)
	ctx.expect(animation.motions.has("moving"), "Battlefield-to-discard move is animated")
	var discarded_ghost = animation.motions.moving.ghost
	state.get_player().get_discardPile().clear()
	board.update_game_state(state)
	ctx.expect(not animation.motions.has("moving"), "Removing a destination cancels its movement")
	await ctx.get_tree().process_frame
	ctx.expect(not is_instance_valid(discarded_ghost), "Cancelled moving copy is freed")

	# A duration of zero is an explicit reduced-motion option.
	board.card_move_duration = 0.0
	state.get_player().get_hand().append(moving)
	board.update_game_state(state)
	await ctx.get_tree().process_frame
	state.get_player().get_hand().erase(moving)
	state.get_stack().append(moving)
	board.update_game_state(state)
	ctx.expect(animation.motions.is_empty() and board.find_child("Stack").get_child(0).modulate.a == 1, "Zero duration performs an immediate visible move")

	# Scene exit during a live flight cancels tweens and releases their copies.
	board.card_move_duration = 0.20
	await ctx.get_tree().process_frame
	state.get_stack().clear()
	state.get_player().get_play().append(moving)
	board.update_game_state(state)
	var exit_ghost = animation.motions.moving.ghost
	board.queue_free()
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	ctx.expect(not is_instance_valid(animation) and not is_instance_valid(exit_ghost), "Scene exit releases the animation layer and moving cards")
