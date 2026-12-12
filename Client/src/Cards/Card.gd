extends Control

class_name Card
# Interactive card surface. The same script handles hand, battlefield, and
# discard contexts; the owning zone controls card size and presentation.
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const BORDER_READY := Color("#5CF6FF")
const BORDER_ATTACK := Color("#FF5A4E")
const BORDER_BLOCK := Color("#6BB8FF")
const BORDER_SELECTED := Color("#FFE77A")
const DROP_PLAY_IDLE := Color(0.84, 0.68, 0.35, 0.16)
const DROP_PLAY_ACTIVE := Color(0.84, 0.68, 0.35, 0.34)
const DROP_PLAY_BORDER := Color("#D6AE58")
const DROP_STUDY_IDLE := Color(0.41, 0.85, 0.90, 0.18)
const DROP_STUDY_ACTIVE := Color(0.41, 0.85, 0.90, 0.38)
const DROP_STUDY_BORDER := Color("#68d8e6")
var _glow_clock := 0.0
var card
var initial_size
var blocking = false
var blocked = false
var display = false
var hover = false
var _hover_lift
var _deferred_hover_exit = false
var _disable_hover_lift := false
var _in_player_hand := false
var _in_discard_pile := false
var _was_attacking := false
var _drag_source: WeakRef
var _drag_source_modulate := Color.WHITE

var _touch_index := -1
var _touch_start_global := Vector2.ZERO
var _touch_current_global := Vector2.ZERO
var _touch_elapsed := 0.0
var _touch_long_pressed := false
var _touch_dragging := false
var _touch_block_dragging := false
var _touch_scroll_yielded := false
var _touch_press_visual := false
var _touch_ring: CanvasLayer
var _touch_drag_layer: CanvasLayer
var _touch_drag_preview: Control
var _touch_drop_feedback: Control
var _touch_drag_hint_label: Label
var _touch_block_arrow: Node2D
var _touch_drop_zone := ""

func _ready():
	_in_player_hand = find_parent("PlayerHand") != null
	_in_discard_pile = find_parent("PlayerDiscard") != null or find_parent("OpponentDiscard") != null
	var in_play = find_parent("PlayerUnitArea") != null or find_parent("OpponentUnitArea") != null \
		or find_parent("PlayerAssetArea") != null or find_parent("OpponentAssetArea") != null
	_disable_hover_lift = _in_discard_pile or in_play or find_parent("OpponentHand") != null \
		or get_parent().has_method("_end_hover")
	if _in_discard_pile:
		var card_root = get_parent()
		if card_root is Control:
			card_root.mouse_filter = Control.MOUSE_FILTER_PASS
		_set_mouse_filter_pass_through(self)
	_hover_lift = preload("res://src/Cards/HoverLift.gd").new(self)
	if is_instance_valid(O) and O.has_signal("settings_changed") and not O.settings_changed.is_connected(_on_options_settings_changed):
		O.settings_changed.connect(_on_options_settings_changed)

func _exit_tree():
	if is_instance_valid(O) and O.has_signal("settings_changed") and O.settings_changed.is_connected(_on_options_settings_changed):
		O.settings_changed.disconnect(_on_options_settings_changed)
	_cancel_touch_gesture()
	if is_instance_valid(_touch_ring):
		_touch_ring.queue_free()
		_touch_ring = null

func _on_options_settings_changed() -> void:
	if card != null:
		CS.apply_textless_presentation(self, card)

func _set_mouse_filter_pass_through(node):
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_PASS
	for child in node.get_children():
		_set_mouse_filter_pass_through(child)

func get_hover_offset():
	return _hover_lift.offset() if _hover_lift != null else Vector2.ZERO

func _hide_drag_source():
	if find_parent("PlayerHand") == null:
		return
	var view = get_parent()
	_drag_source = weakref(view)
	_drag_source_modulate = view.modulate
	view.modulate = Color(view.modulate, 0.0)

func restore_drag_visual():
	if _drag_source != null:
		var view = _drag_source.get_ref()
		if is_instance_valid(view):
			view.modulate = _drag_source_modulate
	_drag_source = null
	_cleanup_touch_drag_overlay()
	if _touch_dragging:
		_touch_dragging = false
		TouchInput.set_touch_drag_active(false)

signal draw_target_arrows(block: bool)
signal remove_target_arrows(block: bool)

func setup(card=null, square=false):
	# Reset hover movement when combat moves a card into or out of attacking.
	var attacking_now: bool = card != null and card.get_combat() != null and not card.get_combat().get_attackTarget().is_empty()
	if attacking_now != _was_attacking:
		hover = false
		_deferred_hover_exit = false
		if _hover_lift != null:
			_hover_lift.reset()
	_was_attacking = attacking_now
	CS.setup_card(self, card)
	_style_keyword_value_pills()

