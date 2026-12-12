extends GridContainer

# Paged collection grid. Filtering happens before pagination so page bounds
# and the empty state reflect the currently visible subset.

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")

var page = 0
var max_page = 0
var card_count = 8
var filters = []
var filter_text = ""
var set_filter := "all"
var keyword_filter := ""
var subtype_filter := ""
var cost_filter := "all"
var min_attack_filter := -1
var min_health_filter := -1
var _swipe_touch_index := -1
var _swipe_start := Vector2.ZERO
var _swipe_consumed := false

func _ready():
	_update_grid_density()
	get_window().size_changed.connect(_update_grid_density)

func _input(event: InputEvent) -> void:
	if not is_visible_in_tree() or is_instance_valid(GS.bigger_popup):
		_swipe_touch_index = -1
		_swipe_consumed = false
		return
	if event is InputEventScreenTouch:
		TouchInput.record_pointer_event(event)
		if event.pressed:
			if _swipe_touch_index != -1 and event.index != _swipe_touch_index:
				_swipe_touch_index = -1
				_swipe_consumed = false
				return
			if _swipe_touch_index == -1 and TouchInput.control_canvas_rect(self).has_point(event.position):
				_swipe_touch_index = event.index
				_swipe_start = event.position
				_swipe_consumed = false
		elif event.index == _swipe_touch_index:
			var canceled := TouchInput.is_touch_canceled(event)
			var delta: Vector2 = event.position - _swipe_start
			var already_consumed := _swipe_consumed
			_swipe_touch_index = -1
			_swipe_consumed = false
			if not canceled and not already_consumed and absf(delta.x) >= TouchInput.SWIPE_THRESHOLD \
					and absf(delta.x) > absf(delta.y) * 1.4:
				_turn_page_by_swipe(-1 if delta.x > 0.0 else 1)
				get_viewport().set_input_as_handled()
	elif event is InputEventScreenDrag and event.index == _swipe_touch_index and not _swipe_consumed:
		TouchInput.record_pointer_event(event)
		var delta: Vector2 = event.position - _swipe_start
		if absf(delta.x) >= TouchInput.SWIPE_THRESHOLD and absf(delta.x) > absf(delta.y) * 1.4:
			_swipe_consumed = true
			_turn_page_by_swipe(-1 if delta.x > 0.0 else 1)
			get_viewport().set_input_as_handled()

func _turn_page_by_swipe(direction: int) -> void:
	var next_page := clampi(page + direction, 0, max_page)
	if next_page != page:
		page = next_page
		populate()

func _update_grid_density():
	# Display larger, effortlessly readable cards: 4x2 (8 per page) on desktop, 3x2 (6) on narrow windows.
	var compact = get_window().size.x < 1280 or get_window().size.y < 760
	var next_columns = 3 if compact else 4
	var next_card_count = 6 if compact else 8
	if columns == next_columns and card_count == next_card_count:
		return
	columns = next_columns
	card_count = next_card_count
	if not GS.collection.is_empty():
		populate()

func clear_deep_filters() -> void:
	set_filter = "all"
	keyword_filter = ""
	subtype_filter = ""
	cost_filter = "all"
	min_attack_filter = -1
	min_health_filter = -1
	filter_text = ""
	page = 0

func _card_flavor_text(card) -> String:
	if card == null:
		return ""
	if card.has_method("get_flavor_text"):
		var direct := str(card.get_flavor_text()).strip_edges()
		if not direct.is_empty():
			return direct
	var key := CS.canonical_card_key(card)
	var entry := DeckRowPreviewHelper.get_catalogue_entry(key)
	return str(entry.get("flavorText", "")).strip_edges()

func contains_text(card) -> bool:
	var query: String = filter_text.to_lower()
	if query.is_empty():
		return true
	if card.get_name().to_lower().contains(query):
		return true
	if card.get_description().to_lower().contains(query):
		return true
	if _card_flavor_text(card).to_lower().contains(query):
		return true
	for st in card.get_subtypes():
		if str(st).to_lower().contains(query):
			return true
	for kw in card.get_abilityKeywords():
		if str(kw).to_lower().contains(query):
			return true
	for nkw in card.get_numberedKeywords():
		if str(nkw.get_name()).to_lower().contains(query):
			return true
	return false

func matches_set_filter(card) -> bool:
	if set_filter == "all" or set_filter.is_empty():
		return true
	return str(card.get_set()).to_lower() == set_filter

