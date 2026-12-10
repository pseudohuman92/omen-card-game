extends Control

# The completed draft supplies the only cards this screen can select. The
# server validates the submitted quantities against the same drafted pool.
const MIN_DECK_SIZE := 30
const MAX_DECK_SIZE := 40
const CARD_VIEW_SIZE := Vector2(160, 224)
const CARD_BUTTON_SIZE := Vector2(176, 240)
const PICK_STYLE = preload("res://assets/ui/styles/button_secondary_default.tres")
const PICK_HOVER_STYLE = preload("res://assets/ui/styles/button_secondary_hover.tres")

@onready var collection_cards: GridContainer = $Margins/Layout/Body/CollectionPanel/CollectionMargin/CollectionLayout/CollectionScroll/CollectionCards
@onready var deck_list: VBoxContainer = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/DeckScroll/DeckList
@onready var deck_count: Label = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/DeckCount
@onready var error_label: Label = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/Error
@onready var submit_button: Button = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/SubmitDeck

var _pool: Dictionary = {}
var _selected: Dictionary = {}
var _cards_by_key: Dictionary = {}
var _collection_labels: Dictionary = {}
var _deck_rows: Dictionary = {}
var _submitted := false

func _ready() -> void:
	GS.close_connections()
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
		error_label.text = "No completed draft is available."
		submit_button.disabled = true
		return
	_render_collection()
	_render_deck()
	if _cards_by_key.size() < _pool.size():
		_load_missing_card_data()

func _process(delta: float) -> void:
	if is_instance_valid(GS.socket):
		GS.socket._process(delta)

func _card_key(card) -> String:
	return "%s.%s" % [card.get_set(), CS.sanitize_card_name(card.get_name())]

func _display_name(key: String) -> String:
	if _cards_by_key.has(key):
		return _cards_by_key[key].get_name()
	return key.get_slice(".", 1).to_snake_case().replace("_", " ").capitalize()

func _load_missing_card_data() -> void:
	# A reconnect can lose local pick snapshots. The full server catalogue is
	# used only to recover visuals for keys in the authoritative draft pool.
	var socket := Websocket.new()
	GS.socket = socket
	socket.got_login_response.connect(func(): socket.get_collection())
	socket.got_collection.connect(_on_catalogue_loaded)
	socket.connection_failed.connect(_on_catalogue_failed)
	socket.connect_to_server()

func _on_catalogue_loaded(cards: Array) -> void:
	for card in cards:
		var key := _card_key(card)
		if _pool.has(key) and not _cards_by_key.has(key):
			_cards_by_key[key] = card
	_render_collection()
	_render_deck()

func _on_catalogue_failed(_reason: String) -> void:
	# The drafted pool and deck controls remain usable without card previews.
	pass

func _sorted_keys() -> Array:
	var keys := _pool.keys()
	keys.sort_custom(func(a, b):
		var color_a := _color_key(a)
		var color_b := _color_key(b)
		return color_a < color_b if color_a != color_b else a < b
	)
	return keys

func _color_key(key: String) -> String:
	if _cards_by_key.has(key):
		var costs = _cards_by_key[key].get_knowledgeCost()
		if not costs.is_empty():
			return CS.to_knowledge_string(costs[0].get_knowledge())
	return "Z"

func _render_collection() -> void:
	_collection_labels.clear()
	for child in collection_cards.get_children():
		child.queue_free()
	for key in _sorted_keys():
		var tile := VBoxContainer.new()
		tile.custom_minimum_size.x = CARD_BUTTON_SIZE.x
		tile.add_theme_constant_override("separation", 6)
		collection_cards.add_child(tile)
		var button := Button.new()
		button.custom_minimum_size = CARD_BUTTON_SIZE
		button.add_theme_stylebox_override("normal", PICK_STYLE)
		button.add_theme_stylebox_override("hover", PICK_HOVER_STYLE)
		button.add_theme_stylebox_override("pressed", PICK_HOVER_STYLE)
		button.pressed.connect(_change_quantity.bind(key, 1))
		tile.add_child(button)
		if _cards_by_key.has(key):
			var card = _cards_by_key[key]
			var view = GS.CardScene.instantiate()
			view.setup(card)
			_set_mouse_filter_ignore_recursive(view)
			button.add_child(view)
			view.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
			view.position = Vector2(8, 8)
			view.size = CARD_VIEW_SIZE
			button.gui_input.connect(_on_card_input.bind(card))
		else:
			button.text = _display_name(key)
		var count_label := Label.new()
		count_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		count_label.add_theme_font_size_override("font_size", 16)
		tile.add_child(count_label)
		_collection_labels[key] = count_label
	_update_collection_counts()