func _style_keyword_value_pills() -> void:
	var card_image := find_child("CardImage", true, false) as Control
	if not is_instance_valid(card_image):
		return
	var column := card_image.get_node_or_null("CardPropertyIcons") as Control
	if not is_instance_valid(column):
		return
	for child in column.get_children():
		if child is Label and child.name.ends_with("Value"):
			var pill := StyleBoxFlat.new()
			pill.bg_color = Color(0.055, 0.067, 0.078, 0.84)
			pill.border_color = Color(0.45, 0.50, 0.54, 0.72)
			pill.set_border_width_all(1)
			pill.set_corner_radius_all(4)
			pill.content_margin_left = 3.0
			pill.content_margin_right = 3.0
			pill.content_margin_top = 1.0
			pill.content_margin_bottom = 1.0
			child.add_theme_stylebox_override("normal", pill)

func get_border_color():
	# Borders communicate legal choices and combat state from the current snapshot.
	if card:
		if SS.is_selecting():
			match GS.gameState.get_phase():
				GS.Types.Phase.ATTACK:
					if SS.selected_single.has(card.get_id()):
						return BORDER_ATTACK
					elif card.get_canAttack():
						return BORDER_READY

				GS.Types.Phase.BLOCK:
					if blocking:
						return BORDER_BLOCK
					elif blocked:
						return BORDER_SELECTED
					elif (!SS.selecting_card and card.get_canBlock()) \
					or SS.selection_targets.has(card.get_id()):
						return BORDER_READY

			if SS.selected_single.has(card.get_id()):
				return BORDER_SELECTED
			elif SS.selection_targets.has(card.get_id()):
				return BORDER_READY

		if !SS.is_selecting() and card.get_controller() == GS.playerId \
		and (card.get_canPlay() or card.get_canActivate()):
			return BORDER_READY

		if card.get_combat() and card.get_combat().get_attackTarget():
			return BORDER_ATTACK
		elif card.get_combat() and card.get_combat().get_blockedAttacker():
			return BORDER_BLOCK

	return Color.WHITE_SMOKE

func set_border_color(color):
		if not CS.SHOW_CARD_BORDERS:
			return
		var current = get_theme_stylebox("panel")
		var is_highlight: bool = color != Color.WHITE_SMOKE
		if current is StyleBoxFlat and current.border_color == color \
				and (current.shadow_size > 0) == is_highlight:
			return
		var border = current.duplicate()
		border.set_border_color(color)
		if border is StyleBoxFlat:
			border.set_border_width_all(6 if is_highlight else 2)
			border.border_blend = false
			if is_highlight:
				border.shadow_color = Color(color.r, color.g, color.b, 0.78)
				border.shadow_size = 10
				border.shadow_offset = Vector2.ZERO
			else:
				border.shadow_color = Color(0.0, 0.0, 0.0, 0.0)
				border.shadow_size = 0
				border.shadow_offset = Vector2.ZERO
		add_theme_stylebox_override("panel", border)

func _get_drag_data(_at_position):
	# Touch drag uses dedicated finger-aware overlay; never duplicate via emulated mouse.
	if _touch_index != -1 or TouchInput.is_touch_emulation_guard_active():
		return null
	# Return the original card as drag data but hide its view without collapsing
	# the hand container's layout slot. Local hand cards can always be dragged to reorder.
	var can_reorder: bool = _in_player_hand and card != null and not GS.is_waiting and not SS.is_selecting()
	if !card or GS.is_waiting or \
	SS.is_selecting() or \
	(not can_reorder and not (card.get_canPlay() or card.get_canStudy())):
		return null
	hover = false
	if _hover_lift != null:
		_hover_lift.reset()
	remove_target_arrows.emit(false)
	GS.is_dragging = true
	GS.dragged_card = self
	set_scale(Vector2(1,1))
	set_drag_preview(_build_drag_preview())
	_hide_drag_source()
	return self

func _can_drop_data(at_position: Vector2, data: Variant) -> bool:
	if not _in_player_hand:
		return false
	var hand := find_parent("PlayerHand") as Control
	if not is_instance_valid(hand) or not hand.has_method("_can_drop_data"):
		return false
	var hand_pos: Vector2 = hand.get_global_transform_with_canvas().affine_inverse() * (get_global_transform_with_canvas() * at_position)
	return hand._can_drop_data(hand_pos, data)

