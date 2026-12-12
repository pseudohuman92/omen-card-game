extends PanelContainer
## Collapsible Dark Low Fantasy Action Log drawer for GameBoard.
## Positioned cleanly clear of resting half-height hands, phase bar, and right HUD.

signal close_requested

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const HEADER_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

const CATEGORY_COLORS := {
	"turn": Color("#C8A24B"),
	"play": Color("#EAE4D6"),
	"study": Color("#68D8E6"),
	"combat": Color("#E07870"),
	"discard": Color("#A99FA8"),
	"transform": Color("#C39BF2"),
	"system": Color("#9BA4AA"),
}

var _scroll: ScrollContainer
var _entries_box: VBoxContainer
var _empty_label: Label
var _entry_count: int = 0

func _init() -> void:
	name = "ActionLogDrawer"
	mouse_filter = Control.MOUSE_FILTER_STOP
	var shell := StyleBoxFlat.new()
	shell.bg_color = Color(0.055, 0.068, 0.078, 0.92)
	shell.border_color = Color("#72685B")
	shell.set_border_width_all(1)
	shell.set_corner_radius_all(6)
	shell.shadow_color = Color(0, 0, 0, 0.65)
	shell.shadow_size = 10
	shell.shadow_offset = Vector2(0, 4)
	shell.content_margin_left = 10
	shell.content_margin_right = 10
	shell.content_margin_top = 8
	shell.content_margin_bottom = 8
	add_theme_stylebox_override("panel", shell)

	var root_vbox := VBoxContainer.new()
	root_vbox.name = "DrawerVBox"
	root_vbox.add_theme_constant_override("separation", 6)
	root_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	root_vbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
	add_child(root_vbox)

	var header := HBoxContainer.new()
	header.name = "Header"
	header.add_theme_constant_override("separation", 8)
	root_vbox.add_child(header)

	var title := Label.new()
	title.name = "Title"
	title.text = "ACTION LOG"
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	title.add_theme_font_override("font", HEADER_FONT)
	title.add_theme_font_size_override("font_size", 18)
	title.add_theme_color_override("font_color", Color("#C8A24B"))
	header.add_child(title)

	var close_btn := Button.new()
	close_btn.name = "CloseLogButton"
	close_btn.text = "×"
	close_btn.flat = true
	close_btn.custom_minimum_size = Vector2(36, 32)
	close_btn.add_theme_font_override("font", BODY_FONT)
	close_btn.add_theme_font_size_override("font_size", 22)
	close_btn.add_theme_color_override("font_color", Color("#C7B89B"))
	close_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	close_btn.pressed.connect(func(): close_requested.emit())
	header.add_child(close_btn)

	var sep := ColorRect.new()
	sep.custom_minimum_size = Vector2(0, 1)
	sep.color = Color("#464036")
	sep.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root_vbox.add_child(sep)

	_scroll = ScrollContainer.new()
	_scroll.name = "LogScroll"
	_scroll.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	root_vbox.add_child(_scroll)
	TouchInput.attach_touch_scroll(_scroll)

	_entries_box = VBoxContainer.new()
	_entries_box.name = "Entries"
	_entries_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_entries_box.add_theme_constant_override("separation", 4)
	_scroll.add_child(_entries_box)

	_empty_label = Label.new()
	_empty_label.name = "EmptyLabel"
	_empty_label.text = "Match events will appear here."
	_empty_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_empty_label.add_theme_font_override("font", BODY_FONT)
	_empty_label.add_theme_font_size_override("font_size", 15)
	_empty_label.add_theme_color_override("font_color", Color("#87939C"))
	_entries_box.add_child(_empty_label)

func _ready() -> void:
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var pal := O.get_active_palette()
	var sb := get_theme_stylebox("panel") as StyleBoxFlat
	if sb != null:
		var dup := sb.duplicate() as StyleBoxFlat
		var bg: Color = pal.get("surface_bg", Color(0.055, 0.068, 0.078))
		dup.bg_color = Color(bg.r, bg.g, bg.b, 0.94)
		dup.border_color = pal.get("border", Color("#72685B"))
		add_theme_stylebox_override("panel", dup)
	var title := find_child("Title", true, false) as Label
	if is_instance_valid(title):
		title.add_theme_color_override("font_color", pal.get("accent", Color("#C8A24B")))

func clear_entries() -> void:
	_entry_count = 0
	for child in _entries_box.get_children():
		if child != _empty_label:
			child.queue_free()
	_empty_label.visible = true

func append_entries(items: Array[Dictionary]) -> void:
	if items.is_empty():
		return
	_empty_label.visible = false
	for item in items:
		var lbl := Label.new()
		var cat := str(item.get("category", "system"))
		lbl.text = str(item.get("text", ""))
		lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		lbl.add_theme_font_override("font", HEADER_FONT if cat == "turn" else BODY_FONT)
		lbl.add_theme_font_size_override("font_size", 15 if cat == "turn" else 16)
		lbl.add_theme_color_override("font_color", CATEGORY_COLORS.get(cat, Color("#EAE4D6")))
		if cat == "turn":
			var bg := StyleBoxFlat.new()
			bg.bg_color = Color(0.22, 0.18, 0.10, 0.45)
			bg.set_corner_radius_all(3)
			bg.content_margin_left = 6
			bg.content_margin_right = 6
			bg.content_margin_top = 2
			bg.content_margin_bottom = 2
			lbl.add_theme_stylebox_override("normal", bg)
		_entries_box.add_child(lbl)
		_entry_count += 1
	while _entries_box.get_child_count() > 201:
		var oldest := _entries_box.get_child(1)
		if is_instance_valid(oldest) and oldest != _empty_label:
			_entries_box.remove_child(oldest)
			oldest.queue_free()
	call_deferred("_scroll_to_bottom")

func get_rendered_texts() -> Array[String]:
	var out: Array[String] = []
	for child in _entries_box.get_children():
		if child is Label and child != _empty_label:
			out.append(child.text)
	return out

func _scroll_to_bottom() -> void:
	if is_instance_valid(_scroll):
		var vbar := _scroll.get_v_scroll_bar()
		if is_instance_valid(vbar):
			_scroll.scroll_vertical = int(vbar.max_value)
