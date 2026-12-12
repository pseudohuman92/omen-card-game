extends Control
## Dark Low Fantasy In-Game Cosmetics Storefront (OMEN-STORE-001 / STORE-1A).
## Strictly cosmetics-only: Card Variants (alt arts & foils), Themes & Card Backs, Emotes.
## Integrates live with RankedProfileSocket when connected and supports deterministic
## offline mode (auto_connect = false) for headless tests & visual verification.

const StoreState = preload("res://src/Store/StoreState.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const CardVariantCatalog = preload("res://src/GlobalScripts/CardVariantCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")

const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
const HEADING_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const ELEVATED_STYLE: StyleBox = preload("res://assets/ui/kit/styles/ui_panel_elevated.tres")
const MODAL_STYLE: StyleBox = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const DIVIDER_STYLE: StyleBox = preload("res://assets/ui/kit/styles/ui_divider_ornate_h.tres")
const ICON_BACK: Texture2D = preload("res://assets/ui/kit/icons/png_64/ui_icon_back_64.png")
const ICON_CONFIRM: Texture2D = preload("res://assets/ui/kit/icons/png_64/ui_icon_confirm_64.png")
const CARD_BACK_TEX: Texture2D = preload("res://assets/card-backs/Visitor_All_Factions_Card_Back(2).png")

const TAB_FEATURED := "featured"
const TAB_CARD_VARIANTS := "card_variants"
const TAB_THEMES := "themes"
const TAB_EMOTES := "emotes"

const CARD_PREVIEW_METADATA: Dictionary = {
	"base.OptimalPrimo": {
		"name": "Directorate Apex Rig",
		"cost": "6",
		"color": GS.Types.Knowledge.YELLOW,
		"atk": 5, "hp": 7, "shield": 2,
		"type": "Unit",
		"desc": "Retaliate.\nCommand 2 — Allied units gain +1/+1.",
	},
	"base.OracleofSingularity": {
		"name": "Oracle of Singularity",
		"cost": "8",
		"color": GS.Types.Knowledge.BLUE,
		"atk": 5, "hp": 7, "shield": 0,
		"type": "Unit",
		"desc": "Forecast 3.\nWhen you play a Blue card, draw a card.",
	},
	"base.NuclearBlast": {
		"name": "Alchemical Cataclysm",
		"cost": "7",
		"color": GS.Types.Knowledge.RED,
		"atk": 0, "hp": 0, "shield": 0,
		"type": "Action",
		"desc": "Deal 5 damage to all units and players.",
	},
	"base.ApexPredator": {
		"name": "Apex Predator",
		"cost": "6",
		"color": GS.Types.Knowledge.GREEN,
		"atk": 6, "hp": 6, "shield": 0,
		"type": "Unit",
		"desc": "Adapt 2, Trample.\nAt end of turn, heal 2.",
	},
	"base.PactAscendant": {
		"name": "Exalted Pactkeeper",
		"cost": "5",
		"color": GS.Types.Knowledge.PURPLE,
		"atk": 4, "hp": 5, "shield": 0,
		"type": "Unit",
		"desc": "Lifelink, Harvest.\nGain 1 life when a unit dies.",
	},
}

var auto_connect: bool = true
var persist_local_equip: bool = true

var _socket: Node = null
var _active_tab: String = TAB_FEATURED
var _selected_item_id: String = ""
var _pending_idempotency_key: String = ""
var _pending_purchase_item_id: String = ""
var _modal_in_acquired_state: bool = false
var _last_acquired_item: Dictionary = {}

# UI references (exposed for tests and visual checks)
var root_margin: MarginContainer
var back_button: Button
var balance_label: Label
var connection_label: Label
var tab_buttons: Dictionary = {}
var item_grid: GridContainer
var tile_nodes: Dictionary = {}

var preview_eyebrow_label: Label
var preview_title_label: Label
var preview_stage_host: CenterContainer
var preview_caption_label: Label
var preview_desc_label: Label
var feedback_panel: PanelContainer
var feedback_label: Label
var primary_action_button: Button

var confirm_overlay: Control
var confirm_dimmer: ColorRect
var confirm_panel: PanelContainer
var confirm_title_label: Label
var confirm_item_label: Label
var confirm_price_label: Label
var confirm_balance_label: Label
var confirm_after_label: Label
var confirm_error_label: Label
var confirm_primary_button: Button
var confirm_cancel_button: Button

func _ready() -> void:
	StoreState.ensure_store_themes_registered()
	_build_ui()
	if not O.theme_changed.is_connected(_on_theme_or_settings_changed):
		O.theme_changed.connect(_on_theme_or_settings_changed)
	if not O.settings_changed.is_connected(_on_theme_or_settings_changed):
		O.settings_changed.connect(_on_theme_or_settings_changed)
	O.apply_current_theme(self)
	_apply_safe_area()
	get_viewport().size_changed.connect(_apply_safe_area)

	if StoreState.get_items().is_empty():
		var fallback_balance := StoreState.get_balance() if GS.has_meta(StoreState.META_STORE_BALANCE) else StoreState.DEFAULT_GUEST_STARTING_SHARDS
		StoreState.build_offline_preview_catalog(fallback_balance)

	if auto_connect:
		_connect_profile_socket()
	else:
		_set_connection_status("OFFLINE PREVIEW CATALOG")

	refresh_ui()
	_apply_live_theme_accents()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_or_settings_changed):
		O.theme_changed.disconnect(_on_theme_or_settings_changed)
	if O.settings_changed.is_connected(_on_theme_or_settings_changed):
		O.settings_changed.disconnect(_on_theme_or_settings_changed)
	if is_instance_valid(_socket):
		_socket.close()
		_socket.queue_free()
		_socket = null

func _on_theme_or_settings_changed(_arg = null) -> void:
	O.apply_current_theme(self)
	_apply_live_theme_accents()
	_rebuild_preview_stage(_find_item(_selected_item_id))

func _apply_live_theme_accents() -> void:
	var pal := O.get_active_palette()
	var bal_badge := find_child("ShardBalanceBadge", true, false) as PanelContainer
	if is_instance_valid(bal_badge):
		var st := bal_badge.get_theme_stylebox("panel") as StyleBoxFlat
		if st != null:
			var dup := st.duplicate() as StyleBoxFlat
			dup.bg_color = pal.get("surface_elevated", Color("#181B20"))
			dup.border_color = pal.get("accent", Color("#C8A24B"))
			bal_badge.add_theme_stylebox_override("panel", dup)
	var title_lbl := find_child("StoreTitleLabel", true, false) as Label
	if is_instance_valid(title_lbl):
		title_lbl.add_theme_color_override("font_color", pal.get("text_primary", Color("#F0E6CE")))
	var sub_lbl := find_child("StoreSubtitleLabel", true, false) as Label
	if is_instance_valid(sub_lbl):
		sub_lbl.add_theme_color_override("font_color", pal.get("accent", Color("#C8A24B")))

