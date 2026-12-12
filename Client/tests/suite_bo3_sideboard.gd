extends RefCounted
## Client headless regression suite for OMEN-BO3-001:
## DeckSideboardFile, DeckClipboard # Sideboard, DeckBuilder Main/Sideboard tabs & BO3-1A,
## MainMenu Bo1/Bo3 toggle, RankedProfileSocket/RankedGameSocket Bo3 wire round-trip,
## GameBoard Bo3 series score pill, SideboardOverlay (Constructed & Draft), and auto-revert.

const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const DeckClipboard = preload("res://src/DeckBuilder/DeckClipboard.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const RankedGameSocket = preload("res://src/GameBoard/RankedGameSocket.gd")
const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const BoardResultText = preload("res://src/GameBoard/BoardResultText.gd")

class CaptureProfileSocket:
	extends "res://src/MainMenu/RankedProfileSocket.gd"
	var sent: Array = []
	func send_message(data):
		sent.append(data.to_bytes())
		return OK

class CaptureBo3GameSocket:
	extends "res://src/GameBoard/RankedGameSocket.gd"
	var sent: Array = []
	func send_message(data):
		sent.append(data.to_bytes())
		return OK

static func _make_card(ctx, set_code: String, card_name: String, cost: String = "2"):
	var c = ctx.sample_card(GS.Types, cost)
	c.set_set(set_code)
	c.set_name(card_name)
	return c

static func run(ctx):
	Bo3StateStore.clear_all()
	var prev_decklist = GS.decklist.duplicate()
	var prev_collection = GS.collection.duplicate()
	var prev_deck_name = GS.deck_name
	var prev_game_type = GS.gameType
	var prev_game_state = GS.gameState
	var prev_game_decklist = GS.game_decklist.duplicate()

	var c_storm = _make_card(ctx, "base", "Cinder Militant", "2")
	var c_flame = _make_card(ctx, "base", "Incendiary Strike", "3")
	var c_ammo = _make_card(ctx, "base", "Salvage Ordnance Shop", "4")
	var c_sweep = _make_card(ctx, "base", "Scorched Earth", "4")
	var c_prefire = _make_card(ctx, "base", "Incendiary Doctrine", "1")
	var c_barracks = _make_card(ctx, "base", "Strike Cell Safehouse", "3")
	var c_hit = _make_card(ctx, "base", "Breach Cell", "3")
	var c_truck = _make_card(ctx, "base", "Troop Carrier", "4")
	var sample_coll = [c_storm, c_flame, c_ammo, c_sweep, c_prefire, c_barracks, c_hit, c_truck]

	# 1. DeckSideboardFile backward compatibility & BO3-1A validation
	var bo1_path := "user://bo3_reg_bo1.deck"
	var bo3_path := "user://bo3_reg_bo3.deck"
	var bad_path := "user://bo3_reg_bad.deck"
	var w_bo1 := DeckSideboardFile.write_deck_file(bo1_path, "Legacy Bo1", [c_storm, c_storm], [])
	ctx.expect(w_bo1.ok, "DeckSideboardFile writes Bo1 deck cleanly")
	var bo1_raw := FileAccess.get_file_as_string(bo1_path)
	ctx.expect(not bo1_raw.contains("# Sideboard"), "Empty sideboard omits # Sideboard header for Bo1 compatibility")
	var r_bo1 := DeckSideboardFile.read_deck_file(bo1_path)
	ctx.expect(not r_bo1.has("error") and r_bo1.lines == ["2;base.CinderMilitant"] and r_bo1.sideboard_lines.is_empty(),
		"DeckSideboardFile reads legacy Bo1 .deck with empty sideboard")

	var w_bo3 := DeckSideboardFile.write_deck_file(bo3_path, "Ash Bo3", [c_storm, c_storm, c_flame], [c_storm, c_ammo, c_ammo])
	ctx.expect(w_bo3.ok, "DeckSideboardFile writes Bo3 deck with sideboard")
	var r_bo3 := DeckSideboardFile.read_deck_file(bo3_path)
	ctx.expect(not r_bo3.has("error") and r_bo3.lines.size() == 2 and r_bo3.sideboard_lines.size() == 2,
		"DeckSideboardFile round-trips Main Deck and Sideboard entries accurately")

	# Reject >3 combined copies across Main + Sideboard (BO3-1A)
	ctx.write_deck(bad_path, "TooManyCopies\n2;base.CinderMilitant\n# Sideboard\n2;base.CinderMilitant\n")
	var r_bad_copies := DeckSideboardFile.read_deck_file(bad_path)
	ctx.expect(r_bad_copies.has("error"), "DeckSideboardFile rejects >3 combined copies across Main + Sideboard (BO3-1A)")

	# Reject >15 sideboard cards
	ctx.write_deck(bad_path, "HugeSB\n3;base.CinderMilitant\n# Sideboard\n3;base.SalvageOrdnanceShop\n3;base.ScorchedEarth\n3;base.IncendiaryDoctrine\n3;base.StrikeCellSafehouse\n3;base.BreachCell\n1;base.TroopCarrier\n")
	var r_bad_sb := DeckSideboardFile.read_deck_file(bad_path)
	ctx.expect(r_bad_sb.has("error"), "DeckSideboardFile rejects sideboards exceeding 15 cards")

	# 2. DeckClipboard # Sideboard export/import & BO3-1A enforcement
	var clip_exp := DeckClipboard.format_deck_export("Clip Bo3", [c_storm, c_storm], [c_storm, c_ammo])
	ctx.expect(clip_exp.contains("# Sideboard") and clip_exp.contains("1;base.SalvageOrdnanceShop"),
		"DeckClipboard exports # Sideboard section when sideboard is non-empty")
	var clip_imp := DeckClipboard.parse_deck_text(clip_exp, sample_coll)
	ctx.expect(clip_imp.ok and clip_imp.cards.size() == 2 and clip_imp.sideboard_cards.size() == 2,
		"DeckClipboard round-trips Main + Sideboard cleanly")
	var clip_bad := DeckClipboard.parse_deck_text("# Over\n3;base.CinderMilitant\n# Sideboard\n1;base.CinderMilitant\n", sample_coll)
	ctx.expect(not clip_bad.ok and not clip_bad.errors.is_empty(),
		"DeckClipboard rejects >3 combined copies across Main + Sideboard (BO3-1A)")

	# 3. DeckBuilder Constructed Main/Sideboard Tabs, Swap Controls, BO3-1A & 15-card Cap
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	GS.collection = sample_coll.duplicate()
	GS.decklist = []
	Bo3StateStore.clear_editor_sideboard()
	GS.deck_name = "Bo3 Builder Test"
	var builder = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	builder.set_script(ctx.TestDraft)
	ctx.root.add_child(builder)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(builder.main_tab_button) and builder.main_tab_button.visible and builder.main_tab_button.custom_minimum_size.y >= 44.0,
		"DeckBuilder exposes Main tab meeting 44px touch target")
	ctx.expect(is_instance_valid(builder.sideboard_tab_button) and builder.sideboard_tab_button.visible and builder.sideboard_tab_button.custom_minimum_size.y >= 44.0,
		"DeckBuilder exposes Sideboard tab meeting 44px touch target")

	# Add 2 copies of Stormtrooper to Main, then switch to Sideboard and add 1 copy (3 combined OK), 4th copy blocked!
	ctx.expect(builder.add_card_from_collection(c_storm) and builder.add_card_from_collection(c_storm),
		"DeckBuilder adds 2 copies of Stormtrooper to Main Deck")
	builder.set_active_zone("sideboard")
	ctx.expect(builder.add_card_from_collection(c_storm),
		"DeckBuilder allows 3rd combined copy of Stormtrooper in Sideboard (BO3-1A)")
	ctx.expect(not builder.add_card_from_collection(c_storm),
		"DeckBuilder blocks 4th combined copy across Main + Sideboard (BO3-1A)")
	ctx.expect(GS.decklist.size() == 2 and Bo3StateStore.get_editor_sideboard().size() == 1,
		"Main Deck and Sideboard maintain independent counts while sharing copy cap")

	# Move 1 copy from Main -> Sideboard and back
	ctx.expect(builder.move_card_between_zones(c_storm, "main"),
		"DeckBuilder moves 1 copy from Main Deck to Sideboard")
	ctx.expect(GS.decklist.size() == 1 and Bo3StateStore.get_editor_sideboard().size() == 2,
		"Move Main -> Sideboard updates counts accurately")
	ctx.expect(builder.move_card_between_zones(c_storm, "sideboard"),
		"DeckBuilder moves 1 copy from Sideboard back to Main Deck")
	ctx.expect(GS.decklist.size() == 2 and Bo3StateStore.get_editor_sideboard().size() == 1,
		"Move Sideboard -> Main restores counts accurately")

	# Fill Sideboard to 15 cards and verify 16th is blocked
	var sb_filler := [c_flame, c_ammo, c_sweep, c_prefire, c_barracks, c_hit, c_truck]
	for card_item in sb_filler:
		for _n in range(3):
			if Bo3StateStore.get_editor_sideboard().size() < 15:
				builder.add_card_from_collection(card_item)
	ctx.expect(Bo3StateStore.get_editor_sideboard().size() == 15,
		"Sideboard fills cleanly to 15 cards")
	ctx.expect(not builder.add_card_from_collection(c_truck),
		"Sideboard rejects 16th card")
	builder.queue_free()
	await ctx.get_tree().process_frame

	# 4. MainMenu Bo1/Bo3 format toggle & layout wrap
	Bo3StateStore.set_match_format("bo1")
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(menu.bo1_format_button) and is_instance_valid(menu.bo3_format_button),
		"MainMenu mounts Bo1 / Bo3 match format toggle")
	ctx.expect(menu.play_multi_button.text == "JOIN QUEUE" and menu.play_ai_button.text == "SOLITAIRE",
		"MainMenu defaults to Bo1 queue labels")
	menu.set_match_format("bo3")
	ctx.expect(Bo3StateStore.is_bo3_selected() and menu.play_multi_button.text == "JOIN QUEUE (Bo3)" and menu.play_ai_button.text == "SOLITAIRE (Bo3)",
		"Switching MainMenu toggle to Bo3 updates Constructed Queue and Solitaire labels")
	menu.set_match_format("bo1")
	menu.queue_free()
	await ctx.get_tree().process_frame

	# 5. RankedProfileSocket Bo3 JoinQueue serialization & NewGame.series decoding
	var cap_profile := CaptureProfileSocket.new()
	GS.game_decklist = ["3;base.CinderMilitant", "3;base.IncendiaryStrike"]
	Bo3StateStore.set_game_sideboard(["2;base.SalvageOrdnanceShop"])
	cap_profile.joinQueue(GS.Types.GameType.BO3_CONSTRUCTED)
	ctx.expect(cap_profile.sent.size() == 1, "RankedProfileSocket sends BO3_CONSTRUCTED JoinQueue")
	var decoded_jq := GS.ClientMessages.ClientMessage.new()
	ctx.expect(decoded_jq.from_bytes(cap_profile.sent[0]) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and decoded_jq.has_joinQueue()
		and decoded_jq.get_joinQueue().get_gameType() == GS.Types.GameType.BO3_CONSTRUCTED
		and decoded_jq.get_joinQueue().get_sideboard() == ["2;base.SalvageOrdnanceShop"],
		"Bo3 JoinQueue protobuf encodes gameType and sideboard entries")

	var ng_msg := GS.ServerMessages.ServerMessage.new()
	var ng := ng_msg.new_newGame()
	ng.set_gameType(GS.Types.GameType.BO3_CONSTRUCTED)
	var ng_game := ng.new_game()
	ctx.populate_state(ng_game)
	var ng_ser := ng.new_series()
	ng_ser.set_seriesId("bo3-test-series")
	ng_ser.set_seriesType(GS.Types.GameType.BO3_CONSTRUCTED)
	ng_ser.set_bestOf(3)
	ng_ser.set_currentGameNumber(1)
	ng_ser.set_playerWins(0)
	ng_ser.set_opponentWins(0)
	ng_ser.set_phase(GS.Types.SeriesPhase.SERIES_PHASE_PLAYING)
	cap_profile.decode_proto_message(ng_msg.to_bytes())
	ctx.expect(Bo3StateStore.has_active_series() and Bo3StateStore.format_series_pill(Bo3StateStore.get_series_state()) == "Bo3  ·  GAME 1  ·  0–0",
		"RankedProfileSocket decodes NewGame.series into Bo3StateStore")
	cap_profile.free()

	# 6. RankedGameSocket Bo3 URLs, SideboardUpdate, SeriesNextGame, GameBoard Pill & SideboardOverlay
	GS.playerId = "seat-a"
	GS.gameId = "bo3-test-series"
	GS.aiId = "seat-ai"
	var cap_game := CaptureBo3GameSocket.new()
	GS.gameType = GS.Types.GameType.BO3_CONSTRUCTED
	ctx.expect(cap_game._resolve_bo3_or_default_url().ends_with("/games/seat-a/bo3-test-series"),
		"RankedGameSocket resolves PvP BO3_CONSTRUCTED endpoint URL")
	GS.gameType = GS.Types.GameType.AI_BO3_CONSTRUCTED
	ctx.expect(cap_game._resolve_bo3_or_default_url().ends_with("/ai/seat-a/bo3-test-series/seat-ai"),
		"RankedGameSocket resolves AI_BO3_CONSTRUCTED endpoint URL")
	GS.gameType = GS.Types.GameType.BO3_CONSTRUCTED

	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(board)
	await ctx.get_tree().process_frame
	GS.gameSocket = cap_game
	cap_game.sideboard_updated.connect(board._on_sideboard_updated)
	cap_game.series_next_game_started.connect(board._on_series_next_game_started)
	cap_game.series_state_updated.connect(func(_s): board._refresh_series_pill())
	board.initialize_game_state(ng_game)
	ctx.expect(is_instance_valid(board._series_pill) and board._series_pill.visible and "GAME 1" in board._series_pill_label.text,
		"GameBoard displays Bo3 series score pill during active Bo3 match")

	# Intermediate GameEnd (seriesComplete=false) keeps socket open & updates score
	var mid_end := GS.ServerGameMessages.ServerGameMessage.new()
	var mid_ge := mid_end.new_gameEnd()
	mid_ge.set_win(true)
	mid_ge.set_seriesComplete(false)
	ctx.populate_state(mid_ge.new_game())
	var mid_ser := mid_ge.new_series()
	mid_ser.set_seriesId("bo3-test-series")
	mid_ser.set_bestOf(3)
	mid_ser.set_currentGameNumber(1)
	mid_ser.set_playerWins(1)
	mid_ser.set_opponentWins(0)
	mid_ser.set_phase(GS.Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING)
	cap_game.decode_proto_message(mid_end.to_bytes())
	ctx.expect(not cap_game._game_ended,
		"Intermediate Bo3 GameEnd (seriesComplete=false) keeps match socket open")

	# SideboardUpdate opens SideboardOverlay with BO3-2 starter badge, timer, and swap controls
	var sb_msg := GS.ServerGameMessages.ServerGameMessage.new()
	var sb_st := sb_msg.new_sideboardUpdate().new_state()
	sb_st.set_seriesId("bo3-test-series")
	sb_st.set_nextGameNumber(2)
	sb_st.set_playerWins(1)
	sb_st.set_opponentWins(0)
	var main_45 := [
		"3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
		"3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
		"3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
		"3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
		"3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine",
	]
	var sb_6 := ["3;base.SalvageOrdnanceShop", "3;base.AlchemicalCataclysm"]
	for m in main_45:
		sb_st.add_currentMainDeck(m)
		sb_st.add_registeredMainDeck(m)
	for s in sb_6:
		sb_st.add_currentSideboard(s)
		sb_st.add_registeredSideboard(s)
	sb_st.set_minMainDeckSize(45)
	sb_st.set_maxMainDeckSize(0)
	sb_st.set_maxSideboardSize(15)
	sb_st.set_maxCopiesPerCard(3)
	sb_st.set_isDraft(false)
	sb_st.set_remainingSeconds(118)
	sb_st.set_youPlayFirstNext(false)
	cap_game.decode_proto_message(sb_msg.to_bytes())

	var overlay = board._sideboard_overlay
	ctx.expect(is_instance_valid(overlay) and overlay.visible,
		"SideboardUpdate opens between-game SideboardOverlay")
	ctx.expect("OPPONENT PLAYS FIRST IN GAME 2" in overlay.starter_badge_label.text,
		"SideboardOverlay renders BO3-2 starting player indicator accurately")
	ctx.expect(overlay.get_main_count() == 45 and overlay.get_sideboard_count() == 6 and overlay.is_current_selection_legal(),
		"SideboardOverlay loads 45-card Main and 6-card Sideboard as legal")

	# Asymmetric swap: bring 2 AmmoFactory in -> 47 main + 4 SB (legal!)
	ctx.expect(overlay.move_to_main("base.SalvageOrdnanceShop", 2),
		"SideboardOverlay moves cards Sideboard -> Main")
	ctx.expect(overlay.get_main_count() == 47 and overlay.get_sideboard_count() == 4 and overlay.is_current_selection_legal(),
		"Asymmetric swap (47 main + 4 SB) remains legal under BO3-3A")

	# Move 3 cards out of main -> 44 main (illegal -> Ready disabled!)
	ctx.expect(overlay.move_to_sideboard("base.CinderMilitant", 3),
		"SideboardOverlay moves cards Main -> Sideboard")
	ctx.expect(overlay.get_main_count() == 44 and not overlay.is_current_selection_legal() and overlay.ready_button.disabled,
		"SideboardOverlay disables READY / LOCK IN when Constructed Main < 45")

	# Reset to registered restores 45+6 and re-enables Ready!
	overlay.reset_to_registered()
	ctx.expect(overlay.get_main_count() == 45 and overlay.get_sideboard_count() == 6 and not overlay.ready_button.disabled,
		"Reset to Registered restores original registered Main + Sideboard")

	# Lock In emits ClientGameMessage.SubmitSideboard with ready=true
	ctx.expect(overlay.lock_in() and cap_game.sent.size() == 1,
		"SideboardOverlay Lock In sends SubmitSideboard over match socket")
	var decoded_sb := GS.ClientGameMessages.ClientGameMessage.new()
	ctx.expect(decoded_sb.from_bytes(cap_game.sent[0]) == GS.ClientGameMessages.PB_ERR.NO_ERRORS
		and decoded_sb.has_submitSideboard()
		and decoded_sb.get_submitSideboard().get_ready(),
		"SubmitSideboard protobuf encodes ready=true and decklists")

	# SeriesNextGame hides overlay and updates pill to Game 2
	var next_msg := GS.ServerGameMessages.ServerGameMessage.new()
	var sng := next_msg.new_seriesNextGame()
	var ser2 := sng.new_series()
	ser2.set_seriesId("bo3-test-series")
	ser2.set_bestOf(3)
	ser2.set_currentGameNumber(2)
	ser2.set_playerWins(1)
	ser2.set_opponentWins(0)
	ser2.set_phase(GS.Types.SeriesPhase.SERIES_PHASE_PLAYING)
	var g2_state := sng.new_game()
	ctx.populate_state(g2_state)
	g2_state.set_revision(1)
	cap_game.decode_proto_message(next_msg.to_bytes())
	ctx.expect(not overlay.visible and "GAME 2" in board._series_pill_label.text and "1–0" in board._series_pill_label.text,
		"SeriesNextGame hides SideboardOverlay and updates series pill to Game 2 (1–0)")

	# Final GameEnd (seriesComplete=true) reverts client decks, marks match victory, and renders Bo3 score
	Bo3StateStore.set_registered_decks(["3;base.CinderMilitant"], ["2;base.SalvageOrdnanceShop"])
	GS.game_decklist = ["1;base.CinderMilitant"]
	Bo3StateStore.set_game_sideboard(["3;base.SalvageOrdnanceShop"])
	var fin_msg := GS.ServerGameMessages.ServerGameMessage.new()
	var fin_ge := fin_msg.new_gameEnd()
	fin_ge.set_win(true)
	fin_ge.set_seriesComplete(true)
	var fin_game := fin_ge.new_game()
	ctx.populate_state(fin_game)
	var fin_ser := fin_ge.new_series()
	fin_ser.set_seriesId("bo3-test-series")
	fin_ser.set_bestOf(3)
	fin_ser.set_currentGameNumber(2)
	fin_ser.set_playerWins(2)
	fin_ser.set_opponentWins(0)
	fin_ser.set_phase(GS.Types.SeriesPhase.SERIES_PHASE_COMPLETED)
	fin_ser.set_seriesComplete(true)
	fin_ser.set_seriesWin(true)
	cap_game.decode_proto_message(fin_msg.to_bytes())
	ctx.expect(cap_game._game_ended, "Final Bo3 GameEnd marks match socket ended")
	ctx.expect(GS.game_decklist == ["3;base.CinderMilitant"] and Bo3StateStore.get_game_sideboard() == ["2;base.SalvageOrdnanceShop"],
		"Final Bo3 GameEnd auto-reverts client deck & sideboard to registered originals")
	var result_str := BoardResultText.format_result(fin_game, true, false)
	ctx.expect("MATCH VICTORY" in result_str and "2–0" in result_str,
		"BoardResultText formats final Bo3 series victory with 2–0 score")
	ctx.expect(board._is_ranked_pvp_match(),
		"GameBoard treats BO3_CONSTRUCTED as a Ranked PvP match for RankDeltaPanel")

	board.queue_free()
	cap_game.free()
	Bo3StateStore.clear_all()
	RankBadgePanel.clear_last_rank_update()
	GS.decklist = prev_decklist
	GS.collection = prev_collection
	GS.deck_name = prev_deck_name
	GS.gameType = prev_game_type
	GS.gameState = prev_game_state
	GS.game_decklist = prev_game_decklist
	DirAccess.remove_absolute(ProjectSettings.globalize_path(bo1_path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path(bo3_path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path(bad_path))
	await ctx.get_tree().process_frame
