extends ColorRect
## Lightweight WebGL-safe card foil overlay controller with automatic Reduced-Motion fallback.
## Attached to FoilOverlay (artwork pass) and FoilRim (edge gleam pass) inside CardImage.

const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

var foil_style: int = CardVariantCatalog.FOIL_STANDARD
var border_only: bool = false
var reduced_motion_active: bool = false

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	color = Color(1.0, 1.0, 1.0, 1.0)
	if is_instance_valid(O) and O.has_signal("settings_changed") and not O.settings_changed.is_connected(_sync_reduced_motion):
		O.settings_changed.connect(_sync_reduced_motion)
	_sync_reduced_motion()

func _exit_tree() -> void:
	if is_instance_valid(O) and O.has_signal("settings_changed") and O.settings_changed.is_connected(_sync_reduced_motion):
		O.settings_changed.disconnect(_sync_reduced_motion)

func apply_foil(style: int, is_border_only: bool = false, force_reduced_motion: int = -1) -> void:
	foil_style = CardVariantCatalog.sanitize_foil_style(style)
	border_only = is_border_only
	if foil_style == CardVariantCatalog.FOIL_STANDARD:
		material = null
		visible = false
		reduced_motion_active = MotionTokens.is_reduced_motion() if force_reduced_motion < 0 else (force_reduced_motion > 0)
		return
	var mat := CardVariantCatalog.create_foil_material(foil_style, border_only, force_reduced_motion)
	if mat == null:
		material = null
		visible = false
		return
	material = mat
	reduced_motion_active = MotionTokens.is_reduced_motion() if force_reduced_motion < 0 else (force_reduced_motion > 0)
	visible = true

func _sync_reduced_motion() -> void:
	reduced_motion_active = MotionTokens.is_reduced_motion()
	if material is ShaderMaterial:
		(material as ShaderMaterial).set_shader_parameter("reduced_motion", 1.0 if reduced_motion_active else 0.0)
