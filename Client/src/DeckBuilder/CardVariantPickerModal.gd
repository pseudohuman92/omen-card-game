extends CanvasLayer
## Dark Low Fantasy Card Alternate Art & Foil Selector modal for Collection & DeckBuilder
## (OMEN-CARD-VARIANTS-001). Supports live card preview with WebGL-safe foil shaders,
## flagship Transform-destination switching, Reduced-Motion static preview, and persistence.

signal variant_applied(card_id: String, art_variant_id: String, foil_style: int, textless: bool, parallax_enabled: bool)

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const RelatedCardPreview = preload("res://src/Cards/RelatedCardPreview.gd")
const MODAL_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const MAIN_THEME = preload("res://src/Themes/MainTheme.tres")
const HEADING_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")

var overlay_root: Control
var dimmer: ColorRect
var modal_panel: PanelContainer
var title_label: Label
var subtitle_label: Label
var form_tabs_row: HBoxContainer
var base_form_button: Button
var transform_form_button: Button
var preview_holder: Control
var preview_card_node: Control
var preview_status_label: Label
var art_buttons_box: VBoxContainer
var art_note_label: Label
var foil_buttons_grid: GridContainer
var foil_desc_label: Label
var textless_toggle_button: Button
var parallax_toggle_button: Button
var upgrade_desc_label: Label
var reduced_motion_label: Label
var apply_button: Button
var reset_button: Button
var close_button: Button

var _source_card_proto = null
var _transform_card_proto = null
var _showing_transform_form := false
var _active_card_id := ""
var _selected_art_variant_id := ""
var _selected_foil_style: int = CardVariantCatalog.FOIL_STANDARD
var _selected_textless: bool = false
var _selected_parallax_enabled: bool = false
var _art_buttons: Dictionary = {} # art_variant_id -> Button
var _foil_buttons: Dictionary = {} # foil_style int -> Button

func _ready() -> void:
	name = "CardVariantPickerLayer"
	layer = 96
	_build_ui()
	if is_instance_valid(O) and O.has_signal("settings_changed") and not O.settings_changed.is_connected(_update_reduced_motion_notice):
		O.settings_changed.connect(_update_reduced_motion_notice)
	if is_instance_valid(O) and O.has_signal("theme_changed") and not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()

func _exit_tree() -> void:
	if is_instance_valid(O) and O.has_signal("settings_changed") and O.settings_changed.is_connected(_update_reduced_motion_notice):
		O.settings_changed.disconnect(_update_reduced_motion_notice)
	if is_instance_valid(O) and O.has_signal("theme_changed") and O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)

func _on_theme_changed(_theme_id: String = "") -> void:
	if not is_instance_valid(overlay_root) or not is_instance_valid(O):
		return
	var active_theme: Theme = O.get_active_theme()
	overlay_root.theme = active_theme
	if is_instance_valid(modal_panel) and active_theme.has_stylebox("panel", "ModalPanel"):
		modal_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ModalPanel"))

