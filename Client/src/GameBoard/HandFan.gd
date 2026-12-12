extends "res://src/GameBoard/CardContainer.gd"

# Positions hand cards on an arc while retaining the CardContainer's stable
# card views. Fan direction and rotation offset mirror the opponent's hand.

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

@export var fan_direction := 1.0
@export_range(0.0, 0.7, 0.01) var overlap_ratio := 0.36
@export var maximum_angle_degrees := 18.0
@export var arc_height := 24.0
@export var card_rotation_offset_degrees := 0.0

var _reflow_tweens := {}
var _custom_hand_order: Array[String] = []
var _has_custom_order := false

func _ready():
	resized.connect(queue_sort)
	queue_sort()

func is_player_hand() -> bool:
	return name == "PlayerHand"

func apply_custom_order(cards: Array) -> Array:
	if not is_player_hand() or cards.is_empty():
		if is_player_hand() and cards.is_empty():
			_custom_hand_order.clear()
			_has_custom_order = false
		return cards
	if not _has_custom_order:
		return cards
	var by_id := {}
	var incoming_ids: Array[String] = []
	for card in cards:
		if card == null or not card.has_method("get_id"):
			return cards
		var cid := str(card.get_id())
		if cid.is_empty():
			return cards
		by_id[cid] = card
		incoming_ids.append(cid)
	var next_order: Array[String] = []
	for existing_id in _custom_hand_order:
		if by_id.has(existing_id):
			next_order.append(existing_id)
	for cid in incoming_ids:
		if not next_order.has(cid):
			next_order.append(cid)
	_custom_hand_order = next_order
	var ordered: Array = []
	for cid in _custom_hand_order:
		ordered.append(by_id[cid])
	return ordered

func get_custom_hand_order() -> Array[String]:
	return _custom_hand_order.duplicate()

func reorder_card(card_id: String, target_index: int) -> bool:
	if not is_player_hand() or card_id.is_empty():
		return false
	if _custom_hand_order.is_empty():
		for child in get_children():
			var internal = child.find_child("InternalContainer", true, false)
			if internal != null and internal.card != null:
				_custom_hand_order.append(str(internal.card.get_id()))
	var current_index := _custom_hand_order.find(card_id)
	if current_index == -1:
		return false
	var clamped_target := clampi(target_index, 0, _custom_hand_order.size() - 1)
	if clamped_target == current_index:
		return false
	_custom_hand_order.remove_at(current_index)
	_custom_hand_order.insert(clamped_target, card_id)
	_has_custom_order = true
	var view = _views.get("card:" + card_id, null)
	if is_instance_valid(view) and view.get_parent() == self:
		move_child(view, clamped_target)
	queue_sort()
	return true

func target_index_for_local_x(local_x: float) -> int:
	var count := get_child_count()
	if count <= 1:
		return 0
	var card_size := _card_dimensions()
	var spacing := card_size.x * (1.0 - overlap_ratio)
	if size.x >= card_size.x:
		spacing = minf(spacing, (size.x - card_size.x) / (count - 1))
	var fan_width := card_size.x + spacing * (count - 1)
	var start_x := maxf(0.0, (size.x - fan_width) * 0.5)
	if spacing <= 0.01:
		return 0
	var raw_idx := roundi((local_x - start_x - card_size.x * 0.5) / spacing)
	return clampi(raw_idx, 0, count - 1)

func _can_drop_data(_at_position: Vector2, data: Variant) -> bool:
	if not is_player_hand() or GS.is_waiting or SS.is_selecting():
		return false
	if not (data is Card) or not is_instance_valid(data) or data.card == null:
		return false
	return data.find_parent("PlayerHand") == self

func _drop_data(at_position: Vector2, data: Variant) -> void:
	if not _can_drop_data(at_position, data):
		return
	var card_id := str(data.card.get_id())
	var idx := target_index_for_local_x(at_position.x)
	GS.clear_drag()
	reorder_card(card_id, idx)

func sync_cards(cards, square=false, setup=true):
	var ordered: Array = apply_custom_order(cards) if (is_player_hand() and setup) else cards
	var created = super.sync_cards(ordered, square, setup)
	queue_sort()
	return created

func _notification(what):
	if what == NOTIFICATION_SORT_CHILDREN:
		_layout_fan()

func _get_minimum_size() -> Vector2:
	var count = get_child_count()
	if count == 0:
		return Vector2.ZERO
	var card_size = _card_dimensions()
	var spacing = card_size.x * (1.0 - overlap_ratio)
	return Vector2(card_size.x + spacing * (count - 1), card_size.y + arc_height)

const BoardHudLayout = preload("res://src/GameBoard/BoardHudLayout.gd")

