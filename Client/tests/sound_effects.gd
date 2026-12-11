extends Node
## Run: godot --headless --path . res://tests/sound_effects.tscn

var heard := []
var checks := 0
var failures := 0

func expect(condition: bool, description: String):
	checks += 1
	if not condition:
		failures += 1
		printerr("FAIL: ", description)

func expect_sound(effect: StringName, description: String):
	expect(heard == [effect], description + ": " + str(heard))
	heard.clear()

func card(id: String):
	var result = GS.Types.CardP.new()
	result.set_id(id)
	return result

func _ready():
	call_deferred("run")

func run():
	SFX.effect_played.connect(func(effect): heard.append(effect))
	SFX.reset_match()
	var state = GS.Types.GameStateP.new()
	state.set_id("sound-test")
	state.set_turnPlayer("player")
	var player = state.new_player()
	player.set_health(30)
	player.set_deckSize(40)
	var opponent = state.new_opponent()
	opponent.set_health(30)
	player.get_hand().append(card("first"))
	SFX.observe(state)
	expect_sound(&"card_draw_opening", "Initial deal plays opening cue once")
	SFX.observe(state)
	expect(heard.is_empty(), "Repeated snapshot is silent")
	player.get_hand().append(card("drawn"))
	player.set_deckSize(39)
	SFX.observe(state)
	expect_sound(&"card_draw", "Drawing a card is audible")
	player.set_maxEnergy(1)
	SFX.observe(state)
	expect_sound(&"study", "Studying is audible")
	SFX.observe(state)
	expect(heard.is_empty(), "Repeated study snapshot does not replay its cue")
	state.get_stack().append(player.get_hand().pop_front())
	SFX.observe(state)
	expect_sound(&"card_play", "Playing untyped card to stack falls back to card_play")
	player.get_play().append(state.get_stack().pop_front())
	SFX.observe(state)
	expect(heard.is_empty(), "Resolving the same card does not replay its cue")
	state.add_attackers("first")
	SFX.observe(state)
	expect_sound(&"attack", "Declaring attackers is audible")
	SFX.observe(state)
	expect(heard.is_empty(), "Unchanged attackers do not retrigger")
	opponent.set_health(28)
	SFX.observe(state)
	expect_sound(&"damage", "Opponent damage is audible in headless fallback")
	SFX.observe(state)
	expect(heard.is_empty(), "Repeated damage snapshot does not replay its cue")
	SFX.clear_cooldowns()
	player.set_health(29)
	SFX.observe(state)
	expect_sound(&"damage", "Player damage is audible in headless fallback")
	player.set_health(30)
	SFX.observe(state)
	expect(heard.is_empty(), "Healing does not sound like damage")
	state.set_turnPlayer("opponent")
	SFX.observe(state)
	expect_sound(&"turn_end", "Turn changes fall back to turn_end when player IDs are unset")
	SFX.observe(state)
	expect(heard.is_empty(), "Repeated turn snapshot does not replay its cue")
	SFX.finish_match("sound-test", false)
	expect_sound(&"defeat", "A loss plays defeat instead of victory")
	SFX.reset_match()
	SFX.finish_match("sound-test", true)
	expect_sound(&"victory", "Winning plays victory")
	SFX.finish_match("sound-test", true)
	expect(heard.is_empty(), "Duplicate game-end messages are silent")
	SFX.reset_match()
	state.set_id("second-match")
	SFX.observe(state)
	expect_sound(&"card_draw_opening", "A new match gets a fresh initial deal")
	SFX.reset_match()
	check_tier1_audio_regressions()
	SFX.reset_match()
	check_simplification_regressions()
	SFX.reset_match()
	var capture := AudioEffectCapture.new()
	AudioServer.add_bus_effect(0, capture)
	for effect in SFX.SOUNDS:
		SFX.reset_match()
		await get_tree().create_timer(0.15).timeout
		capture.clear_buffer()
		SFX.play(effect, true)
		expect_sound(effect, "Sound can be played: " + str(effect))
		var audible := false
		# Dummy/headless devices can take several buffers to start mixing.
		for attempt in range(10):
			await get_tree().create_timer(0.08).timeout
			var frames := capture.get_buffer(capture.get_frames_available())
			for frame in frames:
				if frame.length() > 0.0005:
					audible = true
					break
			if audible:
				break
		expect(audible, "Mixer produces nonzero samples: " + str(effect))
		SFX.reset_match()
		capture.clear_buffer()
	AudioServer.remove_bus_effect(0, AudioServer.get_bus_effect_count(0) - 1)
	capture = null
	# Release even the menu cue, which reset_match deliberately preserves.
	SFX.play(&"ui_confirm", true)
	heard.clear()
	SFX.release_playback()
	for audio_player in SFX._players.values():
		expect(not audio_player.playing and audio_player.stream == null, "Shutdown releases player and stream")
	SFX.release_playback()
	SFX.play(&"ui_confirm", true)
	expect(heard.is_empty(), "Released audio cannot restart")
	await get_tree().create_timer(0.15).timeout
	print("Sound checks: ", checks, "; failures: ", failures)
	get_tree().quit(0 if failures == 0 else 1)

