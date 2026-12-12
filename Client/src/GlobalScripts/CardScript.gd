extends Node

# CS autoload: transforms card protobuf data into reusable card scene visuals.
# It resolves bundled/cached art, faction frames, text symbols, stats, and
# edge keyword badges without making game-rule decisions.

const text_icons = {
	"{B}": "res://assets/card-components/Icons/Text/Factions/Parallax_Knowledge.png",
	"{G}": "res://assets/card-components/Icons/Text/Factions/Strain_Nature.png",
	"{P}": "res://assets/card-components/Icons/Text/Factions/Covenant_Death.png",
	"{R}": "res://assets/card-components/Icons/Text/Factions/Ash_Warfare.png",
	"{Y}": "res://assets/card-components/Icons/Text/Factions/Aegis_Order.png",
	"{Use}": "res://assets/card-components/Icons/Text/Combat/Use.png",
	"{A}": "res://assets/card-components/Icons/Combat/Attack.png",
	"{H}": "res://assets/card-components/Icons/Combat/Health.png",
	"{S}": "res://assets/card-components/Icons/Combat/Shield.png",
	"{damage}": "res://assets/card-components/Icons/Combat/Attack.png",
	"{shield}": "res://assets/card-components/Icons/Combat/Shield.png",
	"{0}": "res://assets/card-components/Icons/Text/Colorless/0.png",
	"{1}": "res://assets/card-components/Icons/Text/Colorless/1.png",
	"{2}": "res://assets/card-components/Icons/Text/Colorless/2.png",
	"{3}": "res://assets/card-components/Icons/Text/Colorless/3.png",
	"{4}": "res://assets/card-components/Icons/Text/Colorless/4.png",
	"{5}": "res://assets/card-components/Icons/Text/Colorless/5.png",
	"{6}": "res://assets/card-components/Icons/Text/Colorless/6.png",
	"{7}": "res://assets/card-components/Icons/Text/Colorless/7.png",
	"{8}": "res://assets/card-components/Icons/Text/Colorless/8.png",
	"{9}": "res://assets/card-components/Icons/Text/Colorless/9.png",
	"{10}": "res://assets/card-components/Icons/Text/Colorless/10.png",
	"{11}": "res://assets/card-components/Icons/Text/Colorless/11.png",
	"{12}": "res://assets/card-components/Icons/Text/Colorless/12.png",
	"{13}": "res://assets/card-components/Icons/Text/Colorless/13.png",
	"{14}": "res://assets/card-components/Icons/Text/Colorless/14.png",
	"{15}": "res://assets/card-components/Icons/Text/Colorless/15.png",
	"{16}": "res://assets/card-components/Icons/Text/Colorless/16.png",
	"{17}": "res://assets/card-components/Icons/Text/Colorless/17.png",
	"{18}": "res://assets/card-components/Icons/Text/Colorless/18.png",
	"{19}": "res://assets/card-components/Icons/Text/Colorless/19.png",
	"{20}": "res://assets/card-components/Icons/Text/Colorless/20.png",
	"{X}": "res://assets/card-components/Icons/Text/Colorless/X.png",
}

const CARD_PROPERTY_ICON_DIR = "res://assets/card-components/Icons/"
const DOWNLOADED_ART_ROOT = "user://card-art/"
const KEYWORD_ICON_DIR = CARD_PROPERTY_ICON_DIR + "Keywords/"
const DEPLOYING_ICON_PATH = KEYWORD_ICON_DIR + "deploying.png"
const KEYWORD_ICON_ORDER = [
	"Deadly", "Defender", "FirstStrike", "Trample", "Evasive",
	"Vigilance", "Lifelink", "Reach", "Drain", "Unblockable",
	"Blitz", "Decay", "Regenerate", "Killer", "Adapt", "Harvest",
	"Command", "Mobilize", "Retaliate", "Shrapnel", "Transform",
	"Insight", "Forecast", "Debt",
]
const EDGE_ICON_SIZE = 32.0
const EDGE_ICON_STEP = 34.0
const EDGE_ICON_TOP = 42.0
const STUDIED_ICON_PATH = KEYWORD_ICON_DIR + "studied.png"
const ESSENCE_FRAME_PATH = "res://assets/card-components/Icons/EssenceCost/essence_frame.png"
const CARD_FRAME_DIR = "res://assets/card-components/Borders/"
const NAMEPLATE_DIR = "res://assets/card-components/Nameplates/"
const NAMEPLATE_TYPES = ["Unit", "Action", "Tome", "Asset"]
const NAMEPLATE_FACTIONS = {
	"B": "Parallax", "G": "Strain", "P": "Covenant", "R": "Ash", "Y": "Aegis",
}
const NAMEPLATE_COLOR_ORDER = ["B", "G", "P", "R", "Y"]
const SHOW_CARD_BORDERS := true
const SHOW_CARD_IMAGE_BORDERS := true
const CARD_FRAME_BY_COLOR = NAMEPLATE_FACTIONS
const CARD_FRAME_OPENING_BY_NAME = {
	"Aegis": Rect2(0.061, 0.072, 0.879, 0.873),
	"Ash": Rect2(0.064, 0.096, 0.873, 0.843),
	"Covenant": Rect2(0.062, 0.110, 0.876, 0.790),
	"Factionless": Rect2(0.082, 0.096, 0.837, 0.827),
	"Parallax": Rect2(0.065, 0.081, 0.870, 0.843),
	"Strain": Rect2(0.084, 0.082, 0.831, 0.841),
	"Parallax-Strain": Rect2(0.061, 0.073, 0.855, 0.857),
	"Parallax-Covenant": Rect2(0.061, 0.073, 0.877, 0.842),
	"Parallax-Ash": Rect2(0.061, 0.073, 0.875, 0.875),
	"Parallax-Aegis": Rect2(0.061, 0.073, 0.880, 0.873),
	"Strain-Covenant": Rect2(0.076, 0.074, 0.862, 0.841),
	"Strain-Ash": Rect2(0.076, 0.074, 0.859, 0.873),
	"Strain-Aegis": Rect2(0.076, 0.074, 0.865, 0.871),
	"Covenant-Ash": Rect2(0.061, 0.107, 0.875, 0.840),
	"Covenant-Aegis": Rect2(0.061, 0.107, 0.880, 0.838),
	"Ash-Aegis": Rect2(0.066, 0.095, 0.875, 0.850),
}
const DEFAULT_SQUARE_FOCAL_CROP := Rect2(0.0, 0.06, 1.0, 5.0 / 7.0)
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const FoilOverlayController = preload("res://src/Cards/FoilOverlayController.gd")
const ParallaxController = preload("res://src/Cards/ParallaxController.gd")
var _downloaded_art_textures: Dictionary = {}
var _variant_art_textures: Dictionary = {}
var _printed_stats: Dictionary = {}
var _square_focal_crops: Dictionary = {}
var _missing_art_texture: Texture2D = null
var _essence_frame_texture: Texture2D = null
var _keyword_regex_cache: Dictionary = {}

