extends "res://src/ServerSocket.gd"

const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")

signal active_runs_received(active_runs, recent_completed)
signal run_state_updated(run_dict, rejected, error_message)

func joinQueue(type):
	var pending_run_id := RunStateStore.consume_pending_run_match_id()
	if not pending_run_id.is_empty():
		GS.gameType = type
		return queue_run_match(pending_run_id)
	return super.joinQueue(type)

func get_active_runs():
	var cm = GS.ClientMessages.ClientMessage.new()
	cm.new_getActiveRuns()
	return send_message(cm)

func start_constructed_run(decklist: Array):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_startRun()
	req.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_CONSTRUCTED)
	for entry in decklist:
		req.add_decklist(str(entry))
	return send_message(cm)

func start_draft_run(draft_id: String, decklist: Array):
	var cm = GS.ClientMessages.ClientMessage.new()
	var req = cm.new_startRun()
	req.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_DRAFT)
	req.set_draftId(draft_id)
	for entry in decklist:
		req.add_decklist(str(entry))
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
	return super.decode_proto_message(data)
