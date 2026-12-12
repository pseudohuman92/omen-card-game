extends Node
## Graphical visual-capture check for OMEN-AUTH-UI-001 (run under xvfb-run -a).
## Captures 4 screenshots across desktop 1080p, 720p, mobile portrait, and auto-resume states:
##   1. login_01_desktop_1080p.png — 1920x1080 Sign In tab + OAuth providers + Play as Guest
##   2. login_02_desktop_720p_create.png — 1280x720 Create Account tab + Display Name + Remember Me
##   3. login_03_mobile_compact.png — 390x844 mobile portrait responsive layout
##   4. login_04_auto_resume.png — 1280x720 "Signing in..." auto-resume state

const LoginScreenScene = preload("res://src/Auth/LoginScreen.tscn")
const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")

func _ready() -> void:
	call_deferred("_run_captures")

func _run_captures() -> void:
	var out_dir := OS.get_environment("OMEN_LOGIN_SHOTS_DIR")
	if out_dir.is_empty():
		out_dir = "/tmp/omen-login-screenshots"
	DirAccess.make_dir_recursive_absolute(out_dir)

	var temp_cfg := "user://visual_login_capture_%d.cfg" % Time.get_ticks_usec()
	AccountStateStore.set_session_path_override(temp_cfg)
	AccountStateStore.clear_on_logout()

	var login = LoginScreenScene.instantiate()
	login.auto_connect = false
	login.navigate_on_success = false
	get_tree().root.add_child(login)
	login.apply_providers_list([
		{"provider_id": "google", "display_name": "Google", "enabled": true, "authorization_url": "https://accounts.google.com/o/oauth2/v2/auth", "state": "s1", "status_message": "Google Sign-In ready."},
		{"provider_id": "discord", "display_name": "Discord", "enabled": true, "authorization_url": "https://discord.com/oauth2/authorize", "state": "s2", "status_message": "Discord Sign-In ready."},
		{"provider_id": "github", "display_name": "GitHub", "enabled": false, "authorization_url": "", "state": "", "status_message": "GitHub Sign-In is not configured on this server."},
		{"provider_id": "itch", "display_name": "itch.io", "enabled": false, "authorization_url": "", "state": "", "status_message": "itch.io Sign-In is not configured on this server."},
	])

	# 1. Desktop 1920x1080 Sign In
	get_window().size = Vector2i(1920, 1080)
	for _i in range(8):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("login_01_desktop_1080p.png"))

	# 2. Desktop 1280x720 Create Account tab
	get_window().size = Vector2i(1280, 720)
	login.set_auth_mode("create_account")
	for _i in range(8):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("login_02_desktop_720p_create.png"))

	# 3. Mobile portrait 390x844 Sign In
	get_window().size = Vector2i(390, 844)
	login.set_auth_mode("sign_in")
	for _i in range(8):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("login_03_mobile_compact.png"))

	# 4. Auto-resume "Signing in..." state @ 1280x720
	get_window().size = Vector2i(1280, 720)
	login.show_auto_resume_state("Archivist")
	for _i in range(8):
		await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(out_dir.path_join("login_04_auto_resume.png"))

	login.queue_free()
	AccountStateStore.clear_saved_session()
	AccountStateStore.set_session_path_override("")
	await get_tree().process_frame
	print("OMEN_LOGIN_VISUAL_CAPTURE_OK: ", out_dir)
	get_tree().quit(0)
