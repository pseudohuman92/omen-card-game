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
		current[player_key] = {
			"health": player.get_health(),
			"shield": player.get_shield(),
		}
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
			var p_before = damage_values[key]
			var p_before_hp: int = int(p_before.health) if typeof(p_before) == TYPE_DICTIONARY else int(p_before)
			var p_before_sh: int = int(p_before.get("shield", 0)) if typeof(p_before) == TYPE_DICTIONARY else 0
			var p_after: Dictionary = current[key]
			var p_after_hp: int = int(p_after.health)
			var p_after_sh: int = int(p_after.shield)
			var player_id: String = key.trim_prefix("player:")
			var panel = information_panels.get("Player" if player_id == state.get_player().get_id() else "Opponent")
			if not is_instance_valid(panel):
				continue
			var p_meta := {
				"health_before": p_before_hp,
				"health_after": p_after_hp,
				"shield_before": p_before_sh,
				"shield_after": p_after_sh,
				"hp_delta": p_after_hp - p_before_hp,
				"shield_delta": p_after_sh - p_before_sh,
			}
			if p_after_hp < p_before_hp or p_after_sh < p_before_sh:
				var found_attackers := {}
				for source_card in linked_cards:
					if source_card.get_combat() and source_card.get_combat().get_attackTarget() == player_id:
						found_attackers[source_card.get_id()] = true
				if found_attackers.is_empty():
					var ev := {"kind": "player", "panel": panel, "source": ""}
					ev.merge(p_meta)
					damage_events.append(ev)
				else:
					for attacker_id in found_attackers:
						var ev := {"kind": "player", "panel": panel, "source": attacker_id}
						ev.merge(p_meta)
						damage_events.append(ev)
			elif p_after_hp > p_before_hp:
				var ev := {"kind": "player_heal", "panel": panel, "source": ""}
				ev.merge(p_meta)
				damage_events.append(ev)
			elif p_after_sh > p_before_sh:
				var ev := {"kind": "player_shield_gain", "panel": panel, "source": ""}
				ev.merge(p_meta)
				damage_events.append(ev)
			continue
		var before: Dictionary = damage_values[key]
		var after: Dictionary = current[key]
		var card_id: String = key.trim_prefix("card:")
		if after.health >= before.health and after.shield >= before.shield \
				and not (previous_play.has(card_id) and current_discard.has(card_id)):
			if after.health > before.health:
				damage_events.append({
					"kind": "card_heal",
					"source": "",
					"target": card_id,
					"health_before": int(before.health),
					"health_after": int(after.health),
					"shield_before": int(before.shield),
					"shield_after": int(after.shield),
					"hp_delta": int(after.health) - int(before.health),
					"shield_delta": int(after.shield) - int(before.shield),
				})
			elif after.shield > before.shield:
				damage_events.append({
					"kind": "card_shield_gain",
					"source": "",
					"target": card_id,
					"health_before": int(before.health),
					"health_after": int(after.health),
					"shield_before": int(before.shield),
					"shield_after": int(after.shield),
					"hp_delta": int(after.health) - int(before.health),
					"shield_delta": int(after.shield) - int(before.shield),
				})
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
				# Both participants deal combat damage simultaneously.
				var b0: Dictionary = damage_values.get("card:" + pair[0], {})
				var a0: Dictionary = current.get("card:" + pair[0], {})
				var b1: Dictionary = damage_values.get("card:" + pair[1], {})
				var a1: Dictionary = current.get("card:" + pair[1], {})
				damage_events.append({
					"kind": "collision",
					"source": pair[0],
					"target": pair[1],
					"source_hp_delta": int(a0.get("health", 0)) - int(b0.get("health", 0)),
					"source_shield_delta": int(a0.get("shield", 0)) - int(b0.get("shield", 0)),
					"source_shield_after": int(a0.get("shield", 0)),
					"target_hp_delta": int(a1.get("health", 0)) - int(b1.get("health", 0)),
					"target_shield_delta": int(a1.get("shield", 0)) - int(b1.get("shield", 0)),
					"target_shield_after": int(a1.get("shield", 0)),
				})
				animated_collisions[pair_key] = true
		else:
			damage_events.append({
				"kind": "card",
				"source": "",
				"target": card_id,
				"health_before": int(before.health),
				"health_after": int(after.health),
				"shield_before": int(before.shield),
				"shield_after": int(after.shield),
				"hp_delta": int(after.health) - int(before.health),
				"shield_delta": int(after.shield) - int(before.shield),
			})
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

