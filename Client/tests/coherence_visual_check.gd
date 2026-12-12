extends Node
## Graphical visual verification for OMEN-COHERENCE-001 via xvfb-run -a.
## Captures real rendered screenshots at both 1920x1080 and 1280x720 to verify:
## 1. Essence Cost Readability across Card, CollectionCard, SquareCard (+ Shrapnel 2), DecklistCard, and CardPreview (0, 1, 3, 10, X)
## 2. MainMenu fit at 1280x720 (zero clipping, all 11 buttons >= 44px, 999999 SHARDS badge)
## 3. DeckBuilder at 1280x720 (Unit/Action/Fast/Asset/Tome TypeFilter + enlarged Essence costs)
## 4. Store at 1280x720 (999,999 OMEN SHARDS default balance)
## 5. TournamentRuns at 1280x720 (Bo1/Bo3 selector + active Bo3 Constructed run with locked sideboard)

const StoreState = preload("res://src/Store/StoreState.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")

class OfflineDeckBuilderVisual:
	extends "res://src/DeckBuilder/DeckBuilder.gd"
	func _ready() -> void:
		_setup_mobile_layout()
		deck_list = find_child("Decklist", true, false) as VBoxContainer
		submit_button = find_child("SubmitDeck", true, false) as Button
		deck_count_label = find_child("DeckCount", true, false) as Label
		error_label = find_child("DraftError", true, false) as Label
		page_status_label = find_child("PageStatus", true, false) as Label
		set_filter_button = find_child("SetFilter", true, false) as OptionButton
		_setup_set_filter()
		_setup_zone_tabs()
		_setup_clipboard_controls()
		_setup_variant_picker()
		_setup_draft_run_controls()
		_draft_mode = false
		_run_edit_mode = false
		_configure_mode_ui()
		if not O.theme_changed.is_connected(_on_theme_changed):
			O.theme_changed.connect(_on_theme_changed)
		_on_theme_changed()

func _ready() -> void:
	call_deferred("_run")

func _make_card(id: String, cname: String, cost: String, types: Array, color_enum: int, shrapnel: int = 0):
	var c = GS.Types.CardP.new()
	c.set_id(id)
	c.set_set("base")
	c.set_name(cname)
	c.set_Zone("Play")
	c.set_controller("player")
	for t in types:
		c.add_types(t)
	var playable = c.new_playable()
	playable.set_cost(cost)
	if color_enum != GS.Types.Knowledge.NONE:
		var k = playable.add_knowledgeCost()
		k.set_knowledge(color_enum)
		k.set_count(1)
	if types.has("Unit"):
		var combat = c.new_damagable().new_combat()
		combat.set_attack(4)
		combat.set_health(5)
	if shrapnel > 0:
		var nk = c.add_numberedKeywords()
		nk.set_name("Shrapnel")
		nk.set_value(shrapnel)
	c.set_description("Deal 2 damage to target unit." if types.has("Action") else "When this unit enters play, draw a card.")
	return c

func _save_png(out_dir: String, filename: String) -> void:
	await get_tree().process_frame
	await get_tree().process_frame
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	img.save_png(out_dir.path_join(filename))