func _drop_data(at_position: Vector2, data: Variant) -> void:
	if not _in_player_hand:
		return
	var hand := find_parent("PlayerHand") as Control
	if not is_instance_valid(hand) or not hand.has_method("_drop_data"):
		return
	var hand_pos: Vector2 = hand.get_global_transform_with_canvas().affine_inverse() * (get_global_transform_with_canvas() * at_position)
	hand._drop_data(hand_pos, data)

func _build_drag_preview() -> Control:
	var copy = GS.CardScene.instantiate()
	if card:
		copy.setup(card)
		copy.find_child("InternalContainer").display = true
	var prev = Control.new()
	prev.add_child(copy)
	return prev

func _notification(what):
	if what == NOTIFICATION_DRAG_END and GS.dragged_card == self:
		GS.clear_drag()
		hover = false
		remove_target_arrows.emit(false)
	elif what == NOTIFICATION_APPLICATION_FOCUS_OUT:
		_cancel_touch_gesture()

func _on_mouse_entered():
	if TouchInput.is_touch_active_recently():
		return
	_deferred_hover_exit = false
	if !GS.is_dragging:
		if card and card.get_targets():
			for c in card.get_targets():
				GS.arrow_targets.append([card.get_id(), c])
			draw_target_arrows.emit(false)
		hover = true


func _on_mouse_exited():
	if TouchInput.is_touch_active_recently():
		hover = false
		_deferred_hover_exit = false
		return
	if not GS.is_dragging and get_parent().get_global_rect().has_point(get_global_mouse_position()):
		# Keep hover stable when lifting reveals the bottom strip of its slot.
		_deferred_hover_exit = true
		return
	_deferred_hover_exit = false
	if !GS.is_dragging:
		if (card and card.get_targets()):
			remove_target_arrows.emit(false)
		hover = false

func _process(delta):
	var targeting: bool = SS.is_targeting_board_object()
	var shape: int = CursorTheme.card_shape(card != null, display, GS.is_waiting, targeting,
		card != null and SS.selection_targets.has(card.get_id()),
		card != null and not SS.is_selecting() and (card.get_canPlay() or card.get_canStudy()),
		card != null and not SS.is_selecting() and card.get_canActivate())
	if mouse_default_cursor_shape != shape:
		mouse_default_cursor_shape = shape
	if card and SS.is_targeting_board_object():
		modulate = Color.WHITE if SS.selection_targets.has(card.get_id()) else SS.INVALID_TARGET_MODULATE
	elif _touch_press_visual and not _touch_dragging:
		modulate = Color(1.08, 1.08, 1.08, 1.0)
	elif modulate != Color.WHITE:
		modulate = Color.WHITE
	if _deferred_hover_exit and not get_parent().get_global_rect().has_point(get_global_mouse_position()) and not get_global_rect().has_point(get_global_mouse_position()):
		_on_mouse_exited()
	if _touch_index != -1 and not _touch_dragging and not _touch_block_dragging and not _touch_long_pressed and not _touch_scroll_yielded:
		if TouchInput.is_touch_scroll_active() or is_instance_valid(GS.bigger_popup):
			_cancel_touch_gesture()
		elif card != null:
			_touch_elapsed += delta
			if _touch_elapsed >= TouchInput.LONG_PRESS_RING_DELAY:
				var progress := (_touch_elapsed - TouchInput.LONG_PRESS_RING_DELAY) / maxf(0.01, TouchInput.LONG_PRESS_DURATION - TouchInput.LONG_PRESS_RING_DELAY)
				_update_touch_ring(_touch_current_global, progress)
			if _touch_elapsed >= TouchInput.LONG_PRESS_DURATION:
				_trigger_touch_long_press()
	var lift_active := (hover or (_touch_press_visual and _in_player_hand)) and not display and not GS.is_dragging and not _disable_hover_lift
	if _hover_lift != null:
		_hover_lift.update(delta, lift_active)
	if !display:
		var target_border: Color = get_border_color()
		if target_border == BORDER_READY and not MotionTokens.is_reduced_motion():
			_glow_clock += delta
			var wave := 0.5 + 0.5 * sin(_glow_clock * (TAU / 1.5))
			target_border = BORDER_READY.lerp(Color("#D6FFFF"), wave * 0.55)
		else:
			_glow_clock = 0.0
		set_border_color(target_border)

func _is_square_card() -> bool:
	var root = find_parent("Card") as AspectRatioContainer
	return root != null and is_equal_approx(root.ratio, 1.0)

