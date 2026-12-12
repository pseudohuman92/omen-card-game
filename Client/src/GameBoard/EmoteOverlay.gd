extends Control
## Dark Low Fantasy in-match Emote Tray, animated sticker popups (local & opponent rails),
## cooldown feedback, Reduced-Motion support, and persistent Mute Opponent toggle (OMEN-EMOTES-001).

signal emote_selected(emote_id: String)
signal opponent_mute_changed(muted: bool)
signal tray_visibility_changed(open_state: bool)

const EmoteCatalog = preload("res://src/GameBoard/EmoteCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const HEADER_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Tracked.tres")
const BODY_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold.ttf")
const ICON_SOUND_ON = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_on_64.png")
const ICON_SOUND_OFF = preload("res://assets/ui/kit/icons/png_64/ui_icon_sound_off_64.png")

const TRAY_SIZE := Vector2(376.0, 276.0)
const POPUP_SIZE := Vector2(176.0, 174.0)
const MUTED_BADGE_SIZE := Vector2(142.0, 30.0)
const POP_IN_SECONDS := 0.22
const FADE_OUT_SECONDS := 0.28
const DEFAULT_DWELL_SECONDS := 2.4

var popup_dwell_seconds: float = DEFAULT_DWELL_SECONDS
var _opponent_muted: bool = false
var _send_timestamps: Array = []

var _tray_panel: PanelContainer
var _tray_cooldown_label: Label
var _tray_mute_button: Button
var _tile_buttons := {} # emote_id -> Button

var _local_popup: PanelContainer
var _opponent_popup: PanelContainer
var _local_popup_state := {"tween": null, "generation": 0, "emote_id": "", "reduced_motion": false}
var _opponent_popup_state := {"tween": null, "generation": 0, "emote_id": "", "reduced_motion": false}
var _opponent_muted_badge: Button

# Cached board layout metrics so popups reposition cleanly when tray opens/closes.
var _layout_cache := {}

func _init() -> void:
	name = "EmoteOverlay"
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE

func _ready() -> void:
	_opponent_muted = EmoteCatalog.is_opponent_muted()
	_build_tray()
	_local_popup = _build_popup("LocalEmotePopup", true)
	_opponent_popup = _build_popup("OpponentEmotePopup", false)
	_build_opponent_muted_badge()
	_sync_mute_visuals()
	_refresh_cooldown_ui()
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()

func _exit_tree() -> void:
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)

func _on_theme_changed(_theme_id: String = "") -> void:
	O.apply_current_theme(self)
	var pal := O.get_active_palette()
	if is_instance_valid(_tray_panel):
		var st := _tray_panel.get_theme_stylebox("panel") as StyleBoxFlat
		if st != null:
			var dup := st.duplicate() as StyleBoxFlat
			var bg: Color = pal.get("surface_bg", Color(0.055, 0.068, 0.080))
			dup.bg_color = Color(bg.r, bg.g, bg.b, 0.95)
			dup.border_color = pal.get("accent", Color("#9D8247"))
			_tray_panel.add_theme_stylebox_override("panel", dup)
	var title := find_child("TrayTitle", true, false) as Label
	if is_instance_valid(title):
		title.add_theme_color_override("font_color", pal.get("accent", Color("#E2BE6A")))

func _process(_delta: float) -> void:
	if not _send_timestamps.is_empty():
		_refresh_cooldown_ui()

