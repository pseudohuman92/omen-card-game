extends RefCounted
## Client-side state store and protobuf adapter for Private Match Lobbies,
## Challenge Codes, and Read-Only Live Spectator Mode (OMEN-SOCIAL-001).
## Stores session-scoped state on GS metadata so MainMenu, PrivateLobbyPanel,
## PrivateDraftScene, and GameBoard stay synchronized without editing GameState.gd.

const META_LOBBY_STATE := "social_private_lobby_state"
const META_SPECTATOR_SESSION := "social_spectator_session"
const META_PENDING_DIRECT_MATCH := "social_pending_direct_match"
const META_PENDING_PRIVATE_DRAFT := "social_pending_private_draft"
const META_ROOM_CODE := "social_active_room_code"
const META_SPECTATOR_COUNT := "social_spectator_count"
const META_SPECTATOR_SIDEBOARDING := "social_spectator_sideboarding"
const META_IS_PRIVATE_MATCH := "social_is_private_match"
const META_ALLOW_SPECTATORS := "social_allow_spectators"

const CODE_ALPHABET := "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
const ROOM_CODE_LENGTH := 6

static func normalize_room_code(raw: String) -> String:
	var out := ""
	for i in range(raw.length()):
		var ch := raw.substr(i, 1)
		if ch == " " or ch == "-" or ch == "\t" or ch == "\n" or ch == "\r":
			continue
		var upper := ch.to_upper()
		if not CODE_ALPHABET.contains(upper):
			return ""
		out += upper
	return out if out.length() == ROOM_CODE_LENGTH else ""

static func format_room_code_display(code: String) -> String:
	var norm := normalize_room_code(code)
	if norm.is_empty():
		return code.strip_edges().to_upper()
	return norm.substr(0, 3) + " - " + norm.substr(3, 3)

static func lobby_format_key(fmt_enum: int) -> String:
	match fmt_enum:
		GS.Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED:
			return "constructed"
		GS.Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT:
			return "draft"
		_:
			return "unspecified"

static func lobby_status_key(status_enum: int) -> String:
	match status_enum:
		GS.Types.PrivateLobbyStatus.PRIVATE_LOBBY_WAITING:
			return "waiting"
		GS.Types.PrivateLobbyStatus.PRIVATE_LOBBY_STARTED:
			return "started"
		GS.Types.PrivateLobbyStatus.PRIVATE_LOBBY_CANCELLED:
			return "cancelled"
		GS.Types.PrivateLobbyStatus.PRIVATE_LOBBY_EXPIRED:
			return "expired"
		GS.Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED:
			return "rejected"
		_:
			return "unspecified"

static func lobby_proto_to_dict(proto) -> Dictionary:
	if proto == null:
		return {}
	return {
		"room_code": str(proto.get_room_code()),
		"format_enum": int(proto.get_format()),
		"format": lobby_format_key(int(proto.get_format())),
		"best_of_three": bool(proto.get_best_of_three()),
		"allow_spectators": bool(proto.get_allow_spectators()),
		"status_enum": int(proto.get_status()),
		"status": lobby_status_key(int(proto.get_status())),
		"host_display_name": str(proto.get_host_display_name()),
		"guest_display_name": str(proto.get_guest_display_name()),
		"match_id": str(proto.get_match_id()),
		"draft_id": str(proto.get_draft_id()),
		"expires_at_epoch_ms": int(proto.get_expires_at_epoch_ms()),
		"error_message": str(proto.get_error_message()),
		"is_host": bool(proto.get_is_host()),
	}

static func store_lobby_dict(d: Dictionary) -> void:
	GS.set_meta(META_LOBBY_STATE, d.duplicate(true))

static func store_lobby_from_proto(proto) -> Dictionary:
	var d := lobby_proto_to_dict(proto)
	if not d.is_empty():
		store_lobby_dict(d)
	return d

static func get_lobby_state() -> Dictionary:
	if GS.has_meta(META_LOBBY_STATE):
		var raw = GS.get_meta(META_LOBBY_STATE)
		if raw is Dictionary:
			return raw
	return {}

static func clear_lobby_state() -> void:
	GS.set_meta(META_LOBBY_STATE, {})

static func set_spectator_session(active: bool, match_id: String = "", room_code: String = "", spectator_count: int = 0) -> void:
	if not active:
		clear_spectator_session()
		return
	GS.set_meta(META_SPECTATOR_SESSION, {
		"active": true,
		"match_id": match_id,
		"room_code": room_code,
		"spectator_count": maxi(0, spectator_count),
		"sideboarding": false,
	})
	GS.set_meta(META_ROOM_CODE, room_code)
	GS.set_meta(META_SPECTATOR_COUNT, maxi(0, spectator_count))
	GS.set_meta(META_SPECTATOR_SIDEBOARDING, false)
	GS.is_spectating_ai_match = true

static func clear_spectator_session() -> void:
	GS.set_meta(META_SPECTATOR_SESSION, {})
	GS.set_meta(META_SPECTATOR_SIDEBOARDING, false)
	GS.set_meta(META_SPECTATOR_COUNT, 0)

