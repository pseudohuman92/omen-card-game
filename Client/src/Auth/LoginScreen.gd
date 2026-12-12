extends Control
## Dedicated Dark Low Fantasy Login Screen for OMEN (OMEN-AUTH-UI-001).
## Supports auto-resume for saved sessions, Email & Password (Sign In / Create Account),
## server-advertised federated OAuth providers (Google, Discord, GitHub, itch.io),
## and one-click zero-friction Play as Guest.

const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")
const OMEN_LOGO_TEX = preload("res://assets/ui/omen_components/logo/omen_nav_logo.png")
const BG_TEX = preload("res://assets/backgrounds/omen_board_background.png")
const DIVIDER_STYLE = preload("res://assets/ui/kit/styles/ui_divider_ornate_h.tres")

signal login_completed(account_summary: Dictionary)
signal auth_error(message: String)
signal providers_updated(providers: Array)

const MODE_SIGN_IN := "sign_in"
const MODE_CREATE_ACCOUNT := "create_account"

const DEFAULT_PROVIDERS := [
	{"provider_id": "google", "display_name": "Google", "badge": "G", "accent": Color("#E06C58")},
	{"provider_id": "discord", "display_name": "Discord", "badge": "D", "accent": Color("#7A8CFF")},
	{"provider_id": "github", "display_name": "GitHub", "badge": "GH", "accent": Color("#C9D1D9")},
	{"provider_id": "itch", "display_name": "itch.io", "badge": "it", "accent": Color("#FA5C5C")},
]

## Disable automatic network connection in offline unit tests / visual capture scenes.
var auto_connect: bool = true
## Disable scene transition in unit tests that assert login_completed directly.
var navigate_on_success: bool = true

var _mode: String = MODE_SIGN_IN
var _socket
var _pending_action: String = ""
var _pending_oauth_provider: Dictionary = {}
var _providers_by_id: Dictionary = {}
var _is_auto_resuming: bool = false
var _is_busy: bool = false
var _last_error_text: String = ""

# Scene / UI references
var _bg_tex_rect: TextureRect
var _bg_veil: ColorRect
var _scroll: ScrollContainer
var _root_margin: MarginContainer
var _outer_vbox: VBoxContainer
var _logo_rect: TextureRect
var _subtitle_label: Label
var _card_panel: PanelContainer
var _card_vbox: VBoxContainer
var _auto_resume_box: VBoxContainer
var _auto_resume_label: Label
var _auto_resume_cancel_btn: Button
var _form_box: VBoxContainer
var _sign_in_tab_btn: Button
var _create_account_tab_btn: Button
var _display_name_input: LineEdit
var _email_input: LineEdit
var _password_input: LineEdit
var _password_toggle_btn: Button
var _remember_me_check: CheckBox
var _error_banner: PanelContainer
var _error_label: Label
var _submit_btn: Button
var _oauth_grid: GridContainer
var _oauth_buttons: Dictionary = {}
var _oauth_code_box: VBoxContainer
var _oauth_code_hint: Label
var _oauth_code_input: LineEdit
var _oauth_code_submit_btn: Button
var _oauth_code_cancel_btn: Button
var _guest_btn: Button
var _guest_hint_label: Label

func _ready() -> void:
	name = "LoginScreen"
	layout_mode = 3
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	clip_contents = true
	_init_default_providers()
	_build_ui()
	if is_instance_valid(O):
		O.apply_current_theme(self)
		if not O.theme_changed.is_connected(_on_theme_changed):
			O.theme_changed.connect(_on_theme_changed)
	_on_theme_changed()
	_apply_responsive_layout()
	if get_viewport() != null and not get_viewport().size_changed.is_connected(_apply_responsive_layout):
		get_viewport().size_changed.connect(_apply_responsive_layout)
	if auto_connect:
		call_deferred("_begin_startup_flow")

func _process(delta: float) -> void:
	if is_instance_valid(_socket):
		_socket._process(delta)

func _exit_tree() -> void:
	_close_socket()

func _init_default_providers() -> void:
	_providers_by_id.clear()
	for meta in DEFAULT_PROVIDERS:
		var pid: String = str(meta["provider_id"])
		_providers_by_id[pid] = {
			"provider_id": pid,
			"display_name": str(meta["display_name"]),
			"enabled": false,
			"authorization_url": "",
			"state": "",
			"status_message": "%s Sign-In is not configured on this server yet." % str(meta["display_name"]),
		}

