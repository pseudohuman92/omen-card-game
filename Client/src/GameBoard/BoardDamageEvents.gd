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
	var is_combat_resolution := _is_combat_resolution(previous_state, state)
	var killer_pair := _detect_killer_pair(previous_state, state, previous_cards, state_cards, damage_values, current)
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
				var attacker_cards: Array = []
				if is_combat_resolution:
					var seen_attackers := {}
					for source_card in previous_cards:
						if source_card.get_combat() and source_card.get_combat().get_attackTarget() == player_id:
							var cid := str(source_card.get_id())
							if not seen_attackers.has(cid):
								seen_attackers[cid] = true
								attacker_cards.append(source_card)
				if attacker_cards.is_empty():
					var ev := {"kind": "player", "panel": panel, "source": "", "animate_lunge": false}
					ev.merge(p_meta)
					damage_events.append(ev)
				else:
					var per_hit_events := _split_player_hits(attacker_cards, previous_cards, panel, p_before_hp, p_after_hp, p_before_sh, p_after_sh)
					for ev in per_hit_events:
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
		var other_id := ""
		if is_combat_resolution:
			var card: GS.ServerGameMessages.CardP = _find_state_card(state_cards, card_id)
			other_id = _find_blocker_for_attacker(linked_cards, card_id)
			if other_id.is_empty() and card and card.get_combat():
				other_id = card.get_combat().get_blockedAttacker()
			if other_id.is_empty():
				var previous_card = _find_state_card(previous_cards, card_id)
				if previous_card and previous_card.get_combat():
					other_id = previous_card.get_combat().get_blockedAttacker()
		elif not killer_pair.is_empty() and (card_id == str(killer_pair[0]) or card_id == str(killer_pair[1])):
			other_id = str(killer_pair[1]) if card_id == str(killer_pair[0]) else str(killer_pair[0])
		if not other_id.is_empty():
			var pair := [card_id, other_id]
			pair.sort()
			var pair_key := "%s:%s" % [pair[0], pair[1]]
			if not animated_collisions.has(pair_key):
				# Both participants deal combat or Killer damage.
				var b0: Dictionary = damage_values.get("card:" + pair[0], {})
				var a0: Dictionary = current.get("card:" + pair[0], {})
				var b1: Dictionary = damage_values.get("card:" + pair[1], {})
				var a1: Dictionary = current.get("card:" + pair[1], {})
				damage_events.append({
					"kind": "collision",
					"source": pair[0],
					"target": pair[1],
					"animate_lunge": true,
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
				"animate_lunge": false,
				"health_before": int(before.health),
				"health_after": int(after.health),
				"shield_before": int(before.shield),
				"shield_after": int(after.shield),
				"hp_delta": int(after.health) - int(before.health),
				"shield_delta": int(after.shield) - int(before.shield),
			})
	return {"values": current, "events": damage_events}

static func _is_combat_resolution(previous_state, state) -> bool:
	if previous_state == null or state == null:
		return false
	var prev_phase: int = int(previous_state.get_phase())
	var next_phase: int = int(state.get_phase())
	# If a stack item resolved (Action or non-Killer ability) while staying in the same phase,
	# that damage came from the stack item, not combat resolution.
	var prev_stack_size: int = previous_state.get_stack().size()
	var next_stack_size: int = state.get_stack().size()
	if prev_stack_size > next_stack_size and next_phase != GS.Types.Phase.MAIN_AFTER:
		return false
	var had_combat_flags := false
	for p in [previous_state.get_player(), previous_state.get_opponent()]:
		if p == null:
			continue
		for c in p.get_play():
			if c.get_combat() and (not str(c.get_combat().get_attackTarget()).is_empty() or not str(c.get_combat().get_blockedAttacker()).is_empty()):
				had_combat_flags = true
				break
	if not had_combat_flags:
		return false
	var in_combat_phase: bool = prev_phase in [
		GS.Types.Phase.ATTACK,
		GS.Types.Phase.ATTACK_PLAY,
		GS.Types.Phase.BLOCK,
		GS.Types.Phase.BLOCK_PLAY,
	]
	if in_combat_phase and (next_phase == GS.Types.Phase.MAIN_AFTER or next_phase == GS.Types.Phase.END):
		return true
	# Also allow combat when combat flags exist and no stack spell resolved.
	return true

