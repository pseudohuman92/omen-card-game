extends RefCounted
## Canonical client-side starter emote catalog, cooldown helper, and persistent
## Mute Opponent Emotes preference stored cleanly in user://settings.cfg (OMEN-EMOTES-001).

const SETTINGS_PATH := "user://settings.cfg"
const SETTINGS_SECTION := "emotes"
const KEY_MUTE_OPPONENT := "mute_opponent_emotes"

const MIN_COOLDOWN_MS := 1500
const BURST_WINDOW_MS := 10000
const MAX_BURST_COUNT := 4

# Literal res://assets/ paths are listed verbatim so Scripts/client_asset_audit.py
# verifies every starter sticker has a tracked client reference.
const STARTER_EMOTES: Array[Dictionary] = [
	{
		"id": "emote_salute",
		"label": "Salute",
		"faction": "AEGIS",
		"accent": Color("#E2BE6A"),
		"texture_path": "res://assets/ui/emotes/emote_salute.png",
	},
	{
		"id": "emote_well_played",
		"label": "Well Played",
		"faction": "COVENANT",
		"accent": Color("#C49CDC"),
		"texture_path": "res://assets/ui/emotes/emote_well_played.png",
	},
	{
		"id": "emote_thinking",
		"label": "Thinking",
		"faction": "PARALLAX",
		"accent": Color("#7CC0E4"),
		"texture_path": "res://assets/ui/emotes/emote_thinking.png",
	},
	{
		"id": "emote_shock",
		"label": "Shock",
		"faction": "ASH",
		"accent": Color("#E07870"),
		"texture_path": "res://assets/ui/emotes/emote_shock.png",
	},
	{
		"id": "emote_adapt",
		"label": "Adapt",
		"faction": "STRAIN",
		"accent": Color("#84C497"),
		"texture_path": "res://assets/ui/emotes/emote_adapt.png",
	},
	{
		"id": "emote_gg",
		"label": "Good Game",
		"faction": "NEUTRAL",
		"accent": Color("#C8A24B"),
		"texture_path": "res://assets/ui/emotes/emote_gg.png",
	},
]

static var _texture_cache := {}
static var _settings_path_override: String = ""

static func set_settings_path_override(path: String) -> void:
	_settings_path_override = path

static func active_settings_path(path: String = "") -> String:
	if not path.is_empty():
		return path
	if not _settings_path_override.is_empty():
		return _settings_path_override
	return SETTINGS_PATH

static func all_emotes() -> Array[Dictionary]:
	return STARTER_EMOTES

static func get_emote(emote_id: String) -> Dictionary:
	for entry in STARTER_EMOTES:
		if str(entry["id"]) == emote_id:
			return entry
	return {}

static func is_known(emote_id: String) -> bool:
	return not get_emote(emote_id).is_empty()

static func load_texture(emote_id: String) -> Texture2D:
	var entry := get_emote(emote_id)
	if entry.is_empty():
		return null
	var tex_path := str(entry["texture_path"])
	if _texture_cache.has(tex_path) and _texture_cache[tex_path] != null:
		return _texture_cache[tex_path] as Texture2D
	var tex := load(tex_path) as Texture2D
	if tex == null and FileAccess.file_exists(tex_path):
		var img := Image.load_from_file(ProjectSettings.globalize_path(tex_path))
		if img != null and not img.is_empty():
			tex = ImageTexture.create_from_image(img)
	if tex != null:
		_texture_cache[tex_path] = tex
	return tex

static func is_opponent_muted(path: String = "") -> bool:
	var target := active_settings_path(path)
	var cfg := ConfigFile.new()
	if cfg.load(target) != OK:
		return false
	return bool(cfg.get_value(SETTINGS_SECTION, KEY_MUTE_OPPONENT, false))

static func set_opponent_muted(muted: bool, path: String = "") -> int:
	var target := active_settings_path(path)
	var cfg := ConfigFile.new()
	cfg.load(target) # Preserve existing audio/motion/appearance sections.
	cfg.set_value(SETTINGS_SECTION, KEY_MUTE_OPPONENT, muted)
	return cfg.save(target)

static func prune_send_timestamps(timestamps: Array, now_ms: int) -> Array:
	var kept: Array = []
	for raw in timestamps:
		var ts := int(raw)
		if now_ms - ts < BURST_WINDOW_MS and ts <= now_ms:
			kept.append(ts)
	return kept

static func remaining_cooldown_ms(timestamps: Array, now_ms: int) -> int:
	var active := prune_send_timestamps(timestamps, now_ms)
	if active.is_empty():
		return 0
	var last_ts := int(active[active.size() - 1])
	var wait_ms := 0
	var since_last := now_ms - last_ts
	if since_last < MIN_COOLDOWN_MS:
		wait_ms = maxi(wait_ms, MIN_COOLDOWN_MS - since_last)
	if active.size() >= MAX_BURST_COUNT:
		var oldest := int(active[0])
		wait_ms = maxi(wait_ms, maxi(1, BURST_WINDOW_MS - (now_ms - oldest)))
	return wait_ms
