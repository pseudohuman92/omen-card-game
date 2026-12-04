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
