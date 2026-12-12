extends RefCounted
## Client-side Card Alternate Art & Foiling Variant Catalog, persistence store,
## deck-entry cosmetic codec, and WebGL-safe shader material factory (OMEN-CARD-VARIANTS-001).

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

const DEFAULT_VARIANTS_PATH := "user://card_variants.cfg"
const VARIANT_ART_DIR := "res://assets/card-images/variants/"
const SHADER_DIR := "res://assets/shaders/"

const FOIL_STANDARD := 0
const FOIL_BRUSHED_METAL := 1
const FOIL_PRISM_SHEEN := 2
const FOIL_ETCHED_GOLD := 3
const FOIL_VOID_FOIL := 4

const FOIL_STYLES: Array[Dictionary] = [
	{
		"style": FOIL_STANDARD,
		"code": "STANDARD",
		"label": "Standard",
		"short_label": "Standard",
		"accent": Color("#9BA5AD"),
		"shader": "",
		"description": "Unaltered matte Dark Low Fantasy finish.",
	},
	{
		"style": FOIL_BRUSHED_METAL,
		"code": "BRUSHED_METAL",
		"label": "Brushed Metal",
		"short_label": "Metal",
		"accent": Color("#B8D0E4"),
		"shader": SHADER_DIR + "foil_brushed_metal.gdshader",
		"description": "Machined brushed steel micro-grain with cold specular sweep.",
	},
	{
		"style": FOIL_PRISM_SHEEN,
		"code": "PRISM_SHEEN",
		"label": "Prism Sheen",
		"short_label": "Prism",
		"accent": Color("#7DD8EC"),
		"shader": SHADER_DIR + "foil_prism_sheen.gdshader",
		"description": "Jewel-toned refractive diffraction ribbon and facet glint.",
	},
	{
		"style": FOIL_ETCHED_GOLD,
		"code": "ETCHED_GOLD",
		"label": "Etched Gold",
		"short_label": "Gold",
		"accent": Color("#E2BC62"),
		"shader": SHADER_DIR + "foil_etched_gold.gdshader",
		"description": "Burnished antique gold wash with filigree corner engraving.",
	},
	{
		"style": FOIL_VOID_FOIL,
		"code": "VOID_FOIL",
		"label": "Void Foil",
		"short_label": "Void",
		"accent": Color("#B884F2"),
		"shader": SHADER_DIR + "foil_void_foil.gdshader",
		"description": "Abyssal obsidian-amethyst rift veil with luminous sigil border.",
	},
]

const FLAGSHIP_ART_VARIANTS: Dictionary = {
	"base.OracleofSingularity": [
		{
			"art_variant_id": "alt_01",
			"card_name": "Oracle of Singularity",
			"label": "Singularity Witness (Alt 01)",
			"filename": "Oracle of Singularity__alt_01.png",
			"unlock_sku": "sku_art_base_oracleofsingularity_alt_01",
		}
	],
	"base.ApexPredator": [
		{
			"art_variant_id": "alt_01",
			"card_name": "Apex Predator",
			"label": "Canal Sovereign (Alt 01)",
			"filename": "Apex Predator__alt_01.png",
			"unlock_sku": "sku_art_base_apexpredator_alt_01",
		}
	],
	"base.ExaltedPactkeeper": [
		{
			"art_variant_id": "alt_01",
			"card_name": "Exalted Pactkeeper",
			"label": "Ninth Ledger Chair (Alt 01)",
			"filename": "Exalted Pactkeeper__alt_01.png",
			"unlock_sku": "sku_art_base_pactascendant_alt_01",
		}
	],
	"base.AlchemicalCataclysm": [
		{
			"art_variant_id": "alt_01",
			"card_name": "Alchemical Cataclysm",
			"label": "Overloaded Core (Alt 01)",
			"filename": "Alchemical Cataclysm__alt_01.png",
			"unlock_sku": "sku_art_base_nuclearblast_alt_01",
		}
	],
	"base.DirectorateApexRig": [
		{
			"art_variant_id": "alt_01",
			"card_name": "Directorate Apex Rig",
			"label": "Bastion Sovereign (Alt 01)",
			"filename": "Directorate Apex Rig__alt_01.png",
			"unlock_sku": "sku_art_base_optimalprimo_alt_01",
		}
	],
}

const TRANSFORM_VARIANT_LINKS: Dictionary = {
	"base.ProbabilityEngine": "base.OracleofSingularity",
	"base.AlphaPredator": "base.ApexPredator",
	"base.PactKeeper": "base.ExaltedPactkeeper",
}

