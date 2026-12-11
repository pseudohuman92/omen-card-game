extends Node

class_name Websocket

const Transport = preload("res://src/GlobalScripts/SocketTransport.gd")

# Profile/lobby connection, separate from the per-match and per-draft sockets.
# It handles login, collection requests, and queue responses that name a game.

## Collection responses can exceed Godot's default WebSocket receive buffer.
## Configure the profile socket before connecting; match sockets retain their own limits.
const PROFILE_INBOUND_BUFFER_BYTES = 8 * 1024 * 1024
var _client = WebSocketPeer.new()
var _write_mode = WebSocketPeer.WRITE_MODE_BINARY
var _polling = false
var _should_authenticate = false
var _auth_sent = false

signal initialize_game_state(new_state)
signal got_login_response()
signal got_collection(collection)
signal draft_started(draft_state)
signal connection_failed(reason)

func get_collection():
	print("Getting Collection")
	var cm = GS.ClientMessages.ClientMessage.new()
	var jq = cm.new_getCollection()
	send_message(cm)

func joinQueue(type):
	# Constructed and AI queues send the chosen deck lists with the queue request.
	var cm = GS.ClientMessages.ClientMessage.new()
	var jq = cm.new_joinQueue()
	GS.gameType = type
	jq.set_gameType(type)
	if type == GS.Types.GameType.P2_DRAFT_GAME or type == GS.Types.GameType.AI_DRAFT_GAME:
		jq.set_draftId(GS.draft_id)
	if type == GS.Types.GameType.TUTORIAL:
		if not GS.tutorial_scenario_id.is_empty():
			jq.set_tutorialScenarioId(GS.tutorial_scenario_id)
	else:
		GS.game_decklist.map(func(c): jq.add_decklist(c))
		if type == GS.Types.GameType.AI_BO1_CONSTRUCTED or type == GS.Types.GameType.AI_VS_AI:
			GS.ai_decklist.map(func(c): jq.add_aiDecklist(c))
	send_message(cm)

func decode_proto_message(data):
	# A NewGame response hands the snapshot to the board, which opens GameSocket.
	var message = GS.ServerMessages.ServerMessage.new()
	var decode_started = Time.get_ticks_msec()
	var result_code = message.from_bytes(data)
	var decode_ms = Time.get_ticks_msec() - decode_started
	# Bounded diagnostics: never print protobuf payloads, card contents or identities.
	if decode_ms >= 1000 or result_code != GS.ServerMessages.PB_ERR.NO_ERRORS:
		print("Profile protobuf decode: bytes=%d elapsed_ms=%d status=%d" % [data.size(), decode_ms, result_code])
	if result_code != GS.ServerMessages.PB_ERR.NO_ERRORS:
		_fail("Could not read server response (protocol error %d)." % result_code)
		return

	GS.is_waiting = false
	if message.has_loginResponse():
		var lr = message.get_loginResponse()
		GS.gameId = lr.get_gameId()
		GS.playerId = lr.get_playerId()
		if not lr.get_sessionToken().is_empty():
			GS.session_token = lr.get_sessionToken()
		if not lr.get_sessionId().is_empty():
			GS.session_id = lr.get_sessionId()
		if not lr.get_displayName().is_empty():
			GS.display_name = lr.get_displayName()
		got_login_response.emit()

	elif message.has_newGame():
		var lr = message.get_newGame()
		GS.gameId = lr.get_game().get_id()
		GS.playerId = lr.get_game().get_player().get_id()
		GS.aiId = lr.get_aiId()
		GS.gameType = GS.Types.GameType.P2_DRAFT_GAME if lr.get_gameType() == GS.Types.GameType.NOGAME and GS.queue_type == GS.Types.GameType.P2_DRAFT_GAME else lr.get_gameType()
		GS.is_spectating_ai_match = GS.gameType == GS.Types.GameType.AI_VS_AI
		initialize_game_state.emit(lr.get_game())

	elif message.has_getCollectionResponse():
		var lr = message.get_getCollectionResponse()
		got_collection.emit(lr.get_cards())

	elif message.has_newDraft():
		draft_started.emit(message.get_newDraft().get_draft())


func connect_to_server():
	GS.connection_error = ""
	GS.is_waiting = true
	_should_authenticate = true
	_auth_sent = false
	_client.inbound_buffer_size = PROFILE_INBOUND_BUFFER_BYTES
	var error = _client.connect_to_url(GS.get_profile_URL())
	_polling = error == OK
	if error != OK:
		_fail("Could not connect to the profile service: %s" % error_string(error))
	return error

func _send_authenticate() -> void:
	var cm = GS.ClientMessages.ClientMessage.new()
	var auth = cm.new_authenticate()
	if not GS.session_token.is_empty():
		auth.set_sessionToken(GS.session_token)
	if not GS.userId.is_empty():
		auth.set_displayName(GS.userId)
	var error = Transport.send_bytes(_client, cm.to_bytes(), _write_mode)
	if error != OK:
		_fail("Could not authenticate profile session: %s" % error_string(error))

func _process(_delta):
	if not _polling:
		return
	var state = Transport.poll_state(_client)
	if state == WebSocketPeer.STATE_OPEN:
		if _should_authenticate and not _auth_sent:
			_auth_sent = true
			_send_authenticate()
		_client_received()
	elif state == WebSocketPeer.STATE_CLOSED:
		_polling = false
		_fail(Transport.closed_reason(_client, "Profile"))

func close():
	_polling = false
	Transport.begin_close(_client, "Leaving profile")

func _exit_tree():
	close()

func _client_received():
	Transport.drain(_client, decode_proto_message)

func _fail(reason):
	GS.is_waiting = true
	GS.connection_error = reason
	connection_failed.emit(reason)

func send_message(data):
	if _client.get_ready_state() != WebSocketPeer.STATE_OPEN:
		_fail("The profile connection is not open.")
		return ERR_UNAVAILABLE
	var error = Transport.send_bytes(_client, data.to_bytes(), _write_mode)
	if error != OK:
		_fail("Could not send profile request: %s" % error_string(error))
		return error
	GS.is_waiting = true
	GS.connection_error = ""
	return OK
