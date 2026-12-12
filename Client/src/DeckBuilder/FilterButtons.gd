extends TextureButton

func C_filter(card):
	return card.get_knowledgeCost().size() != 0

func B_filter(card):
	for k in card.get_knowledgeCost():
		if k.get_knowledge() == GS.Types.Knowledge.BLUE:
			return false
	return true
func G_filter(card):
	for k in card.get_knowledgeCost():
		if k.get_knowledge() == GS.Types.Knowledge.GREEN:
			return false
	return true

func P_filter(card):
	for k in card.get_knowledgeCost():
		if k.get_knowledge() == GS.Types.Knowledge.PURPLE:
			return false
	return true

func R_filter(card):
	for k in card.get_knowledgeCost():
		if k.get_knowledge() == GS.Types.Knowledge.RED:
			return false
	return true

func Y_filter(card):
	for k in card.get_knowledgeCost():
		if k.get_knowledge() == GS.Types.Knowledge.YELLOW:
			return false
	return true

func unit_filter(card):
	return not card.get_types().has("Unit")

func action_filter(card):
	return not card.get_types().has("Action")

func fast_filter(card):
	return not (card.get_types().has("Fast") or card.get_subtypes().has("Fast"))

func tome_filter(card):
	return not card.get_types().has("Tome")

func asset_filter(card):
	return not card.get_types().has("Asset")



const PRESSED_DIM_MODULATE := Color(0.42, 0.44, 0.46, 0.60)

func _ready() -> void:
	mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	var border_panel := find_child("Panel") as Control
	if is_instance_valid(border_panel):
		border_panel.visible = false
	modulate = PRESSED_DIM_MODULATE if button_pressed else Color.WHITE

func _on_toggled(toggled_on):
	var coll = find_parent("MainContainer").find_child("Collection")
	var border_panel := find_child("Panel") as Control
	if is_instance_valid(border_panel):
		border_panel.visible = false
	if toggled_on:
		match name:
			"C":
				coll.filters.append(C_filter)
			"B":
				coll.filters.append(B_filter)
			"G":
				coll.filters.append(G_filter)
			"P":
				coll.filters.append(P_filter)
			"R":
				coll.filters.append(R_filter)
			"Y":
				coll.filters.append(Y_filter)
			"Unit":
				coll.filters.append(unit_filter)
			"Action":
				coll.filters.append(action_filter)
			"Fast":
				coll.filters.append(fast_filter)
			"Asset":
				coll.filters.append(asset_filter)
			"Tome":
				coll.filters.append(tome_filter)
		modulate = PRESSED_DIM_MODULATE
	else:
		match name:
			"C":
				coll.filters.erase(C_filter)
			"B":
				coll.filters.erase(B_filter)
			"G":
				coll.filters.erase(G_filter)
			"P":
				coll.filters.erase(P_filter)
			"R":
				coll.filters.erase(R_filter)
			"Y":
				coll.filters.erase(Y_filter)
			"Unit":
				coll.filters.erase(unit_filter)
			"Action":
				coll.filters.erase(action_filter)
			"Fast":
				coll.filters.erase(fast_filter)
			"Asset":
				coll.filters.erase(asset_filter)
			"Tome":
				coll.filters.erase(tome_filter)
		modulate = Color.WHITE
	coll.page = 0
	coll.populate()
