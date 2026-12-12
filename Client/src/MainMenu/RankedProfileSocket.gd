extends "res://src/ServerSocket.gd"

const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const StoreState = preload("res://src/Store/StoreState.gd")
const SocialStateStore = preload("res://src/MainMenu/SocialStateStore.gd")
const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")
const FormatModeStore = preload("res://src/MainMenu/FormatModeStore.gd")
const CloudDeckStore = preload("res://src/DeckSelect/CloudDeckStore.gd")
const ProfileStateStore = preload("res://src/Profile/ProfileStateStore.gd")

signal active_runs_received(active_runs, recent_completed)
signal run_state_updated(run_dict, rejected, error_message)
signal store_catalog_received(catalog_dict)
signal purchase_result_received(result_dict)
signal equip_cosmetic_received(equip_dict)
signal private_lobby_updated(lobby_dict)
signal join_spectate_received(spectate_dict)
signal private_game_started(new_game_proto)
signal private_draft_started(new_draft_proto)
signal reconnect_available(reconnect_info)
signal account_response_received(account_dict)
signal logout_received(logout_dict)
signal queue_cancelled(cancelled, game_type, status_message)
signal sealed_pool_opened(pool_dict, rejected, error_message)
signal socket_opened()
signal auth_providers_received(providers_list, guest_enabled, email_enabled)
signal cloud_decks_received(decks_list, error_message)
signal deck_saved(success, deck_dict, error_message)
signal deck_deleted(success, deck_id, error_message)
signal player_profile_received(profile_dict)
signal match_history_received(matches_list, error_message)
signal match_replay_received(replay_dict)

var auto_authenticate: bool = true

func _send_authenticate() -> void:
	if not auto_authenticate:
		socket_opened.emit()
		return
	super._send_authenticate()

func joinQueue(type):
	var pending_run_id: String = RunStateStore.consume_pending_run_match_id()
	if not pending_run_id.is_empty():
		GS.gameType = type
		return queue_run_match(pending_run_id)
	var cm = GS.ClientMessages.ClientMessage.new()
	var jq = cm.new_joinQueue()
	GS.gameType = type
	FormatModeStore.set_active_queue_type(int(type))
	jq.set_gameType(type)
	jq.set_cardFormat(FormatModeStore.get_card_format_enum())
	jq.set_aiDifficulty(FormatModeStore.get_ai_difficulty_enum())
	if type == GS.Types.GameType.P2_DRAFT_GAME or type == GS.Types.GameType.AI_DRAFT_GAME \
			or type == GS.Types.GameType.P2_BO3_DRAFT_GAME or type == GS.Types.GameType.AI_BO3_DRAFT_GAME:
		jq.set_draftId(GS.draft_id)
	if type == GS.Types.GameType.SEALED_BO1 or type == GS.Types.GameType.SEALED_BO3 \
			or type == GS.Types.GameType.AI_SEALED_BO1 or type == GS.Types.GameType.AI_SEALED_BO3:
		jq.set_sealedPoolId(FormatModeStore.get_sealed_pool_id())
	if type == GS.Types.GameType.TUTORIAL:
		jq.set_tutorialScenarioId(str(GS.get_meta("tutorial_scenario_id", "")))
	for c in GS.game_decklist:
		jq.add_decklist(str(c))
	if Bo3StateStore.is_bo3_game_type(type) or type == GS.Types.GameType.SEALED_BO3 or type == GS.Types.GameType.AI_SEALED_BO3:
		var sb: Array = Bo3StateStore.get_game_sideboard()
		for c in sb:
			jq.add_sideboard(str(c))
		Bo3StateStore.set_registered_decks(GS.game_decklist, sb)
	if type == GS.Types.GameType.AI_BO1_CONSTRUCTED or type == GS.Types.GameType.AI_BO3_CONSTRUCTED \
			or type == GS.Types.GameType.AI_VS_AI:
		for c in GS.ai_decklist:
			jq.add_aiDecklist(str(c))
		if type == GS.Types.GameType.AI_BO3_CONSTRUCTED:
			for c in Bo3StateStore.get_ai_sideboard():
				jq.add_aiSideboard(str(c))
	return send_message(cm)