func _ready():
	# Bundled catalogue may not exist in a clean checkout. The downloader
	# populates GS.preview_catalogue asynchronously from the repository.
	var path := "res://assets/card-data/omen_cards.json"
	if not FileAccess.file_exists(path):
		return
	var file := FileAccess.open(path, FileAccess.READ)
	if file == null:
		return
	var contents := file.get_as_text()
	if contents.strip_edges().is_empty():
		return
	var parser := JSON.new()
	if parser.parse(contents) != OK:
		push_warning("CardScript: bundled card database is invalid; waiting for downloaded catalogue.")
		return
	if parser.data is Dictionary:
		if parser.data.get("cards") is Array:
			_cache_printed_stats(parser.data.cards)
		if parser.data.get("tokenArt") is Dictionary:
			_cache_token_focal_crops(parser.data.tokenArt)

func _cache_printed_stats(cards: Array) -> void:
	for entry in cards:
		if not (entry is Dictionary):
			continue
		var entry_name := str(entry.get("name", ""))
		if entry.get("printedStats") is Dictionary:
			_printed_stats[entry_name] = entry.printedStats
		var crop = entry.get("squareFocalCrop", null)
		if crop is Array and crop.size() == 4:
			var rect := Rect2(float(crop[0]), float(crop[1]), float(crop[2]), float(crop[3]))
			var cid := str(entry.get("id", ""))
			var set_name := cid.get_slice(".", 0).to_lower() if cid.contains(".") else "base"
			_square_focal_crops[set_name + "/" + entry_name] = rect
			if not _square_focal_crops.has(entry_name):
				_square_focal_crops[entry_name] = rect

func _cache_token_focal_crops(token_art: Dictionary) -> void:
	for rel_path in token_art.keys():
		var meta = token_art[rel_path]
		if not (meta is Dictionary):
			continue
		var crop = meta.get("squareFocalCrop", null)
		if crop is Array and crop.size() == 4:
			var rect := Rect2(float(crop[0]), float(crop[1]), float(crop[2]), float(crop[3]))
			var clean_key := str(rel_path).trim_suffix(".png")
			_square_focal_crops[clean_key] = rect
			var base_name := clean_key.get_file()
			if not _square_focal_crops.has("token/" + base_name):
				_square_focal_crops["token/" + base_name] = rect

func get_square_focal_crop(set_name: String, card_name: String) -> Rect2:
	if _square_focal_crops.is_empty() and not GS.preview_catalogue.is_empty():
		_cache_printed_stats(GS.preview_catalogue)
	var key := set_name.strip_edges().to_lower() + "/" + card_name.strip_edges()
	if _square_focal_crops.has(key):
		return _square_focal_crops[key]
	if _square_focal_crops.has(card_name.strip_edges()):
		return _square_focal_crops[card_name.strip_edges()]
	return DEFAULT_SQUARE_FOCAL_CROP

func invalidate_downloaded_art(rel_path: String) -> void:
	var cached_path := DOWNLOADED_ART_ROOT + rel_path
	_downloaded_art_textures.erase(cached_path)

func stat_color(card, stat: String, current: int) -> Color:
	if _printed_stats.is_empty() and not GS.preview_catalogue.is_empty():
		_cache_printed_stats(GS.preview_catalogue)
	var printed: Dictionary = _printed_stats.get(card.get_name(), {})
	if not printed.has(stat):
		return Color.WHITE
	var base: int = int(printed[stat])
	if current > base:
		return Color("#8ee48f")
	if current < base:
		return Color("#ee756f")
	return Color.WHITE

func set_stat_label(label: Label, value: int, card, stat: String) -> void:
	label.text = str(value)
	if not label.has_meta("local_stat_settings"):
		label.label_settings = label.label_settings.duplicate()
		label.set_meta("local_stat_settings", true)
	label.label_settings.font_color = stat_color(card, stat, value)

func _resolve_card_frame_name(card) -> String:
	if card == null:
		return "Factionless"
	var present := {}
	var knowledge_cost = card.get_knowledgeCost()
	if knowledge_cost != null:
		for group in knowledge_cost:
			if group.get_count() > 0:
				var code := str(to_knowledge_string(group.get_knowledge()))
				if not code.is_empty():
					present[code] = true
	if present.is_empty() and _resolve_nameplate_type(card) == "Tome":
		var study_text: String = str(card.get_description()).get_slice("\n", 0)
		for code in NAMEPLATE_COLOR_ORDER:
			if study_text.contains("{" + code + "}"):
				present[code] = true
	var factions: PackedStringArray = []
	for code in NAMEPLATE_COLOR_ORDER:
		if present.has(code) and factions.size() < 2:
			factions.append(CARD_FRAME_BY_COLOR[code])
	if factions.is_empty():
		return "Factionless"
	if factions.size() == 2:
		var hybrid_name := "-".join(factions)
		if CARD_FRAME_OPENING_BY_NAME.has(hybrid_name):
			return hybrid_name
	return factions[0]

func set_card_frame(card_view, card):
	if card_view == null:
		return
	var card_image = card_view.find_child("CardImage") as Control
	if card_image == null:
		return
	var internal = card_view.find_child("InternalContainer") as Control
	if card_view.name == "InternalContainer":
		internal = card_view as Control
	_set_card_border_visibility(internal, SHOW_CARD_BORDERS)
	# Hide CardImage's inner gray panel border when FactionFrame acts as the true outer perimeter.
	_set_card_border_visibility(card_image, SHOW_CARD_BORDERS and not SHOW_CARD_IMAGE_BORDERS)
	card_image.clip_contents = true
	var artwork = card_image.get_node_or_null("Artwork") as Control
	var frame = card_image.get_node_or_null("FactionFrame") as TextureRect
	if frame == null:
		frame = TextureRect.new()
		frame.name = "FactionFrame"
		frame.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		frame.mouse_filter = Control.MOUSE_FILTER_IGNORE
		frame.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		frame.stretch_mode = TextureRect.STRETCH_SCALE
		card_image.add_child(frame)
		var contents = card_image.get_node_or_null("Contents")
		if contents:
			card_image.move_child(frame, contents.get_index())
	if card == null:
		frame.hide()
		if artwork:
			artwork.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		return
	var frame_name := _resolve_card_frame_name(card)
	# Keep artwork full-bleed behind the flush outer faction border so there is zero inset gap.
	if artwork:
		artwork.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	frame.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	frame.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	frame.stretch_mode = TextureRect.STRETCH_SCALE
	frame.texture = load(CARD_FRAME_DIR + frame_name + ".png")
	frame.visible = SHOW_CARD_IMAGE_BORDERS

