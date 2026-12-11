extends RefCounted
## Schedule damage effects on the board-owned tween and dispatch presentation callbacks.

static func schedule(board: Node, state, previous_state, values, panels, play_event: Callable, skip_collisions: bool = false):
	var result = preload("res://src/GameBoard/BoardDamageEvents.gd").collect(state, previous_state, values, panels)
	var damage_events: Array[Dictionary] = result.events
	if skip_collisions:
		damage_events = damage_events.filter(func(event): return event.kind != "collision")
	if not damage_events.is_empty():
		var sequence := board.create_tween()
		for damage_event in damage_events:
			sequence.tween_callback(play_event.bind(damage_event))
			sequence.tween_interval(0.46)
	return result.values

static func _sound_for_event(event: Dictionary) -> StringName:
	var kind: String = str(event.get("kind", ""))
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

static func play(event: Dictionary, find_view: Callable, flash: Callable, impact: Callable, impact_at: Callable) -> void:
	SFX.play(_sound_for_event(event))
	if event.kind == "collision":
		var attacker: Control = find_view.call(event.source)
		var blocker: Control = find_view.call(event.target)
		if is_instance_valid(attacker) and is_instance_valid(blocker):
			var attacker_target := blocker.get_global_rect().get_center()
			var blocker_target := attacker.get_global_rect().get_center()
			flash.call(attacker)
			flash.call(blocker)
			impact_at.call(attacker, attacker_target, 0.5)
			impact_at.call(blocker, blocker_target, 0.5)
		return
	if event.kind == "player":
		var panel: Control = event.panel
		if is_instance_valid(panel):
			if panel.has_method("animate_health_damage"):
				panel.animate_health_damage()
			else:
				flash.call(panel._health_label)
			impact.call(event.source, panel)
	else:
		var target_view: Control = find_view.call(event.target)
		if not is_instance_valid(target_view):
			return
		flash.call(target_view)
		var source_view: Control = find_view.call(event.source)
		if is_instance_valid(source_view):
			impact_at.call(source_view, target_view.get_global_rect().get_center(), 0.5)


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
	var tween := board.create_tween()
	tween.tween_property(target, "self_modulate", Color.WHITE, 0.42)
