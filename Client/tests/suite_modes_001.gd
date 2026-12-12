extends RefCounted
## Consolidated headless regressions for OMEN-MODES-001:
## FormatModeStore (EXPANDED_ALL default vs SET1_STANDARD toggle, AI difficulty tiers,
## 6-Pack Sealed pool state), RankedProfileSocket CancelQueue & OpenSealedPool protobufs,
## MainMenu format/difficulty/Sealed/CancelQueue controls, DeckBuilder 60-card Sealed mode,
## and TournamentRuns 4-tab layout (Constructed, Draft, 6-Pack Sealed, AI Gauntlet).

const FormatModeStore = preload("res://src/MainMenu/FormatModeStore.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")

static func run(ctx) -> void:
	FormatModeStore.clear_all()
	RunStateStore.clear_all()

	# 1. FormatModeStore defaults & toggles
	ctx.expect(FormatModeStore.get_card_format() == FormatModeStore.FORMAT_EXPANDED,
			"modes001: default card format is EXPANDED")
	ctx.expect(FormatModeStore.get_card_format_enum() == GS.Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
			"modes001: default card format enum is CARD_FORMAT_EXPANDED_ALL")
	FormatModeStore.set_card_format(FormatModeStore.FORMAT_SET1_STANDARD)
	ctx.expect(FormatModeStore.get_card_format() == FormatModeStore.FORMAT_SET1_STANDARD,
			"modes001: card format toggles to SET1_STANDARD")
	ctx.expect(FormatModeStore.get_card_format_enum() == GS.Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
			"modes001: SET1_STANDARD enum matches")

	ctx.expect(FormatModeStore.get_ai_difficulty() == FormatModeStore.DIFF_STANDARD,
			"modes001: default AI difficulty is STANDARD")
	FormatModeStore.set_ai_difficulty(FormatModeStore.DIFF_TACTICAL)
	ctx.expect(FormatModeStore.get_ai_difficulty_enum() == GS.Types.AiDifficulty.AI_DIFFICULTY_TACTICAL,
			"modes001: AI difficulty toggles to TACTICAL")
	FormatModeStore.set_ai_difficulty(FormatModeStore.DIFF_NOVICE)
	ctx.expect(FormatModeStore.get_ai_difficulty_enum() == GS.Types.AiDifficulty.AI_DIFFICULTY_NOVICE,
			"modes001: AI difficulty toggles to NOVICE")

	# 2. RankedProfileSocket decodes CancelQueueResponse & SealedPoolResponse
	var sock = RankedProfileSocket.new()
	var cancel_hit: Array = [false]
	sock.queue_cancelled.connect(func(cancelled, _gtype, _msg): cancel_hit[0] = cancelled)
	var cq_msg = GS.ServerMessages.ServerMessage.new()
	var cq_resp = cq_msg.new_cancelQueueResponse()
	cq_resp.set_cancelled(true)
	cq_resp.set_gameType(GS.Types.GameType.BO1_CONSTRUCTED)
	cq_resp.set_statusMessage("Cancelled")
	sock.decode_proto_message(cq_msg.to_bytes())
	ctx.expect(bool(cancel_hit[0]), "modes001: RankedProfileSocket decodes CancelQueueResponse")

	var sealed_hit: Array = [{}]
	sock.sealed_pool_opened.connect(func(pool_dict, rejected, _err):
		if not rejected:
			sealed_hit[0] = pool_dict
	)
	var sp_msg = GS.ServerMessages.ServerMessage.new()
	var sp_resp = sp_msg.new_sealedPoolResponse()
	sp_resp.set_rejected(false)
	var pool_p = sp_resp.new_pool()
	pool_p.set_poolId("sealed-pool-001")
	pool_p.set_cardFormat(GS.Types.CardFormat.CARD_FORMAT_EXPANDED_ALL)
	pool_p.add_poolCards("60;base.Sentry")
	pool_p.set_seed(42)
	sock.decode_proto_message(sp_msg.to_bytes())
	ctx.expect(str(sealed_hit[0].get("pool_id", "")) == "sealed-pool-001",
			"modes001: RankedProfileSocket decodes SealedPoolResponse")
	ctx.expect(FormatModeStore.is_sealed_mode(), "modes001: FormatModeStore enters sealed mode from response")
	FormatModeStore.clear_all()

	# 3. MainMenu renders CardFormat toggle, AI difficulty selector, 6-Pack Sealed button, CancelQueue bar
	var menu_scene: PackedScene = load("res://src/MainMenu/MainMenu.tscn")
	var menu = menu_scene.instantiate()
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	ctx.expect(menu.find_child("CardFormatExpandedButton", true, false) != null,
			"modes001: MainMenu has Expanded format button")
	ctx.expect(menu.find_child("CardFormatStandardButton", true, false) != null,
			"modes001: MainMenu has Set 1 Standard format button")
	ctx.expect(menu.find_child("AiDiffNoviceButton", true, false) != null,
			"modes001: MainMenu has Novice AI button")
	ctx.expect(menu.find_child("AiDiffTacticalButton", true, false) != null,
			"modes001: MainMenu has Tactical AI button")
	ctx.expect(menu.find_child("PlaySealedButton", true, false) != null,
			"modes001: MainMenu has 6-Pack Sealed button")
	ctx.expect(menu.find_child("CancelQueueButton", true, false) != null,
			"modes001: MainMenu has CancelQueue button")
	menu.set_card_format("set1_standard")
	ctx.expect(FormatModeStore.get_card_format() == FormatModeStore.FORMAT_SET1_STANDARD,
			"modes001: MainMenu.set_card_format updates FormatModeStore")
	menu.set_ai_difficulty("tactical")
	ctx.expect(FormatModeStore.get_ai_difficulty() == FormatModeStore.DIFF_TACTICAL,
			"modes001: MainMenu.set_ai_difficulty updates FormatModeStore")
	menu.queue_free()
	await ctx.get_tree().process_frame
	FormatModeStore.clear_all()

	# 4. DeckBuilder 60-card Sealed pool mode
	var pool60: Array[String] = []
	for i in range(20):
		pool60.append("3;base.Sentry")
	FormatModeStore.set_sealed_pool("sealed-ui-test", pool60, FormatModeStore.FORMAT_EXPANDED, 7)
	GS.draft_pool_decklist = pool60.duplicate()
	var db_scene: PackedScene = load("res://src/DeckBuilder/DeckBuilder.tscn")
	var db = db_scene.instantiate()
	ctx.root.add_child(db)
	await ctx.get_tree().process_frame
	var header: Label = db.find_child("DraftHeader", true, false) as Label
	ctx.expect(header != null and "SEALED" in header.text.to_upper(),
			"modes001: DeckBuilder shows Sealed header for 60-card pool")
	db.queue_free()
	await ctx.get_tree().process_frame
	GS.draft_pool_decklist.clear()
	FormatModeStore.clear_all()

	# 5. TournamentRuns 4-tab layout (Constructed, Draft, 6-Pack Sealed, AI Gauntlet)
	var runs_scene: PackedScene = load("res://src/Runs/TournamentRuns.tscn")
	var runs = runs_scene.instantiate()
	runs.auto_connect = false
	ctx.root.add_child(runs)
	await ctx.get_tree().process_frame
	ctx.expect(runs.find_child("SealedTab", true, false) != null,
			"modes001: TournamentRuns has 6-Pack Sealed tab")
	ctx.expect(runs.find_child("GauntletTab", true, false) != null,
			"modes001: TournamentRuns has AI Gauntlet tab")
	runs.select_format("sealed")
	ctx.expect("SEALED" in runs.format_title_label.text.to_upper(),
			"modes001: Sealed tab renders Sealed Run title")
	runs.select_format("gauntlet")
	ctx.expect("GAUNTLET" in runs.format_title_label.text.to_upper(),
			"modes001: Gauntlet tab renders AI Practice Gauntlet title")
	runs.queue_free()
	await ctx.get_tree().process_frame
	FormatModeStore.clear_all()
	RunStateStore.clear_all()