func typed_card(id: String, types: Array):
	var c = card(id)
	for t in types:
		c.add_types(t)
	return c

func check_tier1_audio_regressions():
	# 1. Bus layout & Master Limiter
	expect(AudioServer.get_bus_index("SFX") >= 0, "SFX bus exists")
	expect(AudioServer.get_bus_index("SFX_UI") >= 0, "SFX_UI bus exists")
	expect(AudioServer.get_bus_index("SFX_Gameplay") >= 0, "SFX_Gameplay bus exists")
	expect(AudioServer.get_bus_index("SFX_Stingers") >= 0, "SFX_Stingers bus exists")
	expect(AudioServer.get_bus_index("Music") >= 0, "Music bus exists")
	var has_limiter := false
	for i in range(AudioServer.get_bus_effect_count(0)):
		if AudioServer.get_bus_effect(0, i) is AudioEffectLimiter:
			has_limiter = true
	expect(has_limiter, "Master bus has AudioEffectLimiter")
	expect(SFX.SOUNDS[&"card_draw"] is AudioStreamRandomizer, "card_draw uses AudioStreamRandomizer")
	expect(SFX.SOUNDS[&"card_draw"].streams_count >= 3, "card_draw has >= 3 variations")

	# 2. Mute slider bug fix (-60 dB non-mute -> true AudioServer.set_bus_mute)
	var options_menu = preload("res://src/GameBoard/OptionsMenu.gd").new()
	var sfx_bus := AudioServer.get_bus_index("SFX")
	var prev_db := AudioServer.get_bus_volume_db(sfx_bus)
	var prev_mute := AudioServer.is_bus_mute(sfx_bus)
	options_menu._on_sfx_volume_changed(0.0)
	expect(AudioServer.is_bus_mute(sfx_bus), "Setting SFX slider to 0% mutes the SFX bus")
	options_menu._on_sfx_volume_changed(50.0)
	expect(not AudioServer.is_bus_mute(sfx_bus), "Setting SFX slider to 50% unmutes the SFX bus")
	AudioServer.set_bus_mute(sfx_bus, prev_mute)
	AudioServer.set_bus_volume_db(sfx_bus, prev_db)
	options_menu.free()

	# 3. Per-cue cooldowns
	SFX.reset_match()
	heard.clear()
	SFX.play(&"card_draw")
	SFX.play(&"card_draw")
	expect(heard == [&"card_draw"], "Duplicate cue within cooldown window is suppressed: " + str(heard))
	SFX.play(&"card_draw", true)
	expect(heard.size() == 2, "ignore_cooldown bypasses cooldown when requested")
	heard.clear()

	# 4. GameEndReason stinger routing
	SFX.reset_match()
	SFX.finish_match("alt-win-1", true, GS.ServerGameMessages.GameEndReason.GAME_END_ALT_VICTORY)
	expect_sound(&"alt_victory_generic", "GAME_END_ALT_VICTORY win plays alt_victory_generic")
	SFX.reset_match()
	SFX.finish_match("health-win-1", true, GS.ServerGameMessages.GameEndReason.GAME_END_HEALTH)
	expect_sound(&"victory", "GAME_END_HEALTH win plays victory")
	SFX.reset_match()
	SFX.finish_match("debt-loss-1", false, GS.ServerGameMessages.GameEndReason.GAME_END_DEBT)
	expect_sound(&"defeat", "GAME_END_DEBT loss plays defeat")

	# 5. Snapshot cues: typed card plays, discard, blockers, faction knowledge, transforms, turns, unit death, shield
	SFX.reset_match()
	var s = GS.Types.GameStateP.new()
	s.set_id("tier1-match")
	s.set_turnPlayer("p1")
	var p = s.new_player()
	p.set_id("p1")
	p.set_health(30)
	p.set_shield(5)
	p.set_deckSize(30)
	var o = s.new_opponent()
	o.set_id("p2")
	o.set_health(30)
	o.set_shield(3)
	var hand_c = typed_card("h-disc", ["Unit"])
	p.get_hand().append(hand_c)
	SFX.observe(s)
	expect_sound(&"card_draw_opening", "Tier 1 initial deal plays opening cue")

	# Discard
	p.get_hand().clear()
	p.get_discardPile().append(hand_c)
	SFX.observe(s)
	expect_sound(&"card_discard", "Moving card from hand to discard plays card_discard")

	# Typed plays
	var u = typed_card("u-play", ["Unit"])
	u.new_transforming().set_transformed(false)
	s.get_stack().append(u)
	SFX.observe(s)
	expect_sound(&"card_play_unit", "Unit play triggers card_play_unit")
	p.get_play().append(s.get_stack().pop_front())
	SFX.observe(s)
	expect(heard.is_empty(), "Resolving unit to play does not retrigger")

	var a = typed_card("a-play", ["Asset"])
	a.new_transforming().set_transformed(false)
	p.get_play().append(a)
	SFX.observe(s)
	expect_sound(&"card_play_asset", "Asset play triggers card_play_asset")

	var act = typed_card("act-play", ["Action"])
	s.get_stack().append(act)
	SFX.observe(s)
	expect_sound(&"card_play_action", "Action play triggers card_play_action")
	s.get_stack().clear()
	SFX.observe(s)

	var fast = typed_card("fast-play", ["Action", "Fast"])
	s.get_stack().append(fast)
	SFX.observe(s)
	expect_sound(&"card_play_fast", "Fast card triggers card_play_fast")
	s.get_stack().clear()
	SFX.observe(s)

	var ab = typed_card("ab-1", ["Ability"])
	s.get_stack().append(ab)
	SFX.observe(s)
	expect_sound(&"ability_activate", "Ability stack object triggers ability_activate")
	s.get_stack().clear()
	SFX.observe(s)

	# Blockers
	s.add_blockers("u-play")
	SFX.observe(s)
	expect_sound(&"block_declare", "Declaring blocker plays block_declare")

	# Faction Knowledge accents
	var kg = p.add_knowledgePool()
	kg.set_knowledge(GS.Types.Knowledge.BLUE)
	kg.set_count(1)
	SFX.observe(s)
	expect_sound(&"knowledge_gain_parallax", "Blue knowledge gain plays Parallax accent")

	var kg2 = p.add_knowledgePool()
	kg2.set_knowledge(GS.Types.Knowledge.PURPLE)
	kg2.set_count(1)
	SFX.observe(s)
	expect_sound(&"knowledge_gain_covenant", "Purple knowledge gain plays Covenant accent")

	# Transforms
	u.get_transforming().set_transformed(true)
	SFX.observe(s)
	expect_sound(&"transform_unit", "Unit transform plays transform_unit")
	a.get_transforming().set_transformed(true)
	SFX.observe(s)
	expect_sound(&"transform_asset", "Asset transform plays transform_asset")

	# Unit death
	p.get_play().erase(u)
	p.get_discardPile().append(u)
	SFX.observe(s)
	expect_sound(&"unit_death", "Unit moving from play to discard plays unit_death")

	# Turn transitions with player IDs
	s.set_turnPlayer("p2")
	SFX.observe(s)
	expect_sound(&"turn_start_opponent", "Opponent turn plays turn_start_opponent")
	s.set_turnPlayer("p1")
	SFX.observe(s)
	expect_sound(&"turn_start_player", "Local player turn plays turn_start_player")

	# Headless shield absorb & break
	p.set_shield(2)
	SFX.observe(s)
	expect_sound(&"shield_absorb", "Partial shield drop plays shield_absorb")
	p.set_shield(0)
	SFX.observe(s)
	expect_sound(&"shield_break", "Shield dropping to 0 plays shield_break")

	# 6. BoardDamagePresentation double-trigger fix & event sound routing
	var presentation = preload("res://src/GameBoard/BoardDamagePresentation.gd")
	expect(presentation._sound_for_event({"kind": "collision"}) == &"combat_clash", "Collision maps to combat_clash")
	expect(presentation._sound_for_event({"kind": "card", "health_before": 5, "health_after": 3, "shield_before": 0, "shield_after": 0}) == &"damage_unit", "Unit hit maps to damage_unit")
	expect(presentation._sound_for_event({"kind": "player", "health_before": 30, "health_after": 27, "shield_before": 0, "shield_after": 0}) == &"damage", "Player hit maps to damage")
	expect(presentation._sound_for_event({"kind": "player", "health_before": 30, "health_after": 30, "shield_before": 4, "shield_after": 2}) == &"shield_absorb", "Shield absorption maps to shield_absorb")
	expect(presentation._sound_for_event({"kind": "player", "health_before": 30, "health_after": 30, "shield_before": 2, "shield_after": 0}) == &"shield_break", "Shield break maps to shield_break")

	SFX.set_board_damage_presentation_active(true)
	heard.clear()
	p.set_health(25)
	SFX.observe(s)
	expect(heard.is_empty(), "SFX.observe suppresses immediate player damage when BoardDamagePresentation is active")
	presentation.play({"kind": "player", "panel": null, "source": "", "health_before": 30, "health_after": 25, "shield_before": 0, "shield_after": 0},
		func(_id): return null, func(_v): pass, func(_a, _b): pass, func(_a, _b, _c): pass)
	expect_sound(&"damage", "BoardDamagePresentation.play emits player damage exactly once")
	SFX.set_board_damage_presentation_active(false)

