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
		ctx.expect(badge_tex is Texture2D and badge_tex.get_width() == 128 and badge_tex.get_height() == 128,
			"Status badge icon %s imports as a 128x128 Texture2D" % badge_path.get_file())
	var preview_script = preload("res://src/Cards/CardPreview.gd")
	ctx.expect(CS.KEYWORD_ICON_ORDER.size() == 24
		and CS.KEYWORD_ICON_ORDER.has("Shrapnel")
		and not CS.KEYWORD_ICON_ORDER.has("Research")
		and not CS.KEYWORD_ICON_ORDER.has("Graft"),
		"Keyword icon order covers the 24 approved keywords including Shrapnel and excludes retired Research and Graft")
	for keyword_name in CS.KEYWORD_ICON_ORDER:
		var kw_tex = load(CS.KEYWORD_ICON_DIR + keyword_name.to_snake_case() + ".png")
		var expected_dim := 128
		ctx.expect(kw_tex is Texture2D and kw_tex.get_width() == expected_dim and kw_tex.get_height() == expected_dim,
			"Keyword icon %s imports as a %dx%d square Texture2D" % [keyword_name, expected_dim, expected_dim])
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
	ctx.expect(O.animation_speed == 1 and O.smart_pass and O.action_log_visible_by_default,
		"Animation speed and UX toggles round-trip from settings.cfg with smart_pass always enabled")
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
	ctx.expect(menu_sp == null and board_sp == null and menu_al != null and board_al != null,
		"MainMenu and OptionsOverlay omit SmartPass toggle (always-on autopass) and expose ActionLog toggle")
	O.set_master_volume(88.0, false)
	O.set_smart_pass(false, false)
	O.set_action_log_visible_by_default(false, false)
	ctx.expect(is_equal_approx(menu_master.value, 88.0) and is_equal_approx(board_master.value, 88.0),
		"MainMenu and OptionsOverlay stay synchronized on Master volume updates")
	ctx.expect(O.smart_pass and not menu_al.button_pressed and not board_al.button_pressed,
		"MainMenu and OptionsOverlay keep smart_pass always on and stay synchronized on ActionLog updates")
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

	# OMEN-RANK-001: MainMenu rank badge + LoginResponse/GameEnd proto decoding + PvP vs AI GameEnd rank delta
	var RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
	var RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
	var RankedGameSocket = preload("res://src/GameBoard/RankedGameSocket.gd")
	ctx.expect(is_instance_valid(sync_menu.rank_badge_panel),
		"MainMenu mounts RankBadgePanel for Constructed and Draft rank badges")

	var login_msg = GS.ServerMessages.ServerMessage.new()
	var login_resp = login_msg.new_loginResponse()
	login_resp.set_sessionId("rank-test-session")
	login_resp.set_displayName("Vesper")
	var c_info = login_resp.new_constructedRank()
	c_info.set_rating(2340)
	c_info.set_rd(75)
	c_info.set_tier("Arbiter")
	c_info.set_division("II")
	c_info.set_wins(18)
	c_info.set_losses(6)
	c_info.set_provisional(false)
	var d_info = login_resp.new_draftRank()
	d_info.set_rating(1520)
	d_info.set_rd(225)
	d_info.set_tier("Operative")
	d_info.set_division("I")
	d_info.set_wins(4)
	d_info.set_losses(1)
	d_info.set_provisional(true)
	var prof_sock = RankedProfileSocket.new()
	prof_sock.decode_proto_message(login_msg.to_bytes())
	prof_sock.free()
	sync_menu.refresh_rank_badges()
	var stored_summary: Dictionary = RankBadgePanel.get_stored_summary()
	ctx.expect(int(stored_summary["constructed"]["rating"]) == 2340 and str(stored_summary["constructed"]["tier"]) == "Arbiter",
		"RankedProfileSocket decodes constructedRank from LoginResponse into GS metadata")
	ctx.expect(int(stored_summary["draft"]["rating"]) == 1520 and str(stored_summary["draft"]["tier"]) == "Operative",
		"RankedProfileSocket decodes draftRank from LoginResponse into GS metadata")
	ctx.expect(sync_menu.rank_badge_panel._constructed_tier_label.text == "ARBITER II"
		and "2340 MMR" in sync_menu.rank_badge_panel._constructed_meta_label.text,
		"MainMenu RankBadgePanel renders Constructed tier badge and MMR")
	ctx.expect(sync_menu.rank_badge_panel._draft_tier_label.text == "OPERATIVE I"
		and "1520 MMR" in sync_menu.rank_badge_panel._draft_meta_label.text,
		"MainMenu RankBadgePanel renders Draft tier badge and MMR")

	# PvP GameEnd with RankUpdateP shows RankDeltaPanel; AI GameEnd hides it
	var prev_game_type = GS.gameType
	var prev_game_state = GS.gameState
	var prev_spectating = GS.is_spectating_ai_match
	var dummy_state = GS.Types.GameStateP.new()
	dummy_state.set_id("rank-test-match")
	dummy_state.new_player().set_username("Vesper")
	dummy_state.new_opponent().set_username("Rival")
	GS.gameState = dummy_state
	GS.is_spectating_ai_match = false

	var end_msg = GS.ServerGameMessages.ServerGameMessage.new()
	var ge = end_msg.new_gameEnd()
	ge.set_win(true)
	ge.set_reason(GS.ServerGameMessages.GameEndReason.GAME_END_HEALTH)
	var ge_state = ge.new_game()
	ge_state.set_id("rank-test-match")
	ge_state.new_player().set_username("Vesper")
	ge_state.new_opponent().set_username("Rival")
	var ru = ge.new_rankUpdate()
	ru.set_ladder(GS.Types.RankLadder.RANK_LADDER_CONSTRUCTED)
	ru.set_oldRating(1284)
	ru.set_newRating(1308)
	ru.set_delta(24)
	ru.set_oldTier("Initiate")
	ru.set_oldDivision("I")
	ru.set_newTier("Operative")
	ru.set_newDivision("III")
	ru.set_promoted(true)
	ru.set_demoted(false)
	ru.set_provisional(true)
	GS.gameType = GS.Types.GameType.BO1_CONSTRUCTED
	var game_sock = RankedGameSocket.new()
	game_sock.decode_proto_message(end_msg.to_bytes())
	game_sock.free()
	sync_board.show_game_result(true)
	var delta_panel = sync_board._find_board_node("RankDeltaPanel")
	ctx.expect(is_instance_valid(delta_panel) and delta_panel.visible,
		"PvP GameEnd displays RankDeltaPanel with post-match rating delta")
	ctx.expect(delta_panel.get_node("Margin/VBox/TierLabel").text == "OPERATIVE III"
		and "+24 MMR" in delta_panel.get_node("Margin/VBox/RatingLine").text
		and "PROMOTED" in delta_panel.get_node("Margin/VBox/NoticeLabel").text,
		"PvP RankDeltaPanel renders tier badge, signed rating delta, and promotion notice")

	# AI match must omit RankDeltaPanel completely
	GS.gameType = GS.Types.GameType.AI_BO1_CONSTRUCTED
	sync_board.show_game_result(true)
	ctx.expect(not delta_panel.visible,
		"AI GameEnd omits RankDeltaPanel completely")
	RankBadgePanel.clear_last_rank_update()
	GS.gameType = prev_game_type
	GS.gameState = prev_game_state
	GS.is_spectating_ai_match = prev_spectating

	# OMEN-UI-ASSETS-001: Full PNG / 9-Patch StyleBoxTexture adoption across themes, kit presets & programmatic modals
	var new_kit_presets: Array[String] = [
		"ui_pill_dark.tres", "ui_pill_accent.tres", "ui_badge_compact.tres",
		"ui_panel_popup.tres", "ui_panel_highlight.tres", "ui_panel_scrim.tres",
		"ui_slider_track.tres", "ui_slider_fill.tres", "ui_progress_fill.tres",
	]
	var all_new_presets_valid := true
	for preset_name in new_kit_presets:
		var sb := load("res://assets/ui/kit/styles/" + preset_name) as StyleBoxTexture
		if sb == null or sb.texture == null or sb.texture_margin_left <= 0.0 or sb.texture_margin_top <= 0.0:
			all_new_presets_valid = false
			break
	ctx.expect(all_new_presets_valid,
		"All 9 new OMEN-UI-ASSETS-001 9-patch StyleBoxTexture presets load with valid textures and margins")

	var legacy_focus := load("res://assets/ui/styles/button_focus.tres") as StyleBoxTexture
	var legacy_panel := load("res://assets/ui/styles/panel_standard.tres") as StyleBoxTexture
	var legacy_tooltip := load("res://assets/ui/styles/panel_tooltip.tres") as StyleBoxTexture
	ctx.expect(legacy_focus != null and legacy_focus.texture != null
		and legacy_panel != null and "assets/ui/kit/" in legacy_panel.texture.resource_path
		and legacy_tooltip != null and "assets/ui/kit/" in legacy_tooltip.texture.resource_path,
		"Legacy Client/assets/ui/styles/*.tres presets wrap crisp kit PNG StyleBoxTextures")

	var all_themes_textured := true
	for tid in ThemeManager.THEME_ORDER:
		var th: Theme = ThemeManager.get_theme(tid)
		var checks: Array = [
			th.get_stylebox("panel", "Panel"),
			th.get_stylebox("panel", "ModalPanel"),
			th.get_stylebox("normal", "Button"),
			th.get_stylebox("normal", "PrimaryButton"),
			th.get_stylebox("normal", "LineEdit"),
			th.get_stylebox("tab_selected", "TabBar"),
			th.get_stylebox("slider", "HSlider"),
			th.get_stylebox("grabber_area", "HSlider"),
			th.get_stylebox("fill", "ProgressBar"),
			th.get_stylebox("panel", "PopupMenu"),
			th.get_stylebox("panel", "ConfirmationDialog"),
			th.get_stylebox("panel", "StatusPillPanel"),
		]
		for sb_item in checks:
			if not (sb_item is StyleBoxTexture) or (sb_item as StyleBoxTexture).texture == null:
				all_themes_textured = false
				break
		if not all_themes_textured:
			break
	ctx.expect(all_themes_textured,
		"All 7 ThemeManager themes render core panels, buttons, tabs, fields, sliders, progress bars, popups, and dialogs via PNG StyleBoxTexture")

	var shard_badge := sync_menu.find_child("MainMenuShardBadge", true, false) as PanelContainer
	var reconnect_b := sync_menu.find_child("ReconnectBanner", true, false) as PanelContainer
	ctx.expect(is_instance_valid(shard_badge) and shard_badge.get_theme_stylebox("panel") is StyleBoxTexture
		and is_instance_valid(reconnect_b) and reconnect_b.get_theme_stylebox("panel") is StyleBoxTexture,
		"MainMenu shard badge and reconnect banner use PNG StyleBoxTexture presets")

	var acct_panel := preload("res://src/MainMenu/AccountPanel.gd").new()
	ctx.add_child(acct_panel)
	await ctx.get_tree().process_frame
	var acct_card := acct_panel.find_child("AccountCard", true, false) as PanelContainer
	ctx.expect(is_instance_valid(acct_card) and acct_card.get_theme_stylebox("panel") is StyleBoxTexture,
		"AccountPanel modal card uses PNG StyleBoxTexture preset")
	acct_panel.queue_free()

	var lobby_panel := preload("res://src/MainMenu/PrivateLobbyPanel.gd").new()
	ctx.add_child(lobby_panel)
	await ctx.get_tree().process_frame
	lobby_panel.show_status_banner("Lobby status test", false)
	var wait_box := lobby_panel.find_child("WaitingRoomBox", true, false) as PanelContainer
	var lobby_status := lobby_panel.find_child("PrivateLobbyStatusBanner", true, false) as PanelContainer
	ctx.expect(is_instance_valid(wait_box) and wait_box.get_theme_stylebox("panel") is StyleBoxTexture
		and (not is_instance_valid(lobby_status) or lobby_status.get_theme_stylebox("panel") is StyleBoxTexture),
		"PrivateLobbyPanel waiting room and status banner use PNG StyleBoxTexture presets")
	lobby_panel.queue_free()

	var log_drawer := preload("res://src/GameBoard/ActionLogDrawer.gd").new()
	ctx.add_child(log_drawer)
	await ctx.get_tree().process_frame
	ctx.expect(log_drawer.get_theme_stylebox("panel") is StyleBoxTexture,
		"ActionLogDrawer shell uses PNG StyleBoxTexture preset")
	log_drawer.queue_free()

	var emote_ov := preload("res://src/GameBoard/EmoteOverlay.gd").new()
	ctx.add_child(emote_ov)
	await ctx.get_tree().process_frame
	var emote_tray := emote_ov.find_child("EmoteTrayPanel", true, false) as PanelContainer
	ctx.expect(is_instance_valid(emote_tray) and emote_tray.get_theme_stylebox("panel") is StyleBoxTexture,
		"EmoteOverlay tray uses PNG StyleBoxTexture preset")
	emote_ov.queue_free()

	var variant_modal := preload("res://src/DeckBuilder/CardVariantPickerModal.gd").new()
	ctx.add_child(variant_modal)
	await ctx.get_tree().process_frame
	O.set_theme_id("covenant_amethyst", false)
	ctx.expect(variant_modal.overlay_root.theme == ThemeManager.get_theme("covenant_amethyst")
		and variant_modal.modal_panel.get_theme_stylebox("panel") is StyleBoxTexture,
		"CardVariantPickerModal syncs live with ThemeManager and renders PNG StyleBoxTexture modal")
	variant_modal.queue_free()

	var confirm_dlg := ConfirmationDialog.new()
	ctx.get_tree().root.add_child(confirm_dlg)
	O.set_theme_id("ash_iron", false)
	ctx.expect(confirm_dlg.theme == ThemeManager.get_theme("ash_iron")
		and confirm_dlg.theme.get_stylebox("panel", "ConfirmationDialog") is StyleBoxTexture,
		"ThemeManager.apply_to_tree skins root-attached ConfirmationDialog windows with PNG StyleBoxTexture")
	confirm_dlg.queue_free()

	var opt_preview := sync_menu._options_refs.get("preview_card") as PanelContainer
	ctx.expect(is_instance_valid(opt_preview) and opt_preview.get_theme_stylebox("panel") is StyleBoxTexture,
		"OptionsPanelBuilder appearance preview card uses PNG StyleBoxTexture preset")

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
	await load("res://tests/suite_tournament_runs.gd").run(ctx)
	await load("res://tests/suite_social_lobby.gd").run(ctx)
	await load("res://tests/suite_store.gd").run(ctx)
	await load("res://tests/suite_coherence.gd").run(ctx)
	await load("res://tests/suite_modes_001.gd").run(ctx)
	await load("res://tests/suite_auth_login.gd").run(ctx)
	await load("res://tests/suite_history_replay.gd").run(ctx)

