extends "res://src/Cards/CollectionCard.gd"
## DeckBuilder-scoped CollectionCard subclass routing additions through DeckBuilder
## so Constructed Main/Sideboard tabs enforce the BO3-1A combined 3-copy limit and
## 15-card sideboard cap, plus a compact Style/Foil selector button (OMEN-CARD-VARIANTS-001).

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")

var style_button: Button

func setup(card_obj=null):
	super.setup(card_obj)
	_refresh_style_badge()

func _refresh_style_badge() -> void:
	var host := find_child("CardImage", true, false) as Control
	if card == null or not is_instance_valid(host):
		if is_instance_valid(style_button):
			style_button.hide()
		return
	var builder := find_parent("DeckBuilder")
	if is_instance_valid(builder) and builder.has_method("is_draft_mode") and builder.is_draft_mode():
		if is_instance_valid(style_button):
			style_button.hide()
		return
	if not is_instance_valid(style_button):
		style_button = Button.new()
		style_button.name = "StyleBadgeButton"
		style_button.text = "✦"
		style_button.custom_minimum_size = Vector2(28, 28)
		style_button.size = Vector2(28, 28)
		style_button.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
		style_button.offset_left = -32.0
		style_button.offset_top = 4.0
		style_button.offset_right = -4.0
		style_button.offset_bottom = 32.0
		style_button.z_index = 25
		style_button.mouse_filter = Control.MOUSE_FILTER_STOP
		style_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		style_button.pressed.connect(_on_style_button_pressed)
		host.add_child(style_button)
	style_button.mouse_filter = Control.MOUSE_FILTER_STOP
	var canonical := CS.canonical_card_key(card)
	var has_alt := CardVariantCatalog.has_any_art_variant_or_transform_variant(canonical)
	var active_cosmetic := CardVariantCatalog.has_nonstandard_cosmetics(card)
	var accent: Color = CardVariantCatalog.foil_accent(CardVariantCatalog.get_card_foil_style(card)) if active_cosmetic else (Color("#E2BC62") if has_alt else Color("#8E9AA3"))
	var tm := preload("res://src/Themes/ThemeManager.gd")
	var tint := Color.WHITE.lerp(accent, 0.28)
	tint.a = 0.96 if (active_cosmetic or has_alt) else 0.78
	var pill: StyleBoxTexture = tm.make_textured_panel("badge_compact", tint, 6.0, 2.0)
	var pill_h: StyleBoxTexture = tm.make_textured_panel("badge_compact", tint.lightened(0.14), 6.0, 2.0)
	style_button.add_theme_stylebox_override("normal", pill)
	style_button.add_theme_stylebox_override("hover", pill_h)
	style_button.add_theme_stylebox_override("pressed", pill)
	style_button.add_theme_color_override("font_color", accent)
	style_button.add_theme_font_size_override("font_size", 14)
	style_button.tooltip_text = "Customize Alternate Art & Foil Style" if has_alt else "Customize Foil Style"
	style_button.show()

func _on_style_button_pressed() -> void:
	if card == null:
		return
	var builder := find_parent("DeckBuilder")
	if is_instance_valid(builder) and builder.has_method("open_variant_picker"):
		SFX.play(&"ui_confirm")
		builder.call("open_variant_picker", card)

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