func _build_tray() -> void:
	_tray_panel = PanelContainer.new()
	_tray_panel.name = "EmoteTrayPanel"
	_tray_panel.visible = false
	_tray_panel.mouse_filter = Control.MOUSE_FILTER_STOP
	_tray_panel.custom_minimum_size = TRAY_SIZE
	_tray_panel.size = TRAY_SIZE

	var shell := StyleBoxFlat.new()
	shell.bg_color = Color(0.055, 0.068, 0.080, 0.95)
	shell.border_color = Color("#9D8247")
	shell.set_border_width_all(1)
	shell.set_corner_radius_all(7)
	shell.shadow_color = Color(0.0, 0.0, 0.0, 0.72)
	shell.shadow_size = 14
	shell.shadow_offset = Vector2(0, 5)
	shell.content_margin_left = 12
	shell.content_margin_right = 12
	shell.content_margin_top = 10
	shell.content_margin_bottom = 10
	_tray_panel.add_theme_stylebox_override("panel", shell)
	add_child(_tray_panel)

	var vbox := VBoxContainer.new()
	vbox.name = "TrayVBox"
	vbox.add_theme_constant_override("separation", 8)
	vbox.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	vbox.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_tray_panel.add_child(vbox)

	var header := HBoxContainer.new()
	header.name = "TrayHeader"
	header.add_theme_constant_override("separation", 8)
	vbox.add_child(header)

	var title := Label.new()
	title.name = "TrayTitle"
	title.text = "EMOTES"
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	title.add_theme_font_override("font", HEADER_FONT)
	title.add_theme_font_size_override("font_size", 18)
	title.add_theme_color_override("font_color", Color("#E2BE6A"))
	header.add_child(title)

	_tray_cooldown_label = Label.new()
	_tray_cooldown_label.name = "TrayCooldownLabel"
	_tray_cooldown_label.text = ""
	_tray_cooldown_label.visible = false
	_tray_cooldown_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_tray_cooldown_label.add_theme_font_override("font", BODY_FONT)
	_tray_cooldown_label.add_theme_font_size_override("font_size", 14)
	_tray_cooldown_label.add_theme_color_override("font_color", Color("#D8B36A"))
	header.add_child(_tray_cooldown_label)

	_tray_mute_button = Button.new()
	_tray_mute_button.name = "TrayMuteToggle"
	_tray_mute_button.toggle_mode = true
	_tray_mute_button.expand_icon = true
	_tray_mute_button.custom_minimum_size = Vector2(114, 30)
	_tray_mute_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	_tray_mute_button.add_theme_font_override("font", HEADER_FONT)
	_tray_mute_button.add_theme_font_size_override("font_size", 13)
	_tray_mute_button.add_theme_constant_override("icon_max_width", 18)
	_tray_mute_button.add_theme_constant_override("h_separation", 6)
	_tray_mute_button.toggled.connect(_on_mute_button_toggled)
	header.add_child(_tray_mute_button)

	var close_btn := Button.new()
	close_btn.name = "CloseEmoteTrayButton"
	close_btn.text = "×"
	close_btn.flat = true
	close_btn.custom_minimum_size = Vector2(30, 30)
	close_btn.add_theme_font_override("font", BODY_FONT)
	close_btn.add_theme_font_size_override("font_size", 22)
	close_btn.add_theme_color_override("font_color", Color("#C7B89B"))
	close_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	close_btn.pressed.connect(func(): toggle_tray(false))
	header.add_child(close_btn)

	var divider := ColorRect.new()
	divider.custom_minimum_size = Vector2(0, 1)
	divider.color = Color("#464036")
	divider.mouse_filter = Control.MOUSE_FILTER_IGNORE
	vbox.add_child(divider)

	var grid := GridContainer.new()
	grid.name = "EmoteGrid"
	grid.columns = 3
	grid.add_theme_constant_override("h_separation", 8)
	grid.add_theme_constant_override("v_separation", 8)
	grid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	grid.size_flags_vertical = Control.SIZE_EXPAND_FILL
	vbox.add_child(grid)

	for entry in EmoteCatalog.all_emotes():
		var emote_id := str(entry["id"])
		var accent: Color = entry["accent"]
		var tile := Button.new()
		tile.name = "EmoteTile_" + emote_id
		tile.custom_minimum_size = Vector2(110, 98)
		tile.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tile.size_flags_vertical = Control.SIZE_EXPAND_FILL
		tile.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		tile.tooltip_text = "%s (%s)" % [str(entry["label"]), str(entry["faction"]).capitalize()]
		tile.add_theme_stylebox_override("normal", _tile_style(Color(0.088, 0.105, 0.122, 0.94), Color("#464D54"), 1))
		tile.add_theme_stylebox_override("hover", _tile_style(Color(0.135, 0.155, 0.178, 0.98), accent, 2))
		tile.add_theme_stylebox_override("pressed", _tile_style(Color(0.175, 0.145, 0.100, 0.98), accent, 2))
		tile.add_theme_stylebox_override("disabled", _tile_style(Color(0.065, 0.075, 0.085, 0.65), Color("#2D3238"), 1))
		tile.add_theme_stylebox_override("focus", _tile_style(Color(0.120, 0.140, 0.160, 0.96), accent, 2))

		var tile_margin := MarginContainer.new()
		tile_margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		tile_margin.mouse_filter = Control.MOUSE_FILTER_IGNORE
		tile_margin.add_theme_constant_override("margin_left", 4)
		tile_margin.add_theme_constant_override("margin_right", 4)
		tile_margin.add_theme_constant_override("margin_top", 5)
		tile_margin.add_theme_constant_override("margin_bottom", 4)
		tile.add_child(tile_margin)

		var tile_box := VBoxContainer.new()
		tile_box.alignment = BoxContainer.ALIGNMENT_CENTER
		tile_box.add_theme_constant_override("separation", 3)
		tile_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
		tile_margin.add_child(tile_box)

		var tex_rect := TextureRect.new()
		tex_rect.name = "StickerTexture"
		tex_rect.texture = EmoteCatalog.load_texture(emote_id)
		tex_rect.custom_minimum_size = Vector2(64, 64)
		tex_rect.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tex_rect.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		tex_rect.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
		tex_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
		tile_box.add_child(tex_rect)

		var caption := Label.new()
		caption.name = "StickerLabel"
		caption.text = str(entry["label"]).to_upper()
		caption.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		caption.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		caption.mouse_filter = Control.MOUSE_FILTER_IGNORE
		caption.add_theme_font_override("font", HEADER_FONT)
		caption.add_theme_font_size_override("font_size", 13)
		caption.add_theme_color_override("font_color", Color("#EFE9DC"))
		tile_box.add_child(caption)

		tile.pressed.connect(_on_tile_pressed.bind(emote_id))
		grid.add_child(tile)
		_tile_buttons[emote_id] = tile

