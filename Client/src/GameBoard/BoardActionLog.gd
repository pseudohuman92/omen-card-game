extends RefCounted
## Pure authoritative snapshot differ that records public match events for the
## in-match Action Log. NEVER inspects hidden opponent zones (opponent hand
## contents, deck order, or facedown card identities).

const MAX_ENTRIES := 200

var entries: Array[Dictionary] = []
var turn_number: int = 0
var _last_turn_player: String = ""
var _initialized: bool = false
var player_cards_played: int = 0
var opponent_cards_played: int = 0
var player_damage_dealt: int = 0
var opponent_damage_dealt: int = 0
var player_purged_cards: Array = []
var opponent_purged_cards: Array = []
var _purged_ids: Dictionary = {}

func reset() -> void:
	entries.clear()
	turn_number = 0
	_last_turn_player = ""
	_initialized = false
	player_cards_played = 0
	opponent_cards_played = 0
	player_damage_dealt = 0
	opponent_damage_dealt = 0
	player_purged_cards.clear()
	opponent_purged_cards.clear()
	_purged_ids.clear()

func get_match_summary() -> Dictionary:
	return {
		"turns": maxi(1, turn_number),
		"player_cards_played": player_cards_played,
		"opponent_cards_played": opponent_cards_played,
		"player_damage_dealt": player_damage_dealt,
		"opponent_damage_dealt": opponent_damage_dealt,
		"player_purged_count": player_purged_cards.size(),
		"opponent_purged_count": opponent_purged_cards.size(),
	}

func get_purged_cards(is_opponent: bool) -> Array:
	return opponent_purged_cards.duplicate() if is_opponent else player_purged_cards.duplicate()

func _record_purged_card(card, player, opponent) -> void:
	if card == null or not card.has_method("get_id"):
		return
	var cid := str(card.get_id())
	if cid.is_empty() or _purged_ids.has(cid):
		return
	_purged_ids[cid] = true
	var ctrl := str(card.get_controller()) if card.has_method("get_controller") else ""
	if opponent != null and ctrl == str(opponent.get_id()):
		opponent_purged_cards.append(card)
	else:
		player_purged_cards.append(card)

