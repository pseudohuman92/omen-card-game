extends RefCounted
## Client-side state store and protobuf adapter for 7-Win / 3-Loss Tournament Runs (OMEN-RUNS-001).
## Stores session-scoped run snapshots on GS metadata so MainMenu, DeckBuilder, Draft, and
## TournamentRuns stay synchronized without modifying GlobalScripts/GameState.gd.

const META_ACTIVE_RUNS := "tournament_active_runs"
const META_RECENT_COMPLETED_RUNS := "tournament_recent_completed_runs"
const META_LAST_RUN_UPDATE := "tournament_last_run_update"
const META_PENDING_RUN_MATCH_ID := "tournament_pending_run_match_id"
const META_PENDING_RUN_DECK_UPDATE := "tournament_pending_run_deck_update"
const META_PENDING_START_DRAFT_RUN := "tournament_pending_start_draft_run"
const META_EDITING_RUN_ID := "tournament_editing_run_id"
const META_EDITING_RUN_ACTIVE_DECK := "tournament_editing_run_active_deck"
const META_DRAFT_FOR_RUN := "tournament_draft_for_run"
const META_PREFERRED_TAB := "tournament_preferred_tab"

const MAX_WINS := 7
const MAX_LOSSES := 3

static var _catalogue_by_id: Dictionary = {}

static func format_key_from_enum(format_enum: int) -> String:
	if format_enum == GS.Types.RunFormat.RUN_FORMAT_DRAFT:
		return "draft"
	if format_enum == GS.Types.RunFormat.RUN_FORMAT_SEALED:
		return "sealed"
	if format_enum == GS.Types.RunFormat.RUN_FORMAT_AI_GAUNTLET:
		return "gauntlet"
	return "constructed"

static func status_key_from_enum(status_enum: int) -> String:
	match status_enum:
		GS.Types.RunStatus.RUN_STATUS_ACTIVE:
			return "ACTIVE"
		GS.Types.RunStatus.RUN_STATUS_COMPLETED_TROPHY:
			return "COMPLETED_TROPHY"
		GS.Types.RunStatus.RUN_STATUS_ELIMINATED:
			return "ELIMINATED"
		GS.Types.RunStatus.RUN_STATUS_RESIGNED:
			return "RESIGNED"
		_:
			return "UNSPECIFIED"

static func run_proto_to_dict(run_proto) -> Dictionary:
	if run_proto == null:
		return {}
	var run_id: String = str(run_proto.get_runId())
	if run_id.is_empty():
		return {}
	var format_enum: int = int(run_proto.get_format())
	var status_enum: int = int(run_proto.get_status())
	var active_deck: Array[String] = []
	for line in run_proto.get_activeDeck():
		active_deck.append(str(line))
	var draft_pool: Array[String] = []
	for line in run_proto.get_draftPool():
		draft_pool.append(str(line))
	var match_ids: Array[String] = []
	for mid in run_proto.get_matchIds():
		match_ids.append(str(mid))
	var sideboard: Array[String] = []
	if run_proto.has_method("get_sideboard"):
		for line in run_proto.get_sideboard():
			sideboard.append(str(line))
	var best_of_three: bool = bool(run_proto.get_bestOfThree()) if run_proto.has_method("get_bestOfThree") else false
	var card_format_enum: int = int(run_proto.get_cardFormat()) if run_proto.has_method("get_cardFormat") else 1
	var ai_diff_enum: int = int(run_proto.get_aiDifficulty()) if run_proto.has_method("get_aiDifficulty") else 2
	var vs_ai: bool = bool(run_proto.get_vsAi()) if run_proto.has_method("get_vsAi") else false
	return {
		"run_id": run_id,
		"player_id": str(run_proto.get_playerId()),
		"format_enum": format_enum,
		"format": format_key_from_enum(format_enum),
		"status_enum": status_enum,
		"status": status_key_from_enum(status_enum),
		"wins": int(run_proto.get_wins()),
		"losses": int(run_proto.get_losses()),
		"active_deck": active_deck,
		"sideboard": sideboard,
		"best_of_three": best_of_three,
		"card_format_enum": card_format_enum,
		"ai_difficulty_enum": ai_diff_enum,
		"vs_ai": vs_ai,
		"draft_pool": draft_pool,
		"match_ids": match_ids,
		"deck_locked": bool(run_proto.get_deckLocked()),
		"in_queue": bool(run_proto.get_inQueue()),
		"in_match": bool(run_proto.get_inMatch()),
		"created_at": int(run_proto.get_createdAtEpochMs()),
		"updated_at": int(run_proto.get_updatedAtEpochMs()),
		"completed_at": int(run_proto.get_completedAtEpochMs()),
		"source_draft_id": str(run_proto.get_sourceDraftId()),
	}

