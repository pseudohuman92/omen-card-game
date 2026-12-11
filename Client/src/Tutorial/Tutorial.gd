extends Control

# Guided match simulation built on the real GameBoard scene. LESSONS describes
# prompts, targets, and scripted effects; this controller keeps the teaching
# state and emits protobuf-shaped snapshots for the normal board renderer.

const MAIN_THEME = preload("res://src/Themes/MainTheme.tres")
const TITLE_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")
const ARROW_OVERLAY = preload("res://src/Tutorial/TutorialArrowOverlay.gd")
const GAME_BOARD_SCENE = preload("res://src/GameBoard/GameBoard.tscn")
const PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_elevated.tres")
const INSET_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const PRIMARY_BUTTON_NORMAL = preload("res://assets/ui/kit/styles/ui_btn_primary_normal.tres")
const PRIMARY_BUTTON_HOVER = preload("res://assets/ui/kit/styles/ui_btn_primary_hover.tres")
const PRIMARY_BUTTON_PRESSED = preload("res://assets/ui/kit/styles/ui_btn_primary_pressed.tres")
const PRIMARY_BUTTON_DISABLED = preload("res://assets/ui/kit/styles/ui_btn_primary_disabled.tres")
const SECONDARY_BUTTON_NORMAL = preload("res://assets/ui/kit/styles/ui_btn_secondary_normal.tres")
const SECONDARY_BUTTON_HOVER = preload("res://assets/ui/kit/styles/ui_btn_secondary_hover.tres")
const SECONDARY_BUTTON_PRESSED = preload("res://assets/ui/kit/styles/ui_btn_secondary_pressed.tres")
const SECONDARY_BUTTON_DISABLED = preload("res://assets/ui/kit/styles/ui_btn_secondary_disabled.tres")
const BUTTON_FOCUS = preload("res://assets/ui/kit/styles/ui_btn_focus_ring.tres")
const NUMBERED_KEYWORDS = ["Regenerate", "Adapt"]

const INK := Color("#121619")
const PANEL := Color("#1B2024")
const PANEL_LIGHT := Color("#242B30")
const PAPER := Color("#EDEBE5")
const MUTED := Color("#A9AAA5")
const BRASS := Color("#C8A24B")
const RED := Color("#B8443E")
const GREEN := Color("#84C497")
const BLUE := Color("#7CC0E4")

const CARD_LIBRARY := {
	# Real base-set card names/art with compact local rule data for scripted steps.
	"field_notes": {
		"name": "Tactical Briefing", "type": "TOME", "cost": 0, "knowledge": "",
		"text": "Study: Gain {R}{R}.",
		"art": "res://assets/card-images/base/Tactical Briefing.png", "attack": 0, "health": 0
	},
	"rooftop_scout": {
		"name": "Sentry", "type": "UNIT", "cost": 1, "knowledge": "YELLOW",
		"text": "", "keywords": ["Vigilance"], "shield": 1,
		"art": "res://assets/card-images/base/Sentry.png", "attack": 1, "health": 1
	},
	"field_recruit": {
		"name": "Stormtrooper", "type": "UNIT", "cost": 1, "knowledge": "RED",
		"text": "When {~} dies, deal 1 damage to your opponent.", "triggering": true,
		"keywords": ["Blitz"], "art": "res://assets/card-images/base/Stormtrooper.png", "attack": 1, "health": 1
	},
	"rook_guard": {
		"name": "Fortress", "type": "UNIT", "cost": 5, "knowledge": "YELLOW+YELLOW+YELLOW",
		"text": "{Use}: Target ally unit gains Shield 2.", "keywords": ["Defender"], "shield": 5,
		"art": "res://assets/card-images/base/Fortress.png", "attack": 0, "health": 5
	},
	"raider": {
		"name": "Blitz Robbers", "type": "UNIT", "cost": 1, "knowledge": "RED+RED",
		"text": "Fast\nWhen {~} deals attack damage to a player, draw a card.",
		"keywords": ["Blitz"], "art": "res://assets/card-images/base/Blitz Robbers.png", "attack": 1, "health": 1
	},
	"ember_bolt": {
		"name": "Explosive Shot", "type": "SPELL", "cost": 1, "knowledge": "RED",
		"text": "Deal 2 damage to any enemy.\n{R}{R}{R} - Deal 3 damage instead.",
		"art": "res://assets/card-images/base/Explosive Shot.png", "attack": 0, "health": 0
	},
	"ash_warden": {
		"name": "Prefire", "type": "ASSET", "cost": 2, "knowledge": "RED",
		"text": "Whenever you play an {R} card, deal 1 damage to your opponent.", "triggering": true,
		"art": "res://assets/card-images/base/Prefire.png", "attack": 0, "health": 0
	},
	"duelist": {
		"name": "Sentry", "type": "UNIT", "cost": 1, "knowledge": "YELLOW",
		"text": "", "keywords": ["Vigilance"], "shield": 1,
		"art": "res://assets/card-images/base/Sentry.png", "attack": 1, "health": 1
	},
	"bulwark": {
		"name": "Stormtrooper", "type": "UNIT", "cost": 1, "knowledge": "RED",
		"text": "When {~} dies, deal 1 damage to your opponent.", "triggering": true,
		"keywords": ["Blitz"], "art": "res://assets/card-images/base/Stormtrooper.png", "attack": 1, "health": 1
	},
	"rally": {
		"name": "Protective Field", "type": "SPELL", "cost": 1, "knowledge": "YELLOW",
		"text": "Target ally unit gains shield 1 until end of turn.\n{Y}{Y} - Gains shield 1 instead.",
		"art": "res://assets/card-images/base/Protective Field.png", "attack": 0, "health": 0
	},
	"finisher": {
		"name": "Bloodrunner", "type": "UNIT", "cost": 1, "knowledge": "RED+PURPLE",
		"text": "When Bloodrunner dies, deal 1 damage to your opponent.", "triggering": true,
		"keywords": ["Blitz"], "art": "res://assets/card-images/base/Bloodrunner.png", "attack": 2, "health": 1
	},
}