func record_snapshot(previous_state, new_state) -> Array[Dictionary]:
	var added: Array[Dictionary] = []
	if new_state == null:
		return added
	var player = new_state.get_player()
	var opponent = new_state.get_opponent()
	if player == null or opponent == null:
		return added

	var next_turn := str(new_state.get_turnPlayer())
	if not _initialized or previous_state == null:
		_initialized = true
		turn_number = 1
		_last_turn_player = next_turn
		var starter := _actor_possessive(next_turn, player, opponent)
		added.append(_push("turn", "Turn 1 — %s Turn" % starter))
		return added

	var prev_player = previous_state.get_player()
	var prev_opponent = previous_state.get_opponent()
	if prev_player == null or prev_opponent == null:
		return added

	# 1. Turn transitions.
	var turn_changed := not next_turn.is_empty() and next_turn != _last_turn_player
	if turn_changed:
		turn_number += 1
		_last_turn_player = next_turn
		added.append(_push("turn", "Turn %d — %s Turn" % [turn_number, _actor_possessive(next_turn, player, opponent)]))

	# 2. Studies (public resource/knowledge deltas only — never inspect opponent hand).
	_record_study_deltas(prev_player, player, "You", turn_changed, added)
	_record_study_deltas(prev_opponent, opponent, _opponent_label(opponent), turn_changed, added)

	# 3. Public zone snapshots (stack, play, discardPile).
	var prev_stack_map := _index_public_cards(previous_state.get_stack())
	var next_stack_map := _index_public_cards(new_state.get_stack())
	var prev_play_map := _index_public_cards(prev_player.get_play() + prev_opponent.get_play())
	var next_play_map := _index_public_cards(player.get_play() + opponent.get_play())
	var prev_discard_map := _index_public_cards(prev_player.get_discardPile() + prev_opponent.get_discardPile())
	var next_discard_map := _index_public_cards(player.get_discardPile() + opponent.get_discardPile())
	var next_own_hand_ids := _card_id_set(player.get_hand())

	# 3a. New cards placed on the Stack.
	for card_id in next_stack_map:
		if not prev_stack_map.has(card_id):
			var card = next_stack_map[card_id]
			var actor := _card_actor(card, player, opponent)
			var cname := _public_card_name(card)
			var is_ability := _is_ability_card(card)
			var verb := "activated" if is_ability else "played"
			if not is_ability:
				if str(card.get_controller()) == str(player.get_id()):
					player_cards_played += 1
				else:
					opponent_cards_played += 1
			added.append(_push("play", "%s %s %s." % [actor, verb, cname]))

	# 3b. Cards leaving the Stack (resolved).
	var resolved_ids := {}
	for card_id in prev_stack_map:
		if not next_stack_map.has(card_id):
			var prev_card = prev_stack_map[card_id]
			var cname := _public_card_name(prev_card)
			resolved_ids[card_id] = true
			if next_play_map.has(card_id):
				added.append(_push("play", "%s entered play." % cname))
			else:
				added.append(_push("play", "%s resolved." % cname))

	# 3c. Cards entering Play directly (not previously on Stack or in Play).
	for card_id in next_play_map:
		if not prev_play_map.has(card_id) and not resolved_ids.has(card_id):
			var card = next_play_map[card_id]
			var actor := _card_actor(card, player, opponent)
			var cname := _public_card_name(card)
			if str(card.get_controller()) == str(player.get_id()):
				player_cards_played += 1
			else:
				opponent_cards_played += 1
			added.append(_push("play", "%s played %s." % [actor, cname]))

	# 4. Transforms (same public card ID in Play whose name or primary type changed).
	for card_id in next_play_map:
		if prev_play_map.has(card_id):
			var before_card = prev_play_map[card_id]
			var after_card = next_play_map[card_id]
			var before_name := _public_card_name(before_card)
			var after_name := _public_card_name(after_card)
			var before_types := _joined_types(before_card)
			var after_types := _joined_types(after_card)
			if before_name != after_name:
				added.append(_push("transform", "%s transformed into %s." % [before_name, after_name]))
			elif before_types != after_types and not after_types.is_empty():
				added.append(_push("transform", "%s transformed (%s)." % [after_name, after_types]))

	# 4b. Declared attackers, blockers, and Shrapnel triggers (public battlefield IDs only).
	var prev_attackers := _id_set(previous_state.get_attackers())
	var next_attackers: Array = new_state.get_attackers()
	for atk_id in next_attackers:
		var aid := str(atk_id)
		if not prev_attackers.has(aid) and next_play_map.has(aid):
			var atk_card = next_play_map[aid]
			added.append(_push("combat", "%s attacked with %s." % [_card_actor(atk_card, player, opponent), _public_card_name(atk_card)]))

	var prev_blockers := _id_set(previous_state.get_blockers())
	var next_blockers: Array = new_state.get_blockers()
	var shrapnel_logged := {}
	for blk_id in next_blockers:
		var bid := str(blk_id)
		if not prev_blockers.has(bid) and next_play_map.has(bid):
			var blk_card = next_play_map[bid]
			added.append(_push("combat", "%s blocked with %s." % [_card_actor(blk_card, player, opponent), _public_card_name(blk_card)]))
			var blk_combat = blk_card.get_combat()
			var blocked_atk_id := str(blk_combat.get_blockedAttacker()) if blk_combat != null else ""
			if not blocked_atk_id.is_empty() and next_play_map.has(blocked_atk_id) and not shrapnel_logged.has(blocked_atk_id):
				var blocked_atk = next_play_map[blocked_atk_id]
				var shrapnel_val := _numbered_keyword_value(blocked_atk, "Shrapnel")
				if shrapnel_val > 0:
					shrapnel_logged[blocked_atk_id] = true
					added.append(_push("combat", "%s triggered Shrapnel %d." % [_public_card_name(blocked_atk), shrapnel_val]))

	# 5. Life, Shield, Debt (Lien), Suppression (Lockdown) & unit combat damage deltas.
	var p_hp_loss: int = maxi(0, int(prev_player.get_health()) - int(player.get_health()))
	var p_sh_loss: int = maxi(0, int(prev_player.get_shield()) - int(player.get_shield()))
	var o_hp_loss: int = maxi(0, int(prev_opponent.get_health()) - int(opponent.get_health()))
	var o_sh_loss: int = maxi(0, int(prev_opponent.get_shield()) - int(opponent.get_shield()))
	opponent_damage_dealt += p_hp_loss + p_sh_loss
	player_damage_dealt += o_hp_loss + o_sh_loss
	_record_player_vital_deltas(prev_player, player, "You", "Your", added)
	var opp_name := _opponent_label(opponent)
	_record_player_vital_deltas(prev_opponent, opponent, opp_name, opp_name + "'s", added)
	if prev_player.has_method("get_debt") and player.has_method("get_debt"):
		var p_debt_delta := int(player.call("get_debt")) - int(prev_player.call("get_debt"))
		if p_debt_delta > 0:
			added.append(_push("combat", "You incurred %d Debt (%d total)." % [p_debt_delta, int(player.call("get_debt"))]))
	if prev_opponent.has_method("get_debt") and opponent.has_method("get_debt"):
		var o_debt_delta := int(opponent.call("get_debt")) - int(prev_opponent.call("get_debt"))
		if o_debt_delta > 0:
			added.append(_push("combat", "%s incurred %d Debt (%d total)." % [opp_name, o_debt_delta, int(opponent.call("get_debt"))]))
	for card_id in next_play_map:
		if not prev_play_map.has(card_id):
			continue
		var before_card = prev_play_map[card_id]
		var after_card = next_play_map[card_id]
		var cname := _public_card_name(after_card)
		var sup_delta := _counter_value(after_card, "Suppression") - _counter_value(before_card, "Suppression")
		if sup_delta > 0:
			added.append(_push("combat", "%s gained %d Suppression (Lockdown)." % [cname, sup_delta]))
		var before_combat = before_card.get_combat()
		var after_combat = after_card.get_combat()
		if before_combat == null or after_combat == null:
			continue
		var hp_loss: int = maxi(0, int(before_combat.get_health()) - int(after_combat.get_health()))
		var sh_loss: int = maxi(0, int(before_combat.get_shield()) - int(after_combat.get_shield()))
		if hp_loss > 0 and sh_loss > 0:
			added.append(_push("combat", "%s took %d damage (%d Shield absorbed)." % [cname, hp_loss, sh_loss]))
		elif hp_loss > 0:
			added.append(_push("combat", "%s took %d damage (%d HP left)." % [cname, hp_loss, int(after_combat.get_health())]))
		elif sh_loss > 0:
			added.append(_push("combat", "%s's Shield absorbed %d damage." % [cname, sh_loss]))

	# 6. Public discards, destructions, and purges.
	for card_id in next_discard_map:
		if prev_discard_map.has(card_id) or resolved_ids.has(card_id):
			continue
		var card = next_discard_map[card_id]
		var cname := _public_card_name(card)
		if prev_play_map.has(card_id):
			added.append(_push("combat", "%s was destroyed." % cname))
		else:
			var actor := _card_actor(card, player, opponent)
			added.append(_push("discard", "%s discarded %s." % [actor, cname]))

	# Cards that left Play without entering Discard or Stack.
	var opp_hand_grew: bool = int(opponent.get_handSize()) > int(prev_opponent.get_handSize())
	for card_id in prev_play_map:
		if next_play_map.has(card_id) or next_discard_map.has(card_id) or next_stack_map.has(card_id):
			continue
		var prev_card = prev_play_map[card_id]
		var cname := _public_card_name(prev_card)
		if next_own_hand_ids.has(card_id):
			added.append(_push("discard", "%s returned to your hand." % cname))
		elif str(prev_card.get_controller()) == str(opponent.get_id()) and opp_hand_grew:
			added.append(_push("discard", "%s returned to %s's hand." % [cname, opp_name]))
		else:
			_record_purged_card(prev_card, player, opponent)
			added.append(_push("discard", "%s was purged." % cname))

	# Cards that left Discard without entering Play or Stack (purged from discard).
	for card_id in prev_discard_map:
		if next_discard_map.has(card_id) or next_play_map.has(card_id) or next_stack_map.has(card_id):
			continue
		var prev_card = prev_discard_map[card_id]
		var cname := _public_card_name(prev_card)
		if next_own_hand_ids.has(card_id):
			added.append(_push("discard", "%s returned to your hand from discard." % cname))
		else:
			_record_purged_card(prev_card, player, opponent)
			added.append(_push("discard", "%s was purged from discard." % cname))

	return added

