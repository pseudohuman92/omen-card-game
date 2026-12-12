extends RefCounted
## Client-side state store, collector theme definitions, and protobuf adapter for the
## OMEN In-Game Cosmetics Store (OMEN-STORE-001 / STORE-1A — strictly cosmetics-only).
## Stores session-scoped store state on GS metadata so MainMenu and Store stay synchronized
## without editing Client/src/GlobalScripts/GameState.gd.

const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")

const META_STORE_BALANCE := "store_currency_balance"
const META_STORE_CURRENCY_NAME := "store_currency_name"
const META_STORE_ITEMS := "store_catalog_items"
const META_STORE_OWNED := "store_owned_item_ids"
const META_STORE_EQUIPPED_THEME := "store_equipped_theme_id"
const META_STORE_EQUIPPED_CARDBACK := "store_equipped_card_back_id"
const META_STORE_EQUIPPED_EMOTE := "store_equipped_emote_id"
const META_STORE_RECEIPTS := "store_recent_receipts"

const CURRENCY_DEFAULT_NAME := "Omen Shards"
const DEFAULT_GUEST_STARTING_SHARDS := 999999

static func format_shards(amount: int) -> String:
	var s := str(absi(amount))
	var out := ""
	var count := 0
	for i in range(s.length() - 1, -1, -1):
		if count > 0 and count % 3 == 0:
			out = "," + out
		out = s[i] + out
		count += 1
	return ("-" + out) if amount < 0 else out

static func format_shards_label(amount: int, currency_name: String = CURRENCY_DEFAULT_NAME) -> String:
	return "%s %s" % [format_shards(amount), currency_name.to_upper()]

const CAT_CARD_VARIANT := "card_variant"
const CAT_FOIL_STYLE := "foil_style"
const CAT_CARD_FRAME := "card_frame"
const CAT_PARALLAX := "parallax"
const CAT_THEME := "theme"
const CAT_CARD_BACK := "card_back"
const CAT_EMOTE := "emote"

const COLLECTOR_THEMES: Dictionary = {
	"gilded_ledger": {
		"id": "gilded_ledger",
		"name": "Gilded Ledger",
		"short_name": "Ledger",
		"subtitle": "Covenant vault obsidian, antique bronze & ivory ink",
		"faction": "covenant",
		"wcag_target": "AAA",
		"use_flat_high_contrast": false,
		"unlock_sku": "sku_theme_gilded_ledger",
		"surface_bg": Color("#110F15"),
		"surface_elevated": Color("#1C1823"),
		"surface_inset": Color("#0B090E"),
		"surface_tint": Color("#D8CAA8"),
		"primary_btn_tint": Color("#ECC977"),
		"secondary_btn_tint": Color("#C9BEA5"),
		"accent": Color("#D8B15A"),
		"accent_hover": Color("#EECA78"),
		"border": Color("#7A6438"),
		"text_primary": Color("#F5F0E3"),
		"text_secondary": Color("#C8BFA8"),
		"text_disabled": Color("#837B6B"),
		"outline": Color("#08070B"),
		"menu_bg_tint": Color(0.18, 0.16, 0.21, 1.0),
		"game_board_tint": Color("#D2C4A8"),
		"veil_color": Color(0.04, 0.032, 0.055, 0.54),
	},
	"singularity_vault": {
		"id": "singularity_vault",
		"name": "Singularity Vault",
		"short_name": "Singularity",
		"subtitle": "Orbital indigo glass & precision telemetry cyan",
		"faction": "parallax",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "sku_theme_singularity_vault",
		"surface_bg": Color("#0B1320"),
		"surface_elevated": Color("#121F33"),
		"surface_inset": Color("#070D16"),
		"surface_tint": Color("#A9D0EE"),
		"primary_btn_tint": Color("#7EE2FA"),
		"secondary_btn_tint": Color("#A5C2DC"),
		"accent": Color("#56D2F0"),
		"accent_hover": Color("#82E3FA"),
		"border": Color("#387094"),
		"text_primary": Color("#EBF5FC"),
		"text_secondary": Color("#A7C6DC"),
		"text_disabled": Color("#698398"),
		"outline": Color("#050910"),
		"menu_bg_tint": Color(0.10, 0.19, 0.30, 1.0),
		"game_board_tint": Color("#B0D4EE"),
		"veil_color": Color(0.024, 0.055, 0.10, 0.54),
	},
	"cinder_foundry": {
		"id": "cinder_foundry",
		"name": "Cinder Foundry",
		"short_name": "Foundry",
		"subtitle": "Blast-furnace soot, hammered iron & copper ember",
		"faction": "ash",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "sku_theme_cinder_foundry",
		"surface_bg": Color("#191010"),
		"surface_elevated": Color("#261716"),
		"surface_inset": Color("#100909"),
		"surface_tint": Color("#E2B4A6"),
		"primary_btn_tint": Color("#F2987E"),
		"secondary_btn_tint": Color("#D4B0A4"),
		"accent": Color("#E87158"),
		"accent_hover": Color("#F68D76"),
		"border": Color("#8C4838"),
		"text_primary": Color("#F8ECE8"),
		"text_secondary": Color("#D0B4AC"),
		"text_disabled": Color("#8F736C"),
		"outline": Color("#0D0606"),
		"menu_bg_tint": Color(0.25, 0.13, 0.11, 1.0),
		"game_board_tint": Color("#E0B6A8"),
		"veil_color": Color(0.07, 0.03, 0.025, 0.54),
	},
	"quarantine_brass": {
		"id": "quarantine_brass",
		"name": "Quarantine Brass",
		"short_name": "Quarantine",
		"subtitle": "Directorate containment concrete & oxidized brass",
		"faction": "aegis",
		"wcag_target": "AA",
		"use_flat_high_contrast": false,
		"unlock_sku": "sku_theme_quarantine_brass",
		"surface_bg": Color("#14171A"),
		"surface_elevated": Color("#1E2226"),
		"surface_inset": Color("#0C0F11"),
		"surface_tint": Color("#DCD1B6"),
		"primary_btn_tint": Color("#F4D47A"),
		"secondary_btn_tint": Color("#C8C2B2"),
		"accent": Color("#E8BC4E"),
		"accent_hover": Color("#F7D072"),
		"border": Color("#8A7032"),
		"text_primary": Color("#F5F2E9"),
		"text_secondary": Color("#C4BEB0"),
		"text_disabled": Color("#807B70"),
		"outline": Color("#08090B"),
		"menu_bg_tint": Color(0.21, 0.21, 0.17, 1.0),
		"game_board_tint": Color("#DDD5BC"),
		"veil_color": Color(0.045, 0.05, 0.042, 0.52),
	},
}