func _build_ui() -> void:
	# Background texture & Dark Low Fantasy veil matching MainMenu.tscn
	_bg_tex_rect = TextureRect.new()
	_bg_tex_rect.name = "TableBG"
	_bg_tex_rect.layout_mode = 1
	_bg_tex_rect.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_bg_tex_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_bg_tex_rect.texture = BG_TEX
	_bg_tex_rect.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_bg_tex_rect.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	add_child(_bg_tex_rect)

	_bg_veil = ColorRect.new()
	_bg_veil.name = "BackgroundVeil"
	_bg_veil.layout_mode = 1
	_bg_veil.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_bg_veil.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_bg_veil.color = Color(0.043137, 0.05098, 0.054902, 0.56)
	add_child(_bg_veil)

	_scroll = ScrollContainer.new()
	_scroll.name = "LoginScroll"
	_scroll.layout_mode = 1
	_scroll.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	_scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_AUTO
	add_child(_scroll)

	var center := CenterContainer.new()
	center.name = "LoginCenter"
	center.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	center.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_scroll.add_child(center)

	_root_margin = MarginContainer.new()
	_root_margin.name = "LoginMargin"
	_root_margin.add_theme_constant_override("margin_left", 24)
	_root_margin.add_theme_constant_override("margin_right", 24)
	_root_margin.add_theme_constant_override("margin_top", 24)
	_root_margin.add_theme_constant_override("margin_bottom", 24)
	center.add_child(_root_margin)

	_outer_vbox = VBoxContainer.new()
	_outer_vbox.name = "LoginOuterVBox"
	_outer_vbox.alignment = BoxContainer.ALIGNMENT_CENTER
	_outer_vbox.add_theme_constant_override("separation", 14)
	_root_margin.add_child(_outer_vbox)

	# OMEN Crest / Logo
	_logo_rect = TextureRect.new()
	_logo_rect.name = "OmenCrest"
	_logo_rect.texture = OMEN_LOGO_TEX
	_logo_rect.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_logo_rect.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_logo_rect.custom_minimum_size = Vector2(360, 118)
	_logo_rect.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	_logo_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_outer_vbox.add_child(_logo_rect)

	_subtitle_label = Label.new()
	_subtitle_label.name = "LoginTagline"
	_subtitle_label.text = "SIGN IN TO CONTINUE YOUR LEDGER"
	_subtitle_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_subtitle_label.add_theme_font_override("font", NAV_FONT)
	_subtitle_label.add_theme_font_size_override("font_size", 16)
	_subtitle_label.add_theme_color_override("font_color", Color("#C8A24B"))
	_outer_vbox.add_child(_subtitle_label)

	# Sculpted 9-patch PNG modal plate
	_card_panel = PanelContainer.new()
	_card_panel.name = "LoginCard"
	_card_panel.custom_minimum_size = Vector2(520, 0)
	_outer_vbox.add_child(_card_panel)

	_card_vbox = VBoxContainer.new()
	_card_vbox.name = "LoginCardVBox"
	_card_vbox.add_theme_constant_override("separation", 12)
	_card_panel.add_child(_card_vbox)

	# Auto-Resume ("Signing in...") container
	_auto_resume_box = VBoxContainer.new()
	_auto_resume_box.name = "AutoResumeBox"
	_auto_resume_box.visible = false
	_auto_resume_box.alignment = BoxContainer.ALIGNMENT_CENTER
	_auto_resume_box.add_theme_constant_override("separation", 14)
	_card_vbox.add_child(_auto_resume_box)

	_auto_resume_label = Label.new()
	_auto_resume_label.name = "AutoResumeLabel"
	_auto_resume_label.text = "Signing in..."
	_auto_resume_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_auto_resume_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_auto_resume_label.add_theme_font_override("font", NAV_FONT)
	_auto_resume_label.add_theme_font_size_override("font_size", 22)
	_auto_resume_label.add_theme_color_override("font_color", Color("#E8C46A"))
	_auto_resume_box.add_child(_auto_resume_label)

	_auto_resume_cancel_btn = Button.new()
	_auto_resume_cancel_btn.name = "CancelAutoResumeButton"
	_auto_resume_cancel_btn.text = "SWITCH ACCOUNT"
	_auto_resume_cancel_btn.theme_type_variation = &"GhostButton"
	_auto_resume_cancel_btn.custom_minimum_size = Vector2(200, 42)
	_auto_resume_cancel_btn.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	_auto_resume_cancel_btn.pressed.connect(_on_cancel_auto_resume)
	_auto_resume_box.add_child(_auto_resume_cancel_btn)

	# Main Login Form Container
	_form_box = VBoxContainer.new()
	_form_box.name = "LoginFormBox"
	_form_box.add_theme_constant_override("separation", 11)
	_card_vbox.add_child(_form_box)

	# Mode Tabs: SIGN IN | CREATE ACCOUNT
	var tab_row := HBoxContainer.new()
	tab_row.name = "AuthModeTabs"
	tab_row.add_theme_constant_override("separation", 8)
	_form_box.add_child(tab_row)

	_sign_in_tab_btn = Button.new()
	_sign_in_tab_btn.name = "SignInTabButton"
	_sign_in_tab_btn.text = "SIGN IN"
	_sign_in_tab_btn.toggle_mode = true
	_sign_in_tab_btn.button_pressed = true
	_sign_in_tab_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_sign_in_tab_btn.custom_minimum_size = Vector2(0, 42)
	_sign_in_tab_btn.add_theme_font_override("font", NAV_FONT)
	_sign_in_tab_btn.add_theme_font_size_override("font_size", 17)
	_sign_in_tab_btn.pressed.connect(func(): set_auth_mode(MODE_SIGN_IN))
	tab_row.add_child(_sign_in_tab_btn)

	_create_account_tab_btn = Button.new()
	_create_account_tab_btn.name = "CreateAccountTabButton"
	_create_account_tab_btn.text = "CREATE ACCOUNT"
	_create_account_tab_btn.toggle_mode = true
	_create_account_tab_btn.button_pressed = false
	_create_account_tab_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_create_account_tab_btn.custom_minimum_size = Vector2(0, 42)
	_create_account_tab_btn.add_theme_font_override("font", NAV_FONT)
	_create_account_tab_btn.add_theme_font_size_override("font_size", 17)
	_create_account_tab_btn.pressed.connect(func(): set_auth_mode(MODE_CREATE_ACCOUNT))
	tab_row.add_child(_create_account_tab_btn)

	# Inline Error / Status Banner
	_error_banner = PanelContainer.new()
	_error_banner.name = "ErrorBanner"
	_error_banner.visible = false
	_form_box.add_child(_error_banner)

	_error_label = Label.new()
	_error_label.name = "StatusLabel"
	_error_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_error_label.add_theme_font_size_override("font_size", 14)
	_error_banner.add_child(_error_label)

	# Display Name (Create Account only)
	_display_name_input = LineEdit.new()
	_display_name_input.name = "DisplayNameInput"
	_display_name_input.placeholder_text = "Display name (optional, 1-32 chars)"
	_display_name_input.custom_minimum_size = Vector2(0, 44)
	_display_name_input.visible = false
	_display_name_input.text_submitted.connect(func(_t): _on_submit_pressed())
	_form_box.add_child(_display_name_input)

	# Email
	_email_input = LineEdit.new()
	_email_input.name = "EmailInput"
	_email_input.placeholder_text = "Email address"
	_email_input.custom_minimum_size = Vector2(0, 44)
	_email_input.text_submitted.connect(func(_t): _on_submit_pressed())
	_form_box.add_child(_email_input)

	# Password + Show/Hide visibility toggle
	var pw_row := HBoxContainer.new()
	pw_row.name = "PasswordRow"
	pw_row.add_theme_constant_override("separation", 8)
	_form_box.add_child(pw_row)

	_password_input = LineEdit.new()
	_password_input.name = "PasswordInput"
	_password_input.placeholder_text = "Password"
	_password_input.secret = true
	_password_input.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_password_input.custom_minimum_size = Vector2(0, 44)
	_password_input.text_submitted.connect(func(_t): _on_submit_pressed())
	pw_row.add_child(_password_input)

	_password_toggle_btn = Button.new()
	_password_toggle_btn.name = "PasswordToggleButton"
	_password_toggle_btn.text = "SHOW"
	_password_toggle_btn.theme_type_variation = &"GhostButton"
	_password_toggle_btn.custom_minimum_size = Vector2(78, 44)
	_password_toggle_btn.tooltip_text = "Show or hide password"
	_password_toggle_btn.pressed.connect(toggle_password_visibility)
	pw_row.add_child(_password_toggle_btn)

	# Remember Me toggle
	_remember_me_check = CheckBox.new()
	_remember_me_check.name = "RememberMeCheck"
	_remember_me_check.text = "Remember me on this device"
	_remember_me_check.button_pressed = AccountStateStore.remember_me
	_form_box.add_child(_remember_me_check)

	# Primary Submit Button
	_submit_btn = Button.new()
	_submit_btn.name = "SubmitAuthButton"
	_submit_btn.text = "SIGN IN"
	_submit_btn.theme_type_variation = &"PrimaryButton"
	_submit_btn.custom_minimum_size = Vector2(0, 48)
	_submit_btn.add_theme_font_override("font", NAV_FONT)
	_submit_btn.add_theme_font_size_override("font_size", 19)
	_submit_btn.pressed.connect(_on_submit_pressed)
	_form_box.add_child(_submit_btn)

	# Ornate Divider: OR CONTINUE WITH
	_form_box.add_child(_build_section_divider("OR CONTINUE WITH"))

	# Federated OAuth Buttons (2x2 Grid: Google, Discord, GitHub, itch.io)
	_oauth_grid = GridContainer.new()
	_oauth_grid.name = "OAuthProvidersGrid"
	_oauth_grid.columns = 2
	_oauth_grid.add_theme_constant_override("h_separation", 10)
	_oauth_grid.add_theme_constant_override("v_separation", 10)
	_form_box.add_child(_oauth_grid)

	_oauth_buttons.clear()
	for meta in DEFAULT_PROVIDERS:
		var pid: String = str(meta["provider_id"])
		var btn := _create_oauth_button(pid, str(meta["display_name"]), str(meta["badge"]), meta["accent"])
		_oauth_buttons[pid] = btn
		_oauth_grid.add_child(btn)

	# Inline OAuth Code Exchange Seam (visible when user clicks a configured provider)
	_oauth_code_box = VBoxContainer.new()
	_oauth_code_box.name = "OAuthCodeBox"
	_oauth_code_box.visible = false
	_oauth_code_box.add_theme_constant_override("separation", 8)
	_form_box.add_child(_oauth_code_box)

	_oauth_code_hint = Label.new()
	_oauth_code_hint.name = "OAuthCodeHint"
	_oauth_code_hint.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_oauth_code_hint.add_theme_font_size_override("font_size", 13)
	_oauth_code_hint.add_theme_color_override("font_color", Color("#D8DCE2"))
	_oauth_code_box.add_child(_oauth_code_hint)

	var code_row := HBoxContainer.new()
	code_row.add_theme_constant_override("separation", 8)
	_oauth_code_box.add_child(code_row)

	_oauth_code_input = LineEdit.new()
	_oauth_code_input.name = "OAuthCodeInput"
	_oauth_code_input.placeholder_text = "Paste authorization code from browser"
	_oauth_code_input.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_oauth_code_input.custom_minimum_size = Vector2(0, 40)
	_oauth_code_input.text_submitted.connect(func(_t): _on_oauth_code_submit())
	code_row.add_child(_oauth_code_input)

	_oauth_code_submit_btn = Button.new()
	_oauth_code_submit_btn.name = "CompleteOAuthButton"
	_oauth_code_submit_btn.text = "VERIFY"
	_oauth_code_submit_btn.theme_type_variation = &"PrimaryButton"
	_oauth_code_submit_btn.custom_minimum_size = Vector2(92, 40)
	_oauth_code_submit_btn.pressed.connect(_on_oauth_code_submit)
	code_row.add_child(_oauth_code_submit_btn)

	_oauth_code_cancel_btn = Button.new()
	_oauth_code_cancel_btn.name = "CancelOAuthButton"
	_oauth_code_cancel_btn.text = "CANCEL"
	_oauth_code_cancel_btn.theme_type_variation = &"GhostButton"
	_oauth_code_cancel_btn.custom_minimum_size = Vector2(86, 40)
	_oauth_code_cancel_btn.pressed.connect(_hide_oauth_code_box)
	code_row.add_child(_oauth_code_cancel_btn)

	# Ornate Divider: QUICK PLAY
	_form_box.add_child(_build_section_divider("OR JUMP STRAIGHT IN"))

	# Prominent Zero-Friction Play as Guest Button
	_guest_btn = Button.new()
	_guest_btn.name = "PlayAsGuestButton"
	_guest_btn.text = "PLAY AS GUEST"
	_guest_btn.theme_type_variation = &"GhostButton"
	_guest_btn.custom_minimum_size = Vector2(0, 48)
	_guest_btn.add_theme_font_override("font", NAV_FONT)
	_guest_btn.add_theme_font_size_override("font_size", 19)
	_guest_btn.pressed.connect(_on_play_as_guest_pressed)
	_form_box.add_child(_guest_btn)

	_guest_hint_label = Label.new()
	_guest_hint_label.name = "GuestHintLabel"
	_guest_hint_label.text = "No account required — upgrade later anytime without losing decks, rank, shards, or cosmetics."
	_guest_hint_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_guest_hint_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_guest_hint_label.add_theme_font_size_override("font_size", 12)
	_guest_hint_label.add_theme_color_override("font_color", Color("#9EA8B3"))
	_form_box.add_child(_guest_hint_label)

	set_auth_mode(MODE_SIGN_IN)
	_refresh_oauth_buttons()