func _handle_primary_activate() -> bool:
	var acted := false
	if card:
		if SS.is_selecting():
			if (SS.selection_targets.has(card.get_id()) and GS.gameState.get_phase() != GS.Types.Phase.BLOCK) or \
			(GS.gameState.get_phase() == GS.Types.Phase.ATTACK and card.get_canAttack()):
				if SS.selected_single.has(card.get_id()):
					SS.selected_single.erase(card.get_id())
				else:
					SS.selected_single.append(card.get_id())
					SS.check_smart_select()
				acted = true

			elif GS.gameState.get_phase() == GS.Types.Phase.BLOCK:
				if !SS.selecting_card:
					if blocking:
						var cards = SS.selected[card.get_id()]
						SS.selected.erase(card.get_id())
						GS.block_arrow_targets.erase(card.get_id())
						blocking = false
						cards[1].blocked = false
						print("Block arrow removed")
						print(GS.block_arrow_targets)
						remove_target_arrows.emit(true)
						draw_target_arrows.emit(true)
						acted = true
					elif !blocking and card.get_combat() \
					and card.get_combat().get_possibleBlockTargets():
						SS.selecting_card = self
						SS.selection_targets = card.get_combat().get_possibleBlockTargets()
						acted = true
				else:
					if SS.selection_targets.has(card.get_id()) and !blocked:
						_assign_block_target(SS.selecting_card, self)
						acted = true
					elif SS.selecting_card == self:
						SS.selecting_card = null
						SS.selection_targets = []
						acted = true

		elif GS.has_initiative() and card.get_canActivate():
			var activated_abilities = card.get_activateTargets()
			if activated_abilities.size() == 1:
				SS.process_selections(activated_abilities[0].get_targets(), card, GS.gameSocket.activate_card, SS.selection_type.ACTIVATE, activated_abilities[0].get_id())
			else:
				GS.popup_message = "Select an ability to activate."
				GS.ability_selection_popup = true
				for ability in activated_abilities:
					var c = GS.AbilityCardScene.instantiate()
					c.setup(card, false, ability)
					GS.popup_cards.append(c)
			acted = true
	var board = find_parent("GameBoard")
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		var zone := ""
		if find_parent("PlayerHand"):
			zone = "PlayerHand"
		elif find_parent("OpponentHand"):
			zone = "OpponentHand"
		elif find_parent("PlayerUnitArea"):
			zone = "PlayerUnitArea"
		elif find_parent("OpponentUnitArea"):
			zone = "OpponentUnitArea"
		elif find_parent("Stack"):
			zone = "Stack"
		elif find_parent("PlayerDiscard"):
			zone = "PlayerDiscard"
		elif find_parent("OpponentDiscard"):
			zone = "OpponentDiscard"
		if not zone.is_empty():
			board.call("notify_tutorial_action", "card_click", {"card_id": card.get_id() if card else "", "zone": zone})
			return true
	if acted and is_instance_valid(board) and board.has_method("refresh_play_area_stacking"):
		board.call_deferred("refresh_play_area_stacking")
	return acted

func _assign_block_target(blocker: Card, attacker: Card) -> void:
	blocker.blocking = true
	SS.selected[blocker.card.get_id()] = [blocker, attacker]
	GS.block_arrow_targets[blocker.card.get_id()] = [blocker.card.get_id(), attacker.card.get_id()]
	attacker.blocked = true
	SS.selecting_card = null
	SS.selection_targets = []
	print("Block arrow added")
	print(GS.block_arrow_targets)
	remove_target_arrows.emit(true)
	draw_target_arrows.emit(true)
	var board = find_parent("GameBoard")
	if is_instance_valid(board) and board.has_method("refresh_play_area_stacking"):
		board.call_deferred("refresh_play_area_stacking")

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if event is InputEventMouseButton:
		if TouchInput.is_desktop_left_press(event):
			var tutorial_handled := _handle_primary_activate()
			var board = find_parent("GameBoard")
			if tutorial_handled and is_instance_valid(board) and bool(board.get("tutorial_mode")):
				accept_event()
		if TouchInput.is_desktop_right_event(event):
			if event.pressed and card:
				GS.show_card_preview(card, false, _is_square_card())
			accept_event()
		return
	if event is InputEventScreenTouch and not display and not _in_discard_pile:
		if event.pressed:
			if _touch_index != -1 and event.index != _touch_index:
				_cancel_touch_gesture()
				return
			if _touch_index == -1:
				_begin_touch_press(event)

func _begin_touch_press(event: InputEventScreenTouch) -> void:
	_touch_index = event.index
	_touch_start_global = TouchInput.to_viewport_position(self, event.position)
	_touch_current_global = _touch_start_global
	_touch_elapsed = 0.0
	_touch_long_pressed = false
	_touch_dragging = false
	_touch_block_dragging = false
	_touch_scroll_yielded = false
	_touch_press_visual = true

