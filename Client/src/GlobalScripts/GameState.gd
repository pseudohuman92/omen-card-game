extends Node

# GS autoload: shared protocol types, session IDs, deck choices, current snapshot,
# and transient overlays used as scenes change between menu, draft, and board.

const ServerMessages = preload("res://src/proto/ServerMessages.gd")
const ClientMessages = preload("res://src/proto/ClientMessages.gd")
const ServerGameMessages = preload("res://src/proto/ServerGameMessages.gd")
const ClientGameMessages = preload("res://src/proto/ClientGameMessages.gd")
const Types = preload("res://src/proto/Types.gd")
const CardScene = preload("res://src/Cards/Card.tscn")
const SquareCardScene = preload("res://src/Cards/SquareCard.tscn")
const AbilityCardScene = preload("res://src/Cards/AbilityCard.tscn")
const CollectionCardScene = preload("res://src/Cards/CollectionCard.tscn")
const DecklistCardScene = preload("res://src/Cards/DecklistCard.tscn")
const CardPreview = preload("res://src/Cards/CardPreview.gd")
const server_name = "omen.atalaymertileri.com"
const websocket_url = "wss://"+server_name+"/profiles/"
const card_back_path = "res://assets/card-backs/omen_default_card_back.png"
const CARD_BACK_DIR = "res://assets/card-backs/"
const CARD_BACK_PATHS: Dictionary = {
	"default": CARD_BACK_DIR + "omen_default_card_back.png",
	"obsidian_gold": CARD_BACK_DIR + "omen_default_card_back.png",
	"parallax": CARD_BACK_DIR + "omen_parallax_card_back.png",
	"parallax_cyan": CARD_BACK_DIR + "omen_parallax_card_back.png",
	"strain": CARD_BACK_DIR + "omen_strain_card_back.png",
	"strain_verdigris": CARD_BACK_DIR + "omen_strain_card_back.png",
	"covenant": CARD_BACK_DIR + "omen_covenant_card_back.png",
	"covenant_amethyst": CARD_BACK_DIR + "omen_covenant_card_back.png",
	"ash": CARD_BACK_DIR + "omen_ash_card_back.png",
	"ash_ember": CARD_BACK_DIR + "omen_ash_card_back.png",
	"aegis": CARD_BACK_DIR + "omen_aegis_card_back.png",
	"aegis_containment": CARD_BACK_DIR + "omen_aegis_card_back.png",
	"bg": CARD_BACK_DIR + "omen_bg_card_back.png",
	"bp": CARD_BACK_DIR + "omen_bp_card_back.png",
	"br": CARD_BACK_DIR + "omen_br_card_back.png",
	"by": CARD_BACK_DIR + "omen_by_card_back.png",
	"gp": CARD_BACK_DIR + "omen_gp_card_back.png",
	"gr": CARD_BACK_DIR + "omen_gr_card_back.png",
	"gy": CARD_BACK_DIR + "omen_gy_card_back.png",
	"pr": CARD_BACK_DIR + "omen_pr_card_back.png",
	"py": CARD_BACK_DIR + "omen_py_card_back.png",
	"ry": CARD_BACK_DIR + "omen_ry_card_back.png",
}
const CARD_BACK_THEME_FACTION_MAP: Dictionary = {
	"parallax_steel": "parallax",
	"strain_moss": "strain",
	"covenant_amethyst": "covenant",
	"ash_iron": "ash",
	"aegis_containment": "aegis",
}

func get_card_back_path(card_back_id: String = "", theme_id: String = "") -> String:
	var cid := card_back_id.strip_edges().to_lower()
	if cid.is_empty() or cid == "theme_matched":
		var tid := theme_id.strip_edges().to_lower()
		if CARD_BACK_THEME_FACTION_MAP.has(tid):
			return str(CARD_BACK_PATHS[CARD_BACK_THEME_FACTION_MAP[tid]])
		return card_back_path
	if CARD_BACK_PATHS.has(cid):
		return str(CARD_BACK_PATHS[cid])
	return card_back_path

func get_card_back_texture(card_back_id: String = "", theme_id: String = "") -> Texture2D:
	var path := get_card_back_path(card_back_id, theme_id)
	if ResourceLoader.exists(path, "Texture2D"):
		return load(path) as Texture2D
	return load(card_back_path) as Texture2D