static func get_spectator_session() -> Dictionary:
	if GS.has_meta(META_SPECTATOR_SESSION):
		var raw = GS.get_meta(META_SPECTATOR_SESSION)
		if raw is Dictionary:
			return raw
	return {}

static func is_spectating() -> bool:
	var sess := get_spectator_session()
	return bool(sess.get("active", false))

static func set_match_social_meta(room_code: String, is_private: bool, allow_spectators: bool, spectator_count: int = 0) -> void:
	GS.set_meta(META_ROOM_CODE, room_code)
	GS.set_meta(META_IS_PRIVATE_MATCH, is_private)
	GS.set_meta(META_ALLOW_SPECTATORS, allow_spectators)
	GS.set_meta(META_SPECTATOR_COUNT, maxi(0, spectator_count))

static func get_active_room_code() -> String:
	if GS.has_meta(META_ROOM_CODE):
		return str(GS.get_meta(META_ROOM_CODE))
	return ""

static func is_private_match() -> bool:
	return bool(GS.get_meta(META_IS_PRIVATE_MATCH)) if GS.has_meta(META_IS_PRIVATE_MATCH) else false

static func get_spectator_count() -> int:
	return maxi(0, int(GS.get_meta(META_SPECTATOR_COUNT))) if GS.has_meta(META_SPECTATOR_COUNT) else 0

static func is_spectator_sideboarding() -> bool:
	return bool(GS.get_meta(META_SPECTATOR_SIDEBOARDING)) if GS.has_meta(META_SPECTATOR_SIDEBOARDING) else false

static func apply_spectator_status_proto(proto) -> Dictionary:
	if proto == null:
		return {}
	var room_code := str(proto.get_room_code())
	var count := maxi(0, int(proto.get_spectator_count()))
	var sideboarding := bool(proto.get_sideboarding())
	var is_spec := bool(proto.get_is_spectator())
	var match_id := str(proto.get_match_id())
	if not room_code.is_empty():
		GS.set_meta(META_ROOM_CODE, room_code)
	GS.set_meta(META_SPECTATOR_COUNT, count)
	GS.set_meta(META_SPECTATOR_SIDEBOARDING, sideboarding)
	if is_spec:
		var sess := get_spectator_session()
		sess["active"] = true
		if not match_id.is_empty():
			sess["match_id"] = match_id
		if not room_code.is_empty():
			sess["room_code"] = room_code
		sess["spectator_count"] = count
		sess["sideboarding"] = sideboarding
		GS.set_meta(META_SPECTATOR_SESSION, sess)
	return {
		"match_id": match_id,
		"room_code": room_code,
		"spectator_count": count,
		"is_spectator": is_spec,
		"sideboarding": sideboarding,
		"series": proto.get_series(),
	}

static func set_pending_direct_match(payload: Dictionary) -> void:
	GS.set_meta(META_PENDING_DIRECT_MATCH, payload.duplicate(false))

static func has_pending_direct_match() -> bool:
	if GS.has_meta(META_PENDING_DIRECT_MATCH):
		var raw = GS.get_meta(META_PENDING_DIRECT_MATCH)
		return raw is Dictionary and not raw.is_empty()
	return false

static func consume_pending_direct_match() -> Dictionary:
	if not GS.has_meta(META_PENDING_DIRECT_MATCH):
		return {}
	var raw = GS.get_meta(META_PENDING_DIRECT_MATCH)
	GS.set_meta(META_PENDING_DIRECT_MATCH, {})
	return raw if raw is Dictionary else {}

static func set_pending_private_draft(draft_state, meta: Dictionary = {}) -> void:
	GS.set_meta(META_PENDING_PRIVATE_DRAFT, {
		"draft": draft_state,
		"meta": meta.duplicate(true),
	})

static func consume_pending_private_draft() -> Dictionary:
	if not GS.has_meta(META_PENDING_PRIVATE_DRAFT):
		return {}
	var raw = GS.get_meta(META_PENDING_PRIVATE_DRAFT)
	GS.set_meta(META_PENDING_PRIVATE_DRAFT, {})
	return raw if raw is Dictionary else {}

static func format_spectator_hud_label(room_code: String, spectator_count: int, sideboarding: bool = false, match_id: String = "") -> String:
	var parts: Array[String] = ["SPECTATING"]
	if not room_code.is_empty():
		parts.append("ROOM %s" % room_code.to_upper())
	elif not match_id.is_empty():
		parts.append("MATCH %s" % match_id.substr(0, mini(8, match_id.length())).to_upper())
	parts.append("%d WATCHING" % maxi(1, spectator_count))
	if sideboarding:
		parts.append("SIDEBOARDING")
	return "  ·  ".join(parts)

static func clear_all() -> void:
	clear_lobby_state()
	clear_spectator_session()
	GS.set_meta(META_PENDING_DIRECT_MATCH, {})
	GS.set_meta(META_PENDING_PRIVATE_DRAFT, {})
	GS.set_meta(META_ROOM_CODE, "")
	GS.set_meta(META_IS_PRIVATE_MATCH, false)
	GS.set_meta(META_ALLOW_SPECTATORS, false)
