extends RefCounted

# Shared client-side store for optional registered account state and typed reconnect metadata.

const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

static var is_registered: bool = false
static var account_email: String = ""
static var display_name: String = ""
static var pending_reconnect: Dictionary = {}

static func store_from_login_response(lr) -> Dictionary:
	if lr == null:
		return {}
	is_registered = bool(lr.get_is_registered())
	account_email = str(lr.get_account_email())
	var dn: String = str(lr.get_displayName())
	if not dn.is_empty():
		display_name = dn
		GS.display_name = dn
	var gid: String = str(lr.get_gameId())
	var pid: String = str(lr.get_playerId())
	var gtype: int = int(lr.get_game_type())
	var ai_id: String = str(lr.get_ai_id())
	var series_id: String = str(lr.get_series_id())
	if not gid.is_empty() and not pid.is_empty():
		pending_reconnect = {
			"game_id": gid,
			"player_id": pid,
			"game_type": gtype,
			"ai_id": ai_id,
			"series_id": series_id,
		}
		GS.gameId = gid
		GS.playerId = pid
		if gtype != GS.Types.GameType.NOGAME:
			GS.gameType = gtype
		if not ai_id.is_empty():
			GS.aiId = ai_id
		if gtype == GS.Types.GameType.P2_DRAFT or gtype == GS.Types.GameType.AI_DRAFT:
			GS.draft_id = gid
	else:
		pending_reconnect = {}
	return pending_reconnect.duplicate()

static func apply_account_response(resp) -> Dictionary:
	if resp == null:
		return {"success": false, "error_message": "Empty response."}
	var ok: bool = bool(resp.get_success())
	var err: String = str(resp.get_error_message())
	var dn: String = str(resp.get_display_name())
	var email: String = str(resp.get_email())
	var reg: bool = bool(resp.get_is_registered())
	var token: String = str(resp.get_session_token())
	var sid: String = str(resp.get_session_id())
	if ok:
		is_registered = reg
		if not email.is_empty():
			account_email = email
		if not dn.is_empty():
			display_name = dn
			GS.display_name = dn
		if not token.is_empty():
			GS.session_token = token
		if not sid.is_empty():
			GS.session_id = sid
	return {
		"success": ok,
		"error_message": err,
		"display_name": dn,
		"email": email,
		"is_registered": reg,
		"session_token": token,
		"session_id": sid,
	}

static func clear_on_logout() -> void:
	is_registered = false
	account_email = ""
	display_name = ""
	pending_reconnect = {}
	GS.session_token = ""
	GS.session_id = ""
	GS.display_name = ""
	GS.gameId = ""
	GS.playerId = ""
	GS.aiId = ""
	GS.draft_id = ""
	Bo3StateStore.clear_series_state()

static func has_pending_reconnect() -> bool:
	return not pending_reconnect.is_empty() and not str(pending_reconnect.get("game_id", "")).is_empty()

static func is_pending_draft_reconnect() -> bool:
	if not has_pending_reconnect():
		return false
	var gtype: int = int(pending_reconnect.get("game_type", 0))
	return gtype == GS.Types.GameType.P2_DRAFT or gtype == GS.Types.GameType.AI_DRAFT

static func consume_pending_reconnect() -> Dictionary:
	var copy: Dictionary = pending_reconnect.duplicate()
	pending_reconnect = {}
	return copy

static func get_account_summary() -> Dictionary:
	return {
		"is_registered": is_registered,
		"email": account_email,
		"display_name": display_name if not display_name.is_empty() else str(GS.display_name),
		"has_reconnect": has_pending_reconnect(),
	}
