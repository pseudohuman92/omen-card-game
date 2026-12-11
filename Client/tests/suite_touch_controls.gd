extends RefCounted
## Consolidated touchscreen, gesture, deduplication, cancellation, safe-area,
## and desktop-preservation regressions across Cards, GameBoard, DeckBuilder,
## Draft, and MainMenu.

const TouchInput = preload("res://src/Cards/TouchInput.gd")

class MockDraftSocket:
	extends Node
	var picks: Array = []
	func _process(_delta: float) -> void:
		pass
	func pick_card(card_id: String) -> int:
		picks.append(card_id)
		return OK
	func close() -> void:
		pass

class TestDraftScreen:
	extends "res://src/Draft/Draft.gd"
	func _connect_profile() -> void:
		pass

class TestDeckBuilder:
	extends "res://src/DeckBuilder/DeckBuilder.gd"
	func _ready() -> void:
		_setup_mobile_layout()
		get_viewport().size_changed.connect(_apply_safe_area)

static func _make_touch(index: int, pos: Vector2, pressed: bool, canceled := false) -> InputEventScreenTouch:
	var ev := InputEventScreenTouch.new()
	ev.index = index
	ev.position = pos
	ev.pressed = pressed
	ev.canceled = canceled
	return ev

static func _make_drag(index: int, pos: Vector2, relative: Vector2 = Vector2.ZERO) -> InputEventScreenDrag:
	var ev := InputEventScreenDrag.new()
	ev.index = index
	ev.position = pos
	ev.relative = relative
	return ev

static func _make_mouse(button: int, pos: Vector2, pressed: bool, emulated := false) -> InputEventMouseButton:
	var ev := InputEventMouseButton.new()
	ev.button_index = button
	ev.position = pos
	ev.pressed = pressed
	ev.device = InputEvent.DEVICE_ID_EMULATION if emulated else 0
	return ev

static func _to_local(control: Control, canvas_pos: Vector2) -> Vector2:
	return control.get_global_transform_with_canvas().affine_inverse() * canvas_pos

