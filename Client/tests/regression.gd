extends Node
## Run: godot --headless --path . res://tests/regression.tscn
## Requires the original game's assets. No backend or network connection is used.

class TestBoard:
	extends "res://src/GameBoard/GameBoard.gd"
	var match_initialized = false
	func _ready():
		pass
	func initialize_game_socket():
		match_initialized = true

class VisualTestBoard:
	extends TestBoard
	func _ready():
		_apply_reference_board_composition()
	func initialize_game_socket():
		super.initialize_game_socket()
		_find_board_node("LoadingPanel").hide()
		_find_board_node("AiVsAiResult").hide()

class TestDraft:
	extends "res://src/Draft/DraftDeckBuilder.gd"
	func _load_missing_card_data() -> void:
		pass

class CaptureSocket:
	extends "res://src/GameSocket.gd"
	var sent = []
	func send_message(message):
		sent.append(message.to_bytes())
		GS.is_waiting = true
		return OK

@onready var root = get_tree().root
var checks = 0
var _ui_checks_completed = false
var failures = []

func _ready():
	get_tree().create_timer(120.0, true, false, true).timeout.connect(_watchdog)
	call_deferred("run")

func _watchdog():
	printerr("OMEN_WATCHDOG")
	get_tree().quit(1)

func expect(condition, description):
	checks += 1
	if not condition:
		failures.append(description)
		printerr("FAIL: ", description)
		printerr("OMEN_ASSERT_LINE: ", checks)

func sample_card(protocol = null, cost = "2"):
	if protocol == null:
		protocol = GS.Types
	var card = protocol.CardP.new()
	card.set_id("sample")
	card.set_name("Sample")
	card.set_set("test")
	card.new_playable().set_cost(cost)
	card.add_types("Unit")
	card.set_controller("player")
	card.new_damagable().new_combat().set_health(3)
	return card

func populate_state(state):
	state.set_id("game")
	state.set_activePlayer("player")
	state.set_turnPlayer("player")
	state.set_phase(GS.Types.Phase.MAIN_BEFORE)
	state.new_player().set_id("player")
	state.new_opponent().set_id("opponent")
	return state

func write_deck(path, text):
	var file = FileAccess.open(path, FileAccess.WRITE)
	file.store_string(text)
	file.close()

