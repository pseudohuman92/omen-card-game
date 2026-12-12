extends Control
## Dark Low Fantasy PNG 9-patch styled Player Profile Stats & Match History Screen
## (OMEN-HISTORY-001). Displays overall W/L record, Constructed & Draft ranks,
## Run trophies, 5-faction winrate breakdown, and recent matches with "Watch Replay".

const ProfileStateStore = preload("res://src/Profile/ProfileStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const TouchInput = preload("res://src/Cards/TouchInput.gd")
const DeckCatalog = preload("res://src/DeckSelect/DeckCatalog.gd")

const MODAL_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_modal.tres")
const INSET_PANEL_STYLE = preload("res://assets/ui/kit/styles/ui_panel_inset.tres")
const CARD_SLOT_STYLE = preload("res://assets/ui/kit/styles/ui_panel_card_slot.tres")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")

signal replay_requested(match_id: String)

var _profile_socket: RankedProfileSocket
var _profile: Dictionary = {}
var _matches: Array[Dictionary] = []
var _filter_mode: String = "all"
var _auto_connect: bool = true

var _backdrop: ColorRect
var _root_margin: MarginContainer
var _status_label: Label
var _display_name_label: Label
var _account_badge_label: Label
var _wl_value_label: Label
var _winrate_value_label: Label
var _trophies_value_label: Label
var _shards_value_label: Label
var _constructed_rank_label: Label
var _draft_rank_label: Label
var _factions_vbox: VBoxContainer
var _matches_vbox: VBoxContainer
var _empty_matches_label: Label
var _filter_buttons: Dictionary = {}

func set_auto_connect(enabled: bool) -> void:
	_auto_connect = enabled

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_build_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	if get_viewport() != null and not get_viewport().size_changed.is_connected(_apply_safe_area):
		get_viewport().size_changed.connect(_apply_safe_area)
	_on_theme_changed()
	_apply_safe_area()
	# Render cached profile immediately if available.
	var cached_profile := ProfileStateStore.get_profile()
	if not cached_profile.is_empty():
		apply_profile_data(cached_profile)
	else:
		_render_placeholder_profile()
	if _auto_connect:
		_connect_and_fetch()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	if get_viewport() != null and get_viewport().size_changed.is_connected(_apply_safe_area):
		get_viewport().size_changed.disconnect(_apply_safe_area)

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	if is_instance_valid(_backdrop):
		var pal := O.get_active_palette()
		_backdrop.color = pal.get("bg_color", Color("#0C0F14"))

func _apply_safe_area() -> void:
	if not is_instance_valid(_root_margin) or get_viewport() == null:
		return
	var safe := TouchInput.get_safe_insets(get_viewport())
	_root_margin.add_theme_constant_override("margin_left", int(maxf(28.0, float(safe["left"]) + 20.0)))
	_root_margin.add_theme_constant_override("margin_right", int(maxf(28.0, float(safe["right"]) + 20.0)))
	_root_margin.add_theme_constant_override("margin_top", int(maxf(24.0, float(safe["top"]) + 16.0)))
	_root_margin.add_theme_constant_override("margin_bottom", int(maxf(24.0, float(safe["bottom"]) + 16.0)))

func _build_ui() -> void:
	_backdrop = ColorRect.new()
	_backdrop.name = "ProfileBackdrop"
	_backdrop.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_backdrop.color = Color("#0C0F14")
	add_child(_backdrop)

	_root_margin = MarginContainer.new()
	_root_margin.name = "ProfileRootMargin"
	_root_margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(_root_margin)

	var main_vbox := VBoxContainer.new()
	main_vbox.name = "ProfileMainVBox"
	main_vbox.add_theme_constant_override("separation", 16)
	_root_margin.add_child(main_vbox)

	# ── Header Bar ──────────────────────────────────────────────────────────
	var header := HBoxContainer.new()
	header.name = "ProfileHeaderBar"
	header.add_theme_constant_override("separation", 12)
	main_vbox.add_child(header)

	var title_col := VBoxContainer.new()
	title_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_col.add_theme_constant_override("separation", 2)
	header.add_child(title_col)

	var title_lbl := Label.new()
	title_lbl.name = "ProfileScreenTitle"
	title_lbl.text = "PLAYER PROFILE & MATCH HISTORY"
	title_lbl.add_theme_font_override("font", NAV_FONT)
	title_lbl.add_theme_font_size_override("font_size", 32)
	title_lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
	title_col.add_child(title_lbl)

	_status_label = Label.new()
	_status_label.name = "ProfileStatusLabel"
	_status_label.text = "Career statistics, faction winrates, Run trophies & match replays"
	_status_label.add_theme_font_override("font", BODY_FONT)
	_status_label.add_theme_font_size_override("font_size", 16)
	_status_label.add_theme_color_override("font_color", Color("#AEB4B2"))
	title_col.add_child(_status_label)

	var refresh_btn := Button.new()
	refresh_btn.name = "RefreshProfileButton"
	refresh_btn.text = "REFRESH"
	refresh_btn.theme_type_variation = &"GhostButton"
	refresh_btn.custom_minimum_size = Vector2(128, 46)
	refresh_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	refresh_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		_connect_and_fetch()
	)
	header.add_child(refresh_btn)

	var back_btn := Button.new()
	back_btn.name = "BackToMenuButton"
	back_btn.text = "BACK TO MENU"
	back_btn.theme_type_variation = &"PrimaryButton"
	back_btn.custom_minimum_size = Vector2(168, 46)
	back_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	back_btn.pressed.connect(func():
		SFX.play(&"ui_cancel")
		if is_inside_tree() and get_tree() != null:
			get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
	)
	header.add_child(back_btn)

	# ── Two-Column Body ─────────────────────────────────────────────────────
	var body := HBoxContainer.new()
	body.name = "ProfileBodyColumns"
	body.size_flags_vertical = Control.SIZE_EXPAND_FILL
	body.add_theme_constant_override("separation", 18)
	main_vbox.add_child(body)

	# Left Column: Summary + Faction Stats
	var left_col := VBoxContainer.new()
	left_col.name = "ProfileLeftColumn"
	left_col.custom_minimum_size = Vector2(540, 0)
	left_col.size_flags_vertical = Control.SIZE_EXPAND_FILL
	left_col.add_theme_constant_override("separation", 16)
	body.add_child(left_col)

	_build_summary_card(left_col)
	_build_factions_card(left_col)

	# Right Column: Match History
	_build_history_card(body)

