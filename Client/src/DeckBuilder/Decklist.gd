extends VBoxContainer

# Visual deck list derived from GS.decklist (Main tab) or Bo3StateStore editor sideboard
# (Sideboard tab). Consecutive copies of the same set/card collapse into one row.

const ListCardScript = preload("res://src/DeckBuilder/DeckBuilderListCard.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")

func populate(cards, zone_name: String = "main", builder = null):
	clear()
	var i = 0
	while i < cards.size():
		var card = cards[i]
		var card_art := CardVariantCatalog.get_card_art_variant_id(card)
		var card_foil := CardVariantCatalog.get_card_foil_style(card)
		var card_textless := CardVariantCatalog.get_card_textless(card)
		var card_parallax := CardVariantCatalog.get_card_parallax_enabled(card)
		var count = 0
		while i < cards.size() \
				and card.get_name() == cards[i].get_name() \
				and card.get_set() == cards[i].get_set() \
				and card_art == CardVariantCatalog.get_card_art_variant_id(cards[i]) \
				and card_foil == CardVariantCatalog.get_card_foil_style(cards[i]) \
				and card_textless == CardVariantCatalog.get_card_textless(cards[i]) \
				and card_parallax == CardVariantCatalog.get_card_parallax_enabled(cards[i]):
			i += 1
			count += 1
		var c = GS.DecklistCardScene.instantiate()
		if is_instance_valid(builder) and builder.has_method("move_card_between_zones"):
			c.set_script(ListCardScript)
			var style_cb: Callable = builder.open_variant_picker if builder.has_method("open_variant_picker") else Callable()
			c.setup_constructed_row(
				card,
				count,
				zone_name,
				builder.remove_card_from_active_zone,
				builder.move_card_between_zones,
				style_cb
			)
		else:
			c.setup(card, count)
		add_child(c)

func clear():
	for child in get_children():
		remove_child(child)
		child.queue_free()

func _process(_delta):
	var builder = find_parent("DeckBuilder")
	if is_instance_valid(builder) and builder.has_method("is_draft_mode") and builder.is_draft_mode():
		return
	# Other deck-builder widgets mark the shared list dirty after an edit.
	if GS.decklist_changed:
		var zone_name := "main"
		var active_cards: Array = GS.decklist
		if is_instance_valid(builder) and builder.has_method("get_active_zone"):
			zone_name = builder.get_active_zone()
			active_cards = builder.get_active_zone_cards()
		populate(active_cards, zone_name, builder)
		if is_instance_valid(builder):
			var deck_name_node = builder.find_child("DeckName", true, false)
			if is_instance_valid(deck_name_node):
				deck_name_node.update()
			if builder.has_method("update_deck_count"):
				builder.update_deck_count()
		GS.decklist_changed = false