func run():
	var suite = OS.get_cmdline_user_args()
	if not suite.is_empty():
		match suite[0]:
			"incremental_updates": await check_incremental_updates()
			"zone_movement": await check_zone_movement()
			"card_ui_controls":
				await check_card_ui_controls()
				expect(_ui_checks_completed, "Card UI regression sequence completed")
			"draft_builder": await check_draft_builder()
			_:
				get_tree().quit(1)
				return
		finish_suite()
		return
	O.smart_pass = false
	GS.playerId = "player"
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	root.add_child(menu)
	await get_tree().process_frame
	var menu_buttons = menu.get_node("VBoxContainer")
	expect(menu_buttons.size.distance_to(menu_buttons.get_combined_minimum_size()) <= 1.0,
		"Main-menu container wraps its buttons")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "menu")
	menu.queue_free()
	expect(load("res://assets/card-components/Icons/research.png") is Texture2D, "Research keyword icon imports as a texture")
	expect(load("res://assets/card-components/Icons/use.png") is Texture2D, "Use action icon imports as a texture")
	expect(load("res://assets/card-components/Icons/graft.png") is Texture2D
		and load("res://assets/card-components/Icons/harvest.png") is Texture2D,
		"Graft and Harvest keyword icons import")
	expect(load("res://assets/card-images/base/Assassin.png") is Texture2D, "Approved Assassin art imports as a texture")
	# A real server player snapshot includes field 16 (studiesLeft). Keep the
	# profile decoder in sync with Types.proto when regenerating message scripts.
	var new_game_bytes = PackedByteArray([0x12, 0x0A, 0x1A, 0x08, 0x42, 0x06, 0x0A, 0x01, 0x70, 0x80, 0x01, 0x01])
	var new_game = GS.ServerMessages.ServerMessage.new()
	expect(new_game.from_bytes(new_game_bytes) == GS.ServerMessages.PB_ERR.NO_ERRORS, "Profile response accepts the studied-card counter")
	expect(new_game.get_newGame().get_game().get_player().get_studiesLeft() == 1, "Profile response retains the studied-card counter")
	var nested_card = GS.ServerMessages.CardP.new()
	nested_card.set_id("nested")
	nested_card.new_playable().set_canPlay(true)
	nested_card.get_playable().set_cost("4")
	nested_card.new_studiable().set_canStudy(true)
	nested_card.new_damagable().new_combat().set_health(3)
	var decoded_card = GS.ServerGameMessages.CardP.new()
	expect(decoded_card.from_bytes(nested_card.to_bytes()) == GS.ServerGameMessages.PB_ERR.NO_ERRORS, "Card property messages survive cross-script serialization")
	expect(decoded_card.get_canPlay() and decoded_card.get_canStudy() and decoded_card.get_cost() == "4" and decoded_card.get_combat().get_health() == 3, "Card accessors read the typed property messages")
	var keyword_card = GS.ServerMessages.CardP.new()
	keyword_card.add_abilityKeywords("Graft")
	keyword_card.add_numberedKeywords().set_name("Adapt")
	keyword_card.get_numberedKeywords()[0].set_value(2)
	var decoded_keywords = GS.ServerGameMessages.CardP.new()
	expect(decoded_keywords.from_bytes(keyword_card.to_bytes()) == GS.ServerGameMessages.PB_ERR.NO_ERRORS
		and decoded_keywords.get_abilityKeywords() == ["Graft"]
		and decoded_keywords.get_numberedKeywords()[0].get_value() == 2,
		"Separated keyword fields survive a cross-script wire round trip")
	var block_state = populate_state(GS.ServerGameMessages.GameStateP.new())
	var evasive_blocker = sample_card(GS.ServerGameMessages)
	evasive_blocker.get_damagable().set_canBlock(true)
	block_state.get_player().get_play().append(evasive_blocker)
	GS.gameState = block_state
	expect(not GS.can_block(), "Auto-pass ignores blockers without a legal attacker target")
	evasive_blocker.get_combat().add_possibleBlockTargets("evasive-attacker")
	expect(GS.can_block(), "Auto-pass stops when a blocker has a legal attacker target")
	var socket = CaptureSocket.new()
	GS.gameSocket = socket
	socket.update_game_state.connect(func(state): GS.gameState = state)

	# Generated state classes must be accepted without a cross-script cast.
	var state = populate_state(GS.ServerMessages.GameStateP.new())
	state.get_player().get_hand().append(sample_card(GS.ServerMessages))
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(TestBoard)
	root.add_child(board)
	board.initialize_game_state(state)
	expect(GS.gameState == state, "Initial state retains its actual generated type")
	expect(board.match_initialized, "Initialisation opens the match connection")
	expect(board.find_child("PlayerHand").get_child_count() == 1, "Initial snapshot populates the hand")

	# Numeric and symbolic costs have a deterministic natural ordering.
	var two = sample_card(GS.Types, "2")
	var ten = sample_card(GS.Types, "10")
	var symbolic = sample_card(GS.Types, "X")
	expect(CS.compare_cost_name_cardP(two, ten), "Cost 2 sorts before cost 10")
	expect(not CS.compare_cost_name_cardP(ten, two), "Cost ordering is asymmetric")
	expect(CS.compare_cost_name_cardP(ten, symbolic), "Numeric cost sorts before X")
	expect(not CS.compare_cost_name_cardP(two, two), "Equal cards do not compare as less")

	# Displaying a stack must not mutate the snapshot's array order.
	var stack = board.find_child("Stack")
	var first = sample_card()
	first.set_id("first")
	var second = sample_card()
	second.set_id("second")
	var cards = [first, second]
	stack.populate(cards)
	expect(cards[0] == first and cards[1] == second, "Stack display leaves model order intact")
	expect(stack.get_child(0).name == "second", "Stack is displayed in reverse order")
	var old_view = stack.get_child(0)
	stack.clear()
	await get_tree().process_frame
	expect(not is_instance_valid(old_view), "Cleared card nodes are freed")

	# Exactly-full pages must not expose a trailing empty page.
	var collection = load("res://src/DeckBuilder/Collection.gd").new()
	GS.collection = []
	for i in range(32):
		GS.collection.append(two)
	collection.populate()
	expect(collection.max_page == 0 and collection.get_child_count() == 32, "32 cards fit exactly one page")
	GS.collection.append(ten)
	collection.populate()
	expect(collection.max_page == 1, "33 cards expose a second page")
	collection.page = 1
	collection.populate()
	expect(collection.get_child_count() == collection.card_count, "Last deck-builder page keeps normal grid slots")
	GS.collection.clear()
	collection.page = 5
	collection.populate()
	expect(collection.page == 0 and collection.max_page == 0, "Empty collection clamps the page")
	collection.free()
	var message_panel = PanelContainer.new()
	message_panel.name = "SelectionMessageArea"
	var message_label = Label.new()
	message_label.set_script(load("res://src/GameBoard/SelectionText.gd"))
	message_panel.add_child(message_label)
	root.add_child(message_panel)
	GS.connection_error = ""
	SS.selection_message = "Choose a target"
	await get_tree().process_frame
	expect(message_panel.visible, "Game message panel appears when it has text")
	SS.selection_message = ""
	await get_tree().process_frame
	expect(not message_panel.visible, "Empty game message panel is hidden")
	message_panel.queue_free()

	# The ability object belongs in Setup's third argument.
	var ability = GS.Types.TargetingAbility.new()
	ability.set_id("ability")
	ability.set_text("Choose a target.")
	var ability_view = GS.AbilityCardScene.instantiate()
	ability_view.setup(two, false, ability)
	expect(ability_view.get_child(0).targeting_ability == ability, "Ability view receives the selected ability")
	ability_view.free()
	var killer_ability = GS.Types.TargetingAbility.new()
	killer_ability.set_id("killer-ability")
	var cost_group = killer_ability.add_targets()
	cost_group.set_id("killer-cost")
	cost_group.set_minTargets(0)
	cost_group.set_maxTargets(0)
	var target_group = killer_ability.add_targets()
	target_group.set_id("killer-target")
	target_group.set_minTargets(1)
	target_group.set_maxTargets(1)
	target_group.add_possibleTargets("enemy-unit")
	SS.process_selections(killer_ability.get_targets(), two, socket.activate_card,
		SS.selection_type.ACTIVATE, killer_ability.get_id())
	var activation = GS.ClientGameMessages.ClientGameMessage.new()
	activation.from_bytes(socket.sent.back())
	expect(activation.get_activateCard().get_abilityId() == "killer-ability"
		and activation.get_activateCard().get_targets().size() == 1
		and activation.get_activateCard().get_targets()[0].get_targets() == ["enemy-unit"],
		"Killer activation sends its target after skipping the zero-target cost group")
	GS.is_waiting = false

	# Native drag end resets globals even when no destination accepted the card.
	var drag_view = GS.CardScene.instantiate()
	drag_view.setup(two)
	var internal = drag_view.find_child("InternalContainer")
	GS.dragged_card = internal
	GS.is_dragging = true
	internal._notification(Control.NOTIFICATION_DRAG_END)
	expect(not GS.is_dragging and GS.dragged_card == null, "Cancelled drag clears shared state")
	var drop = load("res://src/GameBoard/DropArea.gd").new()
	drop.name = "PlayContainer"
	expect(not drop._can_drop_data(Vector2.ZERO, 42), "Drop target rejects unrelated data")
	drop.free()
	drag_view.free()

	# The actual Godot signal accepts both normal and blocking-arrow flags.
	var signal_view = GS.CardScene.instantiate()
	var signal_card = signal_view.find_child("InternalContainer")
	var flags = []
	signal_card.draw_target_arrows.connect(func(block): flags.append(block))
	signal_card.draw_target_arrows.emit(false)
	signal_card.draw_target_arrows.emit(true)
	expect(flags == [false, true], "Target-arrow signals carry their block flag")
	signal_view.free()

	# Arrows follow controls after layout changes and do not intercept input.
	var source = Control.new()
	source.name = "source"
	source.size = Vector2(40, 60)
	board.add_child(source)
	var target = Control.new()
	target.name = "target"
	target.position = Vector2(200, 80)
	target.size = Vector2(60, 80)
	board.add_child(target)
	board.draw_arrow("source", "target", Color.WHITE, board.arrows)
	var arrow = board.arrows.back()
	board._sync_arrows([["source", "target"], ["source", "target"]], false)
	expect(board.arrows.size() == 1 and board.arrows[0] == arrow, "Arrow reconciliation deduplicates relationships and retains the existing node")
	var original_endpoint = arrow.get_node("Line").points[-1]
	target.position += Vector2(50, 20)
	board.update_arrow(arrow)
	expect(arrow.get_node("Line").points[-1] != original_endpoint and arrow.get_node("Head").position == arrow.get_node("Line").points[-1], "Arrow endpoint and head follow a moved target")
	expect(arrow.get_node("Head") is Polygon2D, "Arrow has a non-interactive arrowhead")
	var curve = arrow.get_node("Line").points
	expect(curve.size() > 2 and not curve[curve.size() / 2].is_equal_approx(curve[0].lerp(curve[-1], 0.5)), "Target arrow follows a curved path")
	expect(arrow.get_node("Glow") is Line2D and arrow.get_node("Shadow") is Line2D, "Arrow has layered glow and contrast")
	expect(arrow.get_node("Line").width_curve != null and arrow.get_node("Line").gradient != null, "Arrow stroke has taper and a colour gradient")
	expect(arrow.get_node("Line").points[0].is_equal_approx(board._card_center("source", source)) and arrow.get_node("Line").points[-1].is_equal_approx(board._card_center("target", target)), "Target arrow starts and ends at card centers")
	var short_arrow = load("res://src/GameBoard/TargetArrow.gd").new()
	root.add_child(short_arrow)
	short_arrow.set_endpoints(Vector2.ZERO, Vector2(10, 0))
	short_arrow.visible = true
	short_arrow.set_endpoints(Vector2.ZERO, Vector2(10, 0))
	expect(not short_arrow.visible, "Repeated short-arrow updates stay hidden")
	short_arrow.queue_free()
	board.remove_target_arrows()
	await get_tree().process_frame
	expect(not is_instance_valid(arrow), "Removed arrows are freed")
	source.queue_free()
	target.queue_free()

	# Discard displays clear when a new snapshot contains no discarded cards.
	state.get_player().get_discardPile().append(sample_card(GS.ServerMessages))
	board.update_game_state(state)
	expect(board.find_child("PlayerDiscard").get_child_count() == 1, "Discard displays its top card")
	state.get_player().get_discardPile().clear()
	board.update_game_state(state)
	expect(board.find_child("PlayerDiscard").get_child_count() == 0, "Empty discard clears the old top card")

	# The game-end method name must match the generated schema.
	var ended = []
	socket.game_ended.connect(func(win): ended.append(win))
	var end_message = GS.ServerGameMessages.ServerGameMessage.new()
	var end_payload = end_message.new_gameEnd()
	populate_state(end_payload.new_game())
	end_payload.set_win(true)
	socket.decode_proto_message(end_message.to_bytes())
	expect(ended == [true], "Game-end packet decodes without an accessor error")

	# An automatic selection must retain the request's message type before replying.
	var select_message = GS.ServerGameMessages.ServerGameMessage.new()
	var selection = select_message.new_selectFrom()
	populate_state(selection.new_game())
	selection.set_messageType(GS.Types.SelectFromType.PLAY)
	var requirement = selection.new_targets()
	requirement.set_id("choice")
	requirement.set_minTargets(1)
	requirement.set_maxTargets(1)
	requirement.add_possibleTargets("only-target")
	socket.decode_proto_message(select_message.to_bytes())
	var response = GS.ClientGameMessages.ClientGameMessage.new()
	response.from_bytes(socket.sent.back())
	expect(response.get_selectFromResponse().get_messageType() == GS.Types.SelectFromType.PLAY, "Auto-selection serializes the correct request type")
	expect(response.get_selectFromResponse().get_selected() == ["only-target"], "Auto-selection submits the sole valid target")

	# A deck search carries cards absent from the public state and keeps the choice open.
	var deck_choice = GS.ServerGameMessages.ServerGameMessage.new()
	var deck_prompt = deck_choice.new_selectFrom()
	populate_state(deck_prompt.new_game()).set_phase(GS.Types.Phase.ATTACK)
	deck_prompt.set_messageType(GS.Types.SelectFromType.LIST)
	var deck_targets = deck_prompt.new_targets()
	deck_targets.set_targetingZone(GS.Types.SelectFromType.LIST)
	deck_targets.set_targetMessage("Choose a unit from your deck.")
	deck_targets.set_minTargets(1)
	deck_targets.set_maxTargets(2)
	for id in ["deck-a", "deck-b", "deck-c"]:
		var entry = deck_prompt.add_candidates()
		entry.set_id(id)
		entry.set_name(id)
		entry.set_set("base")
		entry.add_types("Unit" if id != "deck-c" else "Spell")
		entry.set_controller("player")
		if id != "deck-c":
			deck_targets.add_possibleTargets(id)
	socket.decode_proto_message(deck_choice.to_bytes())
	expect(GS.popup_cards.size() == 3 and GS.popup_cards[2].get_id() == "deck-c", "Deck choices display hidden candidates")
	expect(SS.selection_targets == ["deck-a", "deck-b"], "Invalid deck choices remain unselectable")
	await get_tree().process_frame
	await get_tree().process_frame
	var deck_modal = board.find_child("Popup", true, false)
	expect(deck_modal.visible and deck_modal.find_child("Cards", true, false).get_child_count() == 3, "Deck candidates render in the card modal")
	var invalid_view = deck_modal.find_child("Cards", true, false).get_child(2).find_child("InternalContainer")
	expect(invalid_view.modulate == SS.INVALID_TARGET_MODULATE, "Invalid deck candidates appear dimmed")
	var backdrop = InputEventMouseButton.new()
	backdrop.button_index = MOUSE_BUTTON_LEFT
	backdrop.pressed = true
	deck_modal._on_gui_input(backdrop)
	expect(GS.popup_cards.size() == 3 and SS.select_from_type == GS.Types.SelectFromType.LIST, "Backdrop cannot dismiss a server choice")
	var choice_escape = InputEventKey.new()
	choice_escape.keycode = KEY_ESCAPE
	choice_escape.pressed = true
	board.find_child("MainContainer", true, false)._input(choice_escape)
	expect(GS.popup_cards.size() == 3 and SS.select_from_type == GS.Types.SelectFromType.LIST, "Escape cannot dismiss a server choice")
	SS.selected_single = ["deck-b"]
	var submit_choice = load("res://src/GameBoard/Buttons.gd").new()
	submit_choice.name = "Submit"
	submit_choice._on_pressed()
	submit_choice.free()
	response.from_bytes(socket.sent.back())
	expect(response.get_selectFromResponse().get_messageType() == GS.Types.SelectFromType.LIST and response.get_selectFromResponse().get_selected() == ["deck-b"], "Deck choice submits during the attack phase")
	expect(GS.popup_cards.is_empty(), "Submitting a deck choice closes its modal")

	var reveal_message = GS.ServerGameMessages.ServerGameMessage.new()
	var reveal = reveal_message.new_revealCards()
	populate_state(reveal.new_game())
	reveal.set_messageP("A unit was revealed.")
	reveal.add_cards().set_name("Revealed unit")
	socket.decode_proto_message(reveal_message.to_bytes())
	expect(GS.popup_cards.size() == 1 and GS.popup_cards[0].get_name() == "Revealed unit" and GS.popup_message == "A unit was revealed.", "Reveal message displays its card")
	GS.clear_popup()

	# Every declared but unfinished decision type is handled explicitly, without passing.
	var requests = []
	socket.decision_requested.connect(func(kind, _request): requests.append(kind))
	for kind in ["orderCards", "selectXValue", "assignDamage", "selectKnowledge", "pickCard"]:
		var message = GS.ServerGameMessages.ServerGameMessage.new()
		var payload = message.call("new_" + kind)
		if payload.has_method("new_game"):
			populate_state(payload.new_game())
		socket.decode_proto_message(message.to_bytes())
		expect(GS.pending_decision == kind and GS.is_waiting, "Unfinished decision blocks accidental pass: " + kind)
	expect(requests.size() == 5, "All remaining protocol variants emit an explicit decision request")
	GS.pending_decision = ""
	GS.connection_error = ""
	SS.clear_selection_data()

	# Parsing is atomic and rejects malformed, missing and over-limit deck entries.
	var path = "user://regression.deck"
	write_deck(path, "Example\n2;test.Sample\n\n")
	var parsed = CS.read_deck_file(path)
	expect(not parsed.has("error") and parsed.lines == ["2;test.Sample"], "Valid deck parses with blank lines")
	for text in ["", "Example\nbroken\n", "Example\n0;test.Sample\n", "Example\n4;test.Sample\n", "Example\n2;test.Sample\n2;test.Sample\n"]:
		write_deck(path, text)
		expect(CS.read_deck_file(path).has("error"), "Malformed deck is rejected: " + text.replace("\n", "/"))
	expect(CS.read_deck_file("user://does-not-exist.deck").has("error"), "Missing deck is reported safely")
	var deck_button = load("res://src/DeckBuilder/Buttons.gd").new()
	GS.collection = [two]
	GS.decklist = [ten]
	GS.deck_name = "Original"
	write_deck(path, "Replacement\n1;missing.Unknown\n")
	deck_button._on_file_dialog_file_selected(path)
	expect(GS.deck_name == "Original" and GS.decklist == [ten], "Unknown cards leave the existing deck unchanged")
	write_deck(path, "Loaded\n2;test.Sample\n")
	deck_button._on_file_dialog_file_selected(path)
	expect(GS.deck_name == "Loaded" and GS.decklist.size() == 2, "Valid deck replaces the edited deck")
	GS.deck_name = "regression-saved"
	deck_button.save()
	parsed = CS.read_deck_file("user://regression-saved.deck")
	expect(not parsed.has("error") and parsed.lines == ["2;test.Sample"], "Deck save/load round trip preserves counts")
	deck_button.free()
	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	DirAccess.remove_absolute(ProjectSettings.globalize_path("user://regression-saved.deck"))

	# Repeated updates reuse a finite number of cost-symbol nodes.
	var cost_view = GS.CardScene.instantiate()
	var cost_area = cost_view.find_child("CostArea")
	var knowledge = GS.Types.KnowledgeGroup.new()
	knowledge.set_knowledge(GS.Types.Knowledge.BLUE)
	knowledge.set_count(1)
	cost_area.update("2", [knowledge])
	var child_count = cost_area.get_child_count()
	cost_area.update("", [knowledge])
	expect(cost_area.get_child_count() == child_count, "Cost refresh does not accumulate old symbols")
	expect(not cost_area.find_child("CostBG").visible, "Clearing a cost hides its previous value")
	cost_view.free()

	# Delayed smart-pass checks must respect newer state and ongoing targeting.
	GS.gameState = state
	GS.is_waiting = false
	GS.pending_decision = ""
	GS.connection_error = ""
	GS.popup_cards.clear()
	SS.clear_selection_data()
	O.smart_pass = true
	var prior_messages = socket.sent.size()
	board.check_smart_pass_deferred(state, board._state_revision)
	board._state_revision += 1
	await get_tree().create_timer(0.25).timeout
	expect(socket.sent.size() == prior_messages, "Stale smart-pass timer cannot send an action")
	SS.selection_targets = ["pending-target"]
	board.check_smart_pass_deferred(state, board._state_revision)
	await get_tree().create_timer(0.25).timeout
	expect(socket.sent.size() == prior_messages, "Smart pass waits for target selection")
	SS.clear_selection_data()
	board.check_smart_pass_deferred(state, board._state_revision)
	await get_tree().create_timer(0.95).timeout
	expect(socket.sent.size() == prior_messages + 1, "Valid smart pass sends after a non-blocking delay")
	O.smart_pass = false

	# An unbounded target list is not the same as a zero-target requirement.
	var unbounded = GS.Types.Targeting.new()
	unbounded.set_id("unbounded")
	unbounded.set_minTargets(1)
	unbounded.set_maxTargets(-1)
	unbounded.add_possibleTargets("a")
	unbounded.add_possibleTargets("b")
	var completions = []
	SS.process_selections([unbounded], two, func(id): completions.append(id), SS.selection_type.PLAY)
	expect(SS.is_selecting() and completions.is_empty(), "Unbounded selection waits for user input")
	SS.selected_single = ["a"]
	SS.submit_selection()
	expect(completions == [two.get_id()], "Unbounded selection completes after submission")
	SS.clear_selection_data()

	print("OMEN_PHASE: socket_transport")
	check_integration_endpoint()
	await check_socket_transport()
	await check_profile_draft_transport()

	# No connected backend is needed to safely close either WebSocket wrapper.
	var profile = Websocket.new()
	profile.close()
	profile.free()
	var match_socket = GameSocket.new()
	match_socket.close()
	match_socket.free()
	expect(true, "Godot 4 socket lifecycle methods complete without errors")

	board.queue_free()
	await get_tree().process_frame
	await get_tree().process_frame
	finish_suite()