func _build_ui() -> void:
	overlay_root = Control.new()
	overlay_root.name = "CardVariantPickerOverlay"
	overlay_root.visible = false
	overlay_root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	overlay_root.theme = O.get_active_theme() if is_instance_valid(O) else MAIN_THEME
	add_child(overlay_root)

	dimmer = ColorRect.new()
	dimmer.name = "VariantPickerDimmer"
	dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dimmer.color = Color(0.015, 0.02, 0.024, 0.86)
	dimmer.gui_input.connect(_on_dimmer_input)
	overlay_root.add_child(dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	overlay_root.add_child(center)

	modal_panel = PanelContainer.new()
	modal_panel.name = "CardVariantPickerPanel"
	modal_panel.custom_minimum_size = Vector2(920, 620)
	modal_panel.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
	center.add_child(modal_panel)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 26)
	margin.add_theme_constant_override("margin_top", 22)
	margin.add_theme_constant_override("margin_right", 26)
	margin.add_theme_constant_override("margin_bottom", 22)
	modal_panel.add_child(margin)

	var main_vbox := VBoxContainer.new()
	main_vbox.add_theme_constant_override("separation", 14)
	margin.add_child(main_vbox)

	# Header
	var header_box := VBoxContainer.new()
	header_box.add_theme_constant_override("separation", 2)
	main_vbox.add_child(header_box)

	title_label = Label.new()
	title_label.name = "VariantPickerTitle"
	title_label.text = "CARD STYLE & FOIL"
	title_label.add_theme_font_override("font", HEADING_FONT)
	title_label.add_theme_font_size_override("font_size", 28)
	title_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	header_box.add_child(title_label)

	subtitle_label = Label.new()
	subtitle_label.name = "VariantPickerSubtitle"
	subtitle_label.text = ""
	subtitle_label.add_theme_font_override("font", BODY_FONT)
	subtitle_label.add_theme_font_size_override("font_size", 15)
	subtitle_label.add_theme_color_override("font_color", Color("#AEB4B2"))
	header_box.add_child(subtitle_label)

	# Optional Transform form switcher (shown when source card links to flagship Transform alt art)
	form_tabs_row = HBoxContainer.new()
	form_tabs_row.name = "TransformFormTabs"
	form_tabs_row.visible = false
	form_tabs_row.add_theme_constant_override("separation", 8)
	main_vbox.add_child(form_tabs_row)

	base_form_button = Button.new()
	base_form_button.name = "BaseFormTabButton"
	base_form_button.text = "BASE FORM"
	base_form_button.custom_minimum_size = Vector2(0, 44)
	base_form_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	base_form_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	base_form_button.pressed.connect(func(): _switch_form(false))
	form_tabs_row.add_child(base_form_button)

	transform_form_button = Button.new()
	transform_form_button.name = "TransformFormTabButton"
	transform_form_button.text = "✦ TRANSFORMED FORM (COLLECTOR ALT)"
	transform_form_button.custom_minimum_size = Vector2(0, 44)
	transform_form_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	transform_form_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	transform_form_button.pressed.connect(func(): _switch_form(true))
	form_tabs_row.add_child(transform_form_button)

	# Body split: Live Card Preview on left, Art & Foil controls on right
	var body_hbox := HBoxContainer.new()
	body_hbox.add_theme_constant_override("separation", 24)
	body_hbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
	main_vbox.add_child(body_hbox)

	var left_col := VBoxContainer.new()
	left_col.add_theme_constant_override("separation", 10)
	left_col.custom_minimum_size = Vector2(330, 0)
	body_hbox.add_child(left_col)

	var pedestal := PanelContainer.new()
	pedestal.name = "VariantPreviewPedestal"
	pedestal.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	pedestal.size_flags_vertical = Control.SIZE_EXPAND_FILL
	left_col.add_child(pedestal)

	var pedestal_center := CenterContainer.new()
	pedestal.add_child(pedestal_center)

	preview_holder = Control.new()
	preview_holder.name = "VariantPreviewHolder"
	preview_holder.custom_minimum_size = Vector2(280, 392)
	pedestal_center.add_child(preview_holder)

	preview_status_label = Label.new()
	preview_status_label.name = "VariantPreviewStatus"
	preview_status_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	preview_status_label.add_theme_font_override("font", HEADING_FONT)
	preview_status_label.add_theme_font_size_override("font_size", 17)
	preview_status_label.add_theme_color_override("font_color", Color("#D8B45E"))
	left_col.add_child(preview_status_label)

	var right_col := VBoxContainer.new()
	right_col.add_theme_constant_override("separation", 14)
	right_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	body_hbox.add_child(right_col)

	# Art variant section
	var art_section := PanelContainer.new()
	art_section.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	right_col.add_child(art_section)

	var art_margin := MarginContainer.new()
	art_margin.add_theme_constant_override("margin_left", 14)
	art_margin.add_theme_constant_override("margin_top", 12)
	art_margin.add_theme_constant_override("margin_right", 14)
	art_margin.add_theme_constant_override("margin_bottom", 12)
	art_section.add_child(art_margin)

	var art_vbox := VBoxContainer.new()
	art_vbox.add_theme_constant_override("separation", 8)
	art_margin.add_child(art_vbox)

	var art_heading := Label.new()
	art_heading.text = "ARTWORK VARIANT"
	art_heading.add_theme_font_override("font", HEADING_FONT)
	art_heading.add_theme_font_size_override("font_size", 18)
	art_heading.add_theme_color_override("font_color", Color("#C8A24B"))
	art_vbox.add_child(art_heading)

	art_buttons_box = VBoxContainer.new()
	art_buttons_box.name = "ArtVariantButtons"
	art_buttons_box.add_theme_constant_override("separation", 6)
	art_vbox.add_child(art_buttons_box)

	art_note_label = Label.new()
	art_note_label.name = "ArtVariantNote"
	art_note_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	art_note_label.add_theme_font_override("font", BODY_FONT)
	art_note_label.add_theme_font_size_override("font_size", 14)
	art_note_label.add_theme_color_override("font_color", Color("#98A1A6"))
	art_vbox.add_child(art_note_label)

	# Foil section
	var foil_section := PanelContainer.new()
	foil_section.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	foil_section.size_flags_vertical = Control.SIZE_EXPAND_FILL
	right_col.add_child(foil_section)

	var foil_margin := MarginContainer.new()
	foil_margin.add_theme_constant_override("margin_left", 14)
	foil_margin.add_theme_constant_override("margin_top", 12)
	foil_margin.add_theme_constant_override("margin_right", 14)
	foil_margin.add_theme_constant_override("margin_bottom", 12)
	foil_section.add_child(foil_margin)

	var foil_vbox := VBoxContainer.new()
	foil_vbox.add_theme_constant_override("separation", 10)
	foil_margin.add_child(foil_vbox)

	var foil_heading := Label.new()
	foil_heading.text = "FOIL TREATMENT"
	foil_heading.add_theme_font_override("font", HEADING_FONT)
	foil_heading.add_theme_font_size_override("font_size", 18)
	foil_heading.add_theme_color_override("font_color", Color("#C8A24B"))
	foil_vbox.add_child(foil_heading)

	foil_buttons_grid = GridContainer.new()
	foil_buttons_grid.name = "FoilStyleButtons"
	foil_buttons_grid.columns = 2
	foil_buttons_grid.add_theme_constant_override("h_separation", 8)
	foil_buttons_grid.add_theme_constant_override("v_separation", 8)
	foil_vbox.add_child(foil_buttons_grid)

	_foil_buttons.clear()
	for info in CardVariantCatalog.FOIL_STYLES:
		var style_id: int = int(info["style"])
		var btn := Button.new()
		btn.name = "FoilOption_" + str(info["code"])
		btn.text = str(info["label"])
		btn.custom_minimum_size = Vector2(0, 46)
		btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		btn.add_theme_font_override("font", HEADING_FONT)
		btn.add_theme_font_size_override("font_size", 17)
		btn.pressed.connect(func(): _select_foil(style_id))
		foil_buttons_grid.add_child(btn)
		_foil_buttons[style_id] = btn

	foil_desc_label = Label.new()
	foil_desc_label.name = "FoilStyleDescription"
	foil_desc_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	foil_desc_label.add_theme_font_override("font", BODY_FONT)
	foil_desc_label.add_theme_font_size_override("font_size", 15)
	foil_desc_label.add_theme_color_override("font_color", Color("#CFD4D1"))
	foil_vbox.add_child(foil_desc_label)

	reduced_motion_label = Label.new()
	reduced_motion_label.name = "ReducedMotionNotice"
	reduced_motion_label.visible = false
	reduced_motion_label.text = "Reduced Motion active: displaying static sheen & static depth highlight."
	reduced_motion_label.add_theme_font_override("font", BODY_FONT)
	reduced_motion_label.add_theme_font_size_override("font_size", 13)
	reduced_motion_label.add_theme_color_override("font_color", Color("#98C4D8"))
	foil_vbox.add_child(reduced_motion_label)

	# Presentation Upgrades section (Full-Art Textless & 3D Parallax Depth)
	var upgrade_section := PanelContainer.new()
	upgrade_section.name = "PresentationUpgradesSection"
	upgrade_section.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	right_col.add_child(upgrade_section)

	var upgrade_margin := MarginContainer.new()
	upgrade_margin.add_theme_constant_override("margin_left", 14)
	upgrade_margin.add_theme_constant_override("margin_top", 10)
	upgrade_margin.add_theme_constant_override("margin_right", 14)
	upgrade_margin.add_theme_constant_override("margin_bottom", 10)
	upgrade_section.add_child(upgrade_margin)

	var upgrade_vbox := VBoxContainer.new()
	upgrade_vbox.add_theme_constant_override("separation", 8)
	upgrade_margin.add_child(upgrade_vbox)

	var upgrade_heading := Label.new()
	upgrade_heading.text = "FRAME & DEPTH UPGRADES"
	upgrade_heading.add_theme_font_override("font", HEADING_FONT)
	upgrade_heading.add_theme_font_size_override("font_size", 18)
	upgrade_heading.add_theme_color_override("font_color", Color("#C8A24B"))
	upgrade_vbox.add_child(upgrade_heading)

	var upgrade_row := HBoxContainer.new()
	upgrade_row.add_theme_constant_override("separation", 8)
	upgrade_vbox.add_child(upgrade_row)

	textless_toggle_button = Button.new()
	textless_toggle_button.name = "TextlessToggleButton"
	textless_toggle_button.text = "FULL-ART TEXTLESS: OFF"
	textless_toggle_button.custom_minimum_size = Vector2(0, 44)
	textless_toggle_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	textless_toggle_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	textless_toggle_button.add_theme_font_override("font", HEADING_FONT)
	textless_toggle_button.add_theme_font_size_override("font_size", 16)
	textless_toggle_button.pressed.connect(_toggle_textless)
	upgrade_row.add_child(textless_toggle_button)

	parallax_toggle_button = Button.new()
	parallax_toggle_button.name = "ParallaxToggleButton"
	parallax_toggle_button.text = "3D PARALLAX DEPTH: OFF"
	parallax_toggle_button.custom_minimum_size = Vector2(0, 44)
	parallax_toggle_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	parallax_toggle_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	parallax_toggle_button.add_theme_font_override("font", HEADING_FONT)
	parallax_toggle_button.add_theme_font_size_override("font_size", 16)
	parallax_toggle_button.pressed.connect(_toggle_parallax)
	upgrade_row.add_child(parallax_toggle_button)

	upgrade_desc_label = Label.new()
	upgrade_desc_label.name = "UpgradeDescriptionLabel"
	upgrade_desc_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	upgrade_desc_label.text = "Stackable with any Alt Art & Foil. Inspecting a Textless card always reveals full rules text."
	upgrade_desc_label.add_theme_font_override("font", BODY_FONT)
	upgrade_desc_label.add_theme_font_size_override("font_size", 13)
	upgrade_desc_label.add_theme_color_override("font_color", Color("#98A1A6"))
	upgrade_vbox.add_child(upgrade_desc_label)

	# Footer actions
	var footer := HBoxContainer.new()
	footer.add_theme_constant_override("separation", 10)
	main_vbox.add_child(footer)

	apply_button = Button.new()
	apply_button.name = "ApplyVariantButton"
	apply_button.text = "APPLY STYLE"
	apply_button.theme_type_variation = &"PrimaryButton"
	apply_button.custom_minimum_size = Vector2(0, 48)
	apply_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	apply_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	apply_button.pressed.connect(_on_apply_pressed)
	footer.add_child(apply_button)

	reset_button = Button.new()
	reset_button.name = "ResetVariantButton"
	reset_button.text = "RESET TO STANDARD"
	reset_button.theme_type_variation = &"GhostButton"
	reset_button.custom_minimum_size = Vector2(0, 48)
	reset_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	reset_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	reset_button.pressed.connect(_on_reset_pressed)
	footer.add_child(reset_button)

	close_button = Button.new()
	close_button.name = "CloseVariantPickerButton"
	close_button.text = "CLOSE"
	close_button.theme_type_variation = &"GhostButton"
	close_button.custom_minimum_size = Vector2(140, 48)
	close_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	close_button.pressed.connect(close_modal)
	footer.add_child(close_button)

