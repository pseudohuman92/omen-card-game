extends Node
## Runs only against an isolated local rules engine selected by OMEN_TEST_PORT.
## Run: godot --headless --path . res://tests/integration_smoke.tscn

# Render the real match using the production board, without opening a second socket.
class LiveEvidenceBoard:
	extends "res://src/GameBoard/GameBoard.gd"
	func _ready():
		_apply_reference_board_composition()
		SFX.reset_match()
	func initialize_game_socket():
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()
	func _exit_tree():
		_state_revision += 1

# Render an actual offer without starting another profile or draft transport.
class LiveEvidenceDraft:
	extends "res://src/Draft/Draft.gd"
	func _ready():
		_ai_draft = true
	func _process(_delta):
		pass
	func _exit_tree():
		pass

var checks := 0
var failures := 0
var _profile = null
var _match_socket = null
var failed_checks: Array[String] = []

func _ready() -> void:
	get_tree().create_timer(120.0, true, false, true).timeout.connect(_watchdog)
	call_deferred("_run")

func _watchdog() -> void:
	printerr("OMEN_INTEGRATION_WATCHDOG")
	failures += 1
	_finish()

func _expect(condition: bool, description: String, failure_id: String) -> void:
	checks += 1
	if not condition:
		failures += 1
		failed_checks.append(failure_id)
		printerr("OMEN_INTEGRATION_ASSERTION: ", failure_id)
		printerr("FAIL: ", description)

func _wait_until(predicate: Callable, timeout_seconds: float) -> bool:
	var deadline := Time.get_ticks_msec() + int(timeout_seconds * 1000.0)
	while Time.get_ticks_msec() < deadline:
		if bool(predicate.call()):
			return true
		await get_tree().process_frame
	return bool(predicate.call())

func _has_card_id(cards, card_id: String) -> bool:
	if cards == null:
		return false
	for card in cards:
		if card.get_id() == card_id:
			return true
	return false

func _knowledge_count(player, knowledge: int) -> int:
	var total := 0
	for group in player.get_knowledgePool():
		if group.get_knowledge() == knowledge:
			total += group.get_count()
	return total

func _needs_play_targets(card) -> bool:
	for group in card.get_playTargets():
		if group.get_maxTargets() > 0:
			return true
	return false

func _find_playable_unit(state, excluded_id: String):
	var fallback = null
	for candidate in state.get_player().get_hand():
		if candidate.get_id() == excluded_id or not candidate.get_canPlay():
			continue
		if not candidate.get_types().has("Unit") or _needs_play_targets(candidate):
			continue
		if "Blitz" in str(candidate.get_description()):
			return candidate
		if fallback == null:
			fallback = candidate
	return fallback

func _cleanup() -> void:
	if is_instance_valid(_match_socket):
		_match_socket.close()
		_match_socket.queue_free()
		_match_socket = null
	if is_instance_valid(_profile):
		_profile.close()
		_profile.queue_free()
		_profile = null
	GS.gameSocket = null
	GS.socket = null

func _finish() -> void:
	_cleanup()
	print("OMEN_INTEGRATION_CHECKS=%d;FAILURES=%d" % [checks, failures])
	print("OMEN_INTEGRATION_FAILED_CHECKS=" + ",".join(failed_checks))
	get_tree().quit(1 if failures > 0 else 0)