func cancel_queue(game_type: int = 0):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_cancelQueue()
	req.set_gameType(game_type)
	return send_message(cm)

func open_sealed_pool(card_format_enum: int = -1):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_openSealedPool()
	var fmt: int = FormatModeStore.get_card_format_enum() if card_format_enum < 0 else card_format_enum
	req.set_cardFormat(fmt)
	return send_message(cm)

func create_private_lobby(format_enum: int, best_of_three: bool, allow_spectators: bool,
		decklist: Array = [], sideboard: Array = []):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_createPrivateLobby()
	req.set_format(format_enum)
	req.set_best_of_three(best_of_three)
	req.set_allow_spectators(allow_spectators)
	for entry in decklist:
		req.add_decklist(str(entry))
	for entry in sideboard:
		req.add_sideboard(str(entry))
	return send_message(cm)

func join_private_lobby(room_code: String, decklist: Array = [], sideboard: Array = []):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_joinPrivateLobby()
	req.set_room_code(room_code.strip_edges())
	for entry in decklist:
		req.add_decklist(str(entry))
	for entry in sideboard:
		req.add_sideboard(str(entry))
	return send_message(cm)

func cancel_private_lobby(room_code: String = ""):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_cancelPrivateLobby()
	req.set_room_code(room_code.strip_edges())
	return send_message(cm)

func join_spectate(match_or_room_code: String):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_joinSpectate()
	req.set_match_or_room_code(match_or_room_code.strip_edges())
	return send_message(cm)

func get_active_runs():
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_getActiveRuns()
	return send_message(cm)

func get_store_catalog():
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_getStoreCatalog()
	return send_message(cm)

func purchase_cosmetic(item_id: String, idempotency_key: String, provider_id: String = "omen_shards", external_receipt: String = ""):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_purchaseCosmetic()
	req.set_itemId(item_id)
	req.set_idempotencyKey(idempotency_key)
	req.set_providerId(provider_id)
	if not external_receipt.is_empty():
		req.set_externalReceipt(external_receipt)
	return send_message(cm)

func equip_cosmetic(item_id: String, target_card_id: String = ""):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_equipCosmetic()
	req.set_itemId(item_id)
	if not target_card_id.is_empty():
		req.set_targetCardId(target_card_id)
	return send_message(cm)

func start_constructed_run(decklist: Array, sideboard: Array = [], best_of_three: bool = false, vs_ai: bool = false):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_startRun()
	req.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_AI_GAUNTLET if vs_ai else GS.ClientMessages.RunFormat.RUN_FORMAT_CONSTRUCTED)
	for entry in decklist:
		req.add_decklist(str(entry))
	for entry in sideboard:
		req.add_sideboard(str(entry))
	req.set_bestOfThree(best_of_three)
	req.set_cardFormat(FormatModeStore.get_card_format_enum())
	req.set_aiDifficulty(FormatModeStore.get_ai_difficulty_enum())
	req.set_vsAi(vs_ai)
	return send_message(cm)

func start_draft_run(draft_id: String, decklist: Array, best_of_three: bool = false, vs_ai: bool = false):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_startRun()
	req.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_DRAFT)
	req.set_draftId(draft_id)
	for entry in decklist:
		req.add_decklist(str(entry))
	req.set_bestOfThree(best_of_three)
	req.set_cardFormat(FormatModeStore.get_card_format_enum())
	req.set_aiDifficulty(FormatModeStore.get_ai_difficulty_enum())
	req.set_vsAi(vs_ai)
	return send_message(cm)

func start_sealed_run(sealed_pool_id: String = "", decklist: Array = [], best_of_three: bool = false, vs_ai: bool = false):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_startRun()
	req.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_SEALED)
	if not sealed_pool_id.is_empty():
		req.set_sealedPoolId(sealed_pool_id)
	for entry in decklist:
		req.add_decklist(str(entry))
	req.set_bestOfThree(best_of_three)
	req.set_cardFormat(FormatModeStore.get_card_format_enum())
	req.set_aiDifficulty(FormatModeStore.get_ai_difficulty_enum())
	req.set_vsAi(vs_ai)
	return send_message(cm)

