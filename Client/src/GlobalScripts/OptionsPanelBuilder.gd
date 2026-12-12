extends RefCounted
## Builds and synchronizes the shared audio, animation, UX, and Appearance/Themes
## settings controls used by both MainMenu's MenuOptionsOverlay and GameBoard's OptionsOverlay.

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const SOUND_ON_ICON = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_on_64.png")
const SOUND_OFF_ICON = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_off_64.png")
const LABEL_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")
const BODY_FONT = preload("res://assets/fonts/Barlow-Regular.ttf")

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
		"tab_audio_ux": null,
		"tab_appearance": null,
		"audio_ux_section": null,
		"appearance_section": null,
		"theme_option": null,
		"backdrop_option": null,
		"card_back_option": null,
		"theme_swatch_buttons": {},
		"preview_card": null,
		"preview_subtitle": null,
		"preview_wcag": null,
		"preview_chips": [],
		"backdrop_swatch": null,
		"card_back_swatch": null,
		"reset_appearance_button": null,
		"active_tab": "audio_ux",
	}
	if not is_instance_valid(sfx_row) or not is_instance_valid(sfx_row.get_parent()):
		return refs
	var root_vbox := sfx_row.get_parent()
	if is_instance_valid(sfx_slider):
		sfx_slider.min_value = 0.0
		sfx_slider.max_value = 100.0
		sfx_slider.step = 1.0
		sfx_slider.custom_minimum_size.y = maxf(sfx_slider.custom_minimum_size.y, TouchInput.MIN_TOUCH_TARGET_SIZE)

	# Ensure the two tabbed sections and tab switcher exist inside root_vbox.
	var insert_at := sfx_row.get_index()
	var tab_bar := root_vbox.get_node_or_null("OptionsTabBar") as HBoxContainer
	var audio_section := root_vbox.get_node_or_null("AudioUxSection") as VBoxContainer
	var appearance_section := root_vbox.get_node_or_null("AppearanceSection") as VBoxContainer

	if tab_bar == null:
		tab_bar = HBoxContainer.new()
		tab_bar.name = "OptionsTabBar"
		tab_bar.add_theme_constant_override("separation", 10)
		var btn_audio := _make_tab_button("OptionsTabAudioUx", "AUDIO & UX", font_size)
		var btn_app := _make_tab_button("OptionsTabAppearance", "APPEARANCE", font_size)
		tab_bar.add_child(btn_audio)
		tab_bar.add_child(btn_app)
		root_vbox.add_child(tab_bar)
		root_vbox.move_child(tab_bar, insert_at)
		insert_at = tab_bar.get_index() + 1
		refs["tab_audio_ux"] = btn_audio
		refs["tab_appearance"] = btn_app
	else:
		refs["tab_audio_ux"] = tab_bar.get_node_or_null("OptionsTabAudioUx") as Button
		refs["tab_appearance"] = tab_bar.get_node_or_null("OptionsTabAppearance") as Button
		insert_at = tab_bar.get_index() + 1

	if audio_section == null:
		audio_section = VBoxContainer.new()
		audio_section.name = "AudioUxSection"
		audio_section.add_theme_constant_override("separation", 12)
		root_vbox.add_child(audio_section)
		root_vbox.move_child(audio_section, insert_at)
		if sfx_row.get_parent() == root_vbox:
			sfx_row.reparent(audio_section, false)
	refs["audio_ux_section"] = audio_section

	if appearance_section == null:
		appearance_section = VBoxContainer.new()
		appearance_section.name = "AppearanceSection"
		appearance_section.add_theme_constant_override("separation", 12)
		appearance_section.visible = false
		root_vbox.add_child(appearance_section)
		root_vbox.move_child(appearance_section, audio_section.get_index() + 1)
	refs["appearance_section"] = appearance_section

	# Wire tab buttons once.
	var tab_audio_btn := refs["tab_audio_ux"] as Button
	var tab_app_btn := refs["tab_appearance"] as Button
	if is_instance_valid(tab_audio_btn) and not tab_audio_btn.has_meta("_omen_tab_wired"):
		tab_audio_btn.set_meta("_omen_tab_wired", true)
		tab_audio_btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			set_active_tab(refs, "audio_ux")
		)
	if is_instance_valid(tab_app_btn) and not tab_app_btn.has_meta("_omen_tab_wired"):
		tab_app_btn.set_meta("_omen_tab_wired", true)
		tab_app_btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			set_active_tab(refs, "appearance")
		)

	# --- AUDIO & UX SECTION ---
	var parent := audio_section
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
		var lbl := _make_row_label("AnimSpeedLabel", "ANIMATIONS", font_size)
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
	insert_idx = action_log_row.get_index() + 1

	# UX / Accessibility toggle: Always Show Rules Text on Textless Cards.
	var textless_rules_row := parent.get_node_or_null("TextlessRulesTextRow") as HBoxContainer
	if textless_rules_row == null:
		var created_tr := _make_toggle_row(
			"TextlessRulesText", "ALWAYS SHOW RULES TEXT ON TEXTLESS CARDS", font_size,
			func(enabled: bool):
				O.set_always_show_rules_text_on_textless(enabled)
				SFX.play(&"ui_confirm")
		)
		textless_rules_row = created_tr.row
		parent.add_child(textless_rules_row)
		parent.move_child(textless_rules_row, insert_idx)
		refs["textless_rules_check"] = created_tr.check
	else:
		refs["textless_rules_check"] = textless_rules_row.find_child("TextlessRulesTextCheck", true, false) as CheckButton

	# --- APPEARANCE / THEMES SECTION ---
	_build_appearance_section(appearance_section, refs, font_size)

	set_active_tab(refs, "audio_ux")
	sync(refs)
	return refs

