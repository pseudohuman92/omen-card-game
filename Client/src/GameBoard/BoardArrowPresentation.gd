extends RefCounted
## Reconcile target arrows without replacing unchanged relationships.

static func reconcile(board: Node, targets, block, store, draw: Callable):
	var desired = {}
	for pair in targets:
		desired[JSON.stringify(pair)] = pair
	var existing = {}
	for arrow in store.duplicate():
		var key = JSON.stringify([arrow.get_meta("start_id"), arrow.get_meta("end_id")])
		if desired.has(key) and not existing.has(key):
			existing[key] = arrow
		else:
			store.erase(arrow)
			board.remove_child(arrow)
			arrow.queue_free()
	for key in desired:
		if not existing.has(key):
			var pair = desired[key]
			draw.call(pair[0], pair[1], Color("80bddb") if block else Color("e5c180"), store)