static var _settings_path_override := ""
static var _loaded := false
static var _preferences: Dictionary = {} # canonical_card_id -> {"art_variant_id": String, "foil_style": int, "textless": bool, "parallax_enabled": bool}
static var _shader_cache: Dictionary = {} # foil_style int -> Shader
static var _parallax_shader: Shader = null
const PARALLAX_SHADER_PATH := SHADER_DIR + "card_parallax.gdshader"


static func set_settings_path_override(path: String) -> void:
	_settings_path_override = path
	_loaded = false
	_preferences.clear()


static func _active_settings_path() -> String:
	return _settings_path_override if not _settings_path_override.is_empty() else DEFAULT_VARIANTS_PATH


static func is_safe_variant_id(raw_id: String) -> bool:
	var trimmed := raw_id.strip_edges().to_lower()
	if trimmed.is_empty() or trimmed.length() > 48:
		return false
	if trimmed.contains("/") or trimmed.contains("\\") or trimmed.contains("..") or trimmed.contains(";"):
		return false
	for i in range(trimmed.length()):
		var ch := trimmed.unicode_at(i)
		var is_alnum := (ch >= 48 and ch <= 57) or (ch >= 97 and ch <= 122)
		var is_punct := (ch == 95 or ch == 45)
		if i == 0 and not is_alnum:
			return false
		if not is_alnum and not is_punct:
			return false
	return true


static func get_art_variants_for_card(canonical_card_id: String) -> Array:
	if canonical_card_id.is_empty():
		return []
	if FLAGSHIP_ART_VARIANTS.has(canonical_card_id):
		return FLAGSHIP_ART_VARIANTS[canonical_card_id]
	var lower := canonical_card_id.to_lower()
	for cid in FLAGSHIP_ART_VARIANTS.keys():
		if str(cid).to_lower() == lower:
			return FLAGSHIP_ART_VARIANTS[cid]
	return []


static func get_linked_transform_destination_id(source_card_id: String) -> String:
	if TRANSFORM_VARIANT_LINKS.has(source_card_id):
		return str(TRANSFORM_VARIANT_LINKS[source_card_id])
	var lower := source_card_id.to_lower()
	for sid in TRANSFORM_VARIANT_LINKS.keys():
		if str(sid).to_lower() == lower:
			return str(TRANSFORM_VARIANT_LINKS[sid])
	return ""


static func has_any_art_variant_or_transform_variant(canonical_card_id: String) -> bool:
	if not get_art_variants_for_card(canonical_card_id).is_empty():
		return true
	var dest := get_linked_transform_destination_id(canonical_card_id)
	return not dest.is_empty() and not get_art_variants_for_card(dest).is_empty()


static func sanitize_art_variant_id(canonical_card_id: String, raw_variant_id: String) -> String:
	var trimmed := raw_variant_id.strip_edges().to_lower()
	if not is_safe_variant_id(trimmed):
		return ""
	for entry in get_art_variants_for_card(canonical_card_id):
		if str(entry.get("art_variant_id", "")).to_lower() == trimmed:
			return str(entry.get("art_variant_id", ""))
	return ""


static func sanitize_foil_style(raw_value) -> int:
	if raw_value is int:
		return raw_value if (raw_value >= FOIL_STANDARD and raw_value <= FOIL_VOID_FOIL) else FOIL_STANDARD
	var text := str(raw_value).strip_edges().to_upper().replace("-", "_").replace(" ", "_")
	match text:
		"0", "STANDARD", "NONE", "":
			return FOIL_STANDARD
		"1", "BRUSHED_METAL":
			return FOIL_BRUSHED_METAL
		"2", "PRISM_SHEEN":
			return FOIL_PRISM_SHEEN
		"3", "ETCHED_GOLD":
			return FOIL_ETCHED_GOLD
		"4", "VOID_FOIL":
			return FOIL_VOID_FOIL
		_:
			return FOIL_STANDARD


static func sanitize_bool_flag(raw_value, extra_true_a: String = "", extra_true_b: String = "") -> bool:
	if raw_value is bool:
		return raw_value
	if raw_value is int:
		return raw_value != 0
	var text := str(raw_value).strip_edges().to_lower().replace("-", "_")
	if text == "1" or text == "true" or text == "yes" or text == "on":
		return true
	if not extra_true_a.is_empty() and text == extra_true_a:
		return true
	if not extra_true_b.is_empty() and text == extra_true_b:
		return true
	return false


static func foil_info(foil_style: int) -> Dictionary:
	var idx := sanitize_foil_style(foil_style)
	if idx >= 0 and idx < FOIL_STYLES.size():
		return FOIL_STYLES[idx]
	return FOIL_STYLES[0]


