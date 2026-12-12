extends PanelContainer

const ELEVATED_STYLE: StyleBox = preload("res://assets/ui/kit/styles/ui_panel_elevated.tres")
const NAV_FONT: Font = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")

const META_RANK_SUMMARY := "player_rank_summary"
const META_LAST_RANK_UPDATE := "last_rank_update"

const TIER_COLORS := {
	"Initiate": Color(0.67, 0.71, 0.76, 1.0),
	"Operative": Color(0.42, 0.74, 0.68, 1.0),
	"Analyst": Color(0.39, 0.65, 0.90, 1.0),
	"Warden": Color(0.70, 0.56, 0.88, 1.0),
	"Arbiter": Color(0.86, 0.68, 0.36, 1.0),
	"Sovereign": Color(0.92, 0.52, 0.32, 1.0),
	"Apex": Color(0.98, 0.82, 0.40, 1.0),
}

const TIER_EMBLEM_PATHS := {
	"Initiate": "res://assets/ui/ranks/rank_initiate.png",
	"Operative": "res://assets/ui/ranks/rank_operative.png",
	"Analyst": "res://assets/ui/ranks/rank_analyst.png",
	"Warden": "res://assets/ui/ranks/rank_warden.png",
	"Arbiter": "res://assets/ui/ranks/rank_arbiter.png",
	"Sovereign": "res://assets/ui/ranks/rank_sovereign.png",
	"Apex": "res://assets/ui/ranks/rank_apex.png",
}

var _constructed_tier_label: Label
var _constructed_meta_label: Label
var _constructed_swatch: ColorRect
var _constructed_emblem: TextureRect
var _draft_tier_label: Label
var _draft_meta_label: Label
var _draft_swatch: ColorRect
var _draft_emblem: TextureRect

func _init() -> void:
	name = "RankBadgePanel"
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	custom_minimum_size = Vector2(348, 136)
	add_theme_stylebox_override("panel", ELEVATED_STYLE)
	_build_ui()

func _ready() -> void:
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	refresh_from_state()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var active_theme := O.get_active_theme()
	if active_theme.has_stylebox("panel", "ElevatedPanel"):
		add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "ElevatedPanel"))
	var pal := O.get_active_palette()
	var hdr := find_child("RankHeader", true, false) as Label
	if is_instance_valid(hdr):
		hdr.add_theme_color_override("font_color", pal.get("accent", Color(0.84, 0.72, 0.48, 1.0)))

func _build_ui() -> void:
	var margin := MarginContainer.new()
	margin.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margin.add_theme_constant_override("margin_left", 16)
	margin.add_theme_constant_override("margin_right", 16)
	margin.add_theme_constant_override("margin_top", 10)
	margin.add_theme_constant_override("margin_bottom", 10)
	add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.mouse_filter = Control.MOUSE_FILTER_IGNORE
	vbox.add_theme_constant_override("separation", 6)
	margin.add_child(vbox)

	var header := Label.new()
	header.name = "RankHeader"
	header.text = "COMPETITIVE STANDING"
	header.add_theme_font_override("font", NAV_FONT)
	header.add_theme_font_size_override("font_size", 14)
	header.add_theme_color_override("font_color", Color(0.84, 0.72, 0.48, 1.0))
	vbox.add_child(header)

	var c_row := _make_ladder_row("ConstructedRow", "CONSTRUCTED")
	_constructed_swatch = c_row["swatch"]
	_constructed_emblem = c_row["emblem"]
	_constructed_tier_label = c_row["tier"]
	_constructed_meta_label = c_row["meta"]
	vbox.add_child(c_row["node"])

	var sep := ColorRect.new()
	sep.custom_minimum_size = Vector2(0, 1)
	sep.color = Color(0.55, 0.47, 0.34, 0.35)
	sep.mouse_filter = Control.MOUSE_FILTER_IGNORE
	vbox.add_child(sep)

	var d_row := _make_ladder_row("DraftRow", "DRAFT")
	_draft_swatch = d_row["swatch"]
	_draft_emblem = d_row["emblem"]
	_draft_tier_label = d_row["tier"]
	_draft_meta_label = d_row["meta"]
	vbox.add_child(d_row["node"])

