extends RefCounted
## Isolated assertions; shared fixtures and reporting remain in regression.gd.

static func run(ctx):
	GS.draft_id = "draft-test"
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	for i in range(20):
		GS.draft_pool_decklist.append("2;base.Card%d" % i)
	var screen = load("res://src/Draft/DraftDeckBuilder.tscn").instantiate()
	screen.set_script(ctx.TestDraft)
	ctx.root.add_child(screen)
	ctx.expect(screen._deck_size() == 40 and not screen.submit_button.disabled, "Completed draft starts with a playable 40-card deck")
	var original_row: HBoxContainer = screen._deck_rows["base.Card0"]
	screen._change_quantity("base.Card0", 10)
	ctx.expect(screen._deck_size() == 40, "Draft quantity cannot exceed drafted copies")
	screen._change_quantity("base.Card0", -10)
	ctx.expect(screen._deck_size() == 38, "Draft quantity cannot become negative")
	ctx.expect(screen._deck_rows["base.Card0"] == original_row and screen.deck_list.get_child_count() == 20, "Draft quantity changes reuse rows without duplicate nodes")
	ctx.expect(original_row.get_child(1).disabled and not original_row.get_child(2).disabled and original_row.get_child(0).text.begins_with("0/2"), "Reused draft row updates quantity and button states")
	screen._change_quantity("base.Card0", 2)
	ctx.expect(screen._deck_size() == 40, "Draft quantity restores original total")
	var original_order: Array = screen.deck_list.get_children()
	var untouched_row: HBoxContainer = screen._deck_rows["base.Card1"]
	var untouched_label: String = untouched_row.get_child(0).text
	for i in range(5):
		screen._change_quantity("base.Card0", -1)
		screen._change_quantity("base.Card0", 1)
	ctx.expect(screen._deck_rows["base.Card0"] == original_row and screen._deck_rows["base.Card1"] == untouched_row, "Repeated draft quantity changes preserve row identity")
	ctx.expect(screen.deck_list.get_children() == original_order, "Repeated draft quantity changes preserve row ordering")
	ctx.expect(screen._selected["base.Card1"] == 2 and untouched_row.get_child(0).text == untouched_label, "Repeated draft quantity changes leave unrelated quantities unchanged")
	ctx.expect(screen._deck_size() == 40 and original_row.get_child(2).disabled, "Repeated draft quantity changes restore total and copy limit")

	for i in range(12):
		screen._change_quantity("base.Card%d" % i, -1)
	ctx.expect(screen._deck_size() == 28 and screen.submit_button.disabled, "Draft builder disables play below 30 cards")
	screen._change_quantity("base.Card0", 1)
	screen._change_quantity("base.Card1", 1)
	ctx.expect(screen._deck_size() == 30 and not screen.submit_button.disabled, "Draft builder enables play at 30 cards")
	ctx.expect(original_row.get_child(0).text_overrun_behavior == TextServer.OVERRUN_TRIM_ELLIPSIS,
		"Draft deck row labels trim long card names with ellipsis")
	var renamed_draft_card = ctx.sample_card(GS.Types, "2")
	renamed_draft_card.set_set("base")
	renamed_draft_card.set_name("Shock Raiders")
	ctx.expect(screen._card_key(renamed_draft_card) == "base.BlitzRobbers",
		"DraftDeckBuilder maps renamed draft cards to canonical server pool keys")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "draft")
	screen.queue_free()
	await ctx.get_tree().process_frame
