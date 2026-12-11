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
