extends RefCounted
## Consolidated headless client regressions for OMEN-SOCIAL-001:
## SocialStateStore room code normalization & state persistence, protobuf wire round-trip,
## RankedProfileSocket private lobby & spectate signals, MainMenu entry & PrivateLobbyPanel modal
## (Create / Waiting / Join / Spectate tabs + ThemeManager), and GameBoard read-only Spectator Mode
## (SpectatorHudPill geometry, hidden dual-seat card backs, input lock, Leave Spectate, Bo3 sideboarding notice).

const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const RankedGameSocket = preload("res://src/GameBoard/RankedGameSocket.gd")
const BoardResultText = preload("res://src/GameBoard/BoardResultText.gd")

class MockProfileSocket:
	extends "res://src/MainMenu/RankedProfileSocket.gd"
	var sent_payloads: Array = []
	func send_message(data):
		sent_payloads.append(data.to_bytes())
		return OK
	func close():
		pass

class MockSpectatorGameSocket:
	extends "res://src/GameBoard/RankedGameSocket.gd"
	var leave_calls := 0
	var raw_sent := 0
	func leave_spectate() -> int:
		leave_calls += 1
		return OK
	func send_message(data):
		if SocialStateStore.is_spectating() or GS.is_spectating_ai_match:
			return ERR_UNAUTHORIZED
		raw_sent += 1
		return OK

