extends Control

# Fits titles, inline icons, and ability text to the card's current dimensions.
# Ability text is hidden during measurement so no intermediate scroll/shrink
# frames are visible when a card is resized or receives new text.

const BASE_CARD_WIDTH := 200.0
const MIN_FONT_SCALE := 0.55
const MAX_FONT_SCALE := 1.5
const MIN_FONT_SIZE := 9
const MIN_TITLE_FONT_SIZE := 3
const INLINE_ICON_SCALE := 0.9
const LABEL_BASE_SIZE_META := "card_base_label_font_size"
const LAST_SCALE_META := "card_last_font_scale"
const ABILITY_AREA_RATIO := 0.30
const MIN_ABILITY_FONT_SIZE := 5
const SHORT_PANEL_VERTICAL_MARGIN_RATIO := 0.28
const LONG_PANEL_VERTICAL_MARGIN_RATIO := 0.10
const PANEL_HORIZONTAL_MARGIN_RATIO := 0.06
const LONG_ABILITY_STYLE = preload("res://src/Themes/AbilityBox.tres")
const SHORT_ABILITY_STYLE = preload("res://src/Themes/AbilityBoxShort.tres")
enum AbilityFitStage { IDLE, PREPARE, SELECT_PANEL, FIT_TEXT }
var _title_label: Label
var _ability_panel: PanelContainer
var _ability_label: RichTextLabel
var _ability_fit_stage := AbilityFitStage.IDLE
var _ability_fit_font_size := 0
var _ability_fit_revision := 0
var _long_ability_style: StyleBoxTexture
var _short_ability_style: StyleBoxTexture

func _ready():
	set_process(false)
	resized.connect(_apply_card_font_scale)
	_title_label = find_child("Name", true, false) as Label
	if _title_label:
		_title_label.resized.connect(_queue_title_fit)
	_ability_panel = find_child("AbilityPanel", true, false) as PanelContainer
	_ability_label = _ability_panel.find_child("Ability", true, false) as RichTextLabel if _ability_panel else null
	if _ability_panel and _ability_label:
		_long_ability_style = LONG_ABILITY_STYLE.duplicate()
		_short_ability_style = SHORT_ABILITY_STYLE.duplicate()
		_ability_panel.size_flags_vertical = Control.SIZE_FILL
		_ability_panel.resized.connect(_queue_ability_fit)
		_ability_label.fit_content = false
		_ability_label.threaded = false
		_ability_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		_ability_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		_ability_label.clip_contents = true
		_ability_label.scroll_active = false
		_ability_label.add_theme_color_override("default_color", Color("#F3EDE0"))
		_ability_label.add_theme_color_override("font_shadow_color", Color(0.0, 0.0, 0.0, 0.86))
		_ability_label.add_theme_constant_override("shadow_offset_x", 1)
		_ability_label.add_theme_constant_override("shadow_offset_y", 1)
		_ability_label.resized.connect(_queue_ability_fit)
		if _ability_label.has_signal("content_changed"):
			_ability_label.connect("content_changed", _queue_ability_fit)
	call_deferred("_apply_card_font_scale")

func apply_layout_immediately() -> void:
	if _title_label == null:
		_title_label = find_child("Name", true, false) as Label
	if _ability_panel == null:
		_ability_panel = find_child("AbilityPanel", true, false) as PanelContainer
		_ability_label = _ability_panel.find_child("Ability", true, false) as RichTextLabel if _ability_panel else null
	if size.x <= 0.0:
		return
	_apply_card_font_scale()

func _apply_card_font_scale():
	if size.x <= 0.0:
		return
	if _ability_panel:
		_ability_panel.custom_minimum_size.y = roundf(size.y * ABILITY_AREA_RATIO)
		_queue_ability_fit()
	var scale_factor = clampf(size.x / BASE_CARD_WIDTH, MIN_FONT_SCALE, MAX_FONT_SCALE)
	if has_meta(LAST_SCALE_META) and is_equal_approx(get_meta(LAST_SCALE_META), scale_factor):
		_fit_header_cost_to_nameplate()
		_fit_title_to_line(scale_factor)
		return
	set_meta(LAST_SCALE_META, scale_factor)
	_scale_descendant_text(self, scale_factor)
	_scale_card_icons(scale_factor)
	_fit_header_cost_to_nameplate()
	_fit_title_to_line(scale_factor)
	var card_view = get_parent()
	if card_view and card_view.get("card") != null:
		CS.set_card_property_icons(card_view, card_view.card)

