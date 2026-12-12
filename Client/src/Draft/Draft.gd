extends Control

# Draft pick screen. The completed pool moves to DraftDeckBuilder before match.

const TOTAL_ROUNDS := 20
const TOTAL_PICKS := TOTAL_ROUNDS * 2
const CARD_BUTTON_SIZE := Vector2(284, 394)
const CARD_VIEW_SIZE := Vector2(260, 364)
const PICK_STYLE = preload("res://assets/ui/kit/styles/ui_panel_card_slot.tres")
const PICK_HOVER_STYLE = preload("res://assets/ui/kit/styles/ui_btn_primary_hover.tres")
const PICK_DISABLED_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const PICK_ROW_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const PICK_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const FACTION_ACCENTS := {
	"B": Color("#7CC0E4"),
	"G": Color("#84C497"),
	"P": Color("#C49CDC"),
	"R": Color("#E07870"),
	"Y": Color("#E2BE6A"),
}

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const DeckAnalyticsPanel = preload("res://src/DeckBuilder/DeckAnalyticsPanel.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
const BASE_MARGIN_H := 48.0
const BASE_MARGIN_V := 38.0

@onready var margins_container: MarginContainer = $Margins
@onready var status_label: Label = $Margins/Layout/Body/ChoicesPanel/ChoicesMargin/ChoicesLayout/Status
@onready var progress_label: Label = $Margins/Layout/Body/ChoicesPanel/ChoicesMargin/ChoicesLayout/Progress
@onready var instructions_label: Label = $Margins/Layout/Body/ChoicesPanel/ChoicesMargin/ChoicesLayout/Instructions
@onready var error_label: Label = $Margins/Layout/Body/ChoicesPanel/ChoicesMargin/ChoicesLayout/Error
@onready var candidate_cards: HBoxContainer = $Margins/Layout/Body/ChoicesPanel/ChoicesMargin/ChoicesLayout/ChoicesCenter/CandidateCards
@onready var picked_count: Label = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/PickedCount
@onready var deck_scroll: ScrollContainer = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/DeckScroll
@onready var deck_list: VBoxContainer = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/DeckScroll/DeckList
@onready var retry_button: Button = $Margins/Layout/Body/DeckPanel/DeckMargin/DeckLayout/Retry

var _draft_state
var _ai_draft := false
var _submitted := false
var _pick_buttons: Array[Button] = []
var _candidate_by_id := {}
var _picked_cards := []
var _picked_card_ids: Array[String] = []
var _candidate_touch := {}
var _touch_ring: CanvasLayer
var _pick_timer_label: Label
var _deck_analytics_panel: PanelContainer
var _pick_deadline_unix_ms: int = 0
var _pick_timeout_seconds: int = 0
var _reconnecting_draft: bool = false

func _ready() -> void:
	var resume_draft_id: String = str(GS.draft_id)
	var resume_player_id: String = str(GS.playerId)
	_reconnecting_draft = not resume_draft_id.is_empty() and not resume_player_id.is_empty() \
		and (GS.gameType == GS.Types.GameType.P2_DRAFT or GS.gameType == GS.Types.GameType.AI_DRAFT)
	GS.close_connections()
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	if _reconnecting_draft:
		_ai_draft = GS.gameType == GS.Types.GameType.AI_DRAFT
		GS.queue_type = GS.gameType
		GS.draft_id = resume_draft_id
		GS.gameId = resume_draft_id
		GS.playerId = resume_player_id
	else:
		_ai_draft = GS.queue_type == GS.Types.GameType.AI_DRAFT
		GS.queue_type = GS.Types.GameType.AI_DRAFT if _ai_draft else GS.Types.GameType.P2_DRAFT
		GS.draft_id = ""
	GS.game_decklist = []
	GS.is_waiting = true
	_ensure_pick_timer_label()
	_ensure_analytics_panel()
	if _reconnecting_draft:
		status_label.text = "Reconnecting to active draft..."
	elif preload("res://src/Runs/RunStateStore.gd").is_draft_for_tournament_run():
		status_label.text = "Preparing 7-Win Draft Run (%s)" % ("vs AI" if _ai_draft else "PvP Pod")
	elif _ai_draft:
		status_label.text = "Preparing AI draft"
	progress_label.text = "20 rounds, two picks per round"
	TouchInput.attach_touch_scroll(deck_scroll)
	O.apply_current_theme(self)
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_apply_safe_area()
	get_viewport().size_changed.connect(_apply_safe_area)
	_render_decklist([])
	if _reconnecting_draft:
		_connect_draft()
	else:
		_connect_profile()

func _ensure_analytics_panel() -> void:
	if is_instance_valid(_deck_analytics_panel) or not is_instance_valid(deck_scroll):
		return
	var deck_layout := deck_scroll.get_parent() as VBoxContainer
	if not is_instance_valid(deck_layout):
		return
	_deck_analytics_panel = DeckAnalyticsPanel.new()
	_deck_analytics_panel.compact_mode = false
	deck_layout.add_child(_deck_analytics_panel)
	deck_layout.move_child(_deck_analytics_panel, deck_scroll.get_index())

func _ensure_pick_timer_label() -> void:
	if is_instance_valid(_pick_timer_label):
		return
	var parent_node := progress_label.get_parent() if is_instance_valid(progress_label) else null
	if not is_instance_valid(parent_node):
		return
	_pick_timer_label = Label.new()
	_pick_timer_label.name = "PickTimerLabel"
	_pick_timer_label.text = ""
	_pick_timer_label.add_theme_font_override("font", PICK_FONT)
	_pick_timer_label.add_theme_font_size_override("font_size", 20)
	_pick_timer_label.add_theme_color_override("font_color", Color("#E2BE6A"))
	parent_node.add_child(_pick_timer_label)
	var idx: int = progress_label.get_index()
	parent_node.move_child(_pick_timer_label, idx + 1)

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)