static var _idempotency_counter := 0

static func ensure_store_themes_registered() -> void:
	# Re-sync any already-owned collector themes into ThemeManager without polluting
	# OptionsPanelBuilder with locked/unowned theme entries.
	var owned := get_owned_set()
	for tid in COLLECTOR_THEMES.keys():
		var item_id := "theme_" + str(tid)
		if bool(owned.get(item_id, false)):
			register_and_unlock_collector_theme(str(tid))

static func register_and_unlock_collector_theme(theme_id: String) -> void:
	if not COLLECTOR_THEMES.has(theme_id):
		return
	var pal: Dictionary = (COLLECTOR_THEMES[theme_id] as Dictionary).duplicate(true)
	var sku := str(pal.get("unlock_sku", ""))
	if not sku.is_empty():
		ThemeManager.register_unlocked_sku(sku)
	ThemeManager.register_custom_theme(theme_id, pal)

static func get_preview_palette(theme_id: String) -> Dictionary:
	if COLLECTOR_THEMES.has(theme_id):
		return COLLECTOR_THEMES[theme_id]
	return ThemeManager.get_palette(theme_id)

static func unlock_theme_sku_if_owned(item: Dictionary) -> void:
	if not bool(item.get("owned", false)):
		return
	if str(item.get("category", "")) != CAT_THEME:
		return
	var target_id := str(item.get("target_id", ""))
	if COLLECTOR_THEMES.has(target_id):
		register_and_unlock_collector_theme(target_id)
		return
	var sku := str(item.get("entitlement_key", ""))
	if sku.begins_with("sku:"):
		sku = sku.substr(4)
	if not sku.is_empty():
		ThemeManager.register_unlocked_sku(sku)

static func category_key_from_enum(cat_enum: int) -> String:
	match cat_enum:
		GS.Types.CosmeticCategoryP.COSMETIC_CATEGORY_CARD_VARIANT:
			return CAT_CARD_VARIANT
		GS.Types.CosmeticCategoryP.COSMETIC_CATEGORY_FOIL_STYLE:
			return CAT_FOIL_STYLE
		GS.Types.CosmeticCategoryP.COSMETIC_CATEGORY_CARD_FRAME:
			return CAT_CARD_FRAME
		GS.Types.CosmeticCategoryP.COSMETIC_CATEGORY_PARALLAX:
			return CAT_PARALLAX
		GS.Types.CosmeticCategoryP.COSMETIC_CATEGORY_THEME:
			return CAT_THEME
		GS.Types.CosmeticCategoryP.COSMETIC_CATEGORY_CARD_BACK:
			return CAT_CARD_BACK
		GS.Types.CosmeticCategoryP.COSMETIC_CATEGORY_EMOTE:
			return CAT_EMOTE
		_:
			return ""

static func category_display_name(cat_key: String) -> String:
	match cat_key:
		CAT_CARD_VARIANT:
			return "CARD ALT ART"
		CAT_FOIL_STYLE:
			return "FOIL FINISH"
		CAT_CARD_FRAME:
			return "TEXTLESS FRAME"
		CAT_PARALLAX:
			return "3D PARALLAX"
		CAT_THEME:
			return "UI THEME"
		CAT_CARD_BACK:
			return "CARD BACK"
		CAT_EMOTE:
			return "STICKER EMOTE"
		_:
			return "COSMETIC"

static func status_key_from_enum(status_enum: int) -> String:
	match status_enum:
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED:
			return "SUCCEEDED"
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENT_REPLAY:
			return "IDEMPOTENT_REPLAY"
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_INSUFFICIENT_BALANCE:
			return "INSUFFICIENT_BALANCE"
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_ALREADY_OWNED:
			return "ALREADY_OWNED"
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_ITEM_NOT_FOUND:
			return "ITEM_NOT_FOUND"
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_INVALID_PROVIDER:
			return "INVALID_PROVIDER"
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID:
			return "RECEIPT_INVALID"
		GS.Types.PurchaseStatusP.PURCHASE_STATUS_IDEMPOTENCY_CONFLICT:
			return "IDEMPOTENCY_CONFLICT"
		_:
			return "REJECTED"

