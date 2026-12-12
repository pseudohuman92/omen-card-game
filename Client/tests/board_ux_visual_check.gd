extends Node
## Graphical visual evidence capture for OMEN-BOARD-UX-001.
## Captures desktop (1920x1080) and mobile (960x540) screenshots verifying:
## 1. Play-area `x 3` identical card stacking + Deck/Void badges + Auto-Pass toggle
## 2. Clickable Void/Purged zone viewer with sort controls & count badge
## 3. Interactive Post-Game Summary modal (stats, rank delta, Rematch/Play Next/Menu)
## 4. Larger Player Hand on compact mobile viewport (960x540)
## 5. MainMenu with `COMPLETE ✓` Tutorial completion badge

const VisualEvidence = preload("res://tests/VisualEvidence.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TutorialProgress = preload("res://src/Tutorial/TutorialProgress.gd")
const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")

const OUT_DIR := "/tmp/omen-board-ux-001-shots"

class VisualBoard extends "res://src/GameBoard/GameBoard.gd":
	func _ready():
		_apply_reference_board_composition()
		_apply_deck_card_backs()
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()
		if is_instance_valid(_board_hud_root):
			_board_hud_root.visible = true

class DummySocket extends Node:
	func _process(_delta): pass
	func pass_(): pass
	func select_attackers(): pass
	func select_blockers(): pass
	func close(): pass

func _make_card(id: String, cname: String, cost: String, atk: int, hp: int,
		depleted: bool = false, is_unit: bool = true) -> Variant:
	var c = GS.Types.CardP.new()
	c.set_id(id)
	c.set_name(cname)
	c.set_set("base")
	c.new_playable().set_cost(cost)
	c.add_types("Unit" if is_unit else "Asset")
	c.set_controller("player")
	c.set_depleted(depleted)
	if is_unit:
		var dmg = c.new_damagable()
		dmg.set_canAttack(not depleted)
		var combat = dmg.new_combat()
		combat.set_attack(atk)
		combat.set_health(hp)
	return c

func _make_state():
	var s = GS.Types.GameStateP.new()
	s.set_id("visual-board-ux")
	s.set_activePlayer("player")
	s.set_turnPlayer("player")
	s.set_phase(GS.Types.Phase.MAIN_BEFORE)
	var p = s.new_player()
	p.set_id("player")
	p.set_username("Warden")
	p.set_health(18)
	p.set_energy(5)
	p.set_maxEnergy(5)
	p.set_deckSize(32)
	var o = s.new_opponent()
	o.set_id("opponent")
	o.set_username("AegisBot")
	o.set_health(12)
	o.set_energy(4)
	o.set_maxEnergy(4)
	o.set_deckSize(29)
	return s

func _wait_frames(n: int) -> void:
	for _i in range(n):
		await get_tree().process_frame

func _save_png(path: String) -> void:
	await get_tree().process_frame
	await RenderingServer.frame_post_draw
	var image := get_tree().root.get_texture().get_image()
	image.save_png(path)

func _ready():
	DirAccess.make_dir_recursive_absolute(OUT_DIR)
	O.smart_pass = true
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	GS.playerId = "player"
	GS.is_waiting = false
	GS.is_spectating_ai_match = false
	GS.gameType = GS.Types.GameType.BO1_CONSTRUCTED
	GS.gameSocket = DummySocket.new()
	add_child(GS.gameSocket)

	var board = preload("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(VisualBoard)
	board.card_move_duration = 0.0
	add_child(board)
	await _wait_frames(4)

	# 1. Desktop 1920x1080: x 3 stacked units + 1 depleted split unit + Deck/Void badges + Auto-Pass toggle.
	var s = _make_state()
	var p = s.get_player()
	for i in range(3):
		p.add_play().from_bytes(_make_card("sr_%d" % i, "Shock Raiders", "2", 2, 2, false).to_bytes())
	p.add_play().from_bytes(_make_card("sr_dep", "Shock Raiders", "2", 2, 2, true).to_bytes())
	for j in range(2):
		p.add_play().from_bytes(_make_card("as_%d" % j, "Strike Cell Safehouse", "3", 0, 0, false, false).to_bytes())
	p.add_hand().from_bytes(_make_card("h1", "Cinder Militant", "1", 2, 1).to_bytes())
	p.add_hand().from_bytes(_make_card("h2", "Field Tactician", "3", 3, 3).to_bytes())
	p.add_hand().from_bytes(_make_card("h3", "Explosive Shot", "2", 0, 0, false, false).to_bytes())
	p.add_hand().from_bytes(_make_card("h4", "Breach Cell", "3", 3, 2).to_bytes())
	p.add_discardPile().from_bytes(_make_card("v1", "Tactical Briefing", "2", 0, 0, false, false).to_bytes())
	p.add_discardPile().from_bytes(_make_card("v2", "Cinder Militant", "1", 2, 1).to_bytes())
	p.add_discardPile().from_bytes(_make_card("v3", "Scorched Earth", "4", 0, 0, false, false).to_bytes())
	var o = s.get_opponent()
	for k in range(2):
		var ou = _make_card("opp_%d" % k, "Reckless Mercenary", "2", 3, 1, false)
		ou.set_controller("opponent")
		o.add_play().from_bytes(ou.to_bytes())
	o.set_handSize(4)

	board.update_game_state(s)
	await _wait_frames(3)
	await _save_png(OUT_DIR + "/01_desktop_stacking_and_hud.png")

	# 2. Desktop Void/Purged Zone Viewer Popup.
	board._find_board_node("PlayerDiscardClick")._open_discard_pile("void")
	await _wait_frames(3)
	await _save_png(OUT_DIR + "/02_void_zone_viewer.png")
	GS.clear_popup()
	board._find_board_node("Popup")._zone_viewer_forced_open = false
	await _wait_frames(2)

	# 3. Desktop Interactive Post-Game Summary Modal.
	var ge = GS.ServerGameMessages.GameEnd.new()
	ge.set_win(true)
	var ru = ge.new_rankUpdate()
	ru.set_ladder(GS.Types.RankLadder.RANK_LADDER_CONSTRUCTED)
	ru.set_oldRating(1240)
	ru.set_newRating(1268)
	ru.set_delta(28)
	ru.set_oldTier("Initiate")
	ru.set_oldDivision("II")
	ru.set_newTier("Initiate")
	ru.set_newDivision("I")
	ru.set_promoted(true)
	RankBadgePanel.store_from_game_end(ge)
	GS.set_meta(RunStateStore.META_LAST_RUN_UPDATE, {"wins": 5, "losses": 1, "status": "ACTIVE"})
	board.show_game_result(true)
	await _wait_frames(3)
	await _save_png(OUT_DIR + "/03_post_game_summary.png")
	board._find_board_node("AiVsAiResult").hide()
	await _wait_frames(2)

	# 4. Mobile Viewport (960x540): Larger Player Hand + Stacking + Auto-Pass toggle.
	get_window().size = Vector2i(960, 540)
	board._layout_board_hud()
	var ph = board._find_board_node("PlayerHand")
	if is_instance_valid(ph):
		ph.queue_sort()
	await _wait_frames(4)
	await _save_png(OUT_DIR + "/04_mobile_larger_hand.png")

	board.queue_free()
	await _wait_frames(2)

	# 5. Desktop MainMenu with COMPLETE ✓ Tutorial badge.
	ArtDownload.has_started = true
	var tmp_cfg := "user://visual_board_ux_tutorial.cfg"
	var prog := TutorialProgress.new(tmp_cfg)
	prog.mark_tutorial_completed()
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	add_child(menu)
	await _wait_frames(2)
	menu.refresh_tutorial_badge(tmp_cfg)
	await _wait_frames(3)
	await _save_png(OUT_DIR + "/05_main_menu_tutorial_badge.png")
	menu.queue_free()
	if FileAccess.file_exists(tmp_cfg):
		DirAccess.remove_absolute(ProjectSettings.globalize_path(tmp_cfg))

	RankBadgePanel.clear_last_rank_update()
	GS.set_meta(RunStateStore.META_LAST_RUN_UPDATE, {})
	print("OMEN_BOARD_UX_VISUAL_OK")
	get_tree().quit(0)