func _build_section_divider(caption: String) -> HBoxContainer:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 10)
	row.alignment = BoxContainer.ALIGNMENT_CENTER

	var left_sep := HSeparator.new()
	left_sep.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	left_sep.add_theme_stylebox_override("separator", DIVIDER_STYLE)
	row.add_child(left_sep)

	var lbl := Label.new()
	lbl.text = caption
	lbl.add_theme_font_override("font", NAV_FONT)
	lbl.add_theme_font_size_override("font_size", 12)
	lbl.add_theme_color_override("font_color", Color("#8F99A3"))
	row.add_child(lbl)

	var right_sep := HSeparator.new()
	right_sep.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	right_sep.add_theme_stylebox_override("separator", DIVIDER_STYLE)
	row.add_child(right_sep)
	return row

func _create_oauth_button(provider_id: String, display_name: String, badge: String, accent: Color) -> Button:
	var btn := Button.new()
	btn.name = "OAuthButton_" + provider_id
	btn.text = "[%s]  %s" % [badge, display_name]
	btn.theme_type_variation = &"GhostButton"
	btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	btn.custom_minimum_size = Vector2(0, 44)
	btn.add_theme_font_override("font", NAV_FONT)
	btn.add_theme_font_size_override("font_size", 16)
	btn.set_meta("provider_id", provider_id)
	btn.set_meta("provider_accent", accent)
	btn.set_meta("provider_badge", badge)
	btn.pressed.connect(func(): _on_oauth_provider_pressed(provider_id))
	return btn

