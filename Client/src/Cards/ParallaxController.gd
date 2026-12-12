extends Node
## Lightweight WebGL2-safe 3D Parallax Depth controller attached inside CardImage
## (OMEN-TEXTLESS-VARIANTS-001). Drives pointer-reactive tilt and gentle idle sway on
## the Artwork TextureRect's ShaderMaterial, with automatic Reduced-Motion static fallback.

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

var parallax_enabled: bool = false
var reduced_motion_active: bool = false
var current_tilt: Vector2 = Vector2.ZERO
var _static_tilt_override: Variant = null
var _clock: float = 0.0
var _phase_offset: float = 0.0

func _ready() -> void:
	_phase_offset = float(abs(get_instance_id()) % 1000) * 0.017
	if is_instance_valid(O) and O.has_signal("settings_changed") and not O.settings_changed.is_connected(_sync_reduced_motion):
		O.settings_changed.connect(_sync_reduced_motion)
	_sync_reduced_motion()
	set_process(parallax_enabled)

func _exit_tree() -> void:
	if is_instance_valid(O) and O.has_signal("settings_changed") and O.settings_changed.is_connected(_sync_reduced_motion):
		O.settings_changed.disconnect(_sync_reduced_motion)

func _artwork_node() -> TextureRect:
	var host := get_parent()
	if host == null:
		return null
	return host.get_node_or_null("Artwork") as TextureRect

func apply_parallax(enabled: bool, force_reduced_motion: int = -1) -> void:
	parallax_enabled = enabled
	reduced_motion_active = MotionTokens.is_reduced_motion() if force_reduced_motion < 0 else (force_reduced_motion > 0)
	var artwork := _artwork_node()
	if not is_instance_valid(artwork):
		set_process(false)
		return
	if not parallax_enabled:
		if artwork.material is ShaderMaterial and artwork.get_meta("parallax_material_owned", false):
			artwork.material = null
			artwork.set_meta("parallax_material_owned", false)
		current_tilt = Vector2.ZERO
		set_process(false)
		return
	var mat := CardVariantCatalog.create_parallax_material(force_reduced_motion)
	if mat == null:
		set_process(false)
		return
	artwork.material = mat
	artwork.set_meta("parallax_material_owned", true)
	if reduced_motion_active:
		current_tilt = Vector2.ZERO
		mat.set_shader_parameter("tilt", Vector2.ZERO)
		mat.set_shader_parameter("reduced_motion", 1.0)
	elif _static_tilt_override is Vector2:
		current_tilt = (_static_tilt_override as Vector2).clamp(Vector2(-1.0, -1.0), Vector2(1.0, 1.0))
		mat.set_shader_parameter("tilt", current_tilt)
		mat.set_shader_parameter("reduced_motion", 0.0)
	else:
		mat.set_shader_parameter("tilt", current_tilt)
		mat.set_shader_parameter("reduced_motion", 0.0)
	set_process(true)

func set_static_tilt(tilt_vec: Variant) -> void:
	_static_tilt_override = tilt_vec
	var artwork := _artwork_node()
	if is_instance_valid(artwork) and artwork.material is ShaderMaterial:
		var mat := artwork.material as ShaderMaterial
		if reduced_motion_active:
			current_tilt = Vector2.ZERO
			mat.set_shader_parameter("tilt", Vector2.ZERO)
		elif tilt_vec is Vector2:
			current_tilt = (tilt_vec as Vector2).clamp(Vector2(-1.0, -1.0), Vector2(1.0, 1.0))
			mat.set_shader_parameter("tilt", current_tilt)

func _sync_reduced_motion() -> void:
	reduced_motion_active = MotionTokens.is_reduced_motion()
	var artwork := _artwork_node()
	if is_instance_valid(artwork) and artwork.material is ShaderMaterial and artwork.get_meta("parallax_material_owned", false):
		var mat := artwork.material as ShaderMaterial
		mat.set_shader_parameter("reduced_motion", 1.0 if reduced_motion_active else 0.0)
		if reduced_motion_active:
			current_tilt = Vector2.ZERO
			mat.set_shader_parameter("tilt", Vector2.ZERO)

func _process(delta: float) -> void:
	if not parallax_enabled:
		set_process(false)
		return
	var artwork := _artwork_node()
	if not is_instance_valid(artwork) or not (artwork.material is ShaderMaterial):
		return
	var mat := artwork.material as ShaderMaterial
	if reduced_motion_active:
		if current_tilt != Vector2.ZERO:
			current_tilt = Vector2.ZERO
			mat.set_shader_parameter("tilt", Vector2.ZERO)
		return
	var target_tilt := Vector2.ZERO
	if _static_tilt_override is Vector2:
		target_tilt = (_static_tilt_override as Vector2).clamp(Vector2(-1.0, -1.0), Vector2(1.0, 1.0))
		current_tilt = target_tilt
	else:
		var host := get_parent() as Control
		var hovered := false
		if is_instance_valid(host) and host.is_visible_in_tree():
			var rect := host.get_global_rect()
			if rect.size.x > 4.0 and rect.size.y > 4.0:
				var pointer := host.get_global_mouse_position()
				if rect.has_point(pointer):
					var norm := ((pointer - rect.position) / rect.size) * 2.0 - Vector2.ONE
					target_tilt = norm.clamp(Vector2(-1.0, -1.0), Vector2(1.0, 1.0))
					hovered = true
		if not hovered:
			_clock += delta
			var t := _clock + _phase_offset
			target_tilt = Vector2(sin(t * 0.85) * 0.34, cos(t * 0.65) * 0.24)
		var blend := clampf(delta * 10.0, 0.0, 1.0)
		current_tilt = current_tilt.lerp(target_tilt, blend)
	mat.set_shader_parameter("tilt", current_tilt)
