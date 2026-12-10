extends PanelContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var _touch_index := -1
var _touch_start := Vector2.ZERO

func _activate_knowledge() -> bool:
	var board = find_parent("GameBoard")
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		board.call("notify_tutorial_action", "knowledge_select", CS.to_knowledge_type(name.substr(0,1)))
		return true
	if find_parent("PlayerDisplay") and SS.selecting_for == SS.selection_type.KNOWLEDGE and \
	SS.selection_targets.has(CS.to_knowledge_type(name.substr(0,1))):
		SS.selected_single.append(CS.to_knowledge_type(name.substr(0,1)))
		SS.selection_targets = []
		SS.selecting_for = SS.selection_type.NONE
		GS.gameSocket.study_card(SS.selecting_card.get_id())
		return true
	return false

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		if _activate_knowledge():
			accept_event()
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
					and Rect2(Vector2.ZERO, size).grow(10.0).has_point(event.position):
				if _activate_knowledge():
					accept_event()