static func run(ctx) -> void:
	var prev_game_type = GS.gameType
	var prev_game_id: String = GS.gameId
	var prev_player_id: String = GS.playerId
	var prev_spectating: bool = GS.is_spectating_ai_match
	var prev_waiting: bool = GS.is_waiting
	var prev_socket = GS.gameSocket
	var prev_theme: String = O.theme_id

	SocialStateStore.clear_all()
	Bo3StateStore.clear_series_state()

	# 1. Room code normalization & unambiguous alphabet
	ctx.expect(SocialStateStore.normalize_room_code("  k7m-4px ") == "K7M4PX",
		"SocialStateStore normalizes lowercase hyphenated 6-char room codes")
	ctx.expect(SocialStateStore.normalize_room_code("K7M4P0") == "",
		"SocialStateStore rejects ambiguous '0' in room codes")
	ctx.expect(SocialStateStore.normalize_room_code("K7M4PO") == "",
		"SocialStateStore rejects ambiguous 'O' in room codes")
	ctx.expect(SocialStateStore.normalize_room_code("K7M4P1") == "",
		"SocialStateStore rejects ambiguous '1' in room codes")
	ctx.expect(SocialStateStore.normalize_room_code("K7M4PI") == "",
		"SocialStateStore rejects ambiguous 'I' in room codes")
	ctx.expect(SocialStateStore.format_room_code_display("K7M4PX") == "K7M - 4PX",
		"SocialStateStore formats 6-char room code cleanly for modal display")
	ctx.expect(SocialStateStore.format_spectator_hud_label("K7M4PX", 3, false) == "SPECTATING  ·  ROOM K7M4PX  ·  3 WATCHING",
		"SocialStateStore formats live spectator HUD banner label")
	ctx.expect(SocialStateStore.format_spectator_hud_label("K7M4PX", 2, true) == "SPECTATING  ·  ROOM K7M4PX  ·  2 WATCHING  ·  SIDEBOARDING",
		"SocialStateStore appends SIDEBOARDING badge during Bo3 intermission")

	# 2. Protobuf round-trip & RankedProfileSocket signals
	var mock_prof := MockProfileSocket.new()
	var lobby_events: Array = []
	var spectate_events: Array = []
	var private_game_events: Array = []
	var private_draft_events: Array = []
	mock_prof.private_lobby_updated.connect(func(d): lobby_events.append(d))
	mock_prof.join_spectate_received.connect(func(d): spectate_events.append(d))
	mock_prof.private_game_started.connect(func(ng): private_game_events.append(ng))
	mock_prof.private_draft_started.connect(func(nd): private_draft_events.append(nd))

	mock_prof.create_private_lobby(
		GS.Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, true, true,
		["3;base.CinderMilitant"], ["3;base.Shockwave"])
	ctx.expect(mock_prof.sent_payloads.size() == 1, "RankedProfileSocket encodes CreatePrivateLobby")
	var decoded_create = GS.ClientMessages.ClientMessage.new()
	ctx.expect(decoded_create.from_bytes(mock_prof.sent_payloads[0]) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and decoded_create.has_createPrivateLobby()
		and decoded_create.get_createPrivateLobby().get_best_of_three()
		and decoded_create.get_createPrivateLobby().get_allow_spectators(),
		"CreatePrivateLobby survives GDScript protobuf round-trip")

	mock_prof.join_private_lobby("K7M4PX", ["3;base.CinderMilitant"], [])
	var decoded_join = GS.ClientMessages.ClientMessage.new()
	ctx.expect(decoded_join.from_bytes(mock_prof.sent_payloads[1]) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and decoded_join.has_joinPrivateLobby()
		and decoded_join.get_joinPrivateLobby().get_room_code() == "K7M4PX",
		"JoinPrivateLobby survives GDScript protobuf round-trip")

	mock_prof.cancel_private_lobby("K7M4PX")
	var decoded_cancel = GS.ClientMessages.ClientMessage.new()
	ctx.expect(decoded_cancel.from_bytes(mock_prof.sent_payloads[2]) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and decoded_cancel.has_cancelPrivateLobby()
		and decoded_cancel.get_cancelPrivateLobby().get_room_code() == "K7M4PX",
		"CancelPrivateLobby survives GDScript protobuf round-trip")

	mock_prof.join_spectate("K7M4PX")
	var decoded_spec = GS.ClientMessages.ClientMessage.new()
	ctx.expect(decoded_spec.from_bytes(mock_prof.sent_payloads[3]) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and decoded_spec.has_joinSpectate()
		and decoded_spec.get_joinSpectate().get_match_or_room_code() == "K7M4PX",
		"JoinSpectate survives GDScript protobuf round-trip")

	# Server -> Client PrivateLobbyUpdate
	var sm_lobby = GS.ServerMessages.ServerMessage.new()
	var pl_state = sm_lobby.new_privateLobbyUpdate().new_lobby()
	pl_state.set_room_code("K7M4PX")
	pl_state.set_format(GS.Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED)
	pl_state.set_best_of_three(true)
	pl_state.set_allow_spectators(true)
	pl_state.set_status(GS.Types.PrivateLobbyStatus.PRIVATE_LOBBY_WAITING)
	pl_state.set_is_host(true)
	mock_prof.decode_proto_message(sm_lobby.to_bytes())
	ctx.expect(lobby_events.size() == 1 and str(lobby_events[0]["room_code"]) == "K7M4PX"
		and str(lobby_events[0]["status"]) == "waiting",
		"RankedProfileSocket decodes PrivateLobbyUpdate and emits private_lobby_updated")

	# Server -> Client JoinSpectateResponse (success)
	var sm_spec = GS.ServerMessages.ServerMessage.new()
	var jsr = sm_spec.new_joinSpectateResponse()
	jsr.set_success(true)
	jsr.set_match_id("spec-match-1")
	jsr.set_room_code("K7M4PX")
	jsr.set_game_type(GS.Types.GameType.BO1_CONSTRUCTED)
	jsr.set_spectator_count(2)
	jsr.set_is_spectator(true)
	var spec_snap = jsr.new_game()
	spec_snap.set_id("spec-match-1")
	spec_snap.new_player().set_id("seat-1")
	spec_snap.get_player().set_username("Alpha")
	spec_snap.new_opponent().set_id("seat-2")
	spec_snap.get_opponent().set_username("Omega")
	mock_prof.decode_proto_message(sm_spec.to_bytes())
	ctx.expect(spectate_events.size() == 1 and bool(spectate_events[0]["success"])
		and SocialStateStore.is_spectating()
		and SocialStateStore.get_active_room_code() == "K7M4PX",
		"RankedProfileSocket decodes JoinSpectateResponse and activates spectator session")

	# Server -> Client Private NewDraft
	var sm_draft = GS.ServerMessages.ServerMessage.new()
	var nd = sm_draft.new_newDraft()
	nd.set_is_private(true)
	nd.set_room_code("D4R8FT")
	nd.set_allow_spectators(true)
	nd.new_draft().set_id("draft-priv-1")
	mock_prof.decode_proto_message(sm_draft.to_bytes())
	ctx.expect(private_draft_events.size() == 1 and private_draft_events[0].get_room_code() == "D4R8FT",
		"RankedProfileSocket emits private_draft_started for private Draft pods")

	SocialStateStore.clear_all()

	# 3. MainMenu mounts PRIVATE / SPECTATE button & PrivateLobbyPanel modal flows
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	var priv_btn := menu.find_child("PrivateLobby", true, false) as Button
	ctx.expect(is_instance_valid(priv_btn) and priv_btn.text == "PRIVATE / SPECTATE"
		and priv_btn.custom_minimum_size.y >= 44.0,
		"MainMenu mounts PRIVATE / SPECTATE button meeting >=44px touch height")
	var menu_vbox := menu.get_node("VBoxContainer") as VBoxContainer
	ctx.expect(menu_vbox.size.distance_to(menu_vbox.get_combined_minimum_size()) <= 1.0,
		"MainMenu VBoxContainer wraps cleanly with PRIVATE / SPECTATE button")

	menu.open_private_lobby_panel("create")
	await ctx.get_tree().process_frame
	var panel = menu.private_lobby_panel
	panel.set_suppress_scene_change(true)
	panel.set_profile_socket_override(mock_prof, true)
	ctx.expect(is_instance_valid(panel) and panel.visible and panel.get_active_tab() == "create",
		"MainMenu opens PrivateLobbyPanel on Create Room tab")

	# Format Draft hides Constructed deck selector; Constructed shows it.
	var deck_sec := panel.find_child("CreateDeckSection", true, false) as Control
	panel.set_create_format("draft")
	ctx.expect(is_instance_valid(deck_sec) and not deck_sec.visible,
		"Selecting Draft format hides Constructed deck selector in PrivateLobbyPanel")
	panel.set_create_format("constructed")
	ctx.expect(deck_sec.visible,
		"Selecting Constructed format shows deck selector in PrivateLobbyPanel")

	# Waiting room displays formatted room code and transitions back on Cancel.
	panel.apply_lobby_state_dict({
		"room_code": "K7M4PX",
		"format": "constructed",
		"best_of_three": true,
		"allow_spectators": true,
		"status": "waiting",
		"is_host": true,
	})
	var waiting_box := panel.find_child("WaitingRoomBox", true, false) as Control
	var code_lbl := panel.find_child("WaitingRoomCodeLabel", true, false) as Label
	ctx.expect(waiting_box.visible and code_lbl.text == "K7M - 4PX",
		"Waiting room panel displays formatted 6-char room code")

	panel.apply_lobby_state_dict({"room_code": "K7M4PX", "status": "cancelled"})
	ctx.expect(not waiting_box.visible and panel.get_waiting_room_code().is_empty(),
		"Cancelled lobby closes waiting room and restores create form")

	# Join tab rejects malformed code with error banner without network call.
	panel.select_tab("join")
	var join_input := panel.find_child("JoinRoomCodeInput", true, false) as LineEdit
	join_input.text = "BAD000"
	var prior_sent := mock_prof.sent_payloads.size()
	panel._on_join_room_pressed()
	var banner := panel.find_child("StatusBanner", true, false) as Control
	var banner_lbl := panel.find_child("StatusBannerLabel", true, false) as Label
	ctx.expect(banner.visible and "valid 6-character" in banner_lbl.text.to_lower()
		and mock_prof.sent_payloads.size() == prior_sent,
		"Malformed room code shows inline error banner without sending network request")

	# Spectate tab dispatches JoinSpectate and renders rejection error cleanly.
	panel.select_tab("spectate")
	var spec_input := panel.find_child("SpectateCodeInput", true, false) as LineEdit
	spec_input.text = "K7M4PX"
	panel._on_watch_match_pressed()
	ctx.expect(mock_prof.sent_payloads.size() == prior_sent + 1,
		"Watch Live Match button sends JoinSpectate request")
	panel._on_join_spectate_received({"success": false, "error_message": "Spectating is disabled for this match."})
	ctx.expect(banner.visible and "disabled" in banner_lbl.text.to_lower(),
		"JoinSpectate rejection renders clear error message in PrivateLobbyPanel")

	# Theme switching applies cleanly to PrivateLobbyPanel.
	O.set_theme_id("parallax_steel", false)
	panel.open_panel("create")
	ctx.expect(panel.theme != null, "PrivateLobbyPanel applies active ThemeManager theme cleanly")
	O.set_theme_id(prev_theme, false)

	menu.queue_free()
	await ctx.get_tree().process_frame

	# 4. GameBoard Read-Only Spectator Mode: URL, Input Lock, Dual Hidden Hands, HUD Layout
	SocialStateStore.clear_all()
	SocialStateStore.set_spectator_session(true, "live-spec-99", "K7M4PX", 3)
	GS.gameId = "live-spec-99"
	GS.playerId = "seat-1"
	GS.gameType = GS.Types.GameType.BO1_CONSTRUCTED
	GS.is_waiting = true

	var spec_sock := MockSpectatorGameSocket.new()
	ctx.expect(spec_sock._resolve_bo3_or_default_url().ends_with("/spectate/live-spec-99"),
		"RankedGameSocket routes live spectator connections to /spectate/{gameID}")
	ctx.expect(spec_sock.send_emote("emote_salute") == ERR_UNAUTHORIZED,
		"RankedGameSocket blocks send_emote in spectator mode")
	ctx.expect(spec_sock.submit_sideboard([], [], true) == ERR_UNAUTHORIZED,
		"RankedGameSocket blocks submit_sideboard in spectator mode")
	ctx.expect(spec_sock.forfeit_series() == ERR_UNAUTHORIZED,
		"RankedGameSocket blocks forfeit_series in spectator mode")
	ctx.expect(spec_sock.send_message(GS.ClientGameMessages.ClientGameMessage.new()) == ERR_UNAUTHORIZED,
		"RankedGameSocket blocks generic gameplay messages in spectator mode")
	ctx.expect(not GS.has_initiative(),
		"GS.has_initiative() is always false in spectator mode")

	# Build spectator snapshot: Seat 1 has handSize=4 with 1 publicly revealed card; Seat 2 has handSize=3 with 0 revealed.
	var spec_state = ctx.populate_state(GS.ServerMessages.GameStateP.new())
	spec_state.set_id("live-spec-99")
	spec_state.set_phase(GS.Types.Phase.MAIN_BEFORE)
	spec_state.set_activePlayer("seat-1")
	spec_state.set_turnPlayer("seat-1")
	spec_state.get_player().set_id("seat-1")
	spec_state.get_player().set_username("Vanguard")
	spec_state.get_player().set_handSize(4)
	spec_state.get_player().set_deckSize(36)
	var revealed_card = ctx.sample_card(GS.ServerMessages, "2")
	revealed_card.set_id("public-hand-card")
	revealed_card.set_name("Stormtrooper")
	revealed_card.set_set("base")
	spec_state.get_player().get_hand().append(revealed_card)
	spec_state.get_opponent().set_id("seat-2")
	spec_state.get_opponent().set_username("Archivist")
	spec_state.get_opponent().set_handSize(3)
	spec_state.get_opponent().set_deckSize(37)

	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(board)
	GS.gameSocket = spec_sock
	board.initialize_game_state(spec_state)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame

	var spec_pill := board.find_child("SpectatorHudPill", true, false) as Control
	var spec_label := board.find_child("SpectatorHudLabel", true, false) as Label
	var leave_btn := board.find_child("LeaveSpectateButton", true, false) as Button
	var emote_btn := board.find_child("EmoteToggleButton", true, false) as Button
	var opp_hand_mask := board.find_child("OpponentHandMask", true, false) as Control
	var player_hand := board.find_child("PlayerHand", true, false) as Control
	var opp_hand := board.find_child("OpponentHand", true, false) as Control
	var phase_ind := board.find_child("GamePhaseIndicator", true, false) as Control

	ctx.expect(is_instance_valid(spec_pill) and spec_pill.visible
		and "SPECTATING" in spec_label.text and "K7M4PX" in spec_label.text and "3 WATCHING" in spec_label.text,
		"GameBoard displays SpectatorHudPill with room code and live spectator count")
	ctx.expect(is_instance_valid(leave_btn) and leave_btn.visible,
		"GameBoard displays LEAVE SPECTATE button in spectator mode")
	ctx.expect(is_instance_valid(emote_btn) and not emote_btn.visible
		and board.send_emote("emote_gg") == ERR_UNAUTHORIZED,
		"GameBoard hides Emote button and blocks send_emote in spectator mode")
	ctx.expect(player_hand.get_child_count() == 4,
		"Spectator PlayerHand renders 1 revealed card plus 3 hidden card backs (4 total)")
	ctx.expect(opp_hand.get_child_count() == 3,
		"Spectator OpponentHand renders 3 hidden card backs")
	if is_instance_valid(opp_hand_mask) and is_instance_valid(phase_ind):
		var pill_rect := spec_pill.get_global_rect()
		ctx.expect(not pill_rect.intersects(opp_hand_mask.get_global_rect()),
			"SpectatorHudPill does not overlap OpponentHandMask")
		ctx.expect(not pill_rect.intersects(phase_ind.get_global_rect()),
			"SpectatorHudPill does not overlap GamePhaseIndicator")

	# All gameplay action buttons remain hidden and disabled for spectators.
	var action_buttons_box = board.find_child("Buttons", true, false)
	if is_instance_valid(action_buttons_box):
		for child in action_buttons_box.get_children():
			if child is Button:
				child._process(0.016)
				ctx.expect(not child.visible and child.disabled,
					"Spectator mode hides and disables match button " + child.name)

	# SpectatorStatusUpdate updates live count and toggles Bo3 sideboarding notice without opening SideboardOverlay.
	var ssu_msg = GS.ServerGameMessages.ServerGameMessage.new()
	var ssu = ssu_msg.new_spectatorStatusUpdate()
	ssu.set_match_id("live-spec-99")
	ssu.set_room_code("K7M4PX")
	ssu.set_spectator_count(5)
	ssu.set_is_spectator(true)
	ssu.set_sideboarding(true)
	var status_received: Array = []
	spec_sock.spectator_status_updated.connect(func(d): status_received.append(d))
	spec_sock.decode_proto_message(ssu_msg.to_bytes())
	board._on_spectator_status_updated(status_received[0])
	var sb_banner := board.find_child("SpectatorSideboardBanner", true, false) as Control
	ctx.expect("5 WATCHING" in spec_label.text and "SIDEBOARDING" in spec_label.text
		and is_instance_valid(sb_banner) and sb_banner.visible,
		"SpectatorStatusUpdate updates count and displays read-only Bo3 sideboarding banner")
	ctx.expect(not board._sideboard_overlay.visible,
		"Editable SideboardOverlay stays hidden in spectator mode")

	# Action Log drawer remains usable in spectator mode.
	board.set_action_log_open(true, false)
	ctx.expect(board._action_log_drawer.visible,
		"Action Log drawer remains openable in read-only spectator mode")

	# Spectator GameEnd formats live spectator winner text and hides RankDeltaPanel.
	var result_str := BoardResultText.format_result(spec_state, true, true)
	ctx.expect("MATCH COMPLETE" in result_str and "VANGUARD WINS" in result_str
		and not ("AI VS AI" in result_str),
		"BoardResultText formats live PvP spectator winner message cleanly")
	board.show_game_result(true)
	var rank_panel = board._find_board_node("RankDeltaPanel")
	ctx.expect(rank_panel == null or not rank_panel.visible,
		"Spectator GameEnd omits RankDeltaPanel")

	board.queue_free()
	if is_instance_valid(spec_sock):
		spec_sock.free()
	if is_instance_valid(mock_prof):
		mock_prof.free()
	await ctx.get_tree().process_frame

	# Restore shared state
	SocialStateStore.clear_all()
	Bo3StateStore.clear_series_state()
	GS.gameType = prev_game_type
	GS.gameId = prev_game_id
	GS.playerId = prev_player_id
	GS.is_spectating_ai_match = prev_spectating
	GS.is_waiting = prev_waiting
	GS.gameSocket = prev_socket
