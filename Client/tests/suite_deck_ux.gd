extends RefCounted
## Consolidated regression suite for OMEN-DECK-UX-001:
## 1. Dedicated In-Game Deck Selection Screen (DeckCatalog + DeckSelectOverlay)
##    replacing FileDialog across MainMenu, DeckBuilder, TournamentRuns, PrivateLobbyPanel
## 2. 12 curated export-ready starter/example decks (45 Main + 15 SB) & export_presets.cfg
## 3. DeckAnalyticsPanel (Essence curve, Knowledge pips, Type breakdown)
## 4. Deep Search & multi-facet Collection filters (Set, Keyword, Subtype, Cost, ATK/HP, flavorText)
## 5. SideboardOverlay cost/color/name sorting & universal deck-row CardPreview

const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")
const DeckSelectOverlay = preload("res://src/DeckSelect/DeckSelectOverlay.gd")
const DeckAnalyticsPanel = preload("res://src/DeckBuilder/DeckAnalyticsPanel.gd")
const DeckRowPreviewHelper = preload("res://src/GlobalScripts/DeckRowPreviewHelper.gd")
const SideboardOverlay = preload("res://src/GameBoard/SideboardOverlay.gd")

static func _has_any_file_dialog(node: Node) -> bool:
	if node is FileDialog:
		return true
	for child in node.get_children():
		if _has_any_file_dialog(child):
			return true
	return false