func _tile_style(bg: Color, border: Color, border_width: int) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = bg
	style.border_color = border
	style.set_border_width_all(border_width)
	style.set_corner_radius_all(5)
	return style

func _pill_style(bg: Color, border: Color, border_width: int) -> StyleBoxFlat:
	var style := _tile_style(bg, border, border_width)
	style.content_margin_left = 8
	style.content_margin_right = 8
	style.content_margin_top = 4
	style.content_margin_bottom = 4
	return style

func _build_popup(popup_name: String, is_local: bool) -> PanelContainer:
	var panel := PanelContainer.new()
	panel.name = popup_name
	panel.visible = false
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.custom_minimum_size = POPUP_SIZE
	panel.size = POPUP_SIZE
	panel.pivot_offset = POPUP_SIZE * 0.5
	panel.add_theme_stylebox_override("panel", _popup_style(Color("#C8A24B") if is_local else Color("#C46C66")))
	add_child(panel)

	var vbox := VBoxContainer.new()
	vbox.name = "PopupVBox"
	vbox.alignment = BoxContainer.ALIGNMENT_CENTER
	vbox.add_theme_constant_override("separation", 3)
	vbox.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.add_child(vbox)

	var sender_tag := Label.new()
	sender_tag.name = "SenderTag"
	sender_tag.text = "YOU" if is_local else "OPPONENT"
	sender_tag.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	sender_tag.mouse_filter = Control.MOUSE_FILTER_IGNORE
	sender_tag.add_theme_font_override("font", HEADER_FONT)
	sender_tag.add_theme_font_size_override("font_size", 11)
	sender_tag.add_theme_color_override("font_color", Color("#E2BE6A") if is_local else Color("#DF837B"))
	vbox.add_child(sender_tag)

	var sticker := TextureRect.new()
	sticker.name = "StickerTexture"
	sticker.custom_minimum_size = Vector2(114, 114)
	sticker.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	sticker.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	sticker.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	sticker.mouse_filter = Control.MOUSE_FILTER_IGNORE
	vbox.add_child(sticker)

	var label := Label.new()
	label.name = "StickerCaption"
	label.text = ""
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.add_theme_font_override("font", HEADER_FONT)
	label.add_theme_font_size_override("font_size", 16)
	label.add_theme_color_override("font_color", Color("#F5EFE2"))
	vbox.add_child(label)

	return panel

