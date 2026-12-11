extends Node
## Server-backed tutorial UI, responsive layout, target resolution, protocol control,
## and local progress persistence regression scene.
## Run headless: godot --headless --path . res://tests/tutorial_flow.tscn

const TutorialProgressScript = preload("res://src/Tutorial/TutorialProgress.gd")
const TEST_PROGRESS_PATH := "user://test_tutorial_progress_omen.cfg"

var _tutorial: Node
var _failures := 0
var _checks := 0


func _ready() -> void:
	call_deferred("_run")


func _expect(condition: bool, message: String) -> void:
	_checks += 1
	if not condition:
		_failures += 1
		push_error("FAIL: " + message)


func _maybe_capture(label: String) -> void:
	var out_dir := OS.get_environment("OMEN_TUTORIAL_SCREENSHOT_DIR")
	if out_dir.is_empty() or DisplayServer.get_name() == "headless":
		return
	DirAccess.make_dir_recursive_absolute(out_dir)
	await get_tree().process_frame
	await get_tree().process_frame
	var img := get_viewport().get_texture().get_image()
	if img != null:
		img.save_png(out_dir.path_join(label + ".png"))


func _make_update(scenario_id: String, ch_idx: int, step_idx: int, step_total: int,
		chapter_title: String, prompt_title: String, prompt_body: String,
		hint: String, target: String, awaiting_ack: bool,
		chapter_complete := false, tutorial_complete := false,
		feedback := "", nudge := ""):
	var u = GS.ServerGameMessages.TutorialStateUpdate.new()
	u.set_scenarioId(scenario_id)
	u.set_chapterIndex(ch_idx)
	u.set_chapterTotal(7)
	u.set_stepIndex(step_idx)
	u.set_stepTotal(step_total)
	u.set_chapterTitle(chapter_title)
	u.set_promptTitle(prompt_title)
	u.set_promptBody(prompt_body)
	u.set_hintText(hint)
	u.set_feedbackText(feedback)
	u.set_nudgeText(nudge)
	u.set_primaryTarget(target)
	u.set_awaitingAck(awaiting_ack)
	u.set_chapterComplete(chapter_complete)
	u.set_tutorialComplete(tutorial_complete)
	u.set_canSkip(true)
	u.set_canRestart(true)
	return u