static func foil_code(foil_style: int) -> String:
	return str(foil_info(foil_style).get("code", "STANDARD"))


static func foil_label(foil_style: int) -> String:
	return str(foil_info(foil_style).get("label", "Standard"))


static func foil_short_label(foil_style: int) -> String:
	return str(foil_info(foil_style).get("short_label", "Standard"))


static func foil_accent(foil_style: int) -> Color:
	return foil_info(foil_style).get("accent", Color("#9BA5AD"))


static func get_card_art_variant_id(card) -> String:
	if card == null or not card.has_method("get_art_variant_id"):
		return ""
	return str(card.get_art_variant_id()).strip_edges()


static func get_card_foil_style(card) -> int:
	if card == null or not card.has_method("get_foil_style"):
		return FOIL_STANDARD
	return sanitize_foil_style(int(card.get_foil_style()))


static func get_card_textless(card) -> bool:
	if card == null or not card.has_method("get_textless"):
		return false
	return bool(card.get_textless())


static func get_card_parallax_enabled(card) -> bool:
	if card == null or not card.has_method("get_parallax_enabled"):
		return false
	return bool(card.get_parallax_enabled())


static func set_card_cosmetics(card, art_variant_id: String, foil_style: int, textless: bool = false, parallax_enabled: bool = false) -> void:
	if card == null:
		return
	var canonical := CS.canonical_card_key(card)
	var valid_art := sanitize_art_variant_id(canonical, art_variant_id)
	var valid_foil := sanitize_foil_style(foil_style)
	if card.has_method("set_art_variant_id"):
		card.set_art_variant_id(valid_art)
	if card.has_method("set_foil_style"):
		card.set_foil_style(valid_foil)
	if card.has_method("set_textless"):
		card.set_textless(bool(textless))
	if card.has_method("set_parallax_enabled"):
		card.set_parallax_enabled(bool(parallax_enabled))


static func clone_card_with_cosmetics(card, art_variant_id: String, foil_style: int, textless: bool = false, parallax_enabled: bool = false):
	if card == null:
		return null
	var copy = card.get_script().new()
	copy.from_bytes(card.to_bytes())
	set_card_cosmetics(copy, art_variant_id, foil_style, textless, parallax_enabled)
	return copy


static func has_nonstandard_cosmetics(card) -> bool:
	return (not get_card_art_variant_id(card).is_empty()) \
		or (get_card_foil_style(card) != FOIL_STANDARD) \
		or get_card_textless(card) \
		or get_card_parallax_enabled(card)


static func parse_deck_card_token(raw_token: String) -> Dictionary:
	var trimmed := raw_token.strip_edges()
	var pipe := trimmed.find("|")
	if pipe < 0:
		return {
			"card_token": trimmed,
			"art_variant_id": "",
			"foil_style": FOIL_STANDARD,
			"textless": false,
			"parallax_enabled": false,
		}
	var card_part := trimmed.substr(0, pipe).strip_edges()
	var spec_part := trimmed.substr(pipe + 1).strip_edges()
	var parsed_spec := parse_inline_spec(spec_part)
	return {
		"card_token": card_part,
		"art_variant_id": parsed_spec["art_variant_id"],
		"foil_style": parsed_spec["foil_style"],
		"textless": parsed_spec["textless"],
		"parallax_enabled": parsed_spec["parallax_enabled"],
	}


static func parse_inline_spec(spec_part: String) -> Dictionary:
	var trimmed := spec_part.strip_edges()
	var art := ""
	var foil := FOIL_STANDARD
	var textless := false
	var parallax := false
	if trimmed.is_empty():
		return {
			"art_variant_id": "",
			"foil_style": FOIL_STANDARD,
			"textless": false,
			"parallax_enabled": false,
		}
	if trimmed.contains("="):
		for part in trimmed.replace("|", ",").split(",", false):
			var p := part.strip_edges()
			var eq := p.find("=")
			if eq <= 0 or eq >= p.length() - 1:
				continue
			var k := p.substr(0, eq).strip_edges().to_lower()
			var v := p.substr(eq + 1).strip_edges()
			if k == "art" or k == "variant" or k == "art_variant_id":
				art = v
			elif k == "foil" or k == "foil_style":
				foil = sanitize_foil_style(v)
			elif k == "textless" or k == "frame" or k == "card_frame":
				textless = sanitize_bool_flag(v, "textless", "card_frame_textless")
			elif k == "parallax" or k == "parallax_enabled" or k == "depth":
				parallax = sanitize_bool_flag(v, "depth", "parallax_depth")
	else:
		var segs := trimmed.split("|", true)
		if segs.size() == 1:
			var maybe_foil := sanitize_foil_style(segs[0])
			if maybe_foil != FOIL_STANDARD:
				foil = maybe_foil
			else:
				art = segs[0].strip_edges()
		else:
			art = segs[0].strip_edges()
			foil = sanitize_foil_style(segs[1])
	return {
		"art_variant_id": art,
		"foil_style": foil,
		"textless": textless,
		"parallax_enabled": parallax,
	}


