extends RefCounted
## Client-side state store for Player Profile Stats, Match History, and Active Replay
## (OMEN-HISTORY-001).

static var _profile: Dictionary = {}
static var _match_history: Array[Dictionary] = []
static var _active_replay: Dictionary = {}
static var _pending_replay_match_id: String = ""

static func clear_state() -> void:
	_profile.clear()
	_match_history.clear()
	_active_replay.clear()
	_pending_replay_match_id = ""

static func get_profile() -> Dictionary:
	return _profile.duplicate(true)

static func set_profile(profile_dict: Dictionary) -> void:
	_profile = profile_dict.duplicate(true)

static func get_match_history() -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	for m in _match_history:
		out.append(m.duplicate(true))
	return out

static func set_match_history(matches: Array) -> void:
	_match_history.clear()
	for m in matches:
		if m is Dictionary:
			_match_history.append(m.duplicate(true))

static func get_active_replay() -> Dictionary:
	return _active_replay

static func set_active_replay(replay_dict: Dictionary) -> void:
	_active_replay = replay_dict

static func set_pending_replay_match_id(match_id: String) -> void:
	_pending_replay_match_id = match_id.strip_edges()

static func get_pending_replay_match_id() -> String:
	return _pending_replay_match_id

static func consume_pending_replay_match_id() -> String:
	var id := _pending_replay_match_id
	_pending_replay_match_id = ""
	return id

static func parse_profile_response(resp) -> Dictionary:
	if resp == null:
		return {}
	var faction_stats: Array[Dictionary] = []
	for fs in resp.get_faction_stats():
		if fs == null:
			continue
		faction_stats.append({
			"faction_code": str(fs.get_faction_code()),
			"wins": int(fs.get_wins()),
			"losses": int(fs.get_losses()),
		})
	var recent: Array[Dictionary] = []
	for ms in resp.get_recent_matches():
		var parsed_m := parse_match_summary(ms)
		if not parsed_m.is_empty():
			recent.append(parsed_m)
	var constructed_rank := _parse_rank(resp.get_constructed_rank())
	var draft_rank := _parse_rank(resp.get_draft_rank())
	var profile := {
		"player_id": str(resp.get_player_id()),
		"display_name": str(resp.get_display_name()),
		"matches_played": int(resp.get_matches_played()),
		"matches_won": int(resp.get_matches_won()),
		"matches_lost": int(resp.get_matches_lost()),
		"constructed_rank": constructed_rank,
		"draft_rank": draft_rank,
		"faction_stats": faction_stats,
		"run_trophies": int(resp.get_run_trophies()),
		"total_runs_completed": int(resp.get_total_runs_completed()),
		"cosmetic_currency_balance": int(resp.get_cosmetic_currency_balance()),
		"tutorial_complete": bool(resp.get_tutorial_complete()),
		"is_registered": bool(resp.get_is_registered()),
		"created_at_epoch_ms": int(resp.get_created_at_epoch_ms()),
		"recent_matches": recent,
	}
	_profile = profile
	if not recent.is_empty():
		_match_history = recent
	return profile

static func parse_match_history_response(resp) -> Array[Dictionary]:
	if resp == null:
		return []
	var out: Array[Dictionary] = []
	for ms in resp.get_matches():
		var parsed := parse_match_summary(ms)
		if not parsed.is_empty():
			out.append(parsed)
	_match_history = out
	return out

static func parse_match_summary(ms) -> Dictionary:
	if ms == null:
		return {}
	var p_factions: Array[String] = []
	for f in ms.get_player_factions():
		p_factions.append(str(f))
	var o_factions: Array[String] = []
	for f in ms.get_opponent_factions():
		o_factions.append(str(f))
	return {
		"match_id": str(ms.get_match_id()),
		"game_type": str(ms.get_game_type()),
		"started_at_epoch_ms": int(ms.get_started_at_epoch_ms()),
		"ended_at_epoch_ms": int(ms.get_ended_at_epoch_ms()),
		"turn_count": int(ms.get_turn_count()),
		"winner_player_id": str(ms.get_winner_player_id()),
		"player_won": bool(ms.get_player_won()),
		"opponent_name": str(ms.get_opponent_name()),
		"end_reason": str(ms.get_end_reason()),
		"has_replay": bool(ms.get_has_replay()),
		"series_id": str(ms.get_series_id()),
		"game_number": int(ms.get_game_number()),
		"player_factions": p_factions,
		"opponent_factions": o_factions,
		"rank_delta": int(ms.get_rank_delta()),
		"new_rank_tier": str(ms.get_new_rank_tier()),
	}

static func parse_replay_response(resp) -> Dictionary:
	if resp == null:
		return {"success": false, "error_message": "Empty replay response", "frames": []}
	var frames: Array[Dictionary] = []
	for fr in resp.get_frames():
		if fr == null:
			continue
		frames.append({
			"sequence": int(fr.get_sequence()),
			"turn_number": int(fr.get_turn_number()),
			"active_player_id": str(fr.get_active_player_id()),
			"phase_label": str(fr.get_phase_label()),
			"action_summary": str(fr.get_action_summary()),
			"state": fr.get_state(),
		})
	var parsed := {
		"success": bool(resp.get_success()),
		"error_message": str(resp.get_error_message()),
		"match_id": str(resp.get_match_id()),
		"summary": parse_match_summary(resp.get_summary()) if resp.get_summary() != null else {},
		"player1_id": str(resp.get_player1_id()),
		"player1_name": str(resp.get_player1_name()),
		"player2_id": str(resp.get_player2_id()),
		"player2_name": str(resp.get_player2_name()),
		"winner_id": str(resp.get_winner_id()),
		"total_turns": int(resp.get_total_turns()),
		"total_frames": int(resp.get_total_frames()),
		"frame_offset": int(resp.get_frame_offset()),
		"frames": frames,
	}
	if parsed["success"]:
		_active_replay = parsed
	return parsed

static func _parse_rank(rank_proto) -> Dictionary:
	if rank_proto == null:
		return {"rating": 1500, "tier": "Bronze", "division": "IV", "wins": 0, "losses": 0, "provisional": true}
	return {
		"rating": int(rank_proto.get_rating()),
		"rd": int(rank_proto.get_rd()),
		"tier": str(rank_proto.get_tier()),
		"division": str(rank_proto.get_division()),
		"wins": int(rank_proto.get_wins()),
		"losses": int(rank_proto.get_losses()),
		"provisional": bool(rank_proto.get_provisional()),
	}

static func format_game_type_label(game_type: String, game_number: int = 0) -> String:
	var gt := game_type.strip_edges().to_upper()
	var base := gt
	match gt:
		"BO1_CONSTRUCTED": base = "Constructed Bo1"
		"BO3_CONSTRUCTED": base = "Constructed Bo3"
		"AI_BO1_CONSTRUCTED": base = "AI Constructed"
		"AI_BO3_CONSTRUCTED": base = "AI Constructed Bo3"
		"P2_DRAFT_GAME": base = "Draft Bo1"
		"P2_BO3_DRAFT_GAME": base = "Draft Bo3"
		"AI_DRAFT_GAME": base = "AI Draft"
		"AI_BO3_DRAFT_GAME": base = "AI Draft Bo3"
		"SEALED_BO1": base = "Sealed Bo1"
		"SEALED_BO3": base = "Sealed Bo3"
		"AI_SEALED_BO1": base = "AI Sealed"
		"AI_SEALED_BO3": base = "AI Sealed Bo3"
		_: base = gt.replace("_", " ").capitalize()
	if game_number > 0:
		return "%s · G%d" % [base, game_number]
	return base