static func item_proto_to_dict(proto) -> Dictionary:
	if proto == null:
		return {}
	var item_id := str(proto.get_itemId())
	if item_id.is_empty():
		return {}
	return {
		"item_id": item_id,
		"category_enum": int(proto.get_category()),
		"category": category_key_from_enum(int(proto.get_category())),
		"display_name": str(proto.get_displayName()),
		"description": str(proto.get_description()),
		"faction": str(proto.get_faction()),
		"shard_price": int(proto.get_shardPrice()),
		"featured": bool(proto.get_featured()),
		"starter_free": bool(proto.get_starterFree()),
		"owned": bool(proto.get_owned()),
		"equipped": bool(proto.get_equipped()),
		"entitlement_key": str(proto.get_entitlementKey()),
		"target_id": str(proto.get_targetId()),
		"variant_id": str(proto.get_variantId()),
		"foil_style": int(proto.get_foilStyle()),
		"preview_asset": str(proto.get_previewAsset()),
		"accent_hex": str(proto.get_accentHex()),
		"textless": bool(proto.get_textless()) if proto.has_method("get_textless") else false,
		"parallax_enabled": bool(proto.get_parallaxEnabled()) if proto.has_method("get_parallaxEnabled") else false,
	}

static func receipt_proto_to_dict(proto) -> Dictionary:
	if proto == null:
		return {}
	var tx_id := str(proto.get_transactionId())
	if tx_id.is_empty():
		return {}
	return {
		"transaction_id": tx_id,
		"idempotency_key": str(proto.get_idempotencyKey()),
		"item_id": str(proto.get_itemId()),
		"provider_id": str(proto.get_providerId()),
		"shards_charged": int(proto.get_shardsCharged()),
		"balance_after": int(proto.get_balanceAfter()),
		"purchased_at_ms": int(proto.get_purchasedAtEpochMs()),
	}

static func clear_all() -> void:
	GS.set_meta(META_STORE_BALANCE, 0)
	GS.set_meta(META_STORE_CURRENCY_NAME, CURRENCY_DEFAULT_NAME)
	GS.set_meta(META_STORE_ITEMS, [])
	GS.set_meta(META_STORE_OWNED, {})
	GS.set_meta(META_STORE_EQUIPPED_THEME, ThemeManager.DEFAULT_THEME_ID)
	GS.set_meta(META_STORE_EQUIPPED_CARDBACK, ThemeManager.DEFAULT_CARD_BACK_ID)
	GS.set_meta(META_STORE_EQUIPPED_EMOTE, "emote_salute")
	GS.set_meta(META_STORE_RECEIPTS, [])

static func get_balance() -> int:
	return int(GS.get_meta(META_STORE_BALANCE, 0)) if GS.has_meta(META_STORE_BALANCE) else 0

static func set_balance(balance: int) -> void:
	GS.set_meta(META_STORE_BALANCE, maxi(0, balance))

static func get_currency_name() -> String:
	if GS.has_meta(META_STORE_CURRENCY_NAME):
		var s := str(GS.get_meta(META_STORE_CURRENCY_NAME, CURRENCY_DEFAULT_NAME))
		if not s.is_empty():
			return s
	return CURRENCY_DEFAULT_NAME

static func get_items() -> Array:
	if GS.has_meta(META_STORE_ITEMS):
		var raw = GS.get_meta(META_STORE_ITEMS)
		if raw is Array:
			return raw
	return []

static func get_owned_set() -> Dictionary:
	if GS.has_meta(META_STORE_OWNED):
		var raw = GS.get_meta(META_STORE_OWNED)
		if raw is Dictionary:
			return raw
	return {}

static func is_owned(item_id: String) -> bool:
	return bool(get_owned_set().get(item_id, false))

static func get_equipped_theme_id() -> String:
	return str(GS.get_meta(META_STORE_EQUIPPED_THEME, ThemeManager.DEFAULT_THEME_ID))

static func get_equipped_card_back_id() -> String:
	return str(GS.get_meta(META_STORE_EQUIPPED_CARDBACK, ThemeManager.DEFAULT_CARD_BACK_ID))

static func get_equipped_emote_id() -> String:
	return str(GS.get_meta(META_STORE_EQUIPPED_EMOTE, "emote_salute"))

static func get_recent_receipts() -> Array:
	if GS.has_meta(META_STORE_RECEIPTS):
		var raw = GS.get_meta(META_STORE_RECEIPTS)
		if raw is Array:
			return raw
	return []

static func generate_idempotency_key(item_id: String) -> String:
	_idempotency_counter += 1
	return "omen_buy_%s_%d_%d" % [item_id, Time.get_ticks_usec(), _idempotency_counter]

