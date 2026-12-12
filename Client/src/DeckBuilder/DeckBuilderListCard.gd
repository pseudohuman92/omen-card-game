extends "res://src/Cards/DecklistCard.gd"
## DeckBuilder-scoped DecklistCard subclass supporting Constructed Main <-> Sideboard
## swaps, active-zone removal, and quick Style/Foil customization (OMEN-CARD-VARIANTS-001).

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")

var _zone_name := "main"
var _swap_callback: Callable
var _remove_callback: Callable
var _style_callback: Callable
var style_button: Button
var swap_button: Button

func setup_constructed_row(card_obj, count: int, zone_name: String, on_remove: Callable, on_swap: Callable, on_style: Callable = Callable()) -> void:
	_zone_name = zone_name
	_remove_callback = on_remove
	_swap_callback = on_swap
	_style_callback = on_style
	setup(card_obj, count)
	_ensure_style_and_swap_buttons()
	var DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
	if get_node_or_null("DeckRowPreviewWatcher") == null:
		DeckRowPreviewHelper.attach(self, card_obj, false, false)

func _ensure_style_and_swap_buttons() -> void:
	var hbox := find_child("HBoxContainer", true, false) as HBoxContainer
	if not is_instance_valid(hbox):
		return
	hbox.add_theme_constant_override("separation", 4)
	if not is_instance_valid(style_button):
		style_button = Button.new()
		style_button.name = "StyleButton"
		style_button.text = "✦"
		style_button.custom_minimum_size = Vector2(36, 36)
		style_button.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		style_button.theme_type_variation = &"GhostButton"
		style_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		style_button.add_theme_font_size_override("font_size", 15)
		style_button.pressed.connect(func():
			if _style_callback.is_valid() and card != null:
				_style_callback.call(card)
		)
		hbox.add_child(style_button)
	var badge_text := CardVariantCatalog.describe_cosmetic_badge(card)
	var accent: Color = CardVariantCatalog.foil_accent(CardVariantCatalog.get_card_foil_style(card)) if not badge_text.is_empty() else Color("#8E9AA3")
	style_button.add_theme_color_override("font_color", accent)
	style_button.tooltip_text = ("Style: " + badge_text) if not badge_text.is_empty() else "Customize Card Art & Foil"
	if not badge_text.is_empty() and is_instance_valid(name_label):
		name_label.text = card.get_name() + " ✦"

	if not is_instance_valid(swap_button):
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