static func get_active_runs() -> Array:
	if GS.has_meta(META_ACTIVE_RUNS):
		var raw = GS.get_meta(META_ACTIVE_RUNS)
		if raw is Array:
			return raw
	return []

static func get_recent_completed_runs() -> Array:
	if GS.has_meta(META_RECENT_COMPLETED_RUNS):
		var raw = GS.get_meta(META_RECENT_COMPLETED_RUNS)
		if raw is Array:
			return raw
	return []

static func get_active_run_for_format(format_key: String) -> Dictionary:
	for run in get_active_runs():
		if run is Dictionary and str(run.get("format", "")) == format_key and str(run.get("status", "")) == "ACTIVE":
			return run
	return {}

static func get_recent_completed_for_format(format_key: String) -> Dictionary:
	for run in get_recent_completed_runs():
		if run is Dictionary and str(run.get("format", "")) == format_key:
			return run
	return {}

static func store_active_runs(active_runs: Array, recent_completed: Array = []) -> void:
	GS.set_meta(META_ACTIVE_RUNS, active_runs.duplicate(true))
	if not recent_completed.is_empty() or not GS.has_meta(META_RECENT_COMPLETED_RUNS):
		GS.set_meta(META_RECENT_COMPLETED_RUNS, recent_completed.duplicate(true))

static func store_from_login_response(lr) -> void:
	if lr == null:
		return
	var active: Array = []
	for run_proto in lr.get_activeRuns():
		var d := run_proto_to_dict(run_proto)
		if not d.is_empty():
			active.append(d)
	GS.set_meta(META_ACTIVE_RUNS, active)

static func store_from_active_runs_response(resp) -> Dictionary:
	if resp == null:
		return {"active": [], "recent": []}
	var active: Array = []
	for run_proto in resp.get_activeRuns():
		var d := run_proto_to_dict(run_proto)
		if not d.is_empty():
			active.append(d)
	var recent: Array = []
	for run_proto in resp.get_recentCompletedRuns():
		var d := run_proto_to_dict(run_proto)
		if not d.is_empty():
			recent.append(d)
	GS.set_meta(META_ACTIVE_RUNS, active)
	GS.set_meta(META_RECENT_COMPLETED_RUNS, recent)
	return {"active": active, "recent": recent}

static func apply_run_dict(run_dict: Dictionary) -> void:
	if run_dict.is_empty():
		return
	var run_id := str(run_dict.get("run_id", ""))
	if run_id.is_empty():
		return
	var active: Array = []
	for existing in get_active_runs():
		if existing is Dictionary and str(existing.get("run_id", "")) != run_id:
			active.append(existing)
	var recent: Array = []
	for existing in get_recent_completed_runs():
		if existing is Dictionary and str(existing.get("run_id", "")) != run_id:
			recent.append(existing)
	if str(run_dict.get("status", "")) == "ACTIVE":
		active.push_front(run_dict.duplicate(true))
	else:
		recent.push_front(run_dict.duplicate(true))
		if recent.size() > 10:
			recent = recent.slice(0, 10)
	GS.set_meta(META_ACTIVE_RUNS, active)
	GS.set_meta(META_RECENT_COMPLETED_RUNS, recent)
	GS.set_meta(META_LAST_RUN_UPDATE, run_dict.duplicate(true))

