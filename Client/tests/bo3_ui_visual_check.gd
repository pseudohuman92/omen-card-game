extends Node
## Graphical visual-capture check for OMEN-BO3-001 (run under xvfb-run -a @ 1920x1080).

const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

class VisualDraftBuilder:
	extends "res://src/DeckBuilder/DeckBuilder.gd"
	func _ready():
		_setup_mobile_layout()
		deck_list = find_child("Decklist", true, false) as VBoxContainer
		submit_button = find_child("SubmitDeck", true, false) as Button
		deck_count_label = find_child("DeckCount", true, false) as Label
		error_label = find_child("DraftError", true, false) as Label
		page_status_label = find_child("PageStatus", true, false) as Label
		set_filter_button = find_child("SetFilter", true, false) as OptionButton
		_setup_set_filter()
		_setup_zone_tabs()
		_setup_clipboard_controls()
		_setup_draft_run_controls()
		_draft_mode = false
		_configure_mode_ui()
		update_deck_count()
		var coll := find_child("Collection", true, false)
		if is_instance_valid(coll):
			coll.populate()
	func _process(_delta):
		pass
	func _exit_tree():
		pass

class VisualBo3Board:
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

func _sample_card(set_code: String, card_name: String, cost: String, color_enum: int):
	var c = GS.Types.CardP.new()
	c.set_id(set_code + "." + card_name)
	c.set_name(card_name)
	c.set_set(set_code)
	c.new_playable().set_cost(cost)
	var kc = c.get_playable().add_knowledgeCost()
	kc.set_knowledge(color_enum)
	kc.set_count(1)
	c.add_types("Unit")
	c.set_controller("player")
	c.new_damagable().new_combat().set_health(3)
	c.get_damagable().get_combat().set_attack(3)
	return c

func _constructed_main() -> Array[String]:
	return [
		"3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
		"3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
		"3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
		"3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
		"3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine",
	]

func _constructed_sb() -> Array[String]:
	return [
		"3;base.SalvageOrdnanceShop", "3;base.AlchemicalCataclysm", "3;base.GuardianDrone",
		"3;base.Interdiction", "3;base.ForcedWithdrawal",
	]

