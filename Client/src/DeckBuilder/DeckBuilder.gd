extends Node2D

# Deck builder scene coordinator. Supports both Constructed mode (full server
# collection + save/load) and Draft mode (completed draft pool + copy caps +
# authoritative submission into a draft match).

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MIN_DECK_SIZE := 30
const MAX_DECK_SIZE := 40

var _base_panel_margins := Vector4(20.0, 20.0, 20.0, 20.0)
var _draft_mode := false
var _pool: Dictionary = {}
var _selected: Dictionary = {}
var _cards_by_key: Dictionary = {}
var _deck_rows: Dictionary = {}
var _submitted := false

var deck_list: VBoxContainer
var submit_button: Button
var deck_count_label: Label
var error_label: Label
var page_status_label: Label
var set_filter_button: OptionButton

const SET_FILTER_OPTIONS := [
	{"label": "All Sets", "code": "all"},
	{"label": "Set 1", "code": "base"},
	{"label": "Set 2", "code": "set2"},
]

func is_draft_mode() -> bool:
	return _draft_mode

func _ready():
	_setup_mobile_layout()
	get_viewport().size_changed.connect(_apply_safe_area)
	deck_list = find_child("Decklist", true, false) as VBoxContainer
	submit_button = find_child("SubmitDeck", true, false) as Button
	deck_count_label = find_child("DeckCount", true, false) as Label
	error_label = find_child("DraftError", true, false) as Label
	page_status_label = find_child("PageStatus", true, false) as Label
	set_filter_button = find_child("SetFilter", true, false) as OptionButton
	_setup_set_filter()
	_draft_mode = not GS.draft_pool_decklist.is_empty()
	_configure_mode_ui()
	if _draft_mode:
		_init_draft_mode()
		return
	var new_socket = false
	if !GS.socket:
		new_socket = true
		GS.socket = Websocket.new()
	GS.socket.connect("got_collection", got_collection)
	GS.socket.connect("connection_failed", CS.show_error)
	if new_socket:
		GS.socket.connect("got_login_response", request_collection)
		GS.socket.connect_to_server()
	else:
		GS.socket.get_collection()
	update_deck_count()

func _setup_set_filter() -> void:
	if not is_instance_valid(set_filter_button):
		return
	set_filter_button.clear()
	for option in SET_FILTER_OPTIONS:
		set_filter_button.add_item(option.label)
	set_filter_button.select(0)
	if not set_filter_button.item_selected.is_connected(_on_set_filter_selected):
		set_filter_button.item_selected.connect(_on_set_filter_selected)

func _on_set_filter_selected(index: int) -> void:
	if index < 0 or index >= SET_FILTER_OPTIONS.size():
		return
	var coll := find_child("Collection", true, false)
	if is_instance_valid(coll):
		coll.set_filter = SET_FILTER_OPTIONS[index].code
		coll.page = 0
		coll.populate()

func _configure_mode_ui() -> void:
	var deck_name_edit := find_child("DeckName", true, false) as Control
	var draft_header := find_child("DraftHeader", true, false) as Control
	var save_btn := find_child("Save", true, false) as Control
	var load_btn := find_child("Load", true, false) as Control
	var new_btn := find_child("New", true, false) as Control
	if is_instance_valid(deck_name_edit):
		deck_name_edit.visible = not _draft_mode
	if is_instance_valid(draft_header):
		draft_header.visible = _draft_mode
	if is_instance_valid(submit_button):
		submit_button.visible = _draft_mode
	if is_instance_valid(save_btn):
		save_btn.visible = not _draft_mode
	if is_instance_valid(load_btn):
		load_btn.visible = not _draft_mode
	if is_instance_valid(new_btn):
		new_btn.visible = not _draft_mode
	if is_instance_valid(set_filter_button):
		set_filter_button.visible = not _draft_mode
	if is_instance_valid(error_label):
		error_label.visible = false
		error_label.text = ""