func _run() -> void:
	var out_dir := OS.get_environment("OMEN_VISUAL_OUT_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-coherence-visuals"
	DirAccess.make_dir_recursive_absolute(out_dir)

	var win := get_window()
	# 1. Essence Cost & Shrapnel Showcase at 1920x1080 and 1280x720
	for res in [Vector2i(1920, 1080), Vector2i(1280, 720)]:
		win.size = res
		O.screen_size = Vector2(res)
		await get_tree().process_frame
		var stage := Control.new()
		stage.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		var bg := ColorRect.new()
		bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		bg.color = Color("#111519")
		stage.add_child(bg)

		var hbox := HBoxContainer.new()
		hbox.position = Vector2(36, 40)
		hbox.add_theme_constant_override("separation", 20)
		stage.add_child(hbox)

		var samples := [
			_make_card("v0", "Zero-Cost Probe", "0", ["Unit"], GS.Types.Knowledge.BLUE, 0),
			_make_card("v1", "Stormtrooper", "1", ["Unit"], GS.Types.Knowledge.RED, 0),
			_make_card("v3", "Cinder-Row Breacher", "3", ["Unit"], GS.Types.Knowledge.RED, 2),
			_make_card("v10", "Doomsday Titan", "10", ["Unit"], GS.Types.Knowledge.PURPLE, 0),
			_make_card("vX", "Variable Surge", "X", ["Action", "Fast"], GS.Types.Knowledge.YELLOW, 0),
		]
		var card_h := 260.0 if res.y >= 1000 else 210.0
		var card_w := roundf(card_h * 0.7143)
		for s in samples:
			var cv = GS.CardScene.instantiate()
			cv.custom_minimum_size = Vector2(card_w, card_h)
			hbox.add_child(cv)
			cv.setup(s, false)

		# Bottom row: SquareCard w/ Shrapnel 2 + CollectionCard + DecklistCard rows
		var bottom := HBoxContainer.new()
		bottom.position = Vector2(36, card_h + 90.0)
		bottom.add_theme_constant_override("separation", 28)
		stage.add_child(bottom)

		var sq = GS.SquareCardScene.instantiate()
		var sq_dim := 160.0 if res.y >= 1000 else 130.0
		sq.custom_minimum_size = Vector2(sq_dim, sq_dim)
		bottom.add_child(sq)
		sq.setup(samples[2], true)

		var col = GS.CollectionCardScene.instantiate()
		col.custom_minimum_size = Vector2(card_w, card_h)
		bottom.add_child(col)
		col.setup(samples[3])

		var dl_box := VBoxContainer.new()
		dl_box.custom_minimum_size = Vector2(340, 0)
		dl_box.add_theme_constant_override("separation", 8)
		bottom.add_child(dl_box)
		for s in samples:
			var dl = load("res://src/Cards/DecklistCard.tscn").instantiate()
			dl_box.add_child(dl)
			dl.setup(s, 3)

		get_tree().root.add_child(stage)
		await _save_png(out_dir, "cards_%dx%d.png" % [res.x, res.y])

		# CardPreview w/ Shrapnel tooltip
		GS.show_card_preview(samples[2], false, false)
		await _save_png(out_dir, "preview_shrapnel_%dx%d.png" % [res.x, res.y])
		GS.close_bigger_popup()
		stage.queue_free()
		await get_tree().process_frame

	# 2. MainMenu at 1280x720 with 999,999 Shards
	win.size = Vector2i(1280, 720)
	StoreState.clear_all()
	StoreState.build_offline_preview_catalog()
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	get_tree().root.add_child(menu)
	await get_tree().process_frame
	menu.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	menu.refresh_store_balance_badge()
	menu.get_node("VBoxContainer")._fit_buttons()
	await _save_png(out_dir, "mainmenu_1280x720.png")
	menu.queue_free()
	await get_tree().process_frame

	# 3. DeckBuilder at 1280x720 (Action/Fast filters + enlarged Essence costs)
	var sample_coll: Array = [
		_make_card("db1", "Stormtrooper", "1", ["Unit"], GS.Types.Knowledge.RED, 0),
		_make_card("db2", "Cinder-Row Breacher", "3", ["Unit"], GS.Types.Knowledge.RED, 2),
		_make_card("db3", "Flame Strike", "2", ["Action", "Fast"], GS.Types.Knowledge.RED, 0),
		_make_card("db4", "Doomsday Titan", "10", ["Unit"], GS.Types.Knowledge.PURPLE, 0),
		_make_card("db5", "Variable Surge", "X", ["Action"], GS.Types.Knowledge.BLUE, 0),
		_make_card("db6", "Barracks", "4", ["Asset"], GS.Types.Knowledge.YELLOW, 0),
	]
	GS.collection = sample_coll
	GS.decklist = [sample_coll[0], sample_coll[1], sample_coll[3]]
	var db = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	db.set_script(OfflineDeckBuilderVisual)
	get_tree().root.add_child(db)
	await get_tree().process_frame
	db.find_child("Collection", true, false).populate()
	await _save_png(out_dir, "deckbuilder_1280x720.png")
	db.queue_free()
	await get_tree().process_frame

	# 4. Store at 1280x720 (999,999 OMEN SHARDS)
	var store = load("res://src/Store/Store.tscn").instantiate()
	store.auto_connect = false
	get_tree().root.add_child(store)
	await _save_png(out_dir, "store_1280x720.png")
	store.queue_free()
	await get_tree().process_frame

	# 5. TournamentRuns at 1280x720 (Bo1/Bo3 toggle)
	RunStateStore.clear_all()
	var runs = load("res://src/Runs/TournamentRuns.tscn").instantiate()
	runs.auto_connect = false
	get_tree().root.add_child(runs)
	await _save_png(out_dir, "runs_1280x720.png")
	runs.queue_free()

	SFX.release_playback()
	print("OMEN_COHERENCE_VISUAL_OK dir=", out_dir)
	get_tree().quit(0)
