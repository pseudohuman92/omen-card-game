extends RefCounted
## Client-side state store for Runtime Format Selection (EXPANDED_ALL vs SET1_STANDARD),
## AI Difficulty Tiers (Novice / Standard / Tactical), and 6-Pack Sealed Pool state
## (OMEN-MODES-001). Uses GS metadata so MainMenu, DeckBuilder, Draft, and TournamentRuns
## stay synchronized without editing GlobalScripts/GameState.gd.

const META_CARD_FORMAT := "modes_card_format"
const META_AI_DIFFICULTY := "modes_ai_difficulty"
const META_SEALED_POOL_ID := "modes_sealed_pool_id"
const META_SEALED_POOL_CARDS := "modes_sealed_pool_cards"
const META_SEALED_POOL_FORMAT := "modes_sealed_pool_format"
const META_SEALED_POOL_SEED := "modes_sealed_pool_seed"
const META_SEALED_MODE := "modes_sealed_mode"
const META_ACTIVE_QUEUE_TYPE := "modes_active_queue_type"

const FORMAT_EXPANDED := "expanded"
const FORMAT_SET1_STANDARD := "set1_standard"

const DIFF_NOVICE := "novice"
const DIFF_STANDARD := "standard"
const DIFF_TACTICAL := "tactical"

static func get_card_format() -> String:
	if GS.has_meta(META_CARD_FORMAT):
		var fmt: String = str(GS.get_meta(META_CARD_FORMAT))
		if fmt == FORMAT_SET1_STANDARD:
			return FORMAT_SET1_STANDARD
	return FORMAT_EXPANDED

static func set_card_format(fmt: String) -> void:
	GS.set_meta(META_CARD_FORMAT, FORMAT_SET1_STANDARD if fmt == FORMAT_SET1_STANDARD else FORMAT_EXPANDED)

static func get_card_format_enum() -> int:
	if get_card_format() == FORMAT_SET1_STANDARD:
		return GS.Types.CardFormat.CARD_FORMAT_SET1_STANDARD
	return GS.Types.CardFormat.CARD_FORMAT_EXPANDED_ALL

static func card_format_key_from_enum(fmt_enum: int) -> String:
	if fmt_enum == GS.Types.CardFormat.CARD_FORMAT_SET1_STANDARD:
		return FORMAT_SET1_STANDARD
	return FORMAT_EXPANDED

static func card_format_label(fmt: String = "") -> String:
	var effective: String = get_card_format() if fmt.is_empty() else fmt
	return "SET 1 STANDARD" if effective == FORMAT_SET1_STANDARD else "EXPANDED (S1+S2)"

static func get_ai_difficulty() -> String:
	if GS.has_meta(META_AI_DIFFICULTY):
		var diff: String = str(GS.get_meta(META_AI_DIFFICULTY))
		if diff == DIFF_NOVICE or diff == DIFF_TACTICAL:
			return diff
	return DIFF_STANDARD

static func set_ai_difficulty(diff: String) -> void:
	var norm: String = DIFF_STANDARD
	if diff == DIFF_NOVICE:
		norm = DIFF_NOVICE
	elif diff == DIFF_TACTICAL:
		norm = DIFF_TACTICAL
	GS.set_meta(META_AI_DIFFICULTY, norm)

static func get_ai_difficulty_enum() -> int:
	var diff: String = get_ai_difficulty()
	if diff == DIFF_NOVICE:
		return GS.Types.AiDifficulty.AI_DIFFICULTY_NOVICE
	if diff == DIFF_TACTICAL:
		return GS.Types.AiDifficulty.AI_DIFFICULTY_TACTICAL
	return GS.Types.AiDifficulty.AI_DIFFICULTY_STANDARD

static func ai_difficulty_key_from_enum(diff_enum: int) -> String:
	if diff_enum == GS.Types.AiDifficulty.AI_DIFFICULTY_NOVICE:
		return DIFF_NOVICE
	if diff_enum == GS.Types.AiDifficulty.AI_DIFFICULTY_TACTICAL:
		return DIFF_TACTICAL
	return DIFF_STANDARD

static func ai_difficulty_label(diff: String = "") -> String:
	var effective: String = get_ai_difficulty() if diff.is_empty() else diff
	if effective == DIFF_NOVICE:
		return "NOVICE"
	if effective == DIFF_TACTICAL:
		return "TACTICAL"
	return "STANDARD"

static func set_sealed_pool(pool_id: String, pool_cards: Array, card_format: String = FORMAT_EXPANDED, seed: int = 0) -> void:
	var copy: Array[String] = []
	for line in pool_cards:
		copy.append(str(line))
	GS.set_meta(META_SEALED_POOL_ID, pool_id)
	GS.set_meta(META_SEALED_POOL_CARDS, copy)
	GS.set_meta(META_SEALED_POOL_FORMAT, card_format)
	GS.set_meta(META_SEALED_POOL_SEED, seed)
	GS.set_meta(META_SEALED_MODE, not pool_id.is_empty() and not copy.is_empty())

static func store_sealed_pool_from_proto(pool_proto) -> Dictionary:
	if pool_proto == null:
		return {}
	var pid: String = str(pool_proto.get_poolId())
	var cards: Array[String] = []
	for line in pool_proto.get_poolCards():
		cards.append(str(line))
	var fmt: String = card_format_key_from_enum(int(pool_proto.get_cardFormat()))
	var seed_val: int = int(pool_proto.get_seed())
	set_sealed_pool(pid, cards, fmt, seed_val)
	return {
		"pool_id": pid,
		"pool_cards": cards,
		"card_format": fmt,
		"seed": seed_val,
	}

static func get_sealed_pool_id() -> String:
	if GS.has_meta(META_SEALED_POOL_ID):
		return str(GS.get_meta(META_SEALED_POOL_ID))
	return ""

static func get_sealed_pool_cards() -> Array:
	if GS.has_meta(META_SEALED_POOL_CARDS):
		var raw = GS.get_meta(META_SEALED_POOL_CARDS)
		if raw is Array:
			return raw
	return []

static func is_sealed_mode() -> bool:
	return bool(GS.get_meta(META_SEALED_MODE, false))

static func set_sealed_mode(enabled: bool) -> void:
	GS.set_meta(META_SEALED_MODE, enabled)

static func clear_sealed_pool() -> void:
	GS.set_meta(META_SEALED_POOL_ID, "")
	GS.set_meta(META_SEALED_POOL_CARDS, [])
	GS.set_meta(META_SEALED_POOL_FORMAT, FORMAT_EXPANDED)
	GS.set_meta(META_SEALED_POOL_SEED, 0)
	GS.set_meta(META_SEALED_MODE, false)

static func set_active_queue_type(game_type: int) -> void:
	GS.set_meta(META_ACTIVE_QUEUE_TYPE, game_type)

static func get_active_queue_type() -> int:
	return int(GS.get_meta(META_ACTIVE_QUEUE_TYPE, 0))

static func clear_all() -> void:
	set_card_format(FORMAT_EXPANDED)
	set_ai_difficulty(DIFF_STANDARD)
	clear_sealed_pool()
	set_active_queue_type(0)
