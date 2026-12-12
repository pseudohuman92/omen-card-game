extends RefCounted
## Centralized OMEN client theme registry, WCAG contrast validator, dynamic Theme
## builder, and live runtime scene theme applicator (OMEN-THEMES-001).

const BASE_THEME_PATH := "res://src/Themes/MainTheme.tres"

const DEFAULT_THEME_ID := "obsidian_amber"
const DEFAULT_BACKDROP_ID := "theme_matched"
const DEFAULT_CARD_BACK_ID := "theme_matched"

const THEME_ORDER: Array[String] = [
	"obsidian_amber",
	"parallax_steel",
	"strain_moss",
	"covenant_amethyst",
	"ash_iron",
	"aegis_containment",
	"high_contrast",
]

const BACKDROP_ORDER: Array[String] = [
	"theme_matched",
	"slate_vault",
	"brutalist_concrete",
	"canal_mist",
	"mortuary_stone",
]

const CARD_BACK_ORDER: Array[String] = [
	"theme_matched",
	"obsidian_gold",
	"parallax_cyan",
	"strain_verdigris",
	"covenant_amethyst",
	"ash_ember",
]

const THEMES: Dictionary = {
	"obsidian_amber": {
		"id": "obsidian_amber",
		"name": "Obsidian & Amber (Default)",
		"short_name": "Obsidian",
		"subtitle": "Dark Low Fantasy signature slate & tarnished brass",
		"faction": "default",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "",
		"surface_bg": Color("#131619"),
		"surface_elevated": Color("#1a1e22"),
		"surface_inset": Color("#0d1013"),
		"surface_tint": Color(1.0, 1.0, 1.0, 1.0),
		"primary_btn_tint": Color(1.0, 1.0, 1.0, 1.0),
		"secondary_btn_tint": Color(1.0, 1.0, 1.0, 1.0),
		"accent": Color("#c8a24b"),
		"accent_hover": Color("#dbb862"),
		"border": Color("#5a4c30"),
		"text_primary": Color("#e8e6e0"),
		"text_secondary": Color("#b6b9b7"),
		"text_disabled": Color("#838a8a"),
		"outline": Color("#0b0d0e"),
		"menu_bg_tint": Color(0.2, 0.22, 0.23, 1.0),
		"game_board_tint": Color(1.0, 1.0, 1.0, 1.0),
		"veil_color": Color(0.043137, 0.05098, 0.054902, 0.48),
	},
	"parallax_steel": {
		"id": "parallax_steel",
		"name": "Parallax Cold Steel",
		"short_name": "Parallax",
		"subtitle": "Clinical glass, steel navy & crisp telemetry cyan",
		"faction": "parallax",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "",
		"surface_bg": Color("#0f1821"),
		"surface_elevated": Color("#152230"),
		"surface_inset": Color("#0a1118"),
		"surface_tint": Color("#b4d0e6"),
		"primary_btn_tint": Color("#8cd4ec"),
		"secondary_btn_tint": Color("#b0c8de"),
		"accent": Color("#4ec5e0"),
		"accent_hover": Color("#75d8ee"),
		"border": Color("#3d6e8a"),
		"text_primary": Color("#e8f3fa"),
		"text_secondary": Color("#a7c3d6"),
		"text_disabled": Color("#6c8496"),
		"outline": Color("#060b10"),
		"menu_bg_tint": Color(0.14, 0.23, 0.30, 1.0),
		"game_board_tint": Color("#b8d6ea"),
		"veil_color": Color(0.03, 0.07, 0.11, 0.50),
	},
	"strain_moss": {
		"id": "strain_moss",
		"name": "Strain Overgrown Moss",
		"short_name": "Strain",
		"subtitle": "Damp concrete, verdigris copper & olive moss",
		"faction": "strain",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "",
		"surface_bg": Color("#121b15"),
		"surface_elevated": Color("#19261d"),
		"surface_inset": Color("#0b120e"),
		"surface_tint": Color("#bad4be"),
		"primary_btn_tint": Color("#9cd29c"),
		"secondary_btn_tint": Color("#b6c9b6"),
		"accent": Color("#6bb87a"),
		"accent_hover": Color("#88cf95"),
		"border": Color("#446e4e"),
		"text_primary": Color("#eaf2e8"),
		"text_secondary": Color("#aebfac"),
		"text_disabled": Color("#738574"),
		"outline": Color("#070c08"),
		"menu_bg_tint": Color(0.15, 0.24, 0.18, 1.0),
		"game_board_tint": Color("#bdd4bf"),
		"veil_color": Color(0.035, 0.065, 0.045, 0.50),
	},
	"covenant_amethyst": {
		"id": "covenant_amethyst",
		"name": "Covenant Mortuary Amethyst",
		"short_name": "Covenant",
		"subtitle": "Obsidian void, bruised plum & tarnished silver",
		"faction": "covenant",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "",
		"surface_bg": Color("#17121e"),
		"surface_elevated": Color("#211a2b"),
		"surface_inset": Color("#0f0b14"),
		"surface_tint": Color("#d0bee4"),
		"primary_btn_tint": Color("#c8a2e8"),
		"secondary_btn_tint": Color("#c6b8d6"),
		"accent": Color("#a87ad6"),
		"accent_hover": Color("#c098ea"),
		"border": Color("#674c82"),
		"text_primary": Color("#f0eaf7"),
		"text_secondary": Color("#bdb0cc"),
		"text_disabled": Color("#7d708c"),
		"outline": Color("#09060d"),
		"menu_bg_tint": Color(0.20, 0.15, 0.26, 1.0),
		"game_board_tint": Color("#cebce0"),
		"veil_color": Color(0.055, 0.035, 0.08, 0.52),
	},
	"ash_iron": {
		"id": "ash_iron",
		"name": "Ash Scorched Iron",
		"short_name": "Ash",
		"subtitle": "Soot brick, rusted steel & molten crimson ember",
		"faction": "ash",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "",
		"surface_bg": Color("#1c1212"),
		"surface_elevated": Color("#271918"),
		"surface_inset": Color("#120b0b"),
		"surface_tint": Color("#dfb6b0"),
		"primary_btn_tint": Color("#e89486"),
		"secondary_btn_tint": Color("#d2b2ac"),
		"accent": Color("#df6450"),
		"accent_hover": Color("#f0806c"),
		"border": Color("#824239"),
		"text_primary": Color("#f7ece9"),
		"text_secondary": Color("#cbb1ac"),
		"text_disabled": Color("#8c726e"),
		"outline": Color("#0e0707"),
		"menu_bg_tint": Color(0.26, 0.15, 0.14, 1.0),
		"game_board_tint": Color("#deb9b2"),
		"veil_color": Color(0.075, 0.035, 0.03, 0.50),
	},
	"aegis_containment": {
		"id": "aegis_containment",
		"name": "Aegis Containment Amber",
		"short_name": "Aegis",
		"subtitle": "Brutalist concrete, gunmetal & industrial amber",
		"faction": "aegis",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "",
		"surface_bg": Color("#17181b"),
		"surface_elevated": Color("#222327"),
		"surface_inset": Color("#0f1013"),
		"surface_tint": Color("#dcd2bc"),
		"primary_btn_tint": Color("#f0ce78"),
		"secondary_btn_tint": Color("#cbc5b8"),
		"accent": Color("#e6b33d"),
		"accent_hover": Color("#f5c95f"),
		"border": Color("#856b2d"),
		"text_primary": Color("#f5f2e8"),
		"text_secondary": Color("#c4beb0"),
		"text_disabled": Color("#827e73"),
		"outline": Color("#09090b"),
		"menu_bg_tint": Color(0.24, 0.22, 0.18, 1.0),
		"game_board_tint": Color("#dbd3be"),
		"veil_color": Color(0.055, 0.055, 0.045, 0.48),
	},
	"high_contrast": {
		"id": "high_contrast",
		"name": "High-Contrast Accessibility",
		"short_name": "High Contrast",
		"subtitle": "WCAG AAA crisp dark surfaces & high-visibility borders",
		"faction": "accessibility",
		"wcag_target": "AAA",
		"use_flat_high_contrast": true,
		"unlock_sku": "",
		"surface_bg": Color("#080a0c"),
		"surface_elevated": Color("#0e1216"),
		"surface_inset": Color("#040507"),
		"surface_tint": Color(1.0, 1.0, 1.0, 1.0),
		"primary_btn_tint": Color("#ffe066"),
		"secondary_btn_tint": Color("#14191f"),
		"accent": Color("#ffe066"),
		"accent_hover": Color("#fff0a6"),
		"border": Color("#e6eef5"),
		"text_primary": Color("#ffffff"),
		"text_secondary": Color("#dce6f0"),
		"text_disabled": Color("#9aa8b6"),
		"outline": Color("#000000"),
		"menu_bg_tint": Color(0.09, 0.11, 0.13, 1.0),
		"game_board_tint": Color(0.36, 0.39, 0.43, 1.0),
		"veil_color": Color(0.02, 0.025, 0.03, 0.74),
	},
}