func _input(event: InputEvent) -> void:
	if _touch_index == -1:
		return
	if event is InputEventScreenTouch:
		TouchInput.record_pointer_event(event)
		if event.pressed and event.index != _touch_index:
			_cancel_touch_gesture()
			return
		if event.index != _touch_index:
			return
		if not event.pressed or TouchInput.is_touch_canceled(event):
			var canceled := TouchInput.is_touch_canceled(event)
			_touch_current_global = event.position
			if _touch_dragging:
				if canceled:
					_cancel_touch_drag()
				else:
					_finish_touch_drag(event.position)
				get_viewport().set_input_as_handled()
			elif _touch_block_dragging:
				if canceled:
					_cancel_touch_block_drag()
				else:
					_finish_touch_block_drag(event.position)
				get_viewport().set_input_as_handled()
			elif _touch_long_pressed:
				_reset_touch_state()
			elif not canceled and not _touch_scroll_yielded and not TouchInput.is_touch_scroll_active():
				var rect := TouchInput.control_canvas_rect(self).grow(12.0)
				if rect.has_point(event.position):
					var acted := _handle_primary_activate()
					if not acted and card and card.get_targets() and not card.get_targets().is_empty():
						_toggle_touch_target_arrows()
					if acted:
						get_viewport().set_input_as_handled()
				_reset_touch_state()
			else:
				_reset_touch_state()
	elif event is InputEventScreenDrag and event.index == _touch_index:
		TouchInput.record_pointer_event(event)
		_touch_current_global = event.position
		if TouchInput.is_touch_scroll_active():
			_cancel_touch_gesture()
			return
		var delta_vec: Vector2 = event.position - _touch_start_global
		if not _touch_dragging and not _touch_block_dragging and not _touch_long_pressed and not _touch_scroll_yielded:
			if delta_vec.length() >= TouchInput.DRAG_THRESHOLD:
				_clear_touch_ring()
				if _can_start_play_study_drag():
					if _should_yield_to_hand_scroll(delta_vec):
						_touch_scroll_yielded = true
						_touch_press_visual = false
						return
					_begin_touch_drag(event.position)
					get_viewport().set_input_as_handled()
					return
				if _can_start_block_drag():
					_begin_touch_block_drag(event.position)
					get_viewport().set_input_as_handled()
					return
				_touch_scroll_yielded = true
				_touch_press_visual = false
		elif _touch_dragging:
			_update_touch_drag(event.position)
			get_viewport().set_input_as_handled()
		elif _touch_block_dragging:
			_update_touch_block_drag(event.position)
			get_viewport().set_input_as_handled()

func _can_start_play_study_drag() -> bool:
	return card != null and not GS.is_waiting and not SS.is_selecting() \
		and (card.get_canPlay() or card.get_canStudy())

func _can_start_block_drag() -> bool:
	return card != null and SS.is_selecting() and GS.gameState != null \
		and GS.gameState.get_phase() == GS.Types.Phase.BLOCK \
		and not blocking and not SS.selecting_card \
		and card.get_combat() != null and not card.get_combat().get_possibleBlockTargets().is_empty()

func _should_yield_to_hand_scroll(delta_vec: Vector2) -> bool:
	if not _in_player_hand:
		return false
	var sc := find_parent("ScrollContainer4") as ScrollContainer
	if not is_instance_valid(sc):
		return false
	var h_bar := sc.get_h_scroll_bar()
	var can_scroll_h := h_bar != null and h_bar.max_value > sc.size.x + 1.0
	return can_scroll_h and absf(delta_vec.x) > absf(delta_vec.y) * 1.35 and delta_vec.y > -12.0

func _begin_touch_drag(finger_pos: Vector2) -> void:
	hover = false
	_touch_press_visual = false
	if _hover_lift != null:
		_hover_lift.reset()
	remove_target_arrows.emit(false)
	_touch_dragging = true
	TouchInput.set_touch_drag_active(true)
	GS.is_dragging = true
	GS.dragged_card = self
	_hide_drag_source()
	_create_touch_drag_overlay(finger_pos)

