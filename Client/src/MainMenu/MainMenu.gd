extends "res://src/GameBoard/MainContainer.gd"

const TouchInput = preload("res://src/Cards/TouchInput.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")
const OptionsPanelBuilder = preload("res://src/GlobalScripts/OptionsPanelBuilder.gd")
const RankBadgePanel = preload("res://src/MainMenu/RankBadgePanel.gd")
const RunStateStore = preload("res://src/Runs/RunStateStore.gd")
const Bo3StateStore = preload("res://src/MainMenu/Bo3StateStore.gd")
const StoreState = preload("res://src/Store/StoreState.gd")
const PrivateLobbyPanel = preload("res://src/MainMenu/PrivateLobbyPanel.gd")
const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")
const AccountPanel = preload("res://src/MainMenu/AccountPanel.gd")
const DeckSelectOverlay = preload("res://src/DeckSelect/DeckSelectOverlay.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const TutorialProgress = preload("res://src/Tutorial/TutorialProgress.gd")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")

# The artwork worker is an autoload, so it survives menu navigation.
@onready var art_container: MarginContainer = $ArtDownloadStatus
@onready var art_status: Label = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadLabel
@onready var art_progress: ProgressBar = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadProgress
@onready var art_retry: Button = $ArtDownloadStatus/ArtDownloadVBox/ArtDownloadRow/ArtDownloadRetry
@onready var omen_logo: TextureRect = $OmenLogo
@onready var options_button: Button = $OptionsButton
@onready var options_overlay: Control = $MenuOptionsOverlay
@onready var options_panel: Control = $MenuOptionsOverlay/CenterContainer/OptionsPanel
@onready var sfx_slider: HSlider = $MenuOptionsOverlay/CenterContainer/OptionsPanel/Margin/VBox/SfxRow/SfxVolume
@onready var sfx_value: Label = $MenuOptionsOverlay/CenterContainer/OptionsPanel/Margin/VBox/SfxRow/SfxValue
@onready var options_dimmer: ColorRect = $MenuOptionsOverlay/Dimmer
@onready var tournament_runs_button: Button = $VBoxContainer/TournamentRuns
@onready var private_lobby_button: Button = $VBoxContainer/PrivateLobby
@onready var cosmetics_store_button: Button = $VBoxContainer/CosmeticsStore
@onready var play_multi_button: Button = $VBoxContainer/PlayMulti
@onready var play_ai_button: Button = $VBoxContainer/PlayAI
@onready var learn_to_play_button: Button = $VBoxContainer/LearnToPlay
var _anim_speed_option: OptionButton
var _options_refs: Dictionary = {}
var rank_badge_panel: PanelContainer
var shard_balance_badge: PanelContainer
var shard_balance_label: Label
var tutorial_badge_panel: PanelContainer
var tutorial_badge_label: Label
var account_button: Button
var account_panel: Control
var reconnect_banner: PanelContainer
var reconnect_label: Label
var format_toggle_row: HBoxContainer
var bo1_format_button: Button
var bo3_format_button: Button
var private_lobby_panel: Control
var deck_select_overlay: CanvasLayer

func _ready() -> void:
	super._ready()
	StoreState.ensure_store_themes_registered()
	if is_instance_valid(art_retry):
		art_retry.custom_minimum_size = Vector2(maxf(art_retry.custom_minimum_size.x, 120.0), maxf(art_retry.custom_minimum_size.y, 46.0))
	if is_instance_valid(options_dimmer):
		options_dimmer.gui_input.connect(_on_options_dimmer_input)
	if is_instance_valid(options_panel):
		options_panel.custom_minimum_size.x = maxf(options_panel.custom_minimum_size.x, 600.0)
	_build_options_controls()
	_build_rank_badge_panel()
	_build_shard_balance_badge()
	_build_tutorial_completion_badge()
	_build_account_controls()
	_build_format_toggle()
	_build_reconnect_banner()
	_build_private_lobby_panel()
	_build_deck_select_overlay()
	refresh_active_runs_badge()
	refresh_store_balance_badge()
	refresh_tutorial_badge()
	refresh_account_badge()
	refresh_reconnect_banner()
	O.apply_current_theme(self)
	if not O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	if not O.settings_changed.is_connected(_sync_sfx_slider):
		O.settings_changed.connect(_sync_sfx_slider)
	_sync_sfx_slider()
	_apply_safe_area()
	get_viewport().size_changed.connect(_apply_safe_area)
	ArtDownload.progress_changed.connect(_on_art_progress)
	ArtDownload.finished.connect(_on_art_finished)
	_refresh_art_status()
	if not ArtDownload.has_started:
		ArtDownload.start()
	call_deferred("_consume_post_tutorial_action")

func _build_tutorial_completion_badge() -> void:
	if not is_instance_valid(learn_to_play_button) or is_instance_valid(tutorial_badge_panel):
		return
	tutorial_badge_panel = PanelContainer.new()
	tutorial_badge_panel.name = "TutorialCompletionBadge"
	tutorial_badge_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	tutorial_badge_panel.set_anchors_preset(Control.PRESET_CENTER_RIGHT)
	tutorial_badge_panel.offset_left = -128.0
	tutorial_badge_panel.offset_right = -10.0
	tutorial_badge_panel.offset_top = -15.0
	tutorial_badge_panel.offset_bottom = 15.0
	tutorial_badge_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color(0.95, 0.90, 0.78, 0.98), 8.0, 2.0))
	tutorial_badge_label = Label.new()
	tutorial_badge_label.name = "TutorialBadgeLabel"
	tutorial_badge_label.text = "START HERE"
	tutorial_badge_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	tutorial_badge_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	tutorial_badge_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	tutorial_badge_label.add_theme_font_override("font", NAV_FONT)
	tutorial_badge_label.add_theme_font_size_override("font_size", 13)
	tutorial_badge_label.add_theme_color_override("font_color", Color("#F3DFA8"))
	tutorial_badge_panel.add_child(tutorial_badge_label)
	learn_to_play_button.add_child(tutorial_badge_panel)