const LESSONS := [
	# Chapters continue one match; each step names an expected UI target and
	# effect so the player can learn the board before complex combat choices.
	{
		"nav": "BOARD BASICS", "title": "Read the board at a glance", "setup": {"player_hand": ["rooftop_scout"], "opponent_hand": 3, "opponent_health": 8},
		"steps": [
			{"target": "opponent_info", "prompt": "Start with the opponent's status.", "body": "This panel shows the rival's health, essence, and knowledge. Bring their health to zero to win.", "hint": "Click the opponent's information panel.", "effect": "explain", "success": "Health is the match goal: protect yours and reduce theirs."},
			{"target": "opponent_hand", "prompt": "The opponent's hand is hidden.", "body": "You can see how many cards the rival holds, but their card faces stay private. Your own hand is visible at the bottom.", "hint": "Click a card back in the opponent's hand.", "effect": "explain", "success": "Hidden information keeps both players making decisions with incomplete knowledge."},
			{"target": "opponent_deck", "prompt": "Track the rival's deck and discard pile.", "body": "Deck and discard counts are public. Opponent cards in hand stay hidden, while their discarded cards are open information.", "hint": "Click the opponent deck counter.", "effect": "explain", "success": "You can track how many cards remain in the rival's deck."},
			{"target": "opponent_discard", "prompt": "The opponent's discard pile is public too.", "body": "Cards that resolve or leave play may end up here. Check the visible top card and count when planning around the rival's options.", "hint": "Click the opponent discard counter.", "effect": "explain", "success": "Discard piles can reveal which answers have already been used."},
			{"target": "opponent_zone", "prompt": "This is the opponent's battlefield.", "body": "Their units and assets appear on their side of the combat line. You can inspect public cards and follow their combat arrows.", "hint": "Click the opponent's battlefield area.", "effect": "explain", "success": "Cards above the divider belong to the opponent."},
			{"target": "player_zone", "prompt": "Your battlefield is below the center seam.", "body": "Units and assets you control stay here. Units can attack or block when the current phase and their card text allow it.", "hint": "Click your battlefield area.", "effect": "explain", "success": "The center seam separates the two sides of combat."},
			{"target": "player_info", "prompt": "Check your resources before acting.", "body": "Essence pays the numeric cost. Knowledge icons are separate requirements. The panel also shows your health.", "hint": "Click your information panel.", "effect": "explain", "success": "Plan around both the essence number and the knowledge symbols."},
			{"target": "player_deck", "prompt": "Cards drawn leave your deck.", "body": "The deck count changes as you draw. Hover over the deck to see how many cards remain.", "hint": "Click your deck.", "effect": "explain", "success": "You can track how many cards remain to draw."},
			{"target": "player_discard", "prompt": "Your discard pile keeps used cards visible.", "body": "Resolved spells and defeated units commonly go here. Their top card and total count help you track what has happened.", "hint": "Click your discard counter.", "effect": "explain", "success": "You now know the main places cards move during a match."},
			{"target": "player_hand_area", "prompt": "Your hand is where decisions begin.", "body": "Select a card to inspect it. Depending on its type, you may play it, study it, or keep it for a later turn.", "hint": "Click Sentry in your hand.", "effect": "explain", "success": "Board tour complete. Next, study a real card from the base set."}
		]
	},
	{
		"nav": "STUDY A CARD", "title": "Study to build your resources", "setup": {"player_hand": ["field_notes"]},
		"bridge": "Tactical Briefing is drawn into your hand. Keep playing in this same match.",
		"steps": [
			{"target": "card:field_notes", "prompt": "Choose Tactical Briefing to study.", "body": "Studying is a slow action in a main phase. Tactical Briefing is a Tome that offers two red knowledge.", "hint": "Select Tactical Briefing in your hand.", "effect": "select_card", "card_id": "field_notes", "success": "The Tome is selected. Drag it to the study area."},
			{"target": "player_info", "prompt": "Study Tactical Briefing.", "body": "Its printed study effect gives two red knowledge. Tomes leave your hand when studied; studied playable cards stay in hand.", "hint": "Drag Tactical Briefing onto your information panel.", "effect": "study_card", "success": "You gained two red knowledge and the Tome left your hand."},
			{"target": "card:rooftop_scout", "prompt": "Read Sentry's costs and abilities.", "body": "Sentry costs one essence and one yellow knowledge. Its shield and Vigilance keyword are shown on the card.", "hint": "Select Sentry in your hand.", "effect": "explain", "card_id": "rooftop_scout", "success": "Card images and printed details come from the real base set card."}
		]
	},
	{
		"nav": "PLAY A CARD", "title": "Play a unit to the battlefield", "setup": {"player_hand": ["field_recruit"]},
		"bridge": "A new turn begins. Stormtrooper is drawn and your essence refills.",
		"steps": [
			{"target": "card:field_recruit", "prompt": "Select Stormtrooper.", "body": "Stormtrooper costs one essence and one red knowledge. You have enough of both, so this play is legal.", "hint": "Select Stormtrooper in your hand.", "effect": "select_card", "card_id": "field_recruit", "success": "Card selected. Play it from your hand."},
			{"target": "play_zone", "prompt": "Play the selected unit.", "body": "Playing a unit spends its cost and moves it from your hand to your battlefield. Blitz lets Stormtrooper attack immediately.", "hint": "Drag Stormtrooper from your hand onto the central play area.", "effect": "play_unit", "success": "Stormtrooper is in play as a 1/1 unit with Blitz."},
			{"target": "unit:field_recruit", "prompt": "Inspect Stormtrooper.", "body": "The number left of the sword is attack; the number left of the health icon is health.", "hint": "Click Stormtrooper on your battlefield.", "effect": "explain", "success": "You have played a real card and can read its stats and keyword on the board."}
		]
	},
	{
		"nav": "ATTACK", "title": "Declare attackers and deal damage", "setup": {"player_units": ["field_recruit"]},
		"bridge": "Another turn begins. Stormtrooper is ready to attack.",
		"steps": [
			{"target": "unit:field_recruit", "prompt": "Choose Stormtrooper to attack.", "body": "Only units allowed to attack in the current phase are selectable. Blitz lets this Stormtrooper attack right away.", "hint": "Select Stormtrooper on your battlefield.", "effect": "select_attacker", "card_id": "field_recruit", "success": "Attacker selected. Confirm the attack to send it at the opponent."},
			{"target": "submit_button", "prompt": "Declare the attack.", "body": "With no blocker in this exercise, Stormtrooper deals its 1 attack directly to the opponent.", "hint": "Press DECLARE ATTACK on the board.", "effect": "attack_opponent", "success": "The attack dealt 1 damage. Follow the health total on the rival's panel."},
			{"target": "opponent_info", "prompt": "Check the result of combat.", "body": "Unblocked attackers can damage the defending player. A blocker would have changed this exchange.", "hint": "Click the opponent's updated health panel.", "effect": "explain", "success": "Attackers are chosen by the attacking player; blockers are chosen by the defender."}
		]
	},
	{
		"nav": "BLOCK", "title": "Block to protect your health", "setup": {"opponent_units": ["raider"], "player_units": ["rook_guard"], "attacking_unit": "raider"},
		"bridge": "The rival attacks with Blitz Robbers. Fortress is ready to block.",
		"steps": [
			{"target": "unit:rook_guard", "prompt": "Choose Fortress as your blocker.", "body": "Blitz Robbers is attacking. Select Fortress; its Defender keyword allows it to block.", "hint": "Select Fortress on your battlefield.", "effect": "select_blocker", "card_id": "rook_guard", "success": "Blocker selected. Now choose which attacker it will stop."},
			{"target": "unit:raider", "prompt": "Assign Fortress to block.", "body": "The defending player chooses which of their units blocks each attacker. The arrow shows your assignment.", "hint": "Click the attacking Blitz Robbers.", "effect": "assign_block", "success": "Block assigned. Both units will deal combat damage to each other."},
			{"target": "submit_button", "prompt": "Resolve the block.", "body": "Fortress's five shield absorbs the 1 damage. Fortress deals no damage, so Blitz Robbers survives and Fortress keeps four shield.", "hint": "Press CONFIRM BLOCKS on the board.", "effect": "resolve_block", "success": "Fortress stopped the attack and its shield absorbed the hit."},
			{"target": "unit:rook_guard", "prompt": "Inspect Fortress after the hit.", "body": "Shield is consumed before health. The shield value dropped by one, and Fortress's five health is unchanged.", "hint": "Click Fortress on your battlefield.", "effect": "explain", "success": "Blocking can protect you while shield absorbs combat damage."}
		]
	},
	{
		"nav": "SPELLS & STACK", "title": "Cast a spell, then resolve it", "setup": {"player_hand": ["ember_bolt"]},
		"bridge": "A new turn begins. Explosive Shot is drawn and your essence refills.",
		"steps": [
			{"target": "card:ember_bolt", "prompt": "Select Explosive Shot.", "body": "This spell costs one essence and one red knowledge. Its base effect deals 2 damage; extra red knowledge can increase that to 3.", "hint": "Select Explosive Shot in your hand.", "effect": "select_card", "card_id": "ember_bolt", "success": "Spell selected. Choose its target."},
			{"target": "opponent_info", "prompt": "Choose the opponent as the target.", "body": "Targeted effects ask for a legal target before they are placed on the stack.", "hint": "Click the opponent's information panel.", "effect": "target_opponent", "success": "Target chosen. Now cast the spell."},
			{"target": "play_zone", "prompt": "Put Explosive Shot on the stack.", "body": "Casting spends the cost and puts the spell on the stack. Players get a response window before it resolves.", "hint": "Drag Explosive Shot onto the central play area.", "effect": "cast_spell", "success": "Explosive Shot is pending on the stack. It has not dealt damage yet."},
			{"target": "stack_item", "prompt": "Inspect the pending effect.", "body": "The stack shows effects waiting to resolve. A fast spell or ability could be played here before this item resolves.", "hint": "Click Explosive Shot in the stack area.", "effect": "explain", "success": "You can respond while an item is pending."},
			{"target": "resolve_button", "action_text": "RESOLVE TOP", "prompt": "Resolve the top item.", "body": "Both players pass. Explosive Shot resolves, deals 2 damage, and moves to your discard pile.", "hint": "Press RESOLVE TOP.", "effect": "resolve_spell", "success": "The spell resolved. The opponent's health changed and the card reached your discard."}
		]
	},
	{
		"nav": "TRIGGERED ABILITIES", "title": "A card can trigger an ability", "setup": {"player_hand": ["ember_bolt"], "player_units": ["ash_warden"], "red_knowledge": 1},
		"bridge": "Prefire is on your battlefield. Explosive Shot enters your hand.",
		"steps": [
			{"target": "card:ember_bolt", "prompt": "Select Explosive Shot.", "body": "Prefire says that each red card you play triggers 1 damage to the opponent.", "hint": "Select Explosive Shot in your hand.", "effect": "select_card", "card_id": "ember_bolt", "success": "The spell is selected. Choose its target before playing it."},
			{"target": "opponent_info", "prompt": "Choose the opponent as the target.", "body": "Explosive Shot needs an enemy target. Prefire's trigger will target the opponent automatically.", "hint": "Click the opponent information panel.", "effect": "target_opponent", "success": "The spell target is set."},
			{"target": "play_zone", "prompt": "Cast Explosive Shot.", "body": "Playing the red spell causes Prefire to trigger. The triggered effect is put above the spell on the stack.", "hint": "Drag Explosive Shot onto the central play area.", "effect": "cast_spell", "success": "Prefire's trigger and Explosive Shot are both on the stack."},
			{"target": "stack_item", "prompt": "Read Prefire's triggered effect.", "body": "The trigger resolves first because it is above Explosive Shot. The spell remains waiting below it.", "hint": "Click Prefire's trigger on the stack.", "effect": "explain", "success": "A triggered ability resolves independently of the card that caused it."},
			{"target": "resolve_button", "action_text": "RESOLVE PREFIRE", "prompt": "Resolve the trigger.", "body": "Prefire deals 1 damage. Explosive Shot remains on the stack and will resolve next.", "hint": "Press RESOLVE PREFIRE.", "effect": "resolve_trigger", "success": "The triggered ability resolved. Now resolve the spell."},
			{"target": "resolve_button", "action_text": "RESOLVE EXPLOSIVE SHOT", "prompt": "Resolve Explosive Shot.", "body": "The spell deals 2 damage and moves to your discard pile.", "hint": "Press RESOLVE EXPLOSIVE SHOT.", "effect": "resolve_spell", "success": "Both the trigger and spell have resolved in stack order."}
		]
	},
	{
		"nav": "COMBAT TRICKS", "title": "Respond in combat with a trick", "setup": {"player_hand": ["rally"], "player_units": ["duelist"], "opponent_units": ["bulwark"], "yellow_knowledge": 1},
		"bridge": "Sentry faces a Stormtrooper. Protective Field is in hand.",
		"steps": [
			{"target": "unit:duelist", "prompt": "Select Sentry as your attacker.", "body": "A combat trick can be useful after blockers are assigned. Start by declaring Sentry's attack.", "hint": "Select Sentry.", "effect": "select_trick_attacker", "card_id": "duelist", "success": "Attacker selected. Declare the attack."},
			{"target": "submit_button", "prompt": "Declare attackers.", "body": "Stormtrooper blocks Sentry. The game gives you a response window before damage.", "hint": "Press DECLARE ATTACK on the board.", "effect": "declare_trick_attack", "success": "Stormtrooper is blocking. You can respond before combat damage."},
			{"target": "card:rally", "prompt": "Choose Protective Field.", "body": "Protective Field is a fast defensive spell. It gives your unit one more shield until end of turn.", "hint": "Select Protective Field in your hand.", "effect": "select_card", "card_id": "rally", "success": "Protective Field is selected. Choose Sentry as its target."},
			{"target": "unit:duelist", "prompt": "Target your blocked Sentry.", "body": "Sentry is a legal ally target. The arrow shows where Protective Field will apply.", "hint": "Click Sentry.", "effect": "target_trick_unit", "success": "Target set. Cast the spell onto the stack."},
			{"target": "play_zone", "prompt": "Cast Protective Field before damage.", "body": "Resolve the spell before combat damage so its shield can protect Sentry.", "hint": "Drag Protective Field onto the central play area.", "effect": "cast_trick", "success": "Protective Field is pending on the stack."},
			{"target": "stack_item", "prompt": "Check the order on the stack.", "body": "Protective Field resolves before combat damage. Sentry gains one shield for the turn.", "hint": "Click Protective Field on the stack.", "effect": "explain", "success": "The combat trick changes how the upcoming damage is handled."},
			{"target": "resolve_button", "action_text": "RESOLVE FIELD", "prompt": "Resolve Protective Field.", "body": "Sentry now has two shield. Shield absorbs damage before health.", "hint": "Press RESOLVE FIELD.", "effect": "resolve_trick", "success": "The extra shield is active. Resolve combat."},
			{"target": "resolve_combat_button", "action_text": "RESOLVE COMBAT", "prompt": "Finish combat with the new shield.", "body": "Sentry's 1 attack defeats Stormtrooper. Stormtrooper's 1 damage removes one shield, so Sentry survives.", "hint": "Press RESOLVE COMBAT.", "effect": "resolve_trick_combat", "success": "Protective Field kept Sentry alive through combat."}
		]
	},
	{
		"nav": "WIN THE GAME", "title": "Put the lessons together", "setup": {"player_units": ["finisher"], "opponent_health": 2, "red_knowledge": 1, "purple_knowledge": 1},
		"bridge": "The rival has 2 health left. Bloodrunner is ready for the final attack.",
		"steps": [
			{"target": "unit:finisher", "prompt": "Choose Bloodrunner to attack.", "body": "The opponent has 2 health and no blocker. Bloodrunner deals exactly 2 attack damage, enough to win.", "hint": "Select Bloodrunner.", "effect": "select_attacker", "card_id": "finisher", "success": "The attack is ready. Declare it to end the match."},
			{"target": "submit_button", "prompt": "Declare the final attack.", "body": "The unblocked unit deals its attack directly to the rival. The client simulation will show the match ending at zero health.", "hint": "Press DECLARE ATTACK on the board.", "effect": "final_attack", "success": "Lethal damage! The opponent has been defeated."},
			{"target": "opponent_info", "prompt": "Confirm the match result.", "body": "You have studied a card, built resources, played units and spells, used combat, resolved a trigger, and changed a block with a trick.", "hint": "Click the defeated opponent panel.", "effect": "explain", "success": "Tutorial complete. You are ready to try a real match."}
		]
	}
]