var ai_vs_ai_demo_decklist = [
	"3;base.TacticalBriefing",
	"3;base.ShockRaiders",
	"3;base.ExplosiveShot",
	"3;base.PuncturingRounds",
	"3;base.CinderMilitant",
	"3;base.BarricadeVolley",
	"3;base.IncendiaryStrike",
	"3;base.BreachCell",
	"3;base.RecklessMercenary",
	"3;base.FieldTactician",
	"3;base.StrikeCellSafehouse",
	"3;base.TroopCarrier",
	"3;base.ScorchedEarth",
	"3;base.InsurgentCommander",
	"3;base.IncendiaryDoctrine",
]

var collection = []
var game_decklist = []
var draft_pool_decklist: Array = []
var draft_pool_cards: Array = []
var draft_is_ai := false
var ai_decklist = []
var awaiting_ai_decklist = false
var decklist = []
var deck_name = "New Deck"
var decklist_changed = true

var socket
var gameSocket

var userId : String = ""
var session_token : String = ""
var session_id : String = ""
var display_name : String = ""
var playerId : String
var gameId : String
var draft_id : String
var aiId : String
var tutorial_scenario_id : String = ""

var queue_type
var gameType
var gameState

var can_drag = true
var is_dragging = false
var dragged_card

var is_waiting = true
var is_spectating_ai_match = false
var connection_error = ""
var pending_decision = ""

var popup_cards = []
var popup_message = ""
var ability_selection_popup = false
var popup_discard_pile = false
var popup_zone_owner: String = ""
var popup_zone_tab: String = "discard"
var popup_purged_cards: Array = []

var arrow_targets = []
var block_arrow_targets = {}

var bigger_popup
var preview_catalogue: Array = []

func show_card_preview(card_data, collection_card := false, square := false):
	# The preview lives on the root canvas so board clipping cannot hide it.
	close_bigger_popup()
	if preview_catalogue.is_empty():
		var data = JSON.parse_string(FileAccess.get_file_as_string("res://assets/card-data/omen_cards.json"))
		if data is Dictionary and data.get("cards") is Array:
			preview_catalogue = data.cards
	bigger_popup = CardPreview.new()
	var host: Node = get_tree().current_scene
	if host == null:
		host = get_tree().root
	host.add_child(bigger_popup)
	bigger_popup.setup(card_data, collection_card, square)

func can_attack():
	return gameState.get_player().get_play().any(func(c): return c.get_canAttack())

func can_block():
	return gameState.get_player().get_play().any(func(c):
		return c.get_canBlock() and c.get_combat() and not c.get_combat().get_possibleBlockTargets().is_empty()
	)


func clear_popup():
	if ability_selection_popup:
		for entry in popup_cards:
			if entry is Node and is_instance_valid(entry) and entry.get_parent() == null:
				entry.queue_free()
	popup_cards = []
	popup_message = ""
	ability_selection_popup = false
	popup_discard_pile = false
	popup_zone_owner = ""
	popup_zone_tab = "discard"
	popup_purged_cards = []

func _can_act_with(card) -> bool:
	return card.get_canStudy() or card.get_canPlay() or card.get_canActivate()

func has_action():
	var player = gameState.get_player()
	return player.get_hand().any(_can_act_with) or player.get_play().any(_can_act_with)

static func _extract_ws_host(url: String) -> String:
	var scheme_end := url.find("://")
	if scheme_end < 0:
		return ""
	var rest := url.substr(scheme_end + 3)
	var slash := rest.find("/")
	var authority := rest if slash < 0 else rest.substr(0, slash)
	if authority.is_empty():
		return ""
	if authority.begins_with("["):
		var close_bracket := authority.find("]")
		if close_bracket < 0:
			return ""
		return authority.substr(0, close_bracket + 1).to_lower()
	var colon := authority.find(":")
	return (authority if colon < 0 else authority.substr(0, colon)).to_lower()

static func validate_server_url(raw_url: String) -> String:
	# D4 / SEC-10: Allow wss:// for any host; allow plaintext ws:// only on loopback hosts.
	var trimmed := raw_url.strip_edges().trim_suffix("/")
	if trimmed.is_empty():
		return ""
	var lower := trimmed.to_lower()
	if lower.begins_with("wss://"):
		var host := _extract_ws_host(trimmed)
		return trimmed if not host.is_empty() else ""
	if lower.begins_with("ws://"):
		var host := _extract_ws_host(trimmed)
		if host == "localhost" or host == "127.0.0.1" or host == "[::1]":
			return trimmed
		return ""
	return ""