func start_ai_gauntlet_run(decklist: Array, sideboard: Array = [], best_of_three: bool = false):
	return start_constructed_run(decklist, sideboard, best_of_three, true)

func queue_run_match(run_id: String):
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_queueRunMatch().set_runId(run_id)
	return send_message(cm)

func cancel_run_queue(run_id: String):
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_cancelRunQueue().set_runId(run_id)
	return send_message(cm)

func resign_run(run_id: String):
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_resignRun().set_runId(run_id)
	return send_message(cm)

func update_draft_run_deck(run_id: String, decklist: Array):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_updateDraftRunDeck()
	req.set_runId(run_id)
	for entry in decklist:
		req.add_decklist(str(entry))
	return send_message(cm)

func logout(all_devices: bool = false):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_logout()
	req.set_all_devices(all_devices)
	return send_message(cm)

func upgrade_account(email: String, password: String, display_name: String = ""):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_upgradeAccount()
	req.set_email(email.strip_edges())
	req.set_password(password)
	if not display_name.is_empty():
		req.set_display_name(display_name.strip_edges())
	return send_message(cm)

func account_login(email: String, password: String):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_accountLogin()
	req.set_email(email.strip_edges())
	req.set_password(password)
	return send_message(cm)

func update_display_name(display_name: String):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_updateDisplayName()
	req.set_display_name(display_name.strip_edges())
	return send_message(cm)

func get_auth_providers():
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_getAuthProviders()
	return send_message(cm)

func authenticate_session(session_token: String = "", display_name: String = ""):
	var cm = GS.ClientMessages.ClientMessage.new()
	var auth = cm.new_authenticate()
	if not session_token.is_empty():
		auth.set_sessionToken(session_token)
	if not display_name.is_empty():
		auth.set_displayName(display_name.strip_edges())
	return send_message(cm)

func authenticate_oauth(provider_id: String, auth_code: String, state: String,
		redirect_uri: String = "", display_name: String = ""):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_authenticateOAuth()
	req.set_provider_id(provider_id.strip_edges().to_lower())
	req.set_authorization_code(auth_code.strip_edges())
	req.set_state(state.strip_edges())
	if not redirect_uri.is_empty():
		req.set_redirect_uri(redirect_uri.strip_edges())
	if not display_name.is_empty():
		req.set_display_name(display_name.strip_edges())
	return send_message(cm)