var _lesson_index := 0
var _step_index := 0
var _lesson_complete := false
var _game_won := false
var _setup_data: Dictionary = {}
var _player_hand: Array = []
var _player_units: Array = []
var _player_discard: Array = []
var _opponent_units: Array = []
var _opponent_discard: Array = []
var _stack: Array = []
var _energy := 0
var _max_energy := 0
var _studies_left := 1
var _red_knowledge := 0
var _blue_knowledge := 0
var _yellow_knowledge := 0
var _purple_knowledge := 0
var _green_knowledge := 0
var _player_health := 20
var _opponent_health := 20
var _deck_count := 24
var _opponent_deck_count := 24
var _opponent_hand_count := 3
var _selected_card_id := ""
var _selected_target_id := ""
var _phase_value := 0
var _attacking_unit_id := ""
var _blocking_unit_id := ""
var _assigned_blocker_id := ""
var _combat_routes: Array = []
var _nudge_text := ""
var _coach_feedback := ""

var _target_controls: Dictionary = {}
var _card_panels: Dictionary = {}
var _game_board: Variant
var _tutorial_layer: CanvasLayer
var _arrow_overlay
var _coach_panel: Control
var _coach_scroll: ScrollContainer
var _coach_content: VBoxContainer
var _chapter_label: Label
var _chapter_title_label: Label
var _coach_step: Label
var _coach_title: Label
var _coach_body: Label
var _coach_hint: Label
var _coach_feedback_label: Label
var _selected_card_panel: PanelContainer
var _selected_card_title: Label
var _selected_card_details: Label
var _restart_button: Button
var _progress_label: Label
var _progress_bar: ProgressBar

var _opponent_info_button: Button
var _opponent_hand_button: Button
var _opponent_zone_button: Button
var _player_zone_button: Button
var _player_info_button: Button
var _player_deck_button: Button
var _player_discard_button: Button
var _opponent_deck_button: Button
var _opponent_discard_button: Button
var _player_hand_button: Button
var _knowledge_red_button: Button
var _knowledge_label: Label
var _opponent_units_row: HBoxContainer
var _player_units_row: HBoxContainer
var _player_hand_row: HBoxContainer
var _stack_button: Button
var _action_button: Button
var _phase_label: Label
var _result_banner: Label
var _board_initialized := false


func _ready() -> void:
	theme = MAIN_THEME
	_build_interface()
	_start_tutorial()
	get_viewport().size_changed.connect(_on_viewport_resized)


func _process(_delta: float) -> void:
	if is_instance_valid(_game_board) and is_instance_valid(_coach_panel):
		var options: Control = _game_board.find_child("OptionsOverlay", true, false) as Control
		var options_open: bool = is_instance_valid(options) and options.visible
		var popup: Control = _game_board.find_child("Popup", true, false) as Control
		var modal_open: bool = options_open or (is_instance_valid(popup) and popup.visible)
		_coach_panel.visible = not modal_open
		_arrow_overlay.visible = not modal_open
	_refresh_arrow_positions()


func _build_interface() -> void:
	_game_board = GAME_BOARD_SCENE.instantiate()
	_game_board.name = "GameBoard"
	_game_board.set("tutorial_mode", true)
	_game_board.tutorial_action.connect(_on_game_board_action)
	add_child(_game_board)

	_tutorial_layer = CanvasLayer.new()
	_tutorial_layer.name = "TutorialOverlayLayer"
	_tutorial_layer.layer = 200
	add_child(_tutorial_layer)
	_arrow_overlay = ARROW_OVERLAY.new()
	_arrow_overlay.name = "TutorialArrowOverlay"
	_arrow_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_arrow_overlay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_tutorial_layer.add_child(_arrow_overlay)

	_coach_panel = _make_panel()
	_coach_panel.name = "TutorialCoachPanel"
	_coach_panel.position = Vector2(16, 16)
	_coach_panel.custom_minimum_size = Vector2(380, 0)
	_coach_panel.size = Vector2(380, 260)
	_tutorial_layer.add_child(_coach_panel)
	_coach_scroll = ScrollContainer.new()
	_coach_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	_coach_scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_AUTO
	_coach_panel.add_child(_coach_scroll)
	_coach_content = VBoxContainer.new()
	_coach_content.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_coach_content.add_theme_constant_override("separation", 4)
	_coach_scroll.add_child(_coach_content)
	_build_coach_panel(_coach_content)
	_coach_content.minimum_size_changed.connect(_fit_coach_panel, CONNECT_DEFERRED)
	call_deferred("_fit_coach_panel")


func _fit_coach_panel() -> void:
	if not is_instance_valid(_coach_panel) or not is_instance_valid(_coach_content):
		return
	var phase_bar := _game_board.find_child("GamePhaseIndicator", true, false) as Control
	var bottom: float = get_viewport_rect().size.y - 16.0
	if is_instance_valid(phase_bar):
		bottom = minf(bottom, phase_bar.get_global_rect().position.y - 16.0)
	var available := maxf(1.0, bottom - _coach_panel.position.y)
	var padding: float = PANEL_STYLE.get_minimum_size().y
	var desired := maxf(260.0, _coach_content.get_combined_minimum_size().y + padding)
	_coach_panel.size = Vector2(380, minf(desired, available))


func _build_header(parent: VBoxContainer) -> void:
	var header_frame := PanelContainer.new()
	header_frame.add_theme_stylebox_override("panel", INSET_STYLE)
	parent.add_child(header_frame)
	var header := HBoxContainer.new()
	header.add_theme_constant_override("separation", 8)
	header_frame.add_child(header)
	var brand := VBoxContainer.new()
	brand.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	header.add_child(brand)
	brand.add_child(_make_label("LEARN TO PLAY", 24, TITLE_FONT, PAPER))
	_chapter_label = _make_label("CHAPTER 01 / 09", 20, NAV_FONT, BRASS)
	_chapter_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	brand.add_child(_chapter_label)
	var exit_button := _make_button("MAIN MENU", false)
	exit_button.custom_minimum_size = Vector2(112, 38)
	exit_button.pressed.connect(_return_to_menu)
	header.add_child(exit_button)

	_chapter_title_label = _make_label("BOARD BASICS", 17, NAV_FONT, BRASS)
	parent.add_child(_chapter_title_label)


