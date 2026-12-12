extends RefCounted

# Shared client-side store for optional registered account state and typed reconnect metadata.

const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

const DEFAULT_SESSION_PATH := "user://auth_session.cfg"

static var is_registered: bool = false
static var account_email: String = ""
static var display_name: String = ""
static var linked_providers: Array[String] = []
static var remember_me: bool = true
static var auth_providers: Array = []
static var pending_reconnect: Dictionary = {}
static var _session_path_override: String = ""

static func set_session_path_override(path: String) -> void:
	_session_path_override = path

static func get_session_path() -> String:
	return _session_path_override if not _session_path_override.is_empty() else DEFAULT_SESSION_PATH

static func store_from_login_response(lr) -> Dictionary:
	if lr == null:
		return {}
	is_registered = bool(lr.get_is_registered())
	account_email = str(lr.get_account_email())
	linked_providers = _extract_string_array(lr.get_linked_providers())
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
	var providers: Array[String] = _extract_string_array(resp.get_linked_providers())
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
		if not providers.is_empty():
			linked_providers = providers
	return {
		"success": ok,
		"error_message": err,
		"display_name": dn,
		"email": email,
		"is_registered": reg,
		"session_token": token,
		"session_id": sid,
		"linked_providers": providers,
	}

static func store_auth_providers(resp) -> Array:
	var out: Array = []
	if resp == null:
		auth_providers = out
		return out
	var raw_list = resp.get_providers()
	if raw_list is Array:
		for item in raw_list:
			if item == null:
				continue
			out.append({
				"provider_id": str(item.get_provider_id()),
				"display_name": str(item.get_display_name()),
				"enabled": bool(item.get_enabled()),
				"authorization_url": str(item.get_authorization_url()),
				"state": str(item.get_state()),
				"status_message": str(item.get_status_message()),
			})
	auth_providers = out
	return out.duplicate(true)

static func save_session(persist_token: bool = true) -> int:
	remember_me = persist_token
	var path := get_session_path()
	if not persist_token:
		clear_saved_session()
		return OK
	var cfg := ConfigFile.new()
	cfg.set_value("session", "session_token", str(GS.session_token))
	cfg.set_value("session", "session_id", str(GS.session_id))
	cfg.set_value("session", "display_name", display_name if not display_name.is_empty() else str(GS.display_name))
	cfg.set_value("session", "email", account_email)
	cfg.set_value("session", "is_registered", is_registered)
	cfg.set_value("session", "remember_me", true)
	cfg.set_value("session", "linked_providers", linked_providers)
	return cfg.save(path)

static func load_saved_session() -> Dictionary:
	var path := get_session_path()
	var cfg := ConfigFile.new()
	if cfg.load(path) != OK:
		return {}
	var token := str(cfg.get_value("session", "session_token", ""))
	if token.is_empty():
		return {}
	var sid := str(cfg.get_value("session", "session_id", ""))
	var dn := str(cfg.get_value("session", "display_name", ""))
	var email := str(cfg.get_value("session", "email", ""))
	var reg := bool(cfg.get_value("session", "is_registered", false))
	var rem := bool(cfg.get_value("session", "remember_me", true))
	var raw_provs = cfg.get_value("session", "linked_providers", [])
	var provs: Array[String] = _extract_string_array(raw_provs)
	return {
		"session_token": token,
		"session_id": sid,
		"display_name": dn,
		"email": email,
		"is_registered": reg,
		"remember_me": rem,
		"linked_providers": provs,
	}

static func has_saved_session() -> bool:
	return not load_saved_session().is_empty()

static func clear_saved_session() -> void:
	var path := get_session_path()
	var abs_path := ProjectSettings.globalize_path(path)
	if FileAccess.file_exists(path):
		DirAccess.remove_absolute(abs_path)

static func clear_on_logout() -> void:
	is_registered = false
	account_email = ""
	display_name = ""
	linked_providers = []
	pending_reconnect = {}
	GS.session_token = ""
	GS.session_id = ""
	GS.display_name = ""
	GS.gameId = ""
	GS.playerId = ""
	GS.aiId = ""
	GS.draft_id = ""
	Bo3StateStore.clear_series_state()
	clear_saved_session()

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
		"linked_providers": linked_providers.duplicate(),
		"remember_me": remember_me,
		"has_reconnect": has_pending_reconnect(),
	}

static func _extract_string_array(raw) -> Array[String]:
	var out: Array[String] = []
	if raw is Array:
		for item in raw:
			var s := str(item).strip_edges()
			if not s.is_empty() and not out.has(s):
				out.append(s)
	return out
