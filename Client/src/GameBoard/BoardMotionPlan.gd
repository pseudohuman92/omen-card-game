extends RefCounted
## Collect destination views in the same zone and child traversal order as the board.
static func destinations(zone_names: Array, find_zone: Callable) -> Dictionary:
	var result = {}
	for zone_name in zone_names:
		for view in find_zone.call(zone_name).get_children():
			var data = view.find_child("InternalContainer", true, false).card
			if data and not data.get_id().is_empty():
				result[data.get_id()] = {"zone": zone_name, "view": view, "data": data}
	return result

## Capture origins before reconciliation, including the current in-flight rectangle.
static func origins(zone_names: Array, find_zone: Callable, movement, fallback_rect: Callable) -> Dictionary:
	var result = {}
	for zone_name in zone_names:
		for view in find_zone.call(zone_name).get_children():
			var data = view.find_child("InternalContainer", true, false).card
			if data and not data.get_id().is_empty():
				var rect = movement.current_rect(data.get_id(), view) if is_instance_valid(movement) else fallback_rect.call(view)
				result[data.get_id()] = {"zone": zone_name, "rect": rect}
	return result

## Reconcile animation lifecycle in destination traversal order. The board owns the layer.
static func reconcile(board: Node, movement, previous: Dictionary, targets: Dictionary, duration: float):
	if is_instance_valid(movement):
		for id in movement.motions.keys():
			if not targets.has(id):
				movement.cancel(id)
	for id in targets:
		var target = targets[id]
		var square: bool = target.zone.ends_with("UnitArea") or target.zone.ends_with("AssetArea")
		if not previous.has(id) or previous[id].zone == target.zone:
			if is_instance_valid(movement):
				movement.refresh(id, target.data, square)
			continue
		if not is_instance_valid(movement):
			movement = preload("res://src/GameBoard/CardMovement.gd").new()
			movement.name = "CardMovement"
			board.add_child(movement)
		movement.duration = duration
		movement.animate(id, target.view, target.data, square, previous[id].rect)
	return movement
