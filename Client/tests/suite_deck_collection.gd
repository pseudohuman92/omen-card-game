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
	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://regression-saved.deck"))
	await ctx.get_tree().process_frame