func _on_theme_changed(_theme_id: String = "") -> void:
	var palette: Dictionary = O.get_active_palette() if is_instance_valid(O) else ThemeManager.get_palette(ThemeManager.DEFAULT_THEME_ID)
	var surf_tint: Color = palette.get("surface_tint", Color.WHITE)
	var accent: Color = palette.get("accent", Color("#C8A24B"))
	var text_sec: Color = palette.get("text_secondary", Color("#B6B9B7"))
	var bg_tint: Color = palette.get("menu_bg_tint", Color(0.2, 0.22, 0.23, 1.0))
	var veil_color: Color = palette.get("veil_color", Color(0.043137, 0.05098, 0.054902, 0.56))
	if is_instance_valid(_bg_tex_rect):
		_bg_tex_rect.modulate = bg_tint
	if is_instance_valid(_bg_veil):
		_bg_veil.color = Color(veil_color.r, veil_color.g, veil_color.b, clampf(veil_color.a + 0.08, 0.45, 0.78))
	if is_instance_valid(_card_panel):
		_card_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_panel("modal", surf_tint, 28.0, 22.0))
	if is_instance_valid(_error_banner):
		_error_banner.add_theme_stylebox_override("panel", ThemeManager.make_textured_panel("popup", Color(1.05, 0.86, 0.80, 0.96), 14.0, 10.0))
	if is_instance_valid(_subtitle_label):
		_subtitle_label.add_theme_color_override("font_color", accent)
	if is_instance_valid(_auto_resume_label):
		_auto_resume_label.add_theme_color_override("font_color", accent)
	if is_instance_valid(_guest_hint_label):
		_guest_hint_label.add_theme_color_override("font_color", text_sec)

