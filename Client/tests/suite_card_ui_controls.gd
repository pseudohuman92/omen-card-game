extends RefCounted
## Isolated assertions; shared fixtures and reporting remain in regression.gd.

static func run(ctx):
	var hud_frame := load("res://assets/ui/kit/surfaces/panels/ui_panel_standard.tres") as StyleBoxTexture
	ctx.expect(hud_frame != null and hud_frame.texture != null, "Player HUD frame and its texture remain available")
	for name in ["health", "energy", "study"]:
		var hud_icon := load("res://assets/ui/kit/icons/png_64/ui_icon_%s_64.png" % name) as Texture2D
		ctx.expect(hud_icon != null and hud_icon.get_width() > 0, "Player HUD %s icon remains available" % name)
	ctx.expect(CursorTheme.registered_shapes.size() == (0 if DisplayServer.get_name() == "headless" else 6), "Native cursor registration covers all six shapes on graphical displays")
	for shape in CursorTheme.CURSORS:
		var entry: Array = CursorTheme.CURSORS[shape]
		var texture := load(entry[0]) as Texture2D
		var dimensions: Vector2 = texture.get_size() if texture != null else Vector2.ZERO
		var hotspot: Vector2 = entry[1]
		ctx.expect(dimensions.x <= 48 and dimensions.y <= 48 and Rect2(Vector2.ZERO, dimensions).has_point(hotspot), "Cursor texture dimensions and hotspot are valid")
	ctx.expect(CursorTheme.card_shape(true, false, false, true, true, false, false) == Control.CURSOR_CROSS and CursorTheme.card_shape(true, false, false, true, false, false, false) == Control.CURSOR_FORBIDDEN, "Target cursor distinguishes legal and illegal targets")
	ctx.expect(CursorTheme.card_shape(true, false, false, false, false, true, false) == Control.CURSOR_CAN_DROP and CursorTheme.card_shape(true, false, false, false, false, false, true) == Control.CURSOR_POINTING_HAND, "Card cursor distinguishes draggable and activatable cards")
	ctx.expect(CursorTheme.card_shape(true, true, false, false, false, true, true) == Control.CURSOR_ARROW and CursorTheme.card_shape(true, false, true, false, false, true, true) == Control.CURSOR_ARROW, "Display-only and waiting cards retain default cursor")
	O.smart_pass = false
	GS.playerId = "player"
	GS.is_waiting = false
	var state = ctx.populate_state(GS.ServerMessages.GameStateP.new())
	var data = ctx.sample_card(GS.ServerMessages)
	data.set_id("hover-drag")
	data.get_playable().set_canPlay(true)
	var blue = data.get_playable().add_knowledgeCost()
	blue.set_knowledge(GS.Types.Knowledge.BLUE)
	blue.set_count(3)
	var red = data.get_playable().add_knowledgeCost()
	red.set_knowledge(GS.Types.Knowledge.RED)
	red.set_count(1)
	state.get_player().get_hand().append(data)
	var neighbour_data = ctx.sample_card(GS.ServerMessages)
	neighbour_data.set_id("neighbour")
	state.get_player().get_hand().append(neighbour_data)
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.VisualTestBoard if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty() else ctx.TestBoard)
	ctx.root.add_child(board)
	board.initialize_game_state(state)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	# Composition reparents scene nodes, which may lose their scene owner.
	var hand = board.find_child("PlayerHand", true, false)
	if hand == null or hand.get_child_count() != 2:
		ctx.expect(false, "Board contains the two fixture hand cards")
		board.queue_free()
		return
	var view = hand.get_child(0)
	var internal = view.find_child("InternalContainer")
	var neighbour = hand.get_child(1)
	var slot_position = view.global_position
	var neighbour_position = neighbour.global_position
	var rest_position = internal.global_position
	var cost = view.find_child("CostBG")
	ctx.expect(cost.texture.resource_path == "res://assets/card-components/Icons/EssenceCost/2.png", "Numeric cost uses the matching texture")
	ctx.expect(view.find_child("Cost") == null, "Full card has no overlay cost label")
	print("OMEN_PHASE: card_ui_icons")
	var icon_scale = clampf(view.find_child("CardImage").size.x / 200.0, 0.55, 1.5)
	ctx.expect(view.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Unit/") and view.find_child("NameSlot").size.y > 0,
		"Unit nameplate identifies type and occupies the scaled header")
	ctx.expect(absf(view.find_child("NameSlot").custom_minimum_size.y - cost.custom_minimum_size.y) <= 1.0 and cost.custom_minimum_size.y > 0, "Essence and nameplate reserve the same header height")
	var cost_area = view.find_child("CostArea")
	ctx.expect(cost_area.children.size() == 4, "Knowledge counts expand into individual icons")
	var base_k_size: float = cost_area.KNOWLEDGE_ICON_SIZE
	var overlap_ratio: float = cost_area.KNOWLEDGE_OVERLAP_RATIO
	var knowledge_size: float = base_k_size * icon_scale
	var knowledge_step: float = knowledge_size * (1.0 - overlap_ratio)
	for i in range(4):
		var icon = cost_area.children[i]
		ctx.expect(icon.size.distance_to(Vector2.ONE * knowledge_size) <= 2.0
			and icon.position.distance_to(Vector2(-icon_scale, i * knowledge_step)) <= 2.0,
			"Knowledge icons scale with the card and retain enlarged overlapped layout")
	ctx.expect(cost_area.get_node("KnowledgeStack").custom_minimum_size.distance_to(
		Vector2(knowledge_size, knowledge_size + 3.0 * knowledge_step)) <= 2.0,
		"Knowledge stack reserves its scaled overlapped height")
	ctx.expect(cost_area.alignment == BoxContainer.ALIGNMENT_BEGIN, "Knowledge stack is aligned at the top")

	ctx.expect(view.is_visible_in_tree() and neighbour.is_visible_in_tree(), "Both hand cards are visible in the scene tree")
	if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
		ctx.expect(not board.find_child("LoadingPanel", true, false).visible, "Graphical board is not obscured by loading overlay")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "board_hand")
	print("OMEN_PHASE: card_ui_hover")
	internal.mouse_exited.disconnect(internal._on_mouse_exited)
	internal._on_mouse_entered()
	await ctx.get_tree().create_timer(0.4).timeout
	ctx.expect(is_equal_approx(internal._hover_lift.amount, 16.0), "Hovered card settles at a 16-pixel lift")
	var hover_delta = internal.global_position - rest_position
	ctx.expect(is_equal_approx(hover_delta.length(), 16.0) and hover_delta.y < 0, "Hover lifts the rotated visual card upwards")
	ctx.expect(view.global_position == slot_position and neighbour.global_position == neighbour_position, "Hover preserves hand slots and neighbours")
	ctx.expect(internal.is_set_as_top_level(), "Raised card can draw outside scroll clipping")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "card_hover")
	data.get_combat().set_health(8)
	board.update_game_state(state)
	ctx.expect(hand.get_child(0) == view and internal.hover, "Incremental updates preserve the hovered card")
	internal.hover = false
	await ctx.get_tree().create_timer(0.4).timeout
	await ctx.get_tree().process_frame
	ctx.expect(not internal.is_set_as_top_level() and internal.global_position.is_equal_approx(rest_position), "Hover exit restores the normal card layout")
	internal.mouse_exited.connect(internal._on_mouse_exited)

	# Exercise native drag-end notification, without calling _get_drag_data outside GUI input.
	print("OMEN_PHASE: card_ui_drag")
	var preview = internal._build_drag_preview()
	ctx.expect(preview.get_child_count() == 1 and preview.get_child(0).find_child("InternalContainer").display, "Drag preview contains the production display card")
	GS.is_dragging = true
	GS.dragged_card = internal
	internal._hide_drag_source()
	# Place the synthetic drag pointer inside the viewport for meaningful evidence.
	if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
		ctx.get_viewport().warp_mouse(ctx.get_viewport().get_visible_rect().size * Vector2(0.4, 0.65))
	internal.force_drag(internal, preview)
	ctx.expect(ctx.get_viewport().gui_is_dragging(), "Native viewport enters drag state with custom cursor theme installed")
	ctx.expect(view.modulate.a == 0 and view.visible, "Active hand drag hides drawing while retaining its slot")
	ctx.expect(hand.get_child_count() == 2 and neighbour.global_position == neighbour_position, "Dragging leaves the original hand layout intact")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "card_drag")
	ctx.get_viewport().gui_cancel_drag()
	await ctx.get_tree().process_frame
	ctx.expect(not GS.is_dragging and GS.dragged_card == null and view.modulate.a == 1, "Native drag cancellation restores the original card")
	ctx.expect(not ctx.get_viewport().gui_is_dragging() and internal.mouse_default_cursor_shape == Control.CURSOR_CAN_DROP, "Native drag cancellation restores draggable card cursor state")
	GS.is_dragging = true
	GS.dragged_card = internal
	internal._hide_drag_source()
	GS.clear_drag()
	ctx.expect(view.modulate.a == 1 and not GS.is_dragging, "Completed-drop cleanup restores the source card")

	for value in ["0", "X", ""]:
		data.get_playable().set_cost(value)
		board.update_game_state(state)
		if value.is_empty():
			ctx.expect(not cost.visible and cost.texture == null, "Empty cost clears the previous number image")
		else:
			ctx.expect(cost.visible and cost.texture.resource_path == "res://assets/card-components/Icons/EssenceCost/" + value + ".png", "Zero and symbolic costs use their matching images")

	print("OMEN_PHASE: card_ui_collection")
	var collection = GS.CollectionCardScene.instantiate()
	collection.setup(data)
	ctx.add_child(collection)
	collection.size = Vector2(180, 250)
	await ctx.get_tree().process_frame
	ctx.expect(collection.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Unit/") and collection.find_child("NameSlot").size.y > 0,
		"Collection nameplate identifies type in the scaled header")
	var collection_cost = collection.find_child("CostBG")
	ctx.expect(absf(collection.find_child("NameSlot").custom_minimum_size.y - collection_cost.custom_minimum_size.y) <= 1.0 and collection_cost.custom_minimum_size.y > 0, "Collection essence and nameplate reserve the same header height")
	GS.decklist.clear()
	var collection_click = InputEventMouseButton.new()
	collection_click.button_index = MOUSE_BUTTON_LEFT
	collection_click.pressed = true
	collection.find_child("InternalContainer").gui_input.emit(collection_click)
	ctx.expect(GS.decklist.size() == 1, "Clicking an inherited collection card adds it to the deck")
	GS.decklist.clear()
	collection.queue_free()
	GS.show_card_preview(data, false, true)
	var square_preview = GS.bigger_popup
	ctx.expect(square_preview.layer > 100 and square_preview.find_child("AbilityPanel", true, false).visible,
		"Square-card preview shows full card text above game modals")
	GS.close_bigger_popup()
	SS.clear_selection_data()
	GS.popup_discard_pile = true
	GS.popup_cards = [data]
	await ctx.get_tree().process_frame
	var popup = board.find_child("Popup", true, false)
	ctx.expect(popup._dialog.size.x > ctx.get_viewport().get_visible_rect().size.x * 0.8,
		"Discard dialog uses most of the available width")
	var background_click = InputEventMouseButton.new()
	background_click.button_index = MOUSE_BUTTON_LEFT
	background_click.pressed = true
	popup.gui_input.emit(background_click)
	ctx.expect(GS.popup_cards.is_empty(), "Discard dialog closes on backdrop click")
	GS.popup_discard_pile = true
	GS.popup_cards = [data]
	SS.selection_id = "discard-target"
	await ctx.get_tree().process_frame
	popup.gui_input.emit(background_click)
	ctx.expect(GS.popup_cards.is_empty() and SS.selection_id.is_empty(),
		"Backdrop click also cancels discard targeting")
	GS.popup_discard_pile = true
	GS.popup_cards = [data]
	await ctx.get_tree().process_frame
	var escape = InputEventKey.new()
	escape.keycode = KEY_ESCAPE
	escape.pressed = true
	board.find_child("MainContainer", true, false)._input(escape)
	ctx.expect(GS.popup_cards.is_empty(), "Discard dialog closes with Escape")
	print("OMEN_PHASE: card_ui_badges")
	var research_card = ctx.sample_card()
	research_card.set_Zone("Hand")
	research_card.new_studiable().set_studied(true)
	var research_view = GS.CardScene.instantiate()
	research_view.setup(research_card)
	ctx.add_child(research_view)
	await ctx.get_tree().process_frame
	ctx.expect(research_view.find_child("ResearchHandBadge", true, false) == null,
		"Research badge is absent from the client")
	var studied_badge := research_view.find_child("StudiedHandBadge", true, false) as TextureRect
	ctx.expect(studied_badge != null and studied_badge.texture is Texture2D,
		"Studied cards have a loaded texture badge above the hand-card border")
	research_view.queue_free()
	var sq_unit_data = ctx.sample_card()
	sq_unit_data.set_id("sq-unit-kw")
	sq_unit_data.set_Zone("Play")
	sq_unit_data.get_combat().set_deploying(true)
	sq_unit_data.add_abilityKeywords("Harvest")
	var sq_adapt = sq_unit_data.add_numberedKeywords()
	sq_adapt.set_name("Adapt")
	sq_adapt.set_value(2)
	var sq_unit_view = GS.SquareCardScene.instantiate()
	ctx.add_child(sq_unit_view)
	sq_unit_view.setup(sq_unit_data, true)
	await ctx.get_tree().process_frame
	var sq_deploy_icon := sq_unit_view.find_child("DeployingIcon", true, false) as TextureRect
	var sq_harvest_icon := sq_unit_view.find_child("HarvestIcon", true, false) as TextureRect
	var sq_adapt_icon := sq_unit_view.find_child("AdaptIcon", true, false) as TextureRect
	var sq_adapt_val := sq_unit_view.find_child("AdaptValue", true, false) as Label
	ctx.expect(sq_deploy_icon != null and sq_deploy_icon.texture is Texture2D
		and sq_harvest_icon != null and sq_harvest_icon.texture is Texture2D
		and sq_adapt_icon != null and sq_adapt_icon.texture is Texture2D
		and sq_adapt_val != null and sq_adapt_val.text == "2",
		"Square unit cards render loaded Deploying, presence-based, and numbered keyword icon textures")
	sq_unit_view.queue_free()
	var sq_asset_data = GS.Types.CardP.new()
	sq_asset_data.set_id("sq-asset-kw")
	sq_asset_data.set_set("base")
	sq_asset_data.set_name("Citadel Construction Site")
	sq_asset_data.set_Zone("Play")
	sq_asset_data.add_types("Asset")
	sq_asset_data.new_playable().set_cost("2")
	sq_asset_data.add_abilityKeywords("Command")
	sq_asset_data.add_abilityKeywords("Transform")
	var sq_asset_view = GS.SquareCardScene.instantiate()
	ctx.add_child(sq_asset_view)
	sq_asset_view.setup(sq_asset_data, true)
	await ctx.get_tree().process_frame
	var sq_cmd_icon := sq_asset_view.find_child("CommandIcon", true, false) as TextureRect
	var sq_tf_icon := sq_asset_view.find_child("TransformIcon", true, false) as TextureRect
	ctx.expect(sq_cmd_icon != null and sq_cmd_icon.texture is Texture2D
		and sq_tf_icon != null and sq_tf_icon.texture is Texture2D,
		"Square non-Unit Assets render loaded Command and Transform edge keyword icons")
	sq_asset_view.queue_free()
	var preview_kw_card = ctx.sample_card()
	preview_kw_card.set_id("preview-kw")
	for kw in ["FirstStrike", "Command", "Retaliate", "Transform"]:
		preview_kw_card.add_abilityKeywords(kw)
	for pair in [["Insight", 2], ["Forecast", 1], ["Debt", 3], ["Mobilize", 1]]:
		var nk = preview_kw_card.add_numberedKeywords()
		nk.set_name(pair[0])
		nk.set_value(pair[1])
	preview_kw_card.set_flavor_text("Tested under 6500K annex glass until the margin of error broke.")
	GS.show_card_preview(preview_kw_card, false, false)
	await ctx.get_tree().process_frame
	var tooltip_panel: Node = GS.bigger_popup.find_child("KeywordTooltips", true, false)
	var tooltip_textures_ok := tooltip_panel != null
	var tooltip_icon_count := 0
	if tooltip_panel != null:
		for node in tooltip_panel.find_children("*TooltipIcon", "TextureRect", true, false):
			tooltip_icon_count += 1
			if not ((node as TextureRect).texture is Texture2D):
				tooltip_textures_ok = false
	var lore_panel: Node = GS.bigger_popup.find_child("LorePanel", true, false)
	var flavor_label: Label = GS.bigger_popup.find_child("FlavorTextLabel", true, false) as Label
	ctx.expect(tooltip_textures_ok and tooltip_icon_count == 8,
		"CardPreview renders loaded icon textures for all 8 legacy and newer keyword tooltips")
	ctx.expect(lore_panel != null and flavor_label != null and flavor_label.text == "Tested under 6500K annex glass until the margin of error broke.",
		"CardPreview renders dedicated LorePanel and FlavorTextLabel alongside keyword tooltips")
	GS.close_bigger_popup()

	# Flavor-only card (no keywords) still displays side panel with LorePanel cleanly.
	var flavor_only_card = ctx.sample_card()
	flavor_only_card.set_id("preview-flavor-only")
	flavor_only_card.set_flavor_text("Signed in duplicate, stamped in dried crimson wax.")
	GS.show_card_preview(flavor_only_card, false, false)
	await ctx.get_tree().process_frame
	var flavor_only_lore: Label = GS.bigger_popup.find_child("FlavorTextLabel", true, false) as Label
	ctx.expect(GS.bigger_popup.find_child("KeywordTooltips", true, false) != null
		and flavor_only_lore != null
		and flavor_only_lore.text == "Signed in duplicate, stamped in dried crimson wax.",
		"CardPreview renders LorePanel even when a card has no keyword tooltips")
	GS.close_bigger_popup()

	# Card with empty flavor_text and no keywords hides side panel gracefully.
	var empty_preview_card = ctx.sample_card()
	empty_preview_card.set_id("preview-empty")
	empty_preview_card.set_flavor_text("")
	GS.show_card_preview(empty_preview_card, false, false)
	await ctx.get_tree().process_frame
	ctx.expect(GS.bigger_popup.find_child("KeywordTooltips", true, false) == null
		and GS.bigger_popup.find_child("LorePanel", true, false) == null,
		"CardPreview hides side panel and LorePanel gracefully when flavor_text and keywords are empty")
	GS.close_bigger_popup()

	var related_helper = preload("res://src/Cards/RelatedCardPreview.gd")
	var related_model = related_helper.to_card({
		"id": "base.AegisCommander",
		"name": "Aegis Commander",
		"types": ["Unit"],
		"subtypes": ["Human", "Commander"],
		"essenceCost": 4,
		"knowledgeRequirements": {"YELLOW": 2},
		"printedStats": {"attack": 2, "health": 4, "shield": 1},
		"keywords": {"Command": 1, "Retaliate": 1, "Harvest": 1, "Transform": 1, "Mobilize": 2, "Debt": 1},
		"text": "",
		"flavorText": "Continuity is care."
	})
	var related_numbered := []
	for nk in related_model.get_numberedKeywords():
		related_numbered.append(nk.get_name())
	related_numbered.sort()
	ctx.expect(related_numbered == ["Debt", "Mobilize"]
		and related_model.get_abilityKeywords().has("Command")
		and related_model.get_abilityKeywords().has("Retaliate")
		and related_model.get_abilityKeywords().has("Harvest")
		and related_model.get_abilityKeywords().has("Transform"),
		"RelatedCardPreview classifies only numbered keywords as numberedKeywords")
	ctx.expect(related_model.get_flavor_text() == "Continuity is care.",
		"RelatedCardPreview.to_card populates CardP.flavor_text from catalogue flavorText")
	var printed_card = ctx.sample_card()
	printed_card.set_name("Sentry")
	ctx.expect(CS.stat_color(printed_card, "attack", 2).g > CS.stat_color(printed_card, "attack", 2).r
		and CS.stat_color(printed_card, "health", 1) == Color.WHITE
		and CS.stat_color(printed_card, "shield", 0).r > CS.stat_color(printed_card, "shield", 0).g,
		"Stats use green above, white at, and red below printed values")
	var empty_shield_view = GS.CardScene.instantiate()
	empty_shield_view.setup(printed_card)
	var empty_shield_label = empty_shield_view.find_child("Shield", true, false)
	ctx.expect(empty_shield_view.find_child("ShieldContainer", true, false).visible
		and empty_shield_label.text == "0"
		and empty_shield_label.label_settings.font_color.r > empty_shield_label.label_settings.font_color.g,
		"A depleted printed Shield remains visible as a red zero")
	empty_shield_view.queue_free()
	var spell_card = ctx.sample_card()
	spell_card.set_name("Missing Art Test Card")
	spell_card.get_types().clear()
	spell_card.add_types("Spell")
	spell_card.add_subtypes("Ritual")
	var spell_view = GS.CardScene.instantiate()
	spell_view.setup(spell_card)
	var spell_art := spell_view.find_child("Artwork") as TextureRect
	var spell_img := spell_art.texture.get_image() if spell_art != null and spell_art.texture != null else null
	var type_lbl := spell_view.find_child("TypeLineLabel", true, false) as Label
	ctx.expect(spell_img != null and spell_img.get_pixel(0, 0) == Color.BLACK and bool(spell_art.get_meta("missing_art_fallback", false)) and spell_view.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Action/"),
		"Missing art renders clean solid black background and legacy Spell maps to Action nameplate")
	ctx.expect(type_lbl != null and type_lbl.text == "Action",
		"Legacy Ritual+Spell formats to canonical Action type line (never Ritual Spell)")
	spell_card.get_subtypes().clear()
	spell_card.add_subtypes("Cantrip")
	spell_view.setup(spell_card)
	var cantrip_img := spell_art.texture.get_image() if spell_art != null and spell_art.texture != null else null
	ctx.expect(cantrip_img != null and cantrip_img.get_pixel(0, 0) == Color.BLACK and spell_view.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Action/"),
		"Action subtypes without art render solid black background and Action nameplate")
	ctx.expect(type_lbl != null and type_lbl.text == "Fast Action",
		"Legacy Cantrip+Spell formats to canonical Fast Action type line (never Cantrip Spell)")
	spell_card.get_types().clear()
	spell_card.get_subtypes().clear()
	spell_card.add_types("Fast")
	spell_card.add_types("Unit")
	spell_card.add_subtypes("Raider")
	spell_view.setup(spell_card)
	ctx.expect(type_lbl != null and type_lbl.text == "Fast Raider Unit",
		"Fast Unit formats with Fast supertype ahead of subtype and Unit")
	spell_card.get_types().clear()
	spell_card.get_subtypes().clear()
	spell_card.add_types("Action")
	spell_view.setup(spell_card)
	ctx.add_child(spell_view)
	ctx.expect(not spell_view.find_child("Stats", true, false).visible,
		"Non-Unit cards hide their combat icon and stat fields")
	spell_view.queue_free()
	print("OMEN_PHASE: transform_snapshot_rebind")
	var source_snapshot = ctx.sample_card()
	source_snapshot.set_id("transform-identity")
	source_snapshot.set_set("base")
	source_snapshot.set_name("Alpha Predator")
	source_snapshot.set_Zone("Play")
	var transformed_snapshot = ctx.sample_card()
	transformed_snapshot.set_id("transform-identity")
	transformed_snapshot.set_set("base")
	transformed_snapshot.set_name("Apex Predator")
	transformed_snapshot.set_Zone("Play")
	var transform_state = transformed_snapshot.new_transforming()
	transform_state.set_sourceFormId("base.AlphaPredator")
	transform_state.set_destinationFormId("base.ApexPredator")
	transform_state.set_transformed(true)
	var evolved_view = GS.CardScene.instantiate()
	evolved_view.setup(source_snapshot)
	ctx.add_child(evolved_view)
	ctx.expect(evolved_view.card.get_name() == "Alpha Predator", "Pre-Transform snapshot displays source form")
	evolved_view.setup(transformed_snapshot)
	ctx.expect(evolved_view.card.get_id() == "transform-identity"
		and evolved_view.card.get_name() == "Apex Predator"
		and evolved_view.find_child("Name").text == "Apex Predator",
		"Same-identity Transform snapshot refreshes evolved card title")
	ctx.expect(evolved_view.card.get_transforming().get_transformed()
		and evolved_view.card.get_transforming().get_destinationFormId() == "base.ApexPredator",
		"Client snapshot preserves approved evolved destination")
	transformed_snapshot.set_Zone("Hand")
	evolved_view.setup(transformed_snapshot)
	ctx.expect(evolved_view.card.get_Zone() == "Hand"
		and evolved_view.card.get_transforming().get_transformed(),
		"Transformed Hand snapshot retains evolved form state")
	evolved_view.queue_free()
	print("OMEN_PHASE: card_ui_text")
	var text_card = GS.CardScene.instantiate()
	text_card.setup(ctx.sample_card())
	ctx.add_child(text_card)
	text_card.custom_minimum_size = Vector2(350, 490)
	text_card.size = Vector2(350, 490)
	var text_panel = text_card.find_child("AbilityPanel")
	var text_label = text_card.find_child("Ability")
	text_label.set_text_custom("Deal 2 damage.", "Sample")
	for i in range(16):
		await ctx.get_tree().process_frame
	ctx.expect(text_panel.get_theme_stylebox("panel").texture.resource_path.ends_with("card_text_ivory.png"), "Brief card text uses the narrow parchment")
	text_label.set_text_custom("When this enters play, choose a unit. Deal 2 damage to it. If it dies this turn, gain 1 energy and draw a card.", "Sample")
	for i in range(20):
		await ctx.get_tree().process_frame
	ctx.expect(text_panel.get_theme_stylebox("panel").texture.resource_path.ends_with("card_text_antique.png"), "Long card text uses the tall parchment")
	text_card.custom_minimum_size = Vector2(160, 224)
	text_card.size = Vector2(160, 224)
	for i in range(24):
		await ctx.get_tree().process_frame
	ctx.expect(text_label.get_content_height() <= text_label.size.y - 2.0, "Card text refits after the card shrinks")
	ctx.expect(text_label.get_theme_color("default_color").get_luminance() >= 0.75, "Card text is crisp ivory-white on dark obsidian panel")
	text_label.set_text_custom("Deal 2 damage.", "Sample")
	for i in range(16):
		await ctx.get_tree().process_frame
	ctx.expect(text_panel.get_theme_stylebox("panel").texture.resource_path.ends_with("card_text_ivory.png"), "A shortened description restores the narrow parchment")
	text_card.queue_free()
	var discard_popup = board.find_child("Popup", true, false)
	var popup_card_area = discard_popup.find_child("CardArea", true, false) if discard_popup else null
	var popup_top_spacer = popup_card_area.get_node_or_null("Control") if popup_card_area else null
	var popup_scroll = popup_card_area.find_child("ScrollContainer", true, false) if popup_card_area else null
	var popup_bar = popup_card_area.get_node_or_null("HBoxContainer") if popup_card_area else null
	ctx.expect(popup_top_spacer != null and not popup_top_spacer.visible
		and popup_scroll != null and popup_scroll.size_flags_vertical == Control.SIZE_EXPAND_FILL
		and popup_bar != null and popup_bar.size_flags_vertical == Control.SIZE_FILL,
		"Popup collapses spacer/footer expansion so Discard Pile cards are not vertically clipped")
	var loading_panel = board.find_child("LoadingPanel", true, false)
	if loading_panel:
		loading_panel.hide()
	GS.connection_error = "Match disconnected in test"
	board._process(0.016)
	ctx.expect(loading_panel != null and loading_panel.visible
		and board.find_child("LoadingText", true, false).text.contains("Match disconnected in test"),
		"Mid-match connection_error re-shows LoadingPanel with the error message")
	GS.connection_error = ""
	board.queue_free()
	for i in range(6):
		await ctx.get_tree().process_frame
	await load("res://tests/suite_emotes.gd").run(ctx)
	ctx._ui_checks_completed = true
