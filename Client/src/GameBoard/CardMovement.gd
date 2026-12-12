extends CanvasLayer
## Presentation-only copies travel above clipping containers. Destination cards
## keep their layout slots and are restored when movement ends or is cancelled.

const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

var duration := MotionTokens.CARD_MOVE
var motions = {}

func is_settled() -> bool:
	return motions.is_empty() and is_instance_valid(_overlay) and _overlay.get_child_count() == 0

var _overlay: Control
var _vfx_overlay: Control

func _ready():
	layer = 20
	_overlay = Control.new()
	_overlay.name = "MovingCards"
	_overlay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_overlay)
	_vfx_overlay = Control.new()
	_vfx_overlay.name = "BoardVfxOverlay"
	_vfx_overlay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_vfx_overlay)

func get_vfx_overlay() -> Control:
	return _vfx_overlay if is_instance_valid(_vfx_overlay) else _overlay

func screen_rect(view) -> Rect2:
	var transform = view.get_global_transform_with_canvas()
	return Rect2(transform.origin, view.size * transform.get_scale().abs())

func current_rect(id, fallback):
	if motions.has(id) and is_instance_valid(motions[id].ghost):
		return screen_rect(motions[id].ghost)
	return screen_rect(fallback)

func animate_impact(view: Control, target: Vector2, travel: float, on_contact: Callable = Callable()) -> void:
	# Use a temporary card copy for the hit, then restore the original view at
	# its layout position instead of moving a Container child directly.
	var internal = view.find_child("InternalContainer", true, false)
	var data = internal.card if internal != null else null
	if data == null:
		if on_contact.is_valid():
			on_contact.call()
		return
	if MotionTokens.is_reduced_motion():
		if on_contact.is_valid():
			on_contact.call()
		return
	var origin: Rect2 = screen_rect(view)
	if origin.size.x <= 0.0 or origin.size.y <= 0.0:
		if on_contact.is_valid():
			on_contact.call()
		return
	var square: bool = view is AspectRatioContainer and view.ratio > 0.95
	var ghost = GS.SquareCardScene.instantiate() if square else GS.CardScene.instantiate()
	ghost.setup(data, square)
	ghost.name = "ImpactCard_%d" % ghost.get_instance_id()
	ghost.process_mode = Node.PROCESS_MODE_DISABLED
	_disable_input(ghost)
	_overlay.add_child(ghost)
	ghost.size = origin.size
	ghost.custom_minimum_size = origin.size
	ghost.pivot_offset = origin.size * 0.5
	ghost.find_child("InternalContainer").display = true
	var inverse = _overlay.get_global_transform_with_canvas().affine_inverse()
	var start: Vector2 = inverse * origin.position
	var impact: Vector2 = inverse * (origin.position + (target - origin.get_center()) * travel)
	ghost.position = start
	var original_modulate = view.modulate
	view.modulate.a = 0.0
	var lunge_in := MotionTokens.duration(MotionTokens.IMPACT_IN)
	var lunge_out := MotionTokens.duration(MotionTokens.IMPACT_OUT)
	var tween = create_tween()
	tween.tween_property(ghost, "position", impact, lunge_in).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tween.parallel().tween_property(ghost, "scale", Vector2(1.06, 1.06), lunge_in).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	if on_contact.is_valid():
		tween.tween_callback(on_contact)
	tween.tween_property(ghost, "position", start, lunge_out).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.parallel().tween_property(ghost, "scale", Vector2.ONE, lunge_out).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.tween_callback(func():
		if is_instance_valid(view):
			view.modulate = original_modulate
		ghost.queue_free()
	)

