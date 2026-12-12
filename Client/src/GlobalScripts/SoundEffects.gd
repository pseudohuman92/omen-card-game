extends Node
## Gameplay cues follow authoritative snapshots, not speculative button presses.

signal effect_played(effect: StringName)

const BUS_SFX := &"SFX"
const BUS_UI := &"SFX_UI"
const BUS_GAMEPLAY := &"SFX_Gameplay"
const BUS_STINGERS := &"SFX_Stingers"
const BUS_MUSIC := &"Music"

const GAMEPLAY_BASE_DB := 0.0
const STINGER_DUCK_DB := -3.5

const CUE_CONFIG: Dictionary = {
	# Category 1 — UI
	&"ui_confirm": {
		"streams": [
			preload("res://assets/audio/ui_confirm_01.wav"),
			preload("res://assets/audio/ui_confirm_02.wav"),
		],
		"bus": BUS_UI, "poly": 3, "cooldown_ms": 50, "pitch": 1.04, "vol_db": 0.8,
	},
	&"ui_cancel": {
		"streams": [
			preload("res://assets/audio/ui_cancel_01.wav"),
			preload("res://assets/audio/ui_cancel_02.wav"),
		],
		"bus": BUS_UI, "poly": 2, "cooldown_ms": 60, "pitch": 1.04, "vol_db": 0.8,
	},
	&"ui_error": {
		"streams": [
			preload("res://assets/audio/ui_error_01.wav"),
			preload("res://assets/audio/ui_error_02.wav"),
		],
		"bus": BUS_UI, "poly": 1, "cooldown_ms": 200, "pitch": 1.02, "vol_db": 0.5,
	},
	&"ui_hover": {
		"streams": [
			preload("res://assets/audio/ui_confirm_01.wav"),
			preload("res://assets/audio/ui_confirm_02.wav"),
		],
		"bus": BUS_UI, "poly": 2, "cooldown_ms": 80, "pitch": 1.03, "vol_db": 0.4, "base_db": -6.0,
	},
	&"emote_ping": {
		"streams": [
			preload("res://assets/audio/card_reveal_01.wav"),
			preload("res://assets/audio/card_reveal_02.wav"),
		],
		"bus": BUS_UI, "poly": 2, "cooldown_ms": 150, "pitch": 1.04, "vol_db": 0.5, "base_db": -2.0,
	},
	&"bo3_sideboard": {
		"streams": [
			preload("res://assets/audio/ability_activate_01.wav"),
			preload("res://assets/audio/ability_activate_02.wav"),
		],
		"bus": BUS_UI, "poly": 2, "cooldown_ms": 200, "pitch": 1.02, "vol_db": 0.5,
	},
	# Category 3 — Card Lifecycle
	&"card_draw": {
		"streams": [
			preload("res://assets/audio/card_draw_01.wav"),
			preload("res://assets/audio/card_draw_02.wav"),
			preload("res://assets/audio/card_draw_03.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 4, "cooldown_ms": 70, "pitch": 1.06, "vol_db": 1.2,
	},
	&"card_draw_opening": {
		"streams": [
			preload("res://assets/audio/card_draw_opening_01.wav"),
			preload("res://assets/audio/card_draw_opening_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 1, "cooldown_ms": 400, "pitch": 1.03, "vol_db": 0.6,
	},
	&"card_discard": {
		"streams": [
			preload("res://assets/audio/card_discard_01.wav"),
			preload("res://assets/audio/card_discard_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 80, "pitch": 1.06, "vol_db": 1.0,
	},
	&"card_reveal": {
		"streams": [
			preload("res://assets/audio/card_reveal_01.wav"),
			preload("res://assets/audio/card_reveal_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 100, "pitch": 1.02, "vol_db": 0.6,
	},
	# Category 4 — Resources + Restrained Faction Knowledge Accents
	&"study": {
		"streams": [
			preload("res://assets/audio/study_01.wav"),
			preload("res://assets/audio/study_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 150, "pitch": 1.015, "vol_db": 0.5,
	},
	&"knowledge_gain": {
		"streams": [
			preload("res://assets/audio/knowledge_gain_01.wav"),
			preload("res://assets/audio/knowledge_gain_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 120, "pitch": 1.015, "vol_db": 0.5,
	},
	&"knowledge_gain_parallax": {
		"streams": [preload("res://assets/audio/knowledge_gain_parallax.wav")],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 120, "pitch": 1.015, "vol_db": 0.5,
	},
	&"knowledge_gain_strain": {
		"streams": [preload("res://assets/audio/knowledge_gain_strain.wav")],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 120, "pitch": 1.015, "vol_db": 0.5,
	},
	&"knowledge_gain_covenant": {
		"streams": [preload("res://assets/audio/knowledge_gain_covenant.wav")],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 120, "pitch": 1.015, "vol_db": 0.5,
	},
	&"knowledge_gain_ash": {
		"streams": [preload("res://assets/audio/knowledge_gain_ash.wav")],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 120, "pitch": 1.015, "vol_db": 0.5,
	},
	&"knowledge_gain_aegis": {
		"streams": [preload("res://assets/audio/knowledge_gain_aegis.wav")],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 120, "pitch": 1.015, "vol_db": 0.5,
	},
	&"debt_incur": {
		"streams": [preload("res://assets/audio/debt_incur.wav")],
		"bus": BUS_GAMEPLAY, "poly": 1, "cooldown_ms": 250, "pitch": 1.01, "vol_db": 0.4,
	},
	# Category 5 — Card Plays
	&"card_play_unit": {
		"streams": [
			preload("res://assets/audio/card_play_unit_01.wav"),
			preload("res://assets/audio/card_play_unit_02.wav"),
			preload("res://assets/audio/card_play_unit_03.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 80, "pitch": 1.06, "vol_db": 1.2,
	},
	# Backwards-compatible alias for generic/untyped card plays.
	&"card_play": {
		"streams": [
			preload("res://assets/audio/card_play_unit_01.wav"),
			preload("res://assets/audio/card_play_unit_02.wav"),
			preload("res://assets/audio/card_play_unit_03.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 80, "pitch": 1.06, "vol_db": 1.2,
	},
	&"card_play_asset": {
		"streams": [
			preload("res://assets/audio/card_play_asset_01.wav"),
			preload("res://assets/audio/card_play_asset_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 80, "pitch": 1.05, "vol_db": 1.0,
	},
	&"card_play_action": {
		"streams": [
			preload("res://assets/audio/card_play_action_01.wav"),
			preload("res://assets/audio/card_play_action_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 80, "pitch": 1.05, "vol_db": 1.0,
	},
	&"card_play_fast": {
		"streams": [
			preload("res://assets/audio/card_play_fast_01.wav"),
			preload("res://assets/audio/card_play_fast_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 80, "pitch": 1.04, "vol_db": 0.8,
	},
	&"ability_activate": {
		"streams": [
			preload("res://assets/audio/ability_activate_01.wav"),
			preload("res://assets/audio/ability_activate_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 80, "pitch": 1.03, "vol_db": 0.7,
	},
	# Category 6 — Combat, Shield, Damage & Death
	&"attack": {
		"streams": [
			preload("res://assets/audio/attack_01.wav"),
			preload("res://assets/audio/attack_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 90, "pitch": 1.05, "vol_db": 1.0,
	},
	&"block_declare": {
		"streams": [
			preload("res://assets/audio/block_declare_01.wav"),
			preload("res://assets/audio/block_declare_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 90, "pitch": 1.05, "vol_db": 1.0,
	},
	&"shrapnel_blast": {
		"streams": [
			preload("res://assets/audio/combat_clash_01.wav"),
			preload("res://assets/audio/damage_01.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 120, "pitch": 1.08, "vol_db": 1.0,
	},
	&"combat_clash": {
		"streams": [
			preload("res://assets/audio/combat_clash_01.wav"),
			preload("res://assets/audio/combat_clash_02.wav"),
			preload("res://assets/audio/combat_clash_03.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 4, "cooldown_ms": 100, "pitch": 1.06, "vol_db": 1.2,
	},
	&"shield_absorb": {
		"streams": [
			preload("res://assets/audio/shield_absorb_01.wav"),
			preload("res://assets/audio/shield_absorb_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 90, "pitch": 1.03, "vol_db": 0.8,
	},
	&"shield_break": {
		"streams": [
			preload("res://assets/audio/shield_break_01.wav"),
			preload("res://assets/audio/shield_break_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 2, "cooldown_ms": 120, "pitch": 1.04, "vol_db": 0.8,
	},
	&"damage_unit": {
		"streams": [
			preload("res://assets/audio/damage_unit_01.wav"),
			preload("res://assets/audio/damage_unit_02.wav"),
			preload("res://assets/audio/damage_unit_03.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 4, "cooldown_ms": 90, "pitch": 1.06, "vol_db": 1.2,
	},
	&"damage": {
		"streams": [
			preload("res://assets/audio/damage_01.wav"),
			preload("res://assets/audio/damage_02.wav"),
			preload("res://assets/audio/damage_03.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 110, "pitch": 1.06, "vol_db": 1.2,
	},
	&"unit_death": {
		"streams": [
			preload("res://assets/audio/unit_death_01.wav"),
			preload("res://assets/audio/unit_death_02.wav"),
		],
		"bus": BUS_GAMEPLAY, "poly": 3, "cooldown_ms": 120, "pitch": 1.05, "vol_db": 1.0,
	},
	# Category 7 — Transform & Alternate Victory Stingers
	&"transform_unit": {
		"streams": [
			preload("res://assets/audio/transform_unit_01.ogg"),
			preload("res://assets/audio/transform_unit_02.ogg"),
		],
		"bus": BUS_STINGERS, "poly": 2, "cooldown_ms": 250, "pitch": 1.01, "vol_db": 0.4,
	},
	&"transform_asset": {
		"streams": [
			preload("res://assets/audio/transform_asset_01.ogg"),
			preload("res://assets/audio/transform_asset_02.ogg"),
		],
		"bus": BUS_STINGERS, "poly": 2, "cooldown_ms": 250, "pitch": 1.01, "vol_db": 0.4,
	},
	&"alt_victory_generic": {
		"streams": [preload("res://assets/audio/alt_victory_generic.ogg")],
		"bus": BUS_STINGERS, "poly": 1, "cooldown_ms": 1000, "pitch": 1.0, "vol_db": 0.0,
	},
	&"rank_promotion": {
		"streams": [
			preload("res://assets/audio/transform_asset_01.ogg"),
			preload("res://assets/audio/transform_asset_02.ogg"),
		],
		"bus": BUS_STINGERS, "poly": 1, "cooldown_ms": 600, "pitch": 1.01, "vol_db": 0.2,
	},
	&"tournament_trophy": {
		"streams": [preload("res://assets/audio/alt_victory_generic.ogg")],
		"bus": BUS_STINGERS, "poly": 1, "cooldown_ms": 1000, "pitch": 1.0, "vol_db": 0.0,
	},
	# Category 8 — Turn Transitions
	&"turn_start_player": {
		"streams": [preload("res://assets/audio/turn_start_player.wav")],
		"bus": BUS_GAMEPLAY, "poly": 1, "cooldown_ms": 300, "pitch": 1.01, "vol_db": 0.4,
	},
	&"turn_start_opponent": {
		"streams": [preload("res://assets/audio/turn_start_opponent.wav")],
		"bus": BUS_GAMEPLAY, "poly": 1, "cooldown_ms": 300, "pitch": 1.01, "vol_db": 0.4,
	},
	&"turn_end": {
		"streams": [preload("res://assets/audio/turn_end.wav")],
		"bus": BUS_GAMEPLAY, "poly": 1, "cooldown_ms": 300, "pitch": 1.01, "vol_db": 0.4,
	},
	# Category 9 — Match End Stingers
	&"victory": {
		"streams": [preload("res://assets/audio/victory.ogg")],
		"bus": BUS_STINGERS, "poly": 1, "cooldown_ms": 1000, "pitch": 1.0, "vol_db": 0.0,
	},
	&"defeat": {
		"streams": [preload("res://assets/audio/defeat.ogg")],
		"bus": BUS_STINGERS, "poly": 1, "cooldown_ms": 1000, "pitch": 1.0, "vol_db": 0.0,
	},
}

const MUSIC_TRACK_PATH := "res://assets/music/omen_dead_signal.ogg"
const MUSIC_TRACK_STREAM: AudioStream = preload("res://assets/music/omen_dead_signal.ogg")

# Backwards-compatible public catalog dictionary (keys -> primary stream/randomizer).
var SOUNDS: Dictionary = {}

var _players: Dictionary = {}
var _music_player: AudioStreamPlayer = null
var _music_released := false
var _previous: Dictionary = {}
var _finished_game := ""
var _last_played_msec: Dictionary = {}
var _board_damage_presentation_active := false
var _duck_tween: Tween = null
var _focus_muted := false
var _user_master_mute := false

func _ready():
	_ensure_bus_layout()
	for effect in CUE_CONFIG:
		var cfg: Dictionary = CUE_CONFIG[effect]
		var stream := _build_stream(cfg)
		SOUNDS[effect] = stream
		var player := AudioStreamPlayer.new()
		player.stream = stream
		player.bus = cfg.get("bus", BUS_SFX)
		player.max_polyphony = int(cfg.get("poly", 3))
		player.volume_db = float(cfg.get("base_db", 0.0))
		add_child(player)
		_players[effect] = player
	_setup_music_player()
	if DisplayServer.get_name() != "headless":
		start_music()

func _setup_music_player() -> void:
	if is_instance_valid(_music_player):
		return
	_music_player = AudioStreamPlayer.new()
	_music_player.name = "BackgroundMusicPlayer"
	_music_player.bus = BUS_MUSIC
	_music_player.stream = MUSIC_TRACK_STREAM
	if _music_player.stream is AudioStreamOggVorbis:
		(_music_player.stream as AudioStreamOggVorbis).loop = true
	add_child(_music_player)

func start_music() -> void:
	if _music_released:
		return
	_setup_music_player()
	if is_instance_valid(_music_player) and _music_player.stream != null and not _music_player.playing:
		_music_player.play()

func stop_music() -> void:
	if is_instance_valid(_music_player):
		_music_player.stop()

func is_music_playing() -> bool:
	return is_instance_valid(_music_player) and _music_player.playing

func get_music_player() -> AudioStreamPlayer:
	return _music_player

func _ensure_bus_layout() -> void:
	# Default layout comes from Client/default_bus_layout.tres; add defensive fallback
	# if a test scene runs without the project bus layout loaded.
	if AudioServer.get_bus_effect_count(0) == 0:
		var limiter := AudioEffectLimiter.new()
		limiter.ceiling_db = -1.0
		limiter.threshold_db = -2.0
		limiter.soft_clip_db = 2.0
		AudioServer.add_bus_effect(0, limiter)
	_ensure_bus(BUS_SFX, &"Master", -4.0)
	_ensure_bus(BUS_UI, BUS_SFX, -2.0)
	_ensure_bus(BUS_GAMEPLAY, BUS_SFX, GAMEPLAY_BASE_DB)
	_ensure_bus(BUS_STINGERS, BUS_SFX, 0.0)
	_ensure_bus(BUS_MUSIC, &"Master", -6.0)

func _ensure_bus(bus_name: StringName, send_to: StringName, volume_db: float) -> void:
	if AudioServer.get_bus_index(bus_name) != -1:
		return
	AudioServer.add_bus()
	var idx := AudioServer.bus_count - 1
	AudioServer.set_bus_name(idx, bus_name)
	AudioServer.set_bus_send(idx, send_to)
	AudioServer.set_bus_volume_db(idx, volume_db)

func _build_stream(cfg: Dictionary) -> AudioStream:
	var streams: Array = cfg.get("streams", [])
	var randomizer := AudioStreamRandomizer.new()
	randomizer.playback_mode = (
		AudioStreamRandomizer.PLAYBACK_RANDOM_NO_REPEATS
		if streams.size() >= 3
		else AudioStreamRandomizer.PLAYBACK_RANDOM
	)
	randomizer.random_pitch = float(cfg.get("pitch", 1.0))
	randomizer.random_volume_offset_db = float(cfg.get("vol_db", 0.0))
	for i in range(streams.size()):
		randomizer.add_stream(i, streams[i])
	return randomizer

func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_FOCUS_OUT or what == NOTIFICATION_APPLICATION_PAUSED:
		if not _focus_muted:
			_user_master_mute = AudioServer.is_bus_mute(0)
			_focus_muted = true
			AudioServer.set_bus_mute(0, true)
	elif what == NOTIFICATION_APPLICATION_FOCUS_IN or what == NOTIFICATION_APPLICATION_RESUMED:
		if _focus_muted:
			_focus_muted = false
			AudioServer.set_bus_mute(0, _user_master_mute)

func set_board_damage_presentation_active(active: bool) -> void:
	_board_damage_presentation_active = active

func is_board_damage_presentation_active() -> bool:
	return _board_damage_presentation_active

func clear_cooldowns() -> void:
	_last_played_msec.clear()

func play(effect: StringName, ignore_cooldown: bool = false) -> void:
	if not _players.has(effect):
		return
	var player: AudioStreamPlayer = _players[effect]
	if player.stream == null:
		return
	var now_msec := Time.get_ticks_msec()
	var cooldown_ms := int(CUE_CONFIG.get(effect, {}).get("cooldown_ms", 0))
	if not ignore_cooldown and cooldown_ms > 0 and _last_played_msec.has(effect):
		if now_msec - int(_last_played_msec[effect]) < cooldown_ms:
			return
	_last_played_msec[effect] = now_msec
	player.play()
	if CUE_CONFIG.get(effect, {}).get("bus", BUS_SFX) == BUS_STINGERS:
		_duck_gameplay_for_stinger()
	effect_played.emit(effect)

func _duck_gameplay_for_stinger() -> void:
	var bus_idx := AudioServer.get_bus_index(BUS_GAMEPLAY)
	if bus_idx < 0 or not is_inside_tree():
		return
	if is_instance_valid(_duck_tween):
		_duck_tween.kill()
	_duck_tween = create_tween()
	_duck_tween.tween_method(
		func(db: float): AudioServer.set_bus_volume_db(bus_idx, db),
		AudioServer.get_bus_volume_db(bus_idx),
		GAMEPLAY_BASE_DB + STINGER_DUCK_DB,
		0.06
	)
	_duck_tween.tween_interval(0.80)
	_duck_tween.tween_method(
		func(db: float): AudioServer.set_bus_volume_db(bus_idx, db),
		GAMEPLAY_BASE_DB + STINGER_DUCK_DB,
		GAMEPLAY_BASE_DB,
		0.40
	)

# Application/test shutdown only; match reset intentionally keeps menu audio alive.
func release_playback() -> void:
	_music_released = true
	if is_instance_valid(_duck_tween):
		_duck_tween.kill()
		_duck_tween = null
	var gameplay_idx := AudioServer.get_bus_index(BUS_GAMEPLAY)
	if gameplay_idx >= 0:
		AudioServer.set_bus_volume_db(gameplay_idx, GAMEPLAY_BASE_DB)
	if is_instance_valid(_music_player):
		_music_player.stop()
		_music_player.stream = null
	for player in _players.values():
		player.stop()
		player.stream = null
	_previous.clear()
	_last_played_msec.clear()
	_finished_game = ""
	_board_damage_presentation_active = false

func _exit_tree() -> void:
	release_playback()
	_players.clear()

func reset_match() -> void:
	_previous.clear()
	_last_played_msec.clear()
	_finished_game = ""
	_board_damage_presentation_active = false
	for effect in _players:
		# Let the menu click finish when it opens a new match.
		if effect != &"ui_confirm":
			_players[effect].stop()

func finish_match(game_id: String, won: bool, reason: int = 0) -> void:
	if game_id == _finished_game:
		return
	_finished_game = game_id
	if won:
		if reason == GS.ServerGameMessages.GameEndReason.GAME_END_ALT_VICTORY:
			play(&"alt_victory_generic", true)
		else:
			play(&"victory", true)
	else:
		play(&"defeat", true)

func observe(state) -> void:
	if state == null or state.get_player() == null or state.get_opponent() == null:
		return
	var current := _snapshot(state)
	if _previous.is_empty() or current.id != _previous.id:
		_finished_game = ""
		if not current.hand.is_empty():
			play(&"card_draw_opening")
	else:
		if _has_new_ids(current.hand, _previous.hand) and current.deck < _previous.deck:
			play(&"card_draw")
		if _moved_any(current.player_discard, _previous.hand):
			play(&"card_discard")
		# A card resolving from stack to battlefield is one play, not two.
		var new_table_ids := _new_ids(current.table, _previous.table)
		if not new_table_ids.is_empty():
			play(_card_play_cue(current.table_types, new_table_ids))
		if current.study > _previous.study:
			play(&"study")
		var gained_knowledge := _knowledge_gained_factions(current.knowledge, _previous.knowledge)
		if not gained_knowledge.is_empty():
			play(_knowledge_cue(gained_knowledge))
		if _has_new_ids(current.attackers, _previous.attackers):
			play(&"attack")
		var new_blockers := _new_ids(current.blockers, _previous.blockers)
		if not new_blockers.is_empty():
			play(&"block_declare")
			if _detect_shrapnel_trigger(new_blockers, current.blocker_targets, current.shrapnel_values):
				play(&"shrapnel_blast")
		if _detect_unit_death(current.all_discards, _previous.play_types):
			play(&"unit_death")
		var transform_cue := _detect_transform(current.transformed, _previous.transformed, current.play_types)
		if transform_cue != &"":
			play(transform_cue)
		# Visual matches delegate hit/shield audio to BoardDamagePresentation.play() to avoid double-triggering.
		if not _board_damage_presentation_active:
			_observe_headless_damage_and_shield(current, _previous)
		if current.turn != _previous.turn:
			play(_turn_cue(current.turn, current.player_id, current.opponent_id))
	_previous = current

func _detect_shrapnel_trigger(new_blockers: Array, blocker_targets: Dictionary, shrapnel_values: Dictionary) -> bool:
	for blk_id in new_blockers:
		var target_atk: String = str(blocker_targets.get(blk_id, ""))
		if not target_atk.is_empty() and int(shrapnel_values.get(target_atk, 0)) > 0:
			return true
	return false

func _observe_headless_damage_and_shield(current: Dictionary, previous: Dictionary) -> void:
	var player_hp_drop: bool = current.health < previous.health
	var opp_hp_drop: bool = current.opponent_health < previous.opponent_health
	if player_hp_drop or opp_hp_drop:
		play(&"damage")
		return
	var player_shield_drop: bool = current.shield < previous.shield
	var opp_shield_drop: bool = current.opponent_shield < previous.opponent_shield
	if player_shield_drop or opp_shield_drop:
		var broke: bool = (player_shield_drop and current.shield <= 0) or (opp_shield_drop and current.opponent_shield <= 0)
		play(&"shield_break" if broke else &"shield_absorb")

func _turn_cue(turn_player: String, player_id: String, opponent_id: String) -> StringName:
	if not player_id.is_empty() and turn_player == player_id:
		return &"turn_start_player"
	if not opponent_id.is_empty() and turn_player == opponent_id:
		return &"turn_start_opponent"
	return &"turn_end"

func _card_play_cue(table_types: Dictionary, new_ids: Array) -> StringName:
	for id in new_ids:
		var types: Array = table_types.get(id, [])
		if types.has("Fast"):
			return &"card_play_fast"
	for id in new_ids:
		var types: Array = table_types.get(id, [])
		if types.has("Ability"):
			return &"ability_activate"
		if types.has("Action"):
			return &"card_play_action"
		if types.has("Asset"):
			return &"card_play_asset"
		if types.has("Unit"):
			return &"card_play_unit"
	return &"card_play"

func _knowledge_gained_factions(current: Dictionary, previous: Dictionary) -> Array:
	var gained: Array = []
	for k in current:
		if int(current[k]) > int(previous.get(k, 0)):
			gained.append(k)
	return gained

func _knowledge_cue(factions: Array) -> StringName:
	if factions.size() == 1:
		match int(factions[0]):
			GS.Types.Knowledge.BLUE:
				return &"knowledge_gain_parallax"
			GS.Types.Knowledge.GREEN:
				return &"knowledge_gain_strain"
			GS.Types.Knowledge.PURPLE:
				return &"knowledge_gain_covenant"
			GS.Types.Knowledge.RED:
				return &"knowledge_gain_ash"
			GS.Types.Knowledge.YELLOW:
				return &"knowledge_gain_aegis"
	return &"knowledge_gain"

func _detect_unit_death(current_discards: Array, previous_play_types: Dictionary) -> bool:
	for id in current_discards:
		if previous_play_types.has(id):
			var types: Array = previous_play_types[id]
			if types.has("Unit"):
				return true
	return false

func _detect_transform(current_tf: Dictionary, previous_tf: Dictionary, current_play_types: Dictionary) -> StringName:
	for id in current_tf:
		if current_tf[id] and previous_tf.has(id) and not previous_tf[id]:
			var types: Array = current_play_types.get(id, [])
			if types.has("Asset"):
				return &"transform_asset"
			return &"transform_unit"
	return &""

func _moved_any(target_zone: Array, previous_source_zone: Array) -> bool:
	for id in target_zone:
		if id in previous_source_zone:
			return true
	return false

func _new_ids(current: Array, previous: Array) -> Array:
	var added: Array = []
	for id in current:
		if id not in previous:
			added.append(id)
	return added

func _has_new_ids(current: Array, previous: Array) -> bool:
	return current.any(func(id): return id not in previous)

func _ids(cards) -> Array:
	return cards.map(func(card): return card.get_id())

func _knowledge_map(player) -> Dictionary:
	var result := {}
	for group in player.get_knowledgePool():
		var k: int = int(group.get_knowledge())
		result[k] = int(result.get(k, 0)) + int(group.get_count())
	return result

func _snapshot(state) -> Dictionary:
	var player = state.get_player()
	var opponent = state.get_opponent()
	var table_cards: Array = []
	table_cards.append_array(state.get_stack())
	table_cards.append_array(player.get_play())
	table_cards.append_array(opponent.get_play())
	var table_types := {}
	for card in table_cards:
		table_types[card.get_id()] = card.get_types().duplicate()
	var play_types := {}
	var transformed := {}
	var shrapnel_values := {}
	var blocker_targets := {}
	for card in player.get_play() + opponent.get_play():
		var cid := str(card.get_id())
		play_types[cid] = card.get_types().duplicate()
		var tf = card.get_transforming()
		if tf != null:
			transformed[cid] = bool(tf.get_transformed())
		for nk in card.get_numberedKeywords():
			if str(nk.get_name()) == "Shrapnel" and int(nk.get_value()) > 0:
				shrapnel_values[cid] = int(nk.get_value())
		var combat = card.get_combat()
		if combat != null:
			var blk_atk := str(combat.get_blockedAttacker())
			if not blk_atk.is_empty():
				blocker_targets[cid] = blk_atk
	var player_discard := _ids(player.get_discardPile())
	var opponent_discard := _ids(opponent.get_discardPile())
	# Copy scalars and IDs: protobuf objects can be mutated in place.
	return {
		"id": state.get_id(),
		"player_id": player.get_id(),
		"opponent_id": opponent.get_id(),
		"hand": _ids(player.get_hand()),
		"deck": player.get_deckSize(),
		"table": _ids(table_cards),
		"table_types": table_types,
		"play_types": play_types,
		"transformed": transformed,
		"shrapnel_values": shrapnel_values,
		"blocker_targets": blocker_targets,
		"player_discard": player_discard,
		"all_discards": player_discard + opponent_discard,
		"study": player.get_maxEnergy(),
		"knowledge": _knowledge_map(player),
		"attackers": state.get_attackers().duplicate(),
		"blockers": state.get_blockers().duplicate(),
		"health": player.get_health(),
		"opponent_health": opponent.get_health(),
		"shield": player.get_shield(),
		"opponent_shield": opponent.get_shield(),
		"turn": state.get_turnPlayer(),
	}