func finish_suite():
	print("OMEN_PHASE: teardown")
	GS.close_connections()
	SFX.reset_match()
	print("Regression checks: ", checks, "; failures: ", failures.size())
	print("OMEN_PHASE: shutdown_requested")
	get_tree().quit(0 if failures.is_empty() else 1)

func check_socket_transport():
	# Real binary WebSocket exchange against an ephemeral local peer, not the backend.
	var listener = TCPServer.new()
	var error = listener.listen(0, "127.0.0.1")
	expect(error == OK, "Loopback server can listen")
	if error != OK:
		return
	var client = GameSocket.new()
	var received = []
	client.update_game_state.connect(func(state): received.append(state))
	error = client._client.connect_to_url("ws://127.0.0.1:%d/test" % listener.get_local_port())
	client._polling = error == OK
	var remote = null
	for i in range(100):
		if remote == null and listener.is_connection_available():
			remote = WebSocketPeer.new()
			remote.accept_stream(listener.take_connection())
		if remote != null:
			remote.poll()
		client._process(0)
		if client._client.get_ready_state() == WebSocketPeer.STATE_OPEN and remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN:
			break
		await get_tree().create_timer(0.002).timeout
	var opened = client._client.get_ready_state() == WebSocketPeer.STATE_OPEN
	expect(opened, "Godot WebSocket handshake completes")
	if opened:
		client.keep()
		for i in range(100):
			remote.poll()
			client._process(0)
			if remote.get_available_packet_count() > 0:
				break
			await get_tree().create_timer(0.002).timeout
		var got_packet = remote.get_available_packet_count() > 0
		expect(got_packet, "GameSocket sends a binary action")
		if got_packet:
			var response = GS.ClientGameMessages.ClientGameMessage.new()
			response.from_bytes(remote.get_packet())
			expect(response.has_keep() and not remote.was_string_packet(), "Binary action preserves protobuf payload")
		var update = GS.ServerGameMessages.ServerGameMessage.new()
		populate_state(update.new_updateGameStateP().new_game())
		remote.send(update.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
		for i in range(100):
			remote.poll()
			client._process(0)
			if not received.is_empty():
				break
			await get_tree().create_timer(0.002).timeout
		expect(received.size() == 1 and not GS.is_waiting, "GameSocket polls and decodes a real binary snapshot")
	client.close()
	client.free()
	if remote != null:
		remote.close()
	listener.stop()

func check_incremental_updates():
	O.smart_pass = false
	GS.is_waiting = false
	GS.playerId = "player"
	SS.clear_selection_data()
	var state = populate_state(GS.ServerMessages.GameStateP.new())
	var player = state.get_player()
	var first = sample_card(GS.ServerMessages)
	first.set_id("hand-first")
	var first_knowledge = first.get_playable().add_knowledgeCost()
	first_knowledge.set_knowledge(GS.Types.Knowledge.BLUE)
	first_knowledge.set_count(1)
	var second = sample_card(GS.ServerMessages)
	second.set_id("hand-second")
	player.get_hand().append_array([first, second])
	var unit = sample_card(GS.ServerMessages)
	unit.set_id("unit")
	player.get_play().append(unit)
	state.get_opponent().set_handSize(2)
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(TestBoard)
	root.add_child(board)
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
	expect(absf(unit_view.custom_minimum_size.y - O.screen_size.y * O.square_card_height) < 2.0,
		"Battlefield units use the square asset height")
	var changes = []
	hand.child_entered_tree.connect(func(_node): changes.append("added"))
	hand.child_exiting_tree.connect(func(_node): changes.append("removed"))

	# A freshly decoded but equal snapshot must not recreate or redraw any card.
	var equal_state = GS.ServerGameMessages.GameStateP.new()
	equal_state.from_bytes(state.to_bytes())
	GS.gameState = equal_state # Decoder may already have replaced GS before the callback.
	board.update_game_state(equal_state)
	expect(changes.is_empty(), "Equal snapshot does not modify the hand scene tree")
	expect(hand.get_child(0) == first_view and hand.get_child(1) == second_view, "Equal snapshots preserve card identities")
	expect(first_internal.card == equal_state.get_player().get_hand()[0], "Equal snapshot refreshes the backing data reference")
	expect(first_internal.find_child("CostArea").children[0] == first_symbol, "Equal snapshot preserves cost-symbol nodes")
	expect(first_internal.find_child("CardImage").get_theme_stylebox("panel") == first_art, "Equal snapshot does not rerender unchanged cards")

	# Changes outside card zones update their labels without touching card content.
	equal_state.get_player().set_health(17)
	equal_state.get_player().set_energy(4)
	equal_state.get_player().set_maxEnergy(6)
	equal_state.get_player().set_deckSize(31)
	var pool = equal_state.get_player().add_knowledgePool()
	pool.set_knowledge(GS.Types.Knowledge.BLUE)
	pool.set_count(2)
	board.update_game_state(equal_state)
	expect(changes.is_empty() and hand.get_child(0) == first_view, "Player-stat changes do not rebuild the hand")
	expect(first_internal.find_child("CostArea").children[0] == first_symbol, "Player-stat changes do not redraw card contents")
	expect(board.find_child("PlayerEnergyDisplay").find_child("EnergyLabel").text == "4/6", "Energy display updates on changed values")
	expect(board.find_child("PlayerEnergyDisplay").find_child("HealthLabel").text == "17", "Health display updates on changed values")
	expect(board.find_child("PlayerDeckSize").text == "31", "Deck-size label updates independently")
	expect(board.find_child("PlayerKnowledgeDisplay").find_child("BLabel").text == "2", "Knowledge pool updates independently")
	expect(not board.find_child("PlayerKnowledgeDisplay").is_processing(), "Snapshot-driven knowledge pool does not poll each frame")
	var clock_presentation = preload("res://src/GameBoard/BoardPlayerPresentation.gd")
	expect(clock_presentation.remaining_clock(5000, 1200, true) == 3800 and clock_presentation.remaining_clock(5000, 1200, false) == 5000, "Clock presentation deducts elapsed time only from the active player")
	expect(clock_presentation.remaining_clock(500, 1200, true) == 0, "Clock presentation clamps expired time to zero")

	# Mutating the exact same protobuf instance still compares against cached bytes.
	var current_first = equal_state.get_player().get_hand()[0]
	current_first.get_combat().set_health(7)
	current_first.get_combat().set_shield(2)
	board.update_game_state(equal_state)
	expect(hand.get_child(0) == first_view and changes.is_empty(), "Changed card updates in place")
	expect(first_internal.find_child("Health").text == "7", "Changed card health is refreshed")
	expect(first_internal.find_child("Shield").visible and first_internal.find_child("Shield").text == "2", "Reused card restores a previously hidden shield")
	expect(second_internal.find_child("CardImage").get_theme_stylebox("panel") == second_art, "Changing one card does not rerender its neighbour")
	expect(board.find_child("PlayerUnitArea").get_child(0) == unit_view, "Changing a hand card preserves other zones")

	# Reordering keeps existing nodes and connects each signal exactly once.
	equal_state.get_player().get_hand().reverse()
	board.update_game_state(equal_state)
	expect(hand.get_child(0) == second_view and hand.get_child(1) == first_view, "Hand reorder moves existing nodes")
	expect(changes.is_empty(), "Reordering causes no card creation or removal")
	expect(first_internal.draw_target_arrows.get_connections().size() == 1, "Reused cards have one arrow-signal connection")

	# Hidden cards use stable positional identities as their count changes.
	var opponent_hand = board.find_child("OpponentHand")
	var hidden_first = opponent_hand.get_child(0)
	var hidden_second = opponent_hand.get_child(1)
	equal_state.get_opponent().set_handSize(3)
	board.update_game_state(equal_state)
	expect(opponent_hand.get_child_count() == 3 and opponent_hand.get_child(0) == hidden_first and opponent_hand.get_child(1) == hidden_second, "Growing a hidden hand preserves existing backs")
	equal_state.get_opponent().set_handSize(1)
	board.update_game_state(equal_state)
	expect(opponent_hand.get_child_count() == 1 and opponent_hand.get_child(0) == hidden_first, "Shrinking a hidden hand removes only excess backs")

	# Unchanged hover arrows persist through unrelated and equal snapshots.
	var current_second = equal_state.get_player().get_hand()[0]
	current_second.add_targets("opponent")
	board.update_game_state(equal_state)
	second_internal._on_mouse_entered()
	var hover_arrow = board.arrows.back()
	equal_state.get_player().set_health(16)
	board.update_game_state(equal_state)
	expect(second_internal.hover and board.arrows[0] == hover_arrow, "Unrelated updates preserve hover and its arrow")

	# Removal affects only the missing card and safely cancels its active drag.
	GS.dragged_card = first_internal
	GS.is_dragging = true
	equal_state.get_player().get_hand().pop_back()
	board.update_game_state(equal_state)
	expect(hand.get_child_count() == 1 and hand.get_child(0) == second_view, "Removal preserves the other hand cards")
	expect(not GS.is_dragging and GS.dragged_card == null, "Removing a dragged card clears dragging")
	await get_tree().process_frame
	expect(not is_instance_valid(first_view), "Removed incremental view is freed")

	# Card additions leave surviving nodes untouched.
	var added = sample_card(GS.ServerGameMessages)
	added.set_id("new-hand-card")
	equal_state.get_player().get_hand().append(added)
	board.update_game_state(equal_state)
	expect(hand.get_child_count() == 2 and hand.get_child(0) == second_view, "Addition creates only the new card")

	# Server-confirmed block arrows also keep identity until the relationship changes.
	equal_state.set_phase(GS.Types.Phase.BLOCK_PLAY)
	var attacker = sample_card(GS.ServerGameMessages)
	attacker.set_id("attacker")
	equal_state.get_opponent().get_play().append(attacker)
	equal_state.get_player().get_play()[0].get_combat().set_blockedAttacker("attacker")
	board.update_game_state(equal_state)
	var block_arrow = board.block_arrows[0]
	board.update_game_state(equal_state)
	expect(board.block_arrows[0] == block_arrow, "Equal block assignments preserve their arrow")
	equal_state.get_player().get_play()[0].get_combat().set_blockedAttacker("")
	board.update_game_state(equal_state)
	expect(board.block_arrows.is_empty() and board.arrows[0] == hover_arrow, "Removing a block leaves the hover arrow intact")

	# Leaving a local selection cycle clears flags on nodes that are now reused.
	var unit_internal = unit_view.find_child("InternalContainer")
	var attacker_internal = board.find_child("OpponentUnitArea").get_child(0).find_child("InternalContainer")
	equal_state.set_phase(GS.Types.Phase.BLOCK)
	SS.selected["unit"] = [unit_internal, attacker_internal]
	GS.block_arrow_targets["unit"] = ["unit", "attacker"]
	board.update_game_state(equal_state)
	expect(unit_internal.blocking and attacker_internal.blocked, "Incremental updates preserve pending local block selections")
	SS.clear_selection_data()
	equal_state.set_phase(GS.Types.Phase.MAIN_AFTER)
	board.update_game_state(equal_state)
	expect(not unit_internal.blocking and not attacker_internal.blocked, "Completed block selection clears stale flags")

	# Clearing a pool hides only the removed knowledge indicators.
	equal_state.get_player().get_knowledgePool().clear()
	board.update_game_state(equal_state)
	expect(not board.find_child("PlayerKnowledgeDisplay").find_child("BContainer").visible, "Removed knowledge groups are hidden")
	board.queue_free()
	await get_tree().process_frame
	await get_tree().process_frame

func check_zone_movement():
	O.smart_pass = false
	GS.playerId = "player"
	var state = populate_state(GS.ServerMessages.GameStateP.new())
	var moving = sample_card(GS.ServerMessages)
	moving.set_id("moving")
	var untouched = sample_card(GS.ServerMessages)
	untouched.set_id("untouched")
	state.get_player().get_hand().append_array([moving, untouched])
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(TestBoard)
	board.card_move_duration = 0.20
	root.add_child(board)
	board.initialize_game_state(state)
	await get_tree().process_frame
	await get_tree().process_frame
	expect(not is_instance_valid(board._card_movement), "Initial snapshot does not animate the initial deal")
	var hand = board.find_child("PlayerHand")
	var source = hand.get_child(0)
	var stable_view = hand.get_child(1)
	var origin = board._screen_card_rect(source)
	expect(origin.size.x > 0 and origin.size.y > 0, "Animation captures a laid-out source rectangle")
	moving.get_combat().set_health(5)
	board.update_game_state(state)
	expect(not is_instance_valid(board._card_movement), "In-place stat changes do not start a movement")

	state.get_player().get_hand().erase(moving)
	state.get_stack().append(moving)
	board.update_game_state(state)
	var animation = board._card_movement
	expect(is_instance_valid(animation) and animation.motions.has("moving"), "Hand-to-stack move starts an animation")
	var first_motion = animation.motions.moving
	var ghost = first_motion.ghost
	var destination = board.find_child("Stack").get_child(0)
	expect(animation.screen_rect(ghost).position.is_equal_approx(origin.position), "Moving copy begins at the old screen position")
	expect(animation.screen_rect(ghost).size.is_equal_approx(origin.size), "Moving copy begins at the old card size")
	expect(destination.visible and destination.modulate.a == 0, "Destination reserves its slot without drawing a duplicate")
	expect(ghost.mouse_filter == Control.MOUSE_FILTER_IGNORE and ghost.find_child("InternalContainer").mouse_filter == Control.MOUSE_FILTER_IGNORE, "Moving copy ignores mouse input")
	expect(destination.find_child("InternalContainer").mouse_filter == Control.MOUSE_FILTER_IGNORE, "Invisible destination cannot receive clicks")
	expect(hand.get_child(0) == stable_view and stable_view.modulate.a == 1, "Unchanged neighbours remain visible and keep identity")

	expect(first_motion.progress == 0.0 and first_motion.tween.is_running(), "Card movement starts an active tween at the source")
	var equal_state = GS.ServerGameMessages.GameStateP.new()
	equal_state.from_bytes(state.to_bytes())
	board.update_game_state(equal_state)
	expect(animation.motions.moving.ghost == ghost, "Equal snapshot does not restart the current movement")
	state = equal_state
	moving = state.get_stack()[0]
	moving.get_combat().set_health(8)
	board.update_game_state(state)
	expect(animation.motions.moving.ghost == ghost and ghost.find_child("Health").text == "8", "Changed card data refreshes the moving copy without restarting it")

	# Retarget before the first flight completes; start from the visible ghost.
	var interrupted_rect = animation.screen_rect(ghost)
	state.get_stack().clear()
	state.get_player().get_play().append(moving)
	board.update_game_state(state)
	var second_motion = animation.motions.moving
	var square_destination = board.find_child("PlayerUnitArea").get_child(0)
	expect(second_motion.ghost != ghost, "Consecutive zone changes replace the old presentation copy")
	expect(second_motion.origin.position.is_equal_approx(interrupted_rect.position) and second_motion.origin.size.is_equal_approx(interrupted_rect.size), "Interrupted movement resumes from its current visible rectangle")
	expect(ghost.is_queued_for_deletion(), "Interrupted movement releases its old copy")
	expect(square_destination.modulate.a == 0, "Square destination waits for the moving copy")
	var current_ghost = second_motion.ghost
	await get_tree().create_timer(0.30).timeout
	expect(animation.motions.is_empty(), "Completed tween removes its bookkeeping entry")
	expect(square_destination.modulate.a == 1 and square_destination.visible, "Completion restores destination visibility")
	expect(square_destination.find_child("InternalContainer").mouse_filter != Control.MOUSE_FILTER_IGNORE, "Completion restores destination mouse handling")
	expect(not square_destination.find_child("AbilityPanel").visible, "Square battlefield cards keep their text panel hidden")
	expect(not is_instance_valid(current_ghost), "Completed moving copy is freed")
	expect(board.find_child("PlayerUnitArea").get_child(0) == square_destination, "Animation does not replace the destination view")
	var resting_position = square_destination.position
	moving.set_depleted(true)
	board.update_game_state(state)
	expect(absf(square_destination.rotation_degrees - 15.0) < 0.1
		and not square_destination.find_child("DepletePanel").visible,
		"Depleted units rotate without a dimming overlay")
	moving.set_depleted(false)
	board.update_game_state(state)
	expect(absf(square_destination.rotation_degrees) < 0.1, "Ready units return upright")
	var square_internal = square_destination.find_child("InternalContainer")
	square_internal.hover = true
	square_internal._hover_lift.update(0.2, true)
	moving.get_combat().set_attackTarget("opponent")
	board.update_game_state(state)
	expect(not square_internal.hover and square_destination.position.is_equal_approx(resting_position), "Attacking resets a raised unit to its battlefield slot")
	moving.get_combat().set_attackTarget("")
	board.update_game_state(state)
	expect(square_destination.position.is_equal_approx(resting_position), "Unit remains in its slot after combat")
	var impact_calls: Array = []
	var flash_calls: Array = []
	var presentation = preload("res://src/GameBoard/BoardDamagePresentation.gd")
	presentation.collision("missing", "moving", func(id): return square_destination if id == "moving" else null,
		func(view): flash_calls.append(view), func(view, target, travel): impact_calls.append([view, target, travel]))
	expect(impact_calls.is_empty() and flash_calls.is_empty(), "Collision presentation ignores missing views")
	presentation.impact("moving", square_destination, func(_id): return square_destination,
		func(view, target, travel): impact_calls.append([view, target, travel]))
	expect(impact_calls.size() == 1 and is_equal_approx(float(impact_calls[0][2]), 0.9), "Impact presentation preserves player travel factor")
	var damage_sounds: Array[StringName] = []
	SFX.effect_played.connect(func(effect: StringName):
		if effect == &"damage":
			damage_sounds.append(effect))
	moving.get_combat().set_health(4)
	board.update_game_state(state)
	await get_tree().process_frame
	expect(square_destination.self_modulate.r > square_destination.self_modulate.g, "Combat damage flashes the unit")
	expect(not damage_sounds.is_empty(), "Damage animation plays its sound effect")
	var combat_attacker = sample_card(GS.ServerGameMessages)
	combat_attacker.set_id("combat-attacker")
	combat_attacker.get_combat().set_attackTarget("player")
	state.get_opponent().get_play().append(combat_attacker)
	moving.get_combat().set_blockedAttacker("combat-attacker")
	board.update_game_state(state)
	moving.get_combat().set_health(3)
	combat_attacker.get_combat().set_health(2)
	board.update_game_state(state)
	await get_tree().process_frame
	expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).size() == 1,
		"Combat damage starts one impact at a time")
	await get_tree().create_timer(0.48).timeout
	expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).size() == 1,
		"The second combat card animates after the first")
	await get_tree().create_timer(0.48).timeout
	expect(animation._overlay.get_children().filter(func(child): return child.name.begins_with("ImpactCard_")).is_empty(),
		"Sequential combat impact copies finish and are freed")
	state.get_opponent().get_play().clear()
	moving.get_combat().set_blockedAttacker("")
	board.update_game_state(state)

	# A card removed by a newer snapshot cancels its movement safely.
	state.get_player().get_play().clear()
	state.get_player().get_discardPile().append(moving)
	board.update_game_state(state)
	expect(animation.motions.has("moving"), "Battlefield-to-discard move is animated")
	var discarded_ghost = animation.motions.moving.ghost
	state.get_player().get_discardPile().clear()
	board.update_game_state(state)
	expect(not animation.motions.has("moving"), "Removing a destination cancels its movement")
	await get_tree().process_frame
	expect(not is_instance_valid(discarded_ghost), "Cancelled moving copy is freed")

	# A duration of zero is an explicit reduced-motion option.
	board.card_move_duration = 0.0
	state.get_player().get_hand().append(moving)
	board.update_game_state(state)
	await get_tree().process_frame
	state.get_player().get_hand().erase(moving)
	state.get_stack().append(moving)
	board.update_game_state(state)
	expect(animation.motions.is_empty() and board.find_child("Stack").get_child(0).modulate.a == 1, "Zero duration performs an immediate visible move")

	# Scene exit during a live flight cancels tweens and releases their copies.
	board.card_move_duration = 0.20
	await get_tree().process_frame
	state.get_stack().clear()
	state.get_player().get_play().append(moving)
	board.update_game_state(state)
	var exit_ghost = animation.motions.moving.ghost
	board.queue_free()
	await get_tree().process_frame
	await get_tree().process_frame
	expect(not is_instance_valid(animation) and not is_instance_valid(exit_ghost), "Scene exit releases the animation layer and moving cards")