func refresh_tutorial_badge(config_path: String = TutorialProgress.DEFAULT_PATH) -> void:
	_build_tutorial_completion_badge()
	if not is_instance_valid(tutorial_badge_panel) or not is_instance_valid(tutorial_badge_label):
		return
	var progress := TutorialProgress.new(config_path)
	var completed_count: int = progress.get_completed_chapters().size()
	var total_chapters: int = TutorialProgress.CHAPTERS.size()
	if progress.is_tutorial_completed():
		tutorial_badge_label.text = "COMPLETE ✓"
		tutorial_badge_label.add_theme_color_override("font_color", Color("#8EE4A2"))
		tutorial_badge_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color(0.72, 1.08, 0.84, 0.98), 8.0, 2.0))
		if is_instance_valid(learn_to_play_button):
			learn_to_play_button.tooltip_text = "Tutorial completed (%d/%d chapters) — click to replay any chapter." % [maxi(completed_count, total_chapters), total_chapters]
	elif completed_count > 0:
		tutorial_badge_label.text = "%d / %d DONE" % [completed_count, total_chapters]
		tutorial_badge_label.add_theme_color_override("font_color", Color("#F3DFA8"))
		tutorial_badge_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color(1.06, 0.96, 0.72, 0.98), 8.0, 2.0))
		if is_instance_valid(learn_to_play_button):
			learn_to_play_button.tooltip_text = "Tutorial in progress (%d/%d chapters completed)." % [completed_count, total_chapters]
	else:
		tutorial_badge_label.text = "START HERE"
		tutorial_badge_label.add_theme_color_override("font_color", Color("#F3DFA8"))
		tutorial_badge_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color(1.04, 0.92, 0.68, 0.98), 8.0, 2.0))
		if is_instance_valid(learn_to_play_button):
			learn_to_play_button.tooltip_text = "Interactive 7-chapter OMEN tutorial."

