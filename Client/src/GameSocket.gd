extends Node

class_name GameSocket

const Transport = preload("res://src/GlobalScripts/SocketTransport.gd")
const DeltaApplier = preload("res://src/GlobalScripts/GameStateDeltaApplier.gd")

# Match endpoint adapter. UI actions become ClientGameMessage protobufs; incoming
# ServerGameMessages update the snapshot or start a server-driven decision flow.

var _client = WebSocketPeer.new()
var _write_mode = WebSocketPeer.WRITE_MODE_BINARY
var _polling = false
var _should_authenticate = false
var _auth_sent = false
var _game_ended = false
var _reveal_count = 0
var _last_revision: int = 0
var _resync_in_flight: bool = false
var _latest_state = null
var _optional_choice_dialog: ConfirmationDialog
var _forecast_dialog: ConfirmationDialog

signal update_game_state(new_state)
signal game_ended(win)
signal decision_requested(kind, request)
signal connection_failed(reason)
signal tutorial_state_updated(update)

func sync_baseline_from_state(state) -> void:
	if state == null:
		return
	_latest_state = state
	if state.has_method("get_revision") and state.get_revision() > 0:
		_last_revision = state.get_revision()
	_resync_in_flight = false

func request_resync(reason: String = "revision_gap"):
	if _resync_in_flight:
		return OK
	_resync_in_flight = true
	GS.is_waiting = true
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var req = cm.new_requestResync()
	req.set_lastKnownRevision(_last_revision)
	req.set_reason(reason)
	return send_message(cm)

func play_card(id, use_free_play = null):
	# Free-play credits require an explicit choice when the card can also be paid for.
	if use_free_play == null:
		var player = GS.gameState.get_player() if GS.gameState else null
		if player and player.get_freePlayCredits() > 0:
			var card_name = "this card"
			var can_pay_energy = true
			for card in player.get_hand():
				if card.get_id() == id:
					card_name = card.get_name()
					if card.get_cost().is_valid_int():
						can_pay_energy = player.get_energy() >= int(card.get_cost())
					break
			var dialog = ConfirmationDialog.new()
			dialog.title = "Play card"
			dialog.dialog_text = "Use one free play for %s?" % card_name
			dialog.ok_button_text = "Play for free"
			if can_pay_energy:
				dialog.add_button("Pay essence", true, "pay_energy")
			(Engine.get_main_loop() as SceneTree).current_scene.add_child(dialog)
			dialog.confirmed.connect(func():
				play_card(id, true)
				dialog.queue_free()
			)
			dialog.custom_action.connect(func(action):
				if action == "pay_energy":
					play_card(id, false)
					dialog.queue_free()
			)
			dialog.canceled.connect(func():
				SS.clear_selection_data()
				dialog.queue_free()
			)
			dialog.popup_centered()
			return
		use_free_play = false
	print("Sending Play Card: ", id)
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var jq = cm.new_playCard()
	jq.set_cardId(id)
	jq.set_useFreePlay(use_free_play)
	_append_selected_targets(jq)
	SS.clear_selection_data()
	send_message(cm)

func activate_card(id):
	print("Sending Activate Card: ", id)
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var jq = cm.new_activateCard()
	jq.set_cardId(id)
	jq.set_abilityId(SS.selection_ability_id)
	_append_selected_targets(jq)
	SS.clear_selection_data()
	send_message(cm)

func study_card(id):
	print("Sending Study Card: ", id)
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var jq = cm.new_studyCard()
	jq.set_cardId(id)
	if SS.selected_single.size() > 0:
		jq.set_selectedKnowledge(SS.selected_single[0])
	SS.clear_selection_data()
	send_message(cm)

func keep():
	print("Sending Keep")
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	cm.new_keep()
	send_message(cm)

func redraw():
	print("Sending Redraw")
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	cm.new_redraw()
	send_message(cm)

func pass_():
	print("Sending Pass")
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	cm.new_pass()
	send_message(cm)