static func run(ctx) -> void:
	TouchInput.reset_state()
	O.smart_pass = false
	GS.playerId = "player"
	GS.is_waiting = false
	SS.clear_selection_data()
	GS.clear_popup()
	GS.close_bigger_popup()

	# 1. Pointing configuration & deduplication primitives.
	ctx.expect(bool(ProjectSettings.get_setting("input_devices/pointing/emulate_mouse_from_touch")) == true,
		"Project enables emulate_mouse_from_touch for standard Godot controls")
	ctx.expect(bool(ProjectSettings.get_setting("input_devices/pointing/emulate_touch_from_mouse")) == false,
		"Project disables emulate_touch_from_mouse so desktop mouse never synthesizes touch")
	var emulated_click := _make_mouse(MOUSE_BUTTON_LEFT, Vector2(10, 10), true, true)
	var desktop_click := _make_mouse(MOUSE_BUTTON_LEFT, Vector2(10, 10), true, false)
	ctx.expect(TouchInput.is_emulated_mouse(emulated_click) and not TouchInput.is_desktop_left_press(emulated_click),
		"Emulated mouse events are identified and excluded from desktop press handlers")
	ctx.expect(not TouchInput.is_emulated_mouse(desktop_click) and TouchInput.is_desktop_left_press(desktop_click),
		"Physical desktop mouse events remain active")

	# 2. Pure safe-area inset calculation (desktop zero vs mobile notched cutout).
	var zero_insets := TouchInput.compute_safe_insets(Vector2(1920, 1080), Rect2i(0, 0, 1920, 1080), Rect2i(0, 0, 1920, 1080))
	ctx.expect(not TouchInput.has_safe_insets(zero_insets), "Full-screen desktop safe area produces zero insets")
	var headless_insets := TouchInput.compute_safe_insets(Vector2(1920, 1080), Rect2i(0, 0, 1920, 1080), Rect2i())
	ctx.expect(not TouchInput.has_safe_insets(headless_insets), "Empty headless safe area produces zero insets")
	var notched_insets := TouchInput.compute_safe_insets(Vector2(1920, 1080), Rect2i(0, 0, 1920, 1080), Rect2i(80, 40, 1760, 1000))
	ctx.expect(is_equal_approx(notched_insets["left"], 80.0)
		and is_equal_approx(notched_insets["top"], 40.0)
		and is_equal_approx(notched_insets["right"], 80.0)
		and is_equal_approx(notched_insets["bottom"], 40.0),
		"Notched landscape display safe area maps accurately into viewport insets")

	# 3. Real GameBoard fixture: touch drag-to-play, study, cancel, long-press, combat, deck peek, options, safe-area.
	print("OMEN_PHASE: touch_board")
	var socket = ctx.CaptureSocket.new()
	GS.gameSocket = socket
	var state = ctx.populate_state(GS.ServerMessages.GameStateP.new())
	var playable_card = ctx.sample_card(GS.ServerMessages)
	playable_card.set_id("touch-play")
	playable_card.set_name("Touch Vanguard")
	playable_card.get_playable().set_canPlay(true)
	playable_card.new_studiable().set_canStudy(true)
	var k_blue = playable_card.get_playable().add_knowledgeCost()
	k_blue.set_knowledge(GS.Types.Knowledge.BLUE)
	k_blue.set_count(1)
	var k_red = playable_card.get_playable().add_knowledgeCost()
	k_red.set_knowledge(GS.Types.Knowledge.RED)
	k_red.set_count(1)
	playable_card.add_abilityKeywords("FirstStrike")

	var study_only_card = ctx.sample_card(GS.ServerMessages)
	study_only_card.set_id("touch-study")
	study_only_card.set_name("Touch Scholar")
	study_only_card.get_playable().set_canPlay(false)
	study_only_card.new_studiable().set_canStudy(true)
	var s_blue = study_only_card.get_playable().add_knowledgeCost()
	s_blue.set_knowledge(GS.Types.Knowledge.BLUE)
	s_blue.set_count(1)
	var s_green = study_only_card.get_playable().add_knowledgeCost()
	s_green.set_knowledge(GS.Types.Knowledge.GREEN)
	s_green.set_count(1)

	state.get_player().get_hand().append_array([playable_card, study_only_card])
	state.get_player().set_deckSize(24)

	var friendly_unit = ctx.sample_card(GS.ServerMessages)
	friendly_unit.set_id("touch-unit")
	friendly_unit.set_name("Touch Guard")
	friendly_unit.get_damagable().set_canAttack(true)
	friendly_unit.get_damagable().set_canBlock(true)
	friendly_unit.get_combat().add_possibleBlockTargets("enemy-attacker")
	state.get_player().get_play().append(friendly_unit)

	var enemy_unit = ctx.sample_card(GS.ServerMessages)
	enemy_unit.set_id("enemy-attacker")
	enemy_unit.set_name("Enemy Raider")
	enemy_unit.set_controller("opponent")
	enemy_unit.get_combat().set_attackTarget("player")
	state.get_opponent().get_play().append(enemy_unit)

	var discarded = ctx.sample_card(GS.ServerMessages)
	discarded.set_id("touch-discard")
	discarded.set_name("Discarded Relic")
	state.get_player().get_discardPile().append(discarded)

	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(board)
	board.initialize_game_state(state)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame

	var viewport_size: Vector2 = ctx.get_viewport().get_visible_rect().size
	var expected_hand_height: float = viewport_size.y * O.card_height * 0.5
	var hand_scroll: Control = board.find_child("ScrollContainer4", true, false)
	var play_container: Control = board.find_child("PlayContainer", true, false)
	var player_info: Control = board.find_child("PlayerInformationPanel", true, false)
	var options_btn: Button = board.find_child("BoardOptionsButton", true, false)
	ctx.expect(is_equal_approx(viewport_size.y - hand_scroll.position.y, expected_hand_height),
		"Desktop board preserves approved half-height resting hand")
	ctx.expect(is_instance_valid(options_btn) and options_btn.visible and options_btn.size.y >= 44.0,
		"GameBoard provides a visible mobile-friendly MENU button")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "touch_board_menu")

	# Safe-area layout on GameBoard preserves resting hand half-height while shifting inside cutout margins.
	TouchInput.set_safe_area_override(true, Rect2i(80, 40, 1760, 1000), Rect2i(0, 0, 1920, 1080))
	board._layout_board_hud()
	await ctx.get_tree().process_frame
	ctx.expect(is_equal_approx((viewport_size.y - 40.0) - hand_scroll.position.y, expected_hand_height)
		and is_equal_approx(hand_scroll.position.x, 80.0),
		"Safe-area board layout insets hand away from cutouts while preserving half-height allocation")
	ctx.expect(player_info.get_parent().position.x + player_info.get_parent().size.x * player_info.get_parent().scale.x <= viewport_size.x - 80.0,
		"Safe-area board layout insets player info column inside right safe margin")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "touch_board_safe_area")
	TouchInput.set_safe_area_override(false)
	board._layout_board_hud()
	await ctx.get_tree().process_frame

	# Touch drag-and-drop to PlayContainer (with visual feedback) + cancel checks.
	var hand = board.find_child("PlayerHand", true, false)
	var play_view: Control = hand.get_child(0)
	var play_internal = play_view.find_child("InternalContainer")
	var card_center := TouchInput.control_canvas_rect(play_internal).get_center()
	var play_center := TouchInput.control_canvas_rect(play_container).get_center()
	var study_center := TouchInput.control_canvas_rect(player_info).get_center()

	# First verify touch drag cancellation when released back over PlayerHand.
	play_internal._on_gui_input(_make_touch(0, _to_local(play_internal, card_center), true))
	play_internal._input(_make_drag(0, card_center + Vector2(0, -40), Vector2(0, -40)))
	ctx.expect(GS.is_dragging and GS.dragged_card == play_internal and play_view.modulate.a == 0.0
		and is_instance_valid(play_internal._touch_drag_layer),
		"Upward touch drag starts finger-aware drag overlay and hides source slot cleanly")
	ctx.expect(play_internal._get_drag_data(Vector2.ZERO) == null,
		"Native emulated drag is blocked while touch drag is active")
	play_internal._input(_make_drag(0, play_center, play_center - (card_center + Vector2(0, -40))))
	ctx.expect(play_internal._touch_drop_zone == "play" and play_internal._touch_drag_hint_label.text == "DROP TO PLAY",
		"Dragging playable card over PlayContainer highlights play drop zone")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "touch_drag_play")
	var hand_cancel_pos := TouchInput.control_canvas_rect(hand_scroll).get_center()
	play_internal._input(_make_drag(0, hand_cancel_pos, hand_cancel_pos - play_center))
	ctx.expect(play_internal._touch_drop_zone == "cancel",
		"Dragging back over PlayerHand switches hint to cancel state")
	var sent_before: int = socket.sent.size()
	play_internal._input(_make_touch(0, hand_cancel_pos, false))
	ctx.expect(not GS.is_dragging and GS.dragged_card == null and play_view.modulate.a == 1.0
		and socket.sent.size() == sent_before,
		"Releasing touch drag over hand cancels cleanly and restores hand card")

	# Verify OS touch cancel (canceled=true) and second-finger cancel mid-drag.
	play_internal._on_gui_input(_make_touch(0, _to_local(play_internal, card_center), true))
	play_internal._input(_make_drag(0, play_center, play_center - card_center))
	play_internal._input(_make_touch(0, play_center, false, true))
	ctx.expect(not GS.is_dragging and play_view.modulate.a == 1.0 and socket.sent.size() == sent_before,
		"Canceled touch event aborts drag without sending a play request")
	play_internal._on_gui_input(_make_touch(0, _to_local(play_internal, card_center), true))
	play_internal._input(_make_drag(0, play_center, play_center - card_center))
	play_internal._input(_make_touch(1, play_center + Vector2(50, 0), true))
	ctx.expect(not GS.is_dragging and play_view.modulate.a == 1.0 and socket.sent.size() == sent_before,
		"Secondary finger down cancels active touch drag safely")

	# Verify touch drag release onto PlayContainer sends exactly one play_card.
	GS.is_waiting = false
	play_internal._on_gui_input(_make_touch(0, _to_local(play_internal, card_center), true))
	play_internal._input(_make_drag(0, play_center, play_center - card_center))
	play_internal._input(_make_touch(0, play_center, false))
	ctx.expect(socket.sent.size() == sent_before + 1 and not GS.is_dragging and play_view.modulate.a == 1.0,
		"Releasing playable card over PlayContainer submits play action once")

	# Verify touch drag onto PlayerInformationPanel triggers multi-color study + 66x44 knowledge tap (deduplicated).
	GS.is_waiting = false
	var study_view: Control = hand.get_child(1)
	var study_internal = study_view.find_child("InternalContainer")
	var study_card_center := TouchInput.control_canvas_rect(study_internal).get_center()
	study_internal._on_gui_input(_make_touch(0, _to_local(study_internal, study_card_center), true))
	study_internal._input(_make_drag(0, study_center, study_center - study_card_center))
	ctx.expect(study_internal._touch_drop_zone == "study" and player_info._touch_drop_active and player_info._touch_drop_hovered,
		"Dragging studiable card over PlayerInformationPanel activates study drop highlight")
	study_internal._input(_make_touch(0, study_center, false))
	ctx.expect(SS.selecting_for == SS.selection_type.KNOWLEDGE and SS.selection_targets.has(GS.Types.Knowledge.BLUE),
		"Dropping multi-color studiable card on PlayerInformationPanel enters knowledge choice mode")
	var blue_hit: Control = player_info.find_child("BKnowledgeHitArea", true, false)
	ctx.expect(is_instance_valid(blue_hit) and blue_hit.size.y >= 44.0 and blue_hit.size.x >= 44.0,
		"Knowledge choice hit area meets 44px mobile touch target size")
	var study_sent_before: int = socket.sent.size()
	# Send emulated mouse + screen touch to verify ZERO double-dispatch.
	blue_hit.gui_input.emit(_make_mouse(MOUSE_BUTTON_LEFT, Vector2(20, 20), true, true))
	blue_hit.gui_input.emit(_make_touch(0, Vector2(20, 20), true))
	blue_hit.gui_input.emit(_make_touch(0, Vector2(20, 20), false))
	ctx.expect(socket.sent.size() == study_sent_before + 1 and SS.selecting_for == SS.selection_type.NONE,
		"Tapping knowledge hit area with emulated mouse present sends study action exactly once")

	# Long-press card inspection opens persistent CardPreview and touch dismisses backdrop cleanly.
	GS.is_waiting = false
	SS.clear_selection_data()
	play_internal._on_gui_input(_make_touch(0, _to_local(play_internal, card_center), true))
	play_internal._process(0.20)
	ctx.expect(is_instance_valid(play_internal._touch_ring) and play_internal._touch_ring.visible,
		"Long-press displays progress ring feedback before inspection threshold")
	play_internal._process(0.30)
	ctx.expect(is_instance_valid(GS.bigger_popup) and GS.bigger_popup.visible,
		"Holding touch on card opens persistent CardPreview modal")
	ctx.expect(play_internal._touch_index == -1,
		"Long-press clears originating card touch tracking immediately")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "touch_card_preview")
	var preview_modal = GS.bigger_popup
	# Releasing the originating finger must NOT close CardPreview.
	preview_modal._input(_make_touch(0, Vector2(20, 20), false))
	ctx.expect(GS.bigger_popup == preview_modal,
		"Releasing long-press finger keeps CardPreview open")
	# Emulated mouse click on backdrop must NOT double-fire/close before ScreenTouch.
	preview_modal._input(_make_mouse(MOUSE_BUTTON_LEFT, Vector2(20, 20), true, true))
	preview_modal._input(_make_mouse(MOUSE_BUTTON_LEFT, Vector2(20, 20), false, true))
	ctx.expect(GS.bigger_popup == preview_modal,
		"CardPreview ignores emulated mouse events in favor of native ScreenTouch")
	# Tapping card content keeps modal open.
	var preview_center: Vector2 = preview_modal._preview_card.get_global_rect().get_center()
	preview_modal._input(_make_touch(0, preview_center, true))
	preview_modal._input(_make_touch(0, preview_center, false))
	ctx.expect(GS.bigger_popup == preview_modal,
		"Tapping inside CardPreview content keeps modal open")
	# Tapping backdrop dismisses modal.
	preview_modal._input(_make_touch(0, Vector2(20, 20), true))
	preview_modal._input(_make_touch(0, Vector2(20, 20), false))
	ctx.expect(GS.bigger_popup == null,
		"Tapping CardPreview backdrop dismisses modal cleanly")
	await ctx.get_tree().process_frame

	# Touch combat: ATTACK tap toggle (deduplicated) + BLOCK drag-to-block + cancel.
	print("OMEN_PHASE: touch_combat")
	state.set_phase(GS.Types.Phase.ATTACK)
	board.update_game_state(state)
	await ctx.get_tree().process_frame
	var unit_internal = board.find_child("PlayerUnitArea", true, false).get_child(0).find_child("InternalContainer")
	var enemy_internal = board.find_child("OpponentUnitArea", true, false).get_child(0).find_child("InternalContainer")
	var unit_center := TouchInput.control_canvas_rect(unit_internal).get_center()
	var enemy_center := TouchInput.control_canvas_rect(enemy_internal).get_center()
	# Emulated mouse + touch tap must toggle attacker ONCE (selected, NOT toggled twice!).
	unit_internal._on_gui_input(_make_mouse(MOUSE_BUTTON_LEFT, _to_local(unit_internal, unit_center), true, true))
	unit_internal._on_gui_input(_make_touch(0, _to_local(unit_internal, unit_center), true))
	unit_internal._input(_make_touch(0, unit_center, false))
	ctx.expect(SS.selected_single == ["touch-unit"],
		"Touch tap during ATTACK selects attacker exactly once even with emulated mouse")
	# Dragging off unit cancels tap so selection stays unchanged.
	unit_internal._on_gui_input(_make_touch(0, _to_local(unit_internal, unit_center), true))
	unit_internal._input(_make_drag(0, unit_center + Vector2(60, 0), Vector2(60, 0)))
	unit_internal._input(_make_touch(0, unit_center + Vector2(60, 0), false))
	ctx.expect(SS.selected_single == ["touch-unit"],
		"Dragging finger off unit cancels tap without altering attacker selection")
	SS.clear_selection_data()

	# BLOCK phase drag-to-block from blocker directly onto attacker + cancel on empty space.
	state.set_phase(GS.Types.Phase.BLOCK)
	board.update_game_state(state)
	await ctx.get_tree().process_frame
	unit_internal._on_gui_input(_make_touch(0, _to_local(unit_internal, unit_center), true))
	unit_internal._input(_make_drag(0, unit_center + Vector2(120, -20), Vector2(120, -20)))
	ctx.expect(unit_internal._touch_block_dragging and SS.selecting_card == unit_internal,
		"Dragging a legal blocker enters touch block-targeting mode")
	unit_internal._input(_make_touch(0, Vector2(10, 10), false))
	ctx.expect(not unit_internal._touch_block_dragging and SS.selecting_card == null and SS.selected.is_empty(),
		"Releasing touch block-drag on empty space cancels block selection cleanly")
	unit_internal._on_gui_input(_make_touch(0, _to_local(unit_internal, unit_center), true))
	unit_internal._input(_make_drag(0, enemy_center, enemy_center - unit_center))
	unit_internal._input(_make_touch(0, enemy_center, false))
	ctx.expect(unit_internal.blocking and enemy_internal.blocked and SS.selected.has("touch-unit"),
		"Releasing touch block-drag onto a valid attacker assigns the block")
	SS.clear_selection_data()
	GS.block_arrow_targets.clear()
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)
	board.update_game_state(state)

	# Touch player targeting on OpponentInformationPanel (deduplicated).
	var opp_info: Control = board.find_child("OpponentInformationPanel", true, false)
	SS.selection_targets = ["opponent"]
	SS.max_select = 2
	opp_info._gui_input(_make_mouse(MOUSE_BUTTON_LEFT, Vector2(40, 40), true, true))
	opp_info._gui_input(_make_touch(0, Vector2(40, 40), true))
	opp_info._gui_input(_make_touch(0, Vector2(40, 40), false))
	ctx.expect(SS.selected_single == ["opponent"],
		"Touch tap on OpponentInformationPanel targets opponent exactly once")
	SS.clear_selection_data()

	# Deck count touch toggle & DiscardPile touch open/close & Options button + slider + dimmer tap.
	var player_deck: Control = board.find_child("PlayerDeck", true, false)
	var player_deck_size: Control = board.find_child("PlayerDeckSize", true, false)
	ctx.expect(not player_deck_size.visible, "Deck count starts hidden")
	player_deck.gui_input.emit(_make_touch(0, Vector2(20, 20), true))
	player_deck.gui_input.emit(_make_touch(0, Vector2(20, 20), false))
	ctx.expect(player_deck_size.visible, "Tapping deck toggles deck count visibility on touchscreens")
	player_deck.gui_input.emit(_make_touch(0, Vector2(20, 20), true))
	player_deck.gui_input.emit(_make_touch(0, Vector2(20, 20), false))
	ctx.expect(not player_deck_size.visible, "Second tap hides deck count")

	var discard_click: Control = board.find_child("PlayerDiscardClick", true, false)
	discard_click.gui_input.emit(_make_touch(0, Vector2(20, 20), true))
	discard_click.gui_input.emit(_make_touch(0, Vector2(20, 20), false))
	await ctx.get_tree().process_frame
	var popup_modal = board.find_child("Popup", true, false)
	ctx.expect(popup_modal.visible and GS.popup_discard_pile, "Tapping PlayerDiscardClick opens discard modal")
	popup_modal._on_gui_input(_make_touch(0, Vector2(5, 5), true))
	popup_modal._on_gui_input(_make_touch(0, Vector2(5, 5), false))
	ctx.expect(GS.popup_cards.is_empty(), "Tapping discard modal backdrop dismisses modal")

	# Options button opens OptionsOverlay; slider >= 44px; dimmer tap closes it.
	var options_overlay: Control = board.find_child("OptionsOverlay", true, false)
	options_btn.pressed.emit()
	ctx.expect(options_overlay.visible, "Tapping MENU button opens OptionsOverlay")
	var sfx_slider: HSlider = options_overlay.find_child("SfxVolume", true, false)
	ctx.expect(sfx_slider.custom_minimum_size.y >= 44.0, "Options SFX slider meets mobile 44px touch height")
	var dimmer: ColorRect = options_overlay.find_child("Dimmer", true, false)
	dimmer.gui_input.emit(_make_touch(0, Vector2(20, 20), true))
	dimmer.gui_input.emit(_make_touch(0, Vector2(20, 20), false))
	ctx.expect(not options_overlay.visible, "Tapping OptionsOverlay dimmer resumes match")

	# AbilityCard touch tap vs long-press + deduplication.
	var ab_proto = GS.Types.TargetingAbility.new()
	ab_proto.set_id("touch-ability")
	ab_proto.set_text("Draw a card.")
	var ab_view = GS.AbilityCardScene.instantiate()
	ab_view.setup(playable_card, false, ab_proto)
	ctx.root.add_child(ab_view)
	await ctx.get_tree().process_frame
	var ab_internal: Control = ab_view.get_child(0)
	var ab_center := TouchInput.control_canvas_rect(ab_internal).get_center()
	ab_internal._on_gui_input(_make_touch(0, _to_local(ab_internal, ab_center), true))
	ab_internal._process(0.50)
	ctx.expect(is_instance_valid(GS.bigger_popup), "Long-pressing AbilityCard opens CardPreview without activating")
	GS.close_bigger_popup()
	await ctx.get_tree().process_frame
	var ab_sent_before: int = socket.sent.size()
	ab_internal._on_gui_input(_make_mouse(MOUSE_BUTTON_LEFT, _to_local(ab_internal, ab_center), true, true))
	ab_internal._on_gui_input(_make_touch(0, _to_local(ab_internal, ab_center), true))
	ab_internal._input(_make_touch(0, ab_center, false))
	ctx.expect(socket.sent.size() == ab_sent_before + 1,
		"Tapping AbilityCard activates ability exactly once with emulated mouse ignored")
	ab_view.queue_free()

	board.queue_free()
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame

	# 4. DeckBuilder touch: CollectionCard tap/long-press/dedup, DecklistCard tap/long-press, TouchScroll, swipe pagination.
	print("OMEN_PHASE: touch_deckbuilder")
	GS.collection.clear()
	GS.decklist.clear()
	for i in range(40):
		var c = ctx.sample_card(GS.Types)
		c.set_id("db-%d" % i)
		c.set_name("Deck Card %02d" % i)
		GS.collection.append(c)
	var deck_builder = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	deck_builder.set_script(TestDeckBuilder)
	ctx.root.add_child(deck_builder)
	var coll_grid = deck_builder.find_child("Collection", true, false)
	coll_grid.populate()
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame

	var back_btn: Button = deck_builder.find_child("Back", true, false)
	ctx.expect(is_instance_valid(back_btn) and back_btn.custom_minimum_size.y >= 44.0,
		"DeckBuilder exposes a mobile-friendly Main Menu Back button")
	var first_coll_card = coll_grid.get_child(0)
	var first_coll_internal = first_coll_card.find_child("InternalContainer")
	var coll_center := TouchInput.control_canvas_rect(first_coll_card).get_center()
	# Emulated mouse + touch tap adds exactly ONCE.
	first_coll_card._on_gui_input(_make_mouse(MOUSE_BUTTON_LEFT, _to_local(first_coll_internal, coll_center), true, true))
	first_coll_card._on_gui_input(_make_touch(0, _to_local(first_coll_internal, coll_center), true))
	first_coll_card._input(_make_touch(0, coll_center, false))
	ctx.expect(GS.decklist.size() == 1,
		"Touch tap on CollectionCard adds exactly one copy even when emulated mouse fires")
	# Long-press opens preview WITHOUT adding another copy.
	first_coll_card._on_gui_input(_make_touch(0, _to_local(first_coll_internal, coll_center), true))
	first_coll_card._process(0.50)
	ctx.expect(is_instance_valid(GS.bigger_popup) and GS.decklist.size() == 1,
		"Long-press on CollectionCard opens CardPreview without adding to deck")
	GS.close_bigger_popup()
	await ctx.get_tree().process_frame

	# DecklistCard height >= 44px, long-press previews without removing, tap removes once (deduplicated).
	var decklist_node = deck_builder.find_child("Decklist", true, false)
	await ctx.get_tree().process_frame
	var deck_row: Control = decklist_node.get_child(0)
	ctx.expect(deck_row.custom_minimum_size.y >= 44.0, "DecklistCard row meets 44px touch height")
	var row_center := TouchInput.control_canvas_rect(deck_row).get_center()
	deck_row._on_gui_input(_make_touch(0, _to_local(deck_row, row_center), true))
	deck_row._process(0.50)
	ctx.expect(is_instance_valid(GS.bigger_popup) and GS.decklist.size() == 1,
		"Long-press on DecklistCard opens preview without removing card")
	GS.close_bigger_popup()
	await ctx.get_tree().process_frame
	deck_row._on_gui_input(_make_mouse(MOUSE_BUTTON_LEFT, _to_local(deck_row, row_center), true, true))
	deck_row._on_gui_input(_make_touch(0, _to_local(deck_row, row_center), true))
	deck_row._input(_make_touch(0, row_center, false))
	ctx.expect(GS.decklist.is_empty(),
		"Touch tap on DecklistCard removes copy exactly once")

	# Horizontal touch swipe flips Collection pages.
	var grid_center := TouchInput.control_canvas_rect(coll_grid).get_center()
	ctx.expect(coll_grid.page == 0 and coll_grid.max_page >= 1, "DeckBuilder starts on page 0 with multiple pages")
	coll_grid._input(_make_touch(0, grid_center, true))
	coll_grid._input(_make_drag(0, grid_center + Vector2(-120, 0), Vector2(-120, 0)))
	coll_grid._input(_make_touch(0, grid_center + Vector2(-120, 0), false))
	ctx.expect(coll_grid.page == 1, "Left swipe advances DeckBuilder collection page")
	coll_grid._input(_make_touch(0, grid_center, true))
	coll_grid._input(_make_drag(0, grid_center + Vector2(120, 0), Vector2(120, 0)))
	coll_grid._input(_make_touch(0, grid_center + Vector2(120, 0), false))
	ctx.expect(coll_grid.page == 0, "Right swipe returns DeckBuilder collection page")

	# Populate long decklist and verify TouchScrollHelper scrolls DecklistScroll vertically.
	for i in range(25):
		GS.decklist.append(GS.collection[i])
	GS.decklist_changed = true
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	var deck_scroll: ScrollContainer = deck_builder.find_child("DecklistScroll", true, false)
	var scroll_helper := deck_scroll.get_node_or_null("TouchScrollHelper")
	var scroll_center := TouchInput.control_canvas_rect(deck_scroll).get_center()
	deck_scroll.scroll_vertical = 0
	scroll_helper._input(_make_touch(0, scroll_center, true))
	scroll_helper._input(_make_drag(0, scroll_center + Vector2(0, -100), Vector2(0, -100)))
	scroll_helper._input(_make_touch(0, scroll_center + Vector2(0, -100), false))
	ctx.expect(deck_scroll.scroll_vertical > 0, "Touch drag scrolls DecklistScroll vertically")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "touch_deckbuilder")
	deck_builder.queue_free()
	GS.decklist.clear()
	GS.collection.clear()
	await ctx.get_tree().process_frame

	# 5. Draft & DraftDeckBuilder touch interactions.
	print("OMEN_PHASE: touch_draft")
	var draft_screen = load("res://src/Draft/Draft.tscn").instantiate()
	draft_screen.set_script(TestDraftScreen)
	ctx.root.add_child(draft_screen)
	var mock_draft_sock := MockDraftSocket.new()
	draft_screen.add_child(mock_draft_sock)
	GS.gameSocket = mock_draft_sock
	var draft_msg = GS.ServerGameMessages.ServerGameMessage.new()
	var draft_state_p = draft_msg.new_pickCard().new_draft()
	var cand_a = ctx.sample_card(GS.ServerGameMessages)
	cand_a.set_id("cand-a")
	cand_a.set_name("Draft Alpha")
	var cand_b = ctx.sample_card(GS.ServerGameMessages)
	cand_b.set_id("cand-b")
	cand_b.set_name("Draft Beta")
	draft_screen._on_pick_requested(draft_state_p, [cand_a, cand_b], "Choose a card")
	await ctx.get_tree().process_frame
	var cand_btn: Button = draft_screen._pick_buttons[0]
	var cand_center := TouchInput.control_canvas_rect(cand_btn).get_center()
	draft_screen._on_candidate_input(_make_touch(0, _to_local(cand_btn, cand_center), true), cand_btn, cand_a)
	draft_screen._update_candidate_long_press(0.50)
	ctx.expect(is_instance_valid(GS.bigger_popup), "Long-press on Draft candidate opens persistent CardPreview")
	# Even if a trailing pressed signal fires after long-press, pick must be suppressed.
	draft_screen._on_pick_pressed(cand_btn, cand_a.get_id(), cand_a.get_name())
	ctx.expect(mock_draft_sock.picks.is_empty(), "Long-press on Draft candidate suppresses accidental pick")
	GS.close_bigger_popup()
	await ctx.get_tree().process_frame
	draft_screen._on_pick_pressed(cand_btn, cand_a.get_id(), cand_a.get_name())
	ctx.expect(mock_draft_sock.picks == ["cand-a"], "Normal tap on Draft candidate submits pick once")
	draft_screen.queue_free()
	await ctx.get_tree().process_frame

	GS.draft_id = "touch-draft-builder"
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	for i in range(20):
		var dc = ctx.sample_card(GS.Types)
		dc.set_id("dc-%d" % i)
		dc.set_set("base")
		dc.set_name("DraftUnit%02d" % i)
		GS.draft_pool_decklist.append("2;base.DraftUnit%02d" % i)
		GS.draft_pool_cards.append(dc)
	var ddb = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	ddb.set_script(ctx.TestDraft)
	ctx.root.add_child(ddb)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	var ddb_row = ddb._deck_rows["base.DraftUnit00"]
	ctx.expect(ddb_row.minus_button.custom_minimum_size.x >= 44.0 and ddb_row.minus_button.custom_minimum_size.y >= 44.0
		and ddb_row.plus_button.custom_minimum_size.x >= 44.0 and ddb_row.plus_button.custom_minimum_size.y >= 44.0,
		"Draft DeckBuilder +/- buttons meet 44x44 mobile touch target size")
	ddb._change_quantity("base.DraftUnit00", -1)
	var draft_collection := ddb.find_child("Collection", true, false) as GridContainer
	var first_tile = draft_collection.get_child(0)
	var tile_center := TouchInput.control_canvas_rect(first_tile).get_center()
	first_tile._on_gui_input(_make_touch(0, _to_local(first_tile, tile_center), true))
	first_tile._process(0.50)
	ctx.expect(is_instance_valid(GS.bigger_popup), "Long-press on Draft DeckBuilder card opens CardPreview")
	first_tile._input(_make_touch(0, tile_center, false))
	ctx.expect(ddb._selected["base.DraftUnit00"] == 1,
		"Long-press on Draft DeckBuilder card suppresses accidental quantity increment")
	GS.close_bigger_popup()
	await ctx.get_tree().process_frame
	var ddb_deck_scroll := ddb.find_child("DecklistScroll", true, false) as ScrollContainer
	var ddb_deck_scroll_helper: Node = ddb_deck_scroll.get_node_or_null("TouchScrollHelper")
	var ddb_scroll_center := TouchInput.control_canvas_rect(ddb_deck_scroll).get_center()
	ddb_deck_scroll.scroll_vertical = 0
	ddb_deck_scroll_helper._input(_make_touch(0, ddb_scroll_center, true))
	ddb_deck_scroll_helper._input(_make_drag(0, ddb_scroll_center + Vector2(0, -100), Vector2(0, -100)))
	ddb_deck_scroll_helper._input(_make_touch(0, ddb_scroll_center + Vector2(0, -100), false))
	ctx.expect(ddb_deck_scroll.scroll_vertical > 0,
		"Touch drag scrolls Draft DeckBuilder DecklistScroll vertically")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "touch_draft_builder")
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	ddb.queue_free()
	await ctx.get_tree().process_frame

	# 6. MainMenu safe-area centering preserves minimum-size wrap.
	print("OMEN_PHASE: touch_menu")
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	var menu_vbox: VBoxContainer = menu.get_node("VBoxContainer")
	var desktop_menu_pos := menu_vbox.position
	TouchInput.set_safe_area_override(true, Rect2i(120, 60, 1740, 980), Rect2i(0, 0, 1920, 1080))
	menu._apply_safe_area()
	menu_vbox._fit_buttons()
	ctx.expect(menu_vbox.size.distance_to(menu_vbox.get_combined_minimum_size()) <= 1.0
		and menu_vbox.position.x > desktop_menu_pos.x,
		"MainMenu shifts cleanly within asymmetric safe area while wrapping its buttons")
	TouchInput.reset_state()
	menu.queue_free()
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	ctx._touch_checks_completed = true