func _apply_responsive_layout() -> void:
	if get_viewport() == null:
		return
	var vp: Vector2 = get_viewport().get_visible_rect().size
	if vp.x <= 0.0 or vp.y <= 0.0:
		return
	var is_compact_mobile: bool = vp.x < 680.0 or vp.y < 520.0
	var is_720p: bool = vp.y <= 780.0 and not is_compact_mobile
	var card_w: float = clampf(vp.x - 40.0, 320.0, 520.0)
	if is_instance_valid(_card_panel):
		_card_panel.custom_minimum_size.x = card_w
	if is_instance_valid(_logo_rect):
		if is_compact_mobile:
			_logo_rect.custom_minimum_size = Vector2(minf(240.0, card_w - 24.0), 72.0)
		elif is_720p:
			_logo_rect.custom_minimum_size = Vector2(290.0, 88.0)
		else:
			_logo_rect.custom_minimum_size = Vector2(360.0, 118.0)
	if is_instance_valid(_root_margin):
		var pad_v: int = 10 if (is_compact_mobile or is_720p) else 24
		var pad_h: int = 12 if is_compact_mobile else 24
		_root_margin.add_theme_constant_override("margin_top", pad_v)
		_root_margin.add_theme_constant_override("margin_bottom", pad_v)
		_root_margin.add_theme_constant_override("margin_left", pad_h)
		_root_margin.add_theme_constant_override("margin_right", pad_h)
	if is_instance_valid(_outer_vbox):
		_outer_vbox.add_theme_constant_override("separation", 8 if (is_compact_mobile or is_720p) else 14)
	if is_instance_valid(_oauth_grid):
		_oauth_grid.columns = 1 if vp.x < 420.0 else 2