const BOARD_BACKDROPS: Dictionary = {
	"theme_matched": {
		"id": "theme_matched",
		"name": "Theme Matched",
		"menu_tint": Color(0.2, 0.22, 0.23, 1.0),
		"board_tint": Color(1.0, 1.0, 1.0, 1.0),
		"veil": Color(0.043137, 0.05098, 0.054902, 0.48),
		"swatch": Color("#2a3036"),
	},
	"slate_vault": {
		"id": "slate_vault",
		"name": "Slate Vault",
		"menu_tint": Color(0.16, 0.20, 0.25, 1.0),
		"board_tint": Color("#9cb2c8"),
		"veil": Color(0.03, 0.05, 0.08, 0.50),
		"swatch": Color("#283645"),
	},
	"brutalist_concrete": {
		"id": "brutalist_concrete",
		"name": "Brutalist Concrete",
		"menu_tint": Color(0.23, 0.23, 0.21, 1.0),
		"board_tint": Color("#c8c4b8"),
		"veil": Color(0.05, 0.05, 0.045, 0.46),
		"swatch": Color("#46453f"),
	},
	"canal_mist": {
		"id": "canal_mist",
		"name": "Canal Mist",
		"menu_tint": Color(0.14, 0.22, 0.19, 1.0),
		"board_tint": Color("#a2c2b4"),
		"veil": Color(0.03, 0.06, 0.05, 0.50),
		"swatch": Color("#243d34"),
	},
	"mortuary_stone": {
		"id": "mortuary_stone",
		"name": "Mortuary Stone",
		"menu_tint": Color(0.19, 0.14, 0.23, 1.0),
		"board_tint": Color("#baa8cc"),
		"veil": Color(0.05, 0.03, 0.07, 0.52),
		"swatch": Color("#382847"),
	},
}

