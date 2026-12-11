extends RefCounted
class_name GameStateDeltaApplier

## Pure, deterministic applier for GameStateDeltaP onto a GameStateP snapshot.
## Handles cross-module godobuf generated classes (ServerMessages.GameStateP,
## ServerGameMessages.GameStateP, Types.GameStateP) seamlessly while keeping
## same-module delta application O(ops) via structural shallow cloning.

const ServerGameMessages = preload("res://src/proto/ServerGameMessages.gd")
const Types = preload("res://src/proto/Types.gd")


static func apply(base_state, delta):
	if base_state == null or delta == null:
		return null
	if base_state.get_id() != delta.get_gameId():
		return null
	if base_state.get_revision() != delta.get_baseRevision():
		return null

	# Target the same proto module as the incoming delta when possible so
	# repeated CardP/KnowledgeGroup typed arrays match without conversion.
	var target_state_script = ServerGameMessages.GameStateP if delta is ServerGameMessages.GameStateDeltaP else Types.GameStateP
	var same_module: bool = base_state.get_script() == target_state_script
	var next_state = _shallow_clone_state(base_state, target_state_script, same_module)
	next_state.set_revision(delta.get_newRevision())

	for op in delta.get_ops():
		if op.has_header():
			var h = op.get_header()
			next_state.set_phase(h.get_phase())
			next_state.set_turnPlayer(h.get_turnPlayer())
			next_state.set_activePlayer(h.get_activePlayer())
		elif op.has_combatRoster():
			var c = op.get_combatRoster()
			next_state.get_attackers().clear()
			for att in c.get_attackers():
				next_state.add_attackers(att)
			next_state.get_blockers().clear()
			for blk in c.get_blockers():
				next_state.add_blockers(blk)
		elif op.has_player():
			_apply_player_delta(next_state, op.get_player())
		elif op.has_cardRemove():
			var rem = op.get_cardRemove()
			if not _remove_card(next_state, rem.get_side(), rem.get_zone(), rem.get_cardId()):
				return null
		elif op.has_cardMove():
			var mv = op.get_cardMove()
			var moved = _extract_card(next_state, mv.get_fromSide(), mv.get_fromZone(), mv.get_cardId())
			if moved == null:
				return null
			if mv.get_patch() != null:
				moved = _clone_card(moved)
				_apply_card_patch(moved, mv.get_patch())
			_insert_card(next_state, mv.get_toSide(), mv.get_toZone(), mv.get_toIndex(), moved)
		elif op.has_cardPatch():
			var patch = op.get_cardPatch()
			if not _patch_card(next_state, patch):
				return null
		elif op.has_cardUpsert():
			var upsert = op.get_cardUpsert()
			_upsert_card(next_state, upsert.get_side(), upsert.get_zone(), upsert.get_index(), upsert.get_card())
		elif op.has_zoneReorder():
			var reorder = op.get_zoneReorder()
			if not _reorder_zone(next_state, reorder.get_side(), reorder.get_zone(), reorder.get_cardIds()):
				return null
		else:
			return null

	return next_state


static func _copy_typed_array(src_arr: Array, dst_arr: Array, add_fn: Callable, same_module: bool) -> void:
	if same_module:
		dst_arr.append_array(src_arr)
	else:
		for item in src_arr:
			var dst = add_fn.call()
			dst.from_bytes(item.to_bytes())


static func _shallow_clone_state(src, target_state_script, same_module: bool):
	var dst = target_state_script.new()
	if not src.get_id().is_empty():
		dst.set_id(src.get_id())
	if src.get_phase() != 0:
		dst.set_phase(src.get_phase())
	if not src.get_turnPlayer().is_empty():
		dst.set_turnPlayer(src.get_turnPlayer())
	if not src.get_activePlayer().is_empty():
		dst.set_activePlayer(src.get_activePlayer())
	if src.get_revision() != 0:
		dst.set_revision(src.get_revision())
	for att in src.get_attackers():
		dst.add_attackers(att)
	for blk in src.get_blockers():
		dst.add_blockers(blk)
	_copy_typed_array(src.get_stack(), dst.get_stack(), dst.add_stack, same_module)
	if src.get_player() != null:
		_shallow_clone_player(src.get_player(), dst.new_player(), same_module)
	if src.get_opponent() != null:
		_shallow_clone_player(src.get_opponent(), dst.new_opponent(), same_module)
	return dst