func _apply_safe_area() -> void:
	if not is_instance_valid(margins_container):
		return
	var safe := TouchInput.get_safe_insets(get_viewport())
	margins_container.offset_left = BASE_MARGIN_H + float(safe["left"])
	margins_container.offset_top = BASE_MARGIN_V + float(safe["top"])
	margins_container.offset_right = -(BASE_MARGIN_H + float(safe["right"]))
	margins_container.offset_bottom = -(BASE_MARGIN_V + float(safe["bottom"]))

func _process(delta: float) -> void:
	if is_instance_valid(GS.socket):
		GS.socket._process(delta)
	if is_instance_valid(GS.gameSocket):
		GS.gameSocket._process(delta)
	_update_candidate_long_press(delta)
	_update_pick_timer_display()

func _update_pick_timer_display() -> void:
	if not is_instance_valid(_pick_timer_label):
		return
	if _pick_deadline_unix_ms <= 0 or _submitted:
		return
	var now_ms: int = int(Time.get_unix_time_from_system() * 1000.0)
	var remaining_sec: int = maxi(0, int(ceil(float(_pick_deadline_unix_ms - now_ms) / 1000.0)))
	if _pick_timeout_seconds > 0:
		_pick_timer_label.text = "PICK TIMER  %ds / %ds" % [remaining_sec, _pick_timeout_seconds]
	else:
		_pick_timer_label.text = "PICK TIMER  %ds" % remaining_sec
	if remaining_sec <= 10:
		_pick_timer_label.add_theme_color_override("font_color", Color("#E07870"))
	else:
		_pick_timer_label.add_theme_color_override("font_color", Color("#E2BE6A"))

func _update_candidate_long_press(delta: float) -> void:
	if _candidate_touch.is_empty():
		return
	if is_instance_valid(GS.bigger_popup):
		_clear_candidate_touch()
		return
	if bool(_candidate_touch.get("canceled", false)) or bool(_candidate_touch.get("long_pressed", false)):
		return
	var button: Button = _candidate_touch.get("button")
	if not is_instance_valid(button) or button.disabled:
		_clear_candidate_touch()
		return
	_candidate_touch["elapsed"] = float(_candidate_touch["elapsed"]) + delta
	var elapsed: float = float(_candidate_touch["elapsed"])
	if elapsed >= TouchInput.LONG_PRESS_RING_DELAY:
		var progress := (elapsed - TouchInput.LONG_PRESS_RING_DELAY) / maxf(0.01, TouchInput.LONG_PRESS_DURATION - TouchInput.LONG_PRESS_RING_DELAY)
		if not is_instance_valid(_touch_ring):
			_touch_ring = TouchInput.create_long_press_ring(get_tree().root if get_tree() else self)
		if is_instance_valid(_touch_ring):
			_touch_ring.update_progress(_candidate_touch["pos"], progress)
	if elapsed >= TouchInput.LONG_PRESS_DURATION:
		var preview_card = _candidate_touch["card"]
		_clear_candidate_touch()
		TouchInput.cancel_button_press(button)
		GS.show_card_preview(preview_card)

