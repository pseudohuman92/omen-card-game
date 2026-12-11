extends "res://src/ServerSocket.gd"

const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const StoreState = preload("res://src/Store/StoreState.gd")

signal active_runs_received(active_runs, recent_completed)
signal run_state_updated(run_dict, rejected, error_message)
signal store_catalog_received(catalog_dict)
signal purchase_result_received(result_dict)
signal equip_cosmetic_received(equip_dict)

func joinQueue(type):
	var pending_run_id := RunStateStore.consume_pending_run_match_id()
	if not pending_run_id.is_empty():
		GS.gameType = type
		return queue_run_match(pending_run_id)
	if Bo3StateStore.is_bo3_game_type(type):
		var cm = GS.ClientMessages.ClientMessage.new()
		var jq = cm.new_joinQueue()
		GS.gameType = type
		jq.set_gameType(type)
		if type == GS.Types.GameType.P2_BO3_DRAFT_GAME or type == GS.Types.GameType.AI_BO3_DRAFT_GAME:
			jq.set_draftId(GS.draft_id)
		for c in GS.game_decklist:
			jq.add_decklist(str(c))
		var sb := Bo3StateStore.get_game_sideboard()
		for c in sb:
			jq.add_sideboard(str(c))
		Bo3StateStore.set_registered_decks(GS.game_decklist, sb)
		if type == GS.Types.GameType.AI_BO3_CONSTRUCTED:
			for c in GS.ai_decklist:
				jq.add_aiDecklist(str(c))
			for c in Bo3StateStore.get_ai_sideboard():
				jq.add_aiSideboard(str(c))
		return send_message(cm)
	return super.joinQueue(type)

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

func start_constructed_run(decklist: Array, sideboard: Array = [], best_of_three: bool = false):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_startRun()
	req.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_CONSTRUCTED)
	for entry in decklist:
		req.add_decklist(str(entry))
	for entry in sideboard:
		req.add_sideboard(str(entry))
	req.set_bestOfThree(best_of_three)
	return send_message(cm)

func start_draft_run(draft_id: String, decklist: Array, best_of_three: bool = false):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_startRun()
	req.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_DRAFT)
	req.set_draftId(draft_id)
	for entry in decklist:
		req.add_decklist(str(entry))
	req.set_bestOfThree(best_of_three)
	return send_message(cm)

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

func decode_proto_message(data):
	var probe = GS.ServerMessages.ServerMessage.new()
	if probe.from_bytes(data) == GS.ServerMessages.PB_ERR.NO_ERRORS:
		if probe.has_loginResponse():
			var lr = probe.get_loginResponse()
			RankBadgePanel.store_from_login_response(lr)
			RunStateStore.store_from_login_response(lr)
			StoreState.store_from_login_response(lr)
		elif probe.has_newGame():
			var ng = probe.get_newGame()
			if ng.get_series() != null:
				Bo3StateStore.store_series_from_proto(ng.get_series())
			else:
				Bo3StateStore.clear_series_state()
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
	return super.decode_proto_message(data)

