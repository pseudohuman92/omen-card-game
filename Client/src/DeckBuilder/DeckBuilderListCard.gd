extends "res://src/Cards/DecklistCard.gd"
## DeckBuilder-scoped DecklistCard subclass supporting Constructed Main <-> Sideboard
## swaps and active-zone removal without editing shared Cards/DecklistCard.gd.

var _zone_name := "main"
var _swap_callback: Callable
var _remove_callback: Callable
var swap_button: Button

func setup_constructed_row(card_obj, count: int, zone_name: String, on_remove: Callable, on_swap: Callable) -> void:
	_zone_name = zone_name
	_remove_callback = on_remove
	_swap_callback = on_swap
	setup(card_obj, count)
	_ensure_swap_button()

func _ensure_swap_button() -> void:
	var hbox := find_child("HBoxContainer", true, false) as HBoxContainer
	if not is_instance_valid(hbox):
		return
	if not is_instance_valid(swap_button):
		hbox.add_theme_constant_override("separation", 4)
		swap_button = Button.new()
		swap_button.name = "ZoneSwapButton"
		swap_button.custom_minimum_size = Vector2(54, 36)
		swap_button.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		swap_button.theme_type_variation = &"GhostButton"
		swap_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		swap_button.add_theme_font_size_override("font_size", 13)
		swap_button.pressed.connect(func():
			if _swap_callback.is_valid() and card != null:
				_swap_callback.call(card, _zone_name)
		)
		hbox.add_child(swap_button)
	swap_button.text = "→ SB" if _zone_name == "main" else "← Main"
	swap_button.tooltip_text = "Move 1 copy to Sideboard" if _zone_name == "main" else "Move 1 copy to Main Deck"

func _remove_from_deck():
	if _draft_mode:
		super._remove_from_deck()
		return
	if _remove_callback.is_valid() and card != null:
		_remove_callback.call(card, _zone_name)
		return
	super._remove_from_deck()
