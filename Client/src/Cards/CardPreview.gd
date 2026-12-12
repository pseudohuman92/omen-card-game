extends CanvasLayer

# Full-screen card inspection modal (right-click on desktop, long-press on touch).
# The card remains readable at a larger size, with keyword reminder text
# collected from the current protocol fields.

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")
const ITALIC_FONT = preload("res://assets/fonts/Barlow-Italic.ttf")
const HEADING_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")
const LORE_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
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
	"Harvest": "When another allied unit dies, this unit's Harvest effect triggers.",
	"Command": "Counts ready allied units (excluding this unit if it is a unit) toward its Command thresholds.",
	"Mobilize": "When this permanent enters play, ready up to N other depleted allied units, or remove one suppression counter from a suppressed unit instead.",
	"Retaliate": "Triggers after this unit completes blocking combat and survives.",
	"Shrapnel": "Whenever this unit is blocked, it immediately deals damage equal to its Shrapnel value to the defending player.",
	"Transform": "Transforms in place into its designated form when its Transform condition is met.",
	"Insight": "Reduces this card's Essence cost by 1 for each Blue knowledge above its printed Blue requirement, up to its Insight value.",
	"Forecast": "Privately look at up to N cards from the top of your deck; put any number on the bottom and the rest on top in any order.",
	"Debt": "At the start of your next turn, pay Essence equal to its Debt value or lose the game.",
}

const RELATED = preload("res://src/Cards/RelatedCardPreview.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
var _related_controls: Array[Control] = []
var _surface: Control
var _backdrop: ColorRect
var _preview_card: Control
var _tooltip_panel: Control
var _tooltip_scroll: ScrollContainer
var _lore_panel: Control
var _flavor_label: Label
var _cosmetic_badge: Control
var _customize_button: Button
var _preview_card_data
var _close_button: Button
var _background_pressed := false
var _touch_index := -1
var _touch_background_pressed := false

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)

func _on_theme_changed(_theme_id: String = "") -> void:
	if is_instance_valid(_surface):
		O.apply_current_theme(_surface)
	var pal := O.get_active_palette()
	var active_theme := O.get_active_theme()
	if is_instance_valid(_backdrop):
		var veil: Color = pal.get("veil_color", Color(0.02, 0.025, 0.03, 0.82))
		_backdrop.color = Color(veil.r, veil.g, veil.b, maxf(0.80, veil.a))
	if is_instance_valid(_tooltip_panel) and active_theme.has_stylebox("panel", "TooltipPanel"):
		_tooltip_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "TooltipPanel"))
	if is_instance_valid(_lore_panel) and active_theme.has_stylebox("panel", "InsetPanel"):
		_lore_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "InsetPanel"))

