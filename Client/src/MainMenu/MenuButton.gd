extends Button

const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

# Main-menu routing. Constructed games read saved deck lists before opening the
# board; draft and tutorial modes go directly to their own scenes.

func _on_file_dialog_file_selected(path):
	# AI modes may request a second deck before the board scene is opened.
	# The menu connects this dialog once; the clicked button already set queue_type.
	if not is_inside_tree():
		return
	var result = DeckSideboardFile.read_deck_file(path)
	if result.has("error"):
		CS.show_error(result.error)
		return
	if GS.awaiting_ai_decklist:
		GS.ai_decklist = result.lines
		Bo3StateStore.set_ai_sideboard(result.get("sideboard_lines", []))
		GS.awaiting_ai_decklist = false
	else:
		GS.game_decklist = result.lines
		Bo3StateStore.set_game_sideboard(result.get("sideboard_lines", []))
		Bo3StateStore.set_registered_decks(result.lines, result.get("sideboard_lines", []))
		var needs_ai_deck: bool = GS.queue_type == GS.Types.GameType.AI_BO1_CONSTRUCTED \
			or GS.queue_type == GS.Types.GameType.AI_BO3_CONSTRUCTED \
			or GS.queue_type == GS.Types.GameType.AI_VS_AI
		if needs_ai_deck:
			GS.awaiting_ai_decklist = true
			var dialog = find_parent("MainMenu").find_child("FileDialog")
			dialog.title = "Choose second AI deck" if GS.queue_type == GS.Types.GameType.AI_VS_AI else "Choose AI deck"
			dialog.show()
			return
	# FileDialog emits this signal during viewport input dispatch. Defer the
	# scene replacement until that dispatch has finished, so the viewport
	# remains inside the tree for its remaining unhandled-input phase.
	get_tree().call_deferred("change_scene_to_file", "res://src/GameBoard/GameBoard.tscn")

func _on_pressed():
	SFX.play(&"ui_confirm")
	print("Click")
	match name:
		"DeckBuilder":
			GS.draft_pool_decklist.clear()
			GS.draft_pool_cards.clear()
			preload("res://src/Runs/RunStateStore.gd").clear_draft_run_edit()
			get_tree().change_scene_to_file("res://src/DeckBuilder/DeckBuilder.tscn")
		"CosmeticsStore":
			get_tree().change_scene_to_file("res://src/Store/Store.tscn")
		"TournamentRuns":
			get_tree().change_scene_to_file("res://src/Runs/TournamentRuns.tscn")
		"PrivateLobby":
			var menu := find_parent("MainMenu")
			if is_instance_valid(menu) and menu.has_method("open_private_lobby_panel"):
				menu.open_private_lobby_panel("create")
		"LearnToPlay":
			GS.queue_type = GS.Types.GameType.TUTORIAL
			get_tree().change_scene_to_file("res://src/Tutorial/Tutorial.tscn")
		"PlayDraft":
			preload("res://src/Runs/RunStateStore.gd").set_draft_for_tournament_run(false)
			GS.queue_type = GS.Types.GameType.P2_DRAFT
			get_tree().change_scene_to_file("res://src/Draft/Draft.tscn")
		"PlayDraftAI":
			preload("res://src/Runs/RunStateStore.gd").set_draft_for_tournament_run(false)
			GS.queue_type = GS.Types.GameType.AI_DRAFT
			get_tree().change_scene_to_file("res://src/Draft/Draft.tscn")
		"PlayMulti":
			preload("res://src/Runs/RunStateStore.gd").set_pending_run_match_id("")
			GS.queue_type = GS.Types.GameType.BO3_CONSTRUCTED if Bo3StateStore.is_bo3_selected() else GS.Types.GameType.BO1_CONSTRUCTED
			GS.awaiting_ai_decklist = false
			_show_deck_dialog()
		"PlayAI":
			preload("res://src/Runs/RunStateStore.gd").set_pending_run_match_id("")
			GS.queue_type = GS.Types.GameType.AI_BO3_CONSTRUCTED if Bo3StateStore.is_bo3_selected() else GS.Types.GameType.AI_BO1_CONSTRUCTED
			GS.awaiting_ai_decklist = false
			_show_deck_dialog()
		"PlayAIVsAI":
			preload("res://src/Runs/RunStateStore.gd").set_pending_run_match_id("")
			GS.queue_type = GS.Types.GameType.AI_VS_AI
			GS.awaiting_ai_decklist = false
			_show_deck_dialog()

func _show_deck_dialog():
	var dialog = find_parent("MainMenu").find_child("FileDialog")
	var is_solo_ai: bool = GS.queue_type == GS.Types.GameType.AI_BO1_CONSTRUCTED or GS.queue_type == GS.Types.GameType.AI_BO3_CONSTRUCTED
	dialog.title = "Choose player deck" if is_solo_ai else "Choose first AI deck" if GS.queue_type == GS.Types.GameType.AI_VS_AI else "Choose deck"
	if OS.has_feature("web"):
		# Browser file dialogs cannot browse the user's native filesystem. The
		# exported sample decks remain available through Godot's resource dialog.
		dialog.access = FileDialog.ACCESS_RESOURCES
		dialog.current_dir = "res://decks"
	else:
		var has_saved_deck := false
		for filename in DirAccess.get_files_at("user://"):
			if filename.get_extension().to_lower() == "deck":
				has_saved_deck = true
				break
		if not has_saved_deck:
			var prompt := ConfirmationDialog.new()
			prompt.title = "No saved decks"
			prompt.dialog_text = "Build and save a deck before starting a match."
			prompt.ok_button_text = "Open Deck Builder"
			prompt.cancel_button_text = "Back"
			find_parent("MainMenu").add_child(prompt)
			prompt.confirmed.connect(func(): get_tree().change_scene_to_file("res://src/DeckBuilder/DeckBuilder.tscn"))
			prompt.canceled.connect(prompt.queue_free)
			prompt.popup_centered()
			return
		dialog.access = FileDialog.ACCESS_USERDATA
		dialog.current_dir = "user://"
	dialog.clear_filters()
	dialog.add_filter("*.deck", "OMEN decks")
	var viewport_size := get_viewport_rect().size
	var safe := preload("res://src/Cards/TouchInput.gd").get_safe_insets(get_viewport())
	var max_w := int(maxf(320.0, viewport_size.x - float(safe["left"]) - float(safe["right"]) - 64.0))
	var max_h := int(maxf(320.0, viewport_size.y - float(safe["top"]) - float(safe["bottom"]) - 64.0))
	dialog.size = Vector2i(mini(dialog.size.x, max_w), mini(dialog.size.y, max_h))
	dialog.show()
