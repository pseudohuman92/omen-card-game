extends Node2D

# Deck builder scene coordinator. It requests the server collection, sorts the
# response for browsing, and keeps the profile connection polled while open.

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var _base_panel_margins := Vector4(20.0, 20.0, 20.0, 20.0)

func _ready():
	_setup_mobile_layout()
	get_viewport().size_changed.connect(_apply_safe_area)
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
	GS.collection = coll;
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