func setup(card_data, collection_card := false, square := false):
	# Build the card and side column (Lore + keyword reminders) inside a root-level overlay.
	layer = 130
	_preview_card_data = card_data
	var viewport_size := get_viewport().get_visible_rect().size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var safe_left: float = safe["left"]
	var safe_top: float = safe["top"]
	var safe_right: float = safe["right"]
	var safe_bottom: float = safe["bottom"]
	var usable_size := Vector2(
		maxf(1.0, viewport_size.x - safe_left - safe_right),
		maxf(1.0, viewport_size.y - safe_top - safe_bottom)
	)

	var surface := Control.new()
	surface.name = "CardPreviewSurface"
	surface.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	surface.mouse_filter = Control.MOUSE_FILTER_STOP
	surface.theme = O.get_active_theme()
	add_child(surface)
	_surface = surface
	surface.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var backdrop := ColorRect.new()
	backdrop.name = "PreviewBackdrop"
	backdrop.color = Color(0.02, 0.025, 0.03, 0.82)
	backdrop.mouse_filter = Control.MOUSE_FILTER_IGNORE
	surface.add_child(backdrop)
	_backdrop = backdrop
	backdrop.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	var abilities: Array[String] = []
	for keyword_name in card_data.get_abilityKeywords():
		if keyword_name != "Research" and DESCRIPTIONS.has(keyword_name):
			abilities.append(keyword_name)
	for keyword in card_data.get_numberedKeywords():
		if keyword.get_value() > 0 and DESCRIPTIONS.has(keyword.get_name()):
			abilities.append(keyword.get_name())
	var flavor_text := ""
	if card_data != null and card_data.has_method("get_flavor_text"):
		flavor_text = str(card_data.get_flavor_text()).strip_edges()
	var has_side_panel := (not abilities.is_empty()) or (not flavor_text.is_empty())
	var related := RELATED.related(card_data, GS.preview_catalogue)
	var card_size := Vector2(viewport_size.y * O.card_height * O.card_aspect_ratio, viewport_size.y * O.card_height)
	var gap := 24.0
	var tooltip_width := minf(380.0, usable_size.x * 0.27) if has_side_panel else 0.0
	var available_width := maxf(1.0, usable_size.x - 48.0 - (tooltip_width + gap if tooltip_width > 0 else 0.0) - gap * related.size())
	var primary_width := minf((usable_size.y * 0.72) * O.card_aspect_ratio, available_width / (1.0 + 0.72 * related.size()))
	var preview_scale := primary_width / card_size.x
	var preview_size := card_size * preview_scale
	var related_size := preview_size * 0.72
	var total_width := preview_size.x + related.size() * (related_size.x + gap) + (tooltip_width + gap if tooltip_width > 0 else 0.0)
	var origin := Vector2(
		safe_left + (usable_size.x - total_width) * 0.5,
		safe_top + (usable_size.y - preview_size.y) * 0.5
	)
	_preview_card = _add_card(surface, card_data, origin, card_size, preview_scale)
	var cosmetic_text := CardVariantCatalog.describe_cosmetic_badge(card_data)
	if not cosmetic_text.is_empty():
		var badge := PanelContainer.new()
		badge.name = "CosmeticVariantBadge"
		badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var accent: Color = CardVariantCatalog.foil_accent(CardVariantCatalog.get_card_foil_style(card_data))
		var badge_style := StyleBoxFlat.new()
		badge_style.bg_color = Color(0.06, 0.075, 0.09, 0.94)
		badge_style.border_color = accent
		badge_style.set_border_width_all(1)
		badge_style.set_corner_radius_all(4)
		badge_style.content_margin_left = 12.0
		badge_style.content_margin_right = 12.0
		badge_style.content_margin_top = 4.0
		badge_style.content_margin_bottom = 4.0
		badge.add_theme_stylebox_override("panel", badge_style)
		var lbl := Label.new()
		lbl.name = "CosmeticVariantLabel"
		lbl.text = "✦  " + cosmetic_text
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.add_theme_font_override("font", HEADING_FONT)
		lbl.add_theme_font_size_override("font_size", 16)
		lbl.add_theme_color_override("font_color", accent)
		lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
		badge.add_child(lbl)
		badge.position = Vector2(origin.x, maxf(safe_top + 12.0, origin.y - 38.0))
		badge.size = Vector2(preview_size.x, 30.0)
		surface.add_child(badge)
		_cosmetic_badge = badge
	var x := origin.x + preview_size.x + gap
	for item in related:
		var y := safe_top + (usable_size.y - related_size.y) * 0.5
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
	if has_side_panel:
		_add_tooltips(surface, abilities, flavor_text, Vector2(x, origin.y), tooltip_width, usable_size.y - 48.0)

	if collection_card:
		var host_scene = get_parent()
		if is_instance_valid(host_scene) and host_scene.has_method("open_variant_picker"):
			_customize_button = Button.new()
			_customize_button.name = "CustomizeStyleButton"
			_customize_button.text = "✦ STYLE & FOIL"
			_customize_button.theme_type_variation = &"PrimaryButton"
			_customize_button.custom_minimum_size = Vector2(180, 48)
			_customize_button.size = Vector2(188, 48)
			_customize_button.position = Vector2(viewport_size.x - safe_right - 334.0, safe_top + 16.0)
			_customize_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
			_customize_button.add_theme_font_override("font", HEADING_FONT)
			_customize_button.add_theme_font_size_override("font_size", 19)
			_customize_button.pressed.connect(func():
				var target_card = _preview_card_data
				var target_scene = host_scene
				GS.close_bigger_popup()
				if is_instance_valid(target_scene) and target_scene.has_method("open_variant_picker"):
					target_scene.call("open_variant_picker", target_card)
			)
			surface.add_child(_customize_button)

	_close_button = Button.new()
	_close_button.name = "ClosePreviewButton"
	_close_button.text = "CLOSE"
	_close_button.icon = preload("res://assets/ui/kit/icons/png_64/ui_icon_close_64.png")
	_close_button.expand_icon = true
	_close_button.custom_minimum_size = Vector2(118, 48)
	_close_button.size = Vector2(118, 48)
	_close_button.position = Vector2(viewport_size.x - safe_right - 134.0, safe_top + 16.0)
	_close_button.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_close_button.add_theme_font_override("font", HEADING_FONT)
	_close_button.add_theme_font_size_override("font_size", 20)
	surface.add_child(_close_button)
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	_animate_open(backdrop, preview_scale)

