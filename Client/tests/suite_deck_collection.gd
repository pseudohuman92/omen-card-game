extends RefCounted
## Isolated DeckBuilder collection paging and deck file parse/save/load checks.

static func run(ctx):
	O.smart_pass = false
	GS.playerId = "player"
	var two = ctx.sample_card(GS.Types, "2")
	var ten = ctx.sample_card(GS.Types, "10")

	# Exactly-full pages must not expose a trailing empty page.
	var collection = load("res://src/DeckBuilder/Collection.gd").new()
	GS.collection = []
	for i in range(32):
		GS.collection.append(two)
	collection.populate()
	ctx.expect(collection.max_page == 0 and collection.get_child_count() == 32, "32 cards fit exactly one page")
	GS.collection.append(ten)
	collection.populate()
	ctx.expect(collection.max_page == 1, "33 cards expose a second page")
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
	parsed = CS.read_deck_file("user://regression-saved.deck")
	ctx.expect(not parsed.has("error") and parsed.lines == ["2;test.Sample"], "Deck save/load round trip preserves counts")
	deck_button.free()

	# Renamed cards and lowercase-word titles save as canonical catalog IDs and load from both forms.
	ctx.expect(CS.canonical_card_key_from_parts("base", "Anatomy of the Dead") == "base.DarkPhonebook",
		"Renamed display name resolves to canonical catalog ID (Anatomy of the Dead -> base.DarkPhonebook)")
	ctx.expect(CS.canonical_card_key_from_parts("base", "Shock Raiders") == "base.BlitzRobbers",
		"Renamed display name resolves to canonical catalog ID (Shock Raiders -> base.BlitzRobbers)")
	ctx.expect(CS.canonical_card_key_from_parts("base", "Burn the Barricades") == "base.BorrowedVictory",
		"Renamed title resolves to canonical catalog ID (Burn the Barricades -> base.BorrowedVictory)")
	var renamed_card = ctx.sample_card(GS.Types, "2")
	renamed_card.set_set("base")
	renamed_card.set_name("Shock Raiders")
	var renamed_button = load("res://src/DeckBuilder/Buttons.gd").new()
	GS.collection = [renamed_card]
	GS.decklist = [renamed_card, renamed_card]
	GS.deck_name = "regression-renamed"
	renamed_button.save()
	var renamed_parsed = CS.read_deck_file("user://regression-renamed.deck")
	ctx.expect(not renamed_parsed.has("error") and renamed_parsed.lines == ["2;base.BlitzRobbers"],
		"DeckBuilder saves canonical IDs for renamed cards")
	GS.decklist = []
	renamed_button._on_file_dialog_file_selected("user://regression-renamed.deck")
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

	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://regression-saved.deck"))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://regression-renamed.deck"))
	await ctx.get_tree().process_frame