## Public mode switcher: MODE_SIGN_IN or MODE_CREATE_ACCOUNT.
func set_auth_mode(next_mode: String) -> void:
	_mode = MODE_CREATE_ACCOUNT if next_mode == MODE_CREATE_ACCOUNT else MODE_SIGN_IN
	var is_create: bool = _mode == MODE_CREATE_ACCOUNT
	if is_instance_valid(_sign_in_tab_btn):
		_sign_in_tab_btn.button_pressed = not is_create
		_sign_in_tab_btn.theme_type_variation = &"PrimaryButton" if not is_create else &"GhostButton"
	if is_instance_valid(_create_account_tab_btn):
		_create_account_tab_btn.button_pressed = is_create
		_create_account_tab_btn.theme_type_variation = &"PrimaryButton" if is_create else &"GhostButton"
	if is_instance_valid(_display_name_input):
		_display_name_input.visible = is_create
	if is_instance_valid(_password_input):
		_password_input.placeholder_text = "Password (8+ characters)" if is_create else "Password"
	if is_instance_valid(_submit_btn):
		_submit_btn.text = "CREATE ACCOUNT" if is_create else "SIGN IN"
	clear_banner()

func get_auth_mode() -> String:
	return _mode

func toggle_password_visibility() -> void:
	if not is_instance_valid(_password_input):
		return
	_password_input.secret = not _password_input.secret
	if is_instance_valid(_password_toggle_btn):
		_password_toggle_btn.text = "SHOW" if _password_input.secret else "HIDE"

func show_banner(message: String, is_error: bool = true) -> void:
	_last_error_text = message if is_error else ""
	if not is_instance_valid(_error_banner) or not is_instance_valid(_error_label):
		return
	_error_label.text = message
	_error_label.add_theme_color_override("font_color", Color("#FFB4A8") if is_error else Color("#E8C46A"))
	_error_banner.visible = not message.is_empty()
	if is_error and not message.is_empty():
		auth_error.emit(message)

func clear_banner() -> void:
	_last_error_text = ""
	if is_instance_valid(_error_banner):
		_error_banner.visible = false
	if is_instance_valid(_error_label):
		_error_label.text = ""

func show_auto_resume_state(account_label: String = "") -> void:
	_is_auto_resuming = true
	if is_instance_valid(_auto_resume_box):
		_auto_resume_box.visible = true
	if is_instance_valid(_form_box):
		_form_box.visible = false
	if is_instance_valid(_auto_resume_label):
		_auto_resume_label.text = "Signing in as %s..." % account_label if not account_label.is_empty() else "Signing in..."

func show_login_form() -> void:
	_is_auto_resuming = false
	_set_busy(false)
	if is_instance_valid(_auto_resume_box):
		_auto_resume_box.visible = false
	if is_instance_valid(_form_box):
		_form_box.visible = true

func _set_busy(busy: bool, status_text: String = "") -> void:
	_is_busy = busy
	if is_instance_valid(_submit_btn):
		_submit_btn.disabled = busy
	if is_instance_valid(_guest_btn):
		_guest_btn.disabled = busy
	if is_instance_valid(_oauth_code_submit_btn):
		_oauth_code_submit_btn.disabled = busy
	if busy and not status_text.is_empty():
		show_banner(status_text, false)

static func is_valid_email(raw_email: String) -> bool:
	var trimmed := raw_email.strip_edges()
	if trimmed.length() < 5 or trimmed.length() > 120 or trimmed.contains(" "):
		return false
	var at := trimmed.find("@")
	if at <= 0 or at != trimmed.rfind("@") or at >= trimmed.length() - 3:
		return false
	var domain := trimmed.substr(at + 1)
	var dot := domain.rfind(".")
	return dot > 0 and dot < domain.length() - 1

func validate_credentials_form() -> String:
	var email := _email_input.text.strip_edges() if is_instance_valid(_email_input) else ""
	var pw := _password_input.text if is_instance_valid(_password_input) else ""
	if not is_valid_email(email):
		return "Please enter a valid email address."
	if _mode == MODE_CREATE_ACCOUNT:
		if pw.length() < 8 or pw.length() > 128:
			return "Password must be 8 to 128 characters."
	else:
		if pw.is_empty():
			return "Please enter your password."
	return ""

