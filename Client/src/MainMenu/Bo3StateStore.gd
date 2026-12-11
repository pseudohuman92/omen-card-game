extends RefCounted
## Client-side state store and protobuf adapter for Best-of-3 Match Variants &
## 15-Card Sideboarding (OMEN-BO3-001).
## Stores session-scoped Bo3 & sideboard state on GS metadata so MainMenu,
## DeckBuilder, and GameBoard stay synchronized without editing GameState.gd.

const META_MATCH_FORMAT := "bo3_match_format"
const META_EDITOR_SIDEBOARD := "bo3_editor_sideboard"
const META_GAME_SIDEBOARD := "bo3_game_sideboard"
const META_AI_SIDEBOARD := "bo3_ai_sideboard"
const META_REGISTERED_MAIN := "bo3_registered_main"
const META_REGISTERED_SIDEBOARD := "bo3_registered_sideboard"
const META_SERIES_STATE := "bo3_series_state"
const META_SIDEBOARD_STATE := "bo3_sideboard_state"

const CONSTRUCTED_MIN_MAIN := 45
const CONSTRUCTED_MAX_SIDEBOARD := 15
const CONSTRUCTED_MAX_COPIES := 3

const DRAFT_MIN_MAIN := 30
const DRAFT_MAX_MAIN := 40
const DRAFT_POOL_SIZE := 40
const DRAFT_MAX_SIDEBOARD := 10

static var _catalogue_by_id: Dictionary = {}

static func is_bo3_game_type(game_type: int) -> bool:
	return game_type == GS.Types.GameType.BO3_CONSTRUCTED \
		or game_type == GS.Types.GameType.AI_BO3_CONSTRUCTED \
		or game_type == GS.Types.GameType.P2_BO3_DRAFT_GAME \
		or game_type == GS.Types.GameType.AI_BO3_DRAFT_GAME

static func is_bo3_pvp_game_type(game_type: int) -> bool:
	return game_type == GS.Types.GameType.BO3_CONSTRUCTED \
		or game_type == GS.Types.GameType.P2_BO3_DRAFT_GAME

static func is_bo3_ai_game_type(game_type: int) -> bool:
	return game_type == GS.Types.GameType.AI_BO3_CONSTRUCTED \
		or game_type == GS.Types.GameType.AI_BO3_DRAFT_GAME

static func get_match_format() -> String:
	if GS.has_meta(META_MATCH_FORMAT):
		var fmt := str(GS.get_meta(META_MATCH_FORMAT))
		if fmt == "bo3":
			return "bo3"
	return "bo1"

static func set_match_format(fmt: String) -> void:
	GS.set_meta(META_MATCH_FORMAT, "bo3" if fmt == "bo3" else "bo1")

static func is_bo3_selected() -> bool:
	return get_match_format() == "bo3"

static func get_editor_sideboard() -> Array:
	if GS.has_meta(META_EDITOR_SIDEBOARD):
		var raw = GS.get_meta(META_EDITOR_SIDEBOARD)
		if raw is Array:
			return raw
	var empty: Array = []
	GS.set_meta(META_EDITOR_SIDEBOARD, empty)
	return empty

static func set_editor_sideboard(cards: Array) -> void:
	GS.set_meta(META_EDITOR_SIDEBOARD, cards.duplicate())

static func clear_editor_sideboard() -> void:
	GS.set_meta(META_EDITOR_SIDEBOARD, [])

static func get_game_sideboard() -> Array:
	if GS.has_meta(META_GAME_SIDEBOARD):
		var raw = GS.get_meta(META_GAME_SIDEBOARD)
		if raw is Array:
			return raw
	return []

static func set_game_sideboard(lines: Array) -> void:
	var out: Array[String] = []
	for line in lines:
		out.append(str(line))
	GS.set_meta(META_GAME_SIDEBOARD, out)

static func get_ai_sideboard() -> Array:
	if GS.has_meta(META_AI_SIDEBOARD):
		var raw = GS.get_meta(META_AI_SIDEBOARD)
		if raw is Array:
			return raw
	return []