func decode_proto_message(data):
	var probe = GS.ServerMessages.ServerMessage.new()
	if probe.from_bytes(data) == GS.ServerMessages.PB_ERR.NO_ERRORS:
		if probe.has_loginResponse():
			var lr = probe.get_loginResponse()
			RankBadgePanel.store_from_login_response(lr)
			RunStateStore.store_from_login_response(lr)
			StoreState.store_from_login_response(lr)
			var reconnect_info: Dictionary = AccountStateStore.store_from_login_response(lr)
			if not reconnect_info.is_empty():
				reconnect_available.emit(reconnect_info)
		elif probe.has_logoutResponse():
			GS.is_waiting = false
			var lo = probe.get_logoutResponse()
			AccountStateStore.clear_on_logout()
			logout_received.emit({
				"success": bool(lo.get_success()),
				"message": str(lo.get_status_message()),
			})
			return
		elif probe.has_accountResponse():
			GS.is_waiting = false
			var parsed_acct: Dictionary = AccountStateStore.apply_account_response(probe.get_accountResponse())
			account_response_received.emit(parsed_acct)
			return
		elif probe.has_newGame():
			var ng = probe.get_newGame()
			if ng.get_series() != null:
				Bo3StateStore.store_series_from_proto(ng.get_series())
			else:
				Bo3StateStore.clear_series_state()
			SocialStateStore.set_match_social_meta(
				str(ng.get_room_code()),
				bool(ng.get_is_private()),
				bool(ng.get_allow_spectators()),
				int(ng.get_spectator_count()))
			if bool(ng.get_is_spectator()):
				SocialStateStore.set_spectator_session(
					true,
					ng.get_game().get_id() if ng.get_game() != null else "",
					str(ng.get_room_code()),
					int(ng.get_spectator_count()))
			else:
				SocialStateStore.clear_spectator_session()
			if bool(ng.get_is_private()):
				private_game_started.emit(ng)
		elif probe.has_newDraft():
			var nd = probe.get_newDraft()
			if bool(nd.get_is_private()):
				private_draft_started.emit(nd)
		elif probe.has_privateLobbyUpdate():
			GS.is_waiting = false
			var lobby_dict := SocialStateStore.store_lobby_from_proto(probe.get_privateLobbyUpdate().get_lobby())
			private_lobby_updated.emit(lobby_dict)
			return
		elif probe.has_joinSpectateResponse():
			GS.is_waiting = false
			var jsr = probe.get_joinSpectateResponse()
			var parsed := {
				"success": bool(jsr.get_success()),
				"error_message": str(jsr.get_error_message()),
				"match_id": str(jsr.get_match_id()),
				"room_code": str(jsr.get_room_code()),
				"game_type": int(jsr.get_game_type()),
				"game": jsr.get_game(),
				"series": jsr.get_series(),
				"spectator_count": int(jsr.get_spectator_count()),
				"is_spectator": bool(jsr.get_is_spectator()),
			}
			if parsed["success"]:
				SocialStateStore.set_spectator_session(
					true, parsed["match_id"], parsed["room_code"], parsed["spectator_count"])
				if jsr.get_series() != null:
					Bo3StateStore.store_series_from_proto(jsr.get_series())
				else:
					Bo3StateStore.clear_series_state()
			join_spectate_received.emit(parsed)
			return
		elif probe.has_activeRunsResponse():
			GS.is_waiting = false
			var parsed := RunStateStore.store_from_active_runs_response(probe.get_activeRunsResponse())
			active_runs_received.emit(parsed["active"], parsed["recent"])
			return
		elif probe.has_runStateUpdate():
			GS.is_waiting = false
			var parsed := RunStateStore.store_from_run_state_update(probe.get_runStateUpdate())
			run_state_updated.emit(parsed["run"], parsed["rejected"], parsed["error"])
			return
		elif probe.has_storeCatalogResponse():
			GS.is_waiting = false
			var catalog := StoreState.store_from_catalog_response(probe.get_storeCatalogResponse())
			store_catalog_received.emit(catalog)
			return
		elif probe.has_purchaseResult():
			GS.is_waiting = false
			var result := StoreState.apply_purchase_result(probe.get_purchaseResult())
			purchase_result_received.emit(result)
			return
		elif probe.has_equipCosmeticResponse():
			GS.is_waiting = false
			var equip := StoreState.apply_equip_response(probe.get_equipCosmeticResponse())
			equip_cosmetic_received.emit(equip)
			return
		elif probe.has_cancelQueueResponse():
			GS.is_waiting = false
			var cq = probe.get_cancelQueueResponse()
			var cancelled: bool = bool(cq.get_cancelled())
			var gtype: int = int(cq.get_gameType())
			var msg: String = str(cq.get_statusMessage())
			if cancelled:
				FormatModeStore.set_active_queue_type(0)
			queue_cancelled.emit(cancelled, gtype, msg)
			return
		elif probe.has_sealedPoolResponse():
			GS.is_waiting = false
			var sp = probe.get_sealedPoolResponse()
			var rejected: bool = bool(sp.get_rejected())
			var err_msg: String = str(sp.get_errorMessage())
			var pool_dict: Dictionary = {}
			if not rejected and sp.get_pool() != null:
				pool_dict = FormatModeStore.store_sealed_pool_from_proto(sp.get_pool())
			sealed_pool_opened.emit(pool_dict, rejected, err_msg)
			return
		elif probe.has_authProvidersResponse():
			GS.is_waiting = false
			var apr = probe.get_authProvidersResponse()
			var providers: Array = AccountStateStore.store_auth_providers(apr)
			auth_providers_received.emit(
				providers,
				bool(apr.get_guest_enabled()),
				bool(apr.get_email_password_enabled()))
			return
		elif probe.has_listDecksResponse():
			GS.is_waiting = false
			var ldr = probe.get_listDecksResponse()
			var decks: Array = CloudDeckStore.apply_list_response(ldr)
			cloud_decks_received.emit(decks, str(ldr.get_error_message()))
			return
		elif probe.has_saveDeckResponse():
			GS.is_waiting = false
			var sdr = probe.get_saveDeckResponse()
			var parsed_save: Dictionary = CloudDeckStore.apply_save_response(sdr)
			deck_saved.emit(
				bool(parsed_save.get("success", false)),
				parsed_save.get("deck", {}),
				str(parsed_save.get("error_message", "")))
			return
		elif probe.has_deleteDeckResponse():
			GS.is_waiting = false
			var ddr = probe.get_deleteDeckResponse()
			var parsed_del: Dictionary = CloudDeckStore.apply_delete_response(ddr)
			deck_deleted.emit(
				bool(parsed_del.get("success", false)),
				str(parsed_del.get("deck_id", "")),
				str(parsed_del.get("error_message", "")))
			return
		elif probe.has_playerProfileResponse():
			GS.is_waiting = false
			var prof: Dictionary = ProfileStateStore.parse_profile_response(probe.get_playerProfileResponse())
			player_profile_received.emit(prof)
			return
		elif probe.has_matchHistoryResponse():
			GS.is_waiting = false
			var mhr = probe.get_matchHistoryResponse()
			var matches: Array = ProfileStateStore.parse_match_history_response(mhr)
			match_history_received.emit(matches, str(mhr.get_error_message()))
			return
		elif probe.has_matchReplayResponse():
			GS.is_waiting = false
			var replay: Dictionary = ProfileStateStore.parse_replay_response(probe.get_matchReplayResponse())
			match_replay_received.emit(replay)
			return
	return super.decode_proto_message(data)

