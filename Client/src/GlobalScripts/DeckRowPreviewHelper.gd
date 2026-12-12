extends RefCounted
## Universal hover, right-click, and touch long-press CardPreview attachment for
## deck-list rows across DeckBuilder, Draft, SideboardOverlay, and TournamentRuns
## (OMEN-DECK-UX-001).

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const RelatedCardPreview = preload("res://src/Cards/RelatedCardPreview.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")

const HOVER_DELAY_SEC := 0.16
const HOVER_CARD_SIZE := Vector2(246.0, 344.0)

static var _catalogue_by_id: Dictionary = {}
static var _card_proto_cache: Dictionary = {}
static var _hover_layer: CanvasLayer = null
static var _hover_card_view: Control = null
static var _hover_owner_id: int = 0

static func ensure_catalogue_loaded() -> void:
	if GS.preview_catalogue.is_empty():
		var text := FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json")
		if not text.is_empty():
			var data = JSON.parse_string(text)
			if data is Dictionary and data.get("cards") is Array:
				GS.preview_catalogue = data["cards"]
	if _catalogue_by_id.is_empty() and not GS.preview_catalogue.is_empty():
		for entry in GS.preview_catalogue:
			if entry is Dictionary:
				var cid := str(entry.get("id", ""))
				if not cid.is_empty():
					_catalogue_by_id[cid.to_lower()] = entry

static func get_catalogue_entry(card_key: String) -> Dictionary:
	ensure_catalogue_loaded()
	var parsed := CardVariantCatalog.parse_deck_card_token(card_key)
	var clean_key := str(parsed.get("card_token", card_key)).strip_edges()
	var lower_key := clean_key.to_lower()
	if _catalogue_by_id.has(lower_key):
		return _catalogue_by_id[lower_key]
	var dot := clean_key.find(".")
	if dot > 0:
		var resolved := CS.canonical_card_key_from_parts(clean_key.substr(0, dot), clean_key.substr(dot + 1))
		if _catalogue_by_id.has(resolved.to_lower()):
			return _catalogue_by_id[resolved.to_lower()]
	return {}

static func resolve_card_proto(card_or_key):
	if card_or_key == null:
		return null
	if typeof(card_or_key) != TYPE_STRING:
		return card_or_key
	var raw_key: String = str(card_or_key).strip_edges()
	if raw_key.is_empty():
		return null
	var parsed := CardVariantCatalog.parse_deck_card_token(raw_key)
	var clean_key := str(parsed.get("card_token", raw_key)).strip_edges()
	var lower_key := clean_key.to_lower()
	if _card_proto_cache.has(lower_key):
		return _card_proto_cache[lower_key]
	for coll_card in GS.collection:
		if coll_card != null and CS.canonical_card_key(coll_card).to_lower() == lower_key:
			_card_proto_cache[lower_key] = coll_card
			return coll_card
	var entry := get_catalogue_entry(clean_key)
	if entry.is_empty():
		return null
	var safe_entry := entry
	if entry.get("essenceCost", 0) == null:
		safe_entry = entry.duplicate()
		safe_entry["essenceCost"] = 0
	var proto = RelatedCardPreview.to_card(safe_entry)
	if proto != null:
		CardVariantCatalog.apply_saved_preference_to_card(proto)
		_card_proto_cache[lower_key] = proto
	return proto

static func show_full_preview(card_or_key) -> bool:
	hide_hover_preview()
	var proto = resolve_card_proto(card_or_key)
	if proto == null:
		return false
	GS.show_card_preview(proto, true)
	return true

static func show_hover_preview(anchor_control: Control, card_or_key) -> bool:
	if not is_instance_valid(anchor_control) or not anchor_control.is_inside_tree():
		return false
	if is_instance_valid(GS.bigger_popup):
		hide_hover_preview()
		return false
	var proto = resolve_card_proto(card_or_key)
	if proto == null:
		return false
	var tree := anchor_control.get_tree()
	if tree == null or tree.root == null:
		return false
	hide_hover_preview()
	_hover_layer = CanvasLayer.new()
	_hover_layer.name = "DeckRowHoverPreviewLayer"
	_hover_layer.layer = 120
	tree.root.add_child(_hover_layer)

	var card_view: Control = GS.CardScene.instantiate()
	card_view.name = "DeckRowHoverCard"
	card_view.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_set_mouse_ignore_recursive(card_view)
	card_view.setup(proto)
	card_view.size = HOVER_CARD_SIZE
	card_view.custom_minimum_size = HOVER_CARD_SIZE
	_hover_layer.add_child(card_view)
	_hover_card_view = card_view
	_hover_owner_id = anchor_control.get_instance_id()

	var vp_size := anchor_control.get_viewport_rect().size
	var row_rect := anchor_control.get_global_rect()
	var pos_x := row_rect.position.x - HOVER_CARD_SIZE.x - 16.0
	if pos_x < 12.0:
		pos_x = row_rect.position.x + row_rect.size.x + 16.0
	if pos_x + HOVER_CARD_SIZE.x > vp_size.x - 12.0:
		pos_x = maxf(12.0, vp_size.x - HOVER_CARD_SIZE.x - 12.0)
	var pos_y := clampf(row_rect.position.y - 40.0, 12.0, maxf(12.0, vp_size.y - HOVER_CARD_SIZE.y - 12.0))
	card_view.position = Vector2(pos_x, pos_y)
	return true

static func hide_hover_preview(owner_id: int = 0) -> void:
	if owner_id != 0 and _hover_owner_id != owner_id:
		return
	if is_instance_valid(_hover_layer):
		_hover_layer.queue_free()
	_hover_layer = null
	_hover_card_view = null
	_hover_owner_id = 0