func select_attackers():
	print("Sending Attackers: ")
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var jq = cm.new_selectAttackers()
	for a in SS.selected_single:
		var att = jq.add_attackers()
		att.set_attackerId(a)
		att.set_attacksTo(GS.gameState.get_opponent().get_id())
	SS.clear_selection_data()
	send_message(cm)

func select_blockers():
	print("Sending Blockers: ")
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var jq = cm.new_selectBlockers()
	for a in SS.selected.values():
		var att = jq.add_blockers()
		att.set_blockerId(a[0].card.get_id())
		att.set_blockedBy(a[1].card.get_id())
	SS.clear_selection_data()
	send_message(cm)

func select_from():
	print("Sending SelectFrom: ")
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var jq = cm.new_selectFromResponse()
	jq.set_messageType(SS.select_from_type)
	jq.set_decisionId(SS.selection_decision_id)
	for a in SS.selected_single:
		jq.add_selected(a)
	GS.clear_popup()
	SS.clear_selection_data()
	send_message(cm)

func send_tutorial_control(action: int, target_scenario_id: String = ""):
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var ctrl = cm.new_tutorialControl()
	ctrl.set_action(action)
	if not target_scenario_id.is_empty():
		ctrl.set_targetScenarioId(target_scenario_id)
	return send_message(cm)

func decode_proto_message(data):
	# The server is authoritative: every branch either publishes its new snapshot
	# or configures the UI to answer the included decision request.
	var message = GS.ServerGameMessages.ServerGameMessage.new()
	var result_code = message.from_bytes(data)
	if result_code != GS.ServerGameMessages.PB_ERR.NO_ERRORS:
		_fail("Could not read match update (protocol error %d)." % result_code)
		return

	GS.is_waiting = GS.is_spectating_ai_match
	GS.pending_decision = ""
	GS.connection_error = ""
	if message.has_updateGameStateP():
		var lr = message.get_updateGameStateP()
		sync_baseline_from_state(lr.get_game())
		update_game_state.emit(lr.get_game())

	elif message.has_applyGameStateDeltaP():
		var delta = message.get_applyGameStateDeltaP().get_delta()
		if delta == null:
			request_resync("empty_delta")
			return
		if not GS.gameId.is_empty() and delta.get_gameId() != GS.gameId:
			return
		if _last_revision > 0 and delta.get_newRevision() <= _last_revision:
			return
		var base_state = _latest_state if _latest_state != null else GS.gameState
		if base_state == null or _last_revision == 0 or delta.get_baseRevision() != _last_revision:
			request_resync("revision_gap")
			return
		var next_state = DeltaApplier.apply(base_state, delta)
		if next_state == null:
			request_resync("apply_error")
			return
		sync_baseline_from_state(next_state)
		update_game_state.emit(next_state)

	elif message.has_tutorialStateUpdate():
		tutorial_state_updated.emit(message.get_tutorialStateUpdate())

	elif message.has_selectFrom():
		# SelectionState owns the current target group and completion callback.
		var lr = message.get_selectFrom()
		sync_baseline_from_state(lr.get_game())
		GS.gameState = lr.get_game()
		GS.clear_popup()
		SS.clear_selection_data()
		SS.callback = select_from
		SS.select_from_type = lr.get_messageType()
		SS.selection_decision_id = lr.get_decisionId()
		SS.selection_candidates = lr.get_candidates()
		SS.process_selection(lr.get_targets())
		update_game_state.emit(lr.get_game())

	elif message.has_revealCards():
		var lr = message.get_revealCards()
		sync_baseline_from_state(lr.get_game())
		GS.gameState = lr.get_game()
		GS.clear_popup()
		GS.popup_cards = lr.get_cards()
		GS.popup_message = lr.get_messageP()
		GS.popup_discard_pile = true
		SFX.play(&"card_reveal")
		update_game_state.emit(lr.get_game())
		if GS.is_spectating_ai_match:
			_reveal_count += 1
			var current_reveal = _reveal_count
			var reveal_message = GS.popup_message
			var tree := _resolve_scene_tree()
			if tree != null:
				tree.create_timer(2.5).timeout.connect(func():
					if _reveal_count == current_reveal and GS.popup_message == reveal_message:
						GS.clear_popup()
				)

	elif message.has_gameEnd():
		var lr = message.get_gameEnd()
		sync_baseline_from_state(lr.get_game())
		if GS.gameType != GS.Types.GameType.TUTORIAL:
			_game_ended = true
			GS.is_waiting = true
		update_game_state.emit(lr.get_game())
		SFX.finish_match(lr.get_game().get_id(), lr.get_win(), lr.get_reason())
		game_ended.emit(lr.get_win())

	# These schema features have no complete decision UI in this client yet.
	# Surface them explicitly, preserve the snapshot, and prevent accidental passes.
	elif message.has_orderCards():
		var order_request = message.get_orderCards()
		if order_request.get_forecast():
			sync_baseline_from_state(order_request.get_game())
			GS.gameState = order_request.get_game()
			SFX.play(&"card_reveal")
			update_game_state.emit(order_request.get_game())
			_show_forecast_decision(order_request)
		else:
			request_decision("orderCards", order_request)
	elif message.has_selectXValue():
		request_decision("selectXValue", message.get_selectXValue())
	elif message.has_assignDamage():
		request_decision("assignDamage", message.get_assignDamage())
	elif message.has_selectKnowledge():
		request_decision("selectKnowledge", message.get_selectKnowledge())
	elif message.has_optionalReplacementChoice():
		_show_optional_replacement_choice(message.get_optionalReplacementChoice())
	elif message.has_pickCard():
		request_decision("pickCard", message.get_pickCard())
	else:
		_fail("Received a match message without a supported payload.")