func _popup_style(accent: Color) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.055, 0.068, 0.080, 0.96)
	style.border_color = accent
	style.set_border_width_all(2)
	style.set_corner_radius_all(10)
	style.shadow_color = Color(0.0, 0.0, 0.0, 0.78)
	style.shadow_size = 16
	style.shadow_offset = Vector2(0, 6)
	style.content_margin_left = 10
	style.content_margin_right = 10
	style.content_margin_top = 7
	style.content_margin_bottom = 8
	return style

func _build_opponent_muted_badge() -> void:
	_opponent_muted_badge = Button.new()
	_opponent_muted_badge.name = "OpponentEmoteMutedBadge"
	_opponent_muted_badge.text = "EMOTES MUTED"
	_opponent_muted_badge.icon = ICON_SOUND_OFF
	_opponent_muted_badge.expand_icon = true
	_opponent_muted_badge.custom_minimum_size = MUTED_BADGE_SIZE
	_opponent_muted_badge.size = MUTED_BADGE_SIZE
	_opponent_muted_badge.tooltip_text = "Opponent emotes are muted. Click to unmute."
	_opponent_muted_badge.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	_opponent_muted_badge.add_theme_font_override("font", HEADER_FONT)
	_opponent_muted_badge.add_theme_font_size_override("font_size", 13)
	_opponent_muted_badge.add_theme_constant_override("icon_max_width", 18)
	_opponent_muted_badge.add_theme_constant_override("h_separation", 6)
	_opponent_muted_badge.add_theme_color_override("font_color", Color("#F2C4BE"))
	_opponent_muted_badge.add_theme_stylebox_override("normal", _pill_style(Color(0.135, 0.058, 0.062, 0.95), Color("#B84C46"), 1))
	_opponent_muted_badge.add_theme_stylebox_override("hover", _pill_style(Color(0.185, 0.078, 0.082, 0.98), Color("#E07870"), 1))
	_opponent_muted_badge.add_theme_stylebox_override("pressed", _pill_style(Color(0.105, 0.045, 0.050, 0.98), Color("#E07870"), 1))
	_opponent_muted_badge.pressed.connect(func(): set_opponent_muted(false, true))
	add_child(_opponent_muted_badge)

func _on_tile_pressed(emote_id: String) -> void:
	var now_ms := Time.get_ticks_msec()
	if EmoteCatalog.remaining_cooldown_ms(_send_timestamps, now_ms) > 0:
		_refresh_cooldown_ui()
		return
	record_local_send(now_ms)
	toggle_tray(false)
	emote_selected.emit(emote_id)

func _on_mute_button_toggled(pressed: bool) -> void:
	set_opponent_muted(pressed, true)

func toggle_tray(open_state = null) -> void:
	if not is_instance_valid(_tray_panel):
		return
	var next_open: bool = (not _tray_panel.visible) if open_state == null else bool(open_state)
	if _tray_panel.visible == next_open:
		return
	_tray_panel.visible = next_open
	if next_open:
		_refresh_cooldown_ui()
	_reapply_cached_layout()
	tray_visibility_changed.emit(next_open)

func is_tray_open() -> bool:
	return is_instance_valid(_tray_panel) and _tray_panel.visible

func is_opponent_muted() -> bool:
	return _opponent_muted

func set_opponent_muted(muted: bool, persist: bool = true) -> void:
	_opponent_muted = muted
	if persist:
		EmoteCatalog.set_opponent_muted(_opponent_muted)
	if _opponent_muted:
		_dismiss_popup(false)
	_sync_mute_visuals()
	opponent_mute_changed.emit(_opponent_muted)

