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
var profile_button: Button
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
	if not is_instance_valid(profile_button):
		profile_button = Button.new()
		profile_button.name = "MainMenuProfileButton"
		profile_button.text = "PROFILE"
		profile_button.tooltip_text = "Player Profile, Faction Stats, Match History & Replays"
		profile_button.theme_type_variation = &"GhostButton"
		profile_button.layout_mode = 1
		profile_button.set_anchors_preset(Control.PRESET_TOP_RIGHT)
		profile_button.offset_left = -734.0
		profile_button.offset_top = 24.0
		profile_button.offset_right = -584.0
		profile_button.offset_bottom = 72.0
		profile_button.add_theme_font_override("font", NAV_FONT)
		profile_button.add_theme_font_size_override("font_size", 17)
		profile_button.pressed.connect(open_profile_history)
		add_child(profile_button)
	if not is_instance_valid(account_panel):
		account_panel = AccountPanel.new()
		account_panel.account_changed.connect(refresh_account_badge)
		if account_panel.has_signal("signed_out"):
			account_panel.signed_out.connect(_on_account_signed_out)
		add_child(account_panel)

var navigate_to_login_on_logout: bool = true

func open_profile_history() -> void:
	SFX.play(&"ui_confirm")
	if is_inside_tree() and get_tree() != null:
		get_tree().change_scene_to_file("res://src/Profile/ProfileHistoryScreen.tscn")

func _on_account_signed_out() -> void:
	refresh_account_badge()
	if navigate_to_login_on_logout and is_inside_tree() and get_tree() != null:
		get_tree().change_scene_to_file("res://src/Auth/LoginScreen.tscn")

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

	# Dedicated Mode, Format, AI Difficulty & Sealed Panel below Competitive Standing
	if get_node_or_null("ModeControlsPanel") == null:
		var mode_panel := PanelContainer.new()
		mode_panel.name = "ModeControlsPanel"
		mode_panel.layout_mode = 1
		mode_panel.set_anchors_preset(Control.PRESET_TOP_LEFT)
		mode_panel.offset_left = 24.0
		mode_panel.offset_top = 206.0
		mode_panel.offset_right = 340.0
		mode_panel.offset_bottom = 450.0
		mode_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_panel("popup", Color(1.0, 1.0, 1.0, 0.96), 14.0, 12.0))
		add_child(mode_panel)

		var mvbox := VBoxContainer.new()
		mvbox.name = "ModeControlsVBox"
		mvbox.add_theme_constant_override("separation", 8)
		mode_panel.add_child(mvbox)

		var fmt_header := Label.new()
		fmt_header.text = "CARD FORMAT"
		fmt_header.add_theme_font_override("font", NAV_FONT)
		fmt_header.add_theme_font_size_override("font_size", 13)
		fmt_header.add_theme_color_override("font_color", Color("#C8A24B"))
		mvbox.add_child(fmt_header)

		var card_format_row := HBoxContainer.new()
		card_format_row.name = "CardFormatToggleRow"
		card_format_row.add_theme_constant_override("separation", 6)

		var exp_btn := Button.new()
		exp_btn.name = "CardFormatExpandedButton"
		exp_btn.text = "EXPANDED (S1+S2)"
		exp_btn.custom_minimum_size = Vector2(0, 38)
		exp_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		exp_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		exp_btn.add_theme_font_override("font", NAV_FONT)
		exp_btn.add_theme_font_size_override("font_size", 13)
		exp_btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			set_card_format("expanded")
		)
		card_format_row.add_child(exp_btn)

		var std_btn := Button.new()
		std_btn.name = "CardFormatStandardButton"
		std_btn.text = "SET 1 STANDARD"
		std_btn.custom_minimum_size = Vector2(0, 38)
		std_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		std_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		std_btn.add_theme_font_override("font", NAV_FONT)
		std_btn.add_theme_font_size_override("font_size", 13)
		std_btn.pressed.connect(func():
			SFX.play(&"ui_confirm")
			set_card_format("set1_standard")
		)
		card_format_row.add_child(std_btn)
		mvbox.add_child(card_format_row)

		var ai_header := Label.new()
		ai_header.text = "AI DIFFICULTY"
		ai_header.add_theme_font_override("font", NAV_FONT)
		ai_header.add_theme_font_size_override("font_size", 13)
		ai_header.add_theme_color_override("font_color", Color("#C8A24B"))
		mvbox.add_child(ai_header)

		var ai_diff_row := HBoxContainer.new()
		ai_diff_row.name = "AiDifficultyToggleRow"
		ai_diff_row.add_theme_constant_override("separation", 6)
		var diff_defs: Array = [
			{"id": "novice", "name": "AiDiffNoviceButton", "label": "NOVICE"},
			{"id": "standard", "name": "AiDiffStandardButton", "label": "STANDARD"},
			{"id": "tactical", "name": "AiDiffTacticalButton", "label": "TACTICAL"},
		]
		for d in diff_defs:
			var btn := Button.new()
			btn.name = str(d["name"])
			btn.text = str(d["label"])
			btn.custom_minimum_size = Vector2(0, 36)
			btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
			btn.add_theme_font_override("font", NAV_FONT)
			btn.add_theme_font_size_override("font_size", 13)
			var diff_id: String = str(d["id"])
			btn.pressed.connect(func():
				SFX.play(&"ui_confirm")
				set_ai_difficulty(diff_id)
			)
			ai_diff_row.add_child(btn)
		mvbox.add_child(ai_diff_row)

		var sealed_btn := Button.new()
		sealed_btn.name = "PlaySealedButton"
		sealed_btn.text = "6-PACK SEALED"
		sealed_btn.custom_minimum_size = Vector2(0, 44)
		sealed_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		sealed_btn.theme_type_variation = &"PrimaryButton"
		sealed_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		sealed_btn.add_theme_font_override("font", NAV_FONT)
		sealed_btn.add_theme_font_size_override("font_size", 16)
		sealed_btn.pressed.connect(_on_open_sealed_pressed)
		mvbox.add_child(sealed_btn)

		var cancel_bar := HBoxContainer.new()
		cancel_bar.name = "CancelQueueBar"
		cancel_bar.visible = false
		cancel_bar.add_theme_constant_override("separation", 6)
		var cancel_btn := Button.new()
		cancel_btn.name = "CancelQueueButton"
		cancel_btn.text = "CANCEL QUEUE"
		cancel_btn.theme_type_variation = &"DangerButton"
		cancel_btn.custom_minimum_size = Vector2(0, 38)
		cancel_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		cancel_btn.add_theme_font_override("font", NAV_FONT)
		cancel_btn.add_theme_font_size_override("font_size", 15)
		cancel_btn.pressed.connect(_on_cancel_queue_pressed)
		cancel_bar.add_child(cancel_btn)
		mvbox.add_child(cancel_bar)

	_refresh_format_toggle()

