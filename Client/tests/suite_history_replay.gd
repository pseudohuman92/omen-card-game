extends RefCounted
## Consolidated Client Headless Regression Suite for OMEN-HISTORY-001:
## Cloud Decks, Player Profile Stats, Match History, and Interactive Replay Viewer.

const CloudDeckStore = preload("res://src/DeckSelect/CloudDeckStore.gd")
const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")
const ProfileStateStore = preload("res://src/Profile/ProfileStateStore.gd")
const ProfileHistoryScene = preload("res://src/Profile/ProfileHistoryScreen.tscn")
const ReplayViewerScene = preload("res://src/Replay/ReplayViewer.tscn")

static func run(ctx) -> void:
	await _test_cloud_deck_store_and_catalog(ctx)
	await _test_profile_state_store_and_screen(ctx)
	await _test_replay_viewer_controls_and_fog_of_war(ctx)
	await _test_main_menu_profile_button(ctx)

static func _test_cloud_deck_store_and_catalog(ctx) -> void:
	CloudDeckStore.clear_state(true)
	DeckCatalog.clear_cloud_deck_provider()

	var deck_id := "11111111-2222-3333-4444-555555555555"
	var resp = GS.ServerMessages.SaveDeckResponse.new()
	resp.set_success(true)
	var dp = resp.new_deck()
	dp.set_deck_id(deck_id)
	dp.set_name("Cloud Parallax Bo3")
	for i in range(15):
		dp.add_main_deck("3;base.B01")
	dp.add_sideboard("3;base.B02")
	dp.add_sideboard("2;base.B03")
	dp.set_created_at_epoch_ms(1000)
	dp.set_updated_at_epoch_ms(2000)

	var applied: Dictionary = CloudDeckStore.apply_save_response(resp)
	ctx.expect(bool(applied.get("success", false)), "CloudDeckStore should accept SaveDeckResponse")
	ctx.expect(CloudDeckStore.get_active_cloud_deck_id() == deck_id, "Active cloud deck ID should update on save")

	var cloud_list: Array = DeckCatalog.list_cloud_decks()
	ctx.expect(cloud_list.size() == 1, "DeckCatalog should expose synced cloud deck without custom provider")
	ctx.expect(str(cloud_list[0].get("name", "")) == "Cloud Parallax Bo3", "Cloud deck name should match")
	ctx.expect(int(cloud_list[0].get("sideboard_count", 0)) == 5, "Cloud deck sideboard count should match (5)")
	ctx.expect(str(cloud_list[0].get("source", "")) == "cloud", "Cloud deck source should be 'cloud'")

	# Delete cloud deck
	var del_resp = GS.ServerMessages.DeleteDeckResponse.new()
	del_resp.set_success(true)
	del_resp.set_deck_id(deck_id)
	var del_applied: Dictionary = CloudDeckStore.apply_delete_response(del_resp)
	ctx.expect(bool(del_applied.get("success", false)), "CloudDeckStore should process DeleteDeckResponse")
	ctx.expect(DeckCatalog.list_cloud_decks().is_empty(), "Deleted cloud deck should be removed from DeckCatalog")
	CloudDeckStore.clear_state(true)