func _build_board_panel(parent: HBoxContainer) -> void:
	var frame := _make_panel()
	frame.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	frame.size_flags_vertical = Control.SIZE_EXPAND_FILL
	parent.add_child(frame)

	var board := VBoxContainer.new()
	board.add_theme_constant_override("separation", 5)
	board.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	board.size_flags_vertical = Control.SIZE_EXPAND_FILL
	frame.add_child(board)

	var top_line := HBoxContainer.new()
	top_line.add_theme_constant_override("separation", 12)
	board.add_child(top_line)
	_phase_label = _make_label("PRACTICE ARENA", 17, NAV_FONT, BRASS)
	_phase_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	top_line.add_child(_phase_label)
	var simulated := _make_label("CLIENT SIMULATION", 13, NAV_FONT, MUTED)
	top_line.add_child(simulated)

	_opponent_info_button = _make_button("RIVAL   ♥ 20     ESSENCE  1 / 1     KNOWLEDGE  —     TIME 20:00", false)
	_opponent_info_button.custom_minimum_size.y = 50
	_opponent_info_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_opponent_info_button.pressed.connect(_on_target_pressed.bind("opponent_info"))
	board.add_child(_opponent_info_button)
	_register_static_target("opponent_info", _opponent_info_button)

	_opponent_hand_button = _make_button("OPPONENT HAND     ▰  ▰  ▰", false)
	_opponent_hand_button.custom_minimum_size.y = 42
	_opponent_hand_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_opponent_hand_button.pressed.connect(_on_target_pressed.bind("opponent_hand"))
	board.add_child(_opponent_hand_button)
	_register_static_target("opponent_hand", _opponent_hand_button)
	var opponent_resources := HBoxContainer.new()
	opponent_resources.add_theme_constant_override("separation", 7)
	opponent_resources.custom_minimum_size.y = 34
	board.add_child(opponent_resources)
	_opponent_deck_button = _make_button("RIVAL DECK 24", false)
	_opponent_deck_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_opponent_deck_button.pressed.connect(_on_target_pressed.bind("opponent_deck"))
	opponent_resources.add_child(_opponent_deck_button)
	_register_static_target("opponent_deck", _opponent_deck_button)
	_opponent_discard_button = _make_button("RIVAL DISCARD 0", false)
	_opponent_discard_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_opponent_discard_button.pressed.connect(_on_target_pressed.bind("opponent_discard"))
	opponent_resources.add_child(_opponent_discard_button)
	_register_static_target("opponent_discard", _opponent_discard_button)

	var opponent_zone := _make_zone_panel("OPPONENT BATTLEFIELD", 142)
	board.add_child(opponent_zone.panel)
	_opponent_zone_button = opponent_zone.heading
	_opponent_units_row = opponent_zone.row
	_opponent_zone_button.pressed.connect(_on_target_pressed.bind("opponent_zone"))
	_register_static_target("opponent_zone", _opponent_zone_button)

	var divider := HBoxContainer.new()
	divider.add_theme_constant_override("separation", 10)
	divider.custom_minimum_size.y = 22
	board.add_child(divider)
	_add_rule(divider)
	divider.add_child(_make_label("COMBAT LINE", 13, NAV_FONT, RED))
	_add_rule(divider)

	var player_zone := _make_zone_panel("YOUR BATTLEFIELD", 142)
	board.add_child(player_zone.panel)
	_player_zone_button = player_zone.heading
	_player_units_row = player_zone.row
	_player_zone_button.pressed.connect(_on_target_pressed.bind("player_zone"))
	_register_static_target("player_zone", _player_zone_button)

	_player_info_button = _make_button("YOU   ♥ 20     ESSENCE  1 / 1     KNOWLEDGE  —     TIME 20:00", false)
	_player_info_button.custom_minimum_size.y = 46
	_player_info_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_player_info_button.pressed.connect(_on_target_pressed.bind("player_info"))
	board.add_child(_player_info_button)
	_register_static_target("player_info", _player_info_button)

	var resources := HBoxContainer.new()
	resources.add_theme_constant_override("separation", 7)
	resources.custom_minimum_size.y = 38
	board.add_child(resources)
	_player_deck_button = _make_button("DECK 24", false)
	_player_deck_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_player_deck_button.pressed.connect(_on_target_pressed.bind("player_deck"))
	resources.add_child(_player_deck_button)
	_register_static_target("player_deck", _player_deck_button)
	_player_discard_button = _make_button("DISCARD 0", false)
	_player_discard_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_player_discard_button.pressed.connect(_on_target_pressed.bind("player_discard"))
	resources.add_child(_player_discard_button)
	_register_static_target("player_discard", _player_discard_button)
	_knowledge_red_button = _make_button("RED KNOWLEDGE  0", false)
	_knowledge_red_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_knowledge_red_button.pressed.connect(_on_target_pressed.bind("knowledge_red"))
	resources.add_child(_knowledge_red_button)
	_register_static_target("knowledge_red", _knowledge_red_button)
	_knowledge_label = _make_label("BLUE 0", 15, NAV_FONT, BLUE)
	_knowledge_label.custom_minimum_size.x = 70
	_knowledge_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	resources.add_child(_knowledge_label)

	var hand_panel := _make_zone_panel("YOUR HAND  •  SELECT A CARD TO INSPECT IT", 178)
	board.add_child(hand_panel.panel)
	_player_hand_button = hand_panel.heading
	_player_hand_row = hand_panel.row
	_player_hand_button.pressed.connect(_on_target_pressed.bind("player_hand_area"))
	_register_static_target("player_hand_area", _player_hand_button)

	_stack_button = _make_button("STACK EMPTY", false)
	_stack_button.custom_minimum_size.y = 38
	_stack_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_stack_button.pressed.connect(_on_target_pressed.bind("stack_item"))
	board.add_child(_stack_button)
	_register_static_target("stack_item", _stack_button)

	_action_button = _make_button("FOLLOW THE HIGHLIGHT", true)
	_action_button.custom_minimum_size.y = 46
	_action_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_action_button.pressed.connect(_on_action_button_pressed)
	board.add_child(_action_button)

	_result_banner = _make_label("", 20, TITLE_FONT, GREEN)
	_result_banner.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_result_banner.visible = false
	board.add_child(_result_banner)


func _build_coach_panel(content: VBoxContainer) -> void:
	_build_header(content)
	_coach_step = _make_label("STEP 01 / 01", 15, NAV_FONT, RED)
	content.add_child(_coach_step)
	_coach_title = _make_label("Welcome", 22, TITLE_FONT, PAPER)
	_coach_title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	content.add_child(_coach_title)
	_coach_body = _make_label("Follow the highlighted prompt and the arrow to explore the board.", 16, BODY_FONT, PAPER)
	_coach_body.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	content.add_child(_coach_body)

	var prompt_panel := _make_panel()
	var prompt_style := StyleBoxFlat.new()
	prompt_style.bg_color = Color("#121619")
	prompt_style.border_color = BRASS
	prompt_style.border_width_left = 3
	prompt_style.border_width_top = 1
	prompt_style.border_width_right = 1
	prompt_style.border_width_bottom = 1
	prompt_style.set_corner_radius_all(3)
	prompt_style.content_margin_left = 12.0
	prompt_style.content_margin_right = 12.0
	prompt_style.content_margin_top = 8.0
	prompt_style.content_margin_bottom = 8.0
	prompt_panel.add_theme_stylebox_override("panel", prompt_style)
	content.add_child(prompt_panel)
	var prompt_content := VBoxContainer.new()
	prompt_content.add_theme_constant_override("separation", 5)
	prompt_panel.add_child(prompt_content)
	prompt_content.add_child(_make_label("YOUR NEXT MOVE", 14, NAV_FONT, BRASS))
	_coach_hint = _make_label("Follow the gold arrow.", 16, BODY_FONT, PAPER)
	_coach_hint.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	prompt_content.add_child(_coach_hint)

	_selected_card_panel = _make_panel()
	_selected_card_panel.add_theme_stylebox_override("panel", INSET_STYLE)
	_selected_card_panel.visible = false
	content.add_child(_selected_card_panel)
	var details := VBoxContainer.new()
	details.add_theme_constant_override("separation", 5)
	_selected_card_panel.add_child(details)
	_selected_card_title = _make_label("", 17, NAV_FONT, BRASS)
	_selected_card_title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	details.add_child(_selected_card_title)
	_selected_card_details = _make_label("", 14, BODY_FONT, PAPER)
	_selected_card_details.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	details.add_child(_selected_card_details)

	_coach_feedback_label = _make_label("", 15, BODY_FONT, GREEN)
	_coach_feedback_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	content.add_child(_coach_feedback_label)
	_progress_label = _make_label("0 STEPS COMPLETE", 13, NAV_FONT, MUTED)
	content.add_child(_progress_label)
	_progress_bar = ProgressBar.new()
	_progress_bar.custom_minimum_size = Vector2(0, 10)
	_progress_bar.max_value = maxf(1.0, float(_total_steps()))
	_progress_bar.value = 0.0
	_progress_bar.show_percentage = false
	content.add_child(_progress_bar)
	_restart_button = _make_button("RESTART TUTORIAL", false)
	_restart_button.custom_minimum_size.y = 36
	_restart_button.visible = false
	_restart_button.pressed.connect(_start_tutorial)
	content.add_child(_restart_button)
	_action_button = _make_button("RESOLVE TOP", true)
	_action_button.custom_minimum_size.y = 40
	_action_button.pressed.connect(_on_action_button_pressed)
	content.add_child(_action_button)


func _make_zone_panel(title: String, min_height: float) -> Dictionary:
	var panel := PanelContainer.new()
	panel.custom_minimum_size.y = min_height
	panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	panel.add_theme_stylebox_override("panel", PANEL_STYLE)
	var content := VBoxContainer.new()
	content.add_theme_constant_override("separation", 3)
	panel.add_child(content)
	var heading := _make_button(title, false)
	heading.custom_minimum_size.y = 30
	heading.alignment = HORIZONTAL_ALIGNMENT_LEFT
	content.add_child(heading)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	row.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.size_flags_vertical = Control.SIZE_EXPAND_FILL
	content.add_child(row)
	return {"panel": panel, "heading": heading, "row": row}


func _add_rule(parent: HBoxContainer) -> void:
	var line := ColorRect.new()
	line.color = RED
	line.custom_minimum_size.y = 2
	line.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	line.mouse_filter = Control.MOUSE_FILTER_IGNORE
	parent.add_child(line)


func _start_tutorial() -> void:
	# Reset the simulation once, then progress through chapters on the same board.
	_lesson_index = 0
	_step_index = 0
	SS.clear_selection_data()
	_lesson_complete = false
	_game_won = false
	_selected_card_id = ""
	_selected_target_id = ""
	_attacking_unit_id = ""
	_blocking_unit_id = ""
	_assigned_blocker_id = ""
	_combat_routes.clear()
	_nudge_text = ""
	_coach_feedback = ""
	_player_hand.clear()
	_player_units.clear()
	_player_discard.clear()
	_opponent_units.clear()
	_opponent_discard.clear()
	_stack.clear()
	var opening: Dictionary = LESSONS[0].get("setup", {})
	_energy = int(opening.get("essence", 1))
	_max_energy = int(opening.get("max_energy", 1))
	_red_knowledge = 0
	_blue_knowledge = 0
	_yellow_knowledge = 0
	_purple_knowledge = 0
	_green_knowledge = 0
	_player_health = 20
	_opponent_health = int(opening.get("opponent_health", 8))
	_deck_count = 24
	_opponent_deck_count = 24
	_opponent_hand_count = int(opening.get("opponent_hand", 3))
	_enter_chapter(0)
	_refresh_view()


