extends Node
## Graphical visual-capture check for OMEN-EMOTES-001 (run under xvfb-run -a @ 1920x1080).

const EmoteCatalog = preload("res://src/GameBoard/EmoteCatalog.gd")

class VisualEmoteBoard:
	extends "res://src/GameBoard/GameBoard.gd"
	func _ready():
		_apply_reference_board_composition()
	func initialize_game_socket():
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()
	func _exit_tree():
		_state_revision += 1

func _ready() -> void:
	call_deferred("_run_capture")

func _sample_card(card_id: String, set_code: String, card_name: String, cost: String,
		color_enum: int, atk: int, hp: int, controller: String):
	var c = GS.ServerMessages.CardP.new()
	c.set_id(card_id)
	c.set_name(card_name)
	c.set_set(set_code)
	c.new_playable().set_cost(cost)
	var kc = c.get_playable().add_knowledgeCost()
	kc.set_knowledge(color_enum)
	kc.set_count(1)
	c.add_types("Unit")
	c.set_controller(controller)
	c.new_damagable().new_combat().set_health(hp)
	c.get_damagable().get_combat().set_attack(atk)
	return c

func _build_fixture_state():
	var state = GS.ServerMessages.GameStateP.new()
	state.set_id("emote-visual-match")
	state.set_activePlayer("player")
	state.set_turnPlayer("player")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)

	var p = state.new_player()
	p.set_id("player")
	p.set_username("Vanguard")
	p.set_health(18)
	p.set_energy(4)
	p.set_maxEnergy(5)
	p.set_studiesLeft(1)
	p.set_deckSize(34)
	p.set_time(600000)
	var pk = p.add_knowledgePool()
	pk.set_knowledge(GS.Types.Knowledge.YELLOW)
	pk.set_count(2)
	var pk2 = p.add_knowledgePool()
	pk2.set_knowledge(GS.Types.Knowledge.BLUE)
	pk2.set_count(1)

	var o = state.new_opponent()
	o.set_id("opponent")
	o.set_username("Archivist")
	o.set_health(15)
	o.set_energy(3)
	o.set_maxEnergy(4)
	o.set_studiesLeft(0)
	o.set_deckSize(32)
	o.set_time(540000)
	var ok = o.add_knowledgePool()
	ok.set_knowledge(GS.Types.Knowledge.BLUE)
	ok.set_count(2)
	var ok2 = o.add_knowledgePool()
	ok2.set_knowledge(GS.Types.Knowledge.RED)
	ok2.set_count(1)

	p.get_play().append(_sample_card("p-unit-1", "base", "Stormtrooper", "2", GS.Types.Knowledge.RED, 3, 2, "player"))
	p.get_play().append(_sample_card("p-unit-2", "base", "Tactical Genius", "3", GS.Types.Knowledge.BLUE, 2, 4, "player"))
	p.get_hand().append(_sample_card("p-hand-1", "base", "Flame Strike", "3", GS.Types.Knowledge.RED, 0, 0, "player"))
	p.get_hand().append(_sample_card("p-hand-2", "base", "Barracks", "3", GS.Types.Knowledge.YELLOW, 0, 0, "player"))
	p.get_hand().append(_sample_card("p-hand-3", "base", "Tactical Briefing", "2", GS.Types.Knowledge.BLUE, 0, 0, "player"))

	o.get_play().append(_sample_card("o-unit-1", "base", "Hit Team", "3", GS.Types.Knowledge.RED, 3, 3, "opponent"))
	o.set_handSize(4)
	return state

func _run_capture() -> void:
	var out_dir := OS.get_environment("OMEN_EMOTES_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-emotes-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)
	var temp_cfg := "user://visual_emotes_capture_%d.cfg" % Time.get_ticks_usec()
	EmoteCatalog.set_settings_path_override(temp_cfg)
	EmoteCatalog.set_opponent_muted(false)

	O.smart_pass = false
	GS.is_spectating_ai_match = false
	GS.is_waiting = false
	GS.playerId = "player"

	var board = preload("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(VisualEmoteBoard)
	get_tree().root.add_child(board)
	board.initialize_game_state(_build_fixture_state())
	await get_tree().process_frame
	await get_tree().process_frame

	var overlay := board.find_child("EmoteOverlay", true, false) as Control
	var emote_btn := board.find_child("EmoteToggleButton", true, false) as Button
	overlay.popup_dwell_seconds = 10.0

	# Capture 1: Open 6-slot Emote Tray + active Local Player emote + active Opponent emote (Action Log closed)
	board.set_action_log_open(false, false)
	emote_btn.button_pressed = true
	board._on_emote_received("player", "emote_salute", 1000)
	board._on_emote_received("opponent", "emote_thinking", 1010)
	await get_tree().create_timer(0.35).timeout
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("emotes_board_tray_and_popups.png"))

	# Capture 2: Mute Opponent Emotes active (with Action Log open to confirm zero overlap) + local GG popup active
	emote_btn.button_pressed = false
	board.set_action_log_open(true, false)
	overlay.set_opponent_muted(true, true)
	board._on_emote_received("opponent", "emote_shock", 2000) # suppressed
	board._on_emote_received("player", "emote_gg", 2010)
	await get_tree().create_timer(0.35).timeout
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("emotes_board_opponent_muted.png"))

	board.queue_free()
	EmoteCatalog.set_settings_path_override("")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(temp_cfg))
	await get_tree().process_frame
	print("OMEN_EMOTES_VISUAL_CAPTURE_OK: ", out_dir)
	get_tree().quit(0)