const CARD_BACK_ACCENTS: Dictionary = {
	"theme_matched": {
		"id": "theme_matched",
		"name": "Theme Matched",
		"modulate": Color(1.0, 1.0, 1.0, 1.0),
		"border": Color("#c8a24b"),
	},
	"obsidian_gold": {
		"id": "obsidian_gold",
		"name": "Obsidian Gold",
		"modulate": Color(1.0, 0.98, 0.93, 1.0),
		"border": Color("#c8a24b"),
	},
	"parallax_cyan": {
		"id": "parallax_cyan",
		"name": "Parallax Cyan",
		"modulate": Color(0.86, 0.96, 1.0, 1.0),
		"border": Color("#4ec5e0"),
	},
	"strain_verdigris": {
		"id": "strain_verdigris",
		"name": "Strain Verdigris",
		"modulate": Color(0.88, 1.0, 0.90, 1.0),
		"border": Color("#6bb87a"),
	},
	"covenant_amethyst": {
		"id": "covenant_amethyst",
		"name": "Covenant Amethyst",
		"modulate": Color(0.95, 0.88, 1.0, 1.0),
		"border": Color("#a87ad6"),
	},
	"ash_ember": {
		"id": "ash_ember",
		"name": "Ash Ember",
		"modulate": Color(1.0, 0.88, 0.85, 1.0),
		"border": Color("#df6450"),
	},
}

static var _base_theme: Theme = null
static var _theme_cache: Dictionary = {}
static var _unlocked_skus: Dictionary = {}
static var _custom_themes: Dictionary = {}

static func sanitize_theme_id(theme_id: String) -> String:
	if THEMES.has(theme_id) or _custom_themes.has(theme_id):
		if is_theme_unlocked(theme_id):
			return theme_id
	return DEFAULT_THEME_ID

static func sanitize_backdrop_id(backdrop_id: String) -> String:
	return backdrop_id if BOARD_BACKDROPS.has(backdrop_id) else DEFAULT_BACKDROP_ID

static func sanitize_card_back_id(card_back_id: String) -> String:
	return card_back_id if CARD_BACK_ACCENTS.has(card_back_id) else DEFAULT_CARD_BACK_ID

static func get_theme_ids() -> Array[String]:
	var ids: Array[String] = []
	for tid in THEME_ORDER:
		ids.append(tid)
	for cid in _custom_themes.keys():
		if not ids.has(cid):
			ids.append(str(cid))
	return ids

