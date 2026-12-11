extends RefCounted
## Pure deck clipboard export/import formatter and validator for Constructed DeckBuilder.
## Supports canonical `qty;set.CardId` lines, legacy `base.* -> set2.*` aliases,
## and human-readable `qty Card Name` / `qtyx Card Name` lines.

const MAX_COPIES_PER_CARD := 3
const MAX_SIDEBOARD_CARDS := 15

static func _is_sideboard_header(trimmed_line: String) -> bool:
	var lower := trimmed_line.strip_edges().to_lower()
	return lower == "# sideboard" \
		or lower == "#sideboard" \
		or lower == "[sideboard]" \
		or lower == "sideboard" \
		or lower == "sideboard:" \
		or lower == "// sideboard"

static func format_deck_export(deck_name: String, cards: Array, sideboard_cards: Array = []) -> String:
	var clean_name := deck_name.strip_edges().replace("\n", " ").replace("\r", " ")
	var counts: Dictionary = {}
	for card in cards:
		if card == null:
			continue
		var key := CS.canonical_card_key(card)
		counts[key] = int(counts.get(key, 0)) + 1
	var keys := counts.keys()
	keys.sort()
	var lines: Array[String] = []
	if not clean_name.is_empty():
		lines.append("# " + clean_name)
	for key in keys:
		lines.append("%d;%s" % [int(counts[key]), str(key)])
	if not sideboard_cards.is_empty():
		var sb_counts: Dictionary = {}
		for card in sideboard_cards:
			if card == null:
				continue
			var key := CS.canonical_card_key(card)
			sb_counts[key] = int(sb_counts.get(key, 0)) + 1
		var sb_keys := sb_counts.keys()
		sb_keys.sort()
		if not sb_keys.is_empty():
			lines.append("# Sideboard")
			for key in sb_keys:
				lines.append("%d;%s" % [int(sb_counts[key]), str(key)])
	return "\n".join(lines)