static func set_ai_sideboard(lines: Array) -> void:
	var out: Array[String] = []
	for line in lines:
		out.append(str(line))
	GS.set_meta(META_AI_SIDEBOARD, out)

static func set_registered_decks(main_lines: Array, sideboard_lines: Array) -> void:
	var m: Array[String] = []
	for line in main_lines:
		m.append(str(line))
	var sb: Array[String] = []
	for line in sideboard_lines:
		sb.append(str(line))
	GS.set_meta(META_REGISTERED_MAIN, m)
	GS.set_meta(META_REGISTERED_SIDEBOARD, sb)

static func get_registered_main() -> Array:
	if GS.has_meta(META_REGISTERED_MAIN):
		var raw = GS.get_meta(META_REGISTERED_MAIN)
		if raw is Array:
			return raw
	return []

static func get_registered_sideboard() -> Array:
	if GS.has_meta(META_REGISTERED_SIDEBOARD):
		var raw = GS.get_meta(META_REGISTERED_SIDEBOARD)
		if raw is Array:
			return raw
	return []

## Auto-reverts GS.game_decklist & game_sideboard back to registered original decks at Bo3 end (BO3-3A / BO3-4A).
static func revert_registered_decks() -> void:
	var reg_main := get_registered_main()
	var reg_sb := get_registered_sideboard()
	if not reg_main.is_empty():
		GS.game_decklist = reg_main.duplicate()
	set_game_sideboard(reg_sb)

static func phase_key_from_enum(phase_enum: int) -> String:
	match phase_enum:
		GS.Types.SeriesPhase.SERIES_PHASE_PLAYING:
			return "PLAYING"
		GS.Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING:
			return "SIDEBOARDING"
		GS.Types.SeriesPhase.SERIES_PHASE_COMPLETED:
			return "COMPLETED"
		_:
			return "UNSPECIFIED"

static func series_proto_to_dict(proto) -> Dictionary:
	if proto == null:
		return {}
	var sid := str(proto.get_seriesId())
	if sid.is_empty():
		return {}
	return {
		"series_id": sid,
		"series_type": int(proto.get_seriesType()),
		"best_of": int(proto.get_bestOf()),
		"current_game_number": maxi(1, int(proto.get_currentGameNumber())),
		"player_wins": int(proto.get_playerWins()),
		"opponent_wins": int(proto.get_opponentWins()),
		"phase_enum": int(proto.get_phase()),
		"phase": phase_key_from_enum(int(proto.get_phase())),
		"next_starting_player_id": str(proto.get_nextStartingPlayerId()),
		"series_complete": bool(proto.get_seriesComplete()),
		"series_win": bool(proto.get_seriesWin()),
	}

static func sideboard_proto_to_dict(proto) -> Dictionary:
	if proto == null:
		return {}
	var sid := str(proto.get_seriesId())
	if sid.is_empty():
		return {}
	var cur_main: Array[String] = []
	for s in proto.get_currentMainDeck():
		cur_main.append(str(s))
	var cur_sb: Array[String] = []
	for s in proto.get_currentSideboard():
		cur_sb.append(str(s))
	var reg_main: Array[String] = []
	for s in proto.get_registeredMainDeck():
		reg_main.append(str(s))
	var reg_sb: Array[String] = []
	for s in proto.get_registeredSideboard():
		reg_sb.append(str(s))
	return {
		"series_id": sid,
		"next_game_number": maxi(2, int(proto.get_nextGameNumber())),
		"player_wins": int(proto.get_playerWins()),
		"opponent_wins": int(proto.get_opponentWins()),
		"current_main_deck": cur_main,
		"current_sideboard": cur_sb,
		"registered_main_deck": reg_main,
		"registered_sideboard": reg_sb,
		"min_main_deck_size": int(proto.get_minMainDeckSize()),
		"max_main_deck_size": int(proto.get_maxMainDeckSize()),
		"max_sideboard_size": int(proto.get_maxSideboardSize()),
		"max_copies_per_card": int(proto.get_maxCopiesPerCard()),
		"is_draft": bool(proto.get_isDraft()),
		"deadline_epoch_ms": int(proto.get_deadlineEpochMs()),
		"remaining_seconds": maxi(0, int(proto.get_remainingSeconds())),
		"player_ready": bool(proto.get_playerReady()),
		"opponent_ready": bool(proto.get_opponentReady()),
		"you_play_first_next": bool(proto.get_youPlayFirstNext()),
		"error_message": str(proto.get_errorMessage()),
		"rejected": bool(proto.get_rejected()),
		"received_msec": Time.get_ticks_msec(),
	}