func _make_ladder_row(row_name: String, ladder_title: String) -> Dictionary:
	var row := HBoxContainer.new()
	row.name = row_name
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.add_theme_constant_override("separation", 10)

	var swatch := ColorRect.new()
	swatch.name = "TierAccent"
	swatch.custom_minimum_size = Vector2(5, 38)
	swatch.color = TIER_COLORS["Initiate"]
	swatch.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.add_child(swatch)

	var emblem := TextureRect.new()
	emblem.name = "TierEmblem"
	emblem.custom_minimum_size = Vector2(38, 38)
	emblem.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	emblem.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	emblem.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	emblem.mouse_filter = Control.MOUSE_FILTER_IGNORE
	emblem.texture = tier_emblem_texture("Initiate")
	row.add_child(emblem)

	var text_col := VBoxContainer.new()
	text_col.mouse_filter = Control.MOUSE_FILTER_IGNORE
	text_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	text_col.add_theme_constant_override("separation", 0)
	row.add_child(text_col)

	var top_line := HBoxContainer.new()
	top_line.mouse_filter = Control.MOUSE_FILTER_IGNORE
	text_col.add_child(top_line)

	var title := Label.new()
	title.text = ladder_title
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title.add_theme_font_override("font", NAV_FONT)
	title.add_theme_font_size_override("font_size", 14)
	title.add_theme_color_override("font_color", Color(0.75, 0.74, 0.71, 1.0))
	top_line.add_child(title)

	var tier_label := Label.new()
	tier_label.name = "TierLabel"
	tier_label.text = "INITIATE I"
	tier_label.add_theme_font_override("font", NAV_FONT)
	tier_label.add_theme_font_size_override("font_size", 17)
	tier_label.add_theme_color_override("font_color", TIER_COLORS["Initiate"])
	top_line.add_child(tier_label)

	var meta_label := Label.new()
	meta_label.name = "MetaLabel"
	meta_label.text = "1200 MMR  ·  0W-0L  ·  Provisional"
	meta_label.add_theme_font_size_override("font_size", 13)
	meta_label.add_theme_color_override("font_color", Color(0.86, 0.84, 0.80, 0.9))
	text_col.add_child(meta_label)

	return {
		"node": row,
		"swatch": swatch,
		"emblem": emblem,
		"tier": tier_label,
		"meta": meta_label,
	}

func refresh_from_state() -> void:
	var summary := get_stored_summary()
	apply_rank_summary(summary.get("constructed", default_rank_dict()), summary.get("draft", default_rank_dict()))

func apply_rank_summary(constructed: Dictionary, draft: Dictionary) -> void:
	_apply_row(_constructed_swatch, _constructed_emblem, _constructed_tier_label, _constructed_meta_label, constructed)
	_apply_row(_draft_swatch, _draft_emblem, _draft_tier_label, _draft_meta_label, draft)

func apply_login_response(login_response) -> void:
	store_from_login_response(login_response)
	refresh_from_state()

func _apply_row(swatch: ColorRect, emblem: TextureRect, tier_label: Label, meta_label: Label, info: Dictionary) -> void:
	var tier := str(info.get("tier", "Initiate"))
	var division := str(info.get("division", "I"))
	var rating := int(info.get("rating", 1200))
	var wins := int(info.get("wins", 0))
	var losses := int(info.get("losses", 0))
	var provisional := bool(info.get("provisional", (wins + losses) < 10))
	var color := tier_color(tier)

	swatch.color = color
	if is_instance_valid(emblem):
		emblem.texture = tier_emblem_texture(tier)
	tier_label.text = format_tier_label(tier, division).to_upper()
	tier_label.add_theme_color_override("font_color", color)
	var suffix := "  ·  Provisional" if provisional else ""
	meta_label.text = "%d MMR  ·  %dW-%dL%s" % [rating, wins, losses, suffix]

static func tier_color(tier_name: String) -> Color:
	return TIER_COLORS.get(tier_name, TIER_COLORS["Initiate"])

static func tier_emblem_path(tier_name: String) -> String:
	return str(TIER_EMBLEM_PATHS.get(tier_name, TIER_EMBLEM_PATHS["Initiate"]))

static func tier_emblem_texture(tier_name: String) -> Texture2D:
	var path := tier_emblem_path(tier_name)
	if ResourceLoader.exists(path, "Texture2D"):
		return load(path) as Texture2D
	return null

static func format_tier_label(tier: String, division: String) -> String:
	var clean_tier := tier if not tier.is_empty() else "Initiate"
	if division.is_empty():
		return clean_tier
	return "%s %s" % [clean_tier, division]