func _set_card_border_visibility(panel: Control, visible: bool):
	if panel == null:
		return
	var source_style
	if panel.has_meta("source_card_border_style"):
		source_style = panel.get_meta("source_card_border_style")
	else:
		source_style = panel.get_theme_stylebox("panel")
		panel.set_meta("source_card_border_style", source_style)
	if visible:
		panel.add_theme_stylebox_override("panel", source_style)
	else:
		panel.add_theme_stylebox_override("panel", StyleBoxEmpty.new())

func _load_variant_texture(card_name: String, art_variant_id: String) -> Texture2D:
	if not CardVariantCatalog.is_safe_variant_id(art_variant_id):
		return null
	var clean_id := art_variant_id.strip_edges().to_lower()
	var res_path := CardVariantCatalog.VARIANT_ART_DIR + card_name + "__" + clean_id + ".png"
	if ResourceLoader.exists(res_path, "Texture2D"):
		var loaded := load(res_path) as Texture2D
		if loaded != null:
			return loaded
	if _variant_art_textures.has(res_path):
		return _variant_art_textures[res_path]
	if FileAccess.file_exists(res_path):
		var img := Image.new()
		if img.load(ProjectSettings.globalize_path(res_path)) == OK:
			var tex := ImageTexture.create_from_image(img)
			_variant_art_textures[res_path] = tex
			return tex
	var cached_path := DOWNLOADED_ART_ROOT + "variants/" + card_name + "__" + clean_id + ".png"
	if _variant_art_textures.has(cached_path):
		return _variant_art_textures[cached_path]
	if FileAccess.file_exists(cached_path):
		var dl_img := Image.new()
		if dl_img.load(cached_path) == OK:
			var dl_tex := ImageTexture.create_from_image(dl_img)
			_variant_art_textures[cached_path] = dl_tex
			return dl_tex
	return null

func get_card_image(set_name, card_name, art_variant_id: String = ""):
	# Prefer requested alternate art if available, gracefully falling back to standard art.
	if not art_variant_id.is_empty():
		var variant_tex := _load_variant_texture(str(card_name), art_variant_id)
		if variant_tex != null:
			return variant_tex
	var norm_set := str(set_name).strip_edges().to_lower()
	var norm_name := str(card_name).strip_edges()
	# Prefer bundled art; cache decoded downloads for repeated board updates.
	var path := "res://assets/card-images/" + norm_set + "/" + norm_name + ".png"
	if ResourceLoader.exists(path, "Texture2D"):
		return load(path)
	if _downloaded_art_textures.has(path):
		return _downloaded_art_textures[path]
	if FileAccess.file_exists(path):
		var bundled_img := Image.new()
		if bundled_img.load(ProjectSettings.globalize_path(path)) == OK and not bundled_img.is_empty():
			var bundled_tex := ImageTexture.create_from_image(bundled_img)
			_downloaded_art_textures[path] = bundled_tex
			return bundled_tex
	var cached_path := DOWNLOADED_ART_ROOT + norm_set + "/" + norm_name + ".png"
	if _downloaded_art_textures.has(cached_path):
		return _downloaded_art_textures[cached_path]
	if not FileAccess.file_exists(cached_path):
		return null
	var image := Image.new()
	if image.load(cached_path) != OK or image.is_empty():
		return null
	var texture := ImageTexture.create_from_image(image)
	_downloaded_art_textures[cached_path] = texture
	return texture

func get_missing_art_texture() -> Texture2D:
	if _missing_art_texture != null:
		return _missing_art_texture
	var img := Image.create(4, 4, false, Image.FORMAT_RGBA8)
	img.fill(Color.BLACK)
	_missing_art_texture = ImageTexture.create_from_image(img)
	return _missing_art_texture

func get_placeholder_image(_type = "") -> Texture2D:
	return get_missing_art_texture()

func to_knowledge_string(knowledge):
	match knowledge:
		GS.Types.Knowledge.BLUE:
			return "B"
		GS.Types.Knowledge.GREEN:
			return "G"
		GS.Types.Knowledge.RED:
			return "R"
		GS.Types.Knowledge.PURPLE:
			return "P"
		GS.Types.Knowledge.YELLOW:
			return "Y"
	return ""

func to_knowledge_color(knowledge):
	if knowledge:
		match knowledge[0].get_knowledge():
			GS.Types.Knowledge.BLUE:
				return Color.NAVY_BLUE
			GS.Types.Knowledge.GREEN:
				return Color.DARK_GREEN
			GS.Types.Knowledge.RED:
				return Color.DARK_RED
			GS.Types.Knowledge.PURPLE:
				return Color.REBECCA_PURPLE
			GS.Types.Knowledge.YELLOW:
				return Color.DARK_GOLDENROD
	return Color.DIM_GRAY

func to_knowledge_type(knowledge):
	match knowledge:
		"B":
			return GS.Types.Knowledge.BLUE
		"G":
			return GS.Types.Knowledge.GREEN
		"R":
			return GS.Types.Knowledge.RED
		"P":
			return GS.Types.Knowledge.PURPLE
		"Y":
			return GS.Types.Knowledge.YELLOW
	return GS.Types.Knowledge.NONE

func to_knowledge_string_with_count(knowledge):
	var s = ""
	for knw in knowledge:
		for i in knw.get_count():
			s += to_knowledge_string(knw.get_knowledge())
	return s

func to_knowledge_string_no_count(knowledge):
	var s = ""
	for knw in knowledge:
		s += to_knowledge_string(knw.get_knowledge())
	return s

func to_array_string(arr, sep = " "):
	var res = ""
	for s in arr:
		res += str(s) + sep
	return res

func position_in_bounds(size, pos):
		return Vector2(min(max(0, pos.x), 1820-size.x), min(max(0, pos.y), 930-size.y))

func compare_cost_name_cardP(a, b):
	var a_cost = str(a.get_cost()).strip_edges()
	var b_cost = str(b.get_cost()).strip_edges()
	var a_numeric = a_cost.is_valid_int() or a_cost.is_empty()
	var b_numeric = b_cost.is_valid_int() or b_cost.is_empty()
	if a_numeric != b_numeric:
		return a_numeric
	if a_numeric:
		if a_cost.to_int() != b_cost.to_int():
			return a_cost.to_int() < b_cost.to_int()
	else:
		var comparison = a_cost.naturalnocasecmp_to(b_cost)
		if comparison != 0:
			return comparison < 0
	var name_order = a.get_name().naturalnocasecmp_to(b.get_name())
	if name_order != 0:
		return name_order < 0
	return a.get_set().naturalnocasecmp_to(b.get_set()) < 0