func _run() -> void:
	var port := OS.get_environment("OMEN_TEST_PORT")
	_expect(port.is_valid_int() and int(port) > 0 and int(port) <= 65535,
		"Integration test has a valid loopback port", "integration_port_valid")
	if not port.is_valid_int() or int(port) <= 0 or int(port) > 65535:
		_finish()
		return
	_expect(GS.get_server_base() == "ws://127.0.0.1:%d" % int(port),
		"Integration mode selects only the loopback server", "integration_endpoint_loopback")

	GS.userId = "omen-integration-" + str(Time.get_ticks_usec())
	GS.gameId = ""
	GS.playerId = ""
	GS.aiId = ""
	var pvp_decklist := [
		"3;base.TacticalBriefing",
		"3;base.ShockRaiders",
		"3;base.ExplosiveShot",
		"3;base.PuncturingRounds",
		"3;base.CinderMilitant",
		"3;base.BarricadeVolley",
		"3;base.IncendiaryStrike",
		"3;base.BreachCell",
		"3;base.RecklessMercenary",
		"3;base.FieldTactician",
		"3;base.StrikeCellSafehouse",
		"3;base.TroopCarrier",
		"3;base.ScorchedEarth",
		"3;base.InsurgentCommander",
		"3;base.IncendiaryDoctrine",
		"3;base.SalvageOrdnanceShop"
	]
	GS.game_decklist = pvp_decklist
	GS.ai_decklist = []
	var scenario := OS.get_environment("OMEN_INTEGRATION_SCENARIO")
	if scenario == "draft":
		await _draft_smoke()
		_finish()
		return
	if scenario == "pvp":
		await _pvp_concede_smoke()
		GS.game_decklist = pvp_decklist
		await _natural_pvp()
		_finish()
		return

	_profile = preload("res://src/ServerSocket.gd").new()
	_expect(_profile.PROFILE_INBOUND_BUFFER_BYTES >= 8 * 1024 * 1024,
		"Profile socket reserves capacity for full catalogue responses", "profile_receive_capacity")
	add_child(_profile)
	GS.socket = _profile
	var login := {"received": false, "failed": false}
	_profile.got_login_response.connect(func():
		login["received"] = true
	)
	_profile.connection_failed.connect(func(_reason):
		login["failed"] = true
	)
	_expect(_profile.connect_to_server() == OK, "Profile WebSocket accepts a loopback connection", "profile_connect")
	if not await _wait_until(func(): return login["received"] or login["failed"], 20.0):
		_expect(false, "Profile endpoint returns its login response", "profile_login")
		_finish()
		return
	_expect(login["received"] and not login["failed"], "Profile endpoint returns its login response", "profile_login")

	var collection := {"received": false, "count": 0, "failed": false}
	_profile.connection_failed.connect(func(_reason):
		collection["failed"] = true
	)
	_profile.got_collection.connect(func(cards):
		collection["count"] = cards.size()
		collection["received"] = true
	)
	_profile.get_collection()
	if not await _wait_until(func(): return collection["received"] or collection["failed"], 20.0):
		_expect(false, "Profile endpoint returns the card collection", "collection_timeout")
		_finish()
		return
	_expect(collection["received"] and not collection["failed"],
		"Profile collection response decodes without transport failure", "collection_decode")
	if collection["failed"]:
		_finish()
		return
	_expect(collection["count"] > 0, "Profile collection contains catalogue cards", "collection_nonempty")

	var new_game := {"received": false, "state": null}
	_profile.initialize_game_state.connect(func(state):
		new_game["state"] = state
		new_game["received"] = true
	)
	_profile.joinQueue(GS.Types.GameType.AI_BO1_CONSTRUCTED)
	if not await _wait_until(func(): return new_game["received"], 30.0):
		_expect(false, "Matchmaking creates an AI constructed match", "matchmaking_timeout")
		_finish()
		return
	var initial_state = new_game["state"]
	_expect(initial_state != null, "Matchmaking returns an initial game snapshot", "matchmaking_snapshot")
	_expect(not GS.gameId.is_empty() and not GS.playerId.is_empty() and not GS.aiId.is_empty(),
		"Matchmaking returns stable match, player and AI identifiers", "matchmaking_identifiers")
	if initial_state == null or GS.gameId.is_empty() or GS.playerId.is_empty() or GS.aiId.is_empty():
		_finish()
		return
	GS.gameState = initial_state
	_expect(GS.gameType == GS.Types.GameType.AI_BO1_CONSTRUCTED,
		"Profile response selects the AI constructed match endpoint", "matchmaking_game_type")

	_match_socket = preload("res://src/GameSocket.gd").new()
	add_child(_match_socket)
	GS.gameSocket = _match_socket
	var snapshot := {"received": false, "state": null}
	var ended := {"received": false, "count": 0, "won": null}
	var socket_error := {"failed": false}
	_match_socket.update_game_state.connect(func(state):
		snapshot["state"] = state
		snapshot["received"] = true
	)
	_match_socket.game_ended.connect(func(won):
		ended["count"] += 1
		ended["won"] = won
		ended["received"] = true
	)
	_match_socket.connection_failed.connect(func(_reason):
		socket_error["failed"] = true
	)
	_expect(_match_socket.connect_to_server() == OK, "Match WebSocket accepts the assigned endpoint", "match_connect")
	if not await _wait_until(func(): return snapshot["received"] or socket_error["failed"], 20.0):
		_expect(false, "Match endpoint sends the initial authoritative snapshot", "match_snapshot")
		_finish()
		return
	_expect(snapshot["received"] and not socket_error["failed"],
		"Match endpoint sends the initial authoritative snapshot", "match_snapshot")
	var live_state = snapshot["state"]
	_expect(live_state != null and live_state.get_id() == GS.gameId,
		"Match snapshot belongs to the assigned game", "match_game_id")
	if live_state != null:
		_expect(live_state.get_player().get_id() == GS.playerId,
			"Match snapshot identifies the authenticated player", "match_player_id")
		_expect(live_state.get_opponent().get_id() == GS.aiId,
			"Match snapshot identifies the server-controlled opponent", "match_opponent_id")

	# Reconnect with the same player identity and verify the server replays the
	# latest authoritative snapshot rather than requiring a fresh match.
	_match_socket.close()
	_match_socket.queue_free()
	_match_socket = null
	GS.gameSocket = null
	await get_tree().process_frame
	await get_tree().create_timer(0.2).timeout

	_match_socket = preload("res://src/GameSocket.gd").new()
	add_child(_match_socket)
	GS.gameSocket = _match_socket
	var resumed := {"received": false, "state": null}
	var reconnect_error := {"failed": false}
	_match_socket.game_ended.connect(func(won):
		ended["count"] += 1
		ended["won"] = won
		ended["received"] = true
	)
	_match_socket.update_game_state.connect(func(state):
		resumed["state"] = state
		resumed["received"] = true
	)
	_match_socket.connection_failed.connect(func(reason):
		if reconnect_error.get("expect_malformed_close", false):
			reconnect_error["failed"] = true
			return
		var category := "other"
		if reason.begins_with("Could not read match update"):
			category = "protocol_decode"
		elif reason.begins_with("Match connection closed"):
			category = "socket_closed"
		elif reason.begins_with("Received a match message"):
			category = "unsupported_payload"
		print("OMEN_TERMINAL_DIAGNOSTIC=" + category)
		reconnect_error["failed"] = true
	)
	_expect(_match_socket.connect_to_server() == OK,
		"Match socket reconnects with the same player identity", "match_reconnect_connect")
	if not await _wait_until(func(): return resumed["received"] or reconnect_error["failed"], 20.0):
		_expect(false, "Server replays the latest match snapshot after reconnect", "match_reconnect_snapshot")
		_finish()
		return
	_expect(resumed["received"] and not reconnect_error["failed"],
		"Server replays the latest match snapshot after reconnect", "match_reconnect_snapshot")
	var resumed_state = resumed["state"]
	_expect(resumed_state != null and resumed_state.get_id() == GS.gameId
		and resumed_state.get_player().get_id() == GS.playerId
		and resumed_state.get_opponent().get_id() == GS.aiId,
		"Reconnected snapshot retains match and player identities", "match_reconnect_identity")

	# Exercise a real opening-hand decision before terminating the match.
	var opening_ready = await _wait_until(func():
		var state = resumed["state"]
		return state != null and state.get_phase() == GS.Types.Phase.REDRAW and state.get_activePlayer() == GS.playerId
		, 20.0)
	_expect(opening_ready, "Human receives opening-hand priority", "ai_opening_priority")
	if opening_ready:
		# D5 / SEC-08: A truncated protobuf varint is malformed and closes the socket fail-closed (1008)
		# while preserving authoritative match state for authenticated reconnect.
		var before_invalid = resumed["state"]
		reconnect_error["expect_malformed_close"] = true
		_expect(_match_socket._client.send(PackedByteArray([255]), WebSocketPeer.WRITE_MODE_BINARY) == OK,
			"Malformed protobuf reaches isolated match transport", "malformed_send")
		var malformed_closed = await _wait_until(func():
			return _match_socket._client.get_ready_state() == WebSocketPeer.STATE_CLOSED
			, 5.0)
		var malformed_code = _match_socket._client.get_close_code()
		reconnect_error["expect_malformed_close"] = false
		_match_socket.close()
		_match_socket.queue_free()
		_match_socket = preload("res://src/GameSocket.gd").new()
		add_child(_match_socket)
		GS.gameSocket = _match_socket
		resumed["state"] = null
		resumed["received"] = false
		reconnect_error["failed"] = false
		_match_socket.update_game_state.connect(func(state):
			resumed["state"] = state
			resumed["received"] = true
		)
		_match_socket.game_ended.connect(func(win):
			ended["received"] = true
			ended["win"] = win
			ended["count"] += 1
		)
		_match_socket.connection_failed.connect(func(_reason):
			reconnect_error["failed"] = true
		)
		var reauth_ok = _match_socket.connect_to_server() == OK
		if reauth_ok:
			await _wait_until(func(): return resumed["state"] != null or reconnect_error["failed"], 10.0)
		var after_invalid = resumed["state"]
		_expect(malformed_closed and malformed_code == 1008 and reauth_ok and not reconnect_error["failed"]
			and not ended["received"] and after_invalid != null
			and after_invalid.get_phase() == before_invalid.get_phase()
			and after_invalid.get_activePlayer() == before_invalid.get_activePlayer()
			and after_invalid.get_turnPlayer() == before_invalid.get_turnPlayer()
			and after_invalid.get_player().get_health() == before_invalid.get_player().get_health()
			and after_invalid.get_player().get_hand().size() == before_invalid.get_player().get_hand().size(),
			"Malformed command closes fail-closed (1008) and preserves match state on reconnect", "malformed_state")
		# A well-formed play command for a nonexistent card is illegal in REDRAW.
		var illegal_before = resumed["state"]
		var illegal := GS.ClientGameMessages.ClientGameMessage.new()
		illegal.new_playCard().set_cardId("omen-test-nonexistent-card")
		_expect(_match_socket.send_message(illegal) == OK, "Illegal play command is transmitted", "illegal_play_send")
		await get_tree().create_timer(0.25).timeout
		var illegal_after = resumed["state"]
		_expect(not reconnect_error["failed"] and not ended["received"] and illegal_after != null
			and illegal_after.get_phase() == illegal_before.get_phase()
			and illegal_after.get_activePlayer() == illegal_before.get_activePlayer()
			and illegal_after.get_turnPlayer() == illegal_before.get_turnPlayer()
			and illegal_after.get_player().get_health() == illegal_before.get_player().get_health()
			and illegal_after.get_player().get_energy() == illegal_before.get_player().get_energy()
			and illegal_after.get_player().get_hand().size() == illegal_before.get_player().get_hand().size(),
			"Illegal play preserves observed opening state", "illegal_play_state")
		# Separate phase legality from nonexistent-card rejection using a real hand card.
		var phase_before = resumed["state"]
		var hand_ids: Array[String] = []
		for card in phase_before.get_player().get_hand():
			hand_ids.append(card.get_id())
		_expect(not hand_ids.is_empty(), "Opening hand contains a real card for phase legality test", "illegal_phase_fixture")
		var phase_after = phase_before
		if not hand_ids.is_empty():
			var phase_play := GS.ClientGameMessages.ClientGameMessage.new()
			phase_play.new_playCard().set_cardId(hand_ids[0])
			_expect(_match_socket.send_message(phase_play) == OK, "Real hand card play during redraw is transmitted", "illegal_phase_send")
			var phase_refreshed = await _wait_until(func():
				return resumed["state"] != phase_before or reconnect_error["failed"] or ended["received"]
				, 5.0)
			phase_after = resumed["state"]
			var after_ids: Array[String] = []
			if phase_after != null:
				for card in phase_after.get_player().get_hand():
					after_ids.append(card.get_id())
			_expect(phase_refreshed and not reconnect_error["failed"] and not ended["received"] and phase_after != null
				and phase_after.get_phase() == phase_before.get_phase()
				and phase_after.get_activePlayer() == phase_before.get_activePlayer()
				and phase_after.get_turnPlayer() == phase_before.get_turnPlayer()
				and phase_after.get_player().get_health() == phase_before.get_player().get_health()
				and phase_after.get_player().get_energy() == phase_before.get_player().get_energy()
				and after_ids == hand_ids,
				"Illegal phase play preserves observed state and exact hand identities", "illegal_phase_state")
		if phase_after == null:
			_finish()
			return
		# Obtain a fresh server replay instead of relying solely on a cached snapshot.
		var expected_state = phase_after.to_bytes()
		_match_socket.close()
		_match_socket.queue_free()
		await get_tree().process_frame
		await get_tree().create_timer(0.2).timeout
		resumed["received"] = false
		resumed["state"] = null
		_match_socket = preload("res://src/GameSocket.gd").new()
		add_child(_match_socket)
		GS.gameSocket = _match_socket
		_match_socket.update_game_state.connect(func(state):
			resumed["state"] = state
			resumed["received"] = true
		)
		_match_socket.game_ended.connect(func(won):
			ended["count"] += 1
			ended["won"] = won
			ended["received"] = true
		)
		_match_socket.connection_failed.connect(func(_reason):
			reconnect_error["failed"] = true
		)
		_expect(_match_socket.connect_to_server() == OK, "Reconnect after rejected commands", "rejected_reconnect")
		var replayed = await _wait_until(func(): return resumed["received"] or reconnect_error["failed"], 20.0)
		_expect(replayed and resumed["received"] and not reconnect_error["failed"], "Receive fresh authoritative replay", "rejected_replay")
		if resumed["state"] != null and resumed["state"].to_bytes() != expected_state:
			var actual = resumed["state"]
			print("OMEN_REPLAY_DIFF phase_equal=", actual.get_phase() == phase_after.get_phase(), " active_equal=", actual.get_activePlayer() == phase_after.get_activePlayer(), " turn_equal=", actual.get_turnPlayer() == phase_after.get_turnPlayer(), " player_equal=", actual.get_player().to_bytes() == phase_after.get_player().to_bytes(), " opponent_equal=", actual.get_opponent().to_bytes() == phase_after.get_opponent().to_bytes(), " player_time_equal=", actual.get_player().get_time() == phase_after.get_player().get_time(), " opponent_time_equal=", actual.get_opponent().get_time() == phase_after.get_opponent().get_time())
		_expect(resumed["state"] != null and resumed["state"].to_bytes() == expected_state, "Replayed visible snapshot equals last post-rejection snapshot", "rejected_replay_equal")
		if resumed["state"] == null:
			_finish()
			return
		var keep := GS.ClientGameMessages.ClientGameMessage.new()
		keep.new_keep()
		_expect(_match_socket.send_message(keep) == OK, "Opening hand keep is sent", "ai_keep_send")
		var progressed = await _wait_until(func():
			var state = resumed["state"]
			return state != null and state.get_phase() != GS.Types.Phase.REDRAW
			, 20.0)
		_expect(progressed, "AI and human opening decisions advance the match", "ai_opening_progress")
	# Wait for ordinary human priority and exercise a legal pass.
	var main_ready = await _wait_until(func():
		var state = resumed["state"]
		return state != null and state.get_activePlayer() == GS.playerId and state.get_phase() in [GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER]
		, 20.0)
	_expect(main_ready, "Human receives main-phase priority", "ai_main_priority")
	# Response priority on the opponent's turn does not permit regular study.
	# Drive legal decisions until our own first main phase.
	if main_ready:
		for step in range(24):
			var current = resumed["state"]
			if current.get_turnPlayer() == GS.playerId and current.get_activePlayer() == GS.playerId and current.get_phase() == GS.Types.Phase.MAIN_BEFORE:
				break
			if reconnect_error["failed"] or ended["received"]:
				break
			if current.get_activePlayer() == GS.playerId:
				var advance := GS.ClientGameMessages.ClientGameMessage.new()
				match current.get_phase():
					GS.Types.Phase.ATTACK:
						advance.new_selectAttackers()
					GS.Types.Phase.BLOCK:
						advance.new_selectBlockers()
					GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER, GS.Types.Phase.ATTACK_PLAY, GS.Types.Phase.BLOCK_PLAY:
						advance.new_pass()
					_:
						break
				if _match_socket.send_message(advance) != OK:
					break
			if not await _wait_until(func(): return resumed["state"] != current or reconnect_error["failed"] or ended["received"], 5.0):
				break
		var own_main = resumed["state"]
		main_ready = not reconnect_error["failed"] and not ended["received"] and own_main.get_turnPlayer() == GS.playerId and own_main.get_activePlayer() == GS.playerId and own_main.get_phase() == GS.Types.Phase.MAIN_BEFORE
		_expect(main_ready, "Human receives own first main phase before regular study", "live_own_main")
	var evidence_board = null
	var live_play_card_id := ""
	if main_ready:
		if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
			var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
			evidence_board = board
			board.set_script(LiveEvidenceBoard)
			O.smart_pass = false
			get_tree().root.add_child(board)
			board.initialize_game_state(resumed["state"])
			_match_socket.update_game_state.connect(board.update_game_state)
			await get_tree().process_frame
			var hand = board.find_child("PlayerHand", true, false)
			_expect(hand != null and hand.get_child_count() > 0, "Production board renders authoritative hand", "live_board_hand")
			await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_board_hand")
			await _capture_live_card_interaction(hand)

		# Study a real hand card, then pay for a different authoritative playable card.
		var study_card = null
		for candidate in resumed["state"].get_player().get_hand():
			if not candidate.get_canStudy():
				continue
			for offered in candidate.get_knowledgeCost():
				if offered.get_knowledge() == GS.Types.Knowledge.RED and offered.get_count() > 0:
					study_card = candidate
					break
			if study_card != null:
				break
		_expect(study_card != null, "Live hand contains a studyable red card", "live_study_candidate")
		if study_card != null:
			var state_before_study = resumed["state"]
			var energy_before_study = state_before_study.get_player().get_energy()
			var max_energy_before_study = state_before_study.get_player().get_maxEnergy()
			var red_before_study = _knowledge_count(state_before_study.get_player(), GS.Types.Knowledge.RED)
			var study_command := GS.ClientGameMessages.ClientGameMessage.new()
			var study_request = study_command.new_studyCard()
			study_request.set_cardId(study_card.get_id())
			study_request.set_selectedKnowledge(GS.Types.Knowledge.RED)
			var study_sent = _match_socket.send_message(study_command) == OK
			_expect(study_sent, "Regular study is sent through the production match socket", "live_study_send")
			var study_changed := false
			if study_sent:
				study_changed = await _wait_until(func():
					return resumed["state"] != state_before_study or reconnect_error["failed"]
					, 5.0)
			var studied_state = resumed["state"]
			var study_applied = study_changed and not reconnect_error["failed"] and studied_state != null
			if study_applied:
				var studied_player = studied_state.get_player()
				study_applied = (
					studied_player.get_energy() == energy_before_study + 1
					and studied_player.get_maxEnergy() == max_energy_before_study + 1
					and _knowledge_count(studied_player, GS.Types.Knowledge.RED) == red_before_study + 1
				)
			_expect(study_applied, "Authoritative study grants one essence and the chosen red knowledge", "live_study_authoritative")

			if study_applied:
				var playable_card = _find_playable_unit(studied_state, study_card.get_id())
				if playable_card == null:
					# With a legal 3-copy Constructed deck, Turn 1 may lack a 1-cost unit;
					# advance turns and study until a playable unit is available.
					for wait_step in range(96):
						if reconnect_error["failed"] or ended["received"]:
							break
						var step_ready = await _wait_until(func():
							var st = resumed["state"]
							return reconnect_error["failed"] or ended["received"] or (SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null) or (st != null and st.get_activePlayer() == GS.playerId and st.get_phase() not in [GS.Types.Phase.BEGIN, GS.Types.Phase.END])
							, 5.0)
						if not step_ready or reconnect_error["failed"] or ended["received"]:
							break
						var cur = resumed["state"]
						if cur == null:
							break
						if SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null:
							SS.selected_single = SS.selection_targets.slice(0, SS.min_select)
							SS.submit_selection()
							if not await _wait_until(func(): return resumed["state"] != cur or reconnect_error["failed"] or ended["received"], 5.0):
								break
							continue
						if cur.get_turnPlayer() == GS.playerId and cur.get_activePlayer() == GS.playerId and cur.get_phase() == GS.Types.Phase.MAIN_BEFORE:
							playable_card = _find_playable_unit(cur, "")
							if playable_card != null:
								break
							var extra_study = null
							for candidate in cur.get_player().get_hand():
								if not candidate.get_canStudy():
									continue
								for offered in candidate.get_knowledgeCost():
									if offered.get_knowledge() == GS.Types.Knowledge.RED and offered.get_count() > 0:
										extra_study = candidate
										break
								if extra_study != null:
									break
							if extra_study != null:
								var extra_cmd := GS.ClientGameMessages.ClientGameMessage.new()
								var extra_req = extra_cmd.new_studyCard()
								extra_req.set_cardId(extra_study.get_id())
								extra_req.set_selectedKnowledge(GS.Types.Knowledge.RED)
								if _match_socket.send_message(extra_cmd) != OK:
									break
								if not await _wait_until(func(): return resumed["state"] != cur or reconnect_error["failed"] or ended["received"], 5.0):
									break
								playable_card = _find_playable_unit(resumed["state"], extra_study.get_id())
								if playable_card != null:
									break
								cur = resumed["state"]
						var adv := GS.ClientGameMessages.ClientGameMessage.new()
						match cur.get_phase():
							GS.Types.Phase.ATTACK:
								adv.new_selectAttackers()
							GS.Types.Phase.BLOCK:
								adv.new_selectBlockers()
							GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER, GS.Types.Phase.ATTACK_PLAY, GS.Types.Phase.BLOCK_PLAY:
								adv.new_pass()
							_:
								break
						if _match_socket.send_message(adv) != OK:
							break
						if not await _wait_until(func(): return resumed["state"] != cur or (SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null) or reconnect_error["failed"] or ended["received"], 5.0):
							break
					studied_state = resumed["state"]
				_expect(playable_card != null, "A distinct hand card is payable after studying", "live_play_candidate")
				if playable_card != null:
					live_play_card_id = playable_card.get_id()
					var played_cost := int(str(playable_card.get_cost()))
					var energy_before_play = studied_state.get_player().get_energy()
					var play_command := GS.ClientGameMessages.ClientGameMessage.new()
					var play_request = play_command.new_playCard()
					play_request.set_cardId(live_play_card_id)
					play_request.set_useFreePlay(false)
					var play_sent = _match_socket.send_message(play_command) == OK
					_expect(play_sent, "Paid card play is sent through the production match socket", "live_play_send")
					var play_observed := false
					if play_sent:
						play_observed = await _wait_until(func():
							var state = resumed["state"]
							return reconnect_error["failed"] or (state != null
								and (_has_card_id(state.get_stack(), live_play_card_id)
									or _has_card_id(state.get_player().get_play(), live_play_card_id)))
							, 8.0)
					_expect(play_observed and not reconnect_error["failed"], "Server publishes the played card on its stack or battlefield", "live_play_observed")

					var play_resolved := false
					var resolution_driver_ok := play_observed
					for step in range(8):
						var state = resumed["state"]
						if state == null or reconnect_error["failed"] or ended["received"]:
							resolution_driver_ok = false
							break
						if _has_card_id(state.get_player().get_play(), live_play_card_id):
							play_resolved = true
							break
						if not _has_card_id(state.get_stack(), live_play_card_id):
							if not await _wait_until(func():
								return resumed["state"] != state or reconnect_error["failed"] or ended["received"]
								, 5.0):
								resolution_driver_ok = false
								break
							continue
						if state.get_activePlayer() == GS.playerId:
							var resolve_pass := GS.ClientGameMessages.ClientGameMessage.new()
							resolve_pass.new_pass()
							if _match_socket.send_message(resolve_pass) != OK:
								resolution_driver_ok = false
								break
						if not await _wait_until(func():
							return resumed["state"] != state or reconnect_error["failed"] or ended["received"]
							, 5.0):
							resolution_driver_ok = false
							break
					if not play_resolved and resolution_driver_ok:
						play_resolved = _has_card_id(resumed["state"].get_player().get_play(), live_play_card_id)
					_expect(resolution_driver_ok and play_resolved, "The paid card resolves into the player's battlefield", "live_play_resolved")
					if play_resolved:
						_expect(resumed["state"].get_player().get_energy() == energy_before_play - played_cost, "Playing the card deducts its paid essence cost", "live_play_paid_essence")
						if is_instance_valid(evidence_board):
							await get_tree().process_frame
							await get_tree().create_timer(evidence_board.card_move_duration + 0.1).timeout
							await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_card_play")

		var before = resumed["state"]
		var action := GS.ClientGameMessages.ClientGameMessage.new()
		action.new_pass()
		_expect(_match_socket.send_message(action) == OK, "Main-phase pass is sent", "ai_pass_send")
		var advanced = await _wait_until(func():
			var state = resumed["state"]
			return state != null and (state.get_phase() != before.get_phase() or state.get_activePlayer() != before.get_activePlayer() or state.get_turnPlayer() != before.get_turnPlayer())
			, 20.0)
		_expect(advanced, "Authoritative priority or phase advances after pass", "ai_pass_progress")
	# Drive legal combat selections and passes until we declare an attack and the turn changes.
	var turn_start = resumed["state"].get_turnPlayer()
	var turn_changed := false
	var drive_ok := true
	var blitz_attack_eligible := false
	var nonempty_attack_submitted := false
	var nonempty_attack_acknowledged := false
	for step in range(72):
		var ready = await _wait_until(func():
			var state = resumed["state"]
			return ended["received"] or reconnect_error["failed"] or (SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null) or (state != null and ((state.get_turnPlayer() != turn_start and nonempty_attack_acknowledged) or state.get_activePlayer() == GS.playerId))
			, 2.0)
		if not ready or ended["received"] or reconnect_error["failed"]:
			break
		var current = resumed["state"]
		if SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null:
			SS.selected_single = SS.selection_targets.slice(0, SS.min_select)
			SS.submit_selection()
			if not await _wait_until(func(): return resumed["state"] != current or reconnect_error["failed"] or ended["received"], 2.0):
				drive_ok = false
				break
			continue
		if current.get_turnPlayer() != turn_start:
			turn_changed = true
			if nonempty_attack_acknowledged:
				break
		if current.get_activePlayer() != GS.playerId:
			continue
		var command := GS.ClientGameMessages.ClientGameMessage.new()
		match current.get_phase():
			GS.Types.Phase.ATTACK:
				var attack_selection = command.new_selectAttackers()
				if not live_play_card_id.is_empty() and not nonempty_attack_acknowledged:
					for attacker in current.get_player().get_play():
						if attacker.get_id() == live_play_card_id and attacker.get_canAttack():
							# The server only exposes canAttack during the authoritative ATTACK phase.
							blitz_attack_eligible = true
							var assignment = attack_selection.add_attackers()
							assignment.set_attackerId(live_play_card_id)
							assignment.set_attacksTo(current.get_opponent().get_id())
							nonempty_attack_submitted = true
							break
			GS.Types.Phase.BLOCK:
				command.new_selectBlockers()
			GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER, GS.Types.Phase.ATTACK_PLAY, GS.Types.Phase.BLOCK_PLAY:
				command.new_pass()
			_:
				drive_ok = false
				break
		if _match_socket.send_message(command) != OK:
			drive_ok = false
			break
		if not await _wait_until(func(): return resumed["state"] != current or reconnect_error["failed"], 2.0):
			drive_ok = false
			break
		if nonempty_attack_submitted and not nonempty_attack_acknowledged:
			var attack_state = resumed["state"]
			nonempty_attack_acknowledged = attack_state != null and attack_state.get_attackers().has(live_play_card_id)
			if nonempty_attack_acknowledged and is_instance_valid(evidence_board):
				await get_tree().process_frame
				await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_combat")
	_expect(drive_ok, "Turn driver sends legal phase commands", "ai_turn_commands")
	_expect(blitz_attack_eligible, "Resolved unit is authoritatively eligible during ATTACK phase", "live_blitz_ready")
	_expect(nonempty_attack_submitted, "A live unit is declared as a non-empty attacker", "live_nonempty_attack")
	_expect(nonempty_attack_acknowledged, "Authoritative snapshot records the declared attacker", "live_attack_authoritative")
	_expect(turn_changed, "Authoritative turn ownership changes", "ai_turn_change")
	if is_instance_valid(evidence_board):
		if turn_changed:
			# Capture settled placement rather than a ghost travelling from the stack.
			await get_tree().process_frame
			var settled = await _wait_until(func():
				var movement = evidence_board.get("_card_movement")
				return not is_instance_valid(movement) or movement.is_settled()
				, 3.0)
			_expect(settled, "Live turn card movements settle before capture", "live_turn_settled")
			var stack_ids: Array[String] = []
			for card in GS.gameState.get_stack():
				stack_ids.append(card.get_id())
			stack_ids.reverse()
			var rendered_ids: Array[String] = []
			for view in evidence_board.find_child("Stack", true, false).get_children():
				var data = view.find_child("InternalContainer", true, false).card
				if data != null:
					rendered_ids.append(data.get_id())
			_expect(rendered_ids == stack_ids, "Sidebar stack matches authoritative card identities and order", "live_turn_stack_identity")
			await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_board_turn")
		_match_socket.game_ended.connect(evidence_board.show_game_result)
	# Drive legal empty combat selections and passes until the next turn changes again.
	var second_turn_start = resumed["state"].get_turnPlayer()
	var second_turn_changed := false
	var second_drive_ok := true
	for step in range(24):
		var ready = await _wait_until(func():
			var state = resumed["state"]
			return ended["received"] or reconnect_error["failed"] or (state != null and (state.get_turnPlayer() != second_turn_start or state.get_activePlayer() == GS.playerId))
			, 2.0)
		if not ready or ended["received"] or reconnect_error["failed"]:
			break
		var current = resumed["state"]
		if current.get_turnPlayer() != second_turn_start:
			second_turn_changed = true
			break
		var command := GS.ClientGameMessages.ClientGameMessage.new()
		match current.get_phase():
			GS.Types.Phase.ATTACK:
				command.new_selectAttackers()
			GS.Types.Phase.BLOCK:
				command.new_selectBlockers()
			GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER, GS.Types.Phase.ATTACK_PLAY, GS.Types.Phase.BLOCK_PLAY:
				command.new_pass()
			_:
				second_drive_ok = false
				break
		if _match_socket.send_message(command) != OK:
			second_drive_ok = false
			break
		if not await _wait_until(func(): return resumed["state"] != current or reconnect_error["failed"], 2.0):
			second_drive_ok = false
			break
	_expect(second_drive_ok, "Turn driver sends legal phase commands", "ai_second_turn_commands")
	_expect(second_turn_changed, "Authoritative turn ownership changes a second time", "ai_second_turn_change")
	var concede := GS.ClientGameMessages.ClientGameMessage.new()
	concede.new_concede()
	_expect(_match_socket.send_message(concede) == OK, "Match endpoint accepts a concede command", "concede_send")
	if not await _wait_until(func(): return ended["received"] or reconnect_error["failed"], 20.0) or not ended["received"]:
		_expect(false, "Server processes concede and sends the terminal result", "concede_game_end")
	else:
		_expect(true, "Server processes concede and sends the terminal result", "concede_game_end")
	_expect(not reconnect_error["failed"], "Socket did not fail before terminal notification", "concede_connection_alive")
	_expect(ended["received"] and ended["won"] == false, "Conceding player receives a loss", "concede_loss")
	var closed = await _wait_until(func(): return _match_socket._client.get_ready_state() == WebSocketPeer.STATE_CLOSED, 5.0)
	_expect(closed, "Server closes match transport after terminal result", "terminal_transport_closed")
	_expect(ended["count"] == 1 and not reconnect_error["failed"], "Exactly one terminal result and no spurious connection failure", "terminal_once")
	if is_instance_valid(evidence_board):
		var result_panel = evidence_board.find_child("AiVsAiResult", true, false)
		var result_text = evidence_board.find_child("AiVsAiResultText", true, false)
		_expect(result_panel != null and result_panel.visible and result_text != null and result_text.text.begins_with("DEFEAT"), "Authoritative concession displays defeat", "live_terminal_presentation")
		await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_terminal")
		_match_socket.update_game_state.disconnect(evidence_board.update_game_state)
		_match_socket.game_ended.disconnect(evidence_board.show_game_result)
		evidence_board.queue_free()
		await get_tree().process_frame
	# Start a separate match so the verified concession path remains intact.
	var previous_id = GS.gameId
	_match_socket.queue_free()
	_match_socket = null
	GS.gameSocket = null
	await get_tree().process_frame
	new_game["received"] = false
	new_game["state"] = null
	_profile.joinQueue(GS.Types.GameType.AI_BO1_CONSTRUCTED)
	var queued = await _wait_until(func(): return new_game["received"], 20.0)
	_expect(queued and new_game["state"] != null and GS.gameId != previous_id, "Second AI match is independently initialized", "ai_rematch")
	if not queued or new_game["state"] == null:
		_finish()
		return
	GS.gameState = new_game["state"]
	SS.clear_selection_data()
	GS.clear_popup()
	var natural := {"state": null, "ended": 0, "failed": false}
	_match_socket = preload("res://src/GameSocket.gd").new()
	add_child(_match_socket)
	GS.gameSocket = _match_socket
	_match_socket.update_game_state.connect(func(state):
		GS.gameState = state
		natural["state"] = state
	)
	_match_socket.game_ended.connect(func(_won): natural["ended"] += 1)
	_match_socket.connection_failed.connect(func(_reason): natural["failed"] = true)
	_expect(_match_socket.connect_to_server() == OK, "Second match transport connects", "ai_rematch_connect")
	var deadline = Time.get_ticks_msec() + 60000
	var actions_ok := true
	var natural_steps := 0
	var natural_plays := 0
	var natural_attacks := 0
	var natural_passes := 0
	var natural_turns := 0
	var last_natural_turn = null
	for step in range(600):
		natural_steps = step + 1
		if Time.get_ticks_msec() >= deadline or natural["ended"] > 0 or natural["failed"]:
			break
		var ready = await _wait_until(func():
			var state = natural["state"]
			return natural["ended"] > 0 or natural["failed"] or (SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null) or not GS.pending_decision.is_empty() or (state != null and state.get_activePlayer() == GS.playerId and state.get_phase() not in [GS.Types.Phase.BEGIN, GS.Types.Phase.END])
			, 2.0)
		if not ready or natural["ended"] > 0 or natural["failed"]:
			if not ready:
				print("Natural driver priority timeout; phase=", natural["state"].get_phase() if natural["state"] != null else -1, "; selection_type=", SS.select_from_type, "; min=", SS.min_select, "; candidates=", SS.selection_targets.size())
				actions_ok = false
			break
		var current = natural["state"]
		if last_natural_turn != current.get_turnPlayer():
			natural_turns += 1
			last_natural_turn = current.get_turnPlayer()
		if not GS.pending_decision.is_empty():
			print("Natural driver unsupported decision: ", GS.pending_decision)
			actions_ok = false
			break
		if SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null:
			if SS.min_select < 0 or SS.min_select > SS.selection_targets.size() or (SS.max_select >= 0 and SS.min_select > SS.max_select):
				print("Natural driver invalid selection bounds")
				actions_ok = false
				break
			SS.selected_single = SS.selection_targets.slice(0, SS.min_select)
			print("Natural driver answers selection: count=", SS.min_select)
			SS.submit_selection()
			if not await _wait_until(func(): return natural["state"] != current or natural["ended"] > 0 or natural["failed"], 2.0):
				print("Natural driver selection response timeout")
				actions_ok = false
				break
			continue
		var command := GS.ClientGameMessages.ClientGameMessage.new()
		match current.get_phase():
			GS.Types.Phase.REDRAW:
				command.new_keep()
			GS.Types.Phase.ATTACK:
				var attack_request = command.new_selectAttackers()
				for attacker in current.get_player().get_play():
					if attacker.get_canAttack():
						var assignment = attack_request.add_attackers()
						assignment.set_attackerId(attacker.get_id())
						assignment.set_attacksTo(current.get_opponent().get_id())
						natural_attacks += 1
			GS.Types.Phase.BLOCK:
				command.new_selectBlockers()
			GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER:
				var playable = null
				for candidate in current.get_player().get_hand():
					if not candidate.get_canPlay():
						continue
					var requires_target := false
					for group in candidate.get_playTargets():
						if group.get_maxTargets() > 0:
							requires_target = true
							break
					if not requires_target:
						playable = candidate
						break
				if playable != null:
					var play_request = command.new_playCard()
					play_request.set_cardId(playable.get_id())
					play_request.set_useFreePlay(false)
					natural_plays += 1
				else:
					var study_candidate = null
					var study_knowledge = -1
					for candidate in current.get_player().get_hand():
						if not candidate.get_canStudy():
							continue
						for offered in candidate.get_knowledgeCost():
							if offered.get_count() > 0:
								study_candidate = candidate
								study_knowledge = offered.get_knowledge()
								break
						if study_candidate != null:
							break
					if study_candidate != null:
						var study_request = command.new_studyCard()
						study_request.set_cardId(study_candidate.get_id())
						study_request.set_selectedKnowledge(study_knowledge)
					else:
						command.new_pass()
						natural_passes += 1
			GS.Types.Phase.ATTACK_PLAY, GS.Types.Phase.BLOCK_PLAY:
				command.new_pass()
				natural_passes += 1
			_:
				print("Natural driver unsupported phase: ", current.get_phase())
				actions_ok = false
				break
		if _match_socket.send_message(command) != OK:
			actions_ok = false
			break
		if not await _wait_until(func(): return natural["state"] != current or natural["ended"] > 0 or natural["failed"], 2.0):
			print("Natural driver action response timeout")
			actions_ok = false
			break
	# Bounded, non-identifying diagnostics for natural-match terminal stalls.
	if natural["ended"] != 1:
		var state = natural["state"]
		var reason := "step_limit" if natural_steps >= 600 else "driver_stopped"
		if natural["failed"]:
			reason = "transport_failed"
		elif Time.get_ticks_msec() >= deadline:
			reason = "deadline"
		elif not actions_ok:
			reason = "driver_action"
		print("OMEN_NATURAL_DIAGNOSTIC reason=", reason,
			"; steps=", natural_steps,
			"; turns=", natural_turns, "; plays=", natural_plays,
			"; attackers=", natural_attacks, "; passes=", natural_passes,
			"; phase=", state.get_phase() if state != null else -1,
			"; own_priority=", state != null and state.get_activePlayer() == GS.playerId,
			"; pending_decision=", not GS.pending_decision.is_empty(),
			"; selection_pending=", SS.callback is Callable and SS.callback.is_valid() and SS.select_from_type != null,
			"; socket_state=", _match_socket._client.get_ready_state())
	_expect(actions_ok and not natural["failed"], "Second match driver remains operational", "ai_natural_commands")
	_expect(natural["ended"] == 1, "Second match reaches terminal result without concession", "ai_natural_terminal")
	var natural_closed = await _wait_until(func(): return _match_socket._client.get_ready_state() == WebSocketPeer.STATE_CLOSED, 5.0)
	_expect(natural_closed, "Natural terminal result is followed by transport closure", "ai_natural_closed")
	_expect(natural["ended"] == 1 and not natural["failed"], "Natural terminal notification remains exactly once through closure", "ai_natural_once")
	_expect(_profile._client.get_ready_state() == WebSocketPeer.STATE_OPEN and not login["failed"], "Profile transport remains usable after natural match termination", "ai_natural_profile_alive")
	if scenario == "ai":
		_finish()
		return
	await _pvp_concede_smoke()
	GS.game_decklist = pvp_decklist
	await _natural_pvp()
	await _draft_smoke()
	await _tournament_run_smoke(pvp_decklist)
	await _bo3_sideboard_smoke()
	await _private_lobby_and_spectator_smoke(pvp_decklist)
	_finish()

