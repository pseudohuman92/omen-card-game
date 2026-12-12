extends Node
## Graphical visual-capture check for OMEN-CARD-VARIANTS-001 (run under xvfb-run -a @ 1920x1080).
## Captures 3 clear evidence screenshots:
##   1. variants_showcase_all_foils_and_alts.png (all 5 flagship alt arts + all 5 FoilStyles + SquareCards)
##   2. variants_deckbuilder_picker_modal.png (live DeckBuilder with CardVariantPickerModal open)
##   3. variants_board_and_reduced_motion.png (live GameBoard hand/play foil cards + CardPreview badge + Reduced Motion)

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const HEADING_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")

class VisualVariantBoard:
	extends "res://src/GameBoard/GameBoard.gd"
	func _ready():
		_apply_reference_board_composition()
	func initialize_game_socket():
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()
	func _exit_tree():
		_state_revision += 1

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
		_setup_zone_tabs()
		_setup_clipboard_controls()
		_setup_variant_picker()
		_setup_draft_run_controls()
		_draft_mode = false
		_configure_mode_ui()
		update_deck_count()

func _ready() -> void:
	call_deferred("_run_captures")

func _build_card(cid: String, cname: String, cost: String, color_enum: int, atk: int, hp: int, shield: int, card_type: String, desc: String, art_id: String, foil: int):
	var c = GS.ServerMessages.CardP.new()
	c.set_id(cid)
	c.set_set("base")
	c.set_name(cname)
	c.set_description(desc)
	c.set_art_variant_id(art_id)
	c.set_foil_style(foil)
	c.new_playable().set_cost(cost)
	var kc = c.get_playable().add_knowledgeCost()
	kc.set_knowledge(color_enum)
	kc.set_count(2)
	c.add_types(card_type)
	c.set_controller("player")
	if card_type == "Unit":
		var combat = c.new_damagable().new_combat()
		combat.set_attack(atk)
		combat.set_health(hp)
		combat.set_shield(shield)
	return c

