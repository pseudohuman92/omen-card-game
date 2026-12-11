extends RefCounted
## Consolidated headless client regressions for OMEN-EMOTES-001:
## Starter asset catalog, RankedGameSocket non-blocking EmoteEvent decoding, GameBoard HUD
## emote picker & layout, animated popup lifecycle & rapid replacement, Reduced-Motion fallback,
## cooldown feedback, spectator guard, and persistent Mute Opponent Emotes toggle.

const EmoteCatalog = preload("res://src/GameBoard/EmoteCatalog.gd")
const MotionTokens = preload("res://src/GlobalScripts/MotionTokens.gd")

class CaptureRankedSocket:
	extends "res://src/GameBoard/RankedGameSocket.gd"
	var sent_emote_ids: Array[String] = []
	func send_emote(emote_id: String) -> int:
		if GS.is_spectating_ai_match:
			return ERR_UNAUTHORIZED
		if emote_id.is_empty():
			return ERR_INVALID_PARAMETER
		sent_emote_ids.append(emote_id)
		return OK

static func run(ctx) -> void:
	var test_cfg_path := "user://test_emotes_settings_%d.cfg" % Time.get_ticks_usec()
	EmoteCatalog.set_settings_path_override(test_cfg_path)
	var prev_speed: int = O.animation_speed
	var prev_spectating: bool = GS.is_spectating_ai_match
	var prev_waiting: bool = GS.is_waiting
	var prev_decision: String = GS.pending_decision
	var prev_socket = GS.gameSocket

	# 1. Starter catalog & 256x256 sticker textures
	var all_emotes := EmoteCatalog.all_emotes()
	ctx.expect(all_emotes.size() == 6, "EmoteCatalog defines all 6 canonical starter emotes")
	var expected_ids := ["emote_salute", "emote_well_played", "emote_thinking", "emote_shock", "emote_adapt", "emote_gg"]
	for emote_id in expected_ids:
		ctx.expect(EmoteCatalog.is_known(emote_id), "Starter emote is registered: " + emote_id)
		var tex := EmoteCatalog.load_texture(emote_id)
		ctx.expect(tex != null and tex.get_width() == 256 and tex.get_height() == 256,
			"Starter emote sticker texture loads at 256x256: " + emote_id)
	ctx.expect(not EmoteCatalog.is_known("emote_invalid"), "Unknown emote id is rejected by catalog")

	# 2. Client-side cooldown + rolling burst helper parity
	ctx.expect(EmoteCatalog.remaining_cooldown_ms([], 1000) == 0, "Empty emote history has zero cooldown")
	ctx.expect(EmoteCatalog.remaining_cooldown_ms([1000], 2499) == 1, "1.5s minimum cooldown enforces boundary")
	ctx.expect(EmoteCatalog.remaining_cooldown_ms([1000], 2500) == 0, "1.5s minimum cooldown expires cleanly at boundary")
	ctx.expect(EmoteCatalog.remaining_cooldown_ms([0, 1500, 3000, 4500], 6000) == 4000, "Rolling 4-per-10s burst cap computes exact retry wait")
	ctx.expect(EmoteCatalog.remaining_cooldown_ms([0, 1500, 3000, 4500], 10000) == 0, "Rolling burst cap clears once oldest timestamp leaves 10s window")

	# 3. Protobuf SendEmote & RankedGameSocket non-blocking EmoteEvent decode
	var cm = GS.ClientGameMessages.ClientGameMessage.new()
	cm.new_sendEmote().set_emote_id("emote_thinking")
	var decoded_cm = GS.ClientGameMessages.ClientGameMessage.new()
	ctx.expect(decoded_cm.from_bytes(cm.to_bytes()) == GS.ClientGameMessages.PB_ERR.NO_ERRORS
		and decoded_cm.has_sendEmote() and decoded_cm.get_sendEmote().get_emote_id() == "emote_thinking",
		"ClientGameMessage SendEmote round-trips through GDScript protobuf")

	var sm = GS.ServerGameMessages.ServerGameMessage.new()
	var ev = sm.new_emoteEvent()
	ev.set_sender_id("opponent")
	ev.set_emote_id("emote_shock")
	ev.set_sent_at_ms(1733940000555)
	var sock := CaptureRankedSocket.new()
	var received: Array = []
	sock.emote_received.connect(func(sid: String, eid: String, ts: int):
		received.append({"sender": sid, "emote": eid, "ts": ts})
	)
	GS.is_waiting = true
	GS.pending_decision = "optionalReplacementChoice"
	sock.decode_proto_message(sm.to_bytes())
	ctx.expect(received.size() == 1 and received[0]["sender"] == "opponent"
		and received[0]["emote"] == "emote_shock" and received[0]["ts"] == 1733940000555,
		"RankedGameSocket emits emote_received with full EmoteEvent fields")
	ctx.expect(GS.is_waiting == true and GS.pending_decision == "optionalReplacementChoice",
		"Incoming EmoteEvent never clobbers GS.is_waiting or GS.pending_decision")

	# 4. Seed unrelated settings keys to verify mute persistence preserves user://settings.cfg
	var seed_cfg := ConfigFile.new()
	seed_cfg.set_value("audio", "master_volume", 77.0)
	seed_cfg.set_value("ux", "smart_pass", false)
	ctx.expect(seed_cfg.save(test_cfg_path) == OK, "Test settings.cfg fixture created")
	ctx.expect(not EmoteCatalog.is_opponent_muted(), "Opponent emotes default to unmuted")

	# 5. Mount GameBoard and verify HUD controls, tray interaction, cooldown, and popup lifecycle
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)
	GS.is_spectating_ai_match = false
	GS.is_waiting = false
	GS.pending_decision = ""
	GS.playerId = "player"
	GS.gameSocket = sock

	var state = ctx.populate_state(GS.ServerMessages.GameStateP.new())
	var board = load("res://src/GameBoard/GameBoard.tscn").instantiate()
	board.set_script(ctx.VisualTestBoard)
	ctx.root.add_child(board)
	board.initialize_game_state(state)
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame

	var emote_btn := board.find_child("EmoteToggleButton", true, false) as Button
	var mute_btn := board.find_child("MuteEmotesButton", true, false) as Button
	var overlay := board.find_child("EmoteOverlay", true, false) as Control
	var tray := board.find_child("EmoteTrayPanel", true, false) as Control
	var muted_badge := board.find_child("OpponentEmoteMutedBadge", true, false) as Button
	var player_deck := board.find_child("PlayerDeckArea", true, false) as Control

	ctx.expect(is_instance_valid(emote_btn) and is_instance_valid(mute_btn) and is_instance_valid(overlay)
		and is_instance_valid(tray) and is_instance_valid(muted_badge),
		"GameBoard mounts EmoteToggleButton, MuteEmotesButton, EmoteOverlay, EmoteTrayPanel, and OpponentEmoteMutedBadge")
	ctx.expect(emote_btn.size.y >= 44.0 and mute_btn.size.y >= 44.0,
		"Emote and Mute buttons meet >=44px touch-target height")
	ctx.expect(not tray.visible and not muted_badge.visible,
		"Emote tray and opponent muted badge are hidden by default")
	if is_instance_valid(player_deck):
		ctx.expect(not emote_btn.get_global_rect().intersects(player_deck.get_global_rect())
			and not mute_btn.get_global_rect().intersects(player_deck.get_global_rect()),
			"Emote and Mute rail buttons do not overlap PlayerDeckArea")

	# Open tray, verify 6 sticker tiles, and click emote_salute
	emote_btn.button_pressed = true
	await ctx.get_tree().process_frame
	ctx.expect(tray.visible and overlay.is_tray_open(), "Clicking EmoteToggleButton opens EmoteTrayPanel")
	var tile_salute := board.find_child("EmoteTile_emote_salute", true, false) as Button
	ctx.expect(is_instance_valid(tile_salute) and not tile_salute.disabled, "Salute sticker tile is enabled when ready")

	tile_salute.pressed.emit()
	await ctx.get_tree().process_frame
	ctx.expect(not tray.visible and not emote_btn.button_pressed, "Selecting an emote closes the tray and untoggles trigger")
	ctx.expect(sock.sent_emote_ids == ["emote_salute"], "Selecting an emote sends SendEmote via RankedGameSocket")
	ctx.expect(GS.is_waiting == false, "Sending an emote never freezes local player with GS.is_waiting")
	ctx.expect(overlay.get_cooldown_remaining_ms() > 0 and tile_salute.disabled,
		"Cooldown feedback disables emote tiles immediately after sending")

	# 6. Popup lifecycle, simultaneous local + opponent rails, and rapid replacement
	overlay.popup_dwell_seconds = 0.35
	board._on_emote_received("player", "emote_salute", 1000)
	board._on_emote_received("opponent", "emote_thinking", 1005)
	await ctx.get_tree().process_frame
	ctx.expect(overlay.is_popup_visible(true) and overlay.get_active_emote_id(true) == "emote_salute",
		"Local EmoteEvent displays LocalEmotePopup with emote_salute")
	ctx.expect(overlay.is_popup_visible(false) and overlay.get_active_emote_id(false) == "emote_thinking",
		"Opponent EmoteEvent displays OpponentEmotePopup with emote_thinking")
	ctx.expect(not overlay.last_popup_used_reduced_motion(true),
		"Normal motion mode animates emote popup with scale/fade")
	# Wait past 0.22s pop-in and verify popups dwell cleanly at full 1.0 opacity and 1.0 scale!
	await ctx.get_tree().create_timer(0.28).timeout
	ctx.expect(is_equal_approx(overlay.get_popup_node(true).modulate.a, 1.0)
		and is_equal_approx(overlay.get_popup_node(false).modulate.a, 1.0),
		"Emote popups reach full 1.0 opacity during dwell after pop-in")

	# Rapid replacement from same sender replaces sticker cleanly without orphan state
	board._on_emote_received("opponent", "emote_shock", 1050)
	await ctx.get_tree().process_frame
	ctx.expect(overlay.is_popup_visible(false) and overlay.get_active_emote_id(false) == "emote_shock",
		"New opponent emote cleanly replaces active opponent popup")

	# Unknown emote_id is safely ignored
	board._on_emote_received("opponent", "emote_does_not_exist", 1060)
	ctx.expect(overlay.get_active_emote_id(false) == "emote_shock",
		"Unknown emote_id does not disturb existing popup or crash")

	# Wait for popup dwell + fade-out to auto-dismiss cleanly
	await ctx.get_tree().create_timer(1.05).timeout
	ctx.expect(not overlay.is_popup_visible(true) and not overlay.is_popup_visible(false),
		"Active emote popups cleanly auto-hide after dwell and fade-out")

	# 7. Reduced-Motion fallback
	O.set_animation_speed(MotionTokens.SPEED_REDUCED, false)
	overlay.popup_dwell_seconds = 0.14
	board._on_emote_received("player", "emote_adapt", 2000)
	var local_popup: Control = overlay.get_popup_node(true)
	ctx.expect(overlay.is_popup_visible(true) and overlay.last_popup_used_reduced_motion(true)
		and local_popup.scale == Vector2.ONE and is_equal_approx(local_popup.modulate.a, 1.0),
		"Reduced-Motion mode shows emote immediately at full scale and full opacity without bounce")
	await ctx.get_tree().create_timer(0.24).timeout
	ctx.expect(not overlay.is_popup_visible(true),
		"Reduced-Motion emote popup dismisses cleanly after dwell")
	O.set_animation_speed(MotionTokens.SPEED_NORMAL, false)

	# 8. Mute Opponent Emotes toggle, local suppression, & persistence across reload
	board._on_emote_received("opponent", "emote_well_played", 3000)
	ctx.expect(overlay.is_popup_visible(false), "Opponent emote displays before muting")
	mute_btn.button_pressed = true
	await ctx.get_tree().process_frame
	ctx.expect(overlay.is_opponent_muted() and not overlay.is_popup_visible(false) and muted_badge.visible,
		"Muting opponent immediately dismisses active opponent popup and shows OpponentEmoteMutedBadge")
	board._on_emote_received("opponent", "emote_shock", 3100)
	ctx.expect(not overlay.is_popup_visible(false),
		"Incoming opponent EmoteEvent is suppressed while muted")
	board._on_emote_received("player", "emote_gg", 3150)
	ctx.expect(overlay.is_popup_visible(true) and overlay.get_active_emote_id(true) == "emote_gg",
		"Local player emotes still display normally while opponent emotes are muted")

	# Verify persistence on disk preserves unrelated settings.cfg sections and survives fresh overlay mount
	var persisted := ConfigFile.new()
	ctx.expect(persisted.load(test_cfg_path) == OK
		and bool(persisted.get_value("emotes", "mute_opponent_emotes", false)) == true
		and is_equal_approx(float(persisted.get_value("audio", "master_volume", 0.0)), 77.0)
		and bool(persisted.get_value("ux", "smart_pass", true)) == false,
		"Mute preference persists in settings.cfg without clobbering unrelated sections")

	var reloaded_overlay := preload("res://src/GameBoard/EmoteOverlay.gd").new()
	ctx.root.add_child(reloaded_overlay)
	await ctx.get_tree().process_frame
	ctx.expect(reloaded_overlay.is_opponent_muted(),
		"Freshly instantiated EmoteOverlay reloads muted opponent preference from settings.cfg")
	reloaded_overlay.queue_free()

	# Unmute via OpponentEmoteMutedBadge click and verify opponent emotes resume
	muted_badge.pressed.emit()
	await ctx.get_tree().process_frame
	ctx.expect(not overlay.is_opponent_muted() and not muted_badge.visible and not mute_btn.button_pressed,
		"Clicking OpponentEmoteMutedBadge unmutes opponent and syncs MuteEmotesButton")
	board._on_emote_received("opponent", "emote_well_played", 3200)
	ctx.expect(overlay.is_popup_visible(false) and overlay.get_active_emote_id(false) == "emote_well_played",
		"Unmuted opponent EmoteEvent displays cleanly again")

	# 9. Spectator guard
	GS.is_spectating_ai_match = true
	board._sync_emote_controls_state()
	ctx.expect(not emote_btn.visible and board.send_emote("emote_salute") == ERR_UNAUTHORIZED,
		"Spectator mode hides EmoteToggleButton and rejects send_emote")

	# Cleanup
	board.queue_free()
	await ctx.get_tree().process_frame
	await ctx.get_tree().process_frame
	GS.is_spectating_ai_match = prev_spectating
	GS.is_waiting = prev_waiting
	GS.pending_decision = prev_decision
	GS.gameSocket = prev_socket
	O.set_animation_speed(prev_speed, false)
	EmoteCatalog.set_settings_path_override("")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(test_cfg_path))
