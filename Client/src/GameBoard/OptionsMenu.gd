extends Control

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const OptionsPanelBuilder = preload("res://src/GlobalScripts/OptionsPanelBuilder.gd")

var _sfx_slider: HSlider
var _sfx_value: Label
var _anim_speed_option: OptionButton
var _options_panel: Control
var _dimmer: ColorRect
var _options_refs: Dictionary = {}
var _dimmer_touch_index := -1
var _dimmer_touch_start := Vector2.ZERO

func _ready():
	_sfx_slider = find_child("SfxVolume", true, false) as HSlider
	_sfx_value = find_child("SfxValue", true, false) as Label
	_dimmer = find_child("Dimmer", true, false) as ColorRect
	_options_panel = find_child("OptionsPanel", true, false) as Control
	var sfx_row := find_child("SfxRow", true, false) as HBoxContainer
	if is_instance_valid(_options_panel):
		_options_panel.custom_minimum_size.x = maxf(_options_panel.custom_minimum_size.x, 600.0)
	_options_refs = OptionsPanelBuilder.build(sfx_row, _sfx_slider, _sfx_value, 22)
	_anim_speed_option = _options_refs.get("anim_speed_option") as OptionButton
	O.apply_current_theme(self)
	if is_instance_valid(_dimmer):
		_dimmer.gui_input.connect(_on_dimmer_input)
	visibility_changed.connect(_on_visibility_changed)
	if not O.settings_changed.is_connected(_sync_from_options):
		O.settings_changed.connect(_sync_from_options)
	_sync_from_options()

func _exit_tree() -> void:
	if O.settings_changed.is_connected(_sync_from_options):
		O.settings_changed.disconnect(_sync_from_options)

func _sync_from_options() -> void:
	OptionsPanelBuilder.sync(_options_refs)

func _on_visibility_changed() -> void:
	if visible:
		O.apply_current_theme(self)
		_sync_from_options()
		MotionTokens.animate_modal_open(self, _dimmer, _options_panel, 0.18)

func _on_animation_speed_selected(index: int) -> void:
	O.set_animation_speed(index)
	SFX.play(&"ui_confirm")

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
	O.set_sfx_volume(value)
	_update_sfx_value(value)

func _update_sfx_value(value: float):
	if is_instance_valid(_sfx_value):
		_sfx_value.text = "MUTE" if O.sfx_muted else "%d%%" % roundi(value)

func _on_resume_pressed():
	SFX.play(&"ui_confirm")
	hide()

func _on_main_menu_pressed():
	SFX.play(&"ui_confirm")
	get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
