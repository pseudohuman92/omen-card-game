extends Control

# Called when the node enters the scene tree for the first time.
func _ready():
	O.screen_size = get_viewport_rect().size
	set_size(O.screen_size)
	O.apply_current_theme(self)

func _handle_back_action() -> void:
	if is_instance_valid(GS.bigger_popup) and GS.bigger_popup.visible:
		GS.close_bigger_popup()
		return
	if GS.popup_discard_pile:
		if SS.select_from_type == null:
			if not SS.selection_id.is_empty():
				SS.clear_selection_data()
			GS.clear_popup()
		return
	var scene = get_tree().current_scene
	if not GS.connection_error.is_empty() and (scene == null or scene.name != "MainMenu"):
		GS.connection_error = ""
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
		return
	var options: Control = null
	if scene:
		options = scene.find_child("OptionsOverlay", true, false) as Control
	if options:
		options.visible = not options.visible
	elif scene == null or scene.name != "MainMenu":
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		_handle_back_action()

func _input(event):
	if event is InputEventKey and event.pressed and not event.echo and event.keycode == KEY_ESCAPE:
		get_viewport().set_input_as_handled()
		_handle_back_action()