func _create_touch_drag_overlay(finger_pos: Vector2) -> void:
	_cleanup_touch_drag_overlay()
	_touch_drag_layer = CanvasLayer.new()
	_touch_drag_layer.name = "TouchDragOverlay"
	_touch_drag_layer.layer = 95
	var host: Node = get_tree().root if get_tree() else self
	host.add_child(_touch_drag_layer)

	_touch_drop_feedback = Control.new()
	_touch_drop_feedback.name = "TouchDropFeedback"
	_touch_drop_feedback.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_touch_drop_feedback.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_touch_drop_feedback.draw.connect(_draw_touch_drop_zones)
	_touch_drag_layer.add_child(_touch_drop_feedback)

	_touch_drag_preview = _build_drag_preview()
	_touch_drag_preview.name = "TouchDragPreview"
	_set_mouse_filter_ignore_recursive(_touch_drag_preview)
	_touch_drag_layer.add_child(_touch_drag_preview)
	if _touch_drag_preview.get_child_count() > 0:
		var card_copy := _touch_drag_preview.get_child(0) as Control
		if is_instance_valid(card_copy):
			card_copy.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
			card_copy.offset_left = 0.0
			card_copy.offset_top = 0.0
			var card_dim := card_copy.get_combined_minimum_size()
			if card_dim.x <= 1.0 or card_dim.y <= 1.0:
				card_dim = Vector2(150.0, 210.0)
			card_copy.offset_right = card_dim.x
			card_copy.offset_bottom = card_dim.y
			card_copy.position = Vector2.ZERO
			card_copy.size = card_dim

	_touch_drag_hint_label = Label.new()
	_touch_drag_hint_label.name = "TouchDragHint"
	_touch_drag_hint_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_touch_drag_hint_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_touch_drag_hint_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_touch_drag_hint_label.add_theme_font_size_override("font_size", 18)
	_touch_drag_hint_label.add_theme_color_override("font_color", Color("#f2ede2"))
	var hint_style := StyleBoxFlat.new()
	hint_style.bg_color = Color("#111416ee")
	hint_style.border_color = Color("#68d8e6")
	hint_style.set_border_width_all(2)
	hint_style.set_corner_radius_all(4)
	hint_style.content_margin_left = 14
	hint_style.content_margin_right = 14
	hint_style.content_margin_top = 5
	hint_style.content_margin_bottom = 5
	_touch_drag_hint_label.add_theme_stylebox_override("normal", hint_style)
	_touch_drag_layer.add_child(_touch_drag_hint_label)
	_update_touch_drag(finger_pos)

func _set_mouse_filter_ignore_recursive(node: Node) -> void:
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for child in node.get_children():
		_set_mouse_filter_ignore_recursive(child)

func _find_board_drop_nodes() -> Dictionary:
	var board := find_parent("GameBoard")
	if not is_instance_valid(board):
		return {}
	return {
		"play": board.find_child("PlayContainer", true, false) as Control,
		"study": board.find_child("PlayerInformationPanel", true, false) as Control,
		"hand": board.find_child("ScrollContainer4", true, false) as Control,
	}

func _classify_drop_zone(finger_pos: Vector2) -> String:
	var nodes := _find_board_drop_nodes()
	var study_panel: Control = nodes.get("study")
	if is_instance_valid(study_panel) and card and card.get_canStudy():
		var study_rect := TouchInput.control_canvas_rect(study_panel)
		if study_rect.has_point(finger_pos):
			var local_pos: Vector2 = study_panel.get_global_transform_with_canvas().affine_inverse() * finger_pos
			if study_panel._can_drop_data(local_pos, self):
				return "study"
	var hand_scroll: Control = nodes.get("hand")
	if is_instance_valid(hand_scroll) and TouchInput.control_canvas_rect(hand_scroll).has_point(finger_pos):
		return "cancel"
	var play_area: Control = nodes.get("play")
	if is_instance_valid(play_area) and card and card.get_canPlay():
		var play_rect := TouchInput.control_canvas_rect(play_area)
		if play_rect.has_point(finger_pos):
			var local_pos: Vector2 = play_area.get_global_transform_with_canvas().affine_inverse() * finger_pos
			if play_area._can_drop_data(local_pos, self):
				return "play"
	return "cancel"

