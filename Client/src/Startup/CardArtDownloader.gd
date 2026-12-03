extends Node

# Startup art check. omen_cards.json defines expected set/name paths. Bundled
# images win, downloaded images live under user://, and absent Drive files are
# left for the normal placeholder rendering path.

signal progress_changed(completed: int, total: int, message: String)
signal finished(total: int, existing: int, downloaded: int, failed: Array, problem: String)

const CARD_DATABASE = "res://assets/card-data/omen_cards.json"
const DRIVE_FOLDER_URL = "https://drive.google.com/drive/folders/1WSF5v_nwU24isfVdMM6Vt4LBmwcoqtDA?usp=sharing"
const BUNDLED_ROOT = "res://assets/card-images/"
const CACHE_ROOT = "user://card-art/"
const MAX_FOLDER_DEPTH = 5

var _running := false
var _expected_paths: Dictionary = {}
var _drive_files: Dictionary = {}
var _visited_folders: Dictionary = {}


func start() -> void:
	# Count local art before listing Drive; existing files never consume bandwidth.
	if _running:
		return
	_running = true
	_expected_paths.clear()
	_drive_files.clear()
	_visited_folders.clear()
	progress_changed.emit(0, 0, "Checking card art...")
	var database_error := _read_card_database()
	if not database_error.is_empty():
		finished.emit(0, 0, 0, [], database_error)
		_running = false
		return

	var missing: Array[String] = []
	for path in _expected_paths:
		if not _has_art(path):
			missing.append(path)
	var total := _expected_paths.size()
	var existing := total - missing.size()
	progress_changed.emit(existing, total, "Found %d of %d card images locally." % [existing, total])
	if missing.is_empty():
		finished.emit(total, existing, 0, [], "")
		_running = false
		return

	var folder_id := _id_after(DRIVE_FOLDER_URL, "/folders/")
	if not _valid_drive_id(folder_id):
		finished.emit(total, existing, 0, missing, "The card art Drive link is invalid.")
		_running = false
		return
	progress_changed.emit(existing, total, "Looking for missing card art in Google Drive...")
	var problem := await _index_folder(folder_id, "", 0)
	if not problem.is_empty():
		finished.emit(total, existing, 0, missing, problem)
		_running = false
		return
	if _drive_files.is_empty():
		progress_changed.emit(total, total, "Card art check complete.")
		finished.emit(total, existing, 0, missing, "")
		_running = false
		return

	var failed: Array[String] = []
	var downloaded := 0
	var completed := existing
	var checked := 0
	var first_error := ""
	for path in missing:
		progress_changed.emit(completed, total, "Checking %d of %d missing images: %s" % [checked + 1, missing.size(), path.get_file().get_basename()])
		if _has_art(path):
			existing += 1 # Another download already supplied it; never fetch existing art again.
		elif _drive_files.has(path):
			progress_changed.emit(completed, total, "Downloading %s..." % path.get_file().get_basename())
			var download_error := await _download_image(_drive_files[path], path)
			if download_error.is_empty():
				downloaded += 1
			else:
				failed.append(path)
				if first_error.is_empty():
					first_error = download_error
		else:
			failed.append(path)
		checked += 1
		completed += 1
		progress_changed.emit(completed, total, "Checked %d of %d missing images." % [checked, missing.size()])
	finished.emit(total, existing, downloaded, failed, first_error)
	_running = false


func _read_card_database() -> String:
	# Validate path components before using database strings as cache paths.
	var file := FileAccess.open(CARD_DATABASE, FileAccess.READ)
	if file == null:
		return "The card database could not be opened."
	var database = JSON.parse_string(file.get_as_text())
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
		_expected_paths[set_name.path_join(card_name + ".png")] = true
	if _expected_paths.is_empty():
		return "The card database contains no usable cards."
	return ""


func _has_art(path: String) -> bool:
	return ResourceLoader.exists(BUNDLED_ROOT + path, "Texture2D") or FileAccess.file_exists(CACHE_ROOT + path)


