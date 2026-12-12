extends RefCounted
## Viewport-relative HUD geometry; scene ownership remains with GameBoard.

const MOBILE_WIDTH_BREAKPOINT := 1024.0
const MOBILE_HEIGHT_BREAKPOINT := 600.0

static func is_compact_mobile_viewport(viewport_size: Vector2, physical_size: Vector2 = Vector2.ZERO) -> bool:
	var eff_w := minf(viewport_size.x, physical_size.x) if physical_size.x > 1.0 else viewport_size.x
	var eff_h := minf(viewport_size.y, physical_size.y) if physical_size.y > 1.0 else viewport_size.y
	return eff_w < MOBILE_WIDTH_BREAKPOINT or eff_h < MOBILE_HEIGHT_BREAKPOINT

static func compute_player_hand_metrics(viewport_size: Vector2, base_card_height: float, aspect_ratio: float = 2.5 / 3.5, physical_size: Vector2 = Vector2.ZERO) -> Dictionary:
	var base_h := maxf(64.0, viewport_size.y * base_card_height)
	var base_w := base_h * aspect_ratio
	if not is_compact_mobile_viewport(viewport_size, physical_size):
		return {
			"compact": false,
			"card_size": Vector2(base_w, base_h),
			"visible_hand_height": base_h * 0.5,
			"scale_factor": 1.0,
		}
	# Scale up local player hand on compact/mobile viewports so cards and touch
	# hitboxes stay comfortably readable and tappable without obstructing play.
	var mobile_card_h := clampf(viewport_size.y * 0.30, 138.0, 324.0)
	mobile_card_h = maxf(mobile_card_h, base_h * 1.42)
	var mobile_card_w := mobile_card_h * aspect_ratio
	var visible_h := clampf(mobile_card_h * 0.62, 86.0, viewport_size.y * 0.24)
	return {
		"compact": true,
		"card_size": Vector2(mobile_card_w, mobile_card_h),
		"visible_hand_height": visible_h,
		"scale_factor": mobile_card_h / maxf(1.0, base_h),
	}