static func store_from_run_state_update(update) -> Dictionary:
	if update == null:
		return {"run": {}, "rejected": false, "error": ""}
	var run_dict := run_proto_to_dict(update.get_run())
	var rejected := bool(update.get_rejected())
	var error_msg := str(update.get_errorMessage())
	if not run_dict.is_empty():
		apply_run_dict(run_dict)
	return {
		"run": run_dict,
		"rejected": rejected,
		"error": error_msg,
	}

static func store_from_game_end(game_end) -> Dictionary:
	if game_end == null:
		return {}
	var run_dict := run_proto_to_dict(game_end.get_runUpdate())
	if not run_dict.is_empty():
		apply_run_dict(run_dict)
	return run_dict

static func get_last_run_update() -> Dictionary:
	if GS.has_meta(META_LAST_RUN_UPDATE):
		var raw = GS.get_meta(META_LAST_RUN_UPDATE)
		if raw is Dictionary:
			return raw
	return {}

static func set_pending_run_match_id(run_id: String) -> void:
	GS.set_meta(META_PENDING_RUN_MATCH_ID, run_id)

static func consume_pending_run_match_id() -> String:
	if not GS.has_meta(META_PENDING_RUN_MATCH_ID):
		return ""
	var run_id := str(GS.get_meta(META_PENDING_RUN_MATCH_ID))
	GS.set_meta(META_PENDING_RUN_MATCH_ID, "")
	return run_id

static func set_pending_run_deck_update(run_id: String, decklist: Array) -> void:
	GS.set_meta(META_PENDING_RUN_DECK_UPDATE, {"run_id": run_id, "decklist": decklist.duplicate()})

static func consume_pending_run_deck_update() -> Dictionary:
	if not GS.has_meta(META_PENDING_RUN_DECK_UPDATE):
		return {}
	var raw = GS.get_meta(META_PENDING_RUN_DECK_UPDATE)
	GS.set_meta(META_PENDING_RUN_DECK_UPDATE, {})
	return raw if raw is Dictionary else {}

static func set_pending_start_draft_run(draft_id: String, decklist: Array, best_of_three: bool = false) -> void:
	GS.set_meta(META_PENDING_START_DRAFT_RUN, {
		"draft_id": draft_id,
		"decklist": decklist.duplicate(),
		"best_of_three": best_of_three,
	})

static func consume_pending_start_draft_run() -> Dictionary:
	if not GS.has_meta(META_PENDING_START_DRAFT_RUN):
		return {}
	var raw = GS.get_meta(META_PENDING_START_DRAFT_RUN)
	GS.set_meta(META_PENDING_START_DRAFT_RUN, {})
	return raw if raw is Dictionary else {}

static func begin_draft_run_edit(run_dict: Dictionary) -> void:
	GS.set_meta(META_EDITING_RUN_ID, str(run_dict.get("run_id", "")))
	GS.set_meta(META_EDITING_RUN_ACTIVE_DECK, run_dict.get("active_deck", []).duplicate())
	GS.draft_id = str(run_dict.get("source_draft_id", "run-draft"))
	if GS.draft_id.is_empty():
		GS.draft_id = "run-draft"
	GS.draft_pool_decklist = run_dict.get("draft_pool", []).duplicate()
	GS.draft_pool_cards.clear()

static func get_editing_run_id() -> String:
	return str(GS.get_meta(META_EDITING_RUN_ID)) if GS.has_meta(META_EDITING_RUN_ID) else ""

static func get_editing_run_active_deck() -> Array:
	if GS.has_meta(META_EDITING_RUN_ACTIVE_DECK):
		var raw = GS.get_meta(META_EDITING_RUN_ACTIVE_DECK)
		if raw is Array:
			return raw
	return []

static func clear_draft_run_edit() -> void:
	GS.set_meta(META_EDITING_RUN_ID, "")
	GS.set_meta(META_EDITING_RUN_ACTIVE_DECK, [])

static func set_draft_for_tournament_run(enabled: bool) -> void:
	GS.set_meta(META_DRAFT_FOR_RUN, enabled)

static func is_draft_for_tournament_run() -> bool:
	return bool(GS.get_meta(META_DRAFT_FOR_RUN)) if GS.has_meta(META_DRAFT_FOR_RUN) else false