func _build_summary_card(parent: Control) -> void:
	var card := PanelContainer.new()
	card.name = "PlayerSummaryCard"
	card.add_theme_stylebox_override("panel", MODAL_PANEL_STYLE)
	parent.add_child(card)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 20)
	margin.add_theme_constant_override("margin_top", 12)
	margin.add_theme_constant_override("margin_right", 20)
	margin.add_theme_constant_override("margin_bottom", 12)
	card.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 10)
	margin.add_child(vbox)

	var name_row := HBoxContainer.new()
	name_row.add_theme_constant_override("separation", 10)
	vbox.add_child(name_row)

	_display_name_label = Label.new()
	_display_name_label.name = "ProfileDisplayName"
	_display_name_label.text = "Traveler"
	_display_name_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_display_name_label.add_theme_font_override("font", NAV_FONT)
	_display_name_label.add_theme_font_size_override("font_size", 26)
	_display_name_label.add_theme_color_override("font_color", Color("#F3DFA8"))
	name_row.add_child(_display_name_label)

	var acct_pill := PanelContainer.new()
	acct_pill.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color(0.88, 0.85, 0.78, 0.95), 10.0, 3.0))
	name_row.add_child(acct_pill)
	_account_badge_label = Label.new()
	_account_badge_label.name = "AccountTypeBadge"
	_account_badge_label.text = "GUEST"
	_account_badge_label.add_theme_font_override("font", NAV_FONT)
	_account_badge_label.add_theme_font_size_override("font_size", 13)
	_account_badge_label.add_theme_color_override("font_color", Color("#F3EFE6"))
	acct_pill.add_child(_account_badge_label)

	# KPI Grid (4 tiles: W-L Record, Winrate, Run Trophies, Shards)
	var kpi_grid := GridContainer.new()
	kpi_grid.columns = 2
	kpi_grid.add_theme_constant_override("h_separation", 10)
	kpi_grid.add_theme_constant_override("v_separation", 8)
	vbox.add_child(kpi_grid)

	_wl_value_label = _add_kpi_tile(kpi_grid, "CAREER RECORD", "0W – 0L", Color("#F3EFE6"))
	_winrate_value_label = _add_kpi_tile(kpi_grid, "WIN RATE", "0.0%", Color("#6CC896"))
	_trophies_value_label = _add_kpi_tile(kpi_grid, "RUN TROPHIES", "0 ★", Color("#E2BE6A"))
	_shards_value_label = _add_kpi_tile(kpi_grid, "OMEN SHARDS", "0", Color("#7CC0E4"))

	# Ranks Row
	var rank_row := HBoxContainer.new()
	rank_row.add_theme_constant_override("separation", 10)
	vbox.add_child(rank_row)

	_constructed_rank_label = _add_rank_pill(rank_row, "CONSTRUCTED RANK", "Bronze IV · 1500")
	_draft_rank_label = _add_rank_pill(rank_row, "DRAFT RANK", "Bronze IV · 1500")