func _connect_profile_socket() -> void:
	_set_connection_status("CONNECTING TO STORE...")
	_socket = RankedProfileSocket.new()
	add_child(_socket)
	_socket.got_login_response.connect(_on_socket_authenticated)
	_socket.store_catalog_received.connect(_on_catalog_received)
	_socket.purchase_result_received.connect(_on_purchase_result_received)
	_socket.equip_cosmetic_received.connect(_on_equip_cosmetic_received)
	_socket.connection_failed.connect(_on_socket_failed)
	_socket.connect_to_server()

func _on_socket_authenticated() -> void:
	_set_connection_status("SYNCING CATALOG...")
	if is_instance_valid(_socket):
		_socket.get_store_catalog()

func _on_catalog_received(_catalog: Dictionary) -> void:
	_set_connection_status("LIVE CATALOG  ·  %d COSMETICS" % StoreState.get_items().size())
	refresh_ui()

func _on_socket_failed(reason: String) -> void:
	_set_connection_status("OFFLINE PREVIEW  ·  " + reason)
	refresh_ui()

func _set_connection_status(text: String) -> void:
	if is_instance_valid(connection_label):
		connection_label.text = text

func _apply_safe_area() -> void:
	if not is_instance_valid(root_margin):
		return
	var safe := TouchInput.get_safe_insets(get_viewport())
	root_margin.add_theme_constant_override("margin_left", int(roundf(36.0 + float(safe["left"]))))
	root_margin.add_theme_constant_override("margin_right", int(roundf(36.0 + float(safe["right"]))))
	root_margin.add_theme_constant_override("margin_top", int(roundf(24.0 + float(safe["top"]))))
	root_margin.add_theme_constant_override("margin_bottom", int(roundf(24.0 + float(safe["bottom"]))))

