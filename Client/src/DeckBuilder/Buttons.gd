extends Button

const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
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
	var path = "user://" + deck_name.validate_filename() + ".deck"
	var res := DeckSideboardFile.write_deck_file(path, deck_name, GS.decklist, Bo3StateStore.get_editor_sideboard())
	if not bool(res.get("ok", false)):
		CS.show_error(str(res.get("error", "Could not save deck.")))

func load_():
	var dialog := find_parent("DeckBuilder").find_child("LoadDeckDialog") as FileDialog
	if not is_instance_valid(dialog):
		return
	var has_saved := false
	if not OS.has_feature("web"):
		for filename in DirAccess.get_files_at("user://"):
			if filename.get_extension().to_lower() == "deck":
				has_saved = true
				break
	if has_saved:
		dialog.access = FileDialog.ACCESS_USERDATA
		dialog.current_dir = "user://"
	else:
		dialog.access = FileDialog.ACCESS_RESOURCES
		dialog.current_dir = "res://decks"
	dialog.clear_filters()
	dialog.add_filter("*.deck", "OMEN decks")
	dialog.show()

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