func _add_kpi_tile(parent: Control, caption: String, initial_val: String, accent: Color) -> Label:
	var panel := PanelContainer.new()
	panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	panel.add_theme_stylebox_override("panel", CARD_SLOT_STYLE)
	parent.add_child(panel)

	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_left", 12)
	m.add_theme_constant_override("margin_top", 6)
	m.add_theme_constant_override("margin_right", 12)
	m.add_theme_constant_override("margin_bottom", 6)
	panel.add_child(m)

	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 1)
	m.add_child(v)

	var cap := Label.new()
	cap.text = caption
	cap.add_theme_font_override("font", NAV_FONT)
	cap.add_theme_font_size_override("font_size", 12)
	cap.add_theme_color_override("font_color", Color("#9EA4A2"))
	v.add_child(cap)

	var val := Label.new()
	val.name = caption.replace(" ", "") + "Value"
	val.text = initial_val
	val.add_theme_font_override("font", NAV_FONT)
	val.add_theme_font_size_override("font_size", 22)
	val.add_theme_color_override("font_color", accent)
	v.add_child(val)
	return val

func _add_rank_pill(parent: Control, title: String, initial_val: String) -> Label:
	var panel := PanelContainer.new()
	panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	panel.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	parent.add_child(panel)

	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_left", 12)
	m.add_theme_constant_override("margin_top", 8)
	m.add_theme_constant_override("margin_right", 12)
	m.add_theme_constant_override("margin_bottom", 8)
	panel.add_child(m)

	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 2)
	m.add_child(v)

	var cap := Label.new()
	cap.text = title
	cap.add_theme_font_override("font", NAV_FONT)
	cap.add_theme_font_size_override("font_size", 12)
	cap.add_theme_color_override("font_color", Color("#9EA4A2"))
	v.add_child(cap)

	var val := Label.new()
	val.text = initial_val
	val.add_theme_font_override("font", BODY_FONT)
	val.add_theme_font_size_override("font_size", 17)
	val.add_theme_color_override("font_color", Color("#F3EFE6"))
	v.add_child(val)
	return val

func _build_factions_card(parent: Control) -> void:
	var card := PanelContainer.new()
	card.name = "FactionWinratesCard"
	card.size_flags_vertical = Control.SIZE_EXPAND_FILL
	card.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	parent.add_child(card)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 18)
	margin.add_theme_constant_override("margin_top", 12)
	margin.add_theme_constant_override("margin_right", 18)
	margin.add_theme_constant_override("margin_bottom", 12)
	card.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 8)
	margin.add_child(vbox)

	var hdr := Label.new()
	hdr.text = "FACTION PERFORMANCE"
	hdr.add_theme_font_override("font", NAV_FONT)
	hdr.add_theme_font_size_override("font_size", 19)
	hdr.add_theme_color_override("font_color", Color("#F3EFE6"))
	vbox.add_child(hdr)

	var fscroll := ScrollContainer.new()
	fscroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	fscroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	vbox.add_child(fscroll)

	_factions_vbox = VBoxContainer.new()
	_factions_vbox.name = "FactionStatsList"
	_factions_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_factions_vbox.add_theme_constant_override("separation", 6)
	fscroll.add_child(_factions_vbox)