static func default_rank_dict() -> Dictionary:
	return {
		"rating": 1200,
		"rd": 350,
		"tier": "Initiate",
		"division": "I",
		"wins": 0,
		"losses": 0,
		"provisional": true,
	}

static func rank_info_to_dict(info) -> Dictionary:
	if info == null:
		return default_rank_dict()
	var rating := int(info.get_rating())
	if rating <= 0:
		return default_rank_dict()
	var tier := str(info.get_tier())
	if tier.is_empty():
		tier = "Initiate"
	return {
		"rating": rating,
		"rd": int(info.get_rd()),
		"tier": tier,
		"division": str(info.get_division()),
		"wins": int(info.get_wins()),
		"losses": int(info.get_losses()),
		"provisional": bool(info.get_provisional()),
	}

static func rank_update_to_dict(update) -> Dictionary:
	if update == null:
		return {}
	var ladder_enum := int(update.get_ladder())
	if ladder_enum == 0 and int(update.get_newRating()) <= 0:
		return {}
	var ladder_key := "draft" if ladder_enum == GS.Types.RankLadder.RANK_LADDER_DRAFT else "constructed"
	return {
		"ladder": ladder_key,
		"ladder_label": "DRAFT RANK" if ladder_key == "draft" else "CONSTRUCTED RANK",
		"old_rating": int(update.get_oldRating()),
		"new_rating": int(update.get_newRating()),
		"delta": int(update.get_delta()),
		"old_tier": str(update.get_oldTier()),
		"old_division": str(update.get_oldDivision()),
		"new_tier": str(update.get_newTier()),
		"new_division": str(update.get_newDivision()),
		"promoted": bool(update.get_promoted()),
		"demoted": bool(update.get_demoted()),
		"provisional": bool(update.get_provisional()),
	}

static func get_stored_summary() -> Dictionary:
	if GS.has_meta(META_RANK_SUMMARY):
		var raw = GS.get_meta(META_RANK_SUMMARY)
		if raw is Dictionary:
			return raw
	return {
		"constructed": default_rank_dict(),
		"draft": default_rank_dict(),
	}

static func store_summary(constructed: Dictionary, draft: Dictionary) -> void:
	GS.set_meta(META_RANK_SUMMARY, {
		"constructed": constructed,
		"draft": draft,
	})

static func store_from_login_response(lr) -> void:
	if lr == null:
		return
	var current := get_stored_summary()
	var constructed: Dictionary = current.get("constructed", default_rank_dict())
	var draft: Dictionary = current.get("draft", default_rank_dict())
	var c_proto = lr.get_constructedRank()
	if c_proto != null:
		constructed = rank_info_to_dict(c_proto)
	var d_proto = lr.get_draftRank()
	if d_proto != null:
		draft = rank_info_to_dict(d_proto)
	store_summary(constructed, draft)

static func store_from_game_end(game_end) -> Dictionary:
	if game_end == null or game_end.get_rankUpdate() == null:
		GS.set_meta(META_LAST_RANK_UPDATE, {})
		return {}
	var update_dict := rank_update_to_dict(game_end.get_rankUpdate())
	GS.set_meta(META_LAST_RANK_UPDATE, update_dict)
	if not update_dict.is_empty():
		var summary := get_stored_summary()
		var key := str(update_dict.get("ladder", "constructed"))
		var existing: Dictionary = summary.get(key, default_rank_dict()).duplicate()
		var won := bool(game_end.get_win())
		existing["rating"] = int(update_dict.get("new_rating", existing.get("rating", 1200)))
		existing["tier"] = str(update_dict.get("new_tier", existing.get("tier", "Initiate")))
		existing["division"] = str(update_dict.get("new_division", existing.get("division", "I")))
		existing["wins"] = int(existing.get("wins", 0)) + (1 if won else 0)
		existing["losses"] = int(existing.get("losses", 0)) + (0 if won else 1)
		existing["provisional"] = bool(update_dict.get("provisional", existing.get("provisional", true)))
		summary[key] = existing
		GS.set_meta(META_RANK_SUMMARY, summary)
	return update_dict

static func get_last_rank_update() -> Dictionary:
	if GS.has_meta(META_LAST_RANK_UPDATE):
		var raw = GS.get_meta(META_LAST_RANK_UPDATE)
		if raw is Dictionary:
			return raw
	return {}

static func clear_last_rank_update() -> void:
	GS.set_meta(META_LAST_RANK_UPDATE, {})
