extends Node

const OUTPUT_DIR := "/tmp/omen-visual-fixes"

func _make_card(id: String, card_name: String, set_name: String, cost: String, knowledge: int, atk: int, hp: int, zone: String, depleted := false, studied := false):
	var card = GS.Types.CardP.new()
	card.set_id(id)
	card.set_set(set_name)
	card.set_name(card_name)
	card.set_Zone(zone)
	card.set_depleted(depleted)
	card.add_types("Unit")
	var playable = card.new_playable()
	playable.set_cost(cost)
	if knowledge != GS.Types.Knowledge.NONE:
		var kc = playable.add_knowledgeCost()
		kc.set_knowledge(knowledge)
		kc.set_count(1)
	var combat = card.new_damagable().new_combat()
	combat.set_attack(atk)
	combat.set_health(hp)
	combat.set_shield(0)
	if zone == "Hand":
		var st = card.new_studiable()
		st.set_canStudy(not studied)
		st.set_studied(studied)
	return card

func _capture(filename: String) -> void:
	await get_tree().process_frame
	await get_tree().process_frame
	await RenderingServer.frame_post_draw
	DirAccess.make_dir_recursive_absolute(OUTPUT_DIR)
	var img := get_viewport().get_texture().get_image()
	if img != null:
		img.save_png(OUTPUT_DIR.path_join(filename))
		print("SAVED ", OUTPUT_DIR.path_join(filename))

func _ready() -> void:
	get_window().size = Vector2i(1920, 1080)
	O.smart_pass = false

	# 1. GameBoard visual capture
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.tutorial_mode = true
	add_child(board)
	await get_tree().process_frame
	var state = GS.Types.GameStateP.new()
	state.set_id("vf-game")
	state.set_phase(GS.Types.Phase.ATTACK)
	state.set_activePlayer("p1")
	state.set_turnPlayer("p1")
	var p1 = state.new_player()
	p1.set_id("p1")
	p1.set_username("Alice")
	p1.set_health(24)
	p1.set_energy(4)
	p1.set_maxEnergy(5)
	p1.set_studiesLeft(1)
	p1.set_debt(3)
	p1.set_deckSize(32)
	var p2 = state.new_opponent()
	p2.set_id("p2")
	p2.set_username("Bob")
	p2.set_health(19)
	p2.set_energy(3)
	p2.set_maxEnergy(4)
	p2.set_studiesLeft(0)
	p2.set_debt(2)
	p2.set_deckSize(29)
	p2.set_handSize(3)
	# Player hand: studied card + faction cards
	p1.add_hand().from_bytes(_make_card("h1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, "Hand", false, true).to_bytes())
	p1.add_hand().from_bytes(_make_card("h2", "Oracle of Singularity", "base", "8", GS.Types.Knowledge.BLUE, 5, 7, "Hand", false, false).to_bytes())
	p1.add_hand().from_bytes(_make_card("h3", "Vampireling", "base", "2", GS.Types.Knowledge.PURPLE, 2, 1, "Hand", false, false).to_bytes())
	# Player play: two adjacent depleted SquareCards + token cards (Bat, Insect, Zombie)
	p1.add_play().from_bytes(_make_card("u1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, "Play", true).to_bytes())
	p1.add_play().from_bytes(_make_card("u2", "Oracle of Singularity", "base", "8", GS.Types.Knowledge.BLUE, 5, 7, "Play", true).to_bytes())
	p1.add_play().from_bytes(_make_card("t1", "Bat", "token", "1", GS.Types.Knowledge.PURPLE, 1, 1, "Play", false).to_bytes())
	p1.add_play().from_bytes(_make_card("t2", "Insect", "token", "1", GS.Types.Knowledge.GREEN, 1, 1, "Play", false).to_bytes())
	p1.add_play().from_bytes(_make_card("t3", "Zombie", "token", "2", GS.Types.Knowledge.PURPLE, 2, 2, "Play", false).to_bytes())
	# Opponent play
	p2.add_play().from_bytes(_make_card("ou1", "Vampireling", "base", "2", GS.Types.Knowledge.PURPLE, 2, 1, "Play", true).to_bytes())
	board.initialize_game_state(state)
	SS.selection_message = "Select attackers for combat."
	await _capture("board_visual_fixes.png")

	# 2. ForecastModal visual capture over GameBoard
	var fc_modal := preload("res://src/GameBoard/ForecastModal.gd").new()
	add_child(fc_modal)
	fc_modal.setup([
		_make_card("fc1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, "Deck"),
		_make_card("fc2", "Oracle of Singularity", "base", "8", GS.Types.Knowledge.BLUE, 5, 7, "Deck"),
		_make_card("fc3", "Vampireling", "base", "2", GS.Types.Knowledge.PURPLE, 2, 1, "Deck"),
	], "vf-forecast")
	fc_modal.move_to_bottom("fc3")
	await _capture("forecast_modal.png")
	fc_modal.queue_free()
	board.queue_free()
	SS.selection_message = ""
	await get_tree().process_frame

	# 3. DeckBuilder visual capture (top FilterBar dimmed, 4x2 larger cards, faction borders)
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	var sample_cards := [
		_make_card("c1", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, "None"),
		_make_card("c2", "Oracle of Singularity", "base", "8", GS.Types.Knowledge.BLUE, 5, 7, "None"),
		_make_card("c3", "Vampireling", "base", "2", GS.Types.Knowledge.PURPLE, 2, 1, "None"),
		_make_card("c4", "Bat", "token", "1", GS.Types.Knowledge.PURPLE, 1, 1, "None"),
		_make_card("c5", "Insect", "token", "1", GS.Types.Knowledge.GREEN, 1, 1, "None"),
		_make_card("c6", "Zombie", "token", "2", GS.Types.Knowledge.PURPLE, 2, 2, "None"),
		_make_card("c7", "Cinder Militant", "base", "2", GS.Types.Knowledge.RED, 2, 2, "None"),
		_make_card("c8", "Oracle of Singularity", "base", "8", GS.Types.Knowledge.BLUE, 5, 7, "None"),
	]
	GS.collection = sample_cards
	GS.decklist = [sample_cards[0], sample_cards[1]]
	GS.decklist_changed = true
	var db = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	add_child(db)
	await get_tree().process_frame
	var coll = db.find_child("Collection", true, false)
	if is_instance_valid(coll):
		coll.populate()
	var red_btn = db.find_child("R", true, false) as TextureButton
	if is_instance_valid(red_btn):
		red_btn.button_pressed = true
		red_btn.modulate = Color(0.42, 0.44, 0.46, 0.60)
	await _capture("deckbuilder_visual_fixes.png")
	db.queue_free()
	get_tree().quit(0)