func _build_history_card(parent: Control) -> void:
	var card := PanelContainer.new()
	card.name = "MatchHistoryCard"
	card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	card.size_flags_vertical = Control.SIZE_EXPAND_FILL
	card.add_theme_stylebox_override("panel", INSET_PANEL_STYLE)
	parent.add_child(card)

	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 20)
	margin.add_theme_constant_override("margin_top", 16)
	margin.add_theme_constant_override("margin_right", 20)
	margin.add_theme_constant_override("margin_bottom", 16)
	card.add_child(margin)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 12)
	margin.add_child(vbox)

	var top_row := HBoxContainer.new()
	top_row.add_theme_constant_override("separation", 8)
	vbox.add_child(top_row)

	var hdr := Label.new()
	hdr.text = "RECENT MATCHES"
	hdr.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	hdr.add_theme_font_override("font", NAV_FONT)
	hdr.add_theme_font_size_override("font_size", 22)
	hdr.add_theme_color_override("font_color", Color("#F3EFE6"))
	top_row.add_child(hdr)

	for tab in [
		{"key": "all", "label": "ALL"},
		{"key": "wins", "label": "WINS"},
		{"key": "losses", "label": "LOSSES"},
		{"key": "bo3", "label": "BO3"},
	]:
		var key: String = str(tab["key"])
		var btn := Button.new()
		btn.name = "HistoryFilter_" + key
		btn.text = str(tab["label"])
		btn.custom_minimum_size = Vector2(78, 38)
		btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		btn.add_theme_font_override("font", NAV_FONT)
		btn.add_theme_font_size_override("font_size", 14)
		btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			set_filter_mode(key)
		)
		top_row.add_child(btn)
		_filter_buttons[key] = btn

	var scroll := ScrollContainer.new()
	scroll.name = "MatchHistoryScroll"
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	vbox.add_child(scroll)

	_matches_vbox = VBoxContainer.new()
	_matches_vbox.name = "MatchHistoryList"
	_matches_vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_matches_vbox.add_theme_constant_override("separation", 10)
	scroll.add_child(_matches_vbox)

	_empty_matches_label = Label.new()
	_empty_matches_label.name = "EmptyMatchHistoryLabel"
	_empty_matches_label.text = "No completed matches recorded yet. Play a Bo1, Bo3, or Draft match to populate history & replays."
	_empty_matches_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_empty_matches_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_empty_matches_label.add_theme_font_override("font", BODY_FONT)
	_empty_matches_label.add_theme_font_size_override("font_size", 17)
	_empty_matches_label.add_theme_color_override("font_color", Color("#9EA4A2"))
	_empty_matches_label.visible = false
	vbox.add_child(_empty_matches_label)

	_update_filter_buttons()

func set_filter_mode(mode: String) -> void:
	_filter_mode = mode
	_update_filter_buttons()
	_render_match_rows()

func _update_filter_buttons() -> void:
	for k in _filter_buttons.keys():
		var b: Button = _filter_buttons[k]
		if is_instance_valid(b):
			b.theme_type_variation = &"PrimaryButton" if k == _filter_mode else &"GhostButton"

func _connect_and_fetch() -> void:
	if GS.socket != null and GS.socket.has_method("get_player_profile"):
		_profile_socket = GS.socket
	else:
		_profile_socket = RankedProfileSocket.new()
		GS.socket = _profile_socket
		_profile_socket.connect_to_server()
	if not _profile_socket.player_profile_received.is_connected(_on_profile_received):
		_profile_socket.player_profile_received.connect(_on_profile_received)
	if not _profile_socket.match_history_received.is_connected(_on_history_received):
		_profile_socket.match_history_received.connect(_on_history_received)
	if not _profile_socket.got_login_response.is_connected(_on_socket_authenticated):
		_profile_socket.got_login_response.connect(_on_socket_authenticated)
	_status_label.text = "Syncing profile and match history..."
	_profile_socket.get_player_profile()

