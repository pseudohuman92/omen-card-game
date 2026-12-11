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

func _ready():
	resized.connect(queue_sort)
	queue_sort()

func sync_cards(cards, square=false, setup=true):
	var created = super.sync_cards(cards, square, setup)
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

func _card_dimensions() -> Vector2:
	return _first_card_dimensions(Vector2(150.0, 210.0))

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
	var spacing = card_size.x * (1.0 - overlap_ratio)
	if count > 1 and size.x >= card_size.x:
		spacing = minf(spacing, (size.x - card_size.x) / (count - 1))
	var fan_width = card_size.x + spacing * (count - 1)
	var start_x = maxf(0.0, (size.x - fan_width) * 0.5)
	var spread = maxf(1.0, (count - 1) * 0.5)
	var center_pivot = is_equal_approx(fposmod(card_rotation_offset_degrees, 360.0), 180.0)
	var reflow_d := _reflow_duration()
	for index in range(count):
		var card = cards[index] as Control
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
