extends Node

class_name DraftSocket

const Transport = preload("res://src/GlobalScripts/SocketTransport.gd")

# Dedicated draft endpoint. Candidate IDs are cached per offer so a click
# cannot submit a stale card or send two picks for the same offer.

signal pick_requested(draft_state, candidates, message)
signal draft_completed(draft_state)
signal connection_failed(reason)

var _client := WebSocketPeer.new()
var _polling := false
var _should_authenticate := false
var _auth_sent := false
var _closing := false
var _close_deadline := 0
var _completed := false
var _awaiting_pick := false
var _candidate_ids: Array[String] = []
var _last_offer := ""
var _decision_id := ""

func connect_to_server() -> Error:
	_closing = false
	_should_authenticate = true
	_auth_sent = false
	var url = GS.get_game_URL()
	if url == null or str(url).is_empty():
		_fail("This draft has no configured endpoint.")
		return ERR_INVALID_PARAMETER
	var error := _client.connect_to_url(url)
	_polling = error == OK
	if error != OK:
		_fail("Could not connect to the draft: %s" % error_string(error))
	return error

func _send_authenticate() -> void:
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var auth = cm.new_authenticate()
	auth.set_sessionToken(GS.session_token)
	var error := Transport.send_bytes(_client, cm.to_bytes())
	if error != OK:
		_fail("Could not authenticate draft session: %s" % error_string(error))

func pick_card(card_id: String) -> Error:
	# The server sends the next offer after both players have committed a pick.
	if _closing or _completed or _awaiting_pick or not _candidate_ids.has(card_id):
		return ERR_INVALID_PARAMETER
	if _client.get_ready_state() != WebSocketPeer.STATE_OPEN:
		_fail("The draft connection is not open.")
		return ERR_UNAVAILABLE
	var message = GS.ClientGameMessages.ClientGameMessage.new()
	var pick = message.new_pickCardResponse()
	pick.set_pickedCard(card_id)
	pick.set_decisionId(_decision_id)
	var error := Transport.send_bytes(_client, message.to_bytes())
	if error != OK:
		_fail("Could not send draft pick: %s" % error_string(error))
		return error
	_awaiting_pick = true
	return OK

func _process(_delta: float) -> void:
	if not _polling:
		return
	var state = Transport.poll_state(_client)
	if state == WebSocketPeer.STATE_OPEN and _should_authenticate and not _auth_sent:
		_auth_sent = true
		_send_authenticate()
	if state != WebSocketPeer.STATE_CONNECTING:
		_receive_packets()
	if _closing and state != WebSocketPeer.STATE_CLOSED and Time.get_ticks_msec() >= _close_deadline:
		_client.close()
		_polling = false
		_fail("Draft close handshake timed out.")
		return
	if state == WebSocketPeer.STATE_CLOSED:
		_polling = false
		if not _closing and not _completed:
			_fail(Transport.closed_reason(_client, "Draft"))

func _receive_packets() -> void:
	Transport.drain(_client, _receive_packet)

func _receive_packet(packet: PackedByteArray) -> void:
	var message = GS.ServerGameMessages.ServerGameMessage.new()
	if message.from_bytes(packet) != GS.ServerGameMessages.PB_ERR.NO_ERRORS:
		_fail("Could not read a draft message.")
		return
	if not message.has_pickCard():
		_fail("Received an unexpected draft message.")
		return
	var offer = message.get_pickCard()
	var draft_state = offer.get_draft()
	if draft_state.get_completed():
		# A replayed terminal offer must not emit completion twice.
		if _completed:
			return
		_completed = true
		_awaiting_pick = false
		_candidate_ids.clear()
		_decision_id = ""
		draft_completed.emit(draft_state)
		return
	var ids: Array[String] = []
	for card in offer.get_candidates():
		ids.append(card.get_id())
	var decision_id: String = offer.get_decisionId()
	var signature := "%s:%d:%s" % [decision_id, draft_state.get_decklist().size(), ",".join(ids)]
	if signature == _last_offer:
		return
	_last_offer = signature
	_decision_id = decision_id
	_awaiting_pick = false
	_candidate_ids = ids
	pick_requested.emit(draft_state, offer.get_candidates(), offer.get_messageP())

func close() -> void:
	if _closing:
		return
	_closing = true
	_close_deadline = Time.get_ticks_msec() + 5000
	_polling = Transport.begin_close(_client, "Leaving draft")

func _exit_tree() -> void:
	close()
	# The scene may disappear before the closing handshake finishes.
	if _client.get_ready_state() != WebSocketPeer.STATE_CLOSED and is_instance_valid(GS) and GS.is_inside_tree():
		GS.finish_detached_draft_close(_client, _close_deadline)
	_polling = false

func _fail(reason: String) -> void:
	connection_failed.emit(reason)
