extends Control

# Modal overlay for optional registered account upgrade, multi-device sign-in, display-name edit, and logout.

const AccountStateStore = preload("res://src/MainMenu/AccountStateStore.gd")
const RankedProfileSocket = preload("res://src/MainMenu/RankedProfileSocket.gd")
const ThemeManager = preload("res://src/Themes/ThemeManager.gd")
const NAV_FONT = preload("res://assets/fonts/BarlowCondensed-SemiBold-Navigation.tres")

signal account_changed()
signal signed_out()

var _socket
var _panel: PanelContainer
var _status_label: Label
var _feedback_label: Label
var _display_name_input: LineEdit
var _email_input: LineEdit
var _password_input: LineEdit
var _all_devices_check: CheckBox
var _upgrade_btn: Button
var _login_btn: Button
var _rename_btn: Button
var _logout_btn: Button
var _pending_action: String = ""

func _ready() -> void:
	name = "AccountPanelOverlay"
	layout_mode = 1
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	visible = false
	_build_ui()

func _process(delta: float) -> void:
	if is_instance_valid(_socket):
		_socket._process(delta)

func open_panel() -> void:
	_refresh_fields()
	_feedback_label.text = ""
	move_to_front()
	visible = true

func close_panel() -> void:
	visible = false
	_close_socket()

func _close_socket() -> void:
	if is_instance_valid(_socket):
		_socket.close()
		_socket = null

func _build_ui() -> void:
	var dimmer := ColorRect.new()
	dimmer.name = "Dimmer"
	dimmer.layout_mode = 1
	dimmer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dimmer.color = Color(0.03, 0.04, 0.05, 0.78)
	dimmer.gui_input.connect(func(ev: InputEvent):
		if ev is InputEventMouseButton and ev.pressed and ev.button_index == MOUSE_BUTTON_LEFT:
			close_panel()
	)
	add_child(dimmer)

	var center := CenterContainer.new()
	center.layout_mode = 1
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(center)

	_panel = PanelContainer.new()
	_panel.name = "AccountCard"
	_panel.custom_minimum_size = Vector2(560, 0)
	var surf_tint: Color = O.get_active_palette().get("surface_tint", Color.WHITE) if is_instance_valid(O) else Color.WHITE
	_panel.add_theme_stylebox_override("panel", ThemeManager.make_textured_panel("modal", surf_tint, 28.0, 24.0))
	center.add_child(_panel)

	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 12)
	_panel.add_child(vbox)

	var header := HBoxContainer.new()
	vbox.add_child(header)
	var title := Label.new()
	title.text = "PLAYER ACCOUNT"
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title.add_theme_font_override("font", NAV_FONT)
	title.add_theme_font_size_override("font_size", 26)
	title.add_theme_color_override("font_color", Color("#E8C46A"))
	header.add_child(title)

	var close_btn := Button.new()
	close_btn.text = "CLOSE"
	close_btn.theme_type_variation = &"GhostButton"
	close_btn.custom_minimum_size = Vector2(96, 36)
	close_btn.pressed.connect(close_panel)
	header.add_child(close_btn)

	_status_label = Label.new()
	_status_label.name = "AccountStatusLabel"
	_status_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_status_label.add_theme_color_override("font_color", Color("#B8C2CC"))
	vbox.add_child(_status_label)

	var name_row := HBoxContainer.new()
	name_row.add_theme_constant_override("separation", 8)
	vbox.add_child(name_row)

	_display_name_input = LineEdit.new()
	_display_name_input.name = "DisplayNameInput"
	_display_name_input.placeholder_text = "Display name (1-32 chars)"
	_display_name_input.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_display_name_input.custom_minimum_size = Vector2(0, 42)
	name_row.add_child(_display_name_input)

	_rename_btn = Button.new()
	_rename_btn.name = "RenameButton"
	_rename_btn.text = "SAVE NAME"
	_rename_btn.theme_type_variation = &"GhostButton"
	_rename_btn.custom_minimum_size = Vector2(130, 42)
	_rename_btn.pressed.connect(_on_save_display_name)
	name_row.add_child(_rename_btn)

	var sep := HSeparator.new()
	vbox.add_child(sep)

	var creds_hint := Label.new()
	creds_hint.text = "Optional: Upgrade your guest profile or sign in on another device."
	creds_hint.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	creds_hint.add_theme_color_override("font_color", Color("#9AA4B2"))
	vbox.add_child(creds_hint)

	_email_input = LineEdit.new()
	_email_input.name = "EmailInput"
	_email_input.placeholder_text = "Email address"
	_email_input.custom_minimum_size = Vector2(0, 42)
	vbox.add_child(_email_input)

	_password_input = LineEdit.new()
	_password_input.name = "PasswordInput"
	_password_input.placeholder_text = "Password (8+ characters)"
	_password_input.secret = true
	_password_input.custom_minimum_size = Vector2(0, 42)
	vbox.add_child(_password_input)

	var action_row := HBoxContainer.new()
	action_row.add_theme_constant_override("separation", 10)
	vbox.add_child(action_row)

	_upgrade_btn = Button.new()
	_upgrade_btn.name = "UpgradeAccountButton"
	_upgrade_btn.text = "UPGRADE GUEST"
	_upgrade_btn.theme_type_variation = &"PrimaryButton"
	_upgrade_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_upgrade_btn.custom_minimum_size = Vector2(0, 44)
	_upgrade_btn.pressed.connect(_on_upgrade_account)
	action_row.add_child(_upgrade_btn)

	_login_btn = Button.new()
	_login_btn.name = "AccountLoginButton"
	_login_btn.text = "SIGN IN"
	_login_btn.theme_type_variation = &"GhostButton"
	_login_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_login_btn.custom_minimum_size = Vector2(0, 44)
	_login_btn.pressed.connect(_on_account_login)
	action_row.add_child(_login_btn)

	var logout_row := HBoxContainer.new()
	logout_row.add_theme_constant_override("separation", 10)
	vbox.add_child(logout_row)

	_all_devices_check = CheckBox.new()
	_all_devices_check.name = "LogoutAllDevicesCheck"
	_all_devices_check.text = "Revoke all devices"
	_all_devices_check.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	logout_row.add_child(_all_devices_check)

	_logout_btn = Button.new()
	_logout_btn.name = "LogoutButton"
	_logout_btn.text = "SIGN OUT / SWITCH ACCOUNT"
	_logout_btn.theme_type_variation = &"GhostButton"
	_logout_btn.custom_minimum_size = Vector2(230, 40)
	_logout_btn.pressed.connect(_on_logout)
	logout_row.add_child(_logout_btn)

	_feedback_label = Label.new()
	_feedback_label.name = "AccountFeedbackLabel"
	_feedback_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_feedback_label.add_theme_color_override("font_color", Color("#E8C46A"))
	vbox.add_child(_feedback_label)

