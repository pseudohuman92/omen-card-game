extends Node
## Graphical visual-capture check for OMEN-SOCIAL-001 (run under xvfb-run -a @ 1920x1080).

const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")

class VisualSpectatorBoard:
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

func _build_spectator_state():
	var state = GS.ServerMessages.GameStateP.new()
	state.set_id("social-visual-match")
	state.set_activePlayer("seat-1")
	state.set_turnPlayer("seat-1")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)

	var p = state.new_player()
	p.set_id("seat-1")
	p.set_username("Vanguard")
	p.set_health(19)
	p.set_energy(4)
	p.set_maxEnergy(5)
	p.set_studiesLeft(1)
	p.set_deckSize(35)
	p.set_handSize(4)
	p.set_time(600000)
	var pk = p.add_knowledgePool()
	pk.set_knowledge(GS.Types.Knowledge.YELLOW)
	pk.set_count(2)
	var pk2 = p.add_knowledgePool()
	pk2.set_knowledge(GS.Types.Knowledge.BLUE)
	pk2.set_count(1)

	var o = state.new_opponent()
	o.set_id("seat-2")
	o.set_username("Archivist")
	o.set_health(16)
	o.set_energy(3)
	o.set_maxEnergy(4)
	o.set_studiesLeft(0)
	o.set_deckSize(34)
	o.set_handSize(4)
	o.set_time(555000)
	var ok = o.add_knowledgePool()
	ok.set_knowledge(GS.Types.Knowledge.RED)
	ok.set_count(2)
	var ok2 = o.add_knowledgePool()
	ok2.set_knowledge(GS.Types.Knowledge.BLUE)
	ok2.set_count(1)

	p.get_play().append(_sample_card("p-unit-1", "base", "Stormtrooper", "2", GS.Types.Knowledge.RED, 3, 2, "seat-1"))
	p.get_play().append(_sample_card("p-unit-2", "base", "Tactical Genius", "3", GS.Types.Knowledge.BLUE, 2, 4, "seat-1"))
	# 1 publicly revealed card in Seat 1 hand + 3 face-down card backs
	p.get_hand().append(_sample_card("p-rev-1", "base", "Flame Strike", "3", GS.Types.Knowledge.RED, 0, 0, "seat-1"))
	o.get_play().append(_sample_card("o-unit-1", "base", "Hit Team", "3", GS.Types.Knowledge.RED, 3, 3, "seat-2"))
	return state

func _run_capture() -> void:
	var out_dir := OS.get_environment("OMEN_SOCIAL_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-social-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)

	O.smart_pass = false
	SocialStateStore.clear_all()
	ArtDownload._report_finished(10, 10, 0, [], "")

	# Capture 1: MainMenu with PRIVATE / SPECTATE button
	var menu = preload("res://src/MainMenu/MainMenu.tscn").instantiate()
	get_tree().root.add_child(menu)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("social_main_menu.png"))

	# Capture 2: PrivateLobbyPanel Create Room tab
	menu.open_private_lobby_panel("create")
	menu.private_lobby_panel.set_create_bo3(true)
	await get_tree().create_timer(0.25).timeout
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("social_create_modal.png"))

	# Capture 3: Waiting Room with large copyable 6-char code
	menu.private_lobby_panel.apply_lobby_state_dict({
		"room_code": "K7M4PX",
		"format": "constructed",
		"best_of_three": true,
		"allow_spectators": true,
		"status": "waiting",
		"is_host": true,
	})
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("social_waiting_room.png"))

	# Capture 4: Spectate Live tab with privacy notice + error banner
	menu.private_lobby_panel.apply_lobby_state_dict({"room_code": "K7M4PX", "status": "cancelled"})
	menu.private_lobby_panel.select_tab("spectate")
	menu.private_lobby_panel.show_status_banner("Spectating is disabled for this match.", true)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("social_spectate_tab.png"))

	menu.queue_free()
	await get_tree().process_frame

	# Capture 5: Live GameBoard in Read-Only Spectator Mode (with Action Log open & dual hidden hands)
	SocialStateStore.set_spectator_session(true, "social-visual-match", "K7M4PX", 3)
	GS.gameId = "social-visual-match"
	GS.playerId = "seat-1"
	GS.is_waiting = true
	var board = preload("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(VisualSpectatorBoard)
	get_tree().root.add_child(board)
	board.initialize_game_state(_build_spectator_state())
	board.set_action_log_open(true, false)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("social_spectator_board.png"))

	board.queue_free()
	SocialStateStore.clear_all()
	await get_tree().process_frame
	print("OMEN_SOCIAL_VISUAL_CAPTURE_OK: ", out_dir)
	get_tree().quit(0)
