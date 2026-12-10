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
	expect_sound(&"card_draw", "Initial deal plays once")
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
	expect_sound(&"card_play", "Playing to stack is audible")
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
	expect_sound(&"damage", "Opponent damage is audible")
	SFX.observe(state)
	expect(heard.is_empty(), "Repeated damage snapshot does not replay its cue")
	player.set_health(29)
	SFX.observe(state)
	expect_sound(&"damage", "Player damage is audible")
	player.set_health(30)
	SFX.observe(state)
	expect(heard.is_empty(), "Healing does not sound like damage")
	state.set_turnPlayer("opponent")
	SFX.observe(state)
	expect_sound(&"turn_end", "Turn changes are audible")
	SFX.observe(state)
	expect(heard.is_empty(), "Repeated turn snapshot does not replay its cue")
	SFX.finish_match("sound-test", false)
	expect(heard.is_empty(), "A loss does not play victory")
	SFX.reset_match()
	SFX.finish_match("sound-test", true)
	expect_sound(&"victory", "Winning plays victory")
	SFX.finish_match("sound-test", true)
	expect(heard.is_empty(), "Duplicate game-end messages are silent")
	SFX.reset_match()
	state.set_id("second-match")
	SFX.observe(state)
	expect_sound(&"card_draw", "A new match gets a fresh initial deal")
	SFX.reset_match()
	check_simplification_regressions()
	SFX.reset_match()
	var capture := AudioEffectCapture.new()
	AudioServer.add_bus_effect(0, capture)
	for effect in SFX.SOUNDS:
		SFX.reset_match()
		await get_tree().create_timer(0.25).timeout
		capture.clear_buffer()
		SFX.play(effect)
		expect_sound(effect, "Sound can be played: " + str(effect))
		var audible := false
		# Dummy/headless devices can take several buffers to start mixing.
		for attempt in range(10):
			await get_tree().create_timer(0.1).timeout
			var frames := capture.get_buffer(capture.get_frames_available())
			for frame in frames:
				if frame.length() > 0.001:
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
	SFX.play(&"ui_confirm")
	heard.clear()
	SFX.release_playback()
	for audio_player in SFX._players.values():
		expect(not audio_player.playing and audio_player.stream == null, "Shutdown releases player and stream")
	SFX.release_playback()
	SFX.play(&"ui_confirm")
	expect(heard.is_empty(), "Released audio cannot restart")
	await get_tree().create_timer(0.15).timeout
	print("Sound checks: ", checks, "; failures: ", failures)
	get_tree().quit(0 if failures == 0 else 1)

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