static func format_deck_entry(count: int, canonical_key: String, art_variant_id: String = "", foil_style: int = FOIL_STANDARD, textless: bool = false, parallax_enabled: bool = false) -> String:
	var valid_art := sanitize_art_variant_id(canonical_key, art_variant_id)
	var valid_foil := sanitize_foil_style(foil_style)
	var valid_textless := bool(textless)
	var valid_parallax := bool(parallax_enabled)
	if valid_art.is_empty() and valid_foil == FOIL_STANDARD and not valid_textless and not valid_parallax:
		return "%d;%s" % [count, canonical_key]
	var parts: Array[String] = []
	if not valid_art.is_empty():
		parts.append("art=" + valid_art)
	if valid_foil != FOIL_STANDARD:
		parts.append("foil=" + foil_code(valid_foil))
	if valid_textless:
		parts.append("textless=1")
	if valid_parallax:
		parts.append("parallax=1")
	return "%d;%s|%s" % [count, canonical_key, ",".join(parts)]


static func _ensure_loaded() -> void:
	if _loaded:
		return
	_loaded = true
	_preferences.clear()
	var cfg := ConfigFile.new()
	if cfg.load(_active_settings_path()) != OK:
		return
	if not cfg.has_section("variants"):
		return
	for key in cfg.get_section_keys("variants"):
		var raw := str(cfg.get_value("variants", key, ""))
		if raw.is_empty():
			continue
		var parsed := parse_inline_spec(raw)
		var valid_art := sanitize_art_variant_id(key, parsed["art_variant_id"])
		var valid_foil := sanitize_foil_style(parsed["foil_style"])
		var valid_textless := bool(parsed.get("textless", false))
		var valid_parallax := bool(parsed.get("parallax_enabled", false))
		if not valid_art.is_empty() or valid_foil != FOIL_STANDARD or valid_textless or valid_parallax:
			_preferences[key] = {
				"art_variant_id": valid_art,
				"foil_style": valid_foil,
				"textless": valid_textless,
				"parallax_enabled": valid_parallax,
			}


static func get_preference(canonical_card_id: String) -> Dictionary:
	_ensure_loaded()
	if _preferences.has(canonical_card_id):
		var found: Dictionary = (_preferences[canonical_card_id] as Dictionary).duplicate()
		if not found.has("textless"):
			found["textless"] = false
		if not found.has("parallax_enabled"):
			found["parallax_enabled"] = false
		return found
	return {
		"art_variant_id": "",
		"foil_style": FOIL_STANDARD,
		"textless": false,
		"parallax_enabled": false,
	}


static func set_preference(canonical_card_id: String, art_variant_id: String, foil_style: int, persist := true, textless: bool = false, parallax_enabled: bool = false) -> Dictionary:
	_ensure_loaded()
	var valid_art := sanitize_art_variant_id(canonical_card_id, art_variant_id)
	var valid_foil := sanitize_foil_style(foil_style)
	var valid_textless := bool(textless)
	var valid_parallax := bool(parallax_enabled)
	var entry := {
		"art_variant_id": valid_art,
		"foil_style": valid_foil,
		"textless": valid_textless,
		"parallax_enabled": valid_parallax,
	}
	if valid_art.is_empty() and valid_foil == FOIL_STANDARD and not valid_textless and not valid_parallax:
		_preferences.erase(canonical_card_id)
	else:
		_preferences[canonical_card_id] = entry
	if persist:
		save_preferences()
	return entry


static func save_preferences() -> int:
	_ensure_loaded()
	var cfg := ConfigFile.new()
	cfg.load(_active_settings_path())
	if cfg.has_section("variants"):
		cfg.erase_section("variants")
	for cid in _preferences.keys():
		var pref: Dictionary = _preferences[cid]
		var art := str(pref.get("art_variant_id", ""))
		var foil := int(pref.get("foil_style", FOIL_STANDARD))
		var textless := bool(pref.get("textless", false))
		var parallax := bool(pref.get("parallax_enabled", false))
		if art.is_empty() and foil == FOIL_STANDARD and not textless and not parallax:
			continue
		var parts: Array[String] = []
		if not art.is_empty():
			parts.append("art=" + art)
		if foil != FOIL_STANDARD:
			parts.append("foil=" + foil_code(foil))
		if textless:
			parts.append("textless=1")
		if parallax:
			parts.append("parallax=1")
		cfg.set_value("variants", str(cid), ",".join(parts))
	return cfg.save(_active_settings_path())


