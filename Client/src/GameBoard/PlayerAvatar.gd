extends PanelContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var hover = false
var _base_panel_style: StyleBox
var _last_visual_state = -1
var _touch_index := -1
var _touch_start := Vector2.ZERO

func _ready():
	_base_panel_style = get_theme_stylebox("panel")

func _activate_avatar() -> bool:
	var board = find_parent("GameBoard")
	var tutorial_handled := false
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		board.call("notify_tutorial_action", "avatar_click", name)
		tutorial_handled = true
	if SS.is_selecting():
		var id = _displayed_player_id()
		if SS.selection_targets.has(id):
			if SS.selected_single.has(id):
				SS.selected_single.erase(id)
			else:
				SS.selected_single.append(id)
				SS.check_smart_select()
	return tutorial_handled

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		if _activate_avatar():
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
				if _activate_avatar():
					accept_event()

func _process(_delta):
	if GS.gameState:
		var id = _displayed_player_id()

		var visual_state = 0
		if SS.is_selecting() and SS.selection_targets.has(id):
			if hover:
				visual_state = 2
			else:
				visual_state = 1
		elif id == GS.gameState.get_activePlayer():
			visual_state = 3
		if visual_state == _last_visual_state:
			return
		_last_visual_state = visual_state
		var highlight = Color.TRANSPARENT
		match visual_state:
			1: highlight = Color.GREEN_YELLOW
			2: highlight = Color.DARK_GOLDENROD
			3: highlight = Color.LIGHT_BLUE
		var border = _base_panel_style.duplicate() as StyleBox
		if border is StyleBoxFlat:
			(border as StyleBoxFlat).set_border_color(highlight)
		elif border is StyleBoxTexture and visual_state != 0:
			var source_tint = (_base_panel_style as StyleBoxTexture).modulate_color
			(border as StyleBoxTexture).modulate_color = source_tint.lerp(highlight, 0.78)

		add_theme_stylebox_override("panel", border)

func _on_mouse_entered():
	if TouchInput.is_touch_active_recently():
		return
	hover = true

func _on_mouse_exited():
	hover = false

func _displayed_player_id():
	return GS.gameState.get_player().get_id() if get_parent().name.contains("Player") else GS.gameState.get_opponent().get_id()
