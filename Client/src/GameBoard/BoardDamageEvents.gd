extends RefCounted

# Derive animation events from authoritative snapshot deltas; no scene mutation.
static func collect(state, previous_state, damage_values: Dictionary, information_panels: Dictionary) -> Dictionary:
	# Infer visible hits from health/shield deltas in consecutive snapshots;
	# protobuf snapshots do not carry a separate animation instruction.
	var current := {}
	var state_cards := []
	var previous_cards := []
	var previous_play := {}
	var current_discard := {}
	if previous_state:
		for previous_player in [previous_state.get_player(), previous_state.get_opponent()]:
			if previous_player:
				previous_cards.append_array(previous_player.get_play())
				for previous_card in previous_player.get_play():
					previous_play[previous_card.get_id()] = true
	for player in [state.get_player(), state.get_opponent()]:
		if player == null:
			continue
		var player_key: String = "player:" + player.get_id()
		current[player_key] = player.get_health()
		for discarded_card in player.get_discardPile():
			current_discard[discarded_card.get_id()] = true
		for card in player.get_play() + player.get_discardPile():
			state_cards.append(card)
			if card.get_combat() != null:
				current["card:" + card.get_id()] = {
					"health": card.get_combat().get_health(),
					"shield": card.get_combat().get_shield()
				}
	var linked_cards := previous_cards + state_cards
	var animated_collisions := {}
	var damage_events: Array[Dictionary] = []
	for key in current:
		if not damage_values.has(key):
			continue
		if key.begins_with("player:"):
			if current[key] >= damage_values[key]:
				continue
			var player_id: String = key.trim_prefix("player:")
			var panel = information_panels.get("Player" if player_id == state.get_player().get_id() else "Opponent")
			if is_instance_valid(panel):
				var found_attackers := {}
				for source_card in linked_cards:
					if source_card.get_combat() and source_card.get_combat().get_attackTarget() == player_id:
						found_attackers[source_card.get_id()] = true
				if found_attackers.is_empty():
					damage_events.append({"kind": "player", "panel": panel, "source": ""})
				else:
					for attacker_id in found_attackers:
						damage_events.append({"kind": "player", "panel": panel, "source": attacker_id})
			continue
		var before: Dictionary = damage_values[key]
		var after: Dictionary = current[key]
		var card_id: String = key.trim_prefix("card:")
		if after.health >= before.health and after.shield >= before.shield \
				and not (previous_play.has(card_id) and current_discard.has(card_id)):
			continue
		var card: GS.ServerGameMessages.CardP = _find_state_card(state_cards, card_id)
		var other_id := _find_blocker_for_attacker(linked_cards, card_id)
		if other_id.is_empty() and card and card.get_combat():
			other_id = card.get_combat().get_blockedAttacker()
		if other_id.is_empty():
			var previous_card = _find_state_card(previous_cards, card_id)
			if previous_card and previous_card.get_combat():
				other_id = previous_card.get_combat().get_blockedAttacker()
		if not other_id.is_empty():
			var pair := [card_id, other_id]
			pair.sort()
			var pair_key := "%s:%s" % [pair[0], pair[1]]
			if not animated_collisions.has(pair_key):
				damage_events.append({"kind": "card", "source": pair[0], "target": pair[1]})
				damage_events.append({"kind": "card", "source": pair[1], "target": pair[0]})
				animated_collisions[pair_key] = true
		else:
			damage_events.append({"kind": "card", "source": "", "target": card_id})
	return {"values": current, "events": damage_events}

static func _find_blocker_for_attacker(cards: Array, attacker_id: String) -> String:
	for card in cards:
		if card.get_combat() and card.get_combat().get_blockedAttacker() == attacker_id:
			return card.get_id()
	return ""

static func _find_state_card(cards: Array, card_id: String):
	for card in cards:
		if card.get_id() == card_id:
			return card
	return null

