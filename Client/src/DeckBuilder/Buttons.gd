extends Button

const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")
const CloudDeckStore = preload("res://src/DeckSelect/CloudDeckStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

func _on_pressed():
	match name:
		"Save":
			save()
		"Load":
			load_()
		"New":
			GS.decklist = []
			Bo3StateStore.clear_editor_sideboard()
			CloudDeckStore.clear_active_cloud_deck_id()
			GS.deck_name = "New Deck"
			GS.decklist_changed = true
		"Back":
			var RunStateStore = preload("res://src/Runs/RunStateStore.gd")
			var was_editing_run := not RunStateStore.get_editing_run_id().is_empty()
			RunStateStore.clear_draft_run_edit()
			GS.draft_pool_decklist.clear()
			GS.draft_pool_cards.clear()
			if was_editing_run:
				RunStateStore.set_preferred_tab("draft")
				get_tree().change_scene_to_file("res://src/Runs/TournamentRuns.tscn")
			else:
				get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func save():
	var deck_name = GS.deck_name.strip_edges().replace("\n", " ").replace("\r", " ")
	if deck_name.is_empty():
		CS.show_error("Enter a deck name before saving.")
		return
	var sb_cards: Array = Bo3StateStore.get_editor_sideboard()
	var path := DeckCatalog.user_deck_path(deck_name)
	var res := DeckSideboardFile.write_deck_file(path, deck_name, GS.decklist, sb_cards)
	if not bool(res.get("ok", false)):
		CS.show_error(str(res.get("error", "Could not save deck.")))
		return
	# Seamless Cloud Deck Sync (with local file fallback already written above).
	var main_lines: Array[String] = _cards_to_deck_lines(GS.decklist)
	var sb_lines: Array[String] = _cards_to_deck_lines(sb_cards)
	var variant_prefs: Array[Dictionary] = _collect_variant_prefs(GS.decklist, sb_cards)
	var cloud_id := CloudDeckStore.get_active_cloud_deck_id()
	if GS.socket != null and GS.socket.has_method("save_deck"):
		GS.socket.save_deck(cloud_id, deck_name, main_lines, sb_lines, variant_prefs)

static func _cards_to_deck_lines(cards: Array) -> Array[String]:
	var counts: Dictionary = {}
	var order: Array[String] = []
	for card in cards:
		if card == null:
			continue
		var key := str(CS.canonical_card_key(card))
		if key.is_empty():
			continue
		if not counts.has(key):
			counts[key] = 0
			order.append(key)
		counts[key] = int(counts[key]) + 1
	var lines: Array[String] = []
	for key in order:
		lines.append("%d;%s" % [int(counts[key]), key])
	return lines

static func _collect_variant_prefs(main_cards: Array, sb_cards: Array) -> Array[Dictionary]:
	var CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
	var seen: Dictionary = {}
	var prefs: Array[Dictionary] = []
	for group in [main_cards, sb_cards]:
		for card in group:
			if card == null:
				continue
			var key := str(CS.canonical_card_key(card))
			if key.is_empty() or seen.has(key):
				continue
			var art_id := str(card.get_art_variant_id()) if card.has_method("get_art_variant_id") else ""
			var foil_style := int(card.get_foil_style()) if card.has_method("get_foil_style") else CardVariantCatalog.FOIL_STANDARD
			var textless := bool(card.get_textless()) if card.has_method("get_textless") else false
			var parallax := bool(card.get_parallax_enabled()) if card.has_method("get_parallax_enabled") else false
			if not art_id.is_empty() or foil_style != CardVariantCatalog.FOIL_STANDARD or textless or parallax:
				seen[key] = true
				prefs.append({
					"card_id": key,
					"art_variant_id": art_id,
					"foil_style": foil_style,
					"textless": textless,
					"parallax_enabled": parallax,
				})
	return prefs

func load_():
	var builder := find_parent("DeckBuilder")
	if is_instance_valid(builder) and builder.has_method("open_load_deck_selector"):
		builder.open_load_deck_selector()

func _resolve_entries_from_collection(entries: Array) -> Dictionary:
	var CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
	var cards: Array = []
	for entry in entries:
		var target_key = CS.canonical_card_key_from_parts(entry.set, entry.card).to_lower()
		var match_card = null
		for card in GS.collection:
			if CS.canonical_card_key(card).to_lower() == target_key:
				match_card = card
				break
		if match_card == null:
			return {"error": "Card not found in your collection: " + entry.set + "." + entry.card}
		var art_id := str(entry.get("art_variant_id", ""))
		var foil_style := CardVariantCatalog.sanitize_foil_style(entry.get("foil_style", CardVariantCatalog.FOIL_STANDARD))
		var textless := bool(entry.get("textless", false))
		var parallax_enabled := bool(entry.get("parallax_enabled", false))
		var resolved_card = match_card
		if not art_id.is_empty() or foil_style != CardVariantCatalog.FOIL_STANDARD or textless or parallax_enabled:
			resolved_card = CardVariantCatalog.clone_card_with_cosmetics(match_card, art_id, foil_style, textless, parallax_enabled)
		for i in entry.count:
			cards.append(resolved_card)
	cards.sort_custom(CS.compare_cost_name_cardP)
	return {"cards": cards}

func _on_file_dialog_file_selected(path):
	var result = DeckSideboardFile.read_deck_file(path)
	if result.has("error"):
		CS.show_error(result.error)
		return
	var main_res := _resolve_entries_from_collection(result.entries)
	if main_res.has("error"):
		CS.show_error(main_res.error)
		return
	var sb_res := _resolve_entries_from_collection(result.get("sideboard_entries", []))
	if sb_res.has("error"):
		CS.show_error(sb_res.error)
		return
	GS.decklist = main_res.cards
	Bo3StateStore.set_editor_sideboard(sb_res.cards)
	GS.deck_name = result.name
	GS.decklist_changed = true
