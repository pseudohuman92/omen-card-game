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
var _touch_checks_completed = false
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
			"touch_controls":
				await check_touch_controls()
				expect(_touch_checks_completed, "Touch controls regression sequence completed")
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
	expect(load(CS.text_icons["{Use}"]) is Texture2D, "Use action text icon imports as a texture")
	for badge_path in [CS.DEPLOYING_ICON_PATH, CS.STUDIED_ICON_PATH, CS.KEYWORD_ICON_DIR + "cannot_play.png"]:
		var badge_tex = load(badge_path)
		expect(badge_tex is Texture2D and badge_tex.get_width() == 512 and badge_tex.get_height() == 512,
			"Status badge icon %s imports as a 512x512 Texture2D" % badge_path.get_file())
	var preview_script = preload("res://src/Cards/CardPreview.gd")
	expect(CS.KEYWORD_ICON_ORDER.size() == 23
		and not CS.KEYWORD_ICON_ORDER.has("Research")
		and not CS.KEYWORD_ICON_ORDER.has("Graft"),
		"Keyword icon order covers the 23 approved keywords and excludes retired Research and Graft")
	for keyword_name in CS.KEYWORD_ICON_ORDER:
		var kw_tex = load(CS.KEYWORD_ICON_DIR + keyword_name.to_snake_case() + ".png")
		expect(kw_tex is Texture2D and kw_tex.get_width() == 512 and kw_tex.get_height() == 512,
			"Keyword icon %s imports as a 512x512 square Texture2D" % keyword_name)
		expect(preview_script.DESCRIPTIONS.has(keyword_name) and not str(preview_script.DESCRIPTIONS[keyword_name]).is_empty(),
			"CardPreview carries reminder description for %s" % keyword_name)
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
	await load("res://tests/suite_incremental_updates.gd").run(self)

func check_zone_movement():
	await load("res://tests/suite_zone_movement.gd").run(self)

func check_card_ui_controls():
	var related_helper = preload("res://src/Cards/RelatedCardPreview.gd")
	var bat = related_helper.to_card(related_helper.TOKENS["token.Bat"])
	expect(bat.get_name() == "Bat" and bat.get_combat().get_health() == 1, "Related token preview uses printed stats")
	var source = sample_card()
	source.set_name("Vampireling")
	source.set_set("base")
	var related = related_helper.related(source, [])
	expect(related.size() == 1 and related[0].card.get_name() == "Bat", "Named created token resolves for preview")
	GS.show_card_preview(sample_card())
	var modal = GS.bigger_popup
	expect(is_instance_valid(modal), "Right-click preview creates a modal")
	var release := InputEventMouseButton.new()
	release.button_index = MOUSE_BUTTON_RIGHT
	release.pressed = false
	modal._input(release)
	expect(GS.bigger_popup == modal, "Right release leaves preview open")
	var click := InputEventMouseButton.new()
	click.button_index = MOUSE_BUTTON_LEFT
	click.position = modal._preview_card.get_global_rect().get_center()
	click.pressed = true
	modal._input(click)
	click.pressed = false
	modal._input(click)
	expect(GS.bigger_popup == modal, "Clicking preview content keeps modal open")
	click.position = Vector2(1, 1)
	click.pressed = true
	modal._input(click)
	click.pressed = false
	modal._input(click)
	expect(GS.bigger_popup == null, "Background click dismisses modal")
	await get_tree().process_frame
	await load("res://tests/suite_card_ui_controls.gd").run(self)

func check_draft_builder():
	await load("res://tests/suite_draft_builder.gd").run(self)

func check_touch_controls():
	await load("res://tests/suite_touch_controls.gd").run(self)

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
	OS.unset_environment("OMEN_TEST_PORT")
	expect(GS.get_server_base() == "wss://omen.atalaymertileri.com", "Production endpoint uses TLS wss")
	OS.set_environment("OMEN_TEST_PORT", "18080")
	expect(GS.get_server_base() == "ws://127.0.0.1:18080", "Integration endpoint is loopback only")
	for invalid in ["", "remote.example", "0", "65536"]:
		OS.set_environment("OMEN_TEST_PORT", invalid)
		expect(GS.get_server_base() == "ws://127.0.0.1:0", "Invalid integration endpoint cannot fall back to production")
	if existed:
		OS.set_environment("OMEN_TEST_PORT", previous)
	else:
		OS.unset_environment("OMEN_TEST_PORT")
