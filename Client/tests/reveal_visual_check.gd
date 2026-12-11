extends Node
## Captures visual evidence of revealed vs. unrevealed opponent-hand cards on a virtual X display.

func _ready() -> void:
	call_deferred("_capture")

func _make_card(target_list_adder: Callable, id: String, card_name: String, controller: String,
		zone_name: String, card_type: String, cost: String, knowledge_color: int, knowledge_count: int,
		description: String, attack: int = -1, health: int = -1, shield: int = 0):
	var card = target_list_adder.call()
	card.set_id(id)
	card.set_set("base")
	card.set_name(card_name)
	card.set_controller(controller)
	card.set_Zone(zone_name)
	card.add_types(card_type)
	card.set_description(description)
	var playable = card.new_playable()
	playable.set_cost(cost)
	if knowledge_count > 0:
		var k = playable.add_knowledgeCost()
		k.set_knowledge(knowledge_color)
		k.set_count(knowledge_count)
	if attack >= 0 and health >= 0:
		var combat = card.new_damagable().new_combat()
		combat.set_attack(attack)
		combat.set_health(health)
		combat.set_shield(shield)
	return card

func _capture() -> void:
	O.smart_pass = false
	GS.playerId = "player"
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.tutorial_mode = true
	get_tree().root.add_child(board)

	var state = GS.ServerGameMessages.GameStateP.new()
	state.set_id("reveal-visual-check")
	state.set_activePlayer("player")
	state.set_turnPlayer("player")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)

	var player = state.new_player()
	player.set_id("player")
	player.set_username("YOU")
	player.set_health(30)
	player.set_time(1200000)
	player.set_energy(4)
	player.set_maxEnergy(4)
	player.set_deckSize(38)
	_make_card(player.add_hand, "p-hand-1", "Shield Bearer", "player", "Hand", "Unit", "2",
		GS.Types.Knowledge.YELLOW, 1, "Defender.", 2, 3, 1)
	_make_card(player.add_hand, "p-hand-2", "Neural Shutdown", "player", "Hand", "Action", "2",
		GS.Types.Knowledge.BLUE, 1, "Deplete target enemy unit.", -1, -1, 0)
	player.set_handSize(2)

	var opponent = state.new_opponent()
	opponent.set_id("opponent")
	opponent.set_username("RIVAL")
	opponent.set_health(30)
	opponent.set_time(1200000)
	opponent.set_energy(3)
	opponent.set_maxEnergy(3)
	opponent.set_deckSize(37)
	# 4 cards in opponent hand: 2 revealed (face-up upright) + 2 unrevealed (card backs).
	opponent.set_handSize(4)
	var rev1 = _make_card(opponent.add_hand, "opp-rev-1", "Strategic Reinforcements", "opponent", "Hand", "Action", "4",
		GS.Types.Knowledge.YELLOW, 2, "Mobilize 2. Search your deck for a unit card with cost {3} or less, reveal it, and put it into your hand.", -1, -1, 0)
	_make_card(opponent.add_hand, "opp-rev-2", "Phase Disruptor", "opponent", "Hand", "Unit", "3",
		GS.Types.Knowledge.BLUE, 2, "When this unit enters play, deplete target enemy unit.", 2, 3, 0)

	board.initialize_game_state(state)
	await get_tree().process_frame
	await get_tree().process_frame
	await get_tree().create_timer(0.25).timeout

	DirAccess.make_dir_recursive_absolute(ProjectSettings.globalize_path("res://artifacts"))
	get_viewport().get_texture().get_image().save_png(
		ProjectSettings.globalize_path("res://artifacts/reveal-opponent-hand.png"))

	GS.show_card_preview(rev1, false, false)
	await get_tree().create_timer(0.35).timeout
	get_viewport().get_texture().get_image().save_png(
		ProjectSettings.globalize_path("res://artifacts/reveal-opponent-hand-preview.png"))

	print("Saved reveal visual check screenshots")
	get_tree().quit(0)