func _consume_post_tutorial_action() -> void:
	if not GS.has_meta("post_tutorial_action"):
		return
	var action := str(GS.get_meta("post_tutorial_action", ""))
	GS.remove_meta("post_tutorial_action")
	if action == "play_ai" and is_instance_valid(play_ai_button):
		play_ai_button.pressed.emit()
	elif action == "try_ranked" and is_instance_valid(play_multi_button):
		play_multi_button.pressed.emit()

func _build_account_controls() -> void:
	if not is_instance_valid(account_button):
		account_button = Button.new()
		account_button.name = "MainMenuAccountButton"
		account_button.text = "ACCOUNT"
		account_button.theme_type_variation = &"GhostButton"
		account_button.layout_mode = 1
		account_button.set_anchors_preset(Control.PRESET_TOP_RIGHT)
		account_button.offset_left = -564.0
		account_button.offset_top = 24.0
		account_button.offset_right = -396.0
		account_button.offset_bottom = 72.0
		account_button.add_theme_font_override("font", NAV_FONT)
		account_button.add_theme_font_size_override("font_size", 17)
		account_button.pressed.connect(open_account_panel)
		add_child(account_button)
	if not is_instance_valid(account_panel):
		account_panel = AccountPanel.new()
		account_panel.account_changed.connect(refresh_account_badge)
		add_child(account_panel)

func open_account_panel() -> void:
	_build_account_controls()
	if is_instance_valid(account_panel):
		account_panel.open_panel()

func refresh_account_badge() -> void:
	if not is_instance_valid(account_button):
		return
	var summary: Dictionary = AccountStateStore.get_account_summary()
	var dn: String = str(summary.get("display_name", ""))
	if bool(summary.get("is_registered", false)) and not dn.is_empty():
		account_button.text = dn.left(14).to_upper()
	else:
		account_button.text = "ACCOUNT"

func _build_reconnect_banner() -> void:
	if is_instance_valid(reconnect_banner):
		return
	var vbox := get_node_or_null("VBoxContainer") as VBoxContainer
	if not is_instance_valid(vbox):
		return
	reconnect_banner = PanelContainer.new()
	reconnect_banner.name = "ReconnectBanner"
	reconnect_banner.visible = false
	reconnect_banner.add_theme_stylebox_override("panel", ThemeManager.make_textured_panel("popup", Color(1.06, 0.98, 0.84, 1.0), 14.0, 10.0))
	var hbox := HBoxContainer.new()
	hbox.add_theme_constant_override("separation", 10)
	reconnect_banner.add_child(hbox)
	reconnect_label = Label.new()
	reconnect_label.name = "ReconnectBannerLabel"
	reconnect_label.text = "Active match in progress"
	reconnect_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	reconnect_label.add_theme_font_override("font", NAV_FONT)
	reconnect_label.add_theme_font_size_override("font_size", 17)
	reconnect_label.add_theme_color_override("font_color", Color("#F3DFA8"))
	hbox.add_child(reconnect_label)
	var resume_btn := Button.new()
	resume_btn.name = "ResumeSessionButton"
	resume_btn.text = "RECONNECT"
	resume_btn.theme_type_variation = &"PrimaryButton"
	resume_btn.custom_minimum_size = Vector2(130, 38)
	resume_btn.pressed.connect(_on_resume_session_pressed)
	hbox.add_child(resume_btn)
	vbox.add_child(reconnect_banner)
	vbox.move_child(reconnect_banner, 0)

func refresh_reconnect_banner() -> void:
	if not is_instance_valid(reconnect_banner):
		return
	if AccountStateStore.has_pending_reconnect():
		reconnect_banner.visible = true
		if AccountStateStore.is_pending_draft_reconnect():
			reconnect_label.text = "Active Draft in progress"
		else:
			reconnect_label.text = "Active Match in progress"
	else:
		reconnect_banner.visible = false

