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
			values.append(card.to_bytes() if card != null else PackedByteArray())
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

const PlayAreaStacking = preload("res://src/GameBoard/PlayAreaStacking.gd")

## Reconcile one zone, returning newly created views or null for an unchanged zone.
static func reconcile(zone, node_name, cards, square, setup, cache):
	var ordered_cards: Array = cards
	if node_name == "PlayerHand" and setup and is_instance_valid(zone) and zone.has_method("apply_custom_order"):
		ordered_cards = zone.apply_custom_order(cards)
	if PlayAreaStacking.is_stackable_zone(str(node_name)) and square and setup:
		var ctx := PlayAreaStacking.build_selection_context()
		var stack_sig := PlayAreaStacking.signature(ordered_cards, ctx)
		if cache.get(node_name) == stack_sig and zone.get_child_count() == stack_sig.size():
			var groups := PlayAreaStacking.group_cards(ordered_cards, ctx)
			var reps: Array = []
			for g in groups:
				reps.append(g["representative"])
			refresh_references(zone, reps, false)
			return null
		var created_stacked = zone.sync_cards(ordered_cards, square, setup)
		cache[node_name] = stack_sig
		return created_stacked
	var values = signature(ordered_cards, setup)
	if cache.get(node_name) == values and zone.get_child_count() == ordered_cards.size():
		if setup:
			refresh_references(zone, ordered_cards, node_name == "Stack")
		return null
	var created = zone.sync_cards(ordered_cards, square, setup)
	cache[node_name] = values
	return created

const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")

## Project public and hidden player zones in the original reconciliation order.
static func sync_player_zones(player, prefix, sync_zone: Callable) -> void:
	if prefix == "Opponent":
		var hand_size: int = player.get_handSize() if player else 0
		var revealed: Array = player.get_hand() if player else []
		var hand: Array = []
		for card in revealed:
			if hand.size() < hand_size:
				hand.append(card)
		while hand.size() < hand_size:
			hand.append(null)
		sync_zone.call("OpponentHand", hand, false, not revealed.is_empty())
	else:
		var revealed_self: Array = player.get_hand() if player else []
		var self_hand_size: int = player.get_handSize() if player else 0
		if SocialStateStore.is_spectating() or self_hand_size > revealed_self.size():
			var target_size: int = maxi(self_hand_size, revealed_self.size())
			var hidden_hand: Array = []
			for card in revealed_self:
				if hidden_hand.size() < target_size:
					hidden_hand.append(card)
			while hidden_hand.size() < target_size:
				hidden_hand.append(null)
			sync_zone.call("PlayerHand", hidden_hand, false, not revealed_self.is_empty())
		else:
			sync_zone.call("PlayerHand", revealed_self)
	var zones = partition_play(player.get_play() if player else [])
	sync_zone.call(prefix + "UnitArea", zones.units, true)
	sync_zone.call(prefix + "AssetArea", zones.assets, true)
	var discarded = player.get_discardPile() if player else []
	sync_zone.call(prefix + "Discard", [discarded.back()] if discarded else [])
