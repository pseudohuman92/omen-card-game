extends RefCounted
## Consolidated headless regressions for OMEN-BOARD-UX-001 (all 7 deliverables):
## 1. Play-Area Identical Card Stacking (`x N` badge & state-divergence split)
## 2. In-Match Void/Purged & Zone Viewer (deck/void badges, tabs, count, sort)
## 3. Interactive Post-Game Summary & Rematch modal
## 4. Tutorial Completion Badge on MainMenu & Post-Tutorial Onboarding CTA
## 5. Slower Default Card Movement Animation Speed (with Reduced Motion preserved)
## 6. Mobile Autopass fix (touch-safe AutoPassButton + Options toggle + scheduling)
## 7. Larger Player Hand on Mobile viewports

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const BoardHudLayout = preload("res://src/GameBoard/BoardHudLayout.gd")
const PlayAreaStacking = preload("res://src/GameBoard/PlayAreaStacking.gd")
const TutorialProgress = preload("res://src/Tutorial/TutorialProgress.gd")
const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")

static func _make_unit(id: String, card_name: String, cost: String, atk: int, hp: int,
		depleted: bool = false, damage: int = 0, can_attack: bool = true) -> Variant:
	var c = GS.Types.CardP.new()
	c.set_id(id)
	c.set_name(card_name)
	c.set_set("base")
	c.new_playable().set_cost(cost)
	c.add_types("Unit")
	c.set_controller("player")
	c.set_depleted(depleted)
	var dmg = c.new_damagable()
	dmg.set_canAttack(can_attack)
	if damage > 0:
		dmg.set_damage(damage)
	var combat = dmg.new_combat()
	combat.set_attack(atk)
	combat.set_health(hp)
	return c

static func _make_board_state(phase: int = -1) -> Variant:
	var state = GS.Types.GameStateP.new()
	state.set_id("board-ux-match")
	state.set_activePlayer("player")
	state.set_turnPlayer("player")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE if phase < 0 else phase)
	var p = state.new_player()
	p.set_id("player")
	p.set_username("Warden")
	p.set_health(20)
	p.set_energy(4)
	p.set_maxEnergy(4)
	p.set_deckSize(37)
	var o = state.new_opponent()
	o.set_id("opponent")
	o.set_username("AegisBot")
	o.set_health(15)
	o.set_energy(3)
	o.set_maxEnergy(3)
	o.set_deckSize(34)
	return state

static func _send_tap(ctrl: Control, pos: Vector2, index: int = 0) -> void:
	var down := InputEventScreenTouch.new()
	down.index = index
	down.pressed = true
	down.position = pos
	ctrl.gui_input.emit(down)
	var up := InputEventScreenTouch.new()
	up.index = index
	up.pressed = false
	up.position = pos
	ctrl.gui_input.emit(up)

