extends Node
## Native cursor textures; Godot retains ownership of drag/drop cursor transitions.
const CURSORS = {
	Input.CURSOR_ARROW: ["res://assets/ui/cursors/arrow.png", Vector2(2, 2)],
	Input.CURSOR_POINTING_HAND: ["res://assets/ui/cursors/point.png", Vector2(4, 2)],
	Input.CURSOR_CAN_DROP: ["res://assets/ui/cursors/grab.png", Vector2(20, 24)],
	Input.CURSOR_DRAG: ["res://assets/ui/cursors/drag.png", Vector2(22, 24)],
	Input.CURSOR_CROSS: ["res://assets/ui/cursors/target.png", Vector2(24, 24)],
	Input.CURSOR_FORBIDDEN: ["res://assets/ui/cursors/forbidden.png", Vector2(23, 24)],
}

var registered_shapes: Array[int] = []

func _ready() -> void:
	for shape in CURSORS:
		var entry: Array = CURSORS[shape]
		var texture := load(entry[0]) as Texture2D
		if texture == null:
			push_error("Missing cursor texture: " + str(entry[0]))
			continue
		if DisplayServer.get_name() != "headless":
			Input.set_custom_mouse_cursor(texture, shape, entry[1])
			registered_shapes.append(shape)
	get_tree().node_added.connect(_on_node_added)

func _exit_tree() -> void:
	for shape in registered_shapes:
		Input.set_custom_mouse_cursor(null, shape)
	registered_shapes.clear()

func _on_node_added(node: Node) -> void:
	if node is BaseButton and node.mouse_default_cursor_shape == Control.CURSOR_ARROW:
		node.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND

static func card_shape(has_card: bool, display_only: bool, waiting: bool, targeting: bool, eligible: bool, draggable: bool, activatable: bool) -> int:
	if not has_card or display_only:
		return Control.CURSOR_ARROW
	if targeting:
		return Control.CURSOR_CROSS if eligible else Control.CURSOR_FORBIDDEN
	if waiting:
		return Control.CURSOR_ARROW
	if draggable:
		return Control.CURSOR_CAN_DROP
	if activatable:
		return Control.CURSOR_POINTING_HAND
	return Control.CURSOR_ARROW