static func _shallow_clone_player(src, dst, same_module: bool) -> void:
	if not src.get_id().is_empty():
		dst.set_id(src.get_id())
	if not src.get_username().is_empty():
		dst.set_username(src.get_username())
	if src.get_deckSize() != 0:
		dst.set_deckSize(src.get_deckSize())
	if src.get_energy() != 0:
		dst.set_energy(src.get_energy())
	if src.get_maxEnergy() != 0:
		dst.set_maxEnergy(src.get_maxEnergy())
	if src.get_shield() != 0:
		dst.set_shield(src.get_shield())
	if src.get_handSize() != 0:
		dst.set_handSize(src.get_handSize())
	if src.get_health() != 0:
		dst.set_health(src.get_health())
	if src.get_time() != 0:
		dst.set_time(src.get_time())
	if src.get_freePlayCredits() != 0:
		dst.set_freePlayCredits(src.get_freePlayCredits())
	if src.get_studiesLeft() != 0:
		dst.set_studiesLeft(src.get_studiesLeft())
	if src.get_debt() != 0:
		dst.set_debt(src.get_debt())
	_copy_typed_array(src.get_hand(), dst.get_hand(), dst.add_hand, same_module)
	_copy_typed_array(src.get_play(), dst.get_play(), dst.add_play, same_module)
	_copy_typed_array(src.get_discardPile(), dst.get_discardPile(), dst.add_discardPile, same_module)
	_copy_typed_array(src.get_knowledgePool(), dst.get_knowledgePool(), dst.add_knowledgePool, same_module)
	_copy_typed_array(src.get_deckColors(), dst.get_deckColors(), dst.add_deckColors, same_module)


static func _apply_player_delta(state, pd) -> void:
	var p = state.get_player() if pd.get_side() == Types.DeltaSide.DELTA_SIDE_SELF else state.get_opponent()
	if p == null:
		return
	if pd.get_deckSize() != null:
		p.set_deckSize(pd.get_deckSize().get_value())
	if pd.get_energy() != null:
		p.set_energy(pd.get_energy().get_value())
	if pd.get_maxEnergy() != null:
		p.set_maxEnergy(pd.get_maxEnergy().get_value())
	if pd.get_shield() != null:
		p.set_shield(pd.get_shield().get_value())
	if pd.get_handSize() != null:
		p.set_handSize(pd.get_handSize().get_value())
	if pd.get_health() != null:
		p.set_health(pd.get_health().get_value())
	if pd.get_time() != null:
		p.set_time(pd.get_time().get_value())
	if pd.get_freePlayCredits() != null:
		p.set_freePlayCredits(pd.get_freePlayCredits().get_value())
	if pd.get_studiesLeft() != null:
		p.set_studiesLeft(pd.get_studiesLeft().get_value())
	if pd.get_debt() != null:
		p.set_debt(pd.get_debt().get_value())
	if pd.get_knowledgePool() != null:
		p.get_knowledgePool().clear()
		for entry in pd.get_knowledgePool().get_entries():
			var dst = p.add_knowledgePool()
			dst.from_bytes(entry.to_bytes())
	if pd.get_deckColors() != null:
		p.get_deckColors().clear()
		for entry in pd.get_deckColors().get_entries():
			var dst = p.add_deckColors()
			dst.from_bytes(entry.to_bytes())