func check_card_ui_controls():
	expect(CursorTheme.registered_shapes.size() == (0 if DisplayServer.get_name() == "headless" else 6), "Native cursor registration covers all six shapes on graphical displays")
	for shape in CursorTheme.CURSORS:
		var entry: Array = CursorTheme.CURSORS[shape]
		var texture := load(entry[0]) as Texture2D
		var dimensions: Vector2 = texture.get_size() if texture != null else Vector2.ZERO
		var hotspot: Vector2 = entry[1]
		expect(dimensions.x <= 48 and dimensions.y <= 48 and Rect2(Vector2.ZERO, dimensions).has_point(hotspot), "Cursor texture dimensions and hotspot are valid")
	expect(CursorTheme.card_shape(true, false, false, true, true, false, false) == Control.CURSOR_CROSS and CursorTheme.card_shape(true, false, false, true, false, false, false) == Control.CURSOR_FORBIDDEN, "Target cursor distinguishes legal and illegal targets")
	expect(CursorTheme.card_shape(true, false, false, false, false, true, false) == Control.CURSOR_CAN_DROP and CursorTheme.card_shape(true, false, false, false, false, false, true) == Control.CURSOR_POINTING_HAND, "Card cursor distinguishes draggable and activatable cards")
	expect(CursorTheme.card_shape(true, true, false, false, false, true, true) == Control.CURSOR_ARROW and CursorTheme.card_shape(true, false, true, false, false, true, true) == Control.CURSOR_ARROW, "Display-only and waiting cards retain default cursor")
	O.smart_pass = false
	GS.playerId = "player"
	GS.is_waiting = false
	var state = populate_state(GS.ServerMessages.GameStateP.new())
	var data = sample_card(GS.ServerMessages)
	data.set_id("hover-drag")
	data.get_playable().set_canPlay(true)
	var blue = data.get_playable().add_knowledgeCost()
	blue.set_knowledge(GS.Types.Knowledge.BLUE)
	blue.set_count(3)
	var red = data.get_playable().add_knowledgeCost()
	red.set_knowledge(GS.Types.Knowledge.RED)
	red.set_count(1)
	state.get_player().get_hand().append(data)
	var neighbour_data = sample_card(GS.ServerMessages)
	neighbour_data.set_id("neighbour")
	state.get_player().get_hand().append(neighbour_data)
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(VisualTestBoard if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty() else TestBoard)
	root.add_child(board)
	board.initialize_game_state(state)
	await get_tree().process_frame
	await get_tree().process_frame
	# Composition reparents scene nodes, which may lose their scene owner.
	var hand = board.find_child("PlayerHand", true, false)
	if hand == null or hand.get_child_count() != 2:
		expect(false, "Board contains the two fixture hand cards")
		board.queue_free()
		return
	var view = hand.get_child(0)
	var internal = view.find_child("InternalContainer")
	var neighbour = hand.get_child(1)
	var slot_position = view.global_position
	var neighbour_position = neighbour.global_position
	var rest_position = internal.global_position
	var cost = view.find_child("CostBG")
	expect(cost.texture.resource_path == "res://assets/card-components/Icons/EssenceCost/2.png", "Numeric cost uses the matching texture")
	expect(view.find_child("Cost") == null, "Full card has no overlay cost label")
	print("OMEN_PHASE: card_ui_icons")
	var icon_scale = clampf(view.find_child("CardImage").size.x / 200.0, 0.55, 1.5)
	expect(view.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Unit/") and view.find_child("NameSlot").size.y > 0,
		"Unit nameplate identifies type and occupies the scaled header")
	expect(absf(view.find_child("NameSlot").custom_minimum_size.y - cost.custom_minimum_size.y) <= 1.0 and cost.custom_minimum_size.y > 0, "Essence and nameplate reserve the same header height")
	var cost_area = view.find_child("CostArea")
	expect(cost_area.children.size() == 4, "Knowledge counts expand into individual icons")
	for i in range(4):
		var icon = cost_area.children[i]
		var knowledge_size = 28.0 * icon_scale
		expect(icon.size.distance_to(Vector2.ONE * knowledge_size) <= 2.0
			and icon.position.distance_to(Vector2(-icon_scale, i * knowledge_size * 0.5)) <= 2.0,
			"Knowledge icons scale with the card and retain half overlap")
	expect(cost_area.get_node("KnowledgeStack").custom_minimum_size.distance_to(
		Vector2(28.0 * icon_scale, 70.0 * icon_scale)) <= 2.0,
		"Knowledge stack reserves its scaled overlapped height")
	expect(cost_area.alignment == BoxContainer.ALIGNMENT_BEGIN, "Knowledge stack is aligned at the top")

	expect(view.is_visible_in_tree() and neighbour.is_visible_in_tree(), "Both hand cards are visible in the scene tree")
	if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
		expect(not board.find_child("LoadingPanel", true, false).visible, "Graphical board is not obscured by loading overlay")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "board_hand")
	print("OMEN_PHASE: card_ui_hover")
	internal.mouse_exited.disconnect(internal._on_mouse_exited)
	internal._on_mouse_entered()
	await get_tree().create_timer(0.4).timeout
	expect(is_equal_approx(internal._hover_lift.amount, 16.0), "Hovered card settles at a 16-pixel lift")
	var hover_delta = internal.global_position - rest_position
	expect(is_equal_approx(hover_delta.length(), 16.0) and hover_delta.y < 0, "Hover lifts the rotated visual card upwards")
	expect(view.global_position == slot_position and neighbour.global_position == neighbour_position, "Hover preserves hand slots and neighbours")
	expect(internal.is_set_as_top_level(), "Raised card can draw outside scroll clipping")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "card_hover")
	data.get_combat().set_health(8)
	board.update_game_state(state)
	expect(hand.get_child(0) == view and internal.hover, "Incremental updates preserve the hovered card")
	internal.hover = false
	await get_tree().create_timer(0.4).timeout
	await get_tree().process_frame
	expect(not internal.is_set_as_top_level() and internal.global_position.is_equal_approx(rest_position), "Hover exit restores the normal card layout")
	internal.mouse_exited.connect(internal._on_mouse_exited)

	# Exercise native drag-end notification, without calling _get_drag_data outside GUI input.
	print("OMEN_PHASE: card_ui_drag")
	var preview = internal._build_drag_preview()
	expect(preview.get_child_count() == 1 and preview.get_child(0).find_child("InternalContainer").display, "Drag preview contains the production display card")
	GS.is_dragging = true
	GS.dragged_card = internal
	internal._hide_drag_source()
	# Place the synthetic drag pointer inside the viewport for meaningful evidence.
	if not OS.get_environment("OMEN_EVIDENCE_DIR").is_empty():
		get_viewport().warp_mouse(get_viewport().get_visible_rect().size * Vector2(0.4, 0.65))
	internal.force_drag(internal, preview)
	expect(get_viewport().gui_is_dragging(), "Native viewport enters drag state with custom cursor theme installed")
	expect(view.modulate.a == 0 and view.visible, "Active hand drag hides drawing while retaining its slot")
	expect(hand.get_child_count() == 2 and neighbour.global_position == neighbour_position, "Dragging leaves the original hand layout intact")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "card_drag")
	get_viewport().gui_cancel_drag()
	await get_tree().process_frame
	expect(not GS.is_dragging and GS.dragged_card == null and view.modulate.a == 1, "Native drag cancellation restores the original card")
	expect(not get_viewport().gui_is_dragging() and internal.mouse_default_cursor_shape == Control.CURSOR_CAN_DROP, "Native drag cancellation restores draggable card cursor state")
	GS.is_dragging = true
	GS.dragged_card = internal
	internal._hide_drag_source()
	GS.clear_drag()
	expect(view.modulate.a == 1 and not GS.is_dragging, "Completed-drop cleanup restores the source card")

	for value in ["0", "X", ""]:
		data.get_playable().set_cost(value)
		board.update_game_state(state)
		if value.is_empty():
			expect(not cost.visible and cost.texture == null, "Empty cost clears the previous number image")
		else:
			expect(cost.visible and cost.texture.resource_path == "res://assets/card-components/Icons/EssenceCost/" + value + ".png", "Zero and symbolic costs use their matching images")

	print("OMEN_PHASE: card_ui_collection")
	var collection = GS.CollectionCardScene.instantiate()
	collection.setup(data)
	add_child(collection)
	collection.size = Vector2(180, 250)
	await get_tree().process_frame
	expect(collection.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Unit/") and collection.find_child("NameSlot").size.y > 0,
		"Collection nameplate identifies type in the scaled header")
	var collection_cost = collection.find_child("CostBG")
	expect(absf(collection.find_child("NameSlot").custom_minimum_size.y - collection_cost.custom_minimum_size.y) <= 1.0 and collection_cost.custom_minimum_size.y > 0, "Collection essence and nameplate reserve the same header height")
	GS.decklist.clear()
	var collection_click = InputEventMouseButton.new()
	collection_click.button_index = MOUSE_BUTTON_LEFT
	collection_click.pressed = true
	collection.find_child("InternalContainer").gui_input.emit(collection_click)
	expect(GS.decklist.size() == 1, "Clicking an inherited collection card adds it to the deck")
	GS.decklist.clear()
	collection.queue_free()
	GS.show_card_preview(data, false, true)
	var square_preview = GS.bigger_popup
	expect(square_preview.layer > 100 and square_preview.find_child("AbilityPanel", true, false).visible,
		"Square-card preview shows full card text above game modals")
	GS.close_bigger_popup()
	SS.clear_selection_data()
	GS.popup_discard_pile = true
	GS.popup_cards = [data]
	await get_tree().process_frame
	var popup = board.find_child("Popup", true, false)
	expect(popup._dialog.size.x > get_viewport().get_visible_rect().size.x * 0.8,
		"Discard dialog uses most of the available width")
	var background_click = InputEventMouseButton.new()
	background_click.button_index = MOUSE_BUTTON_LEFT
	background_click.pressed = true
	popup.gui_input.emit(background_click)
	expect(GS.popup_cards.is_empty(), "Discard dialog closes on backdrop click")
	GS.popup_discard_pile = true
	GS.popup_cards = [data]
	SS.selection_id = "discard-target"
	await get_tree().process_frame
	popup.gui_input.emit(background_click)
	expect(GS.popup_cards.is_empty() and SS.selection_id.is_empty(),
		"Backdrop click also cancels discard targeting")
	GS.popup_discard_pile = true
	GS.popup_cards = [data]
	await get_tree().process_frame
	var escape = InputEventKey.new()
	escape.keycode = KEY_ESCAPE
	escape.pressed = true
	board.find_child("MainContainer", true, false)._input(escape)
	expect(GS.popup_cards.is_empty(), "Discard dialog closes with Escape")
	print("OMEN_PHASE: card_ui_badges")
	var research_card = sample_card()
	research_card.set_Zone("Hand")
	var research_keyword = research_card.add_numberedKeywords()
	research_keyword.set_name("Research")
	research_keyword.set_value(2)
	research_card.new_studiable().set_studied(true)
	var research_view = GS.CardScene.instantiate()
	research_view.setup(research_card)
	add_child(research_view)
	await get_tree().process_frame
	var research_badge = research_view.find_child("ResearchHandBadge", true, false)
	expect(research_badge != null and research_badge.position.y < 0
		and research_badge.get_node_or_null("ResearchValue") != null,
		"Research and its value sit above the hand-card border")
	expect(research_view.find_child("StudiedHandBadge", true, false) != null,
		"Studied cards have a badge above the hand-card border")
	research_view.queue_free()
	var printed_card = sample_card()
	printed_card.set_name("Sentry")
	expect(CS.stat_color(printed_card, "attack", 2).g > CS.stat_color(printed_card, "attack", 2).r
		and CS.stat_color(printed_card, "health", 1) == Color.WHITE
		and CS.stat_color(printed_card, "shield", 0).r > CS.stat_color(printed_card, "shield", 0).g,
		"Stats use green above, white at, and red below printed values")
	var empty_shield_view = GS.CardScene.instantiate()
	empty_shield_view.setup(printed_card)
	var empty_shield_label = empty_shield_view.find_child("Shield", true, false)
	expect(empty_shield_view.find_child("ShieldContainer", true, false).visible
		and empty_shield_label.text == "0"
		and empty_shield_label.label_settings.font_color.r > empty_shield_label.label_settings.font_color.g,
		"A depleted printed Shield remains visible as a red zero")
	empty_shield_view.queue_free()
	var spell_card = sample_card()
	spell_card.get_types().clear()
	spell_card.add_types("Spell")
	spell_card.add_subtypes("Ritual")
	var spell_view = GS.CardScene.instantiate()
	spell_view.setup(spell_card)
	expect(spell_view.find_child("Artwork").texture.resource_path.ends_with("/Ritual.png") and spell_view.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Spell/"),
		"Ritual spells use subtype placeholder and Spell nameplate")
	spell_card.get_subtypes().clear()
	spell_card.add_subtypes("Cantrip")
	spell_view.setup(spell_card)
	expect(spell_view.find_child("Artwork").texture.resource_path.ends_with("/Cantrip.png") and spell_view.find_child("Nameplate").texture.resource_path.contains("/Nameplates/Spell/"),
		"Cantrips use subtype placeholder and Spell nameplate")
	add_child(spell_view)
	expect(not spell_view.find_child("Stats", true, false).visible,
		"Non-Unit cards hide their combat icon and stat fields")
	spell_view.queue_free()
	print("OMEN_PHASE: card_ui_text")
	var text_card = GS.CardScene.instantiate()
	text_card.setup(sample_card())
	add_child(text_card)
	text_card.custom_minimum_size = Vector2(350, 490)
	text_card.size = Vector2(350, 490)
	var text_panel = text_card.find_child("AbilityPanel")
	var text_label = text_card.find_child("Ability")
	text_label.set_text_custom("Deal 2 damage.", "Sample")
	for i in range(16):
		await get_tree().process_frame
	expect(text_panel.get_theme_stylebox("panel").texture.resource_path.ends_with("card_text_ivory.png"), "Brief card text uses the narrow parchment")
	text_label.set_text_custom("When this enters play, choose a unit. Deal 2 damage to it. If it dies this turn, gain 1 energy and draw a card.", "Sample")
	for i in range(20):
		await get_tree().process_frame
	expect(text_panel.get_theme_stylebox("panel").texture.resource_path.ends_with("card_text_antique.png"), "Long card text uses the tall parchment")
	text_card.custom_minimum_size = Vector2(160, 224)
	text_card.size = Vector2(160, 224)
	for i in range(24):
		await get_tree().process_frame
	expect(text_label.get_content_height() <= text_label.size.y - 2.0, "Card text refits after the card shrinks")
	expect(text_label.get_theme_color("default_color") == Color.BLACK, "Card text is black on parchment")
	text_label.set_text_custom("Deal 2 damage.", "Sample")
	for i in range(16):
		await get_tree().process_frame
	expect(text_panel.get_theme_stylebox("panel").texture.resource_path.ends_with("card_text_ivory.png"), "A shortened description restores the narrow parchment")
	text_card.queue_free()
	board.queue_free()
	for i in range(6):
		await get_tree().process_frame
	_ui_checks_completed = true