func set_match_format(fmt: String) -> void:
	Bo3StateStore.set_match_format(fmt)
	_refresh_format_toggle()

func set_card_format(fmt: String) -> void:
	var store = preload("res://src/MainMenu/FormatModeStore.gd")
	store.set_card_format(fmt)
	_refresh_format_toggle()

func set_ai_difficulty(diff: String) -> void:
	var store = preload("res://src/MainMenu/FormatModeStore.gd")
	store.set_ai_difficulty(diff)
	_refresh_format_toggle()

func _on_open_sealed_pressed() -> void:
	SFX.play(&"ui_confirm")
	RunStateStore.set_preferred_tab("sealed")
	get_tree().change_scene_to_file("res://src/Runs/TournamentRuns.tscn")

func _on_cancel_queue_pressed() -> void:
	SFX.play(&"ui_cancel")
	var store = preload("res://src/MainMenu/FormatModeStore.gd")
	if GS.socket != null and GS.socket.has_method("cancel_queue"):
		GS.socket.cancel_queue(store.get_active_queue_type())
	GS.is_waiting = false
	store.set_active_queue_type(0)
	var cancel_bar := find_child("CancelQueueBar", true, false) as Control
	if is_instance_valid(cancel_bar):
		cancel_bar.visible = false

func _refresh_format_toggle() -> void:
	var store = preload("res://src/MainMenu/FormatModeStore.gd")
	var is_bo3: bool = Bo3StateStore.is_bo3_selected()
	var is_std: bool = store.get_card_format() == store.FORMAT_SET1_STANDARD
	var diff: String = store.get_ai_difficulty()
	if is_instance_valid(bo1_format_button):
		bo1_format_button.theme_type_variation = &"GhostButton" if is_bo3 else &"PrimaryButton"
	if is_instance_valid(bo3_format_button):
		bo3_format_button.theme_type_variation = &"PrimaryButton" if is_bo3 else &"GhostButton"
	var exp_btn := find_child("CardFormatExpandedButton", true, false) as Button
	var std_btn := find_child("CardFormatStandardButton", true, false) as Button
	if is_instance_valid(exp_btn):
		exp_btn.theme_type_variation = &"GhostButton" if is_std else &"PrimaryButton"
	if is_instance_valid(std_btn):
		std_btn.theme_type_variation = &"PrimaryButton" if is_std else &"GhostButton"
	for pair in [["AiDiffNoviceButton", "novice"], ["AiDiffStandardButton", "standard"], ["AiDiffTacticalButton", "tactical"]]:
		var dbtn := find_child(str(pair[0]), true, false) as Button
		if is_instance_valid(dbtn):
			dbtn.theme_type_variation = &"PrimaryButton" if diff == str(pair[1]) else &"GhostButton"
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
		var fstr: String = str(top.get("format", ""))
		var fmt_tag: String = "CONSTRUCTED"
		if fstr == "draft":
			fmt_tag = "DRAFT"
		elif fstr == "sealed":
			fmt_tag = "SEALED"
		elif fstr == "gauntlet":
			fmt_tag = "GAUNTLET"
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
			omen_logo.offset_top = 10.0 + float(safe["top"])
			omen_logo.offset_bottom = 86.0 + float(safe["top"])
		else:
			omen_logo.offset_top = 18.0 + float(safe["top"])
			omen_logo.offset_bottom = 132.0 + float(safe["top"])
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
	if is_instance_valid(profile_button):
		profile_button.set_anchors_preset(Control.PRESET_TOP_RIGHT)
		profile_button.offset_top = (16.0 if compact else 24.0) + float(safe["top"])
		profile_button.offset_bottom = (64.0 if compact else 72.0) + float(safe["top"])
		profile_button.offset_right = -(584.0 + float(safe["right"]))
		profile_button.offset_left = -(734.0 + float(safe["right"]))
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