func _build_ui() -> void:
	root_margin = MarginContainer.new()
	root_margin.name = "StoreMargin"
	root_margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(root_margin)

	var outer := VBoxContainer.new()
	outer.name = "StoreRootVBox"
	outer.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	outer.size_flags_vertical = Control.SIZE_EXPAND_FILL
	outer.add_theme_constant_override("separation", 16)
	root_margin.add_child(outer)

	# ── Header Bar ──
	var header := HBoxContainer.new()
	header.name = "StoreHeader"
	header.add_theme_constant_override("separation", 18)
	outer.add_child(header)

	back_button = Button.new()
	back_button.name = "BackButton"
	back_button.text = "BACK"
	back_button.icon = ICON_BACK
	back_button.expand_icon = true
	back_button.custom_minimum_size = Vector2(138, 48)
	back_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	back_button.add_theme_font_override("font", NAV_FONT)
	back_button.add_theme_font_size_override("font_size", 18)
	back_button.pressed.connect(_on_back_pressed)
	header.add_child(back_button)

	var title_box := VBoxContainer.new()
	title_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_box.add_theme_constant_override("separation", 2)
	header.add_child(title_box)

	var title_lbl := Label.new()
	title_lbl.name = "StoreTitleLabel"
	title_lbl.text = "COSMETICS STORE"
	title_lbl.add_theme_font_override("font", HEADING_FONT)
	title_lbl.add_theme_font_size_override("font_size", 32)
	title_lbl.add_theme_color_override("font_color", Color("#F0E6CE"))
	title_box.add_child(title_lbl)

	var subtitle_lbl := Label.new()
	subtitle_lbl.name = "StoreSubtitleLabel"
	subtitle_lbl.text = "STRICTLY COSMETIC  ·  ALL GAMEPLAY CARDS FREE FROM DAY ONE  ·  DIRECT PRICING ONLY"
	subtitle_lbl.add_theme_font_override("font", NAV_FONT)
	subtitle_lbl.add_theme_font_size_override("font_size", 14)
	subtitle_lbl.add_theme_color_override("font_color", Color("#C8A24B"))
	title_box.add_child(subtitle_lbl)

	var balance_panel := PanelContainer.new()
	balance_panel.name = "ShardBalanceBadge"
	balance_panel.custom_minimum_size = Vector2(248, 52)
	var bal_style := StyleBoxFlat.new()
	bal_style.bg_color = Color("#181B20")
	bal_style.border_color = Color("#C8A24B")
	bal_style.set_border_width_all(2)
	bal_style.set_corner_radius_all(6)
	bal_style.content_margin_left = 18
	bal_style.content_margin_right = 18
	bal_style.content_margin_top = 8
	bal_style.content_margin_bottom = 8
	balance_panel.add_theme_stylebox_override("panel", bal_style)
	header.add_child(balance_panel)

	var bal_row := HBoxContainer.new()
	bal_row.alignment = BoxContainer.ALIGNMENT_CENTER
	bal_row.add_theme_constant_override("separation", 10)
	balance_panel.add_child(bal_row)

	var shard_gem := ColorRect.new()
	shard_gem.custom_minimum_size = Vector2(12, 12)
	shard_gem.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	shard_gem.color = Color("#E6BC5A")
	bal_row.add_child(shard_gem)

	balance_label = Label.new()
	balance_label.name = "ShardBalanceLabel"
	balance_label.text = "0 OMEN SHARDS"
	balance_label.add_theme_font_override("font", NAV_FONT)
	balance_label.add_theme_font_size_override("font_size", 20)
	balance_label.add_theme_color_override("font_color", Color("#F5E2AC"))
	balance_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	bal_row.add_child(balance_label)

	# ── Category Tabs Row ──
	var tab_row := HBoxContainer.new()
	tab_row.name = "CategoryTabsRow"
	tab_row.add_theme_constant_override("separation", 10)
	outer.add_child(tab_row)

	var tab_specs := [
		[TAB_FEATURED, "FEATURED"],
		[TAB_CARD_VARIANTS, "CARD VARIANTS"],
		[TAB_THEMES, "THEMES & BACKS"],
		[TAB_EMOTES, "EMOTES"],
	]
	for spec in tab_specs:
		var tkey: String = spec[0]
		var tlabel: String = spec[1]
		var btn := Button.new()
		btn.name = "Tab_" + tkey
		btn.text = tlabel
		btn.custom_minimum_size = Vector2(174, 46)
		btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		btn.add_theme_font_override("font", NAV_FONT)
		btn.add_theme_font_size_override("font_size", 18)
		btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			select_tab(tkey)
		)
		tab_row.add_child(btn)
		tab_buttons[tkey] = btn

	var tab_spacer := Control.new()
	tab_spacer.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	tab_row.add_child(tab_spacer)

	connection_label = Label.new()
	connection_label.name = "ConnectionStatusLabel"
	connection_label.text = "COSMETICS CATALOG"
	connection_label.add_theme_font_override("font", NAV_FONT)
	connection_label.add_theme_font_size_override("font_size", 15)
	connection_label.add_theme_color_override("font_color", Color("#9EA7AE"))
	connection_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	tab_row.add_child(connection_label)

	# ── Main Split Area ──
	var split := HBoxContainer.new()
	split.name = "StoreSplit"
	split.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	split.size_flags_vertical = Control.SIZE_EXPAND_FILL
	split.add_theme_constant_override("separation", 22)
	outer.add_child(split)

	# Left Catalog Grid Panel
	var catalog_panel := PanelContainer.new()
	catalog_panel.name = "CatalogGridPanel"
	catalog_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	catalog_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	catalog_panel.size_flags_stretch_ratio = 1.62
	catalog_panel.add_theme_stylebox_override("panel", ELEVATED_STYLE)
	split.add_child(catalog_panel)

	var grid_margin := MarginContainer.new()
	grid_margin.add_theme_constant_override("margin_left", 16)
	grid_margin.add_theme_constant_override("margin_right", 16)
	grid_margin.add_theme_constant_override("margin_top", 16)
	grid_margin.add_theme_constant_override("margin_bottom", 16)
	catalog_panel.add_child(grid_margin)

	var scroll := ScrollContainer.new()
	scroll.name = "CatalogScroll"
	scroll.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	grid_margin.add_child(scroll)

	item_grid = GridContainer.new()
	item_grid.name = "CatalogGrid"
	item_grid.columns = 3
	item_grid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	item_grid.add_theme_constant_override("h_separation", 14)
	item_grid.add_theme_constant_override("v_separation", 14)
	scroll.add_child(item_grid)

	# Right Live Preview Inspector Panel
	var inspector_panel := PanelContainer.new()
	inspector_panel.name = "PreviewInspectorPanel"
	inspector_panel.custom_minimum_size = Vector2(540, 0)
	inspector_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	inspector_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	inspector_panel.size_flags_stretch_ratio = 1.0
	inspector_panel.add_theme_stylebox_override("panel", ELEVATED_STYLE)
	split.add_child(inspector_panel)

	var insp_margin := MarginContainer.new()
	insp_margin.add_theme_constant_override("margin_left", 24)
	insp_margin.add_theme_constant_override("margin_right", 24)
	insp_margin.add_theme_constant_override("margin_top", 20)
	insp_margin.add_theme_constant_override("margin_bottom", 20)
	inspector_panel.add_child(insp_margin)

	var insp_vbox := VBoxContainer.new()
	insp_vbox.name = "InspectorVBox"
	insp_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	insp_vbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
	insp_vbox.add_theme_constant_override("separation", 12)
	insp_margin.add_child(insp_vbox)

	preview_eyebrow_label = Label.new()
	preview_eyebrow_label.name = "PreviewEyebrow"
	preview_eyebrow_label.text = "CARD ALT ART  ·  AEGIS"
	preview_eyebrow_label.add_theme_font_override("font", NAV_FONT)
	preview_eyebrow_label.add_theme_font_size_override("font_size", 14)
	preview_eyebrow_label.add_theme_color_override("font_color", Color("#D8B15A"))
	insp_vbox.add_child(preview_eyebrow_label)

	preview_title_label = Label.new()
	preview_title_label.name = "PreviewTitle"
	preview_title_label.text = "Select a Cosmetic"
	preview_title_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	preview_title_label.add_theme_font_override("font", HEADING_FONT)
	preview_title_label.add_theme_font_size_override("font_size", 26)
	preview_title_label.add_theme_color_override("font_color", Color("#F3EFE4"))
	insp_vbox.add_child(preview_title_label)

	var insp_div := HSeparator.new()
	insp_div.custom_minimum_size = Vector2(0, 8)
	insp_div.add_theme_stylebox_override("separator", DIVIDER_STYLE)
	insp_vbox.add_child(insp_div)

	# Live Preview Stage
	var stage_panel := PanelContainer.new()
	stage_panel.name = "LivePreviewStage"
	stage_panel.custom_minimum_size = Vector2(0, 412)
	stage_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	stage_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	var stage_style := StyleBoxFlat.new()
	stage_style.bg_color = Color("#0D1014")
	stage_style.border_color = Color("#3D454D")
	stage_style.set_border_width_all(1)
	stage_style.set_corner_radius_all(6)
	stage_style.content_margin_left = 12
	stage_style.content_margin_right = 12
	stage_style.content_margin_top = 12
	stage_style.content_margin_bottom = 12
	stage_panel.add_theme_stylebox_override("panel", stage_style)
	insp_vbox.add_child(stage_panel)

	var stage_inner := VBoxContainer.new()
	stage_inner.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	stage_inner.size_flags_vertical = Control.SIZE_EXPAND_FILL
	stage_inner.add_theme_constant_override("separation", 6)
	stage_panel.add_child(stage_inner)

	preview_stage_host = CenterContainer.new()
	preview_stage_host.name = "PreviewStageHost"
	preview_stage_host.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	preview_stage_host.size_flags_vertical = Control.SIZE_EXPAND_FILL
	stage_inner.add_child(preview_stage_host)

	preview_caption_label = Label.new()
	preview_caption_label.name = "PreviewCaption"
	preview_caption_label.text = "LIVE PREVIEW"
	preview_caption_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	preview_caption_label.add_theme_font_override("font", NAV_FONT)
	preview_caption_label.add_theme_font_size_override("font_size", 14)
	preview_caption_label.add_theme_color_override("font_color", Color("#9EB4C4"))
	stage_inner.add_child(preview_caption_label)

	preview_desc_label = Label.new()
	preview_desc_label.name = "PreviewDescription"
	preview_desc_label.text = ""
	preview_desc_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	preview_desc_label.custom_minimum_size = Vector2(0, 56)
	preview_desc_label.add_theme_font_size_override("font_size", 15)
	preview_desc_label.add_theme_color_override("font_color", Color("#D2D0C8"))
	insp_vbox.add_child(preview_desc_label)

	var pledge_lbl := Label.new()
	pledge_lbl.name = "CosmeticOnlyPledge"
	pledge_lbl.text = "COSMETIC ONLY  ·  NO GAMEPLAY ADVANTAGE  ·  NO RANDOMIZED PACKS"
	pledge_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	pledge_lbl.add_theme_font_override("font", NAV_FONT)
	pledge_lbl.add_theme_font_size_override("font_size", 13)
	pledge_lbl.add_theme_color_override("font_color", Color("#8EA39B"))
	insp_vbox.add_child(pledge_lbl)

	feedback_panel = PanelContainer.new()
	feedback_panel.name = "FeedbackBanner"
	feedback_panel.visible = false
	var fb_style := StyleBoxFlat.new()
	fb_style.bg_color = Color("#1B2420")
	fb_style.border_color = Color("#5CA880")
	fb_style.set_border_width_all(1)
	fb_style.set_corner_radius_all(4)
	fb_style.content_margin_left = 12
	fb_style.content_margin_right = 12
	fb_style.content_margin_top = 8
	fb_style.content_margin_bottom = 8
	feedback_panel.add_theme_stylebox_override("panel", fb_style)
	insp_vbox.add_child(feedback_panel)

	feedback_label = Label.new()
	feedback_label.name = "FeedbackLabel"
	feedback_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	feedback_label.add_theme_font_size_override("font_size", 14)
	feedback_label.add_theme_color_override("font_color", Color("#E6F4EC"))
	feedback_panel.add_child(feedback_label)

	primary_action_button = Button.new()
	primary_action_button.name = "PrimaryActionButton"
	primary_action_button.text = "PURCHASE"
	primary_action_button.custom_minimum_size = Vector2(0, 52)
	primary_action_button.theme_type_variation = &"PrimaryButton"
	primary_action_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	primary_action_button.add_theme_font_override("font", NAV_FONT)
	primary_action_button.add_theme_font_size_override("font_size", 21)
	primary_action_button.pressed.connect(_on_primary_action_pressed)
	insp_vbox.add_child(primary_action_button)

	_build_confirm_modal()

