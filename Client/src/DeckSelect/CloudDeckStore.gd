extends RefCounted
## Client-side state store & offline cache for synced Cloud Decks (OMEN-HISTORY-001).
## Bridges Server DeckRepository <-> DeckCatalog / DeckSelectOverlay / DeckBuilder
## with automatic local JSON fallback at user://cloud_decks_cache.json.

const CACHE_PATH := "user://cloud_decks_cache.json"
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")

static var _decks: Array[Dictionary] = []
static var _loaded_from_disk: bool = false
static var _active_cloud_deck_id: String = ""
static var _last_sync_error: String = ""

static func ensure_loaded() -> void:
	if _loaded_from_disk:
		return
	_loaded_from_disk = true
	_load_cache_from_disk()

static func clear_state(clear_disk: bool = false) -> void:
	_decks.clear()
	_active_cloud_deck_id = ""
	_last_sync_error = ""
	_loaded_from_disk = true
	if clear_disk and FileAccess.file_exists(CACHE_PATH):
		DirAccess.remove_absolute(ProjectSettings.globalize_path(CACHE_PATH))

static func get_active_cloud_deck_id() -> String:
	return _active_cloud_deck_id

static func set_active_cloud_deck_id(deck_id: String) -> void:
	_active_cloud_deck_id = deck_id.strip_edges()

static func clear_active_cloud_deck_id() -> void:
	_active_cloud_deck_id = ""

static func get_last_sync_error() -> String:
	return _last_sync_error

static func get_cloud_deck_entries() -> Array:
	ensure_loaded()
	var out: Array = []
	for d in _decks:
		out.append(d.duplicate(true))
	return out

static func find_by_id(deck_id: String) -> Dictionary:
	ensure_loaded()
	var target := deck_id.strip_edges()
	if target.is_empty():
		return {}
	for d in _decks:
		if str(d.get("id", "")) == target:
			return d.duplicate(true)
	return {}

static func find_by_name(deck_name: String) -> Dictionary:
	ensure_loaded()
	var target := deck_name.strip_edges().to_lower()
	if target.is_empty():
		return {}
	for d in _decks:
		if str(d.get("name", "")).strip_edges().to_lower() == target:
			return d.duplicate(true)
	return {}

static func proto_to_dict(saved_deck_proto) -> Dictionary:
	if saved_deck_proto == null:
		return {}
	var deck_id := str(saved_deck_proto.get_deck_id()).strip_edges()
	var deck_name := str(saved_deck_proto.get_name()).strip_edges()
	var main_lines: Array[String] = []
	for entry in saved_deck_proto.get_main_deck():
		main_lines.append(str(entry))
	var sb_lines: Array[String] = []
	for entry in saved_deck_proto.get_sideboard():
		sb_lines.append(str(entry))
	var variants: Array[Dictionary] = []
	for vp in saved_deck_proto.get_variant_preferences():
		if vp == null:
			continue
		variants.append({
			"card_id": str(vp.get_cardId()),
			"art_variant_id": str(vp.get_art_variant_id()),
			"foil_style": int(vp.get_foil_style()),
			"textless": bool(vp.get_textless()),
			"parallax_enabled": bool(vp.get_parallax_enabled()),
		})
	return {
		"id": deck_id,
		"name": deck_name,
		"path": "cloud://" + deck_id,
		"source": "cloud",
		"lines": main_lines,
		"sideboard_lines": sb_lines,
		"variant_preferences": variants,
		"created_at_epoch_ms": int(saved_deck_proto.get_created_at_epoch_ms()),
		"updated_at_epoch_ms": int(saved_deck_proto.get_updated_at_epoch_ms()),
	}

static func apply_list_response(resp) -> Array[Dictionary]:
	ensure_loaded()
	if resp == null:
		return _decks.duplicate(true)
	_last_sync_error = str(resp.get_error_message())
	if not _last_sync_error.is_empty():
		return _decks.duplicate(true)
	var next_decks: Array[Dictionary] = []
	for proto_deck in resp.get_decks():
		var d := proto_to_dict(proto_deck)
		if not d.is_empty():
			next_decks.append(d)
	_decks = next_decks
	_save_cache_to_disk()
	return _decks.duplicate(true)

static func apply_save_response(resp) -> Dictionary:
	ensure_loaded()
	if resp == null:
		return {"success": false, "error_message": "Empty response", "deck": {}}
	var ok := bool(resp.get_success())
	var err := str(resp.get_error_message())
	var deck_dict: Dictionary = {}
	if ok and resp.get_deck() != null:
		deck_dict = proto_to_dict(resp.get_deck())
		upsert_entry(deck_dict)
		_active_cloud_deck_id = str(deck_dict.get("id", ""))
	_last_sync_error = err
	return {"success": ok, "error_message": err, "deck": deck_dict}

static func apply_delete_response(resp) -> Dictionary:
	ensure_loaded()
	if resp == null:
		return {"success": false, "deck_id": "", "error_message": "Empty response"}
	var ok := bool(resp.get_success())
	var deck_id := str(resp.get_deck_id()).strip_edges()
	var err := str(resp.get_error_message())
	if ok and not deck_id.is_empty():
		remove_entry(deck_id)
		if _active_cloud_deck_id == deck_id:
			_active_cloud_deck_id = ""
	_last_sync_error = err
	return {"success": ok, "deck_id": deck_id, "error_message": err}

static func upsert_entry(deck_dict: Dictionary) -> void:
	ensure_loaded()
	var deck_id := str(deck_dict.get("id", "")).strip_edges()
	if deck_id.is_empty():
		return
	var replaced := false
	for i in range(_decks.size()):
		if str(_decks[i].get("id", "")) == deck_id:
			_decks[i] = deck_dict.duplicate(true)
			replaced = true
			break
	if not replaced:
		_decks.insert(0, deck_dict.duplicate(true))
	_save_cache_to_disk()

static func remove_entry(deck_id: String) -> bool:
	ensure_loaded()
	var target := deck_id.strip_edges()
	for i in range(_decks.size()):
		if str(_decks[i].get("id", "")) == target:
			_decks.remove_at(i)
			_save_cache_to_disk()
			return true
	return false

static func _save_cache_to_disk() -> void:
	var file := FileAccess.open(CACHE_PATH, FileAccess.WRITE)
	if file == null:
		return
	file.store_string(JSON.stringify({"version": 1, "decks": _decks}))
	file.close()

static func _load_cache_from_disk() -> void:
	_decks.clear()
	if not FileAccess.file_exists(CACHE_PATH):
		return
	var file := FileAccess.open(CACHE_PATH, FileAccess.READ)
	if file == null:
		return
	var text := file.get_as_text()
	file.close()
	var parsed = JSON.parse_string(text)
	if not (parsed is Dictionary):
		return
	var raw_decks = parsed.get("decks", [])
	if not (raw_decks is Array):
		return
	for item in raw_decks:
		if item is Dictionary and not str(item.get("id", "")).is_empty():
			_decks.append(item)