static func _detect_killer_pair(previous_state, state, previous_cards: Array, state_cards: Array, damage_values: Dictionary, current: Dictionary) -> Array:
	if previous_state == null or state == null:
		return []
	# Check if a Killer ability resolved from the stack.
	var prev_stack: Array = previous_state.get_stack()
	var next_stack: Array = state.get_stack()
	if prev_stack.size() > next_stack.size() and not prev_stack.is_empty():
		var top_item = prev_stack[prev_stack.size() - 1]
		var desc := str(top_item.get_description()).to_lower()
		if desc.contains("killer"):
			var targets: Array = top_item.get_targets()
			if not targets.is_empty():
				var target_id := str(targets[0])
				# Find the unit that lost Killer or matches the ability source.
				for prev_card in previous_cards:
					if prev_card.get_abilityKeywords().has("Killer"):
						var cur_card = _find_state_card(state_cards, prev_card.get_id())
						if cur_card == null or not cur_card.get_abilityKeywords().has("Killer"):
							return [str(prev_card.get_id()), target_id]
	# Fallback: detect a unit that had Killer in previous_state, lost Killer and depleted in state,
	# while an enemy unit took damage in the same snapshot.
	var killer_source_id := ""
	var killer_controller := ""
	for prev_card in previous_cards:
		if prev_card.get_abilityKeywords().has("Killer"):
			var cur_card = _find_state_card(state_cards, prev_card.get_id())
			if cur_card != null and not cur_card.get_abilityKeywords().has("Killer") and cur_card.get_depleted():
				killer_source_id = str(prev_card.get_id())
				killer_controller = str(prev_card.get_controller())
				break
	if killer_source_id.is_empty():
		return []
	for prev_card in previous_cards:
		var cid := str(prev_card.get_id())
		if cid == killer_source_id or str(prev_card.get_controller()) == killer_controller:
			continue
		var k := "card:" + cid
		if damage_values.has(k) and current.has(k):
			var b: Dictionary = damage_values[k]
			var a: Dictionary = current[k]
			if int(a.health) < int(b.health) or int(a.shield) < int(b.shield):
				return [killer_source_id, cid]
	return []

static func _split_player_hits(attacker_cards: Array, previous_cards: Array, panel, before_hp: int, after_hp: int, before_sh: int, after_sh: int) -> Array[Dictionary]:
	# Allocate total shield + HP loss across individual attackers so each popup shows its own per-hit damage.
	var total_sh_loss := maxi(0, before_sh - after_sh)
	var total_hp_loss := maxi(0, before_hp - after_hp)
	var total_loss := total_sh_loss + total_hp_loss
	var weights: Array[int] = []
	var active_attackers: Array = []
	for attacker in attacker_cards:
		var combat = attacker.get_combat()
		if combat == null:
			continue
		var atk_val := maxi(0, int(combat.get_attack()))
		if atk_val <= 0:
			continue
		var blocker_id := _find_blocker_for_attacker(previous_cards, str(attacker.get_id()))
		if not blocker_id.is_empty():
			# Blocked attacker only damages defending player if it has Trample.
			if not attacker.get_abilityKeywords().has("Trample"):
				continue
			var blocker = _find_state_card(previous_cards, blocker_id)
			var blocker_absorb := 0
			if blocker != null and blocker.get_combat() != null:
				blocker_absorb = maxi(0, int(blocker.get_combat().get_health())) + maxi(0, int(blocker.get_combat().get_shield()))
			var excess := maxi(0, atk_val - blocker_absorb)
			if excess <= 0:
				continue
			atk_val = excess
		active_attackers.append(attacker)
		weights.append(atk_val)
	if active_attackers.is_empty():
		return [{
			"kind": "player",
			"panel": panel,
			"source": str(attacker_cards[0].get_id()),
			"animate_lunge": true,
			"health_before": before_hp,
			"health_after": after_hp,
			"shield_before": before_sh,
			"shield_after": after_sh,
			"hp_delta": after_hp - before_hp,
			"shield_delta": after_sh - before_sh,
		}]
	var events: Array[Dictionary] = []
	var rem_sh := total_sh_loss
	var rem_hp := total_hp_loss
	var cur_sh := before_sh
	var cur_hp := before_hp
	var rem_total := total_loss
	for i in range(active_attackers.size()):
		if rem_total <= 0:
			break
		var attacker = active_attackers[i]
		var hit_dmg := weights[i] if i < active_attackers.size() - 1 else rem_total
		hit_dmg = mini(hit_dmg, rem_total)
		if hit_dmg <= 0:
			continue
		var sh_hit := mini(rem_sh, hit_dmg)
		var hp_hit := mini(rem_hp, hit_dmg - sh_hit)
		if sh_hit <= 0 and hp_hit <= 0:
			continue
		var next_sh := cur_sh - sh_hit
		var next_hp := cur_hp - hp_hit
		events.append({
			"kind": "player",
			"panel": panel,
			"source": str(attacker.get_id()),
			"animate_lunge": true,
			"health_before": cur_hp,
			"health_after": next_hp,
			"shield_before": cur_sh,
			"shield_after": next_sh,
			"hp_delta": -hp_hit,
			"shield_delta": -sh_hit,
		})
		cur_sh = next_sh
		cur_hp = next_hp
		rem_sh -= sh_hit
		rem_hp -= hp_hit
		rem_total -= (sh_hit + hp_hit)
	if events.is_empty():
		events.append({
			"kind": "player",
			"panel": panel,
			"source": str(active_attackers[0].get_id()),
			"animate_lunge": true,
			"health_before": before_hp,
			"health_after": after_hp,
			"shield_before": before_sh,
			"shield_after": after_sh,
			"hp_delta": after_hp - before_hp,
			"shield_delta": after_sh - before_sh,
		})
	return events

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

