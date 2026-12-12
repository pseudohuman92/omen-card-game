extends Control

# Compact match HUD for either player. Mirroring swaps its vertical tiers.
# Knowledge hit areas also act as target choices and the panel accepts a
# draggable card for studying when the server says that action is legal.
const FRAME = preload("res://assets/ui/kit/surfaces/panels/ui_panel_standard.tres")
const FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const ICONS = "res://assets/ui/kit/icons/png_64/ui_icon_%s_64.png"
const PLAYER_ACCENT := Color("#C8A24B")
const OPPONENT_ACCENT := Color("#8F322D")
const OPPONENT_SUBTITLE := Color("#C46C66")
const FACTIONS = {
	"B": {"name": "PARALLAX", "icon": "Blue", "color": Color("#7CC0E4")},
	"G": {"name": "STRAIN", "icon": "Green", "color": Color("#84C497")},
	"P": {"name": "COVENANT", "icon": "Purple", "color": Color("#C49CDC")},
	"R": {"name": "ASH", "icon": "Red", "color": Color("#E07870")},
	"Y": {"name": "AEGIS", "icon": "Yellow", "color": Color("#E2BE6A")},
}
const CODES = ["B", "G", "P", "R", "Y"]
const UNAVAILABLE_KNOWLEDGE_TINT := Color(0.28, 0.28, 0.28)

const TouchInput = preload("res://src/Cards/TouchInput.gd")
var mirrored := false
var _name_label: Label
var _health_label: Label
var _health_damage_tween: Tween
var _energy_label: Label
var _studies_label: Label
var _debt_badge: PanelContainer
var _debt_label: Label
var _debt_amount := 0
var _knowledge_labels := {}
var _knowledge_icons := {}
var _knowledge_hit_areas := {}
var _choosing_knowledge := false
var _knowledge_choices := []
var _can_study := false
var _valid_target := false
var _touch_drop_active := false
var _touch_drop_hovered := false
var _panel_touch_index := -1
var _panel_touch_start := Vector2.ZERO
var _knowledge_touch_state := {}

func configure(is_opponent: bool) -> void:
	# Build one reusable layout; only the top/bottom tier coordinates differ.
	mirrored = is_opponent
	mouse_filter = Control.MOUSE_FILTER_PASS
	var main_y := 60.0 if mirrored else 8.0
	var lower_y := 8.0 if mirrored else 67.0
	var role_color := OPPONENT_SUBTITLE if mirrored else PLAYER_ACCENT
	_name_label = _add_text("OPPONENT" if mirrored else "PLAYER", Vector2(17, main_y + 7), Vector2(93, 24), 19)
	_add_text("OPPONENT" if mirrored else "PLAYER", Vector2(18, main_y + 31), Vector2(92, 14), 10, role_color)
	_add_icon("health", Vector2(121, main_y + 13), Vector2(25, 25), Color.WHITE)
	_add_text("HEALTH", Vector2(150, main_y + 5), Vector2(52, 14), 10, Color("#B5AAA5"))
	_health_label = _add_text("20", Vector2(149, main_y + 17), Vector2(53, 30), 28)
	_add_icon("energy", Vector2(211, main_y + 13), Vector2(24, 24), Color.WHITE)
	_add_text("ESSENCE", Vector2(239, main_y + 5), Vector2(49, 14), 10, Color("#9EAAB2"))
	_energy_label = _add_text("0/0", Vector2(239, main_y + 18), Vector2(47, 28), 20)
	_add_icon("study", Vector2(294, main_y + 13), Vector2(24, 24), Color.WHITE)
	_add_text("STUDY", Vector2(322, main_y + 5), Vector2(36, 14), 10, Color("#C8A24B"))
	_studies_label = _add_text("1", Vector2(321, main_y + 17), Vector2(37, 30), 25)
	_add_text("KNOWLEDGE", Vector2(17, lower_y + 3), Vector2(104, 13), 11, Color("#B8AAA0"))
	_build_debt_badge(lower_y)
	for index in range(CODES.size()):
		var code: String = CODES[index]
		var faction: Dictionary = FACTIONS[code]
		var x := 18.0 + 69.0 * index
		var icon := TextureRect.new()
		icon.name = faction["name"] + "Icon"
		icon.texture = load("res://assets/card-components/Icons/Factions/%s.png" % faction["icon"])
		icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
		icon.position = Vector2(x, lower_y + 19)
		icon.size = Vector2(25, 25)
		add_child(icon)
		_knowledge_icons[code] = icon
		_knowledge_labels[code] = _add_text("0", Vector2(x + 31, lower_y + 18), Vector2(29, 27), 21, faction["color"])
		var hit_area := Control.new()
		hit_area.name = code + "KnowledgeHitArea"
		hit_area.position = Vector2(x - 3.0, lower_y + 1.0)
		hit_area.size = Vector2(66.0, 44.0)
		hit_area.mouse_filter = Control.MOUSE_FILTER_PASS
		hit_area.tooltip_text = faction["name"] + " knowledge"
		hit_area.gui_input.connect(_on_knowledge_input.bind(code))
		add_child(hit_area)
		_knowledge_hit_areas[code] = hit_area
	queue_redraw()

