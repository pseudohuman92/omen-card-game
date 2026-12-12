extends RefCounted
## Backward-compatible `.deck` file reader/writer with optional `# Sideboard` section
## enforcing approved ruling BO3-1A (max 3 copies per canonical card across Main + Sideboard
## combined; max 15 cards in Sideboard).

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const MAX_COPIES_COMBINED := 3
const MAX_SIDEBOARD_CARDS := 15

static func is_sideboard_header(trimmed_line: String) -> bool:
	var lower := trimmed_line.strip_edges().to_lower()
	return lower == "# sideboard" \
		or lower == "#sideboard" \
		or lower == "[sideboard]" \
		or lower == "sideboard" \
		or lower == "sideboard:" \
		or lower == "// sideboard"

static func read_deck_file(path: String) -> Dictionary:
	var file := FileAccess.open(path, FileAccess.READ)
	if file == null:
		return {"error": "Could not open deck: " + error_string(FileAccess.get_open_error())}
	var deck_name := file.get_line().strip_edges()
	if deck_name.is_empty():
		file.close()
		return {"error": "The deck must have a name on the first line."}
	var entries: Array = []
	var lines: Array[String] = []
	var sideboard_entries: Array = []
	var sideboard_lines: Array[String] = []
	var combined_counts: Dictionary = {}
	var sideboard_total := 0
	var in_sideboard := false
	var line_number := 1
	while not file.eof_reached():
		var line := file.get_line().strip_edges()
		line_number += 1
		if line.is_empty():
			continue
		if is_sideboard_header(line):
			in_sideboard = true
			continue
		var separator := line.find(";")
		var count_text := line.substr(0, separator)
		if separator <= 0 or not count_text.is_valid_int():
			file.close()
			return {"error": "Invalid deck entry on line %d." % line_number}
		var raw_token := line.substr(separator + 1)
		var parsed_token := CardVariantCatalog.parse_deck_card_token(raw_token)
		var card_token: String = str(parsed_token["card_token"])
		var dot := card_token.find(".")
		if dot <= 0 or dot >= card_token.length() - 1:
			file.close()
			return {"error": "Invalid deck entry on line %d." % line_number}
		var count := count_text.to_int()
		var raw_set_name := card_token.substr(0, dot)
		var raw_card_name := card_token.substr(dot + 1)
		var resolved_key := CS.canonical_card_key_from_parts(raw_set_name, raw_card_name)
		var resolved_dot := resolved_key.find(".")
		var set_name := resolved_key.substr(0, resolved_dot) if resolved_dot > 0 else raw_set_name
		var card_name := resolved_key.substr(resolved_dot + 1) if resolved_dot > 0 else raw_card_name
		var key := set_name + "." + card_name
		var lower_key := key.to_lower()
		combined_counts[lower_key] = int(combined_counts.get(lower_key, 0)) + count
		if count < 1 or int(combined_counts[lower_key]) > MAX_COPIES_COMBINED:
			file.close()
			return {"error": "Deck + sideboard entries must contain 1 to %d combined copies per card (line %d)." % [MAX_COPIES_COMBINED, line_number]}
		var valid_art := CardVariantCatalog.sanitize_art_variant_id(key, str(parsed_token["art_variant_id"]))
		var valid_foil := CardVariantCatalog.sanitize_foil_style(parsed_token["foil_style"])
		var valid_textless := bool(parsed_token.get("textless", false))
		var valid_parallax := bool(parsed_token.get("parallax_enabled", false))
		var entry := {
			"count": count,
			"set": set_name,
			"card": card_name,
			"art_variant_id": valid_art,
			"foil_style": valid_foil,
			"textless": valid_textless,
			"parallax_enabled": valid_parallax,
		}
		var canonical_line := CardVariantCatalog.format_deck_entry(count, key, valid_art, valid_foil, valid_textless, valid_parallax)
		if in_sideboard:
			sideboard_total += count
			if sideboard_total > MAX_SIDEBOARD_CARDS:
				file.close()
				return {"error": "Sideboard cannot exceed %d cards (line %d)." % [MAX_SIDEBOARD_CARDS, line_number]}
			sideboard_entries.append(entry)
			sideboard_lines.append(canonical_line)
		else:
			entries.append(entry)
			lines.append(canonical_line)
	file.close()
	return {
		"name": deck_name,
		"entries": entries,
		"lines": lines,
		"sideboard_entries": sideboard_entries,
		"sideboard_lines": sideboard_lines,
	}

static func _accumulate_variant_groups(cards: Array) -> Array:
	var order: Array[String] = []
	var groups: Dictionary = {}
	for card in cards:
		if card == null:
			continue
		var key := CS.canonical_card_key(card)
		var art := CardVariantCatalog.sanitize_art_variant_id(key, CardVariantCatalog.get_card_art_variant_id(card))
		var foil := CardVariantCatalog.get_card_foil_style(card)
		var textless := CardVariantCatalog.get_card_textless(card)
		var parallax := CardVariantCatalog.get_card_parallax_enabled(card)
		var group_id := "%s|%s|%d|%d|%d" % [key, art, foil, 1 if textless else 0, 1 if parallax else 0]
		if not groups.has(group_id):
			order.append(group_id)
			groups[group_id] = {"key": key, "art": art, "foil": foil, "textless": textless, "parallax": parallax, "count": 0}
		groups[group_id]["count"] = int(groups[group_id]["count"]) + 1
	var out: Array = []
	for gid in order:
		out.append(groups[gid])
	return out

static func write_deck_file(path: String, deck_name: String, main_cards: Array, sideboard_cards: Array = []) -> Dictionary:
	var clean_name := deck_name.strip_edges().replace("\n", " ").replace("\r", " ")
	if clean_name.is_empty():
		return {"ok": false, "error": "Enter a deck name before saving."}
	var file := FileAccess.open(path, FileAccess.WRITE)
	if file == null:
		return {"ok": false, "error": "Could not save deck: " + error_string(FileAccess.get_open_error())}
	file.store_line(clean_name)
	for grp in _accumulate_variant_groups(main_cards):
		file.store_line(CardVariantCatalog.format_deck_entry(int(grp["count"]), str(grp["key"]), str(grp["art"]), int(grp["foil"]), bool(grp["textless"]), bool(grp["parallax"])))
	if not sideboard_cards.is_empty():
		file.store_line("# Sideboard")
		for grp in _accumulate_variant_groups(sideboard_cards):
			file.store_line(CardVariantCatalog.format_deck_entry(int(grp["count"]), str(grp["key"]), str(grp["art"]), int(grp["foil"]), bool(grp["textless"]), bool(grp["parallax"])))
	file.flush()
	var err := file.get_error()
	file.close()
	if err != OK:
		return {"ok": false, "error": "Could not finish saving deck: " + error_string(err)}
	return {"ok": true, "path": path}
