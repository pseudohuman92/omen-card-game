extends RefCounted
## Isolated MainMenu layout, icon/art asset, and CardPreview reminder checks.

static func run(ctx):
	O.smart_pass = false
	GS.playerId = "player"
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	var menu_buttons = menu.get_node("VBoxContainer")
	ctx.expect(menu_buttons.size.distance_to(menu_buttons.get_combined_minimum_size()) <= 1.0,
		"Main-menu container wraps its buttons")
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "menu")
	menu.queue_free()
	ctx.expect(load(CS.text_icons["{Use}"]) is Texture2D, "Use action text icon imports as a texture")
	for badge_path in [CS.DEPLOYING_ICON_PATH, CS.STUDIED_ICON_PATH, CS.KEYWORD_ICON_DIR + "cannot_play.png"]:
		var badge_tex = load(badge_path)
		ctx.expect(badge_tex is Texture2D and badge_tex.get_width() == 512 and badge_tex.get_height() == 512,
			"Status badge icon %s imports as a 512x512 Texture2D" % badge_path.get_file())
	var preview_script = preload("res://src/Cards/CardPreview.gd")
	ctx.expect(CS.KEYWORD_ICON_ORDER.size() == 23
		and not CS.KEYWORD_ICON_ORDER.has("Research")
		and not CS.KEYWORD_ICON_ORDER.has("Graft"),
		"Keyword icon order covers the 23 approved keywords and excludes retired Research and Graft")
	for keyword_name in CS.KEYWORD_ICON_ORDER:
		var kw_tex = load(CS.KEYWORD_ICON_DIR + keyword_name.to_snake_case() + ".png")
		ctx.expect(kw_tex is Texture2D and kw_tex.get_width() == 512 and kw_tex.get_height() == 512,
			"Keyword icon %s imports as a 512x512 square Texture2D" % keyword_name)
		ctx.expect(preview_script.DESCRIPTIONS.has(keyword_name) and not str(preview_script.DESCRIPTIONS[keyword_name]).is_empty(),
			"CardPreview carries reminder description for %s" % keyword_name)
	ctx.expect(load("res://assets/card-images/base/Threshold Assassin.png") is Texture2D, "Approved Threshold Assassin art imports as a texture")
	ArtDownload._report_finished(10, 10, 0, [], "")
	var returned_menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(returned_menu)
	await ctx.get_tree().process_frame
	ctx.expect(not returned_menu.art_container.visible,
		"MainMenu hides ArtDownloadStatus after local card art check completes")
	returned_menu.queue_free()
	await ctx.get_tree().process_frame

	# OMEN-CLIENT-UX-001: Settings persistence round-trip & MainMenu <-> OptionsOverlay sync.
	var prev_settings := {
		"master_volume": O.master_volume,
		"master_muted": O.master_muted,
		"sfx_volume": O.sfx_volume,
		"sfx_muted": O.sfx_muted,
		"music_volume": O.music_volume,
		"music_muted": O.music_muted,
		"animation_speed": O.animation_speed,
		"smart_pass": O.smart_pass,
		"action_log_visible_by_default": O.action_log_visible_by_default,
	}
	var cfg_path := "user://settings_ux_regression.cfg"
	O.set_master_volume(75.0, false)
	O.set_master_muted(false, false)
	O.set_sfx_volume(35.0, false)
	O.set_sfx_muted(true, false)
	O.set_music_volume(62.0, false)
	O.set_music_muted(false, false)
	O.set_animation_speed(1, false)
	O.set_smart_pass(false, false)
	O.set_action_log_visible_by_default(true, false)
	ctx.expect(O.save_settings(cfg_path) == OK, "Options.save_settings writes user://settings_ux_regression.cfg")

	# Reset in-memory values and reload from disk.
	O.master_volume = 10.0
	O.master_muted = true
	O.sfx_volume = 90.0
	O.sfx_muted = false
	O.music_volume = 15.0
	O.music_muted = true
	O.animation_speed = 0
	O.smart_pass = true
	O.action_log_visible_by_default = false
	ctx.expect(O.load_settings(cfg_path) == OK, "Options.load_settings reloads persisted settings")
	ctx.expect(is_equal_approx(O.master_volume, 75.0) and not O.master_muted,
		"Master volume and mute round-trip from settings.cfg")
	ctx.expect(is_equal_approx(O.sfx_volume, 35.0) and O.sfx_muted,
		"SFX volume and mute round-trip from settings.cfg")
	ctx.expect(is_equal_approx(O.music_volume, 62.0) and not O.music_muted,
		"Music volume and mute round-trip from settings.cfg")
	ctx.expect(O.animation_speed == 1 and not O.smart_pass and O.action_log_visible_by_default,
		"Animation speed and UX toggles round-trip from settings.cfg")
	var sfx_bus := AudioServer.get_bus_index("SFX")
	var music_bus := AudioServer.get_bus_index("Music")
	ctx.expect(sfx_bus >= 0 and AudioServer.is_bus_mute(sfx_bus),
		"Persisted sfx_muted mutes the SFX audio bus on reload")
	ctx.expect(music_bus >= 0 and not AudioServer.is_bus_mute(music_bus),
		"Persisted unmuted Music volume unmutes the Music audio bus on reload")

	# Verify MainMenu options overlay and in-match OptionsOverlay stay in sync.
	var sync_menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	var sync_board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	sync_board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(sync_menu)
	ctx.root.add_child(sync_board)
	await ctx.get_tree().process_frame
	var menu_master := sync_menu.find_child("MasterVolume", true, false) as HSlider
	var board_master := sync_board.find_child("MasterVolume", true, false) as HSlider
	var menu_music := sync_menu.find_child("MusicVolume", true, false) as HSlider
	var board_music := sync_board.find_child("MusicVolume", true, false) as HSlider
	var menu_sp := sync_menu.find_child("SmartPassCheck", true, false) as CheckButton
	var board_sp := sync_board.find_child("SmartPassCheck", true, false) as CheckButton
	var menu_al := sync_menu.find_child("ActionLogCheck", true, false) as CheckButton
	var board_al := sync_board.find_child("ActionLogCheck", true, false) as CheckButton
	ctx.expect(menu_master != null and board_master != null and menu_music != null and board_music != null,
		"Both MainMenu and OptionsOverlay expose Master and Music volume sliders")
	ctx.expect(menu_sp != null and board_sp != null and menu_al != null and board_al != null,
		"Both MainMenu and OptionsOverlay expose SmartPass and ActionLog UX toggles")
	O.set_master_volume(88.0, false)
	O.set_smart_pass(true, false)
	O.set_action_log_visible_by_default(false, false)
	ctx.expect(is_equal_approx(menu_master.value, 88.0) and is_equal_approx(board_master.value, 88.0),
		"MainMenu and OptionsOverlay stay synchronized on Master volume updates")
	ctx.expect(menu_sp.button_pressed and board_sp.button_pressed and not menu_al.button_pressed and not board_al.button_pressed,
		"MainMenu and OptionsOverlay stay synchronized on UX toggle updates")
	sync_board.hide()
	sync_menu.options_overlay.show()
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "options_overlay_ux")
	sync_menu.queue_free()
	sync_board.queue_free()
	DirAccess.remove_absolute(ProjectSettings.globalize_path(cfg_path))
	O.set_master_volume(prev_settings.master_volume, false)
	O.set_master_muted(prev_settings.master_muted, false)
	O.set_sfx_volume(prev_settings.sfx_volume, false)
	O.set_sfx_muted(prev_settings.sfx_muted, false)
	O.set_music_volume(prev_settings.music_volume, false)
	O.set_music_muted(prev_settings.music_muted, false)
	O.set_animation_speed(prev_settings.animation_speed, false)
	O.set_smart_pass(false, false)
	O.set_action_log_visible_by_default(prev_settings.action_log_visible_by_default, false)
	await ctx.get_tree().process_frame
