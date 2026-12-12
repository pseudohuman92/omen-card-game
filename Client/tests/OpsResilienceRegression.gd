extends Control

# Headless & xvfb-run regression scene for OMEN-OPS-001 client resilience, timers, and account UI.

const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const RankedGameSocket = preload("res://src/GameBoard/RankedGameSocket.gd")
const AccountPanel = preload("res://src/MainMenu/AccountPanel.gd")
const MainMenuScene = preload("res://src/MainMenu/MainMenu.tscn")

var _failures: Array[String] = []

func _assert(cond: bool, msg: String) -> void:
	if not cond:
		_failures.append(msg)
		push_error("OPS_REGRESSION_FAIL: " + msg)

func _ready() -> void:
	_test_typed_login_response_and_account_store()
	_test_ranked_game_socket_connection_status_out_of_band()
	await _test_main_menu_account_and_reconnect_ui()
	await _test_draft_pick_timer_ui()
	await get_tree().process_frame
	if _failures.is_empty():
		print("OPS_RESILIENCE_REGRESSION_PASS checks=4")
		get_tree().quit(0)
	else:
		print("OPS_RESILIENCE_REGRESSION_FAIL count=%d details=%s" % [_failures.size(), "; ".join(_failures)])
		get_tree().quit(1)

func _test_typed_login_response_and_account_store() -> void:
	AccountStateStore.clear_on_logout()
	var sm = GS.ServerMessages.ServerMessage.new()
	var lr = sm.new_loginResponse()
	lr.set_gameId("11111111-1111-1111-1111-111111111111")
	lr.set_playerId("22222222-2222-2222-2222-222222222222")
	lr.set_sessionToken("tok_abc123")
	lr.set_sessionId("33333333-3333-3333-3333-333333333333")
	lr.set_displayName("Archon")
	lr.set_game_type(GS.Types.GameType.P2_DRAFT)
	lr.set_is_registered(true)
	lr.set_account_email("archon@omen.gg")

	var sock = RankedProfileSocket.new()
	var received_reconnect: Dictionary = {}
	sock.reconnect_available.connect(func(info): received_reconnect.merge(info, true))
	sock.decode_proto_message(sm.to_bytes())

	_assert(AccountStateStore.is_registered, "Expected is_registered=true from LoginResponse")
	_assert(AccountStateStore.account_email == "archon@omen.gg", "Expected account_email populated")
	_assert(AccountStateStore.has_pending_reconnect(), "Expected pending reconnect populated")
	_assert(AccountStateStore.is_pending_draft_reconnect(), "Expected draft reconnect flag")
	_assert(str(received_reconnect.get("game_id", "")) == "11111111-1111-1111-1111-111111111111", "Expected reconnect_available signal")

	# Verify LogoutResponse clears session and account state cleanly.
	var sm_out = GS.ServerMessages.ServerMessage.new()
	var lo = sm_out.new_logoutResponse()
	lo.set_success(true)
	lo.set_status_message("Logged out.")
	var logout_state: Dictionary = {"fired": false}
	sock.logout_received.connect(func(_d): logout_state["fired"] = true)
	sock.decode_proto_message(sm_out.to_bytes())
	_assert(bool(logout_state["fired"]), "Expected logout_received signal")
	_assert(not AccountStateStore.is_registered, "Logout must clear is_registered")
	_assert(GS.session_token.is_empty(), "Logout must clear GS.session_token")
	sock.free()

func _test_ranked_game_socket_connection_status_out_of_band() -> void:
	GS.is_waiting = true
	GS.pending_decision = "keep_me"
	var gsock = RankedGameSocket.new()
	var captured: Dictionary = {}
	gsock.connection_status_updated.connect(func(d): captured.merge(d, true))

	var sgm = GS.ServerGameMessages.ServerGameMessage.new()
	var cs = sgm.new_connectionStatusUpdate()
	cs.set_player_id("opp-1")
	cs.set_disconnected(true)
	cs.set_remaining_seconds(90)
	cs.set_status_message("Opponent disconnected.")
	gsock.decode_proto_message(sgm.to_bytes())

	_assert(bool(captured.get("disconnected", false)), "Expected disconnected=true in ConnectionStatusUpdate")
	_assert(int(captured.get("remaining_seconds", 0)) == 90, "Expected 90s remaining in ConnectionStatusUpdate")
	_assert(GS.is_waiting == true, "ConnectionStatusUpdate must NOT clobber GS.is_waiting")
	_assert(GS.pending_decision == "keep_me", "ConnectionStatusUpdate must NOT clobber GS.pending_decision")
	gsock.free()

func _capture_if_enabled(filename: String) -> void:
	var capture_dir: String = OS.get_environment("OMEN_OPS_CAPTURE_DIR")
	if capture_dir.is_empty():
		return
	await get_tree().process_frame
	await get_tree().process_frame
	var img: Image = get_viewport().get_texture().get_image()
	if img != null:
		img.save_png(capture_dir.path_join(filename))

func _test_main_menu_account_and_reconnect_ui() -> void:
	var sm = GS.ServerMessages.ServerMessage.new()
	var lr = sm.new_loginResponse()
	lr.set_gameId("44444444-4444-4444-4444-444444444444")
	lr.set_playerId("55555555-5555-5555-5555-555555555555")
	lr.set_displayName("Archon")
	lr.set_game_type(GS.Types.GameType.BO3_CONSTRUCTED)
	lr.set_series_id("44444444-4444-4444-4444-444444444444")
	lr.set_is_registered(true)
	lr.set_account_email("archon@omen.gg")
	AccountStateStore.store_from_login_response(lr)

	var menu = MainMenuScene.instantiate()
	add_child(menu)
	_assert(is_instance_valid(menu.account_button), "MainMenu must create MainMenuAccountButton")
	_assert(is_instance_valid(menu.account_panel), "MainMenu must create AccountPanel")
	_assert(is_instance_valid(menu.reconnect_banner), "MainMenu must create ReconnectBanner")
	_assert(menu.reconnect_banner.visible, "ReconnectBanner must be visible when reconnect is pending")
	await _capture_if_enabled("ops001_reconnect_menu.png")
	menu.open_account_panel()
	_assert(menu.account_panel.visible, "AccountPanel must open cleanly")
	await _capture_if_enabled("ops001_account_panel.png")
	menu.account_panel.close_panel()
	menu.queue_free()
	await get_tree().process_frame
	AccountStateStore.clear_on_logout()

func _test_draft_pick_timer_ui() -> void:
	var DraftScene = preload("res://src/Draft/Draft.tscn")
	GS.draft_id = ""
	GS.queue_type = GS.Types.GameType.AI_DRAFT
	var draft = DraftScene.instantiate()
	add_child(draft)
	await get_tree().process_frame
	draft._pick_timeout_seconds = 45
	draft._pick_deadline_unix_ms = int(Time.get_unix_time_from_system() * 1000.0) + 27000
	draft._update_pick_timer_display()
	_assert(is_instance_valid(draft._pick_timer_label), "Draft must create PickTimerLabel")
	_assert(draft._pick_timer_label.text.begins_with("PICK TIMER"), "Draft PickTimerLabel must display countdown")
	await _capture_if_enabled("ops001_draft_timer.png")
	draft.queue_free()
	await get_tree().process_frame