func _build_debt_badge(lower_y: float) -> void:
	_debt_badge = PanelContainer.new()
	_debt_badge.name = "DebtBadge"
	_debt_badge.visible = false
	_debt_badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_debt_badge.position = Vector2(240.0, lower_y - 4.0)
	_debt_badge.size = Vector2(120.0, 26.0)
	_debt_badge.custom_minimum_size = Vector2(116.0, 26.0)
	_debt_badge.z_index = 4
	var pill := StyleBoxFlat.new()
	pill.bg_color = Color("#A82236")
	pill.border_color = Color("#FF8899")
	pill.set_border_width_all(2)
	pill.set_corner_radius_all(5)
	pill.shadow_color = Color(0.65, 0.08, 0.16, 0.65)
	pill.shadow_size = 5
	pill.content_margin_left = 8.0
	pill.content_margin_right = 8.0
	pill.content_margin_top = 2.0
	pill.content_margin_bottom = 2.0
	_debt_badge.add_theme_stylebox_override("panel", pill)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 5)
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_debt_badge.add_child(row)
	var icon := TextureRect.new()
	icon.texture = load(ICONS % "debt")
	icon.custom_minimum_size = Vector2(18, 18)
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.add_child(icon)
	_debt_label = Label.new()
	_debt_label.text = "DEBT 0"
	_debt_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_debt_label.add_theme_font_override("font", FONT)
	_debt_label.add_theme_font_size_override("font_size", 16)
	_debt_label.add_theme_color_override("font_color", Color("#FFF8F6"))
	_debt_label.add_theme_color_override("font_outline_color", Color("#260409"))
	_debt_label.add_theme_constant_override("outline_size", 2)
	row.add_child(_debt_label)
	add_child(_debt_badge)

func update_debt(amount: int) -> void:
	var previous := _debt_amount
	_debt_amount = maxi(0, amount)
	if is_instance_valid(_debt_badge) and is_instance_valid(_debt_label):
		_debt_badge.visible = _debt_amount > 0
		_debt_label.text = "DEBT %d" % _debt_amount
		if _debt_amount > previous:
			_pulse_control(_debt_badge, Color("#FFB0BC"), 1.16, 0.24)
	if (_debt_amount > 0) != (previous > 0):
		queue_redraw()

