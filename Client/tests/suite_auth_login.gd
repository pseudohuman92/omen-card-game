extends RefCounted
## Headless regression suite for OMEN-AUTH-UI-001 (Dedicated Login Screen & Pluggable OAuth Seam).

const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const LoginScreenScene = preload("res://src/Auth/LoginScreen.tscn")
const MainMenuScene = preload("res://src/MainMenu/MainMenu.tscn")

static func run(ctx) -> void:
	var prev_theme := O.theme_id
	var prev_token := GS.session_token
	var prev_sid := GS.session_id
	var prev_dn := GS.display_name
	var temp_session_cfg := "user://auth_login_regression_%d.cfg" % Time.get_ticks_usec()
	AccountStateStore.set_session_path_override(temp_session_cfg)
	AccountStateStore.clear_on_logout()

	# 1. LoginScreen instantiates with Dark Low Fantasy 9-patch PNG StyleBoxTexture & OMEN crest
	var login = LoginScreenScene.instantiate()
	login.auto_connect = false
	login.navigate_on_success = false
	ctx.root.add_child(login)
	await ctx.get_tree().process_frame

	var card := login.find_child("LoginCard", true, false) as PanelContainer
	var crest := login.find_child("OmenCrest", true, false) as TextureRect
	ctx.expect(is_instance_valid(card) and card.get_theme_stylebox("panel") is StyleBoxTexture,
		"LoginScreen card renders OMEN-UI-ASSETS-001 PNG 9-patch StyleBoxTexture")
	ctx.expect(is_instance_valid(crest) and crest.texture is Texture2D,
		"LoginScreen displays OMEN crest texture")

	# 2. Live ThemeManager sync across multiple themes
	for tid in ["parallax_steel", "covenant_amethyst", "high_contrast", "obsidian_amber"]:
		O.set_theme_id(tid, false)
		await ctx.get_tree().process_frame
		ctx.expect(card.get_theme_stylebox("panel") is StyleBoxTexture,
			"LoginScreen preserves PNG StyleBoxTexture plate under theme %s" % tid)

	# 3. Email & Password tabs, password visibility toggle, inline validation, Remember Me
	var display_input := login.find_child("DisplayNameInput", true, false) as LineEdit
	var email_input := login.find_child("EmailInput", true, false) as LineEdit
	var pw_input := login.find_child("PasswordInput", true, false) as LineEdit
	var pw_toggle := login.find_child("PasswordToggleButton", true, false) as Button
	var remember_check := login.find_child("RememberMeCheck", true, false) as CheckBox
	var submit_btn := login.find_child("SubmitAuthButton", true, false) as Button
	var error_banner := login.find_child("ErrorBanner", true, false) as PanelContainer
	var status_label := login.find_child("StatusLabel", true, false) as Label

	ctx.expect(login.get_auth_mode() == "sign_in" and not display_input.visible and submit_btn.text == "SIGN IN",
		"LoginScreen defaults to SIGN IN tab with DisplayNameInput hidden")
	login.set_auth_mode("create_account")
	ctx.expect(login.get_auth_mode() == "create_account" and display_input.visible and submit_btn.text == "CREATE ACCOUNT",
		"Switching to CREATE ACCOUNT tab reveals DisplayNameInput and updates CTA")

	ctx.expect(pw_input.secret and pw_toggle.text == "SHOW",
		"Password field starts masked with SHOW toggle")
	login.toggle_password_visibility()
	ctx.expect(not pw_input.secret and pw_toggle.text == "HIDE",
		"Password visibility toggle unmasks input and updates label to HIDE")
	login.toggle_password_visibility()
	ctx.expect(pw_input.secret and pw_toggle.text == "SHOW",
		"Second password visibility toggle re-masks input")

	email_input.text = "not-an-email"
	pw_input.text = "short"
	ctx.expect(not login.validate_credentials_form().is_empty(),
		"Inline validation rejects invalid email format")
	email_input.text = "player@omen.test"
	pw_input.text = "12345"
	ctx.expect(login.validate_credentials_form().contains("8 to 128"),
		"Create Account validation requires 8+ character password")
	pw_input.text = "ValidPass123!"
	ctx.expect(login.validate_credentials_form().is_empty(),
		"Valid email + 8+ char password passes Create Account validation")

	login.set_auth_mode("sign_in")
	pw_input.text = ""
	ctx.expect(not login.validate_credentials_form().is_empty(),
		"Sign In validation rejects empty password")
	ctx.expect(is_instance_valid(remember_check) and remember_check.button_pressed,
		"Remember Me checkbox exists and defaults to enabled")

	# 4. Federated OAuth buttons: Google, Discord, GitHub, itch.io
	for pid in ["google", "discord", "github", "itch"]:
		var btn := login.find_child("OAuthButton_" + pid, true, false) as Button
		ctx.expect(is_instance_valid(btn), "OAuth button exists for provider %s" % pid)

	# Clicking unconfigured provider shows clear setup status without crashing
	var github_btn := login.find_child("OAuthButton_github", true, false) as Button
	github_btn.pressed.emit()
	ctx.expect(error_banner.visible and status_label.text.contains("GitHub"),
		"Unconfigured OAuth provider displays clear setup status banner")

	# Applying server-advertised providers enables Google & opens code-exchange seam
	var apr = GS.ServerMessages.AuthProvidersResponse.new()
	apr.set_guest_enabled(true)
	apr.set_email_password_enabled(true)
	var p_google = apr.add_providers()
	p_google.set_provider_id("google")
	p_google.set_display_name("Google")
	p_google.set_enabled(true)
	p_google.set_authorization_url("https://accounts.google.com/o/oauth2/v2/auth?state=test_state")
	p_google.set_state("test_state")
	p_google.set_status_message("Google Sign-In ready.")
	var parsed_providers: Array = AccountStateStore.store_auth_providers(apr)
	ctx.expect(parsed_providers.size() == 1 and bool(parsed_providers[0]["enabled"]),
		"AccountStateStore.store_auth_providers parses AuthProvidersResponse proto")
	login.apply_providers_list(parsed_providers)
	var google_btn := login.find_child("OAuthButton_google", true, false) as Button
	google_btn.pressed.emit()
	var oauth_code_box := login.find_child("OAuthCodeBox", true, false) as VBoxContainer
	ctx.expect(is_instance_valid(oauth_code_box) and oauth_code_box.visible,
		"Enabled OAuth provider opens inline authorization code verification box")

	# 5. Prominent Play as Guest button exists
	var guest_btn := login.find_child("PlayAsGuestButton", true, false) as Button
	ctx.expect(is_instance_valid(guest_btn) and guest_btn.text == "PLAY AS GUEST",
		"Prominent PLAY AS GUEST button is rendered")

	# 6. Auto-resume state & session persistence round-trip
	GS.session_token = "tok_saved_123"
	GS.session_id = "sid_saved_123"
	GS.display_name = "SavedKnight"
	AccountStateStore.display_name = "SavedKnight"
	AccountStateStore.account_email = "knight@omen.test"
	AccountStateStore.is_registered = true
	AccountStateStore.linked_providers = ["google"]
	ctx.expect(AccountStateStore.save_session(true) == OK and AccountStateStore.has_saved_session(),
		"AccountStateStore.save_session(true) persists session token to disk")
	var loaded := AccountStateStore.load_saved_session()
	ctx.expect(str(loaded.get("session_token", "")) == "tok_saved_123"
		and str(loaded.get("display_name", "")) == "SavedKnight"
		and (loaded.get("linked_providers", []) as Array).has("google"),
		"AccountStateStore.load_saved_session restores token, display name, and linked providers")

	login.show_auto_resume_state("SavedKnight")
	var auto_box := login.find_child("AutoResumeBox", true, false) as VBoxContainer
	var auto_lbl := login.find_child("AutoResumeLabel", true, false) as Label
	var form_box := login.find_child("LoginFormBox", true, false) as VBoxContainer
	ctx.expect(auto_box.visible and not form_box.visible and auto_lbl.text.contains("Signing in"),
		"Auto-resume displays clean 'Signing in...' state and hides login form")
	login.show_login_form()
	ctx.expect(not auto_box.visible and form_box.visible,
		"show_login_form restores interactive login form")

	# 7. Logout clears saved session and AccountPanel emits signed_out
	AccountStateStore.clear_on_logout()
	ctx.expect(not AccountStateStore.has_saved_session() and GS.session_token.is_empty(),
		"AccountStateStore.clear_on_logout revokes local token and removes saved session file")

	var menu = MainMenuScene.instantiate()
	menu.navigate_to_login_on_logout = false
	ctx.root.add_child(menu)
	await ctx.get_tree().process_frame
	menu.open_account_panel()
	var logout_btn := menu.account_panel.find_child("LogoutButton", true, false) as Button
	ctx.expect(is_instance_valid(logout_btn) and logout_btn.text.contains("SIGN OUT"),
		"AccountPanel exposes SIGN OUT / SWITCH ACCOUNT button")
	var signed_out_flag := [false]
	menu.account_panel.signed_out.connect(func(): signed_out_flag[0] = true)
	menu.account_panel._on_logout_response({"success": true, "message": "Logged out."})
	ctx.expect(signed_out_flag[0], "AccountPanel emits signed_out signal after logout response")

	menu.queue_free()
	login.queue_free()
	AccountStateStore.clear_saved_session()
	AccountStateStore.set_session_path_override("")
	GS.session_token = prev_token
	GS.session_id = prev_sid
	GS.display_name = prev_dn
	O.set_theme_id(prev_theme, false)
	await ctx.get_tree().process_frame