func compare_color_cost_name_cardP(a, b):
	var a_c = a.get_knowledgeCost()
	var b_c = b.get_knowledgeCost()
	match to_knowledge_string_no_count(a_c).casecmp_to(to_knowledge_string_no_count(b_c)):
		-1: return true
		0: return compare_cost_name_cardP(a, b)
		1: return false

func change_stylebox_override(field, node, fun):
		var image_box = node.get_theme_stylebox(field).duplicate()
		fun.call(image_box)
		node.add_theme_stylebox_override(field, image_box)

func set_card_art(node, texture, modulate_color=Color.WHITE):
	node.texture = texture
	node.modulate = modulate_color

func set_stylebox_knowledge_color(field, node, color):
	change_stylebox_override(field, node, func(style_box):
		if style_box is StyleBoxTexture:
			style_box.modulate_color = color
		elif style_box is StyleBoxFlat:
			style_box.bg_color = color)

func _resolve_nameplate_type(card) -> String:
	var types = card.get_types()
	for type in NAMEPLATE_TYPES:
		if types.has(type):
			return type
	if types.has("Spell"):
		return "Action"
	for type in types:
		if ResourceLoader.exists(NAMEPLATE_DIR + str(type) + "/Colorless.png", "Texture2D"):
			return str(type)
	return "Asset"

func _is_square_card_view(c) -> bool:
	if c == null:
		return false
	if c is AspectRatioContainer and c.ratio > 0.95:
		return true
	var parent = c.get_parent()
	return parent is AspectRatioContainer and parent.ratio > 0.95

func _apply_square_focal_crop(texture: Texture2D, set_name: String, card_name: String) -> Texture2D:
	if texture == null:
		return null
	var tex_size := texture.get_size()
	if tex_size.x <= 1.0 or tex_size.y <= 1.0:
		return texture
	var norm_rect := get_square_focal_crop(set_name, card_name)
	var px_x := clampf(norm_rect.position.x * tex_size.x, 0.0, maxf(0.0, tex_size.x - 1.0))
	var px_y := clampf(norm_rect.position.y * tex_size.y, 0.0, maxf(0.0, tex_size.y - 1.0))
	var px_w := clampf(norm_rect.size.x * tex_size.x, 1.0, tex_size.x - px_x)
	var px_h := clampf(norm_rect.size.y * tex_size.y, 1.0, tex_size.y - px_y)
	var atlas := AtlasTexture.new()
	atlas.atlas = texture
	atlas.region = Rect2(px_x, px_y, px_w, px_h)
	atlas.filter_clip = true
	return atlas

func load_card_image(c):
	var art_node = c.find_child("Artwork")
	var art_variant_id := CardVariantCatalog.get_card_art_variant_id(c.card)
	var used_variant := ""
	var image: Texture2D = null
	var resolved_set := str(c.card.get_set())
	if not art_variant_id.is_empty():
		image = _load_variant_texture(str(c.card.get_name()), art_variant_id)
		if image != null:
			used_variant = art_variant_id.strip_edges().to_lower()
	if image == null:
		image = get_card_image(resolved_set, c.card.get_name())
	if image == null and resolved_set.strip_edges().to_lower() != "token":
		image = get_card_image("token", c.card.get_name())
		if image != null:
			resolved_set = "token"
	var tint := Color.WHITE
	var is_missing_art := false
	if image == null:
		image = get_missing_art_texture()
		is_missing_art = true
	if not is_missing_art and _is_square_card_view(c):
		image = _apply_square_focal_crop(image, resolved_set, str(c.card.get_name()))
	set_card_art(art_node, image, tint)
	if is_instance_valid(art_node):
		art_node.set_meta("resolved_art_variant_id", used_variant)
		art_node.set_meta("missing_art_fallback", is_missing_art)
		art_node.set_meta("square_focal_cropped", not is_missing_art and _is_square_card_view(c))

func _ensure_foil_node(card_image: Control, node_name: String, is_rim: bool) -> ColorRect:
	var overlay = card_image.get_node_or_null(node_name) as ColorRect
	if overlay != null:
		return overlay
	overlay = ColorRect.new()
	overlay.name = node_name
	overlay.set_script(FoilOverlayController)
	overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	overlay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	overlay.color = Color(1.0, 1.0, 1.0, 1.0)
	if is_rim:
		overlay.z_index = 2
		card_image.add_child(overlay)
	else:
		card_image.add_child(overlay)
		var contents = card_image.get_node_or_null("Contents")
		if contents != null:
			card_image.move_child(overlay, contents.get_index())
	return overlay

func set_card_foil(card_view, card) -> void:
	if card_view == null:
		return
	var card_image = card_view.find_child("CardImage") as Control
	if card_image == null:
		return
	var foil_style := CardVariantCatalog.get_card_foil_style(card) if card != null else CardVariantCatalog.FOIL_STANDARD
	if foil_style == CardVariantCatalog.FOIL_STANDARD:
		var existing_overlay = card_image.get_node_or_null("FoilOverlay")
		if existing_overlay != null:
			existing_overlay.apply_foil(CardVariantCatalog.FOIL_STANDARD, false)
		var existing_rim = card_image.get_node_or_null("FoilRim")
		if existing_rim != null:
			existing_rim.apply_foil(CardVariantCatalog.FOIL_STANDARD, true)
		return
	var foil_overlay := _ensure_foil_node(card_image, "FoilOverlay", false)
	foil_overlay.apply_foil(foil_style, false)
	var foil_rim := _ensure_foil_node(card_image, "FoilRim", true)
	foil_rim.apply_foil(foil_style, true)

func _ensure_parallax_controller(card_image: Control) -> Node:
	var ctrl := card_image.get_node_or_null("ParallaxController")
	if ctrl != null:
		return ctrl
	ctrl = Node.new()
	ctrl.name = "ParallaxController"
	ctrl.set_script(ParallaxController)
	card_image.add_child(ctrl)
	return ctrl

func set_card_parallax(card_view, card) -> void:
	if card_view == null:
		return
	var card_image := card_view.find_child("CardImage") as Control
	if card_image == null:
		return
	var enabled: bool = card != null and CardVariantCatalog.get_card_parallax_enabled(card)
	if not enabled:
		var existing := card_image.get_node_or_null("ParallaxController")
		if existing != null:
			existing.apply_parallax(false)
		return
	var ctrl := _ensure_parallax_controller(card_image)
	ctrl.apply_parallax(true)