func _draw() -> void:
	draw_style_box(FRAME, Rect2(Vector2.ZERO, size))
	if _debt_amount > 0 and not _valid_target and not _touch_drop_active:
		draw_rect(Rect2(Vector2(2, 2), size - Vector2(4, 4)), Color("#E05468"), false, 2.5)
	if _valid_target:
		draw_rect(Rect2(Vector2(3, 3), size - Vector2(6, 6)), Color("#70f09d"), false, 4.0)
	elif _touch_drop_active:
		var drop_fill := Color(0.784, 0.635, 0.294, 0.24 if _touch_drop_hovered else 0.12)
		draw_rect(Rect2(Vector2(3, 3), size - Vector2(6, 6)), drop_fill, true)
		draw_rect(Rect2(Vector2(3, 3), size - Vector2(6, 6)), PLAYER_ACCENT, false, 4.0 if _touch_drop_hovered else 2.0)
	var main_y := 60.0 if mirrored else 8.0
	var lower_y := 8.0 if mirrored else 67.0
	var rail_color := OPPONENT_ACCENT if mirrored else PLAYER_ACCENT
	draw_rect(Rect2(8, main_y, 356, 52), Color("#101417eb"))
	draw_rect(Rect2(8, lower_y, 356, 45), Color("#101417eb"))
	draw_rect(Rect2(8, main_y, 3, 52), rail_color)
	draw_rect(Rect2(8, lower_y, 3, 45), rail_color)
	draw_line(Vector2(12, 57), Vector2(360, 57), Color("#3D464D"), 1)
	for x in [116.0, 205.0, 288.0]:
		draw_line(Vector2(x, main_y + 6), Vector2(x, main_y + 46), Color("#3D464D"), 1)
	for index in range(1, CODES.size()):
		var x := 13.0 + 69.0 * index
		draw_line(Vector2(x, lower_y + 18), Vector2(x, lower_y + 43), Color("#2E353B"), 1)
	if _choosing_knowledge:
		for index in range(CODES.size()):
			var code: String = CODES[index]
			if _knowledge_choices.has(CS.to_knowledge_type(code)):
				var x := 15.0 + 69.0 * index
				var rect := Rect2(x, lower_y + 15, 65, 32)
				draw_rect(rect, Color(0.784, 0.635, 0.294, 0.28))
				draw_rect(rect, PLAYER_ACCENT, false, 2.0)

func update_player(player) -> void:
	var username: String = player.get_username() if player else ""
	if username.is_empty():
		username = "OPPONENT" if mirrored else "PLAYER"
	_name_label.text = username.to_upper()
	_name_label.add_theme_font_size_override("font_size", 14 if username.length() > 10 else 17 if username.length() > 7 else 19)
	_health_label.text = str(player.get_health()) if player else "0"
	var prev_energy_text := _energy_label.text
	var new_energy_text := "%d/%d" % [player.get_energy(), player.get_maxEnergy()] if player else "0/0"
	_energy_label.text = new_energy_text
	if prev_energy_text != "0/0" and new_energy_text != prev_energy_text:
		_pulse_control(_energy_label, Color("#D6E8F2"), 1.12, 0.16)
	_studies_label.text = str(player.get_studiesLeft()) if player else "0"
	var debt := 0
	if player and player.has_method("get_debt"):
		debt = int(player.call("get_debt"))
	update_debt(debt)

func animate_health_damage() -> void:
	# Repeated hits restart the pulse without leaving a stale tint or scale.
	if not is_instance_valid(_health_label):
		return
	var MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
	if _health_damage_tween and _health_damage_tween.is_running():
		_health_damage_tween.kill()
	_health_label.pivot_offset = _health_label.size * 0.5
	_health_label.self_modulate = Color("#ff5144")
	var d := MotionTokens.duration(0.36)
	if d <= 0.0:
		_health_label.scale = Vector2.ONE
		_health_damage_tween = create_tween()
		_health_damage_tween.tween_property(_health_label, "self_modulate", Color.WHITE, 0.14)
		return
	_health_label.scale = Vector2(1.22, 1.22)
	_health_damage_tween = create_tween().set_parallel(true)
	_health_damage_tween.tween_property(_health_label, "scale", Vector2.ONE, d).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_health_damage_tween.tween_property(_health_label, "self_modulate", Color.WHITE, d)

func animate_health_heal() -> void:
	if is_instance_valid(_health_label):
		_pulse_control(_health_label, Color("#7ED492"), 1.18, 0.24)

