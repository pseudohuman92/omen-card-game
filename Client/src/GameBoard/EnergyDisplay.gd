extends VBoxContainer

const PlayerAvatar = preload("res://src/GameBoard/PlayerAvatar.gd")

@onready var _avatar_container: PanelContainer = $AvatarContainer
@onready var _avatar_rect: TextureRect = $AvatarContainer/Avatar
var _last_avatar_id: String = ""

func _ready() -> void:
	if not O.settings_changed.is_connected(_on_settings_changed):
		O.settings_changed.connect(_on_settings_changed)
	_apply_avatar_for_id(name, name.contains("Player"))

func _exit_tree() -> void:
	if O.settings_changed.is_connected(_on_settings_changed):
		O.settings_changed.disconnect(_on_settings_changed)

func _on_settings_changed() -> void:
	if name.contains("Player"):
		var pid := GS.playerId if GS != null and GS.playerId != null else ""
		_apply_avatar_for_id(str(pid), true)

# Called only when the displayed player's energy/max-energy/health changes.
func update_player(player):
	var energy = "%d/%d" % [player.get_energy(), player.get_maxEnergy()] if player else "0/0"
	var health = str(player.get_health()) if player else "0"
	var energy_label = find_child("EnergyLabel")
	var health_label = find_child("HealthLabel")
	if energy_label.text != energy:
		energy_label.text = energy
	if health_label.text != health:
		health_label.text = health
	if player != null:
		var is_local := name.contains("Player")
		_apply_avatar_for_id(str(player.get_id()), is_local)

func _apply_avatar_for_id(player_id: String, is_local: bool) -> void:
	if not is_instance_valid(_avatar_rect):
		return
	var preferred := O.player_avatar_id if O != null else PlayerAvatar.DEFAULT_AVATAR_ID
	var avatar_id := PlayerAvatar.avatar_id_for_player(player_id, is_local, preferred)
	if avatar_id == _last_avatar_id and _avatar_rect.texture != null:
		return
	_last_avatar_id = avatar_id
	_avatar_rect.texture = PlayerAvatar.get_avatar_texture(avatar_id)
	_avatar_rect.set_meta("avatar_id", avatar_id)
	if is_instance_valid(_avatar_container):
		_avatar_container.visible = true
		_avatar_container.tooltip_text = PlayerAvatar.get_avatar_display_name(avatar_id)
