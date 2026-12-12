extends RefCounted
## Builds and updates the interactive Dark Low Fantasy Post-Match Summary modal
## inside GameBoard's AiVsAiResultLayer (OMEN-BOARD-UX-001).
## Preserves AiVsAiResult, AiVsAiResultText, and RankDeltaPanel node names for
## full backward compatibility with existing board/rank/social tests.

const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const MODAL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const TITLE_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")

static func ensure_modal(board: Node) -> Dictionary:
	var result_layer := board.find_child("AiVsAiResultLayer", true, false)
	var result_panel := board.find_child("AiVsAiResult", true, false) as PanelContainer
	var result_text := board.find_child("AiVsAiResultText", true, false) as Label
	if not is_instance_valid(result_layer) or not is_instance_valid(result_panel) or not is_instance_valid(result_text):
		return {}
	if result_panel.has_meta("_omen_post_game_refs"):
		return result_panel.get_meta("_omen_post_game_refs")

	result_layer.layer = 90

	var scrim := ColorRect.new()
	scrim.name = "PostGameScrim"
	scrim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	scrim.color = Color(0.015, 0.018, 0.022, 0.78)
	scrim.mouse_filter = Control.MOUSE_FILTER_STOP
	scrim.visible = result_panel.visible
	result_layer.add_child(scrim)
	result_layer.move_child(scrim, 0)

	result_panel.mouse_filter = Control.MOUSE_FILTER_STOP
	result_panel.theme = O.get_active_theme()
	result_panel.add_theme_stylebox_override("panel", MODAL_STYLE)

	var margin := MarginContainer.new()
	margin.name = "PostGameMargin"
	margin.add_theme_constant_override("margin_left", 28)
	margin.add_theme_constant_override("margin_top", 22)
	margin.add_theme_constant_override("margin_right", 28)
	margin.add_theme_constant_override("margin_bottom", 22)
	if result_text.get_parent() == result_panel:
		result_panel.remove_child(result_text)
	result_panel.add_child(margin)

	var root_vbox := VBoxContainer.new()
	root_vbox.name = "PostGameVBox"
	root_vbox.add_theme_constant_override("separation", 16)
	margin.add_child(root_vbox)

	# Outcome header (reuses AiVsAiResultText for compatibility).
	result_text.custom_minimum_size = Vector2(540.0, 56.0)
	result_text.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	result_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	result_text.add_theme_font_override("font", TITLE_FONT)
	result_text.add_theme_font_size_override("font_size", 36)
	root_vbox.add_child(result_text)

	var subtitle := Label.new()
	subtitle.name = "PostGameSubtitle"
	subtitle.text = ""
	subtitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	subtitle.add_theme_font_override("font", BODY_FONT)
	subtitle.add_theme_font_size_override("font_size", 16)
	subtitle.add_theme_color_override("font_color", Color("#B6B9B7"))
	root_vbox.add_child(subtitle)

	# Stats grid (4 crisp inset cards).
	var stats_row := HBoxContainer.new()
	stats_row.name = "PostGameStatsRow"
	stats_row.alignment = BoxContainer.ALIGNMENT_CENTER
	stats_row.add_theme_constant_override("separation", 12)
	root_vbox.add_child(stats_row)

	var stat_values := {}
	for spec in [
		["turns", "TURNS"],
		["damage", "DAMAGE DEALT"],
		["cards", "CARDS PLAYED"],
		["life", "FINAL LIFE"],
	]:
		var tile := PanelContainer.new()
		tile.name = "StatTile_" + spec[0]
		tile.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tile.custom_minimum_size = Vector2(128.0, 74.0)
		tile.add_theme_stylebox_override("panel", INSET_STYLE)
		var tv := VBoxContainer.new()
		tv.alignment = BoxContainer.ALIGNMENT_CENTER
		tv.add_theme_constant_override("separation", 2)
		tile.add_child(tv)
		var k_lbl := Label.new()
		k_lbl.text = spec[1]
		k_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		k_lbl.add_theme_font_override("font", NAV_FONT)
		k_lbl.add_theme_font_size_override("font_size", 13)
		k_lbl.add_theme_color_override("font_color", Color("#A9AAA5"))
		tv.add_child(k_lbl)
		var v_lbl := Label.new()
		v_lbl.name = "StatValue_" + spec[0]
		v_lbl.text = "0"
		v_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		v_lbl.add_theme_font_override("font", TITLE_FONT)
		v_lbl.add_theme_font_size_override("font_size", 26)
		v_lbl.add_theme_color_override("font_color", Color("#F3DFA8"))
		tv.add_child(v_lbl)
		stats_row.add_child(tile)
		stat_values[spec[0]] = v_lbl

	# Slot for embedded RankDeltaPanel (created lazily by GameBoard._update_rank_delta_overlay).
	var rank_slot := VBoxContainer.new()
	rank_slot.name = "PostGameRankSlot"
	rank_slot.add_theme_constant_override("separation", 8)
	root_vbox.add_child(rank_slot)

	# Tournament Run delta box (visible only when a run update is present).
	var run_panel := PanelContainer.new()
	run_panel.name = "PostGameRunPanel"
	run_panel.visible = false
	run_panel.add_theme_stylebox_override("panel", INSET_STYLE)
	var run_label := Label.new()
	run_label.name = "PostGameRunLabel"
	run_label.custom_minimum_size = Vector2(540.0, 28.0)
	run_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	run_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	run_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	run_label.add_theme_font_override("font", NAV_FONT)
	run_label.add_theme_font_size_override("font_size", 19)
	run_label.add_theme_color_override("font_color", Color("#E6BC5A"))
	run_panel.add_child(run_label)
	root_vbox.add_child(run_panel)

	# Touch-friendly action buttons.
	var actions_row := HBoxContainer.new()
	actions_row.name = "PostGameActionsRow"
	actions_row.alignment = BoxContainer.ALIGNMENT_CENTER
	actions_row.add_theme_constant_override("separation", 12)
	root_vbox.add_child(actions_row)

	var rematch_btn := Button.new()
	rematch_btn.name = "RematchButton"
	rematch_btn.text = "REMATCH"
	rematch_btn.theme_type_variation = &"PrimaryButton"
	rematch_btn.custom_minimum_size = Vector2(168.0, 52.0)
	rematch_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	rematch_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	rematch_btn.add_theme_font_override("font", NAV_FONT)
	rematch_btn.add_theme_font_size_override("font_size", 19)
	actions_row.add_child(rematch_btn)

	var play_next_btn := Button.new()
	play_next_btn.name = "PlayNextButton"
	play_next_btn.text = "PLAY NEXT"
	play_next_btn.custom_minimum_size = Vector2(168.0, 52.0)
	play_next_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	play_next_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	play_next_btn.add_theme_font_override("font", NAV_FONT)
	play_next_btn.add_theme_font_size_override("font_size", 19)
	actions_row.add_child(play_next_btn)

	var menu_btn := Button.new()
	menu_btn.name = "ReturnToMenuButton"
	menu_btn.text = "RETURN TO MENU"
	menu_btn.theme_type_variation = &"GhostButton"
	menu_btn.custom_minimum_size = Vector2(178.0, 52.0)
	menu_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	menu_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	menu_btn.add_theme_font_override("font", NAV_FONT)
	menu_btn.add_theme_font_size_override("font_size", 19)
	actions_row.add_child(menu_btn)

	rematch_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		if is_instance_valid(board) and board.has_method("_on_post_game_rematch"):
			board.call("_on_post_game_rematch")
	)
	play_next_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		if is_instance_valid(board) and board.has_method("_on_post_game_play_next"):
			board.call("_on_post_game_play_next")
	)
	menu_btn.pressed.connect(func():
		SFX.play(&"ui_cancel")
		if is_instance_valid(board) and board.has_method("_on_post_game_return_to_menu"):
			board.call("_on_post_game_return_to_menu")
	)

	result_panel.visibility_changed.connect(func():
		if is_instance_valid(scrim):
			scrim.visible = result_panel.visible
	)

	var refs := {
		"scrim": scrim,
		"panel": result_panel,
		"title": result_text,
		"subtitle": subtitle,
		"stats": stat_values,
		"rank_slot": rank_slot,
		"run_panel": run_panel,
		"run_label": run_label,
		"rematch_button": rematch_btn,
		"play_next_button": play_next_btn,
		"menu_button": menu_btn,
	}
	result_panel.set_meta("_omen_post_game_refs", refs)
	layout(board, refs)
	return refs