func _resolve_scene_tree() -> SceneTree:
	if is_inside_tree():
		return get_tree()
	if GS != null and GS.is_inside_tree():
		return GS.get_tree()
	var main_loop = Engine.get_main_loop()
	if main_loop is SceneTree:
		return main_loop as SceneTree
	return null

func _dismiss_dialog(dialog: Window) -> void:
	if not is_instance_valid(dialog):
		return
	dialog.exclusive = false
	dialog.hide()
	dialog.queue_free()

func _show_optional_replacement_choice(request):
	if request.get_abilityText().strip_edges().is_empty() or request.get_eventSummary().strip_edges().is_empty():
		_fail("Optional replacement choice is missing its description.")
		return
	sync_baseline_from_state(request.get_game())
	GS.gameState = request.get_game()
	GS.pending_decision = "optionalReplacementChoice"
	GS.is_waiting = true
	update_game_state.emit(request.get_game())
	_dismiss_dialog(_optional_choice_dialog)
	_optional_choice_dialog = null
	var tree := _resolve_scene_tree()
	if tree == null or tree.root == null:
		_fail("Cannot display optional replacement choice without an active scene tree.")
		return
	var dialog = ConfirmationDialog.new()
	_optional_choice_dialog = dialog
	dialog.title = "Optional replacement"
	dialog.dialog_text = request.get_abilityText() + "\n\nProposed event: " + request.get_eventSummary()
	dialog.ok_button_text = "Apply"
	dialog.cancel_button_text = "Decline"
	dialog.confirmed.connect(func(): _answer_optional_replacement_choice(request, true))
	dialog.canceled.connect(func(): _answer_optional_replacement_choice(request, false))
	tree.root.add_child(dialog)
	dialog.popup_centered()

func _answer_optional_replacement_choice(request, apply: bool):
	if not is_instance_valid(_optional_choice_dialog):
		return
	_dismiss_dialog(_optional_choice_dialog)
	_optional_choice_dialog = null
	var response = GS.ClientGameMessages.ClientGameMessage.new()
	var choice = response.new_optionalReplacementChoiceResponse()
	choice.set_decisionId(request.get_decisionId())
	choice.set_abilityId(request.get_abilityId())
	choice.set_answer(GS.ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_APPLY if apply else GS.ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_DECLINE)
	send_message(response)