static func store_from_login_response(lr) -> void:
	if lr == null:
		return
	ensure_store_themes_registered()
	if lr.has_method("get_cosmeticCurrencyBalance"):
		set_balance(int(lr.get_cosmeticCurrencyBalance()))
	if lr.has_method("get_ownedCosmetics"):
		var owned := get_owned_set().duplicate()
		for oid in lr.get_ownedCosmetics():
			var key := str(oid)
			owned[key] = true
			if key.begins_with("theme_"):
				var tid_from_key := key.substr(6)
				if COLLECTOR_THEMES.has(tid_from_key):
					register_and_unlock_collector_theme(tid_from_key)
				else:
					ThemeManager.register_unlocked_sku("sku_" + key)
		GS.set_meta(META_STORE_OWNED, owned)
	if lr.has_method("get_equippedThemeId"):
		var tid := str(lr.get_equippedThemeId())
		if not tid.is_empty():
			GS.set_meta(META_STORE_EQUIPPED_THEME, tid)
	if lr.has_method("get_equippedCardBackId"):
		var cb := str(lr.get_equippedCardBackId())
		if not cb.is_empty():
			GS.set_meta(META_STORE_EQUIPPED_CARDBACK, cb)

static func store_from_catalog_response(resp) -> Dictionary:
	ensure_store_themes_registered()
	if resp == null:
		return {}
	var cname := str(resp.get_currencyName())
	if cname.is_empty():
		cname = CURRENCY_DEFAULT_NAME
	var balance := int(resp.get_currencyBalance())
	var eq_theme := str(resp.get_equippedThemeId())
	var eq_cb := str(resp.get_equippedCardBackId())
	var eq_emote := str(resp.get_equippedEmoteId())
	var items: Array = []
	var owned: Dictionary = {}
	for oid in resp.get_ownedItemIds():
		owned[str(oid)] = true
	for item_proto in resp.get_items():
		var d := item_proto_to_dict(item_proto)
		if not d.is_empty():
			if bool(d["owned"]):
				owned[str(d["item_id"])] = true
				unlock_theme_sku_if_owned(d)
			items.append(d)
	var receipts: Array = []
	for r_proto in resp.get_recentReceipts():
		var rd := receipt_proto_to_dict(r_proto)
		if not rd.is_empty():
			receipts.append(rd)
	GS.set_meta(META_STORE_CURRENCY_NAME, cname)
	GS.set_meta(META_STORE_BALANCE, balance)
	GS.set_meta(META_STORE_ITEMS, items)
	GS.set_meta(META_STORE_OWNED, owned)
	if not eq_theme.is_empty():
		GS.set_meta(META_STORE_EQUIPPED_THEME, eq_theme)
	if not eq_cb.is_empty():
		GS.set_meta(META_STORE_EQUIPPED_CARDBACK, eq_cb)
	if not eq_emote.is_empty():
		GS.set_meta(META_STORE_EQUIPPED_EMOTE, eq_emote)
	GS.set_meta(META_STORE_RECEIPTS, receipts)
	return {
		"currency_name": cname,
		"balance": balance,
		"items": items,
		"owned": owned,
		"equipped_theme_id": eq_theme,
		"equipped_card_back_id": eq_cb,
		"equipped_emote_id": eq_emote,
		"receipts": receipts,
	}

static func apply_purchase_result(result_proto) -> Dictionary:
	ensure_store_themes_registered()
	if result_proto == null:
		return {"success": false, "status": "REJECTED", "error": "Empty purchase response."}
	var status_enum := int(result_proto.get_status())
	var status_key := status_key_from_enum(status_enum)
	var success := status_key == "SUCCEEDED" or status_key == "IDEMPOTENT_REPLAY"
	var error_msg := str(result_proto.get_errorMessage())
	var balance := int(result_proto.get_currencyBalance())
	var item_dict := item_proto_to_dict(result_proto.get_item())
	var receipt_dict := receipt_proto_to_dict(result_proto.get_receipt())
	var idempotent_replay := bool(result_proto.get_idempotentReplay())

	set_balance(balance)
	var owned := get_owned_set().duplicate()
	for oid in result_proto.get_ownedItemIds():
		owned[str(oid)] = true
	if success and not item_dict.is_empty():
		item_dict["owned"] = true
		owned[str(item_dict["item_id"])] = true
		unlock_theme_sku_if_owned(item_dict)
	GS.set_meta(META_STORE_OWNED, owned)

	var updated_items: Array = []
	for existing in get_items():
		if existing is Dictionary:
			var copy: Dictionary = existing.duplicate(true)
			var eid := str(copy.get("item_id", ""))
			if owned.has(eid):
				copy["owned"] = true
				unlock_theme_sku_if_owned(copy)
			if not item_dict.is_empty() and eid == str(item_dict.get("item_id", "")):
				copy["owned"] = bool(item_dict.get("owned", copy["owned"]))
				copy["equipped"] = bool(item_dict.get("equipped", copy["equipped"]))
			updated_items.append(copy)
	GS.set_meta(META_STORE_ITEMS, updated_items)

	if not receipt_dict.is_empty():
		var receipts := get_recent_receipts().duplicate(true)
		var already := false
		for r in receipts:
			if r is Dictionary and str(r.get("transaction_id", "")) == str(receipt_dict["transaction_id"]):
				already = true
				break
		if not already:
			receipts.push_front(receipt_dict)
		GS.set_meta(META_STORE_RECEIPTS, receipts)

	return {
		"success": success,
		"status": status_key,
		"error": error_msg,
		"balance": balance,
		"item": item_dict,
		"receipt": receipt_dict,
		"idempotent_replay": idempotent_replay,
	}

