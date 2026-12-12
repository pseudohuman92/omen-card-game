extends Button

# One script serves each named match action button. Visibility follows phase
# and selection state; presses route to either the game socket or SelectionState.

const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")

var _touch_index := -1
var _touch_start := Vector2.ZERO

func _gui_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if event is InputEventScreenTouch:
		if disabled or not visible:
			_touch_index = -1
			return
		if event.pressed:
			if _touch_index == -1:
				_touch_index = event.index
				_touch_start = event.position
		elif event.index == _touch_index:
			var start_pos := _touch_start
			_touch_index = -1
			if not TouchInput.is_touch_canceled(event) \
					and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD \
					and Rect2(Vector2.ZERO, size).grow(12.0).has_point(event.position):
				TouchInput.suppress_press(self)
				_on_pressed()
				accept_event()

func _process(_delta):
	if GS.is_spectating_ai_match or SocialStateStore.is_spectating():
		set_visible(false)
		set_disabled(true)
		return
	var board = find_parent("GameBoard")
	set_disabled(GS.is_waiting or (name == "Pass" and is_instance_valid(board) and board.auto_pass_pending))
	match name:
		"Keep":
			set_visible(GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.REDRAW)
		"Redraw":
			set_visible(GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.REDRAW)
		"Pass":
			set_visible(GS.has_initiative() and not SS.is_selecting() and not GS.popup_cards)
		"Submit":
			set_visible(SS.is_selecting() and SS.selecting_for != SS.selection_type.KNOWLEDGE)
			text = "Skip Attack" if GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.ATTACK and SS.selected_single.is_empty() else "Submit"
			set_disabled(GS.is_waiting or SS.selected_single.size() < SS.min_select \
			or (SS.max_select > -1 and SS.selected_single.size() > SS.max_select))
		"Cancel":
			set_visible((SS.is_selecting() and (SS.selecting_for == SS.selection_type.PLAY or SS.selecting_for == SS.selection_type.ACTIVATE)))
		"All Attack":
			set_visible(SS.is_selecting() and \
			GS.gameState.get_phase() == GS.Types.Phase.ATTACK)

func _on_pressed():
	# Submit completes an ordinary target group or a combat declaration, depending
	# on the current server phase.
	if TouchInput.consume_suppressed_press(self):
		return
	if disabled or GS.is_spectating_ai_match or SocialStateStore.is_spectating():
		return
	SFX.play(&"ui_cancel" if name == "Cancel" else &"ui_confirm")
	var board = find_parent("GameBoard")
	match name:
		"Keep":
			GS.gameSocket.keep()
		"Redraw":
			GS.gameSocket.redraw()
		"Pass":
			GS.gameSocket.pass_()
		"Submit":
			GS.clear_popup()
			if SS.select_from_type != null:
				GS.gameSocket.select_from()
			elif GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.ATTACK:
				GS.gameSocket.select_attackers()
			elif GS.gameState and GS.gameState.get_phase() == GS.Types.Phase.BLOCK:
				GS.gameSocket.select_blockers()
			elif SS.selecting_for == SS.selection_type.PLAY or SS.selecting_for == SS.selection_type.ACTIVATE:
				SS.submit_selection()
			else:
				GS.gameSocket.select_from()
		"Cancel":
			SS.clear_selection_data()
			GS.clear_popup()
			if is_instance_valid(board) and board.has_method("refresh_play_area_stacking"):
				board.call_deferred("refresh_play_area_stacking")
		"All Attack":
			SS.selected_single = []
			for c in GS.gameState.get_player().get_play():
				if c.get_canAttack():
					SS.selected_single.append(c.get_id())
			if is_instance_valid(board) and board.has_method("refresh_play_area_stacking"):
				board.call_deferred("refresh_play_area_stacking")