func is_textless_hiding_rules_text(card_view, card) -> bool:
	if card_view == null or card == null:
		return false
	if not CardVariantCatalog.get_card_textless(card):
		return false
	if bool(card_view.get_meta("force_show_rules_text", false)):
		return false
	var parent: Node = card_view.get_parent()
	if parent != null and bool(parent.get_meta("force_show_rules_text", false)):
		return false
	if is_instance_valid(O) and bool(O.always_show_rules_text_on_textless):
		return false
	return true

func apply_textless_presentation(card_view, card) -> void:
	if card_view == null or card == null:
		return
	var is_square: bool = _is_square_card_view(card_view)
	var hide_for_textless: bool = is_textless_hiding_rules_text(card_view, card)
	var show_rules_box: bool = (not is_square) and (not hide_for_textless)
	var type_line = card_view.find_child("TypeLine")
	if type_line != null:
		type_line.visible = show_rules_box
	var ability_panel = card_view.find_child("AbilityPanel")
	if ability_panel != null:
		ability_panel.set_visible(show_rules_box)
	if show_rules_box:
		var ability_node = card_view.find_child("Ability")
		if ability_node != null and ability_node.has_method("set_text_custom"):
			ability_node.set_text_custom(_card_text_with_keywords(card), card.get_name())
	card_view.set_meta("textless_active", hide_for_textless)

func set_nameplate(card_view, card):
	var plate = card_view.find_child("Nameplate", true, false) as TextureRect
	if plate == null:
		return
	if card == null:
		plate.hide()
		return
	var plate_type := _resolve_nameplate_type(card)
	var present = {}
	for group in card.get_knowledgeCost():
		if group.get_count() > 0:
			present[to_knowledge_string(group.get_knowledge())] = true
	if plate_type == "Tome":
		# Tomes have no play requirement; their Study symbols name the factions.
		var study_text: String = card.get_description().get_slice("\n", 0)
		for code in NAMEPLATE_COLOR_ORDER:
			if study_text.contains("{" + code + "}"):
				present[code] = true
	var factions: PackedStringArray = []
	for code in NAMEPLATE_COLOR_ORDER:
		if present.has(code) and factions.size() < 2:
			factions.append(NAMEPLATE_FACTIONS[code])
	var variant = "Colorless" if factions.is_empty() else "-".join(factions)
	var path = NAMEPLATE_DIR + plate_type + "/" + variant + ".png"
	if not ResourceLoader.exists(path, "Texture2D"):
		path = NAMEPLATE_DIR + plate_type + "/Colorless.png"
	plate.texture = load(path)
	plate.show()


func set_card_property_icons(card_view, card):
	# The new split keyword fields take priority over the legacy keyword field.
	# Studied badges sit above hand cards; other badges use the edge.
	var card_image = card_view.find_child("CardImage") as Control
	var square = card_view.get_parent() is AspectRatioContainer and card_view.get_parent().ratio > 0.95
	if card_image == null:
		return
	var icon_scale = clampf(card_image.size.x / 200.0, 0.55, 1.5)
	var icon_size = EDGE_ICON_SIZE * icon_scale
	var icon_step = EDGE_ICON_STEP * icon_scale
	var icon_top = EDGE_ICON_TOP * icon_scale
	var icons = []
	var combat = card.get_combat() if card else null
	var ability_keywords: Array = []
	var numbered_values := {}
	if card:
		ability_keywords = card.get_abilityKeywords()
		for keyword in card.get_numberedKeywords():
			if keyword.get_name() != "Research":
				numbered_values[keyword.get_name()] = keyword.get_value()
	if combat:
		var abilities = combat.get_combatAbilities()
		if combat.get_deploying() and not abilities.has("Blitz"):
			icons.append(["Deploying", DEPLOYING_ICON_PATH, 0])
	if card and square:
		for keyword in KEYWORD_ICON_ORDER:
			if ability_keywords.has(keyword) or numbered_values.get(keyword, 0) > 0:
				icons.append([keyword, KEYWORD_ICON_DIR + keyword.to_snake_case() + ".png", numbered_values.get(keyword, 0)])
	var in_hand: bool = card != null and (card.get_Zone() == "Hand" or card_view.find_parent("PlayerHand") != null)
	_set_hand_badge(card_image, "Studied", STUDIED_ICON_PATH,
		in_hand and card.get_studiable() != null and card.get_studiable().get_studied(), icon_size, false)
	var column = card_image.get_node_or_null("CardPropertyIcons") as Control
	if icons.is_empty():
		if column:
			column.hide()
		return
	if column == null:
		column = Control.new()
		column.name = "CardPropertyIcons"
		column.anchor_left = 1.0
		column.anchor_right = 1.0
		column.offset_right = -2.0
		column.mouse_filter = Control.MOUSE_FILTER_IGNORE
		column.z_index = 1
		card_image.add_child(column)
	column.offset_left = -icon_size - 2.0
	column.offset_top = icon_top
	for child in column.get_children():
		column.remove_child(child)
		child.queue_free()
	var max_icons = 3 if square else 4
	var visible_count = mini(icons.size(), max_icons)
	if icons.size() > max_icons:
		visible_count -= 1
	var overflow = icons.size() - visible_count
	for index in range(visible_count):
		var icon = TextureRect.new()
		icon.name = icons[index][0] + "Icon"
		icon.texture = load(icons[index][1])
		icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		icon.position = Vector2(0.0, index * icon_step)
		icon.size = Vector2.ONE * icon_size
		icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
		icon.tooltip_text = icons[index][0]
		column.add_child(icon)
		if int(icons[index][2]) > 0:
			var value_label := Label.new()
			value_label.name = icons[index][0] + "Value"
			value_label.text = str(icons[index][2])
			value_label.position = Vector2(-23.0 * icon_scale, index * icon_step)
			value_label.size = Vector2(20.0 * icon_scale, icon_size)
			value_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			value_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
			value_label.add_theme_font_size_override("font_size", roundi(15 * icon_scale))
			value_label.add_theme_color_override("font_color", Color("#f2e9da"))
			value_label.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.9))
			value_label.add_theme_constant_override("shadow_offset_x", 1)
			value_label.add_theme_constant_override("shadow_offset_y", 1)
			value_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
			column.add_child(value_label)
	if overflow > 0:
		var badge = Panel.new()
		badge.name = "OverflowBadge"
		badge.position = Vector2(0.0, visible_count * icon_step)
		badge.size = Vector2.ONE * icon_size
		badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var tm := preload("res://src/Themes/ThemeManager.gd")
		badge.add_theme_stylebox_override("panel", tm.make_textured_panel("badge_compact", Color.WHITE, 2.0, 2.0))
		var count = Label.new()
		count.text = "+" + str(overflow)
		count.set_anchors_preset(Control.PRESET_FULL_RECT)
		count.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		count.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		count.add_theme_font_size_override("font_size", 16)
		count.mouse_filter = Control.MOUSE_FILTER_IGNORE
		badge.add_child(count)
		column.add_child(badge)
	column.offset_bottom = icon_top + (visible_count + (1 if overflow > 0 else 0) - 1) * icon_step + icon_size
	column.show()

