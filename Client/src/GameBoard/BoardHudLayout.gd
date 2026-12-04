extends RefCounted
## Viewport-relative HUD geometry; scene ownership remains with GameBoard.

static func apply(viewport_size: Vector2, controls: Dictionary, card_height: float):
	controls.phase_backdrop.size = viewport_size
	var front_width = 372.0
	var front_height = 120.0
	var front_scale = minf(1.0, viewport_size.x / 1920.0)
	var deck_scale = 0.4
	var deck_size = Vector2(400, 280)
	var deck_width = deck_size.x * deck_scale
	var deck_height = deck_size.y * deck_scale
	var deck_x = viewport_size.x - deck_width - 32
	var front_x = viewport_size.x - front_width * front_scale - 8.0
	var hand_edge_height = viewport_size.y * card_height * 0.5
	if is_instance_valid(controls.opponent_layout_row):
		controls.opponent_layout_row.custom_minimum_size.y = hand_edge_height
	if is_instance_valid(controls.player_layout_row):
		controls.player_layout_row.custom_minimum_size.y = hand_edge_height
	if is_instance_valid(controls.battle_right_spacer):
		controls.battle_right_spacer.custom_minimum_size.x = maxf(0.0, viewport_size.x - front_x)
	var opponent_deck_y = 4.0
	var opponent_info_y = opponent_deck_y + deck_height + 8
	var player_deck_y = viewport_size.y - deck_height - 4
	var player_info_y = player_deck_y - front_height * front_scale - 8
	place(controls.opponent_front,
		Vector2(front_x, opponent_info_y), Vector2(front_width, front_height), front_scale)
	place(controls.player_front,
		Vector2(front_x, player_info_y), Vector2(front_width, front_height), front_scale)
	var action_height = 48.0
	var action_y = player_info_y - (action_height + 8.0) * front_scale
	place(controls.action_buttons,
		Vector2(front_x, action_y), Vector2(front_width, action_height), front_scale)
	var message_y = action_y - (64.0 + 8.0) * front_scale
	if is_instance_valid(controls.selection_message_panel):
		place(controls.selection_message_panel,
			Vector2(front_x, message_y), Vector2(front_width, 64.0), front_scale)
	if is_instance_valid(controls.stack_container):
		var stack_width = controls.stack_container.custom_minimum_size.x
		var info_column_width = front_width * front_scale
		var stack_x = front_x + (info_column_width - stack_width) * 0.5
		var stack_y = opponent_info_y + (front_height + 8.0) * front_scale
		var stack_bottom = message_y - 8.0 * front_scale
		place(controls.stack_container,
			Vector2(stack_x, stack_y), Vector2(stack_width, maxf(0.0, stack_bottom - stack_y)))
	if is_instance_valid(controls.phase_indicator):
		var phase_width = minf(1080.0, maxf(0.0, front_x - 86.0))
		var phase_size = Vector2(phase_width, 46.0)
		var phase_x = minf((front_x - phase_width) * 0.5, front_x - phase_width - 62.0)
		var phase_y = (viewport_size.y - phase_size.y) * 0.5
		place(controls.phase_indicator,
			Vector2(phase_x, phase_y),
			phase_size)
		place(controls.turn_direction_frame,
			Vector2(phase_x + phase_width + 8.0, phase_y), Vector2(46, 46))
		for label in controls.phase_step_labels:
			label.add_theme_font_size_override("font_size", 16 if phase_width >= 780.0 else 13)
	var opponent_hand_width = viewport_size.x * 0.76
	var opponent_card_height = viewport_size.y * card_height
	var opponent_visible_height = opponent_card_height * 0.5
	place(controls.opponent_hand_mask,
		Vector2(0, 0),
		Vector2(opponent_hand_width, opponent_visible_height))
	place(controls.opponent_hand, Vector2(0, -opponent_visible_height),
		Vector2(opponent_hand_width, opponent_card_height))
	place(controls.opponent_deck_area,
		Vector2(deck_x, opponent_deck_y), deck_size, deck_scale)
	place(controls.player_deck_area,
		Vector2(deck_x, player_deck_y), deck_size, deck_scale)
	var hand_width = viewport_size.x * 0.76
	# Intentional half-height resting hand; do not treat partial card visibility as clipping defect.
	var hand_height = viewport_size.y * card_height * 0.5
	place(controls.player_hand,
		Vector2(0, viewport_size.y - hand_height),
		Vector2(hand_width, hand_height))

static func place(control: Control, position: Vector2, size: Vector2,
			control_scale: float = 1.0):
	if not is_instance_valid(control):
		return
	control.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	control.position = position
	control.size = size
	control.scale = Vector2.ONE * control_scale