static func _test_profile_state_store_and_screen(ctx) -> void:
	ProfileStateStore.clear_state()

	var screen = ProfileHistoryScene.instantiate()
	screen.set_auto_connect(false)
	ctx.add_child(screen)
	await ctx.get_tree().process_frame

	var sample_profile := {
		"player_id": "p-1",
		"display_name": "Kaelen",
		"is_registered": true,
		"matches_played": 10,
		"matches_won": 7,
		"matches_lost": 3,
		"run_trophies": 2,
		"total_runs_completed": 4,
		"cosmetic_currency_balance": 1450,
		"constructed_rank": {"tier": "Gold", "division": "II", "rating": 1720},
		"draft_rank": {"tier": "Silver", "division": "I", "rating": 1590},
		"faction_stats": [
			{"faction_code": "B", "wins": 4, "losses": 1},
			{"faction_code": "G", "wins": 2, "losses": 1},
			{"faction_code": "P", "wins": 1, "losses": 1},
			{"faction_code": "R", "wins": 0, "losses": 0},
			{"faction_code": "Y", "wins": 3, "losses": 0},
		],
		"recent_matches": [
			{
				"match_id": "aaaa1111-0000-0000-0000-000000000001",
				"game_type": "BO3_CONSTRUCTED",
				"game_number": 2,
				"series_id": "ssss1111-0000-0000-0000-000000000001",
				"opponent_name": "Vex",
				"player_won": true,
				"turn_count": 9,
				"has_replay": true,
				"player_factions": ["B", "Y"],
				"opponent_factions": ["R"],
				"rank_delta": 18,
			},
			{
				"match_id": "aaaa1111-0000-0000-0000-000000000002",
				"game_type": "BO1_CONSTRUCTED",
				"game_number": 0,
				"series_id": "",
				"opponent_name": "Mira",
				"player_won": false,
				"turn_count": 7,
				"has_replay": false,
				"player_factions": ["G"],
				"opponent_factions": ["P"],
				"rank_delta": -14,
			},
		],
	}
	screen.apply_profile_data(sample_profile)
	await ctx.get_tree().process_frame

	var dn_lbl := screen.find_child("ProfileDisplayName", true, false) as Label
	ctx.expect(dn_lbl != null and dn_lbl.text == "Kaelen", "Profile display name should render")
	var factions_list := screen.find_child("FactionStatsList", true, false) as VBoxContainer
	ctx.expect(factions_list != null and factions_list.get_child_count() == 5, "All 5 factions should render in FactionStatsList")
	var matches_list := screen.find_child("MatchHistoryList", true, false) as VBoxContainer
	ctx.expect(matches_list != null and matches_list.get_child_count() == 2, "Recent matches list should show 2 matches initially")

	# Filter tabs: WINS, LOSSES, BO3
	screen.set_filter_mode("wins")
	await ctx.get_tree().process_frame
	ctx.expect(matches_list.get_child_count() == 1, "WINS filter should show 1 match")
	screen.set_filter_mode("bo3")
	await ctx.get_tree().process_frame
	ctx.expect(matches_list.get_child_count() == 1, "BO3 filter should show 1 Bo3 game")
	screen.set_filter_mode("all")
	await ctx.get_tree().process_frame
	ctx.expect(matches_list.get_child_count() == 2, "ALL filter should restore 2 matches")

	screen.queue_free()
	await ctx.get_tree().process_frame