static func apply(viewport_size: Vector2, controls: Dictionary, card_height: float, safe_insets: Dictionary = {}, physical_size: Vector2 = Vector2.ZERO):
	controls.phase_backdrop.size = viewport_size
	var safe_left := float(safe_insets.get("left", 0.0))
	var safe_top := float(safe_insets.get("top", 0.0))
	var safe_right := float(safe_insets.get("right", 0.0))
	var safe_bottom := float(safe_insets.get("bottom", 0.0))
	var has_safe := safe_left > 0.0 or safe_top > 0.0 or safe_right > 0.0 or safe_bottom > 0.0
	var compact_mobile := is_compact_mobile_viewport(viewport_size, physical_size)
	var hand_metrics := compute_player_hand_metrics(viewport_size, card_height, 2.5 / 3.5, physical_size)
	var player_hand_height: float = float(hand_metrics["visible_hand_height"])

	var front_width = 372.0
	var front_height = 120.0
	var front_scale = minf(1.0, (viewport_size.x - safe_left - safe_right) / 1920.0) if has_safe else minf(1.0, viewport_size.x / 1920.0)
	var deck_scale = 0.4
	var deck_size = Vector2(400, 280)
	var deck_width = deck_size.x * deck_scale
	var deck_height = deck_size.y * deck_scale
	var deck_x = viewport_size.x - safe_right - deck_width - 32.0
	var front_x = viewport_size.x - safe_right - front_width * front_scale - 8.0
	var opp_hand_edge_height = viewport_size.y * card_height * 0.5
	if is_instance_valid(controls.opponent_layout_row):
		controls.opponent_layout_row.custom_minimum_size.y = opp_hand_edge_height + safe_top
	if is_instance_valid(controls.player_layout_row):
		controls.player_layout_row.custom_minimum_size.y = player_hand_height + safe_bottom
	if controls.has("battle_left_spacer") and is_instance_valid(controls.battle_left_spacer):
		controls.battle_left_spacer.custom_minimum_size.x = safe_left
	if is_instance_valid(controls.battle_right_spacer):
		controls.battle_right_spacer.custom_minimum_size.x = maxf(0.0, viewport_size.x - front_x)
	var opponent_deck_y = safe_top + 4.0
	var opponent_info_y = opponent_deck_y + deck_height + 8.0
	var player_deck_y = viewport_size.y - safe_bottom - deck_height - 4.0
	var player_info_y = player_deck_y - front_height * front_scale - 8.0
	place(controls.opponent_front,
		Vector2(front_x, opponent_info_y), Vector2(front_width, front_height), front_scale)
	place(controls.player_front,
		Vector2(front_x, player_info_y), Vector2(front_width, front_height), front_scale)
	if controls.has("options_button") and is_instance_valid(controls.options_button):
		var options_width := minf(112.0, maxf(88.0, (deck_x - front_x - 12.0) / maxf(0.5, front_scale)))
		place(controls.options_button,
			Vector2(front_x, opponent_deck_y + 4.0), Vector2(options_width, 46.0), front_scale)
		if controls.has("action_log_button") and is_instance_valid(controls.action_log_button):
			place(controls.action_log_button,
				Vector2(front_x, opponent_deck_y + 4.0 + (46.0 + 6.0) * front_scale),
				Vector2(options_width, 46.0), front_scale)
	var action_height = 48.0
	var action_scale = maxf(front_scale, 44.0 / action_height) if compact_mobile else front_scale
	var action_w = maxf(front_width * front_scale / action_scale, 232.0) if compact_mobile else front_width
	var action_x = viewport_size.x - safe_right - action_w * action_scale - 8.0 if compact_mobile else front_x
	var action_y = player_info_y - (action_height + 8.0) * action_scale
	place(controls.action_buttons,
		Vector2(action_x, action_y), Vector2(action_w, action_height), action_scale)
	var phase_y = safe_top + (viewport_size.y - safe_top - safe_bottom - 48.0) * 0.5
	var phase_x = safe_left + 16.0
	var phase_width = 180.0
	if is_instance_valid(controls.phase_indicator):
		var phase_size = Vector2(phase_width, 48.0)
		phase_y = safe_top + (viewport_size.y - safe_top - safe_bottom - phase_size.y) * 0.5
		place(controls.phase_indicator,
			Vector2(phase_x, phase_y),
			phase_size)
		place(controls.turn_direction_frame,
			Vector2(phase_x + phase_width + 8.0, phase_y), Vector2(48, 48))
		for label in controls.phase_step_labels:
			label.add_theme_font_size_override("font_size", 17)
	if is_instance_valid(controls.selection_message_panel):
		var msg_width: float = minf(340.0, maxf(200.0, float(front_x) - safe_left - 32.0))
		var msg_y: float = float(phase_y) + 56.0
		var max_msg_h: float = maxf(36.0, viewport_size.y - safe_bottom - float(player_hand_height) - msg_y - 12.0)
		controls.selection_message_panel.set_meta("_omen_max_width", msg_width)
		controls.selection_message_panel.set_meta("_omen_max_height", max_msg_h)
		var sel_label: Node = controls.selection_message_panel.find_child("SelectionText", true, false)
		var fit_h: float = 40.0
		if is_instance_valid(sel_label) and sel_label.has_method("compute_fit_height"):
			fit_h = float(sel_label.compute_fit_height(msg_width, max_msg_h))
		place(controls.selection_message_panel,
			Vector2(phase_x, msg_y), Vector2(msg_width, fit_h), 1.0)
	if is_instance_valid(controls.stack_container):
		var stack_width = controls.stack_container.custom_minimum_size.x
		var info_column_width = front_width * front_scale
		var stack_x = front_x + (info_column_width - stack_width) * 0.5
		var stack_y = opponent_info_y + (front_height + 8.0) * front_scale
		var stack_bottom = action_y - 8.0 * action_scale
		place(controls.stack_container,
			Vector2(stack_x, stack_y), Vector2(stack_width, maxf(0.0, stack_bottom - stack_y)))
	var opponent_hand_width = minf(viewport_size.x * 0.76, maxf(0.0, front_x - safe_left - 8.0)) if has_safe else viewport_size.x * 0.76
	var opponent_card_height = viewport_size.y * card_height
	var opponent_visible_height = opponent_card_height * 0.5
	place(controls.opponent_hand_mask,
		Vector2(safe_left, safe_top),
		Vector2(opponent_hand_width, opponent_visible_height))
	place(controls.opponent_hand, Vector2(0, -opponent_visible_height),
		Vector2(opponent_hand_width, opponent_card_height))
	place(controls.opponent_deck_area,
		Vector2(deck_x, opponent_deck_y), deck_size, deck_scale)
	place(controls.player_deck_area,
		Vector2(deck_x, player_deck_y), deck_size, deck_scale)
	var hand_width = minf(viewport_size.x * 0.76, maxf(0.0, front_x - safe_left - 8.0)) if (has_safe or compact_mobile) else viewport_size.x * 0.76
	# Desktop preserves approved half-height resting hand; compact/mobile scales up for touch readability.
	var hand_height = player_hand_height
	place(controls.player_hand,
		Vector2(safe_left, viewport_size.y - safe_bottom - hand_height),
		Vector2(hand_width, hand_height))
	if controls.has("action_log_drawer") and is_instance_valid(controls.action_log_drawer):
		var drawer_top: float = maxf(float(opponent_info_y), safe_top + float(opponent_visible_height) + 8.0)
		var drawer_bottom: float = float(phase_y) - 8.0
		var drawer_width: float = minf(336.0, maxf(240.0, float(front_x) - safe_left - 24.0))
		var drawer_x: float = float(front_x) - drawer_width - 10.0
		var drawer_height: float = maxf(140.0, drawer_bottom - drawer_top)
		place(controls.action_log_drawer, Vector2(drawer_x, drawer_top), Vector2(drawer_width, drawer_height))
	if controls.has("series_pill") and is_instance_valid(controls.series_pill):
		var pill_w := 204.0
		var pill_h := 40.0
		var pill_y := maxf(safe_top + opponent_visible_height + 8.0, phase_y - pill_h - 10.0)
		place(controls.series_pill, Vector2(phase_x, pill_y), Vector2(pill_w, pill_h))
	var emote_btn_width := minf(142.0, maxf(96.0, (deck_x - front_x - 12.0) / maxf(0.5, front_scale)))
	if controls.has("emote_button") and is_instance_valid(controls.emote_button):
		place(controls.emote_button,
			Vector2(front_x, player_deck_y + 4.0), Vector2(emote_btn_width, 46.0), front_scale)
	if controls.has("mute_emotes_button") and is_instance_valid(controls.mute_emotes_button):
		place(controls.mute_emotes_button,
			Vector2(front_x, player_deck_y + 4.0 + (46.0 + 6.0) * front_scale),
			Vector2(emote_btn_width, 46.0), front_scale)
	if controls.has("emote_overlay") and is_instance_valid(controls.emote_overlay) and controls.emote_overlay.has_method("layout_in_board"):
		var opp_anchor_x: float = float(front_x)
		if controls.has("action_log_drawer") and is_instance_valid(controls.action_log_drawer) and controls.action_log_drawer.visible:
			opp_anchor_x = minf(opp_anchor_x, controls.action_log_drawer.position.x)
		controls.emote_overlay.layout_in_board(
			viewport_size, front_x, opponent_info_y, player_info_y, front_height, front_scale, hand_height, safe_insets, opp_anchor_x)
	if controls.has("spectator_hud_pill") and is_instance_valid(controls.spectator_hud_pill):
		var pill_y: float = safe_top + opponent_visible_height + 6.0
		var max_pill_w: float = maxf(260.0, float(front_x) - safe_left - 24.0)
		var pill_min: Vector2 = controls.spectator_hud_pill.get_combined_minimum_size()
		var pill_w: float = minf(max_pill_w, maxf(360.0, pill_min.x + 12.0))
		place(controls.spectator_hud_pill, Vector2(safe_left + 14.0, pill_y), Vector2(pill_w, 44.0))
	if controls.has("spectator_sideboard_banner") and is_instance_valid(controls.spectator_sideboard_banner):
		var banner_w: float = minf(560.0, maxf(300.0, float(front_x) - safe_left - 32.0))
		var banner_h: float = 72.0
		var banner_x: float = safe_left + maxf(16.0, (float(front_x) - safe_left - banner_w) * 0.5)
		var banner_y: float = maxf(safe_top + opponent_visible_height + 58.0, phase_y - banner_h - 14.0)
		place(controls.spectator_sideboard_banner, Vector2(banner_x, banner_y), Vector2(banner_w, banner_h))

static func place(control: Control, position: Vector2, size: Vector2,
			control_scale: float = 1.0):
	if not is_instance_valid(control):
		return
	control.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	control.position = position
	control.size = size
	control.scale = Vector2.ONE * control_scale
