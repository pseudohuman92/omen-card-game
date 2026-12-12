extends Button

const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

# Main-menu routing. Constructed games open the Dedicated In-Game Deck
# Selection Screen before launching the board; draft and tutorial modes go
# directly to their own scenes.

func _on_deck_selected(deck_summary: Dictionary) -> void:
	if not is_inside_tree():
		return
	var lines: Array = deck_summary.get("lines", [])
	var sb_lines: Array = deck_summary.get("sideboard_lines", [])
	if lines.is_empty():
		CS.show_error("Selected deck is empty.")
		return
	_apply_selected_deck_lines(lines, sb_lines)

func _on_file_dialog_file_selected(path):
	# Compatibility helper for tests or direct path selection.
	if not is_inside_tree():
		return
	var result = DeckSideboardFile.read_deck_file(path)
	if result.has("error"):
		CS.show_error(result.error)
		return
	_apply_selected_deck_lines(result.lines, result.get("sideboard_lines", []))

func _apply_selected_deck_lines(lines: Array, sb_lines: Array) -> void:
	if GS.awaiting_ai_decklist:
		GS.ai_decklist = lines
		Bo3StateStore.set_ai_sideboard(sb_lines)
		GS.awaiting_ai_decklist = false
	else:
		GS.game_decklist = lines
		Bo3StateStore.set_game_sideboard(sb_lines)
		Bo3StateStore.set_registered_decks(lines, sb_lines)
		var needs_ai_deck: bool = GS.queue_type == GS.Types.GameType.AI_BO1_CONSTRUCTED \
			or GS.queue_type == GS.Types.GameType.AI_BO3_CONSTRUCTED \
			or GS.queue_type == GS.Types.GameType.AI_VS_AI
		if needs_ai_deck:
			GS.awaiting_ai_decklist = true
			var menu := find_parent("MainMenu")
			if is_instance_valid(menu) and menu.has_method("open_deck_selector"):
				var ai_title := "CHOOSE SECOND AI DECK" if GS.queue_type == GS.Types.GameType.AI_VS_AI else "CHOOSE AI OPPONENT DECK"
				menu.open_deck_selector({
					"title": ai_title,
					"subtitle": "Select a legal 45+ card deck for the AI opponent",
					"require_legal": true,
					"show_edit_action": true,
				})
			return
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
	var menu := find_parent("MainMenu")
	if not is_instance_valid(menu) or not menu.has_method("open_deck_selector"):
		return
	var is_solo_ai: bool = GS.queue_type == GS.Types.GameType.AI_BO1_CONSTRUCTED or GS.queue_type == GS.Types.GameType.AI_BO3_CONSTRUCTED
	var is_bo3: bool = GS.queue_type == GS.Types.GameType.BO3_CONSTRUCTED or GS.queue_type == GS.Types.GameType.AI_BO3_CONSTRUCTED
	var title := "CHOOSE PLAYER DECK" if is_solo_ai else ("CHOOSE FIRST AI DECK" if GS.queue_type == GS.Types.GameType.AI_VS_AI else "CHOOSE DECK")
	var subtitle := "Constructed Best-of-3 · 45+ Main · Up to 15 Sideboard" if is_bo3 else "Constructed Best-of-1 · 45+ Card Deck"
	menu.open_deck_selector({
		"title": title,
		"subtitle": subtitle,
		"require_legal": true,
		"show_edit_action": true,
	})
