extends PanelContainer
## Reusable Deck Analytics Widget (OMEN-DECK-UX-001).
## Displays Essence-cost curve histogram (0..6+), Knowledge-color pip bars,
## and Card-Type breakdown across DeckBuilder, Draft, and SideboardOverlay.

const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
const INSET_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

const COST_BUCKETS := ["0", "1", "2", "3", "4", "5", "6+"]
const COLOR_ORDER := ["B", "G", "P", "R", "Y", "C"]
const COLOR_ACCENTS := {
	"B": Color("#7CC0E4"),
	"G": Color("#84C497"),
	"P": Color("#C49CDC"),
	"R": Color("#E07870"),
	"Y": Color("#E2BE6A"),
	"C": Color("#7D878E"),
}
const TYPE_ORDER := ["Unit", "Action", "Fast", "Asset", "Tome"]

var compact_mode: bool = false
var _last_stats: Dictionary = {}

var _avg_label: Label
var _curve_bars: Dictionary = {}
var _curve_counts: Dictionary = {}
var _color_bars: Dictionary = {}
var _color_counts: Dictionary = {}
var _type_labels: Dictionary = {}

func _ready() -> void:
	name = "DeckAnalyticsPanel"
	add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	_build_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	if not _last_stats.is_empty():
		_apply_stats(_last_stats)

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)

func _on_theme_changed(_theme_id: String = "") -> void:
	var active_theme := O.get_active_theme()
	if active_theme.has_stylebox("panel", "InsetPanel"):
		add_theme_stylebox_override("panel", active_theme.get_stylebox("panel", "InsetPanel"))

func _build_ui() -> void:
	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 10)
	margin.add_theme_constant_override("margin_top", 8)
	margin.add_theme_constant_override("margin_right", 10)
	margin.add_theme_constant_override("margin_bottom", 8)
	add_child(margin)

	if compact_mode:
		var hbox := HBoxContainer.new()
		hbox.add_theme_constant_override("separation", 16)
		margin.add_child(hbox)
		hbox.add_child(_build_curve_section(46.0))
		hbox.add_child(_build_color_section())
		hbox.add_child(_build_type_section())
	else:
		var vbox := VBoxContainer.new()
		vbox.add_theme_constant_override("separation", 6)
		margin.add_child(vbox)
		vbox.add_child(_build_curve_section(52.0))
		vbox.add_child(_build_color_section())
		vbox.add_child(_build_type_section())

func _build_curve_section(bar_max_h: float) -> VBoxContainer:
	var sec := VBoxContainer.new()
	sec.name = "EssenceCurveSection"
	sec.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	sec.add_theme_constant_override("separation", 3)

	var hdr := HBoxContainer.new()
	sec.add_child(hdr)
	var title := Label.new()
	title.text = "ESSENCE CURVE"
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title.add_theme_font_override("font", NAV_FONT)
	title.add_theme_font_size_override("font_size", 12)
	title.add_theme_color_override("font_color", Color("#AEB4B2"))
	hdr.add_child(title)

	_avg_label = Label.new()
	_avg_label.name = "AvgEssenceLabel"
	_avg_label.text = "AVG 0.0"
	_avg_label.add_theme_font_override("font", NAV_FONT)
	_avg_label.add_theme_font_size_override("font_size", 12)
	_avg_label.add_theme_color_override("font_color", Color("#E2BE6A"))
	hdr.add_child(_avg_label)

	var bars_row := HBoxContainer.new()
	bars_row.name = "CurveBarsRow"
	bars_row.add_theme_constant_override("separation", 4)
	bars_row.custom_minimum_size = Vector2(0, bar_max_h + 28.0)
	sec.add_child(bars_row)

	for bucket in COST_BUCKETS:
		var col := VBoxContainer.new()
		col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		col.alignment = BoxContainer.ALIGNMENT_END
		col.add_theme_constant_override("separation", 2)
		bars_row.add_child(col)

		var cnt := Label.new()
		cnt.text = "0"
		cnt.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		cnt.add_theme_font_override("font", BODY_FONT)
		cnt.add_theme_font_size_override("font_size", 11)
		cnt.add_theme_color_override("font_color", Color("#9EA6A8"))
		col.add_child(cnt)
		_curve_counts[bucket] = cnt

		var bar := ColorRect.new()
		bar.name = "CurveBar_" + bucket
		bar.color = Color("#C8A24B")
		bar.custom_minimum_size = Vector2(14, 2)
		bar.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		bar.set_meta("max_height", bar_max_h)
		col.add_child(bar)
		_curve_bars[bucket] = bar

		var lbl := Label.new()
		lbl.text = bucket
		lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		lbl.add_theme_font_override("font", NAV_FONT)
		lbl.add_theme_font_size_override("font_size", 11)
		lbl.add_theme_color_override("font_color", Color("#D8D6CE"))
		col.add_child(lbl)

	return sec