func _enter_chapter(index: int) -> void:
	# Add chapter-specific teaching cards and restore turn resources while
	# retaining prior battlefield, hand, discard, and health state.
	_lesson_index = index
	_step_index = 0
	_setup_data = LESSONS[index].get("setup", {})
	SS.clear_selection_data()
	_selected_card_id = ""
	_selected_target_id = ""
	_attacking_unit_id = ""
	_blocking_unit_id = ""
	_assigned_blocker_id = ""
	_combat_routes.clear()
	_nudge_text = ""
	_coach_feedback = str(LESSONS[index].get("bridge", ""))
	if index > 0:
		# Scripted turns add teaching cards while keeping the match's board and health.
		_energy = _max_energy
		_studies_left = 1
		for card in _player_hand:
			card["studied"] = false
		for unit in _player_units:
			unit["ready"] = true
			unit["exhausted"] = false
	for resource_name: String in ["red", "blue", "yellow", "purple", "green"]:
		var resource_key: String = resource_name + "_knowledge"
		if _setup_data.has(resource_key):
			set("_" + resource_name + "_knowledge", int(_setup_data[resource_key]))
	if _setup_data.has("opponent_health"):
		_opponent_health = int(_setup_data.opponent_health)
	_add_chapter_cards(_setup_data.get("player_hand", []), _player_hand, index > 0)
	_add_chapter_cards(_setup_data.get("player_units", []), _player_units, index > 0)
	_add_chapter_cards(_setup_data.get("opponent_units", []), _opponent_units, index > 0, false)
	_phase_value = GS.Types.Phase.MAIN_BEFORE
	if not str(_setup_data.get("attacking_unit", "")).is_empty():
		_phase_value = GS.Types.Phase.BLOCK
	elif index in [3, 7, 8]:
		_phase_value = GS.Types.Phase.ATTACK
	if not str(_setup_data.get("attacking_unit", "")).is_empty():
		var attacker := _find_card(_setup_data.attacking_unit)
		if not attacker.is_empty():
			attacker["is_attacking"] = true
			_attacking_unit_id = _setup_data.attacking_unit
			_combat_routes.append({"from": "unit:" + _setup_data.attacking_unit, "to": "player_info"})


func _add_chapter_cards(ids: Array, zone: Array, from_deck: bool, player_cards: bool = true) -> void:
	for card_id in ids:
		var already_in_zone := false
		for existing in zone:
			if str(existing.get("card_id", "")) == str(card_id):
				already_in_zone = true
				break
		if already_in_zone:
			continue
		# A later lesson may draw the same named teaching card after the earlier copy
		# resolved. Remove that old simulation entry before assigning its stable ID.
		for old_zone in [_player_hand, _player_units, _player_discard, _opponent_units, _opponent_discard, _stack]:
			_take_from(old_zone, str(card_id))
		var cards := _instantiate_cards([card_id])
		if cards.is_empty():
			continue
		zone.append(cards[0])
		if from_deck:
			if player_cards:
				_deck_count = maxi(0, _deck_count - 1)
			else:
				_opponent_deck_count = maxi(0, _opponent_deck_count - 1)


func _instantiate_cards(ids: Array) -> Array:
	var result: Array = []
	for card_id in ids:
		if CARD_LIBRARY.has(card_id):
			var card: Dictionary = CARD_LIBRARY[card_id].duplicate(true)
			card["card_id"] = card_id
			card["shield"] = int(card.get("shield", 0))
			card["ready"] = true
			card["exhausted"] = false
			result.append(card)
	return result


func _register_static_target(target_id: String, control: Control) -> void:
	_target_controls[target_id] = control


func _refresh_view() -> void:
	if not is_instance_valid(_game_board):
		return
	_sync_game_board()
	_register_board_targets()
	var step := _current_step()
	var current_target := str(step.get("target", ""))
	var action_targets := ["resolve_button", "resolve_combat_button"]
	var is_action_step := action_targets.has(current_target)
	_action_button.visible = is_action_step and not _lesson_complete
	_action_button.disabled = not is_action_step
	_action_button.text = str(step.get("action_text", "RESOLVE")) if is_action_step else "RESOLVE"
	if is_action_step:
		_target_controls[current_target] = _action_button
	_game_board.call("set_tutorial_submit_enabled", current_target == "submit_button" and not _lesson_complete)

	_refresh_coach()
	_refresh_highlight()
	_refresh_progress()
	_refresh_arrow_positions()
	if _action_button:
		_action_button.visible = is_action_step and not _lesson_complete
	call_deferred("_fit_coach_panel")


func _sync_game_board() -> void:
	# Convert simulation state to the same protobuf shape as a server match.
	var state: GS.ServerGameMessages.GameStateP = GS.ServerGameMessages.GameStateP.new()
	state.set_id("tutorial-match")
	state.set_phase(_phase_value)
	state.set_turnPlayer("tutorial-player")
	state.set_activePlayer("tutorial-player")
	var player_model: GS.ServerGameMessages.Player = state.new_player()
	_fill_player_model(player_model, "tutorial-player", "YOU", _player_hand, _player_units, _player_discard,
		_energy, _max_energy, _player_health, _deck_count,
		{"RED": _red_knowledge, "BLUE": _blue_knowledge, "YELLOW": _yellow_knowledge,
		"PURPLE": _purple_knowledge, "GREEN": _green_knowledge}, 0)
	var opponent_model: GS.ServerGameMessages.Player = state.new_opponent()
	var opponent_energy: int = int(_setup_data.get("opponent_energy", 1))
	var opponent_max_energy: int = int(_setup_data.get("opponent_max_energy", 1))
	var opponent_knowledge := {
		"RED": int(_setup_data.get("opponent_red_knowledge", 0)),
		"BLUE": int(_setup_data.get("opponent_blue_knowledge", 0)),
		"YELLOW": int(_setup_data.get("opponent_yellow_knowledge", 0)),
		"PURPLE": int(_setup_data.get("opponent_purple_knowledge", 0)),
		"GREEN": int(_setup_data.get("opponent_green_knowledge", 0))
	}
	_fill_player_model(opponent_model, "tutorial-opponent", "RIVAL", [], _opponent_units,
		_opponent_discard, opponent_energy, opponent_max_energy, _opponent_health, _opponent_deck_count,
		opponent_knowledge, _opponent_hand_count)
	for stack_card in _stack:
		_fill_card_model(state.add_stack(), stack_card, "Stack", "tutorial-player")
	if not _board_initialized:
		_game_board.initialize_game_state(state)
		_board_initialized = true
	else:
		_game_board.update_game_state(state)
	_refresh_board_card_names()


func _fill_player_model(player: GS.ServerGameMessages.Player, player_id: String, username: String,
		hand: Array, units: Array, discard: Array, energy: int, maximum_energy: int, health: int,
		deck_size: int, knowledge_values: Dictionary, hidden_hand_size: int) -> void:
	player.set_id(player_id)
	player.set_username(username)
	player.set_deckSize(deck_size)
	player.set_energy(energy)
	player.set_maxEnergy(maximum_energy)
	player.set_health(health)
	player.set_handSize(hidden_hand_size if player_id == "tutorial-opponent" else hand.size())
	player.set_time(1200000)
	player.set_studiesLeft(_studies_left if player_id == "tutorial-player" else 1)
	for card in hand:
		_fill_card_model(player.add_hand(), card, "Hand", player_id)
	for card in units:
		_fill_card_model(player.add_play(), card, "Play", player_id)
	for card in discard:
		_fill_card_model(player.add_discardPile(), card, "Discard", player_id)
	var knowledge_types := {
		"RED": GS.Types.Knowledge.RED,
		"BLUE": GS.Types.Knowledge.BLUE,
		"YELLOW": GS.Types.Knowledge.YELLOW,
		"PURPLE": GS.Types.Knowledge.PURPLE,
		"GREEN": GS.Types.Knowledge.GREEN
	}
	for knowledge_name in knowledge_types:
		var count := int(knowledge_values.get(knowledge_name, 0))
		if count <= 0:
			continue
		var group: GS.ServerGameMessages.KnowledgeGroup = player.add_knowledgePool()
		group.set_knowledge(knowledge_types[knowledge_name])
		group.set_count(count)


func _fill_card_model(model: GS.ServerGameMessages.CardP, card: Dictionary, zone: String, owner_id: String) -> void:
	# Bridge compact tutorial card dictionaries into the normal card renderer.
	var card_id: String = str(card.get("card_id", ""))
	var card_type: String = str(card.get("type", "UNIT"))
	var game_type: String = {"UNIT": "Unit", "TOME": "Tome", "ASSET": "Asset", "SPELL": "Spell"}.get(card_type, "Spell")
	model.set_id(card_id)
	model.set_name(str(card.get("name", "Card")))
	model.set_set("base")
	model.set_description(str(card.get("text", "")))
	model.set_controller(owner_id)
	model.set_Zone(zone)
	model.add_types(game_type)
	if game_type == "Spell":
		model.add_subtypes("Spell")
	model.set_depleted(bool(card.get("exhausted", false)) or not bool(card.get("ready", true)))
	var in_hand: bool = zone == "Hand"
	if card_type not in ["TOME", "TRIGGER"]:
		var can_play: bool = in_hand and not bool(card.get("studied", false)) \
			and _energy >= int(card.get("cost", 0))
		var playable: GS.ServerGameMessages.PlayableP = model.new_playable()
		playable.set_cost(str(card.get("cost", 0)))
		var required_knowledge := {}
		for knowledge_name in str(card.get("knowledge", "")).split("+"):
			if knowledge_name.is_empty():
				continue
			required_knowledge[knowledge_name] = int(required_knowledge.get(knowledge_name, 0)) + 1
		for knowledge_name in required_knowledge:
			var knowledge_type: int = _knowledge_enum(knowledge_name)
			var cost_group: GS.ServerGameMessages.KnowledgeGroup = playable.add_knowledgeCost()
			cost_group.set_knowledge(knowledge_type)
			cost_group.set_count(int(required_knowledge[knowledge_name]))
		for knowledge_name in required_knowledge:
			can_play = can_play and _knowledge_available(knowledge_name) >= int(required_knowledge[knowledge_name])
		playable.set_canPlay(can_play)
	var studiable: GS.ServerGameMessages.StudiableP = model.new_studiable()
	studiable.set_canStudy(in_hand and _studies_left > 0 and not bool(card.get("studied", false)))
	studiable.set_studied(bool(card.get("studied", false)))
	if card_type == "UNIT":
		var damagable: GS.ServerGameMessages.DamagableP = model.new_damagable()
		damagable.set_canAttack(zone == "Play" and owner_id == "tutorial-player" \
			and _phase_value == GS.Types.Phase.ATTACK and bool(card.get("ready", true)) \
			and not bool(card.get("exhausted", false)))
		damagable.set_canBlock(zone == "Play" and owner_id == "tutorial-player" \
			and _phase_value == GS.Types.Phase.BLOCK and bool(card.get("ready", true)) \
			and not bool(card.get("exhausted", false)))
		var combat: GS.ServerGameMessages.Combat = damagable.new_combat()
		combat.set_attack(int(card.get("attack", 0)))
		combat.set_health(int(card.get("health", 0)))
		combat.set_shield(int(card.get("shield", 0)))
		combat.set_deploying(not bool(card.get("ready", true)))
		for keyword in card.get("keywords", []):
			combat.add_combatAbilities(str(keyword))
		if card_id == _attacking_unit_id:
			combat.set_attackTarget("tutorial-opponent" if owner_id == "tutorial-player" else "tutorial-player")
		if card_id == _assigned_blocker_id:
			combat.set_blockedAttacker(_attacking_unit_id)
		if zone == "Play" and owner_id == "tutorial-player" and _phase_value == GS.Types.Phase.BLOCK \
		and card_type == "UNIT" and bool(card.get("ready", true)) and not _attacking_unit_id.is_empty():
			combat.add_possibleBlockTargets(_attacking_unit_id)
	for keyword_name in card.get("keywords", []):
		if NUMBERED_KEYWORDS.has(keyword_name):
			var keyword: GS.ServerGameMessages.KeywordP = model.add_numberedKeywords()
			keyword.set_name(str(keyword_name))
			keyword.set_value(int(card.get("keyword_values", {}).get(keyword_name, 1)))
		else:
			model.add_abilityKeywords(str(keyword_name))
	if bool(card.get("triggering", false)) or card_type == "TRIGGER":
		model.new_triggering()


