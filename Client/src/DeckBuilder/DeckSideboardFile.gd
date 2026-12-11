extends RefCounted
## Backward-compatible `.deck` file reader/writer with optional `# Sideboard` section
## enforcing approved ruling BO3-1A (max 3 copies per canonical card across Main + Sideboard
## combined; max 15 cards in Sideboard).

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
		var dot := line.find(".", separator + 1)
		var count_text := line.substr(0, separator)
		if separator <= 0 or dot <= separator + 1 or dot >= line.length() - 1 or not count_text.is_valid_int():
			file.close()
			return {"error": "Invalid deck entry on line %d." % line_number}
		var count := count_text.to_int()
		var raw_set_name := line.substr(separator + 1, dot - separator - 1)
		var raw_card_name := line.substr(dot + 1)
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
		var entry := {"count": count, "set": set_name, "card": card_name}
		var canonical_line := "%d;%s" % [count, key]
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

static func write_deck_file(path: String, deck_name: String, main_cards: Array, sideboard_cards: Array = []) -> Dictionary:
	var clean_name := deck_name.strip_edges().replace("\n", " ").replace("\r", " ")
	if clean_name.is_empty():
		return {"ok": false, "error": "Enter a deck name before saving."}
	var file := FileAccess.open(path, FileAccess.WRITE)
	if file == null:
		return {"ok": false, "error": "Could not save deck: " + error_string(FileAccess.get_open_error())}
	file.store_line(clean_name)
	var main_counts: Dictionary = {}
	for card in main_cards:
		if card == null:
			continue
		var key := CS.canonical_card_key(card)
		main_counts[key] = int(main_counts.get(key, 0)) + 1
	for key in main_counts:
		file.store_line("%d;%s" % [int(main_counts[key]), str(key)])
	if not sideboard_cards.is_empty():
		file.store_line("# Sideboard")
		var sb_counts: Dictionary = {}
		for card in sideboard_cards:
			if card == null:
				continue
			var key := CS.canonical_card_key(card)
			sb_counts[key] = int(sb_counts.get(key, 0)) + 1
		for key in sb_counts:
			file.store_line("%d;%s" % [int(sb_counts[key]), str(key)])
	file.flush()
	var err := file.get_error()
	file.close()
	if err != OK:
		return {"ok": false, "error": "Could not finish saving deck: " + error_string(err)}
	return {"ok": true, "path": path}