func _build_color_section() -> VBoxContainer:
	var sec := VBoxContainer.new()
	sec.name = "KnowledgePipsSection"
	sec.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	sec.add_theme_constant_override("separation", 3)

	var title := Label.new()
	title.text = "KNOWLEDGE PIPS"
	title.add_theme_font_override("font", NAV_FONT)
	title.add_theme_font_size_override("font_size", 12)
	title.add_theme_color_override("font_color", Color("#AEB4B2"))
	sec.add_child(title)

	var row := HBoxContainer.new()
	row.name = "ColorPipBarsRow"
	row.add_theme_constant_override("separation", 6)
	sec.add_child(row)

	for code in COLOR_ORDER:
		var pill := VBoxContainer.new()
		pill.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		pill.add_theme_constant_override("separation", 2)
		row.add_child(pill)

		var top := HBoxContainer.new()
		top.alignment = BoxContainer.ALIGNMENT_CENTER
		top.add_theme_constant_override("separation", 2)
		pill.add_child(top)

		var c_lbl := Label.new()
		c_lbl.text = code
		c_lbl.add_theme_font_override("font", NAV_FONT)
		c_lbl.add_theme_font_size_override("font_size", 11)
		c_lbl.add_theme_color_override("font_color", COLOR_ACCENTS[code])
		top.add_child(c_lbl)

		var val := Label.new()
		val.text = "0"
		val.add_theme_font_override("font", BODY_FONT)
		val.add_theme_font_size_override("font_size", 11)
		val.add_theme_color_override("font_color", Color("#D8D6CE"))
		top.add_child(val)
		_color_counts[code] = val

		var bar := ColorRect.new()
		bar.name = "PipBar_" + code
		bar.color = COLOR_ACCENTS[code]
		bar.custom_minimum_size = Vector2(0, 6)
		bar.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		pill.add_child(bar)
		_color_bars[code] = bar

	return sec

func _build_type_section() -> VBoxContainer:
	var sec := VBoxContainer.new()
	sec.name = "TypeBreakdownSection"
	sec.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	sec.add_theme_constant_override("separation", 3)

	var title := Label.new()
	title.text = "TYPES"
	title.add_theme_font_override("font", NAV_FONT)
	title.add_theme_font_size_override("font_size", 12)
	title.add_theme_color_override("font_color", Color("#AEB4B2"))
	sec.add_child(title)

	var row := HBoxContainer.new()
	row.name = "TypeBreakdownRow"
	row.add_theme_constant_override("separation", 8)
	sec.add_child(row)

	for typ in TYPE_ORDER:
		var lbl := Label.new()
		lbl.name = "TypeCount_" + typ
		lbl.text = "%s: 0" % typ.substr(0, 3).to_upper()
		lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		lbl.add_theme_font_override("font", BODY_FONT)
		lbl.add_theme_font_size_override("font_size", 12)
		lbl.add_theme_color_override("font_color", Color("#D8D6CE"))
		row.add_child(lbl)
		_type_labels[typ] = lbl

	return sec

func update_from_cards(cards: Array) -> Dictionary:
	var stats := compute_stats(cards)
	_apply_stats(stats)
	return stats