func list_decks():
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_listDecks()
	return send_message(cm)

func save_deck(deck_id: String, deck_name: String, main_deck_lines: Array, sideboard_lines: Array = [], variant_prefs: Array = []):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_saveDeck()
	if not deck_id.strip_edges().is_empty():
		req.set_deck_id(deck_id.strip_edges())
	req.set_name(deck_name.strip_edges())
	for line in main_deck_lines:
		req.add_main_deck(str(line))
	for line in sideboard_lines:
		req.add_sideboard(str(line))
	for vp in variant_prefs:
		if not (vp is Dictionary):
			continue
		var cid := str(vp.get("card_id", "")).strip_edges()
		if cid.is_empty():
			continue
		var p = req.add_variant_preferences()
		p.set_cardId(cid)
		p.set_art_variant_id(str(vp.get("art_variant_id", "")))
		p.set_foil_style(int(vp.get("foil_style", 0)))
		p.set_textless(bool(vp.get("textless", false)))
		p.set_parallax_enabled(bool(vp.get("parallax_enabled", false)))
	return send_message(cm)

func delete_deck(deck_id: String):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_deleteDeck()
	req.set_deck_id(deck_id.strip_edges())
	return send_message(cm)

func get_player_profile():
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_getPlayerProfile()
	return send_message(cm)

func get_match_history(limit: int = 20):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_getMatchHistory()
	req.set_limit(maxi(1, limit))
	return send_message(cm)

func get_match_replay(match_id: String, frame_offset: int = 0, frame_limit: int = 400):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_getMatchReplay()
	req.set_match_id(match_id.strip_edges())
	if frame_offset > 0:
		req.set_frame_offset(frame_offset)
	if frame_limit > 0:
		req.set_frame_limit(frame_limit)
	return send_message(cm)