static func layout(board: Node, refs: Dictionary) -> void:
	var panel := refs.get("panel") as Control
	if not is_instance_valid(panel) or not is_instance_valid(board):
		return
	var vp: Vector2 = board.get_viewport_rect().size
	if vp.x <= 1.0 or vp.y <= 1.0:
		vp = Vector2(1920.0, 1080.0)
	var safe := TouchInput.get_safe_insets(board.get_viewport())
	var usable_w := maxf(320.0, vp.x - float(safe["left"]) - float(safe["right"]) - 32.0)
	var usable_h := maxf(260.0, vp.y - float(safe["top"]) - float(safe["bottom"]) - 32.0)
	var target_w := minf(usable_w, 720.0)
	panel.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	panel.grow_horizontal = Control.GROW_DIRECTION_END
	panel.grow_vertical = Control.GROW_DIRECTION_END
	panel.custom_minimum_size = Vector2(target_w, 0.0)
	panel.size = Vector2(target_w, 0.0)
	var desired_h := clampf(panel.get_combined_minimum_size().y + 12.0, 320.0, minf(usable_h, 600.0))
	var target_h := minf(usable_h, desired_h)
	panel.size = Vector2(target_w, target_h)
	panel.position = Vector2(
		float(safe["left"]) + (vp.x - float(safe["left"]) - float(safe["right"]) - target_w) * 0.5,
		float(safe["top"]) + (vp.y - float(safe["top"]) - float(safe["bottom"]) - target_h) * 0.5
	)

