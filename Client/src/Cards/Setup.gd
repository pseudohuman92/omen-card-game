extends Container

var card

func setup(card=null, square=false, targeting_ability=null):
	self.card = card
	var internal := find_child("InternalContainer", true, false) as Control
	var card_image := find_child("CardImage", true, false) as Control
	if square:
		var side: float = O.screen_size.y * O.square_card_height
		var target_size := Vector2(side, side)
		set_custom_minimum_size(target_size)
		size = target_size
		if is_instance_valid(internal):
			internal.size = target_size
		if is_instance_valid(card_image):
			card_image.size = target_size
	else:
		set_custom_minimum_size(Vector2(O.screen_size.y * O.card_height * O.card_aspect_ratio, O.screen_size.y * O.card_height))
	if card:
		set_name(card.get_id())
		set_unique_name_in_owner(true)
	if targeting_ability:
		internal.setup(card, false, targeting_ability)
	else:
		internal.setup(card, square)
	if square and is_instance_valid(card_image) and card_image.has_method("apply_layout_immediately"):
		card_image.apply_layout_immediately()