func _on_resume_session_pressed() -> void:
	if not AccountStateStore.has_pending_reconnect():
		return
	var is_draft: bool = AccountStateStore.is_pending_draft_reconnect()
	AccountStateStore.consume_pending_reconnect()
	if is_draft:
		get_tree().change_scene_to_file("res://src/Draft/Draft.tscn")
	else:
		get_tree().change_scene_to_file("res://src/GameBoard/GameBoard.tscn")

func _build_private_lobby_panel() -> void:
	if is_instance_valid(private_lobby_panel):
		return
	private_lobby_panel = PrivateLobbyPanel.new()
	add_child(private_lobby_panel)

func open_private_lobby_panel(initial_tab: String = "create") -> void:
	_build_private_lobby_panel()
	if is_instance_valid(private_lobby_panel):
		private_lobby_panel.open_panel(initial_tab)

func _build_format_toggle() -> void:
	var vbox := get_node_or_null("VBoxContainer") as VBoxContainer
	if not is_instance_valid(vbox) or vbox.get_node_or_null("MatchFormatToggle") != null:
		return
	format_toggle_row = HBoxContainer.new()
	format_toggle_row.name = "MatchFormatToggle"
	format_toggle_row.custom_minimum_size = Vector2(420, 44)
	format_toggle_row.add_theme_constant_override("separation", 8)

	bo1_format_button = Button.new()
	bo1_format_button.name = "FormatBo1Button"
	bo1_format_button.text = "BEST OF 1"
	bo1_format_button.custom_minimum_size = Vector2(0, 44)
	bo1_format_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	bo1_format_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	bo1_format_button.add_theme_font_override("font", NAV_FONT)
	bo1_format_button.add_theme_font_size_override("font_size", 17)
	bo1_format_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_match_format("bo1")
	)
	format_toggle_row.add_child(bo1_format_button)

	bo3_format_button = Button.new()
	bo3_format_button.name = "FormatBo3Button"
	bo3_format_button.text = "BEST OF 3 · SIDEBOARD"
	bo3_format_button.custom_minimum_size = Vector2(0, 44)
	bo3_format_button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	bo3_format_button.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	bo3_format_button.add_theme_font_override("font", NAV_FONT)
	bo3_format_button.add_theme_font_size_override("font_size", 17)
	bo3_format_button.pressed.connect(func():
		SFX.play(&"ui_confirm")
		set_match_format("bo3")
	)
	format_toggle_row.add_child(bo3_format_button)

	vbox.add_child(format_toggle_row)
	vbox.move_child(format_toggle_row, 0)
	_refresh_format_toggle()

func set_match_format(fmt: String) -> void:
	Bo3StateStore.set_match_format(fmt)
	_refresh_format_toggle()

func _refresh_format_toggle() -> void:
	var is_bo3 := Bo3StateStore.is_bo3_selected()
	if is_instance_valid(bo1_format_button):
		bo1_format_button.theme_type_variation = &"GhostButton" if is_bo3 else &"PrimaryButton"
	if is_instance_valid(bo3_format_button):
		bo3_format_button.theme_type_variation = &"PrimaryButton" if is_bo3 else &"GhostButton"
	if is_instance_valid(play_multi_button):
		play_multi_button.text = "JOIN QUEUE (Bo3)" if is_bo3 else "JOIN QUEUE"
	if is_instance_valid(play_ai_button):
		play_ai_button.text = "SOLITAIRE (Bo3)" if is_bo3 else "SOLITAIRE"

func refresh_active_runs_badge() -> void:
	if not is_instance_valid(tournament_runs_button):
		return
	var active := RunStateStore.get_active_runs()
	if active.is_empty():
		tournament_runs_button.text = "TOURNAMENT RUNS"
	else:
		var top: Dictionary = active[0]
		var fmt_tag := "DRAFT" if str(top.get("format", "")) == "draft" else "CONSTRUCTED"
		tournament_runs_button.text = "TOURNAMENT RUNS  ·  %s %dW–%dL" % [fmt_tag, int(top.get("wins", 0)), int(top.get("losses", 0))]