static func parse_deck_text(raw_text: String, collection: Array) -> Dictionary:
	var result := {
		"ok": false,
		"name": "",
		"cards": [],
		"entries": [],
		"sideboard_cards": [],
		"sideboard_entries": [],
		"errors": [],
	}
	var normalized := raw_text.replace("\r\n", "\n").replace("\r", "\n")
	var raw_lines := normalized.split("\n")

	# Index collection by canonical key and by sanitized display name for fast lookup.
	var by_key: Dictionary = {}
	var by_name: Dictionary = {}
	for card in collection:
		if card == null:
			continue
		var key := CS.canonical_card_key(card)
		var lower_key := key.to_lower()
		if not by_key.has(lower_key):
			by_key[lower_key] = card
		var norm_name := CS.sanitize_card_name(card.get_name()).to_lower()
		if not norm_name.is_empty() and not by_name.has(norm_name):
			by_name[norm_name] = card

	var counts: Dictionary = {}
	var parsed_cards: Array = []
	var parsed_entries: Array = []
	var parsed_sb_cards: Array = []
	var parsed_sb_entries: Array = []
	var errors: Array[String] = []
	var deck_name := ""
	var seen_any_non_empty := false
	var in_sideboard := false

	for idx in range(raw_lines.size()):
		var line_num := idx + 1
		var line := raw_lines[idx].strip_edges()
		if line.is_empty():
			continue
		if _is_sideboard_header(line):
			in_sideboard = true
			seen_any_non_empty = true
			continue
		if line.begins_with("//"):
			continue
		if line.begins_with("#"):
			var candidate := line.substr(1).strip_edges()
			if deck_name.is_empty() and not candidate.is_empty():
				deck_name = candidate
			seen_any_non_empty = true
			continue
		if line.to_lower().begins_with("name:"):
			var candidate := line.substr(5).strip_edges()
			if not candidate.is_empty():
				deck_name = candidate
			seen_any_non_empty = true
			continue

		var parsed_line := _parse_card_line(line)
		if not parsed_line.valid:
			# Support plain .deck format where the first non-empty line is the deck name.
			if not seen_any_non_empty and deck_name.is_empty() and not line.contains(";") and not _starts_with_digit(line):
				deck_name = line
				seen_any_non_empty = true
				continue
			seen_any_non_empty = true
			errors.append("Line %d: invalid format \"%s\" (expected `qty;set.CardId` or `qty Card Name`)." % [line_num, line])
			continue
		seen_any_non_empty = true

		var qty: int = int(parsed_line.qty)
		var identifier: String = str(parsed_line.identifier)
		if qty < 1:
			errors.append("Line %d: copy count must be at least 1." % line_num)
			continue

		var match_card = null
		var canonical_key := ""
		if parsed_line.is_canonical:
			var dot := identifier.find(".")
			var raw_set := identifier.substr(0, dot).strip_edges()
			var raw_card := identifier.substr(dot + 1).strip_edges()
			canonical_key = CS.canonical_card_key_from_parts(raw_set, raw_card)
			match_card = by_key.get(canonical_key.to_lower(), null)
		else:
			var resolved := CS.resolve_card_key_by_name(identifier)
			if not resolved.is_empty() and by_key.has(resolved.to_lower()):
				canonical_key = resolved
				match_card = by_key[resolved.to_lower()]
			else:
				var bare := CS.sanitize_card_name(identifier).to_lower()
				if by_name.has(bare):
					match_card = by_name[bare]
					canonical_key = CS.canonical_card_key(match_card)

		if match_card == null:
			errors.append("Line %d: unknown or unowned card \"%s\"." % [line_num, identifier])
			continue

		var lower_canonical := canonical_key.to_lower()
		var next_total: int = int(counts.get(lower_canonical, 0)) + qty
		if next_total > MAX_COPIES_PER_CARD:
			errors.append("Line %d: \"%s\" exceeds %d-copy limit (%d across Main + Sideboard)." % [line_num, match_card.get_name(), MAX_COPIES_PER_CARD, next_total])
			continue

		if in_sideboard and parsed_sb_cards.size() + qty > MAX_SIDEBOARD_CARDS:
			errors.append("Line %d: sideboard exceeds %d-card limit (%d)." % [line_num, MAX_SIDEBOARD_CARDS, parsed_sb_cards.size() + qty])
			continue

		counts[lower_canonical] = next_total
		var entry_dict := {"count": qty, "key": canonical_key, "name": match_card.get_name()}
		if in_sideboard:
			parsed_sb_entries.append(entry_dict)
			for _i in range(qty):
				parsed_sb_cards.append(match_card)
		else:
			parsed_entries.append(entry_dict)
			for _i in range(qty):
				parsed_cards.append(match_card)

	if parsed_cards.is_empty() and errors.is_empty():
		errors.append("Deck list is empty. Paste `qty;set.CardId` or `qty Card Name` lines.")

	result["name"] = deck_name
	result["errors"] = errors
	if errors.is_empty():
		parsed_cards.sort_custom(CS.compare_cost_name_cardP)
		parsed_sb_cards.sort_custom(CS.compare_cost_name_cardP)
		result["ok"] = true
		result["cards"] = parsed_cards
		result["entries"] = parsed_entries
		result["sideboard_cards"] = parsed_sb_cards
		result["sideboard_entries"] = parsed_sb_entries
	return result

static func _starts_with_digit(s: String) -> bool:
	if s.is_empty():
		return false
	var code := s.unicode_at(0)
	return code >= 48 and code <= 57

static func _parse_card_line(line: String) -> Dictionary:
	# Canonical format: qty;set.CardId
	var semi := line.find(";")
	if semi > 0:
		var qty_str := line.substr(0, semi).strip_edges()
		var rest := line.substr(semi + 1).strip_edges()
		var dot := rest.find(".")
		if qty_str.is_valid_int() and dot > 0 and dot < rest.length() - 1:
			return {"valid": true, "qty": qty_str.to_int(), "identifier": rest, "is_canonical": true}
		return {"valid": false}

	# Human-readable format: `3 Card Name`, `3x Card Name`, `3 x Card Name`
	var space := line.find(" ")
	if space <= 0:
		return {"valid": false}
	var head := line.substr(0, space).strip_edges()
	var tail := line.substr(space + 1).strip_edges()
	if head.ends_with("x") or head.ends_with("X"):
		head = head.substr(0, head.length() - 1)
	if not head.is_valid_int():
		return {"valid": false}
	if tail.begins_with("x ") or tail.begins_with("X "):
		tail = tail.substr(2).strip_edges()
	if tail.is_empty():
		return {"valid": false}
	var is_canonical := tail.contains(".") and not tail.contains(" ")
	return {"valid": true, "qty": head.to_int(), "identifier": tail, "is_canonical": is_canonical}