func _send_raw_profile_auth(peer: WebSocketPeer, display_name: String) -> void:
	var cm := GS.ClientMessages.ClientMessage.new()
	var auth = cm.new_authenticate()
	auth.set_displayName(display_name)
	peer.send(cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)

func _send_raw_game_auth(peer: WebSocketPeer, token: String) -> void:
	var gm := GS.ClientGameMessages.ClientGameMessage.new()
	gm.new_authenticate().set_sessionToken(token)
	peer.send(gm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)

func _pvp_concede_smoke() -> void:
	# Use independent raw profile peers to avoid sharing the GS identity between players.
	var peers = [WebSocketPeer.new(), WebSocketPeer.new()]
	var uids = ["", ""]
	var pvp = {"auth_sent": [false, false], "tokens": ["", ""], "login": [false, false], "states": [null, null], "error": false}
	var connected := true
	for j in range(2):
		uids[j] = "omen-integration-" + str(Time.get_ticks_usec()) + "-" + str(j)
		if peers[j].connect_to_url(GS.get_server_base() + "/profiles/" + uids[j].uri_encode()) != OK:
			connected = false
	_expect(connected, "Two independent PVP profile connections start", "pvp_profiles_connect")
	var poll_profiles = func():
		for j in range(2):
			peers[j].poll()
			if peers[j].get_ready_state() == WebSocketPeer.STATE_OPEN and not pvp["auth_sent"][j]:
				pvp["auth_sent"][j] = true
				_send_raw_profile_auth(peers[j], uids[j])
			if peers[j].get_ready_state() == WebSocketPeer.STATE_CLOSED:
				pvp["error"] = true
			while peers[j].get_available_packet_count() > 0:
				var response := GS.ServerMessages.ServerMessage.new()
				if response.from_bytes(peers[j].get_packet()) != GS.ServerMessages.PB_ERR.NO_ERRORS:
					pvp["error"] = true
					continue
				if response.has_loginResponse():
					pvp["tokens"][j] = response.get_loginResponse().get_sessionToken()
					pvp["login"][j] = true
				elif response.has_newGame():
					pvp["states"][j] = response.get_newGame().get_game()
	var logged = await _wait_until(func():
		poll_profiles.call()
		return pvp["error"] or (pvp["login"][0] and pvp["login"][1])
		, 10.0)
	_expect(logged and not pvp["error"] and pvp["login"][0] and pvp["login"][1], "Both independent profiles receive login responses", "pvp_profiles_login")
	var sent := true
	if logged and not pvp["error"]:
		for peer in peers:
			var request := GS.ClientMessages.ClientMessage.new()
			var queue = request.new_joinQueue()
			queue.set_gameType(GS.Types.GameType.BO1_CONSTRUCTED)
			for entry in GS.game_decklist:
				queue.add_decklist(entry)
			if peer.send(request.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) != OK:
				sent = false
	else:
		sent = false
	_expect(sent, "Both profiles submit constructed queue requests", "pvp_queue_send")
	var paired = await _wait_until(func():
		poll_profiles.call()
		return pvp["error"] or (pvp["states"][0] != null and pvp["states"][1] != null)
		, 15.0)
	_expect(paired and not pvp["error"] and pvp["states"][0] != null and pvp["states"][1] != null, "Both profiles receive PVP match snapshots", "pvp_pair")
	var left = pvp["states"][0]
	var right = pvp["states"][1]
	_expect(left != null and right != null and left.get_id() == right.get_id() and left.get_player().get_id() != right.get_player().get_id() and left.get_player().get_id() == right.get_opponent().get_id() and right.get_player().get_id() == left.get_opponent().get_id(), "PVP snapshots agree on match and reciprocal player identities", "pvp_identity")
	if left != null and right != null:
		var matches = [WebSocketPeer.new(), WebSocketPeer.new()]
		var live = {"auth_sent": [false, false], "states": [null, null], "error": false, "ends": [0, 0], "wins": [null, null]}
		var match_connected := true
		for j in range(2):
			var initial = pvp["states"][j]
			var url = GS.get_server_base() + "/games/" + initial.get_player().get_id().uri_encode() + "/" + initial.get_id().uri_encode()
			if matches[j].connect_to_url(url) != OK:
				match_connected = false
		_expect(match_connected, "Both PVP match transports initiate connections", "pvp_match_connect")
		var poll_matches = func():
			poll_profiles.call()
			for j in range(2):
				matches[j].poll()
				if matches[j].get_ready_state() == WebSocketPeer.STATE_OPEN and not live["auth_sent"][j]:
					live["auth_sent"][j] = true
					_send_raw_game_auth(matches[j], pvp["tokens"][j])
				while matches[j].get_available_packet_count() > 0:
					var response := GS.ServerGameMessages.ServerGameMessage.new()
					if response.from_bytes(matches[j].get_packet()) != GS.ServerGameMessages.PB_ERR.NO_ERRORS:
						live["error"] = true
						continue
					if response.has_updateGameStateP():
						live["states"][j] = response.get_updateGameStateP().get_game()
					elif response.has_applyGameStateDeltaP():
						var applied = preload("res://src/GlobalScripts/GameStateDeltaApplier.gd").apply(live["states"][j], response.get_applyGameStateDeltaP().get_delta())
						if applied != null:
							live["states"][j] = applied
						else:
							live["error"] = true
					elif response.has_gameEnd():
						live["ends"][j] += 1
						live["wins"][j] = response.get_gameEnd().get_win()
				if matches[j].get_ready_state() == WebSocketPeer.STATE_CLOSED and live["ends"][j] == 0:
					live["error"] = true
		var received = await _wait_until(func():
			poll_matches.call()
			return live["error"] or (live["states"][0] != null and live["states"][1] != null)
			, 10.0)
		_expect(received and not live["error"] and live["states"][0] != null and live["states"][1] != null, "Both PVP transports receive live snapshots", "pvp_live_snapshots")
		var l = live["states"][0]
		var rr = live["states"][1]
		_expect(l != null and rr != null and l.get_id() == left.get_id() and rr.get_id() == right.get_id() and l.get_player().get_id() == left.get_player().get_id() and rr.get_player().get_id() == right.get_player().get_id(), "Live snapshots preserve assigned match and player identities", "pvp_live_identity")
		var kept := true
		for step in range(2):
			var ready = await _wait_until(func():
				poll_matches.call()
				return live["error"] or (live["states"][0] != null and live["states"][1] != null and live["states"][0].get_phase() == GS.Types.Phase.REDRAW and live["states"][0].get_activePlayer() == live["states"][1].get_activePlayer())
				, 5.0)
			if not ready or live["error"]:
				kept = false
				break
			var active = live["states"][0].get_activePlayer()
			var index = 0 if active == left.get_player().get_id() else 1
			var keep := GS.ClientGameMessages.ClientGameMessage.new()
			keep.new_keep()
			if matches[index].send(keep.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) != OK:
				kept = false
				break
			if not await _wait_until(func():
				poll_matches.call()
				return live["error"] or (live["states"][0].get_activePlayer() != active and live["states"][1].get_activePlayer() != active) or (live["states"][0].get_phase() != GS.Types.Phase.REDRAW and live["states"][1].get_phase() != GS.Types.Phase.REDRAW)
				, 5.0):
				kept = false
				break
		_expect(kept and not live["error"], "Both PVP opening decisions are transmitted and processed", "pvp_keep")
		_expect(live["states"][0] != null and live["states"][1] != null and live["states"][0].get_phase() != GS.Types.Phase.REDRAW and live["states"][0].get_phase() == live["states"][1].get_phase() and live["states"][0].get_activePlayer() == live["states"][1].get_activePlayer(), "Both PVP snapshots agree after opening progression", "pvp_opening_sync")
		var progressed := false
		var commands_ok := true
		var opening = live["states"][0]
		if opening != null:
			var owner = opening.get_turnPlayer()
			for step in range(24):
				var synced = await _wait_until(func():
					poll_matches.call()
					var x = live["states"][0]
					var y = live["states"][1]
					return live["error"] or (x != null and y != null and x.get_phase() == y.get_phase() and x.get_activePlayer() == y.get_activePlayer() and x.get_turnPlayer() == y.get_turnPlayer() and x.get_phase() not in [GS.Types.Phase.BEGIN, GS.Types.Phase.END])
					, 3.0)
				if not synced or live["error"]:
					commands_ok = false
					break
				var x = live["states"][0]
				var y = live["states"][1]
				if x.get_turnPlayer() != owner:
					progressed = true
					break
				var active = x.get_activePlayer()
				if active != left.get_player().get_id() and active != right.get_player().get_id():
					commands_ok = false
					break
				var index = 0 if active == left.get_player().get_id() else 1
				var command := GS.ClientGameMessages.ClientGameMessage.new()
				match x.get_phase():
					GS.Types.Phase.ATTACK:
						command.new_selectAttackers()
					GS.Types.Phase.BLOCK:
						command.new_selectBlockers()
					GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER, GS.Types.Phase.ATTACK_PLAY, GS.Types.Phase.BLOCK_PLAY:
						command.new_pass()
					_:
						print("PVP driver unsupported phase: ", x.get_phase())
						commands_ok = false
						break
				if matches[index].send(command.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) != OK:
					commands_ok = false
					break
				if not await _wait_until(func():
					poll_matches.call()
					return live["error"] or (live["states"][0] != x and live["states"][1] != y)
					, 3.0):
					print("PVP driver response timeout")
					commands_ok = false
					break
		else:
			commands_ok = false
		_expect(commands_ok and not live["error"], "PVP priority holder sends legal phase commands", "pvp_turn_commands")
		_expect(progressed and not live["error"], "Both PVP snapshots agree on a complete turn transition", "pvp_turn_sync")
		var surrender := GS.ClientGameMessages.ClientGameMessage.new()
		surrender.new_concede()
		_expect(matches[0].send(surrender.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) == OK, "PVP concession is transmitted", "pvp_concede")
		var terminal = await _wait_until(func():
			poll_matches.call()
			return live["error"] or (live["ends"][0] > 0 and live["ends"][1] > 0)
			, 10.0)
		_expect(terminal and not live["error"] and live["ends"] == [1, 1], "Both PVP players receive terminal notifications", "pvp_terminal")
		_expect(live["wins"] == [false, true], "PVP concession yields complementary loss and victory", "pvp_outcomes")
		var transports_closed = await _wait_until(func():
			poll_matches.call()
			return matches[0].get_ready_state() == WebSocketPeer.STATE_CLOSED and matches[1].get_ready_state() == WebSocketPeer.STATE_CLOSED
			, 5.0)
		_expect(transports_closed and not live["error"] and live["ends"] == [1, 1], "Both PVP transports close after exactly one terminal result", "pvp_terminal_close")
		for peer in matches:
			peer.close()
	for peer in peers:
		peer.close()

