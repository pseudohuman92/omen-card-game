extends RefCounted
## Schedule damage effects on the board-owned tween and dispatch presentation callbacks.

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

static func schedule(board: Node, state, previous_state, values, panels, play_event: Callable, skip_collisions: bool = false):
	var result = preload("res://src/GameBoard/BoardDamageEvents.gd").collect(state, previous_state, values, panels)
	var damage_events: Array[Dictionary] = result.events
	if skip_collisions:
		damage_events = damage_events.filter(func(event): return event.kind != "collision")
	if not damage_events.is_empty():
		var stagger := MotionTokens.duration(MotionTokens.DAMAGE_STAGGER)
		if stagger <= 0.0:
			for damage_event in damage_events:
				play_event.call(damage_event)
		else:
			var sequence := board.create_tween()
			for damage_event in damage_events:
				sequence.tween_callback(play_event.bind(damage_event))
				sequence.tween_interval(stagger)
	return result.values

static func _sound_for_event(event: Dictionary) -> StringName:
	var kind: String = str(event.get("kind", ""))
	if kind in ["player_heal", "card_heal", "player_shield_gain", "card_shield_gain"]:
		return &""
	if kind == "collision":
		return &"combat_clash"
	var shield_before: int = int(event.get("shield_before", 0))
	var shield_after: int = int(event.get("shield_after", 0))
	var health_before: int = int(event.get("health_before", 0))
	var health_after: int = int(event.get("health_after", 0))
	if shield_after < shield_before and health_after >= health_before:
		return &"shield_break" if shield_after <= 0 else &"shield_absorb"
	if kind == "player":
		return &"damage"
	return &"damage_unit"

static func play(event: Dictionary, find_view: Callable, flash: Callable, impact: Callable, impact_at: Callable, vfx_host: Node = null, vfx_overlay: Control = null) -> void:
	# Exclusive SFX ownership (OMEN-AUDIO-002): emit at most one sound per event.
	var sound := _sound_for_event(event)
	if not sound.is_empty():
		SFX.play(sound)
	var kind: String = str(event.get("kind", ""))
	if kind == "collision":
		var attacker: Control = find_view.call(event.source)
		var blocker: Control = find_view.call(event.target)
		if is_instance_valid(attacker) and is_instance_valid(blocker):
			var attacker_target := blocker.get_global_rect().get_center()
			var blocker_target := attacker.get_global_rect().get_center()
			_apply_unit_hit_vfx(vfx_host, vfx_overlay, attacker, flash,
				int(event.get("source_hp_delta", -1)), int(event.get("source_shield_delta", 0)), int(event.get("source_shield_after", 0)))
			_apply_unit_hit_vfx(vfx_host, vfx_overlay, blocker, flash,
				int(event.get("target_hp_delta", -1)), int(event.get("target_shield_delta", 0)), int(event.get("target_shield_after", 0)))
			impact_at.call(attacker, attacker_target, 0.5)
			impact_at.call(blocker, blocker_target, 0.5)
		return
	if kind == "player_heal":
		var heal_panel: Control = event.get("panel", null)
		if is_instance_valid(heal_panel):
			if heal_panel.has_method("animate_health_heal"):
				heal_panel.call("animate_health_heal")
			var hp_gain := int(event.get("hp_delta", int(event.get("health_after", 0)) - int(event.get("health_before", 0))))
			if hp_gain > 0 and is_instance_valid(vfx_overlay):
				MotionTokens.spawn_floating_badge(vfx_overlay, heal_panel.get_global_rect().get_center(), "+%d" % hp_gain, MotionTokens.HEAL_COLOR)
		return
	if kind == "player_shield_gain":
		var sh_panel: Control = event.get("panel", null)
		if is_instance_valid(sh_panel) and is_instance_valid(vfx_overlay):
			var sh_gain := int(event.get("shield_delta", int(event.get("shield_after", 0)) - int(event.get("shield_before", 0))))
			MotionTokens.spawn_shield_vfx(vfx_overlay, sh_panel.get_global_rect(), false)
			if sh_gain > 0:
				MotionTokens.spawn_floating_badge(vfx_overlay, sh_panel.get_global_rect().get_center(), "+%d SHD" % sh_gain, MotionTokens.SHIELD_BRIGHT)
		return
	if kind == "card_heal":
		var healed_view: Control = find_view.call(event.target)
		if is_instance_valid(healed_view) and is_instance_valid(vfx_overlay):
			var gain := int(event.get("hp_delta", int(event.get("health_after", 0)) - int(event.get("health_before", 0))))
			if gain > 0:
				MotionTokens.spawn_floating_badge(vfx_overlay, healed_view.get_global_rect().get_center(), "+%d" % gain, MotionTokens.HEAL_COLOR)
		return
	if kind == "card_shield_gain":
		var shielded_view: Control = find_view.call(event.target)
		if is_instance_valid(shielded_view) and is_instance_valid(vfx_overlay):
			var s_gain := int(event.get("shield_delta", int(event.get("shield_after", 0)) - int(event.get("shield_before", 0))))
			MotionTokens.spawn_shield_vfx(vfx_overlay, shielded_view.get_global_rect(), false)
			if s_gain > 0:
				MotionTokens.spawn_floating_badge(vfx_overlay, shielded_view.get_global_rect().get_center(), "+%d SHD" % s_gain, MotionTokens.SHIELD_BRIGHT)
		return
	if kind == "player":
		var panel: Control = event.panel
		if is_instance_valid(panel):
			var shield_before: int = int(event.get("shield_before", 0))
			var shield_after: int = int(event.get("shield_after", 0))
			var health_before: int = int(event.get("health_before", 0))
			var health_after: int = int(event.get("health_after", 0))
			var shield_loss: int = maxi(0, shield_before - shield_after)
			var hp_loss: int = maxi(0, health_before - health_after)
			var panel_rect := panel.get_global_rect()
			if shield_loss > 0 and is_instance_valid(vfx_overlay):
				MotionTokens.spawn_shield_vfx(vfx_overlay, panel_rect, shield_after <= 0)
				MotionTokens.spawn_floating_badge(vfx_overlay, panel_rect.get_center(), "-%d SHD" % shield_loss, MotionTokens.SHIELD_BRIGHT, -14.0 if hp_loss > 0 else 0.0)
			if hp_loss > 0 or shield_loss == 0:
				if panel.has_method("animate_health_damage"):
					panel.animate_health_damage()
				else:
					flash.call(panel._health_label)
				if hp_loss > 0 and is_instance_valid(vfx_overlay):
					MotionTokens.spawn_floating_badge(vfx_overlay, panel_rect.get_center(), "-%d" % hp_loss, MotionTokens.DAMAGE_COLOR, 14.0 if shield_loss > 0 else 0.0)
			if is_instance_valid(vfx_host):
				MotionTokens.shake_control(vfx_host, panel, 5.0 if hp_loss > 0 else 3.0, 0.14)
				if hp_loss >= 4 and vfx_host is Node2D:
					MotionTokens.nudge_node2d(vfx_host, vfx_host as Node2D, 5.0, 0.15)
			if bool(event.get("animate_lunge", false)) and not str(event.get("source", "")).is_empty():
				impact.call(event.source, panel)
	else:
		var target_view: Control = find_view.call(event.target)
		if not is_instance_valid(target_view):
			return
		var shield_before: int = int(event.get("shield_before", 0))
		var shield_after: int = int(event.get("shield_after", 0))
		var health_before: int = int(event.get("health_before", 0))
		var health_after: int = int(event.get("health_after", 0))
		_apply_unit_hit_vfx(vfx_host, vfx_overlay, target_view, flash,
			health_after - health_before, shield_after - shield_before, shield_after)
		if bool(event.get("animate_lunge", false)) and not str(event.get("source", "")).is_empty():
			var source_view: Control = find_view.call(event.source)
			if is_instance_valid(source_view):
				impact_at.call(source_view, target_view.get_global_rect().get_center(), 0.5)