func reload_mute_preference() -> void:
	_opponent_muted = EmoteCatalog.is_opponent_muted()
	if _opponent_muted:
		_dismiss_popup(false)
	_sync_mute_visuals()
	opponent_mute_changed.emit(_opponent_muted)

func _sync_mute_visuals() -> void:
	if is_instance_valid(_tray_mute_button):
		_tray_mute_button.set_pressed_no_signal(_opponent_muted)
		_tray_mute_button.text = "OPP MUTED" if _opponent_muted else "MUTE OPP"
		_tray_mute_button.icon = ICON_SOUND_OFF if _opponent_muted else ICON_SOUND_ON
		if _opponent_muted:
			_tray_mute_button.add_theme_stylebox_override("normal", _pill_style(Color(0.18, 0.07, 0.07, 0.94), Color("#C95B54"), 1))
			_tray_mute_button.add_theme_stylebox_override("pressed", _pill_style(Color(0.20, 0.08, 0.08, 0.96), Color("#E07870"), 1))
			_tray_mute_button.add_theme_color_override("font_color", Color("#F5C8C2"))
		else:
			_tray_mute_button.add_theme_stylebox_override("normal", _pill_style(Color(0.09, 0.11, 0.13, 0.92), Color("#59626B"), 1))
			_tray_mute_button.add_theme_stylebox_override("pressed", _pill_style(Color(0.14, 0.16, 0.18, 0.95), Color("#C8A24B"), 1))
			_tray_mute_button.add_theme_color_override("font_color", Color("#D8D2C5"))
	if is_instance_valid(_opponent_muted_badge):
		_opponent_muted_badge.visible = _opponent_muted

func record_local_send(now_ms: int = -1) -> void:
	var t := Time.get_ticks_msec() if now_ms < 0 else now_ms
	_send_timestamps = EmoteCatalog.prune_send_timestamps(_send_timestamps, t)
	_send_timestamps.append(t)
	_refresh_cooldown_ui(t)

func get_cooldown_remaining_ms(now_ms: int = -1) -> int:
	var t := Time.get_ticks_msec() if now_ms < 0 else now_ms
	return EmoteCatalog.remaining_cooldown_ms(_send_timestamps, t)

func _refresh_cooldown_ui(now_ms: int = -1) -> void:
	var t := Time.get_ticks_msec() if now_ms < 0 else now_ms
	_send_timestamps = EmoteCatalog.prune_send_timestamps(_send_timestamps, t)
	var wait_ms := EmoteCatalog.remaining_cooldown_ms(_send_timestamps, t)
	var on_cooldown := wait_ms > 0
	for tile in _tile_buttons.values():
		if is_instance_valid(tile):
			(tile as Button).disabled = on_cooldown
	if is_instance_valid(_tray_cooldown_label):
		_tray_cooldown_label.visible = on_cooldown
		if on_cooldown:
			_tray_cooldown_label.text = "WAIT %.1fs" % (float(wait_ms) / 1000.0)

func handle_emote_event(sender_id: String, local_player_id: String, emote_id: String) -> bool:
	var sender_is_local := (not local_player_id.is_empty() and sender_id == local_player_id)
	return show_emote(sender_is_local, emote_id)