func _build_confirm_modal() -> void:
	confirm_overlay = Control.new()
	confirm_overlay.name = "PurchaseConfirmOverlay"
	confirm_overlay.visible = false
	confirm_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	confirm_overlay.mouse_filter = Control.MOUSE_FILTER_STOP
	add_child(confirm_overlay)

	confirm_dimmer = ColorRect.new()
	confirm_dimmer.name = "ConfirmDimmer"
	confirm_dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	confirm_dimmer.color = Color(0.02, 0.024, 0.03, 0.84)
	confirm_overlay.add_child(confirm_dimmer)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	confirm_overlay.add_child(center)

	confirm_panel = PanelContainer.new()
	confirm_panel.name = "PurchaseConfirmPanel"
	confirm_panel.custom_minimum_size = Vector2(540, 0)
	confirm_panel.add_theme_stylebox_override("panel", MODAL_STYLE)
	center.add_child(confirm_panel)

	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_left", 28)
	m.add_theme_constant_override("margin_right", 28)
	m.add_theme_constant_override("margin_top", 24)
	m.add_theme_constant_override("margin_bottom", 24)
	confirm_panel.add_child(m)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 14)
	m.add_child(vbox)

	confirm_title_label = Label.new()
	confirm_title_label.name = "ConfirmTitle"
	confirm_title_label.text = "CONFIRM COSMETIC PURCHASE"
	confirm_title_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	confirm_title_label.add_theme_font_override("font", HEADING_FONT)
	confirm_title_label.add_theme_font_size_override("font_size", 28)
	confirm_title_label.add_theme_color_override("font_color", Color("#F0E2BE"))
	vbox.add_child(confirm_title_label)

	var div := HSeparator.new()
	div.custom_minimum_size = Vector2(0, 8)
	div.add_theme_stylebox_override("separator", DIVIDER_STYLE)
	vbox.add_child(div)

	confirm_item_label = Label.new()
	confirm_item_label.name = "ConfirmItemLabel"
	confirm_item_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	confirm_item_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	confirm_item_label.add_theme_font_override("font", NAV_FONT)
	confirm_item_label.add_theme_font_size_override("font_size", 22)
	confirm_item_label.add_theme_color_override("font_color", Color("#FFFFFF"))
	vbox.add_child(confirm_item_label)

	var summary_box := PanelContainer.new()
	var sum_style := StyleBoxFlat.new()
	sum_style.bg_color = Color("#101419")
	sum_style.border_color = Color("#4D565F")
	sum_style.set_border_width_all(1)
	sum_style.set_corner_radius_all(4)
	sum_style.content_margin_left = 18
	sum_style.content_margin_right = 18
	sum_style.content_margin_top = 14
	sum_style.content_margin_bottom = 14
	summary_box.add_theme_stylebox_override("panel", sum_style)
	vbox.add_child(summary_box)

	var sum_v := VBoxContainer.new()
	sum_v.add_theme_constant_override("separation", 8)
	summary_box.add_child(sum_v)

	confirm_price_label = Label.new()
	confirm_price_label.name = "ConfirmPriceLabel"
	confirm_price_label.add_theme_font_override("font", NAV_FONT)
	confirm_price_label.add_theme_font_size_override("font_size", 18)
	confirm_price_label.add_theme_color_override("font_color", Color("#E8C46A"))
	sum_v.add_child(confirm_price_label)

	confirm_balance_label = Label.new()
	confirm_balance_label.name = "ConfirmBalanceLabel"
	confirm_balance_label.add_theme_font_size_override("font_size", 16)
	confirm_balance_label.add_theme_color_override("font_color", Color("#D0CFC8"))
	sum_v.add_child(confirm_balance_label)

	confirm_after_label = Label.new()
	confirm_after_label.name = "ConfirmAfterLabel"
	confirm_after_label.add_theme_font_override("font", NAV_FONT)
	confirm_after_label.add_theme_font_size_override("font_size", 18)
	confirm_after_label.add_theme_color_override("font_color", Color("#8AD4A4"))
	sum_v.add_child(confirm_after_label)

	confirm_error_label = Label.new()
	confirm_error_label.name = "ConfirmErrorLabel"
	confirm_error_label.visible = false
	confirm_error_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	confirm_error_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	confirm_error_label.add_theme_font_size_override("font_size", 15)
	confirm_error_label.add_theme_color_override("font_color", Color("#F08A7C"))
	vbox.add_child(confirm_error_label)

	var btn_row := HBoxContainer.new()
	btn_row.add_theme_constant_override("separation", 12)
	vbox.add_child(btn_row)

	confirm_cancel_button = Button.new()
	confirm_cancel_button.name = "ConfirmCancelButton"
	confirm_cancel_button.text = "CANCEL"
	confirm_cancel_button.custom_minimum_size = Vector2(0, 48)
	confirm_cancel_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	confirm_cancel_button.theme_type_variation = &"GhostButton"
	confirm_cancel_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	confirm_cancel_button.add_theme_font_override("font", NAV_FONT)
	confirm_cancel_button.add_theme_font_size_override("font_size", 18)
	confirm_cancel_button.pressed.connect(close_confirm_modal)
	btn_row.add_child(confirm_cancel_button)

	confirm_primary_button = Button.new()
	confirm_primary_button.name = "ConfirmPrimaryButton"
	confirm_primary_button.text = "CONFIRM PURCHASE"
	confirm_primary_button.icon = ICON_CONFIRM
	confirm_primary_button.expand_icon = true
	confirm_primary_button.custom_minimum_size = Vector2(0, 48)
	confirm_primary_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	confirm_primary_button.theme_type_variation = &"PrimaryButton"
	confirm_primary_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	confirm_primary_button.add_theme_font_override("font", NAV_FONT)
	confirm_primary_button.add_theme_font_size_override("font_size", 18)
	confirm_primary_button.pressed.connect(_on_confirm_primary_pressed)
	btn_row.add_child(confirm_primary_button)

func select_tab(tab_key: String) -> void:
	_active_tab = tab_key
	var filtered := get_items_for_tab(tab_key)
	var still_present := false
	for it in filtered:
		if str(it.get("item_id", "")) == _selected_item_id:
			still_present = true
			break
	if not still_present and not filtered.is_empty():
		_selected_item_id = str(filtered[0].get("item_id", ""))
	refresh_ui()

func select_item(item_id: String) -> void:
	_selected_item_id = item_id
	_clear_feedback()
	_refresh_tile_highlights()
	_refresh_inspector()