func _clear_candidate_touch() -> void:
	_candidate_touch.clear()
	if is_instance_valid(_touch_ring):
		_touch_ring.clear()

func _connect_profile() -> void:
	var socket = Websocket.new()
	GS.socket = socket
	socket.got_login_response.connect(func(): socket.joinQueue(GS.queue_type))
	socket.draft_started.connect(_on_draft_started)
	socket.connection_failed.connect(_on_profile_failed)
	socket.connect_to_server()

func _on_draft_started(draft_state) -> void:
	_draft_state = draft_state
	GS.draft_id = draft_state.get_id()
	GS.gameId = GS.draft_id
	GS.playerId = draft_state.get_playerId()
	GS.gameType = GS.queue_type
	status_label.text = "Draft AI ready" if _ai_draft else "Opponent found"
	progress_label.text = "Connecting to the draft table"
	instructions_label.text = "Your first choices are on their way."
	error_label.text = ""
	retry_button.hide()
	_connect_draft()

func _connect_draft() -> void:
	var socket = preload("res://src/Draft/DraftSocket.gd").new()
	GS.gameSocket = socket
	socket.pick_requested.connect(_on_pick_requested)
	socket.draft_completed.connect(_on_draft_completed)
	socket.connection_failed.connect(_on_draft_failed)
	socket.connect_to_server()

func _on_pick_requested(draft_state, candidates, message: String) -> void:
	# The server deck list is authoritative for completed picks. A submitted
	# card is shown locally as pending until the next offer arrives.
	_draft_state = draft_state
	_submitted = false
	error_label.text = ""
	retry_button.hide()
	var count := _count_picks(draft_state.get_decklist())
	var round_number: int = int(draft_state.get_round_number())
	if round_number <= 0:
		round_number = floori(float(count) / 2.0) + 1
	var pick_number: int = int(draft_state.get_pick_in_round())
	if pick_number <= 0:
		pick_number = count % 2 + 1
	_pick_timeout_seconds = int(draft_state.get_pick_timeout_seconds())
	var server_deadline: int = int(draft_state.get_pick_deadline_epoch_ms())
	var server_remaining: int = int(draft_state.get_pick_remaining_seconds())
	if server_deadline > 0:
		_pick_deadline_unix_ms = server_deadline
	elif server_remaining > 0:
		_pick_deadline_unix_ms = int(Time.get_unix_time_from_system() * 1000.0) + server_remaining * 1000
	else:
		_pick_deadline_unix_ms = 0
	status_label.text = "Choose a card"
	progress_label.text = "ROUND %d / %d     PICK %d / 2" % [round_number, TOTAL_ROUNDS, pick_number]
	var base_msg: String = message if not message.is_empty() else "Choose one of the cards below."
	if bool(draft_state.get_auto_picked()):
		instructions_label.text = "Previous pick auto-selected on timer expiry. " + base_msg
	else:
		instructions_label.text = base_msg
	_update_pick_timer_display()
	_render_decklist(draft_state.get_decklist())
	_clear_candidates()
	candidate_cards.show()
	for card in candidates:
		_add_candidate(card)
	if candidates.is_empty():
		_on_draft_failed("The draft offer did not contain any cards.")

func _add_candidate(card) -> void:
	_candidate_by_id[card.get_id()] = card
	var button := Button.new()
	button.name = "Pick_%s" % card.get_id().replace("-", "")
	button.custom_minimum_size = CARD_BUTTON_SIZE
	button.add_theme_stylebox_override("normal", PICK_STYLE)
	button.add_theme_stylebox_override("hover", PICK_HOVER_STYLE)
	button.add_theme_stylebox_override("pressed", PICK_HOVER_STYLE)
	button.add_theme_stylebox_override("disabled", PICK_DISABLED_STYLE)
	button.pressed.connect(_on_pick_pressed.bind(button, card.get_id(), card.get_name()))
	button.gui_input.connect(_on_candidate_input.bind(button, card))
	candidate_cards.add_child(button)
	_pick_buttons.append(button)
	var view = GS.CardScene.instantiate()
	view.name = "DraftCard"
	view.setup(card)
	_set_mouse_filter_ignore_recursive(view)
	button.add_child(view)
	view.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
	view.position = Vector2(12, 12)
	view.size = CARD_VIEW_SIZE

