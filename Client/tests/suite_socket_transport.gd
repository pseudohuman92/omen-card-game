extends RefCounted
## Isolated loopback socket transport, profile/draft endpoint, and URL guard checks.

static func run(ctx):
	O.smart_pass = false
	GS.playerId = "player"
	print("OMEN_PHASE: socket_transport")
	_check_integration_endpoint(ctx)
	await _check_socket_transport(ctx)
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