func _index_folder(folder_id: String, prefix: String, depth: int) -> String:
	# Recursively map public Drive IDs to the expected relative paths.
	if depth > MAX_FOLDER_DEPTH:
		return "The shared Drive folder is nested too deeply."
	if _visited_folders.has(folder_id):
		return ""
	_visited_folders[folder_id] = true
	var reply := await _fetch_url("https://drive.google.com/embeddedfolderview?id=" + folder_id)
	if not reply.ok:
		return "Could not list the shared Drive folder (HTTP %d)." % reply.code
	var entries := _parse_folder_view(reply.body.get_string_from_utf8())
	for entry in entries:
		if entry.kind == "folder":
			if not _safe_name(entry.name):
				continue
			var child_prefix: String = entry.name if prefix.is_empty() else prefix.path_join(entry.name)
			var error := await _index_folder(entry.id, child_prefix, depth + 1)
			if not error.is_empty():
				return error
		else:
			_register_file(prefix, entry.name, entry.id)
	return ""


func _register_file(prefix: String, filename: String, file_id: String) -> void:
	if not _safe_name(filename) or not ["png", "jpg", "jpeg", "webp"].has(filename.get_extension().to_lower()):
		return
	var png_name := filename.get_basename() + ".png"
	var relative := png_name if prefix.is_empty() else prefix.path_join(png_name)
	for expected in _expected_paths:
		if relative.nocasecmp_to(expected) == 0 or relative.to_lower().ends_with("/" + expected.to_lower()) or (prefix.is_empty() and png_name.nocasecmp_to(expected.get_file()) == 0):
			_drive_files[expected] = file_id


func _parse_folder_view(html: String) -> Array:
	var links := RegEx.new()
	links.compile("(?si)<a\\b[^>]*href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>")
	var tags := RegEx.new()
	tags.compile("(?s)<[^>]+>")
	var entries := []
	for match_result in links.search_all(html):
		var href := match_result.get_string(1).xml_unescape()
		var name := tags.sub(match_result.get_string(2), "", true).xml_unescape().strip_edges()
		var file_id := _id_after(href, "/file/d/")
		if _valid_drive_id(file_id):
			entries.append({"kind": "file", "name": name, "id": file_id})
			continue
		var child_id := _id_after(href, "/folders/")
		if _valid_drive_id(child_id):
			entries.append({"kind": "folder", "name": name, "id": child_id})
	return entries


func _download_image(file_id: String, path: String) -> String:
	# Accept only decodable images before writing to the local cache.
	var urls := [
		"https://drive.google.com/uc?export=download&id=" + file_id,
		"https://drive.usercontent.google.com/download?id=" + file_id + "&export=download&confirm=t",
	]
	for url in urls:
		var reply := await _fetch_url(url)
		if not reply.ok:
			continue
		var image := Image.new()
		var format_error := image.load_png_from_buffer(reply.body)
		if format_error != OK:
			format_error = image.load_jpg_from_buffer(reply.body)
		if format_error != OK:
			format_error = image.load_webp_from_buffer(reply.body)
		if format_error != OK or image.is_empty():
			continue
		var destination := CACHE_ROOT + path
		var directory := ProjectSettings.globalize_path(destination.get_base_dir())
		if DirAccess.make_dir_recursive_absolute(directory) != OK:
			return "Could not create the card art cache."
		var temporary := destination + ".tmp"
		if image.save_png(temporary) != OK:
			return "Could not save downloaded card art."
		if DirAccess.rename_absolute(ProjectSettings.globalize_path(temporary), ProjectSettings.globalize_path(destination)) != OK:
			DirAccess.remove_absolute(ProjectSettings.globalize_path(temporary))
			return "Could not finish saving downloaded card art."
		return ""
	return "Google Drive did not return a readable image."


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


func _id_after(url: String, marker: String) -> String:
	var start := url.find(marker)
	if start < 0:
		return ""
	return url.substr(start + marker.length()).get_slice("/", 0).get_slice("?", 0).get_slice("#", 0)


func _valid_drive_id(value: String) -> bool:
	if value.length() < 20:
		return false
	for character in value:
		if not (character >= "a" and character <= "z") and not (character >= "A" and character <= "Z") and not (character >= "0" and character <= "9") and character != "-" and character != "_":
			return false
	return true


func _safe_name(value: String) -> bool:
	return not value.is_empty() and value != "." and value != ".." and not value.contains("/") and not value.contains("\\")