func _queue_ability_fit() -> void:
	# A revision invalidates any earlier measurement still in progress.
	if not is_inside_tree():
		return
	if _ability_panel:
		_ability_panel.modulate.a = 0.0
	_ability_fit_revision += 1
	_ability_fit_stage = AbilityFitStage.PREPARE
	set_process(true)

func _process(_delta: float) -> void:
	# Measure after layout settles, select a short/long panel, then reduce the
	# font only as far as needed to fit its fixed ability area.
	if not is_instance_valid(_ability_panel) or not is_instance_valid(_ability_label):
		_stop_ability_fit()
		return
	if not _ability_panel.visible:
		_stop_ability_fit()
		return
	match _ability_fit_stage:
		AbilityFitStage.PREPARE:
			if _ability_panel.size.x <= 0.0 or _ability_panel.size.y <= 0.0:
				return
			var revision = _ability_fit_revision
			_update_ability_style_margins(_short_ability_style, SHORT_PANEL_VERTICAL_MARGIN_RATIO)
			_update_ability_style_margins(_long_ability_style, LONG_PANEL_VERTICAL_MARGIN_RATIO)
			var scale_factor = clampf(size.x / BASE_CARD_WIDTH, MIN_FONT_SCALE, MAX_FONT_SCALE)
			var base_size: int = _ability_label.get_meta("card_base_normal_font_size", 16)
			_ability_fit_font_size = maxi(MIN_ABILITY_FONT_SIZE, roundi(base_size * scale_factor))
			_set_ability_font_size(_ability_fit_font_size)
			if revision == _ability_fit_revision:
				_ability_fit_stage = AbilityFitStage.SELECT_PANEL
		AbilityFitStage.SELECT_PANEL:
			if _ability_label.size.x <= 0.0 or _ability_label.size.y <= 0.0:
				return
			var use_short_panel = _ability_label.get_content_height() <= _ability_panel.size.y * (1.0 - 2.0 * SHORT_PANEL_VERTICAL_MARGIN_RATIO) - 2.0
			var style = _short_ability_style if use_short_panel else _long_ability_style
			if _ability_panel.get_theme_stylebox("panel") != style:
				_ability_panel.add_theme_stylebox_override("panel", style)
				_ability_fit_stage = AbilityFitStage.PREPARE
			else:
				_ability_fit_stage = AbilityFitStage.FIT_TEXT
		AbilityFitStage.FIT_TEXT:
			if _ability_label.size.y <= 0.0:
				_ability_fit_stage = AbilityFitStage.PREPARE
			else:
				while _ability_fit_font_size > MIN_ABILITY_FONT_SIZE \
						and _ability_label.get_content_height() > _ability_label.size.y - 2.0:
					_ability_fit_font_size -= 1
					_set_ability_font_size(_ability_fit_font_size)
				_stop_ability_fit()

func _stop_ability_fit() -> void:
	_ability_fit_stage = AbilityFitStage.IDLE
	set_process(false)
	if _ability_panel:
		_ability_panel.modulate.a = 1.0

func _scale_card_icons(scale_factor: float) -> void:
	# Scale cost and combat symbols together with their parent card.
	var cost_area = find_child("CostArea", true, false)
	if cost_area and cost_area.has_method("set_icon_scale"):
		cost_area.set_icon_scale(scale_factor)
	for icon_name in ["AttackIcon", "HealthIcon", "ShieldIcon"]:
		var icon = find_child(icon_name, true, false) as TextureRect
		if icon:
			icon.custom_minimum_size = Vector2.ONE * roundf(30.0 * scale_factor)