func _set_mouse_filter_ignore_recursive(node: Node) -> void:
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for child in node.get_children():
		_set_mouse_filter_ignore_recursive(child)

func _on_card_input(event: InputEvent, card) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_RIGHT:
		if event.pressed:
			GS.show_card_preview(card)
		get_viewport().set_input_as_handled()

func _update_collection_counts() -> void:
	for key in _collection_labels:
		_collection_labels[key].text = "%d / %d in deck" % [int(_selected[key]), int(_pool[key])]

func _render_deck() -> void:
	var keys := _sorted_keys()
	for index in range(keys.size()):
		var key: String = keys[index]
		var row: HBoxContainer
		if _deck_rows.has(key):
			row = _deck_rows[key]
		else:
			row = HBoxContainer.new()
			row.custom_minimum_size.y = 34
			row.add_theme_constant_override("separation", 6)
			deck_list.add_child(row)
			_deck_rows[key] = row
			var label := Label.new()
			label.clip_text = true
			label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			label.add_theme_font_size_override("font_size", 17)
			row.add_child(label)
			for delta in [-1, 1]:
				var button := Button.new()
				button.text = "−" if delta < 0 else "+"
				button.custom_minimum_size = Vector2(30, 30)
				button.pressed.connect(_change_quantity.bind(key, delta))
				row.add_child(button)
		deck_list.move_child(row, index)
		var name_label: Label = row.get_child(0)
		var display_name := _display_name(key)
		name_label.text = "%d/%d × %s" % [int(_selected[key]), int(_pool[key]), display_name]
		name_label.tooltip_text = display_name
		var minus: Button = row.get_child(1)
		var plus: Button = row.get_child(2)
		minus.disabled = int(_selected[key]) <= 0
		plus.disabled = int(_selected[key]) >= int(_pool[key])
	var total := _deck_size()
	deck_count.text = "%d cards · minimum %d" % [total, MIN_DECK_SIZE]
	submit_button.disabled = _submitted or total < MIN_DECK_SIZE or total > MAX_DECK_SIZE
	_update_collection_counts()

func _change_quantity(key: String, delta: int) -> void:
	if _submitted or not _pool.has(key):
		return
	_selected[key] = clampi(int(_selected[key]) + delta, 0, int(_pool[key]))
	error_label.text = ""
	_render_deck()

func _deck_size() -> int:
	var total := 0
	for count in _selected.values():
		total += int(count)
	return total

func _on_submit_deck_pressed() -> void:
	var total := _deck_size()
	if _submitted or total < MIN_DECK_SIZE or total > MAX_DECK_SIZE:
		error_label.text = "Choose at least %d cards from your drafted collection." % MIN_DECK_SIZE
		return
	var decklist: Array[String] = []
	for key in _sorted_keys():
		var quantity := int(_selected[key])
		if quantity < 0 or quantity > int(_pool[key]):
			error_label.text = "A card quantity exceeds your drafted copies."
			return
		if quantity > 0:
			decklist.append("%d;%s" % [quantity, key])
	_submitted = true
	submit_button.disabled = true
	GS.game_decklist = decklist
	GS.queue_type = GS.Types.GameType.AI_DRAFT_GAME if GS.draft_is_ai else GS.Types.GameType.P2_DRAFT_GAME
	# The board opens the profile socket and sends JoinQueue with this deck and
	# draft ID; the server starts the match when its opponent is also ready.
	get_tree().change_scene_to_file("res://src/GameBoard/GameBoard.tscn")

func _on_back_pressed() -> void:
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func _unhandled_key_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
		_on_back_pressed()

func _exit_tree() -> void:
	GS.close_connections()