func check_draft_builder():
	GS.draft_id = "draft-test"
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	for i in range(20):
		GS.draft_pool_decklist.append("2;base.Card%d" % i)
	var screen = load("res://src/Draft/DraftDeckBuilder.tscn").instantiate()
	screen.set_script(TestDraft)
	root.add_child(screen)
	expect(screen._deck_size() == 40 and not screen.submit_button.disabled, "Completed draft starts with a playable 40-card deck")
	var original_row: HBoxContainer = screen._deck_rows["base.Card0"]
	screen._change_quantity("base.Card0", 10)
	expect(screen._deck_size() == 40, "Draft quantity cannot exceed drafted copies")
	screen._change_quantity("base.Card0", -10)
	expect(screen._deck_size() == 38, "Draft quantity cannot become negative")
	expect(screen._deck_rows["base.Card0"] == original_row and screen.deck_list.get_child_count() == 20, "Draft quantity changes reuse rows without duplicate nodes")
	expect(original_row.get_child(1).disabled and not original_row.get_child(2).disabled and original_row.get_child(0).text.begins_with("0/2"), "Reused draft row updates quantity and button states")
	screen._change_quantity("base.Card0", 2)
	expect(screen._deck_size() == 40, "Draft quantity restores original total")
	for i in range(12):
		screen._change_quantity("base.Card%d" % i, -1)
	expect(screen._deck_size() == 28 and screen.submit_button.disabled, "Draft builder disables play below 30 cards")
	screen._change_quantity("base.Card0", 1)
	screen._change_quantity("base.Card1", 1)
	expect(screen._deck_size() == 30 and not screen.submit_button.disabled, "Draft builder enables play at 30 cards")
	await preload("res://tests/VisualEvidence.gd").capture(get_tree(), "draft")
	screen.queue_free()
	await get_tree().process_frame