func apply_providers_list(providers: Array) -> void:
	for entry in providers:
		if entry is Dictionary:
			var pid := str(entry.get("provider_id", "")).strip_edges().to_lower()
			if not pid.is_empty():
				_providers_by_id[pid] = entry.duplicate()
	_refresh_oauth_buttons()
	providers_updated.emit(_providers_by_id.values())

func _refresh_oauth_buttons() -> void:
	for meta in DEFAULT_PROVIDERS:
		var pid: String = str(meta["provider_id"])
		var btn := _oauth_buttons.get(pid) as Button
		if not is_instance_valid(btn):
			continue
		var info: Dictionary = _providers_by_id.get(pid, {})
		var enabled: bool = bool(info.get("enabled", false))
		var badge: String = str(meta["badge"])
		var label_name: String = str(info.get("display_name", meta["display_name"]))
		var status_msg: String = str(info.get("status_message", ""))
		btn.text = "[%s]  %s" % [badge, label_name]
		btn.tooltip_text = status_msg if not status_msg.is_empty() else label_name
		btn.modulate = Color(1.0, 1.0, 1.0, 1.0) if enabled else Color(0.76, 0.78, 0.82, 0.86)

func _begin_startup_flow() -> void:
	var saved: Dictionary = AccountStateStore.load_saved_session()
	if not saved.is_empty() and not str(saved.get("session_token", "")).is_empty():
		GS.session_token = str(saved.get("session_token", ""))
		GS.session_id = str(saved.get("session_id", ""))
		GS.display_name = str(saved.get("display_name", ""))
		AccountStateStore.account_email = str(saved.get("email", ""))
		AccountStateStore.is_registered = bool(saved.get("is_registered", false))
		AccountStateStore.remember_me = bool(saved.get("remember_me", true))
		if is_instance_valid(_remember_me_check):
			_remember_me_check.button_pressed = AccountStateStore.remember_me
		var label_name := str(saved.get("display_name", ""))
		if label_name.is_empty():
			label_name = str(saved.get("email", ""))
		show_auto_resume_state(label_name)
		_connect_and_run("auto_resume")
		return
	show_login_form()
	_connect_and_run("fetch_providers")

func _on_cancel_auto_resume() -> void:
	_close_socket()
	AccountStateStore.clear_saved_session()
	GS.session_token = ""
	show_login_form()
	show_banner("Auto-resume cancelled. Choose a sign-in method below.", false)
	if auto_connect:
		_connect_and_run("fetch_providers")

func _on_submit_pressed() -> void:
	if _is_busy:
		return
	var err := validate_credentials_form()
	if not err.is_empty():
		show_banner(err, true)
		return
	clear_banner()
	_hide_oauth_code_box()
	if _mode == MODE_CREATE_ACCOUNT:
		_set_busy(true, "Creating account...")
		_connect_and_run("create_account")
	else:
		_set_busy(true, "Signing in...")
		_connect_and_run("email_login")

func _on_play_as_guest_pressed() -> void:
	if _is_busy:
		return
	clear_banner()
	_hide_oauth_code_box()
	_set_busy(true, "Starting guest session...")
	_connect_and_run("guest")

func _on_oauth_provider_pressed(provider_id: String) -> void:
	if _is_busy:
		return
	var info: Dictionary = _providers_by_id.get(provider_id, {})
	var enabled: bool = bool(info.get("enabled", false))
	var display_name: String = str(info.get("display_name", provider_id.capitalize()))
	if not enabled:
		var msg := str(info.get("status_message", ""))
		if msg.is_empty():
			msg = "%s Sign-In is not configured on this server yet." % display_name
		show_banner(msg, false)
		return
	_pending_oauth_provider = info.duplicate()
	var auth_url: String = str(info.get("authorization_url", ""))
	if not auth_url.is_empty() and DisplayServer.get_name() != "headless":
		OS.shell_open(auth_url)
	if is_instance_valid(_oauth_code_hint):
		_oauth_code_hint.text = "Complete %s sign-in in your browser, then paste the authorization code below:" % display_name
	if is_instance_valid(_oauth_code_input):
		_oauth_code_input.text = ""
	if is_instance_valid(_oauth_code_box):
		_oauth_code_box.visible = true
	clear_banner()

func _hide_oauth_code_box() -> void:
	_pending_oauth_provider = {}
	if is_instance_valid(_oauth_code_box):
		_oauth_code_box.visible = false
	if is_instance_valid(_oauth_code_input):
		_oauth_code_input.text = ""