func update_from_lines(lines: Array) -> Dictionary:
	var stats := compute_stats(lines)
	_apply_stats(stats)
	return stats

func update_from_count_map(counts: Dictionary) -> Dictionary:
	var stats := compute_stats(counts)
	_apply_stats(stats)
	return stats

func get_last_stats() -> Dictionary:
	return _last_stats.duplicate(true)

func _apply_stats(stats: Dictionary) -> void:
	_last_stats = stats.duplicate(true)
	if not is_inside_tree() or _curve_bars.is_empty():
		return
	var curve: Dictionary = stats.get("curve", {})
	var max_bucket := 1
	for b in COST_BUCKETS:
		max_bucket = maxi(max_bucket, int(curve.get(b, 0)))
	for b in COST_BUCKETS:
		var count_val: int = int(curve.get(b, 0))
		var bar: ColorRect = _curve_bars.get(b)
		var cnt: Label = _curve_counts.get(b)
		if is_instance_valid(cnt):
			cnt.text = str(count_val)
			cnt.add_theme_color_override("font_color", Color("#F3EFE6") if count_val > 0 else Color("#6B747A"))
		if is_instance_valid(bar):
			var max_h: float = float(bar.get_meta("max_height", 48.0))
			var h := maxf(2.0, (float(count_val) / float(max_bucket)) * max_h) if count_val > 0 else 2.0
			bar.custom_minimum_size = Vector2(14, h)
			bar.color = Color("#C8A24B") if count_val > 0 else Color(0.28, 0.30, 0.32, 0.45)
	if is_instance_valid(_avg_label):
		_avg_label.text = "AVG %.2f" % float(stats.get("avg_cost", 0.0))

	var pips: Dictionary = stats.get("color_pips", {})
	var max_pips := 1
	for code in COLOR_ORDER:
		max_pips = maxi(max_pips, int(pips.get(code, 0)))
	for code in COLOR_ORDER:
		var val: int = int(pips.get(code, 0))
		var lbl: Label = _color_counts.get(code)
		var bar: ColorRect = _color_bars.get(code)
		if is_instance_valid(lbl):
			lbl.text = str(val)
		if is_instance_valid(bar):
			var accent: Color = COLOR_ACCENTS[code]
			bar.color = accent if val > 0 else Color(accent.r, accent.g, accent.b, 0.18)

	var types: Dictionary = stats.get("types", {})
	var short_names := {"Unit": "UNI", "Action": "ACT", "Fast": "FST", "Asset": "AST", "Tome": "TOM"}
	for typ in TYPE_ORDER:
		var lbl: Label = _type_labels.get(typ)
		if is_instance_valid(lbl):
			var val: int = int(types.get(typ, 0))
			lbl.text = "%s %d" % [short_names[typ], val]
			lbl.add_theme_color_override("font_color", Color("#F3EFE6") if val > 0 else Color("#6B747A"))

