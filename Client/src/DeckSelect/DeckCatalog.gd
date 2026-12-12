extends RefCounted
## Unified deck repository & analyzer for the Dedicated In-Game Deck Selection Screen
## (OMEN-DECK-UX-001). Combines:
##   1. Local saved decks (`user://decks/*.deck` + legacy `user://*.deck`)
##   2. Bundled export-ready starter & example decks (`res://decks/*.deck`)
##   3. Cloud-deck provider hook (ready for OMEN-HISTORY-001 synced decks)

const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const DeckClipboard = preload("res://src/DeckBuilder/DeckClipboard.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")

const USER_DECKS_DIR := "user://decks"
const BUNDLED_DECKS_DIR := "res://decks"
const CONSTRUCTED_MIN_MAIN := 45
const CONSTRUCTED_MAX_SIDEBOARD := 15
const CONSTRUCTED_MAX_COPIES := 3

const COLOR_ORDER := ["B", "G", "P", "R", "Y"]
const FACTION_NAMES := {
	"B": "Parallax",
	"G": "Strain",
	"P": "Covenant",
	"R": "Ash",
	"Y": "Aegis",
	"C": "Neutral",
}
const FACTION_ACCENTS := {
	"B": Color("#7CC0E4"),
	"G": Color("#84C497"),
	"P": Color("#C49CDC"),
	"R": Color("#E07870"),
	"Y": Color("#E2BE6A"),
	"C": Color("#636E77"),
}

## Explicit manifest ensures bundled starter/example decks are always discoverable
## even on Web/HTML5/Android PCK exports where directory listing can vary.
const BUNDLED_DECK_FILES: Array[String] = [
	"Blue Deck.deck",
	"Green Deck.deck",
	"Purple Deck.deck",
	"Red Deck.deck",
	"Yellow Deck.deck",
	"Parallax Aegis Control.deck",
	"Strain Ash Aggro.deck",
	"Covenant Strain Recursion.deck",
	"Parallax Covenant Tempo.deck",
	"Ash Aegis Midrange.deck",
	"Parallax Strain Adaptation.deck",
	"Covenant Ash Sacrifice.deck",
]

static var _cloud_deck_provider: Callable = Callable()

static func register_cloud_deck_provider(provider: Callable) -> void:
	_cloud_deck_provider = provider

static func clear_cloud_deck_provider() -> void:
	_cloud_deck_provider = Callable()

static func has_cloud_deck_provider() -> bool:
	return _cloud_deck_provider.is_valid()

static func ensure_user_decks_dir() -> void:
	DirAccess.make_dir_recursive_absolute(ProjectSettings.globalize_path(USER_DECKS_DIR))

static func user_deck_path(deck_name: String) -> String:
	ensure_user_decks_dir()
	var safe_file := deck_name.strip_edges().validate_filename()
	if safe_file.is_empty():
		safe_file = "Deck"
	return USER_DECKS_DIR + "/" + safe_file + ".deck"

static func list_all_decks() -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	for d in list_local_decks():
		out.append(d)
	for d in list_cloud_decks():
		out.append(d)
	for d in list_bundled_decks():
		out.append(d)
	return out

static func list_local_decks() -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	var seen_paths: Dictionary = {}
	ensure_user_decks_dir()
	for dir_path in [USER_DECKS_DIR, "user://"]:
		var files := DirAccess.get_files_at(dir_path)
		for filename in files:
			if filename.get_extension().to_lower() != "deck":
				continue
			var full_path: String = (dir_path + "/" + filename) if not dir_path.ends_with("/") else (dir_path + filename)
			if seen_paths.has(full_path):
				continue
			seen_paths[full_path] = true
			var summary := load_deck_summary(full_path, "local")
			if not summary.is_empty():
				out.append(summary)
	out.sort_custom(func(a: Dictionary, b: Dictionary) -> bool:
		return str(a.get("name", "")).to_lower() < str(b.get("name", "")).to_lower()
	)
	return out

static func list_bundled_decks() -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	var seen_files: Dictionary = {}
	var filenames: Array[String] = []
	for f in BUNDLED_DECK_FILES:
		if not seen_files.has(f):
			seen_files[f] = true
			filenames.append(f)
	for f in DirAccess.get_files_at(BUNDLED_DECKS_DIR):
		if f.get_extension().to_lower() == "deck" and not seen_files.has(f):
			seen_files[f] = true
			filenames.append(f)
	for filename in filenames:
		var path := BUNDLED_DECKS_DIR + "/" + filename
		if not FileAccess.file_exists(path):
			continue
		var summary := load_deck_summary(path, "bundled")
		if not summary.is_empty():
			out.append(summary)
	return out