func _set_hand_badge(card_image: Control, name: String, path: String, visible: bool,
		size: float, right: bool, value: int = 0) -> void:
	var badge = card_image.get_node_or_null(name + "HandBadge") as TextureRect
	if not visible:
		if badge:
			badge.hide()
		return
	if badge == null:
		badge = TextureRect.new()
		badge.name = name + "HandBadge"
		badge.texture = load(path)
		badge.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		badge.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
		badge.z_index = 8
		card_image.add_child(badge)
	badge.size = Vector2.ONE * size
	# Left-corner hand badge sits cleanly above the top-left rim, clear of Essence cost & fan overlap.
	badge.position = Vector2(card_image.size.x - size * 0.5 if right else -size * 0.25, -size * 0.72)
	badge.tooltip_text = name + (" " + str(value) if value > 0 else "")
	var number = badge.get_node_or_null("ResearchValue") as Label
	if value > 0:
		if number == null:
			number = Label.new()
			number.name = "ResearchValue"
			number.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
			number.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
			number.mouse_filter = Control.MOUSE_FILTER_IGNORE
			badge.add_child(number)
		number.text = str(value)
		number.position = Vector2(-size * 0.8, 0.0)
		number.size = Vector2(size * 0.75, size)
		number.add_theme_font_size_override("font_size", roundi(size * 0.65))
		number.add_theme_color_override("font_color", Color.WHITE)
		number.show()
	elif number:
		number.hide()
	badge.show()


func _description_mentions_keyword(description: String, display_name: String) -> bool:
	if description.is_empty() or display_name.is_empty():
		return false
	var key := display_name.to_lower()
	var regex := _keyword_regex_cache.get(key) as RegEx
	if regex == null:
		regex = RegEx.new()
		var escaped := key.replace("\\", "\\\\").replace(".", "\\.").replace("+", "\\+").replace("*", "\\*").replace("?", "\\?").replace("(", "\\(").replace(")", "\\)")
		regex.compile("(?i)\\b" + escaped + "\\b")
		_keyword_regex_cache[key] = regex
	return regex.search(description) != null


func _card_text_with_keywords(card) -> String:
	var desc := str(card.get_description())
	var keywords := PackedStringArray()
	for name in card.get_abilityKeywords():
		if name == "Research":
			continue
		var display_name: String = name.to_snake_case().replace("_", " ").capitalize()
		if _description_mentions_keyword(desc, display_name):
			continue
		keywords.append(display_name)
	for keyword in card.get_numberedKeywords():
		if keyword.get_name() == "Research":
			continue
		if keyword.get_value() > 0:
			var display_name: String = keyword.get_name().to_snake_case().replace("_", " ").capitalize()
			if _description_mentions_keyword(desc, display_name):
				continue
			keywords.append("%s %d" % [display_name, keyword.get_value()])
	if keywords.is_empty():
		return desc
	return ", ".join(keywords) + ("\n" + desc if not desc.is_empty() else "")


func _format_card_type_line(card) -> String:
	var is_fast := false
	var subtypes := PackedStringArray()
	var types := PackedStringArray()
	for raw_st in card.get_subtypes():
		var st := str(raw_st).strip_edges()
		if st.is_empty() or st == "Ritual":
			continue
		if st == "Cantrip" or st == "Fast":
			is_fast = true
			continue
		if not subtypes.has(st):
			subtypes.append(st)
	for raw_t in card.get_types():
		var t := str(raw_t).strip_edges()
		if t.is_empty():
			continue
		if t == "Fast":
			is_fast = true
			continue
		if t == "Spell":
			t = "Action"
		if not types.has(t):
			types.append(t)
	var parts := PackedStringArray()
	if is_fast:
		parts.append("Fast")
	for st in subtypes:
		parts.append(st)
	for t in types:
		parts.append(t)
	return " ".join(parts)


func _set_type_line_background(card_view, card) -> void:
	var background = card_view.find_child("TypeLine", true, false) as TextureRect
	if background == null:
		return
	var plate_type := _resolve_nameplate_type(card)
	var path := NAMEPLATE_DIR + plate_type + "/Colorless.png"
	background.texture = load(path) if ResourceLoader.exists(path, "Texture2D") else null


func setup_card(n, card=null):
	# Configure one scene from a card snapshot, or show its back for hidden cards.
	CS.set_card_frame(n, card)
	CS.set_nameplate(n, card)
	CS.set_card_foil(n, card)
	CS.set_card_parallax(n, card)
	if card:
		n.card = card
		n.find_child("Contents").show()
		var face_art = n.find_child("Artwork")
		if face_art is CanvasItem:
			(face_art as CanvasItem).modulate = Color.WHITE
		CS.load_card_image(n)
		n.find_child("CostArea").update(card.get_cost(), card.get_knowledgeCost())
		n.find_child("Name").set_text(card.get_name())
		var type_label: Label = n.find_child("TypeLineLabel")
		type_label.text = _format_card_type_line(card)
		var type_background: TextureRect = n.find_child("TypeLine")
		# Fill the available card width; keep the background only as tall as
		# the bold type text plus a small vertical inset.
		var type_font: Font = type_label.get_theme_font("font")
		var type_font_size: int = type_label.get_theme_font_size("font_size")
		var text_height := type_font.get_height(type_font_size)
		type_background.custom_minimum_size = Vector2(0.0, ceilf(text_height) + 2.0)
		_set_type_line_background(n, card)
		n.find_child("CardImage").refresh_title()
		n.find_child("DepletePanel").hide()
		var combat = card.get_combat()
		if combat and card.get_types().has("Unit"):
			n.find_child("Stats").set_visible(true)
			set_stat_label(n.find_child("Attack"), combat.get_attack(), card, "attack")
			var printed_shield: int = int(_printed_stats.get(card.get_name(), {}).get("shield", 0))
			var show_shield: bool = combat.get_shield() != 0 or printed_shield > 0
			n.find_child("ShieldContainer").set_visible(show_shield)
			n.find_child("Shield").set_visible(show_shield)
			if show_shield:
				set_stat_label(n.find_child("Shield"), combat.get_shield(), card, "shield")
			set_stat_label(n.find_child("Health"), combat.get_health(), card, "health")
		else:
			n.find_child("Stats").set_visible(false)
		set_card_property_icons(n, card)
		apply_textless_presentation(n, card)
	else:
		var art_node = n.find_child("Artwork")
		CS.set_card_art(art_node, GS.get_card_back_texture(O.card_back_accent_id, O.theme_id))
		if art_node is CanvasItem:
			(art_node as CanvasItem).modulate = O.get_card_back_modulate()
		if is_instance_valid(art_node):
			art_node.set_meta("resolved_art_variant_id", "")
		n.find_child("Contents").set_visible(false)
		n.set_meta("textless_active", false)
		set_card_property_icons(n, null)