func _knowledge_enum(name: String) -> int:
	match name:
		"RED": return GS.Types.Knowledge.RED
		"BLUE": return GS.Types.Knowledge.BLUE
		"YELLOW": return GS.Types.Knowledge.YELLOW
		"PURPLE": return GS.Types.Knowledge.PURPLE
		"GREEN": return GS.Types.Knowledge.GREEN
	return GS.Types.Knowledge.NONE


func _knowledge_available(name: String) -> int:
	match name:
		"RED": return _red_knowledge
		"BLUE": return _blue_knowledge
		"YELLOW": return _yellow_knowledge
		"PURPLE": return _purple_knowledge
		"GREEN": return _green_knowledge
	return 0


func _refresh_board_card_names() -> void:
	for zone_name in ["PlayerHand", "PlayerUnitArea", "OpponentUnitArea", "PlayerDiscard", "OpponentDiscard", "Stack"]:
		var zone: Node = _game_board.find_child(zone_name, true, false)
		if not zone:
			continue
		for view in zone.get_children():
			var internal = view.find_child("InternalContainer", true, false)
			if not internal or not internal.card:
				continue
			var tutorial_card: Dictionary = _find_card(internal.card.get_id())
			if tutorial_card.is_empty():
				continue
			var name_label = internal.find_child("Name", true, false)
			if name_label:
				name_label.text = str(tutorial_card.get("name", internal.card.get_name()))


func _register_board_targets() -> void:
	_target_controls.clear()
	var mappings := {
		"opponent_hand": "OpponentHandMask",
		"opponent_deck": "OpponentDeck",
		"opponent_discard": "OpponentDiscardClick",
		"opponent_zone": "OpponentUnitArea",
		"player_hand_area": "PlayerHand",
		"player_deck": "PlayerDeckBorder",
		"player_discard": "PlayerDiscardClick",
		"player_zone": "PlayerUnitArea",
		"play_zone": "PlayContainer",
		"stack_item": "StackContainer",
		"submit_button": "TutorialSubmit"
	}
	for target_id in mappings:
		var control: Control = _game_board.find_child(mappings[target_id], true, false) as Control
		if is_instance_valid(control):
			_target_controls[target_id] = control
	var opponent_panel: Control = _game_board.find_child("OpponentInformationPanel", true, false) as Control
	var player_panel: Control = _game_board.find_child("PlayerInformationPanel", true, false) as Control
	if is_instance_valid(opponent_panel):
		_target_controls["opponent_info"] = opponent_panel
	if is_instance_valid(player_panel):
		_target_controls["player_info"] = player_panel
	var knowledge_panel = _game_board.find_child("PlayerInformationPanel", true, false)
	if knowledge_panel:
		var red = knowledge_panel.find_child("RKnowledgeHitArea", true, false)
		if red:
			_target_controls["knowledge_red"] = red
	for zone_name in ["PlayerHand", "PlayerUnitArea", "OpponentUnitArea", "Stack"]:
		var zone: Node = _game_board.find_child(zone_name, true, false)
		if not zone:
			continue
		for view_index in range(zone.get_child_count()):
			var view = zone.get_child(view_index)
			var internal = view.find_child("InternalContainer", true, false)
			if not internal or not internal.card:
				continue
			var card_id: String = internal.card.get_id()
			if zone_name == "PlayerHand":
				_target_controls["card:" + card_id] = view
			elif zone_name == "Stack":
				if view_index == 0:
					_target_controls["stack_item"] = view
			else:
				_target_controls["unit:" + card_id] = view


func _render_card_row(row: HBoxContainer, cards: Array, target_prefix: String) -> void:
	for child in row.get_children():
		row.remove_child(child)
		child.queue_free()
	if cards.is_empty():
		var empty := _make_label("No cards here", 15, BODY_FONT, MUTED)
		empty.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		row.add_child(empty)
		return
	for card in cards:
		var target_id := target_prefix + str(card.card_id)
		var card_view := _make_card_view(card, target_id)
		row.add_child(card_view)
		_target_controls[target_id] = card_view


func _make_card_view(card: Dictionary, target_id: String) -> Control:
	var root := Control.new()
	root.custom_minimum_size = Vector2(112, 122)
	root.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var face := PanelContainer.new()
	face.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	face.add_theme_stylebox_override("panel", _card_style(false, false))
	root.add_child(face)
	_card_panels[target_id] = face
	var content := VBoxContainer.new()
	content.add_theme_constant_override("separation", 3)
	face.add_child(content)
	var art := TextureRect.new()
	art.custom_minimum_size = Vector2(0, 38)
	art.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	art.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	art.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	art.mouse_filter = Control.MOUSE_FILTER_IGNORE
	if ResourceLoader.exists(card.get("art", "")):
		art.texture = load(card.art)
	content.add_child(art)
	var name := _make_label(str(card.get("name", "Card")), 14, NAV_FONT, PAPER)
	name.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	name.custom_minimum_size.y = 28
	content.add_child(name)
	var cost := _make_label("%d ESSENCE  •  %s" % [int(card.get("cost", 0)), str(card.get("knowledge", "—"))], 11, NAV_FONT, BRASS)
	cost.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	content.add_child(cost)
	if card.get("attack", 0) > 0:
		var stats := _make_label("%d  /  %d" % [card.attack, card.health], 13, NAV_FONT, GREEN)
		content.add_child(stats)
	else:
		var type_label := _make_label(str(card.get("type", "CARD")), 12, NAV_FONT, BLUE)
		content.add_child(type_label)

	var hit := Button.new()
	hit.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hit.flat = true
	hit.focus_mode = Control.FOCUS_NONE
	hit.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	for style_state in ["normal", "hover", "pressed", "focus", "disabled"]:
		hit.add_theme_stylebox_override(style_state, StyleBoxEmpty.new())
	hit.pressed.connect(_on_target_pressed.bind(target_id))
	root.add_child(hit)
	return root


func _card_style(focused: bool, selected: bool) -> StyleBoxFlat:
	var border := BRASS if focused else (GREEN if selected else Color("#777e79"))
	var box := _make_box(Color("#202729"), border, 3 if focused or selected else 1, 5)
	box.content_margin_left = 5
	box.content_margin_right = 5
	box.content_margin_top = 3
	box.content_margin_bottom = 3
	return box


func _refresh_coach() -> void:
	if is_instance_valid(_coach_scroll):
		_coach_scroll.scroll_vertical = 0
	var lesson: Dictionary = LESSONS[_lesson_index]
	_restart_button.visible = _lesson_complete
	_chapter_label.text = "CHAPTER %02d / %02d" % [_lesson_index + 1, LESSONS.size()]
	_chapter_title_label.text = str(lesson["nav"])
	_selected_card_panel.visible = not _selected_card_id.is_empty()
	var selected := _find_card(_selected_card_id)
	if selected.is_empty():
		_selected_card_panel.visible = false
	else:
		_selected_card_title.text = "%s  •  %s" % [selected.get("name", "Card"), selected.get("type", "")]
		var stats := ""
		if selected.get("attack", 0) > 0:
			stats = "\nStats: %d attack / %d health" % [selected.attack, selected.health]
		_selected_card_details.text = "Cost: %d essence + %s knowledge\n%s%s" % [selected.get("cost", 0), str(selected.get("knowledge", "none")).to_lower(), selected.get("text", ""), stats]

	if _lesson_complete:
		_coach_step.text = "TUTORIAL COMPLETE"
		_coach_title.text = "Victory"
		_coach_body.text = "You studied, played units and spells, attacked, blocked, resolved a trigger, and used a combat trick in one match."
		_coach_hint.text = "Try a real match, or play this tutorial again."
		_coach_feedback_label.text = _coach_feedback
		_restart_button.text = "PLAY AGAIN"
		return

	var steps: Array = lesson.steps
	var step: Dictionary = steps[_step_index]
	_coach_step.text = "STEP %02d / %02d" % [_completed_steps() + 1, _total_steps()]
	_coach_title.text = step.prompt
	_coach_body.text = step.body
	_coach_hint.text = step.hint
	_coach_feedback_label.text = _nudge_text if not _nudge_text.is_empty() else _coach_feedback
	_coach_feedback_label.add_theme_color_override("font_color", Color("#e5a09a") if not _nudge_text.is_empty() else GREEN)
	_restart_button.text = "RESTART TUTORIAL"


