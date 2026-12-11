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
	# OMEN-THEMES-001: 7 curated themes, WCAG contrast, live switching, UI sync, and persistence.
	var ThemeManager = preload("res://src/Themes/ThemeManager.gd")
	var prev_theme_id: String = O.theme_id
	var prev_backdrop_id: String = O.board_backdrop_id
	var prev_card_back_id: String = O.card_back_accent_id
	var expected_themes: Array[String] = [
		"obsidian_amber", "parallax_steel", "strain_moss",
		"covenant_amethyst", "ash_iron", "aegis_containment", "high_contrast"
	]
	ctx.expect(ThemeManager.THEME_ORDER.size() == 7,
		"ThemeManager defines all 7 curated OMEN theme presets")
	for tid in expected_themes:
		var pal: Dictionary = ThemeManager.get_palette(tid)
		var built_theme: Theme = ThemeManager.get_theme(tid)
		var ratio: float = ThemeManager.get_primary_contrast_ratio(tid)
		ctx.expect(built_theme is Theme and pal.get("id", "") == tid,
			"Theme preset '%s' builds a valid Theme resource and palette" % tid)
		ctx.expect(ThemeManager.meets_wcag_aa(pal["text_primary"], pal["surface_bg"]) and ratio >= 4.5,
			"Theme preset '%s' meets WCAG AA primary text contrast (%.2f:1 >= 4.5:1)" % [tid, ratio])
		if tid == "high_contrast":
			ctx.expect(ThemeManager.meets_wcag_aaa(pal["text_primary"], pal["surface_bg"]) and ratio >= 7.0,
				"High-Contrast theme meets WCAG AAA primary text contrast (%.2f:1 >= 7.0:1)" % ratio)
	ctx.expect(ThemeManager.sanitize_theme_id("unknown_theme_id") == ThemeManager.DEFAULT_THEME_ID,
		"Unknown theme IDs sanitize safely to default obsidian_amber")
	ctx.expect(ThemeManager.sanitize_backdrop_id("unknown_bd") == ThemeManager.DEFAULT_BACKDROP_ID,
		"Unknown backdrop IDs sanitize safely to theme_matched")
	ctx.expect(ThemeManager.sanitize_card_back_id("unknown_cb") == ThemeManager.DEFAULT_CARD_BACK_ID,
		"Unknown card-back IDs sanitize safely to theme_matched")

	# Cosmetic unlock hook check (OMEN-STORE-001 readiness).
	var locked_pal: Dictionary = ThemeManager.get_palette("obsidian_amber").duplicate(true)
	locked_pal["id"] = "store_test_theme"
	locked_pal["unlock_sku"] = "sku_store_test_001"
	ThemeManager.register_custom_theme("store_test_theme", locked_pal)
	ctx.expect(not ThemeManager.is_theme_unlocked("store_test_theme")
		and ThemeManager.sanitize_theme_id("store_test_theme") == ThemeManager.DEFAULT_THEME_ID,
		"Locked SKU theme falls back to default until unlocked")
	ThemeManager.register_unlocked_sku("sku_store_test_001")
	ctx.expect(ThemeManager.is_theme_unlocked("store_test_theme")
		and ThemeManager.sanitize_theme_id("store_test_theme") == "store_test_theme",
		"Registering cosmetic SKU unlocks gated theme")

	# Verify live runtime theme switching updates MainMenu + GameBoard + OptionsOverlay controls & emits signal.
	var emitted_themes: Array[String] = []
	var on_theme_changed := func(tid: String): emitted_themes.append(tid)
	O.theme_changed.connect(on_theme_changed)

	var menu_theme_opt := sync_menu.find_child("ThemePresetOption", true, false) as OptionButton
	var board_theme_opt := sync_board.find_child("ThemePresetOption", true, false) as OptionButton
	var menu_bd_opt := sync_menu.find_child("BoardBackdropOption", true, false) as OptionButton
	var board_bd_opt := sync_board.find_child("BoardBackdropOption", true, false) as OptionButton
	var menu_cb_opt := sync_menu.find_child("CardBackAccentOption", true, false) as OptionButton
	var board_cb_opt := sync_board.find_child("CardBackAccentOption", true, false) as OptionButton
	var menu_tab_app := sync_menu.find_child("OptionsTabAppearance", true, false) as Button
	var board_tab_app := sync_board.find_child("OptionsTabAppearance", true, false) as Button
	ctx.expect(menu_theme_opt != null and board_theme_opt != null
		and menu_bd_opt != null and board_bd_opt != null
		and menu_cb_opt != null and board_cb_opt != null
		and menu_tab_app != null and board_tab_app != null,
		"Both MainMenu and OptionsOverlay expose Appearance tab and Theme/Backdrop/Card-Back selectors")

	O.set_theme_id("parallax_steel", false)
	O.set_board_backdrop_id("canal_mist", false)
	O.set_card_back_accent_id("covenant_amethyst", false)
	ctx.expect(emitted_themes.has("parallax_steel"),
		"Live theme switch emits O.theme_changed signal")
	ctx.expect(sync_menu.theme == ThemeManager.get_theme("parallax_steel"),
		"Live theme switch updates active MainMenu Theme immediately")
	var board_main_container := sync_board.get_node_or_null("MainContainer") as Control
	ctx.expect(board_main_container != null and board_main_container.theme == ThemeManager.get_theme("parallax_steel"),
		"Live theme switch updates active GameBoard MainContainer Theme immediately")
	ctx.expect(str(menu_theme_opt.get_item_metadata(menu_theme_opt.selected)) == "parallax_steel"
		and str(board_theme_opt.get_item_metadata(board_theme_opt.selected)) == "parallax_steel",
		"MainMenu and OptionsOverlay stay synchronized on Theme preset updates")
	ctx.expect(str(menu_bd_opt.get_item_metadata(menu_bd_opt.selected)) == "canal_mist"
		and str(board_bd_opt.get_item_metadata(board_bd_opt.selected)) == "canal_mist",
		"MainMenu and OptionsOverlay stay synchronized on Board Backdrop updates")
	ctx.expect(str(menu_cb_opt.get_item_metadata(menu_cb_opt.selected)) == "covenant_amethyst"
		and str(board_cb_opt.get_item_metadata(board_cb_opt.selected)) == "covenant_amethyst",
		"MainMenu and OptionsOverlay stay synchronized on Card-Back Accent updates")

	# Appearance persistence round-trip via user://settings_ux_regression.cfg.
	O.set_theme_id("high_contrast", false)
	O.set_board_backdrop_id("mortuary_stone", false)
	O.set_card_back_accent_id("ash_ember", false)
	ctx.expect(O.save_settings(cfg_path) == OK,
		"Options.save_settings persists [appearance] theme, backdrop, and card-back settings")
	O.theme_id = "obsidian_amber"
	O.board_backdrop_id = "theme_matched"
	O.card_back_accent_id = "theme_matched"
	ctx.expect(O.load_settings(cfg_path) == OK,
		"Options.load_settings reloads persisted [appearance] settings")
	ctx.expect(O.theme_id == "high_contrast"
		and O.board_backdrop_id == "mortuary_stone"
		and O.card_back_accent_id == "ash_ember",
		"Theme ID, board backdrop, and card-back accent round-trip accurately from settings.cfg")
	O.reset_appearance_defaults(false)
	ctx.expect(O.theme_id == ThemeManager.DEFAULT_THEME_ID
		and O.board_backdrop_id == ThemeManager.DEFAULT_BACKDROP_ID
		and O.card_back_accent_id == ThemeManager.DEFAULT_CARD_BACK_ID,
		"reset_appearance_defaults restores Obsidian & Amber default appearance")
	O.theme_changed.disconnect(on_theme_changed)

	sync_board.hide()
	sync_menu.options_overlay.show()
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "options_overlay_ux")

	# Capture Appearance tab & live-switched themes when OMEN_EVIDENCE_DIR is set.
	var OptionsPanelBuilder = preload("res://src/GlobalScripts/OptionsPanelBuilder.gd")
	OptionsPanelBuilder.set_active_tab(sync_menu._options_refs, "appearance")
	O.set_theme_id("obsidian_amber", false)
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "theme_obsidian_amber_appearance")
	O.set_theme_id("parallax_steel", false)
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "theme_parallax_steel_appearance")
	O.set_theme_id("high_contrast", false)
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "theme_high_contrast_appearance")
	sync_menu.options_overlay.hide()
	O.set_theme_id("covenant_amethyst", false)
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "theme_covenant_amethyst_menu")
	sync_menu.hide()
	sync_board.show()
	O.set_theme_id("parallax_steel", false)
	await preload("res://tests/VisualEvidence.gd").capture(ctx.get_tree(), "theme_parallax_steel_board")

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
	O.set_theme_id(prev_theme_id, false)
	O.set_board_backdrop_id(prev_backdrop_id, false)
	O.set_card_back_accent_id(prev_card_back_id, false)
	await ctx.get_tree().process_frame