func _capture_live_card_interaction(hand) -> void:
	if hand == null or hand.get_child_count() < 2:
		_expect(false, "Live hand has interaction candidates", "live_card_candidates")
		return
	var view = hand.get_child(0)
	var neighbour = hand.get_child(1)
	var internal = view.find_child("InternalContainer")
	_expect(internal != null, "Authoritative card has production controls", "live_card_candidates")
	if internal == null:
		return
	var slot = view.global_position
	var neighbour_slot = neighbour.global_position
	var rest = internal.global_position
	internal.mouse_exited.disconnect(internal._on_mouse_exited)
	# Capture the resting frame before triggering the production hover animation.
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_hover_transition_00")
	internal._on_mouse_entered()
	await preload("res://tests/VisualEvidence.gd").frames(get_tree(), "live_hover_transition", 1)
	await get_tree().create_timer(0.4).timeout
	_expect(internal.is_set_as_top_level() and is_equal_approx(internal._hover_lift.amount, 16.0) and internal.global_position.y < rest.y and view.global_position == slot and neighbour.global_position == neighbour_slot, "Live hover settles at approved lift without moving hand slots", "live_card_hover")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_card_hover")
	internal.hover = false
	await get_tree().create_timer(0.4).timeout
	internal.mouse_exited.connect(internal._on_mouse_exited)
	var preview = internal._build_drag_preview()
	_expect(preview.get_child_count() == 1, "Live drag uses production card preview", "live_card_preview")
	GS.is_dragging = true
	GS.dragged_card = internal
	internal._hide_drag_source()
	# Place the synthetic drag pointer inside the viewport for meaningful evidence.
	if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
		get_viewport().warp_mouse(get_viewport().get_visible_rect().size * Vector2(0.4, 0.65))
	internal.force_drag(internal, preview)
	_expect(view.modulate.a == 0 and view.visible and neighbour.global_position == neighbour_slot, "Live drag retains hand slots", "live_card_drag")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_card_drag")
	get_viewport().gui_cancel_drag()
	await get_tree().process_frame
	_expect(not GS.is_dragging and GS.dragged_card == null and view.modulate.a == 1 and neighbour.global_position == neighbour_slot, "Live drag cancellation restores card", "live_card_restore")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_card_restore")