func _refresh_highlight() -> void:
	var expected := str(_current_step().get("target", ""))
	for target_id in _target_controls:
		var control = _target_controls[target_id]
		if not is_instance_valid(control):
			continue
		if _card_panels.has(target_id):
			var card := _find_card(str(target_id).trim_prefix("card:").trim_prefix("unit:"))
			var is_selected: bool = str(card.get("card_id", "")) == _selected_card_id
			_card_panels[target_id].add_theme_stylebox_override("panel", _card_style(target_id == expected, is_selected))
		else:
			control.modulate = Color(1.18, 1.11, 0.87, 1.0) if target_id == expected else Color.WHITE


func _refresh_progress() -> void:
	var completed := _completed_steps()
	var total := _total_steps()
	_progress_label.text = "%d / %d STEPS COMPLETE" % [completed, total]
	if is_instance_valid(_progress_bar):
		_progress_bar.max_value = maxf(1.0, float(total))
		_progress_bar.value = float(completed)


func _refresh_arrow_positions() -> void:
	if not is_instance_valid(_arrow_overlay):
		return
	var current_step := _current_step()
	var target_id := str(current_step.get("target", ""))
	var target: Control = _target_controls.get(target_id)
	var active := is_instance_valid(target) and not _lesson_complete
	var start: Vector2 = Vector2.ZERO
	var finish: Vector2 = Vector2.ZERO
	var inverse_transform: Transform2D = _arrow_overlay.get_global_transform_with_canvas().affine_inverse()
	if active:
		var from_global: Vector2 = _coach_panel.get_global_rect().position + Vector2(_coach_panel.size.x, _coach_panel.size.y * 0.5)
		var to_global: Vector2 = target.get_global_rect().get_center()
		start = inverse_transform * from_global
		finish = inverse_transform * to_global
	var routes: Array = []
	for route in _combat_routes:
		var source: Control = _target_controls.get(route.get("from", ""))
		var destination: Control = _target_controls.get(route.get("to", ""))
		if is_instance_valid(source) and is_instance_valid(destination):
			var source_point: Vector2 = inverse_transform * source.get_global_rect().get_center()
			var destination_point: Vector2 = inverse_transform * destination.get_global_rect().get_center()
			routes.append({"from": source_point, "to": destination_point})
	_arrow_overlay.set_arrows(start, finish, active, routes)


func _on_viewport_resized() -> void:
	call_deferred("_fit_coach_panel")
	call_deferred("_refresh_arrow_positions")


func _on_target_pressed(target_id: String) -> void:
	if _lesson_complete:
		return
	var step := _current_step()
	if target_id != str(step.get("target", "")):
		_nudge_text = "For this step, %s" % str(step.get("hint", "follow the highlighted target.")).to_lower()
		_coach_feedback_label.text = _nudge_text
		_coach_feedback_label.add_theme_color_override("font_color", Color("#e5a09a"))
		return
	_nudge_text = ""
	var effect: String = str(step.get("effect", "explain"))
	_apply_effect(effect, step, target_id)
	_coach_feedback = str(step.get("success", "Good move."))
	_step_index += 1
	if _step_index >= LESSONS[_lesson_index].steps.size():
		if _lesson_index == LESSONS.size() - 1:
			_finish_lesson()
		else:
			_enter_chapter(_lesson_index + 1)
	_refresh_view()


func _on_game_board_action(action: String, payload: Variant) -> void:
	# Only advance when the action matches the current guided step.
	if _lesson_complete:
		return
	var target_id := ""
	var card_id := ""
	match action:
		"target_click":
			target_id = str(payload)
			var step: Dictionary = _current_step()
			if target_id == "player_info" and str(step.get("effect", "")) == "study_card":
				_nudge_text = "Drag the selected study card onto your information panel."
				_refresh_coach()
				return
		"avatar_click":
			target_id = "opponent_info" if str(payload) == "tutorial-opponent" else "player_info"
		"card_click":
			var details: Dictionary = payload if payload is Dictionary else {}
			var zone: String = str(details.get("zone", ""))
			card_id = str(details.get("card_id", ""))
			var expected: String = str(_current_step().get("target", ""))
			if expected == "player_hand_area" and zone == "PlayerHand":
				target_id = "player_hand_area"
				_selected_card_id = card_id
			elif expected == "opponent_hand" and zone == "OpponentHand":
				target_id = "opponent_hand"
			elif expected == "stack_item" and zone == "Stack":
				target_id = "stack_item"
			elif expected == "player_zone" and zone == "PlayerUnitArea":
				target_id = "player_zone"
			elif expected == "opponent_zone" and zone == "OpponentUnitArea":
				target_id = "opponent_zone"
			elif zone == "PlayerHand":
				target_id = "card:" + card_id
			elif zone in ["PlayerUnitArea", "OpponentUnitArea"]:
				target_id = "unit:" + card_id
			elif zone == "OpponentHand":
				target_id = "opponent_hand"
			elif zone == "Stack":
				target_id = "stack_item"
			elif zone == "PlayerDiscard":
				target_id = "player_discard"
			elif zone == "OpponentDiscard":
				target_id = "opponent_discard"
		"card_drop", "play_card", "study_card":
			var drop: Dictionary = payload if payload is Dictionary else {"card_id": str(payload)}
			card_id = str(drop.get("card_id", ""))
			if action == "study_card":
				target_id = "player_info"
			else:
				target_id = str(drop.get("target", "play_zone"))
			if not card_id.is_empty():
				if not _selected_card_id.is_empty() and _selected_card_id != card_id:
					_nudge_text = "Drag the highlighted card from your hand."
					_refresh_coach()
					return
				_selected_card_id = card_id
		"select_attackers", "select_blockers":
			target_id = "submit_button"
		"knowledge_select":
			if int(payload) == GS.Types.Knowledge.RED:
				target_id = "knowledge_red"
	if not target_id.is_empty():
		_on_target_pressed(target_id)


func _on_action_button_pressed() -> void:
	if _action_button.disabled or _lesson_complete:
		return
	var target_id := str(_current_step().get("target", ""))
	_on_target_pressed(target_id)


func _apply_effect(effect: String, step: Dictionary, target_id: String) -> void:
	# Change local simulation state; the caller then publishes a fresh snapshot.
	match effect:
		"explain":
			var card_id := _card_id_from_target(target_id)
			if not card_id.is_empty():
				_selected_card_id = card_id
		"select_card":
			_selected_card_id = str(step.get("card_id", ""))
		"study_card":
			var studied := _find_card(_selected_card_id)
			if not studied.is_empty() and _player_hand.has(studied):
				_studies_left = maxi(0, _studies_left - 1)
				if studied.get("type", "") == "TOME":
					_player_hand.erase(studied)
					_red_knowledge += 2
				else:
					studied["studied"] = true
				_max_energy += 1
				_energy += 1
				_selected_card_id = ""
				SS.clear_selection_data()
				if studied.get("type", "") != "TOME":
					SS.selecting_for = SS.selection_type.KNOWLEDGE
					SS.selection_targets = [GS.Types.Knowledge.RED]
		"gain_red_knowledge":
			_red_knowledge += 1
			SS.clear_selection_data()
		"play_unit":
			_play_selected_unit()
			_phase_value = GS.Types.Phase.MAIN_AFTER
		"select_attacker":
			_selected_card_id = str(step.get("card_id", ""))
			_attacking_unit_id = _selected_card_id
		"attack_opponent":
			var attacker := _find_card(_attacking_unit_id)
			if not attacker.is_empty():
				attacker["exhausted"] = true
				_opponent_health = maxi(0, _opponent_health - int(attacker.get("attack", 0)))
				_combat_routes = [{"from": "unit:" + _attacking_unit_id, "to": "opponent_info"}]
				_phase_value = GS.Types.Phase.MAIN_AFTER
		"select_blocker":
			_blocking_unit_id = str(step.get("card_id", ""))
			_selected_card_id = _blocking_unit_id
		"assign_block":
			_assigned_blocker_id = _blocking_unit_id
			_combat_routes = [{"from": "unit:" + _assigned_blocker_id, "to": "unit:" + _attacking_unit_id}]
		"resolve_block":
			_resolve_block()
			_phase_value = GS.Types.Phase.MAIN_AFTER
		"target_opponent":
			_selected_target_id = "opponent_info"
		"cast_spell":
			_cast_selected_card("spell", "Explosive Shot", "Deal 2 damage to any enemy.")
			_phase_value = GS.Types.Phase.MAIN_AFTER
		"resolve_spell":
			_resolve_spell()
		"resolve_trigger":
			_resolve_trigger()
		"select_trick_attacker":
			_selected_card_id = str(step.get("card_id", ""))
			_attacking_unit_id = _selected_card_id
		"declare_trick_attack":
			var attacker := _find_card(_attacking_unit_id)
			if not attacker.is_empty():
				attacker["exhausted"] = true
			_attacking_unit_id = "duelist"
			_assigned_blocker_id = "bulwark"
			_phase_value = GS.Types.Phase.BLOCK_PLAY
			_combat_routes = [{"from": "unit:bulwark", "to": "unit:duelist"}]
		"target_trick_unit":
			_selected_target_id = _card_id_from_target(target_id)
		"cast_trick":
			_cast_selected_card("trick", "Protective Field", "Target ally unit gains shield 1 until end of turn.")
			_phase_value = GS.Types.Phase.MAIN_AFTER
		"resolve_trick":
			_resolve_trick()
		"resolve_trick_combat":
			_resolve_trick_combat()
			_phase_value = GS.Types.Phase.MAIN_AFTER
		"final_attack":
			var finisher := _find_card(_attacking_unit_id)
			if not finisher.is_empty():
				finisher["exhausted"] = true
				_opponent_health = maxi(0, _opponent_health - int(finisher.get("attack", 0)))
				_combat_routes = [{"from": "unit:" + _attacking_unit_id, "to": "opponent_info"}]
				_game_won = _opponent_health == 0
				_phase_value = GS.Types.Phase.MAIN_AFTER