static func get_palette(theme_id: String) -> Dictionary:
	var tid := sanitize_theme_id(theme_id)
	if _custom_themes.has(tid):
		return _custom_themes[tid]
	return THEMES.get(tid, THEMES[DEFAULT_THEME_ID])

static func get_backdrop_spec(theme_id: String, backdrop_id: String) -> Dictionary:
	var bid := sanitize_backdrop_id(backdrop_id)
	if bid == DEFAULT_BACKDROP_ID:
		var pal := get_palette(theme_id)
		return {
			"id": DEFAULT_BACKDROP_ID,
			"name": "Theme Matched",
			"menu_tint": pal["menu_bg_tint"],
			"board_tint": pal["game_board_tint"],
			"veil": pal["veil_color"],
			"swatch": pal["surface_elevated"],
		}
	return BOARD_BACKDROPS[bid]

static func get_card_back_spec(theme_id: String, card_back_id: String) -> Dictionary:
	var cid := sanitize_card_back_id(card_back_id)
	if cid == DEFAULT_CARD_BACK_ID:
		var pal := get_palette(theme_id)
		var mod := Color.WHITE.lerp(pal["surface_tint"], 0.45)
		mod.a = 1.0
		return {
			"id": DEFAULT_CARD_BACK_ID,
			"name": "Theme Matched",
			"modulate": mod,
			"border": pal["accent"],
		}
	return CARD_BACK_ACCENTS[cid]

static func get_card_back_modulate(theme_id: String, card_back_id: String) -> Color:
	return get_card_back_spec(theme_id, card_back_id)["modulate"]

static func get_theme_swatches(theme_id: String) -> Array[Color]:
	var pal := get_palette(theme_id)
	return [
		pal["surface_bg"],
		pal["accent"],
		pal["border"],
		pal["text_primary"],
	]

# --- Future OMEN-STORE-001 cosmetic unlock hooks ---

static func register_unlocked_sku(sku: String) -> void:
	if not sku.is_empty():
		_unlocked_skus[sku] = true

static func register_custom_theme(theme_id: String, palette: Dictionary) -> void:
	if theme_id.is_empty():
		return
	_custom_themes[theme_id] = palette
	_theme_cache.erase(theme_id)

static func is_theme_unlocked(theme_id: String) -> bool:
	var pal: Dictionary = _custom_themes.get(theme_id, THEMES.get(theme_id, {}))
	if pal.is_empty():
		return false
	var sku := str(pal.get("unlock_sku", ""))
	return sku.is_empty() or _unlocked_skus.has(sku)

# --- WCAG 2.1 contrast calculation ---

static func _linearize_channel(c: float) -> float:
	if c <= 0.04045:
		return c / 12.92
	return pow((c + 0.055) / 1.055, 2.4)

static func relative_luminance(c: Color) -> float:
	return 0.2126 * _linearize_channel(c.r) + 0.7152 * _linearize_channel(c.g) + 0.0722 * _linearize_channel(c.b)

static func contrast_ratio(fg: Color, bg: Color) -> float:
	var l1 := relative_luminance(fg)
	var l2 := relative_luminance(bg)
	var lighter := maxf(l1, l2)
	var darker := minf(l1, l2)
	return (lighter + 0.05) / (darker + 0.05)

static func get_primary_contrast_ratio(theme_id: String) -> float:
	var pal := get_palette(theme_id)
	return contrast_ratio(pal["text_primary"], pal["surface_bg"])

static func meets_wcag_aa(fg: Color, bg: Color) -> bool:
	return contrast_ratio(fg, bg) >= 4.5

static func meets_wcag_aaa(fg: Color, bg: Color) -> bool:
	return contrast_ratio(fg, bg) >= 7.0

# --- Dynamic Theme resource builder ---

static func _get_base_theme() -> Theme:
	if _base_theme == null:
		_base_theme = load(BASE_THEME_PATH) as Theme
	return _base_theme

static func get_theme(theme_id: String) -> Theme:
	var tid := sanitize_theme_id(theme_id)
	if _theme_cache.has(tid) and _theme_cache[tid] is Theme:
		return _theme_cache[tid]
	var built := _build_theme(tid)
	_theme_cache[tid] = built
	return built

static func clear_cache() -> void:
	_theme_cache.clear()

static var _kit_style_cache: Dictionary = {}