func _on_socket_authenticated(_lr = null) -> void:
	if _profile_socket != null:
		_profile_socket.get_player_profile()

func _on_profile_received(profile_dict: Dictionary) -> void:
	apply_profile_data(profile_dict)
	_status_label.text = "Synced with OMEN server"

func _on_history_received(matches_list: Array, err: String) -> void:
	if not err.is_empty():
		_status_label.text = err
		return
	_matches.clear()
	for m in matches_list:
		if m is Dictionary:
			_matches.append(m)
	_render_match_rows()

func _render_placeholder_profile() -> void:
	var summary := AccountStateStore.get_account_summary()
	apply_profile_data({
		"display_name": str(summary.get("display_name", "Traveler")),
		"is_registered": bool(summary.get("is_registered", false)),
		"matches_played": 0,
		"matches_won": 0,
		"matches_lost": 0,
		"run_trophies": 0,
		"total_runs_completed": 0,
		"cosmetic_currency_balance": 0,
		"constructed_rank": {"tier": "Bronze", "division": "IV", "rating": 1500},
		"draft_rank": {"tier": "Bronze", "division": "IV", "rating": 1500},
		"faction_stats": [
			{"faction_code": "B", "wins": 0, "losses": 0},
			{"faction_code": "G", "wins": 0, "losses": 0},
			{"faction_code": "P", "wins": 0, "losses": 0},
			{"faction_code": "R", "wins": 0, "losses": 0},
			{"faction_code": "Y", "wins": 0, "losses": 0},
		],
		"recent_matches": [],
	})

func apply_profile_data(profile_dict: Dictionary) -> void:
	_profile = profile_dict.duplicate(true)
	var dn := str(_profile.get("display_name", "Traveler"))
	if dn.is_empty():
		dn = "Traveler"
	_display_name_label.text = dn
	_account_badge_label.text = "REGISTERED" if bool(_profile.get("is_registered", false)) else "GUEST"

	var wins := int(_profile.get("matches_won", 0))
	var losses := int(_profile.get("matches_lost", 0))
	var total := maxi(int(_profile.get("matches_played", 0)), wins + losses)
	var winrate := (100.0 * float(wins) / float(total)) if total > 0 else 0.0
	_wl_value_label.text = "%dW – %dL" % [wins, losses]
	_winrate_value_label.text = "%.1f%% (%d)" % [winrate, total]
	_trophies_value_label.text = "%d ★  (%d Runs)" % [
		int(_profile.get("run_trophies", 0)),
		int(_profile.get("total_runs_completed", 0)),
	]
	_shards_value_label.text = str(int(_profile.get("cosmetic_currency_balance", 0)))

	var cr: Dictionary = _profile.get("constructed_rank", {})
	_constructed_rank_label.text = "%s %s · %d" % [
		str(cr.get("tier", "Bronze")),
		str(cr.get("division", "IV")),
		int(cr.get("rating", 1500)),
	]
	var dr: Dictionary = _profile.get("draft_rank", {})
	_draft_rank_label.text = "%s %s · %d" % [
		str(dr.get("tier", "Bronze")),
		str(dr.get("division", "IV")),
		int(dr.get("rating", 1500)),
	]

	_render_faction_rows(_profile.get("faction_stats", []))

	_matches.clear()
	for m in _profile.get("recent_matches", []):
		if m is Dictionary:
			_matches.append(m)
	_render_match_rows()

