extends Node

const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const RankedGameSocket = preload("res://src/GameBoard/RankedGameSocket.gd")

func _ready() -> void:
	call_deferred("_run_capture")

func _run_capture() -> void:
	var out_dir := OS.get_environment("OMEN_RANK_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-rank-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)

	# 1. MainMenu with Constructed & Draft rank badges
	var menu = preload("res://src/MainMenu/MainMenu.tscn").instantiate()
	get_tree().root.add_child(menu)
	await get_tree().process_frame
	var login_msg = GS.ServerMessages.ServerMessage.new()
	var lr = login_msg.new_loginResponse()
	lr.set_sessionId("visual-check-session")
	lr.set_displayName("Vesper")
	var c = lr.new_constructedRank()
	c.set_rating(2340)
	c.set_rd(75)
	c.set_tier("Arbiter")
	c.set_division("II")
	c.set_wins(18)
	c.set_losses(6)
	c.set_provisional(false)
	var d = lr.new_draftRank()
	d.set_rating(1520)
	d.set_rd(225)
	d.set_tier("Operative")
	d.set_division("I")
	d.set_wins(4)
	d.set_losses(1)
	d.set_provisional(true)
	var psock = RankedProfileSocket.new()
	psock.decode_proto_message(login_msg.to_bytes())
	psock.free()
	menu.refresh_rank_badges()
	await get_tree().process_frame
	await get_tree().process_frame
	var img1 = get_viewport().get_texture().get_image()
	img1.save_png(out_dir.path_join("main_menu_rank_badge.png"))
	menu.queue_free()
	await get_tree().process_frame

	# 2. GameBoard PvP GameEnd overlay with RankDeltaPanel (promotion)
	var board = preload("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.tutorial_mode = true
	get_tree().root.add_child(board)
	await get_tree().process_frame
	board.tutorial_mode = false
	var state = GS.Types.GameStateP.new()
	state.set_id("visual-pvp-match")
	state.new_player().set_username("Vesper")
	state.new_opponent().set_username("Rival")
	GS.gameState = state
	GS.gameType = GS.Types.GameType.BO1_CONSTRUCTED
	GS.is_spectating_ai_match = false
	var end_msg = GS.ServerGameMessages.ServerGameMessage.new()
	var ge = end_msg.new_gameEnd()
	ge.set_win(true)
	ge.set_reason(GS.ServerGameMessages.GameEndReason.GAME_END_HEALTH)
	var gs_end = ge.new_game()
	gs_end.set_id("visual-pvp-match")
	gs_end.new_player().set_username("Vesper")
	gs_end.new_opponent().set_username("Rival")
	var ru = ge.new_rankUpdate()
	ru.set_ladder(GS.Types.RankLadder.RANK_LADDER_CONSTRUCTED)
	ru.set_oldRating(1284)
	ru.set_newRating(1308)
	ru.set_delta(24)
	ru.set_oldTier("Initiate")
	ru.set_oldDivision("I")
	ru.set_newTier("Operative")
	ru.set_newDivision("III")
	ru.set_promoted(true)
	ru.set_demoted(false)
	ru.set_provisional(true)
	var gsock = RankedGameSocket.new()
	gsock.decode_proto_message(end_msg.to_bytes())
	gsock.free()
	board._find_board_node("LoadingPanel").hide()
	board.show_game_result(true)
	await get_tree().process_frame
	await get_tree().process_frame
	var img2 = get_viewport().get_texture().get_image()
	img2.save_png(out_dir.path_join("game_end_pvp_rank_delta.png"))
	board.queue_free()
	await get_tree().process_frame
	print("RANK_VISUAL_CAPTURE_OK")
	get_tree().quit(0)
