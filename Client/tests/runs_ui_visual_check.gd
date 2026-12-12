extends Node
## Graphical visual-capture check for OMEN-RUNS-001 (run under xvfb-run -a @ 1920x1080).

const RunStateStore = preload("res://src/Runs/RunStateStore.gd")

func _ready() -> void:
	call_deferred("_run_capture")

func _constructed_deck() -> Array[String]:
	return [
		"3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
		"3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
		"3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
		"3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
		"3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine",
	]

func _draft_pool() -> Array[String]:
	return [
		"3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
		"3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
		"3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
		"3;base.FieldTactician", "2;base.StrikeCellSafehouse", "2;base.TroopCarrier",
		"2;base.ScorchedEarth", "2;base.InsurgentCommander", "2;base.IncendiaryDoctrine",
	]

func _draft_active() -> Array[String]:
	return [
		"3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
		"3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
		"3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
		"3;base.FieldTactician", "2;base.StrikeCellSafehouse", "2;base.TroopCarrier",
	]

func _run_capture() -> void:
	var out_dir := OS.get_environment("OMEN_RUNS_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-runs-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)
	RunStateStore.clear_all()

	var constructed_run := {
		"run_id": "vis-constructed-1",
		"player_id": "vis-player",
		"format": "constructed",
		"status": "ACTIVE",
		"wins": 5,
		"losses": 1,
		"active_deck": _constructed_deck(),
		"draft_pool": [],
		"match_ids": ["m1", "m2", "m3", "m4", "m5", "m6"],
		"deck_locked": true,
		"in_queue": false,
		"in_match": false,
	}
	var draft_run := {
		"run_id": "vis-draft-1",
		"player_id": "vis-player",
		"format": "draft",
		"status": "ACTIVE",
		"wins": 3,
		"losses": 2,
		"active_deck": _draft_active(),
		"draft_pool": _draft_pool(),
		"match_ids": ["d1", "d2", "d3", "d4", "d5"],
		"deck_locked": false,
		"in_queue": false,
		"in_match": false,
		"source_draft_id": "draft-1",
	}
	RunStateStore.store_active_runs([constructed_run, draft_run], [])

	# 1. MainMenu with Tournament Runs active badge
	var menu = preload("res://src/MainMenu/MainMenu.tscn").instantiate()
	get_tree().root.add_child(menu)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("main_menu_runs_button.png"))
	menu.queue_free()
	await get_tree().process_frame

	# 2. TournamentRuns — Active Constructed Run (5W-1L, LOCKED)
	var runs = preload("res://src/Runs/TournamentRuns.tscn").instantiate()
	runs.auto_connect = false
	get_tree().root.add_child(runs)
	await get_tree().process_frame
	runs.select_format("constructed")
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("runs_constructed_active.png"))

	# 3. TournamentRuns — Active Draft Run (3W-2L, RUN-1B Editable + Sideboard)
	runs.select_format("draft")
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("runs_draft_active_run1b.png"))

	# 4. TournamentRuns — 7-Win Trophy Completion Modal
	var trophy := constructed_run.duplicate(true)
	trophy["wins"] = 7
	trophy["losses"] = 1
	trophy["status"] = "COMPLETED_TROPHY"
	runs.show_completion_modal(trophy)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("runs_trophy_modal.png"))

	# 5. TournamentRuns — 3-Loss Elimination Completion Modal
	var elim := draft_run.duplicate(true)
	elim["wins"] = 3
	elim["losses"] = 3
	elim["status"] = "ELIMINATED"
	runs.show_completion_modal(elim)
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("runs_eliminated_modal.png"))

	runs.queue_free()
	RunStateStore.clear_all()
	await get_tree().process_frame
	print("RUNS_VISUAL_CAPTURE_OK")
	get_tree().quit(0)