func check_simplification_regressions():
	expect(SFX._ids([]) == [], "SFX._ids maps empty list")
	expect(SFX._ids([card("a"), card("b")]) == ["a", "b"], "SFX._ids maps card IDs in order")
	expect(not SFX._has_new_ids(["a", "b"], ["b", "a"]), "SFX._has_new_ids ignores reordered IDs")
	expect(SFX._has_new_ids(["a", "c"], ["a", "b"]), "SFX._has_new_ids detects newly added ID")
	expect(not SFX._has_new_ids([], ["a"]), "SFX._has_new_ids handles empty current list")

	var multi_state = GS.Types.GameStateP.new()
	multi_state.set_id("multi-zone")
	multi_state.set_turnPlayer("p1")
	var p = multi_state.new_player()
	p.set_health(30)
	p.set_deckSize(30)
	var opp = multi_state.new_opponent()
	opp.set_health(30)
	SFX.observe(multi_state)
	heard.clear()
	multi_state.get_stack().append(card("opp-spell"))
	SFX.observe(multi_state)
	expect_sound(&"card_play", "Stack entry triggers card_play")
	opp.get_play().append(multi_state.get_stack().pop_front())
	SFX.observe(multi_state)
	expect(heard.is_empty(), "Resolving stack card to opponent play does not replay card_play")

	var prev_game_state = GS.gameState
	var prev_game_type = GS.gameType
	GS.gameState = multi_state

	expect(not GS.can_attack(), "can_attack is false with no attackers")
	var unit = card("u1")
	unit.new_damagable().set_canAttack(true)
	p.get_play().append(unit)
	expect(GS.can_attack(), "can_attack is true when a play card can attack")

	expect(not GS.can_block(), "can_block is false without possibleBlockTargets")
	unit.get_damagable().set_canBlock(true)
	unit.get_damagable().new_combat()
	expect(not GS.can_block(), "can_block remains false when possibleBlockTargets is empty")
	unit.get_damagable().get_combat().add_possibleBlockTargets("att1")
	expect(GS.can_block(), "can_block is true when possibleBlockTargets is populated")

	expect(not GS.has_action(), "has_action is false with no legal hand or play actions")
	var hand_card = card("h1")
	hand_card.new_studiable().set_canStudy(true)
	p.get_hand().append(hand_card)
	expect(GS.has_action(), "has_action is true for studiable hand card")
	hand_card.get_studiable().set_canStudy(false)
	expect(not GS.has_action(), "has_action clears when hand action is removed")
	unit.new_activatable().set_canActivate(true)
	expect(GS.has_action(), "has_action is true for activatable play card")

	var p_disc = card("p-disc")
	var o_disc = card("o-disc")
	p.get_discardPile().append(p_disc)
	opp.get_discardPile().append(o_disc)

	GS.clear_popup()
	SS.clear_selection_data()
	SS.selection_candidates = [card("cand1")]
	var list_opt = GS.Types.Targeting.new()
	list_opt.set_id("sel-list")
	list_opt.set_minTargets(1)
	list_opt.set_maxTargets(1)
	list_opt.set_targetMessage("Pick list")
	list_opt.set_targetingZone(GS.Types.SelectFromType.LIST)
	SS.unpack_selection(list_opt)
	expect(GS.popup_discard_pile and not GS.ability_selection_popup, "LIST selection opens popup_discard_pile")
	expect(GS.popup_message == "Pick list" and SS.selection_message == "", "LIST selection moves message to GS.popup_message")
	expect(GS.popup_cards.size() == 1 and GS.popup_cards[0].get_id() == "cand1", "LIST selection copies candidates")
	SS.selection_candidates.clear()
	expect(GS.popup_cards.size() == 1, "LIST popup_cards is duplicated independently")

	GS.clear_popup()
	SS.clear_selection_data()
	SS.unpack_selection(list_opt)
	expect(not GS.popup_discard_pile and GS.popup_cards.is_empty(), "LIST selection with empty candidates does not open popup")

	GS.clear_popup()
	SS.clear_selection_data()
	var p_disc_opt = GS.Types.Targeting.new()
	p_disc_opt.set_id("sel-p-disc")
	p_disc_opt.set_minTargets(1)
	p_disc_opt.set_maxTargets(1)
	p_disc_opt.set_targetMessage("Pick player discard")
	p_disc_opt.set_targetingZone(GS.Types.SelectFromType.DISCARD_PILE)
	p_disc_opt.add_possibleTargets("p-disc")
	SS.unpack_selection(p_disc_opt)
	expect(GS.popup_discard_pile and GS.popup_cards == p.get_discardPile(), "DISCARD_PILE selects player discard when target matches")
	expect(GS.popup_message == "Pick player discard" and SS.selection_message == "", "DISCARD_PILE moves message to GS.popup_message")

	GS.clear_popup()
	SS.clear_selection_data()
	var o_disc_opt = GS.Types.Targeting.new()
	o_disc_opt.set_id("sel-o-disc")
	o_disc_opt.set_minTargets(1)
	o_disc_opt.set_maxTargets(1)
	o_disc_opt.set_targetMessage("Pick opp discard")
	o_disc_opt.set_targetingZone(GS.Types.SelectFromType.DISCARD_PILE)
	o_disc_opt.add_possibleTargets("o-disc")
	SS.unpack_selection(o_disc_opt)
	expect(GS.popup_discard_pile and GS.popup_cards == opp.get_discardPile(), "DISCARD_PILE falls back to opponent discard")

	GS.clear_popup()
	SS.clear_selection_data()
	o_disc_opt.set_maxTargets(0)
	SS.unpack_selection(o_disc_opt)
	expect(not GS.popup_discard_pile and GS.popup_cards.is_empty(), "DISCARD_PILE with maxTargets 0 does not open popup")

	GS.gameType = GS.Types.GameType.NOGAME
	var game_sock = GameSocket.new()
	var game_failures := []
	game_sock.connection_failed.connect(func(reason): game_failures.append(reason))
	expect(game_sock.connect_to_server() == ERR_INVALID_PARAMETER, "GameSocket rejects unconfigured URL")
	expect(not game_sock._polling and game_failures.size() == 1, "GameSocket failure clears polling and signals once")
	game_sock.close()
	game_sock.free()

	var draft_sock = DraftSocket.new()
	var draft_failures := []
	draft_sock.connection_failed.connect(func(reason): draft_failures.append(reason))
	expect(draft_sock.connect_to_server() == ERR_INVALID_PARAMETER, "DraftSocket rejects unconfigured URL")
	expect(not draft_sock._polling and draft_failures.size() == 1, "DraftSocket failure clears polling and signals once")
	draft_sock.close()
	draft_sock.free()

	var server_sock = Websocket.new()
	server_sock.close()
	expect(not server_sock._polling, "ServerSocket close keeps polling false on unopened peer")
	server_sock.free()

	GS.clear_popup()
	SS.clear_selection_data()
	GS.connection_error = ""
	GS.gameType = prev_game_type
	GS.gameState = prev_game_state