func get_items_for_tab(tab_key: String) -> Array:
	var out: Array = []
	for raw in StoreState.get_items():
		if not (raw is Dictionary):
			continue
		var cat := str(raw.get("category", ""))
		match tab_key:
			TAB_FEATURED:
				if bool(raw.get("featured", false)):
					out.append(raw)
			TAB_CARD_VARIANTS:
				if cat == StoreState.CAT_CARD_VARIANT or cat == StoreState.CAT_FOIL_STYLE:
					out.append(raw)
			TAB_THEMES:
				if cat == StoreState.CAT_THEME or cat == StoreState.CAT_CARD_BACK:
					out.append(raw)
			TAB_EMOTES:
				if cat == StoreState.CAT_EMOTE:
					out.append(raw)
	return out

func _find_item(item_id: String) -> Dictionary:
	for raw in StoreState.get_items():
		if raw is Dictionary and str(raw.get("item_id", "")) == item_id:
			return raw
	return {}

func refresh_ui() -> void:
	var bal := StoreState.get_balance()
	var cname := StoreState.get_currency_name().to_upper()
	if is_instance_valid(balance_label):
		balance_label.text = "%s %s" % [_format_number(bal), cname]
	for tkey in tab_buttons.keys():
		var btn: Button = tab_buttons[tkey]
		if is_instance_valid(btn):
			btn.theme_type_variation = &"PrimaryButton" if tkey == _active_tab else &"GhostButton"
	var filtered := get_items_for_tab(_active_tab)
	if _selected_item_id.is_empty() and not filtered.is_empty():
		_selected_item_id = str(filtered[0].get("item_id", ""))
	_rebuild_catalog_grid(filtered)
	_refresh_inspector()

func _rebuild_catalog_grid(items: Array) -> void:
	tile_nodes.clear()
	for child in item_grid.get_children():
		item_grid.remove_child(child)
		child.queue_free()
	var balance := StoreState.get_balance()
	for raw in items:
		var item: Dictionary = raw
		var iid := str(item.get("item_id", ""))
		var tile := _build_catalog_tile(item, balance)
		item_grid.add_child(tile)
		tile_nodes[iid] = tile
	_refresh_tile_highlights()

func _build_catalog_tile(item: Dictionary, balance: int) -> PanelContainer:
	var iid := str(item.get("item_id", ""))
	var accent := Color(str(item.get("accent_hex", "#C8A24B")))
	var owned := bool(item.get("owned", false)) or StoreState.is_owned(iid)
	var equipped := bool(item.get("equipped", false))
	var price := int(item.get("shard_price", 0))

	var tile := PanelContainer.new()
	tile.name = "Tile_" + iid
	tile.custom_minimum_size = Vector2(0, 224)
	tile.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	tile.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	tile.set_meta("accent_color", accent)
	tile.gui_input.connect(func(ev: InputEvent):
		if ev is InputEventMouseButton and ev.pressed and ev.button_index == MOUSE_BUTTON_LEFT:
			SFX.play(&"ui_confirm")
			select_item(iid)
	)

	var vbox := VBoxContainer.new()
	vbox.mouse_filter = Control.MOUSE_FILTER_IGNORE
	vbox.add_theme_constant_override("separation", 8)
	tile.add_child(vbox)

	var top_bar := ColorRect.new()
	top_bar.custom_minimum_size = Vector2(0, 4)
	top_bar.color = accent
	top_bar.mouse_filter = Control.MOUSE_FILTER_IGNORE
	vbox.add_child(top_bar)

	var thumb := _build_tile_thumbnail(item, accent)
	vbox.add_child(thumb)

	var name_lbl := Label.new()
	name_lbl.text = str(item.get("display_name", iid))
	name_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	name_lbl.max_lines_visible = 2
	name_lbl.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	name_lbl.custom_minimum_size = Vector2(0, 42)
	name_lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
	name_lbl.add_theme_font_override("font", NAV_FONT)
	name_lbl.add_theme_font_size_override("font_size", 16)
	name_lbl.add_theme_color_override("font_color", Color("#F0ECE1"))
	vbox.add_child(name_lbl)

	var foot := HBoxContainer.new()
	foot.mouse_filter = Control.MOUSE_FILTER_IGNORE
	foot.add_theme_constant_override("separation", 6)
	vbox.add_child(foot)

	var cat_lbl := Label.new()
	cat_lbl.text = StoreState.category_display_name(str(item.get("category", "")))
	cat_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	cat_lbl.mouse_filter = Control.MOUSE_FILTER_IGNORE
	cat_lbl.add_theme_font_override("font", NAV_FONT)
	cat_lbl.add_theme_font_size_override("font_size", 12)
	cat_lbl.add_theme_color_override("font_color", Color("#9CA4AC"))
	foot.add_child(cat_lbl)

	var badge := Label.new()
	badge.name = "TileStatusBadge"
	badge.mouse_filter = Control.MOUSE_FILTER_IGNORE
	badge.add_theme_font_override("font", NAV_FONT)
	badge.add_theme_font_size_override("font_size", 14)
	if equipped:
		badge.text = "EQUIPPED"
		badge.add_theme_color_override("font_color", Color("#F5D376"))
	elif owned:
		badge.text = "OWNED"
		badge.add_theme_color_override("font_color", Color("#7BD4A4"))
	elif bool(item.get("starter_free", false)):
		badge.text = "FREE"
		badge.add_theme_color_override("font_color", Color("#7BD4A4"))
	else:
		badge.text = "%d SHARDS" % price
		badge.add_theme_color_override("font_color", Color("#E8C46A") if balance >= price else Color("#C87C72"))
	foot.add_child(badge)

	return tile

func _build_tile_thumbnail(item: Dictionary, accent: Color) -> PanelContainer:
	var box := PanelContainer.new()
	box.custom_minimum_size = Vector2(0, 108)
	box.clip_contents = true
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var st := StyleBoxFlat.new()
	st.bg_color = Color("#0D1014")
	st.border_color = Color(accent.r, accent.g, accent.b, 0.35)
	st.set_border_width_all(1)
	st.set_corner_radius_all(4)
	st.content_margin_left = 4
	st.content_margin_right = 4
	st.content_margin_top = 4
	st.content_margin_bottom = 4
	box.add_theme_stylebox_override("panel", st)

	var cat := str(item.get("category", ""))
	if cat == StoreState.CAT_CARD_VARIANT or cat == StoreState.CAT_FOIL_STYLE:
		var art_tex: Texture2D = CS.get_card_image("base", str(item.get("preview_asset", "")), str(item.get("variant_id", "")))
		var tr := TextureRect.new()
		tr.mouse_filter = Control.MOUSE_FILTER_IGNORE
		tr.texture = art_tex
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		tr.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tr.size_flags_vertical = Control.SIZE_EXPAND_FILL
		box.add_child(tr)
	elif cat == StoreState.CAT_THEME:
		var pal := StoreState.get_preview_palette(str(item.get("target_id", "")))
		var hbox := HBoxContainer.new()
		hbox.mouse_filter = Control.MOUSE_FILTER_IGNORE
		hbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		hbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
		hbox.add_theme_constant_override("separation", 4)
		for col_key in ["surface_bg", "surface_elevated", "accent", "text_primary"]:
			var sw := ColorRect.new()
			sw.mouse_filter = Control.MOUSE_FILTER_IGNORE
			sw.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			sw.size_flags_vertical = Control.SIZE_EXPAND_FILL
			sw.color = pal.get(col_key, accent)
			hbox.add_child(sw)
		box.add_child(hbox)
	elif cat == StoreState.CAT_CARD_BACK:
		var spec := ThemeManager.get_card_back_spec(O.theme_id, str(item.get("target_id", "obsidian_gold")))
		var tr := TextureRect.new()
		tr.mouse_filter = Control.MOUSE_FILTER_IGNORE
		tr.texture = CARD_BACK_TEX
		tr.modulate = spec.get("modulate", Color.WHITE)
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		tr.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tr.size_flags_vertical = Control.SIZE_EXPAND_FILL
		box.add_child(tr)
	elif cat == StoreState.CAT_EMOTE:
		var tex := _load_emote_texture(str(item.get("preview_asset", "")))
		var tr := TextureRect.new()
		tr.mouse_filter = Control.MOUSE_FILTER_IGNORE
		tr.texture = tex
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		tr.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tr.size_flags_vertical = Control.SIZE_EXPAND_FILL
		box.add_child(tr)
	return box