func _on_candidate_input(event: InputEvent, button: Button, card) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_desktop_right_event(event):
		if event.pressed:
			GS.show_card_preview(card)
		else:
			GS.close_bigger_popup()
		return
	if event is InputEventScreenTouch and event.pressed:
		if not _candidate_touch.is_empty() and int(_candidate_touch["index"]) != event.index:
			_clear_candidate_touch()
			return
		var global_pos := TouchInput.to_viewport_position(button, event.position)
		_candidate_touch = {
			"index": event.index,
			"button": button,
			"card": card,
			"start": global_pos,
			"pos": global_pos,
			"elapsed": 0.0,
			"long_pressed": false,
			"canceled": false,
		}

func _input(event: InputEvent) -> void:
	if _candidate_touch.is_empty():
		return
	var tracked_index: int = int(_candidate_touch["index"])
	if event is InputEventScreenDrag and event.index == tracked_index:
		TouchInput.record_pointer_event(event)
		_candidate_touch["pos"] = event.position
		if event.position.distance_to(_candidate_touch["start"]) >= TouchInput.DRAG_THRESHOLD:
			_candidate_touch["canceled"] = true
			if is_instance_valid(_touch_ring):
				_touch_ring.clear()
			var button: Button = _candidate_touch.get("button")
			if is_instance_valid(button):
				TouchInput.cancel_button_press(button)
	elif event is InputEventScreenTouch:
		TouchInput.record_pointer_event(event)
		if event.pressed and event.index != tracked_index:
			_clear_candidate_touch()
		elif event.index == tracked_index and (not event.pressed or TouchInput.is_touch_canceled(event)):
			if TouchInput.is_touch_canceled(event):
				var button: Button = _candidate_touch.get("button")
				if is_instance_valid(button):
					TouchInput.cancel_button_press(button)
			_clear_candidate_touch()

func _set_mouse_filter_ignore_recursive(node: Node) -> void:
	if node is Control:
		node.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for child in node.get_children():
		_set_mouse_filter_ignore_recursive(child)

func _on_pick_pressed(button: Button, card_id: String, card_name: String) -> void:
	if TouchInput.consume_suppressed_press(button):
		return
	if _submitted or not is_instance_valid(GS.gameSocket):
		return
	var error = GS.gameSocket.pick_card(card_id)
	if error != OK:
		_on_draft_failed("Could not pick %s: %s" % [card_name, error_string(error)])
		return
	if _candidate_by_id.has(card_id) and not _picked_card_ids.has(card_id):
		_picked_cards.append(_candidate_by_id[card_id])
		_picked_card_ids.append(card_id)
	_submitted = true
	for pick_button in _pick_buttons:
		pick_button.disabled = true
	status_label.text = "Picked %s" % card_name
	instructions_label.text = "Waiting for the next offer." if _ai_draft else "Waiting for the other player to pick."
	var pending_count := _count_picks(_draft_state.get_decklist()) + 1
	picked_count.text = "%d / %d cards (pending)" % [pending_count, TOTAL_PICKS]
	_add_deck_line("Pending: %s" % card_name, true)

func _on_draft_completed(draft_state) -> void:
	# The server's decklist is the authoritative pool; card snapshots provide
	# visuals, while DeckBuilder in draft mode decides which copies to submit.
	GS.draft_id = draft_state.get_id()
	GS.draft_pool_decklist = draft_state.get_decklist().duplicate()
	GS.draft_pool_cards = _picked_cards.duplicate()
	GS.draft_is_ai = _ai_draft
	get_tree().change_scene_to_file("res://src/DeckBuilder/DeckBuilder.tscn")

