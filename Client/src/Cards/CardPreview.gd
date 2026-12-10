extends CanvasLayer

# Full-screen right-click preview. The card remains readable at a larger size,
# with keyword reminder text collected from the current protocol fields.

const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")
const HEADING_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")
const MAIN_THEME = preload("res://src/Themes/MainTheme.tres")
const DESCRIPTIONS = {
	"Deadly": "Combat damage from this unit destroys damaged units.",
	"Defender": "This unit cannot attack.",
	"FirstStrike": "Deals combat damage before units without First Strike.",
	"Trample": "Excess combat damage to a blocker reaches the defending player.",
	"Evasive": "Can only be blocked by units with Evasive or Reach.",
	"Vigilance": "Attacking does not deplete this unit.",
	"Lifelink": "Damage dealt by this unit also heals its controller.",
	"Reach": "Can block units with Evasive.",
	"Drain": "Damage dealt by this unit also heals this unit.",
	"Unblockable": "This unit cannot be blocked.",
	"Blitz": "Can attack while deploying.",
	"Decay": "At the start of its turn, loses 1 attack and 1 current and maximum health.",
	"Regenerate": "At the end of its controller's turn, heals damage equal to its value.",
	"Killer": "While ready, this unit may deplete during your main phase to attack an enemy unit directly. Both units deal combat damage. This ability can be used once per time in play.",
	"Adapt": "The first time each turn this unit survives damage, it permanently gains attack and maximum health equal to its Adapt value.",
	"Graft": "When this unit dies, its Graft effect gives another friendly unit a permanent bonus.",
	"Harvest": "Whenever another allied unit dies, this unit's Harvest effect triggers.",
	"Insight": "Costs 1 less essence for each Blue knowledge you have above its Blue requirement, up to its Insight value.",
	"Forecast": "Look at up to N cards from the top of your deck. Put any number on the bottom and the rest on top in any order.",
	"Debt": "At the start of your next turn, after refresh, pay essence equal to your due Debt or lose the game.",
	"Transform": "Transforms in place into its evolved form when its Transform condition is met.",
	"Mobilize": "Ready up to N depleted allied units other than this source, or remove one suppression counter instead.",
	"Command": "Active while you control at least the specified number of ready allied units (excluding this unit if it is a unit).",
	"Retaliate": "Triggers when this unit survives combat as a blocker.",
}

const RELATED = preload("res://src/Cards/RelatedCardPreview.gd")
var _related_controls: Array[Control] = []
var _preview_card: Control
var _tooltip_panel: Control
var _background_pressed := false

func setup(card_data, collection_card := false, square := false):
	# Build the card and tooltip column inside a root-level overlay.
	layer = 130
	var viewport_size := get_viewport().get_visible_rect().size
	var surface := Control.new()
	surface.name = "CardPreviewSurface"
	surface.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	surface.mouse_filter = Control.MOUSE_FILTER_STOP
	surface.theme = MAIN_THEME
	add_child(surface)
	surface.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var backdrop := ColorRect.new()
	backdrop.name = "PreviewBackdrop"
	backdrop.color = Color(0.02, 0.025, 0.03, 0.82)
	backdrop.mouse_filter = Control.MOUSE_FILTER_IGNORE
	surface.add_child(backdrop)
	backdrop.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	var abilities: Array[String] = []
	for keyword_name in card_data.get_abilityKeywords():
		if keyword_name != "Research" and DESCRIPTIONS.has(keyword_name):
			abilities.append(keyword_name)
	for keyword in card_data.get_numberedKeywords():
		if keyword.get_value() > 0 and DESCRIPTIONS.has(keyword.get_name()):
			abilities.append(keyword.get_name())
	var related := RELATED.related(card_data, GS.preview_catalogue)
	var card_size := Vector2(viewport_size.y * O.card_height * O.card_aspect_ratio, viewport_size.y * O.card_height)
	var gap := 24.0
	var tooltip_width := minf(360.0, viewport_size.x * 0.26) if not abilities.is_empty() else 0.0
	var available_width := maxf(1.0, viewport_size.x - 48.0 - (tooltip_width + gap if tooltip_width > 0 else 0.0) - gap * related.size())
	var primary_width := minf((viewport_size.y * 0.72) * O.card_aspect_ratio, available_width / (1.0 + 0.72 * related.size()))
	var preview_scale := primary_width / card_size.x
	var preview_size := card_size * preview_scale
	var related_size := preview_size * 0.72
	var total_width := preview_size.x + related.size() * (related_size.x + gap) + (tooltip_width + gap if tooltip_width > 0 else 0.0)
	var origin := Vector2((viewport_size.x - total_width) * 0.5, (viewport_size.y - preview_size.y) * 0.5)
	_preview_card = _add_card(surface, card_data, origin, card_size, preview_scale)
	var x := origin.x + preview_size.x + gap
	for item in related:
		var y := (viewport_size.y - related_size.y) * 0.5
		var label := Label.new()
		label.text = item.label
		label.position = Vector2(x, y - 30.0)
		label.size.x = related_size.x
		label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		label.add_theme_font_override("font", HEADING_FONT)
		label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		surface.add_child(label)
		_related_controls.append(label)
		_related_controls.append(_add_card(surface, item.card, Vector2(x, y), card_size, preview_scale * 0.72))
		x += related_size.x + gap
	if not abilities.is_empty():
		_add_tooltips(surface, abilities, Vector2(x, origin.y), tooltip_width, viewport_size.y - 48.0)