func _show_forecast_decision(request):
	# Only the requesting player sees these private inspected cards.
	GS.pending_decision = "forecast"
	GS.is_waiting = true
	_dismiss_dialog(_forecast_dialog)
	_forecast_dialog = null
	var tree := _resolve_scene_tree()
	if tree == null or tree.root == null:
		_fail("Cannot display Forecast decision without an active scene tree.")
		return
	var top_cards: Array = []
	for card in request.get_cardsToOrder():
		top_cards.append(card)
	var bottom_cards: Array = []
	var dialog = ConfirmationDialog.new()
	_forecast_dialog = dialog
	dialog.title = "Forecast"
	dialog.dialog_text = ""
	dialog.ok_button_text = "Confirm Order"
	dialog.get_cancel_button().hide()
	dialog.min_size = Vector2i(540, 440)
	var layout = VBoxContainer.new()
	layout.add_theme_constant_override("separation", 6)
	dialog.add_child(layout)
	var prompt_label = Label.new()
	prompt_label.text = "Order cards on top; move any cards to the bottom."
	layout.add_child(prompt_label)
	var top_label = Label.new()
	top_label.text = "Top (first card is drawn next)"
	layout.add_child(top_label)
	var top_list = ItemList.new()
	top_list.custom_minimum_size = Vector2(480, 115)
	layout.add_child(top_list)
	var bottom_label = Label.new()
	bottom_label.text = "Bottom (in listed order)"
	layout.add_child(bottom_label)
	var bottom_list = ItemList.new()
	bottom_list.custom_minimum_size = Vector2(480, 115)
	layout.add_child(bottom_list)
	top_list.item_selected.connect(func(_idx): bottom_list.deselect_all())
	bottom_list.item_selected.connect(func(_idx): top_list.deselect_all())
	var actions = HBoxContainer.new()
	layout.add_child(actions)
	var redraw = func():
		top_list.clear()
		bottom_list.clear()
		for card in top_cards:
			top_list.add_item(card.get_name())
		for card in bottom_cards:
			bottom_list.add_item(card.get_name())
	var to_bottom = Button.new()
	to_bottom.text = "Move to bottom"
	actions.add_child(to_bottom)
	to_bottom.pressed.connect(func():
		var selected = top_list.get_selected_items()
		if selected.is_empty(): return
		bottom_cards.append(top_cards.pop_at(selected[0]))
		redraw.call()
	)
	var to_top = Button.new()
	to_top.text = "Move to top"
	actions.add_child(to_top)
	to_top.pressed.connect(func():
		var selected = bottom_list.get_selected_items()
		if selected.is_empty(): return
		top_cards.append(bottom_cards.pop_at(selected[0]))
		redraw.call()
	)
	var up = Button.new()
	up.text = "Up"
	actions.add_child(up)
	up.pressed.connect(func():
		var items = top_cards if not top_list.get_selected_items().is_empty() else bottom_cards
		var selected = top_list.get_selected_items() if items == top_cards else bottom_list.get_selected_items()
		if selected.is_empty() or selected[0] == 0: return
		var index = selected[0]
		var item = items.pop_at(index)
		items.insert(index - 1, item)
		redraw.call()
		if items == top_cards: top_list.select(index - 1)
		else: bottom_list.select(index - 1)
	)
	var down = Button.new()
	down.text = "Down"
	actions.add_child(down)
	down.pressed.connect(func():
		var items = top_cards if not top_list.get_selected_items().is_empty() else bottom_cards
		var selected = top_list.get_selected_items() if items == top_cards else bottom_list.get_selected_items()
		if selected.is_empty() or selected[0] >= items.size() - 1: return
		var index = selected[0]
		var item = items.pop_at(index)
		items.insert(index + 1, item)
		redraw.call()
		if items == top_cards: top_list.select(index + 1)
		else: bottom_list.select(index + 1)
	)
	var submitted_state: Array = [false]
	var submit_order = func():
		if submitted_state[0]:
			return
		submitted_state[0] = true
		var response = GS.ClientGameMessages.ClientGameMessage.new()
		var partition = response.new_orderCardsResponse()
		partition.set_decisionId(request.get_decisionId())
		for card in top_cards: partition.add_orderedCards(card.get_id())
		for card in bottom_cards: partition.add_bottomCards(card.get_id())
		send_message(response)
		if _forecast_dialog == dialog:
			_forecast_dialog = null
		_dismiss_dialog(dialog)
	dialog.confirmed.connect(submit_order)
	# Forecast is mandatory on the server; closing via Esc/X submits the current order to prevent softlock.
	dialog.canceled.connect(submit_order)
	tree.root.add_child(dialog)
	redraw.call()
	dialog.popup_centered()