func _render_faction_rows(stats: Array) -> void:
	if not is_instance_valid(_factions_vbox):
		return
	for child in _factions_vbox.get_children():
		child.queue_free()
	var by_code: Dictionary = {}
	for item in stats:
		if item is Dictionary:
			by_code[str(item.get("faction_code", "")).to_upper()] = item
	for code in DeckCatalog.COLOR_ORDER:
		var rec: Dictionary = by_code.get(code, {"faction_code": code, "wins": 0, "losses": 0})
		var w := int(rec.get("wins", 0))
		var l := int(rec.get("losses", 0))
		var tot := w + l
		var pct := (100.0 * float(w) / float(tot)) if tot > 0 else 0.0
		var accent: Color = DeckCatalog.FACTION_ACCENTS.get(code, Color("#AEB4B2"))
		var fname: String = str(DeckCatalog.FACTION_NAMES.get(code, code))

		var row_panel := PanelContainer.new()
		row_panel.name = "FactionRow_" + code
		row_panel.add_theme_stylebox_override("panel", CARD_SLOT_STYLE)
		_factions_vbox.add_child(row_panel)

		var rm := MarginContainer.new()
		rm.add_theme_constant_override("margin_left", 14)
		rm.add_theme_constant_override("margin_top", 8)
		rm.add_theme_constant_override("margin_right", 14)
		rm.add_theme_constant_override("margin_bottom", 8)
		row_panel.add_child(rm)

		var rv := VBoxContainer.new()
		rv.add_theme_constant_override("separation", 5)
		rm.add_child(rv)

		var top := HBoxContainer.new()
		top.add_theme_constant_override("separation", 8)
		rv.add_child(top)

		var swatch := ColorRect.new()
		swatch.custom_minimum_size = Vector2(12, 18)
		swatch.color = accent
		top.add_child(swatch)

		var name_lbl := Label.new()
		name_lbl.text = "%s (%s)" % [fname.to_upper(), code]
		name_lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		name_lbl.add_theme_font_override("font", NAV_FONT)
		name_lbl.add_theme_font_size_override("font_size", 16)
		name_lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
		top.add_child(name_lbl)

		var rec_lbl := Label.new()
		rec_lbl.text = "%dW – %dL  (%.0f%%)" % [w, l, pct] if tot > 0 else "No games"
		rec_lbl.add_theme_font_override("font", BODY_FONT)
		rec_lbl.add_theme_font_size_override("font_size", 15)
		rec_lbl.add_theme_color_override("font_color", accent if tot > 0 else Color("#8A908E"))
		top.add_child(rec_lbl)

		var bar := ProgressBar.new()
		bar.custom_minimum_size = Vector2(0, 8)
		bar.min_value = 0.0
		bar.max_value = 100.0
		bar.value = pct
		bar.show_percentage = false
		bar.modulate = accent
		rv.add_child(bar)

func _render_match_rows() -> void:
	if not is_instance_valid(_matches_vbox):
		return
	for child in _matches_vbox.get_children():
		child.queue_free()
	var shown := 0
	for match_rec in _matches:
		var won := bool(match_rec.get("player_won", false))
		var is_bo3 := not str(match_rec.get("series_id", "")).is_empty() or int(match_rec.get("game_number", 0)) > 0
		if _filter_mode == "wins" and not won:
			continue
		if _filter_mode == "losses" and won:
			continue
		if _filter_mode == "bo3" and not is_bo3:
			continue
		_matches_vbox.add_child(_build_match_row(match_rec))
		shown += 1
	if is_instance_valid(_empty_matches_label):
		_empty_matches_label.visible = (shown == 0)

