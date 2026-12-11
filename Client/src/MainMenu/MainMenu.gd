extends "res://src/GameBoard/MainContainer.gd"

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const LABEL_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

# The artwork worker is an autoload, so it survives menu navigation.
@onready var art_container: MarginContainer = $ArtDownloadStatus
@onready var art_status: Label = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadLabel
@onready var art_progress: ProgressBar = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadProgress
@onready var art_retry: Button = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadRetry
@onready var omen_logo: TextureRect = $OmenLogo
@onready var options_button: Button = $OptionsButton
@onready var options_overlay: Control = $MenuOptionsOverlay
@onready var options_panel: Control = $MenuOptionsOverlay/CenterContainer/OptionsPanel
@onready var sfx_slider: HSlider = $MenuOptionsOverlay/CenterContainer/OptionsPanel/Margin/VBox/SfxRow/SfxVolume
@onready var sfx_value: Label = $MenuOptionsOverlay/CenterContainer/OptionsPanel/Margin/VBox/SfxRow/SfxValue
@onready var options_dimmer: ColorRect = $MenuOptionsOverlay/Dimmer
var _anim_speed_option: OptionButton

func _ready() -> void:
	super._ready()
	if is_instance_valid(art_retry):
		art_retry.custom_minimum_size = Vector2(maxf(art_retry.custom_minimum_size.x, 120.0), maxf(art_retry.custom_minimum_size.y, 46.0))
	if is_instance_valid(options_dimmer):
		options_dimmer.gui_input.connect(_on_options_dimmer_input)
	_ensure_animation_speed_row()
	_sync_sfx_slider()
	_apply_safe_area()
	get_viewport().size_changed.connect(_apply_safe_area)
	ArtDownload.progress_changed.connect(_on_art_progress)
	ArtDownload.finished.connect(_on_art_finished)
	_refresh_art_status()
	if not ArtDownload.has_started:
		ArtDownload.start()