func show_emote(sender_is_local: bool, emote_id: String) -> bool:
	if not sender_is_local and _opponent_muted:
		return false
	var entry := EmoteCatalog.get_emote(emote_id)
	if entry.is_empty():
		return false
	var panel := _local_popup if sender_is_local else _opponent_popup
	var slot := _local_popup_state if sender_is_local else _opponent_popup_state
	if not is_instance_valid(panel):
		return false

	var prior_tween = slot["tween"]
	if prior_tween is Tween and (prior_tween as Tween).is_running():
		(prior_tween as Tween).kill()
	slot["tween"] = null
	var next_gen := int(slot["generation"]) + 1
	slot["generation"] = next_gen
	slot["emote_id"] = emote_id

	var accent: Color = entry["accent"]
	panel.add_theme_stylebox_override("panel", _popup_style(accent))
	var sticker := panel.find_child("StickerTexture", true, false) as TextureRect
	if is_instance_valid(sticker):
		sticker.texture = EmoteCatalog.load_texture(emote_id)
	var caption := panel.find_child("StickerCaption", true, false) as Label
	if is_instance_valid(caption):
		caption.text = str(entry["label"]).to_upper()

	panel.pivot_offset = panel.size * 0.5
	panel.visible = true
	_reapply_cached_layout()

	var dwell := maxf(0.05, popup_dwell_seconds)
	var reduced := MotionTokens.is_reduced_motion()
	slot["reduced_motion"] = reduced

	if reduced:
		# Reduced-Motion fallback: instant full-scale appearance, crisp dwell, instant hide.
		panel.scale = Vector2.ONE
		panel.modulate = Color(1.0, 1.0, 1.0, 1.0)
		var timer_tween := create_tween()
		timer_tween.tween_interval(dwell)
		timer_tween.tween_callback(_finish_popup.bind(sender_is_local, next_gen))
		slot["tween"] = timer_tween
	else:
		var pop_in := maxf(0.01, MotionTokens.duration(POP_IN_SECONDS))
		var fade_out := maxf(0.01, MotionTokens.duration(FADE_OUT_SECONDS))
		panel.scale = Vector2(0.45, 0.45)
		panel.modulate = Color(1.0, 1.0, 1.0, 0.0)
		# Sequential stages with explicit .parallel() pairs so pop-in completes cleanly before dwell & fade-out.
		var tw := create_tween()
		tw.tween_property(panel, "scale", Vector2.ONE, pop_in).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		tw.parallel().tween_property(panel, "modulate:a", 1.0, pop_in).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
		tw.tween_interval(dwell)
		tw.tween_property(panel, "modulate:a", 0.0, fade_out).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN)
		tw.parallel().tween_property(panel, "scale", Vector2(0.92, 0.92), fade_out).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN)
		tw.tween_callback(_finish_popup.bind(sender_is_local, next_gen))
		slot["tween"] = tw
	return true

func _finish_popup(sender_is_local: bool, expected_generation: int) -> void:
	var slot := _local_popup_state if sender_is_local else _opponent_popup_state
	if int(slot["generation"]) != expected_generation:
		return
	var panel := _local_popup if sender_is_local else _opponent_popup
	if is_instance_valid(panel):
		panel.visible = false
		panel.scale = Vector2.ONE
		panel.modulate = Color(1.0, 1.0, 1.0, 1.0)
	slot["emote_id"] = ""
	slot["tween"] = null

func _dismiss_popup(sender_is_local: bool) -> void:
	var slot := _local_popup_state if sender_is_local else _opponent_popup_state
	var prior_tween = slot["tween"]
	if prior_tween is Tween and (prior_tween as Tween).is_running():
		(prior_tween as Tween).kill()
	slot["generation"] = int(slot["generation"]) + 1
	slot["tween"] = null
	slot["emote_id"] = ""
	var panel := _local_popup if sender_is_local else _opponent_popup
	if is_instance_valid(panel):
		panel.visible = false
		panel.scale = Vector2.ONE
		panel.modulate = Color(1.0, 1.0, 1.0, 1.0)

func clear_active_popups() -> void:
	_dismiss_popup(true)
	_dismiss_popup(false)
	toggle_tray(false)

func get_active_emote_id(sender_is_local: bool) -> String:
	var slot := _local_popup_state if sender_is_local else _opponent_popup_state
	return str(slot["emote_id"])

func is_popup_visible(sender_is_local: bool) -> bool:
	var panel := _local_popup if sender_is_local else _opponent_popup
	return is_instance_valid(panel) and panel.visible

func get_popup_node(sender_is_local: bool) -> Control:
	return _local_popup if sender_is_local else _opponent_popup

func last_popup_used_reduced_motion(sender_is_local: bool) -> bool:
	var slot := _local_popup_state if sender_is_local else _opponent_popup_state
	return bool(slot["reduced_motion"])