func _run_capture() -> void:
	var out_dir := OS.get_environment("OMEN_BO3_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-bo3-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)
	Bo3StateStore.clear_all()

	# 1. MainMenu with Bo3 · Sideboard format toggle active
	Bo3StateStore.set_match_format("bo3")
	var menu = preload("res://src/MainMenu/MainMenu.tscn").instantiate()
	get_tree().root.add_child(menu)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("bo3_main_menu_toggle.png"))
	menu.queue_free()
	await get_tree().process_frame

	# 2. DeckBuilder with Main/Sideboard tabs (viewing populated Sideboard with swap buttons)
	var red := GS.Types.Knowledge.RED
	var blue := GS.Types.Knowledge.BLUE
	var yellow := GS.Types.Knowledge.YELLOW
	var cards := [
		_sample_card("base", "Stormtrooper", "2", red),
		_sample_card("base", "Flame Strike", "3", red),
		_sample_card("base", "Ammo Factory", "4", red),
		_sample_card("base", "Nuclear Blast", "6", red),
		_sample_card("base", "Cinder Militant", "1", red),
		_sample_card("base", "Flame Sweep", "4", red),
		_sample_card("base", "Tactical Briefing", "2", blue),
		_sample_card("base", "Barracks", "3", yellow),
	]
	GS.collection = cards.duplicate()
	GS.decklist = []
	for _i in range(3):
		for ci in range(5):
			GS.decklist.append(cards[ci])
	Bo3StateStore.set_editor_sideboard([cards[2], cards[2], cards[3], cards[3], cards[5], cards[5], cards[5], cards[7], cards[7]])
	GS.deck_name = "Ash Vanguard Bo3"
	var builder = preload("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	builder.set_script(VisualDraftBuilder)
	get_tree().root.add_child(builder)
	await get_tree().process_frame
	builder.set_active_zone("sideboard")
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("bo3_deckbuilder_sideboard.png"))
	builder.queue_free()
	await get_tree().process_frame

	# 3. GameBoard with active Bo3 Series Score Pill (Bo3 · GAME 2 · 1–0)
	Bo3StateStore.store_series_dict({
		"series_id": "vis-bo3-1",
		"series_type": GS.Types.GameType.BO3_CONSTRUCTED,
		"best_of": 3,
		"current_game_number": 2,
		"player_wins": 1,
		"opponent_wins": 0,
		"phase": "PLAYING",
		"series_complete": false,
		"series_win": false,
	})
	var state := GS.Types.GameStateP.new()
	state.set_id("vis-bo3-1")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)
	state.set_turnPlayer("p1")
	state.set_activePlayer("p1")
	var p := state.new_player()
	p.set_id("p1")
	p.set_username("Vesper")
	p.set_health(30)
	p.set_energy(3)
	p.set_maxEnergy(3)
	p.set_deckSize(40)
	p.set_time(1185000)
	for ci in range(4):
		var hc = p.add_hand()
		hc.from_bytes(cards[ci].to_bytes())
		hc.set_id("hand-%d" % ci)
	var o := state.new_opponent()
	o.set_id("p2")
	o.set_username("Rival")
	o.set_health(30)
	o.set_energy(2)
	o.set_maxEnergy(2)
	o.set_deckSize(40)
	o.set_handSize(5)
	o.set_time(1170000)

	var board = preload("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(VisualBo3Board)
	get_tree().root.add_child(board)
	await get_tree().process_frame
	board.initialize_game_state(state)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("bo3_gameboard_series_pill.png"))

	# 4. Between-Game Constructed Sideboarding Overlay (Game 2, 0–1, YOU PLAY FIRST IN GAME 2)
	board._on_sideboard_updated({
		"series_id": "vis-bo3-1",
		"next_game_number": 2,
		"player_wins": 0,
		"opponent_wins": 1,
		"current_main_deck": _constructed_main(),
		"current_sideboard": _constructed_sb(),
		"registered_main_deck": _constructed_main(),
		"registered_sideboard": _constructed_sb(),
		"min_main_deck_size": 45,
		"max_main_deck_size": 0,
		"max_sideboard_size": 15,
		"max_copies_per_card": 3,
		"is_draft": false,
		"remaining_seconds": 114,
		"player_ready": false,
		"opponent_ready": true,
		"you_play_first_next": true,
		"error_message": "",
		"rejected": false,
		"received_msec": Time.get_ticks_msec(),
	})
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("bo3_sideboard_overlay_constructed.png"))

	# 5. Between-Game Draft Bo3 Sideboarding Overlay (Game 3, 1–1, 30–40 bounds)
	var draft_main := _constructed_main().slice(0, 11) # 33 cards
	var draft_sb := ["3;base.TroopCarrier", "2;base.ScorchedEarth", "2;base.IncendiaryDoctrine"] # 7 cards
	board._on_sideboard_updated({
		"series_id": "vis-bo3-draft",
		"next_game_number": 3,
		"player_wins": 1,
		"opponent_wins": 1,
		"current_main_deck": draft_main,
		"current_sideboard": draft_sb,
		"registered_main_deck": draft_main,
		"registered_sideboard": draft_sb,
		"min_main_deck_size": 30,
		"max_main_deck_size": 40,
		"max_sideboard_size": 10,
		"max_copies_per_card": 0,
		"is_draft": true,
		"remaining_seconds": 18,
		"player_ready": false,
		"opponent_ready": false,
		"you_play_first_next": false,
		"error_message": "",
		"rejected": false,
		"received_msec": Time.get_ticks_msec(),
	})
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("bo3_sideboard_overlay_draft.png"))

	board.queue_free()
	Bo3StateStore.clear_all()
	await get_tree().process_frame
	print("BO3_VISUAL_CAPTURE_OK")
	get_tree().quit(0)