const KIT_PANEL_PATHS := {
	"standard": "res://assets/ui/kit/styles/ui_panel_standard.tres",
	"elevated": "res://assets/ui/kit/styles/ui_panel_elevated.tres",
	"inset": "res://assets/ui/kit/styles/ui_panel_inset.tres",
	"modal": "res://assets/ui/kit/styles/ui_panel_modal.tres",
	"alert": "res://assets/ui/kit/styles/ui_panel_dialog_alert.tres",
	"card_slot": "res://assets/ui/kit/styles/ui_panel_card_slot.tres",
	"tooltip": "res://assets/ui/kit/styles/ui_panel_tooltip.tres",
	"popup": "res://assets/ui/kit/styles/ui_panel_popup.tres",
	"highlight": "res://assets/ui/kit/styles/ui_panel_highlight.tres",
	"scrim": "res://assets/ui/kit/styles/ui_panel_scrim.tres",
	"pill_dark": "res://assets/ui/kit/styles/ui_pill_dark.tres",
	"pill_accent": "res://assets/ui/kit/styles/ui_pill_accent.tres",
	"badge_compact": "res://assets/ui/kit/styles/ui_badge_compact.tres",
	"turn_active": "res://assets/ui/kit/styles/ui_badge_turn_active.tres",
	"turn_opponent": "res://assets/ui/kit/styles/ui_badge_turn_opponent.tres",
	"slider_track": "res://assets/ui/kit/styles/ui_slider_track.tres",
	"slider_fill": "res://assets/ui/kit/styles/ui_slider_fill.tres",
	"progress_fill": "res://assets/ui/kit/styles/ui_progress_fill.tres",
}

static func _load_kit_style(path: String) -> StyleBoxTexture:
	if _kit_style_cache.has(path) and _kit_style_cache[path] is StyleBoxTexture:
		return _kit_style_cache[path] as StyleBoxTexture
	var loaded := load(path) as StyleBoxTexture
	if loaded != null:
		_kit_style_cache[path] = loaded
	return loaded

static func make_textured_panel(kind: String = "standard", tint: Color = Color.WHITE,
		pad_x: float = -1.0, pad_y: float = -1.0) -> StyleBoxTexture:
	var path: String = KIT_PANEL_PATHS.get(kind, KIT_PANEL_PATHS["standard"])
	var src := _load_kit_style(path)
	if src == null:
		return StyleBoxTexture.new()
	var dup := src.duplicate() as StyleBoxTexture
	dup.modulate_color = tint
	if pad_x >= 0.0:
		dup.content_margin_left = pad_x
		dup.content_margin_right = pad_x
	if pad_y >= 0.0:
		dup.content_margin_top = pad_y
		dup.content_margin_bottom = pad_y
	return dup

static func make_textured_pill(tint: Color = Color.WHITE,
		pad_x: float = 10.0, pad_y: float = 4.0, accent: bool = false) -> StyleBoxTexture:
	return make_textured_panel("pill_accent" if accent else "pill_dark", tint, pad_x, pad_y)

static func make_textured_button(variant: String = "secondary", state: String = "normal",
		tint: Color = Color.WHITE, pad_x: float = -1.0, pad_y: float = -1.0) -> StyleBoxTexture:
	var v := variant if variant in ["primary", "secondary", "danger", "ghost"] else "secondary"
	var s := state if state in ["normal", "hover", "pressed", "disabled"] else "normal"
	var path := "res://assets/ui/kit/styles/ui_btn_%s_%s.tres" % [v, s]
	var src := _load_kit_style(path)
	if src == null:
		return StyleBoxTexture.new()
	var dup := src.duplicate() as StyleBoxTexture
	dup.modulate_color = tint
	if pad_x >= 0.0:
		dup.content_margin_left = pad_x
		dup.content_margin_right = pad_x
	if pad_y >= 0.0:
		dup.content_margin_top = pad_y
		dup.content_margin_bottom = pad_y
	return dup

static func tint_panel_override(ctrl: Control, tint: Color, fallback_kind: String = "standard") -> void:
	if not is_instance_valid(ctrl):
		return
	var sb := ctrl.get_theme_stylebox("panel")
	if sb is StyleBoxTexture:
		var dup := sb.duplicate() as StyleBoxTexture
		dup.modulate_color = tint
		ctrl.add_theme_stylebox_override("panel", dup)
	else:
		ctrl.add_theme_stylebox_override("panel", make_textured_panel(fallback_kind, tint))