func _fit_header_cost_to_nameplate() -> void:
	# The artwork is fitted by width. Reserve a generously legible header height
	# for the essence medallion and nameplate so costs read crisply at 1080p and 720p.
	var plate = find_child("Nameplate", true, false) as TextureRect
	var slot = find_child("NameSlot", true, false) as Control
	var cost = find_child("CostBG", true, false) as TextureRect
	var cost_area = find_child("CostArea", true, false) as Control
	if not plate or not plate.texture or not slot or not cost or not cost.texture or not cost_area:
		return
	var header = cost_area.get_parent() as HBoxContainer
	if not header:
		return
	var plate_aspect = plate.texture.get_size().aspect()
	var cost_aspect = cost.texture.get_size().aspect()
	# CostArea remains a vertical stack, so its width is the larger of the
	# knowledge column and the resized essence symbol.
	var knowledge_stack = cost_area.get_node_or_null("KnowledgeStack") as Control
	var knowledge_width = knowledge_stack.custom_minimum_size.x if knowledge_stack and knowledge_stack.visible else 0.0
	var header_width = header.size.x if header.size.x > 0.0 else size.x
	var free_width = maxf(1.0, header_width - header.get_theme_constant("separation"))
	var natural_height = maxf(1.0, minf(
		(free_width - knowledge_width) / plate_aspect,
		free_width / (plate_aspect + cost_aspect)))
	var card_scale = clampf(size.x / BASE_CARD_WIDTH, MIN_FONT_SCALE, MAX_FONT_SCALE)
	var min_badge_height = roundf(38.0 * card_scale)
	var max_badge_height = maxf(natural_height, floorf(free_width * 0.27))
	var height = clampf(maxf(natural_height, min_badge_height), 1.0, max_badge_height)
	slot.custom_minimum_size.y = height
	cost.custom_minimum_size = Vector2(height * maxf(1.0, cost_aspect), height)
	CS.update_essence_badge_typography(cost)

func _update_ability_style_margins(style: StyleBoxTexture, vertical_ratio: float) -> void:
	var horizontal_margin = roundf(_ability_panel.size.x * PANEL_HORIZONTAL_MARGIN_RATIO)
	var vertical_margin = roundf(_ability_panel.size.y * vertical_ratio)
	for side in [SIDE_LEFT, SIDE_RIGHT]:
		if not is_equal_approx(style.get_content_margin(side), horizontal_margin):
			style.set_content_margin(side, horizontal_margin)
	for side in [SIDE_TOP, SIDE_BOTTOM]:
		if not is_equal_approx(style.get_content_margin(side), vertical_margin):
			style.set_content_margin(side, vertical_margin)

func _set_ability_font_size(font_size: int) -> void:
	for size_name in ["normal_font_size", "bold_font_size", "italics_font_size", "bold_italics_font_size", "mono_font_size"]:
		_ability_label.add_theme_font_size_override(size_name, font_size)
	if _ability_label.has_method("set_icon_size"):
		_ability_label.set_icon_size(roundi(font_size * INLINE_ICON_SCALE))

func _queue_title_fit():
	call_deferred("_fit_title_to_line", clampf(size.x / BASE_CARD_WIDTH, MIN_FONT_SCALE, MAX_FONT_SCALE))

func refresh_title() -> void:
	_fit_header_cost_to_nameplate()
	_queue_title_fit()