static func set_preferred_tab(tab_key: String) -> void:
	GS.set_meta(META_PREFERRED_TAB, tab_key)

static func consume_preferred_tab() -> String:
	if not GS.has_meta(META_PREFERRED_TAB):
		return ""
	var tab := str(GS.get_meta(META_PREFERRED_TAB))
	GS.set_meta(META_PREFERRED_TAB, "")
	return tab

static func clear_all() -> void:
	GS.set_meta(META_ACTIVE_RUNS, [])
	GS.set_meta(META_RECENT_COMPLETED_RUNS, [])
	GS.set_meta(META_LAST_RUN_UPDATE, {})
	GS.set_meta(META_PENDING_RUN_MATCH_ID, "")
	GS.set_meta(META_PENDING_RUN_DECK_UPDATE, {})
	GS.set_meta(META_PENDING_START_DRAFT_RUN, {})
	GS.set_meta(META_EDITING_RUN_ID, "")
	GS.set_meta(META_EDITING_RUN_ACTIVE_DECK, [])
	GS.set_meta(META_DRAFT_FOR_RUN, false)
	GS.set_meta(META_PREFERRED_TAB, "")

static func count_deck_cards(lines: Array) -> int:
	var total := 0
	for line in lines:
		var parts := str(line).split(";", false, 1)
		if parts.size() == 2:
			total += maxi(0, int(parts[0]))
	return total

static func parse_deck_map(lines: Array) -> Dictionary:
	var counts := {}
	for line in lines:
		var parts := str(line).split(";", false, 1)
		if parts.size() == 2:
			var qty := int(parts[0])
			if qty > 0:
				counts[parts[1]] = int(counts.get(parts[1], 0)) + qty
	return counts

static func unused_pool_lines(pool_lines: Array, active_lines: Array) -> Array[String]:
	var pool := parse_deck_map(pool_lines)
	var active := parse_deck_map(active_lines)
	var keys := pool.keys()
	keys.sort()
	var unused: Array[String] = []
	for key in keys:
		var rem := int(pool[key]) - int(active.get(key, 0))
		if rem > 0:
			unused.append("%d;%s" % [rem, key])
	return unused

static func resolve_card_meta(card_key: String) -> Dictionary:
	if _catalogue_by_id.is_empty():
		var raw_text := FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json")
		if not raw_text.is_empty():
			var parsed = JSON.parse_string(raw_text)
			if parsed is Dictionary and parsed.get("cards") is Array:
				for entry in parsed["cards"]:
					if entry is Dictionary and entry.has("id"):
						_catalogue_by_id[str(entry["id"])] = entry
	if _catalogue_by_id.has(card_key):
		var entry: Dictionary = _catalogue_by_id[card_key]
		var color_code := "C"
		var knowledge = entry.get("knowledgeRequirements", entry.get("knowledge", {}))
		if knowledge is String and not knowledge.is_empty():
			for code in ["B", "G", "P", "R", "Y"]:
				if ("{" + code + "}") in knowledge:
					color_code = code
					break
		elif knowledge is Dictionary and not knowledge.is_empty():
			for k in knowledge.keys():
				var s := str(k).to_upper()
				if s.begins_with("B"): color_code = "B"; break
				if s.begins_with("G"): color_code = "G"; break
				if s.begins_with("P"): color_code = "P"; break
				if s.begins_with("R"): color_code = "R"; break
				if s.begins_with("Y"): color_code = "Y"; break
		var raw_cost = entry.get("essenceCost", entry.get("cost", ""))
		var cost_str := ""
		if raw_cost != null and str(raw_cost) != "":
			cost_str = str(int(raw_cost)) if (raw_cost is float or raw_cost is int) else str(raw_cost)
		return {
			"name": str(entry.get("name", card_key)),
			"color": color_code,
			"cost": cost_str,
		}
	var tail := card_key.get_slice(".", 1) if "." in card_key else card_key
	return {
		"name": tail.to_snake_case().replace("_", " ").capitalize(),
		"color": "C",
		"cost": "",
	}