func _natural_pvp():
	# Use independent raw profile peers to avoid sharing the GS identity between players.
	var peers = [WebSocketPeer.new(), WebSocketPeer.new()]
	var uids = ["", ""]
	var pvp = {"auth_sent": [false, false], "tokens": ["", ""], "login": [false, false], "states": [null, null], "error": false}
	var connected := true
	for j in range(2):
		uids[j] = "omen-integration-" + str(Time.get_ticks_usec()) + "-" + str(j)
		if peers[j].connect_to_url(GS.get_server_base() + "/profiles/" + uids[j].uri_encode()) != OK:
			connected = false
	_expect(connected, "Two independent PVP profile connections start", "pvp_natural_profiles_connect")
	var poll_profiles = func():
		for j in range(2):
			peers[j].poll()
			if peers[j].get_ready_state() == WebSocketPeer.STATE_OPEN and not pvp["auth_sent"][j]:
				pvp["auth_sent"][j] = true
				_send_raw_profile_auth(peers[j], uids[j])
			if peers[j].get_ready_state() == WebSocketPeer.STATE_CLOSED:
				pvp["error"] = true
			while peers[j].get_available_packet_count() > 0:
				var response := GS.ServerMessages.ServerMessage.new()
				if response.from_bytes(peers[j].get_packet()) != GS.ServerMessages.PB_ERR.NO_ERRORS:
					pvp["error"] = true
					continue
				if response.has_loginResponse():
					pvp["tokens"][j] = response.get_loginResponse().get_sessionToken()
					pvp["login"][j] = true
				elif response.has_newGame():
					pvp["states"][j] = response.get_newGame().get_game()
	var logged = await _wait_until(func():
		poll_profiles.call()
		return pvp["error"] or (pvp["login"][0] and pvp["login"][1])
		, 10.0)
	_expect(logged and not pvp["error"] and pvp["login"][0] and pvp["login"][1], "Both independent profiles receive login responses", "pvp_natural_profiles_login")
	var sent := true
	if logged and not pvp["error"]:
		for peer in peers:
			var request := GS.ClientMessages.ClientMessage.new()
			var queue = request.new_joinQueue()
			queue.set_gameType(GS.Types.GameType.BO1_CONSTRUCTED)
			for entry in GS.game_decklist:
				queue.add_decklist(entry)
			if peer.send(request.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) != OK:
				sent = false
	else:
		sent = false
	_expect(sent, "Both profiles submit constructed queue requests", "pvp_natural_queue_send")
	var paired = await _wait_until(func():
		poll_profiles.call()
		return pvp["error"] or (pvp["states"][0] != null and pvp["states"][1] != null)
		, 15.0)
	_expect(paired and not pvp["error"] and pvp["states"][0] != null and pvp["states"][1] != null, "Both profiles receive PVP match snapshots", "pvp_natural_pair")
	var left = pvp["states"][0]
	var right = pvp["states"][1]
	_expect(left != null and right != null and left.get_id() == right.get_id() and left.get_player().get_id() != right.get_player().get_id() and left.get_player().get_id() == right.get_opponent().get_id() and right.get_player().get_id() == left.get_opponent().get_id(), "PVP snapshots agree on match and reciprocal player identities", "pvp_natural_identity")
	if left != null and right != null:
		var matches = [WebSocketPeer.new(), WebSocketPeer.new()]
		var live = {"auth_sent": [false, false], "states": [null, null], "error": false, "ends": [0, 0], "wins": [null, null], "choices": [null, null]}
		var match_connected := true
		for j in range(2):
			var initial = pvp["states"][j]
			var url = GS.get_server_base() + "/games/" + initial.get_player().get_id().uri_encode() + "/" + initial.get_id().uri_encode()
			if matches[j].connect_to_url(url) != OK:
				match_connected = false
		_expect(match_connected, "Both PVP match transports initiate connections", "pvp_natural_match_connect")
		var poll_matches = func():
			poll_profiles.call()
			for j in range(2):
				matches[j].poll()
				if matches[j].get_ready_state() == WebSocketPeer.STATE_OPEN and not live["auth_sent"][j]:
					live["auth_sent"][j] = true
					_send_raw_game_auth(matches[j], pvp["tokens"][j])
				while matches[j].get_available_packet_count() > 0:
					var response := GS.ServerGameMessages.ServerGameMessage.new()
					if response.from_bytes(matches[j].get_packet()) != GS.ServerGameMessages.PB_ERR.NO_ERRORS:
						live["error"] = true
						continue
					if response.has_updateGameStateP():
						live["states"][j] = response.get_updateGameStateP().get_game()
					elif response.has_applyGameStateDeltaP():
						var applied = preload("res://src/GlobalScripts/GameStateDeltaApplier.gd").apply(live["states"][j], response.get_applyGameStateDeltaP().get_delta())
						if applied != null:
							live["states"][j] = applied
						else:
							live["error"] = true
					elif response.has_selectFrom():
						live["choices"][j] = response.get_selectFrom()
						live["states"][j] = response.get_selectFrom().get_game()
					elif response.has_gameEnd():
						live["ends"][j] += 1
						live["wins"][j] = response.get_gameEnd().get_win()
				if matches[j].get_ready_state() == WebSocketPeer.STATE_CLOSED and live["ends"][j] == 0:
					live["error"] = true
		var received = await _wait_until(func():
			poll_matches.call()
			return live["error"] or (live["states"][0] != null and live["states"][1] != null)
			, 10.0)
		_expect(received and not live["error"] and live["states"][0] != null and live["states"][1] != null, "Both PVP transports receive live snapshots", "pvp_natural_live_snapshots")
		var l = live["states"][0]
		var rr = live["states"][1]
		_expect(l != null and rr != null and l.get_id() == left.get_id() and rr.get_id() == right.get_id() and l.get_player().get_id() == left.get_player().get_id() and rr.get_player().get_id() == right.get_player().get_id(), "Live snapshots preserve assigned match and player identities", "pvp_natural_live_identity")
		var kept := true
		for step in range(2):
			var ready = await _wait_until(func():
				poll_matches.call()
				return live["error"] or (live["states"][0] != null and live["states"][1] != null and live["states"][0].get_phase() == GS.Types.Phase.REDRAW and live["states"][0].get_activePlayer() == live["states"][1].get_activePlayer())
				, 5.0)
			if not ready or live["error"]:
				kept = false
				break
			var active = live["states"][0].get_activePlayer()
			var index = 0 if active == left.get_player().get_id() else 1
			var keep := GS.ClientGameMessages.ClientGameMessage.new()
			keep.new_keep()
			if matches[index].send(keep.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) != OK:
				kept = false
				break
			if not await _wait_until(func():
				poll_matches.call()
				return live["error"] or (live["states"][0].get_activePlayer() != active and live["states"][1].get_activePlayer() != active) or (live["states"][0].get_phase() != GS.Types.Phase.REDRAW and live["states"][1].get_phase() != GS.Types.Phase.REDRAW)
				, 5.0):
				kept = false
				break
		_expect(kept and not live["error"], "Both PVP opening decisions are transmitted and processed", "pvp_natural_keep")
		_expect(live["states"][0] != null and live["states"][1] != null and live["states"][0].get_phase() != GS.Types.Phase.REDRAW and live["states"][0].get_phase() == live["states"][1].get_phase() and live["states"][0].get_activePlayer() == live["states"][1].get_activePlayer(), "Both PVP snapshots agree after opening progression", "pvp_natural_opening_sync")
		var driver_ok := true
		var deadline = Time.get_ticks_msec() + 60000
		for step in range(1800):
			if Time.get_ticks_msec() >= deadline or live["error"] or live["ends"][0] > 0 or live["ends"][1] > 0:
				break
			var ready = await _wait_until(func():
				poll_matches.call()
				var x = live["states"][0]
				var y = live["states"][1]
				return live["error"] or live["ends"][0] > 0 or live["ends"][1] > 0 or live["choices"][0] != null or live["choices"][1] != null or (x != null and y != null and x.get_phase() == y.get_phase() and x.get_activePlayer() == y.get_activePlayer() and x.get_turnPlayer() == y.get_turnPlayer() and x.get_phase() not in [GS.Types.Phase.BEGIN, GS.Types.Phase.END])
				, 3.0)
			if not ready:
				print("Natural PVP priority timeout")
				driver_ok = false
				break
			if live["error"] or live["ends"][0] > 0 or live["ends"][1] > 0:
				break
			var x = live["states"][0]
			var y = live["states"][1]
			var index = 0
			var command := GS.ClientGameMessages.ClientGameMessage.new()
			if live["choices"][0] != null or live["choices"][1] != null:
				index = 0 if live["choices"][0] != null else 1
				var choice = live["choices"][index]
				var targets = choice.get_targets()
				var candidates = targets.get_possibleTargets()
				var minimum = targets.get_minTargets()
				if minimum < 0 or minimum > candidates.size():
					driver_ok = false
					break
				var reply = command.new_selectFromResponse()
				reply.set_messageType(choice.get_messageType())
				reply.set_decisionId(choice.get_decisionId())
				for k in range(minimum):
					reply.add_selected(candidates[k])
				live["choices"][index] = null
			else:
				var active = x.get_activePlayer()
				if active != left.get_player().get_id() and active != right.get_player().get_id():
					driver_ok = false
					break
				index = 0 if active == left.get_player().get_id() else 1
				match x.get_phase():
					GS.Types.Phase.ATTACK:
						command.new_selectAttackers()
					GS.Types.Phase.BLOCK:
						command.new_selectBlockers()
					GS.Types.Phase.MAIN_BEFORE, GS.Types.Phase.MAIN_AFTER, GS.Types.Phase.ATTACK_PLAY, GS.Types.Phase.BLOCK_PLAY:
						command.new_pass()
					_:
						print("Natural PVP unsupported phase: ", x.get_phase())
						driver_ok = false
						break
			if matches[index].send(command.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) != OK:
				driver_ok = false
				break
			if not await _wait_until(func():
				poll_matches.call()
				return live["error"] or live["ends"][0] > 0 or live["ends"][1] > 0 or live["choices"][0] != null or live["choices"][1] != null or (live["states"][0] != x and live["states"][1] != y)
				, 3.0):
				print("Natural PVP response timeout")
				driver_ok = false
				break
		_expect(driver_ok and not live["error"], "Natural PVP driver remains operational", "pvp_natural_commands")
		var closed = await _wait_until(func():
			poll_matches.call()
			return matches[0].get_ready_state() == WebSocketPeer.STATE_CLOSED and matches[1].get_ready_state() == WebSocketPeer.STATE_CLOSED
			, 5.0)
		_expect(live["ends"] == [1, 1] and not live["error"], "Both PVP players receive natural terminal results", "pvp_natural_terminal")
		_expect(live["wins"] == [true, false] or live["wins"] == [false, true], "Natural PVP outcomes are complementary", "pvp_natural_outcomes")
		_expect(closed and live["ends"] == [1, 1], "Natural PVP transports close exactly once", "pvp_natural_close")
		for peer in matches:
			peer.close()
	for peer in peers:
		peer.close()

