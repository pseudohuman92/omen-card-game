extends PanelContainer

var card
var targeting_ability


func setup(source_card, _is_triggered, ability) -> void:
	card = source_card
	targeting_ability = ability
	var image_box = find_child("CardImage").get_theme_stylebox("panel").duplicate()
	var card_type: String = source_card.get_types()[0]
	if card_type == "Spell" and source_card.get_subtypes():
		card_type = source_card.get_subtypes()[0]
	var image = CS.get_card_image(source_card.get_set(), source_card.get_name())
	if not image:
		image = CS.get_placeholder_image(card_type)
	image_box.set_texture(image)
	find_child("CardImage").add_theme_stylebox_override("panel", image_box)
	find_child("Ability").set_text_custom(ability.get_text(), source_card.get_name())
	set_name(ability.get_id())


func _on_gui_input(event) -> void:
	if event is InputEventMouseButton and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
		GS.popup_cards = []
		GS.popup_message = ""
		SS.process_selections(targeting_ability.get_targets(), card, GS.gameSocket.activate_card,
			SS.selection_type.ACTIVATE, targeting_ability.get_id())
		GS.block_arrow_targets.clear()