static func list_cloud_decks() -> Array[Dictionary]:
	var raw
	if _cloud_deck_provider.is_valid():
		raw = _cloud_deck_provider.call()
	else:
		var CloudDeckStore = load("res://src/DeckSelect/CloudDeckStore.gd")
		raw = CloudDeckStore.get_cloud_deck_entries() if CloudDeckStore != null else []
	if not (raw is Array):
		return []
	var out: Array[Dictionary] = []
	for item in raw:
		if not (item is Dictionary):
			continue
		var d: Dictionary = item
		var name_str := str(d.get("name", "Cloud Deck")).strip_edges()
		var main_lines: Array[String] = []
		for line in d.get("lines", []):
			main_lines.append(str(line))
		var sb_lines: Array[String] = []
		for line in d.get("sideboard_lines", []):
			sb_lines.append(str(line))
		var summary := build_deck_summary(
			name_str,
			str(d.get("path", "cloud://" + str(d.get("id", name_str)))),
			"cloud",
			main_lines,
			sb_lines,
			str(d.get("id", ""))
		)
		if d.has("variant_preferences"):
			summary["variant_preferences"] = d.get("variant_preferences", [])
		out.append(summary)
	return out

static func load_deck_summary(path: String, source: String = "local") -> Dictionary:
	var parsed := DeckSideboardFile.read_deck_file(path)
	if parsed.has("error"):
		return {
			"id": path,
			"name": path.get_file().get_basename(),
			"path": path,
			"source": source,
			"readonly": source == "bundled",
			"lines": [],
			"sideboard_lines": [],
			"main_count": 0,
			"sideboard_count": 0,
			"colors": ["C"],
			"color_pips": {},
			"sets": [],
			"bo1_legal": false,
			"bo3_legal": false,
			"legality_ok": false,
			"legality_label": "INVALID FILE",
			"error": str(parsed.get("error", "Invalid deck file")),
			"archetype_hint": "Invalid Deck",
		}
	var main_lines: Array[String] = []
	for l in parsed.get("lines", []):
		main_lines.append(str(l))
	var sb_lines: Array[String] = []
	for l in parsed.get("sideboard_lines", []):
		sb_lines.append(str(l))
	return build_deck_summary(str(parsed.get("name", path.get_file().get_basename())), path, source, main_lines, sb_lines)

static func build_deck_summary(deck_name: String, path: String, source: String, main_lines: Array[String], sb_lines: Array[String], explicit_id: String = "") -> Dictionary:
	DeckRowPreviewHelper.ensure_catalogue_loaded()
	var main_count := 0
	var sb_count := 0
	var combined_counts: Dictionary = {}
	var color_pips: Dictionary = {"B": 0, "G": 0, "P": 0, "R": 0, "Y": 0, "C": 0}
	var sets_seen: Dictionary = {}
	var unknown_cards: Array[String] = []
	var copy_violation := false

	for line in main_lines:
		var info := _parse_line_parts(line)
		if info.is_empty():
			continue
		var qty: int = int(info["qty"])
		var key: String = str(info["key"])
		main_count += qty
		var lk := key.to_lower()
		combined_counts[lk] = int(combined_counts.get(lk, 0)) + qty
		if int(combined_counts[lk]) > CONSTRUCTED_MAX_COPIES:
			copy_violation = true
		_accumulate_card_meta(key, qty, color_pips, sets_seen, unknown_cards)

	for line in sb_lines:
		var info := _parse_line_parts(line)
		if info.is_empty():
			continue
		var qty: int = int(info["qty"])
		var key: String = str(info["key"])
		sb_count += qty
		var lk := key.to_lower()
		combined_counts[lk] = int(combined_counts.get(lk, 0)) + qty
		if int(combined_counts[lk]) > CONSTRUCTED_MAX_COPIES:
			copy_violation = true
		_accumulate_card_meta(key, qty, color_pips, sets_seen, unknown_cards)

	var colors: Array[String] = []
	for code in COLOR_ORDER:
		if int(color_pips.get(code, 0)) > 0:
			colors.append(code)
	if colors.is_empty():
		colors.append("C")

	var sets: Array[String] = []
	for s in sets_seen.keys():
		sets.append(str(s))
	sets.sort()

	var bo1_legal := main_count >= CONSTRUCTED_MIN_MAIN and not copy_violation and unknown_cards.is_empty()
	var bo3_legal := bo1_legal and sb_count <= CONSTRUCTED_MAX_SIDEBOARD
	var legality_label := "BO1 / BO3 LEGAL"
	if not unknown_cards.is_empty():
		legality_label = "UNKNOWN CARDS"
	elif copy_violation:
		legality_label = ">3 COPIES"
	elif main_count < CONSTRUCTED_MIN_MAIN:
		legality_label = "NEED %d+ MAIN" % CONSTRUCTED_MIN_MAIN
	elif sb_count > CONSTRUCTED_MAX_SIDEBOARD:
		legality_label = "SB > %d" % CONSTRUCTED_MAX_SIDEBOARD
	elif sb_count == 0:
		legality_label = "BO1 LEGAL"

	var faction_parts: Array[String] = []
	for code in colors:
		faction_parts.append(str(FACTION_NAMES.get(code, code)))
	var archetype_hint := ("Mono-" + faction_parts[0]) if faction_parts.size() == 1 else " · ".join(faction_parts)

	return {
		"id": explicit_id if not explicit_id.is_empty() else path,
		"name": deck_name.strip_edges(),
		"path": path,
		"source": source,
		"readonly": source == "bundled",
		"lines": main_lines,
		"sideboard_lines": sb_lines,
		"main_count": main_count,
		"sideboard_count": sb_count,
		"colors": colors,
		"color_pips": color_pips,
		"sets": sets,
		"bo1_legal": bo1_legal,
		"bo3_legal": bo3_legal,
		"legality_ok": bo3_legal,
		"legality_label": legality_label,
		"error": "",
		"archetype_hint": archetype_hint,
	}

