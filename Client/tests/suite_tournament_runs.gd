extends RefCounted
## Consolidated headless regressions for OMEN-RUNS-001 (RUN-1B):
## RunStateStore, RankedProfileSocket protobuf encode/decode, MainMenu active-run badge,
## TournamentRuns screen (7W/3L pips, Constructed lock vs Draft RUN-1B edit, Trophy/Elimination
## modals), and DeckBuilder post-draft & between-match Draft Run edit flows.

const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")

static func _sample_constructed_deck() -> Array[String]:
	return [
		"3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
		"3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
		"3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
		"3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
		"3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine",
	]

static func _sample_draft_pool_40() -> Array[String]:
	var pool: Array[String] = []
	for i in range(20):
		pool.append("2;base.Card%d" % i)
	return pool

static func _sample_draft_active_34() -> Array[String]:
	var active: Array[String] = []
	for i in range(17):
		active.append("2;base.Card%d" % i)
	return active

static func run(ctx) -> void:
	RunStateStore.clear_all()

	# 1. LoginResponse with activeRuns decodes via RankedProfileSocket into RunStateStore
	var login_msg = GS.ServerMessages.ServerMessage.new()
	var lr = login_msg.new_loginResponse()
	lr.set_sessionId("runs-test-session")
	lr.set_displayName("Kestrel")
	var ar = lr.add_activeRuns()
	ar.set_runId("run-constructed-01")
	ar.set_playerId("runs-test-session")
	ar.set_format(GS.ServerMessages.RunFormat.RUN_FORMAT_CONSTRUCTED)
	ar.set_status(GS.ServerMessages.RunStatus.RUN_STATUS_ACTIVE)
	ar.set_wins(5)
	ar.set_losses(1)
	ar.set_deckLocked(true)
	ar.add_matchIds("m1")
	ar.add_matchIds("m2")
	for line in _sample_constructed_deck():
		ar.add_activeDeck(line)

	var psock = RankedProfileSocket.new()
	psock.decode_proto_message(login_msg.to_bytes())
	var active_runs := RunStateStore.get_active_runs()
	ctx.expect(active_runs.size() == 1 and str(active_runs[0]["run_id"]) == "run-constructed-01",
		"RankedProfileSocket decodes LoginResponse.activeRuns into RunStateStore")
	ctx.expect(int(active_runs[0]["wins"]) == 5 and int(active_runs[0]["losses"]) == 1 and bool(active_runs[0]["deck_locked"]),
		"Decoded Constructed run retains exact 5W-1L record and deckLocked=true")

	# 2. MainMenu mounts TournamentRuns button and reflects active run record
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(menu.tournament_runs_button),
		"MainMenu mounts TOURNAMENT RUNS navigation button")
	ctx.expect("5W–1L" in menu.tournament_runs_button.text,
		"MainMenu TournamentRuns button displays active run record indicator")
	menu.queue_free()
	await ctx.get_tree().process_frame

	# 3. ActiveRunsResponse & RunStateUpdate decoding + GameEnd.runUpdate round-trip
	var upd_msg = GS.ServerMessages.ServerMessage.new()
	var upd = upd_msg.new_runStateUpdate()
	upd.set_rejected(false)
	var dr = upd.new_run()
	dr.set_runId("run-draft-01")
	dr.set_playerId("runs-test-session")
	dr.set_format(GS.ServerMessages.RunFormat.RUN_FORMAT_DRAFT)
	dr.set_status(GS.ServerMessages.RunStatus.RUN_STATUS_ACTIVE)
	dr.set_wins(3)
	dr.set_losses(2)
	dr.set_deckLocked(false)
	dr.set_sourceDraftId("draft-origin-42")
	for line in _sample_draft_pool_40():
		dr.add_draftPool(line)
	for line in _sample_draft_active_34():
		dr.add_activeDeck(line)

	var got_signal := {"called": false, "run_id": "", "rejected": true}
	psock.run_state_updated.connect(func(rd, rej, _err):
		got_signal["called"] = true
		got_signal["run_id"] = str(rd.get("run_id", ""))
		got_signal["rejected"] = rej
	)
	psock.decode_proto_message(upd_msg.to_bytes())
	ctx.expect(got_signal["called"] and got_signal["run_id"] == "run-draft-01" and not got_signal["rejected"],
		"RankedProfileSocket decodes RunStateUpdate and emits run_state_updated signal")
	ctx.expect(RunStateStore.get_active_runs().size() == 2,
		"RunStateStore tracks simultaneous active Constructed and Draft runs")

	# Verify unused draft pool calculation (40 pool - 34 active = 6 sideboard)
	var draft_dict := RunStateStore.get_active_run_for_format("draft")
	var unused := RunStateStore.unused_pool_lines(draft_dict["draft_pool"], draft_dict["active_deck"])
	ctx.expect(RunStateStore.count_deck_cards(unused) == 6,
		"RunStateStore computes exact 6-card unused sideboard pool from 40-card drafted pool")

	# Verify ClientMessage Run request serialization round-trips cleanly
	var cm_start = GS.ClientMessages.ClientMessage.new()
	var sr = cm_start.new_startRun()
	sr.set_format(GS.ClientMessages.RunFormat.RUN_FORMAT_CONSTRUCTED)
	sr.add_decklist("3;base.CinderMilitant")
	var cm_decoded = GS.ClientMessages.ClientMessage.new()
	ctx.expect(cm_decoded.from_bytes(cm_start.to_bytes()) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and cm_decoded.has_startRun()
		and cm_decoded.get_startRun().get_decklist() == ["3;base.CinderMilitant"],
		"StartRun protobuf request round-trips cleanly in GDScript")

	var cm_edit = GS.ClientMessages.ClientMessage.new()
	var er = cm_edit.new_updateDraftRunDeck()
	er.set_runId("run-draft-01")
	er.add_decklist("2;base.Card0")
	var cm_edit_dec = GS.ClientMessages.ClientMessage.new()
	ctx.expect(cm_edit_dec.from_bytes(cm_edit.to_bytes()) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and cm_edit_dec.has_updateDraftRunDeck()
		and cm_edit_dec.get_updateDraftRunDeck().get_runId() == "run-draft-01",
		"UpdateDraftRunDeck protobuf request round-trips cleanly in GDScript")

	# Verify GameEnd.runUpdate decodes cleanly
	var ge_msg = GS.ServerGameMessages.ServerGameMessage.new()
	var ge = ge_msg.new_gameEnd()
	ge.set_win(true)
	var ge_run = ge.new_runUpdate()
	ge_run.set_runId("run-constructed-01")
	ge_run.set_format(GS.ServerGameMessages.RunFormat.RUN_FORMAT_CONSTRUCTED)
	ge_run.set_status(GS.ServerGameMessages.RunStatus.RUN_STATUS_ACTIVE)
	ge_run.set_wins(6)
	ge_run.set_losses(1)
	ge_run.set_deckLocked(true)
	var ge_dec = GS.ServerGameMessages.ServerGameMessage.new()
	ctx.expect(ge_dec.from_bytes(ge_msg.to_bytes()) == GS.ServerGameMessages.PB_ERR.NO_ERRORS
		and ge_dec.get_gameEnd().get_runUpdate().get_wins() == 6,
		"GameEnd.runUpdate additive protobuf field survives wire round-trip")
	psock.free()

	# 4. TournamentRuns UI screen: Constructed locked view vs Draft RUN-1B view + modals
	var runs_screen = load("res://src/Runs/TournamentRuns.tscn").instantiate()
	runs_screen.auto_connect = false
	ctx.root.add_child(runs_screen)
	await ctx.get_tree().process_frame

	runs_screen.select_format("constructed")
	ctx.expect(runs_screen.win_pip_panels.size() == 7 and runs_screen.loss_pip_panels.size() == 3,
		"TournamentRuns mounts 7-win and 3-loss pip indicators")
	ctx.expect(runs_screen.win_counter_label.text == "5 / 7 WINS" and runs_screen.loss_counter_label.text == "1 / 3 LOSSES",
		"Constructed Run view renders exact 5W-1L pip counters")
	ctx.expect("LOCKED" in runs_screen.lock_badge_label.text and not runs_screen.edit_deck_button.visible,
		"Constructed Run displays DECK LOCKED badge and hides Edit Deck button")
	ctx.expect(runs_screen.play_match_button.visible and not runs_screen.play_match_button.disabled
		and runs_screen.resign_button.visible and not runs_screen.resign_button.disabled,
		"Constructed Run enables Play Next Match and Resign Run actions")

	# Switch to Draft Run tab (RUN-1B)
	runs_screen.select_format("draft")
	ctx.expect(runs_screen.win_counter_label.text == "3 / 7 WINS" and runs_screen.loss_counter_label.text == "2 / 3 LOSSES",
		"Draft Run view renders exact 3W-2L pip counters")
	ctx.expect(runs_screen.edit_deck_button.visible and not runs_screen.edit_deck_button.disabled,
		"Active idle Draft Run shows enabled RUN-1B Edit Deck button")
	ctx.expect("34 ACTIVE  /  40 POOL" in runs_screen.deck_meta_label.text,
		"Draft Run deck header shows active deck and 40-card pool counts")

	# Queued Draft Run disables Edit Deck button
	var queued_draft := draft_dict.duplicate(true)
	queued_draft["in_queue"] = true
	runs_screen.apply_run_state(queued_draft)
	ctx.expect(runs_screen.edit_deck_button.disabled and "CANCEL QUEUE" in runs_screen.play_match_button.text,
		"Queued Draft Run disables Edit Deck button and toggles Play button to Cancel Queue")

	# Trophy Completion Modal (7W)
	var trophy_run: Dictionary = active_runs[0].duplicate(true)
	trophy_run["wins"] = 7
	trophy_run["losses"] = 1
	trophy_run["status"] = "COMPLETED_TROPHY"
	runs_screen.show_completion_modal(trophy_run)
	ctx.expect(runs_screen.completion_overlay.visible
		and runs_screen.completion_title_label.text == "TROPHY CLAIMED"
		and "7 WINS" in runs_screen.completion_record_label.text,
		"7-Win completion modal renders TROPHY CLAIMED summary")

	# Elimination Completion Modal (3L)
	var elim_run := draft_dict.duplicate(true)
	elim_run["wins"] = 3
	elim_run["losses"] = 3
	elim_run["status"] = "ELIMINATED"
	runs_screen.show_completion_modal(elim_run)
	ctx.expect(runs_screen.completion_overlay.visible
		and runs_screen.completion_title_label.text == "RUN ELIMINATED"
		and "3 LOSSES" in runs_screen.completion_record_label.text,
		"3-Loss completion modal renders RUN ELIMINATED summary")

	runs_screen.queue_free()
	await ctx.get_tree().process_frame

	# 5. DeckBuilder RUN-1B between-match Draft Run Edit mode
	RunStateStore.begin_draft_run_edit(draft_dict)
	var builder = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	builder.set_script(ctx.TestDraft)
	ctx.root.add_child(builder)
	await ctx.get_tree().process_frame
	ctx.expect(builder.is_draft_mode() and builder.is_run_edit_mode(),
		"DeckBuilder activates RUN-1B Draft Run Edit mode when editing_run_id is set")
	ctx.expect(builder._deck_size() == 34 and builder.submit_button.text == "SAVE RUN DECK",
		"DeckBuilder RUN-1B edit mode pre-selects the run's current 34-card active deck")
	ctx.expect(is_instance_valid(builder.start_draft_run_button) and not builder.start_draft_run_button.visible,
		"DeckBuilder hides StartDraftRun button while editing an existing Draft Run")
	# Attempt to exceed pool copy limit (2) on Card0 -> clamped cleanly
	builder._change_quantity("base.Card0", 5)
	ctx.expect(builder._selected["base.Card0"] == 2 and builder._deck_size() == 34,
		"DeckBuilder RUN-1B edit mode enforces 40-card drafted pool copy ceiling")
	# Add 2 copies of sideboard Card17 (from pool) -> 36 cards legal
	builder._change_quantity("base.Card17", 2)
	ctx.expect(builder._deck_size() == 36 and not builder.submit_button.disabled,
		"DeckBuilder RUN-1B edit mode allows swapping in cards from the 40-card drafted pool")

	builder.queue_free()
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	RunStateStore.clear_all()
	await ctx.get_tree().process_frame
