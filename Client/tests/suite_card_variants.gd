extends RefCounted
## Consolidated headless client regressions for OMEN-CARD-VARIANTS-001:
## 5 flagship alt-art assets, all 4 WebGL-safe foil shaders, uniform rendering across
## Card/SquareCard/CollectionCard/CardPreview/RelatedCardPreview, Reduced-Motion fallback,
## graceful unknown-variant fallback, hidden card back safety, DeckBuilder Variant & Foil
## Selector modal, persistence round-trip, and .deck/Clipboard canonical 3-copy limits.

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const DeckSideboardFile = preload("res://src/DeckBuilder/DeckSideboardFile.gd")
const DeckClipboard = preload("res://src/DeckBuilder/DeckClipboard.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const RelatedCardPreview = preload("res://src/Cards/RelatedCardPreview.gd")

static func _make_proto(set_code: String, card_name: String, cost: String, color_enum: int, atk: int, hp: int, card_type: String = "Unit", art_variant_id: String = "", foil_style: int = 0):
	var c = GS.Types.CardP.new()
	c.set_id("var-" + card_name.to_snake_case())
	c.set_set(set_code)
	c.set_name(card_name)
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
		combat.set_shield(1)
	if not art_variant_id.is_empty():
		c.set_art_variant_id(art_variant_id)
	if foil_style != 0:
		c.set_foil_style(foil_style)
	return c

static func run(ctx) -> void:
	var temp_cfg := "user://test_card_variants_%d.cfg" % Time.get_ticks_usec()
	CardVariantCatalog.set_settings_path_override(temp_cfg)
	var prev_speed: int = O.animation_speed
	var prev_collection = GS.collection.duplicate()
	var prev_decklist = GS.decklist.duplicate()
	var prev_deck_name = GS.deck_name
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	# 1. Verify all 5 flagship alt-art PNGs load at 750x1050 and differ from standard art.
	var flagship_pairs := [
		["base.OracleofSingularity", "base", "Oracle of Singularity"],
		["base.ApexPredator", "base", "Apex Predator"],
		["base.ExaltedPactkeeper", "base", "Exalted Pactkeeper"],
		["base.AlchemicalCataclysm", "base", "Alchemical Cataclysm"],
		["base.DirectorateApexRig", "base", "Directorate Apex Rig"],
	]
	for pair in flagship_pairs:
		var cid: String = pair[0]
		var set_code: String = pair[1]
		var cname: String = pair[2]
		var variants := CardVariantCatalog.get_art_variants_for_card(cid)
		ctx.expect(variants.size() == 1 and str(variants[0]["art_variant_id"]) == "alt_01",
			"CardVariantCatalog registers flagship alt_01 for " + cid)
		var alt_tex: Texture2D = CS.get_card_image(set_code, cname, "alt_01")
		var std_tex: Texture2D = CS.get_card_image(set_code, cname, "")
		ctx.expect(alt_tex != null and alt_tex.get_width() == 750 and alt_tex.get_height() == 1050,
			"Flagship alt_01 texture loads at 750x1050 for " + cname)
		ctx.expect(std_tex != null and alt_tex != std_tex,
			"Flagship alt_01 texture is distinct from standard art for " + cname)

	# 2. Verify all 4 WebGL-safe foil shaders load cleanly and build ShaderMaterials.
	for style_id in [
		CardVariantCatalog.FOIL_BRUSHED_METAL,
		CardVariantCatalog.FOIL_PRISM_SHEEN,
		CardVariantCatalog.FOIL_ETCHED_GOLD,
		CardVariantCatalog.FOIL_VOID_FOIL,
	]:
		var shader := CardVariantCatalog.load_foil_shader(style_id)
		var mat := CardVariantCatalog.create_foil_material(style_id, false, 0)
		ctx.expect(shader != null and mat is ShaderMaterial and mat.shader == shader,
			"Foil shader loads cleanly for style " + CardVariantCatalog.foil_code(style_id))
		ctx.expect(is_equal_approx(float(mat.get_shader_parameter("reduced_motion")), 0.0),
			"Normal motion sets reduced_motion=0.0 for " + CardVariantCatalog.foil_code(style_id))

	# 3. Protobuf cross-script round-trip of art_variant_id and foil_style on CardP.
	var proto_rig = _make_proto("base", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, "Unit")
	proto_rig.set_art_variant_id("alt_01")
	proto_rig.set_foil_style(GS.Types.FoilStyle.ETCHED_GOLD)
	var decoded_rig = GS.ServerGameMessages.CardP.new()
	ctx.expect(decoded_rig.from_bytes(proto_rig.to_bytes()) == GS.ServerGameMessages.PB_ERR.NO_ERRORS
		and decoded_rig.get_art_variant_id() == "alt_01"
		and decoded_rig.get_foil_style() == GS.Types.FoilStyle.ETCHED_GOLD,
		"CardP art_variant_id and foil_style survive cross-script protobuf serialization")

	# 4. Uniform rendering across Card, SquareCard, CollectionCard, and CardPreview + graceful fallback + hidden card back safety.
	var card_view = GS.CardScene.instantiate()
	ctx.root.add_child(card_view)
	card_view.setup(proto_rig, false)
	await ctx.get_tree().process_frame
	var card_art := card_view.find_child("Artwork", true, false) as TextureRect
	var card_foil := card_view.find_child("FoilOverlay", true, false) as ColorRect
	var card_rim := card_view.find_child("FoilRim", true, false) as ColorRect
	ctx.expect(card_art != null and str(card_art.get_meta("resolved_art_variant_id", "")) == "alt_01",
		"Full Card renders requested alt_01 artwork")
	ctx.expect(card_foil != null and card_foil.visible and card_foil.material is ShaderMaterial
		and card_rim != null and card_rim.visible and card_rim.material is ShaderMaterial,
		"Full Card applies WebGL-safe FoilOverlay and FoilRim shaders")

	# Reduced-Motion live toggle updates active shaders immediately without recreating card.
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	await ctx.get_tree().process_frame
	ctx.expect(card_foil.reduced_motion_active
		and is_equal_approx(float((card_foil.material as ShaderMaterial).get_shader_parameter("reduced_motion")), 1.0)
		and is_equal_approx(float((card_rim.material as ShaderMaterial).get_shader_parameter("reduced_motion")), 1.0),
		"Reduced-Motion mode switches live FoilOverlay and FoilRim shaders to static catchlight (reduced_motion=1.0)")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)
	await ctx.get_tree().process_frame
	ctx.expect(not card_foil.reduced_motion_active
		and is_equal_approx(float((card_foil.material as ShaderMaterial).get_shader_parameter("reduced_motion")), 0.0),
		"Normal motion restores animated foil sheen (reduced_motion=0.0)")

	# Face-down hidden card (setup(null)) must clear and hide foil overlays completely.
	card_view.setup(null, false)
	await ctx.get_tree().process_frame
	ctx.expect(not card_foil.visible and not card_rim.visible,
		"Hidden face-down card clears and hides foil overlays (no hidden-info leak)")

	# Unknown / unsafe variant ID gracefully falls back to standard artwork without error.
	var bad_variant_card = _make_proto("base", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, "Unit")
	bad_variant_card.set_art_variant_id("../../evil_variant")
	bad_variant_card.set_foil_style(99)
	card_view.setup(bad_variant_card, false)
	await ctx.get_tree().process_frame
	ctx.expect(str(card_art.get_meta("resolved_art_variant_id", "")) == ""
		and card_art.texture == CS.get_card_image("base", "Directorate Apex Rig", "")
		and not card_foil.visible,
		"Unknown/unsafe variant ID and invalid foil enum fall back gracefully to standard art and no foil")
	card_view.queue_free()

	# SquareCard (battlefield) renders alt art + Void Foil cleanly.
	var sq_card = _make_proto("base", "Apex Predator", "5", GS.Types.Knowledge.GREEN, 6, 6, "Unit")
	sq_card.set_art_variant_id("alt_01")
	sq_card.set_foil_style(GS.Types.FoilStyle.VOID_FOIL)
	var sq_view = GS.SquareCardScene.instantiate()
	ctx.root.add_child(sq_view)
	sq_view.setup(sq_card, true)
	await ctx.get_tree().process_frame
	var sq_art := sq_view.find_child("Artwork", true, false) as TextureRect
	var sq_foil := sq_view.find_child("FoilOverlay", true, false) as ColorRect
	ctx.expect(sq_art != null and str(sq_art.get_meta("resolved_art_variant_id", "")) == "alt_01"
		and sq_foil != null and sq_foil.visible and sq_foil.foil_style == CardVariantCatalog.FOIL_VOID_FOIL,
		"SquareCard renders flagship alt_01 artwork and Void Foil shader")
	sq_view.queue_free()

	# CollectionCard renders alt art + Brushed Metal cleanly.
	var col_card = _make_proto("base", "Alchemical Cataclysm", "7", GS.Types.Knowledge.RED, 0, 0, "Action")
	col_card.set_art_variant_id("alt_01")
	col_card.set_foil_style(GS.Types.FoilStyle.BRUSHED_METAL)
	var col_view = GS.CollectionCardScene.instantiate()
	ctx.root.add_child(col_view)
	col_view.setup(col_card)
	await ctx.get_tree().process_frame
	var col_art := col_view.find_child("Artwork", true, false) as TextureRect
	var col_foil := col_view.find_child("FoilOverlay", true, false) as ColorRect
	ctx.expect(col_art != null and str(col_art.get_meta("resolved_art_variant_id", "")) == "alt_01"
		and col_foil != null and col_foil.visible and col_foil.foil_style == CardVariantCatalog.FOIL_BRUSHED_METAL,
		"CollectionCard renders flagship alt_01 artwork and Brushed Metal shader")
	col_view.queue_free()

	# CardPreview renders CosmeticVariantBadge and carries saved alt art onto RelatedCardPreview Transform destination.
	CardVariantCatalog.set_preference("base.ApexPredator", "alt_01", CardVariantCatalog.FOIL_PRISM_SHEEN, true)
	var alpha_src = _make_proto("base", "Alpha Predator", "4", GS.Types.Knowledge.GREEN, 4, 4, "Unit")
	alpha_src.set_foil_style(GS.Types.FoilStyle.ETCHED_GOLD)
	GS.show_card_preview(alpha_src, false, false)
	await ctx.get_tree().process_frame
	var preview_badge := GS.bigger_popup.find_child("CosmeticVariantLabel", true, false) as Label
	ctx.expect(preview_badge != null and preview_badge.text.contains("ETCHED GOLD"),
		"CardPreview displays CosmeticVariantBadge for foiled cards")
	var rel := RelatedCardPreview.related(alpha_src, GS.preview_catalogue)
	ctx.expect(rel.size() >= 1 and rel[0].card.get_name() == "Apex Predator"
		and CardVariantCatalog.get_card_art_variant_id(rel[0].card) == "alt_01"
		and CardVariantCatalog.get_card_foil_style(rel[0].card) == CardVariantCatalog.FOIL_PRISM_SHEEN,
		"RelatedCardPreview applies saved alt_01 and Prism Sheen onto Transform destination Apex Predator")
	GS.close_bigger_popup()

	# 5. DeckBuilder Variant & Foil Selector modal + Collection/Deck persistence & Transform form switching.
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	var db_rig = _make_proto("base", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, "Unit")
	var db_cat = _make_proto("base", "Alchemical Cataclysm", "7", GS.Types.Knowledge.RED, 0, 0, "Action")
	var db_alpha = _make_proto("base", "Alpha Predator", "4", GS.Types.Knowledge.GREEN, 4, 4, "Unit")
	GS.collection = [db_rig, db_cat, db_alpha]
	GS.decklist = [db_rig]
	GS.deck_name = "Variant Builder Deck"
	var builder = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	builder.set_script(ctx.TestDraft)
	ctx.root.add_child(builder)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(builder.style_picker_button) and builder.style_picker_button.visible
		and builder.style_picker_button.custom_minimum_size.y >= 44.0,
		"Constructed DeckBuilder exposes Style & Foil button meeting 44px touch target")

	# Open picker on Directorate Apex Rig, select alt_01 + ETCHED_GOLD, apply, and verify Collection + Deck + disk persistence.
	builder.open_variant_picker(db_rig)
	await ctx.get_tree().process_frame
	var picker = builder.variant_picker_modal
	ctx.expect(picker.is_open() and picker._art_buttons.has("alt_01") and picker._foil_buttons.size() == 5,
		"CardVariantPickerModal displays Standard/alt_01 artwork options and all 5 foil styles")
	picker._select_art("alt_01")
	picker._select_foil(CardVariantCatalog.FOIL_ETCHED_GOLD)
	picker._on_apply_pressed()
	await ctx.get_tree().process_frame
	ctx.expect(not picker.is_open(), "Applying style closes CardVariantPickerModal")
	ctx.expect(CardVariantCatalog.get_card_art_variant_id(db_rig) == "alt_01"
		and CardVariantCatalog.get_card_foil_style(db_rig) == CardVariantCatalog.FOIL_ETCHED_GOLD,
		"Applying style updates live collection and deck card cosmetics immediately")

	# Reload from disk to verify persistence round-trip.
	CardVariantCatalog._loaded = false
	var reloaded_pref := CardVariantCatalog.get_preference("base.DirectorateApexRig")
	ctx.expect(str(reloaded_pref["art_variant_id"]) == "alt_01"
		and int(reloaded_pref["foil_style"]) == CardVariantCatalog.FOIL_ETCHED_GOLD,
		"Card variant preference persists across reload via user://card_variants.cfg")

	# Open picker on Alpha Predator and verify Transform form tabs switch to Apex Predator alt_01.
	builder.open_variant_picker(db_alpha)
	await ctx.get_tree().process_frame
	ctx.expect(picker.form_tabs_row.visible, "Transform source card exposes Base/Transformed form tabs in variant picker")
	picker._switch_form(true)
	await ctx.get_tree().process_frame
	ctx.expect(picker._active_card_id == "base.ApexPredator" and picker._art_buttons.has("alt_01"),
		"Switching to Transformed form tab targets Apex Predator with flagship alt_01 option")
	picker.close_modal()
	builder.queue_free()
	await ctx.get_tree().process_frame

	# 6. .deck file & DeckClipboard round-trip with mixed variants and strict 3-copy canonical enforcement.
	var var_deck_path := "user://variants_roundtrip_%d.deck" % Time.get_ticks_usec()
	var cat_std = _make_proto("base", "Alchemical Cataclysm", "7", GS.Types.Knowledge.RED, 0, 0, "Action")
	var cat_alt = CardVariantCatalog.clone_card_with_cosmetics(cat_std, "alt_01", CardVariantCatalog.FOIL_VOID_FOIL)
	var cat_foil = CardVariantCatalog.clone_card_with_cosmetics(cat_std, "", CardVariantCatalog.FOIL_PRISM_SHEEN)
	var write_res := DeckSideboardFile.write_deck_file(var_deck_path, "Collector Ash", [cat_std, cat_alt], [cat_foil])
	ctx.expect(write_res.ok, "DeckSideboardFile writes mixed standard/alt/foil Main + Sideboard deck")
	var read_res := DeckSideboardFile.read_deck_file(var_deck_path)
	ctx.expect(not read_res.has("error")
		and read_res.lines.has("1;base.AlchemicalCataclysm")
		and read_res.lines.has("1;base.AlchemicalCataclysm|art=alt_01,foil=VOID_FOIL")
		and read_res.sideboard_lines == ["1;base.AlchemicalCataclysm|foil=PRISM_SHEEN"],
		"DeckSideboardFile round-trips mixed cosmetic specs and keeps legacy plain format for standard cards")

	# Exceeding 3 combined copies across mixed variants must be rejected!
	var bad_var_path := "user://variants_overcap_%d.deck" % Time.get_ticks_usec()
	ctx.write_deck(bad_var_path, "TooManyVariants\n2;base.AlchemicalCataclysm|art=alt_01\n# Sideboard\n2;base.AlchemicalCataclysm|foil=ETCHED_GOLD\n")
	ctx.expect(DeckSideboardFile.read_deck_file(bad_var_path).has("error"),
		"DeckSideboardFile rejects >3 combined copies across mixed alt-art and foil entries (BO3-1A)")

	# DeckClipboard export/import round-trip & 3-copy cap across mixed variants.
	var clip_text := DeckClipboard.format_deck_export("Collector Clip", [cat_std, cat_alt], [cat_foil])
	var clip_parsed := DeckClipboard.parse_deck_text(clip_text, [cat_std])
	ctx.expect(clip_parsed.ok and clip_parsed.cards.size() == 2 and clip_parsed.sideboard_cards.size() == 1
		and CardVariantCatalog.get_card_art_variant_id(clip_parsed.cards[0]) != CardVariantCatalog.get_card_art_variant_id(clip_parsed.cards[1]),
		"DeckClipboard round-trips mixed standard and alt-art/foil copies accurately")
	var clip_over := DeckClipboard.parse_deck_text("2;base.AlchemicalCataclysm|art=alt_01\n2;base.AlchemicalCataclysm|foil=VOID_FOIL\n", [cat_std])
	ctx.expect(not clip_over.ok, "DeckClipboard rejects >3 total copies across different cosmetic variants")

	# 7. GameStateDeltaApplier preserves art_variant_id and foil_style through delta upsert/move.
	var base_state = ctx.populate_state(GS.ServerGameMessages.GameStateP.new())
	base_state.set_revision(1)
	var delta = GS.ServerGameMessages.GameStateDeltaP.new()
	delta.set_gameId("game")
	delta.set_baseRevision(1)
	delta.set_newRevision(2)
	var op = delta.add_ops()
	var up = op.new_cardUpsert()
	up.set_side(GS.Types.DeltaSide.DELTA_SIDE_SELF)
	up.set_zone(GS.Types.DeltaZone.DELTA_ZONE_HAND)
	up.set_index(-1)
	up.new_card().from_bytes(proto_rig.to_bytes())
	var next_state = GameStateDeltaApplier.apply(base_state, delta)
	ctx.expect(next_state != null and next_state.get_player().get_hand().size() == 1
		and next_state.get_player().get_hand()[0].get_art_variant_id() == "alt_01"
		and next_state.get_player().get_hand()[0].get_foil_style() == GS.Types.FoilStyle.ETCHED_GOLD,
		"GameStateDeltaApplier preserves art_variant_id and foil_style across state deltas")

	# 8. OMEN-TEXTLESS-VARIANTS-001: Textless Full-Art, 3D Parallax Depth, CardPreview clarity & Options override.
	var prev_always_text: bool = O.always_show_rules_text_on_textless
	O.set_always_show_rules_text_on_textless(false, false)
	var proto_tp = _make_proto("base", "Directorate Apex Rig", "6", GS.Types.Knowledge.YELLOW, 5, 7, "Unit", "alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD)
	CardVariantCatalog.set_card_cosmetics(proto_tp, "alt_01", CardVariantCatalog.FOIL_ETCHED_GOLD, true, true)
	ctx.expect(CardVariantCatalog.get_card_textless(proto_tp) and CardVariantCatalog.get_card_parallax_enabled(proto_tp)
		and "TEXTLESS" in CardVariantCatalog.describe_cosmetic_badge(proto_tp)
		and "3D PARALLAX" in CardVariantCatalog.describe_cosmetic_badge(proto_tp),
		"CardVariantCatalog sets/reads textless and parallax_enabled and formats combined badge")

	var tp_card = GS.CardScene.instantiate()
	ctx.add_child(tp_card)
	tp_card.setup(proto_tp, false)
	await ctx.get_tree().process_frame
	var tp_ability_panel = tp_card.find_child("AbilityPanel", true, false)
	var tp_type_line = tp_card.find_child("TypeLine", true, false)
	var tp_name = tp_card.find_child("Name", true, false)
	var tp_stats = tp_card.find_child("Stats", true, false)
	var tp_art = tp_card.find_child("Artwork", true, false)
	var tp_pctrl = tp_card.find_child("ParallaxController", true, false)
	var tp_foil = tp_card.find_child("FoilOverlay", true, false)
	ctx.expect(tp_ability_panel != null and not tp_ability_panel.visible
		and tp_type_line != null and not tp_type_line.visible
		and tp_name != null and tp_name.visible
		and tp_stats != null and tp_stats.visible,
		"Textless Card hides AbilityPanel and TypeLine while keeping Name, Cost, and Stats visible")
	ctx.expect(tp_pctrl != null and tp_pctrl.parallax_enabled
		and tp_art != null and tp_art.material is ShaderMaterial
		and tp_foil != null and tp_foil.visible,
		"3D Parallax shader attaches via ParallaxController onto Artwork and stacks with FoilOverlay")

	# Reduced Motion clamps Parallax tilt to zero and sets reduced_motion=1.0.
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	await ctx.get_tree().process_frame
	ctx.expect(tp_pctrl.reduced_motion_active
		and is_equal_approx(float((tp_art.material as ShaderMaterial).get_shader_parameter("reduced_motion")), 1.0)
		and tp_pctrl.current_tilt == Vector2.ZERO,
		"Reduced Motion puts ParallaxController into static depth fallback with zero tilt")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	# Options override ("Always Show Rules Text on Textless Cards") restores rules text live!
	O.set_always_show_rules_text_on_textless(true, false)
	await ctx.get_tree().process_frame
	ctx.expect(tp_ability_panel.visible and tp_type_line.visible,
		"Options Always Show Rules Text override live-restores AbilityPanel and TypeLine on Textless cards")
	O.set_always_show_rules_text_on_textless(false, false)
	await ctx.get_tree().process_frame
	ctx.expect(not tp_ability_panel.visible and not tp_type_line.visible,
		"Disabling Always Show Rules Text override restores Textless presentation live")

	# CardPreview ALWAYS shows full rules text on Textless cards even when Options override is off!
	var preview_layer = preload("res://src/Cards/CardPreview.gd").new()
	ctx.add_child(preview_layer)
	preview_layer.setup(proto_tp, false, false)
	await ctx.get_tree().process_frame
	var prev_ability_panel = preview_layer._preview_card.find_child("AbilityPanel", true, false)
	var prev_type_line = preview_layer._preview_card.find_child("TypeLine", true, false)
	ctx.expect(prev_ability_panel != null and prev_ability_panel.visible
		and prev_type_line != null and prev_type_line.visible,
		"CardPreview ALWAYS renders full rules text and TypeLine on Textless cards")
	preview_layer.queue_free()
	tp_card.queue_free()

	# .deck + DeckClipboard round-trip for textless=1,parallax=1 & persistence reload.
	var tp_deck_path := "user://textless_parallax_roundtrip_%d.deck" % Time.get_ticks_usec()
	var tp_write := DeckSideboardFile.write_deck_file(tp_deck_path, "Textless Depth", [proto_tp], [])
	ctx.expect(tp_write.ok, "DeckSideboardFile writes textless + parallax card entry")
	var tp_read := DeckSideboardFile.read_deck_file(tp_deck_path)
	ctx.expect(not tp_read.has("error")
		and tp_read.lines == ["1;base.DirectorateApexRig|art=alt_01,foil=ETCHED_GOLD,textless=1,parallax=1"]
		and bool(tp_read.entries[0]["textless"]) and bool(tp_read.entries[0]["parallax_enabled"]),
		"DeckSideboardFile round-trips textless=1,parallax=1 accurately")
	var tp_clip := DeckClipboard.format_deck_export("TP Clip", [proto_tp], [])
	var tp_clip_parsed := DeckClipboard.parse_deck_text(tp_clip, [proto_tp])
	ctx.expect(tp_clip_parsed.ok and tp_clip_parsed.cards.size() == 1
		and CardVariantCatalog.get_card_textless(tp_clip_parsed.cards[0])
		and CardVariantCatalog.get_card_parallax_enabled(tp_clip_parsed.cards[0]),
		"DeckClipboard round-trips textless and parallax_enabled flags accurately")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(tp_deck_path))

	# GameStateDeltaApplier preserves textless & parallax_enabled.
	var tp_delta = GS.ServerGameMessages.GameStateDeltaP.new()
	tp_delta.set_gameId("game")
	tp_delta.set_baseRevision(1)
	tp_delta.set_newRevision(2)
	var tp_op = tp_delta.add_ops()
	var tp_up = tp_op.new_cardUpsert()
	tp_up.set_side(GS.Types.DeltaSide.DELTA_SIDE_SELF)
	tp_up.set_zone(GS.Types.DeltaZone.DELTA_ZONE_HAND)
	tp_up.set_index(-1)
	tp_up.new_card().from_bytes(proto_tp.to_bytes())
	var tp_next = GameStateDeltaApplier.apply(base_state, tp_delta)
	ctx.expect(tp_next != null and tp_next.get_player().get_hand().size() == 1
		and tp_next.get_player().get_hand()[0].get_textless()
		and tp_next.get_player().get_hand()[0].get_parallax_enabled(),
		"GameStateDeltaApplier preserves textless and parallax_enabled across state deltas")

	# Cleanup
	O.set_always_show_rules_text_on_textless(prev_always_text, false)
	DirAccess.remove_absolute(ProjectSettings.globalize_path(var_deck_path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path(bad_var_path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path(temp_cfg))
	CardVariantCatalog.set_settings_path_override("")
	O.set_animation_speed(prev_speed, false)
	GS.collection = prev_collection
	GS.decklist = prev_decklist
	GS.deck_name = prev_deck_name