func _fit_title_to_line(scale_factor: float):
	# Inset the label from the visible plate edges, then measure both text width
	# and font height so even long names stay inside the ornamental border.
	if not is_instance_valid(_title_label) or _title_label.size.x <= 0.0 or _title_label.text.is_empty():
		return
	var available_width = _title_label.size.x
	var available_height = _title_label.size.y
	var name_slot = _title_label.get_parent() as Control
	var plate: TextureRect
	if name_slot:
		plate = name_slot.get_node_or_null("Nameplate") as TextureRect
	if plate and plate.texture and name_slot.size.x > 0.0 and name_slot.size.y > 0.0:
		var source_size: Vector2 = plate.texture.get_size()
		var plate_scale = minf(name_slot.size.x / source_size.x, name_slot.size.y / source_size.y)
		var drawn_size = source_size * plate_scale
		var edge = (name_slot.size - drawn_size) * 0.5
		var inset = Vector2(maxf(2.0, drawn_size.x * 0.10), maxf(1.0, drawn_size.y * 0.12))
		_title_label.offset_left = roundf(edge.x + inset.x)
		_title_label.offset_right = -roundf(edge.x + inset.x)
		_title_label.offset_top = roundf(edge.y + inset.y)
		_title_label.offset_bottom = -roundf(edge.y + inset.y)
		available_width = drawn_size.x - inset.x * 2.0
		available_height = drawn_size.y - inset.y * 2.0
	var base_size: int
	if _title_label.has_meta(LABEL_BASE_SIZE_META):
		base_size = _title_label.get_meta(LABEL_BASE_SIZE_META)
	elif _title_label.label_settings:
		var settings = _title_label.label_settings.duplicate() as LabelSettings
		_title_label.label_settings = settings
		base_size = settings.font_size
		_title_label.set_meta(LABEL_BASE_SIZE_META, base_size)
	else:
		base_size = _title_label.get_theme_font_size("font_size")
		if base_size <= 0:
			base_size = 16
		_title_label.set_meta(LABEL_BASE_SIZE_META, base_size)
	var font_size = maxi(MIN_TITLE_FONT_SIZE, roundi(base_size * scale_factor))
	var font: Font
	if _title_label.label_settings:
		font = _title_label.label_settings.font
	if font == null:
		font = _title_label.get_theme_font("font")
	if font == null:
		return
	var style = _title_label.get_theme_stylebox("normal")
	if style:
		available_width -= maxf(0.0, style.get_content_margin(SIDE_LEFT))
		available_width -= maxf(0.0, style.get_content_margin(SIDE_RIGHT))
	while font_size > MIN_TITLE_FONT_SIZE and (font.get_string_size(_title_label.text, HORIZONTAL_ALIGNMENT_LEFT, -1, font_size).x > available_width or font.get_height(font_size) > available_height):
		font_size -= 1
	if _title_label.label_settings:
		_title_label.label_settings.font_size = font_size
	else:
		_title_label.add_theme_font_size_override("font_size", font_size)

func _scale_descendant_text(node: Node, scale_factor: float):
	for child in node.get_children():
		if child is Label:
			_scale_label(child, scale_factor)
		elif child is RichTextLabel:
			_scale_rich_text(child, scale_factor)
		_scale_descendant_text(child, scale_factor)

func _scale_label(label: Label, scale_factor: float):
	if label.get_meta("essence_cost_badge_label", false):
		return
	if label.label_settings:
		if not label.has_meta(LABEL_BASE_SIZE_META):
			var settings = label.label_settings.duplicate() as LabelSettings
			label.label_settings = settings
			label.set_meta(LABEL_BASE_SIZE_META, settings.font_size)
		var base_size: int = label.get_meta(LABEL_BASE_SIZE_META)
		label.label_settings.font_size = maxi(MIN_FONT_SIZE, roundi(base_size * scale_factor))
		return
	_scale_theme_font_size(label, "font_size", LABEL_BASE_SIZE_META, scale_factor)

func _scale_rich_text(label: RichTextLabel, scale_factor: float):
	for size_name in ["normal_font_size", "bold_font_size", "italics_font_size", "bold_italics_font_size", "mono_font_size"]:
		_scale_theme_font_size(label, size_name, "card_base_" + size_name, scale_factor)
	if label.has_method("set_icon_size"):
		label.set_icon_size(roundi(label.get_theme_font_size("normal_font_size") * INLINE_ICON_SCALE))

func _scale_theme_font_size(control: Control, size_name: StringName, meta_name: String, scale_factor: float):
	if not control.has_meta(meta_name):
		var base_size = control.get_theme_font_size(size_name)
		if base_size <= 0:
			base_size = 16
		control.set_meta(meta_name, base_size)
	var base_size: int = control.get_meta(meta_name)
	control.add_theme_font_size_override(size_name, maxi(MIN_FONT_SIZE, roundi(base_size * scale_factor)))