func _play_selected_unit() -> void:
	var card := _take_from(_player_hand, _selected_card_id)
	if card.is_empty():
		return
	_pay_card_cost(card)
	card["ready"] = false
	card["exhausted"] = true
	_player_units.append(card)
	_selected_card_id = ""


func _resolve_block() -> void:
	var attacker := _take_from(_opponent_units, _attacking_unit_id)
	var blocker := _find_card(_assigned_blocker_id)
	if attacker.is_empty() or blocker.is_empty():
		return
	_deal_simulated_damage(blocker, int(attacker.get("attack", 0)))
	_deal_simulated_damage(attacker, int(blocker.get("attack", 0)))
	if int(blocker.get("health", 0)) <= 0:
		var defeated_blocker := _take_from(_player_units, _assigned_blocker_id)
		if not defeated_blocker.is_empty():
			_player_discard.append(defeated_blocker)
	if int(attacker.get("health", 0)) <= 0:
		_opponent_discard.append(attacker)
	else:
		attacker["exhausted"] = true
		_opponent_units.append(attacker)
	_attacking_unit_id = ""
	_assigned_blocker_id = ""
	_combat_routes.clear()


func _deal_simulated_damage(target: Dictionary, amount: int) -> void:
	var damage := maxi(0, amount)
	var shield := maxi(0, int(target.get("shield", 0)))
	var absorbed := mini(shield, damage)
	target["shield"] = shield - absorbed
	damage -= absorbed
	target["health"] = int(target.get("health", 0)) - damage


func _cast_selected_card(kind: String, effect_name: String, effect_text: String) -> void:
	var card := _take_from(_player_hand, _selected_card_id)
	if card.is_empty():
		return
	_pay_card_cost(card)
	card["kind"] = kind
	card["effect_name"] = effect_name
	card["effect_text"] = effect_text
	card["card_id"] = str(card.get("card_id", _selected_card_id))
	_stack.append(card)
	if kind == "spell" and _has_red_cost(card) and _has_card_in(_player_units, "ash_warden"):
		_stack.append({"card_id": "prefire_trigger", "name": "Prefire", "type": "TRIGGER", "cost": 0,
			"knowledge": "", "text": "Deal 1 damage to your opponent.",
			"art": "res://assets/card-images/base/Prefire.png", "kind": "trigger", "effect_name": "Prefire"})
		_combat_routes = [{"from": "unit:ash_warden", "to": "stack_item"}]
	_selected_card_id = ""


func _pay_card_cost(card: Dictionary) -> void:
	_energy = maxi(0, _energy - int(card.get("cost", 0)))
	for knowledge_name in str(card.get("knowledge", "")).split("+"):
		match knowledge_name:
			"RED": _red_knowledge = maxi(0, _red_knowledge - 1)
			"BLUE": _blue_knowledge = maxi(0, _blue_knowledge - 1)
			"YELLOW": _yellow_knowledge = maxi(0, _yellow_knowledge - 1)
			"PURPLE": _purple_knowledge = maxi(0, _purple_knowledge - 1)
			"GREEN": _green_knowledge = maxi(0, _green_knowledge - 1)


func _has_red_cost(card: Dictionary) -> bool:
	return str(card.get("knowledge", "")).split("+").has("RED")


func _has_card_in(cards: Array, card_id: String) -> bool:
	for card in cards:
		if str(card.get("card_id", "")) == card_id:
			return true
	return false


func _resolve_spell() -> void:
	if _stack.is_empty():
		return
	var spell: Dictionary = _stack.pop_back()
	_opponent_health = maxi(0, _opponent_health - 2)
	_player_discard.append(spell)
	_combat_routes = [{"from": "stack_item", "to": "opponent_info"}]


func _resolve_trigger() -> void:
	if _stack.is_empty():
		return
	_stack.pop_back()
	_opponent_health = maxi(0, _opponent_health - 1)
	_combat_routes.clear()


func _resolve_trick() -> void:
	if _stack.is_empty():
		return
	var trick: Dictionary = _stack.pop_back()
	var target := _find_card(_selected_target_id)
	if not target.is_empty():
		target["shield"] = int(target.get("shield", 0)) + 1
		_selected_card_id = str(target.card_id)
	_player_discard.append(trick)
	_combat_routes = [{"from": "unit:" + _selected_card_id, "to": "unit:" + _assigned_blocker_id}]


func _resolve_trick_combat() -> void:
	var attacker := _find_card(_attacking_unit_id)
	var blocker := _take_from(_opponent_units, _assigned_blocker_id)
	if attacker.is_empty() or blocker.is_empty():
		return
	_deal_simulated_damage(blocker, int(attacker.get("attack", 0)))
	_deal_simulated_damage(attacker, int(blocker.get("attack", 0)))
	if int(blocker.get("health", 0)) <= 0:
		_opponent_discard.append(blocker)
	else:
		_opponent_units.append(blocker)
	if int(attacker.get("health", 0)) <= 0:
		var defeated_attacker := _take_from(_player_units, _attacking_unit_id)
		if not defeated_attacker.is_empty():
			_player_discard.append(defeated_attacker)
	else:
		attacker["exhausted"] = true
	_attacking_unit_id = ""
	_assigned_blocker_id = ""
	_combat_routes.clear()


func _finish_lesson() -> void:
	_lesson_complete = true
	_selected_card_id = ""
	if _game_won:
		_coach_feedback = "Victory recorded in this local tutorial simulation."


func _current_step() -> Dictionary:
	if _lesson_complete:
		return {}
	var steps: Array = LESSONS[_lesson_index].steps
	if _step_index < 0 or _step_index >= steps.size():
		return {}
	return steps[_step_index]


func _find_card(card_id: String) -> Dictionary:
	if card_id.is_empty():
		return {}
	for group in [_player_hand, _player_units, _player_discard, _opponent_units, _opponent_discard, _stack]:
		for card in group:
			if str(card.get("card_id", "")) == card_id:
				return card
	return {}


func _take_from(cards: Array, card_id: String) -> Dictionary:
	for index in range(cards.size()):
		if str(cards[index].get("card_id", "")) == card_id:
			return cards.pop_at(index)
	return {}


func _make_card(card_id: String) -> Dictionary:
	if not CARD_LIBRARY.has(card_id):
		return {}
	var card: Dictionary = CARD_LIBRARY[card_id].duplicate(true)
	card["card_id"] = card_id
	card["shield"] = 0
	return card


func _card_id_from_target(target_id: String) -> String:
	if target_id.begins_with("card:") or target_id.begins_with("unit:"):
		return target_id.split(":", false, 1)[1]
	return ""


func _knowledge_summary() -> String:
	var parts: Array[String] = []
	for entry in [["RED", _red_knowledge], ["BLUE", _blue_knowledge], ["YELLOW", _yellow_knowledge],
		["PURPLE", _purple_knowledge], ["GREEN", _green_knowledge]]:
		if int(entry[1]) > 0:
			parts.append("%s %d" % [entry[0], entry[1]])
	return " / ".join(parts) if not parts.is_empty() else "—"


func _card_back_glyphs(count: int) -> String:
	var glyphs := ""
	for _index in range(mini(count, 5)):
		glyphs += "▰  "
	return glyphs.strip_edges()


func _stack_display_text() -> String:
	if _stack.is_empty():
		return "STACK EMPTY"
	var top: Dictionary = _stack.back()
	return "ON THE STACK  •  %s" % str(top.get("effect_name", top.get("name", "Pending effect")))


func _completed_steps() -> int:
	var count := _step_index
	for index in range(_lesson_index):
		count += LESSONS[index].steps.size()
	return count


func _total_steps() -> int:
	var count := 0
	for lesson in LESSONS:
		count += lesson.steps.size()
	return count


func _return_to_menu() -> void:
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")


func _make_panel() -> PanelContainer:
	var panel := PanelContainer.new()
	panel.add_theme_stylebox_override("panel", PANEL_STYLE)
	return panel


func _make_button(text: String, primary: bool) -> Button:
	var button := Button.new()
	button.text = text
	button.add_theme_font_override("font", NAV_FONT)
	button.add_theme_font_size_override("font_size", 16)
	button.add_theme_color_override("font_color", PAPER)
	button.add_theme_color_override("font_hover_color", Color.WHITE)
	button.add_theme_color_override("font_disabled_color", MUTED)
	button.add_theme_stylebox_override("normal", PRIMARY_BUTTON_NORMAL if primary else SECONDARY_BUTTON_NORMAL)
	button.add_theme_stylebox_override("hover", PRIMARY_BUTTON_HOVER if primary else SECONDARY_BUTTON_HOVER)
	button.add_theme_stylebox_override("pressed", PRIMARY_BUTTON_PRESSED if primary else SECONDARY_BUTTON_PRESSED)
	button.add_theme_stylebox_override("disabled", PRIMARY_BUTTON_DISABLED if primary else SECONDARY_BUTTON_DISABLED)
	button.add_theme_stylebox_override("focus", BUTTON_FOCUS)
	return button


func _make_asset_box(texture: Texture2D, horizontal_border: float, vertical_border: float, horizontal_padding: float, vertical_padding: float) -> StyleBoxTexture:
	var style := StyleBoxTexture.new()
	style.texture = texture
	style.texture_margin_left = horizontal_border
	style.texture_margin_right = horizontal_border
	style.texture_margin_top = vertical_border
	style.texture_margin_bottom = vertical_border
	style.content_margin_left = horizontal_padding
	style.content_margin_right = horizontal_padding
	style.content_margin_top = vertical_padding
	style.content_margin_bottom = vertical_padding
	return style


func _make_label(text: String, size: int, font: Font, color: Color) -> Label:
	var label := Label.new()
	label.text = text
	label.add_theme_font_override("font", font)
	label.add_theme_font_size_override("font_size", size)
	label.add_theme_color_override("font_color", color)
	return label


func _make_box(background: Color, border: Color, border_width: int, radius: int) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = background
	style.border_color = border
	style.set_border_width_all(border_width)
	style.set_corner_radius_all(radius)
	style.content_margin_left = 9
	style.content_margin_right = 9
	style.content_margin_top = 5
	style.content_margin_bottom = 5
	return style


func _set_full_rect(control: Control) -> void:
	control.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)


func _unhandled_key_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo and event.is_action_pressed("ui_cancel"):
		_return_to_menu()
