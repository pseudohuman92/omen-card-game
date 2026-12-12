extends RefCounted
## Consolidated headless client regressions for OMEN-STORE-001 (STORE-1A):
## Strictly cosmetics-only store protobuf round-trip, RankedProfileSocket decoding,
## StoreState collector theme WCAG AA/AAA compliance & SKU gating, MainMenu entry & Shard badge,
## Store.tscn category tabs, live Card/Foil/Theme/CardBack/Emote previews, Reduced-Motion
## foil catchlight reactivity, insufficient-balance rejection, purchase confirmation modal,
## and instant equip-after-purchase flow.

const StoreState = preload("res://src/Store/StoreState.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

static func run(ctx) -> void:
	var prev_theme := O.theme_id
	var prev_cb := O.card_back_accent_id
	var prev_speed := O.animation_speed
	var temp_cfg := "user://test_store_variants_%d.cfg" % Time.get_ticks_usec()
	CardVariantCatalog.set_settings_path_override(temp_cfg)
	StoreState.clear_all()

	# 1. Verify all 4 collector store themes pass WCAG AA/AAA contrast checks.
	ctx.expect(StoreState.COLLECTOR_THEMES.size() == 4,
		"StoreState registers 4 collector Dark Low Fantasy themes")
	for tid in StoreState.COLLECTOR_THEMES.keys():
		var pal: Dictionary = StoreState.COLLECTOR_THEMES[tid]
		var ratio := ThemeManager.contrast_ratio(pal["text_primary"], pal["surface_bg"])
		ctx.expect(ThemeManager.meets_wcag_aa(pal["text_primary"], pal["surface_bg"]) and ratio >= 4.5,
			"Collector store theme '%s' meets WCAG AA primary contrast (%.2f:1 >= 4.5:1)" % [tid, ratio])
		if str(tid) == "gilded_ledger":
			ctx.expect(ThemeManager.meets_wcag_aaa(pal["text_primary"], pal["surface_bg"]) and ratio >= 7.0,
				"Gilded Ledger collector theme meets WCAG AAA primary contrast (%.2f:1 >= 7.0:1)" % ratio)

	# 2. Protobuf wire round-trip of ClientMessage store requests (tags 14-16).
	var cm_cat = GS.ClientMessages.ClientMessage.new()
	cm_cat.new_getStoreCatalog()
	var cm_cat_dec = GS.ClientMessages.ClientMessage.new()
	ctx.expect(cm_cat_dec.from_bytes(cm_cat.to_bytes()) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and cm_cat_dec.has_getStoreCatalog(),
		"GetStoreCatalog protobuf message round-trips cleanly in GDScript")

	var cm_buy = GS.ClientMessages.ClientMessage.new()
	var buy_req = cm_buy.new_purchaseCosmetic()
	buy_req.set_itemId("art_rig_alt_01")
	buy_req.set_idempotencyKey("gd-idem-001")
	buy_req.set_providerId("omen_shards")
	var cm_buy_dec = GS.ClientMessages.ClientMessage.new()
	ctx.expect(cm_buy_dec.from_bytes(cm_buy.to_bytes()) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and cm_buy_dec.has_purchaseCosmetic()
		and cm_buy_dec.get_purchaseCosmetic().get_itemId() == "art_rig_alt_01"
		and cm_buy_dec.get_purchaseCosmetic().get_idempotencyKey() == "gd-idem-001",
		"PurchaseCosmetic protobuf request round-trips cleanly with idempotency key")

	var cm_eq = GS.ClientMessages.ClientMessage.new()
	var eq_req = cm_eq.new_equipCosmetic()
	eq_req.set_itemId("foil_etched_gold")
	eq_req.set_targetCardId("base.DirectorateApexRig")
	var cm_eq_dec = GS.ClientMessages.ClientMessage.new()
	ctx.expect(cm_eq_dec.from_bytes(cm_eq.to_bytes()) == GS.ClientMessages.PB_ERR.NO_ERRORS
		and cm_eq_dec.has_equipCosmetic()
		and cm_eq_dec.get_equipCosmetic().get_itemId() == "foil_etched_gold"
		and cm_eq_dec.get_equipCosmetic().get_targetCardId() == "base.DirectorateApexRig",
		"EquipCosmetic protobuf request round-trips cleanly in GDScript")

	# 3. RankedProfileSocket decodes LoginResponse store fields, StoreCatalogResponse, PurchaseResult, EquipCosmeticResponse.
	var psock = RankedProfileSocket.new()
	var login_msg = GS.ServerMessages.ServerMessage.new()
	var lr = login_msg.new_loginResponse()
	lr.set_sessionId("store-test-session")
	lr.set_displayName("Archivist")
	lr.set_cosmeticCurrencyBalance(1250)
	lr.add_ownedCosmetics("theme_obsidian_amber")
	lr.set_equippedThemeId("obsidian_amber")
	lr.set_equippedCardBackId("obsidian_gold")
	psock.decode_proto_message(login_msg.to_bytes())
	ctx.expect(StoreState.get_balance() == 1250
		and StoreState.is_owned("theme_obsidian_amber")
		and StoreState.get_equipped_card_back_id() == "obsidian_gold",
		"RankedProfileSocket decodes additive LoginResponse store balance, ownership, and equipped IDs")

	var cat_signal := {"received": false, "count": 0}
	psock.store_catalog_received.connect(func(d):
		cat_signal["received"] = true
		cat_signal["count"] = (d.get("items", []) as Array).size()
	)
	var cat_msg = GS.ServerMessages.ServerMessage.new()
	var cat_resp = cat_msg.new_storeCatalogResponse()
	cat_resp.set_currencyName("Omen Shards")
	cat_resp.set_currencyBalance(900)
	cat_resp.set_equippedThemeId("obsidian_amber")
	cat_resp.set_equippedCardBackId("obsidian_gold")
	cat_resp.set_equippedEmoteId("emote_salute")
	var it1 = cat_resp.add_items()
	it1.set_itemId("theme_gilded_ledger")
	it1.set_category(GS.ServerMessages.CosmeticCategoryP.COSMETIC_CATEGORY_THEME)
	it1.set_displayName("Gilded Ledger Theme")
	it1.set_shardPrice(350)
	it1.set_featured(true)
	it1.set_targetId("gilded_ledger")
	it1.set_entitlementKey("sku_theme_gilded_ledger")
	psock.decode_proto_message(cat_msg.to_bytes())
	ctx.expect(cat_signal["received"] and cat_signal["count"] == 1 and StoreState.get_balance() == 900,
		"RankedProfileSocket decodes StoreCatalogResponse and updates StoreState balance & catalog")

	var buy_signal := {"called": false, "status": ""}
	psock.purchase_result_received.connect(func(res):
		buy_signal["called"] = true
		buy_signal["status"] = str(res.get("status", ""))
	)
	var buy_msg = GS.ServerMessages.ServerMessage.new()
	var buy_res = buy_msg.new_purchaseResult()
	buy_res.set_status(GS.ServerMessages.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED)
	buy_res.set_currencyBalance(550)
	var buy_item = buy_res.new_item()
	buy_item.set_itemId("theme_gilded_ledger")
	buy_item.set_category(GS.ServerMessages.CosmeticCategoryP.COSMETIC_CATEGORY_THEME)
	buy_item.set_owned(true)
	buy_item.set_targetId("gilded_ledger")
	buy_item.set_entitlementKey("sku_theme_gilded_ledger")
	var buy_rec = buy_res.new_receipt()
	buy_rec.set_transactionId("tx_store_test_1")
	buy_rec.set_idempotencyKey("gd-idem-buy-1")
	buy_rec.set_itemId("theme_gilded_ledger")
	buy_rec.set_providerId("omen_shards")
	buy_rec.set_shardsCharged(350)
	buy_rec.set_balanceAfter(550)
	buy_res.add_ownedItemIds("theme_gilded_ledger")
	psock.decode_proto_message(buy_msg.to_bytes())
	ctx.expect(buy_signal["called"] and buy_signal["status"] == "SUCCEEDED"
		and StoreState.get_balance() == 550
		and StoreState.is_owned("theme_gilded_ledger")
		and ThemeManager.is_theme_unlocked("gilded_ledger"),
		"PurchaseResult unlocks collector theme SKU in ThemeManager, updates balance, and emits signal")

	var eq_signal := {"called": false, "theme": ""}
	psock.equip_cosmetic_received.connect(func(res):
		eq_signal["called"] = true
		eq_signal["theme"] = str(res.get("equipped_theme_id", ""))
	)
	var eq_msg = GS.ServerMessages.ServerMessage.new()
	var eq_resp = eq_msg.new_equipCosmeticResponse()
	eq_resp.set_success(true)
	eq_resp.set_itemId("theme_gilded_ledger")
	eq_resp.set_category(GS.ServerMessages.CosmeticCategoryP.COSMETIC_CATEGORY_THEME)
	eq_resp.set_equippedThemeId("gilded_ledger")
	psock.decode_proto_message(eq_msg.to_bytes())
	ctx.expect(eq_signal["called"] and eq_signal["theme"] == "gilded_ledger" and O.theme_id == "gilded_ledger",
		"EquipCosmeticResponse applies equipped collector theme immediately via Options/ThemeManager")
	psock.free()

	# Restore default theme before mounting MainMenu & Store UI tests.
	O.set_theme_id("obsidian_amber", false)
	StoreState.clear_all()
	StoreState.build_offline_preview_catalog(1250)

	# 4. MainMenu exposes COSMETICS STORE navigation button and Omen Shards badge.
	var menu = load("res://src/MainMenu/MainMenu.tscn").instantiate()
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	ctx.expect(is_instance_valid(menu.cosmetics_store_button)
		and menu.cosmetics_store_button.text == "COSMETICS STORE"
		and menu.cosmetics_store_button.custom_minimum_size.y >= 44.0,
		"MainMenu mounts COSMETICS STORE button meeting 44px touch target")
	ctx.expect(is_instance_valid(menu.shard_balance_badge)
		and "1250 SHARDS" in menu.shard_balance_label.text,
		"MainMenu displays live Omen Shards balance badge synced from StoreState")
	menu.queue_free()
	await ctx.get_tree().process_frame

	# 5. Storefront UI: tabs, live previews, Reduced Motion, insufficient balance, purchase + instant equip.
	var store = load("res://src/Store/Store.tscn").instantiate()
	store.auto_connect = false
	store.persist_local_equip = false
	ctx.root.add_child(store)
	await ctx.get_tree().process_frame

	ctx.expect("1,250 OMEN SHARDS" in store.balance_label.text,
		"Store header displays formatted Omen Shards balance badge")
	ctx.expect(store.tab_buttons.size() == 4,
		"Store renders all 4 category tabs (Featured, Card Variants, Themes & Backs, Emotes)")
	ctx.expect(store.get_items_for_tab("featured").size() == 10,
		"Featured tab surfaces 10 curated strictly-cosmetic items across categories")
	ctx.expect(store.get_items_for_tab("card_variants").size() == 11,
		"Card Variants tab surfaces all 5 flagship alt arts, 4 foil styles, Textless Frame, and 3D Parallax")
	ctx.expect(store.get_items_for_tab("themes").size() == 10,
		"Themes & Backs tab surfaces all 5 themes and 5 card backs")
	ctx.expect(store.get_items_for_tab("emotes").size() == 6,
		"Emotes tab surfaces starter and collector emotes")

	# Card Variants tab live Foil shader preview + Reduced Motion toggle reactivity
	store.select_tab("card_variants")
	store.select_item("foil_etched_gold")
	await ctx.get_tree().process_frame
	var foil_overlay: Node = store.preview_stage_host.find_child("FoilOverlay", true, false)
	ctx.expect(foil_overlay != null and foil_overlay.visible,
		"Store live preview mounts active WebGL FoilOverlay shader for foil items")
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	await ctx.get_tree().process_frame
	ctx.expect("REDUCED MOTION" in store.preview_caption_label.text,
		"Store foil preview reacts to Reduced-Motion setting with static catchlight indicator")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	# Themes & Backs tab preview shows WCAG contrast readout; Emotes tab mounts sticker texture.
	store.select_tab("themes")
	store.select_item("theme_gilded_ledger")
	await ctx.get_tree().process_frame
	ctx.expect("WCAG AAA" in store.preview_caption_label.text,
		"Store Themes preview displays live WCAG contrast badge for Gilded Ledger")
	store.select_tab("emotes")
	store.select_item("emote_gilded_salute")
	await ctx.get_tree().process_frame
	ctx.expect("STICKER EMOTE" in store.preview_caption_label.text,
		"Store Emotes preview displays collector sticker medallion")

	# Insufficient balance rejection leaves balance untouched and shows error.
	StoreState.set_balance(100)
	store.refresh_ui()
	store.select_tab("card_variants")
	store.select_item("art_rig_alt_01")
	store.open_confirm_modal(store._find_item("art_rig_alt_01"))
	ctx.expect(store.confirm_overlay.visible and "SHORTFALL" in store.confirm_after_label.text,
		"Purchase confirmation modal clearly warns of Shard shortfall")
	store._on_confirm_primary_pressed()
	ctx.expect(StoreState.get_balance() == 100 and not StoreState.is_owned("art_rig_alt_01")
		and "Insufficient" in store.confirm_error_label.text,
		"Insufficient-balance purchase is rejected with error feedback and zero debit")
	store.close_confirm_modal()

	# Successful purchase -> COSMETIC ACQUIRED -> Instant Equip applies alt_01 immediately!
	StoreState.set_balance(1250)
	store.refresh_ui()
	store.select_item("art_rig_alt_01")
	store.open_confirm_modal(store._find_item("art_rig_alt_01"))
	ctx.expect("800 OMEN SHARDS" in store.confirm_after_label.text,
		"Purchase confirmation modal previews exact post-purchase balance (1250 - 450 = 800)")
	store._on_confirm_primary_pressed()
	await ctx.get_tree().process_frame
	ctx.expect(StoreState.get_balance() == 800
		and StoreState.is_owned("art_rig_alt_01")
		and store.confirm_title_label.text == "COSMETIC ACQUIRED"
		and store.confirm_primary_button.text == "EQUIP IMMEDIATELY",
		"Confirmed purchase debits Shards, marks item owned, and offers one-click EQUIP IMMEDIATELY")
	store._on_confirm_primary_pressed()
	await ctx.get_tree().process_frame
	ctx.expect(not store.confirm_overlay.visible
		and CardVariantCatalog.get_preference("base.DirectorateApexRig")["art_variant_id"] == "alt_01"
		and store.primary_action_button.text == "EQUIPPED",
		"Instant equip applies acquired alt_01 variant immediately and marks store item EQUIPPED")

	# OMEN-TEXTLESS-VARIANTS-001: Textless Frame & 3D Parallax Depth previews + stacking equip in Store.
	store.select_tab("card_variants")
	store.select_item("frame_textless")
	await ctx.get_tree().process_frame
	ctx.expect("TEXTLESS" in store.preview_caption_label.text,
		"Store Card Variants tab renders live Full-Art Textless Frame preview")
	store.open_confirm_modal(store._find_item("frame_textless"))
	store._on_confirm_primary_pressed()
	await ctx.get_tree().process_frame
	store._on_confirm_primary_pressed()
	await ctx.get_tree().process_frame
	var rig_pref := CardVariantCatalog.get_preference("base.DirectorateApexRig")
	ctx.expect(str(rig_pref["art_variant_id"]) == "alt_01" and bool(rig_pref["textless"]),
		"Equipping frame_textless stacks with existing alt_01 preference without clobbering it")

	store.select_item("parallax_depth")
	await ctx.get_tree().process_frame
	ctx.expect("PARALLAX" in store.preview_caption_label.text,
		"Store Card Variants tab renders live 3D Parallax Depth preview")
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	store.select_item("parallax_depth")
	await ctx.get_tree().process_frame
	ctx.expect("REDUCED MOTION" in store.preview_caption_label.text,
		"Store 3D Parallax preview reacts to Reduced Motion with static depth indicator")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	store.queue_free()
	StoreState.clear_all()
	CardVariantCatalog.set_settings_path_override("")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(temp_cfg))
	O.set_theme_id(prev_theme, false)
	O.set_card_back_accent_id(prev_cb, false)
	O.set_animation_speed(prev_speed, false)
	await ctx.get_tree().process_frame