func _resolve_pick_display_name(card_key: String) -> String:
	var card_class: String = card_key.get_slice(".", 1)
	for picked_card in _picked_cards:
		if CS.canonical_card_key(picked_card) == card_key or CS.sanitize_card_name(picked_card.get_name()) == card_class:
			return picked_card.get_name()
	if GS.preview_catalogue.is_empty():
		var data = JSON.parse_string(FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json"))
		if data is Dictionary and data.get("cards") is Array:
			GS.preview_catalogue = data.cards
	for entry in GS.preview_catalogue:
		if entry is Dictionary and str(entry.get("id", "")) == card_key:
			return str(entry.get("name", card_class))
	return card_class.to_snake_case().replace("_", " ").capitalize()

func _render_decklist(lines: Array) -> void:
	# Sort rows by color for scanning while preserving the server's card keys.
	for child in deck_list.get_children():
		child.queue_free()
	var count := _count_picks(lines)
	picked_count.text = "%d / %d cards" % [count, TOTAL_PICKS]
	if is_instance_valid(_deck_analytics_panel):
		_deck_analytics_panel.update_from_lines(lines)
	if lines.is_empty():
		_add_deck_line("Your picks will appear here.", true)
		return
	var sorted_lines := lines.duplicate()
	sorted_lines.sort_custom(_sort_draft_lines)
	for line in sorted_lines:
		var quantity := maxi(1, int(line.get_slice(";", 0)))
		var card_key: String = str(line).get_slice(";", 1)
		var display_name := _resolve_pick_display_name(card_key)
		_add_pick_row(card_key, display_name, quantity)

func _sort_draft_lines(a: String, b: String) -> bool:
	var color_a := _draft_color_key(a.get_slice(";", 1).get_slice(".", 1))
	var color_b := _draft_color_key(b.get_slice(";", 1).get_slice(".", 1))
	return color_a < color_b if color_a != color_b else a.get_slice(";", 1) < b.get_slice(";", 1)

func _draft_color_key(card_class: String) -> String:
	for picked_card in _picked_cards:
		if CS.sanitize_card_name(picked_card.get_name()) == card_class:
			var costs = picked_card.get_knowledgeCost()
			if not costs.is_empty():
				return CS.to_knowledge_string(costs[0].get_knowledge())
	return "Z"

func _add_pick_row(card_key: String, display_name: String, quantity: int) -> void:
	var color_code := _draft_color_key(card_key.get_slice(".", 1))
	var panel := PanelContainer.new()
	panel.custom_minimum_size.y = 36
	panel.mouse_filter = Control.MOUSE_FILTER_STOP
	var tm := preload("res://src/Themes/ThemeManager.gd")
	var accent: Color = FACTION_ACCENTS.get(color_code, Color("#636E77"))
	var style: StyleBoxTexture = tm.make_textured_pill(Color.WHITE.lerp(accent, 0.22), 8.0, 4.0)
	panel.add_theme_stylebox_override("panel", style)
	deck_list.add_child(panel)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 6)
	panel.add_child(row)
	var qty_label := Label.new()
	qty_label.text = "%dx" % quantity
	qty_label.custom_minimum_size.x = 26.0
	qty_label.add_theme_font_override("font", PICK_FONT)
	qty_label.add_theme_font_size_override("font_size", 16)
	qty_label.add_theme_color_override("font_color", Color("#C8A24B"))
	row.add_child(qty_label)
	if color_code != "Z":
		var icon := TextureRect.new()
		icon.texture = load(CS.text_icons["{%s}" % color_code])
		icon.custom_minimum_size = Vector2(18, 18)
		icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		row.add_child(icon)
	var label := Label.new()
	label.text = display_name
	label.tooltip_text = display_name
	label.clip_text = true
	label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	label.add_theme_font_size_override("font_size", 16)
	row.add_child(label)
	DeckRowPreviewHelper.attach(panel, card_key, true, true)

func _add_deck_line(value: String, muted := false) -> void:
	var label := Label.new()
	label.text = value
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	label.add_theme_font_size_override("font_size", 18)
	if muted:
		label.add_theme_color_override("font_color", Color("#879090"))
	deck_list.add_child(label)

func _count_picks(lines: Array) -> int:
	var count := 0
	for line in lines:
		count += int(line.get_slice(";", 0))
	return count

func _clear_candidates() -> void:
	_pick_buttons.clear()
	_candidate_by_id.clear()
	for child in candidate_cards.get_children():
		child.queue_free()

func _on_back_pressed() -> void:
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func _on_retry_pressed() -> void:
	retry_button.hide()
	error_label.text = ""
	if _draft_state == null:
		get_tree().reload_current_scene()
		return
	if is_instance_valid(GS.gameSocket):
		GS.gameSocket.close()
		GS.gameSocket.queue_free()
	status_label.text = "Reconnecting to draft"
	_connect_draft()

func _on_profile_failed(reason: String) -> void:
	if _draft_state == null:
		_on_draft_failed(reason)
	else:
		error_label.text = "Profile connection lost. Your draft connection is still active."

func _on_draft_failed(reason: String) -> void:
	status_label.text = "Connection interrupted"
	error_label.text = reason
	retry_button.show()
	for button in _pick_buttons:
		button.disabled = true

func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		_on_back_pressed()

func _unhandled_key_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
		_on_back_pressed()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	_clear_candidate_touch()
	if is_instance_valid(_touch_ring):
		_touch_ring.queue_free()
		_touch_ring = null
	GS.close_connections()
