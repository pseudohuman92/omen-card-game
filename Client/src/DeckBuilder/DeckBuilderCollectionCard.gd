extends "res://src/Cards/CollectionCard.gd"
## DeckBuilder-scoped CollectionCard subclass routing additions through DeckBuilder
## so Constructed Main/Sideboard tabs enforce the BO3-1A combined 3-copy limit and
## 15-card sideboard cap without editing shared Cards/CollectionCard.gd.

func _add_to_deck():
	if not card:
		return
	var builder := find_parent("DeckBuilder")
	if is_instance_valid(builder) and builder.has_method("is_draft_mode") and builder.is_draft_mode():
		builder.call("_change_quantity", builder.call("_card_key", card), 1)
		return
	if is_instance_valid(builder) and builder.has_method("add_card_from_collection"):
		builder.call("add_card_from_collection", card)
		return
	super._add_to_deck()
