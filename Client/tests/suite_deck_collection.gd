extends RefCounted
## Isolated DeckBuilder collection paging and deck file parse/save/load checks.

static func run(ctx):
	O.smart_pass = false
	GS.playerId = "player"
	var two = ctx.sample_card(GS.Types, "2")
	var ten = ctx.sample_card(GS.Types, "10")

	# Exactly-full pages must not expose a trailing empty page (4x2 = 8 cards/page).
	var collection = load("res://src/DeckBuilder/Collection.gd").new()
	GS.collection = []
	for i in range(8):
		GS.collection.append(two)
	collection.populate()
	ctx.expect(collection.max_page == 0 and collection.get_child_count() == 8, "8 cards fit exactly one 4x2 page")
	GS.collection.append(ten)
	collection.populate()
	ctx.expect(collection.max_page == 1, "9 cards expose a second page")
	collection.page = 1
	collection.populate()
	ctx.expect(collection.get_child_count() == collection.card_count, "Last deck-builder page keeps normal grid slots")
	GS.collection.clear()
	collection.page = 5
	collection.populate()
	ctx.expect(collection.page == 0 and collection.max_page == 0, "Empty collection clamps the page")
	collection.free()

	# Parsing is atomic and rejects malformed, missing and over-limit deck entries.
	var path = "user://regression.deck"
	ctx.write_deck(path, "Example\n2;test.Sample\n\n")
	var parsed = CS.read_deck_file(path)
	ctx.expect(not parsed.has("error") and parsed.lines == ["2;test.Sample"], "Valid deck parses with blank lines")
	for text in ["", "Example\nbroken\n", "Example\n0;test.Sample\n", "Example\n4;test.Sample\n", "Example\n2;test.Sample\n2;test.Sample\n"]:
		ctx.write_deck(path, text)
		ctx.expect(CS.read_deck_file(path).has("error"), "Malformed deck is rejected: " + text.replace("\n", "/"))
	ctx.expect(CS.read_deck_file("user://does-not-exist.deck").has("error"), "Missing deck is reported safely")
	var deck_button = load("res://src/DeckBuilder/Buttons.gd").new()
	GS.collection = [two]
	GS.decklist = [ten]
	GS.deck_name = "Original"
	ctx.write_deck(path, "Replacement\n1;missing.Unknown\n")
	deck_button._on_file_dialog_file_selected(path)
	ctx.expect(GS.deck_name == "Original" and GS.decklist == [ten], "Unknown cards leave the existing deck unchanged")
	ctx.write_deck(path, "Loaded\n2;test.Sample\n")
	deck_button._on_file_dialog_file_selected(path)
	ctx.expect(GS.deck_name == "Loaded" and GS.decklist.size() == 2, "Valid deck replaces the edited deck")
	GS.deck_name = "regression-saved"
	deck_button.save()
	parsed = CS.read_deck_file("user://decks/regression-saved.deck")
	ctx.expect(not parsed.has("error") and parsed.lines == ["2;test.Sample"], "Deck save/load round trip preserves counts")
	deck_button.free()

	# Renamed cards and lowercase-word titles save as canonical catalog IDs and load from both forms.
	ctx.expect(CS.canonical_card_key_from_parts("base", "Anatomy of the Dead") == "base.AnatomyoftheDead",
		"Renamed display name resolves to canonical catalog ID (Anatomy of the Dead -> base.AnatomyoftheDead)")
	ctx.expect(CS.canonical_card_key_from_parts("base", "Shock Raiders") == "base.ShockRaiders",
		"Renamed display name resolves to canonical catalog ID (Shock Raiders -> base.ShockRaiders)")
	ctx.expect(CS.canonical_card_key_from_parts("base", "Burn the Barricades") == "base.BurntheBarricades",
		"Renamed title resolves to canonical catalog ID (Burn the Barricades -> base.BurntheBarricades)")
	var renamed_card = ctx.sample_card(GS.Types, "2")
	renamed_card.set_set("base")
	renamed_card.set_name("Shock Raiders")
	var renamed_button = load("res://src/DeckBuilder/Buttons.gd").new()
	GS.collection = [renamed_card]
	GS.decklist = [renamed_card, renamed_card]
	GS.deck_name = "regression-renamed"
	renamed_button.save()
	var renamed_parsed = CS.read_deck_file("user://decks/regression-renamed.deck")
	ctx.expect(not renamed_parsed.has("error") and renamed_parsed.lines == ["2;base.ShockRaiders"],
		"DeckBuilder saves canonical IDs for renamed cards")
	GS.decklist = []
	renamed_button._on_file_dialog_file_selected("user://decks/regression-renamed.deck")
	ctx.expect(GS.decklist.size() == 2 and GS.decklist[0].get_name() == "Shock Raiders",
		"DeckBuilder loads canonical IDs back into renamed collection cards")
	ctx.write_deck(path, "LegacyRenamed\n2;base.ShockRaiders\n")
	GS.decklist = []
	renamed_button._on_file_dialog_file_selected(path)
	ctx.expect(GS.decklist.size() == 2 and GS.decklist[0].get_name() == "Shock Raiders",
		"DeckBuilder still loads legacy display-name deck entries")
	renamed_button.free()

	# Set 2 (OMEN-SET-001): Collection set_filter (all / base / set2), legacy base.<Card> -> set2.<Card> deck loading, and RelatedCardPreview set2 IDs.
	var set1_card = ctx.sample_card(GS.Types, "2")
	set1_card.set_set("base")
	set1_card.set_name("Cinder Militant")
	var set2_card = ctx.sample_card(GS.Types, "6")
	set2_card.set_set("set2")
	set2_card.set_name("Crimson Warmonger")
	var set_coll = load("res://src/DeckBuilder/Collection.gd").new()
	GS.collection = [set1_card, set2_card]
	set_coll.set_filter = "all"
	set_coll.populate()
	var non_placeholder_all := 0
	for child in set_coll.get_children():
		if child.has_method("setup"):
			non_placeholder_all += 1
	ctx.expect(non_placeholder_all == 2, "Set filter 'all' shows both Set 1 and Set 2 cards")
	set_coll.set_filter = "base"
	set_coll.populate()
	var set1_visible := []
	for child in set_coll.get_children():
		if child.has_method("setup"):
			set1_visible.append(child.card.get_set())
	ctx.expect(set1_visible == ["base"], "Set filter 'base' shows only Set 1 cards")
	set_coll.set_filter = "set2"
	set_coll.populate()
	var set2_visible := []
	for child in set_coll.get_children():
		if child.has_method("setup"):
			set2_visible.append(child.card.get_set())
	ctx.expect(set2_visible == ["set2"], "Set filter 'set2' shows only Set 2 cards")
	set_coll.free()

	ctx.expect(CS.canonical_card_key_from_parts("base", "CrimsonWarmonger") == "set2.CrimsonWarmonger",
		"Legacy base.CrimsonWarmonger resolves to set2.CrimsonWarmonger")
	ctx.expect(CS.canonical_card_key_from_parts("base", "Bioinformatics") == "set2.Bioinformatics",
		"Legacy base.Bioinformatics resolves to set2.Bioinformatics")
	ctx.write_deck(path, "LegacySet2\n2;base.CrimsonWarmonger\n")
	var legacy_set2_parsed = CS.read_deck_file(path)
	ctx.expect(not legacy_set2_parsed.has("error") and legacy_set2_parsed.lines == ["2;set2.CrimsonWarmonger"],
		"read_deck_file normalizes legacy base.<Set2Card> entries to set2.<Set2Card>")
	var set2_btn = load("res://src/DeckBuilder/Buttons.gd").new()
	GS.collection = [set1_card, set2_card]
	GS.decklist = []
	set2_btn._on_file_dialog_file_selected(path)
	ctx.expect(GS.decklist.size() == 2 and GS.decklist[0].get_set() == "set2" and GS.decklist[0].get_name() == "Crimson Warmonger",
		"DeckBuilder loads legacy base.<Set2Card> deck entries into Set 2 collection cards")
	set2_btn.free()

	var RelatedPreview = load("res://src/Cards/RelatedCardPreview.gd")
	ctx.expect(RelatedPreview.CREATED.get("The Bloodworks", []) == ["set2.Bloodrunner"],
		"RelatedCardPreview maps The Bloodworks to set2.Bloodrunner")
	ctx.expect(RelatedPreview.CREATED.get("Bioinformatics", []) == ["set2.DirectedEvolution"],
		"RelatedCardPreview maps Bioinformatics to set2.DirectedEvolution")

	# OMEN-CLIENT-UX-001: Constructed DeckBuilder clipboard export/import round-trip, aliases, and validation.
	var DeckClipboard = preload("res://src/DeckBuilder/DeckClipboard.gd")
	var clip_collection := [renamed_card, set1_card, set2_card]
	var exported_text := DeckClipboard.format_deck_export("Ash Tempo", [renamed_card, renamed_card, set2_card])
	ctx.expect(exported_text.contains("# Ash Tempo") and exported_text.contains("2;base.ShockRaiders") and exported_text.contains("1;set2.CrimsonWarmonger"),
		"DeckClipboard.format_deck_export emits deck name header and canonical set.CardId lines")
	var roundtrip := DeckClipboard.parse_deck_text(exported_text, clip_collection)
	ctx.expect(roundtrip.ok and roundtrip.name == "Ash Tempo" and roundtrip.cards.size() == 3,
		"DeckClipboard.parse_deck_text round-trips exported canonical deck text")

	# Mixed human-readable names, qtyx syntax, and legacy base.* -> set2.* alias resolution.
	var mixed_text := "Name: Mixed Import\n2 Shock Raiders\n1x Cinder Militant\n2;base.CrimsonWarmonger\n"
	var mixed_res := DeckClipboard.parse_deck_text(mixed_text, clip_collection)
	ctx.expect(mixed_res.ok and mixed_res.name == "Mixed Import" and mixed_res.cards.size() == 5,
		"DeckClipboard imports mixed human-readable names, qtyx syntax, and legacy base.* -> set2.* aliases")

	# Copy-limit enforcement across canonical + display-name duplicates.
	var over_limit := DeckClipboard.parse_deck_text("2;base.ShockRaiders\n2 Shock Raiders\n", clip_collection)
	ctx.expect(not over_limit.ok and not over_limit.errors.is_empty() and str(over_limit.errors[0]).contains("3-copy limit"),
		"DeckClipboard rejects >3 copies across canonical ID and human-readable alias lines")

	# Unknown card & malformed line validation.
	var bad_import := DeckClipboard.parse_deck_text("2;set2.NonExistentCard\nnot_a_valid_line\n", clip_collection)
	ctx.expect(not bad_import.ok and bad_import.errors.size() == 2,
		"DeckClipboard collects clear inline errors for unknown cards and malformed lines")

	# Scene-level Constructed DeckBuilder UI exposes Copy/Import controls and inline validation.
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	GS.collection = clip_collection.duplicate()
	GS.decklist = [renamed_card]
	GS.deck_name = "Before Import"
	var builder = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	builder.set_script(ctx.TestDraft)
	ctx.root.add_child(builder)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(builder.copy_deck_button) and builder.copy_deck_button.visible and builder.copy_deck_button.custom_minimum_size.y >= 44.0,
		"Constructed DeckBuilder exposes Copy Deck button meeting 44px touch target")
	ctx.expect(is_instance_valid(builder.import_deck_button) and builder.import_deck_button.visible and builder.import_deck_button.custom_minimum_size.y >= 44.0,
		"Constructed DeckBuilder exposes Import Deck button meeting 44px touch target")
	builder.open_import_modal("2;base.UnknownCard\n3 Shock Raiders")
	var fail_scene_res: Dictionary = builder.import_deck_from_text("2;base.UnknownCard")
	ctx.expect(not fail_scene_res.ok and builder.import_validation_label.visible and GS.deck_name == "Before Import" and GS.decklist.size() == 1,
		"Invalid import shows inline validation feedback and leaves existing deck unchanged")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "deck_import_modal")
	var ok_scene_res: Dictionary = builder.import_deck_from_text("# Imported Ash\n3 Shock Raiders\n2;base.CrimsonWarmonger")
	ctx.expect(ok_scene_res.ok and GS.deck_name == "Imported Ash" and GS.decklist.size() == 5 and builder.clipboard_feedback_label.visible,
		"Valid import updates GS.decklist, GS.deck_name, and inline confirmation feedback")
	builder.queue_free()

	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://decks/regression-saved.deck"))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://decks/regression-renamed.deck"))
	await ctx.get_tree().process_frame
	await load("res://tests/suite_bo3_sideboard.gd").run(ctx)
	await load("res://tests/suite_card_variants.gd").run(ctx)
