extends RefCounted
class_name TutorialProgress

## Local tutorial progress persistence (DD-4: user://tutorial_progress.cfg).
## Decoupled from networking so server-side profile persistence can be layered later.

const DEFAULT_PATH := "user://tutorial_progress.cfg"
const SECTION := "tutorial"

const CHAPTERS := [
	{"id": "tutorial.ch1_basics", "index": 1, "title": "Board, Redraw & Turn Structure"},
	{"id": "tutorial.ch2_resources", "index": 2, "title": "Studying, Essence & Persistent Knowledge"},
	{"id": "tutorial.ch3_card_types", "index": 3, "title": "Units, Assets, Actions & Fast Timing"},
	{"id": "tutorial.ch4_combat", "index": 4, "title": "Combat, Shields & Combat Tricks"},
	{"id": "tutorial.ch5_transform", "index": 5, "title": "Transform & Five-Faction Identity"},
	{"id": "tutorial.ch6_victory", "index": 6, "title": "Victory, Defeat & Alternate Win Conditions"},
	{"id": "tutorial.ch7_skirmish", "index": 7, "title": "Graduation Skirmish (Guided Free-Play)"},
]

var _path: String
var _completed: Dictionary = {}
var _tutorial_complete := false
var _last_scenario_id := "tutorial.ch1_basics"


func _init(config_path: String = DEFAULT_PATH) -> void:
	_path = config_path
	load_progress()


func load_progress() -> void:
	_completed.clear()
	_tutorial_complete = false
	_last_scenario_id = CHAPTERS[0]["id"]
	var cfg := ConfigFile.new()
	if cfg.load(_path) != OK:
		return
	var saved: Variant = cfg.get_value(SECTION, "completed_chapters", [])
	if saved is Array:
		for entry in saved:
			var scenario_id := str(entry).strip_edges()
			if not scenario_id.is_empty():
				_completed[scenario_id] = true
	_tutorial_complete = bool(cfg.get_value(SECTION, "tutorial_complete", false))
	var last_id := str(cfg.get_value(SECTION, "last_scenario_id", CHAPTERS[0]["id"])).strip_edges()
	if not last_id.is_empty():
		_last_scenario_id = last_id


func save_progress() -> Error:
	var cfg := ConfigFile.new()
	var ids: Array = _completed.keys()
	ids.sort()
	cfg.set_value(SECTION, "completed_chapters", ids)
	cfg.set_value(SECTION, "tutorial_complete", _tutorial_complete)
	cfg.set_value(SECTION, "last_scenario_id", _last_scenario_id)
	return cfg.save(_path)


func is_chapter_completed(scenario_id: String) -> bool:
	return _completed.get(scenario_id, false)


func mark_chapter_completed(scenario_id: String) -> void:
	if scenario_id.is_empty():
		return
	_completed[scenario_id] = true
	save_progress()


func mark_tutorial_completed() -> void:
	_tutorial_complete = true
	save_progress()


func is_tutorial_completed() -> bool:
	return _tutorial_complete


func get_completed_chapters() -> Array:
	var ids: Array = _completed.keys()
	ids.sort()
	return ids


func get_last_scenario_id() -> String:
	return _last_scenario_id


func set_last_scenario_id(scenario_id: String) -> void:
	if scenario_id.is_empty():
		return
	_last_scenario_id = scenario_id
	save_progress()


func reset_progress() -> void:
	_completed.clear()
	_tutorial_complete = false
	_last_scenario_id = CHAPTERS[0]["id"]
	save_progress()