static func is_hover_preview_visible() -> bool:
	return is_instance_valid(_hover_layer) and is_instance_valid(_hover_card_view)

static func _set_mouse_ignore_recursive(node: Node) -> void:
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for child in node.get_children():
		_set_mouse_ignore_recursive(child)

## Attaches hover preview, right-click full preview, and touch long-press full
## preview to any deck-list row Control.
static func attach(row: Control, card_or_key, enable_right_click: bool = true, enable_long_press: bool = true) -> void:
	if not is_instance_valid(row):
		return
	var watcher := _RowPreviewWatcher.new()
	watcher.name = "DeckRowPreviewWatcher"
	watcher.setup(row, card_or_key, enable_right_click, enable_long_press, load("res://src/GlobalScripts/DeckRowPreviewHelper.gd"))
	row.add_child(watcher)


class _RowPreviewWatcher extends Node:
	var _row: Control
	var _card_or_key
	var _enable_right_click := true
	var _enable_long_press := true
	var _helper
	var _hovered := false
	var _hover_elapsed := 0.0
	var _hover_shown := false
	var _touch_index := -1
	var _touch_start := Vector2.ZERO
	var _touch_pos := Vector2.ZERO
	var _touch_elapsed := 0.0
	var _touch_canceled := false
	var _touch_ring: CanvasLayer = null

	func setup(row: Control, card_or_key, enable_right_click: bool, enable_long_press: bool, helper) -> void:
		_row = row
		_card_or_key = card_or_key
		_enable_right_click = enable_right_click
		_enable_long_press = enable_long_press
		_helper = helper

	func _ready() -> void:
		if not is_instance_valid(_row):
			return
		_row.mouse_entered.connect(_on_mouse_entered)
		_row.mouse_exited.connect(_on_mouse_exited)
		_row.gui_input.connect(_on_gui_input)
		_row.tree_exiting.connect(_on_row_exiting)

	func _on_row_exiting() -> void:
		_clear_hover()
		_clear_touch()
		if is_instance_valid(_touch_ring):
			_touch_ring.queue_free()
			_touch_ring = null

	func _on_mouse_entered() -> void:
		_hovered = true
		_hover_elapsed = 0.0
		_hover_shown = false

	func _on_mouse_exited() -> void:
		_clear_hover()

	func _clear_hover() -> void:
		_hovered = false
		_hover_elapsed = 0.0
		if _hover_shown and is_instance_valid(_row) and _helper != null:
			_helper.hide_hover_preview(_row.get_instance_id())
		_hover_shown = false

	func _clear_touch() -> void:
		_touch_index = -1
		_touch_elapsed = 0.0
		_touch_canceled = false
		if is_instance_valid(_touch_ring):
			_touch_ring.clear()

	func _on_gui_input(event: InputEvent) -> void:
		TouchInput.record_pointer_event(event)
		if TouchInput.is_emulated_mouse(event):
			return
		if _enable_right_click and TouchInput.is_desktop_right_event(event):
			if event.pressed:
				_clear_hover()
				if _helper != null:
					_helper.show_full_preview(_card_or_key)
				if is_instance_valid(_row):
					_row.accept_event()
			return
		if _enable_long_press and event is InputEventScreenTouch and event.pressed:
			if _touch_index != -1 and event.index != _touch_index:
				_clear_touch()
				return
			_touch_index = event.index
			_touch_start = TouchInput.to_viewport_position(_row, event.position)
			_touch_pos = _touch_start
			_touch_elapsed = 0.0
			_touch_canceled = false

	func _input(event: InputEvent) -> void:
		if _touch_index == -1:
			return
		if event is InputEventScreenDrag and event.index == _touch_index:
			TouchInput.record_pointer_event(event)
			_touch_pos = event.position
			if event.position.distance_to(_touch_start) >= TouchInput.DRAG_THRESHOLD:
				_touch_canceled = true
				if is_instance_valid(_touch_ring):
					_touch_ring.clear()
		elif event is InputEventScreenTouch:
			TouchInput.record_pointer_event(event)
			if event.pressed and event.index != _touch_index:
				_clear_touch()
			elif event.index == _touch_index and (not event.pressed or TouchInput.is_touch_canceled(event)):
				_clear_touch()

	func _process(delta: float) -> void:
		if _hovered and not _hover_shown:
			if is_instance_valid(GS.bigger_popup):
				_clear_hover()
			else:
				_hover_elapsed += delta
				if _hover_elapsed >= 0.16 and _helper != null:
					_hover_shown = _helper.show_hover_preview(_row, _card_or_key)
		if _touch_index != -1 and not _touch_canceled:
			if TouchInput.is_touch_scroll_active() or is_instance_valid(GS.bigger_popup):
				_clear_touch()
				return
			_touch_elapsed += delta
			if _touch_elapsed >= TouchInput.LONG_PRESS_RING_DELAY:
				var progress := (_touch_elapsed - TouchInput.LONG_PRESS_RING_DELAY) / maxf(0.01, TouchInput.LONG_PRESS_DURATION - TouchInput.LONG_PRESS_RING_DELAY)
				if not is_instance_valid(_touch_ring):
					var host: Node = get_tree().root if get_tree() else _row
					_touch_ring = TouchInput.create_long_press_ring(host)
				if is_instance_valid(_touch_ring):
					_touch_ring.update_progress(_touch_pos, progress)
			if _touch_elapsed >= TouchInput.LONG_PRESS_DURATION:
				_clear_touch()
				if _helper != null:
					_helper.show_full_preview(_card_or_key)