func get_server_base():
	# Explicit integration mode must never fall back to a production endpoint.
	if OS.has_environment("OMEN_TEST_PORT"):
		var port = OS.get_environment("OMEN_TEST_PORT")
		if port.is_valid_int() and int(port) > 0 and int(port) <= 65535:
			return "ws://127.0.0.1:%d" % int(port)
		return "ws://127.0.0.1:0"
	# Web exports may supply their endpoint through the hosting page.
	if OS.has_feature("web") and Engine.has_singleton("JavaScriptBridge"):
		var bridge = Engine.get_singleton("JavaScriptBridge")
		var configured = bridge.eval("window.VISITOR_SERVER_URL || ''", true)
		if configured is String:
			var validated := validate_server_url(configured)
			if not validated.is_empty():
				return validated
	return "wss://" + server_name

func get_profile_URL():
	var label := "guest" if userId.is_empty() else userId
	return get_server_base() + "/profiles/" + label.uri_encode()

func get_game_URL():
	# Each queue mode has its own server WebSocket route.
	var base = get_server_base()
	match gameType:
		Types.GameType.AI_BO1_CONSTRUCTED, Types.GameType.AI_DRAFT_GAME:
			return base+"/ai/"+playerId+"/"+gameId+"/"+aiId
		Types.GameType.AI_VS_AI:
			return base+"/ai-vs-ai/"+playerId+"/"+gameId+"/"+aiId
		Types.GameType.BO1_CONSTRUCTED, Types.GameType.P2_DRAFT_GAME:
			return base+"/games/"+playerId+"/"+gameId
		Types.GameType.P2_DRAFT, Types.GameType.AI_DRAFT:
			return base+"/drafts/"+playerId+"/"+gameId
		Types.GameType.TUTORIAL:
			return base+"/tutorial/"+playerId+"/"+gameId+"/"+aiId

func get_phase_name():
	if !gameState or gameState.get_phase() == Types.Phase.NOPHASE:
		return ""
	else:
		match gameState.get_phase():
			Types.Phase.REDRAW:
				return "Redraw"
			Types.Phase.BEGIN:
				return "Begin"
			Types.Phase.MAIN_BEFORE:
				return "Main Before"
			Types.Phase.ATTACK:
				return "Attack"
			Types.Phase.ATTACK_PLAY:
				return "Attack Play"
			Types.Phase.BLOCK:
				return "Block"
			Types.Phase.BLOCK_PLAY:
				return "Block Play"
			Types.Phase.MAIN_AFTER:
				return "Main After"
			Types.Phase.END:
				return "End"
	return "UNKNOWN"

func has_initiative():
	return !is_spectating_ai_match and !is_waiting and gameState and \
	gameState.get_activePlayer() == playerId and \
	(gameState.get_phase() == Types.Phase.MAIN_BEFORE or \
	gameState.get_phase() == Types.Phase.MAIN_AFTER or \
	gameState.get_phase() == Types.Phase.BLOCK or \
	gameState.get_phase() == Types.Phase.ATTACK_PLAY or \
	gameState.get_phase() == Types.Phase.BLOCK_PLAY)

func clear_drag():
	if is_instance_valid(dragged_card) and dragged_card.has_method("restore_drag_visual"):
		dragged_card.restore_drag_visual()
	is_dragging = false
	dragged_card = null

func close_bigger_popup():
	if is_instance_valid(bigger_popup):
		bigger_popup.visible = false
		bigger_popup.queue_free()
	bigger_popup = null

# Own only the transport, not the departing scene or its signal callbacks.
func finish_detached_draft_close(peer: WebSocketPeer, deadline: int) -> void:
	while peer.get_ready_state() != WebSocketPeer.STATE_CLOSED:
		if Time.get_ticks_msec() >= deadline:
			peer.close(1000)
			push_warning("Detached draft close handshake timed out.")
			return
		preload("res://src/GlobalScripts/SocketTransport.gd").poll_state(peer)
		preload("res://src/GlobalScripts/SocketTransport.gd").discard_packets(peer)
		if peer.get_ready_state() != WebSocketPeer.STATE_CLOSED:
			await get_tree().process_frame

func close_connections():
	for peer in [socket, gameSocket]:
		if is_instance_valid(peer):
			peer.close()
			peer.queue_free()
	socket = null
	gameSocket = null
	is_waiting = true
	is_spectating_ai_match = false
	clear_drag()
	close_bigger_popup()
	clear_popup()
	SS.clear_selection_data()
	gameState = null
	arrow_targets.clear()
	block_arrow_targets.clear()
	pending_decision = ""
	connection_error = ""