static func _apply_unit_hit_vfx(vfx_host: Node, vfx_overlay: Control, target_view: Control, flash: Callable, hp_delta: int, shield_delta: int, shield_after: int) -> void:
	if not is_instance_valid(target_view):
		return
	var shield_loss: int = maxi(0, -shield_delta)
	var hp_loss: int = maxi(0, -hp_delta)
	var rect := target_view.get_global_rect()
	if shield_loss > 0 and is_instance_valid(vfx_overlay):
		MotionTokens.spawn_shield_vfx(vfx_overlay, rect, shield_after <= 0)
		MotionTokens.spawn_floating_badge(vfx_overlay, rect.get_center(), "-%d SHD" % shield_loss, MotionTokens.SHIELD_BRIGHT, -14.0 if hp_loss > 0 else 0.0)
	if hp_loss > 0 or shield_loss == 0:
		flash.call(target_view)
		if hp_loss > 0 and is_instance_valid(vfx_overlay):
			MotionTokens.spawn_floating_badge(vfx_overlay, rect.get_center(), "-%d" % hp_loss, MotionTokens.DAMAGE_COLOR, 14.0 if shield_loss > 0 else 0.0)
	if is_instance_valid(vfx_host):
		MotionTokens.shake_control(vfx_host, target_view, 5.0 if hp_loss > 0 else 3.0, 0.14)


static func collision(attacker_id: String, blocker_id: String, find_view: Callable, flash_view: Callable, move_impact: Callable) -> void:
	var attacker: Control = find_view.call(attacker_id)
	var blocker: Control = find_view.call(blocker_id)
	if not is_instance_valid(attacker) or not is_instance_valid(blocker):
		return
	flash_view.call(attacker)
	flash_view.call(blocker)
	move_impact.call(attacker, blocker.get_global_rect().get_center(), 0.5)
	move_impact.call(blocker, attacker.get_global_rect().get_center(), 0.5)

static func impact(card_id: String, target: Control, find_view: Callable, move_impact: Callable) -> void:
	var view: Control = find_view.call(card_id)
	if is_instance_valid(view) and is_instance_valid(target):
		move_impact.call(view, target.get_global_rect().get_center(), 0.9)

static func impact_at(movement, view: Control, target: Vector2, travel: float) -> void:
	if is_instance_valid(view) and is_instance_valid(movement):
		movement.animate_impact(view, target, travel)

static func flash(board: Node, target: CanvasItem) -> void:
	target.self_modulate = Color("#ff5144")
	var d := MotionTokens.duration(0.36)
	var tween := board.create_tween()
	tween.tween_property(target, "self_modulate", Color.WHITE, d if d > 0.0 else 0.12)