func _ensure_animation_speed_row() -> void:
	if not is_instance_valid(sfx_slider):
		return
	var sfx_row := sfx_slider.get_parent()
	if not is_instance_valid(sfx_row) or not is_instance_valid(sfx_row.get_parent()):
		return
	var parent := sfx_row.get_parent()
	if parent.get_node_or_null("AnimSpeedRow") != null:
		_anim_speed_option = parent.find_child("AnimSpeedOption", true, false) as OptionButton
		return
	var row := HBoxContainer.new()
	row.name = "AnimSpeedRow"
	row.add_theme_constant_override("separation", 14)
	var lbl := Label.new()
	lbl.name = "AnimSpeedLabel"
	lbl.text = "ANIMATIONS"
	lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	lbl.add_theme_font_override("font", LABEL_FONT)
	lbl.add_theme_font_size_override("font_size", 22)
	row.add_child(lbl)
	_anim_speed_option = OptionButton.new()
	_anim_speed_option.name = "AnimSpeedOption"
	_anim_speed_option.custom_minimum_size = Vector2(210.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	_anim_speed_option.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for i in range(MotionTokens.SPEED_LABELS.size()):
		_anim_speed_option.add_item(MotionTokens.SPEED_LABELS[i], i)
	_anim_speed_option.item_selected.connect(_on_animation_speed_selected)
	row.add_child(_anim_speed_option)
	parent.add_child(row)
	parent.move_child(row, sfx_row.get_index() + 1)

func _on_animation_speed_selected(index: int) -> void:
	O.set_animation_speed(index)
	SFX.play(&"ui_confirm")

func _apply_safe_area() -> void:
	var safe := TouchInput.get_safe_insets(get_viewport())
	if is_instance_valid(omen_logo):
		omen_logo.offset_top = 48.0 + float(safe["top"])
		omen_logo.offset_bottom = 204.0 + float(safe["top"])
	if is_instance_valid(options_button):
		options_button.offset_top = 24.0 + float(safe["top"])
		options_button.offset_bottom = 72.0 + float(safe["top"])
		options_button.offset_right = -(24.0 + float(safe["right"]))
		options_button.offset_left = -(162.0 + float(safe["right"]))
	if is_instance_valid(art_container):
		art_container.add_theme_constant_override("margin_left", int(roundf(32.0 + float(safe["left"]))))
		art_container.add_theme_constant_override("margin_right", int(roundf(32.0 + float(safe["right"]))))
		art_container.add_theme_constant_override("margin_bottom", int(roundf(16.0 + float(safe["bottom"]))))

func _exit_tree() -> void:
	if ArtDownload.progress_changed.is_connected(_on_art_progress):
		ArtDownload.progress_changed.disconnect(_on_art_progress)
	if ArtDownload.finished.is_connected(_on_art_finished):
		ArtDownload.finished.disconnect(_on_art_finished)

func _sync_sfx_slider() -> void:
	if is_instance_valid(sfx_slider):
		var bus_index := AudioServer.get_bus_index("SFX")
		if bus_index >= 0:
			sfx_slider.set_value_no_signal(0.0 if AudioServer.is_bus_mute(bus_index) else db_to_linear(AudioServer.get_bus_volume_db(bus_index)) * 100.0)
		_update_sfx_value(sfx_slider.value)
	if is_instance_valid(_anim_speed_option):
		_anim_speed_option.select(clampi(O.animation_speed, MotionTokens.SPEED_NORMAL, MotionTokens.SPEED_REDUCED))

func _on_options_pressed() -> void:
	SFX.play(&"ui_confirm")
	_sync_sfx_slider()
	if is_instance_valid(options_overlay):
		options_overlay.visible = not options_overlay.visible
		if options_overlay.visible:
			MotionTokens.animate_modal_open(self, options_dimmer, options_panel, 0.18)

func _on_close_options_pressed() -> void:
	SFX.play(&"ui_confirm")
	if is_instance_valid(options_overlay):
		options_overlay.hide()

func _on_options_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event) or (event is InputEventScreenTouch and not event.pressed and not TouchInput.is_touch_canceled(event)):
		_on_close_options_pressed()
		accept_event()

func _on_sfx_volume_changed(value: float) -> void:
	O.set_sfx_volume(value)
	_update_sfx_value(value)

func _update_sfx_value(value: float) -> void:
	if is_instance_valid(sfx_value):
		sfx_value.text = "%d%%" % roundi(value)

func _refresh_art_status() -> void:
	art_container.visible = not _art_is_complete(ArtDownload.last_total, ArtDownload.last_completed, ArtDownload.last_failed_count, ArtDownload.last_problem)
	art_progress.max_value = maxi(1, ArtDownload.last_total)
	art_progress.value = ArtDownload.last_completed
	art_status.text = ArtDownload.last_message
	art_retry.visible = ArtDownload.last_problem != "" and not ArtDownload.is_running()

func _on_art_progress(completed: int, total: int, message: String) -> void:
	art_container.show()
	art_progress.max_value = maxi(1, total)
	art_progress.value = completed
	art_status.text = message
	art_retry.hide()

func _on_art_finished(total: int, existing: int, downloaded: int, failed: Array, problem: String) -> void:
	art_container.visible = not _art_is_complete(total, total, failed.size(), problem)
	art_progress.max_value = maxi(1, total)
	art_progress.value = total
	if problem.is_empty():
		art_status.text = "Card art ready: %d local, %d downloaded, %d placeholders" % [existing, downloaded, failed.size()]
	else:
		art_status.text = "Card art unavailable: %s (placeholders enabled)" % problem
	art_retry.visible = not problem.is_empty()

func _on_art_retry_pressed() -> void:
	art_retry.hide()
	ArtDownload.start()

func _art_is_complete(total: int, completed: int, failed_count: int, problem: String) -> bool:
	return total > 0 and completed >= total and failed_count == 0 and problem.is_empty()
