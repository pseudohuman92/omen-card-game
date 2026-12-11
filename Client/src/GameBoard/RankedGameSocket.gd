extends "res://src/GameSocket.gd"

const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")

signal sideboard_updated(sideboard_state)
signal series_next_game_started(series_state, game_state, ai_id)
signal series_state_updated(series_state)
signal emote_received(sender_id: String, emote_id: String, sent_at_ms: int)

func _resolve_bo3_or_default_url() -> String:
	var base: String = GS.get_server_base()
	match GS.gameType:
		GS.Types.GameType.AI_BO3_CONSTRUCTED, GS.Types.GameType.AI_BO3_DRAFT_GAME:
			return base + "/ai/" + GS.playerId + "/" + GS.gameId + "/" + GS.aiId
		GS.Types.GameType.BO3_CONSTRUCTED, GS.Types.GameType.P2_BO3_DRAFT_GAME:
			return base + "/games/" + GS.playerId + "/" + GS.gameId
	var default_url = GS.get_game_URL()
	return "" if default_url == null else str(default_url)

func connect_to_server():
	if not Bo3StateStore.is_bo3_game_type(int(GS.gameType)):
		return super.connect_to_server()
	GS.connection_error = ""
	GS.is_waiting = true
	_should_authenticate = true
	_auth_sent = false
	var url := _resolve_bo3_or_default_url()
	if url.is_empty():
		_fail("This Bo3 game type has no configured match endpoint.")
		return ERR_INVALID_PARAMETER
	var error = _client.connect_to_url(url)
	_polling = error == OK
	if error != OK:
		_fail("Could not connect to the match: %s" % error_string(error))
	return error

func submit_sideboard(main_lines: Array, sideboard_lines: Array, ready: bool):
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var req = cm.new_submitSideboard()
	for line in main_lines:
		req.add_mainDeck(str(line))
	for line in sideboard_lines:
		req.add_sideboard(str(line))
	req.set_ready(ready)
	return send_message(cm)

func forfeit_series():
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	cm.new_forfeitSeries()
	return send_message(cm)

func send_emote(emote_id: String) -> int:
	# Emotes are out-of-band cosmetic frames: never set GS.is_waiting or disturb selections.
	if GS.is_spectating_ai_match:
		return ERR_UNAUTHORIZED
	if emote_id.is_empty():
		return ERR_INVALID_PARAMETER
	if _client.get_ready_state() != WebSocketPeer.STATE_OPEN:
		return ERR_UNAVAILABLE
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	var req = cm.new_sendEmote()
	req.set_emote_id(emote_id)
	return Transport.send_bytes(_client, cm.to_bytes(), _write_mode)

func decode_proto_message(data):
	var probe = GS.ServerGameMessages.ServerGameMessage.new()
	if probe.from_bytes(data) == GS.ServerGameMessages.PB_ERR.NO_ERRORS:
		if probe.has_emoteEvent():
			# Do not clobber GS.is_waiting, GS.pending_decision, or delta revisions.
			var ev = probe.get_emoteEvent()
			emote_received.emit(ev.get_sender_id(), ev.get_emote_id(), int(ev.get_sent_at_ms()))
			return
		elif probe.has_sideboardUpdate():
			GS.is_waiting = false
			GS.pending_decision = ""
			GS.connection_error = ""
			_game_ended = false
			var sb_dict := Bo3StateStore.store_sideboard_from_proto(probe.get_sideboardUpdate().get_state())
			sideboard_updated.emit(sb_dict)
			return
		elif probe.has_seriesNextGame():
			GS.is_waiting = GS.is_spectating_ai_match
			GS.pending_decision = ""
			GS.connection_error = ""
			_game_ended = false
			var sng = probe.get_seriesNextGame()
			var series_dict := Bo3StateStore.store_series_from_proto(sng.get_series())
			Bo3StateStore.clear_sideboard_state()
			if not sng.get_aiId().is_empty():
				GS.aiId = sng.get_aiId()
			sync_baseline_from_state(sng.get_game())
			series_next_game_started.emit(series_dict, sng.get_game(), sng.get_aiId())
			return
		elif probe.has_gameEnd():
			var ge = probe.get_gameEnd()
			RankBadgePanel.store_from_game_end(ge)
			RunStateStore.store_from_game_end(ge)
			if ge.get_series() != null:
				var series_dict := Bo3StateStore.store_series_from_proto(ge.get_series())
				series_state_updated.emit(series_dict)
				if not ge.get_seriesComplete():
					# Intermediate game finished; keep match socket open for SideboardUpdate.
					GS.is_waiting = false
					GS.pending_decision = ""
					GS.connection_error = ""
					_game_ended = false
					sync_baseline_from_state(ge.get_game())
					update_game_state.emit(ge.get_game())
					return
				# Final game of Bo3 series: auto-revert client decks to registered originals.
				Bo3StateStore.revert_registered_decks()
	return super.decode_proto_message(data)