static func populate(board: Node, state, won: bool, is_spec: bool, summary: Dictionary, run_update: Dictionary) -> Dictionary:
	var refs := ensure_modal(board)
	if refs.is_empty():
		return refs
	var title := refs["title"] as Label
	var subtitle := refs["subtitle"] as Label
	var stats: Dictionary = refs["stats"]
	var run_panel := refs["run_panel"] as Control
	var run_label := refs["run_label"] as Label
	var rematch_btn := refs["rematch_button"] as Button
	var play_next_btn := refs["play_next_button"] as Button

	title.text = preload("res://src/GameBoard/BoardResultText.gd").format_result(state, won, is_spec)
	if is_spec:
		title.add_theme_color_override("font_color", Color("#E6BC5A"))
	elif won:
		title.add_theme_color_override("font_color", Color("#F3DFA8"))
	else:
		title.add_theme_color_override("font_color", Color("#E07870"))

	var p_name := str(state.get_player().get_username()) if state != null and state.get_player() != null else "You"
	var o_name := str(state.get_opponent().get_username()) if state != null and state.get_opponent() != null else "Opponent"
	subtitle.text = "%s vs %s" % [p_name, o_name]

	var p_hp := int(state.get_player().get_health()) if state != null and state.get_player() != null else 0
	var o_hp := int(state.get_opponent().get_health()) if state != null and state.get_opponent() != null else 0
	(stats["turns"] as Label).text = str(maxi(1, int(summary.get("turns", 1))))
	(stats["damage"] as Label).text = str(maxi(0, int(summary.get("player_damage_dealt", 0))))
	(stats["cards"] as Label).text = str(maxi(0, int(summary.get("player_cards_played", 0))))
	(stats["life"] as Label).text = "%d – %d" % [p_hp, o_hp]

	if not run_update.is_empty():
		run_panel.visible = true
		run_label.text = "TOURNAMENT RUN  ·  %dW – %dL  (%s)" % [
			int(run_update.get("wins", 0)),
			int(run_update.get("losses", 0)),
			str(run_update.get("status", "ACTIVE")).to_upper(),
		]
	else:
		run_panel.visible = false

	rematch_btn.visible = not is_spec
	if is_spec:
		play_next_btn.text = "LEAVE SPECTATE"
	elif not run_update.is_empty():
		play_next_btn.text = "NEXT RUN MATCH"
	else:
		play_next_btn.text = "PLAY NEXT"

	var panel := refs["panel"] as Control
	var scrim := refs["scrim"] as Control
	panel.visible = true
	scrim.visible = true
	layout(board, refs)
	MotionTokens.animate_modal_open(board, scrim, panel, 0.22)
	return refs