func _update_touch_drag(finger_pos: Vector2) -> void:
	_touch_drop_zone = _classify_drop_zone(finger_pos)
	var viewport_size := get_viewport_rect().size
	if is_instance_valid(_touch_drag_preview):
		var card_copy := _touch_drag_preview.get_child(0) as Control if _touch_drag_preview.get_child_count() > 0 else null
		var preview_size := card_copy.get_combined_minimum_size() if is_instance_valid(card_copy) else Vector2(150, 210)
		if preview_size.x <= 1.0 or preview_size.y <= 1.0:
			preview_size = Vector2(150, 210)
		var target_pos := finger_pos - Vector2(preview_size.x * 0.5, preview_size.y * 0.78)
		target_pos.x = clampf(target_pos.x, 8.0, maxf(8.0, viewport_size.x - preview_size.x - 8.0))
		target_pos.y = clampf(target_pos.y, 8.0, maxf(8.0, viewport_size.y - preview_size.y - 8.0))
		var dx := target_pos.x - _touch_drag_preview.position.x
		_touch_drag_preview.position = target_pos
		if is_instance_valid(card_copy):
			card_copy.pivot_offset = preview_size * 0.5
			if MotionTokens.is_reduced_motion():
				card_copy.rotation = 0.0
			else:
				var desired_rot := deg_to_rad(clampf(dx * 0.45, -8.0, 8.0))
				card_copy.rotation = lerpf(card_copy.rotation, desired_rot, 0.35)
		if is_instance_valid(_touch_drag_hint_label):
			match _touch_drop_zone:
				"play":
					_touch_drag_hint_label.text = "DROP TO PLAY"
				"study":
					_touch_drag_hint_label.text = "DROP TO STUDY"
				_:
					_touch_drag_hint_label.text = "RELEASE TO CANCEL"
			var hint_size := _touch_drag_hint_label.get_combined_minimum_size()
			_touch_drag_hint_label.size = hint_size
			_touch_drag_hint_label.position = Vector2(
				clampf(target_pos.x + (preview_size.x - hint_size.x) * 0.5, 8.0, maxf(8.0, viewport_size.x - hint_size.x - 8.0)),
				maxf(8.0, target_pos.y - hint_size.y - 8.0)
			)
	var nodes := _find_board_drop_nodes()
	var study_panel: Control = nodes.get("study")
	if is_instance_valid(study_panel) and study_panel.has_method("set_touch_drop_highlight"):
		study_panel.call("set_touch_drop_highlight", card != null and card.get_canStudy(), _touch_drop_zone == "study")
	if is_instance_valid(_touch_drop_feedback):
		_touch_drop_feedback.queue_redraw()

func _draw_touch_drop_zones() -> void:
	if not is_instance_valid(_touch_drop_feedback) or not card:
		return
	var nodes := _find_board_drop_nodes()
	var play_area: Control = nodes.get("play")
	if is_instance_valid(play_area) and card.get_canPlay():
		var rect := TouchInput.control_canvas_rect(play_area)
		var fill := DROP_PLAY_ACTIVE if _touch_drop_zone == "play" else DROP_PLAY_IDLE
		_touch_drop_feedback.draw_rect(rect, fill, true)
		_touch_drop_feedback.draw_rect(rect, DROP_PLAY_BORDER, false, 4.0 if _touch_drop_zone == "play" else 2.0)
	var study_panel: Control = nodes.get("study")
	if is_instance_valid(study_panel) and card.get_canStudy():
		var rect := TouchInput.control_canvas_rect(study_panel)
		var fill := DROP_STUDY_ACTIVE if _touch_drop_zone == "study" else DROP_STUDY_IDLE
		_touch_drop_feedback.draw_rect(rect, fill, true)
		_touch_drop_feedback.draw_rect(rect, DROP_STUDY_BORDER, false, 4.0 if _touch_drop_zone == "study" else 2.0)

func _finish_touch_drag(finger_pos: Vector2) -> void:
	var zone := _classify_drop_zone(finger_pos)
	var nodes := _find_board_drop_nodes()
	_cleanup_touch_drag_overlay()
	_touch_dragging = false
	TouchInput.set_touch_drag_active(false)
	_touch_index = -1
	_touch_press_visual = false
	if zone == "study":
		var study_panel: Control = nodes.get("study")
		if is_instance_valid(study_panel):
			var local_pos: Vector2 = study_panel.get_global_transform_with_canvas().affine_inverse() * finger_pos
			if study_panel._can_drop_data(local_pos, self):
				study_panel._drop_data(local_pos, self)
				return
	elif zone == "play":
		var play_area: Control = nodes.get("play")
		if is_instance_valid(play_area):
			var local_pos: Vector2 = play_area.get_global_transform_with_canvas().affine_inverse() * finger_pos
			if play_area._can_drop_data(local_pos, self):
				play_area._drop_data(local_pos, self)
				return
	GS.clear_drag()
	hover = false
	remove_target_arrows.emit(false)

func _cancel_touch_drag() -> void:
	_cleanup_touch_drag_overlay()
	if _touch_dragging:
		_touch_dragging = false
		TouchInput.set_touch_drag_active(false)
		if GS.dragged_card == self:
			GS.clear_drag()
		hover = false
		remove_target_arrows.emit(false)
	_reset_touch_state()

func _cleanup_touch_drag_overlay() -> void:
	var nodes := _find_board_drop_nodes()
	var study_panel: Control = nodes.get("study")
	if is_instance_valid(study_panel) and study_panel.has_method("set_touch_drop_highlight"):
		study_panel.call("set_touch_drop_highlight", false, false)
	if is_instance_valid(_touch_drag_layer):
		_touch_drag_layer.queue_free()
	_touch_drag_layer = null
	_touch_drag_preview = null
	_touch_drop_feedback = null
	_touch_drag_hint_label = null
	_touch_drop_zone = ""

