extends RefCounted

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

## Collect destination views in the same zone and child traversal order as the board.
static func destinations(zone_names: Array, find_zone: Callable) -> Dictionary:
	var result = {}
	for zone_name in zone_names:
		for view in find_zone.call(zone_name).get_children():
			var internal = view.find_child("InternalContainer", true, false)
			var data = internal.card if internal != null else null
			if data and not data.get_id().is_empty():
				var transformed: bool = data.has_method("get_transformed") and bool(data.call("get_transformed"))
				var entry := {
					"zone": zone_name,
					"view": view,
					"data": data,
					"transformed": transformed,
				}
				var stack_ids: Array = view.get_meta("stack_card_ids", []) if view.has_meta("stack_card_ids") else []
				if stack_ids.size() > 1:
					for sid in stack_ids:
						result[str(sid)] = entry
				else:
					result[data.get_id()] = entry
	return result

## Capture origins before reconciliation, including the current in-flight rectangle.
static func origins(zone_names: Array, find_zone: Callable, movement, fallback_rect: Callable) -> Dictionary:
	var result = {}
	for zone_name in zone_names:
		for view in find_zone.call(zone_name).get_children():
			var internal = view.find_child("InternalContainer", true, false)
			var data = internal.card if internal != null else null
			if data and not data.get_id().is_empty():
				var rect = movement.current_rect(data.get_id(), view) if is_instance_valid(movement) else fallback_rect.call(view)
				var transformed: bool = data.has_method("get_transformed") and bool(data.call("get_transformed"))
				var entry := {
					"zone": zone_name,
					"rect": rect,
					"data": data,
					"transformed": transformed,
				}
				var stack_ids: Array = view.get_meta("stack_card_ids", []) if view.has_meta("stack_card_ids") else []
				if stack_ids.size() > 1:
					for sid in stack_ids:
						result[str(sid)] = entry
				else:
					result[data.get_id()] = entry
	return result

static func _ensure_movement(board: Node, movement):
	if not is_instance_valid(movement):
		movement = preload("res://src/GameBoard/CardMovement.gd").new()
		movement.name = "CardMovement"
		board.add_child(movement)
	return movement

## Reconcile animation lifecycle in destination traversal order. The board owns the layer.
static func reconcile(board: Node, movement, previous: Dictionary, targets: Dictionary, duration: float, context: Dictionary = {}):
	var had_previous: bool = not previous.is_empty()
	if is_instance_valid(movement):
		for id in movement.motions.keys():
			if not targets.has(id):
				movement.cancel(id)
	var effective_duration := MotionTokens.duration(duration)
	var deck_rect: Rect2 = context.get("player_deck_rect", Rect2())
	var draw_index := 0
	var stack_resolved := false
	var stack_rect: Rect2 = context.get("stack_top_rect", Rect2())

	# Handle cards that vanished from previous zones (Study, Purge, Stack resolve).
	if had_previous and duration > 0.0 and effective_duration > 0.0:
		var studied_now: bool = bool(context.get("player_studied", false))
		var study_target: Vector2 = context.get("player_info_center", Vector2.ZERO)
		for prev_id in previous:
			var prev = previous[prev_id]
			if prev.zone == "Stack" and (not targets.has(prev_id) or targets[prev_id].zone != "Stack"):
				stack_resolved = true
			if targets.has(prev_id):
				continue
			var prev_data = prev.get("data", null)
			var prev_rect: Rect2 = prev.get("rect", Rect2())
			if prev_data == null or prev_rect.size.x <= 1.0 or prev_rect.size.y <= 1.0:
				continue
			if prev.zone == "PlayerHand" and studied_now and study_target != Vector2.ZERO:
				movement = _ensure_movement(board, movement)
				movement.animate_study(prev_data, prev_rect, study_target, MotionTokens.faction_color_for_card(prev_data))
			elif prev.zone in ["PlayerUnitArea", "PlayerAssetArea", "OpponentUnitArea", "OpponentAssetArea", "PlayerHand"]:
				movement = _ensure_movement(board, movement)
				movement.animate_purge(prev_data, prev_rect, MotionTokens.faction_color_for_card(prev_data))

	if stack_resolved and duration > 0.0 and effective_duration > 0.0 and stack_rect.size.x > 1.0:
		movement = _ensure_movement(board, movement)
		if is_instance_valid(movement.get_vfx_overlay()):
			MotionTokens.spawn_ring_pulse(movement.get_vfx_overlay(), stack_rect.get_center(), minf(stack_rect.size.x, stack_rect.size.y) * 0.45, MotionTokens.DEFAULT_ACCENT, 0.16)

	for id in targets:
		var target = targets[id]
		var square: bool = target.zone.ends_with("UnitArea") or target.zone.ends_with("AssetArea")
		if previous.has(id) and previous[id].zone == target.zone:
			if is_instance_valid(movement):
				movement.refresh(id, target.data, square)
			# Detect in-place Transform (transformed: false -> true).
			if duration > 0.0 and effective_duration > 0.0 and bool(target.get("transformed", false)) and not bool(previous[id].get("transformed", false)):
				movement = _ensure_movement(board, movement)
				movement.animate_flip(target.view, MotionTokens.faction_color_for_card(target.data), MotionTokens.DRAMATIC, true)
			continue
		if not previous.has(id):
			if is_instance_valid(movement):
				movement.refresh(id, target.data, square)
			# Detect OpponentHand newly revealed card (OMEN-REVEAL-001).
			if had_previous and duration > 0.0 and effective_duration > 0.0 and target.zone == "OpponentHand":
				movement = _ensure_movement(board, movement)
				movement.animate_flip(target.view, MotionTokens.DEFAULT_ACCENT, 0.22, false)
			# Detect Deck -> PlayerHand draw after initial deal (only when deck count decreased).
			elif had_previous and duration > 0.0 and effective_duration > 0.0 and target.zone == "PlayerHand" and bool(context.get("player_drew", false)) and deck_rect.size.x > 1.0 and deck_rect.size.y > 1.0:
				movement = _ensure_movement(board, movement)
				movement.duration = duration
				movement.animate(id, target.view, target.data, false, deck_rect, {
					"target_zone": target.zone,
					"delay": float(draw_index) * MotionTokens.DRAW_STAGGER,
				})
				draw_index += 1
			continue
		movement = _ensure_movement(board, movement)
		movement.duration = duration
		movement.animate(id, target.view, target.data, square, previous[id].rect, {"target_zone": target.zone})
	return movement