func _on_oauth_code_submit() -> void:
	if _is_busy or _pending_oauth_provider.is_empty():
		return
	var code := _oauth_code_input.text.strip_edges() if is_instance_valid(_oauth_code_input) else ""
	if code.is_empty():
		show_banner("Please enter the authorization code from your browser.", true)
		return
	clear_banner()
	_set_busy(true, "Verifying %s sign-in..." % str(_pending_oauth_provider.get("display_name", "OAuth")))
	_connect_and_run("oauth_exchange")

func _connect_and_run(action: String) -> void:
	_pending_action = action
	_close_socket()
	_socket = RankedProfileSocket.new()
	_socket.auto_authenticate = false
	_socket.socket_opened.connect(_on_socket_opened)
	_socket.auth_providers_received.connect(_on_auth_providers_received)
	_socket.got_login_response.connect(_on_login_response)
	_socket.account_response_received.connect(_on_account_response)
	_socket.connection_failed.connect(_on_connection_failed)
	var err = _socket.connect_to_server()
	if err != OK:
		_on_connection_failed("Could not connect to server (%s)." % error_string(err))

func _close_socket() -> void:
	if is_instance_valid(_socket):
		_socket.close()
		_socket = null

func _on_socket_opened() -> void:
	if not is_instance_valid(_socket):
		return
	var act := _pending_action
	if act == "fetch_providers":
		_pending_action = ""
		_socket.get_auth_providers()
	elif act == "auto_resume":
		_socket.authenticate_session(GS.session_token, GS.display_name)
	elif act == "guest":
		_socket.authenticate_session(GS.session_token, GS.display_name)
	elif act == "email_login":
		_socket.account_login(_email_input.text.strip_edges(), _password_input.text)
	elif act == "create_account":
		# Authenticate (reusing guest session if present, or creating a new profile) then upgrade with email/password.
		_socket.authenticate_session(GS.session_token, _display_name_input.text.strip_edges())
	elif act == "oauth_exchange":
		var pid := str(_pending_oauth_provider.get("provider_id", ""))
		var state := str(_pending_oauth_provider.get("state", ""))
		var code := _oauth_code_input.text.strip_edges() if is_instance_valid(_oauth_code_input) else ""
		_socket.authenticate_oauth(pid, code, state)

func _on_auth_providers_received(providers: Array, _guest_enabled: bool, _email_enabled: bool) -> void:
	apply_providers_list(providers)

func _on_account_response(resp: Dictionary) -> void:
	var ok: bool = bool(resp.get("success", false))
	if not ok:
		_pending_action = ""
		_set_busy(false)
		show_banner(str(resp.get("error_message", "Authentication failed.")), true)
		return
	# AccountLogin and AuthenticateOAuth emit AccountResponse followed by LoginResponse;
	# UpgradeAccount (create_account) completes on AccountResponse.
	if _pending_action == "create_account_upgrade":
		_pending_action = ""
		_complete_sign_in()

func _on_login_response() -> void:
	if _pending_action == "create_account":
		# Now upgrade the authenticated session with email + password (preserving any guest progress).
		_pending_action = "create_account_upgrade"
		if is_instance_valid(_socket):
			_socket.upgrade_account(
				_email_input.text.strip_edges(),
				_password_input.text,
				_display_name_input.text.strip_edges())
		return
	if _pending_action == "auto_resume" or _pending_action == "guest" \
			or _pending_action == "email_login" or _pending_action == "oauth_exchange":
		_pending_action = ""
		_complete_sign_in()

func _on_connection_failed(reason: String) -> void:
	var was_auto := _is_auto_resuming or _pending_action == "auto_resume"
	var was_fetch := _pending_action == "fetch_providers"
	_pending_action = ""
	_close_socket()
	if was_auto:
		AccountStateStore.clear_saved_session()
		GS.session_token = ""
		show_login_form()
		show_banner("Could not resume previous session. Please sign in again.", true)
		return
	if was_fetch:
		# Silently keep default offline provider list when server is unreachable on boot.
		return
	_set_busy(false)
	show_banner(reason if not reason.is_empty() else "Could not reach the OMEN server.", true)

func _complete_sign_in() -> void:
	var remember: bool = _remember_me_check.button_pressed if is_instance_valid(_remember_me_check) else true
	AccountStateStore.save_session(remember)
	_set_busy(false)
	_close_socket()
	var summary := AccountStateStore.get_account_summary()
	login_completed.emit(summary)
	if navigate_on_success and is_inside_tree() and get_tree() != null:
		get_tree().change_scene_to_file("res://src/MainMenu/MainMenu.tscn")