static func _test_replay_viewer_controls_and_fog_of_war(ctx) -> void:
	var viewer = ReplayViewerScene.instantiate()
	viewer.set_auto_connect(false)
	ctx.add_child(viewer)
	await ctx.get_tree().process_frame

	var sample_replay := {
		"success": true,
		"match_id": "replay-test-1",
		"player1_id": "p1",
		"player1_name": "Kaelen",
		"player2_id": "p2",
		"player2_name": "Vex",
		"winner_id": "p1",
		"total_turns": 2,
		"total_frames": 3,
		"summary": {"game_type": "BO3_CONSTRUCTED", "game_number": 1},
		"frames": [
			{
				"sequence": 0,
				"turn_number": 1,
				"phase_label": "Main",
				"action_summary": "Match Start",
				"state": {
					"player": {"username": "Kaelen", "health": 20, "energy": 1, "maxEnergy": 1, "deckSize": 40, "hand": [{"name": "Aether Bolt", "cost": "1"}], "play": [], "discardPile": []},
					"opponent": {"username": "Vex", "health": 20, "energy": 0, "maxEnergy": 0, "deckSize": 40, "hand": [{"name": "Ash Marauder", "cost": "2"}], "play": [], "discardPile": []},
					"stack": [],
				},
			},
			{
				"sequence": 1,
				"turn_number": 1,
				"phase_label": "Attack",
				"action_summary": "Kaelen: Play Card",
				"state": {
					"player": {"username": "Kaelen", "health": 20, "energy": 0, "maxEnergy": 1, "deckSize": 40, "hand": [], "play": [{"name": "Chrono Scout", "cost": "1", "combat": {"attack": 2, "health": 1}}], "discardPile": []},
					"opponent": {"username": "Vex", "health": 20, "energy": 0, "maxEnergy": 0, "deckSize": 40, "hand": [{"name": "Ash Marauder", "cost": "2"}], "play": [], "discardPile": []},
					"stack": [],
				},
			},
			{
				"sequence": 2,
				"turn_number": 2,
				"phase_label": "Main",
				"action_summary": "Vex: End Turn",
				"state": {
					"player": {"username": "Kaelen", "health": 20, "energy": 2, "maxEnergy": 2, "deckSize": 39, "hand": [{"name": "Aether Bolt", "cost": "1"}], "play": [{"name": "Chrono Scout", "cost": "1", "combat": {"attack": 2, "health": 1}}], "discardPile": []},
					"opponent": {"username": "Vex", "health": 18, "energy": 2, "maxEnergy": 2, "deckSize": 39, "hand": [{"name": "Ash Marauder", "cost": "2"}], "play": [], "discardPile": []},
					"stack": [],
				},
			},
		],
	}
	viewer.load_replay_data(sample_replay)
	await ctx.get_tree().process_frame

	ctx.expect(viewer.get_frame_count() == 3, "ReplayViewer should load 3 frames")
	ctx.expect(viewer.get_current_frame_index() == 0, "ReplayViewer should start at frame 0")

	# Step forward & backward
	viewer.step_forward()
	ctx.expect(viewer.get_current_frame_index() == 1, "step_forward should advance to frame 1")
	viewer.step_backward()
	ctx.expect(viewer.get_current_frame_index() == 0, "step_backward should return to frame 0")

	# Turn jump
	ctx.expect(viewer.jump_to_turn(2), "jump_to_turn(2) should succeed")
	ctx.expect(viewer.get_current_frame_index() == 2, "jump_to_turn(2) should land on frame 2")

	# Play/pause & speed cycle
	viewer.toggle_play_pause()
	ctx.expect(viewer.is_playing(), "toggle_play_pause should start playback")
	viewer.cycle_speed()
	ctx.expect(is_equal_approx(viewer.get_playback_speed(), 2.0), "cycle_speed from 1.0x should become 2.0x")
	viewer.toggle_play_pause()
	ctx.expect(not viewer.is_playing(), "toggle_play_pause should pause playback")

	# Fog-of-war perspective toggle: player1 -> player2 -> open -> player1
	var top_hand := viewer.find_child("TopHandRow", true, false) as HBoxContainer
	ctx.expect(top_hand != null and top_hand.find_child("HiddenCardBack", true, false) != null,
		"Player 1 perspective should mask opponent hand with fog-of-war")
	viewer.cycle_perspective()
	await ctx.get_tree().process_frame
	ctx.expect(viewer.get_perspective() == "player2", "First cycle should switch to player2 perspective")
	viewer.cycle_perspective()
	await ctx.get_tree().process_frame
	ctx.expect(viewer.get_perspective() == "open", "Second cycle should switch to open-hands perspective")
	ctx.expect(top_hand.find_child("HiddenCardBack", true, false) == null,
		"Open-hands perspective should reveal both hands without fog-of-war mask")

	viewer.queue_free()
	await ctx.get_tree().process_frame

static func _test_main_menu_profile_button(ctx) -> void:
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.add_child(menu)
	await ctx.get_tree().process_frame
	var profile_btn := menu.find_child("MainMenuProfileButton", true, false) as Button
	var account_btn := menu.find_child("MainMenuAccountButton", true, false) as Button
	ctx.expect(profile_btn != null and profile_btn.visible, "MainMenu should expose MainMenuProfileButton")
	ctx.expect(account_btn != null, "MainMenu should expose MainMenuAccountButton")
	if profile_btn != null and account_btn != null:
		ctx.expect(not profile_btn.get_global_rect().intersects(account_btn.get_global_rect()),
			"Profile and Account buttons must not overlap")
	menu.queue_free()
	await ctx.get_tree().process_frame