static func _build_appearance_section(section: VBoxContainer, refs: Dictionary, font_size: int) -> void:
	if section.get_child_count() > 0:
		refs["theme_option"] = section.find_child("ThemePresetOption", true, false) as OptionButton
		refs["backdrop_option"] = section.find_child("BoardBackdropOption", true, false) as OptionButton
		refs["card_back_option"] = section.find_child("CardBackAccentOption", true, false) as OptionButton
		refs["preview_card"] = section.find_child("ThemePreviewCard", true, false) as PanelContainer
		refs["preview_subtitle"] = section.find_child("ThemePreviewSubtitle", true, false) as Label
		refs["preview_wcag"] = section.find_child("ThemePreviewWcag", true, false) as Label
		refs["backdrop_swatch"] = section.find_child("BoardBackdropSwatch", true, false) as ColorRect
		refs["card_back_swatch"] = section.find_child("CardBackAccentSwatch", true, false) as ColorRect
		refs["reset_appearance_button"] = section.find_child("ResetAppearanceButton", true, false) as Button
		return

	# 1. Theme preset selector row.
	var theme_row := HBoxContainer.new()
	theme_row.name = "ThemePresetRow"
	theme_row.add_theme_constant_override("separation", 12)
	theme_row.add_child(_make_row_label("ThemePresetLabel", "THEME PRESET", font_size))
	var theme_opt := OptionButton.new()
	theme_opt.name = "ThemePresetOption"
	theme_opt.custom_minimum_size = Vector2(260.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	theme_opt.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	var theme_ids := ThemeManager.get_theme_ids()
	for i in range(theme_ids.size()):
		var tid := theme_ids[i]
		var pal := ThemeManager.get_palette(tid)
		theme_opt.add_item(str(pal["name"]), i)
		theme_opt.set_item_metadata(i, tid)
	theme_opt.item_selected.connect(func(index: int):
		var chosen := str(theme_opt.get_item_metadata(index))
		O.set_theme_id(chosen)
		SFX.play(&"ui_confirm")
	)
	theme_row.add_child(theme_opt)
	section.add_child(theme_row)
	refs["theme_option"] = theme_opt

	# 2. Quick-pick swatch buttons for instant 1-click theme preview.
	var swatch_grid := GridContainer.new()
	swatch_grid.name = "ThemeSwatchGrid"
	swatch_grid.columns = 4
	swatch_grid.add_theme_constant_override("h_separation", 8)
	swatch_grid.add_theme_constant_override("v_separation", 8)
	var swatch_buttons: Dictionary = {}
	for tid in theme_ids:
		var pal := ThemeManager.get_palette(tid)
		var chip_btn := Button.new()
		chip_btn.name = "ThemeSwatch_" + tid
		chip_btn.custom_minimum_size = Vector2(118.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
		chip_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		chip_btn.tooltip_text = "%s — %s" % [pal["name"], pal["subtitle"]]
		chip_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		chip_btn.add_theme_font_override("font", LABEL_FONT)
		chip_btn.add_theme_font_size_override("font_size", max(14, font_size - 4))
		chip_btn.text = str(pal["short_name"]).to_upper()
		var tid_copy := tid
		chip_btn.pressed.connect(func():
			O.set_theme_id(tid_copy)
			SFX.play(&"ui_confirm")
		)
		swatch_grid.add_child(chip_btn)
		swatch_buttons[tid] = chip_btn
	section.add_child(swatch_grid)
	refs["theme_swatch_buttons"] = swatch_buttons

	# 3. Live Palette Preview card (swatches + subtitle + WCAG contrast readout).
	var preview_card := PanelContainer.new()
	preview_card.name = "ThemePreviewCard"
	preview_card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	var preview_vbox := VBoxContainer.new()
	preview_vbox.add_theme_constant_override("separation", 6)
	preview_card.add_child(preview_vbox)

	var preview_top := HBoxContainer.new()
	preview_top.add_theme_constant_override("separation", 8)
	var sub_lbl := Label.new()
	sub_lbl.name = "ThemePreviewSubtitle"
	sub_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	sub_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	sub_lbl.add_theme_font_override("font", BODY_FONT)
	sub_lbl.add_theme_font_size_override("font_size", 14)
	preview_top.add_child(sub_lbl)
	var wcag_lbl := Label.new()
	wcag_lbl.name = "ThemePreviewWcag"
	wcag_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	wcag_lbl.add_theme_font_override("font", LABEL_FONT)
	wcag_lbl.add_theme_font_size_override("font_size", 15)
	preview_top.add_child(wcag_lbl)
	preview_vbox.add_child(preview_top)

	var chips_row := HBoxContainer.new()
	chips_row.name = "ThemePreviewSwatches"
	chips_row.add_theme_constant_override("separation", 8)
	var chip_names := ["SURFACE", "ACCENT", "BORDER", "TEXT"]
	var chip_rects: Array = []
	for cname in chip_names:
		var chip_box := HBoxContainer.new()
		chip_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		chip_box.add_theme_constant_override("separation", 6)
		var rect := ColorRect.new()
		rect.custom_minimum_size = Vector2(22.0, 22.0)
		rect.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		chip_box.add_child(rect)
		var clbl := Label.new()
		clbl.text = cname
		clbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		clbl.add_theme_font_override("font", LABEL_FONT)
		clbl.add_theme_font_size_override("font_size", 13)
		chip_box.add_child(clbl)
		chips_row.add_child(chip_box)
		chip_rects.append(rect)
	preview_vbox.add_child(chips_row)
	section.add_child(preview_card)
	refs["preview_card"] = preview_card
	refs["preview_subtitle"] = sub_lbl
	refs["preview_wcag"] = wcag_lbl
	refs["preview_chips"] = chip_rects

	# 4. Board Backdrop selector row.
	var bd_row := HBoxContainer.new()
	bd_row.name = "BoardBackdropRow"
	bd_row.add_theme_constant_override("separation", 10)
	bd_row.add_child(_make_row_label("BoardBackdropLabel", "BOARD BACKDROP", font_size))
	var bd_swatch := ColorRect.new()
	bd_swatch.name = "BoardBackdropSwatch"
	bd_swatch.custom_minimum_size = Vector2(26.0, 26.0)
	bd_swatch.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	bd_row.add_child(bd_swatch)
	var bd_opt := OptionButton.new()
	bd_opt.name = "BoardBackdropOption"
	bd_opt.custom_minimum_size = Vector2(220.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	bd_opt.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for i in range(ThemeManager.BACKDROP_ORDER.size()):
		var bid := ThemeManager.BACKDROP_ORDER[i]
		bd_opt.add_item(str(ThemeManager.BOARD_BACKDROPS[bid]["name"]), i)
		bd_opt.set_item_metadata(i, bid)
	bd_opt.item_selected.connect(func(index: int):
		var chosen := str(bd_opt.get_item_metadata(index))
		O.set_board_backdrop_id(chosen)
		SFX.play(&"ui_confirm")
	)
	bd_row.add_child(bd_opt)
	section.add_child(bd_row)
	refs["backdrop_option"] = bd_opt
	refs["backdrop_swatch"] = bd_swatch

	# 5. Card-Back Accent selector row.
	var cb_row := HBoxContainer.new()
	cb_row.name = "CardBackAccentRow"
	cb_row.add_theme_constant_override("separation", 10)
	cb_row.add_child(_make_row_label("CardBackAccentLabel", "CARD-BACK ACCENT", font_size))
	var cb_swatch := ColorRect.new()
	cb_swatch.name = "CardBackAccentSwatch"
	cb_swatch.custom_minimum_size = Vector2(26.0, 26.0)
	cb_swatch.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	cb_row.add_child(cb_swatch)
	var cb_opt := OptionButton.new()
	cb_opt.name = "CardBackAccentOption"
	cb_opt.custom_minimum_size = Vector2(220.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	cb_opt.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for i in range(ThemeManager.CARD_BACK_ORDER.size()):
		var cid := ThemeManager.CARD_BACK_ORDER[i]
		cb_opt.add_item(str(ThemeManager.CARD_BACK_ACCENTS[cid]["name"]), i)
		cb_opt.set_item_metadata(i, cid)
	cb_opt.item_selected.connect(func(index: int):
		var chosen := str(cb_opt.get_item_metadata(index))
		O.set_card_back_accent_id(chosen)
		SFX.play(&"ui_confirm")
	)
	cb_row.add_child(cb_opt)
	section.add_child(cb_row)
	refs["card_back_option"] = cb_opt
	refs["card_back_swatch"] = cb_swatch

	# 5b. Player Avatar portrait selector row (15 canonical OMEN characters).
	var avatar_cls := preload("res://src/GameBoard/PlayerAvatar.gd")
	var av_row := HBoxContainer.new()
	av_row.name = "PlayerAvatarRow"
	av_row.add_theme_constant_override("separation", 10)
	av_row.add_child(_make_row_label("PlayerAvatarLabel", "PLAYER AVATAR", font_size))
	var av_preview := TextureRect.new()
	av_preview.name = "PlayerAvatarPreview"
	av_preview.custom_minimum_size = Vector2(36.0, 36.0)
	av_preview.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	av_preview.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	av_preview.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	av_preview.texture = avatar_cls.get_avatar_texture(O.player_avatar_id)
	av_row.add_child(av_preview)
	var av_opt := OptionButton.new()
	av_opt.name = "PlayerAvatarOption"
	av_opt.custom_minimum_size = Vector2(220.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	av_opt.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for i in range(avatar_cls.AVATAR_ORDER.size()):
		var aid: String = avatar_cls.AVATAR_ORDER[i]
		av_opt.add_item(avatar_cls.get_avatar_display_name(aid), i)
		av_opt.set_item_metadata(i, aid)
	av_opt.item_selected.connect(func(index: int):
		var chosen := str(av_opt.get_item_metadata(index))
		O.set_player_avatar_id(chosen)
		SFX.play(&"ui_confirm")
	)
	av_row.add_child(av_opt)
	section.add_child(av_row)
	refs["avatar_option"] = av_opt
	refs["avatar_preview"] = av_preview

	# 6. Reset Appearance button.
	var reset_btn := Button.new()
	reset_btn.name = "ResetAppearanceButton"
	reset_btn.text = "RESET APPEARANCE TO DEFAULT"
	reset_btn.theme_type_variation = &"GhostButton"
	reset_btn.custom_minimum_size = Vector2(0.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	reset_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	reset_btn.add_theme_font_override("font", LABEL_FONT)
	reset_btn.add_theme_font_size_override("font_size", max(16, font_size - 2))
	reset_btn.pressed.connect(func():
		O.reset_appearance_defaults()
		SFX.play(&"ui_confirm")
	)
	section.add_child(reset_btn)
	refs["reset_appearance_button"] = reset_btn

static func set_active_tab(refs: Dictionary, tab_name: String) -> void:
	var is_appearance := tab_name == "appearance"
	refs["active_tab"] = "appearance" if is_appearance else "audio_ux"
	var audio_sec := refs.get("audio_ux_section") as Control
	var app_sec := refs.get("appearance_section") as Control
	if is_instance_valid(audio_sec):
		audio_sec.visible = not is_appearance
	if is_instance_valid(app_sec):
		app_sec.visible = is_appearance
	var tab_audio := refs.get("tab_audio_ux") as Button
	var tab_app := refs.get("tab_appearance") as Button
	if is_instance_valid(tab_audio):
		tab_audio.theme_type_variation = &"GhostButton" if is_appearance else &"PrimaryButton"
	if is_instance_valid(tab_app):
		tab_app.theme_type_variation = &"PrimaryButton" if is_appearance else &"GhostButton"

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
	var tr_check := refs.get("textless_rules_check") as CheckButton
	if is_instance_valid(tr_check):
		tr_check.set_pressed_no_signal(O.always_show_rules_text_on_textless)

	# Sync Appearance controls & live swatch preview.
	_select_option_by_metadata(refs.get("theme_option") as OptionButton, O.theme_id)
	_select_option_by_metadata(refs.get("backdrop_option") as OptionButton, O.board_backdrop_id)
	_select_option_by_metadata(refs.get("card_back_option") as OptionButton, O.card_back_accent_id)
	_select_option_by_metadata(refs.get("avatar_option") as OptionButton, O.player_avatar_id)
	_sync_appearance_preview(refs)

static func _select_option_by_metadata(opt: OptionButton, target_id: String) -> void:
	if not is_instance_valid(opt):
		return
	for i in range(opt.item_count):
		if str(opt.get_item_metadata(i)) == target_id:
			opt.select(i)
			return

static func _sync_appearance_preview(refs: Dictionary) -> void:
	var pal := ThemeManager.get_palette(O.theme_id)
	var swatches := ThemeManager.get_theme_swatches(O.theme_id)
	var ratio := ThemeManager.get_primary_contrast_ratio(O.theme_id)
	var wcag_tier := "WCAG AAA" if ratio >= 7.0 else ("WCAG AA" if ratio >= 4.5 else "LOW")

	var preview_card := refs.get("preview_card") as PanelContainer
	if is_instance_valid(preview_card):
		var surf_tint: Color = pal.get("surface_tint", Color.WHITE)
		preview_card.add_theme_stylebox_override("panel", ThemeManager.make_textured_panel("inset", surf_tint, 12.0, 8.0))

	var sub_lbl := refs.get("preview_subtitle") as Label
	if is_instance_valid(sub_lbl):
		sub_lbl.text = str(pal["subtitle"])
		sub_lbl.add_theme_color_override("font_color", pal["text_secondary"])

	var wcag_lbl := refs.get("preview_wcag") as Label
	if is_instance_valid(wcag_lbl):
		wcag_lbl.text = "%s · %.1f:1" % [wcag_tier, ratio]
		wcag_lbl.add_theme_color_override("font_color", pal["accent"])

	var chips: Array = refs.get("preview_chips", [])
	for i in range(mini(chips.size(), swatches.size())):
		var rect := chips[i] as ColorRect
		if is_instance_valid(rect):
			rect.color = swatches[i]

	var bd_swatch := refs.get("backdrop_swatch") as ColorRect
	if is_instance_valid(bd_swatch):
		bd_swatch.color = ThemeManager.get_backdrop_spec(O.theme_id, O.board_backdrop_id)["swatch"]

	var cb_swatch := refs.get("card_back_swatch") as ColorRect
	if is_instance_valid(cb_swatch):
		cb_swatch.color = ThemeManager.get_card_back_spec(O.theme_id, O.card_back_accent_id)["border"]

	var av_preview := refs.get("avatar_preview") as TextureRect
	if is_instance_valid(av_preview):
		var avatar_cls := preload("res://src/GameBoard/PlayerAvatar.gd")
		av_preview.texture = avatar_cls.get_avatar_texture(O.player_avatar_id)

	var swatch_buttons: Dictionary = refs.get("theme_swatch_buttons", {})
	for tid in swatch_buttons.keys():
		var btn := swatch_buttons[tid] as Button
		if not is_instance_valid(btn):
			continue
		var p := ThemeManager.get_palette(str(tid))
		var is_active := str(tid) == O.theme_id
		var tint: Color = p.get("primary_btn_tint", p["accent"]) if is_active else p.get("secondary_btn_tint", p.get("surface_tint", Color.WHITE))
		var variant := "primary" if is_active else "secondary"
		var sb_n := ThemeManager.make_textured_button(variant, "normal", tint, 8.0, 6.0)
		var sb_h := ThemeManager.make_textured_button(variant, "hover", tint.lightened(0.12), 8.0, 6.0)
		var sb_p := ThemeManager.make_textured_button(variant, "pressed", tint.darkened(0.10), 8.0, 6.0)
		btn.add_theme_stylebox_override("normal", sb_n)
		btn.add_theme_stylebox_override("hover", sb_h)
		btn.add_theme_stylebox_override("pressed", sb_p)
		btn.add_theme_color_override("font_color", p["text_primary"])
		btn.add_theme_color_override("font_hover_color", Color.WHITE)

static func _make_tab_button(btn_name: String, label_text: String, font_size: int) -> Button:
	var btn := Button.new()
	btn.name = btn_name
	btn.text = label_text
	btn.custom_minimum_size = Vector2(0.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	btn.add_theme_font_override("font", LABEL_FONT)
	btn.add_theme_font_size_override("font_size", max(16, font_size - 1))
	return btn

static func _make_row_label(lbl_name: String, text: String, font_size: int) -> Label:
	var lbl := Label.new()
	lbl.name = lbl_name
	lbl.text = text
	lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	lbl.add_theme_font_override("font", LABEL_FONT)
	lbl.add_theme_font_size_override("font_size", font_size)
	return lbl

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
	var lbl := _make_row_label(prefix + "Label", label_text, font_size)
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
	var lbl := _make_row_label(prefix + "Label", label_text, font_size)
	row.add_child(lbl)
	var check := CheckButton.new()
	check.name = prefix + "Check"
	check.custom_minimum_size = Vector2(64.0, TouchInput.MIN_TOUCH_TARGET_SIZE)
	check.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	check.toggled.connect(func(enabled: bool):
		if TouchInput.consume_suppressed_press(check):
			return
		on_toggled.call(enabled)
	)
	var touch_state := {"index": -1, "start": Vector2.ZERO}
	check.gui_input.connect(func(event: InputEvent):
		TouchInput.record_pointer_event(event)
		if TouchInput.is_emulated_mouse(event):
			return
		if event is InputEventScreenTouch:
			if event.pressed:
				if int(touch_state["index"]) == -1:
					touch_state["index"] = event.index
					touch_state["start"] = event.position
			elif event.index == int(touch_state["index"]):
				var start_pos: Vector2 = touch_state["start"]
				touch_state["index"] = -1
				if not TouchInput.is_touch_canceled(event) \
						and start_pos.distance_to(event.position) < TouchInput.DRAG_THRESHOLD \
						and Rect2(Vector2.ZERO, check.size).grow(12.0).has_point(event.position):
					var next_val := not check.button_pressed
					check.set_pressed_no_signal(next_val)
					TouchInput.suppress_press(check)
					on_toggled.call(next_val)
					check.accept_event()
	)
	row.add_child(check)
	return {"row": row, "check": check}