static func store_series_dict(d: Dictionary) -> void:
	GS.set_meta(META_SERIES_STATE, d.duplicate(true))

static func store_series_from_proto(proto) -> Dictionary:
	var d := series_proto_to_dict(proto)
	if not d.is_empty():
		store_series_dict(d)
	return d

static func get_series_state() -> Dictionary:
	if GS.has_meta(META_SERIES_STATE):
		var raw = GS.get_meta(META_SERIES_STATE)
		if raw is Dictionary:
			return raw
	return {}

static func has_active_series() -> bool:
	var s := get_series_state()
	return not s.is_empty() and int(s.get("best_of", 1)) >= 3

static func store_sideboard_dict(d: Dictionary) -> void:
	GS.set_meta(META_SIDEBOARD_STATE, d.duplicate(true))

static func store_sideboard_from_proto(proto) -> Dictionary:
	var d := sideboard_proto_to_dict(proto)
	if not d.is_empty():
		store_sideboard_dict(d)
		# Keep series pill synchronized during sideboarding as well.
		var cur_series := get_series_state()
		if not cur_series.is_empty():
			cur_series["player_wins"] = int(d["player_wins"])
			cur_series["opponent_wins"] = int(d["opponent_wins"])
			cur_series["phase"] = "SIDEBOARDING"
			cur_series["series_complete"] = false
			store_series_dict(cur_series)
	return d

static func get_sideboard_state() -> Dictionary:
	if GS.has_meta(META_SIDEBOARD_STATE):
		var raw = GS.get_meta(META_SIDEBOARD_STATE)
		if raw is Dictionary:
			return raw
	return {}

static func clear_sideboard_state() -> void:
	GS.set_meta(META_SIDEBOARD_STATE, {})

static func clear_series_state() -> void:
	GS.set_meta(META_SERIES_STATE, {})
	GS.set_meta(META_SIDEBOARD_STATE, {})

static func clear_all() -> void:
	set_match_format("bo1")
	clear_editor_sideboard()
	set_game_sideboard([])
	set_ai_sideboard([])
	set_registered_decks([], [])
	clear_series_state()

static func format_series_pill(series: Dictionary) -> String:
	if series.is_empty():
		return ""
	var game_num := maxi(1, int(series.get("current_game_number", 1)))
	var pw := int(series.get("player_wins", 0))
	var ow := int(series.get("opponent_wins", 0))
	if str(series.get("phase", "")) == "SIDEBOARDING":
		return "Bo3  ·  SIDEBOARD  ·  %d–%d" % [pw, ow]
	return "Bo3  ·  GAME %d  ·  %d–%d" % [game_num, pw, ow]

static func parse_deck_map(lines: Array) -> Dictionary:
	var counts := {}
	for line in lines:
		var parts := str(line).split(";", false, 1)
		if parts.size() == 2:
			var qty := int(parts[0])
			if qty > 0:
				counts[parts[1]] = int(counts.get(parts[1], 0)) + qty
	return counts

static func map_to_sorted_lines(counts: Dictionary) -> Array[String]:
	var keys := counts.keys()
	keys.sort()
	var lines: Array[String] = []
	for key in keys:
		var qty := int(counts[key])
		if qty > 0:
			lines.append("%d;%s" % [qty, str(key)])
	return lines

static func count_map_total(counts: Dictionary) -> int:
	var total := 0
	for qty in counts.values():
		total += maxi(0, int(qty))
	return total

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