func _run_captures() -> void:
	var out_dir := OS.get_environment("OMEN_VARIANTS_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-variants-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)
	var temp_cfg := "user://visual_variants_capture_%d.cfg" % Time.get_ticks_usec()
	CardVariantCatalog.set_settings_path_override(temp_cfg)

	O.smart_pass = false
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)
	GS.playerId = "player"
	GS.is_waiting = false
	GS.is_spectating_ai_match = false

	# ── Capture 1: All 5 Flagship Alt Arts x All 5 Foil Styles + SquareCards ──
	var showcase := Control.new()
	showcase.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var bg := ColorRect.new()
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.color = Color("#0D1115")
	showcase.add_child(bg)

	var header := Label.new()
	header.text = "OMEN COLLECTOR VARIANTS & FOIL TREATMENTS — 5 FLAGSHIP ALT ARTS × 5 FOIL STYLES"
	header.position = Vector2(48, 26)
	header.add_theme_font_override("font", HEADING_FONT)
	header.add_theme_font_size_override("font_size", 32)
	header.add_theme_color_override("font_color", Color("#E8DFC8"))
	showcase.add_child(header)

	var flagship_cards := [
		_build_card("s-1", "Oracle of Singularity", "8", GS.Types.Knowledge.BLUE, 5, 7, 0, "Unit", "Forecast 3.\nWhen you play a Blue card, draw a card.", "alt_01", CardVariantCatalog.FOIL_STANDARD),
		_build_card("s-2", "Apex Predator", "6", GS.Types.Knowledge.GREEN, 6, 6, 0, "Unit", "Adapt 2, Trample.\nAt end of turn, heal 2.", "alt_01", CardVariantCatalog.FOIL_BRUSHED_METAL),
		_build_card("s-3", "Exalted Pactkeeper", "5", GS.Types.Knowledge.PURPLE, 4, 5, 0, "Unit", "Lifelink, Harvest.\nGain 1 life when a unit dies.", "alt_01", CardVariantCatalog.FOIL_PRISM_SHEEN),
		_build_card("s-4", "Alchemical Cataclysm", "7", GS.Types.Knowledge.RED, 0, 0, 0, "Action", "Deal 5 damage to all units and players.", "alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD),
		_build_card("s-5", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, 2, "Unit", "Retaliate.\nCommand 2 — Allied units gain +1/+1.", "alt_01", CardVariantCatalog.FOIL_VOID_FOIL),
	]
	var captions := [
		"STANDARD + ALT ART\n(Oracle of Singularity)",
		"BRUSHED METAL + ALT ART\n(Apex Predator)",
		"PRISM SHEEN + ALT ART\n(Exalted Pactkeeper)",
		"ETCHED GOLD + ALT ART\n(Alchemical Cataclysm)",
		"VOID FOIL + ALT ART\n(Directorate Apex Rig)",
	]
	get_tree().root.add_child(showcase)
	for i in range(5):
		var x := 52.0 + i * 368.0
		var lbl := Label.new()
		lbl.text = captions[i]
		lbl.position = Vector2(x, 82)
		lbl.size = Vector2(336, 52)
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.add_theme_font_override("font", HEADING_FONT)
		lbl.add_theme_font_size_override("font_size", 20)
		lbl.add_theme_color_override("font_color", CardVariantCatalog.foil_accent(i))
		showcase.add_child(lbl)

		var cv = GS.CardScene.instantiate()
		showcase.add_child(cv)
		cv.setup(flagship_cards[i], false)
		cv.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		cv.position = Vector2(x + 28, 144)
		cv.custom_minimum_size = Vector2(280, 392)
		cv.size = Vector2(280, 392)
		cv.find_child("InternalContainer", true, false).display = true

		# Battlefield SquareCard preview below each full card!
		var sq = GS.SquareCardScene.instantiate()
		showcase.add_child(sq)
		sq.setup(flagship_cards[i], true)
		sq.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		sq.position = Vector2(x + 68, 578)
		sq.custom_minimum_size = Vector2(200, 200)
		sq.size = Vector2(200, 200)
		sq.find_child("InternalContainer", true, false).display = true

	# Bottom row: Reduced-Motion static catchlight comparison strip for Etched Gold & Void Foil
	var rm_label := Label.new()
	rm_label.text = "REDUCED-MOTION STATIC CATCHLIGHT FALLBACK (ZERO ANIMATION)"
	rm_label.position = Vector2(52, 815)
	rm_label.add_theme_font_override("font", HEADING_FONT)
	rm_label.add_theme_font_size_override("font_size", 22)
	rm_label.add_theme_color_override("font_color", Color("#98C4D8"))
	showcase.add_child(rm_label)

	for idx in range(4):
		var style_id := idx + 1
		var rm_sq = GS.SquareCardScene.instantiate()
		showcase.add_child(rm_sq)
		rm_sq.setup(flagship_cards[style_id], true)
		rm_sq.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		rm_sq.position = Vector2(52.0 + idx * 450.0, 854)
		rm_sq.custom_minimum_size = Vector2(180, 180)
		rm_sq.size = Vector2(180, 180)
		rm_sq.find_child("InternalContainer", true, false).display = true
		var fo = rm_sq.find_child("FoilOverlay", true, false)
		if fo != null:
			fo.apply_foil(style_id, false, 1)
		var fr = rm_sq.find_child("FoilRim", true, false)
		if fr != null:
			fr.apply_foil(style_id, true, 1)
		var tag := Label.new()
		tag.text = CardVariantCatalog.foil_label(style_id).to_upper() + "\nSTATIC SHEEN"
		tag.position = Vector2(246.0 + idx * 450.0, 912)
		tag.add_theme_font_override("font", HEADING_FONT)
		tag.add_theme_font_size_override("font_size", 20)
		tag.add_theme_color_override("font_color", CardVariantCatalog.foil_accent(style_id))
		showcase.add_child(tag)

	for _f in range(18):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("variants_showcase_all_foils_and_alts.png"))
	showcase.queue_free()
	await get_tree().process_frame

	# ── Capture 2: Live DeckBuilder + CardVariantPickerModal ──
	GS.collection = flagship_cards.duplicate()
	GS.decklist = [flagship_cards[3], flagship_cards[4]]
	GS.deck_name = "Collector Showcase"
	var builder = preload("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	builder.set_script(OfflineDeckBuilder)
	get_tree().root.add_child(builder)
	builder.find_child("Collection", true, false).populate()
	for _f in range(6):
		await get_tree().process_frame
	builder.open_variant_picker(flagship_cards[4])
	builder.variant_picker_modal._select_art("alt_01")
	builder.variant_picker_modal._select_foil(CardVariantCatalog.FOIL_ETCHED_GOLD)
	for _f in range(18):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("variants_deckbuilder_picker_modal.png"))
	builder.queue_free()
	await get_tree().process_frame

	# ── Capture 3: Live GameBoard with Alt-Art + Foil Cards in Hand, Play, Discard & CardPreview ──
	var state = GS.ServerMessages.GameStateP.new()
	state.set_id("variants-board-visual")
	state.set_activePlayer("player")
	state.set_turnPlayer("player")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)
	var p = state.new_player()
	p.set_id("player")
	p.set_username("Collector")
	p.set_health(20)
	p.set_energy(6)
	p.set_maxEnergy(6)
	p.set_studiesLeft(1)
	p.set_deckSize(35)
	p.set_time(600000)
	var o = state.new_opponent()
	o.set_id("opponent")
	o.set_username("Rival")
	o.set_health(18)
	o.set_energy(5)
	o.set_maxEnergy(5)
	o.set_deckSize(34)
	o.set_handSize(4)
	o.set_time(580000)
	p.get_play().append(flagship_cards[4]) # Directorate Apex Rig alt_01 + VOID_FOIL
	p.get_play().append(flagship_cards[1]) # Apex Predator alt_01 + BRUSHED_METAL
	p.get_hand().append(flagship_cards[3]) # Alchemical Cataclysm alt_01 + ETCHED_GOLD
	p.get_hand().append(flagship_cards[2]) # Exalted Pactkeeper alt_01 + PRISM_SHEEN
	p.get_discardPile().append(flagship_cards[0]) # Oracle of Singularity alt_01
	o.get_play().append(_build_card("o-1", "Stormtrooper", "2", GS.Types.Knowledge.RED, 3, 2, 0, "Unit", "Blitz", "", CardVariantCatalog.FOIL_STANDARD))

	var board = preload("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(VisualVariantBoard)
	get_tree().root.add_child(board)
	board.initialize_game_state(state)
	await get_tree().create_timer(0.4).timeout
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("variants_board_live_match.png"))
	board.queue_free()
	await get_tree().process_frame

	# ── Capture 4: OMEN-TEXTLESS-VARIANTS-001 Comparison (Standard vs Textless vs 3D Parallax+Foil vs CardPreview) ──
	var tp_showcase := Control.new()
	tp_showcase.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var tp_bg := ColorRect.new()
	tp_bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	tp_bg.color = Color("#0D1115")
	tp_showcase.add_child(tp_bg)

	var tp_hdr := Label.new()
	tp_hdr.text = "OMEN TEXTLESS FULL-ART & 3D PARALLAX DEPTH — STANDARD vs TEXTLESS vs PARALLAX+FOIL vs INSPECTOR"
	tp_hdr.position = Vector2(48, 24)
	tp_hdr.add_theme_font_override("font", HEADING_FONT)
	tp_hdr.add_theme_font_size_override("font_size", 30)
	tp_hdr.add_theme_color_override("font_color", Color("#E8DFC8"))
	tp_showcase.add_child(tp_hdr)

	var c_std = _build_card("tp-1", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, 2, "Unit", "Retaliate.\nCommand 2 — Allied units gain +1/+1.", "", CardVariantCatalog.FOIL_STANDARD)
	var c_textless = _build_card("tp-2", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, 2, "Unit", "Retaliate.\nCommand 2 — Allied units gain +1/+1.", "alt_01", CardVariantCatalog.FOIL_STANDARD)
	CardVariantCatalog.set_card_cosmetics(c_textless, "alt_01", CardVariantCatalog.FOIL_STANDARD, true, false)
	var c_parallax = _build_card("tp-3", "Oracle of Singularity", "8", GS.Types.Knowledge.BLUE, 5, 7, 0, "Unit", "Forecast 3.\nWhen you play a Blue card, draw a card.", "alt_01", CardVariantCatalog.FOIL_PRISM_SHEEN)
	CardVariantCatalog.set_card_cosmetics(c_parallax, "alt_01", CardVariantCatalog.FOIL_PRISM_SHEEN, false, true)
	var c_stacked = _build_card("tp-4", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, 2, "Unit", "Retaliate.\nCommand 2 — Allied units gain +1/+1.", "alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD)
	CardVariantCatalog.set_card_cosmetics(c_stacked, "alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD, true, true)
	var c_inspector = _build_card("tp-5", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, 2, "Unit", "Retaliate.\nCommand 2 — Allied units gain +1/+1.", "alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD)
	CardVariantCatalog.set_card_cosmetics(c_inspector, "alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD, true, true)

	var tp_cards := [c_std, c_textless, c_parallax, c_stacked, c_inspector]
	var tp_labels := [
		"1. STANDARD CARD\n(Full Rules Box)",
		"2. FULL-ART TEXTLESS\n(Art Unobstructed, Stats Crisp)",
		"3. 3D PARALLAX + PRISM\n(Tilted Depth Specular)",
		"4. TEXTLESS + 3D PARALLAX\n+ ETCHED GOLD + ALT ART",
		"5. INSPECTOR PREVIEW\n(ALWAYS Shows Rules Text)",
	]
	get_tree().root.add_child(tp_showcase)
	for i in range(5):
		var x := 48.0 + i * 370.0
		var lbl := Label.new()
		lbl.text = tp_labels[i]
		lbl.position = Vector2(x, 82)
		lbl.size = Vector2(340, 56)
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.add_theme_font_override("font", HEADING_FONT)
		lbl.add_theme_font_size_override("font_size", 19)
		lbl.add_theme_color_override("font_color", Color("#E6C15A") if i >= 1 else Color("#CFD4D1"))
		tp_showcase.add_child(lbl)

		var cv = GS.CardScene.instantiate()
		tp_showcase.add_child(cv)
		if i == 4:
			cv.set_meta("force_show_rules_text", true)
		cv.setup(tp_cards[i], false)
		cv.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		cv.position = Vector2(x + 26, 150)
		cv.custom_minimum_size = Vector2(288, 403)
		cv.size = Vector2(288, 403)
		cv.find_child("InternalContainer", true, false).display = true
		var pctrl = cv.find_child("ParallaxController", true, false)
		if pctrl != null and pctrl.parallax_enabled:
			pctrl.set_static_tilt(Vector2(0.75, -0.45))

	for _f in range(18):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("variants_textless_and_parallax_showcase.png"))
	tp_showcase.queue_free()

	CardVariantCatalog.set_settings_path_override("")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(temp_cfg))
	await get_tree().process_frame
	print("OMEN_VARIANTS_VISUAL_CAPTURE_OK: ", out_dir)
	get_tree().quit(0)
