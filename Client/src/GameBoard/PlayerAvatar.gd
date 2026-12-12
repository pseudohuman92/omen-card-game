extends PanelContainer

const TouchInput = preload("res://src/Cards/TouchInput.gd")

const AVATAR_DIR := "res://assets/ui/avatars/"
const DEFAULT_AVATAR_ID := "corin_hale"
const AVATAR_ORDER: Array[String] = [
	"corin_hale",
	"edda_vale",
	"elian_rusk",
	"hana_saye",
	"ilya_sorn",
	"jax_orin",
	"mara_vey",
	"mina_sol",
	"nadi_rahal",
	"nera_quill",
	"oren_vale",
	"rhea_calder",
	"sable_korr",
	"selene_voss",
	"tomas_reed",
]
const AVATAR_NAMES: Dictionary = {
	"corin_hale": "Corin Hale",
	"edda_vale": "Edda Vale",
	"elian_rusk": "Elian Rusk",
	"hana_saye": "Hana Saye",
	"ilya_sorn": "Ilya Sorn",
	"jax_orin": "Jax Orin",
	"mara_vey": "Mara Vey",
	"mina_sol": "Mina Sol",
	"nadi_rahal": "Nadi Rahal",
	"nera_quill": "Nera Quill",
	"oren_vale": "Oren Vale",
	"rhea_calder": "Rhea Calder",
	"sable_korr": "Sable Korr",
	"selene_voss": "Selene Voss",
	"tomas_reed": "Tomas Reed",
}

static var _avatar_texture_cache: Dictionary = {}

static func sanitize_avatar_id(avatar_id: String) -> String:
	var clean := avatar_id.strip_edges().to_lower()
	return clean if AVATAR_NAMES.has(clean) else DEFAULT_AVATAR_ID

static func get_avatar_display_name(avatar_id: String) -> String:
	return str(AVATAR_NAMES.get(sanitize_avatar_id(avatar_id), "Corin Hale"))

static func get_avatar_path(avatar_id: String) -> String:
	return AVATAR_DIR + "avatar_" + sanitize_avatar_id(avatar_id) + ".png"

static func get_avatar_texture(avatar_id: String) -> Texture2D:
	var cid := sanitize_avatar_id(avatar_id)
	if _avatar_texture_cache.has(cid):
		return _avatar_texture_cache[cid]
	var path := get_avatar_path(cid)
	if ResourceLoader.exists(path, "Texture2D"):
		var tex := load(path) as Texture2D
		if tex != null:
			_avatar_texture_cache[cid] = tex
			return tex
	return null

static func avatar_id_for_player(player_id: String, is_local_player: bool, preferred_local_id: String = "") -> String:
	var local_id := sanitize_avatar_id(preferred_local_id) if not preferred_local_id.is_empty() else DEFAULT_AVATAR_ID
	if is_local_player:
		return local_id
	var seed_str := player_id.strip_edges()
	if seed_str.is_empty():
		seed_str = "opponent"
	var idx := absi(seed_str.hash()) % AVATAR_ORDER.size()
	var chosen := AVATAR_ORDER[idx]
	if chosen == local_id:
		chosen = AVATAR_ORDER[(idx + 1) % AVATAR_ORDER.size()]
	return chosen

var hover = false
var _base_panel_style: StyleBox
var _last_visual_state = -1
var _touch_index := -1
var _touch_start := Vector2.ZERO

func _ready():
	_base_panel_style = get_theme_stylebox("panel")

func _activate_avatar() -> bool:
	var board = find_parent("GameBoard")
	var tutorial_handled := false
	if is_instance_valid(board) and bool(board.get("tutorial_mode")):
		board.call("notify_tutorial_action", "avatar_click", name)
		tutorial_handled = true
	if SS.is_selecting():
		var id = _displayed_player_id()
		if SS.selection_targets.has(id):
			if SS.selected_single.has(id):
				SS.selected_single.erase(id)
			else:
				SS.selected_single.append(id)
				SS.check_smart_select()
	return tutorial_handled

func _on_gui_input(event):
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		if _activate_avatar():
			accept_event()
		return
	if event is InputEventScreenTouch:
		if event.pressed:
			if _touch_index == -1:
				_touch_index = event.index
				_touch_start = event.position
		elif event.index == _touch_index:
			var start_pos := _touch_start
			_touch_index = -1
			if not TouchInput.is_touch_canceled(event) \
					and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD \
					and Rect2(Vector2.ZERO, size).grow(10.0).has_point(event.position):
				if _activate_avatar():
					accept_event()

func _process(_delta):
	if GS.gameState:
		var id = _displayed_player_id()

		var visual_state = 0
		if SS.is_selecting() and SS.selection_targets.has(id):
			if hover:
				visual_state = 2
			else:
				visual_state = 1
		elif id == GS.gameState.get_activePlayer():
			visual_state = 3
		if visual_state == _last_visual_state:
			return
		_last_visual_state = visual_state
		var highlight = Color.TRANSPARENT
		match visual_state:
			1: highlight = Color.GREEN_YELLOW
			2: highlight = Color.DARK_GOLDENROD
			3: highlight = Color.LIGHT_BLUE
		var border = _base_panel_style.duplicate() as StyleBox
		if border is StyleBoxFlat:
			(border as StyleBoxFlat).set_border_color(highlight)
		elif border is StyleBoxTexture and visual_state != 0:
			var source_tint = (_base_panel_style as StyleBoxTexture).modulate_color
			(border as StyleBoxTexture).modulate_color = source_tint.lerp(highlight, 0.78)

		add_theme_stylebox_override("panel", border)

func _on_mouse_entered():
	if TouchInput.is_touch_active_recently():
		return
	hover = true

func _on_mouse_exited():
	hover = false

func _displayed_player_id():
	return GS.gameState.get_player().get_id() if get_parent().name.contains("Player") else GS.gameState.get_opponent().get_id()