func animate(id, destination, data, square, origin, options: Dictionary = {}):
	# A ghost bridges the old and new zones while the real destination retains
	# its slot and receives later snapshot updates.
	cancel(id)
	var move_duration := MotionTokens.duration(duration)
	if duration <= 0.0 or move_duration <= 0.0 or origin.size.x <= 0.0 or origin.size.y <= 0.0:
		return
	var ghost = GS.SquareCardScene.instantiate() if square else GS.CardScene.instantiate()
	ghost.setup(data, square)
	ghost.name = "MovingCard"
	_disable_input(ghost)
	ghost.process_mode = Node.PROCESS_MODE_DISABLED
	_overlay.add_child(ghost)
	ghost.size = destination.size.max(destination.custom_minimum_size).max(Vector2.ONE)
	var internal = ghost.find_child("InternalContainer")
	internal.display = true
	internal.hover = false
	var target_zone: String = str(options.get("target_zone", ""))
	var is_fast_stack: bool = target_zone == "Stack"
	var flight_duration := move_duration * (0.85 if is_fast_stack else 1.0)
	var delay: float = MotionTokens.duration(float(options.get("delay", 0.0)))
	var entry = {
		"ghost": ghost,
		"destination": weakref(destination),
		"original_modulate": destination.modulate,
		"origin": origin,
		"progress": 0.0,
		"tween": null,
		"input_state": [],
		"input_ids": {},
		"data_bytes": data.to_bytes(),
		"target_zone": target_zone,
		"accent": MotionTokens.faction_color_for_card(data),
		"land_settle": target_zone.ends_with("UnitArea") or target_zone.ends_with("AssetArea"),
		"discard_tilt": target_zone.ends_with("Discard"),
	}
	_disable_input(destination, entry.input_state, entry.input_ids)
	motions[id] = entry
	# Modulate preserves the Container slot; hide() would collapse its layout.
	destination.modulate = Color(destination.modulate, 0)
	_sample(0.0, id)
	var tween = create_tween()
	entry.tween = tween
	if delay > 0.0:
		tween.tween_interval(delay)
	tween.set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.tween_method(_sample.bind(id), 0.0, 1.0, flight_duration)
	tween.tween_callback(_finish.bind(id))

func animate_study(data, origin: Rect2, target_center: Vector2, accent: Color = MotionTokens.DEFAULT_ACCENT) -> void:
	if data == null or origin.size.x <= 1.0 or origin.size.y <= 1.0:
		return
	var d := MotionTokens.duration(MotionTokens.STANDARD)
	if d <= 0.0:
		return
	var vfx := get_vfx_overlay()
	if not is_instance_valid(vfx):
		return
	var ghost = GS.CardScene.instantiate()
	ghost.setup(data, false)
	ghost.name = "StudyGhost_%d" % ghost.get_instance_id()
	ghost.process_mode = Node.PROCESS_MODE_DISABLED
	_disable_input(ghost)
	vfx.add_child(ghost)
	ghost.size = origin.size
	ghost.pivot_offset = origin.size * 0.5
	var internal = ghost.find_child("InternalContainer", true, false)
	if internal != null:
		internal.display = true
	var inverse := vfx.get_global_transform_with_canvas().affine_inverse()
	var start_pos: Vector2 = inverse * origin.position
	var end_pos: Vector2 = inverse * (target_center - origin.size * 0.5)
	var ctrl: Vector2 = MotionTokens.arc_control_point(start_pos, end_pos)
	ghost.position = start_pos
	var tween := create_tween()
	tween.set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
	tween.tween_method(func(t: float):
		if not is_instance_valid(ghost):
			return
		ghost.position = MotionTokens.bezier_quad(start_pos, ctrl, end_pos, t)
		var sc := lerpf(1.0, 0.35, t)
		ghost.scale = Vector2(sc, sc)
		ghost.modulate.a = clampf(1.0 - t * 1.1, 0.0, 1.0)
	, 0.0, 1.0, d)
	tween.tween_callback(func():
		if is_instance_valid(vfx):
			MotionTokens.spawn_ring_pulse(vfx, target_center, 26.0, accent, 0.16)
		if is_instance_valid(ghost):
			ghost.queue_free()
	)