## Pure analytics calculator supporting:
## - Array of CardP objects
## - Array of "qty;set.CardId" strings
## - Dictionary of { "set.CardId": qty }
static func compute_stats(source_data) -> Dictionary:
	DeckRowPreviewHelper.ensure_catalogue_loaded()
	var curve := {"0": 0, "1": 0, "2": 0, "3": 0, "4": 0, "5": 0, "6+": 0}
	var color_pips := {"B": 0, "G": 0, "P": 0, "R": 0, "Y": 0, "C": 0}
	var types := {"Unit": 0, "Action": 0, "Fast": 0, "Asset": 0, "Tome": 0}
	var total_cards := 0
	var costed_cards := 0
	var total_cost := 0

	if source_data is Dictionary:
		for key in source_data.keys():
			var qty: int = int(source_data[key])
			if qty <= 0:
				continue
			var entry := DeckRowPreviewHelper.get_catalogue_entry(str(key))
			_accumulate_catalogue_entry(entry, qty, curve, color_pips, types)
			total_cards += qty
			if not entry.is_empty() and not (entry.get("types", []) as Array).has("Tome"):
				var c_val = entry.get("essenceCost", 0)
				if c_val != null:
					total_cost += int(c_val) * qty
					costed_cards += qty
	elif source_data is Array:
		for item in source_data:
			if item == null:
				continue
			if typeof(item) == TYPE_STRING:
				var line := str(item).strip_edges()
				var sep := line.find(";")
				if sep <= 0:
					continue
				var qty := maxi(1, line.substr(0, sep).to_int())
				var key := line.substr(sep + 1).strip_edges()
				var entry := DeckRowPreviewHelper.get_catalogue_entry(key)
				_accumulate_catalogue_entry(entry, qty, curve, color_pips, types)
				total_cards += qty
				if not entry.is_empty() and not (entry.get("types", []) as Array).has("Tome"):
					var c_val = entry.get("essenceCost", 0)
					if c_val != null:
						total_cost += int(c_val) * qty
						costed_cards += qty
			else:
				_accumulate_card_proto(item, curve, color_pips, types)
				total_cards += 1
				var card_types: Array = item.get_types() if item.has_method("get_types") else []
				if not card_types.has("Tome"):
					var cost_str := str(item.get_cost()) if item.has_method("get_cost") else "0"
					var c_int := cost_str.to_int() if cost_str.is_valid_int() else 0
					total_cost += c_int
					costed_cards += 1

	var avg_cost := (float(total_cost) / float(costed_cards)) if costed_cards > 0 else 0.0
	return {
		"total_cards": total_cards,
		"costed_cards": costed_cards,
		"avg_cost": avg_cost,
		"curve": curve,
		"color_pips": color_pips,
		"types": types,
	}

static func _bucket_for_cost(cost: int) -> String:
	if cost <= 0:
		return "0"
	if cost >= 6:
		return "6+"
	return str(cost)

static func _accumulate_catalogue_entry(entry: Dictionary, qty: int, curve: Dictionary, color_pips: Dictionary, types: Dictionary) -> void:
	if entry.is_empty():
		return
	var card_types: Array = entry.get("types", [])
	var is_tome := card_types.has("Tome")
	for t in TYPE_ORDER:
		if card_types.has(t):
			types[t] = int(types[t]) + qty
	if not is_tome:
		var c_val = entry.get("essenceCost", 0)
		var c_int := int(c_val) if c_val != null else 0
		var b := _bucket_for_cost(c_int)
		curve[b] = int(curve[b]) + qty
	var kr = entry.get("knowledgeRequirements", {})
	var has_color := false
	if kr is Dictionary:
		for k_name in kr.keys():
			var req: int = int(kr[k_name])
			if req > 0:
				var code := str(k_name).substr(0, 1).to_upper()
				if color_pips.has(code):
					color_pips[code] = int(color_pips[code]) + req * qty
					has_color = true
	if not has_color:
		color_pips["C"] = int(color_pips["C"]) + qty

static func _accumulate_card_proto(card, curve: Dictionary, color_pips: Dictionary, types: Dictionary) -> void:
	var card_types: Array = card.get_types() if card.has_method("get_types") else []
	var card_subtypes: Array = card.get_subtypes() if card.has_method("get_subtypes") else []
	var is_tome := card_types.has("Tome")
	for t in TYPE_ORDER:
		if card_types.has(t) or (t == "Fast" and card_subtypes.has("Fast")):
			types[t] = int(types[t]) + 1
	if not is_tome:
		var cost_str := str(card.get_cost()) if card.has_method("get_cost") else "0"
		var c_int := cost_str.to_int() if cost_str.is_valid_int() else 0
		var b := _bucket_for_cost(c_int)
		curve[b] = int(curve[b]) + 1
	var k_costs = card.get_knowledgeCost() if card.has_method("get_knowledgeCost") else []
	var has_color := false
	if k_costs != null:
		for k in k_costs:
			var code := str(CS.to_knowledge_string(k.get_knowledge()))
			var cnt: int = maxi(1, int(k.get_count()))
			if color_pips.has(code):
				color_pips[code] = int(color_pips[code]) + cnt
				has_color = true
	if not has_color:
		color_pips["C"] = int(color_pips["C"]) + 1
