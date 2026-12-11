extends RefCounted
## Builds and synchronizes the shared audio, animation, and UX settings controls
## used by both MainMenu's MenuOptionsOverlay and GameBoard's OptionsOverlay.

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const SOUND_ON_ICON = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_on_64.png")
const SOUND_OFF_ICON = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_off_64.png")
const LABEL_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

static func build(sfx_row: HBoxContainer, sfx_slider: HSlider, sfx_value: Label, font_size: int = 20) -> Dictionary:
	var refs := {
		"master_slider": null,
		"master_value": null,
		"master_mute": null,
		"sfx_slider": sfx_slider,
		"sfx_value": sfx_value,
		"sfx_mute": null,
		"music_slider": null,
		"music_value": null,
		"music_mute": null,
		"anim_speed_option": null,
		"smart_pass_check": null,
		"action_log_check": null,
	}
	if not is_instance_valid(sfx_row) or not is_instance_valid(sfx_row.get_parent()):
		return refs
	var parent := sfx_row.get_parent()
	if is_instance_valid(sfx_slider):
		sfx_slider.min_value = 0.0
		sfx_slider.max_value = 100.0
		sfx_slider.step = 1.0
		sfx_slider.custom_minimum_size.y = maxf(sfx_slider.custom_minimum_size.y, TouchInput.MIN_TOUCH_TARGET_SIZE)

	# Add interactive mute toggle button at the start of SfxRow (preserving SfxSlider/SfxValue).
	var existing_sfx_mute := sfx_row.get_node_or_null("SfxMuteButton") as Button
	if existing_sfx_mute == null:
		var old_icon := sfx_row.get_node_or_null("SfxIcon")
		if old_icon != null:
			old_icon.queue_free()
		existing_sfx_mute = _make_mute_button("SfxMuteButton", "Mute or unmute Sound Effects")
		existing_sfx_mute.toggled.connect(func(pressed: bool):
			O.set_sfx_muted(pressed)
		)
		sfx_row.add_child(existing_sfx_mute)
		sfx_row.move_child(existing_sfx_mute, 0)
	refs["sfx_mute"] = existing_sfx_mute

	# Master volume row directly above SfxRow.
	var master_row := parent.get_node_or_null("MasterRow") as HBoxContainer
	if master_row == null:
		var created := _make_audio_row(
			"Master", "MASTER", font_size,
			func(val: float): O.set_master_volume(val),
			func(pressed: bool): O.set_master_muted(pressed)
		)
		master_row = created.row
		parent.add_child(master_row)
		parent.move_child(master_row, sfx_row.get_index())
		refs["master_slider"] = created.slider
		refs["master_value"] = created.value
		refs["master_mute"] = created.mute
	else:
		refs["master_slider"] = master_row.find_child("MasterVolume", true, false) as HSlider
		refs["master_value"] = master_row.find_child("MasterValue", true, false) as Label
		refs["master_mute"] = master_row.find_child("MasterMuteButton", true, false) as Button

	# Music volume row directly below SfxRow.
	var insert_idx := sfx_row.get_index() + 1
	var music_row := parent.get_node_or_null("MusicRow") as HBoxContainer
	if music_row == null:
		var created_music := _make_audio_row(
			"Music", "MUSIC", font_size,
			func(val: float): O.set_music_volume(val),
			func(pressed: bool): O.set_music_muted(pressed)
		)
		music_row = created_music.row
		parent.add_child(music_row)
		parent.move_child(music_row, insert_idx)
		refs["music_slider"] = created_music.slider
		refs["music_value"] = created_music.value
		refs["music_mute"] = created_music.mute
	else:
		refs["music_slider"] = music_row.find_child("MusicVolume", true, false) as HSlider
		refs["music_value"] = music_row.find_child("MusicValue", true, false) as Label
		refs["music_mute"] = music_row.find_child("MusicMuteButton", true, false) as Button
	insert_idx = music_row.get_index() + 1

	# Animation speed row.
	var anim_row := parent.get_node_or_null("AnimSpeedRow") as HBoxContainer
	if anim_row == null:
		anim_row = HBoxContainer.new()
		anim_row.name = "AnimSpeedRow"
		anim_row.add_theme_constant_override("separation", 14)
		var lbl := Label.new()
		lbl.name = "AnimSpeedLabel"
		lbl.text = "ANIMATIONS"
		lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		lbl.add_theme_font_override("font", LABEL_FONT)
		lbl.add_theme_font_size_override("font_size", font_size)
		anim_row.add_child(lbl)
		var opt := OptionButton.new()
		opt.name = "AnimSpeedOption"
		opt.custom_minimum_size = Vector2(210.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
		opt.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		for i in range(MotionTokens.SPEED_LABELS.size()):
			opt.add_item(MotionTokens.SPEED_LABELS[i], i)
		opt.item_selected.connect(func(index: int):
			O.set_animation_speed(index)
			SFX.play(&"ui_confirm")
		)
		anim_row.add_child(opt)
		parent.add_child(anim_row)
		parent.move_child(anim_row, insert_idx)
		refs["anim_speed_option"] = opt
	else:
		refs["anim_speed_option"] = anim_row.find_child("AnimSpeedOption", true, false) as OptionButton
	insert_idx = anim_row.get_index() + 1

	# UX toggle: Auto-Pass Empty Priority.
	var smart_pass_row := parent.get_node_or_null("SmartPassRow") as HBoxContainer
	if smart_pass_row == null:
		var created_sp := _make_toggle_row(
			"SmartPass", "AUTO-PASS EMPTY PRIORITY", font_size,
			func(enabled: bool):
				O.set_smart_pass(enabled)
				SFX.play(&"ui_confirm")
		)
		smart_pass_row = created_sp.row
		parent.add_child(smart_pass_row)
		parent.move_child(smart_pass_row, insert_idx)
		refs["smart_pass_check"] = created_sp.check
	else:
		refs["smart_pass_check"] = smart_pass_row.find_child("SmartPassCheck", true, false) as CheckButton
	insert_idx = smart_pass_row.get_index() + 1

	# UX toggle: Action Log Open by Default.
	var action_log_row := parent.get_node_or_null("ActionLogRow") as HBoxContainer
	if action_log_row == null:
		var created_al := _make_toggle_row(
			"ActionLog", "ACTION LOG OPEN BY DEFAULT", font_size,
			func(enabled: bool):
				O.set_action_log_visible_by_default(enabled)
				SFX.play(&"ui_confirm")
		)
		action_log_row = created_al.row
		parent.add_child(action_log_row)
		parent.move_child(action_log_row, insert_idx)
		refs["action_log_check"] = created_al.check
	else:
		refs["action_log_check"] = action_log_row.find_child("ActionLogCheck", true, false) as CheckButton

	sync(refs)
	return refs

static func sync(refs: Dictionary) -> void:
	_sync_audio_triplet(
		refs.get("master_slider"), refs.get("master_value"), refs.get("master_mute"),
		O.master_volume, O.master_muted
	)
	_sync_audio_triplet(
		refs.get("sfx_slider"), refs.get("sfx_value"), refs.get("sfx_mute"),
		O.sfx_volume, O.sfx_muted
	)
	_sync_audio_triplet(
		refs.get("music_slider"), refs.get("music_value"), refs.get("music_mute"),
		O.music_volume, O.music_muted
	)
	var anim_opt := refs.get("anim_speed_option") as OptionButton
	if is_instance_valid(anim_opt):
		anim_opt.select(clampi(O.animation_speed, MotionTokens.SPEED_NORMAL, MotionTokens.SPEED_REDUCED))
	var sp_check := refs.get("smart_pass_check") as CheckButton
	if is_instance_valid(sp_check):
		sp_check.set_pressed_no_signal(O.smart_pass)
	var al_check := refs.get("action_log_check") as CheckButton
	if is_instance_valid(al_check):
		al_check.set_pressed_no_signal(O.action_log_visible_by_default)

static func _sync_audio_triplet(slider, value_label, mute_btn, volume: float, muted: bool) -> void:
	var effective_mute := muted or volume <= 0.5
	if is_instance_valid(slider):
		slider.set_value_no_signal(volume)
	if is_instance_valid(value_label):
		value_label.text = "MUTE" if muted else "%d%%" % roundi(volume)
	if is_instance_valid(mute_btn):
		mute_btn.set_pressed_no_signal(muted)
		mute_btn.icon = SOUND_OFF_ICON if effective_mute else SOUND_ON_ICON

static func _make_mute_button(btn_name: String, tip: String) -> Button:
	var btn := Button.new()
	btn.name = btn_name
	btn.toggle_mode = true
	btn.flat = true
	btn.icon = SOUND_ON_ICON
	btn.expand_icon = true
	btn.icon_alignment = HORIZONTAL_ALIGNMENT_CENTER
	btn.custom_minimum_size = Vector2(TouchInput.MIN_TOUCH_TARGET_SIZE, TouchInput.MIN_TOUCH_TARGET_SIZE)
	btn.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	btn.tooltip_text = tip
	btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	var empty := StyleBoxEmpty.new()
	empty.content_margin_left = 8
	empty.content_margin_right = 8
	empty.content_margin_top = 8
	empty.content_margin_bottom = 8
	for state_name in ["normal", "hover", "pressed", "focus"]:
		btn.add_theme_stylebox_override(state_name, empty)
	return btn

static func _make_audio_row(prefix: String, label_text: String, font_size: int,
		on_volume: Callable, on_mute: Callable) -> Dictionary:
	var row := HBoxContainer.new()
	row.name = prefix + "Row"
	row.add_theme_constant_override("separation", 12)
	var mute_btn := _make_mute_button(prefix + "MuteButton", "Mute or unmute " + label_text)
	mute_btn.toggled.connect(on_mute)
	row.add_child(mute_btn)
	var lbl := Label.new()
	lbl.name = prefix + "Label"
	lbl.text = label_text
	lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	lbl.add_theme_font_override("font", LABEL_FONT)
	lbl.add_theme_font_size_override("font_size", font_size)
	row.add_child(lbl)
	var slider := HSlider.new()
	slider.name = prefix + "Volume"
	slider.min_value = 0.0
	slider.max_value = 100.0
	slider.step = 1.0
	slider.custom_minimum_size = Vector2(200.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	slider.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	slider.value_changed.connect(on_volume)
	row.add_child(slider)
	var val := Label.new()
	val.name = prefix + "Value"
	val.custom_minimum_size = Vector2(54.0, 0.0)
	val.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	val.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	val.add_theme_font_override("font", LABEL_FONT)
	val.add_theme_font_size_override("font_size", font_size)
	row.add_child(val)
	return {"row": row, "mute": mute_btn, "slider": slider, "value": val}

static func _make_toggle_row(prefix: String, label_text: String, font_size: int, on_toggled: Callable) -> Dictionary:
	var row := HBoxContainer.new()
	row.name = prefix + "Row"
	row.add_theme_constant_override("separation", 12)
	var lbl := Label.new()
	lbl.name = prefix + "Label"
	lbl.text = label_text
	lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	lbl.add_theme_font_override("font", LABEL_FONT)
	lbl.add_theme_font_size_override("font_size", font_size)
	row.add_child(lbl)
	var check := CheckButton.new()
	check.name = prefix + "Check"
	check.custom_minimum_size = Vector2(64.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	check.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	check.toggled.connect(on_toggled)
	row.add_child(check)
	return {"row": row, "check": check}
