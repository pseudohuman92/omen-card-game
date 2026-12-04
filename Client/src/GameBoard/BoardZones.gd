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
