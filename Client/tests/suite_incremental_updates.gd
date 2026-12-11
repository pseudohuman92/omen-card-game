extends RefCounted
## Isolated assertions; shared fixtures and reporting remain in regression.gd.

static func run(ctx):
	O.smart_pass = false
	GS.is_waiting = false
	GS.playerId = "player"
	SS.clear_selection_data()
	var state = ctx.populate_state(GS.ServerMessages.GameStateP.new())
	var player = state.get_player()
	var first = ctx.sample_card(GS.ServerMessages)
	first.set_id("hand-first")
	var first_knowledge = first.get_playable().add_knowledgeCost()
	first_knowledge.set_knowledge(GS.Types.Knowledge.BLUE)
	first_knowledge.set_count(1)
	var second = ctx.sample_card(GS.ServerMessages)
	second.set_id("hand-second")
	player.get_hand().append_array([first, second])
	var unit = ctx.sample_card(GS.ServerMessages)
	unit.set_id("unit")
	player.get_play().append(unit)
	state.get_opponent().set_handSize(2)
	var projected: Array = []
	var zones = preload("res://src/GameBoard/BoardZones.gd")
	zones.sync_player_zones(state.get_opponent(), "Opponent", func(name, cards, square = false, setup = true): projected.append([name, cards, square, setup]))
	ctx.expect(projected.size() == 4 and projected[0] == ["OpponentHand", [null, null], false, false], "Opponent zone projection preserves hidden hand count without card identities")
	ctx.expect(projected.map(func(entry): return entry[0]) == ["OpponentHand", "OpponentUnitArea", "OpponentAssetArea", "OpponentDiscard"], "Player zone projection preserves reconciliation order")
	projected.clear()
	zones.sync_player_zones(player, "Player", func(name, cards, square = false, setup = true): projected.append([name, cards, square, setup]))
	ctx.expect(projected[0][1] == [first, second] and projected[1][1] == [unit] and projected[1][2], "Local zone projection preserves public hand and square units")
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.TestBoard)
	ctx.root.add_child(board)
	board.initialize_game_state(state)
	var hand = board.find_child("PlayerHand")
	var first_view = hand.get_child(0)
	var second_view = hand.get_child(1)
	var first_internal = first_view.find_child("InternalContainer")
	var second_internal = second_view.find_child("InternalContainer")
	var first_art = first_internal.find_child("CardImage").get_theme_stylebox("panel")
	var second_art = second_internal.find_child("CardImage").get_theme_stylebox("panel")
	var first_symbol = first_internal.find_child("CostArea").children[0]
	var unit_view = board.find_child("PlayerUnitArea").get_child(0)
	ctx.expect(absf(unit_view.custom_minimum_size.y - O.screen_size.y * O.square_card_height) < 2.0,
		"Battlefield units use the square asset height")
	var changes = []
	hand.child_entered_tree.connect(func(_node): changes.append("added"))
	hand.child_exiting_tree.connect(func(_node): changes.append("removed"))

	# A freshly decoded but equal snapshot must not recreate or redraw any card.
	var equal_state = GS.ServerGameMessages.GameStateP.new()
	equal_state.from_bytes(state.to_bytes())
	GS.gameState = equal_state # Decoder may already have replaced GS before the callback.
	board.update_game_state(equal_state)
	ctx.expect(changes.is_empty(), "Equal snapshot does not modify the hand scene tree")
	ctx.expect(hand.get_child(0) == first_view and hand.get_child(1) == second_view, "Equal snapshots preserve card identities")
	ctx.expect(first_internal.card == equal_state.get_player().get_hand()[0], "Equal snapshot refreshes the backing data reference")
	ctx.expect(first_internal.find_child("CostArea").children[0] == first_symbol, "Equal snapshot preserves cost-symbol nodes")
	ctx.expect(first_internal.find_child("CardImage").get_theme_stylebox("panel") == first_art, "Equal snapshot does not rerender unchanged cards")

	# Changes outside card zones update their labels without touching card content.
	equal_state.get_player().set_health(17)
	equal_state.get_player().set_energy(4)
	equal_state.get_player().set_maxEnergy(6)
	equal_state.get_player().set_deckSize(31)
	var pool = equal_state.get_player().add_knowledgePool()
	pool.set_knowledge(GS.Types.Knowledge.BLUE)
	pool.set_count(2)
	board.update_game_state(equal_state)
	ctx.expect(changes.is_empty() and hand.get_child(0) == first_view, "Player-stat changes do not rebuild the hand")
	ctx.expect(first_internal.find_child("CostArea").children[0] == first_symbol, "Player-stat changes do not redraw card contents")
	ctx.expect(board.find_child("PlayerEnergyDisplay").find_child("EnergyLabel").text == "4/6", "Energy display updates on changed values")
	ctx.expect(board.find_child("PlayerEnergyDisplay").find_child("HealthLabel").text == "17", "Health display updates on changed values")
	ctx.expect(board.find_child("PlayerDeckSize").text == "31", "Deck-size label updates independently")
	ctx.expect(board.find_child("PlayerKnowledgeDisplay").find_child("BLabel").text == "2", "Knowledge pool updates independently")
	ctx.expect(not board.find_child("PlayerKnowledgeDisplay").is_processing(), "Snapshot-driven knowledge pool does not poll each frame")
	var clock_presentation = preload("res://src/GameBoard/BoardPlayerPresentation.gd")
	ctx.expect(clock_presentation.remaining_clock(5000, 1200, true) == 3800 and clock_presentation.remaining_clock(5000, 1200, false) == 5000, "Clock presentation deducts elapsed time only from the active player")
	ctx.expect(clock_presentation.remaining_clock(500, 1200, true) == 0, "Clock presentation clamps expired time to zero")
	var clock_labels: Dictionary = {}
	clock_presentation.sync_clocks(state, 61000, 30000, "player", 1200, func(key, value): clock_labels[key] = value)
	ctx.expect(clock_labels == {"PlayerClock": "01:00", "OpponentClock": "00:30"}, "Clock projection formats active and inactive countdowns")
	clock_presentation.sync_clocks(state, 61000, 500, "opponent", 1200, func(key, value): clock_labels[key] = value)
	ctx.expect(clock_labels == {"PlayerClock": "01:01", "OpponentClock": "00:00"}, "Clock projection handles opponent expiry")
	var label := Label.new()
	var cache: Dictionary = {}
	var lookups: Array = []
	var lookup := func(key):
		lookups.append(key)
		return label
	clock_presentation.set_text_if_changed("Clock", "00:01", cache, lookup)
	clock_presentation.set_text_if_changed("Clock", "00:01", cache, lookup)
	ctx.expect(label.text == "00:01" and lookups.size() == 1, "Unchanged display values avoid repeated node lookups")
	label.free()


	# Mutating the exact same protobuf instance still compares against cached bytes.
	var current_first = equal_state.get_player().get_hand()[0]
	current_first.get_combat().set_health(7)
	current_first.get_combat().set_shield(2)
	board.update_game_state(equal_state)
	ctx.expect(hand.get_child(0) == first_view and changes.is_empty(), "Changed card updates in place")
	ctx.expect(first_internal.find_child("Health").text == "7", "Changed card health is refreshed")
	ctx.expect(first_internal.find_child("Shield").visible and first_internal.find_child("Shield").text == "2", "Reused card restores a previously hidden shield")
	ctx.expect(second_internal.find_child("CardImage").get_theme_stylebox("panel") == second_art, "Changing one card does not rerender its neighbour")
	ctx.expect(board.find_child("PlayerUnitArea").get_child(0) == unit_view, "Changing a hand card preserves other zones")

	# Reordering keeps existing nodes and connects each signal exactly once.
	equal_state.get_player().get_hand().reverse()
	board.update_game_state(equal_state)
	ctx.expect(hand.get_child(0) == second_view and hand.get_child(1) == first_view, "Hand reorder moves existing nodes")
	ctx.expect(changes.is_empty(), "Reordering causes no card creation or removal")
	ctx.expect(first_internal.draw_target_arrows.get_connections().size() == 1, "Reused cards have one arrow-signal connection")

	# Hidden cards use stable positional identities as their count changes.
	var opponent_hand = board.find_child("OpponentHand")
	var hidden_first = opponent_hand.get_child(0)
	var hidden_second = opponent_hand.get_child(1)
	equal_state.get_opponent().set_handSize(3)
	board.update_game_state(equal_state)
	ctx.expect(opponent_hand.get_child_count() == 3 and opponent_hand.get_child(0) == hidden_first and opponent_hand.get_child(1) == hidden_second, "Growing a hidden hand preserves existing backs")
	equal_state.get_opponent().set_handSize(1)
	board.update_game_state(equal_state)
	ctx.expect(opponent_hand.get_child_count() == 1 and opponent_hand.get_child(0) == hidden_first, "Shrinking a hidden hand removes only excess backs")

	# Unchanged hover arrows persist through unrelated and equal snapshots.
	var current_second = equal_state.get_player().get_hand()[0]
	current_second.add_targets("opponent")
	board.update_game_state(equal_state)
	second_internal._on_mouse_entered()
	var hover_arrow = board.arrows.back()
	equal_state.get_player().set_health(16)
	board.update_game_state(equal_state)
	ctx.expect(second_internal.hover and board.arrows[0] == hover_arrow, "Unrelated updates preserve hover and its arrow")

	# Removal affects only the missing card and safely cancels its active drag.
	GS.dragged_card = first_internal
	GS.is_dragging = true
	equal_state.get_player().get_hand().pop_back()
	board.update_game_state(equal_state)
	ctx.expect(hand.get_child_count() == 1 and hand.get_child(0) == second_view, "Removal preserves the other hand cards")
	ctx.expect(not GS.is_dragging and GS.dragged_card == null, "Removing a dragged card clears dragging")
	await ctx.get_tree().process_frame
	ctx.expect(not is_instance_valid(first_view), "Removed incremental view is freed")

	# Card additions leave surviving nodes untouched.
	var added = ctx.sample_card(GS.ServerGameMessages)
	added.set_id("new-hand-card")
	equal_state.get_player().get_hand().append(added)
	board.update_game_state(equal_state)
	ctx.expect(hand.get_child_count() == 2 and hand.get_child(0) == second_view, "Addition creates only the new card")

	# Server-confirmed block arrows also keep identity until the relationship changes.
	equal_state.set_phase(GS.Types.Phase.BLOCK_PLAY)
	var attacker = ctx.sample_card(GS.ServerGameMessages)
	attacker.set_id("attacker")
	equal_state.get_opponent().get_play().append(attacker)
	equal_state.get_player().get_play()[0].get_combat().set_blockedAttacker("attacker")
	board.update_game_state(equal_state)
	var block_arrow = board.block_arrows[0]
	board.update_game_state(equal_state)
	ctx.expect(board.block_arrows[0] == block_arrow, "Equal block assignments preserve their arrow")
	equal_state.get_player().get_play()[0].get_combat().set_blockedAttacker("")
	board.update_game_state(equal_state)
	ctx.expect(board.block_arrows.is_empty() and board.arrows[0] == hover_arrow, "Removing a block leaves the hover arrow intact")

	# Leaving a local selection cycle clears flags on nodes that are now reused.
	var unit_internal = unit_view.find_child("InternalContainer")
	var attacker_internal = board.find_child("OpponentUnitArea").get_child(0).find_child("InternalContainer")
	equal_state.set_phase(GS.Types.Phase.BLOCK)
	SS.selected["unit"] = [unit_internal, attacker_internal]
	GS.block_arrow_targets["unit"] = ["unit", "attacker"]
	board.update_game_state(equal_state)
	ctx.expect(unit_internal.blocking and attacker_internal.blocked, "Incremental updates preserve pending local block selections")
	SS.clear_selection_data()
	equal_state.set_phase(GS.Types.Phase.MAIN_AFTER)
	board.update_game_state(equal_state)
	ctx.expect(not unit_internal.blocking and not attacker_internal.blocked, "Completed block selection clears stale flags")

	# Clearing a pool hides only the removed knowledge indicators.
	equal_state.get_player().get_knowledgePool().clear()
	board.update_game_state(equal_state)
	ctx.expect(not board.find_child("PlayerKnowledgeDisplay").find_child("BContainer").visible, "Removed knowledge groups are hidden")

	# Revealed opponent-hand cards project alongside hidden backs without breaking resting layout.
	var opp_revealed = ctx.sample_card(GS.ServerGameMessages)
	opp_revealed.set_id("opp-revealed-1")
	opp_revealed.set_name("Aegis Recruit")
	opp_revealed.set_controller("opponent")
	opp_revealed.set_Zone("Hand")
	equal_state.get_opponent().set_handSize(3)
	equal_state.get_opponent().get_hand().clear()
	equal_state.get_opponent().get_hand().append(opp_revealed)
	projected.clear()
	zones.sync_player_zones(equal_state.get_opponent(), "Opponent", func(name, cards, square = false, setup = true): projected.append([name, cards, square, setup]))
	ctx.expect(projected[0][0] == "OpponentHand" and projected[0][1] == [opp_revealed, null, null] and projected[0][3] == true,
		"Opponent zone projection places revealed cards alongside remaining hidden card backs")
	board.update_game_state(equal_state)
	await ctx.get_tree().process_frame
	ctx.expect(opponent_hand.get_child_count() == 3, "Opponent hand renders total handSize views when partially revealed")
	var revealed_view = opponent_hand.get_child(0)
	var hidden_back_1 = opponent_hand.get_child(1)
	var hidden_back_2 = opponent_hand.get_child(2)
	ctx.expect(revealed_view.find_child("InternalContainer").card != null and revealed_view.find_child("InternalContainer").card.get_id() == "opp-revealed-1",
		"Revealed opponent hand slot carries authoritative card data")
	ctx.expect(hidden_back_1.find_child("InternalContainer").card == null and hidden_back_2.find_child("InternalContainer").card == null,
		"Unrevealed opponent hand slots remain hidden card backs")
	ctx.expect(absf(revealed_view.rotation) < deg_to_rad(30.0),
		"Revealed opponent hand card renders upright rather than upside-down")
	ctx.expect(absf(rad_to_deg(hidden_back_1.rotation) - 180.0) < 30.0,
		"Hidden opponent hand card back keeps 180-degree opponent fan orientation")
	ctx.expect(revealed_view.position.y > hidden_back_1.position.y,
		"Revealed opponent hand card shifts down so its top half (name, cost, art) is visible inside the resting hand mask")
	var visual_board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	visual_board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(visual_board)
	visual_board.initialize_game_state(equal_state)
	await ctx.get_tree().process_frame
	var opp_mask = visual_board.find_child("OpponentHandMask", true, false)
	var expected_mask_height: float = visual_board.get_viewport_rect().size.y * O.card_height * 0.5
	ctx.expect(opp_mask != null and absf(opp_mask.size.y - expected_mask_height) < 2.0,
		"Opponent resting hand mask preserves half-height allocation")
	visual_board.queue_free()

	# Adding another hidden card preserves the existing revealed card view and hidden backs.
	equal_state.get_opponent().set_handSize(4)
	board.update_game_state(equal_state)
	ctx.expect(opponent_hand.get_child_count() == 4 and opponent_hand.get_child(0) == revealed_view and opponent_hand.get_child(1) == hidden_back_1,
		"Growing a partially revealed opponent hand preserves existing revealed and hidden views")

	# Clearing revealed state returns cleanly to hidden card backs.
	equal_state.get_opponent().get_hand().clear()
	equal_state.get_opponent().set_handSize(2)
	board.update_game_state(equal_state)
	ctx.expect(opponent_hand.get_child_count() == 2 and opponent_hand.get_child(0).find_child("InternalContainer").card == null,
		"Clearing revealed opponent hand cards restores hidden card backs")

	# OMEN-PROTO-003: Delta application preserves cloned snapshot immutability, Debt badge,
	# zone moves/patches/reorders, and automatic RequestResync on revision gaps or apply errors.
	var applier = preload("res://src/GlobalScripts/GameStateDeltaApplier.gd")
	var base_rev_state = GS.Types.GameStateP.new()
	base_rev_state.from_bytes(equal_state.to_bytes())
	base_rev_state.set_id("delta-match-1")
	base_rev_state.set_revision(1)
	GS.gameId = "delta-match-1"
	GS.gameState = base_rev_state
	board.update_game_state(base_rev_state)

	var delta_1_to_2 = GS.Types.GameStateDeltaP.new()
	delta_1_to_2.set_gameId("delta-match-1")
	delta_1_to_2.set_baseRevision(1)
	delta_1_to_2.set_newRevision(2)
	var op_header = delta_1_to_2.add_ops().new_header()
	op_header.set_phase(GS.Types.Phase.ATTACK_PLAY)
	op_header.set_turnPlayer("player")
	op_header.set_activePlayer("opponent")
	var op_player = delta_1_to_2.add_ops().new_player()
	op_player.set_side(GS.Types.DeltaSide.DELTA_SIDE_SELF)
	op_player.new_health().set_value(14)
	op_player.new_debt().set_value(3)
	var move_card_id = base_rev_state.get_player().get_hand()[0].get_id()
	var op_move = delta_1_to_2.add_ops().new_cardMove()
	op_move.set_cardId(move_card_id)
	op_move.set_fromSide(GS.Types.DeltaSide.DELTA_SIDE_SELF)
	op_move.set_fromZone(GS.Types.DeltaZone.DELTA_ZONE_HAND)
	op_move.set_toSide(GS.Types.DeltaSide.DELTA_SIDE_UNSPECIFIED)
	op_move.set_toZone(GS.Types.DeltaZone.DELTA_ZONE_STACK)
	op_move.set_toIndex(-1)
	var move_patch = op_move.new_patch()
	move_patch.set_cardId(move_card_id)
	move_patch.set_side(GS.Types.DeltaSide.DELTA_SIDE_UNSPECIFIED)
	move_patch.set_zone(GS.Types.DeltaZone.DELTA_ZONE_STACK)
	move_patch.new_zoneName().set_value("Stack")
	move_patch.new_depleted().set_value(true)

	var applied_state = applier.apply(base_rev_state, delta_1_to_2)
	ctx.expect(applied_state != null, "GameStateDeltaApplier applies sequential delta cleanly")
	ctx.expect(base_rev_state.get_revision() == 1 and base_rev_state.get_player().get_health() == 16 and base_rev_state.get_player().get_debt() == 0,
		"GameStateDeltaApplier clones base snapshot without mutating previous state")
	ctx.expect(applied_state.get_revision() == 2 and applied_state.get_phase() == GS.Types.Phase.ATTACK_PLAY,
		"Delta updates revision and match header")
	ctx.expect(applied_state.get_player().get_health() == 14 and applied_state.get_player().get_debt() == 3,
		"Delta updates Player health and additive Player.debt")
	ctx.expect(applied_state.get_stack().size() == 1 and applied_state.get_stack()[0].get_id() == move_card_id and applied_state.get_stack()[0].get_depleted(),
		"Delta CardMoveOp moves card to Stack and applies simultaneous CardPatchOp")
	board.update_game_state(applied_state)
	var debt_panel = preload("res://src/GameBoard/InformationPanel.gd").new()
	ctx.root.add_child(debt_panel)
	debt_panel.configure(false)
	debt_panel.update_player(applied_state.get_player())
	ctx.expect(debt_panel._debt_badge.visible and debt_panel._debt_label.text == "DEBT 3",
		"Delta Player.debt update lights up InformationPanel DebtBadge")
	debt_panel.queue_free()

	# GameSocket revision tracking, stale-duplicate drop, and automatic RequestResync on gap/error.
	var sock = GameSocket.new()
	var emitted_states: Array = []
	sock.update_game_state.connect(func(st): emitted_states.append(st))
	sock.sync_baseline_from_state(base_rev_state)
	var env = GS.ServerGameMessages.ServerGameMessage.new()
	env.new_applyGameStateDeltaP().new_delta().from_bytes(delta_1_to_2.to_bytes())
	sock.decode_proto_message(env.to_bytes())
	ctx.expect(emitted_states.size() == 1 and sock._last_revision == 2,
		"GameSocket applies valid sequential ApplyGameStateDeltaP and advances _last_revision")

	# Stale duplicate (rev 2 <= 2) is ignored.
	sock.decode_proto_message(env.to_bytes())
	ctx.expect(emitted_states.size() == 1 and not sock._resync_in_flight,
		"GameSocket ignores stale duplicate delta without triggering resync")

	# Revision gap (baseRevision 5 != 2) sets _resync_in_flight and requests resync without emitting.
	var gap_env = GS.ServerGameMessages.ServerGameMessage.new()
	var gap_delta = gap_env.new_applyGameStateDeltaP().new_delta()
	gap_delta.set_gameId("delta-match-1")
	gap_delta.set_baseRevision(5)
	gap_delta.set_newRevision(6)
	sock.decode_proto_message(gap_env.to_bytes())
	ctx.expect(emitted_states.size() == 1 and sock._resync_in_flight and sock._last_revision == 2,
		"GameSocket detects revision gap and triggers RequestResync without mutating state")

	# Authoritative full UpdateGameStateP clears _resync_in_flight and restores baseline.
	var resync_env = GS.ServerGameMessages.ServerGameMessage.new()
	var resync_state = resync_env.new_updateGameStateP().new_game()
	resync_state.from_bytes(applied_state.to_bytes())
	resync_state.set_revision(7)
	sock.decode_proto_message(resync_env.to_bytes())
	ctx.expect(emitted_states.size() == 2 and not sock._resync_in_flight and sock._last_revision == 7,
		"Full UpdateGameStateP clears _resync_in_flight and advances _last_revision")

	# Missing cardId in CardRemoveOp returns null and triggers apply_error resync.
	var bad_env = GS.ServerGameMessages.ServerGameMessage.new()
	var bad_delta = bad_env.new_applyGameStateDeltaP().new_delta()
	bad_delta.set_gameId("delta-match-1")
	bad_delta.set_baseRevision(7)
	bad_delta.set_newRevision(8)
	var bad_rem = bad_delta.add_ops().new_cardRemove()
	bad_rem.set_side(GS.Types.DeltaSide.DELTA_SIDE_SELF)
	bad_rem.set_zone(GS.Types.DeltaZone.DELTA_ZONE_PLAY)
	bad_rem.set_cardId("nonexistent-card-id")
	sock.decode_proto_message(bad_env.to_bytes())
	ctx.expect(emitted_states.size() == 2 and sock._resync_in_flight and sock._last_revision == 7,
		"Delta apply invariant violation triggers RequestResync cleanly")
	sock.free()

	board.queue_free()
	await ctx.get_tree().process_frame

	# OMEN-CLIENT-UX-001: Collapsible In-Match Action Log (public events, zero hidden-zone leakage, zero HUD overlap).
	var BoardActionLog = preload("res://src/GameBoard/BoardActionLog.gd")
	var log_tracker = BoardActionLog.new()
	var s1 = ctx.populate_state(GS.ServerGameMessages.GameStateP.new())
	s1.get_player().set_health(30)
	s1.get_player().set_shield(2)
	s1.get_player().set_maxEnergy(2)
	s1.get_player().set_studiesLeft(1)
	s1.get_opponent().set_username("Rival")
	s1.get_opponent().set_health(30)
	s1.get_opponent().set_shield(3)
	s1.get_opponent().set_handSize(4)
	# Hidden opponent hand card — must NEVER leak into Action Log!
	var secret_hand_card = s1.get_opponent().add_hand()
	secret_hand_card.set_id("opp-secret-1")
	secret_hand_card.set_name("TopSecretOpponentCard")
	secret_hand_card.set_controller("opponent")
	var asset_before = s1.get_player().add_play()
	asset_before.set_id("aegis-1")
	asset_before.set_name("Sunspire Beacon")
	asset_before.add_types("Asset")
	asset_before.set_controller("player")
	log_tracker.record_snapshot(null, s1)
	ctx.expect(log_tracker.entries.size() == 1 and log_tracker.entries[0].text.contains("Turn 1"),
		"Action Log records initial Turn 1 entry")

	# Snapshot 2: Player studies (+1 Energy, +1 {R}), plays card onto Stack, asset transforms, opponent takes Shield+HP damage, secret hand changes.
	var s2 = GS.ServerGameMessages.GameStateP.new()
	s2.from_bytes(s1.to_bytes())
	s2.get_player().set_maxEnergy(3)
	s2.get_player().set_studiesLeft(0)
	var k_red = s2.get_player().add_knowledgePool()
	k_red.set_knowledge(GS.Types.Knowledge.RED)
	k_red.set_count(1)
	var stack_card = s2.add_stack()
	stack_card.set_id("spell-1")
	stack_card.set_name("Flame Strike")
	stack_card.add_types("Action")
	stack_card.set_controller("player")
	s2.get_player().get_play()[0].set_name("Sunspire Sentinel")
	s2.get_player().get_play()[0].clear_types()
	s2.get_player().get_play()[0].add_types("Unit")
	s2.get_opponent().set_shield(0)
	s2.get_opponent().set_health(27)
	# Mutate secret opponent hand contents to ensure zero leakage.
	var secret_hand_card2 = s2.get_opponent().add_hand()
	secret_hand_card2.set_id("opp-secret-2")
	secret_hand_card2.set_name("AnotherHiddenCard")
	secret_hand_card2.set_controller("opponent")
	var added_s2 = log_tracker.record_snapshot(s1, s2)
	var joined_s2 := ""
	for e in added_s2:
		joined_s2 += e.text + "\n"
	ctx.expect(joined_s2.contains("You studied") and joined_s2.contains("+1 Energy"),
		"Action Log records Study resource gain")
	ctx.expect(joined_s2.contains("You played Flame Strike"),
		"Action Log records cards played onto the Stack")
	ctx.expect(joined_s2.contains("Sunspire Beacon transformed into Sunspire Sentinel"),
		"Action Log records card Transforms in play")
	ctx.expect(joined_s2.contains("Rival took 3 damage") and joined_s2.contains("3 Shield absorbed"),
		"Action Log records combat/life damage and Shield absorption")
	ctx.expect(not joined_s2.contains("TopSecretOpponentCard") and not joined_s2.contains("AnotherHiddenCard"),
		"Action Log NEVER leaks hidden opponent hand card names")

	# Snapshot 3: Turn transitions to opponent, Flame Strike resolves into discard, opponent discards public card, Sunspire Sentinel is purged.
	var s3 = GS.ServerGameMessages.GameStateP.new()
	s3.from_bytes(s2.to_bytes())
	s3.set_turnPlayer("opponent")
	s3.clear_stack()
	var resolved_discard = s3.get_player().add_discardPile()
	resolved_discard.set_id("spell-1")
	resolved_discard.set_name("Flame Strike")
	resolved_discard.set_controller("player")
	s3.get_player().clear_play()
	var opp_disc = s3.get_opponent().add_discardPile()
	opp_disc.set_id("opp-disc-1")
	opp_disc.set_name("Cinder Militant")
	opp_disc.set_controller("opponent")
	var added_s3 = log_tracker.record_snapshot(s2, s3)
	var joined_s3 := ""
	for e in added_s3:
		joined_s3 += e.text + "\n"
	ctx.expect(joined_s3.contains("Turn 2") and joined_s3.contains("Rival's Turn"),
		"Action Log records turn transitions")
	ctx.expect(joined_s3.contains("Flame Strike resolved"),
		"Action Log records stack resolution")
	ctx.expect(joined_s3.contains("Rival discarded Cinder Militant"),
		"Action Log records public discard pile entries")
	ctx.expect(joined_s3.contains("Sunspire Sentinel was purged"),
		"Action Log records public purges from play")

	# Live GameBoard Action Log drawer toggle, unread counter, and zero-overlap geometry check.
	var prev_log_default := O.action_log_visible_by_default
	O.action_log_visible_by_default = false
	var log_board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	log_board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(log_board)
	await ctx.get_tree().process_frame
	log_board.initialize_game_state(s1)
	log_board.update_game_state(s2)
	await ctx.get_tree().process_frame
	var log_btn := log_board.find_child("ActionLogToggleButton", true, false) as Button
	var log_drawer := log_board.find_child("ActionLogDrawer", true, false) as PanelContainer
	ctx.expect(is_instance_valid(log_btn) and is_instance_valid(log_drawer),
		"GameBoard mounts ActionLogToggleButton and ActionLogDrawer")
	ctx.expect(not log_drawer.visible and log_btn.text.begins_with("LOG ("),
		"Collapsed Action Log starts hidden when default=false and shows unread count badge")
	log_board.set_action_log_open(true, false)
	await ctx.get_tree().process_frame
	ctx.expect(log_drawer.visible and log_btn.text == "LOG" and log_drawer.get_rendered_texts().size() >= 4,
		"Expanding Action Log displays recorded public entries and clears unread badge")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "action_log_open")
	var drawer_rect := log_drawer.get_global_rect()
	for protected_name in ["OpponentHandMask", "PlayerHand", "GamePhaseIndicator", "TurnDirectionIndicator", "OpponentInformationPanel", "PlayerInformationPanel"]:
		var node := log_board.find_child(protected_name, true, false) as Control
		if is_instance_valid(node):
			ctx.expect(not drawer_rect.intersects(node.get_global_rect()),
				"ActionLogDrawer does not overlap " + protected_name)
	log_board.queue_free()
	O.action_log_visible_by_default = prev_log_default
	await ctx.get_tree().process_frame
