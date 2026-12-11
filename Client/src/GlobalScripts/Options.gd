extends Node

signal settings_changed

const SETTINGS_PATH := "user://settings.cfg"
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

var smart_pass: bool = true
var smart_select: bool = true
var action_log_visible_by_default: bool = false
var screen_size = Vector2(0, 0)
var card_height = 3.5 / 17
var card_aspect_ratio = 2.5 / 3.5
var square_card_height = 2.5 / 17
var animation_speed: int = MotionTokens.SPEED_NORMAL
var master_volume: float = 100.0
var master_muted: bool = false
var sfx_volume: float = 40.0
var sfx_muted: bool = false
var music_volume: float = 50.0
var music_muted: bool = false

func _ready() -> void:
	load_settings()

func set_animation_speed(mode: int, persist := true) -> void:
	animation_speed = clampi(mode, MotionTokens.SPEED_NORMAL, MotionTokens.SPEED_REDUCED)
	if persist:
		save_settings()
	settings_changed.emit()

func set_master_volume(value: float, persist := true) -> void:
	master_volume = clampf(value, 0.0, 100.0)
	if master_volume > 0.5 and master_muted:
		master_muted = false
	_apply_bus_audio("Master", master_volume, master_muted)
	if persist:
		save_settings()
	settings_changed.emit()

func set_master_muted(muted: bool, persist := true) -> void:
	master_muted = muted
	_apply_bus_audio("Master", master_volume, master_muted)
	if persist:
		save_settings()
	settings_changed.emit()

func set_sfx_volume(value: float, persist := true) -> void:
	sfx_volume = clampf(value, 0.0, 100.0)
	if sfx_volume > 0.5 and sfx_muted:
		sfx_muted = false
	_apply_bus_audio("SFX", sfx_volume, sfx_muted)
	if persist:
		save_settings()
	settings_changed.emit()

func set_sfx_muted(muted: bool, persist := true) -> void:
	sfx_muted = muted
	_apply_bus_audio("SFX", sfx_volume, sfx_muted)
	if persist:
		save_settings()
	settings_changed.emit()

func set_music_volume(value: float, persist := true) -> void:
	music_volume = clampf(value, 0.0, 100.0)
	if music_volume > 0.5 and music_muted:
		music_muted = false
	_apply_bus_audio("Music", music_volume, music_muted)
	if persist:
		save_settings()
	settings_changed.emit()

func set_music_muted(muted: bool, persist := true) -> void:
	music_muted = muted
	_apply_bus_audio("Music", music_volume, music_muted)
	if persist:
		save_settings()
	settings_changed.emit()

func set_smart_pass(enabled: bool, persist := true) -> void:
	smart_pass = enabled
	if persist:
		save_settings()
	settings_changed.emit()

func set_action_log_visible_by_default(enabled: bool, persist := true) -> void:
	action_log_visible_by_default = enabled
	if persist:
		save_settings()
	settings_changed.emit()

func _apply_all_audio() -> void:
	_apply_bus_audio("Master", master_volume, master_muted)
	_apply_bus_audio("SFX", sfx_volume, sfx_muted)
	_apply_bus_audio("Music", music_volume, music_muted)

func _apply_bus_audio(bus_name: String, value: float, muted: bool) -> void:
	var bus_index := AudioServer.get_bus_index(bus_name)
	if bus_index < 0:
		return
	var effective_mute := muted or value <= 0.5
	AudioServer.set_bus_mute(bus_index, effective_mute)
	if not effective_mute:
		AudioServer.set_bus_volume_db(bus_index, linear_to_db(value / 100.0))

func _read_bus_default(bus_name: String, fallback: float) -> float:
	var bus_index := AudioServer.get_bus_index(bus_name)
	if bus_index < 0:
		return fallback
	if AudioServer.is_bus_mute(bus_index):
		return 0.0
	return clampf(db_to_linear(AudioServer.get_bus_volume_db(bus_index)) * 100.0, 0.0, 100.0)

func save_settings(path: String = SETTINGS_PATH) -> int:
	var cfg := ConfigFile.new()
	cfg.load(path)
	cfg.set_value("audio", "master_volume", master_volume)
	cfg.set_value("audio", "master_muted", master_muted)
	cfg.set_value("audio", "sfx_volume", sfx_volume)
	cfg.set_value("audio", "sfx_muted", sfx_muted)
	cfg.set_value("audio", "music_volume", music_volume)
	cfg.set_value("audio", "music_muted", music_muted)
	cfg.set_value("motion", "animation_speed", animation_speed)
	cfg.set_value("ux", "smart_pass", smart_pass)
	cfg.set_value("ux", "action_log_visible_by_default", action_log_visible_by_default)
	return cfg.save(path)

func load_settings(path: String = SETTINGS_PATH) -> int:
	var cfg := ConfigFile.new()
	var err := cfg.load(path)
	if err != OK:
		master_volume = _read_bus_default("Master", master_volume)
		sfx_volume = _read_bus_default("SFX", sfx_volume)
		music_volume = _read_bus_default("Music", music_volume)
		master_muted = false
		sfx_muted = false
		music_muted = false
		animation_speed = MotionTokens.SPEED_NORMAL
		smart_pass = true
		action_log_visible_by_default = false
		_apply_all_audio()
		return err
	master_volume = clampf(float(cfg.get_value("audio", "master_volume", 100.0)), 0.0, 100.0)
	master_muted = bool(cfg.get_value("audio", "master_muted", false))
	sfx_volume = clampf(float(cfg.get_value("audio", "sfx_volume", sfx_volume)), 0.0, 100.0)
	sfx_muted = bool(cfg.get_value("audio", "sfx_muted", false))
	music_volume = clampf(float(cfg.get_value("audio", "music_volume", 50.0)), 0.0, 100.0)
	music_muted = bool(cfg.get_value("audio", "music_muted", false))
	animation_speed = clampi(int(cfg.get_value("motion", "animation_speed", MotionTokens.SPEED_NORMAL)), MotionTokens.SPEED_NORMAL, MotionTokens.SPEED_REDUCED)
	smart_pass = bool(cfg.get_value("ux", "smart_pass", true))
	action_log_visible_by_default = bool(cfg.get_value("ux", "action_log_visible_by_default", false))
	_apply_all_audio()
	settings_changed.emit()
	return OK
