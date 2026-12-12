extends Node
## Graphical visual verification scene for OMEN-DECK-UX-001.
## Run under xvfb-run -a:
##   timeout 45s xvfb-run -a godot --rendering-driver opengl3 --path Client res://tests/deck_ux_visual_check.tscn

const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
const SideboardOverlay = preload("res://src/GameBoard/SideboardOverlay.gd")

const OUT_DIR := "user://deck_ux_visual"

class OfflineDeckBuilder:
	extends "res://src/DeckBuilder/DeckBuilder.gd"
	func _ready():
		_setup_mobile_layout()
		deck_list = find_child("Decklist", true, false) as VBoxContainer
		submit_button = find_child("SubmitDeck", true, false) as Button
		deck_count_label = find_child("DeckCount", true, false) as Label
		error_label = find_child("DraftError", true, false) as Label
		page_status_label = find_child("PageStatus", true, false) as Label
		set_filter_button = find_child("SetFilter", true, false) as OptionButton
		_setup_set_filter()
		_setup_deep_filters()
		_setup_zone_tabs()
		_setup_analytics_panel()
		_setup_deck_select_overlay()
		_setup_clipboard_controls()
		_setup_variant_picker()
		_setup_draft_run_controls()
		_draft_mode = false
		_configure_mode_ui()
		_on_theme_changed()
		update_deck_count()
	func _process(_delta):
		pass
	func _exit_tree():
		pass

func _ready() -> void:
	get_tree().create_timer(35.0, true, false, true).timeout.connect(func():
		printerr("DECK_UX_VISUAL_WATCHDOG")
		get_tree().quit(1)
	)
	call_deferred("_run")

func _save_shot(filename: String) -> void:
	for _i in range(4):
		await get_tree().process_frame
	var img := get_viewport().get_texture().get_image()
	var dir_abs := ProjectSettings.globalize_path(OUT_DIR)
	DirAccess.make_dir_recursive_absolute(dir_abs)
	var out_path := dir_abs + "/" + filename
	var err := img.save_png(out_path)
	print("DECK_UX_SHOT: %s (err=%d, %dx%d)" % [out_path, err, img.get_width(), img.get_height()])

func _run() -> void:
	ArtDownload.has_started = true
	get_window().size = Vector2i(1280, 720)
	await get_tree().process_frame
	var bundled: Array[Dictionary] = DeckCatalog.list_bundled_decks()
	var hybrid_deck: Dictionary = bundled[5] if bundled.size() > 5 else bundled[0]

	# 1. MainMenu + Dedicated In-Game Deck Selection Screen
	var menu: Node = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	add_child(menu)
	await get_tree().process_frame
	menu.open_deck_selector({
		"title": "CHOOSE CONSTRUCTED DECK",
		"subtitle": "Constructed Best-of-3 · 45+ Main · Up to 15 Sideboard",
		"require_legal": true,
		"show_edit_action": true,
	})
	await _save_shot("deck_select_screen.png")
	menu.queue_free()
	await get_tree().process_frame

	# 2. DeckBuilder with Analytics Panel & Deep Search Filter Bar
	var db: Node = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	db.set_script(OfflineDeckBuilder)
	add_child(db)
	await get_tree().process_frame
	DeckRowPreviewHelper.ensure_catalogue_loaded()
	var sample_coll: Array = []
	for entry in GS.preview_catalogue.slice(0, 24):
		if entry is Dictionary:
			var proto = DeckRowPreviewHelper.resolve_card_proto(str(entry.get("id", "")))
			if proto != null:
				sample_coll.append(proto)
	db.got_collection(sample_coll)
	db.load_deck_summary(hybrid_deck)
	await _save_shot("deckbuilder_analytics_search.png")
	db.queue_free()
	await get_tree().process_frame

	# 3. SideboardOverlay with Live Analytics Strip & Cost/Color/Name Sort Bar
	var sb := SideboardOverlay.new()
	add_child(sb)
	await get_tree().process_frame
	sb.apply_sideboard_state({
		"series_id": "visual_check_bo3",
		"next_game_number": 2,
		"player_wins": 1,
		"opponent_wins": 0,
		"current_main_deck": hybrid_deck.get("lines", []),
		"current_sideboard": hybrid_deck.get("sideboard_lines", []),
		"registered_main_deck": hybrid_deck.get("lines", []),
		"registered_sideboard": hybrid_deck.get("sideboard_lines", []),
		"min_main_deck_size": 45,
		"max_main_deck_size": 0,
		"max_sideboard_size": 15,
		"max_copies_per_card": 3,
		"is_draft": false,
		"remaining_seconds": 118,
		"player_ready": false,
		"opponent_ready": true,
		"you_play_first_next": true,
	})
	await _save_shot("sideboard_overlay_analytics.png")
	sb.queue_free()
	await get_tree().process_frame
	print("DECK_UX_VISUAL_OK")
	get_tree().quit(0)