static func clear_all_preferences(persist := false) -> void:
	_loaded = true
	_preferences.clear()
	if persist:
		save_preferences()


static func apply_saved_preference_to_card(card) -> void:
	if card == null:
		return
	var canonical := CS.canonical_card_key(card)
	var pref := get_preference(canonical)
	var art := str(pref.get("art_variant_id", ""))
	var foil := int(pref.get("foil_style", FOIL_STANDARD))
	var textless := bool(pref.get("textless", false))
	var parallax := bool(pref.get("parallax_enabled", false))
	if not art.is_empty() or foil != FOIL_STANDARD or textless or parallax:
		set_card_cosmetics(card, art, foil, textless, parallax)


static func send_preference_to_server(socket, canonical_card_id: String, art_variant_id: String, foil_style: int, textless: bool = false, parallax_enabled: bool = false) -> int:
	if socket == null or not is_instance_valid(socket) or not socket.has_method("send_message"):
		return ERR_UNAVAILABLE
	var cm = GS.ClientMessages.ClientMessage.new()
	if not cm.has_method("new_setCardVariantPreference"):
		return ERR_UNAVAILABLE
	var req = cm.new_setCardVariantPreference()
	req.set_cardId(canonical_card_id)
	req.set_art_variant_id(sanitize_art_variant_id(canonical_card_id, art_variant_id))
	req.set_foil_style(sanitize_foil_style(foil_style))
	if req.has_method("set_textless"):
		req.set_textless(bool(textless))
	if req.has_method("set_parallax_enabled"):
		req.set_parallax_enabled(bool(parallax_enabled))
	return socket.send_message(cm)


static func load_foil_shader(foil_style: int) -> Shader:
	var style := sanitize_foil_style(foil_style)
	if style == FOIL_STANDARD:
		return null
	if _shader_cache.has(style):
		return _shader_cache[style]
	var shader_path := str(foil_info(style).get("shader", ""))
	if shader_path.is_empty():
		return null
	var shader := load(shader_path) as Shader
	if shader != null:
		_shader_cache[style] = shader
	return shader


static func create_foil_material(foil_style: int, border_only := false, force_reduced_motion := -1) -> ShaderMaterial:
	var shader := load_foil_shader(foil_style)
	if shader == null:
		return null
	var mat := ShaderMaterial.new()
	mat.shader = shader
	var reduced: bool = MotionTokens.is_reduced_motion() if force_reduced_motion < 0 else (force_reduced_motion > 0)
	mat.set_shader_parameter("reduced_motion", 1.0 if reduced else 0.0)
	mat.set_shader_parameter("border_only", 1.0 if border_only else 0.0)
	mat.set_shader_parameter("intensity", 1.0)
	return mat


static func load_parallax_shader() -> Shader:
	if _parallax_shader != null:
		return _parallax_shader
	var shader := load(PARALLAX_SHADER_PATH) as Shader
	if shader != null:
		_parallax_shader = shader
	return shader


static func create_parallax_material(force_reduced_motion := -1) -> ShaderMaterial:
	var shader := load_parallax_shader()
	if shader == null:
		return null
	var mat := ShaderMaterial.new()
	mat.shader = shader
	var reduced: bool = MotionTokens.is_reduced_motion() if force_reduced_motion < 0 else (force_reduced_motion > 0)
	mat.set_shader_parameter("reduced_motion", 1.0 if reduced else 0.0)
	mat.set_shader_parameter("tilt", Vector2.ZERO)
	mat.set_shader_parameter("depth_strength", 0.68)
	mat.set_shader_parameter("specular_intensity", 0.78)
	return mat


static func describe_cosmetic_badge(card) -> String:
	var art := get_card_art_variant_id(card)
	var foil := get_card_foil_style(card)
	var textless := get_card_textless(card)
	var parallax := get_card_parallax_enabled(card)
	var parts: Array[String] = []
	if not art.is_empty():
		parts.append("ALT ART")
	if textless:
		parts.append("TEXTLESS")
	if parallax:
		parts.append("3D PARALLAX")
	if foil != FOIL_STANDARD:
		parts.append(foil_label(foil).to_upper())
	return " · ".join(parts)