static func run(ctx) -> void:
	var saved_smart_pass := O.smart_pass
	var saved_anim_speed := O.animation_speed
	O.smart_pass = false
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)
	TouchInput.reset_state()
	SS.clear_selection_data()
	GS.clear_popup()
	RankBadgePanel.clear_last_rank_update()
	GS.set_meta(RunStateStore.META_LAST_RUN_UPDATE, {})

	# --- 5. Slower Default Card Movement Animation Speed ---
	ctx.expect(is_equal_approx(MotionTokens.CARD_MOVE, 0.42),
		"MotionTokens.CARD_MOVE defaults to slower 0.42s travel speed")
	ctx.expect(MotionTokens.CARD_MOVE > 0.30 and MotionTokens.STANDARD > 0.25 and MotionTokens.DRAW_STAGGER > 0.06,
		"Default card movement and draw stagger tokens are noticeably slower than legacy 0.20s")
	O.set_animation_speed(MotionTokens.SPEED_FAST, false)
	ctx.expect(is_equal_approx(MotionTokens.duration(MotionTokens.CARD_MOVE), 0.42 * MotionTokens.FAST_MULTIPLIER),
		"Fast animation speed scales CARD_MOVE by 0.55x")
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	ctx.expect(is_equal_approx(MotionTokens.duration(MotionTokens.CARD_MOVE), 0.0) and MotionTokens.is_reduced_motion(),
		"Reduced Motion still overrides card movement duration to 0.0s")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	# --- Setup Live Board Fixture ---
	var board = preload("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.VisualTestBoard)
	ctx.add_child(board)
	await ctx.get_tree().process_frame
	if not O.settings_changed.is_connected(board._on_board_settings_changed):
		O.settings_changed.connect(board._on_board_settings_changed)
	ctx.expect(is_equal_approx(float(board.card_move_duration), MotionTokens.CARD_MOVE),
		"GameBoard.card_move_duration defaults to MotionTokens.CARD_MOVE")
	board.card_move_duration = 0.0 # Instant for deterministic state assertions below.
	var socket = ctx.CaptureSocket.new()
	GS.gameSocket = socket
	GS.playerId = "player"
	GS.is_waiting = false
	GS.is_spectating_ai_match = false
	GS.gameType = GS.Types.GameType.BO1_CONSTRUCTED

	# --- 1. Play-Area Identical Card Stacking (`x N` Badge & Auto-Split) ---
	var s1 = _make_board_state(GS.Types.Phase.MAIN_BEFORE)
	var p1 = s1.get_player()
	for i in range(3):
		var u = p1.add_play()
		u.from_bytes(_make_unit("raider_%d" % i, "Shock Raiders", "2", 2, 2, false, 0, true).to_bytes())
	var h1 = p1.add_hand()
	h1.from_bytes(_make_unit("hand_1", "Cinder Militant", "1", 2, 1).to_bytes())
	var h2 = p1.add_hand()
	h2.from_bytes(_make_unit("hand_2", "Field Tactician", "3", 3, 3).to_bytes())
	board.update_game_state(s1)
	await ctx.get_tree().process_frame

	var unit_area: Control = board._find_board_node("PlayerUnitArea")
	ctx.expect(unit_area.get_child_count() == 1,
		"Three identical ready play-area units collapse into a single SquareCard view")
	var stack_view: Control = unit_area.get_child(0)
	var badge_lbl := stack_view.find_child("StackCountLabel", true, false) as Label
	ctx.expect(is_instance_valid(badge_lbl) and badge_lbl.is_visible_in_tree() and badge_lbl.text == "x 3",
		"Collapsed play-area stack renders high-contrast 'x 3' badge")
	ctx.expect(board._find_card_view("raider_2") == stack_view,
		"GameBoard._find_card_view resolves non-representative stacked card IDs")

	# Diverge 1 copy (depleted) -> automatically splits into 1 depleted + 1 stacked (x 2).
	var s2 = _make_board_state(GS.Types.Phase.MAIN_BEFORE)
	var p2 = s2.get_player()
	p2.add_play().from_bytes(_make_unit("raider_0", "Shock Raiders", "2", 2, 2, true, 0, false).to_bytes())
	p2.add_play().from_bytes(_make_unit("raider_1", "Shock Raiders", "2", 2, 2, false, 0, true).to_bytes())
	p2.add_play().from_bytes(_make_unit("raider_2", "Shock Raiders", "2", 2, 2, false, 0, true).to_bytes())
	board.update_game_state(s2)
	await ctx.get_tree().process_frame
	ctx.expect(unit_area.get_child_count() == 2,
		"Depleting one copy automatically splits it out of the stack (1 depleted + 1 x2 stack)")
	var first_badge := unit_area.get_child(0).find_child("StackCountBadge", true, false) as Control
	var second_lbl := unit_area.get_child(1).find_child("StackCountLabel", true, false) as Label
	ctx.expect((first_badge == null or not first_badge.visible) and is_instance_valid(second_lbl) and second_lbl.text == "x 2",
		"Split copy hides stack badge while remaining 2 identical copies display 'x 2'")

	# Local attack selection splits one copy immediately out of the remaining x 2 stack.
	s2.set_phase(GS.Types.Phase.ATTACK)
	board.update_game_state(s2)
	await ctx.get_tree().process_frame
	SS.selected_single = ["raider_1"]
	board.refresh_play_area_stacking()
	await ctx.get_tree().process_frame
	ctx.expect(unit_area.get_child_count() == 3,
		"Locally selecting one copy from an x 2 stack immediately splits it out for individual combat feedback")
	SS.clear_selection_data()

	# --- 2. In-Match Void/Purged & Zone Viewer ---
	board._action_log.reset()
	board._presented_state = null
	var s3 = _make_board_state(GS.Types.Phase.MAIN_BEFORE)
	var p3 = s3.get_player()
	p3.set_deckSize(29)
	p3.add_play().from_bytes(_make_unit("purge_me", "Breach Cell", "3", 3, 2).to_bytes())
	var d1 = p3.add_discardPile()
	d1.from_bytes(_make_unit("void_c", "Zephyr Scout", "4", 3, 3).to_bytes())
	var d2 = p3.add_discardPile()
	d2.from_bytes(_make_unit("void_a", "Ash Initiate", "1", 1, 2).to_bytes())
	var d3 = p3.add_discardPile()
	d3.from_bytes(_make_unit("void_b", "Bastion Wall", "2", 0, 4).to_bytes())
	board.update_game_state(s3)
	await ctx.get_tree().process_frame

	# Purge 'purge_me' by removing it from play without placing in discard/stack/hand.
	var s4 = _make_board_state(GS.Types.Phase.MAIN_BEFORE)
	var p4 = s4.get_player()
	p4.set_deckSize(29)
	for dc in p3.get_discardPile():
		p4.add_discardPile().from_bytes(dc.to_bytes())
	s4.get_opponent().set_health(11) # 4 damage dealt
	board.update_game_state(s4)
	await ctx.get_tree().process_frame

	var deck_badge := board._find_board_node("PlayerDeckBadgeLabel") as Label
	var void_badge := board._find_board_node("PlayerVoidBadgeLabel") as Label
	ctx.expect(is_instance_valid(deck_badge) and deck_badge.text == "DECK 29",
		"Persistent PlayerDeckBadge displays remaining deck count")
	ctx.expect(is_instance_valid(void_badge) and void_badge.text == "VOID 3 · P1",
		"Persistent PlayerVoidBadge displays Void count and Purged count")
	ctx.expect(board.get_purged_cards(false).size() == 1,
		"BoardActionLog tracks publicly purged cards for the Purged zone viewer")

	var discard_click = board._find_board_node("PlayerDiscardClick")
	discard_click._open_discard_pile("void")
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	var popup = board._find_board_node("Popup")
	var count_lbl := popup.find_child("PopupCountLabel", true, false) as Label
	var void_tab := popup.find_child("PopupVoidTabButton", true, false) as Button
	var purged_tab := popup.find_child("PopupPurgedTabButton", true, false) as Button
	ctx.expect(popup.visible and is_instance_valid(count_lbl) and count_lbl.text == "3 CARDS",
		"Clicking Void opens Popup zone viewer with accurate card count badge")
	ctx.expect(is_instance_valid(void_tab) and void_tab.text == "VOID (3)" and is_instance_valid(purged_tab) and purged_tab.text == "PURGED (1)",
		"Void/Purged popup toolbar exposes Void and Purged tabs with live counts")

	# Sort by Cost (1 -> 2 -> 4).
	popup.set_sort_mode(1)
	await ctx.get_tree().process_frame
	var popup_cards_node = popup.find_child("Cards", true, false)
	var sorted_names: Array = []
	for child in popup_cards_node.get_children():
		var internal = child.find_child("InternalContainer", true, false)
		if internal and internal.card:
			sorted_names.append(str(internal.card.get_name()))
	ctx.expect(sorted_names == ["Ash Initiate", "Bastion Wall", "Zephyr Scout"],
		"Popup sort control sorts Void cards cleanly by cost")

	# Switch to Purged tab.
	popup._on_zone_tab_pressed("purged")
	await ctx.get_tree().process_frame
	ctx.expect(GS.popup_zone_tab == "purged" and count_lbl.text == "1 CARD",
		"Switching to Purged tab displays the purged card count and list")
	GS.clear_popup()
	popup._zone_viewer_forced_open = false
	await ctx.get_tree().process_frame

	# --- 6. Mobile Autopass Fix ---
	var auto_btn := board._find_board_node("AutoPassButton") as Button
	ctx.expect(is_instance_valid(auto_btn) and auto_btn.visible and auto_btn.text == "AUTO: OFF",
		"On-board AutoPassButton renders and reflects O.smart_pass == false")
	# Simulate mobile touch tap + Godot emulated mouse click right after -> must toggle ONCE (false -> true).
	_send_tap(auto_btn, auto_btn.size * 0.5, 1)
	auto_btn.toggled.emit(false) # Simulated suppressed duplicate signal
	ctx.expect(O.smart_pass == true and auto_btn.text == "AUTO: ON",
		"Mobile touch tap on AutoPassButton toggles Autopass ON without double-toggle")
	# Immediate smart-pass check: because player has no actions in s4, toggling ON schedules auto-pass.
	ctx.expect(board.auto_pass_pending == true,
		"Enabling Autopass mid-turn with empty priority schedules deferred auto-pass immediately")
	# Tap again to turn OFF -> must clear auto_pass_pending immediately so Pass is never stuck disabled.
	_send_tap(auto_btn, auto_btn.size * 0.5, 2)
	ctx.expect(O.smart_pass == false and auto_btn.text == "AUTO: OFF" and board.auto_pass_pending == false,
		"Disabling Autopass via mobile touch tap immediately clears auto_pass_pending")

	# --- 7. Larger Player Hand on Mobile ---
	var desktop_metrics := BoardHudLayout.compute_player_hand_metrics(Vector2(1920, 1080), O.card_height, O.card_aspect_ratio)
	var mobile_metrics := BoardHudLayout.compute_player_hand_metrics(Vector2(844, 390), O.card_height, O.card_aspect_ratio)
	var mobile_960 := BoardHudLayout.compute_player_hand_metrics(Vector2(960, 540), O.card_height, O.card_aspect_ratio)
	ctx.expect(not bool(desktop_metrics["compact"]) and is_equal_approx(float(desktop_metrics["scale_factor"]), 1.0),
		"Desktop 1920x1080 preserves approved 1.0x half-height resting hand")
	ctx.expect(bool(mobile_metrics["compact"]) and float(mobile_metrics["scale_factor"]) >= 1.35 and (mobile_metrics["card_size"] as Vector2).y >= 138.0,
		"Mobile 844x390 scales player hand cards up >= 1.35x (>= 138px tall) for comfortable touch tapping")
	ctx.expect(bool(mobile_960["compact"]) and float(mobile_960["visible_hand_height"]) >= 86.0 and float(mobile_960["visible_hand_height"]) <= 540.0 * 0.25,
		"Mobile 960x540 increases hand fan container height without obstructing the battlefield")

	# --- 3. Interactive Post-Game Summary Modal ---
	var ge = GS.ServerGameMessages.GameEnd.new()
	ge.set_win(true)
	var ru = ge.new_rankUpdate()
	ru.set_ladder(GS.Types.RankLadder.RANK_LADDER_CONSTRUCTED)
	ru.set_oldRating(1240)
	ru.set_newRating(1264)
	ru.set_delta(24)
	ru.set_oldTier("Initiate")
	ru.set_oldDivision("II")
	ru.set_newTier("Initiate")
	ru.set_newDivision("I")
	ru.set_promoted(true)
	RankBadgePanel.store_from_game_end(ge)
	GS.set_meta(RunStateStore.META_LAST_RUN_UPDATE, {"wins": 4, "losses": 1, "status": "ACTIVE"})
	board.show_game_result(true)
	await ctx.get_tree().process_frame
	var result_panel := board._find_board_node("AiVsAiResult") as Control
	var rematch_btn := board._find_board_node("RematchButton") as Button
	var play_next_btn := board._find_board_node("PlayNextButton") as Button
	var menu_btn := board._find_board_node("ReturnToMenuButton") as Button
	var dmg_lbl := board._find_board_node("StatValue_damage") as Label
	var rank_panel := board._find_board_node("RankDeltaPanel") as Control
	var run_panel := board._find_board_node("PostGameRunPanel") as Control
	ctx.expect(is_instance_valid(result_panel) and result_panel.visible and result_panel.mouse_filter == Control.MOUSE_FILTER_STOP,
		"Post-Game Summary modal replaces mouse-inert AiVsAiResult with interactive modal")
	ctx.expect(is_instance_valid(rematch_btn) and rematch_btn.visible and rematch_btn.custom_minimum_size.y >= 48.0 \
		and is_instance_valid(play_next_btn) and play_next_btn.visible \
		and is_instance_valid(menu_btn) and menu_btn.visible,
		"Post-Game Summary renders touch-friendly Rematch, Play Next, and Return to Menu buttons")
	ctx.expect(is_instance_valid(dmg_lbl) and dmg_lbl.text == "4",
		"Post-Game Summary displays tracked damage dealt stat")
	ctx.expect(is_instance_valid(rank_panel) and rank_panel.visible and is_instance_valid(run_panel) and run_panel.visible,
		"Post-Game Summary embeds both RankDeltaPanel and Tournament Run delta when present")

	board.queue_free()
	await ctx.get_tree().process_frame

	# --- 4. Tutorial Completion Badge & Post-Tutorial Onboarding Funnel ---
	var tmp_cfg := "user://test_board_ux_tutorial_progress.cfg"
	var prog := TutorialProgress.new(tmp_cfg)
	prog.reset_progress()

	var main_menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.add_child(main_menu)
	await ctx.get_tree().process_frame
	main_menu.refresh_tutorial_badge(tmp_cfg)
	var badge := main_menu.find_child("TutorialBadgeLabel", true, false) as Label
	ctx.expect(is_instance_valid(badge) and badge.text == "START HERE",
		"MainMenu shows 'START HERE' tutorial badge before completion")
	prog.mark_chapter_completed("tutorial.ch1_basics")
	prog.mark_chapter_completed("tutorial.ch2_resources")
	main_menu.refresh_tutorial_badge(tmp_cfg)
	ctx.expect(badge.text == "2 / 7 DONE",
		"MainMenu shows chapter progress on Tutorial badge while in progress")
	prog.mark_tutorial_completed()
	main_menu.refresh_tutorial_badge(tmp_cfg)
	ctx.expect(badge.text == "COMPLETE ✓",
		"MainMenu shows 'COMPLETE ✓' badge after tutorial completion")
	main_menu.queue_free()
	await ctx.get_tree().process_frame

	var tutorial = load("res://src/Tutorial/Tutorial.tscn").instantiate()
	tutorial.test_offline_harness = true
	tutorial.progress_config_path = tmp_cfg
	ctx.add_child(tutorial)
	await ctx.get_tree().process_frame
	var upd = GS.ServerGameMessages.TutorialStateUpdate.new()
	upd.set_scenarioId("tutorial.ch7_skirmish")
	upd.set_chapterIndex(7)
	upd.set_chapterTotal(7)
	upd.set_chapterTitle("Graduation Skirmish")
	upd.set_stepIndex(1)
	upd.set_stepTotal(1)
	upd.set_promptTitle("Graduation Complete")
	upd.set_promptBody("Well done!")
	upd.set_chapterComplete(true)
	upd.set_tutorialComplete(true)
	tutorial.apply_tutorial_update(upd)
	await ctx.get_tree().process_frame
	var comp_overlay := tutorial.find_child("TutorialCompletionOverlay", true, false) as Control
	var ai_cta := tutorial.find_child("OnboardingPlayAiButton", true, false) as Button
	var deck_cta := tutorial.find_child("OnboardingDeckBuilderButton", true, false) as Button
	var ranked_cta := tutorial.find_child("OnboardingTryRankedButton", true, false) as Button
	ctx.expect(is_instance_valid(comp_overlay) and comp_overlay.visible,
		"Tutorial opens guided onboarding modal when tutorialComplete is true")
	ctx.expect(is_instance_valid(ai_cta) and is_instance_valid(deck_cta) and is_instance_valid(ranked_cta),
		"Post-tutorial onboarding modal renders Play vs AI, Open Deck Builder, and Try Ranked CTAs")
	tutorial.queue_free()
	await ctx.get_tree().process_frame

	if FileAccess.file_exists(tmp_cfg):
		DirAccess.remove_absolute(ProjectSettings.globalize_path(tmp_cfg))

	RankBadgePanel.clear_last_rank_update()
	GS.set_meta(RunStateStore.META_LAST_RUN_UPDATE, {})
	O.set_smart_pass(saved_smart_pass, false)
	O.set_animation_speed(saved_anim_speed, false)
	TouchInput.reset_state()
	SS.clear_selection_data()
	GS.clear_popup()