func _draft_smoke():
	var profile = WebSocketPeer.new()
	var uid = "omen-integration-draft-" + str(Time.get_ticks_usec())
	_expect(profile.connect_to_url(GS.get_server_base() + "/profiles/" + uid.uri_encode()) == OK, "Draft profile connects", "draft_profile_connect")
	var draft = {"auth_sent": false, "token": "", "login": false, "state": null, "error": false, "match": null, "ai_id": ""}
	var poll_profile = func():
		profile.poll()
		if profile.get_ready_state() == WebSocketPeer.STATE_OPEN and not draft["auth_sent"]:
			draft["auth_sent"] = true
			_send_raw_profile_auth(profile, uid)
		if profile.get_ready_state() == WebSocketPeer.STATE_CLOSED:
			draft["error"] = true
		while profile.get_available_packet_count() > 0:
			var response := GS.ServerMessages.ServerMessage.new()
			if response.from_bytes(profile.get_packet()) != GS.ServerMessages.PB_ERR.NO_ERRORS:
				draft["error"] = true
			elif response.has_loginResponse():
				draft["token"] = response.get_loginResponse().get_sessionToken()
				GS.session_token = draft["token"]
				draft["login"] = true
			elif response.has_newDraft():
				draft["state"] = response.get_newDraft().get_draft()
			elif response.has_newGame():
				draft["match"] = response.get_newGame().get_game()
				draft["ai_id"] = response.get_newGame().get_aiId()
	var logged = await _wait_until(func():
		poll_profile.call()
		return draft["login"] or draft["error"]
		, 10.0)
	_expect(logged and draft["login"] and not draft["error"], "Draft profile receives login", "draft_profile_login")
	var request := GS.ClientMessages.ClientMessage.new()
	request.new_joinQueue().set_gameType(GS.Types.GameType.AI_DRAFT)
	_expect(profile.send(request.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) == OK, "AI draft queue request sent", "draft_queue")
	var started = await _wait_until(func():
		poll_profile.call()
		return draft["state"] != null or draft["error"]
		, 15.0)
	_expect(started and draft["state"] != null and not draft["error"], "Draft initialization received", "draft_started")
	if draft["state"] != null:
		var initial = draft["state"]
		GS.draft_id = initial.get_id()
		GS.gameId = initial.get_id()
		GS.playerId = initial.get_playerId()
		GS.gameType = GS.Types.GameType.AI_DRAFT
		var socket = preload("res://src/Draft/DraftSocket.gd").new()
		add_child(socket)
		var progress = {"state": null, "cards": [], "message": "", "failed": false, "offers": 0, "completed": 0}
		socket.pick_requested.connect(func(state, cards, message):
			progress["state"] = state
			progress["cards"] = cards
			progress["message"] = message
			progress["offers"] += 1
		)
		socket.draft_completed.connect(func(state):
			progress["state"] = state
			progress["completed"] += 1
		)
		socket.connection_failed.connect(func(_reason): progress["failed"] = true)
		_expect(socket.connect_to_server() == OK, "Draft transport connects", "draft_transport")
		var offered = await _wait_until(func():
			poll_profile.call()
			return progress["offers"] > 0 or progress["failed"]
			, 10.0)
		_expect(offered and not progress["failed"] and not progress["cards"].is_empty(), "First draft offer contains candidates", "draft_offer")
		if not progress["cards"].is_empty():
			if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
				var screen = load("res://src/Draft/Draft.tscn").instantiate()
				screen.set_script(LiveEvidenceDraft)
				get_tree().root.add_child(screen)
				screen._on_pick_requested(progress["state"], progress["cards"], progress["message"])
				await get_tree().process_frame
				_expect(screen.candidate_cards.get_child_count() == progress["cards"].size(), "Live draft renders every authoritative candidate", "live_draft_candidates")
				await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "live_draft")
				screen.queue_free()
				await get_tree().process_frame
			# Bypass client validation to exercise authoritative rejection of a non-offered UUID.
			var original = progress["state"].to_bytes()
			var offer_count = progress["offers"]
			var invalid := GS.ClientGameMessages.ClientGameMessage.new()
			invalid.new_pickCardResponse().set_pickedCard("00000000-0000-0000-0000-000000000000")
			_expect(socket._client.send(invalid.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) == OK, "Non-offered draft pick transmitted", "draft_illegal_send")
			await get_tree().create_timer(0.25).timeout
			_expect(not progress["failed"] and progress["offers"] == offer_count and progress["state"].to_bytes() == original, "Non-offered pick preserves observed draft state", "draft_illegal_state")
			var before = progress["state"].get_decklist().size()
			_expect(socket.pick_card(progress["cards"][0].get_id()) == OK, "Legal draft pick transmitted", "draft_pick")
			var advanced = await _wait_until(func():
				poll_profile.call()
				return (progress["offers"] > 1 and progress["state"].get_decklist().size() > before) or progress["failed"]
				, 10.0)
			_expect(advanced and not progress["failed"] and progress["state"].get_decklist().size() > before, "Authoritative draft pool grows after pick", "draft_pick_progress")
		var picks_ok := true
		var pool_count = func(state):
			var total := 0
			if state != null:
				for entry in state.get_decklist():
					total += int(str(entry).get_slice(";", 0))
			return total
		for step in range(39):
			var count = pool_count.call(progress["state"])
			if progress["failed"] or progress["cards"].is_empty() or count != step + 1:
				picks_ok = false
				break
			if socket.pick_card(progress["cards"][0].get_id()) != OK:
				picks_ok = false
				break
			var next = await _wait_until(func():
				poll_profile.call()
				return progress["failed"] or pool_count.call(progress["state"]) > count
				, 5.0)
			if not next or progress["failed"] or pool_count.call(progress["state"]) != count + 1:
				print("Draft progression failed at pick ", step + 2)
				picks_ok = false
				break
		_expect(picks_ok, "All remaining draft picks grow the pool by one copy", "draft_all_picks")
		_expect(progress["completed"] == 1 and progress["state"] != null and progress["state"].get_completed(), "Draft completes exactly once", "draft_completed")
		_expect(pool_count.call(progress["state"]) == 40, "Completed draft contains forty card copies", "draft_pool_40")
		# An empty deck is below the permitted minimum; the valid submission below
		# must still succeed against the same completed draft.
		var invalid_deck := GS.ClientMessages.ClientMessage.new()
		var invalid_queue = invalid_deck.new_joinQueue()
		invalid_queue.set_gameType(GS.Types.GameType.AI_DRAFT_GAME)
		invalid_queue.set_draftId(initial.get_id())
		_expect(profile.send(invalid_deck.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) == OK, "Undersized draft deck transmitted", "draft_invalid_deck_send")
		var rejected = await _wait_until(func():
			poll_profile.call()
			return draft["match"] != null or draft["error"]
			, 0.5)
		_expect(not rejected and draft["match"] == null and not draft["error"] and profile.get_ready_state() == WebSocketPeer.STATE_OPEN, "Undersized draft deck does not initialize a match", "draft_invalid_deck_rejected")
		# Keep total size legal while exceeding the available copies of one card.
		var excess_sent := false
		if progress["state"] != null and not progress["state"].get_decklist().is_empty():
			var entry = str(progress["state"].get_decklist()[0])
			var excess := GS.ClientMessages.ClientMessage.new()
			var excess_queue = excess.new_joinQueue()
			excess_queue.set_gameType(GS.Types.GameType.AI_DRAFT_GAME)
			excess_queue.set_draftId(initial.get_id())
			excess_queue.add_decklist("40;" + entry.get_slice(";", 1))
			if int(entry.get_slice(";", 0)) < 40:
				excess_sent = profile.send(excess.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) == OK
		_expect(excess_sent, "Legal-size deck with excessive drafted copies transmitted", "draft_excess_send")
		var excess_response = await _wait_until(func():
			poll_profile.call()
			return draft["match"] != null or draft["error"]
			, 0.5)
		_expect(not excess_response and draft["match"] == null and not draft["error"] and profile.get_ready_state() == WebSocketPeer.STATE_OPEN, "Excess drafted copies do not initialize a match", "draft_excess_rejected")
		socket.close()
		var draft_closed = await _wait_until(func(): return socket._client.get_ready_state() == WebSocketPeer.STATE_CLOSED and not socket._polling, 6.0)
		_expect(draft_closed and not progress["failed"] and progress["completed"] == 1, "Draft transport closes without failure or duplicate completion", "draft_transport_closed")
		socket.queue_free()
		# Reconnect to the completed draft and destroy its owning node while open,
		# before AI_DRAFT_GAME submission evicts the completed draft from the server.
		var departing = preload("res://src/Draft/DraftSocket.gd").new()
		add_child(departing)
		var departing_peer = departing._client
		var departing_open = departing.connect_to_server() == OK
		if departing_open:
			departing_open = await _wait_until(func(): return departing_peer.get_ready_state() == WebSocketPeer.STATE_OPEN, 5.0)
		_expect(departing_open, "Completed draft reconnects before scene destruction", "draft_scene_reconnect")
		var departing_id = departing.get_instance_id()
		departing.queue_free()
		var detached_closed = await _wait_until(func(): return not is_instance_id_valid(departing_id) and departing_peer.get_ready_state() == WebSocketPeer.STATE_CLOSED, 6.0)
		_expect(detached_closed and departing_peer.get_close_code() >= 0, "Destroyed draft node completes detached closing handshake", "draft_scene_close")
		var submitted := false
		if progress["completed"] == 1 and pool_count.call(progress["state"]) == 40:
			var deck_request := GS.ClientMessages.ClientMessage.new()
			var queue = deck_request.new_joinQueue()
			queue.set_gameType(GS.Types.GameType.AI_DRAFT_GAME)
			queue.set_draftId(initial.get_id())
			for entry in progress["state"].get_decklist():
				queue.add_decklist(entry)
			submitted = profile.send(deck_request.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) == OK
		_expect(submitted, "Completed draft pool submitted as legal deck", "draft_deck_submit")
		var match_started = await _wait_until(func():
			poll_profile.call()
			return draft["match"] != null or draft["error"]
			, 15.0)
		_expect(match_started and not draft["error"] and draft["match"] != null, "Submitted draft deck initializes AI match", "draft_deck_accepted")
		if draft["match"] != null:
			var initial_match = draft["match"]
			var peer = WebSocketPeer.new()
			var url = GS.get_server_base() + "/ai/" + initial_match.get_player().get_id() + "/" + initial_match.get_id() + "/" + draft["ai_id"]
			_expect(peer.connect_to_url(url) == OK, "Draft match transport connects", "draft_match_connect")
			var terminal = {"auth_sent": false, "snapshot": false, "count": 0, "win": null, "error": false}
			var poll_match = func():
				poll_profile.call()
				peer.poll()
				if peer.get_ready_state() == WebSocketPeer.STATE_OPEN and not terminal["auth_sent"]:
					terminal["auth_sent"] = true
					_send_raw_game_auth(peer, draft["token"])
				while peer.get_available_packet_count() > 0:
					var response := GS.ServerGameMessages.ServerGameMessage.new()
					if response.from_bytes(peer.get_packet()) != GS.ServerGameMessages.PB_ERR.NO_ERRORS:
						terminal["error"] = true
					elif response.has_updateGameStateP():
						terminal["snapshot"] = response.get_updateGameStateP().get_game().get_id() == initial_match.get_id()
					elif response.has_applyGameStateDeltaP():
						terminal["snapshot"] = response.get_applyGameStateDeltaP().get_delta().get_gameId() == initial_match.get_id()
					elif response.has_gameEnd():
						terminal["count"] += 1
						terminal["win"] = response.get_gameEnd().get_win()
			var ready = await _wait_until(func():
				poll_match.call()
				return terminal["snapshot"] or terminal["error"]
				, 10.0)
			_expect(ready and terminal["snapshot"] and not terminal["error"], "Draft match receives authoritative snapshot", "draft_match_snapshot")
			var concede := GS.ClientGameMessages.ClientGameMessage.new()
			concede.new_concede()
			_expect(peer.send(concede.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY) == OK, "Draft match concession transmitted", "draft_match_concede")
			var closed = await _wait_until(func():
				poll_match.call()
				return peer.get_ready_state() == WebSocketPeer.STATE_CLOSED
				, 10.0)
			_expect(closed and terminal["count"] == 1 and terminal["win"] == false and not terminal["error"], "Draft match closes after exactly one loss notification", "draft_match_terminal")
			peer.close()
	profile.close()
	var profile_closed = await _wait_until(func():
		profile.poll()
		return profile.get_ready_state() == WebSocketPeer.STATE_CLOSED
		, 5.0)
	_expect(profile_closed, "Draft profile completes transport closure", "draft_profile_closed")