func open_for_card(card_proto, prefer_transform_form := false) -> void:
	if card_proto == null:
		return
	_source_card_proto = CardVariantCatalog.clone_card_with_cosmetics(
		card_proto,
		CardVariantCatalog.get_card_art_variant_id(card_proto),
		CardVariantCatalog.get_card_foil_style(card_proto),
		CardVariantCatalog.get_card_textless(card_proto),
		CardVariantCatalog.get_card_parallax_enabled(card_proto)
	)
	_transform_card_proto = _resolve_transform_destination_proto(_source_card_proto)
	form_tabs_row.visible = _transform_card_proto != null
	if _transform_card_proto != null:
		base_form_button.text = "BASE: %s" % _source_card_proto.get_name().to_upper()
		transform_form_button.text = "✦ TRANSFORMED: %s" % _transform_card_proto.get_name().to_upper()
	_switch_form(prefer_transform_form and _transform_card_proto != null)
	_update_reduced_motion_notice()
	overlay_root.show()
	MotionTokens.animate_modal_open(self, dimmer, modal_panel, 0.18)

func _resolve_transform_destination_proto(source_card):
	if source_card == null:
		return null
	var source_id := CS.canonical_card_key(source_card)
	var dest_id := CardVariantCatalog.get_linked_transform_destination_id(source_id)
	if dest_id.is_empty():
		return null
	if GS.preview_catalogue.is_empty() and FileAccess.file_exists("res://assets/card-data/omen_cards.json"):
		var data = JSON.parse_string(FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json"))
		if data is Dictionary and data.get("cards") is Array:
			GS.preview_catalogue = data.cards
	for entry in GS.preview_catalogue:
		if entry is Dictionary and str(entry.get("id", "")) == dest_id:
			var dest_proto = RelatedCardPreview.to_card(entry)
			CardVariantCatalog.apply_saved_preference_to_card(dest_proto)
			return dest_proto
	return null

func _active_proto():
	return _transform_card_proto if (_showing_transform_form and _transform_card_proto != null) else _source_card_proto

func _switch_form(show_transform: bool) -> void:
	_showing_transform_form = show_transform and (_transform_card_proto != null)
	if is_instance_valid(base_form_button):
		base_form_button.theme_type_variation = &"GhostButton" if _showing_transform_form else &"PrimaryButton"
	if is_instance_valid(transform_form_button):
		transform_form_button.theme_type_variation = &"PrimaryButton" if _showing_transform_form else &"GhostButton"
	var card = _active_proto()
	if card == null:
		return
	_active_card_id = CS.canonical_card_key(card)
	var saved_pref := CardVariantCatalog.get_preference(_active_card_id)
	var current_art := CardVariantCatalog.get_card_art_variant_id(card)
	var current_foil := CardVariantCatalog.get_card_foil_style(card)
	var current_textless := CardVariantCatalog.get_card_textless(card)
	var current_parallax := CardVariantCatalog.get_card_parallax_enabled(card)
	if current_art.is_empty() and current_foil == CardVariantCatalog.FOIL_STANDARD and not current_textless and not current_parallax:
		current_art = str(saved_pref["art_variant_id"])
		current_foil = int(saved_pref["foil_style"])
		current_textless = bool(saved_pref.get("textless", false))
		current_parallax = bool(saved_pref.get("parallax_enabled", false))
	_selected_art_variant_id = CardVariantCatalog.sanitize_art_variant_id(_active_card_id, current_art)
	_selected_foil_style = CardVariantCatalog.sanitize_foil_style(current_foil)
	_selected_textless = current_textless
	_selected_parallax_enabled = current_parallax
	title_label.text = card.get_name().to_upper()
	subtitle_label.text = "%s  ·  Cosmetic only — shares canonical 3-copy deck limit" % _active_card_id
	_rebuild_art_buttons()
	_refresh_selection_visuals()

func _rebuild_art_buttons() -> void:
	for child in art_buttons_box.get_children():
		art_buttons_box.remove_child(child)
		child.queue_free()
	_art_buttons.clear()

	var std_btn := Button.new()
	std_btn.name = "ArtOption_standard"
	std_btn.text = "Standard Artwork"
	std_btn.custom_minimum_size = Vector2(0, 44)
	std_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	std_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	std_btn.pressed.connect(func(): _select_art(""))
	art_buttons_box.add_child(std_btn)
	_art_buttons[""] = std_btn

	var variants := CardVariantCatalog.get_art_variants_for_card(_active_card_id)
	for v in variants:
		var vid := str(v.get("art_variant_id", ""))
		var btn := Button.new()
		btn.name = "ArtOption_" + vid
		btn.text = "✦  " + str(v.get("label", vid))
		btn.custom_minimum_size = Vector2(0, 44)
		btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		btn.pressed.connect(func(): _select_art(vid))
		art_buttons_box.add_child(btn)
		_art_buttons[vid] = btn

	if variants.is_empty():
		art_note_label.text = "Standard artwork only for this card — all 5 foil treatments, Textless, and 3D Parallax below are available."
	else:
		art_note_label.text = "%d collector alternate art variant available (%s)." % [variants.size(), str(variants[0].get("art_variant_id", "alt_01"))]

func _select_art(art_variant_id: String) -> void:
	_selected_art_variant_id = CardVariantCatalog.sanitize_art_variant_id(_active_card_id, art_variant_id)
	SFX.play(&"ui_confirm")
	_refresh_selection_visuals()

func _select_foil(foil_style: int) -> void:
	_selected_foil_style = CardVariantCatalog.sanitize_foil_style(foil_style)
	SFX.play(&"ui_confirm")
	_refresh_selection_visuals()

func _toggle_textless() -> void:
	_selected_textless = not _selected_textless
	SFX.play(&"ui_confirm")
	_refresh_selection_visuals()

func _toggle_parallax() -> void:
	_selected_parallax_enabled = not _selected_parallax_enabled
	SFX.play(&"ui_confirm")
	_refresh_selection_visuals()

func _refresh_selection_visuals() -> void:
	for vid in _art_buttons.keys():
		var btn: Button = _art_buttons[vid]
		if is_instance_valid(btn):
			btn.theme_type_variation = &"PrimaryButton" if str(vid) == _selected_art_variant_id else &"GhostButton"
	for style_id in _foil_buttons.keys():
		var fbtn: Button = _foil_buttons[style_id]
		if is_instance_valid(fbtn):
			var selected: bool = (int(style_id) == _selected_foil_style)
			fbtn.theme_type_variation = &"PrimaryButton" if selected else &"GhostButton"
			fbtn.add_theme_color_override("font_color", Color("#F8F4EC") if selected else CardVariantCatalog.foil_accent(int(style_id)))
	if is_instance_valid(textless_toggle_button):
		textless_toggle_button.theme_type_variation = &"PrimaryButton" if _selected_textless else &"GhostButton"
		textless_toggle_button.text = "✦ FULL-ART TEXTLESS: ON" if _selected_textless else "FULL-ART TEXTLESS: OFF"
		textless_toggle_button.add_theme_color_override("font_color", Color("#F8F4EC") if _selected_textless else Color("#E6C15A"))
	if is_instance_valid(parallax_toggle_button):
		parallax_toggle_button.theme_type_variation = &"PrimaryButton" if _selected_parallax_enabled else &"GhostButton"
		parallax_toggle_button.text = "✦ 3D PARALLAX DEPTH: ON" if _selected_parallax_enabled else "3D PARALLAX DEPTH: OFF"
		parallax_toggle_button.add_theme_color_override("font_color", Color("#F8F4EC") if _selected_parallax_enabled else Color("#56D2F0"))
	var info := CardVariantCatalog.foil_info(_selected_foil_style)
	foil_desc_label.text = "%s — %s" % [str(info["label"]), str(info["description"])]
	_rebuild_live_preview_card()

func _rebuild_live_preview_card() -> void:
	var base_card = _active_proto()
	if base_card == null:
		return
	var preview_proto = CardVariantCatalog.clone_card_with_cosmetics(
		base_card, _selected_art_variant_id, _selected_foil_style, _selected_textless, _selected_parallax_enabled)
	if is_instance_valid(preview_card_node):
		preview_card_node.queue_free()
		preview_card_node = null
	var view = GS.CardScene.instantiate()
	preview_holder.add_child(view)
	view.setup(preview_proto, false)
	view.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	view.position = Vector2.ZERO
	view.custom_minimum_size = preview_holder.custom_minimum_size
	view.size = preview_holder.custom_minimum_size
	var internal = view.find_child("InternalContainer", true, false)
	if internal != null:
		internal.display = true
		internal.mouse_filter = Control.MOUSE_FILTER_IGNORE
	preview_card_node = view
	var badge := CardVariantCatalog.describe_cosmetic_badge(preview_proto)
	preview_status_label.text = "✦  " + badge if not badge.is_empty() else "STANDARD PRESENTATION"
	var accent := CardVariantCatalog.foil_accent(_selected_foil_style)
	if _selected_foil_style == CardVariantCatalog.FOIL_STANDARD:
		if _selected_parallax_enabled:
			accent = Color("#56D2F0")
		elif _selected_textless:
			accent = Color("#E6C15A")
	preview_status_label.add_theme_color_override("font_color", accent)

func _update_reduced_motion_notice() -> void:
	if is_instance_valid(reduced_motion_label):
		reduced_motion_label.visible = MotionTokens.is_reduced_motion()

func _on_apply_pressed() -> void:
	if _active_card_id.is_empty():
		return
	CardVariantCatalog.set_preference(_active_card_id, _selected_art_variant_id, _selected_foil_style, true, _selected_textless, _selected_parallax_enabled)
	var active = _active_proto()
	if active != null:
		CardVariantCatalog.set_card_cosmetics(active, _selected_art_variant_id, _selected_foil_style, _selected_textless, _selected_parallax_enabled)
	SFX.play(&"ui_confirm")
	variant_applied.emit(_active_card_id, _selected_art_variant_id, _selected_foil_style, _selected_textless, _selected_parallax_enabled)
	overlay_root.hide()

func _on_reset_pressed() -> void:
	_selected_art_variant_id = ""
	_selected_foil_style = CardVariantCatalog.FOIL_STANDARD
	_selected_textless = false
	_selected_parallax_enabled = false
	SFX.play(&"ui_cancel")
	_refresh_selection_visuals()

func close_modal() -> void:
	SFX.play(&"ui_cancel")
	if is_instance_valid(overlay_root):
		overlay_root.hide()

func is_open() -> bool:
	return is_instance_valid(overlay_root) and overlay_root.visible

func _on_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event) or (event is InputEventScreenTouch and not event.pressed and not TouchInput.is_touch_canceled(event)):
		close_modal()
		if is_instance_valid(dimmer):
			dimmer.accept_event()

func _unhandled_input(event: InputEvent) -> void:
	if is_open() and event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
		close_modal()
		get_viewport().set_input_as_handled()