func animate_purge(data, origin: Rect2, accent: Color = MotionTokens.DEFAULT_ACCENT) -> void:
	if data == null or origin.size.x <= 1.0 or origin.size.y <= 1.0:
		return
	var d := MotionTokens.duration(MotionTokens.DRAMATIC)
	if d <= 0.0:
		return
	var vfx := get_vfx_overlay()
	if not is_instance_valid(vfx):
		return
	var ghost = GS.CardScene.instantiate()
	ghost.setup(data, false)
	ghost.name = "PurgeGhost_%d" % ghost.get_instance_id()
	ghost.process_mode = Node.PROCESS_MODE_DISABLED
	_disable_input(ghost)
	vfx.add_child(ghost)
	ghost.size = origin.size
	ghost.pivot_offset = origin.size * 0.5
	var internal = ghost.find_child("InternalContainer", true, false)
	if internal != null:
		internal.display = true
	var inverse := vfx.get_global_transform_with_canvas().affine_inverse()
	ghost.position = inverse * origin.position
	var tween := create_tween().set_parallel(true)
	tween.tween_property(ghost, "position:y", ghost.position.y - 14.0, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.tween_property(ghost, "modulate", Color(0.55, 0.52, 0.50, 0.0), d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tween.tween_property(ghost, "scale", Vector2(0.92, 0.92), d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	# Subtle rising ash/ember motes (pure Polygon2D, zero shaders).
	var center: Vector2 = inverse * origin.get_center()
	for i in range(5):
		var mote := Polygon2D.new()
		mote.polygon = PackedVector2Array([Vector2(-3, 0), Vector2(0, -4), Vector2(3, 0), Vector2(0, 4)])
		mote.color = accent.lightened(0.15) if i % 2 == 0 else Color("#8F8880")
		var spread_x := (float(i) - 2.0) * (origin.size.x * 0.14)
		mote.position = center + Vector2(spread_x, origin.size.y * 0.15)
		vfx.add_child(mote)
		var mt := create_tween().set_parallel(true)
		mt.tween_property(mote, "position", mote.position + Vector2(spread_x * 0.35, -36.0 - float(i) * 4.0), d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		mt.tween_property(mote, "modulate:a", 0.0, d)
		mt.chain().tween_callback(mote.queue_free)
	tween.chain().tween_callback(ghost.queue_free)

func animate_flip(view: Control, accent: Color = MotionTokens.DEFAULT_ACCENT, base_duration := 0.22, with_halo := false) -> void:
	if not is_instance_valid(view) or not view.is_inside_tree():
		return
	var d := MotionTokens.duration(base_duration)
	if d <= 0.0:
		return
	var prev = view.get_meta("_omen_flip_tween") if view.has_meta("_omen_flip_tween") else null
	if prev is Tween and prev.is_valid():
		prev.kill()
		view.scale = Vector2.ONE
		view.modulate = Color.WHITE
	if view.size.x > 0.0 and view.size.y > 0.0:
		view.pivot_offset = view.size * 0.5
	var half := d * 0.45
	var expand := d * 0.55
	var tween := create_tween()
	view.set_meta("_omen_flip_tween", tween)
	tween.tween_property(view, "scale:x", 0.04, half).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tween.parallel().tween_property(view, "modulate", accent.lightened(0.45), half)
	if with_halo:
		tween.tween_callback(func():
			if is_instance_valid(view) and is_instance_valid(get_vfx_overlay()):
				var rect := screen_rect(view)
				MotionTokens.spawn_ring_pulse(get_vfx_overlay(), rect.get_center(), maxf(rect.size.x, rect.size.y) * 0.52, accent, 0.26)
		)
	tween.tween_property(view, "scale:x", 1.0, expand).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tween.parallel().tween_property(view, "modulate", Color.WHITE, expand)
	tween.tween_callback(func():
		if is_instance_valid(view):
			view.scale = Vector2.ONE
			view.modulate = Color.WHITE
			view.remove_meta("_omen_flip_tween")
	)

func refresh(id, data, square):
	if not motions.has(id):
		return
	var entry = motions[id]
	var bytes = data.to_bytes()
	if entry.data_bytes == bytes:
		return
	entry.data_bytes = bytes
	entry.ghost.setup(data, square)
	entry.ghost.name = "MovingCard"
	entry.ghost.find_child("InternalContainer").display = true
	_disable_input(entry.ghost)
	var destination = entry.destination.get_ref()
	if is_instance_valid(destination):
		# A changed card can create new cost-symbol controls during a flight.
		_disable_input(destination, entry.input_state, entry.input_ids)
	_sample(entry.progress, id)

func _sample(progress, id):
	if not motions.has(id):
		return
	var entry = motions[id]
	var destination = entry.destination.get_ref()
	if not is_instance_valid(destination) or not destination.is_inside_tree() or destination.is_queued_for_deletion():
		cancel(id)
		return
	entry.progress = progress
	# Read the destination on every sample, including after Container sorting,
	# scrolling, resize or another snapshot that changes neighbouring cards.
	var target = screen_rect(destination)
	var ctrl := MotionTokens.arc_control_point(entry.origin.position, target.position)
	var pos := MotionTokens.bezier_quad(entry.origin.position, ctrl, target.position, progress)
	var elev := 1.0 + sin(progress * PI) * 0.06
	var sampled_size: Vector2 = entry.origin.size.lerp(target.size, progress) * elev
	var overlay_inverse = _overlay.get_global_transform_with_canvas().affine_inverse()
	entry.ghost.position = overlay_inverse * pos
	entry.ghost.scale = sampled_size / entry.ghost.size.max(Vector2.ONE)
	if entry.discard_tilt:
		entry.ghost.modulate = Color.WHITE.lerp(Color(0.84, 0.82, 0.80, 0.94), progress)

func _finish(id):
	if not motions.has(id):
		return
	var entry = motions[id]
	var destination = entry.destination.get_ref()
	_restore(entry)
	entry.ghost.queue_free()
	motions.erase(id)
	if entry.land_settle and is_instance_valid(destination) and destination.is_inside_tree():
		var settle_d := MotionTokens.duration(0.09)
		if settle_d > 0.0:
			if destination.size.x > 0.0 and destination.size.y > 0.0:
				destination.pivot_offset = destination.size * 0.5
			destination.scale = Vector2(1.04, 1.04)
			var st := create_tween()
			st.tween_property(destination, "scale", Vector2.ONE, settle_d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
			if is_instance_valid(get_vfx_overlay()):
				var rect := screen_rect(destination)
				MotionTokens.spawn_ring_pulse(get_vfx_overlay(), rect.get_center(), maxf(rect.size.x, rect.size.y) * 0.48, entry.accent, 0.16)

func cancel(id):
	if not motions.has(id):
		return
	var entry = motions[id]
	if entry.tween != null and entry.tween.is_valid():
		entry.tween.kill()
	_restore(entry)
	if is_instance_valid(entry.ghost):
		entry.ghost.queue_free()
	motions.erase(id)

func _restore(entry):
	var destination = entry.destination.get_ref()
	if is_instance_valid(destination):
		destination.modulate = entry.original_modulate
	for item in entry.input_state:
		var node = item.node.get_ref()
		if is_instance_valid(node):
			node.mouse_filter = item.mouse_filter
			node.focus_mode = item.focus_mode

func _disable_input(node, saved=null, known=null):
	if node is Control:
		if saved != null and (known == null or not known.has(node.get_instance_id())):
			if known != null:
				known[node.get_instance_id()] = true
			saved.append({"node": weakref(node), "mouse_filter": node.mouse_filter, "focus_mode": node.focus_mode})
		node.mouse_filter = Control.MOUSE_FILTER_IGNORE
		node.focus_mode = Control.FOCUS_NONE
	for child in node.get_children():
		_disable_input(child, saved, known)

func _exit_tree():
	for id in motions.keys():
		cancel(id)