func _add_card(surface: Control, card_data, origin: Vector2, card_size: Vector2, preview_scale: float) -> Control:
	var preview = GS.CardScene.instantiate()
	# Related catalogue cards need their cost controls in the scene tree before
	# populating texture and knowledge-icon children.
	surface.add_child(preview)
	preview.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	preview.position = origin
	preview.size = card_size
	preview.scale = Vector2.ONE * preview_scale
	preview.setup(card_data, false)
	preview.find_child("InternalContainer").display = true
	_ignore_mouse(preview)
	return preview

func _add_tooltips(surface: Control, abilities: Array[String], position: Vector2, width: float, max_height: float):
	var estimated_height := 65.0
	for keyword in abilities:
		var description: String = DESCRIPTIONS.get(keyword, "")
		var chars_per_line := maxi(1, floori((width - 100.0) / 8.0))
		estimated_height += 38.0 + ceili(float(description.length()) / chars_per_line) * 20.0 + 12.0
	var panel_size := Vector2(width, minf(max_height, estimated_height))
	var panel := PanelContainer.new()
	panel.name = "KeywordTooltips"
	panel.position = position
	panel.size = panel_size
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var style := StyleBoxFlat.new()
	style.bg_color = Color("#171b1f")
	style.border_color = Color("#805453")
	style.set_border_width_all(2)
	style.set_corner_radius_all(4)
	style.content_margin_left = 12.0
	style.content_margin_right = 12.0
	style.content_margin_top = 9.0
	style.content_margin_bottom = 9.0
	panel.add_theme_stylebox_override("panel", style)
	surface.add_child(panel)
	_tooltip_panel = panel

	var margins := MarginContainer.new()
	margins.add_theme_constant_override("margin_left", 15)
	margins.add_theme_constant_override("margin_right", 15)
	margins.add_theme_constant_override("margin_top", 13)
	margins.add_theme_constant_override("margin_bottom", 13)
	margins.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.add_child(margins)

	var content := VBoxContainer.new()
	content.add_theme_constant_override("separation", 10)
	content.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margins.add_child(content)

	var title := Label.new()
	title.text = "KEYWORD ABILITIES"
	title.add_theme_font_override("font", HEADING_FONT)
	title.add_theme_font_size_override("font_size", 20)
	title.add_theme_color_override("font_color", Color("#e8e5df"))
	title.mouse_filter = Control.MOUSE_FILTER_IGNORE
	content.add_child(title)

	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	scroll.mouse_filter = Control.MOUSE_FILTER_STOP
	content.add_child(scroll)
	var list := VBoxContainer.new()
	list.add_theme_constant_override("separation", 12)
	list.mouse_filter = Control.MOUSE_FILTER_IGNORE
	scroll.add_child(list)
	for keyword in abilities:
		_add_keyword_row(list, keyword, width - 54.0)

func _add_keyword_row(list: VBoxContainer, keyword: String, width: float):
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 10)
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	list.add_child(row)

	var icon := TextureRect.new()
	icon.texture = load(CS.KEYWORD_ICON_DIR + keyword.to_snake_case() + ".png")
	icon.custom_minimum_size = Vector2(34, 34)
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.add_child(icon)

	var labels := VBoxContainer.new()
	labels.custom_minimum_size.x = width - 44.0
	labels.add_theme_constant_override("separation", 2)
	labels.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.add_child(labels)

	var heading := Label.new()
	heading.text = "First Strike" if keyword == "FirstStrike" else keyword
	heading.add_theme_font_override("font", HEADING_FONT)
	heading.add_theme_font_size_override("font_size", 19)
	heading.add_theme_color_override("font_color", Color("#e8e5df"))
	heading.mouse_filter = Control.MOUSE_FILTER_IGNORE
	labels.add_child(heading)

	var description := Label.new()
	description.text = DESCRIPTIONS.get(keyword, "")
	description.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	description.add_theme_font_override("font", BODY_FONT)
	description.add_theme_font_size_override("font_size", 16)
	description.add_theme_color_override("font_color", Color("#c8c9c6"))
	description.mouse_filter = Control.MOUSE_FILTER_IGNORE
	labels.add_child(description)

func _ignore_mouse(node: Node):
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for child in node.get_children():
		_ignore_mouse(child)

func _inside_content(point: Vector2) -> bool:
	for control in [_preview_card, _tooltip_panel] + _related_controls:
		if is_instance_valid(control) and control.get_global_rect().has_point(point):
			return true
	return false

func _input(event):
	if not visible or GS.bigger_popup != self:
		return
	if event is InputEventMouseButton:
		# Let the tooltip scroll container receive wheel events; the full-screen
		# surface prevents them from reaching the board elsewhere.
		if event.button_index in [MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN, MOUSE_BUTTON_WHEEL_LEFT, MOUSE_BUTTON_WHEEL_RIGHT]:
			return
		get_viewport().set_input_as_handled()
		if event.button_index == MOUSE_BUTTON_LEFT:
			if event.pressed:
				_background_pressed = not _inside_content(event.position)
			else:
				if _background_pressed and not _inside_content(event.position):
					GS.close_bigger_popup()
				_background_pressed = false
	elif event is InputEventKey:
		get_viewport().set_input_as_handled()
		if event.pressed and event.keycode == KEY_ESCAPE:
			GS.close_bigger_popup()