func check_profile_draft_transport():
	var transport = preload("res://src/GlobalScripts/SocketTransport.gd")
	var unopened := WebSocketPeer.new()
	expect(transport.send_bytes(unopened, PackedByteArray([1])) == ERR_UNAVAILABLE, "Shared transport rejects sends on unopened peers")
	var drained: Array = []
	transport.drain(unopened, func(packet): drained.append(packet))
	expect(drained.is_empty(), "Shared transport does not dispatch absent packets")
	expect(not transport.begin_close(unopened, "fixture") and unopened.get_ready_state() == WebSocketPeer.STATE_CLOSED, "Shared close is safe for an already closed peer")
	transport.discard_packets(unopened)
	expect(unopened.get_available_packet_count() == 0, "Detached packet discard handles an empty peer")
	for kind in ["profile", "draft"]:
		var listener = TCPServer.new()
		var error = listener.listen(0, "127.0.0.1")
		expect(error == OK, "Endpoint fixture listens locally")
		if error != OK:
			continue
		var client = Websocket.new() if kind == "profile" else DraftSocket.new()
		var failures_seen = []
		client.connection_failed.connect(func(reason): failures_seen.append(reason))
		var received = []
		if kind == "profile":
			client.got_login_response.connect(func(): received.append("login"))
		else:
			client.pick_requested.connect(func(_state, _cards, _message): received.append("offer"))
		error = client._client.connect_to_url("ws://127.0.0.1:%d/test" % listener.get_local_port())
		client._polling = error == OK
		var remote = null
		for i in range(100):
			if remote == null and listener.is_connection_available():
				remote = WebSocketPeer.new()
				remote.accept_stream(listener.take_connection())
			if remote != null:
				remote.poll()
			client._process(0)
			if remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN and client._client.get_ready_state() == WebSocketPeer.STATE_OPEN:
				break
			await get_tree().create_timer(0.002).timeout
		var opened = remote != null and remote.get_ready_state() == WebSocketPeer.STATE_OPEN and client._client.get_ready_state() == WebSocketPeer.STATE_OPEN
		expect(opened, "Endpoint handshake completes")
		if opened:
			if kind == "profile":
				var response = GS.ServerMessages.ServerMessage.new()
				var login = response.new_loginResponse()
				login.set_gameId("fixture-game")
				login.set_playerId("fixture-player")
				remote.send(response.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
			else:
				var response = GS.ServerGameMessages.ServerGameMessage.new()
				var offer = response.new_pickCard()
				offer.new_draft()
				offer.add_candidates().set_id("fixture-card")
				remote.send(response.to_bytes(), WebSocketPeer.WRITE_MODE_BINARY)
			for i in range(100):
				remote.poll()
				client._process(0)
				if not received.is_empty():
					break
				await get_tree().create_timer(0.002).timeout
			expect(received.size() == 1, "Endpoint decodes binary response")
			if kind == "profile":
				expect(GS.playerId == "fixture-player" and GS.gameId == "fixture-game", "Profile login updates session")
			else:
				expect(client.pick_card("stale") == ERR_INVALID_PARAMETER, "Draft rejects stale candidate")
				expect(client.pick_card("fixture-card") == OK, "Draft accepts offered candidate")
				expect(client.pick_card("fixture-card") == ERR_INVALID_PARAMETER, "Draft rejects duplicate pick")
			remote.close(1001, "fixture shutdown")
			for i in range(100):
				remote.poll()
				client._process(0)
				if not client._polling:
					break
				await get_tree().create_timer(0.002).timeout
			expect(not client._polling and failures_seen.size() == 1, "Unexpected endpoint closure signals once")
		client.close()
		client._process(0)
		expect(not client._polling, "Explicit close stops polling")
		client.free()
		if remote != null:
			remote.close()
		listener.stop()
	GS.playerId = "player"
	GS.is_waiting = false
	GS.connection_error = ""

func check_integration_endpoint():
	var existed = OS.has_environment("OMEN_TEST_PORT")
	var previous = OS.get_environment("OMEN_TEST_PORT")
	OS.set_environment("OMEN_TEST_PORT", "18080")
	expect(GS.get_server_base() == "ws://127.0.0.1:18080", "Integration endpoint is loopback only")
	for invalid in ["", "remote.example", "0", "65536"]:
		OS.set_environment("OMEN_TEST_PORT", invalid)
		expect(GS.get_server_base() == "ws://127.0.0.1:0", "Invalid integration endpoint cannot fall back to production")
	if existed:
		OS.set_environment("OMEN_TEST_PORT", previous)
	else:
		OS.unset_environment("OMEN_TEST_PORT")