func _refresh_tile_highlights() -> void:
	for iid in tile_nodes.keys():
		var tile: PanelContainer = tile_nodes[iid]
		if not is_instance_valid(tile):
			continue
		var selected: bool = (str(iid) == _selected_item_id)
		var accent: Color = tile.get_meta("accent_color", Color("#C8A24B"))
		var sb := StyleBoxFlat.new()
		sb.bg_color = Color("#1F252C") if selected else Color("#15191E")
		sb.border_color = accent if selected else Color("#343C44")
		sb.set_border_width_all(2 if selected else 1)
		sb.set_corner_radius_all(6)
		sb.content_margin_left = 10
		sb.content_margin_right = 10
		sb.content_margin_top = 8
		sb.content_margin_bottom = 10
		tile.add_theme_stylebox_override("panel", sb)

func _refresh_inspector() -> void:
	var item := _find_item(_selected_item_id)
	if item.is_empty():
		preview_title_label.text = "No Cosmetic Selected"
		preview_desc_label.text = ""
		primary_action_button.disabled = true
		return
	var iid := str(item.get("item_id", ""))
	var cat := str(item.get("category", ""))
	var owned := bool(item.get("owned", false)) or StoreState.is_owned(iid)
	var equipped := bool(item.get("equipped", false))
	var price := int(item.get("shard_price", 0))

	preview_eyebrow_label.text = "%s  ·  %s" % [StoreState.category_display_name(cat), str(item.get("faction", "NEUTRAL"))]
	preview_title_label.text = str(item.get("display_name", iid))
	preview_desc_label.text = str(item.get("description", ""))
	_rebuild_preview_stage(item)

	if equipped:
		primary_action_button.text = "EQUIPPED"
		primary_action_button.disabled = true
	elif owned:
		primary_action_button.text = "EQUIP NOW"
		primary_action_button.disabled = false
	else:
		primary_action_button.text = "PURCHASE  ·  %d SHARDS" % price
		primary_action_button.disabled = false