func _build_rank_badge_panel() -> void:
	rank_badge_panel = RankBadgePanel.new()
	rank_badge_panel.layout_mode = 1
	rank_badge_panel.set_anchors_preset(Control.PRESET_TOP_LEFT)
	rank_badge_panel.offset_left = 24.0
	rank_badge_panel.offset_top = 24.0
	rank_badge_panel.offset_right = 340.0
	rank_badge_panel.offset_bottom = 160.0
	add_child(rank_badge_panel)

func _build_shard_balance_badge() -> void:
	shard_balance_badge = PanelContainer.new()
	shard_balance_badge.name = "MainMenuShardBadge"
	shard_balance_badge.layout_mode = 1
	shard_balance_badge.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	shard_balance_badge.offset_left = -384.0
	shard_balance_badge.offset_top = 24.0
	shard_balance_badge.offset_right = -174.0
	shard_balance_badge.offset_bottom = 72.0
	shard_balance_badge.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	shard_balance_badge.add_theme_stylebox_override("panel", ThemeManager.make_textured_pill(Color.WHITE, 14.0, 6.0))
	shard_balance_badge.gui_input.connect(func(ev: InputEvent):
		TouchInput.record_pointer_event(ev)
		if TouchInput.is_emulated_mouse(ev):
			return
		var clicked: bool = bool(TouchInput.is_desktop_left_press(ev)) \
			or (ev is InputEventScreenTouch and not ev.pressed and not bool(TouchInput.is_touch_canceled(ev)))
		if clicked:
			SFX.play(&"ui_confirm")
			get_tree().change_scene_to_file("res://src/Store/Store.tscn")
	)

	var hbox := HBoxContainer.new()
	hbox.alignment = BoxContainer.ALIGNMENT_CENTER
	hbox.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hbox.add_theme_constant_override("separation", 8)
	shard_balance_badge.add_child(hbox)

	var gem := ColorRect.new()
	gem.custom_minimum_size = Vector2(10, 10)
	gem.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	gem.color = Color("#E6BC5A")
	gem.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hbox.add_child(gem)

	shard_balance_label = Label.new()
	shard_balance_label.name = "MainMenuShardLabel"
	shard_balance_label.text = "0 SHARDS"
	shard_balance_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	shard_balance_label.add_theme_font_override("font", NAV_FONT)
	shard_balance_label.add_theme_font_size_override("font_size", 17)
	shard_balance_label.add_theme_color_override("font_color", Color("#F3DFA8"))
	shard_balance_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	hbox.add_child(shard_balance_label)
	add_child(shard_balance_badge)

func refresh_store_balance_badge() -> void:
	var bal := StoreState.get_balance()
	if is_instance_valid(shard_balance_label):
		shard_balance_label.text = "%d SHARDS" % bal
	if is_instance_valid(cosmetics_store_button):
		cosmetics_store_button.text = "COSMETICS STORE"

func refresh_rank_badges() -> void:
	if is_instance_valid(rank_badge_panel):
		rank_badge_panel.refresh_from_state()
	refresh_active_runs_badge()
	refresh_store_balance_badge()

func apply_rank_summary(constructed: Dictionary, draft: Dictionary) -> void:
	RankBadgePanel.store_summary(constructed, draft)
	if is_instance_valid(rank_badge_panel):
		rank_badge_panel.apply_rank_summary(constructed, draft)

func _build_options_controls() -> void:
	if not is_instance_valid(sfx_slider):
		return
	var sfx_row := sfx_slider.get_parent() as HBoxContainer
	_options_refs = OptionsPanelBuilder.build(sfx_row, sfx_slider, sfx_value, 20)
	_anim_speed_option = _options_refs.get("anim_speed_option") as OptionButton