func _refresh_fields() -> void:
	var summary: Dictionary = AccountStateStore.get_account_summary()
	var dn: String = str(summary.get("display_name", ""))
	if dn.is_empty():
		dn = "Guest"
	var linked: Array = summary.get("linked_providers", [])
	var linked_suffix: String = ""
	if not linked.is_empty():
		linked_suffix = " · Linked: " + ", ".join(linked)
	if bool(summary.get("is_registered", false)):
		var email_str: String = str(summary.get("email", ""))
		var id_part: String = " (%s)" % email_str if not email_str.is_empty() else ""
		_status_label.text = "Signed in as %s%s · Registered%s" % [dn, id_part, linked_suffix]
		_upgrade_btn.disabled = not email_str.is_empty()
	else:
		_status_label.text = "Signed in as %s · Guest Session (zero-friction)" % dn
		_upgrade_btn.disabled = false
	if _display_name_input.text.is_empty() and dn != "Guest":
		_display_name_input.text = dn

func _ensure_connected_and_run(action: String) -> void:
	_pending_action = action
	_feedback_label.text = "Connecting..."
	_close_socket()
	_socket = RankedProfileSocket.new()
	_socket.got_login_response.connect(_on_socket_ready)
	_socket.account_response_received.connect(_on_account_response)
	_socket.logout_received.connect(_on_logout_response)
	_socket.connection_failed.connect(func(reason):
		_feedback_label.text = str(reason)
	)
	_socket.connect_to_server()

func _on_socket_ready() -> void:
	if not is_instance_valid(_socket):
		return
	var act: String = _pending_action
	_pending_action = ""
	if act == "rename":
		_socket.update_display_name(_display_name_input.text.strip_edges())
	elif act == "upgrade":
		_socket.upgrade_account(
			_email_input.text.strip_edges(),
			_password_input.text,
			_display_name_input.text.strip_edges())
	elif act == "login":
		_socket.account_login(_email_input.text.strip_edges(), _password_input.text)
	elif act == "logout":
		_socket.logout(_all_devices_check.button_pressed)

func _on_save_display_name() -> void:
	var next_name: String = _display_name_input.text.strip_edges()
	if next_name.is_empty():
		_feedback_label.text = "Enter a display name first."
		return
	_ensure_connected_and_run("rename")

func _on_upgrade_account() -> void:
	if _email_input.text.strip_edges().is_empty() or _password_input.text.length() < 8:
		_feedback_label.text = "Enter a valid email and an 8+ character password."
		return
	_ensure_connected_and_run("upgrade")

func _on_account_login() -> void:
	if _email_input.text.strip_edges().is_empty() or _password_input.text.is_empty():
		_feedback_label.text = "Enter your email and password."
		return
	_ensure_connected_and_run("login")

func _on_logout() -> void:
	_ensure_connected_and_run("logout")

func _on_account_response(resp: Dictionary) -> void:
	if bool(resp.get("success", false)):
		_password_input.text = ""
		_feedback_label.text = "Account updated successfully."
		_refresh_fields()
		account_changed.emit()
	else:
		_feedback_label.text = str(resp.get("error_message", "Account request failed."))

func _on_logout_response(resp: Dictionary) -> void:
	_password_input.text = ""
	_feedback_label.text = str(resp.get("message", "Logged out."))
	_refresh_fields()
	account_changed.emit()
	_close_socket()
	signed_out.emit()
