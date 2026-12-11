extends Node

const SETTINGS_PATH := "user://settings.cfg"
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

var smart_pass = true
var smart_select = true
var screen_size = Vector2(0,0)
var card_height = 3.5/17
var card_aspect_ratio = 2.5/3.5
var square_card_height = 2.5/17
var animation_speed: int = MotionTokens.SPEED_NORMAL
var sfx_volume: float = 40.0

func _ready() -> void:
	load_settings()

func set_animation_speed(mode: int, persist := true) -> void:
	animation_speed = clampi(mode, MotionTokens.SPEED_NORMAL, MotionTokens.SPEED_REDUCED)
	if persist:
		save_settings()

func set_sfx_volume(value: float, persist := true) -> void:
	sfx_volume = clampf(value, 0.0, 100.0)
	_apply_sfx_volume(sfx_volume)
	if persist:
		save_settings()

func _apply_sfx_volume(value: float) -> void:
	var bus_index := AudioServer.get_bus_index("SFX")
	if bus_index < 0:
		return
	var muted := value <= 0.5
	AudioServer.set_bus_mute(bus_index, muted)
	if not muted:
		AudioServer.set_bus_volume_db(bus_index, linear_to_db(value / 100.0))

func save_settings(path: String = SETTINGS_PATH) -> int:
	var cfg := ConfigFile.new()
	cfg.load(path)
	cfg.set_value("audio", "sfx_volume", sfx_volume)
	cfg.set_value("motion", "animation_speed", animation_speed)
	return cfg.save(path)

func load_settings(path: String = SETTINGS_PATH) -> int:
	var cfg := ConfigFile.new()
	var err := cfg.load(path)
	if err != OK:
		var bus_index := AudioServer.get_bus_index("SFX")
		if bus_index >= 0:
			sfx_volume = 0.0 if AudioServer.is_bus_mute(bus_index) else clampf(db_to_linear(AudioServer.get_bus_volume_db(bus_index)) * 100.0, 0.0, 100.0)
		return err
	sfx_volume = clampf(float(cfg.get_value("audio", "sfx_volume", sfx_volume)), 0.0, 100.0)
	animation_speed = clampi(int(cfg.get_value("motion", "animation_speed", MotionTokens.SPEED_NORMAL)), MotionTokens.SPEED_NORMAL, MotionTokens.SPEED_REDUCED)
	_apply_sfx_volume(sfx_volume)
	return OK