func _on_animation_speed_selected(index: int) -> void:
	O.set_animation_speed(index)
	SFX.play(&"ui_confirm")

func _apply_safe_area() -> void:
	var safe := TouchInput.get_safe_insets(get_viewport())
	var viewport_size := get_viewport_rect().size
	var compact := viewport_size.y <= 820.0
	if is_instance_valid(omen_logo):
		if compact:
			omen_logo.offset_top = 12.0 + float(safe["top"])
			omen_logo.offset_bottom = 98.0 + float(safe["top"])
		else:
			omen_logo.offset_top = 48.0 + float(safe["top"])
			omen_logo.offset_bottom = 204.0 + float(safe["top"])
	if is_instance_valid(options_button):
		options_button.set_anchors_preset(Control.PRESET_TOP_RIGHT)
		options_button.offset_top = (16.0 if compact else 24.0) + float(safe["top"])
		options_button.offset_bottom = (64.0 if compact else 72.0) + float(safe["top"])
		options_button.offset_right = -(24.0 + float(safe["right"]))
		options_button.offset_left = -(162.0 + float(safe["right"]))
	if is_instance_valid(shard_balance_badge):
		shard_balance_badge.set_anchors_preset(Control.PRESET_TOP_RIGHT)
		shard_balance_badge.offset_top = (16.0 if compact else 24.0) + float(safe["top"])
		shard_balance_badge.offset_bottom = (64.0 if compact else 72.0) + float(safe["top"])
		shard_balance_badge.offset_right = -(174.0 + float(safe["right"]))
		shard_balance_badge.offset_left = -(392.0 + float(safe["right"]))
	if is_instance_valid(account_button):
		account_button.set_anchors_preset(Control.PRESET_TOP_RIGHT)
		account_button.offset_top = (16.0 if compact else 24.0) + float(safe["top"])
		account_button.offset_bottom = (64.0 if compact else 72.0) + float(safe["top"])
		account_button.offset_right = -(404.0 + float(safe["right"]))
		account_button.offset_left = -(572.0 + float(safe["right"]))
	if is_instance_valid(rank_badge_panel):
		rank_badge_panel.offset_left = 24.0 + float(safe["left"])
		rank_badge_panel.offset_top = (16.0 if compact else 24.0) + float(safe["top"])
		rank_badge_panel.offset_right = 340.0 + float(safe["left"])
		rank_badge_panel.offset_bottom = (152.0 if compact else 160.0) + float(safe["top"])
	if is_instance_valid(art_container):
		art_container.add_theme_constant_override("margin_left", int(roundf(32.0 + float(safe["left"]))))
		art_container.add_theme_constant_override("margin_right", int(roundf(32.0 + float(safe["right"]))))
		art_container.add_theme_constant_override("margin_bottom", int(roundf(16.0 + float(safe["bottom"]))))

func _on_theme_changed(_theme_id: String = "") -> void:
	if is_instance_valid(shard_balance_badge):
		var pal := O.get_active_palette()
		var tint: Color = pal.get("surface_tint", Color.WHITE).lerp(pal.get("accent", Color("#C8A24B")), 0.14)
		ThemeManager.tint_panel_override(shard_balance_badge, tint, "pill_dark")

func _exit_tree() -> void:
	if O.settings_changed.is_connected(_sync_sfx_slider):
		O.settings_changed.disconnect(_sync_sfx_slider)
	if O.theme_changed.is_connected(_on_theme_changed):
		O.theme_changed.disconnect(_on_theme_changed)
	if ArtDownload.progress_changed.is_connected(_on_art_progress):
		ArtDownload.progress_changed.disconnect(_on_art_progress)
	if ArtDownload.finished.is_connected(_on_art_finished):
		ArtDownload.finished.disconnect(_on_art_finished)

func _sync_sfx_slider() -> void:
	OptionsPanelBuilder.sync(_options_refs)

