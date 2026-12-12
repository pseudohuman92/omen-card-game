extends Node
## Graphical visual verification scene for OMEN-HISTORY-001 (xvfb-run -a).
## Captures 1920x1080 PNG screenshots of:
##   1. ProfileHistoryScreen (career W/L, ranks, Run trophies, 5-faction winrates, recent matches)
##   2. ReplayViewer (multi-turn board state, fog-of-war perspective, playback controls)

const ProfileHistoryScene = preload("res://src/Profile/ProfileHistoryScreen.tscn")
const ReplayViewerScene = preload("res://src/Replay/ReplayViewer.tscn")

func _ready() -> void:
	await get_tree().process_frame
	await _capture_profile_screen()
	await _capture_replay_viewer()
	print("HISTORY_REPLAY_VISUAL_CHECK_PASS")
	get_tree().quit(0)

func _capture_profile_screen() -> void:
	var screen = ProfileHistoryScene.instantiate()
	screen.set_auto_connect(false)
	add_child(screen)
	await get_tree().process_frame
	screen.apply_profile_data({
		"player_id": "p-vis-1",
		"display_name": "Kaelen_OMEN",
		"is_registered": true,
		"matches_played": 42,
		"matches_won": 28,
		"matches_lost": 14,
		"run_trophies": 4,
		"total_runs_completed": 7,
		"cosmetic_currency_balance": 2850,
		"constructed_rank": {"tier": "Platinum", "division": "II", "rating": 1845},
		"draft_rank": {"tier": "Gold", "division": "I", "rating": 1690},
		"faction_stats": [
			{"faction_code": "B", "wins": 11, "losses": 4},
			{"faction_code": "G", "wins": 6, "losses": 5},
			{"faction_code": "P", "wins": 5, "losses": 3},
			{"faction_code": "R", "wins": 8, "losses": 6},
			{"faction_code": "Y", "wins": 9, "losses": 2},
		],
		"recent_matches": [
			{
				"match_id": "m1000001-0000-0000-0000-000000000001",
				"game_type": "BO3_CONSTRUCTED",
				"game_number": 3,
				"series_id": "s1000001-0000-0000-0000-000000000001",
				"opponent_name": "Vex_Archon",
				"player_won": true,
				"turn_count": 11,
				"has_replay": true,
				"player_factions": ["B", "Y"],
				"opponent_factions": ["R", "P"],
				"rank_delta": 22,
			},
			{
				"match_id": "m1000002-0000-0000-0000-000000000002",
				"game_type": "BO3_CONSTRUCTED",
				"game_number": 2,
				"series_id": "s1000001-0000-0000-0000-000000000001",
				"opponent_name": "Vex_Archon",
				"player_won": false,
				"turn_count": 8,
				"has_replay": true,
				"player_factions": ["B", "Y"],
				"opponent_factions": ["R", "P"],
				"rank_delta": 0,
			},
			{
				"match_id": "m1000003-0000-0000-0000-000000000003",
				"game_type": "P2_DRAFT_GAME",
				"game_number": 0,
				"series_id": "",
				"opponent_name": "Sera_Strain",
				"player_won": true,
				"turn_count": 9,
				"has_replay": true,
				"player_factions": ["G", "P"],
				"opponent_factions": ["Y"],
				"rank_delta": 19,
			},
		],
	})
	await get_tree().process_frame
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	img.save_png("/tmp/history_profile_check.png")
	screen.queue_free()
	await get_tree().process_frame

func _capture_replay_viewer() -> void:
	var viewer = ReplayViewerScene.instantiate()
	viewer.set_auto_connect(false)
	add_child(viewer)
	await get_tree().process_frame
	viewer.load_replay_data({
		"success": true,
		"match_id": "m1000001-0000-0000-0000-000000000001",
		"player1_id": "p1",
		"player1_name": "Kaelen_OMEN",
		"player2_id": "p2",
		"player2_name": "Vex_Archon",
		"winner_id": "p1",
		"total_turns": 11,
		"total_frames": 2,
		"summary": {"game_type": "BO3_CONSTRUCTED", "game_number": 3},
		"frames": [
			{
				"sequence": 14,
				"turn_number": 6,
				"phase_label": "Attack",
				"action_summary": "Kaelen_OMEN: Play Card",
				"state": {
					"player": {
						"username": "Kaelen_OMEN", "health": 17, "energy": 3, "maxEnergy": 6, "deckSize": 31,
						"hand": [
							{"name": "Aether Bolt", "cost": "1"},
							{"name": "Stasis Field", "cost": "3"},
							{"name": "Aegis Bastion", "cost": "4"},
						],
						"play": [
							{"name": "Chrono Warden", "cost": "3", "combat": {"attack": 3, "health": 4, "shield": 1}},
							{"name": "Gilded Sentinel", "cost": "2", "combat": {"attack": 2, "health": 3}, "depleted": true},
						],
						"discardPile": [{"name": "Insight"}]
					},
					"opponent": {
						"username": "Vex_Archon", "health": 12, "energy": 2, "maxEnergy": 5, "deckSize": 33,
						"hand": [
							{"name": "Ash Marauder", "cost": "2"},
							{"name": "Cinder Pyre", "cost": "3"},
						],
						"play": [
							{"name": "Cinder Stalker", "cost": "3", "combat": {"attack": 4, "health": 2}},
						],
						"discardPile": [{"name": "Spark"}, {"name": "Hex"}]
					},
					"stack": [{"name": "Aether Bolt"}],
				},
			},
		],
	})
	await get_tree().process_frame
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	img.save_png("/tmp/history_replay_check.png")
	viewer.queue_free()
	await get_tree().process_frame
