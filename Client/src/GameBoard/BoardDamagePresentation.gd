extends RefCounted
## Schedule damage effects on the board-owned tween and dispatch presentation callbacks.

static func schedule(board: Node, state, previous_state, values, panels, play_event: Callable):
	var result = preload("res://src/GameBoard/BoardDamageEvents.gd").collect(state, previous_state, values, panels)
	var damage_events: Array[Dictionary] = result.events
	if not damage_events.is_empty():
		var sequence := board.create_tween()
		for damage_event in damage_events:
			sequence.tween_callback(play_event.bind(damage_event))
			sequence.tween_interval(0.46)
	return result.values

static func play(event: Dictionary, find_view: Callable, flash: Callable, impact: Callable, impact_at: Callable) -> void:
	SFX.play(&"damage")
	if event.kind == "player":
		var panel: Control = event.panel
		if is_instance_valid(panel):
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