func _begin_touch_block_drag(finger_pos: Vector2) -> void:
	_touch_block_dragging = true
	_touch_press_visual = false
	TouchInput.set_touch_drag_active(true)
	SS.selecting_card = self
	SS.selection_targets = card.get_combat().get_possibleBlockTargets()
	_cleanup_touch_block_arrow()
	var board := find_parent("GameBoard")
	var arrow := preload("res://src/GameBoard/TargetArrow.gd").new()
	arrow.name = "TouchBlockPreviewArrow"
	arrow.tint = BORDER_BLOCK
	if is_instance_valid(board):
		board.add_child(arrow)
	else:
		add_child(arrow)
	_touch_block_arrow = arrow
	_update_touch_block_drag(finger_pos)

func _update_touch_block_drag(finger_pos: Vector2) -> void:
	if not is_instance_valid(_touch_block_arrow):
		return
	var start := TouchInput.control_canvas_rect(self).get_center()
	var board := find_parent("GameBoard")
	var start_pt := start
	var end_pt := finger_pos
	if is_instance_valid(board):
		var inv: Transform2D = board.get_global_transform_with_canvas().affine_inverse()
		start_pt = inv * start
		end_pt = inv * finger_pos
	_touch_block_arrow.set_endpoints(start_pt, end_pt)

func _finish_touch_block_drag(finger_pos: Vector2) -> void:
	_cleanup_touch_block_arrow()
	_touch_block_dragging = false
	TouchInput.set_touch_drag_active(false)
	_touch_index = -1
	_touch_press_visual = false
	var attacker := _find_block_target_at(finger_pos)
	if is_instance_valid(attacker) and SS.selecting_card == self \
			and SS.selection_targets.has(attacker.card.get_id()) and not attacker.blocked:
		_assign_block_target(self, attacker)
		return
	if SS.selecting_card == self:
		SS.selecting_card = null
		SS.selection_targets = []

func _cancel_touch_block_drag() -> void:
	_cleanup_touch_block_arrow()
	if _touch_block_dragging:
		_touch_block_dragging = false
		TouchInput.set_touch_drag_active(false)
		if SS.selecting_card == self:
			SS.selecting_card = null
			SS.selection_targets = []
	_reset_touch_state()

func _cleanup_touch_block_arrow() -> void:
	if is_instance_valid(_touch_block_arrow):
		_touch_block_arrow.queue_free()
	_touch_block_arrow = null

func _find_block_target_at(finger_pos: Vector2) -> Card:
	var board := find_parent("GameBoard")
	if not is_instance_valid(board):
		return null
	var unit_area := board.find_child("OpponentUnitArea", true, false)
	if not is_instance_valid(unit_area):
		return null
	for view in unit_area.get_children():
		var internal := view.find_child("InternalContainer", true, false) as Card
		if is_instance_valid(internal) and internal.card \
				and TouchInput.control_canvas_rect(internal).grow(12.0).has_point(finger_pos):
			return internal
	return null

func _toggle_touch_target_arrows() -> void:
	if not card or card.get_targets().is_empty():
		return
	var has_mine := false
	for pair in GS.arrow_targets:
		if pair is Array and pair.size() == 2 and pair[0] == card.get_id():
			has_mine = true
			break
	if has_mine:
		remove_target_arrows.emit(false)
	else:
		remove_target_arrows.emit(false)
		for target_id in card.get_targets():
			GS.arrow_targets.append([card.get_id(), target_id])
		draw_target_arrows.emit(false)

func _trigger_touch_long_press() -> void:
	var preview_card = card
	var is_square := _is_square_card()
	_reset_touch_state()
	if preview_card:
		GS.show_card_preview(preview_card, false, is_square)

func _update_touch_ring(center: Vector2, progress: float) -> void:
	if not is_instance_valid(_touch_ring):
		var host: Node = get_tree().root if get_tree() else self
		_touch_ring = TouchInput.create_long_press_ring(host)
	if is_instance_valid(_touch_ring):
		_touch_ring.update_progress(center, progress)

func _clear_touch_ring() -> void:
	if is_instance_valid(_touch_ring):
		_touch_ring.clear()

func _reset_touch_state() -> void:
	_touch_index = -1
	_touch_elapsed = 0.0
	_touch_long_pressed = false
	_touch_scroll_yielded = false
	_touch_press_visual = false
	_clear_touch_ring()

func _cancel_touch_gesture() -> void:
	if _touch_dragging:
		_cancel_touch_drag()
		return
	if _touch_block_dragging:
		_cancel_touch_block_drag()
		return
	_reset_touch_state()
