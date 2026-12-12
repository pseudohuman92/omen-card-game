extends Control

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var _touch_index := -1
var _touch_start := Vector2.ZERO

func _open_discard_pile(initial_tab: String = "discard") -> void:
	if not GS.gameState:
		return
	var board = find_parent("GameBoard")
	var is_opponent := name.contains("Opponent")
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		board.call("notify_tutorial_action", "target_click", "opponent_discard" if is_opponent else "player_discard")
		return
	var purged: Array = []
	if is_instance_valid(board) and board.has_method("get_purged_cards"):
		purged = board.call("get_purged_cards", is_opponent)
	var discard_cards: Array = GS.gameState.get_opponent().get_discardPile() if is_opponent else GS.gameState.get_player().get_discardPile()
	var normalized_tab := "purged" if initial_tab == "purged" else "discard"
	GS.popup_discard_pile = true
	GS.ability_selection_popup = false
	GS.popup_zone_owner = "opponent" if is_opponent else "player"
	GS.popup_zone_tab = normalized_tab if (normalized_tab == "purged" or not discard_cards.is_empty() or purged.is_empty()) else "purged"
	GS.popup_purged_cards = purged
	var owner_label := "Opponent's" if is_opponent else "Player's"
	GS.popup_message = "%s Discard (%d)" % [owner_label, discard_cards.size()] if GS.popup_zone_tab != "purged" else "%s Purged (%d)" % [owner_label, purged.size()]
	GS.popup_cards = discard_cards.duplicate() if GS.popup_zone_tab != "purged" else purged.duplicate()
	if GS.popup_cards.is_empty() and is_instance_valid(board):
		var popup := board.find_child("Popup", true, false)
		if is_instance_valid(popup) and popup.has_method("open_zone_viewer"):
			popup.call("open_zone_viewer", GS.popup_zone_owner, GS.popup_zone_tab)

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