func _rebuild_preview_stage(item: Dictionary) -> void:
	if not is_instance_valid(preview_stage_host):
		return
	for child in preview_stage_host.get_children():
		preview_stage_host.remove_child(child)
		child.queue_free()
	if item.is_empty():
		return

	var cat := str(item.get("category", ""))
	var accent := Color(str(item.get("accent_hex", "#C8A24B")))

	if cat == StoreState.CAT_CARD_VARIANT or cat == StoreState.CAT_FOIL_STYLE:
		var target_card := str(item.get("target_id", "base.OptimalPrimo"))
		var art_id := str(item.get("variant_id", ""))
		var foil := int(item.get("foil_style", CardVariantCatalog.FOIL_STANDARD))
		var card_proto = _build_preview_card_proto(target_card, art_id, foil)
		var holder := Control.new()
		holder.custom_minimum_size = Vector2(256, 358)
		holder.mouse_filter = Control.MOUSE_FILTER_IGNORE
		preview_stage_host.add_child(holder)

		var cv = GS.CardScene.instantiate()
		holder.add_child(cv)
		cv.setup(card_proto, false)
		cv.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		cv.position = Vector2.ZERO
		cv.custom_minimum_size = Vector2(256, 358)
		cv.size = Vector2(256, 358)
		var internal := cv.find_child("InternalContainer", true, false)
		if internal != null:
			internal.display = true
		if foil != CardVariantCatalog.FOIL_STANDARD:
			var rm_tag := "STATIC CATCHLIGHT (REDUCED MOTION)" if MotionTokens.is_reduced_motion() else "LIVE WEBGL FOIL SHADER"
			preview_caption_label.text = "%s  ·  %s" % [CardVariantCatalog.foil_label(foil).to_upper(), rm_tag]
		else:
			preview_caption_label.text = "FLAGSHIP COLLECTOR ALT ART  ·  IDENTICAL GAMEPLAY RULES"

	elif cat == StoreState.CAT_THEME:
		var tid := str(item.get("target_id", ThemeManager.DEFAULT_THEME_ID))
		var pal := StoreState.get_preview_palette(tid)
		var ratio := ThemeManager.contrast_ratio(pal["text_primary"], pal["surface_bg"])
		var wcag := "WCAG AAA" if ratio >= 7.0 else "WCAG AA"
		var mock := PanelContainer.new()
		mock.custom_minimum_size = Vector2(440, 320)
		var msb := StyleBoxFlat.new()
		msb.bg_color = pal["surface_bg"]
		msb.border_color = pal["accent"]
		msb.set_border_width_all(2)
		msb.set_corner_radius_all(8)
		msb.content_margin_left = 20
		msb.content_margin_right = 20
		msb.content_margin_top = 18
		msb.content_margin_bottom = 18
		mock.add_theme_stylebox_override("panel", msb)
		preview_stage_host.add_child(mock)

		var mv := VBoxContainer.new()
		mv.add_theme_constant_override("separation", 12)
		mock.add_child(mv)

		var mtitle := Label.new()
		mtitle.text = str(pal.get("name", tid)).to_upper()
		mtitle.add_theme_font_override("font", HEADING_FONT)
		mtitle.add_theme_font_size_override("font_size", 24)
		mtitle.add_theme_color_override("font_color", pal["text_primary"])
		mv.add_child(mtitle)

		var msub := Label.new()
		msub.text = str(pal.get("subtitle", ""))
		msub.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		msub.add_theme_font_size_override("font_size", 14)
		msub.add_theme_color_override("font_color", pal["text_secondary"])
		mv.add_child(msub)

		var elev := PanelContainer.new()
		var esb := StyleBoxFlat.new()
		esb.bg_color = pal["surface_elevated"]
		esb.border_color = pal["border"]
		esb.set_border_width_all(1)
		esb.set_corner_radius_all(5)
		esb.content_margin_left = 14
		esb.content_margin_right = 14
		esb.content_margin_top = 12
		esb.content_margin_bottom = 12
		elev.add_theme_stylebox_override("panel", esb)
		mv.add_child(elev)

		var swatches := HBoxContainer.new()
		swatches.add_theme_constant_override("separation", 10)
		elev.add_child(swatches)
		for pair in [
			["SURFACE", pal["surface_bg"]],
			["ELEVATED", pal["surface_elevated"]],
			["ACCENT", pal["accent"]],
			["BORDER", pal["border"]],
			["TEXT", pal["text_primary"]],
		]:
			var col_v := VBoxContainer.new()
			col_v.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			col_v.add_theme_constant_override("separation", 4)
			var chip := ColorRect.new()
			chip.custom_minimum_size = Vector2(0, 48)
			chip.color = pair[1]
			col_v.add_child(chip)
			var cl := Label.new()
			cl.text = pair[0]
			cl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			cl.add_theme_font_override("font", NAV_FONT)
			cl.add_theme_font_size_override("font_size", 11)
			cl.add_theme_color_override("font_color", pal["text_secondary"])
			col_v.add_child(cl)
			swatches.add_child(col_v)

		var cta_mock := PanelContainer.new()
		var csb := StyleBoxFlat.new()
		csb.bg_color = (pal["surface_elevated"] as Color).lerp(pal["accent"], 0.18)
		csb.border_color = pal["accent"]
		csb.set_border_width_all(2)
		csb.set_corner_radius_all(4)
		csb.content_margin_top = 10
		csb.content_margin_bottom = 10
		cta_mock.add_theme_stylebox_override("panel", csb)
		mv.add_child(cta_mock)

		var cta_lbl := Label.new()
		cta_lbl.text = "SAMPLE PRIMARY ACTION BUTTON"
		cta_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		cta_lbl.add_theme_font_override("font", NAV_FONT)
		cta_lbl.add_theme_font_size_override("font_size", 16)
		cta_lbl.add_theme_color_override("font_color", pal["text_primary"])
		cta_mock.add_child(cta_lbl)

		preview_caption_label.text = "LIVE PALETTE PREVIEW  ·  %.1f:1 CONTRAST (%s)" % [ratio, wcag]

	elif cat == StoreState.CAT_CARD_BACK:
		var cid := str(item.get("target_id", "obsidian_gold"))
		var spec := ThemeManager.get_card_back_spec(O.theme_id, cid)
		var frame := PanelContainer.new()
		frame.custom_minimum_size = Vector2(246, 344)
		var fsb := StyleBoxFlat.new()
		fsb.bg_color = Color("#11151A")
		fsb.border_color = spec.get("border", accent)
		fsb.set_border_width_all(3)
		fsb.set_corner_radius_all(10)
		fsb.content_margin_left = 8
		fsb.content_margin_right = 8
		fsb.content_margin_top = 8
		fsb.content_margin_bottom = 8
		frame.add_theme_stylebox_override("panel", fsb)
		preview_stage_host.add_child(frame)

		var tr := TextureRect.new()
		tr.texture = CARD_BACK_TEX
		tr.modulate = spec.get("modulate", Color.WHITE)
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		tr.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tr.size_flags_vertical = Control.SIZE_EXPAND_FILL
		frame.add_child(tr)
		preview_caption_label.text = "CARD BACK PREVIEW  ·  DECK & HIDDEN HAND FINISH"

	elif cat == StoreState.CAT_EMOTE:
		var med := PanelContainer.new()
		med.custom_minimum_size = Vector2(280, 280)
		var msb := StyleBoxFlat.new()
		msb.bg_color = Color("#171C22")
		msb.border_color = accent
		msb.set_border_width_all(4)
		msb.set_corner_radius_all(140)
		msb.content_margin_left = 34
		msb.content_margin_right = 34
		msb.content_margin_top = 34
		msb.content_margin_bottom = 34
		med.add_theme_stylebox_override("panel", msb)
		preview_stage_host.add_child(med)

		var tr := TextureRect.new()
		tr.texture = _load_emote_texture(str(item.get("preview_asset", "")))
		tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		tr.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tr.size_flags_vertical = Control.SIZE_EXPAND_FILL
		med.add_child(tr)
		preview_caption_label.text = "IN-MATCH STICKER EMOTE  ·  MUTE-RESPECTING & RATE-LIMITED"

func _build_preview_card_proto(canonical_id: String, art_id: String, foil_style: int):
	var meta: Dictionary = CARD_PREVIEW_METADATA.get(canonical_id, CARD_PREVIEW_METADATA["base.OptimalPrimo"])
	var c = GS.ServerMessages.CardP.new()
	c.set_id("store-preview-" + canonical_id)
	c.set_set("base")
	c.set_name(str(meta["name"]))
	c.set_description(str(meta["desc"]))
	c.set_art_variant_id(art_id)
	c.set_foil_style(foil_style)
	c.new_playable().set_cost(str(meta["cost"]))
	var kc = c.get_playable().add_knowledgeCost()
	kc.set_knowledge(int(meta["color"]))
	kc.set_count(2)
	c.add_types(str(meta["type"]))
	c.set_controller("player")
	if str(meta["type"]) == "Unit":
		var combat = c.new_damagable().new_combat()
		combat.set_attack(int(meta["atk"]))
		combat.set_health(int(meta["hp"]))
		combat.set_shield(int(meta["shield"]))
	return c

func _load_emote_texture(path: String) -> Texture2D:
	if path.is_empty():
		return null
	var tex := load(path) as Texture2D
	if tex == null and FileAccess.file_exists(path):
		var img := Image.load_from_file(ProjectSettings.globalize_path(path))
		if img != null and not img.is_empty():
			tex = ImageTexture.create_from_image(img)
	return tex

func _on_primary_action_pressed() -> void:
	var item := _find_item(_selected_item_id)
	if item.is_empty():
		return
	var iid := str(item.get("item_id", ""))
	var owned := bool(item.get("owned", false)) or StoreState.is_owned(iid)
	SFX.play(&"ui_confirm")
	if owned:
		equip_item(item)
	else:
		open_confirm_modal(item)

func open_confirm_modal(item: Dictionary) -> void:
	if item.is_empty():
		return
	var iid := str(item.get("item_id", ""))
	var price := int(item.get("shard_price", 0))
	var balance := StoreState.get_balance()
	var after := balance - price
	_modal_in_acquired_state = false
	_pending_purchase_item_id = iid
	_pending_idempotency_key = StoreState.generate_idempotency_key(iid)

	confirm_title_label.text = "CONFIRM COSMETIC PURCHASE"
	confirm_item_label.text = str(item.get("display_name", iid))
	confirm_price_label.text = "DIRECT PRICE:  %s OMEN SHARDS" % _format_number(price)
	confirm_balance_label.text = "CURRENT BALANCE:  %s OMEN SHARDS" % _format_number(balance)
	if after >= 0:
		confirm_after_label.text = "BALANCE AFTER PURCHASE:  %s OMEN SHARDS" % _format_number(after)
		confirm_after_label.add_theme_color_override("font_color", Color("#8AD4A4"))
		confirm_error_label.visible = false
		confirm_primary_button.disabled = false
	else:
		confirm_after_label.text = "SHORTFALL:  NEED %s MORE OMEN SHARDS" % _format_number(-after)
		confirm_after_label.add_theme_color_override("font_color", Color("#F08A7C"))
		confirm_error_label.text = "Earn Omen Shards by completing matches, ranked promotions, and Tournament Runs."
		confirm_error_label.visible = true
		confirm_primary_button.disabled = false

	confirm_primary_button.text = "CONFIRM PURCHASE"
	confirm_cancel_button.text = "CANCEL"
	confirm_overlay.visible = true
	MotionTokens.animate_modal_open(self, confirm_dimmer, confirm_panel, 0.16)