func request_decision(kind, request):
	GS.pending_decision = kind
	GS.is_waiting = true
	GS.connection_error = "This client has no decision screen for %s. Return to the menu with Escape." % kind
	if request.has_method("get_game"):
		sync_baseline_from_state(request.get_game())
		update_game_state.emit(request.get_game())
	decision_requested.emit(kind, request)

func connect_to_server():
	GS.connection_error = ""
	GS.is_waiting = true
	_should_authenticate = true
	_auth_sent = false
	var url = GS.get_game_URL()
	if url == null or str(url).is_empty():
		_fail("This game type has no configured match endpoint.")
		return ERR_INVALID_PARAMETER
	var error = _client.connect_to_url(url)
	_polling = error == OK
	if error != OK:
		_fail("Could not connect to the match: %s" % error_string(error))
	return error

func _send_authenticate() -> void:
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var auth = cm.new_authenticate()
	auth.set_sessionToken(GS.session_token)
	var error = Transport.send_bytes(_client, cm.to_bytes(), _write_mode)
	if error != OK:
		_fail("Could not authenticate match session: %s" % error_string(error))

func _process(_delta):
	if not _polling:
		return
	var state = Transport.poll_state(_client)
	if state == WebSocketPeer.STATE_OPEN and _should_authenticate and not _auth_sent:
		_auth_sent = true
		_send_authenticate()
	if state == WebSocketPeer.STATE_OPEN or state == WebSocketPeer.STATE_CLOSING:
		# Terminal frames may already be queued while the close handshake is pending.
		_client_received()
	elif state == WebSocketPeer.STATE_CLOSED:
		# The server closes the match socket right after sending GameEnd. Godot
		# can report CLOSED in the same poll that queues that final binary frame.
		# Drain queued packets first so the winner result is not lost.
		_client_received()
		_polling = false
		if not _game_ended:
			_fail(Transport.closed_reason(_client, "Match"))

func close():
	_polling = false
	_dismiss_dialog(_forecast_dialog)
	_forecast_dialog = null
	_dismiss_dialog(_optional_choice_dialog)
	_optional_choice_dialog = null
	Transport.begin_close(_client, "Leaving match")

func _exit_tree():
	close()

func _client_received():
	Transport.drain(_client, decode_proto_message)

func _fail(reason):
	GS.is_waiting = true
	GS.connection_error = reason
	connection_failed.emit(reason)

func send_message(data):
	if GS.is_spectating_ai_match:
		return ERR_UNAUTHORIZED
	if _client.get_ready_state() != WebSocketPeer.STATE_OPEN:
		_fail("The match connection is not open.")
		return ERR_UNAVAILABLE
	var error = Transport.send_bytes(_client, data.to_bytes(), _write_mode)
	if error != OK:
		_fail("Could not send match action: %s" % error_string(error))
		return error
	GS.is_waiting = true
	GS.connection_error = ""
	return OK

# Play and activation share the same target-group serialization.
func _append_selected_targets(request):
	for c in SS.selected.values():
		var ts = request.add_targets()
		ts.set_id(c["selection_id"])
		for t in c["selected"]:
			ts.add_targets(t)
