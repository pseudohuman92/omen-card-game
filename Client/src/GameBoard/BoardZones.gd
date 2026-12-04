extends RefCounted
## Pure partition of authoritative battlefield cards into presentation zones.

static func partition_play(cards: Array) -> Dictionary:
	var units = []
	var assets = []
	for card in cards:
		if card.get_types().has("Unit"):
			units.append(card)
		else:
			assets.append(card)
	return {"units": units, "assets": assets}

## Serialization keys preserve order and avoid rebuilding unchanged views.
static func signature(cards: Array, setup: bool) -> Array:
	var values = []
	if setup:
		for card in cards:
			values.append(card.to_bytes())
	else:
		values.append(cards.size())
	return values

## Refresh references only; callers must establish matching signatures and counts.
static func refresh_references(zone: Node, cards: Array, reverse_order: bool) -> void:
	var ordered = cards.duplicate()
	if reverse_order:
		ordered.reverse()
	for i in range(ordered.size()):
		zone.get_child(i).find_child("InternalContainer", true, false).card = ordered[i]

## Reconcile one zone, returning newly created views or null for an unchanged zone.
static func reconcile(zone, node_name, cards, square, setup, cache):
	var values = signature(cards, setup)
	if cache.get(node_name) == values and zone.get_child_count() == cards.size():
		if setup:
			refresh_references(zone, cards, node_name == "Stack")
		return null
	var created = zone.sync_cards(cards, square, setup)
	cache[node_name] = values
	return created