static func apply_equip_response(resp_proto, persist_local := true) -> Dictionary:
	ensure_store_themes_registered()
	if resp_proto == null:
		return {"success": false, "error": "Empty equip response."}
	var success := bool(resp_proto.get_success())
	var error_msg := str(resp_proto.get_errorMessage())
	var item_id := str(resp_proto.get_itemId())
	var cat_key := category_key_from_enum(int(resp_proto.get_category()))
	var eq_theme := str(resp_proto.get_equippedThemeId())
	var eq_cb := str(resp_proto.get_equippedCardBackId())
	var eq_emote := str(resp_proto.get_equippedEmoteId())

	if success:
		if not eq_theme.is_empty():
			GS.set_meta(META_STORE_EQUIPPED_THEME, eq_theme)
		if not eq_cb.is_empty():
			GS.set_meta(META_STORE_EQUIPPED_CARDBACK, eq_cb)
		if not eq_emote.is_empty():
			GS.set_meta(META_STORE_EQUIPPED_EMOTE, eq_emote)

		# Apply live local presentation immediately on the client.
		match cat_key:
			CAT_THEME:
				if not eq_theme.is_empty():
					if COLLECTOR_THEMES.has(eq_theme):
						register_and_unlock_collector_theme(eq_theme)
					else:
						ThemeManager.register_unlocked_sku("sku_theme_" + eq_theme)
					O.set_theme_id(eq_theme, persist_local)
			CAT_CARD_BACK:
				if not eq_cb.is_empty():
					O.set_card_back_accent_id(eq_cb, persist_local)
			CAT_CARD_VARIANT, CAT_FOIL_STYLE, CAT_CARD_FRAME, CAT_PARALLAX:
				var pref = resp_proto.get_updatedCardVariant()
				if pref != null and not str(pref.get_cardId()).is_empty():
					var pref_textless: bool = bool(pref.get_textless()) if pref.has_method("get_textless") else false
					var pref_parallax: bool = bool(pref.get_parallax_enabled()) if pref.has_method("get_parallax_enabled") else false
					CardVariantCatalog.set_preference(
						str(pref.get_cardId()),
						str(pref.get_art_variant_id()),
						int(pref.get_foil_style()),
						persist_local,
						pref_textless,
						pref_parallax)

		_refresh_equipped_flags_in_items(item_id, cat_key, eq_theme, eq_cb, eq_emote)

	return {
		"success": success,
		"error": error_msg,
		"item_id": item_id,
		"category": cat_key,
		"equipped_theme_id": eq_theme,
		"equipped_card_back_id": eq_cb,
		"equipped_emote_id": eq_emote,
	}

static func apply_local_equip(item: Dictionary, persist_local := true) -> void:
	ensure_store_themes_registered()
	if item.is_empty():
		return
	var item_id := str(item.get("item_id", ""))
	var cat_key := str(item.get("category", ""))
	var target_id := str(item.get("target_id", ""))
	unlock_theme_sku_if_owned(item)
	match cat_key:
		CAT_THEME:
			if not target_id.is_empty():
				GS.set_meta(META_STORE_EQUIPPED_THEME, target_id)
				O.set_theme_id(target_id, persist_local)
		CAT_CARD_BACK:
			if not target_id.is_empty():
				GS.set_meta(META_STORE_EQUIPPED_CARDBACK, target_id)
				O.set_card_back_accent_id(target_id, persist_local)
		CAT_EMOTE:
			if not target_id.is_empty():
				GS.set_meta(META_STORE_EQUIPPED_EMOTE, target_id)
		CAT_CARD_VARIANT:
			if not target_id.is_empty():
				var existing := CardVariantCatalog.get_preference(target_id)
				CardVariantCatalog.set_preference(target_id, str(item.get("variant_id", "")), int(existing["foil_style"]), persist_local, bool(existing.get("textless", false)), bool(existing.get("parallax_enabled", false)))
		CAT_FOIL_STYLE:
			if not target_id.is_empty():
				var existing2 := CardVariantCatalog.get_preference(target_id)
				CardVariantCatalog.set_preference(target_id, str(existing2["art_variant_id"]), int(item.get("foil_style", 0)), persist_local, bool(existing2.get("textless", false)), bool(existing2.get("parallax_enabled", false)))
		CAT_CARD_FRAME:
			if not target_id.is_empty():
				var existing3 := CardVariantCatalog.get_preference(target_id)
				CardVariantCatalog.set_preference(target_id, str(existing3["art_variant_id"]), int(existing3["foil_style"]), persist_local, true, bool(existing3.get("parallax_enabled", false)))
		CAT_PARALLAX:
			if not target_id.is_empty():
				var existing4 := CardVariantCatalog.get_preference(target_id)
				CardVariantCatalog.set_preference(target_id, str(existing4["art_variant_id"]), int(existing4["foil_style"]), persist_local, bool(existing4.get("textless", false)), true)
	_refresh_equipped_flags_in_items(
		item_id, cat_key,
		get_equipped_theme_id(),
		get_equipped_card_back_id(),
		get_equipped_emote_id())

static func _refresh_equipped_flags_in_items(equipped_item_id: String, cat_key: String, eq_theme: String, eq_cb: String, eq_emote: String) -> void:
	var updated: Array = []
	for raw in get_items():
		if raw is Dictionary:
			var copy: Dictionary = raw.duplicate(true)
			var c := str(copy.get("category", ""))
			var tid := str(copy.get("target_id", ""))
			var iid := str(copy.get("item_id", ""))
			if c == CAT_THEME:
				copy["equipped"] = (tid == eq_theme)
			elif c == CAT_CARD_BACK:
				copy["equipped"] = (tid == eq_cb)
			elif c == CAT_EMOTE:
				copy["equipped"] = (tid == eq_emote)
			elif c == cat_key and iid == equipped_item_id:
				copy["equipped"] = true
			updated.append(copy)
	GS.set_meta(META_STORE_ITEMS, updated)

