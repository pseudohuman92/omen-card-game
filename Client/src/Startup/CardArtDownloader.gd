extends Node

# Startup art check. omen_cards.json defines expected set/name paths. Bundled
# images win, downloaded images live under user://, and absent repository files are
# left for the normal placeholder rendering path.

signal progress_changed(completed: int, total: int, message: String)
signal finished(total: int, existing: int, downloaded: int, failed: Array, problem: String)

const CARD_DATABASE = "res://assets/card-data/omen_cards.json"
const REPOSITORY_DATABASE_URL = "https://raw.githubusercontent.com/pseudohuman92/omen-card-game/main/Guides/omen_cards.json"
const REPOSITORY_ART_ROOT = "https://raw.githubusercontent.com/pseudohuman92/omen-card-game/main/Card%20Art/"
const BUNDLED_ROOT = "res://assets/card-images/"
const CACHE_ROOT = "user://card-art/"
const LOCAL_MANIFEST_PATH = "user://card-art/_manifest.json"

var has_started := false
var last_completed := 0
var last_total := 0
var last_message := "Checking card art..."
var last_problem := ""
var last_failed_count := 0
var _running := false
var _expected_paths: Dictionary = {}
var _expected_hashes: Dictionary = {}
var _local_manifest: Dictionary = {}


func is_running() -> bool:
	return _running

func _load_local_manifest() -> void:
	_local_manifest.clear()
	if not FileAccess.file_exists(LOCAL_MANIFEST_PATH):
		return
	var file := FileAccess.open(LOCAL_MANIFEST_PATH, FileAccess.READ)
	if file == null:
		return
	var parsed = JSON.parse_string(file.get_as_text())
	if parsed is Dictionary:
		_local_manifest = parsed

func _save_local_manifest() -> void:
	var directory := ProjectSettings.globalize_path(LOCAL_MANIFEST_PATH.get_base_dir())
	DirAccess.make_dir_recursive_absolute(directory)
	var file := FileAccess.open(LOCAL_MANIFEST_PATH, FileAccess.WRITE)
	if file != null:
		file.store_string(JSON.stringify(_local_manifest, "  "))
		file.close()

func get_expected_hash(path: String) -> String:
	return str(_expected_hashes.get(path, ""))

func record_cached_hash(path: String, sha256_hex: String) -> void:
	if sha256_hex.is_empty():
		return
	_local_manifest[path] = sha256_hex
	_save_local_manifest()

func is_cache_stale(path: String, expected_hash: String = "") -> bool:
	var target_hash := expected_hash if not expected_hash.is_empty() else get_expected_hash(path)
	if target_hash.is_empty():
		return false
	var cached_hash := str(_local_manifest.get(path, ""))
	if not cached_hash.is_empty():
		return cached_hash != target_hash
	# Legacy cached file without manifest metadata: verify actual PNG bytes against expected hash.
	var cached_file := CACHE_ROOT + path
	if not FileAccess.file_exists(cached_file):
		return true
	var actual_hash := _sha256_bytes(FileAccess.get_file_as_bytes(cached_file))
	if actual_hash == target_hash:
		_local_manifest[path] = actual_hash
		_save_local_manifest()
		return false
	return true

func _sha256_bytes(data: PackedByteArray) -> String:
	var ctx := HashingContext.new()
	ctx.start(HashingContext.HASH_SHA256)
	ctx.update(data)
	return ctx.finish().hex_encode()

func start() -> void:
	# Count local art before requesting repository art; existing up-to-date files never consume bandwidth.
	if _running:
		return
	_running = true
	has_started = true
	last_problem = ""
	last_failed_count = 0
	_expected_paths.clear()
	_expected_hashes.clear()
	_load_local_manifest()
	_report_progress(0, 0, "Checking card art...")
	var database_error := await _read_card_database()
	if not database_error.is_empty():
		_report_finished(0, 0, 0, [], database_error)
		_running = false
		return

	var missing: Array[String] = []
	for path in _expected_paths:
		if not _has_art(path):
			missing.append(path)
	var total := _expected_paths.size()
	var existing := total - missing.size()
	_report_progress(existing, total, "Found %d of %d card images locally." % [existing, total])
	if missing.is_empty():
		_report_finished(total, existing, 0, [], "")
		_running = false
		return

	var failed: Array[String] = []
	var downloaded := 0
	var completed := existing
	var checked := 0
	var first_error := ""
	for path in missing:
		_report_progress(completed, total, "Checking %d of %d missing/updated images: %s" % [checked + 1, missing.size(), path.get_file().get_basename()])
		if _has_art(path):
			existing += 1 # Another download already supplied it; never fetch up-to-date art again.
		else:
			_report_progress(completed, total, "Downloading %s..." % path.get_file().get_basename())
			var download_error := await _download_image(path)
			if download_error == "missing":
				failed.append(path)
			elif download_error.is_empty():
				downloaded += 1
			else:
				failed.append(path)
				if first_error.is_empty():
					first_error = download_error
		checked += 1
		completed += 1
		_report_progress(completed, total, "Checked %d of %d missing/updated images." % [checked, missing.size()])
	_report_finished(total, existing, downloaded, failed, first_error)
	_running = false


func _read_card_database() -> String:
	# Validate path components before using database strings as cache paths.
	var file := FileAccess.open(CARD_DATABASE, FileAccess.READ)
	if file != null:
		var local_error := _parse_card_database(file.get_as_text())
		if local_error.is_empty():
			return ""
	# A clean editor checkout or an incomplete export may lack staged JSON.
	progress_changed.emit(0, 0, "Downloading card database from the repository...")
	var reply := await _fetch_url(REPOSITORY_DATABASE_URL)
	if not reply.ok:
		return "Could not open the bundled card database or download it from the repository (HTTP %d)." % reply.code
	return _parse_card_database(reply.body.get_string_from_utf8())