func _animate_open(backdrop: ColorRect, target_scale: float) -> void:
	var MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
	var d := MotionTokens.duration(0.18)
	if d <= 0.0:
		return
	var tw := create_tween().set_parallel(true)
	if is_instance_valid(backdrop):
		backdrop.modulate.a = 0.0
		tw.tween_property(backdrop, "modulate:a", 1.0, MotionTokens.duration(0.14)).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	if is_instance_valid(_preview_card):
		var target_pos := _preview_card.position
		var start_scale := target_scale * 0.95
		var size_delta := _preview_card.size * (target_scale - start_scale) * 0.5
		_preview_card.modulate.a = 0.0
		_preview_card.scale = Vector2.ONE * start_scale
		_preview_card.position = target_pos + size_delta
		tw.tween_property(_preview_card, "modulate:a", 1.0, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		tw.tween_property(_preview_card, "scale", Vector2.ONE * target_scale, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		tw.tween_property(_preview_card, "position", target_pos, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	if is_instance_valid(_tooltip_panel):
		_tooltip_panel.modulate.a = 0.0
		tw.tween_property(_tooltip_panel, "modulate:a", 1.0, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	for rel in _related_controls:
		if is_instance_valid(rel):
			rel.modulate.a = 0.0
			tw.tween_property(rel, "modulate:a", 1.0, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)

func _add_card(surface: Control, card_data, origin: Vector2, card_size: Vector2, preview_scale: float) -> Control:
	var preview = GS.CardScene.instantiate()
	# Related catalogue cards need their cost controls in the scene tree before
	# populating texture and knowledge-icon children.
	surface.add_child(preview)
	preview.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	preview.position = origin
	preview.size = card_size
	preview.scale = Vector2.ONE * preview_scale
	preview.set_meta("force_show_rules_text", true)
	preview.setup(card_data, false)
	preview.find_child("InternalContainer").display = true
	_ignore_mouse(preview)
	return preview

func _add_tooltips(surface: Control, abilities: Array[String], flavor_text: String, position: Vector2, width: float, max_height: float):
	var estimated_height := 30.0
	if not flavor_text.is_empty():
		var lore_chars_per_line := maxi(1, floori((width - 62.0) / 7.6))
		var lore_lines := ceili(float(flavor_text.length()) / lore_chars_per_line)
		estimated_height += 56.0 + lore_lines * 23.0
	if not abilities.is_empty():
		estimated_height += 46.0 if flavor_text.is_empty() else 58.0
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
	panel.add_theme_stylebox_override("panel", preload("res://assets/ui/kit/styles/ui_panel_tooltip.tres"))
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
	content.add_theme_constant_override("separation", 12)
	content.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margins.add_child(content)

	if not flavor_text.is_empty():
		var lore_panel := PanelContainer.new()
		lore_panel.name = "LorePanel"
		lore_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lore_panel.add_theme_stylebox_override("panel", LORE_PANEL_STYLE)
		content.add_child(lore_panel)
		_lore_panel = lore_panel

		var lore_margins := MarginContainer.new()
		lore_margins.add_theme_constant_override("margin_left", 12)
		lore_margins.add_theme_constant_override("margin_right", 12)
		lore_margins.add_theme_constant_override("margin_top", 10)
		lore_margins.add_theme_constant_override("margin_bottom", 10)
		lore_margins.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lore_panel.add_child(lore_margins)

		var lore_box := VBoxContainer.new()
		lore_box.add_theme_constant_override("separation", 6)
		lore_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lore_margins.add_child(lore_box)

		var lore_heading := Label.new()
		lore_heading.name = "LoreHeading"
		lore_heading.text = "LORE"
		lore_heading.add_theme_font_override("font", HEADING_FONT)
		lore_heading.add_theme_font_size_override("font_size", 16)
		lore_heading.add_theme_color_override("font_color", Color("#b8aa8f"))
		lore_heading.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lore_box.add_child(lore_heading)

		var flavor_label := Label.new()
		flavor_label.name = "FlavorTextLabel"
		flavor_label.text = flavor_text
		flavor_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		flavor_label.custom_minimum_size.x = width - 58.0
		flavor_label.add_theme_font_override("font", ITALIC_FONT)
		flavor_label.add_theme_font_size_override("font_size", 16)
		flavor_label.add_theme_color_override("font_color", Color("#ddd6c8"))
		flavor_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lore_box.add_child(flavor_label)
		_flavor_label = flavor_label

	if not abilities.is_empty():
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
		_tooltip_scroll = scroll
		TouchInput.attach_touch_scroll(scroll)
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
	icon.name = keyword + "TooltipIcon"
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
	for control in [_preview_card, _tooltip_panel, _cosmetic_badge, _customize_button] + _related_controls:
		if is_instance_valid(control) and control.get_global_rect().has_point(point):
			return true
	return false

func _inside_customize_button(point: Vector2) -> bool:
	return is_instance_valid(_customize_button) and _customize_button.get_global_rect().has_point(point)

func _inside_close_button(point: Vector2) -> bool:
	return is_instance_valid(_close_button) and _close_button.get_global_rect().has_point(point)

func _inside_tooltip_scroll(point: Vector2) -> bool:
	return is_instance_valid(_tooltip_scroll) and TouchInput.control_canvas_rect(_tooltip_scroll).has_point(point)

func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST and visible and GS.bigger_popup == self:
		GS.close_bigger_popup()

func _input(event):
	if not visible or GS.bigger_popup != self:
		return
	TouchInput.record_pointer_event(event)
	if event is InputEventMouseButton:
		# Let the tooltip scroll container receive wheel events; the full-screen
		# surface prevents them from reaching the board elsewhere.
		if event.button_index in [MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN, MOUSE_BUTTON_WHEEL_LEFT, MOUSE_BUTTON_WHEEL_RIGHT]:
			return
		get_viewport().set_input_as_handled()
		if TouchInput.is_emulated_mouse(event):
			return
		if event.button_index == MOUSE_BUTTON_LEFT:
			if event.pressed:
				if _inside_customize_button(event.position):
					_customize_button.pressed.emit()
					return
				_background_pressed = (not _inside_content(event.position)) or _inside_close_button(event.position)
			else:
				if _background_pressed and ((not _inside_content(event.position)) or _inside_close_button(event.position)):
					GS.close_bigger_popup()
				_background_pressed = false
	elif event is InputEventScreenTouch:
		if _inside_tooltip_scroll(event.position) and not _touch_background_pressed:
			# Allow TouchScrollHelper on tooltip scroll to receive touch drag.
			return
		get_viewport().set_input_as_handled()
		if event.pressed:
			if _touch_index == -1:
				if _inside_customize_button(event.position):
					_customize_button.pressed.emit()
					return
				_touch_index = event.index
				_touch_background_pressed = (not _inside_content(event.position)) or _inside_close_button(event.position)
		elif event.index == _touch_index:
			var canceled := TouchInput.is_touch_canceled(event)
			if not canceled and _touch_background_pressed and ((not _inside_content(event.position)) or _inside_close_button(event.position)):
				GS.close_bigger_popup()
			_touch_background_pressed = false
			_touch_index = -1
	elif event is InputEventScreenDrag:
		if _inside_tooltip_scroll(event.position) and not _touch_background_pressed:
			return
		get_viewport().set_input_as_handled()
	elif event is InputEventKey:
		get_viewport().set_input_as_handled()
		if event.pressed and event.keycode == KEY_ESCAPE:
			GS.close_bigger_popup()