func _run() -> void:
	# 1. DD-6: Retired legacy client-simulated TutorialGameSocket.gd must not exist.
	_expect(not ResourceLoader.exists("res://src/Tutorial/TutorialGameSocket.gd"),
		"Retired TutorialGameSocket.gd must not exist")

	# 2. DD-4: Local progress persistence round-trip.
	var progress = TutorialProgressScript.new(TEST_PROGRESS_PATH)
	progress.reset_progress()
	_expect(not progress.is_chapter_completed("tutorial.ch1_basics"), "Fresh progress has no completed chapters")
	progress.mark_chapter_completed("tutorial.ch1_basics")
	progress.set_last_scenario_id("tutorial.ch2_resources")
	var reloaded = TutorialProgressScript.new(TEST_PROGRESS_PATH)
	_expect(reloaded.is_chapter_completed("tutorial.ch1_basics"), "Completed chapter persists across reloads")
	_expect(reloaded.get_last_scenario_id() == "tutorial.ch2_resources", "Last scenario ID persists across reloads")
	reloaded.reset_progress()

	# 3. Instantiate server-backed Tutorial.tscn in offline UI harness mode.
	var initial_window_size: Vector2i = get_window().size
	get_window().size = Vector2i(1920, 1080)
	var tutorial = load("res://src/Tutorial/Tutorial.tscn").instantiate()
	tutorial.set("test_offline_harness", true)
	tutorial.set("progress_config_path", TEST_PROGRESS_PATH)
	_tutorial = tutorial
	get_tree().root.add_child(tutorial)
	await get_tree().process_frame
	await get_tree().process_frame

	# 4. Desktop layout (1920x1080): 380px docked left panel clears GamePhaseIndicator.
	var update1 = _make_update(
		"tutorial.ch1_basics", 1, 1, 5,
		"Board, Redraw & Turn Structure",
		"Read the opponent's status",
		"Each player starts at 30 Health. Click the opponent panel to inspect.",
		"Click Continue or the opponent's status panel.",
		"zone:opponent_info", true)
	tutorial.call("apply_tutorial_update", update1)
	await get_tree().process_frame
	await get_tree().process_frame

	var coach: Control = tutorial.get("_coach_panel")
	var board: Node = tutorial.get("_game_board")
	var phase_bar: Control = board.find_child("GamePhaseIndicator", true, false) as Control
	_expect(is_instance_valid(coach), "TutorialCoachPanel exists")
	_expect(absf(coach.size.x - 380.0) <= 2.0, "Desktop coach panel width is 380px")
	_expect(phase_bar != null and coach.get_global_rect().end.y <= phase_bar.get_global_rect().position.y - 16.0,
		"Desktop coach panel clears GamePhaseIndicator by at least 16px")
	await _maybe_capture("desktop_coach_1920x1080")

	# 5. Live board target resolution for canonical tokens.
	_expect(tutorial.call("resolve_target_control", "zone:opponent_info") != null, "Resolves zone:opponent_info")
	_expect(tutorial.call("resolve_target_control", "zone:player_info") != null, "Resolves zone:player_info")
	_expect(tutorial.call("resolve_target_control", "zone:phase_bar") != null, "Resolves zone:phase_bar")
	_expect(tutorial.call("resolve_target_control", "zone:play_area") != null, "Resolves zone:play_area")

	# 6. Continue button emits TUTORIAL_ACK_STEP.
	var continue_btn: Button = tutorial.get("_continue_button")
	_expect(continue_btn.visible, "Continue button visible when awaitingAck is true")
	continue_btn.pressed.emit()
	var log_arr: Array = tutorial.get("_control_log")
	_expect(log_arr.size() == 1 and int(log_arr[0]["action"]) == GS.ClientGameMessages.TutorialControlAction.TUTORIAL_ACK_STEP,
		"Continue button emits TUTORIAL_ACK_STEP")

	# 7. Nudge text renders cleanly on guard rejection.
	var update_nudge = _make_update(
		"tutorial.ch2_resources", 2, 1, 6,
		"Studying, Essence & Persistent Knowledge",
		"Study Tactical Briefing",
		"Tomes leave hand and grant persistent Knowledge.",
		"Study Tactical Briefing from your hand.",
		"zone:player_info", false, false, false, "",
		"Study Tactical Briefing first to gain {R}{R} Knowledge.")
	tutorial.call("apply_tutorial_update", update_nudge)
	await get_tree().process_frame
	var nudge_lbl: Label = tutorial.get("_nudge_label")
	_expect(nudge_lbl.visible and nudge_lbl.text.contains("Tactical Briefing"),
		"Guard nudge text renders in coach panel")

	# 8. Chapter completion marks progress and shows Next Chapter button.
	var update_done = _make_update(
		"tutorial.ch2_resources", 2, 6, 6,
		"Studying, Essence & Persistent Knowledge",
		"Chapter Complete!",
		"Well played!",
		"Select Next Chapter to continue.",
		"", false, true, false,
		"Chapter 2 complete!")
	tutorial.call("apply_tutorial_update", update_done)
	await get_tree().process_frame
	var next_btn: Button = tutorial.get("_next_chapter_button")
	_expect(next_btn.visible, "Next Chapter button visible on chapterComplete")
	next_btn.pressed.emit()
	_expect(int(log_arr[log_arr.size() - 1]["action"]) == GS.ClientGameMessages.TutorialControlAction.TUTORIAL_NEXT_CHAPTER,
		"Next Chapter button emits TUTORIAL_NEXT_CHAPTER")
	var verify_prog = TutorialProgressScript.new(TEST_PROGRESS_PATH)
	_expect(verify_prog.is_chapter_completed("tutorial.ch2_resources"),
		"Chapter completion persists to user://tutorial_progress.cfg")

	# 9. DD-2: Chapter Selector jumps cleanly to Chapter 5.
	tutorial.call("_open_chapter_selector")
	await get_tree().process_frame
	var ch_overlay: Control = tutorial.get("_chapter_overlay")
	_expect(ch_overlay.visible, "Chapter Selector overlay opens")
	await _maybe_capture("desktop_chapter_selector")
	tutorial.call("_on_jump_chapter_pressed", "tutorial.ch5_transform")
	_expect(not ch_overlay.visible, "Chapter Selector closes after jump")
	var last_ctrl: Dictionary = log_arr[log_arr.size() - 1]
	_expect(int(last_ctrl["action"]) == GS.ClientGameMessages.TutorialControlAction.TUTORIAL_JUMP_CHAPTER
		and str(last_ctrl["target_scenario_id"]) == "tutorial.ch5_transform",
		"Chapter Selector emits TUTORIAL_JUMP_CHAPTER for target scenario")

	# 10. Restart button emits TUTORIAL_RESTART_CHAPTER.
	var restart_btn: Button = tutorial.get("_restart_button")
	restart_btn.pressed.emit()
	_expect(int(log_arr[log_arr.size() - 1]["action"]) == GS.ClientGameMessages.TutorialControlAction.TUTORIAL_RESTART_CHAPTER,
		"Restart button emits TUTORIAL_RESTART_CHAPTER")

	# 11. DD-6: Offline connection prompt surfaces cleanly when server is unreachable.
	tutorial.call("_on_connection_failed", "Connection refused")
	await get_tree().process_frame
	var offline_overlay: Control = tutorial.get("_offline_overlay")
	_expect(offline_overlay.visible, "Offline connection prompt appears on connection_failed")
	offline_overlay.hide()

	# 12. DD-3: Mobile/narrow responsive layout & TouchInput copy.
	var prev_size: Vector2i = get_window().size
	get_window().size = Vector2i(900, 720)
	await get_tree().process_frame
	tutorial.call("_layout_responsive_coach")
	await get_tree().process_frame
	await _maybe_capture("mobile_banner_900x720")
	var collapse_btn: Button = tutorial.get("_collapse_button")
	_expect(collapse_btn.visible, "Collapse toggle appears on narrow viewport (<1280px)")
	_expect(coach.size.x > 600.0, "Narrow coach banner spans top edge of viewport")
	var mobile_copy: String = tutorial.call("_format_input_copy", "Click Continue or Drag card.")
	_expect(mobile_copy.contains("Tap Continue") and mobile_copy.contains("Tap or drag"),
		"Narrow/touch layout uses unified TouchInput copy")
	tutorial.call("_toggle_mobile_collapsed")
	await get_tree().process_frame
	_expect(coach.size.y <= 110.0, "Collapsed mobile banner shrinks to compact header")
	get_window().size = prev_size
	await get_tree().process_frame

	# Clean up temporary test progress file.
	if FileAccess.file_exists(TEST_PROGRESS_PATH):
		DirAccess.remove_absolute(ProjectSettings.globalize_path(TEST_PROGRESS_PATH))

	print("Tutorial flow suite: %d checks, %d failures" % [_checks, _failures])
	await _finish(0 if _failures == 0 else 1)


func _finish(exit_code: int) -> void:
	GS.close_connections()
	if is_instance_valid(_tutorial):
		_tutorial.queue_free()
	_tutorial = null
	await get_tree().process_frame
	await get_tree().process_frame
	if is_instance_valid(GS.gameSocket) or GS.gameState != null:
		push_error("Tutorial teardown retained match state")
		exit_code = 1
	SFX.release_playback()
	for player in SFX._players.values():
		if player.playing or player.stream != null:
			push_error("Tutorial teardown retained audio playback")
			exit_code = 1
	await get_tree().create_timer(0.15).timeout
	get_tree().quit(exit_code)