func layout_in_board(viewport_size: Vector2, front_x: float, opponent_info_y: float,
		player_info_y: float, front_height: float, front_scale: float,
		hand_height: float, safe_insets: Dictionary = {},
		opponent_left_anchor_x: float = -1.0) -> void:
	_layout_cache = {
		"viewport_size": viewport_size,
		"front_x": front_x,
		"opponent_info_y": opponent_info_y,
		"player_info_y": player_info_y,
		"front_height": front_height,
		"front_scale": front_scale,
		"hand_height": hand_height,
		"safe_insets": safe_insets,
		"opponent_left_anchor_x": opponent_left_anchor_x,
	}
	_reapply_cached_layout()

func _reapply_cached_layout() -> void:
	if _layout_cache.is_empty():
		return
	var viewport_size: Vector2 = _layout_cache["viewport_size"]
	var front_x: float = float(_layout_cache["front_x"])
	var opponent_info_y: float = float(_layout_cache["opponent_info_y"])
	var player_info_y: float = float(_layout_cache["player_info_y"])
	var front_height: float = float(_layout_cache["front_height"])
	var front_scale: float = clampf(float(_layout_cache["front_scale"]), 0.65, 1.0)
	var hand_height: float = float(_layout_cache["hand_height"])
	var safe_insets: Dictionary = _layout_cache["safe_insets"]
	var safe_left := float(safe_insets.get("left", 0.0))
	var safe_top := float(safe_insets.get("top", 0.0))
	var safe_bottom := float(safe_insets.get("bottom", 0.0))
	var opp_anchor_x: float = float(_layout_cache.get("opponent_left_anchor_x", -1.0))
	if opp_anchor_x < 0.0:
		opp_anchor_x = front_x

	var tray_w := TRAY_SIZE.x * front_scale
	var tray_h := TRAY_SIZE.y * front_scale
	var max_tray_bottom := viewport_size.y - safe_bottom - hand_height - 10.0
	var tray_x := maxf(safe_left + 12.0, front_x - tray_w - 14.0)
	var tray_y := clampf(player_info_y + front_height * front_scale - tray_h, safe_top + 12.0, maxf(safe_top + 12.0, max_tray_bottom - tray_h))
	if is_instance_valid(_tray_panel):
		_tray_panel.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		_tray_panel.size = TRAY_SIZE
		_tray_panel.scale = Vector2.ONE * front_scale
		_tray_panel.position = Vector2(tray_x, tray_y)

	var pop_w := POPUP_SIZE.x * front_scale
	var pop_h := POPUP_SIZE.y * front_scale
	if is_instance_valid(_local_popup):
		_local_popup.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		_local_popup.size = POPUP_SIZE
		_local_popup.pivot_offset = POPUP_SIZE * 0.5
		# If tray is open simultaneously, shift local popup cleanly to the left of the tray.
		var local_x := (tray_x - pop_w - 12.0) if is_tray_open() else (front_x - pop_w - 14.0)
		local_x = maxf(safe_left + 12.0, local_x)
		var local_y := clampf(player_info_y + front_height * front_scale - pop_h, safe_top + 12.0, maxf(safe_top + 12.0, max_tray_bottom - pop_h))
		_local_popup.position = Vector2(local_x, local_y)

	if is_instance_valid(_opponent_popup):
		_opponent_popup.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		_opponent_popup.size = POPUP_SIZE
		_opponent_popup.pivot_offset = POPUP_SIZE * 0.5
		var opp_x := maxf(safe_left + 12.0, opp_anchor_x - pop_w - 14.0)
		var opp_y := maxf(safe_top + hand_height + 6.0, opponent_info_y - 4.0)
		_opponent_popup.position = Vector2(opp_x, opp_y)

	if is_instance_valid(_opponent_muted_badge):
		var badge_w := MUTED_BADGE_SIZE.x * front_scale
		_opponent_muted_badge.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		_opponent_muted_badge.size = MUTED_BADGE_SIZE
		_opponent_muted_badge.scale = Vector2.ONE * front_scale
		var badge_x := maxf(safe_left + 12.0, opp_anchor_x - badge_w - 14.0)
		var badge_y := maxf(safe_top + hand_height + 6.0, opponent_info_y + 4.0)
		_opponent_muted_badge.position = Vector2(badge_x, badge_y)