static func build_offline_preview_catalog(initial_balance: int = DEFAULT_GUEST_STARTING_SHARDS) -> Array:
	ensure_store_themes_registered()
	var items: Array = [
		{
			"item_id": "art_rig_alt_01",
			"category": CAT_CARD_VARIANT,
			"display_name": "Directorate Apex Rig — Bastion Sovereign",
			"description": "Collector alternate illustration for Directorate Apex Rig. Cosmetic presentation only; identical gameplay stats and 3-copy limit.",
			"faction": "AEGIS",
			"shard_price": 450,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_art_base_optimalprimo_alt_01",
			"target_id": "base.DirectorateApexRig",
			"variant_id": "alt_01",
			"foil_style": CardVariantCatalog.FOIL_STANDARD,
			"preview_asset": "Directorate Apex Rig",
			"accent_hex": "#E6B33D",
		},
		{
			"item_id": "art_oracle_alt_01",
			"category": CAT_CARD_VARIANT,
			"display_name": "Oracle of Singularity — Singularity Witness",
			"description": "Collector alternate illustration for Oracle of Singularity (Probability Engine Transform destination). Strictly cosmetic.",
			"faction": "PARALLAX",
			"shard_price": 400,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_art_base_oracleofsingularity_alt_01",
			"target_id": "base.OracleofSingularity",
			"variant_id": "alt_01",
			"foil_style": CardVariantCatalog.FOIL_STANDARD,
			"preview_asset": "Oracle of Singularity",
			"accent_hex": "#4EC5E0",
		},
		{
			"item_id": "art_cataclysm_alt_01",
			"category": CAT_CARD_VARIANT,
			"display_name": "Alchemical Cataclysm — Overloaded Core",
			"description": "Collector alternate illustration for Alchemical Cataclysm. Strictly cosmetic art replacement.",
			"faction": "ASH",
			"shard_price": 400,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_art_base_nuclearblast_alt_01",
			"target_id": "base.AlchemicalCataclysm",
			"variant_id": "alt_01",
			"foil_style": CardVariantCatalog.FOIL_STANDARD,
			"preview_asset": "Alchemical Cataclysm",
			"accent_hex": "#DF6450",
		},
		{
			"item_id": "art_apex_alt_01",
			"category": CAT_CARD_VARIANT,
			"display_name": "Apex Predator — Canal Sovereign",
			"description": "Collector alternate illustration for Apex Predator (Alpha Predator Transform destination). Strictly cosmetic.",
			"faction": "STRAIN",
			"shard_price": 400,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_art_base_apexpredator_alt_01",
			"target_id": "base.ApexPredator",
			"variant_id": "alt_01",
			"foil_style": CardVariantCatalog.FOIL_STANDARD,
			"preview_asset": "Apex Predator",
			"accent_hex": "#6BB87A",
		},
		{
			"item_id": "art_pact_alt_01",
			"category": CAT_CARD_VARIANT,
			"display_name": "Exalted Pactkeeper — Ninth Ledger Chair",
			"description": "Collector alternate illustration for Exalted Pactkeeper (Pact Keeper Transform destination). Strictly cosmetic.",
			"faction": "COVENANT",
			"shard_price": 400,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_art_base_pactascendant_alt_01",
			"target_id": "base.ExaltedPactkeeper",
			"variant_id": "alt_01",
			"foil_style": CardVariantCatalog.FOIL_STANDARD,
			"preview_asset": "Exalted Pactkeeper",
			"accent_hex": "#A87AD6",
		},
		{
			"item_id": "foil_brushed_metal",
			"category": CAT_FOIL_STYLE,
			"display_name": "Brushed Metal Finish",
			"description": "Machined cold-steel micro-grain specular sheen for any card in your decks. Respects Reduced Motion.",
			"faction": "PARALLAX",
			"shard_price": 200,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_foil_brushed_metal",
			"target_id": "base.DirectorateApexRig",
			"variant_id": "",
			"foil_style": CardVariantCatalog.FOIL_BRUSHED_METAL,
			"preview_asset": "Directorate Apex Rig",
			"accent_hex": "#B8D0E4",
		},
		{
			"item_id": "foil_prism_sheen",
			"category": CAT_FOIL_STYLE,
			"display_name": "Prism Sheen Finish",
			"description": "Jewel-toned refractive diffraction ribbon and facet glint across frame and rim. Respects Reduced Motion.",
			"faction": "PARALLAX",
			"shard_price": 300,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_foil_prism_sheen",
			"target_id": "base.OracleofSingularity",
			"variant_id": "",
			"foil_style": CardVariantCatalog.FOIL_PRISM_SHEEN,
			"preview_asset": "Oracle of Singularity",
			"accent_hex": "#7DD8EC",
		},
		{
			"item_id": "foil_etched_gold",
			"category": CAT_FOIL_STYLE,
			"display_name": "Etched Gold Finish",
			"description": "Burnished antique gold wash with filigree corner engraving. Respects Reduced Motion.",
			"faction": "AEGIS",
			"shard_price": 400,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_foil_etched_gold",
			"target_id": "base.AlchemicalCataclysm",
			"variant_id": "",
			"foil_style": CardVariantCatalog.FOIL_ETCHED_GOLD,
			"preview_asset": "Alchemical Cataclysm",
			"accent_hex": "#E2BC62",
		},
		{
			"item_id": "foil_void_foil",
			"category": CAT_FOIL_STYLE,
			"display_name": "Void Foil Finish",
			"description": "Abyssal obsidian-amethyst rift veil with luminous sigil border. Respects Reduced Motion.",
			"faction": "COVENANT",
			"shard_price": 500,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_foil_void_foil",
			"target_id": "base.ExaltedPactkeeper",
			"variant_id": "",
			"foil_style": CardVariantCatalog.FOIL_VOID_FOIL,
			"preview_asset": "Exalted Pactkeeper",
			"accent_hex": "#B884F2",
		},
		{
			"item_id": "frame_textless",
			"category": CAT_CARD_FRAME,
			"display_name": "Full-Art Textless Frame",
			"description": "Reveals unobstructed 5:7 card artwork in hand, collection, and play while keeping cost, pips, stats, and keyword icons crisp. Hovering or inspecting always shows full rules text.",
			"faction": "AEGIS",
			"shard_price": 350,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_frame_textless",
			"target_id": "base.DirectorateApexRig",
			"variant_id": "",
			"foil_style": CardVariantCatalog.FOIL_STANDARD,
			"preview_asset": "Directorate Apex Rig",
			"accent_hex": "#E6C15A",
			"textless": true,
			"parallax_enabled": false,
		},
		{
			"item_id": "parallax_depth",
			"category": CAT_PARALLAX,
			"display_name": "3D Parallax Depth Upgrade",
			"description": "Subtle perspective tilt, layered artwork parallax offset, and specular depth sheen stackable with any foil finish and textless frame. Respects Reduced Motion.",
			"faction": "PARALLAX",
			"shard_price": 450,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku:sku_parallax_depth",
			"target_id": "base.OracleofSingularity",
			"variant_id": "",
			"foil_style": CardVariantCatalog.FOIL_STANDARD,
			"preview_asset": "Oracle of Singularity",
			"accent_hex": "#56D2F0",
			"textless": false,
			"parallax_enabled": true,
		},
		{
			"item_id": "theme_obsidian_amber",
			"category": CAT_THEME,
			"display_name": "Obsidian & Amber (Signature)",
			"description": "Default OMEN Dark Low Fantasy slate and tarnished brass interface theme. Always unlocked.",
			"faction": "NEUTRAL",
			"shard_price": 0,
			"featured": false,
			"starter_free": true,
			"owned": true,
			"equipped": true,
			"entitlement_key": "",
			"target_id": "obsidian_amber",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "obsidian_amber",
			"accent_hex": "#C8A24B",
		},
		{
			"item_id": "theme_gilded_ledger",
			"category": CAT_THEME,
			"display_name": "Gilded Ledger Theme",
			"description": "Collector Covenant vault obsidian, antique bronze, and high-contrast ivory calligraphy (WCAG AAA).",
			"faction": "COVENANT",
			"shard_price": 350,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_theme_gilded_ledger",
			"target_id": "gilded_ledger",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "gilded_ledger",
			"accent_hex": "#D8B15A",
		},
		{
			"item_id": "theme_singularity_vault",
			"category": CAT_THEME,
			"display_name": "Singularity Vault Theme",
			"description": "Collector Parallax deep orbital indigo glass with precision cyan telemetry framing (WCAG AA+).",
			"faction": "PARALLAX",
			"shard_price": 350,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_theme_singularity_vault",
			"target_id": "singularity_vault",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "singularity_vault",
			"accent_hex": "#56D2F0",
		},
		{
			"item_id": "theme_cinder_foundry",
			"category": CAT_THEME,
			"display_name": "Cinder Foundry Theme",
			"description": "Collector Ash blast-furnace iron, forged slag soot, and heated copper accents (WCAG AA+).",
			"faction": "ASH",
			"shard_price": 350,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_theme_cinder_foundry",
			"target_id": "cinder_foundry",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "cinder_foundry",
			"accent_hex": "#E87158",
		},
		{
			"item_id": "theme_quarantine_brass",
			"category": CAT_THEME,
			"display_name": "Quarantine Brass Theme",
			"description": "Collector Aegis containment bunker slate with oxidized brass stencil trim (WCAG AA+).",
			"faction": "AEGIS",
			"shard_price": 350,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_theme_quarantine_brass",
			"target_id": "quarantine_brass",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "quarantine_brass",
			"accent_hex": "#E8BC4E",
		},
		{
			"item_id": "cardback_obsidian_gold",
			"category": CAT_CARD_BACK,
			"display_name": "Obsidian Gold Card Back",
			"description": "Signature all-factions engraved dark obsidian card back. Always unlocked.",
			"faction": "NEUTRAL",
			"shard_price": 0,
			"featured": false,
			"starter_free": true,
			"owned": true,
			"equipped": false,
			"entitlement_key": "",
			"target_id": "obsidian_gold",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "obsidian_gold",
			"accent_hex": "#C8A24B",
		},
		{
			"item_id": "cardback_parallax_cyan",
			"category": CAT_CARD_BACK,
			"display_name": "Parallax Cyan Card Back",
			"description": "Cold orbital cyan metallic sheen over the OMEN faction crest.",
			"faction": "PARALLAX",
			"shard_price": 150,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_cardback_parallax_cyan",
			"target_id": "parallax_cyan",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "parallax_cyan",
			"accent_hex": "#4EC5E0",
		},
		{
			"item_id": "cardback_strain_verdigris",
			"category": CAT_CARD_BACK,
			"display_name": "Strain Verdigris Card Back",
			"description": "Weathered copper patina and canal lichen tint over the OMEN faction crest.",
			"faction": "STRAIN",
			"shard_price": 150,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_cardback_strain_verdigris",
			"target_id": "strain_verdigris",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "strain_verdigris",
			"accent_hex": "#6BB87A",
		},
		{
			"item_id": "cardback_covenant_amethyst",
			"category": CAT_CARD_BACK,
			"display_name": "Covenant Amethyst Card Back",
			"description": "Mortuary ledger amethyst sheen and silver-leaf rim over the OMEN faction crest.",
			"faction": "COVENANT",
			"shard_price": 200,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_cardback_covenant_amethyst",
			"target_id": "covenant_amethyst",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "covenant_amethyst",
			"accent_hex": "#A87AD6",
		},
		{
			"item_id": "cardback_ash_ember",
			"category": CAT_CARD_BACK,
			"display_name": "Ash Ember Card Back",
			"description": "Smoldering foundry iron and molten crimson edge over the OMEN faction crest.",
			"faction": "ASH",
			"shard_price": 200,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "sku_cardback_ash_ember",
			"target_id": "ash_ember",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "ash_ember",
			"accent_hex": "#DF6450",
		},
		{
			"item_id": "emote_salute",
			"category": CAT_EMOTE,
			"display_name": "Aegis Salute (Starter)",
			"description": "Starter Aegis Directorate salute sticker emote. Free for all players.",
			"faction": "AEGIS",
			"shard_price": 0,
			"featured": false,
			"starter_free": true,
			"owned": true,
			"equipped": true,
			"entitlement_key": "emote:emote_salute",
			"target_id": "emote_salute",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "res://assets/ui/emotes/emote_salute.png",
			"accent_hex": "#E2BE6A",
		},
		{
			"item_id": "emote_gg",
			"category": CAT_EMOTE,
			"display_name": "Good Game (Starter)",
			"description": "Starter neutral Good Game sticker emote. Free for all players.",
			"faction": "NEUTRAL",
			"shard_price": 0,
			"featured": false,
			"starter_free": true,
			"owned": true,
			"equipped": false,
			"entitlement_key": "emote:emote_gg",
			"target_id": "emote_gg",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "res://assets/ui/emotes/emote_gg.png",
			"accent_hex": "#C8A24B",
		},
		{
			"item_id": "emote_gilded_salute",
			"category": CAT_EMOTE,
			"display_name": "Gilded Salute (Collector)",
			"description": "Burnished gold-crested Aegis Commander salute sticker usable in live matches.",
			"faction": "AEGIS",
			"shard_price": 200,
			"featured": true,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "emote:emote_gilded_salute",
			"target_id": "emote_gilded_salute",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "res://assets/ui/emotes/emote_salute.png",
			"accent_hex": "#F0CE78",
		},
		{
			"item_id": "emote_void_nod",
			"category": CAT_EMOTE,
			"display_name": "Void Approval (Collector)",
			"description": "Amethyst-rimmed Covenant Well Played collector medallion sticker for live matches.",
			"faction": "COVENANT",
			"shard_price": 220,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "emote:emote_void_nod",
			"target_id": "emote_void_nod",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "res://assets/ui/emotes/emote_well_played.png",
			"accent_hex": "#C49CDC",
		},
		{
			"item_id": "emote_ember_taunt",
			"category": CAT_EMOTE,
			"display_name": "Ember Shockwave (Collector)",
			"description": "Molten Ash foundry-crested Shock collector sticker for live matches.",
			"faction": "ASH",
			"shard_price": 220,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "emote:emote_ember_taunt",
			"target_id": "emote_ember_taunt",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "res://assets/ui/emotes/emote_shock.png",
			"accent_hex": "#E07870",
		},
		{
			"item_id": "emote_singularity_awe",
			"category": CAT_EMOTE,
			"display_name": "Singularity Foresight (Collector)",
			"description": "Parallax telemetry-framed Thinking collector sticker for live matches.",
			"faction": "PARALLAX",
			"shard_price": 250,
			"featured": false,
			"starter_free": false,
			"owned": false,
			"equipped": false,
			"entitlement_key": "emote:emote_singularity_awe",
			"target_id": "emote_singularity_awe",
			"variant_id": "",
			"foil_style": 0,
			"preview_asset": "res://assets/ui/emotes/emote_thinking.png",
			"accent_hex": "#7CC0E4",
		},
	]
	GS.set_meta(META_STORE_CURRENCY_NAME, CURRENCY_DEFAULT_NAME)
	GS.set_meta(META_STORE_BALANCE, initial_balance)
	GS.set_meta(META_STORE_ITEMS, items)
	var owned := {}
	for it in items:
		if bool(it["owned"]):
			owned[str(it["item_id"])] = true
	GS.set_meta(META_STORE_OWNED, owned)
	return items