static func _tint_stylebox(src: StyleBox, tint: Color) -> StyleBox:
	if src == null:
		return null
	var dup := src.duplicate() as StyleBox
	if dup is StyleBoxTexture:
		(dup as StyleBoxTexture).modulate_color = tint
	elif dup is StyleBoxFlat:
		(dup as StyleBoxFlat).bg_color = (dup as StyleBoxFlat).bg_color * tint
	return dup

static func _build_theme(theme_id: String) -> Theme:
	var base := _get_base_theme()
	if base == null:
		return Theme.new()
	var pal := get_palette(theme_id)
	if theme_id == DEFAULT_THEME_ID:
		return base

	var t := base.duplicate(false) as Theme
	var use_hc := bool(pal.get("use_flat_high_contrast", false))
	var accent: Color = pal["accent"]
	var accent_hover: Color = pal["accent_hover"]
	var text_primary: Color = pal["text_primary"]
	var text_secondary: Color = pal["text_secondary"]
	var text_disabled: Color = pal["text_disabled"]
	var outline: Color = pal["outline"]

	# Common text & accent colors across controls.
	t.set_color("font_color", "Label", text_primary)
	t.set_color("font_outline_color", "Label", outline)
	t.set_color("default_color", "RichTextLabel", text_primary)
	t.set_color("font_selected_color", "RichTextLabel", text_primary)
	t.set_color("font_color", "TooltipLabel", text_primary)

	for btn_type in ["Button", "OptionButton", "CheckButton"]:
		t.set_color("font_color", btn_type, text_primary)
		t.set_color("font_hover_color", btn_type, Color.WHITE)
		t.set_color("font_focus_color", btn_type, Color.WHITE)
		t.set_color("font_pressed_color", btn_type, text_primary)
		t.set_color("font_disabled_color", btn_type, text_disabled)

	t.set_color("font_color", "PrimaryButton", Color.WHITE if use_hc else text_primary.lightened(0.06))
	t.set_color("font_hover_color", "PrimaryButton", Color.WHITE)
	t.set_color("font_focus_color", "PrimaryButton", Color.WHITE)
	t.set_color("font_pressed_color", "PrimaryButton", text_primary)
	t.set_color("font_disabled_color", "PrimaryButton", text_disabled)

	t.set_color("font_color", "GhostButton", text_secondary)
	t.set_color("font_hover_color", "GhostButton", text_primary)
	t.set_color("font_pressed_color", "GhostButton", text_primary)

	for edit_type in ["LineEdit", "TextEdit"]:
		t.set_color("font_color", edit_type, text_primary)
		t.set_color("font_selected_color", edit_type, Color.WHITE)
		t.set_color("caret_color", edit_type, accent)
		t.set_color("selection_color", edit_type, Color(accent.r, accent.g, accent.b, 0.38))
	t.set_color("font_placeholder_color", "LineEdit", text_disabled)
	t.set_color("font_uneditable_color", "LineEdit", text_secondary)
	t.set_color("font_readonly_color", "TextEdit", text_secondary)

	for tab_type in ["TabBar", "TabContainer"]:
		t.set_color("font_selected_color", tab_type, Color.WHITE if use_hc else text_primary)
		t.set_color("font_hovered_color", tab_type, Color.WHITE)
		t.set_color("font_unselected_color", tab_type, text_secondary)
		t.set_color("font_disabled_color", tab_type, text_disabled)

	t.set_color("font_color", "PopupMenu", text_primary)
	t.set_color("font_hover_color", "PopupMenu", Color.WHITE)
	t.set_color("font_disabled_color", "PopupMenu", text_disabled)

	# Textured Dark Low Fantasy & High-Contrast tinting across all 7 themes.
	var surf_tint: Color = Color(0.58, 0.62, 0.68, 1.0) if use_hc else pal["surface_tint"]
	var pri_tint: Color = accent.lerp(Color.WHITE, 0.18) if use_hc else pal["primary_btn_tint"]
	var sec_tint: Color = Color(0.72, 0.78, 0.86, 1.0) if use_hc else pal["secondary_btn_tint"]
	var pri_hover := pri_tint.lightened(0.14)
	var pri_press := pri_tint.darkened(0.14)
	var sec_hover := sec_tint.lightened(0.14)
	var sec_press := sec_tint.darkened(0.14)

	# Slider & ProgressBar PNG 9-patch textures tinted with theme accent.
	t.set_stylebox("slider", "HSlider", make_textured_panel("slider_track", surf_tint, 0.0, 4.0))
	t.set_stylebox("grabber_area", "HSlider", make_textured_panel("slider_fill", accent, 0.0, 4.0))
	t.set_stylebox("grabber_area_highlight", "HSlider", make_textured_panel("slider_fill", accent_hover, 0.0, 4.0))
	t.set_stylebox("fill", "ProgressBar", make_textured_panel("progress_fill", accent, 0.0, 0.0))

	# PopupMenu PNG 9-patch textures (for OptionButton dropdowns & context menus).
	t.set_stylebox("panel", "PopupMenu", make_textured_panel("popup", surf_tint, 6.0, 6.0))
	t.set_stylebox("hover", "PopupMenu", make_textured_panel("highlight", Color(accent.r, accent.g, accent.b, 0.45), 6.0, 4.0))

	for panel_type in ["Panel", "PanelContainer", "ElevatedPanel", "InsetPanel", "ModalPanel",
			"AlertModalPanel", "CardSlotPanel", "TooltipPanel", "AcceptDialog", "ConfirmationDialog",
			"TabContainer", "StatusPillPanel", "CompactBadgePanel"]:
		if base.has_stylebox("panel", panel_type):
			t.set_stylebox("panel", panel_type, _tint_stylebox(base.get_stylebox("panel", panel_type), surf_tint))

	if base.has_stylebox("panel", "AccentPillPanel"):
		t.set_stylebox("panel", "AccentPillPanel", _tint_stylebox(base.get_stylebox("panel", "AccentPillPanel"), accent))

	if base.has_stylebox("background", "ProgressBar"):
		t.set_stylebox("background", "ProgressBar", _tint_stylebox(base.get_stylebox("background", "ProgressBar"), surf_tint))

	for btn_type in ["Button", "OptionButton"]:
		if base.has_stylebox("normal", "Button"):
			t.set_stylebox("normal", btn_type, _tint_stylebox(base.get_stylebox("normal", "Button"), sec_tint))
		if base.has_stylebox("hover", "Button"):
			t.set_stylebox("hover", btn_type, _tint_stylebox(base.get_stylebox("hover", "Button"), sec_hover))
		if base.has_stylebox("pressed", "Button"):
			t.set_stylebox("pressed", btn_type, _tint_stylebox(base.get_stylebox("pressed", "Button"), sec_press))
		if base.has_stylebox("disabled", "Button"):
			t.set_stylebox("disabled", btn_type, _tint_stylebox(base.get_stylebox("disabled", "Button"), sec_tint.darkened(0.28)))
		if base.has_stylebox("focus", "Button"):
			t.set_stylebox("focus", btn_type, _tint_stylebox(base.get_stylebox("focus", "Button"), accent))

	# PrimaryButton uses the PNG 9-patch primary button textures modulated cleanly by theme palette.
	if base.has_stylebox("normal", "PrimaryButton"):
		t.set_stylebox("normal", "PrimaryButton", _tint_stylebox(base.get_stylebox("normal", "PrimaryButton"), pri_tint))
	if base.has_stylebox("hover", "PrimaryButton"):
		t.set_stylebox("hover", "PrimaryButton", _tint_stylebox(base.get_stylebox("hover", "PrimaryButton"), pri_hover))
	if base.has_stylebox("pressed", "PrimaryButton"):
		t.set_stylebox("pressed", "PrimaryButton", _tint_stylebox(base.get_stylebox("pressed", "PrimaryButton"), pri_press))
	if base.has_stylebox("disabled", "PrimaryButton"):
		t.set_stylebox("disabled", "PrimaryButton", _tint_stylebox(base.get_stylebox("disabled", "PrimaryButton"), surf_tint.darkened(0.25)))
	if base.has_stylebox("focus", "PrimaryButton"):
		t.set_stylebox("focus", "PrimaryButton", _tint_stylebox(base.get_stylebox("focus", "PrimaryButton"), accent_hover))

	for edit_type in ["LineEdit", "TextEdit"]:
		if base.has_stylebox("normal", edit_type):
			t.set_stylebox("normal", edit_type, _tint_stylebox(base.get_stylebox("normal", edit_type), surf_tint))
		if base.has_stylebox("read_only", edit_type):
			t.set_stylebox("read_only", edit_type, _tint_stylebox(base.get_stylebox("read_only", edit_type), surf_tint))
		if base.has_stylebox("focus", edit_type):
			t.set_stylebox("focus", edit_type, _tint_stylebox(base.get_stylebox("focus", edit_type), accent))

	for tab_type in ["TabBar", "TabContainer"]:
		if base.has_stylebox("tab_selected", tab_type):
			t.set_stylebox("tab_selected", tab_type, _tint_stylebox(base.get_stylebox("tab_selected", tab_type), pri_tint))
		if base.has_stylebox("tab_hovered", tab_type):
			t.set_stylebox("tab_hovered", tab_type, _tint_stylebox(base.get_stylebox("tab_hovered", tab_type), sec_hover))
		if base.has_stylebox("tab_unselected", tab_type):
			t.set_stylebox("tab_unselected", tab_type, _tint_stylebox(base.get_stylebox("tab_unselected", tab_type), surf_tint))

	if base.has_stylebox("separator", "HSeparator"):
		t.set_stylebox("separator", "HSeparator", _tint_stylebox(base.get_stylebox("separator", "HSeparator"), accent))
	if base.has_stylebox("separator", "VSeparator"):
		t.set_stylebox("separator", "VSeparator", _tint_stylebox(base.get_stylebox("separator", "VSeparator"), accent))

	return t