func _parse_card_database(contents: String) -> String:
	_expected_paths.clear()
	_expected_hashes.clear()
	var database = JSON.parse_string(contents)
	if not database is Dictionary or not database.get("cards") is Array:
		return "The card database is invalid."
	for card in database.cards:
		if not card is Dictionary:
			continue
		var id := str(card.get("id", ""))
		var set_name := id.get_slice(".", 0)
		var card_name := str(card.get("name", ""))
		if not id.contains(".") or not _safe_name(set_name) or not _safe_name(card_name):
			continue
		var rel_path := set_name.path_join(card_name + ".png")
		_expected_paths[rel_path] = true
		var expected_sha := str(card.get("artSha256", "")).strip_edges()
		if not expected_sha.is_empty():
			_expected_hashes[rel_path] = expected_sha
	if database.get("tokenArt") is Dictionary:
		var token_art: Dictionary = database.tokenArt
		for raw_rel in token_art.keys():
			var rel_str := str(raw_rel).strip_edges()
			var parts := rel_str.split("/")
			if parts.size() != 2 or not _safe_name(parts[0]) or not _safe_name(parts[1]):
				continue
			_expected_paths[rel_str] = true
			var meta = token_art[raw_rel]
			if meta is Dictionary:
				var token_sha := str(meta.get("artSha256", "")).strip_edges()
				if not token_sha.is_empty():
					_expected_hashes[rel_str] = token_sha
		if CS != null and CS.has_method("_cache_token_focal_crops"):
			CS._cache_token_focal_crops(token_art)
	if _expected_paths.is_empty():
		return "The card database contains no usable cards."
	GS.preview_catalogue = database.cards
	return ""


func _has_art(path: String) -> bool:
	if ResourceLoader.exists(BUNDLED_ROOT + path, "Texture2D"):
		return true
	if FileAccess.file_exists(BUNDLED_ROOT + path):
		return true
	if not FileAccess.file_exists(CACHE_ROOT + path):
		return false
	if is_cache_stale(path):
		return false
	var cached := Image.new()
	return cached.load(CACHE_ROOT + path) == OK and not cached.is_empty()


func _art_url(path: String) -> String:
	var encoded := PackedStringArray()
	for component in path.split("/"):
		encoded.append(component.uri_encode())
	return REPOSITORY_ART_ROOT + "/".join(encoded)


func _download_image(path: String) -> String:
	var reply := await _fetch_url(_art_url(path))
	if reply.code == 404:
		return "missing"
	if not reply.ok:
		return "Could not download repository card art (HTTP %d)." % reply.code
	var image := Image.new()
	if image.load_png_from_buffer(reply.body) != OK or image.is_empty():
		return "The repository did not return a readable PNG."
	var destination := CACHE_ROOT + path
	var directory := ProjectSettings.globalize_path(destination.get_base_dir())
	if DirAccess.make_dir_recursive_absolute(directory) != OK:
		return "Could not create the card art cache."
	var temporary := destination + ".tmp"
	var out_file := FileAccess.open(temporary, FileAccess.WRITE)
	if out_file == null:
		return "Could not save downloaded card art."
	out_file.store_buffer(reply.body)
	out_file.close()
	if DirAccess.rename_absolute(ProjectSettings.globalize_path(temporary), ProjectSettings.globalize_path(destination)) != OK:
		DirAccess.remove_absolute(ProjectSettings.globalize_path(temporary))
		return "Could not finish saving downloaded card art."
	var recorded_sha := get_expected_hash(path)
	if recorded_sha.is_empty():
		recorded_sha = _sha256_bytes(reply.body)
	record_cached_hash(path, recorded_sha)
	if CS != null and CS.has_method("invalidate_downloaded_art"):
		CS.invalidate_downloaded_art(path)
	return ""


func _fetch_url(url: String) -> Dictionary:
	var request_node := HTTPRequest.new()
	request_node.timeout = 25.0
	request_node.max_redirects = 8
	_configure_https_proxy(request_node)
	add_child(request_node)
	var request_error := request_node.request(url)
	if request_error != OK:
		request_node.queue_free()
		return {"ok": false, "code": 0, "body": PackedByteArray()}
	var response: Array = await request_node.request_completed
	request_node.queue_free()
	return {
		"ok": response[0] == HTTPRequest.RESULT_SUCCESS and response[1] == 200,
		"code": response[1],
		"body": response[3],
	}


func _configure_https_proxy(request_node: HTTPRequest) -> void:
	if OS.has_feature("web"):
		return
	var proxy := OS.get_environment("HTTPS_PROXY")
	if proxy.is_empty():
		proxy = OS.get_environment("https_proxy")
	if proxy.is_empty():
		return
	var address := proxy.trim_prefix("http://").trim_prefix("https://").get_slice("/", 0)
	var separator := address.rfind(":")
	if separator < 1:
		return
	var host := address.substr(0, separator)
	var port := address.substr(separator + 1)
	if not port.is_valid_int() or int(port) < 1 or int(port) > 65535:
		return
	request_node.set_https_proxy(host, int(port))


func _safe_name(value: String) -> bool:
	return not value.is_empty() and value != "." and value != ".." and not value.contains("/") and not value.contains("\\")

func _report_progress(completed: int, total: int, message: String) -> void:
	last_completed = completed
	last_total = total
	last_message = message
	progress_changed.emit(completed, total, message)

func _report_finished(total: int, existing: int, downloaded: int, failed: Array, problem: String) -> void:
	last_total = total
	last_completed = total
	last_problem = problem
	last_failed_count = failed.size()
	last_message = "Card art ready" if problem.is_empty() else problem
	finished.emit(total, existing, downloaded, failed, problem)
