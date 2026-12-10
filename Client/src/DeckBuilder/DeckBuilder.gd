extends Node2D

# Build the browseable collection from the bundled authoritative card catalogue.
# Profile connectivity remains available for deck and account operations.
const RELATED = preload("res://src/Cards/RelatedCardPreview.gd")
const CATALOGUE_PATH = "res://assets/card-data/omen_cards.json"
const REPOSITORY_CATALOGUE_PATH = "res://../Guides/omen_cards.json"

func _ready():
	load_collection()
	var new_socket = false
	if !GS.socket:
		new_socket = true
		GS.socket = Websocket.new()
	GS.socket.connect("connection_failed", CS.show_error)
	if new_socket:
		GS.socket.connect_to_server()

	# Legacy server-driven collection (retained for reference):
	# GS.socket.connect("got_collection", got_collection)
	# if new_socket:
	# 	GS.socket.connect("got_login_response", request_collection)
	# else:
	# 	GS.socket.get_collection()

func load_collection():
	var data = null
	for path in [CATALOGUE_PATH, REPOSITORY_CATALOGUE_PATH]:
		if not FileAccess.file_exists(path):
			continue
		var parsed = JSON.parse_string(FileAccess.get_file_as_string(path))
		if parsed is Dictionary and parsed.get("cards") is Array:
			data = parsed
			break
	if data == null:
		push_error("DeckBuilder: authoritative card catalogue is unavailable or invalid.")
		GS.collection = []
		find_child("Collection").populate()
		return
	GS.preview_catalogue = data.cards
	var cards: Array = []
	for entry in data.cards:
		if entry is Dictionary and str(entry.get("id", "")).begins_with("base."):
			# Generated-only Transform destinations are previewable, not deck-buildable.
			if entry.get("generatedOnly", false) or entry.get("deckBuildable", true) == false:
				continue
			cards.append(RELATED.to_card(entry))
	got_collection(cards)

func got_collection(coll):
	GS.collection = coll
	GS.collection.sort_custom(CS.compare_color_cost_name_cardP)
	find_child("Collection").populate()

func _process(_delta):
	if GS.socket:
		GS.socket._process(_delta)
	if GS.gameSocket:
		GS.gameSocket._process(_delta)

# Legacy server collection request:
# func request_collection():
# 	GS.socket.get_collection()

func _exit_tree():
	GS.close_connections()