static func _parse_line_parts(line: String) -> Dictionary:
	var sep := line.find(";")
	if sep <= 0:
		return {}
	var qty_str := line.substr(0, sep).strip_edges()
	if not qty_str.is_valid_int():
		return {}
	var raw_token := line.substr(sep + 1).strip_edges()
	var parsed := CardVariantCatalog.parse_deck_card_token(raw_token)
	var clean_key := str(parsed.get("card_token", raw_token)).strip_edges()
	return {"qty": qty_str.to_int(), "key": clean_key}

static func _accumulate_card_meta(card_key: String, qty: int, color_pips: Dictionary, sets_seen: Dictionary, unknown_cards: Array[String]) -> void:
	var dot := card_key.find(".")
	if dot > 0:
		sets_seen[card_key.substr(0, dot).to_lower()] = true
	var entry := DeckRowPreviewHelper.get_catalogue_entry(card_key)
	if entry.is_empty():
		unknown_cards.append(card_key)
		return
	var kr = entry.get("knowledgeRequirements", {})
	var found_color := false
	if kr is Dictionary:
		for k_name in kr.keys():
			var req: int = int(kr[k_name])
			if req > 0:
				var code := _knowledge_name_to_code(str(k_name))
				if not code.is_empty():
					color_pips[code] = int(color_pips.get(code, 0)) + req * qty
					found_color = true
	if not found_color:
		color_pips["C"] = int(color_pips.get("C", 0)) + qty

static func _knowledge_name_to_code(k_name: String) -> String:
	match k_name.to_upper():
		"BLUE", "B":
			return "B"
		"GREEN", "G":
			return "G"
		"PURPLE", "P":
			return "P"
		"RED", "R":
			return "R"
		"YELLOW", "Y":
			return "Y"
		_:
			return ""

static func save_deck_lines(deck_name: String, main_lines: Array, sideboard_lines: Array = [], explicit_path: String = "") -> Dictionary:
	var clean_name := deck_name.strip_edges().replace("\n", " ").replace("\r", " ")
	if clean_name.is_empty():
		return {"ok": false, "error": "Deck name cannot be empty."}
	var target_path := explicit_path if not explicit_path.is_empty() else user_deck_path(clean_name)
	ensure_user_decks_dir()
	var file := FileAccess.open(target_path, FileAccess.WRITE)
	if file == null:
		return {"ok": false, "error": "Could not save deck: " + error_string(FileAccess.get_open_error())}
	file.store_line(clean_name)
	for line in main_lines:
		file.store_line(str(line))
	if not sideboard_lines.is_empty():
		file.store_line("# Sideboard")
		for line in sideboard_lines:
			file.store_line(str(line))
	file.flush()
	var err := file.get_error()
	file.close()
	if err != OK:
		return {"ok": false, "error": "Could not finish saving deck: " + error_string(err)}
	return {"ok": true, "path": target_path, "summary": load_deck_summary(target_path, "local")}