# --- Live runtime scene applicator ---

static func apply_to_tree(tree: SceneTree, theme_id: String, backdrop_id: String, card_back_id: String) -> void:
	if tree == null or tree.root == null:
		return
	var active_theme := get_theme(sanitize_theme_id(theme_id))
	for child in tree.root.get_children():
		if child is Control or child is Node2D:
			apply_to_node(child, theme_id, backdrop_id, card_back_id)
		elif child is Window:
			(child as Window).theme = active_theme

static func apply_to_node(root: Node, theme_id: String, backdrop_id: String, card_back_id: String) -> void:
	if not is_instance_valid(root):
		return
	var tid := sanitize_theme_id(theme_id)
	var active_theme := get_theme(tid)
	var pal := get_palette(tid)
	var backdrop := get_backdrop_spec(tid, backdrop_id)
	var card_back := get_card_back_spec(tid, card_back_id)

	if root is Control:
		(root as Control).theme = active_theme

	# Update MainContainer inside GameBoard or other Node2D roots.
	var main_container := root.get_node_or_null("MainContainer") as Control
	if is_instance_valid(main_container):
		main_container.theme = active_theme

	# Update HUD / Overlay layers that may sit outside MainContainer.
	for layer_name in ["BoardHudLayer", "OptionsOverlay", "MenuOptionsOverlay", "LoadingPanel"]:
		var sub := root.find_child(layer_name, true, false)
		if sub is Control:
			(sub as Control).theme = active_theme
		elif sub is CanvasLayer:
			for c in sub.get_children():
				if c is Control:
					(c as Control).theme = active_theme

	# Update themed scene backgrounds & veils.
	var table_bg := root.find_child("TableBG", true, false) as TextureRect
	if is_instance_valid(table_bg):
		table_bg.modulate = backdrop["menu_tint"]

	var bg_veil := root.find_child("BackgroundVeil", true, false) as ColorRect
	if is_instance_valid(bg_veil):
		bg_veil.color = backdrop["veil"]

	var board_bg := root.find_child("BoardBackground", true, false) as TextureRect
	if is_instance_valid(board_bg):
		board_bg.modulate = backdrop["board_tint"]

	# Update panels that have scene-level StyleBox overrides (MenuFrame, OptionsPanel).
	var menu_frame := root.find_child("MenuFrame", true, false) as Panel
	if is_instance_valid(menu_frame):
		if active_theme.has_stylebox("panel", "ElevatedPanel"):
			menu_frame.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ElevatedPanel"))

	var options_panel := root.find_child("OptionsPanel", true, false) as PanelContainer
	if is_instance_valid(options_panel):
		if active_theme.has_stylebox("panel", "ModalPanel"):
			options_panel.add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ModalPanel"))

	# Update GameBoard deck card-back accent tint & selection message / action log panels.
	for deck_name in ["PlayerDeck", "OpponentDeck"]:
		var deck_panel := root.find_child(deck_name, true, false) as Control
		if is_instance_valid(deck_panel):
			deck_panel.self_modulate = card_back["modulate"]

	var surf_tint: Color = pal.get("surface_tint", Color.WHITE)
	var sel_msg := root.find_child("SelectionMessageArea", true, false) as PanelContainer
	if is_instance_valid(sel_msg):
		tint_panel_override(sel_msg, surf_tint.lerp(pal["accent"], 0.16), "popup")

	var action_log_panel := root.find_child("BoardActionLogPanel", true, false) as PanelContainer
	if is_instance_valid(action_log_panel):
		tint_panel_override(action_log_panel, surf_tint, "elevated")