func close_confirm_modal() -> void:
	confirm_overlay.visible = false
	_modal_in_acquired_state = false
	_pending_purchase_item_id = ""
	_pending_idempotency_key = ""

func _on_confirm_primary_pressed() -> void:
	SFX.play(&"ui_confirm")
	if _modal_in_acquired_state:
		var acquired := _last_acquired_item
		close_confirm_modal()
		if not acquired.is_empty():
			equip_item(acquired)
		return

	var item := _find_item(_pending_purchase_item_id)
	if item.is_empty():
		close_confirm_modal()
		return
	var iid := str(item.get("item_id", ""))
	var price := int(item.get("shard_price", 0))
	var balance := StoreState.get_balance()

	if is_instance_valid(_socket) and auto_connect:
		confirm_primary_button.disabled = true
		confirm_primary_button.text = "PROCESSING..."
		var err = _socket.purchase_cosmetic(iid, _pending_idempotency_key, "omen_shards", "")
		if err != OK:
			confirm_primary_button.disabled = false
			confirm_primary_button.text = "CONFIRM PURCHASE"
			confirm_error_label.text = "Could not reach store service; please try again."
			confirm_error_label.visible = true
		return

	# Offline deterministic simulation (used by headless suites & visual captures).
	if balance < price:
		var msg := "Insufficient Omen Shards (%d / %d)." % [balance, price]
		confirm_error_label.text = msg
		confirm_error_label.visible = true
		_show_feedback(msg, true)
		return
	var result_proto = GS.ServerMessages.PurchaseResult.new()
	result_proto.set_status(GS.Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED)
	result_proto.set_currencyBalance(balance - price)
	result_proto.set_idempotentReplay(false)
	var rec = result_proto.new_receipt()
	rec.set_transactionId("offline_tx_" + iid)
	rec.set_idempotencyKey(_pending_idempotency_key)
	rec.set_itemId(iid)
	rec.set_providerId("omen_shards")
	rec.set_shardsCharged(price)
	rec.set_balanceAfter(balance - price)
	var ip = result_proto.new_item()
	ip.set_itemId(iid)
	ip.set_owned(true)
	result_proto.add_ownedItemIds(iid)
	_on_purchase_result_received(StoreState.apply_purchase_result(result_proto))

func _on_purchase_result_received(result: Dictionary) -> void:
	if bool(result.get("success", false)):
		var iid := str((result.get("item", {}) as Dictionary).get("item_id", _pending_purchase_item_id))
		var refreshed := _find_item(iid)
		_last_acquired_item = refreshed
		_modal_in_acquired_state = true
		refresh_ui()
		var receipt: Dictionary = result.get("receipt", {})
		var tx_id := str(receipt.get("transaction_id", ""))
		confirm_title_label.text = "COSMETIC ACQUIRED"
		confirm_item_label.text = str(refreshed.get("display_name", iid))
		confirm_price_label.text = "SHARDS SPENT:  %s OMEN SHARDS" % _format_number(int(receipt.get("shards_charged", 0)))
		confirm_balance_label.text = "NEW BALANCE:  %s OMEN SHARDS" % _format_number(StoreState.get_balance())
		confirm_after_label.text = "RECEIPT:  %s" % (tx_id if not tx_id.is_empty() else "CONFIRMED")
		confirm_after_label.add_theme_color_override("font_color", Color("#8AD4A4"))
		confirm_error_label.visible = false
		confirm_primary_button.disabled = false
		confirm_primary_button.text = "EQUIP IMMEDIATELY"
		confirm_cancel_button.text = "KEEP BROWSING"
		confirm_overlay.visible = true
		_show_feedback("Acquired %s! Click Equip to apply immediately." % str(refreshed.get("display_name", iid)), false)
	else:
		var err_msg := str(result.get("error", "Purchase could not be completed."))
		if err_msg.is_empty():
			err_msg = "Purchase rejected (%s)." % str(result.get("status", "REJECTED"))
		confirm_primary_button.disabled = false
		confirm_primary_button.text = "CONFIRM PURCHASE"
		confirm_error_label.text = err_msg
		confirm_error_label.visible = true
		_show_feedback(err_msg, true)

func equip_item(item: Dictionary) -> void:
	if item.is_empty():
		return
	var iid := str(item.get("item_id", ""))
	if is_instance_valid(_socket) and auto_connect:
		var target_card := str(item.get("target_id", "")) if str(item.get("category", "")) == StoreState.CAT_FOIL_STYLE else ""
		var err = _socket.equip_cosmetic(iid, target_card)
		if err != OK:
			_show_feedback("Could not reach store service to equip cosmetic.", true)
		return
	StoreState.apply_local_equip(item, persist_local_equip)
	refresh_ui()
	_show_feedback("Equipped %s!" % str(item.get("display_name", iid)), false)

func _on_equip_cosmetic_received(resp: Dictionary) -> void:
	if bool(resp.get("success", false)):
		var item := _find_item(str(resp.get("item_id", "")))
		refresh_ui()
		_show_feedback("Equipped %s!" % str(item.get("display_name", resp.get("item_id", ""))), false)
	else:
		_show_feedback(str(resp.get("error", "Could not equip cosmetic.")), true)

func _show_feedback(message: String, is_error: bool) -> void:
	if not is_instance_valid(feedback_panel) or not is_instance_valid(feedback_label):
		return
	feedback_label.text = message
	feedback_panel.visible = not message.is_empty()
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color("#2C1616") if is_error else Color("#162820")
	sb.border_color = Color("#DF6450") if is_error else Color("#6BB87A")
	sb.set_border_width_all(1)
	sb.set_corner_radius_all(4)
	sb.content_margin_left = 12
	sb.content_margin_right = 12
	sb.content_margin_top = 8
	sb.content_margin_bottom = 8
	feedback_panel.add_theme_stylebox_override("panel", sb)
	feedback_label.add_theme_color_override("font_color", Color("#FFD8D0") if is_error else Color("#DFF5E8"))

func _clear_feedback() -> void:
	if is_instance_valid(feedback_panel):
		feedback_panel.visible = false

func _on_back_pressed() -> void:
	SFX.play(&"ui_confirm")
	if is_inside_tree():
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")

static func _format_number(n: int) -> String:
	var s := str(absi(n))
	var out := ""
	var count := 0
	for i in range(s.length() - 1, -1, -1):
		if count > 0 and count % 3 == 0:
			out = "," + out
		out = s[i] + out
		count += 1
	return ("-" + out) if n < 0 else out