func matches_keyword_filter(card) -> bool:
	if keyword_filter.is_empty():
		return true
	var target := keyword_filter.to_lower()
	for kw in card.get_abilityKeywords():
		if str(kw).to_lower() == target:
			return true
	for nkw in card.get_numberedKeywords():
		if int(nkw.get_value()) > 0 and str(nkw.get_name()).to_lower() == target:
			return true
	return false

func matches_subtype_filter(card) -> bool:
	if subtype_filter.is_empty():
		return true
	var target := subtype_filter.to_lower()
	for st in card.get_subtypes():
		if str(st).to_lower() == target:
			return true
	return false

func matches_cost_filter(card) -> bool:
	if cost_filter == "all" or cost_filter.is_empty():
		return true
	var cost_str := str(card.get_cost()).strip_edges()
	var cost_int := cost_str.to_int() if cost_str.is_valid_int() else 0
	if cost_filter == "6+":
		return cost_int >= 6
	if cost_filter.is_valid_int():
		return cost_int == cost_filter.to_int()
	return true

func matches_stats_filter(card) -> bool:
	if min_attack_filter < 0 and min_health_filter < 0:
		return true
	if not card.get_types().has("Unit"):
		return false
	var combat = null
	if card.has_method("get_combat"):
		combat = card.get_combat()
	elif card.has_method("get_damagable") and card.get_damagable() != null:
		combat = card.get_damagable().get_combat()
	if combat == null:
		return false
	var atk := int(combat.get_attack())
	var hp := int(combat.get_health())
	if min_attack_filter >= 0 and atk < min_attack_filter:
		return false
	if min_health_filter >= 0 and hp < min_health_filter:
		return false
	return true

func get_filtered_collection() -> Array:
	var coll = GS.collection
	for f in filters:
		coll = coll.filter(f)
	if set_filter != "all" and not set_filter.is_empty():
		coll = coll.filter(matches_set_filter)
	if not keyword_filter.is_empty():
		coll = coll.filter(matches_keyword_filter)
	if not subtype_filter.is_empty():
		coll = coll.filter(matches_subtype_filter)
	if cost_filter != "all" and not cost_filter.is_empty():
		coll = coll.filter(matches_cost_filter)
	if min_attack_filter >= 0 or min_health_filter >= 0:
		coll = coll.filter(matches_stats_filter)
	if filter_text:
		coll = coll.filter(contains_text)
	return coll

func has_active_filters() -> bool:
	return not filter_text.is_empty() \
		or not filters.is_empty() \
		or set_filter != "all" \
		or not keyword_filter.is_empty() \
		or not subtype_filter.is_empty() \
		or cost_filter != "all" \
		or min_attack_filter >= 0 \
		or min_health_filter >= 0

func populate():
	# Clamp the old page after filtering; keep placeholder slots in the final row
	# so the grid height does not jump between pages.
	clear()
	var coll := get_filtered_collection()
	max_page = maxi(0, ceili(float(coll.size()) / card_count) - 1)
	page = clampi(page, 0, max_page)
	var empty_state = get_parent().get_node_or_null("EmptyState") if get_parent() else null
	if empty_state:
		empty_state.visible = coll.is_empty()
		empty_state.text = "No cards found. Clear search or filters." if has_active_filters() else "No cards available."
	var builder = find_parent("DeckBuilder")
	if is_instance_valid(builder) and builder.has_method("update_page_status"):
		builder.update_page_status(page, max_page)
	if coll.is_empty():
		return
	var visible_cards = coll.slice(page*card_count, (page+1)*card_count)
	var card_script = preload("res://src/DeckBuilder/DeckBuilderCollectionCard.gd")
	for card in visible_cards:
		var c = GS.CollectionCardScene.instantiate()
		c.set_script(card_script)
		c.setup(card)
		add_child(c)
	# Keep the final row at the same height as all other pages.
	for i in range(card_count - visible_cards.size()):
		var slot := Control.new()
		slot.custom_minimum_size = Vector2(180, 252)
		slot.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		slot.size_flags_vertical = Control.SIZE_EXPAND_FILL
		slot.mouse_filter = Control.MOUSE_FILTER_IGNORE
		add_child(slot)
	if is_instance_valid(builder) and builder.has_method("_refresh_collection_draft_badges"):
		builder.call("_refresh_collection_draft_badges")

func clear():
	for child in get_children():
		remove_child(child)
		child.queue_free()
