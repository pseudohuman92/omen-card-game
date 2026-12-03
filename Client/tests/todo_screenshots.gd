extends Node
## Captures the two explicitly requested card UI checks on a virtual X display.

func _ready() -> void:
	call_deferred("_capture")

func _capture() -> void:
	O.smart_pass = false
	GS.playerId = "player"
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.tutorial_mode = true
	get_tree().root.add_child(board)
	var state = GS.ServerGameMessages.GameStateP.new()
	state.set_id("todo-visual-check")
	state.set_activePlayer("player")
	state.set_turnPlayer("player")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)
	var player = state.new_player()
	player.set_id("player")
	player.set_username("YOU")
	player.set_health(20)
	player.set_time(1200000)
	player.set_energy(3)
	player.set_maxEnergy(3)
	var opponent = state.new_opponent()
	opponent.set_id("opponent")
	opponent.set_username("RIVAL")
	opponent.set_health(20)
	opponent.set_time(1200000)
	var card = player.add_play()
	card.set_id("todo-sentry")
	card.set_set("base")
	card.set_name("Sentry")
	card.set_controller("player")
	card.set_Zone("Play")
	card.add_types("Unit")
	card.set_description("Vigilance. Guard the line against an incoming attack.")
	var playable = card.new_playable()
	playable.set_cost("1")
	var knowledge = playable.add_knowledgeCost()
	knowledge.set_knowledge(GS.Types.Knowledge.YELLOW)
	knowledge.set_count(1)
	var combat = card.new_damagable().new_combat()
	combat.set_attack(2)
	combat.set_health(1)
	combat.set_shield(1)
	card.add_abilityKeywords("Vigilance")
	board.initialize_game_state(state)
	await get_tree().process_frame
	await get_tree().process_frame
	await get_tree().create_timer(0.2).timeout
	DirAccess.make_dir_recursive_absolute(ProjectSettings.globalize_path("res://artifacts"))
	var image = get_viewport().get_texture().get_image()
	image.save_png(ProjectSettings.globalize_path("res://artifacts/todo-stat-icons.png"))
	GS.show_card_preview(card, false, true)
	await get_tree().create_timer(0.45).timeout
	get_viewport().get_texture().get_image().save_png(
		ProjectSettings.globalize_path("res://artifacts/todo-square-preview.png"))
	print("Saved TODO card screenshots")
	get_tree().quit(0)
