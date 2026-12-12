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
		if effect in [&"damage", &"damage_unit", &"combat_clash"]:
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
	ctx.expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).size() == 2,
		"Combat collision animates attacker and blocker impacts simultaneously")
	await ctx.get_tree().create_timer(0.60).timeout
	await ctx.get_tree().process_frame
	ctx.expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).is_empty(),
		"Simultaneous combat impact copies finish and are freed")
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

	# --- OMEN-CLIENT-ANIM-001 Phase 2 motion regressions ---
	var MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
	var saved_speed: int = O.animation_speed
	var saved_sfx: float = O.sfx_volume
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)
	ctx.expect(is_equal_approx(MotionTokens.duration(0.20), 0.20), "Normal speed preserves 200ms STANDARD token")
	O.set_animation_speed(MotionTokens.SPEED_FAST, false)
	ctx.expect(is_equal_approx(MotionTokens.duration(0.20), 0.11), "Fast speed scales STANDARD token by 0.55x")
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	ctx.expect(is_equal_approx(MotionTokens.duration(0.20), 0.0) and MotionTokens.is_reduced_motion(), "Reduced Motion scales durations to 0ms")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	var arc_p0 := Vector2(100.0, 500.0)
	var arc_p2 := Vector2(500.0, 500.0)
	var arc_ctrl: Vector2 = MotionTokens.arc_control_point(arc_p0, arc_p2)
	ctx.expect(MotionTokens.bezier_quad(arc_p0, arc_ctrl, arc_p2, 0.0).is_equal_approx(arc_p0), "Bezier arc starts at exact origin")
	ctx.expect(MotionTokens.bezier_quad(arc_p0, arc_ctrl, arc_p2, 1.0).is_equal_approx(arc_p2), "Bezier arc ends at exact destination")
	ctx.expect(MotionTokens.bezier_quad(arc_p0, arc_ctrl, arc_p2, 0.5).y < 500.0, "Bezier arc lifts upward at midpoint")

	# D4 persistence round-trip using a temporary user:// path.
	var tmp_cfg := "user://test_omen_anim_settings.cfg"
	O.set_animation_speed(MotionTokens.SPEED_FAST, false)
	O.set_sfx_volume(65.0, false)
	ctx.expect(O.save_settings(tmp_cfg) == OK, "Options.save_settings writes settings.cfg cleanly")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)
	O.set_sfx_volume(20.0, false)
	ctx.expect(O.load_settings(tmp_cfg) == OK, "Options.load_settings reads persisted settings.cfg")
	ctx.expect(O.animation_speed == MotionTokens.SPEED_FAST and is_equal_approx(O.sfx_volume, 65.0),
		"Persisted animation_speed and sfx_volume round-trip accurately")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(tmp_cfg))
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	# Board VFX: Shield absorb (amber hex, NO crimson flash, single SFX), Shield break, Heal badge, Turn banner, Deck draw, Reduced Motion.
	var anim_state = ctx.populate_state(GS.ServerGameMessages.GameStateP.new())
	anim_state.set_turnPlayer("player")
	anim_state.set_activePlayer("player")
	anim_state.set_phase(GS.Types.Phase.MAIN_BEFORE)
	anim_state.get_player().set_deckSize(10)
	var warded = ctx.sample_card(GS.ServerGameMessages)
	warded.set_id("warded-unit")
	warded.get_combat().set_health(5)
	warded.get_combat().set_shield(3)
	anim_state.get_player().get_play().append(warded)
	var anim_board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	anim_board.set_script(ctx.TestBoard)
	anim_board.card_move_duration = 0.20
	ctx.root.add_child(anim_board)
	anim_board.initialize_game_state(anim_state)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame

	# In-match OptionsOverlay exposes AnimSpeedOption with >=44px touch height.
	var anim_opt := anim_board.find_child("AnimSpeedOption", true, false) as OptionButton
	ctx.expect(is_instance_valid(anim_opt) and anim_opt.item_count == 3 and anim_opt.custom_minimum_size.y >= 44.0,
		"In-match OptionsOverlay exposes 3-state AnimSpeedOption meeting 44px touch target")

	# Shield absorb (3 -> 1, HP unchanged): amber hex VFX + badge, NO crimson self_modulate flash, exact 1 shield_absorb SFX.
	var shield_sounds: Array[StringName] = []
	var on_sfx := func(effect: StringName):
		if effect in [&"shield_absorb", &"shield_break", &"damage", &"damage_unit"]:
			shield_sounds.append(effect)
	SFX.effect_played.connect(on_sfx)
	var warded_view: Control = anim_board.find_child("PlayerUnitArea", true, false).get_child(0)
	warded.get_combat().set_shield(1)
	anim_board.update_game_state(anim_state)
	await ctx.get_tree().process_frame
	var vfx_layer: Control = anim_board._card_movement.get_vfx_overlay()
	var shield_nodes := vfx_layer.get_children().filter(func(c): return c.name.begins_with("ShieldVfx_"))
	var badge_nodes := vfx_layer.get_children().filter(func(c): return c.name.begins_with("FloatingBadge_"))
	ctx.expect(shield_nodes.size() >= 1 and not bool(shield_nodes[0].get_meta("shield_broken", true)),
		"Shield absorb spawns non-broken hexagonal amber ShieldVfx")
	ctx.expect(badge_nodes.size() >= 1 and badge_nodes[0].text == "-2 SHD",
		"Shield absorb spawns floating -2 SHD badge")
	ctx.expect(warded_view.self_modulate == Color.WHITE,
		"Pure shield absorb does NOT flash unit crimson")
	ctx.expect(shield_sounds == [&"shield_absorb"],
		"Shield absorb emits shield_absorb SFX exactly once (OMEN-AUDIO-002)")

	# Shield break (1 -> 0): broken hex shard VFX + exact 1 shield_break SFX.
	shield_sounds.clear()
	warded.get_combat().set_shield(0)
	anim_board.update_game_state(anim_state)
	await ctx.get_tree().process_frame
	var broken_nodes := vfx_layer.get_children().filter(func(c): return c.name.begins_with("ShieldVfx_") and bool(c.get_meta("shield_broken", false)))
	ctx.expect(broken_nodes.size() >= 1, "Shield break spawns shattering hexagonal ShieldVfx")
	ctx.expect(shield_sounds == [&"shield_break"], "Shield break emits shield_break SFX exactly once (OMEN-AUDIO-002)")
	SFX.effect_played.disconnect(on_sfx)

	# Heal spawns floating +2 sage-emerald badge without damage SFX.
	warded.get_combat().set_health(7)
	anim_board.update_game_state(anim_state)
	await ctx.get_tree().process_frame
	var heal_badges := vfx_layer.get_children().filter(func(c): return c.name.begins_with("FloatingBadge_") and c.text == "+2")
	ctx.expect(heal_badges.size() >= 1, "Unit heal spawns floating +2 badge")

	# Turn change spawns non-blocking TurnBannerLayer.
	anim_state.set_turnPlayer("opponent")
	anim_board.update_game_state(anim_state)
	await ctx.get_tree().process_frame
	var banner: Node = anim_board.get_node_or_null("TurnBannerLayer")
	var banner_panel := banner.get_node_or_null("TurnBannerPanel") as Control if is_instance_valid(banner) else null
	ctx.expect(is_instance_valid(banner_panel) and banner_panel.mouse_filter == Control.MOUSE_FILTER_IGNORE,
		"Turn transition spawns non-blocking TurnBannerPanel")

	# Deck-to-Hand draw after initial deal animates from deck.
	var drawn = ctx.sample_card(GS.ServerGameMessages)
	drawn.set_id("drawn-card")
	anim_state.get_player().set_deckSize(9)
	anim_state.get_player().get_hand().append(drawn)
	anim_board.update_game_state(anim_state)
	ctx.expect(anim_board._card_movement.motions.has("drawn-card"),
		"Post-deal draw animates new hand card from deck")

	# Reduced Motion resolves zone movement synchronously with zero active motions.
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	anim_state.get_player().get_hand().erase(drawn)
	anim_state.get_stack().append(drawn)
	anim_board.update_game_state(anim_state)
	ctx.expect(not anim_board._card_movement.motions.has("drawn-card"),
		"Reduced Motion completes zone movement synchronously")

	anim_board.queue_free()
	await ctx.get_tree().process_frame
	O.set_animation_speed(saved_speed, false)
	O.set_sfx_volume(saved_sfx, false)