var _canonical_id_by_name := {}
var _canonical_id_by_bare_name := {}
var _canonical_id_loaded := false

func sanitize_card_name(name) -> String:
	return str(name).replace(" ","").replace(".","").replace("-","").replace("'","")

func _ensure_canonical_card_ids() -> void:
	if _canonical_id_loaded:
		return
	_canonical_id_loaded = true
	var catalogue: Array = GS.preview_catalogue
	if catalogue.is_empty() and FileAccess.file_exists("res://assets/card-data/omen_cards.json"):
		var data = JSON.parse_string(FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json"))
		if data is Dictionary and data.get("cards") is Array:
			catalogue = data.cards
	for entry in catalogue:
		if not entry is Dictionary:
			continue
		var cid := str(entry.get("id", "")).strip_edges()
		var cname := str(entry.get("name", "")).strip_edges()
		if cid.contains(".") and not cname.is_empty():
			var set_name := cid.get_slice(".", 0).to_lower()
			var norm_name: String = sanitize_card_name(cname).to_lower()
			_canonical_id_by_name[set_name + "." + norm_name] = cid
			var norm_id: String = sanitize_card_name(cid.get_slice(".", 1)).to_lower()
			_canonical_id_by_name[set_name + "." + norm_id] = cid
			if not _canonical_id_by_bare_name.has(norm_name):
				_canonical_id_by_bare_name[norm_name] = cid
			if not _canonical_id_by_bare_name.has(norm_id):
				_canonical_id_by_bare_name[norm_id] = cid
			if set_name != "base":
				if not _canonical_id_by_name.has("base." + norm_name):
					_canonical_id_by_name["base." + norm_name] = cid
				if not _canonical_id_by_name.has("base." + norm_id):
					_canonical_id_by_name["base." + norm_id] = cid

func canonical_card_key_from_parts(set_name: String, card_name: String) -> String:
	_ensure_canonical_card_ids()
	var norm_key: String = set_name.to_lower() + "." + sanitize_card_name(card_name).to_lower()
	if _canonical_id_by_name.has(norm_key):
		return _canonical_id_by_name[norm_key]
	return set_name + "." + sanitize_card_name(card_name)

func resolve_card_key_by_name(raw_name: String) -> String:
	_ensure_canonical_card_ids()
	var trimmed := raw_name.strip_edges()
	if trimmed.is_empty():
		return ""
	var dot := trimmed.find(".")
	if dot > 0 and dot < trimmed.length() - 1:
		var set_part := trimmed.substr(0, dot).strip_edges()
		var card_part := trimmed.substr(dot + 1).strip_edges()
		var norm_key := set_part.to_lower() + "." + sanitize_card_name(card_part).to_lower()
		if _canonical_id_by_name.has(norm_key):
			return _canonical_id_by_name[norm_key]
		return canonical_card_key_from_parts(set_part, card_part)
	var bare := sanitize_card_name(trimmed).to_lower()
	return str(_canonical_id_by_bare_name.get(bare, ""))

func canonical_card_key(card) -> String:
	return canonical_card_key_from_parts(card.get_set(), card.get_name())

func read_deck_file(path):
	var file = FileAccess.open(path, FileAccess.READ)
	if file == null:
		return {"error": "Could not open deck: " + error_string(FileAccess.get_open_error())}
	var deck_name = file.get_line().strip_edges()
	if deck_name.is_empty():
		file.close()
		return {"error": "The deck must have a name on the first line."}
	var entries = []
	var lines = []
	var counts = {}
	var line_number = 1
	while not file.eof_reached():
		var line = file.get_line().strip_edges()
		line_number += 1
		if line.is_empty():
			continue
		var separator = line.find(";")
		var count_text = line.substr(0, separator)
		if separator <= 0 or not count_text.is_valid_int():
			file.close()
			return {"error": "Invalid deck entry on line %d." % line_number}
		var raw_token = line.substr(separator + 1)
		var parsed_token = CardVariantCatalog.parse_deck_card_token(raw_token)
		var card_token: String = str(parsed_token["card_token"])
		var dot = card_token.find(".")
		if dot <= 0 or dot >= card_token.length() - 1:
			file.close()
			return {"error": "Invalid deck entry on line %d." % line_number}
		var count = count_text.to_int()
		var raw_set_name = card_token.substr(0, dot)
		var raw_card_name = card_token.substr(dot + 1)
		var resolved_key = canonical_card_key_from_parts(raw_set_name, raw_card_name)
		var resolved_dot = resolved_key.find(".")
		var set_name = resolved_key.substr(0, resolved_dot) if resolved_dot > 0 else raw_set_name
		var card_name = resolved_key.substr(resolved_dot + 1) if resolved_dot > 0 else raw_card_name
		var key = set_name + "." + card_name
		counts[key] = counts.get(key, 0) + count
		if count < 1 or counts[key] > 3:
			file.close()
			return {"error": "Deck entries must contain one to three copies per card (line %d)." % line_number}
		var valid_art := CardVariantCatalog.sanitize_art_variant_id(key, str(parsed_token["art_variant_id"]))
		var valid_foil := CardVariantCatalog.sanitize_foil_style(parsed_token["foil_style"])
		var valid_textless := bool(parsed_token.get("textless", false))
		var valid_parallax := bool(parsed_token.get("parallax_enabled", false))
		entries.append({
			"count": count,
			"set": set_name,
			"card": card_name,
			"art_variant_id": valid_art,
			"foil_style": valid_foil,
			"textless": valid_textless,
			"parallax_enabled": valid_parallax,
		})
		lines.append(CardVariantCatalog.format_deck_entry(count, key, valid_art, valid_foil, valid_textless, valid_parallax))
	file.close()
	return {"name": deck_name, "entries": entries, "lines": lines}

func show_error(message):
	if not is_inside_tree() or get_tree().current_scene == null:
		return
	var dialog = AcceptDialog.new()
	dialog.title = "Unable to complete action"
	dialog.dialog_text = message
	dialog.exclusive = false
	get_tree().current_scene.add_child(dialog)
	dialog.confirmed.connect(dialog.queue_free)
	dialog.canceled.connect(dialog.queue_free)
	dialog.call_deferred("popup_centered")

const ESSENCE_COST_FONT = preload("res://assets/fonts/BarlowCondensed-Bold.ttf")

func set_cost_texture(background: TextureRect, cost):
	# Prefer the supplied numbered artwork, including in editor checkouts where
	# Godot has not yet generated the imported Texture2D resource.
	if not is_instance_valid(background):
		return
	var old_label = background.find_child("Cost")
	if old_label:
		old_label.hide()
	var raw_value := str(cost).strip_edges() if cost != null else ""
	# The protobuf cost field is a string; normalize its numeric value before
	# selecting the numbered texture (e.g. "02" must use 2.png).
	var value := str(int(raw_value)) if raw_value.is_valid_int() else raw_value
	var fallback := background.get_node_or_null("CostFallback") as Label
	var badge := background.get_node_or_null("EssenceCostBadge") as Panel
	if value.is_empty():
		background.texture = null
		if fallback:
			fallback.hide()
		if badge:
			badge.hide()
		background.hide()
		return
	var paths = [
		"res://assets/card-components/Icons/EssenceCost/" + value + ".png",
		"res://assets/card-components/Icons/Numbers/Colorless/" + value + ".png"
	]
	var texture: Texture2D = null
	for path in paths:
		if ResourceLoader.exists(path, "Texture2D"):
			texture = load(path) as Texture2D
		if texture == null and FileAccess.file_exists(path):
			var image := Image.new()
			if image.load(path) == OK:
				texture = ImageTexture.create_from_image(image)
		if texture != null:
			break
	background.texture = texture
	background.self_modulate = Color(1.0, 1.0, 1.0, 0.0)
	background.show()
	if fallback:
		fallback.hide()
	_apply_essence_cost_badge(background, value)
	if texture == null:
		push_warning("Missing card cost texture for Essence " + value)

func _get_essence_frame_texture() -> Texture2D:
	if _essence_frame_texture != null:
		return _essence_frame_texture
	if ResourceLoader.exists(ESSENCE_FRAME_PATH, "Texture2D"):
		_essence_frame_texture = load(ESSENCE_FRAME_PATH) as Texture2D
	if _essence_frame_texture == null and FileAccess.file_exists(ESSENCE_FRAME_PATH):
		var img := Image.new()
		if img.load(ProjectSettings.globalize_path(ESSENCE_FRAME_PATH)) == OK and not img.is_empty():
			_essence_frame_texture = ImageTexture.create_from_image(img)
	return _essence_frame_texture

func _apply_essence_cost_badge(background: TextureRect, value: String) -> void:
	var badge := background.get_node_or_null("EssenceCostBadge") as Panel
	if badge == null:
		badge = Panel.new()
		badge.name = "EssenceCostBadge"
		badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
		badge.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		var frame_tex := _get_essence_frame_texture()
		if frame_tex != null:
			var tex_style := StyleBoxTexture.new()
			tex_style.texture = frame_tex
			badge.add_theme_stylebox_override("panel", tex_style)
		else:
			var style := StyleBoxFlat.new()
			style.bg_color = Color(0.055, 0.062, 0.072, 0.96)
			style.border_color = Color("#A89878")
			style.set_border_width_all(2)
			style.set_corner_radius_all(999)
			style.shadow_color = Color(0.0, 0.0, 0.0, 0.72)
			style.shadow_size = 3
			style.shadow_offset = Vector2(0, 1)
			badge.add_theme_stylebox_override("panel", style)
		var lbl := Label.new()
		lbl.name = "EssenceValueLabel"
		lbl.set_meta("essence_cost_badge_label", true)
		lbl.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		lbl.offset_top = -1.0
		lbl.offset_bottom = 1.0
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lbl.clip_text = false
		lbl.add_theme_font_override("font", ESSENCE_COST_FONT)
		lbl.add_theme_color_override("font_color", Color("#FFFDF7"))
		lbl.add_theme_color_override("font_outline_color", Color(0.01, 0.012, 0.016, 1.0))
		lbl.add_theme_color_override("font_shadow_color", Color(0.0, 0.0, 0.0, 0.92))
		lbl.add_theme_constant_override("shadow_offset_x", 0)
		lbl.add_theme_constant_override("shadow_offset_y", 2)
		badge.add_child(lbl)
		background.add_child(badge)
		if not background.resized.is_connected(update_essence_badge_typography.bind(background)):
			background.resized.connect(update_essence_badge_typography.bind(background))
	var value_label := badge.get_node_or_null("EssenceValueLabel") as Label
	if is_instance_valid(value_label):
		value_label.text = value
	badge.show()
	update_essence_badge_typography(background)

func update_essence_badge_typography(background: TextureRect) -> void:
	if not is_instance_valid(background):
		return
	var badge := background.get_node_or_null("EssenceCostBadge") as Panel
	if not is_instance_valid(badge):
		return
	var value_label := badge.get_node_or_null("EssenceValueLabel") as Label
	if not is_instance_valid(value_label):
		return
	var cur_size := background.size
	if cur_size.x < background.custom_minimum_size.x or cur_size.y < background.custom_minimum_size.y:
		cur_size = Vector2(
			maxf(cur_size.x, background.custom_minimum_size.x),
			maxf(cur_size.y, background.custom_minimum_size.y))
	var dim := minf(cur_size.x, cur_size.y)
	if dim <= 1.0:
		dim = 36.0
	var diameter := roundf(dim * 0.98)
	badge.set_anchors_preset(Control.PRESET_TOP_LEFT)
	badge.size = Vector2(diameter, diameter)
	badge.position = (cur_size - badge.size) * 0.5
	var multi_char := value_label.text.length() >= 2
	var ratio := 0.50 if multi_char else 0.66
	var font_size := maxi(13 if multi_char else 16, roundi(dim * ratio))
	value_label.add_theme_font_size_override("font_size", font_size)
	value_label.add_theme_constant_override("outline_size", clampi(roundi(float(font_size) * 0.16), 2, 5))
	var style := badge.get_theme_stylebox("panel") as StyleBoxFlat
	if style != null:
		style.set_border_width_all(clampi(roundi(dim * 0.055), 1, 3))
