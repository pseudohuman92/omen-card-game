extends Control

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var _touch_index := -1
var _touch_start := Vector2.ZERO

func _open_discard_pile() -> void:
	if not GS.gameState:
		return
	var board = find_parent("GameBoard")
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		board.call("notify_tutorial_action", "target_click", "player_discard" if name.contains("Player") else "opponent_discard")
		return
	GS.popup_discard_pile = true
	if name.contains("Player"):
		GS.ability_selection_popup = false
		GS.popup_message = "Player's Discard Pile"
		GS.popup_cards = GS.gameState.get_player().get_discardPile()
	elif name.contains("Opponent"):
		GS.ability_selection_popup = false
		GS.popup_message = "Opponent's Discard Pile"
		GS.popup_cards = GS.gameState.get_opponent().get_discardPile()

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event) or not GS.gameState:
		return
	if TouchInput.is_desktop_left_press(event):
		_open_discard_pile()
		return
	if event is InputEventScreenTouch:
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
				_open_discard_pile()
				accept_event()