func _pulse_control(target: Control, tint: Color, peak_scale := 1.14, base_duration := 0.18) -> void:
	if not is_instance_valid(target) or not target.is_inside_tree():
		return
	var MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
	var d := MotionTokens.duration(base_duration)
	if d <= 0.0:
		return
	var prev = target.get_meta("_omen_pulse_tween") if target.has_meta("_omen_pulse_tween") else null
	if prev is Tween and prev.is_valid():
		prev.kill()
	target.pivot_offset = target.size * 0.5
	target.self_modulate = tint
	target.scale = Vector2(peak_scale, peak_scale)
	var tw := create_tween().set_parallel(true)
	target.set_meta("_omen_pulse_tween", tw)
	tw.tween_property(target, "scale", Vector2.ONE, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tw.tween_property(target, "self_modulate", Color.WHITE, d)

func update_pool(pool) -> void:
	var counts := {}
	for group in pool:
		counts[CS.to_knowledge_string(group.get_knowledge())] = group.get_count()
	for code in CODES:
		var lbl: Label = _knowledge_labels[code]
		var prev_val := int(lbl.text)
		var next_val := int(counts.get(code, 0))
		lbl.text = str(next_val)
		if next_val > prev_val:
			_pulse_control(lbl, FACTIONS[code]["color"].lightened(0.25), 1.22, 0.20)
			if _knowledge_icons.has(code):
				_pulse_control(_knowledge_icons[code], FACTIONS[code]["color"].lightened(0.2), 1.18, 0.20)

func _process(_delta: float) -> void:
	_update_knowledge_choices()
	var can_study = false
	if not mirrored and GS.gameState and not GS.is_waiting:
		for card in GS.gameState.get_player().get_hand():
			if card.get_canStudy():
				can_study = true
				break
	if can_study != _can_study:
		_can_study = can_study
		queue_redraw()
	if not GS.gameState:
		return
	var player = GS.gameState.get_opponent() if mirrored else GS.gameState.get_player()
	var valid = SS.selection_targets.has(player.get_id())
	var valid_target := SS.is_targeting_board_object() and valid
	if valid_target != _valid_target:
		_valid_target = valid_target
		queue_redraw()
	var tint = SS.INVALID_TARGET_MODULATE if SS.is_targeting_board_object() and not valid else Color.WHITE
	if modulate != tint:
		modulate = tint

func _can_drop_data(_at_position: Vector2, data: Variant) -> bool:
	return not mirrored and data is Card and is_instance_valid(data) and data.card \
		and data.card.get_canStudy() and not GS.is_waiting

func _drop_data(at_position: Vector2, data: Variant) -> void:
	# Single-color cards choose automatically. Multi-color cards switch the
	# knowledge row into selection mode and wait for an icon click.
	if not _can_drop_data(at_position, data):
		return
	var board = find_parent("GameBoard")
	GS.clear_drag()
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		GS.gameSocket.study_card(data.card.get_id())
		return
	var costs = data.card.get_knowledgeCost()
	if costs.is_empty():
		SS.selected_single.append(GS.Types.Knowledge.NONE)
		GS.gameSocket.study_card(data.card.get_id())
	elif costs.size() == 1:
		SS.selected_single.append(costs[0].get_knowledge())
		GS.gameSocket.study_card(data.card.get_id())
	else:
		SS.clear_selection_data()
		SS.selecting_card = data.card
		SS.selecting_for = SS.selection_type.KNOWLEDGE
		SS.selection_message = "Select a knowledge to gain from your information panel."
		for cost in costs:
			SS.selection_targets.append(cost.get_knowledge())

func _update_knowledge_choices() -> void:
	# The active choices glow; unavailable colors are dimmed in the same row.
	var choosing = not mirrored and SS.selecting_for == SS.selection_type.KNOWLEDGE
	var choices = SS.selection_targets if choosing else []
	if choosing == _choosing_knowledge and choices == _knowledge_choices:
		return
	_choosing_knowledge = choosing
	_knowledge_choices = choices.duplicate()
	for code in CODES:
		var available = _knowledge_choices.has(CS.to_knowledge_type(code))
		var tint = UNAVAILABLE_KNOWLEDGE_TINT if choosing and not available else Color.WHITE
		_knowledge_icons[code].self_modulate = tint
		_knowledge_labels[code].self_modulate = tint
		_knowledge_hit_areas[code].mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND if choosing and available else Control.CURSOR_ARROW
		_knowledge_hit_areas[code].tooltip_text = "Choose %s knowledge" % FACTIONS[code]["name"] if choosing and available else FACTIONS[code]["name"] + " knowledge"
	queue_redraw()

func set_touch_drop_highlight(active: bool, hovered: bool) -> void:
	if _touch_drop_active == active and _touch_drop_hovered == hovered:
		return
	_touch_drop_active = active
	_touch_drop_hovered = hovered
	queue_redraw()

func _activate_player_target() -> bool:
	if not GS.gameState or not SS.is_targeting_board_object():
		return false
	var player = GS.gameState.get_opponent() if mirrored else GS.gameState.get_player()
	var id = player.get_id()
	if SS.selection_targets.has(id):
		if SS.selected_single.has(id):
			SS.selected_single.erase(id)
		else:
			SS.selected_single.append(id)
		SS.check_smart_select()
		return true
	return false

func _gui_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		if _activate_player_target():
			accept_event()
		return
	if event is InputEventScreenTouch:
		if event.pressed:
			if _panel_touch_index == -1:
				_panel_touch_index = event.index
				_panel_touch_start = event.position
		elif event.index == _panel_touch_index:
			var start_pos := _panel_touch_start
			_panel_touch_index = -1
			if not TouchInput.is_touch_canceled(event) \
					and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD \
					and Rect2(Vector2.ZERO, size).grow(10.0).has_point(event.position):
				if _activate_player_target():
					accept_event()

func _choose_knowledge(code: String) -> bool:
	if mirrored or SS.selecting_for != SS.selection_type.KNOWLEDGE \
			or not SS.selection_targets.has(CS.to_knowledge_type(code)):
		return false
	var board = find_parent("GameBoard")
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		board.call("notify_tutorial_action", "knowledge_select", CS.to_knowledge_type(code))
	else:
		SS.selected_single.append(CS.to_knowledge_type(code))
		SS.selection_targets = []
		SS.selecting_for = SS.selection_type.NONE
		GS.gameSocket.study_card(SS.selecting_card.get_id())
	return true

func _on_knowledge_input(event: InputEvent, code: String) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		if _choose_knowledge(code):
			get_viewport().set_input_as_handled()
		return
	if event is InputEventScreenTouch:
		if event.pressed:
			_knowledge_touch_state[code] = {"index": event.index, "pos": event.position}
		elif _knowledge_touch_state.has(code) and int(_knowledge_touch_state[code]["index"]) == event.index:
			var start_pos: Vector2 = _knowledge_touch_state[code]["pos"]
			_knowledge_touch_state.erase(code)
			var hit_area: Control = _knowledge_hit_areas.get(code)
			var hit_rect := Rect2(Vector2.ZERO, hit_area.size).grow(10.0) if is_instance_valid(hit_area) else Rect2()
			if not TouchInput.is_touch_canceled(event) \
					and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD \
					and hit_rect.has_point(event.position):
				if _choose_knowledge(code):
					get_viewport().set_input_as_handled()

func _add_icon(icon_name: String, at: Vector2, dimensions: Vector2, color: Color) -> void:
	var icon := TextureRect.new()
	icon.texture = load(ICONS % icon_name)
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.modulate = color
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	icon.position = at
	icon.size = dimensions
	add_child(icon)

func _add_text(value: String, at: Vector2, dimensions: Vector2, font_size: int,
		color: Color = Color("#edece7")) -> Label:
	var label := Label.new()
	label.text = value
	label.position = at
	label.size = dimensions
	label.clip_text = true
	label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.add_theme_font_override("font", FONT)
	label.add_theme_font_size_override("font_size", font_size)
	label.add_theme_color_override("font_color", color)
	add_child(label)
	return label
