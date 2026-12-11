extends Node
## Graphical visual-capture check for OMEN-STORE-001 (run under xvfb-run -a @ 1920x1080).
## Captures 6 high-resolution screenshots for local visual inspection:
##   1. store_01_main_menu.png — MainMenu with COSMETICS STORE button & Omen Shards badge
##   2. store_02_featured_foil_preview.png — Featured tab with live Etched Gold foil card preview
##   3. store_03_themes_and_backs.png — Themes & Backs tab with live Gilded Ledger WCAG AAA mock
##   4. store_04_emotes_tab.png — Emotes tab with live collector gilded emote medallion
##   5. store_05_confirm_modal.png — Purchase Confirmation modal showing price & post-purchase balance
##   6. store_06_acquired_instant_equip.png — Post-purchase COSMETIC ACQUIRED instant-equip modal

const StoreState = preload("res://src/Store/StoreState.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")

func _ready() -> void:
	call_deferred("_run_captures")

func _run_captures() -> void:
	var out_dir := OS.get_environment("OMEN_STORE_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-store-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)

	var temp_cfg := "user://visual_store_capture_%d.cfg" % Time.get_ticks_usec()
	CardVariantCatalog.set_settings_path_override(temp_cfg)
	StoreState.clear_all()
	StoreState.build_offline_preview_catalog(1250)

	# 1. MainMenu with Cosmetics Store button & top-right Shard balance pill
	var menu = preload("res://src/MainMenu/MainMenu.tscn").instantiate()
	get_tree().root.add_child(menu)
	for _i in range(6):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("store_01_main_menu.png"))
	menu.queue_free()
	await get_tree().process_frame

	# 2. Storefront — Featured tab with live Etched Gold Foil shader preview
	var store = preload("res://src/Store/Store.tscn").instantiate()
	store.auto_connect = false
	store.persist_local_equip = false
	get_tree().root.add_child(store)
	for _i in range(6):
		await get_tree().process_frame
	store.select_tab("featured")
	store.select_item("foil_etched_gold")
	for _i in range(14):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("store_02_featured_foil_preview.png"))

	# 3. Storefront — Themes & Backs tab with Gilded Ledger collector palette preview
	store.select_tab("themes")
	store.select_item("theme_gilded_ledger")
	for _i in range(8):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("store_03_themes_and_backs.png"))

	# 4. Storefront — Emotes tab with Gilded Salute collector sticker preview
	store.select_tab("emotes")
	store.select_item("emote_gilded_salute")
	for _i in range(8):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("store_04_emotes_tab.png"))

	# 5. Purchase Confirmation modal on Directorate Apex Rig alt-art
	store.select_tab("card_variants")
	store.select_item("art_rig_alt_01")
	for _i in range(8):
		await get_tree().process_frame
	store.open_confirm_modal(store._find_item("art_rig_alt_01"))
	for _i in range(12):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("store_05_confirm_modal.png"))

	# 6. Post-Purchase COSMETIC ACQUIRED modal with one-click EQUIP IMMEDIATELY
	store._on_confirm_primary_pressed()
	for _i in range(10):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("store_06_acquired_instant_equip.png"))

	store.queue_free()
	StoreState.clear_all()
	CardVariantCatalog.set_settings_path_override("")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(temp_cfg))
	await get_tree().process_frame
	print("OMEN_STORE_VISUAL_CAPTURE_OK: ", out_dir)
	get_tree().quit(0)