func _init_draft_mode() -> void:
	GS.close_connections()
	_pool.clear()
	_selected.clear()
	_cards_by_key.clear()
	_deck_rows.clear()
	for line in GS.draft_pool_decklist:
		var parts := str(line).split(";", false, 1)
		if parts.size() != 2 or int(parts[0]) <= 0:
			continue
		var quantity := int(parts[0])
		_pool[parts[1]] = quantity
		_selected[parts[1]] = quantity
	for card in GS.draft_pool_cards:
		var key := _card_key(card)
		if _pool.has(key) and not _cards_by_key.has(key):
			_cards_by_key[key] = card
	if GS.draft_id.is_empty() or _pool.is_empty():
		_set_draft_error("No completed draft is available.")
		if is_instance_valid(submit_button):
			submit_button.disabled = true
		return
	_sync_draft_collection()
	_render_draft_deck()
	if _cards_by_key.size() < _pool.size():
		_load_missing_card_data()

func _card_key(card) -> String:
	return CS.canonical_card_key(card)

func _display_name(key: String) -> String:
	if _cards_by_key.has(key):
		return _cards_by_key[key].get_name()
	if GS.preview_catalogue.is_empty():
		var data = JSON.parse_string(FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json"))
		if data is Dictionary and data.get("cards") is Array:
			GS.preview_catalogue = data.cards
	for entry in GS.preview_catalogue:
		if entry is Dictionary and str(entry.get("id", "")) == key:
			return str(entry.get("name", key))
	return key.get_slice(".", 1).to_snake_case().replace("_", " ").capitalize()

func _load_missing_card_data() -> void:
	var socket := Websocket.new()
	GS.socket = socket
	socket.got_login_response.connect(func(): socket.get_collection())
	socket.got_collection.connect(_on_draft_catalogue_loaded)
	socket.connection_failed.connect(func(_reason: String): pass)
	socket.connect_to_server()

func _on_draft_catalogue_loaded(cards: Array) -> void:
	for card in cards:
		var key := _card_key(card)
		if _pool.has(key) and not _cards_by_key.has(key):
			_cards_by_key[key] = card
	_sync_draft_collection()
	_render_draft_deck()

func _sync_draft_collection() -> void:
	var unique_cards := []
	for key in _sorted_pool_keys():
		if _cards_by_key.has(key):
			unique_cards.append(_cards_by_key[key])
	GS.collection = unique_cards
	GS.collection.sort_custom(CS.compare_color_cost_name_cardP)
	var coll := find_child("Collection", true, false)
	if is_instance_valid(coll):
		coll.populate()
	_refresh_collection_draft_badges()

func _sorted_pool_keys() -> Array:
	var keys := _pool.keys()
	keys.sort_custom(func(a, b):
		var color_a := _draft_color_key(a)
		var color_b := _draft_color_key(b)
		return color_a < color_b if color_a != color_b else a < b
	)
	return keys

func _draft_color_key(key: String) -> String:
	if _cards_by_key.has(key):
		var costs = _cards_by_key[key].get_knowledgeCost()
		if not costs.is_empty():
			return CS.to_knowledge_string(costs[0].get_knowledge())
	return "Z"

func _deck_size() -> int:
	if not _draft_mode:
		return GS.decklist.size()
	var total := 0
	for qty in _selected.values():
		total += int(qty)
	return total

func _render_draft_deck() -> void:
	if not is_instance_valid(deck_list):
		return
	_deck_rows.clear()
	deck_list.clear()
	for key in _sorted_pool_keys():
		var row = GS.DecklistCardScene.instantiate()
		deck_list.add_child(row)
		row.setup_draft_row(key, _display_name(key), _cards_by_key.get(key, null), int(_selected[key]), int(_pool[key]), _change_quantity)
		_deck_rows[key] = row
	_sync_draft_gs_decklist()
	update_deck_count()
	_refresh_collection_draft_badges()

func _change_quantity(key: String, delta: int) -> void:
	if not _draft_mode or not _pool.has(key):
		return
	var next_qty := clampi(int(_selected.get(key, 0)) + delta, 0, int(_pool[key]))
	if next_qty == int(_selected.get(key, 0)):
		return
	_selected[key] = next_qty
	if _deck_rows.has(key) and is_instance_valid(_deck_rows[key]):
		_deck_rows[key].update_draft_state(next_qty, int(_pool[key]))
	_sync_draft_gs_decklist()
	update_deck_count()
	_refresh_collection_draft_badges()

func _sync_draft_gs_decklist() -> void:
	var built := []
	for key in _sorted_pool_keys():
		if _cards_by_key.has(key):
			for i in range(int(_selected.get(key, 0))):
				built.append(_cards_by_key[key])
	GS.decklist = built
	GS.decklist_changed = false

func _refresh_collection_draft_badges() -> void:
	if not _draft_mode:
		return
	var coll := find_child("Collection", true, false)
	if not is_instance_valid(coll):
		return
	for child in coll.get_children():
		if child.has_method("set_draft_counts") and child.get("card") != null:
			var key := _card_key(child.card)
			if _pool.has(key):
				child.set_draft_counts(int(_selected.get(key, 0)), int(_pool[key]))

func _set_draft_error(msg: String) -> void:
	if is_instance_valid(error_label):
		error_label.text = msg
		error_label.visible = not msg.is_empty()

func update_deck_count() -> void:
	if not is_instance_valid(deck_count_label):
		return
	var count := _deck_size()
	if _draft_mode:
		var valid := count >= MIN_DECK_SIZE and count <= MAX_DECK_SIZE
		deck_count_label.text = "%d / %d–%d cards" % [count, MIN_DECK_SIZE, MAX_DECK_SIZE]
		deck_count_label.add_theme_color_override("font_color", Color("#C8A24B") if valid else Color("#E07870"))
		if is_instance_valid(submit_button):
			submit_button.disabled = _submitted or not valid
		if not valid:
			_set_draft_error("Select between %d and %d cards." % [MIN_DECK_SIZE, MAX_DECK_SIZE])
		else:
			_set_draft_error("")
	else:
		deck_count_label.text = "%d cards" % count
		deck_count_label.add_theme_color_override("font_color", Color("#C8A24B"))

func update_page_status(current_page: int, max_page: int) -> void:
	if is_instance_valid(page_status_label):
		page_status_label.text = "Page %d / %d" % [current_page + 1, max_page + 1]

func _on_submit_draft_pressed() -> void:
	if not _draft_mode or _submitted:
		return
	var total := _deck_size()
	if total < MIN_DECK_SIZE or total > MAX_DECK_SIZE:
		_set_draft_error("Select between %d and %d cards." % [MIN_DECK_SIZE, MAX_DECK_SIZE])
		return
	var lines: Array = []
	for key in _sorted_pool_keys():
		var qty := int(_selected.get(key, 0))
		if qty > 0:
			lines.append("%d;%s" % [qty, key])
	_submitted = true
	GS.game_decklist = lines
	GS.queue_type = GS.Types.GameType.AI_DRAFT_GAME if GS.draft_is_ai else GS.Types.GameType.P2_DRAFT_GAME
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	get_tree().change_scene_to_file("res://src/GameBoard/GameBoard.tscn")

func _setup_mobile_layout():
	var main_container := find_child("MainContainer", true, false) as PanelContainer
	if is_instance_valid(main_container):
		var style := main_container.get_theme_stylebox("panel")
		if style != null:
			var dup := style.duplicate()
			_base_panel_margins = Vector4(
				dup.content_margin_left,
				dup.content_margin_top,
				dup.content_margin_right,
				dup.content_margin_bottom
			)
			main_container.add_theme_stylebox_override("panel", dup)
	var deck_scroll := find_child("DecklistScroll", true, false) as ScrollContainer
	if is_instance_valid(deck_scroll):
		TouchInput.attach_touch_scroll(deck_scroll)
	_apply_safe_area()

func _apply_safe_area():
	var main_container := find_child("MainContainer", true, false) as PanelContainer
	if not is_instance_valid(main_container):
		return
	var viewport_size := get_viewport_rect().size
	main_container.size = viewport_size
	var safe := TouchInput.get_safe_insets(get_viewport())
	var style := main_container.get_theme_stylebox("panel")
	if style != null:
		style.content_margin_left = _base_panel_margins.x + float(safe["left"])
		style.content_margin_top = _base_panel_margins.y + float(safe["top"])
		style.content_margin_right = _base_panel_margins.z + float(safe["right"])
		style.content_margin_bottom = _base_panel_margins.w + float(safe["bottom"])

func got_collection(coll):
	# Collection tiles and the deck list read from the GS autoload.
	GS.collection = coll
	GS.collection.sort_custom(CS.compare_color_cost_name_cardP)
	find_child("Collection").populate()

func _process(_delta):
	if GS.socket:
		GS.socket._process(_delta)
	if GS.gameSocket:
		GS.gameSocket._process(_delta)

func request_collection():
	GS.socket.get_collection()

func _exit_tree():
	GS.close_connections()