## Records a public system, Bo3 series, emote, or match-end log entry.
func record_event(category: String, text: String) -> Dictionary:
	return _push(category, text)

static func _id_set(ids: Array) -> Dictionary:
	var out := {}
	for raw in ids:
		var s := str(raw)
		if not s.is_empty():
			out[s] = true
	return out

static func _numbered_keyword_value(card, kw_name: String) -> int:
	if card == null:
		return 0
	for nk in card.get_numberedKeywords():
		if str(nk.get_name()) == kw_name:
			return int(nk.get_value())
	return 0

static func _counter_value(card, counter_name: String) -> int:
	if card == null or not card.has_method("get_counters"):
		return 0
	var total := 0
	for ctr in card.call("get_counters"):
		if ctr != null and str(ctr.get_name()).to_lower() == counter_name.to_lower():
			total += int(ctr.get_count())
	return total

func _push(category: String, text: String) -> Dictionary:
	var entry := {"category": category, "text": text, "turn": turn_number}
	entries.append(entry)
	if entries.size() > MAX_ENTRIES:
		entries.remove_at(0)
	return entry

func _record_study_deltas(prev_p, next_p, actor: String, turn_changed: bool, added: Array[Dictionary]) -> void:
	var energy_gain: int = int(next_p.get_maxEnergy()) - int(prev_p.get_maxEnergy())
	var knowledge_gains := _knowledge_diff(prev_p, next_p)
	var studies_spent: bool = (not turn_changed) and int(next_p.get_studiesLeft()) < int(prev_p.get_studiesLeft())
	if energy_gain > 0 or not knowledge_gains.is_empty() or studies_spent:
		var parts: Array[String] = []
		if energy_gain > 0:
			parts.append("+%d Energy" % energy_gain)
		for k in knowledge_gains:
			parts.append(k)
		var suffix := " (%s)" % ", ".join(parts) if not parts.is_empty() else ""
		added.append(_push("study", "%s studied%s." % [actor, suffix]))