func _build_match_row(match_rec: Dictionary) -> Control:
	var won := bool(match_rec.get("player_won", false))
	var match_id := str(match_rec.get("match_id", ""))
	var has_replay := bool(match_rec.get("has_replay", false))

	var row_panel := PanelContainer.new()
	row_panel.name = "MatchRow_" + match_id.left(8)
	row_panel.add_theme_stylebox_override("panel", CARD_SLOT_STYLE)

	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_left", 16)
	m.add_theme_constant_override("margin_top", 12)
	m.add_theme_constant_override("margin_right", 16)
	m.add_theme_constant_override("margin_bottom", 12)
	row_panel.add_child(m)

	var hbox := HBoxContainer.new()
	hbox.add_theme_constant_override("separation", 14)
	m.add_child(hbox)

	# Outcome Badge
	var badge_panel := PanelContainer.new()
	badge_panel.custom_minimum_size = Vector2(78, 36)
	var badge_tint := Color(0.55, 1.05, 0.72, 0.96) if won else Color(1.08, 0.56, 0.56, 0.96)
	badge_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(badge_tint, 8.0, 2.0))
	hbox.add_child(badge_panel)

	var badge_lbl := Label.new()
	badge_lbl.text = "WIN" if won else "LOSS"
	badge_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	badge_lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	badge_lbl.add_theme_font_override("font", NAV_FONT)
	badge_lbl.add_theme_font_size_override("font_size", 16)
	badge_lbl.add_theme_color_override("font_color", Color("#98F0B4") if won else Color("#F49A94"))
	badge_panel.add_child(badge_lbl)

	# Info Column
	var info_col := VBoxContainer.new()
	info_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	info_col.add_theme_constant_override("separation", 3)
	hbox.add_child(info_col)

	var title_row := HBoxContainer.new()
	title_row.add_theme_constant_override("separation", 10)
	info_col.add_child(title_row)

	var opp_lbl := Label.new()
	opp_lbl.text = "vs %s" % str(match_rec.get("opponent_name", "Opponent"))
	opp_lbl.add_theme_font_override("font", NAV_FONT)
	opp_lbl.add_theme_font_size_override("font_size", 19)
	opp_lbl.add_theme_color_override("font_color", Color("#F3EFE6"))
	title_row.add_child(opp_lbl)

	var mode_lbl := Label.new()
	mode_lbl.text = ProfileStateStore.format_game_type_label(
		str(match_rec.get("game_type", "")),
		int(match_rec.get("game_number", 0)))
	mode_lbl.add_theme_font_override("font", BODY_FONT)
	mode_lbl.add_theme_font_size_override("font_size", 15)
	mode_lbl.add_theme_color_override("font_color", Color("#E2BE6A"))
	title_row.add_child(mode_lbl)

	var sub_row := HBoxContainer.new()
	sub_row.add_theme_constant_override("separation", 12)
	info_col.add_child(sub_row)

	var pf: Array = match_rec.get("player_factions", [])
	var of: Array = match_rec.get("opponent_factions", [])
	var fac_text := "%s vs %s" % [
		"".join(pf) if not pf.is_empty() else "—",
		"".join(of) if not of.is_empty() else "—",
	]
	var meta_lbl := Label.new()
	meta_lbl.text = "Factions: %s  ·  %d Turns" % [fac_text, int(match_rec.get("turn_count", 0))]
	meta_lbl.add_theme_font_override("font", BODY_FONT)
	meta_lbl.add_theme_font_size_override("font_size", 14)
	meta_lbl.add_theme_color_override("font_color", Color("#AEB4B2"))
	sub_row.add_child(meta_lbl)

	var rank_delta := int(match_rec.get("rank_delta", 0))
	if rank_delta != 0:
		var delta_lbl := Label.new()
		delta_lbl.text = ("%+d SR" % rank_delta)
		delta_lbl.add_theme_font_override("font", NAV_FONT)
		delta_lbl.add_theme_font_size_override("font_size", 14)
		delta_lbl.add_theme_color_override("font_color", Color("#6CC896") if rank_delta > 0 else Color("#E07870"))
		sub_row.add_child(delta_lbl)

	# Watch Replay Action
	var watch_btn := Button.new()
	watch_btn.name = "WatchReplayButton_" + match_id.left(8)
	watch_btn.text = "WATCH REPLAY" if has_replay else "NO REPLAY"
	watch_btn.theme_type_variation = &"PrimaryButton" if has_replay else &"GhostButton"
	watch_btn.disabled = not has_replay
	watch_btn.custom_minimum_size = Vector2(154, 44)
	watch_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	watch_btn.pressed.connect(func():
		SFX.play(&"ui_confirm")
		_open_replay(match_id)
	)
	hbox.add_child(watch_btn)

	return row_panel

func _open_replay(match_id: String) -> void:
	if match_id.is_empty():
		return
	ProfileStateStore.set_pending_replay_match_id(match_id)
	replay_requested.emit(match_id)
	if is_inside_tree() and get_tree() != null:
		get_tree().change_scene_to_file("res://src/Replay/ReplayViewer.tscn")
