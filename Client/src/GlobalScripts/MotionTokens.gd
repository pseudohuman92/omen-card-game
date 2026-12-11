extends RefCounted
class_name MotionTokens
## Unified Dark Low Fantasy motion timing tokens, speed scaling, and procedural
## CanvasItem/Polygon2D VFX builders (OMEN-CLIENT-ANIM-001, D1-D4 Option A).

const SNAPPY := 0.12
const STANDARD := 0.20
const DRAMATIC := 0.32
const IMPACT_IN := 0.11
const IMPACT_OUT := 0.17
const DAMAGE_STAGGER := 0.34
const DRAW_STAGGER := 0.045
const BANNER_IN := 0.16
const BANNER_HOLD := 0.42
const BANNER_OUT := 0.16

const SPEED_NORMAL := 0
const SPEED_FAST := 1
const SPEED_REDUCED := 2
const FAST_MULTIPLIER := 0.55
const SPEED_LABELS := ["Normal", "Fast (0.55x)", "Reduced Motion"]

const FACTION_ACCENTS := {
	"B": Color("#7CC0E4"),
	"G": Color("#84C497"),
	"P": Color("#C49CDC"),
	"R": Color("#E07870"),
	"Y": Color("#E2BE6A"),
}
const DEFAULT_ACCENT := Color("#C8A24B")
const SHIELD_BRIGHT := Color("#E2BE6A")
const SHIELD_BASE := Color("#C8A24B")
const DAMAGE_COLOR := Color("#F26B63")
const HEAL_COLOR := Color("#7ED492")

const BADGE_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")
const BANNER_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")


static func _options_node() -> Node:
	var loop := Engine.get_main_loop()
	if loop is SceneTree and is_instance_valid(loop.root):
		return loop.root.get_node_or_null("O")
	return null


static func speed_mode() -> int:
	var opts := _options_node()
	if opts != null and opts.get("animation_speed") != null:
		return clampi(int(opts.get("animation_speed")), SPEED_NORMAL, SPEED_REDUCED)
	return SPEED_NORMAL


static func speed_multiplier() -> float:
	match speed_mode():
		SPEED_FAST:
			return FAST_MULTIPLIER
		SPEED_REDUCED:
			return 0.0
		_:
			return 1.0


static func is_reduced_motion() -> bool:
	return speed_mode() == SPEED_REDUCED


static func duration(base_seconds: float) -> float:
	if base_seconds <= 0.0:
		return 0.0
	var mult := speed_multiplier()
	if mult <= 0.0:
		return 0.0
	return base_seconds * mult


static func bezier_quad(p0: Vector2, p1: Vector2, p2: Vector2, t: float) -> Vector2:
	var u := 1.0 - t
	return u * u * p0 + 2.0 * u * t * p1 + t * t * p2


static func arc_control_point(start: Vector2, end: Vector2) -> Vector2:
	var delta := end - start
	var dist := delta.length()
	if dist < 4.0:
		return (start + end) * 0.5
	var lift := clampf(dist * 0.14, 18.0, 72.0)
	var mid := (start + end) * 0.5
	var perp := Vector2(-delta.y, delta.x).normalized()
	# Always bias the arc upward on screen (negative Y) for natural cardstock lift.
	if perp.y > 0.0:
		perp = -perp
	var blended_up := (perp * 0.65 + Vector2.UP * 0.35).normalized()
	return mid + blended_up * lift


static func faction_color(code: String) -> Color:
	return FACTION_ACCENTS.get(code, DEFAULT_ACCENT)


static func faction_color_for_card(card_data) -> Color:
	if card_data == null or not card_data.has_method("get_knowledgeCost"):
		return DEFAULT_ACCENT
	var costs = card_data.get_knowledgeCost()
	if costs == null or costs.is_empty():
		return DEFAULT_ACCENT
	var first = costs[0]
	if first == null or not first.has_method("get_knowledge"):
		return DEFAULT_ACCENT
	var loop := Engine.get_main_loop()
	if loop is SceneTree and is_instance_valid(loop.root):
		var cs: Node = loop.root.get_node_or_null("CS")
		if cs != null and cs.has_method("to_knowledge_string"):
			return faction_color(str(cs.call("to_knowledge_string", first.get_knowledge())))
	return DEFAULT_ACCENT