func _record_player_vital_deltas(prev_p, next_p, actor: String, possessive: String, added: Array[Dictionary]) -> void:
	var hp_before: int = int(prev_p.get_health())
	var hp_after: int = int(next_p.get_health())
	var sh_before: int = int(prev_p.get_shield())
	var sh_after: int = int(next_p.get_shield())
	var hp_delta := hp_after - hp_before
	var sh_delta := sh_after - sh_before
	if hp_delta < 0 and sh_delta < 0:
		added.append(_push("combat", "%s took %d damage (%d Shield absorbed, %d HP)." % [actor, -hp_delta, -sh_delta, hp_after]))
	elif hp_delta < 0:
		added.append(_push("combat", "%s took %d damage (%d HP)." % [actor, -hp_delta, hp_after]))
	elif sh_delta < 0:
		added.append(_push("combat", "%s Shield absorbed %d damage (%d Shield)." % [possessive, -sh_delta, sh_after]))
	if hp_delta > 0:
		added.append(_push("combat", "%s gained %d life (%d HP)." % [actor, hp_delta, hp_after]))
	if sh_delta > 0:
		added.append(_push("combat", "%s gained %d Shield (%d Shield)." % [actor, sh_delta, sh_after]))

static func _knowledge_diff(prev_p, next_p) -> Array[String]:
	var prev_map := _knowledge_map(prev_p)
	var next_map := _knowledge_map(next_p)
	var out: Array[String] = []
	for k in next_map:
		var diff: int = int(next_map[k]) - int(prev_map.get(k, 0))
		if diff > 0:
			out.append("+%d {%s}" % [diff, k])
	return out

static func _knowledge_map(player) -> Dictionary:
	var result := {}
	for group in player.get_knowledgePool():
		var code := str(CS.to_knowledge_string(group.get_knowledge()))
		if not code.is_empty():
			result[code] = result.get(code, 0) + int(group.get_count())
	return result

static func _index_public_cards(cards: Array) -> Dictionary:
	var out := {}
	for card in cards:
		if card == null:
			continue
		var cid := str(card.get_id())
		if not cid.is_empty():
			out[cid] = card
	return out

static func _card_id_set(cards: Array) -> Dictionary:
	var out := {}
	for card in cards:
		if card != null and not str(card.get_id()).is_empty():
			out[str(card.get_id())] = true
	return out

static func _public_card_name(card) -> String:
	if card == null:
		return "a card"
	var cname := str(card.get_name()).strip_edges()
	return "a card" if cname.is_empty() else cname

static func _is_ability_card(card) -> bool:
	for t in card.get_types():
		if str(t).to_lower() == "ability":
			return true
	return false

static func _joined_types(card) -> String:
	var parts: Array[String] = []
	for t in card.get_types():
		var s := str(t).strip_edges()
		if not s.is_empty():
			parts.append(s)
	return " ".join(parts)

static func _opponent_label(opponent) -> String:
	var uname := str(opponent.get_username()).strip_edges()
	return "Opponent" if uname.is_empty() else uname

static func _actor_possessive(player_id: String, player, opponent) -> String:
	if player_id == str(player.get_id()):
		return "Your"
	return _opponent_label(opponent) + "'s"

static func _card_actor(card, player, opponent) -> String:
	var ctrl := str(card.get_controller())
	if ctrl == str(player.get_id()):
		return "You"
	if ctrl == str(opponent.get_id()):
		return _opponent_label(opponent)
	return "A player"
