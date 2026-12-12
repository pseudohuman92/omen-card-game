extends RefCounted
## Isolated loopback socket transport, profile/draft endpoint, and URL guard checks.

const SocketTransport = preload("res://src/GlobalScripts/SocketTransport.gd")

static func run(ctx):
	O.smart_pass = false
	GS.playerId = "player"
	print("OMEN_PHASE: socket_transport")
	_check_integration_endpoint(ctx)
	await _check_socket_transport(ctx)
	await _check_unparented_decision_dialogs(ctx)
	await _check_profile_draft_transport(ctx)

	# No connected backend is needed to safely close either WebSocket wrapper.
	var profile = Websocket.new()
	profile.close()
	profile.free()
	var match_socket = GameSocket.new()
	match_socket.close()
	match_socket.free()
	ctx.expect(true, "Godot 4 socket lifecycle methods complete without errors")
	await ctx.get_tree().process_frame

static func _check_socket_transport(ctx):
	# Real binary WebSocket exchange against an ephemeral local peer, not the backend.
	var listener = TCPServer.new()
	var error = listener.listen(0, "127.0.0.1")
	ctx.expect(error == OK, "Loopback server can listen")
	if error != OK:
		return
	var client = GameSocket.new()
	var received = []
	client.update_game_state.connect(func(state): received.append(state))
	error = client._client.connect_to_url("ws://127.0.0.1:%d/test" % listener.get_local_port())
	client._polling = error == OK
	var remote = null
	for i in range(100):
		if remote == null and listener.is_connection_available():
			remote = WebSocketPeer.new()
			remote.accept_stream(listener.take_connection())
		if remote != null:
			remote.poll()
		client._process(0)
		if client._client.get_ready_state() == WebSocketPeer.STATE_OPEN and remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN:
			break
		await ctx.get_tree().create_timer(0.002).timeout
	var opened = client._client.get_ready_state() == WebSocketPeer.STATE_OPEN
	ctx.expect(opened, "Godot WebSocket handshake completes")
	if opened:
		client.keep()
		for i in range(100):
			remote.poll()
			client._process(0)
			if remote.get_available_packet_count() > 0:
				break
			await ctx.get_tree().create_timer(0.002).timeout
		var got_packet = remote.get_available_packet_count() > 0
		ctx.expect(got_packet, "GameSocket sends a binary action")
		if got_packet:
			var response = GS.ClientGameMessages.ClientGameMessage.new()
			response.from_bytes(remote.get_packet())
			ctx.expect(response.has_keep() and not remote.was_string_packet(), "Binary action preserves protobuf payload")
		var update = GS.ServerGameMessages.ServerGameMessage.new()
		ctx.populate_state(update.new_updateGameStateP().new_game())
		remote.send(update.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		for i in range(100):
			remote.poll()
			client._process(0)
			if not received.is_empty():
				break
			await ctx.get_tree().create_timer(0.002).timeout
		ctx.expect(received.size() == 1 and not GS.is_waiting, "GameSocket polls and decodes a real binary snapshot")
	client.close()
	client.free()
	if remote != null:
		remote.close()
	listener.stop()

static func _check_profile_draft_transport(ctx):
	var transport = preload("res://src/GlobalScripts/SocketTransport.gd")
	var unopened := WebSocketPeer.new()
	ctx.expect(transport.send_bytes(unopened, PackedByteArray([1])) == ERR_UNAVAILABLE, "Shared transport rejects sends on unopened peers")
	var drained: Array = []
	transport.drain(unopened, func(packet): drained.append(packet))
	ctx.expect(drained.is_empty(), "Shared transport does not dispatch absent packets")
	ctx.expect(not transport.begin_close(unopened, "fixture") and unopened.get_ready_state() == WebSocketPeer.STATE_CLOSED, "Shared close is safe for an already closed peer")
	transport.discard_packets(unopened)
	ctx.expect(unopened.get_available_packet_count() == 0, "Detached packet discard handles an empty peer")
	for kind in ["profile", "draft"]:
		var listener = TCPServer.new()
		var error = listener.listen(0, "127.0.0.1")
		ctx.expect(error == OK, "Endpoint fixture listens locally")
		if error != OK:
			continue
		var client = Websocket.new() if kind == "profile" else DraftSocket.new()
		var failures_seen = []
		client.connection_failed.connect(func(reason): failures_seen.append(reason))
		var received = []
		if kind == "profile":
			client.got_login_response.connect(func(): received.append("login"))
		else:
			client.pick_requested.connect(func(_state, _cards, _message): received.append("offer"))
		error = client._client.connect_to_url("ws://127.0.0.1:%d/test" % listener.get_local_port())
		client._polling = error == OK
		var remote = null
		for i in range(100):
			if remote == null and listener.is_connection_available():
				remote = WebSocketPeer.new()
				remote.accept_stream(listener.take_connection())
			if remote != null:
				remote.poll()
			client._process(0)
			if remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN and client._client.get_ready_state() == WebSocketPeer.STATE_OPEN:
				break
			await ctx.get_tree().create_timer(0.002).timeout
		var opened = remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN and client._client.get_ready_state() == WebSocketPeer.STATE_OPEN
		ctx.expect(opened, "Endpoint handshake completes")
		if opened:
			if kind == "profile":
				var response = GS.ServerMessages.ServerMessage.new()
				var login = response.new_loginResponse()
				login.set_gameId("fixture-game")
				login.set_playerId("fixture-player")
				remote.send(response.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
			else:
				var response = GS.ServerGameMessages.ServerGameMessage.new()
				var offer = response.new_pickCard()
				offer.new_draft()
				offer.set_decisionId("33333333-3333-3333-3333-333333333333")
				offer.add_candidates().set_id("fixture-card")
				remote.send(response.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
			for i in range(100):
				remote.poll()
				client._process(0)
				if not received.is_empty():
					break
				await ctx.get_tree().create_timer(0.002).timeout
			ctx.expect(received.size() == 1, "Endpoint decodes binary response")
			if kind == "profile":
				ctx.expect(GS.playerId == "fixture-player" and GS.gameId == "fixture-game", "Profile login updates session")
			else:
				ctx.expect(client.pick_card("stale") == ERR_INVALID_PARAMETER, "Draft rejects stale candidate")
				ctx.expect(client.pick_card("fixture-card") == OK, "Draft accepts offered candidate")
				ctx.expect(client.pick_card("fixture-card") == ERR_INVALID_PARAMETER, "Draft rejects duplicate pick")
				for i in range(100):
					remote.poll()
					client._process(0)
					if remote.get_available_packet_count() > 0:
						break
					await ctx.get_tree().create_timer(0.002).timeout
				var pick_packet = remote.get_available_packet_count() > 0
				ctx.expect(pick_packet, "Draft transmits binary pick response")
				if pick_packet:
					var pick_msg = GS.ClientGameMessages.ClientGameMessage.new()
					pick_msg.from_bytes(remote.get_packet())
					ctx.expect(pick_msg.has_pickCardResponse() and pick_msg.get_pickCardResponse().get_decisionId() == "33333333-3333-3333-3333-333333333333", "Draft pick echoes decisionId")
			remote.close(1001, "fixture shutdown")
			for i in range(100):
				remote.poll()
				client._process(0)
				if not client._polling:
					break
				await ctx.get_tree().create_timer(0.002).timeout
			ctx.expect(not client._polling and failures_seen.size() == 1, "Unexpected endpoint closure signals once")
		client.close()
		client._process(0)
		ctx.expect(not client._polling, "Explicit close stops polling")
		client.free()
		if remote != null:
			remote.close()
		listener.stop()
	GS.playerId = "player"
	GS.is_waiting = false
	GS.connection_error = ""

static func _check_integration_endpoint(ctx):
	var existed = OS.has_environment("OMEN_TEST_PORT")
	var previous = OS.get_environment("OMEN_TEST_PORT")
	OS.unset_environment("OMEN_TEST_PORT")
	ctx.expect(GS.get_server_base() == "wss://omen.atalaymertileri.com", "Production endpoint uses TLS wss")
	OS.set_environment("OMEN_TEST_PORT", "18080")
	ctx.expect(GS.get_server_base() == "ws://127.0.0.1:18080", "Integration endpoint is loopback only")
	for invalid in ["", "remote.example", "0", "65536"]:
		OS.set_environment("OMEN_TEST_PORT", invalid)
		ctx.expect(GS.get_server_base() == "ws://127.0.0.1:0", "Invalid integration endpoint cannot fall back to production")
	if existed:
		OS.set_environment("OMEN_TEST_PORT", previous)
	else:
		OS.unset_environment("OMEN_TEST_PORT")

	# D4 / SEC-10: Production URL validation enforces wss:// for non-loopback hosts.
	ctx.expect(GS.validate_server_url("wss://omen.atalaymertileri.com/") == "wss://omen.atalaymertileri.com", "WSS production URL accepted")
	ctx.expect(GS.validate_server_url("ws://localhost:8080") == "ws://localhost:8080", "Loopback localhost ws:// accepted")
	ctx.expect(GS.validate_server_url("ws://127.0.0.1:18080/") == "ws://127.0.0.1:18080", "Loopback 127.0.0.1 ws:// accepted")
	ctx.expect(GS.validate_server_url("ws://[::1]:8080") == "ws://[::1]:8080", "Loopback IPv6 ws:// accepted")
	for rejected in ["ws://omen.atalaymertileri.com", "ws://evil.example:8080", "http://localhost:8080", "wss://", ""]:
		ctx.expect(GS.validate_server_url(rejected) == "", "Disallowed server URL rejected: " + rejected)

	# D2: Verify connect_to_server() sends first-message protobuf Authenticate / AuthenticateGame.
	_check_auth_frame_encoding(ctx)

static func _check_auth_frame_encoding(ctx):
	var cm = GS.ClientMessages.ClientMessage.new()
	var auth = cm.new_authenticate()
	auth.set_sessionToken("test-opaque-token")
	auth.set_displayName("Tester")
	var decoded = GS.ClientMessages.ClientMessage.new()
	ctx.expect(decoded.from_bytes(cm.to_bytes()) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and decoded.has_authenticate()
		and decoded.get_authenticate().get_sessionToken() == "test-opaque-token"
		and decoded.get_authenticate().get_displayName() == "Tester",
		"Profile Authenticate protobuf round-trips cleanly")

	var gm = GS.ClientGameMessages.ClientGameMessage.new()
	gm.new_authenticate().set_sessionToken("test-opaque-token")
	var decoded_game = GS.ClientGameMessages.ClientGameMessage.new()
	ctx.expect(decoded_game.from_bytes(gm.to_bytes()) == GS.ClientGameMessages.PB_ERR.NO_ERRORS
		and decoded_game.has_authenticate()
		and decoded_game.get_authenticate().get_sessionToken() == "test-opaque-token",
		"Game AuthenticateGame protobuf round-trips cleanly")

static func _check_unparented_decision_dialogs(ctx):
	# Regression for live itch.io crash: GameBoard polls an unparented RankedGameSocket
	# (is_inside_tree() == false), so Forecast / OptionalReplacement / AI Reveal must
	# resolve the SceneTree safely without get_tree() returning null.
	var listener := TCPServer.new()
	var error := listener.listen(0, "127.0.0.1")
	ctx.expect(error == OK, "Decision dialog loopback listener starts")
	if error != OK:
		return
	var RankedGameSocket = preload("res://src/GameBoard/RankedGameSocket.gd")
	var client = RankedGameSocket.new()
	ctx.expect(not client.is_inside_tree(), "Regression fixture uses an unparented RankedGameSocket")
	error = client._client.connect_to_url("ws://127.0.0.1:%d/test" % listener.get_local_port())
	client._polling = error == OK
	var remote: WebSocketPeer = null
	for _i in range(100):
		if remote == null and listener.is_connection_available():
			remote = WebSocketPeer.new()
			remote.accept_stream(listener.take_connection())
		if remote != null:
			remote.poll()
		client._process(0)
		if client._client.get_ready_state() == WebSocketPeer.STATE_OPEN and remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN:
			break
		await ctx.get_tree().create_timer(0.002).timeout
	var opened: bool = client._client.get_ready_state() == WebSocketPeer.STATE_OPEN and remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN
	ctx.expect(opened, "Decision dialog loopback handshake opens")
	if opened:
		# 1. Forecast (OrderCards with forecast=true) mounts dialog and submits OrderCardsResponse on confirm.
		var fc_msg = GS.ServerGameMessages.ServerGameMessage.new()
		var fc = fc_msg.new_orderCards()
		fc.set_forecast(true)
		fc.set_decisionId("44444444-4444-4444-4444-444444444444")
		ctx.populate_state(fc.new_game())
		var c1 = fc.add_cardsToOrder()
		c1.set_id("fc-card-1")
		c1.set_name("Parallax Probe")
		var c2 = fc.add_cardsToOrder()
		c2.set_id("fc-card-2")
		c2.set_name("Data Sift")
		client.decode_proto_message(fc_msg.to_bytes())
		ctx.expect(is_instance_valid(client._forecast_dialog) and client._forecast_dialog.is_inside_tree(),
			"Unparented RankedGameSocket mounts visual ForecastModal in SceneTree root")
		if is_instance_valid(client._forecast_dialog):
			ctx.expect(client._forecast_dialog.find_child("TopZone", true, false) != null
				and client._forecast_dialog.find_child("BottomZone", true, false) != null
				and client._forecast_dialog.find_child("ConfirmForecastButton", true, false) != null,
				"ForecastModal renders TopZone, BottomZone, and ConfirmForecastButton")
			client._forecast_dialog.confirmed.emit()
		for _i in range(100):
			remote.poll()
			client._process(0)
			if remote.get_available_packet_count() > 0:
				break
			await ctx.get_tree().create_timer(0.002).timeout
		var got_fc := remote.get_available_packet_count() > 0
		ctx.expect(got_fc, "Confirming Forecast dialog transmits OrderCardsResponse")
		if got_fc:
			var resp = GS.ClientGameMessages.ClientGameMessage.new()
			resp.from_bytes(remote.get_packet())
			ctx.expect(resp.has_orderCardsResponse()
				and resp.get_orderCardsResponse().get_decisionId() == "44444444-4444-4444-4444-444444444444"
				and resp.get_orderCardsResponse().get_orderedCards().size() == 2,
				"Forecast response echoes decisionId and ordered cards")

		# 2. Canceling/closing Forecast dialog still submits current order instead of softlocking match.
		var fc2_msg = GS.ServerGameMessages.ServerGameMessage.new()
		var fc2 = fc2_msg.new_orderCards()
		fc2.set_forecast(true)
		fc2.set_decisionId("55555555-5555-5555-5555-555555555555")
		ctx.populate_state(fc2.new_game())
		var c3 = fc2.add_cardsToOrder()
		c3.set_id("fc-card-3")
		c3.set_name("Tactical Briefing")
		client.decode_proto_message(fc2_msg.to_bytes())
		if is_instance_valid(client._forecast_dialog):
			client._forecast_dialog.canceled.emit()
		for _i in range(100):
			remote.poll()
			client._process(0)
			if remote.get_available_packet_count() > 0:
				break
			await ctx.get_tree().create_timer(0.002).timeout
		var got_fc2 := remote.get_available_packet_count() > 0
		ctx.expect(got_fc2, "Dismissing Forecast dialog submits default order without softlocking")
		if got_fc2:
			var resp2 = GS.ClientGameMessages.ClientGameMessage.new()
			resp2.from_bytes(remote.get_packet())
			ctx.expect(resp2.has_orderCardsResponse()
				and resp2.get_orderCardsResponse().get_decisionId() == "55555555-5555-5555-5555-555555555555",
				"Dismissed Forecast echoes decisionId cleanly")

		# 3. OptionalReplacementChoice mounts cleanly on unparented RankedGameSocket and sends response.
		var opt_msg = GS.ServerGameMessages.ServerGameMessage.new()
		var opt = opt_msg.new_optionalReplacementChoice()
		opt.set_decisionId("66666666-6666-6666-6666-666666666666")
		opt.set_abilityId("ability-1")
		opt.set_abilityText("You may draw a card instead.")
		opt.set_eventSummary("Deal 2 damage")
		ctx.populate_state(opt.new_game())
		client.decode_proto_message(opt_msg.to_bytes())
		ctx.expect(is_instance_valid(client._optional_choice_dialog) and client._optional_choice_dialog.is_inside_tree(),
			"Unparented RankedGameSocket mounts OptionalReplacementChoice dialog in SceneTree root")
		if is_instance_valid(client._optional_choice_dialog):
			client._optional_choice_dialog.confirmed.emit()
		for _i in range(100):
			remote.poll()
			client._process(0)
			if remote.get_available_packet_count() > 0:
				break
			await ctx.get_tree().create_timer(0.002).timeout
		var got_opt := remote.get_available_packet_count() > 0
		ctx.expect(got_opt, "Confirming OptionalReplacementChoice transmits response")
		if got_opt:
			var opt_resp = GS.ClientGameMessages.ClientGameMessage.new()
			opt_resp.from_bytes(remote.get_packet())
			ctx.expect(opt_resp.has_optionalReplacementChoiceResponse()
				and opt_resp.get_optionalReplacementChoiceResponse().get_decisionId() == "66666666-6666-6666-6666-666666666666",
				"OptionalReplacementChoice response echoes decisionId")

		# 4. AI-vs-AI RevealCards timer resolves SceneTree safely on unparented RankedGameSocket.
		var prev_ai_spec := bool(GS.is_spectating_ai_match)
		GS.is_spectating_ai_match = true
		var rev_msg = GS.ServerGameMessages.ServerGameMessage.new()
		var rev = rev_msg.new_revealCards()
		rev.set_messageP("Revealed card")
		ctx.populate_state(rev.new_game())
		client.decode_proto_message(rev_msg.to_bytes())
		ctx.expect(GS.popup_message == "Revealed card",
			"Unparented RankedGameSocket handles AI-vs-AI RevealCards timer without null SceneTree error")
		GS.is_spectating_ai_match = prev_ai_spec
		GS.clear_popup()

		# 5. Closing socket cleans up any open decision dialog and resets keepalive.
		ctx.expect(client._client.heartbeat_interval == SocketTransport.DEFAULT_HEARTBEAT_INTERVAL_SEC,
			"Connected RankedGameSocket configures periodic WebSocket heartbeat keepalive")
		client.decode_proto_message(fc2_msg.to_bytes())
		ctx.expect(is_instance_valid(client._forecast_dialog), "Forecast dialog opens before close cleanup check")
		client.close()
		ctx.expect(client._forecast_dialog == null, "GameSocket.close() clears and frees open Forecast dialog")
		ctx.expect(client._client.heartbeat_interval == 0.0,
			"Closing socket clears WebSocket heartbeat_interval cleanly")
	else:
		client.close()
	# Verify SocketTransport.configure_keepalive and begin_close primitives directly.
	var probe_peer := WebSocketPeer.new()
	ctx.expect(SocketTransport.DEFAULT_HEARTBEAT_INTERVAL_SEC >= 10.0 and SocketTransport.DEFAULT_HEARTBEAT_INTERVAL_SEC <= 30.0,
		"SocketTransport default heartbeat interval stays below reverse-proxy 60s idle timeouts")
	SocketTransport.configure_keepalive(probe_peer)
	ctx.expect(probe_peer.heartbeat_interval == SocketTransport.DEFAULT_HEARTBEAT_INTERVAL_SEC,
		"SocketTransport.configure_keepalive applies default heartbeat interval")
	SocketTransport.begin_close(probe_peer, "test close")
	ctx.expect(probe_peer.heartbeat_interval == 0.0,
		"SocketTransport.begin_close disables heartbeat interval on shutdown")
	await ctx.get_tree().process_frame
	client.free()
	if remote != null:
		remote.close()
	listener.stop()
	GS.pending_decision = ""
	GS.is_waiting = false
	GS.connection_error = ""