static func duplicate_deck(deck_summary: Dictionary) -> Dictionary:
	if deck_summary.is_empty():
		return {"ok": false, "error": "No deck selected to duplicate."}
	var base_name := str(deck_summary.get("name", "Deck")).strip_edges()
	var candidate := base_name + " Copy"
	var suffix := 2
	while FileAccess.file_exists(user_deck_path(candidate)):
		candidate = "%s Copy %d" % [base_name, suffix]
		suffix += 1
	return save_deck_lines(candidate, deck_summary.get("lines", []), deck_summary.get("sideboard_lines", []))

static func delete_deck(deck_summary: Dictionary) -> Dictionary:
	if deck_summary.is_empty():
		return {"ok": false, "error": "No deck selected."}
	if str(deck_summary.get("source", "")) != "local":
		return {"ok": false, "error": "Starter and cloud decks cannot be deleted locally."}
	var path := str(deck_summary.get("path", ""))
	if path.is_empty():
		return {"ok": false, "error": "Deck path is missing."}
	var abs_path := ProjectSettings.globalize_path(path)
	var err := DirAccess.remove_absolute(abs_path)
	if err != OK:
		return {"ok": false, "error": "Could not delete deck: " + error_string(err)}
	return {"ok": true, "path": path}

static func export_deck_text(deck_summary: Dictionary) -> String:
	var out: Array[String] = []
	var name_str := str(deck_summary.get("name", "")).strip_edges()
	if not name_str.is_empty():
		out.append("# " + name_str)
	for line in deck_summary.get("lines", []):
		out.append(str(line))
	var sb: Array = deck_summary.get("sideboard_lines", [])
	if not sb.is_empty():
		out.append("# Sideboard")
		for line in sb:
			out.append(str(line))
	return "\n".join(out)

## Web/mobile-safe clipboard deck importer that works even before GS.collection
## is fetched (e.g., from MainMenu, TournamentRuns, or PrivateLobbyPanel).
static func import_deck_from_text(raw_text: String, save_locally: bool = true) -> Dictionary:
	DeckRowPreviewHelper.ensure_catalogue_loaded()
	var collection_cards: Array = GS.collection
	if collection_cards.is_empty():
		collection_cards = []
		for entry in GS.preview_catalogue:
			if entry is Dictionary:
				var proto = DeckRowPreviewHelper.resolve_card_proto(str(entry.get("id", "")))
				if proto != null:
					collection_cards.append(proto)
	var parsed := DeckClipboard.parse_deck_text(raw_text, collection_cards)
	if not bool(parsed.get("ok", false)):
		return {"ok": false, "errors": parsed.get("errors", ["Invalid decklist text."])}
	var deck_name := str(parsed.get("name", "")).strip_edges()
	if deck_name.is_empty():
		deck_name = "Imported Deck"
	var main_lines: Array[String] = []
	for e in parsed.get("entries", []):
		main_lines.append(CardVariantCatalog.format_deck_entry(
			int(e.get("count", 1)),
			str(e.get("key", "")),
			str(e.get("art_variant_id", "")),
			int(e.get("foil_style", CardVariantCatalog.FOIL_STANDARD)),
			bool(e.get("textless", false)),
			bool(e.get("parallax_enabled", false))
		))
	var sb_lines: Array[String] = []
	for e in parsed.get("sideboard_entries", []):
		sb_lines.append(CardVariantCatalog.format_deck_entry(
			int(e.get("count", 1)),
			str(e.get("key", "")),
			str(e.get("art_variant_id", "")),
			int(e.get("foil_style", CardVariantCatalog.FOIL_STANDARD)),
			bool(e.get("textless", false)),
			bool(e.get("parallax_enabled", false))
		))
	if save_locally:
		var saved := save_deck_lines(deck_name, main_lines, sb_lines)
		if not bool(saved.get("ok", false)):
			return {"ok": false, "errors": [str(saved.get("error", "Could not save imported deck."))]}
		return {"ok": true, "summary": saved["summary"], "path": saved["path"]}
	var summary := build_deck_summary(deck_name, "", "clipboard", main_lines, sb_lines)
	return {"ok": true, "summary": summary, "path": ""}