static func run(ctx) -> void:
	# ── 1. Bundled Example & Starter Decks (10–15 decks, all 45 Main + 15 SB legal) ──
	var bundled: Array[Dictionary] = DeckCatalog.list_bundled_decks()
	ctx.expect(bundled.size() >= 10 and bundled.size() <= 15,
		"Bundled starter/example library contains 10–15 decks (got %d)" % bundled.size())
	var all_bundled_valid := true
	var set2_hybrid_count := 0
	for d in bundled:
		var m_cnt: int = int(d.get("main_count", 0))
		var sb_cnt: int = int(d.get("sideboard_count", 0))
		if m_cnt != 45 or sb_cnt != 15 or not bool(d.get("bo1_legal", false)) or not bool(d.get("bo3_legal", false)):
			all_bundled_valid = false
		if (d.get("colors", []) as Array).size() >= 2 and (d.get("sets", []) as Array).has("set2"):
			set2_hybrid_count += 1
	ctx.expect(all_bundled_valid, "Every bundled starter/example deck has 45 Main + 15 SB and passes Bo1/Bo3 legality")
	ctx.expect(set2_hybrid_count >= 5, "Bundled library includes at least 5 Set 2 dual-faction Borderland hybrid decks (got %d)" % set2_hybrid_count)

	# Verify export_presets.cfg includes *.deck in every preset
	var presets_text := FileAccess.get_file_as_string("res://export_presets.cfg")
	var missing_deck_preset := false
	for line in presets_text.split("\n"):
		var t := line.strip_edges()
		if t.begins_with("include_filter=") and not t.contains("*.deck"):
			missing_deck_preset = true
	ctx.expect(not presets_text.is_empty() and not missing_deck_preset,
		"All export presets in Client/export_presets.cfg include *.deck")

	# ── 2. DeckCatalog Save, Duplicate, Export, Clipboard Import, Delete & Cloud Hook ──
	var sample_starter: Dictionary = bundled[0]
	var dup_res: Dictionary = DeckCatalog.duplicate_deck(sample_starter)
	ctx.expect(bool(dup_res.get("ok", false)), "DeckCatalog.duplicate_deck clones starter deck to user://decks/")
	var dup_summary: Dictionary = dup_res.get("summary", {})
	ctx.expect(str(dup_summary.get("source", "")) == "local" and int(dup_summary.get("main_count", 0)) == 45,
		"Duplicated deck appears as local saved deck with 45 Main cards")

	var exported_txt: String = DeckCatalog.export_deck_text(sample_starter)
	ctx.expect(exported_txt.contains("# Sideboard") and exported_txt.contains(";"),
		"DeckCatalog.export_deck_text outputs canonical lines and # Sideboard header")

	var saved_collection: Array = GS.collection
	GS.collection = []
	var imp_res: Dictionary = DeckCatalog.import_deck_from_text("# DeckUX_ClipboardTest\n" + "\n".join(exported_txt.split("\n").slice(1)), true)
	GS.collection = saved_collection
	ctx.expect(bool(imp_res.get("ok", false)) and int(imp_res["summary"].get("main_count", 0)) == 45 and int(imp_res["summary"].get("sideboard_count", 0)) == 15,
		"DeckCatalog.import_deck_from_text works offline/Web-safely even when GS.collection is empty")

	# Cloud-deck provider hook
	DeckCatalog.register_cloud_deck_provider(func() -> Array:
		return [{
			"id": "cloud_test_1",
			"name": "Cloud Synced Parallax",
			"lines": sample_starter.get("lines", []),
			"sideboard_lines": sample_starter.get("sideboard_lines", []),
		}]
	)
	var cloud_decks: Array[Dictionary] = DeckCatalog.list_cloud_decks()
	ctx.expect(cloud_decks.size() == 1 and str(cloud_decks[0].get("source", "")) == "cloud" and bool(cloud_decks[0].get("bo3_legal", false)),
		"DeckCatalog cloud-deck provider hook exposes legal cloud decks cleanly")

	# ── 3. DeckSelectOverlay UI, Filters, Selection & Zero FileDialogs ──
	var picker := DeckSelectOverlay.new()
	ctx.root.add_child(picker)
	await ctx.get_tree().process_frame
	picker.open_picker({"title": "TEST PICKER", "require_legal": true})
	await ctx.get_tree().process_frame
	ctx.expect(picker.visible and picker.get_visible_decks().size() >= bundled.size() + 1,
		"DeckSelectOverlay displays bundled, local, and cloud decks")

	picker.set_source_filter("cloud")
	ctx.expect(picker.get_visible_decks().size() == 1, "DeckSelectOverlay Cloud tab filters to cloud decks")
	picker.set_source_filter("bundled")
	picker.toggle_faction_filter("B", true)
	picker.toggle_faction_filter("Y", true)
	var by_decks: Array[Dictionary] = picker.get_visible_decks()
	ctx.expect(by_decks.size() >= 1 and str(by_decks[0].get("name", "")).contains("Parallax"),
		"DeckSelectOverlay dual-faction filter (B+Y) locates Parallax Aegis Control")
	picker.toggle_faction_filter("B", false)
	picker.toggle_faction_filter("Y", false)
	picker.set_search_query("Covenant Ash")
	ctx.expect(picker.get_visible_decks().size() >= 1,
		"DeckSelectOverlay search query filters decks by name/archetype")

	# Cleanup temporary local decks & cloud hook
	var del_dup: Dictionary = DeckCatalog.delete_deck(dup_summary)
	var del_imp: Dictionary = DeckCatalog.delete_deck(imp_res.get("summary", {}))
	ctx.expect(bool(del_dup.get("ok", false)) and bool(del_imp.get("ok", false)),
		"DeckCatalog.delete_deck removes local saved decks cleanly")
	var del_bundled: Dictionary = DeckCatalog.delete_deck(sample_starter)
	ctx.expect(not bool(del_bundled.get("ok", false)),
		"DeckCatalog.delete_deck protects bundled starter decks from deletion")
	DeckCatalog.clear_cloud_deck_provider()
	picker.queue_free()
	await ctx.get_tree().process_frame

	# Verify ZERO FileDialog nodes across MainMenu, DeckBuilder, PrivateLobbyPanel, TournamentRuns
	var main_menu: Node = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.expect(not _has_any_file_dialog(main_menu), "MainMenu.tscn contains zero FileDialog nodes")
	main_menu.free()

	var db_scene: Node = load("res://src/DeckBuilder/DeckBuilder.tscn").instantiate()
	ctx.expect(not _has_any_file_dialog(db_scene), "DeckBuilder.tscn contains zero FileDialog nodes")
	db_scene.free()

	var lobby_panel: Control = load("res://src/MainMenu/PrivateLobbyPanel.gd").new()
	ctx.root.add_child(lobby_panel)
	await ctx.get_tree().process_frame
	ctx.expect(not _has_any_file_dialog(lobby_panel), "PrivateLobbyPanel contains zero FileDialog nodes")
	lobby_panel.queue_free()
	await ctx.get_tree().process_frame

	# ── 4. DeckAnalyticsPanel (Essence Curve, Knowledge Pips, Type Breakdown) ──
	var analytics := DeckAnalyticsPanel.new()
	ctx.root.add_child(analytics)
	await ctx.get_tree().process_frame
	var stats: Dictionary = analytics.update_from_lines(sample_starter.get("lines", []))
	ctx.expect(int(stats.get("total_cards", 0)) == 45, "DeckAnalyticsPanel counts all 45 Main deck cards")
	ctx.expect(float(stats.get("avg_cost", 0.0)) > 0.0, "DeckAnalyticsPanel computes positive average Essence cost")
	ctx.expect(int((stats.get("types", {}) as Dictionary).get("Tome", 0)) == 6,
		"DeckAnalyticsPanel identifies 6 Tomes in mono-faction starter")
	ctx.expect(int((stats.get("color_pips", {}) as Dictionary).get("B", 0)) > 0,
		"DeckAnalyticsPanel accumulates Blue Knowledge pips for Parallax Control")
	analytics.queue_free()
	await ctx.get_tree().process_frame

	# ── 5. Deep Search & Multi-Facet Collection Filtering ──
	var coll = load("res://src/DeckBuilder/Collection.gd").new()
	var c1 = DeckRowPreviewHelper.resolve_card_proto("base.ShockRaiders")
	var c2 = DeckRowPreviewHelper.resolve_card_proto("set2.ShieldSystemsAnalyst")
	var c3 = DeckRowPreviewHelper.resolve_card_proto("base.AlphaPredator")
	GS.collection = [c1, c2, c3]
	coll.set_filter = "set2"
	ctx.expect(coll.get_filtered_collection().size() == 1 and coll.get_filtered_collection()[0].get_name() == c2.get_name(),
		"Collection deep filter: Set 2 isolates Set 2 card")
	coll.clear_deep_filters()
	coll.keyword_filter = "Blitz"
	ctx.expect(coll.get_filtered_collection().size() >= 1 and coll.get_filtered_collection()[0].get_name() == c1.get_name(),
		"Collection deep filter: Keyword filter matches Blitz card")
	coll.clear_deep_filters()
	coll.cost_filter = "4"
	ctx.expect(coll.get_filtered_collection().size() == 1 and coll.get_filtered_collection()[0].get_name() == c3.get_name(),
		"Collection deep filter: Essence cost filter isolates 4-cost card")
	coll.clear_deep_filters()
	coll.min_attack_filter = 4
	coll.min_health_filter = 4
	ctx.expect(coll.get_filtered_collection().size() == 1 and coll.get_filtered_collection()[0].get_name() == c3.get_name(),
		"Collection deep filter: Min ATK/HP isolates 4+/4+ Unit")
	coll.clear_deep_filters()
	var c3_entry := DeckRowPreviewHelper.get_catalogue_entry("base.AlphaPredator")
	var flavor_snippet := str(c3_entry.get("flavorText", "")).strip_edges()
	if flavor_snippet.length() >= 8:
		var words := flavor_snippet.split(" ", false)
		var token := words[0] if not words.is_empty() else flavor_snippet.substr(0, 6)
		coll.filter_text = token
		ctx.expect(coll.get_filtered_collection().has(c3),
			"Collection deep search matches card flavorText")
	coll.free()
	GS.collection = saved_collection

	# ── 6. SideboardOverlay Sorting, Analytics & Universal Row CardPreview ──
	var sb := SideboardOverlay.new()
	ctx.root.add_child(sb)
	await ctx.get_tree().process_frame
	sb.apply_sideboard_state({
		"series_id": "deck_ux_test",
		"next_game_number": 2,
		"player_wins": 1,
		"opponent_wins": 0,
		"current_main_deck": sample_starter.get("lines", []),
		"current_sideboard": sample_starter.get("sideboard_lines", []),
		"registered_main_deck": sample_starter.get("lines", []),
		"registered_sideboard": sample_starter.get("sideboard_lines", []),
		"min_main_deck_size": 45,
		"max_main_deck_size": 0,
		"max_sideboard_size": 15,
		"max_copies_per_card": 3,
		"is_draft": false,
		"remaining_seconds": 120,
		"player_ready": false,
		"opponent_ready": false,
		"you_play_first_next": false,
	})
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(sb.analytics_panel) and int(sb.analytics_panel.get_last_stats().get("total_cards", 0)) == 45,
		"SideboardOverlay renders live DeckAnalyticsPanel synced with Main Deck")
	sb.set_sort_mode("color")
	ctx.expect(sb.get_sort_mode() == "color", "SideboardOverlay switches to Color sort mode")
	sb.set_sort_mode("cost")
	ctx.expect(sb.get_sort_mode() == "cost", "SideboardOverlay switches to Cost sort mode")
	var first_row := sb.main_list.get_child(0) as Control if sb.main_list.get_child_count() > 0 else null
	ctx.expect(is_instance_valid(first_row) and first_row.get_node_or_null("DeckRowPreviewWatcher") != null,
		"SideboardOverlay deck-list rows attach DeckRowPreviewHelper for hover/right-click/long-press preview")

	# Verify hover & full preview helper directly
	var hover_ok := DeckRowPreviewHelper.show_hover_preview(first_row, "base.ShockRaiders")
	ctx.expect(hover_ok and DeckRowPreviewHelper.is_hover_preview_visible(),
		"DeckRowPreviewHelper displays floating hover CardPreview")
	DeckRowPreviewHelper.hide_hover_preview()
	var full_ok := DeckRowPreviewHelper.show_full_preview("base.ShockRaiders")
	ctx.expect(full_ok and is_instance_valid(GS.bigger_popup),
		"DeckRowPreviewHelper opens full CardPreview modal from canonical card key")
	GS.close_bigger_popup()

	sb.queue_free()
	await ctx.get_tree().process_frame
