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
	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://regression-saved.deck"))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://regression-renamed.deck"))
	await ctx.get_tree().process_frame