static func _apply_card_patch(card, patch) -> void:
	if patch.get_depleted() != null:
		card.set_depleted(patch.get_depleted().get_value())
	if patch.get_marked() != null:
		card.set_marked(patch.get_marked().get_value())
	if patch.get_zoneName() != null:
		card.set_Zone(patch.get_zoneName().get_value())
	if patch.get_controller() != null:
		card.set_controller(patch.get_controller().get_value())
	if patch.get_counters() != null:
		card.get_counters().clear()
		for item in patch.get_counters().get_values():
			var dst = card.add_counters()
			dst.from_bytes(item.to_bytes())
	if patch.get_targets() != null:
		card.get_targets().clear()
		for item in patch.get_targets().get_values():
			card.add_targets(item)
	if patch.get_attachments() != null:
		card.get_attachments().clear()
		for item in patch.get_attachments().get_values():
			card.add_attachments(item)
	if patch.get_abilityKeywords() != null:
		card.get_abilityKeywords().clear()
		for item in patch.get_abilityKeywords().get_values():
			card.add_abilityKeywords(item)
	if patch.get_numberedKeywords() != null:
		card.get_numberedKeywords().clear()
		for item in patch.get_numberedKeywords().get_values():
			var dst = card.add_numberedKeywords()
			dst.from_bytes(item.to_bytes())

	if patch.get_playable() != null:
		var dst = card.new_playable()
		dst.from_bytes(patch.get_playable().to_bytes())
	elif patch.get_clearPlayable() != null and patch.get_clearPlayable().get_value():
		card.clear_playable()

	if patch.get_studiable() != null:
		var dst = card.new_studiable()
		dst.from_bytes(patch.get_studiable().to_bytes())
	elif patch.get_clearStudiable() != null and patch.get_clearStudiable().get_value():
		card.clear_studiable()

	if patch.get_activatable() != null:
		var dst = card.new_activatable()
		dst.from_bytes(patch.get_activatable().to_bytes())
	elif patch.get_clearActivatable() != null and patch.get_clearActivatable().get_value():
		card.clear_activatable()

	if patch.get_damagable() != null:
		var dst = card.new_damagable()
		dst.from_bytes(patch.get_damagable().to_bytes())
	elif patch.get_clearDamagable() != null and patch.get_clearDamagable().get_value():
		card.clear_damagable()

	if patch.get_transforming() != null:
		var dst = card.new_transforming()
		dst.from_bytes(patch.get_transforming().to_bytes())
	elif patch.get_clearTransforming() != null and patch.get_clearTransforming().get_value():
		card.clear_transforming()


static func _clone_card(card):
	var copy = card.get_script().new()
	copy.from_bytes(card.to_bytes())
	return copy


static func _zone_array(state, side: int, zone: int):
	if zone == Types.DeltaZone.DELTA_ZONE_STACK:
		return state.get_stack()
	var p = state.get_player() if side == Types.DeltaSide.DELTA_SIDE_SELF else state.get_opponent()
	if p == null:
		return null
	match zone:
		Types.DeltaZone.DELTA_ZONE_HAND:
			return p.get_hand()
		Types.DeltaZone.DELTA_ZONE_PLAY:
			return p.get_play()
		Types.DeltaZone.DELTA_ZONE_DISCARD_PILE:
			return p.get_discardPile()
		_:
			return null


static func _remove_card(state, side: int, zone: int, card_id: String) -> bool:
	return _extract_card(state, side, zone, card_id) != null


static func _extract_card(state, side: int, zone: int, card_id: String):
	var cards = _zone_array(state, side, zone)
	if cards == null:
		return null
	for i in range(cards.size()):
		if cards[i].get_id() == card_id:
			var removed = cards[i]
			cards.remove_at(i)
			return removed
	return null


static func _insert_card(state, side: int, zone: int, index: int, card) -> void:
	var cards = _zone_array(state, side, zone)
	if cards == null:
		return
	if index >= 0 and index <= cards.size():
		cards.insert(index, card)
	else:
		cards.append(card)


static func _upsert_card(state, side: int, zone: int, index: int, card) -> void:
	var cards = _zone_array(state, side, zone)
	if cards == null:
		return
	var copy = _clone_card(card)
	for i in range(cards.size()):
		if cards[i].get_id() == copy.get_id():
			cards[i] = copy
			return
	if index >= 0 and index <= cards.size():
		cards.insert(index, copy)
	else:
		cards.append(copy)


static func _patch_card(state, patch) -> bool:
	var cards = _zone_array(state, patch.get_side(), patch.get_zone())
	if cards == null:
		return false
	for i in range(cards.size()):
		if cards[i].get_id() == patch.get_cardId():
			var updated = _clone_card(cards[i])
			_apply_card_patch(updated, patch)
			cards[i] = updated
			return true
	return false


static func _reorder_zone(state, side: int, zone: int, card_ids: Array) -> bool:
	var cards = _zone_array(state, side, zone)
	if cards == null or cards.size() != card_ids.size():
		return false
	var by_id := {}
	for card in cards:
		by_id[card.get_id()] = card
	var seen := {}
	var reordered: Array = []
	for id in card_ids:
		if not by_id.has(id) or seen.has(id):
			return false
		seen[id] = true
		reordered.append(by_id[id])
	cards.clear()
	for c in reordered:
		cards.append(c)
	return true
