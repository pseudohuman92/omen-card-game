extends Container

# Keep serialized values, not references into mutable protobuf snapshots.
# Stable IDs let the board reuse views when a new snapshot contains the same
# cards; hidden hand cards use positions because the server withholds IDs.
var _views = {}
var _card_bytes = {}
var _mode = ""

# Full replacement is retained for popups and callers explicitly asking for it.
func populate(cards, square=false, setup=true):
	if GS.gameState:
		clear()
		sync_cards(cards, square, setup)

# Reconcile one zone by stable card ID. Hidden cards have positional identities.
# Return only newly created views so their signals can be connected once.
func sync_cards(cards, square=false, setup=true):
	var created = []
	var mode = str(square) + ":" + str(setup)
	if _mode != mode:
		clear()
		_mode = mode
	var ordered = cards.duplicate()
	if name == "Stack":
		ordered.reverse()
	var keys = []
	var hidden_index := 0
	for i in range(ordered.size()):
		var data = ordered[i]
		var id = str(data.get_id()) if setup and data else ""
		if not id.is_empty():
			keys.append("card:" + id)
		else:
			keys.append("position:" + str(hidden_index))
			hidden_index += 1
	for key in _views.keys():
		if key not in keys:
			_remove_view(key)
	var is_battlefield := name.ends_with("UnitArea") or name.ends_with("AssetArea")
	var battlefield_size: float = O.screen_size.y * O.square_card_height
	if is_battlefield:
		var min_sep := maxi(38, ceili(battlefield_size * 0.26))
		add_theme_constant_override("separation", min_sep)
	for i in range(ordered.size()):
		var key = keys[i]
		var data = ordered[i]
		var bytes = data.to_bytes() if setup and data else PackedByteArray()
		var view = _views.get(key)
		if not is_instance_valid(view):
			view = GS.SquareCardScene.instantiate() if square else GS.CardScene.instantiate()
			add_child(view)
			if is_battlefield:
				view.custom_minimum_size = Vector2.ONE * battlefield_size
				view.size = Vector2.ONE * battlefield_size
				view.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
				view.size_flags_vertical = Control.SIZE_SHRINK_CENTER
			if setup and data != null:
				view.setup(data, square)
			else:
				view.setup()
			_views[key] = view
			_card_bytes[key] = bytes
			created.append(view)
		elif _card_bytes[key] != bytes:
			# Update the existing view, preserving hover, drag and signal connections.
			if setup and data != null:
				view.setup(data, square)
			else:
				view.setup()
			_card_bytes[key] = bytes
		elif setup:
			# New snapshots may contain equal values in a different generated class.
			view.find_child("InternalContainer").card = data
		if is_battlefield:
			view.custom_minimum_size = Vector2.ONE * battlefield_size
			view.size = Vector2.ONE * battlefield_size
			view.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
			view.size_flags_vertical = Control.SIZE_SHRINK_CENTER
			view.pivot_offset = view.custom_minimum_size * 0.5
			view.rotation = deg_to_rad(15.0) if data and data.get_depleted() else 0.0
		if get_child(i) != view:
			move_child(view, i)
	return created

func _remove_view(key):
	var view = _views[key]
	if is_instance_valid(view):
		var internal = view.find_child("InternalContainer")
		if GS.dragged_card == internal:
			GS.clear_drag()
		if SS.selecting_card == internal:
			SS.selecting_card = null
			SS.selection_targets = []
		remove_child(view)
		view.queue_free()
	_views.erase(key)
	_card_bytes.erase(key)

func clear():
	for child in get_children():
		var internal = child.find_child("InternalContainer")
		if internal != null and GS.dragged_card == internal:
			GS.clear_drag()
		remove_child(child)
		child.queue_free()
	_views.clear()
	_card_bytes.clear()
	_mode = ""

# Shared measurement for custom card layouts; each caller supplies its own fallback.
func _first_card_dimensions(fallback: Vector2) -> Vector2:
	for card in get_children():
		if card is Control:
			var dimensions = card.get_combined_minimum_size()
			if dimensions.x <= 0.0:
				dimensions.x = card.size.x
			if dimensions.y <= 0.0:
				dimensions.y = card.size.y
			if dimensions.x > 0.0 and dimensions.y > 0.0:
				return dimensions
	return fallback

