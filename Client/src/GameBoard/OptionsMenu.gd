extends Control

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const SOUND_ON_ICON = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_on_64.png")
const SOUND_OFF_ICON = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_off_64.png")

var _sfx_slider: HSlider
var _sfx_value: Label
var _sfx_icon: TextureRect
var _dimmer: ColorRect
var _dimmer_touch_index := -1
var _dimmer_touch_start := Vector2.ZERO

func _ready():
	_sfx_slider = find_child("SfxVolume", true, false) as HSlider
	_sfx_value = find_child("SfxValue", true, false) as Label
	_dimmer = find_child("Dimmer", true, false) as ColorRect
	var sfx_row := find_child("SfxRow", true, false) as HBoxContainer
	if is_instance_valid(sfx_row) and sfx_row.get_node_or_null("SfxIcon") == null:
		_sfx_icon = TextureRect.new()
		_sfx_icon.name = "SfxIcon"
		_sfx_icon.texture = SOUND_ON_ICON
		_sfx_icon.custom_minimum_size = Vector2(26, 26)
		_sfx_icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		_sfx_icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		_sfx_icon.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		_sfx_icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
		sfx_row.add_child(_sfx_icon)
		sfx_row.move_child(_sfx_icon, 0)
	if is_instance_valid(_sfx_slider):
		_sfx_slider.custom_minimum_size.y = maxf(_sfx_slider.custom_minimum_size.y, TouchInput.MIN_TOUCH_TARGET_SIZE)
	if is_instance_valid(_dimmer):
		_dimmer.gui_input.connect(_on_dimmer_input)
	var bus_index = AudioServer.get_bus_index("SFX")
	if bus_index >= 0:
		_sfx_slider.value = 0.0 if AudioServer.is_bus_mute(bus_index) else db_to_linear(AudioServer.get_bus_volume_db(bus_index)) * 100.0
	_update_sfx_value(_sfx_slider.value)

func _on_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		SFX.play(&"ui_cancel")
		hide()
		accept_event()
		return
	if event is InputEventScreenTouch:
		if event.pressed:
			if _dimmer_touch_index == -1:
				_dimmer_touch_index = event.index
				_dimmer_touch_start = event.position
		elif event.index == _dimmer_touch_index:
			var start_pos := _dimmer_touch_start
			_dimmer_touch_index = -1
			if not TouchInput.is_touch_canceled(event) and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD:
				SFX.play(&"ui_cancel")
				hide()
				accept_event()

func _on_sfx_volume_changed(value: float):
	var bus_index = AudioServer.get_bus_index("SFX")
	if bus_index >= 0:
		var muted := value <= 0.5
		AudioServer.set_bus_mute(bus_index, muted)
		if not muted:
			AudioServer.set_bus_volume_db(bus_index, linear_to_db(value / 100.0))
	_update_sfx_value(value)

func _update_sfx_value(value: float):
	if is_instance_valid(_sfx_value):
		_sfx_value.text = "%d%%" % roundi(value)
	if is_instance_valid(_sfx_icon):
		_sfx_icon.texture = SOUND_OFF_ICON if value <= 0.5 else SOUND_ON_ICON

func _on_resume_pressed():
	SFX.play(&"ui_confirm")
	hide()

func _on_main_menu_pressed():
	SFX.play(&"ui_confirm")
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