static func animate_modal_open(owner: Node, backdrop: CanvasItem, panel: Control, base_duration := 0.18) -> Tween:
	if not is_instance_valid(owner) or not owner.is_inside_tree():
		return null
	var d := duration(base_duration)
	if is_instance_valid(panel):
		if panel.has_meta("_omen_modal_tween"):
			var prev_tween = panel.get_meta("_omen_modal_tween")
			if prev_tween is Tween and prev_tween.is_valid():
				prev_tween.kill()
		panel.modulate.a = 1.0
		panel.scale = Vector2.ONE
	if is_instance_valid(backdrop):
		if backdrop.has_meta("_omen_modal_tween"):
			var prev_bd = backdrop.get_meta("_omen_modal_tween")
			if prev_bd is Tween and prev_bd.is_valid():
				prev_bd.kill()
		backdrop.modulate.a = 1.0
	if d <= 0.0:
		return null
	var tween := owner.create_tween().set_parallel(true)
	if is_instance_valid(backdrop):
		backdrop.modulate.a = 0.0
		backdrop.set_meta("_omen_modal_tween", tween)
		tween.tween_property(backdrop, "modulate:a", 1.0, minf(d, duration(0.14))).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	if is_instance_valid(panel):
		if panel.size.x > 0.0 and panel.size.y > 0.0:
			panel.pivot_offset = panel.size * 0.5
		panel.modulate.a = 0.0
		panel.scale = Vector2(0.95, 0.95)
		panel.set_meta("_omen_modal_tween", tween)
		tween.tween_property(panel, "modulate:a", 1.0, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		tween.tween_property(panel, "scale", Vector2.ONE, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	return tween


static func shake_control(owner: Node, target: Control, amplitude := 5.0, base_duration := 0.14) -> void:
	if not is_instance_valid(owner) or not is_instance_valid(target) or not owner.is_inside_tree():
		return
	var d := duration(base_duration)
	if d <= 0.0 or amplitude <= 0.0:
		return
	var prev = target.get_meta("_omen_shake_tween") if target.has_meta("_omen_shake_tween") else null
	var base_pos: Vector2 = target.get_meta("_omen_shake_origin") if target.has_meta("_omen_shake_origin") else target.position
	if prev is Tween and prev.is_valid():
		prev.kill()
		target.position = base_pos
	else:
		base_pos = target.position
		target.set_meta("_omen_shake_origin", base_pos)
	var step := d / 4.0
	var tween := owner.create_tween()
	target.set_meta("_omen_shake_tween", tween)
	tween.tween_property(target, "position", base_pos + Vector2(amplitude, -amplitude * 0.35), step)
	tween.tween_property(target, "position", base_pos + Vector2(-amplitude * 0.7, amplitude * 0.25), step)
	tween.tween_property(target, "position", base_pos + Vector2(amplitude * 0.35, -amplitude * 0.15), step)
	tween.tween_property(target, "position", base_pos, step)
	tween.tween_callback(func():
		if is_instance_valid(target):
			target.position = base_pos
			if target.has_meta("_omen_shake_origin"):
				target.remove_meta("_omen_shake_origin")
			if target.has_meta("_omen_shake_tween"):
				target.remove_meta("_omen_shake_tween")
	)


static func nudge_node2d(owner: Node, target: Node2D, amplitude := 5.0, base_duration := 0.15) -> void:
	if not is_instance_valid(owner) or not is_instance_valid(target) or not owner.is_inside_tree():
		return
	var d := duration(base_duration)
	if d <= 0.0 or amplitude <= 0.0:
		return
	var prev = target.get_meta("_omen_nudge_tween") if target.has_meta("_omen_nudge_tween") else null
	var base_pos: Vector2 = target.get_meta("_omen_nudge_origin") if target.has_meta("_omen_nudge_origin") else target.position
	if prev is Tween and prev.is_valid():
		prev.kill()
		target.position = base_pos
	else:
		base_pos = target.position
		target.set_meta("_omen_nudge_origin", base_pos)
	var step := d / 4.0
	var tween := owner.create_tween()
	target.set_meta("_omen_nudge_tween", tween)
	tween.tween_property(target, "position", base_pos + Vector2(amplitude * 0.6, amplitude), step)
	tween.tween_property(target, "position", base_pos + Vector2(-amplitude * 0.5, -amplitude * 0.5), step)
	tween.tween_property(target, "position", base_pos + Vector2(amplitude * 0.25, amplitude * 0.25), step)
	tween.tween_property(target, "position", base_pos, step)
	tween.tween_callback(func():
		if is_instance_valid(target):
			target.position = base_pos
			if target.has_meta("_omen_nudge_origin"):
				target.remove_meta("_omen_nudge_origin")
			if target.has_meta("_omen_nudge_tween"):
				target.remove_meta("_omen_nudge_tween")
	)


static func spawn_floating_badge(overlay: Control, screen_center: Vector2, text: String, color: Color, offset_y := 0.0) -> Control:
	if not is_instance_valid(overlay) or not overlay.is_inside_tree() or text.is_empty():
		return null
	var inverse := overlay.get_global_transform_with_canvas().affine_inverse()
	var local_center: Vector2 = inverse * screen_center + Vector2(0.0, offset_y)
	var badge := Label.new()
	badge.name = "FloatingBadge_%d" % badge.get_instance_id()
	badge.text = text
	badge.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	badge.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
	badge.add_theme_font_override("font", BADGE_FONT)
	badge.add_theme_font_size_override("font_size", 28)
	badge.add_theme_color_override("font_color", color)
	badge.add_theme_color_override("font_outline_color", Color(0.03, 0.04, 0.05, 0.95))
	badge.add_theme_constant_override("outline_size", 6)
	badge.size = Vector2(140.0, 36.0)
	badge.pivot_offset = badge.size * 0.5
	badge.position = local_center - badge.size * 0.5
	overlay.add_child(badge)

	if is_reduced_motion():
		var static_tween := badge.create_tween()
		static_tween.tween_interval(0.24)
		static_tween.tween_property(badge, "modulate:a", 0.0, 0.12)
		static_tween.tween_callback(badge.queue_free)
		return badge

	var pop_in := duration(0.11)
	var drift_time := duration(0.42)
	badge.scale = Vector2(0.72, 0.72)
	var tween := badge.create_tween()
	tween.tween_property(badge, "scale", Vector2(1.12, 1.12), pop_in).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.parallel().tween_property(badge, "position:y", badge.position.y - 10.0, pop_in).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.tween_property(badge, "scale", Vector2.ONE, duration(0.08)).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.parallel().tween_property(badge, "position:y", badge.position.y - 28.0, drift_time).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.parallel().tween_property(badge, "modulate:a", 0.0, drift_time * 0.65).set_delay(drift_time * 0.35)
	tween.tween_callback(badge.queue_free)
	return badge


static func spawn_shield_vfx(overlay: Control, screen_rect: Rect2, broken: bool) -> Control:
	if not is_instance_valid(overlay) or not overlay.is_inside_tree():
		return null
	if screen_rect.size.x <= 1.0 or screen_rect.size.y <= 1.0:
		return null
	var inverse := overlay.get_global_transform_with_canvas().affine_inverse()
	var local_center: Vector2 = inverse * screen_rect.get_center()
	var hex_radius := maxf(26.0, minf(screen_rect.size.x, screen_rect.size.y) * 0.56)

	var host := Control.new()
	host.name = "ShieldVfx_%d" % host.get_instance_id()
	host.mouse_filter = Control.MOUSE_FILTER_IGNORE
	host.position = local_center
	host.set_meta("shield_broken", broken)
	overlay.add_child(host)

	var hex_fill := Polygon2D.new()
	hex_fill.name = "ShieldHexFill"
	hex_fill.polygon = _hexagon_points(hex_radius)
	hex_fill.color = Color(SHIELD_BRIGHT.r, SHIELD_BRIGHT.g, SHIELD_BRIGHT.b, 0.34 if broken else 0.24)
	hex_fill.antialiased = true
	host.add_child(hex_fill)

	var hex_rim := Line2D.new()
	hex_rim.name = "ShieldHexRim"
	var rim_pts := _hexagon_points(hex_radius)
	rim_pts.append(rim_pts[0])
	hex_rim.points = rim_pts
	hex_rim.width = 4.0 if broken else 3.0
	hex_rim.default_color = Color("#FFF4CF") if broken else SHIELD_BRIGHT
	hex_rim.antialiased = true
	hex_rim.joint_mode = Line2D.LINE_JOINT_SHARP
	host.add_child(hex_rim)

	var ripple_d := duration(0.24) if not is_reduced_motion() else 0.14
	var tween := host.create_tween().set_parallel(true)
	if not is_reduced_motion():
		host.scale = Vector2(0.86, 0.86)
		tween.tween_property(host, "scale", Vector2(1.16 if broken else 1.08, 1.16 if broken else 1.08), ripple_d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.tween_property(hex_fill, "color:a", 0.0, ripple_d)
	tween.tween_property(hex_rim, "modulate:a", 0.0, ripple_d)

	if broken and not is_reduced_motion():
		var shard_d := duration(DRAMATIC)
		var shard_count := 6
		for i in range(shard_count):
			var angle := (TAU / float(shard_count)) * float(i) + PI / 6.0
			var dir := Vector2(cos(angle), sin(angle))
			var shard := Polygon2D.new()
			shard.name = "ShieldShard_%d" % i
			shard.polygon = PackedVector2Array([
				Vector2(-7.0, -4.0),
				Vector2(8.0, -2.5),
				Vector2(5.0, 5.0),
				Vector2(-5.0, 3.5),
			])
			shard.color = SHIELD_BRIGHT if i % 2 == 0 else SHIELD_BASE
			shard.position = dir * (hex_radius * 0.45)
			shard.rotation = angle
			shard.antialiased = true
			host.add_child(shard)
			tween.tween_property(shard, "position", dir * (hex_radius * 1.45), shard_d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
			tween.tween_property(shard, "rotation", angle + (0.9 if i % 2 == 0 else -0.9), shard_d)
			tween.tween_property(shard, "modulate:a", 0.0, shard_d * 0.75).set_delay(shard_d * 0.25)

	tween.chain().tween_callback(host.queue_free)
	return host


static func spawn_ring_pulse(overlay: Control, screen_center: Vector2, radius: float, color: Color, base_duration := 0.18) -> Control:
	if not is_instance_valid(overlay) or not overlay.is_inside_tree():
		return null
	var d := duration(base_duration)
	if d <= 0.0:
		return null
	var inverse := overlay.get_global_transform_with_canvas().affine_inverse()
	var local_center: Vector2 = inverse * screen_center
	var host := Control.new()
	host.name = "RingPulse_%d" % host.get_instance_id()
	host.mouse_filter = Control.MOUSE_FILTER_IGNORE
	host.position = local_center
	overlay.add_child(host)

	var ring := Line2D.new()
	var pts := PackedVector2Array()
	var segments := 28
	for i in range(segments + 1):
		var a := (TAU / float(segments)) * float(i)
		pts.append(Vector2(cos(a), sin(a)) * radius)
	ring.points = pts
	ring.width = 2.8
	ring.default_color = Color(color.r, color.g, color.b, 0.78)
	ring.antialiased = true
	host.add_child(ring)

	host.scale = Vector2(0.75, 0.75)
	var tween := host.create_tween().set_parallel(true)
	tween.tween_property(host, "scale", Vector2(1.28, 1.28), d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.tween_property(ring, "modulate:a", 0.0, d).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tween.chain().tween_callback(host.queue_free)
	return host


static func spawn_turn_banner(board: Node, title: String, subtitle: String, accent: Color) -> CanvasLayer:
	if not is_instance_valid(board) or not board.is_inside_tree() or title.is_empty():
		return null
	var existing := board.get_node_or_null("TurnBannerLayer")
	if is_instance_valid(existing):
		existing.queue_free()

	var layer := CanvasLayer.new()
	layer.name = "TurnBannerLayer"
	layer.layer = 35
	board.add_child(layer)

	var viewport_size := board.get_viewport().get_visible_rect().size
	if viewport_size.x <= 1.0 or viewport_size.y <= 1.0:
		viewport_size = Vector2(1920.0, 1080.0)

	var banner_w := minf(480.0, viewport_size.x * 0.44)
	var banner_h := 66.0 if not subtitle.is_empty() else 52.0
	var target_pos := Vector2((viewport_size.x - banner_w) * 0.5, viewport_size.y * 0.5 - banner_h * 0.5 - 8.0)

	var panel := PanelContainer.new()
	panel.name = "TurnBannerPanel"
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.size = Vector2(banner_w, banner_h)
	panel.position = target_pos
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.055, 0.068, 0.078, 0.92)
	style.border_color = accent
	style.border_width_top = 2
	style.border_width_bottom = 2
	style.border_width_left = 4
	style.border_width_right = 4
	style.set_corner_radius_all(4)
	style.shadow_color = Color(0.0, 0.0, 0.0, 0.65)
	style.shadow_size = 10
	style.content_margin_left = 20.0
	style.content_margin_right = 20.0
	style.content_margin_top = 6.0
	style.content_margin_bottom = 6.0
	panel.add_theme_stylebox_override("panel", style)
	layer.add_child(panel)

	var box := VBoxContainer.new()
	box.alignment = BoxContainer.ALIGNMENT_CENTER
	box.add_theme_constant_override("separation", 1)
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.add_child(box)

	var title_lbl := Label.new()
	title_lbl.name = "TurnBannerTitle"
	title_lbl.text = title
	title_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title_lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
	title_lbl.add_theme_font_override("font", BANNER_FONT)
	title_lbl.add_theme_font_size_override("font_size", 26)
	title_lbl.add_theme_color_override("font_color", Color("#F6F2E8"))
	box.add_child(title_lbl)

	if not subtitle.is_empty():
		var sub_lbl := Label.new()
		sub_lbl.name = "TurnBannerSubtitle"
		sub_lbl.text = subtitle
		sub_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		sub_lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
		sub_lbl.add_theme_font_override("font", BANNER_FONT)
		sub_lbl.add_theme_font_size_override("font_size", 13)
		sub_lbl.add_theme_color_override("font_color", accent.lightened(0.18))
		box.add_child(sub_lbl)

	var t_in := duration(BANNER_IN)
	var t_hold := duration(BANNER_HOLD)
	var t_out := duration(BANNER_OUT)
	if is_reduced_motion():
		panel.modulate.a = 1.0
		var quick := layer.create_tween()
		quick.tween_interval(0.32)
		quick.tween_property(panel, "modulate:a", 0.0, 0.12)
		quick.tween_callback(layer.queue_free)
		return layer

	panel.position = target_pos + Vector2(-42.0, 0.0)
	panel.modulate.a = 0.0
	var tween := layer.create_tween()
	tween.tween_property(panel, "position", target_pos, t_in).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.parallel().tween_property(panel, "modulate:a", 1.0, t_in).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tween.tween_interval(t_hold)
	tween.tween_property(panel, "position", target_pos + Vector2(36.0, 0.0), t_out).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tween.parallel().tween_property(panel, "modulate:a", 0.0, t_out).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tween.tween_callback(layer.queue_free)
	return layer


static func _hexagon_points(radius: float) -> PackedVector2Array:
	var pts := PackedVector2Array()
	for i in range(6):
		var a := (TAU / 6.0) * float(i) - PI / 6.0
		pts.append(Vector2(cos(a), sin(a)) * radius)
	return pts