func _physical_window_size() -> Vector2:
	if DisplayServer.get_name() == "headless":
		return Vector2.ZERO
	var win := get_window()
	if win != null and win.size.x > 0 and win.size.y > 0:
		return Vector2(win.size)
	return Vector2.ZERO

func _card_dimensions() -> Vector2:
	if is_player_hand() and is_inside_tree():
		var vp := get_viewport_rect().size
		var phys := _physical_window_size()
		if vp.x > 1.0 and vp.y > 1.0 and BoardHudLayout.is_compact_mobile_viewport(vp, phys):
			var metrics := BoardHudLayout.compute_player_hand_metrics(vp, O.card_height, O.card_aspect_ratio, phys)
			return metrics["card_size"]
	return _first_card_dimensions(Vector2(150.0, 210.0))

func _effective_overlap_ratio() -> float:
	if is_player_hand() and is_inside_tree():
		var vp := get_viewport_rect().size
		var phys := _physical_window_size()
		if vp.x > 1.0 and vp.y > 1.0 and BoardHudLayout.is_compact_mobile_viewport(vp, phys):
			return minf(overlap_ratio, 0.24)
	return overlap_ratio

func _reflow_duration() -> float:
	if MotionTokens.is_reduced_motion():
		return 0.0
	var board = find_parent("GameBoard")
	if is_instance_valid(board) and board.get("card_move_duration") != null and float(board.get("card_move_duration")) <= 0.0:
		return 0.0
	return MotionTokens.duration(0.18)

func _layout_fan():
	# Compress spacing to the available width; rotate about the lower edge for
	# the player and about the center for a 180-degree opponent fan.
	var cards = get_children()
	var count = cards.size()
	if count == 0:
		return
	var card_size = _card_dimensions()
	var eff_overlap = _effective_overlap_ratio()
	var spacing = card_size.x * (1.0 - eff_overlap)
	if count > 1 and size.x >= card_size.x:
		spacing = minf(spacing, (size.x - card_size.x) / (count - 1))
	var fan_width = card_size.x + spacing * (count - 1)
	var start_x = maxf(0.0, (size.x - fan_width) * 0.5)
	var spread = maxf(1.0, (count - 1) * 0.5)
	var center_pivot = is_equal_approx(fposmod(card_rotation_offset_degrees, 360.0), 180.0)
	var reflow_d := _reflow_duration()
	var is_compact_player := is_player_hand() and is_inside_tree() \
		and BoardHudLayout.is_compact_mobile_viewport(get_viewport_rect().size, _physical_window_size())
	for index in range(count):
		var card = cards[index] as Control
		if is_compact_player:
			card.custom_minimum_size = card_size
		card.size = card_size
		var internal = card.find_child("InternalContainer", true, false)
		var revealed_opponent_card: bool = center_pivot and fan_direction < 0.0 and internal != null and internal.card != null
		var fan_position = (index - (count - 1) * 0.5) / spread
		var edge = absf(fan_position)
		var target_pos: Vector2
		var target_rot: float
		if revealed_opponent_card:
			# Keep revealed opponent-hand cards upright with their top half (name, cost, art)
			# visible inside the existing half-height resting opponent hand strip.
			card.pivot_offset = card_size * 0.5
			target_pos = Vector2(start_x + index * spacing, card_size.y * 0.5 + 4.0 + arc_height * 0.35 * edge * edge)
			target_rot = deg_to_rad(maximum_angle_degrees * fan_position * fan_direction)
		else:
			card.pivot_offset = card_size * 0.5 if center_pivot else Vector2(card_size.x * 0.5, card_size.y)
			target_pos = Vector2(start_x + index * spacing, arc_height * edge * edge * fan_direction)
			target_rot = deg_to_rad(maximum_angle_degrees * fan_position * fan_direction + card_rotation_offset_degrees)
		card.z_index = index
		var card_key := card.get_instance_id()
		var had_layout := card.has_meta("_omen_fan_laid_out")
		var prev_tween = _reflow_tweens.get(card_key, null)
		if prev_tween is Tween and prev_tween.is_valid():
			prev_tween.kill()
			_reflow_tweens.erase(card_key)
		var should_tween: bool = had_layout and reflow_d > 0.0 and card.modulate.a > 0.01 \
			and (card.position.distance_to(target_pos) > 0.5 or absf(card.rotation - target_rot) > 0.003)
		if should_tween:
			var tw := create_tween().set_parallel(true)
			tw.set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
			tw.tween_property(card, "position", target_pos, reflow_d)
			tw.tween_property(card, "rotation", target_rot, reflow_d)
			_reflow_tweens[card_key] = tw
		else:
			card.position = target_pos
			card.rotation = target_rot
		card.set_meta("_omen_fan_laid_out", true)
