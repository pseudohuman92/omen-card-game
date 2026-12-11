extends VBoxContainer

# Visual deck list derived from GS.decklist. Consecutive copies of the same
# set/card are collapsed into one row with a quantity.

func populate(cards):
	clear()
	var i = 0
	while i < cards.size():
		var card = cards[i]
		var count = 0
		while i < cards.size() and card.get_name() == cards[i].get_name() and card.get_set() == cards[i].get_set():
			i += 1
			count += 1
		var c = GS.DecklistCardScene.instantiate()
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
		populate(GS.decklist)
		if is_instance_valid(builder):
			var deck_name_node = builder.find_child("DeckName", true, false)
			if is_instance_valid(deck_name_node):
				deck_name_node.update()
			if builder.has_method("update_deck_count"):
				builder.update_deck_count()
		GS.decklist_changed = false