func _tournament_run_smoke(decklist: Array) -> void:
	var peers = [WebSocketPeer.new(), WebSocketPeer.new()]
	var uids = ["", ""]
	var ctx_run = {
		"auth_sent": [false, false],
		"tokens": ["", ""],
		"login": [false, false],
		"runs": [null, null],
		"rejected_edit": false,
		"active_count": -1,
		"games": [null, null],
		"game_run_ids": ["", ""],
		"resigned": false,
		"error": false,
	}
	var ok_conn := true
	for j in range(2):
		uids[j] = "omen-integration-run-" + str(Time.get_ticks_usec()) + "-" + str(j)
		if peers[j].connect_to_url(GS.get_server_base() + "/profiles/" + uids[j].uri_encode()) != OK:
			ok_conn = false
	_expect(ok_conn, "Two Tournament Run profile sockets connect", "run_profiles_connect")

	var poll_profiles = func():
		for j in range(2):
			peers[j].poll()
			if peers[j].get_ready_state() == WebSocketPeer.STATE_OPEN and not ctx_run["auth_sent"][j]:
				ctx_run["auth_sent"][j] = true
				_send_raw_profile_auth(peers[j], uids[j])
			if peers[j].get_ready_state() == WebSocketPeer.STATE_CLOSED and not ctx_run["resigned"]:
				ctx_run["error"] = true
			while peers[j].get_available_packet_count() > 0:
				var msg := GS.ServerMessages.ServerMessage.new()
				if msg.from_bytes(peers[j].get_packet()) != GS.ServerMessages.PB_ERR.NO_ERRORS:
					ctx_run["error"] = true
				elif msg.has_loginResponse():
					ctx_run["tokens"][j] = msg.get_loginResponse().get_sessionToken()
					ctx_run["login"][j] = true
				elif msg.has_runStateUpdate():
					var upd = msg.get_runStateUpdate()
					if upd.get_rejected():
						if j == 0:
							ctx_run["rejected_edit"] = true
					elif upd.get_run() != null and not upd.get_run().get_runId().is_empty():
						ctx_run["runs"][j] = upd.get_run()
						if j == 1 and upd.get_run().get_status() == GS.ServerMessages.RunStatus.RUN_STATUS_RESIGNED:
							ctx_run["resigned"] = true
				elif msg.has_activeRunsResponse():
					if j == 0:
						ctx_run["active_count"] = msg.get_activeRunsResponse().get_activeRuns().size()
				elif msg.has_newGame():
					ctx_run["games"][j] = msg.get_newGame().get_game()
					ctx_run["game_run_ids"][j] = msg.get_newGame().get_runId()

	var logged = await _wait_until(func():
		poll_profiles.call()
		return ctx_run["error"] or (ctx_run["login"][0] and ctx_run["login"][1])
		, 10.0)
	_expect(logged and not ctx_run["error"], "Both Tournament Run profiles authenticate", "run_profiles_login")
	if not logged or ctx_run["error"]:
		for p in peers: p.close()
		return

	# 1. Start Constructed Runs for both players
	for j in range(2):
		var cm := GS.ClientMessages.ClientMessage.new()
		var sr = cm.new_startRun()
		sr.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_CONSTRUCTED)
		for line in decklist:
			sr.add_decklist(line)
		peers[j].send(cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var runs_started = await _wait_until(func():
		poll_profiles.call()
		return ctx_run["error"] or (ctx_run["runs"][0] != null and ctx_run["runs"][1] != null)
		, 10.0)
	_expect(runs_started and not ctx_run["error"] and ctx_run["runs"][0].get_deckLocked() and ctx_run["runs"][1].get_deckLocked(),
		"Both Constructed Tournament Runs start locked at 0W-0L", "run_start_constructed")
	if not runs_started or ctx_run["error"]:
		for p in peers: p.close()
		return
	var run0_id: String = ctx_run["runs"][0].get_runId()
	var run1_id: String = ctx_run["runs"][1].get_runId()

	# 2. Constructed deck tampering attempt rejected over wire
	var edit_cm := GS.ClientMessages.ClientMessage.new()
	var er = edit_cm.new_updateDraftRunDeck()
	er.set_runId(run0_id)
	for line in decklist:
		er.add_decklist(line)
	peers[0].send(edit_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var edit_rejected = await _wait_until(func():
		poll_profiles.call()
		return ctx_run["rejected_edit"] or ctx_run["error"]
		, 5.0)
	_expect(edit_rejected and ctx_run["rejected_edit"] and not ctx_run["error"],
		"Server rejects deck edit attempt on locked Constructed Run", "run_constructed_lock_wire")

	# 3. GetActiveRuns returns player 0's active run
	var get_cm := GS.ClientMessages.ClientMessage.new()
	get_cm.new_getActiveRuns()
	peers[0].send(get_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var got_active = await _wait_until(func():
		poll_profiles.call()
		return ctx_run["active_count"] >= 0 or ctx_run["error"]
		, 5.0)
	_expect(got_active and ctx_run["active_count"] == 1 and not ctx_run["error"],
		"GetActiveRuns reports active Tournament Run", "run_get_active")

	# 4. Queue both players into a record-based Run match (0W-0L vs 0W-0L)
	for j in range(2):
		var qcm := GS.ClientMessages.ClientMessage.new()
		qcm.new_queueRunMatch().set_runId(run0_id if j == 0 else run1_id)
		peers[j].send(qcm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var paired = await _wait_until(func():
		poll_profiles.call()
		return ctx_run["error"] or (ctx_run["games"][0] != null and ctx_run["games"][1] != null)
		, 15.0)
	_expect(paired and not ctx_run["error"] and ctx_run["game_run_ids"][0] == run0_id and ctx_run["game_run_ids"][1] == run1_id,
		"Record-based run matchmaking pairs both 0W-0L Constructed Runs into one match", "run_matchmaking_pair")
	if paired and not ctx_run["error"]:
		var g0 = ctx_run["games"][0]
		var g1 = ctx_run["games"][1]
		var m_peers = [WebSocketPeer.new(), WebSocketPeer.new()]
		var urls = [
			GS.get_server_base() + "/games/" + g0.get_player().get_id() + "/" + g0.get_id(),
			GS.get_server_base() + "/games/" + g1.get_player().get_id() + "/" + g1.get_id(),
		]
		for j in range(2):
			m_peers[j].connect_to_url(urls[j])
		var live = {"auth": [false, false], "snap": [false, false], "ends": [0, 0], "run_updates": [null, null], "error": false}
		var poll_matches = func():
			poll_profiles.call()
			for j in range(2):
				m_peers[j].poll()
				if m_peers[j].get_ready_state() == WebSocketPeer.STATE_OPEN and not live["auth"][j]:
					live["auth"][j] = true
					_send_raw_game_auth(m_peers[j], ctx_run["tokens"][j])
				while m_peers[j].get_available_packet_count() > 0:
					var gm := GS.ServerGameMessages.ServerGameMessage.new()
					if gm.from_bytes(m_peers[j].get_packet()) != GS.ServerGameMessages.PB_ERR.NO_ERRORS:
						live["error"] = true
					elif gm.has_updateGameStateP() or gm.has_applyGameStateDeltaP():
						live["snap"][j] = true
					elif gm.has_gameEnd():
						live["ends"][j] += 1
						live["run_updates"][j] = gm.get_gameEnd().get_runUpdate()
		var snapped = await _wait_until(func():
			poll_matches.call()
			return live["error"] or (live["snap"][0] and live["snap"][1])
			, 10.0)
		_expect(snapped and not live["error"], "Both Tournament Run match sockets receive authoritative snapshots", "run_match_snapshots")
		var concede := GS.ClientGameMessages.ClientGameMessage.new()
		concede.new_concede()
		m_peers[0].send(concede.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		var settled = await _wait_until(func():
			poll_matches.call()
			return live["error"] or (live["ends"][0] > 0 and live["ends"][1] > 0)
			, 10.0)
		_expect(settled and not live["error"]
			and live["run_updates"][0] != null and live["run_updates"][0].get_wins() == 0 and live["run_updates"][0].get_losses() == 1
			and live["run_updates"][1] != null and live["run_updates"][1].get_wins() == 1 and live["run_updates"][1].get_losses() == 0,
			"Tournament Run match settles atomically to 0W-1L / 1W-0L in GameEnd.runUpdate", "run_match_settlement")
		for mp in m_peers:
			mp.close()

	# 5. Reconnect Player 1 using persisted sessionToken -> LoginResponse.activeRuns resumes 1W-0L run
	var p1_token: String = ctx_run["tokens"][1]
	peers[1].close()
	await _wait_until(func():
		peers[1].poll()
		return peers[1].get_ready_state() == WebSocketPeer.STATE_CLOSED
		, 5.0)
	var reconn := WebSocketPeer.new()
	reconn.connect_to_url(GS.get_server_base() + "/profiles/" + uids[1].uri_encode())
	var resume = {"auth_sent": false, "resumed_wins": -1, "resigned": false, "error": false}
	var poll_reconn = func():
		reconn.poll()
		if reconn.get_ready_state() == WebSocketPeer.STATE_OPEN and not resume["auth_sent"]:
			resume["auth_sent"] = true
			var acm := GS.ClientMessages.ClientMessage.new()
			var auth = acm.new_authenticate()
			auth.set_sessionToken(p1_token)
			auth.set_displayName(uids[1])
			reconn.send(acm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		while reconn.get_available_packet_count() > 0:
			var rmsg := GS.ServerMessages.ServerMessage.new()
			if rmsg.from_bytes(reconn.get_packet()) != GS.ServerMessages.PB_ERR.NO_ERRORS:
				resume["error"] = true
			elif rmsg.has_loginResponse():
				for ar in rmsg.get_loginResponse().get_activeRuns():
					if ar.get_runId() == run1_id:
						resume["resumed_wins"] = ar.get_wins()
			elif rmsg.has_runStateUpdate():
				if rmsg.get_runStateUpdate().get_run() != null and rmsg.get_runStateUpdate().get_run().get_status() == GS.ServerMessages.RunStatus.RUN_STATUS_RESIGNED:
					resume["resigned"] = true
	var resumed_ok = await _wait_until(func():
		poll_reconn.call()
		return resume["resumed_wins"] >= 0 or resume["error"]
		, 10.0)
	_expect(resumed_ok and resume["resumed_wins"] == 1 and not resume["error"],
		"Reconnect with sessionToken resumes persisted 1W-0L Tournament Run in LoginResponse", "run_reconnect_resume")

	# 6. Resign Player 1's run over live wire
	var rcm := GS.ClientMessages.ClientMessage.new()
	rcm.new_resignRun().set_runId(run1_id)
	reconn.send(rcm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var resigned_ok = await _wait_until(func():
		poll_reconn.call()
		return resume["resigned"] or resume["error"]
		, 10.0)
	_expect(resigned_ok and resume["resigned"] and not resume["error"],
		"ResignRun transitions live Tournament Run to RUN_STATUS_RESIGNED", "run_resign_wire")

	reconn.close()
	peers[0].close()

func _bo3_sideboard_smoke() -> void:
	# Live end-to-end OMEN-BO3-001 smoke: AI_BO3_CONSTRUCTED with 45-card main + 15-card sideboard,
	# Game 1 concede -> SideboardUpdate (BO3-2 youPlayFirstNext=true, AI auto-ready) ->
	# 48+12 asymmetric sideboard swap -> SeriesNextGame (Game 2 on same socket, loser starts, 43-card library) ->
	# Game 2 concede -> final GameEnd(seriesComplete=true).
	var main_45 := [
		"3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
		"3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
		"3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
		"3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
		"3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine",
	]
	var sb_15 := [
		"3;base.SalvageOrdnanceShop", "3;base.AlchemicalCataclysm", "3;base.GuardianDrone",
		"3;base.Interdiction", "3;base.ForcedWithdrawal",
	]
	var uid := "omen-integration-bo3-" + str(Time.get_ticks_usec())
	var prof := WebSocketPeer.new()
	prof.inbound_buffer_size = 8 * 1024 * 1024
	prof.connect_to_url(GS.get_server_base() + "/profiles/" + uid.uri_encode())
	var pstate := {"auth_sent": false, "token": "", "new_game": null, "error": false}
	var poll_prof = func():
		prof.poll()
		if prof.get_ready_state() == WebSocketPeer.STATE_OPEN and not pstate["auth_sent"]:
			pstate["auth_sent"] = true
			_send_raw_profile_auth(prof, uid)
		while prof.get_available_packet_count() > 0:
			var sm := GS.ServerMessages.ServerMessage.new()
			if sm.from_bytes(prof.get_packet()) != GS.ServerMessages.PB_ERR.NO_ERRORS:
				pstate["error"] = true
			elif sm.has_loginResponse():
				pstate["token"] = sm.get_loginResponse().get_sessionToken()
			elif sm.has_newGame():
				pstate["new_game"] = sm.get_newGame()

	var logged_in := await _wait_until(func():
		poll_prof.call()
		return not str(pstate["token"]).is_empty() or pstate["error"]
		, 10.0)
	_expect(logged_in and not pstate["error"], "Bo3 integration profile authenticates cleanly", "bo3_profile_auth")
	if not logged_in or pstate["error"]:
		prof.close()
		return

	var jq_cm := GS.ClientMessages.ClientMessage.new()
	var jq := jq_cm.new_joinQueue()
	jq.set_gameType(GS.ClientMessages.GameType.AI_BO3_CONSTRUCTED)
	for line in main_45:
		jq.add_decklist(line)
	for line in sb_15:
		jq.add_sideboard(line)
	prof.send(jq_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)

	var got_ng := await _wait_until(func():
		poll_prof.call()
		return pstate["new_game"] != null or pstate["error"]
		, 15.0)
	var ng = pstate["new_game"]
	_expect(got_ng and ng != null and ng.get_series() != null and ng.get_series().get_bestOf() == 3,
		"AI_BO3_CONSTRUCTED returns NewGame with Bo3 SeriesStateP", "bo3_new_game_series")
	if not got_ng or ng == null:
		prof.close()
		return

	var series_id: String = ng.get_game().get_id()
	var player_id: String = ng.get_game().get_player().get_id()
	var ai_id: String = ng.get_aiId()
	var mp := WebSocketPeer.new()
	mp.connect_to_url(GS.get_server_base() + "/ai/" + player_id + "/" + series_id + "/" + ai_id)
	var mstate := {
		"auth_sent": false, "snap": false, "mid_end": false,
		"sb": null, "next_game": null, "final_end": null, "error": false
	}
	var poll_match = func():
		poll_prof.call()
		mp.poll()
		if mp.get_ready_state() == WebSocketPeer.STATE_OPEN and not mstate["auth_sent"]:
			mstate["auth_sent"] = true
			_send_raw_game_auth(mp, str(pstate["token"]))
		while mp.get_available_packet_count() > 0:
			var gm := GS.ServerGameMessages.ServerGameMessage.new()
			if gm.from_bytes(mp.get_packet()) != GS.ServerGameMessages.PB_ERR.NO_ERRORS:
				mstate["error"] = true
			elif gm.has_updateGameStateP() or gm.has_applyGameStateDeltaP():
				mstate["snap"] = true
			elif gm.has_emoteEvent():
				var ev = gm.get_emoteEvent()
				if not mstate.has("emotes"):
					mstate["emotes"] = []
				mstate["emotes"].append({"sender": ev.get_sender_id(), "emote": ev.get_emote_id(), "ts": int(ev.get_sent_at_ms())})
			elif gm.has_sideboardUpdate():
				mstate["sb"] = gm.get_sideboardUpdate().get_state()
			elif gm.has_seriesNextGame():
				mstate["next_game"] = gm.get_seriesNextGame()
			elif gm.has_gameEnd():
				var ge = gm.get_gameEnd()
				if ge.get_seriesComplete():
					mstate["final_end"] = ge
				else:
					mstate["mid_end"] = true

	var got_snap := await _wait_until(func():
		poll_match.call()
		return mstate["snap"] or mstate["error"]
		, 10.0)
	_expect(got_snap and not mstate["error"], "Bo3 match WebSocket receives initial Game 1 snapshot", "bo3_game1_snapshot")

	# Live OMEN-EMOTES-001 smoke: valid emote relays back; invalid & cooldown-throttled emotes do not disconnect.
	var em1 := GS.ClientGameMessages.ClientGameMessage.new()
	em1.new_sendEmote().set_emote_id("emote_salute")
	mp.send(em1.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var got_em := await _wait_until(func():
		poll_match.call()
		return (mstate.has("emotes") and mstate["emotes"].size() >= 1) or mstate["error"]
		, 5.0)
	var first_em: Dictionary = mstate["emotes"][0] if (mstate.has("emotes") and not mstate["emotes"].is_empty()) else {}
	_expect(got_em and str(first_em.get("sender", "")) == player_id
		and str(first_em.get("emote", "")) == "emote_salute"
		and int(first_em.get("ts", 0)) > 0
		and mp.get_ready_state() == WebSocketPeer.STATE_OPEN,
		"Live SendEmote relays validated EmoteEvent back with sender_id, emote_id, and sent_at_ms",
		"emote_live_roundtrip")
	var em_bad := GS.ClientGameMessages.ClientGameMessage.new()
	em_bad.new_sendEmote().set_emote_id("emote_not_real")
	mp.send(em_bad.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var em_fast := GS.ClientGameMessages.ClientGameMessage.new()
	em_fast.new_sendEmote().set_emote_id("emote_gg")
	mp.send(em_fast.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	await get_tree().create_timer(0.25).timeout
	poll_match.call()
	_expect(mp.get_ready_state() == WebSocketPeer.STATE_OPEN
		and mstate.has("emotes") and mstate["emotes"].size() == 1,
		"Invalid and cooldown-throttled SendEmote frames are safely dropped without disconnecting",
		"emote_live_invalid_and_cooldown")

	# Concede Game 1 -> intermediate GameEnd(seriesComplete=false) + SideboardUpdate on SAME open WebSocket!
	var c1 := GS.ClientGameMessages.ClientGameMessage.new()
	c1.new_concede()
	mp.send(c1.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
	var got_sb := await _wait_until(func():
		poll_match.call()
		return (mstate["mid_end"] and mstate["sb"] != null) or mstate["error"]
		, 10.0)
	var sb = mstate["sb"]
	_expect(got_sb and sb != null and sb.get_youPlayFirstNext() and sb.get_opponentReady()
		and mp.get_ready_state() == WebSocketPeer.STATE_OPEN,
		"Game 1 end transitions to live SideboardUpdate on the same open socket with BO3-2 loser-first & AI ready",
		"bo3_live_sideboard_update")
	if got_sb and sb != null:
		# Submit 48-card asymmetric swap (board IN 3;base.SalvageOrdnanceShop) + Ready=true
		var sub_cm := GS.ClientGameMessages.ClientGameMessage.new()
		var sub := sub_cm.new_submitSideboard()
		for line in main_45:
			sub.add_mainDeck(line)
		sub.add_mainDeck("3;base.SalvageOrdnanceShop")
		for line in sb_15:
			if line != "3;base.SalvageOrdnanceShop":
				sub.add_sideboard(line)
		sub.set_ready(true)
		mp.send(sub_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)

		var got_g2 := await _wait_until(func():
			poll_match.call()
			return mstate["next_game"] != null or mstate["error"]
			, 10.0)
		var g2 = mstate["next_game"]
		_expect(got_g2 and g2 != null and g2.get_series().get_currentGameNumber() == 2
			and g2.get_game().get_turnPlayer() == player_id
			and g2.get_game().get_player().get_deckSize() == 43,
			"Live Bo3 Game 2 launches on same socket with loser starting first (BO3-2) and 48-card swapped deck (43 left)",
			"bo3_live_game2_transition")

		# Concede Game 2 -> final GameEnd(seriesComplete=true)
		var c2 := GS.ClientGameMessages.ClientGameMessage.new()
		c2.new_concede()
		mp.send(c2.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		var got_fin := await _wait_until(func():
			poll_match.call()
			return mstate["final_end"] != null or mstate["error"]
			, 10.0)
		var fin = mstate["final_end"]
		_expect(got_fin and fin != null and fin.get_seriesComplete() and fin.get_series().get_opponentWins() == 2,
			"Bo3 Game 2 end emits terminal GameEnd(seriesComplete=true, 0-2)",
			"bo3_live_series_complete")

	mp.close()
	prof.close()


func _private_lobby_and_spectator_smoke(deck_lines: Array) -> void:
	# End-to-end live Jetty verification for OMEN-SOCIAL-001:
	# Host creates private Constructed room -> Guest joins by room code -> Spectator joins via room code
	# & /spectate/{gameId} -> zero hidden-info leak on both seats -> live update on Keep ->
	# forbidden Pass from spectator rejected with 1008 -> second spectator receives terminal GameEnd
	# and private match emits zero RankUpdateP.
	var peers := [WebSocketPeer.new(), WebSocketPeer.new(), WebSocketPeer.new(), WebSocketPeer.new()]
	var uids := []
	var st := {
		"auth_sent": [false, false, false, false],
		"tokens": ["", "", "", ""],
		"login": [false, false, false, false],
		"room_code": "",
		"new_games": [null, null],
		"spec_resp": null,
		"error": false,
	}
	var all_connected := true
	for i in range(4):
		var uid := "omen-integration-" + str(Time.get_ticks_usec()) + "-soc-" + str(i)
		uids.append(uid)
		if peers[i].connect_to_url(GS.get_server_base() + "/profiles/" + uid.uri_encode()) != OK:
			all_connected = false
	_expect(all_connected, "Four independent profiles connect for private lobby + spectator smoke", "social_profiles_connect")

	var poll_profiles = func():
		for i in range(4):
			peers[i].poll()
			if peers[i].get_ready_state() == WebSocketPeer.STATE_OPEN and not st["auth_sent"][i]:
				st["auth_sent"][i] = true
				_send_raw_profile_auth(peers[i], uids[i])
			while peers[i].get_available_packet_count() > 0:
				var msg := GS.ServerMessages.ServerMessage.new()
				if msg.from_bytes(peers[i].get_packet()) != GS.ServerMessages.PB_ERR.NO_ERRORS:
					st["error"] = true
					continue
				if msg.has_loginResponse():
					st["tokens"][i] = msg.get_loginResponse().get_sessionToken()
					st["login"][i] = true
				elif msg.has_privateLobbyUpdate():
					var lob = msg.get_privateLobbyUpdate().get_lobby()
					if i == 0 and lob.get_status() == GS.Types.PrivateLobbyStatus.PRIVATE_LOBBY_WAITING:
						st["room_code"] = lob.get_room_code()
				elif msg.has_newGame() and i < 2:
					st["new_games"][i] = msg.get_newGame()
				elif msg.has_joinSpectateResponse() and i == 2:
					st["spec_resp"] = msg.get_joinSpectateResponse()

	var logged := await _wait_until(func():
		poll_profiles.call()
		return st["error"] or (st["login"][0] and st["login"][1] and st["login"][2] and st["login"][3])
		, 10.0)
	_expect(logged and not st["error"], "All four social smoke profiles authenticate", "social_profiles_login")

	# Host creates private Constructed Bo1 room with spectators enabled
	var create_cm := GS.ClientMessages.ClientMessage.new()
	var create_req = create_cm.new_createPrivateLobby()
	create_req.set_format(GS.Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED)
	create_req.set_best_of_three(false)
	create_req.set_allow_spectators(true)
	for line in deck_lines:
		create_req.add_decklist(line)
	peers[0].send(create_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)

	var got_code := await _wait_until(func():
		poll_profiles.call()
		return st["error"] or not str(st["room_code"]).is_empty()
		, 8.0)
	var room_code: String = str(st["room_code"])
	_expect(got_code and room_code.length() == 6, "Host creates private lobby and receives 6-char room code", "social_create_room")

	# Guest joins by room code
	var join_cm := GS.ClientMessages.ClientMessage.new()
	var join_req = join_cm.new_joinPrivateLobby()
	join_req.set_room_code(room_code)
	for line in deck_lines:
		join_req.add_decklist(line)
	peers[1].send(join_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)

	var both_started := await _wait_until(func():
		poll_profiles.call()
		return st["error"] or (st["new_games"][0] != null and st["new_games"][1] != null)
		, 10.0)
	var ng0 = st["new_games"][0]
	var ng1 = st["new_games"][1]
	_expect(both_started and ng0 != null and ng1 != null
		and ng0.get_is_private() and ng0.get_allow_spectators()
		and ng0.get_room_code() == room_code
		and ng0.get_game().get_id() == ng1.get_game().get_id(),
		"Host and Guest pair directly via private room code",
		"social_join_pair")

	if both_started and ng0 != null and ng1 != null:
		var match_id: String = ng0.get_game().get_id()
		var p0_id: String = ng0.get_game().get_player().get_id()
		var p1_id: String = ng1.get_game().get_player().get_id()
		var gp := [WebSocketPeer.new(), WebSocketPeer.new()]
		var gp_auth := [false, false]
		var gp_ends := [null, null]
		gp[0].connect_to_url(GS.get_server_base() + "/games/" + p0_id.uri_encode() + "/" + match_id.uri_encode())
		gp[1].connect_to_url(GS.get_server_base() + "/games/" + p1_id.uri_encode() + "/" + match_id.uri_encode())

		# Spectator 1 requests JoinSpectate by room code
		var js_cm := GS.ClientMessages.ClientMessage.new()
		js_cm.new_joinSpectate().set_match_or_room_code(room_code)
		peers[2].send(js_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		var got_js := await _wait_until(func():
			poll_profiles.call()
			return st["error"] or st["spec_resp"] != null
			, 8.0)
		var jsr = st["spec_resp"]
		_expect(got_js and jsr != null and jsr.get_success() and jsr.get_is_spectator()
			and jsr.get_game().get_player().get_hand().is_empty()
			and jsr.get_game().get_opponent().get_hand().is_empty()
			and jsr.get_game().get_player().get_deckColors().is_empty()
			and jsr.get_game().get_opponent().get_deckColors().is_empty(),
			"JoinSpectate returns redacted spectator snapshot with zero hidden cards or deck colors",
			"social_join_spectate_redacted")

		# Connect Spectator 1 (tests forbidden write rejection) & Spectator 2 (watches to terminal GameEnd)
		var sp1 := WebSocketPeer.new()
		var sp2 := WebSocketPeer.new()
		sp1.connect_to_url(GS.get_server_base() + "/spectate/" + match_id.uri_encode())
		sp2.connect_to_url(GS.get_server_base() + "/spectate/" + match_id.uri_encode())
		var live := {
			"sp1_auth": false, "sp2_auth": false,
			"sp1_frames": 0, "sp2_frames": 0,
			"sp2_status_count": 0, "sp2_end": null,
			"sp2_leaked": false,
		}
		var poll_all = func():
			poll_profiles.call()
			for j in range(2):
				gp[j].poll()
				if gp[j].get_ready_state() == WebSocketPeer.STATE_OPEN and not gp_auth[j]:
					gp_auth[j] = true
					_send_raw_game_auth(gp[j], st["tokens"][j])
				while gp[j].get_available_packet_count() > 0:
					var gm := GS.ServerGameMessages.ServerGameMessage.new()
					if gm.from_bytes(gp[j].get_packet()) == GS.ServerGameMessages.PB_ERR.NO_ERRORS:
						if gm.has_gameEnd():
							gp_ends[j] = gm.get_gameEnd()
			sp1.poll()
			if sp1.get_ready_state() == WebSocketPeer.STATE_OPEN and not live["sp1_auth"]:
				live["sp1_auth"] = true
				_send_raw_game_auth(sp1, st["tokens"][2])
			while sp1.get_available_packet_count() > 0:
				var m1 := GS.ServerGameMessages.ServerGameMessage.new()
				if m1.from_bytes(sp1.get_packet()) == GS.ServerGameMessages.PB_ERR.NO_ERRORS:
					live["sp1_frames"] += 1
			sp2.poll()
			if sp2.get_ready_state() == WebSocketPeer.STATE_OPEN and not live["sp2_auth"]:
				live["sp2_auth"] = true
				_send_raw_game_auth(sp2, st["tokens"][3])
			while sp2.get_available_packet_count() > 0:
				var m2 := GS.ServerGameMessages.ServerGameMessage.new()
				if m2.from_bytes(sp2.get_packet()) == GS.ServerGameMessages.PB_ERR.NO_ERRORS:
					live["sp2_frames"] += 1
					if m2.has_updateGameStateP():
						var gs_snap = m2.get_updateGameStateP().get_game()
						if not gs_snap.get_player().get_hand().is_empty() or not gs_snap.get_opponent().get_hand().is_empty() \
								or not gs_snap.get_player().get_deckColors().is_empty() or not gs_snap.get_opponent().get_deckColors().is_empty():
							live["sp2_leaked"] = true
					elif m2.has_spectatorStatusUpdate():
						live["sp2_status_count"] = maxi(int(live["sp2_status_count"]), int(m2.get_spectatorStatusUpdate().get_spectator_count()))
					elif m2.has_gameEnd():
						live["sp2_end"] = m2.get_gameEnd()

		var specs_ready := await _wait_until(func():
			poll_all.call()
			return gp_auth[0] and gp_auth[1] and live["sp1_frames"] >= 1 and live["sp2_frames"] >= 2
			, 10.0)
		_expect(specs_ready and not live["sp2_leaked"] and int(live["sp2_status_count"]) >= 2,
			"Live /spectate sockets receive redacted state and spectator count updates",
			"social_live_spectate_stream")

		# Forbidden write action (Pass) from Spectator 1 closes socket with 1008 while match continues!
		var bad_pass := GS.ClientGameMessages.ClientGameMessage.new()
		bad_pass.new_pass()
		sp1.send(bad_pass.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		var sp1_closed := await _wait_until(func():
			poll_all.call()
			return sp1.get_ready_state() == WebSocketPeer.STATE_CLOSED
			, 5.0)
		_expect(sp1_closed and sp1.get_close_code() == 1008
			and gp[0].get_ready_state() == WebSocketPeer.STATE_OPEN
			and sp2.get_ready_state() == WebSocketPeer.STATE_OPEN,
			"Forbidden write frame on /spectate closes offending spectator with 1008 without interrupting match",
			"social_spectate_write_rejected")

		# Host concedes -> Spectator 2 receives terminal GameEnd(is_spectator=true) and Host gets zero RankUpdateP
		var concede_cm := GS.ClientGameMessages.ClientGameMessage.new()
		concede_cm.new_concede()
		gp[0].send(concede_cm.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		var ended_ok := await _wait_until(func():
			poll_all.call()
			return live["sp2_end"] != null and gp_ends[0] != null
			, 10.0)
		_expect(ended_ok and live["sp2_end"] != null and live["sp2_end"].get_is_spectator()
			and gp_ends[0] != null and gp_ends[0].get_rankUpdate() == null,
			"Private match end sends redacted GameEnd to spectator and omits Ranked MMR RankUpdateP",
			"social_terminal_and_unranked")

		sp1.close()
		sp2.close()
		gp[0].close()
		gp[1].close()

	for peer in peers:
		peer.close()