func _on_options_pressed() -> void:
	SFX.play(&"ui_confirm")
	_sync_sfx_slider()
	if is_instance_valid(options_overlay):
		options_overlay.visible = not options_overlay.visible
		if options_overlay.visible:
			MotionTokens.animate_modal_open(self, options_dimmer, options_panel, 0.18)

func _on_close_options_pressed() -> void:
	SFX.play(&"ui_confirm")
	if is_instance_valid(options_overlay):
		options_overlay.hide()

func _on_options_dimmer_input(event: InputEvent) -> void:
	TouchInput.record_pointer_event(event)
	if TouchInput.is_emulated_mouse(event):
		return
	if TouchInput.is_desktop_left_press(event) or (event is InputEventScreenTouch and not event.pressed and not TouchInput.is_touch_canceled(event)):
		_on_close_options_pressed()
		accept_event()

func _on_sfx_volume_changed(value: float) -> void:
	O.set_sfx_volume(value)
	_update_sfx_value(value)

func _update_sfx_value(value: float) -> void:
	if is_instance_valid(sfx_value):
		sfx_value.text = "MUTE" if O.sfx_muted else "%d%%" % roundi(value)

func _refresh_art_status() -> void:
	art_container.visible = not _art_is_complete(ArtDownload.last_total, ArtDownload.last_completed, ArtDownload.last_failed_count, ArtDownload.last_problem)
	art_progress.max_value = maxi(1, ArtDownload.last_total)
	art_progress.value = ArtDownload.last_completed
	art_status.text = ArtDownload.last_message
	art_retry.visible = ArtDownload.last_problem != "" and not ArtDownload.is_running()

func _on_art_progress(completed: int, total: int, message: String) -> void:
	art_container.show()
	art_progress.max_value = maxi(1, total)
	art_progress.value = completed
	art_status.text = message
	art_retry.hide()

func _on_art_finished(total: int, existing: int, downloaded: int, failed: Array, problem: String) -> void:
	art_container.visible = not _art_is_complete(total, total, failed.size(), problem)
	art_progress.max_value = maxi(1, total)
	art_progress.value = total
	if problem.is_empty():
		art_status.text = "Card art ready: %d local, %d downloaded, %d placeholders" % [existing, downloaded, failed.size()]
	else:
		art_status.text = "Card art unavailable: %s (placeholders enabled)" % problem
	art_retry.visible = not problem.is_empty()

func _on_art_retry_pressed() -> void:
	art_retry.hide()
	ArtDownload.start()

func _art_is_complete(total: int, completed: int, failed_count: int, problem: String) -> bool:
	return total > 0 and completed >= total and failed_count == 0 and problem.is_empty()

func _build_deck_select_overlay() -> void:
	if is_instance_valid(deck_select_overlay):
		return
	deck_select_overlay = DeckSelectOverlay.new()
	deck_select_overlay.deck_selected.connect(_on_main_menu_deck_selected)
	deck_select_overlay.deck_edit_requested.connect(_on_main_menu_deck_edit_requested)
	add_child(deck_select_overlay)

func open_deck_selector(options: Dictionary = {}) -> void:
	_build_deck_select_overlay()
	if is_instance_valid(deck_select_overlay):
		deck_select_overlay.open_picker(options)

func _on_main_menu_deck_selected(deck_summary: Dictionary) -> void:
	if is_instance_valid(play_multi_button) and play_multi_button.has_method("_on_deck_selected"):
		play_multi_button._on_deck_selected(deck_summary)

func _on_main_menu_deck_edit_requested(deck_summary: Dictionary) -> void:
	GS.draft_pool_decklist.clear()
	GS.draft_pool_cards.clear()
	RunStateStore.clear_draft_run_edit()
	GS.set_meta("pending_edit_deck_summary", deck_summary.duplicate(true))
	get_tree().call_deferred("change_scene_to_file", "res://src/DeckBuilder/DeckBuilder.tscn")

