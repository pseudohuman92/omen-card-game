extends Control

const TouchInput = preload("res://src/Cards/TouchInput.gd")

var _sfx_slider: HSlider
var _sfx_value: Label
var _dimmer: ColorRect
var _dimmer_touch_index := -1
var _dimmer_touch_start := Vector2.ZERO

func _ready():
	_sfx_slider = find_child("SfxVolume", true, false) as HSlider
	_sfx_value = find_child("SfxValue", true, false) as Label
	_dimmer = find_child("Dimmer", true, false) as ColorRect
	if is_instance_valid(_sfx_slider):
		_sfx_slider.custom_minimum_size.y = maxf(_sfx_slider.custom_minimum_size.y, TouchInput.MIN_TOUCH_TARGET_SIZE)
	if is_instance_valid(_dimmer):
		_dimmer.gui_input.connect(_on_dimmer_input)
	var bus_index = AudioServer.get_bus_index("SFX")
	if bus_index >= 0:
		_sfx_slider.value = db_to_linear(AudioServer.get_bus_volume_db(bus_index)) * 100.0
	_update_sfx_value(_sfx_slider.value)

func _on_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event):
		_on_resume_pressed()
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
				_on_resume_pressed()
				accept_event()

func _on_sfx_volume_changed(value: float):
	var bus_index = AudioServer.get_bus_index("SFX")
	if bus_index >= 0:
		AudioServer.set_bus_volume_db(bus_index, linear_to_db(maxf(value / 100.0, 0.001)))
	_update_sfx_value(value)

func _update_sfx_value(value: float):
	if is_instance_valid(_sfx_value):
		_sfx_value.text = "%d%%" % roundi(value)

func _on_resume_pressed():
	SFX.play(&"ui_confirm")
	hide()

func _on_main_menu_pressed():
	SFX.play(&"ui_confirm")
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
